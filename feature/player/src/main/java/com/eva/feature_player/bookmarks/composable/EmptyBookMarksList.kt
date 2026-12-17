package com.eva.feature_player.bookmarks.composable

import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eva.designsystem.R as UiR
import com.eva.feature_player.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EmptyBookmarksList(modifier: Modifier = Modifier) {

    val transition = rememberInfiniteTransition()

    val rotateZ by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 25_000, easing = EaseIn),
            repeatMode = RepeatMode.Restart,
        ),
    )

    val shape = MaterialShapes.Sunny.toShape()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(size = 110.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        this.shape = shape
                        rotationZ = rotateZ
                    }
                    .background(color = MaterialTheme.colorScheme.tertiaryContainer),
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_empty_bookmark_list),
                contentDescription = stringResource(UiR.string.no_recordings),
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier
                    .matchParentSize()
                    .padding(32.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.no_bookmarks_found),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.no_bookmarks_found_desc),
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
