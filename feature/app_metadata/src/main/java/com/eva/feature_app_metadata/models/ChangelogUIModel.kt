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

    private val v160: ImmutableList<ChangelogEntry> = persistentListOf(
        ChangelogEntry(
            id = "1_6_0_artwork",
            title = "Custom Artwork",
            text = "Add, change or remove cover art for any recording from its details, with a pinch-to-crop editor before saving.",
        ),
        ChangelogEntry(
            id = "1_6_0_export_folder",
            title = "Export to Folder",
            text = "Pick any folder to save selected recordings to straight from the recordings screen.",
        ),
        ChangelogEntry(
            id = "1_6_0_player_ui",
            title = "A Better Player",
            text = "The player and editor get refreshed Material 3 Expressive controls, tidier metadata details and smoother transitions.",
        ),
    )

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

    val currentData = ChangelogUIModel(
        new = v160,
        previous = v160RC02,
    )
}
