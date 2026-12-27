package com.gamemale.client

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 关注：板块 / 子板块 / 细分标签。用 url 做唯一键，按关注时间倒序。 */
object FollowStore {
    const val MAX = 200

    /** 「全部关注」不是真实关注项，只在关注页与关注管理里作为固定的第一项出现。 */
    const val ALL_KEY = "__all_follow__"
    const val ALL_URL = "gamemale://all-follow"
    const val KIND_ALL = "all"

    fun allEntry(): Entry = Entry(ALL_KEY, "全部关注", ALL_URL, "", KIND_ALL, 0L)

    /** 保证第一项永远是「全部关注」，并且不落盘。 */
    fun withAll(list: List<Entry>): List<Entry> =
        listOf(allEntry()) + list.filter { it.kind != KIND_ALL && it.key != ALL_KEY }

    data class Entry(
        val key: String,
        val name: String,
        val url: String,
        val icon: String = "",
        val kind: String = "board",
        val ts: Long = 0L
    )

    private fun file(ctx: Context) = File(ctx.filesDir, "follow.json")

    private fun seedList(): List<Entry> = listOf(
        Entry(ANIME_URL, "和谐动漫", ANIME_URL, "", "board", 1L),
        Entry(GAME_URL, "和谐游戏", GAME_URL, "", "board", 2L),
    )

    /** 把旧版默认关注（和谐动漫、和谐游戏）落盘，仅升级迁移时调用。 */
    fun seedDefaults(ctx: Context): List<Entry> {
        val seed = seedList()
        save(ctx, seed)
        return withAll(seed)
    }

    /** 清空关注列表（新装用户不再默认关注任何板块）。 */
    fun clearAll(ctx: Context): List<Entry> {
        save(ctx, emptyList())
        return withAll(emptyList())
    }

    fun load(ctx: Context): List<Entry> = runCatching {
        val f = file(ctx)
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        val out = ArrayList<Entry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("key", "")
            val url = o.optString("url", "")
            if (key.isBlank() || url.isBlank()) continue
            // 旧版本可能把「问题 (26)」这种带帖子数的标签名存了下来，读的时候一并洗净。
            if (o.optString("kind", "board") == KIND_ALL || key == ALL_KEY) continue
            out.add(
                Entry(
                    key,
                    if (o.optString("kind", "board") == "tag") Site.cleanCatName(o.optString("name", "")) else o.optString("name", ""),
                    url,
                    o.optString("icon", ""),
                    o.optString("kind", "board"),
                    o.optLong("ts", 0L)
                )
            )
        }
        out
    }.getOrDefault(emptyList())

    private fun save(ctx: Context, list: List<Entry>) {
        runCatching {
            val arr = JSONArray()
            for (e in list.take(MAX)) {
                arr.put(
                    JSONObject()
                        .put("key", e.key)
                        .put("name", e.name)
                        .put("url", e.url)
                        .put("icon", e.icon)
                        .put("kind", e.kind)
                        .put("ts", e.ts)
                )
            }
            val tmp = File(ctx.filesDir, "follow.json.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(file(ctx))
        }
    }

    /**
     * 同一关注目标：细分标签按 fid+typeid，板块按 fid 且双方都不带 typeid。
     * 用户主页等没有 fid 的地址仍按完整字符串比较。
     */
    fun sameTarget(a: String, b: String): Boolean {
        if (a == b) return true
        val fa = Site.boardFid(a)
        val fb = Site.boardFid(b)
        if (fa == null || fb == null || fa != fb) return false
        return Site.boardTypeId(a) == Site.boardTypeId(b)
    }

    fun hits(keys: Collection<String>, url: String): Boolean =
        keys.any { sameTarget(it, url) }

    fun isFollowed(ctx: Context, url: String): Boolean =
        load(ctx).any { sameTarget(it.url, url) || it.key == url }

    fun add(ctx: Context, name: String, url: String, icon: String = "", kind: String = "board"): List<Entry> {
        val key = url.ifBlank { return withAll(load(ctx)) }
        val old = load(ctx).filter { !sameTarget(it.url, key) && it.key != key }
        val clean = if (kind == "tag") Site.cleanCatName(name) else name.trim()
        val next = (listOf(Entry(key, clean, key, icon, kind, System.currentTimeMillis())) + old).take(MAX)
        save(ctx, next)
        return withAll(next)
    }

    /** 关注管理里拖动排序：直接按新顺序整表落盘，保持列表与界面一致。 */
    fun reorder(ctx: Context, list: List<Entry>): List<Entry> {
        // 「全部关注」固定在首位，不写进 follow.json
        val real = list.filter { it.kind != KIND_ALL && it.key != ALL_KEY }.take(MAX)
        save(ctx, real)
        return withAll(real)
    }

    fun remove(ctx: Context, url: String): List<Entry> {
        val next = load(ctx).filter { !sameTarget(it.url, url) && it.key != url }
        save(ctx, next)
        return withAll(next)
    }
}
