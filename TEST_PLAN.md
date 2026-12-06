# Test plan

Results of each run are recorded in TEST_RESULTS.md; nothing is marked passed without a run.

## 1. Automated (every CI run, `./gradlew :composeApp:jvmTest`)
Upstream's suite (common + JVM tests: theme engine, plugin security, safe zip, cookie policy, Jam sync, local
library, strings, …) plus NOVA's tests:

| Test | Covers |
|---|---|
| `BundledPluginActionTest` (commonTest) | install on first run; select only when no metadata provider is selected; never reinstall after removal; silent upgrade only without new capabilities / cookie domains; no downgrade |
| `NovaThemeTest` (jvmTest) | NOVA compiles with **zero warnings** for every accent × radius × density, dark and light, compact and wide; accents change the primary color; flat interaction; NOVA is the default selection; `deepMerge` semantics |
| `ThemeSelectionTest` (edited) | unset selection → NOVA; legacy ids → Millennium; explicit NOVA kept |
| `BuiltInThemesTest`, `ThemeGalleryTest`, `StringsXmlEscapesTest` (upstream) | built-in theme validity, gallery renders, string resources still valid after the rename |

Integration tests that need external services (`JAM_TEST_URL`, `THEME_BENCH`, `THEMES_DIR`) are skipped unless
their variable is set, as upstream.

## 2. Build verification
| Target | Command | Where |
|---|---|---|
| Android debug APK | `:composeApp:assembleStableDebug` | local + CI |
| Android release APK / AAB | `:composeApp:assembleStableRelease :composeApp:bundleStableRelease` | CI |
| Windows installer | `:composeApp:packageGraalvmExe` | CI (`windows-latest`) |
| Spotify plugin | `tools/nova/build-spotify-plugin.sh` | local |

## 3. Manual checklist (device / desktop)
1. Fresh install: app name NOVA, NOVA icon, NOVA theme (dark by default on a dark system).
2. Settings → Plugins: Spotify listed, version 1.1.1, selected for metadata; NewPipe selected for audio.
3. Sign in to Spotify through the WebView; Home loads sections; search returns tracks/albums/artists/playlists.
   Open an artist that has no biography (fixed crash: `biography.text` null).
4. Open an album, artist and playlist; play a track (audio via NewPipe); queue, seek, next/previous, shuffle, repeat.
5. Lyrics view shows synced lyrics (LRCLib).
6. Library: liked songs, saved albums/artists/playlists, local files tab.
7. Settings → Appearance: switch accent / radius / density; switch to Millennium and back; light/dark/system.
8. Remove the Spotify plugin, restart: it is not reinstalled.
9. Android: notification controls, background playback, rotation, phone and tablet layouts.
10. Windows: tray icon tooltip "NOVA", media keys, window resize from compact to wide.
11. Offline start: app opens, shows the error/empty states instead of crashing.
12. Android widgets: add "NOVA · Now playing" (4×2) and "NOVA · Mini player" (4×1). Idle: "Nothing playing", any tap
    opens the app. While playing: cover, title, artist; play/pause, next (and previous on the large one) control
    playback; the icon follows the play state; swiping NOVA out of recents returns both to idle.
13. Support: sidebar/home "Support NOVA", Settings → Support and the weekly reminder open
    https://dalink.to/notlovedbygod.

14. In-app update (needs a published release newer than the installed one): the update dialog appears on start;
    "Update" shows download progress; Android asks to install and updates in place (data kept); Windows starts the
    setup and NOVA closes; a corrupted download is rejected ("didn't match its checksum"); no network → error with
    "Retry" / "Open download page"; iOS: AltStore/SideStore with the NOVA source offers the update.

Items 3–6 need a Spotify account; 9–10 and 12 need a device / Windows machine. Neither was available in the environment
that produced this fork (see TEST_RESULTS.md).
