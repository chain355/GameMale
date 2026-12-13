package com.gamemale.client

import android.content.Context

/**
 * 祭献（血液兑换）密码只跟当前登录账号走，避免切换账号后用错密码。
 *
 * 密文都在 [SecretStore] 里：
 * - `exchange.<uid>`：这个账号自己的密码；没有账号时不读也不写；
 * - `exchange.last`：最近一次保存密码的账号，用来判断“刚切过账号、这条还没填”。
 */
object ExchangeSecret {
    private const val LAST = "exchange.last"

    private fun key(uid: String): String = "exchange.$uid"

    fun has(ctx: Context, uid: String?): Boolean = get(ctx, uid)?.isNotEmpty() == true

    /** 当前账号自己的密码。没有登录账号时不返回任何密码。 */
    fun get(ctx: Context, uid: String?): String? {
        if (uid.isNullOrBlank()) return null
        return SecretStore.get(ctx, key(uid))?.takeIf { it.isNotEmpty() }
    }

    fun put(ctx: Context, uid: String?, value: String) {
        if (uid.isNullOrBlank()) return
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            SecretStore.put(ctx, key(uid), "")
            if (SecretStore.get(ctx, LAST) == uid) SecretStore.put(ctx, LAST, "")
            return
        }
        SecretStore.put(ctx, key(uid), trimmed)
        SecretStore.put(ctx, LAST, uid)
    }

    fun lastUid(ctx: Context): String? = SecretStore.get(ctx, LAST)?.takeIf { it.isNotEmpty() }

    /** 刚切换到的账号还没有自己的密码时需要提示（红点）。 */
    fun needsPassword(ctx: Context, uid: String?): Boolean {
        if (uid.isNullOrBlank()) return false
        val last = lastUid(ctx) ?: return false
        return last != uid && !SecretStore.has(ctx, key(uid))
    }
}
