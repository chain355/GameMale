package com.gamemale.client

import org.jsoup.Jsoup

/**
 * 每日任务里的社交类动作：访问空间、打招呼（poke）与日志表态（click）。
 * 三者都只有电脑版页面才有入口，请求走直连并带上 mobile=no。
 *
 * 访问空间与打招呼共用脚本里的三个固定 UID，访问在打招呼之前：
 * 直接 GET space-uid-{uid}.html，登录态下打开即算访问到。
 *
 * 打招呼沿用油猴脚本的三个固定对象：先 GET 弹窗表单页
 * （home.php?mod=spacecp&ac=poke&op=send&uid=..&inajax=1，返回 CDATA 包着的表单），
 * 解析出表单后原样 POST；成功回包里会调用 succeedhandle_propokehk_*。
 *
 * 表态日志：日志列表（do=blog&view=all&catid=14）每页 8 篇，进详情页取
 * #click_div 里第一个表态链接（带本篇专属 hash，必须现取），GET 后站点返回
 * 提示页，含「表态成功」才计数；已表态的日志跳过，凑满 10 篇为止。
 */
object DailySocial {

    /** 打招呼对象：与脚本一致的三个固定 UID。 */
    val POKE_UIDS = listOf("730713", "62445", "61832")
    const val POKE_TARGET = 3
    const val SPACE_TARGET = 3
    const val STANCE_TARGET = 10
    /** 表态最多翻的列表页数与最多尝试的日志数，避免已表态太多时无限翻页。 */
    const val STANCE_MAX_PAGES = 6
    const val STANCE_MAX_TRIES = 40

    fun blogListUrl(page: Int): String =
        SITE + "home.php?mod=space&do=blog&view=all&catid=14&page=" + page

    /** 手动打招呼入口：第一个对象的空间页，浏览器里点「打招呼」即可。 */
    val POKE_MANUAL_URL: String = SITE + "space-uid-" + POKE_UIDS.first() + ".html"

    fun spaceUrl(uid: String): String = SITE + "space-uid-" + uid + ".html"

    /** 空间页在登录态下打开，并且页面属于这个 UID，才算访问到。 */
    fun spaceReached(html: String?, uid: String): Boolean {
        if (html.isNullOrBlank()) return false
        if (html.contains("Just a moment") || html.contains("challenge-platform") || html.contains("cf-chl")) {
            return false
        }
        if (!html.contains("action=logout")) return false
        return html.contains("space-uid-" + uid) || html.contains("uid=" + uid)
    }

    fun pokeFormUrl(uid: String): String =
        SITE + "home.php?mod=spacecp&ac=poke&op=send&uid=" + uid +
            "&handlekey=propokehk_" + uid + "&inajax=1"

    /** 解析打招呼弹窗表单（action 已绝对化，iconid 取页面默认勾选的那一项）。 */
    fun pokeForm(html: String?): FormDef? {
        if (html.isNullOrBlank()) return null
        return Site.parseFormByAction(html, "ac=poke")
    }

    /**
     * 打招呼是否发送成功。Discuz 的 ajax 回包成功时调用 succeedhandle_*、
     * 失败时调用 errorhandle_*；表单页自身只有 succeedhandle 的函数定义，
     * 所以先剔除定义再找调用，避免把表单页误判成成功回包。
     */
    fun pokeSucceeded(html: String?): Boolean {
        if (html.isNullOrBlank()) return false
        if (html.contains("errorhandle_")) return false
        val body = html.replace(Regex("function\\s+succeedhandle_\\w+"), "")
        if (body.contains("succeedhandle_")) return true
        val plain = plainText(html)
        if (plain.isBlank()) return false
        val fail = listOf("未登录", "请先登录", "没有权限", "无权", "失败", "错误", "Just a moment")
        if (fail.any { plain.contains(it) }) return false
        return plain.contains("成功") || plain.contains("已发送")
    }

    /** 日志列表页里每篇日志的详情链接（dl.bbda dt a），去重保序。 */
    fun blogLinks(html: String?): List<String> {
        if (html.isNullOrBlank()) return emptyList()
        val doc = runCatching { Jsoup.parse(html, SITE) }.getOrNull() ?: return emptyList()
        val out = ArrayList<String>()
        for (a in doc.select("dl.bbda dt a")) {
            val href = a.absUrl("href").ifBlank { a.attr("href") }
            if (!href.startsWith("http")) continue
            if (!out.contains(href)) out.add(href)
        }
        return out
    }

    /** 日志详情页第一个表态链接（#click_div a，带本篇 hash）。 */
    fun clickUrl(html: String?, baseUrl: String): String? {
        if (html.isNullOrBlank()) return null
        val doc = runCatching { Jsoup.parse(html, baseUrl) }.getOrNull() ?: return null
        val a = doc.selectFirst("#click_div a[href]") ?: return null
        val href = a.absUrl("href").ifBlank { a.attr("href") }
        return href.takeIf { it.startsWith("http") }
    }

    enum class StanceResult { Success, Already, Failed, Unknown }

    /**
     * 表态回包判定：提示页含「表态成功」才算数；「已经表过态」这类跳过该篇；
     * 未登录/无权限等明确拒绝记 Failed，其余 Unknown（跳过但不中断整体）。
     */
    fun stanceResult(html: String?): StanceResult {
        if (html.isNullOrBlank()) return StanceResult.Unknown
        val plain = plainText(html).replace(Regex("\\s+"), "")
        if (plain.contains("表态成功")) return StanceResult.Success
        if (plain.contains("已经表") || plain.contains("已表态") || plain.contains("重复表态")) {
            return StanceResult.Already
        }
        val fail = listOf("未登录", "请先登录", "没有权限", "无权", "Just a moment", "验证")
        if (fail.any { plain.contains(it) }) return StanceResult.Failed
        return StanceResult.Unknown
    }

    private fun plainText(html: String): String = runCatching {
        Jsoup.parse(Site.unwrapCdata(html)).text()
    }.getOrDefault(html)
}
