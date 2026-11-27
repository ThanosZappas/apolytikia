package gr.apolytikia.ui

import gr.apolytikia.data.HymnRepository
import gr.apolytikia.domain.Hymn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate

sealed interface DayState {
    data object Loading : DayState
    data class NoDataForYear(val date: LocalDate) : DayState
    /** [feast]: the name of the great feast on this date, if any; [provisional]: the year's data is provisional. */
    data class Loaded(val date: LocalDate, val hymns: List<Hymn>, val feast: String? = null, val provisional: Boolean = false) : DayState
}

/** The hymns of each date [dates] emits, once the bundled data is ready. */
@OptIn(ExperimentalCoroutinesApi::class)
fun dayStates(dates: Flow<LocalDate>, dataReady: Flow<Boolean>, repository: HymnRepository): Flow<DayState> =
    combine(dates, dataReady, repository.availableYears) { date, ready, years -> Triple(date, ready, years) }
        .flatMapLatest { (date, ready, years) ->
            when {
                !ready -> flowOf(DayState.Loading)
                date.year !in years -> flowOf(DayState.NoDataForYear(date))
                else -> combine(repository.hymnsOn(date), repository.feastOn(date), repository.provisionalYears) { hymns, feast, provisional ->
                    DayState.Loaded(date, hymns, feast, date.year in provisional)
                }
            }
        }
