package life.parallel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val tags = listOf("每日小事", "真人观察", "体验心得")
val examples =
    listOf(
        Post(
            "苏晴",
            "原来一杯咖啡从清洁开始",
            "站在吧台旁边的半个小时，我最先注意到的，是咖啡师每次收尾都把台面擦回原样。喜欢香气，也要能接受这样的重复。",
            tags[1],
            Look(hair = 1, shirt = 2),
            time = 3,
            key = "coffee",
            sample = true,
            hearts = 28,
        ),
        Post(
            "小鹿",
            "同一扇窗，下午四点的光最好看",
            "上午、正午和傍晚各拍了一次同一张桌子。没想到打动我的是快要消失的那一小片光。",
            tags[0],
            Look(hair = 8, extra = 1),
            time = 2,
            key = "light",
            sample = true,
            hearts = 16,
        ),
        Post(
            "阿禾",
            "把开头删掉之后",
            "今天试着把一分钟脚本压到四十秒。删完开头，故事反而顺了。明天想录给朋友听听。",
            tags[2],
            Look(hair = 3, tone = 1, shirt = 1),
            time = 1,
            key = "pen",
            sample = true,
            hearts = 11,
        ),
    )

fun Life.feed() = (posts + examples).filter { it.key !in hidden }

@Composable
fun Photo(file: String) {
    if (file.isBlank()) return
    val ctx = LocalContext.current
    val bmp by
        produceState<Bitmap?>(null, file) {
            value =
                withContext(Dispatchers.IO) {
                    runCatching { ctx.openFileInput(file).use { BitmapFactory.decodeStream(it) } }
                        .getOrNull()
                }
        }
    bmp?.let {
        Image(
            it.asImageBitmap(),
            "手记照片",
            fill.heightIn(max = 300.dp).clip(little),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
fun Picture(file: String, select: (String) -> Unit) {
    val v = vm
    val ctx = LocalContext.current
    fun write(img: Bitmap?) {
        if (img == null) return v.say("没有读取到图片")
        runCatching {
                val key = "image-" + id() + ".jpg"
                ctx.openFileOutput(key, 0).use { img.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                select(key)
            }
            .onFailure { v.say("图片保存失败") }
    }
    val photo = rememberLauncherForActivityResult(TakePicturePreview()) { it?.let { write(it) } }
    val album =
        rememberLauncherForActivityResult(GetContent()) { uri ->
            if (uri != null)
                runCatching {
                        val opt = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        ctx.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, opt)
                        }
                        opt.inJustDecodeBounds = false
                        while (maxOf(opt.outWidth, opt.outHeight) / opt.inSampleSize > 1440) opt
                            .inSampleSize *= 2
                        write(
                            ctx.contentResolver.openInputStream(uri)?.use {
                                BitmapFactory.decodeStream(it, null, opt)
                            }
                        )
                    }
                    .onFailure { v.say("图片无法读取，请换一张试试") }
        }
    Photo(file)
    Row(fill, space, mid) {
        Link("选择图片") { runCatching { album.launch("image/*") }.onFailure { v.say("没有可用相册") } }
        Link("拍张照片") { runCatching { photo.launch(null) }.onFailure { v.say("没有可用相机") } }
        if (file != "") Link("移除") { select("") }
    }
}

@Composable
fun Square() {
    val v = vm
    val d = data
    var cat by remember { mutableIntStateOf(0) }
    var hot by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    val posts =
        d.feed()
            .filter {
                (it.title + it.body + it.author).contains(q, true) &&
                    when (cat) {
                        0 -> true
                        4 -> !it.sample
                        5 -> it.key in d.saved
                        else -> it.tag == tags[cat - 1]
                    }
            }
            .sortedByDescending {
                if (hot) (it.hearts + if (it.key in d.liked) 1 else 0).toLong() else it.time
            }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(17.dp),
        verticalArrangement = space,
    ) {
        item { Head("THE SQUARE", "体验广场", "本机社区 · 示例手记和你的发布仅在当前账号内可见。") }
        item {
            Act("＋  发布体验手记") {
                v.selected = ""
                v.go("compose")
            }
        }
        item { Field(q, "搜索标题、内容或作者") { q = it } }
        item { Choices(listOf("全部") + tags + listOf("我的发布", "收藏"), cat) { cat = it } }
        item { Section("${posts.size} 篇手记", if (hot) "按热门 ↓" else "按最新 ↓") { hot = !hot } }
        items(posts, key = { it.key }) { p ->
            Panel(
                click = {
                    v.selected = p.key
                    v.go("post")
                }
            ) {
                Author(p)
                T(p.title, 18, true)
                T(p.body, 14, lines = 3)
                if (p.sample)
                    Scene(
                        when (p.key) {
                            "coffee" -> 5
                            "light" -> 0
                            else -> 9
                        },
                        p.look,
                        fill.aspectRatio(2.1f).clip(little),
                        if (p.key == "coffee") 1 else 2,
                        false,
                    )
                else Photo(p.image)
                Interact(p)
            }
        }
        if (posts.isEmpty()) item { Hint("这里还没有手记。试试换个分类，或者写下第一次尝试。") }
    }
}

@Composable
fun Author(p: Post) {
    Row(fill, tinyGap, mid) {
        Portrait(p.look, Modifier.size(44.dp).background(Peach, CircleShape), true)
        Column(Modifier.weight(1f)) {
            T(p.author, 14, true)
            Hint(p.tag + if (p.sample) " · 示例" else " · 我的发布")
        }
    }
}

@Composable
fun Interact(p: Post) {
    val d = data
    val v = vm
    val k = p.key
    val like = k in d.liked
    Row(fill, Arrangement.SpaceBetween, mid) {
        Link((if (like) "♥ " else "♡ ") + (p.hearts + if (like) 1 else 0)) {
            v.save(d.copy(liked = d.liked.toggle(k)))
        }
        Link("评论 ${d.comments[k]?.size?:0}") {
            v.selected = k
            v.go("post")
        }
        Link(if (k in d.saved) "已收藏" else "收藏") { v.save(d.copy(saved = d.saved.toggle(k))) }
    }
}

@Composable
fun Article() {
    val v = vm
    val d = data
    val k = v.selected
    val p = d.feed().find { it.key == k }
    var comment by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    if (p == null) {
        Page {
            Hint("手记已移除")
            Act("返回广场") { v.go("plaza") }
        }
        return
    }
    Page {
        Author(p)
        T(p.title, 23, true)
        Photo(p.image)
        T(p.body, 16)
        Interact(p)
        Row(fill, space) {
            if (!p.sample) Link("编辑") { v.go("compose") }
            Link(if (p.sample) "举报并隐藏" else "删除手记") { confirm = true }
        }
        Section("评论")
        d.comments[k].orEmpty().forEachIndexed { i, x ->
            Panel {
                Label(d.name)
                T(x)
                Link("删除") {
                    v.save(
                        d.copy(
                            comments =
                                d.comments +
                                    (k to d.comments[k].orEmpty().filterIndexed { n, _ -> n != i })
                        )
                    )
                }
            }
        }
        Field(comment, "留下评论") { comment = it }
        Act("发布评论", enabled = comment.isNotBlank()) {
            v.save(
                d.copy(comments = d.comments + (k to (d.comments[k].orEmpty() + comment.trim())))
            )
            comment = ""
        }
    }
    if (confirm)
        Pop(if (p.sample) "从本机隐藏这条示例？" else "删除这篇手记及评论？", { confirm = false }) {
            Hint(if (p.sample) "举报只会记录在本机。" else "此操作无法撤销。")
            Act("确认") {
                v.save(
                    d.copy(
                        posts = d.posts.filterNot { it.key == k },
                        comments = d.comments - k,
                        liked = d.liked - k,
                        saved = d.saved - k,
                        hidden = d.hidden + k,
                    )
                )
                v.go("plaza")
            }
        }
}

@Composable
fun WritePost() {
    val v = vm
    val d = data
    val p = d.posts.find { it.key == v.selected }
    var title by remember { mutableStateOf(p?.title ?: "") }
    var text by remember { mutableStateOf(p?.body ?: "") }
    var cat by remember { mutableIntStateOf(tags.indexOf(p?.tag).coerceAtLeast(0)) }
    var img by remember { mutableStateOf(p?.image ?: "") }
    Page {
        Head("IN MY OWN WORDS", if (p == null) "写一篇手记" else "修改手记", "仅本机可见，请勿填写敏感信息。")
        Choices(tags, cat) { cat = it }
        Field(title, "标题") { title = it.take(48) }
        Field(text, "今天有哪些新的发现？", multi = true) { text = it }
        Picture(img) { img = it }
        Act(
            if (p == null) "发布到本机广场" else "保存修改",
            enabled = title.isNotBlank() && text.isNotBlank(),
        ) {
            val post =
                Post(
                    d.name,
                    title.trim(),
                    text.trim(),
                    tags[cat],
                    d.look,
                    img,
                    key = p?.key ?: id(),
                )
            v.save(d.copy(posts = listOf(post) + d.posts.filterNot { it.key == post.key }))
            v.go("plaza")
        }
    }
}

@Composable
fun Reviews() {
    val d = data
    val v = vm
    Page {
        Head("PRIVATE JOURNAL", "我的复盘", "已完成 ${d.finished} 项任务，记录了 ${d.reviews.size} 个瞬间。仅自己可见。")
        Act("写下今天") {
            v.selected = ""
            v.go("journal")
        }
        if (d.reviews.isEmpty()) Panel { Hint("做完第一件小事，就可以记下真实的感受。") }
        d.reviews.forEach { r ->
            Panel(
                click = {
                    v.selected = r.key
                    v.go("journal")
                }
            ) {
                Label("${r.day}   /   ${r.mood}")
                T(r.keep, 16, true)
                Photo(r.image)
                if (r.doubt.isNotBlank()) Hint("犹豫 · " + r.doubt)
                if (r.next.isNotBlank()) Hint("下一步 · " + r.next)
                Link("编辑记录") {
                    v.selected = r.key
                    v.go("journal")
                }
            }
        }
    }
}

@Composable
fun WriteReview() {
    val v = vm
    val d = data
    val old = d.reviews.find { it.key == v.selected }
    var a by remember { mutableStateOf(old?.keep ?: "") }
    var b by remember { mutableStateOf(old?.doubt ?: "") }
    var c by remember { mutableStateOf(old?.next ?: "") }
    var img by remember { mutableStateOf(old?.image ?: "") }
    val moods = listOf("很投入", "有点累", "仍好奇", "想暂停")
    var mood by remember { mutableIntStateOf(moods.indexOf(old?.mood).coerceAtLeast(0)) }
    var del by remember { mutableStateOf(false) }
    Page {
        Head("A LITTLE REFLECTION", "留给自己的三句话", old?.day ?: today())
        Choices(moods, mood) { mood = it }
        Field(a, "哪一刻最像你？", multi = true) { a = it }
        Field(b, "哪一刻让你想停下？") { b = it }
        Field(c, "下次想改变什么？") { c = it }
        Picture(img) { img = it }
        Act("保存私密复盘", enabled = a.isNotBlank()) {
            v.save(
                d.saveReview(
                    Journal(a, b, c, moods[mood], old?.day ?: today(), img, old?.key ?: id())
                )
            )
            if (old == null) v.go("reviews") else v.back()
        }
        if (c.isNotBlank())
            Link("保存并把下一步加入明天的计划") {
                if (a.isBlank()) v.say("先写下这一刻的感受")
                else {
                    val review =
                        Journal(a, b, c, moods[mood], old?.day ?: today(), img, old?.key ?: id())
                    val next =
                        Job(
                            c.take(60),
                            20,
                            today().plusDays(1),
                            detail = c,
                            manual = true,
                            career = d.wish.career,
                            key = "journal-" + review.key,
                        )
                    val jobs = if (d.jobs.any { it.key == next.key }) d.jobs else d.jobs + next
                    v.save(d.saveReview(review).copy(jobs = jobs))
                    v.go("plan")
                }
            }
        if (old != null)
            Link(if (del) "再次点击确认删除" else "删除这条记录") {
                if (del) {
                    v.save(d.copy(reviews = d.reviews.filterNot { it.key == old.key }))
                    v.back()
                } else del = true
            }
    }
}
