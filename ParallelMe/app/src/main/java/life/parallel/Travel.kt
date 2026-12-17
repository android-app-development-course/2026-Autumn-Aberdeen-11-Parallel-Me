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
                    d.careerJobs.isNotEmpty(),
                    c in d.rehearsed,
                    d.observed(c),
                    d.visits.any { it.practice && it.status == 1 && hosts[it.host].career == c },
                    d.careerReviews.isNotEmpty(),
                )
            steps.forEachIndexed { i, label ->
                Row(
                    fill
                        .clip(little)
                        .clickable {
                            when (i) {
                                0 -> v.go("chat")
                                1 -> {
                                    if (d.careerJobs.isEmpty()) v.go("draft")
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
        val here = d.visits.filter { hosts[it.host].career == c }
        if (here.isEmpty()) Hint("这个职业还没有约定。其他职业的预约可在订单中查看。")
        here.forEach { b -> VisitCard(b) }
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
            v.visitKey = b.key
            v.go("visit")
        }
    ) {
        val status = if (b.status == 0 && b.receipt == null) "待重新核对"
            else listOf("已预约", "已完成", "已取消")[b.status]
        Label(status + if (b.practice) "  /  亲身体验" else "  /  真人观察")
        T(h.studio + " · " + h.name, 17, true)
        Hint("${b.day}   ${times[b.time]}    ¥${b.cost+b.fee}")
        val receipt = b.receipt
        if (receipt != null)
            Hint("协议 v${receipt.terms.version} · 现场专员 ${receipt.terms.specialistName}")
        else if (b.status == 0) Label("旧版预约 · 待核对并签署")
        if (b.note != "") T(b.note, 14)
        Link(if (b.status == 0) "查看与管理  →" else "查看详情  →") {
            v.visitKey = b.key
            v.go("visit")
        }
    }
}

@Composable
fun Hosts() {
    val v = vm
    val d = data
    var filter by remember { mutableIntStateOf(d.wish.career + 1) }
    val districts = listOf("全广州") + hosts.map { it.district }.distinct()
    var district by remember { mutableIntStateOf(0) }
    var only by remember { mutableStateOf(false) }
    val calendar = bookingCalendar()
    val available = remember(calendar, v.practice, d.visits) {
        hosts.indices.map { i ->
            val ref = Visit(i, today(), 0, v.practice, "", 0, 0, "")
            if (calendar == null || i == 3 || (v.practice && !d.observed(hosts[i].career))) null
            else d.alternative(ref, calendar)
        }
    }
    val shown = hosts.indices.filter { i ->
        (filter == 0 || hosts[i].career == filter - 1) &&
            (district == 0 || hosts[i].district == districts[district]) &&
            (!only || available[i] != null)
    }
    Page {
        Head("GUANGZHOU", if (v.practice) "预约亲身体验" else "认识接待人", "广州试点 · 以下人物与场次均为示例。")
        Choices(listOf("全部") + careers, filter) { filter = it }
        Choices(districts, district) { district = it }
        CheckLine("只看可预约场次", only) { only = it }
        if (calendar != null && shown.isEmpty())
            Hint("没有匹配的接待人，请尝试其他地区或职业。")
        hosts.forEachIndexed { i, h ->
            val earliest = available[i]
            if (i in shown) {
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
                    if (earliest != null) {
                        Hint("最近可约 · ${earliest.day}  ${times[earliest.time]}")
                        Label("¥${if(v.practice)h.cost*3/2 else h.cost} / 场  ·  查看详情  →")
                    } else Label(when {
                        v.practice && !d.observed(h.career) -> "请先完成观察"
                        calendar == null -> "核对排班中"
                        else -> "暂时约满"
                    })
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
                v.visitKey = ""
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
    val draft = v.booking
    // A stale detail screen must not undo a withdrawal when rescheduling.
    val prior = d.visits.find { it.key == draft?.key }
    val b = prior ?: draft
    val h = hosts[v.host]
    val key = remember(b?.key) { b?.key ?: id() }
    val observations = d.visits.filter {
        it.status == 1 && !it.practice && hosts[it.host].career == h.career
    }
    val observation = observations.find { it.key == v.visitKey }
        ?: observations.maxWithOrNull(compareBy({ it.day }, { it.time }))
    val follow = observation?.takeIf { v.practice && it.day > today() }
    val firstDate = follow?.let { if (it.time == 0) it.day else it.day.plusDays(1) }
        ?.coerceAtMost(today().plusDays(30)) ?: today().plusDays(1)
    var day by remember { mutableStateOf(b?.day ?: firstDate) }
    var slot by remember { mutableIntStateOf(b?.time ?: if (follow?.time == 0) 1 else 0) }
    var what by remember {
        mutableStateOf(b?.goal ?: when {
            v.practice -> observation?.note.orEmpty()
            d.wish.career == h.career -> d.wish.goal
            else -> ""
        })
    }
    var filming by remember { mutableStateOf(b?.filming == true) }
    val price = prior?.cost ?: if (v.practice) h.cost * 3 / 2 else h.cost
    val fee = prior?.fee ?: service(price, d.member)
    val record = Visit(v.host, day, slot, v.practice, what, price, fee, "", filming, key = key)
    val cross = d.wish.city != "广州"
    val eligible = d.member == 2 || (!cross && d.member == 1) || prior != null
    val over = price + fee > d.wish.money
    val calendar = bookingCalendar()
    val matches = remember(calendar, d.visits, day, record.host, record.practice) {
        times.indices.map { time ->
            if (calendar == null) SlotMatch("正在核对排班")
            else d.matchSlot(record.copy(time = time), calendar, prior?.key.orEmpty())
        }
    }
    val selected = matches[slot]
    val terms = selected.officer?.let {
        record.termsFor(it, d.member == 2, prior?.receipts.orEmpty().size + 1)
    }
    // Any change to a term, including reassignment by the shared calendar, requires fresh consent.
    var consent by remember(terms) { mutableStateOf(false) }
    var insure by remember(terms) { mutableStateOf(false) }
    var sign by remember(terms) { mutableStateOf("") }
    var more by remember(price, fee, d.wish.money) { mutableStateOf(false) }
    val planKind = if (v.practice) 2 else 1
    val plan = d.jobs.firstOrNull { it.career == h.career && it.kind == planKind && it.state == 0 }
    Page {
        Head(
            "课程模拟   /   " + h.studio,
            if (prior != null) "调整场次与协议" else if (v.practice) "亲身体验" else "真人观察",
            "广州 · ${h.district}   /   接待人 ${h.name}   /   ${careers[h.career]}",
        )
        if (prior != null)
            Hint("原约 ${prior.day}  ${times[prior.time]}。新协议确认成功后才会替换原约。")
        if (v.practice && observation != null) {
            Panel {
                Label("参考观察 · ${observation.day}  ${times[observation.time]}")
                T(observation.note)
                Hint("请选择观察结束之后的场次。")
            }
        }
        Section("选择两小时场次")
        PickDay(day) { day = it }
        BookingTimes(matches, slot) { slot = it }
        if (calendar != null && !selected.available) {
            val suggestion = remember(calendar, d.visits, day, slot) {
                d.alternative(record, calendar, prior?.key.orEmpty())
            }
            if (suggestion == null) Hint("未来 30 天没有匹配的场次，请返回选择其他接待人。")
            else Act("改选 ${suggestion.day}   ${times[suggestion.time]}", light = true) {
                day = suggestion.day
                slot = suggestion.time
            }
        }
        selected.officer?.let { officer ->
            Panel(bg = palette.surfaceVariant) {
                Label("三方均有空 · 同一设备共享排班")
                T("现场专员  ${officer.name}", 17, true)
                Hint(if (d.member == 2) "现场核对与 Plus 专属跟进" else "负责到场核对、范围确认与现场求助。")
                Hint("提交前不会占位。若匹配变化，请重新核对协议。")
            }
        }
        Field(what, "最想${if (v.practice) "尝试" else "观察"}的事", multi = true) { what = it.take(300) }
        Panel {
            T("时间与预算", 18, true)
            if (plan != null) Hint("计划练习 · ${plan.minutes} 分钟，日历任务保持不变。")
            T("模拟预约 · 120 分钟    ¥${price + fee}", 16, true)
            Hint("每周可用 ${d.wish.hours} 小时 · 预算 ¥${d.wish.money}")
            if (d.wish.hours < 2) Label("本场时长超过每周可用时间，请核对安排。")
            if (d.wish.online) Label("你的计划仅限线上，本次为独立的线下模拟。")
            Hint("体验费 ¥$price + 服务费 ¥$fee。标准会员 10%，Plus 5%。会籍和交通另计。改期保留原报价。")
            if (over) CheckLine("费用超过预算，同意将预算上限改为 ¥${price + fee}", more) { more = it }
        }
        if (!eligible) {
            Hint(if (cross) "跨城预约需要 Plus 会员。" else "同城预约需要标准或 Plus 会员。")
            Act("选择演示会员", enabled = selected.available) {
                v.booking = record
                v.resume = true
                v.go("member")
            }
        } else if (terms != null) {
            CheckLine("允许模拟拍摄（可选）", filming) { filming = it }
            Panel {
                Label("课程模拟   /   协议 v${terms.version}")
                T(terms.body)
                Hint("请使用虚构昵称，不要填写真实签名或证件。修改条款后需重新确认。")
                Field(sign, "输入昵称作为演示签名") { sign = it.take(24) }
                CheckLine("我了解体验范围、随时停止与取消规则", consent) { consent = it }
                CheckLine("我了解保险确认仅供演示，没有签发保单", insure) { insure = it }
            }
            Hint(when {
                what.isBlank() -> "请先填写本次体验目标。"
                over && !more -> "请确认预算调整，或选择其他场次。"
                sign.isBlank() || !consent || !insure -> "请阅读协议，填写昵称并勾选两项确认。"
                else -> "提交即签署本版模拟协议，不产生实际扣款。"
            })
            Act(
                if (prior != null) "确认改期" else "提交演示预约",
                enabled = !v.busy && what.isNotBlank() && sign.isNotBlank() && consent && insure &&
                    (!over || more),
            ) {
                val signed = record.copy(signed = sign).signBooking(terms, prior)
                val next = d.copy(
                    visits = listOf(signed) + d.visits.filterNot { it.key == signed.key },
                    wish = if (over) d.wish.copy(money = price + fee) else d.wish,
                )
                v.commitVisit(next) {
                    v.resume = false
                    v.booking = null
                    v.go("journey")
                    v.say(if (prior != null) "已更新预约与协议" else "已签署模拟协议 · 未实际扣款")
                }
            }
        }
    }
}

@Composable
fun VisitDetails() {
    val d = data
    val v = vm
    val b = d.visits.firstOrNull { it.key == v.visitKey }
    if (b == null) {
        Page {
            Head("MY VISITS", "这条预约已不可用")
            Act("返回我的约定") { v.go("journey") }
        }
        return
    }
    val h = hosts[b.host]
    val receipt = b.receipt
    var note by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    fun update(changed: Visit, after: () -> Unit) {
        if (v.busy) return
        v.commitVisit(d.copy(visits = d.visits.map { if (it.key == b.key) changed else it })) {
            after()
        }
    }
    Page {
        Head(h.name + "    /    " + times[b.time], h.studio, b.day + "   ·   课程模拟")
        Panel {
            Label(if (b.practice) "亲身体验" else "真人观察")
            T(b.goal, 17, true)
            Hint("体验费 ¥${b.cost}  +  服务费 ¥${b.fee}    /    120 分钟")
            T(if (b.filming) "允许模拟拍摄" else "当前未授权拍摄", 15, true)
            if (b.filming)
                Link("撤回拍摄授权") {
                    update(b.revokeFilming()) { v.say("已撤回拍摄授权") }
                }
        }
        if (receipt != null) BookingReceipts(b)
        else Hint("旧版预约 · 未生成新版协议。原记录保留，体验前请重新核对排班并签署。")
        if (b.status == 0) {
            Row(fill, space) {
                Link(if (receipt == null) "核对并签署" else "改期") {
                    if (!v.busy) {
                        v.booking = b
                        v.host = b.host
                        v.practice = b.practice
                        v.go("book")
                    }
                }
                Link("取消预约") { if (!v.busy) confirm = true }
            }
            if (receipt != null) {
                Panel(bg = palette.surfaceVariant) {
                    Label("到场核验 · 课程模拟")
                    T("现场专员  ${receipt.terms.specialistName}", 17, true)
                    Hint(if (receipt.terms.plus) "含基础现场核对及 Plus 专属跟进。" else "本次包含基础现场核对。")
                    Link("暂停与求助指引") { help = true }
                    if (b.ready && receipt.verifiedAt > 0) {
                        T("已核对场地与体验范围", 15, true)
                        Hint(receiptTime(receipt.verifiedAt))
                    } else {
                        Hint("确认后生成专员模拟核验回执，未核验不能完成体验。")
                        CheckLine("已核对场地、跟进人员和体验范围（演示）", false) {
                            if (it) update(b.verifyArrival()) { v.say("专员已模拟核验") }
                        }
                    }
                }
                if (b.ready && receipt.verifiedAt > 0) {
                    Field(note, "记录本次模拟体验的发现", multi = true) { note = it }
                    Hint("可提前模拟完成，原时段仍保留。实践须安排在同职业观察结束之后。")
                    Act("模拟完成并保存心得", enabled = note.isNotBlank() && !v.busy) {
                        update(b.finishBooking(note)) { v.say("心得已保存") }
                    }
                }
            }
        } else if (b.status == 1) {
            T(b.note, 16)
            if (receipt != null && receipt.terms.plus) {
                Panel(bg = palette.surfaceVariant) {
                    Label("Plus 专属跟进 · 课程模拟")
                    T("现场专员  ${receipt.terms.specialistName}", 17, true)
                    if (receipt.followUpAt > 0) {
                        Hint(receiptTime(receipt.followUpAt))
                        T(listOf(
                            "回到同一个取景点，分别拍下早晨和下午的光。你更想继续哪一种拍摄节奏？",
                            "回想店员最忙的十分钟。你喜欢准备饮品、与人交流，还是安排工作顺序？",
                            "把这次观察写成三个开头，各读一遍。哪一句让你想继续写下去？",
                        )[h.career])
                    } else {
                        Hint("从本次职业体验中选择一个复盘问题。由本机提供，不联系真人。")
                        Act("查看模拟跟进", enabled = !v.busy) {
                            update(b.requestFollowUp()) { v.say("已生成模拟跟进") }
                        }
                    }
                }
            }
            if (!b.practice)
                Act("根据观察安排实践") {
                    v.host = b.host
                    v.practice = true
                    v.booking = null
                    v.go("book")
                }
            Act("写一篇复盘", light = true) {
                v.startReview(h.career, b.day, origin = b.key)
            }
        } else Hint("此预约已取消，原时段已释放。")
    }
    if (help) Pop("暂停与求助 · 课程模拟", { help = false }) {
        T("随时停止练习，向现场专员 ${receipt?.terms?.specialistName.orEmpty()} 说明情况。")
        Hint("此演示不会发消息或联系真人。未开始时，可在详情中取消本次预约。")
        Act("返回详情") { help = false }
    }
    if (confirm)
        Pop("取消这次约定？", { confirm = false }) {
            Hint("将释放你、接待人和现场专员的时段。已签署的模拟协议仍可查看。")
            Act("确认取消", enabled = !v.busy) {
                update(b.cancelBooking()) {
                    confirm = false
                    v.go("journey")
                }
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
