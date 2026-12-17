#!/usr/bin/env bash
set -euo pipefail
dir="$1"
mkdir -p "$dir"
base=https://repo.maven.apache.org/maven2/dev/rikka/shizuku
for a in aidl api provider shared; do
    if [ ! -f "$dir/$a.aar" ]; then
        curl -fsSL --retry 2 "$base/$a/13.1.5/$a-13.1.5.aar" -o "$dir/$a.aar"
    fi
done
(cd "$dir" && sha256sum -c <<'SUMS'
33fe7191cdd69fcb66d649264f3b0c47acb2f3d6343afc05b98dbbff6f221963  aidl.aar
4def9bde498ef8626614c2fc5db9af4749c86f16f6c33e3f5658d35e70bab59b  api.aar
b0f18cd9812464ec171c53cac93a819fe411718a3965c311f01eb4de265381b3  provider.aar
4659642c9339be0a26e9c65bb8648f7ad6d8f4a465f557993ccbc78802381635  shared.aar
SUMS
)
for a in aidl api provider shared; do unzip -p "$dir/$a.aar" classes.jar > "$dir/$a.jar"; done
if [ ! -f "$dir/annotation.jar" ]; then
    curl -fsSL --retry 2 https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.3.0/annotation-1.3.0.jar -o "$dir/annotation.jar"
fi
(cd "$dir" && echo '97dc45afefe3a1e421da42b8b6e9f90491477c45fc6178203e3a5e8a05ee8553  annotation.jar' | sha256sum -c)
