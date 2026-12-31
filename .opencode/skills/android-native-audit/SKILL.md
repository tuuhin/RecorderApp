---
name: android-native-audit
description: Full native-code rundown for RecorderApp — inventories every module that builds or ships a .so, measures stripped vs pre-strip sizes, export surface and 16 KB alignment, audits the JNI boundary for security defects, and reports the overall native footprint with prioritized size-reduction fixes. Use when asked how big the native code is, to audit/review a native module, to investigate APK bloat from native libraries, to verify 16 KB page compliance, after editing CMakeLists.txt or anything under src/main/cpp, or when adding a native dependency or changing ndkVersion/abiFilters.
---

# Native module audit

Produce a repeatable, evidence-based rundown of the project's native surface: what builds it, what
it ships, how big it is, and what to fix. Everything here is read-only by default — report first,
patches second, and only when the user asks.

Load these two skills before starting; the checklists below are the project-specific application of
them:

- `android-jni-ndk` — packaging, strip pipeline, 16 KB pages, ABI filters, `.so` slimming
- `android-jni-security` — bounds checks, JNI refs/exceptions, fd handling, secrets

## Native map for this repo

| Owner                       | Build system                                                 | Libraries                                                                                             | Kotlin entry points                                                                |
|-----------------------------|--------------------------------------------------------------|-------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------|
| `:data:recorder-native`     | CMake 3.22.1, Oboe 1.11.0 + libFLAC 1.5.0 via `FetchContent` | `libflac_recorder.so`, `libwav_recorder.so`                                                           | `CustomRecorder`, `FlacAudioRecorder`, `WavAudioRecorder`, `encoders/*FileEncoder` |
| `:data:compression`         | CMake 3.22.1, LZ4 v1.10.0 via `FetchContent`                 | `liblz4_compression.so`                                                                               | `LZ4NativeCompression` (`@FastNative`, direct `ByteBuffer`)                        |
| `:data:transcribe-native`   | CMake 3.22.1 + sherpa-onnx prebuilts                         | `libnative_zipformer.so`, `libnative_vad.so`, `libnative_punctuations.so`, shared `libonnxruntime.so` | `NativeZipFormer`, `NativeVAD`, `NativePunctuationWriter`                          |
| `:data:speech-enhancements` | CMake 3.22.1 + ONNX Runtime 1.28.2 via `FetchContent`        | `libspeech_enhancement.so`, `libonnxruntime.so`                                                       | `ClearSpeechEnhancerImpl`                                                          |
| `:data:transcribe`          | Kotlin only (no native build, ships no `.so`)                | none                                                                                                  | consumes `:data:transcribe-native`                                                 |
| Platform/AndroidX           | AARs                                                         | `libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`                                      | none                                                                               |

Shared build conventions already in place — verify they still hold, do not "re-add" them:

- `ndkVersion = libs.versions.android.ndk` in `app`, `data:recorder-native`, `data:compression`,
  `data:transcribe-native`, `data:speech-enhancements` (currently NDK 30.0.16248370, minSdk 29).
- `configure_native_target()` in each module's `cmake/Config.cmake`: `-Wall -Wextra -Wpedantic`,
  hidden visibility, `-Wl,--gc-sections -Wl,--exclude-libs,ALL`, per-target ThinLTO.
- `CMAKE_C(XX)_LINK_OPTIONS_IPO = -flto=thin` — required, the NDK/CMake 3.22 combination otherwise
  injects the removed gold linker (see `android-jni-ndk` anti-patterns).
- `data/recorder-native/src/main/keepRules/rules.keep` and
  `data/transcribe-native/consumer-rules.keep` keep native method names and JNI-instantiated model
  classes for R8.
- `:data:transcribe-native` and `:data:speech-enhancements` both package `libonnxruntime.so`; the
  `packaging.jniLibs.pickFirsts` rule in `:data:transcribe-native` keeps a single copy in the app.

## Workflow

### 1. Inventory

Find the native surface from scratch so stale assumptions get caught:

```bash
rg -n 'externalNativeBuild' --glob '*.kts'
rg -n 'System.loadLibrary|external fun' --glob '*.kt'
rg -n 'FetchContent_Declare|GIT_TAG' --glob 'CMakeLists.txt' --glob '*.cmake'
find . -path '*/src/main/cpp/*' -name 'CMakeLists.txt' -not -path '*/build/*'
find . -name 'jniLibs' -not -path '*/build/*'
```

Confirm every `System.loadLibrary("<name>")` has a matching `add_library(<name> SHARED ...)` and a
`keepRules` entry, and that `app` has no `abiFilters` of its own — library-level `ndk { abiFilters }`
does **not** restrict what the app packages.

### 2. Measure

```bash
.opencode/skills/android-native-audit/scripts/native_size_report.sh
.opencode/skills/android-native-audit/scripts/native_size_report.sh --out .scratch/reports/native/native-report.md
.opencode/skills/android-native-audit/scripts/native_size_report.sh --baseline .opencode/skills/android-native-audit/references/baseline.tsv
.opencode/skills/android-native-audit/scripts/native_size_report.sh --build --out .scratch/reports/native/native-report.md
```

The script reads existing intermediates only. `--build` runs `mergeReleaseNativeLibs` per native
module plus `:app:assembleRelease` — ask before using it, it needs network for `FetchContent`:

```bash
./gradlew :data:recorder-native:mergeReleaseNativeLibs :data:compression:mergeReleaseNativeLibs
./gradlew :data:transcribe-native:mergeReleaseNativeLibs :data:speech-enhancements:mergeReleaseNativeLibs
./gradlew :app:assembleRelease
```

It reports, in markdown or `--json`:

- APK size, native bytes in the APK and their share, ABI folder count
- per module / library / ABI: stripped size, pre-strip size, debug-info share, dynamic export count,
  JNI export count, min `LOAD` alignment (16 KB gate)
- every shipped `.so` from the APK with its packaging mode (`Stored` = uncompressed → download size
  equals file size)
- per-ABI native totals
- delta vs a saved baseline, flagging growth beyond `--regression-pct` (default 5)

Cross-check anything surprising with the NDK tools directly:

```bash
BIN=$HOME/Library/Android/sdk/ndk/30.0.16248370/toolchains/llvm/prebuilt/darwin-x86_64/bin
"$BIN/llvm-size" -A libflac_recorder.so          # .text/.rodata/.data breakdown
"$BIN/llvm-nm" -D --defined-only libflac_recorder.so | wc -l
"$BIN/llvm-readelf" -lW libflac_recorder.so | awk '/LOAD/ {print $NF}'   # must be >= 0x4000
unzip -lv app/build/outputs/apk/release/app-release.apk | grep '\.so'
```

### 3. NDK / packaging review

| Check                  | How                                       | Expected                                | If it fails                                                                            |
|------------------------|-------------------------------------------|-----------------------------------------|----------------------------------------------------------------------------------------|
| Strip pipeline ran     | stripped size ≪ pre-strip size per lib    | pre-strip dominated by `.debug_*`       | strip task skipped: pin `ndkVersion` on the producing module **and** `app`             |
| 16 KB pages            | min `LOAD` align per `.so`                | `>= 0x4000`                             | NDK < r27 or custom linker flags missing `-Wl,-z,max-page-size=16384`                  |
| Export surface         | `llvm-nm -D --defined-only \| wc -l`      | tens, all `Java_*`                      | missing `-fvisibility=hidden` / `--exclude-libs,ALL` (hide `JNIEXPORT` should survive) |
| ABI set                | APK `lib/` folders                        | `arm64-v8a` (+ `armeabi-v7a` if wanted) | dead ABIs from transitive AARs; filter at app level                                    |
| Static duplication     | same static deps linked into sibling libs | each lib self-contained but small       | merge libs or switch to `c++_shared`                                                   |
| `FetchContent` pinning | `GIT_TAG` values                          | version tags; note they are mutable     | prefer commit SHAs for reproducibility                                                 |
| Native symbols in CI   | `.github/workflows/android_build_ci.yaml` | `.symbols.zip` archived / uploaded      | crash symbolication will be impossible                                                 |
| Packaging              | `unzip -lv` method column                 | `Stored` (good — mmap, no extract)      | never set `extractNativeLibs="true"`                                                   |

### 4. JNI boundary review

Read each Kotlin `external fun` together with its C++ symbol — the pair is the unit of review.

| Check                      | Look for                                                                                                                                                                                                                                           |
|----------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Validation lives in Kotlin | `external` declared `private`, public wrapper enforces non-empty + max size                                                                                                                                                                        |
| Bounds                     | `env->GetArrayLength` vs the `jint length` argument re-checked in C++; `GetDirectBufferAddress` + `GetDirectBufferCapacity` + position/limit sanity                                                                                                |
| Release pairs              | `GetByteArrayElements` → `ReleaseByteArrayElements` (`JNI_ABORT` when read-only), `GetStringUTFChars` → `ReleaseStringUTFChars`                                                                                                                    |
| Exceptions                 | `env->ExceptionCheck()` after every fallible JNI call; no JNI calls while pending; C++ exceptions caught and translated (`jni_commons::translateCurrentException`, `recorder_jni::translateCurrentException`) and never allowed across `JNIEXPORT` |
| Handles                    | `jlong` handles validated before use; `0` means closed; `close()` is idempotent; no use-after-free on concurrent `finish()`/`abort()`                                                                                                              |
| File I/O                   | Kotlin opens `ParcelFileDescriptor` and passes `pfd.fd` inside `.use { }`; C++ must not `close(fd)` or retain it                                                                                                                                   |
| Threads/refs               | no cached `JNIEnv*`; `NewGlobalRef`/`DeleteGlobalRef` paired; callbacks from native threads attach/detach                                                                                                                                          |
| Secrets                    | no keys/salts in C++ source or CMake caches                                                                                                                                                                                                        |
| Reachability               | every JNI-backed class/method survives R8 (`keepRules`)                                                                                                                                                                                            |

When reporting a defect, quote file:line for both the Kotlin and C++ side, and give the minimal fix
pattern from `android-jni-security`.

### 5. Report and recommend

Write to `.scratch/reports/native/native-report.md` (gitignored) unless the user asks for a tracked path. Structure:

1. **Headline** — APK size, native bytes and share, ABI count, in-repo lib totals, worst offender.
2. **Size table** — module / library / ABI / stripped / pre-strip / exports / 16 KB, straight from the script.
3. **Third-party `.so` table** — name, size, ABI coverage, whether it is actually reachable on that ABI.
4. **Findings** — numbered, each with evidence (command + output) and severity.
5. **Recommendations** — ranked by bytes saved per unit of risk; state the expected saving and the
   command that verifies it afterwards.
6. **Baseline** — the `--write-baseline` command so the next run can diff.

Savings estimates must come from measured data (`llvm-size -A`, `--json` totals), never guessed.

## Recommendation playbook

Ranked by impact for this project. Verify each against a fresh `assembleRelease` before claiming a win.

1. **Ship only real ABIs.** `app` has no `abiFilters`, so every ABI folder present in a dependency
   ends up in the APK. The speech modules are ARM-only (`armeabi-v7a`, `arm64-v8a`); check the other
   `.so` against the ABIs you actually support and filter at the app level. Library-level `abiFilters`
   does not constrain app packaging.
2. **Right-size the on-device speech runtime.** Speech models are downloaded at runtime, not bundled.
   What ships is `libonnxruntime.so`, shared by `:data:speech-enhancements` and
   `:data:transcribe-native` through the `pickFirsts` rule — verify exactly one copy survives and that
   both modules pin the same ORT version.
3. **Collapse duplicated static runtimes.** `libflac_recorder` and `libwav_recorder` both link
   `recorder_common` → Oboe, and each statically embeds Oboe + `libc++_static`. Merging the two into
   one `librecorder.so` (or linking `c++_shared`) removes the duplicate; confirm the saving with
   `llvm-size -A` on both before and after.
4. **Keep the strip pipeline honest.** Pre-strip sizes are ~9–20× the shipped size; a "suspiciously
   large" APK almost always means unstripped libs. Check `merged_native_libs` vs
   `stripped_native_libs` rather than reasoning about CMake flags.
5. **Archive native symbols in CI.** Upload `.symbols.zip` from the release build (or use Play's
   symbol upload) so tombstones from `libflac_recorder`, `libnative_*` and `libspeech_enhancement` can
   be symbolicated with `ndk-stack`.
6. **Prefer batching over chatty JNI.** `@FastNative` is already used in `LZ4NativeCompression` and
   direct `ByteBuffer`s avoid per-element transitions — keep new APIs coarse (one call per block).

## Guardrails

- Audit is read-only: never edit `CMakeLists.txt`, cpp sources, or Gradle files unless asked; propose
  a diff instead.
- No Gradle runs (especially `--build`) without user consent — `FetchContent` needs network and a
  full `assembleRelease` is slow.
- Reports go to `.scratch/` by default; do not add generated reports to git.
- Do not touch `data/recorder-native/.cxx` or other build caches.
- Quote measured numbers with the command that produced them; keep "expected" and "measured"
  separate.

## References

- `references/baseline.md` — the measured baseline (2026-11-29), expected invariants, and how to
  refresh it after an accepted size change.
- `scripts/native_size_report.sh` — the measurement tool (`--help` for flags).
