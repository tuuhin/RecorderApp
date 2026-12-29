package com.eva.recorderapp

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Window
import android.widget.Toast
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.eva.designsystem.activity.animateOnExit
import com.eva.feature_appearance.AppearanceSettingsViewModel
import com.eva.feature_appearance.models.isDark
import com.eva.feature_appearance.state.UIAppearanceSettingsModel
import com.eva.fontsprovider.common.AppFontsProvider
import com.eva.navigation.NavDestinations
import com.eva.navigation.PlayerNavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.recorderapp.composable.RecorderAppTheme
import com.eva.recorderapp.navigation.AppDeepLinkResolver
import com.eva.recorderapp.navigation.AppNavHost
import com.eva.recordings.domain.models.IncomingAudioFile
import com.eva.recordings.domain.provider.IncomingAudioResolver
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var incomingAudioResolver: IncomingAudioResolver

    @Inject
    lateinit var deepLinkResolver: AppDeepLinkResolver

    @Inject
    lateinit var fontProvider: AppFontsProvider

    @Inject
    lateinit var navEntryBuilders: Set<@JvmSuppressWildcards NavDestinationBuilder>

    private var backStack: NavBackStack<NavKey>? = null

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

        // seed the back stack with the deep link target, if the launch intent is one
        val startStack = deepLinkResolver.match(intent)?.backStack
            ?: listOf(NavDestinations.VoiceRecorder)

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

            val fontFamilies = remember { fontProvider.readFonts() }

            RecorderAppTheme(settings = appearance, fonts = fontFamilies) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    AppNavHost(
                        entryBuilders = navEntryBuilders,
                        startStack = startStack,
                        onSetBackStack = { stack ->
                            // set the back stack
                            if (backStack == null) backStack = stack
                            // handle the incoming intent if available via deep links or for audio files
                            handleIncomingIntent(intent)
                        },
                    )
                }
            }
        }
    }

    private fun observeAppearanceSettings() = lifecycleScope.launch {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            settingsViewmodel.settings.collectLatest { settings ->
                this@MainActivity.settings.value = settings
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // set the intent
        setIntent(intent)
        // handle deeplink
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incomingIntent: Intent?) {
        val stack = backStack ?: return
        if (incomingIntent == null || incomingIntent.action != Intent.ACTION_VIEW) return

        // the same intent is delivered again when the activity is recreated, failsafe
        if (incomingIntent.getBooleanExtra(EXTRA_INCOMING_INTENT_HANDLED, false)) return
        incomingIntent.putExtra(EXTRA_INCOMING_INTENT_HANDLED, true)

        // check if the intent resolves to a deep linked destination
        val match = deepLinkResolver.match(incomingIntent)
        if (match != null) {
            // a cold start already seeded the stack, so only rebuild when the target changed
            if (stack.lastOrNull() != match.key) {
                stack.clear()
                stack.addAll(match.backStack)
            }
            return
        }

        val uri = incomingIntent.data ?: return
        openIncomingAudioFile(uri)
    }

    private fun openIncomingAudioFile(uri: Uri) = lifecycleScope.launch {
        val uriString = uri.toString()

        val nextRoute =
            when (val resolution = incomingAudioResolver.resolve(uriString)) {
                is IncomingAudioFile.MediaStoreFile ->
                    PlayerNavDestinations.AudioPlayerRoute(audioId = resolution.audioId, appActionsEnabled = true)

                is IncomingAudioFile.Unindexed -> PlayerNavDestinations.AudioPlayerRoute(
                    audioId = -1,
                    appActionsEnabled = false,
                    mediaURI = resolution.uri,
                )

                IncomingAudioFile.Unavailable -> null
            }

        val stack = backStack ?: return@launch
        if (nextRoute != null) {
            stack.add(nextRoute)
        } else {
            Toast.makeText(this@MainActivity, R.string.unable_to_open_audio_file, Toast.LENGTH_LONG).show()
            if (stack.lastOrNull() != NavDestinations.VoiceRecordings) stack.add(NavDestinations.VoiceRecordings)
        }
    }

    @Suppress("DEPRECATION")
    private fun setTransitions() {
        // allow activity transitions
        window.requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS)
        // set transitions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(
                OVERRIDE_TRANSITION_OPEN,
                UiR.anim.activity_enter_transition,
                UiR.anim.activity_exit_transition,
            )
        } else {
            overridePendingTransition(
                UiR.anim.activity_enter_transition,
                UiR.anim.activity_exit_transition,
            )
        }
    }

    companion object {
        private const val EXTRA_INCOMING_INTENT_HANDLED = "EXTRA_INCOMING_INTENT_HANDLED"
    }
}
