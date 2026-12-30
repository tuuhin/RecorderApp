#!/usr/bin/env bash
# Verifies the emulator started by reactivecircus/android-emulator-runner is reachable over adb.
set -uo pipefail

echo "Waiting for ${ANDROID_SERIAL:-emulator} to become available over adb..."
device_ready=""
for _ in $(seq 1 60); do
    if adb devices | awk 'NR > 1 && $2 == "device" { found = 1 } END { exit !found }'; then
        device_ready="1"
        break
    fi
    sleep 5
done

if [ -z "$device_ready" ]; then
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
