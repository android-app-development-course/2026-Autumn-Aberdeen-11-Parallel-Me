package life.parallel

import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Check the complete photo and calendar round trip at two screen sizes. */
@RunWith(RobolectricTestRunner::class)
class CompatibilityJourneyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val v get() = ui.activity.world

    private fun choose(label: String) {
        ui.onNodeWithText(label).performScrollTo().assertIsDisplayed().performClick()
        ui.waitForIdle()
    }

    private fun roundTrip() {
        ui.mainClock.advanceTimeBy(1800)
        ui.waitUntil(20000) { ui.onAllNodesWithText("使用演示账号").fetchSemanticsNodes().isNotEmpty() }
        choose("使用演示账号")
        ui.waitUntil(20000) { v.user == DEMO && !v.busy }
        try {
            assertEquals(30, v.life.todayJob()!!.minutes)
            choose("开始推演")
            repeat(2) { choose("下一幕") }
            choose("进入取景框  ·  三种用光")
            for (light in lights) {
                ui.onAllNodesWithText(light)[0].performScrollTo().assertIsDisplayed().performClick()
                ui.onNodeWithContentDescription("快门 · " + light)
                    .performScrollTo().assertIsDisplayed().performClick()
            }
            choose("选用逆光，带入复盘")
            assertEquals(2, v.life.photos.values.single())
            choose("选择另一种安排  →")
            ui.onNodeWithText("以雨天为主题").assertIsDisplayed().performClick()
            choose("仅预演")
            assertEquals(30, v.life.todayJob()!!.minutes)
            ui.onNodeWithContentDescription("返回").performClick()
            choose("开始推演")
            ui.onNodeWithText("故事目录   3 / 4").assertExists()
            choose("选择另一种安排  →")
            ui.onNodeWithText("以雨天为主题").assertIsDisplayed().performClick()
            choose("同步到计划")
            assertEquals(15, v.life.todayJob()!!.minutes)
            choose("撤销上次调整 · 记录雨天窗外的倒影")
            assertEquals(30, v.life.todayJob()!!.minutes)
            println("API ${Build.VERSION.SDK_INT} / ${ui.activity.resources.configuration} / round trip passed")
        } finally {
            ui.runOnIdle { v.logout(true) }
            ui.waitUntil(20000) { !v.busy }
        }
    }

    @Config(sdk = [26, 30, 35, 36], qualifiers = "zh-rCN-w320dp-h640dp-night-xhdpi")
    @Test fun narrowNight() = roundTrip()

    @Config(sdk = [35, 36], qualifiers = "zh-rCN-w740dp-h360dp-land-xhdpi")
    @Test fun shortLandscape() = roundTrip()
}
