package com.eva.feature_transcriptions

import com.eva.recordings.domain.models.AudioFileModel
import com.eva.transcribe_models.domain.models.STTModel
import com.eva.transcribe_models.domain.models.STTModelState
import com.eva.transcribe_offline.domain.models.TranscriptionBlockModel
import com.eva.transcribe_offline.domain.models.TranscriptionModel
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

internal object PreviewFakes {

    val FAKE_INSTALLED_MODELS: ImmutableList<STTModel> = persistentListOf(
        STTModel(
            modelId = "sherpa-onnx-streaming-zipformer-en-2023-06-26",
            name = "zipformer-en",
            displayName = "ZipFormer English",
            locale = "en-US",
            state = STTModelState.DOWNLOADED,
        ),
        STTModel(
            modelId = "sherpa-onnx-streaming-zipformer-multi-2023-01-12",
            name = "zipformer-multi",
            displayName = "ZipFormer Multilingual",
            locale = "multi",
            state = STTModelState.UPDATE_AVAILABLE,
        ),
    )

    val FAKE_AUDIO_FILE_MODEL = AudioFileModel(
        id = 1L,
        displayName = "Team meeting",
        title = "Team meeting",
        size = 2_048_000L,
        duration = 23.seconds,
        lastModified = LocalDateTime(
            year = 2026,
            month = Month.JANUARY,
            day = 15,
            hour = 10,
            minute = 30,
        ),
        fileUri = "content://com.eva.recorderapp/recordings/1",
        mimeType = "audio/mp4",
    )

    val FAKE_TRANSCRIPTION_BLOCK = TranscriptionBlockModel(
        id = 1L,
        text = "This is how a transcribed block of speech will look.",
        start = 2.seconds,
        end = 5.seconds,
    )

    val FAKE_TRANSCRIPTION_BLOCKS: ImmutableList<TranscriptionBlockModel> = persistentListOf(
        FAKE_TRANSCRIPTION_BLOCK,
        TranscriptionBlockModel(
            id = 2L,
            text = "Everything is processed on the device, so no audio ever leaves the phone.",
            start = 5.seconds,
            end = 9.seconds,
        ),
        TranscriptionBlockModel(
            id = 3L,
            text = "Once the recording stops, every speech segment is saved with its own timestamps.",
            start = 9.seconds + 400.milliseconds,
            end = 15.seconds,
        ),
        TranscriptionBlockModel(
            id = 4L,
            text = "Longer segments simply wrap onto more lines while the end cue stays at the bottom.",
            start = 16.seconds,
            end = 23.seconds + 750.milliseconds,
        ),
    )

    val FAKE_TRANSCRIPTION_MODEL = TranscriptionModel(
        id = 1L,
        recordingId = 1L,
        modelId = "sherpa-onnx-streaming-zipformer-en-2023-06-26",
        modelLocale = "en-US",
        createdAt = LocalDateTime(
            year = 2026,
            month = Month.JANUARY,
            day = 15,
            hour = 10,
            minute = 30,
        ),
        isGenerated = true,
        isEmpty = false,
        blocks = FAKE_TRANSCRIPTION_BLOCKS,
    )

    val FAKE_EMPTY_TRANSCRIPTION_MODEL = FAKE_TRANSCRIPTION_MODEL.copy(
        isGenerated = true,
        isEmpty = true,
        blocks = persistentListOf(),
    )

}
