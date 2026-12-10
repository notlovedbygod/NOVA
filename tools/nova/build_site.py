#!/usr/bin/env python3
"""Builds the NOVA download page (site/) into an output folder for GitHub Pages.

The page is static: the latest published release (version, date, asset links,
sizes and SHA-256 digests) is baked in at build time, because browsers can't
read release downloads cross-origin. Every {{key}} placeholder in index.html
must be filled, otherwise the build fails instead of deploying a broken page.

Usage: build_site.py <owner/repo> <out dir>
Reads GITHUB_TOKEN (optional) to avoid the unauthenticated API rate limit.
Needs the `qrcode` package for the Android QR code.
"""
import html
import json
import os
import re
import shutil
import sys
import urllib.parse
import urllib.request
from datetime import datetime
from pathlib import Path

import qrcode
import qrcode.image.svg

ROOT = Path(__file__).resolve().parents[2]
SITE = ROOT / "site"
LOGO = ROOT / "assets" / "nova" / "nova-logo.png"

ASSETS = {
    "android": "NOVA-android-release.apk",
    "windows": "NOVA-windows-x86_64-setup.exe",
    "ios": "NOVA-ios-unsigned.ipa",
}
ALTSTORE_SOURCE = "altstore-source.json"

RU_MONTHS = ["января", "февраля", "марта", "апреля", "мая", "июня", "июля",
             "августа", "сентября", "октября", "ноября", "декабря"]


def latest_release(repo: str) -> dict:
    request = urllib.request.Request(
        f"https://api.github.com/repos/{repo}/releases/latest",
        headers={"Accept": "application/vnd.github+json", "User-Agent": "nova-site-build"},
    )
    token = os.environ.get("GITHUB_TOKEN")
    if token:
        request.add_header("Authorization", f"Bearer {token}")
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def size_label(size: int) -> tuple[str, str]:
    mb = round(size / 1_000_000)
    return f"{mb} МБ", f"{mb} MB"


def qr_svg(url: str) -> str:
    image = qrcode.make(url, image_factory=qrcode.image.svg.SvgPathImage, border=0,
                        error_correction=qrcode.constants.ERROR_CORRECT_M)
    svg = image.to_string(encoding="unicode")
    # Drop the XML prologue and the fixed mm size so CSS can scale it.
    svg = re.sub(r"^<\?xml[^>]*\?>\s*", "", svg)
    svg = re.sub(r'\s(width|height)="[^"]*"', "", svg, count=2)
    return svg


def page_values(repo: str, release: dict) -> dict:
    assets = {asset["name"]: asset for asset in release.get("assets", [])}
    missing = [name for name in [*ASSETS.values(), ALTSTORE_SOURCE] if name not in assets]
    if missing:
        raise SystemExit(f"Latest release {release.get('tag_name')} lacks assets: {', '.join(missing)}")

    published = datetime.fromisoformat(release["published_at"].replace("Z", "+00:00"))
    owner, name = repo.split("/", 1)
    values = {
        "repo": repo,
        "site_url": f"https://{owner.lower()}.github.io/{name}/",
        "version": release["tag_name"],
        "release_url": release["html_url"],
        "date_iso": published.isoformat(),  # full timestamp: the page shows it in the visitor's time zone
        "date_ru": f"{published.day} {RU_MONTHS[published.month - 1]} {published.year}",
        "altstore_source_enc": urllib.parse.quote(
            f"https://github.com/{repo}/releases/latest/download/{ALTSTORE_SOURCE}", safe=""),
    }
    for key, file_name in ASSETS.items():
        asset = assets[file_name]
        digest = asset.get("digest") or ""
        sha = digest.removeprefix("sha256:") if digest.startswith("sha256:") else ""
        values[f"{key}_url"] = asset["browser_download_url"]
        values[f"{key}_size_ru"], values[f"{key}_size_en"] = size_label(asset["size"])
        values[f"{key}_sha"] = sha
        values[f"{key}_sha_short"] = f"{sha[:8]}…{sha[-8:]}" if sha else "—"
    return values


def render(template: str, values: dict) -> str:
    escaped = {key: html.escape(str(value), quote=True) for key, value in values.items()}
    escaped["android_qr"] = qr_svg(values["android_url"])  # trusted markup, generated here
    rendered = re.sub(r"\{\{(\w+)\}\}", lambda m: escaped.get(m.group(1), m.group(0)), template)
    left = sorted(set(re.findall(r"\{\{(\w+)\}\}", rendered)))
    if left:
        raise SystemExit(f"Unfilled placeholders: {', '.join(left)}")
    return rendered


def main() -> None:
    if len(sys.argv) != 3:
        raise SystemExit(__doc__)
    repo, out = sys.argv[1], Path(sys.argv[2])
    release = latest_release(repo)
    values = page_values(repo, release)

    # Never wipe a folder: a wrong argument must not delete anything.
    if out.exists() and any(out.iterdir()):
        raise SystemExit(f"{out} is not empty")
    out.mkdir(parents=True, exist_ok=True)
    for path in SITE.iterdir():
        if path.name != "index.html" and path.is_file():
            shutil.copy2(path, out / path.name)
    shutil.copy2(LOGO, out / "logo.png")
    (out / "index.html").write_text(render((SITE / "index.html").read_text("utf-8"), values), "utf-8")
    (out / ".nojekyll").write_text("")
    print(f"Built download page for {values['version']} into {out}")


if __name__ == "__main__":
    main()
