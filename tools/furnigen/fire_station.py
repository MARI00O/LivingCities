"""Station 03 • Original pixel art and modular apparatus for the Riverside collection."""
from itertools import combinations
from math import cos,sin,pi,hypot
import generate_furniture as g
import riverside as city
import depot_details
from riverside import sheet,fill,rim,line,tint,C,text

paints=dict(red='bb4839',vermilion='d45a42',wine='883a35',claret='652e2a',enamel='d4d7cd',
            white='eee8d5',alloy='929f9f',chrome='c3cdca',pewter='606e72',carbon='333b43',
            midnight='293540',rubber='252932',canvas='cbb897',brass='c79959',amber='f1b34f',
            lemon='f3d170',tube='7f5342',aqua='609795',mint='85c8b0',coral='ff7251',
            ocean='316c90',ice='87c1d9',tank='d5a038',graphite='465054')
prefix='fd_'
def art(k,im):
    key=prefix+k
    g.DEFAULT_TEX[key]=g.NS+key
    im.save(g.TEX_DIR/(key+'.png'))

def paint():
    for k,t in paints.items():
        art(k,sheet(t,16,16,10,3)[0])
    for k in ('flame','visor','ply','vent','strap','band','radio','friezef'):
        g.DEFAULT_TEX[prefix+k]=g.NS+'lcw_'+k
    depot_details.register(g, art)
    im,d=sheet('939b9a',32,32,8,4,10)
    for y in range(32):
        for x in range(32):
            col='ddab56' if (x+y)%16<8 else '414b4d'
            d.point((x,y),tint(col,(x*13+y*11)%9-4))
    fill(d,0,0,31,1,'5c6262');fill(d,0,30,31,31,'5c6262')
    im.save(g.TEX_DIR/'floor_tile_hazard.png')
    im,d=sheet('a54034',64,16,15,4,5)
    rim(d,0,0,63,15,'e1896b','71302b')
    rim(d,2,2,61,13,'e9ce93','e9ce93')
    for a in range(2):
        x=19+a*8
        line(d,[(x,10),(x,7),(x+2,5),(x+5,5),(x+7,7),(x+7,10)],'f5dfb1')
    fill(d,20,11,32,11,'ead4aa')
    text(d,38,6,'LC',C('ffe1ab'))
    art('station',im)
    im,d=sheet('f3e5c4')
    for x,rows in [(1,(7,5,5,5,7)),(9,(7,1,7,1,7))]:
        for y,bits in enumerate(rows):
            for i in range(3):
                if bits&(4>>i):fill(d,x+i*2,3+y*2,x+i*2+1,4+y*2,'903726')
    art('number',im)
    # Ticking enamel gauge and recessed LED on the brass regulator.
    for lit in (False,True):
        im,d=sheet('494e4e')
        d.ellipse((1,1,14,14),fill=C('e5dfc8'),outline=C('abb6b3'))
        d.arc((3,3,12,12),155,218,fill=C('b95043'),width=2)
        d.arc((3,3,12,12),240,318,fill=C('508975'),width=2)
        for x,y in [(3,9),(5,5),(8,3),(12,7)]:d.point((x,y),C('666a64'))
        line(d,[(8,9),(4,7) if lit else (10,4)],'413e3a')
        fill(d,7,8,9,10,'6a5a4b')
        art('gauge'+str(int(lit)),im)
        im,d=sheet('da614a' if lit else '973735',16,16,18,4,12)
        for y in range(2,15,3):
            fill(d,0,y,15,y,'ffb668' if lit else 'b54c43')
            fill(d,3,y,6,y,'fff4b8' if lit else 'd97156')
        art('glass'+str(int(lit)),im)
        im,d=sheet('243848',32,16,4,3,10)
        # City map, a tram bridge, waterways, incident indicator and unit list.
        for x in (4,10,14,18):fill(d,x,1,x,14,'425566')
        for y in (3,8,12):fill(d,1,y,19,y,'516777')
        for y in range(0,16):
            x=5+y//2
            fill(d,x,y,x+1,y,'42869e')
        line(d,[(2,5),(12,5),(12,10),(17,10)],'edb86a')
        fill(d,20,0,20,15,'79959b')
        for j in range(3):
            fill(d,22,2+j*5,23,3+j*5,'85cbb0')
            fill(d,25,2+j*5,29-j,2+j*5,'a4c1be')
            fill(d,25,3+j*5,27-j,3+j*5,'648283')
        if lit:
            fill(d,21,0,31,5,'cd4f3d')
            text(d,23,1,'03',C('fff4d8'))
            d.ellipse((12,6,18,12),outline=C('fc8251'))
            fill(d,14,8,16,10,'ffd87f')
        else:
            fill(d,2,4,4,6,'7cdbb0');fill(d,16,9,18,11,'c3e3da')
        art('map'+str(int(lit)),im)
    im,d=sheet('ddd7c2',16,32,8,3,6)
    fill(d,0,0,15,7,'973c30');text(d,4,1,'LC',C('f6e8bd'))
    for i in range(3):
        x=2+5*i
        fill(d,x,10,x+2,15,'527679')
        fill(d,x+1,11,x+1,13,'c4d9cc')
    for j in (18,21,24):fill(d,2,j,12-(j%4),j,'888c7e')
    fill(d,0,27,15,29,'af4a34')
    art('label',im)
    im,d=sheet('ba493a',16,16,10,4,20)
    rim(d,0,0,15,15,'dd7761','6a302d')
    fill(d,2,2,13,13,'e4d7b6')
    for i in range(3):fill(d,4+i,6+i,11-i,6+i,'bc503e')
    fill(d,7,9,8,11,'bc503e')
    art('push',im)
    im,d=sheet('515961',32,16,12,4,9)
    for x in range(1,31,4):
        for y in (1,5,9):
            fill(d,x,y,x+2,y+2,'212f38')
            fill(d,x,y,x+2,y,'96a2a3' if x!=29 else 'e19657')
    fill(d,9,13,21,14,'bccbc8')
    art('keys',im)
    im,d=sheet('21333f',16,16,9,3,14)
    for i in range(4):
        fill(d,2,2+3*i,4,3+3*i,'e5784d' if i==0 else '55a898')
        fill(d,6,2+3*i,13-i%2*4,2+3*i,'c5ccb5')
    art('channels',im)
    im,d=sheet('7d8988',32,16,13,4,12)
    for i in range(0,16,4):
        for x in range((i%8)+1,31,8):line(d,[(x,i+1),(x+1,i+2),(x+2,i+2)],'bac1bb')
    art('tread',im)
    im,d=sheet('b5bab5',32,32,19,4,9)
    for i in range(2,31,3):
        fill(d,0,i,31,i,'717e7d')
        fill(d,0,i+1,31,i+1,'d7dcd5')
    for x in (1,30):fill(d,x,0,x,31,'788582')
    art('shutter',im)
    im,d=sheet('293643',32,16,13,2,12)
    for i in [1,5,9,13]:fill(d,0,i,31,i+1,'607077');fill(d,0,i,31,i,'b8c2bb')
    art('grille',im)
    im,d=sheet('212a31',32,32,13,4,9)
    for k in range(16):
        for radius,col in [(13,'44494e'),(8,'acb1a8')]:
            t=k*pi/8
            x=round(15.5+radius*cos(t));y=round(15.5+radius*sin(t))
            fill(d,x-1,y-1,x+1,y+1,col)
    d.ellipse((6,6,25,25),fill=C('838e90'),outline=C('464c4f'))
    d.ellipse((8,8,23,23),fill=C('454f53'),outline=C('d4d4c8'))
    for k in range(8):
        t=k*pi/4
        x=round(15.5+6*cos(t));y=round(15.5+6*sin(t))
        fill(d,x-1,y-1,x,y,'c6c8bd')
    art('wheel',im)
    im,d=sheet('415764',32,16,22,3,16)
    for i in range(1,15):
        for x,w,col in [(6,3,'627e8b'),(11,1,'567685'),(24,2,'728b91'),(27,1,'688089')]:
            k=x+(7-i)//2
            fill(d,k,i,k+w-1,i,col)
    rim(d,0,0,31,15,'212b32','353e45')
    fill(d,1,12,30,14,'324557')
    art('windshield',im)
    for k,col in [('id','e9ddbd'),('idred','b84937')]:
        im,d=sheet(col,16,16,10,3,4)
        text(d,5,5,'03',C('723b33' if k=='id' else 'fff0ca'))
        rim(d,0,0,15,15,tint(col,12),tint(col,-28))
        art(k,im)
    im,d=sheet('b04536',32,16,9,3)
    for i in range(16):
        for j in [0,8,16,24,32]:
            x=j-(i//2)
            fill(d,x,i,x+3,i,'ebbd65')
    art('hazard',im)
    im,d=sheet('d0cfc6',32,16,9,2,8)
    for x in (1,28):fill(d,x,0,x+1,15,'b4b2a7')
    text(d,5,5,'LC',C('45615f'));text(d,17,5,'03',C('853c30'))
    art('plate',im)

class Model:
    def __init__(self):
        self.parts=[]
    def b(self,x,y,z,X,Y,Z,t,front=None,side=None,top=None,back=None,glow=()):
        faces={'north':front,'east':side,'west':side,'up':top,'south':back}
        use={face:prefix+key for face,key in faces.items() if key}
        assert x<X and y<Y and z<Z
        self.parts.append(g.Box((x,y,z),(X,Y,Z),prefix+t,faces=use,fit=use.keys(),glow=glow))
    def ready(self,key,width=16):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=limit for a,b,limit in zip(p.f,p.t,(width,16,16))),(key,p.f,p.t)
            for q in self.parts[:i]:
                if all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)):
                    raise ValueError((key,p.f,p.t,q.f,q.t))
        return city.cull_internal(self.parts)


def desk():
    return depot_details.desk(Model())


def console(on):
    m=Model(); b=m.b
    b(1,0,7,15,1,14,'midnight')
    b(6,1,8.75,10,3.5,12,'pewter')
    b(1,3.5,9,15,10.875,11.25,'graphite')
    b(1.25,3.875,8.75,14.75,10.625,9,'carbon')
    b(5,4.375,8.625,14.375,10.25,8.75,'midnight','map'+str(int(on)),glow=('north',))
    b(1.625,4.375,8.625,4.625,10.25,8.75,'midnight','channels',glow=('north',))
    b(1.5,3.625,8.75,2.25,3.875,9,'coral' if on else 'mint',glow=('north',))
    b(2.25,10.875,9.25,4.75,11,10.875,'red' if on else 'pewter')
    b(4.5,0,2,15.25,.5,6.875,'pewter',top='keys')
    b(.75,0,2,4.25,.625,6.875,'graphite')
    # A curved silhouette made of three receiver segments, a PTT button and a coiled lead.
    for z in (2.125,5.25):b(1,.625,z,3.5,1.75,z+1.5,'carbon')
    b(1.5,1.375,3.625,3,1.75,5.25,'carbon')
    b(1.375,1.75,2.5,3.125,2.25,6.375,'midnight')
    b(1.75,2.25,4.5,2.75,2.5,5.375,'red')
    for i in range(5):b(1+i*.5,1,7,1.375+i*.5,1.375,8.5,'rubber')
    b(1.375,1,6.75,3.25,1.375,7,'rubber')
    b(10.75,1,7.375,14.5,1.375,8.75,'carbon')
    for i,v in enumerate(['coral' if on else 'red','amber','mint']):
        b(11+i*1.125,1.375,7.5,11.875+i*1.125,1.625,8.625,v)
    return m

def alarm(on):
    m=Model();b=m.b
    b(4,1,14.75,12,15,16,'wine')
    b(4.25,1.25,13.75,11.75,14.75,14.75,'red')
    b(4.625,1.625,13.25,11.375,7.75,13.75,'enamel','push')
    b(5.875,3.5,12.5,10.125,4.5,13.25,'vermilion' if not on else 'wine')
    b(4.75,8,12.5,11.25,14.25,13.75,'carbon')
    k='glass'+str(int(on)); glow=('north','east','west','up') if on else ()
    b(5.25,8.5,11.625,10.75,13.75,12.5,'red',k,k,glow=glow)
    b(5.75,9,11.25,10.25,13.25,11.625,'vermilion',k,glow=glow)
    b(7.375,10.5,11,8.625,11.75,11.25,'chrome')
    b(10,6.75,13,10.875,7.25,13.25,'coral' if on else 'mint',glow=('north',))
    return m

def extinguisher(on):
    m=Model(); b=m.b
    b(5.75,0,5.75,10.25,.75,10.25,'wine')
    b(5.5,.75,5.5,10.5,1.25,10.5,'red')
    b(5.5,1.25,5.5,10.5,8.875,10.5,'vermilion')
    b(5.5,8.875,5.5,10.5,9.25,10.5,'red')
    b(6,9.25,6,10,9.75,10,'red')
    b(6.75,9.75,6.75,9.25,10.25,9.25,'wine')
    b(6.375,2,5.375,9.625,8.125,5.5,'white','label')
    b(7,10.25,7,9,11.5,9,'brass')
    b(7.125,10.25,6.375,8.875,11.75,7,'pewter','gauge'+str(int(on)))
    b(8.875,10.625,6.625,9.375,11.25,7,'lemon')
    b(6.75,11.5,7.25,10.875,11.875,8.75,'carbon')
    b(6.5,11.875,7.5,8.25,12.125,8.5,'chrome')
    b(6.5,12.125,7.375,11,12.5,8.625,'red')
    b(4.25,10.5,7.5,7,11.25,8.5,'rubber')
    b(4.25,6,7.5,5,10.5,8.5,'rubber')
    b(4,5.625,7.25,5.25,6,8.75,'brass')
    b(4,3.5,7.25,5.25,5.625,8.75,'carbon')
    b(4.125,4.375,7,5.5,4.875,7.25,'alloy')
    b(5.25,4.375,7.25,5.5,4.875,8.75,'alloy')
    return m

def reel(on):
    return depot_details.reel(Model(), on)


def pack(on):
    return depot_details.pack(Model(), on)


def hydrant():
    m=Model();b=m.b
    b(4,0,4,12,1,12,'pewter')
    b(4,1,4,12,2,12,'wine')
    for x in [4.25,11]: 
        for z in [4.25,11]:b(x,2,z,x+.75,2.5,z+.75,'chrome')
    b(5,2,5,11,4.5,11,'red')
    b(5,4.5,5,11,5,11,'enamel')
    b(5,5,5,11,10.5,11,'vermilion')
    b(6.5,2.25,4.875,9.5,4.375,5,'enamel','plate')
    b(4.75,10.5,4.75,11.25,11,11.25,'chrome')
    b(4.5,11,4.5,11.5,11.75,11.5,'red')
    b(5,11.75,5,11,12.625,11,'vermilion')
    b(5.75,12.625,5.75,10.25,13.25,10.25,'red')
    b(7,13.25,7,9,14,9,'brass')
    for x,X,col,r in [(3,3.5,'brass',.75),(3.5,4.25,'wine',2),(4.25,5,'chrome',1.625),(11,11.75,'chrome',1.625),(11.75,12.5,'wine',2),(12.5,13,'brass',.75)]:
        b(x,8-r,8-r,X,8+r,8+r,col)
    b(6.25,6.25,4.25,9.75,9.75,5,'brass')
    b(6,6,3.5,10,10,4.25,'wine','idred')
    b(7.375,6.25,3,8.625,7,3.5,'chrome')
    return m


def chassis(section):
    m=Model();b=m.b
    front=section=='front'
    middle=section=='frame'
    z,Z=(2,16) if front else (0,16 if middle else 14)
    b(5,4,z,27,11,Z,'graphite')
    b(1,11,z,31,14.5,Z,'red')
    b(1,14.5,z,31,16,Z,'white')
    if not middle:
        center=9 if front else 7
        for x in [0,27]:
            # Stepped rubber tyre, inset hub and raised alloy centre.
            a=x+.375 if x==0 else x
            b(a,1,center-5,a+4.625,10,center+5,'rubber',side='wheel')
            b(a,0,center-3.5,a+4.625,1,center+3.5,'rubber')
            b(a,10,center-3.5,a+4.625,10.5,center+3.5,'rubber')
            for dz in [-6,5]:b(a,2.5,center+dz,a+4.625,8.5,center+dz+1,'rubber')
            k=0 if x==0 else 31.625
            b(k,4,center-1.5,k+.375,7,center+1.5,'alloy')
            b(x,10.5,center-6,x+5,11,center+6,'pewter')
            k=0 if x==0 else 31
            b(k,11,center-6,k+1,11.75,center+6,'wine')
            for dz in [-7,6]:
                b(x,5,center+dz,x+5,10.5,center+dz+1,'red')
        if front:
            b(1,3,0,31,5.75,2,'pewter','hazard',top='tread')
            b(1,5.75,.875,31,11,2,'red')
            b(8,6,0.5,24,10.875,.875,'carbon','grille')
            b(14.5,7,.25,17.5,10,.5,'wine','flame')
            b(13,5.75,.25,19,6,.875,'chrome')
            for x in (1.375,24.375):
                b(x,6.375,.5,x+6.25,10.25,.875,'carbon')
                b(x+.5,7.625,.25,x+5.75,9.875,.5,'white')
                b(x+.5,6.75,.25,x+5.75,7.375,.5,'amber')
            b(1,11,1.625,31,14.5,2,'vermilion')
            b(13,11.25,1.375,19,14.25,1.625,'enamel','plate')
            for x in (3,22):b(x,12.25,1.375,x+7,12.875,1.625,'lemon')
        else:
            b(1,3,14,31,5.5,16,'pewter',top='tread',back='hazard')
            b(1,5.5,14,31,13.25,15.25,'red')
            b(6,5.875,15.25,26,13,15.625,'carbon',back='tread')
            for x in [2,26.5]:
                b(x,6,15.25,x+3.5,11.25,15.625,'wine',back='glass0')
                b(x,11.25,15.25,x+3.5,12.75,15.625,'amber')
            b(13.5,6.625,15.625,18.5,9.25,16,'white',back='plate')
            for x in [7,20.5]:
                b(x,7,15.625,x+4.5,11.5,16,'brass',back='gauge0')
            b(1,13.25,14,31,16,15.25,'enamel')
    else:
        for x in [1,27]:
            b(x,4.5,0,x+4,10.875,16,'wine',side='tread')
            k=.75 if x==1 else 31
            b(k,5,.75,k+.25,10.5,15.25,'carbon',side='shutter')
            k=0 if x==1 else 31
            b(k,4,0,k+1,4.5,16,'chrome',side='tread')
            b(k,12,0,k+1,13,16,'amber')
    return m

def cab():
    m=Model();b=m.b
    b(1,0,1.5,31,1,16,'enamel')
    b(1,1,2.5,31,10.5,16,'red')
    for x in [2.125,16.375]:
        b(x,1.375,2,x+13.5,10.125,2.5,'carbon','windshield')
        b(x+1.25,1.875,1.75,x+12,2.25,2,'rubber')
        b(x+4,1.25,1.75,x+4.5,1.875,2,'rubber')
    for x in [.75,31]:
        b(x,1.5,4,x+.25,10,14.5,'midnight',side='windshield')
        b(x,.375,11.5,x+.25,1,14.25,'pewter')
        k=0 if x<1 else 31.25
        b(k,3,3,k+.75,7,4.5,'graphite')
        b(k,7,3,k+.75,7.5,6,'carbon')
    for x in [.75,31]:b(x,7,3,x+.25,7.5,4,'carbon')
    b(.75,10.5,2,31.25,11.25,16,'wine')
    b(1,11.25,2.25,31,12.375,16,'vermilion')
    b(2,12.375,3.5,30,12.875,15.5,'red')
    b(4,12.875,5,28,13.375,9.5,'graphite')
    b(4,13.375,5.25,12.5,15,9.25,'red','glass0','glass0')
    b(19.5,13.375,5.25,28,15,9.25,'ocean')
    b(12.5,13.375,5.25,19.5,14.75,9.25,'chrome','vent')
    for x in (5,20.5):b(x,13.625,5,x+6.5,14.125,5.25,'ice' if x>10 else 'coral')
    for x in [2,27.5]:b(x,10.75,1.875,x+2.5,11.125,2,'amber')
    return m

def bay(rear):
    m=Model();b=m.b
    z=13 if rear else 16
    b(1,0,0,31,1,z,'white')
    b(1,1,0,31,10.75,z,'red')
    for x in [.625,31]:
        b(x,1.375,.75,x+.375,10.25,z-.75,'pewter',side='shutter')
        k=.25 if x<1 else 31.375
        b(k,2,z/2-2,k+.375,2.75,z/2+2,'carbon')
    b(.75,10.75,0,31.25,11.375,z,'wine')
    b(1,11.375,0,31,12,z,'alloy',top='tread')
    # Continuous ladder, raised pipe cradle and tie bars on the roof.
    for x in (2,14.75,20,27):b(x,12,2,x+1,13,z-2,'pewter')
    for x in (2,14.75):b(x,13,0,x+1,14.875,z,'chrome')
    for i in [1,5,9,13]:
        if i+1<=z:b(3,13.375,i,14.75,14.25,i+1,'alloy')
    for x in (19.5,24.5):
        b(x,13,0,x+4,15,z,'tube',back='brass')
        b(x,15,3,x+4,15.5,4,'carbon')
    if rear:
        b(1,0,13,31,11.375,14,'red')
        b(2,0,14,30,11.25,14.25,'graphite',back='tread')
        for x in [3,9,15]:
            b(x,5,14.25,x+5,10,14.875,'pewter',back='gauge0')
            b(x,1,14.25,x+5,4,15,'brass')
            b(x+.5,1.125,15,x+4.5,3.875,15.5,'wine',back='vent')
        b(21,1,14.25,29,10.75,15,'enamel',back='idred')
        for x in [1,30]:b(x,0,14,x+1,12,15.375,'chrome')
        b(2,11.375,13,30,12,15.75,'alloy')
    return m

def sign():
    m=Model();b=m.b
    b(0,2,15,32,14,16,'pewter')
    b(.25,2.25,14.625,31.75,13.75,15,'red','station')
    b(1.75,3.75,14.25,9.75,12.25,14.625,'enamel','number')
    b(23,4,14.25,30,12,14.625,'wine','flame')
    for x in (.75,30.75):
        for y in (2.875,12.625):b(x,y,14.125,x+.5,y+.5,14.625,'brass')
    return m

def write_hydrant():
    # Keep the original street block ID and the existing item model.
    g.write_model('../fire_hydrant',hydrant().ready('fire_hydrant'),'fd_red')

def generate():
    paint()
    for key,fn in [('fire_dispatch',console),('fire_alarm',alarm),('fire_extinguisher',extinguisher),('fire_hose',reel),('air_pack',pack)]:
        for on in (False,True):
            name=key+('_on' if on else '')
            parts=fn(on).ready(name)
            g.write_model(name,parts,'fd_red','cutout',g.DISPLAY_WALL if key in ['fire_alarm','fire_hose'] else None)
    g.write_model('fire_desk',desk().ready('desk'),'fd_enamel')
    for key,m in [('front',chassis('front')),('frame',chassis('frame')),('rear',chassis('rear')),('cab',cab()),('shutter',bay(False)),('pump',bay(True)),('sign',sign())]:
        parts=m.ready(key,32)
        left=g.clip(parts,0,0,16,0,continuous_x=True)
        right=g.clip(parts,0,16,32,16,continuous_x=True)
        name='fire_sign' if key=='sign' else 'engine_'+key
        g.write_model(name+'_foot',left,'fd_red')
        g.write_model(name+'_head',right,'fd_red')
        g.write_model(name+'_item',[q.shifted(dx=-8) for q in left]+[q.shifted(dx=8) for q in right],'fd_red','cutout',g.DISPLAY_WIDE)
    write_hydrant()
    return 33

if __name__=='__main__':
    generate()

