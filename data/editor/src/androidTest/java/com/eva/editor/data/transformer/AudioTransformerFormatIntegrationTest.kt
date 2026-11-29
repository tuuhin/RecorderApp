package com.eva.editor.data.transformer

import android.content.Context
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import assertk.assertThat
import assertk.assertions.bytes
import assertk.assertions.exists
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isLessThan
import assertk.assertions.isNotEmpty
import assertk.assertions.isNotNull
import assertk.assertions.isSuccess
import com.eva.editor.domain.AudioTransformer
import com.eva.editor.domain.model.AudioClipConfig
import com.eva.editor.domain.model.AudioEditAction
import com.eva.recordings.domain.models.AudioFileModel
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.io.File
import java.time.LocalDateTime
import javax.inject.Inject
import kotlin.test.BeforeTest
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.datetime.toKotlinLocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
@HiltAndroidTest
internal class AudioTransformerFormatIntegrationTest(val audioAsset: AudioAssetWithMimeType) {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val temporaryFolder = TemporaryFolder()

    @Inject
    lateinit var transformer: AudioTransformer
    lateinit var context: Context

    @BeforeTest
    fun init() {
        context = ApplicationProvider.getApplicationContext()
        hiltRule.inject()
    }

    @Test
    fun given_audio_asset_when_cut_and_crop_then_exports_readable_edited_audio() =
        performCutAndCrop(audioAsset.assetName, audioAsset.mimeType, audioAsset.extension)


    private fun performCutAndCrop(assetName: String, mimeType: String, expectedExtension: String) = runBlocking {
        val source = copyAssetToTemporaryFile(assetName)

        val operations = listOf(
            Triple(AudioEditAction.CUT, AudioClipConfig(3.seconds, 5.seconds), 10L),
            Triple(AudioEditAction.CROP, AudioClipConfig(3.seconds, 7.seconds), 4L),
        )

        for ((action, clip, expectedDuration) in operations) {
            var output: File? = null
            try {
                val model = AudioFileModel(
                    id = 0L,
                    displayName = assetName,
                    size = source.length(),
                    duration = FIXTURE_DURATION,
                    lastModified = LocalDateTime.now().toKotlinLocalDateTime(),
                    fileUri = source.toUri().toString(),
                    mimeType = mimeType,
                )

                val fileOperation = withContext(Dispatchers.Main.immediate) {
                    transformer.transformAudio(model, listOf(clip to action))
                }
                assertThat(fileOperation).isSuccess()

                val exportedFile = fileOperation.getOrThrow()
                output = exportedFile

                assertThat(exportedFile).exists()
                assertThat(exportedFile).bytes().isNotEmpty()
                assertThat(exportedFile.extension).isEqualTo(expectedExtension)

                val (outDuration, mime) = extractDurationAndMime(exportedFile)

                assertThat(outDuration).isNotNull()
                assertThat(mime).isNotNull().isNotEmpty()
                assertThat(outDuration).isEqualTo(expectedDuration)

                // the edited output must be shorter than the source recording
                val editedDuration = checkNotNull(outDuration)
                assertThat(editedDuration).isLessThan(FIXTURE_DURATION.inWholeSeconds)

                // the output keeps the source's sample rate and channel count
                val (sourceRate, sourceChannels) = extractAudioFormat(source)
                val (outputRate, outputChannels) = extractAudioFormat(exportedFile)
                assertThat(outputRate).isGreaterThan(0)
                assertThat(outputChannels).isGreaterThan(0)
                assertThat(outputRate).isEqualTo(sourceRate)
                assertThat(outputChannels).isEqualTo(sourceChannels)

                if (expectedExtension == "wav") assertWaveHeader(exportedFile)

            } finally {
                withContext(NonCancellable) {
                    if (output?.exists() == true) output.delete()
                    withContext(Dispatchers.Main) {
                        transformer.cleanUp()
                    }
                }
            }
        }
    }

    private suspend fun copyAssetToTemporaryFile(assetName: String): File {
        return withContext(Dispatchers.IO) {
            val destination = temporaryFolder.newFile(assetName)
            context.assets.open(assetName).use { input ->
                destination.outputStream().use(input::copyTo)
            }
            destination
        }
    }

    private suspend fun extractDurationAndMime(file: File): Pair<Long?, String?> {
        return withContext(Dispatchers.Default) {
            val extractor = MediaMetadataRetriever()
            try {
                extractor.setDataSource(file.absolutePath)
                val seconds =
                    extractor.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong()?.div(1000) ?: 0
                val mime = extractor.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                seconds to mime
            } finally {
                extractor.release()
            }
        }
    }

    private suspend fun extractAudioFormat(file: File): Pair<Int, Int> =
        withContext(Dispatchers.Default) {
            val extractor = android.media.MediaExtractor()
            try {
                extractor.setDataSource(file.absolutePath)
                var format: android.media.MediaFormat? = null
                for (track in 0 until extractor.trackCount) {
                    currentCoroutineContext().ensureActive()
                    val trackFormat = extractor.getTrackFormat(track)
                    val audioformat = trackFormat.getString(MediaFormat.KEY_MIME)
                    if (audioformat?.startsWith("audio/") == true) {
                        format = trackFormat
                        break
                    }
                }
                val audioFormat = checkNotNull(format) { "No audio track in ${file.name}" }
                audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE) to
                    audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } finally {
                extractor.release()
            }
        }

    private suspend fun assertWaveHeader(file: File) = withContext(Dispatchers.IO) {
        val header = ByteArray(12)
        file.inputStream().use { input ->
            check(input.read(header) == header.size) { "WAV output is shorter than its RIFF header" }
        }
        assertThat(String(header, 0, 4, Charsets.US_ASCII)).isEqualTo("RIFF")
        assertThat(String(header, 8, 4, Charsets.US_ASCII)).isEqualTo("WAVE")
        assertThat(file.length()).isGreaterThan(44L)
    }

    companion object {

        @JvmStatic
        @Parameterized.Parameters(name = "{index}: {0}")
        fun data() = listOf(
            AudioAssetWithMimeType.AACAssetFile,
            AudioAssetWithMimeType.OggAssetFile,
            AudioAssetWithMimeType.WavAssetFile,
            AudioAssetWithMimeType.FlacAssetFile,
        )


        private val FIXTURE_DURATION = 12.seconds
    }
}
