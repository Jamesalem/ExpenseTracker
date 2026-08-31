package com.jamesalem.expensetracker

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.jamesalem.expensetracker.data.repository.SettingsRepository
import com.jamesalem.expensetracker.ui.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate() so the system swaps the launch
        // theme for Theme.ExpenseTracker on the very first frame.
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)

        // Hold the splash until settings have loaded, so the app never flashes a
        // light-themed frame before a dark-mode user's theme is resolved, and
        // never shows Home for an instant before the lock screen appears.
        splashScreen.setKeepOnScreenCondition { !AppReadyState.isReady }

        applyScreenPrivacy()

        // Transparent bars in both themes; the system picks icon contrast per
        // theme, which is why this is set at runtime rather than in themes.xml.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(TRANSPARENT, TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(TRANSPARENT, TRANSPARENT)
        )

        setContent {
            // AppNavHost owns the theme: it is the only place that knows the
            // user's persisted ThemeMode. Wrapping it in a second theme here
            // would resolve colours twice and flash the wrong palette on start.
            AppNavHost(Modifier.fillMaxSize())
        }
    }

    /**
     * Keeps balances out of the task-switcher thumbnail and blocks screenshots while the
     * setting is on.
     *
     * Android captures a preview of whatever is on screen when the user leaves the app
     * and shows it in the recents list, so without FLAG_SECURE an app built around
     * financial privacy leaks the user's balance to anyone glancing at their phone.
     * Applied reactively because the user can turn it off, and the window flag has to be
     * cleared as well as set for that to take effect without a restart.
     */
    private fun applyScreenPrivacy() {
        lifecycleScope.launch {
            settingsRepository.appSettings
                .map { it.secureScreen }
                .distinctUntilChanged()
                .collect { secure ->
                    if (secure) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }
    }

    private companion object {
        const val TRANSPARENT = android.graphics.Color.TRANSPARENT
    }
}

/**
 * Single flag the splash screen polls. [AppNavHost] flips it once the persisted settings
 * have been read and it knows which theme and start destination to use.
 */
object AppReadyState {
    @Volatile
    var isReady: Boolean = false
}
