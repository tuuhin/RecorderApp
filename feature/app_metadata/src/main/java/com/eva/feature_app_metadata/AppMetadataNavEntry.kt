package com.eva.feature_app_metadata

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.RawRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.eva.feature_app_metadata.composables.rememberAppVersionName
import com.eva.feature_app_metadata.composables.rememberDeviceInfo
import com.eva.feature_app_metadata.screens.AboutScreen
import com.eva.feature_app_metadata.screens.ChangelogScreen
import com.eva.feature_app_metadata.screens.HelpAndFeedbackScreen
import com.eva.feature_app_metadata.screens.LicensesScreen
import com.eva.feature_app_metadata.screens.PrivacyScreen
import com.eva.feature_app_metadata.utils.AppIntentActions
import com.eva.feature_app_metadata.utils.AppIntentLauncherContract
import com.eva.feature_app_metadata.utils.AppIntentRequest
import com.eva.feature_app_metadata.viewmodel.PrivacyViewModel
import com.eva.navigation.AppMetadataNavDestinations
import com.eva.navigation.builder.NavDestinationBuilder
import com.eva.navigation.composables.BackArrow
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries

class AppMetadataNavEntry(@RawRes private val licensesRawRes: Int) : NavDestinationBuilder {

    override fun EntryProviderScope<NavKey>.navEntry(backStack: NavBackStack<NavKey>) {
        entry<AppMetadataNavDestinations.AboutRoute> {
            val launcher = rememberLauncherForActivityResult(AppIntentLauncherContract(), onResult = { })

            CompositionLocalProvider(
                LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current,
            ) {
                AboutScreen(
                    versionName = rememberAppVersionName(),
                    onShareApp = { launcher.launch(AppIntentRequest(AppIntentActions.SHARE_APP)) },
                    onNavigateToChangelog = { backStack.add(AppMetadataNavDestinations.ChangelogRoute) },
                    onNavigateToHelpAndFeedback = { backStack.add(AppMetadataNavDestinations.HelpAndFeedbackRoute) },
                    onNavigateToPrivacy = { backStack.add(AppMetadataNavDestinations.PrivacyRoute) },
                    onNavigateToLicenses = { backStack.add(AppMetadataNavDestinations.LicensesRoute) },
                    onOpenGithub = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_GITHUB_PROFILE)) },
                    onOpenX = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_X_PROFILE)) },
                    onOpenSponsorURL = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_SPONSORS_URL)) },
                    navigation = { BackArrow(backStack) },
                )
            }
        }
        entry<AppMetadataNavDestinations.ChangelogRoute> {
            CompositionLocalProvider(
                LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current,
            ) {
                ChangelogScreen(
                    navigation = { BackArrow(backStack) },
                )
            }
        }
        entry<AppMetadataNavDestinations.HelpAndFeedbackRoute> {
            val launcher = rememberLauncherForActivityResult(
                AppIntentLauncherContract(),
                onResult = { },
            )
            val deviceInfo = rememberDeviceInfo()

            CompositionLocalProvider(
                LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current,
            ) {
                HelpAndFeedbackScreen(
                    deviceInfo = deviceInfo,
                    onSendEmail = { includeDeviceInfo ->
                        launcher.launch(
                            AppIntentRequest(
                                action = AppIntentActions.SEND_EMAIL,
                                includeDeviceInfo = includeDeviceInfo,
                            ),
                        )
                    },
                    onReportProblem = { includeDeviceInfo ->
                        launcher.launch(
                            AppIntentRequest(
                                action = AppIntentActions.REPORT_ISSUE,
                                includeDeviceInfo = includeDeviceInfo,
                            ),
                        )
                    },
                    onMessageOnX = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_X_PROFILE)) },
                    navigation = { BackArrow(backStack) },
                )
            }
        }
        entry<AppMetadataNavDestinations.PrivacyRoute> {
            val launcher = rememberLauncherForActivityResult(
                AppIntentLauncherContract(),
                onResult = { },
            )
            val viewModel: PrivacyViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CompositionLocalProvider(
                LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current,
            ) {
                PrivacyScreen(
                    onOpenAppSettings = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_APP_SETTINGS)) },
                    onOpenPrivacyPolicy = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_PRIVACY_POLICY)) },
                    uiState = uiState,
                    onTelemetryConsentChanged = viewModel::onTelemetryConsentChanged,
                    navigation = { BackArrow(backStack) },
                )
            }
        }
        entry<AppMetadataNavDestinations.LicensesRoute> {
            val libraries by produceLibraries(licensesRawRes)

            CompositionLocalProvider(
                LocalSharedTransitionVisibilityScopeProvider provides LocalNavAnimatedContentScope.current,
            ) {
                LicensesScreen(
                    libraries = libraries,
                    navigation = { BackArrow(backStack) },
                )
            }
        }
    }
}
