"""Park bench with a riveted cast-iron base. Run after generating the six furniture woods."""
from joinery import Block, canvas, fittings, paint, wood


def make():
    sheet = canvas("634126", 32)
    sheet.paste(wood("oak"), (0, 0))
    sheet.paste(wood("spruce"), (16, 0))
    # Laid-out strips for the metalwork. Each bracket has a brass fastener.
    paint(sheet, 16, 16, [
        "hhsshhssshhsshhh", "dgmmsmmmmmgdmmdd", "nddndddnddddnddn",
        "shssmssmmsssssmm", "mmmmdmmdmmmmmdmd", "ddnndddnddnddddd",
        "hsshhssmmsshmssh", "msmmmmddmdmmmmmd", "mmmmdmdmmddmmmmd",
        "dmddmdmddmdddmdd", "nnnndnnndnnnnnnn",
        "shmmshmmsmmmhssh", "msmmmsmmmmsmmmsm", "dddmdmdmddddmddd",
        "nddnddnnnndndnnn", "nnnnnnnnnnnnnnnn",
    ], dict(n="19212a", d="273542", m="435564", s="637984", h="84979d", g="e5ae55"))
    fittings(sheet, 16)
    # Pinned rails and boards. Leave other rows clean for the seat surface.
    for y in (1, 9):
        paint(sheet, 0, y, ["..G..........G.."], {"G": "60452c"})
    for y in (1, 5, 13):
        paint(sheet, 16, y, [".o........o....."], {"o": "d0a161"})
    model = Block("park_bench", {"bench": sheet}, .635)
    def tex(*args):
        return ("bench", *args)

    ends = tex(0, 24, 2, 2)
    iron = tex(16, 19, 3, 3)
    bolt = tex(16, 16, 3, 3)
    # Full-width seat with small drainage gaps and two pinned back boards.
    for i, z in enumerate((2, 5.5, 9)):
        model.box([0, 6, z], [16, 8, z+3], tex(0, 0 if not i else 5, 16, 2),
                  up=tex(0, 4*i, 16, 3), down=tex(0, 12, 16, 3),
                  east=tex(0, 24, 3, 2), west=tex(0, 24, 3, 2))
    for i, y in enumerate((9, 12.75)):
        model.box([0, y, 12], [16, y+3.25, 13.5], tex(0, 8*i, 16, 4),
                  east=tex(0, 24, 2, 3), west=tex(0, 24, 2, 3),
                  up=tex(0, 4, 16, 2), down=tex(0, 6, 16, 2))

    # Flared shoes and steel rails carry the seat. The handrails stay warm wood.
    for x in (1, 13):
        for z in (3, 10.5):
            model.box([x-.25, 0, z-.25], [x+2.25, 1, z+2.25], tex(16, 19, 3, 3), up=iron)
            model.box([x, 1, z], [x+2, 4, z+2], tex(16, 22, 3, 5))
        model.box([x-.25, 4, 2.5], [x+2.25, 6, 14.75], tex(16, 16, 12, 3),
                  north=bolt, south=bolt,
                  up=tex(16, 19, 12, 3, 1), down=tex(16, 28, 12, 3, 1))
        model.box([x, 6, 12], [x+2, 9, 15], tex(16, 22, 3, 5))
        model.box([x, 9, 13.5], [x+2, 15.5, 15], tex(16, 27, 7, 3, 1), up=iron)
        model.box([x, 8, 3], [x+2, 10.5, 5], tex(16, 22, 3, 5))
        model.box([x, 8, 10], [x+2, 10.5, 12], tex(16, 22, 3, 5))
        model.box([x-.25, 10.5, 2], [x+2.25, 12, 12], tex(16, 0, 11, 2),
                  up=tex(16, 8, 10, 3, 1), down=tex(16, 10, 10, 2, 1),
                  north=tex(8, 24, 3, 2), south=ends)
    model.box([3.25, 4, 7], [12.75, 5.5, 9], tex(16, 27, 10, 3))
    model.save()


if __name__ == "__main__":
    make()
