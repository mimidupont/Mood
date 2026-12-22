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

data class TriggerPattern(val trigger: Trigger, val mood: Mood, val count: Int, val total: Int)

/** A trigger tag that goes with one mood (same rules as [weekdayPattern]). */
fun triggerPattern(
    entries: List<MoodEntry>,
    overall: Mood?,
    minTotal: Int = 3,
    minShare: Double = 0.6,
): TriggerPattern? =
    Trigger.entries.mapNotNull { t ->
        val list = entries.filter { t in it.triggerSet() }
        if (list.size < minTotal) return@mapNotNull null
        val top = moodCounts(list).first()
        if (top.mood == overall || top.count.toDouble() / list.size < minShare) null
        else TriggerPattern(t, top.mood, top.count, list.size)
    }.maxWithOrNull(
        compareBy<TriggerPattern> { it.count.toDouble() / it.total }
            .thenBy { it.total }
            .thenBy { -it.trigger.ordinal },
    )

/** "Tvůj první týden" shows on Vzorce while there are this many saved days in total (T40); later, never. */
val FIRST_WEEK_DAYS = 7..13

/**
 * The first seven saved days by date (not necessarily consecutive), for the "Your first week" card (T40).
 * [shade] is the most frequent shade, null on a tie ("Každý den trochu jiný"). [tag] is the most used tag if it
 * appears at least twice; on a tie between tags the first in [Trigger] order is named.
 */
data class FirstWeek(
    val days: List<MoodEntry>,
    val shade: Shade?,
    val shadeCount: Int,
    val tag: Trigger?,
    val tagCount: Int,
)

fun firstWeek(entries: List<MoodEntry>): FirstWeek? {
    if (entries.size < 7) return null
    val days = entries.sortedBy { it.date }.take(7)
    val shades = days.groupingBy { Shade.of(it.point()) }.eachCount()
    val most = shades.values.max()
    val leaders = shades.filterValues { it == most }.keys
    val shade = leaders.singleOrNull()
    val tags = days.flatMap { it.triggerSet() }.groupingBy { it }.eachCount()
    val tag = tags.filterValues { it >= 2 }.entries
        .sortedWith(compareByDescending<Map.Entry<Trigger, Int>> { it.value }.thenBy { it.key.ordinal })
        .firstOrNull()
    return FirstWeek(days, shade, if (shade != null) most else 0, tag?.key, tag?.value ?: 0)
}

/** Whether the card shows: 7–13 saved days in total and not closed. People who already have more never see it. */
fun firstWeekVisible(savedDays: Int, dismissed: Boolean): Boolean = savedDays in FIRST_WEEK_DAYS && !dismissed
