# Contributing to Cadence

## Before you start

- Search existing issues before opening a new one.
- Keep pull requests focused on one bug or feature.
- Do not commit credentials, signing keys, keystores, Firebase configuration, build outputs, or local SDK settings.

## Development setup

1. Install JDK 17 and Android SDK Platform 36.
2. Generate a local debug keystore as documented in the README.
3. Run `./gradlew :app:testDebugUnitTest :app:assembleDebug`.
4. Install `app/build/outputs/apk/debug/app-debug.apk` on a physical device or emulator.

## Pull request checklist

- [ ] Changes are limited to the requested behavior.
- [ ] Unit tests cover new or corrected behavior.
- [ ] `./gradlew :app:testDebugUnitTest` passes.
- [ ] `./gradlew :app:assembleDebug` passes.
- [ ] Android behavior is checked on an API 24+ device or emulator when relevant.
- [ ] User-facing strings are appropriate and no secrets are included.
- [ ] README or in-app settings documentation reflects changed behavior.

## Reporting bugs

Use the bug report template and include Android version, device/ABI, Cadence version, reproduction steps, and relevant logs or screenshots. Avoid posting music-library paths or other private data.

## Security

Do not open public issues for vulnerabilities. Follow [SECURITY.md](SECURITY.md).
