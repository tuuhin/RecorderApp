package com.eva.analytics.base

/**
 * Shared vocabulary of analytics event names used across RecorderApp.
 */
enum class AnalyticsEvent(val eventName: String) {
    // App lifecycle and navigation
    AppOpened("app_opened"),
    AppBackgrounded("app_backgrounded"),
    AppForegrounded("app_foregrounded"),
    AppShortcutUsed("app_shortcut_used"),

    // Onboarding
    OnboardingStarted("onboarding_started"),
    OnboardingStepViewed("onboarding_step_viewed"),
    OnboardingCompleted("onboarding_completed"),
    OnboardingSkipped("onboarding_skipped"),

    // Permissions
    MicrophonePermissionRequested("microphone_permission_requested"),
    MicrophonePermissionGranted("microphone_permission_granted"),
    MicrophonePermissionDenied("microphone_permission_denied"),
    NotificationPermissionRequested("notification_permission_requested"),
    NotificationPermissionGranted("notification_permission_granted"),
    NotificationPermissionDenied("notification_permission_denied"),
    LocationPermissionRequested("location_permission_requested"),
    LocationPermissionGranted("location_permission_granted"),
    LocationPermissionDenied("location_permission_denied"),
    MediaReadPermissionRequested("media_read_permission_requested"),
    MediaReadPermissionGranted("media_read_permission_granted"),
    MediaReadPermissionDenied("media_read_permission_denied"),
    PhoneStatePermissionRequested("phone_state_permission_requested"),
    PhoneStatePermissionGranted("phone_state_permission_granted"),
    PhoneStatePermissionDenied("phone_state_permission_denied"),

    // Recording
    RecordingStarted("recording_started"),
    RecordingPaused("recording_paused"),
    RecordingResumed("recording_resumed"),
    RecordingStopped("recording_stopped"),
    RecordingCancelled("recording_cancelled"),
    RecordingFailed("recording_failed"),
    RecordingSaved("recording_saved"),
    RecordingAutoStopped("recording_auto_stopped"),
    RecordingCodecSelected("recording_codec_selected"),
    RecordingQualitySelected("recording_quality_selected"),
    RecordingSourceSelected("recording_source_selected"),
    RecordingBackgroundServiceStarted("recording_background_service_started"),
    RecordingCallInterrupted("recording_call_interrupted"),

    // Playback
    PlaybackStarted("playback_started"),
    PlaybackPaused("playback_paused"),
    PlaybackResumed("playback_resumed"),
    PlaybackStopped("playback_stopped"),
    PlaybackCompleted("playback_completed"),
    PlaybackSeeked("playback_seeked"),
    PlaybackSpeedChanged("playback_speed_changed"),
    PlaybackRepeatModeToggled("playback_repeat_mode_toggled"),
    PlaybackMuteToggled("playback_mute_toggled"),
    PlaybackFailed("playback_failed"),
    PlaybackNotificationAction("playback_notification_action"),

    // Recordings list and actions
    RecordingsScreenOpened("recordings_screen_opened"),
    RecordingsSearchUsed("recordings_search_used"),
    RecordingsFilterApplied("recordings_filter_applied"),
    RecordingsSortChanged("recordings_sort_changed"),
    RecordingsSelectionModeEntered("recordings_selection_mode_entered"),
    RecordingRenamed("recording_renamed"),
    RecordingDeleted("recording_deleted"),
    RecordingRestored("recording_restored"),
    RecordingPermanentlyDeleted("recording_permanently_deleted"),
    RecordingShared("recording_shared"),
    RecordingExported("recording_exported"),
    ExternalAudioPlay("external_audio_play"),
    RecordingFavouriteToggled("recording_favourite_toggled"),
    RecordingArtworkUpdated("recording_artwork_updated"),
    RecordingArtworkRemoved("recording_artwork_removed"),

    // Trash
    TrashOpened("trash_opened"),
    TrashEmptied("trash_emptied"),
    TrashCleanupCompleted("trash_cleanup_completed"),

    // Categories
    CategoriesScreenOpened("categories_screen_opened"),
    CategoryCreated("category_created"),
    CategoryRenamed("category_renamed"),
    CategoryDeleted("category_deleted"),
    CategoryAssigned("category_assigned"),
    CategoryUnassigned("category_unassigned"),
    CategoryFilterApplied("category_filter_applied"),

    // Bookmarks
    BookmarkCreated("bookmark_created"),
    BookmarkRenamed("bookmark_renamed"),
    BookmarkDeleted("bookmark_deleted"),
    BookmarksExported("bookmarks_exported"),

    // Editor
    EditorOpened("editor_opened"),
    EditorTrimStarted("editor_trim_started"),
    EditorTrimApplied("editor_trim_applied"),
    EditorCutStarted("editor_cut_started"),
    EditorCutApplied("editor_cut_applied"),
    EditorUndoUsed("editor_undo_used"),
    EditorRedoUsed("editor_redo_used"),
    EditorSaved("editor_saved"),
    EditorExported("editor_exported"),
    EditorDiscarded("editor_discarded"),
    EditorFailed("editor_failed"),

    // Transcription
    TranscriptionStarted("transcription_started"),
    TranscriptionCompleted("transcription_completed"),
    TranscriptionFailed("transcription_failed"),
    TranscriptionCancelled("transcription_cancelled"),
    TranscriptionDeleted("transcription_deleted"),
    TranscriptionExported("transcription_exported"),
    TranscriptionCopied("transcription_copied"),
    TranscriptionLanguageSelected("transcription_language_selected"),
    TranscriptionModelSelected("transcription_model_selected"),
    TranscriptionModelDownloadStarted("transcription_model_download_started"),
    TranscriptionModelDownloadCompleted("transcription_model_download_completed"),
    TranscriptionModelDownloadFailed("transcription_model_download_failed"),
    TranscriptionModelDownloadCancelled("transcription_model_download_cancelled"),
    TranscriptionModelDeleted("transcription_model_deleted"),

    // Speech enhancement
    SpeechEnhancementScreenOpened("speech_enhancement_screen_opened"),
    SpeechEnhancementStarted("speech_enhancement_started"),
    SpeechEnhancementCompleted("speech_enhancement_completed"),
    SpeechEnhancementFailed("speech_enhancement_failed"),
    SpeechEnhancementCancelled("speech_enhancement_cancelled"),
    SpeechEnhancementDisabled("speech_enhancement_disabled"),
    SpeechEnhancementSettingsChanged("speech_enhancement_settings_changed"),
    SpeechEnhancementModelDownloadStarted("speech_enhancement_model_download_started"),
    SpeechEnhancementModelDownloadCompleted("speech_enhancement_model_download_completed"),
    SpeechEnhancementModelDownloadFailed("speech_enhancement_model_download_failed"),
    SpeechEnhancementModelDownloadCancelled("speech_enhancement_model_download_cancelled"),
    SpeechEnhancementModelDeleted("speech_enhancement_model_deleted"),

    // Compression
    CompressionStarted("compression_started"),
    CompressionCompleted("compression_completed"),
    CompressionFailed("compression_failed"),
    CompressionCancelled("compression_cancelled"),

    // Archive
    ArchiveStarted("archive_started"),
    ArchiveCompleted("archive_completed"),
    ArchiveFailed("archive_failed"),
    ArchiveExported("archive_exported"),
    ArchiveImported("archive_imported"),

    // Location tagging
    LocationTaggingEnabled("location_tagging_enabled"),
    LocationTaggingDisabled("location_tagging_disabled"),

    // Settings and appearance
    SettingsOpened("settings_opened"),
    SettingsThemeModeChanged("settings_theme_mode_changed"),
    SettingsSeedColorChanged("settings_seed_color_changed"),
    SettingsPaletteStyleChanged("settings_palette_style_changed"),
    SettingsAmoledPaletteToggled("settings_amoled_palette_toggled"),
    SettingsDynamicColorToggled("settings_dynamic_color_toggled"),
    SettingsLanguageChanged("settings_language_changed"),
    SettingsDefaultCategoryChanged("settings_default_category_changed"),
    SettingsRecordingPreferencesChanged("settings_recording_preferences_changed"),
    SettingsTranscriptionPreferencesChanged("settings_transcription_preferences_changed"),
    SettingsTrashRetentionChanged("settings_trash_retention_changed"),
    SettingsNotificationPreferencesChanged("settings_notification_preferences_changed"),

    // Widgets
    WidgetAdded("widget_added"),
    WidgetRemoved("widget_removed"),
    WidgetRecordActionClicked("widget_record_action_clicked"),
    WidgetPlaybackActionClicked("widget_playback_action_clicked"),
    WidgetOpenActionClicked("widget_open_action_clicked"),

    // Import and export
    BackupExported("backup_exported"),
    BackupExportFailed("backup_export_failed"),
    BackupImported("backup_imported"),
    BackupImportFailed("backup_import_failed"),
}
