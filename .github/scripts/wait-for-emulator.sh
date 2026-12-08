#!/usr/bin/env bash
# Verifies the emulator started by reactivecircus/android-emulator-runner is reachable over adb.
set -uo pipefail

echo "Waiting for ${ANDROID_SERIAL:-emulator} to become available over adb..."
if ! timeout 300 adb wait-for-device; then
    echo "::error::adb could not see the emulator within 5 minutes; it is offline or the adb server is unreachable."
    adb devices || true
    exit 1
fi

boot_completed=""
for _ in $(seq 1 60); do
    boot_completed="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" || true
    [ "$boot_completed" = "1" ] && break
    sleep 5
done

if [ "$boot_completed" != "1" ]; then
    echo "::error::Emulator did not finish booting within the timeout (sys.boot_completed='${boot_completed}')."
    adb devices || true
    adb shell getprop ro.build.version.sdk || true
    exit 1
fi

# Dismiss the lock screen so instrumentation is not blocked by the keyguard.
adb shell input keyevent 82 >/dev/null 2>&1 || true
echo "Emulator is booted."
adb devices
