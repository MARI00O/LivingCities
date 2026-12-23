"""Original cafe furniture and food sprites. Run after runData to refresh the printed prices."""
import json
import random
from pathlib import Path
from PIL import Image
from furniture_textures import rgb, new, rect, px
from generate_furniture import Box, FACES, shop_pane
from market_textures import letters

ROOT = Path(__file__).resolve().parents[2]
SHOPS = ROOT / "src/generated/resources/data/livingcities/livingcities/shop"
PALETTE = dict(x="512a22", b="934021", c="ca6326", d="f89b39", h="ffda81", w="fff6d5",
               p="f4638d", r="b13253", a="ffabc1", m="45b9a2", g="176355", t="152e32",
               s="c6d6c6", j="743e2b", l="e14543", k="eec793")
SPRITES = {
    "croissant": """
.....xxxxxx.....
...xxhhhhddxx...
..xhdxhhddxdhx..
.xhddcxddxcddhx.
.xddccxddxccddx.
.xhdccxbxxcddhx.
xbddcxbccbxcdcbx
xhdcbxxxxxxbcdhx
xhdcx......xcdhx
xcdxx......xxdcx
xbcdx......xdcxx
.xbdx......xdbx.
.xbdcx....xcdbx.
..xbxx....xxbx..
...x........x...
""",
    "glazed_donut": """
.....xxxxxx.....
...xxaaaaaaxx...
..xawwppphppax..
.xawppmppppwpax.
.xappprrrpppppx.
xaphprxxxxrphppx
xappxj....xppmpx
xpppxb....xppppx
xphppxxxxxppwppx
xdpmmpppapphppdx
xbdppphpppaprdbx
.xdprppprpppddx.
.xbddpppddddcbx.
..xbcdpdcccbxx..
...xxbbbbbxx....
.....xxxxx......
""",
    "takeaway_coffee": """
.....tttttt.....
...ttsssssstt...
..twwwwwwwwwst..
.tttttttttttttt.
.tssssssssssstt.
..tttttttttttt..
..twwwwwwwwsst..
...tmmggggggt...
...tmgghhgggt...
...tmghghhggt...
...tmgghghggt...
...tmgghhgggt...
...tggggggggt...
....twwwwsst....
....tsssssst....
.....tttttt.....
""",
    "bread": """
..........xxxx..
........xxhhddx.
......xxdhhbdcdx
....xxhbxddhcdbx
...xhdhdcddcbbx.
..xhbxddcccbxx..
.xhhdcddcbxx....
xhdddcbbxx......
xcdccbxx........
.xbbxx..........
..xx............
""",
    "cake": """
......ll........
...llwwwwll.....
..wwwwllwwwwll..
.wwllwwwwwwwwww.
.wwwwwwwwwwwwww.
.kwwkkwwwkkkwwk.
.dkkddkkkdddkkd.
.cccccccccccccc.
.llllllllllllll.
.wwwwwwwwwwwwww.
.dddddddddddddd.
.bbbbbbbbbbbbbb.
""",
    "pumpkin_pie": """
......xxxx......
....xxhhddxx....
..xxhdwwwwddxx..
.xhdddhhhhdddhx.
xhddddwwwwddddhx
xddddddddddddddx
xccddddddddddccx
.xccccccccccccx.
.xbbbbbbbbbbbbx.
..xxxxxxxxxxxx..
""",
}


def icon(key):
    im = new()
    lines = SPRITES[key].strip().splitlines()
    for y, line in enumerate(lines):
        for x, c in enumerate(line):
            if c != ".":
                px(im, x, y+(16-len(lines))//2, rgb(PALETTE[c]))
    return im


def surface(key, color, size=16, spread=6):
    rng = random.Random(key)
    im = new(rgb(color), size)
    for y in range(size):
        for x in range(size):
            delta = rng.randint(-spread, spread)
            px(im, x, y, tuple(max(0, min(255, v+delta)) for v in rgb(color)[:3]) + (255,))
    return im


def board(shop):
    # Reuse the sale icons. All four displayed prices are for a single item.
    products = ("takeaway_coffee", "croissant", "glazed_donut", "pumpkin_pie") if shop == "cafe" else (
        "bread", "croissant", "glazed_donut", "cake")
    listings = json.loads((SHOPS / (shop + ".json")).read_bytes())["offers"]
    prices = {i["item"]["id"].split(":")[-1]: i["buy_price_cents"] for i in listings
              if i.get("buy_price_cents") and i["item"].get("count", 1) == 1}
    im = surface(shop, "183438" if shop == "cafe" else "462735", 128, 4)
    gold = rgb("ffd890")
    for x in (4, 122):
        rect(im, x, 5, x+1, 122, gold)
    for y in (4, 122):
        rect(im, 5, y, 122, y+1, gold)
    alphabet = {"B":"65656","A":"25755","K":"55655","E":"74647","R":"65655","Y":"55222","C":"74447","F":"74644"}
    title = shop.upper()
    w = 3
    for i, char in enumerate(title):
        for y, word in enumerate(alphabet[char]):
            for x in range(3):
                if int(word) & (4 >> x):
                    u = 65-6*len(title)+i*12+x*w
                    rect(im, u, 10+y*w, u+2, 12+y*w, gold)
    for sx in (16, 110):
        rect(im, sx-5, 16, sx+5, 17, gold)
        rect(im, sx-1, 13, sx+1, 20, gold)
    for i, key in enumerate(products):
        y = 28+i*23
        # The source archive includes the generated data for offline regeneration.
        price = prices[key]
        text = f"{price//100}.{price%100:02d}"
        image = icon(key).resize((21,21), Image.Resampling.NEAREST)
        im.paste(image, (12, y), image)
        x = 119-16*len(text)
        for u in range(38, x-4, 6):
            rect(im, u, y+13, u+1, y+14, rgb("a0b7a0"))
        letters(im, x, y, text, "fff4cd", 4)
    return im


def textures():
    colors = {"bistro_green":"1c655a", "bistro_coral":"a73d38", "bistro_dark":"143e36",
              "bistro_marble":"e9d8b8", "bistro_wood":"8d4932", "bistro_caramel":"ac4820",
              "bistro_crust":"dc7428", "bistro_flake":"f4b24f", "bistro_jam":"ba3445",
              "bistro_cream":"fff2d6", "bistro_pink":"e95e86", "bistro_cocoa":"5b2b26"}
    out = {k:surface(k,v,16,11 if "crust" in k or "flake" in k else 6) for k,v in colors.items()}
    for key in ("bistro_green","bistro_coral"):
        im=out[key]
        for x in range(16):
            for y in range(x%2,16,2):
                c=im.getpixel((x,y))
                px(im,x,y,tuple(v+5 for v in c[:3])+(255,))
    im=out["bistro_wood"]
    for x in range(16):
        for y in range(16):
            shift=[-35,12,4,-3][x%4]
            px(im,x,y,tuple(v+shift for v in im.getpixel((x,y))[:3])+(255,))
    for x,y in [(0,3),(8,7),(9,7),(2,2),(4,1),(3,2),(11,6),(15,5),(12,6),(6,15),(7,14),(1,12)]:
        px(out["bistro_marble"],x,y,rgb("d3c09d"))
    for shop in ("cafe","bakery"):
        out["chalk_"+shop] = board(shop)
    im = out["bistro_layers"] = surface("layer", "d76a21")
    for x in range(16):
        for y in range(16):
            shade = ("aa4518","c96521","ed9237","fbb752","db7023","e88326","b5471d","cc5922")[(y+x//6)%8]
            px(im,x,y,rgb(shade))
    im = out["latte_art"] = surface("latte", "984322")
    for edge in (0,15):
        rect(im,edge,0,edge,15,rgb("ffeed0"))
        rect(im,0,edge,15,edge,rgb("ffeed0"))
    for y,line in enumerate([".www..www.","wwwwwkwkww","wwkkwwkkww","wkkwwwwkkw",
                             ".wkkwwkkw.","..wkkwkw..","...wkkw...","....ww....","....w....."]):
        for x,c in enumerate(line):
            if c!=".":
                px(im,x+3,y+4,rgb("e89748" if c=="k" else "fff4d8"))
    im = out["cup_sleeve"] = surface("cup", "236960")
    for y,line in enumerate(["...hhh..","..hhhhh.",".hhhw.hh",".hhw.hhh","hhw.hhh.","hh.hhhh.",".hhhh...","..hh...."]):
        for x,c in enumerate(line):
            if c!=".":
                px(im,x+4,y+4,rgb(PALETTE[c]))
    im = out["sprinkles"] = surface("sugar","f57093")
    for x,y,c in [(2,2,"w"),(11,2,"m"),(6,5,"h"),(1,9,"m"),(9,10,"w"),(5,13,"j"),(13,13,"h"),(13,6,"r")]:
        rect(im,x,y,x+1,y+1,rgb(PALETTE[c]))
    im = out["cafe_loaf"] = surface("loaf","db762d",16,13)
    for x in (1,6,11):
        for y in range(3,13):
            u=x+y//4
            px(im,u,y,rgb("98371c"))
            px(im,u+1,y,rgb("ffd57e"))
    im = out["cafe_sign"] = surface("sign","17433c",32)
    for y in (3,27):
        rect(im,3,y,28,y+1,rgb("eabf6e"))
    letters(im,5,9,"LC","ffdfa2",3)
    return out


def b(x,y,z,X,Y,Z,t,**kwargs):
    return Box([x,y,z],[X,Y,Z],t,**kwargs)


def counter():
    boxes = [b(.25,0,.5,15.75,1,15.5,"bistro_dark"),
             b(0,1,.5,16,13,16,"bistro_green"),
             b(0,13,.5,16,13.5,16,"brass"),
             b(0,13.5,0,16,16,16,"bistro_marble"),
             b(.5,2,.25,15.5,12,.5,"bistro_wood",fit=("north",)),
             b(.25,1.5,.125,15.75,2,.5,"brass"), b(.25,12,.125,15.75,12.5,.5,"brass")]
    for x in (.25,15):
        boxes.append(b(x,2,0,x+.75,12,.25,"bistro_dark"))
    return boxes


def table():
    return [b(2,0,2,14,1,14,"bistro_dark"), b(3,1,3,13,1.5,13,"brass"),
            b(6,1.5,6,10,3,10,"bistro_dark"), b(6.5,3,6.5,9.5,12,9.5,"bistro_green"),
            b(6.25,12,6.25,9.75,13,9.75,"brass"), b(2,13,2,14,14,14,"walnut"),
            b(0,14,0,16,14.5,16,"brass"), b(0,14.5,0,16,16,16,"bistro_marble")]


def chair():
    boxes = [b(2,5.5,2,14,6.5,14,"walnut"),b(2,6.5,2,14,7,12.5,"brass"),
             b(2,7,2,14,8,12.5,"bistro_green"), b(3.5,10,12.75,12.5,15,14,"bistro_green"),
             b(2,15,12.5,14,16,14,"walnut"),b(3.5,10,12.5,12.5,10.5,12.75,"brass")]
    for x in (2,12.5):
        boxes.append(b(x,6.5,12.5,x+1.5,15,14,"walnut",grain="y"))
        for z in (2,12.5):
            boxes.extend([b(x,0,z,x+1.5,1,z+1.5,"brass"), b(x,1,z,x+1.5,5.5,z+1.5,"walnut",grain="y")])
    return boxes


def booth():
    boxes=[b(.75,0,2,15.25,2,15,"walnut"),b(0,2,1.5,16,4,16,"bistro_cocoa"),
           b(0,4,1,16,4.5,16,"brass"),b(0,4.5,1,16,8,12,"bistro_coral"),
           b(0,4.5,12,16,8,16,"bistro_cocoa"),b(0,8,14,16,16,16,"bistro_cocoa"),
           b(0,15.5,12.5,16,16,14,"brass")]
    for x in range(0,16,4):
        boxes.append(b(x+.063,8,12,x+3.937,15.5,14,"bistro_coral"))
        boxes.append(b(x+1.75,11.75,11.75,x+2.25,12.25,12,"brass"))
    return boxes


def board_model(key):
    return [b(.5,.5,15.25,15.5,15.5,16,"walnut"),
            b(1.25,1.25,14.875,14.75,14.75,15.25,"bistro_cocoa",
              faces={"north":"chalk_"+key},fit=("north",)),
            b(.5,.5,14.5,15.5,1.25,15.25,"brass"), b(.5,14.75,14.5,15.5,15.5,15.25,"brass"),
            b(.5,1.25,14.5,1.25,14.75,15.25,"walnut"), b(14.75,1.25,14.5,15.5,14.75,15.25,"walnut")]


def pendant(on):
    return [b(6,15,6,10,16,10,"brass"),b(7.625,10,7.625,8.375,15,8.375,"black"),
            b(6.75,9,6.75,9.25,10,9.25,"brass"), b(5.5,8,5.5,10.5,9,10.5,"bistro_dark"),
            b(4,6.75,4,12,8,12,"bistro_green"),b(3,5.5,3,13,6.75,13,"bistro_green"),
            b(3,5,3,13,5.5,13,"brass"),b(4,4.5,4,12,5,12,"bistro_cream"),
            b(6.25,3,6.25,9.75,4.5,9.75,"glow" if on else "bulb_off",glow=FACES if on else ())]


def crescent(x,y,z):
    # Five wrapped dough segments. The two tips curve forward onto the tray.
    boxes=[]
    for dx, width, offset, depth, h in [(-3,1,-1.875,2,1.125),(-2,1,-1.125,2.5,1.75),
                                         (-1,2,-.75,2.75,2.125),(1,1,-1.125,2.5,1.75),(2,1,-1.875,2,1.125)]:
        u,v = x+dx,z+offset
        boxes.append(b(u,y,v,u+width,y+h-.375,v+depth,"bistro_layers",fit=("north","south","west","east")))
        boxes.append(b(u+.0625,y+h-.375,v+.125,u+width-.0625,y+h,v+depth-.125,"bistro_flake",faces={"up":"bistro_layers"},uv={"up":[0,1.5,12,5]}))
    return boxes


def donut(x,y,z):
    boxes=[]
    for low, high, texture in ((0,1.125,"bistro_flake"),(1.125,1.75,"bistro_pink")):
        for i,j,I,J in ((-2,-2.5,2,-.75),(-2,.75,2,2.5),(-2.5,-.75,-.75,.75),(.75,-.75,2.5,.75)):
            boxes.append(b(x+i,y+low,z+j,x+I,y+high,z+J,texture,
                           faces={"up":"sprinkles"} if low else {}))
    for u,h in ((-1.6,.5),(.825,.75)):
        boxes.append(b(x+u,y+h,z-2.625,x+u+.625,y+1.75,z-2.5,"bistro_pink"))
    for u,v,t in ((-1.5,-2,"bistro_cream"),(-.25,-1.5,"bistro_green"),(.825,-2,"bistro_flake"),
                  (-1.75,0,"bistro_jam"),(1.25,1.375,"bistro_cream"),(-1,1,"bistro_flake")):
        boxes.append(b(x+u,y+1.75,z+v,x+u+.5,y+1.875,z+v+.375,t))
    return boxes


def loaf(x,y,z):
    return [b(x-2.75,y,z-1.5,x+2.75,y+.5,z+1.5,"bistro_caramel"),
            b(x-3,y+.5,z-1.75,x+3,y+1.5,z+1.75,"bistro_crust"),
            b(x-2.75,y+1.5,z-1.5,x+2.75,y+2.125,z+1.5,"bistro_flake"),
            b(x-2.25,y+2.125,z-1.125,x+2.25,y+2.5,z+1.125,"bistro_crust",
              faces={"up":"cafe_loaf"},fit=("up",))]


def cake(x,y,z):
    boxes=[]
    for low,high,tex in ((0,.5,"bistro_cocoa"),(.5,1,"bistro_cream"),(1,1.5,"bistro_jam"),
                         (1.5,2,"bistro_cocoa"),(2,2.5,"bistro_cream")):
        boxes.append(b(x-2.5,y+low,z-2,x+2.5,y+high,z+2,tex))
    for u,v in ((-1.75,-1.25),(.625,-.25),(-.75,.5)):
        boxes.append(b(x+u,y+2.5,z+v,x+u+1,y+3.25,z+v+1,"bistro_jam"))
    return boxes


def showcase(bread):
    boxes=[b(.375,0,.375,15.625,1,15.625,"bistro_dark"), b(0,1,.375,16,5.75,16,"bistro_wood",fit=("north",)),
           b(0,5.75,0,16,6.25,16,"brass"),b(0,6.25,0,16,7,16,"bistro_marble"),
           b(5.5,1.375,.125,10.5,5.375,.375,"brass"),
           b(5.75,1.625,0,10.25,5.125,.125,"cafe_sign",fit=("north",)),
           b(.75,7,8,15.25,8.75,15.25,"walnut"),b(.75,8.75,8,15.25,9,15.25,"brass"),
           b(.75,7,.875,15.25,7.25,7.875,"bistro_cream"),b(.75,9,8.125,15.25,9.25,15.125,"bistro_cream")]
    for x in (0,15.25):
        for z in (0,15.25):
            boxes.append(b(x,7,z,x+.75,15.25,z+.75,"brass"))
        boxes.append(b(x,15.25,0,x+.75,16,15.25,"bistro_dark"))
    # Leave the top front edge frameless so both shelves stay visible from above.
    boxes.append(b(0,15.25,15.25,16,16,16,"bistro_dark"))
    boxes.extend([shop_pane([.75,7,.125],[15.25,15.5,.375],"north"),
                  shop_pane([.75,7,15.625],[15.25,15.25,15.875],"south"),
                  shop_pane([.125,7,.75],[.375,15.25,15.25],"west"),
                  shop_pane([15.625,7,.75],[15.875,15.25,15.25],"east"),
                  shop_pane([.75,15.5,.125],[15.25,15.875,15.25],"up")])
    for x in (4.5,11.5):
        boxes.extend((loaf if bread else crescent)(x,7.25,4.375))
        boxes.extend((cake if bread else donut)(x,9.25,11.5))
    return boxes


def tray():
    boxes=[b(1,0,2,15,.5,14,"walnut"),b(1,.5,2,15,1,2.5,"bistro_wood"),
           b(1,.5,13.5,15,1,14,"bistro_wood"),b(1,.5,2.5,1.5,1.25,13.5,"brass"),
           b(14.5,.5,2.5,15,1.25,13.5,"brass"),b(1.5,.5,2.5,14.5,.625,13.5,"paper"),
           b(2,.625,5,7.5,1,10.5,"porcelain"), b(3.125,1,6.125,6.375,1.75,9.375,"bistro_green"),
           b(2.75,1.75,5.75,6.75,4.875,9.75,"bistro_green"),
           b(2.625,4.875,5.625,6.875,5.25,9.875,"bistro_cream",faces={"up":"latte_art"},fit=("up",)),
           b(4.375,2.25,4.5,5.125,2.75,5.75,"bistro_green"),b(4.375,4,4.5,5.125,4.5,5.75,"bistro_green"),
           b(4.375,2.25,4,5.125,4.5,4.5,"bistro_green"),
           b(7.625,.625,4.5,14.375,1,11.25,"porcelain"),
           b(3,.625,11.625,11,.75,12.875,"bistro_coral"),
           b(4,.75,12,9.5,1,12.375,"satin_steel"),b(9.5,.75,11.75,10.75,1.125,12.625,"satin_steel")]
    return boxes + crescent(11,1,7.625)


def cups():
    boxes=[b(1,0,3,15,.75,13,"bistro_dark"),b(1,.75,3,15,2.5,13,"bistro_wood",fit=("north",)),
           b(1,2.5,3,15,2.875,13,"brass")]
    for x,z,h in ((4.5,6.125,3),(4.5,10.5,2),(11,10.5,1)):
        boxes.extend([b(x-1.5,2.875,z-1.5,x+1.5,3.75,z+1.5,"paper"),
                      b(x-1.75,3.75,z-1.75,x+1.75,6,z+1.75,"cup_sleeve",fit=("north","west","east","south"))])
        for i in range(h):
            y=6+i
            boxes.append(b(x-1.75,y,z-1.75,x+1.75,y+.625,z+1.75,"paper"))
            boxes.append(b(x-2,y+.625,z-2,x+2,y+1,z+2,"bistro_cream"))
        boxes.append(b(x-1.625,6+h,z-1.625,x+1.625,6+h+.063,z+1.625,"bistro_cocoa"))
    boxes.extend([b(8,2.875,3.625,14,5.875,7.75,"bistro_green"),b(8.5,5.875,4.5,13.5,6.125,7,"black"),
                  b(9,6.125,5,13,7.375,6.25,"paper"),b(9.25,7.375,4.625,12.25,8.25,5.875,"bistro_cream")])
    return boxes


def generate(g):
    art = textures()
    items = g.ASSETS / "textures/item"
    for folder in (g.TEX_DIR, g.MODEL_DIR, items):
        folder.mkdir(parents=True,exist_ok=True)
    for key in ("takeaway_coffee","croissant","glazed_donut"):
        icon(key).save(items / (key+".png"))
    for key,image in art.items():
        g.DEFAULT_TEX[key] = g.NS + key
        image.save(g.TEX_DIR / (key+".png"))
    models = {"cafe_counter": (counter(),"bistro_wood"), "cafe_table":(table(),"bistro_marble"),
              "cafe_chair":(chair(),"bistro_green"), "cafe_booth":(booth(),"bistro_coral"),
              "cafe_tray":(tray(),"walnut"), "cup_station":(cups(),"cup_sleeve"),
              "pastry_case":(showcase(False),"bistro_wood"),"bread_case":(showcase(True),"bistro_wood"),
              "cafe_menu":(board_model("cafe"),"walnut"),"bakery_menu":(board_model("bakery"),"walnut"),
              "cafe_pendant":(pendant(False),"bistro_green"),"cafe_pendant_on":(pendant(True),"bistro_green")}
    for name,(boxes,particle) in models.items():
        render = "translucent" if name.endswith("_case") else "cutout"
        g.write_model(name,boxes,particle,render,g.DISPLAY_WALL if name.endswith("_menu") else None)
    return len(models)


if __name__ == "__main__":
    import generate_furniture
    generate(generate_furniture)

