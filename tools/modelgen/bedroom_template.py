"""Write the optional bedroom and bedding displays for Minecraft Java 1.21.1."""
from kitchen_template import OUTPUT, write_template


def bed(put, x, z, color):
    # BedBlock points from foot to head, unlike other furniture in the room.
    put(x, 1, z, "bed_" + color, facing="south", part="head", occupied="false")
    put(x, 1, z-1, "bed_" + color, facing="south", part="foot", occupied="false")


def wardrobe(put, x, z, wood, facing="north"):
    for y, half in ((1, "lower"), (2, "upper")):
        put(x, y, z, "wardrobe_" + wood, half=half, facing=facing)


def bedroom(put):
    for x in range(7):
        for z in range(5):
            put(x, 0, z, "parquet_oak", furniture=False)
        for y in range(1, 4):
            put(x, y, 4, "wallpaper_cream_stripes", furniture=False)
    for z in range(4):
        for y in range(1, 4):
            put(0, y, z, "wallpaper_blue_damask", furniture=False)
    for x in (3, 4):
        bed(put, x, 3, "blue")
    for x in (2, 5):
        put(x, 1, 3, "nightstand_spruce")
    put(5, 2, 3, "table_lamp_beige", lit="true")
    put(2, 2, 3, "photo_frames_oak")
    put(6, 1, 1, "floor_lamp_green", lit="true")
    put(1, 1, 3, "plant_monstera")
    wardrobe(put, 1, 1, "spruce", "east")
    wardrobe(put, 1, 2, "spruce", "east")
    put(3, 3, 3, "painting_sea")
    put(4, 3, 3, "painting_mountains")
    put(6, 3, 3, "wall_clock")
    put(6, 1, 3, "armchair_beige")


def bedding(put):
    for x in range(12):
        for z in range(6):
            put(x, 0, z, "parquet_birch", furniture=False)
    for i, color in enumerate(("beige", "gray", "charcoal", "red", "blue", "green", "yellow", "pink")):
        bed(put, 9-i, 2, color)
    for i, wood in enumerate(("oak", "spruce", "birch", "dark_oak", "cherry", "white")):
        x = 10-2*i
        wardrobe(put, x+1, 5, wood)
        put(x, 1, 5, "nightstand_" + wood)
    for i, shade in enumerate(("beige", "charcoal", "red", "green")):
        put(8-2*i, 2, 5, "table_lamp_" + shade, lit="true")
        put((11, 10, 1, 0)[i], 1, 2, "floor_lamp_" + shade, lit="false")


if __name__ == "__main__":
    room_count = write_template(OUTPUT.with_name("bedroom.nbt"), (7, 4, 5), bedroom)
    samples_count = write_template(OUTPUT.with_name("bedding.nbt"), (12, 4, 6), bedding)
    assert (room_count, samples_count) == (86, 114)

