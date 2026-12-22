package com.gamemale.client

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 列表卡片上的版块拦截说明，以及点进帖子后的支付动作。不往 AppUi 再加参数，避免组合函数超长。 */
object ThreadHintStore {
    var hints by mutableStateOf<Map<String, String>>(emptyMap())
    var pay: () -> Unit = {}

    fun hint(tid: String): String? = hints[tid]?.takeIf { it.isNotBlank() }

    fun clear() {
        hints = emptyMap()
    }
}
