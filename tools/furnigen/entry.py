"""Sosedi courtyard. The street panel and the handset mount to opposite faces of one block."""
from math import atan2, cos, hypot, pi
from random import Random

from PIL import Image, ImageDraw

import generate_furniture as g
from riverside import cull_internal


P = 'enx_'
SIDES = ('north','south','east','west')


class Model:
    def __init__(self):
        self.parts = []

    def add(self,x,y,z,X,Y,Z,k,front=None,top=None,wall=None,side=None,lit=False):
        faces = {f:P+wall for f in SIDES} if wall else {}
        if front: faces['north']=P+front
        if top: faces['up']=P+top
        if side: faces.update(east=P+side,west=P+side)
        light = ('north','down','east','west') if lit else ()
        self.parts.append(g.Box((x,y,z),(X,Y,Z),P+k,faces=faces,fit=faces.keys(),glow=light))

    def checked(self):
        for i,p in enumerate(self.parts):
            assert all(0<=a<b<=16 for a,b in zip(p.f,p.t)),(p.tex,p.f,p.t)
            for q in self.parts[:i]:
                assert not all(max(a,c)<min(b,d) for a,b,c,d in zip(p.f,p.t,q.f,q.t)),(p.tex,p.f,q.tex,q.f)
        return cull_internal(self.parts)


def panel(on):
    m=Model()
    b=m.add
    b(4.875,1.25,15.25,11.125,11.5,16,'panel_chassis')
    b(4.75,1.5,13.75,11.25,11.5,15.25,'panel_chassis','bezel',side='panel_side')
    b(4.5,11.5,12.875,11.5,12,16,'panel_chassis','panel_cap')
    b(5.5,7.625,13.5,10.5,10.875,13.75,'panel_chassis','camera')
    b(5.75,6,13.5,10.25,7.375,13.75,'panel_chassis','ring' if on else 'ready',lit=on)
    b(5.5,2.25,13.5,8.5,5.75,13.75,'panel_chassis','digits')
    b(8.875,3.875,13.5,10.5,5.625,13.75,'panel_chassis','reader')
    b(8.875,2.375,13.25 if on else 13,10.5,3.625,13.75,'mint' if on else 'panel_btn','accept' if on else 'call',lit=on)
    return m


def phone(on):
    m=Model()
    b=m.add
    b(5.5,2,15.5,10.5,11.5,16,'iron')
    b(5.25,1.75,14.375,10.75,11.75,15.5,'ivory','base')
    b(6,3,14,7.625,4.375,14.375,'gold','answer')
    b(6,5.375,14.125,7.625,9.125,14.375,'steel','speaker')
    b(6.375,9.625,14.125,7.25,10.375,14.375,'mint' if on else 'iron',lit=on)
    for y in (2.125,9):
        b(8,y,12,10.5,y+2.375,14.375,'forest','ear',side='flank')
    b(8.375,4.5,12,10.125,9,13.375,'sea','receiver')
    for x,z in [(6.5,14.625),(9.25,13.125)]:
        b(x,.625,z,x+.5,1.75 if x<8 else 2.125,z+.5,'iron',wall='coil')
    b(6.5,.25,13.125,9.75,.625,13.625,'iron',wall='coil')
    b(6.5,.25,13.625,7,.625,15.125,'iron')
    return m


def lamp(on):
    m=Model()
    b=m.add
    b(3,3,14,13,10,16,'iron',side='flank')
    b(1.25,9,10,14.75,10,14,'forest','cap')
    b(1.75,3.25,10.625,14.25,4.25,14,'forest','brim')
    b(2.25,4.25,11,13.75,9,14,'warm' if on else 'frost',wall='prism_on' if on else 'prism',lit=on)
    for x in (2.5,6,9.5,13):
        b(x,4.25,10.75,x+.5,9,11,'forest')
    for x in (2,13.75):
        b(x,4.25,11,x+.25,9,14,'iron')
    b(3.75,3,11.125,12.25,3.25,13.75,'warm' if on else 'frost',lit=on)
    return m


def locker():
    m=Model()
    b=m.add
    b(1.5,0,6.25,14.5,1,15.75,'iron','foot')
    b(1,1,6,15,14.5,16,'forest','seam',side='locker_side')
    b(.75,14.5,5.375,15.25,15.375,16,'sea','cap',top='lid')
    b(1.625,1.625,5.5,9.625,13.875,6,'sea','parcel')
    for i,y in enumerate((1.625,7.9375)):
        b(9.875,y,5.5,14.375,y+5.9375,6,'ivory','small_'+str(i))
        b(10.375,y+2.375,5.125,11.25,y+3.625,5.5,'iron','latch')
    for y in (2.5,11.5):
        b(1.5,y,5.125,2.125,y+1.5,5.5,'steel','hinge')
    b(7.5,6.625,5,9,9.25,5.5,'iron','scanner')
    b(7.75,6.25,4.75,8.75,6.625,5.5,'gold')
    return m


def notice():
    m=Model()
    b=m.add
    b(.75,1.5,15,15.25,14,16,'iron')
    b(1.5,2.25,14.75,14.5,13.5,15,'gold','cork')
    for x in (.75,14.5):b(x,1.5,14,x+.75,13.5,15,'forest','trim')
    b(.5,13.5,13.5,15.5,14.5,15,'forest','cap')
    b(1.5,1.5,14,14.5,2.25,15,'sea','brim')
    b(2.125,5,14.5,7.625,12.75,14.75,'ivory','poster')
    b(8.125,8,14.5,13.625,12.25,14.75,'ivory','garden')
    b(8.625,3,14.5,13,7.375,14.75,'ivory','paper')
    b(3,2.875,14.5,7,4.625,14.75,'gold','stub')
    for x,y in [(4.625,12.125),(10.75,11.625),(10.625,6.75)]:
        b(x,y,14.25,x+.5,y+.5,14.5,'clay')
    return m


def air(on):
    m=Model()
    b=m.add
    for x in (2,12.5):
        b(x,1,8,x+1.5,2,16,'steel','hinge')
        b(x,2,15,x+1.5,11.5,16,'iron')
        b(x+.125,2,9,x+1.375,2.625,14,'iron')
    b(.5,2.625,8,15.5,12.5,15,'ivory','shell',side='slits')
    b(.25,12.5,7.625,15.75,13.25,15.375,'silver','rim',top='lid')
    b(1.125,3,7.75,10.125,12,8,'iron','fan_run' if on else 'fan')
    b(10.75,8.5,7.75,14.875,11.375,8,'silver','badge')
    b(11.25,7.625,7.75,12.5,8.125,8,'mint' if on else 'iron',lit=on)
    for y in (3.5,4.625,5.75):
        b(11,y,7.25 if on else 7.875,14.75,y+.5,8,'steel','rim')
    b(15.5,4.125,11,16,8.375,14,'steel',side='hinge')
    return m


def tile(k):
    m=Model()
    if k=='brick':
        m.add(0,0,0,16,16,16,'brick',wall='brick',top='capstone')
    elif k=='stone':
        m.add(0,0,0,16,16,16,'stone',wall='edge',top='stone')
    else:
        m.add(0,0,0,16,15,16,'iron',wall='edge',top='void')
        for z in (0,14.5):m.add(0,15,z,16,16,z+1.5,'steel',top='grate_rim')
        for x in (0,14.5):m.add(x,15,1.5,x+1.5,16,14.5,'iron')
        for i in range(8):
            x=1.875+1.625*i
            m.add(x,15,1.5,x+.875,16,14.5,'steel',top='bar')
    return m


TOGGLES={'entry_panel':panel,'entry_phone':phone,'porch_light':lamp,'air_unit':air}
FIXED={'parcel_locker':locker,'notice_case':notice,'entry_tile':lambda:tile('stone'),
       'court_brick':lambda:tile('brick'),'boot_grate':lambda:tile('grate')}


def generate():
    paint()
    count=0
    for key,fn in (TOGGLES|FIXED).items():
        for active in ([False,True] if key in TOGGLES else [False]):
            name=key+('_on' if active else '')
            model=fn(active) if key in TOGGLES else fn()
            parts=model.checked()
            g.write_model(name,parts,parts[0].tex)
            count+=1
    return count



def paint():
    rng=Random(330)
    def save(key,img):
        g.DEFAULT_TEX[P+key]=g.NS+P+key
        img.save(g.TEX_DIR/(P+key+'.png'))

    palette={
        'iron':'172531 253843 435866', 'steel':'465e69 728891 b5c1bf',
        'forest':'0c3839 145456 2c7571', 'sea':'18615e 248780 58aea0',
        'gold':'cc7821 f7af3e ffdf83', 'clay':'9b4534 ca5938 f28b59',
        'silver':'859898 b6c5c0 e6e6d5', 'ivory':'b6b9a7 e4e3cd fdf9df',
        'mint':'5ac897 96ffd0 dfffda', 'warm':'ffaa40 ffe994 ffffe2',
        'frost':'7b999c b4c9c4 edf0d7'}
    for key,colors in palette.items():
        lo,c,hi=['#'+v for v in colors.split()]
        img=Image.new('RGB',(16,16),c)
        d=ImageDraw.Draw(img)
        d.line((0,0,15,0),fill=hi)
        d.line((0,15,15,15),fill=lo)
        d.line((1,1,6,1),fill=hi)
        d.line((11,14,15,14),fill=lo)
        save(key,img)

    ink='#142633'; navy='#263d46'; silver='#b9cac8'; white='#fffae5'; tan='#edddae'
    gold='#ffbd40'; red='#da5739'; mint='#91ffcc'; sea='#1d746c'; pale='#dae3d4'
    def sheet(c):
        nonlocal im,d
        im=Image.new('RGB',(32,32),c)
        d=ImageDraw.Draw(im)
    im=d=None
    def r(a,b,c,e,color):d.rectangle((a,b,c,e),color)
    def edge(c,lo,hi):
        sheet(c)
        r(0,0,31,1,hi);r(0,1,1,30,hi)
        r(30,2,31,31,lo);r(0,30,31,31,lo)
    def pin(x,y):
        r(x,y,x+2,y+2,ink);r(x,y,x+1,y+1,silver);r(x+1,y+1,x+1,y+1,navy)
    for k,color in [('bezel','#839998'),('flank','#536b76'),('seam','#132e32'),('trim','#1b665f'),
                    ('base','#dfdac0'),('ear','#145856'),('receiver','#258279'),('shell','#d7daca'),
                    ('locker_side','#195251'),('cap','#21655d'),('brim','#2b7569'),('rim','#acb9ae'),
                    ('foot','#283e48'),('lid','#90a7a5'),('latch',navy),('hinge','#8d9f9e'),('bar','#819098')]:
        hi={'shell':white,'base':white,'lid':pale,'hinge':pale,'rim':white}.get(k,'#72b0a1' if k in ('cap','brim','ear','trim','receiver') else '#aabad0')
        edge(color,ink,hi)
        if k in ('bezel','flank','trim','ear','base','locker_side','hinge','shell','lid'):
            for x in (2,27):
                for y in (2,27):pin(x,y)
        if k=='locker_side':
            for y in (6,9,12):
                r(6,y,25,y+1,ink);r(6,y+1,25,y+1,sea)
            r(7,22,18,23,gold);r(20,22,24,23,tan)
        if k=='lid':
            for y in (8,13,18,23):r(6,y,25,y,'#738e91');r(6,y-1,25,y-1,pale)
        if k in ('ear','receiver'):
            for y in range(10,24,4):r(6,y,25,y+1,'#0e4544')
        if k=='bar':
            r(0,0,6,31,silver);r(26,0,31,31,'#485a60')
        if k=='shell':
            r(21,0,21,31,'#667d83');r(22,0,22,31,white)
            for y in range(19,29,3):r(23,y,29,y+1,ink)
        if k=='foot':
            r(3,8,7,23,silver);r(24,8,28,23,silver)
        if k=='flank':
            for y in range(7,16,3):r(7,y,23,y+1,ink)
        if k=='hinge':
            r(0,9,31,11,ink);r(0,22,31,24,ink);r(9,0,15,31,silver)
        if k=='latch':r(9,6,21,26,silver);r(12,9,19,23,ink)
        if k=='cap':r(2,7,29,12,'#339587');r(23,7,27,12,'#82c4aa')
        if k=='brim':r(6,5,25,11,gold)
        if k=='rim':r(0,16,31,31,'#718289')
        save(k,im)
    edge(ink,'#0c1820','#445966')
    for radius,c in [(8,silver),(6,navy),(5,'#164d60'),(3,ink)]:
        d.ellipse((10-radius,16-radius-4,10+radius,16+radius+4),c)
    r(7,9,9,13,white);r(12,19,14,22,'#69c9cf')
    for y in range(6,27,6):r(21,y,28,y+2,'#59717a')
    r(2,3,4,5,red)
    save('camera',im)
    for active in (False,True):
        edge('#0e292e',ink,sea)
        if active:
            for x,h in enumerate([5,12,23,11,19,14,8]):r(4+3*x,16-h//2,5+3*x,16+h//2,mint)
            r(26,8,27,23,gold)
        else:
            for x in (8,12,16,20):r(x,13,x+2,17,'#67dcbc')
        save('ring' if active else 'ready',im)
        edge(mint if active else gold,'#764724',white)
        d.line([(6,13),(6,9),(11,6),(21,6),(25,9),(25,13)],ink,width=4)
        r(5,11,10,16,ink);r(21,11,26,16,ink)
        r(10,21,21,24,ink)
        save('accept' if active else 'call',im)
        edge('#fff7bb' if active else '#c2d8d1','#b58f53' if active else '#819799',white)
        for x in range(3,30,3):
            r(x,2,x,28,'#ffdb7c' if active else '#9cb2ac')
            r(x+1,7,x+1,20,white)
        save('prism_on' if active else 'prism',im)
    sheet(ink)
    glyphs=['010110010010111','111001111100111','111001111001111','101101111001001','111100111001111',
            '111100111101111','111001010010010','111101111101111','111101111001111','000101010101000','111101101101111','001001101010010']
    for i,bits in enumerate(glyphs):
        x=2+i%3*10;y=1+i//3*8
        r(x,y,x+7,y+6,'#7f9399' if i<9 else sea);r(x,y,x+7,y,silver)
        for n,bit in enumerate(bits):
            if bit=='1':r(x+2+n%3,y+1+n//3,x+2+n%3,y+1+n//3,white)
    save('digits',im)
    for k in ('reader','scanner','badge'):
        edge(navy if k!='badge' else sea,ink,silver)
        if k=='reader':
            for rad in (6,11,16):d.arc((5-rad,16-rad,5+rad,16+rad),302,58,mint,2)
            r(24,11,27,20,gold)
        elif k=='scanner':
            r(5,6,26,16,ink);r(9,10,22,11,mint);r(8,21,22,25,silver)
        else:
            for y in (8,15,22):d.line([(4,y),(13,y),(17,y-4),(26,y-4)],white,width=3)
            r(23,21,26,26,gold)
        save(k,im)
    for k in ('speaker','slits','coil'):
        edge('#67818a' if k=='speaker' else pale if k=='slits' else navy,navy,silver)
        if k=='coil':
            for y in range(2,32,5):d.line((0,y,31,y+3),silver,width=2)
        else:
            for y in range(4,29,4):r(6,y,25,y+1,ink)
        save(k,im)
    edge('#d59e39','#b16722',gold)
    r(8,14,15,19,navy);r(12,8,17,19,navy);r(16,6,24,10,navy);r(22,6,26,13,navy);r(5,18,11,24,navy)
    save('answer',im)
    edge('#25776f','#103634','#51a699')
    r(6,7,22,21,'#cc863e');r(7,7,22,10,gold);r(12,7,15,14,tan);r(8,16,16,19,white)
    r(9,17,13,17,ink);r(9,18,11,18,ink);r(5,25,22,25,'#60af96')
    save('parcel',im)
    for i in range(2):
        edge('#e6dfc3','#8a9389',white)
        r(7,6,24,10,ink);r(7,11,24,11,silver)
        r(16,17,27,26,sea);r(18,19,20,24,white)
        for x in range(i+1):r(23+x*2,19,23+x*2,24,white)
        save('small_'+str(i),im)
    sheet('#a7693e')
    for _ in range(90):
        x,y=rng.randrange(32),rng.randrange(32)
        r(x,y,x+1,y,rng.choice(['#955539','#c48855']))
    save('cork',im)
    edge(white,tan,white)
    r(2,1,29,6,red);r(5,3,24,4,tan)
    # A missing-cat flyer with a distinctive pair of ears.
    r(5,8,26,22,'#86bbb2')
    r(9,13,22,20,navy);r(9,10,11,14,navy);r(20,10,22,14,navy)
    r(11,15,13,16,gold);r(18,15,20,16,gold);r(15,18,16,18,'#ff9b72')
    r(5,24,25,24,navy);r(8,26,21,26,navy)
    for x in range(5,28,4):r(x,28,x,31,silver)
    save('poster',im)
    edge('#a8d1be',sea,white)
    d.ellipse((18,3,27,13),gold)
    r(2,20,29,29,sea)
    for x in (4,13,19):
        r(x+3,12,x+4,23,navy);r(x,10,x+6,16,'#3f855e');r(x+1,7,x+5,13,'#6fa348')
    r(5,25,25,26,white)
    save('garden',im)
    edge(white,tan,white);r(3,4,27,7,sea)
    for y in (11,14,17,20,23):r(4,y,rng.randrange(17,29),y,'#546a77')
    r(21,20,26,26,red)
    save('paper',im)
    edge(gold,'#a96230',tan)
    for x in range(3,29,4):r(x,7,x+1,22,navy)
    save('stub',im)
    frames=Image.new('RGB',(32,256))
    for f in range(8):
        sheet('#e2e4cf')
        for x in range(32):
            for y in range(32):
                dx,dy=x-15.5,y-15.5
                dist=hypot(dx,dy)
                if dist>15.8:continue
                a=atan2(dy,dx)
                c=ink
                if cos(5*a+dist*.29-f*pi/4)>.03:c='#67868b'
                if dist>13.7:c=navy
                if dist<3.5:c=silver
                if dist<1.6:c=ink
                if int(dist) in (7,11,15) or (abs(dx)<.8 or abs(dy)<.8) and dist>3:c='#b0beb9'
                im.putpixel((x,y),tuple(bytes.fromhex(c[1:])))
        frames.paste(im,(0,f*32))
        if f==0:save('fan',im)
    save('fan_run',frames)
    (g.TEX_DIR/(P+'fan_run.png.mcmeta')).write_bytes(b'{"animation":{"frametime":2,"interpolate":false}}\n')
    sheet('#705447')
    for j in range(4):
        for x in range(-8*(j%2),32,16):
            y=j*8
            c=rng.choice(['#b96145','#b6664b','#ac573e','#b15840','#bd674c'])
            r(x,y,x+14,y+6,c);r(x,y,x+14,y,'#d17d58');r(x,y+6,x+14,y+6,'#924931')
            for _ in range(3):
                dx=rng.randrange(1,13);dy=rng.randrange(1,6)
                r(x+dx,y+dy,x+dx+1,y+dy,rng.choice(['#c77250','#9f5039']))
    save('brick',im)
    for k in ('stone','capstone','edge'):
        edge('#c6bcaa' if k=='stone' else '#c67253' if k=='capstone' else '#a19784','#827c70' if k!='capstone' else '#9b513b','#e2d9bf' if k!='capstone' else '#d48362')
        for _ in range(62):
            x,y=rng.randrange(2,29),rng.randrange(2,29)
            c=rng.choice(['#9b9186','#f4e3c2','#99877a','#aaa695']) if k!='capstone' else rng.choice(['#984d37','#d78a64'])
            r(x,y,x+rng.randrange(1,3),y+rng.randrange(2),c)
        save(k,im)
    sheet(ink)
    for y in (7,14,21,28):r(0,y,31,y+1,navy)
    save('void',im)
    edge('#526975',ink,silver)
    for x in (2,27):r(x,10,x+2,19,ink);r(x,10,x+1,16,silver)
    save('grate_rim',im)
    paint_strict_panel(save)


def paint_strict_panel(save):
    """R39-aligned strict industrial graphite redesign for entry_panel (leaves other entry blocks untouched)."""
    ink, dark, body, mid, edge_c, steel = '#141b20', '#1f282e', '#323c43', '#46535c', '#63727c', '#8a99a0'
    teal, teal2, scr, mint, nfc = '#1c6e68', '#289f8e', '#0f252e', '#b9ffd1', '#c3e6dc'
    brass, red, grn, wht = '#cfa45e', '#a84638', '#2d7a64', '#e6f4ea'
    def mk(w, h, bg, hi=None, lo=None):
        im = Image.new('RGB', (w, h), bg)
        d = ImageDraw.Draw(im)
        if hi: d.line([(0,0),(w-1,0)], fill=hi); d.line([(0,0),(0,h-1)], fill=hi)
        if lo: d.line([(0,h-1),(w-1,h-1)], fill=lo); d.line([(w-1,0),(w-1,h-1)], fill=lo)
        return im, d
    # Chassis & idle call-button sides (16x16)
    im, d = mk(16, 16, dark, mid, ink); save('panel_chassis', im)
    im, d = mk(16, 16, body, edge_c, ink); save('panel_btn', im)
    # Brushed graphite front bezel (32x32)
    im, d = mk(32, 32, body, edge_c, ink)
    for y in range(1, 31):
        if y % 3 == 0: d.line([(1,y),(30,y)], fill='#2d363d')
    d.rectangle((1,1,30,30), outline=dark)
    d.line([(2,2),(2,29)], fill=mid); d.line([(29,2),(29,29)], fill=dark)
    for sx, sy in ((2,2),(29,2),(2,29),(29,29)): d.point((sx, sy), fill=ink)
    save('bezel', im)
    # Panel side wall with subtle ventilation slots (16x32)
    im, d = mk(16, 32, '#283138', mid, ink)
    for y in range(6, 16, 3):
        d.line([(4,y),(11,y)], fill=ink); d.line([(4,y+1),(11,y+1)], fill=mid)
    save('panel_side', im)
    # Strict dark graphite visor cap with slim R39 teal trim (32x16)
    im, d = mk(32, 16, dark, mid, ink)
    d.rectangle((2,5,29,9), fill=teal); d.line([(2,5),(29,5)], fill=teal2)
    save('panel_cap', im)
    # Upper module: compact optical camera + perforated speaker grille (64x32, power-of-2, matches 5x3.25 ratio)
    im, d = mk(64, 32, dark, mid, ink)
    cx, cy = 18.5, 15.5
    for y in range(32):
        for x in range(64):
            dist = hypot(x - cx, (y - cy) * 1.18)
            if dist < 10.6:
                col = ink if dist > 9.3 else (edge_c if dist > 7.4 else (ink if dist > 5.4 else '#10202b'))
                if dist < 3.8: col = '#0a141c'
                d.point((x, y), fill=col)
    d.rectangle((15,11,17,13), fill='#98c6ce'); d.point((15,14), fill='#5b8f9c'); d.rectangle((21,18,22,19), fill='#265263')
    d.rectangle((4,4,6,5), fill=red)
    for y in range(6, 26, 4):
        d.rectangle((36,y,58,y+1), fill=ink); d.line([(36,y+2),(58,y+2)], fill='#2d3840')
    save('camera', im)
    # OLED display: ready & ring (64x16, matches 4.5x1.375 ratio)
    for active in (False, True):
        im, d = mk(64, 16, scr, mid, ink)
        d.rectangle((1,1,62,3), fill=teal2 if active else teal)
        if active:
            for i, h in enumerate([3, 6, 9, 5, 9, 7, 4]):
                bx = 10 + i * 6
                d.rectangle((bx, 10 - h//2, bx+3, 10 + (h-1)//2), fill=mint)
            d.rectangle((53,5,57,13), fill=brass)
        else:
            for i in range(4):
                bx = 16 + i * 9
                d.rectangle((bx, 8, bx+5, 10), fill='#6eb8b0')
        save('ring' if active else 'ready', im)
    # Anti-vandal recessed metallic keypad 3x4 with clean X and check (32x32)
    im, d = mk(32, 32, ink)
    glyphs = ['010110010010111','111001111100111','111001111001111','101101111001001',
              '111100111001111','111100111101111','111001010010010','111101111101111',
              '111101111001111','000101010101000','111101101101111','001001101010010']
    for i, bits in enumerate(glyphs):
        kx, ky = 2 + (i % 3) * 10, 1 + (i // 3) * 8
        bg = red if i == 9 else (grn if i == 11 else mid)
        hi = '#cb6556' if i == 9 else ('#45a389' if i == 11 else edge_c)
        lo = '#69261d' if i == 9 else ('#1a4d3f' if i == 11 else dark)
        d.rectangle((kx,ky,kx+7,ky+6), fill=bg)
        d.line([(kx,ky),(kx+7,ky)], fill=hi); d.line([(kx,ky+6),(kx+7,ky+6)], fill=lo)
        for n, bit in enumerate(bits):
            if bit == '1': d.point((kx + 2 + n % 3, ky + 1 + n // 3), fill=wht)
    save('digits', im)
    # Contactless NFC reader (32x32, exact R39 wave style)
    im, d = mk(32, 32, dark, mid, ink)
    for y in range(4, 28):
        for x in range(4, 28):
            u, v = x / 32.0, y / 32.0
            dist = hypot((u - 0.28) * 1.3, v - 0.5)
            if u > 0.36 and abs(v - 0.5) < u * 0.52 and int(dist * 14) % 2 == 0 and dist < 0.68:
                d.point((x, y), fill=nfc)
    d.rectangle((6,13,7,18), fill=teal2)
    save('reader', im)
    # Call / Accept button (32x32)
    for active in (False, True):
        im, d = mk(32, 32, teal2 if active else body, mint if active else edge_c, teal if active else ink)
        fg = wht if active else brass
        d.line([(7,14),(10,9),(21,9),(24,14)], fill=fg, width=3)
        d.rectangle((6,12,11,17), fill=fg); d.rectangle((20,12,25,17), fill=fg)
        d.rectangle((10,21,21,23), fill=mint if active else steel)
        save('accept' if active else 'call', im)


if __name__=='__main__':
    generate()

