package gr.apolytikia.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * The liturgical day changes at a set local time, 18:00 by default (Vespers): from then on the
 * next calendar date's commemoration is shown (31 Dec 18:00 → 1 Jan).
 *
 * The change time can be set by the user. An afternoon/evening time (12:00 or later) starts the
 * next day early, as Vespers does; 00:00 follows the calendar; a morning time (before 12:00)
 * keeps the previous day until then.
 */
object LiturgicalDay {
    val DEFAULT_ROLLOVER: LocalTime = LocalTime.of(18, 0)
    private val NOON: LocalTime = LocalTime.NOON

    /** The date whose hymns are current at [now], in [now]'s time zone. */
    fun dateAt(now: ZonedDateTime, rollover: LocalTime = DEFAULT_ROLLOVER): LocalDate {
        val today = now.toLocalDate()
        val time = now.toLocalTime()
        return when {
            rollover >= NOON -> if (time >= rollover) today.plusDays(1) else today
            else -> if (time < rollover) today.minusDays(1) else today
        }
    }

    /** The first change time strictly after [now], in [now]'s time zone. */
    fun nextRollover(now: ZonedDateTime, rollover: LocalTime = DEFAULT_ROLLOVER): ZonedDateTime {
        val today = now.toLocalDate().atTime(rollover).atZone(now.zone)
        return if (now.isBefore(today)) today else today.toLocalDate().plusDays(1).atTime(rollover).atZone(now.zone)
    }
}
