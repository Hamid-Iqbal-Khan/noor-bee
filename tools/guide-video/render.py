"""Noor Bee guide video: 1080x1920, one still per scene with a short fade, English narration."""
import os, subprocess, sys, json
import soundfile as sf
from PIL import Image, ImageDraw, ImageFont, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
from script import SCENES

W, H = 1080, 1920
HERE = os.path.dirname(os.path.abspath(__file__))
SHOTS = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "shots")
OUT = os.path.join(HERE, "out"); os.makedirs(OUT, exist_ok=True)
FONT_DIR = "/home/claude/noor-bee/app/src/main/res/font"
ARABIC = os.path.join(FONT_DIR, "noto_naskh_arabic.ttf")
SANS_B = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
SANS = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
LOGO = "/home/claude/noor-bee/tools/store-icon-512.png"
BROWN, GREEN, HONEY = (62, 39, 35), (27, 94, 32), (255, 224, 130)
PAD = 0.45  # seconds of quiet before and after each line


def background():
    bg = Image.new("RGB", (W, H))
    d = ImageDraw.Draw(bg)
    for y in range(H):  # honey to cream
        t = y / H
        c = tuple(int(a + (b - a) * t) for a, b in zip((255, 224, 130), (255, 248, 222)))
        d.line([(0, y), (W, y)], fill=c)
    return bg


def fit_text(d, text, font_path, size, max_w):
    while size > 30:
        f = ImageFont.truetype(font_path, size)
        if d.textlength(text, font=f) <= max_w: return f
        size -= 4
    return ImageFont.truetype(font_path, size)


def salam(d, cy):
    f = ImageFont.truetype(ARABIC, 64)
    text = "السَّلَامُ عَلَيْكُمْ"
    box = d.textbbox((0, 0), text, font=f, direction="rtl", language="ar")
    tw, th = box[2] - box[0], box[3] - box[1]
    x0, y0 = (W - tw) // 2 - 50, cy - th // 2 - 30
    d.rounded_rectangle([x0, y0, x0 + tw + 100, y0 + th + 60], radius=60, fill=GREEN)
    d.text(((W - tw) // 2 - box[0], y0 + 30 - box[1]), text, font=f, fill=HONEY, direction="rtl", language="ar")


def title_card(title, sub):
    img = background(); d = ImageDraw.Draw(img)
    salam(d, 420)
    logo = Image.open(LOGO).convert("RGBA").resize((420, 420), Image.LANCZOS)
    mask = Image.new("L", logo.size, 0); ImageDraw.Draw(mask).rounded_rectangle([0, 0, 420, 420], 90, fill=255)
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle([330, 650, 750, 1070], 90, fill=(0, 0, 0, 70))
    img.paste(shadow.filter(ImageFilter.GaussianBlur(18)), (0, 12), shadow.filter(ImageFilter.GaussianBlur(18)))
    img.paste(logo, (330, 640), mask)
    f = fit_text(d, title, SANS_B, 84, W - 120)
    d.text((W // 2, 1200), title, font=f, fill=BROWN, anchor="mm")
    f2 = ImageFont.truetype(SANS, 44)
    d.text((W // 2, 1300), sub, font=f2, fill=(93, 64, 55), anchor="mm")
    return img


def share_card(caption, step):
    img = background(); d = ImageDraw.Draw(img)
    d.ellipse([W // 2 - 44, 70, W // 2 + 44, 158], fill=GREEN)
    d.text((W // 2, 114), str(step), font=ImageFont.truetype(SANS_B, 52), fill=HONEY, anchor="mm")
    d.text((W // 2, 222), caption, font=fit_text(d, caption, SANS_B, 76, W - 160), fill=BROWN, anchor="mm")
    logo = Image.open(LOGO).convert("RGBA").resize((300, 300), Image.LANCZOS)
    m = Image.new("L", logo.size, 0); ImageDraw.Draw(m).rounded_rectangle([0, 0, 300, 300], 64, fill=255)
    img.paste(logo, ((W - 300) // 2, 400), m)
    # the message friends receive
    bx0, by0, bx1 = 110, 820, W - 110
    lines = ["Assalamu alaikum! Try Noor Bee", "Qaida, Quran, duas and English", "for kids. Free on Google Play."]
    f = ImageFont.truetype(SANS, 46); fl = ImageFont.truetype(SANS_B, 48)
    by1 = by0 + 80 + 70 * len(lines) + 90
    d.rounded_rectangle([bx0 + 8, by0 + 12, bx1 + 8, by1 + 12], 44, fill=(214, 196, 150))
    d.rounded_rectangle([bx0, by0, bx1, by1], 44, fill=(220, 248, 198))
    for i, t in enumerate(lines):
        d.text((bx0 + 50, by0 + 60 + 70 * i), t, font=f, fill=(40, 40, 40))
    d.text((bx0 + 50, by0 + 70 + 70 * len(lines)), "Noor Bee", font=fl, fill=(25, 103, 210))
    ff = ImageFont.truetype(SANS_B, 44)
    for i, (t, c) in enumerate([("WhatsApp", (37, 211, 102)), ("Messages", (66, 133, 244)), ("More…", (120, 120, 120))]):
        cx = 220 + i * 320
        d.rounded_rectangle([cx - 140, 1420, cx + 140, 1520], 50, fill=c)
        d.text((cx, 1470), t, font=ff, fill="white", anchor="mm")
    return img


def phone_scene(shot, caption, step, highlight=None, callout=None):
    img = background(); d = ImageDraw.Draw(img)
    # caption with step number
    f = fit_text(d, caption, SANS_B, 76, W - 160)
    if step:
        d.ellipse([W // 2 - 44, 70, W // 2 + 44, 158], fill=GREEN)
        d.text((W // 2, 114), str(step), font=ImageFont.truetype(SANS_B, 52), fill=HONEY, anchor="mm")
    d.text((W // 2, 222), caption, font=f, fill=BROWN, anchor="mm")
    # phone frame
    s = Image.open(shot).convert("RGB")
    ph = 1540; pw = int(s.width * ph / s.height)
    if pw > 820: pw = 820; ph = int(s.height * pw / s.width)
    s = s.resize((pw, ph), Image.LANCZOS)
    bez = 22; x = (W - pw) // 2; y = 300
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle([x - bez, y - bez + 16, x + pw + bez, y + ph + bez + 16], 70, fill=(0, 0, 0, 90))
    shadow = shadow.filter(ImageFilter.GaussianBlur(22))
    img.paste(shadow, (0, 0), shadow)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([x - bez, y - bez, x + pw + bez, y + ph + bez], 70, fill=(30, 22, 18))
    mask = Image.new("L", (pw, ph), 0); ImageDraw.Draw(mask).rounded_rectangle([0, 0, pw, ph], 50, fill=255)
    img.paste(s, (x, y), mask)
    if highlight:  # a ring around part of the screenshot, given in screenshot pixels
        sx = pw / Image.open(shot).width
        hx0, hy0, hx1, hy1 = [int(v * sx) for v in highlight]
        d = ImageDraw.Draw(img)
        for w_ in range(8):
            d.rounded_rectangle([x + hx0 - 14 - w_, y + hy0 - 14 - w_, x + hx1 + 14 + w_, y + hy1 + 14 + w_], 30, outline=(255, 160, 0))
    if callout:
        d = ImageDraw.Draw(img)
        f = ImageFont.truetype(SANS_B, 40)
        bw = max(d.textlength(t, font=f) for t in callout) + 130
        bx = (W - bw) // 2; by = y + int(ph * 0.33)
        d.rounded_rectangle([bx + 6, by + 10, bx + bw + 6, by + 60 + 70 * len(callout) + 10], 34, fill=(0, 0, 0, 60))
        d.rounded_rectangle([bx, by, bx + bw, by + 60 + 70 * len(callout)], 34, fill=(255, 255, 255), outline=(255, 160, 0), width=6)
        for i, t in enumerate(callout):
            d.ellipse([bx + 34, by + 52 + 70 * i, bx + 54, by + 72 + 70 * i], fill=GREEN)
            d.text((bx + 72, by + 62 + 70 * i), t, font=f, fill=BROWN, anchor="lm")
    return img


def main():
    files = []
    step = 0
    for sid, shot, caption, _ in SCENES:
        wav = os.path.join(HERE, f"{sid}.wav")
        dur = sf.info(wav).duration + 2 * PAD
        if sid == "share":
            step += 1
            img = share_card(caption, step)
        elif shot is None:
            img = title_card(caption, "Qaida · Quran · Duas · English" if sid == "intro" else "Free on Google Play")
        else:
            step += 1
            extra = {}
            if sid == "profile":
                extra = dict(highlight=(20, 135, 700, 265),
                             callout=["Children's profiles", "Parent account & privacy", "Share Noor Bee", "How to use Noor Bee"])
            img = phone_scene(os.path.join(SHOTS, shot + ".png"), caption, step, **extra)
        still = os.path.join(OUT, f"{sid}.jpg"); img.save(still, quality=92)
        # padded narration for this scene
        aud = os.path.join(OUT, f"{sid}.m4a")
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-af",
                        f"adelay={int(PAD*1000)}:all=1,apad=whole_dur={dur:.3f},aresample=44100",
                        "-ac", "1", "-c:a", "aac", "-b:a", "96k", aud], check=True)
        tmp = os.path.join(OUT, f"{sid}.tmp.mp4"); out = os.path.join(OUT, f"{sid}.mp4")
        fade = f"fade=t=in:st=0:d=0.3,fade=t=out:st={dur-0.3:.3f}:d=0.3"
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-framerate", "30", "-i", still, "-i", aud,
                        "-vf", f"format=yuv420p,loop=-1:1,trim=duration={dur:.3f},{fade}",
                        "-c:v", "libx264", "-crf", "26", "-preset", "veryfast", "-pix_fmt", "yuv420p", "-r", "30",
                        "-c:a", "copy", "-shortest", "-movflags", "+faststart", tmp], check=True)
        os.replace(tmp, out); files.append(out)
        print(sid, round(dur, 2))
    lst = os.path.join(OUT, "list.txt")
    open(lst, "w").write("".join(f"file '{f}'\n" for f in files))
    final = os.path.join(HERE, "noorbee_guide.mp4")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "concat", "-safe", "0", "-i", lst,
                    "-c", "copy", "-movflags", "+faststart", final + ".tmp.mp4"], check=True)
    os.replace(final + ".tmp.mp4", final)
    print("done", final, os.path.getsize(final))


if __name__ == "__main__":
    main()
