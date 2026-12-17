package life.parallel

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "zh-rCN-w400dp-h840dp-xhdpi")
class ReviewFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val v get() = ui.activity.world
    private fun await(name: String) = ui.waitUntil(18000) {
        ui.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()
    }
    private fun tap(name: String) {
        ui.onNodeWithText(name).performClick()
        ui.waitForIdle()
    }
    private fun use(name: String) {
        ui.onNodeWithText(name).performScrollTo().performClick()
        ui.waitForIdle()
    }
    private fun switchTo(user: String, create: Boolean) {
        ui.runOnIdle { v.logout() }
        ui.waitUntil(15000) { !v.busy }
        ui.runOnIdle { v.auth(user,"test-phrase",create) }
        ui.waitUntil(20000) { !v.busy && v.user==user }
        if (create) ui.runOnIdle { v.save(v.life.copy(created=true)); v.go("world") }
    }
    @Before fun enter() {
        ui.mainClock.advanceTimeBy(1800)
        await("使用演示账号")
        tap("使用演示账号")
        ui.waitUntil(16000) { v.user==DEMO && !v.busy }
        ui.runOnIdle { v.resetDemo() }
        ui.waitUntil(15000) { !v.savingVisit }
    }
    @After fun exit() {
        ui.runOnIdle { if (v.user.isNotBlank()) v.logout(true) }
        ui.waitUntil(12000) { !v.busy }
    }

    @Test fun alternateDateReturnsToSameFilterAndDoesNotInventTasks() {
        val next = today().plusDays(2)
        ui.runOnIdle { v.showCalendar(next); v.calendarSearch="五张" }
        use("推演 " + next.pretty())
        assertEquals(next, v.day)
        ui.onNodeWithContentDescription("返回").performClick()
        assertEquals(next, v.calendarDay)
        assertEquals(5,v.calendarFilter)
        assertEquals("五张",v.calendarSearch)
        val free = today().plusDays(16)
        ui.runOnIdle { v.showCalendar(free) }
        use("推演 " + free.pretty())
        use("下一幕")
        use("下一幕")
        ui.onNodeWithText("给自己一次散步的时间").assertExists()
        ui.onNodeWithText("找出三种摄影用光").assertDoesNotExist()
    }

    @Test fun lightPracticeAndReversiblePreviewEndInEditableReview() {
        use("开始推演")
        use("下一幕")
        use("下一幕")
        use("进入取景框  ·  三种用光")
        for (light in lights) {
            ui.onAllNodesWithText(light)[0].performScrollTo().performClick()
            ui.onNodeWithContentDescription("快门 · " + light).performScrollTo().performClick()
        }
        use("选用逆光，带入复盘")
        assertEquals(2,v.life.photos.values.single())
        use("选择另一种安排  →")
        tap("以雨天为主题")
        use("仅预演")
        assertEquals(30,v.life.todayJob()!!.minutes)
        ui.onNodeWithContentDescription("返回").performClick()
        use("开始推演")
        ui.onNodeWithText("故事目录   3 / 4").assertExists()
        use("选择另一种安排  →")
        tap("以雨天为主题")
        use("同步到计划")
        assertEquals(15,v.life.todayJob()!!.minutes)
        use("撤销上次调整 · 记录雨天窗外的倒影")
        assertEquals(30,v.life.todayJob()!!.minutes)
        use("下一幕")
        use("写下今日复盘")
        ui.onAllNodes(hasSetTextAction())[0].assertTextContains("逆光",substring=true)
        ui.onAllNodes(hasSetTextAction())[2].performTextInput("拍窗景")
        use("保存并把下一步加入明天的计划")
        assertEquals(1,v.life.reviews.size)
        assertEquals(0,v.life.reviews.single().career)
        ui.runOnIdle { v.selected=v.life.reviews.single().key; v.go("journal") }
        ui.onAllNodes(hasSetTextAction())[2].performTextReplacement("拍夜景")
        use("保存并核对已有计划")
        use("更新已有任务")
        assertEquals("拍夜景",v.life.jobs.single { it.key.startsWith("journal-") }.title)
        assertTrue(v.life.jobs.none { it.title=="拍窗景" })
    }

    @Test fun localSharingRequiresApprovalThenSupportsTwoIdentities() {
        ui.runOnIdle { v.save(v.life.complete(v.life.todayJob()!!.key)); v.go("plaza") }
        tap("＋  发布体验手记")
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("摄影测试")
        ui.onAllNodes(hasSetTextAction())[1].performTextInput("窗边观察")
        use("选择体验")
        tap(today()+"  找出三种摄影用光")
        ui.onNodeWithText("发布到本机广场").assertIsNotEnabled()
        ui.onAllNodes(hasSetTextAction())[2].performTextInput("22")
        use("发布到本机广场")
        assertEquals(22,v.life.posts.single().actualMinutes)
        assertEquals(30,v.life.posts.single().plannedMinutes)
        await("摄影测试")
        tap("摄影测试")
        await("分享给本机其他账号")
        use("分享给本机其他账号")
        use("确认本机共享")
        await("收回共享")
        switchTo("体验者乙", true)
        assertTrue(v.life.posts.isEmpty())
        ui.runOnIdle { v.go("plaza") }
        await("摄影测试")
        tap("摄影测试")
        await("打招呼")
        ui.onNodeWithText("编辑").assertDoesNotExist()
        tap("打招呼")
        ui.onNode(hasSetTextAction() and hasText("写一条消息")).performTextInput("好奇你是怎么观察的")
        ui.onNode(hasText("打招呼") and hasAnyAncestor(isDialog())).performClick()
        // The draft field already contains the text. Wait for the committed conversation.
        await("今天已发过招呼。对方关注你或回复后可继续，或等到北京时间明天再打招呼。")
        await("好奇你是怎么观察的")
        ui.onNode(hasText("写一条消息")).assertDoesNotExist()
        ui.runOnIdle { v.logout() }
        ui.waitUntil(15000) { !v.busy }
        ui.runOnIdle { v.auth("","",demo=true) }
        ui.waitUntil(15000) { v.user==DEMO }
        ui.runOnIdle { v.go("plaza") }
        await("消息 · 1")
        tap("消息 · 1")
        tap("好奇你是怎么观察的")
        ui.onNode(hasSetTextAction() and hasText("写一条消息")).performTextInput("用侧光")
        ui.waitUntil(15000) { ui.onAllNodes(hasText("发送") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("发送")
        ui.waitUntil(15000) {
            ui.onAllNodes(hasText("用侧光") and !hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
        tap("拉黑")
        tap("确认拉黑")
        await("已拉黑对方")
        ui.onNode(hasText("写一条消息")).assertDoesNotExist()
    }

    @Test fun chatAndFormRestoreEachCareerWithoutMixingGoals() {
        val goal = v.life.wish.goal
        fun send(msg: String) {
            ui.runOnIdle { v.send(msg) }
            ui.waitUntil(15000) { !v.thinking }
        }
        send("每周2小时，预算0元")
        val first = v.life.conversation
        send("换成咖啡师")
        send("我想学手冲")
        send("每周8小时，预算600元")
        val coffee = v.life.conversation
        send("换成摄影师")
        assertEquals(first.wish, v.life.draft)
        assertEquals(first.messages, v.life.messages.take(first.messages.size))
        assertEquals(coffee, v.life.drafts[1])
        ui.runOnIdle { v.go("draft") }
        fun input(label: String) = ui.onNode(hasSetTextAction() and hasText(label))
        input("最想了解什么").assertTextContains(goal).performTextReplacement("观察光影")
        tap("咖啡师")
        input("最想了解什么").assertTextContains("我想学手冲")
        input("每周小时数").assertTextContains("8")
        input("预算上限 / 元").assertTextContains("600")
        tap("摄影师")
        input("最想了解什么").assertTextContains("观察光影")
        input("每周小时数").assertTextContains("2")
        input("预算上限 / 元").assertTextContains("0")
        tap("咖啡师")
        use("确认并启用计划")
        assertEquals(1, v.life.wish.career)
        assertEquals(coffee.messages, v.life.messages.take(coffee.messages.size))
        assertEquals(first.wish, v.life.drafts[0]?.wish)
        assertEquals(8.0, v.life.wish.hours, .001)
        send("换成摄影师，每周3小时")
        assertEquals(3.0, v.life.draft!!.hours, .001)
        assertEquals(0, v.life.draft!!.money)
        ui.runOnIdle { v.showCalendar(today(), false) }
        use("调整条件")
        input("最想了解什么").assertTextContains("我想学手冲")
        ui.onNodeWithContentDescription("返回").performClick()
        assertEquals(0, v.life.draft!!.career)
    }

    @Test fun quickChangesOnlyAffectTheirOwnFieldUntilConfirmed() {
        use("和暖暖聊聊  →")
        ui.mainClock.advanceTimeBy(500)
        tap("每周 4 小时  ✎")
        ui.onNode(hasSetTextAction() and hasText("每周时间 / 分钟")).performTextReplacement("90")
        tap("更新草案")
        assertEquals(1.5,v.life.draft!!.hours,.001)
        assertEquals(45,v.life.draft!!.commute)
        tap("单程 45 分钟  ✎")
        ui.onNode(hasSetTextAction() and hasText("单程通勤 / 分钟")).performTextReplacement("30")
        tap("更新草案")
        assertEquals(1.5,v.life.draft!!.hours,.001)
        assertEquals(30,v.life.draft!!.commute)
        assertEquals(4.0,v.life.wish.hours,.001)
        tap("查看并编辑计划")
        use("确认并启用计划")
        assertEquals(1.5,v.life.wish.hours,.001)
        assertEquals(30,v.life.wish.commute)
    }

    @Test fun accountPermissionNotInheritedAndCareerPreviewIsReversible() {
        val d = v.life
        use("咖啡师")
        use("取消预览")
        assertEquals(d,v.life)
        use("咖啡师")
        use("沿用条件")
        assertEquals(1,v.life.draft?.career)
        assertEquals(0,v.life.wish.career)
        ui.runOnIdle { v.go("world") }
        use("摄影师")
        use("恢复草案与对话")
        assertEquals(d.messages,v.life.messages)
        ui.runOnIdle { v.configureGuide("https://example.org/guide") }
        switchTo("体验者丙",true)
        assertTrue(v.endpoint.isBlank())
        assertTrue(v.life.messages.isEmpty() && v.life.reviews.isEmpty())
    }
}
