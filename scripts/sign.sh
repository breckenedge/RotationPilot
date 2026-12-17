#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Android SDK required}"
: "${ROTATION_KEYSTORE:?Private keystore path required}"
: "${ROTATION_PASSWORD_FILE:?Private file containing the keystore password required}"
BT="$ANDROID_HOME/build-tools/36.0.0"
APK=build/native/RotationPilot-unsigned.apk
OUT=build/native/RotationPilot-0.1.1.apk
"$BT/apksigner" sign --ks "$ROTATION_KEYSTORE" --ks-key-alias rotationpilot --ks-pass "file:$ROTATION_PASSWORD_FILE" --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out "$OUT" "$APK"
"$BT/apksigner" verify --verbose --print-certs "$OUT" | tee "$OUT.signing.txt"
(cd build/native && sha256sum RotationPilot-0.1.1.apk > SHA256SUMS.txt)
