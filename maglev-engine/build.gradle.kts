import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.gradle.api.tasks.Sync

plugins {
    alias(libs.plugins.android.library)
}

val maglevAndroidDir = rootProject.file("third_party/Maglev/modules/maglev-engine/android/src/main")
val generatedMaglevJava = layout.buildDirectory.dir("generated/maglev/java")

// Copy original Maglev Android sources, excluding only Expo adapter classes.
val prepareMaglevSources = tasks.register<Sync>("prepareMaglevSources") {
    from(maglevAndroidDir.resolve("java")) {
        exclude(
            "com/maglev/engine/MaglevEngineModule.kt",
            "com/maglev/engine/FilterModulePart.kt",
            "com/maglev/engine/SelfUpdatingModulePart.kt",
            "com/maglev/engine/debrid/DebridModulePart.kt",
            "com/maglev/engine/debug/MaglevDebugModule.kt",
            "com/maglev/engine/debug/PrDebugHooks.kt",
            "com/maglev/engine/watch/MaglevWatchModule.kt",
            "com/maglev/engine/share/MaglevQuickShareModule.kt",
            "com/maglev/engine/browser/MaglevBrowserView.kt"
        )
    }
    from("src/main/java")
    into(generatedMaglevJava)
}

android {
    namespace = "com.maglev.engine"
    compileSdk = 37
    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }
    buildFeatures { buildConfig = true }
    testOptions { unitTests.isReturnDefaultValues = true }
    sourceSets {
        getByName("main") {
            manifest.srcFile(maglevAndroidDir.resolve("AndroidManifest.xml"))
            java.srcDir(generatedMaglevJava.get().asFile)
            assets.srcDirs(maglevAndroidDir.resolve("assets"), "src/main/assets")
            res.srcDir(maglevAndroidDir.resolve("res"))
            jniLibs.srcDir("src/main/jniLibs")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}
tasks.named("preBuild").configure { dependsOn(prepareMaglevSources) }

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.webkit:webkit:1.18.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("io.github.junkfood02.youtubedl-android:library:0.18.1")
    val media3 = "1.11.1"
    implementation("androidx.media3:media3-muxer:$media3")
    implementation("androidx.media3:media3-container:$media3")
    implementation("androidx.media3:media3-common:$media3")
    implementation("androidx.media3:media3-datasource:$media3")
    implementation("androidx.media3:media3-extractor:$media3")
    implementation("androidx.media3:media3-inspector:$media3")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("xmlpull:xmlpull:1.1.3.1")
    testImplementation("net.sf.kxml:kxml2:2.3.0")
}
