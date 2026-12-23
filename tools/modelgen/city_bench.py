"""City bench: pixel atlas and matching Java block model.

From the project root: python tools/modelgen/city_bench.py (Pillow).
All six faces sample the atlas at one texel per model unit. Long metal
supports use the same strips as the rails, rotated 90 degrees.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/livingcities"

# Honey oak with a bevel, occasional darker grain and recessed brass rivets.
# The last five lines are cast iron: rails, armrests and shadowed edges.
PALETTE = {
    "L": "f2bf75", "l": "e5a65b", "o": "cd8542", "t": "b16a37",
    "d": "8e492c", "D": "683627", "*": "ffda84",
    "K": "142328", "m": "23393c", "p": "345053", "s": "496b69", "H": "739288",
}
ROWS = [
    "lLLLllLLLLLLlllL",
    "t*ooottolllllo*t",
    "dDttttddtttdddDd",
    "ollllLLLllllLLlo",
    "t*looootttoool*t",
    "dDdddtttttttddDd",
    "ttttddtttttttddt",
    "toolllloootooott",
    "lllllloooollllll",
    "ollloooottollllo",
    "ddttddttttdddttd",
    "pssspppsssppsspp",
    "mKKmmmmmmmmKKmmm",
    "sHssssssHsspppss",
    "p*mppppm*ppppppm",
    "KmKKKKmmmKKKmmKK",
]


def texture():
    assert len(ROWS) == 16 and all(len(row) == 16 for row in ROWS)
    image = Image.new("RGB", (16, 16))
    image.putdata([tuple(bytes.fromhex(PALETTE[c])) for row in ROWS for c in row])
    return image


def box(lo, hi, material, *, strip=None, omit=()):
    """Lay out face UVs in model coordinates, including each narrow end."""
    dx, dy, dz = [b - a for a, b in zip(lo, hi)]
    faces = {}
    for direction, width, height in (
        ("up", dx, dz), ("down", dx, dz), ("north", dx, dy),
        ("south", dx, dy), ("west", dz, dy), ("east", dz, dy),
    ):
        if direction in omit:
            continue
        face = {"texture": "#bench"}
        if height > width:
            face["rotation"] = 90
            width, height = height, width
        if material == "oak":
            if direction in strip[0]:
                u, v = 0, strip[1]
            elif direction == "down":
                u, v = 0, 6
            else:
                u, v = (0 if width == 16 else 5), 9
        elif material == "arm":
            u, v = (0, 13) if direction in ("west", "east") else (3, 11)
        elif direction == "down":
            u, v = 2, 14
        elif direction == "up":
            u, v = 0, 11
        else:
            u, v = (0 if width > 4 else 6), 11
        face["uv"] = [u, v, u + width, v + height]
        assert width > 0 and height > 0 and u + width <= 16 and v + height <= 16
        if direction == "down" and lo[1] == 0:
            face["cullface"] = "down"
        faces[direction] = face
    return {"from": lo, "to": hi, "faces": faces}


def model():
    parts = []
    # North faces the street. The sitting surface is exactly at SeatEntity.SEAT_HEIGHT (8/16).
    for z in (2, 5.5, 9):
        board = box([0, 6, z], [16, 8, z + 3], "oak", strip=(("up",), 6))
        if z == 5.5:
            board["faces"]["up"]["uv"] = [16, 6, 0, 9]
        parts.append(board)
    for y, row in ((9, 3), (12.5, 0)):
        parts.append(box([0, y, 12], [16, y + 3, 13], "oak", strip=(("north", "south"), row)))
    for x in (1, 13):
        # Cast shoes, recessed uprights and a rail supporting all three boards.
        for z in (3, 10.5):
            parts.append(box([x, 0, z], [x + 2, 1, z + 2.5], "iron"))
            parts.append(box([x + .25, 1, z + .5], [x + 1.75, 4, z + 2], "iron", omit=("up", "down")))
        parts.append(box([x, 4, 3], [x + 2, 6, 13], "iron"))
        parts.append(box([x, 6, 12], [x + 2, 9, 14], "iron"))
        parts.append(box([x, 9, 13], [x + 2, 15.5, 14], "iron", omit=("down",)))
        # Slim arms leave the centre clear for both player and citizen models.
        parts.append(box([x, 8, 3.5], [x + 2, 10, 4.5], "iron", omit=("up", "down")))
        parts.append(box([x, 10, 2], [x + 2, 12, 12], "arm", omit=("south",)))
    return {
        "parent": "block/block",
        "textures": {"particle": "livingcities:block/city_bench", "bench": "livingcities:block/city_bench"},
        "elements": parts,
        "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [.625] * 3}},
    }


if __name__ == "__main__":
    texture().save(ASSETS / "textures/block/city_bench.png")
    path = ASSETS / "models/block/city_bench.json"
    path.write_text(json.dumps(model(), indent=2) + "\n", encoding="utf-8", newline="\n")
