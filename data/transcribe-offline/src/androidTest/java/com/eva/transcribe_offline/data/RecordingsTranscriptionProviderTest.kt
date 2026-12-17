package com.eva.transcribe_offline.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isTrue
import com.eva.database.dao.RecordingsMetadataDao
import com.eva.database.dao.RecordingsTranscriptionDao
import com.eva.database.entity.RecordingTranscriptionBlockEntity
import com.eva.database.entity.RecordingTranscriptionEntity
import com.eva.database.entity.RecordingsMetaDataEntity
import com.eva.database.entity.enums.TranscriptionSource
import com.eva.database.entity.enums.TranscriptionStatus
import com.eva.foundation.result.Resource
import com.eva.transcribe_offline.domain.exceptions.TranscriptionNotFoundException
import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionModel
import com.eva.transcribe_offline.domain.provider.RecordingsTranscriptionProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RecordingsTranscriptionProviderTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var provider: RecordingsTranscriptionProvider

    @Inject
    lateinit var transcriptionDao: RecordingsTranscriptionDao

    @Inject
    lateinit var metadataDao: RecordingsMetadataDao

    @BeforeTest
    fun setUp() = runBlocking {
        hiltRule.inject()
        clearData()
    }

    @AfterTest
    fun tearDown() = runBlocking {
        clearData()
    }

    @Test
    fun saveTranscription_persists_transcription_and_metadata() = runTest {
        val result = provider.saveTranscription(
            recordingId = RECORDING_ID,
            modelId = MODEL_ID,
            modelLocale = LOCALE,
            isRealtime = false,
            blocks = blocks,
        )

        assertThat(result.isSuccess).isTrue()
        val saved = result.getOrThrow()

        assertThat(saved.recordingId).isEqualTo(RECORDING_ID)
        assertThat(saved.modelId).isEqualTo(MODEL_ID)
        assertThat(saved.modelLocale).isEqualTo(LOCALE)
        assertThat(saved.isGenerated).isEqualTo(true)
        assertThat(saved.isEmpty).isEqualTo(false)
        assertThat(saved.blocks.map(TranscriptionBlockModel::text))
            .containsExactly("HELLO", "WORLD")

        assertThat(metadataDao.getRecordingMetaDataFromId(RECORDING_ID)).isNotNull()
    }

    @Test
    fun saveTranscription_without_blocks_is_marked_empty() = runTest {
        val result = provider.saveTranscription(
            recordingId = RECORDING_ID,
            modelId = MODEL_ID,
            modelLocale = LOCALE,
            isRealtime = false,
            blocks = emptyList(),
        )

        assertThat(result.isSuccess).isTrue()
        val saved = result.getOrThrow()

        assertThat(saved.isEmpty).isEqualTo(true)
        assertThat(saved.blocks).hasSize(0)
    }

    @Test
    fun saveTranscription_twice_replaces_previous_entry() = runTest {
        provider.saveTranscription(
            recordingId = RECORDING_ID,
            modelId = MODEL_ID,
            modelLocale = LOCALE,
            isRealtime = false,
            blocks = blocks,
        )

        val second = provider.saveTranscription(
            recordingId = RECORDING_ID,
            modelId = REPLACED_MODEL_ID,
            modelLocale = LOCALE,
            isRealtime = true,
            blocks = blocks.take(1),
        )

        assertThat(second.isSuccess).isTrue()

        val stored = provider.readTranscriptionForRecording(RECORDING_ID).getOrThrow()
        assertThat(stored.modelId).isEqualTo(REPLACED_MODEL_ID)
        assertThat(stored.isGenerated).isEqualTo(false)
        assertThat(stored.blocks).hasSize(1)
    }

    @Test
    fun transcriptionForRecording_emits_success_when_transcription_exists() = runTest {
        provider.saveTranscription(
            recordingId = RECORDING_ID,
            modelId = MODEL_ID,
            modelLocale = LOCALE,
            isRealtime = false,
            blocks = blocks,
        )

        provider.transcriptionForRecording(RECORDING_ID).test {
            assertThat(awaitItem()).isEqualTo(Resource.Loading)

            val stored = awaitItem().dataOrFail()
            assertThat(stored.recordingId).isEqualTo(RECORDING_ID)
            assertThat(stored.isGenerated).isEqualTo(true)
            assertThat(stored.blocks.map(TranscriptionBlockModel::text))
                .containsExactly("HELLO", "WORLD")

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun transcriptionForRecording_emits_error_when_absent() = runTest {
        provider.transcriptionForRecording(RECORDING_ID).test {
            assertThat(awaitItem()).isEqualTo(Resource.Loading)

            val item = awaitItem()

            assertThat(item).isInstanceOf(Resource.Error::class)
            val error = item.errorOrFail()
            assertThat(error).isInstanceOf(TranscriptionNotFoundException::class)
            assertThat((error as TranscriptionNotFoundException).recordingId)
                .isEqualTo(RECORDING_ID)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun transcriptionForRecording_sorts_blocks_by_order() = runTest {
        metadataDao.updateOrInsertRecordingMetadata(RecordingsMetaDataEntity(RECORDING_ID))

        val transcriptionId = transcriptionDao.insertTranscription(
            RecordingTranscriptionEntity(
                recordingId = RECORDING_ID,
                modelId = MODEL_ID,
                modelLocale = LOCALE,
                source = TranscriptionSource.GENERATED,
                status = TranscriptionStatus.COMPLETED,
                createdAt = createdAt,
            ),
        )
        transcriptionDao.insertBlocks(
            listOf(
                block(text = "SECOND", startMs = 500L, endMs = 1_000L, order = 1, id = transcriptionId),
                block(text = "FIRST", startMs = 0L, endMs = 500L, order = 0, id = transcriptionId),
            ),
        )

        provider.transcriptionForRecording(RECORDING_ID).test {
            assertThat(awaitItem()).isEqualTo(Resource.Loading)

            val stored = awaitItem().dataOrFail()

            assertThat(stored.blocks.map(TranscriptionBlockModel::text))
                .containsExactly("FIRST", "SECOND")
            assertThat(stored.blocks.map { it.start })
                .containsExactly(0.milliseconds, 500.milliseconds)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun readTranscriptionForRecording_fails_when_absent() = runTest {
        val result = provider.readTranscriptionForRecording(RECORDING_ID)

        assertThat(result.isFailure).isTrue()
        assertThat((result.exceptionOrNull() as? TranscriptionNotFoundException)?.recordingId)
            .isEqualTo(RECORDING_ID)
    }

    @Test
    fun readTranscriptionForRecording_returns_stored_transcription() = runTest {
        provider.saveTranscription(
            recordingId = RECORDING_ID,
            modelId = MODEL_ID,
            modelLocale = LOCALE,
            blocks = blocks,
        )

        val stored = provider.readTranscriptionForRecording(RECORDING_ID).getOrThrow()

        assertThat(stored.recordingId).isEqualTo(RECORDING_ID)
        assertThat(stored.blocks.map(TranscriptionBlockModel::text))
            .containsExactly("HELLO", "WORLD")
    }

    @Test
    fun deleteTranscription_removes_stored_transcription() = runTest {
        provider.saveTranscription(
            recordingId = RECORDING_ID,
            modelId = MODEL_ID,
            modelLocale = LOCALE,
            blocks = blocks,
        )

        val result = provider.deleteTranscription(RECORDING_ID)

        assertThat(result.isSuccess).isTrue()
        assertThat(provider.readTranscriptionForRecording(RECORDING_ID).isFailure).isTrue()

        provider.transcriptionForRecording(RECORDING_ID).test {
            assertThat(awaitItem()).isEqualTo(Resource.Loading)

            val item = awaitItem()

            assertThat(item).isInstanceOf(Resource.Error::class)
            assertThat(item.errorOrFail()).isInstanceOf(TranscriptionNotFoundException::class)

            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun Resource<TranscriptionModel, Exception>.dataOrFail(): TranscriptionModel {
        return when (this) {
            is Resource.Success -> data
            is Resource.Error -> error("Expected a transcription but the provider emitted $error")
            Resource.Loading -> error("Expected a transcription but the provider emitted loading")
        }
    }

    private fun Resource<TranscriptionModel, Exception>.errorOrFail(): Exception {
        return when (this) {
            is Resource.Error -> error
            is Resource.Success -> error("Expected an error but the provider emitted ${data.recordingId}")
            Resource.Loading -> error("Expected an error but the provider emitted loading")
        }
    }

    private suspend fun clearData() {
        transcriptionDao.clearAllTranscriptions()
        metadataDao.deleteRecordingsMetaDataBulk(metadataDao.getAllRecordingsMetaDataAsList())
    }

    private fun block(
        text: String,
        startMs: Long,
        endMs: Long,
        order: Int,
        id: Long,
    ) = RecordingTranscriptionBlockEntity(
        transcriptionId = id,
        text = text,
        startMs = startMs,
        endMs = endMs,
        blockOrder = order,
    )

    private val blocks = listOf(
        TranscriptionBlockModel(text = "HELLO", start = 0.milliseconds, end = 500.milliseconds),
        TranscriptionBlockModel(text = "WORLD", start = 500.milliseconds, end = 1_000.milliseconds),
    )

    private val createdAt = LocalDateTime(
        year = 2024,
        month = Month.JANUARY,
        day = 15,
        hour = 10,
        minute = 30,
    )

    private companion object {
        private const val RECORDING_ID = 1L
        private const val MODEL_ID = "model-id"
        private const val REPLACED_MODEL_ID = "model-id-2"
        private const val LOCALE = "en-US"
    }
}
