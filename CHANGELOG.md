# Changelog

All notable changes to RecorderApp will be documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [1.6.1] - 2026-12-25

Everything merged from `dev` since `1.6.0`.

### New Features

- Added a compact bottom-sheet player for previewing trashed recordings before restoring or
  permanently deleting them, including direct support for content and file URIs.
- Integrated subtle haptic feedback across recorder, player, bin selection and settings controls.
- Made the app name translatable so it follows the system language.

### Bugfixes

- Fixed player duration text composition issues.
- Added a Select All / Deselect All toggle to the recordings bin.
- Sharing from the recordings list always used ACTION_SEND_MULTIPLE, now with one recording it uses ACTION_SEND, Apps
  that only accept ACTION_SEND, were therefore missing from the share sheet.

### Additional

- Added a Navigation 3 bottom-sheet scene strategy, refactored sheet dismissal handling
- Updated the project license to GPL-3.0-or-later while preserving MIT terms for earlier
  releases, and added contributing guidelines.
- Added documentation AI agent guidelines, integrated Prettier formatting and refreshed docs
  and legal pages.

## [1.6.0] - 2026-12-22

Everything merged from `dev` since `1.6.0-RC02`.

### New Features

- Audio artwork management: add, change and remove cover art for recordings from the details
  sheet, with drag-and-pinch cropping, write-permission handling and live updates in the player.
- Export recordings to a folder of your choice from the recordings screen.
- Refreshed player and audio editor controls using Material 3 Expressive components, including
  updated bookmarks, playback actions and metadata UI.

### Bugfixes

- Fixed recorder foreground service start failures by reporting an error when the service cannot
  start.
- Restored the player navigation flow that was missed during a merge.
- Fixed animated width handling for the recordings bottom floating bar.
- Simplified the navigation back arrow and added animated visibility handling.

### Additional

- Migrated navigation from Navigation 2 to Navigation 3, with modular destination builders,
  feature-owned deep-link matchers, NavigationEvent back handlers and a shared ViewModel store
  decorator.
- Modularized the codebase: split `:core:ui` into `:core:designsystem` and feature-owned
  resources, renamed `:core:utils` to `:core:foundation`, split location into `:core`, `:plain`
  and `:play` modules, extracted `:data:notifications`, and moved audio tagger logic into
  `:data:audio-tagger`.
- Refactored shared-element transitions to support shape morphing with `PolygonShape`.
- Adopted kotlinx-datetime new `TimeZoneContext` api across database, data providers and
  view models for consistent time zone handling.
- Updated dependency versions in the version catalog.
- Expanded test coverage for artwork cropping, folder export, deep-link resolution and navigation,
  with updated docs and player screenshots.

## [1.6.0-RC02] - 2026-12-16

Everything merged from `dev` since `1.6.0-rc`.

### New Features

- Appearance customization with theme modes, Material You dynamic color, palette styles and a
  custom HCT seed color picker, including the option to import a seed color from an image.
- Offline transcription export to SRT, VTT and LRC formats.
- Manage recordings from other apps: query, trash, restore and permanently delete external
  recordings, plus viewing and playing external audio files shared via URI intents.
- Refreshed top bar with split buttons and a wavy seek slider.
- Glance widgets with responsive sizing, automated previews and manual refresh actions.
- Search filters and recording sort sheets, with speech-based search input.
- New recording settings for file naming strategy and showing other apps' recordings.

### Bugfixes

- Fixed player seek safety and audio visualizer teardown issues.
- Fixed sharing recordings without read permission for the receiving app.
- Fixed opening and playing external audio files via URI intents.

### Additional

- Material 3 Expressive restyle across recorder, recordings, bin, search, categories, editor,
  bookmarks and transcription screens, with standardized bottom sheets and updated navigation
  animations.
- Splash screen holds until the persisted theme loads to avoid a flash, and system bars follow
  the selected theme.
- Expanded test coverage with widget content and action instrumented tests, appearance settings
  datastore tests, and transcription formatter and recordings provider unit tests.

## [1.6.0-rc] - 2026-12-08

Everything merged from `dev` since `1.6.0-beta01`.

### New Features

- On-device Speech Enhancer powered by DeepFilterNet 3, running in real time with presets, custom tuning and
  downloadable models.
- New Zipformer speech-to-text engine replacing Vosk, with voice-activity detection, punctuation and live word-level
  transcription.
- Dedicated Transcription settings screen for managing models, add-ons, VAD and legacy models.
- Ten new languages including Arabic with full RTL support, plus regional overrides and grammatical gender variants.
- Refreshed Material 3 Expressive UI with custom shapes and new Sora, Figtree and Lilex typography.
- New archiver module with native TAR and BZip2 support for extracting transcription models.

### Bugfixes

- Fixed exporting and editing of lossless (FLAC/WAV) recordings with new native encoders.
- Fixed audio tail loss when speech enhancement is turned off mid-stream.
- Fixed false transcription setup failures and missing live transcription in the recorder.
- Fixed native crash and corruption risks with bounds checking, JNI validation and a thread-safe handle registry.
- Fixed FLAC and WAV native encoders that were broken during a merge.

### Additional

- Smaller APK through restricted native ABIs, thin LTO and size-optimized native builds.
- Faster audio processing with cached ONNX bindings, zero-allocation buffers and an optimized resampler.
- Modernized native code with C++20 `std::span`, safer locking and file-descriptor based I/O.
- Database schema updated to store full file metadata as JSON.
- CI and build improvements: native tests workflow, ARM runners, declarative convention plugins and pinned ONNX Runtime.
- Expanded test coverage, refreshed docs and updated dependencies.
