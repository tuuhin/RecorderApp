package com.eva.database.convertors

import androidx.room3.ColumnTypeConverter
import androidx.room3.ProvidedColumnTypeConverter
import com.eva.database.entity.enums.TranscriptionSource
import com.eva.database.entity.enums.TranscriptionStatus

@ProvidedColumnTypeConverter
class TranscriptionSourceAndStatusConvertors {

    @ColumnTypeConverter
    fun fromTranscriptionSource(source: Int): TranscriptionSource {
        return TranscriptionSource.entries.find { it.mode == source }
            ?: TranscriptionSource.GENERATED
    }

    @ColumnTypeConverter
    fun toTranscriptionSource(value: TranscriptionSource): Int = value.mode

    @ColumnTypeConverter
    fun fromTranscriptionStatus(status: Int): TranscriptionStatus {
        return TranscriptionStatus.entries.find { it.status == status }
            ?: TranscriptionStatus.COMPLETED
    }

    @ColumnTypeConverter
    fun toTranscriptionStatus(value: TranscriptionStatus): Int = value.status
}
