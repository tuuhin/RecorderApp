package com.eva.feature_app_metadata

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.RawRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navigation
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
import com.eva.navigation.AppMetadataSubGraph
import com.eva.navigation.BackArrow
import com.eva.navigation.animatedComposable
import com.eva.designsystem.utils.LocalSharedTransitionVisibilityScopeProvider
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries

fun NavGraphBuilder.appMetadataNavGraph(
    controller: NavController,
    @RawRes licensesRawRes: Int,
) = navigation<AppMetadataSubGraph.NavGraph>(
    startDestination = AppMetadataSubGraph.AboutRoute::class,
) {
    animatedComposable<AppMetadataSubGraph.AboutRoute> {
        val launcher = rememberLauncherForActivityResult(
            AppIntentLauncherContract(),
            onResult = { },
        )

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            AboutScreen(
                versionName = rememberAppVersionName(),
                onShareApp = { launcher.launch(AppIntentRequest(AppIntentActions.SHARE_APP)) },
                onNavigateToChangelog = { controller.navigate(AppMetadataSubGraph.ChangelogRoute) },
                onNavigateToHelpAndFeedback = { controller.navigate(AppMetadataSubGraph.HelpAndFeedbackRoute) },
                onNavigateToPrivacy = { controller.navigate(AppMetadataSubGraph.PrivacyRoute) },
                onNavigateToLicenses = { controller.navigate(AppMetadataSubGraph.LicensesRoute) },
                onOpenGithub = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_GITHUB_PROFILE)) },
                onOpenX = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_X_PROFILE)) },
                onOpenSponsorURL = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_SPONSORS_URL)) },
                navigation = { controller.BackArrow() },
            )
        }
    }
    animatedComposable<AppMetadataSubGraph.ChangelogRoute> {
        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            ChangelogScreen(
                navigation = { controller.BackArrow() },
            )
        }
    }
    animatedComposable<AppMetadataSubGraph.HelpAndFeedbackRoute> {
        val launcher = rememberLauncherForActivityResult(
            AppIntentLauncherContract(),
            onResult = { },
        )
        val deviceInfo = rememberDeviceInfo()

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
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
                navigation = { controller.BackArrow() },
            )
        }
    }
    animatedComposable<AppMetadataSubGraph.PrivacyRoute> {
        val launcher = rememberLauncherForActivityResult(
            AppIntentLauncherContract(),
            onResult = { },
        )

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            PrivacyScreen(
                onOpenAppSettings = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_APP_SETTINGS)) },
                onOpenPrivacyPolicy = { launcher.launch(AppIntentRequest(AppIntentActions.OPEN_PRIVACY_POLICY)) },
                navigation = { controller.BackArrow() },
            )
        }
    }
    animatedComposable<AppMetadataSubGraph.LicensesRoute> {
        val libraries by produceLibraries(licensesRawRes)

        CompositionLocalProvider(LocalSharedTransitionVisibilityScopeProvider provides this) {
            LicensesScreen(
                libraries = libraries,
                navigation = { controller.BackArrow() },
            )
        }
    }
}
