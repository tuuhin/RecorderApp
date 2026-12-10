package com.eva.recorderapp

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import com.eva.feature_apperance.AppearanceSettingsViewModel
import com.eva.feature_apperance.models.isDark
import com.eva.feature_apperance.state.UIAppearanceSettingsModel
import com.eva.recorderapp.composable.RecorderAppTheme
import com.eva.recorderapp.navigation.AppNavHost
import com.eva.ui.R
import com.eva.ui.activity.animateOnExit
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var navController: NavHostController? = null

    private val settingsViewmodel: AppearanceSettingsViewModel by viewModels()

    private val settings = MutableStateFlow(UIAppearanceSettingsModel())

    override fun onCreate(savedInstanceState: Bundle?) {

        // splash needs to be initiated here
        val splash = installSplashScreen()
        // hold the splash screen until the persisted appearance is read, avoids a theme flash
        splash.setKeepOnScreenCondition { !settings.value.isSetupDone }

        super.onCreate(savedInstanceState)

        observeAppearanceSettings()

        // set enable edge to edge normally
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false

        // on splash complete again enable edge to edge
        splash.animateOnExit(onAnimationEnd = { })
        // set activity transitions
        setTransitions()

        setContent {
            val appearance by settings.collectAsStateWithLifecycle()
            val isDarkTheme = appearance.themeMode.isDark

            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        lightScrim = Color.TRANSPARENT,
                        darkScrim = Color.TRANSPARENT,
                        detectDarkMode = { isDarkTheme },
                    ),
                    navigationBarStyle = SystemBarStyle.auto(
                        lightScrim = Color.TRANSPARENT,
                        darkScrim = Color.TRANSPARENT,
                        detectDarkMode = { isDarkTheme },
                    ),
                )
            }

            RecorderAppTheme(settings = appearance) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AppNavHost(
                        onSetController = { controller ->
                            // set nav controller
                            if (navController == null) navController = controller
                            // handle the incoming intent if available via deep links
                            if (intent != null && intent.data != null) {
                                navController?.handleDeepLink(intent)
                            }
                        },
                    )
                }
            }
        }
    }

    private fun observeAppearanceSettings() = lifecycleScope.launch {
        settingsViewmodel.settings.onEach { settings ->
            this@MainActivity.settings.value = settings
        }.launchIn(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // set the intent
        setIntent(intent)
        // handle deeplink
        navController?.handleDeepLink(intent)
    }

    @Suppress("DEPRECATION")
    private fun setTransitions() {
        // allow activity transitions
        window.requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS)
        // set transitions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                OVERRIDE_TRANSITION_OPEN,
                R.anim.activity_enter_transition,
                R.anim.activity_exit_transition,
            )
        } else {
            overridePendingTransition(
                R.anim.activity_enter_transition,
                R.anim.activity_exit_transition,
            )
        }
    }
}
