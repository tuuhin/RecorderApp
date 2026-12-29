@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.eva.feature_onboarding.composables

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.eva.feature_onboarding.R
import com.eva.feature_onboarding.state.OnboardingPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.eva.designsystem.R as UiR

private val pageBlurStarts = mapOf(
    OnboardingPage.WELCOME to 12.dp,
    OnboardingPage.FEATURES to 20.dp,
    OnboardingPage.SMART_FEATURES to 20.dp,
    OnboardingPage.PERMISSIONS to 18.dp,
    OnboardingPage.CONSENT to 18.dp,
)

private val pageBlurEnds = mapOf(
    OnboardingPage.WELCOME to 20.dp,
    OnboardingPage.FEATURES to 20.dp,
    OnboardingPage.SMART_FEATURES to 24.dp,
    OnboardingPage.PERMISSIONS to 24.dp,
    OnboardingPage.CONSENT to 24.dp,
)

@Composable
internal fun OnboardingCollage(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .blur {
                val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                    .coerceIn(0f, (pagerState.pageCount - 1).toFloat())
                val page = OnboardingPage.fromIndex(pagePosition.toInt())

                blurRadiusSpec = BlurRadiusSpec.verticalGradient(
                    startRadius = pageBlurStarts.getValue(page),
                    endRadius = pageBlurEnds.getValue(page),
                )
                edgeTreatment = BlurredEdgeTreatment.Unbounded
            },
    ) {
        CollageContent()
    }
}


@Composable
private fun rememberCollageIcons(): Map<Int, ImageVector> {
    val context = LocalContext.current
    val icons by produceState(emptyMap(), context) {
        value = withContext(Dispatchers.IO) { loadCollageIcons(context) }
    }
    return icons
}

private fun loadCollageIcons(
    context: Context,
): Map<Int, ImageVector> = listOf(
    R.drawable.ic_illus_microphone,
    R.drawable.ic_illus_waveform,
    R.drawable.ic_illus_player,
    R.drawable.ic_illus_edit,
    R.drawable.ic_illus_bookmark,
    R.drawable.ic_illus_transcript,
    R.drawable.ic_illus_sparkles,
    UiR.drawable.ic_list,
    UiR.drawable.ic_location,
    UiR.drawable.ic_music_lib,
    R.drawable.ic_record_player,
    UiR.drawable.ic_category_group,
    UiR.drawable.ic_mic_variant,
).mapNotNull { id ->
    runCatching {
        id to ImageVector.vectorResource(theme = context.theme, res = context.resources, resId = id)
    }.getOrNull()
}.toMap()

@Composable
private fun CollageContent() {
    val icons = rememberCollageIcons()

    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val onSecondaryContainer = MaterialTheme.colorScheme.onSecondaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val onTertiaryContainer = MaterialTheme.colorScheme.onTertiaryContainer

    val tiles = listOf(
        CollageTile(
            icon = R.drawable.ic_illus_microphone,
            centerX = .18f, centerY = .16f, size = 120.dp, rotation = -8f, scale = 1.05f,
            shape = MaterialShapes.SoftBurst,
            containerColor = primaryContainer, contentColor = onPrimaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_waveform,
            centerX = .70f, centerY = .11f, size = 88.dp, rotation = 10f, scale = 0.95f,
            contentColor = onSecondaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_player,
            centerX = .87f, centerY = .25f, size = 84.dp, rotation = -6f, scale = 1.0f,
            shape = MaterialShapes.Cookie9Sided,
            containerColor = secondaryContainer, contentColor = onSecondaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_edit,
            centerX = .11f, centerY = .33f, size = 100.dp, rotation = 12f, scale = 0.92f,
            shape = MaterialShapes.Clover4Leaf,
            containerColor = tertiaryContainer, contentColor = onTertiaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_bookmark,
            centerX = .44f, centerY = .22f, size = 80.dp, rotation = -12f, scale = 1.08f,
            contentColor = onTertiaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_transcript,
            centerX = .79f, centerY = .41f, size = 108.dp, rotation = 6f, scale = 1.0f,
            shape = MaterialShapes.SoftBurst,
            containerColor = secondaryContainer, contentColor = onSecondaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_sparkles,
            centerX = .19f, centerY = .46f, size = 96.dp, rotation = -4f, scale = 1.04f,
            shape = MaterialShapes.Cookie7Sided,
            containerColor = tertiaryContainer, contentColor = onTertiaryContainer,
        ),
        CollageTile(
            icon = UiR.drawable.ic_list,
            centerX = .09f, centerY = .60f, size = 72.dp, rotation = 8f, scale = 0.9f,
            contentColor = onPrimaryContainer,
        ),
        CollageTile(
            icon = UiR.drawable.ic_location,
            centerX = .55f, centerY = .64f, size = 70.dp, rotation = -10f, scale = 0.88f,
            contentColor = onSecondaryContainer,
        ),
        CollageTile(
            icon = UiR.drawable.ic_music_lib,
            centerX = .87f, centerY = .55f, size = 84.dp, rotation = 14f, scale = 0.96f,
            shape = MaterialShapes.Cookie9Sided,
            containerColor = primaryContainer, contentColor = onPrimaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_record_player,
            centerX = .36f, centerY = .74f, size = 86.dp, rotation = 9f, scale = 1.06f,
            contentColor = onPrimaryContainer,
        ),
        CollageTile(
            icon = UiR.drawable.ic_category_group,
            centerX = .82f, centerY = .80f, size = 76.dp, rotation = -8f, scale = 0.94f,
            contentColor = onTertiaryContainer,
        ),
        CollageTile(
            icon = UiR.drawable.ic_mic_variant,
            centerX = .12f, centerY = .84f, size = 80.dp, rotation = -6f, scale = 1.0f,
            contentColor = onTertiaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_sparkles,
            centerX = .62f, centerY = .31f, size = 68.dp, rotation = 18f, scale = 0.82f,
            contentColor = onPrimaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_bookmark,
            centerX = .91f, centerY = .69f, size = 72.dp, rotation = -15f, scale = 0.85f,
            contentColor = onSecondaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_waveform,
            centerX = .28f, centerY = .57f, size = 78.dp, rotation = -14f, scale = 1.12f,
            contentColor = onTertiaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_microphone,
            centerX = .66f, centerY = .88f, size = 88.dp, rotation = 11f, scale = 0.78f,
            shape = MaterialShapes.Clover4Leaf,
            containerColor = tertiaryContainer, contentColor = onTertiaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_player,
            centerX = .49f, centerY = .45f, size = 74.dp, rotation = 7f, scale = 0.86f,
            contentColor = onPrimaryContainer,
        ),
        CollageTile(
            icon = UiR.drawable.ic_list,
            centerX = .36f, centerY = .91f, size = 66.dp, rotation = -9f, scale = 0.84f,
            contentColor = onSecondaryContainer,
        ),
        CollageTile(
            icon = R.drawable.ic_illus_edit,
            centerX = .92f, centerY = .11f, size = 68.dp, rotation = 16f, scale = 0.76f,
            contentColor = onPrimaryContainer,
        ),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        tiles.forEach { tile ->
            val image = icons[tile.icon] ?: return@forEach
            Box(
                modifier = Modifier
                    .offset(
                        x = maxWidth * tile.centerX - tile.size / 2,
                        y = maxHeight * tile.centerY - tile.size / 2,
                    )
                    .size(tile.size)
                    .graphicsLayer {
                        rotationZ = tile.rotation
                        scaleX = tile.scale
                        scaleY = tile.scale
                    }
                    .then(
                        if (tile.shape != null && tile.containerColor != null)
                            Modifier.background(tile.containerColor, tile.shape.toShape())
                        else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = rememberVectorPainter(image),
                    contentDescription = null,
                    tint = tile.contentColor ?: MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(
                        if (tile.shape != null) tile.size * .48f else tile.size * .8f,
                    ),
                )
            }
        }
    }
}

private data class CollageTile(
    @DrawableRes val icon: Int,
    val centerX: Float,
    val centerY: Float,
    val size: Dp,
    val rotation: Float = 0f,
    val scale: Float = 1f,
    val shape: RoundedPolygon? = null,
    val containerColor: Color? = null,
    val contentColor: Color? = null,
)
