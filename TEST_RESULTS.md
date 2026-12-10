# Test results

Environment: Linux x86_64 container (4 cores, 15 GB), OpenJDK 21, 2026-12-05. Only what is listed as run was run.

## Automated — `./gradlew :composeApp:jvmTest --rerun-tasks`
| | Upstream 6.1.0 (`29cf840c`) | NOVA (branch HEAD) |
|---|---|---|
| Test classes | 58 | 61 |
| Tests | 417 | 431 |
| Failures / errors | 0 / 0 | 0 / 0 |
| Wall time | 1 min 12 s | — (rerun with `--rerun-tasks`, not timed) |

New / changed NOVA tests, all passing: `NovaThemeTest` (5), `BundledPluginActionTest` (7), `ThemeSelectionTest`
(4, one added), `ThemeRuntimeTest` (6, one adjusted: the default selection is now NOVA), `ThemeGalleryTest`
(renders NOVA dark/light plus two parameter combinations), `WelcomePagesGalleryTest` (renders the onboarding
pages: welcome, sign-in preparing/login/connected, dark and light; inspected by eye).

Notes, so the numbers are read correctly:
* `AudioPlayerTest` (26 tests) needs libVLC and five audio files that upstream doesn't ship; without them all 26
  fail in setup (seen in NOVA's first run; the test is unchanged from upstream, so upstream behaves the same). They were run with libVLC 3.0.20 installed and five generated 20 s sine-tone WAVs
  in `composeApp/src/jvmTest/resources/test-audio/` (not committed); CI does the same.
* `JamRoomClientIntegrationTest` / `JamSessionSimulationTest` need `JAM_TEST_URL` (a running jam-server); without it
  they return early and are reported as passed. No jam-server was run.
* First NOVA run: 27 failures = the 26 `AudioPlayerTest` (missing fixtures, environment) + `ThemeRuntimeTest`
  asserting the old default (no theme). The latter was updated to the new intended default; it now also asserts that
  an explicit Millennium selection still gives the stock look.

## Visual check (ThemeGalleryTest renders, inspected by eye)
`composeApp/build/theme-gallery/nova-*.png`. The first render showed a defect in dark mode: the background glow
was semi-transparent and let the white base layer through. Fixed (opaque tint); re-rendered dark, light, Ember dark
(radius 18, spacious) and Lagoon light (radius 4, compact): consistent, readable.

## Builds
| Build | Result |
|---|---|
| Upstream `assembleStableDebug` | Passed, 10 min 51 s (cold), APK 219,567,610 B |
| NOVA `assembleStableDebug` | Passed, 1 min 48 s (warm caches from the upstream build), APK 220,361,759 B, `io.github.notlovedbygod.nova` 1.0.0 (1), contains `files/plugins/spotify.smplug` |
| Spotify plugin `packageProductionPlugin` (patches 0001–0003, version 1.1.2) | Passed, 907,742 B, SHA-256 `9a81fea8…ff39d51800` (built through a Maven Central mirror) |
| Android release APK/AAB, Windows installer | CI only — see "CI" below |

## CI (`.github/workflows/nova-release.yml`)
Run [47514636114](https://github.com/notlovedbygod/NOVA/actions/runs/47514636114): Android job (430/430 JVM tests,
signed release APK + AAB) and Windows job (installer) passed. Earlier runs failed for runner reasons, fixed in the
workflow: `setup-android@v3` error, out of memory (Linux runner killed; native-image OOM on Windows), out of disk.
One upstream test, `AudioPlayerTest.load with autoPlay false stays paused`, failed once on CI because it waited a
fixed 200 ms; it now waits for the PAUSED state (up to 4 s). Artifacts and checksums: PROJECT_STATUS.md.

## Not tested (no means in this environment)
* Live Spotify: sign-in, search, browse, library (no account).
* Playback on a device, notification controls, Android UI on phone/tablet, Windows UI (no device, no Windows host).
* The app was not launched interactively (headless container); screens were checked through the theme gallery
  renders only.

## Owner checks on real devices (reported 2026-12-06)
Reported working by the owner on their Android phone, Windows PC and iPhone: Spotify sign-in and artist pages,
Android widgets, the iOS sideloaded build, Discord Rich Presence, and the in-app update on Android (1.0.1 → 1.0.2).
1.0.4 locally: `./gradlew :composeApp:jvmTest` 442 / 442 passed; `:composeApp:assembleStableDebug` builds.
