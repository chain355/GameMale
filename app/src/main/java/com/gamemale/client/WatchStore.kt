package com.gamemale.client

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 收藏：手动收藏的帖子，按收藏时间倒序，最近的在最前 */
object WatchStore {
    const val MAX = 200

    data class Entry(
        val tid: Long,
        val title: String,
        val url: String,
        val ts: Long,
        /** 帖子原有标签（分类标签等），用于在收藏列表标题上方显示 */
        val tag: String = ""
    )

    private fun file(ctx: Context) = File(ctx.filesDir, "watch.json")

    fun load(ctx: Context): List<Entry> = runCatching {
        val f = file(ctx)
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        val out = ArrayList<Entry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val tid = o.optLong("tid", 0)
            val url = o.optString("url", "")
            if (tid <= 0 || url.isBlank()) continue
            out.add(Entry(tid, o.optString("title", ""), url, o.optLong("ts", 0), o.optString("tag", "")))
        }
        out
    }.getOrDefault(emptyList())

    private fun save(ctx: Context, list: List<Entry>) {
        runCatching {
            val arr = JSONArray()
            for (e in list.take(MAX)) {
                arr.put(
                    JSONObject()
                        .put("tid", e.tid)
                        .put("title", e.title)
                        .put("url", e.url)
                        .put("ts", e.ts)
                        .put("tag", e.tag)
                )
            }
            val tmp = File(ctx.filesDir, "watch.json.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(file(ctx))
        }
    }

    fun has(ctx: Context, tid: Long): Boolean = load(ctx).any { it.tid == tid }

    /** 收藏；已在列表里则把时间刷新到最前（重复点击不会产生两条）；tag 为空时沿用旧标签 */
    fun add(ctx: Context, tid: Long, title: String, url: String, tag: String = ""): List<Entry> {
        val cur = load(ctx)
        val old = cur.firstOrNull { it.tid == tid }
        val resolvedTag = tag.trim().ifEmpty { old?.tag.orEmpty() }
        val next = (listOf(Entry(tid, title, url, System.currentTimeMillis(), resolvedTag)) + cur.filter { it.tid != tid }).take(MAX)
        save(ctx, next)
        return next
    }

    /** 批量回填旧收藏的分类标签（只补空白标签） */
    fun retagMany(ctx: Context, fixes: Map<Long, String>): List<Entry> {
        if (fixes.isEmpty()) return load(ctx)
        val cur = load(ctx)
        var changed = 0
        val next = cur.map { e ->
            val tag = fixes[e.tid]?.trim().orEmpty()
            if (e.tag.isBlank() && tag.isNotEmpty()) {
                changed++
                e.copy(tag = tag)
            } else e
        }
        if (changed > 0) save(ctx, next)
        return next
    }

    /** 打开帖子解析出真实分类标签后回填收藏条目；标签为空或条目不存在时不改动 */
    fun retag(ctx: Context, tid: Long, tag: String): List<Entry> {
        val clean = tag.trim()
        val cur = load(ctx)
        if (clean.isEmpty() || cur.none { it.tid == tid }) return cur
        val next = cur.map { if (it.tid == tid) it.copy(tag = clean) else it }
        if (next != cur) save(ctx, next)
        return next
    }

    /** 正文解析出真实标题后，把已收藏那条的占位标题改掉（保留收藏时间与顺序） */
    fun rename(ctx: Context, tid: Long, title: String): List<Entry> {
        if (title.isBlank()) return load(ctx)
        val cur = load(ctx)
        if (cur.none { it.tid == tid }) return cur
        val next = cur.map { if (it.tid == tid) it.copy(title = title) else it }
        save(ctx, next)
        return next
    }

    fun remove(ctx: Context, tid: Long): List<Entry> {
        val next = load(ctx).filter { it.tid != tid }
        save(ctx, next)
        return next
    }

    fun removeMany(ctx: Context, tids: Collection<Long>): List<Entry> {
        val next = load(ctx).filter { it.tid !in tids }
        save(ctx, next)
        return next
    }

    fun clear(ctx: Context): List<Entry> {
        runCatching { file(ctx).delete() }
        return emptyList()
    }
}
