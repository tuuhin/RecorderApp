package com.eva.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.eva.database.DataBaseConstants
import com.eva.database.entity.enums.TranscriptionSource
import com.eva.database.entity.enums.TranscriptionStatus
import kotlinx.datetime.LocalDateTime

@Entity(
	tableName = DataBaseConstants.RECORDING_TRANSCRIPTION_TABLE,
	foreignKeys = [
		ForeignKey(
			entity = RecordingsMetaDataEntity::class,
			childColumns = ["RECORDING_ID"],
			parentColumns = ["RECORDING_ID"],
			onUpdate = ForeignKey.CASCADE,
			onDelete = ForeignKey.CASCADE,
		),
	],
	indices = [Index(value = ["RECORDING_ID"], unique = true), ],
)
data class RecordingTranscriptionEntity(

    @PrimaryKey(autoGenerate = true)
	@ColumnInfo(name = "TRANSCRIPTION_ID")
	val transcriptionId: Long? = null,

    @ColumnInfo(name = "RECORDING_ID")
	val recordingId: Long,

    @ColumnInfo(name = "MODEL_ID")
	val modelId: String,

    @ColumnInfo(name = "MODEL_LOCALE")
	val modelLocale: String,

    @ColumnInfo(name = "TRANSCRIPTION_SOURCE")
	val source: TranscriptionSource,

    @ColumnInfo(name = "TRANSCRIPTION_STATUS")
	val status: TranscriptionStatus,

    @ColumnInfo(name = "CREATED_AT")
	val createdAt: LocalDateTime,
)
