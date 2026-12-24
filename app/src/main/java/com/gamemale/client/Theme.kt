package com.gamemale.client

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * 跟随系统取色（Android 12+ 的 Monet 调色板）。
 *
 * 仍用于给帖子页 WebView 注入强调色；App 自身的页面与卡片底色改为由
 * [buildMaterialColorScheme] 生成 Material 3 色彩角色后交给 COUI 的
 * `CouiMaterial3Style` 消费。
 */
fun systemAccent(context: Context): Color? = try {
    Color(context.getColor(android.R.color.system_accent1_500))
} catch (e: Throwable) {
    null
}

/**
 * 由系统动态色板生成 Material 3 配色。
 *
 * 亮色、普通深色与 COUI Demo 保持一致：页面底色落在 `background`（取
 * `surfaceContainer`），分组卡片落在 COUI 的 `container/card` 角色，即
 * Material 3 的 `surfaceBright`，这样浅色下卡片比页面更亮、深色下层次也更明确。
 * 高对比度深色仍基于同一动态色板，但把页面压到最暗的 `surfaceContainerLowest`、
 * 正文提到纯白、次级文字与分隔线提亮，卡片使用 `surfaceContainerHigh`，避免整屏
 * 灰蒙蒙的同时保持 Material 的色相与色彩角色。
 */
fun buildMaterialColorScheme(
    context: Context,
    dark: Boolean,
    highContrast: Boolean = true
): ColorScheme {
    val base = runCatching {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }.getOrElse {
        if (dark) darkColorScheme() else lightColorScheme()
    }
    if (!dark || !highContrast) {
        return base.copy(
            surface = base.surfaceContainer,
            background = base.surfaceContainer
        )
    }
    return base.copy(
        primary = base.primaryFixed,
        onPrimary = base.onPrimaryFixed,
        inversePrimary = base.primary,
        background = base.surfaceContainerLowest,
        onBackground = Color.White,
        surface = base.surfaceContainer,
        onSurface = Color.White,
        onSurfaceVariant = base.onSurface,
        outline = base.onSurfaceVariant,
        outlineVariant = base.outline,
        surfaceBright = base.surfaceContainerHigh,
        surfaceDim = base.surfaceContainerLowest,
        surfaceContainerLowest = base.surfaceContainerLowest,
        surfaceContainerLow = base.surfaceContainerLow,
        surfaceContainer = base.surfaceContainer,
        surfaceContainerHigh = base.surfaceContainerHigh,
        surfaceContainerHighest = base.surfaceContainerHighest
    )
}

@Composable
fun rememberScheme(dark: Boolean, highContrast: Boolean = true): ColorScheme {
    val context = LocalContext.current
    return remember(dark, highContrast) { buildMaterialColorScheme(context, dark, highContrast) }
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
