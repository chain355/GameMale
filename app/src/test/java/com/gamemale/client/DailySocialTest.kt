package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySocialTest {

    @Test
    fun spaceReachedNeedsLoginAndTheTargetUid() {
        val uid = "730713"
        val html = """<a href="space-uid-730713.html">空间</a><a href="member.php?mod=logging&action=logout">退出</a>"""
        assertTrue(DailySocial.spaceReached(html, uid))
        assertFalse(DailySocial.spaceReached(html.replace("action=logout", "action=login"), uid))
        assertFalse(DailySocial.spaceReached(html.replace("730713", "1"), uid))
        assertFalse(DailySocial.spaceReached(null, uid))
        assertEquals(
            "https://www.gamemale.com/space-uid-730713.html",
            DailySocial.spaceUrl(uid)
        )
    }

    @Test
    fun pokeFormParsesActionFieldsAndCheckedIcon() {
        // 结构取自源站打招呼弹窗（inajax 回包，CDATA 包裹）
        val html = """<?xml version="1.0" encoding="utf-8"?>
            <root><![CDATA[
            <form method="post" id="pokeform_730713" action="home.php?mod=spacecp&amp;ac=poke&amp;op=send&amp;uid=730713">
            <input type="hidden" name="referer" value="https://www.gamemale.com/">
            <input type="hidden" name="pokesubmit" value="true" />
            <input type="hidden" name="formhash" value="8a128b7c" />
            <input type="hidden" name="handlekey" value="propokehk_730713" />
            <input type="radio" name="iconid" value="0" />
            <input type="radio" name="iconid" value="3" checked="checked" />
            <input type="text" name="note" value="" />
            </form>
            <script>function succeedhandle_propokehk_730713(url, msg, values) {}</script>
            ]]></root>""".trimIndent()
        val form = DailySocial.pokeForm(html)
        assertEquals(
            "https://www.gamemale.com/home.php?mod=spacecp&ac=poke&op=send&uid=730713",
            form?.action
        )
        assertEquals("8a128b7c", form?.get("formhash"))
        assertEquals("true", form?.get("pokesubmit"))
        assertEquals("3", form?.get("iconid"))
        // 表单页里只有 succeedhandle 的函数定义，不能当成已发送成功
        assertFalse(DailySocial.pokeSucceeded(html))
    }

    @Test
    fun pokeSucceededNeedsSuccessCallback() {
        val ok = """<root><![CDATA[<script>succeedhandle_propokehk_730713('', '打招呼成功', {});</script>]]></root>"""
        val bad = """<root><![CDATA[<script>errorhandle_propokehk_730713('操作失败');</script>]]></root>"""
        assertTrue(DailySocial.pokeSucceeded(ok))
        assertFalse(DailySocial.pokeSucceeded(bad))
        assertFalse(DailySocial.pokeSucceeded(null))
        assertFalse(DailySocial.pokeSucceeded(""))
    }

    @Test
    fun blogLinksReadsListItems() {
        // 结构取自源站日志列表（catid=14），每篇一个 dl.bbda
        val html = """
            <dl class="bbda"><dt class="xs2"><a href="https://www.gamemale.com/blog-699473-157322.html" target="_blank">水</a></dt></dl>
            <dl class="bbda"><dt class="xs2"><a href="https://www.gamemale.com/blog-640681-157321.html" target="_blank">测试</a></dt></dl>
            <dl class="bbda"><dt class="xs2"><a href="https://www.gamemale.com/blog-699473-157322.html" target="_blank">水</a></dt></dl>
        """.trimIndent()
        assertEquals(
            listOf(
                "https://www.gamemale.com/blog-699473-157322.html",
                "https://www.gamemale.com/blog-640681-157321.html"
            ),
            DailySocial.blogLinks(html)
        )
        assertTrue(DailySocial.blogLinks(null).isEmpty())
    }

    @Test
    fun clickUrlTakesFirstStanceLink() {
        // 结构取自源站日志详情，#click_div 第一个就是要点的表态
        val html = """
            <div id="click_div"><table class="atd"><tr><td>
            <a href="home.php?mod=spacecp&amp;ac=click&amp;op=add&amp;clickid=1&amp;idtype=blogid&amp;id=157322&amp;hash=7828f32e" id="click_blogid_157322_1">震惊</a>
            </td><td>
            <a href="home.php?mod=spacecp&amp;ac=click&amp;op=add&amp;clickid=2&amp;idtype=blogid&amp;id=157322&amp;hash=7828f32e">感谢</a>
            </td></tr></table></div>
        """.trimIndent()
        assertEquals(
            "https://www.gamemale.com/home.php?mod=spacecp&ac=click&op=add&clickid=1&idtype=blogid&id=157322&hash=7828f32e",
            DailySocial.clickUrl(html, "https://www.gamemale.com/blog-699473-157322.html")
        )
        assertNull(DailySocial.clickUrl("<div id=\"blog_article\">正文</div>", SITE))
    }

    @Test
    fun stanceResultClassifies() {
        assertEquals(
            DailySocial.StanceResult.Success,
            DailySocial.stanceResult("""<div class="nfl"><p class="alert_info">表态成功</p></div>""")
        )
        assertEquals(
            DailySocial.StanceResult.Already,
            DailySocial.stanceResult("""<div id="messagetext"><p>您已经表过态了</p></div>""")
        )
        assertEquals(
            DailySocial.StanceResult.Failed,
            DailySocial.stanceResult("""<div id="messagetext"><p>请先登录</p></div>""")
        )
        assertEquals(
            DailySocial.StanceResult.Unknown,
            DailySocial.stanceResult("""<div id="messagetext"><p>其它提示</p></div>""")
        )
        assertEquals(DailySocial.StanceResult.Unknown, DailySocial.stanceResult(null))
    }
}
