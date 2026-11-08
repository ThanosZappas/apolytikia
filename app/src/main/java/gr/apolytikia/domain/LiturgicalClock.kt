package gr.apolytikia.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Emits the current liturgical date, then again at every change time. The delay does not run
 * while the device sleeps, so collectors should restart when the UI comes back
 * (e.g. stateIn with WhileSubscribed); every emission re-reads the clock.
 */
fun liturgicalDates(
    rollover: LocalTime = LiturgicalDay.DEFAULT_ROLLOVER,
    now: () -> ZonedDateTime = { ZonedDateTime.now() },
): Flow<LocalDate> = flow {
    while (true) {
        val current = now()
        emit(LiturgicalDay.dateAt(current, rollover))
        delay(Duration.between(current, LiturgicalDay.nextRollover(current, rollover)).toMillis() + 1)
    }
}.distinctUntilChanged()
