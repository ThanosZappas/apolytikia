package gr.apolytikia.domain

import java.time.LocalDate
import java.time.YearMonth

/** Greek date texts, independent of the device locale. */
object GreekDates {
    /** Monday first, as java.time's DayOfWeek. */
    private val WEEKDAYS = listOf("Δευτέρα", "Τρίτη", "Τετάρτη", "Πέμπτη", "Παρασκευή", "Σάββατο", "Κυριακή")
    val WEEKDAYS_SHORT = listOf("Δευ", "Τρί", "Τετ", "Πέμ", "Παρ", "Σάβ", "Κυρ")
    private val MONTHS_GENITIVE = listOf(
        "Ιανουαρίου", "Φεβρουαρίου", "Μαρτίου", "Απριλίου", "Μαΐου", "Ιουνίου",
        "Ιουλίου", "Αυγούστου", "Σεπτεμβρίου", "Οκτωβρίου", "Νοεμβρίου", "Δεκεμβρίου",
    )
    private val MONTHS = listOf(
        "Ιανουάριος", "Φεβρουάριος", "Μάρτιος", "Απρίλιος", "Μάιος", "Ιούνιος",
        "Ιούλιος", "Αύγουστος", "Σεπτέμβριος", "Οκτώβριος", "Νοέμβριος", "Δεκέμβριος",
    )

    /** "Παρασκευή, 6 Νοεμβρίου 2026" */
    fun long(date: LocalDate): String =
        "${WEEKDAYS[date.dayOfWeek.value - 1]}, ${date.dayOfMonth} ${MONTHS_GENITIVE[date.monthValue - 1]} ${date.year}"

    /** "6 Νοεμβρίου" */
    fun dayAndMonth(date: LocalDate): String = "${date.dayOfMonth} ${MONTHS_GENITIVE[date.monthValue - 1]}"

    /** "Νοέμβριος" */
    fun monthName(month: YearMonth): String = MONTHS[month.monthValue - 1]

    /** "Νοέμβριος 2026" */
    fun monthTitle(month: YearMonth): String = "${MONTHS[month.monthValue - 1]} ${month.year}"
}
