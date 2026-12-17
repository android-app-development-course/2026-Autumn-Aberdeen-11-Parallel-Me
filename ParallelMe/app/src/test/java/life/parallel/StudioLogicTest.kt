package life.parallel

import org.junit.Assert.*
import org.junit.Test

class StudioLogicTest {
    @Test
    fun homeFollowsTodaysOpenTaskThenJournal() {
        val day = "2026-12-18"
        val first = Job("找出三种摄影用光", 30, day)
        val other = Job("咖啡旧任务", 20, day, career = 1)
        val second = Job("整理照片", 15, day)
        val life = Life(jobs = listOf(other, first.copy(state = 2), first, second))
        assertEquals("chat", Life().homeSummary(day).route)
        assertEquals("plan", life.homeSummary("2026-12-19").route)
        val task = life.homeSummary(day)
        assertEquals("story", task.route)
        assertEquals(first.title, task.title)
        assertEquals(2, task.total)
        assertTrue(task.label.contains("30 分钟"))
        val revised = life.copy(jobs = listOf(first.copy(title = "雨天随拍", minutes = 15)))
        assertEquals("雨天随拍", revised.homeSummary(day).title)
        assertTrue(revised.homeSummary(day).label.contains("15 分钟"))
        val one = life.copy(jobs = listOf(first.copy(state = 1), second))
        assertEquals(second.title, one.homeSummary(day).title)
        assertEquals(1, one.homeSummary(day).done)
        assertEquals("journal", one.complete(second.key, day).homeSummary(day).route)
    }

    @Test
    fun oneCheckoutForTheWholePreviewWithNoRepeatCharge() {
        val d = Life()
        val preview = d.look.tryOn(0, 1).tryOn(1, 1)
        assertEquals(1, preview.shirt)
        assertEquals(1, preview.pants)
        assertEquals(110, d.unowned(preview).sumOf { it.item.price })
        assertEquals(200, d.gems)
        assertEquals(0, d.look.shirt)
        val dressed = d.equipOutfit(preview)
        assertEquals(90, dressed.gems)
        assertEquals(-110, dressed.trades.first().amount)
        assertEquals(d.trades.size + 1, dressed.trades.size)
        assertTrue(dressed.unowned(preview).isEmpty())
        assertEquals(dressed, dressed.equipOutfit(preview))
        val changed = dressed.equipOutfit(d.look).equipOutfit(preview)
        assertEquals(dressed, changed)
        assertEquals(45, dressed.equipOutfit(preview.tryOn(2, 1)).gems)
    }

    @Test
    fun dressDoesNotChargeForHiddenPantsAndOverBudgetIsAtomic() {
        val d = Life()
        val trial = d.look.tryOn(1, 3).tryOn(0, DRESS)
        assertEquals(0, trial.pants)
        assertEquals(120, d.unowned(trial).sumOf { it.item.price })
        assertEquals(80, d.equipOutfit(trial).gems)
        assertEquals(0, trial.tryOn(1, 2).shirt)
        assertEquals(50, d.unowned(trial.tryOn(1, 2)).sumOf { it.item.price })
        val exact = trial.tryOn(2, 4) // bag 80 + dress 120
        assertEquals(200, d.unowned(exact).sumOf { it.item.price })
        assertEquals(0, d.equipOutfit(exact).gems)
        val tooMuch = trial.tryOn(2, 5) // headphones 95 + dress 120
        assertEquals(200 + 15, d.unowned(tooMuch).sumOf { it.item.price })
        assertSame(d, d.equipOutfit(tooMuch))
    }

    @Test
    fun styleFiltersCombineAndCanBeCleared() {
        val long = setOf(HairFilter.LONG)
        val combination = long.toggleHair(HairFilter.WAVY)
        assertEquals(listOf(7, 12), combination.matchingStyles())
        val switched = combination.toggleHair(HairFilter.SHORT)
        assertFalse(HairFilter.LONG in switched)
        assertTrue(2 in switched.matchingStyles())
        assertFalse(12 in switched.matchingStyles())
        assertEquals(hairstyles.indices.toList(), long.toggleHair(HairFilter.LONG).matchingStyles())
    }

    @Test
    fun lookIsBackwardCompatibleAndProportionsStayBounded() {
        val original = json.fromJson("""{"hair":1,"shirt":2}""", Look::class.java)
        assertEquals(1f, original.eyeScale, .001f)
        assertEquals(1f, original.headX, .001f)
        assertEquals(1f, original.headY, .001f)
        for (size in listOf(-9f, -1f, 0f, 1f, 9f)) {
            val preview = original.copy(faceWidth = -size, faceLength = size, eyeSize = size)
            assertEquals(preview, json.fromJson(json.toJson(preview), Look::class.java))
            assertTrue(preview.headX in .92f..1.08f)
            assertTrue(preview.headY in .92f..1.08f)
            assertTrue(73f - 16f * preview.eyeScale >= 55f)
            assertTrue(127f + 16f * preview.eyeScale <= 145f)
            assertTrue(105f + 16f * preview.eyeScale <= 123f)
        }
    }
}
