#!/usr/bin/env bash
set -euo pipefail

echo "== Aether Browser cloud development environment =="

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java is not installed."
  exit 1
fi
java -version

if command -v gradle >/dev/null 2>&1; then
  gradle --version
elif [[ -x ./gradlew ]]; then
  ./gradlew --version
else
  echo "ERROR: Neither Gradle nor the Gradle wrapper is available."
  exit 1
fi

if command -v sdkmanager >/dev/null 2>&1; then
  echo "Android SDK Command-line Tools:"
  sdkmanager --version
else
  echo "WARNING: Android SDK Command-line Tools are not installed."
  echo "The Android build workflow installs the SDK in GitHub Actions."
fi

if [[ -f ./gradlew ]]; then
  echo "Gradle wrapper detected."
else
  echo "INFO: No Gradle wrapper is committed; CI currently uses pinned Gradle 8.13."
fi

if [[ -f ./app/build.gradle.kts && -f ./settings.gradle.kts ]]; then
  echo "Android Gradle project detected."
else
  echo "ERROR: Android Gradle project files are missing."
  exit 1
fi

echo "Environment check complete."
