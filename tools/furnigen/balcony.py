"""Balcony and facade components. Local -Z looks out to the street, +Z points at the wall."""
from PIL import Image, ImageDraw

import generate_furniture as g
from riverside import cull_internal


P = 'bal_'


class Model:
    def __init__(self):
        self.parts = []

    def add(self,x,y,z,X,Y,Z,k,front=None,top=None,wrap=None,both=None,side=None,rot=None):
        d = {}
        if wrap: d.update({f:P+wrap for f in ('north','south','east','west')})
        if both: d.update(north=P+both,south=P+both)
        if front: d['north']=P+front
        if top: d['up']=P+top
        if side: d.update(east=P+side,west=P+side)
        self.parts.append(g.Box((x,y,z),(X,Y,Z),P+k,faces=d,fit=d.keys(),rot=rot))

    def checked(self):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=16 for a,b in zip(p.f,p.t)),(p.tex,p.f,p.t)
            for q in self.parts[:i]:
                if p.rot or q.rot:continue
                assert not all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)),(p.tex,p.f,q.tex,q.f)
        static=[p for p in self.parts if not p.rot]
        return cull_internal(static)+[p for p in self.parts if p.rot]


def fascia():
    m=Model()
    b=m.add
    b(0,8,11,16,10,16,'basalt',front='arris')
    b(0,10,10.5,16,14.875,16,'stone',front='face')
    b(0,14.875,10,16,16,16,'chalk',front='edge',top='tread')
    b(0,9.875,10,16,10.5,10.5,'brass')
    return m


def railing(style):
    m=Model()
    b=m.add
    glass=style=='glass'
    b(0,14.5,13.5,16,16,16,'jade' if not glass else 'ivory',both='top_rail' if not glass else 'white_rail')
    b(0,1.5,14,16,2.5,15.5,'ink',both='low_rail')
    for x in (.25,14.25):
        b(x,0,13.5,x+1.5,1.5,16,'steel','bolt')
        b(x+.125,2.5,14,x+1.375,14.5,15.5,'ink',wrap='post')
    if glass:
        b(1.625,2.5,14.625,14.375,14.5,14.875,'pane_blue',both='pane_blue')
        for x in (1.625,13.125):
            for y in (3.125,12.375):b(x,y,14.25,x+1.25,y+1.5,14.625,'steel','bolt')
    else:
        for x in (4,7.625,11.25):b(x,2.5,14.375,x+.75,14.5,15.125,'jade',wrap='post')
        b(1.625,8,13.75,14.375,8.75,14,'jade')
        b(6.375,6.875,13.5,9.625,10,13.75,'ink','diamond')
    if style=='flowers':
        for x in (2,12.75):
            b(x,4.75,6.5,x+1.25,5.5,14,'ink',side='brace')
            b(x,5.5,13,x+1.25,8,14,'steel','bolt')
        b(1.25,5.5,7.25,14.75,6.25,12.875,'earth')
        b(.875,6.25,6.875,15.125,9.625,13,'clay',front='vines',side='end')
        b(.5,9.625,6.5,15.5,10.375,13.375,'peach','pot_rim',top='soil')
        for i,(x,y,z,k) in enumerate([(1,11.875,7,'ruby'),(5.5,12.75,8.75,'cream'),(10,12,7,'ruby')]):
            b(x,10.375,z,x+4.25,y,z+4,'fern',wrap='leaf',top='leaves')
            b(x+.625,y,z+.375,x+3.625,y+2.25,z+3.375,'bloom_'+k,wrap='bloom_'+k,top='petal_'+k)
        for x,h in ((2,7.625),(11.125,6.75)):
            b(x,h,6.125,x+2.25,11.25,6.5,'fern',both='leaf_drop')
    return m


def window(opened):
    m=Model()
    b=m.add
    for y in (0,15):b(0,y,13.5,16,y+1,16,'ivory',both='track',top='runner')
    for x in (0,15):b(x,1,14,x+1,15,16,'ivory',wrap='jamb')
    for x,z,k in ((1,15,'pane_cool'),(1 if opened else 7.5,14,'pane_clear')):
        b(x,1,z,x+.625,15,z+.875,'ivory',both='jamb')
        b(x+6.875,1,z,x+7.5,15,z+.875,'ivory',both='jamb')
        b(x+.625,1,z+.375,x+6.875,15,z+.625,k,both=k)
    x=7.875 if opened else 14.375
    b(x,6.5,13.5,x+.625,9.5,14,'brass','catch')
    return m


def line(full):
    m=Model()
    b=m.add
    for x in (0,14.5):
        b(x,0,13.5,x+1.5,1.5,16,'jade','bolt')
        b(x+.25,1.5,14,x+1.25,14.5,15,'steel',wrap='tube')
        b(x,14.5,13.75,x+1.5,15,15.25,'brass')
    b(1.25,13,14.25,14.75,13.5,14.75,'rope')
    if full:
        b(2.875,4.25,13.875,8.5,12.875,15,'linen',both='tee')
        for x in (1.5,8.5):
            b(x,9.375,14,x+1.375,12.25,14.875,'saffron',both='sleeve')
        b(10.375,3,14,14.125,12.875,14.875,'blue',both='towel')
    for x in ((3.125,7.625,10.625,13.25) if full else (1.75,2.875,12.625,13.75)):
        b(x,12.25,13.5,x+.625,14.5,13.875,'clay',both='pin')
        b(x,12.875,13.875,x+.625,14.125,14.25,'brass')
    return m


def awning(out):
    m=Model()
    b=m.add
    b(0,13.5,14.75,16,15.25,16,'ink',front='track')
    for x in (.5,14.25):
        b(x,10.75,14.75,x+1.25,13.5,16,'steel','hinge')
    if not out:
        b(0,11.375,11.75,16,14.375,14.75,'clay',both='roll',top='canvas')
        b(0,10.25,11.625,16,11.375,12.5,'ink',both='trim')
    else:
        # A continuous 22.5 degree pitch. Border, valance and roll remain separate.
        b(0,13.25,.875,16,14.25,14.5,'canvas',top='canvas',both='roll',side='seam',
          rot=('x',-22.5,[0,14.25,14.5]))
        b(0,7.5,1.5,16,8.5,2.875,'jade',both='trim')
        b(0,6,1.5,16,7.5,2.125,'clay',both='valance')
        for x in (1.125,14.125):
            b(x,12.25,1.625,x+.75,13,14.5,'steel',side='seam',
              rot=('x',-22.5,[0,14.25,14.5]))
    return m


def pipe(part):
    m=Model()
    b=m.add
    def tube(a,bottom):
        b(6.25,a,10.875,9.75,bottom,14.375,'zinc',wrap='pipe')
    def clamp(y):
        b(5.75,y,10.375,10.25,y+1.5,15,'ink',wrap='collar')
        b(6.875,y,15,9.125,y+1.5,16,'steel')
        b(7.375,y+.125,10,8.625,y+1.375,10.375,'brass','bolt')
    if part=='middle':
        tube(0,10.5);clamp(10.5);tube(12,16)
    elif part=='top':
        tube(0,4);clamp(4);tube(5.5,8)
        b(5,8,9.5,11,10.5,15.375,'steel',wrap='sump')
        b(4,10.5,8,12,14.5,16,'zinc',wrap='hopper')
        b(3.5,14.5,7.5,12.5,16,16,'ink',front='rim',top='inlet')
    else:
        tube(12,16);clamp(10.5);tube(7,10.5)
        b(6.25,5.25,9,9.75,7,14.375,'steel')
        b(6.25,4,5,9.75,7.5,9,'zinc',side='bend')
        b(5.875,3.625,2,10.125,7.875,5,'ink','mouth',side='collar')
        b(6.25,4,9,9.75,5.25,12,'steel')
    return m


TOGGLES={'balcony_window':window,'laundry_line':line,'striped_awning':awning}
FIXED={'balcony_rail':lambda:railing('metal'),'balcony_glass':lambda:railing('glass'),
       'flower_rail':lambda:railing('flowers'),'balcony_edge':fascia,
       'rain_pipe':lambda:pipe('middle'),'rain_hopper':lambda:pipe('top'),'rain_shoe':lambda:pipe('bottom')}


def generate():
    paint()
    count=0
    for key,fn in (TOGGLES|FIXED).items():
        for active in ([False,True] if key in TOGGLES else [False]):
            name=key+('_on' if active else '')
            model=fn(active) if key in TOGGLES else fn()
            parts=model.checked()
            g.write_model(name,parts,parts[0].tex,'translucent' if key in ('balcony_glass','balcony_window') else 'cutout')
            count+=1
    return count





def paint():
    def save(key,img):
        g.DEFAULT_TEX[P+key]=g.NS+P+key
        img.save(g.TEX_DIR/(P+key+'.png'))

    palette={
        'ink':'101e2b 203442 355261','jade':'0e4848 156464 399685',
        'steel':'2c4655 587782 9ab0ae','ivory':'b2b29f e4e3ce fff7db',
        'brass':'99522c df9337 ffdf79','zinc':'304c5d 507b8c 93bfc0',
        'stone':'a49986 c7bc9e f3e5bf','chalk':'b1ad98 e7debc fffbdb',
        'basalt':'525757 767e7a a1a699','earth':'4d3025 753d2c 975137',
        'clay':'8e382c c75936 ef8446','peach':'b14731 e88452 ffbb72',
        'fern':'183e33 347052 88af59',
        'linen':'ccbfa0 f4efd7 fffdf3',
        'saffron':'c67527 eca437 ffd776','blue':'344770 5274a0 8ac6c4',
        'rope':'906748 d3b984 fbf1cd'}
    for key,colors in palette.items():
        lo,c,hi=['#'+v for v in colors.split()]
        img=Image.new('RGB',(16,16),c)
        d=ImageDraw.Draw(img)
        d.line((0,0,15,0),fill=hi)
        d.line((0,15,15,15),fill=lo)
        d.line((1,1,6,1),fill=hi)
        d.line((10,14,15,14),fill=lo)
        save(key,img)

    def start(bg,n=16):
        nonlocal im,d
        im=Image.new('RGBA' if isinstance(bg,tuple) else 'RGB',(n,n),bg)
        d=ImageDraw.Draw(im)
    def box(x,y,a,b,c):d.rectangle((x,y,a,b),fill=c)
    def stripes(*colors):
        for i,col in enumerate(colors):box(0,i*16//len(colors),15,(i+1)*16//len(colors)-1,col)
    def finish(key):save(key,im)
    im=d=None
    night='#132835';steel='#3b5967';aqua='#8cbbbc';light='#c7dcd6';white='#fff9dc'
    amber='#f6aa45';jade='#22776e';gold='#ffdf86';rust='#a3402d';clay='#d96138'
    mint='#54ac94'; linen='#eee3c5'; slate='#565e5e'
    for k,colors in {
        'arris':(slate,'#93968a','#777d74','#494f4f'),
        'edge':(white,'#eae2c7','#d4c7a6','#a49884'),
        'pot_rim':('#ffbd75','#f48b52',clay,rust),
        'top_rail':('#7ed2ae',mint,jade,jade,'#135153','#0e3943'),
        'white_rail':(white,linen,'#dfd4b8','#a6a893','#636e6f'),
        'low_rail':('#5a8190',steel,'#203946',night),
        'track':(white,linen,'#bfc1b2',steel,night),
        'runner':(slate,white,steel,linen,'#888778',white,slate),
        'brace':(aqua,steel,night),'rim':(aqua,steel,night,amber,rust),
        'trim':(white,linen,'#d7c194',rust,'#732c28'),
        'collar':(steel,night,night,'#213d4a',night),
        'sump':(night,'#364c5a',steel,'#648992','#354555'),
        'seam':('#ffc579',clay,rust,'#782e31')}.items():
        start(night);stripes(*colors)
        box(1,1,5,2,colors[0])
        box(11,13,14,14,colors[-1])
        if k in ('collar','sump','rim'):box(2,2,3,11,aqua);box(4,3,5,12,steel)
        finish(k)
    for k,colors in {
        'pipe':('#344f61','#598497','#8fbbbe','#79a9b5','#547f90','#476f80','#35576c','#243e50'),
        'tube':(night,steel,aqua,light,'#6794a1',steel),
        'post':('#0c303b','#22525b','#3e827b','#163f49','#132c3b'),
        'jamb':('#879699',white,linen,'#dad2b7','#9ea298'),
        'catch':(rust,amber,gold,amber,'#aa642a'),
        'pin':('#924829','#ffbc60',gold,'#de732d',rust)}.items():
        start(night)
        for i,col in enumerate(colors):box(i*16//len(colors),0,(i+1)*16//len(colors)-1,15,col)
        if k=='pipe':box(4,3,4,9,light);box(11,12,12,15,'#367277')
        else:box(0,0,15,1,colors[-1]);box(0,14,15,15,colors[0])
        if k in ('pin','catch'):box(2,6,13,8,steel);box(4,6,7,7,light)
        finish(k)
    for k in ('bolt','hinge','diamond','mouth','inlet'):
        start(steel);box(0,0,15,1,aqua);box(0,14,15,15,night)
        if k=='diamond':
            start(night)
            for x,y,r,c in [(8,8,8,jade),(8,8,6,amber),(8,8,4,night),(8,8,2,gold)]:
                d.polygon([(x,y-r),(x-r,y),(x,y+r),(x+r,y)],fill=c)
        elif k in ('mouth','inlet'):
            box(1,1,14,14,aqua);box(2,2,13,13,night);box(3,3,12,10,'#081822')
            if k=='inlet':
                for x in (4,8,12):box(x,2,x,13,steel)
            else:box(5,12,10,12,'#487778')
        else:
            if k=='hinge':box(2,1,13,13,night);box(3,1,12,12,jade)
            box(4,3,11,12,night);box(4,3,11,10,amber);box(5,3,10,4,gold);box(6,6,9,7,rust)
        finish(k)
    start('#588493')
    for x in (1,5,9,13):box(x,1,x+1,14,'#335365');box(x+1,2,x+1,12,aqua)
    box(0,0,15,1,night);box(0,13,15,15,steel);box(0,12,15,12,amber)
    finish('hopper')
    start('#34586f')
    for i,c in enumerate([night,steel,'#6999a5',aqua,'#6999a5',steel]):
        d.line((2*i-4,0,15,19-2*i),fill=c,width=2)
    finish('bend')
    for k,bg,hi,lo in [('face','#c9bc9e','#e7d8b8','#a39685'),('tread','#e5dbb9',white,'#c7bfaa'),
                       ('end',clay,'#f5964d',rust),('soil','#523527','#a4713b','#322421')]:
        start(bg);box(0,0,15,1,lo);box(0,15,15,15,hi)
        for x,y in [(2,5),(10,9),(6,12),(12,4)]:
            box(x,y,x+1,y,hi);box(x+2,y-1,x+2,y,lo)
        if k=='end':box(1,2,2,13,hi);box(13,2,14,13,lo)
        if k=='face':box(0,0,0,15,lo);box(1,2,1,12,hi)
        finish(k)
    start(clay,32);box(0,0,31,5,rust);box(0,28,31,31,'#89392c')
    for x in range(0,32,8):
        d.line((x,10,x+4,18,x+8,10),fill='#ffb560',width=2)
        box(x+3,9,x+5,12,'#f38c42');box(x+1,22,x+6,23,rust)
    finish('vines')
    for name,color in [('blue',(52,133,156,118)),('clear',(141,193,201,45)),('cool',(108,174,197,78))]:
        start(color,32)
        d.rectangle((0,0,31,31),outline=(53,99,112,162))
        box(1,1,30,1,(221,251,245,174))
        for t,wd,a in [(13,2,99),(20,4,111),(44,2,84)]:
            d.line((0,t,t,0),fill=(217,251,249,a),width=wd)
        box(1,29,30,30,(72,128,144,105))
        finish('pane_'+name)
    for k in ('leaf','leaves','leaf_drop'):
        start((0,0,0,0) if k=='leaf_drop' else '#204638')
        for y in range(0,16,5):
            for x in ([4 if y%2 else 8] if k=='leaf_drop' else range(-1+(y%3),16,5)):
                j=(x+3*y+(3 if k=='leaves' else 0))%4
                box(x-1,y,x+3,y+3,['#337047','#457849','#81a54f','#25533e'][j])
                box(x,y,x+2,y,'#b4ce61' if j==2 else '#80aa54')
                box(x+1,y+2,x+4,y+4,'#224a37' if j==3 else '#427341')
        if k=='leaf_drop':box(7,0,8,13,'#356043')
        finish(k)
    for k,lo,mid,hi in [('ruby','#951c40','#e83255','#ff8069'),('cream','#c8812d','#ffe799','#fffde8')]:
        for top in (True,False):
            start((0,0,0,0))
            if top:
                box(1,3,14,12,lo)
                box(4,1,11,14,lo)
            else:
                box(4,2,11,15,lo)
                box(1,5,14,14,lo)
                box(6,0,9,3,mid)
                box(2,1,5,5,hi)
                box(11,1,13,6,mid)
            for x,y in ([(4,5),(11,5),(8,10)] if top else [(3,9),(11,6),(9,12)]):
                box(x-3,y-2,x+3,y+3,mid);box(x-2,y-4,x+2,y+4,mid)
                box(x-2,y-4,x,y-2,hi);box(x+1,y-2,x+3,y,hi)
                box(x-1,y,x+1,y+1,amber if k=='cream' else gold);box(x,y+3,x+2,y+4,lo)
            finish(('petal_' if top else 'bloom_')+k)
    start('#f7efd4',32)
    for x in (1,28):box(x,0,x+1,31,'#d7c7af')
    box(0,30,31,30,'#bdaf9c');box(6,0,25,1,'#da9135');box(10,2,21,3,amber)
    box(16,9,16,20,steel)
    d.polygon([(14,10),(7,17),(14,17)],fill=clay);d.polygon([(18,12),(18,17),(24,17)],fill=jade)
    d.polygon([(6,19),(24,19),(21,21),(10,21)],fill=night);box(10,23,17,23,aqua)
    finish('tee')
    start('#f1a63e');box(0,0,15,1,gold);box(0,12,15,15,'#c5732b');box(0,12,15,12,linen);finish('sleeve')
    start('#5887aa',32)
    for i in range(2,32,8):
        box(i,0,i+3,31,'#356183');box(0,i,31,i+3,'#87babe')
        for x in range(2,32,8):box(x,i,x+3,i+3,'#5892a6')
    box(0,26,31,27,white);box(0,29,31,29,linen);box(30,0,31,31,'#426a8b')
    finish('towel')
    for k in ('canvas','roll','valance'):
        start(linen,32)
        for x in (0,16):
            box(x,0,x+7,31,'#d65438');box(x,0,x,31,rust);box(x+6,0,x+7,31,'#ef7849')
            box(x+8,0,x+8,31,'#daa783');box(x+10,0,x+11,31,white)
            if k=='canvas':
                box(x,30,x+7,31,rust);box(x+8,30,x+15,31,'#c39d78')
                for i in range(2,29,5):box(x+1,i,x+1,i+1,'#e4784b')
            if k=='roll':box(x,0,x+7,4,'#ff9569');box(x+8,1,x+15,4,white);box(x,27,x+15,31,'#973a2c')
            if k=='valance':
                box(x,0,x+15,4,'#ae432c');box(x,27,x+15,30,'#762d25')
                for j in range(0,16,4):box(x+j,21,x+j+1,23,amber)
        finish(k)


if __name__=='__main__':
    print(generate())
