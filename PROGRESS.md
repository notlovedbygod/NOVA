# Progress log

| Phase | Status | Evidence |
|---|---|---|
| 0 Environment audit | Done | ENVIRONMENT_AUDIT.md |
| 1 Upstream audit + baseline build | Done | UPSTREAM_AUDIT.md, INITIAL_BUILD_REPORT.md (upstream APK built, 417/417 tests) |
| 2 Feature inventory | Done | FEATURE_INVENTORY.md |
| 3 Architecture | Done | ARCHITECTURE.md |
| 4–5 Design system + redesign | Done as a theme (all screens via the theme engine) + home greeting + wordmark | DESIGN_SYSTEM.md, `NovaTheme.kt`, gallery renders, `NovaThemeTest` |
| 6 Spotify plugin | Done: pinned, patched, built, bundled, first-run install + selection | PLUGIN_INTEGRATION.md, `BundledPluginActionTest`, APK contains the plugin |
| 7 Feature work beyond upstream | Not done (e.g. listening history doesn't exist upstream and wasn't added) | FEATURE_INVENTORY.md |
| 8 Performance | Measured off-device only | PERFORMANCE_REPORT.md |
| 9 Tests | Done for what the environment allows: 430/430 JVM tests | TEST_PLAN.md, TEST_RESULTS.md, REGRESSION_REPORT.md |
| 10 Security | Done (static review) | SECURITY_AUDIT.md |
| 11 Branding | Done: name, icons, ids, data dirs, strings | `tools/nova/gen_icons.py`, `core/branding/` |
| 12 CI/CD | Done: Android (signed APK/AAB) and Windows installer green in CI | `.github/workflows/nova-release.yml`, PROJECT_STATUS.md |
| 13 Docs + release | Done; release is drafted only on manual dispatch | README.md, RELEASE_NOTES.md, BUILD_*.md, INSTALLATION.md |

## Log
* 2026-12-05 — Environment audited; upstream 6.1.0 built (after SDK symlink, Maven mirror, compose-webview from
  source). Design system, plugin bundling, branding and CI implemented.
* 2026-12-05 — Spotify plugin built (needed placeholder properties in a second module; script fixed). NOVA APK built;
  JVM tests 430/430 after updating one upstream test to the new default theme and providing audio fixtures.
  Gallery render found a dark-mode background defect; fixed. CI fixed (runner Android SDK, upstream action versions).
* 2026-12-05 — CI fixed for small private runners (memory, disk); flaky upstream audio test made deterministic.
  Signing secrets added by the owner; run 47514636114 green: signed APK/AAB verified with apksigner, Windows NSIS
  installer built.
* 2026-12-05 — Owner feedback: first-run onboarding replaced by a short NOVA start (welcome → Spotify sign-in);
  donation and manual plugin pages removed. 431/431 JVM tests; pages checked in renders.
* 2026-12-05 — Support links switched to the owner's DonationAlerts page. Two Android widgets added (Now playing,
  Mini player); debug APK builds and lists them; not run on a device (no emulator here).
* 2026-12-05 — Owner report: artist page failed (`biography.text` null). Plugin patch 0002, plugin 1.1.1; NOVA 1.0.1.
* 2026-12-05 — iOS: NOVA branding (name, bundle id, icons, launch screen), unsigned IPA job on manual dispatch.
