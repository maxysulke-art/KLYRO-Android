import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File

plugins {
    alias(libs.plugins.android.library)
}

abstract class PrepareMaglevSources : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val maglevJavaDirectory: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val adapterJavaDirectory: DirectoryProperty

    @get:Input
    abstract val excludedMaglevFiles: ListProperty<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copyOriginalSources() {
        val output = outputDirectory.get().asFile
        if (output.exists()) {
            check(output.deleteRecursively()) {
                "Could not clear generated Maglev source directory: $output"
            }
        }
        check(maglevJavaDirectory.get().asFile.copyRecursively(output, overwrite = true)) {
            "Could not copy the pinned Maglev Kotlin sources."
        }
        excludedMaglevFiles.get().forEach { relativePath ->
            val excluded = File(output, relativePath)
            if (excluded.exists()) {
                check(excluded.delete()) { "Could not exclude Expo-only Maglev source: $relativePath" }
            }
        }
        check(adapterJavaDirectory.get().asFile.copyRecursively(output, overwrite = true)) {
            "Could not copy the KLYRO Maglev adapter sources."
        }
    }
}

val maglevAndroidDir = rootProject.file("third_party/Maglev/modules/maglev-engine/android")
val prepareMaglevSources = tasks.register<PrepareMaglevSources>("prepareMaglevSources") {
    maglevJavaDirectory.set(maglevAndroidDir.resolve("src/main/java"))
    adapterJavaDirectory.set(layout.projectDirectory.dir("src/main/java"))
    outputDirectory.set(layout.buildDirectory.dir("generated/maglev/kotlin"))
    excludedMaglevFiles.set(
        listOf(
            "com/maglev/engine/MaglevEngineModule.kt",
            "com/maglev/engine/FilterModulePart.kt",
            "com/maglev/engine/SelfUpdatingModulePart.kt",
            "com/maglev/engine/debrid/DebridModulePart.kt",
            "com/maglev/engine/debug/MaglevDebugModule.kt",
            "com/maglev/engine/debug/PrDebugHooks.kt",
            "com/maglev/engine/watch/MaglevWatchModule.kt",
            "com/maglev/engine/share/MaglevQuickShareModule.kt",
            "com/maglev/engine/browser/MaglevBrowserView.kt",
        ),
    )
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
            manifest.srcFile(maglevAndroidDir.resolve("src/main/AndroidManifest.xml"))
            assets.srcDirs(maglevAndroidDir.resolve("src/main/assets"), "src/main/assets")
            res.srcDir(maglevAndroidDir.resolve("src/main/res"))
            jniLibs.srcDir("src/main/jniLibs")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

androidComponents.onVariants { variant ->
    variant.sources.kotlin?.addGeneratedSourceDirectory(prepareMaglevSources) {
        it.outputDirectory
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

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
