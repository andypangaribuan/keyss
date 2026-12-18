#!/usr/bin/env bash

# Copyright (c) 2026.
# Created by Andy Pangaribuan. All Rights Reserved.
# This product is protected by copyright and distributed under
# licenses restricting copying, distribution and decompilation.

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

VARIANT="debug"
INSTALL_APK=false

for arg in "$@"; do
  case "$arg" in
    debug|release)
      VARIANT="$arg"
      ;;
    --install|-i)
      INSTALL_APK=true
      ;;
    --help|-h)
      echo "Usage: $(basename "$0") [debug|release] [--install|-i]"
      exit 0
      ;;
    *)
      echo "Unknown argument: $arg" >&2
      echo "Usage: $(basename "$0") [debug|release] [--install|-i]" >&2
      exit 1
      ;;
  esac
done

# Ensure JAVA_HOME points to a valid JDK if unset or broken
if [[ -z "${JAVA_HOME:-}" || ! -d "${JAVA_HOME:-}" ]]; then
  if command -v /usr/libexec/java_home >/dev/null 2>&1; then
    JAVA_HOME="$(/usr/libexec/java_home 2>/dev/null || true)"
    export JAVA_HOME
  fi
fi

if [[ "$VARIANT" == "release" ]]; then
  GRADLE_TASK="assembleRelease"
else
  GRADLE_TASK="assembleDebug"
fi

echo "==> Building Keyss APK ($VARIANT)..."
./gradlew "$GRADLE_TASK"

if [[ "$VARIANT" == "release" ]]; then
  if [[ -f "$ROOT_DIR/app/build/outputs/apk/release/app-release.apk" ]]; then
    SRC_APK="$ROOT_DIR/app/build/outputs/apk/release/app-release.apk"
  else
    SRC_APK="$ROOT_DIR/app/build/outputs/apk/release/app-release-unsigned.apk"
  fi
else
  SRC_APK="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
fi

if [[ ! -f "$SRC_APK" ]]; then
  echo "Error: APK not found at $SRC_APK" >&2
  exit 1
fi

OUT_DIR="$ROOT_DIR/build/apk"
mkdir -p "$OUT_DIR"
OUT_APK="$OUT_DIR/keyss-${VARIANT}.apk"
cp -f "$SRC_APK" "$OUT_APK"

APK_SIZE="$(du -h "$OUT_APK" | awk '{print $1}')"
echo "==> APK ready: $OUT_APK ($APK_SIZE)"

if [[ "$INSTALL_APK" == true ]]; then
  ADB_BIN=""
  if command -v adb >/dev/null 2>&1; then
    ADB_BIN="$(command -v adb)"
  fi
  if [[ -z "$ADB_BIN" && -f "$ROOT_DIR/local.properties" ]]; then
    SDK_DIR="$(grep -E '^sdk\.dir=' "$ROOT_DIR/local.properties" | head -n 1 | cut -d'=' -f2- | sed 's/\\//g')"
    if [[ -n "$SDK_DIR" && -x "$SDK_DIR/platform-tools/adb" ]]; then
      ADB_BIN="$SDK_DIR/platform-tools/adb"
    fi
  fi
  if [[ -z "$ADB_BIN" && -x "$HOME/Library/Android/sdk/platform-tools/adb" ]]; then
    ADB_BIN="$HOME/Library/Android/sdk/platform-tools/adb"
  fi

  if [[ -z "$ADB_BIN" ]]; then
    echo "Error: adb not found in PATH or Android SDK" >&2
    exit 1
  fi

  echo "==> Installing APK via $ADB_BIN..."
  "$ADB_BIN" install -r "$OUT_APK"
fi
