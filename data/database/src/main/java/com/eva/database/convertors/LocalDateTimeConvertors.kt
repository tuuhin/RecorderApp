package com.eva.database.convertors

import androidx.room3.ColumnTypeConverter
import androidx.room3.ProvidedColumnTypeConverter
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

@ProvidedColumnTypeConverter
internal class LocalDateTimeConvertors {

    private val timeZone: TimeZone
        get() = TimeZone.UTC

    @ColumnTypeConverter
    fun fromLocalDateTime(dateTime: LocalDateTime): Long =
        dateTime.toInstant(timeZone, TransitionHandler.USE_OFFSET_BEFORE)
            .toEpochMilliseconds()


    @ColumnTypeConverter
    fun toLocalDateTime(milliSeconds: Long) =
        Instant.fromEpochMilliseconds(milliSeconds).toLocalDateTime(timeZone)

}
