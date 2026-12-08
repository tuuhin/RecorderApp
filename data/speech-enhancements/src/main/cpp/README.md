# Speech enhancement (DeepFilterNet 3, native)

Native C++20 implementation of the DeepFilterNet 3 DSP pipeline, ONNX Runtime inference
and streaming engine. The Android module builds `libspeech_enhancement.so`; the DSP and
enhancer layers are platform independent and are unit tested on a desktop host.

Upstream references (studied behaviour, not translated line by line):

| Upstream file                             | Used for                                                               |
|-------------------------------------------|------------------------------------------------------------------------|
| `libDF/src/lib.rs`                        | STFT/ISTFT, Vorbis window, ERB filterbank, features, post filter       |
| `libDF/src/tract.rs`                      | streaming orchestration, rolling buffers, deep filtering, stage gating |
| `DeepFilterNet/df/config.py`              | `config.ini` parameters and defaults                                   |
| `DeepFilterNet/df/deepfilternet3.py`      | encoder/decoder architecture and tensor layouts                        |
| `DeepFilterNet/df/enhance.py`, `df/io.py` | offline pipeline, PCM16 conventions, resampling                        |

## Layout

```text
src/main/cpp/
├── CMakeLists.txt            single project: Android entry point and host test build
├── cmake/Config.cmake        PFFFT, ONNX Runtime, GoogleTest + target setup
├── dsp/                      signal processing, no Android / JNI / ONNX
│   ├── include/              audio_frame, window, stft, istft, fft,
│   │                         erb, dsp_features, deep_filter, resampler
│   ├── src/
│   └── test/                 GoogleTest suites + reference vectors
├── enhancer_core/            DeepFilterNet 3 orchestration
│   ├── include/              enhancer_config, enhancer_state, enhancer_session,
│   │                         model_config, onnx_backend, deepfilter_engine
│   ├── src/
│   └── test/                 orchestration, streaming, ONNX and end-to-end suites
├── enhancer_jni/             Android JNI bridge (JNI-aware target) + manager
│   ├── include/              enhancer_jni, jni_utils (recorder-native copy),
│   │                         speech_enhancer_manager
│   ├── src/                  enhancer_jni, speech_enhancer_manager, enhancer_jni_interop
│   └── test/                 host tests for the streaming manager (stub and real graphs)
│                             and the on-device smoke tests
└── test/support/             shared fixtures (reference loader, stub runner)
└── (see onnx-tooling/ at the module root for the Python model-preparation tooling)
```

Every layer owns its own `include/`, `src/` and `test/`; test cases are not collected in a
single top-level package. Only module-independent fixtures live in `test/support/`.

The Python model tooling lives outside the source tree, in
`data/speech-enhancements/onnx-tooling/` (graph preparation and the streaming reference).

`dsp_features.h` carries the module prefix on purpose: as a bare `features.h` it shadowed the
system `<features.h>` that libc++ includes, which broke the Android build.

Two library targets keep the ONNX dependency isolated:

* `dfn_enhancer_core` — pipeline, streaming state, session. No ONNX Runtime.
* `dfn_enhancer_onnx` — `onnx_backend_runner` (only built when ONNX Runtime is available).

`speech_enhancement` (JNI) links both, plus `dsp`.

## Processing pipeline

Per hop (`hop_size` = 480 samples, 48 kHz):

1. STFT (Vorbis window, 960-point real FFT via PFFFT), analysis normalization `2·hop/N²`.
2. ERB features (32 bands, dB, exponential mean normalization, α = 0.99) and normalized
   complex features for the first 96 bins.
3. Encoder → local SNR, embedding, encoder taps, DF input features.
4. Stage selection from the local SNR (libDF defaults): `< -10 dB` zero mask,
   `> 30 dB` bypass, `> 20 dB` ERB gains only, otherwise ERB gains + deep filtering.
5. Deep filtering of the first 96 bins over 5 frames; optional post filter and attenuation
   limit.
6. ISTFT with overlap-add.

The output is delayed by `latency_samples()` = `lookahead·hop + (fft − hop)` = **1440
samples (30 ms)**. `EnhancerSession::flush()` pads the tail so an offline stream can be
delay-compensated.

### Multi-frame calls

`EnhancerOptions::frames_per_call` (default `1`, i.e. the per-hop pipeline above) makes the
engine analyse and encode `T` hops together, so each graph costs one call per chunk instead of
one per hop: at `T = 5` the ~8.6 MB of weights are streamed once per 50 ms instead of once per
10 ms. `model_runner` exposes `run_encoder_frames` / `run_erb_decoder_frames` /
`run_df_decoder_frames`; their defaults loop the per-frame entry points, so batching never
changes a result. `onnx_backend_runner` does not override them yet (the multi-frame graphs do
not exist, see the TODO in `onnx_backend.h`), so at the moment `T > 1` only changes the
chunking schedule — the per-frame `Run()` count is still the same and there is no speed-up to
be had until the graphs land.

Everything else stays frame-exact: the rolling windows, the feature normalization and the
recurrent states advance one hop at a time, and the decoders are only called for the frames
whose stage needs them (one call per consecutive run). `process_frames` therefore produces
byte-identical audio to `process_frame`, and `process`/`flush` stay chunk-size agnostic.

`EnhancerSession` buffers `frames_per_call` hops before it emits, which adds `(T − 1)·hop`
samples to `latency_samples()` (`1440 + (T − 1)·480`). The session emits that delay as a
silence prefix, so the reported latency is still a constant leading drop and the drain is
exact. `flush()` rounds the stream up to whole `T`-hop chunks and then pushes the usual three
tail hops.

`EnhancerOptions::progressive_ramp` (default on, inert at `T = 1`) starts a stream with 1- and
2-hop chunks before switching to the steady `T`-hop chunks (`1 → 2 → T`, reset by
`EnhancerSession::reset()`), so the first hop is enhanced as soon as it arrives. It only
changes the model-call schedule: the concatenated output is identical with and without it.

## Models

The graphs from `models/DeepFilterNet3_onnx.tar.gz` cannot be used frame by frame as
shipped (their GRU state resets on every `Run()` and their causal convolutions rely on
zero padding). `onnx-tooling/prepare_models.py` derives streaming graphs with explicit
recurrent state inputs/outputs and per-frame outputs, and verifies them against the
originals (bit-exact on ONNX Runtime):

```bash
python onnx-tooling/prepare_models.py --model-dir <enc/erb_dec/df_dec .onnx> --out-dir <out>
```

The converted streaming graphs are redistributed on Hugging Face at
[`tuuhin/deepfilternet3-onnx`](https://huggingface.co/tuuhin/deepfilternet3-onnx)
(`config.ini`, `enc.onnx`, `erb_dec.onnx`, `df_dec.onnx`; dual-licensed MIT / Apache-2.0,
with provenance in that repository's `NOTICE`). The app downloads them at runtime: the exact
URLs, sizes and SHA-256 checksums live in `src/main/assets/models.json`. `SpeechModelReader`
checks the installed files against that manifest (present / valid / corrupted) and
`SpeechModelDownloaderImpl` fetches and verifies them before installing under `filesDir`.

`onnx-tooling/reference_streaming.py` implements the same pipeline in Python and is the
executable specification for the C++ engine; it reproduces the official offline `enhance()`
output up to the documented algorithmic delay (RMS error −33 dB relative to the signal).

## Testing

```bash
# DSP + orchestration suites (no ONNX Runtime required)
cmake -S src/main/cpp -B build/dfn-tests -DCMAKE_BUILD_TYPE=Release -DDFN_BUILD_TESTS=ON
cmake --build build/dfn-tests -j
ctest --test-dir build/dfn-tests --output-on-failure
```

Optional ONNX Runtime and end-to-end tests:

```bash
cmake -S src/main/cpp -B build/dfn-tests -DDFN_BUILD_TESTS=ON \
  -DDFN_ONNXRUNTIME_ROOT=<ORT host distribution> \
  -DDFN_TEST_MODEL_DIR=<prepared models> \
  -DDFN_TEST_MANAGER_MODEL_DIR=<config.ini + enc.onnx + erb_dec.onnx + df_dec.onnx> \
  -DDFN_TEST_ENHANCER_DATA=<reference vectors and speech clips>
```

`dfn_jni_tests` (no ONNX Runtime required) runs the production `speech_enhancer_manager`
through a fake backend backed by `test::StubRunner` and covers the resampled paths: chunk
invariance, delay compensation, drain completeness and reset semantics at 16 kHz, 44.1 kHz,
48 kHz and the blend/preset variants.

`dfn_jni_onnx_tests` (needs `DFN_ONNXRUNTIME_ROOT` and the manager model directory) enhances
the same speech content at 48 kHz and at 44.1 / 22.05 / 16 kHz and asserts that the resampled
results match enhancing at 48 kHz and resampling afterwards. It looks for
`speech48.wav` (mono, 48 kHz, PCM16) in `DFN_TEST_ENHANCER_DATA` and skips when the clip or
the models are missing.

Reference vectors are not checked in (see `.gitignore`); generate them with
`onnx-tooling/generate_reference.py` (uses the official `libdf`). Tests that need them
skip automatically when the files are absent.

The Kotlin instrumentation tests read their model graphs and audio clips from
`src/androidTest/assets/` (also gitignored). Populate that folder once with the module-level
script — it downloads the official upstream graphs (pinned commit, SHA-256 verified), converts
them to streaming graphs through an ephemeral `uv` environment, and fetches the Valentini
speech clips:

```bash
./build_tests_assets.sh          # add --force to re-download / re-convert
```

`SpeechEnhancementQualityTests` and `ActualSpeechEnhancerTests` run at the model rate, while
`ResampledRateEnhancerTests` enhances the same clips resampled with ffmpeg to every standard
rate (8 k, 11.025 k, 12 k, 16 k, 22.05 k, 24 k, 32 k, 44.1 k, 88.2 k and 96 k — written to
`test_audio_<rate>`/`clear_audio_<rate>` by the script) and asserts that each result matches
the 48 kHz result resampled down and keeps the same SI-SDR against the clean reference. That
suite is the on-device guard for the resampling mirror (both resamplers, blend alignment and
the drains). The DSP layer sweeps every rate from 8 kHz to 96 kHz in its own unit test. The
script can also emit the 48 kHz input for the native manager tests:

```bash
./build_tests_assets.sh --host-test-data ../build/dfn-test-data
```

## Android build

```bash
./gradlew :data:speech-enhancements:externalNativeBuildRelease
```

PFFFT v1.3.1 is fetched with `FetchContent` and uses NEON on ARM ABIs and SSE on x86 (selected per ABI by PFFFT's own
probe; nothing is forced). ONNX Runtime 1.28.2 is fetched
as the official `onnxruntime-android` AAR from Maven Central, checksum-verified, and
imported per ABI; the AAR ships `arm64-v8a`, `armeabi-v7a`, `x86` and `x86_64`.

Android JNI linking enables `--gc-sections`, `--exclude-libs,ALL`, ThinLTO, hidden visibility
and `--icf=safe`. The latter folds identical functions only when their addresses are not
observable; it is enabled only for Android/ELF, not host builds. Do not copy speed-oriented
flags such as `-O3` or loop unrolling without measuring the packaged release libraries: the
ONNX Runtime `.so` is prebuilt and cannot be reduced by these target-local options.

## Status

Implemented: DSP foundation, feature extraction, deep filtering, resampling, model
configuration, ONNX backend, streaming engine, session lifecycle, and the JNI bridge.
The bridge is the recorder-native shape: `enhancer_jni_interop.cpp` contains nothing but
the `Java_…` entry points, and each one unwraps a handle, calls a single
`speech_enhancer_manager` method and translates a thrown error into a Java exception. A
handle owns a heap `std::shared_ptr<SM>` (all state per instance, nothing static), so
managers can be shared with other native owners and die when the last reference goes. The
Kotlin wrapper is `ClearSpeechEnhancerImpl` over `ClearSpeechEnhancer`.

Each `process()` call feeds one chunk of any size and emits the enhanced samples that are
ready, so the concatenated output across the stream is sample-aligned with the input;
`finish()` flushes the tail so the stream's total output equals its total input. `reset()`
clears all stream state and is idempotent, so it works at any point in the instance's life.

## Tuning the output

Every knob lives in `EnhanceOptions` (Kotlin, supplied per `process`/`finish` call). The
engine's own defaults sit in `enhancer_config.h`; the Kotlin layer overrides `postFilterBeta`
to `0.02`. Defaults below are the Kotlin defaults.

| Option                      | Default       | What it holds                                                                                                                                                                    | Effect of changing it                                                                                                                                                                     |
|-----------------------------|---------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `blending.strength`         | `1.0`         | Linear blend of the model output (`1.0`) against the original input (`0.0`).                                                                                                     | Lower keeps more of the original: less denoising, but fewer suppression artifacts. `0.0` is a passthrough, `0.7` is a mild "half-enhanced" sound.                                         |
| `blending.adaptive`         | `false`       | Per-frame blend driven by the engine's local-SNR estimate: noisy frames keep the full model output, already-clean frames fade back to the input. `strength` becomes the ceiling. | `true` protects clean speech from over-suppression (the model otherwise costs up to ~10 dB of SNR on clean clips) without giving up denoising on noisy ones.                              |
| `tuning.postFilterBeta`     | `0.02`        | Valin post-filter strength applied after the mask/deep-filter stages; `0.0` disables it.                                                                                         | Larger suppresses residual "musical" noise more but can dull S/T/F consonants; `0.0` leaves the raw mask output.                                                                          |
| `tuning.attenuationLimitDb` | `100.0` (off) | Caps how far the residual noise may be attenuated below the input; the output is mixed back toward the input so the cap is never exceeded.                                       | Lower (e.g. `15`–`20`) keeps more of the original background but removes the hard gating/pumping that can sound "distorted"; `>= 100.0` disables the cap (full suppression, most gating). |

Engine-only knobs (`EnhancerOptions` in `enhancer_config.h`, not exposed to Kotlin):

* `min_db_thresh` (`-10` dB) — frames below this local SNR get a zero mask (silence). Raising it silences more.
* `max_db_erb_thresh` (`30` dB) — frames above this bypass enhancement entirely.
* `max_db_df_thresh` (`20` dB) — frames above this apply ERB gains only; others apply ERB gains + deep filtering.
* `enable_erb_stage` / `enable_df_stage` (`true`) — turn a stage off, for debugging.
* `frames_per_call` (`1`) / `progressive_ramp` (`true`) — hops per inference call and the
  `1 → 2 → T` startup ramp; see *Multi-frame calls* above.
* `intra_op_threads` / `inter_op_threads` (`1`), `use_nnapi` (`false`) — ONNX Runtime threading and NNAPI.

Adaptive-blend constants (`speech_enhancer_manager.cpp`): `kAdaptiveFullDb` (`5`),
`kAdaptiveFloorDb` (`20`), `kAdaptiveFloorStrength` (`0.15`), `kAdaptiveSpeechGateDb` (`15`) and
`kReferenceReleaseDbPerFrame` (`0.05`). They shape the SNR→blend curve and how fast the running
speech-reference estimate releases.

There is no setting that removes all background and also leaves the speech untouched: the
suppression character is a property of the model. Aggressive settings (attenuation limit off,
`strength = 1.0`) clean hard but gate/pump; gentle settings keep more noise.

## Benchmarking

`dfn_benchmark` (`benchmark/`) is a **host-only** executable built on
[Google Benchmark](https://github.com/google/benchmark): it needs a desktop ONNX Runtime
distribution and is never part of the Android build. CMake only creates the target when
`DFN_BUILD_TESTS=ON` and the `onnxruntime` imported target exists, i.e. the same gate as
`dfn_onnx_tests`.

It drives the production `speech_enhancer_manager` exactly like the JNI bridge (`prepare` →
`stream_process` → `stream_finish`) over a WAV file, so it measures the real DSP + inference
path, not a synthetic loop.

```
benchmark/
├── CMakeLists.txt
├── include/dfn/benchmark/
│   ├── args.h       # dfn flags; everything else is forwarded to Google Benchmark
│   ├── peak_rss.h   # getrusage helper Google Benchmark does not provide
│   ├── pipeline.h   # chunk modes and one prepare → process → finish pass
│   └── wav.h        # mono PCM16/float32 WAV reader
└── src/
    ├── args.cpp
    ├── main.cpp     # benchmark registration, counters, run
    ├── pipeline.cpp
    └── wav.cpp
```

```bash
cmake -S src/main/cpp -B build/dfn-host-benchmark -DCMAKE_BUILD_TYPE=Release -DDFN_BUILD_TESTS=ON \
  -DDFN_ONNXRUNTIME_ROOT=<ORT host distribution>      # include/ + lib/libonnxruntime.*
cmake --build build/dfn-host-benchmark --parallel 8

build/dfn-host-benchmark/benchmark/dfn_benchmark \
  --model-dir <config.ini + enc.onnx + erb_dec.onnx + df_dec.onnx> \
  --wav speech48.wav --passes 5 --json results.json
```

| Option          | Meaning                                                                                                  |
|-----------------|----------------------------------------------------------------------------------------------------------|
| `--model-dir`   | Directory with `config.ini`, `enc.onnx`, `erb_dec.onnx`, `df_dec.onnx`. `DFN_MODEL_DIR` is the fallback. |
| `--wav`         | Mono 16-bit PCM or 32-bit float WAV, any sample rate; the manager resamples internally.                  |
| `--passes`      | Warm iterations per chunking mode (default `3`).                                                         |
| `--frames`      | Frames per call (default `1`). **Recorded as context only** — the pipeline decodes one frame per call.   |
| `--profile`     | Accepted but not wired yet (see below).                                                                  |
| `--json <file>` | Shorthand for `--benchmark_out=<file> --benchmark_out_format=json`; the file is Google Benchmark JSON.   |

Any other flag is a Google Benchmark flag and is passed through untouched — `--benchmark_filter`,
`--benchmark_min_time`, `--benchmark_repetitions`, `--benchmark_format`, `--benchmark_out` all
work as documented upstream.

### What is measured

Two benchmarks are registered per chunking mode, `dfn/cold/<mode>` and `dfn/warm/<mode>`:

* `cold` runs **one** iteration on a fresh manager, so it includes the model load and the first
  ONNX Runtime allocations.
* `warm` runs `--passes` iterations and is what a long-lived playback instance pays.

Each iteration is a full `prepare()` → `stream_process()` → `stream_finish()` session. Two
chunking modes are measured: the whole file in one call and, at 48 kHz, 480-sample calls (one
hop) — the gap between them is the per-call overhead.

Google Benchmark supplies `real_time` and `cpu_time` per iteration plus its own statistics; the
only clock left in this repository is the one behind the `speed` counter. The dfn-specific
results ride along as counters, which appear in both the console table and the JSON:

| Counter           | Meaning                                                                                                                                        |
|-------------------|------------------------------------------------------------------------------------------------------------------------------------------------|
| `speed`           | Realtime factor as *audio seconds per wall second* (`12.3` is 12.3× faster than realtime).                                                     |
| `calls`           | `stream_process()` calls in one pass, `stream_finish()` excluded.                                                                              |
| `latency_samples` | Linear delay reported by the manager for the prepared rate.                                                                                    |
| `output_samples`  | Samples returned by the pass; must equal `input + latency`, see `drain_ok`.                                                                    |
| `drain_ok`        | `1` when the output length matches `input + latency`, `0` otherwise.                                                                           |
| `deterministic`   | `1` when every warm iteration produced bit-identical output.                                                                                   |
| `peak_rss_mb`     | `getrusage(RUSAGE_SELF).ru_maxrss`, normalised to MB; `context.peak_rss_unit` says whether the platform reported bytes (macOS) or KiB (Linux). |

ONNX Runtime session profiling is not plumbed through the stack yet (`speech_enhancer_manager`
builds `onnx_backend_runner::Options{}` and that struct has no profiling field), so `--profile`
prints `profiling not wired yet` and the run continues unchanged. Wiring it needs a profile-file
string on `onnx_backend_runner::Options` + `Ort::SessionOptions::EnableProfiling` before the
sessions are created, exposed on the manager.
