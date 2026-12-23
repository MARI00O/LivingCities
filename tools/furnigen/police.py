"""Police furniture. Dimensions are in sixteenths of one block, small props include their stand."""
from PIL import Image, ImageDraw
from cafe import surface
from generate_furniture import Box, DISPLAY_WALL, DISPLAY_WIDE, clip

COLORS = dict(navy='192d48', enamel='2d5384', blue='3876b0', edge='6398bb', gold='efac48',
              white='e1e9ee', dark='18212d', rubber='323e50', steel='8296a8', silver='bdcfd5',
              cyan='55e9dd', red='cd3f37', amber='fa7930', paper='ffefd4', kraft='ba7844', tan='e0a75c')

def badge(im,x,y):
    d=ImageDraw.Draw(im)
    d.polygon([(x,y),(x+12,y),(x+11,y+8),(x+6,y+12),(x+1,y+8)],'#ffbf59')
    d.polygon([(x+1,y+1),(x+11,y+1),(x+10,y+7),(x+6,y+10),(x+2,y+7)],'#245793')
    for j,row in enumerate(('0001000','0011100','1111111','0111110','0011100','0110110')):
        for i,k in enumerate(row):
            if k=='1':d.point((x+3+i,y+2+j),'#fff4bf')
    return im

def art():
    out={name:surface('pd_'+name,c,spread=3) for name,c in COLORS.items()}
    out['shield']=badge(surface('pd_shield',COLORS['enamel']),1,1)
    im=surface('pin','b87950',64,13)
    d=ImageDraw.Draw(im)
    for x,y,w,h,c in [(2,3,13,12,'#fcf3dc'),(5,20,10,9,'#fadb8d'),(22,5,21,16,'#f5edcb'),
                      (49,2,11,11,'#ebf2ed'),(47,20,14,9,'#e1edf0'),(29,24,8,6,'#ffe36f')]:
        d.rectangle((x+1,y+1,x+w,y+h),'#915939')
        d.rectangle((x,y,x+w-1,y+h-1),c)
        for i in range(y+2,y+h-1,2):d.line((x+2,i,x+w-3,i),'#817464')
    d.rectangle((23,6,41,19),'#b6c4a0')
    for x in (26,31,34,39):d.line((x,6,x,19),'#fcf5dd')
    for y in (8,12,16):d.line((23,y,41,y),'#fcf5dd')
    d.line([(24,18),(33,11),(36,12),(41,7)],'#638ea3',2)
    for x,y in [(3,5),(50,3)]:
        d.rectangle((x,y,x+8,y+7),'#548099')
        d.rectangle((x+3,y+1,x+5,y+4),'#212d3f')
        d.rectangle((x+1,y+5,x+7,y+7),'#212d3f')
    pins=[(9,4),(27,13),(10,21),(33,24),(38,9),(54,3),(53,21),(27,13)]
    d.line(pins,'#a22f2f')
    for x,y in pins:
        d.rectangle((x-1,y-1,x+1,y+1),'#8f3534')
        d.rectangle((x-1,y-1,x,y),'#ff6653')
        d.point((x-1,y-1),'#fff0cc')
    out['leads']=im
    im=surface('screen','102e47',64,2)
    d=ImageDraw.Draw(im)
    d.rectangle((0,0,63,3),'#3176a0')
    d.line((2,1,16,1),'#9bdded')
    for x in (57,60,62):d.point((x,1),'#ffcd68')
    for i in range(5):
        for j in range(3):
            x=2+i*8
            y=6+j*8
            d.rectangle((x,y,x+6,y+6),'#295973')
            d.rectangle((x+1,y+1,x+4,y+3),'#386b83')
    d.line([(4,29),(12,23),(24,21),(32,12),(42,8)],'#3ab5cd',2)
    d.line([(9,7),(9,13),(25,13),(25,21),(33,21),(33,26)],'#f5cd64')
    for x,y,c in [(9,7,'#6effdf'),(33,26,'#ff815e')]:
        d.rectangle((x-2,y-2,x+2,y+2),c)
        d.point((x,y),'#152935')
    for j in range(4):
        y=6+j*6
        d.rectangle((45,y,47,y+2),'#ffbc64' if j==2 else '#60e1c7')
        d.line((50,y,61-j,y),'#c3edf7')
        d.line((50,y+2,57-j,y+2),'#528caf')
    out['map']=im
    im=surface('keys','1a2433',32,3)
    d=ImageDraw.Draw(im)
    for j in range(4):
        for i in range(10):
            if j==3 and 2<=i<=6:continue
            x,y=i*3+1,j*4
            d.rectangle((x,y,x+1,y+2),'#63798a' if (i,j)!=(9,2) else '#e9ac45')
    d.rectangle((7,12,20,14),'#627285')
    out['keys']=im
    im=surface('label','fff0d4')
    d=ImageDraw.Draw(im)
    d.rectangle((0,0,15,2),'#c3362c')
    for x in (1,2,4,6,7,9,12,14):d.line((x,5,x,11),'#243243')
    d.line((2,13,11,13),'#8a8a82')
    out['barcode']=im
    im=surface('vent','2b4770')
    d=ImageDraw.Draw(im)
    for y in (1,6,11):
        d.rectangle((0,y,15,y+2),'#131f37')
        d.line((0,y+3,15,y+3),'#517da1')
    out['slats']=im
    im=surface('report','ffefd4')
    d=ImageDraw.Draw(im)
    d.rectangle((1,1,6,6),'#5f7c8e')
    for y in (2,4,6,9,11,13):d.line((8 if y<9 else 2,y,13,y),'#4a4952')
    d.rectangle((9,10,14,14),outline='#be4132')
    out['report']=im.transpose(Image.Transpose.ROTATE_180)  # +Z is the back of the folder
    im=surface('channel','58d9bb',16,3)
    d=ImageDraw.Draw(im)
    for x in range(3):d.line((1+2*x,6,1+2*x,5-x*2),'#193f4a')
    d.rectangle((8,1,10,6),outline='#193f4a')
    d.line([(12,1),(14,1),(14,6),(12,6)],'#193f4a')
    d.line((12,3,14,3),'#193f4a')
    out['channel']=im
    return out

def b(x,y,z,X,Y,Z,t,**kw):
    return Box((x,y,z),(X,Y,Z),'pd_'+t,**kw)

def counter():
    return [b(1,0,1.5,15,1,14.5,'dark'),b(0,1,1,16,14,15,'navy'),
            b(0,14,0,16,14.5,16,'steel'),b(0,14.5,0,16,16,16,'white'),
            b(0,2,.75,16,10.5,1,'enamel'),b(0,11,.75,16,12,1,'gold'),
            b(0,12,.75,16,13.5,1,'blue'),b(.75,2,.625,1.25,10.5,.75,'blue'),
            b(14.75,2,.625,15.25,10.5,.75,'blue')]

def board():
    return [b(.5,1.5,15,31.5,14.5,16,'kraft',faces={'north':'pd_leads'},uv={'north':[0,0,16,8]}),
            b(0,1,14.5,32,1.5,16,'navy'),b(0,14.5,14.5,32,15,16,'steel'),
            b(0,1.5,14.5,.5,14.5,16,'steel'),b(31.5,1.5,14.5,32,14.5,16,'steel'),
            b(3,.75,13.5,14,1,16,'silver'),b(4,1,13.75,7,1.375,14.125,'red'),
            b(7.5,1,13.75,10,1.375,14.125,'dark')]

def terminal(on):
    a=[b(5,0,8.5,11,.5,12.5,'rubber'),b(7,.5,10,9,3,11.5,'steel'),
       b(2,3,9.5,14,10,11.125,'dark'),b(3,3.5,11.125,13,9.5,11.5,'rubber'),
       b(2.5,3.75,9.4,13.5,9.5,9.5,'map' if on else 'rubber',uv={'north':[0,0,16,8]},
         glow=('north',) if on else ()),
       b(2.5,3.25,9.4,3.125,3.5,9.5,'cyan' if on else 'amber'),
       b(7.25,3.25,9.4,8.75,3.5,9.5,'silver'),b(4.5,0,3.25,12.5,.375,6.25,'dark'),
       b(4.75,.375,3.4,12.25,.625,6.125,'keys',uv={'up':[0,0,16,8]}),
       b(2.125,0,3.5,3.625,.5,5.875,'rubber'),b(2.625,.5,4.75,3.125,.7,5.375,'dark'),
       b(8,0,6.25,8.25,.2,8.5,'dark')]
    return a

def camera(on):
    return [b(6.5,7.25,15.25,9.5,10.5,16,'steel'),b(7.5,8,12.5,8.5,9,15.25,'rubber'),
            b(7.25,9,12,8.75,9.5,13.5,'dark'),b(6.25,9.5,10.25,9.75,12.5,15,'white'),
            b(6,12.5,9.25,10,13,15,'silver'),b(6.375,9.625,10,9.625,12.375,10.25,'dark'),
            b(7,10.125,9.5,9,12,10,'steel'),b(7.25,10.375,9.125,8.75,11.75,9.5,'navy'),
            b(7.5,10.5,9,8.5,11.5,9.125,'blue' if on else 'dark'),
            b(7.625,11,8.94,8,11.375,9,'white'),b(6.5,9.875,9.875,6.875,10.25,10,'red' if on else 'rubber',
              glow=('north',) if on else ())]

def radio(on):
    a=[b(6.5,0,6.5,9.5,.625,9.5,'rubber'),b(6.625,.625,6.75,9.375,1,9.25,'dark'),
       b(7,1,7.25,9,3.75,8.75,'navy'),b(7.125,3.75,7.5,7.5,5.5,8,'dark'),
       b(8.25,3.75,7.625,8.75,4.125,8.25,'rubber'),
       b(7.25,2.625,7.125,8.75,3.375,7.25,'channel' if on else 'rubber',uv={'north':[0,0,16,8]},glow=('north',) if on else ()),
       b(6.875,2.375,7.625,7,3.25,8.375,'amber'),
       b(7.75,.125,6.42,8.25,.375,6.5,'cyan' if on else 'red')]
    for y in (1.375,1.75,2.125):a.append(b(7.25,y,7.125,8.75,y+.17,7.25,'dark'))
    return a

def cuffs():
    a=[]
    for x in (5,8.75):
        a.extend([b(x,0,7.5,x+.375,.36,8.5,'steel'),b(x+1.875,0,7.5,x+2.25,.36,8.5,'steel')])
        for z,corner in ((6.875,7.125),(8.75,8.5)):
            a.append(b(x+.625,0,z,x+1.625,.4,z+.375,'silver'))
            for off in (.25,1.625):
                a.append(b(x+off,0,corner,x+off+.375,.4,corner+.375,'steel'))
    # Housings, flush pins and a short articulated link between the two cuffs.
    for x in (7.25,8.375):
        a.append(b(x,0,7.625,x+.375,.45,8.375,'rubber'))
        a.append(b(x+.09,.45,7.875,x+.28,.5,8.125,'silver'))
    for z in (7.75,8.125):a.append(b(7.625,.09,z,8.375,.275,z+.125,'steel'))
    for x in (7.625,8.25):a.append(b(x,.09,7.875,x+.125,.275,8.125,'silver'))
    return a

def evidence():
    return [b(4.25,0,5.25,11.75,4,10.75,'kraft'), b(4,4,5,12,4.875,11,'tan'),
            b(5.25,1,5.125,8.25,3.25,5.25,'barcode',fit=('north',)),
            b(9.25,3,5.1,10.375,4,5.25,'red'),b(9.25,4,4.94,10.375,4.875,5,'red'),
            b(9.25,4.875,5,10.375,5,11,'red'),b(6,4.875,6.875,8.25,4.95,9,'paper'),
            b(8.75,1,5.16,11,1.5,5.25,'dark')]

def folder():
    return [b(5,0,5.625,11,.25,10.125,'kraft'),b(5.25,.25,5.75,10.75,.55,10,'paper'),
            b(5,.55,5.625,11,.6875,10.125,'tan'),b(9,.55,10.125,10.75,.6875,10.5,'gold'),
            b(5.625,.6875,6.125,10.5,.75,9.625,'report',fit=('up',)),
            b(7.5,.75,9.25,8.5,.875,9.875,'steel')]

def generate(g):
    for name,im in art().items():
        key='pd_'+name
        g.DEFAULT_TEX[key]=g.NS+key
        im.save(g.TEX_DIR/(key+'.png'))
    for key,parts,tex in [('police_counter',counter(),'enamel'),('handcuffs',cuffs(),'steel'),
                          ('case_files',folder(),'tan'),('evidence_box',evidence(),'kraft')]:
        g.write_model(key,parts,'pd_'+tex)
    for on in (False,True):
        suffix='_on' if on else ''
        g.write_model('police_camera'+suffix,camera(on),'pd_white','cutout',DISPLAY_WALL)
        g.write_model('police_terminal'+suffix,terminal(on),'pd_dark')
        g.write_model('patrol_radio'+suffix,radio(on),'pd_navy')
    import riverside
    lockers = riverside.generate()
    parts=board()
    left=clip(parts,0,0,16,0,continuous_x=True)
    right=clip(parts,0,16,32,16,continuous_x=True)
    g.write_model('case_board_foot',left,'pd_kraft')
    g.write_model('case_board_head',right,'pd_kraft')
    g.write_model('case_board_item',[v.shifted(dx=-8) for v in left]+[v.shifted(dx=8) for v in right],
                  'pd_kraft','cutout',DISPLAY_WIDE)
    return 13 + lockers

if __name__=='__main__':
    import generate_furniture
    generate(generate_furniture)
