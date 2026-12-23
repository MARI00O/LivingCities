"""Virage · original forecourt and tire service equipment. North faces the customer."""
from math import atan2, cos, hypot, sin, tau

from PIL import Image, ImageDraw

import generate_furniture as g
import riverside_materials as mats
from riverside import C, cull_internal, fill, glyphs, line, rim, tint

P = 'vg_'
PAINT = dict(vermilion='ca392b', scarlet='f15132', garnet='912d2c', navy='1f394d',
             blue='33576b', white='f6ebd0', aluminium='acbbc0', shadow='132430',
             amber='ffa727', black='24272f', mint='81d8bf')


class Part:
    def __init__(self):
        self.parts = []

    def b(self, x, y, z, X, Y, Z, k, front=None, side=None, top=None, back=None, glow=(), uv=None):
        layers = dict(north=front, east=side, west=side, up=top, south=back)
        use = {f:P+v for f,v in layers.items() if v}
        self.parts.append(g.Box((x,y,z), (X,Y,Z), P+k, faces=use, fit=use.keys(), glow=glow, uv=uv))

    def ready(self, name, height=16):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=n for a,b,n in zip(p.f,p.t,(16,height,16))), (name,p.f,p.t)
            for q in self.parts[:i]:
                assert not all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)), (name,p.f,p.t,q.f,q.t)
        return cull_internal(self.parts)


def pump(active):
    p=Part()
    b=p.b
    b(0,0,2,16,1,14,'navy','base',top='foot',back='base')
    b(4,1,3,15.5,2.5,13,'resin','grille',back='grille')
    b(4,2.5,3.5,15.5,14,12.5,'vermilion',side='pump_side')
    for z in (3,12.5):
        b(4.5,3,z,15,13.75,z+.5,'scarlet','cabinet',back='cabinet')
    b(3.75,14,3,15.75,15,13,'navy','slots',back='slots')
    b(4,15,3.375,15.5,25,12.625,'white',side='cooling')
    b(3.75,25,2.75,15.75,25.5,13.25,'amber')
    b(3.5,25.5,2.5,16,28.5,13.5,'vermilion','header',side='stripe',back='header',glow=('north','south'))
    b(4,28.5,3,15.5,29,13,'garnet')
    screen='test' if active else 'meter'
    for z,Z in [(2.875,3.375),(12.625,13.125)]:
        b(4.5,18.5,z,15,24.5,Z,'shadow',screen,back=screen,glow=('north','south'))
        b(7.25,15.625,z,15,18,Z,'navy','terminal',back='terminal')
    b(8.5,15.875,2.5,11,16.75,2.875,'aluminium','reader')
    b(5,14.25,2.875,6.5,14.875,3,'mint' if active else 'black',glow=('north',) if active else ())
    # A single loop from the swivel into the heel of the handpiece.
    b(2.375,23,6,4,24.5,7.5,'steel')
    b(1.375,23.25,6.25,2.375,24.25,7.25,'rubber')
    b(.625,22.5,6.25,1.625,23.25,7.25,'rubber')
    b(.25,5.25,6.25,1.25,22.5,7.25,'rubber')
    b(.75,4.5,6.25,1.75,5.25,7.25,'rubber')
    b(1.25,3.75,4.25,2.25,4.5,7.25,'rubber')
    b(1.75,3,3.25,3.25,3.75,5.25,'rubber')
    b(2.75,3.75,2.25,3.75,4.75,4.25,'rubber')
    b(3.25,4.75,1.75,4.25,5.75,3,'rubber')
    b(3.75,5.75,1.75,4.75,11.75,2.75,'rubber')
    b(3.625,11.75,1.625,4.875,12.75,2.875,'steel')
    b(3.5,12.75,1.5,5.125,14,2.875,'navy')
    b(3.5,14,1.5,4.5,16.75,2.875,'amber')
    b(5.125,13.25,2.125,5.625,16.75,2.625,'shadow')
    b(4.875,15.5,2.125,5.125,16.75,2.625,'steel')
    b(3.375,16.75,1.375,5.875,18.5,3.375,'amber','handle')
    b(5.875,17.25,2,6.625,17.875,3.375,'steel')
    b(5.125,12.875,2.125,5.625,13.25,2.625,'shadow')
    return p


def pylon():
    p=Part()
    b=p.b
    b(1,0,4,15,1,12,'navy',top='foot')
    b(2,1,5,14,2,11,'blue')
    for x in (2,12):
        b(x,2,6,x+2,29.5,10,'steel')
    b(4,4,6.25,12,8.5,9.75,'navy','hours',back='hours')
    for i,name in enumerate(('diesel','plus','regular')):
        y=9+i*4.5
        b(4,y,5.625,12,y+4.125,10.375,'navy',name,back=name,glow=('north','south'))
    b(4,22.5,6,12,29.5,10,'navy')
    for z in (5,10):
        b(1,22.5,z,15,30,z+1,'vermilion','brand',back='brand',glow=('north','south'))
    b(1,29.5,6,15,30,10,'vermilion')
    b(1.5,30,5.375,14.5,31,10.625,'amber')
    return p


def compressor(on):
    p=Part()
    b=p.b
    for z in (3,11):
        b(10.5,0,z,13.5,3,z+2,'rubber','caster',back='caster')
        b(3.25,0,5 if z==3 else 10,4.75,2.75,6 if z==3 else 11,'navy')
    b(11.25,1.25,5,12.75,2.75,11,'steel')
    # Horizontal receiver with stepped shoulders, a welded seam and a pressure label.
    b(1,3.625,5,15,7.625,11,'vermilion',side='end')
    b(2,2.75,5,14,3.625,11,'garnet')
    b(2,7.625,5,14,8.5,11,'scarlet')
    b(2,4,4,14,7.25,5,'vermilion','tank')
    b(2,4,11,14,7.25,12,'vermilion',back='tank')
    b(3,8.5,5.5,13,9.25,10.5,'navy')
    b(8,9.25,5.625,13,12.75,10.375,'navy','engine',side='fan',top='engine',back='engine')
    b(7,9.25,6.25,8,11,9.75,'steel')
    b(4.5,9.25,6,7,12,10,'blue','vents',back='vents')
    b(4.75,12,6.25,6.75,12.5,9.75,'scarlet')
    b(3,9.25,6,3.5,11.75,7,'steel')
    b(1.375,10.75,4.75,4.5,13.875,6,'navy','high' if on else 'low')
    b(4.75,9.625,5.75,5.5,10.375,6,'mint' if on else 'garnet',glow=('north',) if on else ())
    b(.5,6,7.5,1,10.75,8.5,'steel')
    b(.375,10.75,6.5,1.25,11.625,10.5,'rubber')
    b(6.875,7.25,3.625,7.5,9.25,5,'steel')
    b(6.875,8.625,3.375,8.5,9.25,3.625,'rubber')
    b(8.5,6.375,3.25,12.75,10.625,3.875,'rubber','coil')
    b(12.75,7.75,3.375,13.75,8.5,4,'amber')
    return p


def wheel(full):
    p=Part()
    b=p.b
    # Crop the same sidewall on all stepped sections to preserve the circle and its five spokes.
    rows=[(0,1,3),(1,2,2),(2,3,1),(3,9,0),(9,10,1),(10,11,2),(11,12,3)]
    for y,Y,dx in rows:
        if not full and Y<=2:
            continue
        v=0 if full else 2
        crop=[round(dx*4/3,5),round((12-Y)*4/3,5),round((12-dx)*4/3,5),round((12-y)*4/3,5)]
        b(2+dx,y-v,5.375,14-dx,Y-v,10.625,'tread','wheel',back='wheel',uv={'north':crop,'south':crop})
    if not full:
        b(3,0,5,13,.75,5.375,'rubber')
        b(3,0,10.625,13,.75,11,'rubber')
        b(2,0,5,3,1,11,'rubber')
        b(13,0,5,14,1,11,'rubber')
    cy=6 if full else 4
    for z in (5,10.625):
        b(6.75,cy-1.25,z,9.25,cy+1.25,z+.375,'aluminium','hub',back='hub')
    return p


def cart():
    p=Part()
    b=p.b
    for x in (2,11.5):
        for z in (3.25,11.25):
            b(x,0,z,x+2.5,2.5,z+1.5,'rubber','caster',back='caster')
            b(x+.5,2.5,z,x+2,3,z+1.5,'steel')
    b(1,3,3.25,15,4,13,'navy')
    b(1,4,3.25,15,15,13,'vermilion','drawers',side='tool_side',back='tool_back')
    for i,y in enumerate((6.75,9.5,12,14.375)):
        b(2,y,2.75,14,y+.5,3.25,'steel','lip')
    b(.75,15,2.5,15.25,16,13.5,'navy',top='mat')
    for z in (4,11):
        b(0,12.5,z,1,13.25,z+.875,'steel')
    b(0,12.5,4.875,.625,13.25,11,'rubber')
    return p


def board():
    p=Part()
    b=p.b
    b(0,1,15,16,15,16,'navy','peg')
    for y in (1,14.5):
        b(0,y,14.5,16,y+.5,15,'scarlet')
    for i,x in enumerate((1,3,5)):
        b(x,4,14.125,x+.875,10+i,15,'amber' if i==0 else 'vermilion','grip')
        b(x+.25,2,14.5,x+.625,4,15,'steel')
        b(x+.25,10+i,14.5,x+.625,10.5+i,15,'steel')
    for i,x in enumerate((7,10,13)):
        y=5-i
        b(x,y,14.375,x+.875,11,15,'steel')
        b(x-.5,y-.875,14.25,x+1.375,y,15,'aluminium','eye')
        b(x-.5,11,14.25,x+1.375,11.75,15,'steel')
        for d in (-.5,.75):
            b(x+d,11.75,14.25,x+d+.625,12.75,15,'aluminium')
    b(.25,1.5,13,6.5,2,15,'navy')
    return p


def light(on):
    p=Part()
    b=p.b
    for x in (2,13):
        b(x,0,4,x+1,1,12,'amber')
        b(x,1,7.5,x+1,6.25,8.5,'amber')
        b(x,5,7.375,x+1,6.125,7.5,'steel')
    b(3,0,11,13,1,12,'amber')
    b(3,2.5,6,13,9,9.5,'navy','light' if on else 'glass',side='cooling',back='engine',glow=('north',) if on else ())
    b(3,2.5,5.5,13,3,6,'amber')
    b(3,8.5,5.5,13,9,6,'amber')
    for x in (5,10.25):
        b(x,9,7,x+.75,10,8,'navy')
    b(5,10,7,11,10.625,8,'rubber')
    return p


def bollard():
    p=Part()
    b=p.b
    b(5,0,5,11,1,11,'navy',top='foot')
    for lo,hi,k in ((1,2,'black'),(2,6,'amber'),(6,7.5,'black'),(7.5,9,'amber'),(9,10.5,'black'),(10.5,12,'amber')):
        b(6,lo,6,10,hi,10,k)
    b(6.375,12,6.375,9.625,13,9.625,'amber')
    return p


FONT = {**glyphs, 'В':(6,5,6,5,6),'И':(5,5,7,5,5),'Р':(7,5,7,4,4),'А':(2,5,7,5,5),
        'Ж':(5,5,2,5,5),'D':(6,5,5,5,6),'T':(7,2,2,2,2),'E':(7,4,6,4,7),
        'S':(7,4,7,1,7),'H':(5,5,7,5,5),'V':(5,5,5,5,2),'.':(0,0,0,0,2),
        'K':(5,5,6,5,5),'O':(7,5,5,5,7),'A':(2,5,7,5,5),'R':(6,5,6,5,5),' ':(0,)*5}


def write(d,x,y,s,c,scale=1):
    for ch in s:
        for j,row in enumerate(FONT[ch]):
            for i in range(3):
                if row & (4>>i):
                    u,v=x+i*scale,y+j*scale
                    fill(d,u,v,u+scale-1,v+scale-1,c)
        x+=4*scale


def store(name,im):
    key=P+name
    g.DEFAULT_TEX[key]=g.NS+key
    im.save(g.TEX_DIR/(key+'.png'))


def sheet(k,w=16,h=16):
    im=Image.new('RGB',(w,h),C(PAINT.get(k,k)))
    return im,ImageDraw.Draw(im)


def wordmark(d,x,y):
    letters=[(30,17,17,30,17,17,30),(17,17,19,21,25,17,17),(30,17,17,30,16,16,16),
             (14,17,17,31,17,17,17),(73,73,42,28,42,73,73)]
    for glyph in letters:
        w=7 if glyph==letters[-1] else 5
        for row,mask in enumerate(glyph):
            for col in range(w):
                if mask & (1<<(w-1-col)):
                    fill(d,x+col,y+row+1,x+col,y+row+1,'8f2424')
                    fill(d,x+col,y+row,x+col,y+row,'fff3d4')
        x+=w+2


def wings(d,x,y):
    # The road bends between the red and amber stripes, ending in a split V.
    for off in range(10):
        a=off//2
        fill(d,x+2+a,y+off,x+5+a,y+off,'912628')
        fill(d,x+1+a,y+off,x+4+a,y+off,'ffae2e')
        fill(d,x+13-a,y+off,x+16-a,y+off,'fff3d4')
    fill(d,x+1,y,x+8,y+1,'ffd46a')
    fill(d,x+15,y,x+19,y+1,'fff3d4')
    fill(d,x+6,y+10,x+11,y+10,'fff3d4')


def bolts(d,w,h):
    for x in (1,w-3):
        for y in (1,h-3):
            fill(d,x,y,x+1,y+1,'374453')
            fill(d,x,y,x,y,'fff4de')


def paint():
    mats.register(g)
    for k in ('steel','rubber','resin'):
        g.DEFAULT_TEX[P+k]=g.NS+mats.NAMES[k]
    for k,base in PAINT.items():
        im,d=sheet(k)
        for y,v in ((0,18),(1,8),(2,5),(6,2),(11,-4),(13,-7),(14,-13),(15,-21)):
            fill(d,0,y,15,y,tint(base,v))
        store(k,im)
    im,d=sheet('vermilion',64,16)
    rim(d,0,0,63,15,'ff7754','912626')
    wings(d,2,2)
    wordmark(d,25,4)
    store('header',im)
    im,d=sheet('vermilion',64,32)
    rim(d,0,0,63,31,'ff7754','842432')
    for y,c in ((6,'ffaf33'),(10,'ffedc7')):
        for x in (3,43):
            fill(d,x,y,x+17,y+1,c)
    wings(d,22,3)
    wordmark(d,15,18)
    store('brand',im)
    for key,label,col in [('diesel','D','ffb632'),('regular','95','7ce1bd'),('plus','98','ff6a46'),('hours','24H','fce5a2')]:
        im,d=sheet('navy',32,16)
        rim(d,0,0,31,15,'476277','0e1f28')
        fill(d,1,1,30,1,col)
        if key=='hours':
            write(d,5,4,label,col,2)
        else:
            write(d,5,4,label,col,2)
            for x in (25,27,29):
                fill(d,x,6,x,11,'7f9497')
        store(key,im)
    im,d=sheet('vermilion',32,32)
    rim(d,0,0,31,31,'fa7250','8f272b')
    fill(d,2,3,29,25,'912c2b')
    fill(d,2,4,29,26,'ed4a30')
    fill(d,3,6,28,21,'d23626')
    wings(d,6,8)
    for y in (22,24):
        fill(d,8,y,23,y,'a5312e')
    fill(d,1,27,30,28,'ffc144')
    bolts(d,32,32)
    store('cabinet',im)
    im,d=sheet('vermilion',32,32)
    fill(d,0,1,31,2,'fa5a3b')
    for y in range(20,29,2):
        fill(d,5,y,26,y+1,'f5613f')
        fill(d,5,y,26,y,'822931')
    fill(d,2,4,4,16,'e44431')
    bolts(d,32,32)
    store('pump_side',im)
    for on in (False,True):
        im,d=sheet('shadow',64,32)
        rim(d,0,0,63,31,'4e6573','081925')
        fill(d,3,3,41,28,'133539')
        fill(d,4,15,40,15,'3f6b6a')
        for y,v in ((4,'8888' if on else '0000'),(17,'8888' if on else '0000')):
            write(d,4,y,v[:2],'fffbc0' if on else '81e3c9',2)
            write(d,22,y,v[2:],'fffbc0' if on else '81e3c9',2)
            fill(d,19,y+8,20,y+9,'ffb93d')
            write(d,37,y+4,'L' if y==4 else 'C','f6edc4')
        fill(d,44,3,60,15,'e74728' if on else '214956')
        write(d,46,5,'95','fcdf84',2)
        write(d,45,20,'TEST' if on else 'LC','ffe099' if on else 'b4decf')
        for x in (46,50,54,58):
            fill(d,x,27,x+2,28,'ffb235' if on else '427883')
        store('test' if on else 'meter',im)
    im,d=sheet('navy',32,16)
    for j in range(3):
        for i in range(3):
            x=2+5*i
            y=2+4*j
            fill(d,x,y,x+3,y+2,'b6c4be')
            fill(d,x+1,y+1,x+1,y+1,'ffffff')
    fill(d,17,1,29,7,'132331')
    fill(d,19,3,27,4,'68d5bc')
    fill(d,25,9,29,13,'ed613a')
    store('terminal',im)
    for name,color in [('stripe','vermilion'),('handle','amber'),('reader','shadow'),('grip','garnet'),('lip','steel')]:
        im,d=sheet(color if color!='steel' else 'aluminium')
        if name=='stripe':
            for j in (5,10):
                fill(d,0,j,15,j+1,'ffdc8d')
        elif name=='handle':
            fill(d,3,3,12,12,'202e40')
            write(d,5,5,'95','ffd864')
        elif name=='reader':
            fill(d,1,6,14,8,'7cdbb4')
        elif name=='grip':
            for y in range(2,15,3):
                fill(d,1,y,14,y,'f47547')
        else:
            fill(d,0,1,15,4,'f9f2da')
            fill(d,0,10,15,15,'68838a')
        store(name,im)
    for name,base,shade in [('grille','navy','0d1926'),('cooling','white','617381'),('vents','blue','142233'),('engine','navy','131b29')]:
        im,d=sheet(base)
        for y in range(3,14,2):
            fill(d,2,y,13,y+1,tint(PAINT[base],23))
            fill(d,2,y,13,y,shade)
        store(name,im)
    im,d=sheet('navy',32,16)
    bolts(d,32,16)
    store('base',im)
    im,d=sheet('blue')
    bolts(d,16,16)
    store('foot',im)
    im,d=sheet('shadow',32,16)
    for x in (3,8,13,18,23,28):
        fill(d,x,3,x+1,13,'557587')
    store('slots',im)
    paint_tools()
    paint_wheel()


def paint_tools():
    im,d=sheet('vermilion',32,16)
    fill(d,1,0,30,2,'fa7751')
    fill(d,0,13,31,15,'ac3032')
    fill(d,5,3,26,12,'aa3026')
    write(d,9,6,'LC','ffebb5')
    for x in (20,22,24):
        line(d,[(x,5),(x-2,10)],'ffae2a')
    store('tank',im)
    for k in ('caster','end','fan','coil','low','high','hub'):
        im,d=sheet('navy' if k not in ('caster','end') else 'black' if k=='caster' else 'garnet',32,32)
        for y in range(32):
            for x in range(32):
                u,v=x-15.5,y-15.5
                r=hypot(u,v)
                a=atan2(v,u)
                if r>15:
                    continue
                if k in ('high','low'):
                    col='abbdc2' if r>14 else '182b39' if r>12.5 else 'f3e8cd'
                    if 9<=r<12 and (v<0 or abs(u)>9):
                        col='d53e27' if u>7 else '447875' if u>0 else '78848c'
                        if int(a*6)%2: col='1b2f3e'
                elif k=='coil':
                    col='171e24' if int(r+a/tau*4)%4<2 else '4a5861'
                elif k=='fan':
                    col='131e24' if int((a+r/18)*3.2)%2 else '64767a'
                    if r<4: col='415c67'
                elif k=='end':
                    col='df4026' if r<11 else 'fa7150' if r<12 and v<0 else 'a83226'
                else:
                    col='26313b' if r>11 else 'a8babe' if r>8 else '3f505c' if r>4 else 'dbc38e'
                d.point((x,y),C(col))
        if k in ('high','low'):
            d.line([(16,17),(24 if k=='high' else 7,9 if k=='high' else 19)],C('cf3126'),2)
            fill(d,14,15,17,18,'2a3743')
            fill(d,13,23,18,24,'4f6269')
        store(k,im)
    im,d=sheet('vermilion',32,32)
    for i,(y,Y) in enumerate(((1,7),(8,14),(15,22),(23,30))):
        fill(d,1,y,30,Y,'721e23')
        fill(d,2,y+1,29,Y-1,'de4229' if i%2==0 else 'ce3427')
        fill(d,3,y+2,28,y+2,'ff6741')
        fill(d,4,Y-3,8,Y-2,'ffc966')
    store('drawers',im)
    im,d=sheet('vermilion',32,32)
    rim(d,1,1,30,30,'ff6842','912428')
    fill(d,3,6,28,23,'b2312b')
    wings(d,6,9)
    bolts(d,32,32)
    store('tool_side',im)
    im,d=sheet('garnet',32,32)
    rim(d,1,1,30,30,'ff7956','711e22')
    for y in (4,26):
        fill(d,3,y,28,y+1,'d13c27')
    bolts(d,32,32)
    store('tool_back',im)
    im,d=sheet('navy',32,32)
    rim(d,0,0,31,31,'486175','0c1f2c')
    for x in range(2,31,2):
        fill(d,x,2,x,29,'2f4555')
    store('mat',im)
    im,d=sheet('blue',32,32)
    for y in range(2,30,3):
        for x in range(2,31,3):
            fill(d,x,y,x,y+1,'577384')
            fill(d,x,y,x,y,'182c37')
    bolts(d,32,32)
    store('peg',im)
    im,d=sheet('aluminium')
    fill(d,4,4,11,11,'1f3746')
    store('eye',im)
    for on in (False,True):
        im,d=sheet('navy',32,16)
        fill(d,2,2,29,13,'ffeb99' if on else '71858b')
        for i in range(7):
            for j in range(3):
                x,y=3+i*4,3+j*4
                fill(d,x,y,x+1,y+1,'fffde9' if on else 'c8c8a9')
        bolts(d,32,16)
        store('light' if on else 'glass',im)


def paint_wheel():
    im,d=sheet('black',64,64)
    for y in range(64):
        for x in range(64):
            u,v=x-31.5,y-31.5
            r=hypot(u,v)
            a=atan2(v,u)
            shade=round(-.42*v-.12*u)
            if r>29: c='252b32'
            elif r>28: c='494f58'
            elif r>23: c='30333b' if int(a*16)%2 else '353943'
            elif r>21: c='1b2128'
            elif r>19: c='e0e1d7'
            elif r>17: c='718591'
            elif r<9: c='8598a1'
            elif cos(5*(a+1.57)+.06*r)>.41: c='cbd6d1'
            elif cos(5*(a+1.57)+.06*r)>-.03: c='859498'
            else: c='202f3b'
            d.point((x,y),tint(c,shade))
    for i in range(5):
        a=i*tau/5-1.57
        x,y=round(31.5+8*cos(a)),round(31.5+8*sin(a))
        fill(d,x-1,y-1,x+1,y+1,'354951')
        fill(d,x-1,y-1,x,y,'f9d897')
    write(d,28,4,'LC','dbd4bb')
    fill(d,43,51,46,52,'f3b439')
    store('wheel',im)
    im,d=sheet('black',32,32)
    for i in range(0,32,5):
        for t in (0,1):
            line(d,[(i+t,0),(i+t+4,10),(i+t+4,21),(i+t,31)],'434753')
            line(d,[(0,i+t),(10,i+4+t),(21,i+4+t),(31,i+t)],'393e46')
    for t in (10,21):
        fill(d,0,t,31,t,'131c24')
        fill(d,t,0,t,31,'131c24')
    store('tread',im)


def generate():
    paint()
    for name,m,active in [('fuel_pump',pump(False),False),('fuel_pump',pump(True),True),
                          ('service_pylon',pylon(),False)]:
        parts=m.ready(name,32)
        lower=g.clip(parts,1,0,16,0,continuous_y=True)
        upper=g.clip(parts,1,16,32,16,continuous_y=True)
        suffix='_on' if active else ''
        g.write_model(name+'_lower'+suffix,lower,P+'vermilion')
        g.write_model(name+'_upper'+suffix,upper,P+'vermilion')
        if not active:
            g.write_model(name+'_item',lower+[v.shifted(dy=16) for v in upper],P+'vermilion','cutout',g.DISPLAY_TALL)
    for name,piece in [('tool_cart',cart),('tool_board',board),('safety_bollard',bollard)]:
        g.write_model(name,piece().ready(name),P+('amber' if name=='safety_bollard' else 'vermilion'))
    for name,piece,particle in [('garage_wheel',wheel,'tread'),('air_compressor',compressor,'vermilion'),('work_light',light,'navy')]:
        for active in (False,True):
            g.write_model(name+('_on' if active else ''),piece(active).ready(name),P+particle)
    return 17


if __name__=='__main__':
    generate()

