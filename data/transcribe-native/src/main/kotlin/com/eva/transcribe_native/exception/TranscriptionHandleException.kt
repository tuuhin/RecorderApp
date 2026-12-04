package com.eva.transcribe_native.exception

internal class TranscriptionHandleException :
    IllegalStateException("Transcription handle was released, create a new instance to continue")
