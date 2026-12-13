package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyScheduleTest {

    @Test
    fun pendingSkipsTasksAlreadyDone() {
        val enabled = setOf("sign", "award", "exchange")
        val done = setOf("sign", "award")
        assertEquals(listOf("exchange"), DailySchedule.pending(enabled, done))
    }

    @Test
    fun pendingIgnoresTasksLeftOff() {
        val enabled = setOf("sign")
        assertEquals(listOf("sign"), DailySchedule.pending(enabled, emptySet()))
    }

    @Test
    fun seedLegacyKeepsOnlyEnabledSuccesses() {
        val enabled = setOf("sign", "award", "space")
        val failed = setOf("space")
        assertEquals(setOf("sign", "award"), DailySchedule.seedLegacy(true, enabled, failed))
    }

    @Test
    fun seedLegacyLeavesRoomForSwitchesTurnedOnLater() {
        val enabled = setOf("sign")
        assertEquals(setOf("sign"), DailySchedule.seedLegacy(true, enabled, emptySet()))
        assertEquals(listOf("exchange"), DailySchedule.pending(setOf("sign", "exchange"), setOf("sign")))
    }

    @Test
    fun seedLegacyIsEmptyBeforeTheOldDayStamp() {
        assertEquals(emptySet<String>(), DailySchedule.seedLegacy(false, setOf("sign"), emptySet()))
    }
}
