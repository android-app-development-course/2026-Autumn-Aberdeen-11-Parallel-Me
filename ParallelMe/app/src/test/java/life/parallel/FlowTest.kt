package life.parallel

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "zh-rCN-w400dp-h840dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    val v
        get() = ui.activity.world

    fun click(name: String) {
        ui.onNodeWithText(name).performClick()
        ui.waitForIdle()
    }

    fun scroll(name: String) {
        ui.onNodeWithText(name).performScrollTo().performClick()
        ui.waitForIdle()
    }

    fun shot(name: String) {
        ui.mainClock.advanceTimeBy(3000)
        ui.waitForIdle()
        ui.runOnIdle {
            val root = ui.activity.window.decorView
            val image = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(image))
            image.save(name)
        }
    }

    fun demo() {
        ui.mainClock.advanceTimeBy(1600)
        ui.waitUntil(15000) { ui.onAllNodesWithText("使用演示账号").fetchSemanticsNodes().isNotEmpty() }
        shot("login")
        click("使用演示账号")
        ui.waitUntil(15000) { v.user.isNotEmpty() }
        ui.waitForIdle()
        shot("home")
    }

    @After
    fun leave() {
        ui.runOnIdle { if (v.user.isNotEmpty()) v.logout() }
        ui.waitUntil(7000) { !v.busy }
    }

    @Test
    fun firstDemoHasNoPasswordAndRestoresProgress() {
        val dao = Archive.open(ui.activity.application).profiles()
        ui.mainClock.advanceTimeBy(1600)
        ui.waitUntil(15000) { ui.onAllNodesWithText("使用演示账号").fetchSemanticsNodes().isNotEmpty() }
        // The Robolectric test database may retain the demo from earlier cases in this class.
        kotlinx.coroutines.runBlocking { dao.remove(DEMO) }
        Assert.assertNull(kotlinx.coroutines.runBlocking { dao.load(DEMO) })
        click("使用演示账号")
        ui.waitUntil(10000) { !v.busy && v.user == DEMO }
        val profile = kotlinx.coroutines.runBlocking { checkNotNull(dao.load(DEMO)) }
        Assert.assertTrue(profile.salt.isEmpty() && profile.verifier.isEmpty())
        Assert.assertEquals("world", v.route)
        Assert.assertEquals(200, v.life.gems)
        Assert.assertEquals(4, v.life.jobs.size)
        ui.runOnIdle { v.save(v.life.copy(look = v.life.look.copy(hair = 3))) }
        ui.runOnIdle { v.logout() }
        ui.waitUntil(10000) { !v.busy && v.user.isBlank() }
        ui.waitUntil(10000) { ui.onAllNodesWithText("使用演示账号").fetchSemanticsNodes().isNotEmpty() }
        ui.runOnIdle { v.auth(DEMO, "normal-password", create = true) }
        Assert.assertEquals("", v.user)
        click("使用演示账号")
        ui.waitUntil(10000) { v.user == DEMO }
        Assert.assertEquals(3, v.life.look.hair)
        ui.runOnIdle { v.logout(delete = true) }
        ui.waitUntil(10000) { !v.busy }
    }

    @Test
    fun personalAccountRejectsIncorrectPassword() {
        ui.waitUntil(10000) { v.ready }
        ui.runOnIdle { v.auth("试用用户", "right-pass", create = true) }
        ui.waitUntil(15000) { v.user == "试用用户" }
        ui.runOnIdle { v.logout() }
        ui.waitUntil(10000) { !v.busy }
        ui.runOnIdle { v.auth("试用用户", "wrong-pass") }
        ui.waitUntil(15000) { !v.busy }
        Assert.assertEquals("", v.user)
        ui.runOnIdle { v.auth("试用用户", "right-pass") }
        ui.waitUntil(15000) { v.user == "试用用户" }
    }

    @Test
    fun onlyFullStorageErrorsSuggestFreeingSpace() {
        Assert.assertTrue(
            accountError(android.database.sqlite.SQLiteFullException()).contains("空间不足")
        )
        Assert.assertFalse(accountError(IllegalArgumentException("password empty")).contains("空间"))
        Assert.assertFalse(accountError(java.security.InvalidKeyException()).contains("空间"))
    }

    @Test
    fun freshAccount() {
        ui.mainClock.advanceTimeBy(1600)
        ui.waitUntil(10000) { ui.onAllNodesWithText("创建账号").fetchSemanticsNodes().isNotEmpty() }
        click("创建账号")
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("小陈")
        ui.onAllNodes(hasSetTextAction())[1].performTextInput("test-pass")
        click("创建账号")
        ui.waitUntil(10000) { v.user == "小陈" }
        click("保存平行身份")
        click("和暖暖聊聊  →")
        click("咖啡师")
        click("喜欢动手创作")
        click("每周 4 小时")
        click("零预算")
        click("广州，只做线上")
        click("深入体验")
        shot("newchat")
        click("查看并编辑计划")
        scroll("确认并启用计划")
        Assert.assertTrue(v.life.wish.online)
        Assert.assertEquals(1, v.life.wish.career)
        Assert.assertEquals(4, v.life.jobs.size)
        ui.runOnIdle { v.logout() }
        ui.waitUntil(10000) { !v.busy }
        click("使用演示账号")
        ui.waitUntil(10000) { v.user == DEMO }
        Assert.assertEquals(0, v.life.wish.career)
        ui.runOnIdle { v.logout() }
        ui.waitUntil(10000) { !v.busy }
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("小陈")
        ui.onAllNodes(hasSetTextAction())[1].performTextInput("test-pass")
        click("登录")
        ui.waitUntil(15000) { v.user == "小陈" }
        Assert.assertEquals(4, v.life.jobs.size)
        Assert.assertEquals(1, v.life.wish.career)
    }

    @Test
    fun modelInChat() {
        org.junit.Assume.assumeTrue(System.getenv("PM_LIVE_TESTS") == "1")
        demo()
        ui.runOnIdle { v.endpoint = "http://127.0.0.1:8787/guide" }
        click("和暖暖聊聊  →")
        ui.onNode(hasSetTextAction()).performTextInput("每周改成两小时，想先在家练习摄影")
        ui.onNodeWithContentDescription("发送").performClick()
        ui.waitUntil(35000) { !v.thinking && v.life.messages.size >= 4 }
        Assert.assertEquals("在线 AI", v.life.messages.last().source)
        Assert.assertEquals(2.0, v.life.draft!!.hours, .01)
        shot("onlineChat")
        ui.runOnIdle {
            v.endpoint = "http://127.0.0.1:1/guide"
            v.send("暂时不想花钱")
        }
        ui.waitUntil(35000) { !v.thinking }
        Assert.assertTrue(v.life.messages.last().source.contains("转本地"))
        Assert.assertEquals(0, v.life.draft!!.money)
    }

    @Test
    fun walkthrough() {
        demo()
        click("我的")
        click("捏脸造型")
        click("照片对照")
        click("跳过")
        ui.onNodeWithText("照片对照").assertExists()
        ui.onNodeWithText("移除照片").assertDoesNotExist()
        shot("face")
        click("小熊双丸")
        click("保存平行身份")
        Assert.assertEquals(1, v.life.look.hair)
        click("时装衣橱")
        click("海盐条纹")
        shot("closet")
        click("兑换并穿上   ◆ 70")
        click("确认兑换并穿上")
        Assert.assertEquals(130, v.life.gems)
        ui.onNodeWithContentDescription("返回").performClick()
        click("计划")
        shot("plan")
        click("线上推演")
        shot("story")
        scroll("下一幕")
        scroll("下一幕")
        scroll("选择另一种安排  →")
        click("以雨天为主题")
        Assert.assertEquals(30, v.life.jobs.first().minutes)
        scroll("同步到计划")
        Assert.assertEquals(15, v.life.jobs.first().minutes)
        scroll("下一幕")
        scroll("写下今日复盘")
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("喜欢在窗边找光")
        scroll("保存私密复盘")
        Assert.assertEquals(1, v.life.reviews.size)
        ui.runOnIdle { v.go("plaza") }
        shot("plaza")
        click("＋  发布体验手记")
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("我的光影")
        ui.onAllNodes(hasSetTextAction())[1].performTextInput("第二次尝试")
        scroll("发布到本机广场")
        Assert.assertEquals(1, v.life.posts.size)
        click("旅程")
        shot("journey")
        scroll("去认识接待人")
        scroll("陈知 · 摄影师")
        scroll("预约观察   ¥200")
        ui.waitUntil(10000) { ui.onAllNodes(hasText("选择演示会员") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        scroll("选择演示会员")
        scroll("模拟开通")
        click("确认模拟支付")
        Assert.assertEquals(1, v.life.member)
        Assert.assertEquals("book", v.route)
        ui.waitUntil(10000) { ui.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2 }
        ui.onAllNodes(hasSetTextAction())[1].performTextInput("小林")
        scroll("我了解体验范围、随时停止与取消规则")
        scroll("我了解保险确认仅供演示，没有签发保单")
        scroll("提交演示预约")
        ui.waitUntil(10000) { !v.savingVisit && v.life.visits.size == 1 }
        Assert.assertEquals(1, v.life.visits.size)
        scroll("查看与管理  →")
        scroll("已核对场地、跟进人员和体验范围（演示）")
        ui.waitUntil(10000) { !v.savingVisit && v.life.visits.first().ready }
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("光线")
        scroll("模拟完成并保存心得")
        ui.waitUntil(10000) { !v.savingVisit && v.life.observed(0) }
        Assert.assertTrue(v.life.observed(0))
        ui.runOnIdle {
            val tasks = listOf(Job("观察测试", 90, kind = 1), Job("实践测试", 35, kind = 2))
            v.save(v.life.copy(jobs = tasks + v.life.jobs))
        }
        scroll("根据观察安排实践")
        ui.onNodeWithText("计划练习 · 35 分钟，日历任务保持不变。").assertExists()
        ui.onNodeWithText("计划练习 · 90 分钟，日历任务保持不变。").assertDoesNotExist()
        ui.onNode(hasSetTextAction() and hasText("最想尝试的事")).assertTextContains("光线")
        ui.onNodeWithContentDescription("返回").performClick()
        ui.onNodeWithText("根据观察安排实践").assertExists()
        ui.onNodeWithText("光线").assertExists()
        Assert.assertEquals(1, v.life.visits.size)
        ui.runOnIdle { v.go("world") }
        click("和暖暖聊聊  →")
        shot("chat")
        click("每周改成 2 小时")
        ui.waitUntil(10000) { v.life.draft?.hours == 2.0 }
        ui.mainClock.advanceTimeBy(500)
        click("查看并编辑计划")
        scroll("确认并启用计划")
        Assert.assertEquals(2.0, v.life.wish.hours, .001)
        ui.runOnIdle { v.logout() }
        ui.waitUntil(8000) { !v.busy }
        click("使用演示账号")
        ui.waitUntil(10000) { v.user == DEMO }
        Assert.assertEquals(1, v.life.look.shirt)
        Assert.assertEquals(1, v.life.posts.size)
        Assert.assertTrue(v.life.observed(0))
        val poster = Bitmap.createBitmap(1280, 928, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(poster)
        canvas.drawColor(0xffe4ebdf.toInt())
        listOf("home", "face", "story").forEachIndexed { i, name ->
            val x = 24 + i * 418
            val bitmap = android.graphics.BitmapFactory.decodeFile("build/visuals/$name.png")
            val dest = android.graphics.RectF(x.toFloat(), 44f, x + 396f, 876f)
            canvas.save()
            canvas.clipPath(
                android.graphics.Path().apply {
                    addRoundRect(dest, 27f, 27f, android.graphics.Path.Direction.CW)
                }
            )
            canvas.drawBitmap(
                bitmap,
                null,
                dest,
                android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG),
            )
            canvas.restore()
        }
        poster.save("Parallel-Me")
    }
}
