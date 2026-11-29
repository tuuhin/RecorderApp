# Native size baseline

Measured 2026-11-29 on a local `assembleRelease` (NDK 30.0.16248370, AGP 9, minSdk 29).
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

Native is the APK's dominant cost, and ~85% of it is `libvosk.so`. In-repo code is a small slice of
the total but is the part this repo actually controls.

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

`armeabi`, `mips`, and `mips64` contain only JNA's `libjnidispatch.so` and are dead weight. `x86` and
`x86_64` exist for emulator and Chromebook runs; the app sets no `abiFilters`, which is why all seven
folders appear — `:data:transcribe`'s library-level `abiFilters` does not constrain app packaging.

## Third-party `.so` (arm64)

| Library                          | Size    | Source             | Notes                                                     |
|----------------------------------|---------|--------------------|-----------------------------------------------------------|
| `libvosk.so`                     | 9.58 MB | `vosk-android`     | 85% of arm64 native bytes; ships JNI dispatch through JNA |
| `libjnidispatch.so`              | 162 KB  | JNA (transitive)   | also ships `armeabi`/`mips`/`mips64` variants             |
| `libandroidx.graphics.path.so`   | 10 KB   | AndroidX           | negligible                                                |
| `libdatastore_shared_counter.so` | 10 KB   | AndroidX DataStore | negligible                                                |

## Invariants to assert on every run

- Every in-repo `.so` reports min `LOAD` alignment `>= 0x4000`.
- Export count equals JNI export count (no leaked third-party symbols).
- Stripped size < pre-strip size for all libraries.
- No `.so` grows more than 5% without an explanation; the script flags this against `baseline.tsv`.
- `.so` entries in the APK stay `Stored` (uncompressed) so they can be `mmap`ed.
