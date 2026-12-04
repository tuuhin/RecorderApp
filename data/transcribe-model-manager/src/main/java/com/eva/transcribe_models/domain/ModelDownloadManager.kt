package com.eva.transcribe_models.domain

import com.eva.transcribe_models.domain.models.ModelDownloadState

interface ModelDownloadManager {

	suspend fun downloadAndSaveModel(
		modelId: String,
		onDownloadState: suspend (ModelDownloadState) -> Unit,
	): Result<Boolean>
}