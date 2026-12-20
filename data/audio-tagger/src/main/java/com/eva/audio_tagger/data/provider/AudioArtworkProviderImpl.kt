package com.eva.audio_tagger.data.provider

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.eva.audio_tagger.domain.exceptions.AudioArtworkException
import com.eva.audio_tagger.domain.models.AudioArtworkData
import com.eva.audio_tagger.domain.models.AudioFileTarget
import com.eva.audio_tagger.domain.provider.AudioArtworkProvider
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jaudiotagger.kt.AudioFormat
import org.jaudiotagger.kt.AudioTagger
import org.jaudiotagger.kt.io.FileDescriptorIo
import org.jaudiotagger.kt.tag.Artwork
import org.jaudiotagger.kt.tag.FieldKey
import org.jaudiotagger.kt.tag.PictureTypes
import org.jaudiotagger.kt.tag.Tag
import org.jaudiotagger.kt.tag.id3.Id3v1Tag
import org.jaudiotagger.kt.tag.id3.Id3v2Tag
import org.jaudiotagger.kt.tag.id3.Id3v2Version

internal class AudioArtworkProviderImpl(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AudioArtworkProvider {

    override suspend fun writeArtwork(
        target: AudioFileTarget,
        artwork: AudioArtworkData,
    ) = withContext(ioDispatcher) {
        val artWork = Artwork(
            data = artwork.data,
            mimeType = artwork.mimeType,
            pictureType = PictureTypes.DEFAULT_ID,
            width = artwork.width,
            height = artwork.height,
            colourDepth = 24,
        )
        updateArtwork(target) { tag -> tag.setArtwork(artWork) }
    }

    override suspend fun removeArtwork(target: AudioFileTarget): Result<Unit> = withContext(ioDispatcher) {
        updateArtwork(target) { tag -> tag.clearArtworks() }
    }

    override suspend fun readArtworkThumbnail(target: AudioFileTarget): Result<ByteArray?> = withContext(ioDispatcher) {
        try {
            val format = target.resolveArtworkFormatOrNull ?: return@withContext Result.success(null)
            val uri = target.fileUri.toUri()
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: return@withContext Result.success(null)
            val artworkData = pfd.use { descriptor ->
                FileDescriptorIo(descriptor.fileDescriptor).use { io ->
                    AudioTagger.read(io, format).tag.artworks.firstOrNull()?.data
                }
            }
            Result.success(artworkData?.let(::createArtworkThumbnail))
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Result.failure(AudioArtworkException.PermissionDenied(e))
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read artwork thumbnail", e)
            Result.failure(AudioArtworkException.UpdateFailed(e))
        }
    }

    private suspend fun updateArtwork(
        target: AudioFileTarget,
        updateTag: (Tag) -> Unit,
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            val format = target.resolveArtworkFormatOrNull ?: throw AudioArtworkException.UnsupportedFormat()
            val uri = target.fileUri.toUri()
            val descriptor = try {
                context.contentResolver.openFileDescriptor(uri, "rw")
            } catch (e: SecurityException) {
                throw AudioArtworkException.PermissionDenied(e)
            } ?: throw AudioArtworkException.UpdateFailed()

            descriptor.use { pfd ->
                FileDescriptorIo(pfd.fileDescriptor).use { io ->
                    val audioFile = AudioTagger.read(io, format)
                    val tag = audioFile.tag.ensureArtworkWritable(format)
                    updateTag(tag)
                    AudioTagger.write(io, tag, format)
                    io.flush()
                }
            }
            notifyMediaStoreChanged(uri)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AudioArtworkException) {
            Result.failure(e)
        } catch (e: SecurityException) {
            Result.failure(AudioArtworkException.PermissionDenied(e))
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update artwork", e)
            Result.failure(AudioArtworkException.UpdateFailed(e))
        }
    }


    private suspend fun notifyMediaStoreChanged(uri: Uri) {
        val dateModified = System.currentTimeMillis() / 1_000
        val contentValues = ContentValues().apply {
            put(MediaStore.Audio.AudioColumns.DATE_MODIFIED, dateModified)
        }

        withContext(ioDispatcher) {
            try {
                context.contentResolver.update(uri, contentValues, null, null)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Failed to notify MediaStore with date modified", e)
            }
        }
    }

    private fun Tag.ensureArtworkWritable(format: AudioFormat): Tag {
        if (format != AudioFormat.MP3 || this !is Id3v1Tag) return this
        val upgraded = Id3v2Tag(Id3v2Version.V23)
        FieldKey.entries.forEach { key ->
            all(key).forEach { value -> upgraded.add(key, value) }
        }
        return upgraded
    }

    private fun createArtworkThumbnail(data: ByteArray): ByteArray? {
        if (data.isEmpty()) return null

        // check the original bounds for the bitmap
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // sample a smaller bitmap options factory
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(width = bounds.outWidth, height = bounds.outHeight, THUMBNAIL_MAX_SIZE)
                .coerceAtLeast(1)
        }
        val decoded = BitmapFactory.decodeByteArray(data, 0, data.size, options) ?: return null
        val largestSide = max(decoded.width, decoded.height)
        val scaled = if (largestSide > THUMBNAIL_MAX_SIZE) {
            val ratio = THUMBNAIL_MAX_SIZE.toFloat() / largestSide
            val scaledWidth = max(1, (decoded.width * ratio).toInt())
            val scaledHeight = max(1, (decoded.height * ratio).toInt())
            // scale the bitmap to a scaled size and recycle it
            decoded.scale(scaledWidth, scaledHeight)
                .also { if (it !== decoded) decoded.recycle() }
        } else decoded

        try {
            val output = ByteArrayOutputStream()
            // compress the bitstream  recycle the bitmap
            val compressed = scaled.compress(Bitmap.CompressFormat.JPEG, THUMBNAIL_QUALITY, output)
            return if (compressed) output.toByteArray() else null
        } finally {
            // recycle the scaled bitmap
            scaled.recycle()
        }
    }

    private fun calculateSampleSize(width: Int, height: Int, targetSize: Int): Int {
        var sampleSize = 1
        var sampledWidth = width
        var sampledHeight = height
        while (sampledWidth / 2 >= targetSize && sampledHeight / 2 >= targetSize) {
            sampledWidth /= 2
            sampledHeight /= 2
            sampleSize *= 2
        }
        return sampleSize
    }

    private val AudioFileTarget.resolveArtworkFormatOrNull: AudioFormat?
        get() = when (mimeType) {
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> AudioFormat.MP4
            "audio/ogg", "application/ogg", "audio/opus" -> AudioFormat.OGG
            "audio/flac", "audio/x-flac" -> AudioFormat.FLAC
            "audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave" -> AudioFormat.WAV
            "audio/mpeg", "audio/mp3" -> AudioFormat.MP3
            "audio/aiff", "audio/x-aiff" -> AudioFormat.AIFF
            "audio/x-ms-wma", "audio/wma" -> AudioFormat.WMA
            else -> null
        }

    companion object {
        private const val TAG = "AUDIO_ARTWORK_PROVIDER"
        private const val THUMBNAIL_MAX_SIZE = 256
        private const val THUMBNAIL_QUALITY = 80
    }
}
