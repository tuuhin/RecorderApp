package com.eva.feature_recordings.bin.state

import com.eva.recordings.domain.models.TrashRecordingModel

internal data class SelectableTrashRecordings(
    val trashRecording: TrashRecordingModel,
    val isSelected: Boolean = false,
)

internal fun List<TrashRecordingModel>.toSelectableRecordings(): List<SelectableTrashRecordings> =
    map(::SelectableTrashRecordings)

internal fun List<SelectableTrashRecordings>.toggleAllSelection(): List<SelectableTrashRecordings> {
    val allSelected = isNotEmpty() && all(SelectableTrashRecordings::isSelected)
    return map { record -> record.copy(isSelected = !allSelected) }
}

internal fun List<SelectableTrashRecordings>.toggleSelection(
    recording: TrashRecordingModel,
): List<SelectableTrashRecordings> = map { record ->
    if (record.trashRecording == recording) record.copy(isSelected = !record.isSelected)
    else record
}