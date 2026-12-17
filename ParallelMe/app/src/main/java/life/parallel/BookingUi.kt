package life.parallel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.catch

@Composable
internal fun bookingCalendar(): List<Occupied>? {
    val v = vm
    val owner = v.user
    val start = today()
    var failed by remember(owner) { mutableStateOf(false) }
    var retry by remember(owner) { mutableIntStateOf(0) }
    val source = remember(owner, start, retry) {
        Archive.open(v.app).slots().calendar(owner, start, start.plusDays(30))
            .catch { failed = true }
    }
    val result by source.collectAsState(initial = null)
    if (failed) {
        Hint("暂时无法核对本机排班。")
        Link("重新加载排班") {
            failed = false
            retry++
        }
        return null
    }
    return result
}

/** Put the status below the time range, so it remains legible with large system fonts. */
@Composable
internal fun BookingTimes(
    matches: List<SlotMatch>,
    slot: Int,
    select: (Int) -> Unit,
) {
    Column(fill.selectableGroup(), tinyGap) {
        matches.forEachIndexed { index, match ->
            val selected = index == slot && match.available
            val edge = if (selected) palette.primary else palette.outlineVariant
            Row(
                fill.clip(little)
                    .background(if (selected) palette.surfaceVariant else palette.surface)
                    .border(if (selected) 2.dp else 1.dp, edge, little)
                    .selectable(
                        selected = selected, enabled = match.available, role = Role.RadioButton,
                    ) { select(index) }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                space,
                mid,
            ) {
                RadioButton(selected, onClick = null, enabled = match.available)
                Column(Modifier.weight(1f)) {
                    T(times[index], 16, true, if (match.available) palette.onSurface else palette.onSurfaceVariant)
                    T(
                        if (selected) "已选 · 专员 ${match.officer?.name}" else match.label,
                        14, selected, if (selected) palette.primary else palette.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BookingReceipts(visit: Visit) {
    var show by remember(visit.key) { mutableStateOf<BookingReceipt?>(null) }
    val current = visit.receipt ?: return
    Panel {
        Label("模拟协议   /   v${current.terms.version}   ·   北京时间")
        T("${current.nickname} 已签署", 16, true)
        Hint(receiptTime(current.signedAt))
        T("${current.terms.hostName} 已模拟确认接待", 15)
        Hint(receiptTime(current.hostConfirmedAt))
        visit.receipts.orEmpty().asReversed().forEach { r ->
            val label = if (r == current) "查看协议与回执" else "历史版本"
            Link("$label   v${r.terms.version}") { show = r }
        }
    }
    show?.let { r ->
        Pop("模拟协议  v${r.terms.version}", { show = null }) {
            Label("课程模拟   /   ${if (current != r) "历史版本，已替换" else if (visit.status == 2) "已取消" else "签署时的条款"}")
            T(r.terms.body)
            T("模拟回执 · 北京时间", 17, true)
            fun time(stamp: Long) = receiptTime(stamp)
            Hint("体验者 ${r.nickname} 已签署\n${time(r.signedAt)}")
            Hint("接待人 ${r.terms.hostName} 已确认\n${time(r.hostConfirmedAt)}")
            if (r.verifiedAt > 0)
                Hint("现场专员 ${r.terms.specialistName} 已核验\n${time(r.verifiedAt)}")
            else Hint("本版无专员到场核验记录")
            if (r.revokedAt > 0) Hint("已撤回拍摄授权\n${time(r.revokedAt)}")
            if (r.completedAt > 0) Hint("已模拟完成\n${time(r.completedAt)}")
            if (r.followUpAt > 0) Hint("已生成 Plus 模拟跟进\n${time(r.followUpAt)}")
            if (r.cancelledAt > 0) Hint("已取消预约\n${time(r.cancelledAt)}")
            Act("返回详情", light = true) { show = null }
        }
    }
}
