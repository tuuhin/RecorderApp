#!/usr/bin/env bash
# Runs self-contained instrumented tests that do not rely on native libraries,
# generated assets, or benchmark/profile variants.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
bash "${SCRIPT_DIR}/wait-for-emulator.sh"

# Connected-test tasks share one emulator, so run them serially instead of
# letting Gradle parallel execution contend for adb and device resources.
./gradlew --no-parallel --continue --stacktrace \
    :app:connectedFossDebugAndroidTest \
    :app:connectedPlayDebugAndroidTest \
    :data:bookmarks:connectedDebugAndroidTest \
    :data:categories:connectedDebugAndroidTest \
    :data:database:connectedDebugAndroidTest \
    :data:datastore:connectedDebugAndroidTest \
    :data:interactions:connectedDebugAndroidTest \
    :data:transcribe-offline:connectedDebugAndroidTest \
    :feature:player:connectedDebugAndroidTest \
    :feature:widget:connectedDebugAndroidTest
