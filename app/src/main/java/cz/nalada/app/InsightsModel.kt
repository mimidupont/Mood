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
