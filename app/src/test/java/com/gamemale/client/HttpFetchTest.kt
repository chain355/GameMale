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
}
