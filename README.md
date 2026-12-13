# KLYRO — Native Android Video Studio

KLYRO is a Kotlin + Jetpack Compose Android app for planning short video clips, importing authorized media, editing locally, and exporting MP4 files.

## Native media architecture

- `:app`: KLYRO's six-screen Compose interface, planner, ExoPlayer preview, editor controls, and MediaStore export.
- `:maglev-downloader`: isolated Maglev Kotlin/JNI integration, yt-dlp format extraction, stream handling, and Media3 muxing.
- `MediaRepository`: direct HTTPS MP4 import, metadata extraction, Media3 Transformer trim/crop, and saving to `Movies/KLYRO`.

## Maglev native core

The Rust JNI library is built from the exact upstream source pin:

- Upstream: https://github.com/Kaos599/Maglev
- Commit: `e38ed92af79e9945a3eaecb63f4dc4d764926000`

The GitHub Actions workflow builds `libmaglev_core.so` for Android `arm64-v8a`, runs app and library unit tests, assembles the debug APK, and verifies the native library is packaged. The native binary is generated during CI; it is not checked into this repository.

## Build requirements

- JDK 21
- Android SDK / Build Tools 36
- Gradle wrapper included in the repository
- Rust 1.100.0, Android NDK r27c, and cargo-ndk only when building the Maglev native core locally

Recommended build: open the Actions tab and run **Build KLYRO APK with Maglev Core**, or open the integration pull request to run CI.

## Supported workflows

1. YouTube planner creates a timestamp link; it does not bypass platform restrictions or turn a timestamp URL into an MP4.
2. Maglev fetches available formats for supported video pages and downloads through its native engine.
3. MP4 Importer accepts direct HTTPS MP4 URLs for media the user is authorized to download.
4. Local Editor opens device/imported videos with ExoPlayer and prepares trim/crop/aspect settings.
5. Export uses AndroidX Media3 Transformer and saves the rendered MP4 through MediaStore under `Movies/KLYRO`.

## License and notices

This integration includes code from TJR Clip Studio and the Maglev project. The combined native media implementation is distributed under **GPL-3.0-or-later**. See [LICENSE](LICENSE) and [NOTICE](NOTICE) for attribution and third-party component details.
