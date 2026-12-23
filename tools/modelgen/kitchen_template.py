"""Write the optional kitchen and cabinetry showcases for /place template on Java 1.21.1."""
import gzip
from pathlib import Path
from struct import pack

from shelter_template import sequence, string, tag, vector

OUTPUT = Path(__file__).resolve().parents[2] / "src/main/resources/data/livingcities/structure/kitchen.nbt"


def write_template(output, size, populate):
    palette, blocks, used = [], [], set()

    def put(x, y, z, key, *, furniture=True, block_nbt=None, **extra):
        assert (x, y, z) not in used
        assert 0 <= x < size[0] and 0 <= y < size[1] and 0 <= z < size[2]
        used.add((x, y, z))
        state = tag(8, "Name", string("livingcities:" + key))
        if furniture:
            props = {"facing": "north", **extra}
            state += tag(10, "Properties", b"".join(tag(8, k, string(v)) for k, v in props.items()) + b"\0")
        state += b"\0"
        if state not in palette:
            palette.append(state)
        block = vector("pos", x, y, z) + tag(3, "state", pack(">i", palette.index(state)))
        if block_nbt is not None:
            block += tag(10, "nbt", block_nbt + b"\0")
        blocks.append(block + b"\0")

    populate(put)
    root = tag(3, "DataVersion", pack(">i", 3955)) + vector("size", *size)
    root += sequence("palette", 10, palette) + sequence("blocks", 10, blocks) + sequence("entities", 10, [])
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_bytes(gzip.compress(tag(10, "", root + b"\0"), mtime=0))
    return len(used)


def kitchen(put):
    # Build the supports first. Air is omitted, so only 61 occupied positions are written.
    for x in range(7):
        for z in range(3):
            put(x, 0, z, "parquet_oak", furniture=False)
        for y in range(1, 4):
            put(x, y, 2, "floor_tile_white" if y == 2 else "wallpaper_teal_waves", furniture=False)
    for x, key in enumerate(("kitchen_counter_oak", "kitchen_sink", "dishwasher_steel", "stove_white",
                             "kitchen_drawer_oak", "built_in_oven_black")):
        put(x, 1, 1, key)
    put(6, 1, 1, "fridge_steel", half="lower")
    put(6, 2, 1, "fridge_steel", half="upper")
    for x, key in ((0, "blender_black"), (2, "kettle_red"), (4, "cutting_board_oak"), (5, "coffee_machine_black")):
        put(x, 2, 1, key)
    for x in (1, 2, 5, 6):
        put(x, 3, 1, "kitchen_cabinet_oak")
    put(0, 3, 1, "wall_clock")
    put(3, 3, 1, "range_hood_steel", lit="true")
    put(4, 3, 1, "spice_rack_oak")


def cabinetry(put):
    for x in range(12):
        for z in range(5):
            put(x, 0, z, "parquet_oak", furniture=False)
        for y in range(1, 4):
            put(x, y, 4, "floor_tile_white" if y == 2 else "wallpaper_teal_waves", furniture=False)
    for i, wood in enumerate(("oak", "spruce", "birch", "dark_oak", "cherry", "white")):
        x = 10 - 2 * i
        put(x + 1, 1, 3, "kitchen_counter_" + wood)
        put(x, 1, 3, "kitchen_drawer_" + wood)
        put(x + 1, 3, 3, "kitchen_cabinet_" + wood)
        put(x, 3, 3, "spice_rack_" + wood)
        put(x, 2, 3, "wall_shelf_" + wood)
        put(x + 1, 1, 1, "kitchen_island_" + wood, facing="south")


def main():
    kitchen_count = write_template(OUTPUT, (7, 4, 3), kitchen)
    cabinetry_count = write_template(OUTPUT.with_name("cabinetry.nbt"), (12, 4, 5), cabinetry)
    assert (kitchen_count, cabinetry_count) == (61, 132)


if __name__ == "__main__":
    main()
