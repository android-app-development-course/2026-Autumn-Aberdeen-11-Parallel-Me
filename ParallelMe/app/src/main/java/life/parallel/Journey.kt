package life.parallel

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

fun id() = UUID.randomUUID().toString()

fun today() = LocalDate.now().toString()

fun String.plusDays(n: Int) = LocalDate.parse(this).plusDays(n.toLong()).toString()

fun String.pretty() = drop(5).replace("-", " / ")

val careers = listOf("摄影师", "咖啡师", "内容创作者")
val depths = listOf("粗略了解", "深入体验", "沉浸一周")
val weeks = listOf("周卡", "月卡", "季卡", "年卡")
val levels = listOf("免费用户", "标准会员", "Plus 会员")
val themes = listOf("光影练习", "一杯的时间", "好故事的开头")
val guideNames = listOf("暖暖", "小曜")

data class Look(
    val hair: Int = 0,
    val tone: Int = 0,
    val skin: Int = 1,
    val face: Int = 0,
    val eyes: Int = 0,
    val brows: Int = 0,
    val smile: Int = 0,
    val detail: Int = 0,
    val shirt: Int = 0,
    val pants: Int = 0,
    val extra: Int = 0,
    val eyeSize: Float = 0f,
    val faceWidth: Float = 0f,
    val faceLength: Float = 0f,
)

data class Wish(
    val career: Int = 0,
    val hours: Double = 4.0,
    val money: Int = 300,
    val city: String = "广州",
    val commute: Int = 45,
    val goal: String = "",
    val online: Boolean = false,
    val depth: Int = 1,
    val limits: String = "",
    val known: Set<String> = emptySet(),
)

data class Job(
    val title: String,
    val minutes: Int,
    val day: String = today(),
    val kind: Int = 0,
    val detail: String = "",
    val key: String = id(),
    val state: Int = 0,
    val manual: Boolean = false,
    val cost: Int = 0,
    val career: Int = 0,
    val slot: Int = -1,
)

data class CareerDraft(val wish: Wish, val messages: List<Message>)

data class Message(val text: String, val mine: Boolean = false, val source: String = "")

data class Journal(
    val keep: String,
    val doubt: String,
    val next: String,
    val mood: String,
    val day: String = today(),
    val image: String = "",
    val key: String = id(),
    val career: Int? = null,
    val originKey: String? = null,
)

data class Trade(val label: String, val amount: Int, val key: String, val day: String = today())

data class Post(
    val author: String,
    val title: String,
    val body: String,
    val tag: String,
    val look: Look = Look(),
    val image: String = "",
    val time: Long = System.currentTimeMillis(),
    val key: String = id(),
    val sample: Boolean = false,
    val hearts: Int = 0,
    val career: Int? = null,
    val actualMinutes: Int? = null,
    val simulated: Boolean = false,
    val plannedMinutes: Int? = null,
)

data class Host(
    val name: String,
    val studio: String,
    val career: Int,
    val district: String,
    val cost: Int,
    val line: String,
)

val hosts =
    listOf(
        Host("陈知", "微光摄影工作室", 0, "海珠", 200, "一扇窗，一块反光板。观察摄影师怎样等到对的光。"),
        Host("苏晴", "留白咖啡", 1, "天河", 80, "从开店前的准备，到收尾时的清洁，看见完整的一杯。"),
        Host("许禾", "慢一拍内容工坊", 2, "天河", 120, "选题、采访和修改，一篇短稿背后的三轮协作。"),
        Host("季安", "树下影像", 0, "番禺", 160, "跟着街区的节奏，寻找自然的画面。"),
    )
val times = listOf("10:00 – 12:00", "14:00 – 16:00", "16:00 – 18:00")

data class Visit(
    val host: Int,
    val day: String,
    val time: Int,
    val practice: Boolean,
    val goal: String,
    val cost: Int,
    val fee: Int,
    val signed: String,
    val filming: Boolean = false,
    val status: Int = 0,
    val note: String = "",
    val key: String = id(),
    val ready: Boolean = false,
    val receipts: List<BookingReceipt>? = null,
)

data class Order(
    val label: String,
    val cost: Int,
    val day: String = today(),
    val key: String = id(),
)

data class ContextInfo(
    val city: String = "",
    val day: String = "",
    val weather: String = "",
    val rain: Boolean = false,
    val travel: String = "",
    val mins: Int = 0,
    val reference: String = "",
    val link: String = "",
    val career: Int = 0,
)

data class Life(
    val name: String = "林悦",
    val look: Look = Look(),
    val created: Boolean = false,
    val guide: Int = 0,
    val wish: Wish = Wish(),
    val draft: Wish? = null,
    val messages: List<Message> = emptyList(),
    val jobs: List<Job> = emptyList(),
    val reviews: List<Journal> = emptyList(),
    val trades: List<Trade> = listOf(Trade("新世界见面礼", 200, "hello")),
    val owned: Set<String> = setOf("0-0", "1-0", "2-0"),
    val posts: List<Post> = emptyList(),
    val liked: Set<String> = emptySet(),
    val saved: Set<String> = emptySet(),
    val hidden: Set<String> = emptySet(),
    val comments: Map<String, List<String>> = emptyMap(),
    val visits: List<Visit> = emptyList(),
    val orders: List<Order> = emptyList(),
    val tier: Int = 0,
    val until: String = "",
    val student: Boolean = false,
    val rehearsed: Set<Int> = emptySet(),
    val choices: Map<String, String> = emptyMap(),
    val info: ContextInfo = ContextInfo(),
    val contacts: Map<Int, List<Message>> = emptyMap(),
    val notes: String = "",
    val muted: Boolean = false,
    val drafts: Map<Int, CareerDraft> = emptyMap(),
    val bookmarks: Map<String, String> = emptyMap(),
    val photos: Map<String, Int> = emptyMap(),
    val serviceUrl: String = "",
    val changes: Map<String, PlanChange> = emptyMap(),
) {
    val careerJobs get() = jobs.filter { it.career == wish.career }
    val careerReviews get() = reviews.filter { it.career == wish.career }
    val conversation get() = CareerDraft(draft ?: wish, messages)
    fun withDraft(new: CareerDraft): Life {
        val previous = conversation
        return copy(
            drafts = (drafts + (previous.wish.career to previous)) - new.wish.career,
            draft = new.wish, messages = new.messages,
        )
    }
    fun todayJob(day: String = today()) =
        careerJobs.firstOrNull { it.day == day && it.state == 0 }

    val gems
        get() = trades.sumOf { it.amount }

    val member
        get() = if (until > today()) tier else 0

    val finished
        get() = jobs.count { it.state == 1 }

    fun observed(c: Int) =
        visits.any { it.status == 1 && !it.practice && hosts[it.host].career == c }

    fun reward(key: String, label: String, n: Int, date: String = today()): Life =
        if (trades.any { it.key == key } || gems + n < 0) this
        else copy(trades = listOf(Trade(label, n, key, date)) + trades)

    fun complete(key: String, date: String = today()): Life {
        val j = jobs.find { it.key == key } ?: return this
        val changed =
            copy(
                jobs =
                    jobs.map {
                        if (it.key == key) it.copy(state = if (it.state == 1) 0 else 1) else it
                    }
            )
        val count = trades.count { it.day == date && it.key.startsWith("task/") }
        if (j.state == 1 || date < j.day || count >= 5 || trades.any { it.key == "task/$key" })
            return changed
        val result = changed.reward("task/$key", j.title, 50, date)
        return if (count == 2) result.reward("triple/$date", "完成三件小事", 100, date) else result
    }

    fun saveReview(r: Journal) =
        copy(reviews = listOf(r) + reviews.filterNot { it.key == r.key }).let {
            if (r.day == today()) it.reward("review/" + today(), "今日复盘", 30) else it
        }

    fun equip(group: Int, index: Int): Life {
        val item = closet[group][index]
        val code = "$group-$index"
        if (code !in owned && item.price > gems) return this
        val t = if (code in owned) this else reward("buy/$code", item.name, -item.price)
        return t.copy(owned = owned + code, look = look.wear(group, index))
    }

    fun feasible(b: Visit, except: String = "") =
        b.day > today() &&
            b.day <= today().plusDays(30) &&
            b.time in 0..1 &&
            b.host in 0..2 &&
            (!b.practice || visits.any {
                !it.practice && it.status == 1 && hosts[it.host].career == hosts[b.host].career &&
                    (it.day < b.day || (it.day == b.day && it.time < b.time))
            }) &&
            visits.none {
                it.key != except && it.day == b.day && it.time == b.time && it.status != 2
            }
}

data class Garment(val name: String, val color: Long, val price: Int)

val closet =
    listOf(
        listOf(
            Garment("蜜橘夹克", 0xffe66d40, 0),
            Garment("海盐条纹", 0xff50899a, 70),
            Garment("松林背带", 0xff417563, 100),
            Garment("雾紫连衣裙", 0xff9477b6, 120),
            Garment("柠檬针织", 0xffedb63f, 80),
            Garment("莓果卫衣", 0xffca5160, 90),
        ),
        listOf(
            Garment("靛蓝卷边", 0xff354b61, 0),
            Garment("浅蓝牛仔", 0xff739ab9, 40),
            Garment("奶油阔腿", 0xfff0ddba, 50),
            Garment("栗色半裙", 0xff954b39, 65),
            Garment("青苔短裤", 0xff528367, 45),
        ),
        listOf(
            Garment("轻装出发", 0xffd8c8aa, 0),
            Garment("圆框眼镜", 0xff453432, 45),
            Garment("春日小花", 0xffefb72d, 50),
            Garment("毛线围巾", 0xffbf463f, 60),
            Garment("暖阳挎包", 0xffe3a232, 80),
            Garment("耳机", 0xff51648b, 95),
        ),
    )

fun Look.wear(g: Int, i: Int) =
    when (g) {
        0 -> copy(shirt = i)
        1 -> copy(pants = i)
        else -> copy(extra = i)
    }

fun price(tier: Int, period: Int, student: Boolean) =
    kotlin.math
        .round(
            (if (tier == 1) listOf(15, 55, 155, 600) else listOf(40, 150, 420, 1600))[period] *
                if (student) .77 else 1.0
        )
        .toInt()

fun service(cost: Int, tier: Int) = cost * (if (tier == 2) 5 else 10) / 100

fun <T> Set<T>.toggle(k: T) = if (k in this) this - k else this + k

private val taskSets =
    listOf(
        listOf(
            "找出三种摄影用光",
            "观察一次布光过程",
            "用五张照片说一件小事",
            "拍出同一地点的两种气氛",
            "给作品做一次筛选",
            "写一段照片说明",
            "复盘最有感觉的一张",
        ),
        listOf(
            "观察一家小店的出杯顺序",
            "听咖啡师讲开店前的准备",
            "做一张风味记录卡",
            "比较两份菜单的设计",
            "画出吧台工作动线",
            "设计一份季节特饮",
            "写下最想重复的环节",
        ),
        listOf(
            "拆解三篇喜欢的作品",
            "观察创作团队的选题会",
            "写一段一分钟的脚本",
            "录一版自己的旁白",
            "为同一故事拟三个标题",
            "邀请朋友给出一个建议",
            "复盘修改前后的差别",
        ),
    )
val questions =
    linkedMapOf(
        "career" to "最近，有没有一种职业，让你想试着过一天？",
        "goal" to "这份工作里，哪个瞬间最吸引你？也可以说说顾虑。",
        "hours" to "每周能留给它多少小时？",
        "money" to "这次打算花多少钱？零预算也可以。",
        "city" to "从哪个城市出发？通勤、体力或体验方式有什么限制？",
        "depth" to "先了解一点，还是想深入试试？",
    )

fun Wish.next() = questions.keys.firstOrNull { it !in known }

internal fun Double.hourLabel(): String =
    java.math.BigDecimal.valueOf(this).setScale(2, java.math.RoundingMode.HALF_UP)
        .stripTrailingZeros().toPlainString()

fun Wish.summary() =
    "${careers[career]} · $city · 每周 ${hours.hourLabel()} 小时 · ¥$money · ${depths[depth]}" +
        if (online) " · 仅线上" else ""

internal fun normalizedNumbers(t: String): String {
    val digits = t.replace("两", "二").replace(Regex("[零一二三四五六七八九十百千]+")) { m ->
            var a = 0
            var b = 0
            for (ch in m.value) {
                val digit = "零一二三四五六七八九".indexOf(ch)
                if (digit >= 0) b = b * 10 + digit
                else {
                    a +=
                        maxOf(1, b) *
                            when (ch) {
                                '十' -> 10
                                '百' -> 100
                                else -> 1000
                            }
                    b = 0
                }
            }
            (a + b).toString()
        }
    return digits.replace(Regex("""(\d+)个?半小时|(\d+)个?小时半""")) {
        (it.groupValues[1].ifBlank { it.groupValues[2] }) + ".5小时"
    }.replace("半小时", "0.5小时")
        .replace(Regex("""(\d+)个?小时\s*(\d{1,2})分钟""")) { match ->
            (match.groupValues[1].toDouble() * 60 + match.groupValues[2].toInt()).toString() + "分钟"
        }
}

fun parse(input: String, old: Wish): Wish {
    val t = input.trim()
    var w = old
    var keys = old.known
    val focus = old.next()
    val c =
        listOf("摄影|拍照|相机|拍摄", "咖啡|手冲|拿铁", "写作|内容创作|创作者|脚本|文案|自媒体|视频博主").indexOfFirst {
            Regex(it).containsMatchIn(t)
        }
    val requestChange = Regex("换成|改为|改成|想当|想做|想试|换个|转到|转行|换职业").containsMatchIn(t)
    val choosingCareer = c >= 0 && ("career" !in keys || requestChange || t in careers)
    if (choosingCareer) {
        if ("career" in keys && w.career != c) {
            w = w.copy(goal = "")
            keys -= "goal"
        }
        w = w.copy(career = c)
        keys += "career"
    }
    val num = normalizedNumbers(t)
    fun match(pattern: String) = Regex(pattern).find(num)?.groupValues?.get(1)?.toDoubleOrNull()
    val time = parseDurations(num, focus)
    time.trip?.let { w = w.copy(commute = it) }
    val hours = time.week
        ?: if (focus == "hours") num.toDoubleOrNull() else null
    if (hours != null && hours.isFinite() && hours > 0) {
        w = w.copy(hours = hours.coerceIn(0.5, 60.0))
        keys += "hours"
    }
    val money =
        if (Regex("不想花|免费|不花钱|零预算|不花一分钱|没预算|没有预算|暂时不花").containsMatchIn(t)) 0.0
        else
            match("""(\d+)\s*(?:元|块)""")
                ?: match("""(?:预算|¥|￥)[^\d]{0,6}(\d+)""")
                ?: if (focus == "money") num.toDoubleOrNull() else null
    if (money != null && money.isFinite() && money >= 0) {
        w = w.copy(money = money.toInt().coerceIn(0, 100000))
        keys += "money"
    }
    val city =
        listOf(
                "广州",
                "深圳",
                "北京",
                "上海",
                "成都",
                "杭州",
                "佛山",
                "南京",
                "重庆",
                "武汉",
                "长沙",
                "东莞",
                "珠海",
                "西安",
                "厦门",
                "天津",
                "苏州",
                "青岛",
                "香港",
                "澳门",
            )
            .firstOrNull { it in t }
            ?: if (
                !choosingCareer && focus == "city" && time.week == null && time.trip == null &&
                    t.length in 2..8 &&
                    t.none { it.isDigit() } &&
                    !Regex("线上|限制|分钟|通勤|没有|无障碍").containsMatchIn(t)
            )
                t.removePrefix("我在").removeSuffix("市")
            else null
    if (!city.isNullOrBlank()) {
        w = w.copy(city = city)
        keys += "city"
    }
    if (Regex("线上|不出门|远程|没法出门").containsMatchIn(t)) w = w.copy(online = true)
    if (Regex("可以线下|恢复线下|想去现场").containsMatchIn(t)) w = w.copy(online = false)
    if (Regex("限制|体力|无障碍|不便|不能久站").containsMatchIn(t)) w = w.copy(limits = t.take(100))
    val dep =
        listOf("粗略|入门|尝鲜|先了解|初步", "深入|观察再|深度", "沉浸|整周").indexOfFirst {
            Regex(it).containsMatchIn(t)
        }
    if (dep >= 0) {
        w = w.copy(depth = dep)
        keys += "depth"
    }
    if (
        (!choosingCareer && focus == "goal" && keys == old.known && time.week == null && time.trip == null && !time.ambiguous && !t.contains("不知道")) ||
            Regex("最想|吸引|喜欢|担心|目标|想学|想了解|在意").containsMatchIn(t)
    ) {
        w = w.copy(goal = t.take(160))
        keys += "goal"
    }
    return w.copy(known = keys)
}

// Keep the user's edits intact. Only automatically scheduled work may move.
fun schedule(w: Wish, previous: List<Job>, start: String = today()): List<Job> {
    val kept = previous.filter { it.career != w.career || it.manual || it.state != 0 }
    val result = kept.toMutableList()
    val budget = (w.hours * 60).toInt().coerceAtLeast(30)
    val slots =
        when (w.depth) {
            0 -> listOf(0, 6)
            1 -> listOf(0, 1, 2, 6)
            else -> (0..6).toList()
        }
    var offset = 0
    var spent = kept.filter { it.career == w.career && it.state != 2 && it.day >= start }.sumOf { it.cost }
    for ((index, slot) in slots.withIndex()) {
        if (kept.any { it.career == w.career && it.slot == slot && it.day >= start.plusDays(-6) })
            continue
        val old =
            previous.find {
                it.career == w.career && it.slot == slot && it.state == 0 && !it.manual
            }
        val cost = hosts[w.career].cost
        val fee = service(cost, 1)
        val remote =
            w.online ||
                w.commute < 20 ||
                w.limits.contains("不便") ||
                w.limits.contains("久站") ||
                (cost + fee + spent > w.money)
        val kind =
            when {
                remote -> 0
                slot == 1 -> 1
                slot == 2 -> 2
                else -> 0
            }
        val minutes =
            minOf(
                budget,
                when {
                    slot == 6 -> 15
                    kind == 1 -> 90
                    w.depth == 2 -> 60
                    w.depth == 0 -> 20
                    else -> 30
                },
            )
        offset = maxOf(offset, index)
        fun week(day: String) =
            ChronoUnit.DAYS.between(LocalDate.parse(start), LocalDate.parse(day)).toInt().let {
                if (it < 0) -1 else it / 7
            }
        while (
            result.filter { it.career == w.career && it.state != 2 && week(it.day) == offset / 7 }.sumOf { it.minutes } +
                minutes > budget
        ) offset = (offset / 7 + 1) * 7
        val title =
            when {
                slot == 1 && remote -> listOf("看一段布光幕后短片", "云参观咖啡馆的早班", "听一期编辑工作访谈")[w.career]
                slot == 2 && remote -> listOf("从相册选五张图组成故事", "线上整理一份风味卡", "写一段一分钟的脚本")[w.career]
                else -> taskSets[w.career][slot]
            }
        val hint =
            when (slot) {
                0 ->
                    listOf(
                        "比较侧光、逆光、顺光。各挑一张，圈出最亮的地方。",
                        "从点单到交付，把等待、沟通和清洁分别记下来。",
                        "记录第一句、冲突和结尾，找出一个共同点。",
                    )[w.career]
                1 ->
                    if (remote) "使用公开访谈或幕后视频，留下一条观察与一个问题。"
                    else "先联系接待人，确认可观察范围。未经允许不拍摄。费用按标准会员估算，另计会费。"
                6 -> "回想投入和犹豫的瞬间，记录下次准备改变的一件事。"
                else -> "用手边的材料完成一次小练习。给自己留下一份可以回看的作品。"
            }
        val estimate = if (kind == 1) cost + fee else 0
        spent += estimate
        result +=
            Job(
                title,
                minutes,
                start.plusDays(offset),
                kind,
                hint + if (w.goal.isNotBlank() && slot == 0) "\n你的关注点 · " + w.goal else "",
                key = old?.key ?: id(),
                cost = estimate,
                career = w.career,
                slot = slot,
            )
        offset++
    }
    return result.sortedBy { it.day }
}

internal data class Durations(val week: Double?, val trip: Int?, val ambiguous: Boolean)

internal fun parseDurations(input: String, focus: String? = null): Durations {
    var week: Double? = null
    var trip: Int? = null
    var ambiguous = false
    var previous = 0
    val pattern = Regex("""(\d+(?:\.\d+)?)\s*个?\s*(小时|时辰|[hH]|分钟|分|min)""")
    for (m in pattern.findAll(input)) {
        val context = input.substring(previous, m.range.first)
        val weekly = listOf("周","星期","每礼拜","每七天","练习时间").maxOf { context.lastIndexOf(it) }
        val commute = listOf("通勤","单程","路上","路程","车程","交通","出行").maxOf { context.lastIndexOf(it) }
        val inMinutes = m.groupValues[2] in setOf("分钟","分","min")
        val minutes = (m.groupValues[1].toDoubleOrNull() ?: continue) * (if (inMinutes) 1 else 60)
        when {
            commute > weekly -> trip = minutes.toInt().coerceIn(0,240)
            weekly > commute || focus == "hours" || !inMinutes ->
                if (minutes > 0) week = (minutes / 60.0).coerceIn(.5,60.0)
            else -> ambiguous = true
        }
        previous = m.range.last + 1
    }
    return Durations(week, trip, ambiguous)
}
