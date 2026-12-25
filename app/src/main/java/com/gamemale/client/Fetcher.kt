package com.gamemale.client

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import java.net.URLDecoder
import android.webkit.WebViewClient
import android.widget.FrameLayout
import org.json.JSONTokener

/**
 * 隐藏的取数引擎：用 WebView 过 Cloudflare、带登录 Cookie 去抓页面 HTML，
 * 再由 Jsoup 解析成原生界面的数据。不渲染网页，只取字符串。
 */
@SuppressLint("SetJavaScriptEnabled")
class Fetcher(private val ctx: Context) {

    private val main = Handler(Looper.getMainLooper())
    private val web = WebView(ctx)
    private var callback: ((Result<String>) -> Unit)? = null
    private var currentUrl: String? = null
    private var done = false
    private var attempt = 0

    init {
        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = false
            blockNetworkImage = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            setSupportZoom(false)
        }
        web.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        CookieManager.getInstance().setAcceptCookie(true)
        // Discuz 会按 UA 自动切手机模板（mwt2），手机模板里没有 td.fl_g 这类桌面节点；
        // 这里把模板强制钉在桌面版，隐藏 WebView 只负责取数据，渲染由我们自己做。
        runCatching {
            CookieManager.getInstance().setCookie("https://www.gamemale.com", "mobile=no")
            CookieManager.getInstance().setCookie("https://www.gamemale.com/", "mobile=no")
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.webViewClient = object : WebViewClient() {
            /**
             * 我们只需要 HTML 文本：图片/CSS/字体/媒体一律拦掉，
             * 页面能在几百毫秒内到达 onPageFinished，而不是等所有图片下载完。
             */
            override fun shouldInterceptRequest(
                view: WebView,
                request: android.webkit.WebResourceRequest
            ): android.webkit.WebResourceResponse? {
                val url = request.url.toString()
                val path = url.substringBefore('?').lowercase()
                val block = path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                    path.endsWith(".gif") || path.endsWith(".webp") || path.endsWith(".bmp") ||
                    path.endsWith(".css") || path.endsWith(".woff") || path.endsWith(".woff2") ||
                    path.endsWith(".ttf") || path.endsWith(".otf") ||
                    path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mp3") ||
                    (!request.isForMainFrame && request.requestHeaders["Accept"]?.contains("image/") == true)
                if (!block) return null
                return android.webkit.WebResourceResponse(
                    "text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0))
                )
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                if (done) return
                Diag.log("fetch", "开始 " + url)
                // 登录表单正占着验证码 Cookie。隐藏页再打开登录地址会把验证码换成新的。
                if (pausedForLogin && isLoginDocument(url)) {
                    Diag.log("fetch", "登录期间中止跳转 " + url)
                    main.post { leaveLoginPage() }
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: android.webkit.WebResourceRequest,
                error: android.webkit.WebResourceError
            ) {
                if (!request.isForMainFrame) return
                Diag.log(
                    "fetch",
                    "主框架错误 code=" + error.errorCode + " " + error.description + " url=" + request.url
                )
                // 本地提交页被拒绝时不要干等超时，界面会一直停在「正在提交」。
                if (!done && request.url?.scheme == "file") {
                    finish(Result.failure(IllegalStateException("无法打开本地提交页")))
                }
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: android.webkit.WebResourceRequest,
                errorResponse: android.webkit.WebResourceResponse
            ) {
                if (!request.isForMainFrame) return
                Diag.log("fetch", "HTTP " + errorResponse.statusCode + " url=" + request.url)
            }

            /**
             * 主文档一到就先试着取 HTML：Discuz 的正文/列表其实早就在 DOM 里了，
             * 没必要等那些被拦掉的长尾资源把 onPageFinished 拖到十几秒。
             */
            override fun onPageCommitVisible(view: WebView, url: String?) {
                if (done || currentUrl == null) return
                if (!matchesRequest(url) && !redirectedAwayFromThread(url)) return
                val g = gen
                main.postDelayed({
                    if (done || g != gen) return@postDelayed
                    if (matchesRequest(view.url)) extract(early = true)
                    else if (redirectedAwayFromThread(view.url)) extract(allowBoardGate = true)
                }, 120)
            }

            override fun onPageFinished(view: WebView, url: String?) {
                if (done) return
                if (url == null || currentUrl == null) return
                // 必须带上当前请求代号：否则下一请求开始后，这个迟到的延迟回调
                // 会把上一页的 HTML 当成新请求的结果交出去（每日任务串页的根源）。
                val g = gen
                if (!matchesRequest(url)) {
                    // 付费/密码版块会把主题 302 到 forumdisplay。以前这里直接忽略，
                    // 只能干等到 30 秒超时，后面排队的打开帖子也会一起卡住。
                    if (!redirectedAwayFromThread(url)) return
                    main.postDelayed({
                        if (!done && g == gen && redirectedAwayFromThread(view.url)) {
                            extract(allowBoardGate = true)
                        }
                    }, 350)
                    return
                }
                main.postDelayed({
                    // 页面切换瞬间可能还有上一页的 finish 事件，这里再确认一次当前文档
                    if (!done && g == gen && matchesRequest(view.url)) extract()
                }, 350)
            }
        }
    }

    /** 让隐藏 WebView 在前后台切换时继续跑（避免切后台后加载卡死） */
    fun keepRunning() {
        runCatching {
            web.resumeTimers()
            web.onResume()
        }
    }

    fun attach(host: FrameLayout) {
        if (web.parent == null) {
            host.addView(web, FrameLayout.LayoutParams(1, 1))
        }
    }

    fun detach() {
        runCatching { (web.parent as? FrameLayout)?.removeView(web) }
    }

    // 只有一个 WebView，两个请求同时发会互相覆盖回调，导致“拿到的是另一个页面的内容”。
    // 所有请求一律排队串行执行。
    private val jobs = ArrayDeque<() -> Unit>()
    private var running = false

    private var jobStartedAt = 0L

    private fun enqueue(start: () -> Unit) {
        val queuedAt = System.currentTimeMillis()
        jobs.addLast {
            jobStartedAt = System.currentTimeMillis()
            val wait = jobStartedAt - queuedAt
            if (wait >= 300) Diag.log("fetch", "排队结束 等待ms=" + wait + " 剩余=" + jobs.size)
            start()
        }
        if (!running) {
            val next = jobs.removeFirstOrNull() ?: return
            running = true
            next()
        }
    }

    private fun pump() {
        if (running) return
        val next = jobs.removeFirstOrNull() ?: return
        running = true
        next()
    }

    /** 丢掉排队中的请求（刷新/换页时清掉积压的预览图抓取） */
    fun dropPending() {
        if (jobs.isNotEmpty()) Diag.log("fetch", "丢弃排队 " + jobs.size + " 当前请求仍在跑=" + running)
        jobs.clear()
    }

    private var pausedForLogin = false

    /**
     * 登录表单打开期间，隐藏 WebView 不再发请求，也不停在登录页上。
     * 验证码 Cookie 是全局一份，第二份登录页会把用户正在看的验证码作废。
     */
    fun parkForLogin() {
        pausedForLogin = true
        val queued = jobs.size
        jobs.clear()
        gen++
        done = true
        running = false
        callback = null
        currentUrl = null
        runCatching { web.stopLoading() }
        if (isLoginDocument(web.url)) {
            Diag.log("fetch", "登录期间离开登录页 丢弃排队=" + queued)
            runCatching { web.loadUrl("about:blank") }
        } else {
            Diag.log("fetch", "登录期间暂停取页 丢弃排队=" + queued)
        }
    }

    fun resumeAfterLogin() {
        if (!pausedForLogin) return
        pausedForLogin = false
        Diag.log("fetch", "登录结束，恢复取页")
    }

    private fun isLoginDocument(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return url.contains("mod=logging") || url.contains("action=login")
    }

    private fun leaveLoginPage() {
        if (!pausedForLogin) return
        gen++
        done = true
        running = false
        callback = null
        currentUrl = null
        runCatching { web.stopLoading() }
        if (isLoginDocument(web.url)) runCatching { web.loadUrl("about:blank") }
    }

    /** 刚回复或评分过的帖子，下一次打开它的页面时不走缓存。换到别的帖子则作废。 */
    private var freshTid: String? = null
    private var bypassCache = false

    fun markThreadFresh(tid: String) { freshTid = tid }

    private fun threadId(url: String): String? =
        Regex("thread-(\\d+)").find(url)?.groupValues?.get(1)
            ?: Regex("[?&]tid=(\\d+)").find(url)?.groupValues?.get(1)

    /** 没写页码的帖子地址按第 1 页。thread-tid-页- 和 page= 都认。 */
    private fun threadPageNo(url: String): Int {
        Regex("thread-\\d+-(\\d+)-").find(url)?.groupValues?.get(1)?.toIntOrNull()?.let { return it }
        Regex("[?&]page=(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull()?.let { return it }
        return 1
    }

    private fun takeFresh(url: String, explicit: Boolean): Boolean {
        val tid = threadId(url)
        if (tid != null && freshTid != null && tid != freshTid) freshTid = null
        if (explicit) return true
        if (tid == null || tid != freshTid) return false
        freshTid = null
        return true
    }

    private fun applyCacheMode() {
        web.settings.cacheMode = if (bypassCache) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
    }

    /** 回包的地址必须真是这次请求的目标：帖子看 tid 和页码、版块看 fid，否则一律当成上一页的迟到事件 */
    private fun matchesRequest(loaded: String?): Boolean {
        val target = currentUrl ?: return false
        if (loaded == null) return false
        if (!samePage(loaded, target)) return false
        val tid = threadId(target)
        if (tid != null) {
            if (!(loaded.contains("thread-$tid") || loaded.contains("tid=$tid"))) return false
            return threadPageNo(loaded) == threadPageNo(target)
        }
        val fid = Regex("fid=(\\d+)").find(target)?.groupValues?.get(1)
        if (fid != null) return loaded.contains("fid=$fid") || loaded.contains("forum-$fid-")
        return true
    }

    /** 主题请求被站点送到版块列表：多半是付费、密码或整版权限，不能再当目标帖来等。 */
    private fun redirectedAwayFromThread(loaded: String?): Boolean {
        val target = currentUrl ?: return false
        if (loaded.isNullOrBlank() || threadId(target) == null) return false
        if (threadId(loaded) != null) return false
        return loaded.contains("mod=forumdisplay") ||
            Regex("forum-\\d+-\\d+").containsMatchIn(loaded)
    }

    private fun armTimeout(g: Int, kind: String) {
        main.postDelayed({
            if (g == gen && !done) {
                Diag.log(
                    "fetch",
                    "计时到 kind=" + kind + " 已等待ms=" + (System.currentTimeMillis() - jobStartedAt) +
                        " gen=" + g + " web=" + web.url + " target=" + currentUrl
                )
                finish(Result.failure(IllegalStateException("超时")))
            }
        }, 30_000)
    }

    /** 每次请求一个代号：旧请求残留的定时器/回调一律作废，避免把新请求判成超时 */
    private var gen = 0
    private var challengeWait = 0

    private fun newGen(): Int { gen++; challengeWait = 0; return gen }

    fun fetch(url: String, fresh: Boolean = false, cb: (Result<String>) -> Unit) {
        if (pausedForLogin) {
            Diag.log("fetch", "登录期间跳过 " + url)
            cb(Result.failure(IllegalStateException("登录中")))
            return
        }
        if (running && jobs.size >= 5) {
            Diag.log("fetch", "队列已满，丢弃 " + url)
            cb(Result.failure(IllegalStateException("请求太密集，稍后再试")))
            return
        }
        Diag.log("fetch", "排队 " + url + " 队列=" + jobs.size)
        enqueue {
            callback = cb
            currentUrl = url
            done = false
            attempt = 0
            val g = newGen()
            armTimeout(g, "fetch")
            bypassCache = takeFresh(url, fresh)
            applyCacheMode()
            if (bypassCache) Diag.log("fetch", "绕过缓存 " + url)
            runCatching { web.stopLoading() }
            web.loadUrl(forceDesktop(url))
        }
    }

    /** 给站点加 mobile=no：不改 UA（避免 Cloudflare 判定机器人），只改模板偏好 */
    private fun forceDesktop(url: String): String {
        if (!url.contains("gamemale.com")) return url
        if (url.contains("mobile=")) return url
        val sep = if (url.contains("?")) "&" else "?"
        return url + sep + "mobile=no"
    }

    /** 抓当前 WebView 里的完整 HTML（截图诊断用） */
    fun snapshotHtml(cb: (String) -> Unit) {
        web.evaluateJavascript("(function(){return document.documentElement.outerHTML})()") { v ->
            val html = runCatching {
                val t = JSONTokener(v).nextValue()
                if (t is String) t else v
            }.getOrDefault("")
            if (html.isNotBlank()) cb(html)
        }
    }

    /** 当前隐藏页能不能做页内表单提交。只看地址，文档类型要等真正提交时再探一次。 */
    fun canSubmitOnPage(): Boolean = Site.pageSubmitBlockReason(web.url) == null

    /** 在已加载的同源页面上用 JS 建表单提交（带 referer 和真实会话，比 postUrl 更接近浏览器行为） */
    fun submitOnPage(url: String, body: String, cb: (Result<String>) -> Unit) {
        val reason = Site.pageSubmitBlockReason(web.url)
        if (reason != null) {
            Diag.log("fetch", "页内提交不可用（" + reason + "） web=" + web.url)
            cb(Result.failure(IllegalStateException("页内提交不可用：" + reason)))
            return
        }
        enqueue { doSubmitOnPage(url, body, cb) }
    }

    private fun doSubmitOnPage(url: String, body: String, cb: (Result<String>) -> Unit) {
        callback = cb
        currentUrl = url
        done = false
        attempt = 0
        val g = newGen()
        armTimeout(g, "submitOnPage")
        val startedOn = web.url
        Diag.log("fetch", "页内提交 当前页=" + startedOn)
        web.evaluateJavascript(PAGE_SUBMIT_PROBE) { raw ->
            if (done || g != gen) return@evaluateJavascript
            val state = jsString(raw).ifBlank { "error" }
            if (state != "ok") {
                Diag.log("fetch", "页内提交页面不可用 state=" + state)
                finish(Result.failure(IllegalStateException("页内提交不可用：" + state)))
                return@evaluateJavascript
            }
            web.evaluateJavascript(pageSubmitScript(url, body), null)
            main.postDelayed({
                if (done || g != gen) return@postDelayed
                if (web.url == startedOn) {
                    Diag.log("fetch", "页内提交没有离开原页 web=" + web.url)
                    finish(Result.failure(IllegalStateException("页内提交没有离开原页")))
                }
            }, 5_000)
        }
    }

    private fun pageSubmitScript(url: String, body: String): String {
        val pairs = body.split("&").mapNotNull { kv ->
            val i = kv.indexOf('=')
            if (i < 0) null else URLDecoder.decode(kv.substring(0, i), "UTF-8") to
                URLDecoder.decode(kv.substring(i + 1), "UTF-8")
        }
        val sb = StringBuilder()
        sb.append("(function(){")
        sb.append("var f=document.createElement('form');")
        sb.append("f.method='POST';f.action=").append(jsStr(url)).append(";")
        sb.append("f.style.display='none';")
        for ((k, v) in pairs) {
            sb.append("var i=document.createElement('input');i.type='hidden';i.name=")
                .append(jsStr(k)).append(";i.value=").append(jsStr(v)).append(";")
            sb.append("f.appendChild(i);")
        }
        sb.append("document.body.appendChild(f);f.submit();})()")
        return sb.toString()
    }

    /** 普通 HTML 页才允许页内插表单。XML 查看页、验证页没有可跳转的文档。 */
    private val PAGE_SUBMIT_PROBE =
        "(function(){try{" +
            "if(!document.body)return 'nobody';" +
            "if(document.getElementById('xml-viewer-style'))return 'xml';" +
            "var ct=(document.contentType||'').toLowerCase();" +
            "if(ct.indexOf('xml')>=0)return 'xml';" +
            "var title=document.title||'';" +
            "if(title.indexOf('请稍候')>=0)return 'challenge';" +
            "if(document.getElementById('turnstile')||document.querySelector('.verify-card'))return 'challenge';" +
            "return 'ok';" +
            "}catch(e){return 'error';}})()"

    private fun jsStr(v: String): String {
        val q = StringBuilder("\"")
        for (c in v) {
            when (c) {
                '"' -> q.append("\\\"")
                '\\' -> q.append("\\\\")
                '\n' -> q.append("\\n")
                '\r' -> q.append("\\r")
                else -> if (c.code < 32) q.append(" ") else q.append(c)
            }
        }
        return q.append('"').toString()
    }

    /** 直接 POST 表单串（Content-Type 由 WebView 按 x-www-form-urlencoded 处理） */
    fun post(url: String, body: String, cb: (Result<String>) -> Unit) {
        Diag.log("fetch", "直接POST 字节=" + body.length)
        enqueue { doPost(url, body, cb) }
    }

    private fun doPost(url: String, body: String, cb: (Result<String>) -> Unit) {
        callback = cb
        currentUrl = url
        done = false
        attempt = 0
        val g = newGen()
        armTimeout(g, "post")
        web.postUrl(url, body.toByteArray(Charsets.UTF_8))
    }

    /**
     * 表单提交：在本地生成一个带隐藏域的 form 页面，让 WebView 自己按标准表单编码提交。
     * 比 postUrl 稳：Content-Type、Accept、Referer 都由浏览器按真实表单行为生成。
     */
    fun postForm(action: String, fields: List<Pair<String, String>>, cb: (Result<String>) -> Unit) {
        enqueue { doPostForm(action, fields, cb) }
    }

    private fun doPostForm(action: String, fields: List<Pair<String, String>>, cb: (Result<String>) -> Unit) {
        callback = cb
        currentUrl = action
        done = false
        attempt = 0
        val g = newGen()
        armTimeout(g, "postForm")
        val sb = StringBuilder()
        sb.append("<html><head><meta charset=\"utf-8\"></head><body>")
        sb.append("<form id=\"f\" method=\"post\" action=\"").append(htmlEscape(action)).append("\">")
        for ((k, v) in fields) {
            sb.append("<input type=\"hidden\" name=\"")
                .append(htmlEscape(k)).append("\" value=\"")
                .append(htmlEscape(v)).append("\" />")
        }
        sb.append("</form><script>document.getElementById('f').submit();</script></body></html>")
        // 用站点做基址，表单才算同域提交，Cookie 和编码都跟浏览器点按钮一致。
        // 直接 loadUrl(file://) 在这台 WebView 上会被拒绝。
        web.loadDataWithBaseURL(
            "https://www.gamemale.com/",
            sb.toString(),
            "text/html",
            "UTF-8",
            null
        )
    }

    private fun htmlEscape(v: String): String = v
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    /**
     * 只比 host：站点会做几层跳转（forum.php 可能被改写到别的路径/带上参数），
     * 原来严格比对 URL 会把跳转后的页面当成"不是我要的页面"而永远取不到内容，最后只剩超时。
     */
    private fun samePage(a: String, b: String): Boolean {
        val ha = runCatching { java.net.URI(a).host }.getOrNull()
        val hb = runCatching { java.net.URI(b).host }.getOrNull()
        return ha != null && ha.equals(hb, ignoreCase = true)
    }

    private fun extract(early: Boolean = false, allowBoardGate: Boolean = false) {
        val g = gen
        web.evaluateJavascript("(function(){return document.documentElement.outerHTML;})()") { value ->
            if (done || g != gen) return@evaluateJavascript
            val html = jsString(value)
            // 投票这类 inajax 回包经常被 WebView 包成 XML 查看页，outerHTML 里没有脚本。
            // 再读源节点、shadow 和可见文本，并把几份原文落盘，方便对照判定。
            if (shouldProbeAjax(html)) {
                web.evaluateJavascript(AJAX_PROBE) { extra ->
                    if (done || g != gen) return@evaluateJavascript
                    val picked = takeAjaxBody(html, jsString(extra))
                    handleExtract(picked, early, g, allowBoardGate)
                }
                return@evaluateJavascript
            }
            handleExtract(html, early, g, allowBoardGate)
        }
    }

    private fun handleExtract(html: String, early: Boolean, g: Int, allowBoardGate: Boolean = false) {
        if (done || g != gen) return
        val tid = currentUrl?.let { Regex("thread-(\\d+)").find(it)?.groupValues?.get(1) }
        if (allowBoardGate) {
            if (early && html.length < 800) return
            val gate = Site.parseBoardGate(html, tid)
            val message = gate?.message ?: "站点把这篇帖子转到了其他页面"
            Diag.log("fetch", "主题被转到其他页 tid=" + (tid ?: "") + " " + message)
            finish(Result.failure(IllegalStateException(message)))
            return
        }
        // 手机版列表的翻页在帖子后面。threadListTit 第一张卡片就有，
        // 页面一过 40KB 就收的话，底部分页还没进 DOM，首页页码会整条消失。
        // WebView 模板是 select#dumppage，触屏版才是 div.pg。
        val mobileListReady = html.contains("threadListTit") &&
            (html.contains("id=\"dumppage\"") ||
                html.contains("class=\"pg\"") || html.contains("class=\"pg ") ||
                html.contains("class=\"nxt\""))
        val looksComplete = html.contains("id=\"postlist\"") ||
            html.contains("id=\"threadlist\"") || html.contains("normalthread_") ||
            html.contains("id=\"messagetext\"") ||
            mobileListReady
        when {
            html.isBlank() -> if (early) return else retryOrFail("页面为空")
            // 只收 WebView 展示的 ajax XML。帖子页脚本里也会出现 succeedhandle_，不能靠这个词判断。
            isAjaxResult(html) -> finish(Result.success(html))
            // Cloudflare 的验证页是"活的"：它要靠页面里的 JS 自己算完再跳转。
            // 之前一见验证页就失败重载，等于每次把验证重新开始一遍，永远过不去。
            // 这里改成原地等它自己跳走。
            isChallenge(html) -> {
                if (early) return
                challengeWait++
                if (challengeWait > 6) {
                    retryOrFail("遇到 Cloudflare 验证")
                } else {
                    Diag.log("fetch", "等待验证通过 第" + challengeWait + "次")
                    main.postDelayed({
                        if (!done && g == gen) extract()
                    }, 900)
                }
            }
            // 帖子被删/审核中：站点返回的页面里没有自己的 thread 链接，
            // 之前会被当成「拿到的不是目标帖子」重试三次，白等一轮。直接判定、直接失败。
            (html.contains("主题不存在") || html.contains("已被删除") ||
                html.contains("正在被审核") || html.contains("指定的主题不存在")) &&
                (html.length < 60_000 || !html.contains("id=\"postlist\"")) -> {
                if (early) return
                finish(Result.failure(IllegalStateException("帖子已被删除或正在审核")))
            }
            tid != null && !html.contains("thread-$tid") && !html.contains("id=\"messagetext\"") ->
                if (early) return else retryOrFail("拿到的不是目标帖子")
            // 提前取到的可能只是半截 DOM，没看到正文容器就等 onPageFinished 再取
            early && (html.length < 40_000 || !looksComplete) -> return
            else -> {
                if (early) Diag.log("fetch", "提前取到 bytes=" + html.length)
                finish(Result.success(html))
            }
        }
    }

    private fun jsString(value: String?): String = runCatching {
        (JSONTokener(value).nextValue() as? String) ?: ""
    }.getOrDefault("")

    /** outerHTML 里没有成功/失败脚本时，再挖 XML 查看器的源节点。 */
    private fun shouldProbeAjax(html: String): Boolean {
        val url = currentUrl.orEmpty()
        val ajax = url.contains("votepoll") || url.contains("inajax=1") || html.contains("xml-viewer-style")
        if (!ajax) return false
        return !html.contains("succeedhandle_") && !html.contains("errorhandle_")
    }

    /**
     * 探测 XML 查看页里 outerHTML 藏不住的原文。
     * 返回值再被 evaluateJavascript 包成 JSON 字符串。
     */
    private val AJAX_PROBE =
        "(function(){function cut(s){s=s||'';return s.length>80000?s.slice(0,80000):s;}" +
            "var src=document.getElementById('webkit-xml-viewer-source-xml');" +
            "var shadow='';try{if(src&&src.shadowRoot)shadow=src.shadowRoot.innerHTML||src.shadowRoot.textContent||'';}catch(e){}" +
            "var bodyText='';try{bodyText=document.body?(document.body.innerText||''):'';}catch(e){}" +
            "return JSON.stringify({src:src?(src.innerHTML||''):'',srcText:src?(src.textContent||''):'',shadow:cut(shadow)," +
            "bodyText:cut(bodyText),title:document.title||'',kids:document.body?document.body.childElementCount:-1});})()"

    /** 几份原文里优先用带 succeedhandle_ / errorhandle_ / root 的那份，并整份落盘。 */
    private fun takeAjaxBody(outer: String, probeJson: String): String {
        val obj = runCatching { org.json.JSONObject(probeJson) }.getOrNull()
        val src = obj?.optString("src").orEmpty()
        val srcText = obj?.optString("srcText").orEmpty()
        val shadow = obj?.optString("shadow").orEmpty()
        val bodyText = obj?.optString("bodyText").orEmpty()
        val parts = listOf("src" to src, "srcText" to srcText, "shadow" to shadow, "bodyText" to bodyText, "outer" to outer)
        val picked = parts.firstOrNull { (_, v) ->
            v.contains("succeedhandle_") || v.contains("errorhandle_") || v.contains("<root") || v.contains("CDATA")
        } ?: ("outer" to outer)
        saveAjaxCapture(outer, obj, picked.first)
        Diag.log(
            "fetch",
            "ajax探测 outer=" + outer.length +
                " src=" + src.length +
                " srcText=" + srcText.length +
                " shadow=" + shadow.length +
                " text=" + bodyText.length +
                " kids=" + (obj?.optInt("kids", -1) ?: -1) +
                " title=" + obj?.optString("title").orEmpty().take(40) +
                " 选用=" + picked.first +
                " 句柄=" + handleFlag(picked.second)
        )
        return picked.second
    }

    private fun handleFlag(text: String): String = when {
        text.contains("succeedhandle_") -> "succeed"
        text.contains("errorhandle_") -> "error"
        else -> "无"
    }

    private fun saveAjaxCapture(outer: String, obj: org.json.JSONObject?, picked: String) {
        runCatching {
            val dir = java.io.File(ctx.filesDir, "logs")
            dir.mkdirs()
            val body = buildString {
                append("url=").append(currentUrl).append('\n')
                append("picked=").append(picked).append('\n')
                append("title=").append(obj?.optString("title").orEmpty()).append('\n')
                append("kids=").append(obj?.optInt("kids", -1) ?: -1).append('\n')
                append("\n===== OUTER =====\n")
                append(outer)
                append("\n===== SRC =====\n")
                append(obj?.optString("src").orEmpty())
                append("\n===== SRC TEXT =====\n")
                append(obj?.optString("srcText").orEmpty())
                append("\n===== SHADOW =====\n")
                append(obj?.optString("shadow").orEmpty())
                append("\n===== BODY TEXT =====\n")
                append(obj?.optString("bodyText").orEmpty())
            }
            java.io.File(dir, "vote-capture.txt").writeText(body)
        }.onFailure {
            Diag.log("fetch", "ajax原文保存失败 " + it.message)
        }
    }

    /** Discuz 的 inajax 回包经 WebView 会变成 XML 查看页，和带快速回复脚本的帖子页不是一类。 */
    private fun isAjaxResult(html: String): Boolean = Site.isAjaxPayload(html, currentUrl.orEmpty())

    private fun isChallenge(html: String): Boolean = Site.isChallengeHtml(html)

    private fun retryOrFail(reason: String) {
        val g = gen
        Diag.log("fetch", "retryOrFail attempt=" + attempt + " reason=" + reason + " url=" + currentUrl)
        if (attempt >= 2) {
            finish(Result.failure(IllegalStateException(reason)))
            return
        }
        attempt++
        val url = currentUrl
        if (url == null) {
            finish(Result.failure(IllegalStateException(reason)))
        } else {
            main.postDelayed({
                if (g == gen && !done) {
                    Diag.log("fetch", "重载 第" + attempt + "次 " + url)
                    applyCacheMode()
                    web.loadUrl(forceDesktop(url))
                }
            }, 1200)
        }
    }

    private fun finish(result: Result<String>) {
        if (done) return
        val ms = if (jobStartedAt == 0L) -1 else System.currentTimeMillis() - jobStartedAt
        result.onSuccess {
            Diag.log("fetch", "完成 ms=" + ms + " bytes=" + it.length + " url=" + currentUrl)
        }.onFailure {
            Diag.log("fetch", "失败 ms=" + ms + " " + it.message + " url=" + currentUrl)
        }
        done = true
        bypassCache = false
        web.settings.cacheMode = WebSettings.LOAD_DEFAULT
        val cb = callback
        callback = null
        running = false
        cb?.invoke(result)
        main.post { pump() }
    }
}
