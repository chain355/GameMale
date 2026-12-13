package com.gamemale.client

import org.jsoup.Jsoup
import kotlin.math.floor

/** 每日任务提示里一行的阶段：进行中、成功、失败，或补充说明。 */
enum class DailyPhase { Running, Success, Failed, Info }

/** 每日任务提示里的一行；可选一个「点击前往原站」动作。 */
data class DailyMessage(
    val text: String,
    val actionText: String? = null,
    val actionUrl: String? = null,
    val phase: DailyPhase = DailyPhase.Info
)

/**
 * 血液献祭：抽卡结束后读取当前血液余额，估算能换多少积分。
 *
 * 站点兑换比例是 1 积分 = 34.5 血液，但不足 1 积分时按「血液满 34 可兑换 1 积分」
 * 给补齐提示。页面地址优先从抽卡页里的「血液献祭 / 积分兑换」链接发现，
 * 找不到时回退到 Discuz 的积分兑换页。
 */
object BloodOffering {
    const val RATE = 34.5
    const val MIN_BLOOD = 34
    const val EXCHANGE_URL = SITE + "home.php?mod=spacecp&ac=credit&op=exchange"
    val FALLBACKS = listOf(EXCHANGE_URL, SITE + "home.php?mod=spacecp&ac=credit")

    data class Quote(
        val blood: Int,
        val points: Int,
        val neededForOne: Int,
        val url: String
    )

    fun quote(blood: Int, url: String): Quote {
        // 正常按 34.5 滴 / 积分向下取整；不足 1 积分但已满 34 滴时，
        // 按站点「血液满 34 可兑换 1 积分」的保底规则算作 1 积分。
        val raw = floor(blood / RATE).toInt()
        val points = if (raw < 1 && blood >= MIN_BLOOD) 1 else raw
        val needed = (MIN_BLOOD - blood).coerceAtLeast(0)
        return Quote(blood, points, needed, url)
    }

    fun message(q: Quote): DailyMessage {
        return if (q.points >= 1) {
            DailyMessage(
                "当前剩余血液 ${q.blood} 滴，可兑换 ${q.points} 积分。",
                "点击前往原站兑换",
                q.url
            )
        } else {
            DailyMessage(
                "当前剩余血液 ${q.blood} 滴，还差 ${q.neededForOne} 滴即可兑换 1 积分（血液满 34 滴可兑换 1 积分）。"
            )
        }
    }

    /** 从抽卡页导航里找「血液献祭」或「积分兑换」入口；没有就返回 null。 */
    fun findUrl(html: String?, baseUrl: String): String? {
        if (html.isNullOrBlank()) return null
        val doc = runCatching { Jsoup.parse(html, baseUrl) }.getOrNull() ?: return null
        for (a in doc.select("a[href]")) {
            val text = a.text().replace(Regex("\\s+"), " ").trim()
            if (text.isEmpty()) continue
            val hit = text.contains("血液献祭") ||
                (text.contains("献祭") && text.contains("血液")) ||
                text.contains("积分兑换") ||
                (text.contains("兑换") && text.contains("积分"))
            if (!hit) continue
            val href = a.absUrl("href").ifBlank { a.attr("href") }
            if (href.startsWith("http")) return href
        }
        return null
    }

    /**
     * 从页面里读血液余额。优先读 name/id 带 blood/score3 的输入框，再读
     * 「血液：123」「123 滴血液」这类文案；带「奖励」的行跳过，避免把抽卡
     * 记录里的「积分奖励：10 血液」当成余额。
     */
    fun parseBlood(html: String?): Int? {
        if (html.isNullOrBlank()) return null
        val doc = runCatching { Jsoup.parse(html) }.getOrNull() ?: return null

        for (input in doc.select("input")) {
            val key = (input.attr("name") + " " + input.id() + " " + input.attr("class")).lowercase()
            if (!key.contains("blood") && !key.contains("score3")) continue
            val n = number(input.attr("value")) ?: continue
            if (n >= 0) return n
        }

        val patterns = listOf(
            Regex("(?:当前|剩余|可用|拥有|我的|账户|账号)?\\s*血液\\s*(?:余额|数量|剩余)?\\s*[:：]\\s*([0-9][0-9,]*)\\s*(?:滴)?"),
            Regex("(?:当前|剩余|可用|拥有|我的|账户|账号)\\s*(?:血液)?\\s*[:：]?\\s*([0-9][0-9,]*)\\s*(?:滴)?\\s*血液"),
            Regex("([0-9][0-9,]*)\\s*(?:滴)?\\s*血液\\s*(?:余额|剩余|可用)"),
            Regex("血液\\s*(?:余额|剩余|可用)\\s*[:：]?\\s*([0-9][0-9,]*)")
        )
        val text = doc.text().replace(Regex("\\s+"), " ")
        for (p in patterns) {
            for (m in p.findAll(text)) {
                val around = text.substring(
                    (m.range.first - 12).coerceAtLeast(0),
                    (m.range.last + 13).coerceAtMost(text.length)
                )
                if (around.contains("奖励")) continue
                val n = number(m.groupValues[1]) ?: continue
                if (n >= 0) return n
            }
        }

        // 兜底：逐个元素看，跳过带「奖励」的节点
        for (el in doc.getAllElements()) {
            val t = el.text().replace(Regex("\\s+"), " ").trim()
            if (t.isEmpty() || t.contains("奖励") || !t.contains("血液")) continue
            for (p in patterns) {
                val m = p.find(t) ?: continue
                val n = number(m.groupValues[1]) ?: continue
                if (n >= 0) return n
            }
        }
        return null
    }

    private fun number(raw: String?): Int? =
        raw?.replace(",", "")?.trim()?.toIntOrNull()

    /**
     * 兑换页表单。密码框 name=password、值为空，页面里没有哈希；
     * 提交时按表单原文带上用户输入的登录密码。
     * 每次只兑 1 个目标积分：站点按 ratio 和 15% 税取整，1 旅程的成本是 floor(34.5)=34 滴，
     * 比一次兑多个更能把 0.5 舍掉。
     */
    data class ExchangePlan(
        val action: String,
        val formhash: String,
        val toCredits: String,
        val toTitle: String,
        val fromCredits: String,
        val fromTitle: String,
        val cost: Int,
        val outi: String
    ) {
        fun timesFor(blood: Int): Int = if (cost <= 0) 0 else blood / cost

        fun body(amount: Int, password: String): String {
            val fields = listOf(
                "formhash" to formhash,
                "operation" to "exchange",
                "exchangesubmit" to "true",
                "outi" to outi,
                "exchangeamount" to amount.toString(),
                "tocredits" to toCredits,
                "fromcredits" to fromCredits,
                "password" to password,
                "exchangesubmit_btn" to "true"
            )
            return fields.joinToString("&") { (k, v) ->
                java.net.URLEncoder.encode(k, "UTF-8") + "=" +
                    java.net.URLEncoder.encode(v, "UTF-8")
            }
        }
    }

    fun exchangePlan(html: String?): ExchangePlan? {
        if (html.isNullOrBlank()) return null
        val doc = runCatching { Jsoup.parse(html, SITE) }.getOrNull() ?: return null
        val form = doc.selectFirst("#exchangeform") ?: return null
        if (form.selectFirst("input[type=password][name=password]") == null) return null
        val action = form.absUrl("action").ifBlank { EXCHANGE_URL }
        val formhash = form.selectFirst("input[name=formhash]")?.attr("value").orEmpty()
        if (formhash.isBlank()) return null
        val to = pickOption(form.selectFirst("select[name=tocredits]"), "旅程") ?: return null
        val from = pickOption(form.selectFirst("select[name=fromcredits]"), "血液") ?: return null
        val tax = Regex("积分交易税\\s*([0-9.]+)\\s*%").find(doc.text())
            ?.groupValues?.get(1)?.toDoubleOrNull()?.div(100.0) ?: 0.15
        val cost = creditCost(to.third, from.third, tax)
        if (cost <= 0) return null
        val outi = form.selectFirst("input[name=outi]")?.attr("value").orEmpty().ifBlank { "0" }
        return ExchangePlan(action, formhash, to.first, to.second, from.first, from.second, cost, outi)
    }

    /** 与兑换页 exchangecalcredit 一致：目标 ratio 更小用向上取整，否则向下取整，再乘交易税。 */
    fun creditCost(toRatio: Int, fromRatio: Int, tax: Double): Int {
        if (fromRatio <= 0) return 0
        val raw = toRatio.toDouble() / fromRatio * (1.0 + tax)
        val n = if (toRatio < fromRatio) kotlin.math.ceil(raw) else kotlin.math.floor(raw)
        return n.toInt()
    }

    enum class ExchangeResult { Success, Failed, Unknown }

    fun exchangeResult(html: String?): ExchangeResult {
        if (html.isNullOrBlank()) return ExchangeResult.Unknown
        if (html.contains("errorhandle_")) return ExchangeResult.Failed
        val body = html.replace(Regex("function\\s+succeedhandle_\\w+"), "")
        val plain = runCatching { Jsoup.parse(Site.unwrapCdata(body)).text() }.getOrDefault(body)
            .replace(Regex("\\s+"), "")
        val fail = listOf("密码错误", "密码不正确", "积分不足", "无法兑换", "不能兑换", "失败", "请填写")
        if (fail.any { plain.contains(it) }) return ExchangeResult.Failed
        if (body.contains("succeedhandle_") || plain.contains("兑换成功") || plain.contains("成功兑换")) {
            return ExchangeResult.Success
        }
        return ExchangeResult.Unknown
    }

    private fun pickOption(select: org.jsoup.nodes.Element?, title: String): Triple<String, String, Int>? {
        if (select == null) return null
        val options = select.select("option")
        val chosen = options.firstOrNull { it.attr("title") == title || it.text().contains(title) }
            ?: options.firstOrNull()
            ?: return null
        val ratio = chosen.attr("ratio").toIntOrNull() ?: return null
        val value = chosen.attr("value")
        if (value.isBlank()) return null
        val name = chosen.attr("title").ifBlank { chosen.text() }.trim()
        return Triple(value, name, ratio)
    }
}
