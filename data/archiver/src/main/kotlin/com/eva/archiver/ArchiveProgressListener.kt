package com.eva.archiver

internal fun interface ArchiveProgressListener {
    fun onProgress(progress: Float)
}
