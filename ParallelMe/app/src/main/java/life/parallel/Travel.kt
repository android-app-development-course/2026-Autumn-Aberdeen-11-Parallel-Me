package life.parallel

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.LocalDate

fun hostLook(i: Int) =
    listOf(
        Look(hair = 11, tone = 1, shirt = 1, extra = 1),
        Look(hair = 1, shirt = 2, tone = 2, extra = 2),
        Look(hair = 5, tone = 5, shirt = 4),
        Look(hair = 9, tone = 0, shirt = 5),
    )[i]

@Composable
fun Journey() {
    val d = data
    val v = vm
    val c = d.wish.career
    Page {
        Head("IN REAL LIFE", "现实旅程", "本机模拟预约 · 不联系真人，不产生扣费或保单。")
        Scene(workScenes[c], d.look, fill.aspectRatio(2f).clip(round), c)
        Panel {
            Label("${careers[c]}    /    探索进度")
            val steps = listOf("聊出一份计划", "在城市里预演", "真人观察", "亲身体验", "记录与复盘")
            val status =
                listOf(
                    d.jobs.isNotEmpty(),
                    c in d.rehearsed,
                    d.observed(c),
                    d.visits.any { it.practice && it.status == 1 && hosts[it.host].career == c },
                    d.reviews.isNotEmpty(),
                )
            steps.forEachIndexed { i, label ->
                Row(
                    fill
                        .clip(little)
                        .clickable {
                            when (i) {
                                0 -> v.go("chat")
                                1 -> {
                                    if (d.jobs.isEmpty()) v.go("draft")
                                    else {
                                        v.day = today()
                                        v.go("story")
                                    }
                                }
                                2,
                                3 ->
                                    if (i == 3 && !d.observed(c)) v.say("先完成该职业的观察并记录心得")
                                    else {
                                        v.practice = i == 3
                                        v.go("hosts")
                                    }
                                else -> v.go("reviews")
                            }
                        }
                        .padding(vertical = 7.dp),
                    space,
                    mid,
                ) {
                    Box(
                        Modifier.size(34.dp)
                            .background(
                                if (status[i]) Forest else palette.surfaceVariant,
                                CircleShape,
                            ),
                        Alignment.Center,
                    ) {
                        T(
                            if (status[i]) "✓" else (i + 1).toString(),
                            14,
                            true,
                            if (status[i]) Color.White else palette.onSurface,
                        )
                    }
                    T(label, 16, true, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        }
        Act("去认识接待人") {
            v.practice = false
            v.go("hosts")
        }
        Section("我的约定", "查看订单") { v.go("orders") }
        if (d.visits.isEmpty()) Hint("还没有约定。可以先逛逛，再决定要不要尝试。")
        d.visits.forEach { b -> VisitCard(b) }
        Panel {
            T("需要暂停吗？", 16, true)
            Hint("可以随时取消或改期。跟进、联系与保障均为演示，本应用不提供真实线下服务。")
        }
    }
}

@Composable
fun VisitCard(b: Visit) {
    val v = vm
    val h = hosts[b.host]
    Panel(
        click = {
            v.booking = b
            v.go("visit")
        }
    ) {
        Label(listOf("已预约", "已完成", "已取消")[b.status] + if (b.practice) "  /  亲身体验" else "  /  真人观察")
        T(h.studio + " · " + h.name, 17, true)
        Hint("${b.day}   ${times[b.time]}    ¥${b.cost+b.fee}")
        if (b.note != "") T(b.note, 14)
        Link(if (b.status == 0) "查看与管理  →" else "查看详情  →") {
            v.booking = b
            v.go("visit")
        }
    }
}

@Composable
fun Hosts() {
    val v = vm
    val d = data
    var filter by remember { mutableIntStateOf(if (v.practice) d.wish.career + 1 else 0) }
    var only by remember { mutableStateOf(false) }
    Page {
        Head("GUANGZHOU", if (v.practice) "预约亲身体验" else "认识接待人", "广州试点 · 以下人物与场次均为示例。")
        Choices(listOf("全部") + careers, filter) { filter = it }
        CheckLine("只看可预约场次", only) { only = it }
        hosts.forEachIndexed { i, h ->
            val ok = i != 3 && (!v.practice || d.observed(h.career))
            if ((filter == 0 || h.career == filter - 1) && (ok || !only)) {
                Panel(
                    click = {
                        v.host = i
                        v.go("host")
                    }
                ) {
                    Row(fill, space, mid) {
                        Portrait(
                            hostLook(i),
                            Modifier.size(66.dp).background(Peach, CircleShape),
                            true,
                        )
                        Column(Modifier.weight(1f)) {
                            T(h.name + " · " + careers[h.career], 17, true)
                            Hint("广州 · ${h.district}   ${h.studio}")
                        }
                    }
                    T(h.line)
                    Label(
                        if (ok) "¥${if(v.practice)h.cost*3/2 else h.cost} / 场  ·  查看详情  →"
                        else if (i == 3) "暂时约满" else "请先完成观察"
                    )
                }
            }
        }
    }
}

@Composable
fun Person() {
    val v = vm
    val d = data
    val h = hosts[v.host]
    Page {
        Scene(workScenes[h.career], hostLook(v.host), fill.aspectRatio(1.8f).clip(round), h.career)
        Head("示例接待人  /  广州 · ${h.district}", h.name + " · " + careers[h.career], h.studio)
        T(h.line, 17, true)
        Panel {
            T("开放 10:00 – 18:00", 16, true)
            Hint("每场 2 小时。仅开放未来 30 天的示例场次。观察时不操作设备，不拍摄客户，不接触隐私资料。")
            Link("预约前沟通  →") { v.go("contact") }
        }
        listOf("预约观察", "预约实践").forEachIndexed { i, s ->
            val allowed = v.host != 3 && (i == 0 || d.observed(h.career))
            Act(
                if (v.host == 3) "暂时约满"
                else if (!allowed) "完成观察后解锁实践" else "$s   ¥${if(i==0)h.cost else h.cost*3/2}",
                light = i == 1,
                enabled = allowed,
            ) {
                v.practice = i == 1
                v.booking = null
                v.resume = false
                v.go("book")
            }
        }
    }
}

@Composable
fun Talk() {
    val v = vm
    val d = data
    val h = hosts[v.host]
    var s by remember { mutableStateOf("") }
    var call by remember { mutableStateOf(false) }
    val camera = rememberLauncherForActivityResult(TakePicturePreview()) { v.say("预览已结束，没有上传照片") }
    Page {
        Head("LOCAL DEMO", h.name + " · 预约沟通", "本机模拟对话，不会向他人发送内容。")
        Panel { T("你好！你最想了解${careers[h.career]}工作的哪一部分？") }
        d.contacts[v.host].orEmpty().forEach { m ->
            Panel(bg = if (m.mine) palette.surfaceVariant else palette.surface) { T(m.text) }
        }
        Field(s, "输入想了解的问题") { s = it }
        Act("发送", enabled = s.isNotBlank()) {
            val reply =
                when {
                    Regex("钱|费用|价格").containsMatchIn(s) -> "观察场次 ¥${h.cost}，服务费另计。"
                    Regex("拍|录像").containsMatchIn(s) -> "请提前询问并单独取得许可，不能拍摄客户。"
                    else -> "可以先来${h.studio}看一看。早上十点和下午两点有示例场次，提前写下想观察的事吧。"
                }
            v.save(
                d.copy(
                    contacts =
                        d.contacts +
                            (v.host to
                                (d.contacts[v.host].orEmpty() + Message(s, true) + Message(reply)))
                )
            )
            s = ""
        }
        Link("模拟视频沟通") { call = true }
    }
    if (call)
        Pop("视频沟通 · 演示", { call = false }) {
            Portrait(hostLook(v.host), fill.height(190.dp), animated = true)
            Hint("仅显示示例接待人。可打开系统相机查看本机画面，不建立视频连接。")
            Act("打开本机相机预览") { runCatching { camera.launch(null) }.onFailure { v.say("设备没有可用相机") } }
            Act("结束", light = true) { call = false }
        }
}

@Composable
fun Book() {
    val d = data
    val v = vm
    val b = v.booking
    val h = hosts[v.host]
    val prior = b?.takeIf { x -> d.visits.any { it.key == x.key } }
    var day by remember { mutableStateOf(b?.day ?: today().plusDays(1)) }
    var slot by remember { mutableIntStateOf(b?.time ?: 0) }
    val note =
        d.visits
            .firstOrNull { it.status == 1 && !it.practice && hosts[it.host].career == h.career }
            ?.note
    var what by remember {
        mutableStateOf(b?.goal ?: if (v.practice) note.orEmpty() else d.wish.goal)
    }
    var sign by remember { mutableStateOf(b?.signed ?: "") }
    var consent by remember { mutableStateOf(b != null && prior == null && b.ready) }
    var insure by remember { mutableStateOf(consent) }
    var filming by remember { mutableStateOf(b?.filming ?: false) }
    var more by remember { mutableStateOf(false) }
    val price = if (v.practice) h.cost * 3 / 2 else h.cost
    val fee = prior?.fee ?: service(price, d.member)
    val record =
        Visit(v.host, day, slot, v.practice, what, price, fee, sign, filming, key = b?.key ?: id())
    val allowed = d.feasible(record, prior?.key ?: "")
    val cross = d.wish.city != "广州"
    val eligible = d.member == 2 || (!cross && d.member == 1) || prior != null
    val over = price + fee > d.wish.money
    Page {
        Head(
            "演示预约   /   " + h.studio,
            if (prior != null) "调整场次" else if (v.practice) "亲身体验" else "真人观察",
            "仅限广州示例场次，单次 2 小时。",
        )
        if (v.practice && note != null)
            Panel {
                Label("上次观察")
                T(note)
            }
        PickDay(day) { day = it }
        Choices(times.mapIndexed { i, t -> if (i == 2) "$t 已满" else t }, slot) { slot = it }
        if (!allowed) Label("请选择未来 30 天内的可用时段，同一时段不能重复预约。")
        Field(what, "最想${if(v.practice)"尝试" else "观察"}的事", multi = true) { what = it }
        Panel {
            Section("费用明细")
            T("接待方体验费   ¥$price\n平台服务费       ¥$fee\n演示合计           ¥${price+fee}", 16, true)
            Hint("标准会员 10%，Plus 5%。会员、交通、住宿另计。学生折扣只用于会员费。改期保留原报价。")
            if (over) CheckLine("费用超过预算，同意将预算上限改为 ¥${price+fee}", more) { more = it }
        }
        Panel {
            T("知情同意 · 课程演示", 16, true)
            Hint("仅在允许的范围内观察或练习，可以随时停止。不同意拍摄不会影响预约。无真实付款、签约、用工或保险效力。")
            CheckLine("我了解体验范围、随时停止与取消规则", consent) { consent = it }
            CheckLine("我了解保险确认仅供演示，没有签发保单", insure) { insure = it }
            CheckLine("允许模拟拍摄（可选）", filming) { filming = it }
            Field(sign, "输入昵称作为演示签名") { sign = it.take(24) }
        }
        if (!eligible) Hint(if (cross) "跨城预约需要 Plus 会员。" else "同城预约需要标准或 Plus 会员。")
        Act(
            if (!eligible) "选择演示会员" else if (prior != null) "确认改期" else "提交演示预约",
            enabled = allowed,
        ) {
            when {
                !eligible -> {
                    v.booking = record.copy(ready = consent && insure)
                    v.resume = true
                    v.go("member")
                }
                what.isBlank() || !consent || !insure || sign.isBlank() -> v.say("请填写内容、演示签名并阅读确认项")
                over && !more -> v.say("请确认预算调整，或返回选择其他场次")
                else -> {
                    val visits = listOf(record) + d.visits.filterNot { it.key == record.key }
                    v.save(
                        d.copy(
                            visits = visits,
                            wish = if (over) d.wish.copy(money = price + fee) else d.wish,
                        )
                    )
                    v.resume = false
                    v.booking = null
                    v.go("journey")
                    v.say(if (prior != null) "已改期" else "预约已保存 · 未实际扣款")
                }
            }
        }
    }
}

@Composable
fun VisitDetails() {
    val d = data
    val v = vm
    val b = d.visits.firstOrNull { it.key == v.booking?.key } ?: return
    val h = hosts[b.host]
    var note by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    Page {
        Head(h.name + "    /    " + times[b.time], h.studio, b.day + "   ·   课程演示")
        Panel {
            T(b.goal, 17, true)
            Hint(
                "体验费 ¥${b.cost}  +  服务费 ¥${b.fee}\n演示签名 · ${b.signed}    拍摄 · ${if(b.filming)"已同意" else "未授权"}"
            )
            if (b.filming)
                Link("撤回拍摄授权") {
                    v.save(
                        d.copy(
                            visits =
                                d.visits.map {
                                    if (it.key == b.key) it.copy(filming = false) else it
                                }
                        )
                    )
                }
        }
        if (b.status == 0) {
            Row(fill, space) {
                Link("改期") {
                    v.host = b.host
                    v.practice = b.practice
                    v.go("book")
                }
                Link("取消预约") { confirm = true }
            }
            CheckLine("已核对场地、跟进人员和体验范围（演示）", b.ready) { on ->
                v.save(
                    d.copy(
                        visits = d.visits.map { if (it.key == b.key) it.copy(ready = on) else it }
                    )
                )
            }
            Field(note, "记录本次模拟体验的发现", multi = true) { note = it }
            Hint("为方便课堂试用，可提前模拟完成。此记录不代表已真实到场。")
            Act("模拟完成并保存心得", enabled = note.isNotBlank() && b.ready) {
                v.save(
                    d.copy(
                        visits =
                            d.visits.map {
                                if (it.key == b.key) it.copy(status = 1, note = note) else it
                            }
                    )
                )
                v.say("心得已保存")
            }
        } else if (b.status == 1) {
            T(b.note, 16)
            if (!b.practice)
                Act("根据观察安排实践") {
                    v.host = b.host
                    v.practice = true
                    v.booking = null
                    v.go("book")
                }
            Act("写一篇复盘", light = true) {
                v.selected = ""
                v.go("journal")
            }
        } else Hint("此预约已取消，原时段已释放。")
    }
    if (confirm)
        Pop("取消这次约定？", { confirm = false }) {
            Act("确认取消") {
                v.save(
                    d.copy(
                        visits = d.visits.map { if (it.key == b.key) it.copy(status = 2) else it }
                    )
                )
                v.go("journey")
            }
        }
}

@Composable
fun Member() {
    val v = vm
    val d = data
    var tier by remember { mutableIntStateOf(if (v.resume && d.wish.city != "广州") 2 else 1) }
    var period by remember { mutableIntStateOf(1) }
    var student by remember { mutableStateOf(d.student) }
    var checkout by remember { mutableStateOf(false) }
    var method by remember { mutableIntStateOf(0) }
    val p = price(tier, period, student)
    Page {
        Head(
            "MEMBERSHIP",
            "会员中心",
            "当前 · " + levels[d.member] + if (d.member > 0) "   至 " + d.until else "",
        )
        Choices(levels.drop(1), tier - 1) { tier = it + 1 }
        Panel(bg = palette.surfaceVariant) {
            T(levels[tier], 21, true)
            T(if (tier == 1) "广州同城预约 · 10% 服务费" else "已开放城市跨城预约 · 专属跟进 · 5% 服务费")
            Hint("数字体验可免费使用。预约、会籍与费用均为课程演示。")
        }
        Choices(weeks, period) { period = it }
        CheckLine("学生优惠 · 会员费 7.7 折", student) { student = it }
        T("¥$p / ${weeks[period]}", 27, true)
        Hint("新会籍立即生效。同档续期顺延，切换档位会替换原模拟会籍。")
        Act("模拟开通") { checkout = true }
        Link("我的订单") { v.go("orders") }
    }
    if (checkout)
        Pop("模拟结算  ¥$p", { checkout = false }) {
            Choices(listOf("微信 · 演示", "支付宝 · 演示"), method) { method = it }
            Hint("不会产生真实支付或自动续费。")
            Act("确认模拟支付") {
                val start = if (d.member == tier) LocalDate.parse(d.until) else LocalDate.now()
                val until =
                    when (period) {
                        0 -> start.plusWeeks(1)
                        1 -> start.plusMonths(1)
                        2 -> start.plusMonths(3)
                        else -> start.plusYears(1)
                    }
                v.save(
                    d.copy(
                        tier = tier,
                        until = until.toString(),
                        student = student,
                        orders =
                            listOf(
                                Order(
                                    levels[tier] +
                                        weeks[period] +
                                        if (method == 0) " · 微信" else " · 支付宝",
                                    p,
                                )
                            ) + d.orders,
                    )
                )
                checkout = false
                v.say("演示会籍已开通")
                if (v.resume) {
                    v.resume = false
                    v.back()
                }
            }
            Link("模拟支付失败") {
                checkout = false
                v.say("支付未完成，已保留选择，请重试")
            }
        }
}

@Composable
fun Orders() {
    val d = data
    Page {
        Head("LOCAL ORDERS", "我的订单", "仅显示本机演示记录，不含真实交易。")
        if (d.visits.isEmpty() && d.orders.isEmpty()) Hint("还没有订单。")
        d.orders.forEach { o ->
            Panel {
                T(o.label + "    ¥" + o.cost, 16, true)
                Hint(o.day + " · 模拟支付成功")
            }
        }
        d.visits.forEach { VisitCard(it) }
    }
}
