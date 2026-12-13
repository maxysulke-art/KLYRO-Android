# Third-party notices

KLYRO includes the Android engine source from Kaos599/Maglev:
https://github.com/Kaos599/Maglev

The source is pinned as the Git submodule at third_party/Maglev, commit
e38ed92af79e9945a3eaecb63f4dc4d764926000.

Maglev is licensed under GPL-3.0-only. Its original source and license are retained
in the submodule. The native libmaglev_core.so files are built and published by
Maglev's own CI and downloaded unchanged by the KLYRO build workflow.

KLYRO excludes Maglev's Expo adapter classes and calls the original Kotlin engine
and video-job workflow through MaglevEngineBridge. EngineHost.kt, NativeCore.kt,
and the original video downloader implementation are not rewritten.
