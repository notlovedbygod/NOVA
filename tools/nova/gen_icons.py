#!/usr/bin/env python3
"""Generates NOVA's original logo and every platform icon from code (no third-party artwork).

The mark is a four-point "nova" sparkle in the Aurora gradient (#8B7CFF -> #5EB0FF) with a small companion
sparkle, on the NOVA charcoal (#0B0B10). Run from the repository root:  python3 tools/nova/gen_icons.py
Needs Pillow.
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
APP = os.path.join(ROOT, "composeApp")
RES = os.path.join(APP, "src", "androidMain", "res")
NIGHTLY_RES = os.path.join(APP, "src", "nightly", "res")

BG = (11, 11, 16)
C1 = (160, 120, 255)  # Aurora primary, pushed violet for the mark
C2 = (80, 190, 255)   # Aurora primary2, pushed cyan for the mark
SS = 4                # supersampling factor


def sparkle(cx, cy, r, p=3.4, steps=720):
    """Concave four-point star: an astroid-like super-ellipse with exponent p (>1 = pointier)."""
    pts = []
    for i in range(steps):
        t = 2 * math.pi * i / steps
        c, s = math.cos(t), math.sin(t)
        x = math.copysign(abs(c) ** p, c)
        y = math.copysign(abs(s) ** p, s)
        pts.append((cx + r * x, cy + r * y))
    return pts


def gradient(size):
    """Diagonal Aurora gradient, top-left to bottom-right."""
    w, h = size
    img = Image.new("RGB", size)
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = (x + y) / float(w + h - 2)
            px[x, y] = tuple(int(C1[i] + (C2[i] - C1[i]) * t) for i in range(3))
    return img


def mark_mask(n, scale=1.0):
    """Alpha mask of the mark on an n x n canvas (mark fills `scale` of the canvas)."""
    big = n * SS
    m = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(m)
    c = big / 2
    r = big * 0.36 * scale
    d.polygon(sparkle(c - r * 0.08, c + r * 0.08, r), fill=255)
    d.polygon(sparkle(c + r * 0.78, c - r * 0.78, r * 0.26), fill=255)
    return m.resize((n, n), Image.LANCZOS)


def colored_mark(n, scale=1.0):
    mask = mark_mask(n, scale)
    out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    out.paste(gradient((n, n)), (0, 0), mask)
    return out


def background(n, rounded=True, circle=False):
    big = n * SS
    bg = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    shape = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(shape)
    if circle:
        d.ellipse((0, 0, big - 1, big - 1), fill=255)
    elif rounded:
        d.rounded_rectangle((0, 0, big - 1, big - 1), radius=int(big * 0.22), fill=255)
    else:
        d.rectangle((0, 0, big - 1, big - 1), fill=255)
    fill = Image.new("RGBA", (big, big), BG + (255,))
    # Soft violet glow behind the mark.
    glow = Image.new("L", (big, big), 0)
    ImageDraw.Draw(glow).ellipse((big * 0.18, big * 0.18, big * 0.82, big * 0.82), fill=110)
    glow = glow.filter(ImageFilter.GaussianBlur(big * 0.12))
    fill.paste(Image.new("RGBA", (big, big), C1 + (255,)), (0, 0), glow.point(lambda v: v // 3))
    bg.paste(fill, (0, 0), shape)
    return bg.resize((n, n), Image.LANCZOS)


def app_icon(n, circle=False, rounded=True):
    img = background(n, rounded=rounded, circle=circle)
    img.alpha_composite(colored_mark(n, 0.92))
    return img


def save(img, *parts):
    path = os.path.join(*parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print("wrote", os.path.relpath(path, ROOT))


def main():
    densities = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    for name, f in densities.items():
        launcher = int(48 * f)
        adaptive = int(108 * f)
        mono = Image.new("RGBA", (adaptive, adaptive), (0, 0, 0, 0))
        mono.paste(Image.new("RGBA", (adaptive, adaptive), (255, 255, 255, 255)), (0, 0), mark_mask(adaptive, 0.62))
        for res in (RES, NIGHTLY_RES):
            save(app_icon(launcher), res, f"mipmap-{name}", "ic_launcher.png")
            save(app_icon(launcher, circle=True), res, f"mipmap-{name}", "ic_launcher_round.png")
            # Adaptive layers: the safe zone is the inner 66/108, so the mark is scaled into it.
            save(colored_mark(adaptive, 0.62), res, f"mipmap-{name}", "ic_launcher_foreground.png")
            save(mono, res, f"mipmap-{name}", "ic_launcher_monochrome.png")
        stat = int(24 * f)
        white = Image.new("RGBA", (stat, stat), (0, 0, 0, 0))
        white.paste(Image.new("RGBA", (stat, stat), (255, 255, 255, 255)), (0, 0), mark_mask(stat, 1.05))
        save(white, RES, f"drawable-{name}", "ic_stat_spotube.png")

    master = app_icon(1024)
    for flavor in ("stable", "nightly"):
        icons = os.path.join(APP, "icons", flavor)
        save(master.resize((512, 512), Image.LANCZOS), icons, "icon.png")
        master.save(os.path.join(icons, "icon.ico"), sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
        print("wrote", os.path.relpath(os.path.join(icons, "icon.ico"), ROOT))
        master.save(os.path.join(icons, "icon.icns"))
        print("wrote", os.path.relpath(os.path.join(icons, "icon.icns"), ROOT))
    save(master.resize((512, 512), Image.LANCZOS), APP, "src", "commonMain", "composeResources", "drawable", "spotube_logo.png")
    save(master.resize((512, 512), Image.LANCZOS), ROOT, "assets", "nova", "nova-logo.png")
    ios_icons()


def ios_icons():
    """iOS app icon (one 1024 px image per appearance; the system applies the corner mask)."""
    out = os.path.join(ROOT, "iosApp", "iosApp", "Assets.xcassets", "AppIcon.appiconset")
    # Default: opaque full-bleed square (App Store icons must not have an alpha channel).
    save(app_icon(1024, rounded=False).convert("RGB"), out, "app-icon-1024.png")
    # Dark: the mark on a transparent background; iOS draws its own dark backdrop.
    save(colored_mark(1024, 0.92), out, "app-icon-1024-dark.png")
    # Tinted: grayscale; iOS recolours it with the user's tint.
    tinted = Image.new("RGB", (1024, 1024), (0, 0, 0))
    tinted.paste(Image.new("RGB", (1024, 1024), (255, 255, 255)), (0, 0), mark_mask(1024, 0.92))
    save(tinted, out, "app-icon-1024-tinted.png")
    # Launch screen logo: 120 pt, shipped at 3x (iOS downsamples on 2x screens).
    launch = os.path.join(ROOT, "iosApp", "iosApp", "Assets.xcassets", "LaunchLogo.imageset")
    save(colored_mark(360, 0.92), launch, "launch-logo.png")


if __name__ == "__main__":
    sys.exit(main())
