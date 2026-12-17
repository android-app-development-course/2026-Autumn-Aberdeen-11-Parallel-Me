package life.parallel

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Query
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow

// An installation-wide reservation index. All names, notes and receipts stay in the private profile.
const val BOOKING_TABLE_SQL =
    "CREATE TABLE IF NOT EXISTS BookingSlot (resource TEXT NOT NULL, day TEXT NOT NULL, " +
        "slot INTEGER NOT NULL, owner TEXT NOT NULL, visit TEXT NOT NULL, PRIMARY KEY(resource,day,slot))"

@Entity(primaryKeys = ["resource", "day", "slot"])
data class BookingSlot(
    val resource: String,
    val day: String,
    val slot: Int,
    val owner: String,
    val visit: String,
)

// The booking screen never receives another participant’s identity or visit key.
data class Occupied(val resource: String, val day: String, val slot: Int, val ownKey: String)

private const val OCCUPIED =
    "SELECT CASE WHEN resource LIKE 'guest/%' THEN 'guest' ELSE resource END AS resource, " +
        "day, slot, CASE WHEN owner = :owner THEN visit ELSE '' END AS ownKey " +
        "FROM BookingSlot WHERE (owner = :owner OR resource NOT LIKE 'guest/%') "

@Dao
interface BookingDao {
    @Query(OCCUPIED + "AND day BETWEEN :start AND :end")
    fun calendar(owner: String, start: String, end: String): Flow<List<Occupied>>

    @Query(OCCUPIED + "AND day = :day AND slot = :slot")
    suspend fun at(owner: String, day: String, slot: Int): List<Occupied>

    @Insert suspend fun insert(rows: List<BookingSlot>)

    @Query("DELETE FROM BookingSlot WHERE owner=:owner AND visit=:key")
    suspend fun release(owner: String, key: String)

    @Query("DELETE FROM BookingSlot WHERE owner=:owner")
    suspend fun clearOwner(owner: String)
}

class BookingConflict(message: String) : IllegalStateException(message)

// Terms are stored as presented, so edits to the sample roster or future wording don't rewrite history.
data class BookingTerms(
    val version: Int,
    val specialist: String,
    val specialistName: String,
    val hostName: String,
    val plus: Boolean,
    val filming: Boolean,
    val body: String,
)

data class BookingReceipt(
    val terms: BookingTerms,
    val nickname: String,
    val signedAt: Long,
    val hostConfirmedAt: Long,
    val verifiedAt: Long = 0,
    val revokedAt: Long = 0,
    val cancelledAt: Long = 0,
    val completedAt: Long = 0,
    val followUpAt: Long = 0,
)

private val receiptFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    .withZone(ZoneId.of("Asia/Shanghai"))

fun receiptTime(stamp: Long): String = receiptFormat.format(Instant.ofEpochMilli(stamp))

data class FieldOfficer(
    val code: String,
    val name: String,
    val districts: Set<String>,
    val careers: Set<Int>,
)

private val officers = listOf(
    FieldOfficer("01", "周宁", setOf("海珠", "天河"), setOf(0, 1)),
    FieldOfficer("02", "方禾", setOf("海珠", "天河", "番禺"), setOf(0, 1, 2)),
)

data class SlotMatch(val label: String, val officer: FieldOfficer? = null) {
    val available get() = officer != null
}

private fun freeOfficers(h: Host, busy: Set<String>) = officers.filter {
    h.career in it.careers && h.district in it.districts && "officer/${it.code}" !in busy
}

private fun List<Occupied>.busy(day: String, time: Int, except: String): Set<String> =
    filter { it.day == day && it.slot == time && (except.isBlank() || it.ownKey != except) }
        .mapTo(mutableSetOf()) { it.resource }

fun Life.matchSlot(
    record: Visit,
    calendar: List<Occupied>,
    except: String = "",
): SlotMatch {
    val h = hosts.getOrNull(record.host) ?: return SlotMatch("不可约 · 接待人已下线")
    val date = record.day
    if (date <= today() || date > today().plusDays(30)) return SlotMatch("不可约 · 仅开放未来 30 天")
    if (record.host == 3 || record.time !in 0..1) return SlotMatch("已满")
    val occupied = calendar.busy(date, record.time, except)
    if ("guest" in occupied || visits.any {
            it.status != 2 && it.key != except && it.day == date && it.time == record.time
        }) return SlotMatch("冲突 · 你已有安排")
    if ("host/${record.host}" in occupied) return SlotMatch("冲突 · 接待人忙")
    if (!feasible(record, except)) return SlotMatch("不可约 · 请选同职业观察结束后的时段")
    val officer = freeOfficers(h, occupied).firstOrNull()
        ?: return SlotMatch("不可约 · 暂无空闲专员")
    return SlotMatch("可约", officer)
}

// Try other times on the chosen day first, then later days, then earlier dates still in range.
fun Life.alternative(record: Visit, calendar: List<Occupied>, except: String = ""): Visit? {
    val dates = (1..30).map { today().plusDays(it) }.sortedBy { it < record.day }
    for (date in dates) for (time in 0..1) {
        if (date == record.day && time == record.time) continue
        val option = record.copy(day = date, time = time)
        if (matchSlot(option, calendar, except).available) return option
    }
    return null
}

fun Visit.termsFor(officer: FieldOfficer, plus: Boolean, version: Int): BookingTerms {
    val h = hosts[host]
    val body = buildString {
        appendLine("${careers[h.career]} · ${if (practice) "亲身体验" else "真人观察"}")
        appendLine("$day   ${times[time]}（120 分钟）")
        appendLine("广州 · ${h.district} · ${h.studio}")
        appendLine("接待人 ${h.name}   /   现场专员 ${officer.name}")
        appendLine(if (plus) "Plus 含现场核对和专属跟进。" else "含基础现场核对。")
        appendLine("本次目标 · ${goal.trim()}")
        appendLine("体验费 ¥$cost + 服务费 ¥$fee，共 ¥${cost + fee}。会籍及交通另计。")
        appendLine(if (practice) "仅在接待人指导下练习，随时可停止。" else "只观察，不操作设备，可随时停止。")
        appendLine(if (filming) "允许模拟拍摄，可在详情撤回。禁止拍摄客户。" else "未授权拍摄。")
        appendLine("体验前可在订单中免费取消或改期。改期需重新签署，失败保留原约。")
        appendLine("如需帮助，请暂停体验，向现场专员说明情况。详情页可查看模拟求助指引。")
        append("仅供课程模拟，无真实联系、付款、签约、用工或保险效力。")
    }
    return BookingTerms(version, officer.code, officer.name, h.name, plus, filming, body)
}

fun Visit.signBooking(terms: BookingTerms, prior: Visit?): Visit {
    val receipt = BookingReceipt(terms, signed.trim(), System.currentTimeMillis(), System.currentTimeMillis())
    return copy(
        goal = goal.trim(), signed = signed.trim(), ready = false,
        receipts = prior?.receipts.orEmpty() + receipt,
    )
}

val Visit.receipt get() = receipts?.lastOrNull()

fun Visit.updateReceipt(change: (BookingReceipt) -> BookingReceipt): Visit {
    val last = receipt ?: return this
    return copy(receipts = receipts.orEmpty().dropLast(1) + change(last))
}

fun Visit.revokeFilming() =
    copy(filming = false).updateReceipt { it.copy(revokedAt = System.currentTimeMillis()) }

fun Visit.cancelBooking() =
    copy(status = 2).updateReceipt { it.copy(cancelledAt = System.currentTimeMillis()) }

fun Visit.verifyArrival() =
    copy(ready = true).updateReceipt { it.copy(verifiedAt = System.currentTimeMillis()) }

fun Visit.finishBooking(text: String) =
    copy(status = 1, note = text.trim()).updateReceipt { it.copy(completedAt = System.currentTimeMillis()) }

fun Visit.requestFollowUp(): Visit {
    val last = receipt ?: return this
    if (status != 1 || !last.terms.plus || last.followUpAt != 0L) return this
    return updateReceipt { it.copy(followUpAt = System.currentTimeMillis()) }
}

private fun Visit.rows(owner: String, officer: String) =
    listOf("guest/$owner", "host/$host", "officer/$officer").map {
        BookingSlot(it, day, time, owner, key)
    }

// Run once for previously installed profiles in the database upgrade transaction.
// Legacy collisions retain both private orders. Only one can hold a slot, both must review terms.
suspend fun backfillSlots(db: Archive, owner: String, life: Life) {
    val dao = db.slots()
    for (b in life.visits) {
        if (b.status == 2 || b.day < today() || b.host !in hosts.indices || b.time !in 0..1) continue
        val busy = dao.at(owner, b.day, b.time).busy(b.day, b.time, "")
        if ("guest" in busy || "host/${b.host}" in busy) continue
        val free = freeOfficers(hosts[b.host], busy)
        val officer = if (b.receipt == null) free.firstOrNull()
            else free.find { it.code == b.receipt?.terms?.specialist }
        if (officer != null) dao.insert(b.rows(owner, officer.code))
    }
}

// Called inside the SAME Room transaction as the profile write. A failed replacement restores
// the original three slots and agreement. A completed demo keeps its slot through the stated date.
suspend fun syncSlots(db: Archive, owner: String, before: Life, next: Life) {
    val dao = db.slots()
    val old = before.visits.associateBy { it.key }
    for (previous in before.visits) {
        if (next.visits.none { it.key == previous.key }) dao.release(owner, previous.key)
    }
    for (b in next.visits) {
        val prior = old[b.key]
        if (prior == b) continue
        if (b.status == 2) {
            if (prior?.status != 0) throw BookingConflict("预约状态已变化，请重新查看")
            dao.release(owner, b.key)
            continue
        }
        val receipt = b.receipt
        if (prior != null && prior.receipts.orEmpty().size == b.receipts.orEmpty().size) {
            if (prior.copy(ready = b.ready, filming = b.filming, status = b.status, note = b.note,
                    receipts = b.receipts) != b || (!prior.filming && b.filming))
                throw BookingConflict("条款发生变化，请重新签署")
            if (prior.ready != b.ready || prior.status != b.status) {
                if (prior.status != 0 || receipt == null || receipt.verifiedAt <= 0 || !b.ready)
                    throw BookingConflict("请先签署协议并完成专员核验")
                if (b.status == 1 && (b.note.isBlank() || receipt.completedAt <= 0))
                    throw BookingConflict("请先填写体验心得")
            }
            continue
        }
        if (prior != null && prior.status != 0) throw BookingConflict("预约状态已变化，请重新查看")
        val except = prior?.key.orEmpty()
        val match = before.matchSlot(b, dao.at(owner, b.day, b.time), except)
        val officer = match.officer ?: throw BookingConflict("${match.label}，请另选时段")
        val terms = b.termsFor(officer, before.member == 2, prior?.receipts.orEmpty().size + 1)
        if (receipt == null || terms != receipt.terms || receipt.nickname != b.signed ||
            b.signed.isBlank() || b.goal.isBlank() || receipt.signedAt <= 0 ||
            receipt.hostConfirmedAt <= 0 || b.status != 0 || b.ready ||
            b.receipts.orEmpty().dropLast(1) != prior?.receipts.orEmpty())
            throw BookingConflict("匹配或条款已变化，请重新核对并签署")
        if (prior != null) dao.release(owner, b.key)
        dao.insert(b.rows(owner, officer.code))
    }
}
