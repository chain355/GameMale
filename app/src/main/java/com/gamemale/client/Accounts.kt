package com.gamemale.client

import android.content.Context
import android.webkit.CookieManager
import android.webkit.ValueCallback
import java.io.File

/**
 * 多账号：每个账号保存一份 Cookie 头字符串（name=value; ...），
 * 切换账号 = 清空 CookieManager 再把那份 Cookie 写回去。
 * 站点 Cookie 没有可靠的"多份会话"机制，所以只能这样整份换。
 */
object Accounts {

    data class Acc(
        val id: String,
        val name: String,
        val avatar: String,
        val cookie: String
    )

    private const val FILE = "accounts.tsv"
    private const val SITE = "https://www.gamemale.com"
    private const val SEP = "\t"
    private val AUTH_COOKIE_RE = Regex("(?:^|;\\s*)([A-Za-z0-9_]*auth)=([^;]*)")

    /** 论坛真实 UID 为正整数（不含 13 位毫秒时间戳兜底串）。 */
    fun isValidUid(id: String?): Boolean =
        !id.isNullOrBlank() && id.length in 1..10 && id[0] != '0' && id.all(Char::isDigit)

    /** 提取 Discuz 登录态核心 *_auth 值；无有效登录态时返回 null。 */
    fun authToken(cookie: String?): String? {
        if (cookie.isNullOrBlank()) return null
        for (m in AUTH_COOKIE_RE.findAll(cookie)) {
            val v = m.groupValues[2].trim()
            if (v.isNotEmpty() && !v.equals("deleted", ignoreCase = true)) return v
        }
        return null
    }

    fun hasAuth(cookie: String?): Boolean = authToken(cookie) != null

    private fun file(ctx: Context) = File(ctx.filesDir, FILE)

    fun currentId(ctx: Context): String? =
        runCatching { File(ctx.filesDir, "current_account.txt").readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }

    fun setCurrent(ctx: Context, id: String?) {
        runCatching {
            val f = File(ctx.filesDir, "current_account.txt")
            if (id.isNullOrBlank()) f.delete() else f.writeText(id)
        }
    }

    fun load(ctx: Context): MutableList<Acc> {
        val out = ArrayList<Acc>()
        val f = file(ctx)
        if (!f.exists()) return out
        runCatching {
            f.readLines().forEach { line ->
                if (line.isBlank()) return@forEach
                val p = line.split(SEP)
                if (p.size >= 4) out.add(Acc(p[0], p[1], p[2], p[3]))
            }
        }
        return out
    }

    fun saveAll(ctx: Context, list: List<Acc>) {
        runCatching {
            file(ctx).writeText(list.joinToString("\n") { a ->
                listOf(a.id, a.name, a.avatar, a.cookie).joinToString(SEP)
            })
        }
    }

    fun upsert(ctx: Context, acc: Acc): MutableList<Acc> {
        val list = load(ctx)
        val i = list.indexOfFirst { it.id == acc.id }
        if (i >= 0) list[i] = acc else list.add(acc)
        saveAll(ctx, list)
        return list
    }

    fun remove(ctx: Context, id: String): MutableList<Acc> {
        val list = load(ctx)
        list.removeAll { it.id == id }
        saveAll(ctx, list)
        return list
    }

    /** 当前 CookieManager 里的登录 Cookie 串 */
    fun capture(): String = CookieManager.getInstance().getCookie(SITE).orEmpty()

    private fun writeCookiePairs(cm: CookieManager, cookie: String) {
        val pairs = cookie.split(";").map { it.trim() }.filter { it.contains("=") }
        for (p in pairs) {
            val name = p.substringBefore('=').trim()
            if (name.equals("mobile", ignoreCase = true) || name.endsWith("_mobile", ignoreCase = true)) {
                continue
            }
            val attrs = if (name.startsWith("__Host-") || name.startsWith("__Secure-")) {
                "; Path=/; Secure"
            } else {
                "; Path=/"
            }
            runCatching { cm.setCookie(SITE, p + attrs) }
        }
        runCatching { cm.setCookie(SITE, "mobile=no; Path=/") }
    }

    /** 冷启动发现登录 Cookie 丢失时直接补写，不调异步 removeAllCookies，避免与首屏请求竞态或误清 cf_clearance。 */
    fun restoreMissing(cookie: String) {
        val cm = CookieManager.getInstance()
        writeCookiePairs(cm, cookie)
        runCatching { cm.flush() }
    }

    /** 用一份 Cookie 串整体替换当前 CookieManager 内容 */
    fun apply(cookie: String, done: () -> Unit) {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies {
            writeCookiePairs(cm, cookie)
            cm.flush()
            android.os.Handler(android.os.Looper.getMainLooper()).post(done)
        }
    }

    fun clear(done: () -> Unit) {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(ValueCallback<Boolean> {
            runCatching { cm.setCookie(SITE, "mobile=no; Path=/") }
            cm.flush()
            android.os.Handler(android.os.Looper.getMainLooper()).post(done)
        })
    }
}
