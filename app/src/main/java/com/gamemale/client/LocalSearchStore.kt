package com.gamemale.client

/** 个人主页/「我」页本地搜索的结果快照；只存内存，供搜索结果页按 id 取回。 */
data class LocalSearchResult(
    val query: String,
    val uid: String,
    val threads: List<ThreadItem>,
    val blogs: List<ProfileBlog>
)

object LocalSearchStore {
    private val map = LinkedHashMap<Int, LocalSearchResult>()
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
}
