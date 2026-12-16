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

fun chapters(l: Life, day: String): List<Chapter> {
    val w = l.wish
    val info = l.info.takeIf { it.day == day && it.city == w.city && it.career == w.career }
    val jobs = l.jobs.filter { it.day == day && it.state != 2 }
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
    val choice = l.choices[day]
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
                    if (j.kind == 1) 4 else workScenes[j.career],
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

fun Life.branch(job: Job, option: Int): Life {
    if (job.state != 0 || job !in jobs) return this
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
                    title = listOf("记录雨天窗外的倒影", "观察雨天的线上订单节奏", "写一个雨天的开场")[job.career],
                    detail = "以雨天为故事条件，在室内观察，留下三个细节。",
                    kind = 0,
                    cost = 0,
                    minutes = 15,
                    manual = true,
                )
            else -> job.copy(day = maxOf(job.day, today()).plusDays(1), manual = true)
        }
    return copy(
        jobs = jobs.map { if (it.key == job.key) next else it },
        choices = choices + (job.day to if (option == 2) "改期至 ${next.day}" else next.title),
    )
}

@Composable
fun Story() {
    val v = vm
    val d = data
    val date = v.day
    val w = d.wish
    var idx by remember(date) { mutableIntStateOf(0) }
    var fixed by remember { mutableIntStateOf(-1) }
    var action by remember { mutableIntStateOf(0) }
    var speed by remember { mutableIntStateOf(1) }
    var paused by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf("") }
    val ch = chapters(d, date)
    val i = idx.coerceIn(0, ch.lastIndex)
    val section = ch[i]
    val job = section.task
    val scene = if (fixed < 0) section.scene else fixed
    val ctx = LocalContext.current
    val info = d.info.takeIf { it.day == date && it.city == w.city && it.career == w.career }
    val list = rememberScrollState()
    LaunchedEffect(i) { list.scrollTo(0) }
    Column(Modifier.fillMaxSize().verticalScroll(list).padding(17.dp), space) {
        Row(fill, Arrangement.SpaceBetween, mid) {
            PickDay(date) { v.day = it }
            Link("故事目录   ${i+1} / ${ch.size}") { popup = "index" }
        }
        Box(fill.clip(round).background(Forest)) {
            Column {
                Scene(
                    scene,
                    d.look,
                    fill.aspectRatio(16 / 9f),
                    job?.career ?: w.career,
                    !paused,
                    speed,
                    action,
                )
                Row(fill.padding(horizontal = 12.dp), Arrangement.SpaceBetween, mid) {
                    TextButton({ popup = "scenes" }, contentPadding = PaddingValues(3.dp)) {
                        T(scenes[scene] + " ▾", 13, true, Cream)
                    }
                    TextButton(
                        { action = (action + 1) % 4 },
                        contentPadding = PaddingValues(3.dp),
                    ) {
                        T(listOf("随剧情", "散步", "工作", "挥手")[action], 13, true, Cream)
                    }
                    TextButton({ paused = !paused }, contentPadding = PaddingValues(3.dp)) {
                        T(if (v.reduced) "静态" else if (paused) "继续" else "暂停", 13, true, Cream)
                    }
                    TextButton(
                        { speed = if (speed == 1) 2 else 1 },
                        contentPadding = PaddingValues(2.dp),
                    ) {
                        T("$speed ×", 14, true, sun)
                    }
                }
            }
        }
        Row(fill, tinyGap) {
            ch.forEachIndexed { n, _ ->
                Box(
                    Modifier.weight(1f)
                        .height(5.dp)
                        .clip(pill)
                        .background(
                            if (n == i) palette.primary
                            else if (n < i) Color(0xff83a982) else palette.outlineVariant
                        )
                )
            }
        }
        Crossfade(section, animationSpec = tween(if (v.reduced) 0 else 260), label = "story") { p ->
            Column(verticalArrangement = tinyGap) {
                Label("${w.city}   /   ${p.time}")
                T(p.title, 23, true)
                T(p.text, 16)
            }
        }
        if (job != null && job.state == 0) {
            Panel(bg = palette.surfaceVariant) {
                Label("情境选择   /   假如今天下雨")
                T("你想怎么安排这一幕？", 16, true)
                d.choices[date]?.let { Hint("上次选择 · $it") }
                Link("选择另一种安排  →") { popup = "branch" }
            }
        }
        Row(fill, space) {
            Act("上一幕", Modifier.weight(1f), true, i > 0) { idx = i - 1 }
            Act(if (i == ch.lastIndex) "写下今日复盘" else "下一幕", Modifier.weight(1f)) {
                if (i < ch.lastIndex) {
                    if (fixed == 7 && d.choices[date] != null) fixed = -1
                    idx = i + 1
                } else {
                    v.save(d.copy(rehearsed = d.rehearsed + w.career))
                    v.selected = ""
                    v.go("journal")
                }
            }
        }
        if (i == ch.lastIndex)
            Link("完成推演，去看现实旅程") {
                v.save(d.copy(rehearsed = d.rehearsed + w.career))
                v.go("journey")
            }
        Panel {
            Section("当天参考", if (v.loading) "更新中…" else "联网更新") { v.fetch() }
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
        Link("返回每日计划") { v.go("plan") }
    }
    if (popup == "index")
        Pop("故事目录", { popup = "" }) {
            ch.forEachIndexed { n, p ->
                Menu(
                    if (n == i) Icons.Default.PlayArrow else Icons.AutoMirrored.Filled.List,
                    p.title,
                    p.time,
                ) {
                    idx = n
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
            Hint("确认选项会直接更新计划，不会修改已预约的场次。")
            listOf(
                    "改为室内练习" to "不超过 20 分钟 · 零预算",
                    "以雨天为主题" to "15 分钟 · 室内观察",
                    "顺延至下一天" to "保留任务内容和费用",
                )
                .forEachIndexed { n, p ->
                    Menu(Icons.Default.PlayArrow, p.first, p.second) {
                        v.save(d.branch(job, n))
                        fixed = if (n == 1) 7 else -1
                        popup = ""
                        v.say("计划已同步更新")
                    }
                }
        }
}
