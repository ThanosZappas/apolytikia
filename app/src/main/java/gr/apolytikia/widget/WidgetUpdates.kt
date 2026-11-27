package gr.apolytikia.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import gr.apolytikia.ApolytikiaApp
import gr.apolytikia.domain.LiturgicalDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/** Redraws the widget and keeps an alarm set for the next day change (18:00 by default). */
object WidgetUpdates {
    const val ACTION_ROLLOVER = "gr.apolytikia.action.WIDGET_ROLLOVER"

    suspend fun refresh(context: Context) {
        val ids = GlanceAppWidgetManager(context).getGlanceIds(HymnWidget::class.java)
        if (ids.isEmpty()) {
            cancel(context)
            return
        }
        HymnWidget().updateAll(context)
        scheduleNextRollover(context)
    }

    fun scheduleNextRollover(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val rollover = (context.applicationContext as ApolytikiaApp).container.settingsRepository.settings.value.rollover
        val at = LiturgicalDay.nextRollover(ZonedDateTime.now(), rollover).toInstant().toEpochMilli()
        val intent = rolloverIntent(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } else {
            // Without the exact-alarm permission Android may deliver this some minutes late.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(rolloverIntent(context))
    }

    private fun rolloverIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, WidgetUpdateReceiver::class.java).setAction(ACTION_ROLLOVER),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

/**
 * The freely resizable widget. No cancel on removal: all sizes share
 * one alarm, and [WidgetUpdates.refresh] drops it once no widget of any size is left.
 */
class HymnWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HymnWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdates.scheduleNextRollover(context)
    }
}

/** Same widget, registered again with a 5×5 starting size (class name kept so placed widgets survive). */
class HymnWidgetLargeReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HymnWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdates.scheduleNextRollover(context)
    }
}

/** Same widget, registered again with a 5×4 starting size. */
class HymnWidget5x4Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HymnWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdates.scheduleNextRollover(context)
    }
}

/** 18:00 alarm, boot, clock/time-zone changes and app updates: redraw and re-arm the alarm. */
class WidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                WidgetUpdates.refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
