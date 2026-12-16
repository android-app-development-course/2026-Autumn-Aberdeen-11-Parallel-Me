package life.parallel

import android.graphics.Bitmap
import android.graphics.Canvas
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

fun Bitmap.save(name: String) {
    val file = File("build/visuals/$name.png")
    file.parentFile?.mkdirs()
    file.outputStream().use { compress(Bitmap.CompressFormat.PNG, 100, it) }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtTest {
    @Test
    fun styles() {
        val b = Bitmap.createBitmap(1000, 780, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(0xfff8ebd1.toInt())
        repeat(15) { i ->
            c.save()
            c.translate((i % 5) * 200f, (i / 5) * 260f)
            Ink(c)
                .doll(
                    Look(
                        i % 14,
                        i % 8,
                        i % 6,
                        i % 6,
                        i % 4,
                        i % 4,
                        i % 4,
                        i % 4,
                        i % 6,
                        i % 5,
                        i % 6,
                    )
                )
            c.restore()
        }
        b.save("styles")
        val grid = Bitmap.createBitmap(1024, 576, Bitmap.Config.ARGB_8888)
        val g = Canvas(grid)
        repeat(16) { i ->
            g.save()
            g.translate((i % 4) * 256f, (i / 4) * 144f)
            g.clipRect(0, 0, 256, 144)
            sceneFrame(
                g,
                landscape(i),
                i,
                Look(hair = i % 14, shirt = i % 6),
                .3f,
                0,
                when (i) {
                    5 -> 1
                    9 -> 2
                    else -> 0
                },
            )
            g.restore()
        }
        grid.save("worlds")
    }
}
