"""Three 9 x 5 x 7 emergency service showrooms. Local north faces the open side."""
from kitchen_template import OUTPUT, write_template

def room(put,store):
    for x in range(9):
        for z in range(7):
            floor='parquet_spruce' if store else 'parquet_birch'
            put(x,0,z,floor if z>1 else 'floor_tile_white',furniture=False)
        for y in range(1,5):
            put(x,y,6,('parquet_dark_oak' if store else 'wallpaper_blue_damask') if y in (1,4)
                else 'wallpaper_cream_stripes',furniture=False)
    for z in range(6):
        for y in range(1,5):
            put(0,y,z,'parquet_dark_oak' if y in (1,4) else 'wallpaper_gray_geometric',furniture=False)
    put(2,3,5,'wall_clock')
    put(8,3,5,'police_camera',lit='true')
    for x in (4,5):put(x,3,5,'wall_lamp_steel',lit='true')
    put(1,3,2,'police_camera',facing='east',lit='true')

def locker(put,x,z,key='armory_locker',side='north'):
    put(x,1,z,key,facing=side,half='lower')
    put(x,2,z,key,facing=side,half='upper')

def precinct(put):
    room(put,False)
    for x,part in ((4,'foot'),(5,'head')):put(x,2,5,'case_board',part=part)
    locker(put,1,5)
    for x in (2,3,6,7):put(x,1,5,'filing_cabinet_steel')
    put(2,2,5,'evidence_box')
    put(6,2,5,'case_files')
    put(7,2,5,'evidence_box')
    put(8,1,5,'plant_monstera')
    for z in (1,2):put(1,1,z,'armchair_blue',facing='east')
    put(1,1,3,'plant_fern')
    put(3,1,1,'office_chair_blue',facing='south')
    put(6,1,3,'office_chair_charcoal')
    for x in range(3,8):put(x,1,2,'police_counter')
    put(3,2,2,'police_terminal',lit='true')
    put(4,2,2,'patrol_radio',lit='false')
    put(5,2,2,'case_files')
    put(6,2,2,'police_terminal',facing='south',lit='false')
    put(7,2,2,'handcuffs')

def armory(put):
    room(put,True)
    for x in (1,2,3,6,7,8):
        locker(put,x,5,'patrol_locker' if x in (2,7) else 'armory_locker')
    for x in (4,5):put(x,1,5,'police_counter')
    put(4,2,5,'police_terminal',lit='true')
    put(5,2,5,'patrol_radio',lit='true')
    for z in (1,2,3):
        put(1,1,z,'filing_cabinet_steel',facing='east')
        put(1,2,z,'evidence_box',facing='east')
    for x in (4,5,6,7):put(x,1,2,'police_counter')
    put(4,2,2,'handcuffs')
    put(5,2,2,'case_files')
    put(6,2,2,'patrol_radio',lit='true')
    put(7,2,2,'evidence_box')

def riverside(put):
    room(put,False)
    for x,key in enumerate(('armory_locker','patrol_locker','fire_locker'),3):
        locker(put,x,5,key)
    for x in (2,6):
        put(x,1,5,'police_counter')
        put(x,2,5,'patrol_radio' if x==2 else 'police_terminal',lit='true')
    for x in (1,7):
        put(x,1,5,'plant_monstera')

if __name__ == '__main__':
    for key,fn in (('precinct',precinct),('armory',armory),('riverside',riverside)):
        print(key,write_template(OUTPUT.with_name(key+'.nbt'),(9,5,7),fn))
