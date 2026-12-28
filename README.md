# Sawti (صوتي)

Android music player, package `com.mostafa.music`. This is a standard Android Studio project:
open the folder, let it use the bundled Gradle wrapper, press Run.

## Build

    ./gradlew assembleRelease        # signed release APK in app/build/outputs/apk/release/

Requirements: JDK 17, Android SDK with platform android-36 and build-tools 35. The wrapper pins
Gradle 8.11.1, the Android Gradle plugin is 8.10.1 and Kotlin is 2.2.10.

compileSdk is 36 because media3 1.11.2 requires it. minSdk is 26 and targetSdk is 35, so runtime
behaviour is the same as the version this was ported from.

Signing is read from the environment, so no key or password is ever committed:

    SAWTI_KEYSTORE=/path/to/key.p12 SAWTI_STORE_PASSWORD=... SAWTI_KEY_ALIAS=... ./gradlew assembleRelease

Without those the release build is simply unsigned.

## Version

`versionCode` and `versionName` live in `app/build.gradle.kts`. The `generateBuildKt` task writes
`Build.kt` (the version the app reads at runtime) into a generated source folder before compilation,
so nothing depends on running a shell script first.

## Tests

    ./gradlew test

JUnit 4 with Robolectric. `Audit`, `QueueProbe`, `NotifProbe`, `LibScale` and `Frames` are the same
tests that guard the app: `LibScale` seeds 3,300 synthetic tracks and drives the library's Show more
path end to end, and `Frames` renders 720x1600 PNGs into `shots/`.

If the test JVM is killed for memory on a small machine, raise the heap in
`app/build.gradle.kts` under `testOptions` or run one class at a time with `--tests`.

## Layout

    app/src/main/java/com/mostafa/music/   the app
    app/src/main/res/                      layouts, drawables, values, widget xml
    app/src/main/assets/fonts/             bundled fonts
    app/src/test/java/com/mostafa/music/   the test suite
    tools/                                 the widget layout checker and the id checker
    DECISIONS.md                           why each build changed what it changed
