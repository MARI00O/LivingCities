"""Strela dispatch terminal. Front = north, input on the viewer's left (+X)."""
from PIL import Image, ImageDraw

import generate_furniture as g
import riverside_materials as mats
from riverside import C, cull_internal, fill, line, rim, tint

P = 'st_'
PAINT = dict(ink='1d2937', navy='2b4759', blue='3e6581', ice='a8bfca', steelblue='6589a0',
             vermilion='d74a22', fire='ef7025', yellow='ffb640', turquoise='177777', teal='34a69c',
             paper='f5e6ca', kraft='c18851', wheat='e4ae69', timber='ac7441', darkwood='84512e',
             metal='8698a6', amber='b95318', lemon='ffe781', jade='77f5b5')


class Part:
    def __init__(self):
        self.parts = []

    def b(self, x, y, z, X, Y, Z, k, front=None, side=None, top=None, back=None, glow=(), uv=None):
        layers = dict(north=front, east=side, west=side, up=top, south=back)
        use = {f:P+v for f,v in layers.items() if v}
        self.parts.append(g.Box((x,y,z), (X,Y,Z), P+k, faces=use, fit=use.keys(), glow=glow, uv=uv))

    def ready(self, name, height=16):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=n for a,b,n in zip(p.f,p.t,(32 if name == 'depot_sign' else 16,height,16))), (name,p.f,p.t)
            for q in self.parts[:i]:
                assert not all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)), (name,p.f,p.t,q.f,q.t)
        return cull_internal(self.parts)

def save(key, im):
    g.DEFAULT_TEX[P+key]=g.NS+P+key
    im.save(g.TEX_DIR/(P+key+'.png'))


def sheet(k,w=16,h=16):
    im=Image.new('RGB',(w,h),C(PAINT.get(k,k)))
    return im,ImageDraw.Draw(im)


def cargo(b,x,y,z,X,Y,Z,k='kraft',face='fragile'):
    b(x,y,z,X,Y,Z,k,face,side='carton_side',top='tape',back='back_label')


def rack(mixed=False):
    p=Part()
    b=p.b
    # Independent shelf loads keep the supports aligned across all combinations.
    for x in (0,14.75):
        for z in (.5,14.25):
            b(x,0,z,x+1.25,32,z+1.25,'blue','punch',side='punch',back='punch')
    for y in (0,14,30):
        b(1.25,y,.75,14.75,y+2,15.25,'steelblue','beam',side='rail',top='deck',back='beam')
    if mixed:
        b(1.75,2,2,14.25,8.5,14,'vermilion','bulk',side='vermilion_rib',top='roof',back='bulk')
        b(2.5,8.5,2.25,13.5,10.5,13.5,'paper','mailer',side='mailer',top='mailer',back='mailer')
        cargo(b,1.875,16,2,14.125,22,14,'kraft','banner')
        cargo(b,2,22,2.375,8.5,26,13.625,'wheat','waybill')
        b(9,22,3,14,25.25,13,'teal','tote',side='binside',top='binlid',back='tote')
    else:
        cargo(b,1.5,2,1.75,8.25,12.5,14.25,'kraft','waybill')
        cargo(b,8.5,2,2,14.5,10,14)
        b(1.5,16,2,7.625,24.5,14,'turquoise','tote',side='binside',top='binlid',back='tote')
        cargo(b,8,16,1.5,14.5,26.5,14.5,'wheat','fragile')
    for y in (14.375,30.375):
        b(2,y,.5,6.875,y+1.25,.75,'paper','ticket',back='ticket')
    return p


def slats(b,x,y,z,X,Z):
    b(x,y,z,X,y+.375,Z,'darkwood','planks',side='planks',back='planks')
    for u in (x,(x+X)/2-1.125,X-2.25):
        b(u,y+.375,z+.125,u+2.25,y+1.5,Z-.125,'timber','endgrain',side='planks',back='endgrain')
    b(x,y+1.5,z,X,y+2,Z,'timber','planks',side='planks',top='pine',back='planks')


def pallet():
    p=Part()
    b=p.b
    slats(b,.25,0,.25,15.75,15.75)
    cargo(b,.75,2,.75,8.5,10.75,7.625,'kraft','waybill')
    cargo(b,8.75,2,.75,15.25,10.75,7.625)
    cargo(b,.75,2,7.875,15.25,10.75,15.25,'wheat','banner')
    b(1,10.75,1,15,11.125,15,'kraft',top='cover')
    for x in (3,12):
        b(x,2,.5,x+.625,11.125,.75,'turquoise','web')
        b(x,2,15.25,x+.625,11.125,15.5,'turquoise',back='web')
        b(x,11.125,.5,x+.625,11.375,15.5,'teal',top='web')
        b(x-.125,3,.375,x+.75,4,.5,'ice','clip')
    return p


def jack(raised):
    p=Part()
    b=p.b
    h=2 if raised else 0
    # Tandem load rollers, fixed axle and the telescopic pump.
    for x in (3,10):
        b(x,0,12.75,x+3,1.625,15,'rubber','tire',side='wheel',back='tire')
        b(x+.5,1.625,13.25,x+2.5,1.875+h,14.5,'metal')
        b(x-.25,1.875+h,3.75,x+3.25,2.875+h,15.75,'fire','rail',side='rail',back='rail')
        b(x+.25,2.875+h,14.5,x+2.75,3+h,15.25,'yellow')
    for x in (4.75,9.25):
        b(x,0,.5,x+2,2.75,3.5,'rubber','tire',side='wheel',back='tire')
    b(4,2.75,.625,12,3.625,3.625,'navy','rail')
    b(5,3.625,1,11,4+h,3.375,'metal','hydraulic',side='hydraulic')
    b(3.125,4+h,.75,12.875,6+h,3.75,'fire','warning',side='rail',back='rail')
    b(3.125,2.875+h,3.75,12.875,5.75+h,4,'fire','rail',back='rail')
    b(6.5,6+h,1,9.5,7.5+h,3.5,'ink','pin',side='wheel')
    b(7.25,7.5+h,1.375,8.75,14.5,2.875,'navy','shaft',side='shaft',back='shaft')
    b(6.125,14.5,1.375,9.875,15.5,2.875,'vermilion','rail')
    b(4.625,15.5,1.25,11.375,16.75,3,'ink','grip',back='grip')
    for x in (4.625,10.125):
        b(x,16.75,1.25,x+1.25,20,3,'ink')
    b(4.625,20,1.25,11.375,21.25,3,'ink','grip',side='wheel',back='grip')
    b(7.375,16.75,1.25,8.625,18,3,'vermilion','pin')
    slats(b,1.5,2.875+h,4,14.5,14.25)
    b(2,4.875+h,4.375,14,11.75+h,13.875,'kraft','banner',side='waybill',top='tape',back='banner')
    for x in (3.125,12.375):
        b(x,4.875+h,4.125,x+.5,11.75+h,4.375,'turquoise','web')
        b(x,11.75+h,4.125,x+.5,12+h,14.125,'teal')
        b(x,4.875+h,13.875,x+.5,11.75+h,14.125,'turquoise',back='web')
    return p


def container(out):
    p=Part()
    b=p.b
    base='vermilion' if out else 'turquoise'
    edge='fire' if out else 'teal'
    for x in (1.25,12.5):
        b(x,0,1.25,x+2.25,1.5,14.75,'navy','pin',side='rail',back='pin')
    b(.5,1.5,.75,15.5,2.25,15.25,'ink','rail',side='rail',back='rail')
    b(1,2.25,1,15,10.875,15,base,'out' if out else 'in',side=base+'_rib',top='tray',back=base+'_rib')
    for x in (.625,14.25):
        b(x,2.25,.75,x+1.125,10.875,1,edge,'corner')
    b(.5,10.875,.625,15.5,11.75,15.375,edge,'lip',side='lip',top='tray',back='lip')
    b(5.5,7.5,.5,10.5,8.75,1,'ink','slot')
    b(2.375,3.5,.75,5.75,6,1,'paper','ticket')
    if out:
        b(1,11.75,1,15,15,15,'vermilion','lid',side='lid',back='lid')
        b(.625,15,.625,15.375,16,15.375,'fire','rail',side='rail',top='roof',back='rail')
        for x in (3,11.5):
            b(x,10,.375,x+1.5,13.5,.625,'metal','buckle')
            b(x,11.75,.625,x+1.5,13.5,1,'ink')
    else:
        cargo(b,1.5,11.75,1.5,8.25,15.75,9.5,'kraft','banner')
        cargo(b,8.5,11.75,2,14.125,14.25,9.5,'wheat','waybill')
        b(1.625,11.75,10,14.25,14.625,14.25,'paper','mailer',side='mailer',top='mailer',back='mailer')
    return p


def line_unit(active):
    p=Part()
    b=p.b
    for x in (1,13.375):
        for z in (2,12.375):
            b(x-.25,0,z-.25,x+1.875,.625,z+1.875,'rubber')
            b(x,.625,z,x+1.625,9,z+1.625,'blue','shaft',side='shaft',back='shaft')
        b(x,2,3.625,x+1.625,3.25,12.375,'navy',side='rail')
    b(.5,9,1,15.5,10.25,15,'ink',side='vent',back='rail')
    for z in (1,13.625):
        b(0,10.25,z,16,11.875,z+1.375,'navy','motion' if active else 'arrows',side='pin',back='warning',glow=('north',) if active else ())
    for x in range(8):
        b(x*2+.125,10.25,2.375,x*2+1.875,12,13.625,'metal',side='drum_side',top='drum')
    b(5,5,4,11,9,12,'navy','vent',side='vent',back='vent')
    b(4,5.875,.75,12,9,4,'blue','scan' if active else 'idle',side='vent',glow=('north',) if active else ())
    b(4.375,6.5,.375,5.625,8.25,.75,'jade' if active else 'yellow','run' if active else 'start',glow=('north',))
    if active:
        cargo(b,3.25,12,3.5,12.75,15.875,12.375,'wheat','banner')
    return p


def beacon(active):
    p=Part()
    b=p.b
    b(4.5,0,4.5,11.5,.625,11.5,'rubber')
    b(5,.625,5,11,1.75,11,'blue','base',side='base',back='base')
    b(5.375,1.75,5.375,10.625,2.125,10.625,'ink')
    glow=('north','east','west','south','up') if active else ()
    k='shine' if active else 'lens'
    b(5.625,2.125,5.625,10.375,6,10.375,'lemon' if active else 'amber',k,side=k,back=k,glow=glow)
    b(6,6,6,10,6.5,10,'yellow' if active else 'amber',top='cap_on' if active else 'cap',glow=glow)
    return p


def sign():
    p=Part()
    b=p.b
    b(.375,3,15,31.625,13,16,'navy')
    b(0,3.25,14.5,32,12.75,15,'blue','marquee',glow=('north',))
    for y in (3,12.75):
        b(.25,y,14.125,31.75,y+.25,15,'fire')
    return p

def bars(d,x,y,w,h):
    fill(d,x,y,x+w-1,y+h-1,'f5edcd')
    for i in range(1,w-1):
        if '101101001011101001'[i%18]=='1':
            fill(d,x+i,y+1,x+i,y+h-2,'2a3841')


def arrow(d,x,y,c):
    for i in range(4):
        fill(d,x+i,y+i,x+i+2,y+i,c)
        fill(d,x+i,y+6-i,x+i+2,y+6-i,c)


def brand(d,x,y):
    fill(d,x,y+1,x+3,y+1,'fff1cb')
    fill(d,x-1,y+3,x+4,y+3,'fff1cb')
    fill(d,x,y+5,x+3,y+5,'fff1cb')
    arrow(d,x+3,y,'ff852e')


def paint():
    mats.register(g)
    g.DEFAULT_TEX[P+'rubber']=g.NS+mats.NAMES['rubber']
    for k,base in PAINT.items():
        im,d=sheet(k)
        for y,v in ((0,18),(1,8),(3,3),(12,-4),(14,-11),(15,-17)):
            fill(d,0,y,15,y,tint(base,v))
        save(k,im)
    im,d=sheet('navy',64,16)
    rim(d,0,0,63,15,'789eb3','142335')
    brand(d,3,4)
    for x,rows in zip(range(15,63,8),[(7,4,4,4,7),(7,2,2,2,2),(7,5,7,4,4),(7,4,6,4,7),(3,3,5,5,5),(2,5,7,5,5)]):
        for y,row in enumerate(rows):
            for i in range(3):
                if row & (4>>i): fill(d,x+i*2,3+y*2,x+i*2+1,4+y*2,'f8edd0')
    save('marquee',im)
    for k,col in [('punch','blue'),('shaft','navy'),('hydraulic','metal'),('corner','steelblue'),('web','turquoise')]:
        im,d=sheet(col,8,32)
        for x,v in enumerate((19,45,21,5,0,-13,-27,-38)):
            fill(d,x,0,x,31,tint(PAINT[col],v))
        if k=='punch':
            for y in range(1,32,4):
                fill(d,2,y,4,y+2,'7ca6b7')
                fill(d,2,y,4,y+1,'172e43')
        if k=='web':
            for y in range(1,32,3): fill(d,1,y,5,y,'34948c')
        save(k,im)
    for k,col in [('beam','fire'),('rail','steelblue'),('lip','steelblue'),('grip','ink'),('planks','timber')]:
        im,d=sheet(col,32,8)
        for y,v in enumerate((19,31,8,3,-2,-7,-24,-39)):fill(d,0,y,31,y,tint(PAINT[col],v))
        if k=='grip':
            for x in range(2,31,3):fill(d,x,2,x,6,'141f2b')
        elif k=='planks':
            for x,y,n in ((1,4,7),(13,2,10),(19,5,11),(3,6,6)):fill(d,x,y,x+n,y,'99572e')
        else:
            for x in (1,28):rim(d,x,2,x+2,5,'cfdee0','2f3e4e')
        if k=='lip':
            fill(d,6,3,25,5,'2c3c4f')
            for x in (8,13,18,23):fill(d,x,3,x+1,4,'edd697')
        save(k,im)
    for k in ('warning','arrows','motion','base'):
        im,d=sheet('ink',32,8)
        if k in ('motion','arrows'):
            for x in (1,9,17,25):arrow(d,x,0,'83ffc3' if k=='motion' else 'ffb739')
        else:
            for x in range(-4,32,8):
                for i in range(8):fill(d,x+7-i,i,x+10-i,i,'fcb52e')
        if k=='base':
            for x in (1,26):rim(d,x,2,x+4,5,'cabf9b','2c3542')
        save(k,im)
    for k in ('pin','wheel','clip'):
        im,d=sheet('ink')
        for q,col in enumerate(('26323b','3f505e','687c87','d1d6c6','9caeae','5b6d79','435364','ffd380')):
            if k=='wheel':
                d.ellipse((q,q,15-q,15-q),fill=C(col))
            else:
                fill(d,q,q,15-q,15-q,col)
        if k=='clip':
            for y in (3,10):fill(d,3,y,12,y+2,'36575e')
        save(k,im)
    im,d=sheet('ink')
    for x in range(0,16,5):
        line(d,[(x,0),(x+2,8),(x,15)],'434853')
    save('tire',im)
    im,d=sheet('darkwood')
    for i in (0,3,6):rim(d,i,i,15-i,15-i,'ce9656','ad6636')
    save('endgrain',im)
    for k,colors in [('pine',('804a30','d39651','c18447')),('deck',('1b2b39','486579','36526a')),('tray',('142738','274557','20384d'))]:
        im,d=sheet(colors[0],32,32)
        for y in range(0,32,8):
            fill(d,0,y,31,y+6,colors[1])
            for i in (1,4):
                x=(y*5+i*7)%21
                fill(d,x,y+i,x+9,y+i,colors[2])
            for x in (2,29):fill(d,x,y+2,x,y+3,colors[0])
        save(k,im)
    im,d=sheet('paper',24,8)
    bars(d,0,0,13,8)
    for i in range(3):fill(d,14+i*3,2,15+i*3,5,('2c5161','ed6b29','ae572a')[i])
    save('ticket',im)
    # Carton labels: sorting stripe, twin up arrows, side folds, reinforced top seam.
    for k,base in [('banner','kraft'),('waybill','wheat'),('fragile','kraft'),('carton_side','c0824b'),
                   ('tape','e2ae74'),('back_label','bb814a'),('cover','e7b77d'),('mailer','eddfbf')]:
        im,d=sheet(base,32,32)
        rim(d,0,0,31,31,'edbc7e','87512e')
        rim(d,1,1,30,30,'d79e60','9d6034')
        for y in (4,26):fill(d,2,y,29,y,'cd9055')
        if k=='tape':
            fill(d,1,13,30,19,'f1cd8a')
            fill(d,1,16,30,16,'af7b44')
            bars(d,18,3,10,8)
        elif k=='banner':
            fill(d,1,9,30,23,'2b4759')
            brand(d,6,13)
            for x in (17,20,23):fill(d,x,13,x+1,19,'e7d3a9')
        elif k=='fragile':
            for x in (7,17):
                for i in range(5):fill(d,x+4-i,8+i,x+4+i,8+i,'5d3d2c')
                fill(d,x+3,13,x+5,21,'5d3d2c')
            fill(d,6,23,26,24,'5d3d2c')
            fill(d,13,1,18,6,'fccb88')
        elif k=='carton_side':
            fill(d,13,1,18,9,'e4b570')
            bars(d,4,16,11,8)
            fill(d,16,16,18,23,'b73720')
        elif k in ('waybill','mailer'):
            fill(d,6,6,23,23,'fff0cd')
            fill(d,6,6,23,9,'22797e' if k=='waybill' else 'd65419')
            for i,n in enumerate((10,7,4)):fill(d,8,11+2*i,8+n,11+2*i,'6f7776')
            bars(d,7,16,15,7)
        else:
            for y in (2,26):fill(d,2,y,29,y+2,'e6b375')
            fill(d,12,1,18,10,'ebba78')
            if k=='back_label':bars(d,15,16,12,9)
        save(k,im)
    for col in ('turquoise','vermilion'):
        im,d=sheet(col,32,24)
        for x in (2,8,14,20,26):
            rim(d,x,1,x+3,22,tint(PAINT[col],-47),tint(PAINT[col],26))
            fill(d,x+1,2,x+2,21,tint(PAINT[col],-16))
        save(col+'_rib',im)
    for k,base in [('in','turquoise'),('out','vermilion'),('tote','turquoise'),('binside','turquoise'),
                   ('binlid','teal'),('lid','fire'),('roof','vermilion')]:
        im,d=sheet(base,32,24)
        rim(d,0,0,31,23,tint(PAINT[base],36),tint(PAINT[base],-50))
        for x in (2,7,12,17,22,27):
            rim(d,x,2,x+2,21,tint(PAINT[base],-34),tint(PAINT[base],26))
        if k in ('in','out','tote','roof'):
            fill(d,4,10,18,20,'223744')
            brand(d,7,12)
        if k=='roof':
            bars(d,19,3,11,7)
            fill(d,0,20,31,21,'ab442a')
        if k=='tote':bars(d,19,3,11,6)
        save(k,im)
    im,d=sheet('vermilion',32,16)
    for x in range(1,31,4):
        rim(d,x,1,x+1,14,'ff9347','952924')
    fill(d,2,3,14,13,'203448')
    brand(d,4,5)
    bars(d,18,4,11,8)
    fill(d,0,0,31,1,'fb993f')
    save('bulk',im)
    for k in ('slot','buckle','vent'):
        im,d=sheet('navy')
        rim(d,0,0,15,15,'a5b7bf','263544')
        for y in ((2,6,10) if k=='vent' else (3,)):
            fill(d,2,y,13,y+(2 if k=='vent' else 8),'142230')
        if k=='buckle':rim(d,4,6,11,13,'dde6dc','9babb0')
        save(k,im)
    for k in ('lens','shine','cap','cap_on'):
        on=k in ('shine','cap_on')
        im,d=sheet('lemon' if on else 'amber')
        if k.startswith('cap'):
            for i in (0,3):rim(d,i,i,15-i,15-i,'fffdb7' if on else 'ffb845','da6918')
        else:
            for x in (1,4,7,10,13):
                fill(d,x,0,x+1,15,'ffab27' if on else 'e76b1e')
            for y in (1,7,13):fill(d,0,y,15,y,'ffce57' if on else 'ad4014')
            fill(d,3,2,5,10,'fffed6' if on else 'ffb63d')
            if on:fill(d,6,4,12,10,'fffbb1')
        save(k,im)
    for k in ('drum','drum_side'):
        im,d=sheet('metal',8,32)
        for x,v in enumerate(('546473','869caf','c2d0d0','e6e9d8','b0c1c9','7a909f','556a7c','3d5567')):
            fill(d,x,0,x,31,v)
        for y in (1,30):fill(d,0,y,7,y,'4c6069')
        if k=='drum_side':
            for y in (3,28): fill(d,0,y,7,y,'374854')
        save(k,im)
    for k in ('idle','scan','run','start'):
        on=k in ('run','scan')
        im,d=sheet('ink',32,16)
        rim(d,0,0,31,15,'849ba6','0d1920')
        c='84ffc0' if on else 'f2b54a'
        if k in ('idle','scan'):
            for x in range(3,23,4):fill(d,x,4,x+2,11,c if on or x==3 else '354e5c')
            fill(d,3,13,21,13,'739493')
        else:
            for i in range(6):fill(d,9+i*2,2+i,11+i*2,13-i,c)
        save(k,im)



def generate():
    paint()
    for name,piece,active in [('pallet_jack',jack(False),False),('pallet_jack',jack(True),True),('cargo_rack',rack(),False)]:
        parts=piece.ready(name,32)
        lower=g.clip(parts,1,0,16,0,continuous_y=True)
        upper=g.clip(parts,1,16,32,16,continuous_y=True)
        suffix='_on' if active else ''
        particle=P+('fire' if name=='pallet_jack' else 'blue')
        g.write_model(name+'_lower'+suffix,lower,particle)
        g.write_model(name+'_upper'+suffix,upper,particle)
        if not active:
            g.write_model(name+'_item',lower+[v.shifted(dy=16) for v in upper],particle,'cutout',g.DISPLAY_TALL)
    mix=rack(True).ready('cargo_rack',32)
    g.write_model('cargo_rack_lower_mixed',g.clip(mix,1,0,16,0,continuous_y=True),P+'blue')
    g.write_model('cargo_rack_upper_mixed',g.clip(mix,1,16,32,16,continuous_y=True),P+'blue')
    parts=sign().ready('depot_sign')
    a=g.clip(parts,0,0,16,0,continuous_x=True)
    b=g.clip(parts,0,16,32,16,continuous_x=True)
    g.write_model('depot_sign_foot',a,P+'navy')
    g.write_model('depot_sign_head',b,P+'navy')
    g.write_model('depot_sign_item',[v.shifted(dx=-8) for v in a]+[v.shifted(dx=8) for v in b],
                  P+'navy','cutout',g.DISPLAY_WIDE)
    for name,piece,k in [('inbound_bin',container(False),'turquoise'),('dispatch_bin',container(True),'fire'),
                         ('freight_pallet',pallet(),'timber')]:
        g.write_model(name,piece.ready(name),P+k)
    for name,piece,k in [('roller_line',line_unit,'blue'),('dock_beacon',beacon,'amber')]:
        for active in (False,True):
            g.write_model(name+('_on' if active else ''),piece(active).ready(name),P+k)
    return 20


if __name__=='__main__':
    generate()
