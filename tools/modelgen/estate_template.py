"""Kvartal. Listings and the key display face north, like the three maquettes."""
from kitchen_template import OUTPUT, write_template


def estate(put):
    for x in range(10):
        for z in range(6):
            tile = "floor_tile_terracotta" if z in (2, 3) and x in (3, 4, 5) else "floor_tile_white"
            put(x, 0, z, tile, furniture=False)
        for y in range(1, 5):
            tile = "wallpaper_teal_waves" if y == 1 or x in (0, 3, 6, 9) else "wallpaper_cream_stripes"
            put(x, y, 5, tile, furniture=False)
    for x, part in ((4, "foot"), (5, "head")):
        put(x, 3, 4, "estate_sign", part=part)
    for x in (3, 6):
        put(x, 3, 4, "wall_lamp_steel", lit="true")
    for x, key in ((5, "house_model"), (4, "apartment_model"), (3, "shop_model")):
        put(x, 1, 3, "agency_desk")
        put(x, 2, 3, key, lit="false")
    for y, half in ((1, "lower"), (2, "upper")):
        put(8, y, 4, "plan_easel", half=half, lit="false")
    put(7, 1, 4, "key_display", lit="false")
    put(7, 2, 4, "property_board")
    for x in (0, 1):
        put(x, 1, 3, "lounge_chair")
    put(2, 1, 4, "citrus_planter")
    put(9, 1, 4, "citrus_planter")
    put(0, 1, 4, "citrus_planter")


if __name__ == "__main__":
    print("estate", write_template(OUTPUT.with_name("estate.nbt"), (10, 5, 6), estate))
