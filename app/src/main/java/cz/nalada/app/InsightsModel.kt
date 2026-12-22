package cz.nalada.app

import java.time.DayOfWeek
import java.time.LocalDate

data class MoodCount(val mood: Mood, val count: Int)

data class WeekdayPattern(val day: DayOfWeek, val mood: Mood, val count: Int, val total: Int)

fun dominantMood(e: MoodEntry): Mood = MoodBlend.top3(e.point()).first().mood

/** How many days each mood was dominant, most frequent first (ties broken by mood order). */
fun moodCounts(entries: List<MoodEntry>): List<MoodCount> =
    entries.groupingBy { dominantMood(it) }.eachCount()
        .map { MoodCount(it.key, it.value) }
        .sortedWith(compareByDescending<MoodCount> { it.count }.thenBy { it.mood.ordinal })

/**
 * A weekday that stands out: at least [minTotal] entries on that weekday, one mood dominant on at least
 * [minShare] of them, and that mood differs from the overall most frequent mood ([overall]) so the
 * insight says something the overall number doesn't.
 */
fun weekdayPattern(
    entries: List<MoodEntry>,
    overall: Mood?,
    minTotal: Int = 3,
    minShare: Double = 0.6,
): WeekdayPattern? =
    entries.groupBy { LocalDate.parse(it.date).dayOfWeek }
        .mapNotNull { (day, list) ->
            if (list.size < minTotal) return@mapNotNull null
            val top = moodCounts(list).first()
            if (top.mood == overall || top.count.toDouble() / list.size < minShare) null
            else WeekdayPattern(day, top.mood, top.count, list.size)
        }
        .maxWithOrNull(
            compareBy<WeekdayPattern> { it.count.toDouble() / it.total }
                .thenBy { it.total }
                .thenBy { -it.day.value },
        )

data class TriggerPattern(val trigger: DayTag, val mood: Mood, val count: Int, val total: Int)

/**
 * A tag that goes with one mood (same rules as [weekdayPattern]). Built-in tags and your own (T45) count the same;
 * [known]: own tag ids that still exist (null: all).
 */
fun triggerPattern(
    entries: List<MoodEntry>,
    overall: Mood?,
    minTotal: Int = 3,
    minShare: Double = 0.6,
    known: Set<String>? = null,
): TriggerPattern? =
    entries.flatMap { it.dayTags(known) }.distinct().sortedWith(DAY_TAG_ORDER).mapNotNull { t ->
        val list = entries.filter { t in it.dayTags(known) }
        if (list.size < minTotal) return@mapNotNull null
        val top = moodCounts(list).first()
        if (top.mood == overall || top.count.toDouble() / list.size < minShare) null
        else TriggerPattern(t, top.mood, top.count, list.size)
    }.maxWithOrNull(
        compareBy<TriggerPattern> { it.count.toDouble() / it.total }
            .thenBy { it.total }
            .thenComparator { a, b -> DAY_TAG_ORDER.compare(b.trigger, a.trigger) }, // a tie goes to the first in DAY_TAG_ORDER
    )

/** "Tvůj první týden" shows on Vzorce while there are this many saved days in total (T40); later, never. */
val FIRST_WEEK_DAYS = 7..13

/**
 * The first seven saved days by date (not necessarily consecutive), for the "Your first week" card (T40).
 * [shade] is the most frequent shade, null on a tie ("Každý den trochu jiný"). [tag] is the most used tag if it
 * appears at least twice, built-in or your own; on a tie the first in [DAY_TAG_ORDER] is named.
 */
data class FirstWeek(
    val days: List<MoodEntry>,
    val shade: Shade?,
    val shadeCount: Int,
    val tag: DayTag?,
    val tagCount: Int,
)

fun firstWeek(entries: List<MoodEntry>, known: Set<String>? = null): FirstWeek? {
    if (entries.size < 7) return null
    val days = entries.sortedBy { it.date }.take(7)
    val shades = days.groupingBy { Shade.of(it.point()) }.eachCount()
    val most = shades.values.max()
    val leaders = shades.filterValues { it == most }.keys
    val shade = leaders.singleOrNull()
    val tags = days.flatMap { it.dayTags(known) }.groupingBy { it }.eachCount()
    val tag = tags.filterValues { it >= 2 }.entries
        .sortedWith(compareByDescending<Map.Entry<DayTag, Int>> { it.value }.thenComparator { a, b -> DAY_TAG_ORDER.compare(a.key, b.key) })
        .firstOrNull()
    return FirstWeek(days, shade, if (shade != null) most else 0, tag?.key, tag?.value ?: 0)
}

/** Whether the card shows: 7–13 saved days in total and not closed. People who already have more never see it. */
fun firstWeekVisible(savedDays: Int, dismissed: Boolean): Boolean = savedDays in FIRST_WEEK_DAYS && !dismissed

// ---- Vzorce v2 (T43): shades, intensity and weeks over 30 or 90 days ----

/** The ranges Vzorce offers; 30 is the default. */
val INSIGHT_RANGES = listOf(30, 90)

/** Below this many saved days in the range, Vzorce shows its empty state instead of patterns. */
const val INSIGHTS_MIN_DAYS = 7

/** How many of the top shades Vzorce lists. */
const val TOP_SHADES = 3

/** The entries from [days] days back up to [today], both included (day 1 is today, day [days] the oldest). */
fun inRange(entries: List<MoodEntry>, today: LocalDate, days: Int): List<MoodEntry> {
    val from = today.minusDays(days - 1L).toString()
    val to = today.toString()
    return entries.filter { it.date in from..to }
}

/**
 * How many days each shade came up, most frequent first, ties in [Shade] order. The one place shades are counted:
 * Vzorce and the month picture ([monthRecap]) use it, so the two never disagree.
 */
fun shadeCounts(points: List<OrbPoint>): List<ShadeCount> =
    points.groupingBy { Shade.of(it) }.eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<Shade, Int>> { it.value }.thenBy { it.key.ordinal })
        .map { ShadeCount(it.key, it.value) }

/** Day counts for mild, moderate and strong, always all three in that order (a zero is shown, not hidden). */
fun intensityCounts(entries: List<MoodEntry>): List<Pair<Intensity, Int>> {
    val counts = entries.groupingBy { Intensity.of(it.point()) }.eachCount()
    return Intensity.entries.map { it to (counts[it] ?: 0) }
}

/**
 * One calendar week (Monday to Sunday) in the range. [weights] is the average of [MoodBlend.weights] over the week's
 * saved days, in [Mood] order, or null for a week with no entries: an empty track, never a zero.
 */
data class WeekColumn(val start: LocalDate, val days: Int, val weights: List<Float>?)

/**
 * Every calendar week that overlaps the range ending [today], oldest first. A 30-day range touches 5 or 6 weeks,
 * a 90-day range 13 or 14, depending on the weekday.
 */
fun weekColumns(entries: List<MoodEntry>, today: LocalDate, days: Int): List<WeekColumn> {
    val first = today.minusDays(days - 1L)
    val firstMonday = first.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val byWeek = inRange(entries, today, days).groupBy {
        LocalDate.parse(it.date).with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    return generateSequence(firstMonday) { it.plusWeeks(1) }.takeWhile { !it.isAfter(today) }.map { monday ->
        val week = byWeek[monday].orEmpty()
        val avg = if (week.isEmpty()) null else Mood.entries.indices.map { i ->
            week.map { MoodBlend.weights(it.point())[i] }.average().toFloat()
        }
        WeekColumn(monday, week.size, avg)
    }.toList()
}
