"""Two storeys and four different balconies with a rear stair for the optional test facade."""
from kitchen_template import OUTPUT, write_template


def balcony(put):
    for x in range(13):
        for y in range(9):
            dist=min(abs(x-3),abs(x-9))
            if y%4 == 0:
                for z in range(2,5):put(x,y,z,'entry_tile')
            elif y%4 == 3 or dist>1:
                put(x,y,2,'court_brick')
            elif dist:
                put(x,y,2,'balcony_window',lit='false')
        for z in (3,4):
            if x in (0,12):
                for y in (1,2,3,5,6,7):put(x,y,z,'court_brick')
        if x in (2,3,4,8,9,10):
            for y in (0,4,8):
                put(x,y,1,'entry_tile')
                put(x,y,0,'balcony_edge')
    for x in range(5):put(x,x,5,'court_brick')
    for x in (0,12):
        for y in range(9):
            put(x,y,1,'rain_shoe' if y==0 else 'rain_hopper' if y==8 else 'rain_pipe')
    for x in (3,9):
        for y in (1,5):
            put(x,y+2,3,'porch_light',lit='true',facing='south')
    put(6,3,1,'air_unit',lit='false')
    put(6,6,1,'air_unit',lit='true')
    for center,base,style in [(3,0,3),(9,0,1),(3,4,2),(9,4,0)]:
        rail='balcony_glass' if style>=2 else 'balcony_rail'
        for dx in (-1,0,1):
            x=center+dx
            flowers=(style==0 and dx!=0) or (style==3 and dx==0)
            put(x,base+1,0,'flower_rail' if flowers else rail)
            if dx:
                face='east' if dx<0 else 'west'
                put(x,base+1,1,rail,facing=face)
                if style==2:
                    for h in (2,3):put(x,base+h,1,'balcony_window',lit='false',facing=face)
            if style==2:
                for h in (2,3):put(x,base+h,0,'balcony_window',lit='false')
            if style==1 and dx:put(x,base+2,0,'laundry_line',lit='true')
            if style==3:put(x,base+3,1,'striped_awning',lit='true')


if __name__ == '__main__':
    print('balcony', write_template(OUTPUT.with_name('balcony.nbt'),(13,9,6),balcony))
