package life.parallel

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IntegrationTest {
    @Test
    fun realGuide() {
        assumeTrue(System.getenv("PM_LIVE_TESTS") == "1")
        val text = "想试试摄影师，在广州，每周四小时，预算三百元"
        val input = parse(text, Wish())
        val result = runBlocking {
            Network.guide("http://127.0.0.1:8787/guide", listOf(Message(text, true)), input, 0)
        }
        println("Qwen response " + result.second)
        assertTrue(result.second.isNotBlank())
        assertEquals(0, result.first.career)
        assertEquals(300, result.first.money)
    }

    @Test
    fun publicContext() {
        assumeTrue(System.getenv("PM_LIVE_TESTS") == "1")
        val x = runBlocking { Network.context(Wish(), today()) }
        println("Context: $x")
        assertEquals("广州", x.city)
        assertEquals(today(), x.day)
        if (x.weather == "") assertFalse(x.rain)
    }
}
