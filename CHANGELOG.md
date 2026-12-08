# Changelog

All notable changes to RecorderApp will be documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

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
