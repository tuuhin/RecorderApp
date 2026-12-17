package com.eva.designsystem.animation

object SharedElementTransitionKeys {

	const val RECORDINGS_LIST_SHARED_BOUNDS = "recordings_list_screen"
	const val RECORDING_BIN_SHARED_BOUNDS = "recording_bin_screen"
	const val RECORDING_EDITOR_SHARED_BOUNDS = "recordings_editor_screen"
    const val SETTINGS_TRANSCRIPTIONS_SHARED_BOUNDS = "settings_transciption_shared_bounds"
    const val SETTINGS_SPEECH_ENHANCER_SHARED_BOUNDS = "settings_speech_enhancer_shared_bounds"
    const val SETTINGS_ABOUT_SHARED_BOUNDS = "settings_about_shared_bounds"
    const val SETTINGS_HELP_SHARED_BOUNDS = "settings_help_shared_bounds"
    const val SETTINGS_PRIVACY_SHARED_BOUNDS = "settings_privacy_shared_bounds"
    const val SETTINGS_LICENSES_SHARED_BOUNDS = "settings_licenses_shared_bounds"
    const val SETTINGS_CHANGELOG_SHARED_BOUNDS = "settings_changelog_shared_bounds"
    const val SETTINGS_APPEARANCE_SHARED_BOUNDS = "settings_appearance_shared_bounds"
    const val ABOUT_CHANGELOG_SHARED_BOUNDS = "about_changelog_shared_bounds"

	fun categoryCardSharedBoundsTransition(id: Long = -1) = "category_card_container_transition_$id"
	fun recordSharedEntryTitle(id: Long) = "record_entry_${id}_title"
	fun recordSharedEntryContainer(id: Long) = "record_entry_${id}_container"
}
