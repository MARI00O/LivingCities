"""Address municipal service bureau. All coordinates in sixteenths, front to the north."""
from PIL import Image, ImageDraw

import generate_furniture as g
import riverside_materials as mats
from riverside import C, cull_internal, fill, glyphs, line, rim, tint

P = 'cv_'
PAINT = dict(ink='20273b', navy='30466a', blue='436387', cream='e8d9ba', brass='ce9242', gold='efbd65',
             ox='8c313b', red='ba4551', teal='268982', leaf='79f1da', paper='faefcf', 
             apricot='e37e51', mint='75b6a2')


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


def kiosk(on):
    p=Part()
    b=p.b
    b(1,0,2,15,.75,15,'rubber')
    b(1.375,.75,2.25,14.625,1.375,14.75,'brass')
    b(1.75,1.375,2.625,14.25,2.5,14.375,'navy')
    b(3,2.5,5,13,16,13,'navy','crest','vents',back='hatch')
    for x in (3.125,12.25):
        b(x,2.5,4.625,x+.625,16,5,'blue','rail')
    b(2,16,3,14,18.75,13.375,'cream','printer','seam',back='seam')
    b(1.875,18.75,2.75,14.125,19.25,13.5,'brass')
    b(4,17,2,12,17.375,3,'ink')
    if on:
        b(5,17.375,.75,11,17.625,3,'paper',top='receipt')
    b(3,19.25,6,13,29,13,'navy',side='vents',back='housing')
    b(.875,19.75,3.125,15.125,29.75,6,'ink','monitor')
    for x in (.5,14.875):
        b(x,19.5,6,x+.625,30,9,'brass')
    b(1,29.75,3.125,15,30.75,6,'teal' if on else 'ox','ready' if on else 'standby')
    b(2,20.625,2.875,14,28.875,3.125,'navy','jobs_on' if on else 'jobs',glow=('north',))
    return p


def guide(on):
    p=Part()
    b=p.b
    b(1,0,3,15,.625,14,'ink')
    b(1.5,.625,3.5,14.5,1,13.5,'brass')
    b(5,1,7,11,6,12,'navy',side='seam',back='hatch')
    b(.5,2.25,4,15.5,14.75,7,'cream','monitor','seam',back='housing')
    b(1.25,3,3.75,14.75,14,4,'ink','map_on' if on else 'map',glow=('north',) if on else ())
    b(.75,14.75,4.25,15.25,15.25,6.75,'brass')
    b(6.5,1.25,6,9.5,2.25,7,'leaf' if on else 'ox')
    return p


def stamp(on):
    p=Part()
    b=p.b
    b(1,0,2,15,.625,14,'navy',top='pad')
    b(2,.625,2.75,10,.75,12.75,'cream',top='letter_on' if on else 'letter')
    b(10.75,.625,6,14.5,4.5,11,'blue',front='seam',top='pens')
    for x,z,h,k in ((11.25,7,9,'apricot'),(13,8,10,'teal'),(11.25,9,8,'red')):
        b(x,4.5,z,x+.75,h,z+.75,k)
        b(x,h,z,x+.75,h+.5,z+.75,'brass')
    b(2.5,.75,5,3.25,6.25,10,'brass','rail')
    b(8.75,.75,5,9.5,6.25,10,'brass','rail')
    b(3.25,5,5,8.75,6.25,10,'ox','seal')
    y=.75 if on else 3.25
    b(3.625,y,5.5,8.375,y+.5,9.5,'rubber')
    b(3.625,y+.5,5.5,8.375,y+1.25,9.5,'brass')
    b(5.25,y+1.25,6.75,6.75,5,8.25,'steel')
    b(5.25,6.25,6.75,6.75,y+6.125,8.25,'steel')
    b(4,y+6.125,5.5,8,y+7,9.5,'ox')
    b(3.625,y+7,5.125,8.375,y+8.5,9.875,'red','grip',top='button')
    return p


def archive():
    p=Part()
    b=p.b
    b(1,0,2.25,15,1,15,'ink')
    b(.5,1,2,15.5,1.75,15.25,'brass')
    b(.75,1.75,2.5,15.25,28.75,15,'navy',side='panel',back='back')
    for i in range(4):
        y=2+i*6.625
        b(1.125,y,1.75,14.875,y+6.25,2.5,'blue','file'+str(i))
        for x in (5,10):
            b(x,y+1,1,x+1,y+1.75,1.75,'brass')
        b(5,y+1,.375,11,y+1.75,1,'gold','rail')
    b(.5,28.75,1.875,15.5,29.25,15.25,'brass')
    b(.375,29.25,1.625,15.625,30,15.375,'cream',top='ash')
    return p


def desk():
    p=Part()
    b=p.b
    b(.5,0,2,15.5,1.5,14.75,'ink')
    b(0,1.5,1.5,16,2,15,'brass')
    b(0,2,1.5,16,14,15,'navy','flute','end',back='drawers')
    b(5.5,6.375,.875,10.5,10.25,1.5,'brass','badge')
    b(0,14,.5,16,14.5,15.5,'brass')
    b(0,14.5,0,16,16,16,'cream','seam',top='ash',side='seam')
    return p


def tray():
    p=Part()
    b=p.b
    for x in (1.375,13.875):
        b(x,0,2,x+.75,7.25,14.5,'brass')
    for n in range(2):
        y=n*3.5
        b(2.125,y,2,13.875,y+.5,14.5,'navy','rail')
        b(2.125,y+.5,13.75,13.875,y+3,14.5,'blue')
        b(2.5,y+.5,2.25,13.5,y+1.875,13.5,'paper','edges','edges')
        b(2.5,y+1.875,2,13.5,y+2.25,13.5,'mint' if n else 'apricot',top='folder'+str(n))
        if n:
            b(8,y+2.25,2.25,12.875,y+2.375,6.375,'paper',top='form')
        x=4 if n else 9
        b(x,y+1.875,1.375,x+3,y+2.25,2,'teal' if n else 'red')
    return p


def seat():
    p=Part()
    b=p.b
    for x in (1.5,12.75):
        b(x,0,1.5,x+1.75,.625,14,'rubber')
        b(x,.625,1.5,x+1.75,1.375,14,'steel')
        b(x,1.375,5.5,x+1.75,5.75,10,'navy','rail')
    b(1,5.75,2,15,6.75,13.875,'navy','edge')
    b(1.5,6.75,1.25,14.5,8.25,12.25,'teal','piping',top='seat')
    for x in (.5,14.5):
        b(x,6.75,3,x+1,10.25,4,'steel')
        b(x,10.25,2,x+1,11,12.25,'ink')
        b(x,6.75,12.25,x+1,13.5,14,'brass')
    b(1.5,7.5,13.25,14.5,15.5,14.75,'navy',back='reverse')
    b(1.5,9,12.25,14.5,15.75,13.25,'teal','cushion')
    return p


def sign():
    p=Part()
    b=p.b
    b(0,3,14.5,32,13,16,'navy','title',back='back')
    for y in (2.625,13):
        b(0,y,14.25,32,y+.375,16,'brass')
    return p




def save(key, im):
    g.DEFAULT_TEX[P+key]=g.NS+P+key
    im.save(g.TEX_DIR/(P+key+'.png'))


def sheet(k,w=16,h=16):
    im=Image.new('RGB',(w,h),C(PAINT.get(k,k)))
    return im,ImageDraw.Draw(im)


FONT={**glyphs,'Р':(6,5,6,4,4),'О':(2,5,5,5,2),'Т':(7,2,2,2,2),'М':(5,7,5,5,5),'А':(2,5,7,5,5),'Д':(3,5,5,7,5),'Е':(7,4,6,4,7),'С':(3,4,4,4,3)}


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
    for k in ('steel','rubber','ash'):
        g.DEFAULT_TEX[P+k]=g.NS+mats.NAMES[k]
    for k,c in PAINT.items():
        im,d=sheet(k)
        for y,n in ((0,18),(1,8),(3,3),(12,-4),(14,-11),(15,-17)):
            fill(d,0,y,15,y,tint(c,n))
        save(k,im)
    # Landmarks are visible both on the four buttons and on the matching desk badge.
    def mark(d,x,y,kind,c):
        if kind==0:
            for a,h in ((0,6),(4,10),(8,8)):
                fill(d,x+a,y+10-h,x+a+2,y+9,c)
                fill(d,x+a+1,y+11-h,x+a+1,y+12-h,'35456a')
            fill(d,x,y+10,x+10,y+10,c)
        if kind==1:
            fill(d,x+3,y,x+7,y+3,c)
            fill(d,x+4,y+1,x+6,y+2,'254961')
            fill(d,x,y+3,x+10,y+10,c)
            fill(d,x,y+6,x+10,y+6,'28496b')
            fill(d,x+4,y+6,x+6,y+7,'edac4a')
        if kind==2:
            d.polygon([(x,y+3),(x+5,y),(x+10,y+3)],fill=C(c))
            for a in (1,4,7):fill(d,x+a,y+5,x+a+1,y+8,c)
            fill(d,x,y+10,x+10,y+10,c)
        if kind==3:
            fill(d,x+4,y,x+6,y+10,c)
            fill(d,x,y+4,x+10,y+6,c)

    im,d=plate('navy',64,20)
    mark(d,5,4,0,'fdd481')
    fill(d,19,3,19,16,'7294b1')
    label(d,21,5,'А','ffedc1',2)
    for i,bits in enumerate(('001110','010010','010010','010010','010010','010010','100010','111111','100001','100001')):
        for j,bit in enumerate(bits):
            if bit=='1':fill(d,29+j,5+i,29+j,5+i,'ffedc1')
    label(d,37,5,'РЕС','ffedc1',2)
    studs(d,64,20)
    save('title',im)
    for k in ('badge','crest','button'):
        w,h={'badge':(18,14),'crest':(20,28),'button':(16,16)}[k]
        im,d=plate('red' if k=='button' else 'navy',w,h)
        rim(d,0,0,w-1,h-1,'fed586','a7713e')
        mark(d,(w-11)//2,(h-11)//2,1 if k=='crest' else 0,'ffdc8a' if k!='button' else 'ffecc5')
        if k=='crest':
            fill(d,3,22,16,22,'8096b4')
            for x in range(5,16,3):fill(d,x,24,x+1,24,'a7b6c4')
        save(k,im.transpose(Image.Transpose.ROTATE_180) if k=='button' else im)
    for on in (False,True):
        im,d=plate('ink',64,48)
        for i,col in enumerate(('376395','198579','a36a39','af4554')):
            x=2+31*(i%2)
            y=2+23*(i//2)
            fill(d,x,y,x+28,y+20,col)
            rim(d,x,y,x+28,y+20,tint(col,42),tint(col,-28))
            mark(d,x+9,y+3,i,'fff1c8')
            fill(d,x+6,y+16,x+22,y+17,'88fae8' if on else '27344f')
            if on:
                line(d,[(x+21,y+12),(x+22,y+13),(x+25,y+10)],'8ffff5')
        save('map_on' if on else 'map',im)
        im,d=plate('ink',32,24)
        fill(d,1,1,30,4,'249888' if on else '3f5a85')
        for x in (3,6,9):fill(d,x,2,x+1,2,'ffd779')
        if on:
            for i,c in enumerate(('eebb63','7be6d6','fd9768')):
                y=6+i*6
                fill(d,3,y,6,y+3,c)
                fill(d,9,y,24-i*3,y,'fff4cf')
                fill(d,9,y+2,15+i*3,y+2,'8daaba')
                line(d,[(26,y+1),(27,y+2),(29,y)],'86ffb7')
        else:
            mark(d,10,7,1,'fed88b')
            fill(d,7,20,23,20,'6be7db')
        save('jobs_on' if on else 'jobs',im)
        im,d=plate('teal' if on else 'ox',32,4)
        for x in range(3,30,4 if on else 8):fill(d,x,1,x+1,2,'b8ffe6' if on else 'f2be69')
        save('ready' if on else 'standby',im)
    im,d=plate('cream',32,8)
    fill(d,5,2,26,4,'1d293a')
    fill(d,6,5,25,5,'ba935e')
    fill(d,2,2,3,3,'30927f')
    save('printer',im)
    for i,tag in enumerate(('01','02','03','04')):
        im,d=plate('blue',32,16)
        fill(d,2,1,29,9,'223553')
        fill(d,4,2,27,8,'ecddbd')
        label(d,5,3,tag,'30374a')
        fill(d,14,4,21,4,'877159')
        fill(d,14,6,18,6,'ad987b')
        fill(d,23,2,26,8,('e58353','238b84','c64950','e6ae47')[i])
        fill(d,9,10,22,13,'273d5c')
        save('file'+str(i),im)
    for k in ('panel','back','end','flute','drawers','hatch','housing','vents','reverse','pad','monitor'):
        w,h=32,32 if k!='panel' else 64
        im,d=plate('navy' if k not in ('monitor','pad','reverse') else 'ink',w,h)
        rim(d,2,2,29,h-3,'1f304e','526b8b')
        if k=='flute':
            for x in range(3,30,3):
                fill(d,x,3,x,28,'233657')
                fill(d,x+1,3,x+1,28,'557199')
        elif k in ('panel','end','back'):
            for y in range(6,h-4,9 if k=='panel' else 16):
                fill(d,4,y,27,y,'394e73')
            if k!='back':rim(d,4,4,27,h-5,'46638a','263854')
            if k=='panel':fill(d,3,3,3,h-4,'d5984f')
            studs(d,w,h)
        elif k=='drawers':
            for y in (3,12,21):
                rim(d,3,y,28,y+7,'577298','192942')
                fill(d,11,y+2,20,y+3,'efbe7d')
        elif k=='pad':
            rim(d,1,1,30,30,'ca9245','754730')
            fill(d,24,24,28,27,'aa4142')
        elif k in ('vents','housing','hatch'):
            for y in range(6,23 if k=='vents' else 14,3):
                fill(d,6,y,25,y,'142436')
                fill(d,6,y+1,25,y+1,'537297')
            if k=='hatch':
                fill(d,8,17,23,24,'f1dfbf')
                label(d,12,18,'07','334567')
            elif k=='housing':studs(d,w,h)
        elif k=='monitor':
            fill(d,13,1,18,1,'648ca0')
            fill(d,25,30,26,30,'62efce')
        else:
            for x in (6,23):fill(d,x,20,x+2,22,'ba874c')
        save(k,im)
    for k in ('letter','letter_on','form','folder0','folder1','receipt'):
        isfile=k.startswith('folder')
        im,d=plate(('mint' if k=='folder1' else 'apricot') if isfile else 'paper',16,16)
        if isfile:
            fill(d,2,2,13,8,'fff2ce')
            label(d,5,3,'02' if k=='folder1' else '01','384566')
            fill(d,2,13,13,13,'6e685e')
        else:
            fill(d,2,2,9,3,'488e94')
            for i,x in enumerate((13,11,12,7)):
                fill(d,2,5+2*i,x,5+2*i,'aa9380')
            if k=='letter_on':
                arc(d,11,11,3,'b64855')
                arc(d,11,11,2,'f7e1bc')
                fill(d,10,11,12,11,'c74c55')
            if k=='form':fill(d,12,1,13,4,'485771')
            if k=='receipt':
                for x in (2,4,5,7,10,12,13):fill(d,x,10,x,13,'3b4355')
        # These sheets are seen by a visitor looking toward the south.
        save(k,im.transpose(Image.Transpose.ROTATE_180))
    for k,col in [('seal','ox'),('grip','red'),('seam','cream'),('rail','brass'),('edge','navy'),
                  ('pens','blue'),('piping','teal'),('seat','teal'),('cushion','teal'),('edges','paper')]:
        im,d=plate(col,16,16)
        if k in ('piping','cushion','seat'):
            rim(d,1,1,14,14,'58c2ae','166364')
            for x in range(3,14,3):
                fill(d,x,2,x,2,'b6dabe')
                fill(d,x,13,x,13,'17595b')
            if k=='cushion':
                for x in (5,10):
                    fill(d,x,5,x,10,'216d71')
                    fill(d,x+1,5,x+1,10,'47ad9b')
            if k=='seat':fill(d,2,3,13,4,'20817e')
        elif k=='pens':fill(d,2,2,13,13,'142940')
        elif k=='seal':fill(d,3,6,12,8,'ffca75')
        elif k=='edges':
            for y in (3,5,10,11,14):fill(d,0,y,15,y,'c6ac8a')
        else:
            for x in (2,3,11):fill(d,x,1,x,14,tint(PAINT[col],21 if x<4 else -12))
            fill(d,0,14,15,14,tint(PAINT[col],-24))
        save(k,im)


def generate():
    paint()
    for name,piece in [('vacancy_kiosk',kiosk),('archive_cabinet',None)]:
        for on in ((False,True) if piece else (False,)):
            parts=(piece(on) if piece else archive()).ready(height=32)
            lower=g.clip(parts,1,0,16,0,continuous_y=True)
            upper=g.clip(parts,1,16,32,16,continuous_y=True)
            suffix='_on' if on else ''
            g.write_model(name+'_lower'+suffix,lower,P+'navy')
            g.write_model(name+'_upper'+suffix,upper,P+'navy')
            if not on:
                g.write_model(name+'_item',lower+[v.shifted(dy=16) for v in upper],P+'navy','cutout',g.DISPLAY_TALL)
    parts=sign().ready(width=32)
    a=g.clip(parts,0,0,16,0,continuous_x=True)
    b=g.clip(parts,0,16,32,16,continuous_x=True)
    g.write_model('civic_sign_foot',a,P+'navy')
    g.write_model('civic_sign_head',b,P+'navy')
    g.write_model('civic_sign_item',[v.shifted(dx=-8) for v in a]+[v.shifted(dx=8) for v in b],
                  P+'navy','cutout',g.DISPLAY_WIDE)
    for key,part,col in [('civic_seat',seat,'teal'),('service_desk',desk,'navy'),('document_tray',tray,'paper')]:
        g.write_model(key,part().ready(),P+col)
    for name,piece,key in [('office_stamp',stamp,'red'),('civic_directory',guide,'navy')]:
        for on in (False,True):
            g.write_model(name+('_on' if on else ''),piece(on).ready(),P+key)
    return 18


if __name__=='__main__':
    generate()

