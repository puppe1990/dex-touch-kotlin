#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash scripts/ensure-tools.sh
mkdir -p build
kotlinc core/src/main/kotlin core/src/test/kotlin -cp .tools/junit-4.13.2.jar -nowarn -include-runtime -d build/tests.jar
java -cp 'build/tests.jar:.tools/junit-4.13.2.jar:.tools/hamcrest-core-1.3.jar' org.junit.runner.JUnitCore com.gestaobem.dextouch.ProtocolTest com.gestaobem.dextouch.KeyboardTest
