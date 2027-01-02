package com.eva.feature_appearance

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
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
import com.eva.designsystem.R
import com.eva.designsystem.animation.SharedElementTransitionKeys
import com.eva.designsystem.animation.sharedBoundsWrapper
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.designsystem.utils.LocalSnackBarProvider
import com.eva.feature_appearance.composables.AppearanceSettingsContent
import com.eva.feature_appearance.state.AppearanceSettingsEvent
import com.eva.feature_appearance.state.UIAppearanceSettingsModel

@Composable
internal fun AppearanceSettingsScreen(
    settings: UIAppearanceSettingsModel,
    onEvent: (AppearanceSettingsEvent) -> Unit,
    navigation: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isColorOptionsLocked: Boolean = false,
) {
    val layoutDirection = LocalLayoutDirection.current
    val snackBarProvider = LocalSnackBarProvider.current
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        topBar = {
            MediumTopAppBar(
                title = { Text(text = stringResource(R.string.appearance_screen_title)) },
                navigationIcon = navigation,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackBarProvider) },
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sharedBoundsWrapper(
                SharedElementTransitionKeys.SETTINGS_APPEARANCE_SHARED_BOUNDS,
                placeHolderSize = SharedTransitionScope.PlaceholderSize.AnimatedSize,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            ),
    ) { scPadding ->
        AppearanceSettingsContent(
            settings = settings,
            onEvent = onEvent,
            isCustomColorLocked = isColorOptionsLocked,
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
private fun AppearanceSettingsScreenPreview() = RecorderAppTheme {
    AppearanceSettingsScreen(
        settings = UIAppearanceSettingsModel(),
        onEvent = {},
        navigation = {},
    )
}
