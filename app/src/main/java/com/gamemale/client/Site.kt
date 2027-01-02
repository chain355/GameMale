package com.gamemale.client

import org.jsoup.Jsoup
import org.jsoup.nodes.Comment
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

const val SITE = "https://www.gamemale.com/"

/** 全站搜索范围，对应电脑版搜索页顶部的帖子 / 日志 / 相册 / 群组 / 用户。 */
enum class SearchKind(val mod: String, val label: String) {
    Forum("forum", "帖子"),
    Blog("blog", "日志"),
    Album("album", "相册"),
    Group("group", "群组"),
    User("user", "用户");

    val placeholder: String get() = "搜索$label"
    val emptyTitle: String get() = "没有找到相关$label"

    companion object {
        fun fromMod(mod: String?): SearchKind =
            entries.firstOrNull { it.mod.equals(mod, ignoreCase = true) } ?: Forum

        fun fromUrl(url: String): SearchKind {
            val mod = Regex("[?&]mod=([^&]+)").find(url)?.groupValues?.get(1)
            return fromMod(mod)
        }

        fun fromPref(raw: String?): SearchKind =
            entries.firstOrNull { it.mod == raw || it.name.equals(raw, ignoreCase = true) } ?: Forum
    }
}

fun isSiteSearchUrl(url: String): Boolean = url.contains("search.php")

fun searchQueryOf(url: String): String {
    val raw = Regex("[?&](?:srchtxt|kw|username)=([^&]*)").find(url)?.groupValues?.get(1).orEmpty()
    if (raw.isEmpty()) return ""
    return runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
}

/** 请求地址优先走 HTTPS：页面里残留的 http 链接先升级，避免明文请求被系统拦截。 */
fun preferHttps(url: String): String {
    val trimmed = url.trim()
    return if (trimmed.startsWith("http://", ignoreCase = true)) {
        "https://" + trimmed.substring(7)
    } else {
        trimmed
    }
}

/**
 * 底部导航直达版块：按发布时间倒序（不是最后回复）。
 * 列表地址仍带 mobile=yes，方便沿用原来的路由和快照键；直连取页时会改成
 * mobile=no，因为电脑 UA 带 mobile=yes 会被转到 misc.php?mod=mobile。
 * 详情不带 mobile=，取页时补 mobile=no，继续用电脑模板。
 */
const val ANIME_URL =
    SITE + "forum.php?mod=forumdisplay&fid=150&filter=dateline&orderby=dateline&typeid=831&mobile=yes"
const val GAME_URL =
    SITE + "forum.php?mod=forumdisplay&fid=152&filter=dateline&orderby=dateline&typeid=737&mobile=yes"

/** 电脑版论坛首页。底栏「首页」用它做探索版刷帖，不替换动漫/游戏。 */
const val EXPLORE_URL = SITE + "forum.php?mobile=no"

/** 首页 Pager 下标：0 关注、1 发现、2 我。动漫/游戏并入关注，收藏与浏览记录迁入「我」。 */
const val FOLLOW_TAB = 0
const val EXPLORE_TAB = 1
const val ROOT_TAB_COUNT = 3
const val PROFILE_TAB = 2

data class ForumItem(val name: String, val url: String, val icon: String?, val desc: String)

/** 电脑版首页里一条可点开的帖子。版块名用来跳进对应列表。 */
data class ExploreThread(
    val tid: String,
    val title: String,
    val url: String,
    val author: String,
    val board: String,
    val boardUrl: String,
    val thumbs: List<String> = emptyList(),
    val authorUid: String = "",
)

data class ExploreFeed(val title: String, val threads: List<ExploreThread>)

data class ExploreLink(val name: String, val url: String, val icon: String? = null)

/** 分区里的一个版块。子版块挂在父版块里，并带上自己的图标。 */
data class ExploreBoard(
    val name: String,
    val url: String,
    val icon: String?,
    val threads: String,
    val posts: String,
    val lastTitle: String,
    val lastUrl: String,
    /** 最后回复的短相对时间，例如「昨天」「3小时前」。 */
    val lastMeta: String,
    val lastAuthor: String = "",
    val children: List<ExploreLink> = emptyList(),
)

data class ExploreGroup(val name: String, val boards: List<ExploreBoard>)

data class ExploreNotice(val title: String, val url: String, val date: String)

data class ExploreSlide(val title: String, val url: String, val image: String)

data class ExploreHome(
    val notices: List<ExploreNotice>,
    val feeds: List<ExploreFeed>,
    val groups: List<ExploreGroup>,
    val slides: List<ExploreSlide> = emptyList(),
)

data class ThreadItem(
    val tid: String,
    val title: String,
    val url: String,
    val typeName: String?,
    val author: String,
    val date: String,
    val replies: String,
    val views: String,
    val sticky: Boolean,
    val thumbs: List<String> = emptyList(),
    val avatar: String = "",
    /** 「全部关注」合并列表里这条帖子的来源板块名；普通板块列表为空。 */
    val board: String = "",
    /** 发帖人 UID，用于屏蔽用户（列表里拿不到时为空，回退按用户名匹配）。 */
    val authorUid: String = "",
    /** 分类标签链接（forum.php?mod=forumdisplay&fid=..&filter=typeid&typeid=..）。 */
    val typeUrl: String = "",
    /** 来源板块根地址，合并关注列表里的板块标签点击后进入该板块。 */
    val boardUrl: String = ""
)

data class CatTab(val label: String, val url: String)

data class ForumPage(
    val title: String,
    val cats: List<CatTab>,
    val threads: List<ThreadItem>,
    val pages: List<Pair<Int, String>>,
    val pageNo: Int,
    val pageCount: Int,
    /** 群组首页/讨论区顶部的通栏横幅。 */
    val banner: String = "",
    /** 群组小图标，给版块头像位用。 */
    val icon: String = "",
    /** 群组简介、加入方式和浏览权限。 */
    val notice: String = "",
    /** 群组首页里除横幅外的介绍图。 */
    val images: List<String> = emptyList(),
    /** 加入群组按钮的地址和文字。 */
    val joinUrl: String = "",
    val joinLabel: String = ""
)

data class AttachItem(val name: String, val url: String, val meta: String, val price: String?)

/**
 * 购买附件窗口（forum.php?mod=misc&action=attachpay&aid=..&tid=..）解析出来的信息。
 * 表单字段：formhash / referer / aid / paysubmit，提交目标带 tid。
 */
data class AttachPay(
    val action: String,
    val aid: String,
    val tid: String,
    val formhash: String,
    val referer: String,
    val fileName: String,
    val price: String,
    val balance: String
)

data class RatingSummary(val people: Int, val parts: List<String>)

enum class PostAlign { Start, Center, End }

/** 正文里的音视频：直链音频、直链视频，或 B 站等嵌入页。 */
enum class MediaKind { Audio, Video, Embed }

/** 正文一段文字上的局部样式。color/background 为 0 表示未指定；fontSize 为 HTML 1–7，0 表示默认。 */
data class TextMark(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val color: Int = 0,
    val background: Int = 0,
    val fontSize: Int = 0,
    val url: String = "",
)

data class TableCell(
    val blocks: List<Block>,
    val widthPercent: Float? = null,
)

/** 正文行内小图，例如表情，或和文字排在同一行的图标。index 指向占位符位置。 */
data class InlineImage(
    val index: Int,
    val url: String,
    val width: Int = 0,
    val height: Int = 0,
)

sealed interface Block {
    data class Text(
        val text: String,
        val marks: List<TextMark> = emptyList(),
        val align: PostAlign = PostAlign.Start,
        val images: List<InlineImage> = emptyList(),
    ) : Block
    data class Image(
        val url: String,
        val align: PostAlign = PostAlign.Start,
        /** 帖内 img 的 width/height，单位按网页像素；0 表示未知，展示时再按原图像素判断。 */
        val width: Int = 0,
        val height: Int = 0,
    ) : Block
    /** 正文里的内联超链接（点一下直接调浏览器） */
    data class Link(val text: String, val url: String) : Block
    /** 正文内插入的普通文件附件；渲染时复用文末附件卡片，不再显示重复的附件名/下载次数文本。 */
    data class Attachment(val url: String, val name: String) : Block
    /** [spoiler] 折叠按钮块 */
    data class Spoiler(val title: String, val blocks: List<Block>) : Block
    /** Discuz [quote] / 回复引用 */
    data class Quote(val blocks: List<Block>) : Block
    /** Discuz [code] */
    data class Code(val text: String) : Block
    data class Table(val rows: List<List<TableCell>>) : Block
    data class BulletList(val ordered: Boolean, val items: List<List<Block>>) : Block
    data object Rule : Block
    /** 隐藏帖、无权限附件等提示块 */
    data class Notice(val title: String, val blocks: List<Block>) : Block
    /** 回复里常见的骰子结果等按钮条：图标和文字同一行，带底色和边框。 */
    data class Chip(
        val text: String,
        val marks: List<TextMark> = emptyList(),
        val imageUrl: String = "",
        val imageWidth: Int = 0,
        val imageHeight: Int = 0,
        val background: Int = 0,
        val border: Int = 0,
    ) : Block
    /**
     * Discuz 播放器：`detectPlayer` 音频、`<audio>`/`<video>`，以及脚本注入的 iframe。
     * 宽高来自论坛播放器参数，0 表示未知。
     */
    data class Media(
        val url: String,
        val kind: MediaKind,
        val width: Int = 0,
        val height: Int = 0,
    ) : Block
    data object Break : Block
}

data class PostItem(
    val pid: String,
    val author: String,
    val avatar: String?,
    val time: String,
    val floor: String,
    val blocks: List<Block>,
    val attachments: List<AttachItem>,
    val rating: RatingSummary?,
    val isOp: Boolean,
    val links: List<Pair<String, String>> = emptyList(),
    val authorUid: String = "",
    val authorLevel: String = "",
    val floorThread: FloorThread? = null,
    /** 楼层签名：图片签名或文字/HTML 签名，空列表表示该楼没有签名。 */
    val signature: List<Block> = emptyList(),
)

/** 楼中楼一条评论。message 保留原文，blocks 用来画表情等行内内容。 */
data class FloorComment(
    val id: String,
    val uid: String,
    val author: String,
    val avatar: String,
    val message: String,
    val time: String,
    val blocks: List<Block> = emptyList(),
)

/** 某一楼下面的楼中楼区域。 */
data class FloorThread(
    val pid: String,
    val tid: String,
    val fid: String,
    val formhash: String,
    val comments: List<FloorComment>,
    val count: Int,
)

data class ProfileOverview(
    val uid: String,
    val username: String,
    val avatar: String = "",
    val title: String = "",
    val bio: String = "",
    val level: String = "",
    val visits: String = "",
    val points: String = "",
    val threadsCount: String = "",
    val blogsCount: String = "",
    val albumsCount: String = ""
)

data class ProfileBlog(
    val id: String,
    val title: String,
    val url: String,
    val date: String = "",
    val summary: String = "",
    val thumb: String = "",
    val reads: String = "",
    val comments: String = ""
)

data class ProfileAlbum(
    val id: String,
    val title: String,
    val url: String,
    val cover: String = "",
    val count: String = ""
)

data class ProfileAlbumDetail(
    val photos: List<String> = emptyList(),
    val notice: String = "",
    /** 相册打不开时的原始提示 HTML，用来按页面结构还原链接。 */
    val noticeHtml: String = ""
)

/** 提示文案里的一段：普通文字或可点链接。 */
data class NoticeSpan(
    val text: String,
    val url: String = ""
)

data class PollOption(
    val id: String,
    val text: String,
    val percent: Float? = null,
    val votes: Int? = null,
    val color: String? = null,
    /** 点开看的大图 */
    val image: String? = null,
    /** 列表里用的小图；没有就用 image */
    val thumb: String? = null
)

/**
 * 帖子里的 Discuz 投票。
 * 未投票且「投票后结果可见」时只有选项；结果公开或已经投过时带百分比和票数。
 * canVote 为真时才有可提交的选项 id、action 和 formhash。
 */
data class ThreadPoll(
    val action: String,
    val formhash: String,
    val multiple: Boolean,
    val maxChoices: Int,
    val voters: Int,
    val summary: String,
    val timer: String,
    val note: String,
    val canVote: Boolean,
    val options: List<PollOption>
)

data class ThreadPage(
    val subject: String,
    val typeName: String?,
    val posts: List<PostItem>,
    val pages: List<Pair<Int, String>>,
    val pageNo: Int,
    val pageCount: Int,
    val forumUrl: String?,
    val lastEdit: String = "",
    val poll: ThreadPoll? = null,
    val typeUrl: String = "",
    val forumTitle: String = ""
)

/** Discuz 楼内跳转：`goto=findpost` 带 ptid/pid，点表格目录时应落到对应楼层。 */
data class FindPostTarget(val tid: String, val pid: String)

/**
 * 帖子详情页无法查看时站点返回的提示信息（如阅读权限不足、用户组限制、需要登录等）。
 */
data class ThreadAccessNotice(
    val message: String,
    val requiredPerm: Int? = null,
    val userGroup: String? = null
) {
    val isReadPerm: Boolean
        get() = requiredPerm != null || message.contains("阅读权限")
    val isGroupPerm: Boolean
        get() = message.contains("用户组") || message.contains("没有权限") || message.contains("无权")
}

/**
 * 打开主题时被站点拦到版块页或提示页。
 * 版块级（付费、密码、整版权限）会挡住同一版块后续预取；单帖阅读权限只挡住这一帖。
 */
data class BoardGateNotice(
    val message: String,
    val fid: String? = null,
    val boardName: String? = null,
    val boardLevel: Boolean = true,
)

data class FormDef(var action: String, val fields: MutableList<Pair<String, String>>) {
    fun set(name: String, value: String) {
        val i = fields.indexOfFirst { it.first == name }
        if (i >= 0) fields[i] = name to value else fields.add(name to value)
    }
    fun get(name: String): String? = fields.firstOrNull { it.first == name }?.second
    fun body(): String = fields.joinToString("&") { (k, v) ->
        java.net.URLEncoder.encode(k, "UTF-8") + "=" + java.net.URLEncoder.encode(v, "UTF-8")
    }
}

/** 每月回帖奖励页里「回帖奖励」这一块的进度。left 是站点写的「还需回复 N 个」。 */
data class ReplyRewardProgress(
    val done: Int,
    val left: Int,
    val claimUrl: String,
)

object Site {

    private val ATTACH_URL = Regex("""[^"'\s<>]{0,220}mod=attachment[^"'\s<>]*""")

    /**
     * 回帖奖励页同时有「主题奖励」和「回帖奖励」，两边都会写「尚未完成」。
     * 只读 #huitiebox_7ree，避免把主题奖励的未完成当成回帖进度。
     */
    fun parseReplyReward(html: String): ReplyRewardProgress? {
        val doc = Jsoup.parse(html, SITE)
        val box = doc.selectFirst("#huitiebox_7ree") ?: doc.body()
        val text = box.text().replace('\u00A0', ' ')
        val done = Regex("已经回复了他人本月的\\s*(\\d+)\\s*个主题")
            .find(text)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val left = Regex("还需回复\\s*(\\d+)\\s*个")
            .find(text)?.groupValues?.get(1)?.toIntOrNull()
            ?: (40 - done).coerceAtLeast(0)
        val claimUrl = box.select("a[href*=reply_reward]")
            .firstOrNull { it.text().contains("领取") }
            ?.absUrl("href").orEmpty()
        return ReplyRewardProgress(done, left, claimUrl)
    }

    /** 解析购买附件窗口；页面不是购买窗口时返回 null */
    fun parseAttachPay(html: String, baseUrl: String = SITE): AttachPay? = runCatching {
        val doc = Jsoup.parse(html, baseUrl)
        val form = doc.selectFirst("#attachpayform")
            ?: doc.selectFirst("form[action*=attachpay]")
            ?: return null
        val action = form.absUrl("action").ifBlank { SITE + form.attr("action") }
        val formhash = form.selectFirst("input[name=formhash]")?.attr("value").orEmpty()
        val aid = form.selectFirst("input[name=aid]")?.attr("value").orEmpty()
        val referer = form.selectFirst("input[name=referer]")?.attr("value").orEmpty()
        val tid = Regex("tid=(\\d+)").find(action)?.groupValues?.get(1).orEmpty()
        if (action.isBlank() || aid.isBlank() || formhash.isBlank()) return null
        var fileName = ""
        var price = ""
        var balance = ""
        for (tr in form.select("tr")) {
            val cells = tr.select("td")
            if (cells.size < 2) continue
            val k = cells[0].text().trim()
            val v = cells[1].text().trim()
            when {
                k.contains("附件") -> fileName = v
                k.contains("售价") -> price = v
                k.contains("余额") -> balance = v
            }
        }
        AttachPay(action, aid, tid, formhash, referer, fileName, price, balance)
    }.getOrNull()

    /** 站点在购买页/购买回包里说「已购买过此附件」：这种情况不用再走网页，直接下载 */
    fun alreadyPurchased(html: String): Boolean {
        val plain = runCatching { Jsoup.parse(html).text() }.getOrElse { html }
        return plain.contains("已购买过") || plain.contains("无需重复购买") ||
            plain.contains("已经购买") || plain.contains("已购买此附件")
    }

    /** 从购买页/回包里找出所有附件下载地址（带签名 aid），包括 JS 里拼接的地址 */
    fun attachmentDownloadUrls(html: String, base: String = SITE): List<String> = runCatching {
        val doc = Jsoup.parse(html, base)
        val out = ArrayList<String>()
        doc.select("[href*=mod=attachment]").forEach { el ->
            val href = el.attr("href").replace("&amp;", "&")
            if (href.isNotBlank()) {
                val abs = el.absUrl("href").ifBlank {
                    runCatching { java.net.URL(java.net.URL(base), href).toString() }.getOrDefault(href)
                }
                out.add(abs.replace("&amp;", "&"))
            }
        }
        // 有些提示页只在脚本里写地址，Jsoup 的选择器抓不到，再扫一遍原文
        ATTACH_URL.findAll(html).forEach { m ->
            val raw = m.value.replace("&amp;", "&").trim('"', '\'', ',', ')', ';')
            if (raw.isNotBlank()) {
                val abs = runCatching { java.net.URL(java.net.URL(base), raw).toString() }
                    .getOrDefault(raw)
                out.add(abs.replace("&amp;", "&"))
            }
        }
        out.distinct()
    }.getOrDefault(emptyList())

    /** 从购买页/回包里找出站点直接给的附件下载地址（带签名 aid） */
    fun attachmentDownloadUrl(html: String, base: String = SITE): String? =
        attachmentDownloadUrls(html, base).firstOrNull()

    /**
     * 按数字 aid 找到同一个附件的签名下载链。
     * 站点的签名 aid 形如 base64("698248|signkey|expire|uid|tid")，纯数字的直链会被拒。
     */
    fun attachmentDownloadUrlForAid(html: String, base: String = SITE, aid: String): String? {
        val want = aid.trim()
        if (want.isBlank()) return null
        val signed = findSignedAid(html, want) ?: return null
        val url = runCatching {
            java.net.URL(java.net.URL(base), "forum.php?mod=attachment&aid=" + signed).toString()
        }.getOrNull() ?: return null
        return url.replace("&amp;", "&")
    }

    /**
     * 在帖子页/购买页里找同一个附件的签名 aid（页面里可能出现在附件链接或购买链接上）。
     * 只认 base64 解码后以「数字aid|」开头的签名串，绝不接受纯数字 aid。
     */
    private fun findSignedAid(html: String, want: String): String? {
        val matches = Regex("""(?:aid=|aid%3D)([A-Za-z0-9%_+\-/=]+)""").findAll(html)
        for (m in matches) {
            val raw = m.groupValues.getOrNull(1) ?: continue
            val decoded = runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
            if (!decoded.contains('|')) continue
            val payload = decoded.substringBefore('|')
            val plain = runCatching {
                String(android.util.Base64.decode(payload, android.util.Base64.DEFAULT), Charsets.UTF_8)
            }.getOrNull() ?: continue
            if (plain.startsWith(want + "|")) return raw
        }
        return null
    }

    /** 帖子被删除 / 审核中的站点提示；命中后不应重试，也不该写浏览记录 */
    fun threadMissing(html: String): Boolean {
        val plain = runCatching { Jsoup.parse(html).text() }.getOrElse { html }
        return plain.contains("指定的主题不存在") || plain.contains("主题不存在") ||
            plain.contains("已被删除") || plain.contains("正在被审核") ||
            plain.contains("主题已删除")
    }

    /**
     * 解析帖子详情页的站点提示框（#messagetext / .alert_error / .alert_info）。
     * 典型场景：阅读权限不足（如「抱歉，本帖要求阅读权限高于 15 才能浏览」）、用户组受限、需要密码/购买等。
     * 若页面已包含正常楼层列表（#postlist），返回 null。
     */
    fun parseThreadNotice(html: String): ThreadAccessNotice? = runCatching {
        if (html.contains("id=\"postlist\"") || html.contains("id='postlist'")) return null
        val doc = Jsoup.parse(html)
        if (doc.selectFirst("#postlist") != null) return null
        val userGroup = doc.selectFirst("#g_upmine")?.text()
            ?.replace(Regex("^.*用户组\\s*[:：]\\s*"), "")
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        val boxes = doc.select("#messagetext, .f_c .alert_error, .f_c .alert_info, .alert_error, .alert_info, .boxmessage")
        var msg: String? = null
        for (b in boxes) {
            val copy = b.clone()
            copy.select("script, style, .alert_btnleft, a[href*=history.back]").remove()
            val pText = copy.select("p")
                .map { it.text().trim() }
                .filter { it.isNotBlank() && !it.contains("点击这里返回上一页") && !it.contains("GameMale 首页") }
                .joinToString("\n")
            val candidate = (if (pText.isNotBlank()) pText else copy.text())
                .replace("[ 点击这里返回上一页 ]", "")
                .replace("[ GameMale 首页 ]", "")
                .trim()
            if (candidate.length in 2..200) {
                msg = candidate
                break
            }
        }
        if (msg == null) {
            val plain = doc.text()
            Regex("抱歉[，,]\\s*本帖要求阅读权限高于\\s*\\d+\\s*才能浏览").find(plain)?.let {
                msg = it.value
            }
        }
        val finalMsg = msg ?: return null
        val perm = Regex("阅读权限\\s*(?:高于|达到|为|[:：])?\\s*(\\d+)")
            .find(finalMsg)?.groupValues?.get(1)?.toIntOrNull()
        ThreadAccessNotice(finalMsg, perm, userGroup)
    }.getOrNull()

    /**
     * 预取/打开主题时，站点把请求转到版块页或提示页。
     * 典型文案：「您需要支付 20 枚金币 才能进入此版块」、版块密码、用户组无权。
     * 正常帖子页（有 #postlist）返回 null。
     */
    fun parseBoardGate(html: String, requestedTid: String? = null): BoardGateNotice? = runCatching {
        if (html.contains("id=\"postlist\"") || html.contains("id='postlist'")) return null
        if (isChallengeHtml(html)) return null
        val doc = Jsoup.parse(html)
        if (doc.selectFirst("#postlist") != null) return null
        val fid = Regex("mod=forumdisplay(?:&amp;|&)fid=(\\d+)").find(html)?.groupValues?.get(1)
            ?: Regex("forum-(\\d+)-\\d+").find(html)?.groupValues?.get(1)
        val boardName = doc.title()
            .substringBefore(" - ")
            .substringBefore(" – ")
            .trim()
            .takeIf { it.isNotBlank() && !it.contains("提示") && it.length <= 20 }
        val plain = doc.text()
        val passwordForm = doc.selectFirst(
            "input[name=pw], form[action*=pwverify], input[name=password][type=password]"
        ) != null
        val notice = parseThreadNotice(html)?.message
        val box = doc.select("#messagetext, .alert_error, .alert_info, .boxmessage, .nfl .f_c")
            .map { it.text().replace("[ 点击这里返回上一页 ]", "").trim() }
            .firstOrNull { it.length in 2..200 }
        val pay = Regex("(?:您需要支付|需要支付|支付)\\s*(\\d+)\\s*枚?\\s*(金币|金钱|威望)?[^。\\n]{0,24}")
            .find(plain)?.value?.trim()
        val passwordHint = listOf("请输入密码", "访问密码", "设置了密码", "本版块密码")
            .firstOrNull { plain.contains(it) }
            ?.let { "此版块需要输入密码才能进入" }
        val message = listOf(notice, box, pay, passwordHint)
            .mapNotNull { it?.trim()?.takeIf { text -> text.length in 2..200 } }
            .firstOrNull { text ->
                passwordForm ||
                    text.contains("支付") || text.contains("金币") || text.contains("密码") ||
                    text.contains("权限") || text.contains("用户组") || text.contains("无权") ||
                    text.contains("没有权限") || text.contains("登录") || text.contains("购买")
            }?.let { cleanGateMessage(it) }?.takeIf { it.length in 2..200 } ?: return null
        val redirected = requestedTid != null &&
            !html.contains("thread-$requestedTid") &&
            !html.contains("tid=$requestedTid")
        val boardLevel = passwordForm ||
            message.contains("版块") || message.contains("本版") ||
            message.contains("支付") || message.contains("密码") ||
            (redirected && (html.contains("mod=forumdisplay") || html.contains("id=\"threadlist\"")))
        BoardGateNotice(message, fid, boardName, boardLevel)
    }.getOrNull()

    /** 列表和详情只保留说明文字，确认支付、取消这类按钮留给点进帖子后再给。 */
    fun cleanGateMessage(raw: String): String {
        var text = raw
        for (btn in listOf("确认支付", "立即支付", "取消", "提交", "确定")) {
            text = text.replace(btn, " ")
        }
        return text.replace(Regex("\\s+"), " ").trim()
            .ifBlank { raw.trim() }
    }

    /** 付费版块页上的支付表单。没有 paysubmit 时再按「确认支付」按钮找。 */
    fun parseBoardPay(html: String): FormDef? {
        parseFormByAction(html, "paysubmit")?.let { return it }
        val doc = Jsoup.parse(unwrapCdata(html), SITE)
        for (f in doc.select("form")) {
            val label = f.text()
            val hasPay = f.select("[name=paysubmit]").isNotEmpty() ||
                label.contains("确认支付") || label.contains("支付")
            if (hasPay) return buildForm(f, SITE)
        }
        return null
    }

    fun isChallengeHtml(html: String): Boolean =
        html.contains("challenges.cloudflare.com") ||
            html.contains("challenge-running") ||
            html.contains("cf_chl_opt") ||
            html.contains("cf-browser-verification") ||
            html.contains("验证组件") ||
            html.contains("Just a moment") ||
            html.contains("Verifying you are human") ||
            (html.length < 20_000 && (html.contains("请稍候") || html.contains("turnstile")))

    /**
     * 购买页/购买返回页上站点给的提示语（权限不足、金币不足、不能购买自己附件等）。
     * 取第一个 alert_error / alert_info 或含关键词的短句，给用户看人话，而不是「请求超时」。
     */
    fun attachPayNotice(html: String): String? = runCatching {
        val doc = Jsoup.parse(html)
        val boxes = doc.select(".alert_error, .alert_info, #messagetext, .boxmessage")
        for (b in boxes) {
            val t = b.text().trim()
            if (t.length in 2..80) return@runCatching t
        }
        val plain = doc.text()
        val keys = listOf("权限不足", "没有权限", "金币不足", "余额不足", "积分不足", "不能购买", "无法购买", "已购买")
        for (k in keys) {
            val i = plain.indexOf(k)
            if (i >= 0) {
                val head = plain.substring(maxOf(0, i - 12), minOf(plain.length, i + 28)).trim()
                return@runCatching head
            }
        }
        null
    }.getOrNull()

    /** Discuz 的 ajax 弹窗内容常被包在 <root><![CDATA[...]]></root> 里，先剥出来再当 HTML 解析 */
    fun unwrapCdata(raw: String): String {
        val i = raw.indexOf("<![CDATA[")
        if (i < 0) return raw
        val j = raw.indexOf("]]>", i)
        if (j < 0) return raw
        return raw.substring(i + 9, j)
    }

    /** 依次尝试多个选择器找表单 */
    fun parseFormAny(html: String, selectors: List<String>): FormDef? {
        val unwrapped = unwrapCdata(html)
        for (sel in selectors) {
            parseForm(unwrapped, sel)?.let { return it }
        }
        return null
    }


    /** 首页：版块列表（`.fl_tb` 里每个 `td.fl_g` 是一个版块） */
    fun parseForums(html: String): List<ForumItem> {
        val doc = Jsoup.parse(html, SITE)
        val out = ArrayList<ForumItem>()
        // 登录态/游客态的首页结构略有差异，多套选择器都试一遍
        val cells = doc.select("#ct td.fl_g, #ct td.fl_g_g, #ct .fl_g, dl.fl_g")
        for (td in cells) {
            val a = td.selectFirst("dl dt a") ?: td.selectFirst("dl a") ?: continue
            val name = a.text().trim().replace(Regex("\\s+"), " ")
            if (name.isEmpty()) continue
            val href = a.absUrl("href").ifEmpty { SITE }
            val icon = td.selectFirst("img")?.absUrl("src")?.let(::preferHttps)
            val desc = td.selectFirst("dl dd")?.text()?.trim()?.replace(Regex("\\s+"), " ")
                ?.take(70) ?: ""
            out.add(ForumItem(name, href, icon, desc))
        }
        return out
    }

    /**
     * 电脑版 forum.php：公告、几条帖子流（最新主题/回复/悬赏/热门）和分区版块。
     * 排行、日志、群组、在线会员不进探索首页，避免一屏全是侧栏。
     */
    fun parseExploreHome(html: String): ExploreHome {
        val doc = Jsoup.parse(html, SITE)
        return ExploreHome(
            notices = parseExploreNotices(doc),
            feeds = parseExploreFeeds(doc),
            groups = parseExploreGroups(doc),
            slides = parseExploreSlides(doc),
        )
    }

    /** 论坛首页电视里的滚动图：ul.slideshow li > a > img + span.title。 */
    private fun parseExploreSlides(doc: org.jsoup.nodes.Document): List<ExploreSlide> {
        val out = ArrayList<ExploreSlide>()
        for (li in doc.select("ul.slideshow li")) {
            val a = li.selectFirst("a[href]") ?: continue
            val img = li.selectFirst("img[src], img[data-src]") ?: continue
            val src = listOf("src", "data-src").firstNotNullOfOrNull { key ->
                preferHttps(img.absUrl(key)).takeIf { it.startsWith("http") }
            } ?: continue
            val href = a.absUrl("href").ifBlank { a.attr("href") }
            if (href.isBlank()) continue
            val title = li.selectFirst("span.title")?.text()?.trim()
                ?: img.attr("alt").trim()
            out.add(ExploreSlide(title, href, src))
        }
        return out
    }

    /**
     * 识别楼内跳转链接。`ptid=` 里也含有 `tid=` 字样，必须按参数边界取，
     * 否则目录表里的 findpost 会被当成当前帖本身。
     */
    fun findPostTarget(raw: String?): FindPostTarget? {
        if (raw.isNullOrBlank()) return null
        if (!raw.contains("gamemale.com", ignoreCase = true) && !raw.contains("goto=findpost")) return null
        val pid = Regex("[?&]pid=(\\d+)").find(raw)?.groupValues?.get(1).orEmpty()
        if (pid.isEmpty() && !raw.contains("goto=findpost")) return null
        val tid = Regex("thread-(\\d+)").find(raw)?.groupValues?.get(1)
            ?: Regex("[?&]ptid=(\\d+)").find(raw)?.groupValues?.get(1)
            ?: Regex("[?&]tid=(\\d+)").find(raw)?.groupValues?.get(1)
            ?: return null
        if (pid.isEmpty()) return null
        return FindPostTarget(tid, pid)
    }

    /** 本站帖子 tid：thread-123、tid=123、ptid=123 都认，且不把 ptid 误当成 tid 的子串。 */
    fun threadTidOf(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return Regex("thread-(\\d+)").find(raw)?.groupValues?.get(1)
            ?: Regex("[?&]ptid=(\\d+)").find(raw)?.groupValues?.get(1)
            ?: Regex("[?&]tid=(\\d+)").find(raw)?.groupValues?.get(1)
    }

    /** `forum-150-1.html` 或带 fid 的地址，收成版块列表用的手机模板地址。 */
    fun boardListUrl(raw: String): String {
        groupHomeUrl(raw)?.let { return it }
        val fid = forumFid(raw) ?: return raw
        return SITE + "forum.php?mod=forumdisplay&fid=" + fid + "&filter=dateline&orderby=dateline"
    }

    /** 群组入口统一收到 group-{fid}-1.html，避免被改写成无权访问的 forumdisplay。 */
    fun groupHomeUrl(raw: String): String? {
        val fid = Regex("group-(\\d+)").find(raw)?.groupValues?.get(1)
            ?: Regex("[?&]mod=group(?:&|&amp;)[^#]*fid=(\\d+)").find(raw)?.groupValues?.get(1)
            ?: return null
        return SITE + "group-$fid-1.html"
    }

    /** 无权访问群组的 forumdisplay 提示页会给出 group-{fid}-1.html，应改去群组首页。 */
    fun groupHomeFromDenied(html: String): String? {
        if (!html.contains("没有权限访问该群组") && !html.contains("id=\"messagetext\"")) return null
        val href = Regex("group-(\\d+)-\\d+\\.html").find(html)?.value ?: return null
        return SITE + href.removePrefix("/")
    }

    fun boardFid(raw: String): String? = forumFid(raw)

    fun boardTypeId(raw: String): String? =
        Regex("[?&]typeid=(\\d+)").find(raw)?.groupValues?.get(1)

    /** 版块列表排序：false 按发布时间，true 按回复时间。保留 typeid / mobile 等其它参数。 */
    fun reorderBoardUrl(raw: String, byReply: Boolean): String {
        if (!raw.contains("mod=forumdisplay")) return raw
        // 取自站点真实页面：发布时间 filter=author&orderby=dateline，
        // 回复时间 filter=reply&orderby=replies。之前写成 lastpost 是无效参数，所以切换没反应。
        val filter = if (byReply) "reply" else "author"
        val orderby = if (byReply) "replies" else "dateline"
        var out = raw
        out = if (out.contains("filter=")) {
            out.replace(Regex("filter=[^&]*"), "filter=$filter")
        } else {
            out + "&filter=$filter"
        }
        out = if (out.contains("orderby=")) {
            out.replace(Regex("orderby=[^&]*"), "orderby=$orderby")
        } else {
            out + "&orderby=$orderby"
        }
        return out
    }

    private fun forumFid(url: String): String? =
        Regex("forum-(\\d+)-").find(url)?.groupValues?.get(1)
            ?: Regex("group-(\\d+)-").find(url)?.groupValues?.get(1)
            ?: Regex("[?&]fid=(\\d+)").find(url)?.groupValues?.get(1)

    private fun parseExploreNotices(doc: org.jsoup.nodes.Document): List<ExploreNotice> {
        val out = ArrayList<ExploreNotice>()
        for (li in doc.select("#ancl li")) {
            val a = li.selectFirst("a[href]") ?: continue
            val title = a.text().trim().replace(Regex("\\s+"), " ")
            if (title.isEmpty()) continue
            val date = li.selectFirst("em")?.text()?.trim()?.removeSurrounding("(", ")")?.trim().orEmpty()
            out.add(ExploreNotice(title, a.absUrl("href"), date))
        }
        return out
    }

    private fun parseExploreFeeds(doc: org.jsoup.nodes.Document): List<ExploreFeed> {
        val wanted = listOf("最新主题", "最新回复", "问题悬赏", "本月热门", "本月调查")
        val best = HashMap<String, List<ExploreThread>>()
        fun keep(title: String, threads: List<ExploreThread>) {
            if (title !in wanted || threads.isEmpty()) return
            val prev = best[title]
            if (prev == null || threads.size > prev.size) best[title] = threads
        }
        for (block in doc.select("div.block")) {
            val title = block.selectFirst(".titletext")?.text()?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
            keep(title, parseExploreThreads(block))
        }
        // 页面脚本会把模块标题收成页签，正文留在 portal_block_*_content。WebView 拿到的是收完之后的 DOM。
        for (tab in doc.select("li[id^=portal_block_] > a")) {
            val title = tab.text().trim().replace(Regex("\\s+"), " ")
            val id = tab.parent()?.id().orEmpty()
            if (id.isEmpty()) continue
            val content = doc.getElementById(id + "_content") ?: continue
            keep(title, parseExploreThreads(content))
        }
        return wanted.mapNotNull { name -> best[name]?.let { ExploreFeed(name, it) } }
    }

    private fun parseExploreThreads(block: Element): List<ExploreThread> {
        val out = ArrayList<ExploreThread>()
        val seen = HashSet<String>()
        for (li in block.select("ol > li")) {
            val threadA = li.select("a[href*=thread-]").lastOrNull() ?: continue
            val href = threadA.attr("href")
            val tid = Regex("thread-(\\d+)").find(href)?.groupValues?.get(1) ?: continue
            if (!seen.add(tid)) continue
            val visible = threadA.text().trim().replace(Regex("\\s+"), " ")
            val attr = threadA.attr("title").trim().replace(Regex("\\s+"), " ")
            val title = when {
                attr.length > visible.length -> attr
                visible.isNotEmpty() -> visible
                else -> attr
            }
            if (title.isEmpty()) continue
            val boardA = li.selectFirst("b a[href*=forum-]")
            out.add(
                ExploreThread(
                    tid = tid,
                    title = title,
                    url = SITE + "thread-" + tid + "-1-1.html",
                    author = li.selectFirst("em a")?.text()?.trim().orEmpty(),
                    board = boardA?.text()?.trim().orEmpty(),
                    boardUrl = boardA?.absUrl("href").orEmpty(),
                )
            )
        }
        return out
    }

    private fun parseExploreGroups(doc: org.jsoup.nodes.Document): List<ExploreGroup> {
        val out = ArrayList<ExploreGroup>()
        for (cat in doc.select("div[id^=category_]")) {
            if (!cat.id().startsWith("category_")) continue
            if (!cat.id().removePrefix("category_").all { it.isDigit() }) continue
            val header = cat.previousElementSibling()?.selectFirst("h2 a")
            val name = header?.text()?.trim()?.replace(Regex("\\s+"), " ").orEmpty()
            if (name.isEmpty()) continue
            val boards = ArrayList<ExploreBoard>()
            val seen = HashSet<String>()
            for (tr in cat.select("table.fl_tb > tbody > tr, table.fl_tb > tr")) {
                val iconCell = tr.selectFirst("td.fl_icn")
                if (iconCell != null) {
                    val body = iconCell.nextElementSibling() ?: continue
                    val link = body.selectFirst("h2 a[href*=forum-]") ?: continue
                    val board = exploreBoard(link, iconCell, body) ?: continue
                    if (seen.add(board.url)) boards.add(board)
                    continue
                }
                for (td in tr.select("td.fl_g")) {
                    val link = td.selectFirst("dt a[href*=forum-]") ?: continue
                    val board = exploreBoard(link, td, td) ?: continue
                    if (seen.add(board.url)) boards.add(board)
                }
            }
            if (boards.isNotEmpty()) out.add(ExploreGroup(name, boards))
        }
        return out
    }

    private fun exploreBoard(link: Element, iconHost: Element, detail: Element): ExploreBoard? {
        val name = cleanBoardName(link.text())
        val url = link.absUrl("href")
        if (name.isEmpty() || url.isEmpty()) return null
        val parentFid = forumFid(url)
        var threads = ""
        var posts = ""
        for (em in detail.select("em")) {
            val text = em.text().replace('\u00a0', ' ')
            if (text.contains("主题")) {
                threads = text.substringAfter("主题:").substringAfter("主题：").trim().substringBefore(",").trim()
            }
            if (text.contains("帖数")) {
                posts = em.selectFirst("span[title]")?.attr("title")?.trim().orEmpty()
                if (posts.isEmpty()) {
                    posts = text.substringAfter("帖数:").substringAfter("帖数：").trim()
                }
            }
        }
        val lastA = detail.selectFirst("a.xi2")
        val lastHref = lastA?.absUrl("href").orEmpty()
        val lastTid = Regex("[?&]tid=(\\d+)").find(lastHref)?.groupValues?.get(1)
            ?: Regex("thread-(\\d+)").find(lastHref)?.groupValues?.get(1)
        val lastUrl = if (!lastTid.isNullOrEmpty()) SITE + "thread-" + lastTid + "-1-1.html" else ""
        val cite = detail.selectFirst("cite")
        val timeSpan = cite?.selectFirst("span")
        val lastMeta = shortBoardTime(
            timeSpan?.attr("title").orEmpty(),
            timeSpan?.text().orEmpty().ifBlank { cite?.ownText().orEmpty() }
        )
        val lastAuthor = cite?.selectFirst("a")?.text()?.trim().orEmpty()
        val icon = iconHost.selectFirst(".fl_icn_g img, img")?.absUrl("src")
            ?.let(::preferHttps)?.takeIf { it.startsWith("http") && !it.contains("collapsed_") && !it.contains("none.gif") }
        val children = ArrayList<ExploreLink>()
        val seenChild = HashSet<String>()
        for (a in detail.select("a[href*=forum-]")) {
            val childUrl = a.absUrl("href")
            val fid = forumFid(childUrl) ?: continue
            if (fid == parentFid || !seenChild.add(fid)) continue
            val childName = cleanBoardName(a.text())
            if (childName.isEmpty() || childName == name) continue
            val childIcon = a.selectFirst("img")?.let { img ->
                listOf("src", "data-src").firstNotNullOfOrNull { key ->
                    preferHttps(img.absUrl(key)).takeIf {
                        it.startsWith("http") && !it.contains("none.gif") && !it.contains("collapsed_")
                    }
                }
            }
            children.add(ExploreLink(childName, childUrl, childIcon))
        }
        return ExploreBoard(
            name = name,
            url = url,
            icon = icon,
            threads = threads,
            posts = posts,
            lastTitle = lastA?.text()?.trim()?.replace(Regex("\\s+"), " ").orEmpty(),
            lastUrl = lastUrl,
            lastMeta = lastMeta,
            lastAuthor = lastAuthor,
            children = children,
        )
    }

    /**
     * 版块最后回复时间。有绝对时间就换成短相对时间，已经是相对时间的去掉钟点。
     */
    fun shortBoardTime(title: String, visible: String, now: Long = System.currentTimeMillis()): String {
        val absolute = parseBoardDateTime(title) ?: parseBoardDateTime(visible)
        if (absolute != null) return relativeBoardTime(absolute, now)
        val shortened = visible
            .replace('\u00a0', ' ')
            .replace(Regex("\\d{1,2}:\\d{2}(?::\\d{2})?"), "")
            .replace(Regex("\\s+"), "")
            .trim()
        return shortened.ifEmpty { visible.replace('\u00a0', ' ').trim() }
    }

    private fun parseBoardDateTime(raw: String): Long? {
        val m = Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})(?:\\s+(\\d{1,2}):(\\d{2}))?")
            .find(raw.replace('\u00a0', ' ')) ?: return null
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.YEAR, m.groupValues[1].toInt())
        cal.set(java.util.Calendar.MONTH, m.groupValues[2].toInt() - 1)
        cal.set(java.util.Calendar.DAY_OF_MONTH, m.groupValues[3].toInt())
        cal.set(java.util.Calendar.HOUR_OF_DAY, m.groupValues[4].toIntOrNull() ?: 0)
        cal.set(java.util.Calendar.MINUTE, m.groupValues[5].toIntOrNull() ?: 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun relativeBoardTime(at: Long, now: Long): String {
        val delta = (now - at).coerceAtLeast(0L)
        val minute = 60_000L
        val hour = 60 * minute
        val day = 24 * hour
        return when {
            delta < minute -> "刚刚"
            delta < hour -> (delta / minute).toString() + "分钟前"
            delta < day -> (delta / hour).toString() + "小时前"
            delta < 2 * day -> "昨天"
            delta < 7 * day -> (delta / day).toString() + "天前"
            delta < 30 * day -> (delta / (7 * day)).toString() + "周前"
            delta < 365 * day -> (delta / (30 * day)).toString() + "个月前"
            else -> (delta / (365 * day)).coerceAtLeast(1).toString() + "年前"
        }
    }

    private fun cleanBoardName(raw: String): String {
        var t = raw.replace('\u00a0', ' ').replace(Regex("\\s+"), " ").trim()
        if ((t.startsWith("[") && t.endsWith("]")) || (t.startsWith("［") && t.endsWith("］"))) {
            if (t.length > 2) t = t.substring(1, t.length - 1).trim()
        }
        return t
    }

    /** 主题行里的附图预览（插件用 img.wmsjlazy + data-src，最多取 9 张） */
    private fun collectThumbs(tr: Element): List<String> {
        val out = ArrayList<String>()
        for (img in tr.select("img")) {
            val u = listOf("data-src", "zoomfile", "file", "data-original", "src")
                .map { preferHttps(img.absUrl(it)) }
                .firstOrNull { it.startsWith("http") } ?: continue
            if (u.contains("static/image") || u.contains("none.gif") || u.contains("smiley")) continue
            if (u.contains("source/plugin")) continue
            if (out.add(u) && out.size >= 9) break
        }
        return out
    }

    /** 版块页：标题、主题分类、主题列表、分页 */
    /** 去掉标题里附带的"今日/主题/排名"等站点统计，以及 - 站点名 后缀 */
    private fun cleanForumTitle(raw: String?): String {
        var t = (raw ?: "").trim()
        for (mark in listOf(" 今日:", "今日:", " |主题", "|主题", " 排名", " -  Powered")) {
            val i = t.indexOf(mark)
            if (i > 0) t = t.substring(0, i)
        }
        return t.trim()
    }

    fun parseForumPage(html: String): ForumPage {
        val doc = Jsoup.parse(html, SITE)
        // 版块页标题后面会挂站点统计（"和谐动漫 今日: 556 |主题: 24173|排名: 1"），
        // 翻页后这些数字也会变，这里只取版块名本身
        val title = cleanForumTitle(
            doc.selectFirst("#pt .bm_h h1")?.text()
                ?: doc.selectFirst(".bm_h h1")?.text()
                ?: doc.selectFirst("header h1")?.text()
                ?: doc.title()
        )
        if (doc.selectFirst(".threadListTit") != null) return attachGroupChrome(doc, parseMobileForum(doc, title))

        val cats = parseCats(doc)

        val threads = ArrayList<ThreadItem>()
        // 公告（非 normalthread_ 的 tbody）
        for (tb in doc.select("#threadlist tbody:not([id^=normalthread_])")) {
            val tr = tb.selectFirst("tr") ?: continue
            val a = tr.selectFirst("strong a") ?: continue
            val tid = Regex("thread-(\\d+)").find(a.absUrl("href"))?.groupValues?.get(1) ?: ""
            threads.add(
                ThreadItem(
                    tid = tid,
                    title = "【公告】" + a.text().trim(),
                    url = a.absUrl("href"),
                    typeName = "公告",
                    author = tr.selectFirst("td.by cite a")?.text() ?: "",
                    date = tr.selectFirst("td.by em")?.text() ?: "",
                    replies = "",
                    views = "",
                    sticky = true,
                    authorUid = Regex("space-uid-(\\d+)").find(
                        tr.selectFirst("td.by a[href*=space-uid]")?.absUrl("href").orEmpty()
                    )?.groupValues?.get(1).orEmpty()
                )
            )
        }
        for (tb in doc.select("#threadlist tbody[id^=normalthread_]")) {
            val tr = tb.selectFirst("tr") ?: continue
            val a = tr.selectFirst("a.s.xst") ?: tr.selectFirst("th a[href*=thread-]") ?: continue
            val tid = tb.attr("id").removePrefix("normalthread_")
            val typeAnchor = tr.selectFirst("th em a")
            val typeName = typeAnchor?.text()?.trim()
            val typeUrl = typeAnchor?.absUrl("href").orEmpty()
            val author = tr.selectFirst("td.by cite a")?.text() ?: ""
            val date = tr.selectFirst("td.by em")?.text() ?: ""
            val num = tr.selectFirst("td.num")?.text()?.trim() ?: ""
            val parts = num.split("/")
            threads.add(
                ThreadItem(
                    tid = tid,
                    title = a.text().trim(),
                    url = a.absUrl("href"),
                    typeName = typeName,
                    typeUrl = typeUrl,
                    author = author,
                    date = date,
                    replies = parts.getOrNull(0)?.trim() ?: "",
                    views = parts.getOrNull(1)?.trim() ?: "",
                    sticky = false,
                    thumbs = collectThumbs(tr),
                    authorUid = Regex("space-uid-(\\d+)").find(
                        tr.selectFirst("td.by a[href*=space-uid]")?.absUrl("href").orEmpty()
                    )?.groupValues?.get(1).orEmpty(),
                    avatar = Regex("space-uid-(\\d+)").find(
                        tr.selectFirst("td.by a[href*=space-uid]")?.absUrl("href").orEmpty()
                    )?.groupValues?.get(1)?.let { avatarUrl(it) }.orEmpty()
                )
            )
        }

        val (pages, pageNo, pageCount) = pagination(doc)
        return attachGroupChrome(doc, ForumPage(title, cats, threads, pages, pageNo, pageCount))
    }

    /** 群组首页没有普通版块的 #threadlist，主题在 .tl 表格里，顶部还有通栏横幅。 */
    private fun attachGroupChrome(doc: org.jsoup.nodes.Document, page: ForumPage): ForumPage {
        val alert = groupAlertText(doc)
        val gh = doc.selectFirst("#gh")
        val card = doc.selectFirst(".bm_c.xld, .bm_c.xlda")
        if (gh == null && card == null) {
            return if (alert.isNotBlank()) page.copy(notice = alert) else page
        }
        val threads = if (page.threads.isNotEmpty()) page.threads else parseGroupHomeThreads(doc)
        if (gh != null) {
            val banner = groupBanner(gh)
            val title = gh.selectFirst("h1")?.text()?.trim()?.takeIf { it.isNotEmpty() } ?: page.title
            val join = groupJoin(gh)
            return page.copy(
                title = title,
                threads = threads,
                banner = banner,
                icon = groupIconOf(banner).ifBlank { groupIcon(gh) },
                notice = groupNotice(gh).ifBlank { alert },
                images = groupImages(gh, banner),
                joinUrl = join.first,
                joinLabel = join.second
            )
        }
        val title = card!!.selectFirst("dt")?.text()?.trim()?.takeIf { it.isNotEmpty() } ?: page.title
        val images = groupImages(card, "")
        val join = groupJoin(card)
        return page.copy(
            title = title,
            threads = threads,
            banner = images.firstOrNull().orEmpty(),
            icon = groupIcon(card),
            notice = groupCardNotice(card).ifBlank { alert },
            images = images,
            joinUrl = join.first,
            joinLabel = join.second
        )
    }

    fun isGroupJoinUrl(url: String): Boolean =
        url.contains("mod=group") && url.contains("action=join")

    /** 加入群组结果页上的站点提示，例如成功加入或需要邀请。 */
    fun groupJoinMessage(html: String): String =
        groupAlertText(Jsoup.parse(html, SITE))

    /** 审核群组提交申请后，首页会改成等待群主审核，而不是立刻成为成员。 */
    fun groupPendingJoinText(html: String): String {
        val doc = Jsoup.parse(html, SITE)
        val text = doc.select(".bm_c.xld dd, .bm_c.xlda dd, #gh .bm_c")
            .joinToString(" ") { it.text() }
            .replace('\u00A0', ' ')
            .replace(Regex("\\s+"), " ")
        return Regex("已加入该群组，等待群主审核中\\.\\.\\.|等待群主审核中\\.\\.\\.|等待审核")
            .find(text)?.value.orEmpty()
            .let { if (it == "等待审核") "已加入该群组，等待群主审核中..." else it }
    }

    /** 审核加入若给出申请表，就按原表提交；没有表则表示这次 GET 已经完成加入动作。 */
    fun parseGroupJoinForm(html: String): FormDef? {
        val doc = Jsoup.parse(html, SITE)
        for (form in doc.select("form")) {
            val action = form.absUrl("action")
            if (form.id() == "scbar_form") continue
            if (!action.contains("action=join") && form.selectFirst("[name=joinsubmit]") == null) continue
            return buildForm(form, SITE)
        }
        return null
    }

    private fun groupAlertText(doc: org.jsoup.nodes.Document): String {
        val box = doc.selectFirst("#messagetext, .alert_info, .alert_error") ?: return ""
        val copy = box.clone()
        copy.select("script, style, .alert_btnleft").remove()
        return copy.select("p").map { it.text().trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf(copy.text().trim()) }
            .filter { it.isNotEmpty() && !it.contains("返回上一页") && !it.contains("首页") }
            .joinToString("\n")
    }

    private fun groupIcon(root: Element): String {
        val img = root.selectFirst("dd.m img, img") ?: return ""
        return preferHttps(img.absUrl("src")).takeIf { it.startsWith("http") }.orEmpty()
    }

    private fun groupImages(root: Element, banner: String): List<String> {
        val out = ArrayList<String>()
        for (img in root.select("img")) {
            val url = preferHttps(img.absUrl("src"))
            if (!url.startsWith("http")) continue
            if (url.contains("grouplevel") || url.contains("groupicon") || url.contains("static/image")) continue
            if (url == banner || url in out) continue
            out.add(url)
        }
        return out
    }

    private fun groupJoin(root: Element): Pair<String, String> {
        val button = root.selectFirst("button[onclick*=action=join], a[href*=action=join]") ?: return "" to ""
        val raw = button.attr("onclick").ifBlank { button.attr("href") }
        val path = Regex("forum\\.php\\?mod=group&action=join&fid=\\d+").find(raw)?.value
            ?: button.absUrl("href").takeIf { it.contains("action=join") }
            ?: return "" to ""
        val url = if (path.startsWith("http")) path else SITE + path.removePrefix("/")
        val label = button.text().trim().ifBlank { "加入群组" }
        return url to label
    }

    private fun groupCardNotice(card: Element): String {
        val parts = ArrayList<String>()
        for (dd in card.select("dl > dd")) {
            if (dd.hasClass("m") || dd.selectFirst("button") != null) continue
            val copy = dd.clone()
            val titles = copy.select("img[title]").map { it.attr("title").trim() }.filter { it.isNotEmpty() }
            copy.select("img, script, style, .fa_fav, .icon-upbg").remove()
            val text = (titles + copy.text()).joinToString(" ")
                .replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
            if (text.isNotEmpty() && text != "收藏") parts.add(text)
        }
        return parts.joinToString("\n")
    }

    private fun groupBanner(gh: Element): String {
        val imgs = gh.select("img").mapNotNull { img ->
            preferHttps(img.absUrl("src")).takeIf { it.startsWith("http") }
        }
        return imgs.firstOrNull { it.contains("banner") && !it.contains("grouplevel") }
            ?: imgs.firstOrNull { it.contains("/group/") && !it.contains("grouplevel") }
            ?: ""
    }

    private fun groupIconOf(banner: String): String {
        if (banner.isBlank()) return ""
        return banner.replace("_banner.", "_icon.")
    }

    private fun groupNotice(gh: Element): String {
        val parts = ArrayList<String>()
        gh.selectFirst(".bm_c .pbn")?.let { htmlBlockText(it) }?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        val level = gh.selectFirst("img[title*=群组等级]")?.attr("title")?.trim().orEmpty()
        val meta = gh.selectFirst(".bm_c")?.clone()?.also {
            it.select("script, style, button, .pbn, p, img, .fa_fav").remove()
        }?.text()?.replace('\u00A0', ' ')?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            .replace("收藏", "").replace(Regex("\\|\\s*\\|"), "|").trim(' ', '|')
        val levelLine = listOf(level, meta).filter { it.isNotBlank() }.joinToString(" ")
            .replace(Regex("\\s+"), " ").trim()
        if (levelLine.isNotBlank()) parts.add(levelLine)
        for (p in gh.select(".bm_c > p")) {
            if (p.selectFirst("button") != null) continue
            val text = p.text().replace(Regex("\\s+"), " ").trim()
            if (text.isNotEmpty()) parts.add(text)
        }
        return parts.joinToString("\n")
    }

    private fun parseGroupHomeThreads(doc: org.jsoup.nodes.Document): List<ThreadItem> {
        val out = ArrayList<ThreadItem>()
        val seen = HashSet<String>()
        for (tr in doc.select(".tl .bm_c tr, .tl tr")) {
            val a = tr.selectFirst("a.xst") ?: tr.selectFirst("span[id^=thread_] a") ?: continue
            val href = a.absUrl("href")
            val tid = Regex("thread-(\\d+)").find(href)?.groupValues?.get(1)
                ?: Regex("tid=(\\d+)").find(href)?.groupValues?.get(1)
                ?: continue
            if (!seen.add(tid)) continue
            val title = a.text().trim()
            if (title.isEmpty()) continue
            val authorA = tr.selectFirst("td.by cite a")
            val authorUid = Regex("space-uid-(\\d+)").find(authorA?.absUrl("href").orEmpty())
                ?.groupValues?.get(1).orEmpty()
            val num = tr.selectFirst("td.num")
            out.add(
                ThreadItem(
                    tid = tid,
                    title = title,
                    url = href,
                    typeName = null,
                    author = authorA?.text().orEmpty(),
                    date = tr.selectFirst("td.by em")?.text().orEmpty(),
                    replies = num?.selectFirst("a")?.text()?.trim().orEmpty(),
                    views = num?.selectFirst("em")?.text()?.trim().orEmpty(),
                    sticky = false,
                    thumbs = collectThumbs(tr),
                    authorUid = authorUid,
                    avatar = authorUid.takeIf { it.isNotBlank() }?.let { avatarUrl(it) }.orEmpty()
                )
            )
        }
        return out
    }

    /**
     * 手机版块列表。头像在 .h_avatar，回复/查看在 .replies / .views。
     * 帖子链接改写成 thread-{tid}-1-1.html，详情和预览图仍走电脑模板。
     * 分类标签这套模板里没有，留空，卡片上就不显示。
     */
    /**
     * 板块细分标签。移动版模板没有 #thread_types，所以两种模板都试一遍，
     * 并在最后按 typeid 兜底，避免首次进入（mobile=yes）拿不到标签栏。
     */
    /** 单独解析标签，供移动版页面缺标签时用桌面版补一次。 */
    fun parseCatsFromHtml(html: String): List<CatTab> =
        runCatching { parseCats(Jsoup.parse(html, SITE)) }.getOrDefault(emptyList())

    /**
     * 标签名去掉站点附带的帖子数：「问题 (26)」「问题[26]」以及手机模板里
     * 空格分隔的「兽人向 8691」都收成纯标签名；标签名内部的空格（如
     * 「和谐动漫 - 兽人向」）保留不动。
     */
    fun cleanCatName(label: String): String = label
        .replace(Regex("\\s*[(（\\[【]\\s*\\d+\\s*[)）\\]】]\\s*$"), "")
        .replace(Regex("\\s+\\d+\\s*$"), "")
        .trim()

    private fun parseCats(doc: org.jsoup.nodes.Document): List<CatTab> {
        val out = ArrayList<CatTab>()
        val seen = HashSet<String>()
        // 帖子数在源码里是标签名后面的 <span class="xg1 num">8691</span>，
        // a.text() 会把它拼成「兽人向8691」。这里按源码结构先摘掉 num 节点再取文本。
        fun catLabel(a: Element): String {
            val c = a.clone()
            c.select("span.num, em.num").remove()
            return cleanCatName(c.text())
        }
        fun push(label: String, href: String) {
            val clean = cleanCatName(label)
            if (clean.isEmpty()) return
            if (href.isBlank() || !href.startsWith("http")) return
            // 分类页上，当前标签常被站点改成和「全部」一样的 forum-{fid}-1.html。
            // 不能只按地址去重，否则当前标签会被吃掉。
            val typeId = Regex("[?&]typeid=(\\d+)").find(href)?.groupValues?.get(1)
            val key = typeId ?: (clean + "|" + href)
            if (!seen.add(key)) return
            out.add(CatTab(clean, href))
        }
        for (a in doc.select("#thread_types li a")) push(catLabel(a), a.absUrl("href"))
        if (out.isEmpty()) {
            for (a in doc.select("a[href*=typeid=]")) {
                if (!a.absUrl("href").contains("mod=forumdisplay")) continue
                push(catLabel(a), a.absUrl("href"))
            }
        }
        return out
    }

    private fun parseMobileForum(doc: org.jsoup.nodes.Document, title: String): ForumPage {
        val threads = ArrayList<ThreadItem>()
        for (li in doc.select("div.threadlist li")) {
            val a = li.selectFirst("a[href*=viewthread], a[href*=thread-]") ?: continue
            val href = a.absUrl("href")
            val tid = Regex("[?&]tid=(\\d+)").find(href)?.groupValues?.get(1)
                ?: Regex("thread-(\\d+)").find(href)?.groupValues?.get(1)
                ?: continue
            val subject = li.selectFirst("h3.threadSubject")?.text()?.trim().orEmpty()
            if (subject.isEmpty()) continue
            // 移动版部分模板会在标题附近保留 typeid 分类链接，能取到就补上原标签
            val typeAnchor = li.selectFirst("a[href*=typeid=]")
            val typeName = typeAnchor?.text()?.trim()
                ?.removeSurrounding("[", "]")
                ?.removeSurrounding("【", "】")
                ?.takeIf { it.isNotEmpty() }
            val typeUrl = typeAnchor?.absUrl("href").orEmpty()
            val avatar = li.selectFirst(".h_avatar img")?.let { img ->
                listOf("src", "data-src").firstNotNullOfOrNull { key ->
                    preferHttps(img.absUrl(key)).takeIf { it.startsWith("http") }
                }
            }.orEmpty()
            val date = li.selectFirst(".threadListTit > p")?.text()
                ?.replace('\u00a0', ' ')
                ?.removePrefix("发布于")
                ?.trim()
                .orEmpty()
            threads.add(
                ThreadItem(
                    tid = tid,
                    title = subject,
                    url = SITE + "thread-$tid-1-1.html",
                    typeName = typeName,
                    typeUrl = typeUrl,
                    author = li.selectFirst(".threadListTit h4")?.ownText()?.trim().orEmpty(),
                    date = date,
                    replies = li.selectFirst(".replies")?.text()?.trim().orEmpty(),
                    views = li.selectFirst(".views")?.text()?.trim().orEmpty(),
                    sticky = false,
                    avatar = avatar,
                    authorUid = Regex("space-uid-(\\d+)").find(
                        li.selectFirst("a[href*=space-uid]")?.absUrl("href").orEmpty()
                    )?.groupValues?.get(1).orEmpty()
                )
            )
        }
        val (pages, pageNo, pageCount) = pagination(doc)
        // 手机版模板没有标签栏，兜底选择器会把分页链接里的 typeid 误当成标签；留空后由桌面版补标签。
        return attachGroupChrome(doc, ForumPage(title, emptyList(), threads, pages, pageNo, pageCount))
    }

    private val THREAD_TYPE_TAG_RE = Regex(
        """<h1[^>]*class\s*=\s*["'][^"']*\bts\b[^"']*["'][^>]*>[\s\S]{0,600}?<a[^>]*href\s*=\s*["'][^"']*typeid=[^"']*["'][^>]*>\s*[\[【]([^\]】]+)[\]】]""",
        RegexOption.IGNORE_CASE
    )

    /** 从帖子页 HTML 开头提取原有分类标签（轻量正则，不解析整页；供旧收藏/浏览记录回填） */
    fun tagFromThreadHtml(html: String): String? =
        THREAD_TYPE_TAG_RE.find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }

    /** 帖子页：标题、楼层、附件、评分、分页 */
    fun parseThread(html: String): ThreadPage {
        val doc = Jsoup.parse(html, SITE)
        val rawTitle = doc.title().trim()
        val fallbackTitle = rawTitle.takeUnless {
            it.startsWith("提示信息") || it.equals("GameMale", ignoreCase = true)
        }.orEmpty()
        val subject = doc.selectFirst("#thread_subject")?.text()?.trim()
            ?.takeIf { it.isNotEmpty() } ?: fallbackTitle
        val typeAnchor = doc.selectFirst("h1.ts a")
        val typeName = typeAnchor?.text()?.trim()?.removeSurrounding("[", "]")
        val typeUrl = typeAnchor?.absUrl("href").orEmpty()
        val forumUrl = doc.selectFirst("#pt a[href*=forumdisplay], #pt a[href*=forum-]")?.absUrl("href")
        val forumTitle = doc.select("#pt .z a[href*=forum-]").lastOrNull()?.text()?.trim().orEmpty()

        val posts = ArrayList<PostItem>()
        // 正常帖子是 table.plhin；个别页面（比如带 highlight 参数、或某些模板）会退化成别的 table/div
        var postTables = doc.select("#postlist table.plhin")
        if (postTables.isEmpty()) postTables = doc.select("#postlist table:has(td.plc)")
        if (postTables.isEmpty()) postTables = doc.select("table.plhin")
        for (table in postTables) {
            val plc = table.selectFirst("td.plc") ?: continue
            val pi = plc.selectFirst(".pi")
            val authi = pi?.selectFirst(".authi")
            val authorEl = authi?.selectFirst("a.xi2")
                ?: table.selectFirst("td.pls a.xi2")
            val author = authorEl?.text()?.trim() ?: "未知"
            val authorUid = Regex("space-uid-(\\d+)").find(
                authorEl?.absUrl("href").orEmpty().ifBlank {
                    table.selectFirst("a[href*=space-uid]")?.absUrl("href").orEmpty()
                }
            )?.groupValues?.get(1).orEmpty()
            // 帖子左侧资料区可能混有用户自定义的装饰文本（例如白色字体的「Lvl. 0」），
            // 真正身份在用户组链接里：dl.pil 下指向 spacecp&ac=usergroup 的 <a>。
            // 普通用户的用户组文本是等级（如 Lvl. 10 · I），版主/站员等特殊用户组则是「版主」「站员」。
            // 先按语义节点取用户组文本，找不到再退回旧的 em 扫描，避免取到装饰等级。
            fun levelOf(el: org.jsoup.nodes.Element?): String =
                el?.text()?.trim()?.takeIf { it.startsWith("Lvl.", ignoreCase = true) }.orEmpty()
            val groupAnchor = table.selectFirst("td.pls dl.pil a[href*=usergroup]")
                ?: table.selectFirst("td.pls a[href*=usergroup]")
            val authorLevel = if (groupAnchor != null) {
                // 用户组链接就是权威来源，等级与特殊用户组名称统一展示，不再退回装饰文本。
                groupAnchor.text().trim()
            } else {
                // 没有用户组链接时，dl.pil/dt 里的 em 仍是用户组文本（可能是「站员」等特殊组）；
                // 只有最后扫全部 em 时才限制 Lvl. 前缀，防止误取 <p><em> 里的装饰等级。
                table.select("td.pls dl.pil em").map { it.text().trim() }.firstOrNull { it.isNotEmpty() }
                    ?: table.select("td.pls dt em").map { it.text().trim() }.firstOrNull { it.isNotEmpty() }
                    ?: table.select("td.pls em").mapNotNull { levelOf(it).takeIf(String::isNotEmpty) }.firstOrNull()
                    ?: ""
            }
            // Discuz 近三天显示「昨天 03:08」，绝对时间在 span title 上。
            // 只取可见文字会让本月主题被当成「没有日期」而漏计。
            val timeEm = authi?.selectFirst("em")
            val time = timeEm?.selectFirst("span[title]")?.attr("title")?.trim()?.takeIf { it.isNotEmpty() }
                ?: timeEm?.text()?.replace("发表于", "")?.replace('\u00A0', ' ')?.trim()
                ?: ""
            val floor = pi?.selectFirst("strong")?.text()?.trim() ?: ""
            val avatarEl = table.selectFirst("td.pls img[src*=avatar]") ?: authi?.selectFirst("img[src*=avatar]")
            val avatar = avatarEl?.absUrl("src")?.let(::preferHttps)?.takeIf { it.startsWith("http") }
            val content = plc.selectFirst("td.t_f") ?: plc.nextElementSibling()?.selectFirst("td.t_f")
            val blocks = ArrayList(if (content != null) PostHtml.collect(content) else emptyList())

            val attachments = ArrayList<AttachItem>()
            // 图片附件块：正文会把 .mbn.savephotop 里的 zoomfile 图片补成大图，
            // 这类附件块不再重复列进附件区，只保留非图片文件。
            fun hasDisplayImage(dl: Element?): Boolean =
                dl?.selectFirst("img[zoomfile], img[file]") != null
            // 正文内插入的附件（[attach] 标签）：普通文件 + 付费附件（action=attachpay）
            for (a in plc.select("a[href*=mod=attachment], a[href*=action=attachpay]")) {
                // 图片附件（[attach]img[/attach]）不当作可下载文件，也不显示附件说明
                if (a.selectFirst("img") != null) continue
                if (hasDisplayImage(a.closest("dl.tattl"))) continue
                // 悬浮提示里的“下载附件/保存到相册”不是附件本体
                if (a.closest(".tip") != null) continue
                val name = a.text().trim()
                if (name.isEmpty() || name.length < 2) continue
                if (name in listOf("下载附件", "保存到相册", "购买", "记录")) continue
                val url = a.absUrl("href")
                if (url.isBlank() || attachments.any { it.url == url }) continue
                // 大小 / 下载次数 / 售价
                val em = a.parent()?.selectFirst("em.xg1") ?: a.nextElementSibling()
                val raw = em?.text()?.trim()?.removeSurrounding("(", ")")?.replace(", ", " · ").orEmpty()
                val price = Regex("售价[:：]\\s*(\\d+)\\s*枚").find(raw)?.let { it.groupValues[1] + " 枚金币" }
                var meta = raw.replace(Regex(" · *售价[:：]\\s*\\d+\\s*枚金币"), "").trim()
                if (meta.startsWith("售价")) meta = ""
                val aid = Regex("aid=([A-Za-z0-9%]+)").find(url)?.groupValues?.get(1).orEmpty()
                val tipText = Regex("aid=(\\d+)").find(url)?.groupValues?.get(1)
                    ?.let { n -> plc.selectFirst("#attach_" + n + "_menu .tip_c")?.text() }
                    ?: plc.selectFirst(".tip_c")?.text()
                val perm = tipText?.let {
                    Regex("阅读权限[:：]\\s*(\\d+)").find(it)?.let { m -> "阅读权限 " + m.groupValues[1] }
                }
                val note = listOfNotNull(perm).joinToString(" · ")
                val metaFinal = listOfNotNull(meta.ifEmpty { null }, note.ifEmpty { null }).joinToString(" · ")
                attachments.add(AttachItem(name, url, metaFinal, price))
            }
            for (dl in plc.select(".pattl dl.tattl")) {
                // 同一块已经作为正文大图展示，附件区不再重复列出
                if (hasDisplayImage(dl)) continue
                for (a in dl.select("dd a[href*=mod=attachment], dd a[href*=action=attachpay]")) {
                    if (a.closest(".tip") != null) continue
                    if (a.selectFirst("img") != null) continue
                    val name = a.text().trim()
                    if (name.length < 2 || name in listOf("下载附件", "保存到相册", "购买", "记录")) continue
                    val url = a.absUrl("href")
                    if (url.isBlank()) continue
                    val lines = dl.select("dd > p").map { it.text().trim() } +
                        listOfNotNull((a.parent()?.selectFirst("em.xg1") ?: dl.selectFirst("em.xg1"))?.text()?.trim())
                    val raw = lines.firstOrNull { it.contains("下载次数") || it.contains("Bytes") || it.contains("KB") }
                        .orEmpty().removeSurrounding("(", ")").replace(", ", " · ")
                    val priceLine = lines.firstOrNull { it.contains("售价") }.orEmpty()
                    val price = Regex("售价[:：]\\s*(\\d+)\\s*枚").find(priceLine)?.let { it.groupValues[1] + " 枚金币" }
                    val perm = dl.selectFirst(".tip_c")?.text()?.let {
                        Regex("阅读权限[:：]\\s*(\\d+)").find(it)?.let { m -> "阅读权限 " + m.groupValues[1] }
                    }
                    val meta = listOfNotNull(raw.ifEmpty { null }, perm).joinToString(" · ")
                    attachments.add(AttachItem(name, url, meta, price))
                    break
                }
            }
            // 同一附件可能在正文与末尾各出现一次：按 URL 去重，保留信息更全的那条
            if (attachments.size > 1) {
                val merged = LinkedHashMap<String, AttachItem>()
                for (at in attachments) {
                    val old = merged[at.url]
                    merged[at.url] = if (old == null) at
                    else if ((old.meta.length + (old.price?.length ?: 0)) >= (at.meta.length + (at.price?.length ?: 0))) old else at
                }
                attachments.clear()
                attachments.addAll(merged.values)
            }

            val rating = parseRating(plc.selectFirst(".rate .ratl, dl.rate .ratl"))
            val pid = table.attr("id").removePrefix("pid")

            val links = ArrayList<Pair<String, String>>()
            if (content != null) {
                for (a in content.select("a[href]")) {
                    val href = a.absUrl("href")
                    val text = a.text().trim()
                    if (!href.startsWith("http")) continue
                    if (href.contains("mod=attachment") || href.contains("forum.php?mod=viewthread")) continue
                    if (text.length < 4) continue
                    if (links.any { it.first == href }) continue
                    links.add(text to href)
                    if (links.size >= 12) break
                }
            }
            // 帖子末尾的“更多图片”在网页里是 display:none，靠 JS 展开，这里直接补进正文
            for (img in plc.select(".pattl img, .mbn.savephotop img")) {
                val u = listOf("zoomfile", "file", "data-src", "src").map { preferHttps(img.absUrl(it)) }
                    .firstOrNull { it.startsWith("http") && it.contains("img.gamemale.com") }
                    .orEmpty()
                if (u.isEmpty()) continue
                if (u in PostHtml.imageUrls(blocks)) continue
                blocks.add(Block.Image(u))
            }
            posts.add(
                PostItem(
                    pid, author, avatar, time, floor, PostHtml.linkify(blocks), attachments, rating,
                    posts.isEmpty(), links, authorUid, authorLevel, parseFloorThread(table, pid),
                    parsePostSignature(table)
                )
            )
        }

        val lastEdit = doc.select("em").map { it.text() }.firstOrNull { it.contains("编辑") }
            ?.let { t -> Regex("于\\s*(.+?)\\s*编辑").find(t)?.groupValues?.get(1) ?: t }
            .orEmpty().trim()
        val (pages, pageNo, pageCount) = pagination(doc)
        return ThreadPage(
            subject, typeName, posts, pages, pageNo, pageCount, forumUrl, lastEdit,
            parsePoll(doc), typeUrl, forumTitle
        )
    }

    /**
     * 投票表单。电脑版模板把 #poll 放在楼主正文后面：
     * 能投时是 radio/checkbox（name=pollanswers[]），结果可见时在下一行用 .pbr 画得票条。
     * 图片投票走 div.polltd。页头「发起投票」链接不在这个表单里，不会被当成投票。
     */
    fun parsePoll(html: String): ThreadPoll? = parsePoll(Jsoup.parse(html, SITE))

    private fun parsePoll(doc: org.jsoup.nodes.Document): ThreadPoll? {
        val form = doc.selectFirst("form#poll")
            ?: doc.select("form").firstOrNull { it.attr("action").contains("votepoll") }
            ?: return null
        val summary = tidy(form.selectFirst(".pinf")?.text().orEmpty())
            .replace("查看投票参与人", "")
            .replace(Regex("^[\\s,，]+|[\\s,，]+$"), "")
            .trim()
        val timer = tidy(form.selectFirst("p.ptmr")?.text().orEmpty())
        val inputs = form.select("input[name^=pollanswers]")
        val multiple = inputs.any { it.attr("type").equals("checkbox", ignoreCase = true) } ||
            (inputs.isEmpty() && summary.contains("多选"))
        val maxChoices = Regex("最多可选\\s*(\\d+)").find(summary)?.groupValues?.get(1)?.toIntOrNull()
            ?: if (multiple) 0 else 1
        val voters = Regex("(\\d+)\\s*人参与").find(summary)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val canVote = inputs.any { !it.hasAttr("disabled") } &&
            form.selectFirst("#pollsubmit, button[name=pollsubmit]") != null
        val note = pollNote(form)
        val options = if (form.selectFirst("div.polltd") != null) parseImagePoll(form) else parseTextPoll(form)
        if (options.isEmpty()) return null
        val action = form.absUrl("action").ifBlank { form.attr("action") }
        val formhash = form.selectFirst("input[name=formhash]")?.attr("value").orEmpty()
        return ThreadPoll(
            action = action,
            formhash = formhash,
            multiple = multiple,
            maxChoices = maxChoices,
            voters = voters,
            summary = summary,
            timer = timer,
            note = note,
            canVote = canVote && formhash.isNotBlank() && action.isNotBlank(),
            options = options
        )
    }

    private fun parseTextPoll(form: Element): List<PollOption> {
        val options = ArrayList<PollOption>()
        var current: PollOption? = null
        fun flush() {
            current?.takeIf { it.text.isNotEmpty() || it.id.isNotEmpty() }?.let { options.add(it) }
            current = null
        }
        for (tr in form.select("div.pcht tr")) {
            val input = tr.selectFirst("input[name^=pollanswers]")
            if (input == null && tr.selectFirst("button, #pollsubmit") != null) {
                flush()
                continue
            }
            val label = tidy(tr.selectFirst("label")?.text().orEmpty())
                .ifEmpty { tidy(tr.selectFirst("td.pvt")?.text().orEmpty()) }
            val bar = tr.selectFirst(".pbr")
            if (input != null || label.isNotEmpty()) {
                flush()
                current = PollOption(id = input?.attr("value").orEmpty(), text = label)
            }
            val pending = current
            if (bar != null && pending != null) {
                val stat = barStat(bar, tr.text())
                current = pending.copy(percent = stat.first, votes = stat.second, color = stat.third)
                flush()
            }
        }
        flush()
        return options
    }

    private fun parseImagePoll(form: Element): List<PollOption> {
        val options = ArrayList<PollOption>()
        for (cell in form.select("div.polltd")) {
            val input = cell.selectFirst("input[name^=pollanswers]")
            val text = tidy(cell.selectFirst("p")?.text().orEmpty())
            if (text.isEmpty() && input == null) continue
            val img = cell.selectFirst("img")
            fun imageUrl(attr: String): String? {
                val u = preferHttps(img?.absUrl(attr).orEmpty())
                if (!u.startsWith("http") || u.contains("nophoto") || u.contains("/static/image/")) return null
                return u
            }
            val thumb = imageUrl("src")
            val image = imageUrl("zoomfile") ?: imageUrl("file") ?: thumb
            val jdt = cell.selectFirst(".jdt")
            val stat = if (jdt != null) barStat(jdt, cell.text()) else Triple(null, null, null)
            options.add(
                PollOption(
                    id = input?.attr("value").orEmpty(),
                    text = text,
                    percent = stat.first,
                    votes = stat.second,
                    color = stat.third,
                    image = image,
                    thumb = thumb?.takeIf { it != image }
                )
            )
        }
        return options
    }

    /** .pbr / .jdt 的宽度、颜色，以及旁边的「70% (7)」或「7票」 */
    private fun barStat(bar: Element, around: String): Triple<Float?, Int?, String?> {
        val style = bar.attr("style")
        val width = Regex("width:\\s*([0-9.]+)\\s*%?").find(style)?.groupValues?.get(1)?.toFloatOrNull()
        val color = Regex("background-color:\\s*#?([0-9A-Fa-f]{6})").find(style)?.groupValues?.get(1)
            ?.let { "#" + it.uppercase() }
        val percent = Regex("([0-9.]+)\\s*%").find(around)?.groupValues?.get(1)?.toFloatOrNull() ?: width
        val votes = Regex("\\((\\d+)\\)").find(around)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("(\\d+)\\s*票").find(around)?.groupValues?.get(1)?.toIntOrNull()
        return Triple(percent, votes, color)
    }

    private fun pollNote(form: Element): String {
        val cell = form.select("div.pcht tr").lastOrNull() ?: return ""
        val text = tidy(cell.text())
        if (cell.selectFirst("#pollsubmit, button[name=pollsubmit]") != null) {
            return if (text.contains("公开投票")) "公开投票，其他人可以看到你的选择" else ""
        }
        return text
    }

    private fun tidy(s: String): String = s.replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()

    /**
     * 搜索结果兜底解析：搜索页模板和版块页不一样，直接抓所有 thread-<tid> 链接，
     * 用链接文字当标题，去重后按出现顺序返回。
     */
    fun parseSearchResults(html: String): List<ThreadItem> {
        val doc = Jsoup.parse(html, SITE)
        val out = ArrayList<ThreadItem>()
        val items = doc.select("#threadlist li.pbw, .slst li.pbw").ifEmpty { doc.select("li.pbw") }
        for (li in items) {
            val a = li.selectFirst("h3 a[href], a[href*=mod=viewthread], a[href*=thread-]") ?: continue
            val href = a.absUrl("href")
            val tid = Regex("tid=(\\d+)").find(href)?.groupValues?.get(1)
                ?: Regex("thread-(\\d+)").find(href)?.groupValues?.get(1)
                ?: continue
            val title = a.text().trim()
            if (title.length < 4) continue
            val nums = li.selectFirst("p.xg1")?.text().orEmpty()
            val replies = Regex("(\\d+)\\s*个回复").find(nums)?.groupValues?.get(1)
                ?: Regex("回复\\s*(\\d+)").find(nums)?.groupValues?.get(1).orEmpty()
            val views = Regex("(\\d+)\\s*次查看").find(nums)?.groupValues?.get(1).orEmpty()
            val author = li.select("p a[href*=space-uid]").lastOrNull()?.text()?.trim().orEmpty()
            val date = li.select("p span").firstOrNull { it.text().contains("-") || it.text().contains(":") }
                ?.text()?.trim().orEmpty()
            val typeAnchor = li.selectFirst("p a[href*=forum-]")
            val typeName = typeAnchor?.text()?.trim()
            val boardUrl = typeAnchor?.absUrl("href").orEmpty()
            if (out.any { it.tid == tid }) continue
            out.add(
                ThreadItem(
                    tid = tid,
                    title = title,
                    url = SITE + "thread-" + tid + "-1-1.html",
                    typeName = typeName,
                    author = author,
                    date = date,
                    replies = replies,
                    views = views,
                    sticky = false,
                    boardUrl = boardUrl
                )
            )
            if (out.size >= 60) break
        }
        return out
    }

    /**
     * 按搜索地址里的 mod 解析电脑版结果页。
     * 用户搜索会被站点转到「查找好友」，结果在 buddy 列表里。
     */
    fun parseSearchPage(html: String, url: String): ForumPage {
        val kind = SearchKind.fromUrl(url)
        val doc = Jsoup.parse(html, SITE)
        val threads = when (kind) {
            SearchKind.Forum -> parseSearchResults(html)
            SearchKind.Blog -> parseSearchBlogs(doc)
            SearchKind.Album -> parseSearchAlbums(doc)
            SearchKind.Group -> parseSearchGroups(doc, html)
            SearchKind.User -> parseSearchUsers(doc)
        }
        val (pages, pageNo, pageCount) = pagination(doc)
        val q = searchQueryOf(url)
        val title = if (q.isBlank()) "搜索" + kind.label else "搜索" + kind.label + "：" + q
        return ForumPage(title, emptyList(), threads, pages, pageNo, pageCount)
    }

    private fun parseSearchBlogs(doc: org.jsoup.nodes.Document): List<ThreadItem> {
        val out = ArrayList<ThreadItem>()
        val seen = HashSet<String>()
        for (li in doc.select(".slst li.pbw, li.pbw")) {
            val a = li.selectFirst("h3 a[href*=blog-], a[href*=blog-]") ?: continue
            val href = a.absUrl("href")
            val id = Regex("blog-(\\d+)-(\\d+)").find(href)?.groupValues?.get(2) ?: continue
            if (!seen.add(id)) continue
            val title = a.text().trim()
            if (title.isEmpty()) continue
            val nums = li.selectFirst("p.xg1")?.text().orEmpty()
            val comments = Regex("(\\d+)\\s*个评论").find(nums)?.groupValues?.get(1).orEmpty()
            val views = Regex("(\\d+)\\s*次查看").find(nums)?.groupValues?.get(1).orEmpty()
            val authorA = li.select("p a[href*=space-uid]").lastOrNull()
            val author = authorA?.text()?.trim().orEmpty()
            val authorUid = Regex("space-uid-(\\d+)").find(authorA?.absUrl("href").orEmpty())
                ?.groupValues?.get(1).orEmpty()
            val date = li.select("p span").firstOrNull { it.text().contains("-") || it.text().contains(":") }
                ?.text()?.trim().orEmpty()
            val summary = li.select("p").firstOrNull { p ->
                p.className().isBlank() && p.selectFirst("a[href*=space-uid]") == null
            }?.text()?.trim().orEmpty()
            out.add(
                ThreadItem(
                    tid = "b$id",
                    title = title,
                    url = href,
                    typeName = "日志",
                    author = author,
                    date = date,
                    replies = comments,
                    views = views,
                    sticky = false,
                    thumbs = emptyList(),
                    avatar = if (authorUid.isNotBlank()) avatarUrl(authorUid) else "",
                    board = summary.take(80),
                    authorUid = authorUid
                )
            )
        }
        return out
    }

    private fun parseSearchAlbums(doc: org.jsoup.nodes.Document): List<ThreadItem> {
        val out = ArrayList<ThreadItem>()
        val seen = HashSet<String>()
        for (li in doc.select(".slst li, ul.mla li, #ct li")) {
            val a = li.selectFirst("a[href*=do=album]") ?: continue
            val href = a.absUrl("href")
            val id = Regex("[?&]id=(\\d+)").find(href)?.groupValues?.get(1) ?: continue
            if (!seen.add(id)) continue
            val title = li.selectFirst("p a, a.xi2")?.text()?.trim()
                ?.ifEmpty { null }
                ?: a.text().trim().ifEmpty { li.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
            if (title.isEmpty()) continue
            val uid = Regex("[?&]uid=(\\d+)").find(href)?.groupValues?.get(1).orEmpty()
            val cover = li.selectFirst("img")?.let { img ->
                listOf("data-src", "src").map { preferHttps(img.absUrl(it)) }
                    .firstOrNull { it.startsWith("http") && !it.contains("nopublish") }
            }.orEmpty()
            out.add(
                ThreadItem(
                    tid = "a$id",
                    title = title,
                    url = href,
                    typeName = "相册",
                    author = "",
                    date = "",
                    replies = "",
                    views = "",
                    sticky = false,
                    thumbs = if (cover.isNotBlank()) listOf(cover) else emptyList(),
                    avatar = if (uid.isNotBlank()) avatarUrl(uid) else "",
                    authorUid = uid
                )
            )
        }
        return out
    }

    private fun parseSearchGroups(doc: org.jsoup.nodes.Document, html: String): List<ThreadItem> {
        val out = ArrayList<ThreadItem>()
        val seen = HashSet<String>()
        val groupRoot = doc.selectFirst(".slst") ?: doc
        for (a in groupRoot.select("a[href*=group-]")) {
            val href = a.absUrl("href")
            val fid = Regex("group-(\\d+)").find(href)?.groupValues?.get(1) ?: continue
            val title = a.text().trim()
            if (title.isEmpty() || !seen.add("g$fid")) continue
            val dl = a.closest("dl")
            val meta = dl?.select("dd")
                ?.map { it.text().trim() }
                ?.filter { it.isNotEmpty() }
                ?.joinToString(" · ")
                ?.replace(Regex("\\s+"), " ").orEmpty()
            val icon = (dl ?: a.parent())?.selectFirst("img")?.let { img ->
                preferHttps(img.absUrl("src")).takeIf { it.startsWith("http") }
            }.orEmpty()
            val customIcon = icon.takeIf { it.isNotBlank() && !it.contains("groupicon") }.orEmpty()
            out.add(
                ThreadItem(
                    tid = "g$fid",
                    title = title,
                    url = href,
                    typeName = "群组",
                    author = meta.take(80),
                    date = "",
                    replies = "",
                    views = "",
                    sticky = false,
                    thumbs = if (customIcon.isNotBlank()) listOf(customIcon) else emptyList(),
                    avatar = customIcon,
                    boardUrl = href
                )
            )
        }
        for (thread in parseSearchResults(html)) {
            if (seen.add(thread.tid)) out.add(thread.copy(typeName = thread.typeName ?: "群组主题"))
        }
        return out
    }

    private fun parseSearchUsers(doc: org.jsoup.nodes.Document): List<ThreadItem> {
        val out = ArrayList<ThreadItem>()
        val seen = HashSet<String>()
        val root = doc.selectFirst("ul.buddy") ?: doc.selectFirst("#ct .mn") ?: doc.selectFirst("#ct") ?: doc
        for (a in root.select("h4 a[href*=space-uid], h4 a[href*=uid=]")) {
            val li = a.closest("li") ?: a.parent() ?: continue
            val href = a.absUrl("href")
            val uid = Regex("space-uid-(\\d+)").find(href)?.groupValues?.get(1)
                ?: Regex("[?&]uid=(\\d+)").find(href)?.groupValues?.get(1)
                ?: continue
            if (!seen.add(uid)) continue
            val name = a.attr("title").trim().ifEmpty { a.text().trim() }
            if (name.isEmpty()) continue
            val meta = li.selectFirst("p.maxh, p")?.text()?.trim().orEmpty()
            val avatar = li.selectFirst("img")?.let { img ->
                preferHttps(img.absUrl("src")).takeIf { it.startsWith("http") }
            }.orEmpty().ifBlank { avatarUrl(uid) }
            out.add(
                ThreadItem(
                    tid = "u$uid",
                    title = name,
                    url = href.ifBlank { SITE + "space-uid-$uid.html" },
                    typeName = "用户",
                    author = meta,
                    date = "",
                    replies = "",
                    views = "",
                    sticky = false,
                    avatar = avatar,
                    authorUid = uid
                )
            )
        }
        return out
    }

    /** 搜索页上的站点提示：限流、无结果，或没有特别说明。 */
    sealed class SearchIssue {
        data class Limited(val seconds: Int?) : SearchIssue()
        data object NoMatch : SearchIssue()
    }

    fun searchIssue(html: String): SearchIssue? {
        val doc = Jsoup.parse(html, SITE)
        val notice = doc.selectFirst("#messagetext")?.text()
            ?.replace('\u00A0', ' ')
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
        val limited = notice.contains("只能进行一次搜索") ||
            notice.contains("搜索间隔") ||
            notice.contains("两次搜索") ||
            notice.contains("搜索太频繁") ||
            notice.contains("搜索过于频繁") ||
            html.contains("只能进行一次搜索")
        if (limited) {
            val seconds = Regex("(\\d+)\\s*秒").find(notice.ifBlank { html })
                ?.groupValues?.get(1)?.toIntOrNull()
            return SearchIssue.Limited(seconds)
        }
        val body = doc.selectFirst("#ct")?.text().orEmpty()
        if (body.contains("没有找到匹配结果") ||
            Regex("相关内容\\s*0\\s*个").containsMatchIn(body)
        ) {
            return SearchIssue.NoMatch
        }
        // 群组搜索会写成「找到相关群组 0 个, 相关主题 1 个」，这已经是完整结果页。
        if (body.contains("找到相关群组") || body.contains("相关主题")) {
            val groups = Regex("相关群组\\s*(\\d+)\\s*个").find(body)?.groupValues?.get(1)?.toIntOrNull()
            val threads = Regex("相关主题\\s*(\\d+)\\s*个").find(body)?.groupValues?.get(1)?.toIntOrNull()
            if (groups == 0 && (threads == null || threads == 0)) return SearchIssue.NoMatch
        }
        return null
    }

    /** 搜索结果页已经给出统计或列表结构，空结果也不该再当成页面没加载完。 */
    fun searchPageSettled(html: String): Boolean {
        if (searchIssue(html) != null) return true
        return html.contains("找到相关") || html.contains("id=\"threadlist\"") ||
            html.contains("class=\"slst") || html.contains("没有找到匹配结果")
    }

    fun searchLimitMessage(seconds: Int?): String {
        val wait = seconds?.takeIf { it > 0 } ?: 10
        return "站点限制 $wait 秒内只能搜索一次，请稍后再试"
    }

    /** 抽取某个表单：action 绝对化，收集 input/textarea/select 的当前值 */
    fun parseForm(html: String, selector: String): FormDef? {
        val doc = Jsoup.parse(unwrapCdata(html), SITE)
        val form = doc.selectFirst(selector) ?: return null
        return buildForm(form, SITE)
    }

    private fun buildForm(form: Element, pageUrl: String): FormDef? {
        val action = form.absUrl("action").ifEmpty { pageUrl }
        if (action.isBlank()) return null
        val fields = ArrayList<Pair<String, String>>()
        val radios = HashMap<String, MutableList<Pair<String, Boolean>>>()
        for (el in form.select("input[name]")) {
            val type = el.attr("type").lowercase()
            if (type in listOf("submit", "button", "reset", "file", "image")) continue
            when (type) {
                "radio" -> radios.getOrPut(el.attr("name")) { ArrayList() }
                    .add(el.attr("value") to el.hasAttr("checked"))
                "checkbox" -> if (el.hasAttr("checked")) fields.add(el.attr("name") to el.attr("value"))
                else -> fields.add(el.attr("name") to el.attr("value"))
            }
        }
        // 单选组：优先选中项，没有就取最后一个（评分通常是最高档）
        for ((name, opts) in radios) {
            val chosen = opts.firstOrNull { it.second } ?: opts.lastOrNull() ?: continue
            fields.add(name to chosen.first)
        }
        for (el in form.select("textarea[name]")) {
            fields.add(el.attr("name") to el.text())
        }
        for (el in form.select("select[name]")) {
            val opts = el.select("option")
            val chosen = opts.firstOrNull { it.hasAttr("selected") } ?: opts.lastOrNull()
            if (chosen != null) fields.add(el.attr("name") to chosen.attr("value"))
        }
        return FormDef(action, fields)
    }

    private val NON_NAME_LABELS = setOf(
        "退出", "注销", "登录", "注册", "个人中心", "我的", "我的空间", "空间",
        "设置", "消息", "提醒", "收藏", "好友", "关注", "帖子",
        "标准版", "触屏版", "电脑版", "手机版", "首页", "回顶部"
    )

    fun avatarUrl(uid: String): String = SITE + "uc_server/avatar.php?uid=$uid&size=middle"

    /** 这个模板的登录标志是 header/footer 里的“退出”链接（member.php?...action=logout） */
    fun isLoggedIn(html: String): Boolean = html.contains("action=logout")

    /**
     * 提取当前登录用户的数字 UID（只看全局脚本和顶栏/底栏个人区，绝不扫帖子列表以免把楼主当成自己）。
     */
    fun parseLoginUid(html: String): String? {
        if (!isLoggedIn(html)) return null
        Regex("""discuz_uid\s*=\s*['"]?([1-9]\d*)['"]?""").find(html)?.groupValues?.get(1)?.let { return it }
        val doc = Jsoup.parse(html, SITE)
        for (el in doc.select("#wp_user a[href], #um a[href], #wp_user img[src], #um img[src]")) {
            val raw = el.attr("href") + " " + el.attr("src")
            Regex("""(?:space-uid-|uid=)([1-9]\d*)""").find(raw)?.groupValues?.get(1)?.let { return it }
        }
        doc.selectFirst("a[href*=mycenter=1], a[href*=do=profile][href*=uid=]")?.attr("href")?.let { href ->
            Regex("""uid=([1-9]\d*)""").find(href)?.groupValues?.get(1)?.let { return it }
        }
        val logout = doc.selectFirst("a[href*=action=logout]")
        val box = logout?.parent()
        if (box != null) {
            for (a in box.select("a[href]")) {
                if (a === logout) continue
                val href = a.attr("href")
                Regex("""(?:space-uid-|uid=)([1-9]\d*)""").find(href)?.groupValues?.get(1)?.let { return it }
            }
        }
        return null
    }

    /** 桌面版昵称在 #wp_user / #um 的 .u-info-name；手机版兜底取退出链接旁的个人中心链接文字。 */
    fun parseLoginName(html: String): String? {
        if (!isLoggedIn(html)) return null
        val doc = Jsoup.parse(html, SITE)
        val desktop = doc.selectFirst("#wp_user .u-info-name a")?.text()
            ?: doc.selectFirst("#um .u-info-name a")?.text()
            ?: doc.selectFirst("#vwmy a, .vwmy a")?.text()
        desktop?.trim()?.replace(Regex("\\s+"), " ")
            ?.takeIf { it.isNotBlank() && it.length <= 24 && it !in NON_NAME_LABELS }
            ?.let { return it }

        val logout = doc.selectFirst("a[href*=action=logout]")
        val candidates = buildList {
            doc.selectFirst("a[href*=mycenter=1]")?.let { add(it) }
            logout?.parent()?.select("a[href*=space], a[href*=mycenter], a[href*=uid=]")?.let { addAll(it) }
        }
        for (a in candidates) {
            val t = a.text().trim().replace(Regex("\\s+"), " ")
            if (t.isNotBlank() && t.length <= 24 && t !in NON_NAME_LABELS) return t
        }
        return null
    }

    /** 顶栏头像；手机模板没有顶栏头像节点时，按登录 UID 拼出 UCenter 标准头像地址。 */
    fun parseLoginAvatar(html: String): String? {
        if (!isLoggedIn(html)) return null
        val doc = Jsoup.parse(html, SITE)
        val img = doc.selectFirst("#wp_user .u-pic img") ?: doc.selectFirst("#um .u-pic img")
        val direct = img?.absUrl("src")?.let(::preferHttps)?.takeIf { it.startsWith("http") && !it.contains("uid=0") }
        if (direct != null) return direct
        val uid = parseLoginUid(html) ?: return null
        return avatarUrl(uid)
    }

    /** 帖子正文里的前 n 张图片（列表页没有缩略图时用来补预览） */
    fun parseFirstImages(html: String, n: Int): List<String> {
        val doc = Jsoup.parse(html, SITE)
        val out = ArrayList<String>()
        for (img in doc.select("#postlist td.t_f img, #postlist .pattl .savephotop img")) {
            val u = listOf("zoomfile", "file", "data-src", "src")
                .map { preferHttps(img.absUrl(it)) }
                .firstOrNull { it.startsWith("http") && !it.contains("none.gif") }
                ?: continue
            if (u.contains("static/image")) continue
            if (out.add(u) && out.size >= n) break
        }
        return out
    }

    /**
     * Discuz ajax 回包里的提示文案。
     * 回复、评分带 handlekey，是 succeedhandle_fastpost('url','文案')。
     * 投票走 inajax 且带 location 时，正文只有一句跳回帖子的脚本，没有 succeedhandle_。
     * WebView 把 XML 展成页面时，单引号会变成 &#39;，先还原再匹配。
     */
    fun ajaxNotice(html: String): String? {
        val decoded = html
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
        fun unescape(raw: String) = raw
            .replace("\\'", "'")
            .replace("\\\"", "\"")
            .replace("\\n", " ")
            .trim()
        val succeed = Regex("""succeedhandle_\w*\(\s*'((?:\\'|[^'])*)'\s*,\s*'((?:\\'|[^'])*)'""")
        succeed.find(decoded)?.groupValues?.get(2)?.let { unescape(it) }?.takeIf { it.isNotBlank() }
            ?.let { return it.take(140) }
        val error = Regex("""errorhandle_\w*\(\s*'((?:\\'|[^'])*)'""")
        error.find(decoded)?.groupValues?.get(1)?.let { unescape(it) }?.takeIf { it.isNotBlank() }
            ?.let { return it.take(140) }
        val jump = Regex("""window\.location\.href\s*=\s*'([^']*)'""").find(decoded)?.groupValues?.get(1).orEmpty()
        if (jump.contains("viewthread") || jump.contains("thread-")) return "已跳回帖子"
        return null
    }

    /**
     * 这份 HTML 已经是 Discuz 的 inajax 回包，可以结束本次请求。
     * 带 succeedhandle_ / errorhandle_ 的回复、评分，以及投票成功时只有
     * window.location.href 的 XML，都算完整。后一种没有句柄，若不当成结果，
     * 提前取值会把它放过去，再干等永远不来的 onPageFinished，直到 30 秒超时。
     * 普通帖子页即使脚本里有跳转，也不算。
     */
    fun isAjaxPayload(html: String, requestUrl: String = ""): Boolean {
        if (html.contains("id=\"postlist\"") || html.contains("id=\"threadlist\"") ||
            html.contains("normalthread_") || html.contains("fastpostform") ||
            html.contains("threadListTit")
        ) return false
        val xml = html.contains("xml-viewer-style") || html.contains("<root") ||
            html.trimStart().startsWith("<?xml") || html.contains("<![CDATA[")
        if (!xml) return false
        if (html.contains("succeedhandle_") || html.contains("errorhandle_")) return true
        val ajaxRequest = requestUrl.contains("inajax=1") || requestUrl.contains("action=votepoll")
        return ajaxRequest && ajaxNotice(html) != null
    }

    /**
     * 隐藏 WebView 当前地址能不能拿来做页内表单提交。
     * 打开帖子已改走直连 HTTP，WebView 经常还停在上一次回帖、投票或评分的
     * inajax 回包页。那种 XML 查看页上 form.submit() 常常不跳转，会空等到超时。
     * 返回 null 表示可以页内提交，否则给出不能提交的原因。
     */
    fun pageSubmitBlockReason(url: String?): String? {
        if (url.isNullOrBlank() || url == "about:blank") return "空白页"
        val lower = url.lowercase()
        if (lower.startsWith("file:") || lower.startsWith("data:")) return "本地页"
        if (!lower.contains("gamemale.com")) return "非站点页"
        if (lower.contains("inajax=1") || lower.contains("inajax=yes")) return "ajax回包页"
        if (lower.contains("action=votepoll") || lower.contains("pollsubmit=")) return "投票回包页"
        if (lower.contains("replysubmit=yes")) return "回复回包页"
        if (lower.contains("ratesubmit=yes")) return "评分回包页"
        if (lower.contains("editsubmit=yes")) return "编辑回包页"
        return null
    }

    /** 页面里任意表单的 formhash，回复兜底用 */
    /** 楼中楼插件按字符权重计长：ASCII 算 1，其余算 3，至少 8。 */
    fun floorMessageWeight(text: String): Int {
        var sum = 0
        for (ch in text) sum += if (ch.code in 0..255) 1 else 3
        return sum
    }

    fun parseFloorReplyResult(raw: String): Pair<Boolean, String> {
        val text = raw.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
        if (raw.contains("DXFL_OK|")) return true to "已发表"
        return false to text.take(140).ifBlank { "楼中楼提交失败" }
    }

    /** Discuz 把签名放在楼层底部的 div.sign，可能是图片、纯文字或带链接/颜色的 HTML。 */
    private fun parsePostSignature(table: Element): List<Block> {
        val sign = table.selectFirst("td.plm div.sign") ?: table.selectFirst("div.sign") ?: return emptyList()
        val blocks = PostHtml.collect(sign)
        if (blocks.isEmpty()) return emptyList()
        if (blocks.all { it is Block.Text && it.text.isBlank() } && PostHtml.imageUrls(blocks).isEmpty()) {
            return emptyList()
        }
        return PostHtml.linkify(blocks)
    }

    private fun parseFloorThread(table: Element, pid: String): FloorThread? {
        if (pid.isBlank()) return null
        val box = table.selectFirst("#dxksst_floor_$pid")
            ?: table.parent()?.selectFirst("#dxksst_floor_$pid")
            ?: return null
        val form = table.selectFirst("#dxksst_floor_form_$pid")
            ?: table.parent()?.selectFirst("#dxksst_floor_form_$pid")
        val comments = ArrayList<FloorComment>()
        for (li in box.select("li[id^=dxksst_floor_li_]")) {
            val id = li.id().removePrefix("dxksst_floor_li_")
            val link = li.selectFirst("a[href*=uid=], a[href*=space-uid]")
            val uid = Regex("[?&]uid=(\\d+)").find(link?.attr("href").orEmpty())?.groupValues?.get(1)
                ?: Regex("space-uid-(\\d+)").find(link?.absUrl("href").orEmpty())?.groupValues?.get(1)
                ?: ""
            val author = link?.selectFirst("font")?.text()?.trim()
                ?: li.selectFirst("img.dxksst_avatar")?.attr("alt")?.trim()
                ?: "用户"
            val avatar = li.selectFirst("img.dxksst_avatar")?.absUrl("src")?.let(::preferHttps).orEmpty()
            val messageEm = li.children().firstOrNull { it.tagName().equals("em", true) }
            val rawHtml = messageEm?.html().orEmpty().replace(Regex("^\\s*:\\s*"), "")
            val message = messageEm?.text()?.trim()?.removePrefix(":")?.trim().orEmpty()
            val holder = org.jsoup.Jsoup.parseBodyFragment("<div>$rawHtml</div>", SITE).body().child(0)
            val blocks = PostHtml.linkify(PostHtml.collect(holder))
            val time = li.selectFirst("div[align=right] em")?.text()?.replace('\u00a0', ' ')?.trim().orEmpty()
            comments.add(FloorComment(id, uid, author, avatar, message, time, blocks))
        }
        val header = (table.selectFirst("#dxksst_floor_message_$pid")
            ?: table.parent()?.selectFirst("#dxksst_floor_message_$pid"))
            ?.parent()?.parent()
        val count = Regex("\\((\\d+)\\)").find(header?.text().orEmpty())?.groupValues?.get(1)?.toIntOrNull()
            ?: comments.size
        return FloorThread(
            pid = pid,
            tid = form?.selectFirst("input[name=tid]")?.attr("value").orEmpty(),
            fid = form?.selectFirst("input[name=fid]")?.attr("value").orEmpty(),
            formhash = form?.selectFirst("input[name=formhash]")?.attr("value").orEmpty(),
            comments = comments,
            count = count.coerceAtLeast(comments.size),
        )
    }

    fun parseFormhash(html: String): String? =
        Regex("name=\"formhash\" value=\"([^\"]+)\"").find(html)?.groupValues?.get(1)
            ?: Regex("formhash=([0-9a-zA-Z]+)").find(html)?.groupValues?.get(1)

    /** 帖子所在版块 fid */
    fun parseFid(html: String): String? =
        Regex("mod=forumdisplay&amp;fid=(\\d+)").find(html)?.groupValues?.get(1)
            ?: Regex("mod=forumdisplay&fid=(\\d+)").find(html)?.groupValues?.get(1)

    /** 按 action 关键字挑表单，比如 attachpay */
    fun parseFormByAction(html: String, needle: String): FormDef? {
        val doc = Jsoup.parse(unwrapCdata(html), SITE)
        for (f in doc.select("form")) {
            if (!f.absUrl("action").contains(needle)) continue
            return buildForm(f, SITE)
        }
        return null
    }

    /** 表单里 textarea 的字段名（评分理由等） */
    fun textareaName(html: String, selector: String): String? {
        val doc = Jsoup.parse(html, SITE)
        val form = doc.selectFirst(selector) ?: return null
        return form.selectFirst("textarea[name]")?.attr("name")
            ?: form.selectFirst("input[name=reason], input[id=reason]")?.attr("name")
            ?: form.selectFirst("input[name=message]")?.attr("name")
    }

    /**
     * 评分维度。这个站点的真实表单是：
     * <input type="text" name="score3" value="0">，旁边 <ul id="scoreoption3"><li>+3</li>...
     * 所以要从 text 输入框 + 候选值列表里取“该维度允许的最大分值”。
     */
    fun scoreOptions(html: String, selector: String): List<Triple<String, String, String>> {
        val doc = Jsoup.parse(html, SITE)
        val form = doc.selectFirst(selector) ?: return emptyList()
        val out = ArrayList<Triple<String, String, String>>()
        // 1) scoreN 文本输入框
        for (inp in form.select("input[name^=score]")) {
            val name = inp.attr("name")
            val row = inp.closest("tr") ?: continue
            val label = row.select("td").firstOrNull()?.text()?.trim()?.take(10).orEmpty()
            val suffix = name.removePrefix("score")
            val ul = form.selectFirst("#scoreoption" + suffix)
            val max = ul?.select("li")?.mapNotNull { it.text().trim().removePrefix("+").toIntOrNull() }
                ?.maxOrNull()
                ?: row.select("td").firstOrNull { it.text().contains("~") }
                    ?.text()?.substringAfter("~")?.trim()?.toIntOrNull()
                ?: 0
            if (max > 0) out.add(Triple(name, label.ifEmpty { name }, max.toString()))
        }
        // 2) 兼容 select / radio 模板
        for (sel in form.select("select[name]")) {
            val name = sel.attr("name")
            if (!name.startsWith("score")) continue
            for (opt in sel.select("option")) {
                val v = opt.attr("value")
                if (v.isNotBlank() && v != "0") out.add(Triple(name, opt.text().trim(), v))
            }
        }
        return out
    }

    private fun parseRating(ratl: Element?): RatingSummary? {
        if (ratl == null) return null
        val people = ratl.selectFirst("th a span, th span")?.text()?.filter { it.isDigit() }?.toIntOrNull() ?: 0
        val parts = ratl.select("th").drop(1).mapNotNull { th ->
            val label = th.text().trim().replace(Regex("\\s+"), " ")
            if (label.isEmpty()) null else label
        }.filter { it.contains("+") || it.contains("-") }
        if (people == 0 && parts.isEmpty()) return null
        return RatingSummary(people, parts)
    }

    private fun pagination(doc: org.jsoup.nodes.Document): Triple<List<Pair<Int, String>>, Int, Int> {
        // WebView 手机版是列表后面的 div.page：下拉框列出全部页码，旁边一个「下一页」链接。
        doc.selectFirst("div.page select#dumppage")?.let { return selectPagination(it) }
        // 电脑版页码在 #pgt / .pgs 里；触屏版是列表后面单独的 div.pg。
        val pgs = doc.select("#pgt .pg, .pgs .pg, div.pg").distinct()
        val parsed = LinkedHashMap<Int, String>()
        var pageNo = 1
        var pageCount = 1
        for (pg in pgs) {
            pg.selectFirst("strong")?.let { pageNo = it.text().trim().toIntOrNull() ?: pageNo }
            for (a in pg.select("a")) {
                val text = a.text().trim()
                val fromLast = if (a.hasClass("last")) text.filter { it.isDigit() }.toIntOrNull() else null
                val n = text.toIntOrNull() ?: fromLast ?: continue
                if (n > 0 && !parsed.containsKey(n)) parsed[n] = a.absUrl("href")
            }
            val blob = pg.text() + " " + pg.select("[title]").joinToString(" ") { it.attr("title") }
            for (re in listOf(Regex("共\\s*(\\d+)\\s*页"), Regex("/\\s*(\\d+)\\s*页"))) {
                re.find(blob)?.let {
                    pageCount = pageCount.coerceAtLeast(it.groupValues[1].toIntOrNull() ?: pageCount)
                }
            }
        }
        if (pageCount <= 1) pageCount = (parsed.keys + pageNo).maxOrNull() ?: 1
        pageCount = pageCount.coerceAtLeast(parsed.keys.maxOrNull() ?: 1)
        val sample = parsed.entries.firstOrNull()?.value.orEmpty()
        val firstNo = parsed.keys.firstOrNull() ?: 0
        val template = pageTemplate(sample, firstNo)
        val out = ArrayList<Pair<Int, String>>()
        for (n in 1..pageCount) {
            val url = parsed[n] ?: template.replace("{p}", n.toString())
            if (url.isNotEmpty()) out.add(n to url)
        }
        return Triple(out, pageNo.coerceIn(1, pageCount), pageCount)
    }

    /** 手机版 div.page 的下拉框：option value 是页码，选中项是当前页，旁边的「下一页」给出地址模板。 */
    private fun selectPagination(select: Element): Triple<List<Pair<Int, String>>, Int, Int> {
        var pageNo = 1
        var pageCount = 1
        for (opt in select.select("option")) {
            val n = opt.attr("value").trim().toIntOrNull() ?: continue
            if (n > pageCount) pageCount = n
            if (opt.hasAttr("selected")) pageNo = n
        }
        val box = select.parents().firstOrNull { it.hasClass("page") }
        val sample = box?.select("a[href]")
            ?.map { it.absUrl("href") }
            ?.firstOrNull { it.startsWith("http") && it.contains("page=") }
            .orEmpty()
        val firstNo = Regex("[?&]page=(\\d+)").find(sample)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val template = pageTemplate(sample, firstNo)
        val out = ArrayList<Pair<Int, String>>()
        for (n in 1..pageCount) {
            val url = template.replace("{p}", n.toString())
            if (url.isNotEmpty()) out.add(n to url)
        }
        return Triple(out, pageNo.coerceIn(1, pageCount), pageCount)
    }

    /** 用已有页码链接推出其它页。手机版是 page=N（并保留 mobile=yes），电脑版是 -N-。 */
    private fun pageTemplate(sample: String, firstNo: Int): String {
        if (sample.isEmpty() || firstNo <= 0) return ""
        if (sample.contains("-$firstNo-")) {
            return sample.replaceFirst(Regex("-$firstNo-"), "-{p}-")
        }
        val pageRe = Regex("([?&])page=$firstNo(?=&|$)")
        if (pageRe.containsMatchIn(sample)) {
            return sample.replace(pageRe, "$1page={p}")
        }
        return ""
    }

    // ===== 个人主页 =====
    fun isProfileThreadUrl(url: String): Boolean =
        url.contains("home.php") && url.contains("mod=space") && url.contains("do=thread")

    fun profileHomeUrl(uid: String) = SITE + "home.php?mod=space&uid=$uid&do=index"
    fun profileThreadUrl(uid: String) = SITE + "home.php?mod=space&uid=$uid&do=thread&view=me&from=space"
    fun profileBlogUrl(uid: String) = SITE + "home.php?mod=space&uid=$uid&do=blog&view=me&from=space"
    fun profileAlbumUrl(uid: String) = SITE + "home.php?mod=space&uid=$uid&do=album&view=me&from=space"
    fun profilePublicUrl(uid: String) = SITE + "space-uid-$uid.html"

    fun parseProfileOverview(html: String, uid: String): ProfileOverview {
        val doc = Jsoup.parse(html, SITE)
        val username = doc.selectFirst("#profile .hm h2 a")?.text()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: doc.selectFirst("#profile .hm h2")?.text()?.trim()?.takeIf { it.isNotEmpty() }
            ?: "用户 $uid"
        val avatar = doc.selectFirst("#profile .hm img")?.absUrl("src")
            ?.let(::preferHttps)?.takeIf { it.startsWith("http") }
            ?: Site.avatarUrl(uid)
        val title = doc.selectFirst("#spacename")?.text()?.trim()?.removeSuffix("...")?.trim().orEmpty()
        val bio = doc.selectFirst("#spacedescription")?.text()?.trim().orEmpty()
        val text = doc.selectFirst("#ct")?.text().orEmpty()
        fun num(label: String): String =
            Regex(label + "\\s*[:：]\\s*([0-9,]+)").find(text)?.groupValues?.get(1)?.replace(",", "").orEmpty()
        val visits = Regex("已有\\s*([0-9,]+)\\s*人访问").find(text)?.groupValues?.get(1)?.replace(",", "").orEmpty()
        // 只在个人主页自己的资料区找等级，避免把页面侧栏里当前登录用户的用户组当成主页主人。
        val profileBlock = doc.selectFirst("#profile")
        // 同样优先用户组链接里的真实等级/用户组名称，避免主页资料区自定义文本里的「Lvl. 0」抢占。
        val level = profileBlock?.let { block ->
            val groupAnchor = block.selectFirst("dl.pil a[href*=usergroup]")
                ?: block.selectFirst("a[href*=usergroup]")
            if (groupAnchor != null) {
                groupAnchor.text().trim()
            } else {
                block.select("dl.pil em, dt em").map { it.text().trim() }
                    .firstOrNull { it.isNotEmpty() }
                    ?: Regex("Lvl\\.\\s*[^<\\s·]+(?:\\s*·\\s*[IVX]+)?").find(block.text())?.value?.trim().orEmpty()
            }
        }.orEmpty()
        return ProfileOverview(
            uid = uid, username = username, avatar = avatar, title = title, bio = bio,
            level = level, visits = visits,
            points = num("积分"), threadsCount = num("主题"), blogsCount = num("日志"), albumsCount = num("相册")
        )
    }

    fun parseProfileThreads(html: String, ownerUid: String, ownerName: String): ForumPage {
        val doc = Jsoup.parse(html, SITE)
        val out = ArrayList<ThreadItem>()
        val seen = HashSet<String>()
        for (tr in doc.select("#ct tr")) {
            val a = tr.selectFirst("th > a[href*=thread-]")
                ?: tr.selectFirst("th a[href*=thread-]") ?: continue
            val href = a.absUrl("href")
            val tid = Regex("thread-(\\d+)").find(href)?.groupValues?.get(1)
                ?: Regex("[?&]tid=(\\d+)").find(href)?.groupValues?.get(1) ?: continue
            if (!seen.add(tid)) continue
            val title = a.text().trim()
            if (title.isEmpty()) continue
            val board = tr.selectFirst("td > a[href*=forum-]")?.text()?.trim().orEmpty()
            val replies = tr.selectFirst("td.num a")?.text()?.trim().orEmpty()
            val views = tr.selectFirst("td.num em")?.text()?.trim().orEmpty()
            val date = tr.selectFirst("td.by em span[title]")?.attr("title")?.trim()?.takeIf { it.isNotEmpty() }
                ?: tr.selectFirst("td.by em")?.text()?.trim().orEmpty()
            out.add(
                ThreadItem(
                    tid = tid, title = title, url = SITE + "thread-$tid-1-1.html",
                    typeName = null, author = ownerName, date = date,
                    replies = replies, views = views, sticky = false,
                    board = board, authorUid = ownerUid
                )
            )
        }
        val (pages, pageNo, pageCount) = pagination(doc)
        return ForumPage(ownerName.ifBlank { "主题" } + "的主题", emptyList(), out, pages, pageNo, pageCount)
    }

    fun parseProfileBlogs(html: String): List<ProfileBlog> {
        val doc = Jsoup.parse(html, SITE)
        val out = ArrayList<ProfileBlog>()
        val seen = HashSet<String>()
        for (dl in doc.select("#ct dl.bbda, .xld dl.bbda")) {
            val a = dl.selectFirst("dt a[href*=blog-], dt a[href*=do=blog]") ?: continue
            val href = a.absUrl("href")
            val id = Regex("blog-(\\d+)-(\\d+)").find(href)?.groupValues?.get(2)
                ?: Regex("[?&]id=(\\d+)").find(href)?.groupValues?.get(1)
                ?: href
            if (!seen.add(id)) continue
            val title = a.text().trim()
            if (title.isEmpty()) continue
            val summary = dl.selectFirst("dd.cl")?.text()?.trim().orEmpty()
            val thumb = dl.selectFirst("dd.cl img")?.let { img ->
                listOf("data-src", "src").map { preferHttps(img.absUrl(it)) }
                    .firstOrNull { it.startsWith("http") }
            }.orEmpty()
            val date = dl.selectFirst("dd span.xg1")?.text()?.trim()
                ?: dl.selectFirst("dd.xg1 span.xg1")?.text()?.trim().orEmpty()
            val meta = dl.select("dd.xg1").lastOrNull()?.text().orEmpty()
            val reads = Regex("([0-9,]+)\\s*次阅读").find(meta)?.groupValues?.get(1)?.replace(",", "").orEmpty()
            val comments = Regex("(\\d+)\\s*个评论").find(meta)?.groupValues?.get(1)
                ?: dl.selectFirst("span[id^=replynum_]")?.text()?.trim().orEmpty()
            out.add(ProfileBlog(id, title, href, date, summary, thumb, reads, comments))
        }
        return out
    }

    fun parseProfileAlbums(html: String): List<ProfileAlbum> {
        val doc = Jsoup.parse(html, SITE)
        val out = ArrayList<ProfileAlbum>()
        val seen = HashSet<String>()
        for (li in doc.select("#ct ul.mla li")) {
            val a = li.selectFirst("a.xi2[href*=do=album], p.ptn a[href*=do=album], a[href*=do=album]")
                ?: continue
            val href = a.absUrl("href")
            val id = Regex("[?&]id=(\\d+)").find(href)?.groupValues?.get(1) ?: continue
            if (!seen.add(id)) continue
            val title = a.text().trim().ifEmpty { li.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
            if (title.isEmpty()) continue
            val cover = li.selectFirst("img")?.let { img ->
                listOf("data-src", "src").map { preferHttps(img.absUrl(it)) }
                    .firstOrNull { it.startsWith("http") && !it.contains("nopublish") }
            }.orEmpty()
            val count = Regex("\\((\\d+)\\)").find(li.selectFirst("p.ptn")?.text().orEmpty())?.groupValues?.get(1).orEmpty()
            out.add(ProfileAlbum(id, title, href, cover, count))
        }
        return out
    }

    fun parseProfileAlbumDetail(html: String): ProfileAlbumDetail {
        val doc = Jsoup.parse(html, SITE)
        val photos = ArrayList<String>()
        for (img in doc.select("#ct ul.ptw li img, #ct ul.ptw img")) {
            val u = listOf("data-src", "src").map { preferHttps(img.absUrl(it)) }
                .firstOrNull { it.startsWith("http") } ?: continue
            val full = u.removeSuffix(".thumb.jpg")
            if (full !in photos) photos.add(full)
        }
        val noticeHtml = if (photos.isEmpty()) albumNoticeHtml(doc) else ""
        val notice = if (noticeHtml.isNotBlank()) {
            noticeParagraphs(noticeHtml).joinToString("\n") { para -> para.joinToString("") { it.text } }
        } else ""
        return ProfileAlbumDetail(photos, notice, noticeHtml)
    }

    /** 把提示 HTML 拆成段落，行内链接保持同一行。 */
    fun noticeParagraphs(html: String): List<List<NoticeSpan>> {
        if (html.isBlank()) return emptyList()
        val doc = Jsoup.parseBodyFragment(html, SITE)
        return htmlNoticeParagraphs(doc.body())
    }

    /** 相册打不开时只取提示块，保留原来的段落和链接。 */
    private fun albumNoticeHtml(doc: org.jsoup.nodes.Document): String {
        val privacy = doc.selectFirst(".nfl td.xs1")
        if (privacy != null) {
            val block = privacy.clone()
            block.select(".mtm.pbm, .bbda, script, style").remove()
            if (block.text().isNotBlank()) return block.html()
        }
        val alert = doc.selectFirst("#messagetext, .alert_info, .alert_error")
        if (alert != null && alert.text().isNotBlank()) return alert.html()
        return ""
    }

    private fun htmlNoticeParagraphs(root: Element): List<List<NoticeSpan>> {
        val paras = ArrayList<List<NoticeSpan>>()
        var current = ArrayList<NoticeSpan>()
        fun flush() {
            val cleaned = current.mapIndexedNotNull { index, span ->
                var text = span.text.replace('\u00A0', ' ').replace(Regex("[ \\t\\x0B\\f\\r]+"), " ")
                if (span.url.isEmpty() && text.trim() == "|") text = " | "
                if (index == 0) text = text.trimStart()
                if (index == current.lastIndex) text = text.trimEnd()
                text.takeIf { it.isNotEmpty() }?.let { NoticeSpan(it, span.url) }
            }.let { spans ->
                spans.mapIndexed { index, span ->
                    val prev = spans.getOrNull(index - 1)?.text.orEmpty()
                    val text = if (prev.endsWith(" ") && span.text.startsWith(" ")) span.text.trimStart() else span.text
                    span.copy(text = text)
                }.filter { it.text.isNotEmpty() }
            }
            if (cleaned.isNotEmpty()) paras.add(cleaned)
            current = ArrayList()
        }
        fun append(text: String, url: String) {
            if (text.isEmpty()) return
            val last = current.lastOrNull()
            if (last != null && last.url == url) current[current.lastIndex] = last.copy(text = last.text + text)
            else current.add(NoticeSpan(text, url))
        }
        fun walk(node: Node, url: String) {
            when (node) {
                is Comment -> return
                is TextNode -> append(node.wholeText.replace(Regex("\\s+"), " "), url)
                is Element -> {
                    val tag = node.normalName()
                    if (tag == "script" || tag == "style") return
                    if (tag == "br") {
                        flush()
                        return
                    }
                    val nextUrl = if (tag == "a") {
                        preferHttps(node.absUrl("href")).ifBlank { node.attr("href") }
                    } else url
                    val block = tag in setOf("p", "h1", "h2", "h3", "h4", "div", "li", "tr")
                    if (block) flush()
                    for (child in node.childNodes()) walk(child, nextUrl)
                    if (block) flush()
                }
            }
        }
        for (child in root.childNodes()) walk(child, "")
        flush()
        return paras
    }

    private fun htmlBlockText(el: org.jsoup.nodes.Element): String {
        return htmlNoticeParagraphs(el).joinToString("\n") { para -> para.joinToString("") { it.text } }
    }

    /** 日志详情：转换成帖子详情的 ThreadPage 模型，界面直接复用 ThreadView。 */
    fun parseBlog(html: String, url: String): ThreadPage {
        val doc = Jsoup.parse(html, SITE)
        val subject = doc.selectFirst("#ct .vw .h h1.ph")?.text()?.trim()?.takeIf { it.isNotEmpty() }
            ?: doc.selectFirst("h1.ph, .vw .h h1, #blogtitle")?.text()?.trim()?.takeIf { it.isNotEmpty() }
            ?: doc.title().substringBefore("-").trim().ifEmpty { "日志" }
        val headerText = doc.selectFirst("#ct .vw .h p.xg2, #ct .vw .h .xg2")?.text().orEmpty()
        val date = Regex("\\d{4}-\\d{1,2}-\\d{1,2}\\s+\\d{1,2}:\\d{2}")
            .find(headerText)?.value.orEmpty()
        val reads = Regex("([0-9,]+)\\s*次阅读").find(headerText)
            ?.groupValues?.get(1)?.replace(",", "").orEmpty()
        val time = listOf(date, if (reads.isNotBlank()) "$reads 次阅读" else "")
            .filter { it.isNotBlank() }.joinToString(" · ")
        val authorEl = doc.selectFirst("#pcd .hm h2 a, #pcd .xw1, .sd .hm h2 a, .hm h2 a")
        val author = authorEl?.text()?.trim()?.takeIf { it.isNotEmpty() } ?: "用户"
        val authorHref = authorEl?.absUrl("href").orEmpty()
        val authorUid = Regex("space-uid-(\\d+)").find(authorHref)?.groupValues?.get(1)
            ?: Regex("[?&]uid=(\\d+)").find(url)?.groupValues?.get(1).orEmpty()
        val avatar = doc.selectFirst("#pcd .hm img, .sd .hm img, .hm img")?.let { img ->
            listOf("data-src", "src").map { preferHttps(img.absUrl(it)) }
                .firstOrNull { it.startsWith("http") }.orEmpty()
        }.orEmpty().ifBlank { if (authorUid.isNotBlank()) avatarUrl(authorUid) else "" }
        val content = doc.selectFirst("#blog_article")
            ?: doc.selectFirst("#ct .vw .d.cl, #ct .vw .d, .vw .d")
        val blocks = if (content != null) PostHtml.collect(content) else emptyList()
        val posts = ArrayList<PostItem>()
        posts.add(
            PostItem(
                pid = "", author = author, avatar = avatar, time = time, floor = "",
                blocks = PostHtml.linkify(blocks), attachments = emptyList(), rating = null,
                isOp = true, authorUid = authorUid, authorLevel = ""
            )
        )
        for (dl in doc.select("#comment_ul dl.bbda")) {
            val nameEl = dl.selectFirst("dt a[id^=author_]")
                ?: dl.selectFirst("dt a[href*=space-uid-]")
            val commentAuthor = nameEl?.text()?.trim().orEmpty().ifBlank { "用户" }
            val href = nameEl?.absUrl("href").orEmpty()
            val commentUid = Regex("space-uid-(\\d+)").find(href)?.groupValues?.get(1).orEmpty()
            val commentAvatar = dl.selectFirst("dd.m img, dd.avt img")?.let { img ->
                listOf("data-src", "src").map { preferHttps(img.absUrl(it)) }
                    .firstOrNull { it.startsWith("http") }.orEmpty()
            }.orEmpty().ifBlank { if (commentUid.isNotBlank()) avatarUrl(commentUid) else "" }
            val commentTime = dl.selectFirst("dt span.xg1")?.text()?.trim().orEmpty()
            val body = dl.selectFirst("dd[id^=comment_]")
            val commentBlocks = if (body != null) PostHtml.collect(body) else emptyList()
            posts.add(
                PostItem(
                    pid = "", author = commentAuthor, avatar = commentAvatar,
                    time = commentTime, floor = "评论",
                    blocks = PostHtml.linkify(commentBlocks), attachments = emptyList(), rating = null,
                    isOp = false, authorUid = commentUid, authorLevel = ""
                )
            )
        }
        return ThreadPage(
            subject = subject, typeName = "日志", posts = posts,
            pages = emptyList(), pageNo = 1, pageCount = 1,
            forumUrl = null, lastEdit = "", poll = null
        )
    }

}
