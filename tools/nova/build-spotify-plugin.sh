#!/usr/bin/env bash
# Rebuilds the bundled Spotify metadata plugin (sonic-liberation/spotube-plugin-spotify) from a pinned commit,
# applies NOVA's patches and copies the production .smplug into the app resources.
#
# Usage: tools/nova/build-spotify-plugin.sh [work-dir]
# Needs: git, JDK 21 (the plugin's Gradle wrapper fetches everything else).
set -euo pipefail

REPO="https://github.com/sonic-liberation/spotube-plugin-spotify.git"
COMMIT="3d1e83b74dce0ba8495f81c083d51d447d09c729" # v1.1.0
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
WORK="${1:-$(mktemp -d)}"
OUT="$ROOT/composeApp/src/commonMain/composeResources/files/plugins/spotify.smplug"

if [ ! -d "$WORK/plugin/.git" ]; then
  git clone --quiet "$REPO" "$WORK/plugin"
fi
cd "$WORK/plugin"
git fetch --quiet origin "$COMMIT"
git checkout --quiet --force "$COMMIT"
git clean -fdq
for patch in "$ROOT"/tools/nova/spotify-plugin-patches/*.patch; do
  git apply "$patch"
done

# BuildKonfig reads these for the plugin's *tests* only (live-account fixtures); packaging never embeds real
# values. Placeholders keep configuration from failing. Never put real cookies or tokens here.
for module in spotube_plugin_spotify spotify_gql_client; do
  printf 'accessToken=unused\nspDcCookie=unused\nspTCookie=unused\n' > "$module/local.properties"
done

./gradlew --no-daemon :spotube_plugin_spotify:packageProductionPlugin

ARTIFACT="$(find spotube_plugin_spotify/build -name '*.smplug' -newer spotube_plugin_spotify/local.properties | head -n 1)"
[ -n "$ARTIFACT" ] || { echo "no .smplug produced" >&2; exit 1; }
mkdir -p "$(dirname "$OUT")"
cp "$ARTIFACT" "$OUT"
sha256sum "$OUT"
