# Security and privacy audit (Phase 10)

Scope: what NOVA adds or changes on top of Spotube 6.1.0, plus the bundled third-party plugin. Upstream's own
security model (Zipline sandbox, cookie-domain policy, safe zip extraction, theme package validation, Jam
identity) is inherited unchanged; its tests (`CookieDomainPolicyTest`, `CookieDomainScriptGuardTest`, `SafeZipTest`,
`ThemePackageSecurityTest`, `JamSecurityTest`) are part of the suite NOVA runs.

## Findings
| # | Area | Finding | Severity | Status |
|---|---|---|---|---|
| 1 | Spotify plugin | Logged the `sp_dc` session cookie (a full account credential), the token URL and User-Agent on every token request | High | **Fixed** by `tools/nova/spotify-plugin-patches/0001-no-credential-logging.patch` in the bundled build |
| 2 | Spotify plugin | Downloads its TOTP secret from a third-party GitHub gist at runtime and trusts it | Medium (availability / trust) | Documented in PLUGIN_INTEGRATION.md; cannot be removed without forking the plugin's auth design |
| 3 | Spotify plugin | Uses Spotify's private web-player API with a mimicked token flow; may conflict with Spotify's ToS | Legal/account risk | Documented; user must sign in explicitly; no audio or DRM involvement |
| 4 | Spotify plugin | Its update check points at upstream releases, which (today) still contain finding 1 | Medium | Documented; update requires user action through Spotube's update prompt |
| 5 | Bundled install | Installing a WebView-capable plugin without the usual permission dialog | Design decision | The plugin is reviewed and pinned at build time, installed through the normal validated path, its permissions are listed in plugin management, the WebView opens only when the user taps sign-in, and cookie reads stay restricted to `spotify.com` by the host. Updates that add permissions are never applied silently (`BundledPluginActionTest`) |
| 6 | Build | Plugin packaging needs `local.properties` keys for its live-account tests | Low | The build script writes placeholders only; no real tokens or cookies exist in the repo or CI |
| 7 | App identity | Same data directory as Spotube on desktop would mix data between the two apps | Low | NOVA uses its own application id and its own desktop data/cache directory (`NOVA`) |

## Checklist
* **Secrets in source:** none added. `git grep -nE "sp_dc=|accessToken=[^u]|BEGIN (RSA|EC|OPENSSH) PRIVATE"` finds
  nothing outside documentation. Signing material is read from CI secrets / `local.properties` only (upstream design).
* **Logging:** NOVA's new code logs plugin names, versions and decisions, never cookies, tokens or URLs with
  credentials.
* **Network:** NOVA adds no network endpoint. The app update check now queries the fork's GitHub releases.
* **Telemetry / analytics:** none added (upstream has none either).
* **Local storage:** NOVA adds one settings key (`nova_bundled_plugins_seeded`: plugin id → version).
* **Permissions:** no Android permission added.
* **Dependencies:** no new library dependency. The plugin's dependency tree is its upstream's (Zipline, ktor client
  interfaces through the host, cryptography for TOTP) and runs inside the Zipline sandbox.
* **Third-party plugin review:** `RealCoreAPI.kt` (session, token, login, update check) read in full; the rest of the pinned source searched for network hosts (`open.spotify.com`,
  `api-partner.spotify.com`, `spclient.wg.spotify.com`, `accounts.spotify.com`, `api.github.com`, `gist.githubusercontent.com`), storage keys
  (`credentials`) and WebView usage (login page only, cookie read on the login-status URL only).

## Not done here
No dynamic analysis (no device, no account); no dependency CVE scan tool was available offline. Recommended in CI:
GitHub Dependabot alerts on the fork.
