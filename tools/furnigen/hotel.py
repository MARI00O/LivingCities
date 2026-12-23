"""Hotel Lyra. Units are sixteenths of a block. All fronts point north."""
from PIL import Image, ImageDraw

import generate_furniture as g
import riverside_materials as mats
from riverside import C, cull_internal, fill, glyphs, line, rim, tint

P = 'ly_'
PAINT = dict(plum='582e47', wine='823e52', rose='b26664', ink='232239', midnight='313054',
             violet='494566', ivory='f4e3bf', stone='c9b195', brass='c48a47', gold='efbd6d',
             honey='ffdb8d', bronze='855332', peacock='247072', marine='174755', mint='76d5bc')


class Part:
    def __init__(self):
        self.parts = []

    def b(self, x, y, z, X, Y, Z, k, front=None, side=None, top=None, back=None, glow=(), uv=None):
        layers = dict(north=front, east=side, west=side, up=top, south=back)
        use = {f:P+v for f,v in layers.items() if v}
        self.parts.append(g.Box((x,y,z), (X,Y,Z), P+k, faces=use, fit=use.keys(), glow=glow, uv=uv))

    def ready(self, name, height=16):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=n for a,b,n in zip(p.f,p.t,(32 if name == 'hotel_sign' else 16,height,16))), (name,p.f,p.t)
            for q in self.parts[:i]:
                assert not all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)), (name,p.f,p.t,q.f,q.t)
        return cull_internal(self.parts)


def desk():
    p=Part()
    b=p.b
    b(.25,0,1.25,15.75,1,14.75,'stone')
    b(0,1,1,16,1.5,15,'brass')
    b(0,1.5,1.5,16,13.25,14.5,'plum','flute',side='flute',back='staff')
    b(0,13.25,.875,16,14,15.125,'gold','rail',back='rail')
    b(0,14,0,16,16,16,'ivory','edge',side='edge',top='marble',back='edge')
    b(3.75,3.75,1,12.25,11.625,1.5,'bronze','panel')
    b(5.25,5, .875,10.75,10.5,1,'plum','crest')
    return p


def bell(ringing):
    p=Part()
    b=p.b
    b(5,0,5,11,.5,11,'ink',top='foot')
    b(5.375,.5,5.375,10.625,.875,10.625,'brass','rail',back='rail')
    b(6,.875,6,10,1.125,10,'bronze')
    b(5.5,1.125,5.5,10.5,1.5,10.5,'gold')
    b(5.875,1.5,5.875,10.125,2.25,10.125,'brass','dome',side='dome',back='dome')
    b(6.375,2.25,6.375,9.625,2.625,9.625,'gold')
    b(7,2.625,7,9,2.875,9,'honey')
    y=3 if ringing else 3.5
    b(7.75,2.875,7.75,8.25,y,8.25,'bronze')
    b(7.25,y,7.25,8.75,y+.25,8.75,'wine' if ringing else 'plum')
    b(6.625,.125,4.875,9.375,.5,5,'mint' if ringing else 'brass',glow=('north',) if ringing else ())
    return p


def marquee():
    p=Part()
    b=p.b
    b(.5,2.625,15,31.5,13.375,16,'ink')
    b(0,2.875,14.625,32,13.125,15,'brass','sign',glow=('north',))
    for x in (0,30.75):
        b(x,3.375,14.25,x+1.25,12.625,14.625,'bronze','jewel')
    for y in (2.5,13.125):
        b(1,y,14.375,31,y+.375,15,'gold')
    return p


def safe():
    p=Part()
    b=p.b
    b(2,0,4,14,.5,13.5,'rubber')
    b(1.5,.5,4,14.5,10,14,'midnight',side='vent',top='safe_top',back='back')
    b(1.5,.5,3.5,14.5,10,4,'violet','bezel')
    b(2.375,1.375,3.25,13.625,9.125,3.5,'ink','vault')
    b(4,3.25,2.875,8.875,7.25,3.25,'brass','keypad',glow=('north',))
    for y in (3.125,6.25):
        b(10.375,y,2.75,11.625,y+1,3.25,'bronze')
    b(10.5,3.375,2.25,11.5,7,2.75,'gold','lever')
    for y in (2,6.5):
        b(2, y,3,2.375,y+1.75,3.5,'brass')
    return p


def notice(quiet):
    p=Part()
    b=p.b
    b(2,1.25,15.125,14,8.75,16,'bronze')
    b(2.25,1.5,14.75,13.75,8.5,15.125,'plum' if quiet else 'marine',
      'sleep' if quiet else 'call',glow=('north',))
    for x in (2.25,12.75):
        b(x,1.5,14.375,x+1,8.5,14.75,'gold','jewel')
    b(6,1.25,14.375,10,1.5,15.125,'rose' if quiet else 'mint')
    return p


def door(opened):
    p=Part()
    b=p.b
    for x in (0,14.5):
        b(x,0,6,x+1.5,32,10,'ink','post',side='rail',back='post')
    b(1.5,30.75,6,14.5,32,10,'midnight','lintel',back='lintel')
    if not opened:
        for i,x in enumerate((1.5,8)):
            panel='left' if i else 'right'
            b(x,0,7,x+6.5,30.75,9,'plum',panel,back='right' if i else 'left')
            b(x,.75,6.625,x+6.5,1.375,7,'brass','rail')
        b(2.25,13.125,6.5,5.5,19.5,7,'ink','lock',glow=('north',))
        b(2.875,14,5.875,4.375,15.375,6.5,'bronze')
        b(3,14.375,5.25,6.625,15.125,5.875,'gold','rail')
        b(2.875,14.25,9,4.125,15.5,9.625,'bronze')
        b(3,14.375,9.625,6.625,15.125,10.125,'gold')
        b(9.75,20.5,6.875,12.75,23.5,7,'plum','crest')
    else:
        for x in (1.5,14):
            b(x,0,7,x+.5,30.75,9,'brass')
        b(.125,14.5,5.75,1.375,18.75,6,'marine','unlock',glow=('north',))
    return p


def suitcase():
    p=Part()
    b=p.b
    for x in (5,10):
        for z in (6,9):
            b(x,0,z,x+1,.75,z+1,'rubber')
    b(4.5,.75,5.625,11.5,9.25,10.375,'peacock','case',side='gusset',back='case_back')
    for x in (4.125,11.5):
        b(x,1.125,5.875,x+.375,8.875,10.125,'marine',side='gusset')
    for x in (5,10.25):
        b(x,1,5.375,x+.75,9,5.625,'marine','strap')
    for x in (6.375,9.125):
        b(x,9.25,7.5,x+.5,10.375,8.5,'steel')
    b(6.375,10.375,7.5,9.625,11,8.5,'ink')
    b(7.75,7.625,5.25,9.125,9.25,5.625,'ivory','tag')
    b(8.125,9.25,5.375,8.5,9.5,7.625,'gold')
    return p


def cart():
    p=Part()
    b=p.b
    for x in (1.5,12.25):
        for z in (3.25,11.25):
            b(x,0,z,x+2.25,2.25,z+1.5,'rubber','wheel',back='wheel')
            b(x+.5,2.25,z,x+1.75,2.875,z+1.5,'bronze')
    b(.5,2.875,2.5,15.5,3.625,13.5,'brass','rail',side='rail',back='rail')
    b(.625,3.625,2.75,15.375,4.375,13.25,'plum',top='velvet')
    # Paired arches run over the case stack. Rails sit outside the luggage.
    for z in (3.25,11.75):
        for x in (.875,14.125):
            b(x,4.375,z,x+1,19.75,z+1,'brass','pole',side='pole',back='pole')
            b(x+.125,19.75,z,x+.875,21,z+1,'gold')
        for x in (1.25,12.75):
            b(x,21,z,x+2,22,z+1,'gold')
        for x in (2.625,10.875):
            b(x,22,z,x+2.5,23,z+1,'brass')
        b(4.5,23,z,11.5,24,z+1,'gold','rail',back='rail')
    b(7.5,23,4.25,8.5,24,11.75,'brass')
    b(7.625,24,7.5,8.375,24.5,8.5,'bronze')
    b(7.25,24.5,7.25,8.75,25.625,8.75,'gold')
    b(7.625,25.625,7.625,8.375,26,8.375,'honey')
    for x in (.875,14.125):
        b(x,13,4.25,x+1,14,11.75,'brass')
    b(2,4.375,4.5,14,10.25,11.5,'wine','trunk',side='trunk_side',top='trunk_top',back='trunk')
    for x in (3.25,11.875):
        b(x,4.375,4.25,x+.875,10.25,4.5,'bronze','belt')
    b(5.25,10.25,5,13.25,16.75,10.75,'peacock','case',side='gusset',back='case_back')
    for x in (7.5,10.375):
        b(x,16.75,7.25,x+.625,17.625,8.25,'steel')
    b(7.5,17.625,7.25,11,18.25,8.25,'ink')
    b(2.5,10.25,5.375,5.25,16,10.625,'ivory','parcel',side='parcel')
    b(2.875,16,6.25,4.875,16.5,9.75,'rose')
    return p



def save(key, im):
    g.DEFAULT_TEX[P+key]=g.NS+P+key
    im.save(g.TEX_DIR/(P+key+'.png'))


def sheet(k,w=16,h=16):
    im=Image.new('RGB',(w,h),C(PAINT.get(k,k)))
    return im,ImageDraw.Draw(im)


def lyre(d,x,y):
    # A three-string lyre between the two brass arms.
    for a in (0,12):
        fill(d,x+a,y+1,x+a+2,y+2,'f6ce83')
        fill(d,x+a+1,y+3,x+a+1,y+8,'da965c')
    for a in (4,7,10):
        fill(d,x+a,y+4,x+a,y+10,'fdde8f')
    fill(d,x+2,y+3,x+12,y+3,'fff0bf')
    line(d,[(x+1,y+8),(x+4,y+11),(x+10,y+11),(x+13,y+8)],'efb869')
    fill(d,x+6,y+12,x+8,y+13,'e0a156')
    fill(d,x+4,y+14,x+10,y+14,'ffda87')


def corners(d,w,h):
    for x in (1,w-4):
        for y in (1,h-4):
            fill(d,x,y,x+2,y+2,'9e6d44')
            fill(d,x,y,x+1,y+1,'ffd687')


def paint():
    mats.register(g)
    for k in ('steel','rubber'):
        g.DEFAULT_TEX[P+k]=g.NS+mats.NAMES[k]
    for k,base in PAINT.items():
        im,d=sheet(k)
        for y,v in ((0,18),(1,9),(3,4),(12,-4),(14,-11),(15,-17)):
            fill(d,0,y,15,y,tint(base,v))
        save(k,im)
    im,d=sheet('plum')
    lyre(d,0,0)
    save('crest',im)
    im,d=sheet('plum',32,32)
    for x in range(0,32,4):
        for i,col in enumerate(('422639','915060','703c4f','593149')):
            fill(d,x+i,0,x+i,31,col)
    for y,c in ((0,'382136'),(1,'522538'),(29,'b36563'),(30,'462339'),(31,'2f2032')):
        fill(d,0,y,31,y,c)
    save('flute',im)
    im,d=sheet('plum',32,32)
    rim(d,0,0,31,31,'eebf72','986244')
    for x in (3,25):
        fill(d,x,6,x+2,25,'95514f')
        fill(d,x+1,9,x+1,22,'ce8f55')
    for y in (2,29):
        fill(d,8,y,23,y,'efb975')
    save('panel',im)
    im,d=sheet('plum',32,32)
    for y in (2,11,20):
        fill(d,1,y,30,y+8,'3a2236')
        fill(d,2,y+1,29,y+7,'743b51')
        fill(d,12,y+3,19,y+4,'efba76')
        fill(d,12,y+5,19,y+5,'a56542')
    save('staff',im)
    im,d=sheet('ivory',32,32)
    for x,y in [(-8,2),(4,16),(18,1),(24,17),(-10,22)]:
        line(d,[(x,y),(x+3,y+1),(x+7,y+6),(x+12,y+7),(x+15,y+10)],'dfc8a9')
        line(d,[(x+7,y+6),(x+8,y+10),(x+10,y+12)],'ecd6b6')
        line(d,[(x+3,y),(x+8,y+5),(x+11,y+5)],'fff1d2')
    for y,col in ((0,'fff6d8'),(31,'bf9f82')):
        fill(d,0,y,31,y,col)
    save('marble',im)
    for name,colors in [('edge',('fff3d4','f5dec2','e0c3a5','b4957c')),
                         ('rail',('ffde96','dd9c47','c7853d','84502c'))]:
        im,d=sheet('ink')
        for i,col in enumerate(colors):
            fill(d,0,i*4,15,i*4+3,col)
        save(name,im)
    for name,colors in [('pole',('855531','b77e4c','fcd886','d6934d','90532f')),
                        ('lever',('8c552f','c79152','ffde91','d09451','8c552f')),
                        ('dome',('a56739','e19a52','fee4a3','e2af62','94552f'))]:
        im,d=sheet('brass')
        for i,col in enumerate(colors):
            fill(d,i*3,0,i*3+3,15,col)
        fill(d,6,2,7,4,'fff1bd')
        save(name,im)
    im,d=sheet('ink')
    rim(d,0,0,15,15,'685270','0f1422')
    corners(d,16,16)
    save('foot',im)
    im,d=sheet('midnight',64,32)
    rim(d,0,0,63,31,'efbb67','b37a48')
    for y in (5,25):
        fill(d,10,y,53,y,'935958')
        fill(d,18,y,44,y,'dfac70')
    lyre(d,7,8)
    for index,letter in enumerate([(7,9,9,9,9,9,17),(17,17,19,21,25,17,17),
                                    (30,17,17,30,16,16,16),(14,17,17,31,17,17,17)]):
        for y,row in enumerate(letter):
            for x in range(5):
                if row & (16>>x):
                    u,v=27+index*7+x,9+2*y
                    fill(d,u,v,u,v+1,'ffdea0')
    save('sign',im)
    im,d=sheet('brass')
    for i,c in enumerate(('774533','e5a159','ffe39a','b37840')):
        fill(d,4*i,0,4*i+3,15,c)
    for y in (1,13):
        fill(d,0,y,15,y+1,'885130')
    save('jewel',im)
    paint_door()
    paint_bags()


def paint_door():
    for key in ('left','right'):
        im,d=sheet('plum',16,64)
        for x,t in enumerate(('522a3d','5c3046','5e3549','64384c','5a3043','613047','5d3448','542b40')):
            fill(d,2*x,0,2*x+1,63,t)
        for y,Y in ((3,24),(27,58)):
            rim(d,1,y,14,Y,'321f30','9d5960')
            rim(d,2,y+1,13,Y-1,'a46051','402339')
            for x in (4,11):
                fill(d,x,y+3,x,Y-3,'874558')
        fill(d,0 if key=='left' else 15,0,0 if key=='left' else 15,63,'261e32')
        fill(d,0,59,15,60,'66304a')
        save(key,im)
    im,d=sheet('ink')
    for x,c in [(0,'aa7753'),(2,'684257'),(6,'38304e'),(8,'372b49'),(13,'d3914d')]:
        fill(d,x,0,x+1,15,c)
    save('post',im)
    im,d=sheet('midnight',32,16)
    for y,c in ((0,'e7b26c'),(2,'d89551'),(12,'212035')):
        fill(d,0,y,31,y+1,c)
    save('lintel',im)
    im,d=sheet('ink',16,32)
    rim(d,0,0,15,31,'d6a165','77553a')
    fill(d,3,3,12,4,'ffa45d')
    for i in range(3):
        x=4+3*i
        line(d,[(x,9-i),(x+1,10-i),(x+1,12+i),(x,13+i)],'9fd5c4')
    fill(d,2,18,13,19,'4b475a')
    save('lock',im)
    im,d=sheet('marine')
    line(d,[(2,8),(6,12),(13,4)],'b3ffe2')
    fill(d,2,1,13,2,'65e7af')
    save('unlock',im)
    for state in ('sleep','call'):
        quiet=state=='sleep'
        im,d=sheet('plum' if quiet else 'marine',32,16)
        rim(d,0,0,31,15,'d09b5f','755134')
        if quiet:
            d.ellipse((6,2,17,13),fill=C('ffc77f'))
            d.ellipse((10,1,18,10),fill=C(PAINT['plum']))
            for x,y in ((17,6),(21,4)):
                line(d,[(x,y),(x+3,y),(x,y+3),(x+3,y+3)],'fff3bd')
        else:
            fill(d,9,6,15,10,'ffcf7e')
            fill(d,10,4,14,5,'ffdca1')
            fill(d,8,10,16,10,'ffdf98')
            fill(d,11,12,13,12,'f1bc64')
            line(d,[(18,8),(20,10),(24,5)],'89e1bb')
        save(state,im)
    im,d=sheet('midnight',32,32)
    rim(d,1,1,30,30,'646182','1d1b32')
    corners(d,32,32)
    save('back',im)
    im,d=sheet('midnight')
    for y in (8,10,12):
        fill(d,3,y,12,y+1,'504f6e')
        fill(d,3,y,12,y,'221f34')
    save('vent',im)
    im,d=sheet('midnight',32,32)
    rim(d,0,0,31,31,'605579','141831')
    fill(d,19,2,29,4,'474465')
    save('safe_top',im)
    im,d=sheet('violet',32,32)
    rim(d,0,0,31,31,'807797','262137')
    rim(d,2,2,29,29,'201b32','6f6483')
    save('bezel',im)
    im,d=sheet('midnight',32,32)
    rim(d,0,0,31,31,'5f587d','0f1a31')
    fill(d,4,5,8,6,'dca666')
    fill(d,4,8,11,8,'a66842')
    save('vault',im)
    im,d=sheet('ink')
    rim(d,0,0,15,15,'ffda91','98633c')
    fill(d,2,2,13,4,'235055')
    for i in range(4):
        fill(d,3+3*i,3,4+3*i,3,'93f7c7')
        for y in (6,9,12):
            fill(d,2+3*i,y,3+3*i,y+1,'ddbf8b' if i==3 else '99a8ba')
    save('keypad',im)
    im=Image.new('RGBA',(32,32),(0,0,0,0))
    d=ImageDraw.Draw(im)
    fill(d,1,7,30,24,'1e2039')
    fill(d,2,6,29,25,'1e2039')
    fill(d,2,7,29,23,'294c60')
    fill(d,2,8,29,22,'256a70')
    fill(d,2,20,29,22,'154258')
    for y in range(11):
        fill(d,20-y,8+y,22-y,8+y,'2c797b')
    lyre(d,2,7)
    for x in (19,22,25):
        line(d,[(x,11),(x+1,12),(x+1,14),(x,15)],'fae4a5')
    fill(d,20,18,27,19,'dd9851')
    fill(d,2,23,29,23,'ffc979')
    im.save(g.ASSETS/'textures/item/hotel_card.png')


def paint_bags():
    for k in ('case','case_back','gusset'):
        im,d=sheet('peacock',32,32)
        rim(d,0,0,31,31,'4b918f','16434f')
        for x in range(3,29,4):
            fill(d,x,3,x,28,'1e5c63')
            fill(d,x+1,4,x+2,27,'328783')
        if k=='case':
            fill(d,10,14,21,24,'194555')
            fill(d,11,14,20,22,'87cabb')
            fill(d,11,19,20,22,'e4b465')
            line(d,[(12,20),(16,16),(19,20)],'f8ebbb')
            fill(d,17,16,18,17,'fff3be')
        if k=='gusset':
            fill(d,13,0,17,31,'1c434d')
            for y in range(1,32,2):
                fill(d,14,y,16,y,'83a59c')
            fill(d,13,8,17,12,'f7c276')
        corners(d,32,32)
        save(k,im)
    for k,col in [('strap','marine'),('belt','bronze')]:
        im,d=sheet(col)
        fill(d,2,0,4,15,'b19768' if k=='belt' else '3b7072')
        rim(d,1,4,14,7,'ffe0a2','b48345')
        save(k,im)
    im,d=sheet('ivory')
    fill(d,1,1,14,3,'eb9858')
    for x in (3,5,6,9,12):
        fill(d,x,7,x,12,'21293e')
    save('tag',im)
    im,d=sheet('ink')
    for r,c in ((1,'433b4a'),(3,'e2ad62'),(5,'413348'),(7,'baa272')):
        d.ellipse((r,r,15-r,15-r),fill=C(c))
    save('wheel',im)
    im,d=sheet('wine',32,16)
    fill(d,0,5,31,6,'58283f')
    fill(d,0,7,31,7,'a35759')
    for x in (8,20):
        fill(d,x,4,x+3,9,'e4b061')
        fill(d,x+1,6,x+2,7,'784534')
    fill(d,12,9,19,11,'512639')
    fill(d,13,10,18,10,'e5b573')
    corners(d,32,16)
    save('trunk',im)
    for name in ('trunk_side','trunk_top'):
        im,d=sheet('wine',32,16)
        if name=='trunk_side':
            fill(d,0,5,31,6,'58283f')
            rim(d,10,7,21,10,'d8945b','652c45')
        else:
            for x in (3,26):
                fill(d,x,0,x+2,15,'805032')
        corners(d,32,16)
        save(name,im)
    im,d=sheet('plum',32,32)
    rim(d,1,1,30,30,'a46461','311e34')
    save('velvet',im)
    im,d=sheet('ivory')
    fill(d,6,0,8,15,'b6615b')
    fill(d,0,6,15,7,'c06759')
    save('parcel',im)


def generate():
    paint()
    for name,m,opened in [('hotel_door',door(False),False),('hotel_door',door(True),True),('luggage_cart',cart(),False)]:
        parts=m.ready(name,32)
        lower=g.clip(parts,1,0,16,0,continuous_y=True)
        upper=g.clip(parts,1,16,32,16,continuous_y=True)
        suffix='_open' if opened else ''
        g.write_model(name+'_lower'+suffix,lower,P+'plum')
        g.write_model(name+'_upper'+suffix,upper,P+'plum')
        if not opened:
            g.write_model(name+'_item',lower+[v.shifted(dy=16) for v in upper],P+'plum','cutout',g.DISPLAY_TALL)
    parts=marquee().ready('hotel_sign')
    a=g.clip(parts,0,0,16,0,continuous_x=True)
    b=g.clip(parts,0,16,32,16,continuous_x=True)
    g.write_model('hotel_sign_foot',a,P+'brass')
    g.write_model('hotel_sign_head',b,P+'brass')
    g.write_model('hotel_sign_item',[v.shifted(dx=-8) for v in a]+[v.shifted(dx=8) for v in b],
                  P+'brass','cutout',g.DISPLAY_WIDE)
    for name,piece,k in [('hotel_desk',desk,'plum'),('hotel_safe',safe,'midnight'),('suitcase',suitcase,'peacock')]:
        g.write_model(name,piece().ready(name),P+k)
    for name,piece,k in [('hotel_bell',bell,'gold'),('quiet_sign',notice,'brass')]:
        for active in (False,True):
            g.write_model(name+('_on' if active else ''),piece(active).ready(name),P+k)
    return 18


if __name__=='__main__':
    generate()

