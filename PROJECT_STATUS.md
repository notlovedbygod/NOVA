# Project status — NOVA 1.2.0

**State:** released and in use. Android and Windows tested by the owner on their own devices (sign-in to Spotify,
artist pages, widgets, iPhone sideload, Discord presence, in-app update on Android all reported working). Builds for
Android, Windows and iOS are produced by `.github/workflows/nova-release.yml` and published as GitHub releases.

## Releases
| Version | What changed |
|---|---|
| 1.0.0 | First NOVA build: design system, bundled Spotify plugin, branding |
| 1.0.1 | Artist pages without a biography; onboarding; Android widgets; DonationAlerts; iOS IPA; Discord name; in-app updates |
| 1.0.2 | Version and "Check for updates" in Settings → About; release assets trimmed |
| 1.0.3 | Compact update window (logo, versions, short localized highlights) |
| 1.0.4 | Bundled Spotify plugin updates only with NOVA; only English and Russian |
| 1.0.5 | Customizable Android widgets (4 sizes, per-widget settings); Pause on collection pages; card menu with Remove from library |
| 1.0.6 | Update check no longer says "latest version" when GitHub's request limit is used up (falls back to the release's `altstore-source.json`) |
| 1.0.7 | Settings on phones: short list of sections, each its own page; seek bar no longer sticks after a track ends on its own |
| 1.0.8 | Spotify plugin 1.1.2: renews an expiring token before a request and retries once after a 401 |
| 1.0.9 | Android: app update downloads in the background (foreground service, progress notification, "tap to install") |
| 1.1.0 | Listening history (Library → History, on-device only); launch screen until the Spotify plugin has restored its sign-in |
| 1.1.1 | Settings → Appearance → Home screen (reorder, hide, bring back Home sections; carousel/chips switches); one-piece bottom bar on phones |
| 1.1.2 | Discord Rich Presence: "Download NOVA" button opening the download page |
| 1.1.3 | Full-screen "Now playing" on phones with lyrics below; optional cover-color background (Settings → Appearance) |
| 1.1.4 | Seek bar no longer freezes when a swipe starts on it (`PlayerSeekBar`, all players) |
| 1.1.5 | Home heading shows the signed-in account (else NOVA); Profile sheet: sign in/out, switch the active music service, add services; updates download by themselves, Windows installs quietly (Restart / on exit) |
| 1.1.6 | YouTube Music and SoundCloud metadata plugins bundled (pinned, patched); Profile: Log in / Use per service |
| 1.1.7 | Home header: active service's logo instead of the avatar; Devices/Jam header buttons optional (off by default); NOVA CEO link in Support |
| 1.1.8 | Seek bar shows the drag only while a finger is on it (`seekBarValue`), then the sought place until playback arrives |
| 1.1.9 | Desktop volume no longer drops to zero by itself (`VlcVolume`); contains 1.1.8 (not published) |
| 1.2.0 | Built-in theme Glass (`builtin:glass`) with its own phone layout (`tokens.app.layout`: floating glass capsules for the mini player and tabs, Recent strip on Home, segmented Library tabs, grouped Settings, cover-tinted player) and real backdrop blur (`tokens.app.glass`, schema 1.6.0; no cost in other themes) |

Each release carries `NOVA-android-release.apk`, `NOVA-windows-x86_64-setup.exe`, `NOVA-ios-unsigned.ipa`,
`altstore-source.json`, `SHA256SUMS-android.txt` and `SHA256SUMS-windows.txt`. The AAB and the iOS checksum file
stay in the workflow run's artifacts. Releases are created as drafts; the owner publishes them.

## How updates reach users
* Android / Windows: NOVA checks this repository's releases on start (cached for a day) or on Settings → About →
  Check for updates, downloads the asset, verifies it against the `SHA256SUMS-*.txt` and starts the installer.
* iOS: AltStore / SideStore source `https://github.com/notlovedbygod/NOVA/releases/latest/download/altstore-source.json`.
* The bundled Spotify plugin is updated only by shipping a new NOVA build (PLUGIN_INTEGRATION.md).
* New users: download page https://notlovedbygod.github.io/NOVA/ (`site/`, rebuilt by `site.yml` when a release
  is published; needs Settings → Pages → Source: GitHub Actions).

## Tests
`./gradlew :composeApp:jvmTest`: 531 / 531 passed locally for 1.2.0 (the widget's rules are in `WidgetStyleTest`; the
Android rendering itself is checked on a device, TEST_PLAN.md §3 item 12). The manual checklist is TEST_PLAN.md §3.

## Known limitations
* The Windows installer is not code-signed (SmartScreen warns); intentionally left as is.
* The Spotify plugin uses Spotify's unofficial web-player API (PLUGIN_INTEGRATION.md).
* No home-screen widgets on iOS.
* UI languages: English and Russian only; other device languages show English.

## Branches
Work happens on a feature branch; `main` is kept up to date with it after every release.

## CI notes (why the workflow looks the way it does)
Runners are small (2 cores, ~7–8 GB RAM, limited disk). The workflow therefore uses a 3–4 GB Gradle heap with
in-process Kotlin compilation (6 GB for the iOS link), adds swap (Linux) / a larger pagefile (Windows), removes unused
preinstalled toolchains, and builds the debug APK only when no signing key is configured. Because the key alias
secret is `nova`, GitHub masks the word "nova" as `***` in CI logs. A push to the branch cancels a running manual
release run on the same branch (concurrency group): dispatch releases after pushing.
