package com.gamemale.client

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 启动探针。
 *
 * 冷启动闪退如果发生在崩溃处理器装好之前、或者是 native 层崩溃 / 被系统直接 kill，
 * Java 的 uncaughtException 根本不会执行，Download 里就永远没有文件。
 *
 * 这里换个思路：每走完一个启动阶段就**同步**写一行进度，直接写进系统下载目录。
 * 进程哪怕下一秒被 SIGKILL，磁盘上也已经留下最后一步走到哪儿了，
 * 下次启动只要看到「开始 → A → B」而没有「完成」，就能定位卡死位置。
 *
 * 只写几十字节，同步落盘，不进主线程消息队列，避免自己成为卡顿来源。
 */
object StartupTrace {

    private const val FILE_NAME = "gamemale-startup.txt"

    @Volatile private var uri: Uri? = null
    @Volatile private var fallback: File? = null
    @Volatile private var ready = false

    /** 新一次启动：覆盖上一轮内容，建立 Download 里的文件。 */
    fun begin(context: Context) {
        if (ready) return
        ready = true
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, FILE_NAME)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
            }
            val resolver = context.contentResolver
            // 同名文件已存在时先删掉，保证拿到的是本次启动的内容
            runCatching {
                resolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    MediaStore.MediaColumns.DISPLAY_NAME + "=?",
                    arrayOf(FILE_NAME)
                )
            }
            uri = resolver.insert(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI
                else
                    MediaStore.Files.getContentUri("external"),
                values
            )
        }
        // 私有目录兜底，一定能写
        runCatching {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "download").apply { mkdirs() }
            if (!dir.exists()) dir.mkdirs()
            fallback = File(dir, FILE_NAME)
        }
        mark(context, "应用进程启动")
    }

    /** 记录一个启动阶段。整段包在 runCatching 里：探针自己绝不能影响启动。 */
    fun mark(context: Context, stage: String) {
        val line = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date()) + "  " + stage + "\n"
        runCatching { fallback?.appendText(line) }
        val target = uri ?: return
        runCatching {
            context.contentResolver.openOutputStream(target, "wa")?.use { out ->
                out.write(line.toByteArray(Charsets.UTF_8))
                out.flush()
            }
        }
    }
}