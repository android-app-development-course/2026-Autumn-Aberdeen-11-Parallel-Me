package life.parallel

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

@Composable
fun Studio(shop: Boolean) {
    val v = vm
    val d = data
    var cat by remember { mutableIntStateOf(0) }
    var a by remember { mutableStateOf(d.look) }
    var name by remember { mutableStateOf(d.name) }
    var guide by remember { mutableIntStateOf(d.guide) }
    var buy by remember { mutableStateOf(false) }
    val idx =
        if (shop) listOf(a.shirt, a.pants, a.extra)[cat]
        else listOf(a.hair, a.tone, a.face, a.skin, a.eyes, a.brows, a.smile, a.detail)[cat]
    val locked = "$cat-$idx" !in d.owned
    val short = compactHeight
    val height = if (short) 126 else 210
    Column(Modifier.fillMaxSize().padding(horizontal = 17.dp), tinyGap) {
        Section(if (shop) "我的衣橱" else if (d.created) "换个新造型" else "捏个平行世界的你", "还原") { a = d.look }
        Box(fill.height(height.dp).clip(round).background(if (shop) Peach else Sage)) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    Color.White.copy(.53f),
                    size.height * .55f,
                    androidx.compose.ui.geometry.Offset(size.width / 2, size.height * .63f),
                )
                for (i in 0..5) {
                    val x = listOf(.14f, .24f, .11f, .82f, .89f, .78f)[i] * size.width
                    val y = listOf(.22f, .51f, .73f, .18f, .56f, .81f)[i] * size.height
                    val z = if (i % 2 == 0) 6.dp.toPx() else 3.dp.toPx()
                    drawRoundRect(
                        if (i % 2 == 0) Color(0xffffb547) else Color.White,
                        androidx.compose.ui.geometry.Offset(x - z, y - z / 3),
                        androidx.compose.ui.geometry.Size(2 * z, z * .67f),
                    )
                    drawRoundRect(
                        if (i % 2 == 0) Color(0xffffb547) else Color.White,
                        androidx.compose.ui.geometry.Offset(x - z / 3, y - z),
                        androidx.compose.ui.geometry.Size(z * .67f, 2 * z),
                    )
                }
            }
            Portrait(a, Modifier.fillMaxSize().padding(5.dp), !shop, animated = true)
            T(
                if (shop) "全身预览" else "免费造型",
                11,
                true,
                Forest,
                Modifier.align(Alignment.BottomStart)
                    .padding(11.dp)
                    .background(Color.White.copy(.76f), pill)
                    .padding(8.dp, 4.dp),
            )
        }
        Choices(if (shop) garmentCats else skinCats, cat) {
            cat = it
            if (shop) a = d.look
        }
        key(cat) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), tinyGap) {
                if (!shop && cat in listOf(1, 3)) {
                    val colors = if (cat == 1) hairColors else skins
                    colors.indices.chunked(4).forEach { row ->
                        Row(fill, tinyGap, mid) {
                            row.forEach { i ->
                                Box(
                                    Modifier.weight(1f)
                                        .height(75.dp)
                                        .clip(little)
                                        .background(Color(colors[i]))
                                        .clickable { a = a.withPart(cat, i) }
                                        .semantics { contentDescription = skinCats[cat] + (i + 1) },
                                    Alignment.Center,
                                ) {
                                    if (idx == i)
                                        Icon(
                                            Icons.Default.Check,
                                            "已选",
                                            Modifier.background(Forest, CircleShape).padding(4.dp),
                                            Color.White,
                                        )
                                }
                            }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                } else {
                    val labels = if (shop) closet[cat].map { it.name } else parts[cat]
                    labels.indices.chunked(3).forEach { row ->
                        Row(fill, tinyGap) {
                            row.forEach { i ->
                                val look = if (shop) a.wear(cat, i) else a.withPart(cat, i)
                                val pic =
                                    if (shop && cat == 1 && look.shirt == 3) look.copy(shirt = 0)
                                    else look
                                Column(
                                    Modifier.weight(1f)
                                        .clip(little)
                                        .background(
                                            if (idx == i) palette.surfaceVariant
                                            else palette.surface
                                        )
                                        .border(
                                            if (idx == i) 2.dp else 1.dp,
                                            if (idx == i) palette.primary
                                            else palette.outlineVariant,
                                            little,
                                        )
                                        .clickable { a = pic }
                                        .padding(5.dp),
                                    horizontalAlignment = center,
                                ) {
                                    Portrait(
                                        if (!shop && cat in 0..3) pic.copy(extra = 0) else pic,
                                        fill.height(if (shop) 99.dp else 72.dp),
                                        !shop,
                                    )
                                    T(labels[i], 13, true, lines = 1)
                                    if (shop)
                                        Hint(
                                            if ("$cat-$i" in d.owned) "已拥有"
                                            else "◆ ${closet[cat][i].price}"
                                        )
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        if (!shop && !d.created) {
            Field(name, "你的昵称") { name = it.take(14) }
            Choices(listOf("暖暖 · 温和", "小曜 · 简洁"), guide) { guide = it }
        }
        Act(
            if (!shop) "保存平行身份" else if (locked) "兑换并穿上   ◆ ${closet[cat][idx].price}" else "穿上这一套",
            fill.padding(bottom = 10.dp),
        ) {
            if (!shop) {
                if (name.isBlank()) v.say("给自己取一个昵称吧")
                else {
                    v.save(d.copy(look = a, name = name.trim(), created = true, guide = guide))
                    if (d.created) v.back() else v.go("world")
                    v.say(if (d.created) "形象已保存" else "见面礼 · 200 颗宝石已到账")
                }
            } else if (locked) buy = true
            else {
                v.save(d.copy(look = a))
                v.say("穿搭已更新")
            }
        }
    }
    if (buy) {
        val item = closet[cat][idx]
        Pop("兑换${item.name}", { buy = false }) {
            Portrait(a, fill.height(190.dp))
            T("余额 ${d.gems} 颗，需支付 ${item.price} 颗。")
            Act(if (d.gems < item.price) "宝石不足 · 去做任务" else "确认兑换并穿上") {
                if (d.gems < item.price) v.go("plan")
                else {
                    v.save(d.copy(look = a).equip(cat, idx))
                    v.say("新装已加入衣橱")
                }
                buy = false
            }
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
    val now = d.jobs.filter { it.day == today() && it.state != 2 }
    val pending = now.firstOrNull { it.state == 0 }
    val started = d.jobs.isNotEmpty()
    val c = d.wish.career
    Page {
        Head(
            "${date.monthValue} 月 ${date.dayOfMonth} 日    /    星期${"一二三四五六日"[date.dayOfWeek.value-1]}",
            if (compactWidth) "${d.name.take(5)}，今天试什么？" else "${d.name}，今天想试试什么？",
        )
        Box(fill.heightIn(min = 208.dp).clip(round).background(Peach)) {
            Box(Modifier.matchParentSize().padding(end = 4.dp), Alignment.BottomEnd) {
                Box(
                    Modifier.fillMaxWidth(.42f)
                        .fillMaxHeight(.88f)
                        .background(
                            Color(0xffffedce),
                            RoundedCornerShape(100.dp, 100.dp, 0.dp, 0.dp),
                        )
                )
                Portrait(d.look, Modifier.fillMaxWidth(.45f).height(194.dp), animated = true)
            }
            Column(
                Modifier.fillMaxWidth(.61f).padding(start = 18.dp, top = 21.dp, bottom = 19.dp),
                space,
            ) {
                T("PARALLEL  /  ME", 11, true, Color(0xff91422a))
                T(if (started) "把好奇心，\n放进今天。" else "先去看看，\n再给自己答案。", 23, true, InkGreen)
                Button(
                    { v.go("chat") },
                    shape = pill,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = Forest,
                            contentColor = Color.White,
                        ),
                ) {
                    Text("和${guideNames[d.guide]}聊聊  →", fontWeight = titleWeight)
                }
            }
        }
        Section("今日探索", "全部计划  →") { v.go("plan") }
        Column(
            fill.clip(round).background(palette.surface).clickable {
                if (started) {
                    v.day = today()
                    v.go("story")
                } else v.go("chat")
            }
        ) {
            Scene(if (started) workScenes[c] else 6, d.look, fill.aspectRatio(16 / 9f), c)
            Row(fill.padding(16.dp), space, mid) {
                Column(Modifier.weight(1f), tinyGap) {
                    Label(
                        if (!started) "还没有计划"
                        else "${careers[c]}   /   ${now.count{it.state==1}}  /  ${now.size} 已完成"
                    )
                    T(
                        pending?.title
                            ?: if (!started) "聊出第一份计划"
                            else if (now.isEmpty()) "今天留白，去故事里走走" else "做完啦，回看今天的故事",
                        17,
                        true,
                    )
                }
                Icon(
                    Icons.Default.PlayArrow,
                    "开始",
                    Modifier.background(palette.primary, CircleShape).padding(9.dp),
                    palette.onPrimary,
                )
            }
        }
        Section("换一种生活试试")
        Panel {
            careers.forEachIndexed { i, title ->
                Row(
                    fill
                        .clip(little)
                        .clickable {
                            v.save(
                                d.copy(
                                    draft = Wish(career = i, known = setOf("career")),
                                    messages =
                                        listOf(
                                            Message("我想试试$title", true),
                                            Message(questions.getValue("goal")),
                                        ),
                                )
                            )
                            v.go("chat")
                        }
                        .padding(vertical = 6.dp),
                    space,
                    mid,
                ) {
                    Scene(workScenes[i], d.look, Modifier.size(94.dp, 57.dp).clip(little), i, false)
                    Column(Modifier.weight(1f)) {
                        T(title, 16, true)
                        Hint(themes[i])
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        }
    }
}
