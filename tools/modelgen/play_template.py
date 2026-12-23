"""Dvor, a playable swing and a separate training area."""
from kitchen_template import OUTPUT, write_template


def play(put):
    for x in range(11):
        for z in range(7):
            key = 'play_rubber' if (6 <= x <= 10 and 1 <= z <= 5) or (x <= 3 and z >= 4) else 'track_rubber'
            put(x,0,z,key)
    for i in range(9):
        col = 0 if i<3 else -1 if i<6 else 1
        put(8+col,1+i%3,3,'park_swing',section=str(i))
    for x,key in [(1,'park_stepper'),(3,'pull_up_bar')]:
        for y,half in [(1,'lower'),(2,'upper')]:
            put(x,y,5,key,half=half)
    for x,part in [(1,'foot'),(2,'head')]:
        put(x,1,1,'play_slide',part=part)
    put(5,1,3,'play_spinner',lit='false')
    put(6,1,1,'sandpit')
    put(4,1,1,'spring_pony')
    for x in (0,5,10):
        put(x,1,6,'hydrangea')
    for x in (6,7,9):
        put(x,1,6,'box_hedge')
    for x in (4,8):
        put(x,1,5,'park_bench')


if __name__ == '__main__':
    print('play', write_template(OUTPUT.with_name('play.nbt'),(11,4,7),play))
