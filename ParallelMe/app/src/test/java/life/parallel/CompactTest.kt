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
@Config(sdk = [35], qualifiers = "zh-rCN-w320dp-h640dp-night-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CompactTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    val v
        get() = ui.activity.world

    fun tap(name: String) {
        ui.onNodeWithText(name).performScrollTo().performClick()
        ui.waitForIdle()
    }

    fun image(key: String) {
        ui.mainClock.advanceTimeBy(3000)
        ui.runOnIdle {
            val root = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bitmap))
            bitmap.save(key)
        }
    }

    @Test
    fun compactNight() {
        ui.mainClock.advanceTimeBy(1600)
        ui.waitUntil(12000) { v.ready }
        ui.runOnIdle { if (v.user != "") v.logout() }
        ui.waitUntil(12000) { !v.busy }
        image("smallLogin")
        tap("使用演示账号")
        ui.waitUntil(12000) { v.user.isNotBlank() }
        ui.runOnIdle { v.mode = 2 }
        image("smallHome")
        ui.onNodeWithText("我的").performClick()
        tap("偏好与 AI 服务")
        ui.runOnIdle {
            v.remind = true
            v.prefs(updateAlarm = true)
            v.remind = false
            v.prefs(updateAlarm = true)
        }
        tap("减少动态效果")
        Assert.assertTrue(v.reduced)
        tap("填入 USB 调试转发地址")
        tap("保存服务设置")
        tap("同意并开启")
        Assert.assertEquals("http://127.0.0.1:8787/guide", v.endpoint)
        tap("关闭在线服务")
        ui.runOnIdle { v.go("face") }
        image("smallFace")
        ui.runOnIdle { v.go("plan") }
        image("smallPlan")
        tap("＋ 添加任务")
        ui.onAllNodes(hasSetTextAction()).fetchSemanticsNodes()
        ui.onNode(hasSetTextAction() and hasText("任务名称")).performTextInput("自由练习")
        ui.onNodeWithText("保存任务").performScrollTo().performClick()
        ui.waitForIdle()
        Assert.assertTrue(v.life.jobs.any { it.title == "自由练习" })
        ui.runOnIdle { v.go("story") }
        image("smallStory")
        ui.onNodeWithText("晨光小屋 ▾").performClick()
        ui.onNodeWithText("咖啡吧台").performScrollTo().performClick()
        ui.onNodeWithText("咖啡吧台 ▾").assertExists()
        ui.runOnIdle {
            v.mode = 0
            v.reduced = false
            v.prefs()
            v.logout(true)
        }
        ui.waitUntil(12000) { !v.busy }
    }
}
