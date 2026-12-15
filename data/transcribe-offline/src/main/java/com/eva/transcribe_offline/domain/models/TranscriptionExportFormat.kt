package com.eva.transcribe_offline.domain.models

enum class TranscriptionExportFormat(val extension: String, val mimeType: String) {
    SRT(extension = "srt", mimeType = "application/x-subrip"),
    VTT(extension = "vtt", mimeType = "text/vtt"),
    LRC(extension = "lrc", mimeType = "text/plain"),
}
