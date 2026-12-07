package com.eva.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.eva.database.DataBaseConstants

@Entity(
	tableName = DataBaseConstants.RECORDING_TRANSCRIPTION_BLOCKS_TABLE,
	foreignKeys = [
		ForeignKey(
			entity = RecordingTranscriptionEntity::class,
			childColumns = ["TRANSCRIPTION_ID"],
			parentColumns = ["TRANSCRIPTION_ID"],
			onUpdate = ForeignKey.CASCADE,
			onDelete = ForeignKey.CASCADE,
		),
	],
	indices = [Index("TRANSCRIPTION_ID"), ],
)
data class RecordingTranscriptionBlockEntity(

	@PrimaryKey(autoGenerate = true)
	@ColumnInfo(name = "BLOCK_ID")
	val blockId: Long? = null,

	@ColumnInfo(name = "TRANSCRIPTION_ID")
	val transcriptionId: Long,

	@ColumnInfo(name = "BLOCK_TEXT")
	val text: String,

	@ColumnInfo(name = "BLOCK_START_MS")
	val startMs: Long,

	@ColumnInfo(name = "BLOCK_END_MS")
	val endMs: Long,

	@ColumnInfo(name = "BLOCK_ORDER")
	val blockOrder: Int,
)
