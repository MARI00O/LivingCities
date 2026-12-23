#!/usr/bin/env python3
"""Deterministic generator for LivingCities pixel-art textures (mostly 16x16 vanilla style; a few 32/64 px).

Usage (from the project root):  python3 tools/texgen/generate_textures.py
Requires Pillow. Output is written to src/main/resources/assets/livingcities/textures/.
The R3 street set uses park_bench.py, street_set.py, city_bench.py and city_mailbox.py in tools/modelgen.
All art produced here is original; no external input is used.
"""
import random
from pathlib import Path
from PIL import Image

import road_surfaces
import property_board

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/livingcities/textures"


def hexrgba(h):
    h = h.lstrip("#")
    if len(h) == 6:
        h += "ff"
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4, 6))


def from_rows(rows, palette):
    """Builds a 16x16 image from 16 strings of 16 palette characters."""
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), "texture must be 16x16"
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            img.putpixel((x, y), hexrgba(palette[ch]))
    return img


def save(img, rel):
    path = OUT / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)
    print("wrote", path.relative_to(ROOT))


# Shared metal palette for the terminal casing.
METAL = {
    "K": "#2a2e35",  # outline / deepest shadow
    "D": "#4a515c",  # dark metal
    "M": "#6b7480",  # mid metal
    "L": "#8d97a3",  # light metal
    "H": "#b9c2cc",  # highlight
    "R": "#3a3f47",  # rivet shadow
}

CARD = {
    ".": "#00000000",
    "K": "#14303f",  # outline
    "B": "#1f6f8b",  # card body
    "b": "#185a72",  # card shade
    "C": "#3fa7c4",  # card light
    "G": "#e3b23c",  # chip gold
    "g": "#a87d1f",  # chip shade
    "W": "#e9f4f7",  # print
    "S": "#0d1f29",  # magnetic stripe
}

card = from_rows([
    "................",
    "................",
    "................",
    ".KKKKKKKKKKKKKK.",
    "KCCCCCCCCCCCCCBK",
    "KCBBBBBBBBBBBBbK",
    "KCBGGgBBBBBBBBbK",
    "KCBGgGBBBBBWWBbK",
    "KCBgGGBBBBBWWBbK",
    "KSSSSSSSSSSSSSSK",
    "KCBBBBBBBBBBBBbK",
    "KCBWWBWWBWWBBBbK",
    "KBbbbbbbbbbbbbbK",
    ".KKKKKKKKKKKKKK.",
    "................",
    "................",
], CARD)

side = from_rows([
    "KKKKKKKKKKKKKKKK",
    "KHHHHHHHHHHHHHLK",
    "KHRLLLLLLLLLLRDK",
    "KHLMMMMMMMMMMLDK",
    "KHLMDDDDDDDDMLDK",
    "KHLMMMMMMMMMMLDK",
    "KHLMDDDDDDDDMLDK",
    "KHLMMMMMMMMMMLDK",
    "KHLMDDDDDDDDMLDK",
    "KHLMMMMMMMMMMLDK",
    "KHLMDDDDDDDDMLDK",
    "KHLMMMMMMMMMMLDK",
    "KHLMMMMMMMMMMLDK",
    "KHRLLLLLLLLLLRDK",
    "KLDDDDDDDDDDDDDK",
    "KKKKKKKKKKKKKKKK",
], METAL)

top = from_rows([
    "KKKKKKKKKKKKKKKK",
    "KHHHHHHHHHHHHHLK",
    "KHMMMMMMMMMMMMDK",
    "KHMLLLLLLLLLLMDK",
    "KHMLMMMMMMMMLMDK",
    "KHMLMDDDDDDMLMDK",
    "KHMLMDKKKKDMLMDK",
    "KHMLMDKRRKDMLMDK",
    "KHMLMDKRRKDMLMDK",
    "KHMLMDKKKKDMLMDK",
    "KHMLMDDDDDDMLMDK",
    "KHMLMMMMMMMMLMDK",
    "KHMLLLLLLLLLLMDK",
    "KHMMMMMMMMMMMMDK",
    "KLDDDDDDDDDDDDDK",
    "KKKKKKKKKKKKKKKK",
], METAL)

FRONT = dict(METAL)
FRONT.update({
    "s": "#0e2a1d",  # screen background
    "g": "#2fd27a",  # screen text
    "G": "#7dffb5",  # screen glow
    "e": "#173d2a",  # screen scanline
    "k": "#c9d1da",  # key face
    "q": "#5c6470",  # key shade
    "r": "#d9483b",  # red key
    "n": "#3fbf5f",  # green key
})

front = from_rows([
    "KKKKKKKKKKKKKKKK",
    "KHHHHHHHHHHHHHLK",
    "KHKKKKKKKKKKKKDK",
    "KHKssssssssssKDK",
    "KHKsGggsgggssKDK",
    "KHKeeeeeeeeeeKDK",
    "KHKsgggGgsgssKDK",
    "KHKssssssssssKDK",
    "KHKKKKKKKKKKKKDK",
    "KHMMMMMMMMMMMMDK",
    "KHMkqkqkqMrqMMDK",
    "KHMkqkqkqMMMMMDK",
    "KHMkqkqkqMnqMMDK",
    "KHMMMMMMMMMMMMDK",
    "KLDDDDDDDDDDDDDK",
    "KKKKKKKKKKKKKKKK",
], FRONT)


# ---------------------------------------------------------------- Stage 2: money, card, ATM, shop counter

# 3x5 pixel digits used on coins and banknotes.
DIGITS = {
    "0": ["###", "#.#", "#.#", "#.#", "###"],
    "1": [".#.", "##.", ".#.", ".#.", "###"],
    "2": ["##.", "..#", ".#.", "#..", "###"],
    "5": ["###", "#..", "##.", "..#", "##."],
}


def draw_number(img, text, cx, top, color):
    """Draws a number centred on column cx (digits are 3 px wide with 1 px gaps)."""
    width = len(text) * 4 - 1
    x = cx - width // 2
    for ch in text:
        for dy, row in enumerate(DIGITS[ch]):
            for dx, cell in enumerate(row):
                if cell == "#":
                    img.putpixel((x + dx, top + dy), hexrgba(color))
        x += 4


def make_coin(label, rim, body, light, shade, ink):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    cx, cy = 7.5, 8.0
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= 6.6:
                if d > 5.6:
                    color = rim
                elif x + y < 13:
                    color = light
                elif x + y > 18:
                    color = shade
                else:
                    color = body
                img.putpixel((x, y), hexrgba(color))
    draw_number(img, label, 8, 6, ink)
    return img


def make_banknote(label, edge, body, light, ink, accent):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(4, 12):
        for x in range(0, 16):
            border = y in (4, 11) or x in (0, 15)
            color = edge if border else (light if y == 5 else body)
            img.putpixel((x, y), hexrgba(color))
    if len(label) < 3:
        # Portrait medallion on the left, value on the right.
        for (x, y) in [(3, 6), (4, 6), (2, 7), (5, 7), (2, 8), (5, 8), (3, 9), (4, 9)]:
            img.putpixel((x, y), hexrgba(accent))
        img.putpixel((3, 7), hexrgba(ink))
        img.putpixel((4, 7), hexrgba(ink))
        img.putpixel((3, 8), hexrgba(ink))
        img.putpixel((4, 8), hexrgba(ink))
        draw_number(img, label, 11, 6, ink)
    else:
        draw_number(img, label, 8, 6, ink)
    return img


COINS = {
    "coin_1": ("1", "#6e3b1f", "#b8693a", "#e09a62", "#8a4a26", "#4a2410"),
    "coin_5": ("5", "#5f6467", "#a5abae", "#d3d8da", "#7d8386", "#3b3f41"),
    "coin_10": ("10", "#646a70", "#b9c0c6", "#e4e9ed", "#8b9298", "#3d4247"),
    "coin_25": ("25", "#7a5d16", "#cfa83a", "#f1d57a", "#9e7d22", "#4d3a0a"),
}

BANKNOTES = {
    "banknote_1": ("1", "#3e5e3a", "#9cc79a", "#c4e2c1", "#24401f", "#5f8a5b"),
    "banknote_5": ("5", "#2f5c5a", "#8cc4bf", "#bfe3df", "#173d3b", "#4f8f8a"),
    "banknote_10": ("10", "#7a4d1c", "#e0b07a", "#f2d3ad", "#4d2c0b", "#b07a3c"),
    "banknote_20": ("20", "#2c5a2a", "#7fbf6a", "#b3dea3", "#163a14", "#4e8f3f"),
    "banknote_50": ("50", "#6a2f5a", "#d29ac4", "#ebc6e1", "#40153a", "#a3609a"),
    "banknote_100": ("100", "#22486a", "#86b6d9", "#bcd8ee", "#0f2a44", "#4f86b3"),
}


# ATM kiosk (two blocks tall): red housing, grey machine, lit black "ATM" sign and a blue screen.
# Front textures are drawn as the front view of each half; the block model maps every element onto its region.
ATM = {
    "R": "#c62828",  # housing red
    "r": "#8f1d22",  # housing shade
    "P": "#e85a4f",  # housing light / sign stripe
    "D": "#2b3036",  # plinth, gaps
    "d": "#1b1e22",  # speaker holes
    "G": "#8f98a2",  # machine grey
    "g": "#6b737d",  # machine shade
    "L": "#b4bcc5",  # dispenser fascia
    "H": "#d3d9df",  # bezel highlight
    "x": "#0b0d10",  # slots
    "N": "#33c46a",  # green light / OK key
    "Q": "#d23b3b",  # cancel key
    "Y": "#f2c94c",  # yellow key / screen button
    "W": "#eef2f5",  # white print
    "w": "#9fb3c8",  # label print
    "n": "#15171b",  # sign black
    "B": "#2a6fc0",  # screen
    "b": "#1d4f8f",  # screen dark
    "c": "#9ad6ff",  # screen text
}

atm_front_lower = from_rows([
    "RrHHHHHHHHHHHHrR",
    "RrHHHHHHHxxxNHrR",
    "RrHggggggggggHrR",
    "RrLLLLLLLLLLLLrR",
    "RrLLLLLLLLLNLLrR",
    "RrLLxxxxxxxxLLrR",
    "RrGGGGGGGGGGGGrR",
    "RrggggggggggggrR",
    "RrgGGGGGGGGGGgrR",
    "RrgGWWWWWGGGGgrR",
    "RrgGwwwwwGGGGgrR",
    "RrgGGGGGGGGDGgrR",
    "RrgGGGGGGGGGGgrR",
    "RrgGGGGGGGGGGgrR",
    "RrggggggggggggrR",
    "DDDDDDDDDDDDDDDD",
], ATM)

atm_front_upper = from_rows([
    "nnnnnnnnnnnnnnnn",
    "nnWnnWWWnWWnWWnn",
    "nWWWnnWnnWnWnWnn",
    "nWnWnnWnnWnnnWnn",
    "PPPPPPPPPPPPPPPP",
    "RrHHHHHHHHHHHHrR",
    "RrHGGGGGGGGGGHrR",
    "RrHGbbbbbbbbGHrR",
    "RrHGBcccBBBBGHrR",
    "RrHGBBBBBBBBGHrR",
    "RrHGBccBcccBGHrR",
    "RrHGBBBBBBBBGHrR",
    "RrHGbYYbbNNbGHrR",
    "RrHGGGGGGGGGGHrR",
    "RrHHdHdHdHHHHHrR",
    "RrHHHHHHHHHHHHrR",
], ATM)

ATM_SIDE_PLAIN = "rRRRRRRRRRRRRRRr"
atm_side_lower = from_rows([
    ATM_SIDE_PLAIN, ATM_SIDE_PLAIN, ATM_SIDE_PLAIN, ATM_SIDE_PLAIN,
    "rRRRRRWWWWRRRRRr",
    "rRRRRWWRRWWRRRRr",
    "rRRRRWRRRRWRRRRr",
    "rRRRRWRRRRWRRRRr",
    "rRRRRWWRRWWRRRRr",
    "rRRRRRWWWWRRRRRr",
    ATM_SIDE_PLAIN, ATM_SIDE_PLAIN, ATM_SIDE_PLAIN, ATM_SIDE_PLAIN, ATM_SIDE_PLAIN,
    "DDDDDDDDDDDDDDDD",
], ATM)

atm_side_upper = from_rows([
    "nnnnnnnnnnnnnnnn",
    "nnnnnnnnnnnnnnnn",
    "nnnnnWWWWWWnnnnn",
    "nnnnnnnnnnnnnnnn",
    "PPPPPPPPPPPPPPPP",
] + [ATM_SIDE_PLAIN] * 11, ATM)

atm_top = from_rows(["gggggggggggggggg"] + ["gnnnnnnnnnnnnnng"] * 14 + ["gggggggggggggggg"], ATM)

atm_metal = from_rows([
    "GGGGGGGGGGGGGGGG",
    "GGGgGGGGGGGGGgGG",
    "GGGGGGGGGGGGGGGG",
    "GGGGGGgGGGGGGGGG",
    "GGGGGGGGGGGgGGGG",
    "GgGGGGGGGGGGGGGG",
    "GGGGGGGGGgGGGGGG",
    "GGGGGGGGGGGGGGgG",
    "GGGGgGGGGGGGGGGG",
    "GGGGGGGGGGGGGGGG",
    "GGGGGGGGgGGGGGGG",
    "GGgGGGGGGGGGGGGG",
    "GGGGGGGGGGGGgGGG",
    "GGGGGgGGGGGGGGGG",
    "GGGGGGGGGGGGGGGG",
    "GGGGGGGGGGgGGGGG",
], ATM)

atm_keypad = from_rows([
    "gggggggggggggggg",
    "gggDDDDDDDDDDggg",
    "gggDHDHDHDNDDggg",
    "gggDHDHDHDYDDggg",
    "gggDHDHDHDQDDggg",
    "gggDDDDDDDDDDggg",
] + ["gggggggggggggggg"] * 10, ATM)

from checkout import checkout
counter_front, counter_side, counter_top = (checkout(k) for k in ('front','side','top'))

# Stage 14.1: Park Bench texture and UVs are generated together in tools/modelgen/park_bench.py.

# Stage 3: Citizen Marker (creative tool): a map pin with a little house.
MARKER = {
    ".": "#00000000", "K": "#3a1414", "R": "#d23c3c", "r": "#a52a2a", "L": "#f07070",
    "W": "#f6f1e6", "B": "#6b4a2b", "S": "#c9c9c9", "s": "#8c8c8c",
}
citizen_marker = from_rows([
    "................",
    ".....KKKKKK.....",
    "....KRRRRRRK....",
    "...KRLRRWRRrK...",
    "...KRLRWWWRrK...",
    "...KRRWWWWWrK...",
    "...KRRWBWWRrK...",
    "...KRRWBWWRrK...",
    "....KRRRRRrK....",
    ".....KRRRrK.....",
    "......KRrK......",
    ".......Kk.......".replace("k", "K"),
    ".......SS.......",
    ".......Ss.......",
    "......sSSs......",
    ".......ss.......",
], MARKER)

# Stage 4: Quest Parcel: a brown paper parcel tied with string, with a red wax seal.
PARCEL = {
    ".": "#00000000", "K": "#3b2614", "B": "#b98a52", "b": "#9a6f3f", "L": "#d4a96e",
    "S": "#efe6cf", "s": "#c9bd9e", "R": "#c0392b", "r": "#8e2a20",
}
quest_parcel = from_rows([
    "................",
    "................",
    "......S..S......",
    ".......SS.......",
    "..KKKKKSSKKKKK..",
    "..KLLLLSsLLLLK..",
    "..KLBBBSsBBBbK..",
    "..KLBBBSsBBBbK..",
    "..KSSSSRRSSSsK..",
    "..KssssrRsssSK..",
    "..KLBBBSsBBBbK..",
    "..KLBBBSsBBBbK..",
    "..KBBBBSsBBBbK..",
    "..KbbbbSsbbbbK..",
    "..KKKKKKKKKKKK..",
    "................",
], PARCEL)

# ---------------------------------------------------------------------------------------------------------------------
# Pavement and markings use the same generator as the standalone street pass.
STAGE5 = road_surfaces.textures()


# Stage 6: Job Board (a cork board with pinned job notices on a wooden frame) and three kinds of litter.
BOARD = {
    "F": "#6b4a2b", "f": "#4e341d", "H": "#8a6239", "C": "#b98a5a", "c": "#a77a4c",
    "P": "#f2ecd9", "p": "#d8cfb5", "R": "#c0392b", "B": "#2f6db3", "G": "#3f9a4a", "Y": "#e2b42c",
    "I": "#3a3a3a",
}
job_board_front = from_rows([
    "FFFFFFFFFFFFFFFF",
    "FHHHHHHHHHHHHHHf",
    "FHCcCCcCCCcCCcHf",
    "FHCRPPPcCYPPPCHf",
    "FHcPIIPCcPIIPcHf",
    "FHCPPPPCCPPPPCHf",
    "FHCPIIPcCPIIPCHf",
    "FHcppppCCppppcHf",
    "FHCCcCCBPPPGCCHf",
    "FHCcCPPPPCPPPcHf",
    "FHcCCPIIPcPIIPHf",
    "FHCCcPPPPCPPPCHf",
    "FHCcCPIIPcppppHf",
    "FHCCcppppCcCCcHf",
    "FHHHHHHHHHHHHHHf",
    "Ffffffffffffffff",
], BOARD)
job_board_side = from_rows([
    "FFFFFFFFFFFFFFFF",
    "FHHHHHHHHHHHHHHf",
    "FHffffffffffffHf",
    "FHfHHHHHHHHHHfHf",
    "FHfHffffffffHfHf",
    "FHfHfHHHHHHfHfHf",
    "FHfHfHffffHfHfHf",
    "FHfHfHfHHfHfHfHf",
    "FHfHfHfHHfHfHfHf",
    "FHfHfHffffHfHfHf",
    "FHfHfHHHHHHfHfHf",
    "FHfHffffffffHfHf",
    "FHfHHHHHHHHHHfHf",
    "FHffffffffffffHf",
    "FHHHHHHHHHHHHHHf",
    "Ffffffffffffffff",
], BOARD)
job_board_top = from_rows([
    "FFFFFFFFFFFFFFFF",
    "FHHHHHHHHHHHHHHf",
    "FHHHHHHHHHHHHHHf",
    "FHffffffffffffHf",
    "FHHHHHHHHHHHHHHf",
    "FHHHHHHHHHHHHHHf",
    "FHffffffffffffHf",
    "FHHHHHHHHHHHHHHf",
    "FHHHHHHHHHHHHHHf",
    "FHffffffffffffHf",
    "FHHHHHHHHHHHHHHf",
    "FHHHHHHHHHHHHHHf",
    "FHffffffffffffHf",
    "FHHHHHHHHHHHHHHf",
    "FHHHHHHHHHHHHHHf",
    "Ffffffffffffffff",
], BOARD)

LITTER = {
    ".": "#00000000", "W": "#efeee6", "w": "#c9c8bd", "K": "#8e8d84", "R": "#c0392b", "r": "#8e2a20",
    "S": "#b8bec4", "s": "#7f868c", "B": "#9a6f3f", "b": "#6e4e2b", "G": "#4f9a5a", "Y": "#e2b42c",
}
# Crumpled paper and a paper cup.
litter_0 = from_rows([
    "................",
    "................",
    "...WWw..........",
    "..WWwWW.........",
    "..wWWWwK........",
    "...KwWK.........",
    "................",
    "..........RRR...",
    ".........RWWWR..",
    ".........RWWWR..",
    ".........rRRRr..",
    "................",
    "....WWw.........",
    "...WwWWK........",
    "....KKK.........",
    "................",
], LITTER)
# Crushed soda cans.
litter_1 = from_rows([
    "................",
    "..SSSS..........",
    ".SRRRRS.........",
    ".sRYRRs.........",
    "..ssss..........",
    "................",
    "...........GGs..",
    "..........GSSGs.",
    "..........sGGGs.",
    "...........sss..",
    "................",
    "....SS..........",
    "...SRRS.........",
    "...sRRs.........",
    "....ss..........",
    "................",
], LITTER)
# A cardboard box flap and wrappers.
litter_2 = from_rows([
    "................",
    "................",
    "...BBBBB........",
    "...BbbbB........",
    "...BBBBBb.......",
    "....bbbb........",
    "................",
    "..........YYR...",
    ".........YRYY...",
    "..........RYw...",
    "................",
    "..WwW...........",
    "..wRw.......BB..",
    "..WwW......BbbB.",
    "............bb..",
    "................",
], LITTER)

STAGE6 = {
    "job_board_front": job_board_front, "job_board_side": job_board_side, "job_board_top": job_board_top,
    "litter_0": litter_0, "litter_1": litter_1, "litter_2": litter_2,
}


# Stage 10: engagement ring (gold band with a diamond).
RING = {".": "#00000000", "Y": "#e8bd36", "y": "#b68a1c", "O": "#6b4d12", "w": "#fbe7a1",
        "D": "#bff4ff", "d": "#5fd3e8", "b": "#2a8fa8", "W": "#ffffff"}
engagement_ring = from_rows([
    "................",
    "......ObbO......",
    ".....OdWDdO.....",
    ".....bDWDdb.....",
    "......OddO......",
    ".......OO.......",
    ".....OwYYyO.....",
    "....OwY..YyO....",
    "...OwY....YyO...",
    "...OY......yO...",
    "...OY......yO...",
    "...OY......yO...",
    "...OyY....YyO...",
    "....OyY..YyO....",
    ".....OyyyyO.....",
    "......OOOO......",
], RING)


# ---------------------------------------------------------------------------------------------------------------------
FIXES_AFTER_STAGE7 = property_board.textures()


if __name__ == "__main__":
    save(card, "item/diagnostic_card.png")
    save(side, "block/diagnostic_terminal_side.png")
    save(top, "block/diagnostic_terminal_top.png")
    save(front, "block/diagnostic_terminal_front.png")
    for name, (label, rim, body, light, dark, ink) in COINS.items():
        save(make_coin(label, rim, body, light, dark, ink), f"item/{name}.png")
    for name, (label, edge, body, light, ink, accent) in BANKNOTES.items():
        save(make_banknote(label, edge, body, light, ink, accent), f"item/{name}.png")
    save(atm_front_lower, "block/atm_front_lower.png")
    save(atm_front_upper, "block/atm_front_upper.png")
    save(atm_side_lower, "block/atm_side_lower.png")
    save(atm_side_upper, "block/atm_side_upper.png")
    save(atm_top, "block/atm_top.png")
    save(atm_metal, "block/atm_metal.png")
    save(atm_keypad, "block/atm_keypad.png")
    save(counter_front, "block/shop_counter_front.png")
    save(counter_side, "block/shop_counter_side.png")
    save(counter_top, "block/shop_counter_top.png")
    save(citizen_marker, "item/citizen_marker.png")
    save(quest_parcel, "item/quest_parcel.png")
    for name, img in STAGE5.items():
        save(img, f"block/{name}.png")
    for name, img in STAGE6.items():
        save(img, f"block/{name}.png")
    for name, img in FIXES_AFTER_STAGE7.items():
        save(img, f"block/{name}.png")
    save(engagement_ring, "item/engagement_ring.png")
