package com.eva.transcribe_models.domain.models

enum class STTModelState {
	UN_AVAILABLE,
	DOWNLOADING,
	DOWNLOADED,
	UPDATE_AVAILABLE
}