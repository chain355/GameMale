package com.gamemale.client

import androidx.activity.compose.BackHandler
import android.net.Uri
import java.io.File

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.navigationevent.NavigationEvent
import androidx.compose.animation.core.snap
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.util.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.unit.Density
import coil.compose.SubcomposeAsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggerItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.layout.positionInParent
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.node.requireView
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import android.view.ViewTreeObserver
import kotlin.math.ceil
import com.itos.coui.icons.CouiIcons
import android.graphics.Paint
import android.graphics.PathMeasure
import android.graphics.Typeface
import com.itos.coui.effect.CouiContour
import com.itos.coui.effect.CouiContourStyle
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.rememberCouiSpotlight
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.motion.rememberCouiTouchMotion
import com.itos.coui.shape.CouiCapsuleShape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.Role
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.itos.coui.theme.CouiTheme
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.yield
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalConfiguration
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonColors
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.layout.Group as CouiGroup
import com.itos.coui.layout.Item as CouiItem
import com.itos.coui.text.CouiTextKind
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.text.Text as CouiText
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.picker.CalendarPicker
import java.time.LocalDate
import com.itos.coui.chip.ChipTab
import com.itos.coui.chip.ChipTabRow
import com.itos.coui.chip.CouiChipTabDefaults
import com.itos.coui.chip.CouiChipTabItem
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionColors
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.floatingactionbutton.Fab as CouiFab
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar as CouiNavigationBar
import com.itos.coui.search.SearchBar as CouiSearchBar
import com.itos.coui.messageinput.CouiMessageInputAction
import com.itos.coui.messageinput.MessageInputBar
import com.itos.coui.textfield.UnderlinedTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.text.TextRange
import com.itos.coui.search.rememberCouiSearchBarState
import com.itos.coui.switch.Switch as CouiNativeSwitch
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar
import com.itos.coui.topappbar.LargeTopAppBar as CouiLargeTopAppBar
import com.itos.coui.topappbar.TopAppBarSurface
import com.itos.coui.topappbar.TopAppBarButton as CouiTopAppBarButton
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.sheet.BottomSheet as CouiBottomSheet
import com.itos.coui.sheet.CouiSheetButton
import androidx.compose.ui.unit.DpOffset

/** 列表的“阅读”图标：眼睛轮廓 + 瞳孔（COUI 图标集没有合适的，这里自绘） */
private val ViewVector: ImageVector by lazy {
    ImageVector.Builder("ViewEye", 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f) {
            moveTo(1.6f, 12f)
            curveTo(5.2f, 6.4f, 8.6f, 4.3f, 12f, 4.3f)
            curveTo(15.4f, 4.3f, 18.8f, 6.4f, 22.4f, 12f)
            curveTo(18.8f, 17.6f, 15.4f, 19.7f, 12f, 19.7f)
            curveTo(8.6f, 19.7f, 5.2f, 17.6f, 1.6f, 12f)
            close()
        }
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 9.2f)
            curveTo(13.55f, 9.2f, 14.8f, 10.45f, 14.8f, 12f)
            curveTo(14.8f, 13.55f, 13.55f, 14.8f, 12f, 14.8f)
            curveTo(10.45f, 14.8f, 9.2f, 13.55f, 9.2f, 12f)
            curveTo(9.2f, 10.45f, 10.45f, 9.2f, 12f, 9.2f)
            close()
        }
    }.build()
}

/** 列表的“回复气泡”图标（COUI 图标集没有评论类图标，这里自绘一个圆润气泡） */
private val ReplyVector: ImageVector by lazy {
    ImageVector.Builder("ReplyBubble", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(8f, 3.2f)
            lineTo(16.8f, 3.2f)
            curveTo(19.8f, 3.2f, 21.8f, 5.4f, 21.8f, 8.2f)
            lineTo(21.8f, 12.6f)
            curveTo(21.8f, 15.4f, 19.8f, 17.6f, 16.8f, 17.6f)
            lineTo(11.2f, 17.6f)
            curveTo(10.1f, 17.6f, 9.1f, 18.1f, 8.3f, 18.7f)
            curveTo(7.4f, 19.4f, 6.5f, 20.1f, 5.9f, 20.6f)
            curveTo(5.3f, 21.0f, 4.8f, 20.7f, 4.8f, 20.0f)
            lineTo(4.8f, 18.0f)
            curveTo(3.7f, 17.3f, 3.0f, 16.0f, 3.0f, 14.3f)
            lineTo(3.0f, 8.2f)
            curveTo(3.0f, 5.3f, 5.0f, 3.2f, 8.0f, 3.2f)
            close()
        }
    }.build()
}

/** 消息页「全部标为已读」对勾图标；COUI 图标集没有对应资源，这里自绘。 */
private val CheckVector: ImageVector by lazy {
    ImageVector.Builder("Check", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5.5f, 12.5f)
            lineTo(10.2f, 17.2f)
            lineTo(18.8f, 7.2f)
        }
    }.build()
}

/** 消息输入栏的发送箭头，与系统消息输入栏同形。 */
private val SendUpVector: ImageVector by lazy {
    ImageVector.Builder("SendUp", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 3.2f)
            lineTo(20.6f, 12.2f)
            lineTo(14.4f, 12.2f)
            lineTo(14.4f, 20.6f)
            lineTo(9.6f, 20.6f)
            lineTo(9.6f, 12.2f)
            lineTo(3.4f, 12.2f)
            close()
        }
    }.build()
}

@Composable
private fun glassModifier(shape: Shape, alpha: Float = 0.86f): Modifier {
    val colors = CouiTheme.colorScheme
    return Modifier
        .clip(shape)
        .background(colors.container.copy(alpha = alpha))
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.03f))
            ),
            shape = shape
        )
}

/** 弹窗底板：和底栏同款磨砂，白边由亮到暗收口。 */
@Composable
private fun Modifier.dialogPlate(shape: RoundedCornerShape = RoundedCornerShape(22.dp)): Modifier {
    val colors = CouiTheme.colorScheme
    return this
        .clip(shape)
        .frost(
            LocalDialogBlur.current,
            LocalDialogBlurEnabled.current,
            radius = 30f,
            tint = colors.container.copy(alpha = 0.66f),
            fallback = colors.container
        )
        .border(
            1.dp,
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.03f))
            ),
            shape
        )
}

/** 标准弹窗：背景统一加 32% 遮罩；遮罩仍承担点外部关闭。 */
@Composable
private fun AppDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(dismissOnClickOutside = true, scrimAlpha = 0.32f),
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties, content = content)
}

/**
 * COUI 风格的按压反馈：
 * - 光纹跟随手指移动（不是只亮在按下的那一点）
 * - 手指拖动时按钮朝拖动方向轻微拉伸变形
 * - 松手回弹，点按加亮而不是压暗
 */
@Composable
private fun Modifier.lightPress(onClick: () -> Unit): Modifier {
    var press by remember { mutableStateOf<Offset?>(null) }
    var drag by remember { mutableStateOf(Offset.Zero) }
    var pressing by remember { mutableStateOf(false) }
    val pressAmt by animateFloatAsState(if (pressing) 1f else 0f, tween(160))
    val glow = remember { Animatable(0f) }
    LaunchedEffect(press != null) {
        glow.animateTo(if (press != null) 1f else 0f, tween(160))
        if (press == null) drag = Offset.Zero
    }

    return this
        .graphicsLayer(
            scaleX = 1f - 0.09f * pressAmt + (drag.x / 420f).coerceIn(-0.14f, 0.14f) * pressAmt,
            scaleY = 1f - 0.09f * pressAmt + (drag.y / 900f).coerceIn(-0.07f, 0.07f) * pressAmt
        )
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                press = down.position
                pressing = true
                var moved = 0f
                var last = down.position
                while (true) {
                    val event = awaitPointerEvent()
                    val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) {
                        press = null
                        pressing = false
                        if (moved < 24f) {
                            onClick()
                        }
                        break
                    }
                    val delta = ch.position - last
                    last = ch.position
                    moved += delta.getDistance()
                    drag += delta
                    press = ch.position
                    ch.consume()
                }
            }
        }
        .drawWithContent {
            drawContent()
            val p = press
            if (p != null && glow.value > 0f) {
                val r = size.maxDimension * 0.95f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.34f * glow.value), Color.Transparent),
                        center = p,
                        radius = r
                    ),
                    radius = r,
                    center = p
                )
            }
        }
}

/** 整体按压形变：整块等比缩小，拖动时随手指同向平移，光斑跟随 */
@Composable
private fun Modifier.pressMorph(onClick: (() -> Unit)? = null): Modifier {
    var press by remember { mutableStateOf<Offset?>(null) }
    var drag by remember { mutableStateOf(Offset.Zero) }
    var pressing by remember { mutableStateOf(false) }
    val amt by animateFloatAsState(if (pressing) 1f else 0f, tween(150))
    val glow = remember { Animatable(0f) }
    LaunchedEffect(press != null) {
        glow.animateTo(if (press != null) 1f else 0f, tween(150))
        if (press == null) drag = Offset.Zero
    }
    return this
        .graphicsLayer {
            scaleX = 1f - 0.04f * amt
            scaleY = 1f - 0.04f * amt
            translationX = drag.x * 0.22f * amt
            translationY = drag.y * 0.22f * amt
        }
        .pointerInput(onClick) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                press = down.position
                pressing = true
                var moved = 0f
                var last = down.position
                while (true) {
                    val e = awaitPointerEvent()
                    val ch = e.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) {
                        press = null
                        pressing = false
                        if (moved < 24f && onClick != null) onClick()
                        break
                    }
                    val d = ch.position - last
                    last = ch.position
                    drag += d
                    moved += d.getDistance()
                    press = ch.position
                }
            }
        }
        .drawWithContent {
            drawContent()
            val p = press
            if (p != null && glow.value > 0f) {
                val r = size.maxDimension * 0.9f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f * glow.value), Color.Transparent),
                        center = p,
                        radius = r
                    ),
                    radius = r,
                    center = p
                )
            }
        }
}

/** 通用“分享”图标：三个节点 + 两条连线 */
private val ShareVector: ImageVector by lazy {
    fun ImageVector.Builder.dot(cx: Float, cy: Float, r: Float) = path(fill = SolidColor(Color.White)) {
        moveTo(cx, cy - r * 1.08f)
        lineTo(cx + r * 0.78f, cy - r * 0.38f)
        lineTo(cx + r, cy)
        lineTo(cx + r * 0.78f, cy + r * 0.38f)
        lineTo(cx, cy + r * 1.08f)
        lineTo(cx - r * 0.78f, cy + r * 0.38f)
        lineTo(cx - r, cy)
        lineTo(cx - r * 0.78f, cy - r * 0.38f)
        close()
    }

    ImageVector.Builder("Share", 24.dp, 24.dp, 24f, 24f)
        // 连线（上）
        .path(fill = SolidColor(Color.White)) {
            moveTo(6.4f, 10.9f)
            lineTo(17.0f, 6.3f)
            lineTo(17.0f, 7.7f)
            lineTo(6.4f, 12.3f)
            close()
        }
        // 连线（下）
        .path(fill = SolidColor(Color.White)) {
            moveTo(6.4f, 11.7f)
            lineTo(17.0f, 16.3f)
            lineTo(17.0f, 17.7f)
            lineTo(6.4f, 13.1f)
            close()
        }
        .dot(5f, 12f, 2.7f)
        .dot(18.4f, 6.2f, 2.7f)
        .dot(18.4f, 17.8f, 2.7f)
        .build()
}

private val HomeVector: ImageVector by lazy {
    ImageVector.Builder("Home", 24.dp, 24.dp, 24f, 24f)
        .path(fill = SolidColor(Color.White)) {
            moveTo(12f, 3.2f)
            lineTo(2f, 12f)
            lineTo(5f, 12f)
            lineTo(5f, 21f)
            lineTo(10f, 21f)
            lineTo(10f, 15f)
            lineTo(14f, 15f)
            lineTo(14f, 21f)
            lineTo(19f, 21f)
            lineTo(19f, 12f)
            lineTo(22f, 12f)
            close()
        }
        .build()
}

private val StarVector: ImageVector by lazy {
    ImageVector.Builder("Star", 24.dp, 24.dp, 24f, 24f)
        .path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2.6f)
            lineTo(14.9f, 8.5f)
            lineTo(21.4f, 9.4f)
            lineTo(16.7f, 14f)
            lineTo(17.8f, 20.5f)
            lineTo(12f, 17.4f)
            lineTo(6.2f, 20.5f)
            lineTo(7.3f, 14f)
            lineTo(2.6f, 9.4f)
            lineTo(9.1f, 8.5f)
            close()
        }
        .build()
}

/** 头像菜单常用图标：复制链接、刷新、浏览器打开、字号示例。 */
private val CopyVector: ImageVector by lazy {
    ImageVector.Builder("Copy", 24.dp, 24.dp, 24f, 24f)
        .path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f) {
            moveTo(8.5f, 7.5f); lineTo(19f, 7.5f); lineTo(19f, 20f); lineTo(8.5f, 20f); close()
        }
        .path(stroke = SolidColor(Color.White), strokeLineWidth = 1.7f) {
            moveTo(5f, 16.5f); lineTo(5f, 4f); lineTo(15f, 4f); lineTo(15f, 7.5f)
        }
        .build()
}

/** 拖动排序把手：三条横线。 */
private val DragHandleVector: ImageVector by lazy {
    ImageVector.Builder("DragHandle", 24.dp, 24.dp, 24f, 24f)
        .path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f) {
            moveTo(5f, 8f); lineTo(19f, 8f)
            moveTo(5f, 12f); lineTo(19f, 12f)
            moveTo(5f, 16f); lineTo(19f, 16f)
        }
        .build()
}


private val RefreshVector: ImageVector by lazy {
    ImageVector.Builder("Refresh", 24.dp, 24.dp, 24f, 24f)
        .path(stroke = SolidColor(Color.White), strokeLineWidth = 1.8f) {
            val cx = 12f; val cy = 12f; val r = 7.2f
            for (i in 0..15) {
                val a = Math.toRadians(35.0 + i * 18.0)
                val x = cx + r * kotlin.math.cos(a).toFloat()
                val y = cy + r * kotlin.math.sin(a).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        .path(fill = SolidColor(Color.White)) {
            moveTo(17.4f, 4.2f); lineTo(19.6f, 10.1f); lineTo(13.5f, 8.0f); close()
        }
        .build()
}

private val BrowserVector: ImageVector by lazy {
    ImageVector.Builder("Browser", 24.dp, 24.dp, 24f, 24f)
        .path(stroke = SolidColor(Color.White), strokeLineWidth = 1.6f) {
            val cx = 12f; val cy = 12f; val r = 7.6f
            for (i in 0..31) {
                val a = Math.PI * 2 * i / 32.0
                val x = cx + r * kotlin.math.cos(a).toFloat()
                val y = cy + r * kotlin.math.sin(a).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        .path(stroke = SolidColor(Color.White), strokeLineWidth = 1.4f) {
            moveTo(4.6f, 12f); lineTo(19.4f, 12f)
            moveTo(12f, 4.4f)
            lineTo(7.6f, 12f)
            lineTo(12f, 19.6f)
            lineTo(16.4f, 12f)
            lineTo(12f, 4.4f)
        }
        .build()
}

/** 字体大小菜单的 Aa 示例：取系统字体的真实字形轮廓生成矢量，按目标字号缩放，边缘不会失真。 */
private val aaVectorCache = HashMap<Int, ImageVector>()

private fun aaVector(scale: Float): ImageVector {
    val bucket = (scale.coerceIn(0.78f, 1.5f) * 100).roundToInt()
    return aaVectorCache.getOrPut(bucket) { buildAaVector(bucket / 100f) }
}

private fun buildAaVector(scale: Float): ImageVector {
    val typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    // 用最大档位算固定缩放系数，小档位才会真的比大档位小；不能每档各自铺满图标框。
    val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = 13f * 1.5f
    }
    val refGlyph = android.graphics.Path()
    refPaint.getTextPath("Aa", 0, 2, 0f, 0f, refGlyph)
    val refBounds = android.graphics.RectF()
    refGlyph.computeBounds(refBounds, true)
    val fit = minOf(
        19.2f / refBounds.width().coerceAtLeast(0.01f),
        19.2f / refBounds.height().coerceAtLeast(0.01f)
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = 13f * scale
    }
    val glyph = android.graphics.Path()
    paint.getTextPath("Aa", 0, 2, 0f, 0f, glyph)
    val bounds = android.graphics.RectF()
    glyph.computeBounds(bounds, true)
    val dx = 12f - (bounds.left + bounds.width() / 2f) * fit
    val dy = 12f - (bounds.top + bounds.height() / 2f) * fit
    val builder = ImageVector.Builder("Aa_${scale}", 24.dp, 24.dp, 24f, 24f)
    builder.path(
        fill = SolidColor(Color.White),
        pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
    ) {
        val measure = PathMeasure(glyph, false)
        var contour = 0
        do {
            val len = measure.length
            if (len > 0.1f) {
                val steps = (len / 0.28f).toInt().coerceIn(24, 720)
                val pos = FloatArray(2)
                val tan = FloatArray(2)
                for (i in 0..steps) {
                    if (measure.getPosTan(len * i / steps, pos, tan)) {
                        val x = pos[0] * fit + dx
                        val y = pos[1] * fit + dy
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                close()
                contour++
            }
        } while (measure.nextContour())
    }
    return builder.build()
}

private val AaVector: ImageVector by lazy { aaVector(1f) }

/** 删除图标走矢量，才能直接交给 COUI 导航胶囊的 icon 槽。 */
private val TrashVector: ImageVector by lazy {
    ImageVector.Builder("Trash", 24.dp, 24.dp, 24f, 24f)
        .path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 2f) {
            moveTo(5f, 7f)
            lineTo(19f, 7f)
            moveTo(9f, 7f)
            lineTo(9f, 4f)
            lineTo(15f, 4f)
            lineTo(15f, 7f)
            moveTo(6.6f, 7f)
            lineTo(7.7f, 21f)
            lineTo(16.3f, 21f)
            lineTo(17.4f, 7f)
            moveTo(10f, 10f)
            lineTo(10.4f, 18f)
            moveTo(14f, 10f)
            lineTo(13.6f, 18f)
        }
        .build()
}

private val HistoryVector: ImageVector by lazy {
    ImageVector.Builder("History", 24.dp, 24.dp, 24f, 24f)
        .path(fill = SolidColor(Color.White), pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd) {
            val cx = 12f
            val cy = 12f
            fun ring(radius: Float) {
                for (i in 0 until 24) {
                    val a = Math.PI * 2 * i / 24.0
                    val x = cx + radius * kotlin.math.cos(a).toFloat()
                    val y = cy + radius * kotlin.math.sin(a).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            ring(9f)
            ring(7f)
        }
        .path(fill = SolidColor(Color.White)) {
            moveTo(11.1f, 7.2f)
            lineTo(12.9f, 7.2f)
            lineTo(12.9f, 12.4f)
            lineTo(17.2f, 12.4f)
            lineTo(17.2f, 14.2f)
            lineTo(11.1f, 14.2f)
            close()
        }
        .build()
}

@Composable
internal fun IconImg(image: ImageVector, size: Dp, tint: Color) {
    // 17.0.1 起 COUI 提供公开 Icon 组件，着色、固有尺寸兜底都交给官方实现。
    CouiIcon(
        modifier = Modifier.size(size),
        imageVector = image,
        contentDescription = null,
        tint = tint
    )
}

internal class PressDragState {
    val bounds = androidx.compose.runtime.mutableStateMapOf<Int, androidx.compose.ui.geometry.Rect>()
    var hover by mutableStateOf(-1)
    /** 手指是否真的从按下项滑到了另一项；直接点按不算 */
    var dragging by mutableStateOf(false)
    /** 手指是否发生过超过 touchSlop 的位移；用于区分点按与按压拖动 */
    var moved by mutableStateOf(false)
    /** 菜单整块在根坐标系里的位置，用来判断手指是否已经拖出菜单 */
    var panel by mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    /** 手指的 Y（根坐标系），拖出菜单后高亮也要继续跟到这里 */
    var pointerY by mutableStateOf(-1f)
    var pointerX by mutableStateOf(-1f)
    var inside by mutableStateOf(true)
    var onCommit: ((Int) -> Unit)? = null
    /** 当前这组导航/菜单项的长按回调；没有设置时不影响原有点按与拖动。 */
    var onLongPress: ((Int) -> Unit)? = null
    /** 哪些项支持长按。其余项按久一点仍然只算点按，不吞掉原操作。 */
    var allowLongPress: ((Int) -> Boolean)? = null
    /** 这一次按压已经触发过长按，松手时不再当成点按。 */
    var longPressed by mutableStateOf(false)

    fun reset() {
        hover = -1
        pointerY = -1f
        pointerX = -1f
        inside = true
        dragging = false
        moved = false
        longPressed = false
    }
}

/** 按住后手指可以滑到同组其它项：高亮跟着走，松手执行所在项 */
private fun Modifier.pressDragTarget(state: PressDragState, index: Int): Modifier = composed {
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val handler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val longPress = remember(index, state) {
        Runnable {
            if (!state.moved && state.hover == index && state.onLongPress != null &&
                state.allowLongPress?.invoke(index) != false
            ) {
                state.longPressed = true
                state.onLongPress?.invoke(index)
            }
        }
    }
    androidx.compose.runtime.DisposableEffect(handler, longPress) {
        onDispose { handler.removeCallbacks(longPress) }
    }
    this
        .onGloballyPositioned {
            origin = it.positionInRoot()
            state.bounds[index] = androidx.compose.ui.geometry.Rect(
                origin, androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())
            )
        }
        .pointerInput(index, state) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val start = down.position
                val absDown = androidx.compose.ui.geometry.Offset(origin.x + down.position.x, origin.y + down.position.y)
                state.hover = index
                state.pointerY = absDown.y
                state.pointerX = absDown.x
                state.inside = state.panel == androidx.compose.ui.geometry.Rect.Zero ||
                    state.panel.contains(absDown)
                state.dragging = false
                state.longPressed = false
                if (state.onLongPress != null) {
                    handler.postDelayed(longPress, viewConfiguration.longPressTimeoutMillis)
                }
                var last = index
                while (true) {
                    val e = awaitPointerEvent()
                    val ch = e.changes.firstOrNull() ?: break
                    val pt = androidx.compose.ui.geometry.Offset(origin.x + ch.position.x, origin.y + ch.position.y)
                    state.pointerY = pt.y
                    state.pointerX = pt.x
                    state.inside = state.panel == androidx.compose.ui.geometry.Rect.Zero ||
                        state.panel.contains(pt)
                    // 手指要真的滑出一段距离才算拖动；直接点按时轻微抖动不算
                    if ((ch.position - start).getDistance() > viewConfiguration.touchSlop) {
                        state.moved = true
                        handler.removeCallbacks(longPress)
                        val hit = state.bounds.entries
                            .sortedBy { it.value.top }
                            .firstOrNull { it.value.contains(pt) }
                        if (hit != null) {
                            if (hit.key != last) state.dragging = true
                            last = hit.key
                            state.hover = hit.key
                        } else {
                            state.dragging = true
                        }
                    }
                    if (!ch.pressed) break
                }
                handler.removeCallbacks(longPress)
                // 松手时手指在菜单外：不执行任何功能，高亮直接复位消失
                val onRow = state.bounds[state.hover]
                    ?.contains(androidx.compose.ui.geometry.Offset(state.pointerX, state.pointerY)) == true
                if (state.inside && state.hover >= 0 && onRow && !state.longPressed) {
                    state.onCommit?.invoke(last)
                }
                state.reset()
            }
        }
}

@Composable
private fun NavButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    dragState: PressDragState? = null,
    dragIndex: Int = -1,
    showActiveBg: Boolean = true,
    onClick: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val hot = active
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (hot && showActiveBg) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (dragState != null) Modifier.pressDragTarget(dragState, dragIndex)
                else Modifier.clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { onClick() }
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconImg(icon, 20.dp, if (hot) colors.accent else colors.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Txt(
            label,
            size = 11.sp,
            color = if (hot) colors.accent else colors.onSurfaceVariant,
            weight = if (hot) FontWeight.SemiBold else null
        )
    }
}

@Composable
private fun NavButtonSlot(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    dragState: PressDragState? = null,
    dragIndex: Int = -1,
    showActiveBg: Boolean = true,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val hot = active
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (hot && showActiveBg) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
            .then(
                if (dragState != null) Modifier.pressDragTarget(dragState, dragIndex)
                else Modifier.clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { onClick() }
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()
        Spacer(Modifier.height(2.dp))
        Txt(
            label,
            size = 11.sp,
            color = if (hot) colors.accent else colors.onSurfaceVariant,
            weight = if (hot) FontWeight.SemiBold else null
        )
    }
}

/** 五角星：收藏用（COUI 图标集里没有星形） */
@Composable
private fun IconStar(size: Dp = 20.dp, color: Color = CouiTheme.colorScheme.onSurface) {
    Canvas(Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val rOut = this.size.minDimension * 0.46f
        val rIn = rOut * 0.42f
        val p = androidx.compose.ui.graphics.Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) rOut else rIn
            // 从正上方开始，每 36° 一个顶点
            val ang = (-90.0 + i * 36.0) * Math.PI / 180.0
            val x = cx + (r * kotlin.math.cos(ang)).toFloat()
            val y = cy + (r * kotlin.math.sin(ang)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        drawPath(p, color = color)
    }
}

/** 浏览记录图标：带指针的时钟（COUI 图标集里没有时钟/历史） */
@Composable
private fun IconHistory(c: Color) {
    Canvas(Modifier.size(20.dp)) {
        val sw = 1.7.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.width * 0.40f
        drawCircle(c, radius = r, center = androidx.compose.ui.geometry.Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
        // 时针 / 分针
        drawLine(c, androidx.compose.ui.geometry.Offset(cx, cy), androidx.compose.ui.geometry.Offset(cx, cy - r * 0.72f), sw)
        drawLine(c, androidx.compose.ui.geometry.Offset(cx, cy), androidx.compose.ui.geometry.Offset(cx + r * 0.62f, cy), sw)
    }
}

@Composable
internal fun SearchDialog(
    history: List<String>,
    onDeleteHistory: (String) -> Unit,
    onCancel: () -> Unit,
    onSearch: (String) -> Unit,
    backdrop: CouiBackdrop?,
    placeholder: String = "搜索帖子、作者、关键词",
    liveQuery: Boolean = false,
    initialText: String = "",
    onQueryChange: (String) -> Unit = {},
    recordResultSpot: Boolean = true,
    showModePicker: Boolean = false,
    searchMode: String = SearchKind.Forum.mod,
    onSearchMode: (String) -> Unit = {}
) {
    val colors = CouiTheme.colorScheme
    val kind = SearchKind.fromMod(searchMode)
    var text by remember { mutableStateOf(initialText) }
    // 首帧先保持不可见，再切到可见，才能让遮罩和输入栏真正播放入场动画。
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    var barRect by remember { mutableStateOf(Rect.Zero) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun dismiss(after: () -> Unit = onCancel) {
        if (!shown) return
        keyboard?.hide()
        focusManager.clearFocus()
        shown = false
        scope.launch {
            delay(260)
            after()
        }
    }
    fun submit(raw: String) {
        val query = raw.trim()
        if (liveQuery) {
            keyboard?.hide()
            focusManager.clearFocus()
            return
        }
        if (query.isEmpty()) return
        // 搜索结果是整页展开：把输入栏的位置留给页面转场，进入和退出都从这颗搜索胶囊长出来。
        if (recordResultSpot && barRect.width > 1f && barRect.height > 1f) {
            openSpots["search-result"] = barRect
        }
        dismiss { onSearch(query) }
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { dismiss() }
            )
        }
        AnimatedVisibility(
            visible = shown,
            enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeIn(tween(220, delayMillis = 20)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { }
            ) {
                if (history.isNotEmpty()) {
                    // 搜索历史支持换行，不再只横向排一行；每颗胶囊仍保留独立模糊材质和删除键。
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        history.forEach { q ->
                            HistoryChip(q, backdrop, { submit(q) }, { onDeleteHistory(q) })
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().onGloballyPositioned { barRect = it.boundsInRoot() }) {
                    CouiMessageField(
                        value = text,
                        onValueChange = {
                            text = it
                            if (liveQuery) onQueryChange(it)
                        },
                        placeholder = if (showModePicker) kind.placeholder else placeholder,
                        onSubmit = { submit(it) },
                        backdrop = backdrop,
                        leading = if (showModePicker) {
                            { SearchModeChip(kind, onSearchMode) }
                        } else null
                    )
                }
            }
        }
    }
}

/** 搜索框最前面的范围选择：帖子 / 日志 / 相册 / 群组 / 用户。 */
@Composable
private fun SearchModeChip(
    kind: SearchKind,
    onSearchMode: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    val anchor = rememberCouiMenuAnchor()
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier
            .couiMenuAnchor(anchor)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) { open = true }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Txt(kind.label, size = 14.sp, weight = FontWeight.Medium, color = colors.accent, maxLines = 1)
        Spacer(Modifier.width(2.dp))
        Txt("▾", size = 11.sp, color = colors.accent)
    }
    CouiMenu(
        expanded = open,
        onDismissRequest = { open = false },
        items = SearchKind.entries.map { item ->
            CouiMenuItem(
                value = item.mod,
                text = item.label,
                selected = item == kind
            )
        },
        onItemClick = { picked ->
            open = false
            onSearchMode(picked.value)
        },
        anchor = anchor,
        offset = DpOffset(0.dp, 8.dp),
        showSelectionCheckmark = true
    )
}

/** 横向搜索历史胶囊：文字和 ✕ 在同一颗模糊材质胶囊里，✕ 不单独占位。 */
@Composable
private fun HistoryChip(
    text: String,
    backdrop: CouiBackdrop?,
    onSearch: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val shape = RoundedCornerShape(18.dp)
    val glass = if (BackdropSupportsChip(backdrop)) {
        Modifier.drawCouiBackdrop(
            backdrop = backdrop!!,
            shape = { shape },
            effects = { blur(16.dp.toPx()) },
            onDrawSurface = { drawRect(colors.container.copy(alpha = if (dark) 0.45f else 0.55f)) }
        )
    } else {
        Modifier.background(colors.container.copy(alpha = 0.7f))
    }
    Row(
        Modifier
            .height(36.dp)
            .clip(shape)
            .then(glass)
            .border(1.dp, colors.onSurface.copy(alpha = 0.10f), shape)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Txt(
            text,
            modifier = Modifier
                .widthIn(max = 220.dp)
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { onSearch() },
            size = 13.sp,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { onDelete() },
            contentAlignment = Alignment.Center
        ) {
            Txt("✕", size = 12.sp, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun CouiFallbackSearchBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.container.copy(alpha = 0.92f))
                .border(1.dp, colors.onSurface.copy(alpha = 0.10f), RoundedCornerShape(24.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UnderlinedTextField(
                modifier = Modifier.weight(1f),
                value = text,
                onValueChange = onTextChange,
                autoFocus = true,
                clearable = true,
                placeholder = "搜索帖子、作者、关键词",
                leading = { IconImg(CouiIcons.Outlined.Search, 18.dp, colors.onSurfaceVariant) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() })
            )
        }
        Spacer(Modifier.width(8.dp))
        Txt("取消", Modifier.pressMorph(onCancel).padding(8.dp), size = 14.sp, color = colors.accent)
    }
}

private fun BackdropSupportsChip(backdrop: CouiBackdrop?): Boolean =
    backdrop != null

@Composable
fun Txt(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    size: androidx.compose.ui.unit.TextUnit = 15.sp,
    weight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
    lineHeight: Float = 1.45f,
    overflow: TextOverflow = TextOverflow.Clip,
    decoration: TextDecoration? = null
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontWeight = weight,
            textAlign = align ?: TextAlign.Start,
            lineHeight = (size.value * lineHeight).sp,
            textDecoration = decoration
        ),
        maxLines = maxLines,
        overflow = overflow
    )
}

/** 帖子详情页横滑切帖的共享状态：ScenePage 整个页面跟手平移，ThreadView 负责手势。 */
private class ThreadSwipeState {
    /** 根页面作用域：横切后旧帖子页会被移除，延时清状态不能挂在旧页的 rememberCoroutineScope 上。 */
    var hostScope: kotlinx.coroutines.CoroutineScope? = null
    var ownerKey by mutableStateOf("")
    var offsetX by mutableFloatStateOf(0f)
    var pageWidth by mutableFloatStateOf(1f)
    var direction by mutableIntStateOf(0)
    var targetUrl by mutableStateOf("")
    var targetTitle by mutableStateOf("")
    var settling by mutableStateOf(false)

    fun resetLater(owner: String, delayMs: Long) {
        val scope = hostScope
        if (scope == null) {
            reset()
            return
        }
        scope.launch {
            delay(delayMs)
            if (ownerKey == owner) reset()
        }
    }

    fun reset() {
        ownerKey = ""
        offsetX = 0f
        direction = 0
        targetUrl = ""
        targetTitle = ""
        settling = false
    }
}

private val LocalThreadSwipeState = staticCompositionLocalOf<ThreadSwipeState?> { null }

/** 楼内跳转目标。不走帖子页那长串参数，避免 onCreate 的 Compose 方法超过 64KB。 */
internal object ThreadJump {
    var postFocus by mutableStateOf<String?>(null)
}

@Composable
private fun JumpToPostEffect(
    page: ThreadPage?,
    listState: androidx.compose.foundation.lazy.LazyListState,
) {
    val postFocus = ThreadJump.postFocus
    LaunchedEffect(postFocus, page?.posts?.size, page?.pageNo) {
        val pid = postFocus ?: return@LaunchedEffect
        val idx = page?.posts?.indexOfFirst { it.pid == pid } ?: -1
        if (idx >= 0) {
            // 第 0 项是标题卡，楼层从 1 开始。
            listState.scrollToItem(idx + 1)
        }
        ThreadJump.postFocus = null
    }
}

/** 帖子正文/评论区的系统文本选择容器，并在选区菜单追加「分享」。 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SelectableTextContainer(content: @Composable () -> Unit) {
    val selectionState = rememberSelectionState()
    val context = androidx.compose.ui.platform.LocalContext.current
    SelectionContainer(
        modifier = Modifier.appendTextContextMenuComponents {
            item("share-selection", "分享") {
                val text = selectionState.selectedTexts.joinToString("\n") { it.text }
                if (text.isNotBlank()) {
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(android.content.Intent.createChooser(send, "分享文本"))
                }
                close()
            }
        },
        state = selectionState
    ) { content() }
}

/** 这次导航是返回。推入新页时为 false，这样被盖住的页面不会跟着缩回去。 */
internal object NavMotion {
    var popping = false
    /** 这次推入还没把新页从点击区域展开。过渡开始前新页不能先铺满屏幕。 */
    var enterHeld by mutableStateOf(false)
    /** 系统侧滑返回进行中。点击位置的缩放先让开。 */
    var predictive = false
    /** 这次弹出是从侧滑手势来的。松手后的过渡不再套点击位置的缩放。 */
    var gestureCommit = false
    /** NavigationEvent.EDGE_LEFT = 0，EDGE_RIGHT = 1。 */
    var gestureEdge = 0
    /**
     * 已经在屏幕上展开过的进入代号。预测性返回取消时栈顶没变，代号也不会变，
     * 导航库却会再跑一场正向过渡；代号对得上就说明这不是一次新的点击进入。
     */
    var settledToken = 0
}

/** 每个点击区域对应的进入代号。同一页再次打开会换成新代号，取消手势不会。 */
private val pageEnterTokens = HashMap<String, Int>()

private val openSpots = mutableStateMapOf<String, Rect>()

internal fun threadBoundsKey(url: String): String {
    val tid = Regex("thread-(\\d+)").find(url)?.groupValues?.get(1)
        ?: Regex("tid=(\\d+)").find(url)?.groupValues?.get(1)
    return "thread:" + (tid ?: url)
}

/** 板块卡片的锚点键：带标签的用 fid+typeid，普通板块只用 fid。 */
private fun blogBoundsKey(url: String): String {
    val id = Regex("blog-(\\d+)-(\\d+)").find(url)?.let { it.groupValues[1] + "-" + it.groupValues[2] }
        ?: Regex("[?&]id=(\\d+)").find(url)?.groupValues?.get(1)
    return "blog:" + (id ?: url)
}

private fun profileBoundsKey(uid: String): String = "profile:$uid"

/** 识别帖子正文/评论里的个人空间链接，点击时在应用内打开个人主页。 */
internal fun profileUidFromText(raw: String): String? {
    if (!raw.contains("gamemale.com", ignoreCase = true)) return null
    val url = raw.replace("&amp;", "&")
    Regex("""space-uid-([1-9]\d*)""").find(url)?.groupValues?.get(1)?.let { return it }
    if (url.contains("home.php") && url.contains("mod=space")) {
        val doParam = Regex("""[?&]do=([A-Za-z]+)""").find(url)?.groupValues?.get(1)
        if (doParam == null || doParam == "index" || doParam == "profile") {
            Regex("""[?&]uid=([1-9]\d*)""").find(url)?.groupValues?.get(1)?.let { return it }
        }
    }
    return null
}

/** 计算文本段落中某段字符的屏幕位置，供个人主页从链接位置展开。 */
private fun textRangeBounds(
    layout: androidx.compose.ui.text.TextLayoutResult,
    start: Int,
    end: Int,
    origin: androidx.compose.ui.geometry.Offset
): Rect? {
    val len = layout.layoutInput.text.length
    if (len <= 0 || end <= start) return null
    val s = start.coerceIn(0, len - 1)
    val e = (end - 1).coerceIn(s, len - 1)
    val a = layout.getBoundingBox(s)
    val b = layout.getBoundingBox(e)
    return Rect(
        minOf(a.left, b.left) + origin.x,
        minOf(a.top, b.top) + origin.y,
        maxOf(a.right, b.right) + origin.x,
        maxOf(a.bottom, b.bottom) + origin.y
    ).takeIf { it.width > 1f && it.height > 1f }
}

private fun boardBoundsKey(url: String): String? {
    val fid = Regex("[?&]fid=(\\d+)").find(url)?.groupValues?.get(1)
        ?: Regex("forum-(\\d+)-\\d+").find(url)?.groupValues?.get(1)
        ?: return null
    val typeId = Regex("[?&]typeid=(\\d+)").find(url)?.groupValues?.get(1)
    return if (typeId != null) "board:" + fid + ":" + typeId else "board:" + fid
}

private fun messageThreadBoundsKey(uid: String): String? =
    if (uid.isBlank()) null else "message-thread:" + uid

private fun pageBoundsKey(page: AppRoute): String? = when (page) {
    is AppRoute.Thread -> threadBoundsKey(page.url)
    is AppRoute.Blog -> blogBoundsKey(page.url)
    is AppRoute.Profile -> profileBoundsKey(page.uid)
    is AppRoute.Forum -> if (page.url.contains("search.php")) "search-result" else boardBoundsKey(page.url)
    is AppRoute.ProfileSearch -> "search-result"
    AppRoute.Search -> "search"
    AppRoute.Settings -> "settings"
    AppRoute.DataManage -> "data-manage"
    AppRoute.Attachments -> "attachments"
    AppRoute.Points -> "points"
    AppRoute.MedalShop -> "medal-shop"
    AppRoute.MyMedals -> "my-medals"
    is AppRoute.MedalDetail -> medalDetailBoundsKey(page.source, page.id)
    AppRoute.Messages -> "messages"
    is AppRoute.MessageThread -> messageThreadBoundsKey(page.uid)
    else -> null
}

/** 供消息正文里的链接登记跳转起点，点链接时也能沿用同一套展开转场。 */
internal fun recordPageSpot(key: String?, bounds: androidx.compose.ui.geometry.Rect) {
    if (key != null && bounds.width > 1f && bounds.height > 1f) openSpots[key] = bounds
}

/** 私信头像等入口登记个人主页展开转场起点。 */
internal fun recordProfileSpot(uid: String, bounds: androidx.compose.ui.geometry.Rect) {
    if (uid.isNotBlank()) recordPageSpot(profileBoundsKey(uid), bounds)
}

internal fun messageLinkBoundsKey(raw: String): String? {
    val url = raw.trim()
    if (url.isBlank()) return null
    profileUidFromText(url)?.takeIf { it.isNotBlank() }?.let { return profileBoundsKey(it) }
    Site.threadTidOf(url)?.takeIf { it.isNotBlank() }?.let { return threadBoundsKey(url) }
    return null
}

/** 页面标题放到 AppUi 外面算，避免 ScenePage 再捕获一轮参数把方法撑过寄存器上限。 */
private fun appSceneTitle(
    page: AppRoute,
    homePage: Int,
    watchSelecting: Boolean,
    historySelecting: Boolean,
    watchSelectionCount: Int,
    historySelectionCount: Int,
    attachSelecting: Boolean,
    attachSelectionCount: Int,
    profileName: String?,
    blogTitle: String?,
    threadTitle: String?,
    medalTitle: String? = null
): String = when (page) {
    AppRoute.Home -> when (homePage) {
        FOLLOW_TAB -> "关注"
        EXPLORE_TAB -> "发现"
        else -> when {
            watchSelecting -> "已选择 " + watchSelectionCount + " 项"
            historySelecting -> "已选择 " + historySelectionCount + " 项"
            else -> "我的"
        }
    }
    AppRoute.Settings -> "设置"
    AppRoute.DataManage -> "数据管理"
    AppRoute.Search -> "搜索"
    AppRoute.Attachments -> if (attachSelecting) "已选择 " + attachSelectionCount + " 项" else "附件管理"
    AppRoute.Points -> "我的积分"
    AppRoute.MedalShop -> "勋章商城"
    AppRoute.MyMedals -> "我的勋章"
    is AppRoute.MedalDetail -> medalTitle?.takeIf { it.isNotBlank() } ?: "勋章详情"
    AppRoute.Messages -> "消息"
    is AppRoute.MessageThread -> page.name.ifBlank { "私信" }
    is AppRoute.Forum -> page.title.ifEmpty { "版块" }
    is AppRoute.Profile -> profileName?.takeIf { it.isNotBlank() } ?: page.name.ifEmpty { "个人主页" }
    is AppRoute.ProfileSearch -> "搜索：" + page.query
    is AppRoute.Thread -> threadTitle?.takeIf { it.isNotBlank() } ?: page.title.ifEmpty { "帖子" }
    is AppRoute.Blog -> blogTitle?.takeIf { it.isNotBlank() } ?: page.title.ifEmpty { "日志" }
    AppRoute.Deep -> "帖子"
}


private class SceneHost(
    val rootPager: androidx.compose.foundation.pager.PagerState,
    val watchSelecting: Boolean,
    val historySelecting: Boolean,
    val attachSelecting: Boolean,
    val loggedIn: Boolean,
    val overlay: OverlayDeps,
    val watchTidSaved: Boolean,
    val blurBg: Boolean,
    val nav: AppNavigation,
    val setMenuBlur: (PageBlur?) -> Unit,
    val setChromeBackdrop: (CouiBackdrop?) -> Unit,
    val watchSelectionCount: Int,
    val historySelectionCount: Int,
    val attachSelectionCount: Int,
    val colors: com.itos.coui.theme.CouiColorScheme,
    val barH: androidx.compose.ui.unit.Dp,
    val dataManage: DataManageUi,
    val loginName: String?,
    val avatarUrl: String?,
    val dark: Boolean,
    val topMenuAnchor: com.itos.coui.menu.CouiMenuAnchor,
    val topMenuOpen: Boolean,
    val setTopMenuOpen: (Boolean) -> Unit,
    val bumpHistoryExit: () -> Unit,
    val bumpSelectAll: () -> Unit,
    val selectionAllSelected: Boolean,
    val followTabActive: Boolean,
    val follows: List<FollowStore.Entry>,
    val followIndex: Int,
    val replyOpen: Boolean,
    val taskUi: PostTaskUi,
    val searchHistory: List<String>,
    val homeChrome: @Composable androidx.compose.foundation.layout.BoxScope.(PageBlur, CouiBackdrop?, Boolean) -> Unit,
    val replyChrome: @Composable androidx.compose.foundation.layout.BoxScope.(PageBlur, CouiBackdrop?, Boolean) -> Unit,
) {
    val scene: ScenePageDeps get() = overlay.scene
}

private val LocalSceneHost = androidx.compose.runtime.compositionLocalOf<SceneHost> {
    error("SceneHost missing")
}

@Composable
private fun rememberSceneHost(
    rootPager: androidx.compose.foundation.pager.PagerState,
    watchSelecting: Boolean,
    historySelecting: Boolean,
    attachSelecting: Boolean,
    loggedIn: Boolean,
    overlay: OverlayDeps,
    watchTidSaved: Boolean,
    blurBg: Boolean,
    nav: AppNavigation,
    setMenuBlur: (PageBlur?) -> Unit,
    setChromeBackdrop: (CouiBackdrop?) -> Unit,
    watchSelectionCount: Int,
    historySelectionCount: Int,
    attachSelectionCount: Int,
    colors: com.itos.coui.theme.CouiColorScheme,
    barH: androidx.compose.ui.unit.Dp,
    dataManage: DataManageUi,
    loginName: String?,
    avatarUrl: String?,
    dark: Boolean,
    topMenuAnchor: com.itos.coui.menu.CouiMenuAnchor,
    topMenuOpen: Boolean,
    setTopMenuOpen: (Boolean) -> Unit,
    bumpHistoryExit: () -> Unit,
    bumpSelectAll: () -> Unit,
    selectionAllSelected: Boolean,
    followTabActive: Boolean,
    follows: List<FollowStore.Entry>,
    followIndex: Int,
    replyOpen: Boolean,
    taskUi: PostTaskUi,
    searchHistory: List<String>,
    homeChrome: @Composable androidx.compose.foundation.layout.BoxScope.(PageBlur, CouiBackdrop?, Boolean) -> Unit,
    replyChrome: @Composable androidx.compose.foundation.layout.BoxScope.(PageBlur, CouiBackdrop?, Boolean) -> Unit,
): SceneHost = SceneHost(
    rootPager, watchSelecting, historySelecting, attachSelecting, loggedIn, overlay,
    watchTidSaved, blurBg, nav, setMenuBlur, setChromeBackdrop, watchSelectionCount,
    historySelectionCount, attachSelectionCount, colors, barH, dataManage, loginName,
    avatarUrl, dark, topMenuAnchor, topMenuOpen, setTopMenuOpen, bumpHistoryExit, bumpSelectAll,
    selectionAllSelected, followTabActive, follows, followIndex, replyOpen, taskUi,
    searchHistory, homeChrome, replyChrome
)

@Composable
private fun ProvideSceneHost(
    host: SceneHost,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSceneHost provides host, content = content)
}

@Composable
private fun AppScenePage(page: AppRoute, content: @Composable () -> Unit) {
    val host = LocalSceneHost.current
        val selecting = when (page) {
            AppRoute.Home -> host.rootPager.currentPage == PROFILE_TAB && (host.watchSelecting || host.historySelecting)
            AppRoute.Attachments -> host.attachSelecting
            else -> false
        }
        // 板块详情页也要有分享/复制链接/浏览器/刷新/设置这一组。
        val boardOrThread = page is AppRoute.Thread || page is AppRoute.Blog || page is AppRoute.Forum
        val medalPage = page is AppRoute.MedalShop || page is AppRoute.MyMedals || page is AppRoute.MedalDetail
        val shareablePage = boardOrThread || medalPage
        val pageMenu = buildList {
            if (!host.loggedIn) add(Triple("登录", 4) { host.scene.onLogin() })
            if (page is AppRoute.Profile) {
                add(Triple("分享", 0) { host.overlay.profile.onShare() })
                add(Triple("复制链接", 5) { host.overlay.profile.onCopyLink() })
                add(Triple("用浏览器打开", 1) { host.overlay.profile.onOpenBrowser() })
                add(Triple("刷新", 2) { host.overlay.profile.onRefresh() })
                add(Triple(if (host.overlay.profile.blocked) "取消屏蔽" else "屏蔽", 12) { host.overlay.profile.onToggleBlock() })
            } else {
                if (shareablePage) add(Triple("分享", 0) { host.scene.onShare() })
                if (shareablePage) add(Triple("复制链接", 5) { host.scene.onCopyLink() })
                if (shareablePage) add(Triple("用浏览器打开", 1) { host.scene.onOpenBrowser() })
                if (shareablePage) add(Triple("刷新", 2) { host.scene.onRefreshThread() })
                if (page is AppRoute.Thread) add(
                    Triple(if (host.watchTidSaved) "取消收藏" else "收藏", 8) { host.scene.onToggleWatch() }
                )
            }
            if (page !is AppRoute.Settings && page != AppRoute.Attachments && page != AppRoute.DataManage) add(Triple("设置", 3) { host.scene.onSettings() })
        }
        val pageBlur = rememberPageBlur()
        // 顶栏与菜单单独采样正文录制层，不把自身或浮层录进去，避免自引用。
        val contentBackdrop = rememberCouiBackdrop(drawSource = {
            if (pageBlur.ready) drawLayer(pageBlur.layer)
        })
        // 首页四栏是 30 条图文长列表，API34 以下每帧录制整页再模糊会把主线程和
        // 渲染线程压满：日志里 forum ok 之后整 55 秒没有心跳，随后 ANR 被杀，
        // 干净重启也没有异常栈。这里在低版本为列表页关掉整页录制，顶栏底栏走
        // 纯色（solidNav），其余页面维持原样。
        // 发现页需要采样源做顶栏模糊和 ChipTab 材质，单独放行；关注板块少于 4 个时
        // 页面数量少，同样复用发现页的整页采样做渐变模糊，其余首页标签仍走纯色。
        val exploreTabActive = page is AppRoute.Home && host.rootPager.currentPage == EXPLORE_TAB
        val followTabBlur = page is AppRoute.Home &&
            host.rootPager.currentPage == FOLLOW_TAB &&
            host.follows.count { it.kind != FollowStore.KIND_ALL } < 4
        val homeListSolid = page is AppRoute.Home &&
            android.os.Build.VERSION.SDK_INT < 34 && !exploreTabActive && !followTabBlur
        val pageBlurOn = host.blurBg && !homeListSolid
        val overlayChrome = remember { mutableStateOf(false) }
        LaunchedEffect(page, host.rootPager.currentPage) {
            if (page is AppRoute.Home &&
                host.rootPager.currentPage != EXPLORE_TAB &&
                host.rootPager.currentPage != PROFILE_TAB
            ) overlayChrome.value = false
            if (page !is AppRoute.Home && page !is AppRoute.Profile) overlayChrome.value = false
        }
        if (page == host.nav.top) SideEffect {
            host.setMenuBlur(pageBlur)
            host.setChromeBackdrop(contentBackdrop)
        }
        val title = appSceneTitle(
            page = page,
            homePage = host.rootPager.currentPage,
            watchSelecting = host.watchSelecting,
            historySelecting = host.historySelecting,
            watchSelectionCount = host.watchSelectionCount,
            historySelectionCount = host.historySelectionCount,
            attachSelecting = host.attachSelecting,
            attachSelectionCount = host.attachSelectionCount,
            profileName = host.overlay.profile.vm?.overview?.username,
            blogTitle = host.overlay.profile.vm?.blogPage?.subject,
            threadTitle = (page as? AppRoute.Thread)?.let { host.scene.threadOf(it.url)?.subject },
            medalTitle = when (page) {
                AppRoute.MedalShop -> host.overlay.medals.state.selectedShopMedal?.name
                AppRoute.MyMedals -> host.overlay.medals.state.selectedOwnedMedal?.let {
                    it.title.ifBlank { it.name }
                }
                is AppRoute.MedalDetail -> host.overlay.medals.state.selectedShopMedal?.name
                    ?: host.overlay.medals.state.selectedOwnedMedal?.let { it.title.ifBlank { it.name } }
                else -> null
            }
        )
        // 背景、顶栏、内容和本页按钮在同一层里，返回时才是整页一起动。
        // 正文直接画到屏幕上，另外录一份给顶栏和底栏采样。
        // 不能改用 couiBackdrop：它会拿录制层替换正文，新页第一帧那张层是空的，整屏会先闪成空白。
        // Enter 才从点击处展开；InPlace 原地刷新，Swipe 由 NavDisplay 负责横向平移。
        val inPlace = host.nav.arrivalOf(page) != NavArrival.Enter
        val swipeCtrl = LocalThreadSwipeState.current
        val swipeKey = (page as? AppRoute.Thread)?.let { routeTid(it.url).orEmpty() } ?: ""
        val swipeShowNeighbor = page is AppRoute.Thread &&
            swipeCtrl != null && swipeKey.isNotBlank() &&
            swipeCtrl.ownerKey == swipeKey && swipeCtrl.direction != 0
        // Android 14 才支持 COUI 大顶栏里的 #version 300 着色器；Android 13 退回普通 56dp 顶栏，
        // 否则首页/设置页首帧就会在 CouiLargeTopAppBar 的按钮渲染器里编译失败闪退。
        val largeTopBar = (page is AppRoute.Home || page is AppRoute.Settings) && !selecting && floatingChromeAllowed()
        // 折叠状态放在每个页面自己的组合里，既按 tab 保留，也不会被 AppUi 超大组合 lambda 捕获后撑爆方法参数上限。
        val homeLargeBars = if (page is AppRoute.Home) rememberLargeTopBarBehaviors() else null
        val settingsLargeBar = if (page is AppRoute.Settings) {
            CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        } else null
        val largeBehavior = if (!largeTopBar) null else if (page is AppRoute.Settings) {
            settingsLargeBar
        } else when (host.rootPager.currentPage) {
            FOLLOW_TAB -> homeLargeBars?.follow
            EXPLORE_TAB -> homeLargeBars?.explore
            else -> homeLargeBars?.profile
        }
        val statusTop = WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
        val pageBarH = if (largeTopBar) statusTop + CouiTopAppBarDefaults.expandedHeight else host.barH
        DisposableEffect(page) {
            onDispose {
                NavMotion.gestureCommit = false
                NavMotion.predictive = false
            }
        }
        CompositionLocalProvider(
            LocalBarInset provides pageBarH,
            LocalLargeTopBarScroll provides if (largeTopBar) largeBehavior else null,
            LocalOverlayChrome provides overlayChrome
        ) {
        BoxWithConstraints(
            Modifier
                .motionFrom(
                    pageBoundsKey(page),
                    inPlace = inPlace,
                    isTop = page == host.nav.top,
                    enterToken = host.nav.enterToken,
                )
                .fillMaxSize()
                .background(host.colors.background)
        ) {
            val pageWidthPx = constraints.maxWidth.toFloat()
            SideEffect {
                if (swipeCtrl != null) swipeCtrl.pageWidth = pageWidthPx
            }
            if (swipeShowNeighbor) {
                // 邻帖整个详情页（含顶栏与回复条）紧挨当前页一起跟手平移，加载中同样保留骨架。
                val dir = swipeCtrl.direction
                val neighborTitle = swipeCtrl.targetTitle.ifBlank {
                    if (dir > 0) host.overlay.swipe.nextTitle else host.overlay.swipe.prevTitle
                }.ifBlank { "帖子" }
                val neighborPage = host.scene.threadOf(swipeCtrl.targetUrl)
                // 邻帖必须有自己的模糊源：共用当前页的 pageBlur 会让邻帖顶栏模糊出本帖正文。
                val neighborBlur = rememberPageBlur()
                val neighborBackdrop = rememberCouiBackdrop(drawSource = {
                    if (neighborBlur.ready) drawLayer(neighborBlur.layer)
                })
                Box(
                    Modifier
                        .fillMaxSize()
                        // 只用绘制位移跟手，不改节点的布局/命中坐标系：
                        // 否则被平移页面内的横向手势会把局部坐标一起带回，松手前就反复回弹。
                        .drawWithContent {
                            val tx = swipeCtrl.offsetX +
                                if (dir > 0) pageWidthPx else -pageWidthPx
                            translate(left = tx) { this@drawWithContent.drawContent() }
                        }
                        .background(host.colors.background)
                ) {
                    // 登记邻帖自己的 backdrop 采样节点，顶栏主材质与底部回复条都走它。
                    Box(Modifier.matchParentSize().couiBackdrop(neighborBackdrop))
                    Box(
                        Modifier
                            .fillMaxSize()
                            .then(if (pageBlurOn) Modifier.capturePageBlur(neighborBlur) else Modifier)
                    ) {
                        ThreadPreviewPane(
                            page = neighborPage,
                            title = neighborTitle,
                            postStandard = host.dataManage.postStandardMode,
                            onImage = host.scene.onImage,
                            onExternal = host.scene.onExternal
                        )
                    }
                    TopBar(
                        title = neighborTitle,
                        loginName = host.loginName,
                        canBack = true,
                        dark = host.dark,
                        canShare = true,
                        canRefresh = true,
                        onRefresh = {},
                        onOpenBrowser = {},
                        loggedIn = host.loggedIn,
                        avatarUrl = host.avatarUrl,
                        avatarInert = false,
                        showAvatar = true,
                        showSettings = true,
                        onAvatar = {},
                        onBack = {},
                        onToggleDark = {},
                        onSettings = {},
                        onLogin = {},
                        onShare = {},
                        onDump = {},
                        menuOpen = false,
                        onToggleMenu = {},
                        selectionMode = false,
                        onExitSelection = {},
                        onSelectAll = {},
                        selectionAllSelected = false,
                        source = neighborBlur,
                        blur = pageBlurOn,
                        backdrop = if (pageBlurOn) neighborBackdrop else null,
                        menuAnchor = null,
                        showMenu = true,
                        large = false,
                        fallbackBackdrop = neighborBackdrop,
                        drawSurface = !overlayChrome.value,
                        titleClickable = false
                    )
                    if (!host.replyOpen && !FloorReplyUi.open) Box(Modifier.fillMaxSize()) {
                        host.replyChrome(
                            this,
                            neighborBlur,
                            if (host.blurBg) neighborBackdrop else null,
                            false
                        )
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val tx = if (
                            swipeCtrl != null && swipeKey.isNotBlank() &&
                            swipeCtrl.ownerKey == swipeKey
                        ) swipeCtrl.offsetX else 0f
                        translate(left = tx) { this@drawWithContent.drawContent() }
                    }
                    .background(host.colors.background)
            ) {
            // 这个节点不显示内容，只负责把当前页录制层登记成 COUI 顶栏/底栏/浮动按钮的采样源。
            // 之前只 remember 了 backdrop 却没挂到节点上，导致顶栏渐变模糊失效、底栏材质发白。
            Box(Modifier.matchParentSize().couiBackdrop(contentBackdrop))
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (pageBlurOn) Modifier.capturePageBlur(pageBlur) else Modifier)
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (largeTopBar && largeBehavior != null)
                                Modifier.largeBarContentShift(largeBehavior)
                                    .nestedScroll(largeBehavior.nestedScrollConnection)
                            else Modifier
                        )
                ) {
                    Box(Modifier.fillMaxSize().background(host.colors.background))
                    content()
                }
            }
            TopBar(
                selectionMode = selecting,
                onExitSelection = { host.bumpHistoryExit() },
                onSelectAll = { host.bumpSelectAll() },
                selectionAllSelected = host.selectionAllSelected,
                source = pageBlur,
                blur = pageBlurOn,
                backdrop = if (pageBlurOn) contentBackdrop else null,
                menuAnchor = host.topMenuAnchor,
                showMenu = pageMenu.isNotEmpty() && page !is AppRoute.Settings && page != AppRoute.Attachments && page != AppRoute.DataManage,
                menuOpen = host.topMenuOpen && page == host.nav.top,
                onToggleMenu = {
                    if (page is AppRoute.Settings || page == AppRoute.Attachments || page == AppRoute.DataManage) return@TopBar
                    if (pageMenu.size == 1 && !host.topMenuOpen) pageMenu.first().third()
                    else if (pageMenu.isNotEmpty()) host.setTopMenuOpen(!host.topMenuOpen)
                },
                loginName = host.loginName,
                canShare = shareablePage,
                canRefresh = shareablePage,
                onRefresh = host.scene.onRefreshThread,
                onOpenBrowser = host.scene.onOpenBrowser,
                loggedIn = host.loggedIn,
                avatarUrl = host.avatarUrl,
                avatarInert = page is AppRoute.Settings || page == AppRoute.Attachments || page == AppRoute.DataManage,
                showAvatar = page !is AppRoute.Settings && page != AppRoute.DataManage && page != AppRoute.Messages,
                showClearUnread = page == AppRoute.Messages,
                onClearUnread = host.scene.onMarkAllMessagesRead,
                onShare = host.scene.onShare,
                onDump = host.scene.onDump,
                titleClickable = page !is AppRoute.Settings && page != AppRoute.DataManage,
                title = title,
                titleContent = if (page == AppRoute.Home && host.followTabActive && host.follows.size > 3) {
                    { FollowSwitchButton(host.follows, host.followIndex, host.scene.onFollowSelect, large = largeTopBar) }
                } else {
                    null
                },
                large = largeTopBar,
                fallbackBackdrop = contentBackdrop,
                largeScrollBehavior = largeBehavior,
                drawSurface = !overlayChrome.value,
                canBack = page != AppRoute.Home,
                dark = host.dark,
                onSettings = host.scene.onSettings,
                showSettings = page is AppRoute.Forum || page is AppRoute.Thread || page == AppRoute.Home,
                onAvatar = host.scene.onAvatar,
                onBack = host.scene.onBack,
                onToggleDark = host.scene.onToggleDark,
                onLogin = host.scene.onLogin
            )
            Box(Modifier.fillMaxSize()) {
                when (page) {
                    AppRoute.Home -> host.homeChrome(this, pageBlur, if (pageBlurOn) contentBackdrop else null, !pageBlurOn)
                    is AppRoute.Thread -> if (!host.replyOpen && !FloorReplyUi.open) host.replyChrome(
                        this,
                        pageBlur,
                        if (host.blurBg) contentBackdrop else null,
                        routeTid(page.url) in host.taskUi.replyBusy
                    )
                    else -> Unit
                }
            }
            if (page is AppRoute.Profile ||
                (page == AppRoute.Home && host.rootPager.currentPage == PROFILE_TAB)
            ) {
                ProfileSearchChrome(
                    vm = host.overlay.profile.vm,
                    backdrop = if (pageBlurOn) contentBackdrop else null,
                    aboveBottomNav = page == AppRoute.Home,
                    enabled = (page is AppRoute.Profile && !host.overlay.profile.blocked) ||
                        (page == AppRoute.Home && host.loggedIn),
                    showFab = page is AppRoute.Profile && !host.overlay.profile.blocked,
                    searchHistory = host.searchHistory,
                    onDeleteSearchHistory = host.scene.onDeleteSearchHistory,
                    onLocalSearch = { q ->
                        host.overlay.profile.onLocalSearch(q, page == AppRoute.Home)
                    }
                )
            }
            }
        }
        }
    }


/** 跟 motionFrom 的 progress 同一条标准减速曲线，不再叠加三次方造成前段停滞、末段突跳。 */
private val pageMotionEasing: Easing = FastOutSlowInEasing

/**
 * 容器本身几乎不淡。透明度从 1 收到 0.999，只为了让这场过渡真正跑满 420ms：
 * 起止都是 1 时动画会立刻结束，上一页被拆掉，露出的窗口底比页面底色更亮。
 * 推入时新页压在上面；返回时新页（其实是被揭开的那页）沉到底下。
 */
private fun pageBoundsTransform(incomingOnTop: Boolean) = ContentTransform(
    targetContentEnter = fadeIn(tween(420, easing = pageMotionEasing), initialAlpha = 0.999f),
    initialContentExit = fadeOut(tween(420, easing = pageMotionEasing), targetAlpha = 0.999f),
    targetContentZIndex = if (incomingOnTop) 1f else -1f,
    sizeTransform = null,
)

/**
 * 侧滑返回的那一场过渡。导航库按系统进度把离场页滑到屏幕外，
 * 松手确认后同一场滑出播完，页面离开时被移除。上一页从头到尾停在底下。
 * 手势过程中进度要线性对应位移；松手后的收尾再先快后慢。
 */
private fun backSlideTransform(edge: Int, release: Boolean): ContentTransform {
    val easing = if (release) FastOutSlowInEasing else LinearEasing
    val duration = if (release) 280 else 300
    return ContentTransform(
        targetContentEnter = EnterTransition.None,
        initialContentExit = slideOutHorizontally(
            animationSpec = tween(duration, easing = easing),
            targetOffsetX = { width ->
                if (edge == NavigationEvent.EDGE_RIGHT) -width else width
            },
        ),
        targetContentZIndex = -1f,
        sizeTransform = null,
    )
}

/** 记下点击区域在屏幕上的位置，供目标页展开和返回时使用。 */
@Composable
internal fun Modifier.markSpot(key: String?): Modifier {
    if (key == null) return this
    return onGloballyPositioned { coords ->
        val b = coords.boundsInRoot()
        if (openSpots[key] != b) openSpots[key] = b
    }
}

/** 点击时再登记当前元素的屏幕位置；同一用户出现在多个楼层时也能从真正点中的头像展开。 */
@Composable
private fun Modifier.tapSpot(key: String?, onClick: () -> Unit): Modifier {
    if (key == null) return this.clickable(onClick = onClick)
    var bounds by remember { mutableStateOf(Rect.Zero) }
    return this
        .onGloballyPositioned { coords -> bounds = coords.boundsInRoot() }
        .clickable {
            if (bounds.width > 1f && bounds.height > 1f) openSpots[key] = bounds
            onClick()
        }
}

/**
 * 整页从点击区域展开。宽、高分别插值，长宽比从点击区域过渡到目标页。
 * 过渡开始前新页不画。透明度不能走默认的离屏层：那张层第一帧是白的，
 * 比页面底色更亮，会整屏闪一下。
 */
@Composable
private fun Modifier.motionFrom(
    key: String?,
    inPlace: Boolean = false,
    isTop: Boolean = false,
    enterToken: Int = 0,
): Modifier {
    if (key == null || inPlace) return this
    // 新的点击进入才换代号。手势取消时代号已经结算，不能把正在显示的页又记成一次新进入。
    val myToken = if (isTop && enterToken != NavMotion.settledToken) {
        pageEnterTokens[key] = enterToken
        enterToken
    } else {
        pageEnterTokens.getOrPut(key) { enterToken }
    }
    // 进入详情后固定本次导航的点击区域。异步缩略图、缓存正文首帧或列表位移
    // 不能再改变正在插值的 spot，否则从第二项等会发生尺寸变化的卡片进入时会顿一下。
    val spot = remember(key) { openSpots[key] }
    // 这次进入到底跑没跑 420ms 展开，只凭肉眼很难判断，留几条一次性日志定位。
    val motionLog = remember(key) { BooleanArray(4) }
    fun logOnce(slot: Int, msg: String) {
        if (!motionLog[slot]) {
            motionLog[slot] = true
            Diag.log("motion", msg)
        }
    }
    val transition = LocalNavAnimatedContentScope.current.transition
    if (spot == null) {
        // 没有点击锚点（例如从板块列表直接点进子板块）：单独给一场淡入淡出，不再硬切。
        val poppingNow = NavMotion.popping
        val leavingNow = poppingNow && transition.targetState == EnterExitState.PostExit
        val arrivingNow = !poppingNow && transition.targetState == EnterExitState.Visible
        if (NavMotion.predictive || NavMotion.gestureCommit) {
            logOnce(1, "enter $key skip=no-spot gesture")
            return this
        }
        val fade = remember(key) { Animatable(if (arrivingNow) 0f else 1f) }
        LaunchedEffect(key) {
            when {
                arrivingNow -> {
                    NavMotion.enterHeld = false
                    fade.animateTo(1f, tween(300, easing = pageMotionEasing))
                }
                leavingNow -> fade.animateTo(0f, tween(220, easing = pageMotionEasing))
                else -> if (fade.value < 1f) fade.animateTo(1f, tween(180, easing = pageMotionEasing))
            }
        }
        logOnce(1, "enter $key fade no-spot")
        return graphicsLayer {
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = fade.value.coerceIn(0f, 1f)
        }
    }
    logOnce(
        0,
        "enter $key spot=" + spot.width.toInt() + "x" + spot.height.toInt() +
            "@" + spot.left.toInt() + "," + spot.top.toInt() +
            " state=" + transition.currentState + "->" + transition.targetState +
            " held=" + NavMotion.enterHeld
    )
    // 取消侧滑时，当前页会从 PostExit 被拉回 Visible。这不是一次新的打开。
    // 如果还挂上 420ms 的点击展开，帖子会从头再播一遍，看起来像刷新。
    val restoring = transition.currentState == EnterExitState.PostExit &&
        transition.targetState == EnterExitState.Visible
    if (restoring) {
        logOnce(1, "enter $key skip=restoring")
        NavMotion.enterHeld = false
        return this
    }
    // 侧滑的位移由导航库那一场滑出负责。这里再挂点击位置的缩放会叠上去。
    if (NavMotion.predictive || NavMotion.gestureCommit) {
        // 手势已经把这一页留在屏幕上。取消后的正向过渡不能再从点击处展开。
        if (isTop && enterToken > NavMotion.settledToken) NavMotion.settledToken = enterToken
        logOnce(1, "enter $key skip=gesture")
        return this
    }
    val popping = NavMotion.popping
    val leaving = popping && transition.targetState == EnterExitState.PostExit
    val arriving = !popping && transition.targetState == EnterExitState.Visible
    val running = transition.currentState != transition.targetState
    val progress by transition.animateFloat(
        transitionSpec = { tween(420, easing = pageMotionEasing) },
        label = "page-motion",
    ) { state ->
        if (state == EnterExitState.Visible) 1f else 0f
    }
    val t = progress.coerceIn(0f, 1f)
    // 只有「还没进场」的新页能先藏起来。预测性返回取消时，当前页会从 PostExit 被拉回 Visible，
    // 进度已经是 1，再藏就会一直白屏。
    val freshEnter = transition.currentState == EnterExitState.PreEnter
    // 新页首帧有时一上来就是 current==target==Visible（尤其是刚被替换过的导航条目）。
    // 这种「进入却已结算」不会有运行态，420ms 展开被整帧跳过，页面一帧铺满整屏。
    // 这里补一段自身的展开，保证任何进入路径都有同样的 420ms。
    val needManual = remember(key) { arriving && !running }
    val manual = remember(key) { Animatable(if (needManual) 0f else 1f) }
    LaunchedEffect(key) {
        if (needManual && myToken > NavMotion.settledToken) {
            manual.animateTo(1f, tween(420, easing = pageMotionEasing))
            NavMotion.settledToken = maxOf(NavMotion.settledToken, myToken)
        }
    }
    if (needManual && NavMotion.enterHeld) {
        NavMotion.enterHeld = false
    }
    if (needManual) logOnce(2, "enter $key manual 420ms (settled at first frame)")
    if (arriving && NavMotion.enterHeld && (!freshEnter || (running && t < 1f))) {
        NavMotion.enterHeld = false
        logOnce(2, "enter $key hold released t=$t running=$running fresh=$freshEnter")
    }
    // 这一页已经展开过。预测性返回取消时，导航库会把当前页再当成一次正向进入，
    // 状态常常是 PreEnter→Visible，而不是 PostExit→Visible，上面的 restoring 判断拦不住。
    if (!leaving && myToken > 0 && NavMotion.settledToken >= myToken) {
        NavMotion.enterHeld = false
        logOnce(1, "enter $key skip=already-shown")
        return this
    }
    // 过渡还停在终点时，新页会先被画成整屏。这段时间不画，底下仍是上一页。
    // 不用 graphicsLayer(alpha=0)：那会建一张离屏层，第一帧清成白色。
    if (arriving && NavMotion.enterHeld) {
        return drawWithContent { }
    }
    if (!needManual && (!running || (!leaving && !arriving))) {
        if (isTop && arriving && myToken > NavMotion.settledToken) {
            NavMotion.settledToken = myToken
        }
        logOnce(1, "enter $key skip=settled running=$running leaving=$leaving arriving=$arriving")
        return this
    }
    logOnce(3, "enter $key animate t=$t manual=$needManual")
    return graphicsLayer {
        // 按像素乘透明度，不建离屏缓冲，避免缓冲被清成比底色更亮的白屏。
        compositingStrategy = CompositingStrategy.ModulateAlpha
        val w = size.width
        val h = size.height
        if (!w.isFinite() || !h.isFinite() || w <= 1f || h <= 1f ||
            spot.width <= 1f || spot.height <= 1f
        ) {
            alpha = 0f
            return@graphicsLayer
        }
        // 手动补的那一段展开优先；否则用导航库自己的进度。
        val p = if (needManual) manual.value.coerceIn(0f, 1f) else t
        scaleX = lerp(spot.width / w, 1f, p)
        scaleY = lerp(spot.height / h, 1f, p)
        transformOrigin = TransformOrigin.Center
        val cx = lerp(spot.left + spot.width / 2f, w / 2f, p)
        val cy = lerp(spot.top + spot.height / 2f, h / 2f, p)
        translationX = cx - w / 2f
        translationY = cy - h / 2f
        alpha = p
    }
}

/** 个人主页右下角搜索 FAB；点击后复用全站搜索的底部搜索框与历史胶囊，提交后进入本地搜索结果页。 */
@Composable
private fun ProfileSearchChrome(
    vm: ProfileViewModel?,
    backdrop: CouiBackdrop?,
    aboveBottomNav: Boolean = false,
    enabled: Boolean = true,
    showFab: Boolean = true,
    searchHistory: List<String> = emptyList(),
    onDeleteSearchHistory: (String) -> Unit = {},
    onLocalSearch: (String) -> Unit = {}
) {
    val colors = CouiTheme.colorScheme
    val searchOpen = vm?.searchOpen == true
    val available = enabled && vm != null && vm.uid.isNotBlank() &&
        (vm.overview != null || vm.threads != null)
    val navTransition = LocalNavAnimatedContentScope.current.transition
    val settled = navTransition.currentState == navTransition.targetState
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(settled) {
        if (settled) {
            delay(90)
            shown = true
        } else {
            shown = false
        }
    }
    androidx.activity.compose.BackHandler(enabled = available && searchOpen) {
        vm?.closeSearch()
    }
    Box(Modifier.fillMaxSize().zIndex(8f)) {
        if (available) {
            if (searchOpen) {
                SearchDialog(
                    history = searchHistory,
                    onDeleteHistory = onDeleteSearchHistory,
                    onCancel = { vm.closeSearch() },
                    onSearch = { q ->
                        vm.closeSearch()
                        onLocalSearch(q)
                    },
                    backdrop = backdrop
                )
            }
            AnimatedVisibility(
                visible = showFab && shown && !searchOpen,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(end = 16.dp, bottom = if (aboveBottomNav) 100.dp else 16.dp),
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
                    onClick = { vm.openSearch() },
                    backdrop = backdrop,
                    contentDescription = "搜索"
                ) {
                    IconImg(CouiIcons.Outlined.Search, 24.dp, Color.White)
                }
            }
        }
    }
}

private fun routeTid(url: String): String? =
    Regex("thread-(\\d+)").find(url)?.groupValues?.get(1)
        ?: Regex("[?&]tid=(\\d+)").find(url)?.groupValues?.get(1)

/** 数据管理与帖子正文标准模式的设置快照，集中传递以控制 AppUi 的参数数量。 */
data class DataManageUi(
    val postStandardMode: Boolean = false,
    val onSetPostStandardMode: (Boolean) -> Unit = {},
    val cachePageBytes: Long = 0L,
    val cacheImageBytes: Long = 0L,
    val cacheHistoryBytes: Long = 0L,
    val cacheAttachBytes: Long = 0L,
    val cacheBusy: Boolean = false,
    val onClearPostCache: () -> Unit = {},
    val onClearImageCache: () -> Unit = {},
)

@Composable
fun AppUi(
    nav: AppNavigation,
    forumPage: ForumPage?,
    threadPage: ThreadPage?,
    threadOf: (String) -> ThreadPage?,
    statusOf: (String) -> PageUi,
    dark: Boolean,
    host: android.view.View,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenForum: (ForumItem) -> Unit,
    onOpenThread: (ThreadItem) -> Unit,
    onLoad: (String, NavArrival) -> Unit,
    onToggleDark: () -> Unit,
    onLogin: () -> Unit,
    onExternal: (String) -> Unit,
    onDump: () -> Unit,
    onQuickForum: (String, String) -> Unit,
    onSearch: (String) -> Unit,
    showBottomBar: Boolean,
    loginName: String?,
    loggedIn: Boolean,
    avatarUrl: String?,
    onShare: () -> Unit,
    onCopyLink: () -> Unit = {},
    onOpenSign: () -> Unit = {},
    onOpenAward: () -> Unit = {},
    onOpenSpace: () -> Unit = {},
    onOpenPoke: () -> Unit = {},
    onOpenStance: () -> Unit = {},
    onOpenExchange: () -> Unit = {},
    historySelectionCount: Int = 0,
    historySelecting: Boolean = false,
    onHistorySelecting: (Boolean) -> Unit = {},
    onHistorySelectionCount: (Int) -> Unit = {},
    onDeleteHistory: (List<Long>) -> Unit = {},
    onReply: () -> Unit,
    onRate: (String) -> Unit,
    onVote: (ThreadPoll, List<String>, (VoteUi) -> Unit) -> Unit = { _, _, done -> done(VoteUi.Idle) },
    onAttach: (AttachItem) -> Unit,
    onImage: (String) -> Unit,
    onFloorSend: (String, String, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, done -> done(false, "") },
    replyOpen: Boolean,
    replyDraft: String = "",
    replyComposerKey: Int = 0,
    onCancelReply: (String) -> Unit,
    onSendReply: (String) -> Unit,
    onCancelRate: (String) -> Unit,
    rateOpen: Boolean,
    rateDraft: String = "",
    rateFields: List<Triple<String, String, String>>,
    onSendRate: (String) -> Unit,
    taskUi: PostTaskUi = PostTaskUi(),
    onFlowAction: (String, FlowAction) -> Unit = { _, _ -> },
    onFlowSwipe: (String) -> Unit = {},
    imageUrl: String?,
    imageGroup: List<String> = emptyList(),
    onCloseImage: () -> Unit,
    busy: Boolean,
    currentUrl: String,
    threadKey: String? = null,
    onSettings: () -> Unit = {},
    fontScale: Float = 1f,
    blurBg: Boolean = true,
    onSetBlurBg: (Boolean) -> Unit = {},
    highContrast: Boolean = true,
    onSetHighContrast: (Boolean) -> Unit = {},
    autoSignEnabled: Boolean = false,
    autoAwardEnabled: Boolean = false,
    autoSpaceEnabled: Boolean = false,
    autoPokeEnabled: Boolean = false,
    autoStanceEnabled: Boolean = false,
    autoExchangeEnabled: Boolean = false,
    exchangePasswordSet: Boolean = false,
    exchangeNeedsPassword: Boolean = false,
    onSetAutoSign: (Boolean) -> Unit = {},
    onSetAutoAward: (Boolean) -> Unit = {},
    onSetAutoSpace: (Boolean) -> Unit = {},
    onSetAutoPoke: (Boolean) -> Unit = {},
    onSetAutoStance: (Boolean) -> Unit = {},
    onSetAutoExchange: (Boolean) -> Unit = {},
    onSaveExchangePassword: (String) -> Unit = {},
    themeMode: Int = 0,
    cacheMb: Int = 300,
    cacheBytes: Long = 0L,
    cacheCount: Int = 0,
    dataManage: DataManageUi = DataManageUi(),
    onSetThemeMode: (Int) -> Unit = {},
    onSetFontScale: (Float) -> Unit = {},
    onSetCacheMb: (Int) -> Unit = {},
    onClearCache: () -> Unit = {},
    onExportLogs: () -> Unit = {},
    onSaveLogs: () -> Unit = {},
    onPickLogDir: () -> Unit = {},
    logExportDirName: String = "",
    onExportData: () -> Unit = {},
    onImportData: () -> Unit = {},
    onRefreshThread: () -> Unit = {},
    onOpenBrowser: () -> Unit = {},
    canGoBack: Boolean = false,
    showThemeToggle: Boolean = true,
    onRefresh: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    searchHistory: List<String> = emptyList(),
    onDeleteSearchHistory: (String) -> Unit = {},
    onThumbNeeded: (ThreadItem) -> Unit = {},
    onOpenSite: () -> Unit = {},
    onAvatar: () -> Unit = {},
    loginPage: Boolean = false,
    loginWeb: android.webkit.WebView? = null,
    loginUi: LoginUiModel = LoginUiModel(),
    onLoginDone: () -> Unit = {},
    onLoginClose: () -> Unit = {},
    loginAskReturn: Boolean = false,
    onLoginReturnHome: () -> Unit = {},
    onLoginReturnDismiss: () -> Unit = {},
    loginExpiredAsk: Boolean = false,
    onLoginExpiredLogin: () -> Unit = {},
    onLoginExpiredDismiss: () -> Unit = {},
    onLoginSubmit: (LoginInput) -> Unit = {},
    onLoginRefreshCode: () -> Unit = {},
    onLoginRetry: () -> Unit = {},
    onLoginUseWeb: () -> Unit = {},
    onLoginUseForm: () -> Unit = {},
    verifyPage: Boolean = false,
    verifyWeb: android.webkit.WebView? = null,
    onVerifyClose: () -> Unit = {},
    accountsOpen: Boolean = false,
    accounts: List<Accounts.Acc> = emptyList(),
    currentAccountId: String? = null,
    onOpenAccounts: () -> Unit = {},
    onSwitchAccount: (Accounts.Acc) -> Unit = {},
    onDeleteAccount: (Accounts.Acc) -> Unit = {},
    onAddAccount: () -> Unit = {},
    onCloseAccounts: () -> Unit = {},
    history: List<HistoryStore.Entry> = emptyList(),
    onOpenHistory: (String, String) -> Unit = { _, _ -> },
    onClearHistory: () -> Unit = {},
    onOpenHistoryTab: () -> Unit = {},
    animePage: ForumPage? = null,
    gamePage: ForumPage? = null,
    animeUrl: String = ANIME_URL,
    gameUrl: String = GAME_URL,
    followPage: ForumPage? = null,
    followUrl: String = "",
    exploreHome: ExploreHome? = null,
    exploreFeed: Int = 0,
    onExploreFeed: (Int) -> Unit = {},
    onOpenBoard: (String, String, String) -> Unit = { _, _, _ -> },
    follows: List<FollowStore.Entry> = emptyList(),
    followIndex: Int = 0,
    followPageList: List<ForumPage?> = emptyList(),
    followUrlList: List<String> = emptyList(),
    followAllByReply: Boolean = false,
    followTabActive: Boolean = false,
    onFollowSelect: (Int) -> Unit = {},
    followedKeys: Set<String> = emptySet(),
    onToggleFollow: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onFollowSort: (Boolean) -> Unit = {},
    onReorderFollows: (Int, Int) -> Unit = { _, _ -> },
    onRemoveFollow: (String) -> Unit = {},
    onRootTab: (Int) -> Unit = {},
    onMarkAllRead: (Int) -> Unit = {},
    homeJump: Int = -1,
    homeJumpGen: Int = 0,
    overlay: OverlayDeps,
    dailyRewards: List<DailyMessage> = emptyList(),
    onCloseDailyRewards: () -> Unit = {},
    watchLater: List<WatchStore.Entry> = emptyList(),
    watchSelecting: Boolean = false,
    watchSelectionCount: Int = 0,
    onWatchSelectionCount: (Int) -> Unit = {},
    onWatchSelecting: (Boolean) -> Unit = {},
    onOpenWatch: (String, String) -> Unit = { _, _ -> },
    onClearWatch: () -> Unit = {},
    onDeleteWatch: (List<Long>) -> Unit = {},
    watchTidSaved: Boolean = false,
    onToggleWatch: () -> Unit = {},
    titlePickOpen: Boolean = false,
    titlePickTitle: String = "",
    onOpenTitlePick: () -> Unit = {},
    onCloseTitlePick: () -> Unit = {},
    onAddTitlePick: (Int, List<String>) -> Unit = { _, _ -> },
    attachPayOpen: Boolean = false,
    attachPayName: String = "",
    attachPayPrice: String = "",
    attachPayBalance: String = "",
    attachPayBusy: Boolean = false,
    onConfirmAttachPay: () -> Unit = {},
    onCloseAttachPay: () -> Unit = {},
    attachConfirmOpen: Boolean = false,
    attachConfirmName: String = "",
    attachConfirmMeta: String = "",
    onConfirmAttachDownload: () -> Unit = {},
    onCloseAttachConfirm: () -> Unit = {},
    threadTid: Long? = null,
    attachments: List<AttachmentStore.Entry> = emptyList(),
    attachLoads: Map<String, AttachLoad> = emptyMap(),
    attachTexts: Map<String, String> = emptyMap(),
    attachFocus: String? = null,
    onFocusConsumed: () -> Unit = {},
    onNeedAttachText: (String) -> Unit = {},
    onOpenAttachment: (AttachmentStore.Entry) -> Unit = {},
    onCopyText: (String) -> Unit = {},
    onFreeCopyText: (String, String) -> Unit = { _, _ -> },
    onOpenAttachManager: () -> Unit = {},
    onOpenDataManage: () -> Unit = {},
    attachmentCount: Int = 0,
    attachSelecting: Boolean = false,
    attachSelectionCount: Int = 0,
    onAttachSelecting: (Boolean) -> Unit = {},
    onAttachSelectionCount: (Int) -> Unit = {},
    onDeleteAttachments: (List<Long>) -> Unit = {},
    fileTextOpen: Boolean = false,
    fileTextTitle: String = "",
    fileTextBody: String = "",
    onCloseFileText: () -> Unit = {}
) {
    val colors = CouiTheme.colorScheme
    val route = nav.top
    val searchCtx = LocalContext.current
    val baseDensity = LocalDensity.current
    // 聚合参数拆回同名局部值，下方界面逻辑保持原样。
    val blockedWords = overlay.blockedWords
    val watchWords = overlay.watchWords
    val readTids = overlay.readTids
    val contentPrefOpen = overlay.contentPrefOpen
    val contentPrefKind = overlay.contentPrefKind
    val contentPrefItems = overlay.contentPrefItems
    val onOpenContentPref = overlay.onOpenContentPref
    val onCloseContentPref = overlay.onCloseContentPref
    val onAddContentPref = overlay.onAddContentPref
    val onDeleteContentPref = overlay.onDeleteContentPref
    val changelogOpen = overlay.changelogOpen
    val onOpenChangelog = overlay.onOpenChangelog
    val onCloseChangelog = overlay.onCloseChangelog
    val featuresOpen = overlay.featuresOpen
    val onOpenFeatures = overlay.onOpenFeatures
    val onCloseFeatures = overlay.onCloseFeatures
    val upgradeReleases = overlay.upgradeReleases
    val onDismissUpgradeLog = overlay.onDismissUpgradeLog
    val firstRunNotice = overlay.firstRunNotice
    val onDismissFirstRunNotice = overlay.onDismissFirstRunNotice
    val appVersion = overlay.appVersion
    val update = overlay.update
    val threadSwipeState = remember { ThreadSwipeState() }
    val swipeHostScope = rememberCoroutineScope()
    SideEffect { threadSwipeState.hostScope = swipeHostScope }
    CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale),
        LocalThreadHint provides { tid -> ThreadHintStore.hint(tid) },
        LocalOpenTag provides overlay.onOpenTag,
        LocalThreadSwipeState provides threadSwipeState,
        LocalMedalNav provides MedalNavActions(
            overlay.profile.onOpenMedalShop,
            overlay.profile.onOpenMyMedals
        )
    ) {
    val forumListState = rememberLazyListState()
    // 积分页滚动状态提升到 AppUi：进入帖子详情再返回时保留原浏览位置，不回到顶部。
    val pointsListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val watchListState = rememberLazyListState()
    val attachListState = rememberLazyListState()
    val animeListState = rememberLazyListState()
    val gameListState = rememberLazyListState()
    val followListState = rememberLazyListState()
    val exploreListState = rememberLazyListState()
    // 发现页现在有多条列表在横划切换，顶栏回顶要用当前停住的那条
    var exploreActiveList by remember { mutableStateOf(exploreListState) }
    val rootPager = rememberPagerState(initialPage = 0) { ROOT_TAB_COUNT }
    val scope = rememberCoroutineScope()
    // 滑到某一页并停稳后才对上那一页的数据；滑动过程中四页都还在
    LaunchedEffect(rootPager.settledPage, showBottomBar) {
        if (showBottomBar) onRootTab(rootPager.settledPage)
    }
    LaunchedEffect(homeJumpGen) {
        if (homeJump in 0 until ROOT_TAB_COUNT && rootPager.currentPage != homeJump) {
            rootPager.animateScrollToPage(homeJump)
        }
    }
    var seenAnimeUrl by remember { mutableStateOf<String?>(null) }
    var seenGameUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(animeUrl) {
        val prev = seenAnimeUrl
        seenAnimeUrl = animeUrl
        if (prev != null && prev != animeUrl) runCatching { animeListState.scrollToItem(0) }
    }
    LaunchedEffect(gameUrl) {
        val prev = seenGameUrl
        seenGameUrl = gameUrl
        if (prev != null && prev != gameUrl) runCatching { gameListState.scrollToItem(0) }
    }
    // 搜索和版块共用这一份列表。只在列表自己换地址时恢复位置。
    // 打开帖子时当前地址会变成帖子链接，不能记成「上一个列表」，
    // 否则返回时会被当成换了列表，滚回顶部。
    val forumPositions = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    var lastForumUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentUrl, route) {
        if (route !is AppRoute.Forum) return@LaunchedEffect
        val prev = lastForumUrl
        if (prev != null && prev != currentUrl) {
            if (!prev.contains("&page=")) {
                forumPositions[prev.substringBefore("&page=")] = forumListState.firstVisibleItemIndex
            }
            val target = if (currentUrl.contains("&page=")) 0
            else forumPositions[currentUrl.substringBefore("&page=")] ?: 0
            forumListState.scrollToItem(target)
        }
        lastForumUrl = currentUrl
    }
    var searchOpen by remember { mutableStateOf(false) }
    var topMenuOpen by remember { mutableStateOf(false) }
    val topMenuAnchor = rememberCouiMenuAnchor()
    // 右上角「全选」按钮给当前选择页发信号；页面自己把可见条目全部勾上
    var selectAllSignal by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var clearSelectionSignal by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // 顶栏返回 / 系统返回 / 侧滑：通知浏览记录页退出选择模式
    var historyExitSignal by remember { mutableStateOf(0) }
    // 菜单盖在导航外面，采样当前页自己的模糊源
    var menuBlur by remember { mutableStateOf<PageBlur?>(null) }
    // 搜索/回复输入栏要采样当前页正文，而不是包含浮层的整窗。
    var chromeBackdrop by remember { mutableStateOf<CouiBackdrop?>(null) }
    val settingsMenuHost = remember { SettingsMenuHost() }
    val openSettingsMenu = remember {
        { m: SettingsMenuState -> settingsMenuHost.state = m }
    }
    val homePage = rootPager.settledPage
    val inHistorySelection = (route == AppRoute.Home && homePage == PROFILE_TAB && (watchSelecting || historySelecting)) ||
        (route == AppRoute.Attachments && attachSelecting)
    // 全选按钮的「已全选」态：按当前页可见条目（屏蔽词过滤后）算
    val selectionAllSelected = when {
        route == AppRoute.Home && homePage == PROFILE_TAB && watchSelecting ->
            watchSelectionCount > 0 && watchSelectionCount >= watchLater.count {
                !ContentPrefs.hit(it.title, blockedWords)
            }
        route == AppRoute.Home && homePage == PROFILE_TAB && historySelecting ->
            historySelectionCount > 0 && historySelectionCount >= history.size
        route == AppRoute.Attachments && attachSelecting ->
            attachSelectionCount > 0 && attachSelectionCount >= attachments.size
        else -> false
    }
    // 菜单项：未登录先给「登录」；分享/浏览器/刷新覆盖帖子、板块与勋章页面；设置始终有
    val topBoardOrThread = route is AppRoute.Thread || route is AppRoute.Blog || route is AppRoute.Forum
    val topMedalPage = route is AppRoute.MedalShop || route is AppRoute.MyMedals || route is AppRoute.MedalDetail
    val topShareable = topBoardOrThread || topMedalPage
    val topMenuItems = buildList {
        if (!loggedIn) add(Triple("登录", 4) { onLogin() })
        if (topShareable) add(Triple("分享", 0) { onShare() })
        if (topShareable) add(Triple("复制链接", 5) { onCopyLink() })
        if (topShareable) add(Triple("用浏览器打开", 1) { onOpenBrowser() })
        if (topShareable) add(Triple("刷新", 2) { onRefreshThread() })
        if (route is AppRoute.Profile ||
            (route == AppRoute.Home && rootPager.currentPage == PROFILE_TAB)
        ) {
            add(Triple("分享", 0) { overlay.profile.onShare() })
            add(Triple("复制链接", 5) { overlay.profile.onCopyLink() })
            add(Triple("用浏览器打开", 1) { overlay.profile.onOpenBrowser() })
            add(Triple("刷新", 2) { overlay.profile.onRefresh() })
            add(Triple(if (overlay.profile.blocked) "取消屏蔽" else "屏蔽", 12) { overlay.profile.onToggleBlock() })
        }
        if (route is AppRoute.Thread &&
            threadPage?.subject?.let(HistoryTitle::usable) == true
        ) {
            add(Triple("标题选词助筛帖", 9) { onOpenTitlePick() })
        }
        if (route is AppRoute.Thread) add(
            Triple(if (watchTidSaved) "取消收藏" else "收藏", 8) { onToggleWatch() }
        )
        // 已经在设置页/附件管理页时不再给「设置」，否则点头像会把自己再打开一次
        if (route !is AppRoute.Settings && route != AppRoute.Attachments) add(Triple("设置", 3) { onSettings() })
    }
    // 切换页面/弹窗时自动收起菜单
    LaunchedEffect(route, loginPage, verifyPage, accountsOpen) {
        topMenuOpen = false
        settingsMenuHost.state = null
    }
    // 窗口采样源始终挂载：所有页面级 COUI 菜单和材质弹窗统一从根部拿真实窗口源，
    // 不随“COUI 模糊背景”开关卸载，避免菜单出现空源或退回纯色材质。
    ProvideCouiMenuBackdrop { windowBackdropModifier ->
    Box(
        Modifier
            .fillMaxSize()
            .then(windowBackdropModifier)
            .background(colors.background)
    ) {
        val barH = WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + 56.dp
        // 列表页让内容从顶栏下方穿过，顶栏才能采到模糊源
        CompositionLocalProvider(
            LocalBarInset provides barH,
            LocalDialogBlur provides menuBlur,
            LocalDialogBlurEnabled provides blurBg
        ) {
        Box(Modifier.fillMaxSize()) {
            @Composable
            fun BoxScope.HomeChrome(source: PageBlur, contentBackdrop: CouiBackdrop?, solidNav: Boolean = false) {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        val switchTab: (Int) -> Unit = { idx ->
            scope.launch { rootPager.animateScrollToPage(idx.coerceIn(0, ROOT_TAB_COUNT - 1)) }
        }
        // 单击已选中的动漫/游戏/发现：不在顶部就回顶；300ms 内双击刷新。
        var navTapIndex by remember { mutableIntStateOf(-1) }
        var navTapAt by remember { mutableLongStateOf(0L) }
        val navRelay = remember { CouiHomeNavRelay() }
        navRelay.searchAnchor = rememberCouiMenuAnchor()
        val navListState: (Int) -> androidx.compose.foundation.lazy.LazyListState = { idx ->
            when (idx) {
                FOLLOW_TAB -> followListState
                else -> exploreActiveList
            }
        }
        val handleTap: (Int) -> Unit = { idx ->
            val settled = rootPager.settledPage
            val now = android.os.SystemClock.uptimeMillis()
            if (idx != settled) {
                navTapIndex = idx
                navTapAt = now
            } else if (idx == FOLLOW_TAB) {
                // 「关注」有多个子列表共用底栏，顶部滚动交给当前子页自己的 LazyListState；
                // 仍然保留 300ms 内双击刷新。
                if (navTapIndex == idx && now - navTapAt <= 300L) {
                    navTapIndex = -1
                    onRefresh()
                } else {
                    navTapIndex = idx
                    navTapAt = now
                    overlay.onFollowScrollTop()
                }
            } else if (idx == EXPLORE_TAB) {
                val st = navListState(idx)
                val atTop = st.firstVisibleItemIndex == 0 && st.firstVisibleItemScrollOffset == 0
                if (navTapIndex == idx && now - navTapAt <= 300L) {
                    navTapIndex = -1
                    onRefresh()
                } else {
                    navTapIndex = idx
                    navTapAt = now
                    if (!atTop) scope.launch { st.animateScrollToItem(0) }
                }
            } else {
                // 「我」：单击回到个人主页当前内容页顶部，300ms 内双击刷新个人主页。
                if (navTapIndex == idx && now - navTapAt <= 300L) {
                    navTapIndex = -1
                    overlay.profile.onRefresh()
                } else {
                    navTapIndex = idx
                    navTapAt = now
                    overlay.profile.onScrollTop()
                    overlay.profile.onEnsureMyProfile()
                }
            }
        }
        val handleLongPress: (Int) -> Unit = { idx ->
            if (idx <= EXPLORE_TAB) {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                onMarkAllRead(idx)
            }
        }
        // 进入多选时整条底栏向下退出，退出多选时再滑回来，和删除胶囊的进退场衔接。
        AnimatedVisibility(
            visible = !inHistorySelection,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            enter = slideInVertically(
                animationSpec = tween(260, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(150))
        ) {
            if (contentBackdrop != null && floatingChromeAllowed()) {
                val items = listOf(
                    CouiNavigationItem("关注", CouiIcons.Outlined.Favorite, CouiIcons.Filled.Favorite),
                    CouiNavigationItem("发现", HomeVector, HomeVector),
                    CouiNavigationItem("我的", CouiIcons.Filled.UserCircle, CouiIcons.Filled.UserCircle),
                )
                // 手势观察层必须包住原生导航条：6.3.3 恢复单栏时漏掉这层，
                // 结果原生 onSelection 还能切页，但单击回顶/双击刷新/长按已读全部收不到。
                Box(
                    Modifier
                        .fillMaxWidth()
                        .couiMenuAnchor(navRelay.searchAnchor!!)
                        .couiHomeNavObserver(
                            relay = navRelay,
                            currentPage = { rootPager.settledPage },
                            onTap = handleTap,
                            onLongPress = handleLongPress
                        )
                ) {
                    CouiNavigationBar(
                        modifier = Modifier.widenCouiNavCapsule(items.size),
                        backdrop = contentBackdrop,
                        items = items,
                        selectedIndex = rootPager.currentPage.coerceIn(0, ROOT_TAB_COUNT - 1),
                        unselectedColor = colors.onSurface.copy(alpha = 0.52f),
                        hapticFeedbackEnabled = true,
                        showLabels = !overlay.navIconOnly,
                        rightAction = CouiNavigationBarAction(
                            icon = CouiIcons.Outlined.Search,
                            contentDescription = "搜索",
                            onClick = {
                                if (rootPager.currentPage == PROFILE_TAB) {
                                    navRelay.searchAnchor?.open { navRelay.searchMenuOpen.value = true }
                                } else {
                                    searchOpen = true
                                    onOpenSearch()
                                }
                            }
                        ),
                        onSelection = { idx ->
                            val tracked = navRelay.tracking
                            val isLong = navRelay.onNativeSelection(android.os.SystemClock.uptimeMillis(), idx) &&
                                (idx <= EXPLORE_TAB)
                            Diag.log("nav", "native selection idx=" + idx + " tracked=" + tracked +
                                " moved=" + navRelay.moved + " long=" + isLong)
                            when {
                                isLong -> handleLongPress(idx)
                                !tracked || !navRelay.moved -> handleTap(idx)
                            }
                            // 长按只执行全部已读，不额外切页；普通点按/拖拽保持原生切换。
                            if (!isLong && idx != rootPager.settledPage) switchTab(idx)
                        }
                    )
                }
            } else {
                // 与 COUI 底栏同一套尺寸和颜色。模糊只差在采样，纯色用同一骨架、不铺强调色底。
                val navDark = colors.onSurface.luminance() > 0.5f
                val selectedColor = (if (navDark) Color.White else Color.Black).copy(alpha = 230f / 255f)
                val idleColor = colors.onSurface.copy(alpha = 0.52f)
                val navItems = listOf(
                    Triple("关注", CouiIcons.Outlined.Favorite, CouiIcons.Filled.Favorite),
                    Triple("发现", HomeVector, HomeVector),
                    Triple("我的", CouiIcons.Filled.UserCircle, CouiIcons.Filled.UserCircle),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .then(navCapsuleBackground(contentBackdrop, solidNav))
                            .couiHomeNavGestures(onLongPress = handleLongPress)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        navItems.forEachIndexed { idx, (label, idleIcon, activeIcon) ->
                            val active = rootPager.currentPage == idx
                            val tint = if (active) selectedColor else idleColor
                            Column(
                                Modifier.weight(1f).height(48.dp)
                                    .pressMorph {
                                        handleTap(idx)
                                        if (idx != rootPager.settledPage) switchTab(idx)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = if (overlay.navIconOnly) Arrangement.Center else Arrangement.Top
                            ) {
                                if (!overlay.navIconOnly) Spacer(Modifier.height(4.dp))
                                IconImg(if (active) activeIcon else idleIcon, if (overlay.navIconOnly) 26.dp else 24.dp, tint)
                                if (!overlay.navIconOnly) {
                                    Spacer(Modifier.height(2.dp))
                                    Txt(label, size = 10.sp, weight = FontWeight.Medium, color = tint, maxLines = 1)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .then(navActionBackground(contentBackdrop, solidNav))
                            .couiMenuAnchor(navRelay.searchAnchor!!)
                            .pressMorph {
                                if (rootPager.currentPage == PROFILE_TAB) {
                                    navRelay.searchAnchor?.open { navRelay.searchMenuOpen.value = true }
                                } else {
                                    searchOpen = true
                                    onOpenSearch()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        IconImg(
                            CouiIcons.Outlined.Search,
                            24.dp,
                            if (navDark) Color.White else Color.Black
                        )
                    }
                }
            }
        }
        CouiMenu(
            expanded = navRelay.searchMenuOpen.value,
            onDismissRequest = { navRelay.searchMenuOpen.value = false },
            items = listOf(
                CouiMenuItem(
                    value = 0,
                    text = "搜自己",
                    icon = CouiIcons.Filled.UserCircle
                ),
                CouiMenuItem(
                    value = 1,
                    text = "搜全站",
                    icon = CouiIcons.Outlined.Search
                ),
            ),
            onItemClick = { picked ->
                navRelay.searchMenuOpen.value = false
                when (picked.value) {
                    0 -> overlay.profile.vm?.openSearch()
                    1 -> {
                        searchOpen = true
                        onOpenSearch()
                    }
                }
            },
            anchor = navRelay.searchAnchor,
            offset = DpOffset(0.dp, 8.dp),
            showSelectionCheckmark = false
        )
    }

            @Composable
            fun BoxScope.ReplyChrome(source: PageBlur, contentBackdrop: CouiBackdrop?, replyBusy: Boolean) {
                // 页面点击展开过渡还在跑时先不画悬浮按钮，避免材质首帧在按钮位置闪一块白底；
                // 过渡结束后再让按钮从底部往上滑入，而不是直接跳出来。
                val navTransition = LocalNavAnimatedContentScope.current.transition
                val settled = navTransition.currentState == navTransition.targetState
                var shown by remember { mutableStateOf(false) }
                LaunchedEffect(settled) {
                    if (settled) {
                        delay(90)
                        shown = true
                    } else {
                        shown = false
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visible = shown,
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
                        if (replyBusy) {
                            Box(
                                Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Txt("处理中", size = 11.sp, color = Color.White, align = TextAlign.Center)
                            }
                        } else {
                            CouiActionFab(
                                onClick = { onReply() },
                                backdrop = contentBackdrop,
                                contentDescription = "回复"
                            ) {
                                IconImg(ReplyVector, 24.dp, Color.White)
                            }
                        }
                    }
                }
            }

            ProvideSceneHost(
                rememberSceneHost(
                    rootPager = rootPager,
                    watchSelecting = watchSelecting,
                    historySelecting = historySelecting,
                    attachSelecting = attachSelecting,
                    loggedIn = loggedIn,
                    overlay = overlay,
                    watchTidSaved = watchTidSaved,
                    blurBg = blurBg,
                    nav = nav,
                    setMenuBlur = { menuBlur = it },
                    setChromeBackdrop = { chromeBackdrop = it },
                    watchSelectionCount = watchSelectionCount,
                    historySelectionCount = historySelectionCount,
                    attachSelectionCount = attachSelectionCount,
                    colors = colors,
                    barH = barH,
                    dataManage = dataManage,
                    loginName = loginName,
                    avatarUrl = avatarUrl,
                    dark = dark,
                    topMenuAnchor = topMenuAnchor,
                    topMenuOpen = topMenuOpen,
                    setTopMenuOpen = { topMenuOpen = it },
                    bumpHistoryExit = { historyExitSignal++ },
                    bumpSelectAll = { selectAllSignal++ },
                    selectionAllSelected = selectionAllSelected,
                    followTabActive = followTabActive,
                    follows = follows,
                    followIndex = followIndex,
                    replyOpen = replyOpen,
                    taskUi = taskUi,
                    searchHistory = searchHistory,
                    homeChrome = { source, backdrop, solid -> HomeChrome(source, backdrop, solid) },
                    replyChrome = { source, backdrop, busy -> ReplyChrome(source, backdrop, busy) },
                )
            ) {
            @Composable
            fun ScenePage(page: AppRoute, content: @Composable () -> Unit) {
                AppScenePage(page, content)
            }

                // 帖子滚动位置按地址留在导航页外面。返回会拆掉那一页，
                // 写在页面里的状态会一起丢掉，再进来就回到顶部。
                val threadScroll = remember { HashMap<String, Pair<Int, Int>>() }
                val entries = nav.decoratedEntries(
                        entryProvider {
                            entry<AppRoute.Home> {
                                ScenePage(AppRoute.Home) {
                                HorizontalPager(
                                    state = rootPager,
                                    modifier = Modifier.fillMaxSize(),
                                    beyondViewportPageCount = 1,
                                    userScrollEnabled = showBottomBar && !inHistorySelection
                                ) { page ->
                                    when (page) {
                                        0 -> {
                                            val followEntry = follows.getOrNull(followIndex)
                                            val isTag = followEntry?.url?.contains("typeid=") == true
                                            val followBoardUrl = when {
                                                followEntry == null -> animeUrl
                                                isTag -> followEntry.url
                                                followEntry.url.contains("fid=150") -> animeUrl
                                                followEntry.url.contains("fid=152") -> gameUrl
                                                else -> followEntry.url
                                            }
                                            val followBoardPage = when {
                                                followEntry == null -> animePage
                                                isTag -> followPage
                                                followEntry.url.contains("fid=150") -> animePage
                                                followEntry.url.contains("fid=152") -> gamePage
                                                else -> followPage
                                            }
                                            val ui = statusOf(followBoardUrl)
                                            FollowHomePage(
                                                follows = follows,
                                                followIndex = followIndex,
                                                pageList = followPageList,
                                                urlList = followUrlList,
                                                statusOf = statusOf,
                                                onSelect = onFollowSelect,
                                                page = followBoardPage,
                                                url = followBoardUrl,
                                                listState = followListState,
                                                loading = ui.loading,
                                                refreshing = ui.refreshing,
                                                error = ui.error,
                                                needLogin = ui.needLogin,
                                                needUpgrade = ui.needUpgrade,
                                                onOpenThread = onOpenThread,
                                                onLoad = onLoad,
                                                onImage = onImage,
                                                onRefresh = onRefresh,
                                                onThumbNeeded = onThumbNeeded,
                                                onRetry = onRetry,
                                                onDump = onDump,
                                                onLogin = onLogin,
                                                onOpenSite = onOpenSite,
                                                blocked = blockedWords,
                                                blockedUsers = overlay.profile.blockedUsers,
                                                watch = watchWords,
                                                readTids = readTids,
                                                markBounds = rootPager.currentPage == 0,
                                                allByReply = followAllByReply,
                                                onSort = onFollowSort,
                                                topSignal = overlay.followTopSignal,
                                                blurBg = blurBg,
                                                chromeActive = rootPager.currentPage == FOLLOW_TAB
                                            )
                                        }
                                        1 -> {
                                            val ui = statusOf(EXPLORE_URL)
                                            ExploreHomePage(
                                                home = exploreHome,
                                                feed = exploreFeed,
                                                onFeed = onExploreFeed,
                                                listState = exploreListState,
                                                refreshing = ui.refreshing,
                                                onRefresh = onRefresh,
                                                error = ui.error,
                                                needLogin = ui.needLogin,
                                                onOpenThread = onOpenThread,
                                                onOpenBoard = onOpenBoard,
                                                onImage = onImage,
                                                onThumbNeeded = onThumbNeeded,
                                                onRetry = onRetry,
                                                onDump = onDump,
                                                onLogin = onLogin,
                                                blocked = blockedWords,
                                                blockedUsers = overlay.profile.blockedUsers,
                                                watch = watchWords,
                                                readTids = readTids,
                                                onActiveList = { exploreActiveList = it },
                                                blurBg = blurBg,
                                                chromeActive = rootPager.currentPage == EXPLORE_TAB,
                                            )
                                        }
                                        else -> {
                                            if (!loggedIn) {
                                                LoginPromptView(onLogin)
                                            } else {
                                                LaunchedEffect(rootPager.currentPage, currentAccountId) {
                                                    if (rootPager.currentPage == PROFILE_TAB) overlay.profile.onEnsureMyProfile()
                                                }
                                                ProfileContent(
                                                    pvm = overlay.profile.vm,
                                                    fallbackUid = currentAccountId.orEmpty(),
                                                    fallbackName = loginName.orEmpty(),
                                                    followed = overlay.profile.followed,
                                                    onToggleFollow = overlay.profile.onToggleFollow,
                                                    onOpenThread = onOpenThread,
                                                    onExternal = onExternal,
                                                    onImage = onImage,
                                                    onRetry = overlay.profile.onRefresh,
                                                    onOpenAlbum = overlay.profile.onAlbum,
                                                    onCloseAlbum = overlay.profile.onCloseAlbum,
                                                    onOpenBlog = overlay.profile.onOpenBlog,
                                                    onThumbNeeded = onThumbNeeded,
                                                    bottomPad = 110.dp,
                                                    showFollow = false,
                                                    readTids = readTids,
                                                    isMyPage = true,
                                                    onOpenPoints = overlay.profile.onOpenPoints,
                                                    onOpenMessages = overlay.profile.onOpenMessages,
                                                    hasNewMessage = overlay.profile.messageHasNew,
                                                    showPoints = true,
                                                    watchEntries = watchLater.map { HistoryStore.Entry(it.tid, it.title, it.url, it.ts, it.tag) },
                                                    historyEntries = history,
                                                    watchListState = watchListState,
                                                    historyListState = historyListState,
                                                    onOpenWatch = onOpenWatch,
                                                    onClearWatch = onClearWatch,
                                                    onDeleteWatch = onDeleteWatch,
                                                    onWatchSelectionCount = onWatchSelectionCount,
                                                    onWatchSelecting = onWatchSelecting,
                                                    onOpenHistory = onOpenHistory,
                                                    onClearHistory = onClearHistory,
                                                    onDeleteHistory = onDeleteHistory,
                                                    onHistorySelectionCount = onHistorySelectionCount,
                                                    onHistorySelecting = onHistorySelecting,
                                                    onEnsureLoaded = overlay.profile.onEnsureMyProfile,
                                                    exitSignal = historyExitSignal,
                                                    selectAllSignal = selectAllSignal,
                                                    clearSelectionSignal = clearSelectionSignal,
                                                    blockedWords = blockedWords,
                                                    watchWords = watchWords,
                                                    blurBg = blurBg,
                                                    pageBackdrop = chromeBackdrop,
                                                    chromeActive = rootPager.currentPage == PROFILE_TAB,
                                                )
                                            }
                                        }
                                    }
                                }
                                }
                            }
                            entry<AppRoute.ProfileSearch> { ps ->
                                ScenePage(ps) {
                                    val res = LocalSearchStore.get(ps.id)
                                    val q = res?.query ?: ps.query
                                    if (res == null || res.threads.isEmpty()) {
                                        SearchEmptyView(
                                            query = q,
                                            onRetry = {
                                                onBack()
                                                overlay.profile.vm?.openSearch()
                                            },
                                            onBack = onBack
                                        )
                                    } else {
                                        val localListState = rememberLazyListState()
                                        val pageData = ForumPage(
                                            title = "搜索：" + q,
                                            cats = emptyList(),
                                            threads = res.threads,
                                            pages = emptyList(),
                                            pageNo = 1,
                                            pageCount = 1
                                        )
                                        ForumView(
                                            page = pageData,
                                            loading = false,
                                            onThread = { t ->
                                                val blog = res.blogs.firstOrNull { it.url == t.url }
                                                if (blog != null) overlay.profile.onOpenBlog(blog)
                                                else onOpenThread(t)
                                            },
                                            onLoad = { _, _ -> },
                                            currentUrl = "local-search://" + ps.id,
                                            onImage = onImage,
                                            listState = localListState,
                                            blocked = blockedWords,
                                            blockedUsers = overlay.profile.blockedUsers,
                                            applyUserBlock = false,
                                            watch = watchWords,
                                            readTids = readTids,
                                            onThumbNeeded = onThumbNeeded,
                                            markBounds = true,
                                            topInset = LocalBarInset.current
                                        )
                                    }
                                }
                            }
                            entry<AppRoute.Search> {
                                ScenePage(AppRoute.Search) {
                                SearchScreen(
                                    history = searchHistory,
                                    onCancel = onBack,
                                    onSubmit = onSearch,
                                    searchMode = SearchModeStore.mod,
                                    onSearchMode = { SearchModeStore.set(searchCtx, it) }
                                )
                                }
                            }
                            entry<AppRoute.Forum> { forum ->
                                ScenePage(forum) {
                                val ui = statusOf(forum.url)
                                val emptyList = forumPage?.threads.isNullOrEmpty() &&
                                    forumPage?.banner.isNullOrBlank() &&
                                    forumPage?.notice.isNullOrBlank() &&
                                    forumPage?.images.isNullOrEmpty()
                                val visibleThreads = forumPage?.threads?.count {
                                    !ContentPrefs.hit(it.title, blockedWords)
                                } ?: 0
                                val searchEmpty = forum.url.contains("search.php") &&
                                    !ui.loading && !ui.refreshing &&
                                    forumPage != null && visibleThreads == 0
                                when {
                                    ui.error != null -> ErrorView(
                                        ui.error, onRetry, onDump, onLogin,
                                        onBack = if (canGoBack) onBack else null,
                                        onOpenSite = onOpenSite,
                                        onOpenAccounts = onOpenAccounts
                                    )
                                    ui.needUpgrade && emptyList ->
                                        UpgradeView(ui.loading, onOpenSite)
                                    ui.needLogin && emptyList ->
                                        LoginPromptView(onLogin)
                                    ui.loading && emptyList -> ForumListSkeleton()
                                    searchEmpty -> SearchEmptyView(
                                        query = searchQueryOf(forum.url).ifBlank {
                                            forum.title.substringAfter("：", forum.title.removePrefix("搜索：")).trim()
                                        },
                                        kind = SearchKind.fromUrl(forum.url),
                                        onRetry = {
                                            searchOpen = true
                                            onOpenSearch()
                                        },
                                        onBack = onBack
                                    )
                                    else -> {
                                        ForumDetail(
                                            forum, forumPage, ui, onOpenThread, onLoad, currentUrl, onImage, forumListState,
                                            onRefresh, onThumbNeeded, blockedWords, watchWords, readTids,
                                            followedKeys, onToggleFollow, onFollowSort,
                                            blockedUsers = overlay.profile.blockedUsers,
                                            onSearchInBoard = { q -> overlay.onBoardSearch(q, Site.boardFid(forum.url).orEmpty()) },
                                            onExternal = onExternal
                                        )
                                        val albumVm = overlay.profile.vm
                                        if (forum.url.contains("search.php") && albumVm?.albumOpen != null) {
                                            AlbumSheet(
                                                album = albumVm.albumOpen!!,
                                                photos = albumVm.albumPhotos,
                                                loading = albumVm.albumLoading,
                                                notice = albumVm.albumNotice,
                                                noticeHtml = albumVm.albumNoticeHtml,
                                                onOpen = onExternal,
                                                onImage = onImage,
                                                onClose = overlay.profile.onCloseAlbum
                                            )
                                        }
                                    }
                                }
                                }
                            }
                            entry<AppRoute.Thread> { thread ->
                                // 新帖从顶开始；同一篇再进来用上次离开时的位置，第一帧就在那儿。
                                val threadListState = remember(thread.url) {
                                    val (index, offset) = threadScroll[thread.url] ?: (0 to 0)
                                    LazyListState(index, offset)
                                }
                                DisposableEffect(thread.url) {
                                    onDispose {
                                        threadScroll[thread.url] = threadListState.firstVisibleItemIndex to
                                            threadListState.firstVisibleItemScrollOffset
                                    }
                                }
                                ScenePage(thread) {
                                val ui = statusOf(thread.url)
                                val page = threadOf(thread.url)
                                // 已缓存正文也可能有几百 KB 的块和大量图片。进入动画期间
                                // 只组合轻量骨架，等导航真正稳定后的下一帧再挂载完整正文；
                                // 缓存命中与网络打开因此走完全相同的过渡负载。
                                val navTransition = LocalNavAnimatedContentScope.current.transition
                                val entering = nav.top == thread &&
                                    nav.arrivalOf(thread) == NavArrival.Enter &&
                                    !NavMotion.popping &&
                                    nav.enterToken != NavMotion.settledToken
                                var bodyMounted by remember(thread.url) { mutableStateOf(!entering) }
                                LaunchedEffect(thread.url, entering) {
                                    val bodyClock = System.currentTimeMillis()
                                    if (!entering) {
                                        Diag.log(
                                            "motion",
                                            "body mount " + threadBoundsKey(thread.url) +
                                                " arrival=" + nav.arrivalOf(thread) +
                                                " cached=" + (threadOf(thread.url) != null) + " wait=0"
                                        )
                                        bodyMounted = true
                                        return@LaunchedEffect
                                    }
                                    Diag.log(
                                        "motion",
                                        "enter thread " + threadBoundsKey(thread.url) +
                                            " cached=" + (threadOf(thread.url) != null)
                                    )
                                    // 新页第一帧的 current/target 可能暂时都为 Visible。
                                    // 必须实际见过一次运行态，不能把那种初始静止误认为过渡结束。
                                    var sawRunning = navTransition.currentState != navTransition.targetState
                                    kotlinx.coroutines.withTimeoutOrNull(900L) {
                                        snapshotFlow {
                                            navTransition.currentState to navTransition.targetState
                                        }.onEach { (current, target) ->
                                            if (current != target) sawRunning = true
                                        }.first { (current, target) ->
                                            sawRunning && current == EnterExitState.Visible &&
                                                target == EnterExitState.Visible
                                        }
                                    }
                                    // 导航库若异常地没有发运行态，900ms 后兜底，避免永久骨架。
                                    androidx.compose.runtime.withFrameNanos { }
                                    bodyMounted = true
                                    Diag.log(
                                        "motion",
                                        "body mount " + threadBoundsKey(thread.url) +
                                            " wait=" + (System.currentTimeMillis() - bodyClock) +
                                            " sawRunning=" + sawRunning + " cached=" + (page != null)
                                    )
                                }
                                if (ui.error != null) {
                                    ErrorView(
                                        ui.error, onRetry, onDump, onLogin,
                                        onBack = if (canGoBack) onBack else null,
                                        onOpenSite = onOpenSite,
                                        onOpenAccounts = onOpenAccounts,
                                        onOpenBrowser = onOpenBrowser,
                                        onPayBoard = { ThreadHintStore.pay() }
                                    )
                                } else {
                                    // 骨架与正文原先是硬切换：楼层多、图多的帖子会在过渡末尾
                                    // 突然整屏换内容，看起来像顿一下。改成短淡入衔接，
                                    // 骨架保留到正文完全显形，重页面也不会闪白。
                                    Crossfade(
                                        targetState = page != null && bodyMounted,
                                        animationSpec = tween(190, easing = pageMotionEasing),
                                        label = "thread-body"
                                    ) { ready ->
                                        val body = page
                                        if (!ready || body == null) {
                                            ThreadPageSkeleton()
                                        } else {
                                            ThreadView(
                                                page = body, loading = ui.loading, onLoad = onLoad, onExternal = onExternal,
                                                onReply = onReply, onRate = onRate, onVote = onVote, onAttach = onAttach, onImage = onImage,
                                                rateBusy = routeTid(thread.url) in taskUi.rateBusy,
                                                listState = threadListState, threadTid = threadTid,
                                                attachments = attachments, attachLoads = attachLoads, attachTexts = attachTexts,
                                                attachFocus = attachFocus, onFocusConsumed = onFocusConsumed,
                                                onNeedAttachText = onNeedAttachText,
                                                onOpenAttachment = onOpenAttachment,
                                                onCopyText = onCopyText, onFreeCopyText = onFreeCopyText,
                                                onOpenProfile = overlay.profile.onOpenProfile,
                                                blockedUsers = overlay.profile.blockedUsers,
                                                onFloorSend = onFloorSend,
                                                postStandard = dataManage.postStandardMode,
                                                swipe = overlay.swipe
                                            )
                                        }
                                    }
                                }
                                }
                            }
                            entry<AppRoute.Blog> { blog ->
                                ScenePage(blog) {
                                    BlogDetailView(
                                        vm = overlay.profile.vm,
                                        url = blog.url,
                                        onRetry = onRetry,
                                        onDump = onDump,
                                        onLogin = onLogin,
                                        onBack = if (canGoBack) onBack else null,
                                        onOpenSite = onOpenSite,
                                        onOpenAccounts = onOpenAccounts,
                                        onOpenBrowser = onOpenBrowser,
                                        onExternal = onExternal,
                                        onImage = onImage,
                                        onOpenProfile = overlay.profile.onOpenProfile,
                                        blockedUsers = overlay.profile.blockedUsers
                                    )
                                }
                            }
                            entry<AppRoute.Profile> { profile ->
                                ScenePage(profile) {
                                    ProfileContent(
                                        pvm = overlay.profile.vm,
                                        fallbackUid = profile.uid,
                                        fallbackName = profile.name,
                                        followed = overlay.profile.followed,
                                        onToggleFollow = overlay.profile.onToggleFollow,
                                        showFollow = profile.uid != currentAccountId,
                                        onOpenThread = onOpenThread,
                                        onExternal = onExternal,
                                        onImage = onImage,
                                        onRetry = overlay.profile.onRefresh,
                                        onOpenAlbum = overlay.profile.onAlbum,
                                        onCloseAlbum = overlay.profile.onCloseAlbum,
                                        onOpenBlog = overlay.profile.onOpenBlog,
                                        onThumbNeeded = onThumbNeeded,
                                        bottomPad = 32.dp,
                                        readTids = readTids,
                                        blurBg = blurBg,
                                        pageBackdrop = chromeBackdrop,
                                        chromeActive = true,
                                        onOpenPoints = overlay.profile.onOpenPoints,
                                        onOpenMessages = overlay.profile.onOpenMessages,
                                        onOpenMessage = overlay.profile.onOpenMessage,
                                        showPoints = profile.uid == currentAccountId,
                                        blocked = overlay.profile.blocked,
                                        onUnblock = {
                                            overlay.profile.onUnblockUser(profile.uid, profile.name)
                                        },
                                    )
                                }
                            }
                            entry<AppRoute.Messages> {
                                ScenePage(AppRoute.Messages) {
                                    MessagesScreen(
                                        state = overlay.messages.state,
                                        onSelectLeaf = overlay.messages.onSelectLeaf,
                                        onRetry = overlay.messages.onRetry,
                                        onRefresh = overlay.messages.onRefresh,
                                        onPage = overlay.messages.onPage,
                                        onOpenEntry = overlay.messages.onOpenEntry,
                                        onMarkRead = overlay.messages.onMarkRead,
                                        onOpenUrl = overlay.messages.onOpenUrl,
                                        onLogin = overlay.messages.onLogin,
                                        onNoticeAction = overlay.messages.onNoticeAction,
                                        blurBg = blurBg,
                                    )
                                }
                            }
                            entry<AppRoute.MessageThread> { thread ->
                                ScenePage(thread) {
                                    MessageThreadScreen(
                                        state = overlay.messages.state,
                                        uid = thread.uid,
                                        name = thread.name,
                                        onRetry = { overlay.messages.onRetryDetail(thread.uid) },
                                        onOpenUrl = overlay.messages.onOpenUrl,
                                        onOpenProfile = overlay.messages.onOpenProfile,
                                        onLogin = overlay.messages.onLogin,
                                        onSendMessage = overlay.messages.onSendMessage
                                    )
                                }
                            }
                            entry<AppRoute.Points> {
                                ScenePage(AppRoute.Points) {
                                    PointsView(
                                        state = overlay.points.state,
                                        listState = pointsListState,
                                        onRetry = overlay.points.onRetry,
                                        onQuery = overlay.points.onQuery,
                                        onPage = overlay.points.onPage,
                                        onOpenThread = overlay.points.onOpenThread,
                                        onLogin = onLogin
                                    )
                                }
                            }
                            entry<AppRoute.MedalShop> {
                                ScenePage(AppRoute.MedalShop) {
                                    MedalShopRoute(overlay.medals, overlay.scene.onLogin)
                                }
                            }
                            entry<AppRoute.MyMedals> {
                                ScenePage(AppRoute.MyMedals) {
                                    MyMedalsRoute(overlay.medals, overlay.scene.onLogin)
                                }
                            }
                            entry<AppRoute.MedalDetail> { detail ->
                                ScenePage(detail) {
                                    MedalDetailRoute(overlay.medals, overlay.medals.onCloseDetail)
                                }
                            }
                            entry<AppRoute.Attachments> {
                                ScenePage(AppRoute.Attachments) {
                                AttachManagerPage(
                                    entries = attachments,
                                    listState = attachListState,
                                    onOpenThread = { e -> onOpenHistory(e.url, e.title) },
                                    onView = onOpenAttachment,
                                    onSelectionCount = onAttachSelectionCount,
                                    onSelectionMode = onAttachSelecting,
                                    onDeleteSelected = onDeleteAttachments,
                                    exitSignal = historyExitSignal,
                                    selectAllSignal = selectAllSignal,
                                    clearSelectionSignal = clearSelectionSignal,
                                    backdrop = null,
                                    blur = blurBg
                                )
                                }
                            }
                            entry<AppRoute.Settings> {
                                ScenePage(AppRoute.Settings) {
                                SettingsView(
                                    onAccounts = onOpenAccounts,
                                    blockedWords = blockedWords,
                                    blockedUsers = overlay.profile.blockedUsers,
                                    watchWords = watchWords,
                                    onOpenContentPref = onOpenContentPref,
                                    onOpenChangelog = onOpenChangelog,
                                    onOpenFeatures = onOpenFeatures,
                                    appVersion = appVersion,
                                    update = update,
                                    fontScale = fontScale,
                                    themeMode = themeMode,
                                    cacheMb = cacheMb,
                                    cacheBytes = cacheBytes,
                                    cacheCount = cacheCount,
                                    dataManage = dataManage,
                                    onClearHistory = onClearHistory,
                                    onSetThemeMode = onSetThemeMode,
                                    onSetFontScale = onSetFontScale,
                                    blurBg = blurBg,
                                    onSetBlurBg = onSetBlurBg,
                                    highContrast = highContrast,
                                    onSetHighContrast = onSetHighContrast,
                                    navIconOnly = overlay.navIconOnly,
                                    onSetNavIconOnly = overlay.onSetNavIconOnly,
                                    threadSwipeEnabled = overlay.threadSwipeEnabled,
                                    onSetThreadSwipeEnabled = overlay.onSetThreadSwipeEnabled,
                                    autoSignEnabled = autoSignEnabled,
                                    autoAwardEnabled = autoAwardEnabled,
                                    autoSpaceEnabled = autoSpaceEnabled,
                                    autoPokeEnabled = autoPokeEnabled,
                                    autoStanceEnabled = autoStanceEnabled,
                                    autoExchangeEnabled = autoExchangeEnabled,
                                    exchangePasswordSet = exchangePasswordSet,
                                    exchangeNeedsPassword = exchangeNeedsPassword,
                                    loggedIn = loggedIn,
                                    onSetAutoSign = onSetAutoSign,
                                    onSetAutoAward = onSetAutoAward,
                                    onSetAutoSpace = onSetAutoSpace,
                                    onSetAutoPoke = onSetAutoPoke,
                                    onSetAutoStance = onSetAutoStance,
                                    onSetAutoExchange = onSetAutoExchange,
                                    onSaveExchangePassword = onSaveExchangePassword,
                                    onOpenSign = onOpenSign,
                                    onOpenAward = onOpenAward,
                                    onOpenSpace = onOpenSpace,
                                    onOpenPoke = onOpenPoke,
                                    onOpenStance = onOpenStance,
                                    onOpenExchange = onOpenExchange,
                                    onSetCacheMb = onSetCacheMb,
                                    onClearCache = onClearCache,
                                    onExportLogs = onExportLogs,
                                    onSaveLogs = onSaveLogs,
                                    onPickLogDir = onPickLogDir,
                                    logExportDirName = logExportDirName,
                                    onExportData = onExportData,
                                    onImportData = onImportData,
                                    follows = follows,
                                    onReorderFollows = onReorderFollows,
                                    onRemoveFollow = onRemoveFollow,
                                    onExternal = onExternal,
                                    onOpenAttachManager = onOpenAttachManager,
                                    onOpenDataManage = { nav.push(AppRoute.DataManage) },
                                    attachmentCount = attachmentCount,
                                    onOpenMenu = openSettingsMenu
                                )
                                }
                            }
                            entry<AppRoute.DataManage> {
                                ScenePage(AppRoute.DataManage) {
                                    DataManageView(
                                        cacheMb = cacheMb,
                                        cacheBytes = cacheBytes,
                                        cacheCount = cacheCount,
                                        dataManage = dataManage,
                                        onSetCacheMb = onSetCacheMb,
                                        onClearHistory = onClearHistory,
                                        onClearCache = onClearCache,
                                        onExportLogs = onExportLogs,
                                        onSaveLogs = onSaveLogs,
                                        onPickLogDir = onPickLogDir,
                                        logExportDirName = logExportDirName,
                                        onExportData = onExportData,
                                        onImportData = onImportData,
                                        onOpenAttachManager = onOpenAttachManager,
                                        attachmentCount = attachmentCount,
                                        onOpenMenu = openSettingsMenu
                                    )
                                }
                            }
                            entry<AppRoute.Deep> { ScenePage(AppRoute.Deep) { Box(Modifier.fillMaxSize()) } }
                        }
                    )
            NavDisplay(
                entries = entries,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val arrival = nav.arrivalOf(nav.top)
                    val inPlace = arrival == NavArrival.InPlace
                    // 横滑切帖：新帖从手指滑入的一侧进入，旧帖继续滑出。
                    if (arrival == NavArrival.SwipeNext || arrival == NavArrival.SwipePrev) {
                        // 横滑位移已经在页面内完成，路由切换时直接替换页面，避免再播一遍横向滑动。
                        NavMotion.popping = false
                        NavMotion.predictive = false
                        NavMotion.gestureCommit = false
                        NavMotion.enterHeld = false
                        // 横滑落定后不再重复平移：新页在原位短淡入，旧页的邻帖预览保持不透明垫底，
                        // 等新页完全显形再移除，避免路由替换瞬间露底闪白。
                        ContentTransform(
                            targetContentEnter = fadeIn(
                                tween(140, easing = pageMotionEasing),
                                initialAlpha = 0f
                            ),
                            initialContentExit = fadeOut(
                                tween(140, easing = pageMotionEasing),
                                targetAlpha = 0.999f
                            ),
                            targetContentZIndex = 1f,
                            sizeTransform = null,
                        )
                    } else {
                    // 手势取消不改 enterToken，但导航库会走这条正向过渡。已经展开过的页不能再设 enterHeld。
                    val gestureReturn = NavMotion.predictive || NavMotion.gestureCommit ||
                        (nav.enterToken > 0 && nav.enterToken == NavMotion.settledToken)
                    NavMotion.popping = false
                    if (gestureReturn) {
                        // 侧滑取消会被当成一次正向过渡。不能再置 enterHeld，否则当前页会从点击位置重新展开。
                        NavMotion.enterHeld = false
                        ContentTransform(
                            targetContentEnter = fadeIn(snap()),
                            initialContentExit = fadeOut(snap()),
                            targetContentZIndex = 1f,
                            sizeTransform = null,
                        )
                    } else {
                        NavMotion.predictive = false
                        NavMotion.gestureCommit = false
                        NavMotion.enterHeld = !inPlace
                        if (inPlace) {
                            ContentTransform(
                                targetContentEnter = fadeIn(snap()),
                                initialContentExit = fadeOut(snap()),
                                targetContentZIndex = 1f,
                                sizeTransform = null,
                            )
                        } else {
                            pageBoundsTransform(incomingOnTop = true)
                        }
                    }
                    }
                },
                popTransitionSpec = {
                    NavMotion.popping = true
                    NavMotion.enterHeld = false
                    if (NavMotion.gestureCommit) {
                        backSlideTransform(NavMotion.gestureEdge, release = true)
                    } else {
                        NavMotion.predictive = false
                        pageBoundsTransform(incomingOnTop = false)
                    }
                },
                predictivePopTransitionSpec = { edge ->
                    NavMotion.popping = true
                    NavMotion.predictive = true
                    NavMotion.gestureCommit = true
                    NavMotion.gestureEdge = edge
                    NavMotion.enterHeld = false
                    // 手指按下时这一页已经在屏幕上。之后无论滑回去取消还是松手确认，都不再从点击处展开。
                    if (nav.enterToken > NavMotion.settledToken) NavMotion.settledToken = nav.enterToken
                    backSlideTransform(edge, release = false)
                },
                onBack = { onBack() },
            )
            // 后注册的返回处理优先。选择模式下退出选择，而不是把整个页面弹出。
            androidx.activity.compose.BackHandler(enabled = inHistorySelection) {
                historyExitSignal++
            }
            val dispatcher = androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner.current
                ?.navigationEventDispatcher
            LaunchedEffect(dispatcher) {
                var gestureTop = nav.top
                dispatcher?.transitionState?.collect { state ->
                    if (state is androidx.navigationevent.NavigationEventTransitionState.InProgress &&
                        state.direction == androidx.navigationevent.NavigationEventTransitionState.TRANSITIONING_BACK
                    ) {
                        gestureTop = nav.top
                        if (nav.enterToken > NavMotion.settledToken) NavMotion.settledToken = nav.enterToken
                    } else if (NavMotion.gestureCommit) {
                        NavMotion.predictive = false
                        if (nav.top == gestureTop) {
                            // 松手取消，栈没变。确认返回时栈已经弹出，滑出还留在弹出过渡上。
                            if (nav.enterToken > NavMotion.settledToken) NavMotion.settledToken = nav.enterToken
                            NavMotion.enterHeld = false
                            NavMotion.gestureCommit = false
                            NavMotion.popping = false
                        }
                    }
                }
            }
            }
        }

        if (verifyPage) verifyWeb?.let { web ->
            // 验证页同样用独立 Dialog 窗口：和登录页一致，WebView 不再叠在被模糊录制的主窗口里，
            // 避免 renderer 与截图/模糊层抢 GPU 导致整进程被回收。
            androidx.compose.ui.window.Dialog(
                onDismissRequest = onVerifyClose,
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = true
                )
            ) {
            Box(Modifier.fillMaxSize().background(colors.background)) {
                Column(Modifier.fillMaxSize().imePadding()) {
                    Row(
                        Modifier.fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.systemBars)
                            .height(56.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleBtn(CouiIcons.Filled.Back, onVerifyClose)
                        Txt(
                            "站点验证",
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            size = 17.sp,
                            weight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniSpinner(14.dp, colors.accent)
                        Spacer(Modifier.width(8.dp))
                        Txt(
                            "正在自动验证，请稍候。",
                            size = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                    AndroidView(
                        factory = {
                            val wrapper = android.widget.FrameLayout(it)
                            (web.parent as? android.view.ViewGroup)?.removeView(web)
                            wrapper.addView(
                                web,
                                android.widget.FrameLayout.LayoutParams(
                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            wrapper
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
            }
        }

        if (loginPage && loginWeb != null) {
            // 独立 Dialog 才有正常的输入法焦点；表单和网页两种模式都在 LoginScreen 里。
            LoginDialog(
                web = loginWeb,
                ui = loginUi,
                onClose = onLoginClose,
                onDone = onLoginDone,
                onSubmit = onLoginSubmit,
                onRefreshCode = onLoginRefreshCode,
                onRetry = onLoginRetry,
                onUseWeb = onLoginUseWeb,
                onUseForm = onLoginUseForm
            )
        }

        if (loginAskReturn) {
            CouiConfirmDialog(
                title = "已获取到登录信息",
                message = "检测到登录 Cookie，是否返回首页并刷新帖子列表？",
                confirmText = "返回首页",
                onConfirm = onLoginReturnHome,
                onDismiss = onLoginReturnDismiss,
                dismissText = "继续浏览"
            )
        }

        if (loginExpiredAsk) {
            LoginExpiredDialog(
                onLogin = onLoginExpiredLogin,
                onDismiss = onLoginExpiredDismiss
            )
        }

        val noticeAction = overlay.messages.state.noticeAction
        if (noticeAction != null) {
            NoticeActionDialog(
                action = noticeAction,
                onConfirm = overlay.messages.onConfirmNoticeAction,
                onDismiss = overlay.messages.onDismissNoticeAction
            )
        }

        // 隐藏的取数 WebView（1dp，不渲染任何可见内容）
        AndroidView(factory = { host }, modifier = Modifier.size(1.dp))

        val globalLoadingMessage = when {
            dataManage.cacheBusy -> "正在清理缓存…"
            busy && !rateOpen && !replyOpen -> "处理中…"
            !rateOpen && !replyOpen -> overlay.threadLoadingMessage
            else -> null
        }
        if (globalLoadingMessage != null) CouiLoadingDialog(globalLoadingMessage, chromeBackdrop)

        if (searchOpen && !inHistorySelection) {
            // 遮罩由 SearchDialog 自己负责淡入淡出；这里再垫一层实色会把它压住，
            // 关闭时看起来就是遮罩瞬间消失、输入栏硬切。
            SearchDialog(
                history = searchHistory,
                onDeleteHistory = onDeleteSearchHistory,
                onCancel = { searchOpen = false },
                onSearch = {
                    searchOpen = false
                    onSearch(it)
                },
                backdrop = if (blurBg) chromeBackdrop else null,
                showModePicker = true,
                searchMode = SearchModeStore.mod,
                onSearchMode = { SearchModeStore.set(searchCtx, it) }
            )
        }
        AvatarMenu(
            visible = topMenuOpen,
            items = topMenuItems,
            source = menuBlur,
            blur = blurBg,
            anchor = topMenuAnchor,
            dividers = nav.top !is AppRoute.Thread,
            onDismiss = { topMenuOpen = false }
        )
        SettingsMenuOverlay(
            host = settingsMenuHost,
            source = menuBlur,
            blur = blurBg
        )
        if (accountsOpen) AccountDialog(
            accounts, currentAccountId, onSwitchAccount, onDeleteAccount, onAddAccount, onCloseAccounts
        )
        if (contentPrefOpen) ContentPrefDialog(
            kind = contentPrefKind,
            items = contentPrefItems,
            blockedUsers = overlay.profile.blockedUsers,
            onAdd = onAddContentPref,
            onDelete = onDeleteContentPref,
            onUnblockUser = { uid, name -> overlay.profile.onUnblockUser(uid, name) },
            onClose = onCloseContentPref
        )
        if (titlePickOpen) TitlePickDialog(
            title = titlePickTitle,
            blockedWords = blockedWords,
            watchWords = watchWords,
            onAdd = onAddTitlePick,
            onClose = onCloseTitlePick
        )
        if (fileTextOpen) FileTextDialog(
            title = fileTextTitle,
            text = fileTextBody,
            onOpen = onExternal,
            onClose = onCloseFileText
        )
        if (attachConfirmOpen) AttachInfoDialog(
            name = attachConfirmName,
            meta = attachConfirmMeta,
            onConfirm = onConfirmAttachDownload,
            onCancel = onCloseAttachConfirm
        )
        if (attachPayOpen) AttachBuyDialog(
            name = attachPayName,
            price = attachPayPrice,
            balance = attachPayBalance,
            busy = attachPayBusy,
            onConfirm = onConfirmAttachPay,
            onCancel = onCloseAttachPay
        )
        if (changelogOpen) ChangelogDialog(Changelog.all, onCloseChangelog)
        if (featuresOpen) FeaturesDialog(onCloseFeatures)
        if (update.dialogOpen && update.release != null) {
            UpdateConfirmDialog(
                version = update.release.version,
                notes = update.release.notes,
                downloading = update.downloading,
                progress = update.progress,
                onUpdate = update.onUpdateNow,
                onIgnore = update.onIgnoreVersion,
                onDismiss = update.onDismissDialog
            )
        }
        // 使用声明优先级最高：确认之后才展示更新日志
        if (upgradeReleases.isNotEmpty() && !firstRunNotice) UpgradeLogDialog(upgradeReleases, onDismissUpgradeLog)
        if (firstRunNotice) FirstRunNoticeDialog(onDismissFirstRunNotice)
        // 签到 / 抽卡走底部非模态提示，不挡住后面的页面
        if (!loginPage && !verifyPage) {
            var dailyShown by remember { mutableStateOf(dailyRewards) }
            SideEffect {
                if (dailyRewards.isNotEmpty()) dailyShown = dailyRewards
            }
            val dailyLift = when {
                // 底栏本体 56dp + 10dp 内边距，再留 20dp 呼吸区；74dp 会和导航胶囊贴边。
                showBottomBar && route == AppRoute.Home && !inHistorySelection -> 88.dp
                route is AppRoute.Thread -> 74.dp
                else -> 16.dp
            }
            AnimatedVisibility(
                visible = dailyRewards.isNotEmpty(),
                modifier = Modifier.align(Alignment.BottomCenter).zIndex(30f),
                enter = slideInVertically(tween(280)) { it } + fadeIn(tween(200)),
                exit = fadeOut(tween(140))
            ) {
                DailyTaskBanner(
                    dailyShown,
                    dailyLift,
                    menuBlur,
                    blurBg,
                    onCloseDailyRewards,
                    onExternal
                )
            }
        }
        // 回复/评分各自一条横幅，叠在底部。滑走只收起进行中的那一条。
        val shownTasks = taskUi.tasks.filter { !it.hidden }
        if (shownTasks.isNotEmpty()) {
            val taskLift = when {
                route is AppRoute.Thread -> 74.dp
                showBottomBar && route == AppRoute.Home && !inHistorySelection -> 88.dp
                else -> 16.dp
            } + if (dailyRewards.isNotEmpty()) 96.dp else 0.dp
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(31f)
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 16.dp, end = 16.dp, bottom = taskLift)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                shownTasks.forEach { task ->
                    key(task.id) {
                        TaskFlowBanner(
                            task = task,
                            blur = menuBlur,
                            blurEnabled = blurBg,
                            onAction = { onFlowAction(task.id, it) },
                            onSwipeDismiss = { onFlowSwipe(task.id) }
                        )
                    }
                }
            }
        }
        if (replyOpen) ReplyDialog(
            replyComposerKey,
            replyDraft,
            taskUi.replyCaption,
            onCancelReply,
            onSendReply,
            if (blurBg) chromeBackdrop else null
        )
        if (FloorReplyUi.open && route is AppRoute.Thread) FloorReplyOverlay(
            if (blurBg) chromeBackdrop else null
        )
        if (rateOpen) RateDialog(
            rateDraft, taskUi.rateCaption, rateFields, onCancelRate, onSendRate,
            if (blurBg) chromeBackdrop else null
        )
        if (imageUrl != null) {
            val allImages = remember(threadPage, imageGroup) {
                if (imageGroup.isNotEmpty()) imageGroup.distinct()
                else threadPage?.posts?.flatMap { p ->
                    collectImageUrls(p.blocks) + collectImageUrls(p.signature)
                }?.distinct().orEmpty()
            }
            ImageDialog(allImages, imageUrl, onCloseImage) { url -> ImageActionUi.open(url) }
        }
        ImageActionOverlay()
    }
    }
    }
    }
}

/**
 * COUI 底栏没有左附件时仍占着 56dp 圆钮加 12dp 间距，导航项被挤在剩余宽度里。
 * 测量时把这段空位补回去，再整条左移同样距离：搜索钮停在原处，胶囊吃掉空位变宽。
 * 单项最宽 70dp，屏幕已经够宽、再加就会被库居中时就不再加。
 */
@Composable
private fun Modifier.widenCouiNavCapsule(itemCount: Int): Modifier {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val tappable = WindowInsets.tappableElement
    val horizontalInset = tappable.getLeft(density, direction) + tappable.getRight(density, direction)
    val reclaimPx = with(density) { 68.dp.roundToPx() }
    val sidePaddingPx = with(density) { 32.dp.roundToPx() }
    val count = itemCount.coerceAtLeast(1)
    val maxMenuPx = with(density) { (24.dp + 70.dp * count + 8.dp * (count - 1)).roundToPx() }
    val reservePx = with(density) { 136.dp.roundToPx() }
    return layout { measurable, constraints ->
        if (!constraints.hasBoundedWidth || constraints.maxWidth <= 0) {
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
        } else {
            val room = maxMenuPx + reservePx + sidePaddingPx + horizontalInset - constraints.maxWidth
            val extra = room.coerceIn(0, reclaimPx)
            val placeable = measurable.measure(
                constraints.copy(maxWidth = constraints.maxWidth + extra)
            )
            layout(constraints.maxWidth, placeable.height) {
                placeable.placeRelative(-extra, 0)
            }
        }
    }
}

/** 跨父容器与 COUI 原生回调共享同一次按压，不再从坐标猜测胶囊索引。 */
private class CouiHomeNavRelay {
    /** 「我」页底栏搜索按钮的 COUI 菜单状态与锚点；挂在既有 relay 上，避免放大 AppUi 合成 lambda 参数槽位。 */
    val searchMenuOpen = mutableStateOf(false)
    var searchAnchor: com.itos.coui.menu.CouiMenuAnchor? = null
    var tracking = false
        private set
    var moved = false
        private set
    var downAt = 0L
        private set
    var longPressTimeout = 480L
        private set
    var nativeSerial = 0
        private set
    var downX = 0f
        private set
    var lastNativeIndex = 0
        private set
    // 用原生 onSelection 回传的 (手指x, 真实索引) 自校准分项宽度，
    // 不再手写边距反推，避免再次整体错位。
    private var sampleX = Float.NaN
    private var sampleIdx = 0
    private var itemWidth = 0f

    fun start(now: Long, timeout: Long, enabled: Boolean, x: Float) {
        tracking = enabled
        moved = false
        downAt = now
        longPressTimeout = timeout
        downX = x
    }

    fun markMoved() { moved = true }

    /** 返回这次原生选中是否应解释为长按；同时让父容器跳过兜底点击。 */
    fun onNativeSelection(now: Long, idx: Int): Boolean {
        nativeSerial++
        lastNativeIndex = idx
        val step = kotlin.math.abs(idx - sampleIdx)
        if (!sampleX.isNaN() && step >= 1) {
            itemWidth = kotlin.math.abs(downX - sampleX) / step
        }
        sampleX = downX
        sampleIdx = idx
        return tracking && !moved && now - downAt >= longPressTimeout
    }

    /** 长按判定时手指所在项；没有校准数据时退回当前页。 */
    fun indexAt(current: Int, total: Int): Int {
        if (sampleX.isNaN() || itemWidth <= 0f || total <= 0) return current
        val guess = sampleIdx + ((downX - sampleX) / itemWidth).roundToInt()
        return guess.coerceIn(0, total - 1)
    }

    fun finish() { tracking = false }
}

/**
 * COUI 原生导航负责给出真实索引；这里只记录按压时长/位移，并为“重复点当前项、
 * 原生不发 onSelection”的场景做兜底。避免再用错误的几何映射把第一项识别成第二项。
 */
private fun Modifier.couiHomeNavObserver(
    relay: CouiHomeNavRelay,
    currentPage: () -> Int,
    onTap: (Int) -> Unit,
    onLongPress: (Int) -> Unit
): Modifier = composed {
    val current by rememberUpdatedState(currentPage)
    val tap by rememberUpdatedState(onTap)
    val longPress by rememberUpdatedState(onLongPress)
    pointerInput(relay) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // 右侧搜索是独立 FAB，不应被当成当前导航项的重复点击。
            val inMenu = down.position.x < size.width - 88.dp.toPx()
            relay.start(
                android.os.SystemClock.uptimeMillis(),
                viewConfiguration.longPressTimeoutMillis,
                inMenu,
                down.position.x
            )
            Diag.log("nav", "observer down tracking=" + inMenu + " current=" + current.invoke())
            val start = down.position
            var longFired = false
            while (true) {
                val now = android.os.SystemClock.uptimeMillis()
                val deadline = relay.downAt + relay.longPressTimeout
                // 手指静止时系统不产生新事件，长按松手又是 ACTION_CANCEL，
                // 等抬起才判定会永远等不到；到点必须主动判定。
                val event = if (!longFired && now < deadline) {
                    withTimeoutOrNull(deadline - now) { awaitPointerEvent(PointerEventPass.Initial) }
                } else {
                    awaitPointerEvent(PointerEventPass.Initial)
                }
                if (event == null) {
                    if (relay.tracking && !relay.moved) {
                        longFired = true
                        val idx = relay.indexAt(current.invoke(), ROOT_TAB_COUNT)
                        Diag.log("nav", "observer long idx=" + idx)
                        longPress.invoke(idx)
                    }
                    continue
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                if ((change.position - start).getDistance() > viewConfiguration.touchSlop) {
                    relay.markMoved()
                }
                val released = !change.pressed
                if (longFired) {
                    // 长按已提交，吃掉剩余事件，避免松手时原生再切一次页。
                    change.consume()
                    if (released) {
                        relay.finish()
                        break
                    }
                    continue
                }
                if (change.changedToUp()) {
                    if (relay.tracking) {
                        val serial = relay.nativeSerial
                        val elapsed = android.os.SystemClock.uptimeMillis() - relay.downAt
                        val wasMoved = relay.moved
                        // Initial 先于子节点 Main。等原生 onSelection 有机会给出真实 idx，
                        // 只有它没来时（重复点当前项）才用当前页兜底。
                        withTimeoutOrNull(56) { awaitPointerEvent(PointerEventPass.Initial) }
                        if (relay.tracking && relay.nativeSerial == serial && !wasMoved) {
                            val idx = current.invoke()
                            if (elapsed >= relay.longPressTimeout && idx <= EXPLORE_TAB) {
                                Diag.log("nav", "observer fallback long idx=" + idx)
                                longPress.invoke(idx)
                            } else if (elapsed < relay.longPressTimeout) {
                                Diag.log("nav", "observer fallback tap idx=" + idx)
                                tap.invoke(idx)
                            }
                        }
                    }
                    relay.finish()
                    break
                }
                if (released) {
                    // 系统取消手势（ACTION_CANCEL）时同样按持有时长判定长按。
                    if (relay.tracking && !relay.moved &&
                        android.os.SystemClock.uptimeMillis() - relay.downAt >= relay.longPressTimeout
                    ) {
                        val idx = relay.indexAt(current.invoke(), ROOT_TAB_COUNT)
                        Diag.log("nav", "observer cancel long idx=" + idx)
                        longPress.invoke(idx)
                    }
                    relay.finish()
                    break
                }
            }
        }
    }
}

/** 原生导航没有长按/重复点击回调，在 Initial 阶段旁路观察，不抢选中与拖动。 */
private fun Modifier.couiHomeNavGestures(
    onLongPress: (Int) -> Unit
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val idx = (down.position.x / (size.width / ROOT_TAB_COUNT.toFloat())).toInt()
            .coerceIn(0, ROOT_TAB_COUNT - 1)
        val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            waitForUpOrCancellation()
        }
        if (up == null) {
            val change = currentEvent.changes.firstOrNull { it.id == down.id }
            if (change != null && change.pressed && !change.isConsumed) {
                onLongPress(idx)
                // 长按已提交后吃掉后续移动与抬起，避免原生导航再触发一次切页。
                while (true) {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                    if (event.changes.none { it.pressed }) break
                }
            }
        }
    }
}

/** 首页搜索、帖子回复共用 COUI 悬浮按钮；没有采样源时退回同尺寸胶囊。 */
@Composable
internal fun CouiActionFab(
    onClick: () -> Unit,
    backdrop: CouiBackdrop?,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = CouiTheme.colorScheme
    if (backdrop != null && floatingChromeAllowed()) {
        CouiFab(
            modifier = modifier,
            backdrop = backdrop,
            onClick = onClick,
            dark = colors.onSurface.luminance() > 0.5f,
            // COUI Fab 默认前景为白色；深色/高对比度下 onAccent 可能是深色，不能让图标变黑灰。
            contentColor = Color.White,
        ) { content() }
    } else if (backdrop != null) {
        Box(
            modifier
                .size(56.dp)
                .clip(CircleShape)
                .drawCouiBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = { blur(FabBlurPx) },
                    onDrawSurface = { drawRect(colors.accent.copy(alpha = 0.90f)) }
                )
                .pressMorph(onClick),
            contentAlignment = Alignment.Center
        ) { content() }
    } else {
        Box(
            modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colors.accent)
                .pressMorph(onClick),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

/**
 * 底栏和输入栏浮动材质的模糊半径，单位是像素。
 * 库里的 `CouiFloatingMaterial.blurRadius` 不随 dp 放大。
 */
private const val CapsuleBlurPx = 25f

/** 有色悬浮按钮的模糊半径，单位是像素，对应 `CouiFabDefaults.material` 的 10px。 */
private const val FabBlurPx = 10f

/** 底栏胶囊：模糊时按导航材质罩色，纯色时用同一圆角、不铺强调色。 */
@Composable
private fun navCapsuleBackground(backdrop: CouiBackdrop?, solid: Boolean): Modifier {
    val colors = CouiTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    if (backdrop != null) {
        return Modifier.drawCouiBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(CapsuleBlurPx) },
            onDrawSurface = {
                val navDark = colors.onSurface.luminance() > 0.5f
                drawRect(if (navDark) Color(0x80262626) else Color(0x99F5F5F5))
            }
        )
    }
    return Modifier.background(if (solid) colors.container else colors.container.copy(alpha = 0.92f))
}

/** 底栏右侧搜索：透明附件，不是强调色悬浮按钮。 */
@Composable
private fun navActionBackground(backdrop: CouiBackdrop?, solid: Boolean): Modifier {
    val colors = CouiTheme.colorScheme
    if (backdrop != null) {
        return Modifier.drawCouiBackdrop(
            backdrop = backdrop,
            shape = { CircleShape },
            effects = { blur(CapsuleBlurPx) },
            onDrawSurface = {
                val navDark = colors.onSurface.luminance() > 0.5f
                drawRect(if (navDark) Color(0x80262626) else Color(0x99F5F5F5))
            }
        )
    }
    return Modifier.background(if (solid) colors.container else colors.container.copy(alpha = 0.92f))
}

/**
 * 与 `CouiTopAppBar` 同一套渐进模糊：参考半径 30px，渐隐指数 3。
 * 越靠上越模糊，下沿接近清晰。按钮放在内容槽里，不再单独铺一层均匀模糊。
 */
@Composable
internal fun CouiGradientTopBar(
    backdrop: CouiBackdrop,
    gradientColor: Color,
    dark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    TopAppBarSurface(
        modifier = modifier,
        backdrop = backdrop,
        referenceBlurRadius = with(density) { 30f.toDp() },
        gradientSpeed = 3f,
        gradientColor = gradientColor,
        dark = dark,
        content = content,
    )
}
@Composable
private fun CouiCircleButton(
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    backdrop: CouiBackdrop? = rememberCouiWindowBackdrop(),
    tint: Color? = null,
    containerColor: Color? = null,
    /** 负数表示沿用 16dp。顶栏按钮传 0：Android 14 上按钮本身不模糊。 */
    blurPx: Float = -1f,
) {
    val colors = CouiTheme.colorScheme
    val shape = CircleShape
    val dark = colors.onSurface.luminance() > 0.5f
    val glass = if (containerColor != null) {
        Modifier.background(containerColor)
    } else if (glassAllowed() && backdrop != null) {
        Modifier.drawCouiBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(if (blurPx < 0f) 16.dp.toPx() else blurPx) },
            onDrawSurface = {
                drawRect(colors.container.copy(alpha = if (dark) 0.18f else 0.52f))
            },
        )
    } else {
        Modifier.background(colors.container.copy(alpha = if (dark) 0.22f else 0.88f))
    }
    Box(
        Modifier
            .size(40.dp)
            .clip(shape)
            .then(glass)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.18f else 0.50f), Color.White.copy(alpha = 0.03f))
                ),
                shape
            )
            .pressMorph(onClick),
        contentAlignment = Alignment.Center
    ) {
        IconImg(icon, 20.dp, (tint ?: colors.onSurface).copy(alpha = if (enabled) 1f else 0.38f))
    }
}

/** 当前 Sheet 内是否有原生按钮手势；只控制父容器公开参数，不访问 COUI internal。 */
private val LocalCouiSheetAction =
    androidx.compose.runtime.staticCompositionLocalOf<((Boolean) -> Unit)?> { null }

/**
 * 一级/次级按钮只保留参数适配，渲染、凝光、轮廓、按压与拖拽全部使用
 * COUI 17.0.0 原生 Button。明确不传窗口/页面 backdrop，先走官方纯色材质，
 * 不再叠加任何自绘表面、采样层或轮廓 Shader。
 */
@Composable
internal fun CouiCapsuleButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    actionColors: CouiButtonColors? = null
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val onSheetAction = LocalCouiSheetAction.current
    DisposableEffect(onSheetAction) {
        onDispose { onSheetAction?.invoke(false) }
    }
    // 不消费任何按钮事件。按下期间仅通过 BottomSheet 的公开参数暂停父容器
    // 接管，松手/取消后恢复；官方 Button 的 Initial/Main/Final 手势全部原样收到。
    val gestureGuard = if (enabled && onSheetAction != null) {
        Modifier.pointerInput(onSheetAction) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                onSheetAction(true)
                try {
                    waitForUpOrCancellation(PointerEventPass.Initial)
                } finally {
                    onSheetAction(false)
                }
            }
        }
    } else Modifier
    val buttonColors = actionColors ?: if (primary) {
        CouiButtonDefaults.primaryColors(colors.accent)
    } else {
        CouiButtonDefaults.secondaryColors(dark)
    }
    CouiButton(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .then(gestureGuard),
        onClick = onClick,
        enabled = enabled,
        backdrop = null,
        dark = dark,
        style = if (primary) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
        themeTint = colors.accent,
        colors = buttonColors
    ) {
        // 17.0.1 起 Button(text = ...) 已弃用，改走尾随内容槽，排版仍用官方 Button 文本规格。
        CouiText(
            text = text,
            kind = CouiTextKind.Button,
            color = if (enabled) buttonColors.content else buttonColors.disabledContent
        )
    }
}

/** COUI 官方半屏 Sheet：标题栏固定、正文由面板滚动，不显示左上角返回键。 */
@Composable
private fun CouiSheet(
    title: String,
    onDismiss: () -> Unit,
    addAction: (() -> Unit)? = null,
    scrollableContent: Boolean = true,
    sheetDraggable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val visible = remember { mutableStateOf(true) }
    var actionPressed by remember { mutableStateOf(false) }
    LaunchedEffect(visible.value) {
        if (!visible.value) {
            actionPressed = false
            delay(420)
            onDismiss()
        }
    }
    CompositionLocalProvider(
        LocalCouiSheetAction provides { pressed: Boolean -> actionPressed = pressed }
    ) {
    CouiBottomSheet(
        visible = visible,
        onDismissRequest = { visible.value = false },
        sheetHeight = LocalConfiguration.current.screenHeightDp.dp * 0.62f,
        dark = dark,
        // 只动态暂停面板自身拖拽。不要在按压期间切换 nestedScrollEnabled，
        // 否则会重建内部触摸作用域并取消 Button。全页越界回弹固定关闭，
        // 从布局契约上杜绝向下拖按钮时正文整体下拉，同时保留正文正常滚动。
        draggable = sheetDraggable && !actionPressed,
        fullPageOverscroll = false,
        scrollableContent = scrollableContent,
        dismissOnClickOutside = true,
        titleContent = {
            Txt(title, size = 17.sp, weight = FontWeight.SemiBold, color = colors.onSurface, maxLines = 1)
        },
        trailingButton = if (addAction != null) {
            CouiSheetButton(
                onClick = addAction,
                icon = { IconImg(CouiIcons.Filled.Add, 22.dp, colors.onSurface) }
            )
        } else null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp)
        ) {
            content()
        }
    }
    }
}

/** 信息型主题色确认弹窗：只有确认按钮，没有取消。 */
@Composable
private fun CouiInfoDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (glassAllowed() && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else null
    com.itos.coui.dialog.Dialog(
        onDismissRequest = onConfirm,
        title = title,
        dark = dark,
        backdrop = windowBackdrop,
        material = material,
        confirmAction = CouiDialogAction(
            text = confirmText,
            onClick = onConfirm,
            style = CouiDialogActionStyle.Primary,
            colors = CouiDialogDefaults.primaryActionColors(colors.accent)
        ),
        content = {
            // 标题下方 16dp、按钮栏上方 16dp；水平 24dp 与官方弹窗正文对齐。
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 12.dp)
            ) { content() }
        },
    )
}

/** 普通确认操作统一走 COUI 原生弹窗。 */
@Composable
internal fun CouiConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "取消",
    showCancel: Boolean = true,
    destructive: Boolean = false,
    confirmEnabled: Boolean = true
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (glassAllowed() && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else null
    com.itos.coui.dialog.Dialog(
        onDismissRequest = onDismiss,
        title = title,
        dark = dark,
        backdrop = windowBackdrop,
        material = material,
        confirmAction = CouiDialogAction(
            text = confirmText,
            onClick = onConfirm,
            enabled = confirmEnabled,
            style = CouiDialogActionStyle.Primary,
            colors = CouiDialogDefaults.primaryActionColors(
                if (destructive) Color(0xFFDB382C) else colors.accent
            )
        ),
        dismissAction = if (showCancel) CouiDialogAction(text = dismissText, onClick = onDismiss) else null,
        content = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 12.dp)
            ) {
                Txt(message, size = 14.sp, color = colors.onSurfaceVariant, lineHeight = 1.6f)
            }
        },
    )
}

/** 「批准好友申请」/「回打招呼」弹窗：展示站点返回的选项和附言输入框。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoticeActionDialog(
    action: NoticeActionState,
    onConfirm: (Map<String, String>, Map<String, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (glassAllowed() && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else null
    val form = action.form
    val groups = form?.choices?.groupBy { it.name }.orEmpty()
    var selected by remember(action.entryKey, action.kind, form) {
        mutableStateOf(
            groups.mapValues { (_, list) ->
                list.firstOrNull { it.selected }?.value ?: list.firstOrNull()?.value.orEmpty()
            }
        )
    }
    var texts by remember(action.entryKey, action.kind, form) {
        mutableStateOf(form?.texts.orEmpty().associate { it.name to it.value })
    }
    val canConfirm = !action.loading && !action.sending && form != null
    com.itos.coui.dialog.Dialog(
        onDismissRequest = onDismiss,
        title = action.title,
        dark = dark,
        backdrop = windowBackdrop,
        material = material,
        confirmAction = CouiDialogAction(
            text = when {
                action.sending -> "处理中…"
                action.kind == "friend_add" -> "批准"
                action.kind == "poke_reply" -> "发送"
                else -> "确定"
            },
            onClick = { if (canConfirm) onConfirm(selected, texts) },
            enabled = canConfirm,
            style = CouiDialogActionStyle.Primary,
            colors = CouiDialogDefaults.primaryActionColors(colors.accent)
        ),
        dismissAction = CouiDialogAction(text = "取消", onClick = onDismiss),
        content = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 12.dp)
            ) {
                when {
                    action.loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MiniSpinner()
                            Spacer(Modifier.width(10.dp))
                            Txt("正在获取操作表单…", size = 14.sp, color = colors.onSurfaceVariant)
                        }
                    }
                    action.error != null -> {
                        Txt(action.error, size = 14.sp, color = Color(0xFFDB382C), lineHeight = 1.6f)
                    }
                    form != null -> {
                        val hint = if (action.kind == "friend_add") {
                            "确定批准这条好友申请吗？"
                        } else if (groups.isEmpty()) {
                            "确定回打招呼吗？"
                        } else ""
                        if (hint.isNotBlank()) {
                            Txt(hint, size = 14.sp, color = colors.onSurfaceVariant, lineHeight = 1.6f)
                        }
                        groups.forEach { (name, list) ->
                            if (hint.isNotBlank()) Spacer(Modifier.height(12.dp))
                            if (groups.size > 1 || list.size > 1) {
                                Txt("选择动作", size = 12.sp, color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    list.forEach { choice ->
                                        CouiCapsuleButton(
                                            text = choice.label.ifBlank { choice.value },
                                            onClick = { selected = selected + (name to choice.value) },
                                            primary = selected[name] == choice.value,
                                            modifier = Modifier.height(34.dp)
                                        )
                                    }
                                }
                            }
                        }
                        form.texts.filter { it.name != "formhash" }.forEach { field ->
                            Spacer(Modifier.height(12.dp))
                            UnderlinedTextField(
                                modifier = Modifier.fillMaxWidth(),
                                value = texts[field.name].orEmpty(),
                                onValueChange = { texts = texts + (field.name to it) },
                                autoFocus = false,
                                clearable = false,
                                placeholder = field.label.ifBlank { "内容" },
                                minLines = if (field.multiline) 2 else 1,
                                maxLines = 4,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
    )
}

/** 检测到新版本时的确认型弹窗：主按钮立即更新，次按钮忽略此版本。 */
@Composable
private fun UpdateConfirmDialog(
    version: String,
    notes: String,
    downloading: Boolean,
    progress: Int,
    onUpdate: () -> Unit,
    onIgnore: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (glassAllowed() && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else null
    com.itos.coui.dialog.Dialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = "发现新版本 v$version",
        dark = dark,
        backdrop = windowBackdrop,
        material = material,
        confirmAction = CouiDialogAction(
            text = if (downloading) "下载中 $progress%" else "立即更新",
            onClick = onUpdate,
            enabled = !downloading,
            style = CouiDialogActionStyle.Primary,
            colors = CouiDialogDefaults.primaryActionColors(colors.accent)
        ),
        dismissAction = CouiDialogAction(
            text = "忽略此版本",
            onClick = onIgnore,
            enabled = !downloading
        ),
        content = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 12.dp)
            ) {
                Txt(
                    "更新日志",
                    size = 13.sp,
                    weight = FontWeight.SemiBold,
                    color = colors.accent,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Txt(
                        notes.ifBlank { "暂无更新说明" },
                        size = 12.sp,
                        color = colors.onSurface,
                        lineHeight = 1.6f
                    )
                }
            }
        }
    )
}

/** 头像菜单项：文字 + COUI 图标，交给原生 Menu 统一材质与动效。 */
@Composable
private fun menuIconFor(index: Int): ImageVector? = when (index) {
    0 -> ShareVector
    1 -> BrowserVector
    2 -> RefreshVector
    3 -> CouiIcons.Filled.Setting
    4 -> CouiIcons.Filled.UserCircle
    5 -> CopyVector
    6, 7, 8 -> StarVector
    9 -> CouiIcons.Outlined.ListFilter
    10 -> CouiIcons.Outlined.Search
    11 -> CouiIcons.Filled.Favorite
    12 -> CouiIcons.Outlined.ListFilter
    else -> CouiIcons.Outlined.Setting
}

/** 供各页面的实际滚动容器直接接入：跨 HorizontalPager 时也能稳定把竖直滚动传给折叠顶栏。 */
private val LocalLargeTopBarScroll = staticCompositionLocalOf<com.itos.coui.topappbar.CouiTopAppBarScrollBehavior?> { null }

@Composable
internal fun Modifier.largeTopBarNestedScroll(): Modifier {
    val behavior = LocalLargeTopBarScroll.current ?: return this
    return nestedScroll(behavior.nestedScrollConnection)
}

private class LargeTopBarBehaviors(
    val follow: com.itos.coui.topappbar.CouiTopAppBarScrollBehavior,
    val explore: com.itos.coui.topappbar.CouiTopAppBarScrollBehavior,
    val profile: com.itos.coui.topappbar.CouiTopAppBarScrollBehavior,
)

@Composable
private fun rememberLargeTopBarBehaviors(): LargeTopBarBehaviors {
    val follow = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val explore = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val profile = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    return remember(follow, explore, profile) { LargeTopBarBehaviors(follow, explore, profile) }
}

/**
 * 大标题顶栏收起时，同步把内容视口上移相同高度，让列表贴着收起后的顶栏；
 * 在布局阶段读取折叠进度，避免滚动时每帧重组整页。
 */
private fun Modifier.largeBarContentShift(
    behavior: com.itos.coui.topappbar.CouiTopAppBarScrollBehavior
): Modifier = layout { measurable, constraints ->
    if (!constraints.hasBoundedHeight) {
        val p = measurable.measure(constraints)
        layout(p.width, p.height) { p.placeRelative(0, 0) }
    } else {
        val range = (CouiTopAppBarDefaults.expandedHeight - CouiTopAppBarDefaults.collapsedHeight).roundToPx()
        val shift = (range * behavior.state.collapsedFraction).roundToInt().coerceIn(0, range)
        val p = measurable.measure(constraints.copy(minHeight = constraints.maxHeight + shift, maxHeight = constraints.maxHeight + shift))
        layout(p.width, constraints.maxHeight) { p.placeRelative(0, -shift) }
    }
}

@Composable
private fun TopBar(
    title: String,
    loginName: String?,
    canBack: Boolean,
    dark: Boolean,
    canShare: Boolean,
    canRefresh: Boolean = false,
    onRefresh: () -> Unit = {},
    onOpenBrowser: () -> Unit = {},
    loggedIn: Boolean = false,
    avatarUrl: String?,
    avatarInert: Boolean = false,
    showAvatar: Boolean = true,
    showClearUnread: Boolean = false,
    onClearUnread: () -> Unit = {},
    showSettings: Boolean = false,
    onAvatar: () -> Unit = {},
    onBack: () -> Unit,
    onToggleDark: () -> Unit,
    onSettings: () -> Unit,
    onLogin: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit = {},
    onDump: () -> Unit,
    menuOpen: Boolean = false,
    onToggleMenu: () -> Unit = {},
    selectionMode: Boolean = false,
    onExitSelection: () -> Unit = {},
    onSelectAll: () -> Unit = {},
    selectionAllSelected: Boolean = false,
    source: PageBlur? = null,
    blur: Boolean = false,
    backdrop: CouiBackdrop? = null,
    menuAnchor: com.itos.coui.menu.CouiMenuAnchor? = null,
    showMenu: Boolean = false,
    titleContent: (@Composable () -> Unit)? = null,
    large: Boolean = false,
    fallbackBackdrop: CouiBackdrop? = null,
    largeScrollBehavior: com.itos.coui.topappbar.CouiTopAppBarScrollBehavior? = null,
    drawSurface: Boolean = true,
    titleClickable: Boolean = true,
) {
    val colors = CouiTheme.colorScheme
    // 换页动画里旧页会带着自己的 titleContent 退场，但那时参数往往已经变成 null。
    // 记下最后一次的非空值，退场才画得出原来的按钮而不是退回标题文字。
    val cachedTitleSlot = remember { androidx.compose.runtime.mutableStateOf<(@Composable () -> Unit)?>(null) }
    if (titleContent != null) cachedTitleSlot.value = titleContent

    @Composable
    fun avatarContent() {
        if (loggedIn && !avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(30.dp).clip(CircleShape)
            )
        } else if (loggedIn) {
            val initial = loginName?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
            if (!initial.isNullOrEmpty()) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Txt(initial, size = 12.sp, weight = FontWeight.Bold, color = colors.accent)
                }
            } else {
                IconImg(CouiIcons.Filled.UserCircle, 22.dp, colors.accent)
            }
        } else {
            IconImg(CouiIcons.Filled.UserCircle, 22.dp, colors.onSurface)
        }
    }

    fun openMenu() {
        if (avatarInert) return
        if (menuAnchor != null) menuAnchor.open { onToggleMenu() } else onToggleMenu()
    }

    if (large && (backdrop != null || fallbackBackdrop != null) && floatingChromeAllowed()) {
        val surfaceBackdrop = backdrop ?: fallbackBackdrop!!
        val barColors = if (drawSurface) CouiTopAppBarDefaults.colors(dark = dark)
        else CouiTopAppBarDefaults.colors(backgroundColor = Color.Transparent, dark = dark)
        Box(
            Modifier
                .fillMaxWidth()
                .zIndex(2f)
                .then(if (backdrop == null && drawSurface) Modifier.background(colors.background) else Modifier)
        ) {
            CouiLargeTopAppBar(
                backdrop = surfaceBackdrop,
                dark = dark,
                scrollBehavior = largeScrollBehavior,
                colors = barColors,
                useCouiBlur = drawSurface,
                title = {
                    androidx.compose.animation.AnimatedContent(
                        targetState = if (titleContent != null) "custom" else "text:" + title,
                        transitionSpec = {
                            androidx.compose.animation.fadeIn(
                                androidx.compose.animation.core.tween(200)
                            ) togetherWith androidx.compose.animation.fadeOut(
                                androidx.compose.animation.core.tween(140)
                            )
                        },
                        label = "large-topbar-title"
                    ) { key ->
                        if (key == "custom" && cachedTitleSlot.value != null) {
                            cachedTitleSlot.value!!.invoke()
                        } else {
                            BasicText(
                                title,
                                modifier = if (titleClickable) Modifier.clickable { onDump() } else Modifier,
                                style = LocalCouiTextStyle.current.copy(color = colors.onSurface),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    when {
                        selectionMode -> CouiTopAppBarButton(onClick = onExitSelection) {
                            IconImg(CouiIcons.Filled.Back, 20.dp, colors.onSurface)
                        }
                        canBack -> CouiTopAppBarButton(onClick = onBack) {
                            IconImg(CouiIcons.Filled.Back, 20.dp, colors.onSurface)
                        }
                    }
                },
                actions = {
                    if (selectionMode) {
                        CouiTopAppBarButton(text = true, onClick = onSelectAll) {
                            Txt(
                                if (selectionAllSelected) "取消全选" else "全选",
                                size = 13.sp,
                                weight = FontWeight.Medium,
                                color = colors.onSurface
                            )
                        }
                    } else if (showClearUnread) {
                        CouiTopAppBarButton(
                            modifier = Modifier.markSpot("mark-read-all"),
                            onClick = onClearUnread,
                        ) { IconImg(CheckVector, 20.dp, colors.onSurface) }
                    } else if (showAvatar) {
                        CouiTopAppBarButton(
                            modifier = (if (menuAnchor != null) Modifier.couiMenuAnchor(menuAnchor) else Modifier)
                                .markSpot("settings"),
                            onClick = { openMenu() },
                            enabled = !avatarInert,
                        ) { avatarContent() }
                    }
                }
            )
        }
        return
    }

    if (backdrop != null && floatingChromeAllowed()) {
        CouiTopAppBar(
            backdrop = backdrop,
            dark = dark,
            colors = if (drawSurface) CouiTopAppBarDefaults.colors(dark = dark)
            else CouiTopAppBarDefaults.colors(backgroundColor = Color.Transparent, dark = dark),
            useCouiBlur = drawSurface,
            title = {
                // 标题区（普通文字 ↔ 板块切换按钮）淡入淡出，别硬切。
                androidx.compose.animation.AnimatedContent(
                    targetState = if (titleContent != null) "custom" else "text:" + title,
                    transitionSpec = {
                        androidx.compose.animation.fadeIn(
                            androidx.compose.animation.core.tween(200)
                        ) togetherWith androidx.compose.animation.fadeOut(
                            androidx.compose.animation.core.tween(140)
                        )
                    },
                    label = "topbar-title"
                ) { key ->
                    if (key == "custom" && cachedTitleSlot.value != null) {
                        cachedTitleSlot.value!!.invoke()
                    } else {
                        Txt(
                            title,
                            size = 17.sp,
                            weight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (titleClickable) Modifier.clickable { onDump() } else Modifier
                        )
                    }
                }
            },
            navigationIcon = {
                when {
                    selectionMode -> CouiTopAppBarButton(onClick = onExitSelection) {
                        IconImg(CouiIcons.Filled.Back, 20.dp, colors.onSurface)
                    }
                    canBack -> CouiTopAppBarButton(onClick = onBack) {
                        IconImg(CouiIcons.Filled.Back, 20.dp, colors.onSurface)
                    }
                }
            },
            actions = {
                if (selectionMode) {
                    CouiTopAppBarButton(text = true, onClick = onSelectAll) {
                        Txt(
                            if (selectionAllSelected) "取消全选" else "全选",
                            size = 13.sp,
                            weight = FontWeight.Medium,
                            color = colors.onSurface
                        )
                    }
                } else if (showClearUnread) {
                    CouiTopAppBarButton(
                        modifier = Modifier.markSpot("mark-read-all"),
                        onClick = onClearUnread,
                    ) { IconImg(CheckVector, 20.dp, colors.onSurface) }
                } else if (showAvatar) {
                    CouiTopAppBarButton(
                        modifier = (if (menuAnchor != null) Modifier.couiMenuAnchor(menuAnchor) else Modifier)
                            .markSpot("settings"),
                        onClick = { openMenu() },
                        enabled = !avatarInert,
                    ) { avatarContent() }
                }
            }
        )
        return
    }

    if (backdrop != null && drawSurface) {
        // 顶栏按钮在 Android 14 上不自带模糊。这里同样只给栏面做渐进模糊。
        CouiGradientTopBar(
            backdrop = backdrop,
            gradientColor = colors.background,
            dark = dark,
            modifier = Modifier.fillMaxWidth().zIndex(2f),
        ) {
            Row(
                Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .fillMaxWidth()
                    .height(CouiTopAppBarDefaults.height)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectionMode) {
                    CouiCircleButton(CouiIcons.Filled.Back, onExitSelection, backdrop = backdrop, blurPx = 0f)
                    Spacer(Modifier.width(8.dp))
                } else if (canBack) {
                    CouiCircleButton(CouiIcons.Filled.Back, onBack, backdrop = backdrop, blurPx = 0f)
                    Spacer(Modifier.width(8.dp))
                }
                androidx.compose.animation.AnimatedContent(
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    targetState = if (titleContent != null) "custom" else "text:" + title,
                    transitionSpec = {
                        androidx.compose.animation.fadeIn(
                            androidx.compose.animation.core.tween(200)
                        ) togetherWith androidx.compose.animation.fadeOut(
                            androidx.compose.animation.core.tween(140)
                        )
                    },
                    label = "topbar-title"
                ) { key ->
                    if (key == "custom" && cachedTitleSlot.value != null) {
                        Box(Modifier.fillMaxWidth()) { cachedTitleSlot.value!!.invoke() }
                    } else {
                        Txt(
                            title,
                            modifier = Modifier.fillMaxWidth().then(if (titleClickable) Modifier.clickable { onDump() } else Modifier),
                            size = 17.sp,
                            weight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (selectionMode) {
                    CouiCircleButton(
                        if (selectionAllSelected) CouiIcons.Filled.Close else CouiIcons.Outlined.ListFilter,
                        onSelectAll,
                        backdrop = backdrop,
                        blurPx = 0f,
                    )
                } else if (showClearUnread) {
                    CouiCircleButton(
                        CheckVector,
                        onClearUnread,
                        backdrop = backdrop,
                        blurPx = 0f,
                    )
                } else if (showAvatar) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .markSpot("settings")
                            .then(if (!avatarInert) glassModifier(CircleShape) else Modifier)
                            .then(if (menuAnchor != null) Modifier.couiMenuAnchor(menuAnchor) else Modifier)
                            .pressMorph { openMenu() },
                        contentAlignment = Alignment.Center
                    ) { avatarContent() }
                }
            }
        }
        return
    }

    // 关掉磨砂时退回同样的纯色顶栏。
    val statusTop = WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
    val barH = statusTop + 56.dp
    Box(
        Modifier
            .fillMaxWidth()
            .height(barH)
            .zIndex(2f)
            .background(
                if (!drawSurface) Color.Transparent
                else colors.background.copy(alpha = if (blur) 0.84f else 0.96f)
            )
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                CouiCircleButton(CouiIcons.Filled.Back, onExitSelection, backdrop = null)
                Spacer(Modifier.width(8.dp))
            } else if (canBack) {
                CouiCircleButton(CouiIcons.Filled.Back, onBack, backdrop = null)
                Spacer(Modifier.width(8.dp))
            }
            Txt(
                title,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).then(if (titleClickable) Modifier.clickable { onDump() } else Modifier),
                size = 17.sp,
                weight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (selectionMode) {
                CouiCircleButton(
                    if (selectionAllSelected) CouiIcons.Filled.Close else CouiIcons.Outlined.ListFilter,
                    onSelectAll,
                    backdrop = null
                )
            } else if (showClearUnread) {
                CouiCircleButton(
                    CheckVector,
                    onClearUnread,
                    backdrop = null,
                )
            } else if (showAvatar) {
                Box(
                    Modifier
                        .size(40.dp)
                        .markSpot("settings")
                        .then(if (!avatarInert) glassModifier(CircleShape) else Modifier)
                        .then(if (menuAnchor != null) Modifier.couiMenuAnchor(menuAnchor) else Modifier)
                        .pressMorph { openMenu() },
                    contentAlignment = Alignment.Center
                ) { avatarContent() }
            }
        }
    }
}

/** 头像下拉菜单：直接使用 COUI 原生 Menu，材质、进出场、按压与拖动都交给组件。 */
@Composable
private fun AvatarMenu(
    visible: Boolean,
    items: List<Triple<String, Int, () -> Unit>>,
    onDismiss: () -> Unit,
    source: PageBlur? = null,
    blur: Boolean = false,
    anchor: com.itos.coui.menu.CouiMenuAnchor? = null,
    dividers: Boolean = true
) {
    val menuItems = items.mapIndexed { pos, item ->
        CouiMenuItem(
            value = item.second,
            text = item.first,
            icon = menuIconFor(item.second),
            dividerBefore = dividers && (pos == 4 || pos == 8)
        )
    }
    val onPick: (CouiMenuItem<Int>) -> Unit = { picked ->
        onDismiss()
        items.firstOrNull { it.second == picked.value }?.third?.invoke()
    }
    CouiMenu(
        expanded = visible,
        onDismissRequest = onDismiss,
        items = menuItems,
        onItemClick = onPick,
        anchor = anchor,
        offset = DpOffset(x = 0.dp, y = 8.dp),
        showSelectionCheckmark = false
    )
}

private enum class AppIcon { Share, Browser, Refresh, Setting, Login, Copy, Star, Filter }

@Composable
private fun MenuIcon(kind: AppIcon) {
    when (kind) {
        AppIcon.Setting -> IconImg(CouiIcons.Filled.Setting, 20.dp, CouiTheme.colorScheme.onSurface)
        AppIcon.Share -> IconImg(ShareVector, 20.dp, CouiTheme.colorScheme.onSurface)
        AppIcon.Browser -> IconBrowser()
        AppIcon.Refresh -> IconRefresh()
        AppIcon.Login -> IconImg(CouiIcons.Filled.UserCircle, 20.dp, CouiTheme.colorScheme.onSurface)
        AppIcon.Copy -> IconCopy()
        AppIcon.Star -> IconStar()
        AppIcon.Filter -> IconNoEntry(20.dp)
    }
}

/** 纯文本里的网址（含不带 http 前缀的裸域名）渲染成可点链接 */
private val BARE_URL = Regex(
    "(?i)(?:https?://|www\\.)[^\\s<>\"'（）()【】，。、；]+|" +
    "(?:[a-z0-9][a-z0-9_-]*\\.)+(?:com|net|org|io|me|cc|tv|cn|jp|us|uk|de|fr|ru|xyz|top|link|app|dev|gg|info|biz|kr|tw|hk|co)" +
    "(?:/[^\\s<>\"'（）()【】，。、；]*)?"
)

@Composable
private fun LinkifiedText(
    text: String,
    size: androidx.compose.ui.unit.TextUnit,
    color: androidx.compose.ui.graphics.Color,
    lineHeight: Float = 1.5f,
    onOpen: (String) -> Unit
) {
    val accent = CouiTheme.colorScheme.accent
    val links = remember(text) {
        val out = ArrayList<Pair<IntRange, String>>()
        for (m in BARE_URL.findAll(text)) {
            var raw = m.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '\'', '"')
            if (raw.length <= 4) continue
            val href = when {
                raw.startsWith("http") -> raw
                raw.startsWith("www.") -> "https://$raw"
                else -> "https://$raw"
            }
            val range = m.range.first until (m.range.first + raw.length)
            if (out.any { it.first.first < range.last && range.first < it.first.last }) continue
            out.add(range to href)
        }
        out
    }
    val annotated = remember(text, accent, links) {
        if (links.isEmpty()) AnnotatedString(text)
        else buildAnnotatedString {
            var last = 0
            for ((range, _) in links) {
                append(text.substring(last, range.first))
                withStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)) {
                    append(text.substring(range.first, range.last + 1))
                }
                last = range.last + 1
            }
            if (last < text.length) append(text.substring(last))
        }
    }
    var layout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    BasicText(
        text = annotated,
        style = TextStyle(color = color, fontSize = size, lineHeight = (size.value * lineHeight).sp),
        onTextLayout = { layout = it },
        modifier = Modifier.pointerInput(text, links) {
            if (links.isEmpty()) return@pointerInput
            detectTapGestures { pos: androidx.compose.ui.geometry.Offset ->
                val l = layout ?: return@detectTapGestures
                val offset = l.getOffsetForPosition(pos)
                links.firstOrNull { offset in it.first }?.let { onOpen(it.second) }
            }
        }
    )
}

/** 只有图标的圆形按钮（图标用 Canvas 画，COUI 图标集里没有刷新/浏览器） */
@Composable
internal fun CircleSlotBtn(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .then(glassModifier(CircleShape))
            .lightPress(onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** 与 [CouiCircleButton] 同一套玻璃圆底/描边/按压，但内容用槽位传入（如对勾图标）。 */
@Composable
internal fun CouiCircleSlotButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    backdrop: CouiBackdrop? = rememberCouiWindowBackdrop(),
    tint: Color? = null,
    containerColor: Color? = null,
    blurPx: Float = -1f,
    content: @Composable () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val shape = CircleShape
    val dark = colors.onSurface.luminance() > 0.5f
    val glass = if (containerColor != null) {
        Modifier.background(containerColor)
    } else if (glassAllowed() && backdrop != null) {
        Modifier.drawCouiBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(if (blurPx < 0f) 16.dp.toPx() else blurPx) },
            onDrawSurface = {
                drawRect(colors.container.copy(alpha = if (dark) 0.18f else 0.52f))
            },
        )
    } else {
        Modifier.background(colors.container.copy(alpha = if (dark) 0.22f else 0.88f))
    }
    Box(
        Modifier
            .size(40.dp)
            .clip(shape)
            .then(glass)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.18f else 0.50f), Color.White.copy(alpha = 0.03f))
                ),
                shape
            )
            .pressMorph(onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun IconRefresh() {
    val c = CouiTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(20.dp)) {
        val sw = 2.0.dp.toPx()
        drawArc(
            color = c,
            startAngle = -50f,
            sweepAngle = 300f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(sw, sw),
            size = androidx.compose.ui.geometry.Size(size.width - sw * 2, size.height - sw * 2),
            style = Stroke(width = sw)
        )
        // 箭头
        val tip = androidx.compose.ui.geometry.Offset(size.width * 0.80f, size.height * 0.10f)
        val p1 = androidx.compose.ui.geometry.Offset(size.width * 0.52f, size.height * 0.02f)
        val p2 = androidx.compose.ui.geometry.Offset(size.width * 0.95f, size.height * 0.06f)
        val p3 = androidx.compose.ui.geometry.Offset(size.width * 0.86f, size.height * 0.46f)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close()
        }
        drawPath(path, c)
        // 让箭头与弧线衔接
        drawLine(c, tip, androidx.compose.ui.geometry.Offset(size.width * 0.62f, size.height * 0.16f), strokeWidth = sw)
    }
}

@Composable
private fun IconBrowser() {
    val c = CouiTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(20.dp)) {
        val sw = 1.8.dp.toPx()
        // 方框（左下）
        val left = size.width * 0.08f
        val top = size.height * 0.34f
        val right = size.width * 0.62f
        val bottom = size.height * 0.94f
        drawLine(c, androidx.compose.ui.geometry.Offset(left, top), androidx.compose.ui.geometry.Offset(left, bottom), sw)
        drawLine(c, androidx.compose.ui.geometry.Offset(left, bottom), androidx.compose.ui.geometry.Offset(right, bottom), sw)
        drawLine(c, androidx.compose.ui.geometry.Offset(right, bottom), androidx.compose.ui.geometry.Offset(right, size.height * 0.66f), sw)
        drawLine(c, androidx.compose.ui.geometry.Offset(left, top), androidx.compose.ui.geometry.Offset(size.width * 0.34f, top), sw)
        // 外跳箭头
        drawLine(c, androidx.compose.ui.geometry.Offset(size.width * 0.38f, size.height * 0.62f), androidx.compose.ui.geometry.Offset(size.width * 0.94f, size.height * 0.06f), sw * 1.1f)
        drawLine(c, androidx.compose.ui.geometry.Offset(size.width * 0.66f, size.height * 0.06f), androidx.compose.ui.geometry.Offset(size.width * 0.94f, size.height * 0.06f), sw * 1.1f)
        drawLine(c, androidx.compose.ui.geometry.Offset(size.width * 0.94f, size.height * 0.06f), androidx.compose.ui.geometry.Offset(size.width * 0.94f, size.height * 0.34f), sw * 1.1f)
    }
}

/** 左上返回统一使用输入区同款半透明圆底，页面和弹窗保持同一层玻璃。 */
@Composable
internal fun CircleBtn(icon: ImageVector, onClick: () -> Unit) {
    CouiCircleButton(icon, onClick)
}

/** 选择模式右上角的「双对勾」全选按钮，尺寸/圆底与左上返回完全一致 */
@Composable
private fun SelectAllBtn(active: Boolean, onClick: () -> Unit) {
    val colors = CouiTheme.colorScheme
    Box(
        Modifier
            .size(40.dp)
            .then(glassModifier(CircleShape))
            .lightPress(onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(20.dp)) {
            val tint = if (active) colors.accent else colors.onSurfaceVariant
            val stroke = 1.7.dp.toPx()
            fun tick(x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x0 * size.width, y0 * size.height)
                    lineTo(x1 * size.width, y1 * size.height)
                    lineTo(x2 * size.width, y2 * size.height)
                }
                drawPath(p, color = tint, style = Stroke(width = stroke))
            }
            tick(0.04f, 0.56f, 0.24f, 0.76f, 0.52f, 0.34f)
            tick(0.36f, 0.56f, 0.56f, 0.76f, 0.96f, 0.22f)
        }
    }
}

/**
 * 窗口统一标题栏：左上角返回箭头 + 标题。
 * 规范：任何窗口的「返回 / 关闭」都放左上角，不再用右上角叉或底部「关闭」。
 */
@Composable
private fun DialogHead(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = CouiTheme.colorScheme
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CircleBtn(CouiIcons.Filled.Back, onBack)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Txt(title, size = 17.sp, weight = FontWeight.Bold, color = colors.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Txt(subtitle, size = 12.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

/** 底部非模态提示：每个任务一行，可左右滑走。成功的一行 500 毫秒后收起，横幅高度跟着缩短；失败的留下。 */
@Composable
private fun DailyTaskBanner(
    rewards: List<DailyMessage>,
    lift: Dp,
    blur: PageBlur?,
    blurEnabled: Boolean,
    onClose: () -> Unit,
    onOpen: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val hidden = remember { mutableStateListOf<String>() }
    val scheduled = remember { mutableSetOf<String>() }
    SideEffect {
        for (line in rewards) {
            if (line.phase != DailyPhase.Success || line.id.isEmpty() || line.id in scheduled) continue
            scheduled.add(line.id)
            scope.launch {
                delay(500)
                if (line.id !in hidden) hidden.add(line.id)
            }
        }
    }
    val allHidden = rewards.isNotEmpty() && rewards.all { it.id.isNotEmpty() && it.id in hidden }
    LaunchedEffect(allHidden) {
        if (!allHidden) return@LaunchedEffect
        delay(220)
        onClose()
    }
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, bottom = lift)
            .graphicsLayer {
                translationX = offset.value
                alpha = (1f - kotlin.math.abs(offset.value) / 420f).coerceIn(0.15f, 1f)
            }
            .pointerInput(onClose) {
                val threshold = 72.dp.toPx()
                detectHorizontalDragGestures(
                    onDragCancel = {
                        scope.launch { offset.animateTo(0f, tween(180)) }
                    },
                    onDragEnd = {
                        val x = offset.value
                        scope.launch {
                            if (kotlin.math.abs(x) >= threshold) {
                                offset.animateTo(if (x >= 0f) 980f else -980f, tween(160))
                                onClose()
                            } else {
                                offset.animateTo(0f, tween(180))
                            }
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch { offset.snapTo(offset.value + dragAmount) }
                    }
                )
            }
            .clip(shape)
            .frost(
                blur,
                blurEnabled,
                radius = 30f,
                tint = colors.container.copy(alpha = 0.66f),
                fallback = colors.container
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.03f))
                ),
                shape
            )
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {}
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        rewards.forEach { line ->
            AnimatedVisibility(
                visible = line.id.isEmpty() || line.id !in hidden,
                // 向底部收起：横幅本身贴在屏幕底部，底边保持不动，高度从上方减掉。
                exit = shrinkVertically(tween(220), shrinkTowards = Alignment.Bottom) + fadeOut(tween(160))
            ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DailyPhaseMark(line.phase)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Txt(
                        line.text,
                        size = 13.sp,
                        color = if (line.phase == DailyPhase.Failed) Color(0xFFE25C4A) else colors.onSurface,
                        lineHeight = 1.45f
                    )
                    val actionText = line.actionText
                    val actionUrl = line.actionUrl
                    if (!actionText.isNullOrBlank() && !actionUrl.isNullOrBlank()) {
                        Txt(
                            actionText,
                            size = 12.sp,
                            weight = FontWeight.SemiBold,
                            color = colors.accent,
                            decoration = TextDecoration.Underline,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpen(actionUrl) }
                                .padding(vertical = 1.dp)
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun DailyPhaseMark(phase: DailyPhase) {
    val colors = CouiTheme.colorScheme
    Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) {
        when (phase) {
            DailyPhase.Running -> MiniSpinner(14.dp, colors.accent)
            DailyPhase.Success -> DailyMarkCheck(colors.accent)
            DailyPhase.Failed -> DailyMarkCross(Color(0xFFE25C4A))
            DailyPhase.Info -> Canvas(Modifier.size(14.dp)) {
                drawCircle(color = colors.accent, radius = size.minDimension * 0.22f)
            }
        }
    }
}

@Composable
private fun DailyMarkCheck(color: Color) {
    Canvas(Modifier.size(14.dp)) {
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.12f, size.height * 0.52f)
            lineTo(size.width * 0.40f, size.height * 0.80f)
            lineTo(size.width * 0.88f, size.height * 0.22f)
        }
        drawPath(p, color = color, style = Stroke(width = 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

@Composable
private fun DailyMarkCross(color: Color) {
    Canvas(Modifier.size(14.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.22f, size.height * 0.22f), Offset(size.width * 0.78f, size.height * 0.78f), strokeWidth = stroke.width, cap = stroke.cap)
        drawLine(color, Offset(size.width * 0.78f, size.height * 0.22f), Offset(size.width * 0.22f, size.height * 0.78f), strokeWidth = stroke.width, cap = stroke.cap)
    }
}

/** COUI alpha11 未暴露 Popup 图标，按 coui_pop_up_next 的原始几何复刻上下双箭头 */
@Composable
internal fun IconPopup(tint: Color) {
    Canvas(Modifier.size(width = 14.dp, height = 24.dp)) {
        val sw = 1.4.dp.toPx()
        val x = size.width / 14f
        val y = size.height / 24f
        fun chevron(up: Boolean) {
            val path = androidx.compose.ui.graphics.Path().apply {
                if (up) {
                    moveTo(4.199f * x, 10f * y)
                    lineTo(8.328f * x, 5.413f * y)
                    lineTo(9.071f * x, 5.413f * y)
                    lineTo(13.199f * x, 10f * y)
                } else {
                    moveTo(13.199f * x, 14f * y)
                    lineTo(9.071f * x, 18.587f * y)
                    lineTo(8.328f * x, 18.587f * y)
                    lineTo(4.199f * x, 14f * y)
                }
            }
            drawPath(path, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
        chevron(up = true)
        chevron(up = false)
    }
}

/** 设置菜单状态放在独立宿主里，避免打开菜单时让整个 AppUi 和设置页重组 */
private class SettingsMenuHost {
    var state by mutableStateOf<SettingsMenuState?>(null)
}

/** 设置页选择行：当前值 + COUI 上下双箭头，点整行弹出磨砂选择菜单 */
private data class SettingsMenuState(
    val key: String,
    val anchor: androidx.compose.ui.geometry.Rect,
    val options: List<String>,
    val selected: Int,
    val onPick: (Int) -> Unit,
    /** 字体大小菜单用：每项按对应的全局字号倍率渲染，其余菜单为 null */
    val labelScales: List<Float>? = null,
    /** 原生 Menu 的触点锚点；字体菜单沿用按行自绘，不要求锚点 */
    val couiAnchor: com.itos.coui.menu.CouiMenuAnchor? = null
)

@Composable
private fun SettingsChoiceRow(
    title: String,
    value: String,
    open: Boolean,
    desc: String? = null,
    icon: (@Composable () -> Unit)? = null,
    edgeTop: Boolean = false,
    edgeBottom: Boolean = false,
    onOpen: (androidx.compose.ui.geometry.Rect, com.itos.coui.menu.CouiMenuAnchor) -> Unit
) {
    val colors = CouiPageDefaults.themeColors()
    val menuAnchor = rememberCouiMenuAnchor()
    var bounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val extra = 2.dp
    CouiItem(
        modifier = Modifier
            .defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + if (edgeTop || edgeBottom) extra else 0.dp)
            .couiMenuAnchor(menuAnchor)
            .onGloballyPositioned { bounds = it.boundsInRoot() },
        icon = icon,
        contentPadding = PaddingValues(
            start = CouiPageDefaults.rowPadding,
            top = CouiPageDefaults.contentPadding + if (edgeTop) extra else 0.dp,
            end = CouiPageDefaults.rowPadding,
            bottom = CouiPageDefaults.contentPadding + if (edgeBottom) extra else 0.dp
        ),
        onClick = {
            menuAnchor.open {
                if (bounds != androidx.compose.ui.geometry.Rect.Zero) onOpen(bounds, menuAnchor)
            }
        },
        title = { CouiText(text = title, kind = CouiTextKind.ItemTitle, color = colors.title) },
        summary = desc?.takeIf { it.isNotBlank() }?.let { text ->
            { CouiText(text = text, kind = CouiTextKind.ItemSummary, color = colors.summary) }
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CouiText(
                    text = value,
                    kind = CouiTextKind.ItemValue,
                    color = colors.summary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 162.dp).padding(start = 16.dp)
                )
                Spacer(Modifier.width(2.dp))
                IconPopup(if (open) colors.accent else colors.summary.copy(alpha = 0.42f))
            }
        }
    )
}

@Composable
private fun SettingsChoiceMenu(
    state: SettingsMenuState,
    dragState: PressDragState,
    source: PageBlur?,
    blur: Boolean
) {
    val colors = CouiTheme.colorScheme
    val density = LocalDensity.current
    val pressColor = if (colors.onSurface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.12f)
    } else {
        colors.onSurface.copy(alpha = 0.13f)
    }
    val shape = RoundedCornerShape(30.dp)
    Column(
        Modifier
            .width(216.dp)
            .onGloballyPositioned {
                val pos = it.positionInRoot()
                dragState.panel = androidx.compose.ui.geometry.Rect(
                    pos, androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())
                )
            }
            .shadow(24.dp, shape, clip = false)
            .clip(shape)
            .frost(
                source,
                blur && source != null,
                radius = 30f,
                tint = colors.container.copy(alpha = 0.66f),
                fallback = colors.container,
                tileMode = TileMode.Clamp
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.03f))
                ),
                shape
            )
            .drawBehind {
                if (dragState.inside && dragState.hover >= 0 && dragState.pointerY > 0f) {
                    val padX = 6.dp.toPx()
                    // 直接点按时高亮直接落在手指所在行，不做从上一项平移过来的动画
                    val top = (dragState.pointerY - dragState.panel.top - 23.dp.toPx())
                        .coerceIn(6.dp.toPx(), size.height - 52.dp.toPx())
                    drawRoundRect(
                        color = pressColor,
                        topLeft = androidx.compose.ui.geometry.Offset(padX, top),
                        size = androidx.compose.ui.geometry.Size(size.width - padX * 2f, 46.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx())
                    )
                }
            }
            .padding(vertical = 6.dp)
    ) {
        state.options.forEachIndexed { i, label ->
            val selected = i == state.selected
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 0.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (selected) colors.accent.copy(alpha = 0.13f) else Color.Transparent)
                    .pressDragTarget(dragState, i)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val labelScale = state.labelScales?.getOrNull(i)
                Txt(
                    label,
                    size = if (labelScale != null) {
                        // 目标字号按 dp 换算成 sp，抵消当前全局 fontScale，保证预览就是最终大小
                        with(density) { (14.dp * labelScale).toSp() }
                    } else {
                        14.sp
                    },
                    weight = if (selected) FontWeight.SemiBold else null,
                    color = if (selected) colors.accent else colors.onSurface
                )
            }
        }
    }
}

/**
 * 设置页选择菜单的根层宿主。
 * 菜单必须放在页面 capturePageBlur 录制层之外，否则采样正在录制的图层会自引用。
 */
@Composable
private fun SettingsMenuOverlay(
    host: SettingsMenuHost,
    source: PageBlur?,
    blur: Boolean
) {
    val state = host.state
    androidx.activity.compose.BackHandler(enabled = state != null) { host.state = null }
    // 关闭时保留最后一份状态，让退出动画有内容可画
    var lastState by remember { mutableStateOf<SettingsMenuState?>(null) }
    LaunchedEffect(state) { if (state != null) lastState = state }
    val st = state ?: lastState
    val visible = state != null
    val current = rememberUpdatedState(st)
    // 所有设置项统一走 COUI 原生 Menu；字体大小不再用自绘菜单，
    // 原生 Menu 不支持逐项字号，就在选项左侧显示 Aa 矢量图标。
    if (st != null && st.couiAnchor != null) {
        val items = st.options.mapIndexed { idx, label ->
            CouiMenuItem(
                value = idx,
                text = label,
                icon = st.labelScales?.getOrNull(idx)?.let { scale -> aaVector(scale) },
                selected = idx == st.selected
            )
        }
        CouiMenu(
            expanded = visible,
            onDismissRequest = { host.state = null },
            items = items,
            onItemClick = { picked ->
                host.state = null
                st.onPick(picked.value)
            },
            anchor = st.couiAnchor,
            offset = DpOffset(x = 0.dp, y = 8.dp),
            showSelectionCheckmark = false
        )
        return
    }
    val dragState = remember { PressDragState() }
    dragState.onCommit = { idx ->
        current.value?.onPick(idx)
        host.state = null
    }
    val scheme = CouiTheme.colorScheme
    val pressColor = if (scheme.onSurface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.12f)
    } else {
        scheme.onSurface.copy(alpha = 0.13f)
    }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
            .zIndex(40f)
    ) {
      if (st != null) {
        val density = LocalDensity.current
        val gap = with(density) { 8.dp.roundToPx() }
        val menuWidth = with(density) { 216.dp.roundToPx() }
        val menuHeight = with(density) { (st.options.size * 46 + 12).dp.roundToPx() }
        val maxX = (rootSize.width - menuWidth - gap).coerceAtLeast(gap).toFloat()
        val x = (st.anchor.right - menuWidth).coerceIn(gap.toFloat(), maxX)
        val below = st.anchor.bottom + gap
        val maxY = rootSize.height.toFloat() - menuHeight - gap
        val y = if (below + menuHeight <= maxY) {
            below
        } else {
            (st.anchor.top - menuHeight - gap).coerceAtLeast(gap.toFloat())
        }
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            // 和头像菜单一致：近乎透明的全屏遮罩，点空白收起，不额外压暗
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.001f))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { host.state = null }
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(
                tween(220),
                initialScale = 0.90f,
                transformOrigin = TransformOrigin(1f, 0f)
            ),
            exit = fadeOut(tween(130)) + scaleOut(
                tween(130),
                targetScale = 0.94f,
                transformOrigin = TransformOrigin(1f, 0f)
            ),
            modifier = Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }
        ) {
            SettingsChoiceMenu(st, dragState, source, blur)
        }
        // 手指拖出菜单后：高亮不再受菜单圆角裁剪，继续跟随手指 Y 移动
        if (!dragState.inside && dragState.hover >= 0 && dragState.pointerY > 0f &&
            dragState.panel != androidx.compose.ui.geometry.Rect.Zero
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val padX = 6.dp.toPx()
                        val localTop = (dragState.pointerY - dragState.panel.top - 23.dp.toPx())
                            .coerceIn(6.dp.toPx(), dragState.panel.height - 52.dp.toPx())
                        drawRoundRect(
                            color = pressColor,
                            topLeft = androidx.compose.ui.geometry.Offset(
                                dragState.panel.left + padX, dragState.panel.top + localTop
                            ),
                            size = androidx.compose.ui.geometry.Size(
                                dragState.panel.width - padX * 2f, 46.dp.toPx()
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx())
                        )
                    }
            )
        }
      }
    }
}

@Composable
internal fun Pill(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
    tonal: Boolean = false,
    fillWidth: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    CouiCapsuleButton(
        text = text,
        onClick = onClick,
        primary = primary,
        enabled = enabled,
        modifier = modifier,
        fillWidth = fillWidth
    )
}

@Composable
private fun ErrorView(
    message: String,
    onRetry: () -> Unit,
    onDump: () -> Unit,
    onLogin: () -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenSite: (() -> Unit)? = null,
    onOpenAccounts: (() -> Unit)? = null,
    onOpenBrowser: (() -> Unit)? = null,
    onPayBoard: (() -> Unit)? = null
) {
    val colors = CouiTheme.colorScheme
    val isPayError = message.contains("支付") || message.contains("金币")
    val isPermError = !isPayError && (message.contains("阅读权限") || message.contains("用户组") ||
        message.contains("没有权限") || message.contains("无权"))
    val isMissingError = message.contains("已被删除") || message.contains("正在审核") ||
        message.contains("主题不存在")
    val heading = when {
        isPayError -> "需要支付后才能查看"
        isPermError -> "阅读权限不足"
        isMissingError -> "帖子无法查看"
        message.contains("只能搜索一次") -> "搜索太频繁"
        else -> "加载不出来"
    }
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Txt(heading, size = 18.sp, weight = FontWeight.Bold, color = colors.onSurface)
        Spacer(Modifier.height(8.dp))
        Txt(message, size = 13.sp, color = colors.onSurfaceVariant, align = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        when {
            isPayError -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onPayBoard != null) {
                        Pill("确认支付", onPayBoard, primary = true)
                    }
                    if (onBack != null) {
                        Pill("返回上一页", onBack, primary = onPayBoard == null)
                    }
                }
            }
            isPermError -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onBack != null) {
                        Pill("返回上一页", onBack, primary = true)
                    }
                    if (onOpenSite != null) {
                        Pill("去原站升级", onOpenSite, primary = onBack == null)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onOpenAccounts != null) {
                        Pill("切换账号", onOpenAccounts, primary = false)
                    }
                    Pill("重试", onRetry, primary = false)
                }
                Spacer(Modifier.height(14.dp))
                val hint = if (message.contains("锁帖") || message.contains("隐藏")) {
                    "该帖已被锁帖或隐藏，当前账号无法查看。"
                } else {
                    "当前账号阅读权限不足，可升级用户组或切换更高权限账号。"
                }
                Txt(
                    hint,
                    size = 12.sp,
                    color = colors.onSurfaceVariant,
                    align = TextAlign.Center
                )
            }
            isMissingError -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onBack != null) {
                        Pill("返回上一页", onBack, primary = true)
                    }
                    if (onOpenBrowser != null) {
                        Pill("在浏览器打开", onOpenBrowser, primary = onBack == null)
                    }
                    Pill("重试", onRetry, primary = false)
                }
            }
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("重试", onRetry, primary = true)
                    Pill("登录", onLogin, primary = false)
                }
                Spacer(Modifier.height(10.dp))
                Pill("导出页面(排查用)", onDump, primary = false)
                Spacer(Modifier.height(14.dp))
                Txt(
                    "如果页面提示未登录，点上面的「登录」重新登一次，再点重试。",
                    size = 12.sp,
                    color = colors.onSurfaceVariant,
                    align = TextAlign.Center
                )
            }
        }
    }
}

internal val LocalBarInset = compositionLocalOf { 0.dp }

/** 发现页 / 我的页自己画加长顶栏模糊时，关掉 ScenePage 顶栏自己的那一层，避免叠两次。 */
internal val LocalOverlayChrome = compositionLocalOf<androidx.compose.runtime.MutableState<Boolean>?> { null }

/** 弹窗面板、输入区共用的当前页模糊源；页面切换时由根布局更新。 */
private val LocalDialogBlur = compositionLocalOf<PageBlur?> { null }
internal val LocalDialogBlurEnabled = compositionLocalOf { true }

/**
 * 一页自己的模糊源。页面之间不能共用，否则后打开的页会画出上一页。
 * 正文仍直接绘制；这里只多录一份，顶栏、底栏和菜单从这份里采样。
 */
internal class PageBlur(val layer: GraphicsLayer) {
    var coordinates: LayoutCoordinates? = null
    var ready: Boolean = false
    var recording: Boolean = false
    private val watchers = ArrayList<() -> Unit>()

    fun watch(block: () -> Unit): () -> Unit {
        watchers.add(block)
        return {
            watchers.remove(block)
        }
    }

    fun kick() {
        val snapshot = watchers.toList()
        for (block in snapshot) block()
    }
}

@Composable
internal fun rememberPageBlur(): PageBlur {
    val layer = rememberGraphicsLayer()
    return remember(layer) { PageBlur(layer) }
}

internal fun Modifier.capturePageBlur(source: PageBlur): Modifier = this.then(CaptureBlurElement(source))

private fun Modifier.frost(
    source: PageBlur?,
    enabled: Boolean,
    radius: Float,
    tint: Color,
    fallback: Color,
    tileMode: TileMode = TileMode.Clamp
): Modifier {
    if (!enabled || source == null) return background(fallback)
    return this.then(BlurPlateElement(source, radius, tileMode, tint, fallback))
}

private data class CaptureBlurElement(val source: PageBlur) : ModifierNodeElement<CaptureBlurNode>() {
    override fun create() = CaptureBlurNode(source)
    override fun update(node: CaptureBlurNode) {
        node.source = source
    }
    override fun InspectorInfo.inspectableProperties() {
        name = "capturePageBlur"
    }
}

private class CaptureBlurNode(var source: PageBlur) : Modifier.Node(), DrawModifierNode,
    GlobalPositionAwareModifierNode, ViewTreeObserver.OnPreDrawListener {
    private var observer: ViewTreeObserver? = null

    override fun onAttach() {
        observer = requireView().viewTreeObserver.also { it.addOnPreDrawListener(this) }
    }

    override fun onDetach() {
        val current = observer?.takeIf { it.isAlive } ?: requireView().viewTreeObserver
        current.removeOnPreDrawListener(this)
        observer = null
        source.coordinates = null
        source.ready = false
    }

    override fun onPreDraw(): Boolean {
        invalidateDraw()
        source.kick()
        return true
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        source.coordinates = coordinates
    }

    override fun ContentDrawScope.draw() {
        if (size.width <= 1f || size.height <= 1f) {
            drawContent()
            return
        }
        // 录制时当前画布被临时换到图层上，返回后已恢复，再画一次才是屏幕上的正文。
        if (source.recording) {
            drawContent()
            return
        }
        source.recording = true
        try {
            source.layer.record { this@draw.drawContent() }
        } finally {
            source.recording = false
        }
        source.ready = true
        drawContent()
    }
}

private data class BlurPlateElement(
    val source: PageBlur,
    val radius: Float,
    val tileMode: TileMode,
    val tint: Color,
    val fallback: Color
) : ModifierNodeElement<BlurPlateNode>() {
    override fun create() = BlurPlateNode(source, radius, tileMode, tint, fallback)
    override fun update(node: BlurPlateNode) {
        node.updateSource(source)
        node.radius = radius
        node.tileMode = tileMode
        node.tint = tint
        node.fallback = fallback
    }
    override fun InspectorInfo.inspectableProperties() {
        name = "frost"
    }
}

private class BlurPlateNode(
    var source: PageBlur,
    var radius: Float,
    var tileMode: TileMode,
    var tint: Color,
    var fallback: Color
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var plate: GraphicsLayer? = null
    private var here: LayoutCoordinates? = null
    private var unwatch: (() -> Unit)? = null
    private val matrix = Matrix()

    override fun onAttach() {
        plate = requireGraphicsContext().createGraphicsLayer().also { it.clip = false }
        unwatch = source.watch { invalidateDraw() }
    }

    override fun onDetach() {
        unwatch?.invoke()
        unwatch = null
        plate?.let { runCatching { requireGraphicsContext().releaseGraphicsLayer(it) } }
        plate = null
    }

    fun updateSource(next: PageBlur) {
        if (next === source) return
        unwatch?.invoke()
        source = next
        if (isAttached) unwatch = source.watch { invalidateDraw() }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        here = coordinates
    }

    override fun ContentDrawScope.draw() {
        val srcLayer = source.layer
        val src = source.coordinates
        val dst = here
        val target = plate
        if (source.recording || !source.ready || src == null || dst == null || target == null ||
            !src.isAttached || !dst.isAttached
        ) {
            drawRect(fallback)
            drawContent()
            return
        }
        val width = src.size.width.toFloat()
        val height = src.size.height.toFloat()
        if (width <= 1f || height <= 1f) {
            drawRect(fallback)
            drawContent()
            return
        }
        val origin = dst.screenToLocal(src.localToScreen(androidx.compose.ui.geometry.Offset.Zero))
        val right = dst.screenToLocal(src.localToScreen(androidx.compose.ui.geometry.Offset(width, 0f)))
        val bottom = dst.screenToLocal(src.localToScreen(androidx.compose.ui.geometry.Offset(0f, height)))
        if (!origin.x.isFinite() || !origin.y.isFinite() ||
            !right.x.isFinite() || !right.y.isFinite() ||
            !bottom.x.isFinite() || !bottom.y.isFinite()
        ) {
            drawRect(fallback)
            drawContent()
            return
        }
        val xAxis = (right - origin) / width
        val yAxis = (bottom - origin) / height
        matrix.reset()
        matrix[0, 0] = xAxis.x
        matrix[0, 1] = xAxis.y
        matrix[1, 0] = yAxis.x
        matrix[1, 1] = yAxis.y
        matrix[3, 0] = origin.x
        matrix[3, 1] = origin.y
        val padding = ceil(radius).toInt().coerceAtLeast(0)
        target.topLeft = IntOffset(-padding, -padding)
        target.renderEffect = BlurEffect(radius, radius, tileMode)
        val recordSize = IntSize(size.width.toInt() + padding * 2, size.height.toInt() + padding * 2)
        target.record(recordSize) {
            translate(padding.toFloat(), padding.toFloat()) {
                withTransform({ transform(matrix) }) { drawLayer(srcLayer) }
            }
        }
        drawLayer(target)
        drawRect(tint)
        drawContent()
    }
}

internal object BarOverlay {
    var inset: androidx.compose.ui.unit.Dp by mutableStateOf(0.dp)
}

private val LocalThreadHint = compositionLocalOf<(String) -> String?> { { null } }
private val LocalImageLongPress = staticCompositionLocalOf<(String) -> Unit> { { ImageActionUi.open(it) } }

private object ImageActionUi {
    var url by mutableStateOf<String?>(null)
    fun open(value: String) { url = value }
    fun close() { url = null }
}

@Composable
private fun ImageActionOverlay() {
    val url = ImageActionUi.url ?: return
    val ctx = LocalContext.current
    ImageActionDialog(
        onShare = {
            ImageActionUi.close()
            ImageActions.share(ctx, url) { err ->
                if (!err.isNullOrBlank()) {
                    android.widget.Toast.makeText(ctx, err, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        },
        onSave = {
            ImageActionUi.close()
            android.widget.Toast.makeText(ctx, "正在保存图片…", android.widget.Toast.LENGTH_SHORT).show()
            ImageActions.save(ctx, url) { msg ->
                android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        },
        onDismiss = { ImageActionUi.close() }
    )
}

private fun imageActionKey(url: Any): String? = when (url) {
    is String -> url.takeIf { it.isNotBlank() }
    is File -> Uri.fromFile(url).toString()
    else -> null
}

@Composable
private fun ThreadGateHint(tid: String) {
    val hint = LocalThreadHint.current(tid)?.takeIf { it.isNotBlank() } ?: return
    val colors = CouiTheme.colorScheme
    Spacer(Modifier.height(8.dp))
    Txt(hint, size = 12.sp, color = colors.onSurfaceVariant, lineHeight = 1.4f)
}

/**
 * 已读压暗。不用整卡透明度，否则模糊层采样到半透明像素，底下清晰卡片会透出来。
 * 盖一层页面底色，浅色模式洗淡、深色模式压暗，合成结果保持不透明。
 */
@Composable
private fun BoxScope.ReadDimScrim() {
    val colors = CouiTheme.colorScheme
    Box(
        Modifier
            .matchParentSize()
            .background(colors.background.copy(alpha = 0.52f))
    )
}

@Composable
internal fun CardBox(
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    read: Boolean = false,
    boundsKey: String? = null,
    content: @Composable () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // 整卡等比缩放：背景和内容一起缩，不做横竖分别拉伸（那会把文字和图片拉变形）
    val scale by animateFloatAsState(if (pressed) 0.975f else 1f, tween(160))
    var touch by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Unspecified) }
    val gl = rememberGraphicsLayer()
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .markSpot(boundsKey)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawWithContent {
                if (pressed) {
                    gl.record { this@drawWithContent.drawContent() }
                    drawLayer(gl)
                } else {
                    drawContent()
                }
            }

            .clip(shape)
            .background(if (pressed) colors.card else colors.container)
            .pointerInput(Unit) {
                // 这里只读位置给柔光用，不消费事件；选择模式切换时这层指针协程会被取消，
                // 必须让 CancellationException 正常向上抛，吞掉它会让 Compose 指针节点停留在坏状态。
                try {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        touch = down.position
                        while (true) {
                            val e = awaitPointerEvent()
                            val ch = e.changes.firstOrNull { it.id == down.id } ?: break
                            touch = ch.position
                            if (!ch.pressed) break
                        }
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // 单次手势异常不影响卡片本身
                }
            }
            .then(
                if (onClick != null || onLongClick != null) Modifier.combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = { onClick?.invoke() },
                    onLongClick = onLongClick
                ) else Modifier
            )
    ) {
        // 跟随手指的柔光：只在卡片内部画，不参与布局
        if (pressed && touch != androidx.compose.ui.geometry.Offset.Unspecified) {
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(colors.accent.copy(alpha = 0.16f), Color.Transparent),
                                center = touch,
                                radius = size.maxDimension * 0.85f
                            ),
                            radius = size.maxDimension * 0.85f,
                            center = touch
                        )
                    }
            )
        }
        Box(Modifier.padding(14.dp)) { content() }
        if (read && !pressed) ReadDimScrim()
    }
}

/** 选择模式的底栏删除按钮直接用 COUI 导航胶囊；颜色在可点时转红，禁用时保持中性半透明。 */
@Composable
private fun CouiDeleteCapsule(
    text: String,
    enabled: Boolean,
    backdrop: CouiBackdrop?,
    onClick: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val red = if (dark) Color(0xFFFF453A) else Color(0xFFD70015)
    val content = if (enabled) red else colors.onSurface.copy(alpha = 0.42f)
    if (backdrop != null && floatingChromeAllowed()) {
        Box(
            Modifier
                .fillMaxWidth()
                // 单条 NavigationBar 的已选项不会再次回调。这里只在 Final 阶段旁路观察，
                // 不盖透明点击层，官方胶囊的凝光、按压形变和拖动位移都能正常播放。
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                        val centerX = size.width / 2f
                        val half = 47.dp.toPx()
                        if (down.position.x < centerX - half || down.position.x > centerX + half) {
                            return@awaitEachGesture
                        }
                        var moved = false
                        var released = false
                        var last = down.position
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if ((change.position - last).getDistance() > 8.dp.toPx()) moved = true
                            last = change.position
                            if (!change.pressed) {
                                released = true
                                break
                            }
                        }
                        if (released && !moved) onClick()
                    }
                }
        ) {
            CouiNavigationBar(
                modifier = Modifier.fillMaxWidth(),
                backdrop = backdrop,
                items = listOf(CouiNavigationItem(text, TrashVector, TrashVector)),
                selectedIndex = 0,
                selectedColor = content,
                unselectedColor = content,
                themeTint = if (enabled) red.copy(alpha = 0.22f) else Color.Transparent,
                onSelection = {}
            )
        }
    } else {
        val shape = RoundedCornerShape(28.dp)
        val glass = if (BackdropSupportsChip(backdrop)) {
            Modifier.drawCouiBackdrop(
                backdrop = backdrop!!,
                shape = { shape },
                effects = { blur(CapsuleBlurPx) },
                onDrawSurface = {
                    drawRect(if (enabled) red.copy(alpha = 0.78f) else colors.onSurface.copy(alpha = 0.10f))
                }
            )
        } else {
            // 经典纯色没有可采样背景，直接用不透明底色，避免胶囊透出页面纹理。
            Modifier.background(if (enabled) red else colors.container)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(shape)
                .then(glass)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconTrash(tint = if (enabled) Color.White else colors.onSurface.copy(alpha = 0.52f))
            Spacer(Modifier.height(2.dp))
            Txt(
                text,
                size = 10.sp,
                weight = FontWeight.Medium,
                color = if (enabled) Color.White else colors.onSurface.copy(alpha = 0.52f)
            )
        }
    }
}

// ---------------- 版块页：分类 + 主题列表 ----------------
@Composable
private fun HistoryNoteCard(text: String) {
    val colors = CouiTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.container)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Txt(text, size = 12.sp, color = colors.onSurfaceVariant, lineHeight = 1.5f)
    }
}

@Composable
private fun HistoryView(
    history: List<HistoryStore.Entry>,
    listState: LazyListState,
    onOpen: (String, String) -> Unit,
    onClear: () -> Unit,
    onSelectionCount: (Int) -> Unit = {},
    onDeleteSelected: (List<Long>) -> Unit = {},
    onSelectionMode: (Boolean) -> Unit = {},
    exitSignal: Int = 0,
    selectAllSignal: Int = 0,
    clearSelectionSignal: Int = 0,
    backdrop: com.itos.coui.backdrop.CouiBackdrop? = null,
    blur: Boolean = false,
    blocked: List<String> = emptyList(),
    watch: List<String> = emptyList(),
    applyBlocked: Boolean = true,
    emptyText: String = "还没有浏览记录",
    deleteText: String = "删除",
    markBounds: Boolean = true,
    topInset: Dp = LocalBarInset.current,
    bottomPad: Dp = 110.dp,
    active: Boolean = true,
    showCount: Boolean = true,
    headerNote: String? = null,
    onImage: (String) -> Unit = {},
    onThumbNeeded: (ThreadItem) -> Unit = {},
) {
    val colors = CouiTheme.colorScheme
    val shown = if (applyBlocked) history.filter { e -> !ContentPrefs.hit(e.title, blocked) } else history
    // 收藏/浏览记录里原本没有预览图的帖子也要自动补首图；补图在后台完成后用 ThumbStore 回调刷新。
    var thumbRev by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val listener: () -> Unit = { thumbRev++ }
        ThumbStore.addListener(listener)
        onDispose { ThumbStore.removeListener(listener) }
    }
    // 选择模式：长按进入，点按切换选中；顶栏显示已选数量
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    LaunchedEffect(selecting, selected.size) {
        onSelectionCount(if (selecting) selected.size else 0)
        onSelectionMode(selecting)
    }
    LaunchedEffect(exitSignal) {
        if (exitSignal > 0) {
            selecting = false
            selected = emptySet()
        }
    }
    // 嵌入「我」页 ChipTab 时，离开收藏/浏览记录分页就退出该列表的多选态，
    // 避免切到主题/日志后顶栏还停留在“已选择 N 项”。
    LaunchedEffect(active) {
        if (!active) {
            selecting = false
            selected = emptySet()
        }
    }
    var seenSelectAll by remember { androidx.compose.runtime.mutableIntStateOf(selectAllSignal) }
    LaunchedEffect(selectAllSignal) {
        if (selectAllSignal != seenSelectAll) {
            seenSelectAll = selectAllSignal
            if (selecting) {
                val all = shown.map { it.tid }.toSet()
                // 全选按钮是切换：已经全选就取消，否则补成全选
                selected = if (all.isNotEmpty() && selected.size >= all.size) emptySet() else all
            }
        }
    }
    var seenClearSelection by remember { androidx.compose.runtime.mutableIntStateOf(clearSelectionSignal) }
    LaunchedEffect(clearSelectionSignal) {
        if (clearSelectionSignal != seenClearSelection) {
            seenClearSelection = clearSelectionSignal
            if (selecting) selected = emptySet()
        }
    }
    if (shown.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(top = topInset)) {
            if (!headerNote.isNullOrBlank()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp)
                ) { HistoryNoteCard(headerNote) }
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Txt(
                    if (history.isEmpty()) emptyText else "屏蔽词把这里的帖子全隐藏了",
                    size = 14.sp, color = colors.onSurfaceVariant
                )
            }
        }
        return
    }
    // 选择模式的删除胶囊不能直接采样整页录制层：那个层正在录制当前页（包含胶囊自身），
    // 会形成自采样递归。这里单独录一份不含胶囊的列表层，胶囊只采样这份。
    val selectionBlur = rememberPageBlur()
    val selectionBackdrop = rememberCouiBackdrop(drawSource = {
        if (selectionBlur.ready) drawLayer(selectionBlur.layer)
    })
    // 刚进入多选时模糊层还没录到第一帧，先让底栏晚一拍出现，避免白色材质闪一下；
    // 退场期间继续保留录制层，删除胶囊滑下去时材质不会突然变白。
    var deleteChromeReady by remember { mutableStateOf(false) }
    var holdSelectionBlur by remember { mutableStateOf(false) }
    val fallbackDelete = !blur
    LaunchedEffect(selecting, blur) {
        if (selecting) {
            holdSelectionBlur = blur
            if (!blur) deleteChromeReady = true
            else {
                delay(120)
                deleteChromeReady = true
            }
        } else {
            deleteChromeReady = false
            if (holdSelectionBlur) {
                delay(240)
                holdSelectionBlur = false
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize().couiBackdrop(selectionBackdrop))
        Box(
            Modifier
                .fillMaxSize()
                .then(if ((selecting || holdSelectionBlur) && blur) Modifier.capturePageBlur(selectionBlur) else Modifier)
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().background(colors.background).then(Modifier.largeTopBarNestedScroll()),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp + topInset, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!headerNote.isNullOrBlank()) {
                item(key = "history-note") { HistoryNoteCard(headerNote) }
            }
            item(key = "history-toolbar") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showCount) {
                        Txt("共 ${shown.size} 条", size = 12.sp, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    // 始终保留同一枚「清空」占位：它在选择模式下隐藏，但内边距仍在，
                    // 否则整行会矮约 8dp，进入多选时下面整张列表会跟着上移。
                    Txt(
                        "清空",
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !selecting) { onClear() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        size = 12.sp,
                        color = if (selecting) Color.Transparent else colors.accent
                    )
                }
            }
            items(shown, key = { it.tid }) { e ->
                // 预览图优先用本地字节（ImageStore），没有本地文件才退回地址，由 Coil 读它自己的磁盘缓存
                val rawThumbs = remember(e.tid, thumbRev) { ThumbStore.get(e.tid.toString()).take(3) }
                val thumbs = remember(e.tid, thumbRev) {
                    rawThumbs.map { url ->
                        val https = preferHttps(url)
                        ImageStore.local(https) ?: ImageStore.local(url) ?: https
                    }
                }
                LaunchedEffect(e.tid, rawThumbs.isEmpty()) {
                    if (rawThumbs.isEmpty()) {
                        onThumbNeeded(
                            ThreadItem(
                                tid = e.tid.toString(), title = e.title, url = e.url,
                                typeName = e.tag.takeIf { it.isNotBlank() }, author = "", date = "", replies = "", views = "",
                                sticky = false
                            )
                        )
                    }
                }
                val picked = e.tid in selected
                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (picked) Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.5.dp, colors.accent, RoundedCornerShape(18.dp))
                            else Modifier
                        )
                ) {
                    CardBox(
                        boundsKey = if (markBounds && !selecting) threadBoundsKey(e.url) else null,
                        onClick = {
                            if (selecting) {
                                selected = if (picked) selected - e.tid else selected + e.tid
                            } else onOpen(e.url, e.title)
                        },
                        onLongClick = {
                            selecting = true
                            selected = selected + e.tid
                        }
                    ) {
                        Column {
                            val shownTags = threadTagLinksOf(e.tag to "")
                            if (shownTags.isNotEmpty()) {
                                ThreadTagRow(shownTags)
                                Spacer(Modifier.height(6.dp))
                            }
                            val shownTitle = e.title.takeIf(HistoryTitle::usable) ?: "帖子 " + e.tid
                            Txt(
                                (if (ContentPrefs.hit(shownTitle, watch)) "✨ " else "") +
                                    shownTitle,
                                modifier = Modifier.fillMaxWidth(),
                                size = 15.sp,
                                weight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Txt(historyTime(e.ts), size = 12.sp, color = colors.onSurfaceVariant)
                            if (thumbs.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                ThumbsGrid(thumbs, onImage)
                            }
                        }
                    }
                }
            }
        }
        }

        AnimatedVisibility(
            visible = selecting && (!blur || deleteChromeReady),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(
                    if (fallbackDelete) Modifier
                        .windowInsetsPadding(WindowInsets.systemBars)
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)
                    else Modifier
                ),
            enter = slideInVertically(
                animationSpec = tween(240, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(210, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(140))
        ) {
            CouiDeleteCapsule(
                text = deleteText,
                enabled = selected.isNotEmpty(),
                backdrop = if (blur) selectionBackdrop else null,
                onClick = {
                    val ids = selected.toList()
                    selected = emptySet()
                    selecting = false
                    onDeleteSelected(ids)
                }
            )
        }
    }
}

/** 浏览记录时间：今天显示「今天 HH:mm」，更早显示「MM-dd HH:mm」，跨年加年份 */
private fun historyTime(ts: Long): String {
    val now = java.util.Calendar.getInstance()
    val t = java.util.Calendar.getInstance().apply { timeInMillis = ts }
    val hm = String.format("%02d:%02d", t.get(java.util.Calendar.HOUR_OF_DAY), t.get(java.util.Calendar.MINUTE))
    val sameYear = now.get(java.util.Calendar.YEAR) == t.get(java.util.Calendar.YEAR)
    return when {
        sameYear && now.get(java.util.Calendar.DAY_OF_YEAR) == t.get(java.util.Calendar.DAY_OF_YEAR) -> "今天 $hm"
        sameYear -> String.format("%02d-%02d %s", t.get(java.util.Calendar.MONTH) + 1, t.get(java.util.Calendar.DAY_OF_MONTH), hm)
        else -> String.format("%d-%02d-%02d %s", t.get(java.util.Calendar.YEAR), t.get(java.util.Calendar.MONTH) + 1, t.get(java.util.Calendar.DAY_OF_MONTH), hm)
    }
}

private val discoverLatest = listOf(
    "最新主题" to "主题",
    "最新回复" to "回复",
    "问题悬赏" to "悬赏",
)

private val discoverHot = listOf(
    "本月热门" to "帖子",
    "本月调查" to "调查",
)

/** 关注：≤3 个用分段选择器；>3 个把标题换成次级按钮 + 下拉菜单切换。 */
@Composable
private fun FollowHomePage(
    follows: List<FollowStore.Entry>,
    followIndex: Int,
    onSelect: (Int) -> Unit,
    statusOf: (String) -> PageUi,
    urlList: List<String> = emptyList(),
    pageList: List<ForumPage?> = emptyList(),
    page: ForumPage?,
    url: String,
    listState: LazyListState,
    loading: Boolean,
    refreshing: Boolean,
    error: String?,
    needLogin: Boolean,
    needUpgrade: Boolean,
    onOpenThread: (ThreadItem) -> Unit,
    onLoad: (String, NavArrival) -> Unit,
    onImage: (String) -> Unit,
    onRefresh: () -> Unit,
    onThumbNeeded: (ThreadItem) -> Unit,
    onRetry: () -> Unit,
    onDump: () -> Unit,
    onLogin: () -> Unit,
    onOpenSite: () -> Unit,
    blocked: List<String>,
    blockedUsers: List<BlockedUser> = emptyList(),
    watch: List<String>,
    readTids: Set<Long>,
    markBounds: Boolean,
    allByReply: Boolean = false,
    onSort: (Boolean) -> Unit = {},
    topSignal: Int = 0,
    blurBg: Boolean = false,
    chromeActive: Boolean = false,
) {
    // 实际关注板块少于 4 个时复用发现页的顶栏渐变模糊；页面浮层需要告诉外层顶栏可以透明叠在正文上。
    val colors = CouiTheme.colorScheme
    val overlayChrome = LocalOverlayChrome.current
    val followBlur = follows.count { it.kind != FollowStore.KIND_ALL } < 4
    val blurOn = followBlur && blurBg
    SideEffect { if (chromeActive && overlayChrome != null) overlayChrome.value = blurOn }
    // 分段器自己的磨砂/轮廓光采样源：不用外层整页图层，避免与顶栏抢同一个 renderer。
    val segSource = rememberCouiBackdrop()
    val segBackdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null
    // 关注项三个以内用分段器切换；再多就把切换放到顶栏的板块按钮里。
    val hasSegmenter = follows.size in 1..3
    // snapshotFlow 只建一次，闭包里必须读最新的关注列表和选中项，不能用首次组合的旧值。
    val followsNow = rememberUpdatedState(follows)
    val followIndexNow = rememberUpdatedState(followIndex)
    val onSelectNow = rememberUpdatedState(onSelect)
    val density = LocalDensity.current
    var headerH by remember { mutableStateOf(0.dp) }
    val listTop = when {
        !hasSegmenter -> LocalBarInset.current
        blurOn -> if (headerH > 0.dp) headerH else LocalBarInset.current
        else -> 0.dp
    }
    // 发现页同款采样层：列表和顶部分段器都录进 listBlur，顶栏只采样它。
    val listBlur = rememberPageBlur()
    val listBackdrop = rememberCouiBackdrop(drawSource = {
        if (listBlur.ready) drawLayer(listBlur.layer)
    })
    val pageCount = follows.size.coerceAtLeast(1)
    val pager = rememberPagerState(
        initialPage = followIndex.coerceIn(0, pageCount - 1),
        pageCount = { pageCount },
    )
    LaunchedEffect(followIndex, follows.size) {
        val target = followIndexNow.value.coerceIn(0, (followsNow.value.size - 1).coerceAtLeast(0))
        if (followsNow.value.isNotEmpty() && pager.currentPage != target) {
            pager.scrollToPage(target)
        }
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { i ->
            val cur = followsNow.value
            if (cur.isNotEmpty() && i != followIndexNow.value) {
                onSelectNow.value(i.coerceIn(0, cur.lastIndex))
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (blurOn) Box(Modifier.matchParentSize().couiBackdrop(listBackdrop))
        Box(
            Modifier
                .fillMaxSize()
                .then(if (blurOn) Modifier.capturePageBlur(listBlur) else Modifier)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .then(if (blurOn) Modifier.background(colors.background) else Modifier)
            ) {
                if (!blurOn && hasSegmenter) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = LocalBarInset.current)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        SegmentedControl(
                            modifier = Modifier.fillMaxWidth(),
                            labels = follows.map { it.name },
                            selectedIndex = followIndex.coerceIn(0, follows.size - 1),
                            onSelected = { onSelect(it) },
                            backdrop = segBackdrop,
                            dark = CouiTheme.isDark,
                        )
                    }
                }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    beyondViewportPageCount = 1,
                    // 只有一个关注项时不吃左右滑，手势还给外层底栏翻页。
                    userScrollEnabled = follows.size > 1,
                    key = { i -> follows.getOrNull(i)?.key ?: "follow-page-$i" },
                ) { i ->
                    val entry = follows.getOrNull(i)
                    val isAll = entry?.kind == FollowStore.KIND_ALL
                    val pageUrl = urlList.getOrNull(i) ?: if (isAll) FollowStore.ALL_URL else url
                    val pageData = pageList.getOrNull(i) ?: if (i == followIndex) page else null
                    val ui = statusOf(pageUrl)
                    val pageListState = rememberLazyListState()
                    val pageByReply = if (isAll) allByReply else pageUrl.contains("filter=reply")
                    // 导航胶囊单击「关注」：只滚动当前显示的这一页，邻页各自保留位置。
                    // 用 seen 值只响应信号增量，切页/重进页面时不误触回顶。
                    var seenTopSignal by remember { androidx.compose.runtime.mutableIntStateOf(topSignal) }
                    LaunchedEffect(topSignal) {
                        if (topSignal != seenTopSignal) {
                            seenTopSignal = topSignal
                            if (pager.settledPage == i) {
                                val atTop = pageListState.firstVisibleItemIndex == 0 &&
                                    pageListState.firstVisibleItemScrollOffset == 0
                                if (!atTop) pageListState.animateScrollToItem(0)
                            }
                        }
                    }
                    // 滑到的这一页还没有内容，补一次请求。
                    LaunchedEffect(i, pageUrl, pageData == null) {
                        // 只给当前这一页补请求，邻页等真正滑过来再取。
                        if (pageData == null && i == followIndexNow.value) onLoad(pageUrl, NavArrival.InPlace)
                    }
                    // 布局与浏览记录页一致：列表自己给状态栏+顶栏让位，第一项就是排序行；
                    // 顶部有分段器时分段器已经让过位，列表就不用再让一次。
                    HomeBoardPage(
                        page = pageData,
                        url = pageUrl,
                        listState = pageListState,
                        loading = ui.loading,
                        refreshing = ui.refreshing,
                        error = ui.error,
                        needLogin = ui.needLogin,
                        needUpgrade = ui.needUpgrade,
                        onOpenThread = onOpenThread,
                        onLoad = onLoad,
                        onImage = onImage,
                        onRefresh = onRefresh,
                        onThumbNeeded = onThumbNeeded,
                        onRetry = onRetry,
                        onDump = onDump,
                        onLogin = onLogin,
                        onOpenSite = onOpenSite,
                        blocked = blocked,
                        blockedUsers = blockedUsers,
                        watch = watch,
                        readTids = readTids,
                        markBounds = markBounds,
                        topInset = listTop,
                        pullExtra = if (blurOn && hasSegmenter) 32.dp else 0.dp,
                        listHeader = {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                ForumSortButton(pageByReply, onSort)
                            }
                        },
                    )
                }
            }
        }
        if (blurOn) {
            OverlayScrollHeader(
                onHeight = { h -> if (h != headerH) headerH = h },
                backdrop = listBackdrop,
            ) {
                if (hasSegmenter) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        SegmentedControl(
                            modifier = Modifier.fillMaxWidth(),
                            labels = follows.map { it.name },
                            selectedIndex = followIndex.coerceIn(0, follows.size - 1),
                            onSelected = { onSelect(it) },
                            backdrop = segBackdrop,
                            dark = CouiTheme.isDark,
                        )
                    }
                }
            }
        }
    }
}

/** 关注项超过 3 个时的板块切换：只留文字和 ↕，不套按钮外观，宽度随内容自适应。 */
@Composable
private fun FollowSwitchButton(
    follows: List<FollowStore.Entry>,
    followIndex: Int,
    onSelect: (Int) -> Unit,
    large: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val anchor = rememberCouiMenuAnchor()
    // 文字拿不到时退到第一项，避免过渡瞬间闪回「关注」。
    val current = follows.getOrNull(followIndex) ?: follows.firstOrNull()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(10.dp))
                .clickable { anchor.open { open = true } }
                .couiMenuAnchor(anchor)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (large) {
                BasicText(
                    current?.name ?: "关注",
                    modifier = Modifier.weight(1f, fill = false),
                    style = LocalCouiTextStyle.current.copy(color = colors.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Txt(
                    current?.name ?: "关注",
                    modifier = Modifier.weight(1f, fill = false),
                    size = 17.sp,
                    weight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(4.dp))
            IconImg(CouiIcons.Filled.Popup, if (large) 18.dp else 14.dp, colors.onSurfaceVariant)
        }
    }
    CouiMenu(
        expanded = open,
        onDismissRequest = { open = false },
        items = follows.mapIndexed { i, e ->
            CouiMenuItem(value = i, text = e.name, selected = i == followIndex)
        },
        onItemClick = { picked ->
            open = false
            val idx = picked.value
            if (idx in follows.indices) onSelect(idx)
        },
        anchor = anchor,
        offset = DpOffset(0.dp, 8.dp),
        showSelectionCheckmark = false
    )
}

/** 关注页表头：板块切换按钮已经在顶栏，这里只放排序入口。 */
@Composable
private fun FollowMenuBar(
    follows: List<FollowStore.Entry>,
    followIndex: Int,
    onSelect: (Int) -> Unit,
    byReply: Boolean = false,
    onSort: (Boolean) -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = LocalBarInset.current)
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp, bottom = 2.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            ForumSortButton(byReply, onSort)
        }
    }
}

/** 关注页右上角的排序按钮：COUI 次级按钮 + 锚定点击位置的 menu。 */
/** 版块详情：顶部头像 + 名称 + 帖子数 + 关注按钮 + 细分标签 + 排序菜单，下面接列表。 */
@Composable
private fun ForumDetail(
    forum: AppRoute.Forum,
    page: ForumPage?,
    ui: PageUi,
    onOpenThread: (ThreadItem) -> Unit,
    onLoad: (String, NavArrival) -> Unit,
    currentUrl: String,
    onImage: (String) -> Unit,
    listState: LazyListState,
    onRefresh: () -> Unit,
    onThumbNeeded: (ThreadItem) -> Unit,
    blocked: List<String>,
    watch: List<String>,
    readTids: Set<Long>,
    followedKeys: Set<String>,
    onToggleFollow: (String, String, String, String) -> Unit,
    onFollowSort: (Boolean) -> Unit,
    backdrop: CouiBackdrop? = null,
    blockedUsers: List<BlockedUser> = emptyList(),
    onSearchInBoard: (String) -> Unit = {},
    onExternal: (String) -> Unit = {},
) {
    val isSearch = forum.url.contains("search.php")
    val colors = CouiTheme.colorScheme
    val fid = Site.boardFid(forum.url)
    val blurEnabled = LocalDialogBlurEnabled.current && floatingChromeAllowed()
    val fabBlur = rememberPageBlur()
    val fabBackdrop = rememberCouiBackdrop(drawSource = {
        if (fabBlur.ready) drawLayer(fabBlur.layer)
    })
    var searchOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = searchOpen) { searchOpen = false }
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Box(Modifier.matchParentSize().couiBackdrop(fabBackdrop))
        Box(Modifier.fillMaxSize().then(if (blurEnabled) Modifier.capturePageBlur(fabBlur) else Modifier)) {
            Column(Modifier.fillMaxSize()) {
                if (!isSearch) {
                    BoardDetailHeader(
                        name = forum.title,
                        icon = forum.icon.ifBlank { page?.icon.orEmpty() },
                        boardUrl = forum.url,
                        count = page?.threads?.size ?: 0,
                        cats = page?.cats ?: emptyList(),
                        followedKeys = followedKeys,
                        onToggleFollow = onToggleFollow,
                        onSort = onFollowSort,
                        byReply = forum.url.contains("filter=reply"),
                        backdrop = backdrop,
                        currentUrl = forum.url,
                        onOpenTag = { tagUrl -> onLoad(tagUrl, NavArrival.InPlace) },
                    )
                }
                ForumView(
                    page, ui.loading, onOpenThread, onLoad, currentUrl, onImage, listState,
                    ui.refreshing || ui.loading, onRefresh, onThumbNeeded,
                    blocked = blocked, watch = watch, readTids = readTids,
                    blockedUsers = blockedUsers, applyUserBlock = !isSearch,
                    // 非搜索页：ForumView 自带 12dp 顶部内边距，抵掉 4dp 后标签栏与排序按钮之间保留 8dp
                    topInset = if (isSearch) LocalBarInset.current else (-4).dp,
                    listHeader = if (isSearch) null else {
                        {
                            Column(Modifier.fillMaxWidth()) {
                                val pics = buildList {
                                    val banner = page?.banner.orEmpty()
                                    if (banner.isNotBlank()) add(banner)
                                    page?.images.orEmpty().forEach { if (it !in this) add(it) }
                                }
                                pics.forEach { url ->
                                    NetImage(
                                        url = url,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp)),
                                        onClick = { onImage(url) },
                                        crop = false
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                val notice = page?.notice.orEmpty()
                                if (notice.isNotBlank()) {
                                    Txt(
                                        notice,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                        size = 13.sp,
                                        color = CouiTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 1.5f
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                val joinUrl = page?.joinUrl.orEmpty()
                                if (joinUrl.isNotBlank()) {
                                    Pill(
                                        page?.joinLabel?.ifBlank { "加入群组" } ?: "加入群组",
                                        { onExternal(joinUrl) },
                                        primary = true
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                if (!forum.url.contains("group-")) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 0.dp),
                                        horizontalArrangement = Arrangement.Start
                                    ) {
                                        ForumSortButton(forum.url.contains("filter=reply"), onFollowSort)
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }
        AnimatedVisibility(
            visible = !isSearch && fid != null && !searchOpen,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(end = 16.dp, bottom = 16.dp),
            enter = slideInVertically(tween(280)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160))
        ) {
            CouiActionFab(
                onClick = { searchOpen = true },
                backdrop = if (blurEnabled) fabBackdrop else null,
                contentDescription = "搜索本板块帖子"
            ) {
                IconImg(CouiIcons.Outlined.Search, 24.dp, Color.White)
            }
        }
        if (searchOpen) {
            SearchDialog(
                history = emptyList(),
                onDeleteHistory = {},
                onCancel = { searchOpen = false },
                onSearch = { q ->
                    searchOpen = false
                    onSearchInBoard(q)
                },
                backdrop = if (blurEnabled) fabBackdrop else null,
                placeholder = "搜索本板块帖子",
                recordResultSpot = false
            )
        }
    }
}

@Composable
private fun BoardDetailHeader(
    name: String,
    icon: String,
    boardUrl: String,
    count: Int,
    cats: List<CatTab>,
    followedKeys: Set<String>,
    onToggleFollow: (String, String, String, String) -> Unit,
    onSort: (Boolean) -> Unit,
    byReply: Boolean = false,
    backdrop: CouiBackdrop? = null,
    currentUrl: String = "",
    onOpenTag: (String) -> Unit = {},
) {
    val boardRoot = Site.boardListUrl(boardUrl)
    val followed = FollowStore.hits(followedKeys, boardRoot)
    val colors = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val localTagSource = rememberCouiBackdrop()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = LocalBarInset.current)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon.isNotBlank()) {
                AsyncImage(
                    model = icon,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(colors.container),
                    contentAlignment = Alignment.Center
                ) {
                    Txt(name.take(1), size = 18.sp, weight = FontWeight.Bold, color = colors.onSurface)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Txt(name, size = 17.sp, weight = FontWeight.Bold, color = colors.onSurface, maxLines = 1)
                Txt("$count 个主题", size = 12.sp, color = colors.onSurfaceVariant)
            }
            FollowToggleButton(followed) { onToggleFollow(name, boardRoot, icon, "board") }
        }
        if (cats.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            // 标签栏放「当前标签 + 前后相邻标签」，其余收进「更多」的 COUI menu。
            fun tagTarget(cat: CatTab): String {
                val curFid = Site.boardFid(boardUrl) ?: return cat.url
                val base = boardUrl.substringBefore("?")
                val isAll = cat.label.contains("全部")
                val catFid = Site.boardFid(cat.url)
                val catTid = Site.boardTypeId(cat.url)
                if (isAll) {
                    return base + "?mod=forumdisplay&fid=" + curFid +
                        "&filter=dateline&orderby=dateline&mobile=yes"
                }
                // 分类页上当前标签常被站点改成板块首页地址，用当前 typeid 补回去。
                if (catTid == null) {
                    val curTid = Site.boardTypeId(currentUrl)
                    val boardRootLink = catFid == curFid || cat.url.contains("forum-$curFid-")
                    if (curTid != null && boardRootLink) {
                        return SITE + "forum.php?mod=forumdisplay&fid=" + curFid +
                            "&filter=typeid&typeid=" + curTid
                    }
                }
                if (catFid != null && catFid != curFid) {
                    return base + "?mod=forumdisplay&fid=" + curFid +
                        (if (catTid != null) "&filter=typeid&typeid=" + catTid else "") +
                        "&orderby=replies&mobile=yes"
                }
                return cat.url
            }
            fun isCurrent(cat: CatTab): Boolean =
                currentUrl.isNotBlank() && run {
                    val curT = Site.boardTypeId(currentUrl)
                    val catT = Site.boardTypeId(tagTarget(cat))
                    curT != null && curT == catT
                }
            val curType = Site.boardTypeId(currentUrl)
            val curIndex = if (curType == null) 0 else
                cats.indexOfFirst { Site.boardTypeId(tagTarget(it)) == curType }
                    .let { if (it < 0) 0 else it }
            val allFit = cats.size <= 3
            val visibleIdx: List<Int> = if (allFit) cats.indices.toList() else {
                listOf(curIndex - 1, curIndex, curIndex + 1)
                    .filter { it in cats.indices }
                    .distinct()
            }
            val moreIdx = cats.indices.filter { it !in visibleIdx }
            var moreOpen by remember { mutableStateOf(false) }
            val moreAnchor = rememberCouiMenuAnchor()
            val localTagSource = rememberCouiBackdrop()
            androidx.compose.ui.layout.SubcomposeLayout(
                Modifier.fillMaxWidth()
            ) { constraints ->
                val maxW = constraints.maxWidth
                val gap = 6.dp.roundToPx()
                val places = visibleIdx.map { i ->
                    val cat = cats[i]
                    subcompose("tag$i") {
                        val tagUrl = tagTarget(cat)
                        val canFollowTag = !cat.label.contains("全部")
                        BoardTagChip(
                            label = cat.label,
                            selected = isCurrent(cat),
                            followed = canFollowTag && FollowStore.hits(followedKeys, tagUrl),
                            backdrop = backdrop ?: localTagSource,
                            dark = dark,
                            onOpen = { onOpenTag(tagUrl) },
                            onFollow = if (!canFollowTag) null else {
                                {
                                    // 关注标签统一按「板块名 - 标签名」记录
                                    onToggleFollow("$name - ${cat.label}", tagUrl, "", "tag")
                                }
                            },
                        )
                    }.first().measure(androidx.compose.ui.unit.Constraints())
                }
                val morePlaceable = if (moreIdx.isNotEmpty()) {
                    subcompose("more") {
                        Box(Modifier.couiMenuAnchor(moreAnchor)) {
                            BoardTagChip(
                                label = "更多",
                                selected = false,
                                followed = false,
                                backdrop = backdrop ?: localTagSource,
                                dark = dark,
                                onOpen = { moreAnchor.open { moreOpen = true } },
                                onFollow = null,
                            )
                        }
                    }.first().measure(androidx.compose.ui.unit.Constraints())
                } else null
                val rowH = if (morePlaceable != null) maxOf(places.maxOfOrNull { it.height } ?: 0, morePlaceable.height)
                else places.maxOfOrNull { it.height } ?: 0
                layout(maxW, rowH) {
                    var x = 0
                    places.forEachIndexed { i, p ->
                        if (i > 0) x += gap
                        p.placeRelative(x, (rowH - p.height) / 2)
                        x += p.width
                    }
                    if (morePlaceable != null) {
                        val mx = (if (places.isEmpty()) 0 else x + gap)
                            .coerceAtMost((maxW - morePlaceable.width).coerceAtLeast(0))
                        morePlaceable.placeRelative(mx, (rowH - morePlaceable.height) / 2)
                    }
                }
            }
            // 剩余标签：COUI 原生 menu，锚在「更多」上
            CouiMenu(
                expanded = moreOpen,
                onDismissRequest = { moreOpen = false },
                items = moreIdx.map { i ->
                    CouiMenuItem(value = i, text = cats[i].label, selected = isCurrent(cats[i]))
                },
                onItemClick = { picked ->
                    moreOpen = false
                    val cat = cats.getOrNull(picked.value)
                    if (cat != null) onOpenTag(tagTarget(cat))
                },
                anchor = moreAnchor,
                offset = DpOffset(0.dp, 6.dp),
                showSelectionCheckmark = false
            )
        }
    }
}


@Composable
private fun FollowToggleButton(followed: Boolean, onToggle: () -> Unit) {
    val colors = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    // 未关注用一级按钮（实心强调色），已关注退回二级按钮（描边），两者用
    // 宽度/颜色的过渡衔接，切换时不跳变。渲染仍全部由 COUI Button 完成。
    val primary = !followed
    val btnColors = if (primary) CouiButtonDefaults.primaryColors(colors.accent)
    else CouiButtonDefaults.secondaryColors(dark)
    CouiButton(
        modifier = Modifier
            .widthIn(min = 92.dp)
            .height(40.dp)
            .animateContentSize(animationSpec = androidx.compose.animation.core.tween(220)),
        onClick = onToggle,
        backdrop = null,
        dark = dark,
        style = if (primary) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
        themeTint = colors.accent,
        colors = btnColors,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
    ) {
        androidx.compose.animation.AnimatedContent(
            targetState = followed,
            transitionSpec = {
                (androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(180)
                ) + androidx.compose.animation.scaleIn(
                    initialScale = 0.92f,
                    animationSpec = androidx.compose.animation.core.tween(180)
                )).togetherWith(
                    androidx.compose.animation.fadeOut(
                        androidx.compose.animation.core.tween(120)
                    )
                )
            },
            label = "follow-label"
        ) { done ->
            CouiText(
                text = if (done) "已关注" else "关注",
                kind = CouiTextKind.Button,
                color = btnColors.content,
            )
        }
    }
}

@Composable
private fun ForumSortButton(byReply: Boolean = false, onSort: (Boolean) -> Unit) {
    val colors = CouiTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val anchor = rememberCouiMenuAnchor()
    // 与「浏览记录」页右上角「清空」同款：纯文字 + 强调色，无背景无边框。
    Row(
        modifier = Modifier
            .couiMenuAnchor(anchor)
            .clip(RoundedCornerShape(10.dp))
            .clickable { anchor.open { open = true } }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Txt(
            if (byReply) "按回复时间" else "按发布时间",
            size = 12.sp,
            color = colors.accent
        )
        Spacer(Modifier.width(2.dp))
        IconImg(CouiIcons.Filled.Popup, 13.dp, colors.accent)
    }
    CouiMenu(
        expanded = open,
        onDismissRequest = { open = false },
        items = listOf(
            CouiMenuItem(value = false, text = "按发布时间排序", selected = !byReply),
            CouiMenuItem(value = true, text = "按回复时间排序", selected = byReply),
        ),
        onItemClick = { picked ->
            open = false
            onSort(picked.value)
        },
        anchor = anchor,
        offset = DpOffset(0.dp, 8.dp),
        showSelectionCheckmark = false
    )
}

/**
 * 吸顶浮层：标题和下面两层切换栏共用同一块顶栏渐进模糊，下沿再淡出。
 * 切换栏不再另铺灰底，避免和顶栏之间出现颜色断层。
 */
@Composable
internal fun OverlayScrollHeader(
    onHeight: (Dp) -> Unit,
    backdrop: CouiBackdrop?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val density = LocalDensity.current
    val header: @Composable () -> Unit = {
        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    onHeight(with(density) { size.height.toDp() })
                }
        ) {
            Spacer(Modifier.height(LocalBarInset.current))
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (backdrop == null) Modifier.background(colors.background) else Modifier)
                    .padding(bottom = 8.dp),
                content = content,
            )
        }
    }
    if (backdrop != null) {
        TopAppBarSurface(
            modifier = Modifier.fillMaxWidth(),
            backdrop = backdrop,
            referenceBlurRadius = with(density) { 30f.toDp() },
            gradientSpeed = 3f,
            gradientColor = colors.background,
            dark = CouiTheme.isDark,
            content = header,
        )
    } else {
        header()
    }
}

/** 发现：顶部三段（最新/热门/版块）用 COUI 分段选择器，组内子页用 chip，整组列表可横划切换。 */
@Composable
private fun ExploreHomePage(
    home: ExploreHome?,
    feed: Int,
    onFeed: (Int) -> Unit,
    listState: LazyListState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    error: String?,
    needLogin: Boolean,
    onOpenThread: (ThreadItem) -> Unit,
    onOpenBoard: (String, String, String) -> Unit,
    onImage: (String) -> Unit,
    onThumbNeeded: (ThreadItem) -> Unit,
    onRetry: () -> Unit,
    onDump: () -> Unit,
    onLogin: () -> Unit,
    blocked: List<String>,
    blockedUsers: List<BlockedUser> = emptyList(),
    watch: List<String>,
    readTids: Set<Long>,
    onActiveList: (LazyListState) -> Unit = {},
    blurBg: Boolean = false,
    chromeActive: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    // 分段器独立一枚采样源；chip 有自己的兜底源，两者不共用同一 backdrop。
    val segSource = rememberCouiBackdrop()
    val segBackdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null
    val overlayReady = home != null
    val overlayChrome = LocalOverlayChrome.current
    SideEffect { if (chromeActive && overlayChrome != null) overlayChrome.value = overlayReady && blurBg }
    when {
        home == null && error != null -> ErrorView(error, onRetry, onDump, onLogin)
        home == null && needLogin -> LoginPromptView(onLogin)
        home == null -> ForumListSkeleton()
        else -> {
            // 槽位顺序 = 最新三条 + 热门两条 + 版块页，横划就在这些槽位间切
            val latestTabs = remember(home) { discoverTabsOf(home, discoverLatest) }
            val hotTabs = remember(home) { discoverTabsOf(home, discoverHot) }
            val allTabs = latestTabs + hotTabs
            val slotFeeds = allTabs.map { it.first }
            val boardSlot = slotFeeds.size
            val pageCount = boardSlot + 1
            val initial = if (feed >= 0 && slotFeeds.contains(feed)) slotFeeds.indexOf(feed) else boardSlot
            val pager = rememberPagerState(initialPage = initial.coerceIn(0, pageCount - 1)) { pageCount }
            val scope = rememberCoroutineScope()
            // 普通 Map：Pager 每个 page 在组合期都会取一次列表状态，
            // 若用快照状态容器，getOrPut 就等于「组合期间写状态」，会越界重组直至崩溃。
            val extraStates = remember { HashMap<Int, LazyListState>() }
            val gridState = rememberLazyStaggeredGridState()
            val page = pager.currentPage
            val group = when {
                page < latestTabs.size -> 0
                page < boardSlot -> 1
                else -> 2
            }
            fun targetOf(g: Int): Int = when (g) {
                0 -> 0
                1 -> if (hotTabs.isEmpty()) boardSlot else latestTabs.size
                else -> boardSlot
            }
            // 外部（持久化 / 登录回填 / 其它页面跳转）改了 feed，就把 Pager 对齐过去
            LaunchedEffect(feed, slotFeeds) {
                val want = if (feed >= 0 && slotFeeds.contains(feed)) slotFeeds.indexOf(feed) else boardSlot
                if (want in 0 until pageCount && want != pager.currentPage && !pager.isScrollInProgress) {
                    pager.scrollToPage(want)
                }
            }
            // 横划或点选停稳后回写，保持与外部状态、持久化一致
            LaunchedEffect(pager.settledPage, slotFeeds) {
                val want = slotFeeds.getOrNull(pager.settledPage) ?: -1
                if (want != feed) onFeed(want)
            }
            // 顶栏单击回顶用当前这一页的列表状态
            LaunchedEffect(pager.settledPage) {
                if (pager.settledPage < boardSlot) {
                    onActiveList(discoverListState(pager.settledPage, listState, extraStates))
                }
            }
            var headerH by remember { mutableStateOf(0.dp) }
            val listTop = if (headerH > 0.dp) headerH else LocalBarInset.current
            val listBlur = rememberPageBlur()
            val listBackdrop = rememberCouiBackdrop(drawSource = {
                if (listBlur.ready) drawLayer(listBlur.layer)
            })
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.matchParentSize().couiBackdrop(listBackdrop))
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(if (blurBg) Modifier.capturePageBlur(listBlur) else Modifier)
                ) {
                DiscoverPull(
                    refreshing = refreshing,
                    onRefresh = onRefresh,
                    atTop = {
                        val slot = pager.currentPage
                        if (slot >= boardSlot) !gridState.canScrollBackward
                        else !discoverListState(slot, listState, extraStates).canScrollBackward
                    },
                    modifier = Modifier.fillMaxSize(),
                    topInset = listTop,
                ) {
                    HorizontalPager(
                        state = pager,
                        modifier = Modifier.fillMaxSize(),
                    ) { slot ->
                        if (slot >= boardSlot) {
                            DiscoverBoardsPane(home, gridState, onOpenBoard, onOpenThread, topInset = listTop)
                        } else {
                            val feedPage = home.feeds.getOrNull(slotFeeds[slot])
                            val threads = (feedPage?.threads ?: emptyList())
                                .filter {
                                    !ContentPrefs.hit(it.title, blocked) &&
                                        !BlockStore.isBlocked(blockedUsers, it.authorUid, it.author)
                                }
                            DiscoverThreadList(
                                threads = threads,
                                rawEmpty = feedPage?.threads.isNullOrEmpty(),
                                state = discoverListState(slot, listState, extraStates),
                                onOpenThread = onOpenThread,
                                onOpenBoard = onOpenBoard,
                                onImage = onImage,
                                onThumbNeeded = onThumbNeeded,
                                watch = watch,
                                readTids = readTids,
                                topInset = listTop,
                            )
                        }
                    }
                }
                }
                OverlayScrollHeader(
                    onHeight = { h -> if (h != headerH) headerH = h },
                    backdrop = if (blurBg) listBackdrop else null,
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SegmentedControl(
                            modifier = Modifier.fillMaxWidth(),
                            labels = listOf("最新", "热门", "版块"),
                            selectedIndex = group,
                            backdrop = segBackdrop,
                            onSelected = { g ->
                                val target = targetOf(g).coerceIn(0, pageCount - 1)
                                if (target != pager.currentPage) scope.launch { pager.animateScrollToPage(target) }
                            },
                            dark = CouiTheme.isDark,
                        )
                        if (group == 0 && latestTabs.isNotEmpty()) {
                            DiscoverSubTabs(
                                tabs = latestTabs,
                                base = 0,
                                selected = page,
                                backdrop = null,
                                onSelect = { slot -> scope.launch { pager.animateScrollToPage(slot.coerceIn(0, pageCount - 1)) } },
                            )
                        } else if (group == 1 && hotTabs.isNotEmpty()) {
                            DiscoverSubTabs(
                                tabs = hotTabs,
                                base = latestTabs.size,
                                selected = page,
                                backdrop = null,
                                onSelect = { slot -> scope.launch { pager.animateScrollToPage(slot.coerceIn(0, pageCount - 1)) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 电脑版首页里某个大页下真正存在的子页：(帖子流下标, 短标题)。 */
private fun discoverTabsOf(home: ExploreHome, entries: List<Pair<String, String>>): List<Pair<Int, String>> =
    entries.mapNotNull { (title, short) ->
        home.feeds.indexOfFirst { it.title == title }.takeIf { it >= 0 }?.let { it to short }
    }

/** 每个槽位各自的滚动位置。槽位 0 复用外部传进来的那个状态。 */
private fun discoverListState(
    slot: Int,
    primary: LazyListState,
    extra: MutableMap<Int, LazyListState>,
): LazyListState = if (slot == 0) primary else extra.getOrPut(slot) { LazyListState() }

/** 组内子页统一交给 COUI ChipTabRow 渲染。 */
@Composable
internal fun DiscoverSubTabs(
    tabs: List<Pair<Int, String>>,
    base: Int,
    selected: Int,
    backdrop: CouiBackdrop?,
    onSelect: (Int) -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val selectedIndex = selected - base
    // 统一走 COUI 原生 ChipTab（自带轮廓光与玻璃材质），不再按系统版本降级成自绘胶囊。
    // 没有采样源时给一枚本地源兜底，组件本身仍按官方材质绘制。
    if (android.os.Build.VERSION.SDK_INT >= 34) {
        val localSource = rememberCouiBackdrop()
        ChipTabRow(
            modifier = Modifier.fillMaxWidth(),
            items = tabs.mapIndexed { index, tab -> CouiChipTabItem(index, tab.second) },
            selectedKey = selectedIndex.takeIf { it in tabs.indices },
            onSelectedKeyChange = { key -> (key as? Int)?.let { onSelect(base + it) } },
            backdrop = backdrop ?: localSource,
            dark = CouiTheme.isDark,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 13.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
            ),
        )
    } else {
        // COUI ChipTabRow 的凝光材质依赖 Android 14 的 AGSL 运行时着色器，
        // 低版本（实测 Android 13）会直接抛 IllegalArgumentException 闪退。
        // 低版本退回 COUI 官方 Button（backdrop = null，不带实时模糊）绘制同款胶囊。
        val dark = CouiTheme.isDark
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex
                val btnColors = if (isSelected) CouiButtonDefaults.primaryColors(colors.accent)
                else CouiButtonDefaults.secondaryColors(dark)
                CouiButton(
                    onClick = { onSelect(base + index) },
                    backdrop = null,
                    dark = dark,
                    style = if (isSelected) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                    colors = btnColors,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    CouiText(
                        text = tab.second,
                        kind = CouiTextKind.Button,
                        color = btnColors.content
                    )
                }
            }
        }
    }
}

/** 一个帖子流。卡片带点击区域标记，进详情时复用和谐动漫那套展开动画。 */
@Composable
private fun DiscoverThreadList(
    threads: List<ExploreThread>,
    rawEmpty: Boolean?,
    state: LazyListState,
    onOpenThread: (ThreadItem) -> Unit,
    onOpenBoard: (String, String, String) -> Unit,
    onImage: (String) -> Unit,
    onThumbNeeded: (ThreadItem) -> Unit,
    watch: List<String>,
    readTids: Set<Long>,
    topInset: Dp = 0.dp,
) {
    val colors = CouiTheme.colorScheme
    if (threads.isEmpty()) {
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
            contentPadding = PaddingValues(top = topInset),
        ) {
            item {
                Box(
                    Modifier.fillParentMaxHeight().fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Txt(
                        if (rawEmpty == true) "这一栏还没有帖子" else "屏蔽词把这里的帖子全隐藏了",
                        size = 14.sp,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
        return
    }
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp + topInset, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(threads.withIndex().toList(), key = { "discover-" + it.index + "-" + it.value.tid }) { entry ->
            val thread = entry.value
            val item = exploreThreadOf(
                thread.title, thread.url, thread.author, thread.board, thread.thumbs
            )
            LaunchedEffect(thread.tid, thread.thumbs.size) {
                if (thread.thumbs.isEmpty()) onThumbNeeded(item)
            }
            val read = thread.tid.toLongOrNull()?.let { it in readTids } == true
            val title = if (ContentPrefs.hit(thread.title, watch)) "✨ " + thread.title else thread.title
            Box(
                Modifier
                    .fillMaxWidth()
                    .markSpot(threadBoundsKey(thread.url))
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.container)
                    .clickable { onOpenThread(item) }
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    val tags = threadTagLinksOf(thread.board to thread.boardUrl)
                    if (tags.isNotEmpty()) {
                        ThreadTagRow(
                            tags,
                            onTagClick = { tag ->
                                if (tag.url.isNotEmpty()) onOpenBoard(tag.label, tag.url, "")
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Txt(
                        title,
                        modifier = Modifier.fillMaxWidth(),
                        size = 15.sp,
                        weight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 1.35f,
                        color = colors.onSurface
                    )
                    if (thread.author.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Txt(thread.author, size = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
                        }
                    }
                    val gateHint = LocalThreadHint.current(thread.tid)
                    if (!gateHint.isNullOrBlank()) {
                        ThreadGateHint(thread.tid)
                    } else if (thread.thumbs.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        ThumbsGrid(thread.thumbs, onImage, dim = read)
                    }
                }
                if (read) ReadDimScrim()
            }
        }
    }
}

/** 版块目录：保留完整信息的瀑布流，key 里带序号，避免同名版块把列表撑崩。 */
@Composable
private fun DiscoverBoardsPane(
    home: ExploreHome,
    gridState: androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState,
    onOpenBoard: (String, String, String) -> Unit,
    onOpenThread: (ThreadItem) -> Unit,
    topInset: Dp = 0.dp,
) {
    val colors = CouiTheme.colorScheme
    if (home.groups.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(top = topInset), contentAlignment = Alignment.Center) {
            Txt("版块还没加载出来，下拉刷新试试", size = 14.sp, color = colors.onSurfaceVariant)
        }
        return
    }
    LazyVerticalStaggeredGrid(
        state = gridState,
        columns = StaggeredGridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp + topInset, bottom = 110.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalItemSpacing = 8.dp
    ) {
        // 顶部：论坛首页电视里的滚动图，图下配标题，点开就是对应的帖子。
        if (home.slides.isNotEmpty()) {
            item(key = "home-slides", span = StaggeredGridItemSpan.FullLine) {
                val slides = home.slides
                val slideState = rememberPagerState(pageCount = { slides.size })
                LaunchedEffect(slides) {
                    if (slides.size > 1) {
                        while (true) {
                            delay(4000)
                            runCatching {
                                slideState.animateScrollToPage((slideState.currentPage + 1) % slides.size)
                            }
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    HorizontalPager(
                        state = slideState,
                        modifier = Modifier.fillMaxWidth(),
                        pageSpacing = 10.dp,
                    ) { idx ->
                        val slide = slides[idx]
                        val tid = Regex("thread-(\\d+)").find(slide.url)?.groupValues?.get(1) ?: ""
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (tid.isNotEmpty()) {
                                        onOpenThread(
                                            ThreadItem(
                                                tid = tid,
                                                title = slide.title,
                                                url = SITE + "thread-" + tid + "-1-1.html",
                                                typeName = null,
                                                author = "",
                                                date = "",
                                                replies = "",
                                                views = "",
                                                sticky = false
                                            )
                                        )
                                    }
                                }
                        ) {
                            AsyncImage(
                                model = slide.image,
                                contentDescription = slide.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                            if (slide.title.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Txt(
                                    slide.title,
                                    size = 13.sp,
                                    weight = FontWeight.Medium,
                                    color = colors.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                    if (slides.size > 1) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(slides.size.coerceAtMost(8)) { i ->
                                Box(
                                    Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(if (i == slideState.currentPage) 6.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (i == slideState.currentPage) colors.accent
                                            else colors.onSurfaceVariant.copy(alpha = 0.35f)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
        home.groups.forEachIndexed { gi, group ->
            item(key = "group-" + gi, span = StaggeredGridItemSpan.FullLine) {
                Txt(
                    group.name,
                    modifier = Modifier.padding(top = 8.dp),
                    size = 13.sp,
                    weight = FontWeight.Medium,
                    color = colors.onSurfaceVariant
                )
            }
            staggerItems(group.boards.withIndex().toList(), key = { "board-" + gi + "-" + it.index }) { entry ->
                ExploreBoardCard(entry.value, onOpenBoard, onOpenThread)
            }
        }
    }
}

@Composable
internal fun DiscoverPull(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    atTop: () -> Boolean,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val thresholdPx = with(density) { 64.dp.toPx() }
    val restPx = with(density) { 48.dp.toPx() }
    val maxPullPx = with(density) { 128.dp.toPx() }
    val indicatorPx = with(density) { 32.dp.toPx() }
    val pullState = remember { mutableFloatStateOf(0f) }
    val fingerDown = remember { mutableStateOf(false) }
    val pullGen = remember { mutableIntStateOf(0) }
    val settleJob = remember { mutableStateOf<Job?>(null) }
    val thresholdNow = rememberUpdatedState(thresholdPx)
    val restNow = rememberUpdatedState(restPx)
    val maxNow = rememberUpdatedState(maxPullPx)
    val refreshingNow = rememberUpdatedState(refreshing)
    val onRefreshNow = rememberUpdatedState(onRefresh)
    val atTopNow = rememberUpdatedState(atTop)
    val scope = rememberCoroutineScope()
    fun settleTo(target: Float) {
        val gen = pullGen.intValue + 1
        pullGen.intValue = gen
        settleJob.value?.cancel()
        val from = pullState.floatValue
        if (kotlin.math.abs(from - target) < 0.5f) {
            pullState.floatValue = target
            return
        }
        settleJob.value = scope.launch {
            animate(
                initialValue = from,
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) { v, _ ->
                if (pullGen.intValue == gen) pullState.floatValue = v
            }
        }
    }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || refreshingNow.value) return Offset.Zero
                if (available.y < 0f && pullState.floatValue > 0f) {
                    pullGen.intValue += 1
                    settleJob.value?.cancel()
                    fingerDown.value = true
                    val next = (pullState.floatValue + available.y).coerceAtLeast(0f)
                    val consumed = next - pullState.floatValue
                    pullState.floatValue = next
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput || refreshingNow.value) return Offset.Zero
                if (available.y > 0f && atTopNow.value.invoke()) {
                    pullGen.intValue += 1
                    settleJob.value?.cancel()
                    fingerDown.value = true
                    pullState.floatValue = rubberPull(pullState.floatValue, available.y, maxNow.value)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val pulling = fingerDown.value
                fingerDown.value = false
                if (!pulling) return Velocity.Zero
                val pull = pullState.floatValue
                when {
                    refreshingNow.value -> if (pull > 0f) settleTo(restNow.value)
                    pull >= thresholdNow.value -> {
                        onRefreshNow.value()
                        scope.launch {
                            yield()
                            if (!refreshingNow.value && !fingerDown.value) settleTo(0f)
                        }
                    }
                    pull > 0f -> settleTo(0f)
                }
                return if (pull > 0f) Velocity(0f, available.y) else Velocity.Zero
            }
        }
    }
    LaunchedEffect(refreshing) {
        if (fingerDown.value) return@LaunchedEffect
        settleTo(if (refreshing) restPx else 0f)
    }
    val pull = pullState.floatValue
    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .offset { androidx.compose.ui.unit.IntOffset(0, pull.roundToInt()) }
                .nestedScroll(connection)
        ) {
            content()
        }
        ListPullIndicator(
            pullPx = pull,
            thresholdPx = thresholdPx,
            indicatorPx = indicatorPx,
            refreshing = refreshing,
            topInset = topInset,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun DiscoverPageTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CouiTheme.colorScheme
    Box(
        modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) colors.accent else colors.container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Txt(
            label,
            size = 15.sp,
            weight = FontWeight.Medium,
            color = if (selected) colors.onAccent else colors.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun DiscoverTextLink(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CouiTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Txt(
            label,
            size = 14.sp,
            weight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .width(16.dp)
                .height(2.dp)
                .background(if (selected) colors.accent else Color.Transparent, RoundedCornerShape(1.dp))
        )
    }
}

@Composable
private fun ExploreBoardCard(
    board: ExploreBoard,
    onOpenBoard: (String, String, String) -> Unit,
    onOpenThread: (ThreadItem) -> Unit,
) {
    val colors = CouiTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .markSpot(boardBoundsKey(board.url))
            .clip(RoundedCornerShape(16.dp))
            .background(colors.container)
            .clickable { onOpenBoard(board.name, board.url, board.icon.orEmpty()) }
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!board.icon.isNullOrBlank()) {
                AsyncImage(
                    model = board.icon,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Txt(
                    board.name,
                    modifier = Modifier.fillMaxWidth(),
                    size = 15.sp,
                    weight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 1.25f,
                    color = colors.onSurface
                )
            }
        }
        val stat = listOfNotNull(
            board.threads.takeIf { it.isNotEmpty() }?.let { "主题 " + compactCount(it) },
            board.posts.takeIf { it.isNotEmpty() }?.let { "帖子 " + compactCount(it) }
        ).joinToString(" · ")
        if (stat.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Txt(
                stat,
                modifier = Modifier.fillMaxWidth(),
                size = 11.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (board.lastTitle.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Txt(
                board.lastTitle,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        if (board.lastUrl.isNotEmpty()) onOpenThread(exploreThreadOf(board.lastTitle, board.lastUrl))
                    },
                size = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 1.3f,
                color = colors.onSurface
            )
            if (board.lastMeta.isNotEmpty() || board.lastAuthor.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (board.lastMeta.isNotEmpty()) {
                        Txt(
                            board.lastMeta,
                            size = 11.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    if (board.lastAuthor.isNotEmpty()) {
                        if (board.lastMeta.isNotEmpty()) Spacer(Modifier.width(4.dp))
                        Txt(
                            board.lastAuthor,
                            modifier = Modifier.weight(1f),
                            size = 11.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (board.children.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            board.children.forEach { child ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenBoard(child.name, child.url, child.icon.orEmpty()) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!child.icon.isNullOrBlank()) {
                        AsyncImage(
                            model = child.icon,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Txt(
                            child.name,
                            modifier = Modifier.fillMaxWidth(),
                            size = 12.sp,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Txt(
                            "子版块",
                            modifier = Modifier.fillMaxWidth(),
                            size = 10.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun compactCount(raw: String): String {
    val n = raw.filter { it.isDigit() }.toLongOrNull() ?: return raw
    return when {
        n >= 100_000_000 -> trimOneDecimal(n / 100_000_000.0) + "亿"
        n >= 10_000 -> trimOneDecimal(n / 10_000.0) + "万"
        else -> n.toString()
    }
}

private fun trimOneDecimal(value: Double): String {
    val text = String.format(java.util.Locale.US, "%.1f", value)
    return if (text.endsWith(".0")) text.dropLast(2) else text
}

private fun exploreThreadOf(
    title: String,
    url: String,
    author: String = "",
    board: String = "",
    thumbs: List<String> = emptyList(),
): ThreadItem {
    val tid = Regex("thread-(\\d+)").find(url)?.groupValues?.get(1)
        ?: Regex("[?&]tid=(\\d+)").find(url)?.groupValues?.get(1)
        ?: ""
    val threadUrl = if (tid.isNotEmpty()) SITE + "thread-" + tid + "-1-1.html" else url
    return ThreadItem(
        tid = tid,
        title = title,
        url = threadUrl,
        typeName = null,
        author = author,
        date = "",
        replies = "",
        views = "",
        sticky = false,
        thumbs = thumbs,
        board = board
    )
}

/** 首页里的一块版块：动漫或游戏。没有数据时只在自己这一页显示加载，不盖住旁边的页 */
@Composable
private fun HomeBoardPage(
    page: ForumPage?,
    url: String,
    listState: LazyListState,
    loading: Boolean,
    refreshing: Boolean,
    error: String?,
    needLogin: Boolean,
    needUpgrade: Boolean,
    onOpenThread: (ThreadItem) -> Unit,
    onLoad: (String, NavArrival) -> Unit,
    onImage: (String) -> Unit,
    onRefresh: () -> Unit,
    onThumbNeeded: (ThreadItem) -> Unit,
    onRetry: () -> Unit,
    onDump: () -> Unit,
    onLogin: () -> Unit,
    onOpenSite: () -> Unit,
    blocked: List<String> = emptyList(),
    blockedUsers: List<BlockedUser> = emptyList(),
    watch: List<String> = emptyList(),
    readTids: Set<Long> = emptySet(),
    markBounds: Boolean = true,
    topInset: Dp = LocalBarInset.current,
    pullExtra: Dp = 0.dp,
    listHeader: (@Composable () -> Unit)? = null
) {
    when {
        error != null -> ErrorView(error, onRetry, onDump, onLogin)
        needUpgrade && page?.threads.isNullOrEmpty() -> UpgradeView(loading, onOpenSite)
        needLogin && page?.threads.isNullOrEmpty() -> LoginPromptView(onLogin)
        page == null -> ForumListSkeleton()
        else -> ForumView(
            page, loading, onOpenThread, onLoad, url, onImage, listState,
            refreshing || loading, onRefresh, onThumbNeeded,
            blocked = blocked, watch = watch, readTids = readTids,
            blockedUsers = blockedUsers,
            markBounds = markBounds, topInset = topInset, pullExtra = pullExtra, listHeader = listHeader
        )
    }
}

private val LocalOpenTag = androidx.compose.runtime.staticCompositionLocalOf<(String, String) -> Unit> {
    { _, _ -> }
}

private data class ThreadTag(val label: String, val url: String)

/**
 * 帖子标签收集与去重：
 * - 完全相同的标签只保留一个（同标签优先保留有链接的）；
 * - 被更长标签包含的短标签省略（如「和谐动漫 - 兽人向」与「兽人向」同时存在时只留前者）；
 * - 保持原顺序，列表卡片统一显示在标题上方。
 */
private fun threadTagLinksOf(vararg raw: Pair<String?, String?>): List<ThreadTag> {
    val unique = ArrayList<ThreadTag>()
    for ((labelRaw, urlRaw) in raw) {
        val label = labelRaw?.trim().orEmpty()
        val url = urlRaw?.trim().orEmpty()
        if (label.isEmpty()) continue
        val at = unique.indexOfFirst { it.label == label }
        if (at >= 0) {
            if (unique[at].url.isBlank() && url.isNotBlank()) unique[at] = ThreadTag(label, url)
            continue
        }
        unique.add(ThreadTag(label, url))
    }
    if (unique.size <= 1) return unique
    return unique.filter { tag ->
        unique.none { other -> other.label.length > tag.label.length && other.label.contains(tag.label) }
    }
}

@Composable
private fun ThreadTagRow(
    tags: List<ThreadTag>,
    modifier: Modifier = Modifier,
    onTagClick: ((ThreadTag) -> Unit)? = null,
) {
    if (tags.isEmpty()) return
    val colors = CouiTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tags.forEach { tag ->
            val clickable = onTagClick != null && tag.url.isNotBlank()
            Box(
                Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accent.copy(alpha = 0.14f))
                    .then(if (clickable) Modifier.clickable { onTagClick(tag) } else Modifier)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Txt(
                    tag.label,
                    size = 11.sp,
                    color = colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ForumView(
    page: ForumPage?,
    loading: Boolean,
    onThread: (ThreadItem) -> Unit,
    onLoad: (String, NavArrival) -> Unit,
    currentUrl: String,
    onImage: (String) -> Unit,
    listState: LazyListState,
    refreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onThumbNeeded: (ThreadItem) -> Unit = {},
    searchUpdating: Boolean = false,
    blocked: List<String> = emptyList(),
    blockedUsers: List<BlockedUser> = emptyList(),
    applyUserBlock: Boolean = true,
    watch: List<String> = emptyList(),
    readTids: Set<Long> = emptySet(),
    markBounds: Boolean = true,
    topInset: Dp = LocalBarInset.current,
    pullExtra: Dp = 0.dp,
    listHeader: (@Composable () -> Unit)? = null
) {
    val colors = CouiTheme.colorScheme
    val openTag = LocalOpenTag.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 64.dp.toPx() }
    val restPx = with(density) { 48.dp.toPx() }
    val maxPullPx = with(density) { 128.dp.toPx() }
    val indicatorPx = with(density) { 32.dp.toPx() }
    val pullState = remember { mutableFloatStateOf(0f) }
    val fingerDown = remember { mutableStateOf(false) }
    val pullGen = remember { mutableIntStateOf(0) }
    val settleJob = remember { mutableStateOf<Job?>(null) }
    val thresholdNow = rememberUpdatedState(thresholdPx)
    val restNow = rememberUpdatedState(restPx)
    val maxNow = rememberUpdatedState(maxPullPx)
    val refreshingNow = rememberUpdatedState(refreshing)
    val updatingNow = rememberUpdatedState(searchUpdating)
    val onRefreshNow = rememberUpdatedState(onRefresh)
    val scope = rememberCoroutineScope()
    fun settleTo(target: Float) {
        val gen = pullGen.intValue + 1
        pullGen.intValue = gen
        settleJob.value?.cancel()
        val from = pullState.floatValue
        if (kotlin.math.abs(from - target) < 0.5f) {
            pullState.floatValue = target
            return
        }
        settleJob.value = scope.launch {
            animate(
                initialValue = from,
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) { v, _ ->
                if (pullGen.intValue == gen) pullState.floatValue = v
            }
        }
    }
    val connection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (refreshingNow.value || updatingNow.value) return Offset.Zero
                if (available.y < 0f && pullState.floatValue > 0f) {
                    pullGen.intValue += 1
                    settleJob.value?.cancel()
                    fingerDown.value = true
                    val next = (pullState.floatValue + available.y).coerceAtLeast(0f)
                    val consumed = next - pullState.floatValue
                    pullState.floatValue = next
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (refreshingNow.value || updatingNow.value) return Offset.Zero
                if (available.y > 0f && !listState.canScrollBackward) {
                    pullGen.intValue += 1
                    settleJob.value?.cancel()
                    fingerDown.value = true
                    pullState.floatValue = rubberPull(pullState.floatValue, available.y, maxNow.value)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val pulling = fingerDown.value
                fingerDown.value = false
                if (!pulling) return Velocity.Zero
                val pull = pullState.floatValue
                val busy = refreshingNow.value || updatingNow.value
                when {
                    busy -> if (pull > 0f) settleTo(restNow.value)
                    pull >= thresholdNow.value -> {
                        onRefreshNow.value()
                        scope.launch {
                            yield()
                            if (!refreshingNow.value && !updatingNow.value && !fingerDown.value) {
                                settleTo(0f)
                            }
                        }
                    }
                    pull > 0f -> settleTo(0f)
                }
                return if (pull > 0f) Velocity(0f, available.y) else Velocity.Zero
            }
        }
    }
    LaunchedEffect(refreshing, searchUpdating) {
        if (fingerDown.value) return@LaunchedEffect
        settleTo(if (refreshing || searchUpdating) restPx else 0f)
    }
    val pull = pullState.floatValue
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .offset { androidx.compose.ui.unit.IntOffset(0, pull.roundToInt()) }
                .background(colors.background)
                .nestedScroll(connection)
                .then(Modifier.largeTopBarNestedScroll()),
            state = listState,
            contentPadding = PaddingValues(start = 12.dp, top = 12.dp + topInset, end = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (listHeader != null) {
                item(key = "list-header") { listHeader() }
            }
            val list = (page?.threads ?: emptyList())
                .filter { t ->
                    !ContentPrefs.hit(t.title, blocked) &&
                        (!applyUserBlock || !BlockStore.isBlocked(blockedUsers, t.authorUid, t.author))
                }
                .map { t ->
                    if (ContentPrefs.hit(t.title, watch)) t.copy(title = "✨ " + t.title) else t
                }
            items(list, key = { it.tid }) { t ->
                LaunchedEffect(t.tid, t.thumbs.size) {
                    if (t.thumbs.isEmpty()) onThumbNeeded(t)
                }
                val isRead = t.tid.toLongOrNull()?.let { it in readTids } == true
                CardBox(
                    onClick = { onThread(t) },
                    read = isRead,
                    boundsKey = if (markBounds) threadBoundsKey(t.url) else null
                ) {
                    Column {
                        val tags = threadTagLinksOf(
                            t.board to t.boardUrl,
                            t.typeName to t.typeUrl.ifBlank { t.boardUrl }
                        )
                        if (tags.isNotEmpty()) {
                            ThreadTagRow(tags, onTagClick = { tag -> if (tag.url.isNotBlank()) openTag(tag.url, tag.label) })
                            Spacer(Modifier.height(6.dp))
                        }
                        Txt(
                            t.title,
                            modifier = Modifier.fillMaxWidth(),
                            size = 15.sp,
                            weight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        val meta = colors.onSurfaceVariant
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (t.avatar.isNotEmpty()) {
                                NetImage(
                                    url = t.avatar,
                                    modifier = Modifier.size(22.dp).clip(CircleShape),
                                    crop = true
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            if (t.author.isNotEmpty()) {
                                Txt(t.author, size = 12.sp, color = meta, maxLines = 1)
                                Spacer(Modifier.width(6.dp))
                            }
                            if (t.date.isNotEmpty()) {
                                Txt(
                                    t.date,
                                    modifier = Modifier.weight(1f),
                                    size = 12.sp,
                                    color = meta,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            if (t.replies.isNotEmpty()) {
                                IconImg(ReplyVector, 13.dp, meta)
                                Spacer(Modifier.width(2.dp))
                                Txt(t.replies, size = 12.sp, color = meta)
                            }
                            if (t.views.isNotEmpty()) {
                                if (t.replies.isNotEmpty()) Spacer(Modifier.width(8.dp))
                                IconImg(ViewVector, 13.dp, meta)
                                Spacer(Modifier.width(2.dp))
                                Txt(t.views, size = 12.sp, color = meta)
                            }
                        }
                        val gateHint = LocalThreadHint.current(t.tid)
                        if (!gateHint.isNullOrBlank()) {
                            ThreadGateHint(t.tid)
                        } else if (t.thumbs.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            ThumbsGrid(t.thumbs, onImage)
                        }
                    }
                }
            }
            if (page != null && page.pageCount > 1) {
                item {
                    PagerRow(page.pageNo, page.pageCount, page.pages, onLoad)
                }
            }
        }
        ListPullIndicator(
            pullPx = pull,
            thresholdPx = thresholdPx,
            indicatorPx = indicatorPx,
            refreshing = refreshing || searchUpdating,
            topInset = LocalBarInset.current + pullExtra,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

/** 搜索结果为空：给关键词一个明确的落点，不再留白。 */
@Composable
private fun SearchEmptyView(
    query: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    kind: SearchKind = SearchKind.Forum
) {
    val colors = CouiTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 32.dp, end = 32.dp, top = LocalBarInset.current + 32.dp, bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.32f))
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.onSurface.copy(alpha = 0.05f)),
            contentAlignment = Alignment.Center
        ) {
            IconImg(CouiIcons.Outlined.Search, 30.dp, colors.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        Txt(kind.emptyTitle, size = 20.sp, weight = FontWeight.Bold, color = colors.onSurface)
        Spacer(Modifier.height(8.dp))
        if (query.isNotBlank()) {
            Txt(
                "“$query”没有匹配到结果。",
                size = 13.sp,
                color = colors.onSurfaceVariant,
                align = TextAlign.Center
            )
        }
        Spacer(Modifier.height(4.dp))
        Txt(
            "换个关键词试试，或检查是不是被屏蔽词隐藏了。",
            size = 12.sp,
            color = colors.onSurfaceVariant,
            align = TextAlign.Center,
            lineHeight = 1.55f
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("重新搜索", onRetry, primary = true)
            Pill("返回", onBack, primary = false)
        }
        Spacer(Modifier.weight(0.42f))
    }
}

/** 下拉距离来自列表位移，圆圈只是跟着这段位移走。 */
private fun rubberPull(current: Float, delta: Float, max: Float): Float {
    val t = (current / max).coerceIn(0f, 1f)
    val resistance = (0.65f * (1f - t * t)).coerceAtLeast(0.16f)
    return (current + delta * resistance).coerceIn(0f, max)
}

@Composable
private fun ListPullIndicator(
    pullPx: Float,
    thresholdPx: Float,
    indicatorPx: Float,
    refreshing: Boolean,
    topInset: Dp = LocalBarInset.current,
    modifier: Modifier = Modifier
) {
    val colors = CouiTheme.colorScheme
    val fraction = (pullPx / thresholdPx).coerceIn(0f, 1f)
    val spinTransition = rememberInfiniteTransition()
    val spin by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing))
    )
    val alpha = if (refreshing) 1f else (pullPx / (thresholdPx * 0.35f)).coerceIn(0f, 1f)
    if (alpha <= 0f) return
    Box(
        modifier
            .padding(top = topInset)
            .offset { androidx.compose.ui.unit.IntOffset(0, (pullPx - indicatorPx).roundToInt()) }
            .graphicsLayer { this.alpha = alpha }
            .size(32.dp)
            .background(colors.surface, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(16.dp)) {
            drawArc(
                color = if (refreshing || fraction >= 1f) colors.accent else colors.onSurfaceVariant,
                startAngle = if (refreshing) spin else -90f,
                sweepAngle = if (refreshing) 270f else 32f + 250f * fraction,
                useCenter = false,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun ThumbsGrid(thumbs: List<Any>, onImage: ((String) -> Unit)? = null, dim: Boolean = false) {
    // 点击图集统一使用「远程 URL 或 file://」字符串；本地 File 也要能点开大图并在查看器里横划。
    val keys = remember(thumbs) {
        thumbs.map { u ->
            when (u) {
                is String -> u
                is File -> Uri.fromFile(u).toString()
                else -> u.toString()
            }
        }
    }
    SideEffect { if (onImage != null) PreviewGallery.register(keys) }
    val items9 = thumbs.take(9)
    val shape = RoundedCornerShape(10.dp)
    val dimMod = Modifier.graphicsLayer { alpha = if (dim) 0.62f else 1f }
    fun clickAt(index: Int): (() -> Unit)? =
        onImage?.let { open -> { open(keys.getOrElse(index) { "" }) } }
    when {
        items9.size == 1 -> NetImage(
            url = items9[0],
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .then(dimMod)
                .clip(shape),
            onClick = clickAt(0),
            crop = true
        )
        items9.size <= 3 -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items9.forEachIndexed { i, u ->
                NetImage(
                    url = u,
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .then(dimMod)
                        .clip(shape),
                    onClick = clickAt(i),
                    crop = true
                )
            }
        }
        else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items9.chunked(3).forEachIndexed { rowIdx, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEachIndexed { colIdx, u ->
                        NetImage(
                            url = u,
                            modifier = Modifier
                                .weight(1f)
                                .height(96.dp)
                                .then(dimMod)
                                .clip(shape),
                            onClick = clickAt(rowIdx * 3 + colIdx),
                            crop = true
                        )
                    }
                    repeat(3 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PagerRow(pageNo: Int, pageCount: Int, pages: List<Pair<Int, String>>, onLoad: (String, NavArrival) -> Unit) {
    val colors = CouiTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val byNo = pages.toMap()
        val shown = ArrayList<Int>()
        if (pageCount <= 8) {
            for (n in 1..pageCount) shown.add(n)
        } else {
            val start = (pageNo - 3).coerceIn(1, (pageCount - 6).coerceAtLeast(1))
            for (n in start until (start + 7).coerceAtMost(pageCount)) shown.add(n)
            if (pageCount !in shown) shown.add(pageCount)
        }
        shown.forEachIndexed { idx, n ->
            // 当前页附近的连续页码与尾页之间补省略号，避免出现「7」「71」紧挨着。
            if (idx > 0 && n > shown[idx - 1] + 1) {
                Box(
                    Modifier.size(width = 20.dp, height = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Txt("…", size = 14.sp, color = colors.onSurfaceVariant)
                }
            }
            val url = byNo[n] ?: return@forEachIndexed
            Box(
                Modifier
                    .padding(horizontal = 2.dp)
                    .size(width = 34.dp, height = 32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (n == pageNo) colors.accent else colors.container)
                    .clickable { onLoad(url, NavArrival.InPlace) },
                contentAlignment = Alignment.Center
            ) {
                Txt(n.toString(), size = 13.sp, color = if (n == pageNo) colors.onAccent else colors.onSurfaceVariant)
            }
        }
    }
}

// ---------------- 帖子页 ----------------

/** 投票按钮：正在提交、成功后拉结果、空闲。 */
enum class VoteUi { Submitting, Fetching, Idle }

@Composable
private fun PollCard(
    poll: ThreadPoll,
    onVote: (ThreadPoll, List<String>, (VoteUi) -> Unit) -> Unit,
    onImage: (String) -> Unit,
    onPlaced: (Float) -> Unit = {}
) {
    val colors = CouiTheme.colorScheme
    val picked = remember(poll) { mutableStateListOf<String>() }
    var phase by remember(poll) { mutableStateOf(VoteUi.Idle) }
    val busy = phase != VoteUi.Idle
    fun toggle(id: String) {
        if (!poll.canVote || busy || id.isEmpty()) return
        if (!poll.multiple) {
            picked.clear()
            picked.add(id)
            return
        }
        if (picked.contains(id)) {
            picked.remove(id)
            return
        }
        if (poll.maxChoices > 0 && picked.size >= poll.maxChoices) return
        picked.add(id)
    }
    Column(Modifier.fillMaxWidth().onGloballyPositioned { onPlaced(it.positionInParent().y) }) {
        Txt(
            poll.summary.ifBlank { if (poll.multiple) "多选投票" else "单选投票" },
            size = 13.sp,
            weight = FontWeight.SemiBold,
            color = colors.onSurface
        )
        if (poll.timer.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Txt(poll.timer, size = 12.sp, color = colors.onSurfaceVariant)
        }
        val imageCount = poll.options.count { !it.image.isNullOrBlank() }
        // 有的选项只有文字（占位图会被丢掉）。只要有两张真图，就和文字项排进同一张网格。
        if (imageCount >= 2) {
            PollImageGrid(poll, picked, busy, ::toggle, onImage)
        } else poll.options.forEach { opt ->
            val on = picked.contains(opt.id)
            val result = opt.percent != null || opt.votes != null
            Spacer(Modifier.height(4.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (on) colors.accent.copy(alpha = 0.10f) else Color.Transparent)
                    .clickable(enabled = poll.canVote && !busy && opt.id.isNotEmpty()) { toggle(opt.id) }
                    .padding(vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (poll.canVote && opt.id.isNotEmpty()) {
                        PollMark(on = on, multiple = poll.multiple)
                        Spacer(Modifier.width(8.dp))
                    }
                    Txt(
                        opt.text,
                        modifier = Modifier.weight(1f),
                        size = 14.sp,
                        color = colors.onSurface,
                        lineHeight = 1.35f
                    )
                    if (result) {
                        val bits = ArrayList<String>()
                        opt.percent?.let { bits.add(formatPercent(it)) }
                        opt.votes?.let { bits.add(it.toString() + " 票") }
                        Spacer(Modifier.width(8.dp))
                        Txt(bits.joinToString("  "), size = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
                opt.image?.let { url ->
                    Spacer(Modifier.height(6.dp))
                    // 列表里也用大图。缩略图长宽比常常和大图不一样，按小图排会把画面裁掉。
                    PollFitImage(url, maxHeight = 200.dp) { onImage(url) }
                }
                if (result) {
                    Spacer(Modifier.height(4.dp))
                    val frac = ((opt.percent ?: 0f) / 100f).coerceIn(0f, 1f)
                    val bar = pollBarColor(opt.color, colors.accent)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.onSurfaceVariant.copy(alpha = 0.16f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac)
                                .background(bar)
                        )
                    }
                }
            }
        }
        if (poll.note.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Txt(poll.note, size = 12.sp, color = colors.onSurfaceVariant)
        }
        if (poll.canVote) {
            Spacer(Modifier.height(8.dp))
            val ready = picked.isNotEmpty() && !busy
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (ready) colors.accent else colors.accent.copy(alpha = 0.35f))
                    .clickable(enabled = ready) {
                        phase = VoteUi.Submitting
                        onVote(poll, picked.toList()) { phase = it }
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Txt(
                    when (phase) {
                        VoteUi.Submitting -> "正在提交"
                        VoteUi.Fetching -> "正在获取投票结果"
                        VoteUi.Idle -> "投票"
                    },
                    size = 14.sp,
                    weight = FontWeight.SemiBold,
                    color = colors.onAccent
                )
            }
        }
    }
}

/** 带图投票：按可用宽度除以单格最小宽度决定列数。图按原比例缩小，不裁切。 */
@Composable
private fun PollImageGrid(
    poll: ThreadPoll,
    picked: List<String>,
    busy: Boolean,
    onToggle: (String) -> Unit,
    onImage: (String) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        val gap = 8.dp
        val minCell = 140.dp
        val cols = ((maxWidth + gap) / (minCell + gap)).toInt()
            .coerceAtLeast(1)
            .coerceAtMost(poll.options.size.coerceAtLeast(1))
        val cell = (maxWidth - gap * (cols - 1)) / cols
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            poll.options.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { opt ->
                        PollImageCell(
                            opt, cell, picked.contains(opt.id),
                            poll.canVote && !busy && opt.id.isNotEmpty(),
                            poll.multiple,
                            onToggle, onImage
                        )
                    }
                    repeat(cols - row.size) { Spacer(Modifier.width(cell)) }
                }
            }
        }
    }
}

@Composable
private fun PollImageCell(
    opt: PollOption,
    width: androidx.compose.ui.unit.Dp,
    on: Boolean,
    canToggle: Boolean,
    multiple: Boolean,
    onToggle: (String) -> Unit,
    onImage: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    val result = opt.percent != null || opt.votes != null
    Column(
        Modifier
            .width(width)
            .clip(RoundedCornerShape(8.dp))
            .background(if (on) colors.accent.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(enabled = canToggle) { onToggle(opt.id) }
            .padding(4.dp)
    ) {
        opt.image?.let { url ->
            PollFitImage(url, maxHeight = 168.dp) { onImage(url) }
            Spacer(Modifier.height(4.dp))
        }
        // 圆点跟选项文字同一行。没有图的项（「其他」）也不能把圆点单独堆在文字上面。
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canToggle) {
                PollMark(on = on, multiple = multiple)
                Spacer(Modifier.width(6.dp))
            }
            Txt(
                opt.text,
                modifier = Modifier.weight(1f),
                size = 12.sp,
                color = colors.onSurface,
                maxLines = 2,
                lineHeight = 1.3f
            )
        }
        if (result) {
            val bits = ArrayList<String>()
            opt.percent?.let { bits.add(formatPercent(it)) }
            opt.votes?.let { bits.add(it.toString() + " 票") }
            Spacer(Modifier.height(2.dp))
            Txt(bits.joinToString("  "), size = 11.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(3.dp))
            val frac = ((opt.percent ?: 0f) / 100f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.onSurfaceVariant.copy(alpha = 0.16f))
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .background(pollBarColor(opt.color, colors.accent))
                )
            }
        }
    }
}

/** 整张图缩进格子里，高度随原比例走，超过上限就一起缩小，不裁掉画面。 */
@Composable
private fun PollFitImage(url: String, maxHeight: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val longPress = LocalImageLongPress.current
    var ratio by remember(url) { mutableStateOf(0.75f) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val natural = maxWidth / ratio.coerceAtLeast(0.2f)
        val capped = natural > maxHeight
        val w = if (capped) maxHeight * ratio else maxWidth
        val h = if (capped) maxHeight else natural
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = ImageStore.local(preferHttps(url)) ?: ImageStore.local(url) ?: preferHttps(url),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onSuccess = { st ->
                    val d = st.result.drawable
                    if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                        ratio = d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()
                    }
                },
                modifier = Modifier
                    .width(w)
                    .height(h)
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = { longPress(url) }
                    )
            )
        }
    }
}

@Composable
private fun PollMark(on: Boolean, multiple: Boolean) {
    val colors = CouiTheme.colorScheme
    val shape = if (multiple) RoundedCornerShape(4.dp) else CircleShape
    Box(
        Modifier
            .size(18.dp)
            .clip(shape)
            .border(1.5.dp, if (on) colors.accent else colors.onSurfaceVariant, shape)
            .background(if (on && multiple) colors.accent else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        if (on && multiple) {
            Txt("✓", size = 11.sp, color = colors.onAccent)
        } else if (on) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(colors.accent))
        }
    }
}

private fun pollBarColor(hex: String?, fallback: Color): Color {
    val h = hex?.trim()?.removePrefix("#") ?: return fallback
    if (h.length != 6) return fallback
    val v = h.toLongOrNull(16) ?: return fallback
    return Color(0xFF000000L or v)
}

private fun formatPercent(p: Float): String {
    val rounded = kotlin.math.round(p * 10f) / 10f
    return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() + "%" else rounded.toString() + "%"
}

/** 日志详情：把日志解析成 ThreadPage 后直接复用帖子详情页的骨架、正文卡片和评论列表。 */
@Composable
private fun BlogDetailView(
    vm: ProfileViewModel?,
    url: String,
    onRetry: () -> Unit,
    onDump: () -> Unit,
    onLogin: () -> Unit,
    onBack: (() -> Unit)?,
    onOpenSite: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenBrowser: () -> Unit,
    onExternal: (String) -> Unit,
    onImage: (String) -> Unit,
    onOpenProfile: (String, String) -> Unit,
    blockedUsers: List<BlockedUser> = emptyList()
) {
    val page = vm?.blogPage?.takeIf { vm.blogUrl == url }
    val err = vm?.blogError
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    if (page == null && err != null) {
        ErrorView(
            err, onRetry, onDump, onLogin,
            onBack = onBack, onOpenSite = onOpenSite,
            onOpenAccounts = onOpenAccounts, onOpenBrowser = onOpenBrowser
        )
        return
    }
    Crossfade(
        targetState = page != null,
        animationSpec = tween(190, easing = pageMotionEasing),
        label = "blog-body"
    ) { ready ->
        if (!ready || page == null) {
            ThreadPageSkeleton()
        } else {
            ThreadView(
                page = page, loading = false, onLoad = { _, _ -> }, onExternal = onExternal,
                onReply = {}, onRate = {}, onVote = { _, _, _ -> }, onAttach = {},
                onImage = onImage, listState = listState, threadTid = null,
                attachments = emptyList(), attachLoads = emptyMap(), attachTexts = emptyMap(),
                attachFocus = null, onFocusConsumed = {}, onNeedAttachText = {},
                onOpenAttachment = {}, onCopyText = {}, onFreeCopyText = { _, _ -> },
                onOpenProfile = onOpenProfile,
                blockedUsers = blockedUsers
            )
        }
    }
}

@Composable
private fun ThreadView(
    page: ThreadPage?,
    loading: Boolean,
    onLoad: (String, NavArrival) -> Unit,
    onExternal: (String) -> Unit,
    onReply: () -> Unit,
    onRate: (String) -> Unit,
    onVote: (ThreadPoll, List<String>, (VoteUi) -> Unit) -> Unit,
    rateBusy: Boolean = false,
    onAttach: (AttachItem) -> Unit,
    onImage: (String) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    threadTid: Long?,
    attachments: List<AttachmentStore.Entry>,
    attachLoads: Map<String, AttachLoad>,
    attachTexts: Map<String, String>,
    attachFocus: String?,
    onFocusConsumed: () -> Unit,
    onNeedAttachText: (String) -> Unit,
    onOpenAttachment: (AttachmentStore.Entry) -> Unit,
    onCopyText: (String) -> Unit,
    onFreeCopyText: (String, String) -> Unit,
    onOpenProfile: (String, String) -> Unit = { _, _ -> },
    blockedUsers: List<BlockedUser> = emptyList(),
    onFloorSend: (String, String, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, done -> done(false, "") },
    postStandard: Boolean = false,
    swipe: ThreadSwipeDeps = ThreadSwipeDeps(),
) {
    val colors = CouiTheme.colorScheme
    val swipeState = LocalThreadSwipeState.current
    val openTag = LocalOpenTag.current
    val attachOffsets = remember { androidx.compose.runtime.mutableStateMapOf<String, Float>() }
    val pollTop = remember { androidx.compose.runtime.mutableFloatStateOf(-1f) }
    var pollJump by remember { mutableStateOf(0) }
    val focusTopPx = with(androidx.compose.ui.platform.LocalDensity.current) { 84.dp.toPx() }
    val cardPadPx = with(androidx.compose.ui.platform.LocalDensity.current) { 14.dp.toPx() }
    LaunchedEffect(attachFocus) {
        val key = attachFocus ?: return@LaunchedEffect
        val idx = page?.posts?.indexOfFirst { p ->
            p.attachments.any { attachKey(threadTid, it.name) == key }
        } ?: -1
        if (idx >= 0) {
            val itemIndex = idx + 1
            // 购买成功/下载完成后不要再从顶部「动画滚过去」：那会先闪回整帖开头。
            // 用已知的附件块偏移直接定位，保证一次到位、不经过顶部。
            val off = attachOffsets[key]
            if (off != null) {
                listState.scrollToItem(itemIndex, (off - focusTopPx).toInt().coerceAtLeast(0))
            } else {
                // 首帧还没量到偏移（比如刚从附件管理跳进来）：先定位帖子，下一帧再补精确偏移
                listState.scrollToItem(itemIndex)
                delay(90)
                val measured = attachOffsets[key]
                if (measured != null) {
                    listState.scrollToItem(
                        itemIndex,
                        (measured - focusTopPx).toInt().coerceAtLeast(0)
                    )
                }
            }
        }
        onFocusConsumed()
    }
    JumpToPostEffect(page, listState)
    LaunchedEffect(pollJump) {
        if (pollJump == 0 || page?.poll == null) return@LaunchedEffect
        val y = pollTop.floatValue
        if (y >= 0f) {
            listState.scrollToItem(1, (y + cardPadPx - focusTopPx).toInt().coerceAtLeast(0))
        } else {
            listState.scrollToItem(1)
            delay(90)
            val measured = pollTop.floatValue
            if (measured >= 0f) {
                listState.scrollToItem(1, (measured + cardPadPx - focusTopPx).toInt().coerceAtLeast(0))
            }
        }
    }
    // 翻页后回到顶部
    var seenThreadPage by remember { mutableStateOf(-1) }
    LaunchedEffect(page?.pageNo) {
        val no = page?.pageNo ?: return@LaunchedEffect
        val prev = seenThreadPage
        seenThreadPage = no
        if (prev < 0 || prev == no || attachFocus != null || ThreadJump.postFocus != null) return@LaunchedEffect
        listState.scrollToItem(0)
    }
    val floorOwner = remember(threadTid) { Any() }
    DisposableEffect(floorOwner) {
        onDispose { FloorReplyUi.close(floorOwner) }
    }
    fun openFloorComposer(pid: String, uid: String, target: String) {
        FloorReplyUi.show(floorOwner, pid, uid, target, onFloorSend)
    }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val swipeThresholdPx = with(androidx.compose.ui.platform.LocalDensity.current) { 88.dp.toPx() }
    val latestSwipe by rememberUpdatedState(swipe)
    val latestSwipeState by rememberUpdatedState(swipeState)
    val swipeScope = rememberCoroutineScope()
    // 楼层内所有附件（含正文内插入的附件）共用同一套卡片与下载状态。
    val renderAttachment: @Composable (AttachItem) -> Unit = { at ->
        val key = attachKey(threadTid, at.name)
        val load = attachLoads[key]
        val entry = attachments.firstOrNull {
            it.tid == (threadTid ?: 0L) && it.name == at.name.trim()
        }
        val txt = attachTexts[key]
        val downloaded = entry != null || load?.done == true
        Column(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { attachOffsets[key] = it.positionInParent().y }
        ) {
            if (downloadTxt(entry, txt, key, downloaded, onNeedAttachText)) {
                // txt：正文直接替换附件区内容
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(postInsetCardColor())
                        .padding(10.dp)
                ) {
                    Txt(at.name, size = 13.sp, weight = FontWeight.Medium, color = colors.accent)
                    Spacer(Modifier.height(6.dp))
                    LinkifiedText(
                        txt.orEmpty(),
                        size = 14.sp,
                        color = colors.onSurface,
                        lineHeight = 1.55f,
                        onOpen = onExternal
                    )
                }
                Spacer(Modifier.height(6.dp))
                AttachActionRow(
                    downloaded = downloaded,
                    txt = txt,
                    onOpen = {
                        entry?.let(onOpenAttachment) ?: onAttach(at)
                    },
                    onCopy = { onCopyText(txt.orEmpty()) },
                    onFree = { onFreeCopyText(at.name, txt.orEmpty()) }
                )
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(postInsetCardColor())
                        .clickable { if (entry != null) onOpenAttachment(entry) else onAttach(at) }
                        .padding(10.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FileTypeIcon(at.name, 22.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Txt(at.name, size = 14.sp, weight = FontWeight.Medium, color = colors.accent)
                                val meta = listOfNotNull(
                                    at.meta.takeIf { it.isNotEmpty() }, at.price
                                ).joinToString("  ")
                                if (meta.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Txt(meta, size = 12.sp, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                        if (load != null && !load.done && !load.failed) {
                            Spacer(Modifier.height(8.dp))
                            CouiSpotlightProgress(load.progress)
                            Spacer(Modifier.height(4.dp))
                            Txt(
                                if (load.failed) "下载失败，点一下重试"
                                else "正在下载 ${(load.progress * 100).toInt()}%",
                                size = 11.sp,
                                color = if (load.failed) Color(0xFFB0392F) else colors.onSurfaceVariant
                            )
                        }
                    }
                }
                if (downloaded) {
                    Spacer(Modifier.height(6.dp))
                    AttachActionRow(
                        downloaded = true,
                        txt = null,
                        onOpen = { entry?.let(onOpenAttachment) ?: onAttach(at) },
                        onCopy = null,
                        onFree = null
                    )
                }
            }
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (swipe.enabled && swipeState != null) Modifier.pointerInput(Unit) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (latestSwipeState?.settling == true) return@awaitEachGesture
                        val startX = down.position.x
                        val startY = down.position.y
                        val pointerId = down.id
                        var dragging = false
                        var handled = false
                        var dir = 0
                        var armed = false
                        fun applyDrag(totalDx: Float) {
                            val st = latestSwipeState ?: return
                            val width = st.pageWidth.coerceAtLeast(1f)
                            val raw = totalDx.coerceIn(-width, width)
                            val nextDir = when {
                                raw > 10f -> -1
                                raw < -10f -> 1
                                else -> 0
                            }
                            if (nextDir == 0) {
                                st.offsetX = 0f
                                st.direction = 0
                                dir = 0
                                armed = false
                            } else {
                                val hasTarget = if (nextDir < 0) latestSwipe.hasPrev else latestSwipe.hasNext
                                st.ownerKey = latestSwipe.currentKey
                                st.offsetX = if (hasTarget) raw else raw * 0.18f
                                st.direction = if (hasTarget) nextDir else 0
                                dir = if (hasTarget) nextDir else 0
                                val nowArmed = hasTarget && kotlin.math.abs(raw) >= swipeThresholdPx
                                if (nowArmed && !armed) {
                                    haptics.performHapticFeedback(
                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                                    )
                                }
                                armed = nowArmed
                                if (hasTarget) {
                                    val url = if (nextDir > 0) latestSwipe.nextUrl else latestSwipe.prevUrl
                                    val title = if (nextDir > 0) latestSwipe.nextTitle else latestSwipe.prevTitle
                                    val targetChanged = st.targetUrl != url
                                    st.targetUrl = url
                                    st.targetTitle = title
                                    if (targetChanged) latestSwipe.onPreview(nextDir)
                                }
                            }
                        }
                        while (true) {
                            val event = awaitPointerEvent(
                                if (dragging) PointerEventPass.Initial else PointerEventPass.Main
                            )
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null) {
                                if (dragging) {
                                    Diag.log(
                                        "swipe",
                                        "cancel pointer gone dx=" + (latestSwipeState?.offsetX?.toInt() ?: 0)
                                    )
                                    latestSwipeState?.reset()
                                    handled = true
                                }
                                break
                            }
                            if (!change.pressed) {
                                if (dragging) {
                                    val st = latestSwipeState
                                    val trigger = st != null && armed && dir != 0 &&
                                        kotlin.math.abs(st.offsetX) >= swipeThresholdPx
                                    Diag.log(
                                        "swipe",
                                        "release trigger=$trigger dir=$dir dx=" + (st?.offsetX?.toInt() ?: 0)
                                    )
                                    handled = true
                                    if (st != null) {
                                        val releaseDir = dir
                                        val releaseTrigger = trigger
                                        val releaseSwipe = latestSwipe
                                        st.settling = true
                                        st.direction = if (releaseTrigger) releaseDir else st.direction
                                        swipeScope.launch {
                                            if (releaseTrigger) {
                                                val target = if (releaseDir > 0) -st.pageWidth else st.pageWidth
                                                animate(
                                                    st.offsetX, target, 0f,
                                                    tween<Float>(240, easing = pageMotionEasing)
                                                ) { v, _ -> st.offsetX = v }
                                                val callback = if (releaseDir < 0) releaseSwipe.onPrev else releaseSwipe.onNext
                                                val releaseOwner = st.ownerKey
                                                if (callback()) {
                                                    // 路由替换的 140ms 交叉淡入期间保留旧页的邻帖预览垫底，
                                                    // 等新页完全盖住后再由根作用域清状态，避免旧页回弹造成闪一下。
                                                    st.resetLater(releaseOwner, 180L)
                                                } else {
                                                    val from = st.offsetX
                                                    animate(
                                                        from, 0f, 0f,
                                                        tween<Float>(180, easing = pageMotionEasing)
                                                    ) { v, _ -> st.offsetX = v }
                                                    st.reset()
                                                }
                                            } else {
                                                animate(
                                                    st.offsetX, 0f, 0f,
                                                    tween<Float>(220, easing = pageMotionEasing)
                                                ) { v, _ -> st.offsetX = v }
                                                st.reset()
                                            }
                                        }
                                    }
                                }
                                break
                            }
                            if (!dragging && change.isConsumed) break
                            // 详情页跟手平移是 drawWithContent 绘制位移，不改节点坐标系，
                            // 这里的局部 x 就是稳定的屏幕位移，不会越滑越回弹。
                            val dx = change.position.x - startX
                            val dy = change.position.y - startY
                            if (!dragging) {
                                if (kotlin.math.abs(dx) >= touchSlop &&
                                    kotlin.math.abs(dx) >= kotlin.math.abs(dy)
                                ) {
                                    val st = latestSwipeState
                                    if (st == null || !latestSwipe.enabled) break
                                    dragging = true
                                    dir = 0
                                    armed = false
                                    st.ownerKey = latestSwipe.currentKey
                                    st.offsetX = 0f
                                    st.direction = 0
                                    st.targetUrl = ""
                                    st.targetTitle = ""
                                    st.settling = false
                                    Diag.log("swipe", "start dx=" + dx.toInt())
                                    change.consume()
                                    applyDrag(dx)
                                } else if (kotlin.math.abs(dy) >= touchSlop) {
                                    break
                                }
                            } else {
                                change.consume()
                                applyDrag(dx)
                            }
                        }
                        if (dragging && !handled) {
                            latestSwipeState?.let { st ->
                                Diag.log("swipe", "cancel loop dx=" + st.offsetX.toInt())
                                st.reset()
                            }
                        }
                    }
                } else Modifier
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),

        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp + LocalBarInset.current, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val p = page ?: return@LazyColumn
        item {
            CardBox {
                SelectableTextContainer {
                Column {
                    if (!p.typeName.isNullOrEmpty() || p.poll != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!p.typeName.isNullOrEmpty()) {
                                val tagUrl = p.typeUrl.ifBlank {
                                    p.forumUrl?.let { Site.boardListUrl(it) }.orEmpty()
                                }
                                val tagTitle = if (p.typeUrl.contains("typeid=") && !p.typeName.isNullOrBlank() &&
                                    !p.forumTitle.isNullOrBlank() && p.forumTitle != p.typeName
                                ) {
                                    p.forumTitle + " · " + p.typeName
                                } else {
                                    p.forumTitle.ifBlank { p.typeName.orEmpty() }
                                }
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.accent.copy(alpha = 0.14f))
                                        .then(
                                            if (tagUrl.isNotBlank()) {
                                                // 先登记标签位置，板块页从被点中的标签展开。
                                                Modifier.tapSpot(boardBoundsKey(tagUrl)) { openTag(tagUrl, tagTitle) }
                                            } else Modifier
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) { Txt(p.typeName, size = 11.sp, color = colors.accent) }
                            }
                            if (p.poll != null) {
                                if (!p.typeName.isNullOrEmpty()) Spacer(Modifier.width(6.dp))
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.accent.copy(alpha = 0.14f))
                                        .clickable { pollJump++ }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) { Txt("投票", size = 11.sp, color = colors.accent) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Txt(p.subject, size = 18.sp, weight = FontWeight.Bold, color = colors.onSurface)
                }
                }
            }
        }
        itemsIndexed(p.posts, key = { i, _ -> i }) { idx, post ->
            // 分页时只有第 1 页第一楼是楼主；第 2 页首楼仍是普通回复，不能漏折叠。
            val isOpPost = idx == 0 && p.pageNo == 1
            val blocked = BlockStore.isBlocked(blockedUsers, post.authorUid, post.author)
            var reveal by remember(post.pid, post.author, blocked) { mutableStateOf(false) }
            if (blocked && !reveal) {
                CardBox(onClick = { reveal = true }, boundsKey = null) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.onSurfaceVariant.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Txt("已屏蔽", size = 11.sp, color = colors.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Txt(
                            if (isOpPost) "${post.author} 的帖子已折叠" else "${post.author} 的回复已折叠",
                            modifier = Modifier.weight(1f),
                            size = 12.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (post.floor.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Txt(post.floor, size = 11.sp, color = colors.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Txt("展开", size = 12.sp, color = colors.accent)
                    }
                }
            } else {
            CardBox {
                val floor = post.floorThread
                val hasFloorComments = floor?.comments?.isNotEmpty() == true
                Column {
                    if (blocked) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Txt(
                                if (isOpPost) "已屏蔽用户「${post.author}」的帖子"
                                else "已屏蔽用户「${post.author}」的回复",
                                modifier = Modifier.weight(1f),
                                size = 11.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Txt(
                                "收起",
                                size = 12.sp,
                                color = colors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { reveal = false }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    // 作者行
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val openAuthor: () -> Unit = {
                            if (post.authorUid.isNotBlank()) onOpenProfile(post.authorUid, post.author)
                        }
                        if (!post.avatar.isNullOrEmpty()) {
                            AsyncImage(
                                model = post.avatar,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp).clip(CircleShape).then(
                                    if (post.authorUid.isNotBlank())
                                        Modifier.tapSpot(profileBoundsKey(post.authorUid)) { openAuthor() }
                                    else Modifier
                                )
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Txt(
                                    post.author, size = 14.sp, weight = FontWeight.SemiBold, color = colors.onSurface,
                                    maxLines = 1,
                                    modifier = if (post.authorUid.isNotBlank())
                                        Modifier.weight(1f, fill = false).clip(RoundedCornerShape(6.dp))
                                            .tapSpot(profileBoundsKey(post.authorUid)) { openAuthor() }
                                    else Modifier
                                )
                                if (post.authorLevel.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    Txt(post.authorLevel, size = 10.sp, color = colors.accent, maxLines = 1)
                                }
                            }
                            if (post.time.isNotBlank()) {
                                Txt(post.time, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        if (post.pid.isNotEmpty() && floor != null) {
                            Box(
                                Modifier
                                    .padding(end = 6.dp)
                                    .clip(RoundedCornerShape(0.dp))
                                    .clickable { openFloorComposer(floor.pid, "0", post.author) }
                            ) { Txt("回复", size = 12.sp, color = colors.accent) }
                        }
                        if (post.pid.isNotEmpty()) {
                            if (rateBusy) {
                                Txt(
                                    "处理中",
                                    modifier = Modifier.padding(end = 6.dp),
                                    size = 12.sp,
                                    color = colors.onSurfaceVariant
                                )
                            } else {
                                Box(
                                    Modifier
                                        .padding(end = 6.dp)
                                        .clip(RoundedCornerShape(0.dp))
                                        .clickable { onRate(post.pid) }
                                ) { Txt("评分", size = 12.sp, color = colors.accent) }
                            }
                        }
                        if (post.floor.isNotEmpty()) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.accent.copy(alpha = 0.12f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) { Txt(post.floor, size = 11.sp, color = colors.accent) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SelectableTextContainer {
                    Column {
                    // 正文：按论坛 HTML 还原颜色、字号、对齐、引用、表格、列表等。
                    // 正文内插入的附件就地渲染为附件卡片，其内部重复的附件名/下载次数文本已被解析器忽略。
                    val inlineAttachmentUrls = remember(post.blocks) {
                        PostHtml.attachmentUrls(post.blocks).toSet()
                    }
                    val tailAttachments = post.attachments.filter { it.url !in inlineAttachmentUrls }
                    CompositionLocalProvider(
                        LocalPostAttachments provides post.attachments.associateBy { it.url },
                        LocalPostAttachmentRenderer provides renderAttachment
                    ) {
                        PostBlocks(post.blocks, onImage, onExternal, standard = postStandard)
                    }
                    // 文末只保留未插入正文的附件，避免同一附件重复出现。
                    if (tailAttachments.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Txt("附件", size = 12.sp, weight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                        tailAttachments.forEach { at ->
                            Spacer(Modifier.height(6.dp))
                            renderAttachment(at)
                        }
                    }
                    if (idx == 0) {
                        p.poll?.let { poll ->
                            Spacer(Modifier.height(12.dp))
                            PollCard(poll, onVote, onImage) { y -> pollTop.floatValue = y }
                        }
                    }
                    // 评分
                    post.rating?.let { r ->
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Txt("评分 ${r.people} 人", size = 12.sp, color = colors.onSurfaceVariant)
                            Spacer(Modifier.width(10.dp))
                            Txt(r.parts.joinToString("  "), size = 12.sp, color = colors.accent)
                        }
                    }
                    if (floor != null && hasFloorComments) {
                        Spacer(Modifier.height(10.dp))
                        FloorBox(
                            floor = floor,
                            onOpenProfile = onOpenProfile,
                            onExternal = onExternal,
                            onReply = { c -> openFloorComposer(floor.pid, c.uid, c.author) }
                        )
                    }
                    if (post.signature.isNotEmpty()) {
                        PostSignature(post.signature, onImage, onExternal, standard = postStandard)
                    }
                    }
                    }
                }
            }
            }
        }
        if (p.pageCount > 1) {
            item { PagerRow(p.pageNo, p.pageCount, p.pages, onLoad) }
        }
    }
    val hintDir = if (swipe.enabled && swipeState != null &&
        swipeState.ownerKey == swipe.currentKey && swipeState.direction != 0
    ) swipeState.direction else 0
    if (hintDir != 0 && swipeState != null) {
        ThreadSwipeHint(
            state = swipeState,
            dir = hintDir,
            thresholdPx = swipeThresholdPx,
            modifier = Modifier.align(if (hintDir > 0) Alignment.CenterEnd else Alignment.CenterStart)
        )
    }
    }
}

/** 横滑提示单独成小组合，只让提示文本随 offsetX 重组，避免整页正文每帧跟着重组。 */
@Composable
private fun ThreadSwipeHint(
    state: ThreadSwipeState,
    dir: Int,
    thresholdPx: Float,
    modifier: Modifier = Modifier
) {
    val colors = CouiTheme.colorScheme
    val offset = state.offsetX
    if (offset == 0f) return
    val progress = (kotlin.math.abs(offset) / thresholdPx).coerceIn(0f, 1f)
    val armed = kotlin.math.abs(offset) >= thresholdPx
    val label = if (armed) {
        if (dir > 0) "松手后查看下一帖" else "松手后查看上一帖"
    } else {
        if (dir > 0) "继续滑动查看下一帖" else "继续滑动查看上一帖"
    }
    Box(
        modifier
            .padding(horizontal = 3.dp)
            .graphicsLayer { alpha = progress }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            label.forEach { ch ->
                Txt(ch.toString(), size = 13.sp, color = colors.accent)
            }
        }
    }
}

/** 横滑切帖时紧挨当前页的邻帖详情预览：已加载则画标题与首屏楼层，未加载则用同款详情骨架。 */
@Composable
private fun ThreadPreviewPane(
    page: ThreadPage?,
    title: String,
    postStandard: Boolean,
    onImage: (String) -> Unit,
    onExternal: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    Box(Modifier.fillMaxSize().background(colors.background)) {
        if (page == null) {
            val shift = rememberSkeletonShift()
            Column(
                Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp + LocalBarInset.current),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CardBox {
                    Column(Modifier.fillMaxWidth()) {
                        Txt(
                            title.ifBlank { "帖子" },
                            size = 18.sp, weight = FontWeight.Bold, color = colors.onSurface,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(8.dp))
                        Txt("正在加载帖子详情…", size = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
                repeat(2) {
                    SkeletonCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Bone(Modifier.size(36.dp), shift, CircleShape)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Bone(Modifier.width(96.dp).height(13.dp), shift)
                                Spacer(Modifier.height(6.dp))
                                Bone(Modifier.width(64.dp).height(10.dp), shift)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Bone(Modifier.fillMaxWidth().height(13.dp), shift)
                        Spacer(Modifier.height(8.dp))
                        Bone(Modifier.fillMaxWidth(0.92f).height(13.dp), shift)
                        Spacer(Modifier.height(8.dp))
                        Bone(Modifier.fillMaxWidth(0.68f).height(13.dp), shift)
                    }
                }
            }
        } else {
            val previewState = remember(page) { LazyListState() }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = previewState,
                contentPadding = PaddingValues(
                    start = 12.dp, end = 12.dp,
                    top = 12.dp + LocalBarInset.current, bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CardBox {
                        Column {
                            if (!page.typeName.isNullOrEmpty()) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.accent.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) { Txt(page.typeName, size = 11.sp, color = colors.accent) }
                                Spacer(Modifier.height(6.dp))
                            }
                            Txt(
                                page.subject, size = 18.sp,
                                weight = FontWeight.Bold, color = colors.onSurface
                            )
                        }
                    }
                }
                itemsIndexed(page.posts.take(2), key = { i, _ -> i }) { idx, post ->
                    CardBox {
                        Column(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!post.avatar.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = post.avatar,
                                        contentDescription = null,
                                        modifier = Modifier.size(36.dp).clip(CircleShape)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Txt(
                                            post.author, size = 14.sp,
                                            weight = FontWeight.SemiBold,
                                            color = colors.onSurface, maxLines = 1
                                        )
                                        if (post.authorLevel.isNotBlank()) {
                                            Spacer(Modifier.width(6.dp))
                                            Txt(
                                                post.authorLevel, size = 10.sp,
                                                color = colors.accent, maxLines = 1
                                            )
                                        }
                                    }
                                    if (post.time.isNotBlank()) {
                                        Txt(
                                            post.time, size = 11.sp,
                                            color = colors.onSurfaceVariant, maxLines = 1
                                        )
                                    }
                                }
                                if (post.floor.isNotEmpty()) {
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(colors.accent.copy(alpha = 0.12f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) { Txt(post.floor, size = 11.sp, color = colors.accent) }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            CompositionLocalProvider(
                                LocalPostAttachments provides post.attachments.associateBy { it.url }
                            ) {
                                PostBlocks(
                                    post.blocks, onImage, onExternal,
                                    standard = postStandard
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val FloorTriangleDown: ImageVector by lazy {
    ImageVector.Builder("FloorTriangleDown", 24.dp, 24.dp, 24f, 24f)
        .path(fill = SolidColor(Color.White)) {
            moveTo(6.4f, 9.2f)
            lineTo(17.6f, 9.2f)
            lineTo(12f, 16.1f)
            close()
        }
        .build()
}

private val FloorTriangleUp: ImageVector by lazy {
    ImageVector.Builder("FloorTriangleUp", 24.dp, 24.dp, 24f, 24f)
        .path(fill = SolidColor(Color.White)) {
            moveTo(6.4f, 14.8f)
            lineTo(17.6f, 14.8f)
            lineTo(12f, 7.9f)
            close()
        }
        .build()
}

@Composable
private fun FloorBox(
    floor: FloorThread,
    onOpenProfile: (String, String) -> Unit,
    onExternal: (String) -> Unit,
    onReply: (FloorComment) -> Unit,
) {
    val colors = CouiTheme.colorScheme
    var open by remember(floor.pid) { mutableStateOf(true) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.onSurface.copy(alpha = 0.045f))
            .padding(10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = floor.comments.isNotEmpty()) { open = !open },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt(
                if (floor.count > 0) "楼中楼 ${floor.count}" else "楼中楼",
                modifier = Modifier.weight(1f),
                size = 12.sp,
                color = colors.onSurfaceVariant
            )
            if (floor.comments.isNotEmpty()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconImg(
                        if (open) FloorTriangleUp else FloorTriangleDown,
                        16.dp,
                        colors.onSurfaceVariant
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(240, easing = pageMotionEasing), expandFrom = Alignment.Top) +
                fadeIn(tween(180)),
            exit = shrinkVertically(tween(220, easing = pageMotionEasing), shrinkTowards = Alignment.Top) +
                fadeOut(tween(140))
        ) {
            Column(Modifier.fillMaxWidth()) {
            floor.comments.forEach { c ->
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Spacer(Modifier.width(2.dp))
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.onSurface.copy(alpha = 0.08f))
                            .then(
                                if (c.uid.isNotBlank()) Modifier.tapSpot(profileBoundsKey(c.uid)) { onOpenProfile(c.uid, c.author) }
                                else Modifier
                            )
                    ) {
                        if (c.avatar.isNotBlank()) {
                            NetImage(c.avatar, Modifier.fillMaxSize(), crop = true)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 左侧只占回复以外的宽度：用户名按文字本身收窄，真的不够才省略。
                            Row(
                                Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Txt(
                                    c.author,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .then(
                                            if (c.uid.isNotBlank()) Modifier.tapSpot(profileBoundsKey(c.uid)) { onOpenProfile(c.uid, c.author) }
                                            else Modifier
                                        ),
                                    size = 12.sp,
                                    weight = FontWeight.Medium,
                                    color = colors.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (c.time.isNotBlank()) {
                                    Spacer(Modifier.width(8.dp))
                                    Txt(c.time, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                                }
                            }
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onReply(c) }
                                    .padding(start = 10.dp, top = 2.dp, bottom = 2.dp, end = 4.dp)
                            ) {
                                Txt("回复", size = 11.sp, color = colors.accent)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        if (c.blocks.isNotEmpty()) {
                            PostBlocks(c.blocks, onImage = {}, onExternal = onExternal, compact = true)
                        } else if (c.message.isNotBlank()) {
                            Txt(c.message, size = 13.sp, color = colors.onSurface, lineHeight = 1.45f)
                        }
                    }
                }
            }
            }
        }
    }
}

/** 下载进度：COUI 椎光（聚光扫过）动画，扫光颜色跟随系统主题色。 */
@Composable
private fun CouiSpotlightProgress(progress: Float) {
    val colors = CouiTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "downloadSpotlight")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1250, easing = LinearEasing)),
        label = "downloadSpotlightShift"
    )
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
    ) {
        val p = progress.coerceIn(0f, 1f)
        val radius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
        drawRoundRect(colors.onSurfaceVariant.copy(alpha = 0.16f), cornerRadius = radius)
        val width = size.width * p
        if (width <= 0f) return@Canvas
        drawRoundRect(colors.accent.copy(alpha = 0.62f), size = androidx.compose.ui.geometry.Size(width, size.height), cornerRadius = radius)
        val band = (width * 0.55f).coerceAtLeast(28.dp.toPx())
        val start = shift * (width + band) - band
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(
                    colors.accent.copy(alpha = 0f),
                    colors.accent.copy(alpha = 0.95f),
                    colors.accent.copy(alpha = 0f)
                ),
                start = Offset(start, 0f),
                end = Offset(start + band, 0f)
            ),
            size = androidx.compose.ui.geometry.Size(width, size.height),
            cornerRadius = radius
        )
    }
}

@Composable
private fun CouiComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSubmit: () -> Unit,
    backdrop: CouiBackdrop?,
    allowEmpty: Boolean = false,
    enabled: Boolean = true,
    autoFocus: Boolean = true,
    leading: (@Composable () -> Unit)? = null
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val shape = RoundedCornerShape(24.dp)
    val hint = colors.onSurface.copy(alpha = if (dark) 0.30f else 0.26f)
    val input = rememberTextFieldState(value)
    val latestValue = rememberUpdatedState(value)
    val latestChange = rememberUpdatedState(onValueChange)
    LaunchedEffect(value) {
        if (input.text.toString() != value) {
            input.edit {
                replace(0, length, value)
                placeCursorAtEnd()
            }
        }
    }
    LaunchedEffect(input) {
        snapshotFlow { input.text.toString() }.collect { next ->
            if (next != latestValue.value) latestChange.value(next)
        }
    }
    val text = input.text.toString()
    val canSend = enabled && (allowEmpty || text.isNotBlank())
    val field = if (glassAllowed() && backdrop != null) {
        Modifier.drawCouiBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(CapsuleBlurPx) },
            onDrawSurface = {
                drawRect(colors.container.copy(alpha = if (dark) 0.22f else 0.28f))
            }
        )
    } else {
        Modifier.background(colors.container.copy(alpha = 0.45f))
    }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(autoFocus) {
        if (!autoFocus) return@LaunchedEffect
        delay(80)
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 16.dp)
            ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(shape)
                    .then(field)
                    .padding(start = if (leading != null) 8.dp else 16.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(6.dp))
                }
                Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
                    if (text.isEmpty()) {
                        Txt(placeholder, size = 16.sp, color = hint, maxLines = 1)
                    }
                    BasicTextField(
                        state = input,
                        enabled = enabled,
                        textStyle = TextStyle(
                            color = colors.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        onKeyboardAction = { if (canSend) onSubmit() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 22.dp, max = 96.dp).focusRequester(focus)
                    )
                }
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                            enabled = canSend
                        ) { onSubmit() },
                    contentAlignment = Alignment.Center
                ) {
                    IconImg(
                        SendUpVector,
                        24.dp,
                        if (canSend) colors.onSurface else hint
                    )
                }
            }
        }}
    }
}

/** 搜索/回复/评分共用的输入区：有采样源时走 COUI 官方消息输入栏，否则保留同形兜底。 */
@Composable
internal fun CouiMessageField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSubmit: (String) -> Unit,
    backdrop: CouiBackdrop?,
    stateKey: Any? = Unit,
    allowEmpty: Boolean = false,
    enabled: Boolean = true,
    autoFocus: Boolean = true,
    leading: (@Composable () -> Unit)? = null
) {
    // 官方输入栏会跟系统材质开关：关闭时改成不透明底，开启时底部渐变也会收到实色。
    // 搜索、回复、评分都用自己的采样胶囊，透明度不跟那个开关走。
    CouiComposerBar(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        onSubmit = { onSubmit(value) },
        backdrop = backdrop,
        allowEmpty = allowEmpty,
        enabled = enabled,
        autoFocus = autoFocus,
        leading = leading
    )
}

@Composable
private fun ReplyComposer(
    seed: Int,
    initial: String,
    caption: String,
    onCancel: (String) -> Unit,
    onSend: (String) -> Unit,
    backdrop: CouiBackdrop?,
    notice: String = "",
    sending: Boolean = false
) {
    var text by remember(seed) { mutableStateOf(initial) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(seed) { shown = true }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun close() {
        if (sending || !shown) return
        keyboard?.hide()
        focusManager.clearFocus()
        shown = false
        scope.launch {
            delay(240)
            onCancel(text)
        }
    }
    androidx.activity.compose.BackHandler { close() }
    val scrim by animateFloatAsState(if (shown) 0.32f else 0f, tween(220), label = "replyScrim")
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrim))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { close() }
        )
        AnimatedVisibility(
            visible = shown,
            enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeIn(tween(220, delayMillis = 20)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { }
            ) {
                if (caption.isNotBlank() || notice.isNotBlank()) {
                    Column(
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (caption.isNotBlank()) {
                            Txt(
                                caption,
                                size = 12.sp,
                                color = colorsForComposerCaption(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (notice.isNotBlank()) {
                            Txt(
                                notice,
                                size = 12.sp,
                                color = colorsForComposerCaption(),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                CouiMessageField(
                    value = text,
                    onValueChange = { if (!sending) text = it },
                    placeholder = "说点什么…",
                    onSubmit = { t -> if (!sending && t.isNotBlank()) onSend(t.trim()) },
                    backdrop = backdrop,
                    stateKey = seed,
                    enabled = !sending
                )
            }
        }
    }
}

/** 楼中楼回复输入框：与回复 FAB 共用同一套输入栏布局和模糊材质，并在顶部显示回复对象。 */
private class FloorReplyUiState {
    var open by mutableStateOf(false)
        private set
    var seed by mutableIntStateOf(0)
        private set
    var target by mutableStateOf("")
        private set
    var sending by mutableStateOf(false)
        private set
    var notice by mutableStateOf("")
        private set

    private var owner: Any? = null
    private var pid: String = ""
    private var touid: String = "0"
    private var submit: ((String, String, String, (Boolean, String) -> Unit) -> Unit)? = null

    fun show(
        owner: Any,
        pid: String,
        touid: String,
        target: String,
        submit: (String, String, String, (Boolean, String) -> Unit) -> Unit
    ) {
        this.owner = owner
        this.pid = pid
        this.touid = touid
        this.target = target
        this.submit = submit
        sending = false
        notice = ""
        seed += 1
        open = true
    }

    fun submitDraft(expectedSeed: Int, raw: String) {
        if (!open || expectedSeed != seed || sending) return
        val send = submit ?: return
        val text = raw.trim()
        if (text.isEmpty()) {
            notice = "先写一句再发表"
            return
        }
        sending = true
        notice = "正在发表…"
        val pid = pid
        val touid = touid
        send(pid, touid, text) { ok, msg ->
            if (!open || expectedSeed != seed) return@send
            sending = false
            if (ok) {
                close()
            } else {
                notice = msg.ifBlank { "发表失败，请重试" }
            }
        }
    }

    fun close(owner: Any? = null) {
        if (owner != null && owner != this.owner) return
        open = false
        sending = false
        notice = ""
        submit = null
        this.owner = null
        pid = ""
        touid = "0"
        target = ""
    }
}

private val FloorReplyUi = FloorReplyUiState()

@Composable
private fun FloorReplyOverlay(backdrop: CouiBackdrop?) {
    val state = FloorReplyUi
    if (!state.open) return
    val seed = state.seed
    ReplyComposer(
        seed = seed,
        initial = "",
        caption = if (state.target.isNotBlank()) "回复 ${state.target}" else "回复",
        onCancel = { _ -> state.close() },
        onSend = { text -> state.submitDraft(seed, text) },
        backdrop = backdrop,
        notice = state.notice,
        sending = state.sending
    )
}

@Composable
private fun colorsForComposerCaption() = CouiTheme.colorScheme.onSurfaceVariant

@Composable
private fun RateComposer(
    initial: String,
    caption: String,
    fields: List<Triple<String, String, String>>,
    onCancel: (String) -> Unit,
    onSend: (String) -> Unit,
    backdrop: CouiBackdrop?
) {
    val colors = CouiTheme.colorScheme
    var reason by remember { mutableStateOf(initial) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun close() {
        if (!shown) return
        keyboard?.hide()
        focusManager.clearFocus()
        shown = false
        scope.launch {
            delay(240)
            onCancel(reason)
        }
    }
    androidx.activity.compose.BackHandler { close() }
    val scrim by animateFloatAsState(if (shown) 0.32f else 0f, tween(220), label = "rateScrim")
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrim))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { close() }
        )
        AnimatedVisibility(
            visible = shown,
            enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeIn(tween(220, delayMillis = 20)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { }
            ) {
                if (caption.isNotBlank()) {
                    Txt(
                        caption,
                        size = 12.sp,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 4.dp)
                    )
                }
                if (fields.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(fields.groupBy { it.first }.values.toList()) { opts ->
                            val chosen = opts.lastOrNull() ?: return@items
                            RatingChip("${chosen.first}  ${chosen.second}", backdrop)
                        }
                    }
                }
                CouiMessageField(
                    value = reason,
                    onValueChange = { reason = it },
                    placeholder = "评分理由（可留空）",
                    onSubmit = { t -> onSend(t.trim()) },
                    backdrop = backdrop,
                    stateKey = initial,
                    allowEmpty = true
                )
            }
        }
    }
}

/** 评分明细横向胶囊：带模糊材质，当前选项用主题色染色。 */
@Composable
private fun RatingChip(text: String, backdrop: CouiBackdrop?) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val shape = RoundedCornerShape(18.dp)
    val glass = if (BackdropSupportsChip(backdrop)) {
        Modifier.drawCouiBackdrop(
            backdrop = backdrop!!,
            shape = { shape },
            effects = { blur(16.dp.toPx()) },
            onDrawSurface = { drawRect(colors.accent.copy(alpha = if (dark) 0.18f else 0.12f)) }
        )
    } else {
        Modifier.background(colors.accent.copy(alpha = 0.12f))
    }
    Box(
        Modifier
            .height(36.dp)
            .clip(shape)
            .then(glass)
            .border(1.dp, colors.accent.copy(alpha = 0.24f), shape)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Txt(text, size = 12.sp, color = colors.accent, maxLines = 1)
    }
}

@Composable
private fun ReplyDialog(
    seed: Int,
    initial: String,
    caption: String,
    onCancel: (String) -> Unit,
    onSend: (String) -> Unit,
    backdrop: CouiBackdrop?
) {
    ReplyComposer(seed, initial, caption, onCancel, onSend, backdrop)
}

@Composable
private fun RateDialog(
    initial: String,
    caption: String,
    fields: List<Triple<String, String, String>>,
    onCancel: (String) -> Unit,
    onSend: (String) -> Unit,
    backdrop: CouiBackdrop?
) {
    RateComposer(initial, caption, fields, onCancel, onSend, backdrop)
}

/** 回复/评分的状态横幅。进行中和失败都在这里，可左右滑。失败时的按钮也在横幅里。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskFlowBanner(
    task: PostTask,
    blur: PageBlur?,
    blurEnabled: Boolean,
    onAction: (FlowAction) -> Unit,
    onSwipeDismiss: () -> Unit
) {
    val flow = task.flow
    val kindLabel = if (task.kind == PostTaskKind.Reply) "回复" else "评分"
    val colors = CouiTheme.colorScheme
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = offset.value
                alpha = (1f - kotlin.math.abs(offset.value) / 420f).coerceIn(0.15f, 1f)
            }
            .pointerInput(task.id) {
                val threshold = 72.dp.toPx()
                detectHorizontalDragGestures(
                    onDragCancel = {
                        scope.launch { offset.animateTo(0f, tween(180)) }
                    },
                    onDragEnd = {
                        val x = offset.value
                        scope.launch {
                            if (kotlin.math.abs(x) >= threshold) {
                                offset.animateTo(if (x >= 0f) 980f else -980f, tween(160))
                                onSwipeDismiss()
                            } else {
                                offset.animateTo(0f, tween(180))
                            }
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch { offset.snapTo(offset.value + dragAmount) }
                    }
                )
            }
            .clip(shape)
            .frost(
                blur,
                blurEnabled,
                radius = 30f,
                tint = colors.container.copy(alpha = 0.66f),
                fallback = colors.container
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.03f))
                ),
                shape
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Txt(
            kindLabel + " · " + task.title.ifBlank { "帖子" },
            size = 12.sp,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        flow.steps.forEach { step ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepMarkIcon(step.mark)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Txt(
                        step.title,
                        size = 13.sp,
                        weight = FontWeight.Medium,
                        color = when (step.mark) {
                            StepMark.Failed -> Color(0xFFE25C4A)
                            StepMark.Warn -> Color(0xFFC48A2A)
                            StepMark.Pending -> colors.onSurfaceVariant
                            else -> colors.onSurface
                        }
                    )
                    if (step.detail.isNotBlank()) {
                        Spacer(Modifier.height(1.dp))
                        Txt(step.detail, size = 12.sp, color = colors.onSurfaceVariant, lineHeight = 1.4f)
                    }
                }
            }
        }
        val result = flow.result
        if (result != null) {
            Spacer(Modifier.height(6.dp))
            Txt(
                result.title,
                size = 14.sp,
                weight = FontWeight.Bold,
                color = when (result.mark) {
                    StepMark.Failed -> Color(0xFFE25C4A)
                    StepMark.Warn -> Color(0xFFC48A2A)
                    else -> colors.onSurface
                }
            )
            Spacer(Modifier.height(2.dp))
            Txt(result.message, size = 12.sp, color = colors.onSurface, lineHeight = 1.4f)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tertiary = result.tertiary
                if (!tertiary.isNullOrBlank()) {
                    Pill(tertiary, { onAction(result.tertiaryAction) }, primary = false, tonal = true)
                }
                val secondary = result.secondary
                if (!secondary.isNullOrBlank()) {
                    Pill(secondary, { onAction(result.secondaryAction) }, primary = false, tonal = true)
                }
                Pill(result.primary, { onAction(result.action) }, primary = true)
                val trailing = result.trailing
                if (!trailing.isNullOrBlank()) {
                    Pill(trailing, { onAction(result.trailingAction) }, primary = false, tonal = true)
                }
            }
        }
    }
}

/** 登录失效兜底：COUI 原生多操作弹窗（竖排「去登录」「稍后」）。 */
@Composable
private fun LoginExpiredDialog(onLogin: () -> Unit, onDismiss: () -> Unit) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (glassAllowed() && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else null
    val rows = listOf(
        listOf(CouiDialogAction(
            text = "去登录",
            onClick = onLogin,
            style = CouiDialogActionStyle.Primary,
            colors = CouiDialogDefaults.primaryActionColors(colors.accent)
        )),
        listOf(CouiDialogAction(
            text = "稍后",
            onClick = onDismiss,
            style = CouiDialogActionStyle.Secondary
        ))
    )
    com.itos.coui.dialog.Dialog(
        onDismissRequest = onDismiss,
        title = "登录状态已失效",
        message = "站点那边的登录有效期到了，需要重新登录一次才能继续回复、评分和下载附件。",
        actionRows = rows,
        dark = dark,
        backdrop = windowBackdrop,
        material = material,
    )
}

/** 同一窗口里的步骤：未开始、进行中、完成、存疑、失败，结局和按钮跟在最后一步下面。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskFlowView(flow: TaskFlow, onAction: (FlowAction) -> Unit) {
    val colors = CouiTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        flow.steps.forEachIndexed { index, step ->
            Row(Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StepMarkIcon(step.mark)
                    if (index != flow.steps.lastIndex) {
                        Box(
                            Modifier
                                .padding(vertical = 3.dp)
                                .width(1.dp)
                                .height(16.dp)
                                .background(colors.onSurfaceVariant.copy(alpha = 0.35f))
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .padding(bottom = if (index == flow.steps.lastIndex) 0.dp else 8.dp)
                ) {
                    Txt(
                        step.title,
                        size = 14.sp,
                        weight = FontWeight.Medium,
                        color = when (step.mark) {
                            StepMark.Failed -> Color(0xFFE25C4A)
                            StepMark.Warn -> Color(0xFFC48A2A)
                            StepMark.Pending -> colors.onSurfaceVariant
                            else -> colors.onSurface
                        }
                    )
                    if (step.detail.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Txt(step.detail, size = 12.sp, color = colors.onSurfaceVariant, lineHeight = 1.4f)
                    }
                }
            }
        }
        val result = flow.result ?: return@Column
        Spacer(Modifier.height(14.dp))
        Txt(
            result.title,
            size = 15.sp,
            weight = FontWeight.Bold,
            color = when (result.mark) {
                StepMark.Failed -> Color(0xFFE25C4A)
                StepMark.Warn -> Color(0xFFC48A2A)
                else -> colors.onSurface
            }
        )
        Spacer(Modifier.height(4.dp))
        Txt(result.message, size = 13.sp, color = colors.onSurface, lineHeight = 1.45f)
        Spacer(Modifier.height(14.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tertiary = result.tertiary
            if (!tertiary.isNullOrBlank()) {
                Pill(tertiary, { onAction(result.tertiaryAction) }, primary = false, tonal = true)
            }
            val secondary = result.secondary
            if (!secondary.isNullOrBlank()) {
                Pill(secondary, { onAction(result.secondaryAction) }, primary = false, tonal = true)
            }
            Pill(result.primary, { onAction(result.action) }, primary = true)
            val trailing = result.trailing
            if (!trailing.isNullOrBlank()) {
                Pill(trailing, { onAction(result.trailingAction) }, primary = false, tonal = true)
            }
        }
    }
}

@Composable
private fun StepMarkIcon(mark: StepMark) {
    val colors = CouiTheme.colorScheme
    Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
        when (mark) {
            StepMark.Running -> MiniSpinner(14.dp, colors.accent)
            StepMark.Done -> DailyMarkCheck(colors.accent)
            StepMark.Failed -> DailyMarkCross(Color(0xFFE25C4A))
            StepMark.Warn -> Canvas(Modifier.size(14.dp)) {
                val c = Color(0xFFC48A2A)
                val sw = 1.7.dp.toPx()
                drawLine(
                    c,
                    Offset(size.width * 0.5f, size.height * 0.16f),
                    Offset(size.width * 0.5f, size.height * 0.62f),
                    strokeWidth = sw,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawCircle(c, radius = sw * 0.55f, center = Offset(size.width * 0.5f, size.height * 0.82f))
            }
            StepMark.Pending -> Canvas(Modifier.size(14.dp)) {
                drawCircle(
                    color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                    radius = size.minDimension * 0.28f,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }
    }
}

/** 帖子内嵌区域（折叠块、附件）的底色：比帖子外层卡片稍深一档，分别适配亮色、深色与高对比度深色。 */
@Composable
internal fun postInsetCardColor(): Color {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    return when {
        !CouiTheme.isDark -> scheme.surfaceContainerHigh
        scheme.onSurface == Color.White -> scheme.surfaceContainer
        else -> scheme.surfaceContainerHigh
    }
}

@Composable
private fun SpoilerBox(spoiler: Block.Spoiler, onImage: (String) -> Unit, onExternal: (String) -> Unit, standard: Boolean = false) {
    val colors = CouiTheme.colorScheme
    val insetCard = postInsetCardColor()
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(insetCard)
            .padding(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                .clickable { open = !open }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt(if (open) "收起" else spoiler.title, size = 14.sp, weight = FontWeight.Medium, color = colors.accent)
            Spacer(Modifier.width(6.dp))
            Txt(if (open) "▴" else "▾", size = 12.sp, color = colors.accent)
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            PostBlocks(spoiler.blocks, onImage, onExternal, standard = standard)
        }
    }
}

private fun collectImageUrls(blocks: List<Block>): List<String> = PostHtml.imageUrls(blocks)

/** 楼层签名：按手机站样式做成虚线框，标题压在顶边上，避免和正文混在一起。 */
@Composable
private fun PostSignature(
    blocks: List<Block>,
    onImage: (String) -> Unit,
    onExternal: (String) -> Unit,
    standard: Boolean,
) {
    val colors = CouiTheme.colorScheme
    val border = colors.onSurface.copy(alpha = 0.22f)
    Spacer(Modifier.height(14.dp))
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .drawBehind {
                    val stroke = 1.dp.toPx()
                    val inset = stroke / 2f
                    drawRoundRect(
                        color = border,
                        topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(
                            width = stroke,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(5.dp.toPx(), 3.5.dp.toPx()),
                                0f
                            )
                        )
                    )
                }
                .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 10.dp)
        ) {
            PostBlocks(blocks, onImage, onExternal, compact = true, standard = standard)
        }
        Txt(
            "签名",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp)
                .background(colors.container)
                .padding(horizontal = 4.dp),
            size = 10.sp,
            color = colors.onSurfaceVariant
        )
    }
}

/** 当前楼层的附件表与附件卡片渲染器：正文出现 Block.Attachment 时就地复用文末附件卡片。 */
private val LocalPostAttachments = staticCompositionLocalOf<Map<String, AttachItem>> { emptyMap() }
private val LocalPostAttachmentRenderer = staticCompositionLocalOf<(@Composable (AttachItem) -> Unit)?> { null }

@Composable
private fun PostBlocks(
    blocks: List<Block>,
    onImage: (String) -> Unit,
    onExternal: (String) -> Unit,
    compact: Boolean = false,
    standard: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    val paragraphGap = with(LocalDensity.current) { (23.sp * 1.2f).toDp() }
    blocks.forEachIndexed { index, item ->
        if (index > 0) {
            val prev = blocks[index - 1]
            val gap = if (standard && isTextualBlock(prev) && isTextualBlock(item)) paragraphGap
            else if (compact) 8.dp else 10.dp
            Spacer(Modifier.height(gap))
        }
        when (item) {
            is Block.Text -> RichPostText(item, onExternal, standard = standard)
            is Block.Link -> {
                val pUid = profileUidFromText(item.url)
                val linkMod = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .then(
                        if (pUid != null) Modifier.tapSpot(profileBoundsKey(pUid)) { onExternal(item.url) }
                        else Modifier.clickable { onExternal(item.url) }
                    )
                    .padding(horizontal = 2.dp, vertical = 1.dp)
                Txt(
                    item.text,
                    modifier = linkMod,
                    size = 15.sp,
                    color = colors.accent,
                    align = if (standard) TextAlign.Start else null,
                    lineHeight = if (standard) 23f / 15f else 1.55f
                )
            }
            is Block.Image -> PostImage(item, onImage)
            is Block.Attachment -> {
                val at = LocalPostAttachments.current[item.url]
                val render = LocalPostAttachmentRenderer.current
                if (at != null && render != null) {
                    render(at)
                } else {
                    Txt(item.name, size = 14.sp, color = colors.accent)
                }
            }
            is Block.Chip -> PostChip(item, onExternal)
            is Block.Spoiler -> SpoilerBox(item, onImage, onExternal, standard = standard)
            is Block.Quote -> QuoteBox(item, onImage, onExternal, standard = standard)
            is Block.Code -> CodeBox(item.text)
            is Block.Table -> PostTable(item, onImage, onExternal, standard = standard)
            is Block.BulletList -> PostList(item, onImage, onExternal, standard = standard)
            is Block.Notice -> NoticeBox(item, onImage, onExternal, standard = standard)
            is Block.Media -> PostMedia(item, onExternal)
            Block.Rule -> Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .height(1.dp)
                    .background(colors.onSurface.copy(alpha = 0.12f))
            )
            Block.Break -> {}
        }
    }
}

private fun isTextualBlock(block: Block): Boolean = block is Block.Text || block is Block.Link

/** 把正文块按换行拆成段落，并裁剪首尾空白、同步平移样式与行内图片索引。 */
private fun standardParagraphs(block: Block.Text): List<Block.Text> {
    val text = block.text
    if (text.isEmpty()) return listOf(block.copy(text = "", marks = emptyList(), align = PostAlign.Start, images = emptyList()))
    val out = ArrayList<Block.Text>()
    var i = 0
    while (i <= text.length) {
        var end = text.indexOf('\n', i)
        if (end < 0) end = text.length
        var a = i
        while (a < end && text[a].isWhitespace()) a++
        var b = end
        while (b > a && text[b - 1].isWhitespace()) b--
        if (a < b) {
            val marks = block.marks.mapNotNull { m ->
                val s = m.start.coerceAtLeast(a)
                val e = m.end.coerceAtMost(b)
                if (e > s) m.copy(start = s - a, end = e - a) else null
            }
            val images = block.images
                .filter { it.index in a until b }
                .map { it.copy(index = it.index - a) }
            out += Block.Text(text.substring(a, b), marks, PostAlign.Start, images)
        } else if (out.isNotEmpty()) {
            // 标准模式按行拆段时仍留下空行，歌词分段才不会粘在一起。
            out += Block.Text("", emptyList(), PostAlign.Start, emptyList())
        }
        if (end >= text.length) break
        i = end + 1
    }
    while (out.lastOrNull()?.text.isNullOrEmpty() && out.size > 1) out.removeAt(out.lastIndex)
    if (out.isEmpty()) {
        return listOf(Block.Text("", emptyList(), PostAlign.Start, emptyList()))
    }
    return out
}

@Composable
private fun RichPostText(
    block: Block.Text,
    onOpen: (String) -> Unit,
    fillWidth: Boolean = true,
    standard: Boolean = false
) {
    if (standard) {
        val paragraphs = remember(block) { standardParagraphs(block) }
        val gap = with(LocalDensity.current) { (23.sp * 1.2f).toDp() }
        Column(Modifier.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)) {
            paragraphs.forEachIndexed { index, paragraph ->
                if (index > 0) Spacer(Modifier.height(gap))
                if (paragraph.text.isEmpty()) Spacer(Modifier.height(gap))
                else PostTextParagraph(paragraph, onOpen, fillWidth = true, standard = true)
            }
        }
    } else {
        PostTextParagraph(block, onOpen, fillWidth, standard = false)
    }
}

@Composable
private fun PostTextParagraph(
    block: Block.Text,
    onOpen: (String) -> Unit,
    fillWidth: Boolean,
    standard: Boolean
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val accent = colors.accent
    val openLink = rememberUpdatedState(onOpen)
    val layoutState = remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val originState = remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val annotated = remember(block, dark, accent, colors.onSurface, standard) {
        buildPostAnnotated(block, dark, colors.onSurface, accent, standard) { url, start, end ->
            val uid = profileUidFromText(url)
            val layout = layoutState.value
            if (uid != null && layout != null) {
                textRangeBounds(layout, start, end, originState.value)?.let {
                    openSpots[profileBoundsKey(uid)] = it
                }
            }
            openLink.value(url)
        }
    }
    val align = if (standard) TextAlign.Start else when (block.align) {
        PostAlign.Center -> TextAlign.Center
        PostAlign.End -> TextAlign.End
        PostAlign.Start -> TextAlign.Start
    }
    val inline = remember(block.images) {
        block.images.associate { img ->
            img.index.toString() to InlineTextContent(
                Placeholder(
                    width = inlineImageSp(img),
                    height = inlineImageSp(img),
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                NetImage(
                    url = img.url,
                    modifier = Modifier.fillMaxSize(),
                    onIntrinsicWidth = null
                )
            }
        }
    }
    BasicText(
        text = annotated,
        inlineContent = inline,
        modifier = Modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .onGloballyPositioned { originState.value = it.boundsInRoot().topLeft },
        style = TextStyle(
            color = colors.onSurface,
            fontSize = 15.sp,
            lineHeight = 23.sp,
            textAlign = align
        ),
        onTextLayout = { layoutState.value = it }
    )
}

private fun inlineImageSp(img: InlineImage) = when {
    img.width in 1..48 -> img.width.sp
    img.height in 1..48 -> img.height.sp
    else -> 22.sp
}

private fun buildPostAnnotated(
    block: Block.Text,
    dark: Boolean,
    fallback: Color,
    accent: Color,
    standard: Boolean = false,
    onOpen: ((String, Int, Int) -> Unit)? = null,
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    val spots = block.images.sortedBy { it.index }
    for (img in spots) {
        val at = img.index.coerceIn(0, block.text.length)
        if (at > cursor) append(block.text.substring(cursor, at))
        if (at < block.text.length && block.text[at] == '\uFFFC') {
            appendInlineContent(img.index.toString(), "\uFFFC")
            cursor = at + 1
        } else {
            appendInlineContent(img.index.toString(), "\uFFFC")
            cursor = at
        }
    }
    if (cursor < block.text.length) append(block.text.substring(cursor))
    for (m in block.marks) {
        val start = m.start.coerceIn(0, block.text.length)
        val end = m.end.coerceIn(start, block.text.length)
        if (start >= end) continue
        val color = when {
            m.url.isNotEmpty() -> accent
            m.color != 0 -> adaptPostColor(m.color, dark, fallback)
            else -> Color.Unspecified
        }
        val bg = if (m.background != 0) Color(m.background) else Color.Unspecified
        addStyle(
            SpanStyle(
                color = color,
                background = bg,
                fontWeight = if (m.bold) FontWeight.Bold else null,
                fontStyle = if (m.italic) FontStyle.Italic else null,
                fontSize = if (standard) androidx.compose.ui.unit.TextUnit.Unspecified else postFontSize(m.fontSize),
                textDecoration = when {
                    m.url.isNotEmpty() || m.underline -> TextDecoration.Underline
                    m.strike -> TextDecoration.LineThrough
                    else -> null
                }
            ),
            start,
            end
        )
        if (m.url.isNotEmpty()) {
            addStringAnnotation("url", m.url, start, end)
            addLink(
                LinkAnnotation.Url(
                    m.url,
                    TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)),
                    LinkInteractionListener { onOpen?.invoke(m.url, start, end) }
                ),
                start,
                end
            )
        }
    }
}

private fun postFontSize(size: Int) = when (size) {
    1 -> 12.sp
    2 -> 13.sp
    3 -> 15.sp
    4 -> 17.sp
    5 -> 20.sp
    6 -> 24.sp
    7 -> 28.sp
    else -> androidx.compose.ui.unit.TextUnit.Unspecified
}

/** 帖子里常见纯黑/深灰字，深色模式下改跟主题正文色，避免看不见。 */
private fun adaptPostColor(argb: Int, dark: Boolean, fallback: Color): Color {
    val c = Color(argb)
    val lum = c.luminance()
    if (dark && lum < 0.18f) return fallback
    if (!dark && lum > 0.88f) return fallback
    return c
}

@Composable
private fun QuoteBox(quote: Block.Quote, onImage: (String) -> Unit, onExternal: (String) -> Unit, standard: Boolean = false) {
    val colors = CouiTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.card)
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(colors.accent.copy(alpha = 0.7f))
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            PostBlocks(quote.blocks, onImage, onExternal, compact = true, standard = standard)
        }
    }
}

@Composable
private fun CodeBox(text: String) {
    val colors = CouiTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.card)
            .padding(12.dp)
    ) {
        Txt("代码", size = 11.sp, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        BasicText(
            text = text,
            style = TextStyle(
                color = colors.onSurface,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                fontFamily = FontFamily.Monospace
            )
        )
    }
}

@Composable
private fun NoticeBox(notice: Block.Notice, onImage: (String) -> Unit, onExternal: (String) -> Unit, standard: Boolean = false) {
    val colors = CouiTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.card)
            .padding(12.dp)
    ) {
        Txt(notice.title, size = 13.sp, weight = FontWeight.Medium, color = colors.accent)
        if (notice.blocks.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            PostBlocks(notice.blocks, onImage, onExternal, compact = true, standard = standard)
        }
    }
}

@Composable
private fun PostList(list: Block.BulletList, onImage: (String) -> Unit, onExternal: (String) -> Unit, standard: Boolean = false) {
    val colors = CouiTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        list.items.forEachIndexed { i, item ->
            if (i > 0) Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Txt(
                    if (list.ordered) "${i + 1}." else "•",
                    modifier = Modifier.width(22.dp),
                    size = 15.sp,
                    color = colors.onSurface
                )
                Column(Modifier.weight(1f)) {
                    PostBlocks(item, onImage, onExternal, compact = true, standard = standard)
                }
            }
        }
    }
}

@Composable
private fun PostChip(chip: Block.Chip, onExternal: (String) -> Unit) {
    val colors = CouiTheme.colorScheme
    val bg = if (chip.background != 0) Color(chip.background) else colors.card
    val border = if (chip.border != 0) Color(chip.border) else colors.onSurface.copy(alpha = 0.16f)
    Row(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (chip.imageUrl.isNotEmpty()) {
            NetImage(
                url = chip.imageUrl,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        RichPostText(
            Block.Text(chip.text, chip.marks),
            onExternal,
            fillWidth = false
        )
    }
}

@Composable
private fun PostImage(item: Block.Image, onImage: (String) -> Unit) {
    val align = when (item.align) {
        PostAlign.Center -> Alignment.Center
        PostAlign.End -> Alignment.CenterEnd
        PostAlign.Start -> Alignment.CenterStart
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = align) {
        var intrinsicPx by remember(item.url) { mutableIntStateOf(item.width) }
        // 网页像素按 dp 显示：原图比正文窄时保持原尺寸，避免小图被拉满后发糊。
        val natural = if (intrinsicPx > 0) intrinsicPx.dp else maxWidth
        val showWidth = if (natural < maxWidth) natural else maxWidth
        NetImage(
            url = item.url,
            modifier = Modifier
                .width(showWidth)
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp)),
            onClick = { onImage(item.url) },
            onIntrinsicWidth = { intrinsicPx = it }
        )
    }
}

@Composable
private fun PostTable(table: Block.Table, onImage: (String) -> Unit, onExternal: (String) -> Unit, standard: Boolean = false) {
    val colors = CouiTheme.colorScheme
    val cols = table.rows.maxOfOrNull { it.size } ?: 0
    if (cols <= 0) return
    val border = colors.onSurface.copy(alpha = 0.12f)
    val scroll = rememberScrollState()
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
    ) {
        // 两列尽量铺满；三列以上按最小列宽撑开，表格区域左右滑动对照。
        val minCell = 112.dp
        val tableWidth = if (cols <= 2) maxWidth else maxOf(maxWidth, minCell * cols + 16.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
        ) {
            Column(Modifier.width(tableWidth)) {
                table.rows.forEachIndexed { r, row ->
                    if (r > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(border))
                    Row(
                        Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        row.forEachIndexed { c, cell ->
                            if (c > 0) Spacer(Modifier.width(8.dp))
                            val weight = cell.widthPercent ?: (100f / cols)
                            Column(Modifier.weight(weight.coerceAtLeast(1f))) {
                                PostBlocks(cell.blocks, onImage, onExternal, compact = true, standard = standard)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageDialog(
    images: List<String>,
    startUrl: String,
    onClose: () -> Unit,
    onLongPress: (String) -> Unit = {}
) {
    // 传入的图集来自当前帖子。从帖子返回列表后再点别的预览图时，地址不在这套图里，
    // 不能退回第 0 张（那会打开刚看过的帖子的第一张图），只展示点中的这一张。
    val list = if (startUrl in images) images else listOf(startUrl)
    val startIndex = list.indexOf(startUrl).coerceAtLeast(0)
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = startIndex) { list.size }
    val scope = rememberCoroutineScope()
    // 每张图各自记住缩放/位移，来回切图能“从哪来回哪去”
    val zstates = remember(list) { androidx.compose.runtime.mutableStateMapOf<Int, ZState>() }
    // Dialog 的窗口 inset 首帧常拿不到，先在宿主 Activity 窗口取一次真实状态栏高度。
    val hostView = LocalView.current
    val hostDensity = LocalDensity.current
    val hostContext = LocalContext.current
    val hostStatusTopPx = ViewCompat.getRootWindowInsets(hostView)
        ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top ?: 0
    val systemStatusTopPx = remember(hostContext) {
        val res = hostContext.resources
        val id = res.getIdentifier("status_bar_height", "dimen", "android")
        if (id != 0) res.getDimensionPixelSize(id) else with(hostDensity) { 24.dp.roundToPx() }
    }
    val imageStatusTopPx = remember { maxOf(hostStatusTopPx, systemStatusTopPx) }
    Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        var statusTopPx by remember { mutableIntStateOf(imageStatusTopPx) }
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            val actualTop = window?.decorView?.let {
                ViewCompat.getRootWindowInsets(it)
                    ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top
            } ?: 0
            if (actualTop > statusTopPx) statusTopPx = actualTop
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.statusBars())
            onDispose {
                controller?.show(WindowInsetsCompat.Type.statusBars())
            }
        }
        // 顶栏直接采样图片本层：渐变模糊取自画面，不再垫一层黑色底。
        val topBackdrop = rememberCouiBackdrop()
        Box(Modifier.fillMaxSize().background(Color.Black).clipToBounds()) {
            Box(Modifier.matchParentSize().couiBackdrop(topBackdrop)) {
                androidx.compose.foundation.pager.HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1
                ) { page ->
                    ZoomableImage(
                        url = list[page],
                        st = remember(page) { zstates.getOrPut(page) { ZState() } },
                        onClose = onClose,
                        onLongPress = { onLongPress(list[page]) },
                        onSwipeOut = { dir ->
                            val target = page + dir
                            if (target in list.indices) {
                                scope.launch { pagerState.animateScrollToPage(target) }
                            }
                        }
                    )
                }
            }

            // 底部页标：圆点，当前页更大
            if (list.size > 1) {
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 22.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    for (i in list.indices) {
                        val active = i == pagerState.currentPage
                        Box(
                            Modifier
                                .size(if (active) 9.dp else 5.dp)
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.42f))
                        )
                    }
                }
            }

            // Android 14 走 COUI 渐变模糊顶栏。Android 13 的 AGSL 编译不过 `#version 300`，
            // 顶栏改用 BlurEffect 采样图片，按钮和标题位置保持一致。
            if (floatingChromeAllowed()) {
                CouiTopAppBar(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    backdrop = topBackdrop,
                    dark = true,
                    colors = CouiTopAppBarDefaults.colors(
                        backgroundColor = Color.Black.copy(alpha = 0.34f),
                        titleColor = Color.White,
                        navigationIconColor = Color.White,
                        actionIconColor = Color.White,
                        dark = true
                    ),
                    windowInsets = WindowInsets(0, statusTopPx, 0, 0),
                    title = {
                        Txt(
                            if (list.size > 1) "${pagerState.currentPage + 1} / ${list.size}" else "图片查看",
                            size = 17.sp,
                            weight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    },
                    navigationIcon = {
                        CouiTopAppBarButton(onClick = onClose) {
                            IconImg(CouiIcons.Filled.Back, 20.dp, Color.White)
                        }
                    }
                )
            } else {
                val imageDensity = LocalDensity.current
                CouiGradientTopBar(
                    backdrop = topBackdrop,
                    gradientColor = Color.Black.copy(alpha = 0.34f),
                    dark = true,
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = with(imageDensity) { statusTopPx.toDp() })
                            .height(CouiTopAppBarDefaults.height)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CouiCircleButton(
                            icon = CouiIcons.Filled.Back,
                            onClick = onClose,
                            backdrop = topBackdrop,
                            tint = Color.White,
                            blurPx = 0f,
                        )
                        Spacer(Modifier.width(10.dp))
                        Txt(
                            if (list.size > 1) "${pagerState.currentPage + 1} / ${list.size}" else "图片查看",
                            size = 17.sp,
                            weight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private class ZState {
    val scale = mutableStateOf(1f)
    val ox = mutableStateOf(0f)
    val oy = mutableStateOf(0f)
    val overX = mutableStateOf(0f)
}

/** 单页图片：双击缩放（锚定点击处）、双指缩放（锚定手指中点）、放大后拖动 */
@Composable
private fun ZoomableImage(
    url: String,
    st: ZState,
    onClose: () -> Unit,
    onLongPress: () -> Unit = {},
    onSwipeOut: (Int) -> Unit = {}
) {
    var scale by st.scale
    var box by remember(url) { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var ratio by remember(url) { mutableStateOf(1f) }
    var oxv by st.ox
    var oyv by st.oy
    var overX by st.overX
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    fun displaySize(sc: Float): FloatArray {
        val cw = box.width.toFloat(); val ch = box.height.toFloat()
        if (cw <= 0f || ch <= 0f || ratio <= 0f) return floatArrayOf(0f, 0f)
        return if (cw / ch > ratio) floatArrayOf(ch * ratio, ch) else floatArrayOf(cw, cw / ratio)
    }
    fun boundsFor(sc: Float): Pair<Float, Float> {
        val d = displaySize(sc)
        val cw = box.width.toFloat(); val ch = box.height.toFloat()
        return Pair(((d[0] * sc - cw) / 2f).coerceAtLeast(0f), ((d[1] * sc - ch) / 2f).coerceAtLeast(0f))
    }
    val cur = boundsFor(scale)

    Box(
        Modifier.fillMaxSize().clipToBounds().onSizeChanged { box = it },
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = ImageStore.local(preferHttps(url)) ?: ImageStore.local(url) ?: preferHttps(url),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onSuccess = { st2 ->
                val d = st2.result.drawable
                if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                    ratio = d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()
                }
            },
            loading = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    MiniSpinner(32.dp, Color.White)
                }
            },
            error = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    IconImg(CouiIcons.Outlined.Photo, 40.dp, Color.White.copy(alpha = 0.55f))
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(url) {
                    awaitEachGesture {
                        var hadGesture = false
                        var totalMove = 0f
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                hadGesture = true
                                totalMove = 0f
                                val p0 = pressed[0]; val p1 = pressed[1]
                                val curDist = (p0.position - p1.position).getDistance()
                                val prevDist = (p0.previousPosition - p1.previousPosition).getDistance()
                                val zoom = if (prevDist > 1f) curDist / prevDist else 1f
                                val oldScale = scale
                                val newScale = (oldScale * zoom).coerceIn(1f, 6f)
                                val cx = box.width / 2f; val cy = box.height / 2f
                                val focal = androidx.compose.ui.geometry.Offset(
                                    (p0.position.x + p1.position.x) / 2f - cx,
                                    (p0.position.y + p1.position.y) / 2f - cy
                                )
                                // 以手指中点为锚点缩放
                                val k = newScale / oldScale
                                val (bmaxX, bmaxY) = boundsFor(newScale)
                                scale = newScale
                                if (newScale <= 1.02f) {
                                    oxv = 0f; oyv = 0f
                                } else {
                                    oxv = (focal.x - k * (focal.x - oxv)).coerceIn(-bmaxX, bmaxX)
                                    oyv = (focal.y - k * (focal.y - oyv)).coerceIn(-bmaxY, bmaxY)
                                }
                                pressed.forEach { it.consume() }
                            } else if (pressed.size == 1 && scale > 1.02f) {
                                val delta = pressed[0].position - pressed[0].previousPosition
                                // 只有真正发生拖动才消费事件；点按必须留给双击手势，
                                // 否则放大后再次双击会被这里提前吃掉，缩不回 1 倍。
                                totalMove += delta.getDistance()
                                if (totalMove > viewConfiguration.touchSlop) {
                                    hadGesture = true
                                    val mx = boundsFor(scale).first
                                    val my = boundsFor(scale).second
                                    if (delta != androidx.compose.ui.geometry.Offset.Zero) {
                                        val nx = oxv + delta.x
                                        val cxOver = when {
                                            nx > mx -> { overX += nx - oxv; mx + (nx - mx) / 3f }
                                            nx < -mx -> { overX += nx - oxv; -mx + (nx + mx) / 3f }
                                            else -> { overX = 0f; nx }
                                        }
                                        val ny = oyv + delta.y
                                        val cyOver = when {
                                            ny > my -> my + (ny - my) / 3f
                                            ny < -my -> -my + (ny + my) / 3f
                                            else -> ny
                                        }
                                        oxv = cxOver
                                        oyv = cyOver
                                    }
                                    pressed[0].consume()
                                }
                            }
                        } while (pressed.any { it.pressed })

                        if (hadGesture) {
                            val over = overX
                            overX = 0f
                            val threshold = with(density) { 72.dp.toPx() }
                            if (kotlin.math.abs(over) > threshold) {
                                onSwipeOut(if (over > 0f) -1 else 1)
                                // 不重置缩放与位移：从哪张回来就回到哪
                            }
                            val (mx, my) = boundsFor(scale)
                            val tx = oxv.coerceIn(-mx, mx)
                            val ty = oyv.coerceIn(-my, my)
                            scope.launch { androidx.compose.animation.core.animate(oxv, tx) { v, _ -> oxv = v } }
                            scope.launch { androidx.compose.animation.core.animate(oyv, ty) { v, _ -> oyv = v } }
                        }
                    }
                }
                .pointerInput(url) {
                    detectTapGestures(
                        onDoubleTap = { pos ->
                            val old = scale
                            val target = if (old > 1.05f) 1f else 2.6f
                            val cx = box.width / 2f; val cy = box.height / 2f
                            val anchor = androidx.compose.ui.geometry.Offset(pos.x - cx, pos.y - cy)
                            val k = target / old
                            val (mx, my) = boundsFor(target)
                            val tx = if (target <= 1.02f) 0f else (anchor.x - k * (anchor.x - oxv)).coerceIn(-mx, mx)
                            val ty = if (target <= 1.02f) 0f else (anchor.y - k * (anchor.y - oyv)).coerceIn(-my, my)
                            scope.launch {
                                androidx.compose.animation.core.animate(scale, target, animationSpec = tween(280)) { v, _ -> scale = v }
                            }
                            scope.launch { androidx.compose.animation.core.animate(oxv, tx, animationSpec = tween(280)) { v, _ -> oxv = v } }
                            scope.launch { androidx.compose.animation.core.animate(oyv, ty, animationSpec = tween(280)) { v, _ -> oyv = v } }
                        },
                        onTap = { if (scale <= 1.05f) onClose() },
                        onLongPress = { onLongPress() }
                    )
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = oxv
                    translationY = oyv
                }
        )
    }
}

/** 长按图片后的操作：分享或保存到相册，不额外申请存储权限。 */
@Composable
private fun ImageActionDialog(
    onShare: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (glassAllowed() && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else null
    val rows = listOf(
        listOf(
            CouiDialogAction(
                text = "分享",
                onClick = onShare,
                style = CouiDialogActionStyle.Primary,
                colors = CouiDialogDefaults.primaryActionColors(colors.accent)
            )
        ),
        listOf(
            CouiDialogAction(
                text = "保存",
                onClick = onSave,
                style = CouiDialogActionStyle.Secondary
            )
        ),
        listOf(
            CouiDialogAction(
                text = "取消",
                onClick = onDismiss,
                style = CouiDialogActionStyle.Secondary
            )
        )
    )
    com.itos.coui.dialog.Dialog(
        onDismissRequest = onDismiss,
        title = "图片",
        actionRows = rows,
        dark = dark,
        backdrop = windowBackdrop,
        material = material,
    )
}

/** 带明显兜底的网络图片：加载中显示占位，成功后自动替换成原图，失败显示可点提示 */
@Composable
internal fun NetImage(
    url: Any,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    crop: Boolean = false,
    onIntrinsicWidth: ((Int) -> Unit)? = null
) {
    val longPress = LocalImageLongPress.current
    val actionKey = imageActionKey(url)
    val colors = CouiTheme.colorScheme
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var attempt by remember(url) { androidx.compose.runtime.mutableIntStateOf(0) }
    var failed by remember(url) { mutableStateOf(false) }
    var retrying by remember(url) { mutableStateOf(false) }
    // 第 0 次正常走缓存；点击失败图后换一个禁用缓存的请求，保证真的重新联网取图
    val model = remember(url, attempt) {
        val data = if (url is String) preferHttps(url) else url
        if (attempt == 0) data
        else coil.request.ImageRequest.Builder(ctx)
            .data(data)
            .memoryCachePolicy(coil.request.CachePolicy.DISABLED)
            .diskCachePolicy(coil.request.CachePolicy.DISABLED)
            .build()
    }
    SubcomposeAsyncImage(
        model = model,
        onSuccess = { st ->
            failed = false
            retrying = false
            // 小图不会被 Coil 放大，解码宽度仍接近原图像素，可用来决定是否按原尺寸显示。
            val intrinsic = st.result.drawable.intrinsicWidth
            if (intrinsic > 0) onIntrinsicWidth?.invoke(intrinsic)
        },
        onError = {
            failed = true
            retrying = false
        },
        contentDescription = null,
        contentScale = if (crop) ContentScale.Crop else ContentScale.FillWidth,
        modifier = modifier.then(
            if (onClick != null || failed) {
                Modifier.combinedClickable(
                    onClick = {
                        if (failed) {
                            // 失败图点一下是重新拉取，不再打开大图
                            failed = false
                            retrying = true
                            attempt++
                        } else {
                            onClick?.invoke()
                        }
                    },
                    onLongClick = {
                        if (!failed && onClick != null) actionKey?.let { longPress(it) }
                    }
                )
            } else Modifier
        ),
        loading = {
            Box(
                Modifier
                    .fillMaxSize()
                    // 占位背景至少留出完整一块，内容四周再留呼吸位，不再贴着背景边。
                    .heightIn(min = 104.dp)
                    .background(colors.card)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MiniSpinner(24.dp)
                    Spacer(Modifier.height(6.dp))
                    Txt(
                        if (retrying) "正在重新加载…" else "图片加载中…",
                        size = 12.sp, color = colors.onSurfaceVariant,
                        maxLines = 2, align = TextAlign.Center
                    )
                }
            }
        },
        error = {
            Box(
                Modifier
                    .fillMaxSize()
                    .heightIn(min = 104.dp)
                    .background(colors.card)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconRefresh()
                    Spacer(Modifier.height(6.dp))
                    Txt(
                        "图片加载失败，点击重试",
                        size = 12.sp, color = colors.onSurfaceVariant,
                        maxLines = 2, align = TextAlign.Center
                    )
                }
            }
        }
    )
}

/** 小号转圈（图片/验证码等内联加载占位复用） */
@Composable
internal fun MiniSpinner(size: Dp = 20.dp, color: Color = CouiTheme.colorScheme.accent) {
    val transition = rememberInfiniteTransition()
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing))
    )
    Canvas(Modifier.size(size)) {
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 260f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
        )
    }
}

/** 流光从左扫到右，同一屏的骨架条共用这一段位移。 */
@Composable
private fun rememberSkeletonShift(): Float {
    val transition = rememberInfiniteTransition()
    val shift by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing))
    )
    return shift
}

/** 一条占位。底色是主题字色的浅影，高光跟着 shift 扫过。 */
@Composable
private fun Bone(
    modifier: Modifier,
    shift: Float,
    shape: Shape = RoundedCornerShape(6.dp)
) {
    val colors = CouiTheme.colorScheme
    val base = colors.onSurface.copy(alpha = 0.08f)
    val highlight = colors.onSurface.copy(alpha = 0.16f)
    Box(
        modifier
            .clip(shape)
            .drawWithContent {
                drawRect(base)
                val w = size.width
                val x = shift * w
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, highlight, Color.Transparent),
                        start = Offset(x - w * 0.45f, 0f),
                        end = Offset(x + w * 0.45f, size.height * 0.35f)
                    )
                )
            }
    )
}

@Composable
private fun SkeletonCard(content: @Composable () -> Unit) {
    val colors = CouiTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.container)
            .padding(14.dp)
    ) { content() }
}

/** 版块列表还没内容时的占位，结构和帖子卡一致：标题、作者行，偶尔一块缩略图。 */
@Composable
private fun ForumListSkeleton() {
    val shift = rememberSkeletonShift()
    Column(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .padding(start = 12.dp, top = 12.dp + LocalBarInset.current, end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(6) { i ->
            val withThumb = i == 1 || i == 4
            SkeletonCard {
                Bone(Modifier.fillMaxWidth(0.92f).height(14.dp), shift)
                Spacer(Modifier.height(8.dp))
                Bone(Modifier.fillMaxWidth(0.64f).height(14.dp), shift)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Bone(Modifier.size(22.dp), shift, CircleShape)
                    Spacer(Modifier.width(6.dp))
                    Bone(Modifier.width(72.dp).height(10.dp), shift)
                    Spacer(Modifier.width(8.dp))
                    Bone(Modifier.width(48.dp).height(10.dp), shift)
                }
                if (withThumb) {
                    Spacer(Modifier.height(8.dp))
                    Bone(
                        Modifier.fillMaxWidth().height(104.dp),
                        shift,
                        RoundedCornerShape(10.dp)
                    )
                }
            }
        }
    }
}

/** 帖子正文还没到时的占位：一张标题卡，下面几层楼。 */
@Composable
private fun ThreadPageSkeleton() {
    val shift = rememberSkeletonShift()
    Column(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp + LocalBarInset.current),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SkeletonCard {
            Bone(Modifier.fillMaxWidth(0.9f).height(18.dp), shift)
            Spacer(Modifier.height(8.dp))
            Bone(Modifier.fillMaxWidth(0.52f).height(18.dp), shift)
        }
        repeat(3) {
            SkeletonCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Bone(Modifier.size(36.dp), shift, CircleShape)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Bone(Modifier.width(96.dp).height(13.dp), shift)
                        Spacer(Modifier.height(6.dp))
                        Bone(Modifier.width(64.dp).height(10.dp), shift)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Bone(Modifier.fillMaxWidth().height(13.dp), shift)
                Spacer(Modifier.height(8.dp))
                Bone(Modifier.fillMaxWidth(0.94f).height(13.dp), shift)
                Spacer(Modifier.height(8.dp))
                Bone(Modifier.fillMaxWidth(0.7f).height(13.dp), shift)
            }
        }
    }
}

// ---------------- 搜索页 ----------------
@Composable
private fun SearchScreen(
    history: List<String>,
    onCancel: () -> Unit,
    onSubmit: (String) -> Unit,
    searchMode: String = SearchKind.Forum.mod,
    onSearchMode: (String) -> Unit = {}
) {
    val colors = CouiTheme.colorScheme
    val kind = SearchKind.fromMod(searchMode)
    var q by remember { mutableStateOf("") }
    var fieldRect by remember { mutableStateOf(Rect.Zero) }
    var buttonRect by remember { mutableStateOf(Rect.Zero) }
    val keyboard = LocalSoftwareKeyboardController.current
    fun submit(text: String, spot: Rect) {
        val query = text.trim()
        if (query.isBlank()) return
        if (spot.width > 1f && spot.height > 1f) openSpots["search-result"] = spot
        keyboard?.hide()
        onSubmit(query)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp).padding(top = LocalBarInset.current)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .weight(1f)
                    .onGloballyPositioned { fieldRect = it.boundsInRoot() }
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.container)
            ) {
                UnderlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = q,
                    onValueChange = { q = it },
                    autoFocus = true,
                    clearable = true,
                    placeholder = kind.placeholder,
                    leading = { SearchModeChip(kind, onSearchMode) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit(q, fieldRect) })
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.onGloballyPositioned { buttonRect = it.boundsInRoot() }) {
                Pill("搜索", { submit(q, buttonRect) }, primary = true)
            }
        }
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Txt("搜索历史", size = 12.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            history.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { h ->
                        var chipRect by remember(h) { mutableStateOf(Rect.Zero) }
                        Box(
                            Modifier
                                .weight(1f)
                                .onGloballyPositioned { chipRect = it.boundsInRoot() }
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.card)
                                .clickable { submit(h, chipRect) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Txt(h, size = 13.sp, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        Txt("搜索使用站内搜索，结果按关键词匹配；可以搜作者名或标题片段。", size = 11.sp, color = colors.onSurfaceVariant)
    }
}

/** 存储空间占比条：各分类按字节数占比绘制，段间留 2dp 缝。 */
@Composable
private fun StorageUsageBar(
    postBytes: Long,
    imageBytes: Long,
    historyBytes: Long,
    attachBytes: Long,
    modifier: Modifier = Modifier
) {
    val total = postBytes + imageBytes + historyBytes + attachBytes
    val dark = CouiTheme.isDark
    val track = if (dark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    Row(
        modifier = modifier.height(12.dp).clip(RoundedCornerShape(50)).background(track),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (total > 0L) {
            val parts = listOf(
                postBytes to Color(0xFF4056FF),
                imageBytes to Color(0xFF0B86FF),
                historyBytes to Color(0xFFA15AF0),
                attachBytes to Color(0xFFFF8A34)
            ).filter { it.first > 0L }
            val minBytes = (total * 0.008).toLong().coerceAtLeast(1L)
            parts.forEachIndexed { index, (bytes, color) ->
                if (index > 0) Spacer(Modifier.width(2.dp))
                Box(
                    Modifier
                        .weight(bytes.coerceAtLeast(minBytes).toFloat())
                        .fillMaxHeight()
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun StorageDot(color: Color) {
    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
    }
}

@Composable
private fun StorageRowTrailing(
    size: String,
    action: String,
    actionColor: Color,
    actionModifier: Modifier = Modifier,
    onAction: () -> Unit
) {
    val colors = CouiPageDefaults.themeColors()
    Row(verticalAlignment = Alignment.CenterVertically) {
        CouiText(text = size, kind = CouiTextKind.ItemValue, color = colors.summary)
        Spacer(Modifier.width(10.dp))
        CouiText(
            text = action,
            kind = CouiTextKind.ItemValue,
            color = actionColor,
            modifier = actionModifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        )
    }
}

// ---------------- 设置页 ----------------
@Composable
private fun DataManageView(
    cacheMb: Int,
    cacheBytes: Long,
    cacheCount: Int,
    dataManage: DataManageUi = DataManageUi(),
    onSetCacheMb: (Int) -> Unit,
    onClearHistory: () -> Unit = {},
    onClearCache: () -> Unit,
    onExportLogs: () -> Unit,
    onSaveLogs: () -> Unit,
    onPickLogDir: () -> Unit,
    logExportDirName: String = "",
    onExportData: () -> Unit,
    onImportData: () -> Unit,
    onOpenAttachManager: () -> Unit = {},
    attachmentCount: Int = 0,
    onOpenMenu: (SettingsMenuState) -> Unit = {}
) {
    val pageColors = CouiPageDefaults.themeColors()
    val cachePageBytes = dataManage.cachePageBytes
    val cacheImageBytes = dataManage.cacheImageBytes
    val cacheHistoryBytes = dataManage.cacheHistoryBytes
    val cacheAttachBytes = dataManage.cacheAttachBytes
    val onClearPostCache = dataManage.onClearPostCache
    val onClearImageCache = dataManage.onClearImageCache

    var clearAsk by remember { mutableStateOf(false) }
    var importAsk by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = LocalBarInset.current, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            val warnRed = Color(0xFFE5484D)
            val limits = listOf(100, 300, 500, 1000)
            val selected = limits.indexOf(cacheMb).coerceAtLeast(0)
            val mb = cacheBytes / 1024.0 / 1024.0
            val postColor = Color(0xFF4056FF)
            val imageColor = Color(0xFF0B86FF)
            val historyColor = Color(0xFFA15AF0)
            val attachColor = Color(0xFFFF8A34)
            CouiGroup(title = "数据管理", colors = pageColors) {
                SettingsItemRow(
                    title = "已用空间",
                    summary = "%.1f MB / %d MB".format(mb, cacheMb),
                    icon = { IconImg(CouiIcons.Filled.Grid, 20.dp, pageColors.title) },
                    showChevron = false,
                    trailing = {
                        CouiText(
                            text = "清除全部缓存",
                            kind = CouiTextKind.ItemValue,
                            color = warnRed,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { clearAsk = true }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    },
                    edgeTop = true
                )
                StorageUsageBar(
                    postBytes = cachePageBytes,
                    imageBytes = cacheImageBytes,
                    historyBytes = cacheHistoryBytes,
                    attachBytes = cacheAttachBytes,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "帖子缓存",
                    summary = "$cacheCount 篇帖子",
                    icon = { StorageDot(postColor) },
                    showChevron = false,
                    trailing = {
                        StorageRowTrailing(
                            size = AttachmentStore.sizeText(cachePageBytes),
                            action = "清理",
                            actionColor = pageColors.accent,
                            onAction = onClearPostCache
                        )
                    }
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "图片缓存",
                    summary = "帖子正文与头像图片",
                    icon = { StorageDot(imageColor) },
                    showChevron = false,
                    trailing = {
                        StorageRowTrailing(
                            size = AttachmentStore.sizeText(cacheImageBytes),
                            action = "清理",
                            actionColor = pageColors.accent,
                            onAction = onClearImageCache
                        )
                    }
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "浏览记录",
                    summary = "历史浏览的帖子",
                    icon = { StorageDot(historyColor) },
                    showChevron = false,
                    trailing = {
                        StorageRowTrailing(
                            size = AttachmentStore.sizeText(cacheHistoryBytes),
                            action = "清理",
                            actionColor = pageColors.accent,
                            onAction = onClearHistory
                        )
                    }
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "附件",
                    summary = if (attachmentCount == 0) "暂无已下载附件" else "$attachmentCount 个已下载附件",
                    icon = { StorageDot(attachColor) },
                    showChevron = false,
                    trailing = {
                        StorageRowTrailing(
                            size = AttachmentStore.sizeText(cacheAttachBytes),
                            action = "管理",
                            actionColor = pageColors.accent,
                            actionModifier = Modifier.markSpot("attachments"),
                            onAction = onOpenAttachManager
                        )
                    }
                )
                CouiDivider(color = pageColors.divider)
                SettingsChoiceRow(
                    title = "存储上限",
                    value = "${limits[selected]} MB",
                    open = false,
                    icon = { IconImg(CouiIcons.Filled.SafeBox, 20.dp, pageColors.title) }
                ) { anchor, couiAnchor ->
                    onOpenMenu(
                        SettingsMenuState(
                            "存储上限", anchor, limits.map { "$it MB" }, selected,
                            onPick = { i -> onSetCacheMb(limits[i]) },
                            couiAnchor = couiAnchor
                        )
                    )
                }
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "导出数据",
                    summary = "关注、浏览记录、收藏、设置、附件等会打包备份，不含账号与帖子缓存。",
                    icon = { IconImg(CouiIcons.Outlined.Share, 20.dp, pageColors.title) },
                    onClick = onExportData
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "导入数据",
                    summary = "从导出的备份 zip 恢复，会覆盖当前对应的数据",
                    icon = { IconImg(CouiIcons.Filled.CloudData, 20.dp, pageColors.title) },
                    onClick = { importAsk = true }
                )
                CouiDivider(color = pageColors.divider)
                SettingsChoiceRow(
                    title = "导出诊断日志",
                    value = if (logExportDirName.isNotBlank()) "导出到" + logExportDirName else "选择导出目标",
                    open = false,
                    icon = { IconImg(CouiIcons.Filled.ScanDocument, 20.dp, pageColors.title) },
                    edgeBottom = true
                ) { anchor, couiAnchor ->
                    val hasDir = logExportDirName.isNotBlank()
                    val items = if (hasDir) {
                        listOf("导出到 " + logExportDirName, "分享诊断日志", "重新选择导出目录")
                    } else {
                        listOf("选择导出目录", "分享诊断日志")
                    }
                    onOpenMenu(
                        SettingsMenuState(
                            "导出诊断日志", anchor, items, -1,
                            onPick = { i ->
                                if (hasDir) {
                                    when (i) {
                                        0 -> onSaveLogs()
                                        1 -> onExportLogs()
                                        else -> onPickLogDir()
                                    }
                                } else {
                                    if (i == 0) onPickLogDir() else onExportLogs()
                                }
                            },
                            couiAnchor = couiAnchor
                        )
                    )
                }
            }
        }
    }

    if (importAsk) {
        CouiConfirmDialog(
            title = "导入数据",
            message = "会覆盖当前设备上的关注列表、浏览记录、收藏、已读、内容偏好、设置项、回帖奖励账本和附件；账号与帖子缓存不受影响。",
            confirmText = "选择备份文件",
            onConfirm = { importAsk = false; onImportData() },
            onDismiss = { importAsk = false }
        )
    }

    if (clearAsk) {
        CouiConfirmDialog(
            title = "清除全部缓存",
            message = "仅清除帖子缓存和图片缓存，浏览记录与已下载附件不会受影响，可在对应条目单独清理。",
            confirmText = "清除",
            onConfirm = { clearAsk = false; onClearCache() },
            onDismiss = { clearAsk = false },
            destructive = true
        )
    }
}

@Composable
private fun SettingsView(
    fontScale: Float,
    themeMode: Int,
    blurBg: Boolean = true,
    onSetBlurBg: (Boolean) -> Unit = {},
    highContrast: Boolean = true,
    onSetHighContrast: (Boolean) -> Unit = {},
    navIconOnly: Boolean = false,
    onSetNavIconOnly: (Boolean) -> Unit = {},
    threadSwipeEnabled: Boolean = false,
    onSetThreadSwipeEnabled: (Boolean) -> Unit = {},
    autoSignEnabled: Boolean = false,
    autoAwardEnabled: Boolean = false,
    autoSpaceEnabled: Boolean = false,
    autoPokeEnabled: Boolean = false,
    autoStanceEnabled: Boolean = false,
    autoExchangeEnabled: Boolean = false,
    exchangePasswordSet: Boolean = false,
    exchangePasswordValue: String = "",
    exchangeNeedsPassword: Boolean = false,
    loggedIn: Boolean = false,
    onSetAutoSign: (Boolean) -> Unit = {},
    onSetAutoAward: (Boolean) -> Unit = {},
    onSetAutoSpace: (Boolean) -> Unit = {},
    onSetAutoPoke: (Boolean) -> Unit = {},
    onSetAutoStance: (Boolean) -> Unit = {},
    onSetAutoExchange: (Boolean) -> Unit = {},
    onSaveExchangePassword: (String) -> Unit = {},
    onOpenSign: () -> Unit = {},
    onOpenAward: () -> Unit = {},
    onOpenSpace: () -> Unit = {},
    onOpenPoke: () -> Unit = {},
    onOpenStance: () -> Unit = {},
    onOpenExchange: () -> Unit = {},
    cacheMb: Int,
    cacheBytes: Long,
    cacheCount: Int,
    dataManage: DataManageUi = DataManageUi(),
    onSetThemeMode: (Int) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetCacheMb: (Int) -> Unit,
    onClearHistory: () -> Unit = {},
    onClearCache: () -> Unit,
    onExportLogs: () -> Unit = {},
    onSaveLogs: () -> Unit = {},
    onPickLogDir: () -> Unit = {},
    logExportDirName: String = "",
    onExportData: () -> Unit = {},
    onImportData: () -> Unit = {},
    follows: List<FollowStore.Entry> = emptyList(),
    onReorderFollows: (Int, Int) -> Unit = { _, _ -> },
    onRemoveFollow: (String) -> Unit = {},
    onAccounts: () -> Unit = {},
    onExternal: (String) -> Unit,
    blockedWords: List<String> = emptyList(),
    blockedUsers: List<BlockedUser> = emptyList(),
    watchWords: List<String> = emptyList(),
    onOpenContentPref: (Int) -> Unit = {},
    onOpenChangelog: () -> Unit = {},
    onOpenFeatures: () -> Unit = {},
    onOpenAttachManager: () -> Unit = {},
    onOpenDataManage: () -> Unit = {},
    attachmentCount: Int = 0,
    appVersion: String = "",
    update: UpdateDeps = UpdateDeps(),
    onOpenMenu: (SettingsMenuState) -> Unit = {}
) {
    val colors = CouiTheme.colorScheme
    val pageColors = CouiPageDefaults.themeColors()
    val postStandardMode = dataManage.postStandardMode
    val onSetPostStandardMode = dataManage.onSetPostStandardMode
    val cachePageBytes = dataManage.cachePageBytes
    val cacheImageBytes = dataManage.cacheImageBytes
    val cacheHistoryBytes = dataManage.cacheHistoryBytes
    val cacheAttachBytes = dataManage.cacheAttachBytes
    val onClearPostCache = dataManage.onClearPostCache
    val onClearImageCache = dataManage.onClearImageCache

    var followSheet by remember { mutableStateOf(false) }
    var autoSheet by remember { mutableStateOf(false) }

    /** 分组内统一的「标题 + 当前值 + 选择菜单」行。 */
    @Composable
    fun choiceItem(
        title: String,
        value: String,
        options: List<String>,
        selected: Int,
        desc: String? = null,
        labelScales: List<Float>? = null,
        icon: (@Composable () -> Unit)? = null,
        edgeTop: Boolean = false,
        edgeBottom: Boolean = false,
        onPick: (Int) -> Unit
    ) {
        SettingsChoiceRow(
            title = title,
            value = value,
            open = false,
            desc = desc,
            icon = icon,
            edgeTop = edgeTop,
            edgeBottom = edgeBottom
        ) { anchor, couiAnchor ->
            onOpenMenu(SettingsMenuState(title, anchor, options, selected, onPick, labelScales, couiAnchor))
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
        contentPadding = PaddingValues(top = LocalBarInset.current, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            CouiGroup(title = "账号", colors = pageColors) {
                SettingsItemRow(
                    title = "账号管理",
                    icon = { IconImg(CouiIcons.Filled.Users, 20.dp, pageColors.title) },
                    onClick = onAccounts
                )
            }
        }
        item {
            CouiGroup(
                title = "内容偏好",
                colors = pageColors
            ) {
                SettingsItemRow(
                    title = "关注管理",
                    value = "${follows.count { it.kind != FollowStore.KIND_ALL }} 项",
                    icon = { IconImg(CouiIcons.Filled.Favorite, 20.dp, pageColors.title) },
                    onClick = { followSheet = true },
                    edgeTop = true
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "屏蔽词/用户",
                    value = if (blockedWords.isEmpty() && blockedUsers.isEmpty()) "未设置"
                    else "${blockedWords.size} 词 · ${blockedUsers.size} 用户",
                    icon = { IconNoEntry(20.dp) },
                    onClick = { onOpenContentPref(0) }
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "特别关注",
                    value = if (watchWords.isEmpty()) "未设置" else "${watchWords.size} 个",
                    icon = { IconImg(CouiIcons.Outlined.WandSpark, 20.dp, pageColors.title) },
                    onClick = { onOpenContentPref(1) }
                )
                CouiDivider(color = pageColors.divider)
                ToggleRow(
                    title = "帖子正文标准模式",
                    desc = "统一正文字号、行高与段距，文本段落左对齐。",
                    checked = postStandardMode,
                    onCheckedChange = onSetPostStandardMode,
                    icon = { IconImg(CouiIcons.Filled.BookOpen, 20.dp, pageColors.title) }
                )
                CouiDivider(color = pageColors.divider)
                ToggleRow(
                    title = "帖子横切上下帖",
                    desc = "在帖子详情页左右滑动切换上一帖/下一帖，默认关闭。",
                    checked = threadSwipeEnabled,
                    onCheckedChange = onSetThreadSwipeEnabled,
                    icon = { IconImg(CouiIcons.Filled.Transfer, 20.dp, pageColors.title) },
                    edgeBottom = true
                )
            }
        }
        item {
            val autoOn = listOf(
                autoSignEnabled, autoAwardEnabled, autoSpaceEnabled,
                autoPokeEnabled, autoStanceEnabled, autoExchangeEnabled
            ).count { it }
            CouiGroup(colors = pageColors) {
                SettingsItemRow(
                    title = "自动任务",
                    value = if (autoOn == 0) "未开启" else "已开启 $autoOn 项",
                    icon = { IconImg(CouiIcons.Outlined.Setting, 20.dp, pageColors.title) },
                    onClick = { autoSheet = true }
                )
            }
        }
        item {
            val themeOptions = listOf("跟随系统", "深色", "浅色")
            val themeSelected = themeMode.coerceIn(0, 2)
            val scales = listOf(1.0f to "标准", 1.12f to "较大", 1.24f to "大", 1.36f to "特大")
            val scaleSelected = scales.indexOfFirst { kotlin.math.abs(fontScale - it.first) < 0.02f }
                .coerceAtLeast(0)
            CouiGroup(title = "界面设置", colors = pageColors) {
                choiceItem(
                    title = "界面风格",
                    value = if (blurBg) "COUI 模糊背景" else "经典纯色",
                    options = listOf("COUI 模糊背景", "经典纯色"),
                    selected = if (blurBg) 0 else 1,
                    desc = "模糊背景开销略高；卡顿时可切回纯色。",
                    icon = { IconImg(CouiIcons.Outlined.Photo, 20.dp, pageColors.title) },
                    edgeTop = true
                ) { i -> onSetBlurBg(i == 0) }
                CouiDivider(color = pageColors.divider)
                choiceItem(
                    title = "底栏样式",
                    value = if (navIconOnly) "纯图标" else "图标 + 文字",
                    options = listOf("图标 + 文字", "纯图标"),
                    selected = if (navIconOnly) 1 else 0,
                    icon = { IconImg(CouiIcons.Outlined.LayoutSpliced, 20.dp, pageColors.title) }
                ) { i -> onSetNavIconOnly(i == 1) }
                CouiDivider(color = pageColors.divider)
                choiceItem(
                    title = "深色模式",
                    value = themeOptions[themeSelected],
                    options = themeOptions,
                    selected = themeSelected,
                    icon = { IconImg(CouiIcons.Filled.DarkLight, 20.dp, pageColors.title) }
                ) { onSetThemeMode(it) }
                // 浅色模式下没有对比度问题，开关只在深色/跟随系统时出现
                if (themeMode != 2) {
                    CouiDivider(color = pageColors.divider)
                    ToggleRow(
                        title = "高对比度模式",
                        desc = if (highContrast) "Material 动态配色：深黑页面、纯白正文与强分隔"
                        else "Material 动态配色：柔和深灰表面，降低屏幕明暗刺激",
                        checked = highContrast,
                        onCheckedChange = onSetHighContrast,
                        icon = { IconImg(CouiIcons.Filled.Sun, 20.dp, pageColors.title) }
                    )
                }
                CouiDivider(color = pageColors.divider)
                choiceItem(
                    title = "字体大小",
                    value = scales[scaleSelected].second,
                    options = scales.map { it.second },
                    selected = scaleSelected,
                    desc = "正文、标题和按钮会一起放大。",
                    labelScales = scales.map { it.first },
                    icon = { IconFontSize(pageColors.title) },
                    edgeBottom = true
                ) { i -> onSetFontScale(scales[i].first) }
            }
        }
        item {
            val mb = cacheBytes / 1024.0 / 1024.0
            CouiGroup(colors = pageColors) {
                SettingsItemRow(
                    title = "数据管理",
                    modifier = Modifier.markSpot("data-manage"),
                    value = "已用 %.1f MB".format(mb),
                    icon = { IconImg(CouiIcons.Filled.Grid, 20.dp, pageColors.title) },
                    onClick = onOpenDataManage
                )
            }
        }
        item {
            CouiGroup(
                title = "关于",
                colors = pageColors
            ) {
                SettingsItemRow(
                    title = "GameMale 客户端",
                    summary = "非官方 Android 客户端，数据来自 gamemale.com。",
                    icon = { IconImg(CouiIcons.Filled.Info, 20.dp, pageColors.title) },
                    showChevron = false,
                    edgeTop = true,
                    trailing = {
                        Column(horizontalAlignment = Alignment.End) {
                            if (appVersion.isNotBlank()) {
                                CouiText(
                                    text = appVersion,
                                    kind = CouiTextKind.ItemValue,
                                    color = pageColors.summary,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 162.dp)
                                )
                            }
                            Spacer(Modifier.height(1.dp))
                            when (update.status) {
                                UpdateCheckState.Checking -> CouiText(
                                    text = "正在检测……",
                                    kind = CouiTextKind.ItemValue,
                                    color = pageColors.summary
                                )
                                UpdateCheckState.UpToDate -> CouiText(
                                    text = "已是最新版本",
                                    kind = CouiTextKind.ItemValue,
                                    color = pageColors.summary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = !update.downloading) { update.onCheck() }
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                )
                                UpdateCheckState.Error -> CouiText(
                                    text = update.errorText ?: "检测失败，点击重试",
                                    kind = CouiTextKind.ItemValue,
                                    color = pageColors.summary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = !update.downloading) { update.onCheck() }
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                )
                                UpdateCheckState.Idle -> CouiText(
                                    text = "检查更新",
                                    kind = CouiTextKind.ItemValue,
                                    color = pageColors.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = !update.downloading) { update.onCheck() }
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "项目发起人",
                    value = "chain355",
                    icon = { IconImg(CouiIcons.Filled.UserCircle, 20.dp, pageColors.title) },
                    showChevron = false
                )
                CouiDivider(color = pageColors.divider)
                SettingsItemRow(
                    title = "功能代码编写",
                    icon = { IconImg(CouiIcons.Filled.Pen, 20.dp, pageColors.title) },
                    showChevron = false,
                    trailing = {
                        Row(
                            modifier = Modifier.padding(start = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CouiText(text = "豆包、", kind = CouiTextKind.ItemValue, color = pageColors.summary)
                            CouiText(
                                text = "orz12",
                                kind = CouiTextKind.ItemValue,
                                color = pageColors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onExternal("https://github.com/orz12") }
                                    .padding(horizontal = 2.dp, vertical = 4.dp)
                            )
                        }
                    },
                    edgeBottom = true
                )
                CouiDivider(color = pageColors.divider)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Pill("开源地址 · chain355/GameMale",
                        { onExternal("https://github.com/chain355/GameMale") }, primary = true, fillWidth = true)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Pill(
                            "访问站点",
                            { onExternal("https://www.gamemale.com/") },
                            primary = false,
                            tonal = true,
                            fillWidth = true,
                            modifier = Modifier.weight(1f)
                        )
                        Pill(
                            "特色功能",
                            onOpenFeatures,
                            primary = false,
                            tonal = true,
                            fillWidth = true,
                            modifier = Modifier.weight(1f)
                        )
                        Pill(
                            "更新日志",
                            onOpenChangelog,
                            primary = false,
                            tonal = true,
                            fillWidth = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // 关注管理 / 自动任务：设置页只留入口行，详细内容放进 COUI 半屏 Sheet。
    if (followSheet) {
        var manageDragging by remember { mutableStateOf(false) }
        val manageScroll = rememberScrollState()
        CouiSheet(
            title = "关注管理",
            onDismiss = { followSheet = false },
            // 面板自己不滚：拖动排序时不能带着面板一起上下滑
            scrollableContent = false,
            sheetDraggable = !manageDragging,
        ) {
            Txt(
                "长按拖动调整顺序，关注页按这里的顺序展示。「全部关注」固定在首位。",
                size = 12.sp,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(manageScroll, enabled = !manageDragging)
            ) {
                FollowManageList(
                    follows = follows,
                    dark = CouiTheme.isDark,
                    onReorder = onReorderFollows,
                    onRemove = onRemoveFollow,
                    onDraggingChange = { manageDragging = it },
                )
            }
        }
    }
    if (autoSheet) {
        CouiSheet(title = "自动任务", onDismiss = { autoSheet = false }) {
            Column(Modifier.fillMaxWidth()) {
                AutoTaskRow(
                    title = "自动签到",
                    desc = "每日首次启动时自动签到",
                    link = "手动签到",
                    checked = autoSignEnabled,
                    onCheckedChange = onSetAutoSign,
                    onLink = onOpenSign
                )
                CouiDivider(color = pageColors.divider)
                AutoTaskRow(
                    title = "自动抽卡",
                    desc = "每日首次启动时自动抽卡",
                    link = "手动抽卡",
                    checked = autoAwardEnabled,
                    onCheckedChange = onSetAutoAward,
                    onLink = onOpenAward
                )
                CouiDivider(color = pageColors.divider)
                AutoTaskRow(
                    title = "自动访问空间",
                    desc = "每日首次启动时访问 3 个用户空间",
                    link = "手动访问",
                    checked = autoSpaceEnabled,
                    onCheckedChange = onSetAutoSpace,
                    onLink = onOpenSpace
                )
                CouiDivider(color = pageColors.divider)
                AutoTaskRow(
                    title = "自动打招呼",
                    desc = "每日首次启动时给 3 位用户打招呼",
                    link = "手动打招呼",
                    checked = autoPokeEnabled,
                    onCheckedChange = onSetAutoPoke,
                    onLink = onOpenPoke
                )
                CouiDivider(color = pageColors.divider)
                AutoTaskRow(
                    title = "自动表态日志",
                    desc = "每日首次启动时给 10 篇日志表态",
                    link = "手动表态",
                    checked = autoStanceEnabled,
                    onCheckedChange = onSetAutoStance,
                    onLink = onOpenStance
                )
                CouiDivider(color = pageColors.divider)
                AutoTaskRow(
                    title = "自动祭献",
                    desc = "抽卡和表态之后，将血液兑换为旅程",
                    link = "手动祭献",
                    checked = autoExchangeEnabled,
                    onCheckedChange = onSetAutoExchange,
                    onLink = onOpenExchange,
                    alert = loggedIn && exchangeNeedsPassword
                )
                Spacer(Modifier.height(6.dp))
                ExchangePasswordRow(
                    saved = exchangePasswordSet,
                    needsPassword = exchangeNeedsPassword,
                    loggedIn = loggedIn,
                    onSave = onSaveExchangePassword
                )
                Spacer(Modifier.height(6.dp))
                Txt(
                    "仅在登录后执行自动任务，手动入口会用浏览器打开对应页面。祭献密码用系统密钥加密后只保存在本机。",
                    size = 11.sp,
                    color = colors.onSurfaceVariant,
                    lineHeight = 1.5f
                )
            }
        }
    }
}

/** 设置页浅色模式分隔线：固定浅灰，不跟强调色走，避免在白底上太显眼。 */
private val LightDivider = Color(0xFFE6E7EA)

/** 深色高对比度模式的分隔线：深灰，既不在纯黑底上发白刺眼，也保持清晰可见。 */
private val DarkDivider = Color(0xFF3A3D42)

/** 统一的 COUI 设置行：图标、标题、摘要、右侧值与箭头都沿用 Group/Item 的尺寸规范。 */
@Composable
private fun SettingsItemRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    value: String? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    edgeTop: Boolean = false,
    edgeBottom: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = CouiPageDefaults.themeColors()
    val extra = 2.dp
    CouiItem(
        modifier = modifier.defaultMinSize(
            minHeight = CouiPageDefaults.rowMinHeight + if (edgeTop || edgeBottom) extra else 0.dp
        ),
        icon = icon,
        onClick = onClick,
        contentPadding = PaddingValues(
            start = CouiPageDefaults.rowPadding,
            top = CouiPageDefaults.contentPadding + if (edgeTop) extra else 0.dp,
            end = CouiPageDefaults.rowPadding,
            bottom = CouiPageDefaults.contentPadding + if (edgeBottom) extra else 0.dp
        ),
        title = { CouiText(text = title, kind = CouiTextKind.ItemTitle, color = colors.title) },
        summary = summary?.takeIf { it.isNotBlank() }?.let { text ->
            { CouiText(text = text, kind = CouiTextKind.ItemSummary, color = colors.summary) }
        },
        trailing = {
            if (trailing != null) {
                trailing()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!value.isNullOrEmpty()) {
                        CouiText(
                            text = value,
                            kind = CouiTextKind.ItemValue,
                            color = colors.summary,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 162.dp).padding(start = 16.dp)
                        )
                    }
                    if (showChevron) {
                        Spacer(Modifier.width(4.dp))
                        IconImg(
                            CouiIcons.Filled.Next,
                            18.dp,
                            if (CouiTheme.isDark) Color.White.copy(alpha = 0.30f)
                            else Color.Black.copy(alpha = 0.26f)
                        )
                    }
                }
            }
        }
    )
}

/** 设置页的「标题 + 说明 + 原生开关」行；整行承担开关语义与点击。 */
@Composable
private fun ToggleRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: (@Composable () -> Unit)? = null,
    edgeTop: Boolean = false,
    edgeBottom: Boolean = false,
) {
    val pageColors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    val source = remember { MutableInteractionSource() }
    val extra = 2.dp
    CouiItem(
        modifier = Modifier
            .defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + if (edgeTop || edgeBottom) extra else 0.dp)
            .couiButtonFeedback(dark, source, true, list = true)
            .toggleable(checked, source, null, true, Role.Switch, onCheckedChange),
        icon = icon,
        contentPadding = PaddingValues(
            start = CouiPageDefaults.rowPadding,
            top = CouiPageDefaults.contentPadding + if (edgeTop) extra else 0.dp,
            end = CouiPageDefaults.rowPadding,
            bottom = CouiPageDefaults.contentPadding + if (edgeBottom) extra else 0.dp
        ),
        title = { CouiText(text = title, kind = CouiTextKind.ItemTitle, color = pageColors.title) },
        summary = desc.takeIf { it.isNotBlank() }?.let { text ->
            { CouiText(text = text, kind = CouiTextKind.ItemSummary, color = pageColors.summary) }
        },
        trailing = {
            CouiSwitch(
                checked = checked,
                onCheckedChange = null,
                interactionSource = source,
                onDragCheckedChange = onCheckedChange
            )
        }
    )
}

/** COUI 原生开关；尺寸、按压与拖动反馈由组件统一。 */
@Composable
internal fun CouiSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    onDragCheckedChange: ((Boolean) -> Unit)? = onCheckedChange
) {
    CouiNativeSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        dark = CouiTheme.colorScheme.onSurface.luminance() > 0.5f,
        interactionSource = interactionSource,
        onDragCheckedChange = onDragCheckedChange
    )
}

@Composable
private fun ExchangePasswordRow(
    saved: Boolean,
    needsPassword: Boolean,
    loggedIn: Boolean,
    onSave: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    var editing by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Txt(
                when {
                    !loggedIn -> "登录后才能设置祭献密码"
                    saved -> "密码已保存，右侧可编辑"
                    else -> "未设置祭献密码（即当前账号的密码）"
                },
                size = 13.sp,
                color = if (loggedIn && saved) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (loggedIn && needsPassword) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDB382C))
                )
            }
        }
        if (loggedIn) {
            Spacer(Modifier.width(12.dp))
            Txt(
                if (saved) "编辑密码" else "设置密码",
                size = 12.sp,
                weight = FontWeight.SemiBold,
                color = colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { editing = true }
                    .padding(vertical = 2.dp)
            )
        }
    }
    if (loggedIn && editing) {
        ExchangePasswordDialog(
            hasSaved = saved,
            onDismiss = { editing = false },
            onConfirm = { value ->
                onSave(value)
                editing = false
            }
        )
    }
}

/** 眼睛图标：开着画瞳孔，闭着加一道斜杠。 */
@Composable
internal fun EyeGlyph(open: Boolean, tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val line = 1.3.dp.toPx()
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
            width = line,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )
        val almond = Path().apply {
            moveTo(w * 0.08f, h * 0.5f)
            cubicTo(w * 0.30f, h * 0.19f, w * 0.70f, h * 0.19f, w * 0.92f, h * 0.5f)
            cubicTo(w * 0.70f, h * 0.81f, w * 0.30f, h * 0.81f, w * 0.08f, h * 0.5f)
            close()
        }
        drawPath(almond, tint, style = stroke)
        if (open) {
            drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.5f, h * 0.5f))
        } else {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.84f),
                end = Offset(w * 0.84f, h * 0.16f),
                strokeWidth = line,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}

/** 祭献密码弹窗：标题 + 安全输入框 + 保存/取消。 */
@Composable
private fun ExchangePasswordDialog(
    hasSaved: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (glassAllowed() && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else null
    val state = rememberTextFieldState()
    val password = state.text.toString()
    var reveal by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // 独立窗口首帧焦点还没落定，晚一点再请求焦点并拉起键盘。
    LaunchedEffect(Unit) {
        delay(140)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }
    com.itos.coui.dialog.Dialog(
        onDismissRequest = onDismiss,
        title = if (hasSaved) "修改祭献密码" else "设置祭献密码",
        dark = dark,
        backdrop = windowBackdrop,
        material = material,
        confirmAction = CouiDialogAction(
            text = "保存",
            onClick = { onConfirm(password.trim()) },
            enabled = password.isNotBlank(),
            style = CouiDialogActionStyle.Primary,
            colors = CouiDialogDefaults.primaryActionColors(colors.accent)
        ),
        dismissAction = CouiDialogAction(text = "取消", onClick = onDismiss),
        neutralAction = if (hasSaved) {
            CouiDialogAction(text = "清除密码", onClick = { onConfirm("") })
        } else null,
        content = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 12.dp)
            ) {
                BasicSecureTextField(
                    state = state,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    textStyle = TextStyle(color = colors.onSurface, fontSize = 16.sp),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = if (reveal) KeyboardType.PasswordVisible
                            else KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = { _ ->
                        val current = state.text.toString().trim()
                        if (current.isNotEmpty()) onConfirm(current)
                    },
                    textObfuscationMode = if (reveal) TextObfuscationMode.Visible
                        else TextObfuscationMode.RevealLastTyped,
                    decorator = { innerTextField ->
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .padding(vertical = 8.dp)
                                ) {
                                    if (state.text.isEmpty()) {
                                        Txt(
                                            "输入新密码",
                                            size = 16.sp,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    innerTextField()
                                }
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .clickable { reveal = !reveal }
                                        .padding(4.dp)
                                ) {
                                    EyeGlyph(open = reveal, tint = colors.onSurfaceVariant)
                                }
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.onSurface.copy(alpha = 0.22f))
                            )
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                Txt(
                    "密码与当前账号绑定，只加密保存在本机；切换账号后需要为新账号重新填写。",
                    size = 11.sp,
                    color = colors.onSurfaceVariant,
                    lineHeight = 1.5f
                )
            }
        }
    )
}

@Composable
private fun AutoTaskRow(
    title: String,
    desc: String,
    link: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onLink: () -> Unit,
    alert: Boolean = false
) {
    val colors = CouiTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 2.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(title, size = 14.sp, color = colors.onSurface)
                if (alert) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDB382C))
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(
                    desc,
                    size = 11.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                Txt(
                    link,
                    size = 12.sp,
                    weight = FontWeight.SemiBold,
                    color = colors.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onLink)
                        .padding(vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        CouiSwitch(checked, onCheckedChange)
    }
}

/** txt 附件是否可以内联展示：下载完且正文读出来了才替换附件区 */
@Composable
private fun downloadTxt(
    entry: AttachmentStore.Entry?,
    txt: String?,
    key: String,
    downloaded: Boolean,
    onNeed: (String) -> Unit
): Boolean {
    val name = entry?.name ?: key.substringAfter("|")
    val isTxt = AttachmentStore.kindOf(name) == "txt"
    if (!isTxt) return false
    if (!downloaded) return false
    if (txt == null) {
        LaunchedEffect(key) { onNeed(key) }
        return false
    }
    return true
}

/** 附件卡片下方的操作按钮：打开文件 / 复制全文 / 自由复制 */
@Composable
private fun AttachActionRow(
    downloaded: Boolean,
    txt: String?,
    onOpen: () -> Unit,
    onCopy: (() -> Unit)?,
    onFree: (() -> Unit)?
) {
    val colors = CouiTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // txt 已内联成正文：不再给「打开文件」，只留复制类按钮
        if (txt == null) SmallAction("打开文件", enabled = downloaded, onClick = onOpen)
        if (txt != null && onCopy != null) SmallAction("复制全文", onClick = onCopy)
        if (txt != null && onFree != null) SmallAction("自由复制", onClick = onFree)
    }
}

@Composable
private fun SmallAction(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = CouiTheme.colorScheme
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.accent.copy(alpha = if (enabled) 0.14f else 0.06f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Txt(
            text,
            size = 12.sp,
            color = if (enabled) colors.accent else colors.onSurfaceVariant.copy(alpha = 0.6f),
            weight = FontWeight.Medium
        )
    }
}

/** 按文件类型区分的图标：不同底色 + 类型缩写 */
@Composable
private fun FileTypeIcon(name: String, size: Dp) {
    val kind = AttachmentStore.kindOf(name)
    val tint = when (kind) {
        "txt" -> Color(0xFF7E9CBF)
        "pdf" -> Color(0xFFD47C79)
        "word" -> Color(0xFF7E9FD6)
        "pages" -> Color(0xFFDDB173)
        "archive" -> Color(0xFFA79AC0)
        "apk" -> Color(0xFF7FB894)
        "image" -> Color(0xFF83B7B4)
        else -> Color(0xFF9AA0A8)
    }
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.25.dp.toPx()
        // 纸张轮廓 + 折角，去掉原来的纯色底
        val doc = androidx.compose.ui.graphics.Path().apply {
            moveTo(0.16f * w, 0.08f * h)
            lineTo(0.62f * w, 0.08f * h)
            lineTo(0.84f * w, 0.30f * h)
            lineTo(0.84f * w, 0.92f * h)
            lineTo(0.16f * w, 0.92f * h)
            close()
        }
        drawPath(doc, color = tint, style = Stroke(width = stroke))
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(0.62f * w, 0.08f * h),
            end = androidx.compose.ui.geometry.Offset(0.62f * w, 0.30f * h),
            strokeWidth = stroke
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(0.62f * w, 0.30f * h),
            end = androidx.compose.ui.geometry.Offset(0.84f * w, 0.30f * h),
            strokeWidth = stroke
        )
        when (kind) {
            "image" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = androidx.compose.ui.geometry.Offset(0.26f * w, 0.44f * h),
                    size = androidx.compose.ui.geometry.Size(0.48f * w, 0.30f * h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                val mountain = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0.28f * w, 0.72f * h)
                    lineTo(0.42f * w, 0.56f * h)
                    lineTo(0.52f * w, 0.66f * h)
                    lineTo(0.60f * w, 0.54f * h)
                    lineTo(0.72f * w, 0.72f * h)
                }
                drawPath(mountain, color = tint, style = Stroke(width = stroke))
                drawCircle(tint, radius = 1.6.dp.toPx(), center = androidx.compose.ui.geometry.Offset(0.64f * w, 0.50f * h))
            }
            "archive" -> {
                drawLine(
                    color = tint,
                    start = androidx.compose.ui.geometry.Offset(0.50f * w, 0.38f * h),
                    end = androidx.compose.ui.geometry.Offset(0.50f * w, 0.84f * h),
                    strokeWidth = stroke
                )
                for (i in 0..3) {
                    val y = (0.42f + i * 0.10f) * h
                    drawLine(
                        color = tint,
                        start = androidx.compose.ui.geometry.Offset(0.44f * w, y),
                        end = androidx.compose.ui.geometry.Offset(0.56f * w, y),
                        strokeWidth = stroke
                    )
                }
            }
            "apk" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = androidx.compose.ui.geometry.Offset(0.28f * w, 0.44f * h),
                    size = androidx.compose.ui.geometry.Size(0.44f * w, 0.30f * h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                drawCircle(tint, radius = 1.5.dp.toPx(), center = androidx.compose.ui.geometry.Offset(0.40f * w, 0.54f * h))
                drawCircle(tint, radius = 1.5.dp.toPx(), center = androidx.compose.ui.geometry.Offset(0.60f * w, 0.54f * h))
            }
            else -> {
                val lines = if (kind == "pdf") 3 else 3
                for (i in 0 until lines) {
                    val y = (0.46f + i * 0.11f) * h
                    val endX = if (i == lines - 1) 0.58f else 0.72f
                    drawLine(
                        color = tint.copy(alpha = if (i == 0) 0.85f else 0.6f),
                        start = androidx.compose.ui.geometry.Offset(0.26f * w, y),
                        end = androidx.compose.ui.geometry.Offset(endX * w, y),
                        strokeWidth = stroke
                    )
                }
            }
        }
    }
}

/** 找出文本里的裸链接，供可选中文本标注用 */
private fun findBareLinks(text: String): List<Pair<IntRange, String>> {
    val out = ArrayList<Pair<IntRange, String>>()
    for (m in BARE_URL.findAll(text)) {
        var raw = m.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '\'', '"')
        if (raw.length <= 4) continue
        val href = if (raw.startsWith("http")) raw else "https://$raw"
        val range = m.range.first until (m.range.first + raw.length)
        if (out.any { it.first.first < range.last && range.first < it.first.last }) continue
        out.add(range to href)
    }
    return out
}

/** 可长按选中复制的文本，链接仍可点开 */
@Composable
private fun SelectableLinkText(text: String, size: androidx.compose.ui.unit.TextUnit, color: Color, onOpen: (String) -> Unit) {
    val accent = CouiTheme.colorScheme.accent
    val open = rememberUpdatedState(onOpen)
    val annotated = remember(text, accent) {
        val links = findBareLinks(text)
        if (links.isEmpty()) AnnotatedString(text)
        else buildAnnotatedString {
            var last = 0
            for ((range, href) in links) {
                append(text.substring(last, range.first))
                withLink(
                    LinkAnnotation.Url(
                        href,
                        TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)),
                        LinkInteractionListener { open.value(href) }
                    )
                ) { append(text.substring(range.first, range.last + 1)) }
                last = range.last + 1
            }
            if (last < text.length) append(text.substring(last))
        }
    }
    BasicText(
        text = annotated,
        style = TextStyle(color = color, fontSize = size, lineHeight = (size.value * 1.55f).sp)
    )
}

/** 「我的」页三个功能入口卡片：等宽、图标在上文字在下。 */
@Composable
private fun ProfileFeatureCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    showNewDot: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.container.copy(alpha = 0.72f))
            .clickable { onClick() }
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconImg(icon, 24.dp, colors.onSurface)
            Spacer(Modifier.height(6.dp))
            Txt(label, size = 13.sp, weight = FontWeight.Medium, color = colors.onSurface, maxLines = 1)
        }
        if (showNewDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 9.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
            )
        }
    }
}

/** 个人主页：概览头部 + 主题/日志/相册分段选择器（内容可横划切换）+ 相册详情 Sheet。 */
@Composable
private fun ProfileContent(
    pvm: ProfileViewModel?,
    fallbackUid: String,
    fallbackName: String,
    followed: Boolean,
    onToggleFollow: () -> Unit,
    onOpenThread: (ThreadItem) -> Unit,
    onExternal: (String) -> Unit,
    onImage: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenAlbum: (ProfileAlbum) -> Unit,
    onCloseAlbum: () -> Unit,
    onOpenBlog: (ProfileBlog) -> Unit,
    onThumbNeeded: (ThreadItem) -> Unit,
    bottomPad: Dp = 32.dp,
    showFollow: Boolean = true,
    readTids: Set<Long> = emptySet(),
    isMyPage: Boolean = false,
    watchEntries: List<HistoryStore.Entry> = emptyList(),
    historyEntries: List<HistoryStore.Entry> = emptyList(),
    watchListState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    historyListState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    onOpenWatch: (String, String) -> Unit = { _, _ -> },
    onClearWatch: () -> Unit = {},
    onDeleteWatch: (List<Long>) -> Unit = {},
    onWatchSelectionCount: (Int) -> Unit = {},
    onWatchSelecting: (Boolean) -> Unit = {},
    onOpenHistory: (String, String) -> Unit = { _, _ -> },
    onClearHistory: () -> Unit = {},
    onDeleteHistory: (List<Long>) -> Unit = {},
    onHistorySelectionCount: (Int) -> Unit = {},
    onHistorySelecting: (Boolean) -> Unit = {},
    onEnsureLoaded: () -> Unit = {},
    exitSignal: Int = 0,
    selectAllSignal: Int = 0,
    clearSelectionSignal: Int = 0,
    blockedWords: List<String> = emptyList(),
    watchWords: List<String> = emptyList(),
    blurBg: Boolean = false,
    pageBackdrop: CouiBackdrop? = null,
    chromeActive: Boolean = false,
    onOpenPoints: () -> Unit = {},
    onOpenMessages: () -> Unit = {},
    onOpenMessage: (String, String) -> Unit = { _, _ -> },
    hasNewMessage: Boolean = false,
    showPoints: Boolean = false,
    blocked: Boolean = false,
    onUnblock: () -> Unit = {},
) {
    val overlayChrome = LocalOverlayChrome.current
    val vm = pvm ?: return
    val colors = CouiTheme.colorScheme
    val uid = vm.uid.ifBlank { fallbackUid }
    val ov = vm.overview
    val name = ov?.username?.takeIf { it.isNotBlank() }
        ?: vm.displayName.ifBlank { fallbackName }.ifBlank { "用户 $uid" }
    val avatar = ov?.avatar?.takeIf { it.isNotBlank() }
        ?: if (AccountUid.isValid(uid)) Site.avatarUrl(uid) else ""
    // 搜索统一走全站同款搜索框并在提交后进入结果页，不再实时过滤当前分段列表。
    val query = ""
    val displayLevel = UserLevelStore.get(uid).takeIf { it.isNotBlank() }
        ?: ov?.level?.takeIf { it.isNotBlank() }.orEmpty()
    val threadCount = ov?.threadsCount?.takeIf { it.isNotBlank() }
        ?: vm.threads?.threads?.size?.toString() ?: "—"
    val hasProfileData = vm.networkLoaded || ov != null || vm.blogs.isNotEmpty() || vm.albums.isNotEmpty()
    val blogCount = ov?.blogsCount?.takeIf { it.isNotBlank() }
        ?: if (hasProfileData) vm.blogs.size.toString() else "—"
    val albumCount = ov?.albumsCount?.takeIf { it.isNotBlank() }
        ?: if (hasProfileData) vm.albums.size.toString() else "—"
    val own = isMyPage
    val tabKeys = remember(own) {
        if (own) listOf("watch", "history", "threads", "blogs", "albums")
        else listOf("threads", "blogs", "albums")
    }
    // 「我的」页：头像信息随滚动上移收起，分段标签在信息收起后吸附在顶栏下方；
    // 列表通过动态 topInset 让首项始终贴在头部下方，避免大片空白或错位。
    val ownInfoPx = remember { mutableIntStateOf(0) }
    val ownChipsPx = remember { mutableIntStateOf(0) }
    val ownCollapse = remember { mutableFloatStateOf(0f) }
    val watchShown = remember(watchEntries, blockedWords) {
        if (own) watchEntries.filter { !ContentPrefs.hit(it.title, blockedWords) } else emptyList()
    }
    val segSource = rememberCouiBackdrop()
    val pager = rememberPagerState(
        initialPage = if (own) vm.selfTab.coerceIn(0, 4) else 0,
        pageCount = { tabKeys.size }
    )
    val scope = rememberCoroutineScope()
    val threadListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val blogListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val albumListState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(vm.selfTab) {
        if (own && vm.selfTab in tabKeys.indices && pager.currentPage != vm.selfTab) {
            pager.animateScrollToPage(vm.selfTab)
        }
    }
    LaunchedEffect(pager.settledPage) {
        if (own && pager.settledPage in tabKeys.indices) {
            if (vm.selfTab != pager.settledPage) vm.selfTab = pager.settledPage
            // 收藏（0）和浏览记录（1）只展示本地数据；初次进入主题/日志/相册时再触发自动刷新。
            if (pager.settledPage >= 2) onEnsureLoaded()
        }
    }
    // 导航胶囊单击「我」：按当前所在分段把对应内容列表滚回顶部。
    // 同样只响应信号增量，避免切换分段时误触回顶。
    var seenProfileTopSignal by remember { androidx.compose.runtime.mutableIntStateOf(vm.scrollTopSignal) }
    LaunchedEffect(vm.scrollTopSignal) {
        if (vm.scrollTopSignal != seenProfileTopSignal) {
            seenProfileTopSignal = vm.scrollTopSignal
            val st = if (own) when (pager.settledPage) {
                0 -> watchListState
                1 -> historyListState
                2 -> threadListState
                3 -> blogListState
                else -> albumListState
            } else when (pager.settledPage) {
                0 -> threadListState
                1 -> blogListState
                else -> albumListState
            }
            if (st.firstVisibleItemIndex != 0 || st.firstVisibleItemScrollOffset != 0) {
                st.animateScrollToItem(0)
            }
            if (own && ownCollapse.floatValue > 0f) {
                animate(
                    initialValue = ownCollapse.floatValue,
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) { v, _ -> ownCollapse.floatValue = v }
            }
        }
    }
    if (ov == null && vm.threads == null && vm.loading && !blocked) {
        SideEffect { if (chromeActive && overlayChrome != null) overlayChrome.value = false }
        Box(Modifier.fillMaxSize().padding(top = LocalBarInset.current))
        CouiLoadingDialog("正在加载个人主页…", pageBackdrop)
        return
    }
    if (ov == null && vm.threads == null && vm.error != null && !blocked) {
        SideEffect { if (chromeActive && overlayChrome != null) overlayChrome.value = false }
        Column(
            Modifier.fillMaxSize().padding(top = LocalBarInset.current + 90.dp).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Txt(vm.error ?: "个人主页加载失败", size = 14.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Txt(
                "点此重试", size = 14.sp, color = colors.accent,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onRetry() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        return
    }
    SideEffect { if (chromeActive && overlayChrome != null) overlayChrome.value = blurBg }
    val density = LocalDensity.current
    val barInset = LocalBarInset.current
    var headerH by remember { mutableStateOf(0.dp) }
    val listTop = if (headerH > 0.dp) headerH else barInset
    val listBlur = rememberPageBlur()
    val listBackdrop = rememberCouiBackdrop(drawSource = {
        if (listBlur.ready) drawLayer(listBlur.layer)
    })
    val activeHeaderList = if (own) when (tabKeys.getOrNull(pager.currentPage)) {
        "watch" -> watchListState
        "history" -> historyListState
        "threads" -> threadListState
        "blogs" -> blogListState
        else -> albumListState
    } else null
    val medalNav = LocalMedalNav.current
    val headerInfo: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(62.dp).clip(CircleShape).background(colors.container),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatar.isNotBlank()) {
                        NetImage(avatar, Modifier.fillMaxSize(), crop = true)
                    } else {
                        IconImg(CouiIcons.Filled.UserCircle, 34.dp, colors.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt(
                        name, size = 18.sp, weight = FontWeight.Bold, color = colors.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    if (displayLevel.isNotBlank()) {
                        Txt(
                            displayLevel, size = 12.sp, color = colors.accent,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Txt(
                        "UID：" + uid, size = 12.sp, color = colors.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    val bio = ov?.bio.orEmpty()
                    if (bio.isNotBlank()) {
                        Spacer(Modifier.height(1.dp))
                        Txt(
                            bio, size = 12.sp, color = colors.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (showFollow) {
                    Spacer(Modifier.width(10.dp))
                    if (blocked) {
                        val blockedLabelColor = if (CouiTheme.isDark) Color.White else Color.Black
                        Box(
                            Modifier
                                .widthIn(min = 92.dp)
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFFF8A80)),
                            contentAlignment = Alignment.Center
                        ) {
                            Txt(
                                "已屏蔽",
                                size = 14.sp,
                                weight = FontWeight.Medium,
                                color = blockedLabelColor
                            )
                        }
                    } else {
                        var messageButtonBounds by remember(uid) {
                            mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
                        }
                        CouiButton(
                            modifier = Modifier
                                .widthIn(min = 60.dp)
                                .height(40.dp)
                                .onGloballyPositioned { messageButtonBounds = it.boundsInRoot() },
                            onClick = {
                                recordPageSpot(messageThreadBoundsKey(uid), messageButtonBounds)
                                onOpenMessage(uid, name)
                            },
                            backdrop = null,
                            dark = CouiTheme.isDark,
                            style = CouiButtonStyle.Secondary,
                            themeTint = colors.accent,
                            colors = CouiButtonDefaults.secondaryColors(CouiTheme.isDark),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                        ) {
                            CouiText(
                                text = "私信",
                                kind = CouiTextKind.Button,
                                color = CouiButtonDefaults.secondaryColors(CouiTheme.isDark).content,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        FollowToggleButton(followed, onToggleFollow)
                    }
                }
            }
            if (showPoints && !blocked) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileFeatureCard(
                        modifier = Modifier.weight(1f).markSpot("points"),
                        icon = StarVector,
                        label = "积分",
                        onClick = onOpenPoints
                    )
                    ProfileFeatureCard(
                        modifier = Modifier.weight(1f).markSpot("medal-shop"),
                        icon = CouiIcons.Filled.Certificate,
                        label = "勋章",
                        onClick = medalNav.onOpenShop
                    )
                    ProfileFeatureCard(
                        modifier = Modifier.weight(1f).markSpot("messages"),
                        icon = ReplyVector,
                        label = "消息",
                        onClick = onOpenMessages,
                        showNewDot = hasNewMessage
                    )
                }
            }
        }
    }
    val headerChips: @Composable () -> Unit = {
        if (blocked) {
            // 已屏蔽用户不展示分段选择器，内容区改为解除屏蔽提示。
        } else if (own) {
            val chipTabs = listOf(
                0 to "收藏 ${watchShown.size}",
                1 to "浏览记录 ${historyEntries.size}",
                2 to "主题 $threadCount",
                3 to "日志 $blogCount",
                4 to "照片 $albumCount",
            )
            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                DiscoverSubTabs(
                    tabs = chipTabs,
                    base = 0,
                    selected = pager.currentPage,
                    backdrop = segSource,
                    onSelect = { tab ->
                        scope.launch { pager.animateScrollToPage(tab.coerceIn(0, 4)) }
                    }
                )
            }
        } else {
            SegmentedControl(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                labels = listOf("主题 $threadCount", "日志 $blogCount", "相册 $albumCount"),
                selectedIndex = pager.currentPage,
                backdrop = if (android.os.Build.VERSION.SDK_INT >= 34) segSource else null,
                onSelected = { tab ->
                    scope.launch { pager.animateScrollToPage(tab.coerceIn(0, 2)) }
                },
                dark = CouiTheme.isDark
            )
        }
    }
    val profilePager: @Composable (Dp, Dp) -> Unit = { indicatorTop, ownPaneTop ->
        val paneTop = if (own) ownPaneTop else listTop
        DiscoverPull(
            refreshing = vm.refreshing,
            onRefresh = onRetry,
            atTop = {
                val st = if (own) when (pager.currentPage) {
                    0 -> watchListState
                    1 -> historyListState
                    2 -> threadListState
                    3 -> blogListState
                    else -> albumListState
                } else when (pager.currentPage) {
                    0 -> threadListState
                    1 -> blogListState
                    else -> albumListState
                }
                !st.canScrollBackward && (!own || ownCollapse.floatValue <= 0f)
            },
            modifier = Modifier.fillMaxSize(),
            topInset = indicatorTop,
        ) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                key = { tabKeys[it] }
            ) { tab ->
                when (tabKeys.getOrNull(tab)) {
                    "watch" -> HistoryView(
                        watchEntries,
                        watchListState,
                        onOpenWatch,
                        onClearWatch,
                        blocked = blockedWords,
                        watch = watchWords,
                        exitSignal = exitSignal,
                        selectAllSignal = selectAllSignal,
                        clearSelectionSignal = clearSelectionSignal,
                        onSelectionCount = onWatchSelectionCount,
                        onSelectionMode = onWatchSelecting,
                        onDeleteSelected = onDeleteWatch,
                        emptyText = "还没有收藏",
                        deleteText = "移除",
                        markBounds = true,
                        backdrop = null,
                        blur = blurBg,
                        topInset = paneTop,
                        bottomPad = bottomPad,
                        active = pager.currentPage == tab,
                        showCount = false,
                        headerNote = "暂仅支持本地收藏，不支持上传/拉取云端收藏内容，以免请求太过频繁触发论坛奇奇怪怪的风控",
                        onImage = onImage,
                        onThumbNeeded = onThumbNeeded
                    )
                    "history" -> HistoryView(
                        historyEntries,
                        historyListState,
                        onOpenHistory,
                        onClearHistory,
                        blocked = blockedWords,
                        watch = watchWords,
                        // 浏览记录是「看过什么」的账本，不再被屏蔽词隐藏；
                        // 否则刚打开过的帖子会静默消失，看起来像没记录。
                        applyBlocked = false,
                        exitSignal = exitSignal,
                        selectAllSignal = selectAllSignal,
                        clearSelectionSignal = clearSelectionSignal,
                        onSelectionCount = onHistorySelectionCount,
                        onSelectionMode = onHistorySelecting,
                        onDeleteSelected = onDeleteHistory,
                        emptyText = "还没有浏览记录",
                        deleteText = "删除",
                        markBounds = true,
                        backdrop = null,
                        blur = blurBg,
                        topInset = paneTop,
                        bottomPad = bottomPad,
                        active = pager.currentPage == tab,
                        showCount = false,
                        onImage = onImage,
                        onThumbNeeded = onThumbNeeded
                    )
                    "threads" -> ProfileThreadsPane(
                        threads = vm.threads?.threads.orEmpty(),
                        loading = vm.loading && vm.threads == null,
                        query = query,
                        bottomPad = bottomPad,
                        listState = threadListState,
                        onOpenThread = onOpenThread,
                        onThumbNeeded = onThumbNeeded,
                        onImage = onImage,
                        readTids = readTids,
                        topInset = paneTop,
                    )
                    "blogs" -> ProfileBlogsPane(
                        blogs = vm.blogs,
                        loading = vm.loading && vm.blogs.isEmpty(),
                        query = query,
                        bottomPad = bottomPad,
                        listState = blogListState,
                        onOpen = onOpenBlog,
                        topInset = paneTop,
                    )
                    else -> ProfileAlbumsPane(
                        albums = vm.albums,
                        loading = vm.loading && vm.albums.isEmpty(),
                        query = query,
                        bottomPad = bottomPad,
                        listState = albumListState,
                        onOpenAlbum = onOpenAlbum,
                        topInset = paneTop,
                    )
                }
            }
        }
    }
    val activeListNow = rememberUpdatedState(activeHeaderList)
    val collapseConn = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy == 0f) return Offset.Zero
                val max = ownInfoPx.intValue.toFloat()
                if (max <= 0f) return Offset.Zero
                val list = activeListNow.value ?: return Offset.Zero
                // 列表在中间位置时不抢它的滚动；只有在列表顶边才让头部先折叠/回弹。
                if (list.canScrollBackward) return Offset.Zero
                val cur = ownCollapse.floatValue
                // available.y：手指向下拖为正、向上拖为负；折叠量随向上滚动增大。
                val next = (cur - dy).coerceIn(0f, max)
                val collapseDelta = next - cur
                if (collapseDelta == 0f) return Offset.Zero
                ownCollapse.floatValue = next
                // onPreScroll 返回的是「消耗掉的滚动量」，符号必须与 available.y 一致：
                // 手指上滑 dy<0，折叠量增加，应返回负值把这段滚动吃掉，列表才会停在顶部等头部先折叠。
                return Offset(0f, -collapseDelta)
            }
        }
    }
    val ownInfoPxNow = ownInfoPx.intValue.coerceAtLeast(0)
    val ownCollapsePx = ownCollapse.floatValue.coerceIn(0f, ownInfoPxNow.toFloat())
    val ownRemainInfoDp = with(density) { (ownInfoPxNow - ownCollapsePx).coerceAtLeast(0f).toDp() }
    val ownChipsDp = with(density) { ownChipsPx.intValue.coerceAtLeast(0).toDp() }
    val ownListTop = barInset + ownRemainInfoDp + ownChipsDp
    val ownChipsStuck = ownInfoPxNow > 0 && ownCollapsePx >= ownInfoPxNow.toFloat() - 0.5f
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxH = maxHeight
        Box(Modifier.matchParentSize().couiBackdrop(listBackdrop))
        Box(
            Modifier
                .fillMaxSize()
                .then(if (blurBg) Modifier.capturePageBlur(listBlur) else Modifier)
        ) {
            if (blocked) {
                Box(
                    Modifier.fillMaxSize().padding(top = listTop).padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Txt(
                            "你已屏蔽该用户。其发布内容会先隐藏，解除屏蔽后才会展开。",
                            size = 15.sp,
                            color = colors.onSurfaceVariant,
                            align = TextAlign.Center,
                            lineHeight = 1.55f
                        )
                        CouiCapsuleButton(
                            text = "解除屏蔽",
                            onClick = onUnblock,
                            primary = true,
                            modifier = Modifier.widthIn(min = 144.dp).height(42.dp)
                        )
                    }
                }
            } else if (own) {
                Box(Modifier.fillMaxSize().nestedScroll(collapseConn)) {
                    profilePager(ownListTop, ownListTop)
                }
                // 头像与三张功能卡：随折叠位移整体上移收进顶栏。
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(top = barInset)
                        .zIndex(1f)
                        .offset { IntOffset(0, -ownCollapsePx.roundToInt()) }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                ownCollapse.floatValue = (ownCollapse.floatValue - dragAmount)
                                    .coerceIn(0f, ownInfoPx.intValue.toFloat())
                            }
                        }
                ) {
                    Box(Modifier.fillMaxWidth().onSizeChanged { ownInfoPx.intValue = it.height }) {
                        headerInfo()
                    }
                }
            } else {
                profilePager(listTop, listTop)
            }
        }
        // 顶栏与吸顶分段标签共用一张连续渐变模糊面，避免两个 TopAppBarSurface 拼接处出现断层；
        // 仍在采样层之外，不会把自身录进 listBackdrop。
        if (own) {
            val stickyHeight = if (!blocked && ownChipsStuck) barInset + ownChipsDp else barInset
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(stickyHeight)
                    .zIndex(2f)
            ) {
                if (blurBg) {
                    TopAppBarSurface(
                        modifier = Modifier.matchParentSize(),
                        backdrop = listBackdrop,
                        referenceBlurRadius = with(density) { 30f.toDp() },
                        gradientSpeed = 3f,
                        gradientColor = colors.background,
                        dark = CouiTheme.isDark,
                    ) {
                        Box(Modifier.fillMaxSize())
                    }
                } else {
                    Box(Modifier.fillMaxSize().background(colors.background))
                }
            }
            if (!blocked) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(top = barInset + ownRemainInfoDp)
                        .zIndex(3f)
                ) {
                    Box(Modifier.fillMaxWidth().onSizeChanged { ownChipsPx.intValue = it.height }) {
                        headerChips()
                    }
                }
            }
        } else {
            OverlayScrollHeader(
                onHeight = { h -> if (h != headerH) headerH = h },
                backdrop = if (blurBg) listBackdrop else null,
            ) {
                headerInfo()
                headerChips()
            }
        }
    }
    val album = vm.albumOpen
    if (album != null && !blocked) {
        AlbumSheet(
            album = album,
            photos = vm.albumPhotos,
            loading = vm.albumLoading,
            notice = vm.albumNotice,
            noticeHtml = vm.albumNoticeHtml,
            onOpen = onExternal,
            onImage = onImage,
            onClose = onCloseAlbum
        )
    }
    val tabKey = tabKeys.getOrNull(pager.currentPage)
    val profileLoadingMessage = if (blocked) null else when {
        vm.albumOpen != null && vm.albumLoading -> "正在加载相册…"
        vm.albumOpen == null && tabKey == "threads" && vm.loading && vm.threads == null -> "正在加载主题…"
        vm.albumOpen == null && tabKey == "blogs" && vm.loading &&
            vm.blogs.isEmpty() && !vm.refreshing -> "正在加载日志…"
        vm.albumOpen == null && tabKey == "albums" && vm.loading &&
            vm.albums.isEmpty() && !vm.refreshing -> "正在加载相册…"
        else -> null
    }
    if (profileLoadingMessage != null) CouiLoadingDialog(profileLoadingMessage, pageBackdrop)
}

private object AccountUid {
    fun isValid(uid: String): Boolean =
        uid.isNotBlank() && uid.length in 1..10 && uid[0] != '0' && uid.all(Char::isDigit)
}

@Composable
private fun ProfileThreadsPane(
    threads: List<ThreadItem>,
    loading: Boolean,
    query: String,
    bottomPad: Dp,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenThread: (ThreadItem) -> Unit,
    onThumbNeeded: (ThreadItem) -> Unit,
    onImage: (String) -> Unit,
    readTids: Set<Long> = emptySet(),
    topInset: Dp = 0.dp,
) {
    val colors = CouiTheme.colorScheme
    val openPointTag = LocalOpenTag.current
    val q = query.trim()
    val shown = if (q.isEmpty()) threads else threads.filter {
        it.title.contains(q, ignoreCase = true) || it.author.contains(q, ignoreCase = true)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp + topInset, bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      if (loading) {
        item(key = "profile-thread-loading") {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) { }
        }
      } else if (shown.isEmpty()) {
        item(key = "profile-thread-empty") {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Txt(
                    if (q.isNotEmpty()) "没有找到包含「$q」的主题" else "还没有发布过主题",
                    size = 13.sp, color = colors.onSurfaceVariant
                )
            }
        }
      } else {
        items(shown, key = { it.tid }) { t ->
            LaunchedEffect(t.tid, t.thumbs.size) {
                if (t.thumbs.isEmpty()) onThumbNeeded(t)
            }
            val isRead = t.tid.toLongOrNull()?.let { it in readTids } == true
            CardBox(
                onClick = { onOpenThread(t) },
                read = isRead,
                boundsKey = threadBoundsKey(t.url)
            ) {
                Column {
                    val tags = threadTagLinksOf(
                        t.board to t.boardUrl,
                        t.typeName to t.typeUrl.ifBlank { t.boardUrl }
                    )
                    if (tags.isNotEmpty()) {
                        ThreadTagRow(tags, onTagClick = { tag ->
                            if (tag.url.isNotBlank()) openPointTag(tag.url, tag.label)
                        })
                        Spacer(Modifier.height(6.dp))
                    }
                    Txt(
                        t.title,
                        modifier = Modifier.fillMaxWidth(),
                        size = 15.sp,
                        weight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    val meta = listOf(
                        t.date, "回复 ${t.replies}", "查看 ${t.views}"
                    ).filter { it.isNotBlank() && !it.endsWith(" ") }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Txt(meta, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                    }
                    val gateHint = LocalThreadHint.current(t.tid)
                    if (!gateHint.isNullOrBlank()) {
                        ThreadGateHint(t.tid)
                    } else if (t.thumbs.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        ThumbsGrid(t.thumbs, onImage)
                    }
                }
            }
        }
      }
    }
}

@Composable
private fun ProfileBlogsPane(
    blogs: List<ProfileBlog>,
    loading: Boolean,
    query: String,
    bottomPad: Dp,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpen: (ProfileBlog) -> Unit,
    topInset: Dp = 0.dp,
) {
    val colors = CouiTheme.colorScheme
    val q = query.trim()
    val shown = if (q.isEmpty()) blogs else blogs.filter {
        it.title.contains(q, ignoreCase = true) || it.summary.contains(q, ignoreCase = true)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp + topInset, bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      if (loading) {
        item(key = "profile-blog-loading") {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) { }
        }
      } else if (shown.isEmpty()) {
        item(key = "profile-blog-empty") {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Txt(
                    if (q.isNotEmpty()) "没有找到包含「$q」的日志" else "还没有发布过日志",
                    size = 13.sp, color = colors.onSurfaceVariant
                )
            }
        }
      } else {
        items(shown, key = { it.id }) { b ->
            CardBox(onClick = { onOpen(b) }, boundsKey = blogBoundsKey(b.url)) {
                Column {
                    if (b.thumb.isNotBlank()) {
                        Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)).background(colors.container)) {
                            NetImage(b.thumb, Modifier.fillMaxSize(), crop = true)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Txt(b.title, size = 15.sp, weight = FontWeight.Medium, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 1.35f)
                    if (b.summary.isNotBlank()) {
                        Spacer(Modifier.height(5.dp))
                        Txt(b.summary, size = 12.sp, color = colors.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis, lineHeight = 1.4f)
                    }
                    Spacer(Modifier.height(6.dp))
                    val meta = buildList {
                        if (b.date.isNotBlank()) add(b.date)
                        if (b.reads.isNotBlank()) add("${b.reads} 次阅读")
                        if (b.comments.isNotBlank()) add("${b.comments} 个评论")
                    }.joinToString(" · ")
                    if (meta.isNotBlank()) Txt(meta, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                }
            }
        }
      }
    }
}

@Composable
private fun ProfileAlbumsPane(
    albums: List<ProfileAlbum>,
    loading: Boolean,
    query: String,
    bottomPad: Dp,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenAlbum: (ProfileAlbum) -> Unit,
    topInset: Dp = 0.dp,
) {
    val colors = CouiTheme.colorScheme
    val q = query.trim()
    val shown = if (q.isEmpty()) albums else albums.filter { it.title.contains(q, ignoreCase = true) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().then(Modifier.largeTopBarNestedScroll()),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp + topInset, bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      if (loading) {
        item(key = "profile-album-loading") {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) { }
        }
      } else if (shown.isEmpty()) {
        item(key = "profile-album-empty") {
            Box(Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Txt(
                    if (q.isNotEmpty()) "没有找到包含「$q」的相册" else "还没有创建相册",
                    size = 13.sp, color = colors.onSurfaceVariant
                )
            }
        }
      } else {
        items(shown, key = { it.id }) { al ->
            CardBox(onClick = { onOpenAlbum(al) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(82.dp).clip(RoundedCornerShape(12.dp)).background(colors.container),
                        contentAlignment = Alignment.Center
                    ) {
                        if (al.cover.isNotBlank()) NetImage(al.cover, Modifier.fillMaxSize(), crop = true)
                        else IconImg(CouiIcons.Filled.Album, 28.dp, colors.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(al.title, size = 15.sp, weight = FontWeight.Medium, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (al.count.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Txt("${al.count} 张图片", size = 12.sp, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
      }
    }
}

/** 相册图片半屏：个人主页和全站相册搜索共用。 */
@Composable
private fun AlbumSheet(
    album: ProfileAlbum,
    photos: List<String>,
    loading: Boolean,
    notice: String,
    noticeHtml: String = "",
    onOpen: (String) -> Unit = {},
    onImage: (String) -> Unit,
    onClose: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    SideEffect { PreviewGallery.register(photos) }
    CouiSheet(
        title = album.title.ifBlank { "相册" },
        onDismiss = onClose,
        scrollableContent = false
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 430.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (loading) {
                Box(Modifier.fillMaxWidth().height(72.dp))
            } else if (photos.isEmpty()) {
                AlbumNoticeText(
                    html = noticeHtml,
                    fallback = notice.ifBlank { "这个相册暂时没有可查看的图片" },
                    onOpen = onOpen
                )
            } else {
                photos.chunked(2).forEach { pair ->
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { url ->
                            Box(
                                Modifier.weight(1f).height(146.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.container)
                            ) {
                                NetImage(url, Modifier.fillMaxSize(), onClick = { onImage(url) }, crop = true)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** 相册提示按网页原来的段落排，链接保持可点。 */
@Composable
private fun AlbumNoticeText(html: String, fallback: String, onOpen: (String) -> Unit) {
    val colors = CouiTheme.colorScheme
    val paragraphs = remember(html) { Site.noticeParagraphs(html) }
    if (paragraphs.isEmpty()) {
        Txt(
            fallback,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
            size = 14.sp,
            color = colors.onSurface,
            lineHeight = 1.55f
        )
        return
    }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
        paragraphs.forEachIndexed { index, spans ->
            if (index > 0) Spacer(Modifier.height(8.dp))
            AlbumNoticeParagraph(spans, onOpen)
        }
    }
}

@Composable
private fun AlbumNoticeParagraph(spans: List<NoticeSpan>, onOpen: (String) -> Unit) {
    val colors = CouiTheme.colorScheme
    val accent = colors.accent
    val open = rememberUpdatedState(onOpen)
    val annotated = remember(spans, accent) {
        buildAnnotatedString {
            for (span in spans) {
                if (span.url.isNotBlank()) {
                    withLink(
                        LinkAnnotation.Url(
                            span.url,
                            TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)),
                            LinkInteractionListener { open.value(span.url) }
                        )
                    ) { append(span.text) }
                } else {
                    append(span.text)
                }
            }
        }
    }
    BasicText(
        text = annotated,
        style = TextStyle(color = colors.onSurface, fontSize = 14.sp, lineHeight = 21.7.sp)
    )
}

/** 文本展示半屏 Sheet：支持链接跳转、长按自由选择任意文本复制 */
@Composable
private fun FileTextDialog(title: String, text: String, onOpen: (String) -> Unit, onClose: () -> Unit) {
    val colors = CouiTheme.colorScheme
    CouiSheet(
        title = title.ifBlank { "附件正文" },
        onDismiss = onClose,
        // 正文自身负责滚动与文本选择，避免 Sheet 与选区拖拽抢手势
        scrollableContent = false
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(end = 4.dp)
        ) {
            SelectionContainer {
                SelectableLinkText(text, 14.sp, colors.onSurface, onOpen)
            }
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(6.dp))
        Txt(
            "长按可自由选择并复制文本",
            size = 11.sp,
            color = colors.onSurfaceVariant
        )
    }
}

/** 附件管理：已下载列表，复用浏览记录的长按多选与删除胶囊 */
@Composable
private fun AttachManagerPage(
    entries: List<AttachmentStore.Entry>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenThread: (AttachmentStore.Entry) -> Unit,
    onView: (AttachmentStore.Entry) -> Unit,
    onSelectionCount: (Int) -> Unit,
    onDeleteSelected: (List<Long>) -> Unit,
    onSelectionMode: (Boolean) -> Unit,
    exitSignal: Int = 0,
    selectAllSignal: Int = 0,
    clearSelectionSignal: Int = 0,
    backdrop: com.itos.coui.backdrop.CouiBackdrop? = null,
    blur: Boolean = false
) {
    val colors = CouiTheme.colorScheme
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    LaunchedEffect(selecting, selected.size) {
        onSelectionCount(if (selecting) selected.size else 0)
        onSelectionMode(selecting)
    }
    LaunchedEffect(exitSignal) {
        if (exitSignal > 0) { selecting = false; selected = emptySet() }
    }
    var seenSelectAll by remember { androidx.compose.runtime.mutableIntStateOf(selectAllSignal) }
    LaunchedEffect(selectAllSignal) {
        if (selectAllSignal != seenSelectAll) {
            seenSelectAll = selectAllSignal
            if (selecting) {
                val all = entries.map { it.id }.toSet()
                selected = if (all.isNotEmpty() && selected.size >= all.size) emptySet() else all
            }
        }
    }
    var seenClearSelection by remember { androidx.compose.runtime.mutableIntStateOf(clearSelectionSignal) }
    LaunchedEffect(clearSelectionSignal) {
        if (clearSelectionSignal != seenClearSelection) {
            seenClearSelection = clearSelectionSignal
            if (selecting) selected = emptySet()
        }
    }
    LaunchedEffect(entries.size) {
        if (entries.isEmpty()) { selecting = false; selected = emptySet() }
    }
    if (entries.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Txt("还没有下载过附件", size = 14.sp, color = colors.onSurfaceVariant)
        }
        return
    }
    val selectionBlur = rememberPageBlur()
    val selectionBackdrop = rememberCouiBackdrop(drawSource = {
        if (selectionBlur.ready) drawLayer(selectionBlur.layer)
    })
    var deleteChromeReady by remember { mutableStateOf(false) }
    var holdSelectionBlur by remember { mutableStateOf(false) }
    val fallbackDelete = !blur
    LaunchedEffect(selecting, blur) {
        if (selecting) {
            holdSelectionBlur = blur
            if (!blur) deleteChromeReady = true
            else {
                delay(120)
                deleteChromeReady = true
            }
        } else {
            deleteChromeReady = false
            if (holdSelectionBlur) {
                delay(240)
                holdSelectionBlur = false
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize().couiBackdrop(selectionBackdrop))
        Box(
            Modifier
                .fillMaxSize()
                .then(if ((selecting || holdSelectionBlur) && blur) Modifier.capturePageBlur(selectionBlur) else Modifier)
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().background(colors.background),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp + LocalBarInset.current, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Txt(
                    "共 ${entries.size} 个附件 · 长按可多选",
                    Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    size = 12.sp,
                    color = colors.onSurfaceVariant
                )
            }
            items(entries, key = { it.id }) { e ->
                val picked = e.id in selected
                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (picked) Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.5.dp, colors.accent, RoundedCornerShape(18.dp))
                            else Modifier
                        )
                ) {
                    CardBox(
                        onClick = {
                            if (selecting) selected = if (picked) selected - e.id else selected + e.id
                            else onView(e)
                        },
                        onLongClick = {
                            selecting = true
                            selected = selected + e.id
                        }
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            FileTypeIcon(e.name, 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Txt(
                                    e.name,
                                    size = 14.sp,
                                    weight = FontWeight.Medium,
                                    color = colors.onSurface
                                    // 文件名不限行数，右侧按钮固定宽度，不会压到一起
                                )
                                Spacer(Modifier.height(4.dp))
                                Txt(
                                    listOf(AttachmentStore.sizeText(e.size), historyTime(e.ts))
                                        .joinToString(" · "),
                                    size = 11.sp,
                                    color = colors.onSurfaceVariant
                                )
                                if (e.title.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Txt(
                                        "来自：" + e.title,
                                        size = 11.sp,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                TinyAction("查看原帖", threadBoundsKey(e.url)) { onOpenThread(e) }
                                Spacer(Modifier.height(6.dp))
                                TinyAction("查看文件") { onView(e) }
                            }
                        }
                    }
                }
            }
        }
        }
        AnimatedVisibility(
            visible = selecting && (!blur || deleteChromeReady),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(
                    if (fallbackDelete) Modifier
                        .windowInsetsPadding(WindowInsets.systemBars)
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)
                    else Modifier
                ),
            enter = slideInVertically(
                animationSpec = tween(240, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(210, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(140))
        ) {
            CouiDeleteCapsule(
                text = "删除",
                enabled = selected.isNotEmpty(),
                backdrop = if (blur) selectionBackdrop else null,
                onClick = {
                    val ids = selected.toList()
                    selected = emptySet()
                    selecting = false
                    onDeleteSelected(ids)
                }
            )
        }
    }
}

/** 列表右侧的小按钮，固定宽度避免被长文件名挤压 */
@Composable
private fun TinyAction(text: String, boundsKey: String? = null, onClick: () -> Unit) {
    val colors = CouiTheme.colorScheme
    Box(
        Modifier
            .width(64.dp)
            .markSpot(boundsKey)
            .clip(RoundedCornerShape(9.dp))
            .background(colors.accent.copy(alpha = 0.13f))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Txt(text, size = 11.sp, color = colors.accent, weight = FontWeight.Medium)
    }
}

/** 权限/金币附件：下载前先说明要求，用户确认才下载 */
@Composable
private fun AttachInfoDialog(
    name: String,
    meta: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    CouiConfirmDialog(
        title = "下载附件",
        message = buildString {
            append(name.ifBlank { "附件" })
            if (meta.isNotBlank()) append("\n").append(meta)
            append("\n\n附件需要阅读权限或金币，确认后开始下载。已购买过不会再扣金币。")
        },
        confirmText = "确认下载",
        onConfirm = onConfirm,
        onDismiss = onCancel
    )
}

/** 购买附件：展示售价与购买后余额，确认后走 attachpay POST */
@Composable
private fun AttachBuyDialog(
    name: String,
    price: String,
    balance: String,
    busy: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    CouiConfirmDialog(
        title = "购买附件",
        message = buildString {
            append(name.ifBlank { "附件" })
            if (price.isNotBlank()) append("\n售价：").append(price)
            if (balance.isNotBlank()) append("\n购买后余额：").append(balance)
            append("\n\n金币由站点结算，已购买过再次下载不扣费。")
            if (busy) append("\n\n正在购买…")
        },
        confirmText = if (busy) "购买中…" else "购买并下载",
        onConfirm = onConfirm,
        onDismiss = { if (!busy) onCancel() },
        confirmEnabled = !busy
    )
}

/** 账号管理：标题栏固定，新增收到右上角 + 里，列表由官方 Sheet 负责滚动。 */
@Composable
private fun AccountDialog(
    accounts: List<Accounts.Acc>,
    currentId: String?,
    onSelect: (Accounts.Acc) -> Unit,
    onDelete: (Accounts.Acc) -> Unit,
    onAdd: () -> Unit,
    onClose: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    CouiSheet(title = "账号管理", onDismiss = onClose, addAction = onAdd) {
        if (accounts.isEmpty()) {
            Txt("还没有保存的账号", modifier = Modifier.padding(vertical = 18.dp), size = 13.sp, color = colors.onSurfaceVariant)
        }
        accounts.forEach { acc ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(acc) }
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (acc.avatar.isNotBlank()) {
                    AsyncImage(model = acc.avatar, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(38.dp).clip(CircleShape))
                } else {
                    Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                        IconImg(CouiIcons.Filled.UserCircle, 26.dp, colors.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Txt(acc.name, size = 14.sp, color = colors.onSurface)
                    if (acc.id == currentId) Txt("当前账号", size = 11.sp, color = colors.accent)
                }
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onDelete(acc) },
                    contentAlignment = Alignment.Center
                ) { IconTrash() }
            }
        }
    }
}

/** 内容偏好：屏蔽词/用户 / 特别关注。 */
@Composable
private fun ContentPrefDialog(
    kind: Int,
    items: List<String>,
    blockedUsers: List<BlockedUser> = emptyList(),
    onAdd: (List<String>) -> Unit,
    onDelete: (String) -> Unit,
    onUnblockUser: (String, String) -> Unit = { _, _ -> },
    onClose: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val title = if (kind == 0) "屏蔽词/用户" else "特别关注"
    // 添加态不再单占一行副标题，说明并入输入框提示词，省掉一行高度。
    val addPlaceholder = if (kind == 1) {
        "一行一个关键词或正则，命中标题的帖子标题前会加 ✨；不区分大小写，支持批量粘贴"
    } else {
        "一行一个关键词或正则，命中标题的帖子会从列表中隐藏；不区分大小写，支持批量粘贴"
    }
    var adding by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    val pager = rememberPagerState(pageCount = { if (kind == 0) 2 else 1 })
    val scope = rememberCoroutineScope()
    val usersTab = kind == 0 && pager.currentPage == 1
    CouiSheet(
        title = title,
        onDismiss = onClose,
        addAction = if (!adding && !usersTab) {
            { text = ""; adding = true }
        } else null
    ) {
        // 列表与添加态行高不同，直接切换会让面板瞬间跳一截。
        // 用淡入 + 轻微位移衔接，并让高度跟着动画过渡。
        AnimatedContent(
            targetState = adding,
            transitionSpec = {
                ContentTransform(
                    targetContentEnter = fadeIn(tween(200, easing = pageMotionEasing)) +
                        slideInVertically(tween(240, easing = pageMotionEasing)) { h -> h / 14 },
                    initialContentExit = fadeOut(tween(140)) +
                        slideOutVertically(tween(180, easing = pageMotionEasing)) { h -> -h / 14 },
                    targetContentZIndex = 1f,
                    sizeTransform = SizeTransform(clip = false)
                )
            },
            label = "content-pref-add"
        ) { isAdding ->
            Column(Modifier.fillMaxWidth()) {
                if (isAdding) {
                    UnderlinedTextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 118.dp),
                        value = text,
                        onValueChange = { text = it },
                        autoFocus = true,
                        clearable = false,
                        minLines = 3,
                        maxLines = 5,
                        placeholder = addPlaceholder,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Pill("取消", {
                            adding = false
                            text = ""
                        }, primary = false, fillWidth = true, modifier = Modifier.weight(1f))
                        Pill("添加", {
                            val parsed = ContentPrefs.parseBatch(text)
                            if (parsed.isNotEmpty()) {
                                onAdd(parsed)
                                text = ""
                                adding = false
                            }
                        }, primary = true, fillWidth = true, modifier = Modifier.weight(1f))
                    }
                } else if (kind == 0) {
                    Column(Modifier.fillMaxWidth()) {
                        SegmentedControl(
                            modifier = Modifier.fillMaxWidth(),
                            labels = listOf("关键字", "用户"),
                            selectedIndex = pager.currentPage.coerceIn(0, 1),
                            onSelected = { target ->
                                scope.launch { pager.animateScrollToPage(target.coerceIn(0, 1)) }
                            },
                            backdrop = null,
                            dark = CouiTheme.isDark
                        )
                        Spacer(Modifier.height(10.dp))
                        val wordsHeight = 36f + if (items.isEmpty()) 46f else 54f * items.size
                        val usersHeight = 54f + if (blockedUsers.isEmpty()) 46f else 58f * blockedUsers.size
                        val pageHeight = (if (pager.currentPage == 0) wordsHeight else usersHeight)
                            .coerceIn(140f, 380f).dp
                        HorizontalPager(
                            state = pager,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(pageHeight)
                                .animateContentSize(animationSpec = androidx.compose.animation.core.tween(220)),
                            beyondViewportPageCount = 1,
                        ) { page ->
                            if (page == 0) {
                                PrefWordListPage(
                                    items = items,
                                    tip = "命中标题的帖子会从列表中隐藏；不区分大小写，支持正则",
                                    emptyText = "还没有关键词或正则",
                                    onDelete = onDelete,
                                    modifier = Modifier.fillMaxSize(),
                                    scrollable = true
                                )
                            } else {
                                PrefUserListPage(
                                    users = blockedUsers,
                                    tip = "被屏蔽用户的主题会从列表中隐藏，其回复会折叠；可在帖子作者菜单中添加或取消屏蔽",
                                    onUnblockUser = onUnblockUser,
                                    modifier = Modifier.fillMaxSize(),
                                    scrollable = true
                                )
                            }
                        }
                    }
                } else {
                    PrefWordListPage(
                        items = items,
                        tip = "命中标题的帖子标题前会加 ✨；不区分大小写，支持正则",
                        emptyText = "还没有关键词或正则",
                        onDelete = onDelete
                    )
                }
            }
        }
    }
}

/** 内容偏好面板的关键词列表页；屏蔽词管理里与用户页组成可横划切换的分页。 */
@Composable
private fun PrefWordListPage(
    items: List<String>,
    tip: String,
    emptyText: String,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    Column(
        modifier.fillMaxWidth().then(
            if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
        )
    ) {
        Txt(tip, size = 12.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
        if (items.isEmpty()) {
            Txt(
                emptyText,
                modifier = Modifier.padding(vertical = 10.dp),
                size = 13.sp,
                color = colors.onSurfaceVariant
            )
        } else {
            items.forEach { w ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Txt(w, size = 14.sp, color = colors.onSurface, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { onDelete(w) },
                        contentAlignment = Alignment.Center
                    ) { IconTrash() }
                }
            }
        }
    }
}

/** 内容偏好面板的屏蔽用户列表页。 */
@Composable
private fun PrefUserListPage(
    users: List<BlockedUser>,
    tip: String,
    onUnblockUser: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    Column(
        modifier.fillMaxWidth().then(
            if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
        )
    ) {
        Txt(tip, size = 12.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
        if (users.isEmpty()) {
            Txt(
                "还没有屏蔽用户",
                modifier = Modifier.padding(vertical = 10.dp),
                size = 13.sp,
                color = colors.onSurfaceVariant
            )
        } else {
            users.forEach { user ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Txt(
                            user.name.ifBlank { "用户 " + user.uid },
                            size = 14.sp,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (user.name.isNotBlank() && user.uid.isNotBlank()) {
                            Txt(
                                "UID：" + user.uid,
                                size = 11.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { onUnblockUser(user.uid, user.name) },
                        contentAlignment = Alignment.Center
                    ) { IconTrash() }
                }
            }
        }
    }
}

/** 从当前帖子标题挑词，一键加入特别关注或屏蔽词。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitlePickDialog(
    title: String,
    blockedWords: List<String>,
    watchWords: List<String>,
    onAdd: (Int, List<String>) -> Unit,
    onClose: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val buttonText = if (dark) Color.White else Color.Black
    val words = remember(title) { TitleKeywords.split(title) }
    var selected by remember(title) { mutableStateOf<Set<String>>(emptySet()) }
    val enabled = selected.isNotEmpty()

    CouiSheet(title = "标题选词助筛帖", onDismiss = onClose) {
        Column(Modifier.fillMaxWidth()) {
            Txt("从这条标题里挑词，加入你的内容偏好", size = 12.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                Txt("当前标题", size = 11.sp, weight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Txt("点按词语选择，可多选", size = 11.sp, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.onSurface.copy(alpha = 0.05f))
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Txt(
                    title,
                    size = 13.sp,
                    color = colors.onSurface,
                    lineHeight = 1.55f,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt("候选词", size = 11.sp, color = colors.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Txt(
                    if (selected.isEmpty()) "未选择" else "已选 ${selected.size} 个",
                    size = 11.sp,
                    weight = if (selected.isEmpty()) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (selected.isEmpty()) colors.onSurfaceVariant else colors.accent
                )
            }
            Spacer(Modifier.height(8.dp))
            if (words.isEmpty()) {
                Txt("这条标题没有可拆分的候选词，可到设置页手动添加。", size = 12.sp, color = colors.onSurfaceVariant)
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    words.forEach { word ->
                        val picked = word in selected
                        val inBlocked = blockedWords.any { ContentPrefs.sameRule(it, word) }
                        val inWatch = watchWords.any { ContentPrefs.sameRule(it, word) }
                        Row(
                            Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (picked) colors.accent.copy(alpha = 0.11f)
                                    else colors.onSurface.copy(alpha = 0.055f)
                                )
                                .border(
                                    1.dp,
                                    if (picked) colors.accent.copy(alpha = 0.34f) else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    selected = if (picked) selected - word else selected + word
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (picked) {
                                PickCheck(colors.accent)
                                Spacer(Modifier.width(5.dp))
                            }
                            Txt(
                                word,
                                size = 12.sp,
                                weight = if (picked) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (picked) colors.accent else colors.onSurface,
                                maxLines = 1,
                                lineHeight = 1.25f
                            )
                            if (inBlocked || inWatch) {
                                Spacer(Modifier.width(5.dp))
                                Txt(
                                    if (inBlocked) "已屏蔽" else "已关注",
                                    size = 9.sp,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Txt(
                if (selected.isEmpty()) "至少选择 1 个词后，才能加入词库"
                else "已选 ${selected.size} 个词 · 已在词库中的词会自动跳过",
                size = 11.sp,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(9.dp))
            // 关注用浅暖黄、屏蔽用浅红；降低底色的饱和度，让 emoji 本身更清楚。
            // 文本颜色只跟随深浅色模式，不随按钮是否可点变化。
            val watchColors = CouiDialogActionColors(
                surface = Color(0x4DFFD666),
                content = buttonText,
                disabledSurface = Color(0x1FFFD666),
                disabledContent = buttonText
            )
            val blockColors = CouiDialogActionColors(
                surface = Color(0xFFFF8A80),
                content = buttonText,
                disabledSurface = Color(0x59FF8A80),
                disabledContent = buttonText
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CouiCapsuleButton(
                    text = "✨ 特别关注",
                    enabled = enabled,
                    primary = true,
                    fillWidth = true,
                    modifier = Modifier.weight(1f),
                    actionColors = watchColors,
                    onClick = { onAdd(1, selected.toList()) }
                )
                CouiCapsuleButton(
                    text = "🚫 屏蔽词",
                    enabled = enabled,
                    primary = true,
                    fillWidth = true,
                    modifier = Modifier.weight(1f),
                    actionColors = blockColors,
                    onClick = { onAdd(0, selected.toList()) }
                )
            }
        }
    }
}

@Composable
private fun PickCheck(tint: Color) {
    Box(Modifier.size(13.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(8.dp)) {
            val p = androidx.compose.ui.graphics.Path()
            p.moveTo(size.width * 0.10f, size.height * 0.52f)
            p.lineTo(size.width * 0.38f, size.height * 0.80f)
            p.lineTo(size.width * 0.90f, size.height * 0.20f)
            drawPath(p, color = Color.White, style = Stroke(width = 1.5.dp.toPx()))
        }
    }
}

/** 更新日志：新增功能排最前并带「- ✨」，调整优化与修复用灰色「- 」条目 */
@Composable
private fun ChangelogDialog(releases: List<Changelog.Release>, onClose: () -> Unit) {
    CouiInfoDialog(
        title = "更新日志",
        confirmText = "知道了",
        onConfirm = onClose
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            ReleaseList(releases)
        }
    }
}

/** 特色功能：和更新日志同款弹窗，按分组列出用户能直接感知到的能力 */
@Composable
private fun FeaturesDialog(onClose: () -> Unit) {
    val colors = CouiTheme.colorScheme
    CouiInfoDialog(
        title = "特色功能",
        confirmText = "知道了",
        onConfirm = onClose
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Features.groups.forEachIndexed { idx, group ->
                Txt(
                    group.title,
                    modifier = Modifier.padding(top = if (idx == 0) 2.dp else 12.dp, bottom = 4.dp),
                    size = 13.sp,
                    weight = FontWeight.SemiBold,
                    color = colors.accent
                )
                group.items.forEach { item ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Txt("·", size = 12.sp, color = colors.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Txt(item, size = 12.sp, color = colors.onSurface, lineHeight = 1.55f)
                    }
                }
            }
        }
    }
}

/** 首次安装的告知弹窗：个人学习研究作品，不得用于商业用途 */
@Composable
private fun FirstRunNoticeDialog(onDismiss: () -> Unit) {
    CouiConfirmDialog(
        title = "欢迎使用 GameMale 客户端",
        message = listOf(
            "本应用为个人学习研究作品，非 GameMale 官方客户端，不得用于任何商业用途，也不提供任何付费服务。",
            "应用内展示的帖子、图片与附件均来自原站点，版权归站点及原作者所有；请遵守站点规则和当地法律法规。",
            "登录状态、浏览记录、收藏与已下载附件只保存在本机，不会上传到第三方服务器；卸载应用会一并清除。",
            "继续使用即表示你已阅读并理解上述说明。"
        ).joinToString("\n\n"),
        confirmText = "我已了解",
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        showCancel = false
    )
}

@Composable
private fun NoticeLine(text: String) {
    val colors = CouiTheme.colorScheme
    Row(Modifier.padding(vertical = 4.dp)) {
        Txt("·", size = 12.sp, color = colors.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Txt(text, size = 12.sp, color = colors.onSurface, lineHeight = 1.65f)
    }
}

/** 升级后首次启动的弹窗：只列本次跨越的版本区间 */
@Composable
private fun UpgradeLogDialog(releases: List<Changelog.Release>, onDismiss: () -> Unit) {
    CouiInfoDialog(
        title = "已更新到 " + releases.first().version,
        confirmText = "知道了",
        onConfirm = onDismiss
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Txt("以下是这次更新带来的变化", size = 12.sp, color = CouiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp))
            ReleaseList(releases, compact = true)
        }
    }
}

@Composable
private fun ReleaseList(releases: List<Changelog.Release>, compact: Boolean = false) {
    val colors = CouiTheme.colorScheme
    releases.forEachIndexed { idx, r ->
        if (idx > 0 || compact) {
            Txt(
                if (compact) "v" + r.version else r.version,
                modifier = Modifier.padding(vertical = if (compact) 8.dp else 6.dp),
                size = if (compact) 13.sp else 14.sp,
                weight = FontWeight.SemiBold,
                color = colors.accent
            )
        } else {
            Txt(
                r.version,
                modifier = Modifier.padding(vertical = 6.dp),
                size = 14.sp,
                weight = FontWeight.SemiBold,
                color = colors.accent
            )
        }
        r.features.forEach { f ->
            Row(Modifier.padding(vertical = 3.dp)) {
                Txt("- ✨", size = 12.sp, color = colors.accent)
                Spacer(Modifier.width(6.dp))
                Txt(f, size = 12.sp, color = colors.onSurface, lineHeight = 1.55f)
            }
        }
        r.changes.forEach { f ->
            Row(Modifier.padding(vertical = 3.dp)) {
                Txt("-", size = 12.sp, color = colors.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Txt(f, size = 12.sp, color = colors.onSurfaceVariant, lineHeight = 1.55f)
            }
        }
        r.fixes.forEach { f ->
            Row(Modifier.padding(vertical = 3.dp)) {
                Txt("-", size = 12.sp, color = colors.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Txt(f, size = 12.sp, color = colors.onSurfaceVariant, lineHeight = 1.55f)
            }
        }
    }
}

/** 复制图标（两个叠起来的圆角方框） */
@Composable
private fun IconCopy() {
    val c = CouiTheme.colorScheme.onSurface
    Canvas(Modifier.size(20.dp)) {
        val sw = 1.6.dp.toPx()
        val w = size.width
        val h = size.height
        val r = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
        // 后层
        drawRoundRect(
            color = c,
            topLeft = androidx.compose.ui.geometry.Offset(w * 0.16f, h * 0.10f),
            size = androidx.compose.ui.geometry.Size(w * 0.52f, h * 0.60f),
            cornerRadius = r,
            style = androidx.compose.ui.graphics.drawscope.Stroke(sw)
        )
        // 前层
        drawRoundRect(
            color = c,
            topLeft = androidx.compose.ui.geometry.Offset(w * 0.32f, h * 0.30f),
            size = androidx.compose.ui.geometry.Size(w * 0.52f, h * 0.60f),
            cornerRadius = r,
            style = androidx.compose.ui.graphics.drawscope.Stroke(sw)
        )
    }
}

/** 字体大小图标：COUI 图标集没有字号图标，用大小两个字母表示。 */
@Composable
private fun IconFontSize(tint: Color) {
    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Txt("Aa", size = 13.sp, weight = FontWeight.Bold, color = tint, maxLines = 1)
    }
}

/** 删除图标统一用 COUI 原生 Delete，关注管理、屏蔽词/用户与账号管理保持一致。 */
@Composable
private fun IconTrash(tint: Color? = null) {
    val c = tint ?: CouiTheme.colorScheme.onSurfaceVariant
    IconImg(CouiIcons.Outlined.Delete, 20.dp, c)
}

/**
 * 屏蔽词图标：圆圈加一道斜杠，跟系统的禁止符号一致。
 * COUI 图标集里没有这个形状，直接用 Canvas 画。
 */
@Composable
private fun IconNoEntry(size: Dp = 20.dp) {
    val c = CouiTheme.colorScheme.onSurface
    Canvas(Modifier.size(size)) {
        val sw = 1.8.dp.toPx()
        val r = this.size.minDimension * 0.42f
        drawCircle(color = c, radius = r, style = Stroke(width = sw))
        // 斜杠压在圆内，两端各留一点，避免出圈
        val k = r * 0.7071f
        drawLine(
            color = c,
            start = androidx.compose.ui.geometry.Offset(center.x - k * 0.86f, center.y - k * 0.86f),
            end = androidx.compose.ui.geometry.Offset(center.x + k * 0.86f, center.y + k * 0.86f),
            strokeWidth = sw
        )
    }
}

/** 未登录时的提示页 */
@Composable
private fun LoginPromptView(onLogin: () -> Unit) {
    val colors = CouiTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Txt("还没有登录", size = 17.sp, weight = FontWeight.Bold, color = colors.onSurface)
            Spacer(Modifier.height(10.dp))
            Txt(
                "未登录时无法加载帖子，请先登录再刷新。",
                size = 13.sp,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Pill("去登录", onLogin, primary = true)
        }
    }
}

/** 版块因用户组等级不足打不开时的提示页 */
@Composable
private fun UpgradeView(loading: Boolean, onOpenSite: () -> Unit) {
    val colors = CouiTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Txt("该版块暂时打不开", size = 17.sp, weight = FontWeight.Bold, color = colors.onSurface)
            Spacer(Modifier.height(10.dp))
            Txt(
                "用户组等级不足，请到原站提升后再刷新。",
                size = 13.sp,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Pill("去原站做任务升级", onOpenSite, primary = true)
            if (loading) {
                Spacer(Modifier.height(18.dp))
                MiniSpinner()
            }
        }
    }
}

/** 板块标签：ChipTab 原样渲染。点标签切列表，右侧图标负责关注/取消关注。 */
@Composable
private fun BoardTagChip(
    label: String,
    selected: Boolean,
    followed: Boolean,
    backdrop: CouiBackdrop,
    dark: Boolean,
    onOpen: () -> Unit,
    onFollow: (() -> Unit)?,
) {
    val colors = CouiTheme.colorScheme
    if (android.os.Build.VERSION.SDK_INT >= 34) {
        ChipTab(
            selected = selected,
            onClick = onOpen,
            label = label,
            backdrop = backdrop,
            dark = dark,
            contentColor = if (selected) Color.White else CouiChipTabDefaults.contentColor(dark),
            selectedColor = colors.accent,
            selectedContentColor = Color.White,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
            ),
            icon = if (onFollow == null) null else {
                {
                    TagFollowIcon(
                        followed = followed,
                        color = if (selected) Color.White else CouiChipTabDefaults.contentColor(dark),
                        onFollow = onFollow,
                    )
                }
            },
        )
    } else {
        // Android 14 以下 ChipTab 的凝光着色器不可用，退回 COUI 官方 Button 胶囊。
        val contentColor = if (selected) Color.White else CouiChipTabDefaults.contentColor(dark)
        val btnColors = if (selected) CouiButtonDefaults.primaryColors(colors.accent)
        else CouiButtonDefaults.secondaryColors(dark)
        CouiButton(
            onClick = onOpen,
            backdrop = null,
            dark = dark,
            style = if (selected) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
            colors = btnColors,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = Modifier.height(28.dp)
        ) {
            if (onFollow != null) {
                TagFollowIcon(
                    followed = followed,
                    color = contentColor,
                    onFollow = onFollow,
                )
                Spacer(Modifier.width(2.dp))
            }
            CouiText(
                text = label,
                kind = CouiTextKind.Button,
                color = contentColor
            )
        }
    }
}

/** 标签关注热区：未关注显示 +，已关注显示 ✓，再点一次取消。点击不带动标签切换。 */
@Composable
private fun TagFollowIcon(
    followed: Boolean,
    color: Color,
    onFollow: () -> Unit,
) {
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .clickable(onClick = onFollow),
        contentAlignment = Alignment.Center
    ) {
        if (followed) DailyMarkCheck(color)
        else IconImg(CouiIcons.Filled.Add, 14.dp, color)
    }
}


/** 关注管理：长按拖动换序，右侧叉号删除。顺序即关注页展示顺序。 */
@Composable
private fun FollowManageList(
    follows: List<FollowStore.Entry>,
    dark: Boolean,
    onReorder: (Int, Int) -> Unit,
    onRemove: (String) -> Unit,
    onDraggingChange: (Boolean) -> Unit = {},
) {
    val colors = CouiTheme.colorScheme
    val rowHeight = 52.dp
    val rowPx = with(androidx.compose.ui.platform.LocalDensity.current) { rowHeight.toPx() }
    // 拖动期间列表结构完全不动：被拖的那行跟手，中间各行整体让位，
    // 手指抬起才回调一次排序。之前每越过半行就重排整行列表，
    // 行被重新组合、pointerInput 被重启，手势当场断掉，看起来「拖不动」。
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    var dragFrom by remember { mutableStateOf(-1) }
    var dragTo by remember { mutableStateOf(-1) }
    // 「全部关注」固定在第一行，不参与拖动；其余行只能在第 1 行及以后的范围里换位。
    val allEntry = follows.firstOrNull { it.kind == FollowStore.KIND_ALL }
    val rest = follows.filter { it.kind != FollowStore.KIND_ALL }
    Column {
        if (allEntry != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(26.dp))
                Column(Modifier.weight(1f)) {
                    Txt(allEntry.name, size = 14.sp, color = colors.onSurface, maxLines = 1)
                    Txt("全部已关注板块的合并列表，固定在首位", size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        rest.forEachIndexed { restIndex, entry ->
            val index = restIndex + 1
            val dragging = dragKey == entry.key
            val shift = when {
                dragging -> dragOffset
                dragFrom in 0..dragTo && index > dragFrom && index <= dragTo -> -rowPx
                dragTo in 0..dragFrom && index >= dragTo && index < dragFrom -> rowPx
                else -> 0f
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .zIndex(if (dragging) 1f else 0f)
                    .offset { androidx.compose.ui.unit.IntOffset(0, shift.toInt()) }
                    .background(if (dragging) colors.card else Color.Transparent)
                    .pointerInput(entry.key, rest.size) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragKey = entry.key
                                dragFrom = index
                                dragTo = index
                                dragOffset = 0f
                                onDraggingChange(true)
                            },
                            onDrag = { change, delta ->
                                change.consume()
                                dragOffset += delta.y
                                val steps = Math.round(dragOffset / rowPx)
                                dragTo = (dragFrom + steps).coerceIn(1, rest.size)
                            },
                            onDragEnd = {
                                val from = dragFrom
                                val to = dragTo
                                dragKey = null
                                dragOffset = 0f
                                dragFrom = -1
                                dragTo = -1
                                onDraggingChange(false)
                                if (from > 0 && to > 0 && from != to) onReorder(from, to)
                            },
                            onDragCancel = {
                                dragKey = null
                                dragOffset = 0f
                                dragFrom = -1
                                dragTo = -1
                                onDraggingChange(false)
                            }
                        )
                    }
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧是拖动把手（三条横线），右侧是垃圾桶删除。
                IconImg(DragHandleVector, 16.dp, colors.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Txt(entry.name, size = 14.sp, color = colors.onSurface, maxLines = 1)
                    if (entry.kind == "tag") {
                        Txt("标签", size = 11.sp, color = colors.onSurfaceVariant)
                    }
                }
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onRemove(entry.key) },
                    contentAlignment = Alignment.Center
                ) {
                    IconTrash()
                }
            }
        }
    }
}

// ———————————————————————— 我的积分 ————————————————————————

private fun pointsDateOf(raw: String): LocalDate? =
    runCatching { LocalDate.parse(raw.trim()) }.getOrNull()

private fun pointsDateLabel(raw: String): String =
    raw.trim().ifBlank { "不限" }

@Composable
private fun PointsView(
    state: PointsState,
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    onRetry: () -> Unit,
    onQuery: (CreditFilter) -> Unit,
    onPage: (Int) -> Unit,
    onOpenThread: (String, String) -> Unit,
    onLogin: () -> Unit = {}
) {
    val colors = CouiTheme.colorScheme
    // 从帖子详情返回时列表条目原先会以 appeared=false 进入组合，AnimatedVisibility
    // 先把所有条目折叠成 0 高度，LazyColumn 会把保存的滚动位置钳回顶部。
    // 如果外层列表状态已经滚动过，就直接按可见状态进入，保证恢复的位置不被裁掉。
    var appeared by remember {
        mutableStateOf(
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        )
    }
    LaunchedEffect(Unit) { if (!appeared) appeared = true }
    // 进程重建后恢复在积分页时兜底拉一次；已有数据不重复请求。
    LaunchedEffect(Unit) {
        if (!state.summaryLoading && !state.logLoading && state.summary == null &&
            state.logPage == null && state.error == null && state.logError == null && !state.needLogin
        ) {
            onRetry()
        }
    }
    var draft by remember { mutableStateOf(state.filter) }
    LaunchedEffect(state.filter) { draft = state.filter }
    var dateDialog by remember { mutableStateOf("") } // "start" / "end"
    var draftDate by remember { mutableStateOf(LocalDate.now()) }
    val options = remember(state.options) {
        if (state.options.usable()) state.options else CreditFilterOptions.defaults()
    }
    val today = LocalDate.now()
    val firstDay = LocalDate.of(2000, 1, 1)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background),
        state = listState,
        contentPadding = PaddingValues(
            start = 12.dp, end = 12.dp,
            top = 8.dp + LocalBarInset.current, bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.needLogin) {
            item {
                AnimatedVisibility(
                    visible = appeared,
                    enter = fadeIn(tween(240)) + slideInVertically(tween(280)) { it / 6 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 6 }
                ) {
                    CardBox {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Txt("登录后查看我的积分", size = 15.sp, weight = FontWeight.Medium, color = colors.onSurface)
                            Spacer(Modifier.height(10.dp))
                            CouiCapsuleButton(
                                text = "去登录",
                                onClick = onLogin,
                                primary = true,
                                modifier = Modifier.height(40.dp)
                            )
                        }
                    }
                }
            }
            return@LazyColumn
        }

        item {
            AnimatedVisibility(
                visible = appeared && (state.summary != null || state.summaryLoading || state.error != null),
                enter = fadeIn(tween(260)) + slideInVertically(tween(300)) { -it / 6 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 6 }
            ) {
                PointsSummaryCard(state, onRetry)
            }
        }

        item {
            AnimatedVisibility(
                visible = appeared && (state.logPage != null || state.logLoading || state.logError != null),
                enter = fadeIn(tween(280, delayMillis = 40)) +
                    slideInVertically(tween(320, delayMillis = 40)) { -it / 6 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 6 }
            ) {
                PointsFilterCard(
                    filter = draft,
                    options = options,
                    busy = state.logLoading,
                    onFilter = { draft = it },
                    onQuery = { onQuery(draft) },
                    onReset = {
                        val reset = CreditFilter()
                        draft = reset
                        onQuery(reset)
                    },
                    onPickStart = {
                        draftDate = pointsDateOf(draft.starttime) ?: today
                        dateDialog = "start"
                    },
                    onPickEnd = {
                        draftDate = pointsDateOf(draft.endtime) ?: today
                        dateDialog = "end"
                    }
                )
            }
        }

        val page = state.logPage
        if (page != null) {
            if (page.records.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Txt("没有符合条件的积分记录", size = 13.sp, color = colors.onSurfaceVariant)
                    }
                }
            } else {
                // 整页记录共用一张自适应高度的大卡片，条目采用接近设置页的紧凑内边距。
                item(key = "points-records-${page.pageNo}") {
                    AnimatedVisibility(
                        visible = appeared,
                        enter = fadeIn(tween(280, delayMillis = 60)) +
                            slideInVertically(tween(320, delayMillis = 60)) { it / 8 },
                        exit = fadeOut(tween(180))
                    ) {
                        CardBox {
                            Column(Modifier.fillMaxWidth()) {
                                page.records.forEachIndexed { idx, rec ->
                                    if (idx > 0) {
                                        Spacer(Modifier.height(10.dp))
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(colors.onSurfaceVariant.copy(alpha = 0.14f))
                                        )
                                        Spacer(Modifier.height(10.dp))
                                    }
                                    PointsRecordRow(rec, onOpenThread)
                                }
                            }
                        }
                    }
                }
            }
            if (page.pageCount > 1) {
                item {
                    PagerRow(page.pageNo, page.pageCount, page.pages) { url, _ ->
                        onPage(Points.pageOf(url))
                    }
                }
            }
        } else if (state.logLoading) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Txt("正在加载积分记录…", size = 13.sp, color = colors.onSurfaceVariant)
                }
            }
        }

        if (state.logError != null) {
            item {
                PointsMessageRow(state.logError, onRetry)
            }
        }
    }

    if (dateDialog.isNotEmpty()) {
        val startMode = dateDialog == "start"
        val start = pointsDateOf(draft.starttime)
        val end = pointsDateOf(draft.endtime)
        val minDate = if (startMode) firstDay else (start ?: firstDay).coerceAtMost(today)
        val maxDate = if (startMode) (end ?: today).coerceAtMost(today) else today
        PointsDateDialog(
            title = if (startMode) "选择开始日期" else "选择结束日期",
            initial = draftDate,
            minDate = minDate,
            maxDate = maxDate.coerceAtLeast(minDate),
            onDismiss = { dateDialog = "" },
            onConfirm = { picked ->
                draft = if (startMode) {
                    val oldEnd = pointsDateOf(draft.endtime)
                    val next = draft.copy(starttime = picked.toString())
                    if (oldEnd != null && picked > oldEnd) next.copy(endtime = "") else next
                } else {
                    draft.copy(endtime = picked.toString())
                }
                dateDialog = ""
            }
        )
    }
}

@Composable
private fun PointsSummaryCard(state: PointsState, onRetry: () -> Unit) {
    val colors = CouiTheme.colorScheme
    CardBox {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(
                    "积分明细", Modifier.weight(1f),
                    size = 16.sp, weight = FontWeight.Bold, color = colors.onSurface
                )
                AnimatedVisibility(
                    visible = state.summaryLoading,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(160))
                ) {
                    Txt("加载中…", size = 11.sp, color = colors.onSurfaceVariant)
                }
            }
            val summary = state.summary
            if (summary == null) {
                Spacer(Modifier.height(10.dp))
                if (state.error != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(
                            state.error, Modifier.weight(1f),
                            size = 13.sp, color = colors.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        CouiCapsuleButton(
                            text = "重试", onClick = onRetry, primary = false,
                            modifier = Modifier.height(34.dp)
                        )
                    }
                } else {
                    Txt("正在加载积分明细…", size = 13.sp, color = colors.onSurfaceVariant)
                }
            } else {
                Spacer(Modifier.height(10.dp))
                summary.balances.chunked(2).forEach { rowItems ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { b ->
                            PointsBalanceCell(b, Modifier.weight(1f))
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Txt("总积分", size = 12.sp, color = colors.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Txt(
                        summary.total.ifBlank { "—" },
                        size = 21.sp, weight = FontWeight.Bold, color = colors.accent
                    )
                }
                if (summary.formula.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Txt(summary.formula, size = 11.sp, color = colors.onSurfaceVariant)
                }
                if (state.error != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(
                            state.error, Modifier.weight(1f),
                            size = 12.sp, color = colors.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        CouiCapsuleButton(
                            text = "重试", onClick = onRetry, primary = false,
                            modifier = Modifier.height(32.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PointsBalanceCell(balance: CreditBalance, modifier: Modifier = Modifier) {
    val colors = CouiTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background.copy(alpha = 0.48f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Txt(balance.name, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt(
                balance.amount.ifBlank { "—" },
                size = 16.sp, weight = FontWeight.SemiBold, color = colors.onSurface, maxLines = 1
            )
            if (balance.unit.isNotBlank()) {
                Spacer(Modifier.width(3.dp))
                Txt(balance.unit, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PointsFilterCard(
    filter: CreditFilter,
    options: CreditFilterOptions,
    busy: Boolean,
    onFilter: (CreditFilter) -> Unit,
    onQuery: () -> Unit,
    onReset: () -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    CardBox {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(
                    "积分记录", Modifier.weight(1f),
                    size = 16.sp, weight = FontWeight.Bold, color = colors.onSurface
                )
                AnimatedVisibility(
                    visible = busy,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(160))
                ) {
                    Txt("正在查询…", size = 11.sp, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PointsDropdown(
                    label = "积分类型",
                    selected = filter.exttype,
                    options = options.exttypes,
                    onPick = { onFilter(filter.copy(exttype = it)) },
                    modifier = Modifier.weight(1f)
                )
                PointsDropdown(
                    label = "收支",
                    selected = filter.income,
                    options = options.incomes,
                    onPick = { onFilter(filter.copy(income = it)) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            PointsDropdown(
                label = "操作类型",
                selected = filter.optype,
                options = options.optypes,
                onPick = { onFilter(filter.copy(optype = it)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PointsDateField(
                    label = "开始日期", value = filter.starttime, onClick = onPickStart,
                    modifier = Modifier.weight(1f)
                )
                PointsDateField(
                    label = "结束日期", value = filter.endtime, onClick = onPickEnd,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CouiCapsuleButton(
                    text = "重置", onClick = onReset, primary = false,
                    enabled = !busy,
                    modifier = Modifier.weight(1f).height(38.dp),
                    fillWidth = true
                )
                CouiCapsuleButton(
                    text = "查询", onClick = onQuery, primary = true,
                    enabled = !busy,
                    modifier = Modifier.weight(1f).height(38.dp),
                    fillWidth = true
                )
            }
        }
    }
}

@Composable
private fun PointsDropdown(
    label: String,
    selected: String,
    options: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CouiTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val anchor = rememberCouiMenuAnchor()
    val shown = options.firstOrNull { it.first == selected }?.second
        ?: options.firstOrNull()?.second.orEmpty()
    // 根节点只向父级 Row 暴露一个布局节点：菜单弹出/锚点测量不会改变选项框的权重宽度。
    // 锚点仍绑定在内部选项框上，菜单继续从手指点中的位置展开。
    Box(modifier) {
        Column(Modifier.fillMaxWidth()) {
            Txt(label, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.background.copy(alpha = 0.55f))
                    .border(1.dp, colors.onSurfaceVariant.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .couiMenuAnchor(anchor)
                    .clickable { anchor.open { open = true } }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Txt(
                    shown, Modifier.weight(1f),
                    size = 13.sp, color = colors.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(4.dp))
                IconImg(CouiIcons.Filled.Popup, 13.dp, colors.onSurfaceVariant)
            }
        }
        CouiMenu(
            expanded = open,
            onDismissRequest = { open = false },
            items = options.map { (value, text) ->
                CouiMenuItem(value = value, text = text, selected = value == selected)
            },
            onItemClick = { picked ->
                open = false
                onPick(picked.value)
            },
            anchor = anchor,
            offset = DpOffset(0.dp, 6.dp),
            showSelectionCheckmark = false
        )
    }
}

@Composable
private fun PointsDateField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CouiTheme.colorScheme
    Column(modifier) {
        Txt(label, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.background.copy(alpha = 0.55f))
                .border(1.dp, colors.onSurfaceVariant.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                .clickable { onClick() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt(
                pointsDateLabel(value), Modifier.weight(1f),
                size = 13.sp,
                color = if (value.isBlank()) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(4.dp))
            Txt("选择", size = 11.sp, color = colors.accent, maxLines = 1)
        }
    }
}

@Composable
private fun PointsDateDialog(
    title: String,
    initial: LocalDate,
    minDate: LocalDate,
    maxDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val colors = CouiTheme.colorScheme
    val dark = colors.onSurface.luminance() > 0.5f
    val windowBackdrop = rememberCouiWindowBackdrop()
    val material = if (glassAllowed() && windowBackdrop != null) {
        CouiDialogDefaults.material(dark)
    } else null
    val safeMin = minDate.coerceAtMost(maxDate)
    val safeMax = maxDate.coerceAtLeast(safeMin)
    var picked by remember(title, initial, safeMin, safeMax) {
        mutableStateOf(initial.coerceIn(safeMin, safeMax))
    }
    com.itos.coui.dialog.Dialog(
        onDismissRequest = onDismiss,
        title = title,
        dark = dark,
        backdrop = windowBackdrop,
        material = material,
        confirmAction = CouiDialogAction(
            text = "确定",
            onClick = { onConfirm(picked) },
            style = CouiDialogActionStyle.Primary,
            colors = CouiDialogDefaults.primaryActionColors(colors.accent)
        ),
        dismissAction = CouiDialogAction(text = "取消", onClick = onDismiss),
        content = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                CalendarPicker(
                    value = picked,
                    onValueChange = { picked = it },
                    dark = dark,
                    accent = colors.accent,
                    minDate = safeMin,
                    maxDate = safeMax,
                    today = LocalDate.now(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

@Composable
private fun PointsRecordRow(record: CreditLogRecord, onOpenThread: (String, String) -> Unit) {
    val colors = CouiTheme.colorScheme
    val link = record.detailUrl
    val rowModifier = if (link != null) {
        Modifier.fillMaxWidth().tapSpot(threadBoundsKey(link)) { onOpenThread(link, "帖子") }
    } else {
        Modifier.fillMaxWidth()
    }
    Column(rowModifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt(
                record.opName.ifBlank { "积分变更" }, Modifier.weight(1f),
                size = 14.sp, weight = FontWeight.Medium, color = colors.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Txt(record.time, size = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
        }
        if (record.changes.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                record.changes.take(3).forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(c.name, size = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
                        Spacer(Modifier.width(3.dp))
                        Txt(
                            c.amount, size = 13.sp, weight = FontWeight.SemiBold,
                            color = if (c.positive) Color(0xFF2F9E63) else Color(0xFFE5484D),
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (record.detailText.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            // 有帖子链接时明细文案本身就是可点击链接，不再额外显示「查看帖子」按钮。
            Txt(
                record.detailText,
                Modifier.fillMaxWidth(),
                size = 12.sp,
                color = if (link != null) colors.accent else colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                decoration = if (link != null) TextDecoration.Underline else null
            )
        }
    }
}

@Composable
private fun PointsMessageRow(message: String, onRetry: () -> Unit) {
    val colors = CouiTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Txt(
            message, Modifier.weight(1f),
            size = 13.sp, color = colors.onSurfaceVariant
        )
        Spacer(Modifier.width(8.dp))
        CouiCapsuleButton(
            text = "重试", onClick = onRetry, primary = false,
            modifier = Modifier.height(34.dp)
        )
    }
}
