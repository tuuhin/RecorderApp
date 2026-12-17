package com.eva.feature_settings.screen

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.feature_settings.SettingsPreviewFakes
import com.eva.feature_settings.composables.speechenhancer.SpeechEnhancerSettingsContent
import com.eva.feature_settings.utils.SpeechEnhancerSettingsEvents
import com.eva.feature_settings.utils.SpeechEnhancerSettingsUIModel
import com.eva.speech_enhancements.model_manager.data.SpeechModelInstalledState
import com.eva.designsystem.R
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider

@Composable
internal fun SpeechEnhancerSettingsScreen(
    uiModel: SpeechEnhancerSettingsUIModel,
    onEvent: (SpeechEnhancerSettingsEvents) -> Unit,
    navigation: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(text = stringResource(R.string.menu_option_speech_enhancement)) },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                SharedElementTransitionKeys.SETTINGS_SPEECH_ENHANCER_SHARED_BOUNDS,
                placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            ),
    ) { scPadding ->
        SpeechEnhancerSettingsContent(
            uiModel = uiModel,
            onEvent = onEvent,
            contentPadding = PaddingValues(
                start = scPadding.calculateStartPadding(layoutDirection) + dimensionResource(R.dimen.sc_padding),
                end = scPadding.calculateEndPadding(layoutDirection) + dimensionResource(R.dimen.sc_padding),
                top = scPadding.calculateTopPadding() + dimensionResource(R.dimen.sc_padding_secondary),
                bottom = scPadding.calculateBottomPadding() + dimensionResource(R.dimen.sc_padding_secondary),
            ),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@PreviewLightDark
@Composable
private fun SpeechEnhancerSettingsScreenPreview() = RecorderAppTheme {
    SpeechEnhancerSettingsScreen(
        uiModel = SpeechEnhancerSettingsUIModel(
            modelStatus = SpeechModelInstalledState.VALID,
            modelInfo = SettingsPreviewFakes.SPEECH_ENHANCER_MODEL_INFO,
        ),
        onEvent = {},
        navigation = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back_arrow),
            )
        },
    )
}
