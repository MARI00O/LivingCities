"""Kvartal estate showroom. The three maquettes share a brass-edged display base."""
from PIL import Image, ImageDraw

import generate_furniture as g
import riverside_materials as mats
from riverside import C, cull_internal, fill, glyphs, line, rim, tint

P = 'kv_'
PAINT = dict(ink='1b3039', fir='17434a', pine='286261', lagoon='32887e', cloud='e5dcc3',
             brass='cc8541', sun='f9c26a', clay='bd5337', red='853b34', blue='436886',
             leaf='508457', turf='83af68', wall='ebbc7e', sage='92b9a2')


class Part:
    def __init__(self):
        self.parts = []

    def b(self,x,y,z,X,Y,Z,k,front=None,side=None,top=None,back=None,glow=()):
        faces = dict(north=front,east=side,west=side,up=top,south=back)
        use = {f:P+v for f,v in faces.items() if v}
        self.parts.append(g.Box((x,y,z),(X,Y,Z),P+k,faces=use,fit=use.keys(),glow=glow))

    def ready(self,width=16,height=16):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=n for a,b,n in zip(p.f,p.t,(width,height,16))), (p.f,p.t)
            for q in self.parts[:i]:
                assert not all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)), (p.f,p.t,q.f,q.t)
        return cull_internal(self.parts)


def base(on,kind):
    p=Part()
    b=p.b
    b(1,0,1.25,15,.5,14.75,'ink')
    b(.5,.5,.75,15.5,1.5,15.25,'fir',kind+'_tag','bead',back='bead')
    b(.75,1.5,1,15.25,1.875,15,'sun' if on else 'brass',top=kind+'_lot',
      glow=('north','east','west') if on else ())
    return p


def tree(b,x,z,h):
    b(x-.25,1.875,z-.25,x+.25,h,z+.25,'ash')
    b(x-1,h,z-1,x+1,h+1.875,z+1,'leaf','hedge','hedge',top='canopy',back='hedge')
    b(x-.625,h+1.875,z-.625,x+.625,h+2.5,z+.625,'turf',top='canopy')


def cottage(on):
    p=base(on,'garden')
    b=p.b
    a='_lit' if on else ''
    light=('north','south','east','west') if on else ()
    b(4,1.875,4,12,2.25,12.5,'ink')
    b(4,2.25,4,12,6.25,12.5,'wall','home'+a,'home_side'+a,back='home_back'+a,glow=light)
    b(6.875,1.875,3,9.125,2.25,4,'cloud')
    b(6.5,5,3.125,9.5,5.375,4,'red','trim',top='tile')
    for i in range(4):
        y=6.25+i*.875
        x=3.25+i
        b(x,y,3.5,16-x,y+.875,13,'clay','gable'+str(i),'tile',top='tile',back='gable'+str(i))
    b(7.375,9.75,3.5,8.625,10.125,13,'red')
    b(9.875,9.75-.875,9.625,11.125,10.25,11,'red','flue',side='flue')
    b(9.75,10.25,9.5,11.25,10.625,11.125,'cloud',top='stack')
    tree(b,2,9,3.375)
    tree(b,13.875,5.375,3.75)
    for x in (4,9.75):b(x,1.875,2.5,x+2.25,2.75,3.5,'leaf','flowers',top='canopy')
    return p


def tower(on):
    p=base(on,'street')
    b=p.b
    a='_lit' if on else ''
    light=('north','south','east','west') if on else ()
    b(3,1.875,5,9,14.375,12.5,'blue','tower'+a,'side'+a,back='side'+a,glow=light)
    for y in (4,6.375,8.75,11.125,13.5):
        b(3,y,4.125,9,y+.375,5,'cloud',front='balcony')
    for x in (3,8.5):
        b(x,1.875,4.375,x+.5,4,5,'wall')
    b(2.625,14.375,4.375,9.375,15,12.875,'cloud','cornice',top='roof')
    b(4.875,15,7,8,15.875,10.75,'fir',top='fan')
    b(9,1.875,6.5,13.25,9,12.5,'wall','annex'+a,'annex_side'+a,back='annex'+a,glow=light)
    b(9,9,6.25,13.5,9.5,12.75,'cloud',top='garden_roof')
    b(10,9.5,10,12.75,10.375,12,'leaf',top='canopy')
    b(9.75,1.875,5.375,12.625,2.375,6.5,'cloud')
    tree(b,13.25,3.75,3.375)
    b(1.25,1.875,8,2.5,3.125,12.5,'leaf','hedge','hedge',top='canopy')
    return p


def shop(on):
    p=base(on,'plaza')
    b=p.b
    a='_lit' if on else ''
    b(2.25,1.875,5.75,13.75,7.625,13.5,'pine','shop'+a,'retail',back='door',glow=('north',) if on else ())
    b(1.875,7.625,5.375,14.125,8.25,13.875,'cloud','trim',top='roof')
    b(3,8.25,6.5,6.5,9.125,9.875,'ink','vents',top='fan')
    b(2,6.375,4.5,14,7,5.75,'red','stripes',top='stripes')
    b(2,5.625,3.25,14,6.375,4.5,'clay','stripes',top='stripes')
    b(2,5.125,3.25,14,5.625,3.625,'red','fringe')
    b(5,8.25,5.75,11,9.875,6.375,'fir','market',glow=('north',) if on else ())
    for x in (2.375,12.875):b(x,1.875,3.625,x+.625,5.625,4.25,'cloud')
    b(4.5,1.875,4.375,7.75,3,5.5,'brass','crate',top='fruit')
    b(9.5,1.875,2.75,11.25,4.125,3.375,'ash','menu')
    b(9.5,1.875,3.375,11.25,2.375,4.25,'ash')
    return p


def easel(on):
    p=Part()
    b=p.b
    for x in (2,12.25):
        b(x-.25,0,2.75,x+2,.75,14.5,'rubber')
        b(x, .75,3,x+1.75,1.5,14.25,'brass')
        b(x,1.5,7.25,x+1.75,27,9.25,'ash','post','post',back='post')
    b(3.75,5,7.75,12.25,6,9,'fir')
    b(.75,8,5.75,15.25,28.75,7.25,'fir',side='bead',back='easel_back')
    b(1.25,8.5,5.375,14.75,28.25,5.75,'cloud','district' if on else 'floorplan',glow=('north',) if on else ())
    b(.5,7.5,3,15.5,8,7.25,'brass',top='tray')
    b(.75,28.75,5.5,15.25,29.375,7.5,'brass')
    b(5,27.875,5,11,29.375,5.375,'ink','clip')
    b(6,29.375,5.125,10,30.125,6.75,'brass','pin')
    b(3,8,3.5,8.75,8.5,4,'clay','pencil')
    b(10,8,3.5,12.5,8.625,4.75,'sage')
    return p


def keys(on):
    p=Part()
    b=p.b
    b(1,0,7,15,.875,15.75,'ink')
    b(1.5,.875,13.25,14.5,14.5,15.75,'fir','hooks',side='bead',back='easel_back')
    for x in (1,14):
        b(x,.875,9.375,x+1,14.5,13.25,'pine','post')
    b(.75,14.5,9,15.25,15.25,16,'brass')
    for i in range(3):
        x=3.125+i*3.875
        b(x+.75,10.625 if on and i==1 else 11.25,11.875,x+1.5,12,13.25,'brass')
        y=9.125 if on and i==1 else 9.5
        b(x,y,11.25,x+2.25,y+2.375,11.875,('clay','lagoon','blue')[i],'tag'+str(2-i))
        b(x+.75,y-3,11.375,x+1.375,y,11.875,'sun')
        b(x+1.375,y-3,11.375,x+2.125,y-2.25,11.875,'brass')
        b(x+1.375,y-1.875,11.375,x+1.875,y-1.375,11.875,'brass')
    b(2,.875,9.75,14,4,13.25,'pine','slots')
    b(4.75,4,10,11.25,4.625,11.125,'sun' if on else 'ink','indicator_on' if on else 'indicator')
    return p


def desk():
    p=Part()
    b=p.b
    for x in (1.125,13.125):
        b(x,0,1.5,x+1.75,1,14.5,'brass')
        b(x,1,2,x+1.75,14.25,14,'fir',side='joinery')
    b(2.875,3.5,3,13.125,9.25,4,'pine','slats')
    b(2.875,9.25,2,13.125,14.25,14,'pine','drawer','joinery',back='slats')
    b(6,11.5,1.5,10,12,2,'brass','pull')
    b(.5,14.25,.875,15.5,14.75,15.125,'brass')
    b(0,14.75,0,16,16,16,'cloud','limestone','limestone',top='stone',back='limestone')
    return p


def chair():
    p=Part()
    b=p.b
    for x in (2.25,12.25):
        for z in (2.5,11.5):
            b(x,0,z,x+1.5,1.25,z+1.5,'brass')
            b(x,1.25,z,x+1.5,5.5,z+1.5,'ash')
    b(1.5,5.5,2,14.5,6.25,14.5,'red')
    b(2.5,6.25,1.5,13.5,8.375,12.5,'clay','welt',top='velvet')
    for x in (1,13.5):
        b(x,6.25,2.75,x+1.5,11,14,'clay','welt','arm',top='welttop')
    b(2.5,6.25,12.5,13.5,15.5,15,'red',back='sewn')
    b(2.5,8.375,11.375,13.5,15.625,12.5,'clay','cushion')
    return p


def citrus():
    p=Part()
    b=p.b
    b(4.5,0,4.5,11.5,.75,11.5,'fir')
    b(4,.75,4,12,1.25,12,'brass')
    b(3.75,1.25,3.75,12.25,5.25,12.25,'cloud','pot','pot',back='pot')
    b(3.375,5.25,3.375,12.625,6.125,12.625,'pine','rim','rim',top='soil',back='rim')
    b(7.375,6.125,7.375,8.625,11.25,8.625,'ash','bark','bark',back='bark')
    b(5,8,7.5,7.375,8.875,8.5,'ash')
    b(8.625,9.25,7.5,10,10.125,8.5,'ash')
    for x,y,z,X,Y,Z in ((2,8.875,5,7.375,12.625,11),(8.625,10.125,4.5,14.25,14.25,11.75),
                        (4.75,12.625,5.75,8.625,15.875,10.5),(5,11.25,2.25,10,14.5,4.5),
                        (6,11.25,4.5,8.625,12.625,5),(7.375,11.25,10.5,8.625,14,13.75)):
        b(x,y,z,X,Y,Z,'leaf','leaves','leaves2',top='crown',back='leaves2')
    for x,y,z in [(3.125,9.125,3.625),(11.375,10.75,3.125),(6.25,11.625,.875),(12.125,12.25,11.75)]:
        b(x,y,z,x+1.375,y+1.375,z+1.375,'sun','orange','orange',top='zest',back='orange')
    return p


def sign():
    p=Part()
    b=p.b
    b(0,3.25,14.75,32,12.75,16,'fir','logo',back='slats')
    for y in (2.75,12.75):b(0,y,14.375,32,y+.5,16,'brass')
    return p



def save(key, im):
    g.DEFAULT_TEX[P+key]=g.NS+P+key
    im.save(g.TEX_DIR/(P+key+'.png'))


def sheet(k,w=16,h=16):
    im=Image.new('RGB',(w,h),C(PAINT.get(k,k)))
    return im,ImageDraw.Draw(im)


FONT={**glyphs,'Р':(6,5,6,4,4),'О':(2,5,5,5,2),'Т':(7,2,2,2,2),'М':(5,7,5,5,5),'А':(2,5,7,5,5),'К':(5,5,6,5,5),'В':(6,5,6,5,6),'Л':(3,5,5,5,5),'Д':(3,5,5,7,5),'Е':(7,4,6,4,7),'С':(3,4,4,4,3)}


def label(d,x,y,chars,col,n=1):
    for ch in chars:
        for j,row in enumerate(FONT[ch]):
            for i in range(3):
                if row & (4>>i):
                    u,v=x+i*n,y+j*n
                    fill(d,u,v,u+n-1,v+n-1,col)
        x+=4*n


def studs(d,w,h):
    for x in (1,w-3):
        for y in (1,h-3):
            fill(d,x,y,x+1,y+1,'26333a')
            fill(d,x,y,x+1,y,'bbccc3')


def arc(d,x,y,r,colour):
    d.ellipse((x-r,y-r,x+r,y+r),fill=C(colour))


def plate(base,w=32,h=16):
    im,d=sheet(base,w,h)
    col=PAINT.get(base,base)
    rim(d,0,0,w-1,h-1,tint(col,27),tint(col,-34))
    return im,d


def paint():
    mats.register(g)
    for k in ('steel','rubber','ash'):
        g.DEFAULT_TEX[P+k]=g.NS+mats.NAMES[k]
    for k,c in PAINT.items():
        im,d=sheet(k)
        for y,n in ((0,18),(1,8),(3,3),(12,-4),(14,-11),(15,-17)):
            fill(d,0,y,15,y,tint(c,n))
        save(k,im)
    im,d=plate('fir',64,20)
    # A house and the cutout of a key share the same roof.
    for i in range(6):fill(d,8-i,4+i,9+i,4+i,'ffc161')
    fill(d,4,10,13,15,'e99c4e')
    fill(d,7,10,10,12,'194543')
    fill(d,8,13,9,15,'194543')
    fill(d,16,3,16,16,'477973')
    letters={'К':(17,18,20,24,20,18,17),'В':(30,17,17,30,17,17,30),'А':(14,17,17,31,17,17,17),
             'Р':(30,17,17,30,16,16,16),'Т':(31,4,4,4,4,4,4),'Л':(15,9,9,9,9,9,17)}
    for i,ch in enumerate('КВАРТАЛ'):
        for y,bits in enumerate(letters[ch]):
            for dx in range(5):
                if bits & (16>>dx):
                    x=20+6*i+dx
                    fill(d,x,6+y,x,6+y,'fff0cd')
    save('logo',im)

    for i,key in enumerate(('garden','street','plaza')):
        im,d=plate('fir',32,4)
        for x in (2,25):fill(d,x,1,x+4,2,'50877d')
        for x in range(i+1):fill(d,15+x*3-i*2,1,16+x*3-i*2,2,'ffd789')
        save(key+'_tag',im)
        im,d=plate(('turf','sage','cloud')[i],32,32)
        fill(d,1,1,30,4,'969c93')
        fill(d,2,4,29,4,'f9eed1')
        if i==0:
            fill(d,14,4,17,13,'e3d2a4')
            for x in (3,8,20,25):fill(d,x,25,x+2,28,'609563')
        elif i==1:
            fill(d,10,4,12,10,'ead6b0')
            fill(d,20,4,24,16,'ead6b0')
            fill(d,7,27,25,29,'699779')
        else:
            for x in range(1,30,4):fill(d,x,5,x,30,'bfbaa7')
            fill(d,5,8,27,8,'b9b3a5')
        for x in (2,27):fill(d,x,2,x+2,2,'fee6ac')
        save(key+'_lot',im)

    for on in (False,True):
        a='_lit' if on else ''
        def window(d,x,y,w,h,odd=0):
            fill(d,x,y,x+w-1,y+h-1,'203b49')
            fill(d,x+1,y+1,x+w-2,y+h-2,('ffcf72' if not odd else 'fff0b0') if on else ('70b6c0' if not odd else '558796'))
            fill(d,x+1,y+1,x+w-2,y+1,'fff1c8' if on else 'b2d8d0')
            fill(d,x,y+h-1,x+w-1,y+h-1,'c28350')
            if w>=7:fill(d,x+w//2,y,x+w//2,y+h-2,'365561')
        for key in ('home','home_side','home_back'):
            im,d=plate('wall',32,16)
            for x in (1,29):fill(d,x,1,x+1,14,'ca8956')
            fill(d,0,1,31,2,'bf784e')
            if key=='home':
                window(d,4,4,7,8)
                window(d,21,4,7,8)
                fill(d,12,3,19,15,'1d4e50')
                window(d,13,4,6,6)
                fill(d,17,11,18,11,'f9c073')
            elif key=='home_side':
                window(d,7,4,8,9,1)
                window(d,17,4,8,9)
            else:
                window(d,5,4,10,8)
                window(d,19,4,7,8,1)
            save(key+a,im)
        for key,w,h,cols,rows,basecol in [('tower',24,48,3,5,'blue'),('side',24,48,2,5,'fir'),('annex',16,28,2,3,'wall'),('annex_side',24,28,3,3,'wall')]:
            im,d=plate(basecol,w,h)
            for row in range(rows):
                y=2+row*9
                for c in range(cols):
                    x=(w//cols)*c+(w//cols-6)//2
                    window(d,x,y,6,7,(row+c)%2)
                fill(d,0,y+7,w-1,y+7,'c6bc99' if key!='side' else '3f7375')
            if key=='tower':
                fill(d,8,39,15,47,'202e39')
                fill(d,9,40,14,47,'ffcf83' if on else '4d9d9a')
                fill(d,12,40,12,47,'2a464b')
            save(key+a,im)
        im,d=plate('fir',40,20)
        for x in (2,25):window(d,x,4,13,13)
        fill(d,16,3,23,19,'e0b267')
        window(d,17,4,6,13)
        for x in (4,8,11,28,33):
            fill(d,x,12,x+1,14,'e77643' if x%2==0 else '87b47c')
        save('shop'+a,im)

    for n in range(4):
        w=38-8*n
        im,d=plate('red',w,4)
        fill(d,4,0,w-5,3,'e4b372')
        if n in (0,1):
            fill(d,w//2-2,1,w//2+1,3,'39606c')
            fill(d,w//2,1,w//2,3,'a6d9cd')
        else:fill(d,5,2,w-6,2,'bc744b')
        save('gable'+str(n),im)
    for k in ('tile','roof','stack','fan','garden_roof','canopy','hedge','flowers','fruit'):
        col={'tile':'clay','roof':'ink','stack':'wall','fan':'blue','garden_roof':'sage','fruit':'brass'}.get(k,'leaf')
        im,d=plate(col,16,16)
        if k=='tile':
            for y in range(3,16,4):
                fill(d,0,y,15,y,'813f36')
                for x in range((y//4%2)*3,16,6):fill(d,x,y-3,x,y-1,'dd7449')
        elif k in ('stack','fan'):
            fill(d,2,2,13,13,'172f39')
            if k=='fan':
                for x in range(3,14,2):fill(d,x,3,x,12,'95aaa6')
                fill(d,3,8,13,9,'46646c')
        elif k=='roof':
            rim(d,1,1,14,14,'889396','49636e')
            fill(d,6,3,10,13,'3c5762')
        elif k=='garden_roof':
            for y in (4,9):fill(d,1,y,14,y,'dce3b9')
            fill(d,2,1,6,13,'67946d')
        else:
            for x,y in ((1,6),(4,1),(10,4),(7,10),(12,11),(2,12)):
                fill(d,x,y,x+2,y+2,{'flowers':'ffcf79','fruit':'f58845','hedge':'629351','canopy':'8ebb55'}[k])
                fill(d,x,y,x+1,y,'ffd9a1' if k=='fruit' else '9cbe68')
        save(k,im)
    for k in ('retail','door','market','fringe','stripes','vents','crate','menu','flue','balcony','cornice','trim'):
        im,d=plate({'flue':'red','crate':'brass','balcony':'cloud','cornice':'cloud','trim':'cloud'}.get(k,'fir'),16,8)
        if k in ('fringe','stripes'):
            for x in range(0,16,2):fill(d,x,0,x+1,7,'ef7245' if x%4==0 else 'ffedbc')
            if k=='fringe':fill(d,0,6,15,7,'a54c3c')
        elif k=='market':
            for x in (2,6,10):fill(d,x,2,x+2,5,'ffd677' if x!=6 else 'e47447')
        elif k=='retail':
            for x in (2,7,12):fill(d,x,2,x+1,5,'77adaa')
        elif k=='door':
            fill(d,2,2,6,7,'895040')
            fill(d,10,2,14,4,'6fa2a2')
        elif k=='menu':
            for y in (1,3,5):fill(d,2,y,13-y,y,'ffe4a3')
        elif k=='vents':
            for y in (2,4,6):fill(d,2,y,13,y,'132736')
        else:
            c={'crate':'885037','flue':'ce7547','balcony':'9db6b6','cornice':'b4a57f','trim':'d3925b'}[k]
            for x in range(2,16,4):fill(d,x,1,x,6,c)
            fill(d,0,6,15,6,c)
        save(k,im)

    # Survey sheets have their own 64-pixel vertical grid, split continuously at block height.
    for town in (False,True):
        im,d=plate('cloud' if town else '224c66',48,64)
        if town:
            for x in (4,19,34):
                for y in (9,25,41):
                    fill(d,x,y,x+10,y+11,'a8c88e' if (x+y)%3 else 'e6aa80')
                    fill(d,x+2,y+2,x+7,y+8,'b78567' if y==25 else '649899')
                    fill(d,x+2,y+2,x+7,y+3,'38666b')
            for x in (15,30):fill(d,x,8,x+2,54,'fff6d8')
            for y in (21,37):fill(d,2,y,45,y+2,'fff6d8')
            line(d,[(5,47),(16,47),(16,22),(35,22),(35,14)],'b34333')
            arc(d,35,13,5,'cc4f38')
            arc(d,35,13,2,'fff9da')
            fill(d,5,56,41,57,'4b7f7a')
            label(d,6,2,'02','195350')
        else:
            for x in range(3,47,5):fill(d,x,1,x,62,'305873')
            for y in range(3,63,5):fill(d,1,y,46,y,'305873')
            for x,y,X,Y in ((5,10,42,49),(5,10,22,28),(22,10,42,21),(5,28,17,49),(29,21,42,34)):
                d.rectangle((x,y,X,Y),outline=C('f4edcf'),width=2)
            for x,y,X,Y in ((12,27,15,28),(21,19,22,22),(35,20,38,21),(16,40,17,43),(26,48,31,49),(30,33,33,34)):
                fill(d,x,y,X,Y,'224c66')
            for x,y,X,Y in ((8,13,18,16),(8,18,12,21),(32,24,39,26),(8,32,13,42),(23,38,32,42),(26,13,39,18)):
                rim(d,x,y,X,Y,'9edcd5','88c5bd')
            fill(d,6,54,30,55,'99d8d3')
            fill(d,6,58,21,59,'99d8d3')
            label(d,6,3,'01','ffd271')
            label(d,35,55,'48','ffd271')
        save('district' if town else 'floorplan',im)
    for k in ('hooks','slots','easel_back','slats','drawer','joinery','stone','cushion','sewn','velvet','arm'):
        col={'stone':'cloud','cushion':'clay','sewn':'red','velvet':'clay','arm':'clay','drawer':'pine','easel_back':'ink'}.get(k,'fir')
        im,d=plate(col,32,32)
        if k=='stone':
            for x,y in ((4,10),(22,21),(16,2),(2,27)):
                line(d,[(x,y),(x+3,y+1),(x+5,y+1),(x+7,y+3)],'cfc4aa')
                fill(d,x,y-1,x+2,y-1,'f7eaca')
        elif k=='slats':
            for x in range(2,31,4):
                fill(d,x,1,x,30,'376565')
                fill(d,x+1,1,x+1,30,'112d32')
        elif k=='hooks':
            for x in (6,15,24):
                fill(d,x,3,x+2,4,'dfb574')
                fill(d,x,7,x+2,16,'2f6869')
            fill(d,2,22,29,23,'142e39')
        elif k=='slots':
            for x in (2,12,22):
                fill(d,x,5,x+7,23,'122d33')
                fill(d,x+1,7,x+6,10,'e5dbb0')
                fill(d,x+2,17,x+5,18,'c0a266')
        elif k in ('cushion','sewn','velvet','arm'):
            rim(d,2,2,29,29,'ed9762','843e34')
            for x in range(4,29,4):
                fill(d,x,3,x+1,3,'ffb077')
                fill(d,x,28,x+1,28,'974333')
            if k=='cushion':
                for x in (7,15,23):
                    fill(d,x,6,x+1,24,'a94934')
                    fill(d,x,14,x+1,16,'78372f')
            if k=='velvet':
                for y in (6,7,21):fill(d,5,y,26,y,'ca6342')
            if k=='arm':fill(d,3,13,28,14,'d77547')
        else:
            rim(d,2,2,29,29,'193641','44726b')
            studs(d,32,32)
            if k=='joinery':fill(d,5,3,6,28,'ae8251')
            if k=='drawer':fill(d,10,14,21,17,'173e40')
        save(k,im)
    for i in range(3):
        im,d=plate(('clay','lagoon','blue')[i],8,8)
        label(d,3,2,str(i+1),'ffe5ad')
        save('tag'+str(i),im)
    for k,col in [('indicator','ink'),('indicator_on','fir'),('clip','ink'),('bead','fir'),('limestone','cloud'),('tray','brass'),
                  ('pull','brass'),('pin','brass'),('pencil','clay'),('post','pine'),('welt','clay'),('welttop','clay')]:
        im,d=plate(col,16,8)
        if k.startswith('indicator'):
            fill(d,3,3,12,4,'6bf1ba' if k.endswith('_on') else 'f2a456')
        elif k=='pencil':
            fill(d,0,1,2,6,'ffe2a6')
            fill(d,14,1,15,6,'753c34')
        elif k=='clip':
            for x in (1,12):fill(d,x,2,x+2,4,'ffe1a3')
        else:
            off=('bead','limestone','tray','pull','pin','post','welt','welttop').index(k)
            fill(d,1,2,14,2,tint(PAINT[col],14+off*3))
            if k in ('post','welt','welttop'):
                for x in range(2,15,3):fill(d,x,5,x+1,5,'ba8857')
        save(k,im)


    for k in ('pot','rim','soil','bark','leaves','leaves2','crown','orange','zest'):
        im,d=plate({'pot':'cloud','rim':'fir','soil':'pine','orange':'sun','zest':'sun','bark':'brass'}.get(k,'leaf'),16,16)
        if k in ('pot','rim','bark'):
            for x in range(1,16,3):
                fill(d,x,1,x,14,{'pot':'c6ab86','rim':'437975','bark':'895337'}[k])
                if k=='pot':fill(d,x+1,1,x+1,14,'fff2cd')
            if k=='rim':fill(d,0,11,15,12,'edba69')
        elif k=='soil':
            fill(d,2,2,13,13,'514033')
            for x,y in ((4,3),(7,6),(10,9),(3,11),(6,9),(10,4)):fill(d,x,y,x+1,y,'986745')
        elif k in ('orange','zest'):
            arc(d,7,8,8,'ef802c')
            arc(d,6,6,6,'ffab38')
            fill(d,3,3,6,4,'ffe57c')
            if k=='zest':fill(d,6,6,10,9,'698242')
        else:
            for n in range(16):
                x=(n*5+2*(n//4)+(1 if k=='leaves' else 3))%13
                y=(n*3+4*(n//5))%13
                col=('a9c850','74a548','8eb849') if k=='crown' else ('275e42','367747','69a340')
                fill(d,x,y,x+3,y+1,col[n%3])
                fill(d,x+1,y+2,x+2,y+2,col[n%3])
                fill(d,x,y,x+1,y,'c3d76c' if k=='crown' else '90b84d')
        save(k,im)


def generate():
    paint()
    for on in (False,True):
        parts=easel(on).ready(height=32)
        lower=g.clip(parts,1,0,16,0,continuous_y=True)
        upper=g.clip(parts,1,16,32,16,continuous_y=True)
        suffix='_on' if on else ''
        g.write_model('plan_easel_lower'+suffix,lower,P+'fir')
        g.write_model('plan_easel_upper'+suffix,upper,P+'fir')
        if not on:
            g.write_model('plan_easel_item',lower+[v.shifted(dy=16) for v in upper],P+'fir','cutout',g.DISPLAY_TALL)
    parts=sign().ready(width=32)
    a=g.clip(parts,0,0,16,0,continuous_x=True)
    b=g.clip(parts,0,16,32,16,continuous_x=True)
    g.write_model('estate_sign_foot',a,P+'fir')
    g.write_model('estate_sign_head',b,P+'fir')
    g.write_model('estate_sign_item',[v.shifted(dx=-8) for v in a]+[v.shifted(dx=8) for v in b],
                  P+'fir','cutout',g.DISPLAY_WIDE)
    g.write_model('lounge_chair',chair().ready(),P+'clay')
    g.write_model('agency_desk',desk().ready(),P+'pine')
    for key,piece in [('house_model',cottage),('apartment_model',tower),('shop_model',shop),('key_display',keys)]:
        for on in (False,True):
            g.write_model(key+('_on' if on else ''),piece(on).ready(),P+'fir')
    g.write_model('citrus_planter',citrus().ready(),P+'leaf')
    return 19


if __name__=='__main__':
    generate()

