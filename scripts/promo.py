#!/usr/bin/env python3
"""Makes the pictures of README.md from the shots of scripts/readme-shots.sh. Needs Pillow.

Usage: python3 scripts/promo.py <folder with the shots>
Writes docs/images/android/*.jpg and docs/images/promo/promo-{hero,features}.jpg.
"""
import pathlib
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parent.parent
SHOTS = pathlib.Path(sys.argv[1])
GOLD = (217, 164, 65)
STATUS_BAR = 58  # the empty strip over the app in the landscape shots
README = ["browse", "categories", "details", "queue"]  # the shots README.md shows by themselves


def shot(name):
    im = Image.open(SHOTS / f"{name}.png").convert("RGB")
    return im.crop((0, STATUS_BAR, im.width, im.height)) if im.width > im.height else im


def background(w, h):
    """Dark green, lighter in the middle, with a few thin gold lines."""
    small = Image.new("RGB", (w // 8, h // 8))
    px = small.load()
    for y in range(small.height):
        for x in range(small.width):
            dx, dy = x / small.width - 0.5, y / small.height - 0.45
            k = max(0.0, 1 - (dx * dx * 2.6 + dy * dy * 3.2) ** 0.5)
            px[x, y] = (int(5 + 12 * k), int(16 + 46 * k), int(15 + 40 * k))
    im = small.resize((w, h), Image.BICUBIC)
    lines = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(lines)
    rnd = random.Random(7)
    for _ in range(9):
        cx, cy, r = rnd.randint(-200, w + 200), rnd.randint(-200, h + 200), rnd.randint(200, 900)
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(*GOLD, 30), width=1)
    im.paste(lines, (0, 0), lines)
    return im


def device(screen, width, radius, bezel):
    """The screen with round corners in a thin dark frame, drawn at twice the size for smooth edges."""
    k = 2
    w, h = width * k, screen.height * width * k // screen.width
    b, r = bezel * k, radius * k
    out = Image.new("RGBA", (w + 2 * b, h + 2 * b), (0, 0, 0, 0))
    d = ImageDraw.Draw(out)
    d.rounded_rectangle((0, 0, out.width - 1, out.height - 1), r + b, fill=(12, 18, 18), outline=(78, 88, 86), width=2 * k)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), r, fill=255)
    out.paste(screen.resize((w, h), Image.LANCZOS), (b, b), mask)
    return out.resize((out.width // k, out.height // k), Image.LANCZOS)


def place(im, dev, x, y):
    shadow = Image.new("RGBA", im.size, (0, 0, 0, 0))
    shadow.paste((0, 0, 0, 170), (x, y + 14), dev.getchannel("A"))
    im.paste(Image.new("RGB", im.size), (0, 0), shadow.filter(ImageFilter.GaussianBlur(18)).getchannel("A"))
    im.paste(dev, (x, y), dev)


def save(im, path, quality=86):
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path, quality=quality, optimize=True, progressive=True)
    print(f"{path.relative_to(ROOT)} {path.stat().st_size // 1024} KB")


images = ROOT / "docs/images"
for name in README:
    im = shot(name)
    save(im.resize((1280, im.height * 1280 // im.width), Image.LANCZOS), images / f"android/{name}.jpg")

hero = background(1600, 860)
place(hero, device(shot("details"), 900, 30, 14), 640, 44)
place(hero, device(shot("library"), 900, 30, 14), 40, 316)
save(hero, images / "promo/promo-hero.jpg")

features = background(1600, 860)
font = ImageFont.truetype(str(ROOT / "desktop/src/main/resources/fonts/Manrope-Bold.ttf"), 32)
d = ImageDraw.Draw(features)
for i, (name, words) in enumerate([("browse-portrait", "Find"), ("library-portrait", "Update"), ("settings-portrait", "Make it yours")]):
    dev = device(shot(name), 340, 26, 9)
    cx = 1600 * (2 * i + 1) // 6
    place(features, dev, cx - dev.width // 2, 40)
    d.text((cx, 812), words, font=font, fill=GOLD, anchor="mm")
save(features, images / "promo/promo-features.jpg")
