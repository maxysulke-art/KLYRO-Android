# KLYRO-Android Engineering Guardrails

These rules apply to every future change, build, and release in this repository.

## Read before editing
- Read the complete target file and its imports, callers, related configuration, and dependencies before editing.
- Verify Gradle, AGP, Kotlin, and Android APIs against the versions pinned in this repository. Do not guess API behavior.
- Inspect the full CI failure log, including the complete `* What went wrong:` section and every Kotlin/Java `e:` compiler diagnostic.

## Maglev engine integrity
- Keep the upstream Maglev engine source files completely unmodified, including `EngineHost.kt`, `NativeCore.kt`, `DebugDumpReceiver.kt`, and all `com.maglev.engine` upstream source files.
- Keep JNI package/class identity exactly `com.maglev.engine.NativeCore`; do not rename packages, classes, or JNI symbols.
- Do not recreate or replace Maglev's downloader. All video extraction, HLS/DASH stream handling, audio/video merging, and background transfers must run through the pinned official Maglev native engine.
- Keep KLYRO's `MaglevEngineBridge.kt` and standalone `PrDebugHooks.kt` under `maglev-engine/src/main/kotlin/com/maglev/engine/` (in their package subdirectories as applicable). Do not copy these adapter/stub files into the generated Maglev source directory.
- Keep the pinned Maglev source generation isolated to upstream Maglev files. Exclude Expo-only wrappers only where KLYRO has a deliberate standalone replacement.

## Android build requirements
- Both `:app` and `:maglev-engine` must compile and target Java 17 (`JavaVersion.VERSION_17` and Kotlin JVM target 17).
- Do not put Gradle `Provider` instances into `android.sourceSets`.
- Register generated Kotlin sources through `androidComponents.onVariants` and `variant.sources.kotlin`.
- Keep `packaging.jniLibs.useLegacyPackaging = false` for 16 KB ELF page-size compatibility.
- Preserve the native ABI set and verify the packaged `libmaglev_core.so` libraries and ELF LOAD alignment for every supported ABI.

## Zero-blind-commit process
- Before any push, audit every modified Kotlin, Gradle, manifest, and workflow file end-to-end.
- For a failed build, identify every diagnostic and its root cause; fix all confirmed issues together in one coherent change.
- Before pushing, provide the user the complete root-cause list and a checklist of files, protected files, configuration invariants, and checks completed.
- Never claim a build or runtime check passed unless its actual result was inspected.
- Do not push until the pre-push checklist and root causes have been shown to the user.
