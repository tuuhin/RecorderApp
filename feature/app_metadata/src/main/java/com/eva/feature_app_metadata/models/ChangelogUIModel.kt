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

    private val v163: ImmutableList<ChangelogEntry> = persistentListOf(
        ChangelogEntry(
            id = "1_6_3_stt_model_manager",
            title = "Model Details at a Glance",
            text = "Open any transcription model to see its size, language and checksum, download or delete it, and cancel a download in progress.",
        ),
        ChangelogEntry(
            id = "1_6_3_seed_color_picker",
            title = "Pick Colors From Images",
            text = "Choose your theme color from several swatches extracted from any image you pick, instead of just the dominant one.",
        ),
        ChangelogEntry(
            id = "1_6_3_new_languages",
            title = "Italian and Thai",
            text = "The app is now translated into Italiano and ไทย, and you can select both from the in-app language settings.",
        ),
        ChangelogEntry(
            id = "1_6_3_locale_dates",
            title = "Dates in Your Language",
            text = "Recording dates, trash expiry times and file details now follow your locale's format, so they read naturally in your language.",
        ),
    )

    private val v162: ImmutableList<ChangelogEntry> = persistentListOf(
        ChangelogEntry(
            id = "1_6_2_onboarding",
            title = "A Smoother Welcome",
            text = "Onboarding and the About screen are made smoother, with refreshed visuals and safer effects on older Android versions.",
        ),
        ChangelogEntry(
            id = "1_6_2_privacy_permissions",
            title = "Clearer Privacy and Permissions",
            text = "The unnecessary write-storage permission is gone, and the About and Privacy screens use clearer wording about what stays on your device.",
        ),
        ChangelogEntry(
            id = "1_6_2_icons",
            title = "Refreshed Icons",
            text = "Icon artwork has been updated across the recorder, player, editor, settings and onboarding screens for a more consistent look.",
        ),
    )

    private val v161: ImmutableList<ChangelogEntry> = persistentListOf(
        ChangelogEntry(
            id = "1_6_1_preview_bin",
            title = "Preview Before You Delete",
            text = "Tap a recording in the bin to listen to it in a compact player sheet before restoring or permanently deleting it.",
        ),
        ChangelogEntry(
            id = "1_6_1_haptics",
            title = "A More Tactile App",
            text = "Feel subtle haptic feedback while recording, playing back, selecting recordings and changing settings.",
        ),
        ChangelogEntry(
            id = "1_6_1_app_name",
            title = "Your Language, Your App Name",
            text = "RecorderApp name now translates with your system language across supported locales.",
        ),
        ChangelogEntry(
            id = "1_6_1_share_sheet",
            title = "Share Recordings More Easily",
            text = "Sharing one recording now works with apps that accept a single file, and sharing multiple recordings uses the right file type and access permissions.",
        ),
        ChangelogEntry(
            id = "1_6_1_select_all",
            title = "Select All in the Bin",
            text = "Select or deselect every trashed recording at once before restoring or permanently deleting them.",
        ),
    )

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

    val currentData = ChangelogUIModel(
        new = v163,
        previous = v162,
    )
}
