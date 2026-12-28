package com.gamemale.client

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.icons.CouiIcons
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBarSurface
import kotlinx.coroutines.launch
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/** 消息中心的一条列表项（私信会话或提醒）。 */
data class MessageEntry(
    val key: String,
    val title: String,
    val spans: List<MessageSpan>,
    val avatar: String = "",
    val date: String = "",
    val unread: Boolean = false,
    val primaryUrl: String = "",
    val pmUid: String = "",
    /** 提醒类消息里的「批准申请」入口（好友申请）。 */
    val approveUrl: String = "",
    /** 提醒类消息里的「回打招呼」入口。 */
    val replyUrl: String = "",
    /** 提醒类消息里的「忽略/标为已读」链接。 */
    val ignoreUrl: String = "",
    /** 列表页里的全局 formhash，弹窗表单缺字段时兜底。 */
    val formHash: String = "",
    val senderUid: String = "",
    /** 好友申请在页面标记里已显示为已批准（本地批准记录另由 approvedKeys 管理）。 */
    val approved: Boolean = false,
)

data class MessageSpan(val text: String, val url: String = "")

/** 好友批准 / 回打招呼弹窗表单里的一个单选项。 */
data class ActionChoice(
    val name: String,
    val value: String,
    val label: String = "",
    val selected: Boolean = false,
)

/** 弹窗表单里的一个文本输入项。 */
data class ActionText(
    val name: String,
    val label: String = "",
    val value: String = "",
    val multiline: Boolean = false,
)

/** 从站点 popup 页解析出来的操作表单（好友批准 / 回打招呼）。 */
data class ActionForm(
    val action: String,
    val hidden: List<Pair<String, String>> = emptyList(),
    val choices: List<ActionChoice> = emptyList(),
    val texts: List<ActionText> = emptyList(),
    val submitName: String = "",
    val submitValue: String = "",
)

/** 消息提醒卡片上「批准申请」/「回打招呼」弹窗的当前状态。 */
data class NoticeActionState(
    val kind: String,
    val entryKey: String,
    val title: String,
    val loading: Boolean = false,
    val error: String? = null,
    val form: ActionForm? = null,
    val sending: Boolean = false,
)

/** 消息页解析出的新消息/未读数信息。 */
data class MessageMeta(
    val hasNewTitle: Boolean = false,
    /** leaf index -> 未读数 */
    val leafCounts: Map<Int, Int> = emptyMap(),
    /** category -> 未读数 */
    val categoryCounts: Map<Int, Int> = emptyMap(),
    /** 页面是否包含消息/提醒导航链接（可据此把缺席的括号数视为 0）。 */
    val navFound: Boolean = false,
)

data class MessageListData(
    val entries: List<MessageEntry> = emptyList(),
    val page: Int = 1,
    val pageCount: Int = 1,
    val emptyText: String = "",
)

data class MessageDetailItem(
    val key: String,
    val sender: String,
    val avatar: String,
    val date: String,
    val spans: List<MessageSpan>,
    val senderUid: String = "",
    /** 是否为我方发出的私信。 */
    val own: Boolean = false,
)

data class MessageDetailData(
    val uid: String = "",
    val name: String = "",
    val items: List<MessageDetailItem> = emptyList(),
    val sendAction: String = "",
    val formHash: String = "",
    val topUid: String = "",
)

/** 消息页状态（MainActivity 持有，切换页面后保留）。 */
data class MessagesState(
    val category: Int = 0,
    val subIndex: Int = 0,
    /** 每个叶子列表当前停留的页码。 */
    val leafPages: Map<Int, Int> = emptyMap(),
    val pages: Map<String, MessageListData> = emptyMap(),
    val loadingUrl: String? = null,
    val errors: Map<String, String> = emptyMap(),
    val needLogin: Boolean = false,
    val detail: MessageDetailData? = null,
    val detailUid: String = "",
    val detailLoadingUid: String? = null,
    val detailError: String? = null,
    val detailSending: Boolean = false,
    val detailSendNonce: Int = 0,
    /** 正在下拉刷新的列表 URL，用于驱动刷新动画。 */
    val refreshingUrl: String? = null,
    val readKeys: Set<String> = emptySet(),
    /** 已批准过的好友申请 key；服务端页面仍保留旧申请时把按钮显示为不可点的「已批准」。 */
    val approvedKeys: Set<String> = emptySet(),
    /** 各叶子消息列表的未读数（解析自消息页标签后的括号数字 + 本地未读条目兜底）。 */
    val unreadLeaves: Map<Int, Int> = emptyMap(),
    /** 五个大分类的未读数。 */
    val unreadCategories: Map<Int, Int> = emptyMap(),
    /** 首页标题曾出现「【新消息】」/ 消息页解析出未读时为 true。 */
    val hasNewMessage: Boolean = false,
    /** 用户点了「全部标为已读」；服务端未读尚未刷新期间先压住旧未读与首页红点。 */
    val localReadAll: Boolean = false,
    /** 当前打开的好友批准/回打招呼弹窗。 */
    val noticeAction: NoticeActionState? = null,
) {
    val unreadTotal: Int
        get() = maxOf(unreadCategories.values.sum(), unreadLeaves.values.sum())
}

data class MessageLeaf(
    val index: Int,
    val category: Int,
    val sub: Int,
    val label: String,
    val baseUrl: String,
)

object Messages {
    const val CATEGORY_PM = 0
    const val CATEGORY_INTERACTIVE = 1
    const val CATEGORY_POST = 2
    const val CATEGORY_SYSTEM = 3
    const val CATEGORY_APP = 4

    /** 顶部分段选择器：五个分类都用两字，避免窄屏截断。 */
    val categoryLabels = listOf("私信", "互动", "帖子", "系统", "应用")

    /** 每个分类下的细分消息类型（顺序、名称与站点页面一致）。 */
    val subEntries: List<List<Pair<String, String>>> = listOf(
        listOf(
            "私人" to "do=pm&filter=privatepm",
            "公共" to "do=pm&filter=announcepm",
        ),
        listOf(
            "打招呼" to "do=notice&view=interactive&type=poke",
            "好友" to "do=notice&view=interactive&type=friend",
            "留言" to "do=notice&view=interactive&type=wall",
            "评论" to "do=notice&view=interactive&type=comment",
            "挺你" to "do=notice&view=interactive&type=click",
            "分享" to "do=notice&view=interactive&type=sharenotice",
        ),
        listOf(
            "帖子" to "do=notice&view=mypost&type=post",
            "点评" to "do=notice&view=mypost&type=pcomment",
            "活动" to "do=notice&view=mypost&type=activity",
            "悬赏" to "do=notice&view=mypost&type=reward",
            "商品" to "do=notice&view=mypost&type=goods",
            "提到我的" to "do=notice&view=mypost&type=at",
        ),
        listOf("系统提醒" to "do=notice&view=system"),
        listOf("应用提醒" to "do=notice&view=app"),
    )

    /** 所有可横划切换的叶子列表（分类+细分类型）。 */
    val leaves: List<MessageLeaf> = buildList {
        var index = 0
        subEntries.forEachIndexed { category, subs ->
            subs.forEachIndexed { sub, (label, query) ->
                add(MessageLeaf(index++, category, sub, label, SITE + "home.php?mod=space&" + query))
            }
        }
    }

    private val firstLeafByCategory = IntArray(subEntries.size) { cat ->
        leaves.indexOfFirst { it.category == cat }.coerceAtLeast(0)
    }

    fun firstLeafIndex(category: Int): Int =
        firstLeafByCategory.getOrElse(category) { 0 }

    fun leafIndex(category: Int, sub: Int): Int {
        val list = subEntries.getOrNull(category) ?: return 0
        val s = sub.coerceIn(0, list.lastIndex.coerceAtLeast(0))
        return leaves.indexOfFirst { it.category == category && it.sub == s }.coerceAtLeast(0)
    }

    fun leafOf(category: Int, sub: Int): MessageLeaf =
        leaves.getOrElse(leafIndex(category, sub)) { leaves.first() }

    fun subLabels(category: Int): List<String> =
        subEntries.getOrNull(category)?.map { it.first }.orEmpty()

    fun url(category: Int, subIndex: Int, page: Int = 1): String =
        urlOfLeaf(leafIndex(category, subIndex), page)

    fun urlOfLeaf(leafIndex: Int, page: Int = 1): String {
        val base = leaves.getOrElse(leafIndex) { leaves.first() }.baseUrl
        return if (page > 1) base + "&page=" + page else base
    }

    fun detailUrl(uid: String): String =
        SITE + "home.php?mod=space&do=pm&subop=view&touid=" + uid

    /** 个人主页「发短消息」链接对应的独立写信页，用于空白会话获取发送表单。 */
    fun composeUrl(uid: String): String =
        SITE + "home.php?mod=spacecp&ac=pm&op=showmsg&handlekey=showmsg_" + uid +
            "&touid=" + uid + "&pmid=0&daterange=2"

    fun isLoginPage(html: String): Boolean {
        // Discuz 未登录时 discuz_uid 恒为 0；登录后的空消息页也会命中 .emp / do=pm 等页面标记。
        if (Regex("discuz_uid\\s*=\\s*['\"]?0['\"]?").containsMatchIn(html)) return true
        if (html.contains("id=\"pmlist_") || html.contains("notice=\"") ||
            html.contains("class=\"emp\"") || html.contains("暂时没有提醒内容")
        ) return false
        if (html.contains("mod=space&do=pm") || html.contains("mod=space&do=notice")) return false
        return html.contains("action=login") || html.contains("mod=logging") ||
            html.contains("请先登录") || html.contains("立即登录")
    }

    /** 校验拿到的确实是消息列表页，避免网络异常时把 WebView 错误页解析成「暂无消息」。 */
    fun looksLikeMessageList(html: String): Boolean {
        if (html.length < 8000) return false
        if (html.contains("chrome-error://") || html.contains("webkit-error-page")) return false
        val hasNav = html.contains("do=pm") || html.contains("do=notice") || html.contains("myprompt_menu")
        val hasShell = html.contains("class=\"appl\"") || html.contains("class=\"tbn\"") ||
            html.contains("id=\"pmform\"") || html.contains("id=\"pmlist_") ||
            html.contains("notice=\"") || html.contains("class=\"emp\"")
        return hasNav && hasShell
    }

    fun parseList(html: String, url: String): MessageListData {
        val doc = Jsoup.parse(html, SITE)
        val isPm = url.contains("do=pm")
        val entries = if (isPm) parsePmList(doc) else parseNoticeList(doc)
        val empty = doc.selectFirst(".emp")?.text()?.trim().orEmpty()
        val (page, pageCount) = parsePager(doc)
        return MessageListData(entries, page, pageCount, empty)
    }

    private fun parsePmList(doc: org.jsoup.nodes.Document): List<MessageEntry> {
        val out = ArrayList<MessageEntry>()
        val dls = doc.select("dl[id^=pmlist_]")
        for (dl in dls) {
            val plid = dl.attr("id").removePrefix("pmlist_")
            val ptm = dl.selectFirst("dd.ptm") ?: continue
            val contactLink = ptm.selectFirst("a[href*=space-uid]")
            val contact = contactLink?.text()?.trim().orEmpty()
            val uid = Regex("space-uid-(\\d+)").find(contactLink?.absUrl("href").orEmpty())
                ?.groupValues?.get(1).orEmpty()
            val avatar = dl.selectFirst("dd.m img")?.absUrl("src").orEmpty()
            val date = ptm.selectFirst(".xg1")?.text()?.trim().orEmpty()
            val clone = ptm.clone()
            clone.select(".o, .pm_o, .xg1, input").remove()
            val spans = collectSpans(clone, startAfterFirstBr = true, skipClass = "xi2")
            val preview = spans.joinToString("") { it.text }.trim()
            val title = contact.ifBlank { "私信" }
            val unread = dl.selectFirst(".newpm_avt") != null
            out.add(
                MessageEntry(
                    key = "pm:$plid",
                    title = title,
                    spans = spans.ifEmpty { listOf(MessageSpan(preview)) },
                    avatar = avatar,
                    date = date,
                    unread = unread,
                    pmUid = uid,
                )
            )
        }
        return out
    }

    private fun parseNoticeList(doc: org.jsoup.nodes.Document): List<MessageEntry> {
        val out = ArrayList<MessageEntry>()
        // 坛友互动页的 dl 带有插件生成的重复 id，解析器会保留前面的 pokeQuery_* / friendQuery_*，
        // 但 notice 属性一直都在；仅匹配 id 会整页解析为空。
        val docFormHash = doc.selectFirst("input[name=formhash]")?.attr("value").orEmpty()
        val dls = doc.select("dl[notice], dl[id^=notice_]")
        for (dl in dls) {
            val id = dl.attr("notice").ifBlank { dl.attr("id").removePrefix("notice_") }
            val body = dl.selectFirst("dd.ntc_body") ?: continue
            val senderAnchor = body.selectFirst("a.xi2")
            val sender = senderAnchor?.text()?.trim().orEmpty()
            val senderUid = body.selectFirst("a[href*=space-uid]")
                ?.absUrl("href")
                ?.let { Regex("space-uid-(\\d+)").find(it)?.groupValues?.get(1) }
                .orEmpty()
            val avatar = dl.selectFirst("dd.m.avt img")?.absUrl("src").orEmpty()
            val dateEl = dl.selectFirst("dt span.xg1")
            val date = (dateEl?.selectFirst("span[title]")?.text().orEmpty().ifBlank {
                dateEl?.text().orEmpty()
            }).trim()
            // 动作链接在正文本体里，克隆前先取出来；回打招呼 / 批准申请要在原生弹窗里复现。
            val actionLinks = dl.select("a[href]").mapNotNull { a ->
                val href = a.absUrl("href").ifBlank { a.attr("href") }
                if (href.isBlank() || href.startsWith("javascript")) null else href
            }
            val approveUrl = actionLinks.firstOrNull {
                it.contains("ac=friend") && it.contains("op=add")
            }.orEmpty()
            val replyUrl = actionLinks.firstOrNull {
                it.contains("ac=poke") && it.contains("op=reply")
            }.orEmpty()
            val ignoreUrl = actionLinks.firstOrNull { it.contains("op=ignore") }.orEmpty()
            val dlText = dl.text()
            val approved = approveUrl.isNotBlank() && (
                dlText.contains("已批准") || dlText.contains("已同意") ||
                    dl.selectFirst("a.disabled, .disabled") != null
                )
            val clone = body.clone()
            // 屏蔽/忽略/回打招呼/批准申请是动作按钮，不属于消息正文，也不应当成超链接展示。
            clone.select("a.d, a.xw1, a.lit").remove()
            for (a in clone.select("a")) {
                val href = a.absUrl("href")
                if (href.contains("op=ignore") || href.contains("op=reply") ||
                    href.contains("ac=friend") || href.contains("ac=common&op=ignore") ||
                    href.isBlank() || href.startsWith("javascript")
                ) a.remove()
            }
            val spans = collectSpans(clone, skipClass = "xi2").ifEmpty {
                listOf(MessageSpan(body.text().trim()))
            }
            val primary = spans.firstOrNull { it.url.isNotBlank() }?.url.orEmpty()
            val title = sender.ifBlank { "系统提醒" }
            // 好友申请页的 dl 没有 new/unread class（Discuz 好友申请是 pending 记录，只有接受/忽略后消失），
            // 之前一律按已读展示；带「批准申请」的待处理申请视为未读。
            val unread = !approved && (dl.classNames().any {
                it.equals("new", true) || it.equals("unread", true)
            } || dl.selectFirst(".new") != null || approveUrl.isNotBlank())
            out.add(
                MessageEntry(
                    key = "notice:$id",
                    title = title,
                    spans = spans,
                    avatar = avatar,
                    date = date,
                    unread = unread,
                    primaryUrl = primary,
                    approveUrl = approveUrl,
                    replyUrl = replyUrl,
                    ignoreUrl = ignoreUrl,
                    formHash = docFormHash,
                    senderUid = senderUid,
                    approved = approved,
                )
            )
        }
        return out
    }

    private fun queryMap(url: String): Map<String, String> {
        val q = url.substringAfter('?', "").substringBefore('#')
        if (q.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (part in q.split('&')) {
            val i = part.indexOf('=')
            if (i <= 0) continue
            val k = runCatching { java.net.URLDecoder.decode(part.substring(0, i), "UTF-8") }.getOrDefault(part.substring(0, i))
            val v = runCatching { java.net.URLDecoder.decode(part.substring(i + 1), "UTF-8") }.getOrDefault(part.substring(i + 1))
            out[k] = v
        }
        return out
    }

    /** 把消息页里的链接匹配到具体叶子（do/filter/view/type 全匹配）。 */
    fun leafIndexOfUrl(url: String): Int {
        val q = queryMap(url)
        if (q["do"].isNullOrBlank()) return -1
        return leaves.indexOfFirst { leaf ->
            val lq = queryMap(leaf.baseUrl)
            lq.isNotEmpty() && lq.all { (k, v) -> q[k] == v }
        }
    }

    /** 把消息页里的链接匹配到五个大分类之一。 */
    fun categoryOfUrl(url: String): Int {
        val q = queryMap(url)
        return when {
            q["do"] == "pm" -> CATEGORY_PM
            q["do"] == "notice" && q["view"] == "interactive" -> CATEGORY_INTERACTIVE
            q["do"] == "notice" && q["view"] == "mypost" -> CATEGORY_POST
            q["do"] == "notice" && q["view"] == "system" -> CATEGORY_SYSTEM
            q["do"] == "notice" && q["view"] == "app" -> CATEGORY_APP
            else -> -1
        }
    }

    /** 首页/任意页面标题上是否出现站点给的「【新消息】」标记。 */
    fun titleHasNewMessage(html: String): Boolean {
        val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .find(html)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "").orEmpty()
        return title.contains("新消息") || title.contains("【新消息】")
    }

    /**
     * 解析消息页里的未读数：
     * 1) 页面标签链接文案尾部的 (N)（如 消息(2)、好友(1)）；
     * 2) Discuz 头部的 prompt_news_N / notice_* 元素；
     * 3) 标题里的【新消息】。
     */
    fun parseMeta(html: String): MessageMeta {
        val doc = runCatching { Jsoup.parse(html, SITE) }.getOrNull() ?: return MessageMeta()
        val hasNew = titleHasNewMessage(html)
        val leafCounts = LinkedHashMap<Int, Int>()
        val catCounts = LinkedHashMap<Int, Int>()
        var navFound = false
        val trailing = Regex("^(.*?)\\s*[（(]\\s*(\\d+)\\s*[)）]\\s*$")
        for (a in doc.select("a[href]")) {
            val href = a.absUrl("href").ifBlank { a.attr("href") }
            val q = queryMap(href)
            val isMsgLink = q["do"] == "pm" ||
                (q["do"] == "notice" && q["view"] in listOf("interactive", "mypost", "system", "app"))
            if (!isMsgLink) continue
            navFound = true
            val txt = a.text().replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
            val count = trailing.matchEntire(txt)?.groupValues?.get(2)?.toIntOrNull() ?: 0
            val leaf = leafIndexOfUrl(href)
            if (leaf >= 0) {
                if (count > 0) leafCounts[leaf] = maxOf(leafCounts[leaf] ?: 0, count)
                else if (leaf !in leafCounts) leafCounts[leaf] = 0
            } else {
                val cat = categoryOfUrl(href)
                if (cat >= 0) {
                    if (count > 0) catCounts[cat] = maxOf(catCounts[cat] ?: 0, count)
                    else if (cat !in catCounts) catCounts[cat] = 0
                }
            }
        }
        // 头部提醒小图标：class 里的数字或元素文字里的数字。
        for (em in doc.select("em[class*=notice_], em[class*=prompt_]")) {
            val cls = em.className()
            val n = em.text().trim().toIntOrNull()
                ?: Regex("prompt_news_(\\d+)").find(cls)?.groupValues?.get(1)?.toIntOrNull()
                ?: continue
            if (n <= 0) continue
            val cat = when {
                cls.contains("news") || cls.contains("notice_pm") -> CATEGORY_PM
                cls.contains("mypost") -> CATEGORY_POST
                cls.contains("interactive") -> CATEGORY_INTERACTIVE
                cls.contains("system") -> CATEGORY_SYSTEM
                cls.contains("app") -> CATEGORY_APP
                else -> -1
            }
            if (cat >= 0) catCounts[cat] = maxOf(catCounts[cat] ?: 0, n)
        }
        // 用叶子未读数补齐分类总数（页面只给了细分类括号时）。
        for (cat in subEntries.indices) {
            val sum = leafCounts.filter { (idx, n) -> n > 0 && leaves.getOrNull(idx)?.category == cat }.values.sum()
            if (sum > 0) catCounts[cat] = maxOf(catCounts[cat] ?: 0, sum)
        }
        return MessageMeta(hasNew, leafCounts.filterValues { it > 0 }, catCounts.filterValues { it > 0 }, navFound)
    }

    /** 站点 popup GET 页（好友批准 / 回打招呼）里解析出可提交表单。 */
    fun parseActionForm(rawHtml: String, baseUrl: String): ActionForm? {
        val html = Site.unwrapCdata(rawHtml)
        val doc = runCatching { Jsoup.parse(html, baseUrl) }.getOrNull() ?: return null
        val candidates = doc.select("form").filter { f ->
            val action = f.attr("action")
            f.id() != "scbar_form" && !action.contains("search.php") &&
                (action.contains("spacecp") || f.selectFirst("input[name=formhash]") != null)
        }
        val form = candidates.firstOrNull { it.attr("method").equals("post", true) }
            ?: candidates.firstOrNull() ?: return null
        val action = form.absUrl("action").ifBlank { baseUrl }
        if (action.isBlank()) return null
        val hidden = ArrayList<Pair<String, String>>()
        val choices = ArrayList<ActionChoice>()
        val texts = ArrayList<ActionText>()
        val radioGroups = LinkedHashMap<String, MutableList<ActionChoice>>()
        for (el in form.select("input[name]")) {
            val type = el.attr("type").lowercase()
            val name = el.attr("name")
            when (type) {
                "radio" -> {
                    val forLabel = el.id().takeIf { it.isNotBlank() }?.let { id ->
                        form.selectFirst("label[for=$id]")
                    }
                    val siblingLabel = el.nextElementSibling()?.takeIf { it.tagName().equals("label", true) }
                    val labelEl = el.parents().firstOrNull { it.tagName().equals("label", true) }
                        ?: forLabel ?: siblingLabel
                        ?: el.parents().firstOrNull { it.hasClass("col-xs-6") || it.tagName() == "li" }
                    var label = labelEl?.text()?.replace('\u00A0', ' ')?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
                    if (label.isBlank()) label = el.parent()?.text()?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
                    radioGroups.getOrPut(name) { ArrayList() }.add(
                        ActionChoice(name, el.attr("value"), label.take(40), el.hasAttr("checked"))
                    )
                }
                "checkbox" -> if (el.hasAttr("checked")) hidden.add(name to el.attr("value"))
                "hidden" -> hidden.add(name to el.attr("value"))
                "text", "search", "tel", "email", "url", "number", "password" -> {
                    val tr = el.parents().firstOrNull { it.tagName() == "tr" }
                    val label = tr?.selectFirst("th")?.text()?.trim().orEmpty()
                        .ifBlank { el.attr("placeholder") }
                        .ifBlank { "内容" }
                    texts.add(ActionText(name, label, el.attr("value"), false))
                }
                else -> {}
            }
        }
        for ((_, list) in radioGroups) choices.addAll(list)
        for (ta in form.select("textarea[name]")) {
            val tr = ta.parents().firstOrNull { it.tagName() == "tr" }
            val label = tr?.selectFirst("th")?.text()?.trim().orEmpty().ifBlank { "内容" }
            texts.add(ActionText(ta.attr("name"), label, ta.text(), true))
        }
        for (sel in form.select("select[name]")) {
            val name = sel.attr("name")
            val opts = sel.select("option")
            for (opt in opts) {
                choices.add(ActionChoice(name, opt.attr("value"), opt.text().trim(), opt.hasAttr("selected")))
            }
        }
        val btn = form.selectFirst("button[type=submit], button:not([type]), input[type=submit]")
        val submitName = btn?.attr("name").orEmpty()
        val submitValue = when {
            btn == null -> ""
            btn.tagName().equals("input", true) -> btn.attr("value").ifBlank { "提交" }
            else -> btn.attr("value").ifBlank { "1" }
        }
        return ActionForm(action, hidden, choices, texts, submitName, submitValue)
    }

    /** popup 页拿不到 form 时的兜底：直接向原动作 URL 提交 formhash + 默认提交键。 */
    fun fallbackActionForm(actionUrl: String, kind: String, formHash: String): ActionForm {
        val submit = if (kind == "friend_add") "friendsubmit" else "pokesubmit"
        return ActionForm(
            action = actionUrl,
            hidden = if (formHash.isBlank()) emptyList() else listOf("formhash" to formHash),
            submitName = submit,
            submitValue = "true",
        )
    }

    fun buildActionBody(
        form: ActionForm,
        choices: Map<String, String>,
        texts: Map<String, String>,
    ): String {
        val overridden = form.choices.map { it.name }.toSet() + form.texts.map { it.name }.toSet()
        val pairs = ArrayList<Pair<String, String>>()
        for ((k, v) in form.hidden) if (k.isNotBlank() && k !in overridden) pairs.add(k to v)
        for ((k, v) in choices) if (k.isNotBlank()) pairs.add(k to v)
        for (t in form.texts) if (t.name.isNotBlank()) pairs.add(t.name to (texts[t.name] ?: t.value))
        if (form.submitName.isNotBlank()) pairs.add(form.submitName to form.submitValue.ifBlank { "1" })
        return pairs.joinToString("&") { (k, v) ->
            java.net.URLEncoder.encode(k, "UTF-8") + "=" + java.net.URLEncoder.encode(v, "UTF-8")
        }
    }

    /** 提取操作失败后的站点提示文案。 */
    fun actionError(raw: String): String {
        val html = Site.unwrapCdata(raw)
        val plain = runCatching { Jsoup.parse(html).text() }.getOrDefault(html)
            .replace(Regex("\\s+"), " ").trim()
        val msg = runCatching {
            Jsoup.parse(html).selectFirst(".alert_error, .alert_info, #messagetext, #js_error, .error")
                ?.text()?.trim().orEmpty()
        }.getOrDefault("")
        return msg.ifBlank { plain }.take(120)
    }

    /** 判断好友批准 / 回打招呼提交结果。 */
    fun actionSucceeded(kind: String, raw: String): Boolean {
        if (kind == "poke_reply") {
            if (DailySocial.pokeSucceeded(raw)) return true
        }
        val html = Site.unwrapCdata(raw)
        val plain = runCatching { Jsoup.parse(html).text() }.getOrDefault(html)
        val bad = listOf("失败", "错误", "没有权限", "无权", "请先登录", "未登录", "验证码", "非法", "不能", "间隔")
        if (bad.any { plain.contains(it) || raw.contains(it) } && !plain.contains("成功")) return false
        if (raw.contains("errorhandle_")) return false
        if (html.contains("succeedhandle_")) return true
        if (plain.contains("成功") || plain.contains("已批准") || plain.contains("已发送") ||
            plain.contains("已添加") || plain.contains("已处理") || plain.contains("批准申请") && kind == "friend_add" && !html.contains("<form")
        ) return true
        if (html.contains("<form") && !plain.contains("成功")) return false
        return true
    }

    /** 好友申请在网页端已经批准过时，站点会返回「已经批准/已是好友」等提示。 */
    fun actionAlreadyDone(kind: String, raw: String): Boolean {
        if (kind != "friend_add") return false
        val html = Site.unwrapCdata(raw)
        val plain = runCatching { Jsoup.parse(html).text() }.getOrDefault(html)
        val text = plain + "\n" + html.replace(Regex("<[^>]+>"), " ")
        if (Regex("(已是|已经是|已经成为|已成为).{0,8}(好友|朋友)").containsMatchIn(text)) return true
        if (Regex("(互为好友|加为好友|添加为好友|是您的好友|是你的好友)").containsMatchIn(text)) return true
        return Regex("(已经|已)(批准|同意|添加|处理|通过)|(批准|同意|添加|处理|通过)过").containsMatchIn(text)
    }

    /** 站点返回明确失败提示（而不是「已经批准过」这类幂等成功）。 */
    fun actionHardFailed(raw: String): Boolean {
        val text = actionError(raw)
        val bad = listOf("失败", "错误", "没有权限", "无权", "请先登录", "未登录", "验证码", "非法", "不能", "间隔", "频繁", "无效")
        return bad.any { text.contains(it) }
    }

    fun parseDetail(html: String, uid: String, fallbackName: String): MessageDetailData {
        val doc = Jsoup.parse(html, SITE)
        val header = doc.selectFirst(".bm.bw0 .tbmu, .bm.bw0")?.text().orEmpty()
        val name = Regex("共有\\s*\\d+\\s*条与(.+?)的交谈记录").find(header)?.groupValues?.get(1)?.trim()
            ?.ifBlank { fallbackName } ?: fallbackName
        val out = ArrayList<MessageDetailItem>()
        for (dl in doc.select("dl[id^=pmlist_]")) {
            val id = dl.attr("id").removePrefix("pmlist_")
            val ptm = dl.selectFirst("dd.ptm") ?: continue
            // 自己的消息是 <span class="xi2 xw1">您</span>，对方的是指向其空间的 <a class="xw1">昵称</a>。
            val own = ptm.selectFirst(".xi2.xw1") != null
            val senderAnchor = ptm.selectFirst("a.xw1")
            val sender = ptm.selectFirst(".xi2.xw1")?.text()?.trim()?.takeIf { it.isNotBlank() }
                ?: senderAnchor?.text()?.trim()?.takeIf { it.isNotBlank() }
                ?: "您"
            val senderUid = if (own) "" else {
                Regex("space-uid-(\\d+)").find(senderAnchor?.absUrl("href").orEmpty())
                    ?.groupValues?.get(1).orEmpty()
            }
            val avatar = dl.selectFirst("dd.m img")?.absUrl("src").orEmpty()
            val date = ptm.selectFirst(".xg1")?.text()?.trim().orEmpty()
            val clone = ptm.clone()
            clone.select(".xi2.xw1, a.xw1, .xg1, .pm_o, .p_pop, .o, input").remove()
            val spans = collectSpans(clone)
            out.add(
                MessageDetailItem(
                    key = id,
                    sender = sender,
                    avatar = avatar,
                    date = date,
                    spans = spans,
                    senderUid = senderUid,
                    own = own,
                )
            )
        }
        val form = doc.select("form#pmform").firstOrNull()
            ?: doc.select("form").firstOrNull { f ->
                val act = f.attr("action")
                act.contains("ac=pm") && act.contains("op=send")
            }
        val action = form?.absUrl("action")?.ifBlank { form.attr("action") }.orEmpty()
        val formHash = form?.selectFirst("input[name=formhash]")?.attr("value").orEmpty()
        val topUid = form?.selectFirst("input[name=topmuid]")?.attr("value").orEmpty()
            .ifBlank { uid }
        return MessageDetailData(uid, name, out, action, formHash, topUid)
    }

    /** 组装私信 POST 表单（字段名与站点 pmform 一致）。 */
    fun sendBody(detail: MessageDetailData, text: String): String = listOf(
        "formhash" to detail.formHash,
        "topmuid" to detail.topUid.ifBlank { detail.uid },
        "message" to text,
        "pmsubmit" to "true",
    ).joinToString("&") { (k, v) ->
        java.net.URLEncoder.encode(k, "UTF-8") + "=" + java.net.URLEncoder.encode(v, "UTF-8")
    }

    /** 判断发送私信接口返回是否成功；Discuz 常返回 JSON/提示页或跳转页。 */
    fun sendResult(raw: String): Pair<Boolean, String> {
        val bad = listOf("抱歉", "错误", "失败", "没有权限", "不能给自己", "请勿重复", "间隔", "验证码", "非法")
        val doc = runCatching { Jsoup.parse(raw) }.getOrNull()
        val msg = doc?.selectFirst(".alert_error, .alert_info, #messagetext, .error, #js_error")
            ?.text()?.trim().orEmpty()
        if (msg.isNotBlank() && bad.any { msg.contains(it) }) return false to msg
        val cdata = Regex("<!\\[CDATA\\[(.*?)]]>", setOf(RegexOption.DOT_MATCHES_ALL))
            .find(raw)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")?.trim().orEmpty()
        if (cdata.isNotBlank() && bad.any { cdata.contains(it) }) return false to cdata.take(120)
        return true to ""
    }

    private fun parsePager(doc: org.jsoup.nodes.Document): Pair<Int, Int> {
        val pgs = doc.selectFirst(".pgs") ?: return 1 to 1
        val txt = pgs.text()
        val total = Regex("/\\s*(\\d+)\\s*页").find(txt)?.groupValues?.get(1)?.toIntOrNull()
        val maxLink = pgs.select("a[href*=page=]").mapNotNull {
            Regex("[?&]page=(\\d+)").find(it.absUrl("href"))?.groupValues?.get(1)?.toIntOrNull()
        }.maxOrNull()
        val pageCount = (total ?: maxLink ?: 1).coerceAtLeast(1)
        val cur = pgs.selectFirst("strong")?.text()?.trim()?.toIntOrNull() ?: 1
        return cur.coerceIn(1, pageCount) to pageCount
    }

    /**
     * 按 DOM 顺序抽取文本和可点击链接；跳过动作按钮、脚本和图片，保留 <br> 的语义空白。
     */
    private fun collectSpans(root: Element, startAfterFirstBr: Boolean = false, skipClass: String = ""): List<MessageSpan> {
        val out = ArrayList<MessageSpan>()
        var text = StringBuilder()
        var seenBr = !startAfterFirstBr
        fun flush() {
            if (text.isEmpty()) return
            val s = text.toString().replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
            text = StringBuilder()
            if (s.isNotEmpty()) {
                val last = out.lastOrNull()
                if (last != null && last.url.isEmpty()) {
                    out[out.lastIndex] = last.copy(text = (last.text + " " + s).trim())
                } else out.add(MessageSpan(s))
            }
        }
        fun walk(node: org.jsoup.nodes.Node) {
            when (node) {
                is org.jsoup.nodes.TextNode -> {
                    if (seenBr) text.append(node.text())
                }
                is Element -> {
                    val tag = node.tagName().lowercase()
                    if (node.hasClass("pm_o") || node.hasClass("xg1") || tag == "script" ||
                        tag == "style" || tag == "input" || tag == "img" || tag == "select"
                    ) return
                    if (skipClass.isNotBlank() && node.hasClass(skipClass)) return
                    if (tag == "br") {
                        if (!seenBr) {
                            seenBr = true
                        } else {
                            flush()
                            out.add(MessageSpan("\n"))
                        }
                        return
                    }
                    if (tag == "a") {
                        flush()
                        val href = node.absUrl("href")
                        val label = node.text().replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
                        if (seenBr && label.isNotEmpty()) {
                            if (href.isNotBlank() && !href.startsWith("javascript")) {
                                out.add(MessageSpan(label, href))
                            } else {
                                out.add(MessageSpan(label))
                            }
                        }
                        return
                    }
                    for (child in node.childNodes()) walk(child)
                }
            }
        }
        walk(root)
        flush()
        // 合并连续的换行标记，去掉开头/结尾的空行。
        val cleaned = ArrayList<MessageSpan>()
        for (s in out) {
            if (s.text == "\n") {
                if (cleaned.lastOrNull()?.text != "\n" && cleaned.isNotEmpty()) cleaned.add(s)
            } else if (s.text.isNotBlank()) cleaned.add(s)
        }
        while (cleaned.lastOrNull()?.text == "\n") cleaned.removeAt(cleaned.lastIndex)
        return cleaned
    }
}

@Composable
private fun MessageRichText(
    spans: List<MessageSpan>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = CouiTheme.colorScheme.onSurface,
    linkColor: Color = CouiTheme.colorScheme.accent,
    fontSize: Int = 14,
    maxLines: Int = Int.MAX_VALUE,
) {
    val accent = linkColor
    val openNow = rememberUpdatedState(onOpen)
    val annotated = remember(spans, accent) {
        buildAnnotatedString {
            for (span in spans) {
                if (span.text == "\n") {
                    append("\n")
                    continue
                }
                val start = length
                append(span.text)
                val end = length
                if (span.url.isNotBlank() && end > start) {
                    addStyle(
                        SpanStyle(color = accent, textDecoration = TextDecoration.Underline),
                        start,
                        end
                    )
                    addLink(
                        LinkAnnotation.Url(
                            span.url,
                            TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)),
                            LinkInteractionListener { openNow.value(span.url) }
                        ),
                        start,
                        end
                    )
                }
            }
        }
    }
    BasicText(
        text = annotated,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.5f).sp,
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun MessagesScreen(
    state: MessagesState,
    onSelectLeaf: (Int, Int) -> Unit,
    onRetry: (Int, Int) -> Unit,
    onRefresh: (Int, Int) -> Unit,
    onPage: (Int, Int, Int) -> Unit,
    onOpenEntry: (MessageEntry) -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLogin: () -> Unit,
    onNoticeAction: (MessageEntry, String) -> Unit,
    blurBg: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    val segSource = rememberCouiBackdrop()
    val leaves = Messages.leaves
    val initialLeaf = Messages.leafIndex(state.category, state.subIndex)
    val pager = rememberPagerState(
        initialPage = initialLeaf.coerceIn(0, leaves.lastIndex),
        pageCount = { leaves.size },
    )
    val scope = rememberCoroutineScope()
    val currentLeaf = leaves[pager.currentPage.coerceIn(0, leaves.lastIndex)]
    val subs = Messages.subLabels(currentLeaf.category)
    // 与发现页一致：把列表录进页面模糊源，由 OverlayScrollHeader 的连续渐变材质同时覆盖顶栏与分类标签。
    val listBlur = rememberPageBlur()
    val listBackdrop = rememberCouiBackdrop(drawSource = {
        if (listBlur.ready) drawLayer(listBlur.layer)
    })
    var headerH by remember { mutableStateOf(0.dp) }
    val listTop = if (headerH > 0.dp) headerH else LocalBarInset.current
    val overlayChrome = LocalOverlayChrome.current
    SideEffect { if (overlayChrome != null) overlayChrome.value = blurBg }
    // 外部状态（例如从消息页返回后重新打开）变化时对齐 Pager。
    LaunchedEffect(state.category, state.subIndex) {
        val target = Messages.leafIndex(state.category, state.subIndex)
        if (target != pager.currentPage && !pager.isScrollInProgress) pager.scrollToPage(target)
    }
    // 横划或点击落定后把当前分类/细分写回状态并加载该列表。
    LaunchedEffect(pager.settledPage) {
        val leaf = leaves.getOrNull(pager.settledPage) ?: return@LaunchedEffect
        if (leaf.category != state.category || leaf.sub != state.subIndex) {
            onSelectLeaf(leaf.category, leaf.sub)
        }
    }
    val categoryLabels = Messages.categoryLabels.mapIndexed { idx, label ->
        val count = state.unreadCategories[idx] ?: Messages.leaves
            .filter { it.category == idx }
            .sumOf { state.unreadLeaves[it.index] ?: 0 }
        if (count > 0) "$label($count)" else label
    }
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Box(Modifier.matchParentSize().couiBackdrop(listBackdrop))
        Box(
            Modifier
                .fillMaxSize()
                .then(if (blurBg) Modifier.capturePageBlur(listBlur) else Modifier)
        ) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                key = { leaves[it].index },
            ) { idx ->
                val leaf = leaves[idx]
                val pageNum = state.leafPages[leaf.index] ?: 1
                val url = Messages.urlOfLeaf(leaf.index, pageNum)
                MessageLeafPage(
                    leaf = leaf,
                    pageNum = pageNum,
                    url = url,
                    data = state.pages[url],
                    loading = state.loadingUrl == url,
                    error = state.errors[url],
                    needLogin = state.needLogin,
                    readKeys = state.readKeys,
                    approvedKeys = state.approvedKeys,
                    refreshing = state.refreshingUrl == url,
                    topInset = listTop,
                    onRefresh = { onRefresh(leaf.category, leaf.sub) },
                    onRetry = { onRetry(leaf.category, leaf.sub) },
                    onPage = { page -> onPage(leaf.category, leaf.sub, page) },
                    onOpenEntry = onOpenEntry,
                    onMarkRead = onMarkRead,
                    onOpenUrl = onOpenUrl,
                    onLogin = onLogin,
                    onNoticeAction = onNoticeAction,
                )
            }
        }
        OverlayScrollHeader(
            onHeight = { h -> headerH = h },
            backdrop = if (blurBg) listBackdrop else null,
        ) {
            Column(Modifier.fillMaxWidth()) {
                SegmentedControl(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    labels = categoryLabels,
                    selectedIndex = currentLeaf.category,
                    onSelected = { cat ->
                        scope.launch { pager.scrollToPage(Messages.firstLeafIndex(cat).coerceIn(0, leaves.lastIndex)) }
                    },
                    backdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null,
                    dark = CouiTheme.isDark,
                )
                // 系统/应用这类只有一个叶子列表的分类不显示细分 chiptab。
                if (subs.size > 1) DiscoverSubTabs(
                    tabs = subs.mapIndexed { index, label ->
                        val leafIdx = Messages.leafIndex(currentLeaf.category, index)
                        val count = state.unreadLeaves[leafIdx] ?: 0
                        index to if (count > 0) "$label($count)" else label
                    },
                    base = 0,
                    selected = currentLeaf.sub.coerceIn(0, subs.lastIndex.coerceAtLeast(0)),
                    backdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null,
                    onSelect = { sub ->
                        val target = Messages.leafIndex(currentLeaf.category, sub)
                        scope.launch { pager.animateScrollToPage(target.coerceIn(0, leaves.lastIndex)) }
                    },
                )
            }
        }
    }
}

@Composable
private fun MessageLeafPage(
    leaf: MessageLeaf,
    pageNum: Int,
    url: String,
    data: MessageListData?,
    loading: Boolean,
    error: String?,
    needLogin: Boolean,
    readKeys: Set<String>,
    approvedKeys: Set<String>,
    refreshing: Boolean,
    topInset: Dp,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onPage: (Int) -> Unit,
    onOpenEntry: (MessageEntry) -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLogin: () -> Unit,
    onNoticeAction: (MessageEntry, String) -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val listState = rememberLazyListState()
    DiscoverPull(
        refreshing = refreshing,
        onRefresh = onRefresh,
        atTop = { !listState.canScrollBackward },
        modifier = Modifier.fillMaxSize(),
        topInset = topInset,
    ) {
    when {
        needLogin -> {
            MessagePlaceholder("登录后查看消息") {
                Spacer(Modifier.height(12.dp))
                CouiCapsuleButton("去登录", onLogin, primary = true, modifier = Modifier.height(40.dp))
            }
        }
        error != null && (data == null || data.entries.isEmpty()) -> {
            MessagePlaceholder(error) {
                Spacer(Modifier.height(12.dp))
                CouiCapsuleButton("重试", onRetry, primary = true, modifier = Modifier.height(40.dp))
            }
        }
        data == null || (loading && data.entries.isEmpty()) -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MiniSpinner()
                    Spacer(Modifier.height(10.dp))
                    Txt("正在加载消息…", size = 13.sp, color = colors.onSurfaceVariant)
                }
            }
        }
        data.entries.isEmpty() -> {
            MessagePlaceholder(data.emptyText.ifBlank { "暂时没有消息" }) {}
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, top = topInset + 4.dp, end = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(data.entries, key = { it.key }) { entry ->
                    val approved = entry.approved || entry.key in approvedKeys
                    val isRead = !entry.unread || entry.key in readKeys || approved
                    var cardBounds by remember(entry.key) { mutableStateOf(Rect.Zero) }
                    val cardKey = if (entry.pmUid.isNotBlank()) {
                        "message-thread:${entry.pmUid}"
                    } else {
                        messageLinkBoundsKey(entry.primaryUrl)
                    }
                    Box(
                        Modifier.fillMaxWidth().onGloballyPositioned {
                            cardBounds = it.boundsInRoot()
                        }
                    ) {
                        CardBox(
                            onClick = {
                                onMarkRead(entry.key)
                                onOpenEntry(entry)
                            },
                            read = isRead,
                            boundsKey = cardKey,
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Box(
                                    Modifier.size(38.dp).clip(CircleShape).background(colors.container),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (entry.avatar.isNotBlank()) {
                                        NetImage(entry.avatar, Modifier.fillMaxSize(), crop = true)
                                    } else {
                                        IconImg(CouiIcons.Filled.Info, 22.dp, colors.onSurfaceVariant)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Txt(
                                            entry.title,
                                            modifier = Modifier.weight(1f),
                                            size = 14.sp,
                                            weight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (entry.date.isNotBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            Txt(entry.date, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                    if (entry.spans.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        MessageRichText(
                                            spans = entry.spans,
                                            onOpen = { link ->
                                                messageLinkBoundsKey(link)?.let { recordPageSpot(it, cardBounds) }
                                                onMarkRead(entry.key)
                                                onOpenUrl(link)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            fontSize = 13,
                                            maxLines = 4,
                                        )
                                    }
                                    if (entry.approveUrl.isNotBlank() || entry.replyUrl.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (entry.replyUrl.isNotBlank()) {
                                                CouiCapsuleButton(
                                                    "回打招呼",
                                                    { onNoticeAction(entry, "poke_reply") },
                                                    primary = false,
                                                    modifier = Modifier.height(32.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            if (entry.approveUrl.isNotBlank()) {
                                                if (approved) {
                                                    CouiCapsuleButton(
                                                        "已批准",
                                                        {},
                                                        primary = false,
                                                        enabled = false,
                                                        modifier = Modifier.height(32.dp)
                                                    )
                                                } else {
                                                    CouiCapsuleButton(
                                                        "批准申请",
                                                        { onNoticeAction(entry, "friend_add") },
                                                        primary = true,
                                                        modifier = Modifier.height(32.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (data.pageCount > 1) {
                    item(key = "message-pager") {
                        MessagePagerRow(pageNum, data.pageCount, onPage)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun MessagePlaceholder(text: String, extra: @Composable () -> Unit) {
    val colors = CouiTheme.colorScheme
    Box(Modifier.fillMaxSize().padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(text, size = 14.sp, color = colors.onSurfaceVariant)
            extra()
        }
    }
}

@Composable
private fun MessagePagerRow(page: Int, pageCount: Int, onPage: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CouiCapsuleButton(
            "上一页",
            { if (page > 1) onPage(page - 1) },
            primary = false,
            modifier = Modifier.height(36.dp),
        )
        Spacer(Modifier.width(12.dp))
        Txt("$page / $pageCount", size = 13.sp, color = CouiTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        CouiCapsuleButton(
            "下一页",
            { if (page < pageCount) onPage(page + 1) },
            primary = false,
            modifier = Modifier.height(36.dp),
        )
    }
}

@Composable
internal fun MessageThreadScreen(
    state: MessagesState,
    uid: String,
    name: String,
    onRetry: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenProfile: (String, String) -> Unit,
    onLogin: () -> Unit,
    onSendMessage: (String) -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val detail = state.detail?.takeIf { it.uid == uid }
    val loading = state.detailLoadingUid == uid || (detail == null && state.detailError == null)
    val error = state.detailError
    val displayName = detail?.name?.takeIf { it.isNotBlank() } ?: name.ifBlank { "对方" }
    val blurEnabled = LocalDialogBlurEnabled.current && floatingChromeAllowed()
    // 消息页同款方案：只录制正文列表，顶栏渐变模糊和底部输入栏都从这份列表采样；
    // 输入栏自身不进采样层，避免自采样递归闪退，也不与外层整页采样冲突。
    val listBlur = rememberPageBlur()
    val listBackdrop = rememberCouiBackdrop(drawSource = {
        if (listBlur.ready) drawLayer(listBlur.layer)
    })
    // 输入栏和顶栏各自持有一枚 backdrop（同一份列表采样层），避免两个组件争用同一个 renderer。
    val composerBackdrop = rememberCouiBackdrop(drawSource = {
        if (listBlur.ready) drawLayer(listBlur.layer)
    })
    val overlayChrome = LocalOverlayChrome.current
    SideEffect { if (overlayChrome != null) overlayChrome.value = blurEnabled }
    var draft by remember(uid) { mutableStateOf("") }
    var seenNonce by remember(uid) { mutableIntStateOf(state.detailSendNonce) }
    LaunchedEffect(state.detailSendNonce) {
        if (state.detailSendNonce != seenNonce) {
            seenNonce = state.detailSendNonce
            draft = ""
        }
    }
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Box(Modifier.matchParentSize().couiBackdrop(listBackdrop))
        Box(Modifier.matchParentSize().couiBackdrop(composerBackdrop))
        Box(
            Modifier
                .fillMaxSize()
                .then(if (blurEnabled) Modifier.capturePageBlur(listBlur) else Modifier)
        ) {
            Box(Modifier.fillMaxSize().background(colors.background))
            when {
                detail == null && loading -> {
                    Box(Modifier.fillMaxSize().padding(bottom = 84.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MiniSpinner()
                            Spacer(Modifier.height(10.dp))
                            Txt("正在加载消息…", size = 13.sp, color = colors.onSurfaceVariant)
                        }
                    }
                }
                detail == null && error != null -> {
                    Box(Modifier.fillMaxSize().padding(bottom = 84.dp)) {
                        MessagePlaceholder(error) {
                            Spacer(Modifier.height(12.dp))
                            CouiCapsuleButton("重试", onRetry, primary = true, modifier = Modifier.height(40.dp))
                        }
                    }
                }
                detail == null -> {
                    Box(Modifier.fillMaxSize().padding(bottom = 84.dp)) { MessagePlaceholder("暂时没有消息") {} }
                }
                detail.items.isEmpty() -> {
                    Box(Modifier.fillMaxSize().padding(bottom = 84.dp)) { MessagePlaceholder("暂时没有消息") {} }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
                        contentPadding = PaddingValues(
                            start = 12.dp, top = LocalBarInset.current + 8.dp, end = 12.dp, bottom = 110.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(detail.items, key = { it.key }) { item ->
                            val own = item.own || (item.senderUid.isBlank() && item.sender == "您")
                            var cardBounds by remember(item.key) { mutableStateOf(Rect.Zero) }
                            var avatarBounds by remember(item.key) { mutableStateOf(Rect.Zero) }
                            val primaryKey = item.spans.firstNotNullOfOrNull { span ->
                                messageLinkBoundsKey(span.url)
                            }
                            val avatarModifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.container)
                                .onGloballyPositioned { avatarBounds = it.boundsInRoot() }
                                .then(
                                    if (!own && item.senderUid.isNotBlank()) Modifier.clickable {
                                        recordProfileSpot(item.senderUid, avatarBounds)
                                        onOpenProfile(item.senderUid, item.sender)
                                    } else Modifier
                                )
                            val avatar: @Composable () -> Unit = {
                                Box(avatarModifier, contentAlignment = Alignment.Center) {
                                    if (item.avatar.isNotBlank()) {
                                        NetImage(item.avatar, Modifier.fillMaxSize(), crop = true)
                                    } else {
                                        IconImg(CouiIcons.Filled.UserCircle, 22.dp, colors.onSurfaceVariant)
                                    }
                                }
                            }
                            Box(Modifier.fillMaxWidth().onGloballyPositioned { cardBounds = it.boundsInRoot() }) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (own) Arrangement.End else Arrangement.Start,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    if (!own) {
                                        avatar()
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Column(
                                        modifier = Modifier.widthIn(max = 280.dp),
                                        horizontalAlignment = if (own) Alignment.End else Alignment.Start,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!own) {
                                                Txt(
                                                    item.sender,
                                                    size = 12.sp,
                                                    weight = FontWeight.Medium,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (item.date.isNotBlank()) Spacer(Modifier.width(6.dp))
                                            }
                                            if (item.date.isNotBlank()) {
                                                Txt(item.date, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        val bubbleShape = RoundedCornerShape(
                                            topStart = if (own) 16.dp else 4.dp,
                                            topEnd = if (own) 4.dp else 16.dp,
                                            bottomStart = 16.dp,
                                            bottomEnd = 16.dp,
                                        )
                                        Box(
                                            Modifier
                                                .clip(bubbleShape)
                                                .background(if (own) colors.accent else colors.container)
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            if (item.spans.isNotEmpty()) {
                                                MessageRichText(
                                                    spans = item.spans,
                                                    onOpen = { link ->
                                                        messageLinkBoundsKey(link)?.let { recordPageSpot(it, cardBounds) }
                                                        onOpenUrl(link)
                                                    },
                                                    color = if (own) colors.onAccent else colors.onSurface,
                                                    linkColor = if (own) colors.onAccent else colors.accent,
                                                    fontSize = 14,
                                                )
                                            }
                                        }
                                    }
                                    if (own) {
                                        Spacer(Modifier.width(8.dp))
                                        avatar()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (blurEnabled) {
            // 严格按 COUI 原生顶栏高度（状态栏 + 56dp）铺渐变模糊，避免向下多糊住私信内容。
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(LocalBarInset.current)
            ) {
                TopAppBarSurface(
                    modifier = Modifier.matchParentSize(),
                    backdrop = listBackdrop,
                    referenceBlurRadius = 30.dp,
                    gradientSpeed = 3f,
                    gradientColor = colors.background,
                    dark = CouiTheme.isDark,
                ) {
                    Box(Modifier.fillMaxSize())
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
        ) {
            CouiMessageField(
                value = draft,
                onValueChange = { if (!state.detailSending) draft = it },
                placeholder = "发消息给 $displayName",
                onSubmit = { input ->
                    val text = input.trim()
                    if (!state.detailSending && text.isNotEmpty()) onSendMessage(text)
                },
                backdrop = if (blurEnabled) composerBackdrop else null,
                stateKey = uid,
                autoFocus = false,
                enabled = detail != null && !state.detailSending,
            )
        }
    }
}
