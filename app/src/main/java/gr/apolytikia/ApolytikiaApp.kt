package gr.apolytikia

import android.app.Application
import android.content.Context
import androidx.room.Room
import gr.apolytikia.data.HymnDatabase
import gr.apolytikia.data.HymnImporter
import gr.apolytikia.data.HymnRepository
import gr.apolytikia.data.SettingsRepository
import gr.apolytikia.domain.liturgicalDates
import gr.apolytikia.system.clockChanges
import gr.apolytikia.ui.theme.Palette
import gr.apolytikia.ui.theme.ThemeMode
import gr.apolytikia.widget.WidgetUpdates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class ApolytikiaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.startImport()
    }
}

/** Manual dependency wiring; the app is small enough not to need a DI framework. */
class AppContainer(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database = Room.databaseBuilder(context, HymnDatabase::class.java, "apolytikia.db")
        // Everything in the database comes from bundled assets, so it can always be rebuilt.
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    private val importer = HymnImporter(context.assets, database.hymnDao())

    val repository = HymnRepository(database.hymnDao())

    val settingsRepository = SettingsRepository(context)

    private val _dataReady = MutableStateFlow(false)

    /** False until the bundled data has been checked/imported at startup. */
    val dataReady: StateFlow<Boolean> = _dataReady.asStateFlow()

    /**
     * The current liturgical date; re-read at the user's day-change time (18:00 by default),
     * when that setting changes, and whenever the clock or time zone changes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun currentLiturgicalDate(): Flow<LocalDate> =
        settingsRepository.settings.map { it.rollover }.distinctUntilChanged()
            .flatMapLatest { rollover -> clockChanges(context).flatMapLatest { liturgicalDates(rollover) } }
            .distinctUntilChanged()

    fun setRollover(time: LocalTime) {
        settingsRepository.setRollover(time)
        refreshWidget()
    }

    fun setPalette(palette: Palette) {
        settingsRepository.setPalette(palette)
        refreshWidget()
    }

    fun setThemeMode(mode: ThemeMode) {
        settingsRepository.setThemeMode(mode)
        refreshWidget()
    }

    private fun refreshWidget() {
        scope.launch { WidgetUpdates.refresh(context) }
    }

    fun startImport() {
        scope.launch {
            importer.importIfChanged()
            _dataReady.value = true
            // Every app start redraws the widget and re-arms its alarm, in case the system
            // dropped it (e.g. MIUI after a force stop).
            WidgetUpdates.refresh(context)
        }
    }
}
