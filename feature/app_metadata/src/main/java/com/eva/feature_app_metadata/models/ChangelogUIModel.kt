package com.eva.feature_app_metadata.models

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.painter.Painter
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Stable
internal data class ChangelogEntry(val id: String, val title: String, val text: String, val icon: Painter? = null)

internal data class ChangelogUIModel(
    val previous: ImmutableList<ChangelogEntry> = persistentListOf(),
    val new: ImmutableList<ChangelogEntry> = persistentListOf(),
)

internal object ChangelogInfo {

    private val v160RC: ImmutableList<ChangelogEntry> = persistentListOf(
        ChangelogEntry(
            id = "1_6_0_rc_speech_enhancer",
            title = "Speech Enhancer",
            text = "Remove background noise while playing back a recording, with presets for quiet rooms, offices, streets and more.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc_transcription_engine",
            title = "Faster Transcription",
            text = "On-device transcription now uses a new engine, with voice activity detection, punctuation and live word-by-word results.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc_transcription_settings",
            title = "Transcription Settings",
            text = "A dedicated screen to manage transcription models, add-ons and voice detection settings in one place.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc_lossless_editing",
            title = "Edit Lossless Recordings",
            text = "Lossless FLAC and WAV recordings can now be trimmed and exported like any other format.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc_languages",
            title = "More Languages",
            text = "Ten new languages including Arabic with right-to-left layout, plus regional variants and grammatical gender support.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc_new_ui",
            title = "Refreshed Look",
            text = "Updated theme with new shapes and typography throughout the app and its widgets.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc_startup",
            title = "Quicker Startup",
            text = "The app launches faster and animates more smoothly thanks to baseline profiles and performance tuning.",
        ),
    )

    private val v160Beta: ImmutableList<ChangelogEntry> = persistentListOf(
        ChangelogEntry(
            id = "1_6_0_beta_flac_wav_recording",
            title = "FLAC and WAV Recording",
            text = "Record in lossless FLAC and uncompressed WAV, alongside the existing compressed formats.",
        ),
        ChangelogEntry(
            id = "1_6_0_beta_recorder_reliability",
            title = "More Reliable Recording",
            text = "Recording now survives audio device changes, pause and resume, and cancelled sessions are cleaned up properly.",
        ),
        ChangelogEntry(
            id = "1_6_0_beta_lossless_quality",
            title = "Lossless Quality Settings",
            text = "Quality options are hidden for lossless formats, since FLAC and WAV do not use compression settings.",
        ),
        ChangelogEntry(
            id = "1_6_0_beta_waveforms",
            title = "Waveform Fixes",
            text = "Waveforms now render correctly for FLAC and MP3 files and no longer reset while a recording is running.",
        ),
        ChangelogEntry(
            id = "1_6_0_beta_editor_formats",
            title = "Bug fix in Editor Format Support",
            text = "The audio editor now handles all recording formats consistently when trimming and exporting.",
        ),

        )

    val currentData = ChangelogUIModel(
        new = v160RC,
        previous = v160Beta,
    )
}
