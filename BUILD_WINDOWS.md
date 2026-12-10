# Building NOVA for Windows

The Windows app is a GraalVM native image packaged by Nucleus. **It can only be built on Windows** (native-image
does not cross-compile). CI builds it on `windows-latest` (`.github/workflows/nova-release.yml`, job `windows`).

## Requirements
* Windows 10/11 x64, ~15 GB free RAM, ~10 GB disk.
* JDK 21.
* Visual Studio 2022 Build Tools with **Desktop development with C++** (MSVC + Windows SDK). Run the build from an
  **x64 Native Tools Command Prompt** if native-image cannot find `cl.exe`.
* Rust (`rustup`, MSVC toolchain).
* Git for Windows (provides `bash` for the commands below).
* GraalVM CE is downloaded by Nucleus on the first build (or set `GRAALVM_HOME`).

## 1. ComposeNativeWebview (WebView2 backend) into mavenLocal
```bat
git clone https://github.com/KRTirtho/ComposeNativeWebview.git
cd ComposeNativeWebview
git checkout b11ac748de1219f9432338c067a2c5dafef3072a
webview-compose\src\jvmMain\native\windows\build.bat
gradlew.bat :webview-compose:publishToMavenLocal -x :webview-compose:verifyPublicationCoordinates
```

## 2. Run (JVM, fast)
```bat
gradlew.bat :composeApp:run
```

## 3. Installer
```bat
gradlew.bat :composeApp:packageGraalvmExe
```
Output: `composeApp\build\compose\binaries\main\graalvm-exe\*.exe` (CI renames it `NOVA-windows-x86_64-setup.exe`).
`:composeApp:createGraalvmNativeDistributable` builds the unpacked app folder instead
(`composeApp\build\compose\binaries\main\graalvm-app\`). `packageGraalvmMsi` builds an MSI.

A native build takes about 10 minutes and uses all cores.

## Code signing
The installer is **not code-signed** (no certificate is available to this project). Windows SmartScreen will warn
on first run ("Windows protected your PC" → More info → Run anyway). Sign with your own certificate using
`signtool sign /fd SHA256 /tr http://timestamp.digicert.com /td SHA256 /f cert.pfx /p … NOVA-…-setup.exe`.

## Data location
Per-user data and cache directories named `NOVA` (resolved by AppDirs, under `%LOCALAPPDATA%`/`%APPDATA%`),
separate from an installed Spotube.
