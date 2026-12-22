package com.gamemale.client

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.LoadingDialog
import com.itos.coui.theme.CouiTheme

/** COUI 原生加载弹窗；保留窗口材质模糊，转圈与文字排版交给组件。 */
@Composable
internal fun CouiLoadingDialog(
    message: String,
    backdrop: CouiBackdrop?,
    onDismiss: (() -> Unit)? = null
) {
    val dark = CouiTheme.colorScheme.onSurface.luminance() > 0.5f
    LoadingDialog(
        visible = true,
        message = message,
        onDismissRequest = onDismiss,
        dark = dark,
        // 关掉磨砂时不申请模糊采样，直接给纯色面板
        material = if (glassAllowed()) CouiDialogDefaults.material(dark) else null,
        backdrop = backdrop
    )
}
