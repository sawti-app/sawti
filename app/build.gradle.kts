plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.android")
}

// The one place the build's version lives. build.sh used to write Build.kt by hand; the task below
// generates the same file before compilation, so nothing depends on a shell script being run first.
val appVersionCode = 34
val appVersionName = "1.0.33"

android {
  namespace = "com.mostafa.music"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.mostafa.music"
    minSdk = 26
    targetSdk = 35
    versionCode = appVersionCode
    versionName = appVersionName
  }

  signingConfigs {
    create("release") {
      val store = System.getenv("SAWTI_KEYSTORE")
      if (store != null && file(store).exists()) {
        storeFile = file(store)
        storePassword = System.getenv("SAWTI_STORE_PASSWORD")
        keyAlias = System.getenv("SAWTI_KEY_ALIAS") ?: "music"
        keyPassword = System.getenv("SAWTI_KEY_PASSWORD") ?: System.getenv("SAWTI_STORE_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      isShrinkResources = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      val cfg = signingConfigs.getByName("release")
      if (cfg.storeFile != null) signingConfig = cfg
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  kotlinOptions {
    jvmTarget = "17"
  }

  sourceSets.getByName("main") {
    java.srcDir(layout.buildDirectory.dir("generated/buildkt"))
  }

  testOptions {
    unitTests.isIncludeAndroidResources = true
    unitTests.isReturnDefaultValues = true
    // Robolectric in a small container: one modest heap, no forked worker zoo
    unitTests.all {
      it.maxHeapSize = "512m"
      it.jvmArgs("-XX:MaxMetaspaceSize=320m", "-Dfile.encoding=UTF-8")
      it.testLogging { events("passed", "failed", "skipped"); showStandardStreams = true }
    }
  }

  packaging {
    resources.excludes += setOf("META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.kotlin_module")
  }
}

// The version file the app reads at runtime, generated rather than committed.
val generateBuildKt by tasks.registering {
  val outDir = layout.buildDirectory.dir("generated/buildkt/com/mostafa/music")
  val code = appVersionCode
  val name = appVersionName
  outputs.dir(outDir)
  doLast {
    val f = outDir.get().file("Build.kt").asFile
    f.parentFile.mkdirs()
    f.writeText(
      """
      package com.mostafa.music

      /** Written by the build: the one place the build's own version lives. */
      object Build {
        const val CODE = $code
        const val NAME = "$name"
      }

      """.trimIndent()
    )
  }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
  dependsOn(generateBuildKt)
}
tasks.named("preBuild") { dependsOn(generateBuildKt) }

dependencies {
  implementation("androidx.core:core-ktx:1.9.0")
  implementation("androidx.recyclerview:recyclerview:1.3.0")
  implementation("androidx.media:media:1.7.0")
  implementation("androidx.media3:media3-common:1.11.2")
  implementation("androidx.media3:media3-exoplayer:1.11.2")
  implementation("androidx.media3:media3-session:1.11.2")
  implementation("androidx.media3:media3-ui:1.11.2")

  testImplementation("junit:junit:4.13.2")
  testImplementation("org.robolectric:robolectric:4.11.1")
  testImplementation("androidx.test:core:1.5.0")
}
