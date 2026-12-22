package com.gamemale.client

import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** 给 Cookie 串补上电脑版模板标记（mobile=no），已有则原样返回。 */
internal fun mergeDesktopCookie(raw: String?): String {
    val base = raw.orEmpty().trim().trimEnd(';')
    if (base.split(';').any { it.trim().startsWith("mobile=") }) return base
    return if (base.isEmpty()) "mobile=no" else base + "; mobile=no"
}

/**
 * 直连模拟请求：不经过隐藏 WebView，直接按浏览器的方式构造 HTTP 请求。
 *
 * 适用场景是接口式动作（每日签到、抽卡、打招呼、表态这类 GET/POST）：
 * 每个请求独立构造、独立连接，不存在 WebView 单实例排队时的串页问题，
 * 速度也快得多。登录 Cookie 每次请求现从 CookieManager 取（账号切换后即时生效），
 * 站点回写的 Set-Cookie 同步回 CookieManager，和 WebView 保持同一份会话。
 *
 * 打开帖子、版块列表仍走 Fetcher 的 WebView：那边要靠真实页面环境
 * 过 Cloudflare 验证和等脚本把 DOM 补齐。预览图预取改走这里，
 * 和打开帖子并行，互不抢那一个隐藏 WebView。
 *
 * 所有请求在单条后台线程上串行执行，避免同一时刻对站点并发轰炸；
 * 回调统一切回主线程。
 */
object HttpFetch {

    private val main = Handler(Looper.getMainLooper())
    private val pool = Executors.newSingleThreadExecutor { r ->
        Thread(r, "gm-http").apply { isDaemon = true }
    }

    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    fun get(url: String, referer: String = SITE, cb: (Result<String>) -> Unit) {
        request("GET", url, null, referer, cb)
    }

    fun postForm(url: String, body: String, referer: String = SITE, cb: (Result<String>) -> Unit) {
        request("POST", url, body, referer, cb)
    }

    private fun request(
        method: String,
        url: String,
        body: String?,
        referer: String,
        cb: (Result<String>) -> Unit
    ) {
        pool.execute {
            val started = System.currentTimeMillis()
            val result = runCatching { execute(method, url, body, referer) }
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
    private fun execute(method: String, url: String, body: String?, referer: String): Triple<Int, String, Int> {
        var current = url
        var currentMethod = method
        var currentBody = body
        var code = 0
        var text = ""
        var hops = 0
        for (hop in 0 until 6) {
            hops = hop
            val conn = open(current, currentMethod, currentBody, referer)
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
            current = runCatching { URL(URL(current), loc).toString() }.getOrDefault(loc)
            currentMethod = "GET"
            currentBody = null
        }
        if (code !in 200..299) throw IOException("HTTP " + code)
        return Triple(code, text, hops)
    }

    private fun open(url: String, method: String, body: String?, referer: String): HttpURLConnection {
        return (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = 20_000
            readTimeout = 25_000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Referer", referer)
            setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
            setRequestProperty("Cookie", mergeDesktopCookie(CookieManager.getInstance().getCookie(SITE)))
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
