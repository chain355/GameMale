package com.gamemale.client

import android.content.Context
import android.net.Uri
import android.text.Html
import androidx.core.content.FileProvider
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.IOException
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class UpdateCheckState { Idle, Checking, UpToDate, Error }

/**
 * 手动检查 GitHub Release 更新。
 *
 * 只访问 GitHub 网页公开的 releases.atom 与 releases/download 直链，
 * 不调用 api.github.com，因此不消耗未认证 REST API 的每小时额度。
 */
object UpdateChecker {
    private const val REPO = "chain355/GameMale"
    private const val FEED_URL = "https://github.com/$REPO/releases.atom"
    private const val DOWNLOAD_BASE = "https://github.com/$REPO/releases/download"
    private const val RELEASE_PAGE_BASE = "https://github.com/$REPO/releases/tag"
    private const val UPDATE_DIR = "updates"
    private const val UA = "GameMale-Android"

    data class Release(
        val version: String,
        val tag: String,
        val notes: String,
        val pageUrl: String,
        val apkUrl: String
    )

    private data class FeedEntry(
        val tag: String,
        val link: String,
        val contentHtml: String
    )

    /**
     * 读取 Releases Atom 源，取高于当前版本的最新稳定版。
     * 返回 null 表示当前已是最新版本（没有更高版本）。
     */
    fun check(currentVersion: String): Release? {
        val xml = readText(FEED_URL)
        val entries = parseFeed(xml)
        val best = entries
            .mapNotNull { entry ->
                val version = versionFromTag(entry.tag)
                if (!isStableVersion(version)) return@mapNotNull null
                if (compareVersion(version, currentVersion) <= 0) return@mapNotNull null
                val tag = entry.tag.ifBlank { "v$version" }
                val page = entry.link.ifBlank { "$RELEASE_PAGE_BASE/$tag" }
                FeedEntry(tag, page, entry.contentHtml) to version
            }
            .maxWithOrNull { a, b -> compareVersion(a.second, b.second) }
            ?: return null
        val (entry, version) = best
        val tag = entry.tag
        return Release(
            version = version,
            tag = tag,
            notes = htmlToText(entry.contentHtml).ifBlank { "暂无更新说明" },
            pageUrl = entry.link.ifBlank { "$RELEASE_PAGE_BASE/$tag" },
            apkUrl = "$DOWNLOAD_BASE/$tag/Gamemale-$version.apk"
        )
    }

    /** 下载 Release 里的 APK 到私有目录 updates/，进度回调在后台线程触发。 */
    fun downloadApk(ctx: Context, release: Release, onProgress: (Int) -> Unit): File {
        val dir = File(ctx.filesDir, UPDATE_DIR).apply { mkdirs() }
        val target = File(dir, "Gamemale-${release.version}.apk")
        val tmp = File(dir, target.name + ".part")
        runCatching { tmp.delete() }
        var current = URL(release.apkUrl)
        var conn: HttpURLConnection? = null
        for (hop in 0 until 6) {
            val c = (current.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 30000
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "application/octet-stream")
            }
            val code = c.responseCode
            if (code in 300..399) {
                val loc = c.getHeaderField("Location")
                c.disconnect()
                if (loc.isNullOrBlank()) throw IOException("下载跳转缺少地址")
                current = URL(current, loc)
                continue
            }
            if (code !in 200..299) {
                val detail = runCatching {
                    c.errorStream?.bufferedReader()?.use { it.readText().take(160) }.orEmpty()
                }.getOrDefault("")
                c.disconnect()
                throw IOException("HTTP $code" + if (detail.isBlank()) "" else "：$detail")
            }
            conn = c
            break
        }
        val c = conn ?: throw IOException("下载跳转次数过多")
        try {
            c.inputStream.use { input ->
                val total = c.contentLengthLong.takeIf { it > 0L } ?: -1L
                var read = 0L
                var lastPercent = -1
                tmp.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        read += n
                        if (total > 0L) {
                            val percent = ((read * 100L) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
                if (total > 0L && read != total) throw IOException("下载未完成")
                if (read < 100 * 1024L) throw IOException("安装包大小异常")
            }
        } finally {
            c.disconnect()
        }
        val magic = tmp.inputStream().use { ins ->
            val b = ByteArray(2)
            val n = ins.read(b)
            if (n >= 2) b else ByteArray(0)
        }
        if (magic.size < 2 || magic[0] != 'P'.code.toByte() || magic[1] != 'K'.code.toByte()) {
            runCatching { tmp.delete() }
            throw IOException("下载内容不是安装包")
        }
        val info = ctx.packageManager.getPackageArchiveInfo(tmp.absolutePath, 0)
        if (info == null || info.packageName != ctx.packageName) {
            runCatching { tmp.delete() }
            throw IOException("安装包校验失败")
        }
        val archiveVersion = info.versionName.orEmpty().removePrefix("v")
        if (archiveVersion.isNotBlank() && compareVersion(archiveVersion, release.version) != 0) {
            runCatching { tmp.delete() }
            throw IOException("安装包版本不匹配")
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        // 只保留最新下载的安装包，避免历史升级包堆积。
        dir.listFiles()?.forEach { f ->
            if (f.absolutePath != target.absolutePath) runCatching { f.delete() }
        }
        onProgress(100)
        return target
    }

    /**
     * 升级到新版本后，清掉之前下载的安装包。
     * 每次启动时执行：文件名版本号不高于当前安装版本的文件都视为已完成安装的旧包。
     */
    fun cleanupInstalledApks(ctx: Context, currentVersion: String) {
        if (currentVersion.isBlank()) return
        val dir = File(ctx.filesDir, UPDATE_DIR)
        val files = dir.listFiles() ?: return
        val nameRegex = Regex("^Gamemale-(.+)\\.apk$")
        for (f in files) {
            if (f.name.endsWith(".part")) {
                runCatching { f.delete() }
                continue
            }
            val ver = nameRegex.find(f.name)?.groupValues?.getOrNull(1) ?: continue
            if (compareVersion(ver, currentVersion) <= 0) {
                if (f.delete()) Diag.log("update", "升级后清理旧安装包 " + f.name)
            }
        }
    }

    fun getApkUri(ctx: Context, file: File): Uri =
        FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)

    fun compareVersion(a: String, b: String): Int {
        val pa = versionKey(a)
        val pb = versionKey(b)
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun versionKey(v: String): List<Int> =
        v.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            .split('.').map { it.toIntOrNull() ?: 0 }

    private fun isStableVersion(version: String): Boolean =
        version.isNotBlank() && version.matches(Regex("^\\d+(\\.\\d+)*$"))

    private fun versionFromTag(tag: String): String =
        tag.trim().removePrefix("v").removePrefix("V").trim()

    private fun readText(url: String): String {
        var current = URL(url)
        for (hop in 0 until 5) {
            val c = (current.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "application/atom+xml, text/html;q=0.8")
            }
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location")
                    if (loc.isNullOrBlank()) throw IOException("HTTP $code")
                    current = URL(current, loc)
                    continue
                }
                if (code !in 200..299) throw IOException("HTTP $code")
                return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                c.disconnect()
            }
        }
        throw IOException("跳转次数过多")
    }

    private fun parseFeed(xml: String): List<FeedEntry> {
        val out = ArrayList<FeedEntry>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        var inEntry = false
        var id = ""
        var link = ""
        var content = ""
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name.lowercase(Locale.US)) {
                    "entry" -> {
                        inEntry = true
                        id = ""
                        link = ""
                        content = ""
                    }
                    "id" -> if (inEntry) id = parser.nextText().trim()
                    "link" -> if (inEntry) {
                        val rel = parser.getAttributeValue(null, "rel")
                        if (rel == null || rel == "alternate") {
                            link = parser.getAttributeValue(null, "href").orEmpty()
                        }
                    }
                    "content" -> if (inEntry) content = parser.nextText()
                }
            } else if (event == XmlPullParser.END_TAG && parser.name.equals("entry", true)) {
                val tag = id.substringAfterLast('/').trim()
                if (tag.isNotBlank()) out.add(FeedEntry(tag, link, content))
                inEntry = false
            }
            event = parser.next()
        }
        return out
    }

    private fun htmlToText(html: String): String {
        if (html.isBlank()) return ""
        val withLineBreaks = html
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|div|h[1-6])>"), "\n\n")
            .replace(Regex("(?i)<li[^>]*>"), "\n• ")
            .replace(Regex("(?i)</li>"), "")
        val text = runCatching {
            Html.fromHtml(withLineBreaks, Html.FROM_HTML_MODE_LEGACY).toString()
        }.getOrElse {
            withLineBreaks.replace(Regex("<[^>]+>"), "")
        }
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .trim()
    }
}
