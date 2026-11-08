package gr.apolytikia.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class LiturgicalDayTest {
    private val athens = ZoneId.of("Europe/Athens")

    private fun at(text: String, zone: ZoneId = athens) = LocalDateTime.parse(text).atZone(zone)
    private fun date(text: String) = LocalDate.parse(text)

    @Test fun `17 59 is still the same day`() =
        assertEquals(date("2026-11-05"), LiturgicalDay.dateAt(at("2026-11-05T17:59:59.999")))

    @Test fun `18 00 switches to the next day`() =
        assertEquals(date("2026-11-06"), LiturgicalDay.dateAt(at("2026-11-05T18:00")))

    @Test fun `23 59 belongs to the next day`() =
        assertEquals(date("2026-11-06"), LiturgicalDay.dateAt(at("2026-11-05T23:59")))

    @Test fun `midnight is the calendar date`() =
        assertEquals(date("2026-11-06"), LiturgicalDay.dateAt(at("2026-11-06T00:00")))

    @Test fun `month end`() {
        assertEquals(date("2026-04-30"), LiturgicalDay.dateAt(at("2026-04-30T17:59")))
        assertEquals(date("2026-05-01"), LiturgicalDay.dateAt(at("2026-04-30T18:00")))
    }

    @Test fun `year end`() {
        assertEquals(date("2026-12-31"), LiturgicalDay.dateAt(at("2026-12-31T17:59")))
        assertEquals(date("2027-01-01"), LiturgicalDay.dateAt(at("2026-12-31T18:00")))
        assertEquals(date("2027-01-01"), LiturgicalDay.dateAt(at("2027-01-01T00:00")))
    }

    @Test fun `29 February in a leap year`() {
        assertEquals(date("2028-02-29"), LiturgicalDay.dateAt(at("2028-02-28T18:00")))
        assertEquals(date("2028-02-29"), LiturgicalDay.dateAt(at("2028-02-29T17:59")))
        assertEquals(date("2028-03-01"), LiturgicalDay.dateAt(at("2028-02-29T18:00")))
    }

    @Test fun `28 February in a common year goes to 1 March`() =
        assertEquals(date("2026-03-01"), LiturgicalDay.dateAt(at("2026-02-28T18:00")))

    @Test fun `daylight saving change days`() {
        // Europe/Athens: clocks go forward on 29 Mar 2026 03:00 and back on 25 Oct 2026 04:00.
        assertEquals(date("2026-03-30"), LiturgicalDay.dateAt(at("2026-03-29T18:00")))
        assertEquals(date("2026-10-25"), LiturgicalDay.dateAt(at("2026-10-25T03:30")))
    }

    @Test fun `the device time zone decides`() {
        val instant = Instant.parse("2026-11-05T16:30:00Z") // 18:30 in Athens, 16:30 in London
        assertEquals(date("2026-11-06"), LiturgicalDay.dateAt(instant.atZone(athens)))
        assertEquals(date("2026-11-05"), LiturgicalDay.dateAt(instant.atZone(ZoneId.of("Europe/London"))))
    }

    @Test fun `next rollover before 18 00 is today`() =
        assertEquals(at("2026-11-05T18:00"), LiturgicalDay.nextRollover(at("2026-11-05T09:15")))

    @Test fun `next rollover at or after 18 00 is tomorrow`() {
        assertEquals(at("2026-11-06T18:00"), LiturgicalDay.nextRollover(at("2026-11-05T18:00")))
        assertEquals(at("2026-11-06T18:00"), LiturgicalDay.nextRollover(at("2026-11-05T23:00")))
    }

    @Test fun `next rollover across year end and leap day`() {
        assertEquals(at("2027-01-01T18:00"), LiturgicalDay.nextRollover(at("2026-12-31T18:00")))
        assertEquals(at("2028-02-29T18:00"), LiturgicalDay.nextRollover(at("2028-02-28T19:00")))
    }

    @Test fun `next rollover across a daylight saving change keeps local 18 00`() {
        val next = LiturgicalDay.nextRollover(at("2026-03-28T19:00"))
        assertEquals(at("2026-03-29T18:00"), next)
        assertEquals(Duration.ofHours(22), Duration.between(at("2026-03-28T19:00"), next))
    }

    @Test fun `custom change time at midnight follows the calendar`() {
        val midnight = java.time.LocalTime.MIDNIGHT
        assertEquals(date("2026-11-05"), LiturgicalDay.dateAt(at("2026-11-05T00:00"), midnight))
        assertEquals(date("2026-11-05"), LiturgicalDay.dateAt(at("2026-11-05T23:59"), midnight))
        assertEquals(date("2027-01-01"), LiturgicalDay.dateAt(at("2027-01-01T00:00"), midnight))
        assertEquals(at("2026-11-06T00:00"), LiturgicalDay.nextRollover(at("2026-11-05T09:00"), midnight))
    }

    @Test fun `custom evening change time`() {
        val t = java.time.LocalTime.of(20, 30)
        assertEquals(date("2026-11-05"), LiturgicalDay.dateAt(at("2026-11-05T20:29"), t))
        assertEquals(date("2026-11-06"), LiturgicalDay.dateAt(at("2026-11-05T20:30"), t))
        assertEquals(at("2026-11-05T20:30"), LiturgicalDay.nextRollover(at("2026-11-05T19:00"), t))
    }

    @Test fun `custom morning change time keeps the previous day until then`() {
        val t = java.time.LocalTime.of(6, 0)
        assertEquals(date("2026-11-04"), LiturgicalDay.dateAt(at("2026-11-05T05:59"), t))
        assertEquals(date("2026-11-05"), LiturgicalDay.dateAt(at("2026-11-05T06:00"), t))
        assertEquals(date("2026-12-31"), LiturgicalDay.dateAt(at("2027-01-01T03:00"), t))
    }

    @Test fun `rollover is always strictly in the future`() {
        var t: ZonedDateTime = at("2026-01-01T00:00")
        repeat(400) {
            val next = LiturgicalDay.nextRollover(t)
            assert(next.isAfter(t))
            assertEquals(LiturgicalDay.dateAt(t).plusDays(1), LiturgicalDay.dateAt(next))
            t = next
        }
    }
}
