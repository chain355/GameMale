package com.gamemale.client

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 屏蔽用户：按 UID（优先）与用户名匹配，关注/发现/板块等列表隐藏其内容，搜索结果除外。 */
data class BlockedUser(val uid: String, val name: String)

object BlockStore {
    private fun file(ctx: Context) = File(ctx.filesDir, "blocked_users.json")

    fun load(ctx: Context): List<BlockedUser> = runCatching {
        val f = file(ctx)
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        val out = ArrayList<BlockedUser>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val uid = o.optString("uid", "").trim()
            val name = o.optString("name", "").trim()
            if (uid.isEmpty() && name.isEmpty()) continue
            val entry = BlockedUser(uid, name)
            if (out.none { it.uid == entry.uid && it.name == entry.name }) out.add(entry)
        }
        out
    }.getOrDefault(emptyList())

    private fun save(ctx: Context, list: List<BlockedUser>) {
        runCatching {
            val arr = JSONArray()
            for (u in list.distinctBy { it.uid + "|" + it.name.lowercase() }) {
                arr.put(JSONObject().put("uid", u.uid).put("name", u.name))
            }
            val tmp = File(ctx.filesDir, "blocked_users.json.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(file(ctx))
        }
    }

    fun isBlocked(list: List<BlockedUser>, uid: String?, name: String?): Boolean {
        if (list.isEmpty()) return false
        val u = uid?.trim().orEmpty()
        val n = name?.trim().orEmpty()
        return list.any { b ->
            (u.isNotEmpty() && b.uid.isNotEmpty() && b.uid == u) ||
                (n.isNotEmpty() && b.name.isNotEmpty() && b.name.equals(n, ignoreCase = true))
        }
    }

    fun add(ctx: Context, uid: String, name: String): List<BlockedUser> {
        val cur = load(ctx)
        val next = cur.filterNot {
            (uid.isNotBlank() && it.uid == uid) ||
                (name.isNotBlank() && it.name.equals(name, ignoreCase = true))
        } + BlockedUser(uid.trim(), name.trim())
        save(ctx, next)
        return next
    }

    fun remove(ctx: Context, uid: String, name: String): List<BlockedUser> {
        val next = load(ctx).filterNot {
            (uid.isNotBlank() && it.uid == uid) ||
                (name.isNotBlank() && it.name.equals(name, ignoreCase = true))
        }
        save(ctx, next)
        return next
    }
}
