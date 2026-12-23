"""LC Bank. A ten-wide cutaway with a cashier lane and a view into the vault."""
from kitchen_template import OUTPUT, write_template


def branch(put):
    for x in range(10):
        for z in range(7):
            floor = "floor_tile_white" if x in (0, 9) or z in (0, 6) else "parquet_oak"
            if z == 2 and 3 <= x <= 6:
                floor = "floor_tile_checker"
            put(x, 0, z, floor, furniture=False)
        for y in range(1, 5):
            wall = "wallpaper_teal_waves" if x in (0, 3, 6, 9) else "wallpaper_cream_stripes"
            put(x, y, 6, "parquet_dark_oak" if y == 1 else wall, furniture=False)
    for x in (1, 2):
        for y in (1, 2):
            put(x, y, 5, "deposit_boxes")
    put(1, 1, 3, "safe")
    put(2, 3, 5, "wall_clock")
    for x in (3, 4, 5, 6):
        put(x, 1, 3, "bank_counter")
    put(3, 2, 3, "bank_lamp", lit="true")
    put(4, 2, 3, "teller_window", lit="false")
    put(5, 2, 3, "cash_counter", lit="false")
    put(6, 2, 3, "bank_lamp", lit="true")
    for x in (3, 6):
        put(x, 3, 5, "wall_lamp_steel", lit="true")
    for x, part in ((4, "foot"), (5, "head")):
        put(x, 3, 5, "bank_sign", part=part)
    put(8, 1, 5, "atm", half="lower")
    put(8, 2, 5, "atm", half="upper")
    put(7, 1, 5, "plant_monstera")
    put(0, 1, 5, "plant_monstera")
    put(8, 3, 5, "wall_lamp_steel", lit="true")


if __name__ == "__main__":
    print("bank", write_template(OUTPUT.with_name("bank.nbt"), (10, 5, 7), branch))
