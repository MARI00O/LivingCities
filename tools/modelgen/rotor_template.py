"""Rotor assembly cell and two stand-alone machines. Front faces north."""
from kitchen_template import OUTPUT, write_template


def rotor(put):
    for x in range(11):
        for z in range(6):
            tile = "floor_tile_hazard" if z == 2 and x in (3, 9) else "floor_tile_concrete"
            put(x, 0, z, tile, furniture=False)
        for y in range(1, 5):
            tile = "floor_tile_concrete" if y == 1 or x in (0, 3, 9) else "floor_tile_terracotta"
            put(x, y, 5, tile, furniture=False)
    for x, name in ((0, "tool_cabinet"), (2, "milling_machine"), (6, "hydraulic_press")):
        for y, half in ((1, "lower"), (2, "upper")):
            extra = {} if x == 0 else {"lit": "false"}
            put(x, y, 4, name, half=half, **extra)
    put(1, 1, 4, "vise_bench")
    put(1, 2, 4, "tool_board")
    put(10, 1, 4, "arc_welder", lit="false")
    put(9, 1, 4, "fire_extinguisher", lit="false")
    put(4, 1, 4, "dispatch_bin")
    put(8, 1, 4, "inbound_bin")
    for x in (5, 7):
        put(x, 1, 4, "factory_belt", lit="false")
        put(x, 2, 4, "breaker_panel" if x == 7 else "valve_pipe", lit="true")
    for x, part in ((5, "foot"), (6, "head")):
        put(x, 3, 4, "rotor_sign", part=part)
    for x in (3, 9):
        put(x, 3, 4, "wall_lamp_steel", lit="true")
        put(x, 1, 2, "safety_bollard")
    put(0, 1, 1, "tool_cart")
    put(0, 2, 1, "work_light", lit="true")
    put(10, 1, 1, "freight_pallet")


if __name__ == "__main__":
    print("rotor", write_template(OUTPUT.with_name("rotor.nbt"), (11, 5, 6), rotor))

