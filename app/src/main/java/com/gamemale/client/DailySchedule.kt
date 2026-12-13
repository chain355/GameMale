package com.gamemale.client

/**
 * 每天按任务记完成。开关当时没开、或这次没做成的，不记入，下次启动再补。
 * 成功才记入，所以失败不会被「今天已经跑过」挡住。
 */
internal object DailySchedule {
    val IDS = listOf("sign", "award", "space", "poke", "stance", "exchange")

    fun pending(enabled: Set<String>, done: Set<String>): List<String> =
        IDS.filter { it in enabled && it !in done }

    /**
     * 旧的 dailyTaskDay 只表示今天跑过一轮，分不出「没开」和「做成了」。
     * 迁移时：现在开关开着、又没有失败标记的，视为已经完成；
     * 关着的和失败的留空，下次打开开关或再次启动时补做。
     */
    fun seedLegacy(dayStamped: Boolean, enabledNow: Set<String>, failed: Set<String>): Set<String> {
        if (!dayStamped) return emptySet()
        return enabledNow.filter { it in IDS && it !in failed }.toSet()
    }
}
