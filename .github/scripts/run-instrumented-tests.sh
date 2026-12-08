#!/usr/bin/env bash
# Runs the instrumented tests that do not depend on the native modules, which own their
# shared libraries and are exercised by native_ctest.yml and instrumented_tests_with_native.yml.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
bash "${SCRIPT_DIR}/wait-for-emulator.sh"

./gradlew connectedAndroidTest --continue --stacktrace \
    -x :data:speech-enhancements:connectedAndroidTest \
    -x :data:recorder-native:connectedAndroidTest \
    -x :data:compression:connectedAndroidTest
