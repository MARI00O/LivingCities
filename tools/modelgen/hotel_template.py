"""Hotel Lyra sample. Room entrance faces north towards reception."""
from kitchen_template import OUTPUT, write_template


def hotel(put):
    for x in range(10):
        for z in range(7):
            floor = "parquet_dark_oak" if x in (0,9) or z in (0,6) else "parquet_cherry"
            if z in (1,2) and 4<=x<=7:
                floor = "floor_tile_terracotta"
            put(x,0,z,floor,furniture=False)
        for y in range(1,5):
            if x == 2 and y<=2:
                continue
            wall = "wallpaper_blue_damask" if x in (0,4,8,9) else "wallpaper_cream_stripes"
            put(x,y,5,"parquet_dark_oak" if y==1 or y==4 else wall,furniture=False)
    for y,half in ((1,"lower"),(2,"upper")):
        put(2,y,5,"hotel_door",half=half,open="false")
        put(8,y,2,"luggage_cart",half=half)
    put(2,3,4,"quiet_sign",lit="false")
    put(0,1,4,"hotel_safe")
    put(0,2,4,"wall_clock")
    for x in (4,5,6,7):
        put(x,1,3,"hotel_desk")
    put(6,2,3,"hotel_bell",lit="false")
    for x in (4,7):
        put(x,2,3,"bank_lamp",lit="true")
    for x,part in ((5,"foot"),(6,"head")):
        put(x,3,4,"hotel_sign",part=part)
    put(9,1,4,"plant_monstera")
    put(3,1,2,"suitcase")
    put(8,3,4,"wall_lamp_steel",lit="true")


if __name__ == "__main__":
    print("hotel",write_template(OUTPUT.with_name("hotel.nbt"), (10,5,7), hotel))

