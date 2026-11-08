package gr.apolytikia.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class GreekDatesTest {
    @Test fun `long date uses the genitive month`() {
        assertEquals("Παρασκευή, 6 Νοεμβρίου 2026", GreekDates.long(LocalDate.of(2026, 11, 6)))
        assertEquals("Παρασκευή, 1 Μαΐου 2026", GreekDates.long(LocalDate.of(2026, 5, 1)))
        assertEquals("Κυριακή, 1 Αυγούστου 2027", GreekDates.long(LocalDate.of(2027, 8, 1)))
        assertEquals("Τρίτη, 29 Φεβρουαρίου 2028", GreekDates.long(LocalDate.of(2028, 2, 29)))
    }

    @Test fun `day and month`() =
        assertEquals("31 Δεκεμβρίου", GreekDates.dayAndMonth(LocalDate.of(2026, 12, 31)))

    @Test fun `month title uses the nominative`() {
        assertEquals("Νοέμβριος 2026", GreekDates.monthTitle(YearMonth.of(2026, 11)))
        assertEquals("Μάιος 2026", GreekDates.monthTitle(YearMonth.of(2026, 5)))
        assertEquals("Δεκέμβριος", GreekDates.monthName(YearMonth.of(2026, 12)))
    }

    @Test fun `short weekdays start on Monday`() =
        assertEquals(listOf("Δευ", "Τρί", "Τετ", "Πέμ", "Παρ", "Σάβ", "Κυρ"), GreekDates.WEEKDAYS_SHORT)
}
