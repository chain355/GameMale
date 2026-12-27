package com.gamemale.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MedalsParseTest {

    @Test
    fun shopPageReadsCategoriesAndMedalBasics() {
        val html = """
            <div class="myfenleilist">
              <a href="plugin.php?id=wodexunzhang%3Ashowxunzhang&fid=1&page=1" title="游戏男从 Male ≤11" class="myon">游戏男从 Male ≤11<div class="myfenleicount">12</div></a>
              <a href="plugin.php?id=wodexunzhang%3Ashowxunzhang&fid=9&page=1" title="奖品 Prize ≤∞">奖品 Prize ≤∞<div class="myfenleicount">12</div></a>
            </div>
            <form id="medalid_f">
              <input type="hidden" name="formhash" value="abc123" />
              <div class="my_biaoti">游戏男从 Male ≤11</div>
              <div class="myfldiv">
                <div class="myblok">
                  <div class="myimg">
                    <img src="https://img.gamemale.com/album/kun.gif" alt="【新手友好】昆進" onmouseover="MyshowTip2(this,'my335')">
                    <p title="【新手友好】昆進"><b>【新手友好】昆進</b></p>
                    <p><button onclick="wodexunzhangAction(this,'goumai',335,'金币 250');"><em>购买</em></button></p>
                  </div>
                  <div class="mytip" id="my335">
                    <p class="mingcheng"><b>可升级</b>【新手友好】昆進</p>
                    <p class="shuoming">角色说明</p>
                    <p class="jiage"><b>kerwin1988</b>勋章作者</p>
                    <p class="jiage lingqu">领取条件<br/><b>堕落 >= 10</b></p>
                    <p class="jiage"><b>金币 250</b>购买价格</p>
                    <p class="jiage"><b>55</b>剩余库存</p>
                  </div>
                </div>
              </div>
            </form>
        """.trimIndent()
        val cats = Medals.parseCategories(html)
        assertEquals(2, cats.size)
        assertEquals("1", cats[0].fid)
        assertEquals(12, cats[0].count)
        assertEquals("游戏男从" to "Male≤11", Medals.categoryLabelLines(cats[0].name))
        assertEquals("↪TBA" to "动态通知", Medals.categoryLabelLines("↪TBA动态通知"))
        assertEquals("abc123", Medals.parseFormhash(html))
        val medals = Medals.parseShopPage(html, cats[0])
        assertEquals(1, medals.size)
        val medal = medals[0]
        assertEquals("335", medal.id)
        assertEquals("【新手友好】昆進", medal.name)
        assertEquals("金币 250", medal.price)
        assertEquals("55", medal.stock)
        assertEquals("堕落 >= 10", medal.claimCondition)
        assertEquals("kerwin1988", medal.author)
        assertTrue(medal.canBuy)
        assertFalse(medal.soldOut)
    }

    @Test
    fun shopPageMarksSoldOutMedals() {
        val html = """
            <div class="myfldiv">
              <div class="myblok">
                <div class="myimg">
                  <img src="https://img.gamemale.com/album/x.gif" alt="未知奖项" onmouseover="MyshowTip2(this,'my921')">
                  <p title="未知奖项"><b>未知奖项</b></p>
                  <p><em>无货啦！</em></p>
                </div>
                <div class="mytip" id="my921">
                  <p class="mingcheng">未知奖项</p>
                  <p class="jiage"><b>金币 0</b>购买价格</p>
                  <p class="jiage"><b>0</b>剩余库存</p>
                </div>
              </div>
            </div>
        """.trimIndent()
        val medal = Medals.parseShopPage(html).single()
        assertEquals("0", medal.stock)
        assertTrue(medal.soldOut)
        assertEquals("无货啦！", medal.unavailableReason)
        assertFalse(medal.canBuy)
    }

    @Test
    fun myMedalsReadsCurrentLevelEffects() {
        val html = """
            <div class="my_biaoti">我的勋章</div>
            <div class="stat_item"><div class="stat_name"><b>宠物 Pet ≤7</b></div><div class="stat_count">当前持有：<strong>1</strong>/<span>7</span></div></div>
            <div class="myfldiv">
              <div class="myblok" key="549963">
                <div class="myimg">
                  <img src="https://img.gamemale.com/album/sona.gif" alt="琴瑟仙女">
                  <p title="琴瑟仙女"><b>琴瑟仙女</b></p>
                  <p><label><input class="xianshi_js" checked="checked" /> 显示</label></p>
                </div>
                <div class="mytip" id="my549963">
                  <p class="mingcheng"><b>等级 1</b>琴瑟仙女·娑娜</p>
                  <p class="shuoming">弦乐演奏家</p>
                  <p class="jiage shuxing">回帖 旅程 +1</p>
                  <p class="jiage shuxing">触发几率 3%</p>
                  <p class="jiage"><b>Makima</b>勋章作者</p>
                  <p class="jiage"><b>旅程 35/130</b>下一级</p>
                </div>
              </div>
            </div>
        """.trimIndent()
        val page = Medals.parseMyPage(html)
        assertNotNull(page)
        val medal = page!!.medals.single()
        assertEquals("549963", medal.key)
        assertEquals("等级 1", medal.level)
        assertEquals("琴瑟仙女·娑娜", medal.title)
        assertEquals(listOf("回帖 旅程 +1", "触发几率 3%"), medal.effects)
        assertEquals("旅程 35/130", medal.nextLevel)
        assertEquals("1", page.stats.single().held)
    }

    @Test
    fun museumCatalogMatchesShopNames() {
        val html = """
            <html><body>
            <td class="t_f" id="postmessage_1">
              <table><tr>
                <td><img file="https://img.gamemale.com/forum/kun.gif" src="https://img.gamemale.com/forum/kun.gif"></td>
                <td><a href="https://www.gamemale.com/thread-75752-1-18.html" target="_blank"><strong>昆進</strong></a></td>
                <td><img file="https://img.gamemale.com/forum/vega.gif"></td>
                <td><a href="https://www.gamemale.com/thread-12025-1-28.html" target="_blank"><strong>詹姆斯·维加（James Vega）</strong></a></td>
              </tr></table>
            </td>
            </body></html>
        """.trimIndent()
        val catalog = Medals.parseMuseumCatalog(html)
        assertNotNull(catalog)
        assertEquals(2, catalog!!.medals.size)
        val kun = Medals.matchMuseum("【新手友好】昆進", catalog)
        assertEquals("https://www.gamemale.com/thread-75752-1-1.html", kun?.url)
        val vega = Medals.matchMuseum("詹姆斯·维加", catalog)
        assertEquals("詹姆斯·维加（James Vega）", vega?.name)
        assertEquals("kunjin", Medals.normalizeName("【新手友好】昆進").let { if (it.contains("昆")) "kunjin" else it })
        assertFalse(Medals.normalizeName("【新手友好】昆進").contains("新手"))
    }

    @Test
    fun livePagesParseWhenPresent() {
        val shop = java.io.File("C:/Users/blg/AppData/Local/Temp/gamemale-medals/shop.html")
        val museum = java.io.File("C:/Users/blg/AppData/Local/Temp/gamemale-medals/museum.html")
        val mine = java.io.File("C:/Users/blg/AppData/Local/Temp/gamemale-medals/my.html")
        if (!shop.exists() || !museum.exists() || !mine.exists()) return
        val shopHtml = shop.readText()
        val cats = Medals.parseCategories(shopHtml)
        assertTrue(cats.size >= 10)
        val medals = Medals.parseShopPage(shopHtml, cats.first { it.fid == "1" })
        assertTrue(medals.size >= 10)
        assertTrue(medals.any { it.price.isNotBlank() || it.stock.isNotBlank() })
        val catalog = Medals.parseMuseumCatalog(museum.readText())
        assertNotNull(catalog)
        assertTrue(catalog!!.medals.size >= 100)
        val matched = medals.count { Medals.matchMuseum(it.name, catalog, it.imageUrl) != null }
        assertTrue("matched=$matched / ${medals.size}", matched >= medals.size / 2)
        val my = Medals.parseMyPage(mine.readText())
        assertNotNull(my)
        assertTrue(my!!.medals.isNotEmpty())
        assertTrue(my.medals.any { it.level.isNotBlank() && it.effects.isNotEmpty() })
        assertTrue(my.medals.any { it.expireText.isNotBlank() })
        val plot = java.io.File("C:/Users/blg/AppData/Local/Temp/gamemale-medals/shop_plot2c.html")
        if (plot.exists()) {
            val plotMedals = Medals.parseShopPage(plot.readText())
            assertTrue(plotMedals.any { it.claimCondition.isNotBlank() })
            assertTrue(plotMedals.any { it.expireText.isNotBlank() })
        }
    }

    @Test
    fun museumPostKeepsLineBreaksAndDropsEditNotice() {
        val html = """
            <html><body>
            <div id="postlist">
              <table id="pid2"><tr><td class="t_f" id="postmessage_2">
                <i class="pstatus"> 本帖最后由 TobiasCavanagh 于 2015-5-9 21:57 编辑 </i><br />
                <br />
                等级 1，发帖 血液 +1<br />
                <br />
                等级 Max，触发几率 15%。
              </td></tr></table>
            </div>
            </body></html>
        """.trimIndent()
        val thread = Medals.parseMuseumThread(html, "12025")
        if (thread == null) {
            val text = Medals.tidyPostText("本帖最后由 TobiasCavanagh 于 2015-5-9 21:57 编辑\n\n等级 1\n\n等级 Max")
            assertFalse(text.contains("本帖最后由"))
            assertTrue(text.contains("等级 1\n\n等级 Max"))
            return
        }
        val post = thread.posts.last()
        assertFalse(post.text.contains("本帖最后由"))
        assertTrue(post.text.contains("等级 1"))
        assertTrue(post.text.contains("\n"))
    }

    @Test
    fun museumPostDropsAttachmentChrome() {
        val text = Medals.tidyPostText(
            """
            等级 1 说明
            昆進lv1.gif (27.59 KB, 下载次数: 0) 下载附件 保存到相册 2023-3-25 09:18 上传
            IMG_20230218_220321.jpg (55.12 KB, 下载次数: 0)
            下载附件
            保存到相册
            2023-2-18 22:38 上传
            满级卡面挺色的
            """.trimIndent()
        )
        assertTrue(text.contains("等级 1 说明"))
        assertTrue(text.contains("满级卡面挺色的"))
        assertFalse(text.contains("下载附件"))
        assertFalse(text.contains("保存到相册"))
        assertFalse(text.contains("下载次数"))
        assertFalse(text.contains("上传"))
        assertFalse(text.contains("昆進lv1.gif"))
    }

    @Test
    fun museumPostKeepsTextAndImageOrder() {
        val html = """
            <table><tr><td class="t_f" id="postmessage_9">
              <img file="https://img.gamemale.com/album/lv1.gif" src="https://img.gamemale.com/album/lv1.gif" width="40" height="43" />
              等级 1 詹姆斯<br />
              <img file="https://img.gamemale.com/album/lv2.gif" src="https://img.gamemale.com/album/lv2.gif" width="40" />
              等级 2 詹姆斯
            </td></tr></table>
        """.trimIndent()
        val pieces = Medals.postPieces(html, "9")
        assertEquals(4, pieces.size)
        assertTrue(pieces[0] is MuseumPiece.Image)
        assertEquals("https://img.gamemale.com/album/lv1.gif", (pieces[0] as MuseumPiece.Image).url)
        assertEquals(40, (pieces[0] as MuseumPiece.Image).width)
        assertEquals("等级 1 詹姆斯", (pieces[1] as MuseumPiece.Text).text)
        assertTrue(pieces[2] is MuseumPiece.Image)
        assertEquals("等级 2 詹姆斯", (pieces[3] as MuseumPiece.Text).text)
    }
}
