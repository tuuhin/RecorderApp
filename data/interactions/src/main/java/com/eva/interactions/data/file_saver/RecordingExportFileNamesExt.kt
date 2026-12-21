package com.eva.interactions.data.file_saver

private val INVALID_FILE_NAME_CHARS = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

internal fun sanitizeExportFileName(name: String): String {
    return name.trim()
        .replace(INVALID_FILE_NAME_CHARS, "_")
        .trim('.', ' ')
        .ifEmpty { "recording" }
}

internal fun appendExportFileSuffix(displayName: String, suffix: Int): String {
    val dotIndex = displayName.lastIndexOf('.')
    val baseName = if (dotIndex > 0) displayName.substring(0, dotIndex) else displayName
    val extension = if (dotIndex > 0) displayName.substring(dotIndex) else ""
    return "$baseName ($suffix)$extension"
}
