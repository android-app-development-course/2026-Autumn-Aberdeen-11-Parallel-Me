package life.parallel

import org.junit.Assert.*
import org.junit.Test

class BookingTest {
    private val day = today().plusDays(3)
    private val visit = Visit(0, day, 0, false, "观察逆光", 200, 20, "小禾")
    private val open = Life()

    @Test
    fun labelsSeparateFullConflictAndClosed() {
        assertEquals("已满", open.matchSlot(visit.copy(time = 2), emptyList()).label)
        assertEquals("已满", open.matchSlot(visit.copy(host = 3), emptyList()).label)
        assertTrue(open.matchSlot(visit.copy(day = today()), emptyList()).label.startsWith("不可约"))
        assertTrue(open.matchSlot(visit.copy(day = today().plusDays(30)), emptyList()).available)
        assertFalse(open.matchSlot(visit.copy(day = today().plusDays(31)), emptyList()).available)
        val mine = open.copy(visits = listOf(visit))
        assertTrue(mine.matchSlot(visit.copy(host = 1, key = id()), emptyList()).label.startsWith("冲突"))
        assertTrue(mine.matchSlot(visit, emptyList(), visit.key).available)
    }

    @Test
    fun reassignmentAndAlternativesRespectCareerAndDistrict() {
        val first = open.matchSlot(visit, emptyList()).officer!!
        val partial = listOf(Occupied("officer/${first.code}", day, 0, ""))
        val second = open.matchSlot(visit, partial).officer!!
        assertNotEquals(first.code, second.code)
        assertTrue(hosts[visit.host].district in second.districts)
        assertTrue(hosts[visit.host].career in second.careers)
        val full = partial + Occupied("officer/${second.code}", day, 0, "")
        assertTrue(open.matchSlot(visit, full).label.contains("专员"))
        val suggested = open.alternative(visit, full)!!
        assertEquals(day, suggested.day)
        assertEquals(1, suggested.time)
        val closed = full + Occupied("host/0", day, 1, "")
        assertEquals(day.plusDays(1), open.alternative(visit, closed)!!.day)
        assertFalse(open.matchSlot(visit.copy(host = 2), listOf(full.last())).available)
    }

    @Test
    fun practiceStartsOnlyAfterCompletedObservationInTheSameCareer() {
        val practice = visit.copy(practice = true, key = id())
        val observed = open.copy(visits = listOf(visit.copy(status = 1)))
        assertFalse(open.matchSlot(practice.copy(time = 1), emptyList()).available)
        assertFalse(observed.matchSlot(practice.copy(day = day.plusDays(-1)), emptyList()).available)
        assertFalse(observed.matchSlot(practice, emptyList()).available)
        assertFalse(observed.matchSlot(practice.copy(host = 1, time = 1), emptyList()).available)
        assertTrue(observed.matchSlot(practice.copy(time = 1), emptyList()).available)
        assertTrue(observed.matchSlot(practice.copy(day = day.plusDays(1)), emptyList()).available)
    }

    @Test
    fun agreementKeepsSeparateEventsAndPreviousVersions() {
        val officer = open.matchSlot(visit, emptyList()).officer!!
        val filming = visit.copy(filming = true)
        val v1 = filming.signBooking(filming.termsFor(officer, false, 1), null)
        assertFalse(v1.ready)
        assertTrue(v1.receipt!!.hostConfirmedAt > 0L)
        assertFalse(v1.receipt!!.terms.body.contains("专属跟进"))
        val revoked = v1.revokeFilming()
        val later = revoked.copy(time = 1)
        val v2 = later.signBooking(later.termsFor(officer, true, 2), revoked)
        assertFalse(v2.filming)
        assertTrue(v2.receipt!!.terms.body.contains("未授权拍摄"))
        assertTrue(v2.receipt!!.terms.body.contains("专属跟进"))
        assertTrue(v2.receipts!!.first().revokedAt > 0L)
        assertEquals(2, v2.receipts!!.size)
        assertFalse(v2.ready)
        val done = v2.verifyArrival().finishBooking("看见不同光位")
        assertTrue(done.receipt!!.verifiedAt > 0L)
        assertTrue(done.receipt!!.completedAt > 0L)
        assertTrue(done.requestFollowUp().receipt!!.followUpAt > 0L)
        val standard = v1.verifyArrival().finishBooking("记录")
        assertEquals(standard, standard.requestFollowUp())
        assertEquals(done, json.fromJson(json.toJson(done), Visit::class.java))
        assertTrue(v2.cancelBooking().receipt!!.cancelledAt > 0L)
    }
}
