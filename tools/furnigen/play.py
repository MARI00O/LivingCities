"""Dvor playground. Swing parts 0 and 1 are also the renderer's two moving meshes."""
from random import Random

from PIL import Image, ImageDraw

import generate_furniture as g
from riverside import cull_internal


P='dv_'
SIDES=('north','south','east','west')


class Model:
    def __init__(self):
        self.parts=[]

    def add(self,x,y,z,X,Y,Z,k,front=None,top=None,wall=None,side=None):
        d={f:P+wall for f in SIDES} if wall else {}
        if front:d['north']=P+front
        if top:d['up']=P+top
        if side:d.update(east=P+side,west=P+side)
        self.parts.append(g.Box((x,y,z),(X,Y,Z),P+k,faces=d,fit=d.keys()))

    def check(self):
        for i,p in enumerate(self.parts):
            assert all(-16<=a<b<=32 for a,b in zip(p.f,p.t)),(p.tex,p.f,p.t)
            for q in self.parts[:i]:
                assert not all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)),(p.tex,p.f,q.tex,q.f)
        return cull_internal(self.parts)


def swing(i):
    m=Model()
    b=m.add
    if i==0:
        b(.25,7.625,3.25,15.75,8.75,12.75,'tire','edge')
        for z in (3.25,6.5,9.75):
            b(1.75,8.75,z,14.25,10,z+3,'chili',top='board')
        for x in (.25,14.25):
            b(x,8.75,3.25,x+1.5,10,12.75,'chili','pin',top='hinge')
            b(x,7,6.5,x+1.5,7.625,9.5,'iron')
    elif i==1:
        # A local y of -6..26 means y=10..42 relative to the installation floor.
        for x in (1,15):
            b(x-.625,-6,7.375,x+.625,-4.75,8.625,'steel','pin')
            b(x-.5,-4.75,7.5,x+.5,1.5,8.5,'amber',wall='grip')
            for n in range(3):
                b(x-.375,1.5+7.75*n,7.625,x+.375,9.25+7.75*n,8.375,'steel',wall='links')
            b(x-.625,24.75,7.375,x+.625,26,8.625,'iron',wall='socket')
    elif i==2:
        for x in (0,12):b(x,12,6.5,x+4,15,9.5,'amber',wall='stripe')
        b(4,11.5,6.25,12,15.5,9.75,'navy','badge')
        for x in (1,15):
            b(x-.875,10,6.875,x+.875,12,9.125,'steel',wall='pivot')
    else:
        stage=i%3
        if stage==0:
            b(4,0,2.5,12,1.25,13.5,'iron',top='shoe')
            b(5.5,1.25,5.5,10.5,4,10.5,'amber',wall='cuff')
            b(6.375,4,6.375,9.625,16,9.625,'sea',wall='pole')
            for x in (5,10):
                for z in (3.25,11.625):
                    b(x,1.25,z,x+1,1.75,z+1,'steel')
        elif stage==1:
            b(6.375,0,6.375,9.625,16,9.625,'sea',wall='pole')
            b(6.75,4,6.125,9.25,9,6.375,'navy','number' if i==4 else 'arrow')
        else:
            b(6.375,0,6.375,9.625,10,9.625,'sea',wall='pole')
            b(5.75,10,5.75,10.25,15.5,10.25,'navy',wall='pivot')
            b(6.25,15.5,6.25,9.75,16,9.75,'sea')
            if i==5:
                b(10.25,12,6.5,16,15,9.5,'amber',wall='stripe')
                b(3.75,12,6.5,5.75,15,9.5,'amber')
                b(3.25,11.875,6.375,3.75,15.125,9.625,'chili')
            else:
                b(0,12,6.5,5.75,15,9.5,'amber',wall='stripe')
                b(10.25,12,6.5,12.25,15,9.5,'amber')
                b(12.25,11.875,6.375,12.75,15.125,9.625,'chili')
    return m


def spinner(active=False):
    m=Model()
    b=m.add
    if active:
        b(6,.25,6,10,3.5,10,'iron')
        return m
    b(3,0,3,13,1.25,13,'iron',top='shoe')
    b(5.75,1.25,5.75,10.25,4,10.25,'steel',wall='socket')
    b(2.5,4,.5,13.5,6,15.5,'sea','reflect',top='rotor')
    for x in (.5,13.5):b(x,4,2.5,x+2,6,13.5,'sea',side='reflect')
    b(3.25,6,5.5,12.75,8.875,13,'amber',wall='vents')
    b(2.75,8.875,5,13.25,10,13.5,'chili',top='cushion')
    b(3,10,12.375,13,15,13.75,'sea','sun')
    for x in (1.25,13.75):
        b(x,6,4,x+1,12,5,'amber')
        b(x,6,10,x+1,12,11,'amber')
        b(x,12,4,x+1,13,11,'navy',side='rubber')
    return m


def slide():
    m=Model()
    b=m.add
    for x,h in ((2,2),(12,6.125),(20,9.5)):
        for z in (2.5,11):
            b(x,0,z,x+2.25,h,z+2.5,'sea',wall='post')
    b(24,10.5,1,29,12,15,'sea',top='deck')
    for z in (1,13.5):
        b(24,12,z,29,15.25,z+1.5,'chili','pin')
        b(27.5,0,z,29,10.5,z+1.5,'navy')
    b(29,4.5,1,32,6,15,'amber',top='deck')
    for z in (1,13.5):b(30,0,z,31.75,4.5,z+1.5,'sea')
    return m


def chute(head):
    # Rotate two pieces about their upper edges so their 22.5 degree slopes match at x=16.
    from math import cos, tan, radians
    a = radians(22.5)
    x, end = (0, 8) if head else (.875, 16)
    y = 12 - (end-x + (0 if head else 8))*tan(a)
    m = Model()
    right = x + (end-x)/cos(a)
    m.add(x,y-1.5,2.25,right,y,13.75,'amber',top='glide' if head else 'gloss')
    for z in (1,13.75):
        m.add(x,y-1.5,z,right,y+1.75,z+1.25,'chili',front='lip')
    pieces = m.check()
    for part in pieces:
        part.rot = ('z',22.5,[x,y,8])
        part.skip.add('west' if head else 'east')
    return pieces


def sandpit():
    m=Model()
    b=m.add
    b(0,0,0,16,1,16,'iron')
    b(1.5,1,1.5,14.5,3.5,14.5,'sand')
    for z in (0,14.5):b(0,1,z,16,4,z+1.5,'sea',wall='rim')
    for x in (0,14.5):b(x,1,1.5,x+1.5,4,14.5,'amber',side='rim')
    for x in (0,13):
        for z in (0,13):b(x,4,z,x+3,4.625,z+3,'chili',top='screw')
    b(3,3.5,4,9,6,10,'dune','door')
    for x in (2.75,7.25):
        for z in (3.75,8.25):
            b(x,6,z,x+2,7.875,z+2,'sand',wall='castle')
    b(5.75,6,7,6.125,10,7.375,'navy')
    b(6.125,8.625,7,8.25,10,7.375,'chili')
    b(10.5,3.5,7.5,13.5,6,10.5,'chili',wall='pail')
    b(10.25,6,7.25,13.75,6.5,10.75,'amber',top='bucket')
    b(8.5,3.5,11.5,10.5,4,13,'sea')
    b(10.5,3.625,12,13.5,4,12.5,'amber')
    return m


def pony():
    m=Model()
    b=m.add
    b(3,0,3,13,1,13,'navy',top='shoe')
    b(6.875,1,7,9.125,6,9.25,'iron')
    for y in (1.375,2.875,4.375):
        for z in (5.5,10):b(5.5,y,z,10.5,y+.625,z+.875,'amber')
        for x in (5.5,9.625):b(x,y,6.375,x+.875,y+.625,10,'amber')
    b(5,6,2.25,11,8,14,'chili',side='saddle')
    b(5.25,8,5,10.75,8.625,11.5,'navy',top='cushion')
    b(6,8,2,10,13,5,'chili')
    b(5.75,11,.25,10.25,13.25,2,'sand','snout')
    b(6,13,2,10,14.625,5,'chili',front='eye',side='profile')
    for x in (6,9):b(x,14.625,3,x+1,15.875,4.5,'chili')
    b(7,10,5,9,14.625,6,'amber')
    b(6.5,8,12,9.5,9.25,15.5,'amber')
    for x in (2.875,10):
        b(x,9,3,x+3.125,10,4,'navy')
    for x in (3.25,11):
        b(x,5,3,x+1.75,7,5.375,'sea')
        b(x,5,10,x+1.75,7,12.375,'sea')
    return m


def bar():
    m=Model()
    b=m.add
    for x in (2.5,13.5):
        b(x-2,0,4,x+2,1.25,12,'iron',top='shoe')
        b(x-1.375,1.25,6.625,x+1.375,3.5,9.375,'amber',wall='cuff')
        for low,high in [(3.5,16),(16,28)]:
            b(x-1,low,7,x+1,high,9,'sea',wall='pole')
        b(x-1.375,28,6.625,x+1.375,30.5,9.375,'amber',wall='pivot')
        b(x-1,30.5,7,x+1,31,9,'navy')
    b(3.875,28.75,7.5,12.125,29.75,8.5,'steel')
    for x in (4.25,9.125):
        b(x,28.5,7.25,x+2.625,30,7.5,'tire','rubber')
        b(x,29.75,7.5,x+2.625,30,8.5,'tire')
        b(x,28.5,7.5,x+2.625,28.75,8.5,'tire')
        b(x,28.5,8.5,x+2.625,30,8.75,'tire')
    b(.5,14,6.5,4.5,18,7,'navy','strong')
    return m


def stepper():
    m=Model()
    b=m.add
    b(1,0,1,15,1.25,15,'iron',top='shoe')
    b(5,1.25,10.875,11,3.25,14.25,'amber',wall='cuff')
    b(6.5,3.25,11,9.5,20,14,'sea',wall='pole')
    for x,h in ((2,4.875),(9.5,3.625)):
        b(x+.75,1.25,6,x+3.75,h-1,9.75,'steel',wall='piston')
        b(x,h-1,1.625,x+4.5,h,10.5,'chili',top='tread')
        b(x,h,1.625,x+4.5,h+.75,2.375,'amber')
    b(1,20,11,15,21.5,12.5,'amber')
    for x in (1,13.5):
        b(x,20,8,x+1.5,21.5,11,'amber')
        b(x-.125,19.875,4,x+1.625,21.625,8,'navy',wall='grip')
    b(4.5,21.5,10.25,11.5,25.75,13.5,'navy','counter')
    b(5.125,21.75,10,10.875,22.375,10.25,'amber','keys')
    return m


def mat(blue):
    m=Model()
    m.add(0,0,0,16,16,16,'tire',top='blue' if blue else 'ochre',wall='base_blue' if blue else 'base_ochre')
    return m

SINGLE={'play_spinner':spinner,'play_spinner_on':lambda:spinner(True),'sandpit':sandpit,'spring_pony':pony,
        'play_rubber':lambda:mat(True),'track_rubber':lambda:mat(False)}
TALL={'pull_up_bar':bar,'park_stepper':stepper}



def save(k,im):
    g.DEFAULT_TEX[P+k]=g.NS+P+k
    im.save(g.TEX_DIR/(P+k+'.png'))


def paint():
    rng=Random(32)
    palette={
        'navy':'132e40 1c4051 376777','iron':'253140 354559 617284','steel':'577286 8faabb d9e8e7',
        'sea':'086273 12899a 46bcb6','tire':'162439 253246 414c5b','amber':'dc7622 f3a426 ffd662',
        'chili':'ac3031 e64631 ff7d4d','sand':'d49647 ecc070 ffdf95','dune':'b87a38 d79e51 f9d283'}
    def ramp(k):
        return ['#'+v for v in palette[k].split()]
    cream='#ffefbc'
    gold='#ffbd37'
    teal='#159e9e'
    dark='#123145'
    white='#f7ffec'
    red='#ec5233'
    for k in palette:
        lo,base,hi=ramp(k)
        im=Image.new('RGB',(32,32),base)
        d=ImageDraw.Draw(im)
        for i in range(66 if k in ('sand','dune') else 16):
            x,y=rng.randrange(32),rng.randrange(32)
            d.line((x,y,x+rng.randint(1,3),y),lo if i%2 else hi)
        save(k,im)
    for k,base in [('blue','#257e89'),('ochre','#d77b36')]:
        im=Image.new('RGB',(32,32),base)
        d=ImageDraw.Draw(im)
        lo,hi=('#14626f','#49a39d') if k=='blue' else ('#b05a32','#ed9d4c')
        for _ in range(68):
            x,y=rng.randint(1,30),rng.randint(1,30)
            d.line((x,y,x+rng.randint(0,1),y),rng.choice((lo,hi)))
        d.line((0,31,31,31,31,0),lo)
        d.line((0,30,0,0,30,0),hi)
        save(k,im)
        d.rectangle((0,7,31,31),'#303541')
        for y in range(9,32,6):d.line((0,y,31,y),'#222734')
        save('base_'+k,im)
    for k,mat in [('links','iron'),('grip','amber'),('pole','sea'),('post','sea'),('piston','steel'),
                  ('socket','iron'),('cuff','amber'),('pivot','navy'),('pin','chili'),('screw','chili'),
                  ('shoe','iron'),('hinge','chili'),('stripe','amber'),('edge','tire'),('lip','chili'),
                  ('glide','amber'),('gloss','amber'),('board','chili'),('cushion','chili'),('deck','sea'),
                  ('rubber','tire'),('tread','tire'),('rim','sea'),('badge','navy'),('number','navy'),
                  ('arrow','navy'),('reflect','sea'),('rotor','sea'),('vents','amber'),('sun','sea'),
                  ('pail','chili'),('bucket','amber'),('castle','sand'),('door','dune'),('saddle','chili'),
                  ('snout','sand'),('eye','chili'),('profile','chili'),('strong','navy'),('counter','navy'),('keys','iron')]:
        lo,base,hi=ramp(mat)
        im=Image.new('RGB',(32,32),base)
        d=ImageDraw.Draw(im)
        def rect(x,y,X,Y,c):d.rectangle((x,y,X,Y),c)
        def rim(inset,c):d.rectangle((inset,inset,31-inset,31-inset),outline=c)
        def rivet(x,y,r):
            rect(x-r,y-r+1,x+r,y+r,dark)
            rect(x-r+1,y-r,x+r-1,y+r-1,'#a1bac3')
            rect(x-r+1,y-r+1,x+r-1,y-r+2,white)
            rect(x-r+2,y,x+r-2,y+1,'#506682')
        if k in ('pole','post','socket','grip','piston','cuff'):
            rect(0,0,4,31,lo)
            rect(21,0,25,31,hi)
            rect(29,0,31,31,lo)
            if k in ('socket','cuff','piston'):
                rect(0,0,31,3,hi)
                rect(0,27,31,31,lo)
                if k=='cuff':rivet(14,15,5)
                else:rect(0,8,31,11,dark)
            if k=='grip':
                for y in range(0,32,5):rect(0,y,31,y+1,lo)
        elif k=='links':
            for y in range(0,32,8):
                rect(0,y,31,y+7,lo)
                if y%16==0:
                    rect(5,y+1,27,y+6,'#a7c3d1')
                    rect(11,y+2,21,y+5,dark)
                    rect(4,y+1,9,y+5,white)
                else:
                    rect(8,y,24,y+7,'#6f8591')
                    rect(8,y+1,15,y+6,'#d4e5e8')
        elif k in ('pin','screw','pivot','shoe','hinge'):
            rim(0,lo);rim(2,hi)
            if k=='shoe':
                for x in (4,27):
                    for y in (4,27):rivet(x,y,3)
            elif k=='hinge':
                rect(6,5,25,26,lo)
                rect(8,7,22,25,'#b4c1c1')
                rect(11,10,19,21,dark)
            else:
                if k=='pivot':
                    rect(5,5,26,26,teal)
                    rect(7,7,24,24,gold)
                rivet(15,15,6 if k=='pivot' else 8)
        elif k in ('tread','rubber','deck','vents','rim'):
            rim(0,lo);rim(2,hi)
            for x in range(5,29,5):rect(x,5,x+1,26,lo)
            if k in ('tread','rim'):
                rect(12,4,19,27,base)
                rect(14,8,17,23,gold)
        elif k in ('stripe','edge','lip','reflect','keys','saddle'):
            rect(0,0,31,4,hi);rect(0,26,31,31,lo)
            if k=='reflect':
                for x in (3,15,27):rect(x,9,x+2,22,cream)
            if k=='edge':
                for x in (2,27):rect(x,9,x+2,21,'#b7c8c0')
            if k=='keys':
                for x,c in [(4,red),(14,gold),(24,teal)]:rect(x,5,x+3,26,c)
            if k=='saddle':rect(9,0,23,12,gold)
        elif k in ('board','glide','gloss','cushion'):
            rect(0,0,31,2,hi);rect(0,29,31,31,lo)
            if k in ('glide','gloss'):
                rect(0,4,31,5,hi);rect(0,22,31,23,hi)
                rect(4,8 if k=='glide' else 16,18,9 if k=='glide' else 17,'#ffe389')
            else:
                for x in range(3,30,4):
                    rect(x,5,x+1,6,cream);rect(x,25,x+1,26,cream)
        elif k in ('sun','badge','number','arrow','strong','rotor'):
            rim(1,hi)
            if k in ('badge','sun','rotor'):
                for x in range(32):
                    for y in range(32):
                        a,b=sorted((abs(x-15.5),abs(y-15.5)))
                        if b<14 and (a<=1 or b-a<=1):d.point((x,y),cream)
                        if b<7 and a+b<11:d.point((x,y),gold)
                rect(12,13,13,16,dark);rect(18,13,19,16,dark)
                rect(14,18,17,19,red)
                if k=='rotor':
                    for x in (2,26):rect(x,4,x+3,27,red)
            elif k=='number':
                for x in (6,20):
                    rect(x,10,x+6,21,cream)
                rect(8,12,10,19,base);rect(19,11,20,12,base)
                rect(20,10,23,21,gold);rect(18,12,25,19,base);rect(20,10,23,21,gold)
            elif k=='arrow':
                for y in (7,16):
                    for x in range(-9,10):rect(x+15,y+abs(x)//2,x+16,y+3+abs(x)//2,cream if y==7 else gold)
            else:
                rect(4,14,27,17,cream)
                for x in (7,21):rect(x,8,x+3,23,gold)
        elif k=='pail':
            rect(3,4,6,25,hi);rect(0,26,31,31,lo)
            for x in range(32):
                y=7+min(x,31-x)
                rect(x,y,x,y+2,cream)
        elif k=='bucket':
            for i,c in enumerate((lo,hi,red,'#ad3527','#872e28')):rect(i*2,i*2,31-i*2,31-i*2,c)
        elif k=='castle':
            rect(0,0,31,4,hi)
            for x in (6,19):rect(x,0,x+5,7,lo)
            rect(13,13,18,23,'#93603d')
        elif k=='door':
            rect(11,12,20,31,'#73422a');rect(13,8,18,11,'#976139')
            rect(10,4,21,6,hi)
        elif k=='eye':
            for x in (6,18):
                rect(x,7,x+7,22,white);rect(x+1,12,x+5,22,dark)
        elif k=='profile':
            # The pair of eyes is on the front. A gold bridle runs along both cheeks.
            rect(0,20,31,29,'#992e29')
            rect(0,20,31,26,gold)
            rect(13,0,18,19,gold)
            rect(10,13,21,29,'#bd5825')
            rect(11,14,20,26,cream)
            rect(13,17,18,23,gold)
        elif k=='snout':
            for x in (5,20):rect(x,10,x+5,21,'#984d36')
            rect(11,25,20,26,'#984d36')
        elif k=='counter':
            rect(3,3,28,21,'#092a35')
            for i,h in enumerate((3,7,11,15,9,14)):rect(5+i*4,19-h,6+i*4,19,'#91eac5' if h<13 else gold)
            rect(7,23,24,24,cream)
        if k=='post':
            rect(0,23,31,26,gold)
            rect(0,27,31,29,dark)
        if k=='screw':
            rect(11,14,19,16,dark)
            rect(14,11,16,19,dark)
        if k=='cushion':
            for i in range(3):rect(6,10+5*i,25,11+5*i,lo)
        save(k,im)


def generate():
    paint()
    for key,fn in SINGLE.items():
        parts=fn().check()
        g.write_model(key,parts,parts[0].tex)
    for key,fn in TALL.items():
        parts=fn().check()
        lower=g.clip(parts,1,0,16,0,continuous_y=True)
        upper=g.clip(parts,1,16,32,16,continuous_y=True)
        g.write_model(key+'_lower',lower,lower[0].tex)
        g.write_model(key+'_upper',upper,upper[0].tex)
        g.write_model(key+'_item',lower+[v.shifted(dy=16) for v in upper],lower[0].tex,'cutout',g.DISPLAY_TALL)
    parts=slide().check()
    foot=g.clip(parts,0,0,16,0,continuous_x=True)
    head=g.clip(parts,0,16,32,16,continuous_x=True)
    foot.extend(chute(False))
    head.extend(chute(True))
    g.write_model('play_slide_foot',foot,P+'amber')
    g.write_model('play_slide_head',head,P+'amber')
    g.write_model('play_slide_item',[v.shifted(dx=-8) for v in foot]+[v.shifted(dx=8) for v in head],
                  P+'amber','cutout',g.DISPLAY_WIDE)
    full=[]
    for i in range(9):
        pieces=swing(i).check()
        g.write_model('park_swing_'+str(i),pieces,P+'sea')
        column=0 if i<3 else -1 if i<6 else 1
        full.extend(v.shifted(dx=16*column,dy=16*(i%3-1)) for v in pieces)
    display={key:{**spec,'scale':[.25]*3} for key,spec in g.DISPLAY_WIDE.items()}
    g.write_model('park_swing_item',full,P+'sea','cutout',display)
    return 25


if __name__=='__main__':
    generate()
