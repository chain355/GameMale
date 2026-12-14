package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteParseTest {
    private fun load(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.readBytes().toString(Charsets.UTF_8)

    @Test
    fun forumIndexParses() {
        val forums = Site.parseForums(load("index.html"))
        println("forums=${forums.size} first=${forums.firstOrNull()}")
        assertTrue(forums.size > 0)
        assertTrue(forums.first().name.isNotBlank())
        assertTrue(forums.first().url.startsWith("https://"))
    }

    @Test
    fun threadListParses() {
        val page = Site.parseForumPage(load("forum.html"))
        println("title=${page.title} cats=${page.cats.size} threads=${page.threads.size} pages=${page.pageCount}")
        page.threads.take(3).forEach { println(it) }
        assertTrue(page.threads.size > 3)
        assertTrue(page.cats.size > 1)
        assertTrue(page.threads.any { it.tid.isNotEmpty() })
    }

    @Test
    fun mobileListParsesAvatarAndKeepsDesktopThreadLink() {
        val html = """
            <header class="header"><h1>和谐动漫</h1></header>
            <div class="threadlist"><ul><li>
            <a class="forumDisplayImgList" href="forum.php?mod=viewthread&tid=200154&mobile=2">
            <div class="threadListTit">
            <div class="h_avatar"><img src="https://www.gamemale.com/uc_server/avatar.php?uid=610657&size=small"></div>
            <h4><div class="count y"><span class="views icon">115</span><span class="replies icon">10</span></div>cdcai</h4>
            <p>发布于 1 小时前</p>
            </div>
            <h3 class="threadSubject"><span>【自购】合集</span></h3>
            </a></li></ul>
            <div class="pg"><strong>1</strong>
            <a href="forum.php?mod=forumdisplay&fid=150&typeid=831&mobile=yes&page=2">2</a>
            <a href="forum.php?mod=forumdisplay&fid=150&typeid=831&mobile=yes&page=343" class="last">... 343</a>
            <span title="共 343 页"> / 343 页</span>
            <a href="forum.php?mod=forumdisplay&fid=150&typeid=831&mobile=yes&page=2" class="nxt">下一页</a>
            </div></div>
        """.trimIndent()
        val page = Site.parseForumPage(html)
        assertEquals("和谐动漫", page.title)
        assertTrue(page.cats.isEmpty())
        assertEquals(1, page.threads.size)
        val t = page.threads[0]
        assertEquals("200154", t.tid)
        assertEquals("cdcai", t.author)
        assertEquals("1 小时前", t.date)
        assertEquals("10", t.replies)
        assertEquals("115", t.views)
        assertNull(t.typeName)
        assertTrue(t.avatar.contains("avatar.php?uid=610657"))
        assertEquals("https://www.gamemale.com/thread-200154-1-1.html", t.url)
        assertEquals(343, page.pageCount)
        assertEquals(1, page.pageNo)
        val p1 = page.pages.first { it.first == 1 }.second
        val p20 = page.pages.first { it.first == 20 }.second
        assertTrue(p1.contains("mobile=yes"))
        assertTrue(p1.contains("page=1"))
        assertTrue(!p1.contains("page=2"))
        assertTrue(p20.contains("page=20"))
        assertTrue(p20.contains("mobile=yes"))
    }

    @Test
    fun webViewMobilePagerUsesPageSelect() {
        val html = """
            <div class="threadlist"><ul><li>
            <a href="forum.php?mod=viewthread&tid=9&mobile=2">
            <div class="threadListTit"><h4>某人</h4><p>发布于 刚刚</p></div>
            <h3 class="threadSubject"><span>标题</span></h3>
            </a></li></ul></div>
            <div class="page">
            <a href="javascript:;" class="grey">上一页</a>
            <select id="dumppage">
            <option value="1" selected>第1页</option>
            <option value="2">第2页</option>
            <option value="287">第287页</option>
            </select>
            <a href="https://www.gamemale.com/forum.php?mod=forumdisplay&amp;fid=150&amp;mobile=yes&amp;page=2">下一页</a>
            </div>
        """.trimIndent()
        val page = Site.parseForumPage(html)
        assertEquals(1, page.pageNo)
        assertEquals(287, page.pageCount)
        val p2 = page.pages.first { it.first == 2 }.second
        val p40 = page.pages.first { it.first == 40 }.second
        assertTrue(p2.contains("page=2"))
        assertTrue(p2.contains("mobile=yes"))
        assertTrue(p40.contains("page=40"))
        assertTrue(p40.contains("mobile=yes"))
    }

    @Test
    fun threadDetailParses() {
        val page = Site.parseThread(load("thread.html"))
        println("subject=${page.subject} posts=${page.posts.size} pages=${page.pageCount}")
        val op = page.posts.first()
        println("op author=${op.author} floor=${op.floor} blocks=${op.blocks.size} att=${op.attachments.size} rating=${op.rating}")
        assertTrue(page.posts.isNotEmpty())
        assertTrue(op.author.isNotBlank())
        assertTrue(op.blocks.isNotEmpty())
        assertTrue(op.attachments.isNotEmpty())
        assertTrue(page.pageCount >= 1)
    }

    @Test
    fun threadReadPermissionNoticeParses() {
        val html = """
            <html class="Height_auto"><head>
            <title>提示信息-GameMale</title>
            <link href="https://www.gamemale.com/thread-200232-1-1.html" rel="canonical">
            </head><body>
            <div id="um">
              <div class="u-info-group"><a id="g_upmine">用户组: <font color="#666666">Lvl. 2</font></a></div>
            </div>
            <div id="ct" class="wp cl w">
              <div class="nfl"><div class="f_c altw">
                <div id="messagetext" class="alert_error">
                  <p>抱歉，本帖要求阅读权限高于 15 才能浏览</p>
                  <script type="text/javascript">
                    document.write('<p class="alert_btnleft"><a href="javascript:history.back()">[ 点击这里返回上一页 ]</a></p>');
                  </script>
                  <p class="alert_btnleft"><a href="javascript:history.back()">[ 点击这里返回上一页 ]</a></p>
                </div>
              </div></div>
            </div>
            </body></html>
        """.trimIndent()
        val page = Site.parseThread(html)
        assertTrue(page.posts.isEmpty())
        assertEquals("", page.subject)
        assertTrue(!HistoryTitle.usable("提示信息-GameMale"))
        val notice = Site.parseThreadNotice(html)
        assertEquals("抱歉，本帖要求阅读权限高于 15 才能浏览", notice?.message)
        assertEquals(15, notice?.requiredPerm)
        assertEquals("Lvl. 2", notice?.userGroup)
        assertTrue(notice?.isReadPerm == true)
    }

    @Test
    fun loginIdentityParsesOnDesktopAndMobilePages() {
        val desktop = load("forum.html")
        assertEquals("726626", Site.parseLoginUid(desktop))
        assertEquals("chain355", Site.parseLoginName(desktop))
        assertTrue(Site.parseLoginAvatar(desktop)?.contains("uid=726626") == true)

        // 手机版列表里夹着其他楼主的头像和 uid，不能把楼主当成当前登录账号
        val mobile = """
            <html><head><script>var STYLEID = '2', discuz_uid = '726626';</script></head>
            <body>
            <div class="threadlist"><ul><li>
              <a href="forum.php?mod=viewthread&tid=200154&mobile=2">
                <div class="threadListTit">
                  <div class="h_avatar"><img src="https://www.gamemale.com/uc_server/avatar.php?uid=610657&size=small"></div>
                  <h4>cdcai</h4>
                </div>
                <h3 class="threadSubject"><span>帖子标题</span></h3>
              </a>
            </li></ul></div>
            <div class="footer">
              <a href="home.php?mod=space&uid=726626&do=profile&mycenter=1">chain355</a> |
              <a href="member.php?mod=logging&action=logout&formhash=abcd">退出</a>
            </div>
            </body></html>
        """.trimIndent()
        assertEquals("726626", Site.parseLoginUid(mobile))
        assertEquals("chain355", Site.parseLoginName(mobile))
        assertEquals("https://www.gamemale.com/uc_server/avatar.php?uid=726626&size=middle", Site.parseLoginAvatar(mobile))

        // 校验账号 UID 与 auth Cookie 提取
        assertTrue(Accounts.isValidUid("726626"))
        assertTrue(!Accounts.isValidUid("1797134134480"))
        assertTrue(!Accounts.isValidUid("0"))
        assertEquals("token%2B1", Accounts.authToken("a=1; TVj0_2132_auth=token%2B1; mobile=no"))
        assertNull(Accounts.authToken("TVj0_2132_auth=deleted; mobile=no"))
    }

    @Test
    fun voteAjaxNoticeWithoutHandleKey() {
        val raw = """
            <?xml version="1.0" encoding="utf-8"?>
            <root><![CDATA[<script type="text/javascript" reload="1">if(typeof succeedhandle_=='function') {succeedhandle_('forum.php?mod=viewthread&tid=89023', '投票成功', {});}</script>]]></root>
        """.trimIndent()
        assertEquals("投票成功", Site.ajaxNotice(raw))
        val escaped = raw.replace("'", "&#39;")
        assertEquals("投票成功", Site.ajaxNotice(escaped))
        assertEquals(
            "回复发布成功",
            Site.ajaxNotice("succeedhandle_fastpost('forum.php?mod=viewthread&tid=1', '回复发布成功');")
        )
        assertEquals(
            "您已经投过票，谢谢您的参与",
            Site.ajaxNotice("if(typeof errorhandle_=='function') {errorhandle_('您已经投过票，谢谢您的参与', {});}")
        )
        val jump = """
            <root><![CDATA[<script type="text/javascript" reload="1">window.location.href='forum.php?mod=viewthread&tid=201012';</script>]]></root>
        """.trimIndent()
        assertEquals("已跳回帖子", Site.ajaxNotice(jump))
        val voteUrl = "https://www.gamemale.com/forum.php?mod=misc&action=votepoll&tid=161215&inajax=1"
        assertTrue(Site.isAjaxPayload(jump, voteUrl))
        assertTrue(Site.isAjaxPayload(jump.replace("'", "&#39;"), voteUrl))
        assertTrue(Site.isAjaxPayload(raw, voteUrl))
        assertFalse(Site.isAjaxPayload(jump, "https://www.gamemale.com/thread-161215-1-1.html"))
        val shell = "<html><head><style id=\"xml-viewer-style\"></style></head><body></body></html>"
        assertFalse(Site.isAjaxPayload(shell, voteUrl))
        val thread = "<div id=\"postlist\"></div><script>window.location.href='forum.php?mod=viewthread&tid=1';</script>"
        assertFalse(Site.isAjaxPayload(thread, voteUrl))
    }

    @Test
    fun pollBeforeVoteIsSingleChoiceWithoutResults() {
        val html = """
            <div id="postlist"><table class="plhin" id="pid1"><tr><td class="plc">
            <div class="pi"><div class="authi"><a class="xi2">griefseed</a><em>发表于 2026-11-30</em><strong>楼主</strong></div></div>
            <table><tr><td class="t_f">正文</td></tr></table>
            <form id="poll" method="post" action="forum.php?mod=misc&amp;action=votepoll&amp;fid=60&amp;tid=200682&amp;pollsubmit=yes&amp;quickforward=yes">
            <input type="hidden" name="formhash" value="abc123" />
            <div class="pinf"><strong>单选投票</strong> , 投票后结果可见, 共有 173 人参与投票</div>
            <div class="pcht"><table>
            <tr class="ptl">
            <td class="pslt"><input class="pr" type="radio" id="option_1" name="pollanswers[]" value="42523" /></td>
            <td class="pvt"><label for="option_1">1. &nbsp;不会，这种一看就是骗子！</label></td>
            <td class="pvts"></td>
            </tr>
            <tr class="ptl">
            <td class="pslt"><input class="pr" type="radio" id="option_2" name="pollanswers[]" value="42524" /></td>
            <td class="pvt"><label for="option_2">2. &nbsp;会吧</label></td>
            <td class="pvts"></td>
            </tr>
            <tr><td class="selector">&nbsp;</td><td colspan="2">
            <button class="pn" type="submit" disabled="disabled" name="pollsubmit" id="pollsubmit" value="true"><span>提交</span></button>
            </td></tr>
            </table></div></form>
            </td></tr></table></div>
        """.trimIndent()
        val poll = Site.parseThread(html).poll
        assertTrue(poll != null)
        poll!!
        assertEquals(false, poll.multiple)
        assertEquals(1, poll.maxChoices)
        assertEquals(173, poll.voters)
        assertTrue(poll.canVote)
        assertEquals("abc123", poll.formhash)
        assertTrue(poll.action.contains("action=votepoll"))
        assertTrue(poll.action.contains("tid=200682"))
        assertTrue(poll.summary.contains("投票后结果可见"))
        assertEquals(2, poll.options.size)
        assertEquals("42523", poll.options[0].id)
        assertEquals("1. 不会，这种一看就是骗子！", poll.options[0].text)
        assertNull(poll.options[0].percent)
        assertEquals("", poll.note)
    }

    @Test
    fun pollAfterVoteShowsBarsAndClosedNote() {
        val html = """
            <form id="poll" action="forum.php?mod=misc&amp;action=votepoll&amp;fid=1&amp;tid=2&amp;pollsubmit=yes">
            <input type="hidden" name="formhash" value="deadbeef" />
            <div class="pinf"><strong>多选投票</strong>: ( 最多可选 2 项 ), 共有 10 人参与投票</div>
            <p class="ptmr"><strong>投票已经结束</strong></p>
            <div class="pcht"><table>
            <tr><td class="pvt"><label>1. &nbsp;甲</label></td><td class="pvts"></td></tr>
            <tr><td><div class="pbg"><div class="pbr" style="width: 70%; background-color:#E92725"></div></div></td>
            <td>70% <em style="color:#E92725">(7)</em></td></tr>
            <tr><td class="pvt"><label>2. &nbsp;乙</label></td><td class="pvts"></td></tr>
            <tr><td><div class="pbg"><div class="pbr" style="width: 30%; background-color:#F4840C"></div></div></td>
            <td>30% <em style="color:#F4840C">(3)</em></td></tr>
            <tr><td colspan="2">您已经投过票，谢谢您的参与</td></tr>
            </table></div></form>
        """.trimIndent()
        val poll = Site.parsePoll(html)
        assertTrue(poll != null)
        poll!!
        assertEquals(true, poll.multiple)
        assertEquals(2, poll.maxChoices)
        assertEquals(10, poll.voters)
        assertEquals(false, poll.canVote)
        assertTrue(poll.timer.contains("投票已经结束"))
        assertTrue(poll.note.contains("已经投过票"))
        assertEquals(2, poll.options.size)
        assertEquals("1. 甲", poll.options[0].text)
        assertEquals(70.0, poll.options[0].percent!!.toDouble(), 0.01)
        assertEquals(7, poll.options[0].votes)
        assertEquals("#E92725", poll.options[0].color)
        assertEquals(30.0, poll.options[1].percent!!.toDouble(), 0.01)
        assertEquals(3, poll.options[1].votes)
    }

    @Test
    fun imagePollKeepsPictureAndPercent() {
        val html = """
            <form id="poll" action="forum.php?mod=misc&amp;action=votepoll&amp;tid=9&amp;pollsubmit=yes">
            <input type="hidden" name="formhash" value="ff00aa" />
            <div class="pinf"><strong>单选投票</strong>, 共有 4 人参与投票</div>
            <div class="pcht"><table><tr>
            <td id="polloption_8"><div class="polltd">
            <img src="https://img.gamemale.com/small.jpg" zoomfile="https://img.gamemale.com/big.jpg" />
            <p class="mtn"><label><input class="pr" type="radio" name="pollanswers[]" value="8" /></label>角色甲</p>
            <div class="imgf"><span class="jdt" style="width: 25%; background-color:#0099CC">&nbsp;</span>
            <p class="imgfc"><span class="z">1票</span><span class="y">25% </span></p></div>
            </div></td>
            </tr>
            <tr><td><button id="pollsubmit" name="pollsubmit">提交</button></td></tr>
            </table></div></form>
        """.trimIndent()
        val poll = Site.parsePoll(html)
        assertTrue(poll != null)
        poll!!
        assertEquals(true, poll.canVote)
        assertEquals(1, poll.options.size)
        assertEquals("8", poll.options[0].id)
        assertEquals("角色甲", poll.options[0].text)
        assertEquals("https://img.gamemale.com/big.jpg", poll.options[0].image)
        assertEquals("https://img.gamemale.com/small.jpg", poll.options[0].thumb)
        assertEquals(25.0, poll.options[0].percent!!.toDouble(), 0.01)
        assertEquals(1, poll.options[0].votes)
    }
}
