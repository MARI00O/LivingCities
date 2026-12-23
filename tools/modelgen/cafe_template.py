"""Two compact, furnished and fully configured shops for Java 1.21.1."""
from kitchen_template import OUTPUT, write_template
from shelter_template import string, tag


def checkout(put, x, z, shop):
    data = tag(8, "id", string("livingcities:shop_counter")) + tag(8, "shop", string("livingcities:" + shop))
    put(x, 1, z, "shop_counter", block_nbt=data)
    put(x, 2, z, "cash_register")


def cafe(put):
    for x in range(9):
        for z in range(7):
            put(x, 0, z, "parquet_oak", furniture=False)
        for y in range(1, 5):
            put(x, y, 6, "parquet_spruce" if y in (1, 4) else "wallpaper_cream_stripes", furniture=False)
        if x in (2, 4, 7):
            put(x, 4, 5, "parquet_spruce", furniture=False)
    for z in range(6):
        for y in range(1, 5):
            put(0, y, z, "parquet_spruce" if y in (1, 4) else "wallpaper_green_floral", furniture=False)
    for x in (2, 4, 7):
        put(x, 3, 5, "cafe_pendant", lit="true")
    put(5, 3, 5, "cafe_menu")
    put(8, 3, 5, "wall_shelf_spruce")
    put(1, 3, 5, "wall_shelf_spruce")
    put(1, 3, 2, "wall_clock", facing="east")
    put(1, 1, 4, "plant_monstera")
    put(2, 1, 4, "cafe_counter")
    put(2, 2, 4, "cup_station")
    put(3, 1, 4, "bread_case")
    put(4, 1, 4, "pastry_case")
    checkout(put, 5, 4, "cafe")
    put(6, 1, 4, "cafe_counter")
    put(6, 2, 4, "coffee_machine_black")
    put(7, 1, 4, "cafe_counter")
    put(7, 2, 4, "cafe_tray")
    for x in (2, 6):
        put(x, 1, 1, "cafe_table")
        put(x, 2, 1, "cafe_tray", facing="north" if x == 2 else "west")
        put(x-1, 1, 1, "cafe_booth" if x == 2 else "cafe_chair", facing="east")
        put(x+1, 1, 1, "cafe_chair" if x == 2 else "cafe_booth", facing="west")


def bakery(put):
    for x in range(7):
        for z in range(4):
            put(x, 0, z, "parquet_birch", furniture=False)
        for y in range(1, 5):
            put(x, y, 3, "parquet_dark_oak" if y in (1, 4) else "wallpaper_beige_plaid", furniture=False)
        if x in (1, 5):
            put(x, 4, 2, "parquet_dark_oak", furniture=False)
    for x in (1, 5):
        put(x, 3, 2, "cafe_pendant", lit="true")
    put(3, 3, 2, "bakery_menu")
    put(0, 1, 1, "plant_ficus")
    put(1, 1, 1, "cafe_counter")
    put(1, 2, 1, "cup_station")
    put(2, 1, 1, "pastry_case")
    checkout(put, 3, 1, "bakery")
    put(4, 1, 1, "bread_case")
    put(5, 1, 1, "cafe_counter")
    put(5, 2, 1, "cafe_tray")


if __name__ == "__main__":
    for key, size, fn in (("cafe", (9, 5, 7), cafe), ("bakery", (7, 5, 4), bakery)):
        print(key, write_template(OUTPUT.with_name(key+".nbt"), size, fn))

