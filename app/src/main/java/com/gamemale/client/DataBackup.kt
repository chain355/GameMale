package com.gamemale.client

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 数据备份：把「用户数据」打包成一个 zip，账号与帖子缓存不在其中。
 *
 * 包内结构：
 * - manifest.json        备份标识、时间、版本、条目说明
 * - data/prefs.json      白名单内的设置项与任务/回帖账本（gm SharedPreferences）
 * - data/follow.json     关注列表（含用户关注）与顺序
 * - data/history.json    浏览记录
 * - data/watch.json      收藏
 * - data/read_tids.json  已读帖子
 * - data/content_prefs.json 屏蔽词与特别关注词
 * - data/attachments.json   附件索引（路径在导入时重写为本机路径）
 * - attachments/<tid>/<文件名> 附件本体
 */
object DataBackup {
    const val MIME = "application/zip"
    private const val APP_TAG = "GameMale-backup"
    private const val FORMAT = 1

    private val DATA_FILES = listOf(
        "follow.json",
        "history.json",
        "watch.json",
        "read_tids.json",
        "content_prefs.json",
        "blocked_users.json"
    )

    /** gm 偏好里属于用户数据/设置的键；账号态（wasLoggedIn/lastAvatar/账号表）、版本与安装标记不导出。 */
    val PREF_KEYS = listOf(
        "themeMode", "blurBg", "highContrast", "fontScale", "navIconOnly", "largeTitleEnabled", "cacheMb", "searchHistory",
        "autoSignEnabled", "autoAwardEnabled", "autoSpaceEnabled", "autoPokeEnabled",
        "autoStanceEnabled", "autoExchangeEnabled", "autoTaskPrefsInitialized",
        "dailyDoneDay", "dailyDone",
        "replyRewardMonth", "replyRewardCount", "replyRewardTids", "replyRewardClaimed"
    )

    /** 给用户看的数据清单（日志与提示里用）。 */
    val EXPORT_SUMMARY = listOf(
        "关注列表（板块与用户）及排序",
        "浏览记录",
        "收藏",
        "已读帖子",
        "屏蔽词与特别关注词",
        "屏蔽用户名单",
        "搜索历史",
        "外观与显示设置（主题、字体缩放、模糊材质、高对比度、大标题模式）",
        "存储上限设置",
        "自动任务开关与今日完成状态",
        "每月回帖奖励账本（计数、已计主题、本月已领取）",
        "附件管理里的全部附件（索引 + 文件本体）"
    )

    data class Result(
        val files: Int,
        val attachments: Int,
        val prefs: Int,
        val bytes: Long
    )

    fun export(ctx: Context, uri: Uri): Result {
        val resolver = ctx.contentResolver
        var files = 0
        var attachments = 0
        var prefCount = 0
        var totalBytes = 0L
        val out = resolver.openOutputStream(uri, "wt") ?: error("无法写入目标文件")
        ZipOutputStream(out.buffered()).use { zip ->
            fun put(name: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
                totalBytes += bytes.size
            }
            // 偏好白名单
            val sp = ctx.getSharedPreferences("gm", Context.MODE_PRIVATE)
            val all = sp.all
            val prefsJson = JSONObject()
            for (key in PREF_KEYS) {
                if (!all.containsKey(key)) continue
                val v = all[key]
                if (v is Set<*>) {
                    val arr = JSONArray()
                    v.forEach { arr.put(it.toString()) }
                    prefsJson.put(key, JSONObject().put("type", "set").put("value", arr))
                } else {
                    val safe: Any? = when (v) {
                        is Float -> v.toDouble()
                        is Int -> v.toLong()
                        else -> v
                    }
                    prefsJson.put(
                        key,
                        JSONObject()
                            .put("type", v?.javaClass?.simpleName ?: "null")
                            .put("value", safe ?: JSONObject.NULL)
                    )
                }
                prefCount++
            }
            put("data/prefs.json", prefsJson.toString(2).toByteArray())

            // 各数据文件
            for (name in DATA_FILES) {
                val f = File(ctx.filesDir, name)
                if (!f.exists()) continue
                put("data/$name", f.readBytes())
                files++
            }

            // 附件：索引 + 本体
            val entries = AttachmentStore.load(ctx)
            val indexOut = JSONArray()
            for (e in entries) {
                val f = e.file
                if (!f.exists()) continue
                val diskName = f.name.ifBlank { e.name.replace('/', '_') }
                val entry = ZipEntry("attachments/${e.tid}/$diskName")
                zip.putNextEntry(entry)
                f.inputStream().use { input -> input.copyTo(zip) }
                zip.closeEntry()
                totalBytes += f.length()
                attachments++
                indexOut.put(
                    JSONObject()
                        .put("id", e.id)
                        .put("tid", e.tid)
                        .put("title", e.title)
                        .put("url", e.url)
                        .put("name", e.name)
                        .put("zip", "attachments/${e.tid}/$diskName")
                        .put("size", f.length())
                        .put("ts", e.ts)
                )
            }
            put("data/attachments.json", indexOut.toString(2).toByteArray())

            val manifest = JSONObject()
                .put("app", APP_TAG)
                .put("format", FORMAT)
                .put("exportedAt", System.currentTimeMillis())
                .put("version", ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "")
                .put("includes", JSONArray(EXPORT_SUMMARY))
                .put("attachments", attachments)
            put("manifest.json", manifest.toString(2).toByteArray())
        }
        return Result(files, attachments, prefCount, totalBytes)
    }

    fun import(ctx: Context, uri: Uri): Result {
        val resolver = ctx.contentResolver
        val entries = LinkedHashMap<String, ByteArray>()
        val input = resolver.openInputStream(uri) ?: error("无法读取所选文件")
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (e.isDirectory) continue
                // 只收认识的条目，避免异常压缩包把内存吃爆
                if (e.name == "manifest.json" || e.name.startsWith("data/") || e.name.startsWith("attachments/")) {
                    val bytes = zip.readBytes()
                    if (bytes.size <= 80 * 1024 * 1024) entries[e.name] = bytes
                }
                zip.closeEntry()
            }
        }
        val manifest = entries["manifest.json"]?.let { runCatching { JSONObject(String(it)) }.getOrNull() }
            ?: error("不是 GameMale 的备份文件")
        if (manifest.optString("app") != APP_TAG) error("不是 GameMale 的备份文件")
        if (manifest.optInt("format", 0) > FORMAT) error("备份来自更新的版本，无法导入")

        var files = 0
        for (name in DATA_FILES) {
            val bytes = entries["data/$name"] ?: continue
            writeAtomic(File(ctx.filesDir, name), bytes)
            files++
        }

        // 偏好
        var prefCount = 0
        entries["data/prefs.json"]?.let { raw ->
            val obj = runCatching { JSONObject(String(raw)) }.getOrNull()
            if (obj != null) {
                val ed = ctx.getSharedPreferences("gm", Context.MODE_PRIVATE).edit()
                for (key in PREF_KEYS) {
                    if (!obj.has(key)) {
                        ed.remove(key)
                        continue
                    }
                    val item = obj.optJSONObject(key) ?: continue
                    val type = item.optString("type")
                    when {
                        type == "set" -> {
                            val arr = item.optJSONArray("value") ?: JSONArray()
                            val set = HashSet<String>()
                            for (i in 0 until arr.length()) set.add(arr.optString(i))
                            ed.putStringSet(key, set)
                        }
                        type == "Boolean" -> ed.putBoolean(key, item.optBoolean("value"))
                        type == "Integer" || type == "Long" -> ed.putInt(key, item.optInt("value"))
                        type == "Float" -> ed.putFloat(key, item.optDouble("value").toFloat())
                        type == "String" -> ed.putString(key, item.optString("value"))
                        else -> continue
                    }
                    prefCount++
                }
                ed.commit()
            }
        }

        // 附件：清掉本机旧附件，按备份还原并重写 index 里的绝对路径
        val attachIndex = entries["data/attachments.json"]?.let { runCatching { JSONArray(String(it)) }.getOrNull() }
        var attachments = 0
        if (attachIndex != null) {
            AttachmentStore.clear(ctx)
            val root = File(ctx.filesDir, "attachments")
            val restored = JSONArray()
            val outList = ArrayList<AttachmentStore.Entry>()
            for (i in 0 until attachIndex.length()) {
                val o = attachIndex.optJSONObject(i) ?: continue
                val tid = o.optLong("tid")
                val zipPath = o.optString("zip")
                val bytes = entries[zipPath] ?: continue
                val fileName = zipPath.substringAfterLast('/')
                if (fileName.isBlank() || fileName.contains("..")) continue
                val dir = File(root, tid.toString()).apply { mkdirs() }
                val target = File(dir, fileName)
                target.writeBytes(bytes)
                val entry = AttachmentStore.Entry(
                    id = o.optLong("id"),
                    tid = tid,
                    title = o.optString("title"),
                    url = o.optString("url"),
                    name = o.optString("name"),
                    path = target.absolutePath,
                    size = bytes.size.toLong(),
                    ts = o.optLong("ts")
                )
                outList.add(entry)
                attachments++
            }
            outList.sortedByDescending { it.ts }.forEach { e ->
                restored.put(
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
            AttachmentStore.writeIndex(ctx, restored.toString())
        }
        return Result(files, attachments, prefCount, manifest.optInt("bytes", 0).toLong())
    }

    private fun writeAtomic(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, target.name + ".import.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) {
            target.writeBytes(bytes)
            tmp.delete()
        }
    }
}