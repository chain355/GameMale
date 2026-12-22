package com.gamemale.client

/**
 * 记录当前列表中每篇帖子预览图所属的图集（同一篇帖子的全部预览图）。
 * 点击任意列表预览图时，图片查看器用它做横向翻页；离开列表后旧条目会被新列表覆盖。
 */
object PreviewGallery {
    private val groups = object : LinkedHashMap<String, List<String>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<String>>?): Boolean =
            size > 160
    }

    @Synchronized
    fun register(urls: List<String>) {
        val clean = urls.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return
        for (u in clean) groups[u] = clean
    }

    @Synchronized
    fun groupFor(url: String): List<String> {
        val hit = groups[url] ?: return emptyList()
        return if (url in hit) hit else emptyList()
    }
}
