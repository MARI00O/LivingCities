"""Original 16x16 pixel-art textures for LivingCities furniture (Stage 8).

Imported by generate_furniture.py. Every texture is drawn here procedurally with a fixed seed, so running the
generator twice gives identical files. No external art is used.
"""
import math
import random
from PIL import Image

T = (0, 0, 0, 0)


def rgb(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def mix(c, k):
    """Lightens (k > 0) or darkens (k < 0) a colour by a factor."""
    r, g, b, a = c
    if k >= 0:
        return (int(r + (255 - r) * k), int(g + (255 - g) * k), int(b + (255 - b) * k), a)
    k = -k
    return (int(r * (1 - k)), int(g * (1 - k)), int(b * (1 - k)), a)


def blend(c1, c2, t):
    return tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(4))


def new(color=T, size=16):
    return Image.new("RGBA", (size, size), color)


def rect(img, x0, y0, x1, y1, color):
    """Fills the inclusive pixel rectangle."""
    for y in range(max(0, y0), min(img.height - 1, y1) + 1):
        for x in range(max(0, x0), min(img.width - 1, x1) + 1):
            img.putpixel((x, y), color)


def px(img, x, y, color):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), color)


# ------------------------------------------------------------------------------------------------ materials

WOODS = {
    "oak": "#b48b56",
    "spruce": "#76563a",
    "birch": "#d8c897",
    "dark_oak": "#4b3221",
    "cherry": "#9a4b34",
    "white": "#e9e5dc",
}

FABRICS = {
    "beige": "#cdb58f",
    "gray": "#8d9196",
    "charcoal": "#3b3e44",
    "red": "#a63232",
    "blue": "#33569a",
    "green": "#4e7a43",
    "yellow": "#d4a832",
    "pink": "#d98ca5",
}

FINISHES = {
    "white": "#e9ecee",
    "steel": "#a9b0b7",
    "black": "#2b2d31",
    # Stage 8 fix: painted colours for appliances and garden pieces (toaster, grill, cooler).
    "red": "#b8352f",
    "blue": "#2f62b0",
    "green": "#3f8a4a",
    "yellow": "#e0b23a",
}


# Hand-placed figure. Each four-row board has a separate natural edge.
# Keep these seam positions in sync with the joinery UVs.
GRAIN = [
    "4555543444444554",
    "3233444432223433",
    "3332233334333233",
    "1211122211122211",
    "4445544443344455",
    "3322334344322233",
    "2333333223321034",
    "1122111222111122",
    "3444445554433444",
    "4332223334443322",
    "2223334433333332",
    "2211122111222211",
    "4555344444444554",
    "3333343332122334",
    "2222333223333343",
    "1211221112221111",
]
WOOD_RAMP = {
    "oak":      "705035 87613a 987541 ad8953 ba965c c8a567",
    "spruce":   "432a21 543720 64472b 745234 815e3e 926f4c",
    "birch":    "98845f b39e70 c6b380 d4c18e dece9e e8dba9",
    "dark_oak": "261a15 352016 40291b 4c3120 5c3d29 6b4931",
    "cherry":   "522b26 6a342a 804537 985440 ad624b be7458",
    "white":    "b1a99c c4bfb3 d7d1c7 e5dfd4 eee9dc f9f5e9"
}


def wood(name):
    ramp = [rgb(c) for c in WOOD_RAMP[name].split()]
    index = list(WOODS).index(name)
    img = new()
    for y in range(16):
        for x in range(16):
            sx = (x + index * 3 + (y // 4) * index) % 16
            sy = (y + 4 * index) % 16
            img.putpixel((x, y), ramp[int(GRAIN[sy][sx])])
    return img


def fabric(name):
    base = rgb(FABRICS[name])
    rnd = random.Random("fabric" + name)
    img = new(base)
    for y in range(16):
        for x in range(16):
            k = 0.06 if (x + y) % 2 == 0 else -0.04
            if (x // 2 + y // 2) % 2 == 0:
                k += 0.02
            img.putpixel((x, y), mix(base, k + rnd.uniform(-0.025, 0.025)))
    return img


def finish(name):
    base = rgb(FINISHES[name])
    rnd = random.Random("finish" + name)
    img = new(base)
    for y in range(16):
        streak = rnd.uniform(-0.04, 0.04) if name == "steel" else 0
        for x in range(16):
            k = streak + rnd.uniform(-0.015, 0.015) + (0.05 - y * 0.006 if name != "steel" else 0)
            img.putpixel((x, y), mix(base, k))
    # soft highlight on the top-left (glossy paint)
    if name != "steel":
        for i in range(5):
            px(img, 1 + i, 1, mix(base, 0.12))
    return img


def chrome():
    img = new()
    for y in range(16):
        for x in range(16):
            k = 0.35 * math.sin((x + y * 0.3) / 2.2)
            img.putpixel((x, y), mix(rgb("#9ea5ad"), k))
    return img


def porcelain():
    base = rgb("#f2f4f5")
    img = new(base)
    rnd = random.Random("porcelain")
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, -0.02 - y * 0.004 + rnd.uniform(-0.01, 0.01)))
    for i in range(4):
        px(img, 2 + i, 2, (255, 255, 255, 255))
    return img


def countertop():
    """Graphite stone. Keep the four boundaries identical so adjacent slabs tile."""
    rng = random.Random("graphite")
    img = new(rgb("#454b50"),32)
    for y in range(31):
        for x in range(31):
            v = .021*math.sin(2*math.pi*(2*x+y)/31) + .014*math.cos(2*math.pi*(x-y)/31)
            c = mix(rgb("#454c51"), v + rng.uniform(-.022,.025))
            r = rng.random()
            if r < .055:
                c = rng.choice((rgb("#6c7476"),rgb("#86847b"),rgb("#323b40"),rgb("#555f64")))
            px(img,x,y,c)
    for i in range(31):
        px(img,31,i,img.getpixel((0,i)))
        px(img,i,31,img.getpixel((i,0)))
    px(img,31,31,img.getpixel((0,0)))
    return img


def bath_enamel():
    img = new(rgb("#f0f3f2"), 32)
    rng = random.Random("ivory glaze")
    for x in range(32):
        for y in range(32):
            # Soft neutral ceramic, independent from the kitchen appliances.
            c = blend(rgb("#fffdf4"), rgb("#c9d7dd"), .58*y/31 + .12*x/31)
            px(img,x,y,mix(c,rng.uniform(-.009,.009)))
    return img


def satin_steel():
    img = new()
    tones = ("8497a4","c0cfd1","eaf4ee","d4e4e6","94a9b5","69838f","47616c","637984",
             "93a4ad","c5d5d7","fcfaf3","d4dedf","afbec6","8294a0","576e79","364e5b")
    for y in range(16):
        for x in range(16):
            px(img,x,y,mix(rgb(tones[(x+y//6)%16]), -.08*y/16))
    return img


def spa_mosaic():
    img = Image.new("RGBA",(64,8),rgb("#acced1"))
    rng = random.Random("pool tile")
    for i in range(16):
        c = rgb(rng.choice(("257782","388e97","56adae","226270","409e9c")))
        rect(img,i*4,1,i*4+2,6,c)
        rect(img,i*4,1,i*4+2,1,mix(c,.32))
        rect(img,i*4,6,i*4+2,6,mix(c,-.23))
    rect(img,0,0,63,0,rgb("#e5c27e"))
    rect(img,0,7,63,7,rgb("#91704b"))
    return img


def shower_tiles():
    img = Image.new("RGBA",(32,64),rgb("#8cb3b4"))
    rng = random.Random("turquoise shower")
    for row in range(8):
        for i in range(-1,4):
            x,y = i*8+(row%2)*4,row*8
            col = mix(rgb("#287581"),rng.uniform(-.14,.11))
            rect(img,x,y,x+6,y+6,col)
            rect(img,x,y,x+6,y,mix(col,.14))
            rect(img,x,y+6,x+6,y+6,mix(col,-.15))
            px(img,x+1,y+1,mix(col,.17))
    return img


def bath_water():
    """Single translucent sprite for the entire waterline, including both halves of a tub."""
    rng = random.Random("hot spring")
    img = Image.new("RGBA", (64,32))
    for y in range(32):
        for x in range(64):
            d = min(x,y,63-x,31-y)
            k = .052*math.sin(y*.95 + math.sin(x*.45)) + rng.uniform(-.022,.025)
            c = blend(rgb("#287d91",195),rgb("#59cecf",155),min(1,d/5))
            px(img,x,y,mix(c,k))
    for _ in range(37):
        x,y = rng.randrange(1,63),rng.randrange(1,31)
        rect(img,x,y,x+rng.randrange(1,6),y,rgb("#c6f7ed",rng.randrange(85,165)))
    for x,y in ((3,2),(4,7),(9,3),(7,6),(52,21),(56,25),(49,24),(54,26),(59,23)):
        rect(img,x,y,x+2,y+2,rgb("#e6ffff",195))
        px(img,x+1,y+1,rgb("#9ddfdf",145))
    return img


def shower_glass():
    """Subtle reflections and a band of etched glass. No painted frame at the block join."""
    img = Image.new("RGBA",(32,64),rgb("#b7e0e9",36))
    for y in range(64):
        for x in range(32):
            d = x + y//2
            c = rgb("#a7dce5",34)
            if d in (10,11,12,16,36,37,44):
                c = rgb("#efffff",81)
            if 35 <= y <= 44:
                c = rgb("#d5f4ed",98 if y%2 else 115)
            if y in (33,46):
                c = rgb("#f2ffff",152)
            if x in (0,31) or y in (0,63):
                c = rgb("#bbebf6",130)
            px(img,x,y,c)
    for x,y in ((6,24),(15,17),(25,20),(26,16),(16,28),(11,50),(20,52),(8,15)):
        px(img,x,y,rgb("#ffffff",166))
        px(img,x,y+1,rgb("#398d9d",106))
    return img


def rain_plate():
    img = new(rgb("#4b636d"))
    for x in range(2,15,3):
        for y in range(2,15,3):
            px(img,x,y,rgb("#172b35"))
            px(img,x,y+1,rgb("#dae6e4"))
    return img


def porcelain_drain():
    img = new(rgb("#dee9eb"),32)
    for y in range(32):
        for x in range(32):
            d = min(x,y,31-x,31-y)
            r = math.hypot(x-15.5,y-15.5)
            c = blend(rgb("#91b4bd"),rgb("#f3f7f4"),min(1,d/8))
            if r < 3.8:
                c = rgb("#91a3a9" if y < 16 else "#586f7d")
            if r < 2.8:
                c = rgb("#2e454d" if (x+y)%2 else "#4b717c")
            px(img,x,y,c)
    return img


def silver_mirror():
    """Silvered glass with a reflected window, not a live world texture."""
    img = new(rgb("#9abac9"),32)
    for x in range(32):
        for y in range(32):
            c = blend(rgb("#d4edf1"), rgb("#7292aa"), (x+2*y)/93)
            if (x-1)%10==0 or (y-3)%10==0:
                c = mix(c,.13)
            if 12 <= x+y <= 16 or x+y in (19,20,42,43):
                c = mix(c,.37)
            if min(x,y,31-x,31-y)==0:
                c = mix(c,-.17)
            px(img,x,y,c)
    return img


def amber_flask():
    img = new(rgb("#825333"))
    rect(img,1,1,14,14,rgb("#bc7438"))
    rect(img,2,1,3,14,rgb("#e9ac5b"))
    rect(img,3,4,12,11,rgb("#fff2cf"))
    rect(img,6,6,9,8,rgb("#a34d3f"))
    rect(img,5,10,10,10,rgb("#755030"))
    return img


def laundry_porthole():
    """Stepped glass door. The rim and the laundry share projection across all strips."""
    img = new(rgb("#324653"),32)
    for y in range(32):
        for x in range(32):
            r = math.hypot(x-15.5,y-15.5)
            c = blend(rgb("#173049"),rgb("#36738a"),y/32)
            if r >= 14.5:
                c = rgb("#465764" if y>17 else "#a5b1b8")
            elif r >= 12.75:
                c = rgb("#becdd0" if x+y>30 else "#eff7f3")
            elif r >= 10.875:
                c = rgb("#15232d")
            else:
                if y > 16+int(2.4*math.sin(x/3)):
                    c = rgb("#3aabad" if x<16 else "#dc895a")
                if y > 19+int(1.7*math.cos(x/2)):
                    c = rgb("#c8e4e4" if x%5 else "#86bdc8")
                if y > 22+int(1.75*math.sin(x/2)):
                    c = rgb("#4c8db0")
                if 20<=x+y<=22 or x+y==25:
                    c = mix(c,.31)
                if r > 9.875:
                    c = mix(c,-.19)
            px(img,x,y,c)
    for x,y in [(10,15),(19,14),(20,19),(13,19),(9,18),(22,18),(15,22)]:
        px(img,x,y,rgb("#e8ffff"))
        px(img,x+1,y,rgb("#d6f3ef"))
    return img


def laundry_display():
    img = Image.new("RGBA",(32,12),rgb("#10232e"))
    mint = rgb("#83f3db")
    for x,rows in [(3,("111","101","101","101","111")),
                   (10,("101","101","111","001","001")),
                   (15,("111","100","111","001","111"))]:
        for y,row in enumerate(rows):
            for i,b in enumerate(row):
                if b=="1":
                    px(img,x+i,y+3,mint)
    for y in (4,6):
        px(img,7,y,mint)
    for x in (3,7,11,15,19):
        rect(img,x,9,x+2,9,rgb("#68baa9" if x<12 else "#37545f"))
    for i in range(4):
        rect(img,25+i,3+i//2,25+i,8-i//2,rgb("#ffd57e"))
    return img


def city_desktop():
    """Sunset over the river, lit offices, dock and desktop shortcuts."""
    img = Image.new("RGBA", (64, 32))
    sky = ["453064","58366f","653c79","794385","8d4986","a34e85","b65682","ce5c7d",
           "e66a74","f4786c","fc8b67","ff9e67","ffb36b","ffc57b","ffcf88","ffda96"]
    for y, col in enumerate(sky):
        rect(img, 0, y, 63, y, rgb(col))
    for y in range(3, 16):
        for x in range(32, 49):
            if (x-40)**2 + (y-10)**2 <= 37:
                px(img, x, y, rgb("fff4b6" if y < 10 else "ffdb88"))
    for x, y, size in [(9, 6, 8), (12, 5, 3), (30, 11, 8), (45, 7, 9), (57, 3, 4), (22, 8, 6)]:
        rect(img, x, y, x+size, y, rgb("ffab8b"))
    rng = random.Random("riverfront")
    for x in range(0, 64, 3):
        rect(img, x, rng.randrange(10, 16), x+2, 19, rgb("995476"))
    for x, w, top in [(0, 8, 12), (9, 4, 9), (14, 5, 6), (19, 3, 11), (23, 5, 14),
                      (29, 4, 13), (33, 6, 16), (39, 3, 17), (43, 4, 14), (47, 6, 10),
                      (54, 4, 13), (58, 5, 8)]:
        col = rgb("212542" if x % 2 else "343057")
        rect(img, x, top, x+w, 19, col)
        rect(img, x, top, x, 19, mix(col, .18))
        if top <= 10:
            rect(img, x+2, top-2, x+2, top-1, col)
        for u in range(x+1, x+w, 2):
            for v in range(top+1, 19, 2):
                if rng.randrange(3):
                    px(img, u, v, rgb(rng.choice(("ffbe71", "ffc996", "63bfcd"))))
    for y in range(20, 29):
        rect(img, 0, y, 63, y, blend(rgb("e37181"), rgb("252752"), (y-20)/8))
        for x in range(64):
            if rng.randrange(3):
                px(img, x, y, mix(img.getpixel((x, 39-y)), -.08))
        rect(img, 40-rng.randrange(1, 5), y, 40+rng.randrange(1, 6), y, rgb("ffb26b" if y % 2 else "ffda86"))
    for y in (2, 7, 12):
        rect(img, 2, y, 4, y+2, rgb("ffc957" if y == 7 else "6be5e1"))
        rect(img, 2, y, 3, y, rgb("fff1cb"))
        rect(img, 2, y+3, 5, y+3, rgb("ffe8dd"))
    rect(img, 0, 29, 63, 31, rgb("121e34"))
    for x, c in enumerate(("54d4ee", "ffbb61", "71e3c2", "a689fe", "ff816a")):
        rect(img, 2+x*4, 30, 3+x*4, 31, rgb(c))
    rect(img, 58, 30, 61, 30, rgb("dde6ea"))
    return img


def laptop_dashboard():
    """Small finance window, chart and a column of recent documents."""
    img = Image.new("RGBA", (64, 32), rgb("154760"))
    for y in range(28):
        rect(img, 0, y, 47, y, blend(rgb("0b2643"), rgb("218d91"), y/27))
    for x in (2, 4, 6):
        px(img, x, 1, rgb("88e5dd"))
    rect(img, 39, 1, 45, 1, rgb("d3f0ef"))
    rect(img, 4, 5, 44, 24, rgb("14314b"))
    rect(img, 3, 4, 43, 23, rgb("eff3e8"))
    rect(img, 3, 4, 43, 6, rgb("73d7cf"))
    for x, c in [(4, "e55553"), (6, "ffde82"), (8, "237079")]:
        px(img, x, 5, rgb(c))
    rect(img, 3, 7, 12, 23, rgb("24516a"))
    for y in range(9, 22, 3):
        rect(img, 5, y, 10, y, rgb("71c6ca"))
    rect(img, 15, 9, 23, 9, rgb("284c65"))
    for y in (12, 16, 20):
        rect(img, 15, y, 40, y, rgb("c3dbd8"))
    for i, h in enumerate([3, 7, 5, 8, 10]):
        rect(img, 16+i*3, 21-h, 17+i*3, 20, rgb("f28b50" if i == 2 else "20989b"))
    for y in (9, 12, 15, 18):
        rect(img, 33, y, 39, y, rgb("55819a"))
    rect(img, 19, 26, 28, 26, rgb("97ebe5"))
    return img


def office_standby():
    img = Image.new("RGBA", (64, 32), rgb("0d1421"))
    for y in range(28):
        for x in range(48):
            c = blend(rgb("263949"), rgb("0d1421"), y/27)
            px(img, x, y, mix(c, .048 if x+y in (15, 16, 20, 21, 22, 23, 24, 44) else 0))
    return img


def trackpad():
    img = new(rgb("637382"))
    for y in range(1, 15):
        rect(img, 1, y, 14, y, blend(rgb("a9bacc"), rgb("8c9fb1"), y/15))
    rect(img, 1, 4, 14, 4, rgb("728594"))
    rect(img, 8, 1, 8, 3, rgb("728594"))
    rect(img, 1, 1, 14, 1, rgb("c6d6df"))
    return img


def office_keys():
    """Four rows of individual key caps. On a north-facing desk the typist sees +X to the left."""
    img = Image.new("RGBA", (64, 32), rgb("182230"))
    for row, widths in enumerate(((4,)*13 + (8,), (6,) + (4,)*11 + (10,),
                                  (8,) + (4,)*10 + (12,), (5, 5, 5, 26, 5, 5, 4, 5))):
        x, y = 2, 1+row*8
        for i, width in enumerate(widths):
            color = "506073" if width == 4 else "85989e"
            if (row, i) in ((0, 0), (1, 12)):
                color = "ec8850"
            if row == 3 and width > 20:
                color = "64c6bc"
            c = rgb(color)
            rect(img, x, y, x+width-2, y+5, mix(c, -.4))
            rect(img, x, y, x+width-2, y+4, c)
            rect(img, x, y, x+width-2, y, mix(c, .27))
            if width < 18:
                px(img, x+1, y+2, rgb("c8dee9"))
            x += width
    return img.transpose(Image.Transpose.ROTATE_180)


def case_fans(active):
    img = Image.new("RGBA", (16, 64), rgb("192534"))
    for x in range(16):
        for y in range(40):
            if (x+y) % 2:
                px(img, x, y, rgb("101623"))
            dy = y - (14 if y < 22 else 30)
            dx = x-7.5
            r = dx*dx + dy*dy
            if 24 <= r < 43:
                c = blend(rgb("71ffe2"), rgb("557bea"), (dy+7)/14) if active else rgb("4a5a66")
                px(img, x, y, c)
            elif r < 24 and (r < 4 or (math.atan2(dy, dx) + r/38) % 1.05 < .6):
                px(img, x, y, rgb("416584" if active else "283643"))
    rect(img, 2, 2, 4, 3, rgb("70ffdc" if active else "a59369"))
    for x in (8, 12):
        rect(img, x, 2, x+1, 3, rgb("0c0c14"))
        rect(img, x, 4, x+1, 4, rgb("576b7e"))
    return img


def office_vents():
    img = new(rgb("2b3541"))
    for y in range(1, 15, 2):
        for x in (1, 6, 11):
            rect(img, x, y, x+3, y, rgb("111923"))
            rect(img, x, y+1, x+3, y+1, rgb("465465"))
    return img


def desk_mat():
    img = new(rgb("233441"), 32)
    for y in range(32):
        for x in range(32):
            if min(x, y, 31-x, 31-y) == 0:
                c = "508788"
            elif (x+y) % 10 == 0:
                c = "304452"
            else:
                c = "243743" if (x+y) % 2 else "21323e"
            px(img, x, y, rgb(c))
    return img


def office_report():
    img = new(rgb("fff9e9"), 32)
    rect(img, 3, 3, 28, 5, rgb("288483"))
    rect(img, 3, 8, 17, 9, rgb("415669"))
    for y in range(12, 28, 3):
        rect(img, 3, y, 12 + y % 4, y, rgb("91a2ae"))
    for i, h in enumerate((5, 10, 8, 14)):
        rect(img, 18+3*i, 26-h, 19+3*i, 25, rgb("e38a4a" if i == 2 else "419598"))
    return img.transpose(Image.Transpose.ROTATE_180)


def office_controls():
    img = Image.new("RGBA", (32, 16), rgb("192533"))
    rect(img, 2, 1, 14, 6, rgb("76cfc5"))
    rect(img, 4, 3, 11, 3, rgb("27636c"))
    rect(img, 4, 5, 7, 5, rgb("27636c"))
    for x, color in [(18, "92a4b8"), (22, "ff9056"), (27, "6be299")]:
        rect(img, x, 3, x+2, 5, rgb(color))
    return img


def index_cards():
    img = Image.new("RGBA", (32, 32), rgb("414e57"))
    for i, c in enumerate(("f69e5d", "57bdbd", "7097dc")):
        y = 8*i
        rect(img, 1, y+1, 30, y+6, rgb("fff1cd"))
        rect(img, 1, y+1, 6, y+6, rgb(c))
        rect(img, 9, y+2, 21+i*3, y+2, rgb("566374"))
        rect(img, 9, y+4, 15+i, y+4, rgb("939da1"))
    return img


def seat_mesh():
    img = new(rgb("384658"))
    for y in range(16):
        for x in range(16):
            px(img, x, y, rgb(("283645", "3e5060", "26303d", "485e6d")[(3*x+y) % 4]))
    return img


def glass():
    img = new((200, 225, 235, 70))
    for i in range(16):
        px(img, i, 15 - i, (255, 255, 255, 120))
        px(img, i, 13 - i, (255, 255, 255, 90))
    rect(img, 0, 0, 15, 0, (230, 240, 245, 150))
    rect(img, 0, 15, 15, 15, (230, 240, 245, 150))
    return img


def water():
    img = new((60, 130, 200, 150))
    rnd = random.Random("water")
    for y in range(16):
        for x in range(16):
            if rnd.random() < 0.12:
                img.putpixel((x, y), (140, 200, 240, 170))
    return img


def mirror():
    img = new(rgb("#b8cdd6"))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), blend(rgb("#d9e9ef"), rgb("#8fa9b5"), (y + x * 0.4) / 22))
    for i in range(10):
        px(img, 3 + i, 12 - i, rgb("#f4fbfd"))
        px(img, 4 + i, 12 - i, rgb("#e6f2f6"))
    return img


def screen_off():
    img = new(rgb("#15171b"))
    for i in range(6):
        px(img, 9 + i, 1 + i, rgb("#2a2e35"))
        px(img, 10 + i, 1 + i, rgb("#23272d"))
    return img


LOUNGE_COLORS = {
    "beige": "#d2b998", "gray": "#89949c", "charcoal": "#424452", "red": "#a44743",
    "blue": "#39668f", "green": "#377467", "yellow": "#daa043", "pink": "#d58893",
}


def upholstery(name, padded=False):
    """Woven cloth plus a companion atlas of boxed cushions and arm fronts."""
    base = rgb(LOUNGE_COLORS[name])
    rng = random.Random("living-room/" + name)
    size = 64 if padded else 32
    img = new(base, size)
    for y in range(size):
        for x in range(size):
            k = (.024 if (x + y) % 2 else -.025) + rng.uniform(-.031, .031)
            if (x + y * 2) % 13 < 2:
                k += .027
            px(img, x, y, mix(base, k))
    if not padded:
        return img

    def pad(x0, y0, w, h):
        for y in range(h):
            for x in range(w):
                edge = min(x, w - 1 - x, y, h - 1 - y)
                k = (.095 - .14 * y / h) * min(edge / 4, 1)
                if edge == 0:
                    k = -.23
                elif edge == 1:
                    k = .19 if y < h - 2 else .06
                elif edge == 2:
                    k = -.06 if (x + y) % 3 else -.15
                elif edge == 3:
                    k -= .054
                if edge < 3 and min(x, w - x - 1) + min(y, h - y - 1) < 3:
                    k = -.18
                col = img.getpixel((x0 + x, y0 + y))
                px(img, x0 + x, y0 + y, mix(col, k))

    pad(0, 0, 48, 32)    # back
    pad(48, 0, 16, 32)   # arm
    pad(0, 32, 32, 32)   # seat
    pad(32, 32, 32, 12)  # welt
    pad(32, 44, 32, 20)  # lumbar support
    for cx in (12, 24, 36):
        for y in range(-4, 5):
            for x in range(-4, 5):
                d = abs(x) + abs(y)
                if d > 4:
                    continue
                q = img.getpixel((cx+x, 15+y))
                k = (-.36 if d < 2 else -.18 if d == 2 else (-.085 if y <= 0 else .09))
                px(img, cx+x, 15+y, mix(q, k))
        px(img, cx, 14, mix(base, .24))
    return img


def throw_pillow():
    """Two hand-pieced diamond patterns. First half ivory, second half petrol blue."""
    img = Image.new("RGBA", (32, 16))
    for start, palette in [(0, ("f1dfbd", "b15c38", "e2a04b", "285461")),
                           (16, ("255260", "ecc57a", "bd6048", "f7e6bd"))]:
        colors = [rgb(c) for c in palette]
        for x in range(16):
            for y in range(16):
                d = abs(x - 7.5) + abs(y - 7.5)
                edge = min(x, y, 15 - x, 15 - y)
                key = 3 if d <= 2 else 2 if d <= 4 else 1 if d in (6, 11) else 0
                k = (.04 if (x+y)%2 else -.035) + (.1 if y < 5 else -.09 if y > 11 else 0)
                if edge == 0:
                    k = -.28
                elif edge == 1:
                    k += .1
                px(img, x+start, y, mix(colors[key], k))
    return img


def tv_screen_on():
    """Original pixel skyline at dusk, with a reflection on the river."""
    img = Image.new("RGBA", (64, 36))
    rng = random.Random("riverfront")
    for y in range(36):
        col = (blend(rgb("#434183"), rgb("#ed7181"), y / 12) if y < 12 else
               blend(rgb("#ed7181"), rgb("#ffcb77"), (y-12) / 11) if y < 23 else
               blend(rgb("#c26778"), rgb("#183e62"), (y-23) / 12))
        rect(img, 0, y, 63, y, col)
    for x, y, w in [(0, 5, 14), (9, 4, 8), (26, 8, 10), (28, 7, 4), (47, 10, 12), (53, 9, 9)]:
        rect(img, x, y, x+w, y, rgb("#ff9a91"))
    for y in range(-5, 6):
        half = int(math.sqrt(29 - y*y))
        rect(img, 40-half, 15+y, 40+half, 15+y, rgb("#fff2ad"))
    for x in range(0, 64, 3):
        h = rng.randrange(3, 10)
        rect(img, x, 24-h, x+2, 24, rgb("#9a5673"))
    for x, y, width, tint in [(0, 13, 6, "3a3860"), (6, 9, 5, "473f6c"), (11, 14, 3, "332e52"),
                               (14, 6, 6, "293557"), (20, 12, 5, "504069"), (25, 16, 3, "303554"),
                               (28, 19, 5, "503d65"), (47, 17, 5, "413960"), (52, 12, 4, "303859"),
                               (56, 7, 5, "202f50"), (61, 11, 4, "353455")]:
        rect(img, x, y, x+width-1, 24, rgb(tint))
        rect(img, x+width-1, y, x+width-1, 24, rgb("#725073"))
        for j in range(y+2, 23, 3):
            for i in range(x+1, x+width-1, 2):
                px(img, i, j, rgb(rng.choice(("ffca75", "ffc181", "7594a8", "57618c"))))
    rect(img, 15, 4, 18, 5, rgb("#283355"))
    rect(img, 16, 1, 16, 4, rgb("#283355"))
    px(img, 16, 1, rgb("#ff9b61"))
    rect(img, 58, 4, 58, 6, rgb("#233253"))
    for i in (34, 45):
        rect(img, i, 19, i, 24, rgb("#403957"))
        for dx in range(-5, 6):
            px(img, i+dx, 19+min(2,abs(dx)), rgb("#514164"))
    rect(img, 0, 22, 63, 23, rgb("#252943"))
    for i in range(1, 64, 4):
        px(img, i, 22, rgb("#ffcb79"))
    for y in range(25, 36):
        for x in range(64):
            if rng.random() < .33:
                c = img.getpixel((x, 47-y))
                px(img, x, y, blend(img.getpixel((x,y)), c, .62))
        half = rng.randrange(2, 7)
        rect(img, 40-half, y, 40+half, y, rgb("ffb365" if y % 2 else "ef8676"))
        if y % 3 != 0:
            rect(img, 38, y, 40+rng.randrange(1,4), y, rgb("#ffe18a"))
    return img


def tv_standby():
    img = Image.new("RGBA", (64, 36))
    for y in range(36):
        for x in range(64):
            k = x + y
            col = blend(rgb("#25303f"), rgb("#0c111d"), (x+2*y)/133)
            if 24 <= k <= 32 or 36 <= k <= 37:
                col = mix(col, .085)
            px(img, x, y, col)
    return img


def tv_rear():
    img = new(rgb("#292b33"), 32)
    for x in range(2,31,2):
        rect(img, x, 2, x, 6, rgb("#0e141e"))
        px(img, x, 7, rgb("#494b4e"))
    for x in (2, 29):
        for y in (10, 28):
            px(img, x, y, rgb("#11141e"))
    rect(img, 5, 15, 14, 24, rgb("#121a23"))
    for y in (17, 20):
        rect(img, 6, y, 9, y+1, rgb("#c0a376"))
        rect(img, 11, y, 13, y+1, rgb("#566b80"))
    rect(img, 19, 16, 26, 21, rgb("#989a94"))
    for x in (20,22,23,25):
        rect(img, x, 17, x, 19, rgb("#363436"))
    return img


def stereo_face():
    img = Image.new("RGBA", (32,16), rgb("#1e222b"))
    rect(img, 0, 0, 31, 0, rgb("#565b60"))
    rect(img, 2, 4, 19, 10, rgb("#10151d"))
    for i,h in enumerate((2,3,1,3,4,2,1,2)):
        rect(img, 3+i*2, 9-h, 3+i*2, 9, rgb("#56beb1"))
    for x in (3,7,11,15):
        rect(img, x, 13, x+1, 13, rgb("#868480"))
    rect(img, 23, 4, 28, 11, rgb("#797a78"))
    rect(img, 22, 5, 29, 10, rgb("#b6b3a5"))
    rect(img, 23, 5, 28, 9, rgb("#56585d"))
    px(img, 26, 5, rgb("#f8c963"))
    return img


def computer_screen_on():
    img = new(rgb("#2f6db5"))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), blend(rgb("#3d86d6"), rgb("#1f4f8a"), y / 15))
    rect(img, 0, 14, 15, 15, rgb("#1b1f26"))
    px(img, 1, 14, rgb("#4fc3f7"))
    rect(img, 3, 3, 12, 10, rgb("#f4f6f8"))
    rect(img, 3, 3, 12, 3, rgb("#5b6470"))
    px(img, 12, 3, rgb("#e35d5d"))
    for y in (5, 7, 9):
        rect(img, 4, y, 4 + (y * 3) % 7 + 3, y, rgb("#8a96a3"))
    rect(img, 1, 1, 2, 2, rgb("#ffd54f"))
    return img


def keyboard():
    img = new(rgb("#2c2f34"))
    for y in range(2, 14, 3):
        for x in range(1, 15, 2):
            rect(img, x, y, x, y + 1, rgb("#5a5f67"))
    return img


def books():
    img = new(rgb("#3a2617"))
    rnd = random.Random("books")
    colors = ["#a63232", "#33569a", "#4e7a43", "#d4a832", "#6b3f8f", "#d97b29", "#2e8a8a", "#e0dccf"]
    x = 0
    while x < 16:
        w = rnd.choice((1, 2, 2, 3))
        c = rgb(rnd.choice(colors))
        top = rnd.randrange(0, 4)
        rect(img, x, top, x + w - 1, 15, c)
        rect(img, x, top + 3, x + w - 1, top + 3, mix(c, 0.3))
        rect(img, x + w - 1, top, x + w - 1, 15, mix(c, -0.25))
        x += w
    return img


def goods():
    img = new()
    rnd = random.Random("goods")
    colors = ["#e04848", "#f2c14e", "#4b8bd6", "#6cc06a", "#f08a3c", "#c06ad1", "#ffffff"]
    for x0 in range(0, 16, 4):
        c = rgb(rnd.choice(colors))
        h = rnd.randrange(8, 15)
        rect(img, x0, 16 - h, x0 + 2, 15, c)
        rect(img, x0, 16 - h + 2, x0 + 2, 16 - h + 3, (255, 255, 255, 255))
        rect(img, x0 + 2, 16 - h, x0 + 2, 15, mix(c, -0.25))
    return img


def frozen():
    img = new(rgb("#dfeef7"))
    rnd = random.Random("frozen")
    for y0 in range(0, 16, 5):
        for x0 in range(0, 16, 5):
            c = rgb(rnd.choice(["#4b8bd6", "#e04848", "#f2c14e", "#6cc06a", "#ffffff"]))
            rect(img, x0, y0, x0 + 3, y0 + 3, c)
            rect(img, x0, y0, x0 + 3, y0, mix(c, 0.4))
    return img


def quilt(name):
    """32 by 44 coverlet, 8 rows of edge binding and 12 rows of turned-back fabric."""
    base = rgb(LOUNGE_COLORS[name])
    accent = rgb("#f8dea0" if name != "beige" else "#8c5139")
    thread = rgb("#fff0cf")
    deep = mix(base, -.39)
    rng = random.Random("linen/" + name)
    img = Image.new("RGBA", (32, 64))
    for y in range(64):
        for x in range(32):
            # Two interlocking rows of running stitches on the main fabric.
            seam = min((x + y) % 12, (x - y + 6) % 12)
            c = base
            if y < 44:
                if seam == 0:
                    c = mix(base, -.135)
                elif seam == 1:
                    c = mix(base, .075)
                if y in (22, 38, 42):
                    c = deep
                elif y in (23, 37, 41):
                    c = accent
                elif 24 <= y <= 36:
                    c = mix(base, -.25)
                    u = (x + 1) % 16
                    d = abs(8-u) + abs(30-y)
                    if d == 6 or (u == 0 and y % 4 == 2):
                        c = accent
                    if d <= 4:
                        c = thread if d in (3, 4) else base
                    if d == 0:
                        c = accent
                if x in (0, 31):
                    c = mix(c, -.2)
                if y < 5:
                    c = mix(c, -.24 + .04*y)
            elif y < 52:
                c = mix(base, (.06, -.06, -.09, -.12, -.16, -.25, -.03, -.35)[y-44])
                if y == 50 and x % 4 < 3:
                    c = accent
            else:
                c = blend(base, thread, .35)
                if y in (52, 62):
                    c = deep
                elif y in (53, 60):
                    c = thread
                elif y in (54, 59, 63):
                    c = base
                elif y == 57 and x % 3:
                    c = accent
            k = rng.uniform(-.024,.024) + (.014 if (x+y)%2 else -.014)
            px(img,x,y,mix(c,k))
    return img


def pillow_linen():
    """Soft raised central panel, edged in flax-coloured piping."""
    img = Image.new("RGBA", (32, 16))
    for x in range(32):
        for y in range(16):
            d = min(x,31-x,y,15-y)
            c = rgb(("#b9a38b","#efd5ac","#dcd4c6","#f5edde","#fff8e8")[min(4,d)])
            if x in (4,27) and 2 <= y <= 13:
                c = rgb("#dbbd8c")
            if y in (3,12) and x in (5,6,25,26):
                c = rgb("#d6c6b5")
            px(img,x,y,mix(c, -.025 if (x+3*y)%7 == 1 else 0))
    return img


def woven_cane():
    """Alternating pairs of fine cane strips, with darker gaps between the reeds."""
    img = Image.new("RGBA", (32,96))
    rng = random.Random("cane")
    for y in range(96):
        for x in range(32):
            a,b = x%4,y%4
            if (x//4 + y//4)%2:
                a,b = b,a
            if a < 3:
                c = ("#d5a26a", "#e7bb80", "#af7544")[a]
            elif b < 3:
                c = ("#ad7846", "#c89258", "#905735")[b]
            else:
                c = "#67442b"
            k = rng.uniform(-.047,.042) - (.09 if b == 3 else 0)
            px(img,x,y,mix(rgb(c),k))
    return img


def shade(name, on):
    """Pleated linen, with a warmer transmitted colour for the lit model."""
    base = rgb({"beige":"#e8cfa3", "charcoal":"#454859",
                "red":"#ad4b43", "green":"#3f7968"}[name])
    glow = rgb({"beige":"#fff0c1", "charcoal":"#ceb096",
                "red":"#ffc38b", "green":"#d7e699"}[name])
    img = new(base,32)
    for y in range(32):
        for x in range(32):
            t = max(0, 1 - ((x-15.5)/22)**2 - ((y-16)/20)**2)
            c = blend(base,glow,.19+.79*t) if on else mix(base,.045*t)
            k = (.085, .015, -.06, -.135)[x % 4]
            if y in (0,31):
                k = -.27
            elif y in (1,30):
                k = .14
            elif y in (3,28):
                c = rgb("#d9ac68")
            px(img,x,y,mix(c,k))
    return img


def ceramic_glaze():
    img = Image.new("RGBA",(32,16))
    for y in range(16):
        for x in range(32):
            c = rgb("#f4e3bf" if y in (2,3,12,13) else "#366169")
            if abs(x%8-4) + abs(y-8) in (2,3):
                c = rgb("#e3c88a")
            k = (.105 if 4 <= x <= 6 else .018) - .18*abs((x-15.5)/16)
            px(img,x,y,mix(c,k))
    return img


def bedding():
    base = rgb("#f3f1ec")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, -0.04 if (x + 2 * y) % 7 == 0 else 0))
    return img


def lamp_glow():
    img = new()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 10.6
            img.putpixel((x, y), blend(rgb("#fffbe0"), rgb("#ffd36b"), d))
    return img


def lamp_off():
    img = new()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 10.6
            img.putpixel((x, y), blend(rgb("#e4e2d6"), rgb("#a9a593"), d))
    return img


def pot():
    base = rgb("#b5603c")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, -0.12 if y in (0, 1) else (0.05 if x in (2, 3) else 0)))
    rect(img, 0, 2, 15, 2, mix(base, -0.25))
    return img


def soil():
    base = rgb("#4a3424")
    rnd = random.Random("soil")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, rnd.uniform(-0.15, 0.15)))
    return img


def frame():
    base = rgb("#b8902e")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, 0.2 if (x + y) % 5 == 0 else (-0.15 if (x * 3 + y) % 7 == 0 else 0)))
    return img


def clock_face():
    img = new()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 7.6:
                img.putpixel((x, y), rgb("#fbfaf4") if d < 6.4 else rgb("#2d2f33"))
    for a in range(12):
        ang = a * math.pi / 6
        px(img, int(round(7.5 + 5.2 * math.sin(ang))), int(round(7.5 - 5.2 * math.cos(ang))), rgb("#2d2f33"))
    for i in range(4):
        px(img, 7, 7 - i, rgb("#111111"))
    for i in range(3):
        px(img, 8 + i, 8, rgb("#111111"))
    px(img, 7, 8, rgb("#c0392b"))
    return img


def whiteboard():
    img = new(rgb("#f7f9fa"))
    rect(img, 2, 3, 9, 3, rgb("#2f6db5"))
    rect(img, 2, 5, 12, 5, rgb("#2f6db5"))
    rect(img, 2, 7, 7, 7, rgb("#c0392b"))
    for x in range(3, 13):
        px(img, x, 13 - int((x - 3) * 0.5), rgb("#27ae60"))
    rect(img, 2, 9, 2, 13, rgb("#555555"))
    rect(img, 2, 13, 13, 13, rgb("#555555"))
    return img


def printer_front():
    img = new(rgb("#d9dcdf"))
    rect(img, 0, 0, 15, 2, rgb("#b9bdc2"))
    rect(img, 2, 5, 13, 7, rgb("#3a3d42"))
    rect(img, 3, 6, 12, 6, rgb("#f7f7f7"))
    rect(img, 11, 10, 13, 11, rgb("#2f6db5"))
    px(img, 9, 10, rgb("#6cc06a"))
    return img


def register_front():
    img = new(rgb("#3a3d42"))
    rect(img, 1, 1, 14, 5, rgb("#1b1f26"))
    rect(img, 2, 2, 9, 4, rgb("#7fe08a"))
    for y in range(8, 15, 2):
        for x in range(2, 14, 3):
            rect(img, x, y, x + 1, y, rgb("#c9ced4"))
    return img


def clothes():
    img = new()
    colors = ["#a63232", "#33569a", "#e0dccf", "#4e7a43", "#d98ca5", "#2b2d31", "#d4a832", "#6b3f8f"]
    for i, x0 in enumerate(range(0, 16, 2)):
        c = rgb(colors[i % len(colors)])
        length = 11 + (i * 5) % 5
        rect(img, x0, 0, x0 + 1, length, c)
        rect(img, x0 + 1, 0, x0 + 1, length, mix(c, -0.25))
        px(img, x0, 0, rgb("#9ea5ad"))
    return img


def stove_top():
    img = new(rgb("#17242b"), 32)
    for y in range(32):
        for x in range(32):
            shade = .055 if x - y in (-7, -6, -5, -4, 8, 9) else 0
            c = blend(rgb("#30414b"), rgb("#0e181f"), y / 32)
            for cx, cy, r in ((8, 8, 6.6), (24, 8, 5.3), (8, 24, 5.3), (24, 24, 6.6)):
                d = math.hypot(x + .5 - cx, y + .5 - cy)
                if d < r:
                    c = rgb("#121d24")
                if abs(d-r) < .49:
                    c = rgb("#94a7ae")
                if abs(d-(r-2.1)) < .42:
                    c = rgb("#50636e")
                if d < 1:
                    c = rgb("#637680")
            px(img, x, y, mix(c, shade))
    for x in (11, 14, 17, 20):
        px(img, x, 30, rgb("#ffbd65" if x == 14 else "#728189"))
    return img


def oven_door():
    return _oven_window(False)


def microwave_front():
    """Smoked glass with a perforated screen and cool reflections."""
    img = new(rgb("#142129"), 32)
    rect(img, 1, 1, 30, 30, rgb("#354550"))
    rect(img, 2, 2, 29, 29, rgb("#0c161f"))
    for y in range(4, 28):
        for x in range(3, 29):
            c = blend(rgb("#334751"), rgb("#131d25"), y / 30)
            if (x + y) % 2:
                c = mix(c, -.28)
            if x + y // 2 in (14, 15, 16, 19, 30):
                c = blend(c, rgb("#9dc5cf"), .22)
            px(img, x, y, c)
    rect(img, 3, 3, 28, 3, rgb("#617682"))
    rect(img, 5, 25, 26, 25, rgb("#465261"))
    rect(img, 9, 26, 22, 26, rgb("#323d48"))
    return img


def microwave_panel():
    img = Image.new("RGBA", (16, 32), rgb("#263441"))
    rect(img, 0, 0, 15, 0, rgb("#536573"))
    rect(img, 0, 31, 15, 31, rgb("#142129"))
    rect(img, 1, 2, 14, 10, rgb("#091c22"))
    # Standby display. No timer state is stored on the block.
    img = img.resize((32, 64), Image.Resampling.NEAREST)
    for x, digit in zip((4, 10, 18, 24), "1200"):
        rows = {"1": ("01", "11", "01", "01", "11"),
                "2": ("11", "01", "11", "10", "11"),
                "0": ("11", "11", "11", "11", "11")}[digit]
        for y, row in enumerate(rows):
            for u, bit in enumerate(row):
                if bit == "1":
                    rect(img, x + u*2, 8 + y*2, x+u*2+1, 9+y*2, rgb("#80efca"))
        if digit == "0":
            rect(img, x+1, 10, x+2, 15, rgb("#091c22"))
    for y in (10, 14):
        rect(img, 15, y, 16, y+1, rgb("#80efca"))
    for x, color in [(4, "#f5b355"), (12, "#b2c5ce"), (20, "#66cbb3")]:
        rect(img, x, 24, x+5, 25, rgb(color))
    rect(img, 2, 28, 29, 37, rgb("#101d24"))
    for x, y in ((4, 50), (6, 44), (10, 40), (16, 40), (22, 44), (26, 50)):
        rect(img, x, y, x+1, y+1, rgb("#d5c294"))
    return img


def appliance_dial():
    img = new(rgb("#17242b"))
    for x in range(16):
        for y in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 7.8:
                col = "#deab59" if y < 9 else "#955929"
                if r < 6.7:
                    col = "#15212b"
                if r < 5.3:
                    col = "#dce6e6" if x + y < 14 else "#93a5b0"
                px(img, x, y, rgb(col))
    for k in range(4):
        rect(img, 7+k, 7-k, 8+k, 8-k, rgb("#303c48"))
    return img


def appliance_vent():
    img = Image.new("RGBA", (32, 4), rgb("#3c4954"))
    for x in range(1, 31, 2):
        rect(img, x, 1, x, 3, rgb("#14202a"))
    rect(img, 0, 0, 31, 0, rgb("#778993"))
    return img


def fridge_postcard():
    """Small city sunset in a warm paper border."""
    img = new(rgb("#fff2d6"), 16)
    for y in range(1, 13):
        rect(img, 1, y, 14, y, blend(rgb("#208d9c"), rgb("#ffbd71"), min(1, y / 8)))
    rect(img, 9, 3, 12, 6, rgb("#ffe38c"))
    rect(img, 2, 4, 6, 4, rgb("#f9e7c7"))
    for x, y, w, c in ((1, 8, 3, "#38606e"), (4, 5, 3, "#244055"), (7, 9, 2, "#35536b"),
                         (9, 7, 2, "#244055"), (11, 8, 4, "#1c3547")):
        rect(img, x, y, x + w - 1, 11, rgb(c))
        for row in range(y+1, 11, 2):
            px(img, x+1, row, rgb("#ffc658"))
    rect(img, 1, 12, 14, 12, rgb("#278490"))
    rect(img, 9, 12, 11, 12, rgb("#ffac6c"))
    rect(img, 2, 14, 8, 14, rgb("#b68057"))
    rect(img, 0, 15, 15, 15, rgb("#d6bf91"))
    return img


def fridge_note():
    img = new(rgb("#ffedb2"))
    rect(img, 0, 15, 15, 15, rgb("#c6935b"))
    for i, n in enumerate((12, 10, 13)):
        y = 5 + i * 3
        rect(img, 2, y, 3, y+1, rgb("#348479" if i < 2 else "#ce6840"))
        rect(img, 5, y, n, y, rgb("#6b5144"))
    rect(img, 13, 13, 15, 14, rgb("#f7d27b"))
    return img


def toast():
    img = Image.new("RGBA", (16, 8), rgb("#a95022"))
    rng = random.Random(211)
    for x in range(1, 15):
        for y in range(7):
            c = "#e5953c" if x in (1, 14) or y == 6 else "#ffcf77"
            px(img, x, y, mix(rgb(c), rng.uniform(-.07, .065)))
    for x, y in ((4, 2), (6, 4), (9, 1), (12, 3), (10, 5)):
        px(img, x, y, rgb("#d4883c"))
    return img


def toast_crust():
    img = new(rgb("#b85c24"))
    for y in range(16):
        for x in range(16):
            px(img, x, y, rgb(("#9b4821", "#bb6425", "#da8431", "#dc8435")[(x + 3*y) % 4]))
    return img


def toaster_heat():
    img = Image.new("RGBA", (32, 8), rgb("#3d1111"))
    for x in range(2, 30, 3):
        rect(img, x, 1, x+1, 6, rgb("#ed4a14"))
        rect(img, x, 2, x, 5, rgb("#ffae3c"))
    return img



def washer_front():
    img = new(rgb("#f2f4f5"))
    rect(img, 0, 0, 15, 3, rgb("#dfe3e6"))
    rect(img, 2, 1, 5, 2, rgb("#5b6470"))
    px(img, 12, 1, rgb("#2f6db5"))
    px(img, 13, 2, rgb("#6cc06a"))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 9.5)
            if d < 5.5:
                img.putpixel((x, y), rgb("#9ea5ad") if d > 4.4 else blend(rgb("#5e7f99"), rgb("#9cc1db"), (x + y) / 30))
    return img


def water_jug():
    img = new((110, 175, 230, 120))
    rect(img, 0, 0, 15, 1, (90, 150, 210, 170))
    for y in range(3, 16, 4):
        rect(img, 0, y, 15, y, (150, 205, 245, 140))
    return img


def catalog_screen():
    img = new(rgb("#f3efe6"))
    rect(img, 0, 0, 15, 2, rgb("#c0392b"))
    rect(img, 1, 1, 6, 1, (255, 255, 255, 255))
    for i, (x, y) in enumerate(((1, 4), (8, 4), (1, 10), (8, 10))):
        c = rgb(["#cdb58f", "#33569a", "#4e7a43", "#a63232"][i])
        rect(img, x, y, x + 5, y + 3, c)
        rect(img, x, y + 4, x + 3, y + 4, rgb("#5b6470"))
    return img


def rug_border():
    img = new(rgb("#efe4c8"))
    for i in range(0, 16, 2):
        px(img, i, 0, rgb("#b8902e"))
        px(img, i + 1, 1, rgb("#b8902e"))
    return img


# ------------------------------------------------------------------------------------------------ extra pieces
# Original textures for the furniture added after Stage 8 (toaster, grill, door mat, trampoline, ...).

def coals(on):
    img = new(rgb("#1c1b1a"))
    rnd = random.Random("coals" + str(on))
    for y in range(16):
        for x in range(16):
            if (x * 3 + y * 5) % 4 == 0 or rnd.random() < 0.35:
                if on:
                    img.putpixel((x, y), blend(rgb("#ffb43a"), rgb("#d2401c"), rnd.random()))
                else:
                    img.putpixel((x, y), mix(rgb("#4a4744"), rnd.uniform(-0.2, 0.15)))
    return img


def grill_grate():
    img = new(T)
    for x in range(0, 16, 3):
        rect(img, x, 0, x, 15, rgb("#3d4046"))
    rect(img, 0, 0, 15, 0, rgb("#55595f"))
    rect(img, 0, 15, 15, 15, rgb("#55595f"))
    return img


def door_mat():
    base = rgb("#9b6f3e")
    img = new(base)
    rnd = random.Random("door_mat")
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, (0.06 if (x + y) % 2 else -0.05) + rnd.uniform(-0.04, 0.04)))
    dark = rgb("#4a321b")
    rect(img, 0, 0, 15, 0, dark)
    rect(img, 0, 15, 15, 15, dark)
    rect(img, 0, 0, 0, 15, dark)
    rect(img, 15, 0, 15, 15, dark)
    # a simple house symbol in the middle
    for i in range(4):
        rect(img, 7 - i, 4 + i, 8 + i, 4 + i, dark)
    rect(img, 5, 8, 10, 11, dark)
    rect(img, 7, 9, 8, 11, base)
    return img


def trampoline_mat():
    img = new(rgb("#1f2023"))
    for y in range(16):
        for x in range(16):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                img.putpixel((x, y), rgb("#2c2e33"))
    return img


def jar_food():
    img = new(T)
    rnd = random.Random("jar_food")
    colors = ["#e7d3a1", "#b9763a", "#e04848", "#f2c14e"]
    for y in range(16):
        layer = rgb(colors[(y // 4) % len(colors)])
        for x in range(16):
            img.putpixel((x, y), mix(layer, rnd.uniform(-0.12, 0.08)))
    return img


def recycling_bin():
    base = rgb("#2f7d46")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, 0.05 - y * 0.006))
    white = rgb("#eef3ee")
    # three arrows in a triangle
    for i in range(5):
        px(img, 5 + i, 10 - i // 2, white)
        px(img, 10 - i, 10 - i // 2, white)
    rect(img, 5, 11, 10, 11, white)
    px(img, 7, 6, white)
    px(img, 8, 6, white)
    rect(img, 0, 0, 15, 1, mix(base, -0.25))
    return img


def hood_vent():
    img = new(rgb("#293a43"), 32)
    for x in (2, 17):
        rect(img, x, 3, x+12, 28, rgb("#8999a2"))
        rect(img, x+1, 4, x+11, 27, rgb("#182832"))
        for y in range(5, 27, 2):
            rect(img, x+1, y, x+11, y, rgb("#53636e"))
            for u in range(x+2, x+11, 3):
                px(img, u, y, rgb("#76868c"))
        rect(img, x+4, 25, x+8, 26, rgb("#bba078"))
    return img


def laptop_screen_on():
    img = new(rgb("#2a6fb0"))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), blend(rgb("#3d8fd6"), rgb("#1d4f86"), y / 15))
    rect(img, 0, 14, 15, 15, rgb("#16181c"))
    for x0, c in ((1, "#f2c14e"), (5, "#6cc06a"), (9, "#e04848")):
        rect(img, x0, 2, x0 + 2, 4, rgb(c))
    rect(img, 1, 7, 9, 7, rgb("#e8f1fa"))
    rect(img, 1, 9, 7, 9, rgb("#e8f1fa"))
    return img


# ------------------------------------------------------------------------------------------------ plants

def plant(kind):
    img = new()
    rnd = random.Random("plant" + kind)
    stem = rgb("#6b4a2b")
    if kind == "ficus":
        rect(img, 7, 9, 8, 15, stem)
        for _ in range(70):
            x = int(rnd.gauss(7.5, 3.2))
            y = int(rnd.gauss(5.5, 2.8))
            if 0 <= y <= 11:
                px(img, x, y, rgb(rnd.choice(["#3f7f39", "#4f9a45", "#2f6a2c", "#65b257"])))
    elif kind == "monstera":
        for cx, cy, r in ((4, 5, 3.6), (11, 4, 3.4), (8, 9, 3.2)):
            for y in range(16):
                for x in range(16):
                    if math.hypot(x - cx, y - cy) < r and (x + y) % 4 != 0:
                        px(img, x, y, rgb("#2f7d3a") if x > cx else rgb("#3f9a4a"))
        rect(img, 7, 11, 8, 15, rgb("#4a7a33"))
    elif kind == "cactus":
        rect(img, 6, 2, 9, 15, rgb("#4f8f3a"))
        rect(img, 7, 2, 7, 15, rgb("#6fb357"))
        rect(img, 2, 6, 3, 10, rgb("#4f8f3a"))
        rect(img, 2, 10, 6, 11, rgb("#4f8f3a"))
        rect(img, 12, 4, 13, 9, rgb("#4f8f3a"))
        rect(img, 9, 9, 13, 10, rgb("#4f8f3a"))
        for y in range(3, 15, 3):
            px(img, 5, y, rgb("#f0e6c0"))
            px(img, 10, y + 1, rgb("#f0e6c0"))
        px(img, 7, 1, rgb("#e55d8a"))
        px(img, 8, 1, rgb("#e55d8a"))
    elif kind == "palm":
        rect(img, 7, 6, 8, 15, rgb("#8a6a3e"))
        for ang in range(0, 360, 40):
            a = math.radians(ang)
            for t in range(1, 8):
                x = 7.5 + math.cos(a) * t
                y = 5 + math.sin(a) * t * 0.6 + t * t * 0.05
                px(img, int(x), int(y), rgb("#3f8f3a") if t % 2 else rgb("#5fae4a"))
    elif kind == "fern":
        for side in (-1, 1):
            for i in range(7):
                x0 = 7.5 + side * i
                for t in range(4):
                    px(img, int(x0 + side * t * 0.5), 13 - i - t, rgb("#4f9a45") if t % 2 else rgb("#3a7d35"))
        rect(img, 7, 6, 8, 15, rgb("#3a7d35"))
    elif kind == "flowers":
        rect(img, 7, 7, 8, 15, rgb("#3f7f39"))
        for x, y in ((7, 9), (5, 11), (10, 10)):
            rect(img, x, y, x + 1, y, rgb("#4f9a45"))
        for cx, cy, c in ((7, 3, "#e04848"), (3, 5, "#f2c14e"), (12, 4, "#c06ad1"), (5, 8, "#ffffff"), (11, 8, "#f08a3c")):
            for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)):
                px(img, cx + dx, cy + dy, rgb(c))
            px(img, cx, cy, rgb("#ffe066"))
    return img


PLANTS = ["ficus", "monstera", "cactus", "palm", "fern", "flowers"]


# ------------------------------------------------------------------------------------------------ paintings

def painting(kind):
    img = new()
    if kind == "landscape":
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), blend(rgb("#7ec4f0"), rgb("#d9f0ff"), y / 8) if y < 8 else rgb("#6fb357"))
        for x in range(16):
            h = 8 + int(2 * math.sin(x / 2.5))
            rect(img, x, h, x, 15, rgb("#4f9a45") if x % 5 else rgb("#3f7f39"))
        rect(img, 11, 5, 12, 9, rgb("#6b4a2b"))
        rect(img, 9, 2, 14, 5, rgb("#2f6a2c"))
        rect(img, 2, 2, 3, 3, (255, 255, 255, 255))
        rect(img, 4, 1, 6, 2, (255, 255, 255, 255))
    elif kind == "sunset":
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), blend(rgb("#f7b267"), rgb("#f25c54"), y / 9) if y < 9 else blend(rgb("#2a4b7c"), rgb("#163059"), (y - 9) / 7))
        for y in range(16):
            for x in range(16):
                if math.hypot(x - 7.5, y - 8.5) < 3.5 and y < 9:
                    img.putpixel((x, y), rgb("#ffe066"))
        for y in range(10, 16, 2):
            rect(img, 6 - (y - 10) // 2, y, 9 + (y - 10) // 2, y, rgb("#f7b267"))
    elif kind == "portrait":
        img.paste(rgb("#3c2a4d"), (0, 0, 16, 16))
        for y in range(16):
            for x in range(16):
                if math.hypot(x - 7.5, y - 6) < 3.6:
                    img.putpixel((x, y), rgb("#e8b996"))
                elif math.hypot(x - 7.5, (y - 16) * 0.8) < 6.5:
                    img.putpixel((x, y), rgb("#2b4c7e"))
        rect(img, 4, 2, 11, 3, rgb("#4a2f1d"))
        rect(img, 4, 3, 4, 7, rgb("#4a2f1d"))
        rect(img, 11, 3, 11, 7, rgb("#4a2f1d"))
        px(img, 6, 6, rgb("#2d2f33"))
        px(img, 9, 6, rgb("#2d2f33"))
        rect(img, 7, 8, 8, 8, rgb("#b5452f"))
    elif kind == "abstract":
        img.paste(rgb("#f3efe6"), (0, 0, 16, 16))
        rect(img, 1, 1, 7, 9, rgb("#c0392b"))
        rect(img, 9, 1, 14, 5, rgb("#f2c14e"))
        rect(img, 9, 7, 14, 14, rgb("#2f6db5"))
        rect(img, 1, 11, 7, 14, rgb("#2d2f33"))
        rect(img, 8, 0, 8, 15, rgb("#111111"))
        rect(img, 0, 10, 15, 10, rgb("#111111"))
    elif kind == "sea":
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), rgb("#a8daf5") if y < 7 else blend(rgb("#2f86c9"), rgb("#1b4f80"), (y - 7) / 9))
        for y in (9, 12, 14):
            for x in range(0, 16, 4):
                rect(img, x + (y % 3), y, x + 1 + (y % 3), y, rgb("#cfeafa"))
        rect(img, 5, 6, 10, 7, rgb("#7a4a2a"))
        rect(img, 7, 1, 7, 5, rgb("#5a3a20"))
        rect(img, 8, 1, 10, 5, (255, 255, 255, 255))
    elif kind == "city":
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), blend(rgb("#1b1f3a"), rgb("#3c3f73"), y / 15))
        rnd = random.Random("city")
        x = 0
        while x < 16:
            w = rnd.randrange(2, 5)
            h = rnd.randrange(5, 13)
            rect(img, x, 16 - h, x + w - 1, 15, rgb("#11131f"))
            for yy in range(17 - h, 15, 2):
                for xx in range(x, x + w - 1, 2):
                    if rnd.random() < 0.55:
                        px(img, xx, yy, rgb("#ffd36b"))
            x += w
        px(img, 12, 2, rgb("#f4f6f8"))
        px(img, 3, 3, rgb("#f4f6f8"))
    elif kind == "flowers":
        img.paste(rgb("#e9dcc3"), (0, 0, 16, 16))
        rect(img, 5, 10, 10, 15, rgb("#2f6db5"))
        rect(img, 6, 9, 9, 9, rgb("#2f6db5"))
        for cx, cy, c in ((5, 4, "#e04848"), (8, 2, "#f2c14e"), (11, 5, "#c06ad1"), (7, 6, "#ffffff"), (10, 8, "#f08a3c")):
            rect(img, cx - 1, cy - 1, cx + 1, cy + 1, rgb(c))
            px(img, cx, cy, rgb("#ffe066"))
        for x in (6, 8, 9):
            rect(img, x, 7, x, 9, rgb("#3f7f39"))
    elif kind == "mountains":
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), blend(rgb("#9fd3f2"), rgb("#e3f3fc"), y / 10))
        for x in range(16):
            peak = 4 + abs(x - 5) if x < 10 else 4 + abs(x - 12)
            for y in range(peak, 16):
                c = rgb("#f4f6f8") if y < peak + 2 else (rgb("#6b7480") if y < 12 else rgb("#4f8f3a"))
                img.putpixel((x, y), c)
    return img


PAINTINGS = ["landscape", "sunset", "portrait", "abstract", "sea", "city", "flowers", "mountains"]


# ------------------------------------------------------------------------------------------------ wall and floor materials

def wallpaper(kind):
    palettes = {
        "cream_stripes": ("#efe3c4", "#e0cfa5"),
        "blue_damask": ("#3f5f8f", "#6d8fbf"),
        "green_floral": ("#cfe0c3", "#6f9a5f"),
        "pink_dots": ("#f4d3dc", "#e08aa5"),
        "gray_geometric": ("#b9bdc2", "#8d9196"),
        "red_classic": ("#8f2a2a", "#c79a3a"),
        "beige_plaid": ("#d8c5a3", "#b39a74"),
        "teal_waves": ("#3f8f8f", "#8fcfcf"),
    }
    a, b = (rgb(c) for c in palettes[kind])
    img = new(a)
    for y in range(16):
        for x in range(16):
            on = False
            if kind == "cream_stripes":
                on = x % 4 == 0
            elif kind == "blue_damask":
                dx, dy = (x % 8) - 3.5, (y % 8) - 3.5
                on = abs(dx) + abs(dy) * 0.6 < 2.6 and (x // 8 + y // 8) % 2 == 0 or (abs(dx) < 0.6 and abs(dy) < 3.6)
            elif kind == "green_floral":
                on = (x % 8, y % 8) in ((2, 2), (1, 2), (3, 2), (2, 1), (2, 3), (6, 6), (5, 6), (7, 6), (6, 5), (6, 7))
            elif kind == "pink_dots":
                on = (x % 4 == 1 and y % 4 == 1) or (x % 4 == 3 and y % 4 == 3)
            elif kind == "gray_geometric":
                on = (x + y) % 8 == 0 or (x - y) % 8 == 0
            elif kind == "red_classic":
                on = x % 8 == 3 or (x % 8 == 4 and y % 2 == 0)
            elif kind == "beige_plaid":
                on = x % 6 == 0 or y % 6 == 0
            elif kind == "teal_waves":
                on = (y + int(1.5 * math.sin(x / 1.6))) % 5 == 0
            img.putpixel((x, y), b if on else mix(a, 0.02 if (x * 7 + y * 3) % 5 == 0 else 0))
    return img


WALLPAPERS = ["cream_stripes", "blue_damask", "green_floral", "pink_dots", "gray_geometric", "red_classic", "beige_plaid",
              "teal_waves"]


def floor_tile(kind):
    img = new()
    for y in range(16):
        for x in range(16):
            grout = x % 8 == 7 or y % 8 == 7
            if kind == "white":
                c = rgb("#c9cdd1") if grout else mix(rgb("#f1f2f3"), -0.03 * ((x // 8 + y // 8) % 2))
            elif kind == "checker":
                c = rgb("#f1f2f3") if (x // 4 + y // 4) % 2 == 0 else rgb("#2b2d31")
            elif kind == "blue":
                c = rgb("#d3dbe2") if grout else (rgb("#3f6fae") if (x % 8 + y % 8) % 6 else rgb("#7fa5d6"))
            else:  # terracotta
                c = rgb("#8a5a3c") if grout else mix(rgb("#c46a43"), 0.06 * ((x // 8 + y // 8) % 2) - (0.05 if (x + y) % 9 == 0 else 0))
            img.putpixel((x, y), c)
    return img


TILES = ["white", "checker", "blue", "terracotta"]


def parquet(name):
    base = rgb(WOODS[name])
    img = new(base)
    for y in range(16):
        for x in range(16):
            # herringbone: blocks of 2x8 planks alternating direction
            cell = ((x // 4) + (y // 4)) % 2
            along = (y % 4 == 0) if cell == 0 else (x % 4 == 0)
            k = -0.2 if along else (0.05 if (x * 5 + y * 3) % 7 == 0 else -0.02 * cell)
            img.putpixel((x, y), mix(base, k))
    return img


# ------------------------------------------------------------------------------------------------ Stage 13 textures
# Original textures of the third furniture set (Stage 13): leisure and hobby pieces, more home decor, garden pieces
# and functional appliances.

def felt():
    base = rgb("#2f7a45")
    rnd = random.Random("felt")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, rnd.uniform(-0.05, 0.05)))
    return img


def aquarium():
    img = new(rgb("#3f8fc9", 200))
    rnd = random.Random("aquarium")
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), blend(rgb("#6cc3ea", 190), rgb("#2a6aa8", 215), y / 15))
    # sand, weed and pebbles at the bottom
    rect(img, 0, 13, 15, 15, rgb("#e2cf8f"))
    for x in (1, 2, 12, 13):
        for y in range(rnd.randrange(5, 9), 13):
            px(img, x + (y % 2), y, rgb("#3f9a46"))
    for x in (5, 9):
        px(img, x, 12, rgb("#8d8a85"))
    # fish
    for (fx, fy, c) in ((4, 4, "#f08a3c"), (9, 7, "#f2c14e"), (6, 10, "#e04848")):
        rect(img, fx, fy, fx + 2, fy + 1, rgb(c))
        px(img, fx + 3, fy, rgb(c))
        px(img, fx + 3, fy + 1, rgb(c))
        px(img, fx, fy, rgb("#1d1d1d"))
    for (bx, by) in ((11, 2), (12, 4), (3, 1)):
        px(img, bx, by, rgb("#e8f6ff", 230))
    return img


def flames():
    img = new(T)
    rnd = random.Random("flames")
    for x in range(16):
        h = 6 + int(5 * abs(math.sin(x * 1.3))) + rnd.randrange(0, 3)
        for y in range(16 - h, 16):
            t = (y - (16 - h)) / max(1, h - 1)
            img.putpixel((x, y), blend(rgb("#fff1a8"), rgb("#e0521b"), 1 - t * 0.8) if t > 0.3 else rgb("#ffcf4a"))
    rect(img, 0, 14, 15, 15, rgb("#3b2414"))
    return img


def brick():
    img = new(rgb("#8f8a82"))
    rnd = random.Random("brick")
    for row in range(4):
        y0 = row * 4
        offset = 0 if row % 2 == 0 else 4
        for k in range(-1, 3):
            x0 = k * 8 + offset
            c = mix(rgb("#a24d35"), rnd.uniform(-0.12, 0.08))
            rect(img, x0, y0, x0 + 6, y0 + 2, c)
            rect(img, x0, y0, x0 + 6, y0, mix(c, 0.12))
    return img


def stone():
    base = rgb("#7d7f82")
    rnd = random.Random("stone")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, rnd.uniform(-0.1, 0.08)))
    for y in (0, 8):
        rect(img, 0, y, 15, y, mix(base, -0.2))
    rect(img, 7, 0, 7, 7, mix(base, -0.2))
    rect(img, 3, 8, 3, 15, mix(base, -0.2))
    rect(img, 12, 8, 12, 15, mix(base, -0.2))
    return img


def marble():
    base = rgb("#ecebe6")
    rnd = random.Random("marble")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, rnd.uniform(-0.03, 0.02)))
    x = 2.0
    for y in range(16):
        x += rnd.uniform(-0.6, 1.1)
        px(img, int(x) % 16, y, rgb("#b9b7b2"))
    for y in range(4, 12):
        px(img, (13 - y // 2) % 16, y, rgb("#c9c7c2"))
    return img


def brass():
    img = new()
    for y in range(16):
        for x in range(16):
            k = 0.28 * math.sin((x + y * 0.4) / 2.0)
            img.putpixel((x, y), mix(rgb("#c49a3c"), k))
    return img


def piano_keys():
    img = new(rgb("#f4f1e8"))
    for x in range(0, 16, 2):
        rect(img, x + 1, 0, x + 1, 15, rgb("#b9b5aa"))
    for x in (1, 3, 7, 9, 11, 15):
        rect(img, x, 0, x + 1, 8, rgb("#1d1d20"))
    return img


def arcade_screen():
    img = new(rgb("#0b0e2a"))
    rnd = random.Random("arcade")
    for _ in range(10):
        px(img, rnd.randrange(16), rnd.randrange(16), rgb("#c9d7ff"))
    # little invaders and a ship
    for (ix, iy, c) in ((2, 2, "#5cf26a"), (7, 2, "#5cf26a"), (12, 2, "#5cf26a"), (4, 6, "#ff5ca8"), (10, 6, "#ff5ca8")):
        rect(img, ix, iy, ix + 2, iy + 1, rgb(c))
        px(img, ix, iy + 2, rgb(c))
        px(img, ix + 2, iy + 2, rgb(c))
    rect(img, 7, 13, 9, 14, rgb("#fff36b"))
    px(img, 8, 12, rgb("#fff36b"))
    px(img, 8, 9, rgb("#ffffff"))
    rect(img, 0, 0, 15, 0, rgb("#ffcc33"))
    return img


def vending_front():
    img = new(rgb("#cfe6f2", 210))
    rnd = random.Random("vending")
    colors = ["#e04848", "#f2c14e", "#4b8bd6", "#6cc06a", "#f08a3c", "#c06ad1", "#8a5a2b"]
    for row in range(4):
        y0 = 1 + row * 4
        rect(img, 0, y0 + 2, 15, y0 + 2, rgb("#8e979e"))
        for x0 in range(1, 15, 3):
            c = rgb(rnd.choice(colors))
            rect(img, x0, y0, x0 + 1, y0 + 1, c)
            px(img, x0, y0, mix(c, 0.35))
    return img


def gumballs():
    img = new(rgb("#ffffff", 70))
    rnd = random.Random("gumballs")
    colors = ["#e04848", "#f2c14e", "#4b8bd6", "#6cc06a", "#f08a3c", "#ff8ad1", "#ffffff"]
    for y in range(3, 16, 2):
        for x in range((y // 2) % 2, 16, 2):
            c = rgb(rnd.choice(colors))
            px(img, x, y, c)
            px(img, x + 1, y, mix(c, -0.2))
    return img


def calendar():
    img = new(rgb("#f6f4ee"))
    rect(img, 0, 0, 15, 3, rgb("#c43a32"))
    rect(img, 4, 1, 11, 2, rgb("#f6f4ee"))
    for row in range(5):
        for col in range(7):
            x = 1 + col * 2
            y = 5 + row * 2
            c = rgb("#c43a32") if col >= 5 else rgb("#4a4a4a")
            if row == 2 and col == 3:
                rect(img, x - 1, y - 1, x + 1, y + 1, rgb("#e04848"))
                c = rgb("#ffffff")
            px(img, x, y, c)
    return img


def corkboard():
    base = rgb("#b98a55")
    rnd = random.Random("cork")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, rnd.uniform(-0.15, 0.1)))
    for (x0, y0, x1, y1, c) in ((2, 2, 6, 6, "#fff59c"), (8, 3, 13, 7, "#ffffff"), (3, 9, 8, 13, "#a8d8ff"), (10, 9, 13, 13, "#ffb3c7")):
        rect(img, x0, y0, x1, y1, rgb(c))
        rect(img, x0 + 1, y0 + 2, x1 - 1, y0 + 2, rgb("#9a9a9a"))
        px(img, (x0 + x1) // 2, y0, rgb("#d83030"))
    return img


def dartboard():
    img = new(T)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.8:
                continue
            ang = int((math.atan2(y - 7.5, x - 7.5) + math.pi) / (2 * math.pi) * 10) % 2
            if d > 6.6:
                c = rgb("#1f1f1f")
            elif d > 5.6:
                c = rgb("#d23a32") if ang else rgb("#2f8a46")
            elif d > 1.8:
                c = rgb("#f1e3c2") if ang else rgb("#202020")
            elif d > 1.0:
                c = rgb("#2f8a46")
            else:
                c = rgb("#d23a32")
            img.putpixel((x, y), c)
    return img


def server_front():
    img = new(rgb("#1c1e22"))
    for y in range(0, 16, 3):
        rect(img, 1, y, 14, y + 1, rgb("#2e3238"))
        px(img, 2, y, rgb("#4cf26a"))
        px(img, 4, y, rgb("#4cf26a") if y % 2 == 0 else rgb("#ffb33a"))
        rect(img, 7, y, 13, y, rgb("#3e434b"))
    return img


def safe_front():
    img = new(rgb("#4a4e55"))
    rect(img, 0, 0, 15, 15, rgb("#3a3d43"))
    rect(img, 1, 1, 14, 14, rgb("#565b63"))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if 2.2 < d < 3.6:
                img.putpixel((x, y), rgb("#c9ced6"))
            elif d <= 2.2:
                img.putpixel((x, y), rgb("#2b2e33"))
    px(img, 7, 4, rgb("#e04848"))
    rect(img, 11, 6, 12, 9, rgb("#c9ced6"))
    return img


def drum_head():
    img = new(rgb("#f2efe6"))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.2:
                img.putpixel((x, y), rgb("#bfc4ca"))
            elif d < 2.5:
                img.putpixel((x, y), rgb("#e6e2d6"))
    return img


def globe_map():
    img = new(rgb("#3b7fc4"))
    rnd = random.Random("globe")
    for _ in range(5):
        cx, cy = rnd.randrange(16), rnd.randrange(2, 14)
        for _ in range(14):
            px(img, (cx + rnd.randrange(-3, 4)) % 16, cy + rnd.randrange(-2, 3), rgb("#5f9a4a"))
    rect(img, 0, 0, 15, 0, rgb("#eef3f7"))
    rect(img, 0, 15, 15, 15, rgb("#eef3f7"))
    return img


def skin():
    img = new(rgb("#f0c7a0"))
    px(img, 5, 6, rgb("#2b2b2b"))
    px(img, 10, 6, rgb("#2b2b2b"))
    rect(img, 6, 9, 9, 9, rgb("#d98a7a"))
    return img


def rubber():
    base = rgb("#26272a")
    img = new(base)
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), mix(base, 0.06 if (x + y * 3) % 5 == 0 else 0))
    return img


def coffee():
    img = new(rgb("#3b2416"))
    for y in range(16):
        for x in range(16):
            if (x * 7 + y * 3) % 9 == 0:
                img.putpixel((x, y), rgb("#5a3a22"))
    rect(img, 0, 0, 15, 1, rgb("#c99a62"))
    return img


def orchard():
    """Opaque 8x8 swatches for three fruits, a banana, leaves and stems."""
    img = new(rgb("674434"), 32)
    palette = [("ac1834", "e43637", "ff7350"), ("4f871e", "94c62c", "cee752"),
               ("dd5916", "fa8d1d", "ffc440"), ("c47c1d", "f7bd28", "ffeb69"),
               ("196240", "388242", "72b94a"), ("482622", "74422b", "b7783d")]
    for index, (shadow, body, light) in enumerate(palette):
        ox, oy = index % 4 * 8, index // 4 * 8
        rng = random.Random("orchard/" + str(index))
        for y in range(8):
            for x in range(8):
                if y < 3:
                    c = blend(rgb(light), rgb(body), (y + 1) / 4)
                else:
                    c = blend(rgb(body), rgb(shadow), (y-3) / 4)
                k = rng.uniform(-.07, .065) if index == 2 else rng.uniform(-.035, .035)
                px(img, ox+x, oy+y, mix(c, k))
        if index < 3:
            for x, y in ((1, 1), (2, 1), (1, 2)):
                px(img, ox+x, oy+y, mix(rgb(light), .4))
    return img


def bowl_glaze():
    """Ivory glaze with a turquoise line just below the rim."""
    img = new(rgb("f5eddb"))
    rows = ("fff8e6", "fff8e6", "eae4cf", "277378", "339a96", "277378", "fff6df", "f9eed8",
            "f6ead5", "f4e7cd", "efe2cb", "ebdbc1", "e4d7bf", "e1d4bc", "d7cab6", "c4b8aa")
    for y, row in enumerate(rows):
        for x in range(16):
            px(img, x, y, mix(rgb(row), .022 if (x + 3*y) % 5 == 0 else 0))
    return img


def fruit():
    img = new(T)
    for (cx, cy, r, c) in ((4, 9, 3.2, "#d23a32"), (11, 9, 3.2, "#f2c14e"), (8, 5, 3.0, "#6cc06a"), (8, 12, 3.0, "#f08a3c")):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    img.putpixel((x, y), mix(rgb(c), 0.25 if (x < cx and y < cy) else -0.1 * (d / r)))
    px(img, 8, 2, rgb("#5a3a22"))
    return img


def candle():
    img = new(rgb("#f4efe0"))
    for y in range(16):
        rect(img, 0, y, 0, y, rgb("#ddd6c2"))
        rect(img, 15, y, 15, y, rgb("#ddd6c2"))
    for x in (3, 4, 11):
        rect(img, x, 0, x, 2 + x % 3, rgb("#fffaf0"))
    return img


def magazines():
    img = new(rgb("#ffffff"))
    rnd = random.Random("magazines")
    colors = ["#e04848", "#4b8bd6", "#f2c14e", "#6cc06a", "#c06ad1", "#f08a3c"]
    for x0 in range(0, 16, 4):
        c = rgb(rnd.choice(colors))
        rect(img, x0, 0, x0 + 3, 15, c)
        rect(img, x0 + 1, 2, x0 + 2, 3, rgb("#ffffff"))
        rect(img, x0 + 1, 6, x0 + 2, 10, mix(c, 0.4))
        rect(img, x0 + 3, 0, x0 + 3, 15, mix(c, -0.3))
    return img


def paper():
    img = new(rgb("#f7f7f2"))
    for y in range(2, 15, 2):
        rect(img, 2, y, 13, y, rgb("#d7dbe2"))
    return img


def spices():
    """Eight distinct jar labels in a 4 x 2 atlas."""
    img = new(rgb("#293b43"),64)
    colors = ("b44a2d","71913e","db992d","633c31","efcc92","b83036","618675","d88949")
    for i,col in enumerate(colors):
        x,y = i%4*16,i//4*32
        fill=rgb(col)
        rect(img,x+1,y,x+14,y+30,rgb("#89a2a3"))
        rect(img,x+2,y+2,x+13,y+28,rgb("#475958"))
        top = (5,8,6,9,7,5,8,6)[i]
        rect(img,x+2,y+top,x+13,y+28,fill)
        rect(img,x+2,y+top,x+13,y+top,mix(fill,.2))
        rect(img,x+3,y+11,x+12,y+21,rgb("#f7e5b7"))
        rect(img,x+3,y+20,x+12,y+21,rgb("#dbbf8b"))
        rect(img,x+6,y+14,x+9,y+16,mix(fill,-.2))
        rect(img,x+5,y+18,x+10,y+18,rgb("#846142"))
        rect(img,x+1,y+2,x+1,y+25,rgb("#d6dfd0"))
        rect(img,x+3,y+2,x+5,y+3,rgb("#e4e6d8"))
        rect(img,x+1,y,x+14,y+1,rgb("#b08248"))
    return img


def photos():
    img = new(rgb("#f3f1ec"))
    rect(img, 1, 1, 14, 14, rgb("#86b8e0"))
    rect(img, 1, 10, 14, 14, rgb("#6aa35a"))
    for (x, y) in ((5, 7), (9, 7)):
        rect(img, x, y, x + 1, y + 1, rgb("#f0c7a0"))
        rect(img, x, y + 2, x + 1, y + 5, rgb("#c43a32") if x == 5 else rgb("#33569a"))
    rect(img, 11, 2, 13, 4, rgb("#fff36b"))
    return img


def radio_front():
    img = new(rgb("#e7d7b5"))
    for y in range(2, 14):
        for x in range(1, 9):
            if (x + y) % 2 == 0:
                img.putpixel((x, y), rgb("#8a6a43"))
    rect(img, 10, 2, 14, 6, rgb("#f6edd0"))
    rect(img, 10, 4, 14, 4, rgb("#c43a32"))
    for (x, y) in ((11, 10), (13, 10)):
        rect(img, x, y, x + 1, y + 1, rgb("#3b2416"))
    return img


def wicker():
    base = rgb("#c49a5c")
    img = new(base)
    for y in range(16):
        for x in range(16):
            k = 0.1 if (x // 2 + y // 2) % 2 == 0 else -0.08
            if (x + y) % 4 == 0:
                k -= 0.12
            img.putpixel((x, y), mix(base, k))
    return img


def toys():
    img = new(T)
    rect(img, 1, 9, 5, 15, rgb("#e04848"))
    rect(img, 1, 9, 5, 9, rgb("#ff8080"))
    for y in range(7, 16):
        for x in range(7, 15):
            if math.hypot(x - 10.5, y - 11.5) < 3.6:
                img.putpixel((x, y), rgb("#4b8bd6") if (x + y) % 4 < 2 else rgb("#f2c14e"))
    rect(img, 6, 3, 9, 7, rgb("#6cc06a"))
    rect(img, 11, 2, 14, 6, rgb("#c48a4a"))
    px(img, 12, 3, rgb("#2b2b2b"))
    px(img, 13, 3, rgb("#2b2b2b"))
    return img


def tools_board():
    img = new(rgb("#c9a26b"))
    for y in range(1, 16, 3):
        for x in range(1, 16, 3):
            px(img, x, y, rgb("#8d6e45"))
    rect(img, 2, 2, 2, 11, rgb("#8d8f94"))
    rect(img, 1, 2, 3, 3, rgb("#55595f"))
    rect(img, 6, 3, 6, 12, rgb("#b8352f"))
    rect(img, 6, 2, 7, 4, rgb("#9ea5ad"))
    rect(img, 10, 2, 13, 3, rgb("#9ea5ad"))
    rect(img, 11, 3, 12, 12, rgb("#d4a832"))
    return img


def blueprint():
    img = new(rgb("#2a5d9e"))
    for x in range(0, 16, 4):
        rect(img, x, 0, x, 15, rgb("#3c74b8"))
    for y in range(0, 16, 4):
        rect(img, 0, y, 15, y, rgb("#3c74b8"))
    rect(img, 3, 3, 12, 3, rgb("#e8f2ff"))
    rect(img, 3, 3, 3, 11, rgb("#e8f2ff"))
    rect(img, 3, 11, 12, 11, rgb("#e8f2ff"))
    rect(img, 12, 3, 12, 11, rgb("#e8f2ff"))
    rect(img, 7, 3, 7, 8, rgb("#e8f2ff"))
    return img


def console():
    img = new(rgb("#1f2024"))
    rect(img, 1, 6, 6, 9, rgb("#2e3036"))
    px(img, 2, 7, rgb("#9ea5ad"))
    px(img, 3, 7, rgb("#9ea5ad"))
    px(img, 2, 8, rgb("#9ea5ad"))
    px(img, 10, 7, rgb("#e04848"))
    px(img, 12, 7, rgb("#4b8bd6"))
    px(img, 11, 6, rgb("#6cc06a"))
    px(img, 11, 8, rgb("#f2c14e"))
    rect(img, 13, 1, 14, 1, rgb("#4cf26a"))
    return img


def wheel():
    img = new(T)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if 6.0 <= d <= 7.9:
                img.putpixel((x, y), rgb("#232427"))
            elif 5.3 <= d < 6.0:
                img.putpixel((x, y), rgb("#a9b0b7"))
            elif d < 1.3:
                img.putpixel((x, y), rgb("#a9b0b7"))
            elif d < 5.3 and (abs(x - 7.5) < 0.6 or abs(y - 7.5) < 0.6 or abs(abs(x - 7.5) - abs(y - 7.5)) < 0.6):
                img.putpixel((x, y), rgb("#c9ced6"))
    return img


def espresso_panel():
    # 7 x 2.75 model units, with the two push buttons modelled separately.
    img = Image.new("RGBA", (32, 16), rgb("#19252c"))
    for y, col in [(0, "#76878d"), (1, "#394952"), (14, "#101820"), (15, "#53646c")]:
        rect(img, 0, y, 31, y, rgb(col))
    for x, lamp in [(3, "#6cf6ba"), (26, "#ffb248")]:
        rect(img, x - 1, 3, x + 3, 5, rgb("#09131d"))
        rect(img, x, 4, x + 2, 4, rgb(lamp))
        rect(img, x - 1, 7, x + 3, 13, rgb("#0a1014"))
    for y in range(16):
        for x in range(9, 23):
            d = math.hypot(x - 15.5, (y - 7.5) * .8)
            if d <= 6:
                col = "#10191f" if d > 5.4 else ("#e5a84e" if d > 4.3 else "#fff2ce")
                px(img, x, y, rgb(col))
    for x, y in [(12, 8), (13, 5), (15, 3), (18, 5), (19, 8)]:
        px(img, x, y, rgb("#364857"))
    for i in range(4):
        px(img, 15 + i, 9 - i, rgb("#c64326"))
    rect(img, 15, 9, 16, 10, rgb("#21313b"))
    return img


def espresso_beans():
    img = Image.new("RGBA", (32, 8), rgb("#24343e"))
    rng = random.Random(801)
    for i in range(3):
        for x in range(-2 + i % 2 * 2, 32, 4):
            y = 2 + i * 2 + rng.choice((0, 0, 1))
            for u, v, color in [(0, 0, "#965436"), (1, 0, "#653420"), (2, 0, "#bb7451"),
                                (0, 1, "#633524"), (1, 1, "#8d4a2d"), (2, 1, "#48291f")]:
                if 0 <= x + u < 32 and y + v < 8:
                    px(img, x + u, y + v, rgb(color))
    for x in range(32):
        px(img, x, 0, rgb("#16232e"))
        px(img, x, 1, rgb("#56656b"))
        px(img, x, 7, rgb("#38292a"))
    for y in range(1, 7):
        for x in (4, 5, 8, 24):
            u = x - y // 2
            c = img.getpixel((u, y))
            px(img, u, y, tuple((a * 2 + b) // 3 for a, b in zip(c, rgb("#cddfdf"))))
    return img


def espresso_grid():
    img = new(rgb("#454e54"))
    for x in range(1, 16, 2):
        rect(img, x, 1, x, 14, rgb("#151d23"))
    for y in (0, 15):
        rect(img, 0, y, 15, y, rgb("#8b9a9f"))
    return img


def espresso_foam():
    img = new(rgb("#f7f3e5"))
    rect(img, 1, 1, 14, 14, rgb("#87432a"))
    rect(img, 2, 2, 13, 13, rgb("#d98a47"))
    for y, row in enumerate(("..oo..oo..", ".o##oo##o.", "o########o", "o########o",
                             ".o######o.", "..o####o..", "...o##o...", "....oo....")):
        for x, c in enumerate(row):
            if c != ".":
                px(img, 3 + x, 4 + y, rgb("#fff2cf" if c == "#" else "#f0bf78"))
    return img



def kettle_gauge():
    """Decorative water level and tick marks on both sides."""
    img = Image.new("RGBA", (8, 16), rgb("#26333b"))
    rect(img, 1, 1, 6, 14, rgb("#10232e"))
    rect(img, 1, 2, 6, 12, rgb("#466174"))
    rect(img, 1, 6, 6, 12, rgb("#147880"))
    rect(img, 1, 6, 6, 6, rgb("#78edda"))
    rect(img, 2, 2, 2, 5, rgb("#8fa9ac"))
    rect(img, 2, 7, 2, 11, rgb("#2bb6ae"))
    for y in (3, 5, 7, 9, 11):
        rect(img, 4 if y % 4 == 3 else 5, y, 6, y, rgb("#fff4d8"))
    rect(img, 3, 14, 4, 14, rgb("#ffa93b"))
    return img


def kettle_spout():
    img = Image.new("RGBA", (16, 8), rgb("#c0c6c7"))
    rect(img, 0, 0, 15, 0, rgb("#f8f6e8"))
    rect(img, 2, 1, 13, 6, rgb("#566572"))
    rect(img, 2, 2, 13, 5, rgb("#15232d"))
    return img


def blender_panel():
    img = Image.new("RGBA", (32, 16), rgb("#192830"))
    for y, col in [(0, "#60727d"), (1, "#304450"), (14, "#101820"), (15, "#4c5a62")]:
        rect(img, 0, y, 31, y, rgb(col))
    for x, light in [(4, "#44debb"), (25, "#ffaf48")]:
        rect(img, x - 1, 4, x + 3, 10, rgb("#0b181c"))
        rect(img, x, 5, x + 2, 6, rgb(light))
        rect(img, x, 8, x + 2, 9, rgb("#576975"))
    for x, y in ((9, 9), (10, 6), (12, 4), (15, 3), (18, 4), (20, 6), (21, 9)):
        rect(img, x, y, x + 1, y, rgb("#f8cd76" if x >= 18 else "#d7e3dd"))
    return img


def blender_dial():
    img = new(rgb("#1c2a32"), 8)
    for y in range(8):
        for x in range(8):
            d = math.hypot(x - 3.5, y - 3.5)
            if d <= 4:
                px(img, x, y, rgb(("#edf8fc" if y < 4 else "#8497a4") if d > 2.7 else "#3b4e56"))
    rect(img, 3, 1, 4, 3, rgb("#ffcb68"))
    return img


def blender_glass():
    img = Image.new("RGBA", (20, 24), rgb("#93d8e6", 40))
    for x in (0, 19):
        rect(img, x, 0, x, 23, rgb("#9ec4d3", 155))
    for y in (0, 23):
        rect(img, 0, y, 19, y, rgb("#698f9e", 188))
    for i in range(6):
        rect(img, 2, 3 + i * 3, 5 if i % 2 == 0 else 3, 3 + i * 3, rgb("#284555", 204))
        rect(img, 2, 4 + i * 3, 5 if i % 2 == 0 else 3, 4 + i * 3, rgb("#f3ffff", 230))
    for y in range(1, 23):
        if y not in (7, 8, 18):
            px(img, 17, y, rgb("#ecffff", 130))
    for i in range(6):
        px(img, 15 - i, 1 + i, rgb("#edffff", 155))
        px(img, 14 - i, 1 + i, rgb("#cbf5ff", 94))
    return img


def blender_mix():
    img = Image.new("RGBA", (16, 12))
    rng = random.Random(1602)
    for x in range(16):
        for y in range(12):
            c = blend(rgb("#ffaf54"), rgb("#d84332"), y / 11)
            px(img, x, y, mix(c, rng.uniform(-.06, .06)))
        rect(img, x, 0, x, rng.choice((0, 0, 1)), rgb("#ffdf92"))
    for x, y in ((3, 2), (6, 4), (9, 2), (13, 3), (2, 7), (10, 6)):
        px(img, x, y, rgb("#ffd885"))
    return img


def blender_berry():
    img = new(rgb("#bd2433"), 8)
    rect(img, 0, 0, 6, 5, rgb("#ed3943"))
    rect(img, 1, 1, 3, 1, rgb("#ff8270"))
    for x, y in ((1, 3), (5, 2), (3, 5), (6, 5)):
        px(img, x, y, rgb("#ffdb91"))
    rect(img, 2, 0, 5, 0, rgb("#42814b"))
    px(img, 4, 1, rgb("#77a63b"))
    return img


def blender_mango():
    img = new(rgb("#f09a23"), 8)
    rect(img, 0, 0, 6, 5, rgb("#ffcf41"))
    rect(img, 1, 1, 5, 3, rgb("#ffdf6a"))
    rect(img, 1, 1, 2, 2, rgb("#ffef9f"))
    return img



def _oven_window(fan):
    img = new(rgb("#13212a"), 32)
    rect(img, 1, 1, 30, 30, rgb("#374650"))
    rect(img, 2, 2, 29, 29, rgb("#0e171c"))
    for y in range(4, 28):
        for x in range(3, 29):
            c = blend(rgb("#323f48"), rgb("#131c24"), y / 30)
            if x in (4, 27):
                c = rgb("#4c5556")
            if fan:
                dx, dy = x-15.5, (y-14)*.76
                r = math.hypot(dx, dy)
                if 5 < r < 5.9 or r < 1.6:
                    c = rgb("#647077")
                elif r < 4.7 and math.cos(5*math.atan2(dy, dx) + r*.5) > 0:
                    c = rgb("#52616a")
            if y in (17, 23) and 4 <= x <= 27:
                c = rgb("#9d7958" if not fan else "#85939a")
            if y in (16, 22) and 4 < x < 27 and x % 3 == 0:
                c = rgb("#5d6466")
            if x + y//2 in (14, 15, 16, 19, 32, 33):
                c = blend(c, rgb("#a3c6d6"), .18)
            px(img, x, y, c)
    rect(img, 4, 3, 27, 3, rgb("#778c95"))
    rect(img, 5, 28, 26, 28, rgb("#27353f"))
    return img


def oven_fan():
    return _oven_window(True)


def oven_controls():
    img = Image.new("RGBA", (32, 16), rgb("#11232b"))
    rect(img, 1, 1, 30, 1, rgb("#465a65"))
    rect(img, 2, 2, 29, 13, rgb("#0e191d"))
    segments = {"1": ("010", "110", "010", "010", "111"),
                "8": ("111", "101", "111", "101", "111"),
                "0": ("111", "101", "101", "101", "111")}
    for start, digit in zip((3, 11, 19), "180"):
        for y, row in enumerate(segments[digit]):
            for x, bit in enumerate(row):
                if bit == "1":
                    rect(img, start+x*2, 3+y*2, start+x*2+1, 4+y*2, rgb("#78edc4"))
    rect(img, 26, 3, 28, 5, rgb("#ffca60"))
    px(img, 27, 4, rgb("#10252b"))
    return img


def wash_controls():
    img = Image.new("RGBA", (64, 8), rgb("#1b2b35"))
    rect(img, 0, 0, 63, 0, rgb("#4b626b"))
    rect(img, 0, 7, 63, 7, rgb("#10191d"))
    for x, c in ((2, "#55ddbc"), (9, "#a2b2b6"), (16, "#a2b2b6"), (23, "#a2b2b6")):
        rect(img, x, 2, x+4, 5, rgb("#0c171c"))
        rect(img, x+1, 3, x+3, 4, rgb(c))
    for x in (34, 39, 44):
        rect(img, x, 2, x+2, 4, rgb("#84ddd4" if x == 34 else "#51646c"))
    rect(img, 51, 2, 61, 5, rgb("#121f28"))
    rect(img, 52, 3, 57, 4, rgb("#efb75b"))
    return img


def wash_badge():
    img = new(rgb("#e6eee9"))
    rect(img, 0, 0, 15, 3, rgb("#24626e"))
    for i, col in enumerate(("#209570", "#70b956", "#f2c450", "#e67839", "#bc4135")):
        rect(img, 1, 5+i*2, 4+i*2, 6+i*2, rgb(col))
    rect(img, 11, 5, 14, 6, rgb("#1f3038"))
    px(img, 10, 6, rgb("#1f3038"))
    return img


def sink_panel():
    img = Image.new("RGBA", (16, 32), rgb("#d9dfdd"))
    for i, shade in enumerate(("#f9f8ed", "#ebece5", "#c5cecc", "#a9b5b4", "#dee4e1")):
        rect(img, i, i, 15-i, 31-i, rgb(shade))
    rect(img, 3, 28, 12, 28, rgb("#faf8ed"))
    rect(img, 12, 4, 12, 27, rgb("#f5f5ed"))
    rect(img, 0, 31, 15, 31, rgb("#a7b3b5"))
    return img


def sink_floor():
    img = new(rgb("#83949f"))
    for x in range(16):
        for y in range(16):
            d = math.hypot(x-7.5, y-7.5)
            shade = "#95a6af" if x < y else "#a5b3bb"
            if min(x, y, 15-x, 15-y) == 0:
                shade = "#617584"
            if abs(x-y) == 0 or x+y == 15:
                shade = "#bdcbd0"
            if d < 3.25:
                shade = "#dce5e7" if d > 2.45 else "#435862"
            if d < 1 or (d < 2.4 and (x+y)%2 == 0):
                shade = "#182a34"
            px(img, x, y, rgb(shade))
    return img


def soap_bottle():
    img = new(rgb("#135c63"))
    rect(img, 1, 0, 14, 13, rgb("#18817e"))
    rect(img, 2, 1, 3, 13, rgb("#3bad99"))
    rect(img, 3, 4, 12, 10, rgb("#fff4d9"))
    rect(img, 6, 6, 9, 8, rgb("#289480"))
    rect(img, 7, 5, 8, 6, rgb("#289480"))
    return img


def cabinet_wood(name):
    """Finer grain for joinery. Does not change the general furniture planks."""
    base = rgb({"oak":"#bd8651", "spruce":"#875b3d", "birch":"#e2ca95",
                "dark_oak":"#573625", "cherry":"#ab5549", "white":"#eeeae0"}[name])
    rand = random.Random("cabinet/" + name)
    img = new(base, 32)
    for y in range(32):
        row = rand.uniform(-.06, .048)
        for x in range(32):
            k = row + rand.uniform(-.015,.015)
            px(img,x,y,mix(base,k if name != "white" else k*.36))
    for _ in range(56):
        x, y = rand.randrange(32), rand.randrange(32)
        length = rand.randrange(3,14)
        k = rand.choice((-.15,-.09,.075,.105))
        if name == "white":
            k *= .27
        for dx in range(length):
            px(img,(x+dx)%32,y,mix(base,k))
    return img


def counter_edge():
    img = Image.new("RGBA",(32,4))
    stone = countertop()
    for x in range(32):
        for y, shade in enumerate((.20, .04, -.04, -.32)):
            px(img,x,y,mix(stone.getpixel((x,y)),shade))
    return img


def reeded_glass():
    """Baked silhouettes behind fluted glass in a solid door panel."""
    img = Image.new("RGBA",(16,32),rgb("#273b3e"))
    rect(img,2,4,13,13,rgb("#344f52"))
    rect(img,2,17,13,27,rgb("#344a4c"))
    for x,h in ((3,5),(7,7),(11,6)):
        rect(img,x,13-h,x+2,12,rgb("#bfc8bf"))
        rect(img,x,13-h,x+2,13-h,rgb("#eff1da"))
        rect(img,x+2,14-h,x+2,12,rgb("#788e89"))
    for y in (20,22,24,26):
        rect(img,4,y,11,y,rgb("#c6d1c7"))
        rect(img,5,y+1,10,y+1,rgb("#81968f"))
    rect(img,2,14,13,15,rgb("#5a5246"))
    rect(img,2,14,13,14,rgb("#998467"))
    for y in range(32):
        for x in range(16):
            c = blend(img.getpixel((x,y)),rgb("#597375"),.32)
            c = mix(c,(.12,-.1,.04,-.05)[x%4])
            if x + y//3 in (10,11,17):
                c = mix(c,.125)
            px(img,x,y,c)
    return img


def recipe_books():
    img = new(rgb("#fff7db"),32)
    for i, col in enumerate(("287c78","ab422a","d69533","284056")):
        x = i*8
        c = rgb(col)
        rect(img,x,0,x+7,31,c)
        rect(img,x,0,x,31,mix(c,.23))
        rect(img,x+7,0,x+7,31,mix(c,-.31))
        for y in (2,25,28):
            rect(img,x+1,y,x+6,y,rgb("#f8ce81"))
        rect(img,x+2,6,x+5,9,rgb("#fff3c9"))
        for y in range(12,21,3):
            rect(img,x+3,y,x+4,y+1,rgb("#e3d299"))
    return img


def shelf_leaves():
    img = new(rgb("#3f7646"),8)
    rng = random.Random("herbs")
    for y in range(8):
        for x in range(8):
            c = blend(rgb("#8eb65b"),rgb("#215c43"),y/7)
            px(img,x,y,mix(c,rng.choice((0,-.17,.08,-.03))))
    return img


def woven_bin():
    img = new(rgb("#bd8852"))
    for y in range(16):
        for x in range(16):
            c = "#ad7542" if (x+y//2*2)%4 < 2 else "#dfa86b"
            px(img,x,y,mix(rgb(c),-.18 if y%2 else 0))
    rect(img,0,0,15,1,rgb("#835338"))
    rect(img,5,3,10,5,rgb("#604130"))
    return img


def plate_edge():
    img = Image.new("RGBA",(16,4),rgb("#f3edde"))
    rect(img,0,2,15,2,rgb("#277879"))
    rect(img,0,3,15,3,rgb("#a6aaa2"))
    return img
