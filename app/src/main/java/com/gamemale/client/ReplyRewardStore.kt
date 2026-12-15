package com.gamemale.client

import android.content.Context
import java.util.Calendar

/**
 * 站点「每月回帖奖励」的本地账本。
 *
 * 规则（站点侧）：会员在自然月内回复他人当月发布的主题，累计 40 个不同主题即可领取一次；
 * 每月 1 日重置，同一主题重复回复不计。
 *
 * 这里只做本地计数与去重，用来判断「什么时候值得去站点看一眼」。
 * 真正的完成状态以站点进度条为准——本地计数可能因为漏记/多记而偏离，
 * 所以达到阈值后先读页面，页面说没到就不领。
 */
object ReplyRewardStore {

    /** 站点要求的当月主题回复数。 */
    const val TARGET = 40

    data class State(
        val month: String,
        val count: Int,
        val tids: Set<String>,
        val claimed: Boolean,
    )

    private const val PREF = "gm"
    private const val K_MONTH = "replyRewardMonth"
    private const val K_COUNT = "replyRewardCount"
    private const val K_TIDS = "replyRewardTids"
    private const val K_CLAIMED = "replyRewardClaimed"

    fun monthKey(now: Long = System.currentTimeMillis()): String {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        return "%d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
    }

    fun load(ctx: Context): State {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val month = monthKey()
        val saved = sp.getString(K_MONTH, "") ?: ""
        // 换月了：1 号起从 0 重新计，领取标记也一起作废。
        if (saved != month) {
            sp.edit()
                .putString(K_MONTH, month)
                .putInt(K_COUNT, 0)
                .putString(K_TIDS, "")
                .putBoolean(K_CLAIMED, false)
                .commit()
            return State(month, 0, emptySet(), false)
        }
        val tids = (sp.getString(K_TIDS, "") ?: "")
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        return State(
            month = month,
            count = sp.getInt(K_COUNT, 0),
            tids = tids,
            claimed = sp.getBoolean(K_CLAIMED, false),
        )
    }

    /** 帖子发布时间是不是本自然月（站点要求只能回本月发布的主题）。 */
    fun postedThisMonth(postTime: String, now: Long = System.currentTimeMillis()): Boolean {
        if (postTime.isBlank()) return false
        val c = Calendar.getInstance().apply { timeInMillis = now }
        val year = c.get(Calendar.YEAR)
        val month = c.get(Calendar.MONTH) + 1
        // 形如 2026-12-1 10:22 / 2026-12-01 10:22
        val m = Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})").find(postTime) ?: return false
        val y = m.groupValues[1].toIntOrNull() ?: return false
        val mo = m.groupValues[2].toIntOrNull() ?: return false
        return y == year && mo == month
    }

    /**
     * 记一次有效回复。返回记完之后的状态，以及这次是不是刚好跨过阈值。
     * 同一 tid 只算一次（同主题重复回复无效）。
     */
    fun record(ctx: Context, tid: String, postTime: String): Pair<State, Boolean> {
        if (tid.isBlank()) return load(ctx) to false
        if (!postedThisMonth(postTime)) {
            Diag.log("reward", "跳过：主题不是本月发布 time=$postTime tid=$tid")
            return load(ctx) to false
        }
        val cur = load(ctx)
        if (cur.claimed) return cur to false
        if (cur.tids.contains(tid)) {
            Diag.log("reward", "跳过：本月已计过该主题 tid=$tid")
            return cur to false
        }
        val next = cur.copy(count = cur.count + 1, tids = cur.tids + tid)
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(K_MONTH, next.month)
            .putInt(K_COUNT, next.count)
            .putString(K_TIDS, next.tids.joinToString(","))
            .commit()
        Diag.log("reward", "计数 " + next.count + "/" + TARGET + " tid=" + tid)
        return next to (cur.count < TARGET && next.count >= TARGET)
    }

    fun markClaimed(ctx: Context) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putBoolean(K_CLAIMED, true)
            .commit()
    }

    /** 把本地计数对齐到站点读到的进度（站点是权威）。 */
    fun syncCount(ctx: Context, count: Int) {
        val cur = load(ctx)
        if (cur.claimed) return
        val fixed = count.coerceIn(0, TARGET)
        if (fixed == cur.count) return
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putInt(K_COUNT, fixed)
            .commit()
        Diag.log("reward", "对齐站点进度 " + cur.count + " -> " + fixed)
    }
}