#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p .tools
fetch() {
    local name=$1 url=$2
    if [ ! -s ".tools/$name" ]; then
        local temporary=".tools/$name.tmp"
        curl --retry 3 -fsSL "$url" -o "$temporary"
        mv "$temporary" ".tools/$name"
    fi
}
fetch junit-4.13.2.jar https://repo.maven.apache.org/maven2/junit/junit/4.13.2/junit-4.13.2.jar
fetch hamcrest-core-1.3.jar https://repo.maven.apache.org/maven2/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar
fetch ktlint-cli-1.5.0-all.jar https://repo.maven.apache.org/maven2/com/pinterest/ktlint/ktlint-cli/1.5.0/ktlint-cli-1.5.0-all.jar
if [ "${1:-}" = build ]; then
    if [ -n "${ANDROID_HOME:-}" ] && [ -f "$ANDROID_HOME/platforms/android-34/android.jar" ]; then
        cp "$ANDROID_HOME/platforms/android-34/android.jar" .tools/android-34.jar
    else
        fetch android-34.jar https://raw.githubusercontent.com/Sable/android-platforms/master/android-34/android.jar
    fi
    fetch scrcpy-server-v3.3.4 https://github.com/Genymobile/scrcpy/releases/download/v3.3.4/scrcpy-server-v3.3.4
    echo '8588238c9a5a00aa542906b6ec7e6d5541d9ffb9b5d0f6e1bc0e365e2303079e  .tools/scrcpy-server-v3.3.4' | sha256sum -c -
fi
