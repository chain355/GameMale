package com.gamemale.client

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import java.net.URLEncoder

/** 积分明细里的单个积分项（金币、旅程、血液……）。 */
data class CreditBalance(
    val name: String,
    val amount: String,
    val unit: String,
    val iconUrl: String = ""
)

/** 「我的积分」页顶部的积分明细汇总。 */
data class CreditSummary(
    val balances: List<CreditBalance>,
    val total: String,
    val formula: String
)

/** 积分记录里的一行积分变更，例如 旅程 +1 / 血液 -34。 */
data class CreditChange(
    val name: String,
    val amount: String,
    val positive: Boolean
)

/** 积分记录里的单条记录。detailUrl 非空时表示详情里的帖子链接可跳转。 */
data class CreditLogRecord(
    val opName: String,
    val changes: List<CreditChange>,
    val detailText: String,
    val detailUrl: String?,
    val time: String
)

/** 积分记录的查询条件，值与站点表单字段保持一致。 */
data class CreditFilter(
    val exttype: String = "0",
    val income: String = "0",
    val optype: String = "",
    val starttime: String = "",
    val endtime: String = ""
) {
    fun formBody(): String {
        val pairs = listOf(
            "exttype" to exttype,
            "starttime" to starttime,
            "endtime" to endtime,
            "income" to income,
            "optype" to optype,
            "search" to "true"
        )
        return pairs.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
    }
}

data class CreditFilterOptions(
    val exttypes: List<Pair<String, String>>,
    val incomes: List<Pair<String, String>>,
    val optypes: List<Pair<String, String>>
) {
    fun usable(): Boolean = exttypes.isNotEmpty() && incomes.isNotEmpty() && optypes.isNotEmpty()

    companion object {
        /** 站点积分记录页当前提供的选项；页面解析失败时兜底。 */
        fun defaults(): CreditFilterOptions = CreditFilterOptions(
            exttypes = listOf(
                "0" to "不限", "1" to "旅程", "2" to "金币", "3" to "血液",
                "4" to "追随", "5" to "咒术", "6" to "知识", "7" to "灵魂", "8" to "堕落"
            ),
            incomes = listOf("0" to "不限", "-1" to "支出", "1" to "收入"),
            optypes = listOf(
                "" to "请选择操作类型",
                "TRC" to "任务奖励", "RTC" to "悬赏主题", "RAC" to "最佳答案",
                "MRC" to "道具随机获取", "BMC" to "购买道具", "TFR" to "转账转出",
                "RCV" to "转账接收", "CEC" to "积分兑换", "ECU" to "UCenter积分兑换支出",
                "SAC" to "出售附件", "BAC" to "购买附件", "PRC" to "帖子被评分",
                "RSC" to "帖子评分", "STC" to "出售主题", "BTC" to "购买主题",
                "AFD" to "购买积分", "UGP" to "购买扩展用户组", "RPC" to "举报奖惩",
                "ACC" to "参与活动", "RCT" to "回帖奖励", "RCA" to "回帖中奖",
                "RCB" to "返还回帖奖励积分", "CDC" to "卡密充值", "RGC" to "回收红包",
                "BGC" to "埋下红包", "AGC" to "获得红包", "RKC" to "竞价排名",
                "BME" to "购买勋章", "RPR" to "后台积分奖惩", "RPZ" to "后台积分奖惩清零",
                "FCP" to "付费版块", "BGR" to "创建群组"
            )
        )
    }
}

data class CreditLogPage(
    val records: List<CreditLogRecord>,
    val pages: List<Pair<Int, String>>,
    val pageNo: Int,
    val pageCount: Int,
    val options: CreditFilterOptions,
    val pageUrl: String = Points.LOG_URL
)

/** 积分页面的 UI 状态（MainActivity 持有，跨页面切换保留）。 */
data class PointsState(
    val summary: CreditSummary? = null,
    val logPage: CreditLogPage? = null,
    val options: CreditFilterOptions = CreditFilterOptions.defaults(),
    val filter: CreditFilter = CreditFilter(),
    val summaryLoading: Boolean = false,
    val logLoading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val logError: String? = null,
    val needLogin: Boolean = false
) {
    val initialLoading: Boolean
        get() = summary == null && logPage == null && (summaryLoading || logLoading)
}

/**
 * 积分明细 / 积分记录解析与请求。
 * 页面与字段取自站点「设置 - 积分」的电脑版模板：
 * - 我的积分：home.php?mod=spacecp&ac=credit&op=base
 * - 积分记录：home.php?mod=spacecp&ac=credit&op=log（查询条件走 POST：exttype/starttime/endtime/income/optype/search）
 */
object Points {
    const val BASE_URL = SITE + "home.php?mod=spacecp&ac=credit&op=base"
    const val LOG_URL = SITE + "home.php?mod=spacecp&ac=credit&op=log"

    fun fetchSummary(cb: (Result<String>) -> Unit) {
        HttpFetch.getPage(BASE_URL, fresh = true, cb = cb)
    }

    /**
     * 拉取积分记录。默认条件且第一页走 GET（和直接打开站点页面一致），
     * 带条件或翻页走站点表单同款 POST；page 放在查询串里，条件放在表单里。
     */
    fun fetchLog(filter: CreditFilter, page: Int, cb: (Result<String>) -> Unit) {
        val safePage = page.coerceAtLeast(1)
        val url = if (safePage > 1) LOG_URL + "&page=" + safePage else LOG_URL
        if (filter == CreditFilter()) {
            HttpFetch.getPage(url, fresh = true, cb = cb)
        } else {
            HttpFetch.postForm(url, filter.formBody(), LOG_URL, cb)
        }
    }

    fun isLoginPage(html: String): Boolean {
        if (parseSummary(html) != null) return false
        return html.contains("action=login") || html.contains("请先登录") || html.contains("立即登录")
    }

    fun parseSummary(html: String): CreditSummary? {
        val doc = Jsoup.parse(html, SITE)
        val lis = doc.select("ul.creditl li")
        if (lis.isEmpty()) return null
        val balances = ArrayList<CreditBalance>()
        var total = ""
        var formula = ""
        for (li in lis) {
            val emText = li.selectFirst("em")?.text()?.trim().orEmpty()
                .trimEnd(':', '：', ' ')
            if (emText.isEmpty()) continue
            val full = li.text().trim()
            val rest = full.substringAfter(emText, "").trim().trimStart(':', '：').trim()
            if (emText == "积分") {
                val m = Regex("^([+-]?[\\d,]+(?:\\.\\d+)?)\\s*(.*)$").find(rest)
                total = m?.groupValues?.get(1)?.replace(",", "") ?: rest.takeWhile { it.isDigit() || it == '-' }
                formula = li.selectFirst("span.xg1")?.text()?.trim()?.removeSurrounding("(", ")")
                    ?.replace(Regex("\\s+"), " ")
                    ?: m?.groupValues?.get(2)?.trim().orEmpty()
            } else {
                val m = Regex("^([+-]?[\\d,]+(?:\\.\\d+)?)\\s*(.*)$").find(rest)
                val amount = m?.groupValues?.get(1)?.replace(",", "") ?: rest
                val unit = m?.groupValues?.get(2)?.trim().orEmpty()
                val icon = li.selectFirst("img")?.absUrl("src").orEmpty()
                balances.add(CreditBalance(emText, amount, unit, icon))
            }
        }
        if (balances.isEmpty() && total.isEmpty()) return null
        return CreditSummary(balances, total, formula)
    }

    fun parseLog(html: String): CreditLogPage? {
        val doc = Jsoup.parse(html, SITE)
        val form = doc.selectFirst("form:has(select#exttype)")
            ?: doc.selectFirst("form:has(select[name=exttype])")
        val tables = doc.select("table.dt")
        val table = tables.firstOrNull { t ->
            t.select("tr").any { it.select("td").size >= 4 }
        } ?: return null
        val records = ArrayList<CreditLogRecord>()
        for (tr in table.select("tr")) {
            val tds = tr.select("td")
            if (tds.size < 4) continue
            val opTd = tds[0]
            val changeTd = tds[1]
            val detailTd = tds[2]
            val timeTd = tds[3]
            val opName = opTd.selectFirst("a")?.text()?.trim()
                ?.takeIf { it.isNotEmpty() } ?: opTd.text().trim()
            val time = timeTd.text().trim()
            if (opName.isEmpty() && time.isEmpty()) continue
            val changes = parseChanges(changeTd)
            val detailAnchor = detailTd.selectFirst("a[href]")
            val detailUrl = threadUrlFromLogHref(detailAnchor?.absUrl("href"))
            val detailText = detailAnchor?.text()?.trim()?.takeIf { it.isNotEmpty() }
                ?: detailTd.text().trim()
            records.add(CreditLogRecord(opName, changes, detailText, detailUrl, time))
        }
        val options = parseOptions(form)
        val (pages, pageNo, pageCount, currentUrl) = parsePagination(doc)
        return CreditLogPage(records, pages, pageNo, pageCount, options, currentUrl)
    }

    private fun parseChanges(td: Element): List<CreditChange> {
        val out = ArrayList<CreditChange>()
        val pending = StringBuilder()
        for (node in td.childNodes()) {
            when (node) {
                is TextNode -> pending.append(node.text())
                is Element -> when (node.normalName()) {
                    "br" -> pending.setLength(0)
                    "span" -> {
                        val delta = node.text().trim()
                        val name = pending.toString().trim()
                        if (name.isNotEmpty() && delta.isNotEmpty()) {
                            val positive = delta.startsWith("+") || node.hasClass("xi1")
                            out.add(CreditChange(name, delta, positive))
                        }
                        pending.setLength(0)
                    }
                    else -> pending.append(node.text())
                }
            }
        }
        return out
    }

    private fun parseOptions(form: Element?): CreditFilterOptions {
        val base = CreditFilterOptions.defaults()
        if (form == null) return base
        fun opts(selectId: String, name: String): List<Pair<String, String>> {
            val select = form.selectFirst("select#$selectId") ?: form.selectFirst("select[name=$name]")
                ?: return emptyList()
            val list = select.select("option").map { opt ->
                opt.attr("value").trim() to opt.text().trim()
            }
            return list
        }
        val ext = opts("exttype", "exttype").ifEmpty { base.exttypes }
        val inc = opts("income", "income").ifEmpty { base.incomes }
        val op = opts("optype", "optype").ifEmpty { base.optypes }
        return CreditFilterOptions(ext, inc, op)
    }

    private fun parsePagination(doc: org.jsoup.nodes.Document): Quadruple {
        val pg = doc.selectFirst("div.pg") ?: doc.selectFirst(".pg")
        val pageNo = pg?.selectFirst("strong")?.text()?.trim()?.toIntOrNull() ?: 1
        val byNo = LinkedHashMap<Int, String>()
        pg?.select("a[href]")?.forEach { a ->
            val text = a.text().trim()
            val n: Int = text.toIntOrNull()
                ?: (if (a.hasClass("last")) text.filter { it.isDigit() }.toIntOrNull() else null)
                ?: return@forEach
            if (n > 0) byNo[n] = a.absUrl("href")
        }
        val blob = pg?.text().orEmpty()
        val fromBlob = Regex("/\\s*(\\d+)\\s*页").find(blob)?.groupValues?.get(1)?.toIntOrNull()
        val maxLink = byNo.keys.maxOrNull() ?: 1
        val pageCount = maxOf(fromBlob ?: 1, maxLink, pageNo)
        val pages = (1..pageCount).map { n ->
            n to (byNo[n]?.takeIf { it.startsWith("http") }
                ?: (LOG_URL + (if (n > 1) "&page=" + n else "")))
        }
        val currentUrl = byNo[pageNo] ?: LOG_URL
        return Quadruple(pages, pageNo, pageCount, currentUrl)
    }

    private data class Quadruple(
        val pages: List<Pair<Int, String>>,
        val pageNo: Int,
        val pageCount: Int,
        val currentUrl: String
    )

    fun pageOf(url: String): Int =
        Regex("[?&]page=(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull() ?: 1

    fun threadUrlFromLogHref(href: String?): String? {
        if (href.isNullOrBlank()) return null
        val tid = Regex("[?&](?:ptid|tid)=(\\d+)").find(href)?.groupValues?.get(1)
            ?: Regex("thread-(\\d+)").find(href)?.groupValues?.get(1)
            ?: return null
        return SITE + "thread-" + tid + "-1-1.html"
    }
}
