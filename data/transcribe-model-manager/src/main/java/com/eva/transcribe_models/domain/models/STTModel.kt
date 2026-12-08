package com.eva.transcribe_models.domain.models

data class STTModel(
    // Identity
    val modelId: String,
    val name: String,
    val displayName: String,
    val locale: String = "en-US",
    // Metadata
    val engine: String = "zipformer",
    val downloadURI: String = "",
    val downloadedVersion: String = "0.0.0",
    val archiveSize: Long = 0L,
    val archiveFormat: String = "files",
    val checksum: String? = null,
    val license: String? = null,
    val licenseUrl: String? = null,
    // Download manifest
    val files: List<STTModelFile>? = null,
    val archive: STTModelArchive? = null,
    // Local installation state
    val state: STTModelState = STTModelState.UN_AVAILABLE,
    val localModelURI: String? = null,
) {
    val isLegacyModel: Boolean
        get() = !engine.equals("zipformer", ignoreCase = true)
}

data class STTModelFile(
    val name: String,
    val sizeBytes: Long,
    val checksum: String,
)

data class STTModelArchive(
    val name: String,
    val format: String,
    val sizeBytes: Long,
    val checksum: String,
)
