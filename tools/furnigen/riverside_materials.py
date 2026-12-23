"""Riverside material studies. Draw each sprite directly on the final texel grid.

render() returns seven independent 32px base images usable by any furniture generator.
Use local faces for profile-dependent details such as lenses, rolled fabric and latches.
"""
from PIL import Image, ImageDraw

# Ordered ramps: contact shadow, recess, shade, main colour, light, glint.
RAMPS = {
    "steel":    "3e5057 62767a 85999a a9b9b6 d0d9ce f3eed9",
    "ash":      "835438 a56b47 bc8051 cf975f e3b478 f5cf90",
    "resin":    "1d2831 293943 32444c 3c5056 54696b 80918b",
    "canvas":   "735543 a07755 bf996d d6b583 e6ca96 f7e2b9",
    "glass":    "192c3b 203e50 2c576e 397389 67a3ac b8dfd3",
    "rubber":   "171f27 222c35 2b3540 343f49 44505a 606d72",
    "concrete": "616969 7c8683 929d97 a0a9a2 afb6ac c8cabe",
}
NAMES = {k: ("floor_tile_concrete" if k == "concrete" else "lc_mat_" + k) for k in RAMPS}


def rgb(value):
    return tuple(bytes.fromhex(value))


def palette(name):
    return tuple(map(rgb, RAMPS[name].split()))


def render(name):
    c = palette(name)
    im = Image.new("RGB", (32, 32), c[3])
    d = ImageDraw.Draw(im)

    def bar(x, y, w, h, shade):
        d.rectangle((x, y, x + w - 1, y + h - 1), c[shade])

    if name == "steel":
        # Broken, long highlights along the grain of rolled stainless sheet.
        for y, shade in enumerate((4, 5, 4, 3, 3, 2, 2, 3, 3, 3, 4, 4, 3, 2, 2, 1) * 2):
            bar(0, y, 32, 1, shade)
        for i in (0, 16):
            bar(6, i + 1, 6, 1, 4)
            bar(15, i + 2, 11, 1, 5)
            bar(10, i + 7, 9, 1, 2)
            bar(0, i + 10, 4, 1, 3)
            bar(23, i + 11, 8, 1, 3)
            bar(8, i + 15, 15, 1, 2)
    elif name == "ash":
        # Continuous bands with spindles and two knots, no random noise.
        for y, shade in ((0, 4), (7, 2), (16, 4), (24, 2)):
            bar(0, y, 32, 1, shade)
        for x, y, w, k in [
            (0, 3, 9, 2), (9, 2, 7, 2), (21, 4, 11, 4), (1, 5, 13, 4),
            (20, 6, 8, 2), (0, 9, 11, 4), (14, 8, 18, 3), (0, 13, 8, 2),
            (8, 12, 4, 2), (23, 12, 9, 2), (2, 14, 11, 4), (17, 15, 9, 2),
            (11, 19, 13, 4), (24, 18, 8, 4), (1, 21, 9, 2), (10, 22, 8, 2),
            (18, 21, 12, 2), (0, 25, 16, 4), (18, 26, 13, 4), (0, 28, 12, 2),
            (15, 30, 8, 2), (25, 29, 7, 2), (1, 31, 4, 4)
        ]:
            bar(x, y, w, 1, k)
        for x, y in ((17, 11), (7, 18)):
            bar(x - 3, y - 1, 7, 1, 2)
            bar(x - 1, y, 3, 1, 1)
            bar(x - 4, y, 2, 1, 2)
            bar(x + 2, y, 2, 1, 2)
            bar(x - 2, y + 1, 5, 1, 4)
    elif name == "resin":
        for y, h, k in ((0, 1, 4), (1, 5, 3), (18, 14, 2), (30, 2, 1)):
            bar(0, y, 32, h, k)
        for x, y in ((4, 7), (15, 13), (28, 5), (9, 22), (26, 26), (24, 17), (1, 27)):
            bar(x, y, 2, 1, 3 if y >= 18 else 2)
    elif name == "canvas":
        for y in range(32):
            for x in range(32):
                step = x if y % 8 < 4 else -x
                k = (step + y) % 4
                if k == 0:
                    d.point((x, y), c[2])
                elif k == 1 and x % 2:
                    d.point((x, y), c[4])
        for x in (2, 29):
            bar(x, 0, 1, 32, 1)
            for y in range(0, 32, 4):
                bar(x, y, 1, 2, 5)
    elif name == "glass":
        # Opaque tinted visor. No translucent render pass or sorting artefacts.
        for y in range(32):
            for x in range(32):
                light = x + y // 2
                k = 1 if y < 5 else 2 if y < 14 else 3 if y < 24 else 2
                if 9 <= light < 14 or 16 <= light < 18 or 34 <= light < 37:
                    k = min(4, k + 1)
                if 11 <= light <= 13 and 6 <= y < 14:
                    k = 5
                d.point((x, y), c[k])
        bar(20, 6, 9, 2, 4)
        bar(23, 8, 6, 1, 3)
        bar(0, 28, 32, 2, 1)
    elif name == "rubber":
        for y in range(0, 32, 4):
            bar(0, y, 32, 1, 1)
            bar(0, y + 1, 32, 1, 4)
            bar(0, y + 3, 32, 1, 2)
        for x in (0, 7, 16, 25, 31):
            bar(x, 0, 1, 32, 2)
    elif name == "concrete":
        # A cast edge, four flush anchors and grouped chips of exposed aggregate.
        for x, y, w, h in ((1, 6, 8, 4), (6, 9, 7, 3), (18, 2, 4, 4), (22, 21, 5, 7),
                            (26, 24, 6, 3), (5, 24, 6, 5), (10, 22, 6, 3), (28, 11, 4, 3)):
            bar(x, y, w, h, 2)
        for x, y, n in ((5, 7, 2), (9, 8, 1), (12, 16, 3), (4, 19, 1), (13, 23, 1),
                        (20, 6, 2), (17, 9, 1), (23, 24, 2), (20, 26, 2), (26, 12, 2),
                        (24, 17, 1), (15, 4, 1), (7, 28, 1), (9, 14, 2), (16, 29, 1)):
            bar(x, y, n, 1, 1 if n < 3 else 2)
            bar(x + 1, y + 1, n, 1, 4)
        for x in (2, 28):
            for y in (2, 28):
                bar(x, y, 2, 2, 4)
                bar(x, y, 2, 1, 1)
        bar(0, 0, 32, 1, 5)
        bar(0, 0, 1, 32, 4)
        bar(31, 0, 1, 32, 0)
        bar(0, 31, 32, 1, 0)
    return im


def register(g):
    for key, stem in NAMES.items():
        g.DEFAULT_TEX[stem] = g.NS + stem
        render(key).save(g.TEX_DIR / (stem + ".png"))
