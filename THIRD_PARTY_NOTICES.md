# Third-party notices

KLYRO bundles the following third-party downloader components:

- youtubedl-android 0.18.1, wrapping yt-dlp and its Android Python/QuickJS runtime:
  https://github.com/yausername/youtubedl-android
- FFmpeg runtime distributed by youtubedl-android 0.18.1:
  https://github.com/yausername/youtubedl-android

The published youtubedl-android artifacts declare GPL-3.0. Review and satisfy the
applicable GPL-3.0 source, notice, and redistribution obligations before public
distribution. The upstream project license and artifact notices are authoritative.

- libwebp 1.6.0, rebuilt for 16 KB Android page sizes and embedded in the FFmpeg runtime archive:
  https://github.com/webmproject/libwebp (BSD 3-Clause; retain the upstream license and notices).

- Android NDK 28.2.13676358 libc++ shared runtime, copied into the FFmpeg runtime archive to satisfy the bundled librubberband dependency:
  https://llvm.org/LICENSE.txt (Apache-2.0 with LLVM exceptions).
