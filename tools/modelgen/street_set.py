"""Wooden mailbox and transit sign. Run python tools/modelgen/street_set.py after the wood pass."""
from joinery import Block, canvas, fittings, paint, wood


def post(model, slot, y):
    def tex(*args):
        return (slot, *args)
    model.box([6, 0, 6], [10, 1, 10], tex(0, y, 4, 2), up=tex(3, y, 4, 4))
    model.box([6.5, 1, 6.5], [9.5, 2.5, 9.5], tex(2, y+1, 3, 3), up=tex(4, y, 3, 2))
    beam = ("post", 0, 4, 6, 2, 1) if slot == "post" else ("sign", 16, 20, 6, 4, 1)
    model.box([7, 2.5, 7], [9, 8, 9], beam)


def mailbox():
    body, cap, pillar = wood("oak"), wood("dark_oak"), wood("spruce")
    metal = canvas("453a30")
    fittings(metal, 0)
    # A separate 16x10 door face. The narrow dark slot sits under a raised lip.
    front = wood("spruce")
    paint(front, 0, 0, [
        "tLLLLLLLLLLLLLLt",
        "tbbKKKKKKKKKKbbt",
        "tbbddddddddddbbt",
        "tbbssssssssssbbt",
        "tbbsWWWWWWWWsbbt",
        "tbbsWDWWWWDWsbbt",
        "tbbsWWDWWDWWsbbt",
        "tbbswwwDDwwwsbbt",
        "tLbssssssssssbLt",
        "dddddddddddddddd",
    ], dict(t="694327", L="dbb572", b="b28550", d="563929", K="291d1b", s="805631",
            W="fff7d6", w="efdbb3", D="b17c42"))
    # Light running edge and dark rain grooves on the lid.
    paint(cap, 0, 12, ["HLHHHHLHHHHHLHHH", "bbbbcbbbbccbbbbb",
                      "aabbaaaabaaaabaa", "ssssssssssssssss"],
          dict(H="8e6540", L="a27a53", b="69442c", c="724b31", a="4c301f", s="321e18"))
    flag = canvas("852729")
    paint(flag, 0, 0, ["lLllLl", "hrhhrh", "rrhrrr", "ssrsrs"],
          dict(L="ff9f70", l="e7654d", h="d14834", r="bc392f", s="8d2b2b"))
    # Post gets the full top half of a spruce strip; hardware sits below it.
    pillar.paste(metal.crop((0, 0, 16, 4)), (0, 8))
    pillar.paste(metal.crop((0, 12, 16, 16)), (0, 12))
    model = Block("mailbox", dict(body=body, front=front, top=cap, post=pillar, flag=flag))
    post(model, "post", 8)
    model.box([5, 8, 4], [11, 9, 12], ("post", 0, 6, 8, 2))
    # Corner stiles and long planks stop at the two end panels.
    model.box([4, 9, 3], [12, 14, 4], ("post", 0, 0, 5, 1, 1), north=("front", 0, 0, 16, 10))
    model.box([4, 9, 4], [12, 14, 12], ("body", 0, 0, 16, 10),
              down=("body", 0, 0, 8, 8), up=("body", 0, 0, 8, 8))
    model.box([4, 9, 12], [12, 14, 13], ("post", 0, 0, 5, 1, 1), south=("body", 0, 0, 8, 5))
    model.box([3.5, 14, 2.5], [12.5, 15, 13.5], ("top", 0, 12, 11, 4), up=("top", 1, 0, 9, 11))
    model.box([4.75, 15, 2.75], [11.25, 16, 13.25], ("top", 0, 12, 10, 3),
              up=("top", 0, 0, 10, 7, 1))
    gold = ("post", 0, 12, 5, 3)
    model.box([5.5, 13.5, 2.5], [10.5, 13.875, 3], gold)
    model.box([4.25, 9, 2.625], [11.75, 9.5, 3], ("top", 0, 12, 8, 2))
    model.box([12, 10, 8], [12.5, 12, 10], ("top", 0, 4, 2, 2))
    model.box([12.5, 10.5, 8.5], [13.25, 16, 9.5], ("flag", 0, 1, 6, 2, 1))
    model.box([12.5, 14, 5.5], [13.25, 16, 8.5], ("flag", 0, 0, 6, 4))
    model.box([13.25, 10.5, 8.5], [13.5, 11.5, 9.5], gold)
    model.save()


def sign():
    atlas = canvas("1a3939", 32)
    fittings(atlas, 16)
    # Galvanised post, with a bright edge that catches the light.
    paint(atlas, 16, 20, ["hssssh", "mmmmmm", "dddddd", "nnnnnn"],
          dict(h="98acb2", s="718892", m="48606c", d="304352", n="1d2b37"))
    paint(atlas, 0, 0, [
        "dddddddddddddddddddddddd",
        "dLttttttttttttttttttttLd",
        "dtgggggggLLLLLLgggggggtd",
        "dtgggLWWWWWWWWWWWWLgggtd",
        "dtgggWkkkkkkkkkkkkWgggtd",
        "dtgggWllccckllccccWgggtd",
        "dtgggWlccccklcccccWgggtd",
        "dtgggWkkkkkkkkkkkkWgggtd",
        "dtgggWWWWWWWWWWWWWWgggtd",
        "dtgggWLLWWWWWWWWLLWgggtd",
        "dtgggskkkwwwwwwkkksgggtd",
        "dtggggkkkggggggkkkggggtd",
        "dLttttttttttttttttttttLd",
        "dddddddddddddddddddddddd",
    ], dict(d="162e31", t="dba85f", L="ffda81", g="236062", W="fff6da", l="87ccc0",
            c="48888a", k="11272c", s="9d885e", w="d8c99e"))
    model = Block("bus_stop_sign", {"sign": atlas})
    post(model, "sign", 16)
    model.box([6.25, 8, 6.75], [9.75, 9, 9.75], ("sign", 0, 16, 4, 2))
    edge = ("sign", 0, 16, 12, 2)
    face = ("sign", 0, 0, 24, 14)
    model.box([2, 9, 7.5], [14, 16, 9.5], edge, north=face, south=face,
              west=("sign", 0, 17, 7, 2, 1), east=("sign", 0, 17, 7, 2, 1))
    model.save()


if __name__ == "__main__":
    mailbox()
    sign()
