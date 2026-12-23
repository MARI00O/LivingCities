"""Two optional retail samples. Every cash register sits on a real configured counter."""
from kitchen_template import OUTPUT,write_template
from shelter_template import string,tag


def checkout(put,x,z,shop,face='north'):
    nbt=tag(8,'id',string('livingcities:shop_counter'))+tag(8,'shop',string('livingcities:'+shop))
    put(x,1,z,'shop_counter',block_nbt=nbt,facing=face)
    put(x,2,z,'cash_register',facing='south' if face=='north' else 'north')


def tall(put,x,z,key,face='north',**props):
    for i,half in enumerate(('lower','upper')):
        put(x,1+i,z,key,half=half,facing=face,**props)


def atelier(put):
    for x in range(11):
        for z in range(6):put(x,0,z,'entry_tile')
        for y in range(1,5):put(x,y,5,'court_brick' if y<4 else 'entry_tile')
        for z in range(2,5):
            if x in (0,10):
                for y in range(1,4):put(x,y,z,'court_brick')
        if 1<=x<=9:
            if x in (3,7):put(x,3,4,'tailor_lightbox' if x==3 else 'clothing_lightbox',lit='true')
            else:put(x,3,4,'shop_fascia')
    tall(put,1,4,'bolt_rack')
    for x in (2,3):put(x,1,4,'cutting_table')
    put(2,2,4,'sewing_machine')
    tall(put,4,4,'dressing_mirror_cherry')
    tall(put,5,4,'fitting_booth',open='true')
    tall(put,6,4,'mannequin_green')
    tall(put,7,4,'clothes_rack',section='single')
    put(8,1,4,'boot_display')
    tall(put,9,4,'mannequin_red')
    put(2,1,3,'stool_cherry',facing='south')
    put(1,1,1,'shop_wrap')
    put(1,2,1,'packing_bags')
    checkout(put,2,1,'clothing_store')
    put(3,1,1,'shop_wrap')
    put(3,2,1,'case_tray')
    tall(put,9,1,'mannequin_blue')
    for x,section in [(5,'right'),(6,'middle'),(7,'left')]:
        tall(put,x,1,'clothes_rack',section=section)
    put(8,1,1,'boot_display')


SHOPS=['hardware_store','general_store','gas_station','furniture_store','grocery','bakery','pharmacy','cafe']
MARKS=['hardware','general','fuel','furniture','grocery','bakery','pharmacy','cafe']
BAYS=[['tool_wall','builder_bin','vise_bench','tool_cart'],
      ['pantry_rack','harvest_crate','display_shelf_white','bread_case'],
      ['travel_rack','shop_freezer','shop_wrap','travel_rack'],
      ['tall_bookcase_cherry','armchair_green','tv_stand_cherry','bolt_rack'],
      ['display_shelf_oak','shop_freezer','display_case','harvest_crate'],
      ['bread_case','pastry_case','cafe_counter','bread_case'],
      ['pharmacy_shelf','medicine_case','pharmacy_counter','medicine_case'],
      ['cafe_counter','pastry_case','cafe_counter','bread_case']]


def retail(put):
    for x in range(21):
        for z in range(10):put(x,0,z,'entry_tile')
        for z in (4,5):
            for y in range(1,5):put(x,y,z,'court_brick' if y<4 else 'entry_tile')
    for i,shop in enumerate(SHOPS):
        x=2+5*(i%4)
        z=3 if i<4 else 6
        front=1 if i<4 else 8
        face='north' if i<4 else 'south'
        for dx in range(-2,3):
            if dx==0:put(x,3,z,MARKS[i]+'_lightbox',lit='true',facing=face)
            else:put(x+dx,3,z,'shop_fascia',facing=face)
        for dx,key in zip((-1,0,1,2),BAYS[i]):
            if key in ['pantry_rack','tool_wall','travel_rack','tall_bookcase_cherry','bolt_rack','pharmacy_shelf']:
                tall(put,x+dx,z,key,face)
            else:put(x+dx,1,z,key,facing=face)
        if i==2:put(x+1,2,z,'case_tray',facing=face)
        if i==3:put(x+1,2,z,'tv_black',lit='true',facing=face)
        if i==5:put(x+1,2,z,'cup_station',facing=face)
        if i==7:put(x+1,2,z,'coffee_machine_black',facing=face)
        checkout(put,x,front,shop,face)
        put(x-1,1,front,'shop_wrap',facing=face)
        put(x-1,2,front,'packing_bags',facing=face)
        if i==3:put(x+1,1,front,'furniture_catalog',facing=face)


if __name__=='__main__':
    print('atelier',write_template(OUTPUT.with_name('atelier.nbt'),(11,5,6),atelier))
    print('retail',write_template(OUTPUT.with_name('retail.nbt'),(21,5,10),retail))
