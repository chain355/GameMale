package com.gamemale.client

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 本机密钥库里的短文本。祭献用的登录密码走这里：
 * 密钥留在 Android Keystore，文件里只有密文，不进 gm.xml，也不进诊断日志。
 */
object SecretStore {
    private const val ALIAS = "gm_secret"
    private const val FILE = "secrets.bin"
    private const val GCM = 128
    private const val IV = 12

    fun has(ctx: Context, name: String): Boolean = get(ctx, name)?.isNotEmpty() == true

    fun get(ctx: Context, name: String): String? = runCatching {
        read(ctx)[name]?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun put(ctx: Context, name: String, value: String) {
        val map = read(ctx).toMutableMap()
        if (value.isEmpty()) map.remove(name) else map[name] = value
        write(ctx, map)
    }

    private fun read(ctx: Context): Map<String, String> {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists() || f.length() <= IV) return emptyMap()
        val raw = f.readBytes()
        val plain = String(cipher(Cipher.DECRYPT_MODE, raw.copyOfRange(0, IV))
            .doFinal(raw.copyOfRange(IV, raw.size)), Charsets.UTF_8)
        val out = LinkedHashMap<String, String>()
        plain.split('\n').forEach { line ->
            val i = line.indexOf('=')
            if (i > 0) out[line.substring(0, i)] = line.substring(i + 1)
        }
        return out
    }

    private fun write(ctx: Context, map: Map<String, String>) {
        val f = File(ctx.filesDir, FILE)
        if (map.isEmpty()) {
            f.delete()
            return
        }
        val plain = map.entries.joinToString("\n") { it.key + "=" + it.value.replace("\n", "") }
        val c = cipher(Cipher.ENCRYPT_MODE, null)
        val body = c.doFinal(plain.toByteArray(Charsets.UTF_8))
        f.writeBytes(c.iv + body)
    }

    private fun cipher(mode: Int, iv: ByteArray?): Cipher {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        if (mode == Cipher.ENCRYPT_MODE) {
            c.init(mode, key())
        } else {
            c.init(mode, key(), GCMParameterSpec(GCM, iv))
        }
        return c
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore")
        ks.load(null)
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return gen.generateKey()
    }
}
