package com.eva.recordings.domain.models

import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

data class AudioFileModel(
    val id: Long,
    val displayName: String,
    val size: Long,
    val duration: Duration,
    val lastModified: LocalDateTime,
    val fileUri: String,
    val mimeType: String,
    val title: String = displayName,
    val path: String? = null,
    val isFavourite: Boolean = false,
    val metaData: MediaMetaDataInfo? = null,
) {
    val durationAsLocaltime: LocalTime
        get() = LocalTime.fromSecondOfDay(duration.toInt(DurationUnit.SECONDS))

    val isMediaStoreFile: Boolean
        get() = id > 0L
}
