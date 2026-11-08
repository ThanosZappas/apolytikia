package gr.apolytikia.domain

import java.time.LocalDate
import java.time.YearMonth

/** The days of [month] laid out in Monday-first weeks; null cells pad the first and last week. */
fun monthWeeks(month: YearMonth): List<List<LocalDate?>> {
    val leading = month.atDay(1).dayOfWeek.value - 1 // Monday = 0
    val cells = List<LocalDate?>(leading) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(7).map { week -> week + List(7 - week.size) { null } }
}

/** The months the calendar can show: January of [firstYear] to December of [lastYear]. */
data class CalendarRange(val firstYear: Int, val lastYear: Int) {
    val first: YearMonth get() = YearMonth.of(firstYear, 1)
    val last: YearMonth get() = YearMonth.of(lastYear, 12)

    fun clamp(month: YearMonth): YearMonth = when {
        month.isBefore(first) -> first
        month.isAfter(last) -> last
        else -> month
    }

    fun hasPrevious(month: YearMonth) = month.isAfter(first)
    fun hasNext(month: YearMonth) = month.isBefore(last)

    companion object {
        /** Null when there are no years (data not imported). */
        fun of(years: List<Int>): CalendarRange? =
            if (years.isEmpty()) null else CalendarRange(years.min(), years.max())
    }
}
