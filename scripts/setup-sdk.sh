#!/usr/bin/env bash
# Install the exact Google SDK archives used for the local verified build.
set -euo pipefail
sdk="${1:?supply SDK destination}"
mkdir -p "$sdk/platforms" "$sdk/build-tools"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
curl --fail --silent --show-error --location --retry 3 https://dl.google.com/android/repository/platform-36_r02.zip -o "$tmp/platform.zip"
curl --fail --silent --show-error --location --retry 3 https://dl.google.com/android/repository/build-tools_r36_linux.zip -o "$tmp/tools.zip"
(
  cd "$tmp"
  printf '%s\n' '37607369a28c5b640b3a7998868d45898ebcb777565a0e85f9acf36f29631d2e  platform.zip' '5d9ac77fb6ff43d9da518a337b4fcf8f9097113df531d99ccefe80ef7ce8250b  tools.zip' | sha256sum -c -
)
unzip -q "$tmp/platform.zip" -d "$sdk/platforms"
unzip -q "$tmp/tools.zip" -d "$tmp"
mv "$tmp/android-16" "$sdk/build-tools/36.0.0"
if [[ -n "${GITHUB_ENV:-}" ]]; then
  echo "ANDROID_HOME=$sdk" >> "$GITHUB_ENV"
  echo "ANDROID_SDK_ROOT=$sdk" >> "$GITHUB_ENV"
fi
