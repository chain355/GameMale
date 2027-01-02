package com.gamemale.client

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/**
 * 首页：横向 Pager 五页（动漫、游戏、收藏、浏览记录、探索首页）。
 * 拉列表、写缓存仍由 Activity 做，因为一次响应可能改导航或改成帖子。
 */
class HomeViewModel : ViewModel() {
    /** 0 动漫，1 游戏，2 收藏，3 浏览记录，4 探索首页。Pager 停稳后才改。 */
    var homeTab by mutableIntStateOf(0)

    /** 需要把首页 Pager 滚到这一页时写入；界面只在序号变化时滚。 */
    var homeJump by mutableStateOf(-1)
    var homeJumpGen by mutableStateOf(0)
    /** 导航胶囊单击「关注」时递增，通知当前关注子列表回到顶部。 */
    var followTopSignal by mutableIntStateOf(0)

    var animePage by mutableStateOf<ForumPage?>(null)
    var gamePage by mutableStateOf<ForumPage?>(null)
    var animeUrl by mutableStateOf(ANIME_URL)
    var gameUrl by mutableStateOf(GAME_URL)

    /** 关注列表与当前选中的关注项。动漫/游戏是默认关注，仍走各自缓存。 */
    var follows by mutableStateOf<List<FollowStore.Entry>>(emptyList())
    var followIndex by mutableIntStateOf(0)
    /** 非动漫/游戏关注项的列表缓存与地址。 */
    var followPage by mutableStateOf<ForumPage?>(null)
    var followUrl by mutableStateOf("")
    /** 每个关注项各自的列表缓存（键是归一后的列表地址），横划时用来画邻页。 */
    var followPages by mutableStateOf<Map<String, ForumPage>>(emptyMap())

    /** 「全部关注」合并列表的排序规则：false 最新发布 / true 回复最多。 */
    var followAllByReply by mutableStateOf(false)

    /** 「全部关注」最近一次完整刷新后的合并列表；刷新期间保持不变，所有板块完成后再整体替换并落盘。 */
    var followAllPage by mutableStateOf<ForumPage?>(null)

    /** 冷启动后还没进过「和谐游戏」：第一次切过去要联网刷新。 */
    var gameFirstSwitchPending: Boolean = true

    /** 电脑版首页解析结果。探索页自己用，不写进动漫/游戏列表。 */
    var exploreHome by mutableStateOf<ExploreHome?>(null)
    /** 0 起对应帖子流；-1 是版块目录。 */
    var exploreFeed by mutableIntStateOf(0)
    /** 这次进程里是否已经打开过探索页。打开过就不再每次切过去都刷新。 */
    var exploreOpened: Boolean = false

    var history by mutableStateOf<List<HistoryStore.Entry>>(emptyList())
    var historySelectionCount by mutableStateOf(0)
    var historySelecting by mutableStateOf(false)

    var watchLater by mutableStateOf<List<WatchStore.Entry>>(emptyList())
    var watchSelectionCount by mutableStateOf(0)
    var watchSelecting by mutableStateOf(false)

    var readTids by mutableStateOf<Set<Long>>(emptySet())
    var dailyRewards by mutableStateOf<List<DailyMessage>>(emptyList())

    var homeWarmed: Boolean = false
    var homeAlt: Boolean = false

    fun requestTab(index: Int) {
        homeTab = index
        homeJump = index
        homeJumpGen++
    }

    /**
     * 只有回到首页顶层、并且地址对得上这个板块时，才把列表写回对应 tab。
     * 搜索结果和已经压进来的版块页不写首页。
     */
    fun absorbBoard(onHome: Boolean, url: String, page: ForumPage?) {
        if (!onHome || page == null || url.contains("search.php")) return
        // 按地址归位，而不是按当前 tab 归位：后台刷新可能在切页之后才回来，
        // 不能因为此刻停在另一个 tab 就把响应丢掉，更不能写进当前页。
        when {
            // 细分标签有自己的列表地址，不能写进板块槽位，否则切回板块会串数据。
            url.contains("typeid=") -> {
                followPage = page
                followUrl = url
                followPages = followPages + (url to page)
            }
            url.contains("fid=150") -> {
                animePage = page
                animeUrl = url
                followPages = followPages + (url to page)
            }
            url.contains("fid=152") -> {
                gamePage = page
                gameUrl = url
                gameFirstSwitchPending = false
                followPages = followPages + (url to page)
            }
            else -> {
                followPage = page
                followUrl = url
                followPages = followPages + (url to page)
            }
        }
    }

    fun boardOf(url: String): ForumPage? = when {
        // 细分标签必须使用标签自己的列表；以前按 fid 误命中基础板块，会把整个板块
        // 的帖子标成标签来源，冷启动刷新时表现为标题、来源、预览图对不上。
        url.contains("typeid=") -> if (url == followUrl) followPage else null
        url.contains("fid=150") -> animePage
        url.contains("fid=152") -> gamePage
        url == followUrl -> followPage
        else -> null
    }
}

/** 压栈进来的版块页。登录门槛和加载状态按页面地址记，不放在这里。 */
class ForumViewModel : ViewModel() {
    var forums by mutableStateOf<List<ForumItem>>(emptyList())
    var forumPage by mutableStateOf<ForumPage?>(null)

    var loadedForumUrl: String? = null
    var loadedForumTitle: String = ""
}

/** 帖子页：正文、回复、评分、看图。WebView 仍留在 Activity。 */
class ThreadViewModel : ViewModel() {
    var threadPage by mutableStateOf<ThreadPage?>(null)
    /** 栈里每一篇帖子各自的正文。预测性返回要同时画出上一篇，不能只留当前这一份。 */
    var shownThreads by mutableStateOf<Map<String, ThreadPage>>(emptyMap())
    var replyOpen by mutableStateOf(false)
    var rateOpen by mutableStateOf(false)
    var rateFields by mutableStateOf<List<Triple<String, String, String>>>(emptyList())
    var imageUrl by mutableStateOf<String?>(null)
    /** 首页/版块列表点预览图时，查看器里可左右滑动的这一组图；帖子页为空时用正文图集。 */
    var imageGroup by mutableStateOf<List<String>>(emptyList())
    var openThreadTid by mutableStateOf<String?>(null)

    var loadedThreadUrl: String? = null
    /** 当前等待的新页码 key；翻页期间在旧页上给出 COUI 加载弹窗，响应回来后按 key 清理。 */
    var pagingKey by mutableStateOf<String?>(null)
    /** 手动刷新正文的加载令牌，避免旧请求清掉新请求的加载提示。 */
    var refreshKey by mutableStateOf<String?>(null)
    var rateFormDef: FormDef? = null
    var rateReasonName: String? = null
    var rateSourceHtml: String? = null
    var ratePid: String? = null
    /** 进行中的回复和评分。按帖子各自保留，离开页面也不清掉。 */
    var postTasks by mutableStateOf<List<PostTask>>(emptyList())
}

/** 回复、评分要分几步才知道结果。步骤和需要处理的结果都留在对应帖子的横幅里。 */
enum class StepMark { Pending, Running, Done, Warn, Failed }

enum class FlowAction { Dismiss, Edit, EditPrevious, RetryReply, RecheckReply, RetryRate, Login }

data class FlowStep(val title: String, val mark: StepMark, val detail: String = "")

data class FlowResult(
    val title: String,
    val message: String,
    val mark: StepMark,
    val primary: String,
    val action: FlowAction,
    val secondary: String? = null,
    val secondaryAction: FlowAction = FlowAction.Dismiss,
    val tertiary: String? = null,
    val tertiaryAction: FlowAction = FlowAction.Dismiss,
    /** 排在主按钮右侧，样式仍是次要按钮。 */
    val trailing: String? = null,
    val trailingAction: FlowAction = FlowAction.Dismiss
)

data class TaskFlow(
    val steps: List<FlowStep>,
    val result: FlowResult? = null,
    /** 读取评分项这类还没真正提交的步骤，允许直接关掉。 */
    val cancelable: Boolean = false
) {
    val locked: Boolean get() = result == null && !cancelable

    fun runningDetail(detail: String): TaskFlow {
        val i = steps.indexOfFirst { it.mark == StepMark.Running }
        if (i < 0) return this
        val next = steps.toMutableList()
        next[i] = next[i].copy(detail = detail)
        return copy(steps = next)
    }

    fun finishRunning(mark: StepMark, detail: String): TaskFlow {
        val i = steps.indexOfFirst { it.mark == StepMark.Running }
        if (i < 0) return this
        val next = steps.toMutableList()
        next[i] = next[i].copy(mark = mark, detail = detail)
        return copy(steps = next)
    }

    fun startNext(detail: String): TaskFlow {
        val i = steps.indexOfFirst { it.mark == StepMark.Pending }
        if (i < 0) return this
        val next = steps.toMutableList()
        next[i] = next[i].copy(mark = StepMark.Running, detail = detail)
        return copy(steps = next)
    }

    fun withResult(result: FlowResult): TaskFlow = copy(result = result, cancelable = true)
}

enum class PostTaskKind { Reply, Rate }

/**
 * 绑定到某一篇帖子的回复或评分。
 * 翻页、返回、打开别的帖子都不取消；横幅被滑走时只是先收起。
 */
data class PostTask(
    val id: String,
    val tid: String,
    val url: String,
    val title: String,
    val kind: PostTaskKind,
    val flow: TaskFlow,
    val body: String = "",
    val pid: String? = null,
    val pageCount: Int = 1,
    val lastPageUrl: String? = null,
    val rewardTime: String = "",
    val siteNote: String = "",
    val gen: Int = 0,
    /** 进行中被滑走。出现需要点按钮的结果时会重新显示。 */
    val hidden: Boolean = false
) {
    fun withFlow(flow: TaskFlow): PostTask = copy(
        flow = flow,
        hidden = if (flow.result != null) false else hidden
    )
}

fun replyTaskId(tid: String) = "reply:$tid"

fun rateTaskId(tid: String) = "rate:$tid"

/** 传给界面的回复/评分横幅状态，收成一份，避免把组合函数撑得过大。 */
data class PostTaskUi(
    val tasks: List<PostTask> = emptyList(),
    val replyBusy: Set<String> = emptySet(),
    val rateBusy: Set<String> = emptySet(),
    val replyCaption: String = "",
    val rateCaption: String = ""
)

/**
 * 某一个页面自己的加载状态。键是 [pageKey]，不是「首页 / 版块 / 帖子」这种类别。
 * 搜索列表、某一页版块、某一页帖子各记各的，后打开的页面不会把前面的转圈或报错盖掉。
 */
data class PageUi(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val needLogin: Boolean = false,
    val needUpgrade: Boolean = false,
)

/** 同一屏的稳定身份：帖子算 tid+页码，版块算 fid+页码+分类，搜索算关键词+页码。装饰参数不算。 */
fun pageKey(raw: String): String {
    if (raw.contains("search.php")) {
        val mod = Regex("[?&]mod=([^&]*)").find(raw)?.groupValues?.get(1) ?: "forum"
        val q = Regex("[?&](?:srchtxt|kw)=([^&]*)").find(raw)?.groupValues?.get(1) ?: ""
        val sid = Regex("[?&]searchid=(\\d+)").find(raw)?.groupValues?.get(1) ?: ""
        val page = Regex("[?&]page=(\\d+)").find(raw)?.groupValues?.get(1) ?: "1"
        return "search:$mod:$q:$sid:$page"
    }
    val tid = Site.threadTidOf(raw)
    if (tid != null) {
        val page = Regex("thread-\\d+-(\\d+)").find(raw)?.groupValues?.get(1)
            ?: Regex("[?&]page=(\\d+)").find(raw)?.groupValues?.get(1)
            ?: "1"
        return "thread:$tid:$page"
    }
    val fid = Regex("[?&]fid=(\\d+)").find(raw)?.groupValues?.get(1)
    if (fid != null) {
        val page = Regex("[?&]page=(\\d+)").find(raw)?.groupValues?.get(1) ?: "1"
        val type = Regex("[?&]typeid=(\\d+)").find(raw)?.groupValues?.get(1) ?: ""
        return "forum:$fid:$page:$type"
    }
    return raw
}

/** 搜索页自己的历史。结果列表写在 ForumViewModel。 */
class SearchViewModel : ViewModel() {
    var searchOpen by mutableStateOf(false)
    var searchHistory by mutableStateOf<List<String>>(emptyList())
}

/** 全站搜索范围：界面直接读，避免再往已经很大的首页组合函数里塞参数。 */
object SearchModeStore {
    var mod by mutableStateOf(SearchKind.Forum.mod)
        private set

    fun load(raw: String?) {
        mod = SearchKind.fromPref(raw).mod
    }

    fun set(raw: String) {
        mod = SearchKind.fromMod(raw).mod
    }

    fun set(ctx: android.content.Context, raw: String) {
        set(raw)
        ctx.getSharedPreferences("gm", android.content.Context.MODE_PRIVATE)
            .edit().putString("searchMode", mod).apply()
    }
}

/** 设置页：主题、字号、缓存额度、屏蔽词、更新说明。 */
class SettingsViewModel : ViewModel() {
    var darkMode by mutableStateOf(false)
    /** 0 跟随系统 / 1 深色 / 2 浅色 */
    var themeMode by mutableStateOf(0)
    var fontScale by mutableStateOf(1f)
    /** 每日首次启动自动签到 / 自动抽卡 / 自动打招呼 / 自动表态日志，由设置页开关控制。 */
    var autoSignEnabled by mutableStateOf(false)
    var autoAwardEnabled by mutableStateOf(false)
    var autoSpaceEnabled by mutableStateOf(false)
    var autoPokeEnabled by mutableStateOf(false)
    var autoStanceEnabled by mutableStateOf(false)
    var autoExchangeEnabled by mutableStateOf(false)
    var exchangePasswordSet by mutableStateOf(false)
    /** 当前账号已保存的密码明文，只在设置页内存里保留，用于“显示密码” */
    var exchangePasswordValue by mutableStateOf("")
    /** 刚切换到的账号还没有自己的密码，设置项右侧点红点 */
    var exchangeNeedsPassword by mutableStateOf(false)
    /** 深色下保持高对比（接近纯黑底）；关闭后改用 Material 深灰中性色阶 */
    var highContrast by mutableStateOf(true)
    /** 磨砂采样开关。关闭后退回半透明纯色。 */
    var blurBg by mutableStateOf(true)
    /** 底栏纯图标模式：隐藏标签，仅保留 26.dp 图标与无障碍标题。 */
    var navIconOnly by mutableStateOf(false)
    /** 帖子详情页左右横滑切换上下帖，默认关闭。 */
    var threadSwipeEnabled by mutableStateOf(false)
    /** 帖子正文标准模式：统一字号、行距、段距与左对齐。 */
    var postStandardMode by mutableStateOf(false)
    var cacheMb by mutableStateOf(300)
    var cacheBytes by mutableStateOf(0L)
    var cacheCount by mutableStateOf(0)
    var cachePageBytes by mutableLongStateOf(0L)
    var cacheImageBytes by mutableLongStateOf(0L)
    var cacheHistoryBytes by mutableLongStateOf(0L)
    var cacheAttachBytes by mutableLongStateOf(0L)
    var blockedWords by mutableStateOf<List<String>>(emptyList())
    var watchWords by mutableStateOf<List<String>>(emptyList())
    var blockedUsers by mutableStateOf<List<BlockedUser>>(emptyList())
    var contentPrefOpen by mutableStateOf(false)
    var contentPrefKind by mutableStateOf(0)
    var changelogOpen by mutableStateOf(false)
    var featuresOpen by mutableStateOf(false)
    var upgradeReleases by mutableStateOf<List<Changelog.Release>>(emptyList())
    var firstRunNotice by mutableStateOf(false)
}

/** 附件管理页，以及帖子里的下载进度、购买和文本预览。 */
class AttachmentViewModel : ViewModel() {
    var attachments by mutableStateOf<List<AttachmentStore.Entry>>(emptyList())
    var attachSelecting by mutableStateOf(false)
    var attachSelectionCount by mutableStateOf(0)
    var attachLoads by mutableStateOf<Map<String, AttachLoad>>(emptyMap())
    var attachTexts by mutableStateOf<Map<String, String>>(emptyMap())
    var attachFocus by mutableStateOf<String?>(null)
    var fileTextOpen by mutableStateOf(false)
    var fileTextTitle by mutableStateOf("")
    var fileTextBody by mutableStateOf("")
    var attachConfirm by mutableStateOf<AttachItem?>(null)
    var attachPayAt by mutableStateOf<AttachItem?>(null)
    var attachPayInfo by mutableStateOf<AttachPay?>(null)
    var attachPayName by mutableStateOf("")
    var attachPayBusy by mutableStateOf(false)
}

/** 账号、登录和验证。WebView 实例留在 Activity，避免跟页面一起泄漏。 */
class AccountViewModel : ViewModel() {
    var loginName by mutableStateOf<String?>(null)
    var loggedIn by mutableStateOf(false)
    var avatarUrl by mutableStateOf<String?>(null)
    var accounts by mutableStateOf<List<Accounts.Acc>>(emptyList())
    var currentAccountId by mutableStateOf<String?>(null)
    var accountsOpen by mutableStateOf(false)
    var pendingCookie: String? = null
    var addMode: Boolean = false
    var loginPage by mutableStateOf(false)
    var loginUi by mutableStateOf(LoginUiModel())
    /** 登录检测到 Cookie 后询问是否返回首页（COUI 确认弹窗）。 */
    var loginAskReturn by mutableStateOf(false)
    /** 登录失效且不在任务流中时的兜底 COUI 多操作弹窗。 */
    var loginExpiredAsk by mutableStateOf(false)
    var loginPrompted: Boolean = false
    var verifyPage by mutableStateOf(false)
    var verifyTarget: String? = null
}

/** 个人主页：概览、主题/日志/相册列表与相册详情，供「我」页和他人主页共用。 */
class ProfileViewModel : ViewModel() {
    var uid by mutableStateOf("")
    var displayName by mutableStateOf("")
    var overview by mutableStateOf<ProfileOverview?>(null)
    var threads by mutableStateOf<ForumPage?>(null)
    var blogs by mutableStateOf<List<ProfileBlog>>(emptyList())
    var albums by mutableStateOf<List<ProfileAlbum>>(emptyList())
    var loading by mutableStateOf(false)
    /** 本次进程是否已真正联网加载过当前个人主页，区分「只铺了本地快照」。 */
    var networkLoaded by mutableStateOf(false)
    /** 「我」页本次冷启动已为哪个账号触发过首次自动刷新。 */
    var selfAutoRefreshedUid: String? = null
    /** 已有个人主页内容时的下拉刷新状态，和首次加载区分开。 */
    var refreshing by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    // 日志详情：复用帖子详情的 ThreadPage 数据结构与渲染。
    var blogUrl by mutableStateOf("")
    var blogPage by mutableStateOf<ThreadPage?>(null)
    var blogLoading by mutableStateOf(false)
    var blogError by mutableStateOf<String?>(null)
    var blogGen: Int = 0
    var blogRefreshing by mutableStateOf(false)
    var albumOpen by mutableStateOf<ProfileAlbum?>(null)
    var albumPhotos by mutableStateOf<List<String>>(emptyList())
    var albumNotice by mutableStateOf("")
    var albumNoticeHtml by mutableStateOf("")
    var albumLoading by mutableStateOf(false)
    /** 个人主页顶栏搜索框的展开状态与关键词，由页面右下角搜索 FAB 打开。 */
    var searchOpen by mutableStateOf(false)
    var searchQuery by mutableStateOf("")
    /** 导航胶囊单击「我」时递增，通知个人主页当前内容列表回到顶部。 */
    var scrollTopSignal by mutableIntStateOf(0)
    /** 「我」页当前 ChipTab：0 收藏、1 浏览记录、2 主题、3 日志、4 照片。 */
    var selfTab by mutableIntStateOf(0)
    var gen: Int = 0
    var albumGen: Int = 0

    fun openSearch() { searchOpen = true }
    fun closeSearch() { searchOpen = false; searchQuery = "" }
}
