# Third-party notices

NOVA is a modified version of **Spotube** and is distributed under the same license,
**GNU Affero General Public License v3.0** (see `LICENSE`). Source code for every distributed build is this
repository at the build's commit.

## Upstream
| Component | Copyright / authors | License | Source |
|---|---|---|---|
| Spotube 6.1.0 (base `29cf840cb8f68a7c31e4dcb34aa0b55ddc0a65fd`) | Kingkor Roy Tirtho and Spotube contributors | AGPL-3.0 | https://github.com/team-spotube/spotube |
| Spotify metadata plugin 1.1.0 (`3d1e83b74dce0ba8495f81c083d51d447d09c729`), bundled as `spotify.smplug` with NOVA's patches in `tools/nova/spotify-plugin-patches/` (0001 no credential logging, 0002 null artist biography) | Sonic Liberation | AGPL-3.0-or-later | https://github.com/sonic-liberation/spotube-plugin-spotify |
| ComposeNativeWebview (`b11ac748…`) | kdroidFilter, KRTirtho and contributors | see its repository | https://github.com/KRTirtho/ComposeNativeWebview |

All other libraries (Compose Multiplatform, Millennium, Koin, Ktor, Coil, Media3, vlcj, Zipline, NewPipe Extractor,
Gobley/UniFFI, …) are upstream Spotube's dependencies, unchanged in NOVA; their versions are pinned in
`gradle/libs.versions.toml`; each library's license is in its published POM / repository. Upstream ships no
in-app license screen and neither does NOVA. NOVA adds no library dependency.

## Trademarks
"Spotify" is a trademark of Spotify AB. NOVA is not affiliated with, endorsed by or sponsored by Spotify or by the
Spotube project. The Spotify plugin is an unofficial, community metadata integration; NOVA plays no audio from
Spotify.

## NOVA's own assets
The NOVA name, logo and icons (`tools/nova/gen_icons.py`, `assets/nova/`) are original work of this fork, released
under the repository license.
