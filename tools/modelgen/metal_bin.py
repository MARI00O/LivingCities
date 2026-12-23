"""Galvanized litter bins. Preserve the original R4 pixels, material seeds and silhouettes.

Run from the project root using python tools/modelgen/metal_bin.py with Pillow.
"""
import json
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/livingcities"


def hexrgba(h):
    h = h.lstrip("#")
    if len(h) == 6:
        h += "ff"
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4, 6))


def canvas(size, color):
    return Image.new("RGBA", (size, size), hexrgba(color))


def shade(rgba, k):
    return tuple(max(0, min(255, int(v * k))) for v in rgba[:3]) + (rgba[3],)


def make_brushed(size, base, seed, stripe=0.06):
    """Brushed aluminium / galvanized steel: horizontal streaks."""
    rng = random.Random(seed)
    img = canvas(size, base)
    b = hexrgba(base)
    for y in range(size):
        k = 1.0 + rng.uniform(-stripe, stripe)
        for x in range(size):
            img.putpixel((x, y), shade(b, k + rng.uniform(-0.02, 0.02)))
    return img


def make_trash_bin_side():
    """Galvanized steel can: vertical corrugation, rolled bands, rust streaks near the bottom."""
    rng = random.Random(77)
    img = Image.new("RGBA", (32, 32))
    base = hexrgba("#9ea6ab")
    rib = [1.18, 1.08, 0.98, 0.88, 0.80, 0.90, 1.02, 1.12]
    for y in range(32):
        for x in range(32):
            k = rib[x % 8] + rng.uniform(-0.04, 0.04)
            img.putpixel((x, y), shade(base, k))
    # rolled bands (top rim area, middle hoop, bottom)
    for y0, y1 in ((0, 2), (13, 14), (29, 31)):
        for y in range(y0, y1 + 1):
            for x in range(32):
                k = 1.25 if y == y0 else (0.7 if y == y1 else 1.05)
                img.putpixel((x, y), shade(base, k + rng.uniform(-0.03, 0.03)))
    # rust: blotches growing from the bottom, a few streaks running down from the hoop
    rust = [hexrgba(c) for c in ("#7a4a26", "#94592b", "#5e3a20", "#a86a35")]
    for _ in range(70):
        x = rng.randrange(32)
        y = 31 - int(abs(rng.gauss(0, 5)))
        if 0 <= y < 32:
            img.putpixel((x, y), rust[rng.randrange(4)])
    for _ in range(5):
        x = rng.randrange(32)
        for y in range(15, 15 + rng.randint(3, 9)):
            if rng.random() < 0.8:
                img.putpixel((x, y), rust[rng.randrange(4)])
    # dents (darker smudges)
    for _ in range(3):
        cx, cy = rng.randrange(3, 29), rng.randrange(4, 26)
        for dy in range(-1, 2):
            for dx in range(-2, 3):
                p = img.getpixel((cx + dx, cy + dy))
                img.putpixel((cx + dx, cy + dy), shade(p, 0.85))
    return img


def make_trash_bin_garbage():
    """Overflowing garbage: black bags, newspaper, cardboard, a green bottle, peels."""
    rng = random.Random(1234)
    img = Image.new("RGBA", (32, 32))
    bag = hexrgba("#24272b")
    for y in range(32):
        for x in range(32):
            img.putpixel((x, y), shade(bag, 1.0 + rng.uniform(-0.25, 0.35)))
    pieces = [("#d9d4c4", 7, 5), ("#e8e3d3", 5, 4), ("#a8794a", 6, 5), ("#8a6239", 5, 3),
              ("#2f7d3a", 2, 6), ("#d8661f", 3, 2), ("#c9302c", 4, 3), ("#3f6fb0", 3, 3),
              ("#efe6b0", 4, 2), ("#a8794a", 4, 6)]
    for color, w, h in pieces * 2:
        x, y = rng.randrange(0, 32 - w), rng.randrange(0, 32 - h)
        c = hexrgba(color)
        for yy in range(h):
            for xx in range(w):
                img.putpixel((x + xx, y + yy), shade(c, 1.0 + rng.uniform(-0.12, 0.08)))
        if color.startswith("#d9") or color.startswith("#e8"):  # newspaper print lines
            for yy in range(1, h, 2):
                for xx in range(1, w - 1):
                    if rng.random() < 0.7:
                        img.putpixel((x + xx, y + yy), hexrgba("#7c7a74"))
    return img


def make_trash_bin_inner():
    """Inside of the can: dark, dull steel with grime and a few stains."""
    rng = random.Random(4242)
    img = Image.new("RGBA", (16, 16))
    base = hexrgba("#4b5155")
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade(base, 0.92 + rng.uniform(-0.08, 0.08) + (0.04 if x % 4 == 0 else 0.0)))
    grime = [hexrgba(c) for c in ("#3a3424", "#2f2b22", "#4a3b26")]
    for _ in range(26):
        img.putpixel((rng.randrange(16), rng.randrange(16)), grime[rng.randrange(3)])
    return img


def box(lo, hi, slot, *, manual=False, hidden=(), **overrides):
    """Expand vanilla's implicit UVs, retaining the R4 full-bin and handle UV convention."""
    x, y, z = lo
    X, Y, Z = hi
    top = max(0, 16 - Y)
    side = [x, top, X, top + Y - y]
    end = [z, top, Z, top + Y - y]
    uv = {
        "north": side if manual else [16 - X, 16 - Y, 16 - x, 16 - y],
        "south": side,
        "west": end,
        "east": end if manual else [16 - Z, 16 - Y, 16 - z, 16 - y],
        "up": [x, z, X, Z],
        "down": [x, z, X, Z] if manual else [x, 16 - Z, X, 16 - z],
    }
    faces = {k: {"texture": "#" + overrides.get(k, slot), "uv": crop}
             for k, crop in uv.items() if k not in hidden}
    if y == 0:
        faces["down"]["cullface"] = "down"
    return {"from": list(lo), "to": list(hi), "faces": faces}


def ring(low, high, inner):
    outer, opposite = 2.5, 13.5
    far = 16 - inner
    return [
        box((outer, low, outer), (opposite, high, inner), "metal"),
        box((outer, low, far), (opposite, high, opposite), "metal"),
        box((outer, low, inner), (inner, high, far), "metal", hidden=("north", "south")),
        box((far, low, inner), (opposite, high, far), "metal", hidden=("north", "south")),
    ]


def body(filled):
    parts = [box((2.5, 0, 2.5), (13.5, 1, 13.5), "metal", up="metal" if filled else "inner")]
    if filled:
        # Split the solid cylinder at the hoop rather than embedding three slabs in it.
        for bottom, top in ((1, 6), (7, 12)):
            parts.append(box((3, bottom, 3), (13, top, 13), "side", hidden=("up", "down")))
        parts.extend([box((2.5, 6, 2.5), (13.5, 7, 13.5), "metal"),
                      box((2.5, 12, 2.5), (13.5, 13.5, 13.5), "metal")])
    else:
        # The four corrugated walls meet the floor and rolled rim edge to edge.
        parts.extend([
            box((3, 1, 3), (13, 12, 4), "side", south="inner", hidden=("up", "down")),
            box((3, 1, 12), (13, 12, 13), "side", north="inner", hidden=("up", "down")),
            box((3, 1, 4), (4, 12, 12), "side", east="inner", hidden=("north", "south", "up", "down")),
            box((12, 1, 4), (13, 12, 12), "side", west="inner", hidden=("north", "south", "up", "down")),
        ])
        parts.extend(ring(6, 7, 3))
        parts.extend(ring(12, 13.5, 4))
    # Keep the original grips and bridge the half-pixel gaps between the lugs and the wall.
    for x, start, stop, inside in ((1.5, 1.5, 3, "east"), (13.5, 13, 14.5, "west")):
        parts.append(box((x, 10, 6), (x+1, 11, 10), "metal", manual=True))
        for z in (6, 9):
            parts.append(box((start, 9, z), (stop, 10, z+1), "metal", manual=True, hidden=(inside,)))
    return parts


def contents(fill):
    if fill == "empty":
        return [box((6, 1, 7), (8, 2, 9), "garbage", hidden=("down",))]
    if fill == "half":
        return [
            box((4, 1, 4), (12, 8, 12), "garbage", hidden=("north", "south", "east", "west", "down")),
            box((4.5, 8, 4.5), (9, 11, 9), "garbage", hidden=("down",)),
            box((8, 8, 9), (11.5, 10, 11.5), "garbage", hidden=("down",)),
            box((9, 8, 7.5), (11.5, 10, 9), "garbage", hidden=("down", "south", "west")),
            box((5, 8, 9), (7.5, 9, 11), "garbage", hidden=("down", "north")),
        ]
    # The smaller bag wraps around the taller one, without overlapping it.
    return [
        box((3.5, 13.5, 3.5), (12.5, 14.5, 12.5), "garbage", manual=True, hidden=("down",)),
        box((4, 14.5, 4.5), (9.5, 16, 10), "garbage", manual=True, hidden=("down",)),
        box((8.5, 14.5, 10), (12, 15.5, 12), "garbage", manual=True, hidden=("down",)),
        box((9.5, 14.5, 8), (12, 15.5, 10), "garbage", manual=True, hidden=("down", "south", "west")),
        box((5, 14.5, 10), (8, 15, 12.5), "garbage", manual=True, hidden=("down", "north")),
        box((10, 14.5, 4), (12, 16.5, 6), "garbage", manual=True, hidden=("down",)),
    ]


def main():
    sheets = {
        "side": make_trash_bin_side(),
        "metal": make_brushed(16, "#b3bbc0", 42, .1),
        "garbage": make_trash_bin_garbage(),
        "inner": make_trash_bin_inner(),
    }
    for key, image in sheets.items():
        image.save(ROOT / f"textures/block/metal_bin_{key}.png")
    for fill in ("empty", "half", "full"):
        textures = {key: "livingcities:block/metal_bin_" + key
                    for key in sheets if key != "inner" or fill != "full"}
        textures["particle"] = textures["side"]
        model = {"parent": "block/block", "textures": textures,
                 "elements": body(fill == "full") + contents(fill)}
        name = "metal_bin" if fill == "full" else "metal_bin_" + fill
        (ROOT / f"models/block/{name}.json").write_bytes((json.dumps(model, indent=2) + "\n").encode())


if __name__ == "__main__":
    main()
