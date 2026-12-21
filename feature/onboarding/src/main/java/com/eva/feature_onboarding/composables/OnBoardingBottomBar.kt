package com.eva.feature_onboarding.composables

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.eva.feature_onboarding.R

@Composable
internal fun OnBoardingBottomBar(
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
    onContinue: () -> Unit = {},
    windowInsets: WindowInsets = BottomAppBarDefaults.windowInsets,
    contentPadding: PaddingValues = BottomAppBarDefaults.ContentPadding,
) {
    val motionScheme = MaterialTheme.motionScheme
    val isLastPage = currentPage == pageCount - 1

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
            pageCount = pageCount,
            modifier = Modifier.semantics {
                stateDescription = "${currentPage + 1} / $pageCount"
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
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 24.dp else 8.dp,
                animationSpec = motionScheme.defaultSpatialSpec(),
                label = "DotWidth",
            )
            val color by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondaryContainer,
                animationSpec = motionScheme.defaultEffectsSpec(),
                label = "DotColor",
            )
            Box(
                modifier = Modifier
                    .size(width = width, height = 8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
