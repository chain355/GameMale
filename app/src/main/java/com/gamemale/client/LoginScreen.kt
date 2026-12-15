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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        if (ui.native) {
            NativeLoginPage(web, ui, onClose, onUseWeb, onSubmit, onRefreshCode, onRetry)
        } else {
            Box(Modifier.fillMaxSize().background(colors.background)) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.systemBars)
                            .height(56.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircleBtn(CouiIcons.Filled.Back, onClose)
                        Txt(
                            "登录",
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            size = 17.sp,
                            weight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        HeaderTextBtn("表单登录", onUseForm)
                        CircleSlotBtn(onDone) { IconCheck() }
                    }
                    LoginWebHost(web, interactive = true, Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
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
    var password by remember { mutableStateOf("") }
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
    Box(Modifier.fillMaxSize().background(colors.background)) {
        LoginWebHost(web, interactive = false, Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .imePadding()
        ) {
            Row(
                Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleBtn(CouiIcons.Filled.Back, onClose)
                Txt(
                    "登录",
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    size = 17.sp,
                    weight = FontWeight.Bold,
                    color = colors.onSurface
                )
                HeaderTextBtn("网页登录", onUseWeb)
            }
            if (!ui.formReady) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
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
                        onValue = { password = it; localError = null },
                        secret = !reveal,
                        onToggleReveal = { reveal = !reveal },
                        reveal = reveal,
                        ime = ImeAction.Next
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
                        Txt("验证码", size = 12.sp, color = colors.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    Txt("加载中", size = 12.sp, color = colors.onSurfaceVariant)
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
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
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
}

@Composable
private fun LoginQuestionPicker(
    questions: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val colors = CouiTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val label = questions.firstOrNull { it.first == selected }?.second
        ?: questions.firstOrNull()?.second
        ?: "安全提问"
    Spacer(Modifier.height(14.dp))
    Txt("安全提问", size = 12.sp, color = colors.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.onSurface.copy(alpha = 0.06f))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Txt(label, size = 15.sp, color = colors.onSurface, modifier = Modifier.weight(1f), maxLines = 2)
            Txt(if (open) "收起" else "选择", size = 12.sp, color = colors.accent)
        }
        if (open) {
            questions.forEach { (id, text) ->
                Txt(
                    text,
                    size = 14.sp,
                    color = if (id == selected) colors.accent else colors.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(id)
                            open = false
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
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
    onIme: () -> Unit = {}
) {
    val colors = CouiTheme.colorScheme
    Spacer(Modifier.height(14.dp))
    Txt(label, size = 12.sp, color = colors.onSurfaceVariant)
    BasicTextField(
        value = value,
        onValueChange = onValue,
        textStyle = TextStyle(color = colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(colors.accent),
        singleLine = true,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = when {
                secret -> KeyboardType.Password
                reveal -> KeyboardType.PasswordVisible
                else -> KeyboardType.Text
            },
            imeAction = ime
        ),
        keyboardActions = KeyboardActions(
            onNext = { onIme() },
            onDone = { onIme() },
            onSend = { onIme() }
        ),
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        decorationBox = { inner ->
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        if (value.isEmpty()) {
                            Txt("请输入$label", size = 16.sp, color = colors.onSurfaceVariant, maxLines = 1)
                        }
                        inner()
                    }
                    if (onToggleReveal != null) {
                        Box(
                            Modifier.clip(CircleShape).clickable(onClick = onToggleReveal).padding(4.dp)
                        ) {
                            EyeGlyph(open = reveal, tint = colors.onSurfaceVariant)
                        }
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
