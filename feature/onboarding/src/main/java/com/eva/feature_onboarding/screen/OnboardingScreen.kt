package com.eva.feature_onboarding.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.eva.feature_onboarding.composables.FeaturesPage
import com.eva.feature_onboarding.composables.ImportantPermissionsPage
import com.eva.feature_onboarding.composables.OnBoardingBottomBar
import com.eva.feature_onboarding.composables.OnboardingCollage
import com.eva.feature_onboarding.composables.SmartFeaturesPage
import com.eva.feature_onboarding.composables.WelcomePage
import com.eva.designsystem.theme.RecorderAppTheme
import kotlinx.coroutines.launch
import com.eva.designsystem.R as UiR
import com.eva.feature_onboarding.R


@Composable
internal fun OnboardingScreen(
    modifier: Modifier = Modifier,
    onContinueToApp: () -> Unit = {},
) {
    val pagerState = rememberPagerState { 4 }
    val scope = rememberCoroutineScope()

    val isLastPage by remember(pagerState) {
        derivedStateOf { pagerState.currentPage == pagerState.pageCount - 1 }
    }
    val isNotFirstPage by remember(pagerState) {
        derivedStateOf { pagerState.currentPage > 0 }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            OnBoardingBottomBar(
                currentPage = pagerState.currentPage,
                pageCount = pagerState.pageCount,
                onContinue = {
                    if (isLastPage) onContinueToApp()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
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
            ) { idx ->
                when (idx) {
                    1 -> FeaturesPage()
                    2 -> SmartFeaturesPage()
                    3 -> ImportantPermissionsPage()
                    else -> WelcomePage()
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = dimensionResource(UiR.dimen.sc_padding),
                        end = dimensionResource(UiR.dimen.sc_padding),
                    )
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Crossfade(
                    targetState = isNotFirstPage,
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                ) { visible ->
                    if (visible)
                        TextButton(
                            onClick = {
                                val previous = pagerState.currentPage - 1
                                if (previous >= 0) {
                                    scope.launch { pagerState.animateScrollToPage(previous) }
                                }
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.action_previous),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    else Spacer(modifier = Modifier)
                }

                AnimatedVisibility(
                    visible = !isLastPage,
                    enter = fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = fadeOut(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
                ) {
                    Button(
                        onClick = onContinueToApp,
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
private fun OnboardingScreenPreview() = RecorderAppTheme() {
    OnboardingScreen()
}
