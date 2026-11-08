package gr.apolytikia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontFamily
import java.time.DayOfWeek
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.height
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gr.apolytikia.AppContainer
import gr.apolytikia.R
import gr.apolytikia.domain.CalendarRange
import gr.apolytikia.domain.GreekDates
import gr.apolytikia.domain.monthWeeks
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarTab(container: AppContainer) {
    val today by remember { container.currentLiturgicalDate() }.collectAsStateWithLifecycle(initialValue = null)
    val years by container.repository.availableYears.collectAsStateWithLifecycle(initialValue = emptyList())
    val ready by container.dataReady.collectAsStateWithLifecycle()
    // Saved as plain numbers so they survive rotation and tab switches.
    var shownMonth by rememberSaveable { mutableStateOf<Long?>(null) } // YearMonth as months since year 0
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) } // LocalDate as epoch day

    val currentDay = today
    val range = CalendarRange.of(years)
    if (!ready || currentDay == null) {
        DayContent(DayState.Loading)
        return
    }
    if (range == null) {
        DayContent(DayState.NoDataForYear(currentDay))
        return
    }

    val selected = selectedDay?.let(LocalDate::ofEpochDay)
    if (selected != null) {
        BackHandler { selectedDay = null }
        DayDetail(selected, range, container,
            onDateChange = { selectedDay = it.toEpochDay() }, onBack = { selectedDay = null })
        return
    }

    val month = shownMonth?.let { YearMonth.of((it / 12).toInt(), (it % 12).toInt() + 1) }
        ?: range.clamp(YearMonth.from(currentDay))
    val feasts by remember(month) { container.repository.feastDays(month) }.collectAsStateWithLifecycle(emptySet())
    MonthView(
        month = month,
        highlighted = currentDay,
        feasts = feasts,
        range = range,
        onMonthChange = { shownMonth = it.year * 12L + (it.monthValue - 1) },
        onDayClick = { selectedDay = it.toEpochDay() },
    )
}

@Composable
private fun MonthView(
    month: YearMonth,
    highlighted: LocalDate,
    feasts: Set<LocalDate>,
    range: CalendarRange,
    onMonthChange: (YearMonth) -> Unit,
    onDayClick: (LocalDate) -> Unit,
) {
    val previous = month.minusMonths(1).takeIf { range.hasPrevious(month) }
    val next = month.plusMonths(1).takeIf { range.hasNext(month) }
    // Swipe like the day view: finger to the left → next month, to the right → previous.
    val swipe = Modifier.pointerInput(previous, next) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                when {
                    total < -SWIPE_PX && next != null -> onMonthChange(next)
                    total > SWIPE_PX && previous != null -> onMonthChange(previous)
                }
            },
            onHorizontalDrag = { _, dx -> total += dx },
        )
    }
    // Scrolls so that six weeks still fit in landscape.
    Box(Modifier.fillMaxSize().then(swipe).verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp)) {
            AnimatedContent(
                targetState = month,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { it * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir } + fadeOut())
                },
                label = "month",
            ) { shown ->
                MonthGrid(shown, highlighted, feasts, onDayClick)
            }
            // Month buttons under the grid, where the thumb reaches them easily.
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MonthButton("‹  " + (previous?.let(GreekDates::monthName) ?: ""), previous != null,
                    Modifier.weight(1f)) { previous?.let(onMonthChange) }
                MonthButton((next?.let(GreekDates::monthName) ?: "") + "  ›", next != null,
                    Modifier.weight(1f)) { next?.let(onMonthChange) }
            }
        }
    }
}

@Composable
private fun MonthGrid(month: YearMonth, highlighted: LocalDate, feasts: Set<LocalDate>, onDayClick: (LocalDate) -> Unit) {
    Column {
        Text(
            GreekDates.monthTitle(month),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        Ornament(Modifier.padding(top = 6.dp, bottom = 12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .padding(4.dp)
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(15.dp))
                .padding(horizontal = 6.dp, vertical = 10.dp),
        ) {
            Row(Modifier.padding(bottom = 6.dp)) {
                GreekDates.WEEKDAYS_SHORT.forEachIndexed { index, name ->
                    Text(
                        name,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Serif),
                        color = if (index == 6) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            monthWeeks(month).forEach { week ->
                Row(horizontalArrangement = Arrangement.SpaceEvenly) {
                    week.forEach { date ->
                        Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                            if (date != null) DayCell(date, date == highlighted, marked = date in feasts || date.dayOfWeek == DayOfWeek.SUNDAY, onDayClick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthButton(label: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.6f else 0.2f)),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold))
    }
}

private const val SWIPE_PX = 120f

@Composable
/** [marked]: Sundays and great feasts get a small cross under the number. */
private fun DayCell(date: LocalDate, highlighted: Boolean, marked: Boolean, onClick: (LocalDate) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .then(if (highlighted) Modifier.background(colors.primary) else Modifier)
            .clickable { onClick(date) }
            .semantics { contentDescription = GreekDates.long(date) },
        contentAlignment = Alignment.Center,
    ) {
        val ink = when {
            highlighted -> colors.onPrimary
            marked -> colors.primary
            else -> colors.onSurface
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                fontWeight = if (highlighted || marked) FontWeight.Bold else FontWeight.Normal,
                color = ink,
            )
            if (marked) SmallCross(ink)
        }
    }
}

@Composable
private fun DayDetail(
    date: LocalDate,
    range: CalendarRange,
    container: AppContainer,
    onDateChange: (LocalDate) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        // Back to the month the day belongs to, e.g. «‹ Νοέμβριος 2026».
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 2.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
            contentPadding = PaddingValues(start = 12.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Text("‹", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 10.dp))
            Text(
                GreekDates.monthTitle(YearMonth.from(date)),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        AnimatedContent(
            targetState = date,
            transitionSpec = {
                // Moving forward slides in from the right, backward from the left.
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir } + fadeOut())
            },
            label = "day",
        ) { shown ->
            val state by remember(shown) { dayStates(flowOf(shown), container.dataReady, container.repository) }
                .collectAsStateWithLifecycle(initialValue = DayState.Loading)
            DayContent(state, onSwipe = { step ->
                val next = shown.plusDays(step.toLong())
                if (next.year in range.firstYear..range.lastYear) onDateChange(next)
            })
        }
    }
}

@Composable
private fun SmallCross(color: Color) {
    Canvas(Modifier.size(9.dp)) {
        val bar = 1.6.dp.toPx()
        drawRect(color, Offset(size.width / 2 - bar / 2, 0f), Size(bar, size.height))
        drawRect(color, Offset(0f, size.height * 0.33f - bar / 2), Size(size.width, bar))
    }
}
