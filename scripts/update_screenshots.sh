#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT_DIR="$ROOT_DIR/fastlane/metadata/android/en-US/images/phoneScreenshots"
PACKAGE="org.hddq.dotfilter.debug"
ACTIVITY="$PACKAGE/org.hddq.dotfilter.MainActivity"
SHEET_PACKAGE="org.breezyweather"
SKIP_BUILD=false
ADB_ARGS=()

while [[ $# -gt 0 ]]; do
    case "$1" in
        --skip-build)
            SKIP_BUILD=true
            shift
            ;;
        -s|--serial)
            ADB_ARGS=(-s "$2")
            shift 2
            ;;
        *)
            echo "Usage: $0 [--skip-build] [-s <adb-serial>]" >&2
            exit 1
            ;;
    esac
done

adb_cmd() {
    adb "${ADB_ARGS[@]}" "$@"
}

strip_metadata() {
    if command -v exiftool >/dev/null 2>&1; then
        exiftool -all= -overwrite_original "$@"
    elif command -v nix >/dev/null 2>&1; then
        nix run nixpkgs#exiftool -- -all= -overwrite_original "$@"
    else
        echo "Warning: exiftool not found; skipping metadata stripping." >&2
    fi
}

PREV_HEADS_UP="$(adb_cmd shell settings get global heads_up_notifications_enabled 2>/dev/null | tr -d '\r[:space:]' || true)"

cleanup() {
    adb_cmd shell am broadcast -a com.android.systemui.demo -e command exit >/dev/null 2>&1 || true
    if [[ -n "$PREV_HEADS_UP" && "$PREV_HEADS_UP" != "null" ]]; then
        adb_cmd shell settings put global heads_up_notifications_enabled "$PREV_HEADS_UP" >/dev/null 2>&1 || true
    else
        adb_cmd shell settings delete global heads_up_notifications_enabled >/dev/null 2>&1 || true
    fi
    adb_cmd shell am force-stop "$PACKAGE" >/dev/null 2>&1 || true
}
trap cleanup EXIT

mkdir -p "$OUT_DIR"

# Suppress heads-up notifications (e.g. Vector's "Module updated" banner) and enable clean status bar
adb_cmd shell settings put global heads_up_notifications_enabled 0
adb_cmd shell settings put global sysui_demo_allowed 1
adb_cmd shell am broadcast -a com.android.systemui.demo -e command enter >/dev/null
sleep 0.5
adb_cmd shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 1200 >/dev/null
adb_cmd shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null
adb_cmd shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
adb_cmd shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile show -e datatype none -e level 4 >/dev/null

if [[ "$SKIP_BUILD" != "true" ]]; then
    echo "Building and installing debug APK..."
    (cd "$ROOT_DIR" && ./gradlew assembleDebug --no-daemon)
    adb_cmd install -r "$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
    sleep 1
fi

echo "Capturing main screen (1.png)..."
adb_cmd shell am force-stop "$PACKAGE"
sleep 0.5
adb_cmd shell am start -W --activity-clear-task -n "$ACTIVITY" --ez demo_mode true >/dev/null
sleep 2
adb_cmd exec-out screencap -p > "$OUT_DIR/1.png"

echo "Capturing sensor bottom sheet (2.png)..."
adb_cmd shell am force-stop "$PACKAGE"
sleep 0.5
adb_cmd shell am start -W --activity-clear-task -n "$ACTIVITY" --ez demo_mode true --es demo_sheet_package "$SHEET_PACKAGE" >/dev/null
sleep 2
adb_cmd exec-out screencap -p > "$OUT_DIR/2.png"

echo "Stripping image metadata..."
strip_metadata "$OUT_DIR/1.png" "$OUT_DIR/2.png"

echo "Done! Updated:"
ls -lh "$OUT_DIR/1.png" "$OUT_DIR/2.png"
