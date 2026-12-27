package com.gamemale.client

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.io.File
import java.net.URLEncoder

/** 勋章商城的一个分类。count 是站点写在分类芯片上的数量。 */
data class MedalCategory(
    val fid: String,
    val name: String,
    val count: Int = 0
)

/** 商城里的一枚售卖/展示勋章。id 是站点 medalid。 */
data class ShopMedal(
    val id: String,
    val name: String,
    val imageUrl: String,
    val categoryFid: String,
    val categoryName: String,
    val description: String = "",
    val author: String = "",
    val price: String = "",
    val stock: String = "",
    val claimCondition: String = "",
    val flags: String = "",
    val expireText: String = "",
    val canBuy: Boolean = false,
    val buyLabel: String = "",
    val unavailableReason: String = ""
) {
    val soldOut: Boolean
        get() = stock.trim() == "0" || unavailableReason.contains("无货")
}

/** 勋章博物馆总目录里的一条：名字对应介绍帖。 */
data class MuseumMedal(
    val name: String,
    val url: String,
    val imageUrl: String = "",
    val category: String = "",
    val aliases: List<String> = emptyList(),
    val fromSearch: Boolean = false
)

/** 我持有的一枚勋章，效果取当前等级。 */
data class OwnedMedal(
    val key: String,
    val name: String,
    val title: String,
    val imageUrl: String,
    val level: String,
    val description: String,
    val effects: List<String>,
    val nextLevel: String = "",
    val author: String = "",
    val expireText: String = "",
    val shown: Boolean = true
)

data class MedalHoldStat(
    val name: String,
    val held: String,
    val limit: String
)

data class ShopCatalog(
    val categories: List<MedalCategory>,
    val medals: List<ShopMedal>,
    val formhash: String = "",
    val cachedAt: Long = 0L
)

data class MuseumCatalog(
    val medals: List<MuseumMedal>,
    val cachedAt: Long = 0L
)

data class MyMedalPage(
    val medals: List<OwnedMedal>,
    val stats: List<MedalHoldStat> = emptyList()
)

/** 博物馆介绍帖里的一楼：官方说明或用户分享。 */
data class MuseumPost(
    val pid: String,
    val author: String,
    val time: String,
    val floor: String,
    val text: String,
    val official: Boolean,
    val images: List<String> = emptyList(),
    val pieces: List<MuseumPiece> = emptyList()
)

/** 博物馆预览里按原文顺序排列的一段文字或一张图。 */
sealed class MuseumPiece {
    data class Text(val text: String) : MuseumPiece()
    data class Image(val url: String, val width: Int = 0, val height: Int = 0) : MuseumPiece()
}

data class MuseumThread(
    val tid: String,
    val title: String,
    val url: String,
    val posts: List<MuseumPost>,
    val pageNo: Int,
    val pageCount: Int
)

data class MedalUiState(
    val shop: ShopCatalog? = null,
    val museum: MuseumCatalog? = null,
    val mine: MyMedalPage? = null,
    val selectedCategory: String = "",
    val query: String = "",
    val shopLoading: Boolean = false,
    val mineLoading: Boolean = false,
    val cacheRefreshing: Boolean = false,
    val cacheProgress: String = "",
    val error: String? = null,
    val mineError: String? = null,
    val needLogin: Boolean = false,
    val detailMedalId: String? = null,
    val detailOwnedKey: String? = null,
    val museumThread: MuseumThread? = null,
    val museumLoading: Boolean = false,
    val museumError: String? = null,
    val buyBusy: Boolean = false,
    val buyMessage: String? = null,
    val museumSearchLoading: Boolean = false,
    val museumSearchHits: List<MuseumMedal> = emptyList(),
    val museumSearchError: String? = null
) {
    val selectedShopMedal: ShopMedal?
        get() = shop?.medals?.firstOrNull { it.id == detailMedalId }

    val selectedOwnedMedal: OwnedMedal?
        get() = mine?.medals?.firstOrNull { it.key == detailOwnedKey }
}

/**
 * 勋章商城 / 我的勋章 / 博物馆目录的解析、匹配与本地缓存。
 *
 * 页面来源：
 * - 商城：plugin.php?id=wodexunzhang:showxunzhang&fid=&page=
 * - 我的勋章：plugin.php?id=wodexunzhang:showxunzhang&action=my
 * - 博物馆总目录：forum.php?mod=viewthread&tid=12026
 */
object Medals {
    const val MUSEUM_TID = "12026"
    const val MUSEUM_FID = "138"
    const val SHOP_URL = SITE + "plugin.php?id=wodexunzhang:showxunzhang"
    const val MY_URL = SITE + "plugin.php?id=wodexunzhang:showxunzhang&action=my"
    const val MUSEUM_URL = SITE + "forum.php?mod=viewthread&tid=" + MUSEUM_TID

    fun shopUrl(fid: String, page: Int = 1): String =
        SHOP_URL + "&fid=" + fid + "&page=" + page.coerceAtLeast(1)

    /** 分类断行：中文名一行，英文和上限一行。TBA 拆成 ↪TBA / 动态通知。 */
    fun categoryLabelLines(name: String): Pair<String, String> {
        val trimmed = name.trim()
        if (trimmed.contains("TBA")) return "↪TBA" to "动态通知"
        val matched = Regex("^(.+?)\\s+([A-Za-z].*)$").find(trimmed) ?: return trimmed to ""
        val zh = matched.groupValues[1].trim()
        val en = matched.groupValues[2].replace(" ", "")
        return zh to en
    }

    fun museumSearchKeyword(name: String): String {
        var s = name.trim()
        s = s.replace(Regex("[（(][^）)]*[）)]"), "")
        s = s.replace(Regex("【[^】]*】"), "")
        s = s.replace(Regex("[『』「」]"), "")
        s = s.replace(Regex("[㊊㊋㊗㊙①②③⑩³²¹]+"), "")
        return s.trim().ifBlank { name.trim() }
    }

    fun museumSearchUrl(keyword: String): String {
        val q = URLEncoder.encode(museumSearchKeyword(keyword), "UTF-8")
        return SITE + "search.php?mod=forum&searchsubmit=yes&srchtxt=" + q +
            "&srchfid%5B%5D=" + MUSEUM_FID
    }

    fun museumThreadUrl(tid: String, page: Int = 1): String {
        val safePage = page.coerceAtLeast(1)
        return if (safePage <= 1) SITE + "thread-$tid-1-1.html"
        else SITE + "thread-$tid-$safePage-1.html"
    }

    fun isLoginPage(html: String): Boolean {
        if (html.contains("myfenleilist") || html.contains("我的勋章") || html.contains("myblok")) return false
        return html.contains("action=login") || html.contains("请先登录") || html.contains("立即登录")
    }

    fun parseCategories(html: String): List<MedalCategory> {
        val doc = Jsoup.parse(html, SITE)
        val out = ArrayList<MedalCategory>()
        for (a in doc.select(".myfenleilist a[href*=fid=]")) {
            val href = a.attr("href")
            val fid = Regex("[?&]fid=(\\d+)").find(href)?.groupValues?.get(1) ?: continue
            val count = a.selectFirst(".myfenleicount")?.text()?.trim()?.toIntOrNull() ?: 0
            val name = a.attr("title").ifBlank {
                a.clone().apply { select(".myfenleicount").remove() }.text()
            }.trim()
            if (name.isBlank()) continue
            if (out.none { it.fid == fid }) out.add(MedalCategory(fid, name, count))
        }
        return out
    }

    fun parseFormhash(html: String): String {
        val doc = Jsoup.parse(html, SITE)
        return doc.selectFirst("#medalid_f input[name=formhash]")?.attr("value").orEmpty()
            .ifBlank { doc.selectFirst("input[name=formhash]")?.attr("value").orEmpty() }
    }

    fun parseShopPage(html: String, category: MedalCategory? = null): List<ShopMedal> {
        val doc = Jsoup.parse(html, SITE)
        val cats = parseCategories(html)
        val current = category
            ?: cats.firstOrNull { html.contains("fid=${it.fid}") && doc.selectFirst(".myfenleilist a.myon")?.attr("href")?.contains("fid=${it.fid}") == true }
            ?: cats.firstOrNull { doc.selectFirst(".my_biaoti")?.text()?.trim() == it.name }
        val fid = current?.fid.orEmpty()
        val catName = current?.name ?: doc.selectFirst(".my_biaoti")?.text()?.trim().orEmpty()
        val out = ArrayList<ShopMedal>()
        for (blok in doc.select(".myfldiv > .myblok")) {
            parseShopMedal(blok, fid, catName)?.let { medal ->
                if (out.none { it.id == medal.id }) out.add(medal)
            }
        }
        return out
    }

    private fun parseShopMedal(blok: Element, fid: String, catName: String): ShopMedal? {
        val img = blok.selectFirst(".myimg img")
        val name = blok.selectFirst(".myimg p[title]")?.attr("title")?.trim()
            ?: img?.attr("alt")?.trim()
            ?: blok.selectFirst(".myimg p b")?.text()?.trim()
            ?: return null
        if (name.isBlank()) return null
        val tip = blok.selectFirst(".mytip")
        val buyBtn = blok.select(".myimg button[onclick*=goumai]").firstOrNull()
        val buyCall = buyBtn?.attr("onclick").orEmpty()
        val id = Regex("goumai'\\s*,\\s*(\\d+)").find(buyCall)?.groupValues?.get(1)
            ?: Regex("my(\\d+)").find(tip?.id().orEmpty())?.groupValues?.get(1)
            ?: Regex("my(\\d+)").find(img?.attr("onmouseover").orEmpty())?.groupValues?.get(1)
            ?: return null
        val buyPrice = Regex("goumai'\\s*,\\s*\\d+\\s*,\\s*'([^']*)'").find(buyCall)?.groupValues?.get(1)
            ?.replace("&nbsp;", " ")
            ?.replace('\u00a0', ' ')
            ?.trim()
            .orEmpty()
        val soldOut = blok.select(".myimg em").any { it.text().contains("无货") }
        val unavailable = soldOut || blok.select(".myimg em").any { it.text().contains("不可购买") }
        val flags = tip?.selectFirst(".mingcheng b")?.text()?.trim().orEmpty()
        val desc = tip?.selectFirst(".shuoming")?.text()?.trim().orEmpty()
        var author = ""
        var price = ""
        var stock = ""
        var claim = ""
        var expire = ""
        tip?.select("p.jiage")?.forEach { p ->
            val label = p.ownText().ifBlank { p.text() }.replace('\u00a0', ' ').trim()
            val value = p.selectFirst("b")?.text()?.replace('\u00a0', ' ')?.trim().orEmpty()
            when {
                p.hasClass("lingqu") || label.contains("领取条件") -> {
                    claim = p.selectFirst("b")?.text()?.trim()
                        ?: label.substringAfter("领取条件").trim()
                }
                label.contains("购买价格") -> price = value.ifBlank { label }
                label.contains("剩余库存") -> stock = value.ifBlank { label }
                label.contains("勋章作者") -> author = value.ifBlank { label }
                label.contains("离结束还有") || label.contains("有效期") -> expire = value.ifBlank { label }
            }
        }
        if (price.isBlank()) price = buyPrice
        return ShopMedal(
            id = id,
            name = name,
            imageUrl = preferHttps(img?.absUrl("src").orEmpty().ifBlank { img?.attr("src").orEmpty() }),
            categoryFid = fid,
            categoryName = catName,
            description = desc,
            author = author,
            price = price,
            stock = stock,
            claimCondition = claim,
            flags = flags,
            expireText = expire,
            canBuy = buyBtn != null && !unavailable,
            buyLabel = buyPrice.ifBlank { price },
            unavailableReason = when {
                soldOut -> "无货啦！"
                unavailable -> "不可购买"
                else -> ""
            }
        )
    }

    fun parseMyPage(html: String): MyMedalPage? {
        val doc = Jsoup.parse(html, SITE)
        val bloks = doc.select(".myfldiv > .myblok")
        if (bloks.isEmpty() && !html.contains("我的勋章")) return null
        val medals = ArrayList<OwnedMedal>()
        for (blok in bloks) {
            val key = blok.attr("key").ifBlank {
                Regex("my(\\d+)").find(blok.selectFirst(".mytip")?.id().orEmpty())?.groupValues?.get(1)
            }.orEmpty()
            if (key.isBlank()) continue
            val img = blok.selectFirst(".myimg img")
            val shortName = blok.selectFirst(".myimg p[title]")?.attr("title")?.trim()
                ?: img?.attr("alt")?.trim()
                ?: continue
            val tip = blok.selectFirst(".mytip")
            val mingcheng = tip?.selectFirst(".mingcheng")
            val level = mingcheng?.selectFirst("b")?.text()?.trim().orEmpty()
            val title = mingcheng?.clone()?.apply { select("b").remove() }?.text()?.trim()
                ?.ifBlank { shortName } ?: shortName
            val effects = tip?.select("p.jiage.shuxing")?.map { it.text().replace('\u00a0', ' ').trim() }
                ?.filter { it.isNotBlank() }
                .orEmpty()
            var next = ""
            var author = ""
            var expire = ""
            tip?.select("p.jiage")?.forEach { p ->
                val label = p.ownText().ifBlank { p.text() }.replace('\u00a0', ' ').trim()
                val value = p.selectFirst("b")?.text()?.replace('\u00a0', ' ')?.trim().orEmpty()
                when {
                    label.contains("下一级") -> next = value.ifBlank { label }
                    label.contains("勋章作者") -> author = value
                    label.contains("有效期") -> expire = value.ifBlank { label }
                }
            }
            val shown = blok.selectFirst("input.xianshi_js")?.hasAttr("checked") ?: true
            medals.add(
                OwnedMedal(
                    key = key,
                    name = shortName,
                    title = title,
                    imageUrl = preferHttps(img?.absUrl("src").orEmpty().ifBlank { img?.attr("src").orEmpty() }),
                    level = level,
                    description = tip?.selectFirst(".shuoming")?.text()?.trim().orEmpty(),
                    effects = effects,
                    nextLevel = next,
                    author = author,
                    expireText = expire,
                    shown = shown
                )
            )
        }
        val stats = doc.select(".stat_item").mapNotNull { item ->
            val name = item.selectFirst(".stat_name")?.text()?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val held = item.selectFirst(".stat_count strong")?.text()?.trim().orEmpty()
            val limit = item.selectFirst(".stat_count span")?.text()?.trim().orEmpty()
            MedalHoldStat(name, held, limit)
        }
        return MyMedalPage(medals, stats)
    }

    fun parseMuseumCatalog(html: String): MuseumCatalog? {
        val doc = Jsoup.parse(html, SITE)
        if (!html.contains("徽章博物馆") && !html.contains("勋章博物馆") && doc.select("a[href*=thread-] strong").isEmpty()) {
            return null
        }
        val medals = ArrayList<MuseumMedal>()
        var category = ""
        val posts = doc.select("td.t_f, div.t_f")
        val roots = if (posts.isNotEmpty()) posts else listOf(doc.body() ?: return null)
        for (root in roots) {
            val heading = root.select("font, strong, b").map { it.text().trim() }
                .firstOrNull { it.length in 2..24 && (it.contains("Male") || it.contains("Equip") || it.contains("Gift") || it.contains("Spell") || it.contains("Asset") || it.contains("Pet") || it.contains("Forum") || it.contains("Prize") || it.contains("Story") || it.contains("Plot") || it.contains("Major") || it.contains("Maid") || it.contains("Skill") || it.contains("Deposit") || it.contains("Salary") || it.contains("Deco")) }
            if (!heading.isNullOrBlank()) category = heading
            for (a in root.select("a[href*=thread-]")) {
                val name = a.selectFirst("strong")?.text()?.trim() ?: a.text().trim()
                if (name.isBlank() || name.length > 40) continue
                val href = a.absUrl("href").ifBlank { a.attr("href") }
                val tid = Site.threadTidOf(href) ?: continue
                if (tid == MUSEUM_TID) continue
                val row = a.parents().firstOrNull { it.tagName() == "tr" }
                val img = row?.selectFirst("img") ?: a.parent()?.selectFirst("img")
                val image = img?.attr("file")?.ifBlank { img.absUrl("src") }.orEmpty()
                    .ifBlank { img?.attr("src").orEmpty() }
                val url = museumThreadUrl(tid)
                if (medals.none { it.url == url || (it.name == name && it.category == category) }) {
                    medals.add(MuseumMedal(name, url, preferHttps(image), category))
                }
            }
        }
        if (medals.isEmpty()) return null
        return MuseumCatalog(medals)
    }

    fun parseMuseumThread(html: String, fallbackTid: String = ""): MuseumThread? {
        val page = runCatching { Site.parseThread(html) }.getOrNull() ?: return null
        if (page.posts.isEmpty()) return null
        val tid = fallbackTid.ifBlank {
            Regex("thread-(\\d+)-").find(html)?.groupValues?.get(1)
                ?: Regex("[?&]tid=(\\d+)").find(html)?.groupValues?.get(1)
                .orEmpty()
        }
        val posts = page.posts.mapIndexed { index, post ->
            val pieces = postPieces(html, post.pid).ifEmpty { piecesFromBlocks(post) }
            MuseumPost(
                pid = post.pid,
                author = post.author,
                time = post.time,
                floor = post.floor.ifBlank { (index + 1).toString() },
                text = pieces.filterIsInstance<MuseumPiece.Text>().joinToString("\n") { it.text }
                    .ifBlank { postPlainText(html, post.pid).ifBlank { blocksText(post) } },
                official = post.isOp || index == 0 && page.pageNo <= 1,
                images = pieces.filterIsInstance<MuseumPiece.Image>().map { it.url }
                    .ifEmpty { postImages(html, post) },
                pieces = pieces
            )
        }
        return MuseumThread(
            tid = tid,
            title = page.subject,
            url = museumThreadUrl(tid.ifBlank { fallbackTid }, page.pageNo),
            posts = posts,
            pageNo = page.pageNo,
            pageCount = page.pageCount.coerceAtLeast(1)
        )
    }

    internal fun postPieces(html: String, pid: String): List<MuseumPiece> {
        if (pid.isBlank()) return emptyList()
        val doc = Jsoup.parse(html, SITE)
        val node = doc.getElementById("postmessage_$pid")
            ?: doc.selectFirst("[id=postmessage_$pid]")
            ?: return emptyList()
        val out = ArrayList<MuseumPiece>()
        val buf = StringBuilder()
        fun flush() {
            val text = tidyPostText(buf.toString())
            buf.clear()
            if (text.isNotBlank()) out.add(MuseumPiece.Text(text))
        }
        fun walk(n: Node) {
            when (n) {
                is TextNode -> buf.append(n.wholeText)
                is Element -> {
                    val tag = n.tagName().lowercase()
                    if (tag == "script" || tag == "style") return
                    if (n.hasClass("tip") || n.hasClass("aimg_tip") || n.hasClass("attach_nopermission")) return
                    if (tag == "i" && n.hasClass("pstatus")) return
                    if (tag == "br") {
                        buf.append('\n')
                        return
                    }
                    if (tag == "img") {
                        val src = n.absUrl("file").ifBlank { n.absUrl("zoomfile") }
                            .ifBlank { n.absUrl("src") }.ifBlank { n.attr("src") }
                        if (usablePostImage(src)) {
                            flush()
                            out.add(
                                MuseumPiece.Image(
                                    preferHttps(src),
                                    n.attr("width").filter { it.isDigit() }.toIntOrNull() ?: 0,
                                    n.attr("height").filter { it.isDigit() }.toIntOrNull() ?: 0
                                )
                            )
                        }
                        return
                    }
                    n.childNodes().forEach { walk(it) }
                    if (tag == "p" || tag == "div" || tag == "li" || tag == "tr" || tag.startsWith("h")) {
                        buf.append('\n')
                    }
                }
            }
        }
        node.childNodes().forEach { walk(it) }
        flush()
        return out
    }

    private fun piecesFromBlocks(post: PostItem): List<MuseumPiece> {
        val out = ArrayList<MuseumPiece>()
        fun take(blocks: List<Block>) {
            blocks.forEach { block ->
                when (block) {
                    is Block.Text -> tidyPostText(block.text).takeIf { it.isNotBlank() }?.let {
                        out.add(MuseumPiece.Text(it))
                    }
                    is Block.Image -> if (usablePostImage(block.url)) {
                        out.add(MuseumPiece.Image(preferHttps(block.url), block.width, block.height))
                    }
                    is Block.Quote -> take(block.blocks)
                    is Block.Spoiler -> take(block.blocks)
                    is Block.Notice -> take(block.blocks)
                    else -> Unit
                }
            }
        }
        take(post.blocks)
        return out
    }

    private fun postPlainText(html: String, pid: String): String {
        if (pid.isBlank()) return ""
        val doc = Jsoup.parse(html, SITE)
        val node = doc.getElementById("postmessage_$pid") ?: return ""
        node.select("script, style, i.pstatus, .aimg_tip, .tip, .attach_nopermission").remove()
        node.select("br").forEach { it.after("\n") }
        node.select("p, div, li, tr, h1, h2, h3, h4").forEach { it.append("\n") }
        return tidyPostText(node.wholeText())
    }

    internal fun tidyPostText(raw: String): String {
        var text = raw.replace('\u00a0', ' ')
        text = text.replace(Regex("本[帖贴]最后由[^\\n]*?编辑"), "")
        text = text.replace(Regex("""[^\s]+\.(?:gif|jpe?g|png|webp|bmp)\s*\([^)]*下载次数[^)]*\)""", RegexOption.IGNORE_CASE), "")
        text = text.replace("下载附件", "")
        text = text.replace("保存到相册", "")
        text = text.replace(Regex("""\d{4}-\d{1,2}-\d{1,2}\s+\d{1,2}:\d{2}\s*上传"""), "")
        text = text.lines().joinToString("\n") { it.replace(Regex("[ \\t]+"), " ").trim() }
        return text.replace(Regex("\\n{3,}"), "\n\n").trim()
    }

    private fun postImages(html: String, post: PostItem): List<String> {
        val fromBlocks = post.blocks.mapNotNull { block ->
            (block as? Block.Image)?.url?.takeIf { it.isNotBlank() }
        }
        val fromHtml = if (post.pid.isBlank()) emptyList() else {
            val doc = Jsoup.parse(html, SITE)
            val node = doc.getElementById("postmessage_" + post.pid)
            node?.select("img")?.mapNotNull { img ->
                val src = img.absUrl("file").ifBlank { img.absUrl("src") }.ifBlank { img.attr("src") }
                src.takeIf { usablePostImage(it) }
            }.orEmpty()
        }
        return (fromBlocks + fromHtml).map { preferHttps(it) }.distinct()
    }

    private fun usablePostImage(url: String): Boolean {
        if (url.isBlank()) return false
        val lower = url.lowercase()
        if (lower.contains("smiley") || lower.contains("static/image/common")) return false
        if (lower.contains("avatar") || lower.contains("none.gif")) return false
        return lower.contains("gamemale.com") || lower.startsWith("http")
    }

    fun parseMuseumSearch(html: String, keyword: String): List<MuseumMedal> {
        val hits = Site.parseSearchResults(html)
        val key = normalizeName(museumSearchKeyword(keyword))
        return hits.mapNotNull { item ->
            if (item.tid.isBlank() || item.tid == MUSEUM_TID) return@mapNotNull null
            val title = normalizeName(item.title)
            if (key.isBlank() || !(title.contains(key) || key.contains(title) && title.length >= 2)) {
                return@mapNotNull null
            }
            MuseumMedal(
                name = item.title,
                url = museumThreadUrl(item.tid),
                category = item.typeName.orEmpty(),
                aliases = listOf(keyword),
                fromSearch = true
            )
        }.sortedByDescending { hit ->
            val title = normalizeName(hit.name)
            when {
                title == key -> 3
                title.contains(key) || key.contains(title) -> 2
                else -> 1
            }
        }
    }

    fun rememberMuseumMatch(catalog: MuseumCatalog?, shopName: String, hit: MuseumMedal): MuseumCatalog {
        val current = catalog ?: MuseumCatalog(emptyList())
        val existing = current.medals.firstOrNull { it.url == hit.url }
        val updated = if (existing != null) {
            current.medals.map { medal ->
                if (medal.url != hit.url) medal
                else medal.copy(aliases = (medal.aliases + shopName + hit.aliases).distinct())
            }
        } else {
            current.medals + hit.copy(
                name = shopName.ifBlank { hit.name },
                aliases = (hit.aliases + shopName + hit.name).distinct(),
                fromSearch = true
            )
        }
        return current.copy(medals = updated, cachedAt = System.currentTimeMillis())
    }

    fun mergeMuseumCatalog(fresh: MuseumCatalog, old: MuseumCatalog?): MuseumCatalog {
        val extras = old?.medals.orEmpty().filter { it.fromSearch || it.aliases.isNotEmpty() }
        val merged = fresh.medals.toMutableList()
        extras.forEach { extra ->
            val index = merged.indexOfFirst { it.url == extra.url }
            if (index >= 0) {
                val cur = merged[index]
                merged[index] = cur.copy(aliases = (cur.aliases + extra.aliases + extra.name).distinct())
            } else if (merged.none { normalizeName(it.name) == normalizeName(extra.name) }) {
                merged.add(extra)
            }
        }
        return fresh.copy(medals = merged, cachedAt = fresh.cachedAt)
    }

    private fun blocksText(post: PostItem): String {
        return tidyPostText(
            post.blocks.joinToString("\n") { block ->
                when (block) {
                    is Block.Text -> block.text
                    is Block.Image -> ""
                    else -> block.toString()
                }
            }
        )
    }

    fun matchMuseum(name: String, catalog: MuseumCatalog?, imageUrl: String = ""): MuseumMedal? {
        val medals = catalog?.medals.orEmpty()
        if (medals.isEmpty() || name.isBlank()) return null
        val key = normalizeName(name)
        if (key.isBlank()) return null
        medals.firstOrNull { normalizeName(it.name) == key }?.let { return it }
        medals.firstOrNull { medal -> medal.aliases.any { normalizeName(it) == key } }?.let { return it }
        val prefixHits = medals.filter {
            val mk = normalizeName(it.name)
            mk.startsWith(key) || key.startsWith(mk)
        }
        if (prefixHits.size == 1) return prefixHits.first()
        val containHits = medals.filter {
            val mk = normalizeName(it.name)
            mk.contains(key) || key.contains(mk)
        }
        if (containHits.size == 1) return containHits.first()
        if (imageUrl.isNotBlank()) {
            val file = imageUrl.substringAfterLast('/').substringBefore('?')
            if (file.length >= 8) {
                medals.firstOrNull { it.imageUrl.contains(file) }?.let { return it }
            }
        }
        return prefixHits.firstOrNull() ?: containHits.firstOrNull()
    }

    fun normalizeName(raw: String): String {
        var s = raw.trim()
        s = s.replace('‧', '·').replace('・', '·').replace('•', '·')
        s = s.replace(Regex("[（(][^）)]*[）)]"), "")
        s = s.replace(Regex("【[^】]*】"), "")
        s = s.replace("『", "").replace("』", "").replace("「", "").replace("」", "")
        s = s.replace(" ", "").replace("\u3000", "")
        return s.lowercase()
    }

    fun buyBody(formhash: String, medalId: String): String {
        val pairs = listOf(
            "formhash" to formhash,
            "action" to "goumai",
            "medalid" to medalId
        )
        return pairs.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
    }

    fun parseBuyResult(html: String): Pair<Boolean, String> {
        val notice = Site.attachPayNotice(html)
        val plain = Jsoup.parse(html).text()
        val text = notice ?: plain.take(80)
        val failKeys = listOf("失败", "不足", "不能购买", "无法购买", "不可购买", "库存", "已经拥有", "已拥有", "权限", "错误")
        val okKeys = listOf("成功", "购买成功", "已购买", "获得勋章")
        val failed = failKeys.any { plain.contains(it) } && okKeys.none { plain.contains(it) }
        val ok = !failed && (okKeys.any { plain.contains(it) } || html.contains("我的勋章") || html.contains("myblok"))
        val message = when {
            notice != null -> notice
            ok -> "购买成功"
            failed -> text.ifBlank { "购买失败" }
            else -> text.ifBlank { "站点已返回结果，请到我的勋章里核对" }
        }
        return ok to message
    }

    fun mergeShopPages(category: MedalCategory, pages: List<List<ShopMedal>>): List<ShopMedal> {
        val out = ArrayList<ShopMedal>()
        for (page in pages) {
            for (medal in page) {
                if (out.none { it.id == medal.id }) {
                    out.add(medal.copy(categoryFid = category.fid, categoryName = category.name))
                }
            }
        }
        return out
    }
}

/** 勋章商城与博物馆目录的本地缓存，支持手动刷新后整包覆盖。 */
object MedalStore {
    private var dir: File? = null

    fun init(ctx: Context) {
        val d = File(ctx.applicationContext.filesDir, "medals")
        d.mkdirs()
        File(d, "museum_threads").mkdirs()
        dir = d
    }

    fun loadShop(): ShopCatalog? = readJson("shop.json")?.let { parseShopJson(it) }
    fun loadMuseum(): MuseumCatalog? = readJson("museum.json")?.let { parseMuseumJson(it) }
    fun loadMine(): MyMedalPage? = readJson("mine.json")?.let { parseMineJson(it) }

    fun saveShop(catalog: ShopCatalog) {
        writeJson("shop.json", shopJson(catalog.copy(cachedAt = catalog.cachedAt.takeIf { it > 0 } ?: System.currentTimeMillis())))
    }

    fun saveMuseum(catalog: MuseumCatalog) {
        writeJson("museum.json", museumJson(catalog.copy(cachedAt = catalog.cachedAt.takeIf { it > 0 } ?: System.currentTimeMillis())))
    }

    fun saveMine(page: MyMedalPage) {
        writeJson("mine.json", mineJson(page))
    }

    fun loadMuseumThread(tid: String): MuseumThread? {
        val obj = readJson("museum_threads/$tid.json") ?: return null
        if (obj.optInt("cacheVersion") < 5) return null
        return parseMuseumThreadJson(obj)
    }

    fun saveMuseumThread(thread: MuseumThread) {
        if (thread.tid.isBlank()) return
        writeJson("museum_threads/${thread.tid}.json", museumThreadJson(thread))
    }

    private fun file(name: String): File? = dir?.let { File(it, name) }

    private fun readJson(name: String): JSONObject? {
        val f = file(name) ?: return null
        if (!f.exists() || f.length() <= 0L) return null
        return runCatching { JSONObject(f.readText()) }.getOrNull()
    }

    private fun writeJson(name: String, obj: JSONObject) {
        val f = file(name) ?: return
        f.parentFile?.mkdirs()
        runCatching { f.writeText(obj.toString()) }
    }

    private fun shopJson(catalog: ShopCatalog): JSONObject {
        val cats = JSONArray()
        catalog.categories.forEach { c ->
            cats.put(JSONObject().put("fid", c.fid).put("name", c.name).put("count", c.count))
        }
        val medals = JSONArray()
        catalog.medals.forEach { m ->
            medals.put(
                JSONObject()
                    .put("id", m.id).put("name", m.name).put("imageUrl", m.imageUrl)
                    .put("categoryFid", m.categoryFid).put("categoryName", m.categoryName)
                    .put("description", m.description).put("author", m.author)
                    .put("price", m.price).put("stock", m.stock)
                    .put("claimCondition", m.claimCondition).put("flags", m.flags)
                    .put("expireText", m.expireText).put("canBuy", m.canBuy)
                    .put("buyLabel", m.buyLabel).put("unavailableReason", m.unavailableReason)
            )
        }
        return JSONObject()
            .put("formhash", catalog.formhash)
            .put("cachedAt", catalog.cachedAt)
            .put("categories", cats)
            .put("medals", medals)
    }

    private fun parseShopJson(obj: JSONObject): ShopCatalog? {
        val cats = obj.optJSONArray("categories") ?: return null
        val medals = obj.optJSONArray("medals") ?: JSONArray()
        val categories = ArrayList<MedalCategory>()
        for (i in 0 until cats.length()) {
            val c = cats.optJSONObject(i) ?: continue
            categories.add(MedalCategory(c.optString("fid"), c.optString("name"), c.optInt("count")))
        }
        val list = ArrayList<ShopMedal>()
        for (i in 0 until medals.length()) {
            val m = medals.optJSONObject(i) ?: continue
            list.add(
                ShopMedal(
                    id = m.optString("id"),
                    name = m.optString("name"),
                    imageUrl = m.optString("imageUrl"),
                    categoryFid = m.optString("categoryFid"),
                    categoryName = m.optString("categoryName"),
                    description = m.optString("description"),
                    author = m.optString("author"),
                    price = m.optString("price"),
                    stock = m.optString("stock"),
                    claimCondition = m.optString("claimCondition"),
                    flags = m.optString("flags"),
                    expireText = m.optString("expireText"),
                    canBuy = m.optBoolean("canBuy"),
                    buyLabel = m.optString("buyLabel"),
                    unavailableReason = m.optString("unavailableReason")
                )
            )
        }
        if (categories.isEmpty() && list.isEmpty()) return null
        return ShopCatalog(categories, list, obj.optString("formhash"), obj.optLong("cachedAt"))
    }

    private fun museumJson(catalog: MuseumCatalog): JSONObject {
        val arr = JSONArray()
        catalog.medals.forEach { m ->
            val aliases = JSONArray()
            m.aliases.forEach { aliases.put(it) }
            arr.put(
                JSONObject().put("name", m.name).put("url", m.url)
                    .put("imageUrl", m.imageUrl).put("category", m.category)
                    .put("aliases", aliases).put("fromSearch", m.fromSearch)
            )
        }
        return JSONObject().put("cachedAt", catalog.cachedAt).put("medals", arr)
    }

    private fun parseMuseumJson(obj: JSONObject): MuseumCatalog? {
        val arr = obj.optJSONArray("medals") ?: return null
        val list = ArrayList<MuseumMedal>()
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val aliases = ArrayList<String>()
            val aa = m.optJSONArray("aliases")
            if (aa != null) for (j in 0 until aa.length()) aliases.add(aa.optString(j))
            list.add(
                MuseumMedal(
                    m.optString("name"), m.optString("url"), m.optString("imageUrl"), m.optString("category"),
                    aliases, m.optBoolean("fromSearch")
                )
            )
        }
        if (list.isEmpty()) return null
        return MuseumCatalog(list, obj.optLong("cachedAt"))
    }

    private fun mineJson(page: MyMedalPage): JSONObject {
        val medals = JSONArray()
        page.medals.forEach { m ->
            val effects = JSONArray()
            m.effects.forEach { effects.put(it) }
            medals.put(
                JSONObject()
                    .put("key", m.key).put("name", m.name).put("title", m.title)
                    .put("imageUrl", m.imageUrl).put("level", m.level)
                    .put("description", m.description).put("effects", effects)
                    .put("nextLevel", m.nextLevel).put("author", m.author)
                    .put("expireText", m.expireText).put("shown", m.shown)
            )
        }
        val stats = JSONArray()
        page.stats.forEach { s ->
            stats.put(JSONObject().put("name", s.name).put("held", s.held).put("limit", s.limit))
        }
        return JSONObject().put("medals", medals).put("stats", stats)
    }

    private fun parseMineJson(obj: JSONObject): MyMedalPage? {
        val arr = obj.optJSONArray("medals") ?: return null
        val medals = ArrayList<OwnedMedal>()
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val effects = ArrayList<String>()
            val ea = m.optJSONArray("effects")
            if (ea != null) for (j in 0 until ea.length()) effects.add(ea.optString(j))
            medals.add(
                OwnedMedal(
                    key = m.optString("key"),
                    name = m.optString("name"),
                    title = m.optString("title"),
                    imageUrl = m.optString("imageUrl"),
                    level = m.optString("level"),
                    description = m.optString("description"),
                    effects = effects,
                    nextLevel = m.optString("nextLevel"),
                    author = m.optString("author"),
                    expireText = m.optString("expireText"),
                    shown = m.optBoolean("shown", true)
                )
            )
        }
        val stats = ArrayList<MedalHoldStat>()
        val sa = obj.optJSONArray("stats")
        if (sa != null) for (i in 0 until sa.length()) {
            val s = sa.optJSONObject(i) ?: continue
            stats.add(MedalHoldStat(s.optString("name"), s.optString("held"), s.optString("limit")))
        }
        return MyMedalPage(medals, stats)
    }

    private fun museumThreadJson(thread: MuseumThread): JSONObject {
        val posts = JSONArray()
        thread.posts.forEach { p ->
            posts.put(
                JSONObject()
                    .put("pid", p.pid).put("author", p.author).put("time", p.time)
                    .put("floor", p.floor).put("text", p.text).put("official", p.official)
                    .put("images", JSONArray().also { arr -> p.images.forEach { arr.put(it) } })
                    .put("pieces", JSONArray().also { arr ->
                        p.pieces.forEach { piece ->
                            when (piece) {
                                is MuseumPiece.Text -> arr.put(JSONObject().put("type", "text").put("text", piece.text))
                                is MuseumPiece.Image -> arr.put(
                                    JSONObject().put("type", "image").put("url", piece.url)
                                        .put("width", piece.width).put("height", piece.height)
                                )
                            }
                        }
                    })
            )
        }
        return JSONObject()
            .put("tid", thread.tid).put("title", thread.title).put("url", thread.url)
            .put("pageNo", thread.pageNo).put("pageCount", thread.pageCount)
            .put("cacheVersion", 5)
            .put("posts", posts)
    }

    private fun parseMuseumThreadJson(obj: JSONObject): MuseumThread? {
        val arr = obj.optJSONArray("posts") ?: return null
        val posts = ArrayList<MuseumPost>()
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            posts.add(
                MuseumPost(
                    pid = p.optString("pid"),
                    author = p.optString("author"),
                    time = p.optString("time"),
                    floor = p.optString("floor"),
                    text = p.optString("text"),
                    official = p.optBoolean("official"),
                    images = buildList {
                        val ia = p.optJSONArray("images")
                        if (ia != null) for (j in 0 until ia.length()) add(ia.optString(j))
                    },
                    pieces = buildList {
                        val pa = p.optJSONArray("pieces")
                        if (pa != null) for (j in 0 until pa.length()) {
                            val piece = pa.optJSONObject(j) ?: continue
                            when (piece.optString("type")) {
                                "image" -> add(
                                    MuseumPiece.Image(
                                        piece.optString("url"),
                                        piece.optInt("width"),
                                        piece.optInt("height")
                                    )
                                )
                                else -> piece.optString("text").takeIf { it.isNotBlank() }?.let {
                                    add(MuseumPiece.Text(it))
                                }
                            }
                        }
                    }
                )
            )
        }
        if (posts.isEmpty()) return null
        return MuseumThread(
            tid = obj.optString("tid"),
            title = obj.optString("title"),
            url = obj.optString("url"),
            posts = posts,
            pageNo = obj.optInt("pageNo", 1),
            pageCount = obj.optInt("pageCount", 1)
        )
    }
}
