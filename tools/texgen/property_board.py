"""Property agency wall display. Draw and lay out parts on one 64-pixel grid."""
import json
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/livingcities"
# Pixel rectangles use exclusive right and bottom edges. Depth is measured from the front.
CARDS = ((7, 24, 30, 56), (34, 25, 57, 57))
KEY = ((18, 8, 21, 16), (21, 6, 28, 9), (21, 15, 28, 18),
       (28, 8, 31, 16), (31, 10, 47, 13), (39, 13, 42, 16), (44, 13, 47, 17))
PINS = ((17, 23, 20, 26), (44, 24, 47, 27))


def textures():
    rng = Random(344)
    face = Image.new("RGBA", (64, 64))
    side = Image.new("RGBA", (16, 16))
    pen = ImageDraw.Draw(face)

    def box(x, y, w, h, color):
        pen.rectangle((x, y, x + w - 1, y + h - 1), fill="#" + color)

    def grain(image, area, color, spread):
        rgb = bytes.fromhex(color)
        l, t, r, b = area
        for y in range(t, b):
            for x in range(l, r):
                k = rng.randint(-spread, spread)
                image.putpixel((x, y), tuple(max(0, min(255, v + k)) for v in rgb) + (255,))

    grain(side, (0, 0, 16, 16), "324454", 4)
    for y, color in [(0, "657989"), (1, "506374"), (3, "293946"), (4, "1c2934"), (15, "25343f")]:
        grain(side, (0, y, 16, y + 1), color, 3)
    # Recessed cork, enamel nameplate and brushed dark steel.
    grain(face, (0, 0, 64, 64), "ab6a43", 14)
    for _ in range(240):
        box(rng.randrange(4, 59), rng.randrange(22, 60), rng.choice([1, 1, 2]), 1,
            rng.choice(["c88a5a", "945735", "965734", "b67a46"]))
    grain(face, (4, 4, 60, 21), "106366", 3)
    box(4, 4, 56, 1, "104453")
    box(4, 5, 56, 1, "207776")
    box(4, 19, 56, 1, "15464b")
    box(4, 20, 56, 1, "e3a343")
    box(4, 21, 56, 1, "643c32")
    for x in (7, 50):
        box(x, 11, 7, 1, "ffdb86")
        box(x, 12, 7, 1, "ce8435")
        box(x + 2, 9, 3, 1, "38918b")
        box(x + 2, 14, 3, 1, "38918b")
    for i, c in enumerate(["22313d", "8595a3", "526779", "243847"]):
        box(i, i, 64-2*i, 1, c)
        box(i, i, 1, 64-2*i, c)
        box(i, 63-i, 64-2*i, 1, ["17232e", "405269", "5a6e80", "9fb0b8"][i])
        box(63-i, i, 1, 64-2*i, ["17232e", "394958", "4c6071", "8193a1"][i])
    for x in (1, 60):
        for y in (1, 60):
            box(x, y, 3, 3, "182b35")
            box(x, y, 2, 2, "c1d0d5")
            box(x, y+1, 1, 1, "5e727c")
    # Raised key with connected highlights and an open bow.
    pixels = {(x, y) for l, t, r, b in KEY for x in range(l, r) for y in range(t, b)}
    for x, y in pixels:
        box(x, y+1, 1, 1, "0b4046")
    for x, y in pixels:
        color = "ffca51"
        if (x, y+1) not in pixels or (x+1, y) not in pixels:
            color = "da882c"
        if (x, y-1) not in pixels or (x-1, y) not in pixels:
            color = "fff4ac"
        box(x, y, 1, 1, color)
    box(33, 11, 3, 1, "ffe88b")

    for i, (x, y, _, _) in enumerate(CARDS):
        def card(u, v, w, h, color):
            box(x+u, y+v, w, h, color)
        card(1, 1, 23, 32, "693e2c")
        card(0, 0, 23, 32, "fff4d7" if not i else "f4f4e8")
        card(0, 31, 23, 1, "d2be9a")
        card(1, 3, 21, 16, "73c6da" if not i else "ffbc77")
        card(1, 12, 21, 6, "b0dde0" if not i else "f7d598")
        card(2, 6, 4, 1, "fff9dd")
        card(3, 5, 2, 1, "fff9dd")
        card(17, 5, 3, 3, "ffef9f")
        if not i:
            card(1, 16, 21, 3, "588446")
            for u, v in [(2, 11), (18, 10)]:
                card(u+1, v, 1, 7, "694538")
                card(u, v, 3, 5, "226350")
                card(u, v, 2, 3, "4c9554")
            card(6, 11, 11, 7, "ffe0a2")
            card(6, 11, 11, 2, "b77551")
            card(14, 6, 2, 4, "8c4333")
            for k in range(7):
                card(11-k, 6+k, 1+2*k, 1, "a53c31" if k == 6 else "db5731")
                card(11-k, 6+k, 1, 1, "ff9550")
            for u in (7, 13):
                card(u, 14, 2, 2, "356379")
            card(10, 14, 2, 4, "713e2e")
            card(10, 18, 2, 1, "dbbc8f")
        else:
            for u, v, wall, edge in [(12, 9, "f8e6ba", "97654c"), (4, 6, "79bbbf", "366375")]:
                card(u, v, 8, 13 if v == 6 else 10, wall)
                card(u+6, v, 2, 19-v, edge)
                card(u-1, v, 10, 1, "32425b")
                for row in range(v+2, 18, 3):
                    for col in (u+1, u+4):
                        card(col, row, 1, 2, "314957")
            card(1, 16, 3, 3, "39816b")
            card(19, 15, 3, 4, "216359")
        accent = "bd5536" if not i else "167a80"
        card(2, 21, 12 if i else 15, 2, "243d4b")
        card(2, 25, 7, 1, "74858a")
        card(10, 25, 4, 1, "98a29e")
        card(2, 27, 10, 1, "98a29e")
        card(16, 25, 5, 4, accent)
        card(17, 26, 3, 1, "fff4cf")
        card(9, 1, 4, 1, "ad9b7d")
        card(10, -1, 3, 3, accent)
        card(10, -1, 2, 1, "ffb575" if not i else "8ae6d8")
        card(10, 1, 3, 1, "7a382e" if not i else "105058")
    return {"property_board_front": face, "property_board_side": side}


def model():
    elements = []

    def part(rect, front, back, edge="side", rear=False):
        l, t, r, b = rect
        faces = {}
        # The front atlas is also used for material-specific edge strips.
        strips = {"paper": [2, 11, 2.25, 13], "gold": [4.75, 2.5, 5, 3.5],
                  "cork": [1.25, 8, 1.5, 12], "teal": [1.25, 2, 1.5, 4]}
        for direction in ("east", "west", "up", "down"):
            uv = strips.get(edge, [0, 0, 16, back-front])
            faces[direction] = {"uv": uv, "texture": "#side" if edge == "side" else "#front"}
        if not rear:
            faces["north"] = {"uv": [n/4 for n in rect], "texture": "#front"}
        else:
            faces["south"] = {"uv": [0, 0, 16, 16], "texture": "#side"}
        # North faces run from high X to low X in Minecraft UV space.
        elements.append({"from": [16-r/4, 16-b/4, 14+front/4],
                         "to": [16-l/4, 16-t/4, 14+back/4], "faces": faces})

    part((0, 0, 64, 64), 5, 8, rear=True)
    for rail in ((0, 0, 64, 4), (0, 60, 64, 64), (0, 4, 4, 60), (60, 4, 64, 60)):
        part(rail, 0, 5)
    part((4, 4, 60, 21), 2, 5, "teal")
    part((4, 21, 60, 60), 4, 5, "cork")
    for rect in KEY:
        part(rect, 0, 2, "gold")
    for rect in CARDS:
        part(rect, 3, 4, "paper")
    for rect in PINS:
        part(rect, 0, 3, "side")
    return {"parent": "block/block",
            "textures": {"particle": "livingcities:block/property_board_side",
                         "front": "livingcities:block/property_board_front",
                         "side": "livingcities:block/property_board_side"},
            "elements": elements,
            "display": {"gui": {"rotation": [0, 180, 0], "scale": [0.92]*3},
                        "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, -3],
                                  "scale": [0.5]*3}}}


if __name__ == "__main__":
    for name, image in textures().items():
        image.save(ASSETS / "textures/block" / (name + ".png"))
    (ASSETS / "models/block/property_board.json").write_bytes((json.dumps(model(), indent=2) + "\n").encode())

