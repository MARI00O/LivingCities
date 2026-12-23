"""Green City courtyard with a freestanding, working fountain."""
from kitchen_template import OUTPUT, write_template


def garden(put):
    def tall(x,z,name,**attrs):
        for y,half in enumerate(('lower','upper'),1):
            put(x,y,z,name,half=half,**attrs)
    for x in range(9):
        for z in range(6):
            if (x==4 and z==3) or (x in (3,5) and z in (2,4)):
                put(x,0,z,'pool_border')
            else:
                edge=x in (0,8) or z==5
                put(x,0,z,'floor_tile_terracotta' if edge else 'floor_tile_concrete',furniture=False)
    tall(4,3,'pearl_fountain',lit='true')
    for x in (0,8):
        tall(x,4,'blossom_tree')
        put(x,1,3,'hydrangea')
        put(x,1,2,'sage_trough')
        put(x,1,1,'agave_urn')
    for x in (2,6):
        tall(x,5,'garden_cypress')
        put(x,1,3,'park_bench')
        put(x,1,1,'sun_border')
    for x in (1,3,4,5,7):
        put(x,1,5,'box_hedge')
    for x in (1,7):
        put(x,1,1,'sun_border')
        put(x,1,4,'hydrangea')


if __name__ == '__main__':
    print('garden', write_template(OUTPUT.with_name('garden.nbt'),(9,3,6),garden))
