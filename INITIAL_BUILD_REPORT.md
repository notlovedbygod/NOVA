# Initial build report (unmodified upstream)

Base: Spotube 6.1.0, commit `29cf840cb8f68a7c31e4dcb34aa0b55ddc0a65fd`, built in a separate worktree before any
NOVA change. Environment: Linux x86_64 container, 4 cores, 15 GB RAM, OpenJDK 21, Android SDK at `/opt/android-sdk`
(see ENVIRONMENT_AUDIT.md). Date: 2026-12-05.

## Result
| Target | Command | Result |
|---|---|---|
| Android debug APK | `./gradlew :composeApp:assembleStableDebug` | **Succeeded** after the environment fixes below. 10 min 51 s (80 tasks, 75 executed, 5 from cache); APK 219,567,610 bytes; `versionName 6.1.0`, `versionCode 48`; native libs for arm64-v8a, armeabi-v7a, armeabi, mips, mips64, x86, x86_64 (debug Rust profile, unminified) |
| Windows installer | `:composeApp:packageGraalvmExe` | Not possible here (native-image needs a Windows host); built in CI instead |

## Problems and fixes (in order)
| # | Error | Cause | Fix |
|---|---|---|---|
| 1 | `Failed to find target with hash string 'android-37'` | The SDK had the platform installed as `android-37.0` | Symlink `platforms/android-37 -> android-37.0` (environment only) |
| 2 | `Could not isolate parameters … ClasspathEntrySnapshotTransform` (also in the webview build) | Dependency downloads failing with HTTP 429 from Maven Central under parallel load | Per-command init script (`-I`, not committed, not global) that puts Google's Maven Central mirror first; `--max-workers=2` |
| 3 | `Could not find dev.nucleusframework:composewebview:0.1.0-SNAPSHOT` | Not published to any repository; upstream CI builds it | Built `KRTirtho/ComposeNativeWebview@b11ac748` and published to mavenLocal |
| 4 | Webview: `:webview-compose:buildNativeLinux` failed | No webkit2gtk development headers in the container | Excluded with `-x` (the Linux desktop WebView native isn't used by Android builds) |
| 5 | Webview: `verifyPublicationCoordinates` failed (iOS modules `unspecified`) | iOS targets can't be built on Linux | Excluded with `-x` |
| 6 | `Plugin 'org.gradle.kotlin.kotlin-dsl' was not found` | The first version of the mirror init script replaced the implicit Gradle Plugin Portal | Init script adds `gradlePluginPortal()` when `pluginManagement` declares no repository |

None of these required a change to the source code. Fixes 4 and 5 are reproduced in the CI workflow; fixes 1, 2 and
6 are local-environment workarounds.

## Warnings seen (upstream, unchanged)
* AGP 9.1.0 "was tested up to compile SDK 36.1" for compileSdk 37.
* KMP "Default Kotlin Hierarchy Template Not Applied Correctly" (documented as expected in AGENTS.md).
* `androidLibrary` block deprecated in `plugin_interfaces`; iOS test tasks disabled on Linux.
