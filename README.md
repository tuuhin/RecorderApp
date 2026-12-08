# 🎙️ RecorderApp

A fully-featured Android audio recorder for capturing, organizing, editing, transcribing and
playing back audio — entirely on-device.

[![GitHub Release](https://img.shields.io/github/v/release/tuuhin/RecorderApp?include_prereleases&sort=semver)](https://github.com/tuuhin/RecorderApp/releases)
![License](https://img.shields.io/github/license/tuuhin/RecorderApp)
![Min Android API](https://img.shields.io/badge/API-29%2B-brightgreen.svg)
![Build](https://github.com/tuuhin/RecorderApp/actions/workflows/android_build_ci.yaml/badge.svg?branch=main)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)

[<img alt="Get it on GitHub" src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" width="240">](https://github.com/tuuhin/RecorderApp/releases)

## 💁 Why This App?

Most phone recorders get one thing right and everything else wrong. They pick the codec for you,
they stop recording when you switch apps, and they leave you with opaque files in an ungrepable
folder — no trimming, no tagging, no way to find the ten seconds that mattered.

RecorderApp treats recording as a complete workflow instead of a single button:

- **Codec selection is per recording.** Choose `AAC`, `AMR` or `OPUS` at several quality levels, or
  switch to lossless `FLAC` and `WAV` when fidelity matters more than file size.
- **Recording continues in the background.** Capture keeps running while you switch apps or lock the
  device, with playback and stop controls available from the notification and incoming calls handled
  automatically.
- **The whole lifecycle lives in one app.** A built-in player, a trim/cut editor, categories and
  timestamped bookmarks that export to `CSV` sit next to the recorder rather than in separate tools.
- **Transcription runs entirely on-device.** ZipFormer speech models are downloaded for offline use,
  and voice-activity detection and punctuation run locally as well, so speech-to-text stays available
  without any audio leaving the phone.

## 📷 Screenshots

<p align="center">
   <img src="./screenshots/recorder_base_framed.png" width="24%" />
   <img src="./screenshots/recordings_framed.png" width="24%" />
   <img src="./screenshots/player_base_framed.png" width="24%" />
   <img src="./screenshots/app_settings_framed.png" width="24%" />
   <img src="./screenshots/recordings_search_screen_framed.png" width="24%" />
   <img src="./screenshots/edit_screen_normal.png" width="24%" />
   <img src="./screenshots/player_bookmarks_framed.png" width="24%" />
   <img src="./screenshots/app_widget_preview_framed.png" width="24%" />
</p>

For more [screenshots](./screenshots).

## 🏗️ Features

- 🎹 **Simple Recording**: Start recording instantly with a single tap of a button.
- 📈 **Real-time Visualization**: Watch the amplitude levels fluctuate in real-time as you record
  or play the media.
- 🔁 **Background Recording**: Keep recording even when you switch to other apps or lock your
  device.
- 🛎️ **Convenient Notifications**: Control your recordings directly from the notification, without
  having to return to the app.
- 🗄️ **File Management**: Organize, delete, share or rename your own recordings with ease. On API
  level `31`+ you can also read other apps' recordings.
- 📦 **Category Management**: Sort your recordings into categories so the one you need is always
  easy to find.
- ⏺️ **Built-in Player**: Listen to your recordings directly within the app, complete with a media
  notification for easy playback control.
- 👨‍🍳 **Built-in Editor**: Seamlessly trim and cut sections of your recording or other audio files.
- 🔖 **Bookmarks**: Add multiple bookmarks within a recording to remember the important portions.
  You can also export the bookmarks as a `CSV` file.
- ✳️ **Widgets and Shortcuts**: The app ships with two `widgets` and a few `shortcuts` to speed up
  common actions.
- 🗣️ **On-device Transcription**: Preview real-time speech-to-text with downloadable ZipFormer models.
- 🎼 **Lossless Recording**: Capture in `FLAC` and `WAV` when compressed formats are not enough.
- 📍 **Location Tagging**: Optional geotagging for codecs that support location metadata.

## 🔐 Permissions

Android is a bit of a control freak when it comes to apps — it is all about keeping your phone safe
and sound. Here is the list of permissions required by this app:

- 🎤 **Record Audio**: Used to record voices and other sounds.
- 🎵 **Music and Audio Access**: Used to save and read the recordings.
- 🔔 **Notifications**: Yes, you can control the recorder from the notification.

There are also some optional permissions, but they are not necessary for the core audio recording
and playback experience:

- 📞 **Phone State**: To pause a recording when an incoming call arrives.
- 🗺️ **Location**: Some codecs, such as `AAC` and `3GP`, can embed location data with the recording.
  You can view this location data on other devices that can read metadata.

## 🆕 What's New

**RecorderApp 1.6.0-beta01** builds on 1.5.0 with improvements across transcription, audio
visualization, recording and editing:

- Preview real-time, on-device speech-to-text with downloadable speech models, plus improved download
  progress and reliability.
- Added Turkish, German and Spanish localizations.
- Improved audio visualizations, including more accurate decoding and cached visualization data.
- Improved editor validation, recorder service lifecycle handling and bookmark timing feedback.
- Added support for opening audio links and `audio/*` content from other apps.
- Updated build tooling and dependencies, expanded automated tests, and added benchmarking and
  baseline-profile groundwork.

## 🛠️ Getting Started

### Prerequisites

| Requirement          | Value                           |
|----------------------|---------------------------------|
| JDK                  | **17**                          |
| Android Studio       | Latest stable release           |
| Android SDK Platform | **37** (compile and target SDK) |
| Gradle               | Bundled wrapper (**9.9.3**)     |
| Device / emulator    | **API 29** or newer             |

The first Gradle sync requires network access to download dependencies.

### Clone & Configure

```bash
git clone https://github.com/tuuhin/RecorderApp.git
cd RecorderApp
```

Then open the project root in Android Studio and let Gradle sync. We are done!!

### Build & Run

From Android Studio, select the `app` configuration and press **Run ▶**.

> [!NOTE]
> On **x86_64** emulators or devices, live transcription is unavailable: `:data:transcribe-native`
> ships **ARM-only** native libraries (`armeabi-v7a`, `arm64-v8a`) for the ZipFormer model, the voice
> activity detector and the punctuator. Setup fails quietly and the rest of the app keeps working.
> The recorder's own native module also targets those two ABIs.

Or use the Gradle wrapper directly:

```bash
./gradlew assembleDebug                  # Build the debug APK
./gradlew test                           # Run JVM unit tests
./gradlew connectedDebugAndroidTest      # Run instrumented tests (needs a device/emulator)
./gradlew :data:datastore:connectedDebugAndroidTest   # Run a single module's instrumented tests
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## 👩‍🍳 Contributing

Contributions are always welcome from the community.

- Fork the repository.
- Create your feature branch (`git checkout -b feature/YourFeature`).
- Commit your changes (`git commit -am 'Add some feature'`).
- Push to the branch (`git push origin feature/YourFeature`).
- Open a pull request against the **`dev`** branch of the upstream project.

`main` is the default branch and is what CI builds on every push and pull request; changes land
there from `dev` once they are ready.

## 💬 Translations

English is the source language. The app is also available in Arabic, Bengali, Chinese (Simplified
and Traditional), French, German, Hindi, Indonesian, Japanese, Korean, Portuguese (Brazil and
Portugal), Russian, Spanish, Turkish, Ukrainian and Vietnamese, with regional variants for
`es-rES`, `bn-rIN`, `fr-rCA`, `de-rCH`, `ar-rSA` and `ar-rEG`.

Several translations are **AI-generated** and may contain inaccuracies. Native speakers are
encouraged to review them and submit corrections through GitHub pull requests. See
[TRANSLATIONS.md](TRANSLATIONS.md) for the language table with verification status.

## ➰ Feedback and Support

An app is never perfect — there may be issues here and there that were not caught. If you encounter
any issues, have suggestions for new features, or just want to share your thoughts, please do not
hesitate to reach out by creating a new [Issue](https://github.com/tuuhin/RecorderApp/issues) on
GitHub. Your feedback is invaluable!

Lossless recording with `FLAC` and `WAV` is relatively new — please try it out and report any
performance issues or crashes by [opening an issue](https://github.com/tuuhin/RecorderApp/issues).

## 📄 License

This project is licensed under the **MIT License**. See [LICENCE](LICENCE) for the full text.
Copyright © 2024-2027 Tuhin Bhowmick.

#### Icon credits

The onboarding collage illustrations (`ic_illus_*`) use the
[Solar icon set](https://icon-sets.iconify.design/solar/) by 480 Design, licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), sourced via [Iconify](https://iconify.design).
