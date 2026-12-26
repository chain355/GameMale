package com.gamemale.client

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 个人主页快照：按 UID 保存概览、主题（含预览图）、日志与相册。
 * 冷启动/切换用户时先铺快照，再静默请求最新数据，避免刷新过程中页面空白。
 */
object ProfileSnapshotStore {
    data class Snapshot(
        val uid: String,
        val displayName: String,
        val overview: ProfileOverview?,
        val threads: ForumPage?,
        val blogs: List<ProfileBlog>,
        val albums: List<ProfileAlbum>,
    )

    private var dir: File? = null
    private val mem = HashMap<String, Snapshot>()

    fun init(ctx: Context) {
        dir = File(ctx.applicationContext.filesDir, "profile-snapshots").apply { mkdirs() }
    }

    private fun fileOf(uid: String): File? {
        val d = dir ?: return null
        if (uid.isBlank() || !uid.all(Char::isDigit)) return null
        return File(d, uid + ".json")
    }

    fun get(uid: String): Snapshot? {
        if (uid.isBlank()) return null
        mem[uid]?.let { return it }
        val f = fileOf(uid) ?: return null
        if (!f.exists()) return null
        return runCatching {
            val o = JSONObject(f.readText())
            if (o.optString("uid") != uid) return null
            val overview = o.optJSONObject("overview")?.let(::readOverview)
            val threads = o.optJSONObject("threads")?.let(::readThreads)
            val blogs = ArrayList<ProfileBlog>()
            o.optJSONArray("blogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val b = arr.optJSONObject(i) ?: continue
                    val id = b.optString("id")
                    val url = b.optString("url")
                    if (id.isBlank() && url.isBlank()) continue
                    blogs.add(
                        ProfileBlog(
                            id = id,
                            title = b.optString("title"),
                            url = url,
                            date = b.optString("date"),
                            summary = b.optString("summary"),
                            thumb = b.optString("thumb"),
                            reads = b.optString("reads"),
                            comments = b.optString("comments")
                        )
                    )
                }
            }
            val albums = ArrayList<ProfileAlbum>()
            o.optJSONArray("albums")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.optJSONObject(i) ?: continue
                    val id = a.optString("id")
                    val url = a.optString("url")
                    if (id.isBlank() && url.isBlank()) continue
                    albums.add(
                        ProfileAlbum(
                            id = id,
                            title = a.optString("title"),
                            url = url,
                            cover = a.optString("cover"),
                            count = a.optString("count")
                        )
                    )
                }
            }
            if (overview == null && threads == null && blogs.isEmpty() && albums.isEmpty()) return null
            Snapshot(uid, o.optString("displayName"), overview, threads, blogs, albums)
                .also { mem[uid] = it }
        }.getOrNull()
    }

    fun put(uid: String, snapshot: Snapshot) {
        if (uid.isBlank()) return
        mem[uid] = snapshot
        val f = fileOf(uid) ?: return
        runCatching {
            val o = JSONObject()
                .put("uid", uid)
                .put("displayName", snapshot.displayName)
            snapshot.overview?.let { o.put("overview", writeOverview(it)) }
            snapshot.threads?.let { o.put("threads", writeThreads(it)) }
            val blogs = JSONArray()
            for (b in snapshot.blogs.take(80)) {
                blogs.put(
                    JSONObject()
                        .put("id", b.id).put("title", b.title).put("url", b.url)
                        .put("date", b.date).put("summary", b.summary)
                        .put("thumb", b.thumb).put("reads", b.reads).put("comments", b.comments)
                )
            }
            o.put("blogs", blogs)
            val albums = JSONArray()
            for (a in snapshot.albums.take(80)) {
                albums.put(
                    JSONObject()
                        .put("id", a.id).put("title", a.title).put("url", a.url)
                        .put("cover", a.cover).put("count", a.count)
                )
            }
            o.put("albums", albums)
            val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(o.toString())
            if (!tmp.renameTo(f)) {
                f.writeText(o.toString())
                tmp.delete()
            }
            dir?.listFiles()?.sortedByDescending { it.lastModified() }?.drop(16)?.forEach { it.delete() }
        }
    }

    fun clear() {
        mem.clear()
        dir?.listFiles()?.forEach { it.delete() }
    }

    private fun writeOverview(v: ProfileOverview): JSONObject = JSONObject()
        .put("uid", v.uid).put("username", v.username).put("avatar", v.avatar)
        .put("title", v.title).put("bio", v.bio).put("level", v.level)
        .put("visits", v.visits).put("points", v.points)
        .put("threadsCount", v.threadsCount).put("blogsCount", v.blogsCount)
        .put("albumsCount", v.albumsCount)

    private fun readOverview(o: JSONObject): ProfileOverview = ProfileOverview(
        uid = o.optString("uid"),
        username = o.optString("username"),
        avatar = o.optString("avatar"),
        title = o.optString("title"),
        bio = o.optString("bio"),
        level = o.optString("level"),
        visits = o.optString("visits"),
        points = o.optString("points"),
        threadsCount = o.optString("threadsCount"),
        blogsCount = o.optString("blogsCount"),
        albumsCount = o.optString("albumsCount")
    )

    private fun writeThreads(page: ForumPage): JSONObject {
        val arr = JSONArray()
        for (t in page.threads.take(120)) {
            val thumbs = JSONArray()
            for (u in t.thumbs) thumbs.put(u)
            arr.put(
                JSONObject()
                    .put("tid", t.tid).put("title", t.title).put("url", t.url)
                    .put("type", t.typeName ?: "").put("author", t.author)
                    .put("date", t.date).put("replies", t.replies).put("views", t.views)
                    .put("sticky", t.sticky).put("thumbs", thumbs)
                    .put("avatar", t.avatar).put("board", t.board)
                    .put("authorUid", t.authorUid)
                    .put("typeUrl", t.typeUrl).put("boardUrl", t.boardUrl)
            )
        }
        return JSONObject()
            .put("title", page.title)
            .put("pageNo", page.pageNo)
            .put("pageCount", page.pageCount)
            .put("threads", arr)
    }

    private fun readThreads(o: JSONObject): ForumPage {
        val arr = o.optJSONArray("threads") ?: return ForumPage(
            o.optString("title"), emptyList(), emptyList(), emptyList(),
            o.optInt("pageNo", 1), o.optInt("pageCount", 1)
        )
        val threads = ArrayList<ThreadItem>()
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            val tid = t.optString("tid")
            if (tid.isBlank()) continue
            val thumbs = ArrayList<String>()
            t.optJSONArray("thumbs")?.let { ta ->
                for (j in 0 until ta.length()) thumbs.add(ta.getString(j))
            }
            if (thumbs.isEmpty()) thumbs.addAll(ThumbStore.get(tid))
            threads.add(
                ThreadItem(
                    tid = tid,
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
        return ForumPage(
            o.optString("title"),
            emptyList(),
            threads,
            emptyList(),
            o.optInt("pageNo", 1),
            o.optInt("pageCount", 1)
        )
    }
}
