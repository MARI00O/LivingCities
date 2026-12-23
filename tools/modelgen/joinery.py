"""Shared Java model writer. UV measurements are in pixels on the source atlas."""
import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/livingcities"


def canvas(color, n=16):
    return Image.new("RGBA", (n, n), "#" + color)


def paint(pic, x, y, rows, ink):
    for j, line in enumerate(rows):
        for i, pixel in enumerate(line):
            if pixel != ".":
                pic.putpixel((x + i, y + j), (*bytes.fromhex(ink[pixel]), 255))


def wood(kind):
    with Image.open(ROOT / f"textures/block/furniture/wood_{kind}.png") as texture:
        return texture.convert("RGBA")


def fittings(atlas, y):
    """Eight rows of forged iron, brushed brass and end grain."""
    paint(atlas, 0, y, [
        "5554554445455545", "3233333433332333", "2222322222122222", "1001011111110111",
        "4333334433333433", "3222222222222322", "1211111221111111", "0000000000100000",
    ], dict(zip("012345", "252326 353234 433f3c 544e47 69635b 878075".split())))
    paint(atlas, 0, y + 8, [
        "HJMLHHHJDDMLDDMD", "MJMLMLHHMDMHHHMD", "LDDDLMLJMMMDDDMM", "HJMLHLLJDHMLHHLH",
        "eeeheeehdhhhdhhh", "hddhdhdhhdddhdhd", "dmbddmmdbbdbbbdb", "bbaabbabaababaab",
    ], dict(H="b28956", J="c89e65", L="8d6338", M="764e30", D="563622",
            e="ffe4a0", h="dfb667", d="b27d3e", m="a66b38", b="81502e", a="56382b"))


class Block:
    def __init__(self, name, images, scale=.72):
        self.name = name
        self.images = images
        self.elements = []
        self.scale = scale

    def box(self, start, end, surface, **overrides):
        """Surface = (slot, px, py, width, height[, quarter turns])."""
        assert all(l < h for l, h in zip(start, end))
        faces = {}
        for direction in ("north", "south", "east", "west", "up", "down"):
            spec = overrides.get(direction, surface)
            if spec is None:
                continue
            slot, x, y, w, h, *turns = spec
            width, height = self.images[slot].size
            assert 0 <= x < x+w <= width and 0 <= y < y+h <= height
            face = {"texture": "#" + slot, "uv": [16*x/width, 16*y/height,
                                                   16*(x+w)/width, 16*(y+h)/height]}
            if turns:
                face["rotation"] = turns[0]*90
            faces[direction] = face
        self.elements.append({"from": start, "to": end, "faces": faces})

    def save(self):
        bindings = {}
        for i, (key, pic) in enumerate(self.images.items()):
            stem = self.name if not i else self.name + "_" + key
            pic.save(ROOT / f"textures/block/{stem}.png")
            bindings[key] = "livingcities:block/" + stem
        bindings["particle"] = next(iter(bindings.values()))
        data = {"parent": "block/block", "textures": bindings,
                "display": {"gui": {"rotation": [25, 215, 0], "scale": [self.scale]*3}},
                "elements": self.elements}
        path = ROOT / f"models/block/{self.name}.json"
        path.write_bytes((json.dumps(data, indent=2) + "\n").encode())


