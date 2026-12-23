#!/usr/bin/env python3
"""Deterministic generator for the layered 64x64 citizen skin textures of LivingCities.

Usage (from the project root):
    python3 tools/texgen/generate_citizen_textures.py            # writes all layers
    python3 tools/texgen/generate_citizen_textures.py --preview  # also writes build/citizen_preview.png

Requires Pillow. Output: src/main/resources/assets/livingcities/textures/entity/citizen/<layer>/<index>.png
All art is original and produced by code; no external input is used.

Layout: every layer is a full 64x64 player-skin layout (base parts plus the second "overlay" layer).
Layers that touch the arms (skin, top) are also written as "<index>_slim.png" with 3-pixel arms.

Tinting convention (must match dev.livingcities.client.citizen.CitizenSkinComposer):
  * Layers "hair", "brows", "beard" are tinted with the citizen's hair colour,
    "top" with the top colour and "bottom" with the bottom colour.
  * Only PURE GREY pixels (r == g == b) are tinted: the grey value is multiplied by the tint colour.
    Coloured details (buttons, ties, stripes, prints) are drawn with non-grey colours and stay as drawn.
    Off-white details therefore use colours like (250, 249, 244), never pure white.
  * Untinted layers (skin, eyes, mouth, shoes, accessory) may use any colour.
  * Semi-transparent pixels (mouth, stubble, nose shading) are alpha-blended over lower layers.

Composition order (bottom to top): skin, eyes, brows, mouth, bottom, shoes, top, beard, hair, accessory.
"""
import sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/livingcities/textures/entity/citizen"

# ----------------------------------------------------------------------------------------- skin layout
# Box UV: (u, v, width, height, depth). Arm width is 3 for slim models.
HEAD, HAT = (0, 0, 8, 8, 8), (32, 0, 8, 8, 8)
BODY, JACKET = (16, 16, 8, 12, 4), (16, 32, 8, 12, 4)
RLEG, RPANTS = (0, 16, 4, 12, 4), (0, 32, 4, 12, 4)
LLEG, LPANTS = (16, 48, 4, 12, 4), (0, 48, 4, 12, 4)


def arms(slim):
    w = 3 if slim else 4
    return {"rarm": (40, 16, w, 12, 4), "rsleeve": (40, 32, w, 12, 4),
            "larm": (32, 48, w, 12, 4), "lsleeve": (48, 48, w, 12, 4)}


def faces(box):
    u, v, w, h, d = box
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h),
    }


SIDES = ("right", "front", "left", "back")


def new():
    return Image.new("RGBA", (64, 64), (0, 0, 0, 0))


def rgba(c, a=255):
    if isinstance(c, str):
        c = c.lstrip("#")
        return (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), a)
    return c if len(c) == 4 else (c[0], c[1], c[2], a)


def grey(v, a=255):
    v = max(0, min(255, int(v)))
    return (v, v, v, a)


def noise(x, y, seed):
    """Deterministic value in [-1, 1]."""
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 32767.5 - 1.0


def paint(img, box, fn, only=None):
    """Calls fn(face, x, y, w, h) for every pixel of the box; non-None results are drawn."""
    for name, (fx, fy, fw, fh) in faces(box).items():
        if only and name not in only:
            continue
        for y in range(fh):
            for x in range(fw):
                c = fn(name, x, y, fw, fh)
                if c is not None:
                    img.putpixel((fx + x, fy + y), rgba(c))


def near_front(face, x, w):
    """Whether column x of a side face touches the front face."""
    return (face == "right" and x == w - 1) or (face == "left" and x == 0)


def near_back(face, x, w):
    return (face == "right" and x == 0) or (face == "left" and x == w - 1)


def shade(c, f):
    r, g, b, a = rgba(c)
    return (max(0, min(255, int(r * f))), max(0, min(255, int(g * f))), max(0, min(255, int(b * f))), a)


def save(img, rel):
    path = OUT / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


# ----------------------------------------------------------------------------------------- 1. skin tones
SKIN_TONES = ["#f6dcc8", "#efcfb4", "#e6bc98", "#d9a77f", "#c99068",
              "#b67b52", "#9c6440", "#7f4f31", "#633c25", "#4a2c1b"]


def skin_layer(tone, slim):
    img = new()
    base = rgba(tone)
    seed = SKIN_TONES.index(tone) + 11

    def fn_for(part_seed, face_factor=True):
        def fn(face, x, y, w, h):
            f = 1.0
            if face_factor:
                if face in ("left", "right"):
                    f = 0.94
                elif face == "back":
                    f = 0.92
                elif face == "bottom":
                    f = 0.86
                elif face == "top":
                    f = 1.03
            f += noise(x, y, part_seed) * 0.018
            return shade(base, f)
        return fn

    def head(face, x, y, w, h):
        c = fn_for(seed)(face, x, y, w, h)
        if face == "front":
            if y == 5 and x in (3, 4):      # nose
                c = shade(base, 0.88 if x == 3 else 0.93)
            if y == 7:                       # chin shadow
                c = shade(base, 0.95)
            if y == 6 and x in (1, 6):       # cheeks
                c = shade((min(255, base[0] + 12), base[1], base[2], 255), 0.99)
        if face in ("left", "right") and 3 <= y <= 5 and (x == 3 or x == 4):  # ears
            c = shade(base, 0.86 if y == 4 else 0.9)
        return c

    paint(img, HEAD, head)
    paint(img, BODY, fn_for(seed + 1))
    paint(img, RLEG, fn_for(seed + 2))
    paint(img, LLEG, fn_for(seed + 3))
    a = arms(slim)

    def arm(face, x, y, w, h):
        c = fn_for(seed + 4)(face, x, y, w, h)
        if y == h - 1 and face != "top":
            c = shade(c, 0.95)  # hands
        return c

    paint(img, a["rarm"], arm)
    paint(img, a["larm"], arm)
    return img


# ----------------------------------------------------------------------------------------- 2. eyes
EYE_IRIS = ["#3b6fd1", "#6fa8e6", "#3f8f4a", "#8a6a2f", "#5a3a1e",
            "#3a2414", "#7d8a94", "#b07a1e", "#2e8c8c", "#241812"]
EYE_WHITE = (247, 245, 240, 255)


def eyes_layer(i):
    img = new()
    iris = rgba(EYE_IRIS[i])
    pupil = shade(iris, 0.45)
    fx, fy = 8, 8
    shape = i % 3

    def put(x, y, c):
        img.putpixel((fx + x, fy + y), rgba(c))

    if shape == 0:      # white outside, iris inside (looking forward)
        put(1, 4, EYE_WHITE); put(2, 4, iris); put(5, 4, iris); put(6, 4, EYE_WHITE)
    elif shape == 1:    # iris outside
        put(1, 4, iris); put(2, 4, EYE_WHITE); put(5, 4, EYE_WHITE); put(6, 4, iris)
    else:               # small dark eyes with pupil and lashes
        put(1, 4, pupil); put(2, 4, iris); put(5, 4, iris); put(6, 4, pupil)
        put(0, 4, (40, 30, 28, 150)); put(7, 4, (40, 30, 28, 150))
    if i in (3, 7):     # tired lower lid
        put(1, 5, (0, 0, 0, 40)); put(2, 5, (0, 0, 0, 40)); put(5, 5, (0, 0, 0, 40)); put(6, 5, (0, 0, 0, 40))
    return img


# ----------------------------------------------------------------------------------------- 3. brows (tinted)
def brows_layer(i):
    img = new()
    fx, fy = 8, 8
    b = 150

    def put(x, y, v=b, a=255):
        img.putpixel((fx + x, fy + y), grey(v, a))

    if i == 0:
        for x in (1, 2, 5, 6): put(x, 3)
    elif i == 1:
        for x in (0, 1, 2, 5, 6, 7): put(x, 3, 130)
    elif i == 2:
        for x in (1, 2, 5, 6): put(x, 3, 175, 170)
    elif i == 3:   # arched
        put(1, 3); put(2, 2); put(5, 2); put(6, 3)
    elif i == 4:   # determined
        put(1, 2); put(2, 3); put(5, 3); put(6, 2)
    elif i == 5:   # unibrow
        for x in range(1, 7): put(x, 3, 140)
    elif i == 6:   # short
        put(2, 3); put(5, 3)
    elif i == 7:   # bushy
        for x in (1, 2, 5, 6): put(x, 3, 125)
        for x in (1, 2, 5, 6): put(x, 2, 160, 150)
    elif i == 8:   # long sloped
        put(0, 3); put(1, 3); put(2, 2); put(5, 2); put(6, 3); put(7, 3)
    else:          # raised and thin
        for x in (1, 2, 5, 6): put(x, 2, 165, 200)
    return img


# ----------------------------------------------------------------------------------------- 4. mouth
LIP = (110, 45, 45, 175)
TEETH = (246, 241, 230, 255)


def mouth_layer(i):
    img = new()
    fx, fy = 8, 8

    def put(x, y, c):
        img.putpixel((fx + x, fy + y), rgba(c))

    if i == 0:
        put(3, 6, LIP); put(4, 6, LIP)
    elif i == 1:   # smile
        put(2, 6, LIP); put(5, 6, LIP); put(3, 7, LIP); put(4, 7, LIP)
    elif i == 2:   # grin with teeth
        put(2, 6, LIP); put(3, 6, TEETH); put(4, 6, TEETH); put(5, 6, LIP)
    elif i == 3:   # smirk
        put(3, 6, LIP); put(4, 6, LIP); put(5, 5, (110, 45, 45, 120))
    elif i == 4:   # small
        put(4, 6, LIP)
    elif i == 5:   # full lips
        for x in (2, 3, 4, 5): put(x, 6, (175, 85, 85, 200))
    elif i == 6:   # frown
        put(3, 6, LIP); put(4, 6, LIP); put(2, 7, (110, 45, 45, 120)); put(5, 7, (110, 45, 45, 120))
    elif i == 7:   # open smile
        put(3, 6, (70, 25, 25, 220)); put(4, 6, (70, 25, 25, 220)); put(3, 7, (205, 95, 105, 230)); put(4, 7, (205, 95, 105, 230))
    elif i == 8:   # thin wide
        for x in (2, 3, 4, 5): put(x, 6, (110, 45, 45, 120))
    else:          # gap teeth
        put(2, 6, LIP); put(3, 6, TEETH); put(4, 6, LIP); put(5, 6, TEETH)
    return img


# ----------------------------------------------------------------------------------------- 5. beards (tinted)
def beard_layer(i):
    img = new()
    v = 160

    def pix(a=255, dv=0, seed=0, x=0, y=0):
        return grey(v + dv + noise(x, y, seed) * 10, a)

    def head(face, x, y, w, h):
        front = face == "front"
        side = face in ("left", "right")
        if i == 0:   # stubble
            if front and y >= 6 and (x + y) % 2 == 0:
                return pix(70, 0, 1, x, y)
            if side and near_front(face, x, w) and y >= 5:
                return pix(60, 0, 2, x, y)
            if face == "bottom" and (x + y) % 2 == 0:
                return pix(60)
        elif i == 1:  # moustache
            if front and y == 5 and 2 <= x <= 5:
                return pix(255, -10, 3, x, y)
        elif i == 2:  # goatee
            if front and ((y == 7 and 2 <= x <= 5) or (y == 6 and x in (2, 5))):
                return pix(255, 0, 4, x, y)
        elif i == 3:  # full beard
            if front and y >= 5 and not (y == 6 and x in (3, 4)) and not (y == 5 and 3 <= x <= 4):
                return pix(255, 0, 5, x, y)
            if front and y == 5 and x in (3, 4):
                return pix(255, -15, 5, x, y)
            if side and y >= 4 and (near_front(face, x, w) or y >= 6 or (face == "right" and x >= 4) or (face == "left" and x <= 3)):
                return pix(255, 0, 6, x, y)
            if face == "bottom" and y <= 4:
                return pix(255, -20)
        elif i == 4:  # chin strap
            if front and y == 7:
                return pix(255, 0, 7, x, y)
            if side and near_front(face, x, w) and y >= 3:
                return pix(255, 0, 8, x, y)
        elif i == 5:  # short beard
            if front and (y == 7 and 1 <= x <= 6 or y == 6 and x in (1, 6)):
                return pix(255, 0, 9, x, y)
            if side and y >= 6 and (face == "right" and x >= 4 or face == "left" and x <= 3):
                return pix(255, 0, 10, x, y)
        elif i == 6:  # long beard
            if front and y >= 5 and not (y == 6 and x in (3, 4)) and not (y == 5 and 3 <= x <= 4):
                return pix(255, -10, 11, x, y)
            if front and y == 5 and x in (3, 4):
                return pix(255, -25)
            if side and y >= 4:
                return pix(255, -10, 12, x, y)
            if face == "bottom":
                return pix(255, -25)
        elif i == 7:  # sideburns
            if side and near_front(face, x, w) and 2 <= y <= 6:
                return pix(255, 0, 13, x, y)
        elif i == 8:  # soul patch
            if front and y == 7 and x in (3, 4):
                return pix(210)
        elif i == 9:  # moustache and goatee
            if front and (y == 5 and 2 <= x <= 5 or y == 7 and 3 <= x <= 4):
                return pix(255, 0, 14, x, y)
        return None

    paint(img, HEAD, head)
    if i == 6:  # long beard falls onto the chest (drawn above the top layer)
        paint(img, JACKET, lambda f, x, y, w, h: pix(255, -5, 15, x, y)
              if f == "front" and y <= 3 and 2 <= x <= 5 and not (y == 3 and x in (2, 5)) else None)
    return img


# ----------------------------------------------------------------------------------------- 6. hair (tinted)
def hair_layer(i):
    """Hair styles 0..13. Base grey ~220 so the tint colour shows through, with darker shading."""
    img = new()
    seed = 100 + i

    def h(x, y, dv=0, a=255, s=0):
        return grey(220 + dv + noise(x, y, seed + s) * 14, a)

    def base_cover(front_rows=1, side_rows=3, back_rows=4, top=True):
        def fn(face, x, y, w, hh):
            if face == "top" and top:
                return h(x, y)
            if face == "front" and y < front_rows:
                return h(x, y, -10)
            if face in ("left", "right") and (y < side_rows or (y < side_rows + 1 and near_back(face, x, w))):
                return h(x, y, -15)
            if face == "back" and y < back_rows:
                return h(x, y, -20)
            return None
        return fn

    if i == 0:    # short crop
        paint(img, HEAD, base_cover(1, 2, 4))
        paint(img, HEAD, lambda f, x, y, w, hh: h(x, y, -10) if f == "front" and y == 1 and x in (0, 1, 6, 7) else None)
    elif i == 1:  # buzz cut
        paint(img, HEAD, lambda f, x, y, w, hh: h(x, y, -40, 200) if (f == "top" or (f in SIDES and y < (1 if f == "front" else 3))) else None)
    elif i == 2:  # side part
        paint(img, HEAD, base_cover(1, 3, 4))
        paint(img, HEAD, lambda f, x, y, w, hh: (h(x, y, -60) if f == "top" and x == 2 else
                                                 h(x, y, -5) if f == "front" and y == 1 and x >= 3 else None))
    elif i == 3:  # quiff
        paint(img, HEAD, base_cover(2, 2, 4))
        paint(img, HAT, lambda f, x, y, w, hh: (h(x, y, 10) if f == "top" and y <= 4 else
                                                h(x, y, 0) if f == "front" and y == 0 and 1 <= x <= 6 else None))
    elif i == 4:  # long straight
        paint(img, HEAD, base_cover(2, 8, 8))
        paint(img, HEAD, lambda f, x, y, w, hh: None if not (f == "front" and y == 1 and x in (3, 4)) else h(x, y, -50))
        paint(img, HAT, lambda f, x, y, w, hh: (h(x, y, -10, 255, 1) if f == "back" or (f in ("left", "right") and y >= 3 and not near_front(f, x, w))
                                                else None))
        paint(img, JACKET, lambda f, x, y, w, hh: h(x, y, -15, 255, 2) if f == "back" and y <= 4 else None)
    elif i == 5:  # bob
        paint(img, HEAD, base_cover(2, 6, 6))
        paint(img, HAT, lambda f, x, y, w, hh: (h(x, y, -5, 255, 3) if f in ("left", "right") and 2 <= y <= 5 and not near_front(f, x, w)
                                                else h(x, y, -10, 255, 3) if f == "back" and y <= 5 else None))
    elif i == 6:  # ponytail
        paint(img, HEAD, base_cover(1, 2, 5))
        paint(img, HAT, lambda f, x, y, w, hh: h(x, y, -20, 255, 4) if f == "back" and 3 <= x <= 4 and y >= 2 else None)
        paint(img, JACKET, lambda f, x, y, w, hh: h(x, y, -25, 255, 5) if f == "back" and 3 <= x <= 4 and y <= 3 else None)
    elif i == 7:  # bun
        paint(img, HEAD, base_cover(1, 2, 5))
        paint(img, HAT, lambda f, x, y, w, hh: (h(x, y, -15, 255, 6) if f == "top" and 2 <= x <= 5 and 4 <= y <= 7 else
                                                h(x, y, -25, 255, 6) if f == "back" and 2 <= x <= 5 and y <= 2 else None))
    elif i == 8:  # curly afro
        paint(img, HEAD, base_cover(1, 4, 6))
        curl = lambda x, y: -25 if (x + y * 3) % 4 == 0 else 0
        paint(img, HAT, lambda f, x, y, w, hh: (h(x, y, curl(x, y), 255, 7) if f == "top" or (f == "front" and y <= 1)
                                                or (f in ("left", "right") and y <= 5 and not (near_front(f, x, w) and y >= 2))
                                                or (f == "back" and y <= 6) else None))
    elif i == 9:  # mohawk
        paint(img, HEAD, lambda f, x, y, w, hh: (h(x, y, 0) if f == "top" and 3 <= x <= 4 else
                                                 h(x, y, -60, 90) if f in ("left", "right") and y <= 2 else
                                                 h(x, y, -10) if f in ("front", "back") and 3 <= x <= 4 and y <= 2 else None))
        paint(img, HAT, lambda f, x, y, w, hh: (h(x, y, 15) if f == "top" and 3 <= x <= 4 else
                                                h(x, y, 5) if f in ("front", "back") and 3 <= x <= 4 and y == 0 else None))
    elif i == 10:  # braids
        paint(img, HEAD, base_cover(1, 7, 8))
        braid = lambda x, y: -35 if (x + y) % 2 == 0 else 0
        paint(img, HAT, lambda f, x, y, w, hh: (h(x, y, braid(x, y), 255, 8) if f == "back" and x in (1, 2, 5, 6)
                                                else h(x, y, braid(x, y), 255, 8) if f in ("left", "right") and near_back(f, x, w) and y >= 2 else None))
        paint(img, JACKET, lambda f, x, y, w, hh: h(x, y, braid(x, y), 255, 9) if f == "back" and x in (1, 2, 5, 6) and y <= 5 else None)
    elif i == 11:  # heavy fringe
        paint(img, HEAD, base_cover(3, 7, 7))
        paint(img, HAT, lambda f, x, y, w, hh: h(x, y, -5, 255, 10) if f == "front" and y <= 2 and x not in (3,) else None)
    elif i == 12:  # receding
        paint(img, HEAD, lambda f, x, y, w, hh: (h(x, y, -5) if f == "top" and y >= 3 else
                                                 h(x, y, -15) if f in ("left", "right") and 1 <= y <= 3 and not near_front(f, x, w) and (f == "right" and x <= 4 or f == "left" and x >= 3) else
                                                 h(x, y, -20) if f == "back" and y <= 4 else None))
    else:          # wavy medium
        paint(img, HEAD, base_cover(2, 5, 6))
        wave = lambda x, y: -30 if (x + (y // 2)) % 3 == 0 else 0
        paint(img, HEAD, lambda f, x, y, w, hh: h(x, y, wave(x, y), 255, 11) if (f == "front" and y == 1 and x % 3 != 1) else None)
        paint(img, HAT, lambda f, x, y, w, hh: h(x, y, wave(x, y), 255, 12) if f in ("left", "right", "back") and 3 <= y <= 5 and not near_front(f, x, w) else None)
    return img


# ----------------------------------------------------------------------------------------- 7. tops (tinted)
OFF_WHITE = (250, 249, 244, 255)
DARK_DETAIL = (61, 52, 46, 255)


def top_layer(i, slim):
    img = new()
    a = arms(slim)
    seed = 200 + i

    def t(x, y, dv=0, s=0, alpha=255):
        return grey(225 + dv + noise(x, y, seed + s) * 8, alpha)

    def body_fn(rows=11, neck=True, extra=None):
        def fn(face, x, y, w, h):
            if extra:
                r = extra(face, x, y, w, h)
                if r is not None:
                    return r
            if face == "bottom":
                return None
            if face == "top":
                return t(x, y, -5)
            if y >= rows:
                return None
            if neck and face == "front" and y == 0 and 3 <= x <= 4:
                return None
            dv = -12 if face in ("left", "right") else (-8 if face == "back" else 0)
            if y == rows - 1:
                dv -= 18
            return t(x, y, dv)
        return fn

    def sleeve_fn(rows, cuff=True, extra=None):
        def fn(face, x, y, w, h):
            if extra:
                r = extra(face, x, y, w, h)
                if r is not None:
                    return r
            if face == "bottom":
                return None
            if face == "top":
                return t(x, y, -4, 1)
            if y >= rows:
                return None
            dv = -10 if face in ("left", "right", "back") else 0
            if cuff and y == rows - 1:
                dv -= 18
            return t(x, y, dv, 1)
        return fn

    def arms_paint(fn, overlay=False):
        paint(img, a["rsleeve" if overlay else "rarm"], fn)
        paint(img, a["lsleeve" if overlay else "larm"], fn)

    if i == 0:    # t-shirt
        paint(img, BODY, body_fn())
        arms_paint(sleeve_fn(4))
    elif i == 1:  # long sleeve
        paint(img, BODY, body_fn())
        arms_paint(sleeve_fn(11))
    elif i == 2:  # hoodie
        def extra(face, x, y, w, h):
            if face == "front" and 7 <= y <= 9 and 1 <= x <= 6:
                return t(x, y, -30)
            if face == "front" and y in (1, 2, 3) and x in (3, 4) and y > 0:
                return OFF_WHITE if y >= 2 else None
            if face == "back" and y <= 2:
                return t(x, y, -35)
            return None
        paint(img, BODY, body_fn(extra=extra))
        arms_paint(sleeve_fn(11))
        paint(img, JACKET, lambda f, x, y, w, h: t(x, y, -25, 3) if (f == "back" and y <= 1) or (f == "front" and y == 10) else None)
        arms_paint(lambda f, x, y, w, h: t(x, y, -22, 4) if f in SIDES and y == 10 else None, overlay=True)
    elif i == 3:  # button shirt
        def extra(face, x, y, w, h):
            if face == "front":
                if y == 0 and x in (2, 5):
                    return t(x, y, 15)
                if x == 4 and y in (2, 4, 6, 8):
                    return OFF_WHITE
                if x == 3 and 1 <= y <= 10:
                    return t(x, y, -20)
            return None
        paint(img, BODY, body_fn(extra=extra))
        arms_paint(sleeve_fn(7))
    elif i == 4:  # polo
        def extra(face, x, y, w, h):
            if face == "front":
                if y == 0 and x in (1, 2, 5, 6):
                    return t(x, y, 18)
                if x in (3, 4) and y == 1:
                    return t(x, y, -25)
                if x == 4 and y == 2:
                    return OFF_WHITE
            return None
        paint(img, BODY, body_fn(extra=extra))
        arms_paint(sleeve_fn(4))
    elif i == 5:  # striped sweater
        def extra(face, x, y, w, h):
            if face in SIDES and y < 11 and y % 3 == 1:
                return t(x, y, -55)
            return None
        paint(img, BODY, body_fn(extra=extra))
        arms_paint(sleeve_fn(11, extra=lambda f, x, y, w, h: t(x, y, -55, 1) if f in SIDES and y < 11 and y % 3 == 1 else None))
    elif i == 6:  # tank top
        def tank(face, x, y, w, h):
            if face in ("top", "bottom") or y >= 11:
                return None if face != "top" or x in (0, 7) else t(x, y)
            if face == "front" and y == 0 and not (x in (1, 2, 5, 6)):
                return None
            if face == "back" and y == 0 and not (x in (1, 2, 5, 6)):
                return None
            if face in ("left", "right") and y <= 1:
                return None
            return t(x, y, -12 if face in ("left", "right") else 0)
        paint(img, BODY, tank)
    elif i == 7:  # denim jacket over an off-white tee
        def inner(face, x, y, w, h):
            if face == "front" and x in (3, 4) and y < 11:
                return OFF_WHITE
            return None
        paint(img, BODY, body_fn(extra=inner, neck=False))
        arms_paint(sleeve_fn(11))
        paint(img, JACKET, lambda f, x, y, w, h: (None if f in ("top", "bottom") or y >= 11 or (f == "front" and x in (3, 4)) else
                                                  (200, 180, 120, 255) if f == "front" and y == 3 and x in (1, 6) else
                                                  t(x, y, -15 if y == 10 else 0, 5)))
        arms_paint(lambda f, x, y, w, h: t(x, y, -25 if y == 10 else -5, 6) if f in SIDES and y <= 10 else None, overlay=True)
    elif i == 8:  # blazer with tie
        def blazer(face, x, y, w, h):
            if face == "front" and x in (3, 4) and y < 11:
                if 1 <= y <= 7:
                    return (165, 28, 40, 255) if y < 7 or x == 3 else OFF_WHITE
                return OFF_WHITE
            if face == "front" and x in (2, 5) and y <= 3:
                return t(x, y, -35)
            return None
        paint(img, BODY, body_fn(extra=blazer, neck=False))
        arms_paint(sleeve_fn(11, cuff=False, extra=lambda f, x, y, w, h: OFF_WHITE if f in SIDES and y == 10 else None))
        paint(img, JACKET, lambda f, x, y, w, h: DARK_DETAIL if f == "front" and x == 2 and y in (6, 8) else None)
    elif i == 9:  # cardigan
        def card(face, x, y, w, h):
            if face == "front":
                if x in (3, 4) and y <= 2:
                    return OFF_WHITE
                if x == 4 and y in (4, 6, 8):
                    return (120, 85, 55, 255)
                if x in (3, 4):
                    return t(x, y, -25)
            if face in SIDES and y < 11 and (x + y) % 2 == 0:
                return t(x, y, -12)
            return None
        paint(img, BODY, body_fn(extra=card, neck=False))
        arms_paint(sleeve_fn(11, extra=lambda f, x, y, w, h: t(x, y, -12, 1) if f in SIDES and y < 11 and (x + y) % 2 == 0 else None))
    elif i == 10:  # sports jersey with number
        digit = ["####", "...#", "..#.", ".#..", ".#.."]
        def jersey(face, x, y, w, h):
            if face in ("front", "back") and 3 <= y <= 7 and 2 <= x <= 5 and digit[y - 3][x - 2] == "#":
                return OFF_WHITE
            if face in ("left", "right") and y < 11 and x in (1, 2):
                return OFF_WHITE
            return None
        paint(img, BODY, body_fn(extra=jersey))
        arms_paint(sleeve_fn(4, extra=lambda f, x, y, w, h: OFF_WHITE if f in SIDES and y == 3 else None))
    else:         # turtleneck
        def tn(face, x, y, w, h):
            if face in SIDES and y < 11 and x % 2 == 0:
                return t(x, y, -14)
            return None
        paint(img, BODY, body_fn(extra=tn, neck=False))
        arms_paint(sleeve_fn(11, extra=lambda f, x, y, w, h: t(x, y, -14, 1) if f in SIDES and y < 11 and x % 2 == 0 else None))
        paint(img, JACKET, lambda f, x, y, w, h: t(x, y, -8, 7) if f in SIDES and y == 0 else (t(x, y, -8, 7) if f == "top" else None))
    return img


# ----------------------------------------------------------------------------------------- 8. bottoms (tinted)
def bottom_layer(i):
    img = new()
    seed = 300 + i

    def p(x, y, dv=0, s=0):
        return grey(215 + dv + noise(x, y, seed + s) * 8, 255)

    def legs(rows, extra=None, overlay_rows=0, overlay_extra=None):
        def fn(face, x, y, w, h):
            if extra:
                r = extra(face, x, y, w, h)
                if r is not None:
                    return r
            if face == "top":
                return p(x, y, -5)
            if face == "bottom" or y >= rows:
                return None
            dv = -10 if face in ("left", "right", "back") else 0
            if y == rows - 1:
                dv -= 16
            return p(x, y, dv)
        paint(img, RLEG, fn)
        paint(img, LLEG, fn)
        if overlay_rows:
            def ov(face, x, y, w, h):
                if overlay_extra:
                    r = overlay_extra(face, x, y, w, h)
                    if r is not None:
                        return r
                if face in ("top", "bottom") or y >= overlay_rows:
                    return None
                return p(x, y, -6 if y < overlay_rows - 1 else -22, 1)
            paint(img, RPANTS, ov)
            paint(img, LPANTS, ov)

    def waist(belt=None):
        def fn(face, x, y, w, h):
            if face in SIDES and y == 11:
                if belt:
                    return belt(face, x)
                return p(x, y, -20)
            return None
        paint(img, BODY, fn)

    if i == 0:    # jeans
        legs(10, extra=lambda f, x, y, w, h: p(x, y, -28) if f == "front" and y == 1 and x in (0, 3) else
             (p(x, y, -22) if f in ("left", "right") and near_front(f, x, w) and y < 10 else None))
        waist()
    elif i == 1:  # shorts
        legs(6)
        waist()
    elif i == 2:  # short skirt
        legs(4, overlay_rows=6)
        waist()
    elif i == 3:  # long skirt
        legs(10, overlay_rows=10, overlay_extra=lambda f, x, y, w, h: p(x, y, -30, 2) if f in SIDES and (x + y) % 5 == 0 and y < 9 else None)
        waist()
    elif i == 4:  # sweatpants with side stripe
        legs(10, extra=lambda f, x, y, w, h: OFF_WHITE if f in ("left", "right") and x == 1 and y < 9 else None)
        waist()
    elif i == 5:  # cargo trousers
        legs(10, extra=lambda f, x, y, w, h: p(x, y, -32) if f in ("left", "right") and 4 <= y <= 6 and 1 <= x <= 2 else None)
        waist()
    elif i == 6:  # leggings
        legs(10, extra=lambda f, x, y, w, h: grey(160 + noise(x, y, seed) * 5) if f in SIDES and y < 10 else None)
        waist()
    elif i == 7:  # cuffed jeans
        legs(10, extra=lambda f, x, y, w, h: p(x, y, 20) if f in SIDES and y == 8 else None)
        waist()
    elif i == 8:  # dress trousers with belt
        legs(10, extra=lambda f, x, y, w, h: p(x, y, 12) if f == "front" and x == 1 and y < 9 else None)
        waist(lambda f, x: (205, 170, 70, 255) if f == "front" and x in (3, 4) else (88, 58, 38, 255))
    else:         # bermudas
        legs(8, extra=lambda f, x, y, w, h: p(x, y, -30) if f == "front" and y == 2 and x == 2 else None)
        waist()
    return img


# ----------------------------------------------------------------------------------------- 9. shoes
def shoes_layer(i):
    img = new()

    def make(rows, main, sole=None, detail=None, toe=None):
        def fn(face, x, y, w, h):
            if face == "bottom":
                return sole or shade(main, 0.7)
            if face == "top":
                return None
            if y < h - rows:
                return None
            if sole and y == h - 1:
                return sole
            if detail:
                r = detail(face, x, y, w, h)
                if r is not None:
                    return r
            if toe and face == "front" and y == h - 2:
                return toe
            return shade(main, 0.9 if face in ("left", "right", "back") else 1.0)
        paint(img, RLEG, fn)
        paint(img, LLEG, fn)

    if i == 0:
        make(2, (236, 236, 230, 255), (190, 190, 186, 255), toe=(250, 249, 244, 255))
    elif i == 1:
        make(4, (38, 34, 34, 255), (22, 20, 20, 255), detail=lambda f, x, y, w, h: (70, 66, 64, 255) if y == h - 4 else None)
    elif i == 2:
        make(4, (110, 72, 42, 255), (60, 40, 25, 255), detail=lambda f, x, y, w, h: (140, 98, 60, 255) if y == h - 4 else None)
    elif i == 3:
        make(2, (196, 40, 46, 255), (240, 238, 232, 255))
    elif i == 4:   # sandals: straps only
        def fn(face, x, y, w, h):
            if face == "bottom":
                return (120, 82, 50, 255)
            if face in SIDES and y == h - 1:
                return (120, 82, 50, 255)
            if face == "front" and y == h - 2 and x in (1, 2):
                return (140, 98, 60, 255)
            return None
        paint(img, RLEG, fn)
        paint(img, LLEG, fn)
    elif i == 5:
        make(2, (74, 44, 28, 255), (40, 25, 16, 255), toe=(96, 60, 38, 255))
    elif i == 6:
        make(3, (40, 70, 160, 255), (240, 238, 232, 255), detail=lambda f, x, y, w, h: (250, 249, 244, 255) if f == "front" and y == h - 3 and x in (1, 2) else None)
    elif i == 7:
        make(2, (120, 205, 60, 255), (245, 245, 240, 255), detail=lambda f, x, y, w, h: (40, 40, 40, 255) if f in ("left", "right") and y == h - 2 and x in (1, 2) else None)
    elif i == 8:
        make(5, (232, 196, 40, 255), (150, 120, 20, 255))
    else:
        make(1, (230, 150, 170, 255), (200, 120, 140, 255))
        paint(img, RPANTS, lambda f, x, y, w, h: (240, 170, 190, 255) if f in SIDES and y == h - 1 else None)
        paint(img, LPANTS, lambda f, x, y, w, h: (240, 170, 190, 255) if f in SIDES and y == h - 1 else None)
    return img


# ----------------------------------------------------------------------------------------- 10. accessories
def accessory_layer(i):
    img = new()

    def glasses(frame, lens):
        def fn(face, x, y, w, h):
            if face == "front" and y == 4:
                return lens if x in (1, 2, 5, 6) else frame
            if face in ("left", "right") and y == 4 and (near_front(face, x, w) or (face == "right" and x >= 5) or (face == "left" and x <= 2)):
                return frame
            return None
        paint(img, HAT, fn)

    if i == 0:
        glasses((35, 30, 30, 255), (180, 210, 230, 70))
    elif i == 1:
        glasses((25, 22, 22, 255), (20, 20, 25, 235))
    elif i == 2:
        glasses((200, 165, 60, 255), (200, 220, 235, 60))
    elif i == 3:   # red cap
        red, dark = (190, 36, 40, 255), (140, 24, 28, 255)
        paint(img, HAT, lambda f, x, y, w, h: (red if f == "top" else
                                               dark if f == "front" and y == 1 else
                                               red if f in SIDES and y <= 1 else None))
    elif i == 4:   # beanie
        g, fold = (60, 120, 80, 255), (80, 150, 100, 255)
        paint(img, HAT, lambda f, x, y, w, h: (g if f == "top" else
                                               fold if f in SIDES and y == 2 else
                                               g if f in SIDES and y <= 1 else None))
    elif i == 5:   # headband
        paint(img, HAT, lambda f, x, y, w, h: ((235, 60, 60, 255) if f in SIDES and y == 1 else None))
    elif i == 6:   # earrings
        paint(img, HEAD, lambda f, x, y, w, h: (230, 196, 70, 255) if f in ("left", "right") and y == 6 and x in (3, 4) else None)
    elif i == 7:   # gold necklace
        def fn(face, x, y, w, h):
            if face != "front":
                return None
            if (y == 0 and x in (1, 6)) or (y == 1 and x in (2, 5)):
                return (225, 190, 70, 255)
            if y == 2 and x in (3, 4):
                return (240, 210, 90, 255) if x == 3 else (190, 150, 50, 255)
            return None
        paint(img, JACKET, fn)
    elif i == 8:   # plaid scarf
        def fn(face, x, y, w, h):
            if face in ("top", "bottom"):
                return None
            c1, c2 = (170, 40, 40, 255), (220, 190, 120, 255)
            if y <= 1 or (face == "front" and x in (5, 6) and y <= 6):
                return c2 if (x + y) % 3 == 0 else c1
            return None
        paint(img, JACKET, fn)
    else:          # headphones
        black, grey_ = (30, 30, 34, 255), (90, 90, 96, 255)
        paint(img, HAT, lambda f, x, y, w, h: (black if f in ("left", "right") and 2 <= y <= 5 and 2 <= x <= 5 else
                                               grey_ if f == "top" and y in (3, 4) else None))
    return img



# ----------------------------------------------------------------------------------------- 11. uniforms (untinted)
def uniform_layer(i, slim):
    """Work uniforms; they replace top and bottom. 0 = police officer."""
    img = new()
    a = arms(slim)
    navy, navy_d, navy_l = (30, 42, 82, 255), (20, 28, 58, 255), (44, 60, 112, 255)
    shirt, shirt_d = (92, 128, 186, 255), (70, 100, 150, 255)
    gold, black, white = (226, 190, 70, 255), (26, 26, 30, 255), (236, 236, 240, 255)

    def body(face, x, y, w, h):
        if face == "bottom":
            return None
        if face == "top":
            return shade(shirt, 0.9)
        if y == 11:
            return black if not (face == "front" and x in (3, 4)) else gold
        if face == "front":
            if y == 0 and 3 <= x <= 4:
                return navy_d
            if x == 4 and y in (3, 5, 7, 9):
                return white
            if x == 1 and y in (2, 3):
                return gold if y == 2 else shade(gold, 0.75)
            if x == 6 and y == 2:
                return navy_l
            if x in (3, 4):
                return shade(shirt, 0.92)
        return shade(shirt, 0.85 if face in ("left", "right") else (0.9 if face == "back" else 1.0))

    def sleeve(face, x, y, w, h):
        if face == "bottom":
            return None
        if face == "top":
            return shade(shirt, 0.9)
        if y >= 6:
            return None
        if y == 0 and face in ("right", "left", "front", "back"):
            return navy_l
        return shade(shirt, 0.85 if face in ("left", "right", "back") else 1.0) if y < 5 else shirt_d

    def legs(face, x, y, w, h):
        if face == "top":
            return navy
        if face == "bottom" or y >= 10:
            return None
        if face in ("left", "right") and x == 1:
            return navy_l
        return shade(navy, 0.85 if face in ("left", "right", "back") else 1.0)

    def cap(face, x, y, w, h):
        if face == "top":
            return navy if (x + y) % 5 else navy_l
        if face == "bottom":
            return None
        if y > 2:
            return None
        if face == "front":
            if y == 2:
                return black
            if y == 1 and x in (3, 4):
                return gold
            return navy_d if y == 1 else navy
        return black if y == 2 else navy

    paint(img, BODY, body)
    paint(img, a["rarm"], sleeve)
    paint(img, a["larm"], sleeve)
    paint(img, RLEG, legs)
    paint(img, LLEG, legs)
    paint(img, HAT, cap)
    return img


# ----------------------------------------------------------------------------------------- output
COUNTS = {"skin": 10, "eyes": 10, "brows": 10, "mouth": 10, "beard": 10,
          "hair": 14, "top": 12, "bottom": 10, "shoes": 10, "accessory": 10,
          "uniform": 1}


def generate():
    written = 0
    for i, tone in enumerate(SKIN_TONES):
        save(skin_layer(tone, False), f"skin/{i}.png")
        save(skin_layer(tone, True), f"skin/{i}_slim.png")
        written += 2
    for i in range(COUNTS["eyes"]):
        save(eyes_layer(i), f"eyes/{i}.png"); written += 1
    for i in range(COUNTS["brows"]):
        save(brows_layer(i), f"brows/{i}.png"); written += 1
    for i in range(COUNTS["mouth"]):
        save(mouth_layer(i), f"mouth/{i}.png"); written += 1
    for i in range(COUNTS["beard"]):
        save(beard_layer(i), f"beard/{i}.png"); written += 1
    for i in range(COUNTS["hair"]):
        save(hair_layer(i), f"hair/{i}.png"); written += 1
    for i in range(COUNTS["top"]):
        save(top_layer(i, False), f"top/{i}.png")
        save(top_layer(i, True), f"top/{i}_slim.png")
        written += 2
    for i in range(COUNTS["bottom"]):
        save(bottom_layer(i), f"bottom/{i}.png"); written += 1
    for i in range(COUNTS["shoes"]):
        save(shoes_layer(i), f"shoes/{i}.png"); written += 1
    for i in range(COUNTS["accessory"]):
        save(accessory_layer(i), f"accessory/{i}.png"); written += 1
    for i in range(COUNTS["uniform"]):
        save(uniform_layer(i, False), f"uniform/{i}.png")
        save(uniform_layer(i, True), f"uniform/{i}_slim.png")
        written += 2
    print(f"wrote {written} citizen layer textures to {OUT.relative_to(ROOT)}")


# ----------------------------------------------------------------------------------------- preview
HAIR_COLORS = [(28, 24, 22), (60, 40, 28), (96, 64, 40), (140, 100, 64), (128, 52, 30), (190, 98, 44),
               (222, 190, 120), (238, 228, 200), (150, 150, 150), (232, 232, 232), (60, 90, 190), (210, 90, 150)]
CLOTH_COLORS = [(235, 235, 235), (40, 40, 46), (34, 48, 92), (52, 96, 180), (120, 180, 225), (30, 130, 130),
                (60, 130, 60), (110, 120, 60), (230, 200, 60), (225, 125, 40), (190, 40, 40), (110, 30, 40),
                (225, 130, 170), (110, 60, 150), (110, 75, 50), (190, 175, 150)]


def tint(img, color):
    out = img.copy()
    px = out.load()
    for y in range(64):
        for x in range(64):
            r, g, b, a = px[x, y]
            if a and r == g == b:
                px[x, y] = (r * color[0] // 255, g * color[1] // 255, b * color[2] // 255, a)
    return out


def compose(app):
    slim = "_slim" if app["slim"] else ""
    load = lambda rel: Image.open(OUT / rel).convert("RGBA")
    img = load(f"skin/{app['skin']}{slim}.png")
    layers = [load(f"eyes/{app['eyes']}.png"), tint(load(f"brows/{app['brows']}.png"), app["hc"]),
              load(f"mouth/{app['mouth']}.png"), tint(load(f"bottom/{app['bottom']}.png"), app["bc"]),
              load(f"shoes/{app['shoes']}.png"), tint(load(f"top/{app['top']}{slim}.png"), app["tc"])]
    if app["beard"] >= 0:
        layers.append(tint(load(f"beard/{app['beard']}.png"), app["hc"]))
    if app["hair"] >= 0:
        layers.append(tint(load(f"hair/{app['hair']}.png"), app["hc"]))
    if app["acc"] >= 0:
        layers.append(load(f"accessory/{app['acc']}.png"))
    for layer in layers:
        img = Image.alpha_composite(img, layer)
    return img


def front_view(skin, slim):
    """Flat front projection (base + overlay) of a composed skin, 16x32 pixels."""
    view = Image.new("RGBA", (16, 32), (0, 0, 0, 0))
    w = 3 if slim else 4

    def blit(base, overlay, dx, dy):
        for b in (base, overlay):
            fx, fy, fw, fh = faces(b)["front"]
            view.alpha_composite(skin.crop((fx, fy, fx + fw, fy + fh)), (dx, dy))

    a = arms(slim)
    blit(HEAD, HAT, 4, 0)
    blit(BODY, JACKET, 4, 8)
    blit(a["rarm"], a["rsleeve"], 4 - w, 8)
    blit(a["larm"], a["lsleeve"], 12, 8)
    blit(RLEG, RPANTS, 4, 20)
    blit(LLEG, LPANTS, 8, 20)
    return view


def preview(count=40):
    import random
    rnd = random.Random(7)
    sheet = Image.new("RGBA", (count // 2 * 20 * 4, 2 * 36 * 4), (90, 120, 90, 255))
    for n in range(count):
        app = {"slim": rnd.random() < 0.5, "skin": rnd.randrange(10), "eyes": rnd.randrange(10),
               "brows": rnd.randrange(10), "mouth": rnd.randrange(10), "bottom": rnd.randrange(10),
               "shoes": rnd.randrange(10), "top": rnd.randrange(12),
               "beard": rnd.randrange(-6, 10), "hair": rnd.randrange(-1, 14), "acc": rnd.randrange(-8, 10),
               "hc": rnd.choice(HAIR_COLORS), "tc": rnd.choice(CLOTH_COLORS), "bc": rnd.choice(CLOTH_COLORS)}
        view = front_view(compose(app), app["slim"]).resize((64, 128), Image.NEAREST)
        sheet.alpha_composite(view, ((n % (count // 2)) * 80 + 8, (n // (count // 2)) * 144 + 8))
    path = ROOT / "build/citizen_preview.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(path)
    print("wrote", path.relative_to(ROOT))


if __name__ == "__main__":
    generate()
    if "--preview" in sys.argv:
        preview()
