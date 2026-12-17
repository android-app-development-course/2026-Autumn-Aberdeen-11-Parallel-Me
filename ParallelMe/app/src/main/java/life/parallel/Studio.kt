package life.parallel

import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.LocalDate
import kotlin.math.roundToInt

val skinCats = listOf("发型", "发色", "脸型", "肤色", "眼睛", "眉毛", "嘴型", "细节")
val garmentCats = listOf("上装", "下装", "配饰")
val parts =
    listOf(
        hairstyles,
        emptyList(),
        faces,
        emptyList(),
        listOf("亮晶晶", "豆豆眼", "眯眯笑", "眨眨眼"),
        listOf("自然眉", "平直眉", "扬起眉", "小弯眉"),
        listOf("开怀", "微笑", "好奇", "俏皮"),
        listOf("清爽", "小雀斑", "耳钉", "泪痣"),
    )

fun Look.withPart(cat: Int, i: Int) =
    when (cat) {
        0 -> copy(hair = i)
        1 -> copy(tone = i)
        2 -> copy(face = i)
        3 -> copy(skin = i)
        4 -> copy(eyes = i)
        5 -> copy(brows = i)
        6 -> copy(smile = i)
        else -> copy(detail = i)
    }

private val lookSaver = Saver<Look, String>(
    save = { json.toJson(it) },
    restore = { json.fromJson(it, Look::class.java) },
)

@Composable
fun Studio(shop: Boolean) {
    val v = vm
    val d = data
    var cat by rememberSaveable { mutableIntStateOf(0) }
    var look by rememberSaveable(stateSaver = lookSaver) { mutableStateOf(d.look) }
    var name by rememberSaveable { mutableStateOf(d.name) }
    var guide by rememberSaveable { mutableIntStateOf(d.guide) }
    var buy by remember { mutableStateOf(false) }
    // Reference photos never enter a saved instance state or account backup.
    var reference by remember { mutableStateOf<Uri?>(null) }
    var hairFilters by remember { mutableStateOf(emptySet<HairFilter>()) }
    val missing = if (shop) d.unowned(look) else emptyList()
    val total = missing.sumOf { it.item.price }
    val zoom = !shop && cat in 4..7
    val large = LocalDensity.current.fontScale > 1.22f
    val columns = if (large || compactWidth) 2 else 3
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // When the keyboard or landscape leaves too little height, the whole form scrolls.
        val singleScroll = maxHeight < (if (large) 500.dp else 408.dp)
        val stage = when {
            singleScroll -> 136.dp
            maxHeight < 565.dp || large -> 148.dp
            maxHeight < 670.dp -> 172.dp
            else -> 202.dp
        }
        val outer = if (singleScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(Modifier.fillMaxSize().then(outer), tinyGap) {
            Row(fill, tinyGap, mid) {
                T(if (shop) "我的衣橱" else if (d.created) "我的造型" else "平行身份",
                    if (compactWidth) 17 else 19, true, modifier = Modifier.weight(1f))
                if (!shop) ReferenceControl(reference) { reference = it }
                Link("还原") {
                    look = d.look
                    hairFilters = emptySet()
                    name = d.name
                    guide = d.guide
                }
            }
            Row(fill.height(stage), tinyGap) {
                reference?.let { ReferencePane(it, Modifier.weight(1f).fillMaxHeight()) }
                PreviewStage(look, shop, zoom, Modifier.weight(1f).fillMaxHeight())
            }
            Choices(if (shop) garmentCats else skinCats, cat) { cat = it }
            key(cat) {
                val options =
                    if (singleScroll) fill
                    else fill.weight(1f).verticalScroll(rememberScrollState())
                Column(options, tinyGap) {
                    if (!shop && !d.created && cat == 0) {
                        Field(name, "你的昵称") { name = it.take(14) }
                        Choices(listOf("暖暖 · 温和", "小曜 · 简洁"), guide) { guide = it }
                    }
                    if (shop) {
                        val pending = missing.isNotEmpty()
                        T(
                            if (pending) "试穿中  ·  ${missing.size} 件待兑换  ·  合计 $total 颗"
                            else if (look == d.look) "当前穿搭  ·  已拥有"
                            else "试穿中  ·  全部已拥有",
                            14, true, palette.onSurfaceVariant
                        )
                        if (look.shirt == DRESS) {
                            Hint("连衣裙代替上装和下装。选择下装会换回蜜橘夹克。")
                        } else if (cat == 0) {
                            Hint("可跨分类搭配。选连衣裙会移除试穿的下装。")
                        }
                    }
                    if (!shop && cat == 0) {
                        HairControls(hairFilters) { hairFilters = hairFilters.toggleHair(it) }
                    }
                    if (!shop && cat == 2) {
                        FineTune("脸宽", look.faceWidth, "窄", "宽") { look = look.copy(faceWidth = it) }
                        FineTune("脸长", look.faceLength, "短", "长") { look = look.copy(faceLength = it) }
                    }
                    if (!shop && cat == 4) {
                        FineTune("眼睛大小", look.eyeSize, "小", "大") { look = look.copy(eyeSize = it) }
                    }
                    if (!shop && cat in listOf(1, 3)) {
                        ColorGrid(look, cat) { look = it }
                    } else {
                        PartsGrid(look, cat, columns, shop, hairFilters) { look = it }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
            Act(
                when {
                    !shop -> "保存平行身份"
                    total > 0 -> "兑换并穿上   ◆ $total"
                    else -> "穿上这一套"
                },
                fill.padding(bottom = 10.dp),
            ) {
                when {
                    !shop && name.isBlank() -> {
                        cat = 0
                        v.say("给自己取一个昵称吧")
                    }
                    !shop -> {
                        v.save(v.life.copy(look = look, name = name.trim(), created = true, guide = guide))
                        if (d.created) v.back() else v.go("world")
                        v.say(if (d.created) "形象已保存" else "见面礼 · 200 颗宝石已到账")
                    }
                    total > 0 -> buy = true
                    else -> {
                        v.save(v.life.equipOutfit(look))
                        v.say("穿搭已更新")
                    }
                }
            }
        }
    }
    if (buy) {
        Pop("确认这套穿搭", { buy = false }) {
            Portrait(look, fill.height(144.dp))
            look.outfit().forEach { piece ->
                Row(fill, space, mid) {
                    T(piece.item.name, 16, true, modifier = Modifier.weight(1f))
                    if (piece in missing) T("◆ ${piece.item.price}", 15, true)
                    else Hint("已拥有")
                }
            }
            HorizontalDivider(color = palette.outlineVariant)
            T("合计 $total 颗  ·  余额 ${d.gems} 颗", 16, true)
            val enough = d.gems >= total
            if (!enough) Hint("还差 ${total - d.gems} 颗。可以先换一件已拥有的衣服，试穿不会扣除宝石。")
            if (enough) Act("确认兑换并穿上") {
                if (buy) {
                    buy = false
                    val before = v.life
                    val after = before.equipOutfit(look)
                    if (after == before) v.say("余额或穿搭已变化，请重新确认")
                    else {
                        v.save(after)
                        v.say("已穿上新装 · 剩余 ${after.gems} 颗宝石")
                    }
                }
            }
            Act(if (enough) "取消，继续试穿" else "保留搭配，继续试穿", light = true) { buy = false }
        }
    }
}

@Composable
private fun PreviewStage(look: Look, shop: Boolean, zoom: Boolean, modifier: Modifier) {
    Box(modifier.clip(round).background(if (shop) Peach else Sage), Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                Color.White.copy(.51f), size.height * .59f,
                androidx.compose.ui.geometry.Offset(size.width / 2, size.height * .66f),
            )
            listOf(.13f to .29f, .22f to .66f, .84f to .74f, .9f to .23f).forEachIndexed { i, (x, y) ->
                val r = if (i % 2 == 0) 6.dp.toPx() else 3.dp.toPx()
                val c = if (i % 2 == 0) Color(0xffecaa45) else Color.White
                drawLine(c, androidx.compose.ui.geometry.Offset(size.width*x-r, size.height*y),
                    androidx.compose.ui.geometry.Offset(size.width*x+r, size.height*y), 2.5.dp.toPx())
                drawLine(c, androidx.compose.ui.geometry.Offset(size.width*x, size.height*y-r),
                    androidx.compose.ui.geometry.Offset(size.width*x, size.height*y+r), 2.5.dp.toPx())
            }
        }
        Portrait(look, Modifier.fillMaxSize(), head = !shop, animated = !zoom, zoom = zoom)
    }
}

@Composable
private fun HairControls(chosen: Set<HairFilter>, select: (HairFilter) -> Unit) {
    Row(fill, tinyGap, mid) {
        HairFilter.entries.forEach { option ->
            val on = option in chosen
            Box(
                Modifier.weight(1f).clip(little)
                    .background(if (on) palette.primary else palette.surface)
                    .border(1.dp, if (on) palette.primary else palette.outlineVariant, little)
                    .toggleable(value = on, role = Role.Checkbox) { select(option) }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 5.dp),
                Alignment.Center,
            ) {
                T(option.label, 14, true, if (on) palette.onPrimary else palette.onSurface)
            }
        }
    }
}

@Composable
private fun FineTune(title: String, current: Float, low: String, high: String, change: (Float) -> Unit) {
    val value = current.adjustment()
    val label = when {
        value < 0f -> "$low ${(-10 * value).roundToInt()}"
        value > 0f -> "$high ${(10 * value).roundToInt()}"
        else -> "适中"
    }
    Row(fill, tinyGap, mid) {
        T(title, 15, true, modifier = Modifier.weight(1f))
        Hint(label)
        Link("重置") { change(0f) }
    }
    Slider(
        value, { change(it.adjustment()) },
        modifier = fill.semantics { contentDescription = title; stateDescription = label },
        valueRange = -1f..1f, steps = 19,
    )
}

@Composable
private fun ColorGrid(a: Look, cat: Int, select: (Look) -> Unit) {
    val colors = if (cat == 1) hairColors else skins
    val idx = if (cat == 1) a.tone else a.skin
    colors.indices.chunked(4).forEach { row ->
        Row(fill, tinyGap, mid) {
            row.forEach { i ->
                val isSelected = idx == i
                Box(
                    Modifier.weight(1f)
                        .height(70.dp)
                        .clip(little)
                        .background(Color(colors[i]))
                        .clickable { select(a.withPart(cat, i)) }
                        .semantics {
                            contentDescription = skinCats[cat] + (i + 1)
                            selected = isSelected
                        },
                    Alignment.Center,
                ) {
                    if (isSelected) Icon(
                        Icons.Default.Check, "已选",
                        Modifier.background(Forest, CircleShape).padding(4.dp), Color.White,
                    )
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun PartsGrid(
    a: Look, cat: Int, columns: Int, shop: Boolean,
    filters: Set<HairFilter>, select: (Look) -> Unit,
) {
    val d = data
    val labels = if (shop) closet[cat].map { it.name } else parts[cat]
    val shown = if (!shop && cat == 0) filters.matchingStyles() else labels.indices.toList()
    shown.chunked(columns).forEach { row ->
        Row(fill, tinyGap) {
            row.forEach { i ->
                val pic = if (shop) a.tryOn(cat, i) else a.withPart(cat, i)
                val on = pic == a
                Column(
                    Modifier.weight(1f)
                        .clip(little)
                        .background(if (on) palette.surfaceVariant else palette.surface)
                        .border(if (on) 2.dp else 1.dp, if (on) palette.primary else palette.outlineVariant, little)
                        .clickable { select(pic) }
                        .semantics { selected = on }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = center,
                ) {
                    Portrait(
                        if (!shop && cat in 0..3) pic.copy(extra = 0) else pic,
                        fill.height(if (shop) 99.dp else 72.dp),
                        head = !shop,
                        zoom = !shop && cat in 4..7,
                    )
                    T(labels[i], 14, true, align = TextAlign.Center)
                    if (shop) {
                        Hint(if ("$cat-$i" in d.owned) "已拥有" else "◆ ${closet[cat][i].price}")
                    }
                }
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
fun Gems() {
    val v = vm
    val d = data
    Page {
        Head("MY TREASURES", "宝石与足迹")
        Panel(bg = palette.surfaceVariant) {
            Row(fill, space, mid) {
                Gem()
                T("${d.gems} 颗宝石", 24, true)
            }
            Hint("初次见面 +200。今日及以前的任务每项首次完成 +50，每日最多 5 项。完成第 3 项再得 100，今日复盘 +30。")
            val key = "daily/" + today()
            val got = d.trades.any { it.key == key }
            Act(if (got) "今日已领取" else "领取每日补给  +30", enabled = !got) {
                v.save(d.reward(key, "每日补给", 30))
            }
            Link("去衣橱看看  →") { v.go("closet") }
        }
        Section("探索徽章")
        Panel {
            listOf(
                    "踏出第一步" to (d.finished > 0),
                    "三个小小成就" to (d.finished >= 3),
                    "故事收藏家" to d.rehearsed.isNotEmpty(),
                    "手记作者" to d.posts.isNotEmpty(),
                    "认真生活" to (d.reviews.size >= 3),
                )
                .forEach { (label, yes) ->
                    Row(fill, tinyGap, mid) {
                        Icon(
                            if (yes) Icons.Default.Star else Icons.Default.Lock,
                            null,
                            tint = if (yes) Color(0xffcf872b) else palette.outline,
                        )
                        T(label, 14, yes)
                    }
                }
        }
        Section("收支明细")
        d.trades.forEach { t ->
            Row(fill, space, mid) {
                Column(Modifier.weight(1f)) {
                    T(t.label, 14, true)
                    Hint(t.day)
                }
                Label(if (t.amount >= 0) "+${t.amount}" else "${t.amount}")
            }
        }
    }
}

@Composable
fun Home() {
    val d = data
    val v = vm
    val date = LocalDate.now()
    val home = d.homeSummary(date.toString())
    val started = home.route != "chat"
    val career = d.wish.career
    val focus = d.draft?.career ?: career.takeIf { d.messages.isNotEmpty() || started }
    var preview by remember { mutableIntStateOf(-1) }
    Page {
        Row(fill, Arrangement.SpaceBetween, mid) {
            Column(Modifier.weight(1f)) {
                Hint("${date.monthValue} 月 ${date.dayOfMonth} 日   /   星期${"一二三四五六日"[date.dayOfWeek.value-1]}")
                T("你好，${d.name}", 21, true, lines = 1)
            }
            Link("和${guideNames[d.guide]}聊聊  →") { v.go("chat") }
        }
        TodayHero(d, home.label, home.title, home.action) {
            if (home.route == "journal") {
                val done = d.careerJobs.firstOrNull { it.day == date.toString() && it.state == 1 }
                v.startReview(d.wish.career, date.toString(), done?.let { d.photoNote(it) }.orEmpty(), done?.key)
            } else {
                if (home.route == "story") v.day = date.toString()
                v.go(home.route)
            }
        }
        if (started) {
            Panel(click = { v.go("plan") }) {
                Row(fill, space, mid) {
                    Scene(workScenes[career], d.look, Modifier.size(82.dp, 61.dp).clip(little), career, false)
                    Column(Modifier.weight(1f), tinyGap) {
                        T("${careers[career]}计划", 17, true)
                        Hint(if (home.total > 0) "今天已完成 ${home.done} / ${home.total} 项" else "查看全部任务与日期")
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "全部计划", tint = palette.onSurfaceVariant)
                }
                if (home.total > 0) LinearProgressIndicator(
                    progress = { home.done.toFloat() / home.total },
                    modifier = fill.height(6.dp).clip(pill),
                    color = if (palette.background == Cream) Forest else palette.onSurfaceVariant,
                    trackColor = palette.surfaceVariant
                )
            }
        }
        Section(if (started) "换一种生活试试" else "从好奇的职业开始")
        Column(fill.clip(round).background(palette.surface).border(1.dp, palette.outlineVariant, round)) {
            careers.forEachIndexed { i, title ->
                if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 15.dp), color = palette.outlineVariant)
                Row(
                    fill.clickable { preview = i }.padding(13.dp),
                    space, mid
                ) {
                    Scene(workScenes[i], d.look, Modifier.size(if (compactWidth) 74.dp else 95.dp, 62.dp).clip(little), i, false)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        T(title, 17, true)
                        Hint(when {
                            i == focus -> "继续对话"
                            i in d.drafts -> "有已保存的草案"
                            else -> themes[i]
                        })
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "预览$title", tint = palette.onSurfaceVariant)
                }
            }
        }
    }
    if (preview in careers.indices) CareerPreview(preview, focus) { preview = -1 }
}

@Composable
private fun TodayHero(d: Life, label: String, title: String, action: String, start: () -> Unit) {
    val narrow = compactWidth || LocalDensity.current.fontScale >= 1.25f
    val dark = palette.background != Cream
    val background = if (dark) palette.surfaceVariant else Color(0xffe3ecd9)
    val ink = if (dark) palette.onSurface else InkGreen
    Box(fill.clip(round).background(background)) {
        Box(Modifier.matchParentSize().padding(end = 6.dp), Alignment.BottomEnd) {
            val size = if (narrow) .37f else .42f
            Box(
                Modifier.fillMaxWidth(size)
                    .height(if (narrow) 158.dp else 187.dp)
                    .background(if (dark) Color(0xff486855) else Color(0xfffff5db),
                        RoundedCornerShape(90.dp, 90.dp, 0.dp, 0.dp)),
                Alignment.BottomCenter,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color(0x55f9c169), this.size.width * .3f,
                        androidx.compose.ui.geometry.Offset(this.size.width * .54f, this.size.height * .40f))
                }
                Portrait(d.look, Modifier.fillMaxSize().padding(bottom = 6.dp), animated = true)
            }
        }
        Column(Modifier.padding(start = 18.dp, end = 16.dp, top = 18.dp, bottom = 19.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T(label, 14, true, ink)
            Column(Modifier.fillMaxWidth(if (narrow) .63f else .56f),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val size = if (narrow) 21 else 24
                Text(title, style = androidx.compose.ui.text.TextStyle(
                    lineBreak = androidx.compose.ui.text.style.LineBreak.Heading,
                    fontSize = size.sp, lineHeight = (size * 1.35).sp, fontWeight = titleWeight, color = ink
                ), maxLines = 4, overflow = TextOverflow.Ellipsis)
                Button(start, modifier = Modifier.heightIn(min = 50.dp), shape = pill,
                    contentPadding = PaddingValues(horizontal = if (narrow) 12.dp else 18.dp, vertical = 10.dp)) {
                    Text(action, fontSize = 16.sp, fontWeight = titleWeight, textAlign = TextAlign.Center)
                    if (!narrow) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerPreview(i: Int, focus: Int?, close: () -> Unit) {
    val v = vm
    val d = data
    val old = d.drafts[i]
    val active = d.draft ?: d.wish
    var confirm by remember(i) { mutableStateOf<Boolean?>(null) }
    val finish: (Boolean) -> Unit = { inherit ->
        close()
        v.switchCareer(i, inherit)
    }
    val choose: (Boolean) -> Unit = { inherit ->
        if (old != null || i == focus) confirm = inherit else finish(inherit)
    }
    Pop("${careers[i]} · ${themes[i]}", close) {
        Scene(workScenes[i], d.look, fill.aspectRatio(1.95f).clip(little), i)
        T(listOf(
            "在窗前转动一只杯子，看看顺光、侧光和逆光怎样改变画面。",
            "观察点单、出杯和清洁，记录一家咖啡店的忙碌时刻。",
            "试着用一句话吸引观众，再为同一段故事写出不同的开场。",
        )[i], 16)
        if (confirm == null) {
            if (i == focus || old != null) {
                val saved = if (i == focus) active else old!!.wish
                Panel(bg = palette.surfaceVariant) {
                    Hint(if (i == focus) "当前对话" else "上次的草案")
                    T(saved.summary(), 15, true)
                    if (saved.goal.isNotEmpty()) Hint(saved.goal)
                }
                Act(if (i == focus) "继续当前对话" else "恢复草案与对话") {
                    close()
                    if (i == focus) v.go("chat") else v.restoreCareer(i)
                }
            }
            if (focus != null && i != focus) {
                Hint("可沿用${careers[active.career]}的探索条件，重新确定目标。启用新计划前，原任务保持不变。")
                Act("沿用条件", light = old != null) { choose(true) }
            }
            Act(if (focus == null && old == null) "从这里开始" else "重新开始", light = focus != null || old != null) { choose(false) }
            Link("取消预览", close)
        } else {
            T("将替换${careers[i]}的草案与对话，其他职业保持不变。", 16, true)
            Act("确认替换") { finish(confirm == true) }
            Act("保留原草案", light = true) { confirm = null }
        }
    }
}
