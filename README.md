# Cadence

Cadence is an offline-first music player for Android. It plays music from your device and brings your library, lyrics, playlists, audio tools, and playback controls together in one app.

[Get the latest APK](https://github.com/sinlavi/cadence/releases/latest) · [Project website](https://sinlavi.github.io/cadence/) · [Report a bug](https://github.com/sinlavi/cadence/issues)

## What it can do

- **Play your local library** with background playback, queue management, lock-screen controls, home-screen widgets, bookmarks, and playback speed controls.
- **Make it yours** with themes, artwork-derived colors, customizable home shelves, navigation, and player gestures.
- **Find and organize music** with playlists, rule-based smart playlists, mixes, search, listening insights, and duplicate-track tools.
- **Work with lyrics** using an LRC studio, synchronized lyric playback, optional LRCLIB lookup, lyric export, and karaoke tools.
- **Edit and transform audio** with embedded tag editing, batch metadata tools, audio trimming and merging, a 10-band equalizer, and optional vocal removal.
- **Choose when to go online.** Local playback works offline. Optional metadata and lyrics lookups can be enabled or disabled in settings.

Cadence scans audio stored on your device to build its library. The library itself is not uploaded. If you enable online lookups, the relevant track metadata is sent to the selected providers to find lyrics, tags, or artwork.

## Install

Download the APK matching your device architecture from the [latest GitHub release](https://github.com/sinlavi/cadence/releases/latest): `Cadence-arm64-v8a.apk` for most newer phones, `Cadence-armeabi-v7a.apk` for older 32-bit ARM devices, or `Cadence-x86_64.apk` / `Cadence-x86.apk` for x86 devices. If you are unsure, use `Cadence-universal.apk` (larger, but supports all included architectures). Open the downloaded APK and allow installation from that source if Android asks. The app supports Android 7.0 (API 24) and newer.

To install a release over an existing installation, it must be signed with the same release key. Release APKs from this repository use the project’s configured signing key.

## Build locally

### Requirements

- JDK 17 or newer
- Android SDK with the API 36 platform
- The included Gradle wrapper downloads the pinned Gradle version

Build a debug APK:

```shell
./gradlew :app:assembleDebug
```

The debug build expects a local `debug.keystore` in the repository root. Generate one before your first debug build:

```shell
keytool -genkeypair -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android \
  -dname "CN=Android Debug,O=Android,C=US" \
  -keyalg RSA -keysize 2048 -validity 10000
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Run the local unit tests:

```shell
./gradlew :app:testDebugUnitTest
```

Google Services configuration is optional; the project is configured to build without `google-services.json`. Optional provider API keys can be supplied through the app’s settings. Do not commit `.env` files, signing keys, or credentials.

## Create a release

Push a semantic-version tag such as `v1.2.0`. The release workflow checks out that tag, builds and signs the release APK, generates a SHA-256 checksum, and publishes both files with GitHub-generated release notes.

Before creating the first release, add these repository **Actions secrets**:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded `my-upload-key.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_PASSWORD` | Password for the `upload` key |

Keep the same keystore and passwords for every release: Android will reject updates signed with a different key. Never commit the keystore or put its passwords in the workflow. You can also start a release manually from **Actions → Build and publish APK release**. Select the branch containing the code to build, then provide an existing `vX.Y.Z` tag to publish under.

The workflow attaches ABI-specific APKs, a universal APK, and a SHA-256 checksum for each file to the same GitHub release. The version name comes from the tag and the version code increases with each release workflow run.

## GitHub Pages

The Pages workflow deploys the static landing page in [`site/`](site/) when changes are pushed to `main`. To enable it, set **Settings → Pages → Build and deployment → Source** to **GitHub Actions**. The site’s download button points to the latest GitHub release.

## Project layout

```text
app/       Android application and tests
gradle/    Gradle version catalog and wrapper
site/      Static GitHub Pages landing page
.github/   CI, APK release, and Pages workflows
```

## Contributing

Bug reports and focused improvements are welcome. Please include reproduction steps for bugs and run `./gradlew :app:testDebugUnitTest` before opening a pull request.
