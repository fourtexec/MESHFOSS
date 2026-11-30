#!/usr/bin/env bash
set -eu

adb shell svc wifi disable
adb shell svc data disable
adb shell wm size 720x1440
adb shell wm density 320
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 0

if ./gradlew --no-daemon --max-workers=2 -Dorg.gradle.jvmargs=-Xmx1536m :app:connectedDebugAndroidTest; then
    exit 0
fi

# Print only exception types and project frames from the isolated CI device.
adb logcat -b crash -d -v raw 2>/dev/null | sed -nE \
    -e 's/^(Caused by: )?([a-zA-Z0-9_$.]+(Exception|Error)).*/\2/p' \
    -e 's/^[[:space:]]*at (ru\.mesh\.foss\.[a-zA-Z0-9_.$]+\([a-zA-Z0-9_.:-]+\)).*/at \1/p' | head -40
exit 1
