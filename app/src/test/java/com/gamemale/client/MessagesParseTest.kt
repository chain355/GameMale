package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessagesParseTest {
    @Test fun parsePokePageWithDuplicateDlId() {
        val html = """
            <html><body>
            <script>var discuz_uid = '726626';</script>
            <div class="xld xlda"><div class="nts">
              <dl class="cl " id="pokeQuery_698389" notice="3227485" id="notice_3227485">
                <dd class="m avt mbn"><a href="https://www.gamemale.com/space-uid-698389.html"><img src="https://www.gamemale.com/uc_server/avatar.php?uid=698389&size=small" /></a></dd>
                <dt><a class="d b" href="home.php?mod=spacecp&amp;ac=common&amp;op=ignore&amp;authorid=698389&amp;type=poke">屏蔽</a><span class="xg1 xw0">2025-8-7 21:42</span></dt>
                <dd class="ntc_body"><a href="https://www.gamemale.com/space-uid-698389.html" class="xi2">毛茸茸兽兽</a>: <span class="xw0"><img alt="ppjb" src="static/image/poke/ppjb.gif" /> 拍拍肩膀, 说:是至少两张资源相关的预览图&nbsp;</span><a href="home.php?mod=spacecp&ac=poke&op=reply&uid=698389" class="xw1">回打招呼</a><span class="pipe">|</span><a href="home.php?mod=spacecp&ac=poke&op=ignore&uid=698389">忽略</a></dd>
              </dl>
              <dl class="cl " id="pokeQuery_690025" notice="789974" id="notice_789974">
                <dd class="m avt mbn"><a href="https://www.gamemale.com/space-uid-690025.html"><img src="https://www.gamemale.com/uc_server/avatar.php?uid=690025&size=small" /></a></dd>
                <dt><span class="xg1 xw0">2024-1-21 14:15</span></dt>
                <dd class="ntc_body"><a href="https://www.gamemale.com/space-uid-690025.html" class="xi2">陷身</a>: <span class="xw0"><img alt="wgs" src="static/image/poke/wgs.gif" /> 握个手&nbsp;</span><a href="home.php?mod=spacecp&ac=poke&op=reply&uid=690025" class="xw1">回打招呼</a></dd>
              </dl>
            </div></div></body></html>
        """.trimIndent()
        assertFalse(Messages.isLoginPage(html))
        val data = Messages.parseList(html, "https://www.gamemale.com/home.php?mod=space&do=notice&view=interactive&type=poke")
        assertEquals(2, data.entries.size)
        assertEquals("毛茸茸兽兽", data.entries[0].title)
        assertTrue(data.entries[0].spans.joinToString("") { it.text }.contains("拍拍肩膀"))
        assertEquals("陷身", data.entries[1].title)
        assertTrue(data.entries[1].spans.joinToString("") { it.text }.contains("握个手"))
    }

    @Test fun parsePmDetailKeepsSenderUidForOtherOnly() {
        val html = """
            <html><body>
            <form id="pmform" action="home.php?mod=spacecp&amp;ac=pm&amp;op=send&amp;pmid=1">
              <input name="formhash" value="abc" /><input name="topmuid" value="621588" />
            </form>
            <dl id="pmlist_1"><dd class="ptm"><span class="xi2 xw1">您</span><span class="xg1">11:00</span></dd><dd>hi</dd></dl>
            <dl id="pmlist_2"><dd class="ptm"><a class="xw1" href="https://www.gamemale.com/space-uid-621588.html">北苍霜月</a><span class="xg1">11:01</span></dd><dd>yo</dd></dl>
            </body></html>
        """.trimIndent()
        val d = Messages.parseDetail(html, "621588", "北苍霜月")
        assertEquals(2, d.items.size)
        assertEquals("您", d.items[0].sender)
        assertEquals("", d.items[0].senderUid)
        assertEquals("北苍霜月", d.items[1].sender)
        assertEquals("621588", d.items[1].senderUid)
    }
}
