package com.gamemale.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowStoreMatchTest {
    @Test
    fun tagFollowMatchesSameFidAndTypeDespiteQueryNoise() {
        val stored = "https://www.gamemale.com/forum.php?mod=forumdisplay&fid=150&filter=typeid&typeid=831"
        val later = "https://www.gamemale.com/forum.php?mod=forumdisplay&fid=150&filter=typeid&typeid=831&mobile=yes"
        assertTrue(FollowStore.sameTarget(stored, later))
        assertTrue(FollowStore.hits(setOf(stored), later))
    }

    @Test
    fun tagFollowDoesNotMatchWholeBoard() {
        val tag = "https://www.gamemale.com/forum.php?mod=forumdisplay&fid=150&typeid=831"
        val board = Site.boardListUrl(tag)
        assertFalse(FollowStore.sameTarget(tag, board))
    }

    @Test
    fun boardFollowMatchesFidWithoutType() {
        val stored = "https://www.gamemale.com/forum.php?mod=forumdisplay&fid=150&filter=dateline&orderby=dateline"
        val later = "https://www.gamemale.com/forum-150-1.html"
        assertTrue(FollowStore.sameTarget(stored, later))
    }
}
