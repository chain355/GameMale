package com.gamemale.client

import android.app.Activity
import android.os.Handler
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONTokener

/**
 * 登录页的网页内核：读表单、交验证码、盯 Cookie。
 * 界面状态放在 [AccountViewModel]，登录成功后的回首页留给 Activity。
 */
internal class LoginSession(
    private val activity: Activity,
    private val account: AccountViewModel,
    private val handler: Handler,
    private val toast: (String) -> Unit,
    private val onComplete: () -> Unit
) {
    var web: WebView? = null
        private set

    private var initialAuth: String? = null
    private var captchaUrl = ""
    private var seccodeHash = ""
    private var awaiting = false
    private var epoch = 0
    private var extractToken = 0
    private var extractTries = 0
    private var imageTries = 0
    private var captchaFetched = false
    /** 站点安全验证只提示一次，避免反复 toast。 */
    private var challengeNoticed = false

    private val prompted: Boolean
        get() = account.loginPrompted

    private var ui: LoginUiModel
        get() = account.loginUi
        set(value) { account.loginUi = value }

    fun open() {
        if (account.loginPage) return
        initialAuth = currentAuth()
        account.loginPrompted = false
        awaiting = false
        captchaUrl = ""
        seccodeHash = ""
        extractTries = 0
        imageTries = 0
        captchaFetched = false
        challengeNoticed = false
        epoch++
        extractToken++
        // 默认就是表单登录（native = true）。
        ui = LoginUiModel(status = "正在读取登录页…")
        val view = WebView(activity)
        with(view.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            cacheMode = WebSettings.LOAD_NO_CACHE
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)
        runCatching { CookieManager.getInstance().setCookie(SITE, "mobile=no; Path=/") }
        view.webViewClient = client()
        view.isFocusable = true
        view.isFocusableInTouchMode = true
        view.setOnTouchListener { v, _ ->
            if (!ui.native) {
                v.requestFocus()
                runCatching {
                    val imm = activity.getSystemService(Activity.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT)
                }
            }
            false
        }
        web = view
        account.loginPage = true
        view.loadUrl(LoginGate.LOGIN_URL)
        handler.postDelayed(poller, 800)
        Diag.log("login", "打开表单登录")
    }

    fun close() {
        handler.removeCallbacks(poller)
        account.loginPage = false
        epoch++
        extractToken++
        awaiting = false
        ui = LoginUiModel()
        destroy(web)
        web = null
    }

    /** 关掉登录页之前把当前 DOM 交回去，方便补用户名和头像。 */
    fun finish(onHtml: (String) -> Unit) {
        if (!account.loginPage) return
        handler.removeCallbacks(poller)
        account.loginPage = false
        epoch++
        awaiting = false
        runCatching {
            val cm = CookieManager.getInstance()
            cm.setCookie(SITE, "mobile=no; Path=/")
            cm.flush()
        }
        val view = web
        web = null
        if (view == null) {
            onHtml("")
            return
        }
        runCatching {
            view.evaluateJavascript(
                "(function(){try{return document.documentElement.outerHTML||''}catch(e){return ''}})()"
            ) { raw ->
                val html = runCatching { JSONTokener(raw).nextValue() as? String }.getOrNull().orEmpty()
                onHtml(html)
                handler.postDelayed({ destroy(view) }, 80)
            }
        }.onFailure {
            onHtml("")
            handler.postDelayed({ destroy(view) }, 120)
        }
    }

    fun submit(input: LoginInput) {
        val view = web ?: return
        if (ui.submitting) return
        epoch++
        awaiting = true
        ui = ui.copy(submitting = true, error = null)
        Diag.log(
            "login",
            "表单提交 userLen=" + input.username.length + " q=" + input.questionId +
                " code=" + input.seccode.isNotEmpty() + " secqaa=" + input.secanswer.isNotEmpty()
        )
        view.evaluateJavascript(LoginGate.submitJs(input)) { raw ->
            val v = runCatching { JSONTokener(raw).nextValue() as? String }.getOrNull() ?: raw.orEmpty()
            if (v.contains("noform")) {
                awaiting = false
                ui = ui.copy(submitting = false, error = "登录表单已经失效，正在重新打开", formReady = false)
                extractTries = 0
                view.loadUrl(LoginGate.LOGIN_URL)
            }
        }
    }

    fun refreshCaptcha() {
        val view = web ?: return
        captchaFetched = false
        captchaUrl = ""
        imageTries = 0
        ui = ui.copy(seccode = null, seccodeGen = ui.seccodeGen + 1)
        Diag.log("login", "刷新验证码")
        view.evaluateJavascript(LoginGate.refreshJs(seccodeHash)) {
            extractTries = 0
            scheduleExtract(800)
        }
    }

    fun retry() {
        val view = web ?: return
        awaiting = false
        extractTries = 0
        imageTries = 0
        captchaUrl = ""
        captchaFetched = false
        ui = ui.copy(
            formReady = false,
            submitting = false,
            error = null,
            status = "正在读取登录页…",
            seccode = null
        )
        view.loadUrl(LoginGate.LOGIN_URL)
    }

    fun useWeb() {
        ui = ui.copy(native = false)
        Diag.log("login", "切换到网页登录")
    }

    fun useForm() {
        awaiting = false
        extractTries = 0
        ui = ui.copy(native = true, formReady = false, submitting = false, status = "正在读取登录页…", error = null)
        Diag.log("login", "切换到表单登录")
        scheduleExtract(300)
    }

    /** 网页模式右上角 ✓：确认 Cookie 或页面里已经登录，再交回主流程。 */
    fun confirmDone() {
        if (!account.loginPage) return
        if (currentAuth() != null) {
            onComplete()
            return
        }
        LoginGate.webHasLogout(web) { logged ->
            if (logged || currentAuth() != null) onComplete()
            else toast("还没有检测到登录状态，请先完成登录")
        }
    }

    private fun client(): WebViewClient = object : WebViewClient() {
        override fun onRenderProcessGone(
            view: WebView?,
            detail: android.webkit.RenderProcessGoneDetail?
        ): Boolean {
            Diag.log("login", "渲染进程退出 didCrash=" + (detail?.didCrash() ?: false))
            if (view != null) destroy(view)
            handler.removeCallbacks(poller)
            web = null
            account.loginPage = false
            ui = LoginUiModel()
            toast("网页渲染进程被系统回收，已退回应用")
            return true
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            Diag.log("login", "page finished " + url)
            epoch++
            scheduleExtract()
        }
    }

    private val poller = object : Runnable {
        override fun run() {
            if (!account.loginPage) return
            if (!prompted && ui.native) {
                if (awaiting && authUpdated()) succeed()
            } else if (!prompted) {
                LoginGate.webHasLogout(web) { logged ->
                    if (!account.loginPage || prompted) return@webHasLogout
                    if (logged || authUpdated()) {
                        account.loginPrompted = true
                        Diag.log("login", "检测到登录成功 authUpdated=" + authUpdated() + " dom=" + logged)
                        askReturn()
                    }
                }
            }
            handler.postDelayed(this, 900)
        }
    }

    private fun currentAuth(): String? =
        Accounts.authToken(CookieManager.getInstance().getCookie(SITE))
            ?: Accounts.authToken(CookieManager.getInstance().getCookie(SITE + "/"))

    private fun authUpdated(): Boolean {
        val cur = currentAuth()
        return cur != null && cur != initialAuth
    }

    private fun scheduleExtract(delayMs: Long = 700) {
        val stamp = epoch
        val token = ++extractToken
        handler.postDelayed({
            if (token != extractToken || stamp != epoch || !account.loginPage) return@postDelayed
            extract()
        }, delayMs)
    }

    private fun extract() {
        val view = web ?: return
        if (!ui.native && !awaiting) return
        val stamp = epoch
        view.evaluateJavascript(LoginGate.EXTRACT_JS) { raw ->
            if (stamp != epoch || !account.loginPage) return@evaluateJavascript
            val sheet = LoginGate.parse(raw)
            if (awaiting && (sheet.loggedIn || authUpdated())) {
                succeed()
                return@evaluateJavascript
            }
            if (!awaiting && sheet.loggedIn && authUpdated() && !prompted) {
                account.loginPrompted = true
                askReturn()
                return@evaluateJavascript
            }
            if (sheet.challenge) {
                extractTries = 0
                // 默认登录方式固定为表单登录：以前这里一遇到站点挑战就把 native 改成 false，
                // 于是每次打开都落到网页登录。现在只提示一次，切不切网页由用户点右上角决定。
                if (ui.native && !challengeNoticed) {
                    challengeNoticed = true
                    toast("站点要求安全验证，若表单没有验证码，可点右上角切到网页登录")
                    Diag.log("login", "遇到站点验证，保持表单登录")
                }
                return@evaluateJavascript
            }
            if (!sheet.ready) {
                val failure = LoginGate.failureText(sheet.message)
                if (awaiting && failure != null) {
                    awaiting = false
                    ui = ui.copy(submitting = false, error = failure, formReady = false, status = "")
                    Diag.log("login", "表单登录失败 " + failure)
                    extractTries = 0
                    view.loadUrl(LoginGate.LOGIN_URL)
                    return@evaluateJavascript
                }
                extractTries++
                if (extractTries < 8) {
                    ui = ui.copy(status = ui.status.ifBlank { "正在读取登录页…" })
                    scheduleExtract(500)
                    return@evaluateJavascript
                }
                ui = ui.copy(
                    formReady = false,
                    submitting = false,
                    status = "没有读到登录表单",
                    error = failure
                )
                return@evaluateJavascript
            }
            extractTries = 0
            if (sheet.seccodeHash.isNotBlank()) seccodeHash = sheet.seccodeHash
            val failure = LoginGate.failureText(sheet.message)
            val needImage = sheet.seccodeHash.isNotBlank() || sheet.seccodeUrl.isNotBlank() || sheet.seccodePng != null
            var gen = ui.seccodeGen
            var seccode = ui.seccode
            if (sheet.seccodeUrl.isNotBlank() && sheet.seccodeUrl != captchaUrl) {
                captchaUrl = sheet.seccodeUrl
                captchaFetched = false
                imageTries = 0
                gen++
                seccode = sheet.seccodePng
            }
            if (sheet.seccodePng != null) {
                seccode = sheet.seccodePng
                imageTries = 0
            }
            val firstForm = !ui.formReady
            ui = ui.copy(
                formReady = true,
                status = "",
                submitting = false,
                error = failure ?: ui.error,
                questions = sheet.questions.ifEmpty { ui.questions },
                seccode = seccode,
                seccodeGen = gen,
                secqaa = sheet.secqaaText,
                hasSeccode = needImage,
                hasSecqaa = sheet.secqaaText.isNotBlank() || sheet.secqaaHash.isNotBlank()
            )
            if (failure != null) awaiting = false
            if (needImage && seccode == null) {
                imageTries++
                if (!captchaFetched && sheet.seccodeUrl.isNotBlank() && imageTries >= 3) {
                    captchaFetched = true
                    val imageEpoch = epoch
                    LoginGate.loadImage(sheet.seccodeUrl, view.settings.userAgentString) { bytes ->
                        if (imageEpoch != epoch || !account.loginPage || bytes == null || bytes.size < 32) return@loadImage
                        if (android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) == null) return@loadImage
                        ui = ui.copy(seccode = bytes, hasSeccode = true)
                    }
                }
                if (imageTries < 8) scheduleExtract(500)
            }
            if (firstForm) {
                Diag.log(
                    "login",
                    "读到登录表单 seccode=" + needImage + " secqaa=" + ui.hasSecqaa +
                        " questions=" + sheet.questions.size
                )
            }
        }
    }

    private fun succeed() {
        if (prompted || !account.loginPage) return
        account.loginPrompted = true
        awaiting = false
        Diag.log("login", "表单登录成功")
        handler.post { onComplete() }
    }

    private fun askReturn() {
        android.app.AlertDialog.Builder(activity)
            .setTitle("已获取到登录信息")
            .setMessage("检测到登录 Cookie，是否返回首页并刷新帖子列表？")
            .setPositiveButton("返回首页") { d, _ -> d.dismiss(); onComplete() }
            .setNegativeButton("继续浏览") { d, _ -> d.dismiss() }
            .setCancelable(false)
            .show()
    }

    private fun destroy(view: WebView?) {
        if (view == null) return
        runCatching { (view.parent as? ViewGroup)?.removeView(view) }
        runCatching { view.destroy() }
    }
}
