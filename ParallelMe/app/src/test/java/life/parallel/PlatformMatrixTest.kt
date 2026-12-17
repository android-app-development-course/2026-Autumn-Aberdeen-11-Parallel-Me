package life.parallel

import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Software Android framework integration. These runs are not physical or cloud device results. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 30, 35], qualifiers = "zh-rCN-w360dp-h740dp-xhdpi")
class PlatformMatrixTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val v get() = ui.activity.world

    @Test fun offlineGuideAndSimulationKeepAnAccessibleManualPath() {
        ui.mainClock.advanceTimeBy(1700)
        ui.waitUntil(20000) { ui.onAllNodesWithText("使用演示账号").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("使用演示账号").performClick()
        ui.waitUntil(20000) { v.user == DEMO }
        ui.runOnIdle { v.reduced = true }
        ui.onNodeWithText("开始推演").performScrollTo().performClick()
        ui.onNodeWithText("静态").assertIsNotEnabled()
        ui.onNodeWithContentDescription("语音指令").performScrollTo().performClick()
        ui.onNodeWithText("取消").performScrollTo().performClick()
        ui.onNodeWithText("下一幕").performScrollTo().performClick()
        ui.onNodeWithText("在自己的空间里开始").assertExists()
        ui.onNodeWithContentDescription("返回").performClick()
        ui.onNodeWithText("和暖暖聊聊  →").performClick()
        ui.onNodeWithContentDescription("语音输入").assertExists()
        ui.onNode(hasSetTextAction()).performTextInput("每周90分钟，通勤30分钟")
        ui.onNodeWithContentDescription("发送").performClick()
        ui.waitUntil(10000) { !v.thinking && v.life.draft?.commute == 30 }
        assertEquals(1.5, v.life.draft!!.hours, .001)
        assertEquals("本地向导", v.life.messages.last().source)
        assertTrue(v.endpoint.isBlank())
        println("API " + Build.VERSION.SDK_INT + " local demo / static simulation / manual entry OK")
        ui.runOnIdle { v.logout(true) }
        ui.waitUntil(10000) { !v.busy }
    }
}
