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
    fun exploreHomeKeepsFeedsAndBoards() {
        val html = """
            <div id="an"><ul id="ancl"><li><span><a href="https://www.gamemale.com/thread-94802-1-1.html">【住在GM村】地图</a></span><em>(2026-6-22)</em></li></ul></div>
            <div id="portal_block_736" class="block"><div class="blocktitle title"><span class="titletext"><a>今日之星</a></span></div>
            <div class="dxb_bc"><div class="module"><ol><li><em>54</em><a href="https://www.gamemale.com/space-uid-1.html">Se7en</a></li></ol></div></div></div>
            <div id="portal_block_741" class="block"><div class="blocktitle title"><span class="titletext"><a href="forum.php?mod=guide&view=newthread">最新主题</a></span></div>
            <div class="dxb_bc"><ol><li><em>[<a href="/home.php?mod=space&uid=9">作者甲</a>]</em><b>[<a href="https://www.gamemale.com/forum-150-1.html">和谐动漫</a>]</b> <a href="https://www.gamemale.com/thread-201483-1-1.html" title="完整标题比可见文字长一些">可见标题</a></li></ol></div></div>
            <div id="portal_block_740" class="block"><div class="blocktitle title"><span class="titletext">最新回复</span></div>
            <div class="dxb_bc"><ol><li><em>[<a href="/home.php?mod=space&uid=8">作者乙</a>]</em><b>[<a href="https://www.gamemale.com/forum-152-1.html">和谐游戏</a>]</b> <a href="thread-200273-1-1.html" title="游戏帖">游戏帖</a></li></ol></div></div>
            <div class="bm_h"><h2><a href="forum.php?gid=38">热门游戏</a></h2></div>
            <div id="category_38" class="bm_c"><table class="fl_tb"><tr>
            <td class="fl_g"><div class="fl_icn_g"><a href="https://www.gamemale.com/forum-45-1.html"><img src="https://img.gamemale.com/common/6c/common_45_icon.png" alt="上古卷轴V"></a></div>
            <dl><dt><a href="https://www.gamemale.com/forum-45-1.html">上古卷轴V</a></dt>
            <dd><em>主题: 5963</em>, <em>帖数: <span title="156400">15万</span></em></dd>
            <dd><a href="https://www.gamemale.com/forum.php?mod=redirect&amp;tid=89068&amp;goto=lastpost#lastpost" class="xi2">最新一帖</a> <cite><span>昨天 12:59</span> <a>万俟</a></cite></dd>
            <dd><strong>子版块&gt;&gt;</strong><a href="https://www.gamemale.com/forum-161-1.html"><img src="https://img.gamemale.com/common/bd/common_161_icon.png"><font>[上古卷轴V 重置版]</font></a></dd>
            </dl></td></tr></table></div>
            <div class="bm_h"><h2><a href="forum.php?gid=1">论坛办公处</a></h2></div>
            <div id="category_1" class="bm_c"><table class="fl_tb"><tr>
            <td class="fl_icn"><a href="https://www.gamemale.com/forum-2-1.html"><img src="https://img.gamemale.com/album/a.gif" alt="服务中心"></a></td>
            <td><h2><a href="https://www.gamemale.com/forum-2-1.html">服务中心</a></h2>
            <p>子版块</p><a href="https://www.gamemale.com/forum-128-1.html">[勋章公会]</a></td>
            </tr></table></div>
        """.trimIndent()
        val home = Site.parseExploreHome(html)
        assertEquals("【住在GM村】地图", home.notices.single().title)
        assertEquals("2026-6-22", home.notices.single().date)
        assertEquals(listOf("最新主题", "最新回复"), home.feeds.map { it.title })
        val fresh = home.feeds[0].threads.single()
        assertEquals("201483", fresh.tid)
        assertEquals("完整标题比可见文字长一些", fresh.title)
        assertEquals("作者甲", fresh.author)
        assertEquals("和谐动漫", fresh.board)
        assertEquals("https://www.gamemale.com/thread-201483-1-1.html", fresh.url)
        assertEquals("热门游戏", home.groups[0].name)
        val skyrim = home.groups[0].boards.single()
        assertEquals("上古卷轴V", skyrim.name)
        assertEquals("5963", skyrim.threads)
        assertEquals("156400", skyrim.posts)
        assertEquals("昨天", skyrim.lastMeta)
        assertEquals("万俟", skyrim.lastAuthor)
        assertEquals("最新一帖", skyrim.lastTitle)
        assertEquals("https://www.gamemale.com/thread-89068-1-1.html", skyrim.lastUrl)
        assertEquals("上古卷轴V 重置版", skyrim.children.single().name)
        assertTrue(skyrim.children.single().icon!!.contains("common_161_icon"))
        assertTrue(skyrim.icon!!.contains("common_45_icon"))
        val office = home.groups[1].boards.single()
        assertEquals("服务中心", office.name)
        assertEquals("勋章公会", office.children.single().name)
        assertEquals(
            "https://www.gamemale.com/forum.php?mod=forumdisplay&fid=150&filter=dateline&orderby=dateline",
            Site.boardListUrl(fresh.boardUrl)
        )
        val tabbed = """
            <ul><li id="portal_block_741" class="a"><a href="forum.php?mod=guide&view=newthread">最新主题</a></li>
            <li id="portal_block_740"><a href="forum.php?mod=guide&view=new">最新回复</a></li>
            <li id="portal_block_781"><a>本月调查</a></li></ul>
            <div id="portal_block_741_content"><ol><li><em>[<a href="/home.php?mod=space&uid=1">甲</a>]</em><b>[<a href="https://www.gamemale.com/forum-150-1.html">和谐动漫</a>]</b> <a href="https://www.gamemale.com/thread-9-1-1.html" title="页签里的帖子">页签里的帖子</a></li></ol></div>
            <div id="portal_block_740_content"><ol><li><em>[<a href="/home.php?mod=space&uid=2">乙</a>]</em><b>[<a href="https://www.gamemale.com/forum-152-1.html">和谐游戏</a>]</b> <a href="thread-8-1-1.html" title="回复帖">回复帖</a></li></ol></div>
            <div id="portal_block_781_content" style="display:none"><ol><li><em>[<a href="/home.php?mod=space&uid=3">丙</a>]</em><b>[<a href="https://www.gamemale.com/forum-60-1.html">五花八门</a>]</b> <a href="thread-7-1-1.html" title="调查帖">调查帖</a></li></ol></div>
        """.trimIndent()
        val fromTabs = Site.parseExploreHome(tabbed)
        assertEquals(listOf("最新主题", "最新回复", "本月调查"), fromTabs.feeds.map { it.title })
        assertEquals("页签里的帖子", fromTabs.feeds[0].threads.single().title)
        assertEquals("9", fromTabs.feeds[0].threads.single().tid)
    }

    @Test
    fun boardTimeBecomesShortRelative() {
        val now = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 15, 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals("3小时前", Site.shortBoardTime("2026-12-15 09:00", "2026-12-15 09:00", now))
        assertEquals("昨天", Site.shortBoardTime("", "昨天 12:59", now))
        assertEquals("2天前", Site.shortBoardTime("2026-12-13 12:00", "", now))
    }

    @Test
    fun exploreHomeParsesDesktopIndexWhenSnapshotPresent() {
        val f = java.io.File(System.getProperty("java.io.tmpdir"), "gm-forum.html")
        org.junit.Assume.assumeTrue("没有本地首页快照", f.isFile && f.length() > 1000)
        val home = Site.parseExploreHome(f.readText(Charsets.UTF_8))
        println(home.feeds.joinToString { it.title + "=" + it.threads.size })
        println(home.groups.joinToString { g -> g.name + ":" + g.boards.joinToString(",") { it.name } })
        val children = home.groups.flatMap { g -> g.boards.flatMap { it.children.map { c -> it.name + ">" + c.name } } }
        println(children.joinToString())
        assertTrue(home.feeds.any { it.title == "最新主题" && it.threads.size >= 5 })
        assertTrue(home.feeds.any { it.title == "最新回复" && it.threads.isNotEmpty() })
        assertTrue(home.groups.any { it.boards.isNotEmpty() })
        assertTrue(home.notices.isNotEmpty())
    }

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
        assertTrue(page.cats.any { it.label == "全部" })
        assertTrue(page.cats.any { it.label == "兽人向" })
    }

    @Test
    fun currentTagKeepsOwnChipWhenSiteRewritesLinkToBoardRoot() {
        val html = """
            <ul id="thread_types">
              <li id="ttp_all"><a href="https://www.gamemale.com/forum-150-1.html">全部</a></li>
              <li><a href="https://www.gamemale.com/forum.php?mod=forumdisplay&amp;fid=150&amp;filter=typeid&amp;typeid=730">日漫</a></li>
              <li class="xw1 a"><a href="https://www.gamemale.com/forum-150-1.html">兽人向</a></li>
            </ul>
        """.trimIndent()
        val cats = Site.parseCatsFromHtml(html)
        assertEquals(listOf("全部", "日漫", "兽人向"), cats.map { it.label })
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
        assertTrue(op.blocks.any { it is Block.Text && it.align == PostAlign.Center })
        assertTrue(op.blocks.any { it is Block.Image })
        assertTrue(op.floorThread != null)
        assertTrue(op.floorThread!!.formhash.isNotBlank())
    }

    @Test
    fun threadPostSignaturesParseImageAndHtml() {
        val page = Site.parseThread(load("thread.html"))
        val imageSign = page.posts.first { post ->
            post.signature.any { it is Block.Image && it.url.contains("220921kb0pbnqbh10s1pl3.jpg") }
        }
        assertTrue(imageSign.signature.any { it is Block.Image })
        val textSign = page.posts.first { PostHtml.containsText(it.signature, "新年福卡和周年活动至今中奖0次") }
        assertTrue(textSign.signature.any { it is Block.Text })
        val mixed = page.posts.first { PostHtml.containsText(it.signature, "我如此软弱") }
        assertTrue(mixed.signature.any { it is Block.Image && it.url.contains("142230bfrrofpa0rrzzign.jpg") })
        val htmlSign = page.posts.first { PostHtml.containsText(it.signature, "个人资源缩略图索引") }
        assertTrue(htmlSign.signature.any { block ->
            block is Block.Text && block.marks.any { it.url.contains("ctid=357") }
        } || htmlSign.signature.any { it is Block.Link && it.url.contains("ctid=357") })
        assertTrue(page.posts.any { it.signature.isEmpty() })
    }

    @Test
    fun preferHttpsRewritesHttpImageUrls() {
        assertEquals("https://img.gamemale.com/a.png", preferHttps("http://img.gamemale.com/a.png"))
        assertEquals("https://www.gamemale.com/", preferHttps("https://www.gamemale.com/"))
        val html = """
            <div id="postlist">
            <table class="plhin" id="pid1">
            <tr><td class="plc">
            <div class="pi"><strong>1楼</strong><div class="authi"><a class="xi2" href="space-uid-1.html">楼主</a></div></div>
            <table><tr><td class="t_f" id="postmessage_1">正文</td></tr></table>
            </td></tr>
            <tr><td class="plc plm">
            <div class="sign"><img class="zoom" src="http://img.gamemale.com/album/demo.png" /></div>
            </td></tr>
            </table>
            </div>
        """.trimIndent()
        val sign = Site.parseThread(html).posts.single().signature.filterIsInstance<Block.Image>().single()
        assertEquals("https://img.gamemale.com/album/demo.png", sign.url)
    }

    @Test
    fun floorCommentsParseFromReplyHtml() {
        val html = """
            <div id="postlist">
            <table class="plhin" id="pid4700741">
            <tr><td class="plc">
            <div class="pi"><strong>2楼</strong><div class="authi"><a class="xi2" href="space-uid-1.html">楼主</a><em>2024-12-31 20:00</em></div></div>
            <table><tr><td class="t_f" id="postmessage_4700741">第一天</td></tr></table>
            <table><tr><td class="floor_header_left" id="floor_left_4700741">&nbsp;</td>
            <td><a href="javascript:;"><font id="dxksst_floor_message_4700741">收起</font></a><font>(2)</font></td></tr></table>
            <div id="dxksst_floor_4700741" class="floor_main">
              <ul>
                <li id="dxksst_floor_li_578001"><a href="home.php?mod=space&uid=723150"><em><img class="dxksst_avatar" src="https://www.gamemale.com/uc_server/avatar.php?uid=723150&amp;size=small" alt="咸鱼鱼"> <font>咸鱼鱼</font></em></a><em>:一般来讲安科是骰子自己骰的</em><div align="right"><em>2024-12-31 20:11</em><em><a href="javascript:;" onclick="dxksst_reply(4700741,'咸鱼鱼',723150);">回复</a></em></div></li>
                <li id="dxksst_floor_li_578007"><a href="home.php?mod=space&uid=703311"><em><img class="dxksst_avatar" src="https://www.gamemale.com/uc_server/avatar.php?uid=703311&amp;size=small" alt="SweetUncle"> <font>SweetUncle</font></em></a><em>:萌新想弱弱问一句怎么roll点呢<img src="https://www.gamemale.com/static/image/smiley/default/dizzy.gif" width="20" height="20" /></em><div align="right"><em>2024-12-31 20:22</em></div></li>
              </ul>
            </div>
            <form id="dxksst_floor_form_4700741" method="post" action="plugin.php?id=dxksst_floor:ajax&amp;type=reply">
              <input type="hidden" name="formhash" value="4d9f6e74">
              <input type="hidden" name="pid" value="4700741">
              <input type="hidden" name="tid" value="151530">
              <input type="hidden" name="fid" value="125">
            </form>
            </td></tr></table>
            </div>
        """.trimIndent()
        val post = Site.parseThread(html).posts.single()
        val floor = post.floorThread!!
        assertEquals("4700741", floor.pid)
        assertEquals("4d9f6e74", floor.formhash)
        assertEquals(2, floor.count)
        assertEquals(2, floor.comments.size)
        assertEquals("咸鱼鱼", floor.comments[0].author)
        assertEquals("723150", floor.comments[0].uid)
        assertTrue(floor.comments[0].message.contains("安科"))
        assertTrue(floor.comments[1].blocks.any { it is Block.Text && it.images.any { img -> img.url.contains("dizzy.gif") } })
        assertTrue(Site.floorMessageWeight("你好啊") >= 8)
        assertTrue(Site.parseFloorReplyResult("DXFL_OK|<li>ok</li>").first)
    }

    @Test
    fun threadBodyPhotoWithoutSizeStaysBlockImage() {
        val html = """
            <div id="postlist">
            <table class="plhin" id="pid7696956">
            <tr><td class="plc">
            <div class="pi"><strong>楼主</strong><div class="authi"><a class="xi2" href="space-uid-1.html">parting</a><em>2026-12-25 07:12</em></div></div>
            <table><tr><td class="t_f" id="postmessage_7696956">
            看着从薄雪累积到可以没过鞋子。<br />
            <img id="aimg_N6Ndl" onclick="zoom(this, this.src, 0, 0, 0)" class="zoom" file="https://pic1.imgdb.cn/i/035KTnBRJMwZBc6xZKBFNo.jpg" lazyloadthumb="1" border="0" alt="" /><br />
            最后一张是狗脚印<img src="https://www.gamemale.com/static/image/smiley/comcom/7.gif" smilieid="89" border="0" alt="" />
            </td></tr></table>
            </td></tr></table>
            </div>
        """.trimIndent()
        val blocks = Site.parseThread(html).posts.single().blocks
        val photo = blocks.filterIsInstance<Block.Image>().single()
        assertTrue(photo.url.contains("035KTnBRJMwZBc6xZKBFNo.jpg"))
        assertTrue(blocks.filterIsInstance<Block.Text>().any { it.images.any { img -> img.url.contains("smiley") } })
        assertTrue(blocks.filterIsInstance<Block.Text>().none { it.images.any { img -> img.url.contains("imgdb.cn") } })
    }

    @Test
    fun threadPostKeepsForumFormatting() {
        val page = Site.parseThread(load("thread-format.html"))
        val blocks = page.posts.first().blocks
        val title = blocks.filterIsInstance<Block.Text>().first { it.text.contains("外币支付") }
        assertEquals(PostAlign.Center, title.align)
        assertTrue(title.marks.any { it.bold })
        assertTrue(title.marks.any { it.fontSize == 5 })
        assertTrue(title.marks.any { it.color == 0xFF1A73E8.toInt() })
        assertTrue(blocks.any { it is Block.Rule })
        val quote = blocks.filterIsInstance<Block.Quote>().single()
        assertTrue(PostHtml.containsText(quote.blocks, "写在最前"))
        assertTrue(quote.blocks.filterIsInstance<Block.Text>().any { t ->
            t.marks.any { it.underline } && t.marks.any { it.background == 0xFFFEF3C7.toInt() }
        })
        val tables = blocks.filterIsInstance<Block.Table>()
        assertEquals(2, tables.size)
        assertEquals(2, tables[0].rows[0].size)
        assertTrue(PostHtml.containsText(tables[0].rows[1][1].blocks, "看不到"))
        val tableImage = tables[1].rows[0][0].blocks.filterIsInstance<Block.Image>().single()
        assertTrue(tableImage.url.contains("demo.jpg"))
        assertEquals(80, tableImage.width)
        assertEquals(60, tableImage.height)
        val list = blocks.filterIsInstance<Block.BulletList>().single()
        assertTrue(list.ordered)
        assertEquals(2, list.items.size)
        val code = blocks.filterIsInstance<Block.Code>().single()
        assertTrue(code.text.contains("[dice]d20[/dice]"))
        assertFalse(code.text.contains("复制代码"))
        val spoiler = blocks.filterIsInstance<Block.Spoiler>().single()
        assertEquals("点击展开", spoiler.title)
        assertTrue(PostHtml.containsText(spoiler.blocks, "折叠里的内容"))
        val body = blocks.filterIsInstance<Block.Text>().first { it.text.contains("支付说明") }
        assertTrue(body.marks.any { it.url == "https://www.example.com/pay" && it.bold.not() })
        assertTrue(body.marks.any { it.bold })
        assertTrue(body.marks.any { it.italic })
        val reply = page.posts[1].blocks
        val edited = reply.filterIsInstance<Block.Text>().first { it.text.contains("本帖最后由") }
        assertEquals(PostAlign.Center, edited.align)
        assertTrue(edited.marks.any { it.fontSize == 2 && it.color == 0xFF999999.toInt() })
        assertTrue(edited.marks.none { it.italic })
        val chip = reply.filterIsInstance<Block.Chip>().single()
        assertTrue(chip.imageUrl.contains("sz06.png"))
        assertTrue(chip.text.contains("ROLL"))
        assertTrue(chip.text.contains("13"))
        assertTrue(chip.background != 0)
        assertTrue(chip.border != 0)
        val smile = reply.filterIsInstance<Block.Text>().first { it.text.contains("看完笑了") }
        assertTrue(smile.images.any { it.url.contains("smile.gif") })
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
    fun paidForumGateParsesFromRedirectPage() {
        val html = """
            <html><head><title>汉化游戏 - GameMale</title></head>
            <body>
              <div id="messagetext" class="alert_info">
                <p>您需要支付 20 枚金币 才能进入此版块</p>
                <button>确认支付</button>
                <button>取消</button>
              </div>
              <a href="forum.php?mod=forumdisplay&fid=196">汉化游戏</a>
            </body></html>
        """.trimIndent()
        val gate = Site.parseBoardGate(html, "200832")
        assertEquals("您需要支付 20 枚金币 才能进入此版块", gate?.message)
        assertEquals("196", gate?.fid)
        assertEquals("汉化游戏", gate?.boardName)
        assertTrue(gate?.boardLevel == true)
        assertNull(Site.parseBoardGate(load("thread.html"), "200232"))
    }

    @Test
    fun passwordForumGateParses() {
        val html = """
            <html><head><title>提示信息</title></head>
            <body>
              <form method="post" action="forum.php?mod=forumdisplay&fid=196&pwverify=1">
                <p>本版块已被管理员设置了密码，请输入密码</p>
                <input type="password" name="pw" />
              </form>
            </body></html>
        """.trimIndent()
        val gate = Site.parseBoardGate(html, "201055")
        assertTrue(gate?.boardLevel == true)
        assertTrue(gate?.message?.contains("密码") == true)
        assertEquals("196", gate?.fid)
    }

    @Test
    fun threadReadPermIsNotBoardLevel() {
        val html = """
            <html><body>
              <div id="messagetext" class="alert_error">
                <p>抱歉，本帖要求阅读权限高于 15 才能浏览</p>
              </div>
              <a href="https://www.gamemale.com/thread-200232-1-1.html">帖子</a>
            </body></html>
        """.trimIndent()
        val gate = Site.parseBoardGate(html, "200232")
        assertEquals("抱歉，本帖要求阅读权限高于 15 才能浏览", gate?.message)
        assertTrue(gate?.boardLevel == false)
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
    fun pageSubmitBlocksAjaxResultPages() {
        assertEquals(
            "ajax回包页",
            Site.pageSubmitBlockReason(
                "https://www.gamemale.com/forum.php?mod=post&action=reply&fid=128&tid=105134&replysubmit=yes&inajax=1"
            )
        )
        assertEquals(
            "投票回包页",
            Site.pageSubmitBlockReason(
                "https://www.gamemale.com/forum.php?mod=misc&action=votepoll&fid=60&tid=153955&pollsubmit=yes"
            )
        )
        assertEquals("空白页", Site.pageSubmitBlockReason(null))
        assertEquals("空白页", Site.pageSubmitBlockReason("about:blank"))
        assertEquals("非站点页", Site.pageSubmitBlockReason("https://example.com/"))
        assertNull(Site.pageSubmitBlockReason("https://www.gamemale.com/thread-105134-12-1.html?mobile=no"))
        assertNull(
            Site.pageSubmitBlockReason(
                "https://www.gamemale.com/forum.php?mod=forumdisplay&fid=150&mobile=no"
            )
        )
        assertNull(
            Site.pageSubmitBlockReason(
                "https://www.gamemale.com/forum.php?mod=post&action=reply&fid=128&tid=105134"
            )
        )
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

    @Test
    fun postTimePrefersAbsoluteTitleOverRelativeText() {
        val html = """
            <div id="postlist"><table class="plhin"><tr><td class="plc">
            <div class="pi"><div class="authi"><a class="xi2">作者</a>
            <em id="authorposton1">发表于 <span title="2026-12-21 03:08:29">昨天&nbsp;03:08</span></em>
            <strong>楼主</strong></div></div>
            <table><tr><td class="t_f">正文</td></tr></table>
            </td></tr></table></div>
        """.trimIndent()
        assertEquals("2026-12-21 03:08:29", Site.parseThread(html).posts.first().time)
    }

    @Test
    fun replyRewardReadsReplyBoxNotThemeBox() {
        val html = """
            <div id="zhutibox_7ree">
            <p>进度：我本月发布的主题已经被回复<b>0</b>次，还需被回复<b>40</b>次。</p>
            <div class="unfinish_7ree">尚未完成</div>
            </div>
            <div id="huitiebox_7ree">
            <p>进度：我已经回复了他人本月的<b>4</b>个主题，还需回复<b>36</b>个帖子。</p>
            <div class="unfinish_7ree">尚未完成</div>
            </div>
        """.trimIndent()
        val progress = Site.parseReplyReward(html)
        assertEquals(4, progress!!.done)
        assertEquals(36, progress.left)
        assertEquals("", progress.claimUrl)
    }

    @Test
    fun postedThisMonthAcceptsRelativeDiscuzTime() {
        val dec22 = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 22, 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dec1 = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 1, 2, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertTrue(ReplyRewardStore.postedThisMonth("昨天 03:08", dec22))
        assertTrue(ReplyRewardStore.postedThisMonth("2026-12-21 03:08:29", dec22))
        assertTrue(ReplyRewardStore.postedThisMonth("3 小时前", dec22))
        assertFalse(ReplyRewardStore.postedThisMonth("2026-10-2 00:53:33", dec22))
        assertFalse(ReplyRewardStore.postedThisMonth("前天 03:08", dec1))
        assertFalse(ReplyRewardStore.postedThisMonth("5 小时前", dec1))
    }

    @Test
    fun threadPostKeepsDiscuzAudioAndIframePlayers() {
        val html = """
            <div id="postlist">
            <table class="plhin" id="pid1">
            <tr><td class="plc">
            <div class="pi"><strong>楼主</strong><div class="authi"><a class="xi2" href="space-uid-1.html">楼主</a><em>2026-12-27 17:00</em></div></div>
            <table><tr><td class="t_f" id="postmessage_1">
            <ignore_js_op><div id="mp3_BLu" class="media"><div id="mp3_BLu_container" class="media_container"></div><div id="mp3_BLu_tips" class="media_tips"><a href="https://dlink.host/1drv/demo.mp3" target="_blank">如果无法播放，请点击此处在新窗口打开</a></div></div><script type="text/javascript">detectPlayer("mp3_BLu", "mp3", "https://dlink.host/1drv/demo.mp3", "400", "66");</script></ignore_js_op><br />
            <ignore_js_op><span id="flv_lki"></span><script type="text/javascript" reload="1">document.getElementById('flv_lki').innerHTML=("<iframe src='https://player.bilibili.com/player.html?bvid=1tac6z2Est' border='0' scrolling='no' framespacing='0' allowfullscreen='true' style='max-width: 100%' width='600' height='337' frameborder='no'></iframe>");</script></ignore_js_op>
            </td></tr></table>
            </td></tr></table>
            </div>
        """.trimIndent()
        val blocks = Site.parseThread(html).posts.single().blocks
        val media = blocks.filterIsInstance<Block.Media>()
        assertEquals(2, media.size)
        assertEquals(MediaKind.Audio, media[0].kind)
        assertEquals("https://dlink.host/1drv/demo.mp3", media[0].url)
        assertEquals(400, media[0].width)
        assertEquals(66, media[0].height)
        assertEquals(MediaKind.Embed, media[1].kind)
        assertTrue(media[1].url.contains("player.bilibili.com/player.html?bvid=1tac6z2Est"))
        assertEquals(600, media[1].width)
        assertEquals(337, media[1].height)
        assertTrue(blocks.filterIsInstance<Block.Text>().none { it.text.contains("如果无法播放") })
    }

    @Test
    fun threadLyricsKeepStanzaBlankLines() {
        val html = """
            <div id="postlist">
            <table class="plhin" id="pid1">
            <tr><td class="plc">
            <div class="pi"><strong>楼主</strong><div class="authi"><a class="xi2" href="space-uid-1.html">楼主</a><em>2026-12-27 17:00</em></div></div>
            <table><tr><td class="t_f" id="postmessage_1">
            <div class="quote"><blockquote><font><i>仿佛你只须静静看我一眼<br />
            <br />
            就能够解读我爱你这弱点</i></font></blockquote></div>
            <div class="spoiler"><div class="spoilerheader"><input type="button" class="spoilerbutton" value="点我查看完整歌词" /></div>
            <div class="spoilerbody" style="display:none"><table><td><br />
            <div align="center"><font><br />
            束一个马尾 束起所有伤悲<br />
            不许有后悔 在我眼前乱飞<br />
            <br />
            将照片撕毁 以为就会OK<br />
            为何有泪水 钻进我枕头内</font><br />
            </div><br />
            </td></table></div></div>
            </td></tr></table>
            </td></tr></table>
            </div>
        """.trimIndent()
        val post = Site.parseThread(html).posts.single()
        val quote = post.blocks.filterIsInstance<Block.Quote>().single()
        val quoteText = quote.blocks.filterIsInstance<Block.Text>().joinToString("\n") { it.text }
        assertTrue(quoteText.contains("仿佛你只须静静看我一眼\n\n就能够解读我爱你这弱点"))
        val spoiler = post.blocks.filterIsInstance<Block.Spoiler>().single()
        val lyrics = spoiler.blocks.filterIsInstance<Block.Text>().joinToString("\n") { it.text }
        assertTrue(lyrics.contains("不许有后悔 在我眼前乱飞\n\n将照片撕毁 以为就会OK"))
        assertTrue(lyrics.contains("束一个马尾 束起所有伤悲\n不许有后悔 在我眼前乱飞"))
    }

    @Test
    fun findPostLinksKeepTidAndPid() {
        val find = Site.findPostTarget(
            "https://www.gamemale.com/forum.php?mod=redirect&goto=findpost&ptid=12026&pid=115544&fromuid=613610"
        )
        assertEquals("12026", find!!.tid)
        assertEquals("115544", find.pid)
        assertEquals("12026", Site.threadTidOf("https://www.gamemale.com/forum.php?mod=redirect&goto=findpost&ptid=12026&pid=115544"))
        assertEquals("12025", Site.threadTidOf("https://www.gamemale.com/thread-12025-1-28.html"))
        assertEquals("89068", Site.threadTidOf("https://www.gamemale.com/forum.php?mod=redirect&tid=89068&goto=lastpost"))
        assertEquals(null, Site.findPostTarget("https://www.gamemale.com/thread-12025-1-28.html"))
    }

    @Test
    fun threadTableLinksKeepFindPostAndThreadUrls() {
        val html = """
            <div id="postlist">
            <table class="plhin" id="pid1">
            <tr><td class="plc">
            <div class="pi"><strong>楼主</strong><div class="authi"><a class="xi2" href="space-uid-1.html">楼主</a><em>2026-12-27 17:00</em></div></div>
            <table><tr><td class="t_f" id="postmessage_1">
            <table cellspacing="0" class="t_table"><tr>
            <td><a href="https://www.gamemale.com/forum.php?mod=redirect&amp;goto=findpost&amp;ptid=12026&amp;pid=115544&amp;fromuid=613610">游戏男从 Male</a></td>
            <td><a href="https://www.gamemale.com/thread-12025-1-28.html"><strong>詹姆斯·维加</strong></a></td>
            </tr></table>
            </td></tr></table>
            </td></tr></table>
            </div>
        """.trimIndent()
        val table = Site.parseThread(html).posts.single().blocks.filterIsInstance<Block.Table>().single()
        val left = table.rows[0][0].blocks.filterIsInstance<Block.Text>().single()
        val right = table.rows[0][1].blocks.filterIsInstance<Block.Text>().single()
        assertTrue(left.marks.any { it.url.contains("goto=findpost") && it.url.contains("pid=115544") })
        assertTrue(right.marks.any { it.url.contains("thread-12025-1-28.html") })
    }
}
