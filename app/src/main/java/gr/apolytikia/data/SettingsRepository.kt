package gr.apolytikia.data

import android.content.Context
import gr.apolytikia.domain.LiturgicalDay
import gr.apolytikia.ui.theme.Palette
import gr.apolytikia.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalTime

data class AppSettings(
    val rollover: LocalTime = LiturgicalDay.DEFAULT_ROLLOVER,
    val palette: Palette = Palette.CINNABAR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/** User settings, kept in SharedPreferences (built into Android; no extra library). */
class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun read() = AppSettings(
        rollover = LocalTime.ofSecondOfDay(
            prefs.getInt(KEY_ROLLOVER, LiturgicalDay.DEFAULT_ROLLOVER.toSecondOfDay() / 60) * 60L),
        palette = prefs.getString(KEY_PALETTE, null)
            ?.let { name -> Palette.entries.firstOrNull { it.name == name } } ?: Palette.CINNABAR,
        themeMode = prefs.getString(KEY_THEME_MODE, null)
            ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.SYSTEM,
    )

    fun setRollover(time: LocalTime) {
        prefs.edit().putInt(KEY_ROLLOVER, time.toSecondOfDay() / 60).apply()
        _settings.value = read()
    }

    fun setPalette(palette: Palette) {
        prefs.edit().putString(KEY_PALETTE, palette.name).apply()
        _settings.value = read()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _settings.value = read()
    }

    private companion object {
        const val KEY_ROLLOVER = "rollover_minutes"
        const val KEY_PALETTE = "palette"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
