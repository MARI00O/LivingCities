"""Modular transit pavilion for the street furniture lane. Run with Pillow."""
import json
from PIL import Image, ImageDraw
from joinery import ROOT, Block, canvas, paint

STEEL = dict(k="121e29", d="213343", m="364d5b", s="526d76", l="7f9aa0", w="bed2cf",
             u="18434b", t="21666c", c="35888b", a="6ab9ae", o="b57535", y="efb152", h="ffdb87")


def metal():
    sheet = canvas("2d4650")
    paint(sheet, 0, 0, [
        "lsmdlsmdmsmdsmdk", "lsmdlsmdmsmdsmdk",
        "ssmdlsmdmsmdsmdk", "lsmdlsmdmsmdsmdk", "lsmdlsmdmsmdsmdk",
        "lsmdmsmdmsmdsmdk", "lsmdmsmdmsmdsmdk", "lsmdmsmdmsmdsmdk",
        "lsmdmsmdmsmdsmdk", "ssmdmsmdmsmdsmdk", "ssmdmsmdmsmdsmdk",
        "ssmdmsmdmsmdsmdk", "lsmdmsmdmsmdsmdk", "lsmdmsmdmsmdsmdk",
        "lsmdmsmdmsmdsmdk", "ssmdmsmdmsmdsmdk",
    ], STEEL)
    paint(sheet, 4, 0, ["lssssslslssl","mmmsmmmmmmms","dddddddddddd",
                       "kdkddkkddkdk","mmssmmmmssmm","ccttttcctttt",
                       "ttutttttttut","yyyyhyyyyyhy","oooooyoooooo",
                       "kkddddddddkk","msmmmmmsmmmm","sdmmmmmmmdls",
                       "slllllllllls","llwwwwwwwwll","ddmmmmmmmmdd","kkkkkkkkkkkk"],STEEL)
    return sheet


def glazing():
    pic = Image.new("RGBA",(16,16))
    # Clear cutouts keep the panes readable without sorting transparent surfaces.
    paint(pic, 0, 0, [
        "aaaaaaaaaaaaaaaa", "a......ss..h...a", "s.....sh..h....s", "s....sh..h.....s",
        "s...ss..h......s", "s..ss..........s", "s..s...........s", "s..............s",
        "att..tt..tt..tta", "s..............s", "s...........s..s", "s..........ss..s",
        "s.........ss...s", "s........s.....s", "s..............s", "tttttttttttttttt",
    ], dict(s="8bc4ce",h="dbf7ee",a="649fa9",t="40878d"))
    return pic


def timetable():
    pic = canvas("17303d",32)
    pen = ImageDraw.Draw(pic)
    pen.rectangle((1,1,30,30),"#eaead3")
    pen.rectangle((1,1,30,8),"#18606a")
    pen.rectangle((1,9,30,9),"#f9b743")
    paint(pic, 3, 2, [".wwwwww.", "wttwtttw", "wttwtttw", "wwwwwwww", "wywwwwyw", ".k....k."],
          dict(w="fff3d4", t="163b48", y="ffcd59", k="172d32"))
    pen.rectangle((14,3,28,3),"#abddd0")
    for x in (14,20,27):
        pen.rectangle((x,2,x+1,4),"#ffe69c")
    pen.rectangle((14,6,23,6),"#74aca8")
    digits = {"0":"75557", "1":"26227", "2":"71747", "3":"71717", "4":"55711",
              "5":"74717", "6":"74757", "7":"71111", "8":"75757", "9":"75717"}
    for y,label,color in ((11,'06:20','#19877f'),(17,'12:45','#d89330'),(23,'18:30','#b45243')):
        pen.rectangle((3,y,8,y+4),color)
        pen.rectangle((4,y+2,7,y+2),"#f6edd0")
        pen.rectangle((6,y+1,6,y+3),"#f6edd0")
        x=11
        for c in label:
            if c==':':
                pen.point((x,y+1),"#273c44")
                pen.point((x,y+3),"#273c44")
                x+=2
                continue
            for v,mask in enumerate(digits[c]):
                for u in range(3):
                    if int(mask)&(4>>u):
                        pen.point((x+u,y+v),"#273c44")
            x+=4
    pen.rectangle((3,29,28,29),"#95aca5")
    return pic


def canopy_sheet():
    pic=canvas("304452",32)
    pen=ImageDraw.Draw(pic)
    for x in range(0,32,8):
        pen.rectangle((x,0,x+6,15),"#435963")
        pen.line((x,0,x,15),"#607883")
        pen.line((x+6,0,x+6,15),"#374d59")
    for y,col in enumerate(("7faba7","388588","24676d","1f595f","f2b74f","845326","192c38","213543")):
        pen.line((0,16+y,31,16+y),"#"+col)
    for x in (2,29):
        pen.point((x,18),"#9bbab6")
    pen.rectangle((0,24,31,31),"#293d47")
    pen.rectangle((1,25,30,30),"#a7783c")
    pen.rectangle((2,25,29,29),"#ffda82")
    pen.rectangle((3,26,28,28),"#fff5cd")
    return pic


def frame(*coords):
    return ("frame", *coords)


def panel(block, end=False, board=False):
    rail=frame(4,0,12,3)
    dark=frame(4,1,12,3)
    post=frame(0,0,4,16)
    for x in (0,15):
        block.box([x,0,14],[x+1,16,16],post,up=rail,down=dark)
    for y in (0,15):
        block.box([1,y,14],[15,y+1,16],rail,east=None,west=None,down=dark)
    glass=("glass",0,0,16,16)
    block.box([1,1,14.75],[15,15,15.25],None,north=glass,south=glass)
    if end:
        block.box([7,0,1],[9,16,3],post,up=rail,down=dark)
        for y in (0,15):
            block.box([7,y,3],[9,y+1,14],rail,north=None,south=None,down=dark)
        block.box([7.75,1,3],[8.25,15,14],None,west=glass,east=glass)
        if board:
            block.box([1,.5,0],[15,15.5,1],post,north=("board",0,0,32,32),
                      south=frame(4,0,12,4),up=rail,down=dark)
            block.elements[-1]["faces"]["north"]["neoforge_data"]={"block_light":12,"ambient_occlusion":False}


def canopy(block):
    top=("roof",0,0,32,16)
    edge=("roof",0,16,32,8)
    block.box([0,.5,0],[16,3,16],frame(4,0,12,4),up=top,north=edge,down=frame(4,1,12,3))
    block.box([2,0,3],[14,.5,5],frame(4,0,12,3),down=("roof",0,24,32,8),up=None)
    block.elements[-1]["faces"]["down"]["neoforge_data"]={"block_light":15,"ambient_occlusion":False}


def main():
    sheets=dict(frame=metal(),glass=glazing(),board=timetable(),roof=canopy_sheet())
    for name,pic in sheets.items():
        pic.save(ROOT / f"textures/block/shelter_{name}.png")
    for part in ("window","end","timetable","roof"):
        model=Block("shelter_"+part,sheets)
        if part=="roof":
            canopy(model)
        else:
            panel(model,part!="window",part=="timetable")
        # Register the decals on the two faces of a pane instead of mirroring them through the glass.
        for element in model.elements:
            for direction in ("south", "east"):
                face=element["faces"].get(direction)
                if face and face["texture"]=="#glass":
                    u,v,U,V=face["uv"]
                    face["uv"]=[U,v,u,V]
        keys=sorted({f["texture"][1:] for e in model.elements for f in e["faces"].values()})
        slots={key:"livingcities:block/shelter_"+key for key in keys}
        slots["particle"]=slots["frame"]
        data={"parent":"block/block","textures":slots,"elements":model.elements,
              "display":{"gui":{"rotation":[23,211,0],"scale":[.63]*3}}}
        if 'glass' in keys:
            data["render_type"]="minecraft:cutout"
        (ROOT / f"models/block/{model.name}.json").write_bytes((json.dumps(data,indent=2)+"\n").encode())


if __name__=="__main__":
    main()
