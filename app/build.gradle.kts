import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.net.URI
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Paths
import java.security.MessageDigest
import javax.inject.Inject
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.apache.commons.compress.archivers.zip.ZipFile
import org.gradle.api.DefaultTask
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

buildscript {
  repositories { mavenCentral() }
  dependencies { classpath("org.apache.commons:commons-compress:1.28.0") }
}

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) }
  ndkVersion = "28.2.13676358"

  defaultConfig {
    applicationId = "com.aistudio.klyro.studiox"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  packaging {
    jniLibs {
      // youtubedl-android extracts bundled Python and FFmpeg runtimes from nativeLibraryDir.
      useLegacyPackaging = true
      // These .zip.so files are ZIP containers, not ELF shared objects; do not run llvm-strip on them.
      keepDebugSymbols += "**/*.zip.so"
      pickFirsts += "**/libffmpeg.zip.so"
    }
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }


// youtubedl-android 0.18.1 ships five WebP libraries inside libffmpeg.zip.so
// that remain 4 KB-aligned. Rebuild them for 16 KB-page devices before packaging.
abstract class AlignFfmpeg @Inject constructor(
  private val exec: ExecOperations,
  private val archives: ArchiveOperations,
  private val fs: FileSystemOperations,
) : DefaultTask() {
  @get:InputFiles abstract val ffmpegAar: ConfigurableFileCollection
  @get:Input abstract val webpVersion: Property<String>
  @get:Input abstract val webpSha256: Property<String>
  @get:Input abstract val ndkVersion: Property<String>
  @get:Input abstract val cmakeVersion: Property<String>
  @get:Input abstract val abis: ListProperty<String>
    @get:Internal abstract val ndkDir: DirectoryProperty
  @get:Internal abstract val cmakeDir: DirectoryProperty
  @get:OutputDirectory abstract val outputDir: DirectoryProperty

  private val webpLibs = listOf(
    "libsharpyuv.so",
    "libwebp.so",
    "libwebpdecoder.so",
    "libwebpdemux.so",
    "libwebpmux.so",
  )
  private val abiTriples = mapOf(
    "arm64-v8a" to "aarch64-linux-android",
    "armeabi-v7a" to "arm-linux-androideabi",
    "x86_64" to "x86_64-linux-android",
  )

  @TaskAction
  fun align() {
    val work = temporaryDir.apply { deleteRecursively(); mkdirs() }
    val version = webpVersion.get()
    val bytes = URI("https://storage.googleapis.com/downloads.webmproject.org/releases/webp/libwebp-$version.tar.gz").toURL().readBytes()
    val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    check(hash == webpSha256.get()) { "libwebp $version checksum mismatch" }
    val tarball = File(work, "libwebp.tar.gz").apply { writeBytes(bytes) }
    fs.copy { from(archives.tarTree(tarball)); into(work) }

    val exe = if (System.getProperty("os.name").startsWith("Windows")) ".exe" else ""
    val ndk = ndkDir.get().asFile
    val cmake = cmakeDir.file("bin/cmake$exe").get().asFile
    val ninja = cmakeDir.file("bin/ninja$exe").get().asFile
    val strip = File(File(ndk, "toolchains/llvm/prebuilt").listFiles()!!.single(), "bin/llvm-strip$exe")
    fs.delete { delete(outputDir) }
    abis.get().forEach { abi ->
      val build = File(work, "build-$abi")
      exec.exec {
        commandLine(
          cmake, "-S", File(work, "libwebp-$version"), "-B", build, "-G", "Ninja",
          "-DCMAKE_MAKE_PROGRAM=$ninja", "-DCMAKE_TOOLCHAIN_FILE=$ndk/build/cmake/android.toolchain.cmake",
          "-DANDROID_ABI=$abi", "-DANDROID_PLATFORM=android-24", "-DCMAKE_BUILD_TYPE=Release",
          "-DCMAKE_SHARED_LINKER_FLAGS=-Wl,-z,max-page-size=16384", "-DBUILD_SHARED_LIBS=ON",
          "-DWEBP_ENABLE_SWAP_16BIT_CSP=ON", "-DWEBP_BUILD_LIBWEBPMUX=ON",
          "-DWEBP_BUILD_ANIM_UTILS=OFF", "-DWEBP_BUILD_CWEBP=OFF",
          "-DWEBP_BUILD_DWEBP=OFF", "-DWEBP_BUILD_GIF2WEBP=OFF", "-DWEBP_BUILD_IMG2WEBP=OFF",
          "-DWEBP_BUILD_VWEBP=OFF", "-DWEBP_BUILD_WEBPINFO=OFF", "-DWEBP_BUILD_WEBPMUX=OFF",
          "-DWEBP_BUILD_EXTRAS=OFF",
        )
      }
      exec.exec { commandLine(cmake, "--build", build, "--parallel") }
      val rebuiltWebp = webpLibs.associate { name ->
        val lib = File(build, name)
        check(lib.isFile) { "CMake did not produce $name for $abi" }
        exec.exec { commandLine(strip, "--strip-unneeded", lib) }
        "usr/lib/$name" to lib
      }
      val triple = abiTriples[abi] ?: error("Unsupported ABI: $abi")
      val hostToolchain = File(ndk, "toolchains/llvm/prebuilt").listFiles()?.singleOrNull()
        ?: error("Could not identify the installed NDK host toolchain")
      val libcxx = File(hostToolchain, "sysroot/usr/lib/$triple/libc++_shared.so")
      check(libcxx.isFile) { "NDK libc++_shared.so is missing for $abi" }
      val original = archives.zipTree(ffmpegAar.singleFile)
        .matching { include("jni/$abi/libffmpeg.zip.so") }.singleFile
      val aligned = outputDir.file("$abi/libffmpeg.zip.so").get().asFile.apply { parentFile.mkdirs() }
      val replacements = mutableMapOf<String, File>()
      ZipFile.builder().setFile(original).get().use { zip ->
        replacements.putAll(
          rebuiltWebp.mapKeys { (path, _) -> resolveZipEntry(zip, path) },
        )
        replacements["usr/lib/libc++_shared.so"] = libcxx
        val originalNames = zip.entries.toList().map { it.name }.toSet()
        check(replacements.keys.all { it in originalNames || it == "usr/lib/libc++_shared.so" }) {
          "FFmpeg archive is missing one or more expected WebP library targets for $abi"
        }
        ZipArchiveOutputStream(aligned).use { out ->
          for (entry in zip.entries) {
            val lib = replacements[entry.name]
            if (lib == null) {
              val raw = zip.getRawInputStream(entry)
              if (raw == null) {
                out.putArchiveEntry(
                  ZipArchiveEntry(entry.name).apply {
                    unixMode = entry.unixMode
                    time = entry.time
                  },
                )
                out.closeArchiveEntry()
              } else {
                raw.use { out.addRawArchiveEntry(entry, it) }
              }
            } else {
              out.putArchiveEntry(
                ZipArchiveEntry(entry.name).apply {
                  unixMode = entry.unixMode
                  time = entry.time
                },
              )
              lib.inputStream().use { it.copyTo(out) }
              out.closeArchiveEntry()
            }
          }
          if ("usr/lib/libc++_shared.so" !in originalNames) {
            out.putArchiveEntry(ZipArchiveEntry("usr/lib/libc++_shared.so").apply {
              unixMode = 0x81a4
              time = 0L
            })
            libcxx.inputStream().use { it.copyTo(out) }
            out.closeArchiveEntry()
          }
        }
      }
      check(aligned.isFile && aligned.length() > 0L) {
        "Aligned libffmpeg.zip.so for $abi was not generated"
      }
      ZipFile.builder().setFile(aligned).get().use { zip ->
        val names = zip.entries.toList().map { it.name }
        check(names.containsAll(replacements.keys)) {
          "libffmpeg.zip.so for $abi is missing a rebuilt WebP library or libc++_shared.so"
        }
        // 16 KB page-size compatibility is required for 64-bit Android ABIs.
        // Keep the 32-bit ARM archive patched for its libc++ dependency, without
        // rejecting its legacy 4 KB ELF layout.
        if (abi != "armeabi-v7a") {
          for (entry in zip.entries) {
            if (entry.isUnixSymlink) continue
            val elf = zip.getInputStream(entry).use { it.readBytes() }
            val align = minLoadAlign(elf) ?: continue
            check(align >= 16384) {
              "${entry.name} in libffmpeg.zip.so for $abi is aligned to $align bytes"
            }
          }
        }
      }
    }
  }

  private fun resolveZipEntry(zip: ZipFile, path: String): String {
    var current = path
    repeat(8) {
      val entry = zip.getEntry(current) ?: error("Missing FFmpeg archive entry: $current")
      if (!entry.isUnixSymlink) return current
      val target = zip.getInputStream(entry).bufferedReader().use { it.readText() }.trim()
      val parent = current.substringBeforeLast('/', "")
      val targetPath = Paths.get(target)
      val resolved = if (targetPath.isAbsolute) targetPath else Paths.get(parent).resolve(targetPath)
      current = resolved.normalize().toString().trimStart('/').replace('\\', '/')
    }
    error("Too many symbolic-link levels resolving $path in FFmpeg archive")
  }

  private fun minLoadAlign(elf: ByteArray): Long? {
    if (elf.size < 64 || elf[0] != 0x7f.toByte() || String(elf, 1, 3) != "ELF") return null
    val buf = ByteBuffer.wrap(elf).order(
      if (elf[5] == 1.toByte()) ByteOrder.LITTLE_ENDIAN else ByteOrder.BIG_ENDIAN,
    )
    val is64 = elf[4] == 2.toByte()
    val phoff = if (is64) buf.getLong(0x20) else buf.getInt(0x1c).toLong()
    val phentsize = buf.getShort(if (is64) 0x36 else 0x2a).toInt()
    val phnum = buf.getShort(if (is64) 0x38 else 0x2c).toInt()
    return (0 until phnum).map { phoff.toInt() + it * phentsize }
      .filter { buf.getInt(it) == 1 }
      .minOfOrNull { if (is64) buf.getLong(it + 48) else buf.getInt(it + 28).toLong() } ?: 0L
  }
}

private val YOUTUBEDL_VERSION = "0.18.1"
private val ffmpegPackage by configurations.creating {
  isTransitive = false
  isCanBeConsumed = false
  isCanBeResolved = true
}
private val alignFfmpeg by tasks.registering(AlignFfmpeg::class) {
  description = "Rebuilds 4 KB-aligned WebP libraries inside youtubedl-android FFmpeg for 16 KB pages"
  ffmpegAar.from(ffmpegPackage)
  webpVersion = "1.6.0"
  webpSha256 = "e4ab7009bf0629fd11982d4c2aa83964cf244cffba7347ecd39019a9e38c4564"
  abis = listOf("arm64-v8a", "armeabi-v7a", "x86_64")
  ndkVersion = "28.2.13676358"
  cmakeVersion = "3.22.1"
  ndkDir = androidComponents.sdkComponents.ndkDirectory
  cmakeDir = androidComponents.sdkComponents.sdkDirectory.map { it.dir("cmake/3.22.1") }
  outputDir = layout.buildDirectory.dir("generated/ffmpeg16k")
}
androidComponents.onVariants { variant ->
  variant.sources.jniLibs?.addGeneratedSourceDirectory(alignFfmpeg, AlignFfmpeg::outputDir)
}


// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation("io.github.junkfood02.youtubedl-android:library:$YOUTUBEDL_VERSION")
  implementation("io.github.junkfood02.youtubedl-android:ffmpeg:$YOUTUBEDL_VERSION")
  ffmpegPackage("io.github.junkfood02.youtubedl-android:ffmpeg:$YOUTUBEDL_VERSION@aar")
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.media3.common)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.effect)
  implementation(libs.androidx.media3.transformer)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
