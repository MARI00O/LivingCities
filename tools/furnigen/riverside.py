"""Riverside lockers, study III. Art and geometry are original to Living Cities."""
import itertools
import random
from math import sin, cos
from PIL import Image, ImageDraw
import generate_furniture as g

def rgb(h):return tuple(bytes.fromhex(h))
def shade(c,v):return tuple(max(0,min(i+v,255)) for i in c)
def add(t,im):
    g.DEFAULT_TEX[t]=g.NS+t
    im.save(g.TEX_DIR/(t+'.png'))
glyphs={'0':(7,5,5,5,7),'1':(2,6,2,2,7),'2':(7,1,7,4,7),'3':(7,1,7,1,7),'4':(5,5,7,1,1),
        '5':(7,4,7,1,7),'6':(7,4,7,5,7),'7':(7,1,2,2,2),'8':(7,5,7,5,7),'9':(7,5,7,1,7),
        'L':(4,4,4,4,7),'C':(7,4,4,4,7)}
def text(d,x,y,s,c):
    for ch in s:
        for j,row in enumerate(glyphs[ch]):
            for i in range(3):
                if row & (4>>i):d.point((x+i,y+j),c)
        x+=4
numbers=['07','12','03','16','24','09']

# Colours of the river district. All patterns below are calculated on the texel grid.
def save(name,im):
    if min(im.size)<16:
        im=im.resize(tuple(max(16,k) for k in im.size),Image.Resampling.NEAREST)
    add('lcw_'+name,im)
colors=dict(ink='343a40',black='24292e',seal='51575a',silver='adbac0',bright='d9ddda',
    jade='63988f',paper='efe9d8',tile='d3d8d1',
    porcelain='d6d5c9',bone='e3ded0',cool='a7b3af',dark='72817e',loam='c0baad',
    rose='b65343',brick='8f4237',rust='cb6951',amber='e5a041',gold='dbb568',
    oak='bd8e60',maple='d8aa75',slate='404f63',indigo='344256',
    mist='687f91',navy='2a3545',marine='485f73',tan='b88651',khaki='cf9b5b',
    umber='805839',olive='818873',rubber='38393c',hide='52423c',cream='ead3a6',
    lemon='dcca59',linen='d0c8b3',plum='774644')
def C(v):return rgb(colors.get(v,v)) if isinstance(v,str) else v
def tint(c,q):return shade(C(c),q)
def fill(d,x,y,u,v,c):d.rectangle((x,y,u,v),fill=C(c))
def line(d,xy,c):d.line(xy,fill=C(c))
def rim(d,x,y,u,v,light,shadow):
    line(d,[(x,v),(x,y),(u,y)],light);line(d,[(x,v),(u,v),(u,y)],shadow)
def sheet(c,w=16,h=16,slope=7,noise=3,edge=0):
    base=C(c)
    im=Image.new('RGB',(w,h))
    r=random.Random(str(base)+str((w,h)))
    for y in range(h):
        for x in range(w):
            a=x/w;b=y/h
            t=round((.68-b-.4*a+.24*sin(a*8+b*4))*slope)
            k=min(x,w-x-1,y,h-y-1)
            t+=r.randint(-noise,noise)-round(edge/(k+1)**1.68)
            im.putpixel((x,y),tuple(max(0,min(255,q+t+r.randint(-1,1))) for q in base))
    return im,ImageDraw.Draw(im)

def textures():
    for k in colors:save(k,sheet(k)[0])
    for n in numbers:
        im,d=sheet('paper',16,8,7,2)
        rim(d,0,0,15,7,'fff8df','b0a994')
        text(d,5,1,n,C('40494c'));fill(d,1,2,2,4,'a3a59b');fill(d,13,2,14,4,'a3a59b')
        save('unit_'+n,im)
    # Lightly stamped side panels with folded edges and a pair of pressings.
    for code,paint,accent in [('p','c5d0ca','jade'),('f','cecac0','rose')]:
        im,d=sheet(paint,32,64,15,3,14)
        for x in [5,23]:
            rim(d,x,6,x+3,57,tint(paint,-26),tint(paint,19))
            fill(d,x+1,7,x+2,56,tint(paint,-6))
        for x in (2,29):
            for y in (2,60):
                fill(d,x,y,x,y+1,tint(paint,-52));d.point((x,y),C('bright'))
        save('side'+code,im)
        im,d=sheet(tint(paint,-13),32,32,14,3,11)
        rim(d,2,2,29,29,tint(paint,-36),paint)
        for x in (1,30):
            for y in (1,30):d.point((x,y),tint(paint,-55))
        save('lid'+code,im)
        im,d=sheet(accent,64,8,14,3,6)
        rim(d,0,0,63,7,tint(accent,23),tint(accent,-34))
        # LC emblem: bridge arches over a reflection, painted on the metal.
        for i in [3,8]:
            line(d,[(i,4),(i,3),(i+1,2),(i+3,2),(i+4,3),(i+4,4)],'paper')
        fill(d,4,5,11,5,'bone')
        text(d,16,1,'LC',C('paper'))
        for i in range(3):fill(d,31+3*i,3,32+3*i,4,tint(accent,-33))
        save('frieze'+code,im)
    im,d=sheet('bbc4bc',32,64,16,3,39)
    for x in [2,29]:
        for j in range(2,63,4):
            fill(d,x,j,x,j+1,'929e96')
    save('back',im)
    im,d=sheet('cfd8ce',64,128,14,3,18)
    rim(d,0,0,63,127,'edf0df','9ca49a')
    rim(d,1,1,62,126,'e4e9dc','b0b9b1')
    for y in (8,12,16,111,115,119):
        for x in (12,33):
            fill(d,x,y,x+18,y+1,'9eaaa2')
            fill(d,x+1,y,x+17,y,'657672');fill(d,x+1,y+1,x+17,y+1,'87958e')
            fill(d,x+1,y+2,x+17,y+2,'f3f5e9')
    # Two slender screen printed lines, inventory label and worn paint.
    fill(d,2,90,61,90,'81a59b');fill(d,2,92,61,95,'79a196')
    text(d,8,99,'LC',C('78998f'))
    for i in [1,3]:fill(d,18,99+i,29-i,99+i,'9eb4ad')
    for x,y in [(8,6),(8,76),(42,49),(39,116),(55,78),(5,112),(45,35)]:
        fill(d,x,y,x+2,y,'bdc9bc');fill(d,x,y+1,x+1,y+1,'ecede5')
    save('door',im)
    im,d=sheet('697979',16,32,13,4,12)
    rim(d,0,0,15,31,'e2e5df','8c958e')
    rim(d,1,1,14,30,'a3adaa','bec8c5')
    rim(d,2,2,13,29,'414d4c','b7c3bc')
    fill(d,4,5,11,12,'4f595a');fill(d,5,4,10,12,'d0d5d3')
    fill(d,5,6,10,10,'7e8988');fill(d,7,6,8,10,'2d3939')
    save('handle',im)
    # Postcard: sun sinking behind the old tram crossing, west bank.
    im,d=sheet('f7eedc',32,32,5,2)
    for y,colour in enumerate(['698aa0','7493a6','7b9dad','87a6b0','96acb3','b7bab1','e9c2a5','f8cca0','ffd494','ffdb93','f3b182','eea77a','ed986a','db895d','c27f5e','be7965','b87d69','b77b64','b57a64','b57462','ae715d','aa6c59','9e6351','946352','8e6151']):
        fill(d,2,y+2,29,y+2,colour)
    for x,y,l in [(2,8,6),(12,6,3),(4,7,6),(24,10,5),(21,11,6),(10,9,8)]:fill(d,x,y,x+l,y,'fbd7ae')
    d.ellipse((17,10,23,16),C('fff4b8'))
    for x,y,w in [(2,12,5),(7,15,7),(9,10,3),(12,13,2),(14,16,3),(23,14,3),(26,11,3),(28,15,1)]:
        fill(d,x,y,x+w,19,'7a7176');fill(d,x,y,x,y+3,'a18173')
    fill(d,10,7,10,11,'706874')
    for x,y,w in [(2,14,4),(5,17,5),(9,15,2),(26,16,3),(12,18,4)]:
        fill(d,x,y,x+w,19,'40586a')
        for u in range(x+1,x+w,2):fill(d,u,y+1,u,y+2,'f8c685')
    for y,v in enumerate(['598589','6d9694','799a9b','628d91','557789','456580','425d70']):
        fill(d,2,y+20,29,y+20,v)
        fill(d,18+y%2,20+y,22-y%3,20+y,'eeb87e')
    for x in [4,14,24]:
        fill(d,x,19,x+1,23,'395260')
    fill(d,2,18,29,18,'283c48');fill(d,2,17,29,17,'e0b278')
    fill(d,12,16,18,16,'bd5033');fill(d,13,15,17,15,'f6cf94')
    for x,y in [(2,17),(5,21),(2,23),(26,22),(28,19)]:
        fill(d,x,y,min(x+3,29),26,'334d46');fill(d,x+1,y-1,min(x+2,29),y+1,'668259')
    for x,y in [(12,22),(9,25),(24,24),(16,24),(7,23),(22,21)]:
        fill(d,x,y,x+2,y,'b4bfab')
    for x in range(17,29,3):line(d,[(x,29),(x+1,28),(x+1,29)],'918379')
    rim(d,0,0,31,31,'fff7e6','d5cab3')
    save('city',im)
    im,d=sheet('e9e3ce',16,16,8)
    fill(d,0,1,15,3,'7c9897')
    for j in range(3):
        y=5+3*j
        fill(d,2,y,3,y+1,'b7b09c')
        if j!=2:line(d,[(1,y),(2,y+1),(4,y-1)],'c15742')
        fill(d,6,y+1,12-j%2*3,y+1,'928e7d')
    save('list',im)
    im,d=sheet('edce87',16,16)
    for j in range(3):
        for x in range(2,13-j,3):
            y=5+j*3
            line(d,[(x,y),(x+1,y-1),(x+2,y)],'9a7350')
    fill(d,13,13,15,15,'f1dfb8')
    save('note',im)
    im,d=sheet('abb7ae',16,16)
    fill(d,4,2,11,13,'56867a');fill(d,6,4,9,5,'b4c6b8')
    fill(d,1,7,14,11,'56867a');fill(d,3,9,12,9,'b4c6b8')
    save('tag',im)
    im,d=sheet('815a3d',64,4,11,4)
    for y,color in enumerate(['ddb782','d4a36f','c18d5a','886347']):
        for x in range(64):d.point((x,y),tint(color,round(5*sin(x/4+y))))
    save('ply',im)


    # Cloth is cut from separate panels. The seam values also form the folds in flat light.
    for code, cloth in [('p','455a70'),('f','c9945d')]:
        fire=code=='f'
        c=lambda q:tint(cloth,q)
        im,d=sheet(cloth,32,32,12,4,16)
        for x,q,l in [(2,-12,7),(4,7,9),(7,-18,6),(9,-8,8),(20,-16,8),(23,11,11),(28,-17,9)]:
            for i in range(l):
                fill(d,x,31-i,x+int(i<5),31-i,c(q+i*(1 if q<0 else -1)))
        line(d,[(0,28),(31,28)],c(-20));line(d,[(0,29),(31,29)],c(5))
        if not fire:
            for y in range(13):
                m=(12-y)//2
                fill(d,15-m,y,16+m,y,'c0d0d5')
                fill(d,13-m,y,14-m,y,c(-17));fill(d,17+m,y,18+m,y,c(-17))
            d.polygon([(7,0),(13,0),(15,5),(21,0),(24,0),(23,5),(21,5),(22,7),(16,14),(9,7),(10,5),(8,5)],C('303f4e'))
            for y in range(12):
                m=(11-y)//2
                fill(d,15-m,y,16+m,y,'c1d1d9')
                if y>=1:fill(d,15-int(y in (2,3)),y,16+int(y in (2,3)),y,'26303e')
                fill(d,11-m,y,13-m,y,c(7));fill(d,18+m,y,20+m,y,c(7))
            for y in (14,19,24):
                fill(d,15,y,16,y+2,'233245');fill(d,15,y,16,y+1,'bba174');d.point((15,y),C('efd4a1'))
            fill(d,4,7,9,8,'d4c6a9');fill(d,5,7,7,7,'899392')
        else:
            fill(d,0,6,31,9,'b7aa51');fill(d,0,7,31,8,'d7d4be')
            fill(d,0,23,31,27,'beb353');fill(d,0,24,31,26,'d7d6c6')
            for x in (4,9,22,25):
                fill(d,x,24,x+1,26,'edead7')
            fill(d,14,0,18,31,c(-28))
            fill(d,14,0,16,30,c(-9))
            for y in (4,11,18,26):
                fill(d,12,y,19,y+1,'654e39')
                fill(d,13,y,17,y,'c5beb0')
                fill(d,16,y,17,y+1,'99988b')
        save('coat'+code,im)
        im,d=sheet(cloth,8,32,17,4,7)
        for i in range(4):
            fill(d,i,13+i,i+1,14+i,c(-11))
            fill(d,7-i,19+i,7-i,20+i,c(-8))
        if fire:
            for y in (6,23):
                fill(d,0,y,7,y+4,'cabc55')
                fill(d,0,y+1,7,y+3,'d9d9c7');fill(d,2,y+1,3,y+3,'edead7')
            fill(d,0,30,7,31,'624936')
        else:
            fill(d,0,27,7,27,c(-26));fill(d,0,28,7,28,c(4));fill(d,2,29,2,29,'c8b487')
        save('arm'+code,im)
        im,d=sheet(cloth,16,16,14,4,8)
        rim(d,1,1,14,14,c(-13),c(7))
        fill(d,0,5,15,6,c(-26));fill(d,0,0,15,4,c(6))
        fill(d,1,0,14,0,c(17))
        if not fire:
            fill(d,7,1,8,4,c(-21));fill(d,7,2,8,3,'d6c598')
            fill(d,7,7,8,14,c(-10))
        else:fill(d,4,3,11,4,c(-12))
        save('pouch'+code,im)
    # Enamel service badges. The three piers reappear on cap and sleeve.
    im,d=sheet('344b5e',16,16)
    for j in range(2,15):
        w=min(5,14-j)
        fill(d,7-w,j,8+w,j,'c4aa79')
        if w and j!=2:fill(d,8-w,j,7+w,j,'45626c')
    for i in [4,8]:line(d,[(i,9),(i,6),(i+1,5),(i+2,5),(i+3,6),(i+3,9)],'f6d79a')
    fill(d,5,10,10,10,'bed4bc')
    save('rank',im)
    im,d=sheet('753e32',16,16)
    rim(d,0,0,15,15,'e0b464','b68751')
    for x,y,w in [(7,2,1),(8,3,1),(8,4,2),(7,5,3),(6,6,4),(4,7,8),(4,8,8),(3,9,9),(4,10,8),(4,11,8),(5,12,6),(6,13,4)]:
        fill(d,x,y,x+w-1,y,'f4cf84')
    fill(d,7,9,8,12,'d36a43');fill(d,8,8,8,9,'d36a43')
    save('flame',im)
    im,d=sheet('2d343b',16,16,6,3,5)
    for x in [2,4,6,8,10,12]:fill(d,x,2,x,6,'161d21')
    fill(d,2,8,13,12,'8baea0');fill(d,3,9,12,9,'526a69')
    for x in [4,6,9,10]:fill(d,x,10,x,11,'3b4e52')
    save('radio',im)
    im,d=sheet('303943',32,8,21,3,12)
    rim(d,0,0,31,7,'383d3e','22282b')
    for x in [5,7,18,25]:
        for y in range(1,7):
            fill(d,x+3-y//2,y,x+4-y//2,y,'6e8588' if x in (5,18) else '495962')
    fill(d,1,1,30,1,'819091')
    save('visor',im)
    im,d=sheet('2c3949',32,8,8,3)
    fill(d,1,5,30,6,'b79561');fill(d,3,5,28,5,'e0c999')
    for x in (1,28):fill(d,x,3,x+2,5,'cca45f')
    save('band',im)
    im,d=sheet('465971',32,8,13,3,7)
    fill(d,0,6,31,6,'3b4e62');fill(d,1,0,30,0,'586e86')
    for i in [2,28]:fill(d,i,2,i+1,3,'84909c')
    save('peak',im)
    # A rolled canvas hose, smooth sections of the spiral between visible warp threads.
    im,d=sheet('c9b797',32,32,9,5,5)
    for j in range(460):
        t=j/24
        r=1+t*.73
        x=round(15.5+r*cos(t));y=round(15.5+r*sin(t))
        d.point((x,y+1),C('e5d7b6'));d.point((x,y),C('856e56'))
    fill(d,13,13,18,18,'645545')
    fill(d,14,14,17,17,'413c3a')
    save('coil',im)
    for k,v in enumerate(['olive','brick','mist']):
        im,d=sheet(v,8,32,11,3,6)
        fill(d,1,3,6,16,'e0d9be')
        for j in (4,6,11,14):fill(d,2,j,5-j%2,j,'888676')
        fill(d,2,22,5,26,'bcbcac');fill(d,3,23,4,25,'393c39')
        save('file'+str(k),im)
    im,d=sheet('9e896b',32,16,16,4,12)
    for j in range(1,15,3):
        for i in range(-4+j%2*4,32,8):
            fill(d,i,j,i+6,j+1,'cbb386');fill(d,i+1,j+1,i+5,j+1,'b7a074')
    fill(d,9,3,22,9,'d4bd96');fill(d,11,5,20,7,'554d42')
    save('basket',im)
    im,d=sheet('52473e',16,16,14,4,8)
    for y in range(3,14,4):
        for i in range(3):
            fill(d,3+i,y+i,5+i,y+i,'a99e83')
            fill(d,10-i,y+i,12-i,y+i,'c2ac8a')
        fill(d,1,y,2,y+1,'6f7169');fill(d,13,y,14,y+1,'6f7169')
    save('laces',im)
    im,d=sheet('39373a',16,8,19,3,5)
    for x in [1,5,9,13]:fill(d,x,4,x+1,7,'272728')
    fill(d,0,0,15,0,'605c55')
    save('tread',im)
    im,d=sheet('5b4b42',16,8,21,5,7)
    rim(d,1,2,14,7,'746253','403832')
    save('toe',im)
    im,d=sheet('4a5a58',64,8,13,3,9)
    for i in range(2,62,3):
        fill(d,i,2,i,5,'30383a');fill(d,i+1,2,i+1,5,'6b7973')
    save('vent',im)
    im,d=sheet('684a3b',8,16,15,4,9)
    fill(d,0,2,7,4,'cf9546')
    fill(d,0,5,7,5,'352e28')
    for i in [1,3,5]:fill(d,i,9,i,15,'3f3530')
    fill(d,1,7,6,8,'8f6c4a')
    save('glove',im)
    im,d=sheet('99704e',8,32,11,4,7)
    rim(d,1,8,6,14,'d0cfc3','a0a092')
    fill(d,3,10,4,15,'c4c0aa')
    fill(d,2,20,5,20,'725642');fill(d,2,24,5,24,'725642')
    save('strap',im)
    im,d=sheet('5c6e71',16,16,8,2,6)
    rim(d,0,0,15,15,'829193','4e5758')
    fill(d,2,1,13,14,'dee4d7')
    fill(d,3,3,12,4,'798c8c')
    for i in [4,5,7,9,10,12]:fill(d,i,7,i,11,'697b7d')
    save('serial',im)



def build(mode):
    fire=mode=='fire'
    code='f' if fire else 'p'
    trim='rose' if fire else 'jade'
    case='porcelain' if fire else 'tile'
    a=[]
    def b(x,y,z,X,Y,Z,t,front=None,sides=None,top=None):
        d={}
        if front:d['north']='lcw_'+front
        if sides:
            for k in ('west','east'):d[k]='lcw_'+sides
        if top:d['up']='lcw_'+top
        a.append(g.Box((x,y,z),(X,Y,Z),'lcw_'+t,faces=d,fit=d.keys()))
    # Plinth, folded rim, an enamel bridge motif and a riveted number card.
    b(1,0,5.25,15,.25,15.75,'seal')
    b(1,.25,5.25,15,1,15.75,'dark','vent')
    b(.5,1,4.5,15.5,1.5,16,case)
    b(.5,1.5,4.5,1,28,16,case,None,'side'+code)
    b(15,1.5,4.5,15.5,28,16,case,None,'side'+code)
    b(1,1.5,15.5,15,28,16,'cool','back')
    for x in [1,14.75]:
        b(x,1.5,4.5,x+.25,28,5,case)
        b(x,1.5,5,x+.25,28,5.375,'cool')
    b(.5,28,4.5,15.5,28.125,16,'dark')
    b(.5,28.125,4.5,15.5,29.75,16,trim,'frieze'+code)
    b(.5,29.75,4.5,15.5,30,16,case,None,None,'lid'+code)
    b(1.75,28.25,4.375,5.25,29.625,4.5,'seal')
    b(1.875,28.375,4.25,5.125,29.5,4.375,'loam','plate')
    if mode=='closed':
        b(1.25,1.5,4.875,14.75,28,5.25,'seal')
        b(1.375,1.625,4.375,14.625,27.875,4.875,'cool','door')
        for y in (3.125,23.25):
            b(14.375,y,4.125,14.875,y+1.875,4.375,'silver')
            b(14.375,y+1.875,4.125,14.875,y+2,4.375,'dark')
        # Recessed lock with a short steel pull and a hanging fob.
        b(2.375,12.25,4.125,4.5,17,4.375,'dark','handle')
        b(3,12.625,3.625,3.875,13.125,4.125,'silver')
        b(3,14.5,3.625,3.875,15,4.125,'silver')
        b(3,12.625,3.375,3.875,15,3.625,'bright')
        b(3.25,15.5,3.75,3.625,16.125,4.125,'gold')
        b(3.25,15.375,3.25,3.625,16.125,3.75,'gold')
        b(3.375,14.25,3.25,3.5,15.375,3.375,'silver')
        b(3,13.125,3.25,3.875,14.25,3.375,'amber')
        b(3.125,6.375,4.25,4.875,8.125,4.375,'dark','serial')
        # Postcard, a clipped duty sheet and a yellow reminder.
        b(8.125,17.625,4.25,13,22.5,4.375,'paper','city')
        b(10.25,22,3.875,11.125,22.875,4.25,'rust')
        b(10.375,22.125,3.75,11,22.75,3.875,'rose')
        b(4.875,18.75,4.25,7.625,21.5,4.375,'cream','note')
        b(5.5,21.25,4.125,7,21.875,4.25,'linen')
        b(9.5,11,4.25,12.875,15.25,4.375,'paper','list')
        b(10.125,15,4,12.125,15.5,4.25,'dark')
        b(10.375,15.25,3.875,11.875,15.625,4,'silver')
        return a
    # Thin plywood shelves and a hanging rail under the top compartment.
    for y in (6.625,20.625):
        b(1,y,5.375,15,y+.375,15.5,'oak','ply')
    b(1,19.875,9.875,15,20.375,10.375,'silver')
    b(7.625,19.25,10,8.125,19.875,10.25,'dark')
    b(6,19,9.75,9.75,19.25,10.5,'maple')
    for x in [4.5,9.75]:b(x,18.5,9.75,x+1.5,19,10.5,'maple')
    for x in [3,11.25]:b(x,18,9.75,x+1.5,18.5,10.5,'oak')
    b(6.75,18.5,10,9,19,10.25,'oak')
    # Separately cut sleeves and coat. On the police jacket the tie is woven into the lining.
    cloth='khaki' if fire else 'slate'
    cuffs='umber' if fire else 'indigo'
    fabric='tan' if fire else 'marine'
    b(4.25,7.75,7.25,11.5,18,12.375,fabric,'coat'+code)
    b(4.875,18,7.75,10.875,18.5,12.125,cloth)
    b(6.25,18.5,8,9.5,18.875,9.75,cuffs)
    for x in (2.125,11.5):
        b(x,8.5,7.625,x+2.125,17.75,12,cloth,'arm'+code,'arm'+code)
        b(x+.125,8.25,7.875,x+2,8.5,11.75,cuffs)
        b(x+.25,17.75,8,x+2,18,11.75,fabric)
    for x in [4.625,8.875]:
        b(x,10.75 if fire else 9.5,7,x+2.25,13.5 if fire else 11.625,7.25,cloth,'pouch'+code)
    if fire:
        b(6,17.875,7.125,9.75,18.625,7.25,'umber')
        b(8.875,14.25,7,11,16.375,7.25,'plum','flame')
        # Clipped gloves on a snap hook.
        b(12,13.125,7.375,13.125,14,7.625,'seal')
        for x,y,z in [(12,10,6.875),(12.375,9.625,6.375)]:
            b(x,y,z,x+1.375,y+3.25,z+.5,'hide','glove')
            if x>12:b(x-.375,y+.5,z+.125,x,y+1.5,z+.5,'hide')
            for i in [0,.5,1]:
                b(x+i,y-.5,z,x+i+.375,y,z+.5,'rubber')
        b(12.625,12.875,6.5,13,13.375,6.75,'silver')
        b(12.625,13.375,6.5,13,13.625,7.375,'silver')
    else:
        for x in [4.25,9.625]:b(x,18,7.375,x+1.875,18.25,7.75,'indigo')
        b(12,14.5,7.5,13.5,16,7.625,'indigo','rank')
        b(5.375,14.875,7,7,16.5,7.25,'indigo','rank')
        b(5.875,14.5,7.125,6.5,14.75,7.25,'gold')
        b(4.5,8.125,7,11.25,8.625,7.25,'navy')
        b(7.375,8,6.875,8.5,8.75,7,'silver')
    # Small handset. The housing casts a shadow on the cloth.
    b(4.625,14.5 if fire else 12,6.375,6.375,16.5 if fire else 13.75,7,'ink','radio')
    if fire:b(4.75,14.75,7,6.25,16.375,7.25,'seal')
    else:b(4.75,12.125,7,6.25,13.625,7.25,'navy')
    h=16.5 if fire else 13.75
    b(4.875,h,6.5,5.125,h+1.875,6.75,'black')
    b(5.625,h,6.5,6.125,h+.375,6.875,'seal')


    # A pair of boots with the front toes set at slightly different depths.
    for i,x in enumerate((2.125,5.75)):
        z=5.875+.5*i
        b(x,1.5,z,x+3.125,2.125,z+6.125,'rubber','tread')
        b(x+.125,2.125,z+.125,x+3,3,z+5.875,'hide','toe')
        b(x+.25,3,z+1.25,x+2.875,3.375,z+5.75,'hide')
        b(x+.25,3.375,z+2,x+2.875,5.75,z+5.75,'rubber' if fire else 'hide','laces')
        b(x+.125,5.75,z+1.875,x+3,6,z+5.875,'seal',None,None,'black')
        if fire:
            b(x+.125,5,z+1.875,x+3,5.5,z+2,'lemon')
            b(x+.125,2.375,z,x+3,2.625,z+.125,'gold')
    if not fire:
        # A woven basket with folded towels at the foot of the cabinet.
        b(9.625,1.5,6.375,14.25,4.25,12.875,'oak','basket','basket')
        b(9.5,4.25,6.25,14.375,4.625,13,'maple')
        b(9.875,4.625,6.75,13.875,5.25,12.5,'linen')
        b(10.375,5.25,7.25,14,5.875,12.125,'olive')
        # Binders with finger holes.
        for i,x in enumerate([10.25,11.5,12.75]):
            b(x,21,6.625+.25*(i%2),x+1.25,26.625-.25*i,14,('olive','brick','mist')[i],'file'+str(i))
        # Navy dress cap with stepped crown, leather peak and enamel badge.
        b(2.375,21,7.75,8.875,22.25,14,'navy','band')
        b(2.125,21.125,6,9.125,21.5,7.75,'black')
        b(2.75,21.125,5.375,8.5,21.5,6,'ink')
        b(3.75,21.125,5.125,7.5,21.5,5.375,'ink')
        b(2,22.25,7.375,9.25,23.5,14.25,'slate')
        b(1.75,23.5,6.875,9.5,24.375,14.625,'marine','peak')
        b(2.25,24.375,7.25,9,24.875,14.25,'marine')
        b(4.625,22,6.5,6.625,24,6.875,'navy','rank')
        b(4.875,22.5,6.875,6.375,23.5,7.375,'indigo')
    else:
        # Rolled hose in a sling. The roll is built up as a stepped circle.
        b(9.625,1.875,6.375,13.25,5.5,11.875,'linen','coil')
        for x in [9.25,13.25]:b(x,2.5,6.5,x+.375,4.875,11.625,'linen')
        for y in [1.5,5.5]:b(10.25,y,6.5,12.625,y+.375,11.625,'linen')
        b(10.25,5.875,8.125,12.625,6.125,9,'hide')
        for x in [9,13.625]:b(x,2.5,8.125,x+.25,4.875,9,'hide')
        b(12.125,1.875,6.125,12.875,5.5,6.375,'hide','strap')
        b(12.125,5.5,6.375,12.625,5.875,6.5,'hide')
        b(12.125,1.5,6.375,12.625,1.875,6.5,'hide')
        # Double-walled water flask with a carry loop.
        b(11.25,21,7,13.625,21.375,9.5,'seal')
        b(11.25,21.375,7,13.625,25.25,9.5,'jade')
        b(11.25,25.25,7,13.625,25.625,9.5,'bright')
        b(11.5,25.625,7.25,13.375,26.375,9.25,'ink')
        b(11.625,22,6.875,13.25,23.625,7,'cool','tag')
        b(13.625,24.875,7.875,14.25,25.25,8.5,'ink')
        b(14,24,7.875,14.25,24.875,8.5,'ink')
        # Red rescue helmet, contrasting comb, goggles and a clipped inspection light.
        b(2.375,21,7.875,9.625,21.75,14.5,'brick')
        b(2.5,21.75,7.875,9.5,23,14.25,'rubber')
        b(2.875,21.75,7,9.125,23,7.875,'ink','visor')
        b(1.625,23,6,10.375,23.375,14.875,'rust')
        b(2.125,23.375,6.875,9.875,24.625,14.5,'rose')
        b(2.625,24.625,7.25,9.375,25.5,14,'rust')
        b(3.25,25.5,8,8.75,26,13.375,'rose')
        b(5.375,26,7.625,6.625,26.25,12.75,'bone')
        b(5.375,25.5,7,6.625,26,8,'bone')
        b(5.375,24.625,6.875,6.625,25.5,7.25,'bone')
        for x in [2.375,7.375]:b(x,23.625,6.75,x+2.25,24.25,6.875,'lemon')
        b(4.875,23.375,6.5,7.125,25.625,6.875,'brick','flame')
        b(1.375,23.5,7,2.125,24.25,10.375,'seal')
        b(1.25,23.375,6.125,2.25,24.375,6.875,'ink','bright')
        b(1.375,23.5,6.875,2.125,24.25,7,'seal')
    return a

def cull_internal(parts):
    # A cube face is internal if its entire rectangle is in contact with an adjacent box.
    # Work in model space before splitting along the two-block boundary.
    for p in parts:
        for i,k in enumerate((('west','east'),('down','up'),('north','south'))):
            for q in parts:
                if p is q or (p.f[i]!=q.t[i] and p.t[i]!=q.f[i]):
                    continue
                if all(q.f[j]<=p.f[j] and p.t[j]<=q.t[j] for j in range(3) if j!=i):
                    p.skip.add(k[int(p.t[i]==q.f[i])])
    return [p for p in parts if len(p.skip)<6]


def generate():
    textures()
    for name, mode, plate in [('armory_locker','closed','07'), ('patrol_locker','patrol','12'), ('fire_locker','fire','03')]:
        g.DEFAULT_TEX['lcw_plate']=g.NS+'lcw_unit_'+plate
        parts=build(mode)
        for p,q in itertools.combinations(parts,2):
            if all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)):
                raise ValueError((mode,p.f,p.t,q.f,q.t))
        parts=cull_internal(parts)
        lower=g.clip(parts,1,0,16,0,continuous_y=True)
        upper=g.clip(parts,1,16,32,16,continuous_y=True)
        g.write_model(name+'_lower',lower,'lcw_ink')
        g.write_model(name+'_upper',upper,'lcw_ink')
        g.write_model(name+'_item',lower+[v.shifted(dy=16) for v in upper],'lcw_ink','cutout',g.DISPLAY_TALL)
    return 9

if __name__ == '__main__':
    generate()
