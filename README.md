# Cadence

[![Android CI](https://github.com/sinlavi/cadence/actions/workflows/ci.yml/badge.svg)](https://github.com/sinlavi/cadence/actions/workflows/ci.yml)
[![Release](https://github.com/sinlavi/cadence/actions/workflows/release.yml/badge.svg)](https://github.com/sinlavi/cadence/actions/workflows/release.yml)
[![GitHub Pages](https://github.com/sinlavi/cadence/actions/workflows/pages.yml/badge.svg)](https://github.com/sinlavi/cadence/actions/workflows/pages.yml)

Cadence is an offline-first music player for Android. It brings local playback, lyrics, playlists, audio tools, and playback controls together in a fast, customizable app.

[![Download universal APK](https://img.shields.io/badge/Download-Universal%20APK-2ea44f?logo=android&logoColor=white)](https://github.com/sinlavi/cadence/releases/latest/download/Cadence-universal.apk)
[![Download ARM64 APK](https://img.shields.io/badge/Download-ARM64%20APK-2ea44f?logo=android&logoColor=white)](https://github.com/sinlavi/cadence/releases/latest/download/Cadence-arm64-v8a.apk)

[All releases](https://github.com/sinlavi/cadence/releases) · [Project website](https://sinlavi.github.io/cadence/) · [Report a bug](https://github.com/sinlavi/cadence/issues/new?template=bug_report.yml) · [Request a feature](https://github.com/sinlavi/cadence/issues/new?template=feature_request.yml)

## Highlights

- **Playback:** background listening, queue management, lock-screen controls, widgets, bookmarks, seek controls, and playback-speed adjustment.
- **Library:** local device scan, search, playlists, smart playlists, mixes, listening insights, folders, favorites, and duplicate-track tools.
- **Lyrics:** synchronized playback, LRC studio, LRCLIB lookup, lyric export, and karaoke display.
- **Audio tools:** embedded tags, batch metadata, trimming, merging, a 10-band equalizer, and optional vocal removal.
- **Personalization:** themes, artwork-derived colors, configurable home shelves and navigation, and player gestures.
- **Privacy choice:** core playback works offline; online metadata providers are optional and controlled in settings.

## Privacy and permissions

Cadence scans audio stored on your device and keeps the library on the device. It does not upload your music library.

The app requests only the permissions needed for available features:

| Permission | Purpose |
| --- | --- |
| Audio / media access | Discover and play local tracks |
| Internet and network state | Optional lyrics, tags, artwork, and metadata lookups |
| Notifications | Media playback controls |
| Foreground service | Keep playback running in the background |
| Overlay | Optional floating lyrics |

If you enable online lookups, relevant track metadata may be sent to the provider you selected. Keyless providers include iTunes Search, LRCLIB, MusicBrainz, Cover Art Archive, and Deezer. Discogs, AcoustID, and Musixmatch can be enabled only by supplying credentials in the app.

## Install

Download the APK matching your device architecture from the [latest GitHub release](https://github.com/sinlavi/cadence/releases/latest):

- `Cadence-arm64-v8a.apk` for most phones
- `Cadence-armeabi-v7a.apk` for older 32-bit ARM devices
- `Cadence-x86_64.apk` or `Cadence-x86.apk` for x86 devices
- `Cadence-universal.apk` when unsure (larger, but supports all included architectures)

Open the downloaded APK and allow installation from that source if Android asks. Cadence supports Android 7.0 (API 24) and newer.

To update an existing installation, the APK must be signed with the same release key. Verify downloads with the matching `.sha256` file:

```shell
sha256sum -c Cadence-arm64-v8a.apk.sha256
```

## Build locally

### Requirements

- JDK 17 or newer
- Android SDK Platform 36
- Android SDK Build Tools supplied by your Android SDK installation
- An internet connection for Gradle dependencies

The included Gradle wrapper downloads the pinned Gradle version.

Generate a local debug signing key once:

```shell
keytool -genkeypair -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android \
  -dname "CN=Android Debug,O=Android,C=US" \
  -keyalg RSA -keysize 2048 -validity 10000
```

Build and test:

```shell
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Optional provider credentials should be placed in a local `.env`; use `.env.example` as the non-secret shape.

Google Services configuration is optional. The project builds without `google-services.json`. Do not commit `.env`, signing keys, certificates, or credentials.

## Troubleshooting

- **Missing SDK Platform 36:** install it with Android Studio's SDK Manager or `sdkmanager "platforms;android-36"`.
- **Missing debug keystore:** generate `debug.keystore` in the repository root using the command above.
- **Gradle or Android toolchain changes:** run `./gradlew --stop` before retrying, then build with `--refresh-dependencies` if dependencies are stale.
- **Release APK refuses to install:** uninstalling may be the only option if a previous release used a different signing key.
- **No local audio appears:** grant audio/media access and check Android system media storage; the app may need the storage scan to complete.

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
app/             Android application, resources, and tests
gradle/          Gradle wrapper and dependency version catalog
site/            Static GitHub Pages landing page
.github/         CI, release, Pages, and repository automation
```

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) for the development workflow and pull-request checklist. Report security issues privately according to [SECURITY.md](SECURITY.md).

Cadence is built with Kotlin, Jetpack Compose, AndroidX Media3, Room, Retrofit/Moshi, and Gradle. Focused bug reports and well-scoped improvements are welcome.
