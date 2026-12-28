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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.icons.CouiIcons
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.theme.CouiTheme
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
)

data class MessageDetailData(
    val uid: String = "",
    val name: String = "",
    val items: List<MessageDetailItem> = emptyList(),
)

/** 消息页状态（MainActivity 持有，切换页面后保留）。 */
data class MessagesState(
    val category: Int = 0,
    val subIndex: Int = 0,
    val page: Int = 1,
    val pages: Map<String, MessageListData> = emptyMap(),
    val loadingUrl: String? = null,
    val errors: Map<String, String> = emptyMap(),
    val needLogin: Boolean = false,
    val detail: MessageDetailData? = null,
    val detailUid: String = "",
    val detailLoadingUid: String? = null,
    val detailError: String? = null,
    val readKeys: Set<String> = emptySet(),
)

object Messages {
    const val CATEGORY_PM = 0
    const val CATEGORY_NOTICE = 1

    val categoryLabels = listOf("私信", "提醒")
    val pmLabels = listOf("私人", "公共")
    val noticeLabels = listOf("互动", "帖子", "系统", "应用")

    fun subLabels(category: Int): List<String> =
        if (category == CATEGORY_PM) pmLabels else noticeLabels

    fun url(category: Int, subIndex: Int, page: Int = 1): String {
        val base = if (category == CATEGORY_PM) {
            val filter = if (subIndex == 1) "announcepm" else "privatepm"
            SITE + "home.php?mod=space&do=pm&filter=" + filter
        } else {
            val view = when (subIndex) {
                0 -> "interactive"
                1 -> "mypost"
                2 -> "system"
                else -> "app"
            }
            SITE + "home.php?mod=space&do=notice&view=" + view
        }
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
        val dls = doc.select("dl[id^=notice_]")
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
            val sender = ptm.selectFirst(".xi2.xw1")?.text()?.trim().orEmpty().ifBlank { "您" }
            val avatar = dl.selectFirst("dd.m img")?.absUrl("src").orEmpty()
            val date = ptm.selectFirst(".xg1")?.text()?.trim().orEmpty()
            val clone = ptm.clone()
            clone.select(".xi2.xw1, .xg1, .pm_o, .o, input").remove()
            val spans = collectSpans(clone)
            out.add(
                MessageDetailItem(
                    key = id,
                    sender = sender,
                    avatar = avatar,
                    date = date,
                    spans = spans,
                )
            )
        }
        return MessageDetailData(uid, name, out)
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
    onSelectCategory: (Int) -> Unit,
    onSelectSub: (Int) -> Unit,
    onRetry: () -> Unit,
    onPage: (Int) -> Unit,
    onOpenEntry: (MessageEntry) -> Unit,
    onMarkRead: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLogin: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val segSource = rememberCouiBackdrop()
    val subs = Messages.subLabels(state.category)
    val url = Messages.url(state.category, state.subIndex, state.page)
    val data = state.pages[url]
    val loading = state.loadingUrl == url
    val error = state.errors[url]
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = LocalBarInset.current)
    ) {
        SegmentedControl(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            labels = Messages.categoryLabels,
            selectedIndex = state.category,
            onSelected = onSelectCategory,
            backdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null,
            dark = CouiTheme.isDark,
        )
        DiscoverSubTabs(
            tabs = subs.mapIndexed { index, label -> index to label },
            base = 0,
            selected = state.subIndex.coerceIn(0, subs.lastIndex.coerceAtLeast(0)),
            backdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null,
            onSelect = onSelectSub,
        )
        Spacer(Modifier.height(4.dp))
        when {
            state.needLogin || (data == null && error == null && !loading && state.pages.isEmpty() && state.needLogin) -> {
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
                Box(Modifier.fillMaxWidth().fillMaxSize(), contentAlignment = Alignment.Center) {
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
                        val isRead = !entry.unread || entry.key in state.readKeys
                        CardBox(
                            onClick = {
                                onMarkRead(entry.key)
                                onOpenEntry(entry)
                            },
                            read = isRead,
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
                    if (data.pageCount > 1) {
                        item(key = "message-pager") {
                            MessagePagerRow(data.page, data.pageCount, onPage)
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
    onLogin: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val detail = state.detail?.takeIf { it.uid == uid }
    val loading = state.detailLoadingUid == uid || (detail == null && state.detailError == null)
    val error = state.detailError
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = LocalBarInset.current)
    ) {
        when {
            detail == null && loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MiniSpinner()
                        Spacer(Modifier.height(10.dp))
                        Txt("正在加载消息…", size = 13.sp, color = colors.onSurfaceVariant)
                    }
                }
            }
            detail == null && error != null -> {
                MessagePlaceholder(error) {
                    Spacer(Modifier.height(12.dp))
                    CouiCapsuleButton("重试", onRetry, primary = true, modifier = Modifier.height(40.dp))
                }
            }
            detail == null -> {
                MessagePlaceholder("暂时没有消息") {}
            }
            detail.items.isEmpty() -> MessagePlaceholder("暂时没有消息") {}
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
                    contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(detail.items, key = { it.key }) { item ->
                        CardBox {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape).background(colors.container),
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
                                            onOpen = onOpenUrl,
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