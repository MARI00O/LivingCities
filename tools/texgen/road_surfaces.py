"""Tileable 16-pixel street materials. The north side of a curb borders the carriageway."""
from pathlib import Path
from random import Random
from PIL import Image


def ramp(colors):
    return [tuple(bytes.fromhex(c)) + (255,) for c in colors.split()]


TARMAC = ramp("30353d 363b43 3c4149 41464e 464b53 4d535a 575c61")
PAVERS = ramp("767979 8e8f8a 999b96 a6a7a1 afb0aa b9b9b1 c3c3b9 d0cec2")
STONE = ramp("616567 858b8a 969c9a a6aba7 b5b8b2 c3c6be d2d2c8 dfddd0")
WHITE = ramp("838786 b6b8b3 cdcfc7 e1e1d5 eeede0 f8f5e8")
GOLD = ramp("907037 b99037 d39f3d ebb144 fbc353 ffd274")


def asphalt(seed, patched=False):
    rnd = Random(seed)
    pic = Image.new("RGBA", (16, 16))
    # Small irregular clusters of aggregate. No bevel or shadow on the tile boundary.
    for y in range(16):
        for x in range(16):
            pic.putpixel((x, y), TARMAC[rnd.choice((2, 2, 3, 3, 3, 3, 4))])
    for _ in range(31):
        x, y = rnd.randrange(16), rnd.randrange(16)
        n = rnd.choice((1, 2, 2, 4, 4, 5))
        for dx, dy in rnd.choice((((0, 0),), ((0, 0), (1, 0)), ((0, 0), (0, 1), (1, 1)))):
            pic.putpixel(((x+dx) % 16, (y+dy) % 16), TARMAC[n])
    for _ in range(8):
        pic.putpixel((rnd.randrange(16), rnd.randrange(16)), TARMAC[rnd.choice((0, 1, 5, 6))])
    if patched:
        # A rare shallow, sealed fissure that ends inside the tile.
        for x, y in ((2, 11), (3, 10), (4, 10), (5, 9), (6, 9), (7, 9), (7, 8),
                     (8, 7), (9, 7), (10, 7), (11, 6), (11, 5), (12, 4), (13, 4),
                     (7, 10), (8, 11), (8, 12)):
            pic.putpixel((x, y), TARMAC[0])
    return pic


def stripe(pic, start, stop, palette, seed):
    rnd = Random(seed)
    for y in range(16):
        for x in range(start, stop):
            i = rnd.choice((3, 3, 4, 4, 4, 4, 5))
            if x == stop-1:
                i -= 1
            if 0 < y < 15 and rnd.randrange(17) == 0:
                i = 1 if x in (start, stop-1) else 2
            pic.putpixel((x, y), palette[i])
    return pic


def sidewalk(seed):
    # Stretcher bond. Tiles meeting across an X seam share the same outer paver shade.
    pic = Image.new("RGBA", (16, 16))
    rnd = Random(seed)
    for row in range(2):
        for brick in range(2):
            tone = 4 if row and brick else rnd.choice((3, 4, 4, 5))
            for v in range(8):
                for u in range(8):
                    x = (u + brick*8 + row*4) % 16
                    y = row*8 + v
                    shade = tone + rnd.choice((0, 0, 0, 0, 0, -1, 1))
                    if u == 0 or v == 0:
                        shade = rnd.choice((0, 1, 1))
                    elif u == 1 or v == 1:
                        shade = tone + rnd.choice((1, 2))
                    elif v == 7 or u == 7:
                        shade = tone - 1
                    elif rnd.randrange(32) == 0:
                        shade = tone - 2
                    pic.putpixel((x, y), PAVERS[shade])
    return pic


def curb(drain=False):
    pic = sidewalk(825)
    rnd = Random(839)
    # A two-step concrete edge and a recessed channel. The rear course repeats the sidewalk.
    for y, base in enumerate((2, 6, 5, 5, 4, 3, 1, 2)):
        for x in range(16):
            shade = base + rnd.choice((-1, 0, 0, 0, 0, 0, 1))
            if x == 0 and y < 6:
                shade = 2 if y != 5 else 1
            pic.putpixel((x, y), STONE[shade])
    if drain:
        steel = ramp("19262e 344149 49585d 687477 95a09f")
        for y in range(6):
            for x in range(12):
                if y in (0, 5) or x in (0, 11):
                    shade = 1
                elif y == 1:
                    shade = 4 if x in (1, 10) else 3
                else:
                    shade = 0 if x % 2 else 2
                pic.putpixel((x+2, y+1), steel[shade])
    return pic


def curb_side():
    rnd = Random(841)
    pic = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            tone = 5 if y < 2 else 3 if y < 13 else 2
            if x == 0:
                tone = 1
            if y == 15:
                tone = 1
            pic.putpixel((x, y), STONE[tone + rnd.choice((-1, 0, 0, 0, 1))])
    return pic


def textures():
    crossing = asphalt(682)
    for x in (1, 9):
        stripe(crossing, x, x+5, WHITE, 810+x)
    return {
        "asphalt": asphalt(681), "asphalt_grain": asphalt(687),
        "asphalt_repair": asphalt(690, patched=True),
        "road_line_white": stripe(asphalt(684), 6, 10, WHITE, 844),
        "road_line_yellow": stripe(asphalt(685), 6, 10, GOLD, 842),
        "crosswalk": crossing, "sidewalk": sidewalk(822), "sidewalk_alt": sidewalk(823),
        "sidewalk_light": sidewalk(824), "curb_top": curb(), "curb_drain": curb(True),
        "curb_side": curb_side(),
    }


if __name__ == "__main__":
    folder = Path(__file__).resolve().parents[2] / "src/main/resources/assets/livingcities/textures/block"
    folder.mkdir(parents=True, exist_ok=True)
    for name, image in textures().items():
        image.save(folder / (name + ".png"))
