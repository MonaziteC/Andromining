#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
javac -d "$TMP" app/src/main/java/org/cppminer/mobile/RateFormat.java tests/RateFormatTest.java
java -cp "$TMP" org.cppminer.mobile.RateFormatTest
