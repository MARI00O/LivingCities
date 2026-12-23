"""Write the optional living room and seating swatches for Minecraft Java 1.21.1."""
from kitchen_template import OUTPUT, write_template


def living_room(put):
    for x in range(7):
        for z in range(5):
            put(x, 0, z, "parquet_oak", furniture=False)
        for y in range(1, 4):
            put(x, y, 4, "wallpaper_cream_stripes", furniture=False)
    for z in range(4):
        for y in range(1, 4):
            put(0, y, z, "wallpaper_gray_geometric", furniture=False)

    for x, shape in enumerate(("left", "middle", "right"), start=2):
        put(x, 1, 3, "sofa_green", shape=shape)
    put(5, 1, 1, "armchair_yellow")
    put(3, 1, 1, "coffee_table_spruce")
    put(5, 1, 3, "dresser_spruce")
    put(5, 2, 3, "table_lamp_beige", lit="true")
    put(1, 1, 3, "plant_monstera")
    put(1, 1, 1, "tv_stand_spruce", facing="east")
    put(1, 2, 1, "tv_black", facing="east", lit="true")
    put(2, 3, 3, "painting_sea")
    put(3, 3, 3, "painting_mountains")
    put(4, 3, 3, "painting_sunset")
    put(1, 3, 2, "wall_clock", facing="east")


def upholstery(put):
    for x in range(8):
        for z in range(4):
            put(x, 0, z, "parquet_birch", furniture=False)
    for i, color in enumerate(("beige", "gray", "charcoal", "red", "blue", "green", "yellow", "pink")):
        x = 7 - i
        shape = "left" if x == 0 else "right" if x == 7 else "middle"
        put(x, 1, 3, "sofa_" + color, shape=shape)
        put(x, 1, 0, "armchair_" + color)


if __name__ == "__main__":
    room_count = write_template(OUTPUT.with_name("living_room.nbt"), (7, 4, 5), living_room)
    # Allow one block of headroom under the GameTest enclosure.
    samples_count = write_template(OUTPUT.with_name("upholstery.nbt"), (8, 3, 4), upholstery)
    assert (room_count, samples_count) == (82, 48)

