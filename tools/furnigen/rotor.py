"""Rotor metal shop. North-facing equipment in sixteenths of a block."""
from PIL import Image, ImageDraw

import generate_furniture as g
import riverside_materials as mats
from riverside import C, cull_internal, fill, glyphs, line, rim, tint

P = 'rt_'
PAINT = dict(black='1d2630', iron='374653', grey='5a6c76', fern='2f7066', jade='499588', pine='1d4849',
             bone='dfd7af', ivory='fae9c3', gold='edac32', rust='ac6725', red='ba372d', cherry='802b2b',
             copper='b86537', brass='d28c44', ice='86eff2', lime='80efa1', blue='3270a3')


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


def footing(b):
    b(.5,0,1.5,15.5,1.25,15.5,'iron','plinth',side='plinth',back='plinth')
    b(1,1.25,2,15,10.5,15,'fern','hatch',side='gills',back='service')
    b(.5,10.5,1.5,15.5,11.25,15.5,'pine','beam',side='beam',back='beam')
    b(0,11.25,1,16,12,16,'steel','track',side='track',top='table',back='track')


def press(on):
    p=Part()
    b=p.b
    footing(b)
    for x in (.25,13.25):
        b(x,12,3,x+2.5,23.75,14.5,'jade','post',side='post_side',back='post')
        b(x+.375,12.875,2.5,x+2.125,22.75,3,'pine','guide')
    b(.25,23.75,2,15.75,24.75,15,'pine','beam',side='beam',back='beam')
    b(.5,24.75,2.25,15.5,29.75,14.75,'fern','press_head',side='grate',top='lid',back='service')
    b(4.5,29.75,5.25,11.5,31,11.75,'iron','track',top='cap',side='track',back='track')
    b(6,25.25,1.625,10,29.25,2.25,'black','gauge_hi' if on else 'gauge')
    b(1.5,25.5,1.875,4.375,26.625,2.25,'lime' if on else 'gold','power_on' if on else 'power',glow=('north',) if on else ())
    b(.375,14.375,1.25,2.625,18,2.5,'iron','buttons')
    b(.875,16.125,.75,2.125,17.375,1.25,'red','stop')
    b(3.125,12,3.75,12.875,13.25,13.75,'iron','die',top='table')
    b(5,13.25,5,11,14,12.5,'steel','track',top='billet')
    y=14 if on else 19
    b(3.25,y,3.625,12.75,y+2,13.875,'gold','warning',side='warning',back='warning')
    b(4.375,y+2,4.75,11.625,y+2.75,12.75,'iron','die',side='die')
    b(5.75,y+2.75,6,10.25,23.75,11.5,'steel','piston',side='piston',back='piston')
    return p


def mill(on):
    p=Part()
    b=p.b
    footing(b)
    # Offset spindle, fixed column, movable cutting head and clamped stock.
    b(9.75,12,9.25,14.875,26.75,14.75,'fern','guide',side='post_side',back='post')
    b(10.375,12,8.875,14.25,26.25,9.25,'grey','rack')
    b(2,12,4,10.125,13,9.125,'iron','track',top='table')
    for x in (2,8.625):
        b(x,13,4.375,x+1.5,15.25,9.125,'grey','jaw',side='die',top='teeth')
    b(3.5,13,4.875,8.625,15,8.75,'copper','stock',top='billet')
    b(5.125,12.25,2,6.875,13.75,4,'steel','piston')
    b(3.875,12.125,1.125,8.125,15.875,2,'iron','wheel')
    b(5.5,13.375,.5,6.5,14.375,1.125,'brass','bolt')
    y=20 if on else 22.75
    b(2.5,y,3.25,14.875,y+4.25,8.875,'bone','mill_head',side='air',back='air')
    b(2.125,y+.5,3.125,2.5,y+3.625,8.625,'fern',side='gills')
    b(2.875,y+4.25,8,7.625,y+6.125,8.875,'fern','grate')
    b(2.875,y+4.25,3.75,7.625,y+6.125,8,'fern','grate',top='cap')
    b(3.875,y-1.875,4.875,7.625,y,8.625,'iron','chuck',side='chuck',back='chuck')
    b(4.625,y-3,5.625,6.875,y-1.875,7.875,'steel','piston',side='piston')
    b(5.125,y-5,6.125,6.375,y-3,7.375,'grey','bit_on' if on else 'bit',side='bit',back='bit')
    b(9.75,y+.75,2.625,13.5,y+3.375,3.25,'black','digits_on' if on else 'digits',glow=('north',))
    b(14.875,y+1,4,15.75,y+3.375,6.375,'red',side='stop')
    return p


def welder(on):
    p=Part()
    b=p.b
    for x in (.75,13.5):
        b(x,0,2,x+1.75,5.625,14,'iron','post',side='gills',back='post')
    b(2.5,1.5,4,13.5,2.125,12,'grey','track')
    b(.25,5.625,1,15.75,6.5,15,'steel','die',side='track',top='table',back='track')
    b(8.5,6.5,3.5,15.25,7.125,14,'rubber')
    b(8.25,7.125,3.25,15.5,13.25,14.25,'cherry','amps_on' if on else 'amps',side='weldside',back='fan',glow=('north',) if on else ())
    b(8.5,13.25,3.5,15.25,13.875,14,'red','red_edge',side='red_edge')
    for z in (5,11.375):
        b(11.25,13.875,z,12.5,15,z+1.125,'black')
    b(11.25,15,5,12.5,15.75,12.5,'rubber',side='hose')
    b(9,8.125,2.5,10.5,9.625,3.25,'brass','bolt')
    b(13.25,10,2.625,14.875,11.625,3.25,'black','knob')
    # A continuous lead runs forward from the connector and doubles back to the torch.
    b(9.375,8.5,1.5,10.125,9.25,2.5,'rubber')
    b(3.625,8.5,.75,10.125,9.25,1.5,'black','hose')
    b(3.625,8.5,1.5,4.375,9.25,4.625,'rubber')
    b(3.375,8.375,4.625,4.625,10.5,5.875,'black')
    b(3.25,10.5,4.5,4.75,11.75,9.5,'blue',side='nozzle')
    b(3.5,9.25,8,4.5,10.5,9.125,'brass','tip',side='tip')
    b(1.25,6.5,6.25,3.875,7.375,12.625,'iron','track',top='plate')
    b(4.125,6.5,6.25,6.75,7.375,12.625,'grey','track',top='plate')
    if on:
        b(3.625,7.375,8.125,4.375,9.25,9,'ice','arc',side='arc',back='arc',glow=('north','east','west','south'))
        b(3.875,6.75,6.5,4.125,7.375,12.375,'ice',top='seam',glow=('up',))
    return p


def belt(on):
    p=Part()
    b=p.b
    for x in (1,13.5):
        for z in (1.75,12.75):
            b(x-.25,0,z-.25,x+1.75,.625,z+1.75,'rubber')
            b(x,.625,z,x+1.5,9.25,z+1.5,'fern','post',side='post_side',back='post')
    b(2.5,2.5,2,13.5,3.375,3,'pine','beam')
    b(2.5,2.5,13,13.5,3.375,14,'pine','beam')
    b(0,9.25,1.25,16,10.5,14.75,'iron','rollers',side='track',back='rollers')
    b(0,10.5,2,16,12,14,'rubber',top='treads_on' if on else 'treads')
    for z in (1,14):
        b(0,10.5,z,16,11.75,z+1,'gold','flow_on' if on else 'flow',back='warning',glow=('north',) if on else ())
    b(4,6.25,6,12,9.25,13,'pine','grate',side='vent',back='fan')
    if on:
        b(3.375,12,4.5,12.625,13,11.5,'grey','track',top='billet',side='track',back='track')
    return p


def panel(on):
    p=Part()
    b=p.b
    b(2,1.25,12.25,14,14.75,16,'grey',side='gills',top='lid')
    b(2.375,1.625,11.75,13.625,14.375,12.25,'bone','caution')
    b(3,3,11.125,7.125,12.75,11.75,'iron','switch_on' if on else 'switch')
    y=9.625 if on else 4
    b(4,y,9.625,6.125,y+1.375,11.125,'steel','bolt')
    b(3.375,y-.25,8.875,6.75,y+1.625,9.625,'red','red_edge',side='stop')
    b(8.5,3,11.375,12.625,4.5,11.75,'black','power_on' if on else 'power',glow=('north',) if on else ())
    for y in (0,14.75):
        b(6,y,13.375,10,y+1.25,15.5,'iron','sleeve')
    return p


def valve(on):
    p=Part()
    b=p.b
    b(5,0,10,11,16,16,'copper','pipe',side='pipe',top='endcap')
    for y in (1,12.875):
        b(4.25,y,9.125,11.75,y+2,10,'brass','flange')
        for x in (4.25,11):
            b(x,y,10,x+.75,y+2,16,'rust',side='flange')
    b(6,6,6.75,10,10,10,'brass','wheel',side='tip')
    b(7,7,5.25,9,9,6.75,'steel','bolt')
    # Open rim and four spokes leave the pipe visible through the gaps.
    for y in (3,11.75):
        b(5.25,y,4.125,10.75,y+1.25,5.25,'red','red_edge')
    for x in (3,11.75):
        b(x,5.25,4.125,x+1.25,10.75,5.25,'red','spoke')
    for x in (4,10.75):
        for y in (4,10.75):
            b(x,y,4.125,x+1.25,y+1.25,5.25,'red','red_edge')
    b(4.25,7.5,4.25,11.75,8.5,5.25,'cherry','red_edge')
    for y in (4.25,8.5):
        b(7.5,y,4.25,8.5,y+3.25,5.25,'cherry')
    b(6.75,6.75,3.5,9.25,9.25,4.25,'brass','open' if on else 'closed',glow=('north',) if on else ())
    x,y=(7.5,11.75) if on else (11.75,7.5)
    b(x,y,3,x+1,y+1,4.125,'ivory','bolt')
    return p


def cabinet():
    p=Part()
    b=p.b
    b(.75,0,1.5,15.25,1.25,15.25,'iron','plinth',side='plinth',back='plinth')
    b(.5,1.25,2.25,15.5,29.375,15.5,'fern','shadow',side='tallside',back='tallback')
    b(.375,29.375,1.5,15.625,30.125,15.625,'jade','beam',side='beam',back='beam')
    for x in (1,8.125):
        b(x,15,1.5,x+6.875,28.875,2.25,'bone','locker' if x==1 else 'tools')
    for x in (6.25,8.875):
        b(x,19.5,.875,x+.875,23.125,1.5,'iron','grip')
    for i in range(4):
        y=1.75+i*3.25
        b(1,y,1.625,15,y+3,2.25,'jade','drawer')
        b(5,y+1.5,.875,11,y+2.25,1.625,'steel','track')
    return p


def bench():
    p=Part()
    b=p.b
    for x in (1,13.25):
        for z in (1.5,12.75):
            b(x,0,z,x+1.75,11,z+1.75,'pine','post',side='post_side',back='post')
    b(2.75,2,1.625,13.25,2.75,14.375,'grey','beam',top='tray',back='beam')
    b(2.75,7,1.5,13.25,11,14.5,'fern','drawer',side='gills',back='service')
    b(5,9,.875,11,9.875,1.5,'steel','track')
    b(0,11,0,16,12.5,16,'grey','ruler',side='track',top='bench',back='track')
    b(1.25,12.5,1,7.25,13.25,7,'iron','track',top='plate')
    b(2.125,13.25,1.75,6.375,14.25,6.375,'blue','jaw',side='blue_edge')
    for z in (1.5,5.5):
        b(1.75,14.25,z,6.75,15.625,z+1.125,'blue','blue_edge',side='jaw')
        b(1.625,15.625,z,6.875,16,z+1.125,'steel',top='teeth')
    b(3.625,13.375,.75,4.875,14.25,1.75,'steel','bolt')
    b(2.375,13.5,.25,6.125,14.125,.75,'iron','track')
    return p


def sign():
    p=Part()
    b=p.b
    b(.25,2.75,14.875,31.75,13.25,16,'iron',back='service')
    b(0,3,14.375,32,13,14.875,'pine','marquee',glow=('north',))
    for y in (2.625,13):
        b(.25,y,14.125,31.75,y+.375,14.875,'gold','rim')
    return p



def save(key, im):
    g.DEFAULT_TEX[P+key]=g.NS+P+key
    im.save(g.TEX_DIR/(P+key+'.png'))


def sheet(k,w=16,h=16):
    im=Image.new('RGB',(w,h),C(PAINT.get(k,k)))
    return im,ImageDraw.Draw(im)


FONT={**glyphs,'Р':(6,5,6,4,4),'О':(2,5,5,5,2),'Т':(7,2,2,2,2),'М':(5,7,5,5,5),'А':(2,5,7,5,5)}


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
    for k in ('steel','rubber'):
        g.DEFAULT_TEX[P+k]=g.NS+mats.NAMES[k]
    for k,c in PAINT.items():
        im,d=sheet(k)
        for y,n in ((0,18),(1,8),(3,3),(12,-4),(14,-11),(15,-17)):
            fill(d,0,y,15,y,tint(c,n))
        save(k,im)
    # Rotor symbol, half-tooth offset and individual enamel lettering.
    im,d=plate('pine',64,20)
    for b in (-1,1):
        fill(d,10+b*6-1,8,10+b*6+1,12,'f6b634')
        fill(d,8,10+b*6-1,12,10+b*6+1,'f6b634')
    for r,c in ((6,'ffbe33'),(4,'204345'),(2,'f7e9bc')):arc(d,10,10,r,c)
    fill(d,20,3,20,16,'4d9080')
    label(d,24,5,'РОТОР','ffebbe',2)
    studs(d,64,20)
    save('marquee',im)
    for k,col in [('beam','pine'),('rim','gold'),('track','a0b1aa'),('die','iron'),('blue_edge','blue'),
                  ('red_edge','red'),('jaw','grey'),('plinth','black'),('flange','rust')]:
        im,d=plate(col,32,8)
        c=PAINT.get(col,col)
        for y,n in [(1,29),(2,9),(5,-9),(6,-24)]:
            fill(d,0,y,31,y,tint(c,n))
        if k not in ('rim','track'):studs(d,32,8)
        if k=='die':
            for x in (8,21):fill(d,x,0,x+2,4,'172530')
        if k=='jaw':
            for x in range(5,28,4):line(d,[(x,2),(x+2,4)],'abbdbb')
        if k=='track':fill(d,3,2,23,2,'e2ebd6')
        save(k,im)
    for k,col in [('piston','95a8ae'),('post','fern'),('guide','496374'),('post_side','jade'),
                  ('sleeve','iron'),('pipe','copper'),('grip','grey'),('tip','brass'),('spoke','red'),
                  ('rack','grey'),('chuck','iron')]:
        im,d=plate(col,16,32)
        c=PAINT.get(col,col)
        for x,t in enumerate((-33,-22,-9,4,21,46,57,17,6,-3,-5,-16,-34,-23,6,-22)):
            fill(d,x,0,x,31,tint(c,t))
        if k in ('post','post_side','guide'):
            rim(d,4,2,11,29,tint(c,-39),tint(c,32))
            fill(d,5,3,10,28,tint(c,-12))
            if k=='guide':
                for y in (4,26):fill(d,7,y,8,y+1,'d4e5cf')
        if k in ('chuck','grip','rack','tip'):
            for y in range(2,32,4 if k!='rack' else 3):
                fill(d,2,y,13,y,tint(c,-40))
                fill(d,2,y+1,13,y+1,tint(c,33))
        if k in ('pipe','sleeve'):
            for y in (7,24):
                fill(d,0,y,15,y,tint(c,-38))
                fill(d,0,y+1,15,y+1,tint(c,35))
        save(k,im)
    for k,c in [('warning','f2af29'),('flow','edbd49'),('flow_on','8bffbd')]:
        im,d=plate('black',32,8)
        for x in range(-8,32,8):
            for y in range(8):
                t=7-y if k=='warning' else min(y,7-y)+1
                fill(d,x+t,y,x+t+3,y,c)
        save(k,im)
    for k,c in [('gills','fern'),('air','bone'),('weldside','cherry'),('vent','pine'),('grate','jade'),
                ('service','36514f'),('tallside','397c73'),('tallback','2b5b58'),('shadow','183538')]:
        h=64 if k.startswith('tall') or k=='shadow' else 24
        im,d=plate(c,32,h)
        base=PAINT.get(c,c)
        if h==64:
            for x in (4,17):
                rim(d,x,5,x+10,58,tint(base,-28),tint(base,18))
            if k=='tallside':
                for y in (10,13,16,48,51,54):
                    fill(d,6,y,25,y+1,'214943')
                    fill(d,6,y+2,25,y+2,'599486')
        else:
            for y in range(5,21,4):
                fill(d,4,y,27,y+1,'182c37')
                fill(d,4,y+2,27,y+2,tint(base,25))
            if k in ('service','weldside'):
                fill(d,2,3,15,20,tint(base,-18))
                rim(d,3,4,14,19,tint(base,-35),tint(base,31))
                label(d,5,7,'07','eccb80')
                fill(d,5,15,12,16,'d29a41')
        studs(d,32,h)
        save(k,im)
    for k,c in [('hatch','fern'),('lid','jade'),('plate','5e7681'),('billet','adbec0'),('table','grey'),
                ('bench','8a9da0'),('tray','iron'),('teeth','687c87'),('stock','bf733a')]:
        im,d=plate(c,32,32)
        base=PAINT.get(c,c)
        if k=='hatch':
            rim(d,4,3,27,28,'163737','5d9d89')
            for x in (5,22):fill(d,x,6,x+4,7,'243b3d')
            fill(d,11,11,20,19,'264945')
            label(d,13,13,'Р7','f1d081')
            for y in (22,25):fill(d,7,y,24,y,'183f3b')
        elif k in ('table','teeth','tray'):
            for y in range(3,30,3 if k=='teeth' else 7):
                fill(d,1,y,30,y,tint(base,-49))
                fill(d,1,y+1,30,y+1,tint(base,44))
        elif k=='bench':
            for x in range(4,31,5):
                for y in range(3,30,5):fill(d,x,y,x+1,y+1,'5b727c')
            # Flat steel square and a stub of chalk.
            fill(d,3,6,5,23,'273e47')
            fill(d,3,21,13,23,'273e47')
            for y in range(8,21,3):fill(d,4,y,5,y,'eddaac')
            fill(d,10,8,11,15,'fff0d4')
        else:
            for i in range(4):
                y=4+6*i
                fill(d,2+i*3,y,18+i*3,y,tint(base,18))
                fill(d,10,y+2,21,y+2,tint(base,-12))
            rim(d,2,2,29,29,tint(base,29),tint(base,-26))
            if k=='billet':fill(d,5,4,22,4,'ebf4df')
        if k not in ('billet','teeth','stock'):studs(d,32,32)
        save(k,im)
    for k in ('gauge','gauge_hi'):
        im,d=plate('iron',32,32)
        for r,c in [(15,'bbbcac'),(14,'1f2c34'),(12,'f7e9ba')]:arc(d,15,15,r,c)
        for x,y in [(5,16),(7,10),(10,6),(15,5),(21,6),(24,10),(25,16)]:
            fill(d,x,y,x+1,y+1,'99412c' if x>=21 else '374653')
        label(d,12,21,'07','4f615f')
        tip=(23,9) if k=='gauge_hi' else (7,15)
        for i in range(2):line(d,[(15,17+i),(tip[0],tip[1]+i)],'c03e2d')
        arc(d,15,17,2,'222f39')
        save(k,im)
    for k in ('wheel','bolt','knob','stop','cap','fan','endcap','open','closed'):
        base={'stop':'red','cap':'grey','endcap':'copper','open':'brass','closed':'brass','knob':'black'}.get(k,'iron')
        im,d=plate(base,16,16)
        arc(d,7,7,7,'9ba6a2')
        arc(d,7,7,6,'263945')
        if k in ('wheel','fan','cap'):
            for a,b in [(1,7),(7,1),(3,3),(3,11)]:
                line(d,[(a,b),(14-a,14-b)],'879d98')
            arc(d,7,7,2,'d7bc85' if k=='wheel' else '5d7782')
            if k=='fan':rim(d,2,2,12,12,'35454e','334453')
        elif k in ('open','closed'):
            arc(d,7,7,5,'1c5f48' if k=='open' else '992a21')
            if k=='open':
                fill(d,6,3,8,11,'c1ffd9')
            else:
                fill(d,3,6,11,8,'ffde95')
        elif k=='stop':
            arc(d,7,7,5,'de4333')
            fill(d,5,4,8,4,'ff9b73')
        elif k=='bolt':
            arc(d,7,7,4,'dbc79d')
            line(d,[(5,9),(9,5)],'4e5964')
        elif k=='endcap':
            arc(d,7,7,6,'844528')
            arc(d,7,7,4,'332526')
        else:
            arc(d,7,7,4,'0a1720')
            fill(d,6,2,7,6,'f9d782')
        save(k,im)
    for k,col in [('power','ffae43'),('power_on','78ffad'),('digits','efa940'),('digits_on','8bffcc'),
                  ('amps','ec754b'),('amps_on','96f3ff'),('switch','efa54d'),('switch_on','5ae3a7')]:
        if k.startswith('switch'):
            im,d=plate('iron',12,32)
            fill(d,4,3,7,28,'0c1a21')
            y=26 if k=='switch_on' else 4
            fill(d,2,y,9,y+1,col)
        elif k.startswith('amps'):
            im,d=plate('black',32,24)
            fill(d,11,2,28,12,'132436')
            label(d,14,4,'125' if k=='amps_on' else '000',col)
            for x in range(13,28,3):fill(d,x,11,x+1,11,col)
            for x in range(13,30,3):fill(d,x,15,x,21,'77888c')
            arc(d,6,17,3,'ab7338')
            arc(d,6,17,2,'23313b')
        elif k.startswith('digits'):
            im,d=plate('black',16,12)
            label(d,2,3,'360' if k=='digits_on' else '000',col)
            fill(d,3,9,12,9,'698a89')
        else:
            im,d=plate('black',16,8)
            for i in range(3):fill(d,2+4*i,2,5+4*i-1,5,col if i==0 or k=='power_on' else '495563')
        save(k,im)
    im,d=plate('bone',32,32)
    d.polygon([(9,5),(2,20),(16,20)],fill=C('2b3238'))
    d.polygon([(9,8),(4,19),(14,19)],fill=C('f4ae29'))
    line(d,[(10,11),(7,15),(10,15),(8,18)],'212123')
    fill(d,6,21,13,21,'886645')
    studs(d,32,32)
    save('caution',im)
    for k in ('press_head','mill_head','drawer','ruler','rollers','nozzle'):
        col={'press_head':'fern','mill_head':'bone','drawer':'jade','ruler':'grey','rollers':'black','nozzle':'blue'}[k]
        im,d=plate(col,32,12)
        if k.endswith('head'):
            x=1 if k=='press_head' else 4
            fill(d,x,2,x+10,9,'14363a')
            if k=='press_head':label(d,x+1,4,'Р7','fcd475')
            for y in (4,6,8):fill(d,23,y,28,y,'405b5b')
        elif k=='drawer':
            fill(d,3,4,9,7,'e9e3be')
            fill(d,4,5,7,5,'4f605f')
            fill(d,12,4,27,5,'163841')
        elif k=='ruler':
            for x in range(2,31,2):fill(d,x,1,x,7 if x%8==0 else 4,'f7e3ab')
            fill(d,1,9,30,9,'344951')
        elif k=='rollers':
            for x in (4,12,20,28):
                arc(d,x,5,3,'8faba8')
                arc(d,x,5,1,'304152')
        else:
            fill(d,6,3,28,6,'7ba8ae')
            fill(d,1,2,5,8,'ca5932')
        save(k,im)
    for k in ('locker','tools'):
        im,d=plate('bone',16,32)
        for y in (3,6,9,23,26):
            fill(d,3,y,12,y+1,'556663')
            fill(d,3,y+2,12,y+2,'fff2c7')
        fill(d,3,14,12,20,'244847' if k=='locker' else '9b422b')
        label(d,4,15,'07' if k=='locker' else 'Р7','f3cd81')
        save(k,im)
    im,d=plate('iron',8,16)
    for y,c in [(4,'ba473a'),(11,'73de96')]:arc(d,4,y,2,c)
    save('buttons',im)
    for k in ('bit','bit_on','arc','hose','seam'):
        im,d=plate('black',8,16)
        if k.startswith('bit'):
            for y in range(-6,16,6):
                for i in range(3):line(d,[(0,y+i),(7,y+6+i)],'dfe6dc' if k=='bit' else '7fd6de')
        elif k=='hose':
            for x in range(1,8,2):fill(d,x,2,x,13,'405262')
        elif k=='arc':
            fill(d,0,0,7,15,'60e6ff')
            line(d,[(4,0),(2,6),(6,9),(4,15)],'ffffff')
            fill(d,2,12,6,15,'ffffff')
        else:
            fill(d,0,0,7,15,'79c6da')
            for y in range(1,16,3):fill(d,1,y,6,y+1,'cdfdfb')
        save(k,im)
    for active in (False,True):
        im,d=plate('black',32,24)
        for x in range(-2 if active else 0,32,4):
            fill(d,x,1,x+1,22,'48545d')
            fill(d,x,1,x,22,'687477')
        for y in (1,21):fill(d,0,y,31,y+1,'24333b')
        for x in range(2,32,8):
            fill(d,x,2,x+1,2,'94ffd6' if active else 'ba9959')
        save('treads_on' if active else 'treads',im)


def generate():
    paint()
    for name,piece in [('hydraulic_press',press),('milling_machine',mill),('tool_cabinet',None)]:
        for on in ((False,True) if piece else (False,)):
            parts=(piece(on) if piece else cabinet()).ready(height=32)
            lower=g.clip(parts,1,0,16,0,continuous_y=True)
            upper=g.clip(parts,1,16,32,16,continuous_y=True)
            suffix='_on' if on else ''
            g.write_model(name+'_lower'+suffix,lower,P+'fern')
            g.write_model(name+'_upper'+suffix,upper,P+'fern')
            if not on:
                g.write_model(name+'_item',lower+[v.shifted(dy=16) for v in upper],P+'fern','cutout',g.DISPLAY_TALL)
    parts=sign().ready(width=32)
    a=g.clip(parts,0,0,16,0,continuous_x=True)
    b=g.clip(parts,0,16,32,16,continuous_x=True)
    g.write_model('rotor_sign_foot',a,P+'pine')
    g.write_model('rotor_sign_head',b,P+'pine')
    g.write_model('rotor_sign_item',[v.shifted(dx=-8) for v in a]+[v.shifted(dx=8) for v in b],
                  P+'pine','cutout',g.DISPLAY_WIDE)
    g.write_model('vise_bench',bench().ready(),P+'grey')
    for name,piece,key in [('factory_belt',belt,'iron'),('arc_welder',welder,'red'),
                           ('valve_pipe',valve,'copper'),('breaker_panel',panel,'bone')]:
        for on in (False,True):
            g.write_model(name+('_on' if on else ''),piece(on).ready(),P+key)
    return 25


if __name__=='__main__':
    generate()
