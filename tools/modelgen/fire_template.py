"""Station 03. Twelve wide, five high, nine deep, front faces north."""
from kitchen_template import OUTPUT, write_template

def station(put):
    for x in range(12):
        for z in range(9):
            key='floor_tile_concrete'
            if x in (7,10):key='floor_tile_white'
            if z==1 and 7<=x<=10:key='floor_tile_hazard'
            put(x,0,z,key,furniture=False)
        for y in range(1,5):
            put(x,y,8,'floor_tile_concrete' if y==1 else 'wallpaper_cream_stripes',furniture=False)
    for z in range(8):
        for y in range(1,5):
            put(0,y,z,'floor_tile_concrete' if y==1 else 'wallpaper_cream_stripes',furniture=False)
    for x in (1,4,7,10):
        put(x,3,7,'wall_lamp_steel',lit='true')
    put(2,3,7,'wall_clock')
    put(5,3,7,'fire_sign',part='foot')
    put(6,3,7,'fire_sign',part='head')
    put(1,1,7,'fire_hydrant')
    put(1,2,7,'fire_hose',lit='false')
    for x in (2,3):put(x,1,7,'fire_desk')
    put(2,2,7,'fire_alarm',lit='false')
    put(3,2,7,'fire_dispatch',lit='false')
    for y,half in [(1,'lower'),(2,'upper')]:
        put(4,y,7,'fire_locker',half=half)
    put(5,1,7,'air_pack',lit='false')
    put(6,1,7,'fire_extinguisher',lit='false')
    for z in range(2,7):
        pair=('front','cab') if z==2 else ('rear','pump') if z==6 else ('frame','shutter')
        for x,part in [(8,'foot'),(9,'head')]:
            for y,section in enumerate(pair,1):
                put(x,y,z,'engine_'+section,part=part)
    put(1,1,2,'fire_desk',facing='east')
    put(1,2,2,'patrol_radio',facing='east',lit='false')
    put(1,1,3,'fire_desk',facing='east')
    put(1,2,3,'fire_extinguisher',facing='east',lit='false')
    put(1,1,1,'plant_monstera')

if __name__=='__main__':
    print('fire_station',write_template(OUTPUT.with_name('fire_station.nbt'),(12,5,9),station))

