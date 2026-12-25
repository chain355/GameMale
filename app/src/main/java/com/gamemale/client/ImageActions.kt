package com.gamemale.client

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.CookieManager
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** 长按图片后的分享与保存。写入系统相册走 MediaStore，不申请存储权限。 */
internal object ImageActions {

    fun save(ctx: Context, url: String, done: (String) -> Unit) {
        Thread {
            val msg = runCatching {
                val file = ensureLocal(ctx, url)
                val bytes = file.readBytes()
                val (mime, ext) = mimeOf(bytes, url)
                val name = "gamemale-" + System.currentTimeMillis() + "." + ext
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/GameMale")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("无法写入相册")
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: throw IllegalStateException("无法写入相册")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                ctx.contentResolver.update(uri, values, null, null)
                "已保存到相册"
            }.getOrElse { "保存失败：" + (it.message ?: "") }
            android.os.Handler(android.os.Looper.getMainLooper()).post { done(msg) }
        }.start()
    }

    fun share(ctx: Context, url: String, done: (String?) -> Unit) {
        Thread {
            val err = runCatching {
                val file = ensureLocal(ctx, url)
                val bytes = file.readBytes()
                val (mime, ext) = mimeOf(bytes, url)
                val dir = File(ctx.cacheDir, "images").apply { mkdirs() }
                val target = File(dir, "share-" + Integer.toHexString(url.hashCode()) + "." + ext)
                if (!target.exists() || target.length() != file.length()) file.copyTo(target, overwrite = true)
                val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", target)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    runCatching {
                        // 系统分享页靠 ClipData 读缩略图；只放 EXTRA_STREAM 时目标应用能收到图，预览却是占位图标。
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = mime
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newUri(ctx.contentResolver, target.name, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val chooser = Intent.createChooser(send, "分享图片").apply {
                            clipData = send.clipData
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(chooser)
                        done(null)
                    }.onFailure { done("没有可分享的应用") }
                }
            }.exceptionOrNull()
            if (err != null) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    done("分享失败：" + (err.message ?: ""))
                }
            }
        }.start()
    }

    private fun ensureLocal(ctx: Context, url: String): File {
        val url = preferHttps(url)
        ImageStore.local(url)?.let { return it }
        val localPath = when {
            url.startsWith("file://") -> Uri.parse(url).path
            url.startsWith("/") -> url
            else -> null
        }
        if (!localPath.isNullOrBlank()) {
            val local = File(localPath)
            if (local.exists() && local.length() > 0) return local
        }
        val name = Integer.toHexString(url.hashCode()) + ".img"
        val dir = File(ctx.filesDir, "images").apply { mkdirs() }
        val f = File(dir, name)
        if (!f.exists() || f.length() == 0L) {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            )
            conn.setRequestProperty("Referer", "https://www.gamemale.com/")
            CookieManager.getInstance().getCookie(url)?.let { conn.setRequestProperty("Cookie", it) }
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.inputStream.use { input -> f.outputStream().use { out -> input.copyTo(out) } }
            ImageStore.save(url, f.readBytes())
        }
        return ImageStore.local(url) ?: f
    }

    private fun mimeOf(bytes: ByteArray, url: String): Pair<String, String> {
        if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) return "image/jpeg" to "jpg"
        if (bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) return "image/png" to "png"
        if (bytes.size >= 6 && bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte()) return "image/gif" to "gif"
        if (bytes.size >= 12 && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte()) return "image/webp" to "webp"
        val lower = url.lowercase()
        return when {
            lower.contains(".png") -> "image/png" to "png"
            lower.contains(".gif") -> "image/gif" to "gif"
            lower.contains(".webp") -> "image/webp" to "webp"
            else -> "image/jpeg" to "jpg"
        }
    }
}
