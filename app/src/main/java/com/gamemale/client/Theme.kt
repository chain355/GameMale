package com.gamemale.client

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.itos.coui.theme.CouiColorScheme

/**
 * 跟随系统取色（Android 12+ 的 Monet 调色板）。
 *
 * 取 system_accent1_500 作为强调色，并用它给背景、容器做极浅的染色，
 * 保持 ColorOS 的“凝光”质感；系统没有提供调色板时回退到 COUI 的默认蓝。
 */
fun systemAccent(context: Context): Color? = try {
    Color(context.getColor(android.R.color.system_accent1_500))
} catch (e: Throwable) {
    null
}

fun accentOnColor(accent: Color): Color =
    if (accent.luminance() > 0.55f) Color(0xFF101010) else Color.White

fun buildScheme(context: Context, dark: Boolean, highContrast: Boolean = true): CouiColorScheme {
    // 没有 Monet 调色板时沿用 COUI 默认蓝，但仍然要套用下面按对比度分支的底色。
    val accent = systemAccent(context) ?: Color(0xFF0A59F7)
    val neutral = try {
        Color(context.getColor(android.R.color.system_neutral2_500))
    } catch (e: Throwable) {
        Color(0xFF808080)
    }

    return if (dark && !highContrast) {
        // 高对比度关闭：改用 Material 深色中性色阶。底色从接近纯黑抬到深灰，
        // 正文也从 90% 白降到柔白，整屏明暗差收窄，夜里看不那么扎眼。
        CouiColorScheme(
            accent = accent,
            onAccent = accentOnColor(accent),
            surface = Color(0xFF1E1F22),
            container = Color(0xFF2A2C30),
            onSurface = Color(0xFFDCDDE0),
            onSurfaceVariant = Color(0xFF9AA0A6),
            outlineVariant = Color(0xFF3A3D42),
            background = Color(0xFF232427),
            card = Color(0xFF282A2E)
        )
    } else if (dark) {
        CouiColorScheme(
            accent = accent,
            onAccent = accentOnColor(accent),
            surface = Color(0xFF191A1C),
            container = Color(0xFF2A2C30),
            onSurface = Color(0xE6FFFFFF),
            onSurfaceVariant = Color(0x8AFFFFFF),
            outlineVariant = Color(0x2EFFFFFF),
            background = lerp(Color.Black, neutral, 0.12f),
            card = Color(0x14FFFFFF)
        )
    } else {
        CouiColorScheme(
            accent = accent,
            onAccent = accentOnColor(accent),
            surface = Color.White,
            container = Color.White,
            onSurface = Color(0xFF1B1C1E),
            onSurfaceVariant = Color(0x99000000),
            outlineVariant = Color(0x1F000000),
            background = lerp(Color(0xFFF4F4F6), neutral, 0.10f),
            card = Color.White
        )
    }
}

@Composable
fun rememberScheme(dark: Boolean, highContrast: Boolean = true): CouiColorScheme {
    val context = LocalContext.current
    return remember(dark, highContrast) { buildScheme(context, dark, highContrast) }
}

/**
 * 模糊/磨砂材质总开关：关闭后所有面板、弹窗、悬浮按钮一律退回半透明纯色。
 * 是否采样只看这项设置，不再按系统版本关掉整窗离屏模糊。
 */
val LocalGlassEnabled = compositionLocalOf { true }

/** 用户设置是否允许申请模糊采样。 */
@Composable
fun glassAllowed(): Boolean = LocalGlassEnabled.current

/**
 * 浮动表面、投影裁剪和焦散着色器以 `#version 300` 开头，并使用 `fwidth`。
 * 已发布的 COUI 17.0.0、17.0.1 和 main 都没有按系统拆开这段着色器，Android 13 的 AGSL 会直接编译失败。
 * 背景模糊走 [androidx.compose.ui.graphics.BlurEffect]，不经过这段着色器。
 */
fun floatingChromeAllowed(): Boolean = Build.VERSION.SDK_INT >= 34

/** 注入网页层的十六进制色值，让帖子页的按钮、分页、链接跟 App 强调色一致 */
fun Color.toHex(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}
