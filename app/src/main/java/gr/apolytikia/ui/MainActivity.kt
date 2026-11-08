package gr.apolytikia.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gr.apolytikia.ApolytikiaApp
import gr.apolytikia.ui.theme.ApolytikiaTheme

class MainActivity : ComponentActivity() {
    /** A tab asked for by the launching intent (the widget asks for Σήμερα); consumed by AppScreen. */
    private val requestedTab = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readTab(intent)
        val container = (application as ApolytikiaApp).container
        setContent {
            val settings by container.settingsRepository.settings.collectAsStateWithLifecycle()
            ApolytikiaTheme(settings.palette, settings.themeMode) {
                AppScreen(container, requestedTab.value, onTabRequestHandled = { requestedTab.value = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readTab(intent)
    }

    private fun readTab(intent: Intent?) {
        intent?.takeIf { it.hasExtra(EXTRA_TAB) }?.let { requestedTab.value = it.getIntExtra(EXTRA_TAB, TAB_TODAY) }
    }

    companion object {
        const val EXTRA_TAB = "gr.apolytikia.extra.TAB"
    }
}
