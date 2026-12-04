# Native size baseline

Measured 2026-11-29 on a local `assembleRelease` (NDK 30.0.16248370, AGP 9, minSdk 29).

> [!NOTE]
> This snapshot predates the Vosk → native ZipFormer migration (2026-12-03). The in-repo
> per-module numbers below still match, but `libvosk.so`/JNA rows, the ABI totals and the headline
> no longer describe the shipped APK: `:data:transcribe` now ships no `.so`, while
> `:data:transcribe-native` (`libnative_zipformer`, `libnative_vad`, `libnative_punctuations`) and
> `:data:speech-enhancements` do. Refresh with a release build before quoting APK-level numbers.

Regenerate with:

```bash
.opencode/skills/android-native-audit/scripts/native_size_report.sh --write-baseline \
  .opencode/skills/android-native-audit/references/baseline.tsv
```

`baseline.tsv` holds the per-module stripped sizes used for `--baseline` diffs. Refresh it only after
an accepted size change, in the same commit as the change.

## Headline

| Metric                                 | Value                                                                        |
|----------------------------------------|------------------------------------------------------------------------------|
| Release APK                            | 51.86 MB                                                                     |
| Native bytes in APK                    | 43.10 MB (83.1%)                                                             |
| ABI folders shipped                    | 7 (`arm64-v8a`, `armeabi-v7a`, `armeabi`, `x86`, `x86_64`, `mips`, `mips64`) |
| In-repo native libs (stripped, arm64)  | 1.12 MB                                                                      |
| In-repo native libs (pre-strip, arm64) | 16.57 MB                                                                     |

Native was the APK's dominant cost, and ~85% of it was `libvosk.so` at the time of measurement (removed on 2026-12-03).
In-repo code is a small slice of the total but is the part this repo
actually controls.

## Per module (arm64-v8a)

| Module                  | Library                 | Stripped | Pre-strip | Exports | JNI exports | 16 KB          |
|-------------------------|-------------------------|----------|-----------|---------|-------------|----------------|
| `:data:recorder-native` | `libflac_recorder.so`   | 568 KB   | 8.00 MB   | 19      | 19          | yes (`0x4000`) |
| `:data:recorder-native` | `libwav_recorder.so`    | 433 KB   | 7.28 MB   | 19      | 19          | yes (`0x4000`) |
| `:data:compression`     | `liblz4_compression.so` | 144 KB   | 1.29 MB   | 2       | 2           | yes (`0x4000`) |

Debug info accounts for 89–94% of the pre-strip size: a stripped/unstripped ratio outside ~5–20×
means the strip task is not running.

## Per ABI (native bytes in the APK)

| ABI           | Native bytes |
|---------------|--------------|
| `arm64-v8a`   | 10.87 MB     |
| `armeabi-v7a` | 9.41 MB      |
| `x86`         | 11.25 MB     |
| `x86_64`      | 11.18 MB     |
| `armeabi`     | 124 KB       |
| `mips`        | 127 KB       |
| `mips64`      | 147 KB       |

`armeabi`, `mips`, and `mips64` contained only JNA's `libjnidispatch.so` and were dead weight; they
disappeared with the Vosk removal. `x86`/`x86_64` existed for emulator and Chromebook runs. The app
still sets no `abiFilters` — re-measure the `lib/` folders in the current APK.

## Third-party `.so` (arm64, 2026-11-29 snapshot)

| Library                          | Size    | Source             | Notes                                                                  |
|----------------------------------|---------|--------------------|------------------------------------------------------------------------|
| `libvosk.so`                     | 9.58 MB | `vosk-android`     | **removed 2026-12-03**                                                 |
| `libjnidispatch.so`              | 162 KB  | JNA (transitive)   | **removed with Vosk**; also shipped `armeabi`/`mips`/`mips64` variants |
| `libandroidx.graphics.path.so`   | 10 KB   | AndroidX           | negligible                                                             |
| `libdatastore_shared_counter.so` | 10 KB   | AndroidX DataStore | negligible                                                             |

Re-measure for `libonnxruntime.so`, `libnative_*` and `libspeech_enhancement` after the migration.

## Invariants to assert on every run

- Every in-repo `.so` reports min `LOAD` alignment `>= 0x4000`.
- Export count equals JNI export count (no leaked third-party symbols).
- Stripped size < pre-strip size for all libraries.
- No `.so` grows more than 5% without an explanation; the script flags this against `baseline.tsv`.
- `.so` entries in the APK stay `Stored` (uncompressed) so they can be `mmap`ed.
