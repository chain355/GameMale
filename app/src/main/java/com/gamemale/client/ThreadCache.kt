package com.gamemale.client

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * 帖子本地缓存：把抓到的整页 HTML 连同标题/最后编辑时间存到 APP 私有目录，
 * 下次打开同一条帖子先本地还原，再后台比对标题与编辑时间决定是否替换。
 */
/** 正文图片的本地存图（不是只存链接）：按 url 哈希落盘，展示/相册都直接用本地文件 */
object ImageStore {
    private var dir: File? = null

    fun init(ctx: Context) {
        val d = File(ctx.applicationContext.filesDir, "images")
        d.mkdirs()
        dir = d
    }

    fun fileFor(url: String): File? {
        val d = dir ?: return null
        return File(d, Integer.toHexString(url.hashCode()) + ".img")
    }

    fun local(url: String): File? = fileFor(url)?.takeIf { it.exists() && it.length() > 0 }

    fun hasUrl(url: String): Boolean = local(url) != null

    fun save(url: String, bytes: ByteArray): Boolean {
        val f = fileFor(url) ?: return false
        return runCatching { f.writeBytes(bytes); true }.getOrDefault(false)
    }

    fun readBytes(url: String): ByteArray? = local(url)?.let { runCatching { it.readBytes() }.getOrNull() }

    fun files(): List<File> = dir?.listFiles()?.toList() ?: emptyList()

    fun totalBytes(): Long = files().sumOf { it.length() }

    fun count(): Int = dir?.listFiles()?.size ?: 0

    fun clear() {
        dir?.listFiles()?.forEach { it.delete() }
    }

    /** 按最旧优先删除图片，直到释放至少 [excess] 字节；返回实际释放的字节数。 */
    fun trimOldest(excess: Long): Long {
        if (excess <= 0) return 0L
        var freed = 0L
        for (f in files().sortedBy { it.lastModified() }) {
            if (freed >= excess) break
            val len = f.length()
            if (f.delete()) freed += len
        }
        return freed
    }
}

/** 帖子首图（列表预览图）的持久缓存：tid -> 图片 url 列表，避免列表刷新后又去联网抓预览图 */
object ThumbStore {
    private val map = LinkedHashMap<String, List<String>>()
    private var file: File? = null
    private val listeners = java.util.concurrent.CopyOnWriteArraySet<() -> Unit>()
    private val mainHandler by lazy { android.os.Handler(android.os.Looper.getMainLooper()) }

    /** 补图可能在后台线程完成，统一回主线程通知列表刷新。 */
    fun addListener(listener: () -> Unit) { listeners.add(listener) }
    fun removeListener(listener: () -> Unit) { listeners.remove(listener) }
    private fun notifyChanged() {
        if (listeners.isEmpty()) return
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            listeners.forEach { it() }
        } else {
            mainHandler.post { listeners.forEach { it() } }
        }
    }

    fun init(ctx: Context) {
        val f = File(ctx.applicationContext.filesDir, "thumbs.json")
        file = f
        runCatching {
            if (!f.exists()) return
            val root = JSONObject(f.readText())
            val arr = root.optJSONArray("items") ?: return
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tid = o.optString("tid")
                val urls = o.optJSONArray("urls") ?: continue
                val list = ArrayList<String>()
                for (j in 0 until urls.length()) list.add(urls.getString(j))
                if (tid.isNotEmpty() && list.isNotEmpty()) map[tid] = list
            }
        }
    }

    fun get(tid: String): List<String> = map[tid] ?: emptyList()

    fun put(tid: String, urls: List<String>) {
        if (urls.isEmpty()) return
        map[tid] = urls
        val f = file ?: return
        runCatching {
            if (map.size > 500) map.remove(map.keys.first())
            val arr = org.json.JSONArray()
            map.forEach { (k, v) ->
                arr.put(JSONObject().put("tid", k).put("urls", org.json.JSONArray(v)))
            }
            f.writeText(JSONObject().put("items", arr).toString())
        }
        notifyChanged()
    }

    fun clear() {
        map.clear()
        file?.delete()
        notifyChanged()
    }
}

/** 用户等级/用户组缓存：uid -> 等级或特殊用户组文本（如 Lvl. 5 · I、站员、版主）。个人主页/日志页本身常取不到时，统一沿用帖子详情里解析到的结果。 */
object UserLevelStore {
    private val map = LinkedHashMap<String, String>()
    private var file: File? = null

    fun init(ctx: Context) {
        val f = File(ctx.applicationContext.filesDir, "userlevels.json")
        file = f
        runCatching {
            if (!f.exists()) return
            val root = JSONObject(f.readText())
            val obj = root.optJSONObject("levels") ?: return
            val keys = obj.keys()
            while (keys.hasNext()) {
                val uid = keys.next()
                val lv = obj.optString(uid).trim()
                if (uid.isNotBlank() && lv.isNotBlank()) map[uid] = lv
            }
        }
    }

    fun get(uid: String): String = if (uid.isBlank()) "" else map[uid].orEmpty()

    fun put(uid: String, level: String) {
        if (uid.isBlank() || level.isBlank()) return
        val lv = level.trim()
        if (map[uid] == lv) return
        map[uid] = lv
        if (map.size > 600) map.remove(map.keys.first())
        val f = file ?: return
        runCatching {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            f.writeText(JSONObject().put("levels", obj).toString())
        }
    }
}

class ThreadCache(ctx: Context) {

    data class Entry(val tid: String, var title: String, var edited: String, var bytes: Long, var ts: Long)

    private val app = ctx.applicationContext
    private val dir = File(app.filesDir, "threadcache")
    private val indexFile = File(dir, "index.json")
    private val prefs = app.getSharedPreferences("gm", Context.MODE_PRIVATE)
    private val index = LinkedHashMap<String, Entry>()

    init {
        dir.mkdirs()
        loadIndex()
    }

    var limitMb: Int
        get() = prefs.getInt("cacheMb", 300)
        set(value) {
            // 只持久化上限；实际裁剪统一交给后台缓存维护任务，不能在主线程 trim。
            prefs.edit().putInt("cacheMb", value.coerceIn(50, 2000)).apply()
        }

    private fun fileOf(tid: String) = File(dir, "$tid.html")

    private fun loadIndex() {
        runCatching {
            if (!indexFile.exists()) return
            val root = JSONObject(indexFile.readText())
            val arr = root.optJSONArray("items") ?: return
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tid = o.optString("tid")
                if (tid.isEmpty()) continue
                index[tid] = Entry(
                    tid = tid,
                    title = o.optString("title"),
                    edited = o.optString("edited"),
                    bytes = o.optLong("bytes"),
                    ts = o.optLong("ts")
                )
            }
        }
    }

    private fun saveIndex() {
        runCatching {
            val arr = org.json.JSONArray()
            index.values.forEach { e ->
                arr.put(
                    JSONObject()
                        .put("tid", e.tid)
                        .put("title", e.title)
                        .put("edited", e.edited)
                        .put("bytes", e.bytes)
                        .put("ts", e.ts)
                )
            }
            indexFile.writeText(JSONObject().put("items", arr).toString())
        }
    }

    /** 命中就直接返回整页 HTML；标题/编辑时间用于决定要不要后台换新 */
    fun read(tid: String): Pair<String, Entry>? {
        val e = index[tid] ?: return null
        val f = fileOf(tid)
        if (!f.exists()) {
            index.remove(tid)
            saveIndex()
            return null
        }
        val html = runCatching { f.readText() }.getOrNull() ?: return null
        e.ts = System.currentTimeMillis()
        saveIndex()
        return html to e
    }

    fun save(tid: String, title: String, edited: String, html: String) {
        runCatching {
            val f = fileOf(tid)
            f.writeText(html)
            index[tid] = Entry(tid, title, edited, f.length(), System.currentTimeMillis())
            saveIndex()
            enforceLimit()
        }
    }

    fun has(tid: String): Boolean = index[tid]?.let { fileOf(tid).exists() } ?: false

    /** 索引里保存的标题，不读整页 HTML，可用来快速修复浏览记录标题 */
    fun title(tid: String): String? = index[tid]?.title?.takeIf { it.isNotBlank() }

    /** 从缓存 HTML 开头提取帖子分类标签（只读到 </h1> 附近），供旧收藏/浏览记录回填 */
    fun tag(tid: String): String? {
        val f = fileOf(tid)
        if (!f.exists()) return null
        val html = runCatching {
            f.inputStream().bufferedReader(Charsets.UTF_8).use { br ->
                val sb = StringBuilder()
                val buf = CharArray(4096)
                while (sb.length < 96_000) {
                    val n = br.read(buf)
                    if (n <= 0) break
                    sb.append(buf, 0, n)
                    if (sb.indexOf("</h1>") >= 0) break
                }
                sb.toString()
            }
        }.getOrNull() ?: return null
        return Site.tagFromThreadHtml(html)?.takeIf { it.isNotBlank() }
    }

    /** 帖子页面缓存（HTML + 索引）占用的字节数；不含 ImageStore。 */
    fun pageBytes(): Long = index.values.sumOf { it.bytes } +
        runCatching { indexFile.length() }.getOrDefault(0L)

    fun totalBytes(): Long = pageBytes() + ImageStore.totalBytes()

    fun count(): Int = index.size

    /** 只清帖子页面缓存，保留正文图片，供存储空间里单独清理「帖子缓存」。 */
    fun clearPages() {
        runCatching {
            dir.listFiles()?.filter { it.isFile && it.name.endsWith(".html") }?.forEach { it.delete() }
            indexFile.delete()
            index.clear()
        }
        dir.mkdirs()
    }

    fun clear() {
        runCatching {
            dir.listFiles()?.forEach { it.delete() }
            index.clear()
            ImageStore.clear()
        }
        dir.mkdirs()
        saveIndex()
    }

    private fun enforceLimit() = trimTo(limitMb.toLong() * 1024L * 1024L)

    /** 按字节上限裁剪帖子缓存（图片先删，再删最旧的帖子页），供清缓存策略调用 */
    fun trimTo(limit: Long) {
        var total = totalBytes()
        if (total <= limit) return
        val imageFreed = ImageStore.trimOldest(total - limit)
        total -= imageFreed
        if (total <= limit) return
        trimPagesOldest(total - limit)
    }

    /** 只删最旧的帖子页面，直到释放至少 [excess] 字节；返回实际释放的字节数。 */
    fun trimPagesOldest(excess: Long): Long {
        if (excess <= 0) return 0L
        var freed = 0L
        var changed = false
        for (e in index.values.sortedBy { it.ts }) {
            if (freed >= excess) break
            if (fileOf(e.tid).delete()) freed += e.bytes
            index.remove(e.tid)
            changed = true
        }
        if (changed) saveIndex()
        return freed
    }
}

/**
 * 列表快照：把「版块/搜索结果列表」的结构（标题、tid、作者、时间、预览图地址）存到磁盘，
 * 冷启动先拿它铺一屏，再静默刷新替换，避免每次启动都空等整页加载。
 */
object SnapshotStore {
    private var dir: File? = null
    private val mem = HashMap<String, ForumPage>()

    fun init(ctx: Context) {
        dir = File(ctx.applicationContext.filesDir, "lists").apply { mkdirs() }
    }

    private fun fileOf(url: String): File? {
        val d = dir ?: return null
        return File(d, Integer.toHexString(url.hashCode()) + ".json")
    }

    fun get(url: String): ForumPage? {
        mem[url]?.let { return it }
        val f = fileOf(url) ?: return null
        if (!f.exists()) return null
        return runCatching {
            val o = JSONObject(f.readText())
            if (o.optString("url") != url) return null
            val arr = o.optJSONArray("threads") ?: return null
            val threads = ArrayList<ThreadItem>()
            for (i in 0 until arr.length()) {
                val t = arr.getJSONObject(i)
                val thumbs = ArrayList<String>()
                t.optJSONArray("thumbs")?.let { ta ->
                    for (j in 0 until ta.length()) thumbs.add(ta.getString(j))
                }
                // 旧版快照可能只有 tid，预览图则在 ThumbStore 中。还原时补齐，
                // 冷启动不再把用户已经加载过的图片丢掉。
                if (thumbs.isEmpty()) thumbs.addAll(ThumbStore.get(t.optString("tid")))
                threads.add(
                    ThreadItem(
                        tid = t.optString("tid"),
                        title = t.optString("title"),
                        url = t.optString("url"),
                        typeName = t.optString("type").ifEmpty { null },
                        author = t.optString("author"),
                        date = t.optString("date"),
                        replies = t.optString("replies"),
                        views = t.optString("views"),
                        sticky = t.optBoolean("sticky"),
                        thumbs = thumbs,
                        avatar = t.optString("avatar"),
                        board = t.optString("board"),
                        authorUid = t.optString("authorUid"),
                        typeUrl = t.optString("typeUrl"),
                        boardUrl = t.optString("boardUrl")
                    )
                )
            }
            val banner = o.optString("banner")
            val notice = o.optString("notice")
            val images = ArrayList<String>()
            o.optJSONArray("images")?.let { ia ->
                for (j in 0 until ia.length()) images.add(ia.getString(j))
            }
            if (threads.isEmpty() && banner.isBlank() && notice.isBlank() && images.isEmpty()) return null
            ForumPage(
                title = o.optString("title"),
                cats = emptyList(),
                threads = threads,
                pages = emptyList(),
                pageNo = o.optInt("pageNo", 1),
                pageCount = o.optInt("pageCount", 1),
                banner = banner,
                icon = o.optString("icon"),
                notice = notice,
                images = images,
                joinUrl = o.optString("joinUrl"),
                joinLabel = o.optString("joinLabel")
            ).also { mem[url] = it }
        }.getOrNull()
    }

    fun put(url: String, page: ForumPage) {
        if (page.threads.isEmpty() && page.banner.isBlank() && page.notice.isBlank() && page.images.isEmpty()) return
        mem[url] = page
        val f = fileOf(url) ?: return
        runCatching {
            val arr = org.json.JSONArray()
            for (t in page.threads.take(200)) {
                arr.put(
                    JSONObject()
                        .put("tid", t.tid).put("title", t.title).put("url", t.url)
                        .put("type", t.typeName ?: "").put("author", t.author)
                        .put("date", t.date).put("replies", t.replies).put("views", t.views)
                        .put("sticky", t.sticky)
                        .put("thumbs", org.json.JSONArray(t.thumbs))
                        .put("avatar", t.avatar)
                        .put("board", t.board)
                        .put("authorUid", t.authorUid)
                        .put("typeUrl", t.typeUrl)
                        .put("boardUrl", t.boardUrl)
                )
            }
            val json = JSONObject().put("url", url).put("title", page.title)
                .put("pageNo", page.pageNo).put("pageCount", page.pageCount)
                .put("banner", page.banner).put("icon", page.icon).put("notice", page.notice)
                .put("images", org.json.JSONArray(page.images))
                .put("joinUrl", page.joinUrl).put("joinLabel", page.joinLabel)
                .put("threads", arr).toString()
            // 先写临时文件再替换：刷新刚回来就被系统杀掉时，不会留下半截 JSON。
            val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(json)
            if (!tmp.renameTo(f)) {
                f.writeText(json)
                tmp.delete()
            }
            // 最多留 8 个列表快照
            dir?.listFiles()?.sortedByDescending { it.lastModified() }?.drop(8)?.forEach { it.delete() }
        }
    }

    fun remove(url: String) {
        mem.remove(url)
        fileOf(url)?.delete()
    }

    fun clear() {
        mem.clear()
        dir?.listFiles()?.forEach { it.delete() }
    }
}
