"""A working checkout and a second sample of all shop finishes."""
from kitchen_template import OUTPUT, write_template
from shelter_template import string, tag


def machine(put, x, z, color, facing="north"):
    for y, part in ((1, "lower"), (2, "upper")):
        put(x, y, z, "vending_machine_" + color, facing=facing, half=part)


def market(put):
    for x in range(9):
        for z in range(6):
            put(x, 0, z, "floor_tile_white", furniture=False)
        for y in range(1, 4):
            put(x, y, 5, "wallpaper_teal_waves" if y == 3 else "floor_tile_white", furniture=False)
    for z in range(5):
        for y in range(1, 4):
            put(0, y, z, "wallpaper_teal_waves" if y == 3 else "floor_tile_white", furniture=False)

    machine(put, 8, 4, "red")
    for x, bottom, top in ((7, "oak", "birch"), (6, "cherry", "white"), (5, "spruce", "dark_oak")):
        put(x, 1, 4, "display_shelf_" + bottom)
        put(x, 2, 4, "display_shelf_" + top)
    put(4, 1, 4, "shop_freezer")
    put(3, 1, 4, "shop_freezer")
    put(2, 1, 4, "plant_monstera")
    put(1, 1, 4, "kitchen_counter_oak")
    put(1, 2, 4, "fruit_bowl")
    for z in (2, 3):
        put(1, 1, z, "display_case", facing="east")
    machine(put, 1, 1, "blue", facing="east")
    for x in (4, 7):
        put(x, 3, 4, "wall_lamp_black", lit="true")
    put(3, 3, 4, "wall_clock")
    put(1, 3, 2, "wall_lamp_black", facing="east", lit="true")
    put(6, 1, 1, "kitchen_counter_oak")
    put(6, 2, 1, "gumball_machine_red")
    # Use the same ID and shop tag as ShopBlockEntity.saveAdditional.
    nbt = tag(8, "id", string("livingcities:shop_counter")) + tag(8, "shop", string("livingcities:grocery"))
    put(5, 1, 1, "shop_counter", block_nbt=nbt)
    put(5, 2, 1, "cash_register")
    put(4, 1, 1, "display_case")
    put(3, 1, 0, "shopping_cart", facing="west")


def market_finishes(put):
    for x in range(9):
        for z in range(4):
            put(x, 0, z, "parquet_oak", furniture=False)
    for x, wood in enumerate(("oak", "cherry", "birch", "white", "spruce", "dark_oak")):
        put(x, 1, 3, "display_shelf_" + wood)
    for x, color in enumerate(("red", "blue", "black")):
        machine(put, x+6, 3, color)
    for x, color in enumerate(("red", "blue", "green")):
        put(x, 1, 0, "gumball_machine_" + color)
    put(4, 1, 0, "display_case")
    put(5, 1, 0, "shop_freezer")
    put(7, 1, 0, "shopping_cart")
    put(8, 1, 0, "cash_register")


if __name__ == "__main__":
    count = write_template(OUTPUT.with_name("market.nbt"), (9, 4, 6), market)
    finishes = write_template(OUTPUT.with_name("market_finishes.nbt"), (9, 3, 4), market_finishes)
    assert (count, finishes) == (123, 55), (count, finishes)
