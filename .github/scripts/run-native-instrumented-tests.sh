#!/usr/bin/env bash
# Runs the instrumented tests that live in the native modules.
set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
bash "${SCRIPT_DIR}/wait-for-emulator.sh" || exit 1

# The speech-enhancements run includes SpeechEnhancerBenchmarkTests (the DFN3 chunk-size sprint
# reported under the DFN_BENCH tag), so it is not invoked separately with --tests.
./gradlew \
    :data:recorder-native:connectedDebugAndroidTest \
    :data:speech-enhancements:connectedDebugAndroidTest \
    :data:compression:connectedDebugAndroidTest \
    :data:archiver:connectedDebugAndroidTest \
    -Precorderapp.includeX86_64=true \
    --continue --stacktrace
tests_status=$?

# The benchmark writes dfn_benchmark.json into the instrumentation's external files dir;
# run-as works because the test APKs are debuggable.
mkdir -p build/dfn-benchmark
for pkg in com.eva.speech_enhancements.test \
    "$(adb shell pm list instrumentation | tr -d '\r' | awk -F'[:/]' '/speech/ {print $2; exit}')"; do
    [ -n "$pkg" ] || continue
    adb exec-out run-as "$pkg" \
        cat "/sdcard/Android/data/$pkg/files/dfn_benchmark.json" \
        > build/dfn-benchmark/dfn_benchmark.json 2>/dev/null
    if [ -s build/dfn-benchmark/dfn_benchmark.json ]; then
        echo "Pulled dfn_benchmark.json from $pkg"
        break
    fi
done
if [ ! -s build/dfn-benchmark/dfn_benchmark.json ]; then
    echo "No dfn_benchmark.json on the device; the benchmark may have been skipped."
fi

exit $tests_status
