package com.eva.transcribe_models.domain

import okio.Path

internal fun interface ArchiveExtractor {

    suspend fun extractMembers(
        archive: Path,
        destination: Path,
        members: Map<String, String>,
    ): Result<Unit>
}
