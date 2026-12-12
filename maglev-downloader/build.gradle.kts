plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.maglev.engine"
  compileSdk = 36

  defaultConfig {
    minSdk = 26
    consumerProguardFiles("consumer-rules.pro")
    ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
  }

  sourceSets {
    getByName("main") { jniLibs.srcDirs("src/main/jniLibs") }
  }

  testOptions { unitTests.isReturnDefaultValues = true }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }
}

dependencies {
  implementation(libs.androidx.core.ktx)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.youtubedl.android.library)
  implementation(libs.androidx.media3.muxer)
  implementation(libs.androidx.media3.container)
  implementation(libs.androidx.media3.common)
  implementation(libs.androidx.media3.datasource)
  implementation(libs.androidx.media3.extractor)
  implementation(libs.androidx.media3.inspector)
  testImplementation(libs.junit)
  testImplementation(libs.org.json)
}
