package com.eva.transcribe_offline.domain.manager

import com.eva.transcribe_offline.domain.models.TranscriptionModel

interface OfflineTranscriptionManager {

	/**
	 * Decodes the recording, runs the transcription pipeline over the whole file and
	 * replaces any previously stored transcription for the recording.
	 * Nothing is persisted when the work is cancelled or fails.
	 *
	 * [onProgress] receives the percentage of the audio that has already been transcribed, or
	 * `null` while the progress is not measurable (the engine exposes no progress of its own).
	 * A `null` should be rendered as indeterminate progress by the caller.
	 */
	suspend fun generateTranscription(
		recordingId: Long,
		modelId: String,
		onProgress: suspend (progress: Int?) -> Unit = {},
	): Result<TranscriptionModel>
}
