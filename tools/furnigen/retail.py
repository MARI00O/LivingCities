"""R35 retail fixtures. -Z faces the customer. Each pattern is drawn at the scale of its own face."""
from PIL import Image, ImageDraw
import subprocess
from pathlib import Path
import generate_furniture as g
from riverside import cull_internal

P='rtx_'
SIGNS='grocery general hardware clothing pharmacy bakery cafe fuel furniture tailor'.split()


class Model:
    def __init__(self):
        self.parts=[]

    def add(self,x,y,z,X,Y,Z,k,front=None,top=None,side=None,both=None,wrap=None,glow=False):
        def code(v):return v if v in ('wood','fabric') else P+v
        d={}
        if wrap:d.update({f:code(wrap) for f in ('north','south','east','west')})
        if both:d.update(north=code(both),south=code(both))
        if front:d['north']=code(front)
        if top:d['up']=code(top)
        if side:d.update(east=code(side),west=code(side))
        self.parts.append(g.Box((x,y,z),(X,Y,Z),code(k),faces=d,fit=d.keys(),glow=['north'] if glow else []))

    def ready(self):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=h for a,b,h in zip(p.f,p.t,(16,32,16))),(p.tex,p.f,p.t)
            for q in self.parts[:i]:
                assert not all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)),(p.tex,p.f,q.tex,q.f)
        return cull_internal(self.parts)


def sign(name,lit):
    m=Model();b=m.add
    b(0,0,13,16,16,16,'navy',side='vent')
    b(.5,.5,12.5,15.5,15.5,13,'gold',front='frame')
    b(1,1,12,15,15,12.5,'ivory',front=name+('_lit' if lit else '_off'),glow=lit)
    for x in (1,14):
        b(x,.5,12.125,x+1,1,12.5,'ink')
    return m


def fascia():
    m=Model();b=m.add
    b(0,1,14,16,15,16,'ink',front='band')
    for y in (2,12.75):b(0,y,13,16,y+1.25,14,'gold','pinstripe')
    b(0,6,13.375,16,10,14,'jade','flute')
    return m


def sewing():
    m=Model();b=m.add
    b(1,0,3,15,.5,13,'ink')
    b(1,.5,3,15,1.75,13,'ivory','tape','machine_bed')
    b(8.5,1.75,3,14,1.875,9.5,'blue',top='seam')
    b(2,1.75,5,6.25,6.125,11,'ivory','dial',side='vent')
    b(2,6.125,5,13.875,8.75,11,'ivory','machine',top='slot')
    b(10.75,4.125,5.75,13.875,6.125,10.25,'grey','guide')
    b(11.625,2.25,7,12,4.125,7.5,'steel')
    b(11.125,1.875,6.125,12.625,2.25,8,'navy')
    b(1,3.75,6,2,7.875,10.125,'navy',side='wheel')
    b(4,8.75,7.25,6,10.5,9.25,'rose',wrap='cotton')
    b(4.75,10.5,8,5.25,11,8.5,'steel')
    return m


def rack():
    m=Model();b=m.add
    for x in (.5,14.5):
        b(x-.5,0,3,x+1.5,.75,13,'ink')
        b(x,.75,7.5,x+1,14.875,8.5,'steel',wrap='pipe')
    b(0,14.875,7.375,16,16,8.625,'gold',both='rod')
    for i,(k,f) in enumerate([('brick','oat'),('blue','navy'),('jade','rose')]):
        x=2+i*4.25
        b(x+1.375,13.625,7.75,x+2,14.875,8.25,'gold')
        b(x,13,5.125,x+3.5,13.625,10.875,'cedar','rod')
        b(x+.125,3.25,4.25,x+3.375,13,11.75,k,both='zip_'+k,side='coat_'+k)
        b(x+.5,6,3.75,x+3,11.5,4.25,k,front='sleeve_'+k)
        b(x+.5,5.5,3.75,x+3,6,4.25,f)
        if i==1:b(x+.75,9.5,3.5,x+2.75,11,3.75,'ivory','ticket')
    return m


def mannequin():
    m=Model();b=m.add
    b(4,0,5,12,.75,11,'ink',front='rod')
    b(5,.75,5.75,11,1.25,10.25,'gold')
    b(7.5,1.25,9.875,8.5,15,10.25,'steel',wrap='pipe')
    for x in (5.125,8.375):
        b(x,1.25,5.375,x+2.5,4.375,9.875,'leather','boot',side='boot_side')
        b(x,4.375,6.25,x+2.5,15,9.75,'navy','jeans')
    b(4.5,15,6,11.5,24,10,'fabric')
    b(4.5,15,5.75,11.5,15.625,6,'ink','belt')
    b(7.625,15.625,5.75,8.375,22,6,'gold','buttons')
    b(6.375,22,5.75,9.625,24,6,'ivory','lapel')
    for x in (3,11.5):
        b(x,15,6.75,x+1.5,16.5,9.25,'oat')
        b(x,16.5,6.5,x+1.5,17.375,9.5,'ivory')
        b(x,17.375,6.5,x+1.5,23.75,9.5,'fabric')
    for x in (5,8.875):b(x,17.25,5.75,x+2.125,18,6,'ink')
    b(7,24,7,9,25.5,9,'gold')
    b(5.75,25.5,6,10.25,30,10,'oat',wrap='head')
    b(6,24,5.5,10,25,7,'brick','scarf')
    b(5.375,20,5.25,7,24,5.75,'brick','scarf')
    return m


def mirror():
    m=Model();b=m.add
    for x in (2,12):
        b(x,0,6,x+2,1,13,'wood')
        b(x+.25,1,8.75,x+1.75,16,10.5,'wood')
        b(x+.25,14,8.25,x+1.75,15.5,8.75,'gold','stud')
    b(3.75,1,9,12.25,30,10.5,'wood')
    b(4.125,2,8.875,11.875,29.5,9,'gold')
    b(4.5,2.375,8.75,11.5,29.125,8.875,'steel','mirror')
    for x in (2.5,12.25):b(x,16,9,x+1.25,30,10.5,'wood')
    b(7,1.25,8.625,9,1.875,9,'gold')
    return m


def booth(opened):
    m=Model();b=m.add
    b(1,0,15,15,32,16,'navy','lining')
    for x in (0,15):
        b(x,0,0,x+1,32,16,'jade','rail',side='panel')
    b(1,30.5,0,15,32,1.5,'gold',both='rod')
    for i in range(7):
        x=1+i*(.25 if opened else 2)
        width=.25 if opened else 2
        z=.125 if i%2 else .5
        b(x,30,.625,x+width,30.5,1,'steel')
        b(x,1.25,z,x+width,30,z+.875,'rose' if i%2 else 'wine',both='fold' if i%2 else 'pleat')
    x=2.5 if opened else 14.5
    b(x,12.5,0,x+(.25 if opened else .5),16,.5,'gold')
    return m


def shelving(kind):
    m=Model();b=m.add
    steel=kind in ('tools','road')
    k='navy' if steel else 'cedar'
    b(0,0,4,16,2,16,'ink',front='vent')
    b(0,2,15,16,29,16,k,front='peg' if steel else 'groove')
    for x in (0,15):b(x,2,3,x+1,29,15,k,front='rail' if steel else 'grain')
    b(0,29,3,16,30,16,k,front='rod')
    def shelf(y):
        b(1,y,3,15,y+1.25,15,k,front='lip')
        for x in (2,10.75):b(x,y+.125,2.875,x+3.25,y+1.125,3,'ivory','ticket')
    shelf(2)
    if kind=='cloth':
        for i,c in enumerate(('blue','rose','jade','oat')):
            x=1.25+i*3.375
            h=(22,19,21,20)[i]
            b(x,3.25,6,x+3.25,h,13,c,'roll_'+c,top='core',side='roll_'+c)
            b(x,7,5.75,x+3.25,9,6,'ivory','tape')
        shelf(22)
        for i,c in enumerate(('blue','gold','rose','jade')):
            x=1.625+3.375*i
            b(x,23.25,6,x+2.625,27.75,8.625,c,wrap='thread_'+c)
            b(x+.625,27.75,6.625,x+2,28.125,8,'ivory')
    elif kind=='tools':
        for x in (1.25,8.25):
            b(x,3.25,4,x+6.5,9.25,14,'slate','carton_tools',top='lid')
        shelf(9.25)
        for x,h in ((3.5,20.75),(10.75,23)):
            b(x,11.625,12.5,x+1.375,h,14,'cedar','grip')
            b(x-.25,h,12,x+1.625,h+2.625,14.5,'steel','stud')
            b(x-1,18,14,x+2,18.75,15,'gold')
        b(5.125,19.5,12.125,7.875,23.375,14.375,'steel','axe')
        b(8.625,23.5,12.25,10.5,25.125,14,'steel')
        b(12.375,23.5,12.25,14.5,25.125,14,'steel')
        for x in (8.625,13.5):b(x,22.375,12.25,x+1,23.5,14,'grey')
        b(6.875,12.5,13.875,9.625,17.25,15,'brick','shears')
    else:
        for i,y in enumerate((3.25,11.75,20.25)):
            if i:shelf(y-1.25)
            row=(('flour','wheat','sugar'),('cookie','pie','cookie'),('milk','milk','juice'))[i] if kind=='pantry' else (('fuel','fuel','fuel'),('charger','phone','charger'),('map','compass','map'))[i]
            for j,label in enumerate(row):
                x=1.375+j*4.5
                c='ivory' if kind=='pantry' else 'navy'
                b(x,y,5,x+4.25,y+6.5,13.5,c,'pack_'+label,top='lid' if i!=2 else 'top_'+kind,side='paper')
                if i==2 and kind=='pantry':b(x+1.25,y+6.5,7,x+3,y+7.25,9,'blue')
    return m


def counter(cutting):
    m=Model();b=m.add
    if cutting:
        for x in (1,13):b(x,0,1,x+2,14,15,'jade','rail')
        b(3,3,1,5,14,15,'cedar')
        b(5,11,2,13,14,14,'cedar','drawer')
        b(0,14,0,16,16,16,'cedar','tape','mat')
    else:
        b(0,0,1,16,1.5,15,'ink')
        b(0,1.5,.5,16,14,15.5,'jade','fluted',side='panel')
        b(0,14,0,16,16,16,'ivory','lip','marble')
        b(5,9,.25,11,11,.5,'gold','plate')
    return m


def bags():
    m=Model();b=m.add
    for x,z,h,k in ((1,6,10,'oat'),(8.125,2,8,'jade')):
        b(x,0,z,x+6.875,h,z+7,k,'bag_'+k,top='bag_top',side='paper')
        for a in (x+1.375,x+4.875):b(a,h,z+2,a+.5,h+2.5,z+2.5,'leather')
        b(x+1.375,h+2.5,z+2,x+5.375,h+3,z+2.5,'leather')
    return m


def accessories():
    m=Model();b=m.add
    b(1,0,2,15,1.5,14,'navy','rod')
    for j in range(2):
        z=3+j*5
        if j:b(1,1.5,7.5,15,4,14,'ink',front='lip')
        for i in range(3):
            x=1.75+i*4.25;y=4 if j else 1.5
            k=(('blue','rose','ivory'),('ink','brick','jade'))[j][i]
            b(x,y,z,x+3.875,y+5,z+1,k,'case_'+k)
    return m


def bin_model(kind):
    m=Model();b=m.add
    b(0,0,1,16,1.5,15,'ink')
    k='cedar' if kind=='harvest' else 'navy' if kind=='brick' else 'jade'
    b(0,1.5,1,16,8,15,k,front='slats' if kind=='harvest' else 'cartons' if kind=='boot' else 'steel_box',side='groove')
    b(0,8,1,16,9,15,k,'lip','lid')
    if kind=='boot':
        for x in (2,9):
            b(x,9,2,x+5,9.75,13,'ink')
            b(x,9.75,2,x+5,12.25,7,'leather','boot',top='toe')
            b(x,9.75,7,x+5,15.25,13,'leather','laces',top='ankle',side='boot_side')
    elif kind=='brick':
        for i in range(3):
            x=1+i*3
            b(x,9,3,x+2.875,14+i*.5,14,'cedar','grain',top='endgrain',side='grain')
        for i in range(2):
            b(10.125,9+2.375*i,3,15,11.375+2.375*i,13,'slate','brick',top='stone',side='brick')
        b(1,10.25,2.75,9.875,11.5,3,'gold','rod')
    else:
        for i in range(3):
            for j in range(2):
                k=['apple','carrot','pear'][i]
                x=.625+i*5; z=2+j*5.25
                b(x,9,z,x+4.75,14.5-j*.375,z+4.75,k,top=k+'_top',wrap=k)
        for z in (1,14):b(0,9,z,16,11,z+1,'cedar',both='slats')
        for x in (0,15.5):b(x,9,2,x+.5,11,14,'cedar')
    for x in (3.25,10):b(x,6.25,.875,x+3,8.5,1,'ivory','ticket')
    return m


TALL={'bolt_rack':lambda:shelving('cloth'),'tool_wall':lambda:shelving('tools'),
      'pantry_rack':lambda:shelving('pantry'),'travel_rack':lambda:shelving('road'),
      'mannequin':mannequin,'dressing_mirror':mirror,'fitting_booth':lambda:booth(False)}
SMALL={'clothes_rack':rack,'sewing_machine':sewing,'shop_wrap':lambda:counter(False),
       'cutting_table':lambda:counter(True),'shop_fascia':fascia,'packing_bags':bags,
       'case_tray':accessories,'boot_display':lambda:bin_model('boot'),
       'builder_bin':lambda:bin_model('brick'),'harvest_crate':lambda:bin_model('harvest')}


def generate():
    # The atelier and the matching checkout have a separate generator as of R38.
    script = Path(__file__).resolve().parents[1] / 'atelier' / 'generate.js'
    subprocess.run(['node', str(script)], check=True)
    paint()
    count=0
    for name,fn in TALL.items():
        if name in ('mannequin', 'dressing_mirror', 'bolt_rack', 'fitting_booth'):
            count += 5 if name == 'fitting_booth' else 3
            continue
        for opened in ([False,True] if name=='fitting_booth' else [False]):
            parts=(booth(True) if opened else fn()).ready()
            low=g.clip(parts,1,0,16,0,continuous_y=True)
            high=g.clip(parts,1,16,32,16,continuous_y=True)
            suffix='_open' if opened else ''
            g.write_model(name+'_lower'+suffix,low,low[0].tex)
            g.write_model(name+'_upper'+suffix,high,high[0].tex)
            count+=2
            if opened or name!='fitting_booth':
                g.write_model(name+'_item',low+[q.shifted(dy=16) for q in high],low[0].tex,'cutout',g.DISPLAY_TALL)
                count+=1
    for name,fn in SMALL.items():
        if name not in ('builder_bin', 'harvest_crate'):
            count += 1
            continue
        parts=fn().ready()
        g.write_model(name,parts,parts[0].tex)
        count+=1
    for name in SIGNS:
        if name in ('tailor','clothing'):
            count += 2
            continue
        for lit in (False,True):
            parts=sign(name,lit).ready()
            g.write_model(name+'_lightbox'+('_on' if lit else ''),parts,P+'navy')
            count+=1
    return count



def paint():
    def save(name,img):
        g.DEFAULT_TEX[P+name]=g.NS+P+name
        img.save(g.TEX_DIR/(P+name+'.png'))

    palette={
        'navy':'152638 263c51 456574','ink':'0d1926 182635 2e4554',
        'jade':'104249 186460 3f9480','gold':'a95a27 e99a38 ffdb79',
        'ivory':'b8baa9 ece9d2 fffceb','grey':'849594 b4c5bf e9f1dc',
        'steel':'375165 66889a b3c9c5','cedar':'723e30 ad6942 e5a563',
        'blue':'214667 367599 75b2bf','rose':'9d354a da5965 f79380',
        'wine':'69213e 983253 da5965','brick':'952f22 d75532 ff9152',
        'oat':'b4824f edc581 ffe4a9','leather':'572d24 894c2c c98149',
        'slate':'45505a 717b82 a6b0ab'}
    def colors(k):return ['#'+v for v in palette[k].split()]
    def c(k):return colors(k)[1]
    night='#101f2c';gold='#ffc453';iv='#fff4ce';ice='#c9dfd9';light='#fffced'
    teal='#22827a';red='#cf4234';steel='#466478';dark='#48263a';tan='#ca8348'
    def start(bg,n=16):
        nonlocal im,d
        im=Image.new('RGB',(n,n),bg)
        d=ImageDraw.Draw(im)
    im=d=None
    def box(x,y,a,b,col):d.rectangle((x,y,a,b),fill=col)
    def line(points,col,w=1):d.line(points,fill=col,width=w)
    def disc(x,y,r,col):d.ellipse((x-r,y-r,x+r,y+r),fill=col)
    def edge(col,n=16):d.rectangle((0,0,n-1,n-1),outline=col)
    def finish(k):save(k,im)
    for k in palette:
        lo,mid,hi=colors(k)
        start(mid);box(0,0,15,0,hi);box(0,15,15,15,lo)
        line((2,1,7,1),hi);line((9,14,13,14),lo);finish(k)
    for k,cols in {'rod':(iv,gold,tan,'#954b25'),'lip':(light,ice,steel,night),
                   'pinstripe':(iv,gold,'#e58e32','#a45a29',night),
                   'tape':(night,'#ffb644','#ffce62',iv,night),
                   'scarf':(red,'#f97548','#b42d2b',iv,red),
                   'belt':(night,'#54342e','#38262b',night),
                   'cotton':(iv,'#b5354b','#f47976','#b23652','#ed6756',iv),
                   'slot':(ice,light,iv,'#e7e5d1',steel,night,ice,iv),
                   'seam':('#437a98','#699eb3','#306791','#315679'),
                   'rail':(night,steel,ice,steel,night),
                   'pipe':(steel,'#9bafae',light,'#83a3a8',steel,night),
                   'fluted':('#0c3c46','#185353',teal,'#09434c'),
                   'flute':('#09373e',teal,'#64b5a0',teal),
                   'fold':('#711d40','#b9425a','#db5b70','#f18c78','#d9526b'),
                   'pleat':('#64213b','#943048','#b23a57','#8b2846','#571e3c'),
                   'buttons':('#643d2a','#bc7a3d',iv,gold),
                   'grip':('#653c29','#99552e','#d1944d','#663126'),
                   'vent':(night,steel,night,'#24394a'),
                   'groove':('#603526','#975230','#be7845','#985432'),
                   'panel':('#0b3440','#145059','#1e6d65','#10484b'),
                   'grain':('#6d3925','#bc7340','#d59355','#a15b36','#854c2f'),
                   'paper':('#ad713c','#d79d61','#e7ba75','#996038')}.items():
        n=32 if k in ('tape','fluted','flute','groove','panel','vent','grain','fold','pleat') else 16
        start(night,n)
        horiz=k in ('rod','lip','pinstripe','tape','scarf','belt','cotton','slot','seam')
        for i in range(n):
            col=cols[i*len(cols)//n if k not in ('fluted','flute','groove','panel','vent') else i%len(cols)]
            if horiz:box(0,i,n-1,i,col)
            else:box(i,0,i,n-1,col)
        if k=='tape':
            for i in range(1,32,2):line((i,7,i,20 if i%8==1 else 14),night)
        if k=='belt':box(6,3,9,12,gold);box(7,5,8,10,night)
        if k in ('fold','pleat'):box(0,1,31,2,night);box(0,29,31,29,gold);box(0,31,31,31,dark)
        if k in ('buttons','seam'): 
            for y in range(1,16,5):box(5,y,9,y+1,iv)
        if k in ('panel','fluted','groove'):box(0,0,31,2,night);box(0,30,31,31,night)
        if k in ('grip','paper'):box(0,0,15,1,iv);box(0,13,15,14,red)
        if k=='slot':box(4,6,11,9,steel)
        if k=='grain':line((6,0,6,14,11,19,11,27),'#eaaf64',2)
        finish(k)
    for k in ('frame','band','peg','lining','marble','stone','endgrain','lid','slats','steel_box','mat','machine_bed'):
        start({'marble':'#eae6cb','stone':'#829098','endgrain':'#c78342','mat':'#217567','machine_bed':'#ede7d0',
               'lid':'#cf995e','slats':'#b7773e','lining':'#34536a'}.get(k,'#294153'),32)
        if k in ('frame','band'):
            edge(gold);d.rectangle((2,2,29,29),outline=iv)
            if k=='band':
                for i in range(4,31,4):line((i,5,i,26),steel)
        if k=='peg':
            box(0,0,31,31,'#779eaa')
            for y in range(2,32,4):
                for x in range(2,32,4):box(x,y,x+1,y+1,night);line((x,y+2,x+1,y+2),steel)
        if k=='lining':
            for x in range(1,32,5):line((x,0,x,31),'#213751',2)
            box(2,3,29,4,gold);box(11,7,20,20,ice);box(12,9,19,19,steel)
        if k in ('marble','stone'):
            for x,y in [(4,9),(24,17),(15,4),(27,28),(8,25)]:
                box(x,y,x+2,y,ice if k=='stone' else '#d3c59e');box(x,y+1,x,y+1,light)
            edge('#9ca498')
        if k in ('endgrain','lid'):
            for i in range(1,14,4):
                if k=='endgrain':d.rectangle((i,i,31-i,31-i),outline='#a9612d')
                else:line((0,i*2,31,i*2),'#91502f')
            if k=='lid':box(12,0,18,31,iv);line((15,0,15,31),tan)
        if k in ('slats','steel_box'):
            for y in (0,11,22):
                box(0,y,31,y+1,night);box(0,y+2,31,y+2,'#eeaa5a' if k=='slats' else steel)
                for x in (2,28):box(x,y+4,x+1,y+5,iv)
            if k=='steel_box':box(9,12,22,17,gold);box(11,14,20,16,night)
        if k=='mat':
            for i in range(1,32,4):line((i,0,i,31),'#509e80');line((0,i,31,i),'#509e80')
            box(1,1,30,3,gold)
            for x in range(2,31,2):line((x,1,x,2),night)
            d.polygon([(3,8),(13,8),(17,13),(15,25),(4,25)],fill='#397099')
            line((5,10,11,10,15,14,14,23,5,23,5,10),iv)
            for x in (22,27):disc(x,24,2,gold);disc(x,24,1,night)
            line((22,22,28,8),ice,2);line((27,22,21,9),light,2)
        if k=='machine_bed':
            box(6,2,14,27,'#91a7ab');box(7,3,13,26,steel)
            for i in range(5,28,4):box(8,i,11,i,ice)
        finish(k)
    for k in ('stud','wheel','dial','guide','core','plate','ticket','lapel','machine','jeans','head','axe','shears','boot','boot_side','laces','toe','drawer','mirror','bag_top'):
        start({'lapel':iv,'boot':'#894829','boot_side':'#713d26','laces':'#844729','toe':'#a85e38',
               'drawer':'#98512f','head':'#f0ca92','bag_top':tan,'mirror':'#749aa8','jeans':'#29445d','core':iv}.get(k,'#dfdfc9'))
        if k in ('stud','wheel','dial','guide','core'):
            if k in ('wheel','stud'):start(night)
            disc(7,7,7,steel if k!='core' else tan);disc(7,7,5,gold if k=='stud' else iv);disc(7,7,3,night)
            if k=='dial':line((8,7,12,3),red,2)
            if k=='wheel':
                for i in range(0,16,4):box(i,7,i+1,8,night)
            if k=='guide':box(0,0,15,5,steel);box(5,3,9,10,night)
        if k=='plate':start(gold);edge(tan);line((3,4,3,11,6,11),night,2);line((13,4,9,4,9,11,13,11),night,2)
        if k=='ticket':
            edge('#d4b68a');box(1,1,14,4,red);box(2,6,6,10,night);box(9,6,12,8,teal)
            for x in (2,4,5,8,11,13):box(x,12,x,14,night)
        if k=='lapel':
            d.polygon([(0,0),(7,15),(15,0)],fill=dark);d.polygon([(4,0),(7,8),(11,0)],fill=gold)
        if k=='machine':
            box(0,0,15,1,light);box(0,13,15,15,'#afbaad');box(9,4,14,10,night)
            for x in (10,12,13):line((x,6,x,8),gold)
            for y in (5,8):line((2,y,6,y),teal,2)
        if k=='head':box(0,0,15,1,'#ffdfaf');box(0,14,15,15,'#be885c');box(13,2,15,13,'#dbad73')
        if k=='jeans':
            for x in (1,13):line((x,0,x,15),'#557990')
            box(0,12,15,14,night);box(1,13,14,13,tan)
        if k=='axe':start(steel);box(0,0,4,15,light);box(5,1,7,14,ice);box(7,10,15,14,'#33505a')
        if k=='shears':
            start(night)
            for x in (4,11):disc(x,11,3,red);disc(x,11,1,night)
            line((3,1,10,9),ice,2);line((12,1,5,9),light,2);disc(8,6,1,gold)
        if k in ('boot','boot_side','toe','laces'):
            edge('#572f24');box(1,12,14,13,tan)
            if k=='laces':
                for i in (2,6,10):line((3,i,12,i+2),iv);line((3,i+2,12,i),gold)
            if k=='boot_side':box(2,2,7,6,'#ac6742');box(3,3,6,5,gold)
            if k=='toe':line((2,11,2,4,5,2,11,2,13,4,13,11),'#e69357')
            if k=='boot':box(1,3,14,4,'#cb7346')
        if k=='drawer':edge('#613720');box(5,4,10,9,night);box(5,4,10,6,gold)
        if k=='mirror':
            start('#8caeb7',32);edge(steel)
            for i in (8,11,24):line((0,i,31,i-6),'#d0e4dc',2 if i==11 else 1)
            line((1,1,1,29),light)
        if k=='bag_top':edge(iv);box(2,2,13,13,'#663f2c');box(4,4,11,11,'#372835')
        finish(k)
    for k in ('blue','rose','jade','oat','gold','brick','ink','ivory','navy'):
        lo,mid,hi=colors(k)
        if k in ('blue','rose','ivory','ink','brick','jade'):
            start(night);box(1,1,14,14,hi);box(2,2,13,13,mid);box(3,2,6,6,night);box(4,3,5,4,ice);box(7,9,9,10,lo);finish('case_'+k)
        if k in ('oat','jade'):
            start(mid);edge(lo);box(1,1,14,2,hi);box(3,6,12,11,iv if k=='jade' else teal)
            line((5,7,5,10,7,10),lo);line((11,7,9,7,9,10,11,10),lo);finish('bag_'+k)
        if k in ('blue','rose','jade','oat','gold'):
            start(mid);box(0,0,15,2,iv);box(0,13,15,15,iv)
            for i in range(4,13,3):line((0,i,15,i-1),hi);line((1,i+1,13,i),lo)
            if k!='oat':finish('thread_'+k)
            if k!='gold':
                start(mid);box(0,0,1,15,lo);box(3,0,4,15,hi);box(13,0,15,15,lo)
                if k in ('blue','oat'):
                    for i in range(1,16,4):line((0,i,15,i),hi)
                else:
                    for i in range(1,16,3):line((i,0,i,15),lo)
                finish('roll_'+k)
        if k in ('brick','blue','jade'):
            for t in ('coat','zip','sleeve'):
                start(mid);edge(lo);line((2,2,13,2),hi)
                if t=='coat':
                    line((3,0,7,5,12,0),iv,2);box(8,7,12,9,lo);box(8,7,12,7,hi)
                if t=='zip':
                    line((8,2,8,14),lo,2);box(2,12,6,13,hi);box(9,12,13,13,hi)
                    for y in (4,7,10):box(7,y,8,y,gold)
                if t=='sleeve':box(2,12,13,13,iv);line((3,3,3,11),hi)
                finish(t+'_'+k)
    for k,bg,hi,lo in [('apple','#d33436','#ff9559','#902435'),('carrot','#f57b32','#ffce57','#b84223'),('pear','#98b640','#f2d756','#57813c')]:
        for top in (True,False):
            start(bg);edge(lo)
            if top:
                box(5,6,10,9,lo);box(8,3,9,7,'#523624');box(3,3,7,6,'#388147');box(3,2,5,3,'#83b748')
            else:box(1,11,14,14,lo);box(3,2,7,4,hi);box(2,4,4,6,hi)
            if k=='carrot':
                for x in (5,10):line((x,1,x,14),lo);line((x+1,1,x+1,14),hi)
            finish(k+('_top' if top else ''))
    for i,k in enumerate(('flour','wheat','sugar','cookie','pie','milk','juice','fuel','charger','phone','map','compass')):
        mid=[tan,gold,teal,'#9a4a2d','#ea7336','#4680ac','#e29225',night,red,teal,'#549470',steel][i]
        start(iv);edge(mid);box(0,1,15,3,mid);box(0,12,15,14,mid);box(3,13,7,13,ice)
        disc(7,7,3,mid)
        if i<=2:line((5,7,7,9,10,5),light,2)
        if k in ('cookie','pie','juice'):
            for x,y in ((5,6),(8,8),(6,9)):box(x,y,x+1,y,night if i==3 else gold)
        if k=='milk':box(5,6,10,9,light);box(6,6,8,7,mid)
        if k=='fuel':box(3,5,12,10,night);line((5,8,9,5,7,9,10,8),gold)
        if k=='charger':line((3,4,4,8,11,8,11,5),night,2)
        if k=='phone':box(5,4,10,11,night);box(6,5,9,9,teal);line((6,8,9,5),ice)
        if k=='map':line((1,6,5,9,10,6,14,10),steel,2);box(8,5,10,7,red)
        if k=='compass':d.polygon([(4,10),(10,4),(8,9)],fill=red);line((5,10,10,5),light)
        finish('pack_'+k)
    for k in ('carton_tools','cartons','top_road','top_pantry','brick'):
        start(steel if k!='top_pantry' else iv);edge(night)
        if k=='carton_tools':box(1,3,14,10,gold);line((3,5,8,10,13,5),night,2);box(2,12,8,13,iv)
        if k=='cartons':
            for y in (0,8):
                box(0,y,15,y+6,red if y else teal);box(0,y,15,y+1,iv);box(6,y+3,10,y+5,iv);box(7,y+4,9,y+4,night)
        if k.startswith('top_'):box(6,0,9,15,tan);line((8,1,8,14),night)
        if k=='brick':box(1,2,14,3,ice);box(3,8,6,9,night)
        finish(k)
    start('#9f5931');edge('#51291e')
    box(1,2,14,14,'#dc9c58');box(2,3,13,13,'#793f2f')
    box(3,4,12,12,'#2d2026');box(4,2,11,5,'#af643d')
    line((6,4,9,4),gold);finish('ankle')
    draw_signs(save)


def draw_signs(save):
    for k,color in zip(SIGNS,['177049','196090','a14124','92415f','087260','9a5922','673643','b6322a','156777','553977']):
        for lit in (False,True):
            bg='#'+color
            gold='#ffbd51';iv='#fff4d1';dark='#152537';mint='#88d1ab'
            im=Image.new('RGB',(32,32),bg);d=ImageDraw.Draw(im)
            def box(x,y,a,b,col):d.rectangle((x,y,a,b),fill=col)
            def line(points,col=iv,width=2):d.line(points,fill=col,width=width)
            def disc(x,y,r,col):d.ellipse((x-r,y-r,x+r,y+r),fill=col)
            d.rectangle((0,0,31,31),outline=dark)
            d.rectangle((1,1,30,30),outline=gold if lit else dark)
            for x in (3,27):
                for y in (3,27):box(x,y,x+1,y+1,iv if lit else dark)
            if k=='grocery':
                disc(12,16,6,iv);disc(19,16,6,iv);box(9,16,22,22,iv)
                box(10,21,14,24,iv);box(17,21,21,24,iv);line((16,12,15,6),gold,2)
                line((17,9,20,6,24,6,22,8,18,9),mint,2);box(9,14,11,16,gold)
            elif k=='general':
                line((9,14,13,7),gold);line((22,14,18,7),gold)
                d.polygon([(6,13),(25,13),(22,24),(9,24)],fill=iv)
                box(5,12,26,14,gold)
                for x in (11,15,19):box(x,16,x+1,21,bg)
            elif k=='hardware':
                line((8,23,20,11),gold,4)
                d.polygon([(7,9),(12,6),(17,6),(26,15),(21,20),(17,16),(18,14),(12,9)],fill=iv)
                line((6,7,10,7),iv)
            elif k=='clothing':
                d.polygon([(5,12),(12,7),(14,7),(16,10),(18,7),(20,7),(26,12),(23,16),(21,15),(21,24),(10,24),(10,15),(8,16)],fill=iv)
                line((11,20,20,20),gold);box(16,13,19,15,bg)
            elif k=='pharmacy':
                box(12,6,19,25,iv);box(6,12,25,19,iv);line((8,16,12,16,14,13,17,19,19,16,23,16),bg,2)
            elif k=='bakery':
                line((9,22,22,9),gold,11);disc(9,22,4,gold);disc(22,9,4,gold)
                for i in (0,4,8):line((9+i,16-i,13+i,20-i),iv,2)
            elif k=='cafe':
                d.rectangle((19,13,25,19),outline=iv,width=2)
                box(7,12,20,20,iv);box(9,21,18,22,iv);line((6,24,23,24),gold)
                for x in (10,15):line((x,9,x+2,7,x,5),gold,2)
            elif k=='fuel':
                box(7,7,18,23,iv);box(9,9,16,14,bg);box(6,23,19,25,iv)
                line((18,17,21,17,21,21,24,21,24,12,21,9),gold)
                box(11,17,14,19,gold)
            elif k=='furniture':
                box(9,8,22,17,iv);box(6,14,25,21,iv);box(8,21,10,24,gold);box(21,21,23,24,gold)
                line((10,14,10,17,21,17,21,14),bg)
            elif k=='tailor':
                for x in (10,21):disc(x,21,4,gold);disc(x,21,2,bg)
                line((12,18,23,6),iv,3);line((19,18,8,6),iv,3);disc(15,14,1,dark)
            if not lit:im=im.point(lambda v:int(v*.73))
            save(k+('_lit' if lit else '_off'),im)


if __name__=='__main__':
    print(generate())

