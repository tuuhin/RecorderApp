package com.eva.feature_artwork_editor.composables

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Precision
import com.eva.designsystem.theme.RecorderAppTheme
import com.eva.feature_artwork_editor.R
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_INITIAL_IMAGE_FIT
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_MAX_PHOTO_SCALE
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_MIN_PHOTO_SCALE
import com.eva.feature_artwork_editor.state.ArtWorkCollageItem
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private const val PREVIEW_IMAGE_MAX_DIMENSION = 512

@Composable
internal fun ArtWorkCanvas(
    photos: ImmutableList<ArtWorkCollageItem>,
    selectedPhotoIndex: Int,
    onSelectPhoto: (Int) -> Unit,
    onTransformPhoto: (Int, ArtWorkCollageItem) -> Unit,
    onAddPhoto: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selectedItemStrokeColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentPadding: PaddingValues = PaddingValues.Zero,
    shape: Shape = MaterialTheme.shapes.medium,
) {
    val context = LocalContext.current
    val currentOnAddPhoto by rememberUpdatedState(onAddPhoto)
    var imageAspectRatios by remember { mutableStateOf(emptyMap<Long, Float>()) }

    BoxWithConstraints(
        modifier = modifier
            .padding(contentPadding)
            .aspectRatio(1f)
            .clip(shape)
            .pointerInput(photos, enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { tap ->
                    if (photos.isEmpty()) {
                        currentOnAddPhoto()
                        return@detectTapGestures
                    }
                    val tapX = tap.x / size.width
                    val tapY = tap.y / size.height
                    val tappedIndex = photos.indices.lastOrNull { index ->
                        val photo = photos[index]
                        val (imageWidth, imageHeight) = photoSizeFractions(
                            photo = photo,
                            aspectRatio = imageAspectRatios[photo.id] ?: 1f,
                        )
                        tapX in (photo.centerX - imageWidth / 2f)..(photo.centerX + imageWidth / 2f) &&
                            tapY in (photo.centerY - imageHeight / 2f)..(photo.centerY + imageHeight / 2f)
                    } ?: -1
                    onSelectPhoto(tappedIndex)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val canvasWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val canvasHeightPx = with(LocalDensity.current) { maxHeight.toPx() }
        val transformState = rememberTransformableState { _, zoomChange, panChange, _ ->
            val photo = photos.getOrNull(selectedPhotoIndex) ?: return@rememberTransformableState
            if (canvasWidthPx <= 0f || canvasHeightPx <= 0f) return@rememberTransformableState
            onTransformPhoto(
                selectedPhotoIndex,
                photo.copy(
                    scale = (photo.scale * zoomChange).coerceIn(
                        ARTWORK_COLLAGE_MIN_PHOTO_SCALE,
                        ARTWORK_COLLAGE_MAX_PHOTO_SCALE,
                    ),
                    centerX = (photo.centerX + panChange.x / canvasWidthPx).coerceIn(0f, 1f),
                    centerY = (photo.centerY + panChange.y / canvasHeightPx).coerceIn(0f, 1f),
                ),
            )
        }

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(color = backgroundColor)
                },
        )

        if (photos.isEmpty()) {
            Text(
                text = stringResource(R.string.artwork_collage_empty_canvas),
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        photos.forEach { photo ->
            val imageRequest = remember(photo.uri, context) {
                ImageRequest.Builder(context)
                    .data(photo.uri)
                    .size(PREVIEW_IMAGE_MAX_DIMENSION, PREVIEW_IMAGE_MAX_DIMENSION)
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .precision(Precision.INEXACT)
                    .build()
            }
            key(photo.id) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    onSuccess = { state ->
                        val image = state.result.image
                        if (image.width > 0 && image.height > 0) {
                            val aspectRatio = image.width.toFloat() / image.height
                            if (imageAspectRatios[photo.id] != aspectRatio) {
                                imageAspectRatios = imageAspectRatios + (photo.id to aspectRatio)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val imageScale = ARTWORK_COLLAGE_INITIAL_IMAGE_FIT * photo.scale
                            scaleX = imageScale
                            scaleY = imageScale
                            translationX = (photo.centerX - 0.5f) * size.width
                            translationY = (photo.centerY - 0.5f) * size.height
                        },
                )
            }
        }

        if (selectedPhotoIndex in photos.indices) {
            val selectedPhoto = photos[selectedPhotoIndex]
            val selectedAspectRatio = imageAspectRatios[selectedPhoto.id] ?: 1f
            Canvas(modifier = Modifier.fillMaxSize()) {
                val (widthFraction, heightFraction) = photoSizeFractions(
                    photo = selectedPhoto,
                    aspectRatio = selectedAspectRatio,
                )
                val width = size.width * widthFraction
                val height = size.height * heightFraction
                drawRect(
                    color = selectedItemStrokeColor,
                    topLeft = Offset(
                        x = size.width * selectedPhoto.centerX - width / 2f,
                        y = size.height * selectedPhoto.centerY - height / 2f,
                    ),
                    size = Size(width, height),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .transformable(state = transformState, enabled = enabled),
        )
    }
}

private fun photoSizeFractions(photo: ArtWorkCollageItem, aspectRatio: Float): Pair<Float, Float> {
    val fit = ARTWORK_COLLAGE_INITIAL_IMAGE_FIT * photo.scale
    return if (aspectRatio >= 1f) {
        fit to fit / aspectRatio
    } else {
        fit * aspectRatio to fit
    }
}

@OptIn(ExperimentalCoilApi::class)
@PreviewLightDark
@Composable
private fun ArtworkCanvasPreview() = RecorderAppTheme {
    val previewHandler = AsyncImagePreviewHandler {
        ColorImage(color = Color.Blue.toArgb(), width = 256, height = 256)
    }
    CompositionLocalProvider(LocalAsyncImagePreviewHandler provides previewHandler) {
        Surface {
            ArtWorkCanvas(
                photos = persistentListOf(
                    ArtWorkCollageItem(
                        id = 1L,
                        uri = "preview://first",
                        scale = 1.1f,
                        centerX = 0.42f,
                        centerY = 0.46f,
                    ),
                    ArtWorkCollageItem(
                        id = 2L,
                        uri = "preview://second",
                        scale = 0.85f,
                        centerX = 0.6f,
                        centerY = 0.56f,
                    ),
                ),
                selectedPhotoIndex = 1,
                onSelectPhoto = {},
                onTransformPhoto = { _, _ -> },
                onAddPhoto = {},
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = Color.Gray,
            )
        }
    }
}
