#!/usr/bin/env python3
"""Deterministic generator for the Stage 11 smartphone textures of LivingCities.

Usage (from the project root):
    python3 tools/texgen/generate_phone_textures.py

Requires Pillow. Writes, under src/main/resources/assets/livingcities/textures/:
  * item/smartphone_{lite,plus,pro}.png      – the three phone models (16x16)
  * item/phone_case_overlay.png              – grey case layer, tinted with the case colour in game
  * item/phone_case_<colour>.png             – the eight case items
  * block/phone_charger*.png                 – the charging dock and the phones lying on it
  * gui/phone/app_<app>.png                  – 32x32 app icons of the home screen
  * gui/phone/wallpaper_<n>.png              – six 90x160 wallpapers
All art is original and produced by code; no external input is used.
"""
import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/livingcities/textures"


def save(img, rel):
    path = OUT / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))


# ----------------------------------------------------------------------------------------- items
TIERS = {
    "lite": {"body": (52, 56, 64), "edge": (30, 32, 38), "screen_a": (40, 90, 160), "screen_b": (90, 170, 220)},
    "plus": {"body": (64, 84, 122), "edge": (36, 48, 74), "screen_a": (90, 60, 170), "screen_b": (220, 110, 170)},
    "pro": {"body": (176, 162, 140), "edge": (110, 98, 82), "screen_a": (20, 120, 110), "screen_b": (120, 220, 170)},
}


def phone_item(tier):
    c = TIERS[tier]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    x0, x1, y0, y1 = 4, 11, 1, 14
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            corner = (x in (x0, x1)) and (y in (y0, y1))
            if corner:
                continue
            edge = x in (x0, x1) or y in (y0, y1)
            px[x, y] = c["edge"] + (255,) if edge else c["body"] + (255,)
    # screen with a gradient and a couple of "app" dots
    for y in range(y0 + 2, y1 - 1):
        for x in range(x0 + 1, x1):
            t = (y - y0 - 2) / max(1, (y1 - 2 - y0 - 2))
            px[x, y] = lerp(c["screen_a"], c["screen_b"], t) + (255,)
    for (x, y) in ((6, 5), (8, 5), (6, 7), (8, 7)):
        px[x, y] = (240, 240, 250, 255)
    px[7, y0 + 1] = (20, 20, 24, 255)          # camera
    px[7, y1 - 1] = (200, 200, 205, 255)       # home bar
    if tier == "pro":
        px[x1 - 1, y0 + 1] = (230, 220, 200, 255)
    # glint
    px[x1 - 1, y0 + 3] = (255, 255, 255, 170)
    px[x1 - 1, y0 + 4] = (255, 255, 255, 110)
    return img


def case_overlay():
    """Grey frame one pixel around the phone; tinted in game."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    x0, x1, y0, y1 = 3, 12, 0, 15
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if (x in (x0, x1)) and (y in (y0, y1)):
                continue
            inner = x0 + 1 <= x <= x1 - 1 and y0 + 1 <= y <= y1 - 1
            if not inner:
                shade = 235 if (x + y) % 5 else 205
                px[x, y] = (shade, shade, shade, 255)
    return img


CASES = {
    "black": (36, 38, 43), "white": (232, 232, 236), "red": (200, 55, 59), "orange": (229, 122, 46),
    "yellow": (232, 197, 58), "green": (78, 154, 76), "blue": (52, 102, 194), "pink": (224, 123, 176),
}


def case_item(color):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    dark = lerp(color, (0, 0, 0), 0.35)
    light = lerp(color, (255, 255, 255), 0.35)
    x0, x1, y0, y1 = 4, 11, 1, 14
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if (x in (x0, x1)) and (y in (y0, y1)):
                continue
            edge = x in (x0, x1) or y in (y0, y1)
            px[x, y] = (dark if edge else color) + (255,)
    # camera bump and a logo dot
    for (x, y) in ((5, 2), (6, 2), (5, 3), (6, 3)):
        px[x, y] = (30, 30, 34, 255)
    px[5, 2] = (70, 70, 80, 255)
    px[8, 8] = light + (255,)
    for y in range(y0 + 2, y1 - 1):
        px[x1 - 1, y] = lerp(color, (255, 255, 255), 0.18) + (255,)
    return img


# ----------------------------------------------------------------------------------------- charger block
def charger_dock():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = 58 + ((x * 7 + y * 13) % 5) * 2
            px[x, y] = (v, v, v + 4, 255)
    for x in range(16):
        px[x, 0] = (88, 88, 94, 255)
        px[x, 15] = (34, 34, 38, 255)
    for y in range(16):
        px[0, y] = (80, 80, 86, 255)
        px[15, y] = (40, 40, 44, 255)
    # charging pad ring and LED
    for a in range(0, 360, 12):
        x = int(round(8 + 4.2 * math.cos(math.radians(a))))
        y = int(round(8 + 4.2 * math.sin(math.radians(a))))
        px[min(15, x), min(15, y)] = (110, 112, 120, 255)
    px[13, 13] = (90, 230, 120, 255)
    px[12, 13] = (60, 160, 90, 255)
    return img


def charger_phone(tier):
    """Top view of a phone lying on the dock (mapped on the phone element)."""
    c = TIERS[tier]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            px[x, y] = (c["edge"] if edge else c["body"]) + (255,)
    for y in range(2, 14):
        for x in range(1, 15):
            t = (y - 2) / 11
            px[x, y] = lerp(lerp(c["screen_a"], (10, 10, 14), 0.55), lerp(c["screen_b"], (10, 10, 14), 0.55), t) + (255,)
    # charging bolt in the middle
    for (x, y) in ((8, 5), (7, 6), (7, 7), (8, 7), (9, 7), (8, 8), (8, 9), (7, 10)):
        px[x, y] = (130, 240, 140, 255)
    px[7, 1] = (20, 20, 24, 255)
    px[8, 1] = (20, 20, 24, 255)
    px[13, 3] = (255, 255, 255, 140)
    return img


# ----------------------------------------------------------------------------------------- app icons
APP_COLORS = {
    "phone": ((70, 200, 100), (30, 150, 70)),
    "messages": ((90, 190, 250), (40, 120, 220)),
    "bank": ((60, 90, 170), (30, 50, 110)),
    "shop": ((255, 160, 60), (230, 90, 40)),
    "homes": ((250, 120, 110), (200, 60, 70)),
    "jobs": ((150, 110, 80), (100, 70, 50)),
    "map": ((120, 210, 140), (60, 150, 190)),
    "business": ((150, 90, 210), (90, 50, 160)),
    "news": ((240, 240, 245), (190, 195, 205)),
    "camera": ((90, 95, 105), (40, 42, 48)),
    "gallery": ((255, 215, 90), (240, 120, 160)),
    "settings": ((160, 165, 175), (100, 104, 114)),
}

S = 4  # supersampling


def rounded_bg(top, bottom):
    size = 32 * S
    grad = Image.new("RGBA", (size, size))
    gp = grad.load()
    for y in range(size):
        col = lerp(top, bottom, y / (size - 1)) + (255,)
        for x in range(size):
            gp[x, y] = col
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=8 * S, fill=255)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    img.paste(grad, (0, 0), mask)
    return img


def glyph(app, d):
    w = (255, 255, 255, 255)
    k = S
    if app == "phone":
        # a classic handset lying diagonally
        cx, cy, r = 20 * k, 12 * k, 13 * k
        d.arc((cx - r, cy - r, cx + r, cy + r), 95, 175, fill=w, width=5 * k)
        for ang in (95, 175):
            a = math.radians(ang)
            x = cx + math.cos(a) * (r - 2.5 * k)
            y = cy + math.sin(a) * (r - 2.5 * k)
            d.ellipse((x - 4.5 * k, y - 4.5 * k, x + 4.5 * k, y + 4.5 * k), fill=w)
    elif app == "messages":
        d.rounded_rectangle((5 * k, 7 * k, 27 * k, 22 * k), radius=7 * k, fill=w)
        d.polygon(((9 * k, 20 * k), (8 * k, 27 * k), (15 * k, 21 * k)), fill=w)
    elif app == "bank":
        d.polygon(((16 * k, 4 * k), (4 * k, 11 * k), (28 * k, 11 * k)), fill=w)
        for x in (7, 13, 19, 24):
            d.rectangle((x * k, 13 * k, (x + 2) * k, 23 * k), fill=w)
        d.rectangle((4 * k, 24 * k, 28 * k, 27 * k), fill=w)
    elif app == "shop":
        d.rounded_rectangle((6 * k, 11 * k, 26 * k, 28 * k), radius=3 * k, fill=w)
        d.arc((11 * k, 4 * k, 21 * k, 16 * k), 180, 360, fill=w, width=2 * k)
    elif app == "homes":
        d.polygon(((16 * k, 4 * k), (3 * k, 16 * k), (29 * k, 16 * k)), fill=w)
        d.rectangle((7 * k, 15 * k, 25 * k, 28 * k), fill=w)
        d.rectangle((14 * k, 20 * k, 18 * k, 28 * k), fill=(200, 60, 70, 255))
    elif app == "jobs":
        d.rounded_rectangle((4 * k, 11 * k, 28 * k, 27 * k), radius=3 * k, fill=w)
        d.rounded_rectangle((11 * k, 6 * k, 21 * k, 12 * k), radius=2 * k, outline=w, width=2 * k)
        d.rectangle((4 * k, 17 * k, 28 * k, 18 * k), fill=(120, 85, 60, 255))
    elif app == "map":
        d.polygon(((4 * k, 8 * k), (12 * k, 5 * k), (20 * k, 8 * k), (28 * k, 5 * k), (28 * k, 25 * k),
                   (20 * k, 28 * k), (12 * k, 25 * k), (4 * k, 28 * k)), fill=(240, 250, 240, 255))
        d.ellipse((12 * k, 8 * k, 22 * k, 18 * k), fill=(230, 60, 60, 255))
        d.polygon(((13 * k, 15 * k), (21 * k, 15 * k), (17 * k, 24 * k)), fill=(230, 60, 60, 255))
        d.ellipse((15 * k, 11 * k, 19 * k, 15 * k), fill=w)
    elif app == "business":
        for i, h in enumerate((8, 13, 19)):
            x = 7 + i * 7
            d.rectangle((x * k, (27 - h) * k, (x + 5) * k, 27 * k), fill=w)
        d.line(((5 * k, 17 * k), (12 * k, 11 * k), (18 * k, 13 * k), (27 * k, 5 * k)), fill=(255, 230, 120, 255), width=2 * k)
    elif app == "news":
        g = (60, 64, 72, 255)
        d.rectangle((6 * k, 6 * k, 26 * k, 26 * k), fill=w, outline=g, width=k)
        d.rectangle((9 * k, 9 * k, 23 * k, 13 * k), fill=(220, 70, 60, 255))
        for y in (16, 19, 22):
            d.rectangle((9 * k, y * k, 23 * k, (y + 1) * k), fill=g)
    elif app == "camera":
        d.rounded_rectangle((4 * k, 9 * k, 28 * k, 26 * k), radius=4 * k, fill=(220, 222, 228, 255))
        d.rectangle((11 * k, 6 * k, 20 * k, 10 * k), fill=(220, 222, 228, 255))
        d.ellipse((10 * k, 11 * k, 22 * k, 23 * k), fill=(40, 42, 48, 255))
        d.ellipse((13 * k, 14 * k, 19 * k, 20 * k), fill=(80, 140, 210, 255))
    elif app == "gallery":
        d.rounded_rectangle((5 * k, 7 * k, 27 * k, 25 * k), radius=3 * k, fill=w)
        d.polygon(((7 * k, 23 * k), (14 * k, 13 * k), (19 * k, 19 * k), (22 * k, 16 * k), (26 * k, 23 * k)), fill=(80, 170, 110, 255))
        d.ellipse((19 * k, 9 * k, 24 * k, 14 * k), fill=(250, 200, 60, 255))
    elif app == "settings":
        cx = cy = 16 * k
        for i in range(8):
            a = math.radians(i * 45)
            x = cx + math.cos(a) * 10 * k
            y = cy + math.sin(a) * 10 * k
            d.ellipse((x - 3 * k, y - 3 * k, x + 3 * k, y + 3 * k), fill=w)
        d.ellipse((cx - 9 * k, cy - 9 * k, cx + 9 * k, cy + 9 * k), fill=w)
        d.ellipse((cx - 4 * k, cy - 4 * k, cx + 4 * k, cy + 4 * k), fill=(110, 114, 124, 255))


def app_icon(app):
    top, bottom = APP_COLORS[app]
    img = rounded_bg(top, bottom)
    d = ImageDraw.Draw(img)
    glyph(app, d)
    return img.resize((32, 32), Image.LANCZOS)


# ----------------------------------------------------------------------------------------- wallpapers
def wallpaper(n):
    W, H = 90, 160
    img = Image.new("RGBA", (W, H))
    d = ImageDraw.Draw(img)
    palettes = [
        ((30, 50, 110), (240, 130, 90)),    # city at dusk
        ((10, 20, 50), (40, 60, 120)),      # night sky
        ((40, 160, 200), (20, 60, 120)),    # ocean
        ((250, 200, 120), (230, 90, 120)),  # sunset
        ((30, 120, 100), (20, 40, 60)),     # aurora
        ((235, 235, 240), (190, 200, 215)), # light
    ]
    a, b = palettes[n]
    for y in range(H):
        d.line(((0, y), (W, y)), fill=lerp(a, b, y / (H - 1)) + (255,))
    rnd = (n + 1) * 7919
    def rand():
        nonlocal rnd
        rnd = (rnd * 1103515245 + 12345) & 0x7FFFFFFF
        return rnd / 0x7FFFFFFF
    if n == 0:
        x = 0
        while x < W:
            w = 6 + int(rand() * 10)
            h = 30 + int(rand() * 50)
            d.rectangle((x, H - h, x + w, H), fill=(25, 28, 48, 255))
            for wy in range(H - h + 4, H - 4, 5):
                for wx in range(x + 2, x + w - 1, 3):
                    if rand() < 0.35:
                        d.point((wx, wy), fill=(255, 220, 120, 255))
            x += w + 1
    elif n == 1:
        for _ in range(90):
            x, y = int(rand() * W), int(rand() * H * 0.8)
            v = 150 + int(rand() * 105)
            d.point((x, y), fill=(v, v, 255, 255))
        d.ellipse((58, 18, 76, 36), fill=(240, 240, 220, 255))
        d.ellipse((64, 15, 82, 33), fill=lerp(a, b, 0.12) + (255,))
    elif n == 2:
        for i in range(8):
            y = 70 + i * 11
            pts = [(x, y + int(3 * math.sin((x + i * 13) / 8.0))) for x in range(0, W + 1, 3)]
            d.line(pts, fill=(255, 255, 255, 90 + i * 10), width=1)
    elif n == 3:
        d.ellipse((25, 70, 65, 110), fill=(255, 240, 180, 255))
        for i in range(5):
            y = 100 + i * 12
            d.rectangle((0, y, W, y + 6 + i), fill=lerp((200, 70, 110), (90, 30, 80), i / 4) + (255,))
    elif n == 4:
        for i in range(5):
            pts = [(x, 30 + i * 12 + int(10 * math.sin(x / 14.0 + i))) for x in range(0, W + 1, 2)]
            d.line(pts, fill=(120, 255, 180, 70 + i * 25), width=3)
        d.polygon(((0, H), (20, 120), (40, 140), (60, 110), (90, 135), (90, H)), fill=(12, 24, 34, 255))
    else:
        for i in range(10):
            x, y, r = int(rand() * W), int(rand() * H), 8 + int(rand() * 18)
            d.ellipse((x - r, y - r, x + r, y + r), fill=lerp((150, 180, 230), (230, 170, 200), rand()) + (90,))
    return img


def main():
    for tier in TIERS:
        save(phone_item(tier), f"item/smartphone_{tier}.png")
        save(charger_phone(tier), f"block/phone_charger_{tier}.png")
    save(case_overlay(), "item/phone_case_overlay.png")
    for name, color in CASES.items():
        save(case_item(color), f"item/phone_case_{name}.png")
    save(charger_dock(), "block/phone_charger.png")
    for app in APP_COLORS:
        save(app_icon(app), f"gui/phone/app_{app}.png")
    for n in range(6):
        save(wallpaper(n), f"gui/phone/wallpaper_{n}.png")
    print("phone textures written")


if __name__ == "__main__":
    main()
