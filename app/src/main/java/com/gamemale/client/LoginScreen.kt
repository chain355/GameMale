package com.gamemale.client

import android.webkit.WebView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu as CouiMenu
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar
import com.itos.coui.topappbar.TopAppBarButton as CouiTopAppBarButton
import com.itos.coui.icons.CouiIcons
import com.itos.coui.theme.CouiTheme

/**
 * 登录弹层：表单是原生控件，网页模式只是把同一份 WebView 露出来。
 * 和首页、帖子页分开，避免登录字段把主界面文件再撑长。
 */
@Composable
internal fun LoginDialog(
    web: WebView,
    ui: LoginUiModel,
    onClose: () -> Unit,
    onDone: () -> Unit,
    onSubmit: (LoginInput) -> Unit,
    onRefreshCode: () -> Unit,
    onRetry: () -> Unit,
    onUseWeb: () -> Unit,
    onUseForm: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    val darkMode = CouiTheme.isDark
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        // 必须在 Dialog 内容里取 LocalView：Dialog 外拿到的是 Activity 的 ComposeView，
        // parent 链上没有 DialogWindowProvider，之前那处设置等于空操作。
        DialogStatusBarAppearance(darkMode)
        // 登录页是独立 Dialog 窗口，内部安全提问菜单必须在弹窗内容上建立自己的窗口源，
        // 不能采样 Activity 根窗口（否则菜单会模糊到登录弹窗背后的页面）。
        ProvideCouiMenuBackdrop { dialogSource ->
        Box(Modifier.fillMaxSize().then(dialogSource)) {
        if (ui.native) {
            NativeLoginPage(web, ui, onClose, onUseWeb, onSubmit, onRefreshCode, onRetry)
        } else {
            val topBackdrop = rememberCouiBackdrop()
            Box(Modifier.fillMaxSize().background(colors.background).clipToBounds()) {
                Box(Modifier.matchParentSize().couiBackdrop(topBackdrop)) {
                    LoginWebHost(
                        web,
                        interactive = true,
                        Modifier
                            .fillMaxSize()
                            .padding(top = loginBarInset())
                    )
                }
                LoginTopBar(
                    title = "登录",
                    backdrop = topBackdrop,
                    onBack = onClose,
                    actionLabel = "表单登录",
                    onAction = onUseForm,
                    done = onDone,
                )
            }
        }
        }
        }
    }
}

@Composable
private fun DialogStatusBarAppearance(dark: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, dark) {
        fun dialogWindow(): android.view.Window? {
            // Compose Dialog 的根视图实现 DialogWindowProvider；中间可能有包裹层，沿 parent 链找。
            var node: android.view.View? = view
            while (node != null) {
                (node as? DialogWindowProvider)?.window?.let { return it }
                node = node.parent as? android.view.View
            }
            return null
        }

        fun apply() {
            val window = dialogWindow() ?: return
            runCatching {
                window.drawBehindSystemBars()
                // Dialog 窗口自带一层浅色 windowBackground。状态栏设透明后透出来的正是这层白，
                // 深色模式下看着就是「状态栏没适配」。清掉它，让 Compose 的 background 铺到状态栏。
                window.setBackgroundDrawable(
                    android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
                )
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }

        apply()
        // 窗口拿到焦点 / decorView 挂载后系统可能重置一次外观，补两拍。
        view.post { apply() }
        val delayed = Runnable { apply() }
        view.postDelayed(delayed, 300L)
        view.postDelayed(delayed, 800L)
        onDispose { view.removeCallbacks(delayed) }
    }
}

@Composable
private fun HeaderTextBtn(text: String, onClick: () -> Unit) {
    val colors = CouiTheme.colorScheme
    Txt(
        text,
        size = 14.sp,
        weight = FontWeight.SemiBold,
        color = colors.accent,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    )
}

/** 登录 WebView：表单模式下铺在界面后面，让验证码图片能解码；网页模式直接给用户看。 */
@Composable
private fun LoginWebHost(
    web: android.webkit.WebView,
    interactive: Boolean,
    modifier: Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            android.widget.FrameLayout(ctx).apply {
                (web.parent as? android.view.ViewGroup)?.removeView(web)
                addView(
                    web,
                    android.widget.FrameLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
        },
        update = { frame ->
            if (web.parent != frame) {
                (web.parent as? android.view.ViewGroup)?.removeView(web)
                frame.addView(
                    web,
                    android.widget.FrameLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
            web.alpha = if (interactive) 1f else 0f
            web.isFocusable = interactive
            web.isFocusableInTouchMode = interactive
        }
    )
}

@Composable
private fun NativeLoginPage(
    web: android.webkit.WebView,
    ui: LoginUiModel,
    onClose: () -> Unit,
    onUseWeb: () -> Unit,
    onSubmit: (LoginInput) -> Unit,
    onRefreshCode: () -> Unit,
    onRetry: () -> Unit
) {
    val colors = CouiTheme.colorScheme
    var username by remember { mutableStateOf("") }
    val passwordState = rememberTextFieldState()
    val password = passwordState.text.toString()
    var reveal by remember { mutableStateOf(false) }
    var questionId by remember { mutableStateOf("0") }
    var answer by remember { mutableStateOf("") }
    var seccode by remember { mutableStateOf("") }
    var secanswer by remember { mutableStateOf("") }
    var rememberLogin by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }
    val shownError = localError ?: ui.error
    LaunchedEffect(ui.seccodeGen) {
        if (ui.seccodeGen > 0) seccode = ""
    }
    fun submit() {
        val name = username.trim()
        val pass = password
        if (name.isEmpty()) {
            localError = "请填写用户名"
            return
        }
        if (pass.isEmpty()) {
            localError = "请填写密码"
            return
        }
        if (questionId != "0" && answer.isBlank()) {
            localError = "请填写安全提问的答案"
            return
        }
        if (ui.hasSeccode && seccode.isBlank()) {
            localError = "请填写验证码"
            return
        }
        if (ui.hasSecqaa && secanswer.isBlank()) {
            localError = "请填写验证问答"
            return
        }
        localError = null
        onSubmit(
            LoginInput(
                username = name,
                password = pass,
                questionId = questionId,
                answer = if (questionId == "0") "" else answer.trim(),
                seccode = seccode.trim(),
                secanswer = secanswer.trim(),
                remember = rememberLogin
            )
        )
    }
    val topBackdrop = rememberCouiBackdrop()
    val barInset = loginBarInset()
    Box(Modifier.fillMaxSize().background(colors.background).clipToBounds()) {
        // 顶栏要采到下面表单的模糊源，所以表单和隐藏的 WebView 一起放进采样层
        Box(Modifier.matchParentSize().couiBackdrop(topBackdrop)) {
            LoginWebHost(web, interactive = false, Modifier.fillMaxSize())
            Column(
                Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .imePadding()
            ) {
            if (!ui.formReady) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(top = barInset)
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Txt(
                        ui.status.ifBlank { "正在读取登录页…" },
                        size = 15.sp,
                        color = colors.onSurfaceVariant,
                        align = TextAlign.Center
                    )
                    if (shownError != null) {
                        Spacer(Modifier.height(12.dp))
                        Txt(shownError, size = 14.sp, color = Color(0xFFDB382C), align = TextAlign.Center)
                    }
                    if (shownError != null || ui.status.contains("没有读到")) {
                        Spacer(Modifier.height(18.dp))
                        Pill("重试", onRetry, primary = true)
                    }
                }
            } else {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                ) {
                    Spacer(Modifier.height(barInset))
                    if (shownError != null) {
                        Txt(shownError, size = 14.sp, color = Color(0xFFDB382C))
                        Spacer(Modifier.height(14.dp))
                    }
                    LoginInputLine(
                        label = "用户名",
                        value = username,
                        onValue = { username = it; localError = null },
                        ime = ImeAction.Next
                    )
                    LoginInputLine(
                        label = "密码",
                        value = password,
                        onValue = { localError = null },
                        secret = !reveal,
                        onToggleReveal = { reveal = !reveal },
                        reveal = reveal,
                        ime = ImeAction.Next,
                        state = passwordState
                    )
                    if (ui.questions.size > 1) {
                        LoginQuestionPicker(
                            questions = ui.questions,
                            selected = questionId,
                            onSelect = {
                                questionId = it
                                if (it == "0") answer = ""
                                localError = null
                            }
                        )
                        if (questionId != "0") {
                            LoginInputLine(
                                label = "提问答案",
                                value = answer,
                                onValue = { answer = it; localError = null },
                                ime = ImeAction.Next
                            )
                        }
                    }
                    if (ui.hasSecqaa) {
                        if (ui.secqaa.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Txt("验证问答", size = 12.sp, color = colors.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Txt(ui.secqaa, size = 15.sp, color = colors.onSurface)
                        }
                        LoginInputLine(
                            label = "问答答案",
                            value = secanswer,
                            onValue = { secanswer = it; localError = null },
                            ime = ImeAction.Next
                        )
                    }
                    if (ui.hasSeccode) {
                        Spacer(Modifier.height(8.dp))
                        Txt(
                            "验证码",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            size = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bytes = ui.seccode
                            val bitmap = remember(bytes) {
                                bytes?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                            }
                            Box(
                                Modifier
                                    .height(40.dp)
                                    .widthIn(min = 96.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.onSurface.copy(alpha = 0.06f))
                                    .clickable(onClick = onRefreshCode),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = "验证码",
                                        modifier = Modifier.height(40.dp).widthIn(min = 96.dp),
                                        contentScale = ContentScale.FillHeight
                                    )
                                } else {
                                    MiniSpinner(18.dp)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            HeaderTextBtn("换一张", onRefreshCode)
                        }
                        LoginInputLine(
                            label = "验证码",
                            value = seccode,
                            onValue = { seccode = it; localError = null },
                            ime = ImeAction.Done,
                            onIme = { if (!ui.submitting) submit() }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Txt("保持登录", size = 15.sp, color = colors.onSurface, modifier = Modifier.weight(1f))
                        CouiSwitch(rememberLogin) { rememberLogin = it }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Pill(
                        if (ui.submitting) "正在登录…" else "登录",
                        onClick = { if (!ui.submitting) submit() },
                        primary = true,
                        fillWidth = true,
                        enabled = !ui.submitting
                    )
                }
            }
            }
        }
        LoginTopBar(
            title = "登录",
            backdrop = topBackdrop,
            onBack = onClose,
            actionLabel = "网页登录",
            onAction = onUseWeb,
        )
        val readingLogin = !ui.formReady && shownError == null && !ui.status.contains("没有读到")
        val loginLoadingMessage = when {
            ui.submitting && ui.formReady -> "正在登录…"
            readingLogin -> ui.status.ifBlank { "正在读取登录页…" }
            else -> null
        }
        if (loginLoadingMessage != null) CouiLoadingDialog(loginLoadingMessage, topBackdrop)
    }
}

/** Dialog 首帧的 WindowInsets 常拿不到真实状态栏高度，这里用系统资源兜底。 */
@Composable
private fun loginStatusTopPx(): Int {
    val density = LocalDensity.current
    val context = LocalContext.current
    val insetsPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx()
    }
    val res = context.resources
    val id = res.getIdentifier("status_bar_height", "dimen", "android")
    val resPx = if (id != 0) res.getDimensionPixelSize(id) else with(density) { 24.dp.roundToPx() }
    return maxOf(insetsPx, resPx)
}

/** 登录页顶栏与内容之间的高度差：状态栏 + 顶栏本身。 */
@Composable
private fun loginBarInset(): Dp {
    val density = LocalDensity.current
    val statusTop = loginStatusTopPx()
    return with(density) { statusTop.toDp() } + CouiTopAppBarDefaults.height
}

/** 登录页统一顶栏：Android 14 走 COUI 原生顶栏（渐变模糊），低版本复用项目里的同一套模糊顶栏。 */
@Composable
private fun LoginTopBar(
    title: String,
    backdrop: CouiBackdrop,
    onBack: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    done: (() -> Unit)? = null,
) {
    val colors = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val statusTopPx = loginStatusTopPx()
    if (floatingChromeAllowed()) {
        CouiTopAppBar(
            modifier = Modifier.fillMaxWidth(),
            backdrop = backdrop,
            dark = dark,
            colors = CouiTopAppBarDefaults.colors(dark = dark),
            windowInsets = WindowInsets(0, statusTopPx, 0, 0),
            title = {
                Txt(title, size = 17.sp, weight = FontWeight.Bold, color = colors.onSurface, maxLines = 1)
            },
            navigationIcon = {
                CouiTopAppBarButton(onClick = onBack) {
                    IconImg(CouiIcons.Filled.Back, 20.dp, colors.onSurface)
                }
            },
            actions = {
                if (actionLabel != null && onAction != null) {
                    CouiTopAppBarButton(text = true, onClick = onAction) {
                        Txt(actionLabel, size = 13.sp, weight = FontWeight.Medium, color = colors.onSurface)
                    }
                }
                if (done != null) {
                    CouiTopAppBarButton(onClick = done) { IconCheck() }
                }
            }
        )
    } else {
        CouiGradientTopBar(
            backdrop = backdrop,
            gradientColor = if (dark) Color(0x99141414) else Color(0x99F7F7F9),
            dark = dark,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = with(LocalDensity.current) { statusTopPx.toDp() }),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(CouiTopAppBarDefaults.height)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleBtn(CouiIcons.Filled.Back, onBack)
                Txt(
                    title,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    size = 17.sp,
                    weight = FontWeight.Bold,
                    color = colors.onSurface
                )
                if (actionLabel != null && onAction != null) HeaderTextBtn(actionLabel, onAction)
                if (done != null) {
                    CouiCircleSlotButton(onClick = done, backdrop = backdrop, blurPx = 0f) { IconCheck() }
                }
            }
        }
    }
}

@Composable
private fun LoginQuestionPicker(
    questions: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    val anchor = rememberCouiMenuAnchor()
    var open by remember { mutableStateOf(false) }
    val label = questions.firstOrNull { it.first == selected }?.second
        ?: questions.firstOrNull()?.second
        ?: "安全提问"
    Spacer(Modifier.height(8.dp))
    // 菜单锚在这一行上，进出场动画和展开位置都由 COUI 菜单自己按手指点击处算
    Box(Modifier.fillMaxWidth().couiMenuAnchor(anchor)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { anchor.open { open = true } }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt("安全提问", size = 12.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Txt(
                label,
                modifier = Modifier.weight(1f),
                size = 14.sp,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                align = TextAlign.End
            )
            Spacer(Modifier.width(4.dp))
            IconPopup(colors.onSurfaceVariant)
        }
    }
    CouiMenu(
        expanded = open,
        onDismissRequest = { open = false },
        items = questions.map { (id, text) ->
            CouiMenuItem(value = id, text = text, selected = id == selected)
        },
        onItemClick = { item ->
            onSelect(item.value)
            open = false
        },
        anchor = anchor,
        offset = DpOffset(x = 0.dp, y = 8.dp),
        showSelectionCheckmark = false
    )
}

@Composable
private fun LoginInputLine(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    secret: Boolean = false,
    reveal: Boolean = false,
    onToggleReveal: (() -> Unit)? = null,
    ime: ImeAction = ImeAction.Next,
    onIme: () -> Unit = {},
    state: TextFieldState? = null
) {
    val colors = CouiTheme.colorScheme
    // 密码框：遮住时刚敲下的最后一个字符短暂明文，和设置页血液献祭密码框同款
    var revealLast by remember { mutableStateOf(false) }
    var revealToken by remember { mutableIntStateOf(0) }
    var lastLen by remember { mutableIntStateOf(state?.text?.length ?: value.length) }
    var primed by remember { mutableStateOf(false) }
    LaunchedEffect(revealToken) {
        if (revealToken > 0) {
            kotlinx.coroutines.delay(900)
            revealLast = false
        }
    }
    val fieldText = state?.text?.toString() ?: value
    LaunchedEffect(fieldText, secret) {
        if (!primed) {
            primed = true
            lastLen = fieldText.length
            return@LaunchedEffect
        }
        if (secret && fieldText.length > lastLen) {
            revealLast = true
            revealToken++
        }
        if (fieldText.length != lastLen) onValue(fieldText)
        lastLen = fieldText.length
    }
    Spacer(Modifier.height(6.dp))
    val trailing: (@Composable () -> Unit)? = if (onToggleReveal == null) {
        null
    } else {
        {
            Box(Modifier.clip(CircleShape).clickable(onClick = onToggleReveal).padding(6.dp)) {
                EyeGlyph(open = reveal, tint = colors.onSurfaceVariant)
            }
        }
    }
    if (state != null) {
        UnderlinedTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            title = label,
            placeholder = "请输入$label",
            clearable = !secret,
            outputTransformation = if (!secret) null else MaskedWithLast(revealLast),
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text,
                imeAction = ime
            ),
            onKeyboardAction = { onIme() },
            trailing = trailing
        )
    } else {
        UnderlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = value,
            onValueChange = onValue,
            title = label,
            placeholder = "请输入$label",
            clearable = !secret,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text,
                imeAction = ime
            ),
            keyboardActions = KeyboardActions(
                onNext = { onIme() },
                onDone = { onIme() },
                onSend = { onIme() }
            ),
            trailing = trailing
        )
    }
}

/** 密码遮罩：只在需要时把最后一个字符露出来。 */
private fun MaskedWithLast(showLast: Boolean) = OutputTransformation {
    if (length == 0) return@OutputTransformation
    val raw = asCharSequence().toString()
    val masked = buildString(raw.length) {
        for (i in raw.indices) {
            if (showLast && i == raw.lastIndex) append(raw[i]) else append('•')
        }
    }
    replace(0, length, masked)
}

/** 对话窗口铺到系统栏后面。API 35 起系统栏颜色由系统接管，旧版本仍写成透明。 */
private fun android.view.Window.drawBehindSystemBars() {
    WindowCompat.setDecorFitsSystemWindows(this, false)
    if (android.os.Build.VERSION.SDK_INT >= 35) return
    @Suppress("DEPRECATION")
    statusBarColor = android.graphics.Color.TRANSPARENT
    @Suppress("DEPRECATION")
    navigationBarColor = android.graphics.Color.TRANSPARENT
}

/** 顶栏/登录页用的对勾图标（COUI 图标集里没有 Check） */
@Composable
private fun IconCheck() {
    val c = CouiTheme.colorScheme.onSurface
    Canvas(Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val p = androidx.compose.ui.graphics.Path()
        p.moveTo(w * 0.12f, h * 0.52f)
        p.lineTo(w * 0.40f, h * 0.80f)
        p.lineTo(w * 0.88f, h * 0.22f)
        drawPath(p, color = c, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f))
    }
}
