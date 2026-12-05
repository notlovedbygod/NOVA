# Regression report (NOVA vs Spotube 6.1.0)

## Automated comparison
Same machine, same fixtures, `:composeApp:jvmTest`:
* Upstream: 417 tests, 0 failures. NOVA: 431 tests, 0 failures.
* Every upstream test still exists in NOVA and passes (417 + 5 `NovaThemeTest` + 7 `BundledPluginActionTest` + 1 new
  `ThemeSelectionTest` case + 1 `WelcomePagesGalleryTest` = 431).
* One upstream assertion changed on purpose: `ThemeRuntimeTest` expected "no theme" as the default; NOVA's default is
  the NOVA theme. The test keeps checking the stock look through an explicit Millennium selection.

## Intended behaviour changes (not regressions)
| Area | Before | After | Users affected |
|---|---|---|---|
| Default theme | Millennium (stock) when nothing is selected | NOVA | Only users who never picked a theme. An explicit choice (Millennium, Modern, installed) is kept |
| Legacy ids `builtin:blue/orange/lime` | Millennium | Millennium (unchanged) | — |
| Metadata provider | None until the user installs one | Spotify plugin installed and selected on first launch | Only when no metadata provider is selected; never reinstalled after removal |
| App name / icons / ids | Spotube, `org.spotube.spotube` | NOVA, `io.github.notlovedbygod.nova` | Installs side by side; data is **not** migrated from Spotube |
| Desktop data/cache directory | `Spotube` (AppDirs) | `NOVA` | Same as above |
| Update check | team-spotube releases | this repository's releases | — |
| Home title | static | time-of-day greeting | — |
| Support / donation links | Spotube (Patreon, Buy Me a Coffee, Open Collective) | NOVA (DonationAlerts) | All |
| Discord Rich Presence | "Listening to Spotube" (Spotube's Discord app) | "Listening to NOVA" (own app id) | Desktop users with Discord |
| App updates | Update button opened spotube.org/downloads | Downloads + verifies + installs (Android, Windows); AltStore source (iOS); release page elsewhere | Everyone updating NOVA |
| Android widgets | none | Now playing (4×2), Mini player (4×1) | Opt-in (added from the launcher) |
| First-run welcome | 5 steps incl. donation and manual plugin pages | 2 steps: welcome, Spotify sign-in (skippable) | New installs only |

## Risk areas reviewed (by reading the diff)
* **Theme selection**: `normalizeSelectedThemeId` keeps unknown ids → Millennium as before; null → NOVA; removing the
  selected installed theme falls back to the default (NOVA) instead of stock. Covered by `ThemeSelectionTest`.
* **Strings**: "Spotube" → "NOVA" in all 22 string files (default + 21 locales) except attribution/donation/Jam-server/import-error keys, which
  still name Spotube on purpose. `StringsXmlEscapesTest` passes; XML parsed for every locale.
* **Plugin install at start**: runs on a background coroutine after plugin state loads; any failure (missing
  resource, parse error) is logged and skipped, so startup can't fail because of it. Not exercised on a device.
* **Kotlin package** unchanged (`org.spotube.spotube`), so no reflection/GraalVM metadata or deep-link changes.

## Not verified
Device / desktop runtime behaviour (no device, no Windows host, no interactive display) and live Spotify (no
account). See TEST_PLAN.md §3 for the manual checklist still to run.
