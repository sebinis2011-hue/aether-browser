# Cloud development environment

## Goal

Use GitHub Codespaces as the primary development workstation so the Android
phone is not responsible for compiling Aether Browser. The phone remains the
installation and real-device testing target.

## Current configuration

The repository provides a Dev Container at `.devcontainer/devcontainer.json`.
It is based on the Microsoft Java 21 development image and installs the
Java 21 and Gradle tooling through the maintained Dev Container Feature.

On creation, `scripts/check-environment.sh` reports the available tools and
clearly identifies Android SDK or Gradle-project components that are not yet
present.

## Create a Codespace

1. Open the private repository on GitHub.
2. Select the `bootstrap/project-foundation` branch (or the branch containing
   this configuration after its pull request is integrated).
3. Open **Code → Codespaces → Create codespace**.
4. Select a 2-core machine to conserve the included compute allowance.
5. Do not enable paid spending or add a payment method just to follow this guide.
6. Wait for the Dev Container setup to finish.

GitHub applies this configuration when it creates the development container.
See the [GitHub Codespaces Dev Container documentation](https://docs.github.com/en/codespaces/setting-up-your-project-for-codespaces/adding-a-dev-container-configuration/introduction-to-dev-containers).

## Android SDK policy

The Android SDK is intentionally not pinned in this initial environment yet.
Before installing SDK packages, the project must select and record:

- Android `compileSdk` and `targetSdk`.
- Minimum supported Android API.
- GeckoView artifact/version and its supported Android toolchain.
- Required Android Build Tools and NDK packages, if any.

This avoids installing a mismatched or unnecessary SDK and consuming Codespaces storage
and setup time prematurely.

## Build and test responsibilities

- Codespaces: source editing, Gradle builds, static analysis and test execution.
- GitHub Actions: repeatable CI builds and APK artifacts once a Gradle project exists.
- Android phone: install APKs, verify GeckoView behavior, test navigation, permissions,
  performance and real-world compatibility.

Android Emulator and USB-device passthrough are not assumed to work inside Codespaces.
Real-device validation will happen on the phone.

## Codex CLI

Codex CLI may be installed and authenticated inside the Codespace after it is created.
Its login state is separate from Termux and must not be copied by exposing local
credential files or tokens. Never commit authentication files, API keys or tokens.

## Current limitation

This repository currently contains project documentation, not an Android application.
There is no Gradle wrapper or Android module yet. Therefore no APK build workflow
is enabled until the first compilable Android project is added.
