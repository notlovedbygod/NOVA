# Spotify (Sonic Liberation) plugin integration

## What it is
[sonic-liberation/spotube-plugin-spotify](https://github.com/sonic-liberation/spotube-plugin-spotify) is an
**unofficial** Spotify **metadata** provider for Spotube's plugin system (AGPL-3.0-or-later, by "Sonic Liberation").
It is a Kotlin/JS Zipline plugin (`.smplug`) that answers search, album, artist, playlist, track, browse and user
library calls through Spotify's web-player GraphQL API, using the session of a Spotify account the user signs in
with.

It is **not** an audio source. NOVA never plays audio from Spotify: playback always goes through an audio plugin
(by default the built-in NewPipe YouTube plugin), which matches Spotify tracks to streams from its own source.
No DRM is touched, no Spotify stream is requested, and no subscription restriction is bypassed.

## Pinned version
| | |
|---|---|
| Commit | `3d1e83b74dce0ba8495f81c083d51d447d09c729` ("chore: bump version to 1.1.0", 2026-11-09) |
| Plugin version | 1.1.0 upstream; NOVA build reports 1.1.2 (patches 0001–0003) so installs that have an older build upgrade silently (same permissions) |
| Plugin API | 0.1.0 — compatible with NOVA's host API 0.2.0 (same major; older minor is accepted by `PluginManager`'s compatibility rule) |
| Capabilities | `network_requests`, `persistent_storage`, `webview` |
| Cookie domains | `spotify.com` (exact host; enforced by Spotube's `CookieDomainPolicy`) |
| Abilities | `metadata` |

## NOVA patches (`tools/nova/spotify-plugin-patches/`)
| Patch | Why |
|---|---|
| `0001-no-credential-logging.patch` | Upstream logs the `sp_dc` session cookie, the token URL (with a TOTP) and the User-Agent to the console on every token request. Plugin console output reaches the app log, so the cookie (a full account credential) would end up in log files. The three log lines are removed; behaviour is otherwise unchanged. |
| `0002-tolerate-null-artist-biography.patch` | Opening an artist without a biography failed with `JsonDecodingException … biography.text` (Spotify sends `"text": null`). `ArtistBiography.text` is now nullable, and the GraphQL client's `Json` coerces nulls in fields that have defaults instead of failing the whole response. Also sets the plugin version to 1.1.1. |
| `0003-refresh-expired-token-on-demand.patch` | Library and other screens failed with `401 Missing/invalid/expired access token` after the phone had been idle: the plugin renewed its token only on a timer, which a phone suspends in the background. Requests now renew the token first when it is about to expire, and retry once with a new token after a 401; one token request runs at a time (a shared `Deferred`; `Mutex.withLock` trips QuickJS's compiler). Plugin version 1.1.2. |

## How it is built
```bash
tools/nova/build-spotify-plugin.sh
```
The script clones the pinned commit, applies the patches, writes **placeholder** test-only properties (BuildKonfig
requires them even for packaging; they are only read by the plugin's live-account tests), runs the production task
`:spotube_plugin_spotify:packageProductionPlugin` (the README's `packageDevelopmentPlugin` is the development variant
and is not used), and copies the result to
`composeApp/src/commonMain/composeResources/files/plugins/spotify.smplug`. The archive is committed so the app
builds without the plugin toolchain; its SHA-256 is recorded in RELEASE_NOTES.md and CI rebuilds it.

## How it is installed (first launch)
`modules/plugin/BundledPlugins.kt` — `BundledPluginInstaller`, a Koin singleton created at start:
1. waits for the plugin state to load;
2. reads the bundled archive from app resources and parses its `plugin.json` with the same reader as a download;
3. decides with `decideBundledPluginAction` (pure, unit-tested in `BundledPluginActionTest`):
   * **not installed, never seeded** → install through `PluginManager.addPluginFromByteArray` (same zip-safety,
     API-compatibility and cookie-domain checks as any user install) and, **only if no metadata provider is selected
     yet**, select it as the metadata provider;
   * **removed by the user after seeding** → never reinstalled;
   * **installed but older** → upgraded silently **only** if it asks for no new capability or cookie domain;
     otherwise left for the regular plugin update flow, which shows a permission review;
   * **same or newer installed** → untouched;
4. records the seeded version in the settings store (`nova_bundled_plugins_seeded`), so upgrades never re-select or
   reinstall against the user's choices.

Result on a fresh install: the plugin is listed in **Settings → Plugins** with its version, author, repository,
license and permissions, is the selected metadata provider, and can be disabled, switched or removed like any
plugin. The built-in NewPipe (audio) and LRCLib (lyrics) plugins stay the defaults for their abilities.

## Authentication
The plugin declares `requiresAuthentication = true`: every catalog call needs a signed-in Spotify account.
Sign-in opens Spotify's own login page in the app's WebView; after login the plugin reads only the `spotify.com`
cookies it declared (enforced host-side), derives a short-lived web-player access token and stores the session in
the plugin's sandboxed persistent storage. NOVA never sees or stores the password.

Until the user signs in, screens that need metadata show the standard "sign in to your music provider" state.

## What works / limitations
Verification status is in TEST_RESULTS.md. In this environment **no Spotify account was available**, so live calls
(search, album / artist / playlist pages, user library) could **not** be executed; what was verified is the
packaging, the API compatibility check, the install/selection logic (unit tests) and the build.

Known limitations and risks (from reading the plugin source):
* **Unofficial API.** It uses Spotify's private web-player GraphQL endpoints and a TOTP scheme that mimics the web
  player's token request. Spotify can change or block this at any time, and using it may conflict with Spotify's
  Terms of Service; accounts are used at the user's own risk.
* **Remote secret source.** The TOTP secret ("nuance") is downloaded at runtime from a GitHub gist controlled by the
  plugin authors (`gist.githubusercontent.com/.../nuances.json`). If that gist changes or disappears, login/refresh
  stops working; its content is trusted by the plugin.
* **No anonymous mode.** Nothing works signed out.
* **Plugin self-update is off for NOVA's build.** The plugin's `checkPluginUpdates` points at the upstream plugin
  releases, which lack NOVA's patches (cookie logging, missing biographies). Since 1.0.4 `PluginUpdateService` skips
  the check while the installed copy is the version NOVA seeded (`BundledPluginInstaller.isNovaBuild`): the plugin
  is updated by shipping a new `spotify.smplug` with NOVA. A copy the user installed from elsewhere (another
  version) still gets upstream updates.
* Metadata only: playback depends on the audio plugin finding a matching stream.

# YouTube Music and SoundCloud plugins (bundled since 1.1.6)

| | YouTube Music | SoundCloud |
|---|---|---|
| Source | [piper-plumber/spotube-plugin-youtube-music](https://github.com/piper-plumber/spotube-plugin-youtube-music) | [artemkaVG/spotube-plugin-soundcloud](https://github.com/artemkaVG/spotube-plugin-soundcloud) |
| Commit | `0e706ce4a500025a4cb7fd08ca4f3b5b0097cccd` (0.2.1) | `9e425792c581294ded7b169a4f2235e90bc7f2b9` (0.1.0) |
| License | AGPL-3.0-or-later | AGPL-3.0-or-later |
| Plugin API | 0.1.0 (accepted by host 0.2.0) | 0.1.0 |
| Capabilities | `persistent_storage`, `network_requests`, `webview` | `network_requests` |
| Cookie domains | `music.youtube.com`, `accounts.google.com` | none |
| Account | required (Google sign-in in the app's WebView) | none (`requiresAuthentication = false`) |
| Archive | `files/plugins/youtube-music.smplug` | `files/plugins/soundcloud.smplug` |

Both are metadata providers only; audio still comes from the audio plugin (NewPipe by default).

NOVA patch `tools/nova/youtube-music-plugin-patches/0001-no-session-logging-no-upstream-updates.patch`: upstream
logs the whole stored session (Google cookies, dataSyncId, visitorData) and every login URL to the console, which
reaches the app log; the patch removes those values from the messages. It also returns no update from
`checkPluginUpdates`, so the patched build is never replaced by an unpatched upstream release (NOVA ships updates).
SoundCloud is built unchanged (it has no update check and logs no credentials).

Build: `tools/nova/build-extra-plugins.sh` (pinned commits, patch, placeholder test-only BuildKonfig values for
YouTube Music, production task, copies both archives into the resources). Installed by `BundledPluginInstaller`
like Spotify, but never selected automatically: only the Spotify entry has `defaultForMetadata = true`
(`BundledPluginArchivesTest` checks the archives and that rule). The Profile's "Log in" selects the service and
starts its sign-in once it has started (after a 1 s grace period, so a restored session isn't asked again).

SHA-256 (1.1.6): YouTube Music `1e40087583f0f54cfd7f52c30ad1d2f788f0f9f56d35a00b491153d8a97d3f75`,
SoundCloud `3f0edd4f0e95dd64872b93c3182f4ea76e8c4ea79a8bdfb5953aea993ce4846b`.
