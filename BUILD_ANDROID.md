# Building NOVA for Android

## Requirements
* JDK 21 (runs Gradle; the daemon JDK is provisioned by the wrapper's toolchain settings).
* Android SDK with platform **android-37** and build-tools (AGP 9.1). If Gradle reports
  `Failed to find target with hash string 'android-37'` while the SDK manager installed `android-37.0`, link it:
  `ln -s android-37.0 $ANDROID_HOME/platforms/android-37`.
* Rust (`rustup`), for the Gobley/UniFFI native library (Android targets are added automatically).
* `dev.nucleusframework:composewebview:0.1.0-SNAPSHOT` in mavenLocal (not published anywhere):

```bash
git clone https://github.com/KRTirtho/ComposeNativeWebview.git && cd ComposeNativeWebview
git checkout b11ac748de1219f9432338c067a2c5dafef3072a
./gradlew :webview-compose:publishToMavenLocal -x :webview-compose:buildNativeLinux -x :webview-compose:verifyPublicationCoordinates
```
(The two excluded tasks build the Linux desktop WebView natives and check iOS coordinates; Android doesn't use them.
Leave them in on a machine that has webkit2gtk headers and macOS respectively.)

## Build
```bash
./gradlew :composeApp:assembleStableDebug
```
Output: `composeApp/build/outputs/apk/stable/debug/`. Installable on any device (debug keystore).

```bash
./gradlew :composeApp:assembleStableRelease :composeApp:bundleStableRelease
```
Outputs: `composeApp/build/outputs/apk/stable/release/` and `composeApp/build/outputs/bundle/stableRelease/`.

`nightly` instead of `stable` builds the beta channel (`.nightly` id suffix, its own icon and name).

## Signing
Release signing is read from `composeApp/local.properties` (never committed):
```
release.signing.storeFile=/absolute/path/nova-release.jks
release.signing.storePassword=…
release.signing.keyAlias=…
release.signing.keyPassword=…
```
Without it the release APK/AAB are **unsigned** and cannot be installed or uploaded as-is. Create a key with
`keytool -genkeypair -v -keystore nova-release.jks -keyalg RSA -keysize 4096 -validity 10000 -alias nova`.
In CI the same values come from the secrets `NOVA_KEYSTORE` (base64 of the .jks), `NOVA_KEYSTORE_PASSWORD`,
`NOVA_KEYSTORE_KEY_ALIAS`, `NOVA_KEYSTORE_KEY_PASSWORD`. No signing key exists in this repository.

When the release key is configured, debug builds are signed with it too (upstream behaviour), so debug and release
can be installed over each other.

## Rebuilding the bundled Spotify plugin (optional)
The `.smplug` is committed. To rebuild it from the pinned source: `tools/nova/build-spotify-plugin.sh`
(see PLUGIN_INTEGRATION.md).

## iOS (macOS only)
Needs Xcode, CocoaPods, JDK 21 and Rust. Publish compose-webview to mavenLocal (as in the CI `ios` job), run
`pod install --project-directory=iosApp`, then open `iosApp/iosApp.xcworkspace` (not the `.xcodeproj`) and run, or
build the unsigned IPA exactly as `.github/workflows/nova-release.yml` (`ios` job) does. To sign with your own team,
set `TEAM_ID` in `iosApp/Configuration/Config.xcconfig` (the bundle id becomes `io.github.notlovedbygod.nova<TEAM_ID>`).

## Tests
```bash
./gradlew :composeApp:jvmTest
```
