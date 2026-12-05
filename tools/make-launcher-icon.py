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
    # trim the wide white margin around the artwork so it fills the icon like on the Play Store
    from PIL import ImageChops
    diff = ImageChops.difference(art.convert("RGB"), Image.new("RGB", art.size, "white"))
    box = diff.convert("L").point(lambda v: 255 if v > 18 else 0).getbbox()
    if box:
        cx, cy = (box[0] + box[2]) / 2, (box[1] + box[3]) / 2
        side = max(box[2] - box[0], box[3] - box[1]) * 1.06
        crop = (int(cx - side / 2), int(cy - side / 2), int(cx + side / 2), int(cy + side / 2))
        tile = Image.new("RGBA", (int(side), int(side)), "white")
        tile.alpha_composite(art.crop(crop).convert("RGBA") if all(c >= 0 for c in crop[:2]) and crop[2] <= art.width and crop[3] <= art.height else art.crop(crop))
        art = tile.resize((512, 512), Image.LANCZOS)
    for name, k in DENS.items():
        d = RES / f"mipmap-{name}"; d.mkdir(parents=True, exist_ok=True)
        legacy = int(48 * k)
        sq = art.resize((legacy, legacy), Image.LANCZOS)
        rounded(sq, 0.18).save(d / "ic_launcher.png")
        circle(sq).save(d / "ic_launcher_round.png")
        # adaptive foreground: 108dp canvas, artwork fits inside the round mask (66dp safe zone)
        fg_size = int(108 * k); inner = int(66 * k)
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
