package life.parallel

import android.content.Intent
import android.net.Uri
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*

data class Chapter(
    val time: String,
    val title: String,
    val text: String,
    val scene: Int,
    val task: Job? = null,
)

private val rainTasks = listOf("记录雨天窗外的倒影", "观察雨天的线上订单节奏", "写一个雨天的开场")

fun chapters(l: Life, day: String): List<Chapter> {
    val w = l.wish
    val info = l.info.takeIf { it.day == day && it.city == w.city && it.career == w.career }
    val jobs = l.careerJobs.filter { it.day == day && it.state != 2 }
    val trip = jobs.any { it.kind != 0 }
    val rain = info?.rain == true
    val opening =
        if (info?.weather.isNullOrEmpty()) "你拉开窗帘，留意窗外的光。天气尚未核实，出门前再确认一下。"
        else
            "今天${w.city}的预报是${info?.weather}。" + if (rain) "带把伞，或者把室外任务换到室内。" else "给今天的练习选一个合适的时段。"
    val road =
        if (trip) {
            if (info != null && info.mins > 0)
                "${info.travel}。你的通勤上限是 ${w.commute} 分钟。" +
                    if (info.mins > w.commute) "超出预期，可以切换为线上练习。" else "真实路线请和接待人再确认。"
            else "先确认场地开放时间、通勤和休息点。路程超过 ${w.commute} 分钟时，可以换成线上方案。"
        } else "给自己留出一段安静的时间，把手边的材料摆好。今天不用赶路。"
    val choice = jobs.mapNotNull { l.choices[it.key] }.joinToString("、").ifBlank { null }
    return buildList {
        add(
            Chapter(
                "08:00  /  起床",
                "清晨的第一束光",
                opening + "\n今天，${l.name}想试试${careers[w.career]}的生活。",
                0,
            )
        )
        add(
            Chapter(
                "09:00  /  准备",
                if (trip) "出发，看看这座城" else "在自己的空间里开始",
                road,
                if (trip) if (rain) 7 else 2 else 4,
            )
        )
        if (jobs.isEmpty())
            add(
                Chapter(
                    "午后  /  留白",
                    "给自己一次散步的时间",
                    "这天没有待办。想一想，接下来想观察的细节是什么？可以回到计划页加一件小事。",
                    if (rain) 7 else 6,
                )
            )
        jobs.forEachIndexed { i, j ->
            val focus =
                listOf(
                    "站在窗前，把同一个杯子转动四分之一圈。阴影的边缘变了吗？",
                    "听听点单、交接和清洁的节奏。你喜欢的是味道，还是亲手准备的过程？",
                    "把第一句读给自己听。如果只有十秒钟，你最想让别人记住哪个细节？",
                )[j.career]
            add(
                Chapter(
                    "环节 ${i+1}  /  ${j.minutes} 分钟",
                    j.title,
                    j.detail + "\n" + focus + if (j.state == 1) "\n这一步已经完成。" else "",
                    when {
                        l.choices[j.key] == rainTasks[j.career] && j.title == rainTasks[j.career] -> 7
                        j.kind == 1 -> 4
                        else -> workScenes[j.career]
                    },
                    j,
                )
            )
        }
        add(
            Chapter(
                "20:30  /  归家",
                "把今天留给自己",
                (choice?.let { "你选择了「$it」。\n" } ?: "") +
                    "今天有 ${jobs.size} 件小事，已完成 ${jobs.count{it.state==1}} 件。回想一个让你投入的瞬间，还有什么让你想停下来？",
                15,
            )
        )
    }
}

data class PlanChange(
    val before: Job, val after: Job, val label: String,
    val previous: String? = null, val daySummary: String? = null,
)

internal fun Life.withoutTask(job: Job): Life = copy(
    jobs = jobs.filterNot { it.key == job.key },
    changes = changes - job.key, choices = choices - job.key,
    bookmarks = bookmarks.filterValues { it != job.key }, photos = photos - job.key,
)

internal fun Chapter.bookmark() = task?.key ?: time.substringBefore("  /")

internal fun Life.resumePosition(day: String, items: List<Chapter> = chapters(this, day)): Int {
    val tag = bookmarks["${wish.career}/$day"]
    return items.indexOfFirst { it.bookmark() == tag }.coerceAtLeast(0)
}

internal fun Life.undoChange(key: String): Life {
    val delta = changes[key] ?: return this
    if (delta.after !in jobs) return this
    val day = delta.before.day
    var restored = choices - key
    delta.previous?.let { restored += (key to it) }
    if (choices[day] == delta.label) {
        restored -= day
        delta.daySummary?.let { restored += (day to it) }
    }
    return copy(jobs = jobs.map { if (it.key == key) delta.before else it },
        choices = restored, changes = changes - key)
}

fun Life.branch(job: Job, option: Int): Life {
    if (option !in 0..2 || job.state != 0 || job !in jobs) return this
    val next =
        when (option) {
            0 ->
                job.copy(
                    title = listOf("在窗边完成三种用光练习", "在家制作一张风味卡", "在书桌前改写一段开头")[job.career],
                    detail = "改在室内。选取身边的材料练习，保存两种结果作比较。",
                    kind = 0,
                    cost = 0,
                    minutes = minOf(20, job.minutes),
                    manual = true,
                )
            1 ->
                job.copy(
                    title = rainTasks[job.career],
                    detail = "以雨天为故事条件，在室内观察，留下三个细节。",
                    kind = 0,
                    cost = 0,
                    minutes = 15,
                    manual = true,
                )
            else -> job.copy(day = maxOf(job.day, today()).plusDays(1), manual = true)
        }
    if (next == job) return this
    val label = if (option == 2) "改期至 ${next.day}" else next.title
    val delta = PlanChange(job, next, label, choices[job.key], choices[job.day])
    return copy(
        jobs = jobs.map { if (it.key == job.key) next else it },
        choices = choices + (job.key to label) + (job.day to label),
        changes = changes + (job.key to delta),
    )
}

@Composable
fun Story() {
    val v = vm
    val d = data
    val date = v.day
    val w = d.wish
    val ch = chapters(d, date)
    val scope = "${w.career}/$date"
    var idx by rememberSaveable(scope) { mutableIntStateOf(d.resumePosition(date, ch)) }
    var fixed by rememberSaveable(scope) { mutableIntStateOf(-1) }
    var action by rememberSaveable { mutableIntStateOf(0) }
    var speed by rememberSaveable { mutableIntStateOf(1) }
    var paused by rememberSaveable { mutableStateOf(false) }
    var popup by remember(scope) { mutableStateOf("") }
    var preview by remember(scope, idx) { mutableIntStateOf(-1) }
    var option by remember(scope, idx) { mutableIntStateOf(-1) }
    var heard by rememberSaveable(scope) { mutableStateOf("") }
    val i = idx.coerceIn(0, ch.lastIndex)
    val real = ch[i]
    val job = real.task
    val simulated = if (job != null && preview >= 0) d.branch(job, preview).jobs.find { it.key == job.key } else null
    val section = if (simulated == null) real else real.copy(
        title = simulated.title, text = simulated.detail,
        time = "仅预演  /  " + simulated.day + "  ·  " + simulated.minutes + " 分钟")
    val scene = if (preview == 1) 7 else if (preview == 0) workScenes[w.career] else if (fixed < 0) section.scene else fixed
    val reduced = LocalReduced.current
    val ctx = LocalContext.current
    val info = d.info.takeIf { it.day == date && it.city == w.city && it.career == w.career }
    val list = rememberScrollState()
    val line = section.title + "。" + section.text
    fun move(to: Int) {
        if (to !in ch.indices) return
        v.narrate("")
        preview = -1
        fixed = -1
        idx = to
        val current = v.life
        v.save(current.copy(bookmarks = current.bookmarks + (scope to ch[to].bookmark())))
    }
    fun plan() {
        if (v.calendarDay != date) v.showCalendar(date) else v.go("plan")
    }
    LaunchedEffect(scope, i, preview, real.title) { list.scrollTo(0) }
    LaunchedEffect(line) { if (v.narrationRequest.isNotEmpty() && v.narrationRequest != line) v.narrate("") }
    Column(Modifier.fillMaxSize().verticalScroll(list).padding(17.dp), space) {
        Row(fill, Arrangement.SpaceBetween, mid) {
            PickDay(date) {
                v.narrate(""); v.day = it; v.calendarDay = it; v.calendarFilter = 5
            }
            Link("故事目录   ${i+1} / ${ch.size}") { popup = "index" }
        }
        Box(fill.clip(round).background(Forest)) {
            Column {
                Scene(
                    scene,
                    d.look,
                    fill.aspectRatio(16 / 9f),
                    job?.career ?: w.career,
                    !paused && !reduced,
                    speed,
                    action,
                )
                Row(fill.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), Arrangement.SpaceBetween, mid) {
                    TextButton({ popup = "scenes" }, contentPadding = PaddingValues(3.dp)) {
                        T(scenes[scene] + " ▾", 13, true, Cream)
                    }
                    TextButton(
                        { action = (action + 1) % 4 },
                        contentPadding = PaddingValues(3.dp),
                    ) {
                        T(listOf("随剧情", "散步", "工作", "挥手")[action], 13, true, Cream)
                    }
                    TextButton({ paused = !paused }, enabled = !reduced, contentPadding = PaddingValues(3.dp)) {
                        T(if (reduced) "静态" else if (paused) "继续" else "暂停", 13, true, Cream)
                    }
                    TextButton(
                        { speed = if (speed == 1) 2 else 1 }, enabled = !reduced,
                        contentPadding = PaddingValues(2.dp),
                    ) {
                        T(if (reduced) "—" else "$speed ×", 14, true, sun)
                    }
                }
            }
        }
        Row(fill.horizontalScroll(rememberScrollState()), tinyGap, mid) {
            ch.forEachIndexed { n, p ->
                Box(Modifier.size(48.dp).semantics {
                    selected = i == n
                    contentDescription = "第${n + 1}幕 " + p.title
                }.clip(little).clickable { move(n) }, contentAlignment = Alignment.Center) {
                    Box(fill.height(if (n == i) 9.dp else 5.dp).clip(pill)
                        .background(if (n == i) palette.primary
                            else if (n < i) Color(0xff83a982) else palette.outlineVariant))
                }
            }
            if (i > 0) Link("从头开始") { move(0) }
        }
        Crossfade(section, animationSpec = tween(if (reduced) 0 else 260), label = "story") { p ->
            Column(verticalArrangement = tinyGap) {
                Label("${w.city}   /   ${p.time}")
                T(p.title, 23, true)
                T(p.text, 16)
            }
        }
        Row(fill, Arrangement.SpaceBetween, mid) {
            Portrait(if (d.guide == 0) Look(hair = 1, extra = 2) else Look(hair = 3, tone = 6),
                Modifier.size(44.dp).background(Peach, CircleShape), true, animated = true, speaking = v.narratorActive)
            Link(if (v.narrationRequest.isNotBlank()) "停止朗读" else guideNames[d.guide] + "朗读") {
                v.narrate(if (v.narrationRequest.isNotBlank()) "" else line)
            }
            Link("重播") { v.narrate(line) }
            VoiceCapture("语音指令", "下一幕、上一幕、重播、返回计划或停止朗读") {
                heard = it.take(100); popup = "command"
            }
        }
        if (job != null && job.career == 0 && job.slot == 0 && preview < 0) {
            Act("进入取景框  ·  三种用光", light = true) { v.narrate(""); popup = "camera" }
            d.photoNote(job).takeIf { it.isNotBlank() }?.let { Hint(it) }
        }
        if (job != null && job.state == 0) {
            Panel(bg = palette.surfaceVariant) {
                Label("情境选择   /   假如今天下雨")
                T("你想怎么安排这一幕？", 16, true)
                d.choices[job.key]?.let { Hint("已选方案 · $it") }
                if (preview >= 0) {
                    Hint("现在只预演，离开这一幕会还原。")
                    Link("结束预演") { preview = -1 }
                    Link("查看差异并同步") { option = preview; popup = "compare" }
                }
                Link("选择另一种安排  →") { popup = "branch" }
            }
        }
        d.changes.values.filter { it.before.career == w.career && it.after in d.jobs &&
            (it.after == job || (it.before.day == date && it.after.day != date && i == ch.lastIndex)) }
            .forEach { change ->
                Link("撤销上次调整 · " + change.after.title) {
                    v.save(v.life.undoChange(change.before.key)); preview = -1; fixed = -1
                    v.say("已恢复原任务与备注，预约不变")
                }
            }
        Row(fill, space) {
            Act("上一幕", Modifier.weight(1f), true, i > 0) { move(i - 1) }
            Act(if (i == ch.lastIndex) "写下今日复盘" else "下一幕", Modifier.weight(1f)) {
                if (i < ch.lastIndex) {
                    move(i + 1)
                } else {
                    v.save(d.copy(rehearsed = d.rehearsed + w.career))
                    val seed = d.careerJobs.filter { it.day == date && it.state != 2 }
                        .map { d.photoNote(it) }.filter { it.isNotBlank() }.joinToString("\n")
                    v.startReview(w.career, date, seed, d.careerJobs.filter { it.day == date && it.state != 2 }.singleOrNull()?.key)
                }
            }
        }
        if (i == ch.lastIndex)
            Link("完成推演，去看现实旅程") {
                v.save(d.copy(rehearsed = d.rehearsed + w.career))
                v.go("journey")
            }
        Panel {
            Section("当天参考", if (v.loading) "更新中…" else "联网更新") { if (!v.loading) popup = "reference" }
            Hint("Open-Meteo  ·  " + info?.weather.orEmpty().ifBlank { "预报暂不可用" })
            Hint("OSRM  ·  " + info?.travel.orEmpty().ifBlank { "暂无估时" } + "，使用城市示例点，不代表实时路况。")
            if (info != null && info.link.startsWith("https://")) {
                Link("Stack Exchange · " + info.reference) {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.link)))
                    }
                }
            } else Hint("Stack Exchange  ·  暂无公开经验参考")
            Hint("更新仅使用城市、日期和职业类别，不读取定位。场景和选择用于预演。")
        }
        Link("返回每日计划") { plan() }
    }
    if (popup == "index")
        Pop("故事目录", { popup = "" }) {
            ch.forEachIndexed { n, p ->
                Menu(
                    if (n == i) Icons.Default.PlayArrow else Icons.AutoMirrored.Filled.List,
                    p.title,
                    p.time,
                ) {
                    move(n)
                    popup = ""
                }
            }
        }
    if (popup == "scenes")
        Pop("选择场景", { popup = "" }) {
            Act("跟随故事切换") {
                fixed = -1
                popup = ""
            }
            scenes.indices.chunked(2).forEach { row ->
                Row(fill, tinyGap) {
                    row.forEach { j ->
                        Column(
                            Modifier.weight(1f).clip(little).clickable {
                                fixed = j
                                popup = ""
                            }
                        ) {
                            Scene(j, d.look, fill.aspectRatio(16 / 9f), w.career, false)
                            T(scenes[j], 14, true)
                        }
                    }
                }
            }
        }
    if (popup == "branch" && job != null)
        Pop("改变这一天", { popup = "" }) {
            Hint("先比较新旧安排，再选择预演或同步。已预约的场次不受影响。")
            listOf(
                    "改为室内练习" to "不超过 20 分钟 · 零预算",
                    "以雨天为主题" to "15 分钟 · 室内观察",
                    "顺延至下一天" to "保留任务内容和费用",
                )
                .forEachIndexed { n, p ->
                    Menu(Icons.Default.PlayArrow, p.first, p.second) {
                        option = n
                        popup = "compare"
                    }
                }
        }
    if (popup == "compare" && job != null) {
        val proposal = d.branch(job, option)
        val next = proposal.jobs.first { it.key == job.key }
        Pop("对比两种安排", { popup = "" }) {
            listOf("当前任务" to job, "新安排" to next).forEach { (name, item) ->
                Label(name + "   /   " + item.day)
                T(item.title, 17, true)
                Hint(kinds[item.kind] + "  ·  " + item.minutes + " 分钟  ·  ¥" + item.cost)
                Hint(item.detail.ifBlank { "暂无备注" })
            }
            Hint("同步仅更新这项任务，保留预约。再次编辑前可撤销本次调整。")
            Act("仅预演", light = true) { preview = option; popup = "" }
            Act("同步到计划", enabled = next != job) {
                preview = -1; fixed = if (option == 1) 7 else -1
                v.save(proposal)
                if (next.day != date) {
                    idx = chapters(proposal, date).lastIndex
                    val revised = v.life
                    v.save(revised.copy(bookmarks = revised.bookmarks + (scope to "20:30")))
                }
                popup = ""
                v.say("已同步，预约不变")
            }
            Link("取消") { popup = "" }
        }
    }
    if (popup == "camera" && job != null) LightPractice(job) { popup = "" }
    if (popup == "reference") Pop("更新这一天的资料", { popup = "" }) {
        T("只请求本次资料。服务会收到网络请求及以下信息。", 16, true)
        Hint("Open-Meteo 接收城市示例坐标和日期。OSRM 接收示例起终点。Stack Exchange 接收职业对应的公开搜索词。不会读取精确定位、姓名、复盘或预约。")
        Act("同意并更新一次") { popup = ""; v.fetch() }
        Link("保持离线") { popup = "" }
    }
    if (popup == "command") Pop("核对语音指令", { popup = "" }) {
        Field(heard, "识别结果，可修改") { heard = it.take(100) }
        val answer = spokenAction(heard)
        Hint("下一幕、上一幕、重播、返回计划、停止朗读。未确认不会执行。")
        val available = when (answer) {
            null -> false
            SpokenAction.FORWARD -> i < ch.lastIndex
            SpokenAction.BACK -> i > 0
            else -> true
        }
        Act(if (available) "执行 · " + answer?.phrase else "请更正或选择其他指令", enabled = available) {
            popup = ""
            when (answer) {
                SpokenAction.FORWARD -> move(i + 1)
                SpokenAction.BACK -> move(i - 1)
                SpokenAction.REPEAT -> v.narrate(line)
                SpokenAction.PLAN -> plan()
                SpokenAction.STOP -> v.narrate("")
                null -> Unit
            }
        }
        Link("取消") { popup = "" }
    }
}
