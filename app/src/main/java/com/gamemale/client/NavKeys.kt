package com.gamemale.client

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import kotlinx.serialization.Serializable

/**
 * 导航键。首页五个标签是同一个 Home 里的横向 Pager，不各占一条栈。
 * 帖子、版块、搜索、设置压在首页栈上。冷启动的深链单独一条栈，返回先回到首页。
 */
/**
 * 一次栈顶替换怎么出现。
 * [Enter] 是打开另一页，从点击处展开。
 * [InPlace] 是留在当前页，只换地址和内容，例如翻页。
 */
enum class NavArrival {
    Enter,
    InPlace,
    /** 横滑切帖：下一帖从右侧滑入，当前帖滑向左。 */
    SwipeNext,
    /** 横滑切帖：上一帖从左侧滑入，当前帖滑向右。 */
    SwipePrev,
}

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable data object Home : AppRoute
    /** 只作为深链栈的标识，不会显示成页面 */
    @Serializable data object Deep : AppRoute
    @Serializable data class Thread(val url: String, val title: String) : AppRoute
    @Serializable data class Blog(val url: String, val title: String = "") : AppRoute
    @Serializable data class Forum(val url: String, val title: String, val icon: String = "") : AppRoute
    @Serializable data class Profile(val uid: String, val name: String = "") : AppRoute
    @Serializable data class ProfileSearch(val id: Int, val query: String) : AppRoute
    @Serializable data object Search : AppRoute
    @Serializable data object Settings : AppRoute
    @Serializable data object DataManage : AppRoute
    @Serializable data object Attachments : AppRoute
    /** 「我的」页进入的积分页：顶部积分明细，下方积分记录与条件筛选。 */
    @Serializable data object Points : AppRoute
    /** 「我的」页进入的勋章商城：分类、售卖勋章、基本信息与博物馆匹配。 */
    @Serializable data object MedalShop : AppRoute
    /** 「我的」页进入的我的勋章：当前等级效果，并可跳转博物馆帖子。 */
    @Serializable data object MyMedals : AppRoute
    /** 勋章详情：source 为 shop 或 mine，id 为 medal.id 或 owned.key。 */
    @Serializable data class MedalDetail(val source: String, val id: String) : AppRoute
    /** 「我的」页进入的消息中心：私信与提醒。 */
    @Serializable data object Messages : AppRoute
    /** 私信会话详情页。 */
    @Serializable data class MessageThread(val uid: String, val name: String = "") : AppRoute
}

/** 勋章详情页的过渡锚点键，和勋章卡片的位置标记保持一致。 */
internal fun medalDetailBoundsKey(source: String, id: String): String = "medal-detail:$source:$id"

private val stackKeys = listOf(
    AppRoute.Home,
    AppRoute.Deep,
)

/**
 * 首页栈加一条深链栈。界面只显示当前栈顶；首页里的五个标签由 Pager 自己切换。
 */
class AppNavigation(
    private val stacks: Map<AppRoute, NavBackStack<NavKey>>,
    activeReader: () -> String,
    private val activeWriter: (String) -> Unit,
) {
    private val readActive = activeReader

    /** 最近一次 [replaceTop] 带进来的呈现方式，只对那一次传入的路由对象有效。 */
    private var arrivalRoute: AppRoute? = null
    private var arrival: NavArrival = NavArrival.Enter

    /**
     * 每次真正打开另一页加一。预测性返回取消不改栈，也不会加这个数，
     * 用来区分「新的点击进入」和「手势撤销后被导航库当成的正向过渡」。
     */
    var enterToken: Int = 0
        private set

    fun arrivalOf(route: AppRoute): NavArrival =
        if (route === arrivalRoute) arrival else NavArrival.Enter

    var activeId: String
        get() = readActive()
        set(value) = activeWriter(value)

    val activeStack: AppRoute
        get() = stackKeys.first { it.stackId() == activeId }

    fun stack(): NavBackStack<NavKey> = stacks.getValue(activeStack)

    val top: AppRoute
        get() = stack().last() as AppRoute

    /** 栈顶是首页时才显示底栏；首页内部的标签切换不改变栈顶 */
    val showBottomBar: Boolean
        get() = top == AppRoute.Home

    /** 栈里还有上一页，或当前是深链帖子（返回应先回到首页）。 */
    val canGoBack: Boolean
        get() = stack().size > 1 || activeStack == AppRoute.Deep

    fun push(route: AppRoute) {
        arrivalRoute = null
        enterToken++
        stack().add(route)
    }

    fun replaceTop(route: AppRoute, arrival: NavArrival = NavArrival.Enter) {
        arrivalRoute = route
        this.arrival = arrival
        if (arrival == NavArrival.Enter) enterToken++
        // 栈顶路由对象就是页面 key。换对象等于换页，正在播的进入过渡会被即时快照截断，
        // 这里留一条日志，方便确认「打开生硬」是否由某次 replaceTop 引起。
        val prev = stack().lastOrNull()
        Diag.log(
            "nav",
            "replace top " + route.javaClass.simpleName + " arrival=" + arrival +
                " title=" + ((route as? AppRoute.Thread)?.title ?: "-") +
                " prev=" + (prev?.javaClass?.simpleName ?: "-")
        )
        val current = stack()
        if (current.isEmpty()) current.add(route) else current[current.lastIndex] = route
    }

    fun openDeepLink(thread: AppRoute.Thread) {
        enterToken++
        val deep = stacks.getValue(AppRoute.Deep)
        deep.clear()
        deep.add(thread)
        activeId = AppRoute.Deep.stackId()
    }

    /**
     * 从深链帖子回到首页栈。首页栈仍保持进入深链之前的内容。
     */
    fun showHome(): AppRoute {
        activeId = AppRoute.Home.stackId()
        return top
    }

    /**
     * 弹出当前栈顶。已经在首页，或深链栈只剩占位时返回 null，调用方结束 Activity。
     * 弹出成功时返回新的栈顶，供缓存还原。
     */
    fun pop(): AppRoute? {
        arrivalRoute = null
        val current = stack()
        if (current.size <= 1) return null
        // 不能写 removeLast()：compileSdk 37 会解析到 Java 21 的 List.removeLast，
        // Android 13 及以下没有这个方法，返回键/侧滑一下就 NoSuchMethodError 闪退。
        current.removeAt(current.size - 1)
        return current.last() as AppRoute
    }

    @Composable
    fun decoratedEntries(
        entryProvider: (NavKey) -> NavEntry<NavKey>,
    ): List<NavEntry<NavKey>> {
        val current = activeStack
        val built = stackKeys.map { key ->
            val decorators = listOf(rememberSaveableStateHolderNavEntryDecorator<NavKey>())
            key to rememberDecoratedNavEntries(
                backStack = stacks.getValue(key),
                entryDecorators = decorators,
                entryProvider = entryProvider,
            )
        }
        return built.first { it.first == current }.second
    }
}

private fun AppRoute.stackId(): String = when (this) {
    AppRoute.Home -> "home"
    AppRoute.Deep -> "deep"
    else -> "home"
}

@Composable
fun rememberAppNavigation(deepLinkUrl: String?): AppNavigation {
    val launchThread = remember(deepLinkUrl) {
        deepLinkUrl?.let { AppRoute.Thread(it, "帖子") }
    }
    val home = rememberNavBackStack(AppRoute.Home)
    val deep = rememberNavBackStack(launchThread ?: AppRoute.Deep)
    var activeId by rememberSaveable {
        mutableStateOf(if (launchThread != null) "deep" else "home")
    }
    val stacks = remember(home, deep) {
        mapOf(
            AppRoute.Home to home,
            AppRoute.Deep to deep,
        )
    }
    return remember(stacks) {
        AppNavigation(stacks, { activeId }, { activeId = it })
    }
}
