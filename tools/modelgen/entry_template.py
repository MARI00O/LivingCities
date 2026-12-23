"""Sosedi lobby with a walk-through entrance, an accessible handset and the R32 playground."""
from kitchen_template import OUTPUT, write_template


def entry(put):
    for x in range(11):
        for z in range(7):
            key = 'entry_tile'
            if x < 3 and z < 3: key = 'track_rubber'
            if x >= 8 and z < 3: key = 'play_rubber'
            if x == 5 and z == 3: key = 'boot_grate'
            put(x,0,z,key)
    for x in range(11):
        for y in range(1,5):
            if x == 5 and y <= 2: continue
            put(x,y,4,'entry_tile' if y==4 or x in (2,8) and y<3 else 'court_brick')
    for x in range(2,9):
        for y in range(1,5):
            put(x,y,6,'court_brick' if y>1 else 'entry_tile')
    put(5,2,5,'notice_case')
    put(2,1,5,'agave_urn')
    put(8,1,5,'agave_urn')
    for x in (0,10):
        for z in (5,6):
            for y in range(1,5): put(x,y,z,'court_brick')
    for x in (3,7):put(x,1,3,'garden_cypress',half='lower')
    for x in (3,7):put(x,2,3,'garden_cypress',half='upper')
    put(4,2,3,'entry_panel',lit='false')
    put(4,2,5,'entry_phone',facing='south',lit='false')
    put(5,3,3,'porch_light',lit='true')
    put(6,1,3,'parcel_locker')
    put(6,2,3,'notice_case')
    put(8,3,3,'air_unit',lit='false')
    for i in range(9):
        col = 0 if i<3 else -1 if i<6 else 1
        put(1+col,1+i%3,1,'park_swing',section=str(i))
    for x,key in [(8,'pull_up_bar'),(10,'park_stepper')]:
        for y,half in [(1,'lower'),(2,'upper')]:
            put(x,y,1,key,half=half)
    for x in (0,1,9,10):put(x,1,3,'hydrangea')


if __name__ == '__main__':
    print('entry', write_template(OUTPUT.with_name('entry.nbt'),(11,5,7),entry))
