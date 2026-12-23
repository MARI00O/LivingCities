"""Living Cities market sprites. Shop labels use the bundled grocery's base prices."""
import json
from pathlib import Path
from PIL import Image
from furniture_textures import rgb, mix, blend, new, rect, px, T

# Each column is a product. Top 24 pixels are the front, last eight the folded top.
RANGES = {
    "harvest": ("apple", "carrot", "melon_slice", "beetroot"),
    "dairy": ("milk_bucket", "sweet_berries", "egg", "sugar"),
    "pantry": ("cooked_cod", "potato", "mushroom_stew", "cooked_porkchop"),
    "snacks": ("cookie", "apple", "pumpkin_pie", "honey_bottle"),
}
# Wrapper, band, dark ink, light ink and eight rows of original pixel art.
PACKS = {
    "apple": ("b43642", "f9c054", "bd2030", "ff6451", "....x.gg ...gggg. .rr.xx.. rwwrrrx. rwrrrrrx rrrrrrxx .rrrxxx. .xx.xx.."),
    "carrot": ("e57e21", "47884b", "bb4f11", "ff9b23", ".....g.g ....ggg. ...rr.gg ..rwrrg. ..rrxx.. .rxrr... .rr..... x......."),
    "melon_slice": ("249075", "ffd062", "922436", "ff6673", "........ ........ .rrxrrr. rrxrrxrr grrrxrrg gwwrrwwg .ggwwgg. ...gg..."),
    "beetroot": ("66365e", "b6cb6c", "802348", "d44b6d", "..g.ggg. ..ggg... ...gg... .rrrrrx. rrwwrrxx .rrrrxx. ..rrxx.. ....x..."),
    "milk_bucket": ("2875ad", "8fdad6", "225081", "6cbcf3", "...rx... ..rrrx.. ..rwrx.. .rwwwrx. .rwwwrx. .rrwrrx. ..rrxx.. ...xx..."),
    "sweet_berries": ("a72c67", "f496b7", "9c1840", "e53862", ".gg..gg. ..gggg.. .rrg.rr. rwrxrwrx rrxxrrxx ..rrrx.. ..rwxx.. ...xx..."),
    "egg": ("d19448", "eecc68", "de8228", "ffd75d", "...ww... ..wwww.. .wwwrrw. .wrrrrx. .wrrrxw. .wwxxww. ..wwww.. ........"),
    "sugar": ("3c989d", "ffd0ad", "4f91a1", "a6d9e8", "........ ..rrrr.. .rwwwrx. .wwwwwx. .wwwwrx. .rrrxxx. ..xxxx.. ........"),
    "cooked_cod": ("275986", "59c4c5", "1b566c", "4abec1", "........ ...rr... .rrrrr.r rrxwrrxr wrrrxxxr .xxxx..x ...x.... ........"),
    "potato": ("9a6835", "c9d979", "a56426", "f8c963", "........ ..rrrr.. .rrrwrr. rrwrrrxx rrrrxrrx .rrrxxx. ..xxxx.. ........"),
    "mushroom_stew": ("b44029", "e8c175", "83371b", "ee6940", "...rr... .rwrrrx. rrwrrwrx rrrrrrxx xxxxxxxx ...ww... ..rwwx.. ..xxxx.."),
    "cooked_porkchop": ("974241", "ffad69", "9c3e32", "f58060", "........ ....rrr. ..rrwrrx .rrwrrrx rrrwrrxx rrwwxxx. .rxxx... ........"),
    "cookie": ("267e94", "ffb748", "784024", "de9040", "..rrrr.. .rxrrrx. rrrrxrrx rxrrrrrx rrrxrrxx .rrrrxx. ..xxxx.. ........"),
    "pumpkin_pie": ("733e77", "ffb44d", "a84b28", "ff932a", "...gg... ..rrrr.. .rwrxrr. rrrrxrrx rrrxrrrx rrrxrrrx .rrxrrx. ..xxxx.."),
    "honey_bottle": ("d67912", "663841", "91501e", "f7b719", "..xxxx.. ..rrrr.. .xrrrrx. .rwwrrx. .rwrrrx. .rrrrrx. .rrrrrx. ..xxxx.."),
}
FONT = {
    "0": "75557", "1": "26227", "2": "71747", "3": "71717", "4": "55711",
    "5": "74717", "6": "74757", "7": "71122", "8": "75757", "9": "75717",
    ".": "00002", "L": "44447", "C": "74447", "A": "25755", "B": "65656",
    "-": "00700", "S": "74717", "N": "57775", "K": "55655", " ": "00000",
}


def letters(img, x, y, message, color, scale=1):
    for char in message:
        for dy, row in enumerate(FONT[char]):
            for dx in range(3):
                if int(row) & (4 >> dx):
                    i, j = x + dx*scale, y + dy*scale
                    rect(img, i, j, i+scale-1, j+scale-1, rgb(color))
        x += 4*scale


def wrappers(items):
    img = Image.new("RGBA", (64, 32))
    for index, key in enumerate(items):
        paper, band, ink, light, glyph = PACKS[key]
        x = index*16
        for y in range(32):
            for u in range(16):
                c = rgb(band if y in (1, 4, 20, 21, 27, 28) else paper)
                k = (.14 if u in (1, 2) else -.19 if u in (0, 14, 15) else 0)
                px(img, x+u, y, mix(c, k + (.15 if y in (0, 24, 26) else -.14 if y in (23, 31) else 0)))
        rect(img, x+3, 2, x+12, 3, rgb("fff6db"))
        rect(img, x+2, 8, x+13, 14, rgb("fff0cc"))
        rect(img, x+3, 7, x+12, 15, rgb("fff0cc"))
        rect(img, x+5, 6, x+10, 16, rgb("fff0cc"))
        colors = {"w": "ffffff", "r": light, "x": ink, "g": "398449"}
        for dy, row in enumerate(glyph.split()):
            for dx, char in enumerate(row):
                if char in colors:
                    px(img, x+4+dx, 7+dy, rgb(colors[char]))
        rect(img, x+4, 18, x+11, 18, rgb("fff6db"))
        rect(img, x+5, 22, x+10, 22, rgb("ffdbab"))
    return img


def tickets(prices):
    img = Image.new("RGBA", (64, 16), rgb("24323b"))
    for i, cents in enumerate(prices):
        x, y = 32*(i % 2), 8*(i//2)
        rect(img, x+1, y, x+30, y+7, rgb("fff3d4"))
        rect(img, x+1, y, x+7, y+7, rgb("ffb735" if i % 2 == 0 else "ff8054"))
        for j in (0, 2, 3):
            rect(img, x+3+j, y+2, x+3+j, y+5, rgb("693525"))
        value = f"{cents // 100}.{cents % 100:02d}"
        letters(img, x+11, y+1, value, "152337")
    return img


def register_display():
    img = Image.new("RGBA", (64, 32), rgb("112a37"))
    rect(img, 0, 0, 63, 5, rgb("288380"))
    # Compact menu control for the shared till.
    for y in (0, 2, 4):
        rect(img, 2, y, 8, y, rgb("fffce6"))
    for x, h in ((56, 1), (58, 2), (60, 3)):
        rect(img, x, 4-h, x, 4, rgb("c8ffeb"))
    for y, col, width in ((9, "febe54", 12), (16, "e87258", 10), (23, "56c6a9", 15)):
        rect(img, 3, y, 7, y+4, rgb(col))
        rect(img, 10, y, 10+width, y+1, rgb("ecf5ef"))
        rect(img, 10, y+3, 17, y+3, rgb("769ba6"))
    rect(img, 29, 8, 61, 20, rgb("193f47"))
    letters(img, 30, 10, "0.00", "91ffe0", 2)
    for x, c in ((29, "4c7684"), (40, "d57543"), (51, "3aa57d")):
        rect(img, x, 23, x+9, 28, rgb(c))
        rect(img, x+2, 25, x+6, 25, rgb("fff1ce"))
    return img


def register_keys():
    img = Image.new("RGBA", (32, 16), rgb("19252f"))
    for row in range(4):
        for i in range(8):
            x, y = 4*i, 4*row
            c = "d1dddc" if 1 <= i <= 4 else "7792a1"
            if i == 7:
                c = ("d04735", "edb94b", "43b688", "43b688")[row]
            rect(img, x, y, x+2, y+2, rgb(c))
            rect(img, x, y+2, x+2, y+2, mix(rgb(c), -.25))
            px(img, x+1, y+1, rgb("3b4854"))
    return img.transpose(Image.Transpose.ROTATE_180)


def receipt():
    img = new(rgb("fff9e5"))
    rect(img, 3, 2, 12, 3, rgb("334655"))
    for y in (5, 7, 9):
        rect(img, 2, y, 8, y, rgb("7e898c"))
        rect(img, 11, y, 13, y, rgb("54636a"))
    for x in (2, 3, 5, 8, 9, 11, 13):
        rect(img, x, 12, x, 14, rgb("293849"))
    return img


def led_total():
    img = Image.new("RGBA", (32, 8), rgb("112634"))
    letters(img, 11, 1, "0.00", "8cffbd")
    for x, h in ((2, 2), (4, 3), (6, 4)):
        rect(img, x, 6-h, x, 5, rgb("3bcfaf"))
    return img


def store_glass():
    img = new(rgb("7fd5e8", 23), 32)
    for y in range(32):
        for x in range(32):
            if (x+y in (10, 11, 14, 33, 34, 35, 38) and x % 19 < 16):
                px(img, x, y, rgb("ecfeff", 59 if x+y < 20 else 38))
            if min(x, y, 31-x, 31-y) == 0:
                px(img, x, y, rgb("9ae6ed", 108))
    return img


def basket_mesh():
    img = Image.new("RGBA", (32, 16), T)
    for x in range(32):
        for y in range(16):
            if x % 4 == 1 or y in (2, 8, 14):
                px(img, x, y, rgb("a0b7bc" if x % 4 == 1 else "ccd7d3"))
    return img


def pastry():
    img = new(rgb("d9914a"))
    for y in range(16):
        for x in range(16):
            row = ("fff4d1" if y < 3 else "bf4051" if y in (4, 11) else
                   "fff4e1" if y in (5, 6, 12) else "e5a450")
            px(img, x, y, mix(rgb(row), .14 if (3*x+y*5) % 7 == 0 else -.05))
    return img


def machine_marquee():
    img = Image.new("RGBA", (64, 16), rgb("182c3f"))
    for x in range(64):
        for y in (0, 1, 14, 15):
            px(img, x, y, rgb("fba949" if x < 32 else "ff684e"))
    for x in range(6):
        rect(img, 7-x, 5+x, 15-x, 5+x, rgb("ff8356"))
        rect(img, 51-x, 5+x, 59-x, 5+x, rgb("59dcd0"))
    letters(img, 24, 3, "LC", "fff4cb", 2)
    return img


def vend_pad():
    img = Image.new("RGBA", (16, 32), rgb("1b2935"))
    for i, digit in enumerate("123456789-0-"):
        x, y = 1+5*(i % 3), 1+8*(i//3)
        color = "227566" if i == 11 else "963b35" if i == 9 else "4d6473"
        rect(img, x-1, y-1, x+3, y+5, rgb(color))
        letters(img, x, y, digit, "fff4dd")
    return img


def candy_mix():
    img = new(rgb("652b4c"), 32)
    colors = ("ec414c", "39beb6", "ffc330", "68bc4b", "b961b4", "448cda", "f47d35")
    for row in range(7):
        for col in range(-1, 7):
            x, y = col*6 - 1 + (row % 2)*3, row*5 - 1
            base = rgb(colors[(row*2 + col*3 + row//3 + col//2) % len(colors)])
            for dy, inset in enumerate((1, 0, 0, 0, 1)):
                rect(img, x+inset, y+dy, x+4-inset, y+dy, mix(base, (.24, .1, 0, -.12, -.3)[dy]))
            px(img, x+1, y+1, rgb("fff1ce"))
    return img


def cold_led():
    img = Image.new("RGBA", (32, 16), rgb("102b39"))
    letters(img, 2, 3, "-18", "74f7fd", 2)
    letters(img, 27, 3, "C", "ebfff9")
    return img


def vend_screen():
    img = new(rgb("102f47"))
    for y in range(2, 8):
        rect(img, 2, y, 13, y, rgb("45bac4"))
    letters(img, 4, 2, "A1", "fff5c3")
    for x, c in ((2, "ff8b38"), (7, "ffdb70"), (12, "69e2b3")):
        rect(img, x, 11, x+1, 12, rgb(c))
    return img


def slot_codes():
    img = Image.new("RGBA", (64, 32), rgb("26333f"))
    for row in range(3):
        for col in range(3):
            x, y = 6+21*col, 8*row
            rect(img, x-2, y+1, x+8, y+6, rgb("fff6c1"))
            letters(img, x, y+1, "CBA"[row] + str(col+1), "21222e")
    return img


def textures():
    path = Path(__file__).resolve().parents[2] / "src/generated/resources/data/livingcities/livingcities/shop/grocery.json"
    prices = {offer["item"]["id"].split(":")[-1]: offer["buy_price_cents"]
              for offer in json.loads(path.read_bytes())["offers"]}
    out = {}
    for family, ids in RANGES.items():
        out["market_" + family] = wrappers(ids)
        if family != "snacks":
            out["prices_" + family] = tickets([prices[name] for name in ids])
    for fn in (register_display, register_keys, receipt, led_total, store_glass, basket_mesh, pastry,
               machine_marquee, vend_pad, candy_mix, cold_led, vend_screen, slot_codes):
        out[fn.__name__] = fn()
    return out
