"""Classroom and science room. Local x increases towards the viewer's left."""
from kitchen_template import OUTPUT, write_template

def room(put, lab):
    for x in range(9):
        for z in range(7):
            put(x,0,z,"floor_tile_white" if lab else "parquet_birch",furniture=False)
        for y in range(1,5):
            put(x,y,6,("floor_tile_blue" if lab else "parquet_spruce") if y in (1,4) else
                ("floor_tile_white" if lab else "wallpaper_cream_stripes"),furniture=False)
    for z in range(6):
        for y in range(1,5):
            put(0,y,z,("parquet_spruce" if y in (1,4) else
                "wallpaper_teal_waves" if lab else "wallpaper_gray_geometric"),furniture=False)
    for x,part in ((4,"foot"),(5,"head")):
        put(x,2,5,"chalkboard",part=part,blank="false")
    put(2,3,5,"school_bell",lit="false")
    put(7,3,5,"wall_clock")
    for x in (4,5):
        put(x,3,5,"wall_lamp_steel",lit="true")
    for z in (1,2):
        for y,half in ((1,"lower"),(2,"upper")):
            put(1,y,z,"school_locker",facing="east",half=half)
    put(3,1,5,"office_chair_charcoal")
    put(3,1,4,"teacher_desk",facing="south")
    put(3,2,4,"book_stack")
    put(1,1,5,"plant_monstera")
    for x in (6,7,8):
        put(x,1,5,"bookshelf_oak")
    put(7,2,5,"globe_oak")
    put(6,2,5,"lab_glassware" if lab else "book_stack")
    if lab:
        put(8,2,5,"microscope",lit="false")
    else:
        put(8,2,5,"plant_fern")

def classroom(put):
    room(put,False)
    for z,items in ((0,("open_textbook","school_bag","book_stack")),(2,("book_stack","open_textbook","open_textbook"))):
        for x,key in zip((3,5,7),items):
            put(x,1,z,"school_chair",facing="south")
            put(x,1,z+1,"school_desk")
            put(x,2,z+1,key)

def science_lab(put):
    room(put,True)
    for start in (3,6):
        for x in (start,start+1):
            put(x,1,2,"school_desk")
        put(start,2,2,"microscope",lit="true")
        put(start+1,2,2,"lab_glassware")
        put(start,1,1,"school_chair",facing="south")
    put(8,1,1,"school_bag")

if __name__ == "__main__":
    for key,fn in (("classroom",classroom),("science_lab",science_lab)):
        print(key,write_template(OUTPUT.with_name(key+".nbt"),(9,5,7),fn))
