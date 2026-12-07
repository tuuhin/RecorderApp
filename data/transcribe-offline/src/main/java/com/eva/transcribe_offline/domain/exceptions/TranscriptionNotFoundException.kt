package com.eva.transcribe_offline.domain.exceptions

internal class TranscriptionNotFoundException(val recordingId: Long) :
    Exception("No transcription found for the recording $recordingId")
