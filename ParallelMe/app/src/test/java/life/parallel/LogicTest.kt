package life.parallel

import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    @Test
    fun oneMessageManyFields() {
        val p = parse("我想试试摄影师，每周有四个小时，在广州，预算三百元，只做线上，通勤最多四十五分钟", Wish())
        assertEquals(0, p.career)
        assertEquals(300, p.money)
        assertEquals(4.0, p.hours, .01)
        assertTrue(p.online)
        assertEquals(45, p.commute)
        assertEquals("goal", p.next())
    }

    @Test
    fun wordsDoNotChangeCareer() {
        val w = parse("喜欢动手创作", parse("咖啡师", Wish()))
        assertEquals(1, w.career)
        assertEquals(2, parse("我想换成内容创作者", w).career)
    }

    @Test
    fun stayOnBudget() {
        for (c in careers.indices) for (b in listOf(0, 90, 200, 300)) for (dep in
            depths.indices) for (h in listOf(0.5, 1.0, 2.0, 5.0)) {
            val w = Wish(c, h, b, depth = dep)
            val a = schedule(w, emptyList(), "2026-12-16")
            assertEquals(listOf(2, 4, 7)[dep], a.size)
            assertTrue(a.sumOf { it.cost } <= b)
            val weeks =
                a.groupBy {
                    java.time.temporal.ChronoUnit.DAYS.between(
                        java.time.LocalDate.of(2026, 12, 16),
                        java.time.LocalDate.parse(it.day),
                    ) / 7
                }
            weeks.values.forEach { assertTrue(it.sumOf { it.minutes } <= h * 60) }
            if (b == 0) assertTrue(a.all { it.kind == 0 })
        }
    }

    @Test
    fun editsArePreserved() {
        val a = sample()
        val jobs =
            a.jobs.mapIndexed { i, j ->
                when (i) {
                    0 -> j.copy(state = 1)
                    2 -> j.copy(title = "自己的安排", manual = true)
                    else -> j
                }
            }
        val new = schedule(a.wish.copy(hours = 1.0, money = 0), jobs)
        assertTrue(jobs[0] in new && jobs[2] in new)
        assertEquals(4, new.size)
        assertEquals(jobs[1].key, new.first { it.slot == 1 }.key)
    }

    @Test
    fun gemsOnce() {
        val j = Job("画画", 15)
        val life = Life(jobs = listOf(j))
        assertEquals(250, life.complete(j.key).complete(j.key).complete(j.key).gems)
        assertEquals(200, life.complete(j.key, today().plusDays(-1)).gems)
        val a = life.equip(0, 1)
        assertEquals(130, a.gems)
        assertEquals(130, a.equip(0, 1).gems)
        assertEquals(10, a.equip(0, 3).equip(1, 1).gems)
    }

    @Test
    fun limitsAndLedger() {
        val jobs = (0..6).map { Job("任务" + it, 10) }
        val l = jobs.fold(Life(jobs = jobs)) { acc, j -> acc.complete(j.key) }
        assertEquals(550, l.gems)
        val r = Journal("最投入的事", "", "", "很开心")
        assertEquals(580, l.saveReview(r).saveReview(r).gems)
    }

    @Test
    fun subscriptionFees() {
        assertEquals(42, price(1, 1, true))
        assertEquals(1232, price(2, 3, true))
        assertEquals(80, service(800, 1))
        assertEquals(40, service(800, 2))
    }

    @Test
    fun visitRules() {
        val b = Visit(0, today().plusDays(1), 0, false, "看布光", 200, 20, "昵称")
        assertTrue(Life().feasible(b))
        assertFalse(Life().feasible(b.copy(day = today())))
        assertFalse(Life().feasible(b.copy(time = 2)))
        assertFalse(Life().feasible(b.copy(practice = true)))
        assertFalse(Life(visits = listOf(b)).feasible(b.copy(key = id())))
        assertTrue(Life(visits = listOf(b)).feasible(b.copy(time = 1), b.key))
        assertTrue(Life(visits = listOf(b.copy(status = 2))).feasible(b.copy(key = id())))
        val observed = Life(visits = listOf(b.copy(status = 1)))
        assertFalse(observed.feasible(b.copy(key = id(), practice = true)))
        assertTrue(observed.feasible(b.copy(key = id(), practice = true, time = 1)))
        assertFalse(observed.feasible(b.copy(key = id(), practice = true, host = 1)))
    }

    @Test
    fun storyChangesPlan() {
        val l = sample()
        val first = l.jobs.first()
        val diff = l.branch(first, 1)
        assertEquals(15, diff.jobs.first().minutes)
        assertTrue(chapters(diff, today()).any { it.title.contains("倒影") })
        val postpone = l.branch(first, 2)
        assertEquals(today().plusDays(1), postpone.jobs.first().day)
        assertTrue(chapters(postpone, today()).none { it.task?.key == first.key })
        assertTrue(postpone.choices.containsKey(today()))
    }

    @Test
    fun preservesJson() {
        val x = sample().copy(contacts = mapOf(2 to listOf(Message("明天"))))
        assertEquals(x, json.fromJson(json.toJson(x), Life::class.java))
    }

    @Test
    fun endpointGuard() {
        assertTrue(Network.allowed("http://10.0.2.2:8787/guide"))
        assertTrue(Network.allowed("https://example.com/guide"))
        assertFalse(Network.allowed("http://example.com/guide"))
        assertFalse(Network.allowed("https://example.com/guide?key=secret"))
    }
}
