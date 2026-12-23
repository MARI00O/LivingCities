"""Virage fuel island and tire workshop sample in local block coordinates."""
from kitchen_template import OUTPUT, write_template


def forecourt(put):
    for x in range(10):
        for z in range(6):
            tile = "floor_tile_concrete" if x <= 4 or 5 <= x <= 8 and z == 2 else "asphalt"
            if z == 1 and x in (0, 4) or z == 2 and x in (5, 8):
                tile = "floor_tile_hazard"
            put(x, 0, z, tile, furniture=False)
    for x in range(5):
        for y in range(1, 5):
            tile = ("floor_tile_blue" if y == 1 else "floor_tile_white" if y < 4 else "floor_tile_terracotta")
            put(x, y, 5, tile, furniture=False)
    for x in (1, 3):
        put(x, 3, 4, "wall_lamp_steel", lit="true")
    put(2, 3, 4, "wall_clock")
    put(0, 1, 4, "tool_cart")
    put(0, 2, 4, "tool_board")
    put(1, 1, 4, "garage_wheel", lit="false")
    put(2, 1, 4, "air_compressor", lit="false")
    put(3, 1, 4, "tool_cart")
    put(3, 2, 4, "work_light", lit="true")
    put(4, 1, 4, "fire_extinguisher", lit="false")
    for x in (5, 8):
        put(x, 1, 2, "safety_bollard")
    for y,half in ((1,"lower"), (2,"upper")):
        put(9, y, 4, "service_pylon", half=half)
        for x in (6, 7):
            put(x, y, 2, "fuel_pump", half=half, lit="false")


if __name__ == "__main__":
    print("forecourt", write_template(OUTPUT.with_name("forecourt.nbt"), (10, 5, 6), forecourt))

