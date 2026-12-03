package com.eva.transcribe.domain

import okio.Path

fun interface ArchiveExtractor {

    suspend fun extractMembers(
        archive: Path,
        destination: Path,
        members: Map<String, String>,
    ): Result<Unit>
}
