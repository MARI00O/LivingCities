"""Green City park pieces. All measurements are in sixteenths of a block."""
from random import Random

from PIL import Image, ImageDraw

import generate_furniture as g
from riverside import cull_internal

P = 'gs_'
SIDES = ('north','south','east','west')


class Model:
    def __init__(self):
        self.parts=[]

    def add(self,x,y,z,X,Y,Z,mat,wall=None,top=None,glow=False):
        faces={d:P+wall for d in SIDES} if wall else {}
        if top:faces['up']=P+top
        self.parts.append(g.Box((x,y,z),(X,Y,Z),P+mat,faces=faces,fit=faces.keys(),
                                glow=(*SIDES,'up') if glow else ()))

    def square(self,y,h,r,mat,*args):
        self.add(8-r,y,8-r,8+r,y+h,8+r,mat,*args)

    def cut(self,y,h,r,corner,mat,*args):
        self.add(8-r+corner,y,8-r,8+r-corner,y+h,8+r,mat,*args)
        for x in (8-r,8+r-corner):
            self.add(x,y,8-r+corner,x+corner,y+h,8+r-corner,mat,*args)
            # Do not compress the carved grooves into a narrow corner face.
            if args and args[0]=='flute':
                for face in ('north','south'):
                    self.parts[-1].faces.pop(face)
                    self.parts[-1].fit.discard(face)

    def check(self,height):
        for i,b in enumerate(self.parts):
            assert all(0<=a<c<=m for a,c,m in zip(b.f,b.t,(16,height,16))), (b.tex,b.f,b.t)
            for q in self.parts[:i]:
                assert not all(max(a,c)<min(d,e) for a,c,d,e in zip(b.f,q.f,b.t,q.t)), (b.tex,b.f,b.t,q.tex,q.f,q.t)
        return cull_internal(self.parts)


def pool_border():
    m=Model()
    m.square(0,16,8,'limestone','inlay','rosette')
    return m


def basin(m,y,r,on):
    c=2 if r>6 else 1.25
    m.cut(y,1,r-.875,c-.5,'sand')
    m.cut(y+1,.5,r-.375,c-.25,'gold')
    m.cut(y+1.5,1,r,c,'limestone','flute')
    m.cut(y+2.5,.5,r,c,'mint')
    # Recessed water and a continuous stepped lip.
    m.cut(y+3,.5,r-.625,c-.625,'water' if on else 'pool',None,None,on)
    for z in (8-r,8+r-.625):
        m.add(8-r+c,y+3,z,8+r-c,y+3.875,z+.625,'limestone')
    for x in (8-r,8+r-.625):
        m.add(x,y+3,8-r+c,x+.625,y+3.875,8+r-c,'limestone')
    for x in (8-r+c-.625,8+r-c):
        for z in (8-r+.625,8+r-c):
            m.add(x,y+3,z,x+.625,y+3.875,z+c-.625,'limestone')
    for x in (8-r,8+r-c+.625):
        for z in (8-r+c-.625,8+r-c):
            m.add(x,y+3,z,x+c-.625,y+3.875,z+.625,'limestone')


def fountain(on=False):
    m=Model()
    m.cut(0,1.125,5.75,1.5,'sand')
    m.cut(1.125,.625,5,1.5,'gold')
    m.square(1.75,2.25,3.75,'deep','badge_on' if on else 'badge')
    m.cut(4,1,5,1.25,'limestone')
    basin(m,5,8,on)
    m.square(8.5,1,2.75,'gold')
    m.square(9.5,1,2.25,'mint')
    m.square(10.5,6.5,1.75,'deep','copper')
    m.square(17,.625,2.125,'gold')
    m.square(17.625,.875,2.625,'mint')
    basin(m,18.5,4.875,on)
    m.square(22,.875,1.65,'gold')
    m.square(22.875,1.125,1.125,'deep')
    m.square(24,.5,1.375,'gold')
    if on:
        m.square(24.5,4.75,.625,'stream','jet',None,True)
        m.square(29.25,1.125,1.25,'water',None,None,True)
        m.square(30.375,.75,.75,'foam',None,None,True)
        # Spouts and four vertical curtains. Water stops at the lower surface.
        for axis in (0,1):
            for sign in (-1,1):
                def spray(r,R,a,y,Y,key):
                    x,X=sorted((8+r*sign,8+R*sign))
                    f,t=(x,8-a),(X,8+a)
                    if axis:f,t=f[::-1],t[::-1]
                    m.add(f[0],y,f[1],t[0],Y,t[1],key,'jet' if key=='stream' else None,None,True)
                spray(3.75,5.85,.875,22.375,22.875,'stream')
                spray(5.1,5.85,.875,9.25,22.375,'stream')
                spray(4.5,6.5,1.375,8.5,9.25,'foam')
                spray(1.125,1.75,.375,28,28.75,'foam')
                spray(1.75,2.25,.25,26.625,27.25,'water')
    return m


def pot(m,warm=False):
    m.square(0,.625,4.75,'deep')
    m.square(.625,1,5.125,'clay' if warm else 'mint')
    m.square(1.625,5.125,5.625,'clay' if warm else 'deep','terracotta' if warm else 'glaze','soil')
    m.square(6.75,.5,6.125,'gold')
    m.square(7.25,1,6.25,'rose_clay' if warm else 'mint',None,'compost')


def blossom():
    m=Model()
    pot(m,True)
    m.square(8.25,6,1.25,'bark')
    m.add(5.25,8.25,7.625,6.75,9.25,8.75,'bark')
    m.add(8,8.25,5.75,9,9,6.75,'bark')
    for x,z in [(4.25,5),(5.5,4.25),(11.25,8.75),(6.75,11.75)]:
        m.add(x,8.25,z,x+.875,8.375,z+.75,'petals')
    m.add(6.125,14.25,7,8.5,19,9.25,'bark')
    for x,y,z,X,Y,Z in [(4,15,7.25,6.125,16.75,8.75),(3.25,16.75,7,5.25,18.5,9),
                        (8.5,16.5,7.375,12,18,8.875),(10.75,18,7.125,12.5,20,9.125)]:
        m.add(x,y,z,X,Y,Z,'bark')
    m.add(0,18.5,4,5.75,22.5,12,'petals')
    m.add(1.5,22.5,3.75,5.75,25,11,'bloom')
    m.add(5.75,19,4,9.25,25,12.5,'rose')
    m.add(9.25,20,3.75,16,25,12.5,'bloom')
    m.add(4.5,20.875,.875,11,25,3.75,'petals')
    m.add(6,21.5,12.5,13,25,15.25,'petals')
    m.add(3.5,25,3.75,13.75,28.5,12.5,'bloom')
    m.add(5.5,28.5,5.5,10.75,30,10.5,'petals')
    m.add(1.625,17.625,5.125,3.5,18.5,7,'rose')
    m.add(12.5,18.875,5,15,20,7,'petals')
    return m


def cypress():
    m=Model()
    pot(m)
    m.square(8.25,3.75,1.125,'bark')
    for y,h,r,mat in [(12,1.25,3.5,'fir'),(13.25,3,5.25,'spruce'),(16.25,2.5,4.5,'pine'),
                      (18.75,1.25,3.5,'fir'),(20,2.25,4.125,'spruce'),(22.25,2.5,3.375,'pine'),
                      (24.75,1,2.625,'fir'),(25.75,2.125,2.875,'spruce'),(27.875,2,2,'pine'),
                      (29.875,1.875,1,'pine')]:
        if r>3.75:m.cut(y,h,r,1.375,mat)
        else:m.square(y,h,r,mat)
    return m


def hedge():
    m=Model()
    m.add(0,0,3,16,2.25,13,'bark')
    m.add(0,2.25,1.75,16,9,14.25,'box')
    m.add(0,9,2.5,16,11,13.5,'hedge')
    m.add(0,11,3.5,16,11.75,12.5,'leaf')
    return m


def hydrangea():
    m=Model()
    m.square(0,2,4.25,'bark')
    m.cut(2,5,7.5,2,'shade')
    m.square(7,2,5.375,'leaf')
    for x,y,z,r,h,k in [(3.5,9,5.5,2.375,3.5,'blue'),(9.25,9,3.75,2.5,3,'ice'),
                        (12.125,9,9.25,2.5,4,'blue'),(5.25,9,11.625,2.75,3.5,'ice'),
                        (7.625,9,7.625,1.25,5.5,'lilac')]:
        m.add(x-r+.625,y,z-r,x+r-.625,y+h,z+r,k)
        for dx in (-r,r-.625):
            m.add(x+dx,y+.25,z-r+.75,x+dx+.625,y+h-.5,z+r-.75,k)
        m.add(x-r+.625,y+h,z-r+.625,x+r-.625,y+h+.875,z+r-.625,k)
    return m


def bed(sage=False):
    m=Model()
    m.add(.75,0,2.875,15.25,.75,13.125,'deep')
    m.add(.25,.75,2.5,15.75,4.75,13.5,'mint' if sage else 'clay','slats' if sage else 'brick')
    m.add(0,4.75,2,16,5.625,14,'gold' if sage else 'sand',top='soil')
    m.add(1.125,5.625,3.125,14.875,7.5,12.875,'silver' if sage else 'leaf')
    if sage:
        for i,(x,z,h) in enumerate([(2.5,6,13),(4.5,9,15.75),(7.5,10.5,13.375),(10.25,8.5,15),
                                   (13,6,13.75),(9,5.5,12),(5.5,5,11.25),(13.75,10,12.25)]):
            m.add(x-.375,7.5,z-.375,x+.375,h-3,z+.375,'stem')
            m.add(x-.875,h-3,z-.875,x+.875,h,z+.875,'lilac' if i%2 else 'violet')
    else:
        for i,(x,z,h) in enumerate([(3,5.75,9.375),(7.875,5.5,10.5),(13,6,9.125),(5,10.25,10),(11,10.5,10.875)]):
            m.add(x-.5,7.5,z-.5,x+.5,h,z+.5,'stem')
            color='marigold' if i%2 else 'sun'
            petals='corolla' if i%2 else 'daisy'
            m.add(x-1.25,h,z-2,x+1.25,h+1.5,z+2,color,top=petals)
            for dx in (-2,1.25):
                m.add(x+dx,h+.25,z-1.125,x+dx+.75,h+1.625,z+1.125,color,top=petals)
            m.add(x-.75,h+1.5,z-.75,x+.75,h+2,z+.75,'gold' if i%2 else 'rust')
    return m


def agave():
    m=Model()
    m.square(0,1,4,'sand')
    m.square(1,1.125,4.625,'rose_clay')
    m.square(2.125,4,5.625,'limestone','motif')
    m.square(6.125,.625,4.875,'mint')
    m.square(6.75,.875,5.5,'clay',None,'compost')
    m.square(7.625,3.5,2.875,'jade')
    m.square(11.125,2.875,1.875,'aloe')
    m.square(14,1.5,.875,'frost')
    for k in range(4):
        for a,b,w,y,t,c in [(2.875,5.25,2,8,10.625,'jade'),(5.25,7.125,1.25,10,11.625,'aloe'),
                             (3,4.625,1.5,10.625,13.125,'aloe'),(3.375,4.25,.75,13.125,14,'frost')]:
            x,z,X,Z=a,-w,b,w
            for turn in range(k):x,z,X,Z=-Z,x,-z,X
            m.add(x+8,y,z+8,X+8,t,Z+8,c)
    return m


SINGLE={'pool_border':pool_border,'box_hedge':hedge,'hydrangea':hydrangea,'sun_border':bed,
        'sage_trough':lambda:bed(True),'agave_urn':agave}
TALL={'pearl_fountain':fountain,'blossom_tree':blossom,'garden_cypress':cypress}



def save(key,im):
    g.DEFAULT_TEX[P+key]=g.NS+P+key
    im.save(g.TEX_DIR/(P+key+'.png'))


def colors(s):
    return ['#'+v for v in s.split()]


def leaf_tile(key,ramp,rng):
    # Draw overlapping, stepped sprays on a torus, including across block seams.
    c=colors(ramp)
    im=Image.new('RGB',(32,32),c[0])
    def marks(x,y,w,h,t):
        for i in range(w):
            for j in range(h):im.putpixel(((x+i)%32,(y+j)%32),tuple(bytes.fromhex(c[t][1:])))
    floral=key in ('lilac','blue','ice','violet','bloom','petals','rose')
    fir=key in ('pine','spruce','fir')
    for v in range(0,32,4):
        for u in range(0,32,5):
            x=u+rng.randrange(3)+v//4*2
            y=v+rng.randrange(3)
            t=rng.choice((1,1,2))
            if fir:
                marks(x,y,3,4,t)
                marks(x+2,y+2,2,3,t)
                marks(x+1,y,1,3,t+1)
                marks(x-1,y+1,1,2,t+1)
                marks(x+2,y+3,1,2,0)
            else:
                marks(x,y,4,3,t)
                marks(x+1,y-1,2,5,t)
                marks(x-1,y+2,2,2,t+1)
                marks(x+2,y-1,2,2,t+1)
                if rng.randrange(3)==0:marks(x+3,y-1,2,1,4)
    if floral:
        for i in range(18 if key in ('bloom','rose') else 29):
            x,y=rng.randrange(32),rng.randrange(32)
            marks(x,y,3,3,2)
            for a,b in [(0,1),(1,0),(2,1),(1,2)]:
                marks(x+a,y+b,1,1,4 if b<2 else 3)
            marks(x+1,y+1,1,1,5)
    save(key,im)


def paint():
    rng=Random(311)
    for k,ramp in {
        'pine':'144d47 226754 388665 61a772 91c379',
        'spruce':'144234 19564c 246f5a 438c6c 79b879',
        'fir':'0c362f 16483d 205d4b 2f775d 56a16e',
        'hedge':'264e2e 3d702f 578a32 82ac44 afcb59',
        'box':'173e2e 2d582d 3e742e 669845 8eba4c',
        'leaf':'345931 508238 729f41 95bd56 c9db67',
        'shade':'1e4631 286047 437947 6e9a43 a0b953',
        'silver':'214f3a 406e55 5c9062 8cab6b b4c785',
        'petals':'993e55 cd5d70 ec838d ffa499 ffe1c0 fbb057',
        'rose':'6c364d a3455c d45c71 ed8782 ffc59b ffe8b7',
        'bloom':'a93e57 d8697c f993a0 ffb6ab ffe4c8 e8835f',
        'ice':'46427c 5e68b0 799de2 a1c5ff d9e8fc fff5b2',
        'blue':'393671 50519b 6d7dc5 8ea7ef bcd2ff ebd1a7',
        'lilac':'502e71 76469e 995cc5 b292e2 e6c6ff ffecbf',
        'violet':'42346e 59428a 835fbc a28dda d0cffb f8dbee'
    }.items():leaf_tile(k,ramp,rng)
    for k,ramp in {
        'bark':'482c2b 684034 84533e a27650',
        'limestone':'beac92 e2d4b6 f1e4c9 fff5de',
        'sand':'957956 b89f78 cfba97 e3cead',
        'gold':'95612f cb8635 e7a748 ffd47a',
        'deep':'103335 144849 206063 408082',
        'mint':'296363 32847c 4eaa90 88cdb1',
        'clay':'863829 b24e30 d7683a f18c50',
        'rose_clay':'a4482e ce5f39 e47c4c ffa466',
        'stem':'2b462e 47743b 709445 9cb255',
        'jade':'164743 20685a 3a8967 71ab78',
        'aloe':'21695b 328975 54aa84 8ed69c',
        'frost':'31876f 5ab282 80d095 b7e694',
        'rust':'73331e 91411d b45f24 c57834',
        'marigold':'d94f26 f47a27 ff9f28 ffd746',
        'sun':'d09023 eeb532 fbd53b fff39d',
        'water':'268eb6 41c3dc 78e6ee b6fcfa',
        'pool':'165472 206f86 328d9b 4da9bb',
        'stream':'278aba 48c4e7 88dff4 d4fcff',
        'foam':'5eb6e2 88d8f6 b3eefb e6ffff',
        'soil':'3c2b25 563e2c 704932 956043'
    }.items():
        c=colors(ramp)
        im=Image.new('RGB',(32,32),c[1])
        d=ImageDraw.Draw(im)
        for i in range(53):
            x,y=rng.randrange(32),rng.randrange(32)
            t=rng.choice((0,2,2,3))
            if k in ('bark','jade','aloe','frost','stem'):
                d.rectangle((x,y,x+rng.randrange(2),y+rng.randrange(2,10)),c[t])
            elif k in ('water','pool','foam','stream'):
                d.line((x,y,x+3,y),c[t])
                d.line((x+3,y-1,x+5,y-1),c[t])
            elif k=='soil' or i<21:
                d.rectangle((x,y,x+rng.randrange(3),y+int(k=='soil' and i%2==0)),c[t])
        if k=='soil':
            save(k,im.copy())
            for z in range(4):
                d.rectangle((z,z,31-z,31-z),outline=['#ffe2af','#b57648','#71452c','#332824'][z])
            k='compost'
        save(k,im)
    cream='#ffedc3'
    gold='#efa846'
    sea='#146164'
    light='#73c2a4'
    for k,a,b in [('glaze',sea,light),('terracotta','#b65333','#ed8552'),('slats','#194748','#34827c'),
                  ('brick','#a4482d','#de7546'),('motif','#dac6a0','#f0e2be'),('flute','#ccb591','#f1e4c5'),
                  ('badge',sea,'#297b71'),('badge_on',sea,'#ffb948'),('copper','#135453','#38917e'),
                  ('jet','#459bc3','#88e1ee'),('inlay','#bbac92','#e9dcbf')]:
        im=Image.new('RGB',(32,32),a)
        d=ImageDraw.Draw(im)
        for x in range(1,32,4):d.rectangle((x,2,x+2,29),b)
        d.rectangle((0,28,31,31),a)
        d.line((0,29,31,29),b)
        if k=='jet':
            for i in range(15):
                x,y=rng.randrange(31),rng.randrange(32)
                d.rectangle((x,y,x+2,y+rng.randint(2,9)),rng.choice(['#66d6e8','#cbffff','#399acc']))
        elif k in ('badge','badge_on'):
            d.rectangle((4,4,27,27),sea)
            for x in (4,13,22):
                d.rectangle((x,5,x+5,26),gold)
                d.rectangle((x+1,8,x+4,23),cream if k.endswith('on') else '#153434')
        elif k in ('terracotta','glaze','motif','inlay'):
            if k=='inlay':
                d.rectangle((0,0,31,31),b)
                d.rectangle((0,25,31,30),a)
                d.rectangle((0,30,31,31),sea)
                d.line((1,0,1,31),a)
            y=8 if k=='inlay' else 15
            d.rectangle((0,y-6,31,y+6),sea if k!='terracotta' else '#8d3e2d')
            for j in (-6,6):d.line((0,y+j,31,y+j),gold)
            for x in range(0,33,8):
                for i in range(-3,4):
                    h=3-abs(i)
                    d.line((x+i,y-h,x+i,y+h),light if x%16 else cream)
                d.rectangle((x-1,y-1,x+1,y+1),gold if x%16==0 else sea)
        elif k=='brick':
            d.rectangle((1,0,30,30),b)
            for x,y in [(0,0),(16,0),(8,16),(24,16)]:
                d.rectangle((x,y,x+1,y+15),a)
                d.line((x+2,y+2,x+14,y+2),'#f69a59')
            d.rectangle((0,15,31,16),a)
        save(k,im)
    for k,base,pale in [('corolla','#f87924','#ffc850'),('daisy','#f7bd33','#fff39b')]:
        im=Image.new('RGB',(16,16),base)
        d=ImageDraw.Draw(im)
        for i in range(2,14,4):
            for a in range(2):
                j=2+10*a
                d.rectangle((i,j-1,i+2,j+2),pale)
                d.rectangle((j-1,i,j+2,i+2),pale)
        d.rectangle((5,5,10,10),'#c37120')
        save(k,im)
    im=Image.new('RGB',(32,32),'#d0b38b')
    d=ImageDraw.Draw(im)
    for j,c in enumerate(('#947857',cream,'#e4d3ae',gold,sea,'#205961')):
        d.rectangle((j,j,31-j,31-j),outline=c)
    d.rectangle((6,6,25,25),sea)
    for x in range(6,26):
        for y in range(6,26):
            a,b=sorted((abs(x-15.5),abs(y-15.5)))
            if b<=8.5 and (a<=1.5 or b-a<=1):
                d.point((x,y),light if a<=1.5 else '#479587')
            if a+b<=6:d.point((x,y),cream)
            if a+b<=3:d.point((x,y),gold)
    save('rosette',im)


def generate():
    paint()
    for key,fn in SINGLE.items():
        parts=fn().check(16)
        g.write_model(key,parts,parts[0].tex)
    for key,fn in TALL.items():
        for on in ([False,True] if key=='pearl_fountain' else [False]):
            parts=(fn(True) if on else fn()).check(32)
            suffix='_on' if on else ''
            lower=g.clip(parts,1,0,16,0,continuous_y=True)
            upper=g.clip(parts,1,16,32,16,continuous_y=True)
            g.write_model(key+'_lower'+suffix,lower,lower[0].tex)
            g.write_model(key+'_upper'+suffix,upper,upper[0].tex)
            if not on:
                g.write_model(key+'_item',lower+[v.shifted(dy=16) for v in upper],lower[0].tex,'cutout',g.DISPLAY_TALL)
    return 17


if __name__=='__main__':
    generate()
