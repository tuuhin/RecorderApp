package com.eva.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import com.eva.database.DataBaseConstants
import com.eva.database.entity.RecordingTranscriptionBlockEntity
import com.eva.database.entity.RecordingTranscriptionEntity
import com.eva.database.entity.relations.TranscriptionWithBlocks
import kotlinx.coroutines.flow.Flow
import org.jetbrains.annotations.VisibleForTesting

@Dao
interface RecordingsTranscriptionDao {

	@Insert
	suspend fun insertTranscription(transcription: RecordingTranscriptionEntity): Long

	@Insert
	suspend fun insertBlocks(blocks: Collection<RecordingTranscriptionBlockEntity>)

	@Transaction
	suspend fun replaceTranscription(
		transcription: RecordingTranscriptionEntity,
		blocks: List<RecordingTranscriptionBlockEntity>,
	): Long {
		deleteTranscriptionByRecordingId(transcription.recordingId)
		val transcriptionId = insertTranscription(transcription.copy(transcriptionId = null))
		insertBlocks(
			blocks.mapIndexed { index, block ->
				block.copy(blockId = null, transcriptionId = transcriptionId, blockOrder = index)
			},
		)
		return transcriptionId
	}

	@Transaction
	@Query("SELECT * FROM ${DataBaseConstants.RECORDING_TRANSCRIPTION_TABLE} WHERE RECORDING_ID = :recordingId")
	fun getTranscriptionWithBlocksAsFlow(recordingId: Long): Flow<TranscriptionWithBlocks?>

	@Transaction
	@Query("SELECT * FROM ${DataBaseConstants.RECORDING_TRANSCRIPTION_TABLE} WHERE RECORDING_ID = :recordingId")
	suspend fun getTranscriptionWithBlocks(recordingId: Long): TranscriptionWithBlocks?

	@Query("DELETE FROM ${DataBaseConstants.RECORDING_TRANSCRIPTION_TABLE} WHERE RECORDING_ID = :recordingId")
	suspend fun deleteTranscriptionByRecordingId(recordingId: Long)

	@VisibleForTesting
	@Query("DELETE FROM ${DataBaseConstants.RECORDING_TRANSCRIPTION_TABLE}")
	suspend fun clearAllTranscriptions()
}
