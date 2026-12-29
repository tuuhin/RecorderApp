@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.eva.feature_onboarding.composables

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.eva.feature_onboarding.R
import com.eva.feature_onboarding.state.OnboardingPage
import kotlin.math.roundToInt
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

private val pageBlurSpecs: List<BlurRadiusSpec> = OnboardingPage.entries.map { page ->
    BlurRadiusSpec.verticalGradient(
        startRadius = pageBlurStarts.getValue(page),
        endRadius = pageBlurEnds.getValue(page),
    )
}

@Composable
internal fun OnboardingCollage(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        LegacyCollageFallback(modifier = modifier)
        return
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Modifier.blur {
            val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (pagerState.pageCount - 1).toFloat())

            blurRadiusSpec = pageBlurSpecs[pagePosition.toInt()]
            edgeTreatment = BlurredEdgeTreatment.Unbounded
        }
    } else {
        Modifier.blur(
            radius = 20.dp,
            edgeTreatment = BlurredEdgeTreatment.Unbounded,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(blurModifier),
    ) {
        CollageContent()
    }
}

@Composable
private fun LegacyCollageFallback(
    modifier: Modifier = Modifier,
) {
    val scrimColor = MaterialTheme.colorScheme.background.copy(alpha = .3f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                drawRect(color = scrimColor)
            },
    ) {
        CollageContent(
            modifier = Modifier.graphicsLayer { alpha = .4f },
        )
    }
}

@Composable
private fun CollageContent(
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Layout(
        content = {
            collageTiles.forEach { tile ->
                CollageTileBox(tile = tile, colorScheme = colorScheme)
            }
        },
        modifier = modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val placeables = measurables.map { it.measure(Constraints()) }
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val tile = collageTiles[index]
                placeable.placeRelative(
                    x = (width * tile.centerX - placeable.width / 2f).roundToInt(),
                    y = (height * tile.centerY - placeable.height / 2f).roundToInt(),
                )
            }
        }
    }
}

@Composable
private fun CollageTileBox(
    tile: CollageTile,
    colorScheme: ColorScheme,
) {
    Box(
        modifier = Modifier
            .size(tile.size)
            .graphicsLayer {
                rotationZ = tile.rotation
                scaleX = tile.scale
                scaleY = tile.scale
            }
            .then(
                if (tile.shape != null && tile.containerColor != null) {
                    Modifier.background(
                        color = tile.containerColor.resolve(colorScheme),
                        shape = tile.shape.toShape(),
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(tile.icon),
            contentDescription = null,
            tint = tile.contentColor?.resolve(colorScheme) ?: colorScheme.onSurface,
            modifier = Modifier.size(
                if (tile.shape != null) tile.size * .48f else tile.size * .8f,
            ),
        )
    }
}

private enum class CollageColor {
    PrimaryContainer,
    OnPrimaryContainer,
    SecondaryContainer,
    OnSecondaryContainer,
    TertiaryContainer,
    OnTertiaryContainer,
}

private fun CollageColor.resolve(colorScheme: ColorScheme): Color = when (this) {
    CollageColor.PrimaryContainer -> colorScheme.primaryContainer
    CollageColor.OnPrimaryContainer -> colorScheme.onPrimaryContainer
    CollageColor.SecondaryContainer -> colorScheme.secondaryContainer
    CollageColor.OnSecondaryContainer -> colorScheme.onSecondaryContainer
    CollageColor.TertiaryContainer -> colorScheme.tertiaryContainer
    CollageColor.OnTertiaryContainer -> colorScheme.onTertiaryContainer
}

private val collageTiles = listOf(
    CollageTile(
        icon = R.drawable.ic_illus_microphone,
        centerX = .18f, centerY = .16f, size = 120.dp, rotation = -8f, scale = 1.05f,
        shape = MaterialShapes.SoftBurst,
        containerColor = CollageColor.PrimaryContainer,
        contentColor = CollageColor.OnPrimaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_waveform,
        centerX = .70f, centerY = .11f, size = 88.dp, rotation = 10f, scale = 0.95f,
        contentColor = CollageColor.OnSecondaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_player,
        centerX = .87f, centerY = .25f, size = 84.dp, rotation = -6f, scale = 1.0f,
        shape = MaterialShapes.Cookie9Sided,
        containerColor = CollageColor.SecondaryContainer,
        contentColor = CollageColor.OnSecondaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_edit,
        centerX = .11f, centerY = .33f, size = 100.dp, rotation = 12f, scale = 0.92f,
        shape = MaterialShapes.Clover4Leaf,
        containerColor = CollageColor.TertiaryContainer,
        contentColor = CollageColor.OnTertiaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_bookmark,
        centerX = .44f, centerY = .22f, size = 80.dp, rotation = -12f, scale = 1.08f,
        contentColor = CollageColor.OnTertiaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_transcript,
        centerX = .79f, centerY = .41f, size = 108.dp, rotation = 6f, scale = 1.0f,
        shape = MaterialShapes.SoftBurst,
        containerColor = CollageColor.SecondaryContainer,
        contentColor = CollageColor.OnSecondaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_sparkles,
        centerX = .19f, centerY = .46f, size = 96.dp, rotation = -4f, scale = 1.04f,
        shape = MaterialShapes.Cookie7Sided,
        containerColor = CollageColor.TertiaryContainer,
        contentColor = CollageColor.OnTertiaryContainer,
    ),
    CollageTile(
        icon = UiR.drawable.ic_list,
        centerX = .09f, centerY = .60f, size = 72.dp, rotation = 8f, scale = 0.9f,
        contentColor = CollageColor.OnPrimaryContainer,
    ),
    CollageTile(
        icon = UiR.drawable.ic_location,
        centerX = .55f, centerY = .64f, size = 70.dp, rotation = -10f, scale = 0.88f,
        contentColor = CollageColor.OnSecondaryContainer,
    ),
    CollageTile(
        icon = UiR.drawable.ic_music_lib,
        centerX = .87f, centerY = .55f, size = 84.dp, rotation = 14f, scale = 0.96f,
        shape = MaterialShapes.Cookie9Sided,
        containerColor = CollageColor.PrimaryContainer,
        contentColor = CollageColor.OnPrimaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_record_player,
        centerX = .36f, centerY = .74f, size = 86.dp, rotation = 9f, scale = 1.06f,
        contentColor = CollageColor.OnPrimaryContainer,
    ),
    CollageTile(
        icon = UiR.drawable.ic_category_group,
        centerX = .82f, centerY = .80f, size = 76.dp, rotation = -8f, scale = 0.94f,
        contentColor = CollageColor.OnTertiaryContainer,
    ),
    CollageTile(
        icon = UiR.drawable.ic_mic_variant,
        centerX = .12f, centerY = .84f, size = 80.dp, rotation = -6f, scale = 1.0f,
        contentColor = CollageColor.OnTertiaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_sparkles,
        centerX = .62f, centerY = .31f, size = 68.dp, rotation = 18f, scale = 0.82f,
        contentColor = CollageColor.OnPrimaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_bookmark,
        centerX = .91f, centerY = .69f, size = 72.dp, rotation = -15f, scale = 0.85f,
        contentColor = CollageColor.OnSecondaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_waveform,
        centerX = .28f, centerY = .57f, size = 78.dp, rotation = -14f, scale = 1.12f,
        contentColor = CollageColor.OnTertiaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_microphone,
        centerX = .66f, centerY = .88f, size = 88.dp, rotation = 11f, scale = 0.78f,
        shape = MaterialShapes.Clover4Leaf,
        containerColor = CollageColor.TertiaryContainer,
        contentColor = CollageColor.OnTertiaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_player,
        centerX = .49f, centerY = .45f, size = 74.dp, rotation = 7f, scale = 0.86f,
        contentColor = CollageColor.OnPrimaryContainer,
    ),
    CollageTile(
        icon = UiR.drawable.ic_list,
        centerX = .36f, centerY = .91f, size = 66.dp, rotation = -9f, scale = 0.84f,
        contentColor = CollageColor.OnSecondaryContainer,
    ),
    CollageTile(
        icon = R.drawable.ic_illus_edit,
        centerX = .92f, centerY = .11f, size = 68.dp, rotation = 16f, scale = 0.76f,
        contentColor = CollageColor.OnPrimaryContainer,
    ),
)

@Immutable
private data class CollageTile(
    @DrawableRes val icon: Int,
    val centerX: Float,
    val centerY: Float,
    val size: Dp,
    val rotation: Float = 0f,
    val scale: Float = 1f,
    val shape: RoundedPolygon? = null,
    val containerColor: CollageColor? = null,
    val contentColor: CollageColor? = null,
)
