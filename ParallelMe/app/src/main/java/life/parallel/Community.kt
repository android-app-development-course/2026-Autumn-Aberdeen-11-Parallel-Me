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
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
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
            hearts = 28, career = 1, actualMinutes = 30,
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
            hearts = 16, career = 0, actualMinutes = 35,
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
            hearts = 11, career = 2, actualMinutes = 20,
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
                    runCatching { ctx.readAttachment(file) }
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
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    val login = remember { v.user }
    val latest by rememberUpdatedState(select)
    fun importImage(source: () -> Bitmap?) {
        if (loading || v.user != login) return
        loading = true
        scope.launch {
            val key = "image-" + id() + ".jpg"
            var accepted = false
            try {
                withContext(Dispatchers.IO) {
                    val bmp = checkNotNull(source())
                    try { ctx.writeAttachment(key, bmp) } finally { bmp.recycle() }
                }
                if (v.user == login) {
                    latest(key)
                    accepted = true
                }
            } catch (stop: kotlinx.coroutines.CancellationException) { throw stop }
            catch (_: Exception) { v.say("图片无法读取或保存，请换一张试试") }
            finally {
                if (!accepted) ctx.deleteFile(key)
                loading = false
            }
        }
    }
    val photo = rememberLauncherForActivityResult(TakePicturePreview()) { bmp ->
        if (bmp != null) importImage { bmp }
    }
    val album = rememberLauncherForActivityResult(GetContent()) { uri ->
        if (uri != null && uri.scheme == "content") importImage {
            val opt = BitmapFactory.Options().apply { inJustDecodeBounds = true; inSampleSize = 1 }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opt) }
            require(opt.outWidth in 1..64000 && opt.outHeight in 1..64000)
            opt.inJustDecodeBounds = false
            while (maxOf(opt.outWidth, opt.outHeight) / opt.inSampleSize > 1440) opt.inSampleSize *= 2
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opt) }
        }
    }
    if (loading) LinearProgressIndicator(fill)
    Photo(file)
    Row(fill, space, mid) {
        Link("选择图片") { runCatching { album.launch("image/*") }.onFailure { v.say("没有可用相册") } }
        Link("拍张照片") { runCatching { photo.launch(null) }.onFailure { v.say("没有可用相机") } }
        if (file != "") Link("移除") { select("") }
    }
}

internal fun Life.feedFor(s: SocialBook, me: String): List<Post> =
    feed() + s.entries.filter { it.owner != me && it.post.key !in hidden }.map { it.post }

internal fun Post.caption(): String = buildList {
    career?.let { careers.getOrNull(it) }?.let { add(it) }
    actualMinutes?.let { add((if (sample) "示例 " else "自报 ") + it + " 分钟") }
    plannedMinutes?.let { add("计划 $it 分钟") }
    if (simulated) add("模拟体验")
}.joinToString(" · ")

@Composable
fun Square() {
    val v = vm
    val d = data
    val s = rememberSquare()
    var cat by rememberSaveable { mutableIntStateOf(0) }
    var hot by rememberSaveable { mutableStateOf(false) }
    var q by rememberSaveable { mutableStateOf("") }
    val own = d.posts.map { it.key }.toSet()
    val posts = d.feedFor(s.book, s.me)
        .filter {
            (it.title + it.body + it.author + it.caption()).contains(q, true) &&
                when (cat) {
                    0 -> true
                    4 -> it.key in own
                    5 -> it.key in d.saved
                    6 -> s.book.entries.any { e -> e.post.key == it.key && Direction(s.me,e.owner) in s.book.following }
                    else -> it.tag == tags[cat - 1]
                }
        }.sortedByDescending {
            if (hot) (it.hearts + if (it.key in d.liked) 1 else 0).toLong() else it.time
        }
    val unread = s.book.letters.count { !it.read && it.route.to == s.me }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(17.dp), verticalArrangement = space) {
        item {
            Row(fill, Arrangement.SpaceBetween, mid) {
                Column(Modifier.weight(1f)) { Head("THE SQUARE", "体验广场") }
                Link(if (unread > 0) "消息 · $unread" else "消息与关注") { s.inbox = true }
            }
            Hint("仅此设备。点共享作者头像打招呼，示例角色不接收消息。")
            SquareStatus(s)
        }
        item { Act("＋  发布体验手记") { v.selected = ""; v.go("compose") } }
        item { Field(q, "搜索职业、标题、内容或作者") { q = it.take(80) } }
        item { Choices(listOf("全部") + tags + listOf("我的发布", "收藏", "关注"), cat) { cat = it } }
        item { Section("${posts.size} 篇手记", if (hot) "按热门 ↓" else "按最新 ↓") { hot = !hot } }
        items(posts, key = { it.key }) { p ->
            Panel(click = { v.selected = p.key; v.go("post") }) {
                PostHeader(p, s)
                T(p.title, 18, true)
                T(p.body, 14, lines = 3)
                Interact(p)
                if (p.key in own) Link("管理可见范围") { v.selected = p.key; v.go("post") }
            }
        }
        if (posts.isEmpty()) item { Hint("这里还没有手记。试试换个分类，或者写下第一次尝试。") }
    }
    SquareOverlay(s)
}

@Composable
internal fun PostHeader(p: Post, s: SquareSession) {
    if (p.sample) Scene(when (p.key) {
        "coffee" -> 5
        "light" -> 0
        else -> 9
    }, p.look, fill.aspectRatio(2.1f).clip(little).semantics { contentDescription = p.title + "封面" },
        p.career ?: 0, false)
    else Photo(p.image)
    val owner = s.book.entries.find { it.post.key == p.key }?.owner
    val other = owner != null && owner != s.me
    Row(fill, tinyGap, mid) {
        val avatar = Modifier.size(48.dp).clip(CircleShape).background(Peach)
        Portrait(p.look, if (other) avatar.semantics { contentDescription = "联系作者 " + p.author }
            .clickable { s.open(requireNotNull(owner)) } else avatar, true)
        Column(Modifier.weight(1f)) {
            T(p.author, 15, true)
            Hint(p.tag + when {
                p.sample -> " · 示例"
                other -> " · 同机共享"
                owner != null -> " · 已共享"
                !s.ready -> " · 我的发布"
                else -> " · 仅自己"
            })
        }
        if (other) Link("打招呼") { s.open(requireNotNull(owner)) }
    }
    if (p.caption().isNotBlank()) Label(p.caption())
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
    val s = rememberSquare()
    val p = d.feedFor(s.book, s.me).find { it.key == k }
    val own = d.posts.any { it.key == k }
    val shared = s.book.entries.any { it.post.key == k && it.owner == s.me }
    var visibility by remember { mutableStateOf(false) }
    var includePhoto by remember { mutableStateOf(false) }
    var comment by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    if (p == null) {
        Page {
            SquareStatus(s)
            Hint(if (s.ready) "手记已移除或不可见" else "正在核对可见范围…")
            Act("返回广场") { v.go("plaza") }
        }
        return
    }
    Page {
        PostHeader(p, s)
        T(p.title, 23, true)
        T(p.body, 16)
        Interact(p)
        SquareStatus(s)
        if (own && s.ready) {
            Act(if (shared) "收回共享" else "分享给本机其他账号", light = true) {
                includePhoto = false; visibility = true
            }
            if (shared) Hint("收回后可以修改或删除，其他账号将不能再看到这篇手记。")
            else Row(fill, space) {
                Link("编辑") { v.go("compose") }
                Link("删除手记") { confirm = true }
            }
        } else if (!own) Link("从我的广场隐藏") { confirm = true }
        Section("评论")
        Hint("点赞、收藏和评论仅自己可见。与作者交流请使用私信。")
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
    if (confirm) Pop(if (own) "删除这篇手记及评论？" else "从我的广场隐藏？", { confirm = false }) {
        Hint(if (own) "此操作无法撤销。" else "只影响当前账号，不会删除原作者的内容。")
        Act("确认", enabled = !own || (s.ready && !shared)) {
            v.save(d.copy(posts = d.posts.filterNot { it.key == k }, comments = d.comments - k,
                liked = d.liked - k, saved = d.saved - k, hidden = d.hidden + k))
            v.go("plaza")
        }
    }
    if (visibility && own) Pop(if (shared) "收回这篇手记？" else "选择共享内容", { visibility = false }) {
        if (shared) Hint("其他本机账号将无法再看到这篇手记，已收发的私信另行保留。")
        else {
            val label = s.book.people[s.me]?.alias.orEmpty()
            T("发布身份 · " + label, 16, true)
            Hint("本机其他账号可以看到头像、公开昵称、标题、正文、分类、职业与时长标签，并可发起私信。请检查文字中是否有个人信息。")
            Hint("不含登录账号字段、复盘、预约和协议。不会发往互联网。")
            if (p.image.isNotBlank()) CheckLine("也共享这张照片", includePhoto) { includePhoto = it }
        }
        SquareStatus(s)
        Act(if (shared) "确认收回" else "确认本机共享", enabled = s.ready) {
            val imageAllowed = includePhoto
            s.change(done = { visibility = false }) { me ->
                if (shared) withdraw(me, k) else publish(me, p, imageAllowed)
            }
        }
        Link("取消") { visibility = false }
    }
    SquareOverlay(s)
}

internal data class SourceOption(val label: String, val career: Int?, val minutes: Int?, val demo: Boolean)

internal fun Life.postSources() = buildList {
    jobs.filter { it.state == 1 }.sortedByDescending { it.day }.forEach {
        add(SourceOption(it.day + "  " + it.title, it.career, it.minutes, false))
    }
    visits.filter { it.status == 1 }.sortedByDescending { it.day }.forEach {
        val h = hosts[it.host]
        add(SourceOption(it.day + "  " + h.studio + (if (it.practice) " · 实践" else " · 观察"),
            h.career, 120, true))
    }
}

@Composable
fun WritePost() {
    val v = vm
    val d = data
    val p = d.posts.find { it.key == v.selected }
    var title by rememberSaveable { mutableStateOf(p?.title ?: "") }
    var text by rememberSaveable { mutableStateOf(p?.body ?: "") }
    var cat by rememberSaveable { mutableIntStateOf(tags.indexOf(p?.tag).coerceAtLeast(0)) }
    var img by rememberSaveable { mutableStateOf(p?.image ?: "") }
    var select by remember { mutableStateOf(false) }
    var label by rememberSaveable { mutableStateOf(if (p?.career != null) "原有体验" else "") }
    var career by rememberSaveable { mutableStateOf(p?.career) }
    var minutes by rememberSaveable { mutableStateOf(p?.plannedMinutes) }
    var demo by rememberSaveable { mutableStateOf(p?.simulated ?: false) }
    var actual by rememberSaveable { mutableStateOf(p?.actualMinutes?.toString().orEmpty()) }
    val valid = career == null || (actual.toIntOrNull() ?: 0) in 1..1440
    Page {
        Head("IN MY OWN WORDS", if (p == null) "写一篇手记" else "修改手记",
            "默认仅自己可见。发布后进入手记详情，可选择向本机其他账号共享。")
        Choices(tags, cat) { cat = it }
        Field(title, "标题") { title = it.take(48) }
        Field(text, "今天有哪些新的发现？", multi = true) { text = it.take(3000) }
        Panel(bg = palette.surfaceVariant) {
            Section("关联已完成体验", if (career == null) "选择体验" else "更换") { select = true }
            if (career == null) Hint("选填。可从已完成的任务或模拟预约中选择。")
            career?.let { c ->
                T(label, 15, true)
                Hint(careers[c] + " · 计划 " + minutes + " 分钟" + if (demo) " · 模拟体验" else "")
                Field(actual, "自报实际用时 / 分钟", number = true) { actual = it.filter(Char::isDigit).take(4) }
                if (!valid) Hint("请填写本次实际体验的 1–1440 分钟。")
                Link("取消关联") { career = null; minutes = null; demo = false; actual = ""; label = "" }
            }
        }
        Picture(img) { img = it }
        Act(if (p == null) "发布到本机广场" else "保存修改",
            enabled = title.isNotBlank() && text.isNotBlank() && valid) {
            val post = Post(d.name, title.trim(), text.trim(), tags[cat], d.look, img,
                key = p?.key ?: id(), career = career, actualMinutes = actual.toIntOrNull(),
                simulated = demo, plannedMinutes = minutes)
            v.save(d.copy(posts = listOf(post) + d.posts.filterNot { it.key == post.key }))
            v.go("plaza")
        }
    }
    if (select) Pop("选择已完成体验", { select = false }) {
        val sources = d.postSources()
        Hint("只把职业、计划用时、自报用时和模拟标记写入标签。")
        if (sources.isEmpty()) Hint("还没有完成的任务或体验，你可以先发布普通手记。")
        sources.forEach { source ->
            Panel(click = {
                label = source.label; career = source.career; minutes = source.minutes
                actual = ""; demo = source.demo; select = false
            }, bg = palette.surfaceVariant) {
                T(source.label, 15, true)
                Hint(careers[requireNotNull(source.career)] + " · 计划 " + source.minutes +
                    " 分钟" + if (source.demo) " · 模拟体验" else "")
            }
        }
        Link("暂不关联") { select = false }
    }
}

@Composable
fun Reviews() {
    val d = data
    val v = vm
    val list = if (v.allReviews) d.reviews else d.careerReviews
    val tasks = if (v.allReviews) d.jobs else d.careerJobs
    Page {
        Head("PRIVATE JOURNAL", "我的复盘", "已完成 " + tasks.count { it.state == 1 } +
            " 项任务，记录了 " + list.size + " 个瞬间。仅自己可见。")
        Choices(listOf(careers[d.wish.career], "全部历史"), if (v.allReviews) 1 else 0) { v.allReviews = it == 1 }
        Act("写下今天") { v.startReview(d.wish.career, today()) }
        if (list.isEmpty()) Panel { Hint("做完第一件小事，就可以记下真实的感受。") }
        list.forEach { r ->
            Panel(click = { v.selected = r.key; v.go("journal") }) {
                Label(r.day + "   /   " + r.mood + "   /   " + (r.career?.let { careers[it] } ?: "旧版未分类"))
                d.jobs.find { it.key == r.originKey }?.let { Hint("来自任务 · " + it.title) }
                d.visits.find { it.key == r.originKey }?.let { Hint("模拟体验 · " + hosts[it.host].studio) }
                T(r.keep, 16, true)
                Photo(r.image)
                if (r.doubt.isNotBlank()) Hint("犹豫 · " + r.doubt)
                if (r.next.isNotBlank()) Hint("下一步 · " + r.next)
                Link("编辑记录") { v.selected = r.key; v.go("journal") }
            }
        }
    }
}

internal fun Journal.nextTask(target: String) = Job(next.trim().take(60), 20, target,
    detail = next.trim(), manual = true, career = requireNotNull(career), key = "journal-" + key)

internal fun Life.applyReview(r: Journal, replace: Boolean, target: String): Life {
    val saved = saveReview(r)
    if (r.next.isBlank() || r.career == null) return saved
    val new = r.nextTask(target)
    val prior = jobs.find { it.key == new.key }
    if (prior == null) return saved.copy(jobs = jobs + new)
    if (!replace || prior.state != 0 || prior.career != new.career) return saved
    return saved.copy(jobs = jobs.map { j ->
        if (j.key != new.key) j else j.copy(title = new.title, detail = new.detail, manual = true)
    })
}

@Composable
fun WriteReview() {
    val v = vm
    val d = data
    val old = d.reviews.find { it.key == v.selected }
    val key = rememberSaveable { old?.key ?: id() }
    val day = old?.day ?: v.reviewDay ?: today()
    val career = if (old != null) old.career else v.reviewCareer ?: d.wish.career
    var a by rememberSaveable { mutableStateOf(old?.keep ?: v.reviewSeed) }
    var b by rememberSaveable { mutableStateOf(old?.doubt ?: "") }
    var c by rememberSaveable { mutableStateOf(old?.next ?: "") }
    var img by rememberSaveable { mutableStateOf(old?.image ?: "") }
    val moods = listOf("很投入", "有点累", "仍好奇", "想暂停")
    var mood by rememberSaveable { mutableIntStateOf(moods.indexOf(old?.mood).coerceAtLeast(0)) }
    var del by remember { mutableStateOf(false) }
    var compare by remember { mutableStateOf(false) }
    val review = Journal(a.trim(), b.trim(), c.trim(), moods[mood], day, img, key, career, old?.originKey ?: v.reviewOrigin)
    val prior = d.jobs.find { it.key == "journal-" + key }
    val target = today().plusDays(1)
    fun sync(replace: Boolean) {
        val result = d.applyReview(review, replace, target)
        val item = result.jobs.first { it.key == "journal-" + key }
        v.save(result)
        if (item.career == d.wish.career) v.showCalendar(item.day)
        else { v.finishReview(true); v.say("已保存到" + careers[item.career] + "计划") }
    }
    Page {
        Head("A LITTLE REFLECTION", "留给自己的三句话", day + "  ·  " + (career?.let { careers[it] } ?: "旧版未分类"))
        Choices(moods, mood) { mood = it }
        Field(a, "哪一刻最像你？", multi = true) { a = it.take(3000) }
        Field(b, "哪一刻让你想停下？") { b = it.take(600) }
        Field(c, "下次想改变什么？") { c = it.take(600) }
        Picture(img) { img = it }
        Act("保存私密复盘", enabled = a.isNotBlank()) {
            v.save(d.saveReview(review))
            if (old == null) v.finishReview(career != d.wish.career || v.allReviews) else v.back()
        }
        if (c.isNotBlank() && career != null) {
            Link(if (prior == null) "保存并把下一步加入明天的计划" else "保存并核对已有计划") {
                if (a.isBlank()) v.say("先写下这一刻的感受")
                else if (prior != null) compare = true
                else sync(true)
            }
        } else if (career == null) Hint("旧版复盘没有职业标记，原文可编辑。请在相应职业下创建新复盘以同步计划。")
        if (old != null)
            Link(if (del) "再次点击确认删除" else "删除这条记录") {
                if (del) {
                    v.save(d.copy(reviews = d.reviews.filterNot { it.key == old.key }))
                    v.back()
                } else del = true
            }
    }
    if (compare && prior != null) Pop("计划里已有这一步", { compare = false }) {
        Label("已有任务 · " + prior.day + " · " + prior.minutes + " 分钟 · ¥" + prior.cost)
        T(prior.title, 17, true)
        if (prior.detail.isNotBlank() && prior.detail != prior.title) Hint(prior.detail)
        Label("复盘中的新想法")
        T(c, 17, true)
        if (prior.state == 0 && prior.career == career) {
            Hint("更新名称和备注，保留已调整的日期、时长和费用。两种选择都会保存复盘。")
            Act("更新已有任务") { sync(true) }
        } else Hint("这项任务已完成、已跳过或属于其他职业，将保留原记录。")
        Act("保留原任务", light = true) { sync(false) }
        Link("继续编辑") { compare = false }
    }
}
