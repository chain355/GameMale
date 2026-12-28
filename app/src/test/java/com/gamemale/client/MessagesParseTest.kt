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
        assertTrue(data.entries[0].ignoreUrl.contains("op=ignore"))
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
        assertTrue(d.items[0].own)
        assertEquals("北苍霜月", d.items[1].sender)
        assertEquals("621588", d.items[1].senderUid)
        assertFalse(d.items[1].own)
    }

    @Test fun pendingFriendRequestIsUnreadAndExposesApproveUrl() {
        val html = """
            <html><body>
            <dl class="cl" id="notice_5654605" notice="5654605">
              <dd class="m avt mbn"><a href="https://www.gamemale.com/space-uid-740299.html"><img src="https://www.gamemale.com/uc_server/avatar.php?uid=740299&amp;size=small" /></a></dd>
              <dt><span class="xg1 xw0">3 分钟前</span></dt>
              <dd class="ntc_body"><a class="xi2" href="https://www.gamemale.com/space-uid-740299.html">orz12</a> 请求加您为好友，附言：板蓝根 <a class="xw1" href="home.php?mod=spacecp&amp;ac=friend&amp;op=add&amp;uid=740299&amp;from=notice">批准申请</a></dd>
            </dl>
            </body></html>
        """.trimIndent()
        val data = Messages.parseList(html, "https://www.gamemale.com/home.php?mod=space&do=notice&view=interactive&type=friend")
        assertEquals(1, data.entries.size)
        val e = data.entries[0]
        assertTrue(e.unread)
        assertTrue(e.approveUrl.contains("ac=friend"))
        assertEquals("740299", e.senderUid)
        assertFalse(e.spans.joinToString("") { it.text }.contains("批准申请"))
    }

    @Test fun approvedFriendRequestIsMarkedApprovedAndRead() {
        val html = """
            <html><body>
            <dl class="cl" id="notice_5654605" notice="5654605">
              <dd class="ntc_body"><a class="xi2" href="https://www.gamemale.com/space-uid-740299.html">orz12</a> 请求加您为好友，已批准 <a class="disabled" href="home.php?mod=spacecp&amp;ac=friend&amp;op=add&amp;uid=740299&amp;from=notice">批准申请</a></dd>
            </dl>
            </body></html>
        """.trimIndent()
        val data = Messages.parseList(html, "https://www.gamemale.com/home.php?mod=space&do=notice&view=interactive&type=friend")
        assertEquals(1, data.entries.size)
        val e = data.entries[0]
        assertTrue(e.approved)
        assertFalse(e.unread)
    }

    @Test fun parseMetaReadsParenthesesCountsAndTitle() {
        val html = """
            <html><head><title>【新消息】chain355-GameMale</title></head><body>
            <div class="appl"><ul>
              <li><a href="home.php?mod=space&amp;do=pm">消息(2)</a></li>
              <li><a href="home.php?mod=space&amp;do=notice&amp;view=interactive">坛友互动</a></li>
              <li><a href="home.php?mod=space&amp;do=notice&amp;view=mypost">我的帖子</a></li>
            </ul></div>
            <div class="tabs">
              <a href="home.php?mod=space&amp;do=notice&amp;view=interactive&amp;type=poke">打招呼</a>
              <a href="home.php?mod=space&amp;do=notice&amp;view=interactive&amp;type=friend">好友(1)</a>
            </div></body></html>
        """.trimIndent()
        val meta = Messages.parseMeta(html)
        assertTrue(meta.hasNewTitle)
        assertTrue(meta.navFound)
        assertEquals(2, meta.categoryCounts[Messages.CATEGORY_PM])
        assertEquals(1, meta.categoryCounts[Messages.CATEGORY_INTERACTIVE])
        assertEquals(1, meta.leafCounts[Messages.leafIndex(Messages.CATEGORY_INTERACTIVE, 1)])
    }

    @Test fun parsePokeReplyFormAndBuildBody() {
        val html = """
            <root><![CDATA[
            <form method="post" action="home.php?mod=spacecp&amp;ac=poke&amp;op=send" id="pokeform">
              <input type="hidden" name="formhash" value="abc123" />
              <input type="hidden" name="pokeuids[]" value="698389" />
              <input type="radio" name="pokeid" value="1" /><label>握个手</label>
              <input type="radio" name="pokeid" value="2" checked /><label>拍拍肩膀</label>
              <input type="text" name="note" value="" />
              <button type="submit" name="pokesubmit" value="true">发送</button>
            </form>
            ]]></root>
        """.trimIndent()
        val form = Messages.parseActionForm(html, "https://www.gamemale.com/home.php?mod=spacecp&ac=poke&op=reply&uid=698389&from=notice")
        assertTrue(form != null)
        assertEquals("abc123", form!!.hidden.firstOrNull { it.first == "formhash" }?.second)
        assertTrue(form.choices.any { it.label == "拍拍肩膀" && it.selected })
        assertEquals("pokesubmit", form.submitName)
        val body = Messages.buildActionBody(form, mapOf("pokeid" to "1"), mapOf("note" to "你好"))
        assertTrue(body.contains("formhash=abc123"))
        assertTrue(body.contains("pokeid=1"))
        assertTrue(body.contains("note="))
        assertTrue(body.contains("pokesubmit=true"))
    }

    @Test fun parseFriendApproveForm() {
        val html = """
            <form method="post" action="home.php?mod=spacecp&amp;ac=friend&amp;op=add&amp;uid=740299">
              <input type="hidden" name="formhash" value="ff00" />
              <input type="hidden" name="uid" value="740299" />
              <input type="hidden" name="from" value="notice" />
              <button type="submit" name="friendsubmit" value="true">批准申请</button>
            </form>
        """.trimIndent()
        val form = Messages.parseActionForm(html, "https://www.gamemale.com/home.php?mod=spacecp&ac=friend&op=add&uid=740299&from=notice")
        assertTrue(form != null)
        val body = Messages.buildActionBody(form!!, emptyMap(), emptyMap())
        assertTrue(body.contains("formhash=ff00"))
        assertTrue(body.contains("uid=740299"))
        assertTrue(body.contains("friendsubmit=true"))
    }

    @Test fun rejectsShortOrErrorMessagePageButAcceptsMessageShell() {
        assertFalse(Messages.looksLikeMessageList("<html><body>ERR_CONNECTION_ABORTED</body></html>"))
        val errorPage = "<html><body>" + "x".repeat(12000) + "</body></html>"
        assertFalse(Messages.looksLikeMessageList(errorPage))
        val valid = "<html><body><a href=\"home.php?mod=space&do=pm\">消息</a>" +
            "<div class=\"appl\"></div>" + "x".repeat(9000) + "</body></html>"
        assertTrue(Messages.looksLikeMessageList(valid))
    }
    @Test fun detectsAlreadyApprovedFriendRequest() {
        assertTrue(Messages.actionAlreadyDone("friend_add", "<root><![CDATA[<div>您已经批准过该好友申请</div>]]></root>"))
        assertTrue(Messages.actionAlreadyDone("friend_add", "<html><body>对方已经是您的好友</body></html>"))
        assertTrue(Messages.actionAlreadyDone("friend_add", "<html><body>你们已经是朋友了</body></html>"))
        assertTrue(Messages.actionAlreadyDone("friend_add", "<html><body>该申请已处理过</body></html>"))
        assertFalse(Messages.actionAlreadyDone("friend_add", "<root><![CDATA[<form><button>批准申请</button></form>]]></root>"))
        assertFalse(Messages.actionAlreadyDone("poke_reply", "<div>已经批准</div>"))
        assertTrue(Messages.actionHardFailed("<div id=\"messagetext\">抱歉，您没有权限批准该申请</div>"))
        assertFalse(Messages.actionHardFailed("<div id=\"messagetext\">你们已经是好友了</div>"))
    }

}
