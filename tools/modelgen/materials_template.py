"""A small instrumented reference corner. Five wide, four high, three deep. Opens north."""
from kitchen_template import OUTPUT, write_template


def showcase(put):
    for x in range(5):
        for z in range(3):
            put(x, 0, z, "floor_tile_concrete", furniture=False)
        for y in range(1, 4):
            put(x, y, 2, "floor_tile_concrete" if y == 1 else "wallpaper_cream_stripes", furniture=False)
    for x in (1, 2):
        put(x, 1, 1, "fire_desk")
    put(1, 2, 1, "fire_dispatch", lit="false")
    put(2, 2, 1, "fire_alarm", lit="false")
    put(3, 1, 1, "air_pack", lit="false")
    put(3, 2, 1, "fire_hose", lit="false")
    put(4, 1, 1, "fire_hydrant")
    for y, half in ((1, "lower"), (2, "upper")):
        put(0, y, 1, "fire_locker", half=half)
    for x in (0, 3):
        put(x, 3, 1, "wall_lamp_steel", lit="true")
    put(1, 3, 1, "fire_sign", part="foot")
    put(2, 3, 1, "fire_sign", part="head")
    put(4, 3, 1, "wall_clock")


if __name__ == "__main__":
    print("materials", write_template(OUTPUT.with_name("materials.nbt"), (5, 4, 3), showcase))
