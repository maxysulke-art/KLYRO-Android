# ProGuard / R8 consumer rules for Maglev Engine (:maglev-downloader)
# JNI: Rust libmaglev_core.so looks up com.maglev.engine.NativeCore and native methods by exact name.
-keep class com.maglev.engine.NativeCore { *; }
-keepclassmembers class * {
    native <methods>;
}

# Video sites (youtubedl-android). commons-compress registers zip extra-field classes by reflection.
-keep class com.yausername.** { *; }
-keep class org.apache.commons.compress.archivers.zip.** { *; }
-keep class com.fasterxml.jackson.databind.** { *; }
-keep class com.fasterxml.jackson.core.** { *; }
-dontwarn org.apache.commons.compress.**
-dontwarn com.fasterxml.jackson.**
