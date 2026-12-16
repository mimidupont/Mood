package cz.nalada.app

import java.time.LocalDate
import java.time.YearMonth

/** Cells for a Monday-first month grid: leading/trailing nulls pad to whole weeks of 7. */
fun monthCells(ym: YearMonth): List<LocalDate?> = buildList {
    repeat(ym.atDay(1).dayOfWeek.value - 1) { add(null) }
    for (d in 1..ym.lengthOfMonth()) add(ym.atDay(d))
    while (size % 7 != 0) add(null)
}
