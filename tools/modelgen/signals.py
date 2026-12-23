"""Modular steel supports and traffic lights. Run from the project root with Pillow."""
import json
from joinery import ROOT, Block, canvas, paint


METAL = dict(k="121920", d="1c2730", b="283640", m="394953", s="52636c",
             l="798b91", h="adbdbe", o="825323", a="d28a2e", y="fabd4b", w="ffe19a")
COLORS = {
    # Low-intensity glass, then the five brightness steps of a lit lens.
    "red":    "291c23 492329 662d32 96202b de2031 ff443b ff9280 fff3d2",
    "yellow": "29251c 433724 645032 b35914 f69813 ffce29 ffe875 fffbd4",
    "green":  "102728 163d36 265447 00784d 00c974 24f797 8affca e0ffec",
}


def lens(atlas, row, name, on):
    # The square around the circular reflector is the recessed rubber gasket.
    palette = dict(METAL, **dict(zip("12345678", COLORS[name].split())))
    lit = [
        "bkkddddkkb", "kkk4554kkk", "kk567765kk", "k57886665k", "k67866666k",
        "k56667665k", "k46666664k", "kk456654kk", "dkk4444kkd", "bbkddddkbb",
    ]
    off = [
        "bkkddddkkb", "kkk1111kkk", "kk122221kk", "k12332221k", "k12222221k",
        "k12222221k", "k12222221k", "kk111111kk", "dkk1111kkd", "bbkddddkbb",
    ]
    paint(atlas, 0, row*10, lit if on else off, palette)


def housing():
    atlas = canvas("2b3841", 32)
    # Folded metal case, painted rim, access hatch and recessed ventilation slots.
    side = ["lsllllllslss", "smmsmmmmmmsb", "smbbbbbbbbmd", "lmmmmmmmmmbd",
            "smmbbbbbbbbd", "smbbbbbbbbbd", "smbbbbbbbbbd", "smbbbbbbbbbd",
            "smbbbbbbbbmd", "smmmbbbmmmbd", "dkkkkkkkkkkk", "smmmbbbmmmbd"]
    paint(atlas, 0, 0, side[:10]+side[10:]+side[2:10]+side[10:]+side[2:10]+["bdddddddkkkd","kkkkkkkkkkkk"], METAL)
    hatch = ["mssssssssm", "shmmmmmmhs", "sbbbbbbbbm", "sbkkkkkkbm",
             "sbmmmmmmbm", "sbkkkkkkbm", "sbmmmmmmbm", "sbkkkkkkbm"] + ["sbbbbbbbbm"]*9
    hatch += ["sbsssssmbm", "sbbyyybbbm", "sbbbbbbbbm"] + ["sbbbbbbbbm"]*7
    paint(atlas, 12, 0, hatch + ["shbbbbbbhs", "bddddddddb", "dkkkkkkkkd"], METAL)
    paint(atlas, 0, 0, ["lssmmmmmmmsb"], METAL)
    paint(atlas, 22, 0, ["lsslsssssl", "mmsmmmmmsb", "bbbbbbbbbd", "dddddddddk",
                         "lsssmmsssl", "smmmbbmmms", "bmmbbbbmmb", "dddddddddd",
                         "aayyyyyyaa", "oywwwwwwyo", "oaaaaaaaao", "okkkkkkkko",
                         "smmbbbbmms", "mbbbbbbbbm", "bddddddddb", "dkkkkkkkkd"], METAL)
    return atlas


def signal():
    body = housing()
    fronts = {}
    for active in COLORS:
        face = canvas("202830", 32)
        for i, name in enumerate(COLORS):
            lens(face, i, name, name == active)
        # One continuous amber perimeter, including the corners behind the shades.
        edge = ["wyyyyyyyyyyyw", "yldddddddddly"] + ["ybbbbbbbbbbba"]*28
        paint(face, 12, 0, edge+["aldkkkkkkkdla", "oaaaaaaaaaaao"], METAL)
        fronts[active] = face
    model = Block("traffic_light", {"side": body, "front": fronts["green"]})

    def steel(*coords):
        return ("side", *coords)

    cap = steel(22, 4, 10, 4)
    black = steel(22, 12, 10, 4)
    # The lower face meets a centred pole. A thinner access panel closes the back.
    model.box([5, 0, 5], [11, 16, 10.5], steel(0, 0, 12, 32),
              up=cap, down=black, north=None)
    model.box([5.5, .5, 10.5], [10.5, 15.5, 11.25], steel(22, 0, 10, 3, 1),
              south=steel(12, 0, 10, 30), north=None, up=cap, down=black)
    model.box([4.75, 0, 4.5], [11.25, 16, 5], steel(22, 8, 10, 3, 1),
              north=("front", 12, 0, 13, 32), up=steel(22, 8, 10, 2), down=black)
    for i, center in enumerate((13, 8, 3)):
        # Each visor starts ABOVE its lens and ends before the next module.
        model.box([5.5, center-2.25, 4], [10.5, center+2.25, 4.5], black,
                  north=("front", 0, i*10, 10, 10), south=None)
        # Only the optical face gets a light floor. Off colours are pre-darkened.
        model.elements[-1]["faces"]["north"]["neoforge_data"] = {
            "block_light": 15, "sky_light": 15, "ambient_occlusion": False}
        hood = center + 2.25
        model.box([5.25, hood, 1.75], [10.75, hood+.5, 4.5], steel(22, 1, 5, 2),
                  north=steel(22, 0, 10, 2), up=cap, down=black, south=None)
        for x in (5.25, 10.25):
            model.box([x, hood-1, 2.25], [x+.5, hood, 4], steel(22, 1, 4, 3),
                      north=steel(22, 0, 2, 3), up=None, down=black)
    for name, pic in fronts.items():
        pic.save(ROOT / f"textures/block/traffic_light_{name}.png")
    body.save(ROOT / "textures/block/traffic_light_side.png")
    save(model, {"side": "traffic_light_side", "front": "traffic_light_green"}, .82)


def pole():
    # Keep the middle of the sheet neutral: the street lamp also samples it for its cap and neck.
    plate = canvas("445863")
    paint(plate, 0, 0, ["lssmbdmsllmbdslm"]*16, METAL)
    paint(plate, 0, 0, ["lhlsmm", "smmmmb", "ddbbbd", "dkkkkd",
                        "mssmmm", "blssmb", "lddddl", "bddddb",
                        "hlllss", "ssmmsm", "bddddb", "kkkkkk"], METAL)
    paint(plate, 6, 12, ["bsmb","bmsb","bmsb","bmsb"], METAL)
    paint(plate, 12, 0, ["slmb"]*16, METAL)
    model = Block("lamp_post", {"pole":plate})
    def tex(*args):
        return ("pole", *args)

    # A single shallow joint per segment, so two- and three-block runs stack cleanly.
    top = tex(0, 0, 6, 3)
    model.box([6, 0, 6], [10, 1.25, 10], tex(0, 0, 6, 4), up=top, down=tex(0, 6, 4, 2))
    model.box([6.25, 1.25, 6.25], [9.75, 2, 9.75], tex(0, 4, 6, 2), up=top, down=None)
    # A fluted shaft with four narrow ridges. No faces inside the joints.
    model.box([6.5, 2, 6.5], [9.5, 16, 9.5], tex(12, 0, 4, 14), up=top, down=None)
    for x,z,X,Z,hidden in ((7.25, 6.25, 8.75, 6.5, "south"), (7.25, 9.5, 8.75, 9.75, "north"),
                          (6.25, 7.25, 6.5, 8.75, "east"), (9.5, 7.25, 9.75, 8.75, "west")):
        model.box([x, 2, z], [X, 16, Z], tex(7, 0, 3, 14), up=top, down=None, **{hidden:None})
    plate.save(ROOT / "textures/block/lamp_post.png")
    save(model, {"pole":"lamp_post"}, .82)


def save(model, mapping, scale):
    textures = {key:"livingcities:block/"+value for key, value in mapping.items()}
    textures["particle"] = next(iter(textures.values()))
    data = {"parent":"block/block", "textures":textures, "elements":model.elements,
            "display":{"gui":{"rotation":[20, 214, 0], "scale":[scale]*3}}}
    (ROOT / f"models/block/{model.name}.json").write_bytes((json.dumps(data, indent=2)+"\n").encode())


if __name__ == "__main__":
    signal()
    pole()
