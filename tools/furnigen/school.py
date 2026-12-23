"""Living Cities R21. School furniture, classroom props and the revised study models."""
from PIL import Image, ImageDraw
import random
from cafe import surface
from generate_furniture import Box, FACES, DISPLAY_TALL, DISPLAY_WIDE, DISPLAY_WALL, clip

COLORS = {'steel':'304d63','edge':'628da1','ocean':'286e8a','azure':'48a8b2','mint':'73c7b1','ink':'192b42',
          'cover':'af3742','red':'df4d39','orange':'f19129','sun':'ffca57','cream':'ffe9bd','paper':'fff9df',
          'chalk':'f0faf3','rust':'94522f','brass':'db9a4f','beech':'dda461','green':'247261','blue':'3362aa',
          'lilac':'af83c9','cyan':'49dbe2','glass':'d0edf1'}
FONT = {
    '0':'75557','1':'26227','2':'71747','3':'71717','4':'55711','5':'74717','6':'74757','7':'71111',
    '8':'75757','9':'75717','x':'05250','y':'05526','a':'02557','b':'44656','c':'03443','h':'44655',
    'A':'25755','B':'65656','C':'34443','P':'65644','+':'02720','-':'00700','=':'07070',
    '?':'71202','.':'00002','/':'11244','L':'44447','S':'34716',' ':'00000'}
def letters(d,x,y,line,c):
    for ch in line:
        for i,k in enumerate(FONT[ch]):
            for j in range(3):
                if int(k)&(4>>j): d.point((x+j,y+i),c)
        x+=4

def slate(full):
    im=surface('slate','184740',64,4)
    d=ImageDraw.Draw(im)
    for i in range(7):
        d.line((2+i*6,7+i*3,14+i*6,5+i*3),'#245048')
    if not full:return im
    white,yellow,red,blue='#e1efda','#f7d376','#ff9170','#7ddedc'
    letters(d,2,2,'2x+3=11',white)
    letters(d,6,11,'2x=8',blue)
    d.rectangle((5,19,21,27),yellow,outline=yellow)
    d.rectangle((6,20,20,26),'#204d42')
    letters(d,8,21,'x=4',white)
    d.line((31,2,31,29),'#7e9785')
    d.line(((38,3),(38,17),(58,17),(38,3)),white)
    d.line(((38,14),(41,14),(41,17)),yellow)
    letters(d,33,8,'3',red)
    letters(d,47,18,'4',blue)
    letters(d,49,5,'5',yellow)
    letters(d,33,25,'a +b =c',white)
    for x in (37,49,61):
        d.line(((x,23),(x+1,23),(x+1,24),(x,25),(x+1,25)),white)
    return im

def globe_texture():
    im=surface('earth','297aa3',32,5)
    d=ImageDraw.Draw(im)
    for i in (0,8,16,24):
        d.line((i,0,i,31),'#3f90ae')
        d.line((0,i,31,i),'#3f90ae')
    for land in [[(0,6),(7,5),(11,7),(9,11),(6,12),(6,15),(3,12),(1,12)],
                 [(6,15),(10,15),(13,18),(10,21),(9,26),(8,25),(7,21),(5,18)],
                 [(14,9),(17,6),(22,7),(25,4),(31,6),(30,12),(26,12),(25,16),(22,12),(18,11)],
                 [(15,12),(19,12),(22,15),(19,22),(17,22),(16,18),(13,16)],
                 [(26,21),(30,20),(31,24),(28,25),(25,23)]]:
        d.polygon(land,'#82c678',outline='#afd486')
    d.polygon([(14,13),(19,13),(20,16),(15,15)],'#efd174')
    d.polygon([(11,3),(14,3),(13,6),(11,5)],'#d9faf2')
    for x in range(32):
        d.line((x,0,x,1+x%3),'#e2f5ea')
        d.line((x,29+x%2,x,31),'#c4e7e5')
    return im

def textures():
    art={k:surface('school_'+k,c,spread=5 if k in ('orange','beech','steel') else 3) for k,c in COLORS.items()}
    for key in ('beech','rust'):
        d=ImageDraw.Draw(art[key])
        rng=random.Random(key)
        for i in range(13):
            x,y=rng.randint(0,14),rng.randrange(16)
            d.line((x,y,x+rng.randint(1,6),y),'#c88a4e' if key=='beech' else '#874627')
    art['slate']=slate(False)
    art['math']=slate(True)
    im=surface('open','fff6d5',32,4)
    d=ImageDraw.Draw(im)
    d.rectangle((15,0,16,31),'#ddc89b')
    d.rectangle((2,3,12,5),'#d25348')
    for x,y,z in [(2,8,13),(2,11,11),(2,14,12),(2,17,8),(2,22,12),(2,25,11),
                  (19,3,29),(19,6,25),(19,22,29),(19,25,27)]:
        d.line((x,y,z,y),'#546775')
    d.polygon([(19,18),(23,10),(29,18)],'#67b9ba',outline='#326993')
    d.line((23,11,23,18),'#d46734')
    art['open']=im
    im=surface('slot','1e445a',16,5)
    d=ImageDraw.Draw(im)
    for y in (1,5,9,13):
        d.rectangle((0,y,15,y+1),'#172b40')
        d.line((0,y+2,15,y+2),'#578ba0')
    art['vent']=im
    im=surface('bag','293b55',16,5)
    d=ImageDraw.Draw(im)
    d.polygon([(1,12),(6,4),(9,8),(11,5),(15,12)],'#ffe1a0')
    d.line((1,13,14,13),'#4aa39b')
    d.rectangle((2,2,4,4),'#ed8851')
    art['patch']=im
    return art

def b(x,y,z,X,Y,Z,t,**kw):
    return Box((x,y,z),(X,Y,Z),'school_'+t,**kw)

def desk():
    out=[b(0,14,1,16,16,15,'beech'),b(.75,13.4,2,15.25,14,14,'rust'),
         b(3,10,3,13,10.75,14,'ocean'),b(3,10.75,13,13,13.4,14,'steel'),
         b(3.75,10.75,5,10,11.75,12,'blue'),b(4,11.75,5,10,12.25,12,'paper')]
    for x in (1.5,13):
        out.extend([b(x,1,2,x+1.5,2,14,'ocean'),b(x,2,3,x+1.5,13.4,4.5,'steel'),
                    b(x,2,12,x+1.5,13.4,13.5,'steel')])
        for z in (2,12):out.append(b(x,0,z,x+1.5,1,z+2,'ink'))
    out.append(b(3,4,12,13,5,13,'ocean'))
    return out

def chair():
    out=[b(2,7,2,14,8,13,'beech'),b(2.5,6.25,3,13.5,7,13,'rust'),b(2,12,12,14,15.5,13,'beech')]
    for x in (3,11.5):
        for z in (3,11.5):
            out.extend([b(x,0,z,x+1.5,1,z+1.5,'ink'),b(x,1,z,x+1.5,6.25,z+1.5,'ocean')])
        out.append(b(x,6.25,13,x+1.5,15,14,'ocean'))
        out.append(b(x+.25,13,11.75,x+1.25,14,12,'brass'))
    return out

def teacher():
    # A corner frame, a suspended back panel and three working drawer fronts.
    out=[b(0,14,0,16,16,16,'beech'),b(.5,13,1,15.5,14,15,'rust'),b(1,1,2,7,13,14,'steel'),
         b(1.5,0,3,6.5,1,13,'ink'),b(7,6,13,13,13,14,'ocean')]
    for z in (1,13):
        out.append(b(13,0,z,15,13,z+2,'steel'))
    for i in range(3):
        y=1.25+4*i
        out.extend([b(1.25,y,1,6.75,y+3.5,2,'ocean'),b(2.5,y+2,.5,5.5,y+2.75,1,'brass')])
    return out

def board(blank):
    tex='school_slate' if blank else 'school_math'
    out=[b(.75,2,14.5,31.25,14.25,16,'green',faces={'north':tex},uv={'north':[0,0,16,8]}),
         b(0,14.25,14,32,15,16,'rust'),b(0,1.25,14,32,2,16,'beech'),
         b(0,2,14,.75,14.25,16,'beech'),b(31.25,2,14,32,14.25,16,'beech'),
         b(1,.75,12.25,31,1.25,16,'steel'),b(1,1.25,12.25,31,1.65,12.625,'edge'),
         b(5,1.25,12.875,8.5,1.875,14,'ink'),b(5,1.875,12.875,8.5,2.25,14,'orange')]
    for i,c in enumerate(('chalk','sun','cyan')):
        x=19+i*2.7
        out.append(b(x,1.25,13,x+2,1.75,13.5,c))
    return out

def locker():
    a=[b(0,0,4,16,1,16,'ink'), b(0,1,4,16,31,16,'steel'), b(0,31,3,16,32,16,'edge')]
    for x,color in ((.5,'ocean'),(8.25,'azure')):
        a.append(b(x,1.5,3.5,x+7.25,30.5,4,color))
        for y in (3,25.25):
            a.append(b(x+1.25,y,3.25,x+6,y+3.5,3.5,'vent',fit=('north',)))
        a.extend([b(x+1,22.25,3.25,x+6.25,24,3.5,'steel'),b(x+1.5,22.5,3,x+5.75,23.75,3.25,'cream'),
                  b(x+.75,13,3,x+2.5,17.5,3.5,'ink'),b(x+1,13.5,2.5,x+2.25,16.75,3,'edge'),
                  b(x+1.25,17,2.75,x+2,17.5,3,'brass')])
    return a

def bell(on):
    a=[b(4,2,14.5,12,14,16,'steel'),b(4.5,3,14,11.5,13,14.5,'ink'),
       b(9,12.5,12.5,12.5,13.25,14,'edge'),b(12,11.5,12.5,13,12.5,13.75,'edge'),
       b(12,10,12.25,13.5,11.5,13.75,'brass'),
       b(6.5,2.25,14,9.5,3,14.5,'sun' if on else 'cover',glow=('north',) if on else ())]
    for x,y,X,Y in [(3,6,13,10),(4,5,12,6),(4,10,12,11),(5,4,11,5),(5,11,11,12)]:
        a.append(b(x,y,11.5,X,Y,14,'cover'))
    a.extend([b(4,6,11,12,10,11.5,'red'),b(5,5,11,11,6,11.5,'red'),b(5,10,11,11,11,11.5,'red'),
              b(7,7,10.5,9,9,11,'brass'),b(7.5,7.5,10.25,8.5,8.5,10.5,'ink')])
    return a

def bag():
    a=[b(3,0,4.5,13,2,12,'ink'),b(3,2,4.5,13,10.5,12,'orange'),b(3.5,10.5,4.75,12.5,11.5,11.75,'sun'),
       b(4,11.5,5,12,12,11.5,'orange'),b(4,1,2.5,12,5.75,4.5,'ocean'),b(4,5.75,2.5,12,6.25,4.5,'ink'),
       b(4.5,6.25,2.75,11.5,6.5,4.5,'azure'),b(5.5,7,4.25,10.5,10,4.5,'patch',fit=('north',)),
       b(10,4.5,2.25,10.75,6,2.5,'brass'),b(6,13,8,10,13.75,9,'ink')]
    for x in (6,9):a.append(b(x,12,8,x+1,13,9,'ink'))
    for x in (1.75,13):
        a.extend([b(x,1,6,x+1.25,6,10.5,'steel'),b(x,6,6,x+1.25,6.5,10.5,'azure')])
    for x in (4,10):
        a.extend([b(x,2,12,x+2,10.5,13,'ocean'),b(x,3,13,x+2,4,13.25,'brass')])
    # A compact schoolbag, on the same 16-unit scale as the desks. Keep the base on the surface.
    def scaled(p):
        return [8+(p[0]-8)*.5,p[1]*.55,8+(p[2]-7.75)*.375]
    return [part.copy(scaled(part.f),scaled(part.t)) for part in a]

def textbook():
    a=[b(1,0,4,15,.5,13,'cover'),b(1.25,.5,4.25,7.75,1,12.75,'cream'),
       b(8.25,.5,4.25,14.75,1,12.75,'cream'),b(7.75,.5,4.25,8.25,1,12.75,'rust'),
       b(4,0,2.5,10,.5,3,'sun'),b(10,0,2.5,11,.5,3,'red'),b(3.5,.1,2.6,4,.4,2.9,'ink'),
       b(6,.5,3.25,6.75,.75,4.25,'azure')]
    for x,u in ((1.25,8),(8.25,0)):
        a.append(b(x,1,4.25,x+6.5,1.25,12.75,'paper',faces={'up':'school_open'},uv={'up':[u+8,16,u,0]}))
    return a

def microscope(on):
    a=[b(3,0,3,13,1.25,14,'steel'),b(3.5,1.25,3.5,12.5,2,13.5,'chalk'),
       b(6,2,5,10,2.75,9,'cyan' if on else 'edge',glow=('up','north') if on else ()),
       b(6.5,2,10,9.5,12.5,12.5,'steel'),b(6.5,10.5,7,9.5,12.5,10,'chalk'),
       b(4,5,4,12,5.75,10,'ink'),b(6,5.75,5,10,6,8,'cyan' if on else 'glass',glow=('up',) if on else ()),
       b(6.5,9,4,9.5,12.5,7,'ocean'), b(6,8.25,4,10,9,7,'ink'),
       b(7.25,6.5,5,8.75,8.25,6.5,'edge'), b(7,12.5,4.5,9,14.5,6.5,'steel'),
       b(6.75,14.5,4.25,9.25,15.25,6.75,'ink'),b(10.5,2,4,12,2.5,5.5,'sun' if on else 'ocean')]
    for x in (5,9.5):
        a.append(b(x,6.5,10,x+1.5,9,12.5,'ink'))
    return a

def lab():
    a=[b(1,0,4,8.5,1,12,'rust'),b(1,1,4,1.75,6,12,'beech'),b(7.75,1,4,8.5,6,12,'beech'),
       b(1.75,5,4,7.75,6,5.25,'beech'),b(1.75,5,10.75,7.75,6,12,'beech')]
    for x,z,h,c in [(2.25,5.5,8.5,'cyan'),(5.25,5.5,7.75,'orange'),(2.25,8.5,9.25,'lilac'),(5.25,8.5,8.5,'mint')]:
        a.extend([b(x,1,z,x+2,4.5,z+2,c),b(x,4.5,z,x+2,h,z+2,'glass'),
                  b(x-.125,h,z-.125,x+2.125,h+.5,z+2.125,'edge')])
    a.extend([b(9.25,0,5,15,3.75,11,'green'),b(9.25,3.75,5,15,4.25,11,'mint'),
              b(10,4.25,5.75,14.25,5.75,10.25,'glass'), b(11,5.75,7,13.25,9.25,9,'glass'),
              b(10.75,9.25,6.75,13.5,9.75,9.25,'edge'),b(11,9.75,7,13.25,10.5,9,'rust')])
    for y in (1,2,3):a.append(b(10,y,4.875,11,y+.25,5,'cream'))
    return a

def globe():
    # Project each face consistently across the stepped sphere. Use the same axis for the brass ring.
    tilt=('z',22.5,[8,8.5,8])
    a=[Box([4,0,4],[12,1,12],'wood'),Box([5,1,5],[11,1.5,11],'wood'),
       b(6,1.5,7.5,7,3,8.5,'brass',rot=tilt)]
    for y,h,r,inner,edge in ((3.5,1,2,1,1.5),(4.5,1,3.5,2,2),(5.5,1.5,4.5,2,2.25),
                             (7,3,5,2,2.5),(10,1.5,4.5,2,2.25),(11.5,1,3.5,2,2),(12.5,1,2,1,1.5)):
        strips=[(-inner,inner,r)]
        for side in (-1,1):
            spans=[(inner,r,edge)] if r<=3.5 else [(inner,r-1,r-1),(r-1,r,edge)]
            for left,right,depth in spans:
                strips.append((left,right,depth) if side==1 else (-right,-left,depth))
        for left,right,depth in strips:
            x,X,z,Z=8+left,8+right,8-depth,8+depth
            def coords(i,j):return [round(n*1.6,2) for n in (i,13.5-y-h,j,13.5-y)]
            cap='school_glass' if r==2 else 'school_ocean'
            a.append(Box([x,y,z],[X,y+h,Z],'globe',faces={'up':cap,'down':cap},rot=tilt,
                         uv={'north':coords(13-X,13-x),'south':coords(x-3,X-3),
                             'west':coords(z-3,Z-3),'east':coords(13-Z,13-z)}))
    for x in (1.5,14):
        a.append(b(x,3.5,7.5,x+.5,13.5,8.5,'brass',rot=tilt))
    for x in (2,12):
        for y in (3.5,13):a.append(b(x,y,7.5,x+2,y+.5,8.5,'brass',rot=tilt))
    for y in (3,13.5):
        a.append(b(4,y,7.5,12,y+.5,8.5,'brass',rot=tilt))
    return a

def books():
    a=[]
    for i,(x,z,c) in enumerate([(2.5,3,'cover'),(2,3.5,'blue'),(3,3,'green')]):
        y=2*i
        a.extend([b(x,y,z,x+11,y+.25,z+9,c),b(x,y+.25,z,x+11,y+1.75,z+.75,c),
                  b(x+.25,y+.25,z+.75,x+10.75,y+1.75,z+8.75,'cream'),
                  b(x,y+1.75,z,x+11,y+2,z+9,c),b(x+2,y+.5,z-.125,x+3,y+1.5,z,'brass'),
                  b(x+4,y+.75,z-.125,x+9,y+1.25,z,'paper')])
    a.extend([b(5,6,6,12,6.125,8,'paper'),b(6,6.125,6.75,11,6.25,7.25,'steel')])
    return a

def generate(g):
    art=textures()
    for name,im in art.items():
        key='school_'+name
        g.DEFAULT_TEX[key]=g.NS+key
        im.save(g.TEX_DIR/(key+'.png'))
    globe_map=globe_texture()
    globe_map.save(g.TEX_DIR/'globe_map.png')
    for key,parts,tex in [('school_desk',desk(),'beech'),('teacher_desk',teacher(),'rust'),
                          ('school_chair',chair(),'beech'),('school_bag',bag(),'orange'),
                          ('open_textbook',textbook(),'paper'),('lab_glassware',lab(),'glass'),
                          ('book_stack',books(),'green')]:
        g.write_model(key,parts,'school_'+tex)
    g.write_model('globe',globe(),'globe')
    for on in (False,True):
        suffix='_on' if on else ''
        g.write_model('school_bell'+suffix,bell(on),'school_red','cutout',DISPLAY_WALL)
        g.write_model('microscope'+suffix,microscope(on),'school_steel')
    parts=locker()
    lo=clip(parts,1,0,16,0,continuous_y=True)
    hi=clip(parts,1,16,32,16,continuous_y=True)
    g.write_model('school_locker_lower',lo,'school_ocean')
    g.write_model('school_locker_upper',hi,'school_ocean')
    g.write_model('school_locker_item',lo+[v.shifted(dy=16) for v in hi],'school_ocean','cutout',DISPLAY_TALL)
    for blank in (False,True):
        parts=board(blank)
        left=clip(parts,0,0,16,0,continuous_x=True)
        right=clip(parts,0,16,32,16,continuous_x=True)
        suffix='_blank' if blank else ''
        g.write_model('chalkboard_foot'+suffix,left,'school_green')
        g.write_model('chalkboard_head'+suffix,right,'school_green')
        if not blank:
            g.write_model('chalkboard_item',[v.shifted(dx=-8) for v in left]+[v.shifted(dx=8) for v in right],
                          'school_green','cutout',DISPLAY_WIDE)
    return 18

if __name__=='__main__':
    import generate_furniture
    generate(generate_furniture)
