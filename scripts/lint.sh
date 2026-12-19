#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash scripts/ensure-tools.sh
java -jar .tools/ktlint-cli-1.5.0-all.jar "$@" 'app/src/**/*.kt' 'core/src/**/*.kt'
for script in scripts/*.sh; do
    bash -n "$script"
done
