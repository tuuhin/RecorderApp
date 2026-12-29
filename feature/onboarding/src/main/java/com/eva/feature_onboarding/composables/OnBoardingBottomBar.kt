package com.eva.feature_onboarding.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.eva.feature_onboarding.R
import com.eva.feature_onboarding.state.OnboardingPage

@Composable
internal fun OnBoardingBottomBar(
    currentPage: OnboardingPage,
    modifier: Modifier = Modifier,
    pages: List<OnboardingPage> = OnboardingPage.entries,
    onContinue: () -> Unit = {},
    windowInsets: WindowInsets = BottomAppBarDefaults.windowInsets,
    contentPadding: PaddingValues = BottomAppBarDefaults.ContentPadding,
) {
    val motionScheme = MaterialTheme.motionScheme
    val isLastPage = currentPage == pages.last()
    val currentIndex = pages.indexOf(currentPage).coerceAtLeast(0)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(windowInsets)
            .padding(contentPadding)
            .padding(top = 12.dp, bottom = 12.dp),
    ) {
        PagerDots(
            currentPage = currentPage,
            pages = pages,
            modifier = Modifier.semantics {
                stateDescription = "${currentIndex + 1} / ${pages.size}"
            },
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onContinue,
            shapes = ButtonDefaults.shapes(
                pressedShape = ButtonDefaults.pressedShape,
                shape = ButtonDefaults.shape,
            ),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
            modifier = Modifier.widthIn(min = 360.dp),
        ) {
            AnimatedContent(
                targetState = isLastPage,
                transitionSpec = {
                    scaleIn(animationSpec = motionScheme.defaultEffectsSpec()) togetherWith
                        scaleOut(animationSpec = motionScheme.defaultEffectsSpec())
                },
                label = "ContinueLabel",
            ) { lastPage ->
                Text(
                    text = stringResource(if (lastPage) R.string.action_get_started else R.string.action_continue),
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight),
                )
            }
        }
    }
}

@Composable
private fun PagerDots(
    currentPage: OnboardingPage,
    pages: List<OnboardingPage>,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val effectsSpec: FiniteAnimationSpec<Color> = motionScheme.defaultEffectsSpec()
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = MaterialTheme.colorScheme.secondaryContainer
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        pages.forEach { page ->
            val selected = page == currentPage
            val colorState = animateColorAsState(
                targetValue = if (selected) selectedColor else unselectedColor,
                animationSpec = effectsSpec,
                label = "DotColor",
            )
            Spacer(
                modifier = Modifier
                    .height(8.dp)
                    .animateContentSize(
                        animationSpec = motionScheme.defaultSpatialSpec(),
                    )
                    .width(if (selected) 24.dp else 8.dp)
                    .drawBehind {
                        drawRoundRect(
                            color = colorState.value,
                            cornerRadius = CornerRadius(size.height / 2f),
                        )
                    },
            )
        }
    }
}
