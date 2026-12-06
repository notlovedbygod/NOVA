#!/usr/bin/env python3
# Writes the AltStore / SideStore source (altstore-source.json) for a NOVA release.
# Usage: altstore_source.py <ipa> <version> <build> <repo> <out>
# The source points at the IPA attached to release v<version>; users add the stable URL
# https://github.com/<repo>/releases/latest/download/altstore-source.json once, and AltStore/SideStore
# then offer every newer release as an update.
import datetime
import json
import os
import sys

ipa, version, build, repo, out = sys.argv[1:6]
base = f"https://github.com/{repo}"
tag = f"v{version}"
source = {
    "name": "NOVA",
    "identifier": "io.github.notlovedbygod.nova.source",
    "sourceURL": f"{base}/releases/latest/download/altstore-source.json",
    "website": base,
    "apps": [{
        "name": "NOVA",
        "bundleIdentifier": "io.github.notlovedbygod.nova",
        "developerName": "notlovedbygod",
        "subtitle": "Open-source music player (Spotube fork)",
        "localizedDescription": "NOVA is an open-source music player based on Spotube. Audio comes from YouTube; "
                                "Spotify is used for metadata only.",
        "iconURL": f"https://raw.githubusercontent.com/{repo}/{tag}/assets/nova/nova-logo.png",
        "tintColor": "#8B7CFF",
        "category": "entertainment",
        "versions": [{
            "version": version,
            "buildVersion": build,
            "date": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
            "localizedDescription": f"NOVA {version}. See {base}/releases/tag/{tag}",
            "downloadURL": f"{base}/releases/download/{tag}/{os.path.basename(ipa)}",
            "size": os.path.getsize(ipa),
            "minOSVersion": "18.2",
        }],
        "appPermissions": {"entitlements": [], "privacy": {}},
    }],
    "news": [],
}
with open(out, "w", encoding="utf-8") as f:
    json.dump(source, f, indent=2)
