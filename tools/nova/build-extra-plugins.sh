#!/usr/bin/env bash
# Rebuilds the bundled YouTube Music and SoundCloud metadata plugins from pinned commits, applies NOVA's patches and
# copies the production .smplug files into the app resources (see PLUGIN_INTEGRATION.md).
#
# Usage: tools/nova/build-extra-plugins.sh [work-dir]
# Needs: git, JDK 21 (each plugin's Gradle wrapper fetches everything else).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
WORK="${1:-$(mktemp -d)}"
OUT_DIR="$ROOT/composeApp/src/commonMain/composeResources/files/plugins"

# build <name> <repo> <commit> <gradle module> <output file> [patch dir]
build() {
  local name="$1" repo="$2" commit="$3" module="$4" out="$5" patches="${6:-}"
  local dir="$WORK/$name"
  [ -d "$dir/.git" ] || git clone --quiet "$repo" "$dir"
  (
    cd "$dir"
    git fetch --quiet origin "$commit"
    git checkout --quiet --force "$commit"
    git clean -fdq
    if [ -n "$patches" ]; then
      for patch in "$patches"/*.patch; do git apply "$patch"; done
    fi
    # BuildKonfig reads these for the plugin's *tests* only; packaging never embeds them. Never put real values here.
    if [ "$name" = youtube-music ]; then
      printf 'cookie=unused\nvisitorId=unused\ndataSyncId=unused\n' > "$module/local.properties"
    fi
    ./gradlew --no-daemon --no-configuration-cache "clean" ":$module:packageProductionPlugin"
    cp "$module/build/distributions/plugin-production.smplug" "$OUT_DIR/$out"
  )
  sha256sum "$OUT_DIR/$out"
}

mkdir -p "$OUT_DIR"
build youtube-music https://github.com/piper-plumber/spotube-plugin-youtube-music.git \
  0e706ce4a500025a4cb7fd08ca4f3b5b0097cccd spotube_plugin_youtube_music youtube-music.smplug \
  "$ROOT/tools/nova/youtube-music-plugin-patches"
build soundcloud https://github.com/artemkaVG/spotube-plugin-soundcloud.git \
  9e425792c581294ded7b169a4f2235e90bc7f2b9 spotube_plugin_soundcloud soundcloud.smplug
