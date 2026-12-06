<div align="center">
  <img width="160" src="assets/nova/nova-logo.png" alt="NOVA logo">

# NOVA

A redesigned fork of [Spotube](https://github.com/team-spotube/spotube): a cross-platform, plugin-powered music
player with a modern dark-first design and a bundled Spotify **metadata** plugin.
</div>

## What NOVA changes
- **New design system**, applied to every screen through Spotube's theme engine: dark-first, AA-contrast light
  mode, five accents, adjustable corner radius and density (DESIGN_SYSTEM.md).
- **Spotify metadata plugin bundled** ([sonic-liberation/spotube-plugin-spotify](https://github.com/sonic-liberation/spotube-plugin-spotify) 1.1.0,
  patched to stop logging session cookies and to open artists without a biography), installed and selected on first launch; sign in with your Spotify
  account. Audio still comes from the YouTube (NewPipe) plugin; no Spotify audio or DRM is touched
  (PLUGIN_INTEGRATION.md).
- Own name, icons, application id and data directory, so it installs next to Spotube.
- CI that builds the Android APK/AAB and the Windows installer (`.github/workflows/nova-release.yml`).

Everything else (plugins, playback, lyrics, library, local files, Group Jam, downloads) is Spotube 6.1.0's.

## Download and install
**Download page: https://notlovedbygod.github.io/NOVA/** (latest release for Android, Windows and iPhone).
See INSTALLATION.md. Builds: GitHub Releases of this repository, or the artifacts of the **NOVA build** workflow.

## Build
BUILD_ANDROID.md and BUILD_WINDOWS.md. Short version:
```bash
./gradlew :composeApp:assembleStableDebug   # Android debug APK
./gradlew :composeApp:run                   # desktop (JVM)
./gradlew :composeApp:jvmTest               # tests
```

## Project documents
| | |
|---|---|
| Status | PROJECT_STATUS.md, PROGRESS.md, RELEASE_NOTES.md |
| Design and code | ARCHITECTURE.md, DESIGN_SYSTEM.md, FEATURE_INVENTORY.md, PLUGIN_INTEGRATION.md |
| Audits | ENVIRONMENT_AUDIT.md, UPSTREAM_AUDIT.md, SECURITY_AUDIT.md, PERFORMANCE_REPORT.md |
| Builds and tests | INITIAL_BUILD_REPORT.md, TEST_PLAN.md, TEST_RESULTS.md, REGRESSION_REPORT.md |
| Legal | LICENSE (AGPL-3.0), THIRD_PARTY_NOTICES.md |

## Credits and license
NOVA is based on Spotube by Kingkor Roy Tirtho and the Spotube contributors and, like it, is licensed under the
[AGPL-3.0-or-later](/LICENSE). NOVA is not affiliated with Spotube or Spotify. Upstream's build notes, resources and
credits follow; its intro and download links (which point to spotube.org) were removed.

---

# Upstream: Spotube

<details>
<summary>
<h3 style="display: inline;">🕳️ Building from source [Click to expand]</h3>
</summary>
<hr/>
<a href="https://github.com/team-spotube/spotube/actions"><img alt="GitHub Workflow Status" src="https://img.shields.io/github/actions/workflow/status/KRTirtho/spotube/spotube-release-binary.yml?+label=Build%20Status"></a>

Spotube is a Compose Multiplatform app.

### 1. Prerequisites

- **JDK 21** to run Gradle (the Gradle daemon JDK and GraalVM are provisioned automatically).
- **Rust** (`rustup` + `cargo`), for the `composeApp` library built
  through [Gobley](https://gobley.dev).
- **Android SDK**, only for Android builds.
- **[ComposeNativeWebview](https://github.com/kdroidFilter/ComposeNativeWebview)**, which isn't on
  Maven Central yet. Clone it at the commit pinned as `COMPOSE_WEBVIEW_COMMIT` in [
  `spotube-release-binary.yml`](.github/workflows/spotube-release-binary.yml) and run
  `./gradlew publishToMavenLocal` in it.
- **Linux only: runtime libraries, including VLC.** Needed to run the app, including
  `:composeApp:run`:

  | Distro                   | Command                                                                                                                                                          |
  | ------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
  | Debian/Ubuntu            | `sudo apt-get install libvlc5 vlc-plugin-base libwebkit2gtk-4.1-0 libgtk-3-0 libasound2 libgl1 libxtst6 libxi6 libxrender1`                                      |
  | Fedora                   | `sudo dnf install vlc-libs webkit2gtk4.1 gtk3 alsa-lib mesa-libGL libXtst libXi libXrender` (`vlc-libs` needs [RPM Fusion](https://rpmfusion.org/Configuration)) |
  | Arch / CachyOS / Manjaro | `sudo pacman -S vlc webkit2gtk-4.1 gtk3 alsa-lib libglvnd libxtst libxi libxrender`                                                                              |
  | openSUSE                 | `sudo zypper install libvlc5 libwebkit2gtk-4_1-0 libgtk-3-0 libasound2 Mesa-libGL1 libXtst6 libXi6 libXrender1`                                                  |

  On Ubuntu 24.04+/Debian 13, `libgtk-3-0` and `libasound2` are `libgtk-3-0t64` and `libasound2t64`;
  apt resolves this itself.

### 2. Run in development

Desktop (JVM), fastest edit/run loop
```bash
./gradlew :composeApp:run
```

Android debug APK
```bash
./gradlew :composeApp:assembleStableDebug
```
> Use `./gradlew :composeApp:assembleNightlyDebug` for the nightly channel.

Development builds stay fast: the release-only optimizations below are skipped.

### 3. Build the desktop app

A native build takes **about 10 minutes**, uses **every CPU core** and peaks at **~15 GB of RAM**.
It only happens for the tasks below, never for `run`.

**Native toolchain** (Nucleus downloads GraalVM CE on the first build; set `GRAALVM_HOME` to use
your own):

| OS      | Requirements                                                                                                                                                                                                                                                    |
| ------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Linux   | `gcc`, `zlib` headers, `patchelf`; `rpm` for `.rpm`, `fuse` + `zstd` for `.AppImage`. <br/>Debian/Ubuntu: `sudo apt-get install build-essential zlib1g-dev patchelf rpm fuse zstd`. <br/>Fedora: `sudo dnf install gcc zlib-devel patchelf rpm-build fuse zstd` |
| macOS   | Xcode Command Line Tools (`xcode-select --install`)                                                                                                                                                                                                             |
| Windows | Visual Studio Build Tools with "Desktop development with C++" (use an "x64 Native Tools" prompt if `native-image` can't find MSVC)                                                                                                                              |

**Build and run the app folder:**

```bash
./gradlew :composeApp:createGraalvmNativeDistributable
```
> Output folder: composeApp/build/compose/binaries/main/graalvm-app/

Build and launch in one step
```bash
./gradlew :composeApp:runGraalvmNativeDistributable
```

Keep the `spotube` binary next to the libraries it was built with; it loads them from its own
folder.

**Installers** (each OS builds only its own):

| OS               | Command                                                                 |
| ---------------- | ----------------------------------------------------------------------- |
| Linux            | `./gradlew :composeApp:packageGraalvmDeb :composeApp:packageGraalvmRpm` |
| Linux (AppImage) | `./gradlew :composeApp:packageGraalvmAppImage -PappImage=true`          |
| Windows          | `./gradlew :composeApp:packageGraalvmExe` (or `packageGraalvmMsi`)      |
| macOS            | `./gradlew :composeApp:packageGraalvmDmg`                               |
> Output folder: `composeApp/build/compose/binaries/main/graalvm-<format>`

> [!Tip]
> Add `-Pnightly=true` for the nightly channel (separate icons and name).

<details>
<summary>How the Linux AppImage bundle works</summary>

- [`DownloadLinuxGtkBundleTask`](buildSrc/src/main/kotlin/org/spotube/gradle/DownloadLinuxGtkBundleTask.kt)
  downloads the Ubuntu 24.04 packages (audio-only VLC via
  [vlcj-bundler](https://github.com/team-spotube/vlcj-bundler-gradle-plugin), GTK 3, WebKitGTK 4.1,
  glib-networking), keeps only what GTK/WebKit reach and relocates the libraries with `patchelf`.
  Needs `ar`, `tar`, `zstd`, `readelf`, `patchelf`.
- WebKitGTK has its helper-process path compiled in, so
  [`AppImageEnvironment`](composeApp/src/jvmMain/kotlin/org/spotube/spotube/core/appimage/AppImageEnvironment.kt)
  patches it to a relative path and moves to that directory at startup. It also sets
  `GIO_EXTRA_MODULES` and `WEBKIT_DISABLE_DMABUF_RENDERER=1` (the bundled WebKitGTK 2.44 never
  paints against a newer host Mesa).
- `main()` must call `GraalVmInitializer.initialize()` first: the VLC loader and the environment
  setup read `compose.application.resources.dir`.

</details>

### 4. Native build breaks, JVM works

A native image is a closed world: everything reached through reflection, JNI or JNA (vlcj, Zipline,
NewPipe, ktor, datastore, ...) must be declared at build time. Nucleus generates most of it; the
rest lives in [`composeApp/graalvm/reachability-metadata.json`](composeApp/graalvm/reachability-metadata.json).

Symptoms: `ClassNotFoundException`, `NoSuchMethodException` or `MissingReflectionRegistrationError`
in the native binary, while `:composeApp:run` works.

1. `./gradlew :composeApp:runWithNativeAgent` starts the app on the JVM with GraalVM's tracing agent.
2. Use the broken feature, then **close the window normally**. Ctrl+C discards the recording.
3. Commit the updated JSON in `composeApp/graalvm/` and rebuild.

> [!Tip]
> `./gradlew :composeApp:runGraalvmNative` is a faster debug loop: a quick `-Ob` build that names the
> missing registration.

> [!Warning]
> Keep the hand-written `uk.co.caprica.vlcj.binding.lib.LibVlc` entry, or playback fails to initialize.

### 5. Production vs development builds

Production mode turns on automatically for `package*`, `create*`, `notarize*` and
`nativeImageCompile` tasks. Force it with `-Pproduction=true|false`.

| Area        | Development            | Production                                                                                                               |
| ----------- | ---------------------- | ------------------------------------------------------------------------------------------------------------------------ |
| Rust lib    | fast `debug` profile   | `release` with LTO and stripping (31 MB → 1.8 MB)                                                                        |
| Desktop app | hot-reloadable JVM app | size-optimized (`-Os`) GraalVM native image                                                                              |
| Native libs | all                    | host OS/CPU only; Skia loaded from `lib/`; on Linux ~10 KB `libjvm.so`/`libjava.so` shims instead of the JDK's 28 MB one |

Android picks the Rust profile from its build type.

### 6. Releases

Run [`spotube-release-binary.yml`](.github/workflows/spotube-release-binary.yml) manually
(`workflow_dispatch`) as `stable`, `beta` or `nightly`.

- **Beta:** the stable build as a draft, tagged `v<version>-beta.N`. Set `betaNumber` in
  `composeApp/build.gradle.kts` to N, and back to `null` for stable.
- **Desktop:** each platform (Linux x86_64 and aarch64, Windows, macOS Apple silicon and Intel) builds its installers on its
  own runner.
- **Android:** a signed APK.

</details>
<hr/>

## 📚 Resources

**Core stack**
- [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html)
- [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/)
- [Compose Hot Reload](https://github.com/JetBrains/compose-hot-reload)
- [Koin for KMP](https://insert-koin.io/docs/reference/koin-mp/kmp)
- [Ktor client](https://ktor.io/docs/client-create-multiplatform-application.html)
- [DataStore for KMP](https://developer.android.com/kotlin/multiplatform/datastore)

**Desktop and native**
- [Nucleus](https://github.com/kdroidFilter/Nucleus): desktop packaging and GraalVM integration
- [ComposeNativeWebview](https://github.com/kdroidFilter/ComposeNativeWebview)
- [GraalVM Native Image](https://www.graalvm.org/latest/reference-manual/native-image/) and its
  [reachability metadata](https://www.graalvm.org/latest/reference-manual/native-image/metadata/)
- [Gobley](https://gobley.dev): Rust in Kotlin Multiplatform
- [vlcj](https://github.com/caprica/vlcj): VLC bindings for audio playback

**Plugins**
- [Zipline](https://github.com/cashapp/zipline): runs the JS plugins

## 👥 The Spotube team

- [Kingkor Roy Tirtho](https://github.com/team-spotube) - The Founder, Maintainer and Lead Developer
- [Owen Connor](https://github.com/owencz1998) - The Cool Discord Moderator
- [Piotr Rogowski](https://github.com/karniv00l) - The MacOS Developer
- [Rusty Apple](https://github.com/RustyApple) - The Mysterious Unknown Guy

## 💼 License

Spotube is open source and licensed under the [AGPL-3.0-or-later](/LICENSE) License.

<div align="center"><h4>© Copyright Spotube 2026</h4></div>
