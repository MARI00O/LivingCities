"""Original enamel mailbox and inventory icons kept alongside the park collection."""
import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/livingcities"
PALETTE = {
    ".":"00000000", "K":"111c26", "D":"1c3140", "B":"204763", "b":"256085",
    "T":"247fa0", "t":"38a1b4", "A":"74d4cf", "a":"b3f3df", "W":"fff4d8",
    "w":"d8e1d1", "s":"95b7ba", "m":"527381", "d":"35505c",
    "G":"ffdb77", "g":"eba040", "O":"bf622c", "o":"7e3929",
    "R":"e94839", "r":"ad2930", "P":"ff8561", "Y":"fff1a8"
}

def sprite(name, rows, fill="K"):
    pic = Image.new("RGBA", (16,16), "#" + PALETTE[fill])
    assert len(rows) <= 16
    for y, row in enumerate(rows):
        assert len(row) <= 16, row
        for x, c in enumerate(row):
            pic.putpixel((x,y),tuple(bytes.fromhex(PALETTE[c])) if c == '.' else (*bytes.fromhex(PALETTE[c]),255))
    pic.save(ROOT / ("textures/" + name + ".png"))

def art():
    sprite("block/city_mailbox", [
        "ttttATtttTTT", "TbTTTTTTTTTb", "TbTTTTTTTTTb", "TbTTTTTTTTTb",
        "bbTbbbbbbbbB", "BbbbbbbbbbbB", "BBBDDDDDDBBB", "DDDDDDDDDDDD",
        "GGgggggggggO", "ooOOOOOOOooo", "BBBBBBBBBBBB", "DDDDDDDDDDDD",
    ],"B")
    sprite("block/city_mailbox_front", [
        "tTTTTTTb", "TbKKKKBB", "TbbbbbbB", "bsWWWWsB", "bWssssWB", "BwwwwwwB",
        "tttttttt", "TTTTTTTT", "BBbbbbBB", "DDDDDDDD", "GGgggggO", "oooooooo",
    ],"b")
    sprite("block/city_mailbox_top", [
        "attttttttttT","tTTTTTTTTTTb","tTTTTttTTTTb","tTttTTTTTTTb",
        "tTTTTTTTTTTb","tTTTTTTTTTTb","tTTTTTTTTTTb","tTTTTTTTTTTb",
        "tTTTTTTTTTTb","tTTTTTTTTTTb","TbbbbbbbbbbB","bbbbbbbbbbbb",
    ],"T")
    sprite("block/city_mailbox_post", [
        "smmdmmmd","mddDdddD","mddDdddD","mddDdddD","mddDdddD","mddDdddD",
        "mddDdddD","dDDKDDDK","GGgggggO","oOOOOOoo","smmdmmmd","dDDKDDDK",
    ],"d")
    sprite("block/city_mailbox_flag",["PPPR","RRRr","Rrrr","rooo","YGGg","gOOO","KKKK"],"r")
    sprite("item/debit_card",[
        "................","................","................",
        ".KKKKKKKKKKKKKK.","KaAAtTTTTttAAttK","KAttTTTTTTtGGgtK",
        "KtYGGgTTTTtGGgTK","KtGgGOTTTbBBgBTK","KTggOOtTbbBBDDBK",
        "KTttTTbbbBDDDDBK","KTaabaabaabaabBK","KbbBBBBBBBBBBDDK",
        "KBDDDDDDDDDDDDKK",".KKKKKKKKKKKKKK."
    ],".")
    sprite("item/house_key",[
        "..........oooo..",
        ".........oGYYGo.",
        "........oGYggGgo",
        "........oYgoooGo",
        "........oYo..ogO",
        "........oYgooogO",
        ".......oYYGgggOo",
        "......oYgOooooo.",
        ".....oYgOo......",
        "....oYgGgo......",
        "...oYgOOGgo.....",
        "..oYgO.oOO......",
        ".oYgGo..o.......",
        "oYgOGgo.........",
        "ogO.ogo.........",
        ".o...o.........."
    ],".")

def box(lo, hi, tex, uv, faces=None, skip=()):
    data = {}
    for d in ("north","south","west","east","up","down"):
        if d in skip:
            continue
        key, crop = (faces or {}).get(d,(tex,uv))
        assert all(0 <= v <= 16 for v in crop) and crop[0]!=crop[2] and crop[1]!=crop[3]
        data[d] = {"texture":"#"+key, "uv":crop}
        if d=="down" and lo[1]==0:
            data[d]["cullface"]="down"
    return {"from":lo,"to":hi,"faces":data}

def write(name, aliases, parts):
    path = ROOT / ("models/block/" + name + ".json")
    model={"parent":"block/block","textures":{k:"livingcities:block/"+v for k,v in aliases.items()},
           "elements":parts, "display":{"gui":{"rotation":[25,215,0],"translation":[0,0,0],"scale":[0.72]*3}}}
    path.write_text(json.dumps(model,indent=2)+"\n",encoding="utf-8",newline="\n")

def models():
    # Rolled canopy, a brass slot hood, an inset enamel door and a real signal flag.
    mail = [
        box([6,0,6],[10,1,10],"post",[0,10,4,12]),
        box([6.5,1,6.5],[9.5,2,9.5],"post",[0,8,3,9],skip=("down",)),
        box([7,2,7],[9,8,9],"post",[0,1,2,7],skip=("up","down")),
        box([5,8,5],[11,9,11],"post",[0,11,6,12],skip=("up",)),
        box([4,9,3],[12,14,13],"body",[0,0,10,5],{
            "north":("front",[0,0,8,6]),"south":("body",[1,0,9,5]),
            "down":("body",[0,4,8,12])},skip=("up",)),
        box([4,14,2.5],[12,14.5,13],"body",[0,0,10,1],
            {"north":("top",[0,0,8,1]),"up":("top",[0,0,8,11])}),
        box([4.75,14.5,2.75],[11.25,15,12.75],"body",[0,1,10,2],
            {"up":("top",[0,0,7,10])},skip=("down",)),
        box([5.5,13,2.5],[10.5,13.5,3],"body",[0,8,5,9],skip=("south",)),
        box([4,9,2.75],[12,9.5,3],"body",[0,6,8,7],skip=("south",)),
        box([12,10.5,9],[12.5,12,10.5],"post",[0,0,2,2],skip=("west",)),
        box([12.5,11,9.25],[13,16,10.25],"flag",[2,0,3,4]),
        box([12.5,14,7],[13,16,9.25],"flag",[0,0,3,2],skip=("south",)),
        box([13,11,9.25],[13.25,12,10.25],"flag",[0,4,1,5],skip=("west",)),
    ]
    write("city_mailbox",{"particle":"city_mailbox","body":"city_mailbox",**{k:"city_mailbox_"+k for k in ("front","top","post","flag")}},mail)

if __name__=="__main__":
    art()
    models()
