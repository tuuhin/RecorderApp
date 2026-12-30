# Changelog

All notable changes to RecorderApp will be documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [1.6.3] - 2026-12-31

Everything merged from `dev` since `1.6.2`.

### New Features

- Redesigned speech-to-text model management: open a model to see its name, size, language and
  checksum in a bottom sheet, with download, update, delete and cancel-download actions and an
  animated live progress counter.
- Reworked the image seed-color picker into a bottom sheet that extracts several candidate colors
  from a picture you choose, so you can pick any swatch instead of only the dominant one.
- Added Italian and Thai translations across the app, including both languages in the in-app
  language picker.
- Dates and times in the recordings list, bin and file details now follow your locale, with compact
  and full styles.

### Bugfixes

- The palette style sheet now stays open when selecting a style and closes only when you dismiss it.
- Corrected the transcription-model deletion dialog text to accurately reference transcription models.
- Added the missing localized foreground-service start failure strings for the recorder.

### Additional

- Localized previously hardcoded content descriptions across screens, improving screen-reader support
  in every language, and added plural string resources.
- Refreshed the About screen waveform backdrop with dynamic bar calculations and conditional blur.
- Added unit tests for the new locale-aware date-time formatting utilities and updated translation
  documentation.

## [1.6.2] - 2026-12-29

Everything merged from `dev` since `1.6.1`.

### New Features

- Added separate FOSS and Play distribution flavors. The FOSS build contains no analytics or
  crash-reporting SDKs and bundles its own fonts; the Play flavor, prepared for a future Play Store
  release, adds optional, opt-in telemetry and uses Google Fonts.
- Added an optional telemetry consent page to onboarding and a telemetry toggle in
  Settings → Privacy for the future Play build. Consent is persisted and applied on startup;
  collection stays disabled until you enable it.
- Refreshed onboarding and privacy UI with updated illustrations, layout, icons and copy,
  including a clearer explanation of optional Play telemetry.
- Bundled the app's custom fonts in the FOSS build so typography does not depend on Google Play
  services.

### Bugfixes

- Appearance settings now hide dynamic color on unsupported Android versions and hide seed-color
  controls while dynamic color is active.
- Added Android 11-compatible fallbacks for blur effects and improved onboarding and About screen
  performance.
- Made widget, shortcut and playback-notification deep links use the installed application ID,
  fixing navigation in the separately packaged Play build.

### Additional

- Removed the unnecessary `WRITE_EXTERNAL_STORAGE` permission while keeping audio read access on
  older Android versions.
- Added modular font providers for common, bundled and Play font implementations.
- Refactored analytics and monitoring into common, TelemetryDeck and Measure modules with
  strongly typed event and property APIs and consent-aware collection.
- Replaced Material Icons Extended usages with bundled vector drawables and removed the
  `material-icons-extended` dependency.
- Added FOSS CI verification of runtime classpaths, merged manifests and APK contents for
  proprietary SDKs, telemetry SDKs and credentials.
- Updated privacy policy, terms, site copy, localized strings, documentation and tests.

## [1.6.1] - 2026-12-25

Everything merged from `dev` since `1.6.0`.

### New Features

- Added a compact bottom-sheet player for previewing trashed recordings before restoring or
  permanently deleting them, including direct support for content and file URIs.
- Added Select All / Deselect All to the recordings bin.
- Integrated subtle haptic feedback across recorder, player, bin selection and settings controls.
- Made the app name translatable so it follows the system language.
- Improved share-sheet compatibility: sharing one recording now uses `ACTION_SEND`, while multiple
  recordings use `ACTION_SEND_MULTIPLE` with the appropriate MIME type and URI permissions.

### Bugfixes

- Fixed player duration text composition issues.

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
