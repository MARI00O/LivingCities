#!/usr/bin/env python3
"""Deterministic generator for the full-skin looks of young women in LivingCities.

Usage (from the project root):
    python3 tools/texgen/generate_young_women.py            # writes all looks
    python3 tools/texgen/generate_young_women.py --preview  # also writes build/young_women_preview.png

Requires Pillow. Output: src/main/resources/assets/livingcities/textures/entity/citizen/young_woman/<index>.png
(complete 64x64 slim player skins, used by CitizenAppearance "preset" looks; see CitizenSkinComposer).
All art is original and produced by code; no external input is used. The style - soft shaded pastel pixel art,
big eyes with lashes, blush, layered hair with volume on the second layer, layered outfits - follows the kind of
community skins the user described, but no pixels are copied from any skin.
"""
import colorsys
import random
import sys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/livingcities/textures/entity/citizen/young_woman"
COUNT = 96  # must match CitizenAppearance.YOUNG_WOMAN_LOOKS

# ----------------------------------------------------------------------------------------- layout
# Box UV: (u, v, width, height, depth); arms are slim (3 pixels).
BOXES = {
    "head": ((0, 0, 8, 8, 8), (32, 0, 8, 8, 8)),
    "body": ((16, 16, 8, 12, 4), (16, 32, 8, 12, 4)),
    "rarm": ((40, 16, 3, 12, 4), (40, 32, 3, 12, 4)),
    "larm": ((32, 48, 3, 12, 4), (48, 48, 3, 12, 4)),
    "rleg": ((0, 16, 4, 12, 4), (0, 32, 4, 12, 4)),
    "lleg": ((16, 48, 4, 12, 4), (0, 48, 4, 12, 4)),
}
FACE_LIGHT = {"right": -0.45, "front": 0.0, "left": -0.45, "back": -0.8, "top": 0.55, "bottom": -1.3}


class Part:
    """A box of the model: the wrap-around strip (right, front, left, back) plus top and bottom, two layers."""

    def __init__(self, name):
        self.name = name
        (u, v, w, h, d), _ = BOXES[name]
        self.w, self.h, self.d = w, h, d
        self.around = 2 * (w + d)
        self.layers = [dict(), dict()]  # (face, x, y) -> rgba

    def face_of(self, col):
        col %= self.around
        if col < self.d:
            return "right", col
        if col < self.d + self.w:
            return "front", col - self.d
        if col < 2 * self.d + self.w:
            return "left", col - self.d - self.w
        return "back", col - 2 * self.d - self.w

    def front_col(self, x):
        return self.d + x

    def back_col(self, x):
        return 2 * self.d + self.w + x

    def put(self, layer, col, row, color):
        face, x = self.face_of(col)
        if 0 <= row < self.h:
            self.set(layer, face, x, row, color)

    def set(self, layer, face, x, y, color):
        if color is None:
            self.layers[layer].pop((face, x, y), None)
        else:
            self.layers[layer][(face, x, y)] = color if len(color) == 4 else (*color, 255)

    def get(self, layer, face, x, y):
        return self.layers[layer].get((face, x, y))

    def blit(self, img):
        for layer, box in enumerate(BOXES[self.name]):
            u, v, w, h, d = box
            origin = {"top": (u + d, v), "bottom": (u + d + w, v), "right": (u, v + d), "front": (u + d, v + d),
                      "left": (u + d + w, v + d), "back": (u + 2 * d + w, v + d)}
            for (face, x, y), c in self.layers[layer].items():
                ox, oy = origin[face]
                img.putpixel((ox + x, oy + y), c)


# ----------------------------------------------------------------------------------------- colour

def clamp(v):
    return max(0, min(255, int(round(v))))


def ramp(rgb, warm=0.0):
    """Tones -4..+3 of a base colour: highlights lighter, a little less saturated and warmer; shadows darker,
    more saturated and shifted towards purple (soft pastel look)."""
    r, g, b = [c / 255.0 for c in rgb]
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    tones = {}
    for lvl in range(-4, 4):
        if lvl >= 0:
            nv = v + (1.0 - v) * 0.30 * lvl + 0.035 * lvl
            ns = s * (1.0 - 0.13 * lvl)
            nh = shift_hue(h, 0.08 + warm, 0.012 * lvl)
        else:
            nv = v * (1.0 + 0.13 * lvl)
            ns = min(1.0, s * (1.0 - 0.10 * lvl) + 0.03 * -lvl)
            nh = shift_hue(h, 0.78, 0.016 * -lvl)
        cr, cg, cb = colorsys.hsv_to_rgb(nh % 1.0, max(0.0, min(1.0, ns)), max(0.0, min(1.0, nv)))
        tones[lvl] = (clamp(cr * 255), clamp(cg * 255), clamp(cb * 255))
    return tones


def shift_hue(h, target, amount):
    d = (target - h + 0.5) % 1.0 - 0.5
    step = max(-amount, min(amount, d))
    return h + step


def tone(r, lvl):
    return r[max(-4, min(3, int(round(lvl))))]


def mix(a, b, t):
    return tuple(clamp(a[i] * (1 - t) + b[i] * t) for i in range(3))


# ----------------------------------------------------------------------------------------- palettes

SKINS = [(255, 230, 216), (250, 218, 198), (242, 204, 178), (228, 182, 150), (200, 146, 110), (160, 106, 76),
         (118, 76, 56)]
HAIR_NATURAL = [(36, 28, 36), (62, 40, 36), (96, 60, 44), (128, 84, 58), (168, 118, 78), (206, 162, 104),
                (232, 210, 166), (150, 56, 44), (196, 98, 56), (214, 140, 108)]
HAIR_DYED = [(240, 176, 196), (204, 104, 132), (186, 164, 218), (150, 184, 232), (150, 212, 192),
             (232, 232, 240), (120, 40, 64), (44, 44, 70)]
EYES = [(96, 60, 40), (60, 38, 30), (70, 120, 190), (80, 140, 90), (120, 130, 140), (140, 110, 60),
        (130, 90, 170), (180, 50, 60), (200, 100, 140), (70, 160, 170)]
CLOTH = [(250, 246, 240), (236, 228, 214), (40, 36, 44), (52, 56, 92), (120, 40, 56), (220, 160, 172),
         (150, 172, 140), (180, 166, 210), (160, 196, 228), (222, 186, 90), (130, 96, 72), (150, 150, 160),
         (196, 60, 64), (84, 116, 168), (244, 206, 180), (96, 120, 96), (232, 132, 120), (70, 70, 80),
         (250, 220, 230), (200, 210, 236)]
DENIM = [(84, 116, 168), (60, 86, 130), (150, 176, 210), (52, 52, 64)]
LACE = (250, 248, 244)


def pick_cloth(rng, avoid=None):
    while True:
        c = rng.choice(CLOTH)
        if avoid is None or sum(abs(c[i] - avoid[i]) for i in range(3)) > 90:
            return c


# ----------------------------------------------------------------------------------------- look

class Look:
    def __init__(self, index):
        rng = random.Random(9187 + index * 7919)
        self.rng = rng
        self.index = index
        self.skin = ramp(SKINS[[0, 1, 2, 1, 3, 2, 4, 0, 5, 1, 6, 2][index % 12]], warm=0.02)
        dyed = rng.random() < 0.3
        self.hair_base = rng.choice(HAIR_DYED if dyed else HAIR_NATURAL)
        self.hair = ramp(self.hair_base)
        self.eye = ramp(rng.choice(EYES))
        self.hairstyle = HAIRSTYLES[(index * 5 + index // 12) % len(HAIRSTYLES)]
        self.bangs = rng.choice(["blunt", "side", "center", "wispy", "side_r"])
        self.eye_style = rng.choice(["round", "round", "anime", "lashes", "soft"])
        self.outfit = OUTFITS[(index * 7 + 3 + index // len(HAIRSTYLES)) % len(OUTFITS)]
        self.accessory = rng.choice(ACCESSORIES)
        self.c1 = pick_cloth(rng)
        self.c2 = pick_cloth(rng, self.c1)
        self.c3 = pick_cloth(rng, self.c2)
        self.legwear = rng.choice(["bare", "bare", "tights", "knee_socks", "stockings", "sheer", "socks"])
        self.shoes = rng.choice(["sneakers", "boots", "mary_janes", "flats", "high_boots", "loafers"])
        self.parts = {name: Part(name) for name in BOXES}


def noise(rng, amount=0.55):
    return (rng.random() - 0.5) * amount


# ----------------------------------------------------------------------------------------- base skin

def paint_skin(look):
    rng = look.rng
    for name, part in look.parts.items():
        for col in range(part.around):
            face, _ = part.face_of(col)
            for row in range(part.h):
                lvl = FACE_LIGHT[face] * 0.6 + 0.25 - row / part.h * 0.5 + noise(rng, 0.08)
                if name == "head":
                    lvl += 0.2
                part.put(0, col, row, tone(look.skin, lvl))
        for face in ("top", "bottom"):
            for x in range(part.w):
                for y in range(part.d):
                    part.set(0, face, x, y, tone(look.skin, FACE_LIGHT[face] * 0.5))
    # Soft shade below the chin on the neck (body top rows).
    body = look.parts["body"]
    for x in range(2, 6):
        body.set(0, "front", x, 0, tone(look.skin, -1))


def paint_face(look):
    head = look.parts["head"]
    skin, eye, hair = look.skin, look.eye, look.hair
    lash = mix(hair[-4], (20, 14, 22), 0.6)
    white = (252, 250, 250)
    f = lambda x, y, c: head.set(0, "front", x, y, c)
    style = look.eye_style
    for side, (outer, inner) in (("r", (1, 2)), ("l", (6, 5))):
        if style == "round":
            f(outer, 4, lash), f(inner, 4, lash)
            f(outer, 5, tone(eye, 0)), f(inner, 5, tone(eye, -2))
        elif style == "anime":
            f(outer, 4, lash), f(inner, 4, tone(eye, -3))
            f(outer, 5, tone(eye, 1)), f(inner, 5, tone(eye, -1))
            f(outer - 1 if side == "r" else outer + 1, 4, mix(lash, skin[0], 0.4))
        elif style == "lashes":
            f(outer, 3, mix(lash, skin[0], 0.35))
            f(outer, 4, lash), f(inner, 4, lash)
            f(outer, 5, white), f(inner, 5, tone(eye, -1))
        else:  # soft: half-closed, gentle
            f(outer, 4, mix(lash, skin[0], 0.25)), f(inner, 4, lash)
            f(outer, 5, tone(eye, -1)), f(inner, 5, tone(eye, 0))
    # Blush, nose hint and small lips.
    blush = mix(skin[0], (236, 120, 140), 0.38)
    f(1, 6, blush), f(6, 6, blush)
    f(3, 5, mix(skin[0], skin[-1], 0.5))
    lip = mix(skin[0], (206, 96, 110), 0.45)
    if look.rng.random() < 0.5:
        f(3, 6, lip), f(4, 6, mix(lip, skin[0], 0.4))
    else:
        f(4, 6, lip)
    f(2, 7, tone(skin, -1)), f(5, 7, tone(skin, -1))


# ----------------------------------------------------------------------------------------- hair

def hair_tone(look, col, row, base=0.0, face="front"):
    """Strand shading: each column has its own offset, a shine band near the top of the head, darker ends."""
    rng = look.rng
    strand = ((col * 37 + look.index * 11) % 7) / 7.0 - 0.45
    lvl = base + strand * 0.9 + FACE_LIGHT.get(face, 0.0) * 0.7 + noise(rng, 0.5)
    return tone(look.hair, lvl)


def hair_head(look):
    """Hair on the head: top, sides, back, bangs and the face frame; volume on the second layer."""
    head = look.parts["head"]
    style = look.hairstyle
    rng = look.rng
    tied = style["tied"]
    frame = style["frame"]  # rows of hair beside the face (0 = none)
    for x in range(8):
        for y in range(8):
            shine = 1.0 if y in (3, 4) and (x + y) % 3 else 0.0
            head.set(0, "top", x, y, hair_tone(look, x, y, 0.4 + shine * 0.5, "top"))
    for col in list(range(0, 8)) + list(range(16, 32)):
        face, x = head.face_of(col)
        for row in range(8):
            lvl = 0.6 - row * 0.22 + (0.8 if row == 1 and (col % 3) else 0.0)
            if face in ("right", "left") and tied and row >= 4:
                near_face = (x >= 5) if face == "right" else (x <= 2)
                if near_face:
                    continue  # ear and cheek show with tied-up hair
            if face in ("right", "left") and style["short"] and row >= 6:
                continue
            if face == "back" and style["short"] and row == 7 and x % 2:
                continue
            head.put(0, col, row, hair_tone(look, col, row, lvl, face))
    # Bangs.
    bangs = BANGS[look.bangs]
    for y, rowmask in enumerate(bangs):
        for x, ch in enumerate(rowmask):
            if ch == "#":
                lvl = 0.9 - y * 0.35 + (0.7 if y == 0 and x % 3 == 1 else 0.0)
                head.set(0, "front", x, y, hair_tone(look, x + 8, y, lvl))
    for y in range(3, 3 + frame):
        if y < 8:
            head.set(0, "front", 0, y, hair_tone(look, 8, y, 0.1 - (y - 3) * 0.2))
            head.set(0, "front", 7, y, hair_tone(look, 15, y, 0.1 - (y - 3) * 0.2))
    # Volume on the second layer: fluffy edge strands.
    for col in range(head.around):
        face, x = head.face_of(col)
        for row in range(8):
            if face == "front":
                edge = x in (0, 7) and row < 3 + frame and row >= 1
                top = row == 0 and rng.random() < 0.55
                if edge and rng.random() < 0.8 or top:
                    head.put(1, col, row, hair_tone(look, col, row, 0.9 - row * 0.15))
            elif not (tied and face != "back" and row >= 4):
                if style["short"] and row >= 6:
                    continue
                if rng.random() < (0.55 if row < 6 else 0.4):
                    head.put(1, col, row, hair_tone(look, col + 3, row, 0.5 - row * 0.2, face))
    for x in range(8):
        for y in range(8):
            if rng.random() < 0.45:
                head.set(1, "top", x, y, hair_tone(look, x + 2, y, 0.9, "top"))


def hair_body(look):
    """Hair falling over the back and shoulders, tails, braids and buns."""
    style = look.hairstyle
    body = look.parts["body"]
    head = look.parts["head"]
    rng = look.rng
    length = style["length"]
    kind = style["kind"]
    if length > 0 and kind in ("loose", "wavy"):
        for x in range(8):
            wave = (1 if (x + look.index) % 3 == 0 else 0) if kind == "wavy" else (x % 2)
            rows = max(1, length - wave)
            for y in range(min(rows, 12)):
                body.set(1, "back", x, y, hair_tone(look, x + 16, y, 0.3 - y * 0.12, "back"))
        for face, xs in (("right", (0, 1)), ("left", (2, 3))):
            for x in xs:
                for y in range(min(length - 2, 12)):
                    body.set(1, face, x, y, hair_tone(look, x, y, 0.2 - y * 0.12, face))
        if style["front"]:
            # Locks over the shoulders.
            for x in (0, 7):
                for y in range(min(style["front"], 12)):
                    body.set(1, "front", x, y, hair_tone(look, x + 8, y, 0.4 - y * 0.18))
            if kind == "wavy":
                for y in range(1, min(style["front"], 12), 3):
                    body.set(1, "front", 1, y, hair_tone(look, 9, y, 0.2))
                    body.set(1, "front", 6, y, hair_tone(look, 14, y, 0.2))
    if kind == "ponytail":
        for y in range(min(length, 12)):
            width = (3, 4) if y < length - 2 else (3,)
            for x in width:
                body.set(1, "back", x, y, hair_tone(look, x + 16, y, 0.4 - y * 0.15, "back"))
        tie = tone(ramp(look.c2), 0)
        head.set(1, "back", 3, 5, tie), head.set(1, "back", 4, 5, tie)
        for y in range(2, 5):
            head.set(1, "back", 3, y, hair_tone(look, 19, y, 1.0, "back"))
            head.set(1, "back", 4, y, hair_tone(look, 20, y, 0.8, "back"))
    if kind == "twintails":
        tie = tone(ramp(look.c2), 1)
        for side, face_x, back_xs in (("r", 0, (0, 1)), ("l", 3, (6, 7))):
            face = "right" if side == "r" else "left"
            head.set(1, face, face_x if side == "r" else 3, 4, tie)
            for y in range(min(length, 12)):
                for x in back_xs:
                    if y < length - 1 or x in (1, 6):
                        body.set(1, "back", x, y, hair_tone(look, x + 16, y, 0.3 - y * 0.12, "back"))
                sx = 0 if side == "r" else 3
                body.set(1, face, sx, y, hair_tone(look, sx, y, 0.1 - y * 0.12, face))
                if y < length - 3:
                    body.set(1, face, 1 if side == "r" else 2, y, hair_tone(look, 1, y, 0.3 - y * 0.12, face))
            for y in range(4, 8):
                head.set(1, face, 0 if side == "r" else 3, y, hair_tone(look, 0, y, 0.5, face))
                head.set(1, face, 1 if side == "r" else 2, y, hair_tone(look, 1, y, 0.7, face))
    if kind == "braid":
        tie = tone(ramp(look.c2), 0)
        for y in range(min(length, 12)):
            x = 1 if y < 9 else 2
            lvl = 0.9 if (y % 2) else -0.4
            body.set(1, "front", x, y, hair_tone(look, 9, y, lvl))
            body.set(1, "front", x + 1 if y % 2 else x, y, hair_tone(look, 10, y, lvl - 0.4))
        body.set(1, "front", 2, min(length, 12) - 1, tie)
        for y in range(3):
            body.set(1, "back", 0, y, hair_tone(look, 16, y, 0.2, "back"))
    if kind == "buns":
        for x0 in (0, 5):
            for x in (x0, x0 + 1, x0 + 2):
                for y in (0, 1, 2):
                    if (x - x0 - 1) ** 2 + (y - 1) ** 2 <= 2:
                        head.set(1, "top", x, y + (5 if x0 == 0 else 5), hair_tone(look, x, y, 1.0 - y * 0.3, "top"))
        for x in (0, 1, 6, 7):
            head.set(1, "back", x, 0, hair_tone(look, x, 0, 1.2, "back"))
            head.set(1, "back", x, 1, hair_tone(look, x, 1, 0.6, "back"))
        if length > 0:
            for x in range(8):
                for y in range(min(length - (x % 2), 12)):
                    body.set(1, "back", x, y, hair_tone(look, x + 16, y, 0.2 - y * 0.12, "back"))
    if kind == "half_up":
        bow = ramp(look.c2)
        for x in (2, 3, 4, 5):
            head.set(1, "back", x, 2, tone(bow, 0 if x in (2, 5) else -1))
            head.set(1, "back", x, 3, tone(bow, -1 if x in (2, 5) else -2))
        for x in range(8):
            for y in range(min(length - (x % 2), 12)):
                body.set(1, "back", x, y, hair_tone(look, x + 16, y, 0.2 - y * 0.12, "back"))
        for x in (0, 7):
            for y in range(min(style["front"], 12)):
                body.set(1, "front", x, y, hair_tone(look, x + 8, y, 0.4 - y * 0.18))


HAIRSTYLES = [
    {"kind": "loose", "length": 11, "front": 7, "frame": 5, "tied": False, "short": False},   # waist length
    {"kind": "wavy", "length": 9, "front": 6, "frame": 5, "tied": False, "short": False},     # long waves
    {"kind": "twintails", "length": 10, "front": 0, "frame": 2, "tied": True, "short": False},
    {"kind": "ponytail", "length": 9, "front": 0, "frame": 2, "tied": True, "short": False},
    {"kind": "loose", "length": 0, "front": 0, "frame": 4, "tied": False, "short": False},     # bob
    {"kind": "loose", "length": 4, "front": 3, "frame": 5, "tied": False, "short": False},    # shoulder length
    {"kind": "buns", "length": 6, "front": 0, "frame": 3, "tied": False, "short": False},     # space buns
    {"kind": "braid", "length": 10, "front": 0, "frame": 3, "tied": True, "short": False},    # side braid
    {"kind": "half_up", "length": 8, "front": 5, "frame": 5, "tied": False, "short": False},  # half-up with bow
    {"kind": "loose", "length": 0, "front": 0, "frame": 2, "tied": False, "short": True},     # pixie
    {"kind": "wavy", "length": 6, "front": 4, "frame": 5, "tied": False, "short": False},     # medium waves
]

BANGS = {
    "blunt": ["########", "########", "########", "#......#"],
    "side": ["########", "########", "#####..#", "##.....#"],
    "side_r": ["########", "########", "#..#####", "#.....##"],
    "center": ["########", "###..###", "##....##", "#......#"],
    "wispy": ["########", "########", "##.#.###", "#......#"],
}


# ----------------------------------------------------------------------------------------- clothes

def fill_part(look, part_name, layer, rows, color_fn, cols=None):
    part = look.parts[part_name]
    for col in (cols if cols is not None else range(part.around)):
        face, x = part.face_of(col)
        for row in rows:
            c = color_fn(part, col, face, x, row)
            if c is not None:
                part.put(layer, col, row, c)


def cloth_fn(look, r, pattern="plain", second=None):
    rng = look.rng

    def fn(part, col, face, x, row):
        lvl = FACE_LIGHT[face] * 0.8 + 0.35 - row / part.h * 0.9 + noise(rng, 0.3)
        if face == "front" and part.w == 8 and x in (0, 7):
            lvl -= 0.45  # rounded sides
        if face == "front" and part.w == 8 and part.name == "body" and row == 4 and 1 <= x <= 6:
            lvl -= 0.3   # soft fold under the chest
        if part.name in ("rarm", "larm") and face == "front":
            lvl += 0.15
        if pattern == "knit":
            lvl += 0.35 if (col + row) % 2 == 0 else -0.1
            if row % 4 == 3:
                lvl -= 0.5
        elif pattern == "stripes" and second is not None and row % 3 == 1:
            return tone(second, lvl)
        elif pattern == "pleats":
            lvl += -0.7 if col % 2 == 0 else 0.25
        elif pattern == "plaid" and second is not None:
            if col % 3 == 0 and row % 3 == 0:
                return tone(second, lvl - 0.6)
            if col % 3 == 0 or row % 3 == 0:
                return tone(mix_ramp(r, second), lvl)
        elif pattern == "denim":
            lvl += -0.35 if (col * 3 + row) % 4 == 0 else 0.0
        return tone(r, lvl)
    return fn


def mix_ramp(a, b):
    return {k: mix(a[k], b[k], 0.5) for k in a}


def paint_top(look, kind, r, pattern, second, sleeve, neckline):
    """Top on the body (rows 0..waist) and sleeves on the arms."""
    body = look.parts["body"]
    fn = cloth_fn(look, r, pattern, second)
    waist = 12 if kind == "long" else (6 if kind == "crop" else 9)
    fill_part(look, "body", 0, range(0, waist), fn)
    # Necklines.
    skin = look.skin
    if neckline == "v":
        for y, xs in ((0, (2, 3, 4, 5)), (1, (3, 4)), (2, (3,) if look.index % 2 else (4,))):
            for x in xs:
                body.set(0, "front", x, y, tone(skin, -0.3 if y else -1))
    elif neckline == "round":
        for x in (2, 3, 4, 5):
            body.set(0, "front", x, 0, tone(skin, -1))
        body.set(0, "front", 3, 1, tone(skin, -0.5)), body.set(0, "front", 4, 1, tone(skin, -0.5))
    elif neckline == "collar":
        for x, y in ((1, 0), (2, 0), (2, 1), (5, 0), (6, 0), (5, 1)):
            body.set(1, "front", x, y, tone(ramp(LACE), 0 if y == 0 else -1))
        body.set(0, "front", 3, 0, tone(skin, -1)), body.set(0, "front", 4, 0, tone(skin, -1))
    elif neckline == "straps":
        for x in range(8):
            for y in (0, 1):
                if x not in (1, 6):
                    body.set(0, "front", x, y, tone(skin, -0.2 if y else -0.8))
                    body.set(0, "back", x, y, tone(skin, -0.5))
        for x in range(2, 6):
            body.set(1, "front", x, 2, tone(r, 0.8 if x % 2 else 0.2))
        for face in ("right", "left"):
            for x in range(4):
                for y in (0, 1):
                    body.set(0, face, x, y, tone(skin, -0.4))
    elif neckline == "off":
        for face in ("front", "back"):
            for x in range(8):
                body.set(0, face, x, 0, tone(skin, -0.6 if face == "front" else -0.8))
                body.set(0, face, x, 1, tone(skin, -0.1 if face == "front" else -0.7))
        for face in ("right", "left"):
            for x in range(4):
                body.set(0, face, x, 0, tone(skin, -0.5)), body.set(0, face, x, 1, tone(skin, -0.4))
        for x in range(8):
            body.set(1, "front", x, 2, tone(r, 1 if x % 2 else 0))
    elif neckline == "turtle":
        for x in range(8):
            body.set(1, "front", x, 0, tone(r, 0.8 if x % 2 else 0.3))
            body.set(1, "back", x, 0, tone(r, 0))
    # Sleeves.
    for arm in ("rarm", "larm"):
        if neckline == "off":
            rows = range(1, max(2, sleeve))
        elif neckline == "straps":
            rows = range(0)
        else:
            rows = range(0, sleeve)
        fill_part(look, arm, 0, rows, fn)
        if sleeve >= 10:
            # Cuff.
            fill_part(look, arm, 0, [sleeve - 1], lambda p, c, f, x, y: tone(r, -1.3 if f != "front" else -0.8))
        elif 0 < sleeve < 10 and neckline != "straps":
            fill_part(look, arm, 1, [sleeve - 1], lambda p, c, f, x, y: tone(r, 0.3 if c % 2 else -0.3))


def paint_skirt(look, r, pattern, second, waist_row, length, flare=True, trim=None):
    body = look.parts["body"]
    fn = cloth_fn(look, r, pattern, second)
    fill_part(look, "body", 0, range(waist_row, 12), fn)
    for leg in ("rleg", "lleg"):
        fill_part(look, leg, 0, range(0, length), fn)
        if flare:
            fill_part(look, leg, 1, range(0, length + 1),
                      lambda p, c, f, x, y: (tone(trim, 0.3 if c % 2 else -0.2) if trim is not None and y == length
                                             else (fn(p, c, f, x, min(y, length - 1)) if y < length or c % 2 == 0 else None)))
    if flare:
        fill_part(look, "body", 1, range(10, 12), lambda p, c, f, x, y: fn(p, c, f, x, y) if y == 11 or c % 2 else None)


def paint_trousers(look, r, pattern, waist_row, length, cuff=True):
    fn = cloth_fn(look, r, pattern)
    fill_part(look, "body", 0, range(waist_row, 12), fn)
    for leg in ("rleg", "lleg"):
        fill_part(look, leg, 0, range(0, length), fn)
        if length < 12 and cuff:
            fill_part(look, leg, 1, [length - 1], lambda p, c, f, x, y: tone(r, 0.6 if c % 2 else 0.1))
    if pattern == "denim":
        body = look.parts["body"]
        for x in (3,):
            body.set(0, "front", x, max(waist_row, 9), tone(r, -1.5))
        body.set(0, "front", 4, max(waist_row, 9), (210, 170, 90, 255))


def paint_legwear(look):
    kind = look.legwear
    skin = look.skin
    dark = ramp((44, 40, 50))
    white = ramp((246, 244, 240))
    for leg in ("rleg", "lleg"):
        part = look.parts[leg]
        for col in range(part.around):
            face, x = part.face_of(col)
            for row in range(12):
                if part.get(0, face, x, row) is not None and part.get(0, face, x, row)[:3] not in [skin[k] for k in skin]:
                    pass
                lvl = FACE_LIGHT[face] * 0.6 + 0.2 - row * 0.05 + noise(look.rng, 0.3)
                c = None
                if kind == "tights":
                    c = tone(dark, lvl)
                elif kind == "sheer":
                    c = mix(tone(skin, lvl), dark[0], 0.45)
                elif kind == "knee_socks" and row >= 6:
                    c = tone(white, lvl - (0.6 if row == 6 else 0)) if row != 6 else tone(ramp(look.c2), 0)
                elif kind == "stockings" and row >= 4:
                    c = tone(dark if look.index % 2 else white, lvl) if row != 4 else tone(dark, -1)
                elif kind == "socks" and row >= 9:
                    c = tone(white, lvl)
                if c is not None:
                    part.put(0, col, row, c)


def paint_shoes(look):
    kind = look.shoes
    base = {"sneakers": (244, 242, 238), "boots": (70, 46, 36), "mary_janes": (40, 30, 34), "flats": look.c2,
            "high_boots": (52, 40, 40), "loafers": (98, 60, 40)}[kind]
    r = ramp(base)
    sole = ramp((236, 232, 226) if kind != "sneakers" else (210, 206, 200))
    top_row = {"sneakers": 10, "boots": 8, "mary_janes": 10, "flats": 11, "high_boots": 5, "loafers": 10}[kind]
    for leg in ("rleg", "lleg"):
        part = look.parts[leg]
        for col in range(part.around):
            face, x = part.face_of(col)
            for row in range(top_row, 12):
                lvl = FACE_LIGHT[face] * 0.6 + (0.6 if row == top_row else 0) + noise(look.rng, 0.3)
                c = tone(r, lvl)
                if row == 11 and kind in ("sneakers", "boots", "high_boots"):
                    c = tone(sole, lvl - 0.3)
                if kind == "mary_janes" and row == 10 and face == "front" and x in (1, 2):
                    c = tone(look.skin, -0.5) if look.legwear == "bare" else None
                if c is not None:
                    part.put(0, col, row, c)
            if kind == "sneakers" and face == "front":
                part.set(0, "front", 1, 10, tone(ramp(look.c3), 0))
            if kind in ("boots", "high_boots") and face == "front" and x == 1:
                part.set(1, "front", 1, top_row, tone(r, 1.4))
        for x in range(4):
            for y in range(4):
                part.set(0, "bottom", x, y, tone(sole if kind != "flats" else r, -1))


def paint_outer(look, kind, r):
    """Open cardigan or jacket on the second layer of body and arms."""
    rng = look.rng
    fn = cloth_fn(look, r, "knit" if kind == "cardigan" else "plain")
    length = 12 if kind == "cardigan" else 10
    body = look.parts["body"]
    for col in range(body.around):
        face, x = body.face_of(col)
        if face == "front" and 2 <= x <= 5:
            continue
        for row in range(length):
            body.put(1, col, row, fn(body, col, face, x, row))
    if kind == "jacket":
        for y in (0, 1):
            body.set(1, "front", 2, y, tone(r, 1.0)), body.set(1, "front", 5, y, tone(r, 1.0))
    for arm in ("rarm", "larm"):
        fill_part(look, arm, 1, range(0, 10), fn)
        fill_part(look, arm, 1, [9], lambda p, c, f, x, y: tone(r, -1.0))


def paint_details(look, outfit):
    body = look.parts["body"]
    rng = look.rng
    if outfit.get("ribbon"):
        rc = ramp(look.c3 if look.c3 != look.c1 else (196, 60, 64))
        body.set(1, "front", 3, 1, tone(rc, 0)), body.set(1, "front", 4, 1, tone(rc, 0))
        body.set(1, "front", 2, 1, tone(rc, -1)), body.set(1, "front", 5, 1, tone(rc, -1))
        body.set(1, "front", 3, 2, tone(rc, -1)), body.set(1, "front", 4, 2, tone(rc, -2))
    if outfit.get("buttons"):
        bc = (250, 246, 236) if sum(look.c1) < 400 else (90, 70, 60)
        for y in (3, 5, 7):
            body.set(0, "front", 3 + (y // 2) % 2, y, (*bc, 255))
    if outfit.get("print"):
        pc = ramp(look.c3)
        heart = [(2, 4), (3, 4), (4, 4), (5, 4), (3, 5), (4, 5), (2, 3), (5, 3)]
        star = [(3, 3), (4, 3), (2, 4), (3, 4), (4, 4), (5, 4), (3, 5), (4, 5)]
        for x, y in (heart if look.index % 2 else star):
            body.set(0, "front", x, y, tone(pc, 0.4 if y == 3 else -0.2))
    if outfit.get("belt"):
        bc = ramp((70, 50, 40))
        y = outfit.get("waist", 8)
        for col in range(body.around):
            body.put(0, col, y, tone(bc, 0 if col % 4 else 0.8))
        body.set(0, "front", 3, y, (214, 180, 96, 255)), body.set(0, "front", 4, y, (214, 180, 96, 255))
    if outfit.get("lace"):
        y = outfit.get("waist", 8) - 1
        lace = ramp(LACE)
        for col in range(body.around):
            body.put(1, col, y, tone(lace, 0.5 if col % 2 else -0.6))
    if outfit.get("hood"):
        hr = ramp(look.c1)
        for x in range(8):
            for y in range(3):
                body.set(1, "back", x, y, tone(hr, 0.2 - y * 0.4 + (0.4 if x in (0, 7) else 0)))
        body.set(1, "front", 2, 1, tone(ramp(LACE), 0)), body.set(1, "front", 2, 2, tone(ramp(LACE), -1))
        body.set(1, "front", 5, 1, tone(ramp(LACE), 0)), body.set(1, "front", 5, 3, tone(ramp(LACE), -1))
        for x in range(2, 6):
            body.set(0, "front", x, 7, tone(hr, -0.8))
    if outfit.get("pinafore"):
        pr = ramp(look.c2)
        for y in range(2, 9):
            for x in range(1, 7):
                if y >= 4 or x in (1, 2, 5, 6):
                    body.set(0, "front", x, y, tone(pr, 0.3 - y * 0.08 + noise(rng, 0.4)))
        for y in range(0, 9):
            body.set(0, "back", 1, y, tone(pr, -0.6)), body.set(0, "back", 6, y, tone(pr, -0.6))
        body.set(0, "front", 1, 3, (236, 220, 170, 255)), body.set(0, "front", 6, 3, (236, 220, 170, 255))


# Outfits: what goes on, in order. Colours: c1 = main, c2 = second, c3 = accent.
OUTFITS = [
    {"name": "sweater_skirt", "top": ("normal", "knit", 11, "round"), "skirt": ("pleats", 8, 4), "waist": 8},
    {"name": "sundress", "dress": True, "top": ("normal", "plain", 0, "straps"), "skirt": ("plain", 7, 6),
     "waist": 7, "lace": True},
    {"name": "hoodie_jeans", "top": ("normal", "plain", 11, "round"), "trousers": ("denim", 9, 12), "hood": True,
     "print": True, "waist": 9},
    {"name": "school", "top": ("normal", "plain", 11, "collar"), "skirt": ("plaid", 8, 4), "ribbon": True,
     "waist": 8, "white_top": True},
    {"name": "crop_jeans", "top": ("crop", "plain", 4, "round"), "trousers": ("denim", 6, 12), "waist": 6,
     "belt": True},
    {"name": "cardigan_long_skirt", "top": ("normal", "plain", 4, "v"), "skirt": ("plain", 8, 10),
     "outer": "cardigan", "waist": 8},
    {"name": "stripes_pinafore", "top": ("normal", "stripes", 11, "round"), "skirt": ("plain", 8, 5),
     "pinafore": True, "waist": 8},
    {"name": "gothic_dress", "dress": True, "dark": True, "top": ("normal", "plain", 11, "v"),
     "skirt": ("pleats", 8, 8), "waist": 8, "lace": True, "ribbon": True},
    {"name": "offshoulder_skirt", "top": ("normal", "plain", 5, "off"), "skirt": ("plain", 8, 4), "waist": 8},
    {"name": "turtleneck_trousers", "top": ("normal", "knit", 11, "turtle"), "trousers": ("plain", 9, 11),
     "waist": 9, "belt": True},
    {"name": "tank_shorts", "top": ("normal", "plain", 0, "straps"), "trousers": ("denim", 8, 3), "waist": 8},
    {"name": "jacket_dress", "dress": True, "top": ("normal", "plain", 4, "round"), "skirt": ("plain", 8, 5),
     "outer": "jacket", "waist": 8},
    {"name": "blouse_skirt", "top": ("normal", "plain", 11, "collar"), "skirt": ("plain", 8, 6), "buttons": True,
     "waist": 8, "white_top": True, "belt": True},
    {"name": "tee_skirt", "top": ("normal", "plain", 4, "round"), "skirt": ("pleats", 8, 3), "print": True,
     "waist": 8},
]


def paint_outfit(look):
    o = look.outfit
    rng = look.rng
    c1, c2, c3 = look.c1, look.c2, look.c3
    if o.get("dark"):
        c1 = rng.choice([(40, 36, 44), (70, 30, 44), (34, 34, 52)])
    if o.get("white_top"):
        top_color = rng.choice([(250, 248, 244), (244, 240, 232), (236, 236, 244), (250, 226, 232), (226, 236, 250)])
    else:
        top_color = c1
    kind, pattern, sleeve, neck = o["top"]
    second = ramp(c3) if pattern == "stripes" else None
    paint_skin_only = False
    # Legwear first (skirts and trousers go over it).
    paint_legwear(look)
    paint_top(look, kind, ramp(top_color), pattern, second, sleeve, neck)
    waist = o.get("waist", 8)
    if "skirt" in o:
        sp, wrow, length = o["skirt"]
        skirt_color = c1 if o.get("dress") else c2
        if o.get("pinafore"):
            skirt_color = c2
        plaid_second = ramp(c3 if c3 != skirt_color else (40, 36, 44))
        trim = LACE if o.get("lace") else None
        paint_skirt(look, ramp(skirt_color), sp, plaid_second, wrow, length,
                    trim=ramp(trim) if trim else None)
    if "trousers" in o:
        tp, wrow, length = o["trousers"]
        color = rng.choice(DENIM) if tp == "denim" else c2
        paint_trousers(look, ramp(color), tp, wrow, length)
    if "outer" in o:
        paint_outer(look, o["outer"], ramp(c3 if o["outer"] == "cardigan" else rng.choice(DENIM + [(60, 44, 40)])))
    paint_details(look, dict(o, waist=waist))
    if "trousers" not in o or o["trousers"][2] < 10:
        paint_shoes(look)
    else:
        paint_shoes(look)


# ----------------------------------------------------------------------------------------- accessories

def acc_none(look):
    pass


def acc_bow(look):
    head = look.parts["head"]
    r = ramp(look.c3 if look.c3 not in ((40, 36, 44),) else (196, 60, 64))
    for x, y, l in ((5, 0, 0), (6, 0, 1), (7, 0, 0), (5, 1, -1), (7, 1, -1), (6, 1, -2)):
        head.set(1, "front", x, y, tone(r, l))
    for x, y in ((0, 0), (1, 0), (0, 1)):
        head.set(1, "left", x, y, tone(r, -1))


def acc_big_bow(look):
    head = look.parts["head"]
    r = ramp(look.c3)
    for x in range(1, 7):
        for y in (0, 1, 2):
            if not (x in (3, 4) and y != 1):
                head.set(1, "back", x, y, tone(r, 0.4 - y * 0.5 - (0.6 if x in (3, 4) else 0)))
    for x in range(2, 6):
        head.set(1, "top", x, 7, tone(r, 0.5))


def acc_flower_crown(look):
    head = look.parts["head"]
    rng = look.rng
    petals = [ramp((244, 196, 210)), ramp((250, 240, 200)), ramp((214, 170, 230)), ramp((250, 250, 246))]
    leaf = ramp((120, 160, 100))
    for col in range(head.around):
        face, x = head.face_of(col)
        if face in ("front", "right", "left", "back"):
            if (col + look.index) % 3 == 0:
                head.put(1, col, 0, tone(rng.choice(petals), 0.5))
            elif (col + look.index) % 3 == 1:
                head.put(1, col, 0, tone(leaf, 0))
            if col % 4 == 1:
                head.put(1, col, 1, tone(leaf, -1))


def acc_clips(look):
    head = look.parts["head"]
    c = ramp(look.c3)
    head.set(1, "front", 6, 1, tone(c, 0.5)), head.set(1, "front", 6, 2, tone(c, -0.5))
    head.set(1, "front", 7, 1, tone(c, 0))


def acc_headband(look):
    head = look.parts["head"]
    r = ramp(look.c2)
    for x in range(8):
        head.set(1, "top", x, 2, tone(r, 0.5 if x % 3 else 1.2))
    for x in range(8):
        head.set(1, "right", x, 0 if x < 4 else 1, tone(r, -0.2)) if x in (5, 6, 7) else None
        head.set(1, "left", x, 0 if x > 3 else 1, tone(r, -0.2)) if x in (0, 1, 2) else None


def acc_cat_ears(look):
    head = look.parts["head"]
    outer = look.hair
    inner = ramp((236, 170, 180))
    for x0 in (0, 6):
        head.set(1, "front", x0, 0, tone(outer, 0.6)), head.set(1, "front", x0 + 1, 0, tone(outer, 0.6))
        head.set(1, "front", x0 + (1 if x0 == 0 else 0), 1, tone(inner, 0))
        for x in (x0, x0 + 1):
            for y in (0, 1):
                head.set(1, "top", x, y + 1, tone(outer, 0.8 - y * 0.4))
    for x in (0, 1, 6, 7):
        head.set(1, "back", x, 0, tone(outer, 0.2))


def acc_beret(look):
    head = look.parts["head"]
    r = ramp(look.c2)
    for x in range(8):
        for y in range(8):
            if x + y > 2 and x + y < 13:
                head.set(1, "top", x, y, tone(r, 0.4 + noise(look.rng, 0.4)))
    for col in range(head.around):
        head.put(1, col, 0, tone(r, -0.2 + FACE_LIGHT[head.face_of(col)[0]]))
    head.set(1, "top", 4, 3, tone(r, -1.5))


def acc_glasses(look):
    head = look.parts["head"]
    frame = (60, 46, 50, 255)
    for x in (0, 3, 4, 7):
        head.set(1, "front", x, 4, frame)
    for x in (1, 2, 5, 6):
        head.set(1, "front", x, 3, frame)
    head.set(1, "right", 7, 4, frame), head.set(1, "left", 0, 4, frame)


def acc_choker(look):
    body = look.parts["body"]
    for col in range(body.around):
        body.put(1, col, 0, (44, 36, 44, 255) if col % 5 else (190, 180, 200, 255))
    body.set(1, "front", 4, 1, (220, 200, 120, 255))


def acc_necklace(look):
    body = look.parts["body"]
    for x, y in ((2, 0), (3, 1), (4, 1), (5, 0)):
        body.set(1, "front", x, y, (232, 210, 140, 255))
    body.set(1, "front", 4, 2, (196, 90, 110, 255))


def acc_earrings(look):
    head = look.parts["head"]
    head.set(1, "right", 5, 6, (236, 210, 120, 255)), head.set(1, "left", 2, 6, (236, 210, 120, 255))


ACCESSORIES = [acc_none, acc_bow, acc_big_bow, acc_flower_crown, acc_clips, acc_headband, acc_cat_ears, acc_beret,
               acc_glasses, acc_choker, acc_necklace, acc_earrings, acc_bow, acc_clips, acc_flower_crown]


# ----------------------------------------------------------------------------------------- build

def build(index):
    look = Look(index)
    paint_skin(look)
    paint_face(look)
    paint_outfit(look)
    hair_head(look)
    hair_body(look)
    look.accessory(look)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for part in look.parts.values():
        part.blit(img)
    return img


def generate():
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.png"):
        old.unlink()
    for i in range(COUNT):
        build(i).save(OUT / f"{i}.png")
    print(f"wrote {COUNT} looks to", OUT.relative_to(ROOT))


def preview():
    sys.path.insert(0, str(Path(__file__).parent))
    from PIL import Image as I
    views = []
    for i in range(COUNT):
        img = I.open(OUT / f"{i}.png").convert("RGBA")
        views.append(view(img, False)), views.append(view(img, True))
    cols = 16
    w, h = views[0].size
    rows = (len(views) + cols - 1) // cols
    sheet = I.new("RGBA", (cols * (w + 2), rows * (h + 2)), (150, 160, 170, 255))
    for n, v in enumerate(views):
        sheet.alpha_composite(v, ((n % cols) * (w + 2) + (2 if n % 2 == 0 else 0), (n // cols) * (h + 2)))
    path = ROOT / "build/young_women_preview.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet.resize((sheet.width * 4, sheet.height * 4), I.NEAREST).save(path)
    print("wrote", path.relative_to(ROOT))


def view(img, back):
    """Flat front or back projection (base + overlay) of a slim skin, 16x34 pixels."""
    out = Image.new("RGBA", (16, 34), (0, 0, 0, 0))

    def face_img(name, layer, face):
        u, v, w, h, d = BOXES[name][layer]
        origin = {"front": (u + d, v + d), "back": (u + 2 * d + w, v + d)}[face]
        return img.crop((origin[0], origin[1], origin[0] + w, origin[1] + h))

    def paste(name, x, y):
        face = "back" if back else "front"
        for layer in (0, 1):
            out.alpha_composite(face_img(name, layer, face), (x, y))

    order = (("larm", "body", "rarm", "lleg", "rleg") if back else ("rarm", "body", "larm", "rleg", "lleg"))
    paste(order[0], 1, 9), paste("body", 4, 9), paste(order[2], 12, 9)
    paste(order[3], 4, 21), paste(order[4], 8, 21), paste("head", 4, 1)
    return out


if __name__ == "__main__":
    generate()
    if "--preview" in sys.argv:
        preview()
