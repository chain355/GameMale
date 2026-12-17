package com.gamemale.client

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 一次应用内附件下载的界面状态：进度 0~1，done 表示已落到私有目录 */
data class AttachLoad(
    val progress: Float = 0f,
    val done: Boolean = false,
    val failed: Boolean = false
)

/** 帖子附件在列表 / 详情里用的键：同帖同名的附件算一份 */
fun attachKey(tid: Long?, name: String): String = (tid ?: 0L).toString() + "|" + name.trim()

/**
 * 已下载附件索引：文件本体放在 filesDir/attachments/<tid>/ 下，这里记元信息并关联原帖。
 */
object AttachmentStore {

    data class Entry(
        val id: Long,
        val tid: Long,
        val title: String,
        val url: String,
        val name: String,
        val path: String,
        val size: Long,
        val ts: Long
    ) {
        val file: File get() = File(path)
        val exists: Boolean get() = file.exists()
    }

    private fun indexFile(ctx: Context) = File(ctx.filesDir, "attachments.json")

    fun dirFor(ctx: Context, tid: Long): File =
        File(File(ctx.filesDir, "attachments"), tid.toString()).apply { mkdirs() }

    fun load(ctx: Context): List<Entry> {
        val f = indexFile(ctx)
        if (!f.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            val out = ArrayList<Entry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Entry(
                        o.optLong("id"),
                        o.optLong("tid"),
                        o.optString("title"),
                        o.optString("url"),
                        o.optString("name"),
                        o.optString("path"),
                        o.optLong("size"),
                        o.optLong("ts")
                    )
                )
            }
            out.sortByDescending { it.ts }
            out
        }.getOrElse { emptyList() }
    }

    private fun save(ctx: Context, list: List<Entry>) {
        val arr = JSONArray()
        for (e in list) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("tid", e.tid)
                    .put("title", e.title)
                    .put("url", e.url)
                    .put("name", e.name)
                    .put("path", e.path)
                    .put("size", e.size)
                    .put("ts", e.ts)
            )
        }
        runCatching { indexFile(ctx).writeText(arr.toString()) }
    }

    /** 数据导入时写回整张索引（路径已在导入侧重写为本机路径）。 */
    fun writeIndex(ctx: Context, json: String) {
        runCatching { indexFile(ctx).writeText(json) }
    }

    fun find(ctx: Context, tid: Long, name: String): Entry? =
        load(ctx).firstOrNull { it.tid == tid && it.name == name.trim() && it.exists }

    /** 下载完成后登记；同帖同名覆盖旧记录，避免重复占空间 */
    fun add(
        ctx: Context,
        tid: Long,
        title: String,
        url: String,
        name: String,
        file: File
    ): Entry {
        val old = load(ctx).filterNot { it.tid == tid && it.name == name.trim() }
        val entry = Entry(
            id = System.currentTimeMillis() + (0..999).random(),
            tid = tid,
            title = title,
            url = url,
            name = name.trim(),
            path = file.absolutePath,
            size = file.length(),
            ts = System.currentTimeMillis()
        )
        save(ctx, (old + entry).sortedByDescending { it.ts })
        return entry
    }

    fun removeMany(ctx: Context, ids: List<Long>): List<Entry> {
        val all = load(ctx)
        val gone = all.filter { it.id in ids }
        val keep = all.filterNot { it.id in ids }
        gone.forEach { e -> runCatching { e.file.delete() } }
        save(ctx, keep)
        return keep
    }

    fun remove(ctx: Context, id: Long): List<Entry> = removeMany(ctx, listOf(id))

    fun bytes(ctx: Context): Long = load(ctx).sumOf { it.size }

    fun count(ctx: Context): Int = load(ctx).size

    fun clear(ctx: Context): List<Entry> {
        load(ctx).forEach { e -> runCatching { e.file.delete() } }
        runCatching { File(ctx.filesDir, "attachments").deleteRecursively() }
        runCatching { indexFile(ctx).delete() }
        return emptyList()
    }

    /** 缓存超限时的最后手段：从最旧的附件开始删，直到释放够 [excess] 字节 */
    fun trim(ctx: Context, excess: Long): List<Entry> {
        if (excess <= 0) return load(ctx)
        val all = load(ctx)
        var freed = 0L
        val keep = ArrayList<Entry>(all.size)
        for (e in all.sortedBy { it.ts }) {
            if (freed >= excess) {
                keep.add(e)
            } else {
                freed += e.size
                runCatching { e.file.delete() }
            }
        }
        val left = keep.sortedByDescending { it.ts }
        runCatching {
            indexFile(ctx).writeText("[]")
        }
        // 复用 save 的序列化，避免手写 JSON
        save(ctx, left)
        return left
    }

    /** 按扩展名判断走哪套打开方式 */
    fun kindOf(name: String): String {
        val n = name.lowercase()
        return when {
            n.endsWith(".txt") || n.endsWith(".md") || n.endsWith(".log") || n.endsWith(".json") -> "txt"
            n.endsWith(".pdf") -> "pdf"
            n.endsWith(".doc") || n.endsWith(".docx") || n.endsWith(".rtf") -> "word"
            n.endsWith(".pages") -> "pages"
            n.endsWith(".zip") || n.endsWith(".rar") || n.endsWith(".7z") -> "archive"
            n.endsWith(".apk") -> "apk"
            n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") ||
                n.endsWith(".gif") || n.endsWith(".webp") -> "image"
            else -> "file"
        }
    }

    fun mimeOf(name: String): String = when (kindOf(name)) {
        "txt" -> "text/plain"
        "pdf" -> "application/pdf"
        "word" -> if (name.lowercase().endsWith(".docx"))
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        else "application/msword"
        "pages" -> "application/vnd.apple.pages"
        "archive" -> "application/zip"
        "apk" -> "application/vnd.android.package-archive"
        "image" -> "image/*"
        else -> "application/octet-stream"
    }

    /**
     * txt 读取：论坛附件编码很杂，按以下顺序自动识别，避免乱码：
     * 1) BOM：UTF-8 / UTF-16BE / UTF-16LE / UTF-32；
     * 2) 无 BOM 时严格 UTF-8；
     * 3) 无 BOM 的 UTF-16（字节分布呈奇偶位大量 0x00 的特征）；
     * 4) 严格 GB18030（兼容 GBK / GB2312，老附件常见）；
     * 5) 最后用 GB18030 容错解码兜底，并去掉控制字符之外的残留 BOM。
     */
    fun readText(file: File): String = decodeText(file.readBytes())

    fun decodeText(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        fun cf(name: String) = java.nio.charset.Charset.forName(name)
        // BOM 优先
        if (bytes.size >= 4 && bytes[0] == 0x00.toByte() && bytes[1] == 0x00.toByte() &&
            bytes[2] == 0xFE.toByte() && bytes[3] == 0xFF.toByte()) {
            return String(bytes, 4, bytes.size - 4, cf("UTF-32BE"))
        }
        if (bytes.size >= 4 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() &&
            bytes[2] == 0x00.toByte() && bytes[3] == 0x00.toByte()) {
            return String(bytes, 4, bytes.size - 4, cf("UTF-32LE"))
        }
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, cf("UTF-16BE"))
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, cf("UTF-16LE"))
        }
        // 严格 UTF-8
        strictDecode(bytes, Charsets.UTF_8)?.let { return it }
        // 无 BOM 的 UTF-16：UTF-16LE 的 0x00 多在奇数位，UTF-16BE 多在偶数位
        if (bytes.size >= 4 && bytes.size % 2 == 0) {
            var evenZero = 0
            var oddZero = 0
            for (i in bytes.indices) {
                if (bytes[i] == 0.toByte()) {
                    if (i % 2 == 0) evenZero++ else oddZero++
                }
            }
            val half = bytes.size / 2
            if (oddZero > half / 3 && evenZero < oddZero / 4) {
                strictDecode(bytes, cf("UTF-16LE"))?.let { if (!it.contains('\u0000')) return it }
            }
            if (evenZero > half / 3 && oddZero < evenZero / 4) {
                strictDecode(bytes, cf("UTF-16BE"))?.let { if (!it.contains('\u0000')) return it }
            }
        }
        // 严格 GB18030（GBK / GB2312 的超集）
        strictDecode(bytes, cf("GB18030"))?.let { return it }
        // 兜底：GB18030 容错解码，坏字节替换为 ，但不至于整篇乱码
        return runCatching { String(bytes, cf("GB18030")) }
            .getOrElse { String(bytes, Charsets.UTF_8) }
            .trimStart('\uFEFF')
    }

    private fun strictDecode(bytes: ByteArray, cs: java.nio.charset.Charset): String? = runCatching {
        val dec = cs.newDecoder()
        dec.onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
        dec.onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        dec.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
    }.getOrNull()

    fun sizeText(size: Long): String = when {
        size >= 1024L * 1024 -> "%.1f MB".format(size / 1024.0 / 1024.0)
        size >= 1024L -> "%.0f KB".format(size / 1024.0)
        else -> "$size B"
    }
}
