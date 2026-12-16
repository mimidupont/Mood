package cz.nalada.app

import java.time.LocalDate
import java.time.YearMonth

/** One saved day in the month's constellation. */
data class RecapStar(val day: Int, val point: OrbPoint)

/** How often a shade came up in the month. */
data class ShadeCount(val shade: Shade, val days: Int)

/**
 * What the shareable month image shows. Built from orb positions only: notes and tags are never part of it.
 * [face] is where the month's most frequent shade sits on average: its colour and the companion's face on the image.
 * (The average of the whole month would almost always land near the centre and read as the same "mixed" face.)
 */
data class MonthRecap(
    val month: YearMonth,
    val days: Int,
    val stars: List<RecapStar>,
    val topShades: List<ShadeCount>,
    val face: OrbPoint,
)

fun monthRecap(month: YearMonth, entries: List<MoodEntry>): MonthRecap {
    val inMonth = entries
        .mapNotNull { e -> runCatching { LocalDate.parse(e.date) }.getOrNull()?.takeIf { YearMonth.from(it) == month }?.let { it to e } }
        .distinctBy { it.first }
        .sortedBy { it.first }
    val stars = inMonth.map { (d, e) -> RecapStar(d.dayOfMonth, e.point()) }
    val top = stars.groupingBy { Shade.of(it.point) }.eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<Shade, Int>> { it.value }.thenBy { it.key.ordinal })
        .take(3)
        .map { ShadeCount(it.key, it.value) }
    val main = top.firstOrNull()?.let { t -> stars.filter { Shade.of(it.point) == t.shade } }.orEmpty()
    val face = if (main.isEmpty()) OrbPoint(0.5f, 0.5f) else OrbPoint(
        main.map { it.point.x }.average().toFloat(),
        main.map { it.point.y }.average().toFloat(),
    )
    return MonthRecap(month, stars.size, stars, top, face)
}
