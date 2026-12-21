package com.gamemale.client

/**
 * 每日签到：签到页只用来取 formhash；成败以 qiandao 回包为准。
 *
 * 源站按钮走 ajaxget GET
 * `plugin.php?id=k_misign:sign&operation=qiandao&formhash=...&format=empty`。
 * 实测回包是 Discuz XML：
 * - 本次成功：`<root><![CDATA[]]></root>`
 * - 今天已签：`<root><![CDATA[今日已签]]></root>`
 *
 * 「今日签到之星」是当天首位签到用户，未签到页也会出现，不能当作本人已签。
 */
internal object DailySign {

    private val formHashRe = Regex("""name="formhash" value="([^"]+)"""")
    private val cdataRe = Regex("""<!\[CDATA\[(.*?)\]\]>""", setOf(RegexOption.DOT_MATCHES_ALL))

    fun formHash(html: String?): String? =
        html?.let { formHashRe.find(it)?.groupValues?.get(1)?.trim() }?.takeIf { it.isNotEmpty() }

    fun challenge(html: String): Boolean =
        listOf("Just a moment", "challenge-platform", "cf-chl", "站点安全验证")
            .any { html.contains(it, ignoreCase = true) }

    fun qiandaoUrl(formhash: String): String =
        SITE + "plugin.php?id=k_misign:sign&operation=qiandao&formhash=" + formhash + "&format=empty"

    /** 空 CDATA / 空正文视为本次成功；「今日已签」视为今天已经完成。 */
    fun succeeded(body: String?): Boolean {
        if (body == null) return false
        val payload = payload(body)
        if (payload.isEmpty()) return true
        return payload.contains("今日已签")
    }

    /** 抽出 XML CDATA；没有 CDATA 时退回去掉标签后的正文。 */
    fun payload(body: String): String {
        val raw = cdataRe.find(body)?.groupValues?.get(1) ?: body
        return raw.replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
    }
}
