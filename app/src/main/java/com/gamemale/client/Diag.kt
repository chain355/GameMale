package com.gamemale.client

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 轻量本地日志：只记「谁在什么时候请求了什么、拿到了多少、错在哪」，
 * 出问题时可以在设置页一键导出成 txt 发给开发者。
 */
object Diag {
    private var file: File? = null
    private val fmt = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.CHINA)

    fun init(ctx: Context) {
        val f = File(ctx.applicationContext.filesDir, "logs/app.log")
        f.parentFile?.mkdirs()
        file = f
        log("app", "----- 启动 -----")
    }

    @Synchronized
    fun log(tag: String, msg: String) {
        val f = file ?: return
        runCatching {
            if (f.length() > 2_000_000) f.delete()
            f.appendText(fmt.format(Date()) + " [" + tag + "] " + msg + "\n")
        }
    }

    /** 导出到系统下载目录：不弹分享面板，直接把日志拷进 Download。 */
    fun saveToDownload(ctx: Context) {
        val f = file ?: return
        if (!f.exists()) {
            f.parentFile?.mkdirs()
            f.writeText("(还没有日志)\n")
        }
        val name = "gamemale-log-" + java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date()) + ".txt"
        runCatching {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH,
                        android.os.Environment.DIRECTORY_DOWNLOADS)
                }
            }
            val resolver = ctx.contentResolver
            val uri = resolver.insert(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
            ) ?: throw IllegalStateException("无法在下载目录创建文件")
            resolver.openOutputStream(uri)?.use { out ->
                f.inputStream().use { it.copyTo(out) }
            }
        }
    }

    fun hasLog(): Boolean = file?.exists() == true

    fun export(ctx: Context) {
        val f = file ?: return
        if (!f.exists()) {
            f.parentFile?.mkdirs()
            f.writeText("(还没有日志)\n")
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "GameMale 诊断日志")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, "导出诊断日志").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** SAF 目录树 uri 对应的文件夹展示名（只取最后一级目录名）。 */
    fun treeDisplayName(ctx: Context, treeUri: android.net.Uri): String? {
        return runCatching {
            val docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            ctx.contentResolver.query(
                docUri,
                arrayOf(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: treeUri.lastPathSegment?.substringAfterLast(':')?.takeIf { it.isNotBlank() }
            ?: treeUri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    /** 把当前日志写入用户通过系统文件管理器选定的目录，返回生成的文件名。 */
    fun saveToTree(ctx: Context, treeUri: android.net.Uri): String {
        val f = file ?: throw IllegalStateException("日志未初始化")
        if (!f.exists()) {
            f.parentFile?.mkdirs()
            f.writeText("(还没有日志)\n")
        }
        val name = "gamemale-log-" +
            java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date()) + ".txt"
        val resolver = ctx.contentResolver
        val parentId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
        val parentUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId)
        val docUri = android.provider.DocumentsContract.createDocument(
            resolver, parentUri, "text/plain", name
        ) ?: throw IllegalStateException("无法在所选目录创建文件")
        resolver.openOutputStream(docUri)?.use { out ->
            f.inputStream().use { it.copyTo(out) }
        } ?: throw IllegalStateException("无法写入所选目录")
        return name
    }

    fun clear() {
        runCatching { file?.delete() }
    }
}
