package life.parallel

import kotlin.math.abs

internal const val DRESS = 3

internal data class HomeSummary(
    val label: String, val title: String, val action: String, val route: String,
    val done: Int = 0, val total: Int = 0,
)

internal fun Life.homeSummary(day: String): HomeSummary {
    val active = careerJobs
    val visible = active.filter { it.day == day && it.state != 2 }
    val pending = visible.firstOrNull { it.state == 0 }
    val done = visible.count { it.state == 1 }
    return when {
        pending != null -> HomeSummary(
            "今日任务  ·  ${pending.minutes} 分钟", pending.title, "开始推演", "story", done, visible.size
        )
        done > 0 -> HomeSummary(
            "今日已完成  ·  $done / ${visible.size}", "记下最投入的那一刻", "写下复盘", "journal", done, visible.size
        )
        active.isNotEmpty() -> HomeSummary("今天没有待办", "看看接下来的安排", "查看计划", "plan")
        else -> HomeSummary("从一次对话开始", "想试试哪种生活？", "创建计划", "chat")
    }
}

// A one-piece dress occupies both slots. Choose a free basic when splitting it again.
internal fun Look.tryOn(group: Int, index: Int): Look =
    when {
        group == 0 && index == DRESS -> copy(shirt = DRESS, pants = 0)
        group == 1 && shirt == DRESS -> copy(shirt = 0, pants = index)
        else -> wear(group, index)
    }

internal data class Piece(val group: Int, val index: Int) {
    val key get() = "$group-$index"
    val item get() = closet[group][index]
}

internal fun Look.outfit(): List<Piece> = buildList {
    add(Piece(0, shirt))
    if (shirt != DRESS) add(Piece(1, pants))
    add(Piece(2, extra))
}

internal fun Life.unowned(preview: Look) = preview.outfit().filterNot { it.key in owned }

// Check against the latest balance on confirmation. A repeated click sees no missing items.
internal fun Life.equipOutfit(preview: Look): Life {
    val missing = unowned(preview)
    val amount = missing.sumOf { it.item.price }
    if (amount > gems) return this
    val dressed = look.copy(
        shirt = preview.shirt,
        pants = if (preview.shirt == DRESS) 0 else preview.pants,
        extra = preview.extra,
    )
    val ledger =
        if (amount == 0) trades
        else {
            val key = "outfit/" + missing.joinToString("/") { it.key }
            val names = missing.joinToString("、") { it.item.name }
            listOf(Trade("兑换 · $names", -amount, key)) + trades
        }
    return copy(look = dressed, trades = ledger, owned = owned + missing.map { it.key })
}

internal enum class HairFilter(val label: String, val category: Int) {
    SHORT("短发", 0), LONG("长发", 0), STRAIGHT("直发", 1), WAVY("卷发", 1)
}

internal fun Set<HairFilter>.toggleHair(option: HairFilter): Set<HairFilter> =
    if (option in this) this - option
    else filterNot { it.category == option.category }.toSet() + option

private val longStyles = setOf(1, 4, 7, 8, 10, 12)
private val wavyStyles = setOf(2, 3, 7, 9, 12)

internal fun Set<HairFilter>.matchingStyles() = hairstyles.indices.filter { i ->
    all {
        when (it) {
            HairFilter.SHORT -> i !in longStyles
            HairFilter.LONG -> i in longStyles
            HairFilter.STRAIGHT -> i !in wavyStyles
            HairFilter.WAVY -> i in wavyStyles
        }
    }
}

// Apply the same bounded head transform to the rear hair, face, eyes and accessories.
// With the widest eyes the left eye edge is still 55 units from the origin (cheek < 47).
internal fun Float.adjustment(): Float = if (isFinite() && abs(this) > .001f) coerceIn(-1f, 1f) else 0f
internal val Look.headX get() = 1f + faceWidth.adjustment() * .08f
internal val Look.headY get() = 1f + faceLength.adjustment() * .08f
internal val Look.eyeScale get() = 1f + eyeSize.adjustment() * .125f
