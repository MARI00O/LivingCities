"""Municipal service hall with working front desks and a waiting area."""
from kitchen_template import OUTPUT, write_template


def civic(put):
    for x in range(10):
        for z in range(6):
            tile = "floor_tile_blue" if z == 2 and 1 < x < 8 else "floor_tile_white"
            put(x, 0, z, tile, furniture=False)
        for y in range(1, 5):
            tile = "wallpaper_blue_damask" if y == 1 or x in (0, 3, 6, 9) else "wallpaper_cream_stripes"
            put(x, y, 5, tile, furniture=False)
    for x in (0, 1, 8, 9):
        for y, half in ((1, "lower"), (2, "upper")):
            put(x, y, 4, "archive_cabinet", half=half)
    for x, part in ((4, "foot"), (5, "head")):
        put(x, 3, 4, "civic_sign", part=part)
    for x in (2, 7):
        put(x, 3, 4, "wall_lamp_steel", lit="true")
    for x in (3, 4, 5, 6):
        put(x, 1, 3, "service_desk")
    put(6, 2, 3, "civic_directory", lit="false")
    put(4, 2, 3, "office_stamp", lit="false")
    put(3, 2, 3, "document_tray")
    for y, half in ((1, "lower"), (2, "upper")):
        put(8, y, 2, "vacancy_kiosk", half=half, lit="false")
    for x in (0, 1, 2):
        put(x, 1, 1, "civic_seat")


if __name__ == "__main__":
    print("civic", write_template(OUTPUT.with_name("civic.nbt"), (10, 5, 6), civic))

