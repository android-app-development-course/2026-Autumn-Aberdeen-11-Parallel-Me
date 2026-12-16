package life.parallel

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.LocalDate
import kotlinx.coroutines.delay

fun replies(w: Wish) =
    when (w.next()) {
        "career" -> careers
        "goal" -> listOf("我想了解真实的工作节奏", "喜欢动手创作", "担心时间不够")
        "hours" -> listOf("每周 2 小时", "每周 4 小时", "每周 8 小时")
        "money" -> listOf("零预算", "300 元", "500 元")
        "city" -> listOf("广州，通勤 45 分钟", "广州，只做线上", "深圳", "北京", "上海")
        "depth" -> depths
        else -> listOf("每周改成 2 小时", "预算改成 0 元", if (w.online) "可以线下" else "先只做线上", "沉浸一周")
    }

@Composable
fun Chat() {
    val v = vm
    val d = data
    val w = d.draft ?: d.wish
    val name = guideNames[d.guide]
    val scroll = rememberLazyListState()
    var s by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val voice =
        rememberLauncherForActivityResult(StartActivityForResult()) { r ->
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {
                s = it
            }
        }
    fun submit() {
        if (!v.thinking && s.isNotBlank()) {
            v.send(s)
            s = ""
            keyboard?.hide()
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 17.dp, vertical = 6.dp), tinyGap) {
        Row(fill, space, mid) {
            Portrait(
                if (d.guide == 0) Look(hair = 1, extra = 2) else Look(hair = 3, tone = 6),
                Modifier.size(49.dp).background(Peach, CircleShape),
                true,
            )
            Column(Modifier.weight(1f)) {
                T("$name · 探索向导", 18, true)
                Hint(if (v.endpoint == "") "本地引导 · 离线可用" else "在线 AI 优先 · 失败转本地")
            }
            Link("服务设置") { v.go("settings") }
        }
        LazyColumn(
            Modifier.weight(1f),
            state = scroll,
            verticalArrangement = space,
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            if (d.messages.isEmpty())
                item {
                    Panel { T("你好，我是$name。\n" + (questions[w.next()] ?: "今天的计划还合适吗？我们可以一起调整。")) }
                }
            items(d.messages) { m ->
                Row(
                    fill,
                    horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start,
                ) {
                    Column(
                        Modifier.fillMaxWidth(.88f)
                            .clip(round)
                            .background(if (m.mine) palette.surfaceVariant else palette.surface)
                            .padding(15.dp),
                        tinyGap,
                    ) {
                        if (m.source != "") Label(m.source)
                        SelectionContainer { T(m.text, 16) }
                    }
                }
            }
            if (v.thinking) item { LinearProgressIndicator(fill) }
            if (w.known.isNotEmpty() && !v.thinking)
                item {
                    Panel(bg = palette.surfaceVariant) {
                        Label("探索条件   ${w.known.size} / 6")
                        T(
                            if (w.next() == null) w.summary()
                            else
                                questions.keys
                                    .filter { it in w.known }
                                    .joinToString(" · ") {
                                        when (it) {
                                            "career" -> careers[w.career]
                                            "goal" -> w.goal
                                            "hours" -> "每周 ${w.hours} h"
                                            "money" -> "¥${w.money}"
                                            "city" -> w.city
                                            else -> depths[w.depth]
                                        }
                                    },
                            15,
                            true,
                        )
                        if (w.next() != null) Hint("也可以在草案里补齐剩余条件。")
                        Act(if (w.next() == null) "查看并编辑计划" else "手动补齐条件") { v.go("draft") }
                    }
                }
        }
        LaunchedEffect(d.messages.size, v.thinking) {
            delay(100)
            if (scroll.layoutInfo.totalItemsCount > 0)
                scroll.scrollToItem(scroll.layoutInfo.totalItemsCount - 1)
        }
        Choices(replies(w), -1) { v.send(replies(w)[it]) }
        Row(fill, Arrangement.spacedBy(3.dp), mid) {
            Glyph(Icons.Default.PlayArrow, "语音输入") {
                runCatching {
                        voice.launch(
                            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
                                .putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                                )
                        )
                    }
                    .onFailure { v.say("设备未提供语音识别，请使用文字输入") }
            }
            Field(s, "说说你的想法…", Modifier.weight(1f), send = { submit() }) { s = it }
            IconButton(
                { submit() },
                Modifier.background(palette.primary, CircleShape),
                enabled = !v.thinking,
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, "发送", tint = palette.onPrimary)
            }
        }
        Hint("左侧按钮可语音输入 · 支持摄影、咖啡和内容创作")
    }
}

@Composable
fun Draft() {
    val v = vm
    val d = data
    val p = d.draft ?: d.wish
    var c by remember { mutableIntStateOf(p.career) }
    var goal by remember { mutableStateOf(p.goal) }
    var hours by remember { mutableStateOf(p.hours.toString()) }
    var money by remember { mutableStateOf(p.money.toString()) }
    var city by remember { mutableStateOf(p.city) }
    var distance by remember { mutableStateOf(p.commute.toString()) }
    var online by remember { mutableStateOf(p.online) }
    var depth by remember { mutableIntStateOf(p.depth) }
    var limit by remember { mutableStateOf(p.limits) }
    val w =
        Wish(
            c,
            hours.toDoubleOrNull() ?: 0.0,
            money.toIntOrNull() ?: -1,
            city.trim(),
            distance.toIntOrNull() ?: -1,
            goal.trim(),
            online,
            depth,
            limit,
            questions.keys.toSet(),
        )
    val valid =
        w.hours in .5..60.0 &&
            w.money in 0..100000 &&
            w.commute in 0..240 &&
            w.city.isNotEmpty() &&
            w.goal.isNotBlank()
    val generated = remember(w, d.jobs) { if (valid) schedule(w, d.jobs) else emptyList() }
    val active = generated.filter { it.state == 0 }
    val sum = active.sumOf { it.cost }
    Page {
        Head("MY EXPLORATION", "把想法排进生活", "未说明的条件有建议值，确认后才会生效。")
        Choices(careers, c) { c = it }
        Field(goal, "最想了解什么") { goal = it.take(160) }
        Row(fill, space) {
            Field(hours, "每周小时数", Modifier.weight(1f), number = true) { hours = it }
            Field(money, "预算上限 / 元", Modifier.weight(1f), number = true) { money = it }
        }
        Row(fill, space) {
            Field(city, "城市", Modifier.weight(1f)) { city = it.take(20) }
            Field(distance, "通勤上限 / 分钟", Modifier.weight(1f), number = true) { distance = it }
        }
        Field(limit, "体力或其他限制（选填）") { limit = it.take(160) }
        CheckLine("只安排线上活动", online) { online = it }
        Choices(depths, depth) { depth = it }
        if (valid) {
            Panel(bg = palette.surfaceVariant) {
                Label("调整预览")
                if (d.jobs.isNotEmpty()) {
                    Hint("原计划 · " + d.wish.summary())
                    T("↓", 15, true)
                }
                T(w.summary(), 16, true)
                Hint("${active.size} 项待办 · ${active.sumOf{it.minutes}} 分钟 · 预计 ¥$sum（不含会员、交通等费用）")
                if (
                    sum > w.money ||
                        active
                            .filter { it.day in today()..today().plusDays(6) }
                            .sumOf { it.minutes } > w.hours * 60
                )
                    Label("手动保留的任务超出条件，请在计划中调整。")
                if (online && active.any { it.kind != 0 }) Label("你自行编辑的线下任务仍然保留，可在计划中修改。")
            }
            active.forEach { j ->
                Panel {
                    Label(
                        "${j.day.pretty()}    ${j.minutes} 分钟    ${if(j.manual)"手动保留" else kinds[j.kind]}"
                    )
                    T(j.title, 16, true)
                    Hint(j.detail)
                }
            }
            Hint("保存会替换尚未完成的自动任务，保留手动修改、已完成和跳过的记录。更换职业不会取消已有预约。")
        } else Hint("请填入目标、城市，每周 0.5–60 小时，预算 0–100000 元，通勤 0–240 分钟。")
        Act("确认并启用计划", enabled = valid && !v.thinking) {
            v.save(
                d.copy(
                    wish = w,
                    draft = null,
                    jobs = generated,
                    messages = d.messages + Message("已启用 · " + w.summary()),
                    choices = if (w.career != d.wish.career) emptyMap() else d.choices,
                )
            )
            v.day = today()
            v.go("plan")
            v.say("计划已保存")
        }
    }
}

val kinds = listOf("线上", "观察", "实践")

@Composable
fun PickDay(day: String, action: (String) -> Unit) {
    val ctx = LocalContext.current
    OutlinedButton(
        {
            val t = LocalDate.parse(day)
            android.app
                .DatePickerDialog(
                    ctx,
                    { _, y, m, d -> action(LocalDate.of(y, m + 1, d).toString()) },
                    t.year,
                    t.monthValue - 1,
                    t.dayOfMonth,
                )
                .show()
        },
        shape = little,
    ) {
        Icon(Icons.Default.DateRange, null, Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(day)
    }
}

@Composable
fun Plan() {
    val v = vm
    val d = data
    var show by remember { mutableStateOf<Job?>(null) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) }
    var day by remember { mutableStateOf(today()) }
    val jobs =
        d.jobs
            .sortedBy { it.day }
            .filter { j ->
                (j.title + j.detail).contains(search, true) &&
                    when (filter) {
                        1 -> j.day == today()
                        2 -> j.state == 0
                        3 -> j.state == 1
                        4 -> j.state == 2
                        5 -> j.day == day
                        else -> true
                    }
            }
    Page {
        Head("MY PLAN", "我的探索计划")
        if (d.jobs.isNotEmpty()) {
            Panel(bg = palette.surfaceVariant) {
                T(d.wish.summary(), 16, true)
                Hint(d.wish.goal)
                LinearProgressIndicator(
                    progress = { d.finished.toFloat() / d.jobs.size },
                    modifier = fill.height(7.dp).clip(pill),
                    trackColor = palette.onSurface.copy(alpha = .1f),
                )
                Row(fill, Arrangement.SpaceBetween, mid) {
                    Hint("已完成 ${d.finished} / ${d.jobs.size}")
                    Link("调整条件") { v.go("draft") }
                }
                Row(fill, space) {
                    Act("与向导聊聊", Modifier.weight(1f), true) { v.go("chat") }
                    Act("线上推演", Modifier.weight(1f)) {
                        v.day = today()
                        v.go("story")
                    }
                }
            }
        } else {
            Panel {
                Scene(0, d.look, fill.aspectRatio(1.9f).clip(little))
                T("一份计划，从理解你开始。", 18, true)
                Act("开始对话") { v.go("chat") }
                Link("直接制定计划") { v.go("draft") }
            }
        }
        if (d.jobs.isNotEmpty()) {
            val anchor = LocalDate.parse(day)
            val monday = anchor.minusDays(anchor.dayOfWeek.value.toLong() - 1)
            Column(fill, verticalArrangement = tinyGap) {
                Row(fill, Arrangement.SpaceBetween, mid) {
                    Glyph(Icons.AutoMirrored.Filled.ArrowBack, "上一周") {
                        day = day.plusDays(-7)
                        filter = 5
                    }
                    PickDay(day) {
                        day = it
                        filter = 5
                    }
                    Glyph(Icons.AutoMirrored.Filled.ArrowForward, "下一周") {
                        day = day.plusDays(7)
                        filter = 5
                    }
                }
                Row(fill, Arrangement.spacedBy(4.dp)) {
                    repeat(7) { n ->
                        val date = monday.plusDays(n.toLong())
                        val current = filter == 5 && day == date.toString()
                        val hasTask = d.jobs.any { it.day == date.toString() && it.state != 2 }
                        val color = if (current) palette.onPrimary else palette.onSurface
                        Column(
                            Modifier.weight(1f)
                                .clip(little)
                                .background(if (current) palette.primary else palette.surface)
                                .clickable {
                                    day = date.toString()
                                    filter = 5
                                }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = center,
                        ) {
                            T("一二三四五六日"[n].toString(), 11, false, color)
                            T(date.dayOfMonth.toString(), 16, true, color)
                            Box(
                                Modifier.size(5.dp)
                                    .background(
                                        if (hasTask) if (current) color else palette.primary
                                        else Color.Transparent,
                                        CircleShape,
                                    )
                            )
                        }
                    }
                }
                if (filter == 5) {
                    val onDay = d.jobs.filter { it.day == day }
                    Hint(
                        "${day.pretty()}   ·   ${onDay.count{it.state==0}} 项待办   ·   ${onDay.filter{it.state==0}.sumOf{it.minutes}} 分钟"
                    )
                    Link("推演所选日期  →") {
                        v.day = day
                        v.go("story")
                    }
                }
            }
        }
        Section("每日任务", "＋ 添加任务") {
            show = Job("", 30, day = if (filter == 5) day else today(), career = d.wish.career)
        }
        Choices(listOf("全部", "今天", "待办", "完成", "跳过"), filter) {
            filter = it
            if (it == 1) day = today()
        }
        if (d.jobs.isNotEmpty()) Field(search, "搜索任务") { search = it }
        jobs.forEach { j ->
            Panel(click = { show = j }) {
                Row(fill, tinyGap, mid) {
                    Checkbox(j.state == 1, { v.save(v.life.complete(j.key)) })
                    Column(Modifier.weight(1f)) {
                        Label(
                            "${if(j.day==today())"今天" else j.day.pretty()}   /   ${kinds[j.kind]}  ${j.minutes} 分钟"
                        )
                        T(j.title, 16, true)
                    }
                    Icon(Icons.Default.Edit, "编辑", Modifier.size(18.dp))
                }
                Hint(j.detail + if (j.cost > 0) "   ¥${j.cost}" else "")
                Row(fill, Arrangement.SpaceBetween, mid) {
                    Link("推演这天") {
                        v.day = j.day
                        v.go("story")
                    }
                    if (j.state == 0) {
                        Link("顺延一天") {
                            v.save(
                                d.copy(
                                    jobs =
                                        d.jobs.map {
                                            if (it.key == j.key)
                                                it.copy(
                                                    day = maxOf(today(), j.day).plusDays(1),
                                                    manual = true,
                                                )
                                            else it
                                        }
                                )
                            )
                        }
                    }
                    Link(
                        when (j.state) {
                            0 -> "跳过"
                            1 -> "写复盘"
                            else -> "恢复"
                        }
                    ) {
                        if (j.state == 1) {
                            v.selected = ""
                            v.go("journal")
                        } else
                            v.save(
                                d.copy(
                                    jobs =
                                        d.jobs.map {
                                            if (it.key == j.key)
                                                it.copy(state = if (it.state == 0) 2 else 0)
                                            else it
                                        }
                                )
                            )
                    }
                }
            }
        }
        if (jobs.isEmpty() && d.jobs.isNotEmpty()) Hint("没有符合条件的任务。")
        Panel {
            Menu(Icons.Default.Create, "每日复盘", "回看感受、照片与下一步") { v.go("reviews") }
            Menu(Icons.Default.Star, "宝石奖励", "完成今日任务，每项 +50") { v.go("gems") }
        }
    }
    show?.let { j -> Editor(j) { show = null } }
}

@Composable
fun Editor(j: Job, close: () -> Unit) {
    val d = data
    val v = vm
    val old = d.jobs.any { it.key == j.key }
    var title by remember { mutableStateOf(j.title) }
    var day by remember { mutableStateOf(j.day) }
    var mins by remember { mutableStateOf(j.minutes.toString()) }
    var detail by remember { mutableStateOf(j.detail) }
    var kind by remember { mutableIntStateOf(j.kind) }
    var cost by remember { mutableStateOf(j.cost.toString()) }
    var del by remember { mutableStateOf(false) }
    Pop(if (old) "编辑这件小事" else "添加任务", close) {
        Field(title, "任务名称") { title = it.take(60) }
        Choices(kinds, kind) { kind = it }
        PickDay(day) { day = it }
        Row(fill, space) {
            Field(mins, "分钟", Modifier.weight(1f), number = true) { mins = it }
            Field(cost, "预计费用", Modifier.weight(1f), number = true) { cost = it }
        }
        Field(detail, "做法与备注", multi = true) { detail = it }
        Act("保存任务") {
            val m = mins.toIntOrNull() ?: 0
            val y = cost.toIntOrNull() ?: -1
            if (title.isBlank() || m !in 1..1440 || y !in 0..100000)
                v.say("填写名称，时长 1–1440 分钟，费用为非负整数")
            else {
                val job =
                    j.copy(
                        title = title.trim(),
                        day = day,
                        minutes = m,
                        detail = detail,
                        kind = kind,
                        manual = true,
                        cost = y,
                    )
                v.save(d.copy(jobs = d.jobs.filterNot { it.key == j.key } + job))
                close()
            }
        }
        if (old)
            Link(if (del) "再次点击确认删除" else "删除任务") {
                if (del) {
                    v.save(d.copy(jobs = d.jobs.filterNot { it.key == j.key }))
                    close()
                } else del = true
            }
    }
}
