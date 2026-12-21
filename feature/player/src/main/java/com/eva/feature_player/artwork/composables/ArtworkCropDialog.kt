package com.eva.feature_player.artwork.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_player.R
import com.eva.feature_player.artwork.ArtworkCropRect
import kotlin.math.max
import com.eva.designsystem.R as UiR

@Composable
internal fun ArtworkCropDialog(
    sourceUri: String,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (ArtworkCropRect) -> Unit,
    properties: DialogProperties = DialogProperties(),
) {
    BasicAlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = properties,
    ) {
        ArtworkCropDialogContent(
            sourceUri = sourceUri,
            isProcessing = isProcessing,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

private const val MAX_ZOOM = 4f

@Composable
private fun ArtworkCropDialogContent(
    sourceUri: String,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (ArtworkCropRect) -> Unit,
    shape: Shape = AlertDialogDefaults.shape,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
) {
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var sourceSize by remember(sourceUri) { mutableStateOf(IntSize.Zero) }
    var isLoading by remember(sourceUri) { mutableStateOf(true) }
    var error by remember(sourceUri) { mutableStateOf<Throwable?>(null) }
    var zoomState by remember { mutableFloatStateOf(1f) }
    var offsetState by remember { mutableStateOf(Offset.Zero) }
    val isSourceLoaded = sourceSize.width > 0 && sourceSize.height > 0
    val isConfirmEnabled =
        viewportSize.width > 0 && viewportSize.height > 0 && isSourceLoaded && !isProcessing

    val transformableState = rememberTransformableState { centroid, zoomChange, panChange, _ ->
        val vWidth = viewportSize.width
        val vHeight = viewportSize.height
        val srcWidth = sourceSize.width
        val srcHeight = sourceSize.height
        if (vWidth <= 0 || vHeight <= 0 || srcWidth <= 0 || srcHeight <= 0)
            return@rememberTransformableState

        // zoom
        val oldZoom = zoomState
        val newZoom = (oldZoom * zoomChange).coerceIn(1f, MAX_ZOOM)
        val zoomRatio = newZoom / oldZoom

        // translate
        val center = Offset(vWidth / 2f, vHeight / 2f)
        val centroidRelative = centroid - center
        val translatedOffset = offsetState + panChange
        val nextOffset = centroidRelative + (translatedOffset - centroidRelative) * zoomRatio

        // scaling
        val baseScale = max(vWidth.toFloat() / srcWidth, vHeight.toFloat() / srcHeight)
        val maxX = ((srcWidth * baseScale * newZoom - vWidth) / 2f)
            .coerceAtLeast(0f)
        val maxY = ((srcHeight * baseScale * newZoom - vHeight) / 2f)
            .coerceAtLeast(0f)

        zoomState = newZoom
        offsetState = Offset(
            x = nextOffset.x.coerceIn(-maxX, maxX),
            y = nextOffset.y.coerceIn(-maxY, maxY),
        )
    }

    Surface(
        shape = shape,
        tonalElevation = tonalElevation,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.audio_artwork_crop_title),
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.audio_artwork_crop_hint),
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(shape)
                    .background(Color.Black)
                    .onSizeChanged { viewportSize = it }
                    .transformable(
                        state = transformableState,
                        enabled = !isProcessing && isSourceLoaded,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = sourceUri,
                    contentDescription = stringResource(R.string.audio_artwork_crop_title),
                    contentScale = ContentScale.Crop,
                    onLoading = {
                        isLoading = true
                        error = null
                    },
                    onSuccess = { state ->
                        val width = state.result.image.width
                        val height = state.result.image.height
                        sourceSize = if (width > 0 && height > 0) {
                            IntSize(width, height)
                        } else {
                            IntSize.Zero
                        }
                        isLoading = false
                        error = null
                    },
                    onError = { state ->
                        sourceSize = IntSize.Zero
                        isLoading = false
                        error = state.result.throwable
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = zoomState
                            scaleY = zoomState
                            translationX = offsetState.x
                            translationY = offsetState.y
                        },
                )
                when {
                    isLoading -> CircularWavyProgressIndicator()
                    error != null -> Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        error?.message?.takeIf { it.isNotBlank() }?.let { message ->
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isProcessing,
                    shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, false),
                ) {
                    Text(
                        text = stringResource(UiR.string.action_cancel),
                        style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                    )
                }
                Button(
                    onClick = {
                        if (!isConfirmEnabled) return@Button
                        onConfirm(
                            calculateArtworkCropRect(
                                viewportSize = viewportSize,
                                sourceSize = sourceSize,
                                zoom = zoomState,
                                offset = offsetState,
                            ),
                        )
                    },
                    enabled = isConfirmEnabled,
                    shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight, true),
                ) {
                    if (isProcessing) {
                        CircularWavyProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(ButtonDefaults.IconSize),
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.audio_artwork_crop_apply),
                            style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraSmallContainerHeight),
                        )
                    }
                }
            }
        }
    }
}

internal fun calculateArtworkCropRect(
    viewportSize: IntSize,
    sourceSize: IntSize,
    zoom: Float,
    offset: Offset,
): ArtworkCropRect {
    if (viewportSize.width <= 0 || viewportSize.height <= 0 || sourceSize.width <= 0 || sourceSize.height <= 0)
        return ArtworkCropRect(0f, 0f, 0f, 0f)

    val baseScale = max(
        viewportSize.width.toFloat() / sourceSize.width,
        viewportSize.height.toFloat() / sourceSize.height,
    )
    val scale = baseScale * zoom.coerceAtLeast(1f)
    val cropWidth = viewportSize.width / scale
    val cropHeight = viewportSize.height / scale
    val left = sourceSize.width / 2f + (-viewportSize.width / 2f - offset.x) / scale
    val top = sourceSize.height / 2f + (-viewportSize.height / 2f - offset.y) / scale
    val clampedLeft = left.coerceIn(0f, (sourceSize.width - cropWidth).coerceAtLeast(0f))
    val clampedTop = top.coerceIn(0f, (sourceSize.height - cropHeight).coerceAtLeast(0f))
    return ArtworkCropRect(
        left = (clampedLeft / sourceSize.width).coerceIn(0f, 1f),
        top = (clampedTop / sourceSize.height).coerceIn(0f, 1f),
        right = ((clampedLeft + cropWidth) / sourceSize.width).coerceIn(0f, 1f),
        bottom = ((clampedTop + cropHeight) / sourceSize.height).coerceIn(0f, 1f),
    )
}

@OptIn(ExperimentalCoilApi::class)
@PreviewLightDark
@Composable
private fun ArtworkCropDialogPreview() = RecorderAppTheme {
    val previewHandler = AsyncImagePreviewHandler {
        ColorImage(color = Color(0xFF4F7CAC).toArgb(), width = 256, height = 256)
    }
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ArtworkCropDialogContent(
                sourceUri = "preview://artwork",
                isProcessing = false,
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}
