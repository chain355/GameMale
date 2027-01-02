package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchParseTest {
    private fun load(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.readBytes().toString(Charsets.UTF_8)

    @Test
    fun forumSearchKeepsThreadsAndPages() {
        val page = Site.parseSearchPage(
            load("search-forum.html"),
            "https://www.gamemale.com/search.php?mod=forum&srchtxt=%E6%B8%B8%E6%88%8F&searchsubmit=yes"
        )
        assertTrue(page.threads.size >= 10)
        assertTrue(page.threads.first().title.contains("游戏") || page.threads.first().title.isNotBlank())
        assertTrue(page.threads.first().tid.all(Char::isDigit))
        assertTrue(page.pageCount >= 2)
        assertEquals("搜索帖子：游戏", page.title)
    }

    @Test
    fun blogSearchReadsBlogLinks() {
        val page = Site.parseSearchPage(
            load("search-blog.html"),
            "https://www.gamemale.com/search.php?mod=blog&srchtxt=%E6%B8%B8%E6%88%8F&searchsubmit=yes"
        )
        assertTrue(page.threads.size >= 10)
        val first = page.threads.first()
        assertTrue(first.tid.startsWith("b"))
        assertTrue(first.url.contains("blog-"))
        assertEquals("日志", first.typeName)
        assertTrue(first.author.isNotBlank())
    }

    @Test
    fun albumSearchReadsCovers() {
        val page = Site.parseSearchPage(
            load("search-album.html"),
            "https://www.gamemale.com/search.php?mod=album&srchtxt=%E6%B8%B8%E6%88%8F&searchsubmit=yes"
        )
        assertTrue(page.threads.size >= 10)
        val first = page.threads.first()
        assertTrue(first.tid.startsWith("a"))
        assertTrue(first.url.contains("do=album"))
        assertEquals("相册", first.typeName)
        assertTrue(first.title.isNotBlank())
    }

    @Test
    fun groupSearchKeepsGroupsAndThreads() {
        val page = Site.parseSearchPage(
            load("search-group.html"),
            "https://www.gamemale.com/search.php?mod=group&srchtxt=%E6%B8%B8%E6%88%8F&searchsubmit=yes"
        )
        assertTrue(page.threads.any { it.tid.startsWith("g") && it.url.contains("group-") })
        assertTrue(page.threads.any { it.tid.all(Char::isDigit) })
        assertTrue(page.threads.none { it.title.contains("论坛规范") })
        val live = Site.parseSearchPage(
            load("search-group-nan.html"),
            "https://www.gamemale.com/search.php?mod=group&srchtxt=%E7%94%B7&searchsubmit=yes"
        )
        val group = live.threads.first { it.tid == "g147" }
        assertTrue(group.thumbs.any { it.contains("group_147_icon.jpg") })
        assertTrue(group.avatar.contains("group_147_icon.jpg"))
    }

    @Test
    fun userSearchReadsBuddyList() {
        val page = Site.parseSearchPage(
            load("search-user.html"),
            "https://www.gamemale.com/search.php?mod=user&srchtxt=chain355&searchsubmit=yes"
        )
        val hit = page.threads.single()
        assertEquals("u726626", hit.tid)
        assertEquals("chain355", hit.title)
        assertEquals("726626", hit.authorUid)
        assertTrue(hit.url.contains("space-uid-726626"))
    }

    @Test
    fun searchKindDefaultsToForum() {
        assertEquals(SearchKind.Forum, SearchKind.fromPref(null))
        assertEquals(SearchKind.Blog, SearchKind.fromPref("blog"))
        assertEquals(SearchKind.User, SearchKind.fromUrl("https://www.gamemale.com/search.php?mod=user&srchtxt=a"))
        assertEquals("游戏", searchQueryOf("https://www.gamemale.com/search.php?mod=forum&srchtxt=%E6%B8%B8%E6%88%8F"))
    }

    @Test
    fun searchFloodPageReportsTenSecondLimit() {
        val issue = Site.searchIssue(load("search-flood.html"))
        assertTrue(issue is Site.SearchIssue.Limited)
        assertEquals(10, (issue as Site.SearchIssue.Limited).seconds)
        assertEquals("站点限制 10 秒内只能搜索一次，请稍后再试", Site.searchLimitMessage(issue.seconds))
    }

    @Test
    fun searchNoMatchPageIsNotTreatedAsFlood() {
        val html = load("search-nomatch.html")
        assertEquals(Site.SearchIssue.NoMatch, Site.searchIssue(html))
        val page = Site.parseSearchPage(
            html,
            "https://www.gamemale.com/search.php?mod=blog&srchtxt=%E7%AD%8B%E8%82%89%E7%9B%B4%E7%94%B7&searchsubmit=yes"
        )
        assertTrue(page.threads.isEmpty())
    }

    @Test
    fun albumFloodAndNoMatchPagesAreClassified() {
        val flood = Site.searchIssue(load("search-album-flood.html"))
        assertTrue(flood is Site.SearchIssue.Limited)
        assertEquals(10, (flood as Site.SearchIssue.Limited).seconds)
        assertEquals(Site.SearchIssue.NoMatch, Site.searchIssue(load("search-album-nomatch.html")))
        assertEquals(Site.SearchIssue.NoMatch, Site.searchIssue(load("search-album-empty-live.html")))
        val empty = Site.parseSearchPage(
            load("search-album-empty-live.html"),
            "https://www.gamemale.com/search.php?mod=album&srchtxt=%E4%BA%BA%E5%B0%8F%E9%AC%BC%E5%A4%A7&searchsubmit=yes"
        )
        assertTrue(empty.threads.isEmpty())
    }

    @Test
    fun privateAlbumNoticeKeepsLineBreaks() {
        val first = Site.parseProfileAlbumDetail(load("album-privacy.html"))
        assertTrue(first.photos.isEmpty())
        assertTrue(first.notice.contains("抱歉！由于 咸鱼鱼 的隐私设置，您不能访问当前内容"))
        assertTrue(first.notice.contains("查看好友列表 | 加为好友 | 打个招呼 | 发送消息"))
        assertFalse(first.notice.contains("查看好友列表\n"))
        assertFalse(first.notice.contains("活跃概况"))
        assertFalse(first.notice.contains("注册时间:"))
        assertFalse(first.notice.contains("最后访问"))
        val links = Site.noticeParagraphs(first.noticeHtml).flatten().filter { it.url.isNotBlank() }
        assertTrue(links.any { it.text == "查看好友列表" && it.url.contains("do=friend") })
        assertTrue(links.any { it.text == "加为好友" && it.url.contains("ac=friend") })
        assertTrue(links.any { it.text == "发送消息" && it.url.contains("ac=pm") })
        val second = Site.parseProfileAlbumDetail(load("album-privacy-2.html"))
        assertTrue(second.notice.startsWith("抱歉！由于 Kevin57 的隐私设置"))
        assertTrue(second.notice.contains("查看好友列表 | 加为好友 | 打个招呼 | 发送消息"))
        assertTrue(second.notice.contains("互贈贵宾卡"))
    }

    @Test
    fun groupHomeKeepsBannerAndThreads() {
        val locked = Site.parseForumPage(load("group-147.html"))
        assertEquals("MEN男模", locked.title)
        assertTrue(locked.banner.contains("group_147_banner.jpg"))
        assertTrue(locked.icon.contains("group_147_icon.jpg"))
        assertTrue(locked.notice.contains("仅成员") || locked.notice.contains("审核加入"))
        val open = Site.parseForumPage(load("group-132.html"))
        assertEquals("Final Fantasy XIV", open.title)
        assertTrue(open.banner.contains("group_132_banner.jpg"))
        assertTrue(open.threads.any { it.tid == "188027" })
        assertTrue(open.threads.size >= 5)
        assertTrue(open.joinUrl.contains("action=join"))
    }

    @Test
    fun inviteOnlyGroupHomeKeepsCardDetails() {
        val page = Site.parseForumPage(load("group-198.html"))
        assertEquals("游魂之谷", page.title)
        assertTrue(page.icon.contains("groupicon.gif") || page.images.isNotEmpty() || page.banner.isNotBlank())
        assertTrue(page.images.any { it.contains("thumbsnap.com") } || page.banner.contains("thumbsnap.com"))
        assertTrue(page.notice.contains("Level 1"))
        assertTrue(page.notice.contains("积分: 0"))
        assertTrue(page.notice.contains("游魂谷"))
        assertTrue(page.notice.contains("邀请加入"))
        assertTrue(page.notice.contains("仅成员"))
        assertTrue(page.joinUrl.contains("fid=198"))
        assertEquals("加入群组", page.joinLabel)
    }

    @Test
    fun pendingGroupShowsSiteError() {
        val page = Site.parseForumPage(load("group-223.html"))
        assertTrue(page.notice.contains("群组正在审核中"))
        assertTrue(page.threads.isEmpty())
    }

    @Test
    fun groupSearchWithOnlyHiddenThreadIsSettled() {
        val html = load("search-group-nitan.html")
        val page = Site.parseSearchPage(
            html,
            "https://www.gamemale.com/search.php?mod=group&srchtxt=%E6%B3%A5%E6%BD%AD%E7%96%97%E5%85%BB%E9%99%A2&searchsubmit=yes"
        )
        assertTrue(page.threads.isEmpty())
        assertTrue(Site.searchPageSettled(html))
        assertTrue(html.contains("相关主题 1 个") || html.contains("相关主题&nbsp;&nbsp;1") || html.contains("相关主题 1"))
    }

    @Test
    fun raccoonGroupOpensHomeInsteadOfDeniedBoard() {
        assertEquals(
            "https://www.gamemale.com/group-214-1.html",
            Site.boardListUrl("https://www.gamemale.com/group-214-1.html")
        )
        assertEquals(
            "https://www.gamemale.com/group-214-1.html",
            Site.groupHomeFromDenied(load("group-214-denied.html"))
        )
        val home = Site.parseForumPage(load("group-214.html"))
        assertEquals("小浣熊饲养中心", home.title)
        assertTrue(home.notice.contains("仅接受邀请") || home.notice.contains("邀请加入"))
        assertTrue(home.notice.contains("仅成员"))
        assertTrue(home.joinUrl.contains("fid=214"))
        val denied = Site.parseForumPage(load("group-214-denied.html"))
        assertTrue(denied.notice.contains("没有权限访问该群组"))
    }

    @Test
    fun groupJoinResultStaysOnSiteMessage() {
        assertTrue(Site.isGroupJoinUrl("https://www.gamemale.com/forum.php?mod=group&action=join&fid=198"))
        assertEquals("成功加入该群组", Site.groupJoinMessage(load("group-join-ok.html")))
        assertEquals("该群组需要邀请才能加入", Site.groupJoinMessage(load("group-join-invite.html")))
        assertEquals(null, Site.parseGroupJoinForm(load("group-join-invite.html")))
        assertEquals("已加入该群组，等待群主审核中...", Site.groupPendingJoinText(load("group-146-pending.html")))
        val pending = Site.parseForumPage(load("group-146-pending.html"))
        assertTrue(pending.notice.contains("等待群主审核中"))
        assertTrue(pending.joinUrl.isBlank())
    }
}
