package com.gamemale.client

import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** 给 Cookie 串强制钉上电脑版模板标记（mobile=no），旧会话里的 mobile=yes / mobile=2 一并覆盖。 */
internal fun mergeDesktopCookie(raw: String?): String {
    val parts = raw.orEmpty().split(';')
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("mobile=") }
    return (parts + "mobile=no").joinToString("; ")
}

/**
 * 直连取页时钉在电脑模板。
 * 电脑 UA 带 mobile=yes / 手机版链接里的 mobile=2 会被站点转到手机首页（只有 ~38KB），
 * 所以任何 mobile 取值都统一改成 mobile=no，避免列表页被误判成不完整页面。
 */
internal fun desktopFetchUrl(url: String): String {
    val https = preferHttps(url)
    if (!https.contains("gamemale.com")) return https
    val normalized = Regex("([?&])mobile=[^&#]*").replace(https) { m -> m.groupValues[1] + "mobile=no" }
    if (normalized.contains("mobile=")) return normalized
    val sep = if (normalized.contains("?")) "&" else "?"
    return normalized + sep + "mobile=no"
}

/**
 * 直连模拟请求：不经过隐藏 WebView，直接按浏览器的方式构造 HTTP 请求。
 *
 * 打开帖子、版块列表、搜索、评分页这类只读页面，以及每日签到、抽卡、打招呼、
 * 表态这类接口，都走这里。登录 Cookie 每次请求现从 CookieManager 取，
 * 站点回写的 Set-Cookie 同步回 CookieManager，和 WebView 保持同一份会话。
 *
 * 登录页、Cloudflare 验证页，以及回复/评分/投票这类提交，
 * 仍留给 WebView。回复、评分、编辑优先直接 POST；失败后仅在当前页能页内提交时才换方式。
 * 直连若拿到验证页，由调用方回退到隐藏 WebView。
 *
 * 预取、日常任务走单线程队列；打开页面走另一条短队列，避免被预览图预取堵住。
 * 回调统一切回主线程。
 */
object HttpFetch {

    private val main = Handler(Looper.getMainLooper())
    private val pool = Executors.newSingleThreadExecutor { r ->
        Thread(r, "gm-http").apply { isDaemon = true }
    }
    private val pagePool = Executors.newFixedThreadPool(2) { r ->
        Thread(r, "gm-http-page").apply { isDaemon = true }
    }

    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    fun get(url: String, referer: String = SITE, cb: (Result<String>) -> Unit) {
        request("GET", url, null, referer, cb)
    }

    /** 打开帖子/列表等前台页面：独立队列，并允许把 403 验证页正文交回去。 */
    fun getPage(url: String, fresh: Boolean = false, referer: String = SITE, cb: (Result<String>) -> Unit) {
        request(
            "GET", desktopFetchUrl(url), null, referer, cb,
            pool = pagePool, fresh = fresh, keepErrorBody = true
        )
    }

    fun postForm(url: String, body: String, referer: String = SITE, cb: (Result<String>) -> Unit) {
        request("POST", url, body, referer, cb)
    }

    private fun request(
        method: String,
        url: String,
        body: String?,
        referer: String,
        cb: (Result<String>) -> Unit,
        pool: java.util.concurrent.ExecutorService = this.pool,
        fresh: Boolean = false,
        keepErrorBody: Boolean = false
    ) {
        pool.execute {
            val started = System.currentTimeMillis()
            val httpsUrl = preferHttps(url)
            val httpsReferer = preferHttps(referer)
            val result = runCatching { execute(method, httpsUrl, body, httpsReferer, fresh, keepErrorBody) }
            val ms = System.currentTimeMillis() - started
            result.onSuccess { (code, text, hops) ->
                Diag.log(
                    "http",
                    method + " ok code=" + code + " ms=" + ms + " len=" + text.length +
                        " hops=" + hops + " url=" + url
                )
            }.onFailure {
                Diag.log("http", method + " fail ms=" + ms + " url=" + url + " err=" + it.message)
            }
            main.post { cb(result.map { it.second }) }
        }
    }

    /**
     * GET 手动跟随跳转，避免被悄悄转到手机版。POST 不跟随。
     * 日志只记状态码、长度和跳转次数，不记 Cookie 和正文。
     */
    private fun execute(
        method: String,
        url: String,
        body: String?,
        referer: String,
        fresh: Boolean = false,
        keepErrorBody: Boolean = false
    ): Triple<Int, String, Int> {
        var current = url
        var currentMethod = method
        var currentBody = body
        var code = 0
        var text = ""
        var hops = 0
        for (hop in 0 until 6) {
            hops = hop
            val conn = open(current, currentMethod, currentBody, referer, fresh)
            if (currentBody != null) {
                conn.outputStream.use { it.write(currentBody.toByteArray(Charsets.UTF_8)) }
            }
            code = conn.responseCode
            syncCookies(conn)
            val loc = conn.getHeaderField("Location")
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val follow = currentMethod == "GET" && code in 300..399 && !loc.isNullOrBlank() && hop < 5
            if (!follow) break
            current = preferHttps(runCatching { URL(URL(current), loc).toString() }.getOrDefault(loc))
            currentMethod = "GET"
            currentBody = null
        }
        if (code !in 200..299 && !(keepErrorBody && text.isNotBlank())) {
            throw IOException("HTTP " + code)
        }
        return Triple(code, text, hops)
    }

    private fun open(
        url: String,
        method: String,
        body: String?,
        referer: String,
        fresh: Boolean = false
    ): HttpURLConnection {
        return (URL(preferHttps(url)).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = 20_000
            readTimeout = 25_000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Referer", referer)
            setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
            setRequestProperty("Cookie", mergeDesktopCookie(CookieManager.getInstance().getCookie(SITE)))
            if (fresh) {
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (method == "POST") {
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                setRequestProperty("Origin", SITE.trimEnd('/'))
            } else if (body != null) {
                doOutput = true
            }
        }
    }

    /** 站点回写的 Cookie 写回 CookieManager，让直连与 WebView 的会话不脱节。 */
    private fun syncCookies(conn: HttpURLConnection) {
        runCatching {
            val cm = CookieManager.getInstance()
            var changed = false
            for ((key, values) in conn.headerFields) {
                if (key == null || !key.equals("Set-Cookie", ignoreCase = true)) continue
                for (v in values) {
                    if (v.isNotBlank()) {
                        cm.setCookie(SITE, v)
                        changed = true
                    }
                }
            }
            if (changed) cm.flush()
        }
    }
}
