package gr.apolytikia.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import gr.apolytikia.AppContainer
import gr.apolytikia.R

const val TAB_TODAY = 0
const val TAB_CALENDAR = 1
const val TAB_SETTINGS = 2

@Composable
fun AppScreen(container: AppContainer, requestedTab: Int? = null, onTabRequestHandled: () -> Unit = {}) {
    var tab by rememberSaveable { mutableIntStateOf(TAB_TODAY) }
    val today: TodayViewModel = viewModel(factory = viewModelFactory { initializer { TodayViewModel(container) } })
    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            tab = requestedTab
            if (requestedTab == TAB_TODAY) today.backToToday() // the widget opens today itself
            onTabRequestHandled()
        }
    }
    // Keeps each tab's saved state (calendar month, opened day) while another tab is shown.
    val tabStates = rememberSaveableStateHolder()
    Scaffold(
        topBar = { TabBar(tab, onSelect = { tab = it }) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            tabStates.SaveableStateProvider(tab) {
                when (tab) {
                    TAB_TODAY -> TodayTab(today)
                    TAB_CALENDAR -> CalendarTab(container)
                    else -> SettingsTab(container)
                }
            }
        }
    }
}

/** Σήμερα and Ημερολόγιο take 40% of the width each; the settings gear takes the last 20%. */
@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    val titleStyle = MaterialTheme.typography.titleMedium.copy(
        fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, letterSpacing = 0.04.em)
    Column(Modifier.statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(54.dp)) {
            TabItem(selected == TAB_TODAY, 0.4f, { onSelect(TAB_TODAY) }) { color ->
                Text(stringResource(R.string.tab_today), style = titleStyle, color = color)
            }
            TabItem(selected == TAB_CALENDAR, 0.4f, { onSelect(TAB_CALENDAR) }) { color ->
                Text(stringResource(R.string.tab_calendar), style = titleStyle, color = color)
            }
            TabItem(selected == TAB_SETTINGS, 0.2f, { onSelect(TAB_SETTINGS) }) { color ->
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.tab_settings), tint = color)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun RowScope.TabItem(selected: Boolean, weight: Float, onClick: () -> Unit, content: @Composable (Color) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .weight(weight)
            .fillMaxHeight()
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        contentAlignment = Alignment.Center,
    ) {
        content(if (selected) colors.primary else colors.onSurfaceVariant)
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .width(56.dp)
                    .height(3.dp)
                    .background(colors.primary, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)),
            )
        }
    }
}

@Composable
private fun TodayTab(vm: TodayViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val offset by vm.offset.collectAsStateWithLifecycle()
    val years by vm.years.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        if (offset != 0L) {
            FilledTonalButton(
                onClick = vm::backToToday,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
            ) { Text("↺ " + stringResource(R.string.back_to_today)) }
        }
        AnimatedContent(
            targetState = state,
            contentKey = { it.dateOrNull() },
            transitionSpec = {
                val from = initialState.dateOrNull()
                val to = targetState.dateOrNull()
                if (from == null || to == null) {
                    fadeIn() togetherWith fadeOut()
                } else {
                    // Moving forward slides in from the right, backward from the left.
                    val dir = if (to > from) 1 else -1
                    (slideInHorizontally { it * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir } + fadeOut())
                }
            },
            label = "today",
        ) { shown ->
            DayContent(shown, onSwipe = { step ->
                val next = shown.dateOrNull()?.plusDays(step.toLong())
                if (next != null && next.year in years) vm.move(step)
            })
        }
    }
}

private fun DayState.dateOrNull() = when (this) {
    DayState.Loading -> null
    is DayState.NoDataForYear -> date
    is DayState.Loaded -> date
}
