# Upstream audit (Phase 0/1)

## Selected base
| | |
|---|---|
| Upstream | https://github.com/team-spotube/spotube |
| Branch | `master` (only long-lived branch; `dev` is merged into it per release) |
| Base commit | `29cf840cb8f68a7c31e4dcb34aa0b55ddc0a65fd` — "Merge pull request #3279 from team-spotube/dev", 2026-12-01 |
| Release at base | **6.1.0** (`chore(release): 6.1.0`, tag `v6.1.0`); latest stable tag at audit time |
| History | full upstream history (2480 commits) imported into this fork; `upstream` remote points at the original |

The fork never pushes to the upstream repository.

## Technology (verified from source, not README)
* **Kotlin Compose Multiplatform** (Kotlin 2.4.21, Compose MP 1.12.2), Gradle modules `:composeApp`, `:plugin_interfaces`,
  `:js_plugin_example`. **Not Flutter**: pre-6.0 Flutter instructions in older docs do not apply.
* UI kit: **Millennium** (`org.spotube.millennium:millennium:0.2.0`, Maven Central), Spotube's own component library,
  themed by a JSON **theme engine** (`core/ui/theming/engine`, schema 1.4.0) that covers both Millennium components and
  the app's own components ("AppSlots").
* Navigation: `multiplatform-nav3-ui` (Navigation 3) with typed `Routes`.
* DI: Koin 4.2. Storage: AndroidX DataStore (preferences files under the app data dir). Network: Ktor 3.5 (OkHttp engine).
* Images: Coil 3.5.
* Playback: Android Media3 1.10 (ExoPlayer + MediaSession service); desktop vlcj 4.12 (libVLC bundled by the
  `org.spotube.vlcj-bundler` plugin). iOS VLCKit (out of scope here).
* Native code: a Rust crate (`composeApp/Cargo.toml`) bound with UniFFI via Gobley; built for each Android ABI and the
  desktop host.
* Plugins: Zipline (QuickJS) sandbox running Kotlin/JS `.smplug` packages; plugin API version **0.2.0**
  (`PLUGIN_API_VERSION`, `modules/plugin/PluginManager.kt`). Built-in (native Kotlin) plugins: NewPipe YouTube (audio),
  LRCLib (lyrics). No metadata provider is built in.
* Desktop distribution: GraalVM native image through the Nucleus plugin (`packageGraalvm{Exe,Msi,...}`), WebView via
  `dev.nucleusframework:composewebview` **0.1.0-SNAPSHOT, which is not published**: upstream CI builds it from
  `KRTirtho/ComposeNativeWebview@b11ac748…` (natives per OS) and publishes it to `mavenLocal` before building.

## Build entry points
| Target | Command |
|---|---|
| Android debug | `./gradlew :composeApp:assembleStableDebug` |
| Android release | `./gradlew :composeApp:assembleStableRelease` / `bundleStableRelease` (signing from `local.properties`) |
| Desktop run | `./gradlew :composeApp:run` (needs the compose-webview SNAPSHOT in mavenLocal) |
| Windows installer | `./gradlew :composeApp:packageGraalvmExe` on Windows (same requirement) |
| Tests | `./gradlew :composeApp:jvmTest` |

## Merge risk register (for future upstream syncs)
Files this fork changes that upstream also edits often:
* `core/ui/theming/engine/BuiltInThemes.kt`, `ThemePackageRepository.kt`, `PrecompiledTheme.kt` — NOVA default theme.
* `modules/settings/ThemeStoreViewModel.kt`, `modules/settings/sections/ThemesPanel.kt` — NOVA theme card.
* `modules/plugin/PluginManager.kt` — two members opened up for the bundled-plugin installer.
* `core/di/Modules.kt` — one Koin registration.
* Branding: Android `strings.xml` app name, launcher icons, desktop package name.
Everything else NOVA adds lives in new files (`NovaTheme.kt`, `BundledPlugins.kt`, `tools/nova/`), so upstream merges
should mostly be conflict-free.
