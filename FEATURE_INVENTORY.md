# Feature inventory (Phase 1)

Base: Spotube 6.1.0 (`29cf840`). Paths: `C/` = `composeApp/src/commonMain/kotlin/org/spotube/spotube/`,
`A/` = `androidMain/...`, `J/` = `jvmMain/...`. "Baseline works" means it compiled in the baseline Android build
(see INITIAL_BUILD_REPORT.md); runtime behaviour on a device or desktop was **not** exercised in this environment
(no emulator, no display, no Spotify account). Compiled audit by Agent A, spot-checked by the orchestrator.

Decision legend — **Keep**: logic preserved untouched; **Restyle**: picks up the NOVA design system through the theme
engine; **Rework**: layout/code changed by NOVA.

| Feature | Main sources | Platforms | NOVA decision |
|---|---|---|---|
| Entry points | `A/MainActivity.kt`, `A/MyApplication.kt`, `J/main.kt`, `C/App.kt`, `C/core/di/*` | both | Keep (window title rebranded) |
| Navigation (Navigation 3, typed `Routes`) | `C/core/navigation/*` | both | Keep (`RoutesSerializationTest` locks the routes) |
| App shell: sidebar, bottom dock, mini-player, desktop player bar, full-screen player, queue sheet | `C/modules/shell/*` | both | Restyle + Rework (branding, sidebar wordmark) |
| Home (featured carousel, genre tabs, browse sections) | `C/modules/home/*`, `C/core/ui/component/FeaturedCarousel.kt` | both | Restyle + Rework (greeting, wordmark) |
| Search (+ recent searches in DataStore, suggestions filtered from recent) | `C/modules/search/*` | both | Restyle |
| Library: playlists / albums / artists / local tracks / downloads, source filter, sort | `C/modules/library/*` | both | Restyle |
| Liked songs | `C/modules/saved_tracks/*` | both | Restyle |
| Listening history | — | — | **Not present upstream**; not added (no data source beyond scrobbling plugins). Documented gap |
| Album / artist / playlist pages, track list, track options | `C/modules/{album,artist,playlist}/*`, `C/core/ui/component/{CollectionView,CollectionDetails,TrackList,TrackOptions}.kt` | both | Restyle |
| Lyrics (synced by default, LRCLib built-in) | `C/modules/lyrics/*` | both | Restyle |
| Queue / playback core, stream proxy and cache | `C/core/audioplayer/*`, `C/core/server/*`, `C/core/playback/*` | both | Keep |
| Android playback: ExoPlayer, audio focus, becoming-noisy, `MediaLibraryService` + notification | `A/core/audioplayer/AudioPlayer.android.kt`, `A/media/PlaybackService.kt` | Android | Keep (notification channel name rebranded) |
| Desktop playback (vlcj), MPRIS/SMTC media keys | `J/core/audioplayer/*`, `J/core/mediacontrol/*` | desktop | Keep |
| Android Auto | media3 browse tree (`A/media/MediaBrowseHelper.kt`), `automotive_app_desc.xml` | Android | Keep (no car-app UI upstream) |
| Downloads | `C/modules/downloads/*` | both | Restyle |
| Local library (on-device files, local playlists) | `C/modules/library/local/*`, `local_tracks/*` | both | Restyle |
| Plugins (Zipline sandbox, permissions, cookie-domain policy, updates) | `C/modules/plugin/*`, `C/core/zipline/*` | both | Keep + **bundled Spotify plugin** (`BundledPlugins.kt`) |
| Metadata guard / provider login (WebView) | `C/modules/plugin/guard/*`, `C/core/webview/*` | both | Restyle |
| Theme engine + theme store | `C/core/ui/theming/*`, `C/modules/settings/Theme*` | both | Keep; NOVA ships as default built-in theme |
| Settings (appearance, cache, desktop, downloads, jam, language, playback, plugins, remote, support, updates) | `C/modules/settings/*` | both | Restyle |
| Group Jam | `C/core/jam/*`, `C/modules/jam/*` | both | Keep (uses upstream's jam server) |
| Remote control / devices | `C/core/remote/*`, `C/core/discovery/*`, `C/modules/devices/*` | both | Keep |
| Discord RPC | `C/core/discord/*` | desktop | Keep (upstream client id) |
| Scrobbling (plugin ability) | `C/core/scrobble/*` | both | Keep |
| Deep links | `C/core/deeplink/*` | Android | Keep — **upstream gap**: no VIEW intent filter, nothing consumes the URI |
| App / plugin / theme update checks | `C/modules/update/*` | both | App update check repointed to the fork's releases |
| Tray, window state, keyboard shortcuts | `J/core/systemtray/*`, `J/core/window/*`, `C/core/shortcuts/AppShortcuts.kt` | desktop | Keep |
| Welcome / onboarding | `C/modules/welcome/*` | both | Replaced: 2 steps (welcome, Spotify sign-in) |
| Blacklist | `C/modules/blacklist/*` | both | Restyle |

## Keyboard shortcuts (desktop, `C/core/shortcuts/AppShortcuts.kt`)
Space play/pause · ←/→ seek · ↑/↓ volume · Alt+← back · Ctrl+, settings · Ctrl+→/← next/previous · Ctrl+↑/↓ volume ·
Ctrl+S shuffle · Ctrl+R loop · Ctrl+K / Ctrl+F search · Ctrl+H home · Ctrl+L library · Ctrl+Shift+L lyrics.
Ctrl and Cmd are equivalent. Covered by `AppShortcutsTest`.

## Image loading
Coil 3.5 with library defaults (no custom `ImageLoader`): memory cache as a share of available memory, disk cache
~2 % of free space clamped by Coil. See PERFORMANCE_REPORT.md.

## Existing tests
58 test classes / 417 `@Test` methods upstream (27 files in `commonTest`, 41 in `jvmTest`), concentrated on the theme
engine, plugins/cookie policy, local library, jam sync, playback queue, routes and shortcuts.
