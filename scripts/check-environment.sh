#!/usr/bin/env bash
set -euo pipefail

echo "== Aether Browser cloud development environment =="

if command -v java >/dev/null 2>&1; then
  java -version
else
  echo "ERROR: Java is not installed."
  exit 1
fi

if command -v gradle >/dev/null 2>&1; then
  gradle --version
else
  echo "WARNING: Gradle is not available in PATH."
fi

if command -v sdkmanager >/dev/null 2>&1; then
  sdkmanager --version
else
  echo "NOTE: Android SDK Command-line Tools are not installed yet."
  echo "They will be added after the Android compileSdk and GeckoView versions are selected."
fi

if [[ -f ./gradlew ]]; then
  echo "Gradle wrapper detected."
else
  echo "NOTE: No Gradle project exists yet; there is nothing to build."
fi

echo "Environment check complete."
