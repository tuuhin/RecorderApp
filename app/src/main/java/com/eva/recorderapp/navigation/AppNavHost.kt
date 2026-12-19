package com.eva.recorderapp.navigation

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.eva.designsystem.utils.LocalSharedTransitionScopeProvider
import com.eva.designsystem.utils.LocalSnackBarProvider
import com.eva.feature_app_metadata.appMetadataEntries
import com.eva.feature_apperance.appearanceSettingsRoute
import com.eva.feature_categories.routes.categoryPickerRoute
import com.eva.feature_categories.routes.createOrEditCategoryRoute
import com.eva.feature_categories.routes.manageRecordingCategories
import com.eva.feature_editor.audioEditorRoute
import com.eva.feature_player.audioPlayerRoute
import com.eva.feature_recorder.recorderRoute
import com.eva.feature_recordings.bin.trashRecordingsRoute
import com.eva.feature_recordings.recordings.recordingsRoute
import com.eva.feature_recordings.rename.renameRecordingDialog
import com.eva.feature_recordings.search.recordingsSearchRoute
import com.eva.feature_settings.settingsRoute
import com.eva.feature_settings.speechEnhancementSettingsRoute
import com.eva.feature_settings.transcriptionSettingsRoute
import com.eva.feature_transcriptions.transcriptionsRoute
import com.eva.recorderapp.R
import com.eva.navigation.Nav3SizeTransform
import com.eva.navigation.NavRoutes
import com.eva.navigation.nav3SlideInFromLeftAndFadeIn
import com.eva.navigation.nav3SlideInFromRightAndFadeIn
import com.eva.navigation.nav3SlideOutToLeftAndFadeOut
import com.eva.navigation.nav3SlideOutToRightAndFadeOut
import com.eva.navigation.rememberSharedViewModelStoreNavEntryDecorator

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    startStack: List<NavKey> = listOf(NavRoutes.VoiceRecorder),
    onSetBackStack: (NavBackStack<NavKey>) -> Unit = {},
) {
    val backStack = rememberNavBackStack(*startStack.toTypedArray())

    LaunchedEffect(backStack) {
        onSetBackStack(backStack)
    }

    val snackBarProvider = remember { SnackbarHostState() }
    val sharedViewModelStoreDecorator = rememberSharedViewModelStoreNavEntryDecorator()

    SharedTransitionLayout {
        CompositionLocalProvider(
            LocalSnackBarProvider provides snackBarProvider,
            LocalSharedTransitionScopeProvider provides this,
        ) {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                modifier = modifier,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    sharedViewModelStoreDecorator,
                ),
                sceneStrategies = remember {
                    listOf(DialogSceneStrategy<NavKey>(), SinglePaneSceneStrategy<NavKey>())
                },
                sharedTransitionScope = this@SharedTransitionLayout,
                sizeTransform = Nav3SizeTransform,
                transitionSpec = {
                    nav3SlideInFromRightAndFadeIn togetherWith nav3SlideOutToLeftAndFadeOut
                },
                popTransitionSpec = {
                    nav3SlideInFromLeftAndFadeIn togetherWith nav3SlideOutToRightAndFadeOut
                },
                predictivePopTransitionSpec = {
                    nav3SlideInFromLeftAndFadeIn togetherWith nav3SlideOutToRightAndFadeOut
                },
                entryProvider = entryProvider {
                    // screens
                    recorderRoute(backStack)
                    recordingsRoute(backStack)
                    trashRecordingsRoute(backStack)
                    recordingsSearchRoute(backStack)
                    manageRecordingCategories(backStack)
                    settingsRoute(backStack)
                    transcriptionSettingsRoute(backStack)
                    speechEnhancementSettingsRoute(backStack)
                    appearanceSettingsRoute(backStack)
                    categoryPickerRoute(backStack)
                    createOrEditCategoryRoute(backStack)
                    // dialogs
                    renameRecordingDialog(backStack)
                    // player stack
                    audioPlayerRoute(backStack)
                    audioEditorRoute(backStack)
                    transcriptionsRoute(backStack)
                    // app metadata
                    appMetadataEntries(backStack = backStack, licensesRawRes = R.raw.aboutlibraries)
                },
            )
        }
    }
}
