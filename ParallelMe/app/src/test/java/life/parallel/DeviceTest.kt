package life.parallel

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "zh-rCN-w400dp-h840dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DeviceTest {
    @Test
    fun canvas() {
        android.graphics.Bitmap.createBitmap(50, 50, android.graphics.Bitmap.Config.ARGB_8888)
    }
}
