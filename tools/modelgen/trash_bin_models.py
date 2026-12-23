"""Wheeled municipal bins with three fill levels and replaceable painted panels.

Run python tools/modelgen/trash_bin_models.py from the project root (Pillow).
All fill models share the same side UVs so the same colour override works for each.
"""
import json
from itertools import combinations

from joinery import ROOT, Block, canvas, paint


FINISHES = {
    "":       "102b30 144042 175752 20746b 2e8c7c 43a28d 68be9e 9ad7b5",
    "_blue":  "11283e 163853 1b4d73 246795 3281b5 529bc5 79b7d3 9fcede",
    "_amber": "452b25 6c3e22 925420 b96e22 d98a2c eba844 f9c566 ffd991",
}
STEEL = dict(k="151a22", d="202933", b="2f3c48", m="435460", s="627785",
             l="92a7ad", h="d0d6cb", w="fff3d4", y="ffc35a", r="f96d48")


def panel(ramp):
    """Painted body, recessed ribs, waste pictogram and darker lower apron."""
    ink = dict(zip("01234567", ramp.split()), w="fff4d6", c="e6e5cc")
    atlas = canvas(ink["3"], 32)
    paint(atlas, 0, 0, [
        "11111111111111111111", "22222222222222222222",
        "45323333333333332352", "56324444444444442352",
        "56324444444444442352", "56324444444444442352",
        "56324444444444442352", "56324444444444442352",
        "56324444444444442352", "56324444444444442352",
        "56324444444444442352", "56324444444444442352",
        "56324444444444442352", "56324444444444442352",
        "45223333333333332342", "23322222222222222231",
    ], ink)
    paint(atlas, 5, 3, [
        "3111111113", "1111ww1111", "1wwwwwwww1", "1111111111",
        "11ww1wwc11", "11wc1w1c11", "11wc1w1c11", "11wc1w1c11",
        "11cccccc11", "3111111113",
    ], ink)
    paint(atlas, 20, 0, ["111111111111", "222222222222", "433333333333"]
          + ["534235423542"]*11 + ["423224322432", "212223222322"], ink)
    paint(atlas, 0, 16, [
        "1111111111111111", "2333333333333332", "3333333333333332",
        "3333333333333332", "2322222222222221", "1111111111111111",
    ], ink)
    paint(atlas, 16, 16, ["31", "53"] + ["64"]*12 + ["53", "42"], ink)
    paint(atlas, 20, 16, ["654444444456", "443333333344", "332222222233",
                          "221111111122"], ink)
    return atlas


def hardware():
    atlas = canvas("202933", 32)
    # Cover shell, upper lid, stepped rim, grip and anti-slip base.
    paint(atlas, 0, 0, [
        "llsssslsssslssll", "smmssmmmmmmmmsms", "mbbbbbbbbbbbbbbm",
        "bddddddddddddddb", "dkkkkkkkkkkkkkkd", "mmssssssssssssmm",
        "smmbbbbbbbbbbmms", "smbbmmmmmmbbbbms", "smbbbbbbbbbbbbms",
        "mmbbbbbbbbbbbbmm", "mbbbbbbbbbbbbbbm", "bddddddddddddddb",
        "llllssssssssslll", "mmmssssssssssmmm", "bbbbbbbbbbbbbbbb",
        "dddddddddddddddd",
    ], STEEL)
    # Wheels. The central brushed-metal hubs are visible from either side.
    paint(atlas, 16, 0, [
        "dbmbmbd", "bkkkkkb", "mksllkm", "bklbmkb",
        "mksmbkm", "bkkkkkb", "dkbkbkd",
    ], STEEL)
    paint(atlas, 24, 0, ["bdb", "dkd", "bdb", "dkd", "bdb", "dkd", "bdb"], STEEL)
    paint(atlas, 0, 16, [
        "mbmmmmmmmmbm", "dkdkdkdkdkdk", "kkdkdkdkdkkk", "kkkkkkkkkkkk",
        "mmmmmmmmmmmm", "smbbbbbbbbms", "mbddddddddbm", "bddddddddddb",
    ], STEEL)
    # A small mechanical fill gauge on the lip uses a separate strip per level.
    for i, marks in enumerate(("bbbbbbbb", "yybyybbb", "rrbrrbrr")):
        paint(atlas, 0, 24+i*2, ["smmmmmmmmmmmmmmmmmms", "dkhkkk"+marks+"kkkhkd"], STEEL)
    return atlas


def lining():
    atlas = canvas("162129")
    paint(atlas, 0, 0, ["kkddkkdkkkddkkkd"]*3 + ["ddkdddkdddkddddk"]*5
          + ["kdkddkkdddkdkdkk"]*4 + ["kkkkdkdkkkkkdkkk"]*4, STEEL)
    return atlas


def rubbish():
    # Bag folds, paper, creased cardboard, crushed cans and a tied knot.
    ink = dict(STEEL, a="915631", o="c2884b", t="e3ad6d", c="c0b9a2",
               p="fcebc8", e="faf9e3", f="a44339", v="3c8390", z="68bcc0")
    atlas = canvas("252d36")
    paint(atlas, 0, 0, [
        "bbmbddbbbbbbmbdk", "bmmsbbbdkkbmmbbd", "bmsmbddbddbmmbdk", "mmbbddbmmbddbddk",
        "mbddbbmmsbbbdkdd", "bddkbmbbbbdkddbk", "ddbbbddbbddbbddk", "ddkdddkddddkddkk",
        "hpepeppcppchhhhh", "peeeeehcttttotto", "heppppecooottooo", "cchhhcccaaoooaoa",
        "hrrrrhyhlhhvvzvh", "rrwrrfhhvvhzzzvh", "ffwhffhhvvvhzzvh", "bbbbbbbbbbbbbbbb",
    ], ink)
    return atlas


def make(images, name, fill):
    model = Block(name, images)
    box = model.box
    dark = ("metal", 0, 16, 12, 4)
    base = ("side", 0, 16, 16, 6)
    rib = ("side", 16, 16, 2, 16)
    inner = ("inner", 0, 0, 14, 14)
    panel_side = ("side", 20, 0, 12, 16)
    rim = ("metal", 0, 12, 16, 4)
    top = ("metal", 0, 5, 16, 7)
    # Rear wheels, low front skids and a tapered base under the open shell.
    for x in (2.5, 12):
        box([x, 0, 8.75], [x+1.5, 3.5, 12.25], ("metal", 24, 0, 3, 7),
            east=("metal", 16, 0, 7, 7), west=("metal", 16, 0, 7, 7))
    for x in (4.25, 10.25):
        box([x, 0, 3.75], [x+1.5, 1.5, 5.25], dark, up=None)
    box([4, 1.5, 3.5], [12, 3.5, 11.5], base, up=None, down=dark)
    box([3, 3.5, 2.875], [13, 4, 12.125], ("side", 20, 16, 12, 4), up=inner, down=dark)

    box([3.25, 4, 3], [12.75, 11, 4], rib, north=("side", 0, 0, 20, 16),
        south=inner, up=None, down=None)
    box([3.25, 4, 11], [12.75, 11, 12], rib, south=panel_side, north=inner, up=None, down=None)
    box([3.25, 4, 4], [4.25, 11, 11], None, west=panel_side, east=inner)
    box([11.75, 4, 4], [12.75, 11, 11], None, east=panel_side, west=inner)
    for x in (3, 12.75):
        for z in (4, 10):
            box([x, 4, z], [x+.25, 11, z+1], rib, up=None, down=None)

    # Hinged rear cover and the open front drop slot. Its contents are visible
    # from above and the gauge remains readable at street level.
    box([2.75, 11, 2.5], [13.25, 12, 4.25], rim,
        north=("metal", 0, 24+fill*2, 20, 2), up=top, down=dark)
    for x in (2.75, 11.75):
        box([x, 11, 4.25], [x+1.5, 12, 8.5], rim, north=None, south=None, up=top, down=dark)
    box([2.75, 11, 8.5], [13.25, 13, 12.5], ("metal", 0, 0, 16, 5), up=top, down=dark)
    box([3.25, 13, 9.25], [12.75, 13.75, 12.25], rim, up=top, down=None)
    for x in (4.25, 10.75):
        box([x, 13.75, 10], [x+1, 14.25, 11], rim, down=None, up=None)
    box([4.25, 14.25, 9.875], [11.75, 15, 11.125], dark, up=("metal", 0, 20, 12, 2))

    if fill:
        bags = ("garbage", 0, 0, 12, 7)
        paper = ("garbage", 0, 8, 7, 4)
        carton = ("garbage", 8, 8, 8, 4)
        can = ("garbage", 0, 12, 6, 4)
        h = 8.5 if fill == 1 else 11
        box([4.25, 4, 4.25], [11.75, h, 8.5], None, up=bags, north=bags, south=bags)
        box([4.5, h, 4.5], [7, h+2, 8], carton, down=None, up=paper)
        box([7.25, h, 4.5], [11.5, h+2.25, 8.25], bags, down=None)
        if fill == 1:
            box([8, h+2.25, 5.75], [10, h+3, 7.25], paper, down=None)
        else:
            box([8, h+2.25, 5], [11, h+3.25, 7.75], bags, down=None)
            box([9.25, h+3.25, 5.5], [10.5, h+4, 7], bags, down=None)
            box([5, h+2, 5.5], [6.75, h+3.5, 7.25], can, down=None, up=rim)
            box([4.25, h+2, 4.5], [7, h+2.5, 5.5], paper)

    for p, q in combinations(model.elements, 2):
        assert not all(max(a, b) < min(c, d) for a, b, c, d in
                       zip(p["from"], q["from"], p["to"], q["to"])), (p, q)
    bindings = {key: "livingcities:block/trash_bin_" + key for key in images if fill or key != "garbage"}
    data = {"parent": "block/block", "textures": {"particle": "#side", **bindings},
            "elements": model.elements, "display": {"gui": {"rotation": [27, 215, 0], "scale": [.74]*3}}}
    path = ROOT / f"models/block/{name}.json"
    path.write_bytes((json.dumps(data, indent=2) + "\n").encode())
    print(name, len(model.elements), "elements")


def main():
    images = {"side": panel(FINISHES[""]), "metal": hardware(), "inner": lining(), "garbage": rubbish()}
    for key, image in images.items():
        image.save(ROOT / f"textures/block/trash_bin_{key}.png")
    for suffix in ("_blue", "_amber"):
        panel(FINISHES[suffix]).save(ROOT / f"textures/block/trash_bin_side{suffix}.png")
    for i, name in enumerate(("trash_bin_empty", "trash_bin_half", "trash_bin")):
        make(images, name, i)


if __name__ == "__main__":
    main()

