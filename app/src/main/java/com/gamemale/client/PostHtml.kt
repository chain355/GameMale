package com.gamemale.client

import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/**
 * 把 Discuz 帖子 HTML（td.t_f）收成带样式的正文块。
 * 论坛帖大量使用 font/color/size、居中、引用、表格、列表和代码块，不能再压成纯文本。
 */
internal object PostHtml {

    fun collect(el: Element, align: PostAlign = PostAlign.Start): List<Block> {
        val c = Collector(align)
        c.walkChildren(el, Style(), align)
        c.flush()
        return normalize(c.out)
    }

    fun linkify(input: List<Block>): List<Block> = input.map { linkifyBlock(it) }

    fun imageUrls(blocks: List<Block>): List<String> {
        val out = ArrayList<String>()
        fun walk(list: List<Block>) {
            for (b in list) when (b) {
                is Block.Image -> out.add(b.url)
                is Block.Text -> b.images.forEach { out.add(it.url) }
                is Block.Chip -> if (b.imageUrl.isNotEmpty()) out.add(b.imageUrl)
                is Block.Spoiler -> walk(b.blocks)
                is Block.Quote -> walk(b.blocks)
                is Block.Notice -> walk(b.blocks)
                is Block.Table -> b.rows.forEach { row -> row.forEach { walk(it.blocks) } }
                is Block.BulletList -> b.items.forEach { walk(it) }
                else -> {}
            }
        }
        walk(blocks)
        return out
    }

    /** 正文内联附件 URL，顺序与正文出现顺序一致；供文末附件区判重。 */
    fun attachmentUrls(blocks: List<Block>): List<String> {
        val out = ArrayList<String>()
        fun walk(list: List<Block>) {
            for (b in list) when (b) {
                is Block.Attachment -> out.add(b.url)
                is Block.Spoiler -> walk(b.blocks)
                is Block.Quote -> walk(b.blocks)
                is Block.Notice -> walk(b.blocks)
                is Block.Table -> b.rows.forEach { row -> row.forEach { walk(it.blocks) } }
                is Block.BulletList -> b.items.forEach { walk(it) }
                else -> {}
            }
        }
        walk(blocks)
        return out
    }

    private val attachmentLabels = setOf("下载附件", "保存到相册", "购买", "记录")

    /**
     * Discuz 正文插入的附件（ignore_js_op / dl.tattl / span#attach_...）：
     * 只认普通文件附件，图片附件仍走图片渲染；提示浮层里的“下载附件”链接不算。
     */
    private fun inlineAttachmentAnchor(node: Element): Element? {
        val tag = node.tagName().lowercase()
        val candidate = when {
            tag == "ignore_js_op" -> true
            tag == "dl" && node.hasClass("tattl") -> true
            tag == "span" && node.id().startsWith("attach_") && node.selectFirst("em.xg1") != null -> true
            else -> false
        }
        if (!candidate) return null
        if (node.selectFirst("img[zoomfile], img[file]") != null) return null
        val a = node.selectFirst("a[href*=mod=attachment], a[href*=action=attachpay]") ?: return null
        if (a.closest(".tip") != null) return null
        if (a.selectFirst("img") != null) return null
        val name = a.text().trim()
        if (name.length < 2 || name in attachmentLabels) return null
        if (a.absUrl("href").isBlank()) return null
        return a
    }

    fun containsText(blocks: List<Block>, probe: String): Boolean {
        if (probe.isEmpty()) return false
        fun walk(list: List<Block>): Boolean {
            for (b in list) {
                val hit = when (b) {
                    is Block.Text -> b.text.contains(probe)
                    is Block.Link -> b.text.contains(probe)
                    is Block.Code -> b.text.contains(probe)
                    is Block.Chip -> b.text.contains(probe)
                    is Block.Attachment -> b.name.contains(probe)
                    is Block.Spoiler -> b.title.contains(probe) || walk(b.blocks)
                    is Block.Quote -> walk(b.blocks)
                    is Block.Notice -> b.title.contains(probe) || walk(b.blocks)
                    is Block.Table -> b.rows.any { row -> row.any { walk(it.blocks) } }
                    is Block.BulletList -> b.items.any { walk(it) }
                    else -> false
                }
                if (hit) return true
            }
            return false
        }
        return walk(blocks)
    }

    private fun linkifyBlock(b: Block): Block = when (b) {
        is Block.Text -> linkifyText(b)
        is Block.Chip -> b
        is Block.Spoiler -> b.copy(blocks = linkify(b.blocks))
        is Block.Quote -> b.copy(blocks = linkify(b.blocks))
        is Block.Notice -> b.copy(blocks = linkify(b.blocks))
        is Block.Table -> b.copy(rows = b.rows.map { row -> row.map { it.copy(blocks = linkify(it.blocks)) } })
        is Block.BulletList -> b.copy(items = b.items.map { linkify(it) })
        else -> b
    }

    /** 裸网址补成可点链接，同时保住原有加粗/颜色等局部样式。 */
    private fun linkifyText(b: Block.Text): Block.Text {
        val extra = ArrayList<TextMark>()
        for (m in URL_RE.findAll(b.text)) {
            val raw = m.value.trimEnd('.', ',', ')', ']', '。', '，', '、', '；')
            if (raw.length < 12) continue
            val start = m.range.first
            val end = start + raw.length
            if (b.marks.any { it.url.isNotEmpty() && it.start < end && start < it.end }) continue
            val href = preferHttps(if (raw.startsWith("http")) raw else "https://$raw")
            extra.add(TextMark(start, end, url = href, underline = true))
        }
        return if (extra.isEmpty()) b else b.copy(marks = b.marks + extra)
    }

    private fun normalize(input: List<Block>): List<Block> {
        val out = ArrayList<Block>()
        for (b in input) {
            when (b) {
                is Block.Text -> {
                    val t = b.text.trim('\n', '\r')
                    if (t.isBlank()) continue
                    val trimmed = trimMarks(t, b.marks, b.images, b.text)
                    val last = out.lastOrNull() as? Block.Text
                    if (last != null && last.align == b.align) {
                        val joined = last.text + "\n" + trimmed.text
                        val shift = last.text.length + 1
                        out[out.lastIndex] = last.copy(
                            text = joined,
                            marks = last.marks + trimmed.marks.map { it.copy(start = it.start + shift, end = it.end + shift) },
                            images = last.images + trimmed.images.map { it.copy(index = it.index + shift) }
                        )
                    } else {
                        out.add(trimmed.copy(align = b.align))
                    }
                }
                Block.Break -> {}
                is Block.Quote -> out.add(b.copy(blocks = normalize(b.blocks)))
                is Block.Spoiler -> out.add(b.copy(blocks = normalize(b.blocks)))
                is Block.Notice -> out.add(b.copy(blocks = normalize(b.blocks)))
                is Block.Table -> out.add(
                    b.copy(rows = b.rows.map { row -> row.map { it.copy(blocks = normalize(it.blocks)) } })
                )
                is Block.BulletList -> out.add(b.copy(items = b.items.map { normalize(it) }))
                else -> out.add(b)
            }
        }
        return out
    }

    private fun trimMarks(
        trimmed: String,
        marks: List<TextMark>,
        images: List<InlineImage>,
        original: String,
    ): Block.Text {
        val lead = original.indexOf(trimmed).coerceAtLeast(0)
        val shifted = marks.mapNotNull { m ->
            val s = (m.start - lead).coerceAtLeast(0)
            val e = (m.end - lead).coerceAtMost(trimmed.length)
            if (s < e) m.copy(start = s, end = e) else null
        }
        val kept = images.mapNotNull { img ->
            val i = img.index - lead
            if (i in trimmed.indices) img.copy(index = i) else null
        }
        return Block.Text(trimmed, shifted, images = kept)
    }

    private class Collector(initialAlign: PostAlign) {
        val out = ArrayList<Block>()
        private val buf = StringBuilder()
        private val marks = ArrayList<TextMark>()
        private val inlines = ArrayList<InlineImage>()
        private val attachmentSeen = HashSet<String>()
        var align: PostAlign = initialAlign

        fun flush() {
            if (buf.isEmpty()) return
            val text = buf.toString()
            buf.clear()
            val copy = ArrayList(marks)
            marks.clear()
            val pics = ArrayList(inlines)
            inlines.clear()
            if (text.isBlank()) return
            out.add(Block.Text(text, copy, align, pics))
        }

        fun appendInline(url: String, width: Int, height: Int) {
            val index = buf.length
            buf.append('\uFFFC')
            inlines.add(InlineImage(index, url, width, height))
        }

        fun append(text: String, style: Style) {
            if (text.isEmpty()) return
            val start = buf.length
            buf.append(text)
            if (style.marked()) {
                marks.add(
                    TextMark(
                        start = start,
                        end = buf.length,
                        bold = style.bold,
                        italic = style.italic,
                        underline = style.underline,
                        strike = style.strike,
                        color = style.color,
                        background = style.background,
                        fontSize = style.fontSize,
                        url = style.url,
                    )
                )
            }
        }

        fun newline() {
            if (buf.isEmpty()) {
                // 上一段已经冲出去后，再遇到 br 就先垫一个换行，normalize 合并时形成段间空行。
                if (out.lastOrNull() is Block.Text) buf.append('\n')
                return
            }
            // 每个 <br> 记一次换行。歌词里 <br /><br /> 就是分段空行，不能收成单行。
            buf.append('\n')
        }

        fun walkChildren(el: Element, style: Style, align: PostAlign) {
            val prev = this.align
            this.align = align
            for (node in el.childNodes()) walk(node, style, align)
            this.align = prev
        }

        fun walk(node: Node, style: Style, align: PostAlign) {
            when (node) {
                is TextNode -> append(normalizeText(node.wholeText), style)
                is Element -> walkElement(node, style, align)
            }
        }

        private fun walkElement(node: Element, style: Style, align: PostAlign) {
            val tag = node.tagName().lowercase()
            if (tag == "script" || tag == "style") return
            if (node.hasClass("tip") || node.hasClass("aimg_tip")) return
            // 正文内插入的普通附件先收成 Attachment 块；其内部的附件名、大小、下载次数等
            // 说明文本不再进入正文，由帖子页在对应位置渲染完整附件卡片。
            val attachAnchor = inlineAttachmentAnchor(node)
            if (attachAnchor != null) {
                val name = attachAnchor.text().trim()
                val url = attachAnchor.absUrl("href")
                if (attachmentSeen.add(url)) {
                    flush()
                    out.add(Block.Attachment(url, name))
                }
                return
            }
            // Discuz 把播放器写在 ignore_js_op / detectPlayer / 脚本注入的 iframe 里，
            // 脚本本身会被丢掉，必须在这里收成 Media 块，否则正文里只剩空容器。
            parseMedia(node)?.let { media ->
                flush()
                out.add(media)
                return
            }
            if (node.hasClass("spoiler")) {
                flush()
                val title = node.selectFirst("input.spoilerbutton")?.attr("value")
                    ?.takeIf { it.isNotBlank() } ?: "展开"
                val body = node.selectFirst(".spoilerbody")
                val inner = if (body != null) collect(body, align) else emptyList()
                out.add(Block.Spoiler(title, inner))
                return
            }
            if (node.hasClass("quote") || tag == "blockquote") {
                flush()
                val innerRoot = if (node.hasClass("quote")) node.selectFirst("blockquote") ?: node else node
                out.add(Block.Quote(collect(innerRoot, PostAlign.Start)))
                return
            }
            if (node.hasClass("blockcode") || tag == "pre") {
                flush()
                out.add(Block.Code(codeText(node)))
                return
            }
            // Discuz 用 <i class="pstatus"> 包编辑提示，这里的 i 只是状态行容器，不是斜体。
            if (node.hasClass("pstatus")) {
                flush()
                val text = node.text().replace('\u00a0', ' ').trim()
                if (text.isNotEmpty()) {
                    out.add(
                        Block.Text(
                            text,
                            listOf(TextMark(0, text.length, color = 0xFF999999.toInt(), fontSize = 2)),
                            PostAlign.Center
                        )
                    )
                }
                return
            }
            if (node.hasClass("locked") || node.hasClass("showhide") || node.hasClass("attach_nopermission")) {
                flush()
                val title = node.selectFirst("h4, legend, .attach_nopermission_notice")?.text()?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: node.ownText().trim().ifBlank { "隐藏内容" }
                out.add(Block.Notice(title, collect(node, align)))
                return
            }
            if (isChip(node)) {
                flush()
                parseChip(node)?.let { out.add(it) }
                return
            }
            when (tag) {
                "br" -> newline()
                "hr" -> {
                    flush()
                    out.add(Block.Rule)
                }
                "img" -> emitImage(node, align)
                "a" -> walkAnchor(node, style, align)
                "table" -> walkTable(node, align)
                "ul", "ol" -> walkList(node, align)
                "div", "p", "center", "section", "article", "h1", "h2", "h3", "h4", "h5", "h6" -> {
                    flush()
                    val nextAlign = alignOf(node, if (tag == "center") PostAlign.Center else align)
                    val nextStyle = if (tag.startsWith("h")) style.copy(bold = true, fontSize = headingSize(tag, style.fontSize))
                    else applyStyle(node, style)
                    walkChildren(node, nextStyle, nextAlign)
                    // walkChildren 结束会把 align 还原，这里先按本层对齐把段落冲出去
                    this.align = nextAlign
                    flush()
                    this.align = align
                }
                "li" -> {
                    flush()
                    walkChildren(node, style, align)
                    flush()
                }
                else -> {
                    val next = applyStyle(node, style)
                    walkChildren(node, next, alignOf(node, align))
                }
            }
        }

        private fun walkAnchor(node: Element, style: Style, align: PostAlign) {
            if (node.selectFirst("img") != null) {
                walkChildren(node, style, align)
                return
            }
            val href = node.absUrl("href")
            if (href.contains("mod=attachment")) {
                walkChildren(node, style, align)
                return
            }
            val next = if (href.startsWith("http")) style.copy(url = href, underline = true) else style
            walkChildren(node, next, align)
        }

        private fun emitImage(node: Element, align: PostAlign) {
            val u = imageUrl(node)
            if (u.isEmpty()) return
            if (u.contains("hrline") || u.contains("/static/image/hrline")) {
                flush()
                out.add(Block.Rule)
                return
            }
            if (isInlineImage(node, u)) {
                appendInline(u, imagePx(node, "width"), imagePx(node, "height"))
                return
            }
            if (u.contains("/static/image/") || u.contains("static/image/common")) return
            flush()
            out.add(Block.Image(u, align, imagePx(node, "width"), imagePx(node, "height")))
        }

        private fun walkTable(node: Element, align: PostAlign) {
            val rows = tableRows(node)
            val flat = rows.size == 1 && rows[0].size == 1 && !node.hasClass("t_table")
            if (flat) {
                walkChildren(node, Style(), align)
                return
            }
            if (rows.isEmpty()) {
                walkChildren(node, Style(), align)
                return
            }
            flush()
            out.add(
                Block.Table(
                    rows.map { row ->
                        row.map { cell ->
                            TableCell(collect(cell, alignOf(cell, align)), cellWidth(cell))
                        }
                    }
                )
            )
        }

        private fun walkList(node: Element, align: PostAlign) {
            val items = node.children().filter { it.tagName().equals("li", true) }
            if (items.isEmpty()) {
                walkChildren(node, Style(), align)
                return
            }
            flush()
            val ordered = node.tagName().equals("ol", true) || node.attr("type") == "1" ||
                node.hasClass("litype_1") || node.hasClass("litype_2")
            out.add(Block.BulletList(ordered, items.map { collect(it, align) }))
        }
    }

    private data class Style(
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strike: Boolean = false,
        val color: Int = 0,
        val background: Int = 0,
        val fontSize: Int = 0,
        val url: String = "",
    ) {
        fun marked(): Boolean =
            bold || italic || underline || strike || color != 0 || background != 0 || fontSize != 0 || url.isNotEmpty()
    }

    private fun applyStyle(node: Element, style: Style): Style {
        val tag = node.tagName().lowercase()
        var next = style
        when (tag) {
            "b", "strong" -> next = next.copy(bold = true)
            "i", "em" -> if (!node.hasClass("pstatus")) next = next.copy(italic = true)
            "u", "ins" -> next = next.copy(underline = true)
            "s", "strike", "del" -> next = next.copy(strike = true)
        }
        val color = parseCssColor(node.attr("color"))
            ?: parseCssColor(cssProp(node.attr("style"), "color"))
        if (color != null) next = next.copy(color = color)
        val bg = parseCssColor(cssProp(node.attr("style"), "background-color"))
            ?: parseCssColor(cssProp(node.attr("style"), "background"))
        if (bg != null) next = next.copy(background = bg)
        val sizeAttr = node.attr("size").trim().toIntOrNull()
        if (sizeAttr != null && sizeAttr in 1..7) next = next.copy(fontSize = sizeAttr)
        cssProp(node.attr("style"), "font-size")?.let { px ->
            sizeFromCss(px)?.let { next = next.copy(fontSize = it) }
        }
        val deco = cssProp(node.attr("style"), "text-decoration").orEmpty()
        if (deco.contains("underline")) next = next.copy(underline = true)
        if (deco.contains("line-through")) next = next.copy(strike = true)
        val weight = cssProp(node.attr("style"), "font-weight").orEmpty()
        if (weight.contains("bold") || weight.toIntOrNull()?.let { it >= 600 } == true) next = next.copy(bold = true)
        if (cssProp(node.attr("style"), "font-style").orEmpty().contains("italic")) next = next.copy(italic = true)
        return next
    }

    private fun alignOf(node: Element, fallback: PostAlign): PostAlign {
        val raw = node.attr("align").ifBlank { cssProp(node.attr("style"), "text-align").orEmpty() }
            .trim().lowercase()
        return when (raw) {
            "center" -> PostAlign.Center
            "right", "end" -> PostAlign.End
            "left", "start" -> PostAlign.Start
            else -> fallback
        }
    }

    private fun headingSize(tag: String, current: Int): Int = when (tag) {
        "h1" -> 6
        "h2" -> 5
        "h3" -> 4
        else -> current.coerceAtLeast(4)
    }

    private fun isChip(node: Element): Boolean {
        val tag = node.tagName().lowercase()
        if (tag != "div" && tag != "span") return false
        val style = node.attr("style").lowercase().replace(" ", "")
        if (style.isEmpty()) return false
        val decorated = style.contains("border:") || style.contains("background") || style.contains("border-radius")
        val flex = style.contains("display:flex")
        if (!decorated && !flex) return false
        val img = node.selectFirst("img")
        val text = node.text().trim()
        if (img == null && text.isEmpty()) return false
        if (text.length > 96) return false
        // 外层只负责 flex 排布时，留给内层真正带底色边框的按钮。
        if (flex && !decorated) return false
        return img != null || decorated
    }

    private fun parseChip(node: Element): Block.Chip? {
        val img = node.selectFirst("img")
        val url = img?.let { imageUrl(it) }.orEmpty()
        val collected = collect(node, PostAlign.Start)
        val textBlock = collected.filterIsInstance<Block.Text>().firstOrNull()
        val text = (textBlock?.text ?: node.text()).replace('\uFFFC', ' ').trim()
        if (text.isEmpty() && url.isEmpty()) return null
        val style = node.attr("style")
        val bg = parseCssColor(cssProp(style, "background-color") ?: cssProp(style, "background")) ?: 0
        val border = parseBorderColor(cssProp(style, "border")) ?: 0
        return Block.Chip(
            text = text,
            marks = textBlock?.marks.orEmpty(),
            imageUrl = url,
            imageWidth = img?.let { imagePx(it, "width") } ?: 0,
            imageHeight = img?.let { imagePx(it, "height") } ?: 0,
            background = bg,
            border = border,
        )
    }

    private fun parseBorderColor(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        Regex("""rgba?\([^)]+\)|#[0-9a-fA-F]{3,8}|[a-zA-Z]+""").findAll(raw).forEach { m ->
            parseCssColor(m.value)?.let { return it }
        }
        return null
    }

    private fun isInlineImage(node: Element, url: String): Boolean {
        // 论坛正文附图通常是 zoom/aimg，没有宽高；td.t_f 的 ownText 又包含整楼文字，
        // 不能据此把雪景这类大图收成行内 22sp 小图。
        if (isPostPhoto(node)) return false
        if (url.contains("/smiley/") || url.contains("smiley") || node.hasAttr("smilieid")) return true
        val w = imagePx(node, "width")
        val h = imagePx(node, "height")
        if (w in 1..48 || h in 1..48) return true
        if (w == 0 && h == 0) return false
        val parent = node.parent() ?: return false
        if (parent.hasClass("t_f") || parent.id().startsWith("postmessage_")) return false
        val parentText = parent.ownText().trim()
        return parentText.isNotEmpty() && w <= 64 && (h == 0 || h <= 64)
    }

    private fun isPostPhoto(node: Element): Boolean {
        if (node.hasClass("zoom")) return true
        if (node.id().startsWith("aimg_")) return true
        if (node.hasAttr("file") || node.hasAttr("zoomfile") || node.hasAttr("aid")) return true
        return node.attr("onclick").contains("zoom")
    }

    private fun imagePx(node: Element, name: String): Int {
        val raw = node.attr(name).ifBlank { cssProp(node.attr("style"), name).orEmpty() }
        return Regex("""\d+""").find(raw)?.value?.toIntOrNull()?.takeIf { it > 0 } ?: 0
    }

    private fun imageUrl(node: Element): String =
        listOf("zoomfile", "file", "data-src", "src")
            .map { preferHttps(node.absUrl(it)) }
            .firstOrNull { it.startsWith("http") && !it.contains("none.gif") }
            .orEmpty()

    private fun tableRows(table: Element): List<List<Element>> {
        val rows = ArrayList<List<Element>>()
        val trs = table.select("> tbody > tr, > tr")
        if (trs.isNotEmpty()) {
            for (tr in trs) {
                val cells = tr.children().filter { it.tagName().equals("td", true) || it.tagName().equals("th", true) }
                if (cells.isNotEmpty()) rows.add(cells)
            }
        } else {
            val cells = table.select("> tbody > td, > td")
            if (cells.isNotEmpty()) rows.add(cells)
        }
        return rows
    }

    private fun cellWidth(cell: Element): Float? {
        val raw = cell.attr("width").ifBlank { cssProp(cell.attr("style"), "width").orEmpty() }.trim()
        if (raw.endsWith("%")) return raw.removeSuffix("%").toFloatOrNull()
        return null
    }

    private fun codeText(node: Element): String {
        val lines = node.select("ol li")
        val text = if (lines.isNotEmpty()) lines.joinToString("\n") { it.wholeText().trimEnd() }
        else node.wholeText()
        return text.replace('\u00a0', ' ')
            .replace("复制代码", "")
            .trim()
    }

    private fun normalizeText(raw: String): String {
        if (raw.isEmpty()) return ""
        val s = raw.replace('\u00a0', ' ').replace('\r', '\n')
        val sb = StringBuilder(s.length)
        var pendingSpace = false
        for (ch in s) {
            when (ch) {
                '\n' -> {
                    pendingSpace = false
                    if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                }
                ' ', '\t', '\u000c' -> pendingSpace = sb.isNotEmpty() && sb.last() != '\n'
                else -> {
                    if (pendingSpace) sb.append(' ')
                    pendingSpace = false
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    /**
     * 识别 Discuz 正文播放器。
     * 电脑模板常见三种写法：detectPlayer 音频、脚本把 iframe 写进空 span、以及原生 audio/video/iframe。
     */
    private fun parseMedia(node: Element): Block.Media? {
        val tag = node.tagName().lowercase()
        val eligible = tag == "ignore_js_op" || tag == "audio" || tag == "video" ||
            tag == "iframe" || tag == "embed" || tag == "object" ||
            node.hasClass("media") || node.id().startsWith("flv_") || node.id().startsWith("mp3_")
        if (!eligible) return null

        val scripts = buildString {
            if (tag == "script") append(node.data().ifBlank { node.html() })
            node.select("script").forEach { script ->
                if (isNotEmpty()) append('\n')
                append(script.data().ifBlank { script.html() })
            }
        }
        DETECT_PLAYER.find(scripts)?.let { m ->
            val type = m.groupValues[1]
            val url = mediaUrl(m.groupValues[2])
            if (url.isNotEmpty()) {
                return Block.Media(
                    url = url,
                    kind = mediaKind(type, url),
                    width = m.groupValues[3].toIntOrNull() ?: 0,
                    height = m.groupValues[4].toIntOrNull() ?: 0,
                )
            }
        }
        iframeFromHtml(scripts)?.let { return it }
        iframeFromHtml(node.html())?.let { return it }

        val mediaEl = when (tag) {
            "audio", "video", "iframe", "embed" -> node
            else -> node.selectFirst("audio, video, iframe, embed")
        }
        if (mediaEl != null) {
            val src = mediaUrl(
                mediaEl.absUrl("src").ifBlank { mediaEl.attr("src") }
                    .ifBlank { mediaEl.selectFirst("source[src]")?.let { it.absUrl("src").ifBlank { it.attr("src") } }.orEmpty() }
            )
            if (src.isNotEmpty()) {
                val kind = when (mediaEl.tagName().lowercase()) {
                    "audio" -> MediaKind.Audio
                    "video" -> MediaKind.Video
                    else -> mediaKind("", src)
                }
                return Block.Media(
                    url = src,
                    kind = kind,
                    width = imagePx(mediaEl, "width"),
                    height = imagePx(mediaEl, "height"),
                )
            }
        }
        node.selectFirst("object[data], param[name=movie], param[name=src]")?.let { el ->
            val raw = when (el.tagName().lowercase()) {
                "object" -> el.absUrl("data").ifBlank { el.attr("data") }
                else -> el.attr("value")
            }
            val src = mediaUrl(raw)
            if (src.isNotEmpty()) {
                return Block.Media(src, mediaKind("", src), imagePx(node, "width"), imagePx(node, "height"))
            }
        }
        // 播放器脚本没跑起来时，Discuz 仍会留下“无法播放，请点击此处”的直链。
        val fallback = node.selectFirst(".media_tips a[href], a[href]")
        val href = fallback?.let { mediaUrl(it.absUrl("href").ifBlank { it.attr("href") }) }.orEmpty()
        if (href.isNotEmpty() && looksLikeMediaUrl(href)) {
            return Block.Media(href, mediaKind("", href))
        }
        return null
    }

    private fun iframeFromHtml(html: String): Block.Media? {
        if (html.isBlank() || !html.contains("iframe", ignoreCase = true)) return null
        val src = IFRAME_SRC.find(html)?.groupValues?.get(1)?.let(::mediaUrl).orEmpty()
        if (src.isEmpty()) return null
        val width = IFRAME_WIDTH.find(html)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val height = IFRAME_HEIGHT.find(html)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return Block.Media(src, MediaKind.Embed, width, height)
    }

    private fun mediaUrl(raw: String): String {
        val cleaned = raw.trim()
            .replace("&amp;", "&")
            .replace("\\/", "/")
            .replace("\\'", "'")
            .replace("\\\"", "\"")
        if (cleaned.isEmpty() || cleaned.startsWith("javascript:", ignoreCase = true)) return ""
        val https = preferHttps(cleaned)
        return https.takeIf { it.startsWith("http") }.orEmpty()
    }

    private fun mediaKind(type: String, url: String): MediaKind {
        val t = type.trim().lowercase()
        val u = url.lowercase()
        if (t in AUDIO_TYPES || AUDIO_EXT.any { u.contains(it) }) return MediaKind.Audio
        if (EMBED_HINTS.any { u.contains(it) } || t == "swf") return MediaKind.Embed
        if (t in VIDEO_TYPES || VIDEO_EXT.any { u.contains(it) }) {
            return if (VIDEO_EXT.any { u.contains(it) }) MediaKind.Video else MediaKind.Embed
        }
        if (t == "flv" || u.contains(".flv")) return MediaKind.Embed
        return if (u.contains("player.") || u.contains("/embed")) MediaKind.Embed else MediaKind.Video
    }

    private fun looksLikeMediaUrl(url: String): Boolean {
        val u = url.lowercase()
        return AUDIO_EXT.any { u.contains(it) } || VIDEO_EXT.any { u.contains(it) } ||
            EMBED_HINTS.any { u.contains(it) } || u.contains(".flv") || u.contains(".swf")
    }

    private fun cssProp(style: String, name: String): String? {
        if (style.isBlank()) return null
        val re = Regex("""(?:^|;)\s*${Regex.escape(name)}\s*:\s*([^;]+)""", RegexOption.IGNORE_CASE)
        return re.find(style)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun sizeFromCss(raw: String): Int? {
        val n = Regex("""([\d.]+)""").find(raw)?.groupValues?.get(1)?.toFloatOrNull() ?: return null
        val px = when {
            raw.contains("pt") -> n * 1.33f
            raw.contains("em") -> n * 15f
            else -> n
        }
        return when {
            px <= 12f -> 2
            px <= 15f -> 3
            px <= 18f -> 4
            px <= 24f -> 5
            px <= 32f -> 6
            else -> 7
        }
    }

    internal fun parseCssColor(raw: String?): Int? {
        val s = raw?.trim()?.lowercase()?.removeSurrounding("\"")?.removeSurrounding("'") ?: return null
        if (s.isEmpty() || s == "inherit" || s == "transparent" || s == "currentcolor") return null
        NAMED[s]?.let { return it }
        if (s.startsWith("#")) {
            val h = s.substring(1)
            val hex = when (h.length) {
                3 -> h.map { "$it$it" }.joinToString("")
                6 -> h
                8 -> h.substring(0, 6)
                else -> return null
            }
            val v = hex.toLongOrNull(16) ?: return null
            return (0xFF000000L or v).toInt()
        }
        val rgb = Regex("""rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([0-9.]+))?""").find(s) ?: return null
        val r = rgb.groupValues[1].toInt().coerceIn(0, 255)
        val g = rgb.groupValues[2].toInt().coerceIn(0, 255)
        val b = rgb.groupValues[3].toInt().coerceIn(0, 255)
        val alpha = rgb.groupValues.getOrNull(4)?.toFloatOrNull()?.let { (it.coerceIn(0f, 1f) * 255).toInt() } ?: 0xFF
        return (alpha shl 24) or (r shl 16) or (g shl 8) or b
    }

    private val DETECT_PLAYER = Regex(
        """detectPlayer\s*\(\s*['"][^'"]+['"]\s*,\s*['"]([^'"]+)['"]\s*,\s*['"]([^'"]+)['"]""" +
            """(?:\s*,\s*['"]?(\d+)['"]?)?(?:\s*,\s*['"]?(\d+)['"]?)?""",
        RegexOption.IGNORE_CASE,
    )
    private val IFRAME_SRC = Regex("""<iframe[^>]*\ssrc\s*=\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
    private val IFRAME_WIDTH = Regex("""<iframe[^>]*\swidth\s*=\s*['"]?(\d+)""", RegexOption.IGNORE_CASE)
    private val IFRAME_HEIGHT = Regex("""<iframe[^>]*\sheight\s*=\s*['"]?(\d+)""", RegexOption.IGNORE_CASE)
    private val AUDIO_TYPES = setOf("mp3", "wma", "wav", "ogg", "m4a", "aac", "flac", "ra", "ram")
    private val VIDEO_TYPES = setOf("mp4", "webm", "mov", "m4v", "3gp", "wmv", "avi", "mpg", "mpeg", "rm", "rmvb", "asf", "flv")
    private val AUDIO_EXT = listOf(".mp3", ".wma", ".wav", ".ogg", ".m4a", ".aac", ".flac")
    private val VIDEO_EXT = listOf(".mp4", ".webm", ".mov", ".m4v", ".3gp")
    private val EMBED_HINTS = listOf(
        "player.bilibili.com", "youtube.com/embed", "youtube.com/watch", "youtu.be/",
        "player.youku.com", "v.qq.com", "music.163.com", "open.spotify.com",
    )

    private val URL_RE = Regex(
        "(?i)(?:https?://|www\\.)[^\\s<>\"'（）()【】，。、；]+|" +
            "(?:[a-z0-9][a-z0-9_-]*\\.)+(?:com|net|org|io|me|cc|tv|cn|jp|us|uk|de|fr|ru|xyz|top|link|app|dev|gg|info|biz|kr|tw|hk|co)" +
            "(?:/[^\\s<>\"'（）()【】，。、；]*)?"
    )

    private val NAMED = mapOf(
        "black" to 0xFF000000.toInt(),
        "white" to 0xFFFFFFFF.toInt(),
        "gray" to 0xFF808080.toInt(),
        "grey" to 0xFF808080.toInt(),
        "red" to 0xFFFF0000.toInt(),
        "green" to 0xFF008000.toInt(),
        "blue" to 0xFF0000FF.toInt(),
        "yellow" to 0xFFFFFF00.toInt(),
        "orange" to 0xFFFFA500.toInt(),
        "purple" to 0xFF800080.toInt(),
        "navy" to 0xFF000080.toInt(),
        "teal" to 0xFF008080.toInt(),
        "maroon" to 0xFF800000.toInt(),
        "silver" to 0xFFC0C0C0.toInt(),
        "olive" to 0xFF808000.toInt(),
        "lime" to 0xFF00FF00.toInt(),
        "aqua" to 0xFF00FFFF.toInt(),
        "fuchsia" to 0xFFFF00FF.toInt(),
        "darkred" to 0xFF8B0000.toInt(),
        "darkblue" to 0xFF00008B.toInt(),
        "darkgreen" to 0xFF006400.toInt(),
    )
}
