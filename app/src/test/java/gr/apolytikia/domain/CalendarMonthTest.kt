package gr.apolytikia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarMonthTest {

    @Test fun `November 2026 starts on Sunday, so six blanks lead`() {
        val weeks = monthWeeks(YearMonth.of(2026, 11))
        assertEquals(List(6) { null }, weeks[0].take(6))
        assertEquals(LocalDate.of(2026, 11, 1), weeks[0][6])
        assertEquals(6, weeks.size) // 1 Nov on Sunday + 30 days spill into a sixth week
        assertEquals(LocalDate.of(2026, 11, 30), weeks[5][0])
        assertEquals(List(6) { null }, weeks[5].drop(1))
    }

    @Test fun `a month starting on Monday has no leading blanks`() {
        val weeks = monthWeeks(YearMonth.of(2026, 6)) // 1 Jun 2026 is a Monday
        assertEquals(LocalDate.of(2026, 6, 1), weeks[0][0])
    }

    @Test fun `February of a common year starting on Monday fills exactly four weeks`() {
        val weeks = monthWeeks(YearMonth.of(2027, 2)) // 1 Feb 2027 is a Monday
        assertEquals(4, weeks.size)
        assertTrue(weeks.flatten().none { it == null })
    }

    @Test fun `leap February has 29 days`() {
        val days = monthWeeks(YearMonth.of(2028, 2)).flatten().filterNotNull()
        assertEquals(29, days.size)
        assertEquals(LocalDate.of(2028, 2, 29), days.last())
    }

    @Test fun `every column holds a single weekday`() {
        for (month in 1..12) {
            for (week in monthWeeks(YearMonth.of(2026, month))) {
                assertEquals(7, week.size)
                week.forEachIndexed { column, date ->
                    if (date != null) assertEquals(DayOfWeek.of(column + 1), date.dayOfWeek)
                }
            }
        }
    }

    @Test fun `range clamps and limits navigation`() {
        val range = CalendarRange(2026, 2027)
        assertEquals(YearMonth.of(2026, 1), range.clamp(YearMonth.of(2025, 12)))
        assertEquals(YearMonth.of(2027, 12), range.clamp(YearMonth.of(2028, 1)))
        assertEquals(YearMonth.of(2026, 11), range.clamp(YearMonth.of(2026, 11)))
        assertFalse(range.hasPrevious(YearMonth.of(2026, 1)))
        assertTrue(range.hasNext(YearMonth.of(2026, 12)))
        assertFalse(range.hasNext(YearMonth.of(2027, 12)))
    }

    @Test fun `range from bundled years`() {
        assertEquals(CalendarRange(2026, 2026), CalendarRange.of(listOf(2026)))
        assertNull(CalendarRange.of(emptyList()))
    }
}
