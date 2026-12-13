package com.gamemale.client

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 闪退日志落盘到系统「下载」目录。
 *
 * 走 MediaStore，不需要任何存储权限；MIUI 上 SAF 的「另存为」经常被拦，
 * 所以崩溃时就直接写一份到 Download，用户连分享面板都不用点。
 */
object CrashExport {

    fun stamp(): String =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    /** 成功返回可读路径（Download/gamemale-crash-xxx.txt），失败返回 null。 */
    fun save(context: Context, text: String, name: String = defaultName()): String? {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                if (Build.VERSION.SDK_INT >= 29) put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return null
            if (Build.VERSION.SDK_INT >= 29) {
                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            "Download/$name"
        } catch (e: Throwable) {
            null
        }
    }

    fun defaultName(): String = "gamemale-crash-" + stamp() + ".txt"

    /** 上次自动导出的路径，崩溃面板用它告诉用户文件在哪。 */
    fun rememberPath(context: Context, path: String?) {
        runCatching {
            context.getSharedPreferences("gm", Context.MODE_PRIVATE).edit()
                .putString(KEY_LAST, path).commit()
        }
    }

    fun lastPath(context: Context): String? = runCatching {
        context.getSharedPreferences("gm", Context.MODE_PRIVATE).getString(KEY_LAST, null)
    }.getOrNull()

    private const val KEY_LAST = "lastCrashExport"
}
