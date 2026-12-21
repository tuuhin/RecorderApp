package com.eva.feature_player.artwork.composables

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ArtworkMetadataItem(
    bitmap: ImageBitmap?,
    onArtworkPicked: (Uri) -> Unit,
    onRemoveArtwork: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isUpdating: Boolean = false,
    isProcessing: Boolean = false,
    errorMessage: String? = null,
    shapes: ListItemShapes = ListItemDefaults.shapes(),
    colors: ListItemColors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {

    val currentOnArtWorkPicked by rememberUpdatedState(onArtworkPicked)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) currentOnArtWorkPicked(uri) },
    )

    val hasArtwork = bitmap != null
    val isBusy = isLoading || isUpdating || isProcessing

    val processingState by remember(isBusy) {
        derivedStateOf {
            when {
                isBusy -> ArtWorkLeadingIconState.IsLoadingBitmap
                bitmap != null -> ArtWorkLeadingIconState.HasBitmap(bitmap)
                else -> ArtWorkLeadingIconState.NoBitmap
            }
        }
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
                        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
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
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                        }
                    }
                }
            }
        },
        supportingContent = {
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
        },
        trailingContent = {
            SplitButtonLayout(
                leadingButton = {
                    SplitButtonDefaults.LeadingButton(
                        onClick = {
                            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    ) {
                        Text(text = stringResource(if (hasArtwork) R.string.audio_artwork_change else R.string.audio_artwork_add))
                    }
                },
                trailingButton = {
                    SplitButtonDefaults.TrailingButton(
                        onClick = onRemoveArtwork,
                        enabled = hasArtwork,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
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
            isUpdating = false,
            isProcessing = false,
            errorMessage = null,
            shapes = ListItemDefaults.segmentedShapes(0, 1),
            onArtworkPicked = {},
            onRemoveArtwork = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
