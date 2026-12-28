# Sawti (صوتي) — build notes

Android music player, package `com.mostafa.music`. Plain `aapt2` + `kotlinc` build, no Gradle.

## Build the APK

Requirements: a JDK 17, the Android SDK with build-tools 35.0.0 and platform android-35, and the
Kotlin compiler the build script expects at `~/tc2/k22/kotlinc` (adjust `build.sh` if yours lives
elsewhere). The third-party jars the app compiles against are in `tools/ex/jars`, and their
resources, already merged, in `tools/ex/merged`.

    export JAVA_HOME=<jdk-17>
    export MPW=<keystore password>
    ./build.sh

`build.sh` writes `out/music.apk` and a generated `src/com/mostafa/music/Build.kt` carrying the
version code and name. It signs with `$HOME/music.p12`, alias `music`; point it at your own keystore
or drop the signing step if you only want an unsigned build. The version code must increase for
Android to accept an update over an installed copy.

## Tests

`test/` holds JUnit + Robolectric tests driven by plain `java` (no Gradle): `Audit`, `QueueProbe`,
`NotifProbe`, `Frames` (writes 720x1600 PNGs to `shots/`), and `LibScale` (3,300 synthetic tracks,
drives the library's Show more path and measures the bitmap cost of the page). They need the harness
classpath listed in `tools/rcp.txt` and `tools/rmon.txt`; those jars are not in this archive.

`tools/layoutcheck/LayoutCheck.java` asks the framework the same question RemoteViews asks when a
launcher inflates a widget layout, and `tools/widgetcheck.py` proves every id the widget provider
sets exists in its layout.

## Layout

    src/com/mostafa/music/   the app
    res/                     layouts, drawables, values
    assets/  fonts/          bundled fonts and art
    test/                    the harness
    tools/                   build and check scripts, third-party jars
    DECISIONS.md             why each build changed what it changed
