package com.eva.feature_player.artwork.manager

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
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.eva.audio_tagger.domain.models.AudioArtworkData
import com.eva.feature_player.artwork.ArtworkCropRect
import com.eva.feature_player.artwork.state.ArtworkThumbnail
import com.eva.feature_player.artwork.state.ProcessedArtwork
import com.eva.feature_player.artwork.toSourceBounds
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ArtworkImageProcessor(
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

    private fun decodeSource(uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val largestSide = max(width, height)
            if (largestSide > SOURCE_MAX_DIMENSION) {
                val ratio = SOURCE_MAX_DIMENSION.toFloat() / largestSide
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


    private fun Bitmap.compressToJpeg(quality: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val compressed = compress(Bitmap.CompressFormat.JPEG, quality, output)
        check(compressed) { "Unable to encode artwork image" }
        return output.toByteArray()
    }

    private companion object {
        private const val SOURCE_MAX_DIMENSION = 1024
        private const val ARTWORK_SIZE = 512
        private const val THUMBNAIL_SIZE = 192
        private const val ARTWORK_QUALITY = 88
        private const val THUMBNAIL_QUALITY = 80
        private const val ARTWORK_MIME_TYPE = "image/jpeg"
    }
}
