package com.gamemale.client

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 关注：板块 / 子板块 / 细分标签。用 url 做唯一键，按关注时间倒序。 */
object FollowStore {
    const val MAX = 200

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

    fun load(ctx: Context): List<Entry> = runCatching {
        val f = file(ctx)
        if (!f.exists()) return seedList()
        val arr = JSONArray(f.readText())
        val out = ArrayList<Entry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("key", "")
            val url = o.optString("url", "")
            if (key.isBlank() || url.isBlank()) continue
            out.add(
                Entry(
                    key,
                    o.optString("name", ""),
                    url,
                    o.optString("icon", ""),
                    o.optString("kind", "board"),
                    o.optLong("ts", 0L)
                )
            )
        }
        if (out.isEmpty()) seedList() else out
    }.getOrDefault(seedList())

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

    fun isFollowed(ctx: Context, url: String): Boolean =
        load(ctx).any { it.url == url || it.key == url }

    fun add(ctx: Context, name: String, url: String, icon: String = "", kind: String = "board"): List<Entry> {
        val key = url.ifBlank { return load(ctx) }
        val old = load(ctx).filter { it.url != key && it.key != key }
        val next = (listOf(Entry(key, name, key, icon, kind, System.currentTimeMillis())) + old).take(MAX)
        save(ctx, next)
        return next
    }

    /** 关注管理里拖动排序：直接按新顺序整表落盘，保持列表与界面一致。 */
    fun reorder(ctx: Context, list: List<Entry>): List<Entry> {
        save(ctx, list.take(MAX))
        return list.take(MAX)
    }

    fun remove(ctx: Context, url: String): List<Entry> {
        val next = load(ctx).filter { it.url != url && it.key != url }
        save(ctx, next)
        return next
    }
}
