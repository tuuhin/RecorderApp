package com.eva.database.entity.relations

import androidx.room3.Embedded
import androidx.room3.Relation
import com.eva.database.entity.RecordingTranscriptionBlockEntity
import com.eva.database.entity.RecordingTranscriptionEntity

data class TranscriptionWithBlocks(
	@Embedded
	val transcription: RecordingTranscriptionEntity,
	@Relation(
		parentColumns = ["TRANSCRIPTION_ID"],
		entityColumns = ["TRANSCRIPTION_ID"],
	)
	val blocks: List<RecordingTranscriptionBlockEntity>,
)
