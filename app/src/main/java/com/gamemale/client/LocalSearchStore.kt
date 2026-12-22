package com.gamemale.client

import androidx.compose.runtime.mutableStateMapOf

/** 个人主页/「我」页本地搜索的结果快照；只存内存，供搜索结果页按 id 取回。 */
data class LocalSearchResult(
    val query: String,
    val uid: String,
    val threads: List<ThreadItem>,
    val blogs: List<ProfileBlog>
)

object LocalSearchStore {
    // 搜索结果页直接组合这里的快照；用快照 Map 才能在预览图异步补全后刷新结果列表。
    private val map = mutableStateMapOf<Int, LocalSearchResult>()
    private var seq = 0

    fun put(result: LocalSearchResult): Int {
        val id = ++seq
        map[id] = result
        while (map.size > 8) {
            val first = map.keys.firstOrNull() ?: break
            map.remove(first)
        }
        return id
    }

    fun get(id: Int): LocalSearchResult? = map[id]

    /** 异步补图完成后，把同一 tid 的预览图写回所有仍在内存中的本地搜索结果。 */
    fun patchThumb(tid: String, thumbs: List<String>) {
        if (tid.isBlank() || thumbs.isEmpty()) return
        for ((id, res) in map.toList()) {
            if (res.threads.none { it.tid == tid && it.thumbs != thumbs }) continue
            map[id] = res.copy(threads = res.threads.map {
                if (it.tid == tid) it.copy(thumbs = thumbs) else it
            })
        }
    }
}
