package com.eva.feature_player.artwork.composables

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.eva.billing.composables.ProFeatureMarker
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.designsystem.R as UiR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ArtworkMetadataItem(
    bitmap: ImageBitmap?,
    onEditArtwork: () -> Unit,
    onRemoveArtwork: () -> Unit,
    modifier: Modifier = Modifier,
    isProLocked: Boolean = false,
    isLoading: Boolean = false,
    isApplying: Boolean = false,
    errorMessage: String? = null,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    colors: ListItemColors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {

    val hasArtwork = bitmap != null
    val isBusy = isLoading || isApplying

    val processingState = when {
        isBusy -> ArtWorkLeadingIconState.IsLoadingBitmap
        bitmap != null -> ArtWorkLeadingIconState.HasBitmap(bitmap)
        else -> ArtWorkLeadingIconState.NoBitmap
    }

    ListItem(
        leadingContent = {
            Surface(
                shape = MaterialShapes.Square.toShape(),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp),
                ) {
                    Crossfade(
                        targetState = processingState,
                        modifier = Modifier.fillMaxSize(),
                    ) { state ->
                        when (state) {
                            is ArtWorkLeadingIconState.HasBitmap -> Image(
                                bitmap = state.image,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )

                            ArtWorkLeadingIconState.IsLoadingBitmap -> LoadingIndicator(modifier = Modifier.size(24.dp))
                            ArtWorkLeadingIconState.NoBitmap ->
                                Icon(
                                    painter = painterResource(UiR.drawable.ic_file_image),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                        }
                    }
                    if (isProLocked) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_lock),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
        supportingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        errorMessage != null -> errorMessage
                        isLoading -> stringResource(R.string.audio_artwork_loading)
                        hasArtwork -> stringResource(R.string.audio_artwork_set)
                        else -> stringResource(R.string.audio_artwork_not_set)
                    },
                    color = if (errorMessage != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ProFeatureMarker(isVisible = isProLocked)
            }
        },
        trailingContent = {
            SplitButtonLayout(
                leadingButton = {
                    SplitButtonDefaults.LeadingButton(
                        onClick = onEditArtwork,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    ) {
                        Text(
                            text = stringResource(if (hasArtwork) R.string.audio_artwork_change else R.string.audio_artwork_add),
                        )
                    }
                },
                trailingButton = {
                    SplitButtonDefaults.TrailingButton(
                        onClick = onRemoveArtwork,
                        enabled = hasArtwork && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_delete),
                            contentDescription = stringResource(R.string.audio_artwork_remove),
                        )
                    }
                },
            )
        },
        modifier = modifier,
        shapes = shapes,
        colors = colors,
    ) {
        Text(text = stringResource(R.string.audio_artwork_title))
    }
}

private sealed class ArtWorkLeadingIconState {
    data class HasBitmap(val image: ImageBitmap) : ArtWorkLeadingIconState()
    data object IsLoadingBitmap : ArtWorkLeadingIconState()
    data object NoBitmap : ArtWorkLeadingIconState()
}

private class BitmapPreviewParams : PreviewParameterProvider<ImageBitmap?> {

    private fun previewArtworkBitmap(): ImageBitmap {
        val bitmap = createBitmap(128, 128)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { color = Color.rgb(79, 124, 172) }
        canvas.drawRect(0f, 0f, 128f, 128f, paint)
        paint.color = Color.rgb(242, 193, 78)
        canvas.drawCircle(64f, 64f, 36f, paint)
        return bitmap.asImageBitmap()
    }

    override val values: Sequence<ImageBitmap?>
        get() = sequenceOf(previewArtworkBitmap(), null)
}

@PreviewLightDark
@Composable
private fun ArtworkMetadataItemWithArtworkPreview(
    @PreviewParameter(BitmapPreviewParams::class)
    thumbnail: ImageBitmap?,
) = RecorderAppTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        ArtworkMetadataItem(
            bitmap = thumbnail,
            isLoading = false,
            isApplying = false,
            errorMessage = null,
            isProLocked = true,
            shapes = ListItemDefaults.segmentedShapes(0, 1),
            onEditArtwork = {},
            onRemoveArtwork = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
