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

    private val v160RC02: ImmutableList<ChangelogEntry> = persistentListOf(
        ChangelogEntry(
            id = "1_6_0_rc02_appearance",
            title = "Make It Yours",
            text = "Pick a light, dark or system theme, choose a Material You palette, or create your own seed color from scratch or from an image.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc02_export_transcripts",
            title = "Export Transcripts",
            text = "Save transcriptions as SRT, VTT or LRC subtitle files.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc02_other_apps",
            title = "Recordings From Other Apps",
            text = "View, play, delete and restore voice recordings made by other apps, and open audio files shared from anywhere.",
        ),
        ChangelogEntry(
            id = "1_6_0_rc02_new_look",
            title = "A Fresh Coat of Paint",
            text = "Recorder, recordings, trash, categories, editor and transcription screens all get the new Material 3 Expressive look and smoother transitions.",
        ),
    )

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

    val currentData = ChangelogUIModel(
        new = v160RC02,
        previous = v160RC,
    )
}
