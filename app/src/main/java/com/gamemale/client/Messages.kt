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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.icons.CouiIcons
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.theme.CouiTheme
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
)

data class MessageSpan(val text: String, val url: String = "")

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
    val readKeys: Set<String> = emptySet(),
)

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
        val dls = doc.select("dl[notice], dl[id^=notice_]")
        for (dl in dls) {
            val id = dl.attr("notice").ifBlank { dl.attr("id").removePrefix("notice_") }
            val body = dl.selectFirst("dd.ntc_body") ?: continue
            val sender = body.selectFirst("a.xi2")?.text()?.trim().orEmpty()
            val avatar = dl.selectFirst("dd.m.avt img")?.absUrl("src").orEmpty()
            val dateEl = dl.selectFirst("dt span.xg1")
            val date = (dateEl?.selectFirst("span[title]")?.text().orEmpty().ifBlank {
                dateEl?.text().orEmpty()
            }).trim()
            val clone = body.clone()
            // 屏蔽/忽略/回打招呼/查看是动作按钮，不属于消息正文，也不应当成超链接展示。
            clone.select("a.d, a.xw1, a.lit").remove()
            for (a in clone.select("a")) {
                val href = a.absUrl("href")
                if (href.contains("op=ignore") || href.contains("op=reply") ||
                    href.contains("ac=common&op=ignore") || href.isBlank() || href.startsWith("javascript")
                ) a.remove()
            }
            val spans = collectSpans(clone, skipClass = "xi2").ifEmpty {
                listOf(MessageSpan(body.text().trim()))
            }
            val primary = spans.firstOrNull { it.url.isNotBlank() }?.url.orEmpty()
            val title = sender.ifBlank { "系统提醒" }
            val unread = dl.classNames().any {
                it.equals("new", true) || it.equals("unread", true)
            } || dl.selectFirst(".new") != null
            out.add(
                MessageEntry(
                    key = "notice:$id",
                    title = title,
                    spans = spans,
                    avatar = avatar,
                    date = date,
                    unread = unread,
                    primaryUrl = primary,
                )
            )
        }
        return out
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
    fontSize: Int = 14,
    maxLines: Int = Int.MAX_VALUE,
) {
    val accent = CouiTheme.colorScheme.accent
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
    onPage: (Int, Int, Int) -> Unit,
    onOpenEntry: (MessageEntry) -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLogin: () -> Unit,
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
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = LocalBarInset.current)
    ) {
        SegmentedControl(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            labels = Messages.categoryLabels,
            selectedIndex = currentLeaf.category,
            onSelected = { cat ->
                scope.launch { pager.scrollToPage(Messages.firstLeafIndex(cat).coerceIn(0, leaves.lastIndex)) }
            },
            backdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null,
            dark = CouiTheme.isDark,
        )
        // 系统/应用这类只有一个叶子列表的分类不显示细分 chiptab。
        if (subs.size > 1) DiscoverSubTabs(
            tabs = subs.mapIndexed { index, label -> index to label },
            base = 0,
            selected = currentLeaf.sub.coerceIn(0, subs.lastIndex.coerceAtLeast(0)),
            backdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null,
            onSelect = { sub ->
                val target = Messages.leafIndex(currentLeaf.category, sub)
                scope.launch { pager.animateScrollToPage(target.coerceIn(0, leaves.lastIndex)) }
            },
        )
        Spacer(Modifier.height(4.dp))
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().weight(1f),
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
                onRetry = { onRetry(leaf.category, leaf.sub) },
                onPage = { page -> onPage(leaf.category, leaf.sub, page) },
                onOpenEntry = onOpenEntry,
                onMarkRead = onMarkRead,
                onOpenUrl = onOpenUrl,
                onLogin = onLogin,
            )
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
    onRetry: () -> Unit,
    onPage: (Int) -> Unit,
    onOpenEntry: (MessageEntry) -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLogin: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    when {
        needLogin -> {
            MessagePlaceholder("登录后查看消息") {
                Spacer(Modifier.height(12.dp))
                CouiCapsuleButton("去登录", onLogin, primary = true, modifier = Modifier.height(40.dp))
            }
        }
        error != null && data == null -> {
            MessagePlaceholder(error ?: "消息加载失败") {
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
                contentPadding = PaddingValues(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(data.entries, key = { it.key }) { entry ->
                    val isRead = !entry.unread || entry.key in readKeys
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
    val composerBlur = rememberPageBlur()
    val composerBackdrop = rememberCouiBackdrop(drawSource = {
        if (composerBlur.ready) drawLayer(composerBlur.layer)
    })
    var draft by remember(uid) { mutableStateOf("") }
    var seenNonce by remember(uid) { mutableIntStateOf(state.detailSendNonce) }
    LaunchedEffect(state.detailSendNonce) {
        if (state.detailSendNonce != seenNonce) {
            seenNonce = state.detailSendNonce
            draft = ""
        }
    }
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Box(Modifier.matchParentSize().couiBackdrop(composerBackdrop))
        Box(
            Modifier
                .fillMaxSize()
                .then(if (blurEnabled) Modifier.capturePageBlur(composerBlur) else Modifier)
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
                            var cardBounds by remember(item.key) { mutableStateOf(Rect.Zero) }
                            var avatarBounds by remember(item.key) { mutableStateOf(Rect.Zero) }
                            val primaryKey = item.spans.firstNotNullOfOrNull { span ->
                                messageLinkBoundsKey(span.url)
                            }
                            Box(Modifier.fillMaxWidth().onGloballyPositioned { cardBounds = it.boundsInRoot() }) {
                                CardBox(boundsKey = primaryKey) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                        Box(
                                            Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(colors.container)
                                                .onGloballyPositioned { avatarBounds = it.boundsInRoot() }
                                                .then(
                                                    if (item.senderUid.isNotBlank()) Modifier.clickable {
                                                        recordProfileSpot(item.senderUid, avatarBounds)
                                                        onOpenProfile(item.senderUid, item.sender)
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (item.avatar.isNotBlank()) {
                                                NetImage(item.avatar, Modifier.fillMaxSize(), crop = true)
                                            } else {
                                                IconImg(CouiIcons.Filled.UserCircle, 22.dp, colors.onSurfaceVariant)
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Txt(
                                                    item.sender,
                                                    modifier = Modifier.weight(1f),
                                                    size = 13.sp,
                                                    weight = FontWeight.SemiBold,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                )
                                                if (item.date.isNotBlank()) {
                                                    Txt(item.date, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                                                }
                                            }
                                            if (item.spans.isNotEmpty()) {
                                                Spacer(Modifier.height(4.dp))
                                                MessageRichText(
                                                    spans = item.spans,
                                                    onOpen = { link ->
                                                        messageLinkBoundsKey(link)?.let { recordPageSpot(it, cardBounds) }
                                                        onOpenUrl(link)
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    fontSize = 14,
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
