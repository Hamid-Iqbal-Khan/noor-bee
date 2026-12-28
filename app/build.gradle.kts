import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
}

android {
    // word recordings are played straight from the APK, so keep them uncompressed
    androidResources { noCompress += listOf("ogg", "mp4") }
  namespace = "com.hamidiqbal.noorbee"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.noorbee.newwhiteboard"
    minSdk = 24
    targetSdk = 36
    // Norby build numbering: 3.<build>. CI passes NORBY_BUILD (the GitHub run number).
    // versionCode stays above the Play Store's current 3 and always increases.
    val norbyBuild = (System.getenv("NORBY_BUILD") ?: "0").toInt()
    versionCode = 300 + norbyBuild
    versionName = "3.$norbyBuild"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    // Parent sign-in (Firebase) settings. They are public by design (they ship inside every APK)
    // and live in firebase.properties at the repo root. Left blank, sign-in and Drive backup stay hidden.
    val fb = Properties().apply {
      val f = rootProject.file("firebase.properties")
      if (f.exists()) f.inputStream().use { load(it) }
    }
    fun fbValue(key: String) = (fb.getProperty(key) ?: System.getenv(key) ?: "").trim().replace("\"", "")
    buildConfigField("String", "FIREBASE_API_KEY", "\"${fbValue("FIREBASE_API_KEY")}\"")
    buildConfigField("String", "FIREBASE_APP_ID", "\"${fbValue("FIREBASE_APP_ID")}\"")
    buildConfigField("String", "FIREBASE_APP_ID_TEST", "\"${fbValue("FIREBASE_APP_ID_TEST")}\"")
    buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${fbValue("FIREBASE_PROJECT_ID")}\"")
    buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${fbValue("GOOGLE_WEB_CLIENT_ID")}\"")
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      // Fixed TEST key committed to the repo so every test APK is signed the same way and can
      // update the previous one. Never use it for Google Play (release uses the upload key).
      storeFile = file("${rootDir}/norby-test.keystore")
      storePassword = "norbytest"
      keyAlias = "norbytest"
      keyPassword = "norbytest"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
      // Test builds install side by side with the Play Store app (different id, own label)
      applicationIdSuffix = ".test"
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all { it.testLogging { showStandardStreams = true; events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
    }
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  // implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.okhttp)
  // Parent sign-in, profile and Google Drive backup
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.auth)
  implementation(libs.firebase.firestore)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.play.services.auth)
  implementation(libs.kotlinx.coroutines.play.services)
  // implementation(libs.play.services.location)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}



