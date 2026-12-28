package com.gamemale.client

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.icons.CouiIcons
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class MedalNavActions(
    val onOpenShop: () -> Unit = {},
    val onOpenMine: () -> Unit = {}
)

internal val LocalMedalNav = compositionLocalOf { MedalNavActions() }

@Composable
internal fun MedalShopRoute(deps: MedalDeps, onLogin: () -> Unit) {
    MedalShopView(
        state = deps.state,
        onRetry = deps.onRetryShop,
        onRefreshCache = deps.onRefreshCache,
        onSelectCategory = deps.onSelectCategory,
        onQuery = deps.onQuery,
        onOpenMedal = deps.onOpenShopMedal,
        onOpenMuseum = deps.onOpenMuseum,
        onBuy = deps.onBuy,
        onSearchMuseum = deps.onSearchMuseum,
        onPickMuseumHit = deps.onPickMuseumHit,
        onOpenMine = LocalMedalNav.current.onOpenMine,
        onLogin = onLogin
    )
}

@Composable
internal fun MyMedalsRoute(deps: MedalDeps, onLogin: () -> Unit) {
    MyMedalsView(
        state = deps.state,
        onRetry = deps.onRetryMine,
        onOpenMedal = deps.onOpenOwnedMedal,
        onOpenMuseum = deps.onOpenMuseum,
        onSearchMuseum = deps.onSearchMuseum,
        onPickMuseumHit = deps.onPickMuseumHit,
        onLogin = onLogin
    )
}

@Composable
internal fun MedalShopView(
    state: MedalUiState,
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    onRetry: () -> Unit,
    onRefreshCache: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onQuery: (String) -> Unit,
    onOpenMedal: (ShopMedal) -> Unit,
    onOpenMuseum: (String, String) -> Unit,
    onBuy: (ShopMedal) -> Unit,
    onSearchMuseum: (String) -> Unit,
    onPickMuseumHit: (String, MuseumMedal) -> Unit,
    onOpenMine: () -> Unit,
    onLogin: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val shop = state.shop
    val categories = shop?.categories.orEmpty()
    val selected = state.selectedCategory.ifBlank { categories.firstOrNull()?.fid.orEmpty() }
    val medals = remember(shop, selected, state.query) {
        val all = shop?.medals.orEmpty()
        val byCat = if (selected.isBlank()) all else all.filter { it.categoryFid == selected }
        val q = state.query.trim()
        if (q.isBlank()) byCat else byCat.filter {
            it.name.contains(q, true) || it.description.contains(q, true) || it.author.contains(q, true)
        }
    }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val navTransition = LocalNavAnimatedContentScope.current.transition
    val settled = navTransition.currentState == navTransition.targetState
    var fabShown by remember { mutableStateOf(false) }
    LaunchedEffect(settled) {
        if (settled) {
            delay(90)
            fabShown = true
        } else {
            fabShown = false
        }
    }
    LaunchedEffect(Unit) {
        if (!state.shopLoading && !state.cacheRefreshing && shop == null && state.error == null && !state.needLogin) {
            onRetry()
        }
    }
    fun closeSearch() {
        searchOpen = false
        focusManager.clearFocus()
        keyboard?.hide()
        if (state.query.isNotEmpty()) onQuery("")
    }
    BackHandler(enabled = searchOpen) { closeSearch() }
    // 搜索 FAB 和帖子回复 FAB 一样独立录制正文采样层，避免把按钮本身录进模糊源。
    val blurEnabled = LocalDialogBlurEnabled.current && floatingChromeAllowed()
    val fabBlur = rememberPageBlur()
    val fabBackdrop = rememberCouiBackdrop(drawSource = {
        if (fabBlur.ready) drawLayer(fabBlur.layer)
    })
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Box(Modifier.fillMaxSize().then(if (blurEnabled) Modifier.capturePageBlur(fabBlur) else Modifier)) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(150.dp),
                modifier = Modifier.fillMaxSize(),
                state = gridState,
                contentPadding = PaddingValues(
                    start = 12.dp, end = 12.dp,
                    top = 8.dp + LocalBarInset.current, bottom = 110.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalItemSpacing = 8.dp
            ) {
                if (state.needLogin) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        CardBox {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Txt("登录后查看勋章商城", size = 15.sp, weight = FontWeight.Medium, color = colors.onSurface)
                                Spacer(Modifier.height(10.dp))
                                CouiCapsuleButton("去登录", onLogin, primary = true, modifier = Modifier.height(40.dp))
                            }
                        }
                    }
                } else {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        MedalCacheBar(
                            cachedAt = shop?.cachedAt ?: 0L,
                            museumAt = state.museum?.cachedAt ?: 0L,
                            refreshing = state.cacheRefreshing,
                            progress = state.cacheProgress,
                            medalCount = shop?.medals?.size ?: 0,
                            museumCount = state.museum?.medals?.size ?: 0,
                            onRefresh = onRefreshCache,
                            onOpenMine = onOpenMine
                        )
                    }
                    if (categories.isNotEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            MedalCategoryFlow(categories, selected, onSelectCategory)
                        }
                    }
                    if (state.error != null && shop == null) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            CardBox {
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Txt(state.error ?: "加载失败", size = 13.sp, color = colors.onSurfaceVariant)
                                    Spacer(Modifier.height(10.dp))
                                    CouiCapsuleButton("重试", onRetry, primary = true, modifier = Modifier.height(40.dp))
                                }
                            }
                        }
                    } else if ((state.shopLoading || state.cacheRefreshing) && medals.isEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    MiniSpinner()
                                    Spacer(Modifier.height(10.dp))
                                    Txt(state.cacheProgress.ifBlank { "正在加载勋章商城…" }, size = 13.sp, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    } else if (medals.isEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 26.dp), contentAlignment = Alignment.Center) {
                                Txt(if (state.query.isBlank()) "这个分类暂时没有勋章" else "没有匹配的勋章", size = 13.sp, color = colors.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(medals, key = { it.id }) { medal ->
                            MedalTile(
                                medal = medal,
                                museum = state.museum,
                                boundsKey = medalDetailBoundsKey("shop", medal.id)
                            ) {
                                closeSearch()
                                onOpenMedal(medal)
                            }
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = fabShown && !searchOpen && !state.needLogin,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(end = 16.dp, bottom = 16.dp),
            enter = slideInVertically(
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(180, delayMillis = 40)),
            exit = slideOutVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(160))
        ) {
            CouiActionFab(
                onClick = { searchOpen = true },
                backdrop = if (blurEnabled) fabBackdrop else null,
                contentDescription = "搜索勋章"
            ) {
                IconImg(CouiIcons.Outlined.Search, 24.dp, Color.White)
            }
        }
        AnimatedVisibility(
            visible = searchOpen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.systemBars)
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            enter = slideInVertically(
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(180, delayMillis = 20)),
            exit = slideOutVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(160))
        ) {
            MedalSearchBar(
                query = state.query,
                onQuery = onQuery,
                onClose = { closeSearch() }
            )
        }
    }
}

@Composable
private fun MedalSearchBar(
    query: String,
    onQuery: (String) -> Unit,
    onClose: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    var draft by remember { mutableStateOf(query) }
    LaunchedEffect(query) { if (draft != query) draft = query }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(140)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }
    CardBox {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconImg(CouiIcons.Outlined.Search, 18.dp, colors.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = draft,
                onValueChange = {
                    draft = it
                    onQuery(it)
                },
                singleLine = true,
                cursorBrush = SolidColor(colors.accent),
                textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.weight(1f).height(36.dp).focusRequester(focusRequester),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        if (draft.isBlank()) Txt("搜索勋章名称、作者或说明", size = 13.sp, color = colors.onSurfaceVariant)
                        inner()
                    }
                }
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                IconImg(CouiIcons.Filled.Close, 18.dp, colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun MyMedalsView(
    state: MedalUiState,
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    onRetry: () -> Unit,
    onOpenMedal: (OwnedMedal) -> Unit,
    onOpenMuseum: (String, String) -> Unit,
    onSearchMuseum: (String) -> Unit,
    onPickMuseumHit: (String, MuseumMedal) -> Unit,
    onLogin: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val mine = state.mine
    LaunchedEffect(Unit) {
        if (!state.mineLoading && mine == null && state.mineError == null && !state.needLogin) onRetry()
    }
    Box(Modifier.fillMaxSize().background(colors.background)) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(150.dp),
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = PaddingValues(
                start = 12.dp, end = 12.dp,
                top = 8.dp + LocalBarInset.current, bottom = 110.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp
        ) {
            if (state.needLogin) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    CardBox {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Txt("登录后查看我的勋章", size = 15.sp, weight = FontWeight.Medium, color = colors.onSurface)
                            Spacer(Modifier.height(10.dp))
                            CouiCapsuleButton("去登录", onLogin, primary = true, modifier = Modifier.height(40.dp))
                        }
                    }
                }
            } else {
                if (!mine?.stats.isNullOrEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        CardBox {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Txt("持有概况", size = 14.sp, weight = FontWeight.Medium, color = colors.onSurface)
                                mine!!.stats.filter { it.held != "0" }.forEach { stat ->
                                    Txt(
                                        stat.name + "  " + stat.held + " / " + stat.limit,
                                        size = 12.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                if (state.mineError != null && mine == null) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        CardBox {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Txt(state.mineError ?: "加载失败", size = 13.sp, color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(10.dp))
                                CouiCapsuleButton("重试", onRetry, primary = true, modifier = Modifier.height(40.dp))
                            }
                        }
                    }
                } else if (state.mineLoading && mine == null) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                            MiniSpinner()
                        }
                    }
                } else if (mine?.medals.isNullOrEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 26.dp), contentAlignment = Alignment.Center) {
                            Txt("还没有勋章", size = 13.sp, color = colors.onSurfaceVariant)
                        }
                    }
                } else {
                    items(mine!!.medals, key = { it.key }) { medal ->
                        OwnedMedalTile(
                            medal = medal,
                            boundsKey = medalDetailBoundsKey("mine", medal.key)
                        ) { onOpenMedal(medal) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MedalCacheBar(
    cachedAt: Long,
    museumAt: Long,
    refreshing: Boolean,
    progress: String,
    medalCount: Int,
    museumCount: Int,
    onRefresh: () -> Unit,
    onOpenMine: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    CardBox {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Txt("本地缓存", size = 14.sp, weight = FontWeight.Medium, color = colors.onSurface)
                    Txt(
                        cacheSummary(cachedAt, museumAt, medalCount, museumCount),
                        size = 12.sp,
                        color = colors.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CouiCapsuleButton(
                        text = "我的勋章",
                        onClick = onOpenMine,
                        primary = false,
                        modifier = Modifier.height(32.dp).markSpot("my-medals")
                    )
                    CouiCapsuleButton(
                        text = if (refreshing) "刷新中" else "刷新缓存",
                        onClick = onRefresh,
                        primary = false,
                        enabled = !refreshing,
                        modifier = Modifier.height(32.dp)
                    )
                }
            }
            if (refreshing && progress.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Txt(progress, size = 12.sp, color = colors.accent)
            }
        }
    }
}

@Composable
private fun MedalTile(
    medal: ShopMedal,
    museum: MuseumCatalog?,
    boundsKey: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val matched = Medals.matchMuseum(medal.name, museum, medal.imageUrl) != null
    Box(modifier) {
        CardBox(onClick = onClick, boundsKey = boundsKey) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            MedalImage(medal.imageUrl, Modifier.size(64.dp).align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(6.dp))
            Txt(medal.name, size = 13.sp, weight = FontWeight.Medium, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (medal.claimCondition.isNotBlank()) {
                Txt(
                    "领取 " + medal.claimCondition,
                    size = 11.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (medal.expireText.isNotBlank()) {
                Txt("有效期 " + medal.expireText, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
            }
            Txt(
                when {
                    medal.soldOut -> "无货啦！"
                    medal.price.isNotBlank() -> medal.price
                    medal.unavailableReason.isNotBlank() -> medal.unavailableReason
                    else -> "查看信息"
                },
                size = 11.sp,
                color = if (medal.soldOut) colors.accent else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Txt(
                when {
                    medal.soldOut -> "剩余库存 0"
                    medal.stock.isNotBlank() -> "剩余库存 " + medal.stock
                    else -> "剩余库存未知"
                },
                size = 11.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1
            )
            if (matched) Txt("博物馆", size = 10.sp, color = colors.accent)
        }
        }
    }
}

@Composable
private fun OwnedMedalTile(
    medal: OwnedMedal,
    boundsKey: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    Box(modifier) {
        CardBox(onClick = onClick, boundsKey = boundsKey) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                MedalImage(medal.imageUrl, Modifier.size(64.dp).align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(6.dp))
                Txt(
                    medal.title.ifBlank { medal.name },
                    size = 13.sp,
                    weight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (medal.level.isNotBlank()) {
                    Txt(medal.level, size = 12.sp, color = colors.accent, maxLines = 1)
                }
                if (medal.effects.isNotEmpty()) {
                    Txt(
                        medal.effects.joinToString("\n"),
                        size = 11.sp,
                        color = colors.onSurfaceVariant
                    )
                }
                if (medal.expireText.isNotBlank()) {
                    Txt("有效期 " + medal.expireText, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MuseumPostImage(piece: MuseumPiece.Image) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        var intrinsicPx by remember(piece.url) { mutableIntStateOf(piece.width) }
        val natural = if (intrinsicPx > 0) intrinsicPx.dp else maxWidth
        val showWidth = if (natural < maxWidth) natural else maxWidth
        NetImage(
            url = piece.url,
            modifier = Modifier
                .width(showWidth)
                .clip(RoundedCornerShape(10.dp)),
            crop = false,
            onIntrinsicWidth = { intrinsicPx = it }
        )
    }
}

@Composable
private fun MedalImage(url: String, modifier: Modifier) {
    val colors = CouiTheme.colorScheme
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).background(colors.container),
        contentAlignment = Alignment.Center
    ) {
        if (url.isNotBlank()) NetImage(url, Modifier.fillMaxSize(), crop = true)
    }
}

@Composable
internal fun MedalDetailRoute(deps: MedalDeps, onClose: () -> Unit) {
    val state = deps.state
    val colors = CouiTheme.colorScheme
    val shop = state.selectedShopMedal
    val owned = state.selectedOwnedMedal
    when {
        shop != null -> MedalDetailPage(
            title = shop.name,
            imageUrl = shop.imageUrl,
            lines = shopDetailLines(shop),
            museum = Medals.matchMuseum(shop.name, state.museum, shop.imageUrl),
            museumThread = state.museumThread,
            museumLoading = state.museumLoading,
            museumError = state.museumError,
            searchLoading = state.museumSearchLoading,
            searchHits = state.museumSearchHits,
            searchError = state.museumSearchError,
            buyEnabled = shop.canBuy,
            buyBusy = state.buyBusy,
            buyMessage = state.buyMessage,
            onBuy = { deps.onBuy(shop) },
            onOpenMuseum = deps.onOpenMuseum,
            onSearchMuseum = { deps.onSearchMuseum(shop.name) },
            onPickMuseumHit = { hit -> deps.onPickMuseumHit(shop.name, hit) }
        )
        owned != null -> {
            val label = owned.title.ifBlank { owned.name }
            MedalDetailPage(
                title = label,
                imageUrl = owned.imageUrl,
                lines = ownedDetailLines(owned),
                museum = Medals.matchMuseum(label, state.museum, owned.imageUrl)
                    ?: Medals.matchMuseum(owned.name, state.museum, owned.imageUrl),
                museumThread = state.museumThread,
                museumLoading = state.museumLoading,
                museumError = state.museumError,
                searchLoading = state.museumSearchLoading,
                searchHits = state.museumSearchHits,
                searchError = state.museumSearchError,
                buyEnabled = false,
                buyBusy = false,
                buyMessage = null,
                onBuy = {},
                onOpenMuseum = deps.onOpenMuseum,
                onSearchMuseum = { deps.onSearchMuseum(label) },
                onPickMuseumHit = { hit -> deps.onPickMuseumHit(label, hit) }
            )
        }
        else -> Box(
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(top = LocalBarInset.current, start = 24.dp, end = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Txt("勋章信息已更新或暂不可用", size = 14.sp, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                CouiCapsuleButton("返回", onClose, primary = false, modifier = Modifier.height(38.dp))
            }
        }
    }
}

@Composable
private fun MedalDetailPage(
    title: String,
    imageUrl: String,
    lines: List<Pair<String, String>>,
    museum: MuseumMedal?,
    museumThread: MuseumThread?,
    museumLoading: Boolean,
    museumError: String?,
    searchLoading: Boolean,
    searchHits: List<MuseumMedal>,
    searchError: String?,
    buyEnabled: Boolean,
    buyBusy: Boolean,
    buyMessage: String?,
    onBuy: () -> Unit,
    onOpenMuseum: (String, String) -> Unit,
    onSearchMuseum: () -> Unit,
    onPickMuseumHit: (MuseumMedal) -> Unit
) {
    val colors = CouiTheme.colorScheme
    var confirmBuy by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = LocalBarInset.current),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CardBox {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MedalImage(imageUrl, Modifier.size(88.dp))
                    Spacer(Modifier.height(10.dp))
                    lines.forEach { (k, v) ->
                        if (v.isNotBlank()) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                Txt(k, size = 12.sp, color = colors.onSurfaceVariant, modifier = Modifier.width(72.dp))
                                Txt(v, size = 13.sp, color = colors.onSurface, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        item {
            CardBox {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Txt("勋章博物馆", size = 14.sp, weight = FontWeight.Medium, color = colors.onSurface)
                    if (museum == null) {
                        Txt("总目录里暂未匹配到对应介绍帖", size = 12.sp, color = colors.onSurfaceVariant)
                        CouiCapsuleButton(
                            text = if (searchLoading) "搜索中…" else "在博物馆版块搜索",
                            onClick = onSearchMuseum,
                            primary = false,
                            enabled = !searchLoading,
                            modifier = Modifier.height(36.dp)
                        )
                        if (!searchError.isNullOrBlank()) {
                            Txt(searchError, size = 12.sp, color = colors.onSurfaceVariant)
                        }
                        searchHits.take(8).forEach { hit ->
                            Column(
                                Modifier.fillMaxWidth().clickable { onPickMuseumHit(hit) }.padding(vertical = 4.dp)
                            ) {
                                Txt(hit.name, size = 13.sp, color = colors.onSurface)
                                Txt("点选后会记入本地目录", size = 11.sp, color = colors.onSurfaceVariant)
                            }
                        }
                    } else {
                        Txt(museum.name, size = 13.sp, color = colors.onSurface)
                        CouiCapsuleButton(
                            text = "打开博物馆帖子",
                            onClick = { onOpenMuseum(museum.url, museum.name) },
                            primary = false,
                            modifier = Modifier.height(38.dp).markSpot(threadBoundsKey(museum.url))
                        )
                        when {
                            museumLoading && museumThread == null -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MiniSpinner(16.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Txt("正在读取博物馆信息…", size = 12.sp, color = colors.onSurfaceVariant)
                                }
                            }
                            museumError != null && museumThread == null -> {
                                Txt(museumError, size = 12.sp, color = colors.onSurfaceVariant)
                            }
                            museumThread != null -> {
                                val shares = museumThread.posts.filter { !it.official }
                                if (shares.isEmpty()) {
                                    Txt("暂无用户分享", size = 12.sp, color = colors.onSurfaceVariant)
                                }
                                shares.take(8).forEach { post ->
                                    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                        Txt(
                                            post.author + "  " + post.time,
                                            size = 11.sp,
                                            color = colors.accent
                                        )
                                        val pieces = post.pieces.ifEmpty {
                                            buildList {
                                                if (post.text.isNotBlank()) add(MuseumPiece.Text(post.text))
                                                post.images.forEach { add(MuseumPiece.Image(it)) }
                                            }
                                        }
                                        pieces.forEach { piece ->
                                            when (piece) {
                                                is MuseumPiece.Text -> Txt(
                                                    piece.text,
                                                    size = 12.sp,
                                                    color = colors.onSurfaceVariant
                                                )
                                                is MuseumPiece.Image -> {
                                                    Spacer(Modifier.height(6.dp))
                                                    MuseumPostImage(piece)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (museumThread.pageCount > 1) {
                                    Txt(
                                        "帖子共 ${museumThread.pageCount} 页，完整内容可打开博物馆帖子查看",
                                        size = 11.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (buyEnabled) {
            item {
                CouiCapsuleButton(
                    text = if (buyBusy) "购买中…" else "购买",
                    onClick = { confirmBuy = true },
                    primary = true,
                    enabled = !buyBusy,
                    fillWidth = true,
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                )
                if (!buyMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Txt(buyMessage, size = 12.sp, color = colors.onSurfaceVariant)
                }
            }
        }
    }
    if (confirmBuy) {
        CouiConfirmDialog(
            title = "购买勋章",
            message = "确认购买「$title」？费用由站点结算。",
            confirmText = if (buyBusy) "购买中…" else "确认购买",
            onConfirm = {
                confirmBuy = false
                onBuy()
            },
            onDismiss = { if (!buyBusy) confirmBuy = false },
            confirmEnabled = !buyBusy
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MedalCategoryFlow(
    categories: List<MedalCategory>,
    selected: String,
    onSelectCategory: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        categories.forEach { cat ->
            val on = cat.fid == selected
            val (line1, line2) = Medals.categoryLabelLines(cat.name)
            Box {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (on) colors.accent.copy(alpha = 0.16f) else colors.container)
                        .clickable { onSelectCategory(cat.fid) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Txt(
                        line1,
                        size = 12.sp,
                        color = if (on) colors.accent else colors.onSurface,
                        maxLines = 1
                    )
                    if (line2.isNotBlank()) {
                        Txt(
                            line2,
                            size = 11.sp,
                            color = if (on) colors.accent else colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                if (cat.count > 0) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                            .clip(CircleShape)
                            .background(if (on) colors.accent else colors.onSurfaceVariant)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Txt(
                            cat.count.toString(),
                            size = 9.sp,
                            weight = FontWeight.Medium,
                            color = colors.background
                        )
                    }
                }
            }
        }
    }
}

private fun shopDetailLines(medal: ShopMedal): List<Pair<String, String>> = listOf(
    "分类" to medal.categoryName,
    "领取条件" to medal.claimCondition,
    "购买价格" to medal.price,
    "剩余库存" to if (medal.soldOut) "0 · 无货啦！" else medal.stock,
    "作者" to medal.author,
    "状态" to listOf(medal.flags, medal.unavailableReason).filter { it.isNotBlank() }.joinToString(" · "),
    "时限" to medal.expireText,
    "说明" to medal.description
)

private fun ownedDetailLines(medal: OwnedMedal): List<Pair<String, String>> = listOf(
    "当前等级" to medal.level,
    "当前效果" to medal.effects.joinToString("\n"),
    "下一级" to medal.nextLevel,
    "作者" to medal.author,
    "有效期" to medal.expireText,
    "说明" to medal.description
)

private fun cacheSummary(shopAt: Long, museumAt: Long, medalCount: Int, museumCount: Int): String {
    if (shopAt <= 0L && museumAt <= 0L) return "还没有缓存，进入后会自动拉取"
    val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
    val shopText = if (shopAt > 0L) "商城 $medalCount 枚 · ${fmt.format(Date(shopAt))}" else "商城未缓存"
    val museumText = if (museumAt > 0L) "博物馆 $museumCount 条 · ${fmt.format(Date(museumAt))}" else "博物馆未缓存"
    return "$shopText\n$museumText"
}
