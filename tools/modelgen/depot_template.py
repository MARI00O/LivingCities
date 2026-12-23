"""Strela receiving bay. Blocks face north, the observer looks south."""
from kitchen_template import OUTPUT, write_template


def depot(put):
    for x in range(10):
        for z in range(6):
            tile = "floor_tile_hazard" if (z == 1 and x in (4, 8)) or (x == 2 and z in (2, 3)) else "floor_tile_concrete"
            put(x, 0, z, tile, furniture=False)
        for y in range(1, 5):
            tile = "floor_tile_concrete" if y in (1, 4) else "floor_tile_terracotta"
            put(x, y, 5, tile, furniture=False)
    for x in (0, 1, 2, 9):
        for y, half in ((1, "lower"), (2, "upper")):
            put(x, y, 4, "cargo_rack", half=half)
        if x != 1:
            put(x, 3, 4, "freight_pallet")
    for x, part in ((5, "foot"), (6, "head")):
        put(x, 3, 4, "depot_sign", part=part)
    for x in (4, 7):
        put(x, 3, 4, "wall_lamp_steel", lit="true")
    put(7, 1, 3, "inbound_bin")
    put(6, 1, 3, "roller_line", lit="false")
    put(5, 1, 3, "dispatch_bin")
    put(5, 2, 3, "dock_beacon", lit="false")
    for y, half in ((1, "lower"), (2, "upper")):
        put(3, y, 2, "pallet_jack", half=half, lit="false")
    put(1, 1, 1, "freight_pallet")
    for x in (4, 8):
        put(x, 1, 1, "safety_bollard")


if __name__ == "__main__":
    print("depot", write_template(OUTPUT.with_name("depot.nbt"), (10, 5, 6), depot))
