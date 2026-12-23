"""Build the optional /place template livingcities:bathroom display."""
from kitchen_template import OUTPUT, write_template


def bathroom(put):
    for x in range(7):
        for z in range(5):
            put(x, 0, z, "parquet_birch", furniture=False)
        for y in range(1, 4):
            put(x, y, 4, "floor_tile_white" if y < 3 else "wallpaper_teal_waves", furniture=False)
    for z in range(4):
        for y in range(1, 4):
            put(0, y, z, "floor_tile_white" if y < 3 else "wallpaper_teal_waves", furniture=False)

    put(6, 1, 3, "shower", half="lower", open="false")
    put(6, 2, 3, "shower", half="upper", open="false")
    put(5, 1, 3, "washing_machine")
    put(5, 2, 3, "towel_rack_green")
    put(4, 1, 3, "bathroom_sink")
    put(4, 2, 3, "bathroom_mirror")
    put(4, 3, 3, "wall_lamp_black", lit="true")
    put(3, 1, 3, "toilet")
    put(2, 1, 3, "toilet_paper")
    put(1, 1, 3, "plant_monstera")
    put(1, 1, 1, "bathtub", facing="east", part="foot")
    put(1, 1, 2, "bathtub", facing="east", part="head")
    put(1, 2, 1, "towel_rack_blue", facing="east")
    put(1, 3, 2, "wall_lamp_black", facing="east", lit="true")
    put(6, 1, 1, "laundry_basket")
    put(4, 1, 2, "bath_mat_green")


if __name__ == "__main__":
    count = write_template(OUTPUT.with_name("bathroom.nbt"), (7, 4, 5), bathroom)
    assert count == 84

