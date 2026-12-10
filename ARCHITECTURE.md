# NOVA architecture

NOVA is a fork of [Spotube](https://github.com/team-spotube/spotube) 6.1.0 (base commit
`29cf840cb8f68a7c31e4dcb34aa0b55ddc0a65fd`). It keeps upstream's architecture and adds a thin layer on top, so
upstream changes can still be merged (see the merge-risk register in UPSTREAM_AUDIT.md).

## Upstream architecture (unchanged)
| Layer | Technology | Where |
|---|---|---|
| UI | Compose Multiplatform + Millennium UI library, Navigation3 | `composeApp/src/commonMain/.../modules/*`, `core/ui` |
| Theming | JSON theme engine (schema 1.4.0): tokens, Millennium components, in-house `AppSlot`s, compiled once per selection by `ThemeRuntime` | `core/ui/theming/engine/` |
| State | ViewModels exposing one `StateFlow<UiState>` per screen; composables only render | `modules/*/…ViewModel.kt` |
| DI | Koin 4 | `core/di/Modules.kt` |
| Storage | DataStore (settings, plugin state, caches) | `core/database/` |
| Network | One Ktor engine through `HttpClientFactory`; GitHub calls through `GitHubClient` | `core/network/` |
| Plugins | Zipline/QuickJS `.smplug` packages, sandboxed, capability- and cookie-domain-restricted | `modules/plugin/`, `:plugin_interfaces` |
| Playback | Media3 (Android), vlcj (desktop), MobileVLCKit (iOS) | platform source sets |
| Native | Rust via Gobley/UniFFI | `composeApp/rust` |
| Desktop packaging | GraalVM native image via Nucleus | `composeApp/build.gradle.kts` |

Metadata (catalog, library, search) and audio (stream resolution) are separate plugin abilities. NOVA keeps them
separate: the Spotify plugin is a metadata provider only.

## What NOVA adds
```
core/branding/AppIdentity.kt       product name, repository, upstream attribution (one place)
core/branding/NovaWordmark.kt      logo + wordmark used by the sidebar
core/ui/theming/engine/NovaTheme.kt  the NOVA design system as a built-in theme document
modules/home/HomeGreeting.kt       time-of-day greeting for the Home header
modules/plugin/BundledPlugins.kt   first-run install of plugins shipped inside the app
composeResources/files/plugins/spotify.smplug   pinned, patched Spotify metadata plugin
tools/nova/                        icon generator, plugin build script + patches
.github/workflows/nova-release.yml Android + Windows CI and draft release
```

### Design system as the default theme
The redesign is a theme document (`builtin:nova`), not a rewrite of the screens:
* `NovaTheme.kt` takes upstream's built-in Modern theme, drops its parameters/vars/tokens/defaults and deep-merges
  NOVA's own (`deepMerge`, override wins, objects merged recursively).
* `BuiltInThemes.DEFAULT_ID = NOVA_ID`. A user who never picked a theme (`selectedThemeId == null`) gets NOVA;
  explicit choices (Millennium, Modern, installed packages) are kept.
* Because every screen already reads its look from the theme engine (Millennium components + `AppSlot`s), one
  document restyles all screens consistently, light and dark, with user-adjustable accent / radius / density
  parameters, and costs nothing at runtime beyond the existing once-per-selection compile.
* Tokens and contrast: DESIGN_SYSTEM.md.

### Bundled Spotify plugin
`BundledPluginInstaller` (Koin, created at start) installs `files/plugins/spotify.smplug` through the regular
`PluginManager.addPluginFromByteArray` path on first launch and selects it as metadata provider only when none is
selected. The decision is a pure function (`decideBundledPluginAction`) with unit tests. Details:
PLUGIN_INTEGRATION.md.

### Identity
Application id `io.github.notlovedbygod.nova` (Android and desktop), its own desktop data directory (`NOVA`), own
icons and name. The Kotlin package stays `org.spotube.spotube` to keep the upstream diff small. The in-app update
check points at this fork's releases.

## Data flow at first launch
1. `PluginManager` loads plugin state (built-in NewPipe audio + LRCLib lyrics).
2. `BundledPluginInstaller` installs the Spotify plugin and selects it for metadata.
3. `ThemeRuntime` compiles NOVA (no theme selected yet) for light and dark.
4. Home shows the greeting and the "sign in to your music provider" state until the user signs in through the
   plugin's WebView login.
