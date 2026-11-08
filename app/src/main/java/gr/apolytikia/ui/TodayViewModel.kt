package gr.apolytikia.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gr.apolytikia.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Σήμερα: the current liturgical day, or a day the user swiped to (offset in days from it). */
class TodayViewModel(container: AppContainer) : ViewModel() {
    private val _offset = MutableStateFlow(0L)
    val offset: StateFlow<Long> = _offset.asStateFlow()

    // WhileSubscribed restarts the clock when the screen comes back, so a stale date after
    // sleep or a day change in the background is never shown.
    val state: StateFlow<DayState> =
        dayStates(
            combine(container.currentLiturgicalDate(), _offset) { today, offset -> today.plusDays(offset) },
            container.dataReady,
            container.repository,
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DayState.Loading)

    val years: StateFlow<List<Int>> =
        container.repository.availableYears.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun move(step: Int) {
        _offset.value += step
    }

    fun backToToday() {
        _offset.value = 0
    }
}
