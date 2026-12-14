# KLYRO-Android Engineering Guardrails

These rules apply to every future change, build, and release in this repository.

## Read before editing
- Read every target file in full, including imports, callers, related configuration, and dependencies before editing.
- Verify Gradle, AGP, Kotlin, and Android APIs against the versions pinned in this repository. Do not guess API behavior.
- Inspect the full CI failure log, including the complete `* What went wrong:` section and every Kotlin/Java compiler diagnostic.

## Downloader architecture
- KLYRO has one YouTube downloader engine: `youtubedl-android 0.18.1` plus its matching FFmpeg runtime.
- Keep yt-dlp initialization and updates off the main thread. Surface initialization, extraction, and download errors to the UI; never silently replace them with simulated success.
- Format discovery may use the direct Kotlin YouTube InnerTube `/youtubei/v1/player` endpoint first, with a thread-safe in-memory cache keyed by the 11-character video ID. Build choices only from actual returned stream metadata; use `contentLength` or bitrate × duration for size estimates. If InnerTube fails or returns no usable formats, fall back to yt-dlp `getInfo` and its actual `VideoInfo.formats`. This fast path is metadata-only: yt-dlp/FFmpeg remain responsible for every download, merge, and timestamp clip.
- Route downloading, merging, and timestamp clipping through yt-dlp/FFmpeg. InnerTube may only accelerate metadata/format discovery; it must never supply a media download path or replace yt-dlp as the downloader.
- Keep process IDs unique and use `destroyProcessById` for real cancellation.
- Save completed media through Android MediaStore to the public KLYRO media folders and verify the resulting URI/file.
- Keep the bundled native ABI set explicit and verify the Python, QuickJS, and FFmpeg libraries are packaged for every supported ABI.
- The library requires `android:extractNativeLibs="true"` and legacy JNI packaging so its bundled runtime can be extracted into `nativeLibraryDir`. Do not revert these settings without a verified replacement design.
- The published FFmpeg 0.18.1 archive contains five 4 KB-aligned WebP libraries inside `libffmpeg.zip.so`, and omits `libc++_shared.so` required by its bundled `librubberband.so`. Keep the `AlignFfmpeg` Gradle task: it rebuilds those five WebP libraries for 16 KB pages using pinned libwebp 1.6.0 source and a verified SHA-256, adds the matching NDK `libc++_shared.so` for each ABI, then validates every ELF in the rebuilt archive.
- The FFmpeg alignment task requires Android NDK `28.2.13676358` and CMake `3.22.1`; CI must install both before Gradle runs.
- Maven Central is the dependency repository for the published 0.18.1 artifacts; do not add JitPack without a demonstrated dependency that requires it.
- Review GPL-3.0 obligations before distributing builds that bundle the downloader runtime.

## Android build requirements
- The app must compile and target Java 17 (`JavaVersion.VERSION_17` and Kotlin JVM target 17).
- Preserve the pinned AGP 9.1.1 and Gradle 9.3.1 versions unless a tested migration is explicitly requested.
- Keep compileSdk/targetSdk and ABI filters compatible with the selected native artifacts.
- Keep release shrinking disabled unless reflection and native-library keep rules are verified.

## Zero-blind-commit process
- Before any push, audit every modified Kotlin, Gradle, manifest, workflow, and documentation file end-to-end.
- For a failed build, identify every diagnostic and its root cause; fix all confirmed issues together in one coherent change.
- Before pushing, provide the complete root-cause list and a checklist of changed files, removed modules, configuration invariants, and checks completed.
- Never claim a build or runtime check passed unless its actual result was inspected.
- Do not push until the pre-push checklist and root causes have been shown to the user.
