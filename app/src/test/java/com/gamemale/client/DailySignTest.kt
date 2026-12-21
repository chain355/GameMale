package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySignTest {

    @Test
    fun emptyCdataMeansJustSigned() {
        val body = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\r\n<root><![CDATA[]]></root>"
        assertEquals("", DailySign.payload(body))
        assertTrue(DailySign.succeeded(body))
    }

    @Test
    fun blankBodyStillCountsAsSuccess() {
        assertTrue(DailySign.succeeded(""))
        assertTrue(DailySign.succeeded("   "))
    }

    @Test
    fun alreadySignedTodayCountsAsSuccess() {
        val body = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\r\n<root><![CDATA[今日已签]]></root>"
        assertEquals("今日已签", DailySign.payload(body))
        assertTrue(DailySign.succeeded(body))
    }

    @Test
    fun unsignedPageStarMustNotCountAsSigned() {
        val html = """
            <span class="xg1">今日签到之星：brianjin123488</span>
            <div class="font">您今天还没有签到</div>
            <input type="hidden" name="formhash" value="4d9f6e74" />
        """.trimIndent()
        assertEquals("4d9f6e74", DailySign.formHash(html))
        assertFalse(DailySign.succeeded(html))
    }

    @Test
    fun loginOrErrorPayloadIsFailure() {
        assertFalse(DailySign.succeeded(null))
        assertFalse(DailySign.succeeded("<?xml version=\"1.0\" encoding=\"utf-8\"?><root><![CDATA[请先登录]]></root>"))
        assertFalse(DailySign.succeeded("<html>Just a moment</html>"))
    }

    @Test
    fun missingFormHashReturnsNull() {
        assertNull(DailySign.formHash("<html>no hash</html>"))
        assertNull(DailySign.formHash(null))
    }

    @Test
    fun qiandaoUrlKeepsEmptyFormat() {
        assertEquals(
            "https://www.gamemale.com/plugin.php?id=k_misign:sign&operation=qiandao&formhash=4d9f6e74&format=empty",
            DailySign.qiandaoUrl("4d9f6e74")
        )
    }
}
