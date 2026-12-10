# Performance report

Only measured numbers are listed. Machine: Linux x86_64 container, 4 cores, 15 GB RAM, OpenJDK 21. No device or
Windows host was available, so there are **no on-device measurements** (startup time, memory, jank, battery).

## UI rendering — `ThemePerformanceTest` (opt-in benchmark, extended to include NOVA)
`THEME_BENCH=1 ./gradlew :composeApp:jvmTest --tests '*ThemePerformanceTest*' -i`: average time per frame of a
scrolling 400-row track list rendered off-screen with Skia on the CPU (`ImageComposeScene`, 1000×700, 90 frames,
after JIT warm-up), and the average `compileTheme` time (15 runs, first 5 dropped). Three runs:

| Run | Stock (Millennium) | Modern | **NOVA** | compileTheme Modern | **compileTheme NOVA** |
|---|---|---|---|---|---|
| 1 | 22.0 ms | 7.6 ms | 7.4 ms | 8.1 ms | 5.6 ms |
| 2 | 21.5 ms | 8.1 ms | 7.0 ms | 7.4 ms | 4.9 ms |
| 3 | 21.2 ms | 7.4 ms | 7.6 ms | 6.9 ms | 5.2 ms |

Reading: NOVA renders this screen about as fast as Modern and roughly 3× faster than the stock look in this
CPU-rendered benchmark, because it turns off shadows, glow and lighting effects (the costliest draw operations).
Absolute numbers are not device frame times (no GPU); only the ratios are meaningful. Theme compilation (~5 ms)
happens once per theme/palette/parameter change, off the main thread (`ThemeRuntime`), never per frame.

## Package size
| Artifact | Upstream 6.1.0 | NOVA | Difference |
|---|---|---|---|
| Android `stableDebug` APK (all ABIs, debug Rust, unminified) | 219,567,610 B | 220,361,759 B | +794,149 B (+0.36 %), the bundled 905 KB `spotify.smplug` (compressed in the APK) plus icons |

Release (minified, release Rust) and Windows installer sizes come from CI artifacts; they are not measured here.

## Startup work added by NOVA
* `BundledPluginInstaller`: one background coroutine; after plugin state loads it reads a 905 KB resource and the
  plugin's `plugin.json`, then (first launch only) installs the plugin. On later launches it reads the resource and
  compares versions, then stops. Not measured on a device.
* Theme: NOVA is compiled by the existing `ThemeRuntime` in place of "no theme"; cost ≈ the compileTheme column above
  ×2 (light + dark), off the main thread.

## Build times (this machine)
| Build | Time |
|---|---|
| Upstream `assembleStableDebug`, cold caches | 10 min 51 s |
| NOVA `assembleStableDebug`, warm caches | 1 min 48 s |
| `:composeApp:jvmTest` upstream (incremental, after the APK build) | 1 min 12 s |

## Not done
Coil cache tuning, image downsampling audits, baseline profiles and on-device profiling were not done: there was no
device to measure the effect, and upstream already bounds cover sizes (local covers to 480 px) and uses Coil's
default memory/disk caches.
