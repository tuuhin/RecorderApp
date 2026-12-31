package com.eva.feature_artwork_editor.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.eva.audio_tagger.domain.models.AudioArtworkData
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_INITIAL_IMAGE_FIT
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_MAX_PHOTOS
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_MAX_PHOTO_SCALE
import com.eva.feature_artwork_editor.state.ARTWORK_COLLAGE_MIN_PHOTO_SCALE
import com.eva.feature_artwork_editor.state.ArtworkCollageConfig
import com.eva.feature_artwork_editor.state.ArtworkCropRect
import com.eva.feature_artwork_editor.state.ArtworkThumbnail
import com.eva.feature_artwork_editor.state.ProcessedArtwork
import com.eva.feature_artwork_editor.state.toSourceBounds
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ArtworkImageProcessor(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun process(uri: Uri, cropRect: ArtworkCropRect): Result<ProcessedArtwork> = withContext(dispatcher) {
        try {
            val source = decodeSource(uri)
            try {
                Result.success(cropArtwork(source, cropRect))
            } finally {
                source.recycle()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun processCollage(config: ArtworkCollageConfig): Result<ProcessedArtwork> = withContext(dispatcher) {
        try {
            require(config.photos.size in 1..ARTWORK_COLLAGE_MAX_PHOTOS)
            Result.success(renderCollage(config))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun decodeThumbnail(bytes: ByteArray): Result<ArtworkThumbnail> = withContext(dispatcher) {
        try {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: error("Unable to decode artwork thumbnail")
            Result.success(ArtworkThumbnail(bitmap = bitmap.asImageBitmap(), bytes = bytes))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeSource(
        uri: Uri,
        maxDimension: Int = SOURCE_MAX_DIMENSION,
    ): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val largestSide = max(width, height)
            if (largestSide > maxDimension) {
                val ratio = maxDimension.toFloat() / largestSide
                decoder.setTargetSize(
                    max(1, (width * ratio).roundToInt()),
                    max(1, (height * ratio).roundToInt()),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }

    private fun cropArtwork(
        source: Bitmap,
        cropRect: ArtworkCropRect,
        artworkSize: Int = ARTWORK_SIZE,
        thumbnailSize: Int = THUMBNAIL_SIZE,
    ): ProcessedArtwork {
        val bounds = cropRect.toSourceBounds(source.width, source.height)
        val sourceRect = Rect(bounds.left, bounds.top, bounds.right, bounds.bottom)
        val artworkBitmap = createBitmap(artworkSize, artworkSize)
        var thumbnailBitmap: Bitmap? = null
        try {
            val canvas = Canvas(artworkBitmap)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            canvas.drawBitmap(
                source,
                sourceRect,
                RectF(0f, 0f, artworkSize.toFloat(), artworkSize.toFloat()),
                paint,
            )

            val artworkBytes = artworkBitmap.compressToJpeg(ARTWORK_QUALITY)
            val scaledThumbnail = artworkBitmap.scale(thumbnailSize, thumbnailSize)
            thumbnailBitmap = scaledThumbnail
            val thumbnailBytes = scaledThumbnail.compressToJpeg(THUMBNAIL_QUALITY)

            return ProcessedArtwork(
                artwork = AudioArtworkData(
                    data = artworkBytes,
                    mimeType = ARTWORK_MIME_TYPE,
                    width = artworkSize,
                    height = artworkSize,
                ),
                thumbnail = ArtworkThumbnail(
                    bitmap = scaledThumbnail.asImageBitmap(),
                    bytes = thumbnailBytes,
                ),
            )
        } catch (e: Exception) {
            thumbnailBitmap?.recycle()
            throw e
        } finally {
            artworkBitmap.recycle()
        }
    }

    private fun renderCollage(config: ArtworkCollageConfig): ProcessedArtwork {
        val artworkBitmap = createBitmap(ARTWORK_SIZE, ARTWORK_SIZE)
        var thumbnailBitmap: Bitmap? = null
        try {
            val canvas = Canvas(artworkBitmap)
            canvas.drawColor(config.background.toArgb())
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

            config.photos.forEach { photo ->
                val source = decodeSource(
                    uri = photo.uri.toUri(),
                    maxDimension = COLLAGE_SOURCE_MAX_DIMENSION,
                )
                try {
                    val imageScale = ARTWORK_COLLAGE_INITIAL_IMAGE_FIT * ARTWORK_SIZE /
                        max(source.width, source.height).toFloat() *
                        photo.scale.coerceIn(ARTWORK_COLLAGE_MIN_PHOTO_SCALE, ARTWORK_COLLAGE_MAX_PHOTO_SCALE)
                    val drawWidth = source.width * imageScale
                    val drawHeight = source.height * imageScale
                    val centerX = photo.centerX.coerceIn(0f, 1f) * ARTWORK_SIZE
                    val centerY = photo.centerY.coerceIn(0f, 1f) * ARTWORK_SIZE
                    canvas.drawBitmap(
                        source,
                        null,
                        RectF(
                            centerX - drawWidth / 2f,
                            centerY - drawHeight / 2f,
                            centerX + drawWidth / 2f,
                            centerY + drawHeight / 2f,
                        ),
                        paint,
                    )
                } finally {
                    source.recycle()
                }
            }

            val artworkBytes = artworkBitmap.compressToJpeg(ARTWORK_QUALITY)
            val scaledThumbnail = artworkBitmap.scale(THUMBNAIL_SIZE, THUMBNAIL_SIZE)
            thumbnailBitmap = scaledThumbnail
            return ProcessedArtwork(
                artwork = AudioArtworkData(
                    data = artworkBytes,
                    mimeType = ARTWORK_MIME_TYPE,
                    width = ARTWORK_SIZE,
                    height = ARTWORK_SIZE,
                ),
                thumbnail = ArtworkThumbnail(
                    bitmap = scaledThumbnail.asImageBitmap(),
                    bytes = scaledThumbnail.compressToJpeg(THUMBNAIL_QUALITY),
                ),
            )
        } catch (e: Exception) {
            thumbnailBitmap?.recycle()
            throw e
        } finally {
            artworkBitmap.recycle()
        }
    }

    private fun Bitmap.compressToJpeg(quality: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val compressed = compress(Bitmap.CompressFormat.JPEG, quality, output)
        check(compressed) { "Unable to encode artwork image" }
        return output.toByteArray()
    }

    private companion object {
        private const val SOURCE_MAX_DIMENSION = 1024
        private const val COLLAGE_SOURCE_MAX_DIMENSION = 512
        private const val ARTWORK_SIZE = 512
        private const val THUMBNAIL_SIZE = 192
        private const val ARTWORK_QUALITY = 88
        private const val THUMBNAIL_QUALITY = 80
        private const val ARTWORK_MIME_TYPE = "image/jpeg"
    }
}
