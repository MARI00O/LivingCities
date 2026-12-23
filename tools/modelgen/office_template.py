"""Write the office and the optional finish comparison for /place template."""
from kitchen_template import OUTPUT, write_template


def office(put):
    for x in range(7):
        for z in range(5):
            put(x, 0, z, "parquet_oak", furniture=False)
        for y in range(1, 4):
            put(x, y, 4, "wallpaper_blue_damask" if x >= 3 else "wallpaper_cream_stripes", furniture=False)
    for z in range(4):
        for y in range(1, 4):
            put(0, y, z, "wallpaper_cream_stripes", furniture=False)

    put(6, 1, 3, "filing_cabinet_steel")
    put(6, 2, 3, "printer")
    put(6, 3, 3, "wall_clock")
    put(5, 1, 3, "office_desk_white")
    put(5, 2, 3, "computer_black", lit="true")
    put(5, 3, 3, "wall_shelf_oak")
    put(5, 1, 2, "office_chair_blue", facing="south")
    put(4, 1, 3, "office_desk_black")
    put(4, 2, 3, "table_lamp_beige", lit="true")
    put(4, 3, 3, "corkboard")
    put(3, 1, 3, "tall_bookcase_oak", half="lower")
    put(3, 2, 3, "tall_bookcase_oak", half="upper")
    put(3, 3, 3, "plant_fern")
    put(1, 1, 3, "plant_monstera")
    put(1, 2, 3, "painting_city")
    put(1, 1, 2, "desk_spruce", facing="east")
    put(1, 2, 2, "laptop_steel", facing="east", lit="true")
    put(1, 3, 2, "wall_shelf_spruce", facing="east")
    put(2, 1, 2, "gaming_chair_red", facing="west")
    put(1, 1, 1, "desk_spruce", facing="east")
    put(1, 2, 1, "book_stack", facing="east")
    put(1, 3, 1, "wall_lamp_black", facing="east", lit="true")
    put(3, 1, 1, "rug_blue")


def workstations(put):
    """All 25 finishes, with a walkable aisle between the chairs and the desks."""
    for x in range(11):
        for z in range(5):
            put(x, 0, z, "parquet_birch", furniture=False)
    for x, name in enumerate(("oak", "spruce", "birch", "dark_oak", "cherry", "white")):
        put(x, 1, 4, "desk_" + name)
    for x, name in enumerate(("white", "steel", "black"), 6):
        put(x, 1, 4, "office_desk_" + name)
    for x, name in enumerate(("steel", "white"), 9):
        put(x, 1, 4, "filing_cabinet_" + name)
    for x, finish in enumerate(("black", "steel", "white", "black", "steel", "white")):
        put(x, 2, 4, "laptop_" + finish, lit="true" if x < 3 else "false")
    for x, finish in enumerate(("black", "white", "black", "white"), 6):
        put(x, 2, 4, "computer_" + finish, lit="true" if x < 8 else "false")
    put(10, 2, 4, "printer")
    for x, color in enumerate(("red", "blue", "green", "pink"), 1):
        put(x, 1, 1, "gaming_chair_" + color)
    for x, color in enumerate(("charcoal", "gray", "blue", "red"), 6):
        put(x, 1, 1, "office_chair_" + color)


if __name__ == "__main__":
    room = write_template(OUTPUT.with_name("office.nbt"), (7, 4, 5), office)
    gallery = write_template(OUTPUT.with_name("workstations.nbt"), (11, 3, 5), workstations)
    assert (room, gallery) == (91, 85)
