# Environment audit (Phase 0)

Recorded 2026-12-05 in the cloud build container used for this work. This is the machine the
numbers in the build reports come from; it is **not** the developer workstation (Windows 11).

| Item | Value |
|---|---|
| OS | Ubuntu 24.04.5 LTS (Linux 6.18, x86_64), container |
| CPU | Intel Xeon @ 2.30 GHz, 4 vCPU |
| RAM | 15 GiB |
| Disk | ~60 GiB free of a fixed per-session allowance |
| JDK | OpenJDK 21.0.13 (system). Gradle's daemon toolchain (JetBrains JDK 21) is provisioned by foojay |
| Gradle | wrapper 9.4.0 (system Gradle 8.14.3 not used) |
| Kotlin | 2.4.21 (from `gradle/libs.versions.toml`, via the Gradle plugin) |
| Android SDK | installed for this work into `/opt/android-sdk`: cmdline-tools 13114758, `platforms;android-37.0`, `build-tools;37.0.0`, `platform-tools`, `ndk;30.0.16248370` |
| Rust | rustc / cargo 1.97.0; Android targets are added by Gobley's `rustUpTargetAdd*` tasks |
| Node | 22.23.5 (only needed for theme-schema tooling) |
| Git | 2.43.0 |
| Windows packaging | **not available** (no Windows host, no WiX/NSIS; GraalVM native-image cannot cross-compile) |
| Network | HTTPS through an egress proxy; Maven Central answered HTTP 429 when two Gradle builds resolved at once |
| Agents / MCP | Claude Code sub-agents are available; this run executed the phases inline in one session (see PROGRESS.md) |

## Quirk: `android-37` platform
`compileSdk = 37` makes AGP look for the hash string `android-37`, but the SDK manager only ships
`platforms;android-37.0` (installed into `platforms/android-37.0`). The first build failed with
`Failed to find target with hash string 'android-37'`. Fix used here:

```bash
ln -s android-37.0 "$ANDROID_HOME/platforms/android-37"
```

GitHub's hosted runners already carry the platform, so CI needs no workaround.

## What this machine can build
| Artifact | Possible here? | Notes |
|---|---|---|
| Android debug APK | yes | `:composeApp:assembleStableDebug` |
| Android release APK / AAB | yes, unsigned or debug-signed | no release keystore exists; see BUILD_ANDROID.md |
| Linux desktop (JVM) | yes | not a deliverable of this fork |
| Windows app + installer | **no** | built by the `nova-release.yml` workflow on `windows-latest` |
