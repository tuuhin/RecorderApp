package com.eva.feature_onboarding.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_onboarding.R
import com.eva.feature_onboarding.composables.FeaturesPage
import com.eva.feature_onboarding.composables.ImportantPermissionsPage
import com.eva.feature_onboarding.composables.OnBoardingBottomBar
import com.eva.feature_onboarding.composables.OnboardingCollage
import com.eva.feature_onboarding.composables.SmartFeaturesPage
import com.eva.feature_onboarding.composables.WelcomePage
import com.eva.feature_onboarding.state.OnboardingEvent
import com.eva.feature_onboarding.state.OnboardingPage
import com.eva.feature_onboarding.state.OnboardingUiState
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR


@Composable
internal fun OnboardingScreen(
    uiState: OnboardingUiState,
    onEvent: (OnboardingEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState != OnboardingUiState.SHOW_ONBOARDING) return

    val pagerState = rememberPagerState(pageCount = { OnboardingPage.count })
    val scope = rememberCoroutineScope()
    val currentPage = OnboardingPage.fromIndex(pagerState.currentPage)

    LaunchedEffect(currentPage) {
        onEvent(OnboardingEvent.OnStepViewed(currentPage))
    }

    val isLastPage by remember(currentPage) {
        computedStateOf { currentPage == OnboardingPage.entries.last() }
    }
    val isNotFirstPage = currentPage != OnboardingPage.WELCOME

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            OnBoardingBottomBar(
                currentPage = currentPage,
                onContinue = {
                    if (isLastPage) onEvent(OnboardingEvent.OnCompleted)
                    else currentPage.next()?.let { nextPage ->
                        scope.launch { pagerState.animateScrollToPage(nextPage.index) }
                    }
                },
                contentPadding = PaddingValues(horizontal = dimensionResource(UiR.dimen.sc_padding)),
            )
        },
        modifier = modifier,
    ) { scPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingCollage(
                pagerState = pagerState,
                modifier = Modifier.fillMaxSize(),
            )
            HorizontalPager(
                state = pagerState,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapPositionalThreshold = .4f,
                    snapAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                ),
                contentPadding = PaddingValues(bottom = scPadding.calculateBottomPadding()),
                pageSpacing = dimensionResource(id = UiR.dimen.sc_padding_secondary),
                modifier = Modifier.fillMaxSize(),
            ) { index ->
                when (OnboardingPage.fromIndex(index)) {
                    OnboardingPage.WELCOME -> WelcomePage()
                    OnboardingPage.FEATURES -> FeaturesPage()
                    OnboardingPage.SMART_FEATURES -> SmartFeaturesPage()
                    OnboardingPage.PERMISSIONS -> ImportantPermissionsPage(
                        onPermissionRequested = { onEvent(OnboardingEvent.OnPermissionRequested(it)) },
                        onPermissionResult = { perms, granted ->
                            onEvent(OnboardingEvent.OnPermissionResult(perms, granted))
                        },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = dimensionResource(UiR.dimen.sc_padding))
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = isNotFirstPage,
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                ) {
                    TextButton(
                        onClick = {
                            currentPage.previous()?.let { previousPage ->
                                scope.launch { pagerState.animateScrollToPage(previousPage.index) }
                            }
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.action_previous),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !isLastPage,
                    enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                ) {
                    Button(
                        onClick = { onEvent(OnboardingEvent.OnSkipped) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                    ) {
                        Text(text = stringResource(R.string.action_skip))
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun OnboardingScreenPreview() = RecorderAppTheme {
    OnboardingScreen(
        uiState = OnboardingUiState.SHOW_ONBOARDING,
        onEvent = {},
    )
}
