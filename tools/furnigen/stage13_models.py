"""Geometry of the third LivingCities furniture set (Stage 13), imported by generate_furniture.py.

Every model faces north (the front of a piece is its north side, a wall piece hangs on the south side). Two blocks
high pieces use y 0..32, two blocks wide pieces x 0..32 (foot x 0..16, head x 16..32). All models are original.
"""
from generate_furniture import Box, cabinet_doors, counter_slab, oven_parts, legs, handle_h, handle_v, bulb, FACES, swivel_base, market_pack, shop_pane

ONLY_UP = ("down", "north", "south", "east", "west")
ONLY_NS = ("up", "down", "east", "west")
ONLY_EW = ("up", "down", "north", "south")


# ------------------------------------------------------------------------------------------------ seating

def rocking_chair():
    back = ("x", 22.5, [8, 8.5, 13])
    return [
        Box([2.5, 0, 0.5], [4, 1.5, 15.5], "wood"), Box([12, 0, 0.5], [13.5, 1.5, 15.5], "wood"),
        Box([2.5, 1.5, 3], [4, 7, 4.5], "wood"), Box([12, 1.5, 3], [13.5, 7, 4.5], "wood"),
        Box([2.5, 1.5, 11], [4, 7, 12.5], "wood"), Box([12, 1.5, 11], [13.5, 7, 12.5], "wood"),
        Box([2, 7, 2], [14, 8.5, 13], "wood"), Box([3, 8.5, 3], [13, 9.25, 12], "fabric"),
        Box([2.5, 8.5, 12.5], [4, 21, 14], "wood", rot=back), Box([12, 8.5, 12.5], [13.5, 21, 14], "wood", rot=back),
        Box([4, 10, 12.75], [12, 20, 13.75], "fabric", rot=back),
        Box([2, 11, 3], [3.5, 12, 12.5], "wood"), Box([12.5, 11, 3], [14, 12, 12.5], "wood"),
        Box([2.25, 8.5, 3.25], [3.25, 11, 4.25], "wood"), Box([12.75, 8.5, 3.25], [13.75, 11, 4.25], "wood"),
    ]


def bean_bag():
    return [
        Box([1.5, 0, 1.5], [14.5, 4, 14.5], "fabric"),
        Box([2.5, 4, 2.5], [13.5, 5.5, 9], "fabric"),
        Box([2, 4, 9], [14, 11, 14.5], "fabric"),
        Box([3, 11, 10], [13, 12.5, 14], "fabric"),
    ]


def ottoman():
    return legs(2.5, 2.5, 13.5, 13.5, 1, "dark", 1.5) + [
        Box([2, 1, 2], [14, 7.5, 14], "fabric"),
        Box([2.5, 7.5, 2.5], [13.5, 8.25, 13.5], "fabric"),
        Box([7.5, 8.25, 7.5], [8.5, 8.5, 8.5], "dark", skip=("down",)),
    ]


def gaming_chair():
    boxes = swivel_base(True) + [
        Box([3, 8, 12.5], [13, 14, 14.5], "black"),
        Box([4, 14, 12.5], [12, 16, 14.5], "black"),
        Box([4.5, 8.5, 12.25], [11.5, 12.75, 12.5], "seat_mesh", fit=("north",)),
        Box([5, 9, 12], [11, 10.25, 12.25], "fabric",
            faces={"north": "padded"}, uv={"north": [8, 8, 16, 11]}),
        Box([5, 13.25, 12], [11, 15.5, 12.5], "fabric",
            faces={"north": "padded"}, uv={"north": [8, 11, 16, 16]}),
        Box([6.5, 13, 14.5], [9.5, 14, 14.75], "satin_steel"),
    ]
    for x in (2, 11.5):
        outer = 2 if x == 2 else 13
        boxes.extend([Box([outer, 8, 12.5], [outer+1, 14, 14.5], "fabric"),
                      Box([x, 8, 12], [x+2.5, 14, 12.5], "fabric"),
                      Box([x, 11, 14.5], [x+2.5, 13, 15], "fabric")])
    for x in (2.75, 11.75):
        boxes.append(Box([x, 8, 3], [x+1.5, 8.625, 12], "black"))
    return boxes


# ------------------------------------------------------------------------------------------------ tables

def side_table():
    return [
        Box([3, 10, 3], [13, 11.5, 13], "wood"),
        Box([7, 1, 7], [9, 10, 9], "wood"),
        Box([4.5, 4.5, 4.5], [11.5, 5.25, 11.5], "wood"),
        Box([4.5, 0, 4.5], [11.5, 1, 11.5], "wood"),
    ]


def round_table():
    return [
        Box([0.5, 14, 0.5], [15.5, 16, 15.5], "wood"), Box([2, 13, 2], [14, 14, 14], "wood"),
        Box([6.5, 1, 6.5], [9.5, 13, 9.5], "wood"),
        Box([2, 0, 7], [14, 1, 9], "dark"), Box([7, 0, 2], [9, 1, 14], "dark"),
    ]


# ------------------------------------------------------------------------------------------------ bedroom

def crib():
    boxes = legs(1, 1, 15, 15, 13, "wood", 1.5) + [
        Box([2.5, 3, 2.5], [13.5, 4, 13.5], "wood"),
        Box([2.5, 4, 2.5], [13.5, 6, 13.5], "bedding"),
        Box([2.5, 11, 1.25], [13.5, 12, 2.25], "wood"), Box([2.5, 11, 13.75], [13.5, 12, 14.75], "wood"),
        Box([1.25, 11, 2.5], [2.25, 12, 13.5], "wood"), Box([13.75, 11, 2.5], [14.75, 12, 13.5], "wood"),
        Box([5, 6, 9], [9, 7.5, 12.5], "fabric"),
    ]
    for x in (3.5, 6, 8.5, 11):
        boxes.append(Box([x, 4, 1.5], [x + 0.75, 11, 2], "wood"))
        boxes.append(Box([x, 4, 14], [x + 0.75, 11, 14.5], "wood"))
        boxes.append(Box([1.5, 4, x], [2, 11, x + 0.75], "wood"))
        boxes.append(Box([14, 4, x], [14.5, 11, x + 0.75], "wood"))
    return boxes


def toy_box():
    return [
        Box([1, 0, 3], [15, 9, 14], "wood"),
        Box([0.75, 9, 2.75], [15.25, 10.5, 14.25], "wood"),
        Box([2, 2, 2.75], [14, 8, 3], "toys", fit=("north",)),
        Box([6.5, 7.5, 2.25], [9.5, 8.5, 2.75], "chrome"),
    ]


def vanity_table():
    return [
        Box([0, 10, 6], [16, 11.5, 16], "wood"),
        Box([0.5, 0, 6.5], [5.5, 10, 15.5], "wood"), Box([10.5, 0, 6.5], [15.5, 10, 15.5], "wood"),
        Box([1, 5.25, 6], [5, 9.5, 6.5], "wood"), Box([1, 0.75, 6], [5, 4.75, 6.5], "wood"),
        Box([11, 5.25, 6], [15, 9.5, 6.5], "wood"), Box([11, 0.75, 6], [15, 4.75, 6.5], "wood"),
        handle_h(2.25, 3.75, 7.25, zf=6), handle_h(2.25, 3.75, 2.5, zf=6),
        handle_h(12.25, 13.75, 7.25, zf=6), handle_h(12.25, 13.75, 2.5, zf=6),
        Box([3, 11.5, 14], [13, 24, 15], "wood"),
        Box([3.75, 12.25, 13.75], [12.25, 23.25, 14], "mirror", fit=("north",)),
        Box([1.5, 11.5, 8], [3, 14, 9.5], "porcelain"), Box([1.75, 14, 8.25], [2.75, 15, 9.25], "chrome"),
        Box([13, 11.5, 8.5], [14.5, 12.5, 10], "red_cover"),
    ]


def dressing_mirror():
    return [
        Box([2, 0, 6], [4, 1, 13], "wood"), Box([12, 0, 6], [14, 1, 13], "wood"),
        Box([2.5, 1, 9], [13.5, 30, 10.5], "wood"),
        Box([3.25, 1.75, 8.75], [12.75, 29.25, 9], "mirror", fit=("north",)),
    ]


def coat_rack():
    return [
        Box([5, 0, 5], [11, 1, 11], "wood"), Box([7.25, 1, 7.25], [8.75, 16, 8.75], "wood"),
        Box([4.5, 14, 7.5], [11.5, 15, 8.5], "wood"), Box([7.5, 14, 4.5], [8.5, 15, 11.5], "wood"),
        Box([4, 6, 6.5], [6.5, 14, 10], "blue_cover"), Box([9.5, 8, 6], [12, 14, 9.5], "red_cover"),
        Box([6, 16, 6], [10, 17.5, 10], "dark"), Box([5, 16, 5], [11, 16.5, 11], "dark"),
    ]


def shoe_rack():
    boxes = [
        Box([0.5, 0, 5], [1.5, 11, 15], "wood"), Box([14.5, 0, 5], [15.5, 11, 15], "wood"),
        Box([1.5, 0.5, 5], [14.5, 1.5, 15], "wood"), Box([1.5, 5, 5], [14.5, 6, 15], "wood"),
        Box([0.5, 10, 4.5], [15.5, 11, 15.5], "wood"), Box([1.5, 1.5, 14.5], [14.5, 10, 15], "wood"),
    ]
    for i, (x, tex) in enumerate(((2, "black"), (6, "red_cover"), (10, "blue_cover"))):
        for y in (1.5, 6):
            t = tex if y == 1.5 else ("black" if i == 2 else "porcelain")
            boxes.append(Box([x, y, 6], [x + 1.5, y + 1.5, 13], t))
            boxes.append(Box([x + 1.75, y, 6], [x + 3.25, y + 1.5, 13], t))
            boxes.append(Box([x, y + 1.5, 11], [x + 3.25, y + 3, 13], t))
    return boxes


def tall_bookcase():
    boxes = [
        Box([0, 0, 2], [1, 32, 16], "wood"), Box([15, 0, 2], [16, 32, 16], "wood"),
        Box([1, 0, 15], [15, 32, 16], "wood"),
        Box([-0.25, 31, 1.5], [16.25, 32, 16], "wood"),
    ]
    for y in (0, 7.5, 15.5, 23):
        boxes.append(Box([1, y, 2], [15, y + 1, 15], "wood"))
    for i, y in enumerate((1, 8.5, 16.5, 24)):
        boxes.append(Box([1, y, 4 + (i % 2)], [15, y + 6.5, 15], "books", faces={"up": None, "down": None}, fit=("north",)))
    return boxes


# ------------------------------------------------------------------------------------------------ kitchen

def kitchen_island():
    """Cupboard facing the cook, open shelf facing the seating area."""
    boxes = cabinet_doors() + [
        Box([0, 0, 2], [16, 1.5, 14], "black", skip=("up",)),
        Box([0, 1.5, 1.5], [16, 14, 9.5], "wood", {"north": "black"}, skip=("up",)),
        counter_slab([0, 14, 0], [16, 16, 16]),
        Box([0, 1.5, 9.5], [1, 14, 15.5], "wood", grain="y", skip=("north", "up")),
        Box([15, 1.5, 9.5], [16, 14, 15.5], "wood", grain="y", skip=("north", "up")),
    ]
    for y in (1.5, 7.25):
        boxes.append(Box([1, y, 9.5], [15, y+1, 15.5], "wood", skip=("west", "east", "north")))
    # Folded tea towels below, stacked plates and two canisters above.
    for i, fabric in enumerate(("blue_cover", "porcelain", "red_cover")):
        x = 1.75 + i*.25
        boxes.append(Box([x, 2.5+i, 10.25], [x+6, 3.5+i, 14.875], fabric, skip=("down",)))
    boxes.append(Box([8.875, 2.5, 10.125], [14.25, 6, 14.875], "woven_bin", fit=FACES, skip=("down",)))
    for i in range(3):
        boxes.append(Box([2, 8.25+i*.75, 10.25], [7, 9+i*.75, 14.75], "porcelain",
                         {"south": "plate_edge"}, fit=("south",), skip=("down",)))
    for x, top in ((8.25, 12.25), (11.75, 11.5)):
        boxes.append(Box([x, 8.25, 11], [x+2.5, top, 14.5], "porcelain", skip=("up", "down")))
        boxes.append(Box([x, top, 11], [x+2.5, top+.5, 14.5], "wood", skip=("down",)))
    return boxes


def coffee_machine():
    # Keep the original bounds and the material selected by each child model.
    # The smoked hopper uses one opaque shell, so there is no nested glass to sort.
    b = [
        Box([4.25, 0, 3.25], [11.75, .5, 12.75], "black", skip=("up",)),
        Box([4, .5, 3], [12, 1.25, 13], "finish", skip=("up",)),
        Box([4, 1.25, 3], [12, 1.5, 6.5], "chrome", {"up": "espresso_grid"}, fit=("up",), skip=("down", "south")),
        Box([4, 1.25, 6.5], [12, 6.75, 13], "finish", skip=("up", "down")),
        Box([4.75, 1.5, 6.25], [11.25, 6.75, 6.5], "black", {"north": "espresso_grid"},
            fit=("north",), skip=("up", "down", "south")),
        # Brass lip, enamel housing and inset instrument strip.
        Box([4, 6.75, 3.25], [12, 7, 13], "brass", skip=("up",)),
        Box([4, 7, 3.25], [12, 10.25, 13], "finish", skip=("up", "down")),
        Box([4.5, 7.25, 3], [11.5, 10, 3.25], "black", {"north": "espresso_panel"},
            fit=("north",), skip=("south",)),
        Box([4, 10.25, 3.25], [12, 10.5, 13], "chrome", skip=("down",)),
        Box([4.75, 10.5, 5], [11.25, 12, 12], "black",
            {side: "espresso_beans" for side in ("north", "south", "west", "east")},
            fit=FACES, skip=("up", "down")),
        Box([4.5, 12, 4.75], [11.5, 12.5, 12.25], "black"),
        # Group head, short handle and steam wand.
        Box([6.75, 6.25, 3.5], [9.25, 6.75, 5.75], "chrome", skip=("up",)),
        Box([7, 5.75, 3.75], [9, 6.25, 5.5], "brass", skip=("up",)),
        Box([7.5, 5.25, 4.25], [8.5, 5.75, 5], "black", skip=("up",)),
        Box([9.25, 6.25, 4], [10, 6.625, 4.75], "chrome", skip=("west", "east")),
        Box([10, 6, 3.875], [12, 6.75, 4.875], "black", skip=("up",)),
        Box([4.5, 6, 4], [5.5, 6.75, 5], "black", skip=("up",)),
        Box([4.75, 3, 4.25], [5.25, 6, 4.75], "chrome", skip=("up", "down")),
        Box([4.625, 2.5, 4.125], [5.375, 3, 4.875], "brass", skip=("up",)),
        # The drink is on the exposed upper face. Its UV includes a ceramic rim.
        Box([7, 1.5, 3.75], [9, 1.875, 5.75], "porcelain", skip=("down", "up")),
        Box([6.75, 1.875, 3.5], [9.25, 3.75, 6], "porcelain", {"up": "espresso_foam"}, fit=("up",)),
        Box([9.25, 2.125, 4.375], [10, 2.5, 5.125], "porcelain", skip=("west", "east")),
        Box([9.25, 3.125, 4.375], [10, 3.5, 5.125], "porcelain", skip=("west", "east")),
        Box([10, 2.125, 4.375], [10.375, 3.5, 5.125], "porcelain"),
    ]
    for x in (5, 10):
        b.append(Box([x, 7.75, 2.75], [x + 1, 8.75, 3], "chrome", skip=("south",)))
    return b



def kettle():
    # Keep the original bounds. All steps meet at their edges, including the open spout.
    parts = [
        Box([4.5, 0, 4.5], [11.5, .5, 11.5], "black"),
        Box([4.75, .5, 4.75], [11.25, .75, 11.25], "chrome", skip=("down",)),
        Box([5, .75, 5], [11, 1, 11], "black", skip=("up", "down")),
        Box([4.75, 1, 4.75], [11.25, 1.25, 11.25], "brass", skip=("up",)),
        Box([4.75, 1.25, 4.75], [11.25, 5.5, 11.25], "finish", skip=("down",)),
        Box([5, 5.5, 5], [11, 6, 11], "finish", skip=("down",)),
        Box([5.5, 6, 5.5], [10.5, 6.5, 10.5], "finish", skip=("down", "up")),
        # Lid and knob.
        Box([5.25, 6.5, 5.25], [10.75, 6.75, 10.75], "brass"),
        Box([5.5, 6.75, 5.5], [10.5, 7, 10.5], "black", skip=("down",)),
        Box([6, 7, 6], [10, 7.25, 10], "finish", skip=("down",)),
        Box([7.5, 7.25, 7.5], [8.5, 7.5, 8.5], "brass", skip=("down", "up")),
        Box([7, 7.5, 7], [9, 8, 9], "black"),
        # Short rising spout with a shaded mouth.
        Box([7, 3.75, 4], [9, 5.5, 4.75], "finish", skip=("south",)),
        Box([7.125, 4.5, 3.25], [8.875, 5.75, 4], "finish"),
        Box([7.125, 5, 2.5], [8.875, 6.25, 3.25], "chrome",
            {"up": "kettle_spout"}, fit=("up",)),
        # The grip is anchored to the body at both ends.
        Box([7.25, 1.75, 11.25], [8.75, 2.75, 11.75], "brass", skip=("north",)),
        Box([7.25, 4.5, 11.25], [8.75, 5.5, 11.75], "brass", skip=("north",)),
        Box([7.375, 1.75, 11.75], [8.625, 2.5, 13], "black", skip=("north",)),
        Box([7.375, 4.75, 11.75], [8.625, 5.5, 13], "black", skip=("north",)),
        Box([7.375, 2.5, 12.5], [8.625, 4.75, 13.5], "black"),
        Box([7.5, 5.5, 11.875], [8.5, 5.875, 12.875], "chrome", skip=("down",)),
    ]
    for face, x in (("west", 4.5), ("east", 11.25)):
        parts.append(Box([x, 1.75, 7.25], [x + .25, 5, 8.75], "black",
                         {face: "kettle_gauge"}, fit=(face,),
                         skip=("east" if face == "west" else "west",)))
    return parts


def blender():
    # Keep the existing footprint and the finish assigned by the three child models.
    parts = [
        Box([5.25, 0, 5.25], [10.75, .5, 10.75], "black", skip=("up",)),
        Box([5, .5, 5], [11, .75, 11], "brass", skip=("up",)),
        Box([5, .75, 5], [11, 3.25, 11], "finish", skip=("down", "up")),
        Box([5, 3.25, 5], [11, 3.5, 11], "chrome", skip=("down",)),
        Box([5.5, .875, 4.875], [10.5, 3.125, 5], "black",
            {"north": "blender_panel"}, fit=("north",), skip=("south",)),
        Box([7.375, 1.25, 4.75], [8.625, 2.5, 4.875], "chrome",
            {"north": "blender_dial"}, fit=("north",), skip=("south",)),
        Box([5.75, 3.5, 5.75], [10.25, 4, 10.25], "black", skip=("up", "down")),
        Box([5.5, 4, 5.5], [10.5, 4.5, 10.5], "chrome"),
    ]
    # Single outward faces on four separate panes. The fruit sits in the free space
    # inside the jug. No second transparent face to wash out the contents.
    panes = [
        ("north", [5.625, 4.5, 5.5], [10.375, 10.75, 5.625]),
        ("south", [5.625, 4.5, 10.375], [10.375, 10.75, 10.5]),
        ("west", [5.5, 4.5, 5.625], [5.625, 10.75, 10.375]),
        ("east", [10.375, 4.5, 5.625], [10.5, 10.75, 10.375]),
    ]
    for x in (5.5, 10.375):
        for z in (5.5, 10.375):
            parts.append(Box([x, 4.5, z], [x + .125, 10.75, z + .125], "chrome", skip=("up", "down")))
    for side, start, end in panes:
        parts.append(Box(start, end, "blender_glass", fit=(side,),
                         skip=tuple(face for face in FACES if face != side)))
    parts += [
        Box([5.75, 4.5, 5.75], [10.25, 7.25, 10.25], "blender_mix", fit=FACES, skip=("down",)),
        Box([6, 7.25, 6], [7.75, 8.75, 7.75], "blender_berry", fit=FACES, skip=("down",)),
        Box([8, 7.25, 5.875], [9.875, 8.25, 7.75], "blender_mango", fit=FACES, skip=("down",)),
        Box([6.25, 7.25, 8], [8, 8.25, 9.75], "blender_mango", fit=FACES, skip=("down",)),
        Box([8.25, 7.25, 8], [10, 9, 9.75], "blender_berry", fit=FACES, skip=("down",)),
        # Grip, lower bracket and upper bracket.
        Box([10.5, 5.875, 7.375], [11.375, 6.5, 8.625], "chrome", skip=("east",)),
        Box([10.5, 9.5, 7.375], [11.375, 10.125, 8.625], "chrome", skip=("east",)),
        Box([11.375, 5.875, 7.375], [12, 10.125, 8.625], "black"),
        # Pouring lip, sealed lid and centre cap.
        Box([5, 10.125, 7.25], [5.5, 10.75, 8.75], "chrome", skip=("east",)),
        Box([5.25, 10.75, 5.25], [10.75, 11, 10.75], "brass", skip=("up",)),
        Box([5.25, 11, 5.25], [10.75, 11.5, 10.75], "black", skip=("down",)),
        Box([6, 11.5, 6], [10, 11.75, 10], "finish", skip=("down",)),
        Box([7, 11.75, 7], [9, 12, 9], "black", skip=("down",)),
    ]
    return parts



def fruit_bowl():
    """A hollow ceramic dish. The fruit is solid geometry, including the view from below."""
    boxes = []

    def dish(lo, hi, y, top, corner):
        # Three adjoining strips leave a step at each corner.
        boxes.append(Box([lo, y, lo+corner], [hi, top, hi-corner], "porcelain"))
        for z in (lo, hi-corner):
            boxes.append(Box([lo+corner, y, z], [hi-corner, top, z+corner], "porcelain"))

    dish(5.5, 10.5, 0, .5, 1)
    dish(4.75, 11.25, .5, 1, 1.125)
    dish(4, 12, 1, 1.5, .5)
    for x in (4, 11.5):
        for z in (4, 11.5):
            boxes.append(Box([x, 1.25, z], [x+.5, 1.5, z+.5], "porcelain"))

    def edge(x, z, width, depth):
        sides = ("north", "south", "east", "west")
        boxes.append(Box([x, 1.5, z], [x+width, 3, z+depth], "porcelain",
                         faces={face: "bowl_glaze" for face in sides}, fit=sides))

    for outside in (3, 12):
        edge(5.75, outside, 4.5, 1)
        edge(outside, 5.75, 1, 4.5)
    for side in (3.5, 11.5):
        for start in (4.5, 10.25):
            edge(start, side, 1.25, 1)
            edge(side, start, 1, 1.25)
    for x in (4, 11.5):
        for z in (4, 11.5):
            edge(x, z, .5, .5)

    def piece(a, b, slot, skip=()):
        # Each patch stays inside its own atlas cell on every face.
        u, v = 4*(slot % 4), 4*(slot // 4)
        uv = {side: [u, v, u+4, v+4] for side in FACES}
        uv["up"] = [u+.5, v+.5, u+3.5, v+1.5]
        boxes.append(Box(a, b, "orchard", uv=uv, skip=skip))

    def fruit(x, z, width, depth, crown, slot):
        left, right = x-width/2, x+width/2
        front, back = z-depth/2, z+depth/2
        piece([left+.375, 1.5, front+.375], [right-.375, 2.375, back-.375], slot, ("down", "up"))
        piece([left, 2.375, front+.375], [right, crown, back-.375], slot)
        for start in (front, back-.375):
            piece([left+.375, 2.375, start], [right-.375, crown, start+.375], slot)
        piece([left+.375, crown, front+.375], [right-.375, crown+.5, back-.375], slot, ("down",))

    # Red and green apples, their short stems, and two leaves pointing outwards.
    fruit(9.75, 7.625, 3.5, 3.25, 4.75, 0)
    fruit(6.25, 7.625, 3.25, 3.25, 4.5, 1)
    for x, y, start in ((9.75, 5.25, 10), (6.25, 5, 4.75)):
        piece([x-.25, y, 7.375], [x+.25, y+.875, 7.875], 5, ("down",))
        piece([start, y+.375, 7.125], [start+1.25, y+.75, 8.125], 4)
    fruit(8, 10.625, 3.75, 2.75, 5, 2)
    piece([7.75, 5.5, 10.375], [8.25, 5.75, 10.875], 4, ("down",))

    # The banana curves up from the front of the dish. Its peel and tips are separate.
    piece([6.5, 1.5, 4.5], [9.5, 3.875, 6], 3, ("down",))
    for x in (5.5, 9.5):
        piece([x, 2.75, 4.5], [x+1, 4.25, 6], 3)
    piece([4.75, 3.625, 4.75], [5.5, 4.875, 5.75], 3)
    piece([4.75, 4.875, 4.75], [5.25, 5.25, 5.75], 5, ("down",))
    piece([10.5, 3.625, 4.75], [11.25, 4.625, 5.75], 3)
    piece([11.25, 4, 5], [11.625, 4.625, 5.5], 5)
    return boxes


def spice_rack():
    boxes = [
        Box([1, 2.5, 15], [15, 14, 16], "wood"),
        Box([1, 2.5, 11.5], [15, 3.5, 15], "wood", skip=("south",)),
        Box([1, 8.25, 11.5], [15, 9.25, 15], "wood", skip=("south",)),
    ]
    for x in (1, 14.25):
        for y, top in ((3.5, 8.25), (9.25, 14)):
            boxes.append(Box([x, y, 11.5], [x+.75, top, 15], "wood", grain="y", skip=("south", "down")))
    for row, y in enumerate((3.5, 9.25)):
        for i in range(4):
            x = 2.125 + 3*i
            h = 3.25 if (i+row) % 3 else 3.625
            u, v = 4*i, 8*row
            crop = [u, v, u+4, v+8]
            boxes.append(Box([x, y, 12.125], [x+2.625, y+h, 14.75], "spices",
                             skip=("up", "down"), uv={d: crop for d in ("north","south","west","east")}))
            boxes.append(Box([x, y+h, 12.125], [x+2.625, y+h+.625, 14.75], "black", skip=("down",)))
        boxes.append(Box([1.75, y+.375, 11.5], [14.25, y+.75, 11.875], "brass", skip=("east","west")))
    return boxes


def built_in_oven():
    return oven_parts(True)


def dishwasher():
    return [
        Box([0, 0, 1.25], [16, 14, 16], "finish", skip=("up",)),
        counter_slab([0, 14, 0], [16, 16, 16]),
        Box([.375, .25, 1], [15.625, 1.375, 1.25], "black",
            {"north": "appliance_vent"}, fit=("north",), skip=("south",)),
        Box([0, 1.5, .75], [16, 14, 1.25], "black", skip=("south", "up")),
        Box([.125, 1.625, .5], [15.875, 11.5, .75], "finish", skip=("south",)),
        Box([.125, 11.625, .5], [15.875, 13.875, .75], "finish", skip=("south",)),
        Box([1, 12, .25], [15, 13.5, .5], "black",
            {"north": "wash_controls"}, fit=("north",), skip=("south",)),
        Box([4, 9.375, .375], [12, 10.875, .5], "black", skip=("south",)),
        Box([3.75, 10.375, 0], [12.25, 11, .375], "chrome"),
        Box([1.5, 2.5, .375], [3.125, 4.625, .5], "steel",
            {"north": "wash_badge"}, fit=("north",), skip=("south",)),
    ]


def kitchen_trash():
    return [
        Box([3.5, 0.5, 4], [12.5, 14, 12], "finish"),
        Box([4, 0, 4.5], [12, 0.5, 11.5], "black"),
        Box([3.25, 14, 3.75], [12.75, 15, 12.25], "finish"),
        Box([7, 15, 7.5], [9, 15.5, 8.5], "chrome"),
        Box([6, 0, 2.5], [10, 1, 4], "black"),
    ]


# ------------------------------------------------------------------------------------------------ bathroom

def bath_mat():
    return [
        Box([1.5, 0, 3], [14.5, 0.5, 13], "fabric"),
        Box([2, 0.5, 3.5], [14, 0.6, 12.5], "bedding", skip=ONLY_UP),
        Box([3, 0.6, 4.5], [13, 0.65, 11.5], "fabric", skip=ONLY_UP),
    ]


def toilet_paper():
    return [
        Box([6, 8, 14.5], [10, 9, 16], "chrome"),
        Box([5, 4.5, 11.5], [11, 9.5, 14.5], "paper"),
        Box([5.5, 1.5, 11.25], [10.5, 5, 11.5], "paper"),
        Box([4.5, 6.5, 12.5], [5, 7.5, 16], "chrome"), Box([11, 6.5, 12.5], [11.5, 7.5, 16], "chrome"),
    ]


def bathroom_cabinet():
    return [
        Box([2, 2, 11], [14, 15, 16], "white"),
        Box([2.5, 2.5, 10.75], [13.5, 14.5, 11], "mirror", fit=("north",)),
        Box([12.25, 7, 10.25], [12.75, 10, 10.75], "chrome"),
        Box([2, 1, 11.5], [14, 2, 16], "white"),
    ]


def dryer():
    return [
        Box([0, 0, 1], [16, 16, 16], "porcelain"),
        Box([0.25, 12.5, 0.5], [15.75, 15.75, 1], "black"),
        Box([1.5, 0.5, 0.5], [14.5, 12, 1], "washer", fit=("north",)),
        Box([12, 13.5, 0.25], [14, 14.75, 0.5], "chrome"),
    ]


def laundry_basket():
    return [
        Box([3, 0, 3], [13, 10, 13], "wicker", faces={"up": None}),
        Box([2.75, 9.5, 2.75], [13.25, 10.5, 13.25], "wicker", faces={"up": None, "down": None}),
        Box([3.5, 6, 3.5], [12.5, 10.75, 12.5], "clothes", skip=ONLY_UP),
        Box([5.5, 10.5, 2.5], [10.5, 11, 3], "wicker"), Box([5.5, 10.5, 13], [10.5, 11, 13.5], "wicker"),
    ]


# ------------------------------------------------------------------------------------------------ electronics

def radio(on):
    return [
        Box([3, 0, 6], [13, 8, 11], "wood"),
        Box([3.5, 0.75, 5.75], [12.5, 7.25, 6], "radio", fit=("north",), glow=("north",) if on else ()),
        Box([4, 8, 8], [12, 9, 9], "black"),
        Box([11.5, 8, 9.5], [12, 15, 10], "chrome", rot=("z", 22.5, [11.75, 8, 9.75])),
        Box([3.5, 0, 6.5], [4.5, 0.5, 10.5], "black"), Box([11.5, 0, 6.5], [12.5, 0.5, 10.5], "black"),
    ]


def game_console():
    return [
        Box([3.5, 0, 6.5], [12.5, 2.5, 12], "black", faces={"up": "console"}),
        Box([3.25, 0.5, 6.25], [12.75, 1, 6.5], "pc_on", glow=("north",)),
        Box([4.5, 0, 2.5], [9.5, 0.8, 4.5], "black"), Box([4, 0, 3], [5, 0.8, 5], "black"),
        Box([9, 0, 3], [10, 0.8, 5], "black"),
        Box([10.5, 0, 2], [13.5, 0.7, 4.5], "black"),
    ]


def tv_stand():
    # Keep the top flush with the next block. The TV can rest on it without a gap.
    boxes = [
        Box([0,14.5,1], [16,16,16], "wood"),
        Box([0,1.75,1.5], [16,3,16], "wood"),
        Box([0,3,7], [16,14.5,16], "wood", {"north":"black"}, skip=("up","down")),
        Box([5,3,6.625], [11,14.5,7], "black", skip=("up","down","south")),
        Box([5,8,1.75], [11,8.75,6.625], "wood", skip=("west","east","south")),
        Box([5.375,8.75,2.125], [10.625,11.125,6], "black", {"north":"stereo_face"},
            fit=("north",), skip=("down",)),
    ]
    for x in (0,11):
        boxes.append(Box([x,3,2.25], [x+5,14.5,7], "wood", {"north":"walnut"}, skip=("up","down","south")))
        for i in range(5):
            u = x + .125 + i
            boxes.append(Box([u,3.25,1.625], [u+.75,14.25,2.25], "wood", grain="y", skip=("south",)))
        for z in (2.125,12.75):
            leg = x+1 if x==0 else x+2.375
            boxes.append(Box([leg,0,z], [leg+1.625,1.75,z+1.625], "black", skip=("up",)))
    for x in (4.25,11.25):
        boxes.append(Box([x,7.25,1.125], [x+.5,10.25,1.625], "brass", skip=("south",)))
    for i, h in enumerate((3.75, 4.25, 3.875, 3.25)):
        x = 5.5+i*1.25
        boxes.append(Box([x,3,2.375], [x+1.125,3+h,5.875], "walnut",
                         {"north":"recipe_books","up":"paper"},
                         uv={"north":[4*i,0,4*i+4,16]}, skip=("down",)))
    return boxes


def arcade_machine():
    return [
        Box([1, 0, 3], [15, 14, 16], "finish"),
        Box([1, 0, 2.5], [15, 1, 3], "black"),
        Box([6, 4, 2.5], [10, 9, 3], "chrome"), Box([7.5, 6, 2.25], [8.5, 7.5, 2.5], "black"),
        Box([1, 14, 0.5], [15, 16, 8], "black"),
        Box([4, 16, 3], [5, 18, 4], "black"), Box([3.5, 18, 2.5], [5.5, 19.5, 4.5], "red_cover"),
        Box([8, 16, 3], [9, 16.5, 4], "yellow_cover"), Box([10, 16, 3], [11, 16.5, 4], "blue_cover"),
        Box([12, 16, 3], [13, 16.5, 4], "red_cover"),
        Box([1, 16, 7], [15, 30, 16], "finish"),
        Box([1, 16, 6], [2, 27, 7], "finish"), Box([14, 16, 6], [15, 27, 7], "finish"),
        Box([2.5, 17.5, 6.75], [13.5, 26.5, 7], "arcade", fit=("north",), glow=("north",)),
        Box([1, 27, 3.5], [15, 30.5, 7], "black"),
        Box([1.5, 27.5, 3.25], [14.5, 30, 3.5], "glow", fit=("north",), glow=("north",)),
        Box([0.5, 30.5, 3], [15.5, 32, 16], "finish"),
    ]


def server_rack():
    return [
        Box([1, 0, 1], [15, 31, 16], "black"),
        Box([0.75, 31, 0.75], [15.25, 32, 16], "black"),
        Box([1.5, 1, 0.75], [14.5, 30, 1], "server", fit=("north",), glow=("north",)),
        Box([13.25, 12, 0.25], [13.75, 20, 0.75], "chrome"),
    ]


# ------------------------------------------------------------------------------------------------ lighting

def chandelier(on):
    boxes = [
        Box([7.5, 12, 7.5], [8.5, 16, 8.5], "brass"), Box([6, 15.25, 6], [10, 16, 10], "brass"),
        Box([6.5, 8, 6.5], [9.5, 12, 9.5], "brass"),
        Box([1.5, 8.5, 7.5], [14.5, 9.5, 8.5], "brass"), Box([7.5, 8.5, 1.5], [8.5, 9.5, 14.5], "brass"),
        Box([7, 6.5, 7], [9, 8, 9], "brass"),
    ]
    for (x, z) in ((2, 8), (14, 8), (8, 2), (8, 14)):
        boxes.append(Box([x - 1.25, 9.5, z - 1.25], [x + 1.25, 10, z + 1.25], "brass"))
        boxes.append(Box([x - 0.5, 10, z - 0.5], [x + 0.5, 12, z + 0.5], "candle"))
        boxes.append(bulb([x - 0.4, 12, z - 0.4], [x + 0.4, 13.2, z + 0.4], on))
    return boxes


def candle_holder(on):
    return [
        Box([5, 0, 5], [11, 1, 11], "brass"), Box([7.5, 1, 7.5], [8.5, 5, 8.5], "brass"),
        Box([6.5, 5, 6.5], [9.5, 6, 9.5], "brass"),
        Box([7, 6, 7], [9, 11, 9], "candle"),
        Box([7.5, 11, 7.5], [8.5, 12.5, 8.5], "glow", glow=FACES) if on else Box([7.85, 11, 7.85], [8.15, 11.75, 8.15], "black"),
        Box([10.75, 3, 7.5], [12.5, 4, 8.5], "brass"), Box([11.5, 4, 7.5], [12.5, 6, 8.5], "brass"),
    ]


def garden_lamp(on):
    return [
        Box([6, 0, 6], [10, 1, 10], "finish"), Box([7.25, 1, 7.25], [8.75, 12, 8.75], "finish"),
        Box([6, 11.5, 6], [10, 12, 10], "finish"),
        Box([5.5, 12, 5.5], [10.5, 15, 10.5], "glass"),
        bulb([6.75, 12.25, 6.75], [9.25, 14.5, 9.25], on),
        Box([5, 15, 5], [11, 16, 11], "finish"), Box([7, 16, 7], [9, 16.75, 9], "finish"),
    ]


# ------------------------------------------------------------------------------------------------ decor

def vase():
    return [
        Box([5, 0, 5], [11, 1, 11], "finish"), Box([4, 1, 4], [12, 7, 12], "finish"),
        Box([5, 7, 5], [11, 9, 11], "finish"), Box([6, 9, 6], [10, 12, 10], "finish"),
        Box([5.5, 12, 5.5], [10.5, 13, 10.5], "finish", faces={"up": "soil"}),
        Box([2, 11, 8], [14, 22, 8], "flowers", skip=ONLY_NS, fit=("north", "south"), rot=("y", 45, [8, 8, 8])),
        Box([8, 11, 2], [8, 22, 14], "flowers", skip=ONLY_EW, fit=("east", "west"), rot=("y", 45, [8, 8, 8])),
    ]


def globe():
    tilt = ("z", 22.5, [8, 8, 8])
    return [
        Box([5, 0, 5], [11, 1, 11], "wood"), Box([7.5, 1, 7.5], [8.5, 3, 8.5], "brass"),
        Box([4, 4.5, 4], [12, 11.5, 12], "globe", fit=FACES, rot=tilt),
        Box([5, 3.5, 5], [11, 12.5, 11], "globe", fit=("up", "down"), rot=tilt),
        Box([7.5, 2.5, 3], [8.5, 13.5, 3.5], "brass", rot=tilt), Box([7.5, 2.5, 12.5], [8.5, 13.5, 13], "brass", rot=tilt),
        Box([7.5, 13, 3.5], [8.5, 13.5, 12.5], "brass", rot=tilt), Box([7.5, 2.5, 3.5], [8.5, 3, 12.5], "brass", rot=tilt),
    ]


def photo_frames():
    lean = ("x", 22.5, [8, 0, 8])
    turned = ("y", -22.5, [11, 0, 8])
    return [
        Box([2.5, 0, 7.5], [8, 7, 8.5], "wood", rot=lean),
        Box([3, 0.5, 7.25], [7.5, 6.5, 7.5], "photos", fit=("north",), skip=ONLY_NS, rot=lean),
        Box([9, 0, 8], [13.5, 5, 9], "dark", rot=turned),
        Box([9.5, 0.5, 7.75], [13, 4.5, 8], "art", fit=("north",), skip=ONLY_NS, rot=turned),
    ]


def book_stack():
    return [
        Box([4, 0, 4], [12, 1.75, 11], "red_cover", faces={"west": "books", "east": "books"}),
        Box([4.25, 1.75, 4.5], [11.5, 3.25, 10.5], "blue_cover", faces={"west": "books"}),
        Box([4.5, 3.25, 4], [11, 4.75, 11], "green_cover", faces={"east": "books"}, rot=("y", 22.5, [8, 4, 8])),
        Box([5.5, 4.75, 5.5], [10.5, 5.25, 9.5], "paper", rot=("y", 22.5, [8, 4, 8])),
        Box([6.5, 5.25, 6.5], [9, 6.25, 8], "porcelain"),
    ]


def aquarium(on):
    return [
        Box([0, 0, 2], [16, 7.5, 14], "dark"),
        Box([0.5, 7.5, 2.5], [15.5, 15.5, 13.5], "aquarium", fit=("north", "south", "east", "west"),
            faces={"up": "water", "down": None}, glow=("north", "south", "east", "west") if on else ()),
        Box([0, 7.5, 2], [16, 16, 14], "glass", faces={"up": None}),
        Box([0, 15.5, 2], [16, 16.5, 14], "black", faces={"down": None}),
        Box([3, 15.4, 3], [13, 15.5, 13], "glow" if on else "bulb_off", skip=("up", "north", "south", "east", "west"),
            glow=("down",) if on else ()),
    ]


def fireplace(on):
    boxes = [
        Box([0, 0, 2], [3, 13, 16], "brick"), Box([13, 0, 2], [16, 13, 16], "brick"),
        Box([3, 9, 2], [13, 13, 16], "brick"), Box([3, 0, 13], [13, 9, 16], "brick"),
        Box([0, 0, 0], [16, 1, 2], "stone"), Box([3, 0, 2], [13, 1, 13], "stone"),
        Box([-0.5, 13, 1], [16.5, 14.5, 16], "dark"),
        Box([2, 14.5, 5], [14, 16, 16], "brick"),
        Box([4, 1, 6], [12, 2.5, 7.5], "dark"), Box([5, 1, 8.5], [11, 2.5, 10], "dark"),
        Box([3.5, 2.5, 6.5], [12.5, 2.55, 10], "coals_on" if on else "coals", skip=ONLY_UP, glow=("up",) if on else ()),
        Box([3, 1, 2.5], [13, 9, 2.75], "grate", skip=ONLY_NS),
    ]
    if on:
        boxes.append(Box([3.5, 1.5, 8], [12.5, 8.5, 8], "flames", skip=ONLY_NS, fit=("north", "south"), glow=("north", "south")))
        boxes.append(Box([8, 1.5, 4], [8, 8.5, 12], "flames", skip=ONLY_EW, fit=("east", "west"), glow=("east", "west")))
    return boxes


def grandfather_clock():
    return [
        Box([2, 0, 4], [14, 3, 15], "dark"),
        Box([3, 3, 5], [13, 22, 14], "wood"),
        Box([5, 6, 4.75], [11, 19, 5], "glass"),
        Box([7.5, 9, 5.5], [8.5, 19, 6], "brass"), Box([6.5, 7.5, 5.25], [9.5, 10, 6], "brass"),
        Box([2, 22, 4], [14, 30, 15], "wood"),
        Box([3.5, 23, 3.75], [12.5, 29, 4], "clock", fit=("north",)),
        Box([1.5, 30, 3.5], [14.5, 31, 15.5], "dark"), Box([4, 31, 4], [12, 32, 15], "dark"),
    ]


def wall_calendar():
    return [
        Box([3.5, 2, 15.25], [12.5, 13, 16], "paper", faces={"north": "calendar"}, fit=("north",)),
        Box([7.5, 13, 15.5], [8.5, 14, 16], "chrome"),
    ]


def wall_shelf():
    boxes = [Box([0, 6, 10], [16, 7, 16], "wood")]
    for x in (1.5, 13.5):
        boxes.extend((
            Box([x, 3, 15], [x+1, 6, 16], "black", skip=("up",)),
            Box([x, 5.375, 10.375], [x+1, 6, 15], "black", skip=("up","south")),
            Box([x+.125, 4.25, 13.625], [x+.875, 5.375, 15], "brass", skip=("up","south")),
        ))
    for i, (height, z) in enumerate(((5, 11.125), (6.5, 11.25), (5.875, 11), (4.75, 11.375))):
        x = 1.125 + i*1.5
        uv = [4*i, 0, 4*i+4, 16]
        boxes.append(Box([x, 7, z], [x+1.5, 7+height, 15], "recipe_books",
                         {"up": "paper"}, skip=("down",),
                         uv={side:uv for side in ("north","south","east","west")}))
    boxes += [
        Box([10, 7, 11.5], [13.5, 9.5, 15], "pot", skip=("up","down")),
        Box([9.75, 9.5, 11.25], [13.75, 10.25, 15.25], "pot", {"up":"soil"}),
        Box([11.375, 10.25, 12.875], [12.125, 12.5, 13.625], "green_cover", skip=("down",)),
        Box([10, 12.5, 11.75], [13.5, 14.875, 14.75], "shelf_leaves", fit=FACES),
        Box([8.5, 11.25, 11.5], [10, 13.375, 14.625], "shelf_leaves", fit=FACES),
        Box([13.5, 11.5, 11.25], [15, 13.125, 14], "shelf_leaves", fit=FACES),
        Box([9.5, 10.75, 10.375], [12.75, 12.5, 11.5], "shelf_leaves", fit=FACES),
        Box([10.25, 9.25, 10.125], [11.5, 10.75, 11.125], "shelf_leaves", fit=FACES),
    ]
    return boxes


def statue():
    return [
        Box([3, 0, 3], [13, 1, 13], "marble"), Box([3.5, 1, 3.5], [12.5, 6, 12.5], "marble"),
        Box([3, 6, 3], [13, 6.75, 13], "marble"),
        Box([4, 6.75, 6], [12, 10.5, 10], "marble"), Box([6.5, 10.5, 6.5], [9.5, 11.5, 9.5], "marble"),
        Box([5.5, 11.5, 5.5], [10.5, 16.5, 10.5], "marble"), Box([7.5, 13, 5], [8.5, 14.5, 5.5], "marble"),
    ]


# ------------------------------------------------------------------------------------------------ office

def safe():
    return [
        Box([1, 1, 1], [15, 15, 16], "steel"),
        Box([1.5, 0, 1.5], [3, 1, 3], "black"), Box([13, 0, 1.5], [14.5, 1, 3], "black"),
        Box([1.5, 0, 14], [3, 1, 15.5], "black"), Box([13, 0, 14], [14.5, 1, 15.5], "black"),
        Box([2, 2, 0.5], [14, 14, 1], "safe", fit=("north",)),
        Box([11, 6.5, 0], [12, 9.5, 0.5], "chrome"),
    ]


def shredder():
    return [
        Box([3, 0, 4], [13, 11, 12], "black"),
        Box([4, 1, 3.75], [12, 9, 4], "glass"),
        Box([4.5, 1, 4.5], [11.5, 6, 11.5], "paper"),
        Box([2.5, 11, 3.5], [13.5, 14, 12.5], "steel"),
        Box([4, 14, 7.5], [12, 14.05, 8.5], "black", skip=ONLY_UP),
        Box([5, 14, 7.75], [11, 16, 8.25], "paper"),
        Box([11.5, 12, 3.25], [12.5, 13, 3.5], "pc_on", glow=("north",)),
    ]


def drafting_table():
    tilt = ("x", 22.5, [8, 13.5, 8])
    return legs(1.5, 2.5, 14.5, 14, 13, "wood", 1.5) + [
        Box([1.5, 4, 7.25], [14.5, 5, 8.75], "wood"),
        Box([0.5, 13, 1], [15.5, 14.5, 15], "wood", rot=tilt),
        Box([2, 14.5, 3], [14, 14.6, 13], "blueprint", skip=ONLY_UP, fit=("up",), rot=tilt),
        Box([1, 14.5, 1.5], [15, 15.25, 2.5], "chrome", rot=tilt),
        Box([11, 14.6, 9], [13.5, 14.9, 12], "dark", rot=tilt),
    ]


def corkboard():
    return [
        Box([0, 2, 15], [16, 15, 16], "wood"),
        Box([0.75, 2.75, 14.75], [15.25, 14.25, 15], "cork", fit=("north",)),
    ]


# ------------------------------------------------------------------------------------------------ shop

def vending_machine():
    # Keep every cuboid inside the footprint so banks of machines meet cleanly.
    boxes = [
        Box([.375, 0, 1], [15.625, .75, 15.625], "rubber"),
        Box([0, .75, 1], [16, 8, 16], "finish"),
        Box([0, 8, 7], [16, 28.5, 16], "finish"),
        Box([0, 8, 1], [1, 28.5, 7], "finish"),
        Box([11.5, 8, 1], [16, 28.5, 7], "finish"),
        Box([1, 8, 6.75], [11.5, 28.5, 7], "black"),
        Box([0, 28.5, 1], [16, 31.5, 16], "finish"),
        Box([0, 31.5, .5], [16, 32, 16], "black"),
        Box([.625, 28.75, .75], [15.375, 31.25, 1], "black",
            faces={"north": "machine_marquee"}, fit=("north",), glow=("north",)),
        # Glazed window with an inset light and a continuous reflected streak.
        shop_pane([1, 8, 1], [11.5, 28.5, 1.25], "north"),
        Box([1, 28, 1.25], [11.5, 28.5, 6.75], "glow", glow=("north", "down")),
        # Payment controls, card reader, selection keypad and change return.
        Box([11.875, 9.5, .5], [15.625, 27.5, 1], "black"),
        Box([12.25, 24.375, .25], [15.25, 26.75, .5], "vend_screen", fit=("north",), glow=("north",)),
        Box([12.5, 21.75, .25], [15, 23.625, .5], "satin_steel"),
        Box([12.75, 22.25, 0], [14.75, 22.875, .25], "rubber"),
        Box([12.375, 14.5, .25], [15.125, 21, .5], "vend_pad", fit=("north",)),
        Box([13.25, 11, .125], [14.25, 13.25, .5], "satin_steel"),
        # Recessed flap with a front lip and two sides.
        Box([1, 2.75, .75], [11.5, 7.25, 1], "black"),
        Box([1.5, 3.75, .625], [11, 6.75, .75], "rubber"),
        Box([1.5, 3, 0], [11, 3.5, .75], "satin_steel"),
        Box([1.5, 6.25, .125], [11, 7, .625], "steel"),
        Box([12.25, 2, .75], [15.25, 6, 1], "office_vents", fit=("north",)),
    ]
    for x in (1, 11):
        boxes.append(Box([x, 3, 0], [x+.5, 7, .75], "black"))
    for row, y in enumerate((8, 14.5, 21)):
        boxes.append(Box([1, y, 1.25], [11.5, y+1, 6.75], "black",
                         faces={"north": "slot_codes"}, uv={"north": [0, 4*row, 16, 4*row+4]}))
        for col in range(3):
            x = 1.5 + 3.375*col
            boxes.append(market_pack([x, y+1, 2.125], [x+2.75, y+5.25, 6],
                                     (row*3+col) % 4, "market_snacks", lit=True))
    return boxes


def gumball_machine():
    boxes = [
        Box([4.75, 0, 4.75], [11.25, .375, 11.25], "rubber"),
        Box([4.5, .375, 4.5], [11.5, 1, 11.5], "finish"),
        Box([5, 1, 5], [11, 6.5, 11], "finish"),
        Box([4.625, 6.5, 4.625], [11.375, 7, 11.375], "satin_steel"),
        Box([6.125, 3.375, 4.75], [9.875, 6, 5], "satin_steel"),
        Box([7, 4, 4.625], [9, 5.5, 4.75], "black"),
        Box([6.625, 4.5, 4.5], [9.375, 5, 4.625], "brass"),
        Box([6.5, 1.5, 4.625], [9.5, 3.125, 5], "rubber"),
        Box([6.25, 1.25, 4.5], [9.75, 1.5, 5], "satin_steel"),
        # A separate candy core leaves clear space at the top and around all four panes.
        Box([5.125, 7, 5.125], [10.875, 11.875, 10.875], "candy_mix", fit=FACES),
        shop_pane([4.5, 7, 4.5], [11.5, 13.875, 4.75], "north"),
        shop_pane([4.5, 7, 11.25], [11.5, 13.875, 11.5], "south"),
        shop_pane([4.5, 7, 4.75], [4.75, 13.875, 11.25], "west"),
        shop_pane([11.25, 7, 4.75], [11.5, 13.875, 11.25], "east"),
        Box([4.5, 13.875, 4.5], [11.5, 14.25, 11.5], "satin_steel"),
        Box([5, 14.25, 5], [11, 14.875, 11], "finish"),
        Box([6, 14.875, 6], [10, 15.25, 10], "finish"),
        Box([7.5, 15.25, 7.5], [8.5, 15.5, 8.5], "brass"),
    ]
    for x, z, col in ((5.5, 5.25, "finish_red"), (7.375, 5.75, "yellow_cover"),
                      (9.25, 5.25, "green_cover"), (6.25, 8, "blue_cover"),
                      (8.5, 8.5, "finish_red")):
        boxes.append(Box([x, 11.875, z], [x+1.25, 13.125, z+1.25], col))
    return boxes


def shopping_cart():
    # Thin cutout panels provide the open wire grid without hundreds of individual bars.
    boxes = [
        Box([2, 5.625, 1], [14, 6, 13], "satin_steel"),
        Box([2, 6, .75], [14, 12, 1], "basket_mesh", fit=("north", "south"), skip=ONLY_NS),
        Box([2, 6, 12.5], [14, 12, 12.75], "basket_mesh", fit=("north", "south"), skip=ONLY_NS),
        Box([1.5, 12, .5], [14.5, 12.5, 1.125], "satin_steel"),
        Box([1.5, 12, 12.375], [14.5, 12.5, 13], "satin_steel"),
        Box([3.5, 11, 9], [12.5, 11.375, 12.5], "finish_red"),
        Box([3.5, 11.375, 9], [12.5, 11.875, 9.375], "black"),
        Box([1.5, 13, 14.5], [14.5, 14, 15.5], "finish_red"),
        Box([3, 2.375, 2], [13, 2.875, 2.75], "satin_steel"),
        Box([3, 2.375, 12], [13, 2.875, 12.75], "satin_steel"),
    ]
    for x in (1.5, 14):
        boxes.append(Box([x, 6, 1], [x+.5, 12, 12.5], "basket_mesh",
                         fit=("west", "east"), skip=ONLY_EW))
        boxes.append(Box([x, 12, 1.125], [x+.5, 12.5, 12.375], "satin_steel"))
        for z in (.5, 12.5):
            boxes.append(Box([x, 5.875, z], [x+.5, 12, z+.5], "satin_steel"))
    for x in (2.25, 13):
        boxes.append(Box([x, 2.375, 1.5], [x+.75, 3, 13.25], "satin_steel"))
        boxes.append(Box([x, 3, 10.375], [x+.75, 5.625, 12.75], "steel"))
        boxes.append(Box([x, 3, 2.25], [x+.75, 5.625, 3.25], "satin_steel"))
        boxes.append(Box([x, 11.5, 13], [x+.75, 13.75, 14.5], "satin_steel"))
        for z in (2.375, 12.25):
            boxes.extend([Box([x-.125, 0, z-1], [x+.875, 1.875, z+1], "rubber"),
                          Box([x, 1.875, z-.375], [x+.75, 2.375, z+.375], "steel"),
                          Box([x-.25, .5, z-.5], [x-.125, 1.375, z+.5], "satin_steel"),
                          Box([x+.875, .5, z-.5], [x+1, 1.375, z+.5], "satin_steel")])
    return boxes


def magazine_rack():
    tilt = ("x", -22.5, [8, 1, 6])
    return [
        Box([2, 0, 3], [14, 1, 13], "chrome"),
        Box([2, 1, 10], [2.75, 15, 11], "chrome"), Box([13.25, 1, 10], [14, 15, 11], "chrome"),
        Box([2.75, 1, 5], [13.25, 9, 6.5], "magazines", fit=("north",), rot=tilt),
        Box([2.75, 6, 9], [13.25, 14.5, 10], "magazines", fit=("north",), rot=("x", -22.5, [8, 6, 10])),
    ]


def mannequin():
    return [
        Box([5, 0, 5], [11, 1, 11], "black"), Box([7.5, 1, 7.5], [8.5, 6, 8.5], "chrome"),
        Box([5.5, 6, 6.5], [7.75, 15, 9.5], "fabric"), Box([8.25, 6, 6.5], [10.5, 15, 9.5], "fabric"),
        Box([4.5, 15, 6], [11.5, 24, 10], "fabric"),
        Box([3, 15.5, 6.75], [4.5, 23.5, 9.25], "porcelain"), Box([11.5, 15.5, 6.75], [13, 23.5, 9.25], "porcelain"),
        Box([7, 24, 7], [9, 25.5, 9], "porcelain"), Box([6, 25.5, 6], [10, 30, 10], "porcelain"),
    ]


# ------------------------------------------------------------------------------------------------ leisure and hobbies

def piano():
    return [
        Box([0, 0, 6], [16, 18, 16], "wood"),
        Box([-0.25, 18, 5.5], [16.25, 19, 16.25], "wood"),
        Box([0, 9, 1], [16, 11, 6], "wood"),
        Box([0.5, 11, 1.25], [15.5, 11.5, 5.5], "keys", fit=("up",)),
        Box([0, 11, 1], [0.5, 12.5, 6], "wood"), Box([15.5, 11, 1], [16, 12.5, 6], "wood"),
        Box([0.5, 0, 1.5], [2, 9, 3], "wood"), Box([14, 0, 1.5], [15.5, 9, 3], "wood"),
        Box([4, 12, 5.25], [12, 16, 5.5], "paper", fit=("north",)),
        Box([6, 0.5, 5.25], [7, 1, 6], "brass"), Box([9, 0.5, 5.25], [10, 1, 6], "brass"),
    ]


def guitar_stand():
    return [
        Box([4.5, 0, 7], [11.5, 1, 11], "black"),
        Box([7.5, 1, 9.5], [8.5, 13, 10.5], "black"), Box([6.5, 12.5, 8.5], [9.5, 13.5, 10.5], "black"),
        Box([4, 1, 7], [12, 7, 9], "wood"), Box([5, 7, 7], [11, 10, 9], "wood"), Box([4.5, 2, 7.25], [11.5, 6, 8.75], "wood"),
        Box([7, 5, 6.75], [9, 7, 7], "black"),
        Box([7.25, 10, 7.5], [8.75, 19, 8.5], "dark"), Box([6.75, 19, 7.5], [9.25, 21.5, 8.5], "dark"),
        Box([7.6, 3, 6.9], [7.8, 19.5, 7.5], "chrome"), Box([8.2, 3, 6.9], [8.4, 19.5, 7.5], "chrome"),
        Box([6.5, 2.5, 6.75], [9.5, 3.25, 7], "black"),
    ]


def drum_kit():
    return [
        Box([4, 0.5, 3], [12, 8.5, 7], "finish", faces={"north": "drum", "south": "drum"}, fit=("north", "south")),
        Box([5, 0, 3.5], [6, 0.5, 6.5], "chrome"), Box([10, 0, 3.5], [11, 0.5, 6.5], "chrome"),
        Box([5.5, 8.5, 5], [9.5, 11.5, 8.5], "finish", faces={"up": "drum"}, fit=("up",)),
        Box([1, 7, 7.5], [5, 9, 11.5], "finish", faces={"up": "drum"}, fit=("up",)),
        Box([2.5, 0, 9], [3.5, 7, 10], "chrome"),
        Box([11, 1, 8], [15, 8, 12], "finish", faces={"up": "drum"}, fit=("up",)),
        Box([11.5, 0, 8.5], [12, 1, 9], "chrome"), Box([14, 0, 11], [14.5, 1, 11.5], "chrome"),
        Box([13.5, 0, 13], [14.5, 15, 14], "chrome"), Box([10.5, 15, 10.5], [16, 15.5, 16], "brass"),
        Box([0.5, 0, 12.5], [1.5, 13, 13.5], "chrome"), Box([-1, 13, 11], [3, 13.5, 15], "brass"),
        Box([-1, 13.75, 11], [3, 14.25, 15], "brass"),
        Box([6, 0, 11], [10, 6, 15], "black"), Box([6.5, 6, 11.5], [9.5, 7, 14.5], "black"),
    ]


def pool_table():
    boxes = [
        Box([0, 11, 0], [32, 14, 16], "wood"),
        Box([1.5, 14, 1.5], [30.5, 14.5, 14.5], "felt", skip=ONLY_UP),
        Box([0, 14, 0], [32, 15.5, 1.5], "wood"), Box([0, 14, 14.5], [32, 15.5, 16], "wood"),
        Box([0, 14, 1.5], [1.5, 15.5, 14.5], "wood"), Box([30.5, 14, 1.5], [32, 15.5, 14.5], "wood"),
        Box([22, 14.5, 7], [23, 15.5, 8], "porcelain"),
        Box([7, 14.5, 7.5], [8, 15.5, 8.5], "red_cover"), Box([8, 14.5, 7], [9, 15.5, 8], "yellow_cover"),
        Box([8, 14.5, 8], [9, 15.5, 9], "blue_cover"), Box([9, 14.5, 6.5], [10, 15.5, 7.5], "black"),
        Box([9, 14.5, 9], [10, 15.5, 10], "green_cover"),
        Box([12, 14.5, 12], [28, 15, 12.5], "dark"),
    ]
    for x in (1, 14.75, 28.5):
        boxes.append(Box([x, 14.45, 1], [x + 2.5, 14.55, 2.5], "black", skip=ONLY_UP))
        boxes.append(Box([x, 14.45, 13.5], [x + 2.5, 14.55, 15], "black", skip=ONLY_UP))
    for x in (1, 28.5):
        for z in (1, 12.5):
            boxes.append(Box([x, 0, z], [x + 2.5, 11, z + 2.5], "dark"))
    return boxes


def dartboard():
    return [
        Box([1, 1, 15], [15, 15, 16], "black"),
        Box([1.5, 1.5, 14.75], [14.5, 14.5, 15], "dart", fit=("north",)),
        Box([9, 9, 12.5], [9.5, 9.5, 14.75], "red_cover"), Box([8.75, 8.75, 12], [9.75, 9.75, 12.5], "yellow_cover"),
        Box([5.5, 6, 12.5], [6, 6.5, 14.75], "blue_cover"), Box([5.25, 5.75, 12], [6.25, 6.75, 12.5], "yellow_cover"),
    ]


def treadmill():
    return [
        Box([0.5, 0, 1], [15.5, 3, 16], "black"),
        Box([2, 3, 1.5], [14, 3.25, 15.5], "rubber", skip=ONLY_UP),
        Box([1, 3, 1.5], [2, 13, 2.5], "steel"), Box([14, 3, 1.5], [15, 13, 2.5], "steel"),
        Box([1, 12, 1.5], [2, 13, 8], "steel"), Box([14, 12, 1.5], [15, 13, 8], "steel"),
        Box([2, 12.5, 1], [14, 16, 3], "black", rot=("x", -22.5, [8, 12.5, 2])),
        Box([3, 13, 0.85], [13, 15.5, 1], "pc_on", fit=("north",), glow=("north",), rot=("x", -22.5, [8, 12.5, 2])),
    ]


def exercise_bike():
    return [
        Box([6, 0, 1], [10, 1, 15], "black"),
        Box([7, 1, 9], [9, 9, 10.5], "steel"), Box([7, 1, 2], [9, 13, 3.5], "steel"),
        Box([7, 3, 3.5], [9, 4.5, 9], "steel"),
        Box([6.75, 1, 3], [9.25, 7.5, 8], "finish_black", faces={"east": "wheel", "west": "wheel"}, fit=("east", "west")),
        Box([5.5, 9, 8.5], [10.5, 10.5, 12.5], "black"),
        Box([4, 13, 2], [12, 14, 3.5], "black"), Box([6.5, 14, 2], [9.5, 16, 3], "black"),
        Box([6.75, 14.25, 1.75], [9.25, 15.75, 2], "pc_on", fit=("north",), glow=("north",)),
        Box([5.5, 4.5, 4.5], [6.75, 5.25, 6.5], "black"), Box([9.25, 4.5, 4.5], [10.5, 5.25, 6.5], "black"),
    ]


def punching_bag():
    return [
        Box([2, 0, 11], [14, 1.5, 15.5], "black"),
        Box([7, 1.5, 13], [9, 16, 15], "black"),
        Box([7, 15, 6], [9, 16, 13], "black"),
        Box([7.75, 13, 7.75], [8.25, 15, 8.25], "chrome"),
        Box([5, 2.5, 5], [11, 13, 11], "red_cover"),
        Box([5.5, 12, 5.5], [10.5, 13.25, 10.5], "black"), Box([5.5, 2.25, 5.5], [10.5, 3, 10.5], "black"),
    ]


def dumbbell_rack():
    boxes = [
        Box([1, 0, 4], [15, 1, 12], "black"),
        Box([1, 0, 4], [2, 11, 12], "black"), Box([14, 0, 4], [15, 11, 12], "black"),
        Box([2, 4.5, 4.5], [14, 5.5, 7.5], "steel"), Box([2, 9, 8.5], [14, 10, 11.5], "steel"),
    ]
    for x in (2.5, 6.5, 10.5):
        for (y, z) in ((5.5, 4.5), (10, 8.5)):
            boxes.append(Box([x, y, z], [x + 1, y + 2.25, z + 3], "black"))
            boxes.append(Box([x + 2, y, z], [x + 3, y + 2.25, z + 3], "black"))
            boxes.append(Box([x + 1, y + 0.75, z + 1], [x + 2, y + 1.5, z + 2], "chrome"))
    return boxes


def sewing_machine():
    return legs(0.5, 1.5, 15.5, 14.5, 13, "black", 1.5) + [
        Box([0, 13, 1], [16, 14.5, 15], "wood"),
        Box([3, 1, 4], [13, 1.5, 12], "black"), Box([2, 4, 7.5], [14, 5, 8.5], "black"),
        Box([3, 14.5, 5], [13, 15.5, 11], "porcelain"),
        Box([3, 15.5, 6.5], [5, 20, 9.5], "porcelain"),
        Box([3, 19, 6.5], [12, 21, 9.5], "porcelain"),
        Box([10.5, 16.5, 7], [12, 19, 9], "porcelain"),
        Box([11, 15.5, 7.75], [11.5, 16.5, 8.25], "chrome"),
        Box([2.25, 16, 6], [3, 20, 10], "chrome"),
        Box([5.5, 15.5, 3.5], [10, 15.6, 6], "red_cover", skip=ONLY_UP),
        Box([7, 21, 7.5], [8, 22.5, 8.5], "blue_cover"),
    ]


def workbench():
    return legs(0.5, 0.5, 15.5, 15.5, 13, "dark", 2.5) + [
        Box([0, 13, 0], [16, 16, 16], "wood"),
        Box([1, 3, 1], [15, 4, 15], "wood"),
        Box([12, 12, -0.5], [15, 15.5, 1.5], "steel"), Box([13, 13, -1.5], [14, 14, -0.5], "steel"),
        Box([0, 16, 15], [16, 26, 16], "tools", fit=("north",)),
        Box([2, 16, 3], [7, 16.5, 5], "steel"), Box([7, 16, 3.5], [8.5, 16.75, 4.5], "dark"),
        Box([9, 16, 6], [13, 16.75, 7], "dark"), Box([12, 16, 5.5], [13.5, 17.5, 7.5], "steel"),
        Box([2, 4, 2], [6, 7, 6], "red_cover"),
    ]


def easel():
    return [
        Box([3, 0, 6], [4, 16, 7], "wood", rot=("z", -22.5, [3.5, 0, 6.5])),
        Box([12, 0, 6], [13, 16, 7], "wood", rot=("z", 22.5, [12.5, 0, 6.5])),
        Box([7.5, 0, 12], [8.5, 15, 13], "wood", rot=("x", 22.5, [8, 0, 12.5])),
        Box([2, 5, 4.5], [14, 6, 7], "wood"),
        Box([3, 6, 5.25], [13, 16, 5.75], "bedding", faces={"north": "art"}, fit=("north",)),
        Box([6.5, 15.5, 5.75], [9.5, 16.5, 6.5], "wood"),
    ]


# ------------------------------------------------------------------------------------------------ outdoor

def picnic_table():
    boxes = [
        Box([1, 11, 4], [31, 12.5, 12], "wood"),
        Box([1, 6, 0], [31, 7.5, 3], "wood"), Box([1, 6, 13], [31, 7.5, 16], "wood"),
    ]
    for x in (3, 27.5):
        boxes.append(Box([x, 0, 7], [x + 1.5, 11, 9], "wood"))
        boxes.append(Box([x, 5, 0.5], [x + 1.5, 6, 15.5], "wood"))
        boxes.append(Box([x, 0, 1], [x + 1.5, 5, 2.5], "wood"))
        boxes.append(Box([x, 0, 13.5], [x + 1.5, 5, 15], "wood"))
    return boxes


def fire_pit(on):
    boxes = [
        Box([1, 0, 1], [15, 3, 3], "stone"), Box([1, 0, 13], [15, 3, 15], "stone"),
        Box([1, 0, 3], [3, 3, 13], "stone"), Box([13, 0, 3], [15, 3, 13], "stone"),
        Box([3, 0, 3], [13, 0.5, 13], "coals_on" if on else "coals", skip=ONLY_UP, glow=("up",) if on else ()),
        Box([4, 0.5, 6], [12, 2, 7.5], "dark"), Box([6, 0.5, 8.5], [10, 2, 10], "dark", rot=("y", 22.5, [8, 1, 9])),
    ]
    if on:
        boxes.append(Box([3.5, 1, 8], [12.5, 10, 8], "flames", skip=ONLY_NS, fit=("north", "south"), glow=("north", "south")))
        boxes.append(Box([8, 1, 3.5], [8, 10, 12.5], "flames", skip=ONLY_EW, fit=("east", "west"), glow=("east", "west")))
    return boxes


def planter():
    return [
        Box([1, 0, 3], [15, 6, 13], "wood"),
        Box([1.5, 5.5, 3.5], [14.5, 5.75, 12.5], "soil", skip=ONLY_UP),
        Box([1.5, 5.5, 6], [14.5, 13, 6], "flowers", skip=ONLY_NS, fit=("north", "south")),
        Box([1.5, 5.5, 10], [14.5, 12, 10], "flowers", skip=ONLY_NS, fit=("north", "south")),
        Box([0.75, 0, 2.75], [2, 1, 4], "dark"), Box([14, 0, 2.75], [15.25, 1, 4], "dark"),
        Box([0.75, 0, 12], [2, 1, 13.25], "dark"), Box([14, 0, 12], [15.25, 1, 13.25], "dark"),
    ]


def garden_gnome():
    return [
        Box([5.5, 0, 6], [10.5, 1, 10], "black"),
        Box([5, 1, 6], [11, 6, 10], "blue_cover"),
        Box([4, 3, 7], [5, 5.5, 9], "red_cover"), Box([11, 3, 7], [12, 5.5, 9], "red_cover"),
        Box([5.5, 5, 5.5], [10.5, 8, 9], "bedding"),
        Box([6, 8, 6], [10, 10, 9.5], "skin", fit=("north",)),
        Box([7.5, 8.5, 5.5], [8.5, 9.5, 6], "red_cover"),
        Box([5.5, 10, 5.5], [10.5, 12, 10.5], "red_cover"), Box([6.5, 12, 6.5], [9.5, 14, 9.5], "red_cover"),
        Box([7.5, 14, 7.5], [8.5, 15.5, 8.5], "red_cover"),
    ]


def bird_bath():
    return [
        Box([4, 0, 4], [12, 1.5, 12], "stone"), Box([6.5, 1.5, 6.5], [9.5, 9, 9.5], "stone"),
        Box([3, 9, 3], [13, 10, 13], "stone"),
        Box([2, 9.5, 2], [14, 11.5, 3], "stone"), Box([2, 9.5, 13], [14, 11.5, 14], "stone"),
        Box([2, 9.5, 3], [3, 11.5, 13], "stone"), Box([13, 9.5, 3], [14, 11.5, 13], "stone"),
        Box([3, 10.9, 3], [13, 11, 13], "water", skip=ONLY_UP),
    ]


def bicycle():
    wheel_faces = {"north": None, "south": None, "up": None, "down": None}
    return [
        Box([7.5, 0, 0.5], [8.5, 7, 7.5], "wheel", faces=wheel_faces, fit=("east", "west")),
        Box([7.5, 0, 8.5], [8.5, 7, 15.5], "wheel", faces=wheel_faces, fit=("east", "west")),
        Box([7.25, 3, 4], [8.75, 4, 12], "finish"),
        Box([7.25, 4, 10.5], [8.75, 9, 11.5], "finish"), Box([7.25, 3.5, 3.5], [8.75, 10, 4.5], "finish"),
        Box([7.25, 8, 4.5], [8.75, 9, 10.5], "finish"),
        Box([6.5, 9, 10], [9.5, 10, 13], "black"),
        Box([4.5, 10, 3.5], [11.5, 11, 4.5], "black"),
        Box([6.75, 2, 7], [9.25, 4.5, 9.5], "chrome"),
    ]


def doghouse():
    return [
        Box([1, 0, 1], [15, 1, 15], "dark"),
        Box([1, 1, 13], [15, 9, 15], "wood"), Box([1, 1, 1], [3, 9, 13], "wood"), Box([13, 1, 1], [15, 9, 13], "wood"),
        Box([3, 1, 1], [5, 9, 3], "wood"), Box([11, 1, 1], [13, 9, 3], "wood"), Box([5, 6.5, 1], [11, 9, 3], "wood"),
        Box([3, 1, 12.5], [13, 9, 13], "black"), Box([3, 8.5, 3], [13, 9, 13], "black"),
        Box([0.5, 9, 0.5], [15.5, 10.5, 15.5], "red_cover"), Box([2.5, 10.5, 0.5], [13.5, 12, 15.5], "red_cover"),
        Box([4.5, 12, 0.5], [11.5, 13.5, 15.5], "red_cover"), Box([6.5, 13.5, 0.5], [9.5, 15, 15.5], "red_cover"),
        Box([6, 9.5, 0.75], [10, 10.25, 1], "porcelain"),
        Box([5.5, 1, 3.5], [10.5, 1.5, 8], "red_cover"),
    ]


# ------------------------------------------------------------------------------------------------ tables

SIMPLE = {
    "rocking_chair": (rocking_chair, "wood", "cutout"), "bean_bag": (bean_bag, "fabric", "cutout"),
    "ottoman": (ottoman, "fabric", "cutout"), "gaming_chair": (gaming_chair, "fabric", "cutout"),
    "side_table": (side_table, "wood", "cutout"), "round_table": (round_table, "wood", "cutout"),
    "crib": (crib, "wood", "cutout"), "toy_box": (toy_box, "wood", "cutout"), "vanity_table": (vanity_table, "wood", "cutout"),
    "coat_rack": (coat_rack, "wood", "cutout"), "shoe_rack": (shoe_rack, "wood", "cutout"),
    "kitchen_island": (kitchen_island, "wood", "cutout"), "coffee_machine": (coffee_machine, "finish", "cutout"),
    "kettle": (kettle, "finish", "cutout"), "blender": (blender, "finish", "translucent"),
    "fruit_bowl": (fruit_bowl, "porcelain", "cutout"), "spice_rack": (spice_rack, "wood", "cutout"),
    "built_in_oven": (built_in_oven, "finish", "cutout"), "dishwasher": (dishwasher, "finish", "cutout"),
    "kitchen_trash": (kitchen_trash, "finish", "cutout"),
    "bath_mat": (bath_mat, "fabric", "cutout"), "toilet_paper": (toilet_paper, "paper", "cutout"),
    "bathroom_cabinet": (bathroom_cabinet, "white", "cutout"), "dryer": (dryer, "porcelain", "cutout"),
    "laundry_basket": (laundry_basket, "wicker", "cutout"),
    "game_console": (game_console, "black", "cutout"), "tv_stand": (tv_stand, "wood", "cutout"),
    "vase": (vase, "finish", "cutout"), "globe": (globe, "globe", "cutout"), "photo_frames": (photo_frames, "wood", "cutout"),
    "book_stack": (book_stack, "books", "cutout"), "wall_calendar": (wall_calendar, "paper", "cutout"),
    "wall_shelf": (wall_shelf, "wood", "cutout"), "statue": (statue, "marble", "cutout"),
    "safe": (safe, "steel", "cutout"), "shredder": (shredder, "black", "translucent"),
    "drafting_table": (drafting_table, "wood", "cutout"), "corkboard": (corkboard, "cork", "cutout"),
    "gumball_machine": (gumball_machine, "finish", "translucent"), "shopping_cart": (shopping_cart, "satin_steel", "cutout"),
    "magazine_rack": (magazine_rack, "chrome", "cutout"),
    "piano": (piano, "wood", "cutout"), "guitar_stand": (guitar_stand, "wood", "cutout"), "drum_kit": (drum_kit, "finish", "cutout"),
    "dartboard": (dartboard, "dart", "cutout"), "treadmill": (treadmill, "black", "cutout"),
    "exercise_bike": (exercise_bike, "black", "cutout"), "punching_bag": (punching_bag, "red_cover", "cutout"),
    "dumbbell_rack": (dumbbell_rack, "black", "cutout"), "sewing_machine": (sewing_machine, "porcelain", "cutout"),
    "workbench": (workbench, "wood", "cutout"), "easel": (easel, "wood", "cutout"),
    "planter": (planter, "wood", "cutout"), "garden_gnome": (garden_gnome, "red_cover", "cutout"),
    "bird_bath": (bird_bath, "stone", "translucent"), "bicycle": (bicycle, "finish", "cutout"), "doghouse": (doghouse, "wood", "cutout"),
}
WALL = {"spice_rack", "toilet_paper", "bathroom_cabinet", "wall_calendar", "wall_shelf", "corkboard", "dartboard"}
TOGGLE = {"radio": (radio, "wood"), "chandelier": (chandelier, "brass"), "candle_holder": (candle_holder, "brass"),
          "garden_lamp": (garden_lamp, "finish"), "aquarium": (aquarium, "dark"), "fireplace": (fireplace, "brick"),
          "fire_pit": (fire_pit, "stone")}
TOGGLE_RENDER = {"aquarium": "translucent", "garden_lamp": "translucent"}
TALL = {"dressing_mirror": (dressing_mirror, "wood", "cutout"), "tall_bookcase": (tall_bookcase, "wood", "cutout"),
        "arcade_machine": (arcade_machine, "finish", "cutout"), "server_rack": (server_rack, "black", "cutout"),
        "grandfather_clock": (grandfather_clock, "wood", "translucent"), "vending_machine": (vending_machine, "finish", "translucent"),
        "mannequin": (mannequin, "fabric", "cutout")}
LONG = {"pool_table": (pool_table, "wood", "cutout"), "picnic_table": (picnic_table, "wood", "cutout")}

TEXTURES = {
    "blender_panel", "blender_dial", "blender_glass", "blender_mix", "blender_berry", "blender_mango",
    "kettle_gauge", "kettle_spout",
    "espresso_panel", "espresso_beans", "espresso_foam", "espresso_grid",
    "felt", "aquarium", "flames", "brick", "stone", "marble", "brass", "piano_keys", "arcade_screen", "vending_front",
    "gumballs", "calendar", "corkboard", "dartboard", "server_front", "safe_front", "drum_head", "globe_map", "skin",
    "orchard", "bowl_glaze", "rubber", "coffee", "fruit", "candle", "magazines", "paper", "spices", "photos", "radio_front", "wicker", "toys",
    "tools_board", "blueprint", "console", "wheel",
}
