"""LC Bank • original Riverside branch. Coordinates are sixteenths of a block, front is north."""
from math import cos, sin, tau
from PIL import Image, ImageDraw
import generate_furniture as g
import riverside_materials as mats
from riverside import C, fill, rim, line, text, cull_internal

PAINT = dict(jade='216457', deep='183f40', green='2f8370', ivory='e9e3ca',
             stone='c3c4b8', bronze='99673c', gold='d7a657', light='ffe49b',
             ink='182832', slate='50616a', silver='a9bbb7', rust='c85439',
             white='fff4d8', frost='91d4ce', pine='13756a', glow='f7ce6a')
PREFIX = 'bn_'


class Piece:
    def __init__(self):
        self.parts = []

    def b(self,x,y,z,X,Y,Z,k,front=None,side=None,top=None,back=None,glow=()):
        faces = dict(north=front,east=side,west=side,up=top,south=back)
        use = {f:PREFIX+v for f,v in faces.items() if v}
        self.parts.append(g.Box((x,y,z),(X,Y,Z),PREFIX+k,faces=use,fit=use.keys(),glow=glow))

    def ready(self,key,width=16):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=n for a,b,n in zip(p.f,p.t,(width,16,16))), (key,p.f,p.t)
            for q in self.parts[:i]:
                if all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)):
                    raise ValueError((key,p.f,p.t,q.f,q.t))
        return cull_internal(self.parts)


def atm(upper):
    m=Piece()
    b=m.b
    if not upper:
        b(0,0,0,16,1,16,'rubber')
        b(.25,1,1,15.75,2,16,'deep','vents')
        b(.25,2,4,15.75,16,16,'jade',side='outer',back='back')
        for x in (.25,14.25):
            b(x,2,1,x+1.5,16,4,'jade')
            b(x+.375,2, .875,x+1.125,16,1,'green')
        b(1.75,2,1.75,14.25,10,4,'deep','door')
        b(1.75,10,1.5,14.25,10.5,4,'gold')
        b(1.75,10.5,1.75,14.25,13,4,'slate','dispenser')
        b(4,10.625,1,12,11,1.75,'steel')
        b(1.75,13,1,14.25,14.25,4,'stone','lip',top='steel')
        b(1.75,14.25,3.75,14.25,16,4,'resin')
        b(5,14.25,1.125,11,14.625,3.75,'slate',top='pad')
        for x in (4.625,11):
            b(x,14.25,1,x+.375,15.375,3.75,'silver')
        b(2.375,14.25,1.625,4.125,14.5,3.375,'ink',top='waves')
    else:
        b(.25,0,4,15.75,11,16,'jade',side='outer_top',back='back')
        for x in (.25,14.25):
            b(x,0,1,x+1.5,11,4,'jade')
            b(x+.375,0,.875,x+1.125,11,1,'green')
        b(1.75,0,3.25,14.25,11,4,'slate')
        b(1.75,2.25,2.875,14.25,10.25,3.25,'resin','bezel')
        b(3.125,2.875,2.75,12.875,9.625,2.875,'ink','screen',glow=('north',))
        for x in (2,13.125):
            for y in (3.5,5.25,7,8.75):
                b(x,y,2.5,x+.875,y+.5,2.875,'rust' if x==2 and y==3.5 else 'silver')
        b(2, .375,2.625,6.25,1.875,3.25,'frost','card',glow=('north',))
        b(9,.5,2.75,13.125,1.75,3.25,'resin','receipt')
        b(9.875,.25,2.625,12.25,1.125,2.75,'ivory','paper')
        b(.25,11,0,15.75,11.375,16,'gold')
        b(0,11.375,0,16,15.625,16,'deep','atm',side='band',back='band',glow=('north',))
        b(0,15.625,0,16,16,16,'jade')
        b(6.875,10.375,2.75,9.125,10.875,3.25,'ink','lens')
    return m


def safe():
    m=Piece()
    b=m.b
    b(1.5,0,2,14.5,.875,15.5,'rubber')
    b(1,.875,2,15,15,16,'slate',side='safe_side',back='safe_side')
    b(1,.875,1.625,15,15,2,'deep','safe_frame')
    b(1.875,1.75,1,14.125,14.125,1.625,'jade','safe_door')
    for y in (3,10):
        b(1.25,y,.625,2.5,y+2.75,1,'steel')
        b(1.25,y,1,1.875,y+2.75,1.625,'slate')
    b(4,6,.625,8,10,1,'bronze','dial')
    b(5.25,7.25,.25,6.75,8.75,.625,'gold')
    b(10.375,7.25,.375,11.875,8.75,1,'gold')
    b(9.25,7.625,0,13,8.375,.375,'steel')
    b(10.75,6.125,0,11.5,7.625,.375,'silver')
    return m


def counter():
    m=Piece()
    b=m.b
    b(.25,0,1.5,15.75,1.25,14.5,'deep')
    b(0,1.25,1,16,13.5,15,'jade','fluted',side='ash',back='drawer')
    b(0,1.25,.75,16,1.625,1,'bronze')
    b(0,12.875,.75,16,13.5,1,'gold')
    b(0,13.5,.5,16,14.375,15.5,'ash')
    b(0,14.375,0,16,16,16,'ivory',top='stone_top')
    for x in (.5,15):
        b(x,1.625,.875,x+.5,12.875,1,'green')
    b(6,5.5,.5,10,9.5,1,'bronze','crest')
    return m


def lamp(on):
    m=Piece()
    b=m.b
    b(4,0,5,12,.5,11,'resin')
    b(4.5,.5,5.5,11.5,1,10.5,'bronze')
    b(5,1,6,11,1.25,10,'gold')
    b(6.75,1.25,8,9.25,1.875,10,'bronze')
    b(7.5,1.875,8.5,8.5,4,9.5,'gold')
    b(7.5,4.75,8.5,8.5,6.375,9.5,'gold')
    b(7.25,4,8.25,8.75,4.75,9.75,'bronze')
    b(3,6.375,8.375,13,7.125,9.375,'bronze')
    for x in (3,12.25):
        b(x,6.375,6.5,x+.75,7.125,8.375,'gold')
    k='shade_on' if on else 'shade'
    b(2.5,6,4.125,13.5,6.375,8.375,'gold')
    b(2.5,7.125,4.125,13.5,8.375,8.375,'green',k,k)
    b(3.25,8.375,4.75,12.75,9,7.875,'pine',top=k)
    b(3.75,6.375,4.125,12.25,7.125,8.375,'green')
    for x in (2.5,12.25):
        b(x,6.375,4.125,x+1.25,7.125,6.5,'pine')
    b(3,5.75,4.375,13,6,8,'light' if on else 'ivory',glow=('north','down','east','west') if on else ())
    b(11.25,3.25,7.75,11.5,5.75,8,'gold')
    b(11.125,2.875,7.625,11.625,3.25,8.125,'bronze')
    return m


def counter_machine(on):
    m=Piece()
    b=m.b
    b(2.75,0,3.25,13.25,.625,12.75,'rubber')
    b(2.5,.625,3,13.5,1.5,13,'silver')
    b(2.5,1.5,6.125,13.5,6.25,13,'stone',side='unit_side',back='vents')
    b(2.5,1.5,3,3.75,4.875,6.125,'ivory')
    b(12.25,1.5,3,13.5,4.875,6.125,'ivory')
    b(3.75,1.5,3,12.25,1.75,6.125,'deep')
    b(3.75,3.375,4,12.25,4.875,6.125,'resin','roller')
    b(2.5,4.875,3.5,13.5,6.25,6.125,'jade','read_on' if on else 'read',top='buttons',glow=('north',) if on else ())
    b(4,6.25,7,12,6.625,11.875,'slate')
    b(4.125,6.625,7.25,11.875,7.375 if on else 8.25,11.125,'white','bundle',side='bundle',top='note')
    for x in (3.25,12):
        b(x,6.25,7.25,x+.75,8.75,11.25,'deep')
    if on:
        b(4.125,1.75,3,11.875,2.625,5.875,'ivory','bundle',top='note')
    return m


def window(on):
    m=Piece()
    b=m.b
    b(0,0,6,16,.5,10,'gold')
    for x in (0,15.25):
        b(x,.5,7,x+.75,14.25,8.5,'bronze')
    b(0,14.25,6,16,16,10,'jade','service',back='service')
    for x in (.75,13.125):
        b(x,.5,7.5,x+2.125,14.25,8,'deep','rail',back='rail')
    b(2.875,5.375,7.6875,13.125,12.75,7.8125,'silver','pane',back='pane')
    b(2.875,4.875,7.5,13.125,5.375,8.125,'gold')
    b(2.875,12.75,7.5,13.125,14.25,8,'deep','vents',back='vents')
    b(4,.5,4,12,.75,12,'steel',top='tray')
    b(.875,.5,3,3.625,1,5.75,'ink')
    b(1.125,1,3.25,3.375,1.5,5.5,'bronze')
    b(1.5,1.5,3.625,3,1.875 if on else 2.25,5.125,'gold')
    b(1.125,9.375,7,2.5,11.5,7.5,'glow' if on else 'silver','call_on' if on else 'call',glow=('north',) if on else ())
    b(1.125,9.375,8,2.5,11.5,8.5,'glow' if on else 'silver',back='call_on' if on else 'call',glow=('south',) if on else ())
    return m


def boxes():
    m=Piece()
    b=m.b
    b(0,0,2,16,16,16,'slate',side='safe_side',back='safe_side')
    b(0,0,1.5,16,16,2,'deep','cells')
    for col,x in enumerate((11,6,1)):
        for row,y in enumerate((11,6,1)):
            b(x,y,1,x+4,y+4,1.5,'silver','box')
            u,v=5*col,5*row
            m.parts[-1].uv['north']=[u,v,u+5,v+5]
            b(x+1.25,y+1.375,.625,x+2.75,y+2.125,1,'gold')
    return m


def sign():
    m=Piece()
    b=m.b
    b(0,3,15,32,13,16,'bronze')
    b(.25,3.25,14.5,31.75,12.75,15,'jade','sign',glow=('north',))
    b(22.5,4,14.125,30.5,12,14.5,'deep','crest')
    return m


# Stencil used on enamel signs and the backlit fascia. Original 5x7 cuts.
FONT={
    'A':(14,17,17,31,17,17,17), 'B':(30,17,17,30,17,17,30),
    'C':(15,16,16,16,16,16,15), 'K':(17,18,20,24,20,18,17),
    'L':(16,16,16,16,16,16,31), 'M':(17,27,21,21,17,17,17),
    'N':(17,25,25,21,19,19,17), 'T':(31,4,4,4,4,4,4),
}


def legend(d,x,y,word,col):
    for ch in word:
        if ch in FONT:
            for j,row in enumerate(FONT[ch]):
                for i in range(5):
                    if row & (16>>i):
                        d.point((x+i,y+j),C(col))
        x+=4 if ch==' ' else 6


def arch(d,x,y,k):
    # A humped bridge over two ripples in the river.
    for i,w in enumerate((1,3,5,7)):
        fill(d,x+7-w,y+1+i,x+7+w,y+1+i,k)
    fill(d,x,y+5,x+14,y+5,k)
    for i in (0,6,12):
        fill(d,x+i,y+6,x+i+2,y+9,k)
    for a in (2,8):
        line(d,[(x+a,y+12),(x+a+2,y+11),(x+a+5,y+12)],k)
    fill(d,x+3,y+14,x+11,y+14,k)


def sheet(k,w=16,h=16):
    im=Image.new('RGB',(w,h),C(PAINT.get(k,k)))
    return im,ImageDraw.Draw(im)


def bolts(d,w,h):
    for x in (1,w-3):
        for y in (1,h-3):
            fill(d,x,y,x+1,y+1,'506465')
            fill(d,x,y,x,y,'fff4d8')


def add(k,im):
    g.DEFAULT_TEX[PREFIX+k]=g.NS+PREFIX+k
    im.save(g.TEX_DIR/(PREFIX+k+'.png'))


def paint():
    mats.register(g)
    for k,t in PAINT.items():
        im,d=sheet(t)
        col=C(t)
        for y,q in [(0,13),(1,5),(12,-4),(14,-9),(15,-15)]:
            fill(d,0,y,15,y,tuple(min(255,max(0,c+q)) for c in col))
        add(k,im)
    for k in ('steel','ash','resin','rubber'):
        g.DEFAULT_TEX[PREFIX+k]=g.NS+mats.NAMES[k]
    im,d=sheet('deep')
    rim(d,0,0,15,15,'e8c179','8a5a32')
    arch(d,0,0,'fdd47d')
    add('crest',im)
    im,d=sheet('jade',64,16)
    rim(d,0,0,63,15,'54a093','123c3c')
    for y in (2,13):fill(d,22,y,61,y,'c59253')
    legend(d,24,5,'LC BANK','123635')
    legend(d,24,4,'LC BANK','ffdf92')
    add('sign',im)
    im,d=sheet('deep',64,16)
    arch(d,3,0,'f7c96d')
    for x in (21,61):fill(d,x,3,x,12,'4a8070')
    legend(d,32,5,'ATM','102828')
    legend(d,32,4,'ATM','fff1c8')
    fill(d,24,7,28,8,'d89f57')
    fill(d,52,7,56,8,'d89f57')
    add('atm',im)
    im,d=sheet('deep',32,16)
    fill(d,0,12,31,12,'518271')
    legend(d,10,4,'LC','ddc17e')
    add('band',im)
    im,d=sheet('ink',32,32)
    rim(d,0,0,31,31,'415967','101f2a')
    fill(d,1,1,30,6,'217668')
    text(d,3,1,'LC',C('fff4cc'))
    for i in range(3):fill(d,22+3*i,4-i,23+3*i,5,'9bead4')
    fill(d,2,9,15,18,'c28641')
    fill(d,2,9,14,17,'edbe62')
    fill(d,2,11,14,12,'664526')
    fill(d,4,14,7,15,'fff2af')
    for y,u in ((9,28),(12,26),(15,29)):
        fill(d,18,y,u,y+1,'82b6bb')
    fill(d,2,21,29,28,'28515a')
    for x in (4,13,22):
        fill(d,x,23,x+5,26,'5ac7a5' if x==4 else '678e97')
        fill(d,x+1,24,x+4,24,'e0eed6')
    line(d,[(7,6),(0,14)],'32495b')
    add('screen',im)
    im,d=sheet('26383f',32,16)
    rim(d,0,0,31,15,'9caca4','19272a')
    rim(d,3,1,28,14,'132128','738681')
    add('bezel',im)
    im,d=sheet('slate',32,16)
    for i in range(4):
        for j in range(4):
            x,y=i*8,j*4
            fill(d,x,y,x+6,y+2,('cd664c','ecb04c','b6b7a3','53a78b')[j] if i==3 else 'c8caba')
            fill(d,x+2,y+1,x+4,y+1,'415054')
    add('pad',im)
    im,d=sheet('ink')
    for r in (3,6,9,12):
        d.arc((-r,7-r,r,7+r),312,408,fill=C('a3d8cd'),width=2)
    add('waves',im)
    for k,c in (('card','83f1ac'),('receipt','e6dfc2'),('dispenser','92bdaa')):
        im,d=sheet('deep',32,16)
        rim(d,0,0,31,15,'899d93','10202c')
        fill(d,2,4,29,11,'101e28')
        fill(d,4,10,27,11,c)
        if k=='card':fill(d,3,3,28,4,c)
        if k=='dispenser':
            for x in (4,24):fill(d,x,6,x+2,8,'b8dbbf')
        add(k,im)
    im,d=sheet('ivory')
    for y,x in ((3,11),(6,13),(9,9),(12,13)):fill(d,2,y,x,y,'7e8780')
    add('paper',im)
    im,d=sheet('ink')
    d.ellipse((4,1,11,14),fill=C('44646b'))
    fill(d,6,3,8,7,'abdfcf')
    add('lens',im)
    im,d=sheet('stone',32,16)
    fill(d,0,11,31,15,'869692')
    for x in (2,14,26):fill(d,x,5,x+3,6,'b0baac')
    add('lip',im)
    im,d=sheet('jade',32,32)
    rim(d,0,0,31,31,'488e7c','173f40')
    rim(d,3,3,28,28,'194944','508677')
    fill(d,4,4,27,27,'255754')
    for y in (19,22,25):
        fill(d,7,y,24,y,'153739')
        fill(d,7,y+1,24,y+1,'39796c')
    fill(d,6,6,14,12,'dfc795')
    text(d,7,7,'03',C('584737'))
    for x in (23,25):fill(d,x,7,x,9,'95ad96')
    add('door',im)
    for upper in (False,True):
        im,d=sheet('jade',32,32)
        fill(d,0,0,2,31,'194f4c')
        fill(d,29,0,31,31,'397c6e')
        for x in (5,25):fill(d,x,0,x,31,'1c524c')
        if upper:
            arch(d,8,8,'edca83')
        else:
            for y in (21,24,27):
                fill(d,9,y,21,y,'123438')
                fill(d,9,y+1,21,y+1,'387a6a')
        add('outer_top' if upper else 'outer',im)
    im,d=sheet('deep',32,32)
    bolts(d,32,32)
    rim(d,4,4,27,27,'193537','46706b')
    for y in range(7,18,3):fill(d,8,y,23,y,'102c30')
    fill(d,15,21,24,24,'c7c9b0')
    for x in (16,18,21,22):fill(d,x,22,x,23,'374544')
    add('back',im)
    im,d=sheet('slate',32,16)
    for x in range(1,32,3):
        fill(d,x,2,x+1,13,'1e3238')
    add('vents',im)
    for k,c in [('safe_side','slate'),('safe_frame','deep'),('safe_door','jade')]:
        im,d=sheet(c,32,32)
        rim(d,0,0,31,31,'93aaa1','192d36')
        rim(d,2,2,29,29,'2d4346','708887')
        if k=='safe_door':
            rim(d,3,3,28,28,'dfaf60','ba8943')
            fill(d,8,5,19,10,'143d3d')
            text(d,10,5,'LC',C('edcc8f'))
            for x in range(12,21,2):fill(d,x,26,x,27,'193b3c')
        elif k=='safe_side':
            for y in (6,9,12):
                fill(d,8,y,23,y,'2e424a')
                fill(d,8,y+1,23,y+1,'778986')
        bolts(d,32,32)
        add(k,im)
    im,d=sheet('deep',32,32)
    d.ellipse((0,0,31,31),fill=C('d4ac66'))
    d.ellipse((2,2,29,29),fill=C('23363e'))
    for i in range(24):
        t=tau*i/24
        r=9 if i%3==0 else 11
        line(d,[(16+int(cos(t)*r),16+int(sin(t)*r)),(16+int(cos(t)*13),16+int(sin(t)*13))],'f5e1b4')
    fill(d,15,2,16,6,'f58048')
    add('dial',im)
    im,d=sheet('jade',32,32)
    for x in range(1,32,4):
        fill(d,x,0,x,31,'163f40')
        fill(d,x+1,1,x+1,30,'418975')
    fill(d,0,29,31,30,'133d40')
    add('fluted',im)
    im,d=sheet('b87c49',32,32)
    for y in (1,11,21):
        rim(d,1,y,30,y+9,'deaf71','75472f')
        fill(d,11,y+3,20,y+5,'905633')
        fill(d,12,y+3,19,y+3,'ebc783')
    add('drawer',im)
    im,d=sheet('ivory',32,32)
    for x,y,w in [(1,4,12),(12,5,9),(20,6,6),(26,5,6),(0,19,5),(5,18,8),(13,17,4),(22,26,10)]:
        fill(d,x,y,x+w-1,y,'d3ceb8')
        fill(d,x,y+1,x+w-1,y+1,'f3ecd2')
    add('stone_top',im)
    im,d=sheet('stone')
    rim(d,0,0,15,15,'f6ecd2','7f928b')
    for y in (8,10,12):
        fill(d,3,y,12,y,'637575')
    add('unit_side',im)
    im,d=sheet('ink',32,16)
    for x in range(0,32,5):
        fill(d,x,2,x+2,13,'354852')
        fill(d,x,4,x+2,6,'5c7073')
    add('roller',im)
    im,d=sheet('ivory',32,16)
    for y in (2,6,10,14):fill(d,0,y,31,y,'67917b')
    fill(d,13,0,18,15,'efd087')
    add('bundle',im)
    im,d=sheet('frost',32,16)
    rim(d,1,1,30,14,'378271','226659')
    fill(d,3,4,7,10,'499881')
    fill(d,24,4,28,10,'499881')
    d.ellipse((11,2,20,13),fill=C('cce5be'),outline=C('32735b'))
    text(d,12,5,'LC',C('215348'))
    fill(d,9,0,11,15,'efd087')
    add('note',im.transpose(Image.Transpose.ROTATE_180))
    im,d=sheet('jade',32,16)
    for x in (2,8,14,20,26):
        fill(d,x,4,x+3,11,'b8c5a6' if x!=26 else 'd7a657')
    add('buttons',im)
    im,d=sheet('deep')
    rim(d,0,0,15,15,'e4c47d','92683b')
    for x in (4,7,10):fill(d,x,2,x+1,13,'507b75')
    add('rail',im)
    # Discrete reflections with a fully transparent centre, two faces in the normal cutout pass.
    pane=Image.new('RGBA',(32,32),(0,0,0,0))
    d=ImageDraw.Draw(pane)
    rim(d,0,0,31,31,'b9e2dd','658e91')
    for x,y,n in ((2,9,7),(3,12,8),(20,28,8),(25,27,4)):
        line(d,[(x,y),(x+n,y-n)],'e1f4ec')
        if x in (2,20):line(d,[(x+1,y),(x+n+1,y-n)],'9cc7c2')
    add('pane',pane)
    im,d=sheet('slate')
    rim(d,0,0,15,15,'cdd7c1','35444a')
    rim(d,1,2,14,13,'2f494a','8b9b8e')
    fill(d,2,3,13,12,'3e6864')
    add('tray',im)
    im,d=sheet('jade',64,16)
    for x in (4,43):fill(d,x,7,x+16,8,'d4b377')
    legend(d,27,5,'LC','f9df97')
    add('service',im)
    for on in (False,True):
        im,d=sheet('ink',64,16)
        fill(d,1,1,62,2,'47706e')
        for x in range(4,58,7):
            fill(d,x,6,x+3,10,'98f6c4' if on and x<48 else '3f5d5b')
        add('read_on' if on else 'read',im)
        im,d=sheet('green' if on else 'jade',32,16)
        fill(d,0,0,31,2,'64ac7a' if on else '498b78')
        fill(d,0,13,31,15,'95cc89' if on else '164b46')
        fill(d,3,3,6,9,'a4da93' if on else '65a891')
        fill(d,7,3,14,4,'a2d787' if on else '4a947b')
        fill(d,23,4,26,9,'6cba7a' if on else '368570')
        add('shade_on' if on else 'shade',im)
        im,d=sheet('glow' if on else 'deep')
        rim(d,0,0,15,15,'efc878','966733')
        if on:
            fill(d,6,3,9,8,'88452c')
            fill(d,6,10,9,12,'88452c')
        else:
            fill(d,4,7,11,8,'9ab8a3')
        add('call_on' if on else 'call',im)
    im,d=sheet('slate',32,32)
    for x in (0,10,20,30):
        fill(d,x,0,x+1,31,'254447')
        fill(d,0,x,31,x+1,'254447')
    add('cells',im)
    im,d=sheet('silver',64,64)
    for row in range(3):
        for col in range(3):
            x,y=col*20,row*20
            rim(d,x,y,x+19,y+19,'f8ebce','5b7376')
            fill(d,x+3,y+1,x+16,y+8,'7e9591')
            fill(d,x+4,y+2,x+15,y+7,'eee0b9')
            text(d,x+6,y+2,'0'+str(row*3+col+1),C('574632'))
            fill(d,x+9,y+14,x+10,y+16,'344448')
    add('box',im)


def generate():
    paint()
    lo=atm(False).ready('atm_lower')
    hi=atm(True).ready('atm_upper')
    # Remove only the two mating planes of the kiosk. Keep exposed ledges.
    for p in lo:
        if p.t[1]==16:
            p.skip.add('up')
    for p in hi:
        if p.f[1]==0 and p.f[2]!=3.25:
            p.skip.add('down')
    g.write_model('atm_lower',lo,'bn_jade')
    g.write_model('atm_upper',hi,'bn_jade')
    g.write_model('atm_item',lo+[b.shifted(dy=16) for b in hi],'bn_jade','cutout',g.DISPLAY_TALL)
    for name,piece in [('safe',safe),('bank_counter',counter),('deposit_boxes',boxes)]:
        g.write_model(name,piece().ready(name),'bn_jade' if name!='deposit_boxes' else 'bn_silver')
    for name,piece in [('bank_lamp',lamp),('cash_counter',counter_machine),('teller_window',window)]:
        for on in (False,True):
            g.write_model(name+('_on' if on else ''),piece(on).ready(name),'bn_jade')
    parts=sign().ready('bank_sign',32)
    a=g.clip(parts,0,0,16,0,continuous_x=True)
    b=g.clip(parts,0,16,32,16,continuous_x=True)
    g.write_model('bank_sign_foot',a,'bn_jade')
    g.write_model('bank_sign_head',b,'bn_jade')
    g.write_model('bank_sign_item',[v.shifted(dx=-8) for v in a]+[v.shifted(dx=8) for v in b],
                  'bn_jade','cutout',g.DISPLAY_WIDE)
    return 15


if __name__=='__main__':
    generate()
