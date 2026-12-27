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

    private val lineDate = Regex("^\\d{2}-\\d{2} ")

    /** 读取 app.log 中仅属于今天的行；续行（无日期前缀）跟随上一条是否保留。 */
    fun todayLogText(ctx: Context): String = runCatching {
        val f = File(ctx.applicationContext.filesDir, "logs/app.log")
        if (!f.exists()) return@runCatching ""
        val today = SimpleDateFormat("MM-dd", Locale.CHINA).format(Date()) + " "
        val out = StringBuilder()
        var keep = false
        f.forEachLine { line ->
            if (lineDate.containsMatchIn(line)) {
                keep = line.startsWith(today)
            }
            if (keep) out.append(line).append('\n')
        }
        out.toString()
    }.getOrDefault("")

    private fun exportText(ctx: Context): String {
        val text = todayLogText(ctx)
        return if (text.isBlank()) "(今天还没有日志)\n" else text
    }

    @Synchronized
    fun log(tag: String, msg: String) {
        val f = file ?: return
        runCatching {
            if (f.length() > 2_000_000) f.delete()
            f.appendText(fmt.format(Date()) + " [" + tag + "] " + msg + "\n")
        }
    }

    /** 导出到系统下载目录：不弹分享面板，只把当天日志写进 Download。 */
    fun saveToDownload(ctx: Context) {
        val text = exportText(ctx)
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
                out.write(text.toByteArray(Charsets.UTF_8))
            }
        }
    }

    fun hasLog(): Boolean = file?.exists() == true

    fun export(ctx: Context) {
        val dir = File(ctx.applicationContext.filesDir, "logs").apply { mkdirs() }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
        val outFile = File(dir, "gamemale-log-today-$stamp.txt")
        runCatching { outFile.writeText(exportText(ctx)) }.getOrElse { return }
        // 清理之前生成的当天日志分享副本，只保留最近几份。
        runCatching {
            dir.listFiles()
                ?.filter { it.name.startsWith("gamemale-log-today-") && it != outFile }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(2)
                ?.forEach { it.delete() }
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", outFile)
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
        val text = exportText(ctx)
        val name = "gamemale-log-" +
            java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date()) + ".txt"
        val resolver = ctx.contentResolver
        val parentId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
        val parentUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId)
        val docUri = android.provider.DocumentsContract.createDocument(
            resolver, parentUri, "text/plain", name
        ) ?: throw IllegalStateException("无法在所选目录创建文件")
        resolver.openOutputStream(docUri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("无法写入所选目录")
        return name
    }

    fun clear() {
        runCatching { file?.delete() }
    }
}
