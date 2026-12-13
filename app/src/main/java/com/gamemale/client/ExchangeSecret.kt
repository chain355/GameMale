package com.gamemale.client

import android.content.Context

/**
 * 祭献（血液兑换）密码按登录账号分别保存，避免切换账号后用错密码。
 *
 * 密文都在 [SecretStore] 里，本对象只负责键名规则与迁移：
 * - `exchange.<uid>`：某个账号自己的密码；
 * - `exchange.last`：最近一次保存密码的账号，用来判断“刚切过账号、这条还没填”；
 * - `exchange`：旧版本的单份密码，首次启动时归到当时登录的账号。
 */
object ExchangeSecret {
    private const val LEGACY = "exchange"
    private const val LAST = "exchange.last"

    private fun key(uid: String?): String = if (uid.isNullOrBlank()) LEGACY else "exchange.$uid"

    fun has(ctx: Context, uid: String?): Boolean = get(ctx, uid)?.isNotEmpty() == true

    /** 当前账号的密码；没有绑定过的老账号回落到旧版单份密码。 */
    fun get(ctx: Context, uid: String?): String? = SecretStore.get(ctx, key(uid))?.takeIf { it.isNotEmpty() }

    fun put(ctx: Context, uid: String?, value: String) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            SecretStore.put(ctx, key(uid), "")
            if (SecretStore.get(ctx, LAST) == uid) SecretStore.put(ctx, LAST, "")
            return
        }
        SecretStore.put(ctx, key(uid), trimmed)
        if (!uid.isNullOrBlank()) SecretStore.put(ctx, LAST, uid)
    }

    fun lastUid(ctx: Context): String? = SecretStore.get(ctx, LAST)?.takeIf { it.isNotEmpty() }

    /** 刚切换到的账号还没有自己的密码时需要提示（红点）。 */
    fun needsPassword(ctx: Context, uid: String?): Boolean {
        if (uid.isNullOrBlank()) return false
        val last = lastUid(ctx) ?: return false
        return last != uid && !SecretStore.has(ctx, key(uid))
    }

    /** 旧版单份密码归到第一个登录到的账号；重复调用无副作用。 */
    fun migrate(ctx: Context, uid: String?) {
        if (uid.isNullOrBlank()) return
        val legacy = SecretStore.get(ctx, LEGACY)
        if (!legacy.isNullOrEmpty() && !SecretStore.has(ctx, key(uid))) {
            SecretStore.put(ctx, key(uid), legacy)
            SecretStore.put(ctx, LAST, uid)
            // 迁移后删掉旧的单份密码，避免切到别的账号时又把它当成本账号的。
            SecretStore.put(ctx, LEGACY, "")
            Diag.log("secret", "旧密码已绑定到账号 " + uid)
        }
    }
}
