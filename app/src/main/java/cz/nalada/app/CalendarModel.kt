package cz.nalada.app

import java.time.LocalDate
import java.time.YearMonth

/** Cells for a Monday-first month grid: leading/trailing nulls pad to whole weeks of 7. */
fun monthCells(ym: YearMonth): List<LocalDate?> = buildList {
    repeat(ym.atDay(1).dayOfWeek.value - 1) { add(null) }
    for (d in 1..ym.lengthOfMonth()) add(ym.atDay(d))
    while (size % 7 != 0) add(null)
}

/** How many past days can still be filled in or edited from Kalendář. Older days stay read-only. */
const val EDIT_WINDOW_DAYS = 7

/**
 * True for yesterday back to [EDIT_WINDOW_DAYS] days ago: those days can be filled in or edited from Kalendář.
 * Today belongs to Dnes (so two drafts of the same day never compete), and the future is never editable.
 */
fun isEditableDay(date: LocalDate, today: LocalDate): Boolean =
    date.isBefore(today) && !date.isBefore(today.minusDays(EDIT_WINDOW_DAYS.toLong()))

/** The calendar never pages into months that have not started yet. */
fun canShowNextMonth(month: YearMonth, today: LocalDate): Boolean = month.isBefore(YearMonth.from(today))
