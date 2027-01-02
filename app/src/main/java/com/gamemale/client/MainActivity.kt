package com.gamemale.client

import android.app.Dialog
import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import android.os.Build
import android.content.ContentValues
import android.provider.MediaStore
import android.webkit.CookieManager
import android.widget.Toast
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.itos.coui.theme.LocalCouiDarkTheme

/** 设置/内容偏好/更新日志等浮层状态与回调的聚合，用于给巨型 AppUi 调用瘦身。 */
data class OverlayDeps(
    val blockedWords: List<String>,
    val watchWords: List<String>,
    val readTids: Set<Long>,
    val contentPrefOpen: Boolean,
    val contentPrefKind: Int,
    val contentPrefItems: List<String>,
    val onOpenContentPref: (Int) -> Unit,
    val onCloseContentPref: () -> Unit,
    val onAddContentPref: (List<String>) -> Unit,
    val onDeleteContentPref: (String) -> Unit,
    val changelogOpen: Boolean,
    val onOpenChangelog: () -> Unit,
    val onCloseChangelog: () -> Unit,
    val featuresOpen: Boolean,
    val onOpenFeatures: () -> Unit,
    val onCloseFeatures: () -> Unit,
    val upgradeReleases: List<Changelog.Release>,
    val onDismissUpgradeLog: () -> Unit,
    val firstRunNotice: Boolean,
    val onDismissFirstRunNotice: () -> Unit,
    val appVersion: String,
    val followTopSignal: Int = 0,
    val onFollowScrollTop: () -> Unit = {},
    /** 底栏是否使用 COUI 17.0.2 的纯图标模式。 */
    val navIconOnly: Boolean = false,
    val onSetNavIconOnly: (Boolean) -> Unit = {},
    /** 帖子详情页左右横滑切换上下帖，默认关闭。 */
    val threadSwipeEnabled: Boolean = false,
    val onSetThreadSwipeEnabled: (Boolean) -> Unit = {},
    /** 帖子翻页 / 手动刷新时覆盖在当前页上的 COUI 加载弹窗文案。 */
    val threadLoadingMessage: String? = null,
    val update: UpdateDeps = UpdateDeps(),
    val profile: ProfileDeps = ProfileDeps(),
    val points: PointsDeps = PointsDeps(),
    val medals: MedalDeps = MedalDeps(),
    val messages: MessageDeps = MessageDeps(),
    val scene: ScenePageDeps = ScenePageDeps(),
    val swipe: ThreadSwipeDeps = ThreadSwipeDeps(),
    /** 列表/帖子详情标签点击：传入目标版块或细分标签地址与标题。 */
    val onOpenTag: (String, String) -> Unit = { _, _ -> },
    /** 板块详情页搜索本板块帖子（关键词, fid）。 */
    val onBoardSearch: (String, String) -> Unit = { _, _ -> }
)

/** 「我的积分」页状态与回调。 */
data class PointsDeps(
    val state: PointsState = PointsState(),
    val onRetry: () -> Unit = {},
    val onQuery: (CreditFilter) -> Unit = {},
    val onPage: (Int) -> Unit = {},
    val onOpenThread: (String, String) -> Unit = { _, _ -> }
)

/** 勋章商城 / 我的勋章页状态与回调。 */
data class MedalDeps(
    val state: MedalUiState = MedalUiState(),
    val onRetryShop: () -> Unit = {},
    val onRetryMine: () -> Unit = {},
    val onRefreshCache: () -> Unit = {},
    val onSelectCategory: (String) -> Unit = {},
    val onQuery: (String) -> Unit = {},
    val onOpenShopMedal: (ShopMedal) -> Unit = {},
    val onOpenOwnedMedal: (OwnedMedal) -> Unit = {},
    val onCloseDetail: () -> Unit = {},
    val onOpenMuseum: (String, String) -> Unit = { _, _ -> },
    val onBuy: (ShopMedal) -> Unit = {},
    val onSearchMuseum: (String) -> Unit = {},
    val onPickMuseumHit: (String, MuseumMedal) -> Unit = { _, _ -> }
)

/** 「消息」页与私信详情页状态和回调。 */
data class MessageDeps(
    val state: MessagesState = MessagesState(),
    val onSelectLeaf: (Int, Int) -> Unit = { _, _ -> },
    val onRetry: (Int, Int) -> Unit = { _, _ -> },
    val onRefresh: (Int, Int) -> Unit = { _, _ -> },
    val onPage: (Int, Int, Int) -> Unit = { _, _, _ -> },
    val onOpenEntry: (MessageEntry) -> Unit = {},
    val onMarkRead: (String) -> Unit = {},
    val onOpenUrl: (String) -> Unit = {},
    val onOpenProfile: (String, String) -> Unit = { _, _ -> },
    val onOpenThread: (String, String) -> Unit = { _, _ -> },
    val onRetryDetail: (String) -> Unit = {},
    val onLogin: () -> Unit = {},
    val onSendMessage: (String) -> Unit = {},
    val onNoticeAction: (MessageEntry, String) -> Unit = { _, _ -> },
    val onConfirmNoticeAction: (Map<String, String>, Map<String, String>) -> Unit = { _, _ -> },
    val onDismissNoticeAction: () -> Unit = {},
)

/** 页面顶栏/菜单用到的回调，避免 AppUi 再把这些参数传进 SceneHost。 */
data class ScenePageDeps(
    val onLogin: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onCopyLink: () -> Unit = {},
    val onOpenBrowser: () -> Unit = {},
    val onRefreshThread: () -> Unit = {},
    val onToggleWatch: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onImage: (String) -> Unit = {},
    val onExternal: (String) -> Unit = {},
    val onFollowSelect: (Int) -> Unit = {},
    val onAvatar: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onToggleDark: () -> Unit = {},
    val onDump: () -> Unit = {},
    val onMarkAllMessagesRead: () -> Unit = {},
    val onDeleteSearchHistory: (String) -> Unit = {},
    val threadOf: (String) -> ThreadPage? = { null }
)

/** 帖子详情左右滑动切上一帖/下一帖。 */
data class ThreadSwipeDeps(
    val enabled: Boolean = false,
    val currentKey: String = "",
    val hasPrev: Boolean = false,
    val hasNext: Boolean = false,
    val prevUrl: String = "",
    val prevTitle: String = "",
    val nextUrl: String = "",
    val nextTitle: String = "",
    val onPreview: (Int) -> Unit = {},
    val onPrev: () -> Boolean = { false },
    val onNext: () -> Boolean = { false }
)

/** 个人主页与屏蔽用户状态/回调聚合，避免给 AppUi 调用增加过多参数。 */
data class ProfileDeps(
    val vm: ProfileViewModel? = null,
    val blockedUsers: List<BlockedUser> = emptyList(),
    val followed: Boolean = false,
    val blocked: Boolean = false,
    val onOpenProfile: (String, String) -> Unit = { _, _ -> },
    val onEnsureMyProfile: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onCopyLink: () -> Unit = {},
    val onOpenBrowser: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onScrollTop: () -> Unit = {},
    val onToggleFollow: () -> Unit = {},
    val onToggleBlock: () -> Unit = {},
    val onUnblockUser: (String, String) -> Unit = { _, _ -> },
    val onAlbum: (ProfileAlbum) -> Unit = {},
    val onCloseAlbum: () -> Unit = {},
    val onOpenBlog: (ProfileBlog) -> Unit = {},
    val onLocalSearch: (String, Boolean) -> Unit = { _, _ -> },
    val onOpenPoints: () -> Unit = {},
    val onOpenMedalShop: () -> Unit = {},
    val onOpenMyMedals: () -> Unit = {},
    val onOpenMessages: () -> Unit = {},
    val onOpenMessage: (String, String) -> Unit = { _, _ -> },
    val messageHasNew: Boolean = false
)

/** 设置 - 关于里的手动检查更新状态与回调。 */
data class UpdateDeps(
    val status: UpdateCheckState = UpdateCheckState.Idle,
    val errorText: String? = null,
    val release: UpdateChecker.Release? = null,
    val dialogOpen: Boolean = false,
    val downloading: Boolean = false,
    val progress: Int = 0,
    val onCheck: () -> Unit = {},
    val onUpdateNow: () -> Unit = {},
    val onIgnoreVersion: () -> Unit = {},
    val onDismissDialog: () -> Unit = {}
)

class MainActivity : ComponentActivity() {

    private val main = Handler(Looper.getMainLooper())

    /** 数据备份导出/导入：都走系统文件选择器，不额外申请存储权限。 */
    private val exportDataLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument(DataBackup.MIME)
    ) { uri -> if (uri != null) runExportData(uri) }
    private val importDataLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) runImportData(uri) }
    private val exportCrashLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val text = crashExportText ?: return@registerForActivityResult
        val ok = runCatching {
            contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
        }.isSuccess
        toast(if (ok) "闪退日志已导出" else "导出失败，可以改用分享")
    }
    private lateinit var fetcher: Fetcher
    private lateinit var browserHost: FrameLayout

    private lateinit var routes: AppNavigation

    private val homeVm: HomeViewModel by viewModels()
    private val forumVm: ForumViewModel by viewModels()
    private val threadVm: ThreadViewModel by viewModels()
    private val searchVm: SearchViewModel by viewModels()
    private val settingsVm: SettingsViewModel by viewModels()
    private val attachVm: AttachmentViewModel by viewModels()
    private val accountVm: AccountViewModel by viewModels()
    private val profileVm: ProfileViewModel by viewModels()

    private var homeTab: Int
        get() = homeVm.homeTab
        set(value) { homeVm.homeTab = value }
    private var homeJump: Int
        get() = homeVm.homeJump
        set(value) { homeVm.homeJump = value }
    private var homeJumpGen: Int
        get() = homeVm.homeJumpGen
        set(value) { homeVm.homeJumpGen = value }

    private fun onHomeBoard(): Boolean = routes.top == AppRoute.Home && homeTab <= 1

    private fun requestHomeTab(index: Int) = homeVm.requestTab(index)

    private fun forumSurface(): Boolean = onHomeBoard() || routes.top is AppRoute.Forum

    private fun forumUrl(): String? = when (val r = routes.top) {
        // 关注页的实际地址跟着当前关注项走。写死 animeUrl/gameUrl 会让
        // 「关注 - 和谐游戏」下拉刷新去刷动漫列表，看起来就是刷不动。
        AppRoute.Home -> if (homeTab == FOLLOW_TAB) currentFollowUrl() else null
        is AppRoute.Forum -> r.url
        else -> null
    }

    private fun forumTitle(): String = when (val r = routes.top) {
        AppRoute.Home -> if (homeTab == FOLLOW_TAB) currentFollowTitle() else ""
        is AppRoute.Forum -> r.title
        else -> ""
    }

    /** 首页两个版块只改自己的地址；已经压进来的版块替换栈顶，不再多一层。 */
    private fun retargetForum(url: String, title: String, arrival: NavArrival = NavArrival.Enter) {
        val top = routes.top
        when (top) {
            AppRoute.Home -> when (homeTab) {
                0 -> animeUrl = url
                1 -> gameUrl = url
                else -> routes.push(AppRoute.Forum(url, title))
            }
            is AppRoute.Forum -> {
                // 同板块切标签/排序：沿用原来的板块名与 logo（logo 不随标签刷新而丢），
                // 只有真正换到另一个板块时才用新页面的标题。
                val same = boardFidOf(top.url) != null && boardFidOf(top.url) == boardFidOf(url)
                routes.replaceTop(
                    AppRoute.Forum(
                        url,
                        if (same && top.title.isNotBlank()) top.title else title,
                        if (same) top.icon else ""
                    ),
                    arrival
                )
            }
            else -> routes.push(AppRoute.Forum(url, title))
        }
    }

    /** 根页面打开帖子是压栈；已经在版块或帖子上则替换栈顶。 */
    private fun showAsThread(url: String, title: String, arrival: NavArrival = NavArrival.Enter) {
        when (val top = routes.top) {
            is AppRoute.Thread ->
                routes.replaceTop(AppRoute.Thread(url, title.ifBlank { top.title }), arrival)
            is AppRoute.Forum -> routes.replaceTop(AppRoute.Thread(url, title), arrival)
            else -> routes.push(AppRoute.Thread(url, title))
        }
    }
    private var forums: List<ForumItem>
        get() = forumVm.forums
        set(value) { forumVm.forums = value }
    private var forumPage: ForumPage?
        get() = forumVm.forumPage
        set(value) { forumVm.forumPage = value }
    private var animePage: ForumPage?
        get() = homeVm.animePage
        set(value) { homeVm.animePage = value }
    private var gamePage: ForumPage?
        get() = homeVm.gamePage
        set(value) { homeVm.gamePage = value }
    private var animeUrl: String
        get() = homeVm.animeUrl
        set(value) { homeVm.animeUrl = value }
    private var gameUrl: String
        get() = homeVm.gameUrl
        set(value) { homeVm.gameUrl = value }
    private var gameFirstSwitchPending: Boolean
        get() = homeVm.gameFirstSwitchPending
        set(value) { homeVm.gameFirstSwitchPending = value }
    private var follows: List<FollowStore.Entry>
        get() = homeVm.follows
        set(value) { homeVm.follows = value }
    private var followIndex: Int
        get() = homeVm.followIndex
        set(value) { homeVm.followIndex = value }
    private var followPage: ForumPage?
        get() = homeVm.followPage
        set(value) { homeVm.followPage = value }
    private var followUrl: String
        get() = homeVm.followUrl
        set(value) { homeVm.followUrl = value }
    private var exploreHome: ExploreHome?
        get() = homeVm.exploreHome
        set(value) { homeVm.exploreHome = value }
    private var exploreFeed: Int
        get() = homeVm.exploreFeed
        set(value) { homeVm.exploreFeed = value }
    private var exploreOpened: Boolean
        get() = homeVm.exploreOpened
        set(value) { homeVm.exploreOpened = value }
    private var threadPage: ThreadPage?
        get() = threadVm.threadPage
        set(value) { threadVm.threadPage = value }
    private var postFocus: String?
        get() = ThreadJump.postFocus
        set(value) { ThreadJump.postFocus = value }
    private var pendingFindPid: String? = null
    private var pendingFindTid: String? = null
    private var pendingFindPostUrl: String? = null
    private var findPostLoading = false

    /** 记下这篇帖子的正文，返回时底下那一页仍能画出它，而不是当前这篇。 */
    private fun keepShown(url: String, page: ThreadPage) {
        val key = pageKey(url)
        val cur = threadVm.shownThreads
        if (cur[key] === page) return
        val next = LinkedHashMap(cur)
        next.remove(key)
        next[key] = page
        while (next.size > 8) {
            val oldest = next.keys.firstOrNull() ?: break
            if (oldest == key) break
            next.remove(oldest)
        }
        threadVm.shownThreads = next
    }

    private fun showThread(url: String, page: ThreadPage) {
        keepShown(url, page)
        rememberUserLevels(page)
        threadPage = page
        loadedThreadUrl = url
        maybeFocusFindPost(page)
    }

    /** 缓存帖子详情里解析到的作者等级，并按 UID 回填个人主页与已加载日志。 */
    private fun rememberUserLevels(page: ThreadPage) {
        var profileChanged = false
        for (p in page.posts) {
            val lv = p.authorLevel.trim()
            if (p.authorUid.isBlank() || lv.isBlank()) continue
            UserLevelStore.put(p.authorUid, lv)
            if (p.authorUid == profileVm.uid) {
                val cur = profileVm.overview
                if (cur != null && cur.level != lv) {
                    profileVm.overview = cur.copy(level = lv)
                    profileChanged = true
                }
                patchProfileBlogLevel(p.authorUid, lv)
            }
        }
        val uid = profileVm.uid
        val lv = UserLevelStore.get(uid).ifBlank {
            profileVm.overview?.level.orEmpty()
        }
        if (uid.isNotBlank() && lv.isNotBlank()) {
            UserLevelStore.put(uid, lv)
            patchProfileBlogLevel(uid, lv)
        }
        if (profileChanged) saveProfileSnapshot(uid)
    }

    private val profileLevelProbes = HashSet<String>()

    /** 个人主页源码不提供等级时，借该用户第一篇主题的帖子详情解析等级并缓存。 */
    private fun maybeProbeProfileLevel(uid: String) {
        if (uid.isBlank() || profileVm.uid != uid) return
        if (!profileVm.overview?.level.isNullOrBlank() || UserLevelStore.get(uid).isNotBlank()) return
        val first = profileVm.threads?.threads?.firstOrNull() ?: return
        val tid = first.tid.takeIf { it.isNotEmpty() && it.all(Char::isDigit) } ?: tidOf(first.url) ?: return
        if (profileLevelProbes.size > 120) profileLevelProbes.clear()
        if (!profileLevelProbes.add(uid)) return
        val pageUrl = "https://www.gamemale.com/thread-$tid-1-1.html"
        Diag.log("profile", "level probe uid=$uid tid=$tid")
        HttpFetch.get(pageUrl) { r ->
            r.onSuccess { html ->
                bgParse({ Site.parseThread(html) }) { pr ->
                    val lv = pr.getOrNull()?.posts
                        ?.firstOrNull { it.authorUid == uid && it.authorLevel.isNotBlank() }
                        ?.authorLevel.orEmpty()
                    if (lv.isBlank()) return@bgParse
                    UserLevelStore.put(uid, lv)
                    if (profileVm.uid == uid && profileVm.overview?.level.isNullOrBlank()) {
                        profileVm.overview = profileVm.overview?.copy(level = lv)
                        patchProfileBlogLevel(uid, lv)
                        saveProfileSnapshot(uid)
                    }
                }
            }.onFailure {
                profileLevelProbes.remove(uid)
            }
        }
    }

    private fun patchProfileBlogLevel(uid: String, level: String) {
        if (uid.isBlank() || level.isBlank()) return
        val blog = profileVm.blogPage ?: return
        if (!blog.posts.any { it.authorUid == uid && it.authorLevel != level }) return
        profileVm.blogPage = blog.copy(posts = blog.posts.map { p ->
            if (p.authorUid == uid) p.copy(authorLevel = level) else p
        })
    }

    private fun fillKnownLevels(page: ThreadPage): ThreadPage {
        return page.copy(posts = page.posts.map { p ->
            if (p.authorLevel.isNotBlank()) {
                UserLevelStore.put(p.authorUid, p.authorLevel)
                p
            } else {
                val lv = UserLevelStore.get(p.authorUid).ifBlank {
                    profileVm.overview?.takeIf { it.uid == p.authorUid }?.level.orEmpty()
                }
                if (lv.isNotBlank()) {
                    UserLevelStore.put(p.authorUid, lv)
                    p.copy(authorLevel = lv)
                } else p
            }
        })
    }

    private fun threadFor(url: String): ThreadPage? = threadVm.shownThreads[pageKey(url)]

    /**
     * 每个页面地址一份加载状态。
     * 搜索列表、某一页版块、某一页帖子各记各的，后打开的页面不会把前面的转圈或报错盖掉。
     */
    private var pageUi by mutableStateOf<Map<String, PageUi>>(emptyMap())
    private var darkMode: Boolean
        get() = settingsVm.darkMode
        set(value) { settingsVm.darkMode = value }
    private var lastHtml: String = ""
    private var busy by mutableStateOf(false)
    /** 「标题选词助筛帖」弹窗：打开时冻结当前标题，避免后台刷新把词块换掉。 */
    private var titlePickOpen by mutableStateOf(false)
    private var titlePickTitle by mutableStateOf("")
    private var replyOpen: Boolean
        get() = threadVm.replyOpen
        set(value) { threadVm.replyOpen = value }
    private var rateOpen: Boolean
        get() = threadVm.rateOpen
        set(value) { threadVm.rateOpen = value }
    private var rateFields: List<Triple<String, String, String>>
        get() = threadVm.rateFields
        set(value) { threadVm.rateFields = value }
    private var postTasks: List<PostTask>
        get() = threadVm.postTasks
        set(value) { threadVm.postTasks = value }

    /** 表单和页面快照不放进横幅状态，避免每次进度更新都拷贝整页 HTML。 */
    private class TaskBag {
        var html: String = ""
        var editForm: FormDef? = null
        var rateForm: FormDef? = null
        var rateReasonName: String? = null
        var rateFields: List<Triple<String, String, String>> = emptyList()
        var rateSourceHtml: String? = null
        var ownReplyGen: Int = 0
    }

    private val taskBags = HashMap<String, TaskBag>()

    private data class ComposerBind(
        val tid: String,
        val url: String,
        val title: String,
        val pid: String? = null
    )

    /** 当前输入栏要提交到的帖子。人可以已经离开这篇帖。 */
    private var replyBind: ComposerBind? = null
    private var rateBind: ComposerBind? = null
    /** 回复正文按 tid 暂存，评分理由按 tid+pid。只在内存里，离开该帖才清。 */
    private val replyDrafts = HashMap<String, String>()
    private val rateDrafts = HashMap<String, String>()
    private var skipReplySave = false
    private var skipRateSave = false
    private var replyComposerKey by mutableStateOf(0)
    private var editingReply by mutableStateOf(false)
    private var replyPrefill = ""
    private var editForm: FormDef? = null
    private var loginName: String?
        get() = accountVm.loginName
        set(value) { accountVm.loginName = value }
    private var loggedIn: Boolean
        get() = accountVm.loggedIn
        set(value) { accountVm.loggedIn = value }
    private var avatarUrl: String?
        get() = accountVm.avatarUrl
        set(value) { accountVm.avatarUrl = value }
    private var imageUrl: String?
        get() = threadVm.imageUrl
        set(value) { threadVm.imageUrl = value }
    private var imageGroup: List<String>
        get() = threadVm.imageGroup
        set(value) { threadVm.imageGroup = value }
    private lateinit var cache: ThreadCache
    private var updateStatus by mutableStateOf(UpdateCheckState.Idle)
    private var updateError: String? by mutableStateOf(null)
    private var updateRelease by mutableStateOf<UpdateChecker.Release?>(null)
    private var updateDialogOpen by mutableStateOf(false)
    private var updateDownloading by mutableStateOf(false)
    private var updateProgress by mutableStateOf(0)
    private var pendingInstallApk: File? = null
    private val updatePool = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "gm-update").apply { isDaemon = true }
    }
    /** 调整存储上限时的后台清理状态；为 true 时由原生 LoadingDialog 展示加载动画。 */
    private var pointsState by mutableStateOf(PointsState())
    private var messagesState by mutableStateOf(MessagesState())
    private var messagesReadLoaded = false
    private var lastMessageCheckAt = 0L
    private val messageLoadCooldown = HashMap<String, Long>()
    private var pointsSummaryGen = 0
    private var pointsLogGen = 0
    private var medalState by mutableStateOf(MedalUiState())
    private var medalCacheGen = 0
    private var myMedalGen = 0
    private var medalMuseumGen = 0
    /** 当前打开帖子时的来源列表，用于详情页左右横滑切换上一帖/下一帖。 */
    private var threadSwipeList by mutableStateOf<List<ThreadItem>>(emptyList())
    private var threadSwipeTid by mutableStateOf("")
    private var cacheLimitBusy by mutableStateOf(false)
    private var cacheAutoTrimQueued = false
    private val cacheMaintPool = java.util.concurrent.Executors.newSingleThreadExecutor()
    private var themeMode: Int
        get() = settingsVm.themeMode
        set(value) { settingsVm.themeMode = value }
    private var fontScale: Float
        get() = settingsVm.fontScale
        set(value) { settingsVm.fontScale = value }
    private var navIconOnly: Boolean
        get() = settingsVm.navIconOnly
        set(value) { settingsVm.navIconOnly = value }
    private var threadSwipeEnabled: Boolean
        get() = settingsVm.threadSwipeEnabled
        set(value) { settingsVm.threadSwipeEnabled = value }
    private var autoSignEnabled: Boolean
        get() = settingsVm.autoSignEnabled
        set(value) { settingsVm.autoSignEnabled = value }
    private var autoAwardEnabled: Boolean
        get() = settingsVm.autoAwardEnabled
        set(value) { settingsVm.autoAwardEnabled = value }
    private var autoSpaceEnabled: Boolean
        get() = settingsVm.autoSpaceEnabled
        set(value) { settingsVm.autoSpaceEnabled = value }
    private var autoPokeEnabled: Boolean
        get() = settingsVm.autoPokeEnabled
        set(value) { settingsVm.autoPokeEnabled = value }
    private var autoStanceEnabled: Boolean
        get() = settingsVm.autoStanceEnabled
        set(value) { settingsVm.autoStanceEnabled = value }
    private var autoExchangeEnabled: Boolean
        get() = settingsVm.autoExchangeEnabled
        set(value) { settingsVm.autoExchangeEnabled = value }
    private var exchangePasswordSet: Boolean
        get() = settingsVm.exchangePasswordSet
        set(value) { settingsVm.exchangePasswordSet = value }
    private var exchangePasswordValue: String
        get() = settingsVm.exchangePasswordValue
        set(value) { settingsVm.exchangePasswordValue = value }
    private var exchangeNeedsPassword: Boolean
        get() = settingsVm.exchangeNeedsPassword
        set(value) { settingsVm.exchangeNeedsPassword = value }
    private var cacheMb: Int
        get() = settingsVm.cacheMb
        set(value) { settingsVm.cacheMb = value }
    private var cacheBytes: Long
        get() = settingsVm.cacheBytes
        set(value) { settingsVm.cacheBytes = value }
    private var cacheCount: Int
        get() = settingsVm.cacheCount
        set(value) { settingsVm.cacheCount = value }
    private var cachePageBytes: Long
        get() = settingsVm.cachePageBytes
        set(value) { settingsVm.cachePageBytes = value }
    private var cacheImageBytes: Long
        get() = settingsVm.cacheImageBytes
        set(value) { settingsVm.cacheImageBytes = value }
    private var cacheHistoryBytes: Long
        get() = settingsVm.cacheHistoryBytes
        set(value) { settingsVm.cacheHistoryBytes = value }
    private var cacheAttachBytes: Long
        get() = settingsVm.cacheAttachBytes
        set(value) { settingsVm.cacheAttachBytes = value }
    private var postStandardMode: Boolean
        get() = settingsVm.postStandardMode
        set(value) { settingsVm.postStandardMode = value }
    private var blockedWords: List<String>
        get() = settingsVm.blockedWords
        set(value) { settingsVm.blockedWords = value }
    private var watchWords: List<String>
        get() = settingsVm.watchWords
        set(value) { settingsVm.watchWords = value }
    private var blockedUsers: List<BlockedUser>
        get() = settingsVm.blockedUsers
        set(value) { settingsVm.blockedUsers = value }
    private var contentPrefOpen: Boolean
        get() = settingsVm.contentPrefOpen
        set(value) { settingsVm.contentPrefOpen = value }
    private var contentPrefKind: Int
        get() = settingsVm.contentPrefKind
        set(value) { settingsVm.contentPrefKind = value }
    private var readTids: Set<Long>
        get() = homeVm.readTids
        set(value) { homeVm.readTids = value }
    private var changelogOpen: Boolean
        get() = settingsVm.changelogOpen
        set(value) { settingsVm.changelogOpen = value }

    private var featuresOpen: Boolean
        get() = settingsVm.featuresOpen
        set(value) { settingsVm.featuresOpen = value }
    private var upgradeReleases: List<Changelog.Release>
        get() = settingsVm.upgradeReleases
        set(value) { settingsVm.upgradeReleases = value }
    private var firstRunNotice: Boolean
        get() = settingsVm.firstRunNotice
        set(value) { settingsVm.firstRunNotice = value }
    private var appVersionName: String = ""
    private var rateFormDef: FormDef?
        get() = threadVm.rateFormDef
        set(value) { threadVm.rateFormDef = value }
    private var rateReasonName: String?
        get() = threadVm.rateReasonName
        set(value) { threadVm.rateReasonName = value }
    private var attachments: List<AttachmentStore.Entry>
        get() = attachVm.attachments
        set(value) { attachVm.attachments = value }
    private var attachSelecting: Boolean
        get() = attachVm.attachSelecting
        set(value) { attachVm.attachSelecting = value }
    private var attachSelectionCount: Int
        get() = attachVm.attachSelectionCount
        set(value) { attachVm.attachSelectionCount = value }
    private var attachLoads: Map<String, AttachLoad>
        get() = attachVm.attachLoads
        set(value) { attachVm.attachLoads = value }
    private var attachTexts: Map<String, String>
        get() = attachVm.attachTexts
        set(value) { attachVm.attachTexts = value }
    private var attachFocus: String?
        get() = attachVm.attachFocus
        set(value) { attachVm.attachFocus = value }
    private var fileTextOpen: Boolean
        get() = attachVm.fileTextOpen
        set(value) { attachVm.fileTextOpen = value }
    private var fileTextTitle: String
        get() = attachVm.fileTextTitle
        set(value) { attachVm.fileTextTitle = value }
    private var fileTextBody: String
        get() = attachVm.fileTextBody
        set(value) { attachVm.fileTextBody = value }
    private var attachConfirm: AttachItem?
        get() = attachVm.attachConfirm
        set(value) { attachVm.attachConfirm = value }
    private var attachPayAt: AttachItem?
        get() = attachVm.attachPayAt
        set(value) { attachVm.attachPayAt = value }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThreadHintStore.pay = { payBoardAccess() }
        enableEdgeToEdge()

        // 闪退兜底：上次进程留下崩溃报告时，本次冷启动不初始化任何应用数据
        // （不读账号、历史、缓存，也不挂 Compose 主界面），直接进独立日志面板。
        val crashReport = File(filesDir, App.CRASH_FILE)
        if (crashReport.exists()) {
            val shown = runCatching { showCrashPanel(crashReport); true }.getOrDefault(false)
            if (shown) return
            runCatching { crashReport.delete() }
        }

        // 部分机型要等窗口属性写回一次，系统才会把侧滑进度交给预测性返回。
        if (Build.VERSION.SDK_INT >= 34) {
            window.decorView.post {
                if (!isDestroyed) window.attributes = window.attributes
            }
        }

        Diag.init(this)
        // 账号表：上次用在哪个账号，启动时先按它展示
        accounts = Accounts.load(this)
        currentAccountId = Accounts.currentId(this)
        history = HistoryStore.load(this)
        attachments = AttachmentStore.load(this)
        getSharedPreferences("gm", MODE_PRIVATE).let { sp ->
            logDirTree = sp.getString("logExportTree", "").orEmpty()
            logDirName = sp.getString("logExportDirName", "").orEmpty()
        }
        initFollowDefaults(getSharedPreferences("gm", MODE_PRIVATE))
        follows = FollowStore.withAll(FollowStore.load(this))
        Diag.log("history", "启动载入 " + history.size + " 条")

        val prefs = getSharedPreferences("gm", MODE_PRIVATE)
        // 没手动选过就跟随系统的深浅色
        val systemDark = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        themeMode = prefs.getInt("themeMode", if (prefs.getBoolean("dark", systemDark)) 1 else 2)
        // 初次安装记下系统版本。模糊是否开启只看用户设置。
        val freshInstall = !prefs.contains("installedSdk")
        if (freshInstall) {
            prefs.edit()
                .putInt("installedSdk", Build.VERSION.SDK_INT)
                .putBoolean("blurBg", true)
                .commit()
        }
        blurBg = prefs.getBoolean("blurBg", true)
        if (freshInstall) {
            Diag.log(
                "app",
                "初次安装 api=" + Build.VERSION.SDK_INT + " blur=" + blurBg
            )
        }
        highContrast = prefs.getBoolean("highContrast", true)
        darkMode = when (themeMode) {
            1 -> true
            2 -> false
            else -> systemDark
        }
        fontScale = prefs.getFloat("fontScale", 1f)
        navIconOnly = prefs.getBoolean("navIconOnly", false)
        threadSwipeEnabled = prefs.getBoolean("threadSwipe", false)
        postStandardMode = prefs.getBoolean("postStandard", false)
        ImageStore.init(this)
        ThumbStore.init(this)
        UserLevelStore.init(this)
        SnapshotStore.init(this)
        ProfileSnapshotStore.init(this)
        MedalStore.init(this)
        if (homeVm.followAllPage == null) {
            homeVm.followAllPage = SnapshotStore.get(FollowStore.ALL_URL)
        }
        // 冷启动先沿用上次的登录态：头像/昵称直接显示，别再闪一下默认人头。
        loggedIn = prefs.getBoolean("wasLoggedIn", false)
        val startupAcc = currentAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
            ?: if (loggedIn) accounts.firstOrNull() else null
        loginName = prefs.getString("lastLoginName", null)?.takeIf { it.isNotBlank() }
            ?: if (loggedIn) startupAcc?.name?.takeIf { it.isNotBlank() } else null
        avatarUrl = if (!loggedIn) null else {
            prefs.getString("lastAvatar", null)
                ?.takeIf { it.isNotBlank() && !it.contains("uid=0") }
                ?: startupAcc?.avatar?.takeIf { it.isNotBlank() && !it.contains("uid=0") }
                ?: startupAcc?.id?.takeIf(Accounts::isValidUid)?.let(Site::avatarUrl)
                ?: accounts.firstOrNull { loginName != null && it.name == loginName && it.avatar.isNotBlank() }?.avatar
        }
        if (!avatarUrl.isNullOrBlank()) {
            prefs.edit().putString("lastAvatar", avatarUrl).apply()
        }
        appVersionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull().orEmpty()
        if (appVersionName.isNotBlank()) {
            val lastRunVersion = prefs.getString("lastRunVersionName", null)
            if (lastRunVersion.isNullOrBlank() || lastRunVersion == appVersionName) {
                // 首次安装或同版本正常重启：不清理，保留可能尚未安装的下载包。
                if (lastRunVersion.isNullOrBlank()) {
                    prefs.edit().putString("lastRunVersionName", appVersionName).apply()
                }
            } else {
                // 检测到版本变化（升级完成）：清空 updates/ 下所有下载过的安装包，再记录新版本。
                updatePool.execute {
                    UpdateChecker.cleanupDownloadedApks(this)
                    prefs.edit().putString("lastRunVersionName", appVersionName).apply()
                }
            }
        }
        loadAutoTaskPrefs(prefs)
        refreshExchangeState()
        watchLater = WatchStore.load(this)
        blockedWords = ContentPrefs.loadBlocked(this)
        watchWords = ContentPrefs.loadWatch(this)
        blockedUsers = BlockStore.load(this)
        readTids = ReadStore.load(this)
        cache = ThreadCache(this)
        cacheMb = cache.limitMb
        repairHistoryTitles()
        backfillEntryTags()
        refreshCacheStats()
        // 版本比对放后台线程，不挡首页首屏
        checkUpgradeLog(prefs)
        checkFirstRunNotice(prefs)
        applyStatusBar()

        browserHost = FrameLayout(this)
        fetcher = Fetcher(this)
        // WebView 引擎初始化后再核对 CookieManager：若登录 Cookie 丢失，直接同步补写快照，
        // 不调异步 removeAllCookies，避免把首屏请求清空成游客态。
        runCatching {
            if (startupAcc != null && Accounts.hasAuth(startupAcc.cookie) && !hasLoginCookie()) {
                Diag.log("account", "Cookie 缺失，用账号快照恢复 " + startupAcc.name)
                Accounts.restoreMissing(startupAcc.cookie)
                if (currentAccountId != startupAcc.id) {
                    currentAccountId = startupAcc.id
                    Accounts.setCurrent(this, startupAcc.id)
                    refreshExchangeState()
                }
            }
        }

        val root = ComposeView(this)
        val deepAtLaunch = threadUrlFromIntent(intent)
        root.setContent {
            val navigation = key("home-pager") { rememberAppNavigation(deepAtLaunch) }
            routes = navigation
            val aliveTids = navigation.stack().mapNotNull { key ->
                (key as? AppRoute.Thread)?.url?.let { tidOf(it) }
            }.toSet()
            SideEffect {
                replyDrafts.keys.retainAll(aliveTids)
                rateDrafts.keys.retainAll { it.substringBefore('\u0000') in aliveTids }
            }
            LaunchedEffect(deepAtLaunch) {
                if (deepAtLaunch != null) {
                    // 外部分享/深链进来的帖子：先不写浏览记录，等正文解析成功后再写。
                    // 同时清掉上一篇帖子的正文状态，避免标题/首图串到这一篇。
                    openThreadTid = tidOf(deepAtLaunch)
                    threadPage = null
                    loadedThreadUrl = null
                    lastHtml = ""
                    load(deepAtLaunch)
                } else {
                    SnapshotStore.get(ANIME_URL)?.let { animePage = it.copy(title = "和谐动漫") }
                    SnapshotStore.get(GAME_URL)?.let { gamePage = it.copy(title = "和谐游戏") }
                    // 冷启动停在关注页时刷关注项，别只刷首屏那个默认板块。
                    if (homeTab == FOLLOW_TAB && follows.isNotEmpty()) {
                        openFollowBoard()
                    } else {
                        load(ANIME_URL)
                    }
                }
            }
            val scheme = rememberScheme(darkMode, highContrast)
            MaterialTheme(colorScheme = scheme) {
                // 让 COUI 的 DefaultTheme 读取 MaterialTheme 的页面底色与卡片色；
                // 同时显式同步 App 自己的深浅模式与 Material 内容色。
                CompositionLocalProvider(
                    LocalCouiDarkTheme provides darkMode,
                    LocalContentColor provides scheme.onBackground,
                    LocalGlassEnabled provides blurBg
                ) {
                AppUi(
                    nav = navigation,
                    forumPage = forumPage,
                    threadPage = threadPage,
                    threadOf = { threadFor(it) },
                    statusOf = { statusOf(it) },
                    dark = darkMode,
                    host = browserHost,
                    onBack = { goBack() },
                    onRetry = { reload() },
                    onOpenForum = { openForum(it) },
                    onOpenThread = { item ->
                        val top = navigation.top
                        if (top is AppRoute.Forum && top.url.contains("search.php")) openSearchHit(item)
                        else openThread(item)
                    },
                    onLoad = { url, arrival -> linkLoad(url, arrival) },
                    onToggleDark = {
                        themeMode = if (darkMode) 2 else 1
                        darkMode = !darkMode
                        getSharedPreferences("gm", MODE_PRIVATE).edit()
                            .putInt("themeMode", themeMode).commit()
                        applyStatusBar()
                    },
                    onSettings = { openSettings() },
                    fontScale = fontScale,
                    themeMode = themeMode,
                    cacheMb = cacheMb,
                    cacheBytes = cacheBytes,
                    cacheCount = cacheCount,
                    dataManage = DataManageUi(
                        postStandardMode = postStandardMode,
                        onSetPostStandardMode = ::applyPostStandard,
                        cachePageBytes = cachePageBytes,
                        cacheImageBytes = cacheImageBytes,
                        cacheHistoryBytes = cacheHistoryBytes,
                        cacheAttachBytes = cacheAttachBytes,
                        cacheBusy = cacheLimitBusy,
                        onClearPostCache = ::clearPostCacheOnly,
                        onClearImageCache = ::clearImageCacheOnly
                    ),
                    onSetThemeMode = { m ->
                        themeMode = m
                        darkMode = when (m) {
                            1 -> true
                            2 -> false
                            else -> (resources.configuration.uiMode and
                                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                                android.content.res.Configuration.UI_MODE_NIGHT_YES
                        }
                        getSharedPreferences("gm", MODE_PRIVATE).edit()
                            .putInt("themeMode", m).commit()
                        applyStatusBar()
                    },
                    onSetFontScale = { v ->
                        fontScale = v
                        getSharedPreferences("gm", MODE_PRIVATE).edit()
                            .putFloat("fontScale", v).commit()
                    },
                    onSetCacheMb = { v -> applyCacheLimit(v) },
                    onExportLogs = { Diag.export(this) },
                    onExportData = {
                        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
                            .format(java.util.Date())
                        runCatching { exportDataLauncher.launch("gamemale-backup-$stamp.zip") }
                            .onFailure { toast("无法打开导出面板：" + (it.message ?: "未知错误")) }
                    },
                    onImportData = {
                        runCatching { importDataLauncher.launch(arrayOf(DataBackup.MIME, "application/octet-stream", "*/*")) }
                            .onFailure { toast("无法打开文件选择器：" + (it.message ?: "未知错误")) }
                    },
                    onRefreshThread = {
                        when (val top = navigation.top) {
                            is AppRoute.Thread -> reloadThread(top.url)
                            is AppRoute.Blog -> loadBlog(top.url, force = true)
                            is AppRoute.Forum -> load(top.url, fresh = true)
                            AppRoute.Points -> loadPointsAll(reset = false)
                            AppRoute.MedalShop -> refreshMedalCache()
                            AppRoute.MyMedals -> loadMyMedals(force = true)
                            is AppRoute.MedalDetail -> refreshMedalDetail()
                            else -> Unit
                        }
                    },
                    onOpenBrowser = {
                        when (val top = navigation.top) {
                            is AppRoute.Thread -> openInBrowser(top.url)
                            is AppRoute.Blog -> openInBrowser(top.url)
                            is AppRoute.Forum -> openInBrowser(top.url)
                            AppRoute.MedalShop, AppRoute.MyMedals, is AppRoute.MedalDetail -> {
                                val url = navUrl()
                                if (url.isNotBlank()) openInBrowser(url)
                            }
                            else -> Unit
                        }
                    },
                    onClearCache = {
                        prefetchToken++
                        gatedBoardNames.clear()
                        gatedBoardFids.clear()
                        gatedTids.clear()
                        threadHints = emptyMap()
                        boardPayHtml.clear()
                        fetcher.dropPending()
                        // 只清帖子缓存与正文图片；浏览记录和已下载附件留给用户在对应条目手动清理。
                        cache.clear()
                        threadCache.clear()
                        forumCache.clear()
                        SnapshotStore.clear()
                        ProfileSnapshotStore.clear()
                        homeVm.followAllPage = null
                        ThumbStore.clear()
                        refreshCacheStats()
                        toast("帖子与图片缓存已清除")
                    },
                    canGoBack = navigation.canGoBack,
                    dailyRewards = dailyRewards,
                    onCloseDailyRewards = {
                        dailyNoticeClosed = true
                        dailyRewards = emptyList()
                    },
                    onOpenSign = { openInBrowser(SITE + "plugin.php?id=k_misign:sign") },
                    onOpenAward = { openInBrowser(SITE + "it618_award-award.html") },
                    onOpenSpace = { openInBrowser(DailySocial.spaceUrl(DailySocial.POKE_UIDS.first())) },
                    onOpenPoke = { openInBrowser(DailySocial.POKE_MANUAL_URL) },
                    onOpenStance = { openInBrowser(DailySocial.blogListUrl(1)) },
                    onOpenExchange = { openInBrowser(BloodOffering.EXCHANGE_URL) },
                    onRefresh = { refreshCurrentForum() },
                    onOpenSearch = { openSearch() },
                    searchHistory = searchHistory,
                    onDeleteSearchHistory = { q -> removeSearchHistory(q) },
                    onThumbNeeded = { t -> ensureThumb(t) },
                    onLogin = { openLogin() },
                    onOpenSite = { openInBrowser(SITE + "forum.php") },
                    loginPage = loginPage,
                    loginWeb = loginWeb,
                    loginUi = loginUi,
                    onLoginDone = { loginSession.confirmDone() },
                    onLoginClose = { closeLogin() },
                    loginAskReturn = loginAskReturn,
                    onLoginReturnHome = {
                        loginAskReturn = false
                        completeLogin()
                    },
                    onLoginReturnDismiss = { loginAskReturn = false },
                    loginExpiredAsk = loginExpiredAsk,
                    onLoginExpiredLogin = {
                        loginExpiredAsk = false
                        openLogin()
                    },
                    onLoginExpiredDismiss = { loginExpiredAsk = false },
                    onLoginSubmit = { loginSession.submit(it) },
                    onLoginRefreshCode = { loginSession.refreshCaptcha() },
                    onLoginRetry = { loginSession.retry() },
                    onLoginUseWeb = { loginSession.useWeb() },
                    onSaveLogs = {
                        val tree = logDirTree
                        if (tree.isBlank()) {
                            openLogDirPicker()
                        } else {
                            runCatching { Diag.saveToTree(this@MainActivity, Uri.parse(tree)) }
                                .onSuccess { toast("日志已导出到 " + logDirName) }
                                .onFailure { toast("导出失败：" + (it.message ?: "未知错误")) }
                        }
                    },
                    onPickLogDir = { openLogDirPicker() },
                    logExportDirName = logDirName,
                    onLoginUseForm = { loginSession.useForm() },
                    verifyPage = verifyPage,
                    verifyWeb = verifyWeb,
                    onVerifyClose = { closeVerify() },
                    accountsOpen = accountsOpen,
                    accounts = accounts,
                    currentAccountId = currentAccountId,
                    onOpenAccounts = { openAccounts() },
                    onSwitchAccount = { acc -> switchAccount(acc) },
                    onDeleteAccount = { acc -> deleteAccount(acc) },
                    onAddAccount = { addAccount() },
                    onCloseAccounts = { accountsOpen = false },
                    onAvatar = { },
                    onReply = { openReplyComposer() },
                    onRate = { pid -> openRate(pid) },
                    onVote = { poll, ids, done -> sendVote(poll, ids, done) },
                    onFloorSend = { pid, touid, text, done -> sendFloorComment(pid, touid, text, done) },
                    onAttach = { at -> openAttach(at) },
                    onImage = { url ->
                        imageGroup = previewImagesFor(url)
                        imageUrl = url
                    },
                    replyOpen = replyOpen,
                    replyDraft = if (editingReply) replyPrefill else replyBind?.tid?.let { replyDrafts[it] }.orEmpty(),
                    replyComposerKey = replyComposerKey,
                    onCancelReply = { text ->
                        if (!editingReply) saveReplyDraft(text)
                        editingReply = false
                        editForm = null
                        dismissReply()
                    },
                    onSendReply = { text -> sendReply(text) },
                    onCancelRate = { reason ->
                        saveRateDraft(reason)
                        dismissRate()
                    },
                    rateOpen = rateOpen,
                    rateDraft = rateDraftNow(),
                    rateFields = rateFields,
                    onSendRate = { reason -> sendRate(reason) },
                    taskUi = currentTaskUi(),
                    onFlowAction = ::onFlowAction,
                    onFlowSwipe = ::hideTask,
                    imageUrl = imageUrl,
                    imageGroup = imageGroup,
                    onCloseImage = { imageUrl = null; imageGroup = emptyList() },
                    busy = busy,
                    onDump = { dumpHtml("debug") },
                    onQuickForum = { url, title -> openQuick(url, title) },
                    onOpenHistoryTab = { openHistory() },
                    history = history,
                    // 从收藏/浏览记录列表点进帖子时带上同一列表，支持在详情页继续横滑上一帖/下一帖。
                    onOpenHistory = { url, title ->
                        openThreadUrl(url, title, listContext = historyThreadList(history))
                    },
                    watchLater = watchLater,
                    watchSelecting = watchSelecting,
                    watchSelectionCount = watchSelectionCount,
                    onWatchSelectionCount = { watchSelectionCount = it },
                    onWatchSelecting = { watchSelecting = it },
                    onOpenWatch = { url, title ->
                        openThreadUrl(url, title, listContext = watchThreadList(watchLater))
                    },
                    onClearWatch = {
                        watchLater = WatchStore.clear(this)
                        toast("收藏已清空")
                    },
                    onDeleteWatch = { tids ->
                        watchLater = WatchStore.removeMany(this, tids)
                        toast("已移出收藏 " + tids.size + " 条")
                    },
                    watchTidSaved = ((navigation.top as? AppRoute.Thread)?.url?.let { tidOf(it) }?.toLongOrNull())
                        ?.let { t -> watchLater.any { it.tid == t } } == true,
                    onToggleWatch = { toggleWatchLater() },
                    titlePickOpen = titlePickOpen,
                    titlePickTitle = titlePickTitle,
                    onOpenTitlePick = { openTitlePick() },
                    onCloseTitlePick = { titlePickOpen = false },
                    onAddTitlePick = { kind, words -> addTitlePick(kind, words) },
                    attachPayOpen = attachPayInfo != null,
                    attachPayName = attachPayInfo?.fileName?.ifBlank { attachPayName } ?: attachPayName,
                    attachPayPrice = attachPayInfo?.price.orEmpty(),
                    attachPayBalance = attachPayInfo?.balance.orEmpty(),
                    attachPayBusy = attachPayBusy,
                    onConfirmAttachPay = { confirmAttachBuy() },
                    onCloseAttachPay = { closeAttachBuy() },
                    attachConfirmOpen = attachConfirm != null,
                    attachConfirmName = attachConfirm?.name.orEmpty(),
                    attachConfirmMeta = attachConfirm?.let {
                        listOfNotNull(it.meta.takeIf { m -> m.isNotEmpty() }, it.price)
                            .joinToString("  ")
                    }.orEmpty(),
                    onConfirmAttachDownload = { confirmAttachDownload() },
                    onCloseAttachConfirm = { attachConfirm = null },
                    threadTid = threadTid()?.toLongOrNull(),
                    attachments = attachments,
                    attachLoads = attachLoads,
                    attachTexts = attachTexts,
                    attachFocus = attachFocus,
                    onFocusConsumed = { attachFocus = null },
                    onNeedAttachText = { key -> ensureAttachText(key) },
                    onOpenAttachment = { e -> openAttachment(e) },
                    onCopyText = { copyText(it) },
                    onFreeCopyText = { title, text -> showAttachmentText(title, text) },
                    onOpenAttachManager = { openAttachManager() },
                    attachmentCount = attachments.size,
                    attachSelecting = attachSelecting,
                    attachSelectionCount = attachSelectionCount,
                    onAttachSelectionCount = { attachSelectionCount = it },
                    onAttachSelecting = { attachSelecting = it },
                    onDeleteAttachments = { ids ->
                        attachments = AttachmentStore.removeMany(this, ids)
                        toast("已删除 " + ids.size + " 个附件")
                    },
                    fileTextOpen = fileTextOpen,
                    fileTextTitle = fileTextTitle,
                    fileTextBody = fileTextBody,
                    onCloseFileText = { fileTextOpen = false },
                    onClearHistory = ::clearHistoryOnly,
                    historySelectionCount = historySelectionCount,
                    onHistorySelectionCount = { historySelectionCount = it },
                    threadKey = openThreadTid,
                    blurBg = blurBg,
                    onSetBlurBg = {
                        blurBg = it
                        prefs.edit().putBoolean("blurBg", it).commit()
                    },
                    highContrast = highContrast,
                    onSetHighContrast = {
                        highContrast = it
                        prefs.edit().putBoolean("highContrast", it).commit()
                        applyStatusBar()
                    },
                    autoSignEnabled = autoSignEnabled,
                    autoAwardEnabled = autoAwardEnabled,
                    autoSpaceEnabled = autoSpaceEnabled,
                    autoPokeEnabled = autoPokeEnabled,
                    autoStanceEnabled = autoStanceEnabled,
                    autoExchangeEnabled = autoExchangeEnabled,
                    exchangePasswordSet = exchangePasswordSet,
                    onSetAutoSign = { on ->
                        autoSignEnabled = on
                        prefs.edit().putBoolean("autoSignEnabled", on).apply()
                    },
                    onSetAutoAward = { on ->
                        autoAwardEnabled = on
                        prefs.edit().putBoolean("autoAwardEnabled", on).apply()
                    },
                    onSetAutoSpace = { on ->
                        autoSpaceEnabled = on
                        prefs.edit().putBoolean("autoSpaceEnabled", on).apply()
                    },
                    onSetAutoPoke = { on ->
                        autoPokeEnabled = on
                        prefs.edit().putBoolean("autoPokeEnabled", on).apply()
                    },
                    onSetAutoStance = { on ->
                        autoStanceEnabled = on
                        prefs.edit().putBoolean("autoStanceEnabled", on).apply()
                    },
                    onSetAutoExchange = { on ->
                        autoExchangeEnabled = on
                        prefs.edit().putBoolean("autoExchangeEnabled", on).apply()
                    },
                    exchangeNeedsPassword = exchangeNeedsPassword,
                    onSaveExchangePassword = { text ->
                        val uid = currentAccountId
                        if (loggedIn && !uid.isNullOrBlank()) {
                            ExchangeSecret.put(this, uid, text)
                            refreshExchangeState()
                        }
                    },
                    historySelecting = historySelecting,
                    onHistorySelecting = { historySelecting = it },
                    onDeleteHistory = { tids ->
                        history = HistoryStore.removeMany(this, tids)
                        toast("已删除 " + tids.size + " 条浏览记录")
                    },
                    onSearch = { q -> doSearch(q) },
                    onExternal = { openExternal(it) },
                    currentUrl = navUrl(),
                    showBottomBar = navigation.showBottomBar,
                    loginName = loginName,
                    avatarUrl = avatarUrl,
                    loggedIn = loggedIn,
                    onShare = { shareThread() },
                    onCopyLink = { copyThreadLink() },
                    animePage = animePage,
                    gamePage = gamePage,
                    animeUrl = animeUrl,
                    gameUrl = gameUrl,
                    followPage = followPage,
                    followUrl = followUrl,
                    follows = follows,
                    followUrlList = follows.map { e ->
                        if (e.kind == FollowStore.KIND_ALL) FollowStore.ALL_URL else followCacheKey(e)
                    },
                    followAllByReply = homeVm.followAllByReply,
                    followPageList = follows.map { e ->
                        if (e.kind == FollowStore.KIND_ALL) {
                            homeVm.followAllPage?.let { sortAllFollow(it) } ?: buildAllFollowPage()
                        } else {
                            val u = followCacheKey(e)
                            homeVm.followPages[u] ?: homeVm.boardOf(u)
                        }
                    },
                    followTabActive = homeTab == 0 && routes.top == AppRoute.Home,
                    onReorderFollows = { from, to ->
                        val safeTo = to.coerceAtLeast(1)
                        if (from > 0 && from in follows.indices && safeTo in follows.indices && from != safeTo) {
                            val curKey = follows.getOrNull(followIndex)?.key
                            val next = follows.toMutableList()
                            val moved = next.removeAt(from)
                            next.add(safeTo, moved)
                            follows = FollowStore.reorder(this@MainActivity, next)
                            // 选中的那一项跟着新顺序走，按钮名字和列表内容才不会错位
                            val ni = curKey?.let { k -> follows.indexOfFirst { it.key == k } } ?: -1
                            if (ni >= 0) followIndex = ni
                            toast("顺序已更新")
                        }
                    },
                    onRemoveFollow = { key ->
                        val name = follows.firstOrNull { it.key == key || it.url == key }?.name
                        follows = FollowStore.remove(this@MainActivity, key)
                        if (followIndex > follows.lastIndex) followIndex = follows.lastIndex.coerceAtLeast(0)
                        toast(if (name != null) "已取消关注「$name」" else "已取消关注")
                    },
                    followIndex = followIndex,
                    onFollowSelect = { selectFollow(it) },
                    followedKeys = follows.map { it.url }.toSet(),
                    onToggleFollow = { name, url, icon, kind -> toggleFollow(name, url, icon, kind) },
                    onFollowSort = { byReply -> sortForum(byReply) },
                    exploreHome = exploreHome,
                    exploreFeed = exploreFeed,
                    onExploreFeed = {
                        exploreFeed = it
                        if (it >= 0) prefetchExplore()
                    },
                    onOpenBoard = { name, url, icon ->
                        // 版块入口的地址是网页里的相对/绝对链接，取 fid 失败时宁可提示也不要压一条空路由
                        val target = runCatching { Site.boardListUrl(url) }.getOrDefault("")
                        if (target.isBlank()) {
                            Diag.log("explore", "版块地址解析失败 name=" + name + " url=" + url)
                            toast("这个版块暂时打不开，换个入口试试")
                        } else {
                            runCatching { openQuick(target, name, icon) }.onFailure { e ->
                                Diag.log("explore", "打开版块异常 name=" + name + " url=" + target + " err=" + e)
                                toast("打开版块失败：" + (e.message ?: e.javaClass.simpleName))
                            }
                        }
                    },
                    onRootTab = { selectRootTab(it) },
                    onMarkAllRead = { markAllRead(it) },
                    homeJump = homeJump,
                    homeJumpGen = homeJumpGen,
                    overlay = overlayDeps()
                )
                }
            }
        }
        setContentView(root)
        fetcher.attach(browserHost)
    }

    /**
     * 「屏蔽词 / 特别关注 + 更新日志 + 功能介绍 + 首启提示 + 版本号」这一组状态与回调。
     * 单独成方法构造：200+ 参数的 AppUi 组合调用已贴着 JVM 64KB 方法上限，
     * 把这块挪出去才能给组合 lambda 腾出字节码空间。
     */
    private fun profileDeps(): ProfileDeps = ProfileDeps(
        vm = profileVm,
        blockedUsers = blockedUsers,
        followed = profileVm.uid.isNotBlank() && follows.any {
            it.kind == "user" && it.url == Site.profileThreadUrl(profileVm.uid)
        },
        blocked = profileVm.uid.isNotBlank() && BlockStore.isBlocked(
            blockedUsers, profileVm.uid,
            profileVm.overview?.username ?: profileVm.displayName
        ),
        onOpenProfile = { uid, name -> openProfile(uid, name) },
        onEnsureMyProfile = { ensureMyProfile() },
        onShare = { shareProfile() },
        onCopyLink = { copyProfileLink() },
        onOpenBrowser = { openProfileInBrowser() },
        onRefresh = { refreshProfile() },
        onScrollTop = { profileVm.scrollTopSignal++ },
        onToggleFollow = { toggleProfileFollow() },
        onToggleBlock = { toggleProfileBlock() },
        onUnblockUser = { uid, name -> unblockUser(uid, name) },
        onAlbum = { album -> openProfileAlbum(album) },
        onCloseAlbum = { profileVm.albumOpen = null },
        onOpenBlog = { blog -> openProfileBlog(blog) },
        onLocalSearch = { query, self -> openProfileSearch(query, self) },
        onOpenPoints = { openPoints() },
        onOpenMedalShop = { openMedalShop() },
        onOpenMyMedals = { openMyMedals() },
        onOpenMessages = { openMessages() },
        onOpenMessage = { uid, name -> openMessageThread(uid, name) },
        messageHasNew = !messagesState.localReadAll &&
            (messagesState.hasNewMessage || messagesState.unreadTotal > 0)
    )

    private fun overlayDeps(): OverlayDeps = OverlayDeps(
        onBoardSearch = ::doBoardSearch,
        blockedWords = blockedWords,
        watchWords = watchWords,
        readTids = readTids,
        contentPrefOpen = contentPrefOpen,
        contentPrefKind = contentPrefKind,
        contentPrefItems = if (contentPrefKind == 0) blockedWords else watchWords,
        onOpenContentPref = { k ->
            contentPrefKind = k
            contentPrefOpen = true
        },
        onCloseContentPref = { contentPrefOpen = false },
        onAddContentPref = { words ->
            val (added, moved) = addContentWords(contentPrefKind, words)
            val label = if (contentPrefKind == 0) "屏蔽词" else "特别关注"
            toast(
                when {
                    added > 0 -> "已添加 $added 个$label"
                    moved > 0 -> "已移到$label $moved 个词"
                    else -> "这些词已在$label 中"
                }
            )
        },
        onDeleteContentPref = { w ->
            if (contentPrefKind == 0) {
                blockedWords = blockedWords - w
                ContentPrefs.save(this, blockedWords, watchWords)
            } else {
                watchWords = watchWords - w
                ContentPrefs.save(this, blockedWords, watchWords)
            }
        },
        changelogOpen = changelogOpen,
        onOpenChangelog = { changelogOpen = true },
        onCloseChangelog = { changelogOpen = false },
        featuresOpen = featuresOpen,
        onOpenFeatures = { featuresOpen = true },
        onCloseFeatures = { featuresOpen = false },
        upgradeReleases = upgradeReleases,
        onDismissUpgradeLog = { markUpgradeLogShown() },
        firstRunNotice = firstRunNotice,
        onDismissFirstRunNotice = { dismissFirstRunNotice() },
        appVersion = appVersionName,
        followTopSignal = homeVm.followTopSignal,
        onFollowScrollTop = { homeVm.followTopSignal++ },
        navIconOnly = navIconOnly,
        onSetNavIconOnly = {
            navIconOnly = it
            getSharedPreferences("gm", MODE_PRIVATE).edit().putBoolean("navIconOnly", it).commit()
        },
        threadSwipeEnabled = threadSwipeEnabled,
        onSetThreadSwipeEnabled = {
            threadSwipeEnabled = it
            getSharedPreferences("gm", MODE_PRIVATE).edit().putBoolean("threadSwipe", it).commit()
        },
        threadLoadingMessage = when {
            threadVm.pagingKey != null -> "正在加载回复…"
            threadVm.refreshKey != null -> "正在刷新正文…"
            else -> null
        },
        update = UpdateDeps(
            status = updateStatus,
            errorText = updateError,
            release = updateRelease,
            dialogOpen = updateDialogOpen,
            downloading = updateDownloading,
            progress = updateProgress,
            onCheck = ::checkForUpdates,
            onUpdateNow = ::downloadUpdate,
            onIgnoreVersion = ::ignoreUpdateVersion,
            onDismissDialog = ::dismissUpdateDialog
        ),
        profile = profileDeps(),
        points = PointsDeps(
            state = pointsState,
            onRetry = { loadPointsAll(reset = false) },
            onQuery = { filter -> loadPointsLog(filter, 1) },
            onPage = { page -> loadPointsLog(pointsState.filter, page) },
            onOpenThread = { url, title -> openFromHistory(url, title) }
        ),
        medals = MedalDeps(
            state = medalState,
            onRetryShop = { refreshMedalCache() },
            onRetryMine = { loadMyMedals(force = true) },
            onRefreshCache = { refreshMedalCache() },
            onSelectCategory = { fid -> medalState = medalState.copy(selectedCategory = fid) },
            onQuery = { q -> medalState = medalState.copy(query = q) },
            onOpenShopMedal = { medal -> openShopMedalDetail(medal) },
            onOpenOwnedMedal = { medal -> openOwnedMedalDetail(medal) },
            onCloseDetail = { closeMedalDetail() },
            onOpenMuseum = { url, title -> openFromHistory(url, title) },
            onBuy = { medal -> buyShopMedal(medal) },
            onSearchMuseum = { name -> searchMuseumForMedal(name) },
            onPickMuseumHit = { name, hit -> rememberMuseumHit(name, hit) }
        ),
        scene = ScenePageDeps(
            onLogin = { openLogin() },
            onShare = { shareThread() },
            onCopyLink = { copyThreadLink() },
            onOpenBrowser = {
                when (val top = routes.top) {
                    is AppRoute.Thread -> openInBrowser(top.url)
                    is AppRoute.Blog -> openInBrowser(top.url)
                    is AppRoute.Forum -> openInBrowser(top.url)
                    AppRoute.MedalShop, AppRoute.MyMedals, is AppRoute.MedalDetail -> {
                        val url = navUrl()
                        if (url.isNotBlank()) openInBrowser(url)
                    }
                    else -> Unit
                }
            },
            onRefreshThread = {
                when (val top = routes.top) {
                    is AppRoute.Thread -> reloadThread(top.url)
                    is AppRoute.Blog -> loadBlog(top.url, force = true)
                    is AppRoute.Forum -> load(top.url, fresh = true)
                    AppRoute.Points -> loadPointsAll(reset = false)
                    AppRoute.MedalShop -> refreshMedalCache()
                    AppRoute.MyMedals -> loadMyMedals(force = true)
                    is AppRoute.MedalDetail -> refreshMedalDetail()
                    else -> Unit
                }
            },
            onToggleWatch = { toggleWatchLater() },
            onSettings = { openSettings() },
            onImage = { url ->
                imageGroup = previewImagesFor(url)
                imageUrl = url
            },
            onExternal = { openExternal(it) },
            onFollowSelect = { selectFollow(it) },
            onAvatar = { },
            onBack = { goBack() },
            onToggleDark = {
                themeMode = if (darkMode) 2 else 1
                darkMode = !darkMode
                getSharedPreferences("gm", MODE_PRIVATE).edit()
                    .putInt("themeMode", themeMode).commit()
                applyStatusBar()
            },
            onDump = { dumpHtml("debug") },
            onMarkAllMessagesRead = { markAllMessagesRead() },
            onDeleteSearchHistory = { q -> removeSearchHistory(q) },
            threadOf = { threadFor(it) }
        ),
        messages = MessageDeps(
            state = messagesState,
            onSelectLeaf = { category, sub -> selectMessageLeaf(category, sub) },
            onRetry = { category, sub -> retryMessageLeaf(category, sub) },
            onRefresh = { category, sub -> refreshMessageLeaf(category, sub) },
            onPage = { category, sub, page -> pageMessageLeaf(category, sub, page) },
            onOpenEntry = { entry ->
                if (entry.pmUid.isNotBlank()) openMessageThread(entry.pmUid, entry.title)
                else if (entry.primaryUrl.isNotBlank()) openExternal(entry.primaryUrl)
            },
            onMarkRead = { key -> markMessageRead(key) },
            onOpenUrl = { url -> openExternal(url) },
            onOpenProfile = { uid, name -> openProfile(uid, name) },
            onOpenThread = { uid, name -> openMessageThread(uid, name) },
            onRetryDetail = { uid -> loadMessageDetail(uid, fresh = true) },
            onLogin = { openLogin() },
            onSendMessage = { text -> sendPrivateMessage(text) },
            onNoticeAction = { entry, kind -> startNoticeAction(entry, kind) },
            onConfirmNoticeAction = { choices, texts -> confirmNoticeAction(choices, texts) },
            onDismissNoticeAction = { dismissNoticeAction() }
        ),
        swipe = currentSwipeDeps(),
        onOpenTag = { url, title -> openTagPage(url, title) }
    )

    /** 文本里的本站帖子链接。其他网站即使路径里有 thread- 也不接管。 */
    private fun threadUrlFromText(raw: String?): String? {
        if (raw.isNullOrBlank() || !raw.contains("gamemale.com", ignoreCase = true)) return null
        val tid = Site.threadTidOf(raw) ?: return null
        return SITE + "thread-" + tid + "-1-1.html"
    }

    /** 从 VIEW / SEND intent 里取出帖子 URL（外部分享进来的 gamemale 帖子链接） */
    private fun threadUrlFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        val raw = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data?.toString()
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        }
        return threadUrlFromText(raw)
    }

    private fun navTrace(): String {
        if (!::routes.isInitialized) return "?"
        val pages = routes.stack().joinToString(" > ") { route ->
            when (route) {
                is AppRoute.Thread -> "Thread(" + (tidOf(route.url) ?: route.url) + ")"
                is AppRoute.Forum -> "Forum"
                else -> route.toString()
            }
        }
        return routes.activeId + " [" + pages + "]"
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = threadUrlFromIntent(intent) ?: return
        if (!::routes.isInitialized) return
        // 应用已经在前台或后台：压到当前栈上，保留首页和上一篇。
        Diag.log("nav", "onNewIntent push " + url + " from " + navTrace())
        openThreadUrl(url, "帖子")
    }

    override fun onResume() {
        super.onResume()
        // 闪退面板就是同一个 Activity 的另一种内容：onCreate 提前返回时
        // fetcher 没初始化过，这里绝不能再碰它，否则面板一显示就二次闪退。
        if (!::fetcher.isInitialized) return
        runDailyTasks()
        checkNewMessages()
        fetcher.attach(browserHost)
        fetcher.keepRunning()
        pendingInstallApk?.let { file ->
            if (!file.exists()) {
                pendingInstallApk = null
            } else if (packageManager.canRequestPackageInstalls()) {
                pendingInstallApk = null
                launchApkInstaller(file)
            }
        }
    }

    override fun onPause() {
        if (!::fetcher.isInitialized) {
            super.onPause()
            return
        }
        // 不主动暂停 WebView：切后台时保持当前加载继续跑
        fetcher.keepRunning()
        // 退到后台再写一遍浏览记录：万一记录那一次落盘被打断，重启后还能找回来
        runCatching {
            val cur = routes.top as? AppRoute.Thread
            val tp = threadPage
            if (cur != null && tp != null) {
                val url = canonicalThreadUrl(cur.url)
                val loaded = loadedThreadUrl
                // 只写「已经成功加载完的那一篇」：threadPage 是上一篇时绝不能把它的标题
                // 记到当前帖子头上（错误页「网页无法打开」就是这么串进去的）。
                if (loaded != null && loaded.isNotBlank() && sameTarget(loaded, url)) {
                    tidOf(url)?.toLongOrNull()?.let { tid ->
                        val title = tp.subject.takeIf(HistoryTitle::usable)
                            ?: cur.title.takeIf(HistoryTitle::usable)
                            ?: ""
                        history = HistoryStore.record(this, tid, title, url, tp.typeName.orEmpty())
                    }
                }
            }
            HistoryStore.persist(this, history)
        }
        super.onPause()
    }

    // ---------------- 数据加载 ----------------
    private var homeWarmed: Boolean
        get() = homeVm.homeWarmed
        set(value) { homeVm.homeWarmed = value }
    private var homeAlt: Boolean
        get() = homeVm.homeAlt
        set(value) { homeVm.homeAlt = value }

    private fun statusOf(url: String): PageUi = pageUi[pageKey(url)] ?: PageUi()

    private fun editPage(url: String, block: (PageUi) -> PageUi) {
        val key = pageKey(url)
        val next = block(pageUi[key] ?: PageUi())
        pageUi = if (next == PageUi()) pageUi - key else pageUi + (key to next)
    }

    /** 这一页是不是已经有内容。有内容就用顶部圆圈，没有才用骨架。 */
    private fun pageShown(url: String): Boolean {
        val key = pageKey(url)
        if (key.startsWith("thread:")) {
            val cur = loadedThreadUrl ?: return false
            return pageKey(cur) == key && threadPage?.posts?.isNotEmpty() == true
        }
        if (key == pageKey(animeUrl) && animePage?.threads?.isNotEmpty() == true) return true
        if (key == pageKey(gameUrl) && gamePage?.threads?.isNotEmpty() == true) return true
        if (key == pageKey(EXPLORE_URL)) {
            val home = exploreHome
            return home != null && (home.feeds.isNotEmpty() || home.groups.isNotEmpty())
        }
        val loaded = loadedForumUrl ?: return false
        if (pageKey(loaded) == key) return forumPage?.threads?.isNotEmpty() == true
        // 同一个板块换标签/换排序：列表还在，沿用旧内容 + 顶部刷新圈，
        // 不再整片清空成骨架（切换标签时的刷新动画就来自这里）。
        val a = boardFidOf(loaded)
        val b = boardFidOf(url)
        return a != null && a == b && forumPage?.threads?.isNotEmpty() == true
    }

    /** 列表地址里的板块 fid，用来判断两次请求是不是同一个板块的不同标签。 */
    private fun boardFidOf(url: String): String? =
        Regex("[?&]fid=(\\d+)").find(url)?.groupValues?.get(1)
            ?: Regex("/forum-(\\d+)-\\d+\\.html").find(url)?.groupValues?.get(1)
            ?: Regex("group-(\\d+)-").find(url)?.groupValues?.get(1)

    /** 这一页开始请求：已有内容走顶部圆圈，空白页走骨架。只改这个地址。 */
    private fun begin(url: String) {
        if (pageShown(url)) {
            editPage(url) { it.copy(refreshing = true, error = null) }
        } else {
            editPage(url) { it.copy(loading = true, error = null) }
        }
    }

    private fun stopBusy(url: String) {
        editPage(url) { it.copy(loading = false, refreshing = false) }
    }

    private fun ok(url: String) {
        editPage(url) { PageUi() }
    }

    private fun fail(url: String, message: String) {
        editPage(url) { PageUi(error = message) }
    }

    private fun gate(url: String, login: Boolean = false, upgrade: Boolean = false) {
        editPage(url) { PageUi(needLogin = login, needUpgrade = upgrade) }
    }

    /** 当前选中的关注项地址（动漫/游戏走各自地址，其余走 followUrl）。 */
    private fun urlOfFollow(e: FollowStore.Entry): String {
        if (e.kind == FollowStore.KIND_ALL) return FollowStore.ALL_URL
        if (e.url.contains("typeid=")) return e.url
        return when {
            e.url.contains("fid=150") -> animeUrl
            e.url.contains("fid=152") -> gameUrl
            else -> e.url
        }
    }

    /** 关注项列表缓存用的归一地址，与 load()/absorbBoard 写入的键保持一致。 */
    private fun followCacheKey(e: FollowStore.Entry): String =
        if (e.kind == FollowStore.KIND_ALL) FollowStore.ALL_URL else normalizedListUrl(urlOfFollow(e))

    private var aggGen = 0
    private var allFollowLoaded = false

    /** 用户通过系统文件管理器选定的日志导出目录（SAF tree uri）与展示用文件夹名。 */
    private var logDirTree by mutableStateOf("")
    private var logDirName by mutableStateOf("")

    private val logDirLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
        val name = Diag.treeDisplayName(this, uri) ?: "导出目录"
        getSharedPreferences("gm", MODE_PRIVATE).edit()
            .putString("logExportTree", uri.toString())
            .putString("logExportDirName", name)
            .commit()
        logDirTree = uri.toString()
        logDirName = name
        // 选好目录后立刻把当前日志导出到该目录。
        runCatching { Diag.saveToTree(this, uri) }
            .onSuccess { toast("日志已导出到 " + name) }
            .onFailure { toast("导出失败：" + (it.message ?: "未知错误")) }
    }

    private fun openLogDirPicker() {
        runCatching { logDirLauncher.launch(null) }
            .onFailure { toast("无法打开文件夹选择器：" + (it.message ?: "未知错误")) }
    }

    /** 关注页「全部关注」：逐个用手机模板拉已关注项的列表，全部完成后一次性合并替换并落盘快照。 */
    private fun loadAllFollow(force: Boolean = true) {
        val entries = follows.filter { it.kind != FollowStore.KIND_ALL }
        val gen = ++aggGen
        if (entries.isEmpty()) {
            homeVm.followAllPage = ForumPage("全部关注", emptyList(), emptyList(), emptyList(), 1, 1)
            SnapshotStore.remove(FollowStore.ALL_URL)
            editPage(FollowStore.ALL_URL) { PageUi() }
            return
        }
        // 没有内存快照时先读本地快照铺底；刷新过程中不动它，直到所有关注项都回来。
        if (homeVm.followAllPage == null) {
            homeVm.followAllPage = SnapshotStore.get(FollowStore.ALL_URL)
        }
        val oldSnapshot = homeVm.followAllPage
        editPage(FollowStore.ALL_URL) { it.copy(refreshing = true, error = null) }
        var remaining = entries.size
        var failed = false
        var finished = false
        val staged = HashMap<String, ForumPage>()
        fun finishAll() {
            if (finished || gen != aggGen) return
            finished = true
            if (staged.isNotEmpty()) {
                homeVm.followPages = homeVm.followPages + staged
            }
            if (failed && oldSnapshot != null) {
                // 有旧快照但本轮有板块失败：保留整份旧快照，不拿半成品拼出不对应的列表。
                Diag.log("follow", "全部关注 刷新未全部成功，保留旧快照")
            } else {
                val merged = buildAllFollowPage()
                if (merged != null) {
                    homeVm.followAllPage = merged
                    if (merged.threads.isEmpty()) SnapshotStore.remove(FollowStore.ALL_URL)
                    else SnapshotStore.put(FollowStore.ALL_URL, merged)
                }
            }
            editPage(FollowStore.ALL_URL) { it.copy(refreshing = false) }
        }
        fun doneOne() {
            remaining--
            if (remaining <= 0) finishAll()
        }
        for (e in entries) {
            val u = followCacheKey(e)
            val cached = homeVm.followPages[u]
            if (!force && cached != null && cached.threads.isNotEmpty()) {
                staged[u] = cached
                doneOne()
                continue
            }
            fetchPage(u, force) { r ->
                runOnUiThread {
                    if (gen != aggGen) return@runOnUiThread
                    r.onSuccess { html ->
                        val page = runCatching {
                            val isUser = Site.isProfileThreadUrl(u)
                            val fp = if (isUser) {
                                Site.parseProfileThreads(
                                    html, uidFromProfileUrl(u),
                                    profileVm.overview?.takeIf { it.uid == uidFromProfileUrl(u) }?.username ?: e.name
                                )
                            } else Site.parseForumPage(html)
                            fp.copy(
                                title = e.name,
                                cats = emptyList(),
                                threads = withCachedThumbs(fp.threads),
                            )
                        }.onFailure { Diag.log("follow", "全部关注 解析失败 name=" + e.name) }.getOrNull()
                        if (page != null) {
                            staged[u] = page
                            // 「全部关注」已统一拉到这一项的最新列表；之后切到它时直接复用，
                            // 不再额外联网刷新一次。
                            followRefreshedOnce.add(u)
                        } else {
                            failed = true
                        }
                    }.onFailure { Diag.log("follow", "全部关注 拉取失败 name=" + e.name); failed = true }
                    doneOne()
                }
            }
        }
    }

    /** 把各关注项的列表合并成一个列表；来源板块写进每条帖子的 board 字段。 */
    private fun buildAllFollowPage(): ForumPage? {
        if (follows.none { it.kind == FollowStore.KIND_ALL }) return null
        val entries = follows.filter { it.kind != FollowStore.KIND_ALL }
        val merged = ArrayList<ThreadItem>()
        val seen = HashSet<String>()
        for (e in entries) {
            val u = followCacheKey(e)
            val page = homeVm.followPages[u] ?: homeVm.boardOf(u) ?: continue
            val label = e.name
            for (t in page.threads) {
                if (!seen.add(t.tid)) continue
                merged.add(t.copy(board = label, boardUrl = Site.boardListUrl(u)))
            }
        }
        return sortAllFollow(ForumPage("全部关注", emptyList(), merged, emptyList(), 1, 1))
    }

    private fun sortAllFollow(page: ForumPage): ForumPage {
        val sorted = if (homeVm.followAllByReply) {
            page.threads.sortedWith(
                compareByDescending<ThreadItem> { it.replies.toIntOrNull() ?: -1 }
                    .thenByDescending { it.tid.toLongOrNull() ?: 0L }
            )
        } else {
            page.threads.sortedByDescending { it.tid.toLongOrNull() ?: 0L }
        }
        return page.copy(threads = sorted)
    }

    private fun currentFollowUrl(): String {
        val e = follows.getOrNull(followIndex) ?: return animeUrl
        // 带 typeid 的是板块下的细分标签，必须原样使用；以前这里无条件按 fid 映射成
        // animeUrl/gameUrl，结果关注标签变成了关注整个板块。
        if (e.url.contains("typeid=")) return e.url
        return when {
            e.url.contains("fid=150") -> animeUrl
            e.url.contains("fid=152") -> gameUrl
            else -> e.url
        }
    }

    /** 当前关注项的列表页。 */
    private fun currentFollowPage(): ForumPage? = when {
        currentFollowUrl().contains("typeid=") -> followPage
        currentFollowUrl().contains("fid=150") -> animePage
        currentFollowUrl().contains("fid=152") -> gamePage
        else -> followPage
    }

    /** 当前关注项的名称，顶栏标题用。 */
    private fun currentFollowTitle(): String =
        follows.getOrNull(followIndex)?.name ?: "关注"

    /** 横划 Pager 用：第 i 个关注项的实际列表地址。 */
    private fun followUrlAt(i: Int): String {
        val e = follows.getOrNull(i) ?: return animeUrl
        if (e.url.contains("typeid=")) return e.url
        return when {
            e.url.contains("fid=150") -> animeUrl
            e.url.contains("fid=152") -> gameUrl
            else -> e.url
        }
    }

    /** 横划 Pager 用：第 i 个关注项当前已解析的列表。 */
    private fun followPageAt(i: Int): ForumPage? =
        when (followUrlAt(i)) {
            animeUrl -> animePage
            gameUrl -> gamePage
            else -> if (i == followIndex) followPage else null
        }

    /** 冷启动拉论坛目录失败时，文案落到当前首页板块，不另造一个全局错误。 */
    private fun homeBoardUrl(): String = when (homeTab) {
        FOLLOW_TAB -> currentFollowUrl()
        EXPLORE_TAB -> EXPLORE_URL
        else -> animeUrl
    }

    private fun loadHome() {
        val url = if (homeAlt) SITE else SITE + "forum.php"
        fetchPage(url) { r ->
            runOnUiThread {
                r.onSuccess { html ->
                    lastHtml = html
                    refreshLogin(html)
                    val list = Site.parseForums(html)
                    if (list.isEmpty()) {
                        if (!homeWarmed) {
                            homeWarmed = true
                            warmUpForum()
                        } else if (!homeAlt) {
                            // 再试站点根地址（门户/论坛入口不同模板）
                            homeAlt = true
                            loadHome()
                        } else {
                            dumpHtml("home")
                            fail(homeBoardUrl(), "版块解析到 0 个 · " + pageDiag(html))
                        }
                    } else {
                        forums = list
                    }
                }.onFailure {
                    if (!homeWarmed) {
                        homeWarmed = true
                        warmUpForum()
                    } else {
                        fail(homeBoardUrl(), it.message ?: "加载失败")
                    }
                }
            }
        }
    }

    /** 把最近一次取到的原始 HTML 导出到「下载」，方便排查解析问题 */
    private fun dumpHtml(tag: String) {
        val html = lastHtml
        if (html.isBlank()) {
            toast("还没取到页面内容")
            return
        }
        runCatching {
            val name = "gamemale-" + tag + ".html"
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/html")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("无法创建文件")
                contentResolver.openOutputStream(uri)?.use {
                    it.write(html.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("无法写入文件")
            } else {
                @Suppress("DEPRECATION")
                java.io.File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    name
                ).writeText(html)
            }
            toast("已导出到 下载/" + name + "，把它发给我")
        }.onFailure { toast("导出失败：" + (it.message ?: "")) }
    }

    private fun dumpText(name: String, text: String) {
        runCatching {
            val file = "gamemale-" + name + ".html"
            runCatching {
                val dir = getExternalFilesDir(null) ?: filesDir
                java.io.File(dir, file).writeText(text)
            }
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, file)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/html")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return
                contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }
        }
    }

    private fun pageDiag(html: String): String {
        val title = Regex("<title>(.*?)</title>", setOf(RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1)?.trim()?.take(40) ?: "无标题"
        val tag = if (html.contains("fl_g")) "含版块节点" else "无版块节点"
        return "「" + title + "」" + html.length + "字节·" + tag
    }

    /** 隐藏 WebView 被拦时，用可见的 WebView 过一次站点校验（Cookie/证书落到同一个 CookieManager） */
    private fun warmUpForum() {
        toast("正在通过站点校验，稍等一下…")
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.setBackgroundColor(android.graphics.Color.WHITE)
        val dialog = Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar)
        val container = FrameLayout(this)
        container.addView(web, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dialog.setContentView(container)
        var closed = false
        fun closeAndRetry() {
            if (closed) return
            closed = true
            runCatching {
                (web.parent as? ViewGroup)?.removeView(web)
                web.destroy()
            }
            runCatching { dialog.dismiss() }
            loadHome()
        }
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                view.postDelayed({ closeAndRetry() }, 900)
            }
        }
        dialog.setOnDismissListener {
            runCatching {
                (web.parent as? ViewGroup)?.removeView(web)
                web.destroy()
            }
            if (!closed) {
                closed = true
                loadHome()
            }
        }
        dialog.show()
        web.loadUrl(SITE + "forum.php")
    }

    /**
     * 当前列表。搜索和二级页只更新 forumPage；
     * 首页两个版块在回到顶层时才写回各自的 tab，避免把首页冲掉。
     */
    private fun showForum(url: String, page: ForumPage?) {
        forumPage = page
        homeVm.absorbBoard(routes.top == AppRoute.Home, url, page)
        // 旧版本存下的标签关注只有标签名；拿到板块名后补成「板块名 - 标签名」。
        if (!url.contains("typeid=") && !url.contains("search.php")) {
            runCatching {
                val title = page?.title?.trim().orEmpty()
                val fid = boardFidOf(url) ?: return@runCatching
                if (title.isBlank() || title.length > 20 || !HistoryTitle.usable(title)) return@runCatching
                var changed = false
                val next = follows.map { e ->
                    if (e.kind == "tag" && boardFidOf(e.url) == fid && !e.name.contains(" - ")) {
                        changed = true
                        e.copy(name = title + " - " + Site.cleanCatName(e.name))
                    } else e
                }
                if (changed) {
                    // 落盘放后台，别在解析回主线程时同步写文件
                    val migrated = next
                    Thread {
                        FollowStore.reorder(this, migrated)
                        runOnUiThread { follows = FollowStore.withAll(migrated) }
                    }.start()
                }
            }
        }
    }

    private fun boardOf(url: String): ForumPage? = homeVm.boardOf(url)

    private fun prevCats(url: String): List<CatTab> {
        val page = when (routes.top) {
            AppRoute.Home -> when {
                url.contains("search.php") -> forumPage
                homeTab == FOLLOW_TAB -> currentFollowPage()
                else -> forumPage
            }
            else -> forumPage
        }
        return page?.cats ?: emptyList()
    }

    /** 首页 Pager 停稳后加载这一页的数据。已经压着详情时底栏不在，这里直接忽略。 */
    private fun selectRootTab(index: Int) {
        if (routes.top != AppRoute.Home) return
        if (homeTab == index) return
        homeTab = index
        threadPage = null
        when (index) {
            FOLLOW_TAB -> openFollowBoard()
            EXPLORE_TAB -> openExplore()
            else -> {
                watchLater = WatchStore.load(this)
                history = HistoryStore.load(this)
                ensureMyProfile()
                checkNewMessages()
            }
        }
    }

    /** 探索首页：先铺上次的电脑版首页，这次进程里第一次进来再联网刷新。 */
    private fun openExplore() {
        if (exploreHome == null) restoreExploreSnapshot()
        if (!exploreOpened || exploreHome == null) {
            exploreOpened = true
            loadExplore(fresh = false)
        }
    }

    private fun exploreFile() = File(filesDir, "explore.html")

    private fun restoreExploreSnapshot() {
        Thread {
            val html = runCatching {
                val f = exploreFile()
                if (!f.isFile || f.length() < 1000) null else f.readText()
            }.getOrNull() ?: return@Thread
            val parsed = runCatching { Site.parseExploreHome(html) }.getOrNull() ?: return@Thread
            if (parsed.feeds.isEmpty() && parsed.groups.isEmpty()) return@Thread
            runOnUiThread {
                if (exploreHome == null) {
                    exploreHome = withStoredThumbs(parsed)
                    prefetchExplore()
                }
            }
        }.start()
    }

    private fun loadExplore(fresh: Boolean) {
        val url = EXPLORE_URL
        if (statusOf(url).loading || statusOf(url).refreshing) return
        if (fresh) {
            prefetchToken++
            gatedBoardNames.clear()
            gatedBoardFids.clear()
            gatedTids.clear()
            threadHints = emptyMap()
            boardPayHtml.clear()
            fetcher.dropPending()
        }
        begin(url)
        // 发现页用的是桌面版首页（几百 KB、大量脚本与图片）。以前走 WebView 抓取，
        // 渲染进程扛不住时会把整个进程一起带走：日志里只剩一条「排队」，4 秒后进程重启，
        // 既没有异常也没有 ANR 栈。这里改成纯 HTTP 直连（带同一套 Cookie），
        // 不启动 WebView 就不存在渲染进程崩溃连带主进程的问题。
        Diag.log("explore", "直连抓取 " + url)
        HttpFetch.get(url) { r ->
            runOnUiThread {
                r.onSuccess { html ->
                    Thread {
                        val parsed = runCatching { Site.parseExploreHome(html) }.getOrElse { e ->
                            runOnUiThread {
                                if (exploreHome != null) {
                                    stopBusy(url)
                                    toast("刷新失败，列表保持不变")
                                } else {
                                    fail(url, "解析失败：" + (e.message ?: e.javaClass.simpleName))
                                }
                            }
                            return@Thread
                        }
                        runOnUiThread {
                            if (parsed.feeds.isEmpty() && parsed.groups.isEmpty()) {
                                val challenge = html.contains("Just a moment") ||
                                    html.contains("challenges.cloudflare.com") ||
                                    html.contains("turnstile")
                                if (exploreHome != null) {
                                    stopBusy(url)
                                    toast(if (challenge) "站点安全验证未通过" else "刷新失败，列表保持不变")
                                } else if (!loggedIn && !challenge && isLoginRequired(html)) {
                                    gate(url, login = true)
                                } else {
                                    fail(
                                        url,
                                        if (challenge) "站点安全验证未通过，点重试再来一次"
                                        else "首页没有解析到内容，点重试再来一次"
                                    )
                                }
                                return@runOnUiThread
                            }
                            exploreHome = withStoredThumbs(parsed)
                            ok(url)
                            prefetchExplore()
                            Thread {
                                runCatching { exploreFile().writeText(html) }
                            }.start()
                        }
                    }.start()
                }.onFailure {
                    val reason = it.message ?: "加载失败"
                    if (reason.contains("Cloudflare")) {
                        stopBusy(url)
                        openVerify(url)
                        return@onFailure
                    }
                    if (exploreHome != null) {
                        stopBusy(url)
                        toast("刷新失败，列表保持不变")
                    } else {
                        fail(url, reason + "（可以再试一次）")
                    }
                }
            }
        }
    }

    /** 长按底栏「和谐动漫 / 和谐游戏」：把对应列表里已加载的未读帖一次标为已读。 */
    private fun markAllRead(tab: Int) {
        Diag.log("nav", "long press mark all read tab=" + tab)
        val ids = when (tab) {
            FOLLOW_TAB -> {
                val page = if (follows.getOrNull(followIndex)?.kind == FollowStore.KIND_ALL) {
                    homeVm.followAllPage?.let { sortAllFollow(it) } ?: buildAllFollowPage()
                } else currentFollowPage()
                page?.threads
                    ?.filter { !ContentPrefs.hit(it.title, blockedWords) }
                    ?.mapNotNull { it.tid.toLongOrNull() }
                    ?.filter { it > 0 }
                    ?.toSet()
                    .orEmpty()
            }
            EXPLORE_TAB -> {
                if (exploreHome == null) {
                    toast("列表还没加载好")
                    return
                }
                val feed = exploreHome?.feeds?.getOrNull(exploreFeed)
                if (feed == null) {
                    toast("当前是版块目录")
                    return
                }
                feed.threads
                    .filter { !ContentPrefs.hit(it.title, blockedWords) }
                    .mapNotNull { it.tid.toLongOrNull() }
                    .filter { it > 0 }
                    .toSet()
            }
            else -> return
        }
        if (ids.isEmpty()) {
            toast("列表还没加载好")
            return
        }
        val unread = ids - readTids
        if (unread.isEmpty()) {
            toast("当前列表没有未读帖子")
            return
        }
        readTids = ReadStore.markAll(this, unread)
        toast("已标记 " + unread.size + " 篇为已读")
    }

    /** 关注页当前选中项：有缓存铺缓存，没有再去拉。 */
    private fun openFollowBoard() {
        val e = follows.getOrNull(followIndex)
        if (e?.kind == FollowStore.KIND_ALL) {
            // 进入「全部关注」时只在本次进程还没合并过时自动拉一遍；之后回来只铺已有内容，
            // 要更新由下拉刷新或右上角刷新触发。
            loadAllFollow(force = !allFollowLoaded)
            allFollowLoaded = true
            return
        }
        // 冷启动后第一次进某个关注项要联网刷新；之后再进来只铺已有内容，不再打扰。
        openRootBoard(currentFollowUrl(), e?.name ?: "关注", refreshOnce = true)
    }

    private fun selectFollow(index: Int) {
        if (index !in follows.indices) return
        if (index == followIndex) return
        val fromAll = follows.getOrNull(followIndex)?.kind == FollowStore.KIND_ALL
        followIndex = index
        followPage = null
        val next = follows.getOrNull(index)
        if (fromAll && next != null && next.kind != FollowStore.KIND_ALL) {
            // 从「全部关注」切入单个关注项：全部关注刷新时已经把各项最新列表合并过，
            // 这里直接铺对应缓存，不再触发一次网络刷新。
            followRefreshedOnce.add(followCacheKey(next))
        }
        openFollowBoard()
    }

    private fun toggleFollow(name: String, url: String, icon: String = "", kind: String = "board") {
        val was = FollowStore.isFollowed(this, url)
        val curKey = follows.getOrNull(followIndex)?.key
        val cleanName = if (kind == "tag") Site.cleanCatName(name) else name.trim()
        follows = if (was) FollowStore.remove(this, url) else FollowStore.add(this, cleanName, url, icon, kind)
        // 新关注项插在最前面，原来选中的那一项索引会后移；按 key 重新定位，
        // 分段器、顶栏切换按钮和列表内容才对得上。
        val ni = curKey?.let { k -> follows.indexOfFirst { it.key == k } } ?: -1
        followIndex = when {
            ni >= 0 -> ni
            followIndex > follows.lastIndex -> follows.lastIndex.coerceAtLeast(0)
            else -> followIndex
        }
        if (follows.getOrNull(followIndex)?.kind == FollowStore.KIND_ALL) {
            loadAllFollow(force = false)
        }
        toast(if (was) "已取消关注「" + cleanName + "」" else "已关注「" + cleanName + "」")
    }

    /** 版块列表排序：false 发布时间 / true 回复时间。改地址重新拉一次。 */
    private fun sortForum(byReply: Boolean) {
        val forum = routes.top as? AppRoute.Forum
        if (forum != null) {
            val target = Site.reorderBoardUrl(forum.url, byReply)
            if (target == forum.url) return
            prefetchToken++
            fetcher.dropPending()
            routes.replaceTop(AppRoute.Forum(target, forum.title, forum.icon), NavArrival.InPlace)
            load(target, fresh = true)
            return
        }
        // 关注页「全部关注」：合并列表直接在本地重排，不再联网。
        if (routes.top == AppRoute.Home && homeTab == FOLLOW_TAB &&
            follows.getOrNull(followIndex)?.kind == FollowStore.KIND_ALL
        ) {
            homeVm.followAllByReply = byReply
            return
        }
        // 关注页没有压路由栈，排序同样换地址重载；顺手把当前关注项的地址归位，
        // 这样 forumUrl() 的响应校验和 UI 上显示的地址不会对不上而被丢弃。
        val base = currentFollowUrl()
        val target = Site.reorderBoardUrl(base, byReply)
        if (target == base) return
        prefetchToken++
        fetcher.dropPending()
        homeVm.absorbBoard(true, target, boardOf(base))
        load(target, fresh = true)
    }

    /** 切到动漫或游戏根页面：有缓存就铺上，没有再去拉。 */
    private fun openRootBoard(url: String, title: String, refreshOnce: Boolean = false) {
        // 列表请求会被补上 orderby / mobile 参数，快照必须用同一把键；否则重启后
        // 切到另一个板块时 forumPage 还停在上一个板块，快照就不会铺屏。
        val key = normalizedListUrl(url)
        // refreshOnce：本次进程里这一项还没刷过才联网，之后回到它只铺内容。
        val shouldRefresh = !refreshOnce || followRefreshedOnce.add(key)
        val cached = homeVm.followPages[key] ?: forumCache[key] ?: SnapshotStore.get(key) ?: boardOf(key)
        if (cached != null && cached.threads.isNotEmpty()) {
            showForum(key, cached.copy(title = title))
            loadedForumUrl = key
            loadedForumTitle = title
            // 缺口：缓存的列表快照可能没带标签栏，先从桌面版补一次标签。
            fillCatsIfEmpty(key)
            if (shouldRefresh) load(url)
            return
        }
        forumPage = null
        load(url)
    }

    /**
     * 移动版模板没有标签栏，快照里也就没有标签。
     * 从快照进板块时补抓一次桌面版首页，只取标签行，拿到就写回缓存与快照。
     */
    private fun fillCatsIfEmpty(url: String) {
        val cur = forumCache[url] ?: return
        if (cur.cats.isNotEmpty()) return
        if (!url.contains("mod=forumdisplay") || url.contains("typeid=")) return
        val desktop = url.replace("mobile=yes", "mobile=no")
        if (desktop == url) return
        HttpFetch.get(desktop) { r ->
            val cats = r.getOrNull()?.let { Site.parseCatsFromHtml(it) } ?: emptyList()
            if (cats.isEmpty()) return@get
            runOnUiThread {
                val now = forumCache[url] ?: return@runOnUiThread
                if (now.cats.isNotEmpty()) return@runOnUiThread
                val merged = now.copy(cats = mergeCats(emptyList(), cats))
                forumPage = if (forumPage === now) merged else forumPage
                homeVm.absorbBoard(routes.top == AppRoute.Home, url, merged)
                forumCache[url] = merged
                SnapshotStore.put(url, merged)
                Diag.log("load", "补齐标签(快照) " + cats.size + " url=" + url)
            }
        }
    }

    /** 版块列表补上手机模板参数。已带 mobile= 的地址（包括详情用的 mobile=no）不动。 */
    private fun mobileListUrl(raw: String): String {
        if (!raw.contains("mod=forumdisplay") || raw.contains("mobile=")) return raw
        return raw + "&mobile=yes"
    }

    /** 与 load() 完全一致的列表键，供内存/快照读写共用。 */
    private fun normalizedListUrl(raw: String): String {
        val withSort = if (raw.contains("mod=forumdisplay") && !raw.contains("orderby="))
            raw + "&orderby=dateline" else raw
        return mobileListUrl(withSort)
    }

    /**
     * 只读页面走直连 HTTP。验证页、登录失效后的挑战页再回退隐藏 WebView。
     * 回复/评分/投票提交仍走隐藏 WebView，不经过这里。
     */
    private fun fetchPage(url: String, fresh: Boolean = false, cb: (Result<String>) -> Unit) {
        HttpFetch.getPage(url, fresh) { r ->
            val html = r.getOrNull()
            val challenge = html != null && Site.isChallengeHtml(html)
            if (challenge || r.isFailure) {
                if (loginPage) {
                    cb(r)
                    return@getPage
                }
                Diag.log(
                    "http",
                    (if (challenge) "直连遇到验证页" else "直连失败") +
                        "，回退 WebView url=" + url +
                        (r.exceptionOrNull()?.message?.let { " err=$it" } ?: "")
                )
                fetcher.fetch(url, fresh, cb)
                return@getPage
            }
            cb(r)
        }
    }

    private fun load(rawUrl: String, fresh: Boolean = false) {
        val url = normalizedListUrl(rawUrl)
        // 同一地址 600ms 内只发一次，fresh 也不例外：刷新按钮连点、页面状态回写
        // 触发的重复请求都会打满取页队列（日志里出现过 2ms 一轮的 [load] fail 循环）。
        val nowMs = System.currentTimeMillis()
        val last = loadCooldown[url] ?: 0L
        if (nowMs - last < 600L) {
            Diag.log("load", "冷却中丢弃 url=" + url)
            return
        }
        loadCooldown[url] = nowMs
        if (forumSurface() && forumPage == null) {
            val snap = forumCache[url] ?: SnapshotStore.get(url)
            if (snap != null) {
                Diag.log("load", "先用磁盘快照铺屏 threads=" + snap.threads.size)
                showForum(url, snap.copy(cats = mergeCats(emptyList(), snap.cats), title = forumTitle()))
            }
        }
        // 只标记这一页：已有内容用顶部圆圈，空白页用骨架。
        begin(url)
        Diag.log("load", "start nav=" + routes.top + " url=" + url)
        if (forumSurface() && loadedForumUrl != url) retryCount = 0
        if (forumSurface()) {
            loadedForumUrl = url
            loadedForumTitle = forumTitle()
        }
        runCatching { fetchPage(url, fresh) { r ->
            runOnUiThread {
                editPage(url) { it.copy(loading = false) }
                r.onSuccess { html ->
                    lastHtml = html
                    if (url.contains("search.php")) {
                        val issue = Site.searchIssue(html)
                        if (issue is Site.SearchIssue.Limited) {
                            fail(url, Site.searchLimitMessage(issue.seconds))
                            return@onSuccess
                        }
                    }
                    runCatching {
                        refreshLogin(html)
                        when (val top = routes.top) {
                            is AppRoute.Thread -> {
                                if (!sameTarget(top.url, url)) {
                                    Diag.log("load", "丢弃过期帖子响应 url=" + url + " 当前=" + top.url)
                                    stopBusy(url)
                                    return@onSuccess
                                }
                                // 650KB 页面的 jsoup 解析和落盘都放后台，UI 先把已有内容铺出来
                                applyThreadHtml(html, url)
                            }
                            AppRoute.Home, is AppRoute.Forum -> {
                                if (top == AppRoute.Home && homeTab > 1) {
                                    stopBusy(url)
                                    return@onSuccess
                                }
                                val pageUrl = forumUrl().orEmpty()
                                if (!sameTarget(pageUrl, url)) {
                                    Diag.log("load", "丢弃过期响应 url=" + url + " 当前=" + pageUrl)
                                    stopBusy(url)
                                    return@onSuccess
                                }
                                loadedForumUrl = url
                                loadedForumTitle = forumTitle()
                                // 群组讨论区无权访问时，站点会提示并给出 group-{fid}-1.html。
                                // 先改去群组首页，不要把这张提示页误判成「页面没有完整加载」。
                                val deniedHome = Site.groupHomeFromDenied(html)
                                if (deniedHome != null && boardFidOf(url) != null &&
                                    boardFidOf(url) == boardFidOf(deniedHome) &&
                                    !url.contains("group-")
                                ) {
                                    Diag.log("load", "群组无权访问讨论区，改去首页 " + deniedHome)
                                    retargetForum(deniedHome, forumTitle())
                                    load(deniedHome)
                                    return@onSuccess
                                }
                                // 页面结构校验：冷启动网络差时站点可能只回了 2KB 异常页/验证页，
                                // 这种既不是「未登录」也不是「空版块」，应报加载失败而不是误导用户去登录。
                                val looksForumPage = html.contains("threadlisttableid") ||
                                    html.contains("normalthread_") || html.contains("separatorline") ||
                                    html.contains("threadListTit") || html.contains("id=\"gh\"") ||
                                    html.contains("bm_c xld") || html.contains("id=\"messagetext\"")
                                val challengePage = html.contains("Just a moment") ||
                                    html.contains("请稍候") || html.contains("challenges.cloudflare.com") ||
                                    html.contains("turnstile")
                                // 正常版块页 150KB+，游客提示页也有 40KB+；2KB 级别的一定是异常页。
                                // 这类页面里也可能残留 threadlisttableid 模板字样，所以不能只看结构标记。
                                if (url.contains("mod=forumdisplay") &&
                                    (html.length < 20_000 || (!looksForumPage && html.length < 60_000))
                                ) {
                                    Diag.log(
                                        "load",
                                        "页面不完整 bytes=" + html.length + " challenge=" + challengePage +
                                            " url=" + url
                                    )
                                    fail(
                                        url,
                                        if (challengePage)
                                            "站点安全验证未通过（网络不稳时常见），点重试再来一次"
                                        else
                                            "页面没有完整加载（网络中断或站点返回异常页），点重试再来一次"
                                    )
                                    return@onSuccess
                                }
                                if (!loggedIn && !challengePage && isLoginRequired(html)) {
                                    Diag.log("load", "未登录且需要登录 url=" + url)
                                    gate(url, login = true)
                                    showForum(url, Site.parseForumPage(html).copy(title = forumTitle()))
                                    return@onSuccess
                                }
                                editPage(url) { it.copy(needLogin = false) }
                                if (isGroupBlocked(html)) {
                                    Diag.log("load", "用户组等级不足 url=" + url)
                                    gate(url, upgrade = true)
                                    showForum(url, Site.parseForumPage(html).copy(title = forumTitle()))
                                    return@onSuccess
                                }
                                editPage(url) { it.copy(needUpgrade = false) }
                                var fp = parseListHtml(html, url)
                                // 未登录时版块页是一条"游客无权查看"的短页（~46KB，没有任何帖子行），
                                // 不依赖具体文案，直接按"没登录 + 列表为空"判定
                                if (fp.threads.isEmpty() && !loggedIn && url.contains("mod=forumdisplay")) {
                                    Diag.log("load", "未登录，列表为空，提示登录 url=" + url)
                                    gate(url, login = true)
                                    showForum(url, fp.copy(title = forumTitle()))
                                    return@onSuccess
                                }
                                if (url.contains("search.php") && fp.threads.isEmpty()) {
                                    val issue = Site.searchIssue(html)
                                    if (issue is Site.SearchIssue.Limited) {
                                        fail(url, Site.searchLimitMessage(issue.seconds))
                                        return@onSuccess
                                    }
                                    // 站点已经写明没有匹配时，直接给空结果，不再猜成限流。
                                    if (issue is Site.SearchIssue.NoMatch || Site.searchPageSettled(html)) {
                                        retryCount = 0
                                        dumpText("search-empty", html)
                                        showForum(url, fp.copy(title = forumTitle()))
                                        ok(url)
                                        return@onSuccess
                                    }
                                    // 页面还不完整时再取一次；仍空就按无结果处理。
                                    if (retryCount < 1) {
                                        retryCount++
                                        window?.decorView?.postDelayed({ load(url) }, 700L)
                                        return@onSuccess
                                    }
                                    retryCount = 0
                                    dumpText("search-empty", html)
                                    showForum(url, fp.copy(title = forumTitle()))
                                    ok(url)
                                    return@onSuccess
                                }
                                if (fp.threads.isEmpty() && url.contains("typeid=") && !url.contains("search.php")) {
                                    // 分类参数失效时，退回不带 typeid 的版块页再抓一次
                                    val base = Regex("(https?://[^&]+mod=forumdisplay&fid=\\d+)").find(url)?.groupValues?.get(1)
                                    if (base != null) {
                                        val tid2 = Regex("fid=(\\d+)").find(base)?.groupValues?.get(1)
                                        val baseUrl = base + "&filter=dateline&orderby=dateline"
                                        dumpText("forum-empty", html)
                                        if (tid2 != null && forumSurface() && forumUrl() != baseUrl) {
                                            Diag.log("load", "分类为空，回退 " + baseUrl)
                                            retargetForum(baseUrl, forumTitle())
                                            load(baseUrl)
                                            return@onSuccess
                                        }
                                    }
                                }
                                fp = fp.copy(threads = withCachedThumbs(fp.threads))
                                ok(url)
                                Diag.log("load", "forum ok threads=" + fp.threads.size + " bytes=" + html.length + " url=" + url)
                                // 已缓存的板块标签一般是固定的：刷新帖子列表时沿用缓存标签，
                                // 不再每次都拿电脑版 UA 重抓一遍标签。
                                val cachedCats = forumCache[url]?.cats ?: prevCats(url)
                                val mergedCats = mergeCats(cachedCats, fp.cats)
                                val shown = fp.copy(cats = mergedCats)
                                showForum(url, shown)
                                forumCache[url] = shown
                                SnapshotStore.put(url, shown)
                                if (forumCache.size > 6) forumCache.remove(forumCache.keys.first())
                                // 不再顺手在后台刷新另一个板块：冷启动与日常刷新都只动当前板块，
                                // 另一个板块等用户真正切过去时再取
                                // 移动版模板没有标签栏，首次进入就会缺这一排。补一次桌面版，
                                // 只拿标签，不影响正文；拿到后写回缓存和快照，二次进入直接就有。
                                if (mergedCats.isEmpty() && url.contains("mod=forumdisplay") &&
                                    !url.contains("typeid=") && fp.threads.isNotEmpty()
                                ) {
                                    val desktop = url.replace("mobile=yes", "mobile=no")
                                    HttpFetch.get(desktop) { cr ->
                                        val cats = cr.getOrNull()?.let { Site.parseCatsFromHtml(it) }
                                            ?: emptyList()
                                        if (cats.isNotEmpty()) runOnUiThread {
                                            val cur = forumCache[url] ?: return@runOnUiThread
                                            if (cur.cats.isEmpty()) {
                                                val merged = cur.copy(
                                                    cats = mergeCats(prevCats(url), cats)
                                                )
                                                showForum(url, merged)
                                                forumCache[url] = merged
                                                SnapshotStore.put(url, merged)
                                                Diag.log("load", "补齐标签 " + cats.size + " url=" + url)
                                            }
                                        }
                                    }
                                }
                                if (fp.threads.isEmpty()) {
                                    // 兜底：有些老地址（forum-138-1.html）打开其实是帖子页。
                                    // 但列表地址本身绝不能走这条路——取页偶尔会残留上一篇帖子页
                                    // （日志：fid=138 回来 631899 字节、threads=0，正好是刚才那篇帖子的大小），
                                    // 那样就会把「勋章博物馆」误开成一篇不相关的帖子。
                                    val looksThreadUrl = url.contains("viewthread") ||
                                        Regex("thread-\\d+-\\d+-\\d+").containsMatchIn(url)
                                    val tp = Site.parseThread(html)
                                    if (tp.posts.isNotEmpty() && looksThreadUrl) {
                                        showThread(url, tp)
                                        showAsThread(url, tp.subject)
                                    } else if (tp.posts.isNotEmpty()) {
                                        Diag.log("load", "列表页疑似取到旧帖子页，按空列表处理 url=" + url)
                                    }
                                }
                            }
                            else -> {
                                forums = Site.parseForums(html)
                                ok(url)
                            }
                        }
                    }.onFailure {
                        fail(url, "解析失败：" + (it.message ?: it.javaClass.simpleName))
                    }
                    if (forumSurface()) forumPage?.let { prefetchThumbs(it) }
                }.onFailure {
                    val reason = it.message ?: it.javaClass.simpleName
                    Diag.log("load", "fail url=" + url + " reason=" + reason)
                    if (reason == "登录中") {
                        stopBusy(url)
                        return@onFailure
                    }
                    if (reason.contains("请求太密集") || reason.contains("队列已满")) {
                        retryCount = 0
                        loadCooldown[url] = System.currentTimeMillis()
                        fail(url, reason + "，稍后再试")
                        return@onFailure
                    }
                    if (reason.contains("Cloudflare")) {
                        stopBusy(url)
                        openVerify(url)
                        return@onFailure
                    }
                    val topThread = routes.top as? AppRoute.Thread
                    if (topThread != null && sameTarget(topThread.url, url) &&
                        (reason.contains("支付") || reason.contains("金币") ||
                            reason.contains("密码") || reason.contains("转到了其他页面"))
                    ) {
                        retryCount = 0
                        fail(url, Site.cleanGateMessage(reason))
                        return@onFailure
                    }
                    if (topThread != null && sameTarget(topThread.url, url) &&
                        (reason.contains("删除") || reason.contains("审核") ||
                            reason.contains("不存在") || reason.contains("不是目标帖子"))
                    ) {
                        // 帖子没了：不写浏览记录，把之前可能记下的那条也删掉。
                        // 「拿到的不是目标帖子」在删帖/审核时也会反复出现（站点只回异常页），
                        // 不能无限重试，直接给明确提示并清掉记录。
                        tidOf(topThread.url)?.toLongOrNull()?.let { tid ->
                            history = HistoryStore.remove(this, tid)
                        }
                        fail(url, "这篇帖子可能已被删除或正在审核，无法查看\n可以复制链接到浏览器确认，或稍后再试")
                        retryCount = 0
                        return@onFailure
                    }
                    if (forumSurface() && retryCount < 1) {
                        retryCount++
                        stopBusy(url)
                        // 退开 700ms 再重试，否则会被 load() 的 600ms 冷却直接丢掉。
                        window?.decorView?.postDelayed({ load(url) }, 700L)
                    } else {
                        retryCount = 0
                        fail(url, (it.message ?: "加载失败") + "（可以下拉再试一次）")
                    }
                }
            }
        } }.onFailure {
            fail(url, "打不开这个页面：" + (it.message ?: ""))
        }
    }

    /**
     * 明确交给「别的」浏览器打开：
     * 本站帖子链接命中我们的深链（且系统默认「在应用内打开支持的链接」），
     * 直接 ACTION_VIEW 会被路由回自己，这里按包名挑一个真正的浏览器。
     */
    private fun openInBrowser(url: String) {
        val uri = Uri.parse(url)
        fun view(target: Uri, pkg: String? = null): Intent {
            return Intent(Intent.ACTION_VIEW, target).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                if (pkg != null) setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        fun open(pkg: String): Boolean {
            return runCatching { startActivity(view(uri, pkg)) }.isSuccess
        }

        // 直接用原始 https 解析默认浏览器。之前用 http 探测，部分浏览器只注册了
        // https，系统就误判成“没有可用应用”，只剩一个空选择面板。
        val direct = view(uri)
        val def = packageManager.resolveActivity(direct, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        val defPkg = def?.activityInfo?.packageName
        val candidates = packageManager.queryIntentActivities(direct, 0)
            .map { it.activityInfo.packageName }
            .filter { it != packageName && it != "android" }
            .distinct()
        Diag.log("browser", "default=" + defPkg + " candidates=" + candidates.joinToString(","))
        // 1) 默认浏览器：显式指定包名，避免 App Link 又把链接路由回自己
        if (defPkg != null && defPkg != packageName && defPkg != "android" && open(defPkg)) return
        // 2) 没有默认但有唯一候选，直接交给它
        if (candidates.size == 1 && open(candidates[0])) return

        // 3) 多浏览器或无默认时，只列真正的浏览器，排除自己
        val chooser = Intent.createChooser(view(uri), "选择浏览器")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(
                Intent.EXTRA_EXCLUDE_COMPONENTS,
                arrayOf(ComponentName(packageName, MainActivity::class.java.name))
            )
        if (runCatching { startActivity(chooser) }.isSuccess) return
        toast("没能调起浏览器，请检查默认应用设置")
    }

    /** 帖子页手动刷新：重抓正文并保留当前页，失败只提示。quiet 用于投票后刷新，不弹加载弹窗。 */
    private fun reloadThread(url: String, quiet: Boolean = false, onDone: ((Boolean) -> Unit)? = null) {
        Diag.log("thread", "手动刷新 " + url)
        val refreshKey = if (quiet) null else "refresh:" + pageKey(url) + ":" + System.nanoTime()
        if (refreshKey != null) threadVm.refreshKey = refreshKey
        val keep = threadPage
        fetchPage(url, fresh = true) { r ->
            runOnUiThread {
              try {
                r.onSuccess { html ->
                    if (!looksLikeThread(html)) {
                        val notice = Site.parseThreadNotice(html)?.message
                        toast(if (notice != null) "刷新失败：$notice" else "刷新失败：这次没拿到正文，稍后再试")
                        onDone?.invoke(false)
                        return@onSuccess
                    }
                    val tp = Site.parseThread(html)
                    if (tp.posts.isEmpty()) {
                        val notice = Site.parseThreadNotice(html)?.message
                        toast(if (notice != null) "刷新失败：$notice" else "刷新失败：页面里没有楼层")
                        onDone?.invoke(false)
                        return@onSuccess
                    }
                    showThread(url, tp)
                    lastHtml = html
                    editPage(url) { it.copy(error = null) }
                    tidOf(url)?.let { cache.save(it, tp.subject, tp.lastEdit, html) }
                    refreshCacheStats()
                    prefetchThreadImages(tp)
                    if (!quiet) toast("正文已刷新")
                    onDone?.invoke(true)
                }.onFailure {
                    if (keep != null) showThread(url, keep) else threadPage = null
                    toast("刷新失败：" + (it.message ?: ""))
                    onDone?.invoke(false)
                }
              } finally {
                if (refreshKey != null && threadVm.refreshKey == refreshKey) threadVm.refreshKey = null
              }
            }
        }
    }

    /** 提交 Discuz 投票。成功或「已经投过票」都静默刷新正文，把得票条拉回来。 */
    private fun sendVote(poll: ThreadPoll, optionIds: List<String>, done: (VoteUi) -> Unit) {
        if (!loggedIn) {
            toast("登录后才能投票")
            openLogin()
            done(VoteUi.Idle)
            return
        }
        if (!poll.canVote || poll.formhash.isBlank() || poll.action.isBlank()) {
            toast("这个投票现在不能提交")
            done(VoteUi.Idle)
            return
        }
        if (optionIds.isEmpty()) {
            toast("先选一个选项")
            done(VoteUi.Idle)
            return
        }
        if (poll.multiple && poll.maxChoices > 0 && optionIds.size > poll.maxChoices) {
            toast("最多可选 " + poll.maxChoices + " 项")
            done(VoteUi.Idle)
            return
        }
        // 和浏览器点「提交」一样：让 WebView 自己编码 pollanswers[]。
        // 预先拼好的 postUrl 请求体曾被站点判成参数错误。
        val fields = mutableListOf("formhash" to poll.formhash, "pollsubmit" to "true")
        optionIds.forEach { fields.add("pollanswers[]" to it) }
        val action = poll.action + (if (poll.action.contains("?")) "&" else "?") + "inajax=1"
        Diag.log(
            "vote",
            "表单提交 选项=" + optionIds.size + " ids=" + optionIds.joinToString(",") +
                " 多选=" + poll.multiple
        )
        fetcher.postForm(action, fields) { r ->
            runOnUiThread {
                r.onSuccess { xml ->
                    acceptSubmit("vote", xml) { ok, detail ->
                        val already = detail.contains("已经投过票")
                        val rejected = listOf("抱歉", "失败", "不能", "无权", "错误").any { detail.contains(it) }
                        when {
                            already || (ok && !rejected) -> {
                                toast(when {
                                    already -> "你已经投过票"
                                    detail.contains("成功") || detail.contains("感谢") -> detail.take(40)
                                    else -> "投票已提交"
                                })
                                done(VoteUi.Fetching)
                                val url = (routes.top as? AppRoute.Thread)?.url
                                if (url == null) done(VoteUi.Idle)
                                else reloadThread(url, quiet = true) { done(VoteUi.Idle) }
                            }
                            isLoginExpired(detail) -> {
                                done(VoteUi.Idle)
                                failNeedLogin()
                            }
                            else -> {
                                toast(detail.ifBlank { "投票没有提交成功" })
                                done(VoteUi.Idle)
                            }
                        }
                    }
                }.onFailure {
                    toast("投票失败：" + (it.message ?: ""))
                    done(VoteUi.Idle)
                }
            }
        }
    }

    private fun reload(onDone: ((Boolean) -> Unit)? = null) {
        fun report(ok: Boolean) { onDone?.invoke(ok) }
        when (val n = routes.top) {
            AppRoute.Settings, AppRoute.DataManage, AppRoute.Search, AppRoute.Attachments, AppRoute.Deep,
            AppRoute.Messages, is AppRoute.MessageThread, is AppRoute.ProfileSearch -> report(false)
            AppRoute.Points -> {
                loadPointsAll(reset = false)
                report(false)
            }
            AppRoute.MedalShop -> {
                refreshMedalCache()
                report(false)
            }
            AppRoute.MyMedals -> {
                loadMyMedals(force = true)
                report(false)
            }
            is AppRoute.MedalDetail -> {
                refreshMedalDetail()
                report(false)
            }
            is AppRoute.Profile -> {
                loadProfile(n.uid, n.name, force = true)
                report(false)
            }
            is AppRoute.Blog -> {
                loadBlog(n.url, force = true)
                report(false)
            }
            AppRoute.Home -> {
                when (homeTab) {
                    FOLLOW_TAB -> load(currentFollowUrl())
                    EXPLORE_TAB -> loadExplore(fresh = true)
                    PROFILE_TAB -> ensureMyProfile(force = true)
                    else -> {}
                }
                report(false)
            }
            is AppRoute.Forum -> {
                load(n.url)
                report(false)
            }
            is AppRoute.Thread -> {
                val keepThread = threadPage
                // 首次加载就没拿到正文（例如权限不足/网络报错）点重试时，直接走完整加载流程
                if (keepThread == null) {
                    load(n.url)
                    report(false)
                    return
                }
                // 从「加载不出来」页点重试时，这一页自己进入加载；别的页面不动。
                if (statusOf(n.url).error != null) editPage(n.url) { it.copy(loading = true) }
                val refreshKey = "reload:" + pageKey(n.url) + ":" + System.nanoTime()
                threadVm.refreshKey = refreshKey
                // 评分/回复后刷新正文：失败时保留当前页面，不要变成“加载失败”
                fetchPage(n.url, fresh = true) { r ->
                    runOnUiThread {
                      try {
                        var ok = false
                        var failed: String? = null
                        r.onSuccess { html ->
                            lastHtml = html
                            runCatching {
                                refreshLogin(html)
                                val parsed = Site.parseThread(html)
                                if (parsed.posts.isEmpty() || Site.threadMissing(html)) {
                                    showThread(n.url, keepThread)
                                    editPage(n.url) { it.copy(loading = false) }
                                    failed = Site.parseThreadNotice(html)?.message
                                        ?: "刷新失败，页面内容没有加载出来"
                                } else {
                                    showThread(n.url, parsed)
                                    val fresh = threadPage
                                    fresh?.let { tp ->
                                        tidOf(n.url)?.toLongOrNull()?.let { tid ->
                                            // 手动刷新出正文同样算成功打开：正常写浏览记录并标已读
                                            history = HistoryStore.record(this, tid, tp.subject, n.url, tp.typeName.orEmpty())
                                            watchLater = WatchStore.retag(this, tid, tp.typeName.orEmpty())
                                            readTids = ReadStore.mark(this, tid)
                                            // 顺手把这篇帖子的首图记成它的预览图，浏览记录/列表都能用
                                            val imgs = tp.posts.flatMap { p ->
                                                PostHtml.imageUrls(p.blocks)
                                            }.distinct()
                                            if (imgs.isNotEmpty()) ThumbStore.put(tid.toString(), imgs.take(3))
                                        }
                                    }
                                    editPage(n.url) { it.copy(error = null, loading = false) }
                                    ok = true
                                }
                            }.onFailure {
                                showThread(n.url, keepThread)
                                failed = "刷新正文失败，页面仍可正常阅读"
                            }
                        }.onFailure {
                            showThread(n.url, keepThread)
                            failed = "刷新正文失败，页面仍可正常阅读"
                        }
                        editPage(n.url) { it.copy(loading = false) }
                        if (onDone != null) onDone(ok) else failed?.let { toast(it) }
                      } finally {
                        if (threadVm.refreshKey == refreshKey) threadVm.refreshKey = null
                      }
                    }
                }
            }
        }
    }

    /**
     * 按回复或评分绑定的地址取最新正文。
     * 人还停在这一页时才写回界面；已经翻页或离开时，不改当前正在看的内容。
     */
    private fun fetchThreadHtml(url: String, onDone: (String?) -> Unit) {
        fetchPage(url, fresh = true) { r ->
            runOnUiThread {
                val html = r.getOrNull()
                if (!html.isNullOrBlank() && showingThread(url) && looksLikeThread(html)) {
                    applyVisibleThread(url, html)
                }
                onDone(html?.takeIf { it.isNotBlank() })
            }
        }
    }

    private fun applyVisibleThread(url: String, html: String) {
        if (!showingThread(url)) return
        val keep = threadFor(url) ?: threadPage
        runCatching {
            refreshLogin(html)
            val parsed = Site.parseThread(html)
            if (parsed.posts.isEmpty() || Site.threadMissing(html)) {
                if (keep != null) showThread(url, keep)
                return
            }
            showThread(url, parsed)
            lastHtml = html
            val tid = tidOf(url)
            if (tid != null) {
                rememberThreadHtml(tid, html)
                cache.save(tid, parsed.subject, parsed.lastEdit, html)
            }
            editPage(url) { it.copy(error = null, loading = false, refreshing = false) }
            rememberThread(url, parsed)
            refreshCacheStats()
            prefetchThreadImages(parsed)
        }.onFailure {
            if (keep != null) showThread(url, keep)
        }
    }

    private fun openForum(item: ForumItem) {
        routes.push(AppRoute.Forum(item.url, item.name))
        forumPage = null
        threadPage = null
        load(item.url)
    }

    /** 切到浏览记录页：只滚动首页 Pager，不压栈 */
    private fun openHistory() {
        history = HistoryStore.load(this)
        logHistoryView()
        profileVm.selfTab = 1
        if (routes.top == AppRoute.Home) requestHomeTab(PROFILE_TAB)
        threadPage = null
    }

    private fun openWatch() {
        watchLater = WatchStore.load(this)
        profileVm.selfTab = 0
        if (routes.top == AppRoute.Home) requestHomeTab(PROFILE_TAB)
        threadPage = null
    }

    /** 详情页右上角菜单：收藏 / 取消收藏当前帖子 */
    private fun toggleWatchLater() {
        val tid = (routes.top as? AppRoute.Thread)?.url?.let { tidOf(it) }?.toLongOrNull() ?: return
        // 优先用正文解析出来的真实标题，避免深链刚进来时把「帖子」存进收藏
        val title = threadPage?.subject?.takeIf { it.isNotBlank() }
            ?: (routes.top as? AppRoute.Thread)?.title.orEmpty()
        val url = (routes.top as? AppRoute.Thread)?.url.orEmpty()
        val saved = watchLater.any { it.tid == tid } || WatchStore.has(this, tid)
        watchLater = if (saved) WatchStore.remove(this, tid)
        else WatchStore.add(this, tid, title, url, threadPage?.typeName.orEmpty())
        toast(if (saved) "已取消收藏" else "已加入收藏")
    }

    /** 打开「标题选词助筛帖」：标题只用正文解析出的真实标题，占位标题不弹。 */
    private fun openTitlePick() {
        val top = routes.top as? AppRoute.Thread ?: return
        val title = threadPage?.subject?.takeIf(HistoryTitle::usable)
            ?: top.title.takeIf(HistoryTitle::usable)
            ?: return
        titlePickTitle = title
        titlePickOpen = true
    }

    /** 选词入库：忽略大小写去重；同一个词加入一边时，从另一边移除，避免两边同时命中。 */
    private fun addContentWords(kind: Int, words: List<String>): Pair<Int, Int> {
        val incoming = ContentPrefs.dedupeRules(words)
        if (incoming.isEmpty()) return 0 to 0
        val target = if (kind == 0) blockedWords else watchWords
        val other = if (kind == 0) watchWords else blockedWords
        val merged = ContentPrefs.mergeRules(target, incoming)
        val otherAfter = ContentPrefs.removeRules(other, incoming)
        val added = merged.size - target.size
        val moved = incoming.count { w -> other.any { ContentPrefs.sameRule(it, w) } }
        if (kind == 0) {
            blockedWords = merged
            watchWords = otherAfter
        } else {
            watchWords = merged
            blockedWords = otherAfter
        }
        ContentPrefs.save(this, blockedWords, watchWords)
        return added to moved
    }

    private fun addTitlePick(kind: Int, words: List<String>) {
        val (added, moved) = addContentWords(kind, words)
        titlePickOpen = false
        val label = if (kind == 0) "屏蔽词" else "特别关注"
        toast(
            when {
                added > 0 -> "已加入$label $added 个词"
                moved > 0 -> "已移到$label $moved 个词"
                else -> "这些词已在$label 中"
            }
        )
    }

    private fun openQuick(url: String, title: String, icon: String = "") {
        Diag.log("nav", "switch forum -> " + title + " 缓存=" + (forumCache[url] != null))
        routes.push(AppRoute.Forum(url, title, icon))
        threadPage = null
        val key = normalizedListUrl(url)
        val cached = forumCache[key] ?: SnapshotStore.get(key) ?: boardOf(key)
        if (cached != null && cached.threads.isNotEmpty()) {
            showForum(key, cached.copy(title = title))
            loadedForumUrl = key
            loadedForumTitle = title
            // 先铺快照，再以手机模板刷新帖子列表（标签沿用已缓存的数据），
            // 刷新期间列表顶部转刷新圈，不再停在旧快照上不动。
            load(url)
            return
        }
        forumPage = null
        loadedForumUrl = null
        load(url)
    }

    private fun openSearch() {
        // 搜索输入在首页原地弹窗，不再压一条全屏路由。
        loadSearchHistory()
    }

    private fun loadSearchHistory() {
        val raw = getSharedPreferences("gm", MODE_PRIVATE).getString("searchHistory", "").orEmpty()
        searchHistory = raw.split("\n").filter { it.isNotBlank() }
    }

    private fun pushSearchHistory(q: String) {
        val list = (listOf(q) + searchHistory.filter { it != q }).take(12)
        searchHistory = list
        saveSearchHistory(list)
    }

    private fun removeSearchHistory(q: String) {
        val list = searchHistory.filter { it != q }
        searchHistory = list
        saveSearchHistory(list)
    }

    private fun saveSearchHistory(list: List<String>) {
        getSharedPreferences("gm", MODE_PRIVATE).edit()
            .putString("searchHistory", list.joinToString("\n")).commit()
    }

    /** 打开「我的」里的消息中心，并按当前筛选加载列表。 */
    private fun openMessages() {
        ensureMessagesReadLoaded()
        if (routes.top !is AppRoute.Messages) routes.push(AppRoute.Messages)
        val leaf = Messages.leafOf(messagesState.category, messagesState.subIndex)
        val page = messagesState.leafPages[leaf.index] ?: 1
        loadMessageList(Messages.urlOfLeaf(leaf.index, page), fresh = false)
    }

    /** 消息页横切/点击分类后的统一入口：记录当前叶子与页码，并加载对应列表。 */
    private fun selectMessageLeaf(category: Int, sub: Int) {
        val leaf = Messages.leafOf(category, sub)
        messagesState = messagesState.copy(category = leaf.category, subIndex = leaf.sub)
        val page = messagesState.leafPages[leaf.index] ?: 1
        loadMessageList(Messages.urlOfLeaf(leaf.index, page), fresh = false)
    }

    private fun retryMessageLeaf(category: Int, sub: Int) {
        val leaf = Messages.leafOf(category, sub)
        val page = messagesState.leafPages[leaf.index] ?: 1
        loadMessageList(Messages.urlOfLeaf(leaf.index, page), fresh = true)
    }

    /** 消息列表下拉刷新：强制重新请求当前页，并把 refreshingUrl 交给刷新动画。 */
    private fun refreshMessageLeaf(category: Int, sub: Int) {
        val leaf = Messages.leafOf(category, sub)
        val page = messagesState.leafPages[leaf.index] ?: 1
        val url = Messages.urlOfLeaf(leaf.index, page)
        if (messagesState.loadingUrl == url) return
        messagesState = messagesState.copy(refreshingUrl = url)
        loadMessageList(url, fresh = true, refreshing = true)
    }

    private fun pageMessageLeaf(category: Int, sub: Int, page: Int) {
        val leaf = Messages.leafOf(category, sub)
        val next = page.coerceAtLeast(1)
        messagesState = messagesState.copy(
            category = leaf.category,
            subIndex = leaf.sub,
            leafPages = messagesState.leafPages + (leaf.index to next)
        )
        loadMessageList(Messages.urlOfLeaf(leaf.index, next), fresh = false)
    }

    private fun ensureMessagesReadLoaded() {
        if (messagesReadLoaded) return
        messagesReadLoaded = true
        val p = getSharedPreferences("gm", MODE_PRIVATE)
        val stored = p.getStringSet("readMessages", emptySet()).orEmpty().toSet()
        val approved = p.getStringSet("approvedFriendRequests", emptySet()).orEmpty().toSet()
        if (stored.isNotEmpty() || approved.isNotEmpty()) {
            messagesState = messagesState.copy(readKeys = stored, approvedKeys = approved)
        }
    }

    private fun markMessageRead(key: String) {
        ensureMessagesReadLoaded()
        if (key.isBlank() || key in messagesState.readKeys) return
        val next = messagesState.readKeys + key
        messagesState = messagesState.copy(readKeys = next)
        getSharedPreferences("gm", MODE_PRIVATE).edit()
            .putStringSet("readMessages", HashSet(next))
            .apply()
    }

    private fun loadMessageList(url: String, fresh: Boolean = false, refreshing: Boolean = false) {
        if (!fresh && messagesState.pages.containsKey(url)) return
        if (messagesState.loadingUrl == url) return
        val now = System.currentTimeMillis()
        if (!fresh && now - (messageLoadCooldown[url] ?: 0L) < 600L) return
        messageLoadCooldown[url] = now
        messagesState = messagesState.copy(
            loadingUrl = url,
            refreshingUrl = if (refreshing) url else messagesState.refreshingUrl,
            needLogin = false,
            errors = messagesState.errors - url
        )
        fun finished(state: MessagesState): MessagesState = state.copy(
            loadingUrl = if (state.loadingUrl == url) null else state.loadingUrl,
            refreshingUrl = if (state.refreshingUrl == url) null else state.refreshingUrl,
        )
        Diag.log("messages", "load url=" + url + (if (refreshing) " refreshing=true" else ""))
        fetchPage(url, fresh) { r ->
            r.onSuccess { html ->
                if (Messages.isLoginPage(html)) {
                    if (messagesState.loadingUrl == url) {
                        messagesState = finished(messagesState).copy(needLogin = true)
                    }
                    return@onSuccess
                }
                if (!Messages.looksLikeMessageList(html)) {
                    Diag.log("messages", "load incomplete len=" + html.length + " url=" + url)
                    if (messagesState.loadingUrl == url) {
                        messagesState = finished(messagesState).copy(
                            errors = messagesState.errors + (url to "消息加载失败，请检查网络后重试")
                        )
                    }
                    return@onSuccess
                }
                bgParse({ Messages.parseList(html, url) to Messages.parseMeta(html) }) { parsed ->
                    parsed.onSuccess { (data, meta) ->
                        messagesState = finished(messagesState).copy(
                            pages = messagesState.pages + (url to data),
                            errors = messagesState.errors - url
                        )
                        applyMessageMeta(meta, url, data)
                    }.onFailure { e ->
                        if (messagesState.loadingUrl == url) {
                            messagesState = finished(messagesState).copy(
                                errors = messagesState.errors + (url to ("消息加载失败：" + (e.message ?: "解析出错")))
                            )
                        }
                    }
                }
            }.onFailure { e ->
                if (messagesState.loadingUrl == url) {
                    messagesState = finished(messagesState).copy(
                        errors = messagesState.errors + (url to ("消息加载失败：" + (e.message ?: "网络错误")))
                    )
                }
            }
        }
    }

    /** 合并消息页解析出的未读括号数：缺席的分类按 0 处理，当前叶子再用本地未读条目兜底。 */
    private fun applyMessageMeta(meta: MessageMeta, url: String, data: MessageListData) {
        val leafIdx = Messages.leafIndexOfUrl(url)
        val leafCat = Messages.leaves.getOrNull(leafIdx)?.category ?: -1
        val nextLeaves = LinkedHashMap<Int, Int>()
        if (meta.navFound) {
            for ((idx, n) in messagesState.unreadLeaves) {
                val cat = Messages.leaves.getOrNull(idx)?.category ?: continue
                if ((meta.categoryCounts[cat] ?: 0) > 0) nextLeaves[idx] = n
            }
            for ((idx, n) in meta.leafCounts) if (n > 0) nextLeaves[idx] = maxOf(nextLeaves[idx] ?: 0, n)
        } else {
            nextLeaves.putAll(messagesState.unreadLeaves)
        }
        val localUnread = data.entries.count {
            it.unread && it.key !in messagesState.readKeys &&
                !it.approved && it.key !in messagesState.approvedKeys
        }
        if (messagesState.localReadAll) {
            if (localUnread == 0) {
                // 手动全部已读后，服务端旧计数在刷新时先不回流；等出现新未读条目再恢复提示。
                messagesState = messagesState.copy(
                    unreadLeaves = emptyMap(),
                    unreadCategories = emptyMap(),
                    hasNewMessage = false,
                )
                return
            }
            // 出现了本地已读集合之外的新未读条目：解除压制，只把这次新未读计入当前叶子。
            messagesState = messagesState.copy(
                unreadLeaves = if (leafIdx >= 0) mapOf(leafIdx to localUnread) else emptyMap(),
                unreadCategories = if (leafCat >= 0) mapOf(leafCat to localUnread) else emptyMap(),
                hasNewMessage = true,
                localReadAll = false,
            )
            return
        }
        if (leafIdx >= 0) {
            val count = maxOf(meta.leafCounts[leafIdx] ?: 0, localUnread)
            if (count > 0) nextLeaves[leafIdx] = count else nextLeaves.remove(leafIdx)
        }
        val nextCats = LinkedHashMap<Int, Int>()
        if (meta.navFound) {
            for ((cat, n) in meta.categoryCounts) if (n > 0) nextCats[cat] = n
        } else {
            for ((cat, n) in messagesState.unreadCategories) {
                if (cat != leafCat && n > 0) nextCats[cat] = n
            }
        }
        for (cat in Messages.subEntries.indices) {
            val sum = Messages.leaves.filter { it.category == cat }
                .sumOf { nextLeaves[it.index] ?: 0 }
            if (sum > 0) nextCats[cat] = maxOf(nextCats[cat] ?: 0, sum)
        }
        val anyUnread = nextCats.values.any { it > 0 } || nextLeaves.values.any { it > 0 }
        messagesState = messagesState.copy(
            unreadLeaves = nextLeaves,
            unreadCategories = nextCats,
            hasNewMessage = meta.hasNewTitle || anyUnread
        )
    }

    /** 扫把按钮：本地先把所有已加载消息标为已读并清空红点，再尽力同步站点的已读接口。 */
    private fun markAllMessagesRead() {
        ensureMessagesReadLoaded()
        val oldRead = messagesState.readKeys
        val entries = messagesState.pages.values.flatMap { it.entries }
        val nextRead = oldRead + entries.map { it.key }
        if (nextRead != oldRead) {
            getSharedPreferences("gm", MODE_PRIVATE).edit()
                .putStringSet("readMessages", HashSet(nextRead))
                .apply()
        }
        messagesState = messagesState.copy(
            readKeys = nextRead,
            unreadLeaves = emptyMap(),
            unreadCategories = emptyMap(),
            hasNewMessage = false,
            localReadAll = true,
        )
        val target = entries.filter {
            it.key !in oldRead && it.key !in messagesState.approvedKeys &&
                !it.approved && (it.unread || it.approveUrl.isNotBlank())
        }
        val pmPlids = target.filter { it.key.startsWith("pm:") }
            .map { it.key.removePrefix("pm:") }
            .filter { it.isNotBlank() && it.all(Char::isDigit) }
            .distinct()
        val ignoreUrls = target.map { it.ignoreUrl }
            .filter { it.isNotBlank() }
            .distinct()
        Diag.log("messages", "mark-all read pm=" + pmPlids.size + " ignore=" + ignoreUrls.size)
        val callbacks = ArrayList<((Boolean) -> Unit) -> Unit>()
        if (pmPlids.isNotEmpty()) {
            val url = SITE + "home.php?mod=spacecp&ac=pm&op=setpmstatus&plids=" +
                pmPlids.joinToString(",") + "&inajax=1"
            callbacks.add { done ->
                HttpFetch.get(desktopFetchUrl(url), SITE) { r ->
                    Diag.log("messages", "mark-all pm ok=" + r.isSuccess)
                    done(r.isSuccess)
                }
            }
        }
        for (ignore in ignoreUrls) {
            callbacks.add { done ->
                HttpFetch.get(desktopFetchUrl(ignore), SITE) { r ->
                    Diag.log("messages", "mark-all ignore ok=" + r.isSuccess)
                    done(r.isSuccess)
                }
            }
        }
        if (callbacks.isEmpty()) {
            toast("已全部标记为已读")
            return
        }
        var left = callbacks.size
        fun finishOne(ok: Boolean) {
            left -= 1
            if (left <= 0) main.postDelayed({ checkNewMessages(force = true) }, 350L)
        }
        toast("已全部标记为已读")
        for (cb in callbacks) cb { ok -> finishOne(ok) }
    }

    /** 轻量探测站点首页标题是否闪烁/带「【新消息】」，用于「我的」页消息卡片红点。 */
    private fun checkNewMessages(force: Boolean = false) {
        if (!::fetcher.isInitialized || !loggedIn) return
        val now = System.currentTimeMillis()
        if (!force && now - lastMessageCheckAt < 15_000L) return
        lastMessageCheckAt = now
        fetchPage(SITE, fresh = true) { r ->
            r.onSuccess { html ->
                if (Messages.isLoginPage(html)) return@onSuccess
                val meta = Messages.parseMeta(html)
                val has = meta.hasNewTitle || meta.categoryCounts.values.any { it > 0 }
                if (messagesState.localReadAll) {
                    // 站点标题/分类计数还没被服务端清掉时，不把旧未读重新点成红点；
                    // 若服务端已无新消息，则解除压制，后续真正的新消息可以正常提示。
                    if (!has) messagesState = messagesState.copy(localReadAll = false, hasNewMessage = false)
                    Diag.log("messages", "new-check suppressed localReadAll has=" + has)
                    return@onSuccess
                }
                if (messagesState.hasNewMessage != has) {
                    messagesState = messagesState.copy(hasNewMessage = has)
                }
                Diag.log("messages", "new-check has=" + has)
            }
        }
    }

    /** 「批准申请」/「回打招呼」：先 GET 站点弹窗页解析出原生表单。 */
    private fun startNoticeAction(entry: MessageEntry, kind: String) {
        val actionUrl = when (kind) {
            "friend_add" -> entry.approveUrl
            "poke_reply" -> entry.replyUrl
            else -> ""
        }
        if (actionUrl.isBlank()) return
        val title = if (kind == "friend_add") "批准好友申请" else "回打招呼"
        messagesState = messagesState.copy(
            noticeAction = NoticeActionState(kind = kind, entryKey = entry.key, title = title, loading = true)
        )
        val fetchUrl = actionUrl +
            (if (actionUrl.contains("?")) "&" else "?") + "inajax=1"
        Diag.log("messages", "action get kind=" + kind + " key=" + entry.key)
        fetchPage(fetchUrl, fresh = true) { r ->
            r.onSuccess { html ->
                val cur = messagesState.noticeAction ?: return@onSuccess
                if (cur.entryKey != entry.key || cur.kind != kind) return@onSuccess
                if (Messages.isLoginPage(html)) {
                    messagesState = messagesState.copy(noticeAction = null)
                    toast("登录已失效，请重新登录")
                    return@onSuccess
                }
                if (Messages.actionAlreadyDone(kind, html)) {
                    completeNoticeAction(entry.key, kind, already = true)
                    return@onSuccess
                }
                val parsed = Messages.parseActionForm(html, actionUrl)
                val form = parsed?.let { f ->
                    if (f.hidden.any { it.first == "formhash" } || entry.formHash.isBlank()) f
                    else f.copy(hidden = f.hidden + ("formhash" to entry.formHash))
                } ?: Messages.fallbackActionForm(actionUrl, kind, entry.formHash)
                messagesState = messagesState.copy(
                    noticeAction = NoticeActionState(
                        kind = kind,
                        entryKey = entry.key,
                        title = title,
                        loading = false,
                        form = form,
                    )
                )
            }.onFailure { e ->
                val cur = messagesState.noticeAction ?: return@onFailure
                if (cur.entryKey != entry.key || cur.kind != kind) return@onFailure
                messagesState = messagesState.copy(
                    noticeAction = cur.copy(loading = false, error = "获取操作表单失败：" + (e.message ?: "网络错误"))
                )
            }
        }
    }

    /** 提交好友批准 / 回打招呼表单。 */
    private fun confirmNoticeAction(choices: Map<String, String>, texts: Map<String, String>) {
        val action = messagesState.noticeAction ?: return
        val form = action.form ?: return
        if (action.sending) return
        val body = Messages.buildActionBody(form, choices, texts)
        messagesState = messagesState.copy(noticeAction = action.copy(sending = true, error = null))
        Diag.log("messages", "action submit kind=" + action.kind)
        HttpFetch.postForm(form.action, body, SITE) { r ->
            val cur = messagesState.noticeAction ?: return@postForm
            if (cur.entryKey != action.entryKey || cur.kind != action.kind) return@postForm
            r.onSuccess { raw ->
                val err = Messages.actionError(raw)
                val already = Messages.actionAlreadyDone(action.kind, raw) ||
                    Messages.actionAlreadyDone(action.kind, err)
                // 好友批准是幂等动作：只要站点没有给出明确失败提示，就按已批准处理，
                // 避免各站点「已经批准过/已是好友」文案差异导致按钮状态不同步。
                val idempotentOk = action.kind == "friend_add" && !Messages.actionHardFailed(err)
                Diag.log("messages", "action result kind=" + action.kind + " already=" + already + " err=" + err.take(60))
                if (Messages.actionSucceeded(action.kind, raw) || already || idempotentOk) {
                    completeNoticeAction(action.entryKey, action.kind, already = already)
                } else {
                    val msg = err.ifBlank { "操作失败，请稍后重试" }
                    messagesState = messagesState.copy(
                        noticeAction = cur.copy(sending = false, error = msg)
                    )
                }
            }.onFailure { e ->
                messagesState = messagesState.copy(
                    noticeAction = cur.copy(
                        sending = false,
                        error = "操作失败：" + (e.message ?: "网络错误")
                    )
                )
            }
        }
    }

    /** 结束好友批准/回打招呼流程并同步本地状态；already=true 表示站点提示此前已批准过。 */
    private fun completeNoticeAction(entryKey: String, kind: String, already: Boolean) {
        messagesState = messagesState.copy(noticeAction = null)
        if (kind == "friend_add") {
            val approved = messagesState.approvedKeys + entryKey
            getSharedPreferences("gm", MODE_PRIVATE).edit()
                .putStringSet("approvedFriendRequests", HashSet(approved))
                .apply()
            messagesState = messagesState.copy(approvedKeys = approved)
        }
        markMessageRead(entryKey)
        toast(
            when {
                kind == "friend_add" && already -> "该好友申请已经批准过"
                kind == "friend_add" -> "已批准好友申请"
                else -> "已回打招呼"
            }
        )
        val leaf = Messages.leafOf(messagesState.category, messagesState.subIndex)
        val page = messagesState.leafPages[leaf.index] ?: 1
        loadMessageList(Messages.urlOfLeaf(leaf.index, page), fresh = true)
        checkNewMessages(force = true)
    }

    private fun dismissNoticeAction() {
        messagesState = messagesState.copy(noticeAction = null)
    }

    private fun openMessageThread(uid: String, name: String) {
        if (uid.isBlank()) return
        ensureMessagesReadLoaded()
        if (routes.top !is AppRoute.MessageThread || (routes.top as? AppRoute.MessageThread)?.uid != uid) {
            routes.push(AppRoute.MessageThread(uid, name))
        }
        loadMessageDetail(uid, fresh = false)
    }

    private fun loadMessageDetail(uid: String, fresh: Boolean = false) {
        if (uid.isBlank()) return
        val cached = messagesState.detail?.takeIf { it.uid == uid }
        if (!fresh && cached != null) return
        messagesState = messagesState.copy(
            detailLoadingUid = uid,
            detailUid = uid,
            detailError = null,
            detail = if (cached != null) cached else null
        )
        fun publish(detail: MessageDetailData) {
            if (messagesState.detailUid != uid) return
            messagesState = messagesState.copy(
                detail = detail,
                detailLoadingUid = if (messagesState.detailLoadingUid == uid) null else messagesState.detailLoadingUid,
                detailError = null
            )
        }
        Diag.log("messages", "detail uid=" + uid)
        fetchPage(Messages.detailUrl(uid), fresh) { r ->
            r.onSuccess { html ->
                bgParse({ Messages.parseDetail(html, uid, "") }) { parsed ->
                    parsed.onSuccess { detail ->
                        if (detail.sendAction.isNotBlank() && detail.formHash.isNotBlank()) {
                            publish(detail)
                            return@onSuccess
                        }
                        // 空白会话页面没有发送表单时，再从站点「发短消息」写信页取表单，页面保持空白可输入。
                        Diag.log("messages", "detail compose fallback uid=" + uid)
                        fetchPage(Messages.composeUrl(uid), true) { fr ->
                            fr.onSuccess { composeHtml ->
                                bgParse({ Messages.parseDetail(composeHtml, uid, detail.name) }) { cp ->
                                    cp.onSuccess { form ->
                                        publish(
                                            detail.copy(
                                                name = detail.name.ifBlank { form.name },
                                                sendAction = detail.sendAction.ifBlank { form.sendAction },
                                                formHash = detail.formHash.ifBlank { form.formHash },
                                                topUid = detail.topUid.ifBlank { form.topUid },
                                            )
                                        )
                                    }.onFailure { publish(detail) }
                                }
                            }.onFailure { publish(detail) }
                        }
                    }.onFailure { e ->
                        if (messagesState.detailUid == uid) {
                            messagesState = messagesState.copy(
                                detailLoadingUid = null,
                                detailError = "消息加载失败：" + (e.message ?: "解析出错")
                            )
                        }
                    }
                }
            }.onFailure { e ->
                if (messagesState.detailUid == uid) {
                    messagesState = messagesState.copy(
                        detailLoadingUid = null,
                        detailError = "消息加载失败：" + (e.message ?: "网络错误")
                    )
                }
            }
        }
    }

    /** 在私信详情页底部发送消息；成功后清空输入框并刷新当前会话。 */
    private fun sendPrivateMessage(text: String) {
        val draft = text.trim()
        if (draft.isEmpty() || messagesState.detailSending) return
        val detail = messagesState.detail ?: return
        val uid = detail.uid
        if (uid.isBlank() || detail.sendAction.isBlank() || detail.formHash.isBlank()) {
            toast("消息表单尚未加载完成，请稍后重试")
            return
        }
        messagesState = messagesState.copy(detailSending = true)
        val fields = listOf(
            "formhash" to detail.formHash,
            "topmuid" to detail.topUid.ifBlank { uid },
            "message" to draft,
            "pmsubmit" to "true",
        )
        Diag.log("messages", "send uid=" + uid)
        fetcher.postForm(detail.sendAction, fields) { r ->
            runOnUiThread {
                if (messagesState.detailUid != uid) return@runOnUiThread
                r.onSuccess { raw ->
                    val (ok, msg) = Messages.sendResult(raw)
                    if (ok) {
                        messagesState = messagesState.copy(
                            detailSending = false,
                            detailSendNonce = messagesState.detailSendNonce + 1,
                        )
                        loadMessageDetail(uid, fresh = true)
                        // 从个人主页进入的空白会话：发送后刷新消息通知里的私信列表，并把会话内容回填到当前页。
                        val leaf = Messages.leafOf(messagesState.category, messagesState.subIndex)
                        val listLeaf = if (leaf.category == Messages.CATEGORY_PM) leaf
                            else Messages.leafOf(Messages.CATEGORY_PM, 0)
                        val listPage = messagesState.leafPages[listLeaf.index] ?: 1
                        loadMessageList(Messages.urlOfLeaf(listLeaf.index, listPage), fresh = true)
                        main.postDelayed({
                            if (messagesState.detailUid == uid &&
                                (messagesState.detail?.items.isNullOrEmpty())
                            ) {
                                loadMessageDetail(uid, fresh = true)
                            }
                        }, 700L)
                    } else {
                        messagesState = messagesState.copy(detailSending = false)
                        toast(msg.ifBlank { "消息发送失败" })
                    }
                }.onFailure { e ->
                    messagesState = messagesState.copy(detailSending = false)
                    toast("消息发送失败：" + (e.message ?: "网络错误"))
                }
            }
        }
    }

    private fun searchTitle(kind: SearchKind, q: String): String =
        "搜索" + kind.label + "：" + q.trim()

    private fun searchUrl(kind: SearchKind, q: String): String =
        SITE + "search.php?mod=" + kind.mod + "&srchtxt=" + Uri.encode(q.trim()) +
            "&searchsubmit=yes&mobile=no"

    /** 搜索：按当前范围走电脑版搜索页，再解析对应结果结构。 */
    private fun doSearch(q: String) {
        if (q.isBlank()) return
        val kind = SearchKind.fromMod(SearchModeStore.mod)
        pushSearchHistory(q.trim())
        val url = searchUrl(kind, q)
        prefetchToken++          // 作废上一页还在跑的预览图预取
        fetcher.dropPending()     // 别让搜索请求排在它们后面超时
        Diag.log("search", "mod=" + kind.mod + " query=" + q.trim())
        // 先拿出这个关键词的旧结果（内存 / 磁盘快照）铺屏，再后台拉新结果替换
        val cached = forumCache[url] ?: SnapshotStore.get(url)
        val title = searchTitle(kind, q)
        forumPage = cached?.copy(title = title)
        val top = routes.top
        if (top is AppRoute.Forum && top.url.contains("search.php")) {
            routes.replaceTop(AppRoute.Forum(url, title))
        } else if (top is AppRoute.Search) {
            // 旧版本恢复出来的全屏搜索页：直接用结果页替换，不再叠一层。
            routes.replaceTop(AppRoute.Forum(url, title))
        } else {
            routes.push(AppRoute.Forum(url, title))
        }
        threadPage = null
        loadedForumUrl = url
        load(url)
    }

    /** 在当前板块内搜索帖子：站点搜索页附加 srhfid 过滤板块。 */
    private fun doBoardSearch(q: String, fid: String) {
        val query = q.trim()
        val safeFid = fid.filter { it.isDigit() }
        if (query.isBlank()) return
        if (safeFid.isBlank()) {
            doSearch(query)
            return
        }
        pushSearchHistory(query)
        val url = SITE + "search.php?mod=forum&srchtxt=" + Uri.encode(query) +
            "&searchsubmit=yes&srhfid=" + safeFid + "&mobile=no"
        prefetchToken++
        fetcher.dropPending()
        Diag.log("search", "board fid=" + safeFid + " query=" + query)
        val cached = forumCache[url] ?: SnapshotStore.get(url)
        val title = "搜索：" + query
        forumPage = cached?.copy(title = title)
        val top = routes.top
        if (top is AppRoute.Forum && top.url.contains("search.php")) {
            routes.replaceTop(AppRoute.Forum(url, title))
        } else {
            routes.push(AppRoute.Forum(url, title))
        }
        threadPage = null
        loadedForumUrl = url
        load(url)
    }

    private fun parseListHtml(html: String, url: String): ForumPage {
        if (url.contains("search.php")) return Site.parseSearchPage(html, url)
        if (Site.isProfileThreadUrl(url)) {
            val puid = uidFromProfileUrl(url)
            return Site.parseProfileThreads(
                html, puid,
                profileVm.overview?.takeIf { it.uid == puid }?.username
                    ?: currentFollowTitle().ifBlank { "用户" }
            )
        }
        return Site.parseForumPage(html)
    }

    private fun openSearchHit(item: ThreadItem) {
        val url = item.url
        when {
            url.contains("blog-") || url.contains("do=blog") ->
                openProfileBlog(ProfileBlog(item.tid.removePrefix("b"), item.title, url, item.date, item.board))
            url.contains("do=album") -> {
                val id = Regex("[?&]id=(\\d+)").find(url)?.groupValues?.get(1).orEmpty()
                openProfileAlbum(ProfileAlbum(id.ifBlank { item.tid.removePrefix("a") }, item.title, url, item.thumbs.firstOrNull().orEmpty()))
            }
            item.tid.startsWith("u") || (url.contains("space-uid-") && SearchKind.fromUrl(loadedForumUrl.orEmpty()) == SearchKind.User) ->
                openProfile(item.authorUid.ifBlank { item.tid.removePrefix("u") }, item.title)
            url.contains("group-") ->
                openForum(ForumItem(item.title, url, item.thumbs.firstOrNull() ?: item.avatar.ifBlank { null }, ""))
            else -> openThread(item)
        }
    }

    private fun currentSwipeDeps(): ThreadSwipeDeps {
        if (!threadSwipeEnabled) return ThreadSwipeDeps(enabled = false)
        val top = routes.top as? AppRoute.Thread ?: return ThreadSwipeDeps(enabled = false)
        val tid = tidOf(canonicalThreadUrl(top.url)).orEmpty()
        if (tid.isBlank() || threadSwipeList.isEmpty() || tid != threadSwipeTid) return ThreadSwipeDeps(enabled = false)
        val idx = threadSwipeList.indexOfFirst { tidOf(canonicalThreadUrl(it.url)) == tid }
        if (idx < 0) return ThreadSwipeDeps(enabled = false)
        val prev = threadSwipeList.getOrNull(idx - 1)
        val next = threadSwipeList.getOrNull(idx + 1)
        return ThreadSwipeDeps(
            enabled = true,
            currentKey = tid,
            hasPrev = prev != null,
            hasNext = next != null,
            prevUrl = prev?.let { canonicalThreadUrl(it.url) }.orEmpty(),
            prevTitle = prev?.title.orEmpty(),
            nextUrl = next?.let { canonicalThreadUrl(it.url) }.orEmpty(),
            nextTitle = next?.title.orEmpty(),
            onPreview = { direction -> ensureSwipePreview(direction) },
            onPrev = { switchSwipeThread(-1) },
            onNext = { switchSwipeThread(1) }
        )
    }

    private val swipePreviewLoading = mutableSetOf<String>()

    /**
     * 手指刚开始横滑时就在后台准备相邻帖的正文，用来在松手前原地滑出下一帖/上一帖的详情页。
     * 只写入 shownThreads 缓存供预览读取，不改当前路由、正文和浏览记录；未加载完时由骨架承接。
     */
    private fun ensureSwipePreview(direction: Int) {
        val top = routes.top as? AppRoute.Thread ?: return
        val currentTid = tidOf(canonicalThreadUrl(top.url)).orEmpty()
        if (currentTid.isBlank() || threadSwipeList.isEmpty() || currentTid != threadSwipeTid) return
        val idx = threadSwipeList.indexOfFirst { tidOf(canonicalThreadUrl(it.url)) == currentTid }
        if (idx < 0) return
        val target = threadSwipeList.getOrNull(idx + direction) ?: return
        val url = canonicalThreadUrl(target.url)
        if (threadFor(url) != null) return
        val tid = tidOf(url) ?: return
        if (!swipePreviewLoading.add(tid)) return
        Diag.log("swipe", "preview start " + (if (direction > 0) "next" else "prev") + " tid=" + tid)
        val mem = threadCache[tid]
        if (!mem.isNullOrBlank() && looksLikeThread(mem)) {
            parseSwipePreview(url, tid, mem, persist = false) { fetchSwipePreview(url, tid) }
            return
        }
        bgParse({ cache.read(tid)?.first }) { disk ->
            val local = disk.getOrNull()
            if (!local.isNullOrBlank() && looksLikeThread(local)) {
                parseSwipePreview(url, tid, local, persist = false) {
                    fetchSwipePreview(url, tid)
                }
            } else {
                fetchSwipePreview(url, tid)
            }
        }
    }

    private fun parseSwipePreview(
        url: String,
        tid: String,
        html: String,
        persist: Boolean,
        onFail: (() -> Unit)? = null
    ) {
        bgParse({
            runCatching {
                val parsed = Site.parseThread(html)
                if (parsed.posts.isEmpty() || Site.threadMissing(html)) return@runCatching null
                if (persist) runCatching { cache.save(tid, parsed.subject, parsed.lastEdit, html) }
                parsed
            }.getOrNull()
        }) { r ->
            val page = r.getOrNull()
            if (page == null) {
                if (onFail != null) onFail()
                else swipePreviewLoading.remove(tid)
                return@bgParse
            }
            swipePreviewLoading.remove(tid)
            rememberThreadHtml(tid, html)
            keepShown(url, page)
            Diag.log("swipe", "preview ready tid=" + tid + " posts=" + page.posts.size)
        }
    }

    private fun fetchSwipePreview(url: String, tid: String) {
        HttpFetch.getPage(url, fresh = false) { r ->
            val html = r.getOrNull().orEmpty()
            if (html.isBlank() || !looksLikeThread(html)) {
                swipePreviewLoading.remove(tid)
                Diag.log("swipe", "preview fail tid=" + tid)
                return@getPage
            }
            parseSwipePreview(url, tid, html, persist = true) {
                swipePreviewLoading.remove(tid)
                Diag.log("swipe", "preview fail tid=" + tid)
            }
            return@getPage
        }
    }

    private fun switchSwipeThread(direction: Int): Boolean {
        val top = routes.top as? AppRoute.Thread ?: return false
        val tid = tidOf(canonicalThreadUrl(top.url)).orEmpty()
        if (threadSwipeList.isEmpty() || tid != threadSwipeTid) return false
        val idx = threadSwipeList.indexOfFirst { tidOf(canonicalThreadUrl(it.url)) == tid }
        if (idx < 0) return false
        val target = threadSwipeList.getOrNull(idx + direction) ?: return false
        Diag.log("nav", "swipe thread " + (if (direction > 0) "next" else "prev") + " -> " + target.url)
        // 横滑切帖留在同一页、沿用来源列表；返回时仍回到原列表，不会在返回栈里堆满帖子。
        // SwipeNext/SwipePrev 让导航层按手势方向做整页平移过渡。
        openThreadUrl(
            target.url, target.title,
            listContext = threadSwipeList,
            replaceTop = true,
            swipeDirection = direction
        )
        return true
    }

    /** 收藏/浏览记录也视作帖子列表：横滑切帖顺序与当前列表一致。 */
    private fun historyThreadList(entries: List<HistoryStore.Entry>): List<ThreadItem> =
        entries.map { e ->
            ThreadItem(
                tid = e.tid.toString(),
                title = e.title,
                url = e.url,
                typeName = e.tag.takeIf { it.isNotBlank() },
                author = "",
                date = "",
                replies = "",
                views = "",
                sticky = false
            )
        }

    /** 收藏列表同样作为横滑切帖的来源列表。 */
    private fun watchThreadList(entries: List<WatchStore.Entry>): List<ThreadItem> =
        entries.map { e ->
            ThreadItem(
                tid = e.tid.toString(),
                title = e.title,
                url = e.url,
                typeName = e.tag.takeIf { it.isNotBlank() },
                author = "",
                date = "",
                replies = "",
                views = "",
                sticky = false
            )
        }

    /** 帖子列表/详情里的标签：打开对应板块或细分标签的详情列表。 */
    private fun openTagPage(rawUrl: String, title: String) {
        val raw = rawUrl.trim()
        if (raw.isBlank()) return
        val target = if (raw.contains("mod=forumdisplay")) mobileListUrl(raw) else Site.boardListUrl(raw)
        val top = routes.top
        val tagTitle = title.ifBlank { "版块" }
        val sameBoard = top is AppRoute.Forum && boardFidOf(top.url) != null &&
            boardFidOf(top.url) == boardFidOf(target)
        if (sameBoard) {
            // 同板块内切标签：先更新标题与地址，再沿用 linkLoad 的原地刷新（旧列表暂时保留到新页返回）。
            routes.replaceTop(AppRoute.Forum(target, tagTitle, top.icon), NavArrival.InPlace)
            linkLoad(target, NavArrival.InPlace)
            return
        }
        routes.push(AppRoute.Forum(target, tagTitle))
        threadPage = null
        forumPage = null
        loadedForumUrl = null
        load(target)
    }

    private fun openPoints() {
        if (!loggedIn) {
            openLogin()
            return
        }
        routes.push(AppRoute.Points)
        loadPointsAll(reset = true)
    }

    private fun openMedalShop(refreshIfEmpty: Boolean = false) {
        if (!loggedIn) {
            openLogin()
            return
        }
        if (routes.top != AppRoute.MedalShop) routes.push(AppRoute.MedalShop)
        MedalStore.init(this)
        val shop = medalState.shop ?: MedalStore.loadShop()
        val museum = medalState.museum ?: MedalStore.loadMuseum()
        medalState = medalState.copy(
            shop = shop,
            museum = museum,
            selectedCategory = medalState.selectedCategory.ifBlank { shop?.categories?.firstOrNull()?.fid.orEmpty() },
            error = null,
            needLogin = false,
            detailMedalId = null,
            detailOwnedKey = null
        )
        if (shop == null || museum == null || refreshIfEmpty && shop.medals.isEmpty()) {
            refreshMedalCache()
        }
    }

    private fun openMyMedals() {
        if (!loggedIn) {
            openLogin()
            return
        }
        if (routes.top != AppRoute.MyMedals) routes.push(AppRoute.MyMedals)
        MedalStore.init(this)
        val mine = medalState.mine ?: MedalStore.loadMine()
        val museum = medalState.museum ?: MedalStore.loadMuseum()
        medalState = medalState.copy(
            mine = mine,
            museum = museum,
            mineError = null,
            needLogin = false,
            detailMedalId = null,
            detailOwnedKey = null
        )
        loadMyMedals(force = true)
        if (museum == null) refreshMuseumCatalogOnly()
    }

    private fun closeMedalDetail() {
        // 保留详情数据到下一次打开/进入列表时再清，避免返回过渡期间详情页先变成空状态。
        if (routes.top is AppRoute.MedalDetail) {
            medalMuseumGen++
            routes.pop()
        }
    }

    private fun openShopMedalDetail(medal: ShopMedal) {
        medalState = medalState.copy(
            detailMedalId = medal.id,
            detailOwnedKey = null,
            museumThread = null,
            museumError = null,
            buyMessage = null
        )
        val matched = Medals.matchMuseum(medal.name, medalState.museum, medal.imageUrl)
        medalState = medalState.copy(museumSearchHits = emptyList(), museumSearchError = null)
        if (matched != null) loadMuseumThread(matched.url)
        val route = AppRoute.MedalDetail("shop", medal.id)
        if (routes.top != route) routes.push(route)
    }

    private fun openOwnedMedalDetail(medal: OwnedMedal) {
        medalState = medalState.copy(
            detailOwnedKey = medal.key,
            detailMedalId = null,
            museumThread = null,
            museumError = null
        )
        val matched = Medals.matchMuseum(medal.title.ifBlank { medal.name }, medalState.museum, medal.imageUrl)
            ?: Medals.matchMuseum(medal.name, medalState.museum, medal.imageUrl)
        medalState = medalState.copy(museumSearchHits = emptyList(), museumSearchError = null)
        if (matched != null) loadMuseumThread(matched.url)
        val route = AppRoute.MedalDetail("mine", medal.key)
        if (routes.top != route) routes.push(route)
    }

    /** 勋章详情刷新：重新拉取商城/我的勋章缓存，并重载当前勋章的博物馆帖子。 */
    private fun refreshMedalDetail() {
        val owned = medalState.selectedOwnedMedal
        val shop = medalState.selectedShopMedal
        if (owned != null) loadMyMedals(force = true) else if (shop != null) refreshMedalCache()
        val medal = shop?.let {
            Medals.matchMuseum(it.name, medalState.museum, it.imageUrl)
        } ?: owned?.let { m ->
            Medals.matchMuseum(m.title.ifBlank { m.name }, medalState.museum, m.imageUrl)
                ?: Medals.matchMuseum(m.name, medalState.museum, m.imageUrl)
        }
        if (medal != null) {
            medalState = medalState.copy(museumThread = null, museumError = null)
            loadMuseumThread(medal.url)
        }
    }

    private fun refreshMedalCache() {
        val gen = ++medalCacheGen
        medalState = medalState.copy(
            cacheRefreshing = true,
            shopLoading = medalState.shop == null,
            cacheProgress = "正在读取勋章商城分类…",
            error = null,
            needLogin = false
        )
        Diag.log("medal", "cache refresh gen=" + gen)
        fetchPage(Medals.shopUrl("1"), fresh = true) { first ->
            runOnUiThread {
                if (gen != medalCacheGen) return@runOnUiThread
                first.onSuccess { html ->
                    if (Medals.isLoginPage(html) || Site.isChallengeHtml(html) && html.length < 20_000) {
                        medalState = medalState.copy(
                            cacheRefreshing = false, shopLoading = false,
                            needLogin = Medals.isLoginPage(html),
                            error = if (Medals.isLoginPage(html)) null else "勋章商城页面没有加载出来"
                        )
                        return@onSuccess
                    }
                    val categories = Medals.parseCategories(html)
                    val formhash = Medals.parseFormhash(html)
                    if (categories.isEmpty()) {
                        medalState = medalState.copy(
                            cacheRefreshing = false, shopLoading = false,
                            error = "勋章分类解析失败"
                        )
                        return@onSuccess
                    }
                    fetchMedalCategories(gen, categories, formhash, 0, ArrayList(), ArrayList())
                }.onFailure { e ->
                    medalState = medalState.copy(
                        cacheRefreshing = false, shopLoading = false,
                        error = e.message ?: "勋章商城加载失败"
                    )
                }
            }
        }
        refreshMuseumCatalogOnly(gen)
    }

    private fun fetchMedalCategories(
        gen: Int,
        categories: List<MedalCategory>,
        formhash: String,
        index: Int,
        collected: ArrayList<ShopMedal>,
        pageBuf: ArrayList<ShopMedal>
    ) {
        if (gen != medalCacheGen) return
        if (index >= categories.size) {
            val catalog = ShopCatalog(categories, collected, formhash, System.currentTimeMillis())
            MedalStore.saveShop(catalog)
            medalState = medalState.copy(
                shop = catalog,
                selectedCategory = medalState.selectedCategory.ifBlank { categories.firstOrNull()?.fid.orEmpty() },
                cacheRefreshing = medalState.museum == null,
                shopLoading = false,
                cacheProgress = if (medalState.museum == null) "正在匹配勋章博物馆…" else "",
                error = null
            )
            return
        }
        val category = categories[index]
        medalState = medalState.copy(
            cacheProgress = "正在缓存 ${category.name}（${index + 1}/${categories.size}）"
        )
        fetchCategoryPages(gen, category, 1, ArrayList()) { medals ->
            if (gen != medalCacheGen) return@fetchCategoryPages
            collected.addAll(medals)
            val partial = ShopCatalog(categories, collected.toList(), formhash, medalState.shop?.cachedAt ?: 0L)
            medalState = medalState.copy(shop = partial, shopLoading = false)
            fetchMedalCategories(gen, categories, formhash, index + 1, collected, pageBuf)
        }
    }

    private fun fetchCategoryPages(
        gen: Int,
        category: MedalCategory,
        page: Int,
        pages: ArrayList<List<ShopMedal>>,
        done: (List<ShopMedal>) -> Unit
    ) {
        if (gen != medalCacheGen) return
        fetchPage(Medals.shopUrl(category.fid, page), fresh = true) { r ->
            runOnUiThread {
                if (gen != medalCacheGen) return@runOnUiThread
                val html = r.getOrNull()
                if (html == null) {
                    done(Medals.mergeShopPages(category, pages))
                    return@runOnUiThread
                }
                val medals = Medals.parseShopPage(html, category)
                val before = pages.sumOf { it.size }
                pages.add(medals)
                val merged = Medals.mergeShopPages(category, pages)
                val grew = merged.size > before
                val needMore = page < 8 && grew && medals.isNotEmpty() &&
                    (category.count <= 0 || merged.size < category.count)
                if (needMore) {
                    fetchCategoryPages(gen, category, page + 1, pages, done)
                } else {
                    done(merged)
                }
            }
        }
    }

    private fun refreshMuseumCatalogOnly(parentGen: Int = medalCacheGen) {
        fetchPage(Medals.MUSEUM_URL, fresh = true) { r ->
            runOnUiThread {
                if (parentGen != medalCacheGen && medalState.cacheRefreshing) return@runOnUiThread
                r.onSuccess { html ->
                    val parsed = runCatching { Medals.parseMuseumCatalog(html) }.getOrNull()
                    if (parsed != null) {
                        val catalog = Medals.mergeMuseumCatalog(
                            parsed.copy(cachedAt = System.currentTimeMillis()),
                            medalState.museum ?: MedalStore.loadMuseum()
                        )
                        MedalStore.saveMuseum(catalog)
                        medalState = medalState.copy(
                            museum = catalog,
                            cacheRefreshing = false,
                            cacheProgress = "",
                            shopLoading = false
                        )
                    } else if (medalState.shop != null) {
                        medalState = medalState.copy(cacheRefreshing = false, cacheProgress = "")
                    }
                }.onFailure {
                    if (medalState.shop != null) {
                        medalState = medalState.copy(cacheRefreshing = false, cacheProgress = "")
                    }
                }
            }
        }
    }

    private fun loadMyMedals(force: Boolean) {
        val gen = ++myMedalGen
        medalState = medalState.copy(mineLoading = true, mineError = null, needLogin = false)
        fetchPage(Medals.MY_URL, fresh = force) { r ->
            runOnUiThread {
                if (gen != myMedalGen) return@runOnUiThread
                r.onSuccess { html ->
                    if (Medals.isLoginPage(html)) {
                        medalState = medalState.copy(mineLoading = false, needLogin = true)
                        return@onSuccess
                    }
                    val parsed = runCatching { Medals.parseMyPage(html) }.getOrNull()
                    if (parsed == null) {
                        medalState = medalState.copy(mineLoading = false, mineError = "我的勋章解析失败")
                    } else {
                        MedalStore.saveMine(parsed)
                        medalState = medalState.copy(mine = parsed, mineLoading = false, mineError = null)
                    }
                }.onFailure { e ->
                    medalState = medalState.copy(mineLoading = false, mineError = e.message ?: "我的勋章加载失败")
                }
            }
        }
    }

    private fun loadMuseumThread(url: String) {
        val tid = Site.threadTidOf(url) ?: return
        val gen = ++medalMuseumGen
        val cached = MedalStore.loadMuseumThread(tid)
        if (cached != null) {
            medalState = medalState.copy(museumThread = cached, museumLoading = cached.pageCount > cached.pageNo, museumError = null)
            if (cached.pageCount <= 1 || cached.posts.size >= 8) {
                medalState = medalState.copy(museumLoading = false)
                return
            }
        } else {
            medalState = medalState.copy(museumLoading = true, museumError = null, museumThread = null)
        }
        fetchMuseumPages(gen, tid, 1, ArrayList(), cached?.title.orEmpty())
    }

    private fun fetchMuseumPages(
        gen: Int,
        tid: String,
        page: Int,
        posts: ArrayList<MuseumPost>,
        title: String
    ) {
        if (gen != medalMuseumGen) return
        fetchPage(Medals.museumThreadUrl(tid, page), fresh = page == 1 && posts.isEmpty()) { r ->
            runOnUiThread {
                if (gen != medalMuseumGen) return@runOnUiThread
                r.onSuccess { html ->
                    val parsed = Medals.parseMuseumThread(html, tid)
                    if (parsed == null) {
                        if (posts.isEmpty()) {
                            medalState = medalState.copy(museumLoading = false, museumError = "博物馆帖子解析失败")
                        } else {
                            medalState = medalState.copy(museumLoading = false)
                        }
                        return@onSuccess
                    }
                    parsed.posts.forEach { post ->
                        if (posts.none { it.pid == post.pid }) posts.add(post)
                    }
                    val thread = MuseumThread(
                        tid = tid,
                        title = parsed.title.ifBlank { title },
                        url = Medals.museumThreadUrl(tid),
                        posts = posts.toList(),
                        pageNo = parsed.pageNo,
                        pageCount = parsed.pageCount
                    )
                    MedalStore.saveMuseumThread(thread)
                    val more = parsed.pageNo < parsed.pageCount && parsed.pageNo < 6
                    medalState = medalState.copy(
                        museumThread = thread,
                        museumLoading = more,
                        museumError = null
                    )
                    if (more) fetchMuseumPages(gen, tid, parsed.pageNo + 1, posts, thread.title)
                }.onFailure { e ->
                    medalState = medalState.copy(
                        museumLoading = false,
                        museumError = if (posts.isEmpty()) e.message ?: "博物馆帖子加载失败" else null
                    )
                }
            }
        }
    }

    private fun searchMuseumForMedal(name: String) {
        if (name.isBlank()) return
        medalState = medalState.copy(
            museumSearchLoading = true,
            museumSearchHits = emptyList(),
            museumSearchError = null
        )
        fetchPage(Medals.museumSearchUrl(name), fresh = true) { r ->
            runOnUiThread {
                r.onSuccess { html ->
                    val hits = Medals.parseMuseumSearch(html, name)
                    medalState = medalState.copy(
                        museumSearchLoading = false,
                        museumSearchHits = hits,
                        museumSearchError = if (hits.isEmpty()) "博物馆版块里没有搜到对应帖子" else null
                    )
                    val best = hits.firstOrNull()
                    val key = Medals.normalizeName(Medals.museumSearchKeyword(name))
                    if (best != null && Medals.normalizeName(best.name).contains(key)) {
                        rememberMuseumHit(name, best)
                    }
                }.onFailure { e ->
                    medalState = medalState.copy(
                        museumSearchLoading = false,
                        museumSearchError = e.message ?: "博物馆搜索失败"
                    )
                }
            }
        }
    }

    private fun rememberMuseumHit(shopName: String, hit: MuseumMedal) {
        val catalog = Medals.rememberMuseumMatch(medalState.museum, shopName, hit)
        MedalStore.saveMuseum(catalog)
        medalState = medalState.copy(
            museum = catalog,
            museumSearchHits = emptyList(),
            museumSearchError = null,
            museumSearchLoading = false
        )
        loadMuseumThread(hit.url)
    }

    private fun buyShopMedal(medal: ShopMedal) {
        val formhash = medalState.shop?.formhash.orEmpty()
        if (formhash.isBlank()) {
            toast("购买凭证还没准备好，请先刷新商城缓存")
            return
        }
        if (medalState.buyBusy) return
        medalState = medalState.copy(buyBusy = true, buyMessage = null)
        HttpFetch.postForm(Medals.SHOP_URL, Medals.buyBody(formhash, medal.id), Medals.shopUrl(medal.categoryFid)) { r ->
            runOnUiThread {
                medalState = medalState.copy(buyBusy = false)
                r.onSuccess { html ->
                    val (ok, message) = Medals.parseBuyResult(html)
                    medalState = medalState.copy(buyMessage = message)
                    toast(message)
                    if (ok) {
                        loadMyMedals(force = true)
                        refreshMedalCache()
                    }
                }.onFailure { e ->
                    val message = e.message ?: "购买失败"
                    medalState = medalState.copy(buyMessage = message)
                    toast(message)
                }
            }
        }
    }

    private fun loadPointsAll(reset: Boolean) {
        val filter = if (reset) CreditFilter() else pointsState.filter
        val page = if (reset) 1 else pointsState.logPage?.pageNo ?: 1
        // 首次进入立刻显示骨架；重试时保留已有数据，只在原内容上更新。
        pointsState = pointsState.copy(
            filter = filter,
            summaryLoading = true,
            logLoading = true,
            refreshing = pointsState.summary != null || pointsState.logPage != null,
            error = null,
            logError = null,
            needLogin = false
        )
        loadPointsSummary()
        loadPointsLog(filter, page)
    }

    private fun loadPointsSummary() {
        val gen = ++pointsSummaryGen
        Diag.log("points", "summary load gen=" + gen)
        HttpFetch.getPage(Points.BASE_URL, fresh = true) { r ->
            runOnUiThread {
                if (gen != pointsSummaryGen) return@runOnUiThread
                r.onSuccess { html ->
                    if (Points.isLoginPage(html)) {
                        pointsState = pointsState.copy(
                            summaryLoading = false, logLoading = false, refreshing = false,
                            needLogin = true, error = null
                        )
                        return@onSuccess
                    }
                    val summary = runCatching { Points.parseSummary(html) }.getOrNull()
                    if (summary == null) {
                        pointsState = pointsState.copy(
                            summaryLoading = false, refreshing = false,
                            error = "积分明细解析失败"
                        )
                    } else {
                        pointsState = pointsState.copy(
                            summary = summary, summaryLoading = false, refreshing = false,
                            error = null, needLogin = false
                        )
                    }
                }.onFailure { e ->
                    pointsState = pointsState.copy(
                        summaryLoading = false, refreshing = false,
                        error = e.message ?: "积分明细加载失败"
                    )
                }
            }
        }
    }

    private fun loadPointsLog(filter: CreditFilter, page: Int) {
        val gen = ++pointsLogGen
        val safePage = page.coerceAtLeast(1)
        pointsState = pointsState.copy(filter = filter, logLoading = true, logError = null)
        Diag.log("points", "log load page=" + safePage + " filter=" + filter.formBody())
        Points.fetchLog(filter, safePage) { r ->
            runOnUiThread {
                if (gen != pointsLogGen) return@runOnUiThread
                r.onSuccess { html ->
                    if (Points.isLoginPage(html)) {
                        pointsState = pointsState.copy(
                            summaryLoading = false, logLoading = false, refreshing = false,
                            needLogin = true, logError = null
                        )
                        return@onSuccess
                    }
                    val parsed = runCatching { Points.parseLog(html) }.getOrNull()
                    if (parsed == null) {
                        pointsState = pointsState.copy(
                            logLoading = false, refreshing = false,
                            logError = "积分记录解析失败"
                        )
                    } else {
                        pointsState = pointsState.copy(
                            logPage = parsed,
                            options = if (parsed.options.usable()) parsed.options else pointsState.options,
                            filter = filter,
                            logLoading = false, refreshing = false,
                            logError = null, needLogin = false
                        )
                    }
                }.onFailure { e ->
                    pointsState = pointsState.copy(
                        logLoading = false, refreshing = false,
                        logError = e.message ?: "积分记录加载失败"
                    )
                }
            }
        }
    }

    private fun tidOf(url: String): String? = Site.threadTidOf(url)

    /** 统一成帖子正文页地址，丢掉 highlight 之类的搜索参数，避免拿到奇怪的页面 */
    private fun canonicalThreadUrl(url: String): String {
        val tid = tidOf(url) ?: return url
        return "https://www.gamemale.com/thread-$tid-1-1.html"
    }

    /** 规范地址但保留当前页。没写页码时按第 1 页。 */
    private fun canonicalThreadPageUrl(url: String): String {
        val tid = tidOf(url) ?: return url
        val page = Regex("thread-\\d+-(\\d+)-").find(url)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("[?&]page=(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull()
            ?: 1
        return "https://www.gamemale.com/thread-$tid-${page.coerceAtLeast(1)}-1.html"
    }

    private fun looksLikeThread(html: String): Boolean =
        html.contains("id=\"postlist\"") || html.contains("id='postlist'")

    /** 找到点击帖子时所在的那个列表（帖子/板块/关注/发现/个人主题），顺序用于左右滑切帖。 */
    private fun threadListContextFor(item: ThreadItem): List<ThreadItem> {
        val tid = item.tid.ifBlank { tidOf(item.url).orEmpty() }
        fun List<ThreadItem>.hasTid(): Boolean =
            any { it.tid == tid || tidOf(canonicalThreadUrl(it.url)) == tid }
        fun pick(page: ForumPage?): List<ThreadItem>? {
            val list = page?.threads ?: return null
            return list.takeIf { it.hasTid() }
        }
        fun exploreList(): List<ThreadItem>? {
            val feed = exploreHome?.feeds?.getOrNull(exploreFeed) ?: return null
            val list = feed.threads.map {
                ThreadItem(
                    tid = it.tid, title = it.title, url = it.url, typeName = null,
                    author = it.author, date = "", replies = "", views = "", sticky = false,
                    thumbs = it.thumbs, board = it.board, authorUid = it.authorUid,
                    boardUrl = it.boardUrl
                )
            }
            return list.takeIf { it.hasTid() }
        }
        val route = routes.top
        val inRoute: List<ThreadItem>? = when (route) {
            is AppRoute.Forum -> pick(forumPage)
            is AppRoute.Profile -> pick(profileVm.threads)
            is AppRoute.ProfileSearch -> LocalSearchStore.get(route.id)?.threads?.takeIf { it.hasTid() }
            AppRoute.Home -> when (homeTab) {
                FOLLOW_TAB -> {
                    if (currentFollowUrl() == FollowStore.ALL_URL) {
                        pick(homeVm.followAllPage)
                    } else {
                        pick(currentFollowPage()) ?: pick(homeVm.followAllPage)
                    }
                }
                EXPLORE_TAB -> exploreList()
                else -> pick(profileVm.threads)
            }
            else -> null
        }
        // 只采用当前路由对应的列表，避免从非列表入口进入时误用上一个页面的残留列表。
        return inRoute ?: listOf(item)
    }

    private fun openThread(item: ThreadItem) {
        openThreadUrl(canonicalThreadUrl(item.url), item.title, listContext = threadListContextFor(item))
    }

    /** 从任意入口（列表 / 搜索 / 浏览记录 / 深链）打开帖子 */
    private fun openThreadUrl(
        rawUrl: String,
        title: String,
        listContext: List<ThreadItem>? = null,
        replaceTop: Boolean = false,
        swipeDirection: Int = 0
    ) {
        val url = canonicalThreadUrl(rawUrl)
        openThreadTid = tidOf(url)
        val contextTid = tidOf(url).orEmpty()
        threadSwipeList = listContext?.takeIf { list ->
            list.any { tidOf(canonicalThreadUrl(it.url)) == contextTid }
        }?.map { it.copy(url = canonicalThreadUrl(it.url)) }.orEmpty()
        threadSwipeTid = if (threadSwipeList.isNotEmpty()) contextTid else ""
        val routeTitle = title.takeIf(HistoryTitle::usable) ?: "帖子"
        // 浏览记录推迟到正文真的解析成功后再写：
        // 帖子被删/审核中时不应该留下一条「帖子」这种空标题记录。
        // 历史里已经存成「网页无法打开」的脏标题也先收起来，等正文解析出真标题再换。
        val topNow = routes.top
        if (replaceTop && topNow is AppRoute.Thread) {
            val arrival = when {
                swipeDirection > 0 -> NavArrival.SwipeNext
                swipeDirection < 0 -> NavArrival.SwipePrev
                else -> NavArrival.InPlace
            }
            routes.replaceTop(AppRoute.Thread(url, routeTitle), arrival)
            Diag.log("nav", "replace thread " + url + " arrival=" + arrival + " -> " + navTrace())
        } else {
            routes.push(AppRoute.Thread(url, routeTitle))
            Diag.log("nav", "push thread " + url + " -> " + navTrace())
        }
        val tid = tidOf(url)
        threadPage = null
        editPage(url) { it.copy(loading = false, error = null) }

        // 已经解析过的正文直接复用。重复打开同一帖不再读盘和解析几百 KB HTML，
        // 否则 420ms 的进入动画刚开始就被 UI 线程堵住，视觉上像突然跳到中间。
        val shown = threadFor(url)
        if (shown != null) {
            showThread(url, shown)
            rememberThread(url, shown)
            val cached = tid?.let { threadCache[it] }
            if (cached != null) {
                lastHtml = cached
                verifyThreadLater(url, shown)
            } else {
                load(url)
            }
            return
        }

        val cached = tid?.let { threadCache[it] }
        if (cached != null) {
            openCachedThread(url, cached)
            return
        }
        if (tid != null) {
            // 磁盘读取同样移出点击线程；解析完成前由统一的帖子骨架承接过渡。
            bgParse({ cache.read(tid) }) { result ->
                if (!showingThread(url)) return@bgParse
                val html = result.getOrNull()?.first
                if (html != null) openCachedThread(url, html) else load(url)
            }
            return
        }
        // 请求地址必须跟 nav 里的规范地址一致，否则回包会被判成「过期响应」而整页空白
        load(url)
    }

    private fun showingThread(url: String): Boolean {
        val top = routes.top as? AppRoute.Thread ?: return false
        return pageKey(top.url) == pageKey(url)
    }

    /** 异步还原磁盘/内存 HTML；任何旧页面回调都不能覆盖后来打开的另一篇。 */
    private fun openCachedThread(url: String, cached: String) {
        if (!showingThread(url)) return
        if (!looksLikeThread(cached)) {
            tidOf(url)?.let { threadCache.remove(it) }
            load(url)
            return
        }
        bgParse({ Site.parseThread(cached) }) { result ->
            if (!showingThread(url)) return@bgParse
            val tp = result.getOrNull()
            if (tp == null) {
                load(url)
                return@bgParse
            }
            showThread(url, tp)
            lastHtml = cached
            refreshLogin(cached)
            rememberThread(url, tp)
            verifyThreadLater(url, tp)
        }
    }

    /** 切分类 / 翻页：仍在当前列表页内换数据 */
    fun goList(url: String) {
        val target = mobileListUrl(url)
        when (val n = routes.top) {
            is AppRoute.Thread -> {
                routes.replaceTop(AppRoute.Thread(target, n.title), NavArrival.InPlace)
                threadPage = null
            }
            is AppRoute.Forum -> routes.replaceTop(n.copy(url = target), NavArrival.InPlace)
            AppRoute.Home -> when (homeTab) {
                0 -> animeUrl = target
                1 -> gameUrl = target
                else -> routes.push(AppRoute.Forum(target, forumTitle()))
            }
            else -> routes.push(AppRoute.Forum(target, forumTitle()))
        }
        linkLoad(target, NavArrival.InPlace)
    }

    private fun linkLoad(raw: String, arrival: NavArrival = NavArrival.Enter) {
        if (raw == FollowStore.ALL_URL) {
            loadAllFollow(force = true)
            return
        }
        val url = mobileListUrl(raw)
        if (url.isBlank() || !url.startsWith("http")) {
            toast("这个分类入口没有有效链接")
            return
        }
        // 同一板块内切标签：先把路由换到新标签地址并保留原 logo/板块名，
        // 这样界面立刻看到新地址的 refreshing 状态，刷新动画才会转起来；
        // 列表先沿用旧内容，等响应回来再替换。
        val topNow = routes.top
        if (arrival == NavArrival.InPlace && topNow is AppRoute.Forum &&
            boardFidOf(topNow.url) != null && boardFidOf(topNow.url) == boardFidOf(url)
        ) {
            routes.replaceTop(AppRoute.Forum(url, topNow.title, topNow.icon), NavArrival.InPlace)
        }
        // 帖子翻页期间旧页正文仍在屏上，而新页的 loading 状态挂在另一个 pageKey 上。
        // 用一个独立令牌让旧页立刻出现 COUI 加载弹窗，响应回来时只清自己那一轮。
        val keyNow = if (topNow is AppRoute.Thread) pageKey(topNow.url) else ""
        val keyNext = pageKey(url)
        val pagingKey = if (arrival == NavArrival.InPlace &&
            keyNow.startsWith("thread:") && keyNext.startsWith("thread:") && keyNow != keyNext
        ) {
            keyNext.also {
                threadVm.pagingKey = it
                Diag.log("thread", "翻页加载 " + keyNow + " -> " + it)
            }
        } else null
        begin(url)
        fetchPage(url) { r ->
            runOnUiThread {
              try {
                editPage(url) { it.copy(loading = false) }
                r.onSuccess { html ->
                    lastHtml = html
                    if (url.contains("search.php")) {
                        val issue = Site.searchIssue(html)
                        if (issue is Site.SearchIssue.Limited) {
                            fail(url, Site.searchLimitMessage(issue.seconds))
                            return@onSuccess
                        }
                    }
                    runCatching {
                        refreshLogin(html)
                        if (url.contains("mod=viewthread") || url.contains("thread-")) {
                            val tp = Site.parseThread(html)
                            val fallbackTitle = (routes.top as? AppRoute.Thread)?.title ?: "帖子"
                            showAsThread(url, tp.subject.takeIf(HistoryTitle::usable) ?: fallbackTitle, arrival)
                            if (tp.posts.isNotEmpty()) {
                                showThread(url, tp)
                                ok(url)
                            } else {
                                applyThreadHtml(html, url)
                            }
                        } else {
                            var fp = parseListHtml(html, url)
                            val shown = fp.copy(
                                cats = mergeCats(prevCats(url), fp.cats),
                                threads = withCachedThumbs(fp.threads)
                            )
                            showForum(url, shown)
                            loadedForumUrl = url
                            ok(url)
                            val keepTitle = routes.showBottomBar &&
                                (url.contains("fid=150") || url.contains("fid=152"))
                            val title = if (keepTitle) forumTitle().takeIf { it.isNotBlank() } else null
                            retargetForum(url, title ?: fp.title.ifBlank { "版块" }, arrival)
                        }
                    }.onFailure { fail(url, "解析失败：" + (it.message ?: it.javaClass.simpleName)) }
                }.onFailure { fail(url, it.message ?: "加载失败") }
              } finally {
                if (pagingKey != null && threadVm.pagingKey == pagingKey) threadVm.pagingKey = null
              }
            }
        }
    }

    /** 进入浏览记录时留一行统计：总条数、被屏蔽词命中的条数、首条帖子，排查「没记录」时直接看日志。 */
    private fun logHistoryView() {
        runCatching {
            val hidden = history.count { ContentPrefs.hit(it.title, blockedWords) }
            val top = history.maxByOrNull { it.ts }
            Diag.log(
                "history",
                "列表 total=" + history.size + " 屏蔽命中=" + hidden +
                    " 首条=" + (top?.let { it.tid.toString() + ":" + it.title.take(32) } ?: "无")
            )
        }
    }

    /**
     * 启动时把浏览记录里被错误页污染的标题，用帖子缓存索引里的真实标题修回来。
     * 只处理标题不可用的条目，不重排、不新增、不删除。
     */
    private fun repairHistoryTitles() {
        runCatching {
            val bad = history.filter { !HistoryTitle.usable(it.title) }
            if (bad.isEmpty()) return
            val fixes = bad.mapNotNull { e ->
                cache.title(e.tid.toString())
                    ?.takeIf(HistoryTitle::usable)
                    ?.let { title -> e.tid to title }
            }.toMap()
            if (fixes.isEmpty()) return
            history = HistoryStore.repairTitles(this, fixes)
        }
    }

    /** 用帖子缓存里的原有分类标签，后台回填旧收藏/浏览记录里缺失的标签 */
    private fun backfillEntryTags() {
        val need = (history.filter { it.tag.isBlank() }.map { it.tid } +
            watchLater.filter { it.tag.isBlank() }.map { it.tid }).distinct()
        if (need.isEmpty()) return
        parsePool.execute {
            runCatching {
                val fixes = LinkedHashMap<Long, String>()
                for (tid in need) {
                    val tag = cache.tag(tid.toString()) ?: continue
                    if (tag.isNotBlank()) fixes[tid] = tag
                }
                if (fixes.isEmpty()) return@execute
                val nextHistory = HistoryStore.retagMany(applicationContext, fixes)
                val nextWatch = WatchStore.retagMany(applicationContext, fixes)
                runOnUiThread {
                    history = nextHistory
                    watchLater = nextWatch
                }
            }
        }
    }

    /** 导出全部用户数据（不含账号与帖子缓存）到用户选定的 zip。 */
    private fun runExportData(uri: Uri) {
        toast("正在导出数据…")
        Thread {
            val res = runCatching { DataBackup.export(this, uri) }
            runOnUiThread {
                res.onSuccess { r ->
                    Diag.log("backup", "导出 files=${r.files} attachments=${r.attachments} prefs=${r.prefs} bytes=${r.bytes}")
                    toast("已导出：%d 项数据，%d 个附件".format(r.files + r.prefs, r.attachments))
                }.onFailure { toast("导出失败：" + (it.message ?: "未知错误")) }
            }
        }.start()
    }

    /** 从备份 zip 恢复数据并立刻刷新界面上的各项状态。 */
    private fun runImportData(uri: Uri) {
        toast("正在导入数据…")
        Thread {
            val res = runCatching { DataBackup.import(this, uri) }
            runOnUiThread {
                res.onSuccess { r ->
                    Diag.log("backup", "导入 files=${r.files} attachments=${r.attachments} prefs=${r.prefs}")
                    reloadAfterRestore()
                    toast("已导入：%d 项数据，%d 个附件".format(r.files + r.prefs, r.attachments))
                }.onFailure { toast("导入失败：" + (it.message ?: "未知错误")) }
            }
        }.start()
    }

    /** 导入后把内存里的设置与各清单重新读一遍，界面即时生效。 */
    private fun reloadAfterRestore() {
        val prefs = getSharedPreferences("gm", MODE_PRIVATE)
        follows = FollowStore.withAll(FollowStore.load(this))
        followIndex = followIndex.coerceIn(0, (follows.size - 1).coerceAtLeast(0))
        allFollowLoaded = false
        homeVm.followAllPage = null
        history = HistoryStore.load(this)
        watchLater = WatchStore.load(this)
        readTids = ReadStore.load(this)
        val content = ContentPrefs.load(this)
        blockedWords = content.first
        watchWords = content.second
        blockedUsers = BlockStore.load(this)
        attachments = AttachmentStore.load(this)
        loadAutoTaskPrefs(prefs)
        val systemDark = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        themeMode = prefs.getInt("themeMode", if (prefs.getBoolean("dark", systemDark)) 1 else 2)
        darkMode = when (themeMode) {
            1 -> true
            2 -> false
            else -> systemDark
        }
        blurBg = prefs.getBoolean("blurBg", true)
        highContrast = prefs.getBoolean("highContrast", true)
        fontScale = prefs.getFloat("fontScale", 1f)
        navIconOnly = prefs.getBoolean("navIconOnly", false)
        threadSwipeEnabled = prefs.getBoolean("threadSwipe", false)
        postStandardMode = prefs.getBoolean("postStandard", false)
        cacheMb = prefs.getInt("cacheMb", cacheMb)
        cache.limitMb = cacheMb
        searchHistory = prefs.getString("searchHistory", "").orEmpty()
            .split("\n").filter { it.isNotBlank() }
        SearchModeStore.load(prefs.getString("searchMode", SearchKind.Forum.mod))
        refreshCacheStats()
        applyStatusBar()
    }

    private fun uidFromProfileUrl(url: String): String =
        Regex("[?&]uid=(\\d+)").find(url)?.groupValues?.get(1).orEmpty()

    private fun openProfile(uid: String, name: String) {
        if (!Accounts.isValidUid(uid)) {
            toast("无法获取该用户的 UID")
            return
        }
        if (routes.top !is AppRoute.Profile || (routes.top as? AppRoute.Profile)?.uid != uid) {
            routes.push(AppRoute.Profile(uid, name))
        }
        loadProfile(uid, name, force = false)
    }

    private fun ensureMyProfile(force: Boolean = false) {
        val uid = currentAccountId
        if (!loggedIn || !Accounts.isValidUid(uid)) return
        val tab = profileVm.selfTab
        if (!force) {
            val autoDone = profileVm.selfAutoRefreshedUid == uid
            if (!autoDone && tab <= 1) {
                // 冷启动初次进入「我」：落在收藏/浏览记录时不联网刷新，只铺本地快照；
                // 等初次进入主题/日志/相册再触发一次自动刷新。
                showMyProfileSnapshotOnly(uid!!, loginName ?: "我")
                return
            }
            if (!autoDone) profileVm.selfAutoRefreshedUid = uid
        } else {
            profileVm.selfAutoRefreshedUid = uid
        }
        loadProfile(uid!!, loginName ?: "我", force)
    }

    /** 「我」页只展示本地快照、不发网络请求，等待用户进入主题/日志/相册时再自动刷新。 */
    private fun showMyProfileSnapshotOnly(uid: String, name: String) {
        if (profileVm.uid == uid && (
                profileVm.overview != null || profileVm.threads != null ||
                    profileVm.blogs.isNotEmpty() || profileVm.albums.isNotEmpty()
                )
        ) return
        if (profileVm.uid.isNotBlank() && profileVm.uid != uid) {
            saveProfileSnapshot(profileVm.uid)
            resetProfileData()
        }
        profileVm.uid = uid
        profileVm.displayName = name
        applyProfileSnapshot(uid)
        // 不设置 loading/refreshing，避免收藏/浏览记录 tab 被拉进刷新流程。
        profileVm.loading = false
        profileVm.refreshing = false
    }

    private fun resetProfileData() {
        profileVm.networkLoaded = false
        profileVm.overview = null
        profileVm.threads = null
        profileVm.blogs = emptyList()
        profileVm.albums = emptyList()
        profileVm.albumOpen = null
        profileVm.closeSearch()
        profileVm.refreshing = false
        profileVm.blogGen++
        profileVm.blogUrl = ""
        profileVm.blogPage = null
        profileVm.blogLoading = false
        profileVm.blogRefreshing = false
        profileVm.blogError = null
    }

    private fun saveProfileSnapshot(uid: String = profileVm.uid) {
        if (!Accounts.isValidUid(uid) || profileVm.uid != uid) return
        if (profileVm.overview == null && profileVm.threads == null &&
            profileVm.blogs.isEmpty() && profileVm.albums.isEmpty()
        ) return
        ProfileSnapshotStore.put(
            uid,
            ProfileSnapshotStore.Snapshot(
                uid = uid,
                displayName = profileVm.displayName,
                overview = profileVm.overview,
                threads = profileVm.threads,
                blogs = profileVm.blogs,
                albums = profileVm.albums
            )
        )
    }

    private fun applyProfileSnapshot(uid: String): Boolean {
        val snap = ProfileSnapshotStore.get(uid) ?: return false
        profileVm.overview = snap.overview?.let { ov ->
            val lv = UserLevelStore.get(uid).ifBlank { ov.level }
            if (lv.isNotBlank()) {
                UserLevelStore.put(uid, lv)
                ov.copy(level = lv)
            } else ov
        }
        profileVm.threads = snap.threads
        profileVm.blogs = snap.blogs
        profileVm.albums = snap.albums
        if (snap.displayName.isNotBlank()) profileVm.displayName = snap.displayName
        Diag.log("profile", "snapshot uid=" + uid + " threads=" + (snap.threads?.threads?.size ?: 0))
        return true
    }

    /** 并行拉个人主页概览、主题、日志、相册；刷新时保留旧内容直到新数据回来。 */
    private fun loadProfile(uid: String, name: String, force: Boolean = false) {
        if (!Accounts.isValidUid(uid)) return
        if (!force && profileVm.uid == uid &&
            (profileVm.loading || (profileVm.networkLoaded && profileVm.overview != null))
        ) {
            // 同一用户且已有数据，不重复请求；切到「我」时若已有旧数据也不重拉。
            // 仅铺了本地快照（networkLoaded=false）不算已刷新，进入主题/日志/相册后仍会补一次。
            return
        }
        val gen = ++profileVm.gen
        val switched = profileVm.uid != uid
        if (switched && profileVm.uid.isNotBlank()) saveProfileSnapshot(profileVm.uid)
        profileVm.uid = uid
        profileVm.displayName = name
        if (switched) resetProfileData()
        if (profileVm.overview == null && profileVm.threads == null &&
            profileVm.blogs.isEmpty() && profileVm.albums.isEmpty()
        ) {
            applyProfileSnapshot(uid)
        }
        val hasContent = profileVm.overview != null || profileVm.threads != null ||
            profileVm.blogs.isNotEmpty() || profileVm.albums.isNotEmpty()
        profileVm.networkLoaded = true
        profileVm.refreshing = hasContent
        profileVm.loading = true
        profileVm.error = null
        Diag.log("profile", "load uid=" + uid + " force=" + force)
        var remaining = 4
        var failed = 0
        fun finish(ok: Boolean) {
            if (!ok) failed++
            remaining--
            if (remaining <= 0 && gen == profileVm.gen && profileVm.uid == uid) {
                profileVm.loading = false
                profileVm.refreshing = false
                if (failed >= 4 && profileVm.overview == null && profileVm.threads == null) {
                    profileVm.error = "个人主页加载失败，请检查网络后重试"
                }
                saveProfileSnapshot(uid)
            }
        }
        HttpFetch.get(Site.profileHomeUrl(uid)) { r ->
            if (gen != profileVm.gen || profileVm.uid != uid) return@get
            r.onSuccess { html ->
                runCatching { Site.parseProfileOverview(html, uid) }.onSuccess { ov ->
                    val level = ov.level.ifBlank { UserLevelStore.get(uid) }
                    val merged = if (level.isBlank()) ov else ov.copy(level = level)
                    if (level.isNotBlank()) UserLevelStore.put(uid, level)
                    if (gen == profileVm.gen && profileVm.uid == uid) {
                        profileVm.overview = merged
                        if (merged.username.isNotBlank()) profileVm.displayName = merged.username
                        if (level.isNotBlank()) patchProfileBlogLevel(uid, level)
                        maybeProbeProfileLevel(uid)
                    }
                    finish(true)
                }.onFailure { finish(false) }
            }.onFailure { finish(false) }
        }
        HttpFetch.get(Site.profileThreadUrl(uid)) { r ->
            if (gen != profileVm.gen || profileVm.uid != uid) return@get
            r.onSuccess { html ->
                runCatching {
                    val owner = profileVm.overview?.username?.takeIf { it.isNotBlank() }
                        ?: profileVm.displayName.ifBlank { "用户" }
                    Site.parseProfileThreads(html, uid, owner)
                }.onSuccess { fp ->
                    if (gen == profileVm.gen && profileVm.uid == uid) {
                        profileVm.threads = fp
                        maybeProbeProfileLevel(uid)
                    }
                    finish(true)
                }.onFailure { finish(false) }
            }.onFailure { finish(false) }
        }
        HttpFetch.get(Site.profileBlogUrl(uid)) { r ->
            if (gen != profileVm.gen || profileVm.uid != uid) return@get
            r.onSuccess { html ->
                runCatching { Site.parseProfileBlogs(html) }.onSuccess { list ->
                    if (gen == profileVm.gen && profileVm.uid == uid) profileVm.blogs = list
                    finish(true)
                }.onFailure { finish(false) }
            }.onFailure { finish(false) }
        }
        HttpFetch.get(Site.profileAlbumUrl(uid)) { r ->
            if (gen != profileVm.gen || profileVm.uid != uid) return@get
            r.onSuccess { html ->
                runCatching { Site.parseProfileAlbums(html) }.onSuccess { list ->
                    if (gen == profileVm.gen && profileVm.uid == uid) profileVm.albums = list
                    finish(true)
                }.onFailure { finish(false) }
            }.onFailure { finish(false) }
        }
    }

    private fun openProfileAlbum(album: ProfileAlbum) {
        val ag = ++profileVm.albumGen
        profileVm.albumOpen = album
        profileVm.albumPhotos = emptyList()
        profileVm.albumNotice = ""
        profileVm.albumNoticeHtml = ""
        profileVm.albumLoading = true
        HttpFetch.get(album.url) { r ->
            if (ag != profileVm.albumGen) return@get
            profileVm.albumLoading = false
            r.onSuccess { html ->
                val detail = runCatching { Site.parseProfileAlbumDetail(html) }.getOrDefault(ProfileAlbumDetail())
                if (ag == profileVm.albumGen) {
                    profileVm.albumPhotos = detail.photos
                    profileVm.albumNotice = detail.notice.ifBlank { "这个相册里还没有图片" }
                    profileVm.albumNoticeHtml = detail.noticeHtml
                }
            }.onFailure {
                profileVm.albumNotice = "相册加载失败：" + (it.message ?: "未知错误")
                profileVm.albumNoticeHtml = ""
            }
        }
    }

    private fun profileLink(): String =
        profileVm.uid.takeIf { Accounts.isValidUid(it) }?.let(Site::profilePublicUrl) ?: ""

    private fun profileTitleName(): String =
        profileVm.overview?.username?.takeIf { it.isNotBlank() }
            ?: profileVm.displayName.ifBlank { "GameMale 用户" }

    private fun shareProfile() {
        val url = profileLink()
        if (url.isBlank()) { toast("当前还没有主页地址"); return }
        val title = profileTitleName()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title + " 的个人主页")
            putExtra(Intent.EXTRA_TEXT, title + " 的个人主页\n" + url)
        }
        runCatching { startActivity(Intent.createChooser(intent, "分享个人主页")) }
            .onFailure { toast("没有可分享的应用") }
    }

    private fun copyProfileLink() {
        val url = profileLink()
        if (url.isBlank()) { toast("当前还没有主页地址"); return }
        runCatching {
            val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("主页链接", url))
            toast("主页链接已复制")
        }.onFailure { toast("复制失败：" + (it.message ?: "")) }
    }

    private fun openProfileInBrowser() {
        val url = profileLink()
        if (url.isBlank()) { toast("当前还没有主页地址"); return }
        openInBrowser(url)
    }

    private fun refreshProfile() {
        val uid = profileVm.uid
        if (!Accounts.isValidUid(uid)) { toast("个人主页还没加载好"); return }
        loadProfile(uid, profileVm.displayName, force = true)
    }

    private fun openProfileBlog(blog: ProfileBlog) {
        val url = blog.url
        if (url.isBlank()) {
            toast("这条日志没有有效链接")
            return
        }
        routes.push(AppRoute.Blog(url, blog.title))
        loadBlog(url)
    }

    /**
     * 个人主页 / 「我」页的本地搜索：范围覆盖当前页面所有可用内容，
     * 生成快照后压入与全站搜索结果同样的列表结果页。
     * self=true 时搜索收藏、浏览记录、主题、日志；他人主页搜索主题、日志。
     */
    private fun openProfileSearch(raw: String, self: Boolean) {
        val q = raw.trim()
        if (q.isBlank()) return
        pushSearchHistory(q)
        val uid = profileVm.uid
        val name = profileVm.overview?.username?.takeIf { it.isNotBlank() }
            ?: profileVm.displayName
        val avatar = profileVm.overview?.avatar.orEmpty()
        val found = LinkedHashMap<String, ThreadItem>()
        val blogs = ArrayList<ProfileBlog>()

        fun matches(vararg parts: String): Boolean =
            parts.any { it.contains(q, ignoreCase = true) }

        fun threadKey(tid: String, url: String): String {
            val clean = tid.trim()
            if (clean.isNotEmpty() && clean.all(Char::isDigit)) return "t:$clean"
            val fromUrl = Regex("thread-(\\d+)").find(url)?.groupValues?.get(1)
            return if (fromUrl != null) "t:$fromUrl" else "u:$url"
        }

        fun addThread(item: ThreadItem, key: String) {
            val old = found[key]
            found[key] = if (old == null) item else old.copy(
                title = old.title.ifBlank { item.title },
                author = old.author.ifBlank { item.author },
                date = old.date.ifBlank { item.date },
                replies = old.replies.ifBlank { item.replies },
                views = old.views.ifBlank { item.views },
                typeName = old.typeName ?: item.typeName,
                thumbs = if (old.thumbs.isNotEmpty()) old.thumbs else item.thumbs,
                avatar = old.avatar.ifBlank { item.avatar },
                authorUid = old.authorUid.ifBlank { item.authorUid }
            )
        }

        fun addEntry(tid: Long, rawTitle: String, url: String, source: String, tag: String = "") {
            val title = rawTitle.takeIf { HistoryTitle.usable(it) } ?: "帖子 $tid"
            if (!matches(title)) return
            val thumbs: List<String> = ThumbStore.get(tid.toString()).take(3).map { url ->
                ImageStore.local(url)?.let { Uri.fromFile(it).toString() } ?: url
            }
            addThread(
                ThreadItem(
                    tid = tid.toString(),
                    title = title,
                    url = url,
                    typeName = tag.takeIf { it.isNotBlank() },
                    author = "",
                    date = "",
                    replies = "",
                    views = "",
                    sticky = false,
                    thumbs = thumbs,
                    board = source
                ),
                threadKey(tid.toString(), url)
            )
        }

        if (self) {
            watchLater.forEach { addEntry(it.tid, it.title, it.url, "收藏", it.tag) }
            history.forEach { addEntry(it.tid, it.title, it.url, "浏览记录", it.tag) }
        }
        profileVm.threads?.threads.orEmpty().forEach { t ->
            val title = t.title.takeIf { it.isNotBlank() } ?: return@forEach
            if (!matches(title, t.author, t.board, t.typeName.orEmpty())) return@forEach
            addThread(
                t.copy(board = t.board.ifBlank { "主题" }, avatar = t.avatar.ifBlank { avatar }),
                threadKey(t.tid, t.url)
            )
        }
        profileVm.blogs.filter { matches(it.title, it.summary) }.forEach { b ->
            blogs.add(b)
            val title = b.title.ifBlank { "日志" }
            val thumb: String? = b.thumb.takeIf { it.isNotBlank() }?.let {
                ImageStore.local(it)?.let { file -> Uri.fromFile(file).toString() } ?: it
            }
            addThread(
                ThreadItem(
                    tid = "blog-" + b.id.ifBlank { Math.abs(b.url.hashCode()).toString() },
                    title = title,
                    url = b.url,
                    typeName = null,
                    author = name,
                    date = b.date,
                    replies = b.comments,
                    views = b.reads,
                    sticky = false,
                    thumbs = if (thumb != null) listOf(thumb) else emptyList(),
                    avatar = avatar,
                    board = "日志",
                    authorUid = uid
                ),
                "b:" + b.url
            )
        }
        val id = LocalSearchStore.put(
            LocalSearchResult(
                query = q,
                uid = uid,
                threads = found.values.toList(),
                blogs = blogs
            )
        )
        routes.push(AppRoute.ProfileSearch(id, q))
    }

    /** 日志详情走直连取页，解析成 ThreadPage 后复用帖子详情页渲染。 */
    private fun loadBlog(url: String, force: Boolean = false) {
        if (url.isBlank()) return
        if (!force && profileVm.blogUrl == url &&
            (profileVm.blogLoading || profileVm.blogPage != null)
        ) return
        val gen = ++profileVm.blogGen
        val keep = profileVm.blogPage?.takeIf { profileVm.blogUrl == url }
        profileVm.blogUrl = url
        profileVm.blogPage = keep
        profileVm.blogError = null
        profileVm.blogLoading = true
        profileVm.blogRefreshing = keep != null
        Diag.log("blog", "load url=" + url + " force=" + force)
        HttpFetch.get(url) { r ->
            if (gen != profileVm.blogGen || profileVm.blogUrl != url) return@get
            profileVm.blogLoading = false
            profileVm.blogRefreshing = false
            r.onSuccess { html ->
                runCatching { fillKnownLevels(Site.parseBlog(html, url)) }.onSuccess { page ->
                    if (gen == profileVm.blogGen && profileVm.blogUrl == url) {
                        profileVm.blogPage = page
                        profileVm.blogError = null
                    }
                }.onFailure { e ->
                    val msg = e.message ?: e.javaClass.simpleName
                    if (gen == profileVm.blogGen && profileVm.blogUrl == url) {
                        if (profileVm.blogPage != null) toast("刷新日志失败：$msg")
                        else profileVm.blogError = "日志解析失败：$msg"
                    }
                }
            }.onFailure { e ->
                val msg = e.message ?: "网络错误"
                if (gen == profileVm.blogGen && profileVm.blogUrl == url) {
                    if (profileVm.blogPage != null) toast("刷新日志失败：$msg")
                    else profileVm.blogError = "日志加载失败：$msg"
                }
            }
        }
    }

    private fun toggleProfileFollow() {
        val uid = profileVm.uid
        if (!Accounts.isValidUid(uid)) { toast("个人主页还没加载好"); return }
        val url = Site.profileThreadUrl(uid)
        val exists = follows.any { it.kind == "user" && it.url == url }
        if (exists) {
            follows = FollowStore.remove(this, url)
            followIndex = followIndex.coerceIn(0, (follows.size - 1).coerceAtLeast(0))
            toast("已取消关注@" + profileTitleName())
        } else {
            follows = FollowStore.add(
                this, profileTitleName(), url, kind = "user"
            )
            toast("已关注@" + profileTitleName() + "，主题会出现在关注页")
        }
    }

    private fun toggleProfileBlock() {
        val uid = profileVm.uid
        if (!Accounts.isValidUid(uid)) { toast("个人主页还没加载好"); return }
        val name = profileTitleName()
        val cur = BlockStore.isBlocked(blockedUsers, uid, name)
        blockedUsers = if (cur) BlockStore.remove(this, uid, name) else BlockStore.add(this, uid, name)
        toast(if (cur) "已取消屏蔽 @" + name else "已屏蔽 @" + name + "，仅在搜索结果中保留")
    }

    private fun unblockUser(uid: String, name: String) {
        blockedUsers = BlockStore.remove(this, uid, name)
        toast("已取消屏蔽 @" + name.ifBlank { uid })
    }

    private fun openSettings() {
        // 搜索页也能进设置：之前这里把 Search 一起拦掉了，导致搜索页点头像完全没反应
        if (routes.top is AppRoute.Settings) return
        routes.push(AppRoute.Settings)
        refreshCacheStats()
    }

    /** 后台核对：复用已解析的旧正文；网络返回的大 HTML 也不在 UI 线程解析。 */
    private fun verifyThreadLater(url: String, old: ThreadPage) {
        fetchPage(url) { r ->
            runOnUiThread {
                r.onSuccess { html ->
                    if (!looksLikeThread(html)) return@onSuccess
                    bgParse({ Site.parseThread(html) }) { parsed ->
                        val fresh = parsed.getOrNull() ?: return@bgParse
                        if (fresh.posts.isEmpty()) return@bgParse
                        val tid = Regex("thread-(\\d+)").find(url)?.groupValues?.get(1)
                        val freshLevels = fresh.posts.mapNotNull { p ->
                            p.authorUid.takeIf { it.isNotBlank() }?.let { it to p.authorLevel.trim() }
                        }.filter { it.second.isNotBlank() }.toMap()
                        val levelChanged = freshLevels.any { (uid, lv) -> UserLevelStore.get(uid) != lv } ||
                            old.posts.any { p ->
                                freshLevels[p.authorUid]?.let { it != p.authorLevel.trim() } == true
                            }
                        if (fresh.subject != old.subject ||
                            fresh.lastEdit != old.lastEdit ||
                            fresh.posts.size != old.posts.size ||
                            levelChanged
                        ) {
                            keepShown(url, fresh)
                            rememberUserLevels(fresh)
                            if (showingThread(url)) {
                                threadPage = fresh
                                loadedThreadUrl = url
                            }
                            lastHtml = html
                            refreshLogin(html)
                            if (tid != null) cache.save(tid, fresh.subject, fresh.lastEdit, html)
                            refreshCacheStats()
                        } else if (tid != null) {
                            cache.save(tid, fresh.subject, fresh.lastEdit, html)
                        }
                    }
                }
            }
        }
    }

    /** 版块页 HTML 没有预览图。解析结果缺图时，用 ThumbStore 里已经缓存的首图补上。 */
    private fun withCachedThumbs(threads: List<ThreadItem>): List<ThreadItem> {
        return threads.map { item ->
            if (item.thumbs.isNotEmpty()) item
            else {
                val cached = ThumbStore.get(item.tid)
                if (cached.isNotEmpty()) item.copy(thumbs = cached) else item
            }
        }
    }

    /** 下拉刷新：不动现有列表，成功后再整体替换 */
    private fun refreshCurrentForum() {
        Diag.log("refresh", "nav=" + routes.top)
        if (routes.top == AppRoute.Home && homeTab == EXPLORE_TAB) {
            loadExplore(fresh = true)
            return
        }
        val url = forumUrl() ?: loadedForumUrl ?: return
        if (url == FollowStore.ALL_URL) {
            loadAllFollow(force = true)
            return
        }
        if (statusOf(url).refreshing) return
        editPage(url) { it.copy(refreshing = true, error = null) }
        prefetchToken++          // 停掉这一轮的预览图预取
        fetcher.dropPending()     // 清掉积压请求，别让刷新排在它们后面超时
        fetchForumForRefresh(url, attempt = 0)
    }

    private fun fetchForumForRefresh(url: String, attempt: Int) {
        fetchPage(url) { r ->
            runOnUiThread {
                r.onSuccess { html ->
                    runCatching {
                        lastHtml = html
                        refreshLogin(html)
                        if (url.contains("search.php")) {
                            val issue = Site.searchIssue(html)
                            if (issue is Site.SearchIssue.Limited) {
                                toast(Site.searchLimitMessage(issue.seconds))
                                editPage(url) { it.copy(refreshing = false) }
                                return@onSuccess
                            }
                        }
                        var fp = parseListHtml(html, url)
                        val cur = forumPage
                        val merged = fp.copy(
                            cats = mergeCats(cur?.cats ?: emptyList(), fp.cats),
                            threads = withCachedThumbs(fp.threads)
                        )
                        // 后台刷新可能在用户已经切到另一个板块之后才回来。
                        // 只有它仍是当前地址时才覆盖 forumPage；否则只写回对应 tab，
                        // 避免“和谐动漫”标题下被塞进“和谐游戏”列表。
                        val active = forumUrl()
                        if (active != null && sameTarget(active, url)) {
                            showForum(url, merged)
                        } else {
                            homeVm.absorbBoard(routes.top == AppRoute.Home, url, merged)
                        }
                        forumCache[url] = merged
                        // 首次切到某个板块时的后台刷新也要落快照；
                        // 否则新帖只留在内存里，重启后刷新前只能看到更早的一版。
                        SnapshotStore.put(url, merged)
                        prefetchToken++
                        prefetchThumbs(merged)
                    }.onFailure { e ->
                        Diag.log("refresh", "parse fail " + e.message)
                        toast("刷新失败，列表保持不变")
                    }
                }.onFailure {
                    if (attempt < 1) {
                        fetchForumForRefresh(url, attempt + 1)
                        return@onFailure
                    }
                    editPage(url) { it.copy(refreshing = false) }
                    Diag.log("refresh", "fetch fail " + (r.exceptionOrNull()?.message))
                    toast("刷新失败，列表保持不变")
                }
                if (r.isSuccess) editPage(url) { it.copy(refreshing = false) }
            }
        }
    }

    /** 列表里点某张预览图时，把同一篇帖子的预览图作为查看器图集，支持左右滑。 */
    private fun previewImagesFor(url: String): List<String> {
        if (routes.top is AppRoute.Thread) return emptyList()
        // 优先使用当前列表里登记的图集：覆盖关注/发现/个人主页/收藏/浏览记录/搜索结果/相册等全部入口。
        PreviewGallery.groupFor(url).takeIf { it.isNotEmpty() }?.let { return it }
        val pages = listOfNotNull(forumPage, animePage, gamePage)
        for (page in pages) {
            val hit = page.threads.firstOrNull { t -> t.thumbs.any { it == url } } ?: continue
            return hit.thumbs.distinct()
        }
        return emptyList()
    }

    /** 图片交给系统相册/看图应用：先下载到应用缓存，再用 FileProvider 授权打开 */
    private fun openImageExternally(url: String) {
        toast("正在下载图片…")
        Thread {
            runCatching {
                val name = Integer.toHexString(url.hashCode()) + ".img"
                val dir = java.io.File(filesDir, "images").apply { mkdirs() }
                val https = preferHttps(url)
                val f = ImageStore.local(https) ?: ImageStore.local(url) ?: java.io.File(dir, name)
                if (!f.exists()) {
                    val conn = java.net.URL(https).openConnection() as java.net.HttpURLConnection
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                    conn.setRequestProperty("Referer", "https://www.gamemale.com/")
                    android.webkit.CookieManager.getInstance().getCookie(https)
                        ?.let { conn.setRequestProperty("Cookie", it) }
                    conn.connectTimeout = 15000
                    conn.readTimeout = 20000
                    conn.inputStream.use { input -> f.outputStream().use { out -> input.copyTo(out) } }
                    ImageStore.save(https, f.readBytes())
                }
                // 确保文件位于已声明的 root 内（filesDir/images）
                if (!f.absolutePath.contains("/files/images/")) {
                    val dst = java.io.File(dir, name)
                    f.copyTo(dst, overwrite = true)
                }
                val target = java.io.File(dir, name)
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    this, packageName + ".fileprovider", target
                )
                runOnUiThread {
                    runCatching {
                        startActivity(
                            Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "image/*")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        )
                    }.onFailure { toast("没有可用的看图应用，已用浏览器打开") }
                }
            }.onFailure {
                runOnUiThread { toast("图片下载失败：" + (it.message ?: "")) }
            }
        }.start()
    }

    /** 把帖子正文（含末尾附图）的图片存成本地文件，之后展示和相册都用本地图 */
    private fun prefetchThreadImages(page: ThreadPage) {
        val urls = page.posts.flatMap { p ->
            PostHtml.imageUrls(p.blocks) + PostHtml.imageUrls(p.signature)
        }.map(::preferHttps).distinct().filter { !ImageStore.hasUrl(it) }
        if (urls.isEmpty()) return
        Thread {
            for (u in urls) {
                runCatching {
                    val conn = java.net.URL(u).openConnection() as java.net.HttpURLConnection
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                    conn.setRequestProperty("Referer", "https://www.gamemale.com/")
                    android.webkit.CookieManager.getInstance().getCookie(u)
                        ?.let { conn.setRequestProperty("Cookie", it) }
                    conn.connectTimeout = 12000
                    conn.readTimeout = 15000
                    val bytes = conn.inputStream.use { it.readBytes() }
                    if (bytes.size in 1..(6 * 1024 * 1024)) ImageStore.save(u, bytes)
                }
            }
            runOnUiThread { refreshCacheStats() }
        }.start()
    }

    /**
     * 回复结果以“页面上真的有这条回复”为准，不依赖站点返回值文案。
     * 核对走独立 HTTP，只读这条回复绑定的帖子，不看用户现在停在哪一页。
     */
    private fun verifyReply(id: String, gen: Int, alreadyReplied: Boolean = false) {
        val bound = task(id)?.takeIf { it.gen == gen } ?: return
        val probe = bound.body.trim().take(12)
        val knownCount = bound.pageCount.coerceAtLeast(1)
        val lastUrl = bound.lastPageUrl ?: threadPageUrl(bound.url, knownCount)
        val rewardTid = bound.tid
        val rewardTime = bound.rewardTime
        patchTask(id, gen) { it.withFlow(it.flow.runningDetail("读取第 " + knownCount + " 页")) }
        Diag.log("reply", "核对开始 tid=" + bound.tid + " knownCount=" + knownCount + " last=" + lastUrl)
        Thread {
            val outcome = runCatching {
                verifyReplyOffUi(id, gen, bound.url, lastUrl, knownCount, probe)
            }.getOrElse { VerifyOutcome.Failed(it.message ?: "网络异常") }
            val rewardNote = if (outcome is VerifyOutcome.Found && !alreadyReplied) {
                runCatching { noteReplyReward(rewardTid, rewardTime) }.getOrElse {
                    Diag.log("reward", "统计失败 " + (it.message ?: ""))
                    ""
                }
            } else ""
            runOnUiThread {
                if (task(id)?.gen != gen) return@runOnUiThread
                when (outcome) {
                    VerifyOutcome.NeedLogin -> failNeedLogin(id, gen)
                    is VerifyOutcome.Found -> finishReplyCheck(id, gen, true, alreadyReplied, outcome.detail, rewardNote)
                    is VerifyOutcome.Miss -> finishReplyCheck(id, gen, false, alreadyReplied, outcome.detail)
                    is VerifyOutcome.Failed -> patchTask(id, gen) {
                        it.withFlow(it.flow.finishRunning(StepMark.Warn, outcome.detail).withResult(FlowResult(
                            title = "核对未完成",
                            message = "没有读到可核对的页面：" + outcome.detail + "。可以处理或返回。",
                            mark = StepMark.Warn,
                            primary = "刷新",
                            action = FlowAction.RecheckReply,
                            secondary = "重试提交",
                            secondaryAction = FlowAction.RetryReply,
                            tertiary = "返回修改",
                            tertiaryAction = FlowAction.Edit,
                            trailing = "关闭",
                            trailingAction = FlowAction.Dismiss
                        )))
                    }
                }
            }
        }.start()
    }

    private sealed class VerifyOutcome {
        data class Found(val detail: String) : VerifyOutcome()
        data class Miss(val detail: String) : VerifyOutcome()
        data class Failed(val detail: String) : VerifyOutcome()
        data object NeedLogin : VerifyOutcome()
    }

    /** 后台取帖，不写入 threadPage / lastHtml，避免把用户正在看的页面翻走。 */
    private fun verifyReplyOffUi(
        id: String,
        gen: Int,
        baseUrl: String,
        lastUrl: String,
        knownCount: Int,
        probe: String
    ): VerifyOutcome {
        val html1 = httpGet(desktopThreadUrl(lastUrl), "reply")
        val first = Site.parseThread(html1)
        if (first.posts.isEmpty() && !html1.contains("action=logout")) {
            return VerifyOutcome.NeedLogin
        }
        if (pageHasProbe(first, probe)) {
            return VerifyOutcome.Found("第 " + first.pageNo + " 页已包含本次回复")
        }
        val freshCount = first.pageCount.coerceAtLeast(1)
        if (freshCount > knownCount) {
            val nextUrl = first.pages.lastOrNull()?.second ?: threadPageUrl(baseUrl, freshCount)
            main.post {
                patchTask(id, gen) {
                    it.withFlow(it.flow.runningDetail(
                        "分页增至 " + freshCount + "，改取第 " + freshCount + " 页"
                    ))
                }
            }
            Diag.log("reply", "分页增加 " + knownCount + "->" + freshCount + " 再取 " + nextUrl)
            val html2 = httpGet(desktopThreadUrl(nextUrl), "reply")
            val second = Site.parseThread(html2)
            if (second.posts.isEmpty() && !html2.contains("action=logout")) {
                return VerifyOutcome.NeedLogin
            }
            return if (pageHasProbe(second, probe)) {
                VerifyOutcome.Found("第 " + second.pageNo + " 页已包含本次回复")
            } else {
                VerifyOutcome.Miss("第 " + second.pageNo + " 页未找到本次回复")
            }
        }
        return VerifyOutcome.Miss("第 " + first.pageNo + " 页未找到本次回复")
    }

    /**
     * 每月回帖奖励。本地账只用来去重；提示里的剩余个数以奖励页为准。
     * 奖励页上「主题奖励」也写着尚未完成，不能拿整页文案判断回帖任务。
     * 调用方在核对回复的后台线程里执行。
     */
    private fun noteReplyReward(tid: String?, postedAt: String): String {
        if (!tid.isNullOrBlank() && postedAt.isNotBlank()) {
            val (state, _) = ReplyRewardStore.record(this, tid, postedAt)
            Diag.log(
                "reward",
                "当前 " + state.count + "/" + ReplyRewardStore.TARGET +
                    " claimed=" + state.claimed + " time=" + postedAt
            )
            if (state.claimed) return ""
        } else if (ReplyRewardStore.load(this).claimed) {
            return ""
        } else {
            Diag.log("reward", "未记本地计数 tid=" + (tid ?: "") + " time=" + postedAt)
        }
        val html = runCatching {
            httpGet(SITE + "reply_reward-reply_reward.html", "reward")
        }.getOrElse {
            Diag.log("reward", "奖励页读取失败 " + (it.message ?: ""))
            null
        }
        val progress = html?.let { Site.parseReplyReward(it) }
        if (progress != null) {
            ReplyRewardStore.syncCount(this, progress.done)
            Diag.log("reward", "站点进度=" + progress.done + " 剩余=" + progress.left)
            if (progress.left <= 0 && progress.claimUrl.isNotBlank()) claimReplyRewardAt(progress.claimUrl)
            return if (progress.left <= 0) "，本月回帖奖励已可领取" else "，本月回帖奖励还差 " + progress.left + " 个"
        }
        val left = (ReplyRewardStore.TARGET - ReplyRewardStore.load(this).count).coerceAtLeast(0)
        return if (left <= 0) "，本月回帖奖励已可领取" else "，本月回帖奖励还差 " + left + " 个"
    }

    /** 站点回帖奖励已达 40，打开领取链接。已在后台线程。 */
    private fun claimReplyRewardAt(claimUrl: String) {
        if (ReplyRewardStore.load(this).claimed) return
        Diag.log("reward", "领取 " + claimUrl)
        val body = runCatching { httpGet(claimUrl, "reward") }.getOrNull()
        val already = body?.contains("已经领取") == true
        val ok = body != null && !body.contains("尚未完成") && !body.contains("无法领取") && !already
        runOnUiThread {
            if (ok || already) {
                ReplyRewardStore.markClaimed(this)
                toast(if (already) "本月回帖奖励已经领过" else "本月回帖奖励已领取")
            } else {
                toast("回帖奖励领取没有成功，稍后可在站点手动领取")
            }
            Diag.log("reward", "领取结果 ok=" + ok + " already=" + already)
        }
    }

    private fun pageHasProbe(page: ThreadPage, probe: String): Boolean =
        page.posts.any { p -> PostHtml.containsText(p.blocks, probe) }

    /** 用 tid 拼出指定页；优先改写当前 thread- 地址里的页码。 */
    private fun threadPageUrl(anyUrl: String, page: Int): String {
        val tid = Regex("thread-(\\d+)").find(anyUrl)?.groupValues?.get(1)
            ?: Regex("[?&]tid=(\\d+)").find(anyUrl)?.groupValues?.get(1)
            ?: return anyUrl
        val rewritten = anyUrl.replace(Regex("thread-$tid-\\d+-"), "thread-$tid-$page-")
        if (rewritten != anyUrl) return rewritten
        return SITE + "thread-$tid-$page-1.html"
    }

    private fun desktopThreadUrl(url: String): String {
        if (!url.contains("gamemale.com") || url.contains("mobile=")) return url
        return url + (if (url.contains("?")) "&" else "?") + "mobile=no"
    }

    private fun finishReplyCheck(
        id: String,
        gen: Int,
        found: Boolean,
        alreadyReplied: Boolean,
        detail: String = "",
        rewardNote: String = ""
    ) {
        val task = task(id)?.takeIf { it.gen == gen } ?: return
        Diag.log("reply", "核对结束 found=" + found + " already=" + alreadyReplied + " " + detail)
        if (found) {
            editPage(task.url) { it.copy(refreshing = false) }
            succeedTask(id, gen, (if (alreadyReplied) "已有回帖" else "回复成功") + rewardNote)
        } else {
            val site = task.siteNote.takeIf { it.isNotBlank() }?.let { "返回：$it。" }.orEmpty()
            patchTask(id, gen) {
                it.withFlow(it.flow.finishRunning(StepMark.Warn, detail.ifBlank { "最后一页未找到本次回复" })
                    .withResult(FlowResult(
                        title = "尚未核对到",
                        message = site + "最后一页没有匹配到本次回复。可以继续刷新，或返回修改、重新提交。",
                        mark = StepMark.Warn,
                        primary = "刷新",
                        action = FlowAction.RecheckReply,
                        secondary = "重试提交",
                        secondaryAction = FlowAction.RetryReply,
                        tertiary = "返回修改",
                        tertiaryAction = FlowAction.Edit,
                        trailing = "关闭",
                        trailingAction = FlowAction.Dismiss
                    )))
            }
        }
    }

    private data class CacheStats(
        val pageBytes: Long,
        val imageBytes: Long,
        val historyBytes: Long,
        val attachBytes: Long,
        val pageCount: Int
    ) {
        val totalBytes: Long get() = pageBytes + imageBytes + historyBytes + attachBytes
    }

    private data class CacheTrimOutcome(
        val stats: CacheStats,
        val history: List<HistoryStore.Entry>? = null,
        val attachments: List<AttachmentStore.Entry>? = null,
        val imageFreed: Long = 0L,
        val pageFreed: Long = 0L,
        val historyFreed: Long = 0L,
        val attachFreed: Long = 0L
    ) {
        val freedBytes: Long get() = imageFreed + pageFreed + historyFreed + attachFreed
    }

    private fun readCacheStats(): CacheStats = CacheStats(
        pageBytes = cache.pageBytes(),
        imageBytes = ImageStore.totalBytes(),
        historyBytes = HistoryStore.bytes(this),
        attachBytes = AttachmentStore.bytes(this),
        pageCount = cache.count()
    )

    private fun applyCacheStats(stats: CacheStats) {
        cachePageBytes = stats.pageBytes
        cacheImageBytes = stats.imageBytes
        cacheHistoryBytes = stats.historyBytes
        cacheAttachBytes = stats.attachBytes
        cacheCount = stats.pageCount
        cacheBytes = stats.totalBytes
    }

    /** 刷新存储空间分类统计；四个分类之和与 cacheBytes 保持一致。 */
    private fun updateCacheStats() {
        if (!::cache.isInitialized) return
        applyCacheStats(readCacheStats())
    }

    private fun applyPostStandard(on: Boolean) {
        postStandardMode = on
        getSharedPreferences("gm", MODE_PRIVATE).edit().putBoolean("postStandard", on).apply()
    }

    private fun clearPostCacheOnly() {
        prefetchToken++
        gatedBoardNames.clear()
        gatedBoardFids.clear()
        gatedTids.clear()
        threadHints = emptyMap()
        boardPayHtml.clear()
        fetcher.dropPending()
        cache.clearPages()
        refreshCacheStats()
        toast("帖子缓存已清理")
    }

    private fun clearImageCacheOnly() {
        ImageStore.clear()
        refreshCacheStats()
        toast("图片缓存已清理")
    }

    private fun clearHistoryOnly() {
        history = HistoryStore.clear(this)
        refreshCacheStats()
        toast("浏览记录已清空")
    }

    private fun refreshCacheStats() {
        if (!::cache.isInitialized) return
        if (cacheLimitBusy) return
        updateCacheStats()
        if (cacheBytes > cacheMb.toLong() * 1024L * 1024L) scheduleCacheBudgetTrim()
    }

    /** 设置存储上限：只持久化，真正的统计与裁剪放到后台，界面用原生加载弹窗等待。 */
    private fun applyCacheLimit(v: Int) {
        if (cacheLimitBusy || v == cacheMb) return
        cacheMb = v
        cache.limitMb = v
        cacheLimitBusy = true
        val limitMbValue = v
        cacheMaintPool.execute {
            val result = runCatching { enforceCacheBudgetNow(limitMbValue) }
            runOnUiThread {
                cacheLimitBusy = false
                result.onSuccess { outcome ->
                    applyCacheTrimOutcome(outcome)
                    if (outcome.freedBytes > 0) toast("缓存已按新上限清理")
                }.onFailure {
                    Diag.log("cache", "limit apply failed: " + (it.message ?: it.javaClass.simpleName))
                    updateCacheStats()
                    toast("清理缓存失败，请重试")
                }
            }
        }
    }

    /** 普通刷新发现超限时后台补一次裁剪，不弹 loading（启动/缓存写入后的静默维护）。 */
    private fun scheduleCacheBudgetTrim() {
        if (cacheAutoTrimQueued || cacheLimitBusy) return
        cacheAutoTrimQueued = true
        val limitMbValue = cacheMb
        cacheMaintPool.execute {
            val result = runCatching { enforceCacheBudgetNow(limitMbValue) }
            runOnUiThread {
                cacheAutoTrimQueued = false
                result.onSuccess { outcome ->
                    applyCacheTrimOutcome(outcome)
                }.onFailure {
                    Diag.log("cache", "auto trim failed: " + (it.message ?: it.javaClass.simpleName))
                }
            }
        }
    }

    /**
     * 缓存超限时的后台裁剪，严格按：图片缓存 > 帖子缓存 > 浏览记录 > 附件。
     * 每一级只在上一级仍不够时才继续；同级按最旧优先，避免一降上限就把整个分类清空。
     */
    private fun enforceCacheBudgetNow(limitMbValue: Int): CacheTrimOutcome {
        val limit = limitMbValue.toLong() * 1024L * 1024L
        if (!::cache.isInitialized) {
            return CacheTrimOutcome(CacheStats(0L, 0L, 0L, 0L, 0))
        }
        var pageBytes = cache.pageBytes()
        var imageBytes = ImageStore.totalBytes()
        var historyBytes = HistoryStore.bytes(this)
        var attachBytes = AttachmentStore.bytes(this)
        fun total() = pageBytes + imageBytes + historyBytes + attachBytes
        var imageFreed = 0L
        var pageFreed = 0L
        var historyFreed = 0L
        var attachFreed = 0L
        var historyOut: List<HistoryStore.Entry>? = null
        var attachOut: List<AttachmentStore.Entry>? = null

        // 1) 图片缓存
        val imageOver = total() - limit
        if (imageOver > 0) {
            imageFreed = ImageStore.trimOldest(imageOver)
            imageBytes = ImageStore.totalBytes()
        }
        // 2) 帖子缓存
        val pageOver = total() - limit
        if (pageOver > 0) {
            pageFreed = cache.trimPagesOldest(pageOver)
            pageBytes = cache.pageBytes()
        }
        // 3) 浏览记录
        val historyOver = total() - limit
        if (historyOver > 0) {
            val before = HistoryStore.bytes(this)
            historyOut = HistoryStore.trim(this, historyOver)
            historyBytes = HistoryStore.bytes(this)
            historyFreed = (before - historyBytes).coerceAtLeast(0L)
        }
        // 4) 附件
        val attachOver = total() - limit
        if (attachOver > 0) {
            val before = AttachmentStore.bytes(this)
            attachOut = AttachmentStore.trim(this, attachOver)
            attachBytes = AttachmentStore.bytes(this)
            attachFreed = (before - attachBytes).coerceAtLeast(0L)
        }
        val stats = CacheStats(pageBytes, imageBytes, historyBytes, attachBytes, cache.count())
        if (imageFreed + pageFreed + historyFreed + attachFreed > 0) {
            Diag.log(
                "cache",
                "trim priority=image>page>history>attach image=" + imageFreed +
                    " page=" + pageFreed + " history=" + historyFreed +
                    " attach=" + attachFreed + " totalLeft=" + stats.totalBytes +
                    " limit=" + limit
            )
        }
        return CacheTrimOutcome(stats, historyOut, attachOut, imageFreed, pageFreed, historyFreed, attachFreed)
    }

    private fun applyCacheTrimOutcome(outcome: CacheTrimOutcome) {
        outcome.history?.let { history = it }
        outcome.attachments?.let { left ->
            val removed = attachments.filterNot { e -> left.any { it.id == e.id } }
            if (removed.isNotEmpty()) {
                val keys = removed.map { attachKey(it.tid, it.name) }.toSet()
                attachments = left
                attachTexts = attachTexts.filterKeys { it !in keys }
                attachLoads = attachLoads.filterKeys { it !in keys }
            }
        }
        applyCacheStats(outcome.stats)
    }

    fun openFromHistory(url: String, title: String) {
        openThreadUrl(url, title)
    }

    /**
     * 关注默认值迁移：
     * - 全新安装：关注页为空（只保留固定的「全部关注」聚合项），不再默认关注和谐动漫/和谐游戏；
     * - 从旧版本升级：保留原有 follow.json；若旧版从未落盘则按旧版默认补上和谐动漫/和谐游戏。
     * 只执行一次，结果落盘，之后不再改动用户选择。
     */
    private fun initFollowDefaults(prefs: android.content.SharedPreferences) {
        if (prefs.contains("followDefaultsInitializedV2")) return
        val followFile = java.io.File(filesDir, "follow.json")
        val usedBefore = prefs.contains("installedSdk") ||
            prefs.contains("lastSeenVersion") ||
            prefs.contains("firstRunNoticeShown") ||
            prefs.contains("themeMode") ||
            prefs.contains("blurBg") ||
            prefs.contains("fontScale") ||
            java.io.File(filesDir, "history.json").exists() ||
            followFile.exists()
        if (usedBefore) {
            val existing = FollowStore.load(this)
            if (existing.isEmpty()) FollowStore.seedDefaults(this)
        } else {
            FollowStore.clearAll(this)
        }
        prefs.edit().putBoolean("followDefaultsInitializedV2", true).commit()
        Diag.log("follow", "init defaults usedBefore=" + usedBefore)
    }

    /**
     * 自动任务开关只在首次进入这个版本时决定一次：
     * 全新安装默认关闭；从旧版本升上来则保留开启。
     * 初始化结果立即落盘，之后升级不会再改用户的选择。
     */
    private fun loadAutoTaskPrefs(prefs: android.content.SharedPreferences) {
        if (!prefs.contains("autoTaskPrefsInitialized")) {
            val usedBefore = prefs.contains("lastSeenVersion") ||
                prefs.contains("firstRunNoticeShown") ||
                prefs.contains("themeMode") || prefs.contains("blurBg") ||
                prefs.contains("fontScale") || java.io.File(filesDir, "history.json").exists()
            prefs.edit()
                .putBoolean("autoSignEnabled", usedBefore)
                .putBoolean("autoAwardEnabled", usedBefore)
                .putBoolean("autoTaskPrefsInitialized", true)
                .commit()
        }
        autoSignEnabled = prefs.getBoolean("autoSignEnabled", false)
        autoAwardEnabled = prefs.getBoolean("autoAwardEnabled", false)
        // 打招呼 / 表态是新增开关，默认关闭，不跟旧版本的自动任务一起打开。
        autoSpaceEnabled = prefs.getBoolean("autoSpaceEnabled", false)
        autoPokeEnabled = prefs.getBoolean("autoPokeEnabled", false)
        autoStanceEnabled = prefs.getBoolean("autoStanceEnabled", false)
        autoExchangeEnabled = prefs.getBoolean("autoExchangeEnabled", false)
    }

    /** 读取当前账号的祭献密码状态：是否已保存、明文（仅内存）、是否需要提示补填。 */
    private fun refreshExchangeState() {
        val uid = currentAccountId
        val value = ExchangeSecret.get(this, uid).orEmpty()
        exchangePasswordSet = value.isNotEmpty()
        exchangePasswordValue = value
        exchangeNeedsPassword = ExchangeSecret.needsPassword(this, uid)
        Diag.log("secret", "exchange uid=" + (uid ?: "-") + " set=" + exchangePasswordSet +
            " need=" + exchangeNeedsPassword)
    }

    /** 设置 - 关于：手动检查 GitHub Release 更新。 */
    private fun checkForUpdates() {
        if (updateStatus == UpdateCheckState.Checking || updateDownloading) return
        val current = appVersionName
        if (current.isBlank()) return
        updateDialogOpen = false
        updateRelease = null
        updateError = null
        updateStatus = UpdateCheckState.Checking
        updatePool.execute {
            val result = runCatching { UpdateChecker.check(current) }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                result.onSuccess { release ->
                    if (release == null) {
                        updateStatus = UpdateCheckState.UpToDate
                        Diag.log("update", "check result latest current=" + current)
                        return@onSuccess
                    }
                    val ignored = getSharedPreferences("gm", MODE_PRIVATE)
                        .getString("ignoredUpdateVersion", null)
                    if (release.version == ignored) {
                        updateStatus = UpdateCheckState.UpToDate
                        Diag.log("update", "check ignored version=" + release.version)
                        return@onSuccess
                    }
                    updateRelease = release
                    updateStatus = UpdateCheckState.Idle
                    updateDownloading = false
                    updateProgress = 0
                    updateDialogOpen = true
                    Diag.log("update", "check found version=" + release.version + " current=" + current)
                }.onFailure {
                    Diag.log("update", "check fail: " + (it.message ?: it.javaClass.simpleName))
                    updateStatus = UpdateCheckState.Error
                    updateError = "检测失败，点击重试"
                }
            }
        }
    }

    /** 弹窗里点击「立即更新」：后台下载 APK，主按钮内显示百分比进度。 */
    private fun downloadUpdate() {
        if (updateDownloading) return
        val release = updateRelease ?: return
        updateDownloading = true
        updateProgress = 0
        Diag.log("update", "download start version=" + release.version)
        updatePool.execute {
            val result = runCatching {
                UpdateChecker.downloadApk(this, release) { percent ->
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        if (updateDownloading) updateProgress = percent
                    }
                }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                updateDownloading = false
                result.onSuccess { apk ->
                    updateProgress = 100
                    updateDialogOpen = false
                    Diag.log("update", "download ok bytes=" + apk.length())
                    launchApkInstaller(apk)
                }.onFailure {
                    updateProgress = 0
                    Diag.log("update", "download fail: " + (it.message ?: it.javaClass.simpleName))
                    toast("下载失败：" + (it.message ?: "未知错误"))
                }
            }
        }
    }

    /** 忽略此版本：记住版本号，后续检查同一版本不再弹窗。 */
    private fun ignoreUpdateVersion() {
        val release = updateRelease ?: return
        getSharedPreferences("gm", MODE_PRIVATE).edit()
            .putString("ignoredUpdateVersion", release.version)
            .apply()
        Diag.log("update", "ignore version=" + release.version)
        updateDialogOpen = false
        updateDownloading = false
        updateProgress = 0
        updateRelease = null
        updateError = null
        updateStatus = UpdateCheckState.UpToDate
    }

    private fun dismissUpdateDialog() {
        if (updateDownloading) return
        updateDialogOpen = false
        updateDownloading = false
        updateProgress = 0
        updateRelease = null
        updateError = null
        updateStatus = UpdateCheckState.Idle
    }

    /** 用系统打开方式面板打开已下载的 APK；没有安装权限时先去授权页。 */
    private fun launchApkInstaller(apk: File) {
        if (!apk.exists()) {
            toast("安装包不存在，请重新下载")
            return
        }
        if (!packageManager.canRequestPackageInstalls()) {
            pendingInstallApk = apk
            toast("请允许安装未知应用，返回后将自动打开安装包")
            runCatching {
                startActivity(Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + packageName)
                ))
            }.onFailure {
                pendingInstallApk = null
                toast("无法打开安装权限设置：" + (it.message ?: "未知错误"))
            }
            return
        }
        val uri = UpdateChecker.getApkUri(this, apk)
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = android.content.ClipData.newRawUri("apk", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(install, "打开安装包").apply {
            clipData = install.clipData
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(chooser) }.onFailure {
            Diag.log("update", "install chooser fail: " + (it.message ?: it.javaClass.simpleName))
            toast("没有可用于打开安装包的应用")
        }
    }

    /**
     * 升级后首次启动：后台算出跨过的版本区间，再弹窗；不阻塞首页刷新。
     *
     * 旧版本可能压根没写过 lastSeenVersion（这个功能是 4.3.0 才加的），
     * 所以不能只看「有没有值」，还要看这台设备以前有没有用过：
     * 设置项或浏览记录存在就当升级，至少把当前版本的更新点展示一次。
     * 另外 lastSeenVersion 只在用户关掉弹窗时才落盘，避免中途被杀之后再也看不到。
     */
    private fun checkUpgradeLog(prefs: android.content.SharedPreferences) {
        val current = appVersionName
        if (current.isBlank()) return
        val last = prefs.getString("lastSeenVersion", null)
        val shown = prefs.getString("logShownVersion", null)
        val usedBefore = prefs.contains("themeMode") || prefs.contains("blurBg") ||
            prefs.contains("fontScale") || java.io.File(filesDir, "history.json").exists()

        val span: List<Changelog.Release> = when {
            last == null && !usedBefore -> emptyList()      // 真正的新装：不打扰
            last == null -> Changelog.find(current)?.let { listOf(it) } ?: emptyList()
            else -> Changelog.between(last, current)
        }
        // 上一版升级时没能把日志展示出来的，顺手补上那一版
        val extra: Changelog.Release? =
            if (shown == null && last != null) Changelog.find(last) else null
        val target: List<Changelog.Release> = (span + listOfNotNull(extra))
            .distinctBy { it.version }

        if (target.isEmpty()) {
            // 当前版本在 Changelog 里没有条目（例如发版时漏写）：不要提前记为已展示，
            // 否则补上日志后的下一个版本也不会再弹出这一版；等包含该版本日志的版本再补。
            if (Changelog.find(current) == null) return
            prefs.edit()
                .putString("lastSeenVersion", current)
                .putString("logShownVersion", current)
                .apply()
            return
        }
        Thread {
            val sorted: List<Changelog.Release> = runCatching {
                target.sortedByDescending { r -> Changelog.all.indexOf(r) }
            }.getOrDefault(target)
            runOnUiThread { upgradeReleases = sorted }
        }.start()
    }

    /**
     * 新装，以及从旧版本升级到本版，都提示一次使用声明；确认后写入标记，
     * 从此以后继续升级不再提示。标记只在用户确认后落盘，中途被杀下次启动还会再提示。
     */
    private fun checkFirstRunNotice(prefs: android.content.SharedPreferences) {
        if (prefs.getBoolean("firstRunNoticeShown", false)) return
        firstRunNotice = true
    }

    private fun dismissFirstRunNotice() {
        firstRunNotice = false
        getSharedPreferences("gm", MODE_PRIVATE).edit()
            .putBoolean("firstRunNoticeShown", true)
            .apply()
    }

    /** 用户在弹窗上点「知道了」后调用：这时才记下「已看过哪个版本」 */
    private fun markUpgradeLogShown() {
        upgradeReleases = emptyList()
        getSharedPreferences("gm", MODE_PRIVATE).edit()
            .putString("lastSeenVersion", appVersionName)
            .putString("logShownVersion", appVersionName)
            .apply()
    }

    private fun goBack() {
        if (loginPage) { closeLogin(); return }
        if (routes.top is AppRoute.MedalDetail) {
            closeMedalDetail()
            return
        }
        val revealed = routes.pop() ?: if (routes.activeStack == AppRoute.Deep) {
            routes.showHome().also { Diag.log("nav", "deep back -> " + navTrace()) }
        } else {
            null
        }
        if (revealed == null) {
            finish()
            return
        }
        when (revealed) {
            is AppRoute.Forum -> {
                // 按 URL 命中缓存就直接还原（从搜索结果返回列表页也走这里）
                val cached = forumCache[revealed.url]
                if (cached != null) {
                    showForum(revealed.url, cached)
                    loadedForumUrl = revealed.url
                    editPage(revealed.url) { it.copy(error = null, loading = false, refreshing = false) }
                } else if (forumPage == null || loadedForumUrl != revealed.url || statusOf(revealed.url).error != null) {
                    load(revealed.url)
                }
            }
            is AppRoute.Thread -> {
                // 预测性返回时这一页已经在底下画着。直接用那一份，避免松手后再换成另一份正文。
                val kept = threadFor(revealed.url)
                if (kept != null) {
                    threadPage = kept
                    loadedThreadUrl = revealed.url
                    editPage(revealed.url) { it.copy(error = null) }
                } else {
                    val tid = Regex("thread-(\\d+)").find(revealed.url)?.groupValues?.get(1)
                    val disk = tid?.let { cache.read(it) }
                    if (disk != null) {
                        runCatching {
                            showThread(revealed.url, Site.parseThread(disk.first))
                            lastHtml = disk.first
                        }
                    } else load(revealed.url)
                }
            }
            AppRoute.Home -> {
                // 从设置等页面返回首页时，原页面状态仍在，不再额外补发旧关注板块/动漫列表请求；
                // 当前页缺数据时由各页自己的 LaunchedEffect 按需拉取。
                if (homeTab == FOLLOW_TAB) {
                    val cur = follows.getOrNull(followIndex)
                    if (cur != null && cur.kind != FollowStore.KIND_ALL && currentFollowPage() == null) {
                        load(currentFollowUrl())
                    }
                }
            }
            AppRoute.Messages -> {
                // 从私信详情/帖子详情返回消息页时强制刷新当前列表，让服务端已读后的未读括号数回落。
                val leaf = Messages.leafOf(messagesState.category, messagesState.subIndex)
                val page = messagesState.leafPages[leaf.index] ?: 1
                loadMessageList(Messages.urlOfLeaf(leaf.index, page), fresh = true)
            }
            else -> {}
        }
    }

    /**
     * 闪退兜底面板：不再加载任何应用数据，只把上次的崩溃报告摆出来。
     * 支持分享（FileProvider）、导出到用户选的位置、复制全文，或者清掉报告继续正常使用。
     */
    private fun showCrashPanel(report: File) {
        val text = runCatching { report.readText() }.getOrDefault("(无法读取闪退日志)")
        val night = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val bgColor = if (night) 0xFF111214.toInt() else 0xFFF4F4F6.toInt()
        val cardColor = if (night) 0xFF1C1E21.toInt() else 0xFFFFFFFF.toInt()
        val textColor = if (night) 0xFFECEDEF.toInt() else 0xFF15171A.toInt()
        val subColor = if (night) 0xFF9AA0A6.toInt() else 0xFF666A70.toInt()
        val accent = (runCatching { systemAccent(this)?.toArgb() }.getOrNull())
            ?: 0xFF0A84FF.toInt()
        val accentText = if (((0.299 * android.graphics.Color.red(accent) +
            0.587 * android.graphics.Color.green(accent) +
            0.114 * android.graphics.Color.blue(accent)) / 255f) > 0.6f) {
            0xFF101010.toInt()
        } else {
            android.graphics.Color.WHITE
        }

        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
        }
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            v.setPadding(dp(20f), bars.top + dp(18f), dp(20f), bars.bottom + dp(16f))
            insets
        }

        root.addView(android.widget.TextView(this).apply {
            setText("上次运行异常结束")
            textSize = 22f
            setTextColor(textColor)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        root.addView(android.widget.TextView(this).apply {
            val exported = CrashExport.lastPath(this@MainActivity)
            setText(
                if (exported != null) "已暂停加载应用数据，先处理这次闪退。日志已自动保存到 $exported，可直接取走。"
                else "已暂停加载应用数据，先处理这次闪退。日志会保留，可保存到下载目录或直接分享。"
            )
            textSize = 13f
            setTextColor(subColor)
            setPadding(0, dp(6f), 0, dp(14f))
        })

        // 摘要和完整日志放进同一个可滚动区域并占满剩余高度；
        // 摘要里的异常行可能非常长，绝不能再把按钮挤出屏幕。
        val scroll = android.widget.ScrollView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            background = rounded(cardColor, 16f, null)
            isFillViewport = false
        }
        val content = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
        }
        content.addView(android.widget.TextView(this).apply {
            setText(crashSummary(text))
            textSize = 12.5f
            setTextColor(textColor)
            setLineSpacing(dp(3f).toFloat(), 1f)
            setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
            setTextIsSelectable(true)
        })
        content.addView(android.view.View(this).apply {
            setBackgroundColor(if (night) 0xFF2A2D31.toInt() else 0xFFE6E8EB.toInt())
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1f)
            )
        })
        val shownText = if (text.length > 60000) {
            text.take(60000) + "\n\n…（日志过长，界面仅显示前 60000 字符；完整内容可通过分享、保存到下载或复制全文获取）"
        } else text
        content.addView(android.widget.TextView(this).apply {
            setText(shownText)
            textSize = 11.5f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextColor(subColor)
            setTextIsSelectable(true)
            setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
            setLineSpacing(dp(2f).toFloat(), 1f)
        })
        scroll.addView(content)
        root.addView(scroll)

        val row1 = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(0, dp(14f), 0, 0)
        }
        row1.addView(pill("分享日志", accent, accentText, filled = true) {
            runCatching { shareCrash(report) }
        }, weight(1f, right = dp(6f)))
        row1.addView(pill("保存到下载", cardColor, accent, filled = false) {
            saveCrashToDownload(text)
        }, weight(1f, left = dp(6f)))
        root.addView(row1)

        val row2 = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(0, dp(6f), 0, 0)
        }
        row2.addView(plain("复制全文", subColor) {
            val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("GameMale 闪退日志", text))
            toast("已复制到剪贴板")
        }, weight(1f, right = dp(6f)))
        row2.addView(plain("继续使用", accent) { continueAfterCrash() }, weight(1f, left = dp(6f)))
        root.addView(row2)

        setContentView(root)
    }

    /** 崩溃头部几行整理成可读摘要，剩下的堆栈和日志留给下面的滚动区。 */
    private fun crashSummary(text: String): String {
        val lines = text.lineSequence().take(12).toList()
        fun pick(prefix: String) = lines.firstOrNull { it.startsWith(prefix) }
            ?.substringAfter(prefix)?.trim()?.takeIf { it.isNotEmpty() }
        return buildString {
            pick("time: ")?.let { append("时间　").append(it).append('\n') }
            pick("version: ")?.let { append("版本　").append(it).append('\n') }
            pick("device: ")?.let { append("设备　").append(it).append('\n') }
            pick("exception: ")?.let { ex ->
                val brief = if (ex.length > 360) ex.take(360) + "…" else ex
                append("异常　").append(brief).append('\n')
            }
            val firstFrame = lines.firstOrNull { it.trim().startsWith("at ") }
            if (firstFrame != null) append("位置　").append(firstFrame.trim())
        }.ifBlank { "（日志内容不完整）" }
    }

    private fun shareCrash(report: File) {
        val uri = FileProvider.getUriForFile(this, packageName + ".fileprovider", report)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "GameMale 闪退日志")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(i, "分享闪退日志"))
    }

    /** 直接写系统下载目录；不弹 SAF，MIUI 上这条路径不需要任何权限。 */
    private fun saveCrashToDownload(text: String) {
        val path = CrashExport.save(this, text)
        CrashExport.rememberPath(this, path)
        toast(if (path != null) "已保存到 $path" else "保存失败，可以改用分享")
    }

    private var crashExportText: String? = null

    private fun exportCrash(text: String) {
        crashExportText = text
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        runCatching { exportCrashLauncher.launch("gamemale-crash-$stamp.txt") }
    }

    private fun continueAfterCrash() {
        runCatching { File(filesDir, App.CRASH_FILE).delete() }
        val i = Intent(this, MainActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(i)
        finish()
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Float, stroke: Int?): android.graphics.drawable.GradientDrawable =
        android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (stroke != null) setStroke(dp(1.2f), stroke)
        }

    /** 面板里的胶囊按钮，圆角、按压水波纹和主/次样式都跟应用里一致。 */
    private fun pill(
        label: String,
        bg: Int,
        fg: Int,
        filled: Boolean,
        onClick: () -> Unit
    ): android.widget.TextView {
        val shape = rounded(bg, 24f, if (filled) null else fg)
        val ripple = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(
                if (filled) 0x33FFFFFF else 0x22000000
            ),
            shape,
            null
        )
        return android.widget.TextView(this).apply {
            setText(label)
            textSize = 15f
            gravity = android.view.Gravity.CENTER
            setTextColor(fg)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = ripple
            isClickable = true
            isFocusable = true
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48f)
            )
            setOnClickListener { onClick() }
        }
    }

    private fun plain(label: String, fg: Int, onClick: () -> Unit): android.widget.TextView =
        android.widget.TextView(this).apply {
            setText(label)
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            setTextColor(fg)
            isClickable = true
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44f)
            )
            setOnClickListener { onClick() }
        }

    private fun weight(w: Float, left: Int = 0, right: Int = 0): android.widget.LinearLayout.LayoutParams =
        android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w).apply {
            setMargins(left, 0, right, 0)
        }

    private var profileProbing = false
    private var lastProfileProbeAt = 0L

    private fun refreshLogin(html: String, allowFallbackName: Boolean = false) {
        if (Site.isLoggedIn(html)) {
            loggedIn = true
            val pageUid = Site.parseLoginUid(html)?.takeIf(Accounts::isValidUid)
            Site.parseLoginName(html)?.takeIf { it.isNotBlank() }?.let { loginName = it }
            val newAvatar = Site.parseLoginAvatar(html)
            if (!newAvatar.isNullOrBlank() && !newAvatar.contains("uid=0")) {
                avatarUrl = newAvatar
            } else if (avatarUrl.isNullOrBlank() && pageUid != null) {
                avatarUrl = Site.avatarUrl(pageUid)
            }
            persistLoginState()
            commitPendingAccount(pageUid, allowFallbackName)
            ensureAccountForCurrentLogin(pageUid)
            val needIdentity = pendingCookie != null ||
                !Accounts.isValidUid(currentAccountId) ||
                loginName.isNullOrBlank() ||
                avatarUrl.isNullOrBlank()
            if (needIdentity) {
                probeLoginProfile(force = false)
            }
            return
        }
        // 只有「像完整站点页」且明确出现登录入口时才判掉登录，
        // 避免网络失败时拿到的 2KB 异常页/验证页把登录态误杀。
        val realSitePage = html.length > 10_000 &&
            !html.contains("challenges.cloudflare.com") &&
            !html.contains("Just a moment")
        if (realSitePage && html.contains("action=login")) {
            loggedIn = false
            loginName = null
            avatarUrl = null
            persistLoginState()
            refreshExchangeState()
        }
    }

    /**
     * 首页列表走手机模板（mobile=yes）时可能拿不到完整顶栏昵称/UID；
     * 后台探测一次轻量的桌面设置页把真实 UID、昵称、头像补齐。
     */
    private fun probeLoginProfile(force: Boolean) {
        if (profileProbing) return
        val now = android.os.SystemClock.uptimeMillis()
        if (!force && lastProfileProbeAt > 0L && now - lastProfileProbeAt < 15_000L) return
        if (!loggedIn && pendingCookie == null && !hasLoginCookie()) return
        profileProbing = true
        lastProfileProbeAt = now
        val profileUrl = SITE + "home.php?mod=spacecp"
        Diag.log("login", "探测桌面资料页 force=" + force)
        HttpFetch.get(profileUrl) { res ->
            val html = res.getOrNull()
            if (html != null && Site.isLoggedIn(html) && Site.parseLoginUid(html) != null) {
                profileProbing = false
                refreshLogin(html, allowFallbackName = true)
                return@get
            }
            // 直连若遇 Cloudflare 拦截，回退到带真实会话的隐藏 WebView 再取一次桌面页
            fetcher.fetch(profileUrl + "&mobile=no", fresh = true) { webRes ->
                runOnUiThread {
                    profileProbing = false
                    val webHtml = webRes.getOrNull()
                    if (webHtml != null) {
                        refreshLogin(webHtml, allowFallbackName = true)
                    } else {
                        Diag.log("login", "桌面资料页探测失败: " + webRes.exceptionOrNull()?.message)
                    }
                }
            }
        }
    }

    private fun persistLoginState() {
        getSharedPreferences("gm", MODE_PRIVATE).edit()
            .putBoolean("wasLoggedIn", loggedIn)
            .putString("lastLoginName", loginName.orEmpty())
            .putString("lastAvatar", avatarUrl.orEmpty())
            .apply()
    }

    /**
     * 把当前有效登录同步到账号表（仅限真实数字 UID，不再生成时间戳假账号）。
     */
    private fun ensureAccountForCurrentLogin(uidFromPage: String?) {
        if (!loggedIn) return
        val cookie = Accounts.capture()
        if (!Accounts.hasAuth(cookie)) return
        val uid = uidFromPage
            ?: Regex("uid=([1-9]\\d*)").find(avatarUrl.orEmpty())?.groupValues?.get(1)
                ?.takeIf(Accounts::isValidUid)
            ?: return
        val existing = accounts.firstOrNull { it.id == uid }
        val name = loginName?.takeIf { it.isNotBlank() }
            ?: existing?.name?.takeIf { it.isNotBlank() }
            ?: return
        val avatar = avatarUrl?.takeIf { it.isNotBlank() && !it.contains("uid=0") }
            ?: existing?.avatar?.takeIf { it.isNotBlank() }
            ?: Site.avatarUrl(uid)
        if (avatarUrl.isNullOrBlank()) avatarUrl = avatar
        if (loginName.isNullOrBlank()) loginName = name
        if (existing != null &&
            existing.cookie == cookie &&
            existing.name == name &&
            existing.avatar == avatar
        ) {
            if (currentAccountId != uid) {
                currentAccountId = uid
                Accounts.setCurrent(this, uid)
                persistLoginState()
                refreshExchangeState()
            }
            return
        }
        val prevId = currentAccountId
        accounts = Accounts.upsert(this, Accounts.Acc(uid, name, avatar, cookie))
        currentAccountId = uid
        Accounts.setCurrent(this, uid)
        persistLoginState()
        if (prevId != uid) refreshExchangeState()
        if (existing == null) {
            Diag.log("account", "登记当前登录为账号 " + name + " uid=" + uid)
        }
    }

    /** 登录成功后把当前 Cookie 绑定到真实 UID 存成账号，绝不用时间戳伪造账号 ID。 */
    private fun commitPendingAccount(uidFromPage: String?, allowFallbackName: Boolean = false): Boolean {
        val rawCookie = pendingCookie ?: return false
        val latestCookie = Accounts.capture().takeIf { Accounts.hasAuth(it) } ?: rawCookie
        if (!Accounts.hasAuth(latestCookie)) {
            pendingCookie = null
            return false
        }
        val uid = uidFromPage
            ?: Regex("uid=([1-9]\\d*)").find(avatarUrl.orEmpty())?.groupValues?.get(1)
                ?.takeIf(Accounts::isValidUid)
            ?: return false
        val existing = accounts.firstOrNull { it.id == uid }
        val name = loginName?.takeIf { it.isNotBlank() }
            ?: existing?.name?.takeIf { it.isNotBlank() }
            ?: if (allowFallbackName) "UID $uid" else return false
        val avatar = avatarUrl?.takeIf { it.isNotBlank() && !it.contains("uid=0") }
            ?: existing?.avatar?.takeIf { it.isNotBlank() }
            ?: Site.avatarUrl(uid)
        loginName = name
        avatarUrl = avatar
        persistLoginState()
        val acc = Accounts.Acc(uid, name, avatar, latestCookie)
        accounts = Accounts.upsert(this, acc)
        currentAccountId = uid
        Accounts.setCurrent(this, uid)
        pendingCookie = null
        refreshExchangeState()
        Diag.log("account", "已保存账号 " + name + " uid=" + uid + " 共" + accounts.size + "个")
        toast(if (existing != null) "已登录：" + name else "已切换账号：" + name)
        return true
    }

    /** jsoup 解析一律放到后台单线程：650KB 级页面在主线程解析很容易 OOM */
    private val parsePool = java.util.concurrent.Executors.newSingleThreadExecutor()

    /** 页面在要求登录：未登录时版块/帖子会返回这类拦截文案 */
    private fun isLoginRequired(html: String): Boolean {
        if (html.contains("action=logout")) return false
        val marks = listOf(
            "您需要登录后才可以",
            "请先登录后",
            "需要登录才能",
            "登录后才能查看",
            "您还没有登录"
        )
        return marks.any { html.contains(it) }
    }

    /** 站点对用户组设限时的提示页特征 */
    private fun isGroupBlocked(html: String): Boolean {
        val marks = listOf(
            "需要升级您所在的用户组",
            "升级您所在的用户组后才能访问",
            "有权访问的用户组",
            "您所在的用户组无法"
        )
        return marks.any { html.contains(it) }
    }

    /** 两个地址指向同一个目标页：帖子比 tid，版块比 fid+页码（忽略 mobile=no、highlight 这类装饰参数） */
    private fun sameTarget(a: String?, b: String?): Boolean {
        if (a == null || b == null) return false
        val tidA = Site.threadTidOf(a)
        val tidB = Site.threadTidOf(b)
        if (tidA != null && tidB != null) return tidA == tidB
        if (a.contains("search.php") || b.contains("search.php")) {
            return pageKey(a) == pageKey(b)
        }
        val fidA = boardFidOf(a)
        val fidB = boardFidOf(b)
        val pageA = Regex("[?&]page=(\\d+)").find(a)?.groupValues?.get(1) ?: "1"
        val pageB = Regex("[?&]page=(\\d+)").find(b)?.groupValues?.get(1) ?: "1"
        return fidA == fidB && pageA == pageB
    }

    /** 把站点返回的帖子限制/提示页（阅读权限不足、用户组限制等）转成可读文案 */
    private fun formatThreadNotice(notice: ThreadAccessNotice, html: String): String {
        val sb = StringBuilder(notice.message)
        if (notice.isReadPerm || notice.isGroupPerm) {
            if (!notice.userGroup.isNullOrBlank()) {
                sb.append("\n当前用户组：").append(notice.userGroup)
            } else if (!loggedIn && isLoginRequired(html)) {
                sb.append("\n当前状态：未登录")
            }
            val req = notice.requiredPerm
            if (req != null && req >= 200) {
                sb.append("\n（阅读权限 ").append(req).append(" 通常代表帖子已被帖主或版主锁帖/隐藏）")
            }
        }
        return sb.toString()
    }

    /** 帖子页：后台解析 + 后台落盘，只在最后一刻回主线程更新界面 */
    private fun applyThreadHtml(html: String, url: String) {
        if (html.contains("主题不存在") || html.contains("正在被审核") ||
            (html.length < 60_000 && html.contains("已被删除"))
        ) {
            tidOf(url)?.toLongOrNull()?.let { tid -> history = HistoryStore.remove(this, tid) }
            fail(url, "这篇帖子已被删除或正在审核，无法查看")
            return
        }
        val t0 = System.currentTimeMillis()
        bgParse({ Site.parseThread(html) to Site.parseThreadNotice(html) }) { res ->
            val pair = res.getOrNull()
            if (pair == null) {
                Diag.log("thread", "解析失败 " + (res.exceptionOrNull()?.message ?: ""))
                fail(url, "解析失败：" + (res.exceptionOrNull()?.message ?: "未知"))
                return@bgParse
            }
            val (tp, notice) = pair
            if ((routes.top as? AppRoute.Thread)?.url != url) {
                Diag.log("load", "丢弃过期帖子结果 url=" + url)
                stopBusy(url)
                return@bgParse
            }
            Diag.log("thread", "posts=" + tp.posts.size + " bytes=" + html.length +
                " 解析耗时=" + (System.currentTimeMillis() - t0) + "ms")
            if (tp.posts.isEmpty()) {
                if (notice != null) {
                    Diag.log("thread", "站点提示=" + notice.message + " group=" + (notice.userGroup ?: ""))
                    retryCount = 0
                    fail(url, formatThreadNotice(notice, html))
                    return@bgParse
                }
                dumpText("thread-empty", html)
                if (retryCount < 1) {
                    retryCount++
                    val again = canonicalThreadPageUrl(url)
                    Diag.log("thread", "正文为空，重试当前页 " + again)
                    if (again != url) {
                        val curTitle = (routes.top as? AppRoute.Thread)?.title ?: "帖子"
                        routes.replaceTop(
                            AppRoute.Thread(again, tp.subject.takeIf(HistoryTitle::usable) ?: curTitle)
                        )
                    }
                    load(again, fresh = true)
                    return@bgParse
                }
                // 空正文视为加载失败：不覆盖当前正文，也不写浏览记录
                val plain = runCatching { org.jsoup.Jsoup.parse(html).text() }.getOrElse { "" }
                fail(url, when {
                    plain.contains("网页无法打开") || plain.contains("无法访问") ||
                        plain.contains("网络") || plain.contains("ERR_") -> "网络连接失败，请稍后重试"
                    plain.contains("请稍候") || plain.contains("Just a moment") ->
                        "站点安全验证未通过，请稍后重试"
                    else -> "页面没有加载完整，请稍后重试"
                })
                return@bgParse
            }
            showThread(url, tp)
            retryCount = 0
            ok(url)
            prefetchThreadImages(tp)
            val tid = Regex("thread-(\\d+)").find(url)?.groupValues?.get(1)
            if (tp.subject.isNotBlank()) syncThreadSubject(url, tp.subject)
            if (tid != null) {
                rememberThread(url, tp)
                bgParse({ cache.save(tid, tp.subject, tp.lastEdit, html); true }) { refreshCacheStats() }
            }
        }
    }

    /**
     * 正文解析出真实标题后，把顶栏和「收藏」里的占位标题一起换掉。
     * 用 tid 比对而不是整串 URL：深链地址可能带参数，URL 不等但其实是同一帖。
     */
    private fun syncThreadSubject(url: String, subject: String) {
        if (!HistoryTitle.usable(subject)) return
        val tid = tidOf(url)?.toLongOrNull()
        val cur = routes.top as? AppRoute.Thread
        // 不要再替换栈顶路由的标题。NavDisplay 拿路由对象当页面 key，标题一变就等于换了一页，
        // 正在播放的 420ms 展开会被当场截断成一次快照，整屏内容直接出现，
        // 已缓存正文的帖子因此只剩「列表 → 整屏骨架 → 整屏正文」两下硬切。
        // 顶栏本来就读 threadOf(url)?.subject，收藏名称由 WatchStore.rename 单独维护。
        if (cur != null && tid != null && tidOf(cur.url)?.toLongOrNull() == tid) {
            Diag.log("motion", "title sync tid=" + tid + " keep route (no replaceTop) title=" + subject)
        }
        if (tid != null) watchLater = WatchStore.rename(this, tid, subject)
    }

    /** 打开帖子后统一写浏览记录，并把正文首图登记为该帖的预览图。所有读写都不占用动画线程。 */
    private fun rememberThread(url: String, tp: ThreadPage) {
        val tid = Regex("thread-(\\d+)").find(url)?.groupValues?.get(1) ?: return
        val tidLong = tid.toLongOrNull() ?: return
        val appContext = applicationContext
        parsePool.execute {
            runCatching {
                val nextHistory = HistoryStore.record(appContext, tidLong, tp.subject, url, tp.typeName.orEmpty())
                val nextWatch = WatchStore.retag(appContext, tidLong, tp.typeName.orEmpty())
                val nextRead = ReadStore.mark(appContext, tidLong)
                val imgs = tp.posts.flatMap { p ->
                    PostHtml.imageUrls(p.blocks)
                }.distinct()
                if (imgs.isNotEmpty()) ThumbStore.put(tid, imgs.take(3))
                runOnUiThread {
                    history = nextHistory
                    watchLater = nextWatch
                    readTids = nextRead
                    // 深链的占位标题、收藏名称仍回到主线程更新 Compose 状态。
                    if (tp.subject.isNotBlank()) syncThreadSubject(url, tp.subject)
                    Diag.log("thumb", "tid=" + tid + " 首图数=" + imgs.size)
                }
            }
        }
    }

    private fun <T> bgParse(work: () -> T, done: (Result<T>) -> Unit) {
        parsePool.execute {
            val r = runCatching(work)
            runOnUiThread { done(r) }
        }
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    private var prefetchToken = 0
    /** 预取已经确认进不去的版块名 / fid。只作用于该版，不波及其他版块。 */
    private val gatedBoardNames = mutableSetOf<String>()
    private val gatedBoardFids = mutableSetOf<String>()
    /** 单帖阅读权限不足。只跳过这一帖，不影响同版其他帖。 */
    private val gatedTids = mutableSetOf<String>()
    /** 列表卡片上、作者下方展示的拦截说明。键是 tid。 */
    private var threadHints: Map<String, String>
        get() = ThreadHintStore.hints
        set(value) { ThreadHintStore.hints = value }
    /** 付费版块页原文，点进帖子后用来提交支付。 */
    private val boardPayHtml = HashMap<String, String>()
    private var payingBoard = false
    private var loadedForumUrl: String?
        get() = forumVm.loadedForumUrl
        set(value) { forumVm.loadedForumUrl = value }
    private var loadedForumTitle: String
        get() = forumVm.loadedForumTitle
        set(value) { forumVm.loadedForumTitle = value }
    private var retryCount = 0
    /** 同一地址请求失败后的短冷却，防止「队列已满」这类同步失败被反复重试成死循环。 */
    private val loadCooldown = HashMap<String, Long>()

    /** 本次进程里已经自动刷新过的关注项（冷启动后每个只刷一次）。 */
    private val followRefreshedOnce = HashSet<String>()
    private var loadedThreadUrl: String?
        get() = threadVm.loadedThreadUrl
        set(value) { threadVm.loadedThreadUrl = value }
    private var accounts: List<Accounts.Acc>
        get() = accountVm.accounts
        set(value) { accountVm.accounts = value }
    private var history: List<HistoryStore.Entry>
        get() = homeVm.history
        set(value) { homeVm.history = value }
    private var historySelectionCount: Int
        get() = homeVm.historySelectionCount
        set(value) { homeVm.historySelectionCount = value }
    private var historySelecting: Boolean
        get() = homeVm.historySelecting
        set(value) { homeVm.historySelecting = value }
    private var watchLater: List<WatchStore.Entry>
        get() = homeVm.watchLater
        set(value) { homeVm.watchLater = value }
    private var watchSelectionCount: Int
        get() = homeVm.watchSelectionCount
        set(value) { homeVm.watchSelectionCount = value }
    private var watchSelecting: Boolean
        get() = homeVm.watchSelecting
        set(value) { homeVm.watchSelecting = value }
    private var attachPayInfo: AttachPay?
        get() = attachVm.attachPayInfo
        set(value) { attachVm.attachPayInfo = value }
    private var attachPayName: String
        get() = attachVm.attachPayName
        set(value) { attachVm.attachPayName = value }
    private var attachPayBusy: Boolean
        get() = attachVm.attachPayBusy
        set(value) { attachVm.attachPayBusy = value }
    private var openThreadTid: String?
        get() = threadVm.openThreadTid
        set(value) { threadVm.openThreadTid = value }
    private var blurBg: Boolean
        get() = settingsVm.blurBg
        set(value) { settingsVm.blurBg = value }
    private var highContrast: Boolean
        get() = settingsVm.highContrast
        set(value) { settingsVm.highContrast = value }
    private var currentAccountId: String?
        get() = accountVm.currentAccountId
        set(value) { accountVm.currentAccountId = value }
    private var accountsOpen: Boolean
        get() = accountVm.accountsOpen
        set(value) { accountVm.accountsOpen = value }
    private var pendingCookie: String?
        get() = accountVm.pendingCookie
        set(value) { accountVm.pendingCookie = value }
    private var addMode: Boolean
        get() = accountVm.addMode
        set(value) { accountVm.addMode = value }
    private var loginPage: Boolean
        get() = accountVm.loginPage
        set(value) { accountVm.loginPage = value }
    private var loginAskReturn: Boolean
        get() = accountVm.loginAskReturn
        set(value) { accountVm.loginAskReturn = value }
    private var loginExpiredAsk: Boolean
        get() = accountVm.loginExpiredAsk
        set(value) { accountVm.loginExpiredAsk = value }
    private var loginUi: LoginUiModel
        get() = accountVm.loginUi
        set(value) { accountVm.loginUi = value }
    private val loginSession by lazy {
        LoginSession(this, accountVm, handler, ::toast, ::completeLogin) { loginAskReturn = true }
    }
    private val loginWeb: WebView?
        get() = loginSession.web
    private var verifyPage: Boolean
        get() = accountVm.verifyPage
        set(value) { accountVm.verifyPage = value }
    private var verifyWeb: WebView? = null
    private var verifyTarget: String?
        get() = accountVm.verifyTarget
        set(value) { accountVm.verifyTarget = value }
    private var searchOpen: Boolean
        get() = searchVm.searchOpen
        set(value) { searchVm.searchOpen = value }
    private var searchHistory: List<String>
        get() = searchVm.searchHistory
        set(value) { searchVm.searchHistory = value }
    /** tid -> 已抓到的帖子 HTML（预取时顺手存下），按总体积限制，避免把堆吃满 */
    private val threadCache = object : LinkedHashMap<String, String>() {
        override fun put(key: String, value: String): String? {
            val old = super.put(key, value)
            trimToBytes(3 * 1024 * 1024)
            return old
        }
    }

    private fun trimToBytes(max: Long) {
        var total = threadCache.values.sumOf { it.length.toLong() }
        while (total > max && threadCache.isNotEmpty()) {
            val firstKey = threadCache.keys.first()
            total -= (threadCache[firstKey]?.length ?: 0)
            threadCache.remove(firstKey)
        }
    }

    private fun rememberThreadHtml(tid: String, html: String) {
        if (html.length > 900_000 || !looksLikeThread(html)) return
        threadCache[tid] = html
    }
    /** url -> 已加载好的列表页（回退时不重载，搜索页也各存各的） */
    private val forumCache = LinkedHashMap<String, ForumPage>()
    private var rateSourceHtml: String?
        get() = threadVm.rateSourceHtml
        set(value) { threadVm.rateSourceHtml = value }

    /** 列表页本身没有缩略图（这个模板没开图文插件），就用正文首图补，最多补 6 条 */
    /** 帖子正文地址。版块列表有的只有 tid，链接本身不带 thread-。 */
    private fun thumbPageUrl(t: ThreadItem): String? {
        val tid = t.tid.takeIf { it.isNotEmpty() && it.all(Char::isDigit) } ?: tidOf(t.url)
        return tid?.let { "https://www.gamemale.com/thread-" + it + "-1-1.html" }
    }

    /** 单条帖子的预览图：本地有缓存就直接解析出来，不再联网 */
    fun ensureThumb(t: ThreadItem) {
        if (t.thumbs.isNotEmpty() || thumbPageUrl(t) == null) return
        if (skipThumbFetch(t)) {
            fillHintIfGated(t)
            return
        }
        val saved = ThumbStore.get(t.tid)
        if (saved.isNotEmpty()) {
            applyThumb(t, saved)
            return
        }
        if (thumbBusy) {
            if (thumbWait.none { it.tid == t.tid } && thumbWait.size < 24) thumbWait.add(t)
            return
        }
        thumbBusy = true
        bgParse({
            val local = cache.read(t.tid)?.first ?: threadCache[t.tid]
            if (local != null) Site.parseFirstImages(local, 3) else null
        }) { r ->
            thumbBusy = false
            val imgs = r.getOrNull()
            if (imgs != null) {
                applyThumb(t, imgs)
                drainThumbs()
            } else {
                fetchThumb(t)
            }
        }
    }

    private val thumbWait = mutableListOf<ThreadItem>()

    private fun drainThumbs() {
        while (thumbWait.isNotEmpty()) {
            val next = thumbWait.removeAt(0)
            val saved = ThumbStore.get(next.tid)
            if (saved.isNotEmpty()) applyThumb(next, saved)
            else {
                ensureThumb(next)
                return
            }
        }
    }

    private var thumbBusy = false

    private var thumbQueue = 0

    private fun fetchThumb(t: ThreadItem) {
        val pageUrl = thumbPageUrl(t) ?: return
        if (skipThumbFetch(t)) {
            drainThumbs()
            return
        }
        if (thumbQueue > 2) {
            if (thumbWait.none { it.tid == t.tid } && thumbWait.size < 24) thumbWait.add(t)
            return
        }
        thumbQueue++
        fetchThumbHtml(pageUrl) { r ->
            thumbQueue--
            r.onSuccess { html ->
                val tid = Regex("thread-(\\d+)").find(pageUrl)?.groupValues?.get(1)
                if (tid == null) {
                    drainThumbs()
                    return@onSuccess
                }
                if (handleThumbGate(t, html, tid)) {
                    drainThumbs()
                    return@onSuccess
                }
                // 内容必须属于这个 tid，否则说明拿到的是别的页面，直接丢弃
                if (!html.contains("thread-$tid")) {
                    drainThumbs()
                    return@onSuccess
                }
                val needProfileLevel = t.authorUid.isNotBlank() &&
                    t.authorUid == profileVm.uid &&
                    profileVm.overview?.level.isNullOrBlank() &&
                    UserLevelStore.get(t.authorUid).isBlank()
                bgParse({
                    val pair = Site.parseFirstImages(html, 3)
                    val lv = if (needProfileLevel) {
                        Site.parseThread(html).posts
                            .firstOrNull { it.authorUid == t.authorUid && it.authorLevel.isNotBlank() }
                            ?.authorLevel.orEmpty()
                    } else ""
                    pair to lv
                }) { pr ->
                    val result = pr.getOrNull()
                    result?.first?.takeIf { it.isNotEmpty() }?.let { imgs ->
                        rememberThreadHtml(tid, html)
                        applyThumb(t, imgs)
                    }
                    result?.second?.takeIf { it.isNotBlank() }?.let { lv ->
                        UserLevelStore.put(t.authorUid, lv)
                        if (profileVm.uid == t.authorUid && profileVm.overview?.level.isNullOrBlank()) {
                            profileVm.overview = profileVm.overview?.copy(level = lv)
                            patchProfileBlogLevel(t.authorUid, lv)
                        }
                    }
                    drainThumbs()
                }
            }.onFailure { drainThumbs() }
        }
    }

    private fun applyThumb(t: ThreadItem, imgs: List<String>) {
        if (imgs.isEmpty()) return
        ThumbStore.put(t.tid, imgs)
        LocalSearchStore.patchThumb(t.tid, imgs)
        val pv = profileVm.threads
        if (pv != null && pv.threads.any { it.tid == t.tid && it.thumbs != imgs }) {
            profileVm.threads = pv.copy(threads = pv.threads.map { item ->
                if (item.tid == t.tid) item.copy(thumbs = imgs) else item
            })
            saveProfileSnapshot()
        }
        val home = exploreHome
        if (home != null) {
            var hit = false
            val feeds = home.feeds.map { feed ->
                feed.copy(threads = feed.threads.map { item ->
                    if (item.tid == t.tid && item.thumbs != imgs) {
                        hit = true
                        item.copy(thumbs = imgs)
                    } else item
                })
            }
            if (hit) exploreHome = home.copy(feeds = feeds)
        }
        var fpChanged = false
        val nextFp = homeVm.followPages.mapValues { (_, page) ->
            var pageChanged = false
            val ts = page.threads.map { item ->
                if (item.tid == t.tid && item.thumbs != imgs) {
                    pageChanged = true
                    item.copy(thumbs = imgs)
                } else item
            }
            if (pageChanged) {
                fpChanged = true
                page.copy(threads = ts)
            } else page
        }
        if (fpChanged) homeVm.followPages = nextFp
        val allPage = homeVm.followAllPage
        if (allPage != null && allPage.threads.any { it.tid == t.tid && it.thumbs != imgs }) {
            val updatedAll = allPage.copy(threads = allPage.threads.map { item ->
                if (item.tid == t.tid && item.thumbs != imgs) item.copy(thumbs = imgs) else item
            })
            homeVm.followAllPage = updatedAll
            SnapshotStore.put(FollowStore.ALL_URL, updatedAll)
        }
        val cur = forumPage ?: return
        val updated = cur.copy(threads = cur.threads.map { item ->
            if (item.tid == t.tid) item.copy(thumbs = imgs) else item
        })
        val u = loadedForumUrl
        if (u != null) {
            showForum(u, updated)
            forumCache[u] = updated
            // 异步图片也写回冷启动读取的快照，不能只更新本次进程里的列表。
            SnapshotStore.put(u, updated)
        } else {
            forumPage = updated
        }
    }

    private fun prefetchThumbs(page: ForumPage) {
        prefetchThreadThumbs(page.threads, onlyWhileForum = true, limit = 8)
    }

    /** 发现页当前这一栏的帖子。切走后不再继续抓。 */
    private fun prefetchExplore() {
        val threads = exploreHome?.feeds?.getOrNull(exploreFeed)?.threads ?: return
        prefetchThreadThumbs(
            threads.map {
                ThreadItem(
                    tid = it.tid,
                    title = it.title,
                    url = it.url,
                    typeName = null,
                    author = it.author,
                    date = "",
                    replies = "",
                    views = "",
                    sticky = false,
                    thumbs = it.thumbs,
                    board = it.board,
                    boardUrl = it.boardUrl
                )
            },
            onlyWhileForum = false,
            limit = 12
        )
    }

    private fun withStoredThumbs(home: ExploreHome): ExploreHome {
        return home.copy(feeds = home.feeds.map { feed ->
            feed.copy(threads = feed.threads.map { item ->
                val saved = ThumbStore.get(item.tid)
                if (saved.isEmpty() || item.thumbs.isNotEmpty()) item else item.copy(thumbs = saved)
            })
        })
    }

    private fun prefetchThreadThumbs(threads: List<ThreadItem>, onlyWhileForum: Boolean, limit: Int) {
        val token = ++prefetchToken
        val targets = threads
            .filter { it.thumbs.isEmpty() && thumbPageUrl(it) != null }
            .filter { ThumbStore.get(it.tid).isEmpty() }
            .filter { !skipThumbFetch(it) }
            .take(limit)
        if (targets.isEmpty()) return
        fun step(i: Int) {
            if (i >= targets.size || token != prefetchToken) return
            if (onlyWhileForum && !forumSurface()) return
            if (!onlyWhileForum && !(routes.top == AppRoute.Home && homeTab == EXPLORE_TAB)) return
            val t = targets[i]
            if (skipThumbFetch(t)) {
                fillHintIfGated(t)
                step(i + 1)
                return
            }
            val pageUrl = thumbPageUrl(t) ?: return
            val local = cache.read(t.tid)?.first ?: threadCache[t.tid]
            if (local != null) {
                bgParse({ Site.parseFirstImages(local, 3) }) { pr ->
                    pr.getOrNull()?.let { applyThumb(t, it) }
                    step(i + 1)
                }
                return
            }
            fetchThumbHtml(pageUrl) { r ->
                if (token != prefetchToken) return@fetchThumbHtml
                r.onSuccess { html ->
                    val tid = Regex("thread-(\\d+)").find(pageUrl)?.groupValues?.get(1)
                    if (tid == null) {
                        step(i + 1)
                        return@onSuccess
                    }
                    if (handleThumbGate(t, html, tid)) {
                        step(i + 1)
                        return@onSuccess
                    }
                    if (!html.contains("thread-$tid")) {
                        step(i + 1)
                        return@onSuccess
                    }
                    bgParse({ Site.parseFirstImages(html, 3) }) { pr ->
                        rememberThreadHtml(tid, html)
                        pr.getOrNull()?.takeIf { it.isNotEmpty() }?.let { thumbs ->
                            applyThumb(t, thumbs)
                        }
                        step(i + 1)
                    }
                }.onFailure { step(i + 1) }
            }
        }
        // 列表先铺出来再取预览图。预取走独立 HTTP，不再占用打开帖子的隐藏 WebView。
        handler.postDelayed({ if (token == prefetchToken) step(0) }, 400)
    }

    /** 预取专用：直连取帖，不进 Fetcher 队列，打开帖子可以同时进行。 */
    private fun fetchThumbHtml(url: String, cb: (Result<String>) -> Unit) {
        val target = if (url.contains("mobile=")) url else url + (if (url.contains("?")) "&" else "?") + "mobile=no"
        HttpFetch.get(target, cb = cb)
    }

    private fun skipThumbFetch(t: ThreadItem): Boolean {
        if (t.tid in gatedTids) return true
        return belongsToGatedBoard(t)
    }

    private fun fillHintIfGated(t: ThreadItem) {
        if (!threadHints[t.tid].isNullOrBlank()) return
        if (t.tid in gatedTids) return
        if (!belongsToGatedBoard(t)) return
        val sample = visibleListThreads().firstOrNull { other ->
            other.tid != t.tid && belongsToGatedBoard(other) && !threadHints[other.tid].isNullOrBlank()
        } ?: return
        val hint = threadHints[sample.tid] ?: return
        threadHints = threadHints + (t.tid to hint)
        boardPayHtml[sample.tid]?.let { boardPayHtml[t.tid] = it }
    }

    /** 只认这条帖子自己的版块。混合列表里对不上版块时，不当成整页都要付费。 */
    private fun belongsToGatedBoard(t: ThreadItem): Boolean {
        if (t.board.isNotBlank() && t.board in gatedBoardNames) return true
        val viewingFid = forumUrl()?.let { boardFidOf(it) }
        return viewingFid != null && viewingFid in gatedBoardFids
    }

    /**
     * 预取拿到的不是目标帖：付费、密码、整版权限就停掉该版后续取图，并在列表上写出站点原文。
     * 单帖阅读权限只跳过这一帖。
     */
    private fun handleThumbGate(t: ThreadItem, html: String, tid: String): Boolean {
        if (html.contains("thread-$tid") && looksLikeThread(html)) return false
        if (Site.isChallengeHtml(html)) {
            Diag.log("thumb", "预取遇到验证页 tid=" + tid)
            return true
        }
        val gate = Site.parseBoardGate(html, tid) ?: return html.contains("thread-$tid").not()
        Diag.log("thumb", "预取受阻 tid=" + tid + " board=" + gate.boardLevel + " " + gate.message)
        rememberBoardGate(t, gate, html)
        return true
    }

    private fun rememberBoardGate(t: ThreadItem, gate: BoardGateNotice, html: String) {
        val message = Site.cleanGateMessage(gate.message)
        boardPayHtml[t.tid] = html
        if (gate.boardLevel) {
            val boardName = t.board.ifBlank { gate.boardName.orEmpty() }
            if (boardName.isNotBlank()) gatedBoardNames += boardName
            gate.fid?.takeIf { it.isNotBlank() }?.let { gatedBoardFids += it }
            val next = threadHints.toMutableMap()
            var marked = 0
            for (item in visibleListThreads()) {
                val sameBoard = item.tid == t.tid ||
                    (boardName.isNotBlank() && item.board == boardName) ||
                    belongsToGatedBoard(item)
                if (!sameBoard) continue
                next[item.tid] = message
                boardPayHtml[item.tid] = html
                marked++
            }
            next[t.tid] = message
            threadHints = next
            Diag.log(
                "thumb",
                "版块拦截 board=" + boardName.ifBlank { gate.fid ?: "?" } +
                    " 标记=" + marked + " tid=" + t.tid
            )
        } else {
            gatedTids += t.tid
            threadHints = threadHints + (t.tid to message)
        }
    }

    private fun visibleListThreads(): List<ThreadItem> {
        val out = ArrayList<ThreadItem>()
        forumPage?.threads?.let { out += it }
        homeVm.followAllPage?.threads?.let { out += it }
        homeVm.followPages.values.forEach { out += it.threads }
        exploreHome?.feeds?.forEach { feed ->
            feed.threads.forEach { item ->
                out += ThreadItem(
                    item.tid, item.title, item.url, null, item.author,
                    "", "", "", false, item.thumbs, board = item.board, authorUid = item.authorUid,
                    boardUrl = item.boardUrl
                )
            }
        }
        return out
    }

    private fun payBoardAccess() {
        val top = routes.top as? AppRoute.Thread ?: return
        val tid = tidOf(top.url) ?: return
        if (payingBoard) return
        payingBoard = true
        toast("正在提交支付…")
        fun submit(html: String) {
            val form = Site.parseBoardPay(html)
            if (form == null) {
                payingBoard = false
                toast("没有找到支付表单，请用浏览器打开此版块")
                return
            }
            if (form.get("paysubmit").isNullOrBlank()) form.set("paysubmit", "yes")
            HttpFetch.postForm(form.action, form.body(), top.url) { r ->
                payingBoard = false
                r.onSuccess { body ->
                    val still = Site.parseBoardGate(body, tid)
                    if (still != null && still.message.contains("金币不足")) {
                        toast(still.message)
                        return@onSuccess
                    }
                    gatedBoardNames.clear()
                    gatedBoardFids.clear()
                    threadHints = threadHints - visibleListThreads()
                        .filter { boardPayHtml[it.tid] != null }
                        .map { it.tid }
                        .toSet()
                    boardPayHtml.clear()
                    toast("支付已提交")
                    reloadThread(top.url, quiet = true)
                }.onFailure {
                    toast("支付没有完成：" + (it.message ?: "请稍后重试"))
                }
            }
        }
        val cached = boardPayHtml[tid]
        if (cached != null) {
            submit(cached)
            return
        }
        fetchThumbHtml(top.url) { r ->
            val html = r.getOrNull()
            if (html.isNullOrBlank()) {
                payingBoard = false
                toast("没有拿到支付页，请稍后重试")
            } else {
                boardPayHtml[tid] = html
                submit(html)
            }
        }
    }

    private fun mergeCats(prev: List<CatTab>, next: List<CatTab>): List<CatTab> {
        if (prev.isEmpty()) return next
        if (next.isEmpty()) return prev
        val out = LinkedHashMap<String, CatTab>()
        for (c in prev) out[c.label] = c
        for (c in next) {
            if (!out.containsKey(c.label)) out[c.label] = c
        }
        return out.values.toList()
    }

    private fun applyStatusBar() {
        runCatching {
            val c = WindowCompat.getInsetsController(window, window.decorView)
            c.isAppearanceLightStatusBars = !darkMode
            c.isAppearanceLightNavigationBars = !darkMode
        }
        // 窗口背景跟随 Material 页面底色，冷启动、旋转和主题切换时不再露出静态浅色底。
        runCatching {
            val bg = buildMaterialColorScheme(this, darkMode, highContrast).background
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(bg.toArgb()))
        }
    }

    /** 只复制帖子链接本身，不带标题 */
    private fun copyThreadLink() {
        val url = when (val top = routes.top) {
            is AppRoute.Thread -> top.url
            is AppRoute.Blog -> top.url
            else -> navUrl()
        }
        if (url.isBlank()) { toast("当前页面没有可复制的链接"); return }
        runCatching {
            val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("链接", url))
            toast("链接已复制")
        }.onFailure { toast("复制失败：" + (it.message ?: "")) }
    }

    private fun shareThread() {
        val top = routes.top
        val url = when (top) {
            is AppRoute.Thread -> top.url
            is AppRoute.Blog -> top.url
            else -> navUrl()
        }
        val title = when (top) {
            is AppRoute.Thread -> top.title
            is AppRoute.Blog -> profileVm.blogPage?.subject?.takeIf { it.isNotBlank() } ?: top.title
            AppRoute.MedalShop -> "勋章商城"
            AppRoute.MyMedals -> "我的勋章"
            is AppRoute.MedalDetail -> medalState.selectedShopMedal?.name
                ?: medalState.selectedOwnedMedal?.let { it.title.ifBlank { it.name } }
                ?: "勋章详情"
            else -> "GameMale 帖子"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, title + "\n" + url)
        }
        runCatching {
            startActivity(Intent.createChooser(intent, "分享帖子"))
        }.onFailure { toast("没有可分享的应用") }
    }

    private var dailyRunning = false
    /** 用户关掉底部提示后，本次任务不再把提示弹回来。 */
    private var dailyNoticeClosed = false
    private var dailyRewards: List<DailyMessage>
        get() = homeVm.dailyRewards
        set(value) { homeVm.dailyRewards = value }

    private fun todayKey(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    private fun enabledDailyIds(): Set<String> = buildSet {
        if (autoSignEnabled) add("sign")
        if (autoAwardEnabled) add("award")
        if (autoSpaceEnabled) add("space")
        if (autoPokeEnabled) add("poke")
        if (autoStanceEnabled) add("stance")
        if (autoExchangeEnabled) add("exchange")
    }

    /** 读出今天已经做成的任务。旧的「今天跑过一轮」会迁移成这份名单，失败标记不再单独保存。 */
    private fun loadDailyDone(sp: android.content.SharedPreferences): MutableSet<String> {
        val today = todayKey()
        if (sp.getString("dailyDoneDay", "") == today) {
            return HashSet(sp.getStringSet("dailyDone", emptySet()).orEmpty())
        }
        val legacyAll = sp.getBoolean("dailyTaskFailed", false)
        fun isFailed(key: String, useLegacy: Boolean): Boolean =
            if (sp.contains(key)) sp.getBoolean(key, false) else useLegacy && legacyAll
        val failed = buildSet {
            if (isFailed("dailySignFailed", true)) add("sign")
            if (isFailed("dailyAwardFailed", true)) add("award")
            if (isFailed("dailySpaceFailed", false)) add("space")
            if (isFailed("dailyPokeFailed", false)) add("poke")
            if (isFailed("dailyStanceFailed", false)) add("stance")
            if (isFailed("dailyExchangeFailed", false)) add("exchange")
        }
        val seeded = DailySchedule.seedLegacy(
            sp.getString("dailyTaskDay", "") == today,
            enabledDailyIds(),
            failed
        )
        if (sp.getString("dailyTaskDay", "") == today) saveDailyDone(sp, seeded)
        return HashSet(seeded)
    }

    private fun saveDailyDone(sp: android.content.SharedPreferences, done: Set<String>) {
        sp.edit()
            .putString("dailyDoneDay", todayKey())
            .putStringSet("dailyDone", HashSet(done))
            .remove("dailyTaskDay")
            .remove("dailyTaskFailed")
            .remove("dailySignFailed")
            .remove("dailyAwardFailed")
            .remove("dailySpaceFailed")
            .remove("dailyPokeFailed")
            .remove("dailyStanceFailed")
            .remove("dailyExchangeFailed")
            .apply()
    }

    /**
     * 每日任务结果判定。
     *
     * 签到成败改由 DailySign 读取 qiandao 回包，这里只继续服务抽卡。
     * 抽卡接口（it618_award:ajax&ac=getaward）返回的是 JSON：{"tipname":"ok", "yes":奖品, ...}，
     * 里面既没有「成功」也没有「恭喜」，按中文关键词判定必然误判为失败。
     *
     * 所以改成：先看 JSON 的 tipname，再按「已经做过 → 明确失败 → 明确成功 → 未知」分级，
     * 未知时按成功处理（请求已经正常返回、服务器没有报错），并把原始返回体截断写进诊断日志，
     * 以后真出问题能直接看到服务器到底回了什么。
     */
    private fun judgeDaily(text: String?, kind: Int): Boolean {
        if (text == null) return false
        val norm = normalizeDaily(text)
        Diag.log("daily", "resp[" + (if (kind == 0) "sign" else "award") + "] " + norm.take(160).replace("\n", " "))
        if (norm.isBlank()) return false

        // 1) JSON（抽卡接口）：只看 tipname
        val tip = Regex("\"tipname\"\\s*:\\s*\"([^\"]*)\"").find(norm)?.groupValues?.get(1)?.lowercase()
        if (tip != null && tip != "") return tip == "ok"

        // 2) 已经做过 = 成功（"抱歉，您今天已经签到过了" 这类也归到这里，别被"抱歉"误伤）
        val already = listOf("已签到", "已经签到", "今日已签到", "签到排名", "已抽奖", "已经抽奖", "已领取", "抱歉，每会员每天只能抽奖")
        if (already.any { norm.contains(it) }) return true

        // 3) 明确失败
        val fail = listOf(
            "失败", "错误", "未登录", "请先登录", "没有机会", "次数不足", "不能重复",
            "无权", "没有权限", "未开始", "已结束", "Just a moment", "challenge-platform", "cf-chl"
        )
        if (fail.any { norm.contains(it, ignoreCase = true) }) return false

        // 4) 明确成功
        val success = listOf("成功", "恭喜", "获得", "抽到", "奖励", "积分", "排名", "领取", "签到完成")
        if (success.any { norm.contains(it) }) return true

        // 5) 未知：服务器已经正常返回、既没拒绝也没报错，按成功处理（日志里留了原文）
        Diag.log("daily", "ambiguous[" + (if (kind == 0) "sign" else "award") + "] 按成功处理")
        return true
    }

    /** 归一化：\uXXXX 转义、HTML 实体、标签都去掉，免得关键词被编码挡住 */
    private fun normalizeDaily(t: String): String {
        var s = t
        s = Regex("\\\\u([0-9a-fA-F]{4})").replace(s) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: ""
        }
        s = Regex("&#x([0-9a-fA-F]+);").replace(s) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: ""
        }
        s = Regex("&#(\\d+);").replace(s) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
        }
        s = s.replace("&nbsp;", " ").replace("&amp;", "&")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
        s = Regex("<[^>]*>").replace(s, " ")
        return s
    }

    /** 每次启动补做当天还没完成、且开关开着的任务。 */
    private fun runDailyTasks() {
        if (!loggedIn || dailyRunning) {
            Diag.log("daily", "未启动 loggedIn=" + loggedIn + " running=" + dailyRunning)
            return
        }
        val sp = getSharedPreferences("gm", MODE_PRIVATE)
        val finished = loadDailyDone(sp)
        val pending = DailySchedule.pending(enabledDailyIds(), finished).toSet()
        if (pending.isEmpty()) {
            Diag.log("daily", "跳过：没有待做 done=" + finished.joinToString(","))
            return
        }
        val doSign = "sign" in pending
        val doAward = "award" in pending
        val doSpace = "space" in pending
        val doPoke = "poke" in pending
        val doStance = "stance" in pending
        val doExchange = "exchange" in pending
        Diag.log(
            "daily",
            "开始 sign=" + doSign + " award=" + doAward + " space=" + doSpace +
                " poke=" + doPoke + " stance=" + doStance + " exchange=" + doExchange
        )
        dailyRunning = true
        dailyNoticeClosed = false
        val enabled = booleanArrayOf(doSign, doAward, doSpace, doPoke, doStance, doExchange)
        val done = arrayOfNulls<Boolean>(6)
        var signReward: String? = null
        var awardReward: String? = null
        var signPhase = DailyPhase.Running
        var signText = "准备签到…"
        var awardPhase = DailyPhase.Running
        var awardText = "准备检查翻卡…"
        var spacePhase = DailyPhase.Running
        var spaceText = "准备访问空间…"
        var pokePhase = DailyPhase.Running
        var pokeText = "准备打招呼…"
        var stancePhase = DailyPhase.Running
        var stanceText = "准备表态日志…"
        var exchangePhase = DailyPhase.Running
        val exchangeWaitsAtStart = buildList {
            if (doAward) add("翻卡")
            if (doStance) add("表态")
        }
        var exchangeText = if (exchangeWaitsAtStart.isEmpty()) "准备祭献…"
            else "准备祭献，等待${exchangeWaitsAtStart.joinToString("、")}结束后再兑换"
        var exchangeStarted = false
        var kickExchange: () -> Unit = {}
        var settled = false

        // 每日任务全是接口式动作，走直连模拟请求：每请求独立构造、独立连接，
        // 不再排隐藏 WebView 的队，也不会把上一页的内容当成这次的结果。
        fun fetchText(url: String, referer: String = SITE, cb: (String?) -> Unit) {
            HttpFetch.get(url, referer) { r ->
                r.onSuccess { html -> cb(html) }.onFailure {
                    Diag.log("daily", "fetch fail " + url + " " + it.message)
                    cb(null)
                }
            }
        }

        fun render() {
            if (dailyNoticeClosed) return
            if (doExchange && !exchangeStarted) {
                val waits = ArrayList<String>(2)
                if (doAward && done[1] == null) waits.add("翻卡")
                if (doStance && done[4] == null) waits.add("表态")
                if (waits.isNotEmpty()) {
                    exchangeText = "等待${waits.joinToString("、")}结束后祭献"
                }
            }
            val msgs = ArrayList<DailyMessage>()
            if (doSign) msgs.add(DailyMessage(signText, phase = signPhase, id = "sign"))
            if (doAward) msgs.add(DailyMessage(awardText, phase = awardPhase, id = "award"))
            if (doSpace) msgs.add(DailyMessage(spaceText, phase = spacePhase, id = "space"))
            if (doPoke) msgs.add(DailyMessage(pokeText, phase = pokePhase, id = "poke"))
            if (doStance) msgs.add(DailyMessage(stanceText, phase = stancePhase, id = "stance"))
            if (doExchange) msgs.add(DailyMessage(exchangeText, phase = exchangePhase, id = "exchange"))
            dailyRewards = msgs
        }

        /** 成功才记入今天的完成名单；失败留空，下次启动再补。 */
        fun noteSettled() {
            var changed = false
            for (i in DailySchedule.IDS.indices) {
                if (done[i] == true && finished.add(DailySchedule.IDS[i])) changed = true
            }
            if (changed) saveDailyDone(sp, finished)
            kickExchange()
            if (enabled.indices.any { enabled[it] && done[it] == null }) return
            if (settled) return
            settled = true
            dailyRunning = false
            Diag.log(
                "daily",
                "结束 " + DailySchedule.IDS.indices.joinToString(" ") { i ->
                    DailySchedule.IDS[i] + "=" + when (done[i]) {
                        true -> "ok"
                        false -> "fail"
                        null -> "skip"
                    }
                }
            )
        }

        fun signDetail(ok: Boolean): String = when {
            !ok -> "签到失败"
            signReward != null -> "签到奖励：$signReward"
            else -> "已签到"
        }

        fun awardDetail(ok: Boolean): String = when {
            !ok -> "翻卡抽奖失败"
            awardReward != null -> "抽卡奖励：$awardReward"
            else -> "已翻卡抽奖"
        }

        fun markSign(ok: Boolean) {
            done[0] = ok
            signPhase = if (ok) DailyPhase.Success else DailyPhase.Failed
            signText = signDetail(ok)
            render()
            noteSettled()
        }

        fun markAward(ok: Boolean) {
            done[1] = ok
            awardPhase = if (ok) DailyPhase.Success else DailyPhase.Failed
            awardText = awardDetail(ok)
            render()
            noteSettled()
        }

        val signUrl = SITE + "plugin.php?id=k_misign:sign"
        val awardUrl = SITE + "it618_award-award.html"

        fun loadAwardReward(formhash: String) {
            awardText = "正在读取抽卡奖励…"
            awardPhase = DailyPhase.Running
            render()
            fetchText(SITE + "plugin.php?id=it618_award:ajax&page=1&formhash=$formhash&ac=myaward_get") { html ->
                awardReward = DailyReward.latestAward(html)
                Diag.log("daily", "award record len=" + (html?.length ?: -1) + " reward=" + (awardReward ?: "none"))
                markAward(true)
            }
        }

        fun startAward() {
            awardPhase = DailyPhase.Running
            awardText = "正在加载翻卡页…"
            render()
            fetchText(awardUrl) { html ->
                if (html == null) {
                    markAward(false)
                    return@fetchText
                }
                val formhash = Regex("formhash=([0-9a-f]+)").find(html)?.groupValues?.get(1)
                Diag.log(
                    "daily",
                    "award page len=" + html.length + " formhash=" + (formhash ?: "missing") +
                        " loggedIn=" + html.contains("action=logout")
                )
                if (formhash == null) {
                    markAward(false)
                    return@fetchText
                }
                awardPhase = DailyPhase.Running
                awardText = "正在翻卡抽奖…"
                render()
                fetchText(SITE + "plugin.php?id=it618_award:ajax&ac=getaward&formhash=$formhash") { r ->
                    if (judgeDaily(r, 1)) loadAwardReward(formhash) else markAward(false)
                }
            }
        }

        fun markSpace(ok: Boolean, count: Int) {
            done[2] = ok
            spacePhase = if (ok) DailyPhase.Success else DailyPhase.Failed
            spaceText = when {
                ok -> "已访问空间（$count/${DailySocial.SPACE_TARGET}）"
                count > 0 -> "访问空间 $count/${DailySocial.SPACE_TARGET}，其余失败"
                else -> "访问空间失败"
            }
            render()
            noteSettled()
        }

        fun markPoke(ok: Boolean, count: Int) {
            done[3] = ok
            pokePhase = if (ok) DailyPhase.Success else DailyPhase.Failed
            pokeText = when {
                ok -> "已打招呼（$count/${DailySocial.POKE_TARGET}）"
                count > 0 -> "打招呼 $count/${DailySocial.POKE_TARGET}，其余失败"
                else -> "打招呼失败"
            }
            render()
            noteSettled()
        }

        fun markStance(ok: Boolean, count: Int) {
            done[4] = ok
            stancePhase = if (ok) DailyPhase.Success else DailyPhase.Failed
            stanceText = when {
                ok -> "已表态日志（$count/${DailySocial.STANCE_TARGET}）"
                count > 0 -> "已表态日志 $count/${DailySocial.STANCE_TARGET}，未凑满"
                else -> "表态日志失败"
            }
            render()
            noteSettled()
        }

        /** 按脚本顺序先访问空间：逐个打开电脑版空间页，登录态下打开即计数。 */
        fun startSpace() {
            spacePhase = DailyPhase.Running
            spaceText = "正在访问空间…"
            render()
            var index = 0
            var okCount = 0
            fun step() {
                if (index >= DailySocial.POKE_UIDS.size) {
                    markSpace(okCount >= DailySocial.SPACE_TARGET, okCount)
                    return
                }
                val uid = DailySocial.POKE_UIDS[index]
                index++
                spaceText = "正在访问空间（$okCount/${DailySocial.SPACE_TARGET}）…"
                render()
                fetchText(DailySocial.spaceUrl(uid)) { html ->
                    val ok = DailySocial.spaceReached(html, uid)
                    if (ok) okCount++
                    Diag.log("daily", "space uid=" + uid + " ok=" + ok + " len=" + (html?.length ?: -1))
                    main.postDelayed({ step() }, 400)
                }
            }
            step()
        }

        /** 逐个给固定对象打招呼：先取弹窗表单再原样 POST，两人之间留间隔避免请求太密。 */
        fun startPoke() {
            pokePhase = DailyPhase.Running
            pokeText = "正在打招呼…"
            render()
            var index = 0
            var okCount = 0
            fun step() {
                if (index >= DailySocial.POKE_UIDS.size) {
                    markPoke(okCount >= DailySocial.POKE_TARGET, okCount)
                    return
                }
                val uid = DailySocial.POKE_UIDS[index]
                index++
                pokeText = "正在打招呼（$okCount/${DailySocial.POKE_TARGET}）…"
                render()
                fetchText(DailySocial.pokeFormUrl(uid)) { html ->
                    val form = DailySocial.pokeForm(html)
                    if (form == null) {
                        Diag.log("daily", "poke form missing uid=" + uid + " len=" + (html?.length ?: -1))
                        main.postDelayed({ step() }, 700)
                        return@fetchText
                    }
                    val url = form.action +
                        (if (form.action.contains("?")) "&" else "?") + "inajax=1"
                    HttpFetch.postForm(url, form.body(), DailySocial.pokeFormUrl(uid)) { r ->
                        val resp = r.getOrNull()
                        val ok = resp != null && DailySocial.pokeSucceeded(resp)
                        if (ok) okCount++
                        Diag.log(
                            "daily",
                            "poke uid=" + uid + " ok=" + ok +
                                (r.exceptionOrNull()?.let { " err=" + it.message } ?: "")
                        )
                        main.postDelayed({ step() }, 700)
                    }
                }
            }
            step()
        }

        /**
         * 表态日志：列表页逐篇进详情取本篇表态链接，含「表态成功」才计数，
         * 已表态的跳过；凑满 10 篇停，翻页与尝试次数都有上限。
         */
        fun startStance() {
            stancePhase = DailyPhase.Running
            stanceText = "正在表态日志…"
            render()
            var nextPage = 1
            var okCount = 0
            var tried = 0
            val queue = ArrayDeque<String>()
            val seen = HashSet<String>()
            fun step() {
                if (okCount >= DailySocial.STANCE_TARGET || tried >= DailySocial.STANCE_MAX_TRIES) {
                    markStance(okCount >= DailySocial.STANCE_TARGET, okCount)
                    return
                }
                if (queue.isEmpty()) {
                    if (nextPage > DailySocial.STANCE_MAX_PAGES) {
                        markStance(false, okCount)
                        return
                    }
                    val page = nextPage
                    nextPage++
                    stanceText = "正在加载日志列表（第 $page 页）…已表态 $okCount/${DailySocial.STANCE_TARGET}"
                    render()
                    fetchText(DailySocial.blogListUrl(page)) { html ->
                        val links = DailySocial.blogLinks(html)
                            .filter { seen.add(it) }
                        Diag.log("daily", "stance list page=" + page + " links=" + links.size)
                        if (links.isEmpty()) {
                            // 列表取不到多半是登录/验证问题，不必再翻后面的页
                            markStance(false, okCount)
                            return@fetchText
                        }
                        queue.addAll(links)
                        step()
                    }
                    return
                }
                val blogUrl = queue.removeFirst()
                tried++
                stanceText = "正在表态日志… $okCount/${DailySocial.STANCE_TARGET}"
                render()
                fetchText(blogUrl) { detail ->
                    val click = DailySocial.clickUrl(detail, blogUrl)
                    if (click == null) {
                        Diag.log("daily", "stance click missing " + blogUrl)
                        main.postDelayed({ step() }, 400)
                        return@fetchText
                    }
                    fetchText(click, blogUrl) { resp ->
                        val result = DailySocial.stanceResult(resp)
                        if (result == DailySocial.StanceResult.Success) okCount++
                        Diag.log("daily", "stance " + result + " count=" + okCount)
                        main.postDelayed({ step() }, 400)
                    }
                }
            }
            step()
        }

        fun startSign() {
            signPhase = DailyPhase.Running
            signText = "正在签到…"
            render()
            fetchText(signUrl) { html ->
                if (html == null) {
                    markSign(false)
                    return@fetchText
                }
                val fh = DailySign.formHash(html)
                Diag.log(
                    "daily",
                    "sign page challenge=" + DailySign.challenge(html) +
                        " formhash=" + (fh != null) + " len=" + html.length
                )
                if (DailySign.challenge(html) || fh == null) {
                    markSign(false)
                    return@fetchText
                }
                signText = "正在提交签到…"
                render()
                fetchText(DailySign.qiandaoUrl(fh), signUrl) { r ->
                    val ok = DailySign.succeeded(r)
                    Diag.log(
                        "daily",
                        "sign qiandao ok=" + ok + " payload=" +
                            (r?.let { DailySign.payload(it).take(80) } ?: "null")
                    )
                    if (!ok) {
                        markSign(false)
                        return@fetchText
                    }
                    signText = "正在读取签到奖励…"
                    render()
                    fetchText(signUrl) { page ->
                        signReward = DailyReward.sign(page)
                        markSign(true)
                    }
                }
            }
        }

        fun markExchange(ok: Boolean, doneCount: Int, detail: String) {
            done[5] = ok
            exchangePhase = if (ok) DailyPhase.Success else DailyPhase.Failed
            exchangeText = detail
            render()
            noteSettled()
        }

        fun startExchange() {
            val password = ExchangeSecret.get(this@MainActivity, currentAccountId)
            if (password.isNullOrBlank()) {
                Diag.log("daily", "exchange password missing")
                markExchange(false, 0, "未设置祭献密码")
                return
            }
            exchangePhase = DailyPhase.Running
            exchangeText = "正在读取血液…"
            render()
            fetchText(BloodOffering.EXCHANGE_URL) { html ->
                val plan = BloodOffering.exchangePlan(html)
                val blood = BloodOffering.parseBlood(html)
                if (plan == null || blood == null) {
                    Diag.log("daily", "exchange form missing blood=" + (blood ?: -1))
                    markExchange(false, 0, "祭献失败")
                    return@fetchText
                }
                val times = plan.timesFor(blood)
                Diag.log("daily", "exchange blood=" + blood + " cost=" + plan.cost + " times=" + times)
                if (times <= 0) {
                    markExchange(true, 0, "血液 ${blood} 滴，不足 ${plan.cost} 滴，未祭献")
                    return@fetchText
                }
                var index = 0
                var okCount = 0
                fun step() {
                    if (index >= times) {
                        markExchange(
                            true,
                            okCount,
                            "已祭献 ${okCount} ${plan.toTitle}，消耗 ${okCount * plan.cost} 滴${plan.fromTitle}"
                        )
                        return
                    }
                    index++
                    exchangeText = "正在祭献（${okCount}/${times}）…"
                    exchangePhase = DailyPhase.Running
                    render()
                    val url = plan.action + (if (plan.action.contains("?")) "&" else "?") + "inajax=1"
                    HttpFetch.postForm(url, plan.body(1, password), BloodOffering.EXCHANGE_URL) { r ->
                        when (BloodOffering.exchangeResult(r.getOrNull())) {
                            BloodOffering.ExchangeResult.Success -> {
                                okCount++
                                Diag.log("daily", "exchange ok " + okCount + "/" + times)
                                main.postDelayed({ step() }, 500)
                            }
                            else -> {
                                Diag.log(
                                    "daily",
                                    "exchange stop at " + okCount + " err=" +
                                        (r.exceptionOrNull()?.message ?: "rejected")
                                )
                                markExchange(
                                    false,
                                    okCount,
                                    if (okCount > 0) "已祭献 ${okCount}/${times} ${plan.toTitle}，其余失败"
                                    else "祭献失败"
                                )
                            }
                        }
                    }
                }
                step()
            }
        }

        // 抽卡和表态都结束后再祭献，用的是这两项之后的血液。
        kickExchange = {
            if (doExchange && !exchangeStarted &&
                !(doAward && done[1] == null) &&
                !(doStance && done[4] == null)
            ) {
                exchangeStarted = true
                startExchange()
            }
        }

        if (isFinishing) return
        if (doSign) startSign()
        if (doAward) startAward()
        if (doSpace) startSpace()
        if (doPoke) startPoke()
        if (doStance) startStance()
        kickExchange()
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    private fun threadTid(): String? =
        Regex("thread-(\\d+)").find((routes.top as? AppRoute.Thread)?.url ?: "" )?.groupValues?.get(1)

    /** 当前栈顶是帖子时用它；设置、附件盖在帖子上时仍算这篇帖。 */
    private fun draftTid(): String? {
        threadTid()?.let { return it }
        val stack = routes.stack()
        for (i in stack.lastIndex downTo 0) {
            val route = stack[i] as? AppRoute.Thread ?: continue
            return tidOf(route.url)
        }
        return null
    }

    private fun rateDraftKey(tid: String, pid: String) = tid + "\u0000" + pid

    private fun rateDraftNow(): String {
        val bind = rateBind
        if (bind != null && !bind.pid.isNullOrBlank()) {
            return rateDrafts[rateDraftKey(bind.tid, bind.pid)].orEmpty()
        }
        val tid = draftTid() ?: return ""
        val pid = ratePid ?: return ""
        return rateDrafts[rateDraftKey(tid, pid)].orEmpty()
    }

    private fun saveReplyDraft(text: String) {
        if (skipReplySave) {
            skipReplySave = false
            return
        }
        val tid = replyBind?.tid ?: draftTid() ?: return
        val body = text.trim()
        if (body.isEmpty()) replyDrafts.remove(tid) else replyDrafts[tid] = body
    }

    private fun saveRateDraft(reason: String) {
        if (skipRateSave) {
            skipRateSave = false
            return
        }
        val tid = rateBind?.tid ?: draftTid() ?: return
        val pid = rateBind?.pid ?: ratePid ?: return
        val key = rateDraftKey(tid, pid)
        val body = reason.trim()
        if (body.isEmpty()) rateDrafts.remove(key) else rateDrafts[key] = body
    }

    private fun navUrl(): String = when (val n = routes.top) {
        AppRoute.Home -> when (homeTab) {
            0 -> animeUrl
            1 -> gameUrl
            else -> ""
        }
        is AppRoute.Forum -> n.url
        is AppRoute.Thread -> n.url
        is AppRoute.Blog -> n.url
        AppRoute.Search -> SITE + "search.php?mod=forum"
        AppRoute.MedalShop -> Medals.SHOP_URL
        AppRoute.MyMedals -> Medals.MY_URL
        is AppRoute.MedalDetail -> if (medalState.selectedOwnedMedal != null || (routes.top as? AppRoute.MedalDetail)?.source == "mine") Medals.MY_URL else Medals.SHOP_URL
        else -> ""
    }

    private fun task(id: String): PostTask? = postTasks.find { it.id == id }

    private fun bag(id: String): TaskBag = taskBags.getOrPut(id) { TaskBag() }

    private fun putTask(task: PostTask) {
        postTasks = postTasks.filter { it.id != task.id } + task
    }

    private fun patchTask(id: String, gen: Int, block: (PostTask) -> PostTask): PostTask? {
        val cur = postTasks.find { it.id == id && it.gen == gen } ?: return null
        val next = block(cur)
        postTasks = postTasks.map { if (it.id == id && it.gen == gen) next else it }
        return next
    }

    private fun dropTask(id: String, gen: Int? = null, keepBag: Boolean = false) {
        val cur = postTasks.find { it.id == id }
        if (cur != null) {
            if (gen != null && cur.gen != gen) return
            postTasks = postTasks.filter { it.id != id }
        }
        if (!keepBag) taskBags.remove(id)
    }

    /** 进行中滑走只收起。已经有结果时，滑走等于关掉这一条。 */
    private fun hideTask(id: String) {
        val cur = task(id) ?: return
        if (cur.flow.result != null) {
            onFlowAction(id, FlowAction.Dismiss)
            return
        }
        patchTask(id, cur.gen) { it.copy(hidden = true) }
    }

    /** 栈顶是帖子就用它；设置或附件盖在帖子上时仍算这篇。 */
    private fun threadBind(): ComposerBind? {
        val route = (routes.top as? AppRoute.Thread)
            ?: routes.stack().asReversed().firstOrNull { it is AppRoute.Thread } as? AppRoute.Thread
            ?: return null
        val tid = tidOf(route.url) ?: return null
        val title = threadFor(route.url)?.subject?.takeIf { it.isNotBlank() }
            ?: route.title.ifBlank { "帖子" }
        return ComposerBind(tid, route.url, title)
    }

    private fun viewingTid(): String? = (routes.top as? AppRoute.Thread)?.url?.let { tidOf(it) }

    private fun openReplyComposer() {
        val bind = threadBind() ?: return
        if (postTasks.any { it.tid == bind.tid && it.kind == PostTaskKind.Reply }) return
        skipReplySave = false
        editingReply = false
        editForm = null
        replyComposerKey++
        replyBind = bind
        replyOpen = true
    }

    private fun currentTaskUi(): PostTaskUi {
        var replyBusy: Set<String> = emptySet()
        var rateBusy: Set<String> = emptySet()
        for (task in postTasks) {
            if (task.kind == PostTaskKind.Reply) replyBusy = replyBusy + task.tid
            else rateBusy = rateBusy + task.tid
        }
        return PostTaskUi(
            tasks = postTasks,
            replyBusy = replyBusy,
            rateBusy = rateBusy,
            replyCaption = replyCaption(),
            rateCaption = rateCaption()
        )
    }

    private fun replyCaption(): String {
        val bind = replyBind ?: return ""
        val away = viewingTid() != bind.tid
        return when {
            editingReply && away -> "编辑回复 · " + bind.title
            editingReply -> "编辑回复"
            away -> "回复 · " + bind.title
            else -> ""
        }
    }

    private fun rateCaption(): String {
        val bind = rateBind ?: return ""
        return if (viewingTid() != bind.tid) "评分 · " + bind.title else ""
    }

    /** 成功只 toast，横幅马上收掉。人不在原帖也不跳回去。 */
    private fun succeedTask(id: String, gen: Int, message: String) {
        val task = task(id)?.takeIf { it.gen == gen } ?: return
        toast(message)
        fetcher.markThreadFresh(task.tid)
        if (task.kind == PostTaskKind.Reply) {
            replyDrafts.remove(task.tid)
            if (replyBind?.tid == task.tid) {
                skipReplySave = true
                replyOpen = false
                editingReply = false
                editForm = null
                replyBind = null
            }
        } else {
            val pid = task.pid
            if (pid != null) rateDrafts.remove(rateDraftKey(task.tid, pid))
            if (rateBind?.tid == task.tid) {
                skipRateSave = true
                rateOpen = false
                rateBind = null
            }
        }
        dropTask(id, gen)
    }

    private fun dismissReply() {
        replyOpen = false
    }

    private fun dismissRate() {
        rateOpen = false
    }

    private fun onFlowAction(id: String, action: FlowAction) {
        val task = task(id) ?: return
        when (action) {
            FlowAction.Dismiss -> dropTask(id)
            FlowAction.Edit -> openTaskComposer(task)
            FlowAction.EditPrevious -> openPreviousFromTask(task)
            FlowAction.RetryReply -> {
                val restarted = task.copy(
                    gen = task.gen + 1,
                    hidden = false,
                    siteNote = "",
                    flow = TaskFlow(replySteps())
                )
                putTask(restarted)
                replyBind = ComposerBind(task.tid, task.url, task.title)
                refreshThenSubmit(restarted)
            }
            FlowAction.RecheckReply -> {
                val steps = task.flow.steps.map { step ->
                    when (step.title) {
                        "核对回复" -> step.copy(mark = StepMark.Running, detail = "按当前最后一页重新核对")
                        else -> step.copy(mark = StepMark.Done)
                    }
                }
                patchTask(id, task.gen) {
                    it.withFlow(it.flow.copy(steps = steps, result = null, cancelable = false))
                }
                verifyReply(id, task.gen, task.siteNote.contains("已回复"))
            }
            FlowAction.RetryRate -> retryRate(task)
            FlowAction.Login -> {
                dropTask(id)
                openLogin()
            }
        }
    }

    private fun openTaskComposer(task: PostTask) {
        if (task.kind == PostTaskKind.Reply) {
            replyBind = ComposerBind(task.tid, task.url, task.title)
            replyDrafts[task.tid] = task.body
            val form = taskBags[task.id]?.editForm
            editingReply = form != null
            editForm = form
            replyPrefill = form?.get("message") ?: task.body
            replyComposerKey++
            dropTask(task.id)
            replyOpen = true
        } else {
            if (!presentRateComposer(task)) return
            dropTask(task.id, keepBag = true)
        }
    }

    private fun openPreviousFromTask(task: PostTask) {
        val form = taskBags[task.id]?.editForm ?: return
        replyPrefill = form.get("message").orEmpty()
        editForm = form
        editingReply = true
        replyBind = ComposerBind(task.tid, task.url, task.title)
        replyComposerKey++
        dropTask(task.id)
        replyOpen = true
    }

    private fun replySteps() = listOf(
        FlowStep("刷新帖子", StepMark.Running, "先获取最新页面"),
        FlowStep("提交回复", StepMark.Pending, "提交到刷新后的帖子"),
        FlowStep("等待更新", StepMark.Pending, "等待约1秒"),
        FlowStep("核对回复", StepMark.Pending, "按当前最后一页核对本次回复")
    )

    private fun startReplyTask(bind: ComposerBind, text: String, editing: Boolean): PostTask {
        val id = replyTaskId(bind.tid)
        val page = threadFor(bind.url)
        val nextGen = (task(id)?.gen ?: 0) + 1
        val created = PostTask(
            id = id,
            tid = bind.tid,
            url = bind.url,
            title = page?.subject?.takeIf { it.isNotBlank() } ?: bind.title,
            kind = PostTaskKind.Reply,
            flow = TaskFlow(
                if (editing) listOf(FlowStep("提交修改", StepMark.Running, "正在保存之前的回复"))
                else replySteps()
            ),
            body = text,
            pageCount = (page?.pageCount ?: 1).coerceAtLeast(1),
            lastPageUrl = page?.pages?.lastOrNull()?.second,
            rewardTime = page?.posts?.firstOrNull { it.floor.contains("楼主") }?.time.orEmpty(),
            gen = nextGen
        )
        val stored = bag(id)
        stored.editForm = if (editing) editForm else null
        stored.html = ""
        putTask(created)
        replyDrafts[bind.tid] = text
        return created
    }

    /** 第一次提交没有及时回来时，单独开一步再送一次，不和上一次等待混在一起。 */
    private fun noteSubmitRetry(id: String, gen: Int, switched: Boolean) {
        Diag.log(
            "reply",
            if (switched) "第一次提交没有及时回来，准备换方式再送一次"
            else "第一次提交没有及时回来，准备再 POST 一次"
        )
        patchTask(id, gen) { task ->
            val steps = task.flow.steps.toMutableList()
            val running = steps.indexOfFirst { it.mark == StepMark.Running }
            if (running >= 0) {
                steps[running] = steps[running].copy(mark = StepMark.Done, detail = "第一次没有及时响应")
            }
            steps.add(
                (running + 1).coerceAtLeast(0),
                FlowStep(
                    "再提交一次",
                    StepMark.Running,
                    if (switched) "改用另一种方式送到站点" else "再直接送到站点一次"
                )
            )
            task.withFlow(task.flow.copy(steps = steps))
        }
    }

    private fun continueReply(id: String, gen: Int, ok: Boolean, detail: String) {
        if (task(id)?.gen != gen) return
        if (!ok && isLoginExpired(detail)) {
            failNeedLogin(id, gen)
            return
        }
        val alreadyReplied = detail.contains("已经回复过")
        Diag.log("reply", "站点已返回 ok=" + ok + " already=" + alreadyReplied + " detail=" + detail)
        if (alreadyReplied) {
            showAlreadyReplied(id, gen, detail.ifBlank { "已经回复过本帖" })
            return
        }
        if (!ok) {
            val reason = detail.ifBlank { "站点未说明原因" }
            patchTask(id, gen) {
                it.copy(siteNote = reason).withFlow(
                    it.flow.finishRunning(StepMark.Failed, reason).withResult(FlowResult(
                        title = "回复未被站点接受",
                        message = reason + "\n内容仍保留，可稍后重试。",
                        mark = StepMark.Failed,
                        primary = "取消",
                        action = FlowAction.Dismiss,
                        secondary = "重试提交",
                        secondaryAction = FlowAction.RetryReply,
                        tertiary = "返回修改",
                        tertiaryAction = FlowAction.Edit
                    ))
                )
            }
            return
        }
        patchTask(id, gen) {
            it.copy(siteNote = "").withFlow(
                it.flow.finishRunning(StepMark.Done, "站点已收下").startNext("等待约1秒")
            )
        }
        main.postDelayed({
            if (task(id)?.gen != gen) return@postDelayed
            patchTask(id, gen) {
                it.withFlow(
                    it.flow.finishRunning(StepMark.Done, "等待完毕")
                        .startNext("按当前最后一页核对本次回复")
                )
            }
            verifyReply(id, gen, false)
        }, 1000)
    }

    private fun replyNotSent(id: String, gen: Int, message: String) {
        patchTask(id, gen) {
            it.withFlow(it.flow.finishRunning(StepMark.Failed, "没有送到站点").withResult(FlowResult(
                title = "回复没有发出去",
                message = "提交中断：" + message.ifBlank { "超时" } + "。写下的内容还在，可以再试一次。",
                mark = StepMark.Failed,
                primary = "重试",
                action = FlowAction.RetryReply,
                secondary = "返回修改",
                secondaryAction = FlowAction.Edit
            )))
        }
    }

    /** 「已经回复过」只提供取消；找到自己的原回复后，再补上编辑。 */
    private fun showAlreadyReplied(id: String, gen: Int, reason: String) {
        val posted = patchTask(id, gen) {
            it.copy(siteNote = reason).withFlow(
                it.flow.finishRunning(StepMark.Failed, reason)
                    .withResult(alreadyRepliedResult(reason, edit = false))
            )
        } ?: return
        val uid = currentAccountId
        if (uid.isNullOrBlank()) return
        val watch = ++bag(id).ownReplyGen
        val htmlFallback = bag(id).html
        Thread {
            val ready = runCatching { loadPreviousReply(posted.tid, uid, htmlFallback) }.getOrNull()
            runOnUiThread {
                val stored = taskBags[id] ?: return@runOnUiThread
                if (watch != stored.ownReplyGen || task(id)?.gen != gen || ready == null) return@runOnUiThread
                stored.editForm = ready
                patchTask(id, gen) {
                    it.withFlow(it.flow.copy(result = alreadyRepliedResult(reason, edit = true)))
                }
            }
        }.start()
    }

    private fun alreadyRepliedResult(reason: String, edit: Boolean) = FlowResult(
        title = "已经回复过",
        message = reason,
        mark = StepMark.Failed,
        primary = "取消",
        action = FlowAction.Dismiss,
        secondary = if (edit) "编辑之前的回复" else null,
        secondaryAction = FlowAction.EditPrevious
    )

    /** 用「只看该作者」定位自己的回帖，再打开编辑表单。找不到就只留取消。 */
    private fun loadPreviousReply(tid: String, uid: String, htmlFallback: String): FormDef? {
        val pageUrl = SITE + "forum.php?mod=viewthread&tid=" + tid + "&authorid=" + uid + "&page=1"
        val pageHtml = httpGet(desktopThreadUrl(pageUrl), "reply")
        val pid = Regex("action=edit&(?:amp;)?[^\"']*pid=(\\d+)").findAll(pageHtml)
            .map { it.groupValues[1] }
            .lastOrNull()
            ?: return null
        val fid = Site.parseFid(pageHtml) ?: Site.parseFid(htmlFallback) ?: return null
        val editUrl = SITE + "forum.php?mod=post&action=edit&fid=" + fid + "&tid=" + tid + "&pid=" + pid
        val editHtml = httpGet(desktopThreadUrl(editUrl), "reply")
        val form = Site.parseForm(editHtml, "#postform")
            ?: Site.parseFormByAction(editHtml, "action=edit")
            ?: return null
        if (form.get("message") == null && !editHtml.contains("name=\"message\"")) return null
        if (!form.action.contains("editsubmit")) {
            form.action += (if (form.action.contains("?")) "&" else "?") + "editsubmit=yes"
        }
        replyPrefill = form.get("message").orEmpty()
        return form
    }

    private fun sendEdit(bind: ComposerBind, text: String) {
        val form = editForm ?: return
        form.set("message", text)
        val created = startReplyTask(bind, text, editing = true)
        val id = created.id
        val gen = created.gen
        replyOpen = false
        submit(
            form,
            pageFirst = false,
            dumpKind = "edit",
            onFallback = { _ -> },
            onXml = { ok, detail ->
                if (task(id)?.gen != gen) return@submit
                if (ok) {
                    editForm = null
                    editingReply = false
                    replyComposerKey = 0
                    succeedTask(id, gen, "已更新之前的回复")
                } else {
                    continueReply(id, gen, ok, detail)
                }
            },
            onFailed = { replyNotSent(id, gen, it) }
        )
    }

    /** 楼中楼：先刷新帖子拿到新的 formhash，再提交到 dxksst_floor 插件。 */
    private fun sendFloorComment(pid: String, touid: String, text: String, onDone: (Boolean, String) -> Unit) {
        if (!loggedIn) {
            toast("当前会话没有登录，请点右上角账号图标登录后再试")
            openLogin()
            onDone(false, "请先登录")
            return
        }
        if (Site.floorMessageWeight(text) < 8) {
            onDone(false, "请至少输入 8 个字符")
            return
        }
        val bind = threadBind()
        val url = bind?.url ?: run {
            onDone(false, "没有找到要回复的帖子")
            return
        }
        fetchThreadHtml(url) { html ->
            if (html.isNullOrBlank()) {
                onDone(false, "没能刷新帖子，楼中楼尚未提交")
                return@fetchThreadHtml
            }
            val page = Site.parseThread(html)
            val floor = page.posts.firstOrNull { it.pid == pid }?.floorThread
            val formhash = floor?.formhash?.takeIf { it.isNotBlank() } ?: Site.parseFormhash(html)
            if (formhash.isNullOrBlank()) {
                onDone(false, "页面上没有楼中楼所需的会话信息")
                return@fetchThreadHtml
            }
            val body = listOf(
                "formhash" to formhash,
                "fsubmit" to "true",
                "pid" to pid,
                "touid" to touid.ifBlank { "0" },
                "message" to text
            ).joinToString("&") { (k, v) ->
                java.net.URLEncoder.encode(k, "UTF-8") + "=" + java.net.URLEncoder.encode(v, "UTF-8")
            }
            val action = SITE + "plugin.php?id=dxksst_floor:ajax&type=reply&inajax=1&ajaxdata=html"
            Diag.log("floor", "提交 pid=" + pid + " touid=" + touid + " len=" + text.length)
            HttpFetch.postForm(action, body, url) { r ->
                runOnUiThread {
                    r.onSuccess { raw ->
                        val (ok, msg) = Site.parseFloorReplyResult(raw)
                        Diag.log("floor", "结果 ok=" + ok + " msg=" + msg + " bytes=" + raw.length)
                        if (ok) {
                            fetchThreadHtml(url) { fresh ->
                                if (!fresh.isNullOrBlank() && looksLikeThread(fresh)) applyVisibleThread(url, fresh)
                                onDone(true, "已发表")
                            }
                        } else {
                            onDone(false, msg)
                        }
                    }.onFailure {
                        onDone(false, it.message ?: "楼中楼提交失败")
                    }
                }
            }
        }
    }

    /** 回复发到输入栏绑定的那篇帖子，不跟用户当前停在哪一页走。 */
    private fun sendReply(text: String) {
        val bind = replyBind ?: threadBind() ?: run {
            toast("没有找到要回复的帖子")
            return
        }
        replyBind = bind
        if (editForm != null && editingReply) {
            sendEdit(bind, text)
            return
        }
        prefetchToken++
        if (!loggedIn) {
            toast("当前会话没有登录，请点右上角账号图标登录后再试")
            openLogin()
            return
        }
        if (text.isBlank()) {
            toast("回复内容不能为空")
            return
        }
        val task = startReplyTask(bind, text, editing = false)
        replyOpen = false
        refreshThenSubmit(task)
    }

    private fun refreshThenSubmit(origin: PostTask) {
        val id = origin.id
        val gen = origin.gen
        fetchThreadHtml(origin.url) { html ->
            if (task(id)?.gen != gen) return@fetchThreadHtml
            if (html.isNullOrBlank() || !looksLikeThread(html)) {
                patchTask(id, gen) {
                    it.withFlow(it.flow.finishRunning(StepMark.Failed, "刷新失败").withResult(FlowResult(
                        title = "回复没有发出去",
                        message = "没能先刷新帖子，回复尚未提交。内容还在，可以再试一次。",
                        mark = StepMark.Failed,
                        primary = "重试",
                        action = FlowAction.RetryReply,
                        secondary = "返回修改",
                        secondaryAction = FlowAction.Edit
                    )))
                }
                return@fetchThreadHtml
            }
            bag(id).html = html
            val parsed = runCatching { Site.parseThread(html) }.getOrNull()
            patchTask(id, gen) { current ->
                val counted = if (parsed != null && parsed.posts.isNotEmpty()) {
                    current.copy(
                        title = parsed.subject.ifBlank { current.title },
                        pageCount = parsed.pageCount.coerceAtLeast(1),
                        lastPageUrl = parsed.pages.lastOrNull()?.second ?: current.lastPageUrl,
                        rewardTime = current.rewardTime.ifBlank {
                            parsed.posts.firstOrNull { post -> post.floor.contains("楼主") }?.time.orEmpty()
                        }
                    )
                } else current
                counted.withFlow(
                    counted.flow.finishRunning(StepMark.Done, "已获取最新页面")
                        .startNext("正在提交到刷新后的帖子")
                )
            }
            submitReplyOnFreshPage(id, gen, html)
        }
    }

    /** 用这次刷新到的页面提交回复，不读当前屏幕上的 lastHtml。 */
    private fun submitReplyOnFreshPage(id: String, gen: Int, html: String) {
        val bound = task(id)?.takeIf { it.gen == gen } ?: return
        val text = bound.body
        val form = Site.parseForm(html, "#fastpostform")
        Diag.log(
            "reply",
            "提交开始 textLen=" + text.length + " 有快速回复框=" + (form != null) +
                " tid=" + bound.tid + " html=" + html.length
        )
        if (form != null) {
            form.set("message", text)
            form.set("posttime", (System.currentTimeMillis() / 1000).toString())
            submit(
                form,
                pageFirst = false,
                dumpKind = "reply",
                onFallback = { switched -> noteSubmitRetry(id, gen, switched) },
                onXml = { ok, detail -> continueReply(id, gen, ok, detail) },
                onFailed = { replyNotSent(id, gen, it) }
            )
            return
        }
        val formhash = Site.parseFormhash(html)
        if (formhash == null) {
            patchTask(id, gen) {
                it.withFlow(it.flow.finishRunning(StepMark.Failed, "缺少会话信息").withResult(FlowResult(
                    title = "回复没有发出去",
                    message = "页面上没有回复所需的会话信息。重新登录后再试一次。",
                    mark = StepMark.Failed,
                    primary = "去登录",
                    action = FlowAction.Login,
                    secondary = "返回修改",
                    secondaryAction = FlowAction.Edit
                )))
            }
            return
        }
        val fid = Site.parseFid(html).orEmpty()
        val url = SITE + "forum.php?mod=post&action=reply&fid=" + fid + "&tid=" + bound.tid +
            "&extra=&replysubmit=yes&infloat=yes&handlekey=fastpost&inajax=1"
        val fields = listOf(
            "formhash" to formhash,
            "posttime" to (System.currentTimeMillis() / 1000).toString(),
            "wysiwyg" to "0",
            "subject" to "",
            "usesig" to "1",
            "message" to text
        )
        fetcher.post(url, fields.joinToString("&") { (k, v) ->
            java.net.URLEncoder.encode(k, "UTF-8") + "=" + java.net.URLEncoder.encode(v, "UTF-8")
        }) { r ->
            runOnUiThread {
                if (task(id)?.gen != gen) return@runOnUiThread
                r.onSuccess { xml ->
                    acceptSubmit("reply", xml) { ok, detail -> continueReply(id, gen, ok, detail) }
                }.onFailure {
                    dumpText("submit-reply-timeout", it.message.orEmpty())
                    replyNotSent(id, gen, it.message ?: "超时")
                }
            }
        }
    }

    private fun cdataText(xml: String): String {
        ajaxScriptMessage(xml)?.let { return it }
        Regex("<!\\[CDATA\\[(.*?)]]>", setOf(RegexOption.DOT_MATCHES_ALL))
            .find(xml)?.groupValues?.get(1)
            ?.replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.DOT_MATCHES_ALL)), " ")
            ?.replace("<br />", " ")
            ?.replace(Regex("<[^>]+>"), "")
            ?.trim()?.takeIf { it.isNotBlank() }
            ?.let { return it.take(140) }
        // 不是 XML 时，尽量把站点错误原话抠出来
        runCatching {
            val doc = org.jsoup.Jsoup.parse(xml)
            val node = doc.selectFirst(".alert_error, .alert_info, #messagetext, .error, #js_error")
            val text = node?.text()?.trim()
            if (!text.isNullOrBlank()) return text.take(140)
            val title = doc.title()
            if (!title.isNullOrBlank() && title != "This XML file does not appear to have any style information associated with it. The document tree is shown below.") {
                return ("返回：" + title).take(140)
            }
        }
        return "站点没有返回可识别的结果"
    }

    /**
     * 成功回包往往只剩一段脚本：succeedhandle_fastpost(url, message)。
     * 投票不带 handlekey，函数名是 succeedhandle_，下划线后没有名字。
     */
    private fun ajaxScriptMessage(xml: String): String? = Site.ajaxNotice(xml)

    /** 回包里 succeed/error 句柄的样子。空句柄记成「空」，避免和「没找到」混在一起。地址不写进日志。 */
    private fun ajaxHandleNote(xml: String): String {
        val call = Regex("""(succeed|error)handle_(\w*)\(""").find(xml)
            ?: Regex("""(succeed|error)handle_(\w*)\(""").find(
                xml.replace("&#39;", "'").replace("&apos;", "'").replace("&quot;", "\"")
            )
        if (call == null) return "句柄=无"
        val kind = call.groupValues[1]
        val name = call.groupValues[2].ifEmpty { "空" }
        return "句柄=" + kind + ":" + name
    }

    /** 站点返回里出现"请先登录"这类文案，说明 Cookie 已经过期 */
    private fun isLoginExpired(text: String): Boolean {
        val marks = listOf(
            "请先登录", "您需要登录", "请登录后", "登录后才能",
            "登录已失效", "请重新登录", "游客不能", "您还没有登录"
        )
        return marks.any { text.contains(it) }
    }

    /** Cookie 过期：写进对应横幅。没有进行中的回复或评分时，才用登录弹窗。 */
    private fun failNeedLogin(taskId: String? = null, gen: Int? = null) {
        loggedIn = false
        persistLoginState()
        refreshExchangeState()
        Diag.log("login", "提交时发现登录已失效")
        val current = taskId?.let { task(it) }?.takeIf { gen == null || it.gen == gen }
        if (current == null) {
            busy = false
            replyOpen = false
            rateOpen = false
            loginExpiredAsk = true
            return
        }
        patchTask(current.id, current.gen) {
            it.withFlow(it.flow.finishRunning(StepMark.Failed, "登录已失效").withResult(FlowResult(
                title = "需要重新登录",
                message = "站点那边的登录有效期到了。重新登录后可以再发一次。",
                mark = StepMark.Failed,
                primary = "去登录",
                action = FlowAction.Login,
                secondary = "稍后",
                secondaryAction = FlowAction.Dismiss
            )))
        }
    }

    /**
     * 站点 ajax 返回的统一判定。
     * errorhandle_ / alert_error 视为失败，succeedhandle_ 视为成功。
     * 「已经回复过」是站点拒绝再发一条回复，不按成功处理。
     */
    private fun judgeXml(xml: String): Pair<Boolean, String> {
        val clean = cdataText(xml)
        val hasErr = xml.contains("errorhandle_") || xml.contains("alert_error")
        val ok = (!hasErr || xml.contains("succeedhandle_")) &&
            !clean.contains("已经回复过") && !xml.contains("已经回复过")
        return ok to clean
    }

    /**
     * 先判定再决定要不要导出。成功不写入下载目录。
     * 「已经回复过」是已知的拒绝文案，界面和日志里已经有，不再落一份到下载目录。
     */
    private fun acceptSubmit(dumpKind: String, xml: String, onXml: (Boolean, String) -> Unit) {
        val (ok, detail) = judgeXml(xml)
        Diag.log(
            "submit",
            "判定 kind=" + dumpKind + " ok=" + ok + " detail=" + detail +
                " len=" + xml.length + " " + ajaxHandleNote(xml)
        )
        if (!ok && !detail.contains("已经回复过") && !xml.contains("已经回复过")) {
            dumpText("submit-$dumpKind", xml)
        }
        onXml(ok, detail)
    }

    private fun isSuccess(msg: String): Boolean {
        val failed = listOf("失败", "抱歉", "错误", "不能", "无权", "不符", "间隔", "超过", "非法", "请先")
            .any { msg.contains(it) }
        return !failed && (msg.contains("成功") || msg.contains("完成") || msg.contains("感谢") || msg.contains("已发布"))
    }

    /** 评分：先 GET 评分页拿 #rateform，再按用户理由 POST */
    private var ratePid: String?
        get() = threadVm.ratePid
        set(value) { threadVm.ratePid = value }

    private fun openRate(pid: String) {
        val bind = threadBind() ?: run { toast("拿不到帖子 ID"); return }
        if (postTasks.any { it.tid == bind.tid && it.kind == PostTaskKind.Rate }) return
        beginRateLoad(bind, pid)
    }

    private fun beginRateLoad(bind: ComposerBind, pid: String) {
        if (!loggedIn) {
            toast("当前会话没有登录，请先登录再评分")
            openLogin()
            return
        }
        val id = rateTaskId(bind.tid)
        val gen = (task(id)?.gen ?: 0) + 1
        val task = PostTask(
            id = id,
            tid = bind.tid,
            url = bind.url,
            title = bind.title,
            kind = PostTaskKind.Rate,
            pid = pid,
            gen = gen,
            flow = TaskFlow(
                steps = listOf(FlowStep("读取评分项", StepMark.Running, "正在打开评分页")),
                cancelable = true
            )
        )
        val stored = bag(id)
        stored.html = if (showingThread(bind.url)) lastHtml else ""
        stored.rateForm = null
        putTask(task)
        skipRateSave = false
        val urls = listOf(
            SITE + "forum.php?mod=misc&action=rate&tid=" + bind.tid + "&pid=" + pid + "&infloat=yes&handlekey=rate",
            SITE + "forum.php?mod=misc&action=rate&tid=" + bind.tid + "&pid=" + pid,
            SITE + "forum.php?mod=misc&action=rate&tid=" + bind.tid + "&pid=" + pid + "&infloat=yes&handlekey=rate&inajax=1"
        )
        tryRate(id, gen, urls, 0)
    }

    private fun tryRate(id: String, gen: Int, urls: List<String>, index: Int) {
        val current = task(id)?.takeIf { it.gen == gen } ?: return
        prefetchToken++
        if (index >= urls.size) {
            val hash = Site.parseFormhash(bag(id).html.ifBlank { lastHtml })
            val pid = current.pid
            if (pid == null || hash == null) {
                patchTask(id, gen) {
                    it.withFlow(it.flow.finishRunning(StepMark.Failed, "没有读到评分项").withResult(FlowResult(
                        title = "打不开评分",
                        message = if (hash == null) "页面上没有会话信息，重新登录后再试。" else "没有拿到这层楼的评分信息。",
                        mark = StepMark.Failed,
                        primary = if (hash == null) "去登录" else "关闭",
                        action = if (hash == null) FlowAction.Login else FlowAction.Dismiss
                    )))
                }
                return
            }
            val stored = bag(id)
            stored.rateForm = FormDef(
                SITE + "forum.php?mod=misc&action=rate&ratesubmit=yes&infloat=yes&handlekey=rate",
                mutableListOf(
                    "formhash" to hash,
                    "tid" to current.tid,
                    "pid" to pid,
                    "referer" to current.url,
                    "handlekey" to "rate"
                )
            )
            stored.rateReasonName = "reason"
            stored.rateFields = listOf(
                Triple("score3", "血液", "3"),
                Triple("score4", "追随", "1"),
                Triple("score8", "堕落", "1")
            )
            val ready = task(id)?.takeIf { it.gen == gen } ?: return
            presentRateComposer(ready)
            dropTask(id, gen, keepBag = true)
            return
        }
        if (index > 0) {
            patchTask(id, gen) { it.withFlow(it.flow.runningDetail("这一页没有评分表，正在寻找")) }
        }
        fetchPage(urls[index]) { r ->
            runOnUiThread {
                if (task(id)?.gen != gen) return@runOnUiThread
                r.onSuccess { raw ->
                    val html = Site.unwrapCdata(raw)
                    val sels = listOf("#rateform", "form[name=rateform]", "#fwin_rate form", "form[action*=rate]")
                    val form = Site.parseFormAny(html, sels)
                    if (form == null) {
                        tryRate(id, gen, urls, index + 1)
                        return@onSuccess
                    }
                    val stored = bag(id)
                    stored.rateForm = form
                    stored.rateSourceHtml = html
                    stored.rateReasonName = sels.firstNotNullOfOrNull { Site.textareaName(html, it) }
                    stored.rateFields = sels.firstNotNullOfOrNull { s2 ->
                        Site.scoreOptions(html, s2).ifEmpty { null }
                    } ?: emptyList()
                    val ready = task(id)?.takeIf { it.gen == gen } ?: return@onSuccess
                    presentRateComposer(ready)
                    dropTask(id, gen, keepBag = true)
                }.onFailure { tryRate(id, gen, urls, index + 1) }
            }
        }
    }

    /** 评分项读好后立刻打开输入栏，人在不在原帖都一样。 */
    private fun presentRateComposer(task: PostTask): Boolean {
        val stored = taskBags[task.id] ?: return false
        val form = stored.rateForm ?: return false
        rateBind = ComposerBind(task.tid, task.url, task.title, task.pid)
        ratePid = task.pid
        rateFormDef = form
        rateReasonName = stored.rateReasonName
        rateFields = stored.rateFields
        rateSourceHtml = stored.rateSourceHtml
        val pid = task.pid
        if (pid != null && task.body.isNotBlank()) {
            rateDrafts[rateDraftKey(task.tid, pid)] = task.body
        }
        rateOpen = true
        return true
    }

    private fun retryRate(current: PostTask) {
        val stored = taskBags[current.id]
        if (stored?.rateForm == null) {
            val pid = current.pid ?: return
            dropTask(current.id)
            beginRateLoad(ComposerBind(current.tid, current.url, current.title, pid), pid)
            return
        }
        rateBind = ComposerBind(current.tid, current.url, current.title, current.pid)
        ratePid = current.pid
        rateFormDef = stored.rateForm
        rateReasonName = stored.rateReasonName
        rateFields = stored.rateFields
        rateSourceHtml = stored.rateSourceHtml
        sendRate(current.body)
    }

    private fun sendRate(reason: String) {
        val bind = rateBind ?: return
        val id = rateTaskId(bind.tid)
        val stored = taskBags[id]
        val form = stored?.rateForm ?: rateFormDef ?: return
        val fields = stored?.rateFields ?: rateFields
        val reasonName = stored?.rateReasonName ?: rateReasonName
        reasonName?.let { form.set(it, reason) }
        for ((name, opts) in fields.groupBy { it.first }) {
            val best = opts
                .filter { it.third.isNotBlank() && it.third != "0" }
                .maxByOrNull { it.third.toIntOrNull() ?: Int.MIN_VALUE }
            if (best != null) form.set(name, best.third)
        }
        if (form.action.contains("action=rate") && !form.action.contains("ratesubmit=yes")) {
            form.action = form.action + (if (form.action.contains("?")) "&" else "?") + "ratesubmit=yes"
        }
        val gen = (task(id)?.gen ?: 0) + 1
        val posted = PostTask(
            id = id,
            tid = bind.tid,
            url = bind.url,
            title = bind.title,
            kind = PostTaskKind.Rate,
            pid = bind.pid,
            body = reason,
            gen = gen,
            flow = TaskFlow(listOf(
                FlowStep("提交评分", StepMark.Running, "正在把分数送到站点"),
                FlowStep("刷新帖子", StepMark.Pending, "记下之后再打开帖子，确认分数已经写上")
            ))
        )
        if (stored != null) {
            stored.rateForm = form
            rateSourceHtml = stored.rateSourceHtml
        }
        val pid = bind.pid
        if (pid != null) rateDrafts[rateDraftKey(bind.tid, pid)] = reason
        putTask(posted)
        rateOpen = false
        submit(
            form,
            pageFirst = false,
            dumpKind = "rate",
            onFallback = { _ ->
                patchTask(id, gen) { it.withFlow(it.flow.runningDetail("站点没有及时响应，正在再试一次")) }
            },
            onXml = { ok, detail ->
                if (task(id)?.gen != gen) return@submit
                if (!ok && isLoginExpired(detail)) {
                    failNeedLogin(id, gen)
                    return@submit
                }
                if (!ok) {
                    patchTask(id, gen) {
                        it.withFlow(it.flow.finishRunning(StepMark.Failed, detail.ifBlank { "站点没有收下" })
                            .withResult(FlowResult(
                                title = "评分没有记下",
                                message = detail.ifBlank { "站点拒绝了这次评分。" },
                                mark = StepMark.Failed,
                                primary = "返回修改",
                                action = FlowAction.Edit
                            )))
                    }
                    return@submit
                }
                patchTask(id, gen) {
                    it.withFlow(it.flow.finishRunning(StepMark.Done, "站点已收下").startNext("正在重新打开帖子"))
                }
                fetchThreadHtml(bind.url) { html ->
                    if (task(id)?.gen != gen) return@fetchThreadHtml
                    succeedTask(id, gen, if (!html.isNullOrBlank() && looksLikeThread(html)) "评分成功" else "评分已提交")
                }
            },
            onFailed = { message ->
                patchTask(id, gen) {
                    it.withFlow(it.flow.finishRunning(StepMark.Failed, "没有送到站点").withResult(FlowResult(
                        title = "评分没有发出去",
                        message = "提交中断：" + message.ifBlank { "超时" } + "。可以再试一次。",
                        mark = StepMark.Failed,
                        primary = "重试",
                        action = FlowAction.RetryRate,
                        secondary = "返回修改",
                        secondaryAction = FlowAction.Edit
                    )))
                }
            }
        )
    }

    /**
     * 把表单交给隐藏 WebView。
     * 回复、评分、编辑都先直接 POST。
     * POST 失败后：当前页能页内提交就换页内提交；否则再 POST 一次。
     * 页内提交自己不会改回 POST，避免失败后又绕回同一种方式。
     * 第一次没送出去时，由调用方另开「再提交一次」。
     */
    private fun submit(
        form: FormDef,
        pageFirst: Boolean,
        dumpKind: String,
        onFallback: (switched: Boolean) -> Unit,
        onXml: (ok: Boolean, detail: String) -> Unit,
        onFailed: (String) -> Unit
    ) {
        prefetchToken++
        val raw = form.action
        val url = (if (raw.startsWith("http")) raw else SITE + raw) +
            (if (raw.contains("?")) "&" else "?") + "inajax=1"
        val body = form.body()
        fun take(xml: String) {
            acceptSubmit(dumpKind, xml, onXml)
        }
        fun giveUp(message: String) {
            Diag.log("submit", "提交放弃 kind=" + dumpKind + " " + message)
            fetcher.snapshotHtml { snap -> runOnUiThread { dumpText("submit-timeout", snap) } }
            onFailed(message.ifBlank { "超时" })
        }
        fun retryPost(after: String) {
            Diag.log("submit", after + "，再 POST 一次")
            onFallback(false)
            fetcher.post(url, body) { r2 ->
                runOnUiThread {
                    r2.onSuccess { take(it) }.onFailure { giveUp(it.message ?: "超时") }
                }
            }
        }
        if (pageFirst) {
            fetcher.submitOnPage(url, body) { r ->
                runOnUiThread {
                    r.onSuccess { take(it) }.onFailure {
                        Diag.log("submit", "页内提交失败 kind=" + dumpKind + " err=" + it.message + "，改用直接 POST")
                        onFallback(true)
                        fetcher.post(url, body) { r2 ->
                            runOnUiThread {
                                r2.onSuccess { take(it) }.onFailure { giveUp(it.message ?: "超时") }
                            }
                        }
                    }
                }
            }
        } else {
            fetcher.post(url, body) { r ->
                runOnUiThread {
                    r.onSuccess { take(it) }.onFailure {
                        if (dumpKind == "rate") rateSourceHtml?.let { html -> dumpText("rate-form", html) }
                        if (fetcher.canSubmitOnPage()) {
                            Diag.log(
                                "submit",
                                "直接 POST 失败 kind=" + dumpKind + " err=" + it.message + "，改用页内提交"
                            )
                            onFallback(true)
                            fetcher.submitOnPage(url, body) { r2 ->
                                runOnUiThread {
                                    r2.onSuccess { take(it) }.onFailure { giveUp(it.message ?: "超时") }
                                }
                            }
                        } else {
                            retryPost("直接 POST 失败 kind=" + dumpKind + " err=" + it.message + "，当前页不能页内提交")
                        }
                    }
                }
            }
        }
    }

    /** 附件：已下载的直接打开；付费的先走购买表单；免费的直接下载 */
    private fun openAttach(at: AttachItem) {
        if (!loggedIn) {
            toast("未登录不能下载附件，请先登录")
            return
        }
        val tid = threadTid()?.toLongOrNull() ?: 0L
        val done = if (tid > 0L) AttachmentStore.find(this, tid, at.name) else null
        if (done != null) {
            openAttachment(done)
            return
        }
        val key = attachKey(tid, at.name)
        val st = attachLoads[key]
        if (st != null && !st.failed && st.progress < 1f) return
        proceedAttach(at)
    }

    /** 真正去取购买页 / 下载。需要付费或权限的会先弹窗，免费的直接开始 */
    private fun proceedAttach(at: AttachItem) {
        val tid = threadTid()?.toLongOrNull() ?: 0L
        val threadTitle = threadPage?.subject.orEmpty().ifBlank { (routes.top as? AppRoute.Thread)?.title.orEmpty() }
        val threadUrl = (routes.top as? AppRoute.Thread)?.url.orEmpty()
        if (!at.url.contains("action=attachpay")) {
            // 免费附件 / 已经付过费：站点直接给下载地址，不需要确认
            downloadAttach(attachmentUrl(at.url), at.name, tid, threadTitle, threadUrl)
            return
        }
        // 需要付费或权限：先把购买窗口取回来，确认后才提交 / 下载
        attachPayAt = at
        attachPayName = at.name
        toast("正在检查附件…")
        // 用 HttpURLConnection 直接 GET 购买页：不再排隐藏 WebView 的队，避免整页重载/超时
        Thread {
            val r = runCatching { httpGet(at.url) }
            runOnUiThread {
                r.onSuccess { html ->
                    val pay = Site.parseAttachPay(html, at.url)
                    if (pay == null) {
                        // 站点已经明说「已购买过，无需重复购买」：直接开始下载，别再弹确认或跳网页
                        if (Site.alreadyPurchased(html)) {
                            val aid = Regex("""aid=(\d+)""").find(at.url)?.groupValues?.get(1).orEmpty()
                            val dl = Site.attachmentDownloadUrl(html, at.url)
                                ?: (if (aid.isNotBlank() && lastHtml.isNotBlank())
                                    Site.attachmentDownloadUrlForAid(lastHtml, SITE, aid) else null)
                            attachPayAt = null
                            attachPayName = ""
                            if (dl == null) {
                                toast("没有获取到附件下载地址，请稍后重试")
                                Diag.log("attach", "already purchased but no url tid=" + tid + " name=" + at.name)
                                return@runOnUiThread
                            }
                            Diag.log("attach", "already purchased, direct download tid=" + tid + " name=" + at.name)
                            toast("已购买过，开始下载")
                            downloadAttach(dl, at.name, tid, threadTitle, threadUrl)
                            return@runOnUiThread
                        }
                        // 取不到表单：多半是权限不足 / 金币不足 / 已购买但站点直接拒绝，先看站点怎么说
                        val notice = Site.attachPayNotice(html)
                        if (notice != null) {
                            toast("无法下载：" + notice)
                            Diag.log("attach", "pay notice tid=" + tid + " name=" + at.name + " msg=" + notice)
                            return@runOnUiThread
                        }
                        // 只有权限要求、没有可购买的表单：先让用户确认，再按已满足权限试下载
                        attachConfirm = at
                    } else {
                        // 购买前先比一下余额，不足就直接说清楚，不要等提交后超时
                        val price = pay.price.filter { it.isDigit() }.toLongOrNull()
                        val balance = pay.balance.filter { it.isDigit() }.toLongOrNull()
                        if (price != null && balance != null && balance < price) {
                            toast("金币不足：需要 " + price + "，当前余额 " + balance)
                            Diag.log("attach", "pay short tid=" + tid + " price=" + price + " balance=" + balance)
                            return@runOnUiThread
                        }
                        attachPayInfo = pay.copy(fileName = pay.fileName.ifBlank { at.name })
                    }
                }.onFailure {
                    toast("购买页加载失败，改用浏览器打开")
                    openExternal(at.url)
                }
            }
        }.start()
    }

    /** 从「已购买/开始下载」页里抠出站点给的下载地址（带签名 aid），抠不到就返回 null 走数字 aid */
    private fun extractAttachDownload(html: String, base: String): String? {
        val m = Regex("""[^"'\s<>]*mod=attachment[^"'\s<>]*""").find(html) ?: return null
        val raw = m.value.replace("&amp;", "&")
        return runCatching { URL(URL(base), raw).toString() }.getOrNull()
    }

    /** 带登录 Cookie 的 GET，供附件购买、回复核对等不占用隐藏 WebView 的请求 */
    private fun httpGet(url: String, tag: String = "http"): String {
        val conn = (URL(preferHttps(url)).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 20000
            readTimeout = 25000
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            )
            setRequestProperty("Referer", SITE)
            CookieManager.getInstance().getCookie(SITE)?.takeIf { it.isNotBlank() }
                ?.let { setRequestProperty("Cookie", it) }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val html = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        Diag.log(tag, "GET code=" + code + " len=" + html.length + " url=" + url)
        if (code !in 200..299) throw java.io.IOException("HTTP " + code)
        if (html.isBlank()) throw java.io.IOException("空页面")
        return html
    }

    /** 权限/金币附件的信息确认：用户点确认后才真的去下载 */
    private fun confirmAttachDownload() {
        val at = attachConfirm ?: return
        attachConfirm = null
        val tid = threadTid()?.toLongOrNull() ?: 0L
        val title = threadPage?.subject.orEmpty().ifBlank { (routes.top as? AppRoute.Thread)?.title.orEmpty() }
        val threadUrl = (routes.top as? AppRoute.Thread)?.url.orEmpty()
        downloadAttach(attachmentUrl(at.url), at.name, tid, title, threadUrl)
    }

    /** 确认购买：直接 POST attachpay 表单（不再走 file:// 表单页，那条路会一直超时） */
    private fun confirmAttachBuy() {
        val pay = attachPayInfo ?: return
        if (attachPayBusy) return
        attachPayBusy = true
        val threadUrl = (routes.top as? AppRoute.Thread)?.url.orEmpty().ifBlank { SITE }
        val srcAt = attachPayAt
        val tid = pay.tid.toLongOrNull() ?: threadTid()?.toLongOrNull() ?: 0L
        val title = threadPage?.subject.orEmpty().ifBlank { (routes.top as? AppRoute.Thread)?.title.orEmpty() }
        val pageUrl = (routes.top as? AppRoute.Thread)?.url.orEmpty()
        Thread {
            var ok = false
            var already = false
            var msg: String? = null
            var detail = ""
            var dlOverride: String? = null
            runCatching {
                val fields = listOf(
                    "formhash" to pay.formhash,
                    "referer" to pay.referer.ifBlank { threadUrl },
                    "aid" to pay.aid,
                    "paysubmit" to "true"
                )
                val body = fields.joinToString("&") { (k, v) ->
                    java.net.URLEncoder.encode(k, "UTF-8") + "=" +
                        java.net.URLEncoder.encode(v, "UTF-8")
                }
                val conn = (URL(preferHttps(pay.action)).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    instanceFollowRedirects = false
                    connectTimeout = 20000
                    readTimeout = 30000
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    setRequestProperty("Referer", threadUrl)
                    setRequestProperty("Origin", SITE.trimEnd('/'))
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                    )
                    CookieManager.getInstance().getCookie(SITE)?.takeIf { it.isNotBlank() }
                        ?.let { setRequestProperty("Cookie", it) }
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val loc = conn.getHeaderField("Location")
                if (code in 300..399) {
                    detail = "HTTP $code -> " + loc.orEmpty()
                    val abs = runCatching { URL(URL(pay.action), loc ?: "").toString() }.getOrDefault("")
                    ok = abs.contains("mod=attachment") || abs.contains("attachpay")
                    if (!ok) msg = "站点返回了意外的跳转"
                } else {
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val html = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    detail = "HTTP $code " + html.take(200).replace("\n", " ")
                    val plain = html.replace(Regex("<[^>]*>"), " ")
                    val challenge = plain.contains("Just a moment") || plain.contains("请稍候") ||
                        plain.contains("challenges.cloudflare.com") || plain.contains("cf_chl")
                    // 站点对「已经买过」的附件会回一句：您已购买过此附件，无需重复购买，现在将开始附件下载。
                    // 这不是失败，直接走下载，绝不再退到 WebView 购买页。
                    already = plain.contains("已购买") || plain.contains("无需重复购买") ||
                        plain.contains("开始附件下载")
                    val bad = plain.contains("参数错误") ||
                        plain.contains("余额不足") || plain.contains("权限不足") ||
                        plain.contains("不能购买") || plain.contains("无法购买")
                    ok = !challenge && (already || (!bad &&
                        (plain.contains("购买成功") || plain.contains("成功"))))
                    if (already) dlOverride = extractAttachDownload(html, pay.action)
                    if (!ok) {
                        msg = Site.attachPayNotice(html)
                            ?: if (challenge) "站点验证未通过" else if (code !in 200..299) "HTTP $code" else null
                    }
                }
            }.onFailure {
                msg = when (it) {
                    is java.net.SocketTimeoutException -> "站点响应超时，请稍后重试"
                    is java.net.UnknownHostException -> "网络不可用"
                    else -> it.message ?: it.javaClass.simpleName
                }
            }

            if (ok) {
                // 买成功后立刻关窗，不再让用户盯着购买窗口等取链
                val dlName = pay.fileName.ifBlank { attachPayName }
                runOnUiThread {
                    attachPayBusy = false
                    attachPayInfo = null
                    attachPayAt = null
                    attachPayName = ""
                    toast(if (already) "已购买过，正在获取附件…" else "购买成功，正在获取附件…")
                    Diag.log(
                        "attach",
                        "http buy aid=" + pay.aid + " ok=true already=" + already +
                            " dl=" + dlOverride.orEmpty() + " detail=" + detail
                    )
                }
                // 回包经常不带下载链；先站内找，再等几秒重取购买页（站点购买状态有时要过一会儿才反映出来）
                var dl = dlOverride ?: findSignedAttachUrl(pay, threadUrl)
                if (dl == null) dl = retrySignedAttachUrl(pay, threadUrl)
                val fixed = dl
                runOnUiThread {
                    if (fixed != null) {
                        downloadAttach(fixed, dlName, tid, title, pageUrl)
                    } else {
                        Diag.log("attach", "buy ok but still no download url aid=" + pay.aid)
                        toast("购买成功，附件地址还在生成，请再点一次该附件")
                    }
                }
            } else {
                runOnUiThread {
                    attachPayBusy = false
                    Diag.log(
                        "attach",
                        "http buy aid=" + pay.aid + " ok=false already=" + already +
                            " dl=" + dlOverride.orEmpty() + " detail=" + detail
                    )
                    toast("购买失败：" + (msg ?: "站点拒绝了这次购买"))
                    // 自动支付没成：退回可见的购买页，用户自己点一次也能完成
                    srcAt?.let { openAttachInWeb(it) }
                }
            }
        }.start()
    }

    /**
     * 购买成功后站点偶尔要等一会儿才把附件状态改成「已购买」。
     * 这里隔几秒重取购买页，直到拿到签名下载链；全程后台，不重新弹购买窗。
     */
    private fun retrySignedAttachUrl(pay: AttachPay, threadUrl: String): String? {
        val url = SITE + "forum.php?mod=misc&action=attachpay&aid=" +
            java.net.URLEncoder.encode(pay.aid, "UTF-8") + "&tid=" +
            java.net.URLEncoder.encode(pay.tid, "UTF-8")
        val waits = listOf(0L, 700L, 1800L, 4000L)
        for (wait in waits) {
            if (wait > 0) runCatching { Thread.sleep(wait) }
            val html = runCatching { httpGet(url) }.getOrNull() ?: continue
            Site.attachmentDownloadUrlForAid(html, SITE, pay.aid)?.let { return it }
            if (Site.alreadyPurchased(html)) {
                Site.attachmentDownloadUrl(html, url)?.let { return it }
            }
        }
        if (threadUrl.isNotBlank()) {
            runCatching { httpGet(threadUrl) }.getOrNull()?.let { page ->
                Site.attachmentDownloadUrlForAid(page, SITE, pay.aid)?.let { return it }
            }
        }
        return null
    }

    /**
     * 站点购买成功后，用当前帖子页 / 购买页重新找带签名的附件下载链。
     * 找不到再重新取一次帖子页；都找不到就返回 null，由调用方提示，不再退回数字 aid。
     */
    private fun findSignedAttachUrl(pay: AttachPay, threadUrl: String): String? {
        val tid = pay.tid
        val pages = ArrayList<String>()
        val curThread = routes.top as? AppRoute.Thread
        if (lastHtml.isNotBlank() && curThread != null &&
            tidOf(curThread.url).orEmpty() == tid
        ) pages.add(lastHtml)
        runCatching {
            val aid = java.net.URLEncoder.encode(pay.aid, "UTF-8")
            val t = java.net.URLEncoder.encode(tid, "UTF-8")
            httpGet(SITE + "forum.php?mod=misc&action=attachpay&aid=" + aid + "&tid=" + t)
        }.getOrNull()?.let { pages.add(it) }
        for (page in pages) {
            Site.attachmentDownloadUrlForAid(page, SITE, pay.aid)?.let { return it }
        }
        if (threadUrl.isNotBlank()) {
            runCatching { httpGet(threadUrl) }.getOrNull()?.let { page ->
                Site.attachmentDownloadUrlForAid(page, SITE, pay.aid)?.let { return it }
            }
        }
        return null
    }

    private fun closeAttachBuy() {
        attachPayInfo = null
        attachPayAt = null
        attachPayName = ""
    }

    /** 内置下载：落到 filesDir/attachments/<tid>/，带 Cookie，边下边推进度 */
    private fun downloadAttach(url: String, name: String, tid: Long, title: String, threadUrl: String) {
        val key = attachKey(tid, name)
        synchronized(attachLoads) {
            val st = attachLoads[key]
            if (st != null && st.progress < 1f && !st.failed) return
        }
        attachLoads = attachLoads + (key to AttachLoad(0f, false, false))
        Diag.log("attach", "download start tid=" + tid + " name=" + name + " url=" + url)
        Thread {
            var dest: File? = null
            var failure: String? = null
            runCatching {
                val safe = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().take(120)
                    .ifBlank { "attachment" }
                val dir = AttachmentStore.dirFor(this, tid)
                val tmp = File(dir, "$safe.part")
                val out = File(dir, safe)
                var current = URL(preferHttps(url))
                var finished = false
                var hops = 0
                while (!finished && hops < 6) {
                    hops++
                    val conn = (current.openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 20000
                        readTimeout = 45000
                        setRequestProperty("Referer", SITE)
                        setRequestProperty(
                            "User-Agent",
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                                "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                        )
                        CookieManager.getInstance().getCookie(SITE)?.takeIf { it.isNotBlank() }
                            ?.let { setRequestProperty("Cookie", it) }
                    }
                    val code = conn.responseCode
                    if (code in 300..399) {
                        val loc = conn.getHeaderField("Location") ?: throw java.io.IOException("跳转地址缺失")
                        current = URL(current, loc)
                        continue
                    }
                    if (code !in 200..299) throw java.io.IOException("HTTP $code")
                    val ctype = conn.contentType.orEmpty()
                    // 附件下载不能以扩展名放宽：.txt 也必须拒绝 text/html，
                    // 否则「提示信息」网页会被当成 txt 附件存下来
                    if (ctype.contains("text/html", true)) {
                        throw java.io.IOException("拿到的是网页而不是文件，下载地址可能已失效")
                    }
                    val total = conn.contentLengthLong
                    conn.inputStream.use { input ->
                        FileOutputStream(tmp).use { fos ->
                            val buf = ByteArray(8192)
                            var read = 0L
                            var lastRpt = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                fos.write(buf, 0, n)
                                read += n
                                if (total > 0 && System.currentTimeMillis() - lastRpt > 180) {
                                    lastRpt = System.currentTimeMillis()
                                    val p = (read.toFloat() / total).coerceIn(0f, 0.99f)
                                    runOnUiThread { attachLoads = attachLoads + (key to AttachLoad(p, false, false)) }
                                }
                            }
                        }
                    }
                    if (out.exists()) out.delete()
                    // 双保险：有些错误页的 Content-Type 不规范，再看一眼前 512 字节
                    val head = ByteArray(512)
                    val hn = runCatching { java.io.FileInputStream(tmp).use { it.read(head) } }.getOrDefault(0)
                    val headText = if (hn > 0) String(head, 0, hn, Charsets.UTF_8)
                        .trimStart('\uFEFF', ' ', '\n', '\r', '\t').lowercase() else ""
                    if (headText.startsWith("<!doctype html") || headText.startsWith("<html")) {
                        tmp.delete()
                        throw java.io.IOException("站点返回的是网页而不是附件")
                    }
                    if (!tmp.renameTo(out)) {
                        tmp.copyTo(out, overwrite = true)
                        tmp.delete()
                    }
                    dest = out
                    finished = true
                }
                if (dest == null) throw java.io.IOException("未拿到文件")
            }.onFailure { failure = it.message ?: it.javaClass.simpleName }

            val file = dest
            if (file != null && file.exists() && file.length() > 0) {
                runOnUiThread {
                    val entry = AttachmentStore.add(this, tid, title, threadUrl, name, file)
                    attachments = AttachmentStore.load(this)
                    attachLoads = attachLoads + (key to AttachLoad(1f, true, false))
                    if (AttachmentStore.kindOf(name) == "txt") {
                        val text = runCatching { AttachmentStore.readText(file) }.getOrNull()
                        if (text != null) attachTexts = attachTexts + (key to text)
                    }
                    val onThisThread = (routes.top as? AppRoute.Thread)?.url == threadUrl
                    if (onThisThread) attachFocus = key
                    toast(if (AttachmentStore.kindOf(name) == "txt") "下载完成，已读取正文" else "下载完成：" + name)
                    Diag.log("attach", "download ok tid=" + tid + " name=" + name + " size=" + entry.size)
                }
            } else {
                runOnUiThread {
                    attachLoads = attachLoads + (key to AttachLoad(0f, false, true))
                    toast("附件下载失败：" + (failure ?: "未知错误"))
                    Diag.log("attach", "download fail tid=" + tid + " name=" + name + " err=" + failure)
                }
            }
        }.start()
    }

    /** 列表/详情点已下载的附件：txt 进文本窗口，其他交给系统应用 */
    private fun openAttachment(e: AttachmentStore.Entry) {
        if (!e.exists) {
            toast("文件已不存在，可能被清理掉了")
            attachments = AttachmentStore.load(this)
            return
        }
        if (AttachmentStore.kindOf(e.name) == "txt") {
            val text = runCatching { AttachmentStore.readText(e.file) }.getOrElse {
                toast("读取失败：" + (it.message ?: "无法解码"))
                return
            }
            fileTextTitle = e.name
            fileTextBody = text
            fileTextOpen = true
        } else openAttachmentExternally(e)
    }

    private fun openAttachmentExternally(e: AttachmentStore.Entry) {
        runCatching {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this, packageName + ".fileprovider", e.file
            )
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, AttachmentStore.mimeOf(e.name))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(intent)
        }.onFailure {
            toast("没有能打开这个文件的应用")
        }
    }

    private fun showAttachmentText(title: String, text: String) {
        fileTextTitle = title
        fileTextBody = text
        fileTextOpen = true
    }

    private fun copyText(text: String) {
        runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("附件正文", text))
            toast("已复制全文")
        }.onFailure { toast("复制失败") }
    }

    /** 详情页需要内联展示 txt 时按需读一次，读到的放缓存 */
    private fun ensureAttachText(key: String) {
        if (attachTexts.containsKey(key)) return
        val sep = key.lastIndexOf('|')
        if (sep < 0) return
        val tid = key.substring(0, sep).toLongOrNull() ?: return
        val name = key.substring(sep + 1)
        Thread {
            val e = AttachmentStore.find(this, tid, name) ?: return@Thread
            val text = runCatching { AttachmentStore.readText(e.file) }.getOrNull() ?: return@Thread
            runOnUiThread { attachTexts = attachTexts + (key to text) }
        }.start()
    }

    private fun openAttachManager() {
        attachments = AttachmentStore.load(this)
        if (routes.top is AppRoute.Attachments) return
        routes.push(AppRoute.Attachments)
    }

    /** 附件卡链接里带 aid，拼出真正下载地址 */
    private fun attachmentUrl(url: String): String {
        val aid = Regex("aid=(\\d+)").find(url)?.groupValues?.get(1)
        return if (aid != null) SITE + "forum.php?mod=attachment&aid=" + aid else url
    }

    /** 购买页兜底：应用内网页完成购买 */
    private fun openAttachInWeb(at: AttachItem) {
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: android.webkit.WebResourceRequest): Boolean {
                val u = r.url.toString()
                if (u.contains("mod=attachment")) {
                    downloadAttach(
                        u,
                        at.name,
                        threadTid()?.toLongOrNull() ?: 0L,
                        threadPage?.subject.orEmpty().ifBlank { (routes.top as? AppRoute.Thread)?.title.orEmpty() },
                        (routes.top as? AppRoute.Thread)?.url.orEmpty()
                    )
                    return true
                }
                return false
            }
        }
        web.loadUrl(at.url)
        val dialog = Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar)
        val container = FrameLayout(this)
        container.addView(web, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dialog.setContentView(container)
        dialog.setOnDismissListener {
            runCatching {
                (web.parent as? ViewGroup)?.removeView(web)
                web.destroy()
            }
            reload()
        }
        dialog.show()
    }

    private fun startDownload(url: String, name: String) {
        runCatching {
            val cookie = CookieManager.getInstance().getCookie(url).orEmpty()
            val req = DownloadManager.Request(Uri.parse(url)).apply {
                if (cookie.isNotEmpty()) addRequestHeader("Cookie", cookie)
                addRequestHeader("Referer", SITE)
                setTitle(name)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    name.ifBlank { "gamemale_attachment" }
                )
            }
            (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
            toast("开始下载：" + name)
        }.onFailure {
            toast("下载失败，改用浏览器打开")
            openExternal(url)
        }
    }

    private fun openExternal(url: String) {
        if (Site.isGroupJoinUrl(url)) {
            joinGroup(url)
            return
        }
        val profileUid = profileUidFromText(url)
        if (profileUid != null) {
            Diag.log("nav", "in-app profile uid=" + profileUid + " url=" + url)
            openProfile(profileUid, "")
            return
        }
        val find = Site.findPostTarget(url)
        if (find != null) {
            Diag.log("nav", "in-app findpost tid=" + find.tid + " pid=" + find.pid + " url=" + url)
            openFindPost(url, find)
            return
        }
        val thread = threadUrlFromText(url)
        if (thread != null) {
            Diag.log("nav", "in-app link " + url)
            openThreadUrl(thread, "帖子")
            return
        }
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    /** 在应用内提交加入群组，不再跳到外部浏览器。 */
    private fun joinGroup(rawUrl: String) {
        if (!loggedIn) {
            toast("请先登录后再加入群组")
            openLogin()
            return
        }
        if (busy) return
        val url = if (rawUrl.contains("mobile=")) rawUrl else rawUrl + (if (rawUrl.contains("?")) "&" else "?") + "mobile=no"
        val referer = (routes.top as? AppRoute.Forum)?.url ?: SITE
        busy = true
        Diag.log("group", "join " + url)
        HttpFetch.get(url, referer) { r ->
            runOnUiThread {
                r.onSuccess { html ->
                    val form = Site.parseGroupJoinForm(html)
                    if (form != null) {
                        submitGroupJoin(form, referer)
                    } else {
                        finishGroupJoin(html)
                    }
                }.onFailure {
                    busy = false
                    toast(it.message ?: "加入群组失败")
                }
            }
        }
    }

    private fun submitGroupJoin(form: FormDef, referer: String) {
        form.set("joinsubmit", "true")
        HttpFetch.postForm(form.action, form.body(), referer) { r ->
            runOnUiThread {
                r.onSuccess { finishGroupJoin(it) }
                    .onFailure {
                        busy = false
                        toast(it.message ?: "加入群组失败")
                    }
            }
        }
    }

    private fun finishGroupJoin(html: String) {
        val msg = Site.groupJoinMessage(html).ifBlank { "加入群组失败" }
        Diag.log("group", "join result " + msg)
        val top = routes.top as? AppRoute.Forum
        if (top == null || !(msg.contains("成功") || msg.contains("已经") || msg.contains("加入该群组"))) {
            busy = false
            toast(msg)
            return
        }
        // 审核群组的加入结果页也会写「成功加入」，要以群组首页的待审核提示为准。
        val homeUrl = Site.groupHomeUrl(top.url) ?: top.url
        HttpFetch.get(homeUrl, homeUrl) { r ->
            runOnUiThread {
                busy = false
                val home = r.getOrNull().orEmpty()
                val pending = Site.groupPendingJoinText(home)
                val shown = pending.ifBlank { msg }
                toast(shown)
                Diag.log("group", "join status " + shown)
                load(top.url, fresh = true)
            }
        }
    }

    /** 目录表里的 findpost：同帖滚到对应楼，跨帖先打开再定位；楼层不在当前页就再抓跳转页。 */
    private fun openFindPost(raw: String, target: FindPostTarget) {
        pendingFindTid = target.tid
        pendingFindPid = target.pid
        pendingFindPostUrl = raw
        val top = routes.top as? AppRoute.Thread
        if (top != null && tidOf(top.url) == target.tid) {
            val page = threadPage
            if (page != null) maybeFocusFindPost(page)
            return
        }
        openThreadUrl(SITE + "thread-" + target.tid + "-1-1.html", "帖子")
    }

    private fun maybeFocusFindPost(page: ThreadPage) {
        val pid = pendingFindPid ?: return
        val tid = pendingFindTid ?: return
        val top = routes.top as? AppRoute.Thread ?: return
        if (tidOf(top.url) != tid) return
        if (page.posts.any { it.pid == pid }) {
            postFocus = pid
            pendingFindPid = null
            pendingFindTid = null
            pendingFindPostUrl = null
            return
        }
        val raw = pendingFindPostUrl ?: return
        if (findPostLoading) return
        findPostLoading = true
        fetchPage(raw, fresh = true) { r ->
            runOnUiThread {
                findPostLoading = false
                val html = r.getOrNull()
                if (html.isNullOrBlank() || !looksLikeThread(html)) {
                    pendingFindPid = null
                    pendingFindTid = null
                    pendingFindPostUrl = null
                    return@runOnUiThread
                }
                bgParse({ Site.parseThread(html) }) { parsed ->
                    val tp = parsed.getOrNull()
                    val wantPid = pendingFindPid
                    val wantTid = pendingFindTid
                    if (tp == null || wantPid == null || wantTid == null) return@bgParse
                    val now = routes.top as? AppRoute.Thread ?: return@bgParse
                    if (tidOf(now.url) != wantTid) return@bgParse
                    if (tp.posts.none { it.pid == wantPid }) {
                        pendingFindPid = null
                        pendingFindTid = null
                        pendingFindPostUrl = null
                        return@bgParse
                    }
                    val pageUrl = SITE + "thread-" + wantTid + "-" + tp.pageNo.coerceAtLeast(1) + "-1.html"
                    if (pageKey(now.url) != pageKey(pageUrl)) {
                        routes.replaceTop(AppRoute.Thread(pageUrl, tp.subject.takeIf(HistoryTitle::usable) ?: now.title), NavArrival.InPlace)
                    }
                    lastHtml = html
                    showThread(pageUrl, tp)
                }
            }
        }
    }

    /**
     * 验证页 / 登录页共用的 WebViewClient。
     * onRenderProcessGone 必须返回 true，否则 WebView 渲染进程被系统回收时整个应用会被一起带崩——
     * 真机上「打开站点验证后几秒就重启」正是这条路径，日志里也不会留下 Java 堆栈。
     */
    private fun webClient(tag: String): WebViewClient = object : WebViewClient() {
        override fun onRenderProcessGone(
            view: WebView?,
            detail: android.webkit.RenderProcessGoneDetail?
        ): Boolean {
            Diag.log(tag, "渲染进程退出 didCrash=" + (detail?.didCrash() ?: false))
            if (view != null) {
                runCatching { (view.parent as? ViewGroup)?.removeView(view) }
                runCatching { view.destroy() }
            }
            if (tag == "verify") {
                handler.removeCallbacks(verifyPoller)
                verifyWeb = null
                verifyTarget = null
                verifyPage = false
            }
            toast("网页渲染进程被系统回收，已退回应用")
            return true
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            Diag.log(tag, "page finished " + url)
        }
    }

    private fun currentAuthToken(): String? =
        Accounts.authToken(CookieManager.getInstance().getCookie(SITE))
            ?: Accounts.authToken(CookieManager.getInstance().getCookie(SITE + "/"))

    fun openLogin() {
        fetcher.parkForLogin()
        loginSession.open()
    }

    /**
     * Discuz 的登录 Cookie 前缀不固定（cdb_auth / xxx_auth 都有可能），
     * 所以不写死名字：任何以 auth 结尾的 Cookie 有有效值就算登录；
     * 同时用页面 DOM 里有没有 action=logout 作为硬判据。
     */
    private fun hasLoginCookie(): Boolean = currentAuthToken() != null


    /** 收起登录页、退回可刷新的页面并补齐账号信息。 */
    private fun completeLogin() {
        if (!loginPage) return
        accountsOpen = false
        addMode = false
        fetcher.resumeAfterLogin()
        loginSession.finish { html ->
            if (html.isNotBlank() && Site.isLoggedIn(html)) refreshLogin(html)
        }
        val captured = Accounts.capture()
        pendingCookie = captured.takeIf { Accounts.hasAuth(it) }
        if (pendingCookie != null) {
            loggedIn = true
            persistLoginState()
        }
        homeWarmed = false
        homeAlt = false
        forumCache.clear()
        gameFirstSwitchPending = true
        while (routes.top is AppRoute.Settings ||
            routes.top == AppRoute.Attachments ||
            routes.top == AppRoute.Search
        ) {
            if (routes.pop() == null) break
        }
        Diag.log("login", "登录完成，回页面刷新 top=" + routes.top)
        when (routes.top) {
            AppRoute.Home -> {
                when (homeTab) {
                    EXPLORE_TAB -> loadExplore(fresh = true)
                    FOLLOW_TAB -> load(homeBoardUrl(), fresh = true)
                    else -> {
                        homeTab = FOLLOW_TAB
                        requestHomeTab(FOLLOW_TAB)
                        load(homeBoardUrl(), fresh = true)
                    }
                }
            }
            is AppRoute.Forum -> load((routes.top as AppRoute.Forum).url, fresh = true)
            is AppRoute.Thread -> reload()
            is AppRoute.Blog -> loadBlog((routes.top as AppRoute.Blog).url, force = true)
            else -> load(animeUrl, fresh = true)
        }
        probeLoginProfile(force = true)
    }

    fun openAccounts() {
        accounts = Accounts.load(this)
        accountsOpen = true
    }

    fun switchAccount(acc: Accounts.Acc) {
        accountsOpen = false
        Diag.log("account", "切换账号 " + acc.name + " id=" + acc.id)
        Accounts.apply(acc.cookie) {
            pendingCookie = null
            currentAccountId = acc.id
            Accounts.setCurrent(this, acc.id)
            loginName = acc.name.takeIf { it.isNotBlank() }
            avatarUrl = acc.avatar.takeIf { it.isNotBlank() && !it.contains("uid=0") }
                ?: acc.id.takeIf(Accounts::isValidUid)?.let(Site::avatarUrl)
            loggedIn = Accounts.hasAuth(acc.cookie)
            persistLoginState()
            // 密码跟着账号走：切过来就按新账号重新读一次。
            refreshExchangeState()
            homeWarmed = false
            homeAlt = false
            forumCache.clear()
            gameFirstSwitchPending = true
            toast("已切换账号：" + acc.name)
            when (routes.top) {
                is AppRoute.Thread, is AppRoute.Forum -> reload()
                is AppRoute.Blog -> loadBlog((routes.top as AppRoute.Blog).url, force = true)
                AppRoute.Home -> {
                    if (homeTab <= 1) load(homeBoardUrl(), fresh = true)
                    else fetchForumForRefresh(animeUrl, attempt = 0)
                }
                else -> fetchForumForRefresh(homeBoardUrl(), attempt = 0)
            }
            if (loggedIn) probeLoginProfile(force = true)
        }
    }

    fun deleteAccount(acc: Accounts.Acc) {
        Diag.log("account", "删除账号 " + acc.name)
        accounts = Accounts.remove(this, acc.id)
        if (acc.id != currentAccountId) {
            accountsOpen = true
            return
        }
        val next = accounts.firstOrNull()
        if (next != null) {
            switchAccount(next)
            accountsOpen = true
        } else {
            pendingCookie = null
            currentAccountId = null
            Accounts.setCurrent(this, null)
            loggedIn = false
            loginName = null
            avatarUrl = null
            persistLoginState()
            refreshExchangeState()
            Accounts.clear {
                homeWarmed = false
                homeAlt = false
                forumCache.clear()
                gameFirstSwitchPending = true
                when (routes.top) {
                    is AppRoute.Thread, is AppRoute.Forum -> reload()
                    AppRoute.Home -> if (homeTab <= 1) load(homeBoardUrl(), fresh = true)
                    else -> fetchForumForRefresh(homeBoardUrl(), attempt = 0)
                }
            }
            accountsOpen = true
        }
    }

    /** 新增账号：先把当前有效 Cookie 备份到账号表，再清空 CookieManager，登录页才会显示空表单 */
    fun addAccount() {
        accountsOpen = false
        val cur = accounts.firstOrNull { it.id == currentAccountId }
        if (cur != null) Accounts.upsert(this, cur)
        addMode = true
        val backup = Accounts.capture()
        if (loggedIn && Accounts.hasAuth(backup)) {
            currentAccountId?.takeIf(Accounts::isValidUid)?.let { id ->
                val name = loginName?.takeIf { it.isNotBlank() } ?: cur?.name ?: "UID $id"
                val avatar = avatarUrl?.takeIf { it.isNotBlank() } ?: cur?.avatar.orEmpty()
                accounts = Accounts.upsert(this, Accounts.Acc(id, name, avatar, backup))
            }
        }
        Accounts.clear {
            openLogin()
        }
    }

    /** 弹可见验证页：隐藏 WebView 里过不去的 Cloudflare 挑战，改成让用户看着它跑完 */
    private fun openVerify(url: String) {
        if (verifyPage) return
        Diag.log("verify", "创建 WebView")
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = webClient("verify")
        runCatching { web.loadUrl(url) }
        verifyWeb = web
        verifyTarget = url
        verifyPage = true
        verifyPolls = 0
        Diag.log("verify", "打开可见验证页 " + url)
        handler.postDelayed(verifyPoller, 700)
    }

    private var verifyPolls = 0

    private val verifyPoller: Runnable = object : Runnable {
        override fun run() {
            if (!verifyPage) return
            verifyPolls++
            val clearance = hasClearance()
            if (verifyPolls % 5 == 1) {
                Diag.log("verify", "poll n=" + verifyPolls + " clearance=" + clearance)
            }
            // 验证页里如果被站点跳到登录页并登录成功，也要立刻放行：
            // 同一个 CookieManager，登录态已经落地，直接回列表刷新即可
            LoginGate.webHasLogout(verifyWeb) { logged ->
                if (!verifyPage) return@webHasLogout
                if (clearance || logged) {
                    Diag.log("verify", "验证页通过 clearance=" + clearance + " login=" + logged)
                    val target = verifyTarget
                    verifyTarget = null
                    closeVerify()
                    if (target != null) {
                        CookieManager.getInstance().flush()
                        reload()
                    }
                    return@webHasLogout
                }
                handler.postDelayed(this, 900)
            }
        }
    }

    private fun hasClearance(): Boolean {
        val cookie = CookieManager.getInstance().getCookie(SITE) ?: return false
        return cookie.contains("cf_clearance=")
    }

    private fun closeVerify() {
        handler.removeCallbacks(verifyPoller)
        verifyPage = false
        val web = verifyWeb
        verifyWeb = null
        if (web != null) {
            handler.postDelayed({
                runCatching {
                    (web.parent as? android.view.ViewGroup)?.removeView(web)
                    web.destroy()
                }
            }, 120)
        }
    }

    private fun closeLogin() {
        if (!loginPage) return
        loginAskReturn = false
        loginSession.close()
        fetcher.resumeAfterLogin()
        if (addMode) {
            addMode = false
            val cur = accounts.firstOrNull { it.id == currentAccountId }
            if (cur != null) {
                Accounts.apply(cur.cookie) { reloadAfterLogin() }
                return
            }
        }
        reloadAfterLogin()
    }

    /** 登录把正在进行的取页停掉了，关掉或完成后把当前页面再取一次。 */
    private fun reloadAfterLogin() {
        when (routes.top) {
            AppRoute.Home, is AppRoute.Forum, is AppRoute.Thread -> reload()
            else -> load(homeBoardUrl())
        }
    }
}
