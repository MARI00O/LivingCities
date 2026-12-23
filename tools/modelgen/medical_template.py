"""Two compact, playable showcases. Sizes are X, Y, Z in Java structure format."""
from kitchen_template import OUTPUT, write_template
from cafe_template import checkout


def shell(put, ward):
    for x in range(9):
        for z in range(6):
            tile = "floor_tile_white" if ward or z > 1 else "parquet_birch"
            put(x, 0, z, tile, furniture=False)
        for y in range(1, 5):
            stripe = "floor_tile_blue" if ward else "wallpaper_teal_waves"
            put(x, y, 5, stripe if y in (1, 4) else "floor_tile_white", furniture=False)
    for z in range(5):
        for y in range(1, 5):
            put(0, y, z, "wallpaper_teal_waves" if y in (1, 4) else "floor_tile_white", furniture=False)


def tall(put, x, z, key, facing="north"):
    for y, half in ((1, "lower"), (2, "upper")):
        put(x, y, z, key, half=half, facing=facing)


def ward(put):
    shell(put, True)
    for x in (3, 6):
        put(x, 1, 3, "hospital_bed", facing="south", part="foot", occupied="false")
        put(x, 1, 4, "hospital_bed", facing="south", part="head", occupied="false")
        put(x, 3, 4, "wall_lamp_steel", lit="true")
    for x in (2, 7, 8):
        put(x, 1, 4, "bedside_cabinet")
        put(x, 2, 4, "xray_viewer" if x == 8 else "vital_monitor", lit="true")
    tall(put, 4, 4, "iv_stand")
    tall(put, 5, 4, "iv_stand")
    put(1, 1, 4, "plant_monstera")
    put(1, 3, 2, "wall_clock", facing="east")
    put(1, 1, 1, "cafe_chair", facing="east")
    put(7, 1, 1, "medical_cart")
    put(8, 3, 4, "wall_shelf_white")


def pharmacy(put):
    shell(put, False)
    for x in (1, 2, 3, 5, 6, 7):
        tall(put, x, 4, "pharmacy_shelf")
    put(4, 3, 4, "pharmacy_sign", lit="true")
    put(1, 3, 2, "wall_clock", facing="east")
    put(8, 1, 4, "plant_ficus")
    put(1, 1, 1, "plant_monstera")
    for x in (2, 3, 5, 6):
        put(x, 1, 2, "medicine_case" if x in (3, 5) else "pharmacy_counter")
    checkout(put, 4, 2, "pharmacy")


if __name__ == "__main__":
    for key, fn in (("ward", ward), ("pharmacy", pharmacy)):
        print(key, write_template(OUTPUT.with_name(key+".nbt"), (9, 5, 6), fn))
