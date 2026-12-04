#!/usr/bin/env python3
"""Build the app's launcher icons from the Play Store icon (512x512 PNG).

Usage: python3 tools/make-launcher-icon.py store-icon-512.png

Writes:
  app/src/main/res/mipmap-*/ic_launcher.png, ic_launcher_round.png   (Android 7 and older)
  app/src/main/res/mipmap-*/ic_launcher_foreground.png               (adaptive foreground)
  app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml                (adaptive: white tile + full artwork)
The whole artwork sits inside the adaptive icon's safe zone, so launchers that mask the icon
into circles/squircles never cut off the bee or the name, matching the Play Store look.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

RES = Path(__file__).resolve().parent.parent / "app/src/main/res"
DENS = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

def rounded(img, radius_frac):
    m = Image.new("L", img.size, 0)
    r = int(img.size[0] * radius_frac)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, img.size[0] - 1, img.size[1] - 1], r, fill=255)
    out = img.copy(); out.putalpha(m); return out

def circle(img):
    m = Image.new("L", img.size, 0)
    ImageDraw.Draw(m).ellipse([0, 0, img.size[0] - 1, img.size[1] - 1], fill=255)
    out = img.copy(); out.putalpha(m); return out

def main(src):
    art = Image.open(src).convert("RGBA")
    # flatten onto white (Play shows the icon on a white tile)
    base = Image.new("RGBA", art.size, "white"); base.alpha_composite(art); art = base
    for name, k in DENS.items():
        d = RES / f"mipmap-{name}"; d.mkdir(parents=True, exist_ok=True)
        legacy = int(48 * k)
        sq = art.resize((legacy, legacy), Image.LANCZOS)
        rounded(sq, 0.18).save(d / "ic_launcher.png")
        circle(sq).save(d / "ic_launcher_round.png")
        # adaptive foreground: 108dp canvas, artwork in the 72dp-wide visible circle area
        fg_size = int(108 * k); inner = int(72 * k)
        fg = Image.new("RGBA", (fg_size, fg_size), (0, 0, 0, 0))
        a = art.resize((inner, inner), Image.LANCZOS)
        o = (fg_size - inner) // 2
        fg.alpha_composite(a, (o, o))
        fg.save(d / "ic_launcher_foreground.png")
    any26 = RES / "mipmap-anydpi-v26"; any26.mkdir(exist_ok=True)
    xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@android:color/white" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
"""
    for n in ("ic_launcher.xml", "ic_launcher_round.xml"):
        (any26 / n).write_text(xml)
    print("launcher icons written")

if __name__ == "__main__":
    main(sys.argv[1])
