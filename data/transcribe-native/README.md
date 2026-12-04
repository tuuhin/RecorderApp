# transcribe-native

On-device speech transcription for RecorderApp, built on **sherpa-onnx 2.0.3**. The module exposes
three Kotlin classes — one per capability — and everything below them is C++ reached over JNI:

- `NativeVAD` — Silero voice-activity detection and speech segmentation.
- `NativeZipFormer` — streaming transducer ASR (zipformer and compatible families).
- `NativePunctuationWriter` — punctuation restoration (online and offline models).

No Vosk, no Whisper. The module bundles **no models**: the app downloads them at runtime (see
`src/main/cpp/cmake/OnnxConfig.cmake` for the native binaries, and the app's model catalog for the
ONNX weights).

## Layout

```
src/main/cpp/
├── CMakeLists.txt                 # entry point; per-target setup, IPO link-option fix, warnings
├── cmake/OnnxConfig.cmake         # FetchContent: sherpa-onnx 2.0.3 android package (SHA256 pinned)
├── native_vad/
│   ├── include/sherpa_vad.h           # thin wrapper over SherpaOnnxVoiceActivityDetector
│   ├── include/sherpa_vad_manager.h   # the instance registry
│   └── src/                           # sherpa_vad.cpp, sherpa_vad_manager.cpp, vad_onnx_jni.cpp
├── native_zip_former/
│   ├── include/onnx_zipformer.h       # stream wrapper: ProcessPCM / Reset
│   ├── include/zip_former_manager.h   # the instance registry
│   └── src/                           # onnx_zipformer.cpp, zip_former_manager.cpp, onnx_zipformer_jni.cpp
└── native_punctuations/
    ├── include/onnx_punctuations.h        # online (cnn_bilstm) / offline (ct_transformer)
    ├── include/punctuations_manager.h     # the instance registry
    └── src/                               # onnx_punctuations.cpp, punctuations_manager.cpp, native_punctuations_jni.cpp
```

Each native library builds one `.so` (`libnative_vad.so`, `libnative_zipformer.so`,
`libnative_punctuations.so`) and links the sherpa C API plus ONNX Runtime, both imported from the
pinned tarball.

## The API contract

All three wrappers follow the same shape: construct, `initialize(...)` (returns `false` instead of
throwing when the native side rejects the model), use, `close()`. Every wrapper is `AutoCloseable`
and `close()` is idempotent.

```
NativeVAD
  initialize(modelPath, sampleRate = 16_000, threshold = 0.5f, minSilenceSeconds = 0.5f,
             minSpeechSeconds = 0.25f, maxSpeechSeconds = 20f, numThreads = 1,
             bufferSeconds = 30f): Boolean
  processFrame(audioFrame: ShortArray): AndroidVADResult      # frames are chunked at 16k samples
  segments: Flow<AndroidVadSegment>                          # start/end Duration + FloatArray
  flushSpeechSegments(); resetState(); close(); isInitialized

NativeZipFormer
  initialize(encoderPath, decoderPath, joinerPath, tokensPath): Boolean
  processFrame(audioFrame: ShortArray): ZipFormerSegment?      # current hypothesis when it changed
  reset(): ZipFormerSegment?                                  # drains the tail of the segment
  close(); isInitialized

NativePunctuationWriter
  initialize(modelPath, vocabPath: String? = null, isOnline: Boolean = true): Boolean
  processText(inputText: String): String?                     # lowercases the input first
  close(); isInitialized
```

**Handle convention.** Native instances are opaque sequential ids minted by the per-library
registries and passed to Kotlin as `Long`. `-1` (`kInvalidHandle`) means "no instance"; valid ids
start at `1`. Kotlin therefore validates with `handle > 0`, never with a pointer cast. A stale,
reused, or forged id resolves to `nullptr` and the call is a no-op, so there is no use-after-free or
type confusion. Destroying erases the entry under the registry lock and releases the instance
outside it.

All three wrappers route native calls through one `withNativeHandle { handle -> … }` guard: it takes
a `ReentrantLock`, verifies the stored handle and the initialized flag, logs the failure, and throws
`TranscriptionHandleException` (an `IllegalStateException`) when the instance was never created or
was already released. Exception types are documented per method in the sections below.

**Configs cross the boundary as primitives**, not objects: the VAD takes eight arguments, the
punctuation writer takes `(modelPath, isOnline, vocabPath)`. Nothing is read with `GetFieldID`, so no
config class needs R8 keep rules.

**Classes the C++ instantiates with `FindClass`** (constructor signatures are part of the contract):

| Class                                                            | Constructor                |
|------------------------------------------------------------------|----------------------------|
| `com.eva.transcribe_native.models.JniZipFormerSegment`           | `(JLjava/lang/String;JJ)V` |
| `com.eva.transcribe_native.vad.JniVadSegment`                    | `(DD[F)V`                  |
| `com.eva.transcribe_native.punctuation.JniTextPunctuationResult` | `(Ljava/lang/String;Z)V`   |

### Why nothing here is `@FastNative`

`@FastNative` skips the thread-state transition around a native call, so ART requires the method to
never call back into managed code and never block. Every result-returning entry point here (`processNativeDirectBuffer`,
`popSpeechSegmentNative`, `processTextNative`) calls `NewObject` /
`NewStringUTF` to build its result, which is exactly a call back into managed code. The remaining
calls (`acceptPcmNative`, `flushNative`, …) run once per audio frame, not in a hot loop, so the
~80 ns saved per transition is irrelevant. All annotations were therefore removed; the module uses
plain JNI throughout.

## How inference works

### VAD (`native_vad`)

Silero VAD through `SherpaOnnxCreateVoiceActivityDetector`. Window size is derived from the sample
rate (256 at 8 kHz, 512 at 16 kHz); the detector buffers internally, so `processFrame` may pass
arbitrary chunk lengths (it chunks at 16k samples anyway) and `accept` returns whether speech is
detected *right now*. Completed speech segments accumulate in the detector's queue;
`popSpeechSegmentNative` drains them with their **absolute sample indices** (`int64_t` in the C API,
so long recordings do not wrap at 2³¹ samples). `flushNative` forces the pending tail out and
`resetNative` clears detector state, which also drops any queued segments.

### Zipformer (`native_zip_former`)

A single `OnlineRecognizer` + `OnlineStream` per instance: 16 kHz input, 80-dim fbank,
`modified_beam_search` with `max_active_paths = 4`, endpointing disabled because segmentation is
driven by the VAD instead. `model_type` is left empty so sherpa reads it from the encoder metadata;
that keeps the module compatible with the zipformer, zipformer2, conformer and lstm transducer
families the app's model catalog can download.

`processNativeDirectBuffer` reads the float samples in place from the direct buffer (address and
capacity validated), decodes until drained, and returns the current hypothesis only when it changed
since the last call. `resetNative` closes a segment: it drains the remaining frames, captures the
final hypothesis so the tail is not lost, and then calls `SherpaOnnxOnlineStreamReset`.

`InputFinished` is deliberately **not** called: sherpa's `OnlineStream::Reset()` never resets the
feature extractor, and the kaldi-native-fbank feature extractor rejects any audio after
`InputFinished`. Calling it once would make every following segment abort or go silent.

### Punctuation (`native_punctuations`)

Both sherpa punctuation models are supported. Online mode (`is_online = true`) uses the
`cnn_bilstm` model plus a BPE vocabulary; offline mode uses the `ct_transformer` model and needs no
vocabulary. The provider falls back to the input text when the model returns nothing, so a
punctuation failure never loses transcript text. The wrapper lowercases its input because the
English model expects lowercase.

## Build and dependencies

- **sherpa-onnx 2.0.3** prebuilt Android package is fetched by `FetchContent` and **pinned by
  SHA256** (`sherpa-onnx-v2.0.3-android.tar.bz2`). `c-api.h` / `cxx-api.h` are downloaded from the
  same release tag, so headers and binaries cannot drift. The imported targets
  `sherpa-onnx-c-api` and `onnxruntime` are packaged into the AAR automatically.
- **CMake 3.22.1 + NDK 30**: `CMAKE_C_LINK_OPTIONS_IPO` / `CMAKE_CXX_LINK_OPTIONS_IPO` must be
  `-flto=thin`. CMake's Clang module otherwise sets `-fuse-ld=gold`, which the NDK removed in r22;
  `check_ipo_supported()` cannot be used at all because its internal `try_compile` re-runs the
  Clang module and always links with gold. ThinLTO is therefore enabled per target for
  `Release` / `RelWithDebInfo` (`transcribe_configure_target`).
- Compile flags: `-O3`, `-fvisibility=hidden`, `-fvisibility-inlines-hidden`,
  `-fomit-frame-pointer`, `-funroll-loops`, plus `-march=armv8-a+fp16+dotprod` on arm64 and NEON
  flags on v7a. Warnings: `-Wall -Wextra -Wpedantic`. Link: `--gc-sections --exclude-libs,ALL`.
  The shipped libraries export only their JNI entry points (3 / 6 / 4 symbols).
- ABIs: `arm64-v8a`, `armeabi-v7a`. No x86/x86_64; this module targets physical ARM devices.
- 16 KB pages: every shipped `.so` (including the sherpa and ONNX Runtime prebuilts) has `LOAD`
  segments aligned at `0x4000` on arm64.
- JNI binding is **name-based**, so R8 keep rules live in **both** `src/main/keepRules/rules.keep`
  (module) and `consumer-rules.keep` (consumers): the three wrapper classes, the JNI-constructed
  model classes and their constructors. Dropping them surfaces as `UnsatisfiedLinkError` in a
  minified release build.

## JNI boundary rules the C++ enforces

- **Strings**: acquired and released one at a time, with a null check on every `GetStringUTFChars`.
  No UTF buffer stays pinned when a later acquisition fails, and no JNI function is called while an
  exception is pending.
- **Direct buffers**: `GetDirectBufferAddress` and `GetDirectBufferCapacity` are both validated
  (`sampleCount * sizeof(float) <= capacity`); invalid arguments throw `IllegalArgumentException`
  instead of silently returning.
- **Exceptions**: every entry point wraps C++ in `try/catch`; `std::invalid_argument` maps to
  `IllegalArgumentException`, everything else to `RuntimeException`. No C++ exception crosses the
  `JNIEXPORT` boundary.
- **Refs**: no `JNIEnv*`, `jobject`, or `jclass` is cached; results are local refs released before
  returning. No native threads call back into Java.
- **Paths**: model paths are app-private files handed to sherpa's C API, which only accepts paths (no descriptor
  variant); they are never taken from intents or shared storage.

## Testing

Three instrumented suites mirror the reference implementation (Whisper tests are intentionally not
ported):

| Test                          | Covers                                                                                                                                    |
|-------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------|
| `NativeVADTest`               | init-validation, unsupported sample rates, silence vs speech, streaming a WAV, segment draining via `segments`, reset, multiple instances |
| `NativeZipFormerTest`         | init/close, missing files, re-initialisation, empty/silent frames, reset returning the tail, multiple instances, WAV transcription        |
| `NativePunctuationWriterTest` | init validation, empty/valid input, repeated calls, close idempotence, re-initialisation, use-block, multiple instances                   |

All classes use `@RunWith(AndroidJUnit4::class)` and the module overrides the convention's
`HiltTestRunner` with the plain `androidx.test.runner.AndroidJUnitRunner` because it has no Hilt
graph.

The tests need model files that are **not committed**. Fetch them first:

```bash
./data/transcribe-native/build_test_scripts.sh   # or --force to re-download
```

That populates `src/androidTest/assets/` (gitignored):

```
vad/silero_vad.onnx
zip_former/{encoder,decoder,joiner}.onnx
zip_former/tokens.txt
punctuation/{model.int8.onnx,bpe.vocab}
test_wavs/{0,1}.wav
```

Then run:

```bash
./gradlew :data:transcribe-native:connectedDebugAndroidTest
```

## Shared ONNX Runtime (ORT)

Both this module and `:data:speech-enhancements` embed **ONNX Runtime** as a separate
`lib/<abi>/libonnxruntime.so`:

- `libsherpa-onnx-c-api.so` records `DT_NEEDED libonnxruntime.so`; the Android linker resolves it
  to the single file in the APK's `lib/<abi>/`.
- `libspeech_enhancement.so` does the same with its own ORT.

An APK has one flat `lib/<abi>/` directory, so two modules contributing the same file name collide
at merge time. AGP either fails the build or, with `packaging { jniLibs { pickFirsts } }`, silently
keeps one copy — and `pickFirsts` does **no version checking**.

That makes a version mismatch dangerous, not just wasteful: ORT's C++ API is not ABI-stable across
releases, so a library built against one version can fail to load (`cannot locate symbol`) or crash
when it runs against another. Before this was fixed, sherpa-onnx 2.0.3 bundled ORT **1.28.2** while
`:data:speech-enhancements` fetched **1.32.0** from Maven.

### What we do

- `:data:speech-enhancements` fetches the **same ORT artifact** sherpa-onnx v2.0.3 uses:
  `onnxruntime-android-1.28.2.zip` from `csukuangfj/onnxruntime-libs`, SHA256-pinned with the same
  URL and hash as sherpa's `cmake/onnxruntime-android-aarch64.cmake`. (Maven Central publishes
  ORT 1.28.0 but not the 1.28.2 patch, so the Maven AAR is no longer used for this pin.) The two
  `libonnxruntime.so` copies are byte-identical.
- Both modules declare `packaging { jniLibs { pickFirsts += "**/libonnxruntime.so" } }`, and the
  app module declares it as well. The app-level rule is the one that actually resolves the merge;
  the library-level rules document the intent and keep module-local packaging consistent.
- Result: exactly one `libonnxruntime.so` per ABI, and every consumer is linked against the same
  binary. Verify with:

  ```bash
  ./gradlew :app:assembleDebug
  unzip -l app/build/outputs/apk/debug/app-debug.apk | grep libonnxruntime.so   # one per ABI
  ```

  and smoke-test speech enhancement on a device after any ORT change (its models must be
  opset-compatible with 1.28.2).

Keep the two pins in sync when either side moves. Upstream sherpa-onnx pins ORT per release in
`cmake/onnxruntime-*.cmake` (v2.0.3 → 1.28.2); there is no runtime switch. Note that the
`:data:speech-enhancements` CMake variable is forced, so a version bump is not silently ignored by
a stale native cache.

### Future approaches

1. **Rebuild sherpa-onnx from source with static ORT (no shared ORT at all).**
   Upstream supports `BUILD_SHARED_LIBS=OFF`, which links ORT's `.a` archives into the C API/core
   (`cmake/onnxruntime-android-*-static.cmake`, prebuilt static zips are published at
   `csukuangfj/onnxruntime-libs` up to 1.31.0). Our three JNI libraries could link those archives
   directly. Caveat: static archives are copied into every shared object that links them, so the
   three current libraries would each embed ORT; to get one copy they must be merged into a single
   `libtranscribe.so`. That also removes the prebuilt `libsherpa-onnx-c-api.so` from the APK.
2. **Patch sherpa's CMake to allow "shared C API + static ORT".** The current static cmake files
   hard-error when `BUILD_SHARED_LIBS=ON`. Removing that check and including the static variant
   yields a self-contained `libsherpa-onnx-c-api.so` (ORT inside) — the ideal shape, at the cost of
   carrying a small maintained patch across sherpa upgrades.
3. **Follow upstream ORT bumps.** When a new sherpa-onnx release moves its ORT pin, bump
   `ONNXRUNTIME_ANDROID_VERSION` here/in speech-enhancements to the same version and re-verify.
4. **Single native ORT owner.** Longer term, one module (or a dedicated native dependency) can own
   ORT and expose it to the others, instead of every module shipping its own copy.

## Known limitations

- **No bundled models.** Everything is downloaded by the app at runtime; the asset-based
  `initFromAssets` entry point was removed on purpose.
- **ONNX Runtime is shared with `:data:speech-enhancements`.** See the section above for why the
  version is pinned and how `pickFirsts` keeps one copy.
- **Size.** `libonnxruntime.so` dominates (21.2 MB arm64 / 14.7 MB v7a); the three JNI libraries are
  ~72 KB each after stripping. ABI splits keep per-device downloads to a single ABI.
- **English-oriented defaults.** Online punctuation uses English models; other languages need their
  own model assets.
- **No x86/x86_64.** Emulator runs need a physical device (or adding those ABIs, which sherpa also
  ships).
