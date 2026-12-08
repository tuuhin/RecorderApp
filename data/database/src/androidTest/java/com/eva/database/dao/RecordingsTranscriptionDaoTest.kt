package com.eva.database.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.eva.database.entity.RecordingTranscriptionBlockEntity
import com.eva.database.entity.RecordingTranscriptionEntity
import com.eva.database.entity.RecordingsMetaDataEntity
import com.eva.database.entity.enums.TranscriptionSource
import com.eva.database.entity.enums.TranscriptionStatus
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject
import kotlin.test.assertFails

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class RecordingsTranscriptionDaoTest {

	@Inject
	lateinit var dao: RecordingsTranscriptionDao

	@Inject
	lateinit var metadataDao: RecordingsMetadataDao

	@get:Rule
	val hiltRule = HiltAndroidRule(this)

	private val createdAt = LocalDateTime(
		year = 2024,
		month = Month.JANUARY,
		day = 15,
		hour = 10,
		minute = 30,
	)

	private fun transcription(
		recordingId: Long,
		modelId: String = "model-id",
	) = RecordingTranscriptionEntity(
		recordingId = recordingId,
		modelId = modelId,
		modelLocale = "en-US",
		source = TranscriptionSource.GENERATED,
		status = TranscriptionStatus.COMPLETED,
		createdAt = createdAt,
	)

	private fun block(
		text: String,
		startMs: Long = 0L,
		endMs: Long = 1000L,
	) = RecordingTranscriptionBlockEntity(
		transcriptionId = 0L,
		text = text,
		startMs = startMs,
		endMs = endMs,
		blockOrder = 0,
	)

	@Before
	fun setUp() = runBlocking {
		hiltRule.inject()
		dao.clearAllTranscriptions()
		metadataDao.deleteRecordingsMetaDataBulk(metadataDao.getAllRecordingsMetaDataAsList())
	}

	private suspend fun addRecording(id: Long) {
		metadataDao.updateOrInsertRecordingMetadata(RecordingsMetaDataEntity(recordingId = id))
	}

	@Test
	fun replaceTranscription_inserts_parent_and_ordered_blocks() = runTest {
		addRecording(1)

		val id = dao.replaceTranscription(
			transcription(recordingId = 1),
			listOf(block("FIRST"), block("SECOND"), block("THIRD")),
		)

		assertThat(id).isGreaterThan(0L)

		val result = dao.getTranscriptionWithBlocks(1)
		assertThat(result).isNotNull()
		assertThat(result?.transcription?.transcriptionId).isEqualTo(id)
		assertThat(result?.blocks?.map { it.text }).isEqualTo(listOf("FIRST", "SECOND", "THIRD"))
		assertThat(result?.blocks?.map { it.blockOrder }).isEqualTo(listOf(0, 1, 2))
	}

	@Test
	fun replaceTranscription_replaces_existing_entry_for_same_recording() = runTest {
		addRecording(1)

		dao.replaceTranscription(transcription(recordingId = 1), listOf(block("OLD")))
		val newId = dao.replaceTranscription(
			transcription(recordingId = 1, modelId = "new-model"),
			listOf(block("NEW"), block("NEWER")),
		)

		val result = dao.getTranscriptionWithBlocks(1)
		assertThat(result?.transcription?.transcriptionId).isEqualTo(newId)
		assertThat(result?.transcription?.modelId).isEqualTo("new-model")
		assertThat(result?.blocks?.size).isEqualTo(2)
		assertThat(result?.blocks?.map { it.text }).isEqualTo(listOf("NEW", "NEWER"))
	}

	@Test
	fun replaceTranscription_keeps_one_entry_per_recording() = runTest {
		addRecording(1)
		addRecording(2)

		dao.replaceTranscription(transcription(recordingId = 1), listOf(block("FIRST")))
		dao.replaceTranscription(transcription(recordingId = 1), listOf(block("SECOND")))
		dao.replaceTranscription(transcription(recordingId = 2), listOf(block("THIRD")))

		assertThat(dao.getTranscriptionWithBlocks(1)?.blocks?.map { it.text })
			.isEqualTo(listOf("SECOND"))
		assertThat(dao.getTranscriptionWithBlocks(2)?.blocks?.map { it.text })
			.isEqualTo(listOf("THIRD"))
	}

	@Test
	fun insertTranscription_twice_for_same_recording_fails_on_unique_index() = runTest {
		addRecording(1)

		dao.insertTranscription(transcription(recordingId = 1))

		assertFails {
			dao.insertTranscription(transcription(recordingId = 1))
		}
	}

	@Test
	fun getTranscriptionWithBlocksAsFlow_emits_stored_transcription() = runTest {
		addRecording(1)

		dao.replaceTranscription(transcription(recordingId = 1), listOf(block("FIRST")))

		val emitted = dao.getTranscriptionWithBlocksAsFlow(1).first()

		assertThat(emitted?.transcription?.recordingId).isEqualTo(1L)
		assertThat(emitted?.blocks?.map { it.text }).isEqualTo(listOf("FIRST"))
	}

	@Test
	fun getTranscriptionWithBlocksAsFlow_emits_null_for_unknown_recording() = runTest {
		val emitted = dao.getTranscriptionWithBlocksAsFlow(999).first()

		assertThat(emitted).isNull()
	}

	@Test
	fun deleteTranscriptionByRecordingId_removes_only_that_recording() = runTest {
		addRecording(1)
		addRecording(2)
		dao.replaceTranscription(transcription(recordingId = 1), listOf(block("FIRST")))
		dao.replaceTranscription(transcription(recordingId = 2), listOf(block("SECOND")))

		dao.deleteTranscriptionByRecordingId(1)

		assertThat(dao.getTranscriptionWithBlocks(1)).isNull()
		assertThat(dao.getTranscriptionWithBlocks(2)?.blocks?.map { it.text })
			.isEqualTo(listOf("SECOND"))
	}

	@Test
	fun deleting_recording_metadata_cascades_transcription() = runTest {
		addRecording(1)
		addRecording(2)
		dao.replaceTranscription(transcription(recordingId = 1), listOf(block("FIRST")))
		dao.replaceTranscription(transcription(recordingId = 2), listOf(block("SECOND")))

		metadataDao.deleteRecordingMetaDataFromIds(listOf(1))

		assertThat(dao.getTranscriptionWithBlocks(1)).isNull()
		assertThat(dao.getTranscriptionWithBlocks(2)?.blocks?.size).isEqualTo(1)
	}

	@Test
	fun clearAllTranscriptions_empties_table() = runTest {
		addRecording(1)
		dao.replaceTranscription(transcription(recordingId = 1), listOf(block("FIRST")))

		dao.clearAllTranscriptions()

		assertThat(dao.getTranscriptionWithBlocks(1)).isNull()
	}
}
