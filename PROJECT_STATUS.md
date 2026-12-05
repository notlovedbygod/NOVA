# Project status — NOVA 1.0.0

**State:** feature-complete for 1.0.0; Android and Windows builds green in CI; not yet tested on a real device,
a Windows machine or with a Spotify account.

## Latest green CI run
[NOVA build #47514636114](https://github.com/notlovedbygod/NOVA/actions/runs/47514636114) (commit `ad0cbba4`),
both jobs passed. Artifacts (kept 14 days):

| File | Size | SHA-256 | Checked here |
|---|---|---|---|
| `NOVA-android-release.apk` | 84,178,966 B | `ea4732411b6d254182d61d6b6efbbac2044bbc6e856520a9cec018a69dd4041f` | `apksigner`: valid v2 signature with the project key (cert SHA-256 `a558b7b5…11745`); `io.github.notlovedbygod.nova` 1.0.0 (1), label NOVA, contains `spotify.smplug`; ABIs arm64-v8a, armeabi-v7a, armeabi, x86, x86_64, mips, mips64 |
| `NOVA-android-release.aab` | 30,349,546 B | `6d48a535324f8999352b263c2b2c638c16e975b156c230105d8a6a83cdc9fad2` | built with the same signing config |
| `NOVA-windows-x86_64-setup.exe` | 60,973,270 B | `911699d269eb2c63ffa92b4b62c2189db6fd58e0650ebf304f37b59a5d7664a6` | NSIS installer (PE32); GraalVM native image; **not code-signed**; not run (no Windows host) |

JVM tests in that run: 430 / 430 passed.

## Acceptance criteria
| Criterion | Status |
|---|---|
| Buildable fork, upstream base recorded, upstream untouched | ✅ base `29cf840c`; INITIAL_BUILD_REPORT.md |
| Android APK + AAB | ✅ built and signed in CI |
| Windows app + installer | ✅ built in CI (unsigned installer) · ⚠️ not launched |
| Spotify plugin bundled, available on first run, default metadata provider | ✅ in the APK, install/selection logic unit-tested · ⚠️ live sign-in/catalog untested (no account) |
| Complete redesign with design system | ✅ as the default theme for all screens (DESIGN_SYSTEM.md, gallery renders) · ⚠️ seen only in renders, not on devices |
| Branding | ✅ name, icons, ids, data dirs |
| Tests | ✅ 430/430 JVM tests (upstream 417/417) · ⚠️ manual checklist (TEST_PLAN.md §3) not run |
| Security review | ✅ static (SECURITY_AUDIT.md); credential logging removed from the plugin |
| Performance | ⚠️ measured off-device only (PERFORMANCE_REPORT.md) |
| CI/CD | ✅ `nova-release.yml`; draft release on manual dispatch |
| Docs | ✅ all required documents |

## Open items
1. Run TEST_PLAN.md §3 on an Android phone and a Windows PC with a Spotify account; report issues.
2. Optional: code-sign the Windows installer (SmartScreen warns until then).
3. Optional: publish a release (Actions → NOVA build → Run workflow → `draft_release`).
4. Repository has only this branch, so no pull request exists; create a base branch if PR review is wanted.
5. The first five commits on the branch are authored as "Claude"; rewriting them needs a force-push (blocked here).
6. Not implemented: features upstream doesn't have (e.g. listening history), on-device performance tuning.

## CI notes (why the workflow looks the way it does)
Private-repository runners are small (2 cores, ~7–8 GB RAM, limited disk). The workflow therefore uses a 3–4 GB
Gradle heap with in-process Kotlin compilation, adds swap (Linux) / a larger pagefile (Windows), removes unused
preinstalled toolchains, and builds the debug APK only when no signing key is configured. Because the key alias
secret is `nova`, GitHub masks the word "nova" as `***` in CI logs.
