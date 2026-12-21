package com.eva.interactions.domain.file_saver

import com.eva.recordings.domain.models.RecordedVoiceModel

interface RecordingFolderSaver {

    suspend fun saveAudioFilesToFolder(collection: List<RecordedVoiceModel>, folderUri: String): Result<Unit>
}
