package com.gamemale.client

/**
 * 更新日志：只保留用户感知明显的版本节点与变化。
 * 新增功能排最前并以「- ✨」展示；调整、优化与修复统一用灰色「- 」条目。
 */
object Changelog {

    data class Release(
        val version: String,
        /** 新增功能：排最前，展示为「- ✨」 */
        val features: List<String> = emptyList(),
        /** 调整与优化：灰色「- 」条目 */
        val changes: List<String> = emptyList(),
        /** 修复项：灰色「- 」条目，排在最后 */
        val fixes: List<String> = emptyList()
    )

    /** 新版本在上；旧版本只保留重要功能节点，不再逐条记录内部优化。 */
    val all: List<Release> = listOf(
        Release(
            "7.16.11",
            features = listOf(
                "勋章商城右下角新增搜索悬浮按钮，点击展开与首页一致的搜索输入栏与过渡动画（替代原内嵌搜索框）",
                "勋章商城、我的勋章、勋章详情与博物馆帖子之间补齐页面过渡动画，卡片内边距与设置页对齐",
                "勋章商城、我的勋章及勋章详情右上角菜单新增用浏览器打开、分享、复制链接与刷新",
                "帖子正文中的 @用户 链接可直接打开该用户个人主页，从正文链接或评论作者进入时带展开过渡动画",
                "关注页实际关注板块少于 4 个时，顶栏使用与发现页一致的渐变模糊"
            ),
            changes = listOf(
                "精简应用内历史更新日志与「特色功能」说明，只保留用户感知明显的内容"
            )
        ),
        Release(
            "7.16.9",
            features = listOf(
                "「我的」页可进入勋章商城和我的勋章，支持分类浏览、搜索、购买与本地缓存",
                "勋章详情可匹配博物馆介绍帖，未匹配时可在博物馆版块搜索并记住结果"
            ),
            changes = listOf(
                "商城和我的勋章使用自适应瀑布流，分类按中文名和英文上限两行显示"
            )
        ),
        Release(
            "7.16.8",
            features = listOf(
                "帖子正文还原内嵌音频与视频播放（含 B 站等嵌入视频），歌词里的分段空行按原排版保留"
            ),
            changes = listOf(
                "板块详情页细分标签关注后，标签芯片变为对勾，再点一次即可取消关注"
            ),
            fixes = listOf(
                "修复帖子目录里的 findpost 链接点击后没有跳到对应楼层",
                "修复当前细分标签地址被站点改写后丢失当前标签的问题"
            )
        ),
        Release(
            "7.16.7",
            fixes = listOf(
                "修复帖子横切时邻帖顶栏与底部回复条错误模糊出本帖内容"
            )
        ),
        Release(
            "7.16.6",
            changes = listOf(
                "导出诊断日志（下载、分享及导出到指定目录）仅保留当天日志；崩溃与卡顿报告附带的最近日志也同步只取当天"
            ),
            fixes = listOf(
                "修复帖子详情开启横切上下帖后，手指未松开时画面高频来回抖动"
            )
        ),
        Release(
            "7.16.5",
            features = listOf(
                "已屏蔽用户的个人主页隐藏其帖子与日志，居中提示并提供「解除屏蔽」按钮；关注按钮变为浅红色「已屏蔽」"
            ),
            changes = listOf(
                "补上设置页与「数据管理」页面之间的过渡动画，进入与返回从「数据管理」条目位置展开/收起"
            ),
            fixes = listOf(
                "修复帖子详情横滑切帖完成后短暂闪一下",
                "修复帖子详情楼中楼展开状态下多条回复重叠"
            )
        ),
        Release(
            "7.16.4",
            features = listOf(
                "设置页「内容偏好」新增「帖子横切上下帖」开关（默认关闭），开启后帖子详情左右滑动可切换上一帖/下一帖",
                "帖子详情正文与评论区支持长按自由选择文本，系统菜单提供复制、全选与分享"
            ),
            changes = listOf(
                "设置页「数据管理」改为入口条目，点击进入独立的数据管理详情页并带过渡动画",
                "统一「我的积分」页各卡片内容内边距；积分数字与右侧单位、总积分与右侧数字改为中线对齐",
                "帖子详情横滑切帖改为整个详情页与邻帖预览跟手平移，加载中同样显示骨架，松手后页内完成过渡",
                "楼中楼评论展开/收起增加平滑过渡动画"
            )
        ),
        Release(
            "7.16.3",
            features = listOf(
                "新增「我的积分」页：积分明细与总积分、积分记录筛选与分页，记录中的帖子链接可直接跳转",
                "帖子列表与详情中的分类/板块标签支持点击，直接打开对应板块详情",
                "帖子详情支持左右横滑切换来源列表的上一帖/下一帖，提示文本与邻帖预览跟手平移",
                "正文内插入的附件在对应位置展示完整附件卡片"
            ),
            fixes = listOf(
                "修复「我的积分」页从帖子详情返回后回到顶部",
                "修复帖子横切时松手前自动回缩、积分筛选菜单宽度跳动等问题"
            )
        ),
        Release(
            "7.15.2",
            features = listOf(
                "设置页「关于」新增检查更新：弹窗展示更新说明，可立即更新或忽略版本，下载时按钮显示百分比"
            ),
            fixes = listOf(
                "修复 Android 13 启动闪退；升级后自动清理下载目录中的旧安装包"
            )
        ),
        Release(
            "7.14.0",
            features = listOf(
                "帖子楼层以独立区域展示用户签名，支持图片签名与文字/HTML 签名"
            ),
            changes = listOf(
                "正文、签名、表情和大图查看器中的 GIF 动图可正常播放",
                "页面和图片请求优先 HTTPS，帖内旧的 http 图片地址会自动升级"
            )
        ),
        Release(
            "7.13.0",
            features = listOf(
                "数据管理改版：展示已用空间占比、分类清理、存储上限自动清理、整包备份与诊断日志导出",
                "内容偏好新增「帖子正文标准模式」"
            ),
            changes = listOf(
                "楼中楼回复输入栏统一为模糊材质输入栏；存储上限调整改为后台执行并显示加载提示"
            )
        ),
        Release(
            "7.12.0",
            features = listOf(
                "升级 COUI 17.0.2：大标题折叠顶栏、纯图标底栏、拖动标签触感反馈与动态取色",
                "帖子详情还原论坛排版：引用、表格、列表、代码块、折叠块与表情；支持楼中楼回复",
                "屏蔽词/用户改为分段管理；关注管理与自动任务以半屏面板展开"
            ),
            fixes = listOf(
                "修复大标题顶栏滚动不折叠、渐变模糊与底栏采样错位等问题"
            )
        ),
        Release(
            "7.7.0",
            features = listOf(
                "底栏新增「我的」板块与个人主页：主题/日志/相册分段、关注与屏蔽用户、搜自己/搜全站",
                "日志改为应用内阅读；个人主页支持预览图、下拉刷新与本地快照"
            ),
            fixes = listOf(
                "修复从帖子详情进入个人主页缺少展开/回收过渡动画"
            )
        ),
        Release(
            "7.3.0",
            features = listOf(
                "关注页新增「全部关注」聚合板块；新装用户默认空关注，可自由选择关注板块与标签",
                "发现页「版块」顶部展示论坛推荐轮播图",
                "支持数据整包导出与导入；txt 附件自动识别编码；附件与自由复制改为半屏面板"
            )
        ),
        Release(
            "7.0.0",
            features = listOf(
                "关注页支持左右横划切换已关注板块；标签栏「更多」改为浮动遮罩展开",
                "关注页、板块详情页、发现页顶栏统一使用渐变模糊"
            ),
            fixes = listOf(
                "修复调整关注顺序后顶栏名称与列表不一致、进入已加载板块没有过渡动画等问题"
            )
        ),
        Release(
            "6.9.0",
            features = listOf(
                "发现页新增最新/热门/版块分组，支持分段器与组内胶囊横划切换",
                "登录改为应用内表单（用户名、密码、安全提问、验证码），必要时可切回网页登录",
                "支持帖子投票、每月回帖奖励与板块详情标签栏关注"
            ),
            fixes = listOf(
                "修复发现页请求过密闪退、登录后账号识别与板块列表排序等问题"
            )
        ),
        Release(
            "6.6.0",
            features = listOf(
                "深色模式新增高对比度开关；Android 13 支持背景模糊与纯色兜底",
                "闪退日志自动导出，闪退面板可直接保存到下载目录"
            )
        ),
        Release(
            "6.0.0",
            features = listOf(
                "全应用界面升级为 COUI 凝光视效：导航、顶栏、浮动按钮、输入栏、半屏面板与弹窗统一材质和动效",
                "图片查看器改用帖子详情同款顶栏；设置页与标题选词入口统一为系统确认弹窗"
            )
        ),
        Release(
            "5.0.0",
            features = listOf(
                "自动签到与抽卡后显示本次获得的卡片和积分奖励",
                "帖子附件区对已在正文展示过的图片自动去重"
            ),
            changes = listOf(
                "重做页面层级与页面切换动画，恢复标题栏、导航栏与菜单背景模糊"
            )
        ),
        Release(
            "4.11.0",
            features = listOf(
                "新增 Navigation 3 页面转场：打开帖子、搜索与设置时从点击位置展开，返回后列表保留位置",
                "设置页新增自动任务模块：自动签到与自动抽卡可独立开关"
            )
        )
    )

    private fun parts(v: String): List<Int> =
        v.trim().removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }

    private fun cmp(a: String, b: String): Int {
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val l = x.getOrElse(i) { 0 }
            val r = y.getOrElse(i) { 0 }
            if (l != r) return l.compareTo(r)
        }
        return 0
    }

    /** 取 (from, to] 区间内的版本；from 为空表示全新安装，返回空 */
    fun between(from: String?, to: String): List<Release> {
        if (from.isNullOrBlank()) return emptyList()
        if (cmp(from, to) >= 0) return emptyList()
        return all.filter { cmp(it.version, from) > 0 && cmp(it.version, to) <= 0 }
            .sortedByDescending { r -> parts(r.version).fold(0) { acc, n -> acc * 1000 + n } }
    }

    fun find(version: String): Release? = all.firstOrNull { cmp(it.version, version) == 0 }
}
