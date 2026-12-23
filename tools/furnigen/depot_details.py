"""Station 03 / Riverside. Draw purpose-made facets over the shared material library."""
from math import hypot, atan2, tau
from PIL import Image, ImageDraw
from riverside import fill, rim, text, line, C
import riverside_materials as mats


def surface(width, height, colour):
    im = Image.new("RGB", (width, height), C(colour))
    return im, ImageDraw.Draw(im)


def bolt(d, x, y):
    fill(d, x, y, x + 1, y + 1, '617374')
    fill(d, x, y, x, y, 'f2edd3')


def register(g, art):
    mats.register(g)
    for k, stem in mats.NAMES.items():
        g.DEFAULT_TEX['fd_m_' + k] = g.NS + stem

    # Three separate drawers sampled at native 4 px per model unit. Last row holds a sill and badge.
    im, d = surface(64, 64, '84948e')
    for n, chip in enumerate(('c84f36', 'e2a445', '3b887e')):
        y = n * 16
        fill(d, 0, y, 55, y + 13, 'cbd0bd')
        fill(d, 1, y + 2, 54, y + 4, 'd5d9c6')
        fill(d, 1, y + 11, 54, y + 12, 'a8b7ac')
        rim(d, 0, y, 55, y + 13, 'f5ecd0', '798e8a')
        # Index sleeve, matching coloured clip, slotted lock and shadow underneath the pull.
        fill(d, 3, y + 3, 14, y + 10, '82928b')
        fill(d, 4, y + 4, 13, y + 9, 'f1e2bd')
        fill(d, 4, y + 4, 6, y + 9, chip)
        text(d, 9, y + 4, str(1 + n), C('534d43'))
        fill(d, 17, y + 4, 38, y + 9, '899d94')
        fill(d, 18, y + 4, 37, y + 8, '4b6263')
        fill(d, 19, y + 9, 36, y + 9, 'e2e4cd')
        if not n:
            fill(d, 48, y + 4, 51, y + 8, '75817b')
            fill(d, 48, y + 4, 51, y + 6, 'ddb965')
            fill(d, 49, y + 5, 49, y + 7, '524137')
        else:
            for x in range(47, 53, 2):
                fill(d, x, y + 5, x, y + 7, '889b95')
        for x in (4 + 8 * n, 8 + n, 41 - n * 3):
            fill(d, x, y + 12, x + 1, y + 12, 'cdd0bc')
    fill(d, 0, 48, 59, 53, 'ae402f')
    fill(d, 0, 48, 59, 48, 'e6754a')
    fill(d, 0, 53, 59, 53, '7c3530')
    fill(d, 1, 50, 36, 50, 'f7bd78')
    fill(d, 40, 50, 55, 50, 'f7bd78')
    fill(d, 0, 55, 26, 63, '914231')
    rim(d, 0, 55, 26, 63, 'ed995d', '5d3830')
    text(d, 4, 57, 'LC', C('f5d894'))
    text(d, 16, 57, '03', C('fff3c9'))
    art('drawers', im)
    im, d = surface(32, 32, '9eaea3')
    fill(d, 1, 2, 30, 30, 'bfc9b9')
    rim(d, 0, 0, 31, 31, 'dfe2ca', '70817d')
    rim(d, 3, 4, 28, 27, '96a89f', 'd4d7bf')
    fill(d, 4, 5, 27, 26, 'b0bdb0')
    for x in (1, 29):
        for y in (1, 29):
            bolt(d, x, y)
    for y in (8, 11, 14):
        fill(d, 7, y, 24, y, '697e7b')
        fill(d, 7, y + 1, 24, y + 1, 'd6d9bf')
        fill(d, 14, y, 16, y + 1, 'b0bdb0')
    fill(d, 6, 20, 12, 24, '9aaca0')
    fill(d, 7, 20, 12, 23, 'e6d6aa')
    fill(d, 7, 20, 12, 20, 'bd4e37')
    fill(d, 8, 22, 10, 22, '837c67')
    art('service', im)

    # Offset the phase by one full turn to join the layers of a single continuous hose.
    im, d = surface(64, 64, '813d32')
    canvas = mats.palette('canvas')
    for y in range(64):
        for x in range(64):
            a, b = x - 31.5, y - 31.5
            r = hypot(a, b)
            phase = int((r - 6 * atan2(b, a) / tau) % 6)
            if r < 29.5:
                k = (0, 2, 4, 5, 4, 3)[phase]
                if phase == 4 and (x + y) % 4 == 0:
                    k = 3
                d.point((x, y), canvas[k])
            elif r < 31:
                d.point((x, y), C('eda057' if y < 32 else 'cc5b3b'))
    art('hose', im)
    im, d = surface(32, 32, 'd8d7bd')
    rim(d, 0, 0, 31, 31, 'fcf2ce', '805244')
    rim(d, 1, 1, 30, 30, 'b5aa91', 'eee6c5')
    for x in (2, 28):
        for y in (2, 28):
            bolt(d, x, y)
    fill(d, 2, 5, 7, 26, '9c9585')
    fill(d, 8, 3, 12, 3, 'b54232')
    fill(d, 20, 27, 27, 28, 'c1b399')
    fill(d, 25, 2, 27, 3, 'ba4c3b')
    art('plate_reel', im)
    # Bottle profile. A graduated wrap, reflective tape and inspection tab.
    im, d = surface(16, 32, 'e6a233')
    for x, u, colour in [(0, 0, '965329'), (1, 2, 'c6752b'), (3, 4, 'edac41'), (5, 6, 'ffce5f'),
                         (7, 8, 'f8ba44'), (12, 14, 'ce7e29'), (15, 15, 'a45722')]:
        fill(d, x, 0, u, 31, colour)
    for y, h, k in [(0, 1, 'ffda72'), (2, 2, '8e552b'), (3, 4, 'f5ecc4'),
                     (5, 5, 'c58b3b'), (29, 29, 'cb7123'), (30, 31, 'ad5e24')]:
        fill(d, 0, y, 15, h, k)
    fill(d, 4, 7, 11, 13, 'f4ebc4')
    fill(d, 4, 7, 5, 13, 'b4412a')
    for y, width in ((8, 3), (10, 4), (11, 2)):
        fill(d, 7, y, 6 + width, y, '79583b')
    fill(d, 3, 22, 4, 23, 'ffe184')
    art('bottle', im)
    im, d = surface(32, 32, '303c42')
    rim(d, 0, 0, 31, 31, '647273', '1d2831')
    for x in (3, 21):
        fill(d, x, 1, x + 7, 30, '192830')
        fill(d, x + 1, 3, x + 6, 28, '48595d')
        for y in (5, 10, 15, 20, 25):
            fill(d, x + 1, y, x + 6, y, '22313b')
            fill(d, x + 2, y + 1, x + 5, y + 1, '5b6b68')
        fill(d, x + 2, 4, x + 3, 8, 'e3a343')
    for y in (6, 21):
        rim(d, 12, y, 19, y + 4, '97a8a4', '162431')
    art('harness', im)


def patch(m, face, x, y, width, height, sheet=64):
    m.parts[-1].uv[face] = [v * 16 / sheet for v in (x, y, x + width, y + height)]


def desk(m):
    b = m.b
    b(1, 0, 2, 15, 1, 14.5, 'm_rubber', 'vent')
    b(.5, 1, 2.125, 15.5, 13, 15, 'm_resin', side='service', back='service')
    for x in (.5, 15):
        b(x, 1, 1.5, x + .5, 13, 2.125, 'enamel')
    for i, y in enumerate((9.25, 5.25, 1.25)):
        b(1, y, 1.5, 15, y + 3.5, 2.125, 'enamel', 'drawers')
        patch(m, 'north', 0, 16*i, 56, 14)
        # Recessed nickel bail pulls held by a pair of steel blocks.
        for x in (5.5, 10):
            b(x, y + 1.25, 1.25, x + .5, y + 2.5, 1.5, 'pewter')
        b(5.5, y + 1.625, 1, 10.5, y + 2.25, 1.25, 'm_steel')
        patch(m, 'north', 5, 0, 20, 5, 32)
    b(.5, 13, 1.5, 15.5, 14.5, 15, 'red', 'drawers')
    patch(m, 'north', 0, 48, 60, 6)
    b(9.875, 13, 1.375, 14.375, 14.5, 1.5, 'wine', 'drawers')
    patch(m, 'north', 0, 55, 27, 9)
    b(0, 14.5, 1, 16, 15, 15.5, 'm_steel')
    b(0, 15, 1, 16, 16, 15.5, 'm_ash')
    return m


def reel(m, on):
    b = m.b
    b(1, 1, 15, 15, 15, 16, 'wine')
    b(1.125, 1.125, 14.5, 14.875, 14.875, 15, 'red')
    b(1.375, 1.375, 14, 14.625, 14.625, 14.5, 'enamel', 'plate_reel')
    # One continuous spiral mapped across a stepped drum without an alpha mask.
    pitch = 10 / 32
    for v, stop, inset in [(0, 2, 10), (2, 5, 6), (5, 9, 3), (9, 12, 1), (12, 20, 0),
                           (20, 23, 1), (23, 27, 3), (27, 30, 6), (30, 32, 10)]:
        b(1.5 + inset*pitch, 13 - stop*pitch, 11, 11.5 - inset*pitch, 13 - v*pitch, 14,
          'm_canvas', 'hose')
        patch(m, 'north', inset, v, 32 - inset*2, stop - v, 32)
    # Twin braces, lacquered spindle and a keyed brass hub.
    for y in (4.25, 10.875):
        b(3.375, y, 10.75, 9.625, y + .875, 11, 'red')
        for x in (3.625, 8.875):
            b(x, y + .1875, 10.625, x + .5, y + .6875, 10.75, 'chrome')
    b(4.875, 6.375, 10.625, 8.125, 9.625, 11, 'wine')
    b(5.125, 6.625, 10.375, 7.875, 9.375, 10.625, 'brass')
    b(5.375, 6.875, 10.25, 7.625, 9.125, 10.375, 'red', 'flame')
    b(2.375, 1.875, 12.5, 10.875, 2.5, 14, 'brass')
    b(5.875, 2.5, 12.75, 7.125, 3, 14, 'm_steel')
    for x in (2, 9.875):
        b(x, 1.625, 12, x + 1.5, 1.875, 14, 'pewter')
    # The nozzle points up. The indicator window turns blue during recovery.
    b(11.625, 2, 12.375, 14.125, 13, 14, 'm_resin')
    b(11.875, 2.25, 10.875, 13.875, 4, 12.375, 'm_steel')
    b(11.875, 4, 10.875, 13.875, 9.75, 12.375, 'm_rubber')
    patch(m, 'north', 0, 0, 8, 24, 32)
    for y in (3.125, 8.375):
        b(11.625, y, 10.5, 14.125, y + .625, 10.875, 'm_steel')
    b(11.625, 9.75, 10.625, 14.125, 10.5, 12.375, 'brass')
    b(11.875, 10.5, 10.875, 13.875, 12, 12.375, 'red')
    b(12.125, 12, 11, 13.625, 12.875, 12.375, 'carbon')
    b(12, 12.875, 10.875, 13.75, 13.375, 12.375, 'm_steel')
    b(11.625, 5.25, 10.25, 12.25, 7.875, 10.875, 'red')
    b(11.625, 7.25, 9.875, 12.25, 7.875, 10.25, 'vermilion')
    b(12.125, 2.375, 10.5, 13.625, 3, 10.875, 'ice' if on else 'mint')
    b(12, 13.375, 12, 13.75, 13.875, 14, 'ice' if on else 'brass')
    return m


def pack(m, on):
    b = m.b
    b(3, 0, 5, 13, .75, 12.5, 'm_rubber')
    b(3.5, .75, 10.875, 12.5, 12, 12.25, 'm_resin', back='harness')
    b(6, 12, 11, 10, 12.5, 12, 'carbon')
    for x in (4, 8.375):
        b(x, .75, 6, x + 3.625, 1.5, 10.875, 'carbon')
        b(x, 1.5, 6.5, x + 3.625, 11.75, 10.875, 'tank', side='bottle')
        b(x + .375, 1.5, 6, x + 3.25, 11.75, 6.5, 'amber', 'bottle')
        b(x + .375, 11.75, 6.5, x + 3.25, 12.375, 10.375, 'amber')
        b(x + .875, 12.375, 7.5, x + 2.75, 13.25, 9.375, 'm_steel')
        b(x + 1, 13.25, 7.625, x + 2.625, 14, 9.25, 'red' if on else 'aqua')
        b(x + 1.5, 13.375, 7.5, x + 2.125, 13.875, 7.625, 'white')
    for y in (1.75, 7.75):
        b(3.375, y, 5.375, 12.625, y + 1, 6, 'm_resin')
        for x in (3.375, 12.125):
            b(x, y, 6, x + .5, y + 1, 10.875, 'carbon')
        for x in (3.75, 11.5):
            b(x, y + .125, 5.125, x + .75, y + .875, 5.375, 'brass')
    # Sealed, stepped mask. The narrower lower edge nests against a circular pressure dial.
    b(4.625, 3.125, 4.875, 10.625, 7.5, 5.375, 'm_resin')
    b(5, 4, 4.375, 10.25, 7.5, 4.875, 'carbon')
    b(5.375, 4.375, 4.25, 9.875, 7.125, 4.375, 'm_resin', 'm_glass')
    b(5, 7.5, 4.625, 10.25, 7.75, 5.375, 'pewter')
    for x in (4.625, 9.375):
        b(x, 3, 4.125, x + 1.25, 4, 4.875, 'm_rubber')
        b(x, 3, 4.875, x + 1.25, 3.125, 5.375, 'rubber')
    b(6, 2, 4.5, 9.25, 3.125, 5.375, 'rubber')
    b(6.375, 2, 3.75, 8.875, 4, 4.5, 'm_steel')
    b(6.375, 3.125, 4.5, 8.875, 4, 4.875, 'carbon')
    b(6.625, 2, 3.5, 8.625, 4, 3.75, 'pewter', 'gauge' + str(int(on)))
    b(10.75, 3.25, 4.5, 11.375, 11.875, 5.375, 'm_rubber')
    patch(m, 'north', 1, 0, 4, 32, 32)
    b(10.625, 3.25, 4.5, 10.75, 4, 5.375, 'brass')
    b(11.375, 11.125, 4.5, 12, 11.875, 6, 'brass')
    return m
