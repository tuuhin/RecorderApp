package com.eva.recordings.data.provider

internal object AudioDocumentIds {

    /** Only these providers hand out ids that are actual media store audio ids. */
    fun isMediaStoreBackedAuthority(authority: String?): Boolean =
        authority == MEDIA_STORE_AUTHORITY || authority == MEDIA_DOCUMENTS_AUTHORITY

    /** Parses media document ids like `audio:123`, ids of other media types are rejected. */
    fun audioIdFromMediaDocumentId(documentId: String): Long? = documentId
        .takeIf { it.startsWith(MEDIA_AUDIO_DOCUMENT_PREFIX) }
        ?.removePrefix(MEDIA_AUDIO_DOCUMENT_PREFIX)
        ?.toLongOrNull()
        ?.takeIf { it > 0L }

    /**
     * Maps document ids of the external storage and downloads providers to an absolute
     * file path, `primary:` and `home:` point to the primary shared storage.
     */
    fun filePathFromDocument(
        authority: String?,
        documentId: String,
        primaryStorageRoot: String,
    ): String? {
        if (documentId.isBlank()) return null

        return when (authority) {
            EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY -> {
                val parts = documentId.split(':', limit = 2)
                if (parts.size != 2) return null

                val (volume, relativePath) = parts
                if (volume.isBlank() || relativePath.isBlank()) return null

                val root = when (volume.lowercase()) {
                    "primary", "home" -> primaryStorageRoot
                    else -> "$STORAGE_ROOT/$volume"
                }
                "$root/$relativePath"
            }

            DOWNLOADS_DOCUMENTS_AUTHORITY -> documentId
                .takeIf { it.startsWith(RAW_DOCUMENT_PREFIX) }
                ?.removePrefix(RAW_DOCUMENT_PREFIX)
                ?.takeIf { it.isNotBlank() }

            else -> null
        }
    }

    /**
     * Media store stores files on the real mount points while documents report the user
     * visible ones, both sides are normalized before comparing paths.
     */
    fun normalizeStoragePath(path: String): String = when {
        path == MEDIA_RW_ROOT -> STORAGE_ROOT
        path.startsWith("$MEDIA_RW_ROOT/") -> STORAGE_ROOT + path.removePrefix(MEDIA_RW_ROOT)
        path == DATA_MEDIA_ROOT -> EMULATED_STORAGE_PATH
        path.startsWith("$DATA_MEDIA_ROOT/") -> EMULATED_STORAGE_PATH + path.removePrefix(DATA_MEDIA_ROOT)
        else -> path
    }

    private const val MEDIA_STORE_AUTHORITY = "media"
    private const val MEDIA_DOCUMENTS_AUTHORITY = "com.android.providers.media.documents"

    private const val EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY = "com.android.externalstorage.documents"
    private const val DOWNLOADS_DOCUMENTS_AUTHORITY = "com.android.providers.downloads.documents"

    private const val MEDIA_AUDIO_DOCUMENT_PREFIX = "audio:"
    private const val RAW_DOCUMENT_PREFIX = "raw:"
    private const val STORAGE_ROOT = "/storage"
    private const val MEDIA_RW_ROOT = "/mnt/media_rw"
    private const val DATA_MEDIA_ROOT = "/data/media/0"
    private const val EMULATED_STORAGE_PATH = "/storage/emulated/0"
}
