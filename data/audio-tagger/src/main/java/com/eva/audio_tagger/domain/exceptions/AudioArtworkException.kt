package com.eva.audio_tagger.domain.exceptions

sealed class AudioArtworkException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class UnsupportedFormat : AudioArtworkException("Artwork is not supported for this audio format")
    class UpdateFailed(cause: Throwable? = null) : AudioArtworkException("Failed to update artwork", cause)
}
