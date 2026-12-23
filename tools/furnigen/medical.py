"""Living Cities R20. Original hospital equipment, pharmacy packaging and animated bedside display."""
from PIL import Image, ImageDraw
from cafe import surface
from generate_furniture import Box, FACES, shop_pane, clip, DISPLAY_WALL, DISPLAY_WIDE, DISPLAY_TALL

COLORS = dict(enamel="e5eeed", porcelain="fcfaf0", alloy="9eb6c5", shadow="526880", graphite="24344a",
              jade="177976", mint="62cdc1", aqua="40c8ee", leaf="159961", lime="85e267", coral="ed6250",
              ochre="ffb63d", amber="9c492c", linen="cedde1", pool="488ac7", indigo="295585")
LABELS = ["128983","366ebe","ef724f","8964b3","edaa35","16a971","d95181","427bb1"]

def plus(d,x,y,w,c):
    d.rectangle((x-w,y-3*w,x+w,y+3*w),c)
    d.rectangle((x-3*w,y-w,x+3*w,y+w),c)

def atlas():
    im=Image.new("RGBA",(64,64))
    d=ImageDraw.Draw(im)
    for i,c in enumerate(LABELS*2):
        x,y=i%4*16,i//4*16
        fg="#"+c
        dark="#254359"
        white="#fffdf3"
        d.rectangle((x,y,x+15,y+15),white)
        d.rectangle((x,y,x+15,y+1),fg)
        d.rectangle((x,y+14,x+15,y+15),fg)
        d.line((x,y+2,x,y+13),"#d0e0df")
        d.line((x+15,y+2,x+15,y+13),"#adc3cd")
        if i>=8:
            d.rectangle((x+1,y+2,x+14,y+11),fg)
            plus(d,x+7,y+6,1,white)
            d.line((x+3,y+12,x+11,y+12),dark)
        elif i%3==0:
            plus(d,x+5,y+7,1,fg)
            for k in (4,6,9,10):
                d.line((x+10,y+k,x+12+k%2,y+k),dark)
            d.line((x+2,y+12,x+9,y+12),fg)
        else:
            d.rectangle((x+1,y+2,x+4,y+13),fg)
            for n in (4,5,8,10):
                d.line((x+6,y+n,x+(13 if n%4==0 else 10),y+n),dark if n<6 else fg)
            if i%2:d.rectangle((x+10,y+9,x+13,y+12),fg)
    return im

def monitor():
    # A single 16-frame sprite, no block entity ticker or per-frame network traffic.
    im=Image.new("RGBA",(32,32*16),"#0d2132")
    d=ImageDraw.Draw(im)
    for i in range(16):
        y=i*32
        for n in range(0,32,4):
            d.line((n,y,n,y+31),"#163247")
            d.line((0,y+n,31,y+n),"#163247")
        for wave,hue,base in (([0,0,-1,0,0,1,-7,4,0,0,-2,-1,0,0,0,0],"#7aff80",9),
                              ([0,0,-1,-3,-4,-4,-2,-2,-1,-1,0,0,0,0,0,0],"#5fecff",21)):
            for x in range(19):
                k=(x+i+5)%16
                d.line((x,y+base+wave[k],x+1,y+base+wave[(k+1)%16]),hue)
        for x,t,c,r in [(22,"111001001001001","#88ff85",5),(27,"010110010010111","#88ff85",5),
                        (22,"111101111001111","#6febff",17),(27,"111101111101111","#6febff",17)]:
            for a,k in enumerate(t):
                if k=="1":d.rectangle((x+a%3,y+r+a//3*2,x+a%3,y+r+a//3*2+1),c)
        for x in range(2,31,5):
            d.rectangle((x,y+29,x+2,y+30),"#fdc84d" if x<12 else "#5c8ca1")
        d.rectangle((22,y+1,28,y+2),"#f5686c" if i in (0,1) else "#347d79")
    return im

def radiograph():
    im=Image.new("RGBA",(32,32),"#12263a")
    d=ImageDraw.Draw(im)
    d.rectangle((1,1,30,30),"#81abc1")
    d.rectangle((2,2,29,29),"#355778")
    d.ellipse((4,5,27,27),"#173953")
    for x in (4,21):
        d.rectangle((x,4,x+6,6),"#a9d8e6")
        d.rectangle((x+1,6,x+4,7),"#6686a4")
    for n in range(4,28,2):
        d.rectangle((14,n,17,n),"#b9deea")
        d.rectangle((15,n+1,16,n+1),"#769fb4")
    for flip in (False,True):
        for i in range(6):
            y=7+3*i
            x=7-max(0,min(i,3))+max(0,i-3)
            pts=[(13,y),(10,y),(x,y+2),(x,y+3),(10,y+5),(12,y+5)]
            d.line([(31-u if flip else u,v) for u,v in pts],"#b8edf1",width=1)
    d.rectangle((25,3,28,3),"#f3ffff")
    d.line((3,27,8,27),"#83c2e6")
    return im

def textures():
    art={k:surface('clinic_'+k,c,spread=3 if k!='linen' else 7) for k,c in COLORS.items()}
    for k in ('alloy','shadow','graphite','enamel'):
        d=ImageDraw.Draw(art[k])
        for x in (2,3,12):
            d.line((x,0,x,15),'#'+{'alloy':'b7cdd5','shadow':'5c7489','graphite':'2b3c53','enamel':'edf5f2'}[k])
    im=surface('quilt','4286ba',32,6)
    d=ImageDraw.Draw(im)
    for y in range(32):
        for x in (2,6,25,29):
            d.point((x+(y//7+x)%2,y),'#3576ae')
    for y in (3,5,26,28):
        d.line((0,y,31,y),'#99d6dc')
    art['quilt']=im
    im=surface('iv','bceff2',16,4)
    d=ImageDraw.Draw(im)
    d.rectangle((1,6,14,14),'#54c8e3')
    d.rectangle((2,7,3,12),'#d0ffff')
    d.rectangle((4,2,11,8),'#fcfcf6')
    d.line((5,3,10,3),'#278681')
    for y in (5,7):d.line((5,y,8, y),'#45728a')
    for y in range(4,15,2):d.line((12,y,13,y),'#45728a')
    art['saline']=im
    im=surface('glass','192b3d',16,2)
    d=ImageDraw.Draw(im)
    for k in (5,6,10,22):d.line((k,0,k-16,16),'#233b50')
    art['standby']=im
    art['trace']=monitor()
    art['film']=radiograph()
    art['boxes']=atlas()
    im=surface('cross','13815c',16,3)
    plus(ImageDraw.Draw(im),8,8,2,"#f8ffed")
    art['mark']=im
    im=surface('label','233d53',32,2)
    d=ImageDraw.Draw(im)
    for x in (2,13,24):
        d.rectangle((x,5,x+6,26),'#fcf5dd')
        d.rectangle((x,5,x+6,11),'#f7b348')
        for i in (1,3,4):
            d.line((x+i,15,x+i,20+(i%2)*2),'#36485a')
    art['tags']=im
    return art

def sprites():
    palette=dict(x='172938',s='426277',h='8daabe',t='c5d9d9',w='fff9e6',g='139165',d='096057',l='5dd296',a='ffb742',r='cc8042')
    for name,pixels in [('bandage', """
......xxxx......
....xxwwwwxx....
...xwwttttwwx...
..xwtthhhhttwx..
..xwthxxxxhtwx..
..xwthx..xhtwx..
..xwtthxxhwtwx..
..xswwttttwwsx..
..xhsswwwwsshx..
..xthhsssshhwx..
..xwttthhttwtxx.
...xwwwttwwtwtx.
....xxwwwwthhtx.
......xxxxhttwx.
..........xxxx..
"""),('first_aid_kit',"""
.....xxxxxx.....
....xhhhhhhx....
....xhxxxxhx....
..xxxxxxxxxxxx..
.xllllllllllllx.
.xlgagwwwggagdx.
.xlghgwwwgghgdx.
.xlgwwwwwwwggdx.
.xlgwwwwwwwggdx.
.xlgwwwwwwwggdx.
.xlgggwwwggggdx.
.xlgggwwwggggdx.
.xddddddddddddx.
..xxxxxxxxxxxx..
""")]:
        im=Image.new('RGBA',(16,16))
        rows=pixels.strip().splitlines()
        for y,row in enumerate(rows):
            assert len(row)==16,row
            for x,c in enumerate(row):
                if c!='.':im.putpixel((x,y+(16-len(rows))//2),tuple(bytes.fromhex(palette[c]))+(255,))
        yield name,im

def b(x,y,z,X,Y,Z,t,front=None,on=False,**kw):
    if front:
        kw.update(faces={'north':'clinic_'+front},fit=('north',))
    if on:kw['glow']=('north',)
    return Box((x,y,z),(X,Y,Z),'clinic_'+t,**kw)

def wheels(xs,zs):
    return [box for x in xs for z in zs for box in (
        b(x-1,0,z-.75,x+1,1.5,z+.75,'graphite'),
        b(x-.5,1.5,z-.5,x+.5,2.25,z+.5,'alloy'),
        b(x-.45,.45,z-.9,x+.45,1.1,z-.75,'alloy'))]

def bed():
    a=wheels((2,14),(3,29))
    a.extend([b(1,2.25,1,15,3.5,31,'shadow'),b(0,3.5,.75,16,4.5,31.25,'enamel'),
              b(.75,4.5,1,15.25,7.5,31,'linen'),b(2.5,7.5,2,13.5,9,8,'porcelain'),
              b(.25,7.5,10,15.75,9,30.5,'pool',faces={'up':'clinic_quilt'},fit=('up',)),
              b(.25,9,10,15.75,9.5,12,'enamel')])
    for z,h in ((0,13),(31.25,10.5)):
        a += [b(.25,3.5,z,15.75,h-1,z+(.75 if not z else .5),'enamel'), b(.25,h-1,z,15.75,h,z+.75,'jade')]
    # Footboard controls. The south face points outwards when the head is to the north.
    a += [b(4,5,31.75,12,8.5,31.875,'indigo'),b(4.5,5.5,31.875,8.5,8,32,'graphite'),
          b(9,6.25,31.875,10,7.25,32,'mint'),b(10.5,6.25,31.875,11.5,7.25,32,'ochre')]
    for x in (0,15.25):
        a.extend([b(x,4.5,z,x+.75,10.5,z+.8,'alloy') for z in (4,8.5)])
        a.append(b(x,10.5,3,x+.75,11.5,10,'jade'))
    return a


def stand():
    a=[b(2,1.5,7,14,2.5,9,'shadow'),b(7,1.5,2,9,2.5,7,'shadow'),b(7,1.5,9,9,2.5,14,'shadow'),
       b(7,2.5,7,9,4,9,'jade'),b(7.5,4,7.5,8.5,16,8.5,'alloy'),b(7,16,7,9,17.5,9,'jade'),
       b(7.5,17.5,7.5,8.5,30.5,8.5,'alloy'),b(2,30.5,7.5,14,31.25,8.5,'shadow'),
       b(2,31.25,7.5,3,32,8.5,'jade'),b(13,31.25,7.5,14,32,8.5,'jade'),
       b(3.75,29,7.75,4.25,30.5,8.25,'shadow'),b(2,28.5,7.5,6,29,8.5,'enamel'),
       b(1.75,22,6.75,6.25,28.5,9.25,'mint','saline'),b(3.5,21,7.5,4.5,22,8.5,'enamel'),
       b(3.75,19,7.75,4.25,21,8.25,'aqua'),b(3.375,17.5,7.375,4.625,19,8.625,'shadow'),
       b(3.75,11,7.75,4.25,17.5,8.25,'mint'),b(3.75,10.5,7.75,7.5,11,8.25,'mint'),
       b(10.75,28.5,7.75,11.25,30.5,8.25,'shadow'), b(9.5,24,7,12.5,28.5,9,'linen','saline'),
       b(10.5,23,7.5,11.5,24,8.5,'jade')]
    for x,z in [(3,8),(13,8),(8,3),(8,13)]:
        a.append(b(x-.75,0,z-.75,x+.75,1.5,z+.75,'graphite'))
    return a

def device(xray,on):
    a=[b(3,0,4,13,1,13,'shadow'),b(5,1,8,11,2,11,'alloy')]
    if xray:
        return a+[b(1,2,8,15,16,11,'enamel'), b(2,3,7.75,14,15,8,'graphite','film' if on else 'standby',on),
                  b(5,14.75,7.375,11,15.75,7.75,'shadow'),b(12,2.25,7.75,13.5,2.75,8,'mint' if on else 'jade')]
    a += [b(5,2,8,11,3,11,'jade'), b(1,3,4,15,13,11.5,'enamel'),
          b(2,3.8,3.75,12.5,12.2,4,'graphite'), b(2.5,4.3,3.625,12,11.7,3.75,'shadow','trace' if on else 'standby',on),
          b(13,4,3.5,14,5.25,4,'mint' if on else 'shadow'),b(5,14.5,7,11,15.25,8,'jade')]
    for x in (5,10):a.append(b(x,13,7,x+1,14.5,8,'alloy'))
    for i,c in enumerate(('shadow','ochre','jade','coral')):
        a.append(b(13,6.5+i*1.35,3.75,14,7.25+i*1.35,4,c))
    for z in (6,7.2,8.4,9.6):
        a.append(b(15,6,z,15.125,10,z+.5,'shadow'))
    return a

def locker():
    a=wheels((2,14),(3,13))
    a+= [b(1,2.25,2,15,15,15,'enamel'),b(.5,15,1,15.5,16,15.5,'mint')]
    for y,h,c in [(2.75,7,'jade'),(10.25,4.25,'mint')]:
        a.extend([b(1.5,y,1.375,14.5,y+h,2,c),b(6,y+h-1.6,.875,10,y+h-.8,1.375,'porcelain')])
    return a

def pack(x,y,z,w,h,d,i):
    u,v=4*(i%4),4*(i//4)
    return b(x,y,z,x+w,y+h,z+d,'porcelain', faces={k:'clinic_boxes' for k in ('north','south')},
             uv={k:[u,v,u+4,v+4] for k in ('north','south')})

def flask(x,y,z,i,h=4):
    return [b(x,y,z,x+2.5,y+h-1,z+2.5,'amber' if i%2 else 'porcelain'),
            b(x+.25,y+h-1,z+.25,x+2.25,y+h,z+2.25,'enamel' if i%2 else 'jade'),
            pack(x+.125,y+.375,z-.125,2.25,h-1.75,.125,8+i%8)]

def cart():
    a=wheels((2.5,13.5),(3,13))
    a+=[b(1,2.25,2,15,3.25,14,'shadow'),b(1,11,2,15,12,14,'enamel'),
        b(2,6.75,3,14,11,13,'jade'),b(5,9,2.25,11,9.75,3,'porcelain'),
        b(5.5,7.375,2.75,10.5,8.5,3,'alloy'), b(1,12,12,15,13,13,'shadow')]
    for x in (1,14):
        for z in (2,13):a.append(b(x,3.25,z,x+1,11,z+1,'alloy'))
        a.append(b(x,12,3,x+1,13,12,'shadow'))
    a+= [pack(3,3.25,3,4.5,3,5,0),pack(8,3.25,4,5,2.5,4,2),
         pack(3,12,7,4,3.25,4,1),pack(3,12,4,4,1.75,2.75,10)]
    return a+flask(8,12,8,1)+flask(11,12,7,2,3.5)

def stock(y,seed,compact=False):
    a=[]
    for i in range(4):
        x=1.5+i*3.35
        n=(seed+i*3)%8
        h=(3 if compact else 4)+(i+seed)%3*.5
        z=(3 if compact else 6)+((seed+i)%3)*.65
        if n in (1,6):a+=flask(x,y,z,n,h)
        else:a.append(pack(x,y,z,2.95,h,3.5,n))
        if not compact:a.append(pack(x,y,11.5,2.95,5.5,3,n+8))
        elif i%2==0:a.append(pack(x,y,9,3,3.75,4,n+8))
    return a

def shelf():
    a=[b(0,0,5,16,2,16,'jade'),b(.75,2,15,15.25,30,16,'linen'),b(0,30,5,16,32,16,'jade')]
    for x in (0,15.25):a.append(b(x,2,5,x+.75,30,16,'enamel'))
    for i,y in enumerate((2,9,16,23)):
        a+=[b(.75,y,5.25,15.25,y+1,15,'enamel'),b(.75,y,5,15.25,y+1,5.25,'graphite','tags')]
        a+=stock(y+1,(i*2+1)%8)
    return a

def counter(case):
    a=[b(.5,0,.5,15.5,1,15.5,'shadow'),b(0,1,0,16,3,16,'jade')]
    if not case:
        return a+[b(0,3,.5,16,14,16,'enamel'),b(0,14,0,16,15,16,'mint'),
                  b(0,15,0,16,16,16,'porcelain'),b(4,4.5,.25,12,12.5,.5,'jade','mark')]
    for x in (0,15):
        for z in (0,15):a.append(b(x,3,z,x+1,15,z+1,'enamel'))
    a += [b(0,15,0,16,15.5,16,'enamel'), b(0,15.5,0,16,16,16,'mint'),
          b(1,8.75,1,15,9.5,15,'alloy'),b(1,3,15,15,15,16,'linen')]
    for face,f,t in [('north',[1,3,.25],[15,15,.5]),('west',[.25,3,1],[.5,15,15]),('east',[15.5,3,1],[15.75,15,15])]:
        a.append(shop_pane(f,t,face))
    return a+stock(3,0,True)+stock(9.5,5,True)

def sign(on):
    a=[]
    for z,Z,c,pad in [(13.5,16,'jade',0),(13,13.5,'lime' if on else 'leaf',.625)]:
        u=5+pad
        for x,y,X,Y in [(1+pad,u,15-pad,16-u),(u,1+pad,16-u,u),(u,16-u,16-u,15-pad)]:
            a.append(b(x,y,z,X,Y,Z,c,on=on and pad!=0))
    return a

def generate(g):
    for name,im in textures().items():
        key='clinic_'+name
        g.DEFAULT_TEX[key]=g.NS+key
        im.save(g.TEX_DIR/(key+'.png'))
    (g.TEX_DIR/'clinic_trace.png.mcmeta').write_bytes(b'{"animation":{"frametime":1,"interpolate":false}}\n')
    for key,im in sprites():
        im.save(g.ASSETS/'textures/item'/(key+'.png'))
    for name,parts,tex in [('iv_stand',stand(),'alloy'),('pharmacy_shelf',shelf(),'jade'),('hospital_bed',bed(),'linen')]:
        horizontal=name=='hospital_bed'
        axis=2 if horizontal else 1
        lo=clip(parts,axis,0,16,0)
        hi=clip(parts,axis,16,32,16)
        g.write_model(name+('_head' if horizontal else '_lower'),lo,'clinic_'+tex)
        g.write_model(name+('_foot' if horizontal else '_upper'),hi,'clinic_'+tex)
        item=([a.shifted(dz=-8) for a in lo]+[a.shifted(dz=8) for a in hi] if horizontal
              else lo+[a.shifted(dy=16) for a in hi])
        g.write_model(name+'_item',item,'clinic_'+tex,'cutout',DISPLAY_WIDE if horizontal else DISPLAY_TALL)
    for name,parts in [('bedside_cabinet',locker()),('medical_cart',cart()),('pharmacy_counter',counter(False)),
                       ('medicine_case',counter(True))]:
        g.write_model(name,parts,'clinic_enamel','translucent' if name=='medicine_case' else 'cutout')
    for on in (False,True):
        suffix='_on' if on else ''
        for xray,name in [(True,'xray_viewer'),(False,'vital_monitor')]:
            g.write_model(name+suffix,device(xray,on),'clinic_enamel')
        g.write_model('pharmacy_sign'+suffix,sign(on),'clinic_jade','cutout',DISPLAY_WALL)
    return 19

if __name__=='__main__':
    import generate_furniture
    generate(generate_furniture)

