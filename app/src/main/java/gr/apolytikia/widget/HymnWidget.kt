package gr.apolytikia.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontFamily
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.runtime.collectAsState
import gr.apolytikia.ApolytikiaApp
import gr.apolytikia.R
import gr.apolytikia.domain.GreekDates
import gr.apolytikia.domain.LiturgicalDay
import gr.apolytikia.domain.WidgetFit
import gr.apolytikia.ui.DayState
import gr.apolytikia.ui.MainActivity
import gr.apolytikia.ui.TAB_TODAY
import gr.apolytikia.ui.dayStates
import gr.apolytikia.ui.theme.Palette
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import java.time.ZonedDateTime

/** The widget's colours from the user's palette; light/dark follows the phone. */
private class WidgetColors(palette: Palette) {
    val background = ColorProvider(day = palette.light.background, night = palette.dark.background)
    val onBackground = ColorProvider(day = palette.light.onBackground, night = palette.dark.onBackground)
    val muted = ColorProvider(day = palette.light.onSurfaceVariant, night = palette.dark.onSurfaceVariant)
    val accent = ColorProvider(day = palette.light.primary, night = palette.dark.primary)
}

private const val PADDING_DP = 14f
private const val DATE_SP = 12f
private const val NAME_SP = 15f
private const val TONE_SP = 13f
private const val TEXT_SP = 14f

/** Home-screen widget: the current liturgical day's main hymn. */
class HymnWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as ApolytikiaApp).container
        // The day is worked out now, at render time, not taken from whatever scheduled the update.
        val settings = container.settingsRepository.settings.value
        val now = LiturgicalDay.dateAt(ZonedDateTime.now(), settings.rollover)
        val colors = WidgetColors(settings.palette)
        val initial = dayStates(flowOf(now), container.dataReady, container.repository)
            .first { it !is DayState.Loading }
        provideContent {
            // While the widget session lives, follow the day change and clock/time-zone changes too.
            val state by remember {
                dayStates(container.currentLiturgicalDate(), container.dataReady, container.repository)
            }.collectAsState(initial)
            WidgetBody(state, colors)
        }
    }
}

@Composable
private fun WidgetBody(state: DayState, c: WidgetColors) {
    val context = LocalContext.current
    val open = actionStartActivity(
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TAB, TAB_TODAY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
    )
    Column(
        GlanceModifier
            .fillMaxSize()
            .background(c.background)
            .cornerRadius(20.dp)
            .padding(horizontal = PADDING_DP.dp, vertical = 12.dp)
            .clickable(open),
    ) {
        when (state) {
            DayState.Loading -> Message(context.getString(R.string.loading), c)
            is DayState.NoDataForYear -> {
                DateLine(GreekDates.long(state.date), badge = null, c)
                Message(context.getString(R.string.no_data_for_year, state.date.year), c)
            }
            is DayState.Loaded -> {
                val hymn = state.hymns.firstOrNull()
                DateLine(GreekDates.long(state.date), WidgetFit.moreBadge(state.hymns.size), c)
                if (hymn == null) {
                    Message(context.getString(R.string.no_hymn_for_day), c)
                } else {
                    // The whole hymn, scrollable inside the widget; nothing is cut off.
                    LazyColumn(GlanceModifier.fillMaxSize()) {
                        item {
                            Text(hymn.name, modifier = GlanceModifier.clickable(open),
                                style = TextStyle(c.onBackground, NAME_SP.sp, FontWeight.Bold, fontFamily = FontFamily.Serif))
                        }
                        if (hymn.toneLine.isNotEmpty()) item {
                            Text(hymn.toneLine, modifier = GlanceModifier.padding(top = 2.dp).clickable(open),
                                style = TextStyle(c.accent, TONE_SP.sp, fontStyle = FontStyle.Italic, fontFamily = FontFamily.Serif))
                        }
                        item {
                            Text(hymn.text, modifier = GlanceModifier.padding(top = 6.dp, bottom = 4.dp).clickable(open),
                                style = TextStyle(c.onBackground, TEXT_SP.sp, fontFamily = FontFamily.Serif))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateLine(date: String, badge: String?, c: WidgetColors) {
    Row(GlanceModifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(date, maxLines = 1, modifier = GlanceModifier.defaultWeight(), style = TextStyle(c.muted, DATE_SP.sp))
        if (badge != null) {
            Text(badge, style = TextStyle(c.accent, DATE_SP.sp, FontWeight.Bold))
        }
    }
}

@Composable
private fun Message(text: String, c: WidgetColors) {
    Text(text, style = TextStyle(c.onBackground, TEXT_SP.sp, fontFamily = FontFamily.Serif))
}
