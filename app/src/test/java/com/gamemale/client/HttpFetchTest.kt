package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Test

class HttpFetchTest {

    @Test
    fun cookieAppendsDesktopTemplateWhenMissing() {
        assertEquals(
            "a=1; b=2; mobile=no",
            mergeDesktopCookie("a=1; b=2")
        )
    }

    @Test
    fun cookieKeepsExistingTemplateChoice() {
        assertEquals(
            "a=1; mobile=no",
            mergeDesktopCookie("a=1; mobile=no")
        )
        assertEquals(
            "a=1; mobile=yes",
            mergeDesktopCookie("a=1; mobile=yes")
        )
    }

    @Test
    fun cookieHandlesEmptyAndTrailingSemicolon() {
        assertEquals("mobile=no", mergeDesktopCookie(null))
        assertEquals("mobile=no", mergeDesktopCookie(""))
        assertEquals("a=1; mobile=no", mergeDesktopCookie("a=1;"))
    }

    @Test
    fun desktopFetchUrlRewritesMobileListAndFillsMissingFlag() {
        assertEquals(
            "https://www.gamemale.com/forum.php?mod=forumdisplay&fid=60&mobile=no",
            desktopFetchUrl("https://www.gamemale.com/forum.php?mod=forumdisplay&fid=60&mobile=yes")
        )
        assertEquals(
            "https://www.gamemale.com/thread-154068-1-1.html?mobile=no",
            desktopFetchUrl("https://www.gamemale.com/thread-154068-1-1.html")
        )
        assertEquals(
            "https://www.gamemale.com/thread-154068-2-1.html?mobile=no",
            desktopFetchUrl("https://www.gamemale.com/thread-154068-2-1.html?mobile=no")
        )
    }
}
