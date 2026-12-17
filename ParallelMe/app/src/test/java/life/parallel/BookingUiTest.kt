package life.parallel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "zh-rCN-w320dp-h640dp-night-xhdpi")
class BookingUiTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun narrowLargeTypeKeepsDisabledSlotsUnselected() {
        val candidate = Visit(0, today().plusDays(1), 0, false, "摄影", 200, 20, "昵称")
        val matches = listOf(
            Life().matchSlot(candidate, emptyList()),
            SlotMatch("冲突 · 接待人忙"),
            SlotMatch("已满"),
        )
        ui.setContent {
            var selected by remember { mutableIntStateOf(0) }
            val density = Density(LocalDensity.current.density, 1.3f)
            CompositionLocalProvider(LocalDensity provides density) {
                MaterialTheme {
                    Column(Modifier.padding(horizontal = 19.dp)) {
                        BookingTimes(matches, selected) { selected = it }
                    }
                }
            }
        }
        times.forEach { ui.onNodeWithText(it).assertIsDisplayed() }
        for (label in listOf("已满", "冲突 · 接待人忙")) {
            ui.onNodeWithText(label).assertIsDisplayed().assertIsNotEnabled()
                .performTouchInput { click() }
            ui.onNodeWithText(label).assertIsNotSelected()
            ui.onNodeWithText(times.first()).assertIsSelected()
        }
    }
}
