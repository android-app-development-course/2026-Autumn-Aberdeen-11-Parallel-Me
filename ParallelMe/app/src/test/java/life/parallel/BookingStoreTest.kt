package life.parallel

import androidx.room.Room
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BookingStoreTest {
    private lateinit var db: Archive
    private val day = today().plusDays(1)
    private val empty = Life(tier = 1, until = today().plusDays(30))

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), Archive::class.java)
            .allowMainThreadQueries().build()
    }

    @After fun close() { db.close() }

    private fun signed(host: Int = 0, time: Int = 0, old: Visit? = null): Visit {
        val price = hosts[host].cost
        val b = Visit(host, day, time, false, "写下观察", price, price / 10, "匿名",
            key = old?.key ?: id())
        val match = empty.matchSlot(b, emptyList())
        return b.signBooking(b.termsFor(match.officer!!, false, old?.receipts.orEmpty().size + 1), old)
    }

    private suspend fun commit(owner: String, after: Visit, before: Visit? = null) {
        db.withTransaction {
            syncSlots(
                db, owner, empty.copy(visits = listOfNotNull(before)),
                empty.copy(visits = listOf(after)),
            )
        }
    }

    @Test
    fun simultaneousClaimsAllowExactlyOneAndHideOtherProfiles() = runBlocking {
        val requests = listOf("owner-a", "owner-b").map { owner ->
            async(Dispatchers.IO) {
                try {
                    commit(owner, signed())
                    owner
                } catch (_: BookingConflict) { null }
            }
        }
        val winner = requests.awaitAll().filterNotNull().single()
        val rows = db.slots().at(winner, day, 0)
        assertEquals(3, rows.size)
        assertEquals(1, rows.map { it.ownKey }.distinct().size)
        val others = db.slots().calendar("observer", day, day).first()
        assertEquals(2, others.size)
        assertTrue(others.none { it.ownKey.isNotEmpty() || it.resource.contains(winner) })
        db.slots().clearOwner(winner)
        assertTrue(db.slots().at(winner, day, 0).isEmpty())
    }

    @Test
    fun failedRescheduleAndStorageRollbackPreserveOriginalUntilCancellation() = runBlocking {
        val original = signed()
        val moved = signed(time = 1, old = original)
        val blocker = signed(time = 1)
        commit("A", original)
        commit("B", blocker)
        assertTrue(runCatching { commit("A", moved, original) }.exceptionOrNull() is BookingConflict)
        assertEquals(3, db.slots().at("A", day, 0).count { it.ownKey == original.key })
        commit("B", blocker.cancelBooking(), blocker)
        assertTrue(db.slots().at("B", day, 1).isEmpty())
        val failure = runCatching {
            db.withTransaction {
                syncSlots(db, "A", empty.copy(visits = listOf(original)), empty.copy(visits = listOf(moved)))
                error("simulated failure writing private receipt")
            }
        }
        assertEquals("simulated failure writing private receipt", failure.exceptionOrNull()?.message)
        assertEquals(3, db.slots().at("A", day, 0).size)
        assertTrue(db.slots().at("A", day, 1).isEmpty())
        commit("A", moved, original)
        assertTrue(db.slots().at("A", day, 0).isEmpty())
        assertEquals(3, db.slots().at("A", day, 1).size)
        commit("A", moved.cancelBooking(), moved)
        assertTrue(db.slots().at("A", day, 1).isEmpty())
    }

    @Test
    fun staleSpecialistRequiresReviewAndUnsignedVisitCannotBegin() = runBlocking {
        val first = signed()
        val second = signed(host = 1)
        commit("A", first)
        assertTrue(runCatching { commit("B", second) }.exceptionOrNull() is BookingConflict)
        val match = empty.matchSlot(second, db.slots().at("B", day, 0))
        val reviewed = second.signBooking(second.termsFor(match.officer!!, false, 1), null)
        commit("B", reviewed)
        assertTrue(runCatching { commit("B", reviewed.finishBooking("心得"), reviewed) }
            .exceptionOrNull() is BookingConflict)
        val verified = reviewed.verifyArrival()
        commit("B", verified, reviewed)
        commit("B", verified.finishBooking("心得"), verified)
        assertEquals(3, db.slots().at("B", day, 0).count { it.ownKey == reviewed.key })
        assertTrue(runCatching { commit("C", signed(time = 1).copy(receipts = null)) }
            .exceptionOrNull() is BookingConflict)
    }

    @Test
    fun migratedVisitsNeverInventConsentOrOverwriteAnotherOwner() = runBlocking {
        val original = signed().copy(receipts = null)
        val legacy = empty.copy(visits = listOf(original))
        db.withTransaction {
            backfillSlots(db, "A", legacy)
            backfillSlots(db, "B", legacy)
            backfillSlots(db, "A", legacy)
        }
        assertEquals(3, db.slots().at("A", day, 0).size)
        assertTrue(db.slots().at("B", day, 0).none { it.ownKey.isNotEmpty() })
        assertTrue(runCatching { commit("A", original.verifyArrival(), original) }
            .exceptionOrNull() is BookingConflict)
        val accepted = signed(old = original)
        commit("A", accepted, original)
        assertEquals(3, db.slots().at("A", day, 0).size)
        db.withTransaction { syncSlots(db, "A", empty.copy(visits = listOf(accepted)), empty) }
        assertTrue(db.slots().at("A", day, 0).isEmpty())
    }
}
