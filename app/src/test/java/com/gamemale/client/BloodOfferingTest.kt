package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BloodOfferingTest {

    private val url = "https://www.gamemale.com/home.php?mod=spacecp&ac=credit&op=exchange"

    @Test
    fun quoteUsesThirtyFourPointFiveRate() {
        assertEquals(25, BloodOffering.quote(883, url).points)
        assertEquals(1, BloodOffering.quote(35, url).points)
        assertEquals(2, BloodOffering.quote(69, url).points)
    }

    @Test
    fun quoteFallsBackToThirtyFourForOnePoint() {
        assertEquals(29, BloodOffering.quote(1001, url).points)
        assertEquals(1, BloodOffering.quote(34, url).points)
        assertEquals(0, BloodOffering.quote(33, url).points)
        assertEquals(1, BloodOffering.quote(33, url).neededForOne)
    }

    @Test
    fun messageShowsShortfallWhenNoPointAvailable() {
        val q = BloodOffering.quote(30, url)
        val msg = BloodOffering.message(q)
        assertEquals(
            "当前剩余血液 30 滴，还差 4 滴即可兑换 1 积分（血液满 34 滴可兑换 1 积分）。",
            msg.text
        )
        assertNull(msg.actionText)
    }

    @Test
    fun messageAddsExchangeLinkWhenPointAvailable() {
        val q = BloodOffering.quote(883, url)
        val msg = BloodOffering.message(q)
        assertEquals("当前剩余血液 883 滴，可兑换 25 积分。", msg.text)
        assertEquals("点击前往原站兑换", msg.actionText)
        assertEquals(url, msg.actionUrl)
    }

    @Test
    fun parseBloodReadsCreditPageAmount() {
        val html = """
            <ul class="creditl mtm bbda cl">
              <li><em> 旅程: </em>339 里</li>
              <li><em> 金币: </em>2203 枚</li>
              <li><em> 血液: </em>883 滴</li>
              <li><em> 追随: </em>188 人</li>
            </ul>
        """.trimIndent()
        assertEquals(883, BloodOffering.parseBlood(html))
    }

    @Test
    fun parseBloodSkipsAwardLine() {
        val html = """
            <div>积分奖励：10 血液</div>
            <ul class="creditl"><li><em> 血液: </em>34 滴</li></ul>
        """.trimIndent()
        assertEquals(34, BloodOffering.parseBlood(html))
    }

    @Test
    fun parseBloodReturnsNullWhenMissing() {
        val html = "<div>积分 455</div><div>没有余额信息</div>"
        assertNull(BloodOffering.parseBlood(html))
    }
}
