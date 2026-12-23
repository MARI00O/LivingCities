"""Warm glazed street lantern and enamel hydrant for the R5 streetscape.

Run python tools/modelgen/lamp_hydrant.py with Pillow. All UV rectangles
are specified in pixels, and all geometry is in sixteenths of one block.
"""
from joinery import ROOT, Block, canvas, paint
from signals import METAL, save


def lantern():
    # A hand-shaded opal diffuser. A second sheet holds the downlight,
    # patinated brass, folded edges, and the stepped iron canopy.
    glass = canvas("ffc365")
    honey = dict(o="bc622c", a="eb9238", g="ffc24d", m="ffd675", l="ffe595",
                 e="fff2b7", h="fffad6", w="ffffed")
    paint(glass, 0, 0, [
        "oaaaaaggggaaaaao", "aggggmmmmmmgggga", "gmmllleelllllmmg",
        "gmlewheeeeeeelmg", "glewheehhheeelmg", "glehehhwwhheelmg",
        "gleeehwwwwheelmg", "gleeehhwwhheelmg", "gmleeehhhheeelmg",
        "gmllleeeeeellmmg", "agmmmllleellmmga", "oagggmmmmmmgggao",
    ], honey)
    metal = canvas("273642", 32)
    paint(metal, 0, 0, [
        "dmmmmmmmmmmmmmmd", "mlsssssssssssslm", "mswyyyyyyyyyyyhm",
        "msyaaaaaaaaaaahm", "msyaaaaaaaaaaahm", "msyaaaaaaaaaaahm",
        "msyaaaaaaaaaaahm", "msyaaaaaaaaaaahm", "msyaaaaaaaaaaahm",
        "msyaaaaaaaaaaahm", "msyaaaaaaaaaaahm", "msyaaaaaaaaaaahm",
        "msyaaaaaaaaaaahm", "mswyyyyyyyyyyyhm", "mlsssssssssssslm",
        "dmmmmmmmmmmmmmmd",
    ], METAL)
    paint(metal, 2, 2, ["gmmmmmmmmmmg"] + ["m..........m"]*10 + ["gmmmmmmmmmmg"], honey)
    paint(metal, 3, 3, [
        "gmmllelmmg", "mleeeeeelm", "mehhhhhhem", "lehhwwhhel", "lehhwwhhel",
        "lehhwwhhel", "lehhwwhhel", "mehhhhhhem", "mleeeeeelm", "gmmllelmmg",
    ], honey)
    paint(metal, 16, 0, [
        "slssssssmsssssls", "lmmmmmmmmmmmmmms", "smssmmmmmmmmssms",
        "smsbbmbbbbbmbsms", "smmbbbmbbbbmbmms", "smmbbbbmbbmbbmms",
        "smmbbbbbmbbbbmms", "smmbbbbbbmbbbmms", "smmbbbbbbbmbbmms",
        "mmmbbbbbbbmbbmms", "smmbbbbbmbbbbmms", "smmbbbbmbbbbbmms",
        "smmbbbmbbbbbbmms", "smssssssssssssms", "msmmmmmmmmmmmmsm",
        "smmmsmmmmmmmsmms",
    ], METAL)
    paint(metal, 0, 16, [
        "llllllslssssslll", "smmmmmmmmmmmmmms", "mbbbbbbbbbbbbbbm", "dddddddddddddddd",
        "wywywyyyyyyyyywy", "ayyaayayaaaaayya", "ooooaooooooooooo", "dddddddddddddddd",
        "msllmmmmmmmmllsm", "smmmmbbbbbbmmmms", "mmbbbbbbbbbbbbmm", "dbddddddddddddbd",
        "lsmslllssmmsslsl", "msmmsmmmmmmmmsmm", "bdbbbbbbbbbbbdbd", "dddddddddddddddd",
    ], METAL)
    paint(metal, 16, 16, ["slmbdsmmlsmdmsld", "mmmmmbbbmbmmmbbm"]
          + ["smbddmsmlsmdbmsd"]*10 + ["mbddmbbmsmdmbddm"]*4, METAL)

    lamp = Block("street_lamp", {"bottom": metal, "glass": glass})

    def iron(*args):
        return ("bottom", *args)

    def glow(*sides):
        for side in sides:
            lamp.elements[-1]["faces"][side]["neoforge_data"] = {
                "block_light": 15, "sky_light": 15, "ambient_occlusion": False}

    crown = iron(16, 0, 16, 16)
    brass = iron(0, 20, 12, 3)
    black = iron(0, 26, 12, 2)
    # The 4 x 4 socket completely covers the end of the fluted R4 pole.
    lamp.box([6, 0, 6], [10, 3, 10], iron(21, 16, 7, 7), up=None)
    lamp.box([5.5, 3, 5.5], [10.5, 3.5, 10.5], brass, up=None, down=black)
    lamp.box([5, 3.5, 5], [11, 4, 11], iron(0, 24, 10, 3), up=None, down=black)
    lamp.box([3, 4, 3], [13, 4.875, 13], iron(0, 24, 16, 4), up=crown, down=iron(0, 0, 16, 16))
    glow("down")

    # Three non-overlapping pieces recess the four glowing panes equally.
    opal = ("glass", 0, 0, 16, 12)
    lamp.box([4, 4.875, 3.5], [12, 11, 12.5], None, north=opal, south=opal)
    glow("north", "south")
    for x, direction in ((3.5, "west"), (12, "east")):
        lamp.box([x, 4.875, 4], [x+.5, 11, 12], None, **{direction:opal})
        glow(direction)
    for x in (3, 12):
        for z in (3, 12):
            lamp.box([x, 4.875, z], [x+1, 11, z+1], iron(16, 16, 3, 12), up=None, down=None)

    # Projecting horizontal glazing bars and a bronze reveal under the eaves.
    for a in (3, 12.5):
        lamp.box([4, 9.5, a], [12, 10, a+.5], iron(0, 25, 16, 2), east=None, west=None)
        lamp.box([a, 9.5, 4], [a+.5, 10, 12], iron(0, 25, 16, 2), north=None, south=None)
    lamp.box([3, 11, 3], [13, 11.375, 13], brass, up=None, down=black)
    lamp.box([3, 11.375, 3], [13, 12, 13], iron(0, 16, 16, 3),
             up=crown, down=black)
    lamp.box([4, 12, 4], [12, 13, 12], iron(0, 24, 16, 4), up=crown, down=None)
    lamp.box([5.5, 13, 5.5], [10.5, 13.5, 10.5], iron(0, 28, 10, 3), up=crown, down=None)
    lamp.box([7, 13.5, 7], [9, 14, 9], brass, up=iron(0, 20, 3, 2), down=None)
    glass.save(ROOT / "textures/block/street_lamp_glass.png")
    metal.save(ROOT / "textures/block/street_lamp_bottom.png")
    save(lamp, {"bottom":"street_lamp_bottom", "glass":"street_lamp_glass"}, .78)


def legacy_hydrant():
    atlas = canvas("bf3832", 32)
    red = dict(METAL, K="581f25", D="85242b", B="aa2d2c", R="c7372b",
               V="db4932", L="f26742", H="ff9161")
    paint(atlas, 0, 0, [
        "KDDDDDDDDDDK", "DBBRRRRRRBBD", "BRLVVRRRRRBD", "BRLVVRRRRRBD",
        "BRVVVRRRVRBD", "BRVVRRRRRRBD", "BRLVRRRRRRBD", "BRVVRRRRRRBD",
        "BRLVRVRRRRBD", "BRLVRRRRVRBD", "BRVVRRRRRRBD", "BRVVRRRRRRBD",
        "BRVVVRRBRRBD", "BRLVRRRRRRBD", "DBBRRRRRBBBD", "KDDDDDDDDDDK",
    ], red)
    paint(atlas, 0, 16, [
        "VLLLLLLLLLLLVVVL", "RLVVVVVVVVVVVVVR", "BVRRRRRRRRRRRRBB", "DKDDDDDDDDDDDDDK",
        "LLHHLLLLLLLLLLLV", "HLVVVVVVVVVVVVVL", "LVVRRRRRRRRRRRVL", "LVVVRRRRRRRRRRVR",
        "LVVRRRRRRRRRRRRV", "VVRRRRRRRRRRRRRV", "VVRRRRRRRRRRRRRV", "VVRRRRRRRRRRRRRV",
        "LVVRRRRRRRRRRRRV", "LVVRRRRRRRRRRRRV", "VVRRRRRRRRRRRRRV", "RVVVVVVVVVVVVVRB",
    ], red)
    paint(atlas, 16, 0, [
        "shlsllslllllllhs", "smmmmmmmmmmmmmms", "mbbbbbbbbbbbbbbm", "dddddddddddddddd",
        "hllssllslsllllsh", "lssmmmmmmmmmmsms", "mbbbbbbbbbbbbbbm", "ddbbbdddddbbbbdd",
    ], red)
    paint(atlas, 16, 8, [
        "dsllllsddssllssd", "shmmmmhsmlmssmlm", "lmbbbbmslmbbbbms",
        "lmbkkbmslmbddbms", "smbkkbmslmbddbms", "smbbbbmsmmbbbbmm",
        "mbmmmmmbbmsmmsmb", "dbbbbbbdkbbbbbbk",
        "ywyywyyaVVVVVVVV", "yaaaaayoRLRRRRRB", "oaooooaoBRRRRRBD", "doooooooDDDDDDDK",
        "slmmmslmlsmbmsbl", "lmbbbmmlssbbbmms", "mmbbbmmsmmbbbbmm", "sbmbbmbsbbmmmmmb",
        "mmmmmmmmmmmmmmmm", "smbbbbbbbbbbbbms", "smbbbbbbbbbbbbms", "smbbbbbbbbbbbbms",
        "smbbbbbbbbbbbbms", "smbbbbbbbbbbbbms", "smbbbbbbbbbbbbms", "mmmmmmmmmmmmmmmm",
    ], red)

    tap = Block("fire_hydrant", {"body":atlas}, .78)

    def tex(*args):
        return ("body", *args)

    top = tex(0, 20, 12, 12)
    dark = tex(16, 24, 8, 8)
    silver = tex(16, 0, 12, 4)
    gold = tex(16, 16, 6, 4)
    lip = tex(0, 16, 16, 4)
    tap.box([4, 0, 4], [12, 1, 12], silver, up=dark, down=dark)
    tap.box([4, 1, 4], [12, 2, 12], lip, up=top, down=None)
    for x in (4.125, 11.125):
        for z in (4.125, 11.125):
            tap.box([x, 2, z], [x+.75, 2.5, z+.75], tex(16, 4, 3, 4),
                    up=tex(16, 4, 3, 2), down=None)
    tap.box([5, 2, 5], [11, 10.5, 11], tex(0, 0, 12, 16), up=None, down=None)
    # The three ferrules meet the barrel at its face. Capped side ports get
    # steel square drives, while the larger front cap has a brass drive.
    for x, tip, nut, face, back in ((4.25, 3.375, 3, "west", "east"),
                                    (11, 11.75, 12.625, "east", "west")):
        tap.box([x, 6.5, 6.5], [x+.75, 9.5, 9.5], tex(24, 16, 4, 4),
                west=None, east=None, up=top)
        tap.box([tip, 6.25, 6.25], [tip+.875, 9.75, 9.75], tex(16, 4, 6, 4, 1),
                **{face:tex(24, 8, 8, 8), back:dark})
        tap.box([nut, 7.375, 7.375], [nut+.375, 8.625, 8.625], tex(16, 4, 3, 4),
                **{face:tex(16, 20, 3, 3), back:None})
    tap.box([6.25, 6.25, 4.25], [9.75, 9.75, 5], tex(24, 16, 6, 4), up=top,
            north=None, south=None)
    tap.box([6, 6, 3.375], [10, 10, 4.25], tex(16, 4, 8, 4), north=tex(16, 8, 8, 8), south=dark)
    tap.box([7.25, 7.25, 3], [8.75, 8.75, 3.375], gold, south=None)
    tap.box([4.75, 10.5, 4.75], [11.25, 11, 11.25], silver, up=None, down=dark)
    tap.box([4.5, 11, 4.5], [11.5, 11.75, 11.5], lip, up=top, down=dark)
    tap.box([5, 11.75, 5], [11, 12.75, 11], tex(0, 16, 12, 3), up=top, down=None)
    tap.box([6, 12.75, 6], [10, 13.5, 10], tex(0, 16, 8, 3), up=top, down=None)
    tap.box([7, 13.5, 7], [9, 14, 9], gold, up=tex(16, 16, 4, 2), down=None)
    tap.save()


def hydrant():
    # The R23 hydrant shares its enamel and brass with the depot equipment.
    import sys
    from pathlib import Path
    sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "furnigen"))
    import fire_station
    fire_station.paint()
    fire_station.write_hydrant()


if __name__ == "__main__":
    lantern()
    hydrant()
