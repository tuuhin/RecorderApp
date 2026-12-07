package com.eva.transcribe_models.data.extractor

import com.eva.archiver.TarBZ2Extractor
import com.eva.transcribe_models.domain.ArchiveExtractor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path

internal class TarBzip2ArchiveExtractor(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ArchiveExtractor {

    private val fs = FileSystem.SYSTEM

    override suspend fun extractMembers(
        archive: Path,
        destination: Path,
        members: Map<String, String>,
    ): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            if (members.isEmpty()) return@runCatching
            if (!fs.exists(archive)) throw IllegalArgumentException("Missing archive: $archive")

            fs.createDirectories(destination)

            TarBZ2Extractor.extractFrom(archive.toString(), destination.toString()).getOrThrow()

            moveMembersIntoPlace(destination, members)
            removeUnlistedFiles(destination, members.values.toSet())
        }
    }


    private fun moveMembersIntoPlace(destination: Path, members: Map<String, String>) {
        val extractedFiles = fs.listRecursively(destination)
            .filter { fs.metadata(it).isRegularFile }
            .toList()

        members.forEach { (member, outputName) ->
            val source = extractedFiles.firstOrNull { path ->
                val relative = path.relativeTo(destination).toString()
                relative == member || relative.endsWith("/$member")
            } ?: throw IllegalStateException("Missing archive member: $member")

            val target = destination.resolve(outputName)
            if (source != target) {
                target.parent?.let(fs::createDirectories)
                fs.atomicMove(source, target)
            }
        }
    }

    private fun removeUnlistedFiles(destination: Path, wantedOutputs: Set<String>) {
        val entries = fs.listRecursively(destination).toList()
        val files = entries.filter { fs.metadataOrNull(it)?.isRegularFile == true }
        val directories = entries.filter { fs.metadataOrNull(it)?.isDirectory == true }

        files
            .filter { it.relativeTo(destination).toString() !in wantedOutputs }
            .forEach { runCatching { fs.delete(it) } }

        directories
            .sortedByDescending { it.toString().length }
            .forEach { runCatching { fs.delete(it) } }
    }
}
