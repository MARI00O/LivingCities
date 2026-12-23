#!/usr/bin/env python3
"""Generates the LivingCities furniture assets (Stage 8): 16x16 textures and Blockbench-compatible block models.

Usage (from the project root):  python3 tools/furnigen/generate_furniture.py
Requires Pillow. Output:
  src/main/resources/assets/livingcities/textures/block/furniture/*.png
  src/main/resources/assets/livingcities/models/block/furniture/*.json

Every model is a plain Java-edition block model (elements, per-face textures and UVs), so it opens in Blockbench
("File -> Open Model"). Models face north (the front of a piece is its north side); block states turn them.
Models use texture variables such as #wood or #fabric; the data generators (LCBlockStateProvider.furniture) write one
child model per colour or wood variant that only swaps that variable.

Model names per block-state shape (must match dev.livingcities.furniture.FurnitureBlock.modelSuffix):
  plain types: <type>; switchable: <type> and <type>_on; curtains: <type> and <type>_open;
  sofas: <type>_single/_left/_right/_middle; two blocks high: <type>_lower/_upper (+ <type>_item);
  two blocks wide: <type>_foot/_head (+ <type>_item); beds: bed_foot/bed_head (+ bed_item).
"""
import json
from pathlib import Path

import furniture_textures as tx
import market_textures

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/livingcities"
TEX_DIR = ASSETS / "textures/block/furniture"
MODEL_DIR = ASSETS / "models/block/furniture"
NS = "livingcities:block/furniture/"


# ------------------------------------------------------------------------------------------------ textures

def write_textures():
    TEX_DIR.mkdir(parents=True, exist_ok=True)
    out = market_textures.textures()
    for name in tx.WOODS:
        out["wood_" + name] = tx.wood(name)
        out["cabinet_" + name] = tx.cabinet_wood(name)
        out["parquet_" + name] = tx.parquet(name)
    for name in tx.FABRICS:
        out["fabric_" + name] = tx.fabric(name)
    for name in tx.FINISHES:
        out["finish_" + name] = tx.finish(name)
    for name in tx.PLANTS:
        out["plant_" + name] = tx.plant(name)
    for name in tx.PAINTINGS:
        out["painting_" + name] = tx.painting(name)
    for name in tx.WALLPAPERS:
        out["wallpaper_" + name] = tx.wallpaper(name)
    for name in tx.TILES:
        out["floor_tile_" + name] = tx.floor_tile(name)
    for name in tx.LOUNGE_COLORS:
        out["upholstery_" + name] = tx.upholstery(name)
        out["padded_" + name] = tx.upholstery(name, padded=True)
    out["status_on"] = tx.new(tx.rgb("#50e6ac"))
    out["status_off"] = tx.new(tx.rgb("#b33530"))
    for name in tx.FABRICS:
        out["quilt_" + name] = tx.quilt(name)
    for name in ("beige", "red", "green", "charcoal"):
        for on in (False, True):
            out["shade_" + name + ("_on" if on else "")] = tx.shade(name, on)
    simple = {
        "city_desktop": tx.city_desktop,
        "laptop_dashboard": tx.laptop_dashboard,
        "office_standby": tx.office_standby,
        "trackpad": tx.trackpad,
        "office_keys": tx.office_keys,
        "office_vents": tx.office_vents,
        "desk_mat": tx.desk_mat,
        "office_report": tx.office_report,
        "office_controls": tx.office_controls,
        "index_cards": tx.index_cards,
        "seat_mesh": tx.seat_mesh,
        "case_active": lambda: tx.case_fans(True),
        "case_idle": lambda: tx.case_fans(False),
        "bath_enamel": tx.bath_enamel,
        "satin_steel": tx.satin_steel,
        "spa_mosaic": tx.spa_mosaic,
        "shower_tiles": tx.shower_tiles,
        "bath_water": tx.bath_water,
        "shower_glass": tx.shower_glass,
        "rain_plate": tx.rain_plate,
        "porcelain_drain": tx.porcelain_drain,
        "silver_mirror": tx.silver_mirror,
        "amber_flask": tx.amber_flask,
        "laundry_porthole": tx.laundry_porthole,
        "laundry_display": tx.laundry_display,
        "woven_cane": tx.woven_cane,
        "ceramic_glaze": tx.ceramic_glaze,
        "pillow_linen": tx.pillow_linen,
        "throw_pillow": tx.throw_pillow,
        "tv_standby": tx.tv_standby,
        "tv_rear": tx.tv_rear,
        "stereo_face": tx.stereo_face,
        "counter_edge": tx.counter_edge,
        "reeded_glass": tx.reeded_glass,
        "recipe_books": tx.recipe_books,
        "shelf_leaves": tx.shelf_leaves,
        "woven_bin": tx.woven_bin,
        "plate_edge": tx.plate_edge,

        "oven_fan": tx.oven_fan,
        "oven_controls": tx.oven_controls,
        "wash_controls": tx.wash_controls,
        "wash_badge": tx.wash_badge,
        "sink_panel": tx.sink_panel,
        "sink_floor": tx.sink_floor,
        "soap_bottle": tx.soap_bottle,

        "microwave_panel": tx.microwave_panel,
        "appliance_dial": tx.appliance_dial,
        "appliance_vent": tx.appliance_vent,
        "fridge_postcard": tx.fridge_postcard,
        "fridge_note": tx.fridge_note,
        "toast_crust": tx.toast_crust,
        "toaster_heat": tx.toaster_heat,

        "chrome": tx.chrome, "porcelain": tx.porcelain, "countertop": tx.countertop, "glass": tx.glass,
        "water": tx.water, "mirror": tx.mirror, "screen_off": tx.screen_off, "tv_screen_on": tx.tv_screen_on,
        "computer_screen_on": tx.computer_screen_on, "keyboard": tx.keyboard, "books": tx.books, "goods": tx.goods,
        "frozen": tx.frozen, "bedding": tx.bedding, "lamp_glow": tx.lamp_glow, "lamp_off": tx.lamp_off, "pot": tx.pot,
        "soil": tx.soil, "frame": tx.frame, "clock_face": tx.clock_face, "whiteboard": tx.whiteboard,
        "printer_front": tx.printer_front, "register_front": tx.register_front, "clothes": tx.clothes,
        "stove_top": tx.stove_top, "oven_door": tx.oven_door, "microwave_front": tx.microwave_front,
        "washer_front": tx.washer_front, "water_jug": tx.water_jug, "catalog_screen": tx.catalog_screen,
        "rug_border": tx.rug_border,
        # furniture added after Stage 8
        "coals_off": lambda: tx.coals(False), "coals_on": lambda: tx.coals(True), "grill_grate": tx.grill_grate,
        "toast": tx.toast, "door_mat": tx.door_mat, "trampoline_mat": tx.trampoline_mat, "jar_food": tx.jar_food,
        "recycling_bin": tx.recycling_bin, "hood_vent": tx.hood_vent, "laptop_screen_on": tx.laptop_screen_on,
    }
    for name, fn in simple.items():
        out[name] = fn()
    import stage13_models as s13
    for name in sorted(s13.TEXTURES):
        out[name] = getattr(tx, name)()
    for name, img in out.items():
        img.save(TEX_DIR / (name + ".png"))
    print("wrote", len(out), "textures to", TEX_DIR.relative_to(ROOT))


# ------------------------------------------------------------------------------------------------ model helpers

FACES = ("down", "up", "north", "south", "west", "east")


class Box:
    def __init__(self, f, t, tex, faces=None, fit=(), glow=(), skip=(), rot=None, grain=None, uv=None):
        self.f = list(f)
        self.t = list(t)
        self.uv_from, self.uv_to = self.f, self.t
        self.tex = tex
        self.faces = dict(faces or {})
        self.fit = set(fit)
        self.glow = set(glow)
        self.skip = set(skip)
        self.rot = rot  # (axis, angle, origin)
        self.grain = grain
        self.uv = dict(uv or {})

    def copy(self, f=None, t=None):
        b = Box(f or self.f, t or self.t, self.tex, self.faces, self.fit, self.glow, self.skip, self.rot, self.grain, self.uv)
        return b

    def shifted(self, dx=0, dy=0, dz=0):
        b = self.copy([self.f[0] + dx, self.f[1] + dy, self.f[2] + dz], [self.t[0] + dx, self.t[1] + dy, self.t[2] + dz])
        # Keep the block-local texture projection when reassembling inventory models.
        b.uv_from, b.uv_to = self.uv_from, self.uv_to
        if self.rot:
            axis, angle, o = self.rot
            b.rot = (axis, angle, [o[0] + dx, o[1] + dy, o[2] + dz])
        return b


def auto_uv(face, f, t):
    x1, y1, z1 = f
    x2, y2, z2 = t
    uv = {
        "down": [x1, 16 - z2, x2, 16 - z1],
        "up": [x1, z1, x2, z2],
        "north": [16 - x2, 16 - y2, 16 - x1, 16 - y1],
        "south": [x1, 16 - y2, x2, 16 - y1],
        "west": [z1, 16 - y2, z2, 16 - y1],
        "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1],
    }[face]
    # Handles may project beyond their block. Move the UV interval back onto
    # the sprite as a unit: clamping endpoints separately collapses edge faces.
    for i in (0, 1):
        start, end = uv[i], uv[i + 2]
        width = min(end - start, 16)
        if width <= 0:
            raise ValueError(f"Empty {face} face: {f} -> {t}")
        if start < 0 or end > 16:
            uv[i] = max(0, min(start, 16 - width))
            uv[i + 2] = uv[i] + width
    return [round(v, 3) for v in uv]


def element(box):
    faces = {}
    for face in FACES:
        if face in box.skip:
            continue
        tex = box.faces.get(face, box.tex)
        if tex is None:
            continue
        data = {"texture": "#" + tex, "uv": [0, 0, 16, 16] if face in box.fit else auto_uv(face, box.uv_from, box.uv_to)}
        if (box.grain == "y" and face not in ("up", "down")) or (box.grain == "z" and face in ("up", "down")):
            # Turn the grain along the timber without stretching it. Narrow
            # pieces sample one plank, avoiding the seam on every fourth row.
            u, v, right, bottom = data["uv"]
            width = right - u
            row = 4 * int(u // 4) + 1 if width <= 2 else u
            data["uv"] = [v, row, bottom, row + width]
            data["rotation"] = 90
        if face in box.uv:
            data["uv"] = box.uv[face]
        if face in box.glow:
            data["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        faces[face] = data
    el = {"from": [round(v, 3) for v in box.f], "to": [round(v, 3) for v in box.t], "faces": faces}
    if box.rot:
        axis, angle, origin = box.rot
        el["rotation"] = {"angle": angle, "axis": axis, "origin": origin}
    return el


def clip(boxes, axis, lo, hi, shift, *, continuous_y=False, continuous_x=False):
    """Boxes inside [lo, hi] on the axis (0=x, 1=y, 2=z), clipped and moved by -shift."""
    out = []
    for b in boxes:
        if b.t[axis] <= lo or b.f[axis] >= hi:
            continue
        if b.rot and (b.f[axis] < lo or b.t[axis] > hi):
            raise ValueError("rotated element crosses a block boundary")
        f, t = list(b.f), list(b.t)
        f[axis] = max(f[axis], lo) - shift
        t[axis] = min(t[axis], hi) - shift
        nb = b.copy(f, t)
        # One vertical projection for both halves of a tall appliance. A local
        # projection would repeat the enamel highlight at the middle of a door.
        if continuous_y and axis == 1 and b.f[1] < 16 < b.t[1]:
            scale = min(1.0, 16 / (b.t[1] - b.f[1]))
            nb.uv_from = list(f)
            nb.uv_to = list(t)
            nb.uv_from[1] = (f[1] + shift - b.f[1]) * scale
            nb.uv_to[1] = (t[1] + shift - b.f[1]) * scale
        if b.rot:
            axis_name, angle, o = b.rot
            o = list(o)
            o[axis] -= shift
            nb.rot = (axis_name, angle, o)
        # A fitted face or atlas crop must span the whole piece, not repeat on both blocks.
        if (f[axis]+shift != b.f[axis] or t[axis]+shift != b.t[axis]) and (axis == 2 or continuous_y or continuous_x):
            start = (f[axis]+shift-b.f[axis]) / (b.t[axis]-b.f[axis])
            end = (t[axis]+shift-b.f[axis]) / (b.t[axis]-b.f[axis])
            for side in b.fit | b.uv.keys():
                if side in (("west", "east"), ("up", "down"), ("north", "south"))[axis]:
                    continue
                i = 0 if axis == 0 or (axis == 2 and side in ("east", "west")) else 1
                reverse = (side == "north", True, side in ("down", "east"))[axis]
                u, v = (1-end, 1-start) if reverse else (start, end)
                uv = list(b.uv.get(side, [0, 0, 16, 16]))
                low, span = uv[i], uv[i+2]-uv[i]
                uv[i], uv[i+2] = round(low+u*span, 5), round(low+v*span, 5)
                nb.uv[side] = uv
        # faces on the cut are hidden by the other half
        if axis == 0 and continuous_x:
            if b.f[axis] < lo:
                nb.skip.add("west")
            if b.t[axis] > hi:
                nb.skip.add("east")
        if axis == 2:
            if b.f[axis] < lo:
                nb.skip.add("north")
            if b.t[axis] > hi:
                nb.skip.add("south")
        if axis == 1:
            if b.f[1] < lo:
                nb.skip = nb.skip | {"down"}
            if b.t[1] > hi:
                nb.skip = nb.skip | {"up"}
        out.append(nb)
    return out


DISPLAY_TALL = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, -2.5, 0], "scale": [0.4, 0.4, 0.4]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, -3, 0], "scale": [0.4, 0.4, 0.4]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.25, 0.25, 0.25]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.25, 0.25, 0.25]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -1, 0], "scale": [0.25, 0.25, 0.25]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, -1, 0], "scale": [0.25, 0.25, 0.25]},
}
DISPLAY_WIDE = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.36, 0.36, 0.36]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.36, 0.36, 0.36]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.22, 0.22, 0.22]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.22, 0.22, 0.22]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.22, 0.22, 0.22]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.22, 0.22, 0.22]},
}
# Wall pieces show their front in the inventory.
DISPLAY_WALL = {
    "gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.7, 0.7, 0.7]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, -6], "scale": [0.8, 0.8, 0.8]},
}

DEFAULT_TEX = {
    "stock": NS + "market_harvest", "prices": NS + "prices_harvest",
    "chill_blue": NS + "finish_blue",
    "market_pantry": NS + "market_pantry",
    "prices_pantry": NS + "prices_pantry",
    "market_snacks": NS + "market_snacks",
    "register_display": NS + "register_display",
    "register_keys": NS + "register_keys",
    "receipt": NS + "receipt",
    "led_total": NS + "led_total",
    "store_glass": NS + "store_glass",
    "basket_mesh": NS + "basket_mesh",
    "pastry": NS + "pastry",
    "machine_marquee": NS + "machine_marquee",
    "vend_pad": NS + "vend_pad",
    "candy_mix": NS + "candy_mix",
    "cold_led": NS + "cold_led",
    "vend_screen": NS + "vend_screen",
    "slot_codes": NS + "slot_codes",
    "orchard": NS + "orchard", "bowl_glaze": NS + "bowl_glaze",
    "city_desktop": NS + "city_desktop",
    "laptop_dashboard": NS + "laptop_dashboard",
    "office_standby": NS + "office_standby",
    "trackpad": NS + "trackpad",
    "office_keys": NS + "office_keys",
    "office_vents": NS + "office_vents",
    "desk_mat": NS + "desk_mat",
    "office_report": NS + "office_report",
    "office_controls": NS + "office_controls",
    "index_cards": NS + "index_cards",
    "seat_mesh": NS + "seat_mesh",
    "case_active": NS + "case_active",
    "case_idle": NS + "case_idle",
    "tray_oak": NS + "cabinet_oak", "rose_soap": NS + "upholstery_pink",
    "bath_enamel": NS + "bath_enamel",
    "satin_steel": NS + "satin_steel",
    "spa_mosaic": NS + "spa_mosaic",
    "shower_tiles": NS + "shower_tiles",
    "bath_water": NS + "bath_water",
    "shower_glass": NS + "shower_glass",
    "rain_plate": NS + "rain_plate",
    "porcelain_drain": NS + "porcelain_drain",
    "silver_mirror": NS + "silver_mirror",
    "amber_flask": NS + "amber_flask",
    "laundry_porthole": NS + "laundry_porthole",
    "laundry_display": NS + "laundry_display",
    "woven_cane": NS + "woven_cane",
    "ceramic_glaze": NS + "ceramic_glaze",
    "pillow_linen": NS + "pillow_linen",
    "walnut": NS + "cabinet_spruce", "padded": NS + "padded_beige",
    "throw_pillow": NS + "throw_pillow",
    "tv_standby": NS + "tv_standby",
    "tv_rear": NS + "tv_rear",
    "stereo_face": NS + "stereo_face",
    "status_on": NS + "status_on",
    "status_off": NS + "status_off",
    "counter_edge": NS + "counter_edge",
    "reeded_glass": NS + "reeded_glass",
    "recipe_books": NS + "recipe_books",
    "shelf_leaves": NS + "shelf_leaves",
    "woven_bin": NS + "woven_bin",
    "plate_edge": NS + "plate_edge",

    "oven_fan": NS + "oven_fan",
    "oven_controls": NS + "oven_controls",
    "wash_controls": NS + "wash_controls",
    "wash_badge": NS + "wash_badge",
    "sink_panel": NS + "sink_panel",
    "sink_floor": NS + "sink_floor",
    "soap_bottle": NS + "soap_bottle",

    "finish_red": NS + "finish_red",
    "microwave_panel": NS + "microwave_panel",
    "appliance_dial": NS + "appliance_dial",
    "appliance_vent": NS + "appliance_vent",
    "fridge_postcard": NS + "fridge_postcard",
    "fridge_note": NS + "fridge_note",
    "toast_crust": NS + "toast_crust",
    "toaster_heat": NS + "toaster_heat",

    "blender_panel": NS + "blender_panel",
    "blender_dial": NS + "blender_dial",
    "blender_glass": NS + "blender_glass",
    "blender_mix": NS + "blender_mix",
    "blender_berry": NS + "blender_berry",
    "blender_mango": NS + "blender_mango",
    "kettle_gauge": NS + "kettle_gauge", "kettle_spout": NS + "kettle_spout",
    "espresso_panel": NS + "espresso_panel",
    "espresso_beans": NS + "espresso_beans",
    "espresso_foam": NS + "espresso_foam",
    "espresso_grid": NS + "espresso_grid",
    "wood": NS + "wood_oak", "fabric": NS + "fabric_beige", "finish": NS + "finish_white", "chrome": NS + "chrome",
    "porcelain": NS + "porcelain", "counter": NS + "countertop", "glass": NS + "glass", "water": NS + "water",
    "mirror": NS + "mirror", "screen": NS + "screen_off", "tv_on": NS + "tv_screen_on", "pc_on": NS + "computer_screen_on",
    "keyboard": NS + "keyboard", "books": NS + "books", "goods": NS + "goods", "frozen": NS + "frozen",
    "bedding": NS + "bedding", "glow": NS + "lamp_glow", "bulb_off": NS + "lamp_off", "pot": NS + "pot",
    "soil": NS + "soil", "frame": NS + "frame", "clock": NS + "clock_face", "board": NS + "whiteboard",
    "printer": NS + "printer_front", "register": NS + "register_front", "clothes": NS + "clothes",
    "stove_top": NS + "stove_top", "oven": NS + "oven_door", "microwave": NS + "microwave_front",
    "washer": NS + "washer_front", "jug": NS + "water_jug", "catalog": NS + "catalog_screen",
    "plant": NS + "plant_ficus", "art": NS + "painting_landscape", "dark": NS + "wood_dark_oak",
    "white": NS + "wood_white", "steel": NS + "finish_steel", "black": NS + "finish_black", "rug_border": NS + "rug_border",
    "coals": NS + "coals_off", "coals_on": NS + "coals_on", "grate": NS + "grill_grate", "toast": NS + "toast",
    "door_mat": NS + "door_mat", "tramp_mat": NS + "trampoline_mat", "jar_food": NS + "jar_food",
    "recycle": NS + "recycling_bin", "vent": NS + "hood_vent", "laptop_on": NS + "laptop_screen_on",
    # Stage 13 furniture
    "felt": NS + "felt", "aquarium": NS + "aquarium", "flames": NS + "flames", "brick": NS + "brick", "stone": NS + "stone",
    "marble": NS + "marble", "brass": NS + "brass", "keys": NS + "piano_keys", "arcade": NS + "arcade_screen",
    "vending": NS + "vending_front", "gumballs": NS + "gumballs", "calendar": NS + "calendar", "cork": NS + "corkboard",
    "dart": NS + "dartboard", "server": NS + "server_front", "safe": NS + "safe_front", "drum": NS + "drum_head",
    "globe": NS + "globe_map", "skin": NS + "skin", "rubber": NS + "rubber", "coffee": NS + "coffee", "fruit": NS + "fruit",
    "candle": NS + "candle", "magazines": NS + "magazines", "paper": NS + "paper", "spices": NS + "spices",
    "photos": NS + "photos", "radio": NS + "radio_front", "wicker": NS + "wicker", "toys": NS + "toys",
    "tools": NS + "tools_board", "blueprint": NS + "blueprint", "console": NS + "console", "wheel": NS + "wheel",
    "flowers": NS + "plant_flowers", "red_cover": NS + "fabric_red", "blue_cover": NS + "fabric_blue",
    "green_cover": NS + "fabric_green", "yellow_cover": NS + "fabric_yellow", "finish_black": NS + "finish_black",
}


def write_model(name, boxes, particle, render="cutout", display=None):
    used = {particle}
    for b in boxes:
        for face in FACES:
            if face not in b.skip:
                tex = b.faces.get(face, b.tex)
                if tex:
                    used.add(tex)
    textures = {k: DEFAULT_TEX[k] for k in sorted(used)}
    if name in {"kitchen_counter", "kitchen_drawer", "kitchen_cabinet", "kitchen_island",
                "spice_rack", "wall_shelf", "tv_stand", "dresser", "nightstand",
                "wardrobe_lower", "wardrobe_upper", "wardrobe_item", "display_shelf"}:
        textures["wood"] = NS + "cabinet_oak"
    if name == "armchair" or name.startswith("sofa_"):
        textures["fabric"] = NS + "upholstery_beige"
    if name.startswith("bed_"):
        textures["fabric"] = NS + "quilt_beige"
    if name.startswith(("floor_lamp", "table_lamp")):
        textures["fabric"] = NS + "shade_beige" + ("_on" if name.endswith("_on") else "")
    textures["particle"] = "#" + particle
    model = {
        "credit": "LivingCities furniture - original model, see tools/furnigen",
        "parent": "minecraft:block/block",
        "render_type": "minecraft:" + render,
        "textures": textures,
        "elements": [element(b) for b in boxes],
    }
    if display:
        model["display"] = display
    with open(MODEL_DIR / (name + ".json"), "w") as fh:
        json.dump(model, fh, indent=1)
    return name


def legs(x1, z1, x2, z2, h, tex, size=1.5):
    """Four square legs at the corners of the rectangle."""
    return [Box([x, 0, z], [x + size, h, z + size], tex)
            for x in (x1, x2 - size) for z in (z1, z2 - size)]


def handle_h(x1, x2, y, z=None, zf=0):
    """A small horizontal chrome handle on a front at depth zf."""
    return Box([x1, y, zf - 0.5], [x2, y + 0.75, zf], "chrome")


def handle_v(x, y1, y2, zf=0):
    return Box([x, y1, zf - 0.5], [x + 0.75, y2, zf], "chrome")


# ------------------------------------------------------------------------------------------------ geometry

def sofa(shape, armchair=False):
    """North-facing. Left and right are those of the seated player."""
    left, right = shape in ("single", "left"), shape in ("single", "right")
    height = 16 if armchair else 15
    a = 3.125 if armchair else 2.75
    x0, x1 = (a if left else .125), (16-a if right else 15.875)
    b0, b1 = (.375 if left else 0), (15.625 if right else 16)
    # The rail and the rear shell continue through joins, while the seat pads remain distinct.
    hidden = (() if left else ("west",)) + (() if right else ("east",))
    boxes = [
        Box([b0, 1.75, 1.625], [b1, 2.625, 15.375], "walnut", skip=hidden+("up",)),
        Box([b0, 2.625, 1.375], [b1, 4.875, 15.75], "fabric", skip=hidden),
        Box([b0, 4.875, 14.125], [b1, height-.625, 16], "fabric", skip=hidden),
        Box([x0, 4.875, 1], [x1, 8, 12], "fabric", {"up":"padded", "north":"padded"},
            uv={"up":[0,8,8,16], "north":[8,8,16,11]}),
        Box([x0, 4.875, 12], [x1, 8, 14.125], "fabric", skip=("north","south","down")),
        Box([x0, 8, 12], [x1, height, 14.125], "fabric",
            {"north":"padded"}, uv={"north":[0,0,12,8]}, skip=("down",)),
    ]
    for end, mirror in ((left, False), (right, True)):
        if not end:
            continue

        def part(lo, hi, y, top, z, back, tex, **kwargs):
            l, r = (16-hi, 16-lo) if mirror else (lo, hi)
            boxes.append(Box([l,y,z], [r,top,back], tex, **kwargs))

        for z in (2, 12.875):
            part(.875, 2.5, 0, .5, z, z+1.625, "brass", skip=("up",))
            part(.875, 2.5, .5, 1.75, z, z+1.625, "walnut", grain="y", skip=("up","down"))
        if armchair:
            # Exposed wood frame and a wider arm cap distinguish the lounge chair.
            for z in (2, 11.5):
                part(.75, 2.5, 4.875, 9.5, z, z+2, "walnut", grain="y", skip=("up","down"))
            part(.25, a, 9.5, 10.25, 1.5, 13.5, "walnut", grain="z")
            part(0, a, 10.25, 11, 1.5, 13.5, "fabric")
            part(.375, a, 4.875, 15.5, 13.5, 14.125, "walnut", grain="y", skip=("down",))
        else:
            part(0, a, 4.875, 10.25, 1.125, 14.125, "fabric",
                 faces={"north":"padded"}, uv={"north":[12,0,16,8]}, skip=("up",))
            part(0, a, 10.25, 11, 1.125, 14.125, "fabric", skip=("down",))
            part(.375, a, 11, height-.625, 13.625, 14.125, "fabric", skip=("south","down"))
            if shape != "single":
                u = 8 if mirror else 0
                part(a+.125, a+4.25, 8, 12.25, 10.625, 12, "throw_pillow",
                     uv={"north":[u,0,u+8,16], "up":[u,0,u+8,2],
                         "west":[u,0,u+1,16], "east":[u+7,0,u+8,16]}, skip=("south","down"))
    if armchair:
        boxes.append(Box([x0+.25,8,11], [x1-.25,10,12], "fabric",
                         {"north":"padded"}, uv={"north":[8,11,16,16]}, skip=("down","south")))
    return boxes


def chair():
    # Keep the seat at 9.5 and leave the middle of the back open.
    parts = [
        Box([2, 8, 2], [14, 9.5, 14], "wood"),
        Box([2.5, 7.5, 2.5], [13.5, 8, 13.5], "dark", skip=("up",)),
        Box([4, 3, 7.5], [12, 4, 8.5], "wood", skip=("west", "east")),
        Box([4.5, 12, 12.5], [11.5, 13, 13.5], "wood", skip=("west", "east")),
        Box([2, 19.5, 12], [14, 22, 14], "wood"),
    ]
    for x in (2.5, 11.5):
        for z in (2.5, 11.5):
            parts.append(Box([x, 0, z], [x + 2, 7.5, z + 2], "wood", grain="y", skip=("up",)))
        parts.extend([
            Box([x + .5, 3, 4.5], [x + 1.5, 4, 11.5], "wood", grain="z", skip=("north", "south")),
            Box([x, 9.5, 12], [x + 2, 19.5, 14], "wood", grain="y", skip=("up", "down")),
            Box([x + .5, 20.25, 11.75], [x + 1.5, 21.25, 12], "brass", skip=("south",)),
        ])
    for x in (5.5, 9):
        parts.append(Box([x, 13, 12.5], [x + 1.5, 19.5, 13.5], "wood", grain="y", skip=("up", "down")))
    return parts


def stool():
    return [Box([3.5, 8, 3.5], [12.5, 10, 12.5], "wood"), Box([4, 10, 4], [12, 10.5, 12], "wood")] + \
        legs(4, 4, 12, 12, 8, "wood") + [Box([4.5, 3, 7.25], [11.5, 4, 8.75], "wood")]


def swivel_base(sport):
    """Four casters and gas lift shared by the two desk chairs. SeatEntity sits at y=8."""
    boxes = [
        Box([7, 1.5, 7], [9, 3.75, 9], "black"),
        Box([7.375, 3.75, 7.375], [8.625, 5.5, 8.625], "satin_steel"),
        Box([4.75, 5.5, 5.5], [11.25, 6, 11], "black"),
        Box([2, 6, 2], [14, 6.5, 14], "black"),
        Box([2.75, 6.5, 2], [13.25, 8, 12.5], "fabric",
            faces={"up": "padded", "north": "padded"}, uv={"up": [0, 8, 8, 16], "north": [8, 8, 16, 11]}),
        Box([2.75, 6.5, 12.5], [13.25, 8, 14], "black"),
    ]
    finish = "black" if sport else "satin_steel"
    for origin, end in [([2, 1.5, 7.375], [7, 2.375, 8.625]), ([9, 1.5, 7.375], [14, 2.375, 8.625]),
                        ([7.375, 1.5, 2], [8.625, 2.375, 7]), ([7.375, 1.5, 9], [8.625, 2.375, 14])]:
        boxes.append(Box(origin, end, finish))
    for x, z in ((2.5, 8), (13.5, 8), (8, 2.75), (8, 13.25)):
        boxes.append(Box([x-.625, 0, z-.75], [x+.625, 1.5, z+.75], "rubber"))
        boxes.append(Box([x-.75, .375, z-.375], [x-.625, 1.125, z+.375], "satin_steel"))
        boxes.append(Box([x+.625, .375, z-.375], [x+.75, 1.125, z+.375], "satin_steel"))
    for x in (1, 13.25):
        boxes.append(Box([x+.5, 6.5, 6.75], [x+1.25, 10.25, 8.25], finish))
        boxes.append(Box([x, 10.25, 4], [x+1.75, 11, 10.5], "black"))
    return boxes


def office_chair():
    return swivel_base(False) + [
        Box([6.75, 6, 14], [9.25, 12.5, 15], "satin_steel"),
        Box([3.5, 9, 12.75], [12.5, 15.25, 14], "seat_mesh", fit=("north", "south")),
        Box([2.5, 8, 12.5], [13.5, 9, 14], "black"),
        Box([2.5, 9, 12.5], [3.5, 15.25, 14], "fabric"),
        Box([12.5, 9, 12.5], [13.5, 15.25, 14], "fabric"),
        Box([2.5, 15.25, 12.5], [13.5, 16, 14], "fabric"),
        Box([4, 9.25, 12.25], [12, 10.75, 12.75], "fabric",
            faces={"north": "padded"}, uv={"north": [8, 8, 16, 11]}),
        Box([4, 10.75, 14], [6.75, 11.5, 14.75], "black"),
        Box([9.25, 10.75, 14], [12, 11.5, 14.75], "black"),
    ]


def bar_stool():
    return [
        Box([4, 0, 4], [12, 1, 12], "chrome"), Box([7.25, 1, 7.25], [8.75, 12, 8.75], "chrome"),
        Box([5, 5, 5], [11, 5.75, 11], "chrome"),
        Box([3.5, 12, 3.5], [12.5, 15, 12.5], "fabric"),
    ]


def table_top(x, z, y):
    """Breadboard ends and a stepped dark oak lip below the top boards."""
    return [
        Box([x + 2, y + .5, z], [14 - x, y + 2, 16 - z], "wood", skip=("east", "west")),
        Box([x, y + .5, z], [x + 2, y + 2, 16 - z], "wood", grain="z", skip=("east",)),
        Box([14 - x, y + .5, z], [16 - x, y + 2, 16 - z], "wood", grain="z", skip=("west",)),
        Box([x + .5, y, z + .5], [15.5 - x, y + .5, 15.5 - z], "dark", skip=("up",)),
    ]


def dining_table():
    parts = table_top(0, 0, 14)
    for x in (1, 13):
        for z in (1, 13):
            parts.extend([
                Box([x + .25, 0, z + .25], [x + 1.75, 2, z + 1.75], "wood", grain="y", skip=("up",)),
                Box([x, 2, z], [x + 2, 14, z + 2], "wood", grain="y", skip=("up",)),
            ])
            pin = .75 if z == 1 else 15
            parts.append(Box([x + .5, 12, pin], [x + 1.5, 13, pin + .25], "brass",
                             skip=("south" if z == 1 else "north",)))
        parts.extend([
            Box([x + .5, 11.5, 3], [x + 1.5, 14, 13], "wood", grain="z", skip=("north", "south", "up")),
            Box([3, 11.5, x + .5], [13, 14, x + 1.5], "wood", skip=("west", "east", "up")),
        ])
    return parts


def coffee_table():
    parts = table_top(1, 2, 7)
    for x in (1.5, 12.5):
        for z in (2.5, 11.5):
            parts.append(Box([x, 0, z], [x + 2, 7, z + 2], "wood", grain="y", skip=("up",)))
            pin = 2.25 if z == 2.5 else 13.5
            parts.append(Box([x + .5, 2, pin], [x + 1.5, 3, pin + .25], "brass",
                             skip=("south" if z == 2.5 else "north",)))
        parts.append(Box([x, 2, 4.5], [x + 2, 3, 11.5], "wood", grain="z", skip=("north", "south")))
    for z in (3, 6.5, 10):
        parts.append(Box([3.5, 2, z], [12.5, 3, z + 3], "wood", skip=("west", "east")))
    return parts


def desk():
    # The wooden pedestal is on the typist's right (+X is left when looking south).
    boxes = [
        Box([0, 14.5, 0], [16, 16, 16], "wood"),
        Box([.25, 14, .25], [15.75, 14.5, 15.75], "walnut"),
        Box([.875, 0, 1.5], [5.625, .75, 15], "black"),
        Box([.5, .75, 1], [6, 14, 15.5], "wood", grain="y"),
        Box([6, 10, 14], [14, 14, 15], "wood"),
        Box([6, 12.5, 1], [14, 14, 4], "wood"),
        Box([7, 12.875, .875], [13, 13.25, 1], "brass"),
    ]
    for z in (1, 13.5):
        boxes.extend([Box([14, 0, z], [15.5, .75, z+1.5], "brass"),
                      Box([14, .75, z], [15.5, 14, z+1.5], "wood", grain="y")])
    for y in (1.125, 5.375, 9.625):
        boxes.extend([Box([.875, y, .5], [5.625, y+4, 1], "wood"),
                      Box([2.875, y+2, .375], [3.625, y+2.75, .5], "black"),
                      Box([2.25, y+2.125, 0], [4.25, y+2.625, .375], "brass")])
    return boxes


def nightstand():
    """Reading nook, one drawer and a full-height surface for a lamp."""
    out = [
        Box([1.5,14.625,1.5], [14.5,16,14.5], "wood"),
        Box([1.875,1.75,2], [14.125,3,14.25], "wood"),
        Box([3,3,12.875], [13,9,14.25], "wood", {"north":"walnut"}, skip=("down","up","west","east")),
        Box([3,9,2], [13,10,14.25], "wood", skip=("west","east")),
        Box([3,10,3], [13,14.625,14.25], "wood", {"north":"black"}, skip=("up","down","west","east")),
        Box([3.125,10.125,2], [12.875,14.5,3], "wood", skip=("south",)),
        Box([5.875,12,1], [10.125,12.625,1.5], "brass"),
    ]
    for x in (1.875,13):
        out.append(Box([x,3,2], [x+1.125,14.625,14.25], "wood", grain="y", skip=("up","down")))
    for x in (2.375,12):
        for z in (2.375,12):
            out.append(Box([x,0,z], [x+1.625,1.75,z+1.625], "walnut", grain="y", skip=("up",)))
    for x in (6,9.375):
        out.append(Box([x,11.875,1.5], [x+.625,12.75,2], "black", skip=("south",)))
    for x,y,z,width,color in ((4,3,3,7.625,"green_cover"), (5.125,4.5,3.5,6.875,"red_cover")):
        out.append(Box([x,y,z], [x+width,y+.25,z+6], color, skip=("down",)))
        out.append(Box([x+.125,y+.25,z+.125], [x+width-.125,y+1.25,z+5.875],
                       "paper", skip=("up","down")))
        out.append(Box([x,y+1.25,z], [x+width,y+1.5,z+6], color))
    return out


def bed():
    """North-facing. Build the mattress and coverlet once, then split at z=16."""
    out = [
        Box([0,2,0], [16,5.5,32], "walnut"),
        Box([0,5.5,0], [16,6.125,1.625], "walnut", skip=("down","up")),
        Box([0,14.25,0], [16,15.75,1.625], "walnut"),
        Box([1.375,6.125,.25], [14.625,14.25,1.25], "dark",
            {"south":"woven_cane"}, uv={"south":[0,0,16,3.25]}, skip=("up","down","west","east")),
        Box([.5,5.5,1.625], [15.5,8,31], "bedding", skip=("down",)),
        # Pillow, gusset and piped top.
        Box([2.125,8,2.125], [13.875,8.5,8.125], "bedding", skip=("down","up")),
        Box([1.875,8.5,1.875], [14.125,10.125,8.375], "bedding"),
        Box([2.25,10.125,2.25], [13.75,10.625,8], "bedding",
            {"up":"pillow_linen"}, fit=("up",), skip=("down",)),
        # The top, side drops and foot drop meet edge to edge.
        Box([0,8,9], [16,9,31], "fabric",
            uv={"up":[0,0,16,11], "down":[0,11,16,13], "north":[0,11,16,13],
                "west":[0,11,16,11.5], "east":[0,11,16,11.5]}, skip=("south",)),
        Box([0,5.5,31], [16,9,32], "fabric",
            uv={"south":[0,11,16,13], "up":[0,10.5,16,11],
                "north":[0,11,16,13], "west":[0,11,1,13], "east":[15,11,16,13]}, skip=("down",)),
        Box([0,9,8.75], [16,9.75,11.75], "fabric",
            uv={"up":[0,13,16,16], "north":[0,11,16,12], "south":[0,11,16,12],
                "east":[0,11,3,12], "west":[0,11,3,12], "down":[0,11,16,12]}),
    ]
    for x in (0,15.5):
        out.append(Box([x,5.5,9], [x+.5,8,31], "fabric",
                       uv={"west":[0,11.5,16,13], "east":[0,11.5,16,13], "north":[0,11.5,1,13]},
                       skip=("up","down","south")))
    for x in (0,14.625):
        out.append(Box([x,6.125,0], [x+1.375,14.25,1.625], "walnut", grain="y", skip=("up","down")))
        out.append(Box([x+.375,13,1.625], [x+1,13.625,1.875], "brass", skip=("north",)))
    for x in (.625,13.625):
        for z in (.5,29.75):
            out.append(Box([x,0,z], [x+1.75,.5,z+1.75], "brass", skip=("up",)))
            out.append(Box([x,.5,z], [x+1.75,2,z+1.75], "walnut", grain="y", skip=("up","down")))
    return out


def wardrobe():
    """A two-block armoire with recessed cane panels and a separate base drawer."""
    out = [
        Box([.625,0,2.875], [15.375,1.375,15.625], "walnut", skip=("up",)),
        Box([0,1.375,1.75], [16,2.5,16], "wood", skip=("up",)),
        Box([0,2.5,3.75], [16,30.5,16], "wood", {"north":"black"}, skip=("up","down")),
        Box([0,30.5,1.625], [16,32,16], "wood"),
        Box([1,2.625,2.375], [15,7.125,3.75], "wood", skip=("south",)),
        Box([.875,7.25,2], [15.125,8.125,3.75], "wood", skip=("west","east","south")),
    ]
    for x in (0,15.125):
        out.append(Box([x,2.5,2], [x+.875,30.5,3.75], "wood", grain="y", skip=("south","up","down")))
    for lo,hi,grip in ((1,7.875,7.125), (8.125,15,8.375)):
        out.append(Box([lo,8.25,3], [hi,30.375,3.75], "wood",
                       {"north":"woven_cane"}, fit=("north",), skip=("south",)))
        for x in (lo,hi-1):
            out.append(Box([x,8.25,2], [x+1,30.375,3], "wood", grain="y", skip=("south",)))
        for y in (8.25,29.125):
            out.append(Box([lo+1,y,2], [hi-1,y+1.25,3], "wood", skip=("south","west","east")))
        for y in (14.25,19.5):
            out.append(Box([grip-.125,y,1.5], [grip+.625,y+.75,2], "black", skip=("south",)))
        out.append(Box([grip,14.25,1], [grip+.5,20.25,1.5], "brass"))
    for x in (3,10.25):
        for u in (x,x+2.25):
            out.append(Box([u,4.5,1.875], [u+.5,5.25,2.375], "black", skip=("south",)))
        out.append(Box([x,4.625,1.375], [x+2.75,5.125,1.875], "brass"))
    return out


def dresser():
    """Three inset drawers and the same top level as the media stand."""
    boxes = [Box([0,14.5,2], [16,16,16], "wood"),
             Box([0,1.5,3], [16,2.5,16], "wood"),
             Box([0,2.5,4], [16,14.5,16], "wood", {"north":"black"}, skip=("up","down"))]
    for x in (0,15):
        boxes.append(Box([x,2.5,3], [x+1,14.5,4], "wood", grain="y", skip=("up","down","south")))
    for x in (1,13.25):
        for z in (3.375,13):
            boxes.append(Box([x,0,z], [x+1.75,1.5,z+1.75], "walnut", skip=("up",)))
    for y in (2.625,6.625,10.625):
        boxes.append(Box([1.125,y,3], [14.875,y+3.75,4], "wood", skip=("south",)))
        for x in (3.125,10.125):
            for l in (x,x+2.25):
                boxes.append(Box([l,y+1.5,2.625], [l+.5,y+2.25,3], "black", skip=("south",)))
            boxes.append(Box([x,y+1.625,2.25], [x+2.75,y+2.125,2.625], "brass"))
    return boxes


def bookshelf():
    return [
        Box([0, 0, 2], [1, 16, 16], "wood"), Box([15, 0, 2], [16, 16, 16], "wood"),
        Box([1, 0, 15], [15, 16, 16], "wood"),
        Box([1, 0, 2], [15, 1, 15], "wood"), Box([1, 7.5, 2], [15, 8.5, 15], "wood"), Box([1, 15, 2], [15, 16, 15], "wood"),
        Box([1, 1, 4], [15, 7.5, 15], "books", faces={"up": None, "down": None}, fit=("north",)),
        Box([1, 8.5, 5], [15, 15, 15], "books", faces={"up": None, "down": None}, fit=("north",)),
    ]


def counter_slab(f, t, skip=()):
    # Match the stone and edge band even on the four cut pieces surrounding the sink.
    faces = {d: "counter_edge" for d in ("north", "south", "west", "east")}
    uv = {d: [auto_uv(d, f, t)[0], 0, auto_uv(d, f, t)[2], 16] for d in faces}
    return Box(f, t, "counter", faces=faces, skip=skip, uv=uv)


def cabinet_doors(upper=False):
    """Two genuine recessed panels, with a timber frame and a pull on each stile."""
    front = 7 if upper else 0
    low, high = (1.375, 14.625) if upper else (1.75, 13.75)
    pull_y = 2.75 if upper else 9.25
    out = []
    for left, right, center in ((.25, 7.875, 7), (8.125, 15.75, 9)):
        z = front + .625
        # The inset door seals the opening. The wall unit has ribbed glass.
        if upper:
            out.append(Box([left, low, z+.5], [right, high, z+.875], "wood",
                           {"north": "reeded_glass"}, fit=("north",), skip=("south",)))
        else:
            out.append(Box([left, low, z+.5], [right, high, z+.875], "wood",
                           grain="y", skip=("south",)))
        for x in (left, right-1.625):
            out.append(Box([x, low, z], [x+1.625, high, z+.5], "wood", grain="y", skip=("south",)))
        for y in (low, high-1.5):
            out.append(Box([left+1.625, y, z], [right-1.625, y+1.5, z+.5], "wood",
                           skip=("south", "west", "east")))
        for y in (pull_y, pull_y+2.5):
            out.append(Box([center-.375, y, z-.25], [center+.375, y+.625, z], "black",
                           skip=("south",)))
        out.append(Box([center-.25, pull_y, front], [center+.25, pull_y+3.125, z-.25], "brass"))
    return out


def base_case():
    return [
        Box([0, 0, 2], [16, 1.5, 16], "black", skip=("up",)),
        Box([0, 1.5, 1.5], [16, 14, 16], "wood", {"north": "black"}, skip=("up",)),
        counter_slab([0, 14, 0], [16, 16, 16]),
    ]


def kitchen_counter():
    return base_case() + cabinet_doors()


def kitchen_cabinet():
    return [
        Box([0, 1, 8.5], [16, 15, 16], "wood", {"north": "black"}),
        Box([0, 1, 7.625], [16, 1.375, 8.5], "wood", skip=("south",)),
        Box([0, 14.625, 7.375], [16, 15, 8.5], "wood", skip=("south",)),
    ] + cabinet_doors(upper=True)


def kitchen_sink():
    """Open basin with a drain. The tap keeps its original five-unit clearance above the counter."""
    boxes = [
        Box([0, 0, 2], [16, 1.5, 16], "black", skip=("up",)),
        Box([0, 1.5, 1], [16, 10.5, 16], "white", skip=("up",)),
        Box([0, 10.5, 1], [16, 14, 3], "white", skip=("up", "down")),
        Box([0, 10.5, 12], [16, 14, 16], "white", skip=("up", "down")),
        Box([0, 10.5, 3], [3, 14, 12], "white", skip=("up", "down")),
        Box([13, 10.5, 3], [16, 14, 12], "white", skip=("up", "down")),
        # The countertop stays flush with the neighbouring dishwasher and cabinets.
        counter_slab([0, 14, 0], [16, 16, 3]),
        counter_slab([0, 14, 12], [16, 16, 16], skip=("down",)),
        counter_slab([0, 14, 3], [3, 16, 12], skip=("down",)),
        counter_slab([13, 14, 3], [16, 16, 12], skip=("down",)),
        Box([3, 10.5, 3], [13, 11, 12], "steel", {"up": "sink_floor"}, fit=("up",), skip=("down",)),
        # The rolled rim is made from the top edges of the four walls.
        Box([3, 11, 3], [3.5, 16, 12], "chrome", skip=("down", "west")),
        Box([12.5, 11, 3], [13, 16, 12], "chrome", skip=("down", "east")),
        Box([3.5, 11, 3], [12.5, 16, 3.5], "chrome", skip=("down", "north", "east", "west")),
        Box([3.5, 11, 11.5], [12.5, 16, 12], "chrome", skip=("down", "south", "east", "west")),
        # Mixer and spout.
        Box([6, 16, 12.5], [10, 16.375, 15], "steel", skip=("down",)),
        Box([7.25, 16.375, 13], [8.75, 17.5, 14.5], "brass", skip=("down",)),
        Box([7.5, 17.5, 13.25], [8.5, 20, 14.25], "chrome", skip=("down", "up")),
        Box([7.5, 20, 8.5], [8.5, 21, 14.25], "chrome"),
        Box([7.375, 19.25, 8.375], [8.625, 20, 9.625], "steel"),
        Box([7.5, 19, 8.5], [8.5, 19.25, 9.5], "black", skip=("up",)),
        Box([8.75, 16.75, 13.375], [10, 17.25, 14.125], "chrome", skip=("west",)),
        Box([10, 16.75, 13.375], [10.5, 18.25, 14.125], "steel"),
        # Teal soap dispenser with a pump, placed clear of the tap.
        Box([1, 16, 12.5], [3, 18.25, 14.5], "soap_bottle", fit=FACES, skip=("down",)),
        Box([1.5, 18.25, 13], [2.5, 18.75, 14], "brass", skip=("down",)),
        Box([1.75, 18.75, 13.25], [2.25, 19.25, 13.75], "black", skip=("down", "up")),
        Box([1.75, 19.25, 12.5], [2.25, 19.625, 13.75], "black"),
    ]
    for x, grip in ((.25, 6.25), (8.125, 9.125)):
        boxes.append(Box([x, 1.75, .5], [x + 7.625, 13.75, 1], "white",
                         {"north": "sink_panel"}, fit=("north",), skip=("south",)))
        boxes.append(Box([grip, 9.25, 0], [grip + .625, 12.75, .5], "brass", skip=("south",)))
    return boxes


def oven_parts(built_in):
    """Common door and controls. The range and wall oven have different fascias."""
    frame = "black" if built_in else "finish"
    bottom = .75 if built_in else 2
    boxes = [
        Box([0, 0, 1.25], [16, 15, 16], "finish", skip=("up",)),
        Box([0, 0, .75], [16, bottom, 1.25], "black", {"north": "appliance_vent"},
            fit=("north",), skip=("south", "up")),
        Box([0, bottom, .75], [16, 12.5, 1.25], frame, skip=("south",)),
        Box([1, bottom + .5, .5], [15, 10.75, .75], "black",
            {"north": "oven_fan" if built_in else "oven"}, fit=("north",), skip=("south",)),
        Box([0, 12.5, 1], [16, 15, 1.25], "black", skip=("south", "up")),
        Box([.125, 12.625, .75], [15.875, 14.875, 1], "finish", skip=("south",)),
        Box([6, 12.875, .625], [10, 14.625, .75], "black",
            {"north": "oven_controls"}, fit=("north",), skip=("south",),
            glow=("north",) if built_in else ()),
    ]
    for x in (2, 13):
        boxes.append(Box([x, 11.125, .375], [x+1, 12, .75], "brass", skip=("north", "south")))
    boxes.append(Box([2, 11.125, 0], [14, 12, .375], "chrome"))
    for x in ((2, 12.5) if built_in else (1, 3.5, 11, 13.5)):
        boxes.append(Box([x, 13, .25], [x+1.5, 14.5, .75], "black",
                         {"north": "appliance_dial"}, fit=("north",), skip=("south",)))
    if built_in:
        boxes.append(Box([0, 15, .75], [16, 16, 16], "finish", skip=("down",)))
    else:
        boxes.extend([
            Box([0, 15, .5], [16, 15.75, 16], "chrome"),
            Box([.375, 15.75, .875], [15.625, 16, 15.625], "black",
                {"up": "stove_top"}, fit=("up",), skip=("down",)),
        ])
    return boxes


def stove():
    return oven_parts(False)


def fridge():
    """Two independent doors. The lower handle crosses the block boundary at y=16."""
    parts = [
        Box([1.25, .5, 2.5], [14.75, 2, 15.75], "black",
            {"north": "appliance_vent"}, fit=("north",), skip=("up",)),
        Box([1, 2, 2.75], [15, 30.5, 16], "finish", skip=("north",)),
        Box([1.25, 30.5, 3], [14.75, 31, 15.75], "finish", skip=("down",)),
        Box([1, 2, 2.375], [15, 30.5, 2.75], "black", skip=("south",)),
        Box([1, 2, 1.75], [15, 19.75, 2.375], "finish", skip=("south",)),
        Box([1, 20.25, 1.75], [15, 30.5, 2.375], "finish", skip=("south",)),
        Box([1.125, 19.875, 2.125], [14.875, 20.125, 2.375], "brass", skip=("south",)),
        # A postcard, a shopping list with a red magnet, and a small freezer badge.
        Box([3, 22.25, 1.5], [8, 26, 1.75], "black",
            {"north": "fridge_postcard"}, fit=("north",), skip=("south",)),
        Box([6, 10.875, 1.625], [9.5, 15.375, 1.75], "porcelain",
            {"north": "fridge_note"}, fit=("north",), skip=("south",)),
        Box([7.25, 14.375, 1.375], [8.25, 15.375, 1.625], "finish_red", skip=("south",)),
        Box([2.5, 28.125, 1.5], [5, 29, 1.75], "brass", skip=("south",)),
    ]
    for x in (2, 12.5):
        for z in (3.25, 13.25):
            parts.append(Box([x, 0, z], [x + 1.5, .5, z + 1.5], "black", skip=("up",)))
    for low, high in ((11.5, 19), (21.25, 27)):
        for y in (low, high - .75):
            parts.append(Box([12.25, y, 1.25], [13.25, y + .75, 1.75], "brass",
                             skip=("south",)))
        parts.append(Box([12.375, low, .75], [13.125, high, 1.25], "chrome"))
    return parts


def microwave():
    """The display and the dial are decorative. Cooking is handled by FurnitureUses."""
    parts = [
        Box([2.125, .5, 5.75], [13.875, 6.75, 15], "finish", skip=("north",)),
        Box([2.25, 6.75, 5.75], [13.75, 7, 14.75], "finish", skip=("down",)),
        Box([2, .5, 5.5], [14, 6.75, 5.75], "black", skip=("south",)),
        # Door frame and smoked viewing window.
        Box([5, .625, 5.25], [13.875, 6.625, 5.5], "finish", skip=("south",)),
        Box([6.375, 1.125, 5.125], [13.375, 6.125, 5.25], "black",
            {"north": "microwave"}, fit=("north",), skip=("south",)),
        Box([5.375, 1.375, 4.875], [6.125, 2.125, 5.25], "brass", skip=("south",)),
        Box([5.375, 5.125, 4.875], [6.125, 5.875, 5.25], "brass", skip=("south",)),
        Box([5.5, 1.375, 4.5], [6, 5.875, 4.875], "chrome"),
        # Panel, dial, push button and ventilation.
        Box([2.125, .625, 5.25], [4.875, 6.625, 5.5], "finish", skip=("south",)),
        Box([2.375, 1.125, 5.125], [4.625, 6.125, 5.25], "black",
            {"north": "microwave_panel"}, fit=("north",), skip=("south",)),
        Box([2.875, 1.625, 4.75], [4.125, 2.875, 5.125], "chrome",
            {"north": "appliance_dial"}, fit=("north",), skip=("south",)),
        Box([2.625, 3.375, 5], [3.25, 3.875, 5.125], "brass", skip=("south",)),
        Box([3.75, 3.375, 5], [4.375, 3.875, 5.125], "chrome", skip=("south",)),
    ]
    for x in (2.625, 12.125):
        for z in (6.25, 13.125):
            parts.append(Box([x, 0, z], [x + 1.25, .5, z + 1.25], "black", skip=("up",)))
    for side, x in (("west", 2), ("east", 13.875)):
        hidden = ("east",) if side == "west" else ("west",)
        for low, high in ((.5, 4), (5, 6.75)):
            parts.append(Box([x, low, 5.75], [x+.125, high, 15], "finish", skip=hidden))
        for start, end in ((5.75, 9.5), (14, 15)):
            parts.append(Box([x, 4, start], [x+.125, 5, end], "finish", skip=hidden))
        parts.append(Box([x, 4, 9.5], [x+.125, 5, 14], "appliance_vent",
                         fit=(side,), skip=tuple(d for d in FACES if d != side)))
    return parts


def bath_bottle(x, y, z, tex, h=2.375):
    """Small pump flask, footprint 1.5 square."""
    return [
        Box([x,y,z], [x+1.5,y+h,z+1.5], tex, fit=FACES, skip=("down",)),
        Box([x+.375,y+h,z+.375], [x+1.125,y+h+.375,z+1.125], "brass", skip=("down",)),
        Box([x+.5,y+h+.375,z+.125], [x+1,y+h+.75,z+1], "black"),
    ]


def mixer(x, y, z):
    """Tap spout and independent hot and cold valves centred on the rear ledge."""
    out = [
        Box([x-1.125,y,z-1], [x+1.125,y+.5,z+1], "satin_steel", skip=("down",)),
        Box([x-.625,y+.5,z-.625], [x+.625,y+3.5,z+.625], "satin_steel", skip=("down",)),
        Box([x-.625,y+2.5,z-3.75], [x+.625,y+3.5,z-.625], "satin_steel", skip=("south",)),
        Box([x-.5,y+2,z-3.625], [x+.5,y+2.5,z-2.625], "black", skip=("up",)),
    ]
    for dx, mark in ((-3,"blue_cover"),(3,"red_cover")):
        u = x+dx
        out.append(Box([u-.75,y,z-.75], [u+.75,y+.75,z+.75], "satin_steel", skip=("down",)))
        out.append(Box([u-.625,y+.75,z-.625], [u+.625,y+1.125,z+.625], mark, skip=("up","down")))
        out.append(Box([u-.875,y+1.125,z-.625], [u+.875,y+1.625,z+.625], "satin_steel"))
    return out


def toilet():
    # Keep the seat at y=8, the same height as SeatEntity.
    return [
        Box([4.75,0,4], [11.25,.875,14], "bath_enamel"),
        Box([5.375,.875,5], [10.625,3.75,13.25], "bath_enamel", skip=("up","down")),
        Box([4.375,3.75,3.25], [11.625,5,13.625], "bath_enamel", skip=("up",)),
        Box([3.5,5,2.5], [12.5,6.875,12], "bath_enamel"),
        Box([4.5,5.375,1.875], [11.5,6.875,2.5], "bath_enamel", skip=("south",)),
        Box([4,6.875,2.5], [12,7.25,11.75], "steel", skip=("up","down")),
        Box([3.5,7.25,2.5], [12.5,8,11.625], "porcelain"),
        Box([4.5,7.25,1.5], [11.5,8,2.5], "porcelain", skip=("south",)),
        Box([5,5,12], [11,7.25,14.875], "bath_enamel", skip=("up","north")),
        Box([3.25,7.25,12], [12.75,14.375,16], "bath_enamel", skip=("up",)),
        Box([3.25,14.375,12], [12.75,14.625,16], "steel", skip=("up","down")),
        Box([2.75,14.625,12], [13.25,15.625,16], "bath_enamel"),
        Box([6.625,15.625,13], [9.375,15.75,15], "black", skip=("down",)),
        Box([6.75,15.75,13.125], [8,16,14.875], "satin_steel", skip=("down",)),
        Box([8.125,15.75,13.125], [9.25,16,14.875], "satin_steel", skip=("down",)),
        Box([6.875,8.5,11.875], [9.125,8.875,12], "brass", skip=("south",)),
    ] + [Box([x,7.25,11.625], [x+1,8,12], "satin_steel", skip=("north","south")) for x in (4.75,10.25)]


def bathroom_sink():
    # The water is below the rim. Keep the spout and the valves within the block.
    out = [
        Box([4.75,0,7.25], [11.25,1,14.5], "bath_enamel"),
        Box([5.5,1,8], [10.5,7.625,14], "bath_enamel", skip=("down","up")),
        Box([4.25,7.625,6.25], [11.75,8.625,15.25], "bath_enamel", skip=("up",)),
        Box([2.5,8.625,4.5], [13.5,9.75,16], "bath_enamel", {"up":"porcelain_drain"}, fit=("up",)),
        Box([2,9.75,4], [14,12.5,5.5], "bath_enamel"),
        Box([2,9.75,13], [14,12.5,16], "bath_enamel"),
        Box([2,9.75,5.5], [3.5,12.5,13], "bath_enamel", skip=("north","south")),
        Box([12.5,9.75,5.5], [14,12.5,13], "bath_enamel", skip=("north","south")),
        Box([3.5,10.375,5.5], [12.5,10.625,13], "bath_water", uv={"up":[6,2,14,14]},
            skip=("down","north","south","west","east")),
    ]
    return out + mixer(8,12.5,14.25)


def bathtub():
    """Two blocks wide. A single projected water surface and mosaic band span the joint."""
    out = [
        Box([.875,0,.875], [31.125,1.375,15.125], "black", skip=("up",)),
        Box([.375,1.375,.375], [31.625,2.375,15.625], "bath_enamel",
            {"up":"porcelain_drain"}, fit=("up",)),
        Box([.375,2.375,.375], [31.625,7.5,1.75], "bath_enamel", skip=("down","up")),
        Box([.375,7.5,.375], [31.625,8.75,1.75], "bath_enamel",
            {"north":"spa_mosaic"}, fit=("north",), skip=("up","down")),
        Box([.375,2.375,13], [31.625,8.75,15.625], "bath_enamel", skip=("up","down")),
        Box([0,8.75,0], [32,10,1.75], "bath_enamel"),
        Box([0,8.75,13], [32,10,16], "bath_enamel"),
        Box([1.75,7.875,1.75], [30.25,8.125,13], "bath_water", fit=("up",),
            skip=("down","north","south","west","east")),
    ]
    for x, u in ((.375,0),(30.25,30.25)):
        out.append(Box([x,2.375,1.75], [x+1.375,8.75,13], "bath_enamel", skip=("up","down","north","south")))
        out.append(Box([u,8.75,1.75], [u+1.75,10,13], "bath_enamel", skip=("north","south")))
    for x in (3.125,4.875,6.625):
        out.append(Box([x,10,.5], [x+1.625,10.625,15.5], "tray_oak", grain="z"))
    out += bath_bottle(4.125,10.625,10,"soap_bottle")
    out += [
        Box([4.125,10.625,3.5], [7,11,7], "bath_enamel", skip=("down",)),
        Box([4.625,11,4.125], [6.5,11.625,6.375], "rose_soap", skip=("down",)),
    ]
    return out + mixer(25.5,10,14.375)


def shower(opened=False):
    """Fixed sides and two folding door leaves. Keep a 12-unit clear passage when open."""
    out = [
        Box([0,0,0], [16,1,16], "bath_enamel", {"up":"porcelain_drain"}, fit=("up",)),
        Box([0,1,15], [16,31.5,16], "bath_enamel", {"north":"shower_tiles"},
            fit=("north",), skip=("down",)),
        Box([0,30.5,0], [16,31.5,1.5], "black"),
        Box([0,1,0], [16,1.25,1.5], "steel", skip=("down",)),
        # Rain shower head, vertical riser and a thermostatic mixer.
        Box([7.5,14,14], [8.5,30.875,15], "satin_steel", skip=("south","down")),
        Box([7.5,30.25,10], [8.5,30.875,14], "satin_steel", skip=("south","north")),
        Box([5,29.875,4], [11,30.875,10], "satin_steel", {"down":"rain_plate"}, fit=("down",)),
        Box([5.5,12.5,13.25], [10.5,14,15], "satin_steel", skip=("south",)),
        Box([5.125,12.5,13.25], [5.5,14,15], "blue_cover", skip=("east","south")),
        Box([10.5,12.5,13.25], [10.875,14,15], "red_cover", skip=("west","south")),
        Box([11,17.625,11.75], [15,18.25,15], "black", skip=("south",)),
    ]
    out += bath_bottle(11.25,18.25,12.75,"amber_flask",2.5)
    out += bath_bottle(13.125,18.25,12.75,"soap_bottle",2)
    for flip in (False,True):
        def piece(x0, x1, y0, y1, z0, z1, slot, **kwargs):
            lo,hi = (16-x1,16-x0) if flip else (x0,x1)
            out.append(Box([lo,y0,z0], [hi,y1,z1], slot, **kwargs))

        # Black posts frame the two side panels. Edge faces of glass are buried in the frame.
        piece(0,1,1.25,30.5,0,1.5,"black",skip=("up","down"))
        piece(0,1,1,30.5,14,15,"black",skip=("up","down","south"))
        piece(0,1,30.5,31.5,1.5,15,"black",skip=("north","south"))
        piece(0,1,1,1.25,1.5,14,"black",skip=("down","south"))
        piece(.125,.5,1.25,30.5,1.5,14,"shower_glass",fit=("west","east"),
              skip=("up","down","north","south"))
        if opened:
            piece(1,1.375,1.25,30.5,1,7.625,"shower_glass",fit=("west","east"),
                  skip=("up","down","south","north"))
            piece(1,1.5,1.25,30.5,.5,1,"black",skip=("up","down"))
            piece(1,1.5,1.25,30.5,7.625,8,"black")
            for y in (11,17):
                piece(1.375,1.625,y,y+.625,6.375,7,"black")
            piece(1.625,2,11,17.625,6.375,7,"brass")
        else:
            piece(1,7.625,1.25,30.5,1,1.375,"shower_glass",fit=("north","south"),
                  skip=("up","down","west","east"))
            piece(7.625,8,1.25,30.5,.875,1.5,"black",skip=("up","down"))
            for y in (11,17):
                piece(6.375,7,y,y+.625,.625,1,"black",skip=("north","south"))
            piece(6.375,7,11,17.625,.125,.625,"brass")
    return out


def bathroom_mirror():
    # The frame and shelf are independent from the kitchen and vanity mirrors.
    return [
        Box([2,1,12.75], [14,2,16], "walnut"),
        Box([2,2,15.25], [14,14,16], "black"),
        Box([2.625,2.625,14.875], [13.375,13.375,15.25], "silver_mirror",
            fit=("north",), skip=("south","west","east","up","down")),
        Box([2,2,14.5], [2.625,14,15.25], "brass", skip=("south","down")),
        Box([13.375,2,14.5], [14,14,15.25], "brass", skip=("south","down")),
        Box([2.625,2,14.5], [13.375,2.625,15.25], "brass", skip=("west","east","down","south")),
        Box([2.625,13.375,14.5], [13.375,14,15.25], "brass", skip=("west","east","south")),
    ] + bath_bottle(2.75,2,12.875,"amber_flask",1.875) + bath_bottle(4.625,2,12.875,"soap_bottle",1.375)


def washing_machine():
    out = [
        Box([.5,0,2], [15.5,.875,15.5], "black", skip=("up",)),
        Box([0,.875,1.625], [16,12.125,16], "bath_enamel", skip=("up",)),
        Box([0,12.125,1.625], [16,15.125,16], "steel", {"north":"black"}, skip=("up","down")),
        Box([0,15.125,1.25], [16,16,16], "bath_enamel"),
        Box([10.625,12.375,1.25], [15.75,14.875,1.625], "bath_enamel", skip=("south",)),
        Box([11.375,13,1.125], [15,13.5,1.25], "steel", skip=("south",)),
        Box([7,12.25,.875], [9.75,15,1.625], "black", {"north":"appliance_dial"},
            fit=("north",), skip=("south",)),
        Box([.5,12.375,1.375], [6.25,14.875,1.625], "black", {"north":"laundry_display"},
            fit=("north",), skip=("south",)),
        Box([.625,1.375,1.5], [2.625,3.375,1.625], "steel", skip=("south",)),
        Box([.875,1.625,1.375], [2.375,3.125,1.5], "bath_enamel", skip=("south",)),
        Box([12.875,1.375,1.5], [15.5,2,1.625], "black", {"north":"appliance_vent"},
            fit=("north",), skip=("south",)),
    ]
    # A stepped circular door. The rim and the clothes share one texture projection.
    for y0,y1,inset in ((0,1.25,2.5),(1.25,2.5,1.25),(2.5,7.5,0),(7.5,8.75,1.25),(8.75,10,2.5)):
        uv = [inset*1.6,16-y1*1.6,16-inset*1.6,16-y0*1.6]
        out.append(Box([3+inset,1.5+y0,.5], [13-inset,1.5+y1,1.625], "steel",
                       {"north":"laundry_porthole"}, uv={"north":uv}, skip=("south",)))
    return out


def tv(on):
    """Thin surround and a single centered pedestal. Both power states share all dimensions."""
    boxes = [
        # The plinth has one continuous footprint and a recessed black underside.
        Box([4, 0, 5.75], [12, .1875, 10.25], "black", skip=("up",)),
        Box([3.75, .1875, 5.5], [12.25, .5, 10.5], "finish"),
        Box([6.875, .5, 7.5], [9.125, 2.5, 9], "finish", skip=("down",)),
        Box([6.875, 2.5, 8.5], [9.125, 3.75, 9], "finish", skip=("north", "down", "up")),
        # A quarter-pixel bezel, flush screen and a single small light at the right.
        Box([0, 2.5, 7.625], [16, 12, 8.5], "finish", skip=("north",)),
        Box([0, 2.5, 7.375], [16, 3, 7.625], "finish", skip=("south", "up")),
        Box([0, 11.75, 7.375], [16, 12, 7.625], "finish", skip=("south", "down")),
        Box([.25, 3, 7.375], [15.75, 11.75, 7.625], "tv_on" if on else "tv_standby",
            fit=("north",), glow=("north",) if on else (),
            skip=("south", "up", "down", "east", "west")),
        Box([1, 2.6875, 7.3125], [1.375, 2.875, 7.375], "status_on" if on else "status_off",
            glow=("north",) if on else (), skip=("south",)),
        Box([3.125, 3.75, 8.5], [12.875, 9.5, 9.25], "black",
            faces={"south": "tv_rear"}, fit=("south",), skip=("north",)),
    ]
    for x, inner in ((0, "east"), (15.75, "west")):
        boxes.append(Box([x, 3, 7.375], [x+.25, 11.75, 7.625], "finish",
                         skip=("south", "up", "down", inner)))
    return boxes


def computer(on):
    light = ("north",) if on else ()
    # Compact tower, two inset fans, vented side and feet.
    boxes = [
        Box([.5, 0, 7.5], [3.5, .375, 14.5], "rubber"),
        Box([.25, .375, 7.25], [3.75, 10.5, 15], "finish"),
        Box([.625, .875, 7], [3.375, 10, 7.25], "black",
            faces={"north": "case_active" if on else "case_idle"}, glow=light, uv={"north": [0, 0, 16, 10]}),
        Box([.125, 1, 8], [.25, 6, 13], "office_vents", fit=("west",)),
        Box([3.75, 1, 8], [3.875, 6, 13], "office_vents", fit=("east",)),
        # Display, thin surround and adjustable brushed-metal stand.
        Box([7, 0, 8], [13, .375, 14], "finish"),
        Box([8.875, .375, 11], [10.875, 3, 12], "satin_steel"),
        Box([4, 3, 10.25], [15.75, 10.5, 11.25], "finish"),
        Box([4.25, 3.625, 10.125], [15.5, 10.25, 10.25], "black"),
        Box([4.5, 3.875, 10], [15.25, 10, 10.125], "black",
            faces={"north": "city_desktop" if on else "office_standby"}, glow=light,
            uv={"north": [0, 0, 16, 16] if on else [0, 0, 12, 14]}),
        Box([4.625, 3.25, 10.125], [5.25, 3.5, 10.25], "status_on" if on else "rubber", glow=light),
        Box([7.5, 4, 11.25], [12.25, 8, 12], "black", faces={"south": "office_vents"}, fit=("south",)),
        # Both peripherals rest on a stitched desk mat.
        Box([.5, 0, 1], [15.5, .125, 7], "desk_mat", fit=("up",)),
        Box([4.5, .125, 1.75], [15, .5, 6.25], "finish"),
        Box([4.75, .5, 2], [14.75, .625, 6], "black"),
        Box([1.5, .125, 2.5], [3.5, .5, 5.75], "black"),
        Box([1.625, .5, 2.625], [3.375, 1, 4], "finish"),
        Box([1.625, .5, 4], [2.375, .875, 5.625], "finish"),
        Box([2.625, .5, 4], [3.375, .875, 5.625], "finish"),
        Box([2.375, .5, 4.25], [2.625, 1.125, 5], "satin_steel"),
    ]
    for row in range(4):
        z = 2 + row
        boxes.append(Box([4.75, .625, z], [14.75, .875, z+.875], "black",
                         faces={"up": "office_keys"}, uv={"up": [0, row*4, 16, row*4+4]}))
    return boxes


def bulb(f, t, on):
    return Box(f, t, "glow" if on else "bulb_off", glow=FACES if on else ())


def pleated_shade(y, width, height, on):
    """Linen on the outside, a warm diffuser visible from below and a thin brass top ring."""
    lo, hi = 8-width/2, 8+width/2
    sides = ("north", "south", "west", "east")
    faces = {"down":"glow" if on else "bulb_off", "up":"brass"}
    return [
        Box([lo,y,lo], [hi,y+height-.5,hi], "fabric", faces, fit=FACES,
            glow=sides+("down",) if on else ()),
        Box([lo+.375,y+height-.5,lo+.375], [hi-.375,y+height,hi-.375],
            "brass", {"up":"glow" if on else "bulb_off"}, fit=("up",),
            glow=("up",) if on else (), skip=("down",)),
    ]


def floor_lamp(on):
    return [
        Box([4.75,0,4.75], [11.25,.875,11.25], "black"),
        Box([5.375,.875,5.375], [10.625,1.25,10.625], "brass", skip=("down",)),
        Box([6.875,1.25,6.875], [9.125,2.25,9.125], "black", skip=("down",)),
        Box([7.375,2.25,7.375], [8.625,9.25,8.625], "walnut", grain="y", skip=("down","up")),
        Box([7.125,9.25,7.125], [8.875,10.375,8.875], "brass", skip=("up",)),
        Box([5.5,7.75,6], [5.75,10.375,6.25], "brass", skip=("up","down")),
        Box([5.25,7,5.75], [6,7.75,6.5], "walnut"),
    ] + pleated_shade(10.375,8,5.625,on)


def table_lamp(on):
    sides = ("north", "south", "west", "east")
    return [
        Box([5.875,0,5.875], [10.125,.5,10.125], "brass"),
        Box([6.25,.5,6.25], [9.75,1,9.75], "porcelain", skip=("up","down")),
        Box([5.875,1,5.875], [10.125,3.375,10.125], "ceramic_glaze", fit=sides),
        Box([6.5,3.375,6.5], [9.5,4,9.5], "porcelain", skip=("down",)),
        Box([7,4,7], [9,4.375,9], "brass", skip=("down",)),
        Box([7.5,4.375,7.5], [8.5,5.5,8.5], "black", skip=("up","down")),
    ] + pleated_shade(5.5,7,4.5,on)


def ceiling_lamp(on):
    return [
        Box([6, 15, 6], [10, 16, 10], "finish"), Box([7.5, 11, 7.5], [8.5, 15, 8.5], "chrome"),
        Box([4, 9, 4], [12, 11, 12], "finish"),
        Box([3, 7, 3], [13, 9, 3.75], "finish"), Box([3, 7, 12.25], [13, 9, 13], "finish"),
        Box([3, 7, 3.75], [3.75, 9, 12.25], "finish"), Box([12.25, 7, 3.75], [13, 9, 12.25], "finish"),
        bulb([6, 7.5, 6], [10, 9, 10], on),
    ]


def wall_lamp(on):
    return [
        Box([6, 4, 15], [10, 10, 16], "finish"), Box([7.25, 6, 11], [8.75, 7.5, 15], "finish"),
        Box([5.5, 7, 9], [10.5, 12, 9.5], "finish"), Box([5.5, 7, 13.5], [10.5, 12, 14], "finish"),
        Box([5.5, 7, 9.5], [6, 12, 13.5], "finish"), Box([10, 7, 9.5], [10.5, 12, 13.5], "finish"),
        bulb([6.75, 7.5, 10.25], [9.25, 10, 12.75], on),
    ]


def rug():
    return [
        Box([0, 0, 0], [16, 1, 16], "fabric"),
        Box([0.5, 1, 0.5], [15.5, 1.1, 1.5], "rug_border", skip=("down",)), Box([0.5, 1, 14.5], [15.5, 1.1, 15.5], "rug_border", skip=("down",)),
        Box([0.5, 1, 1.5], [1.5, 1.1, 14.5], "rug_border", skip=("down",)), Box([14.5, 1, 1.5], [15.5, 1.1, 14.5], "rug_border", skip=("down",)),
    ]


def curtains(open_):
    boxes = [Box([0, 15, 13.5], [16, 16, 14.5], "chrome")]
    if open_:
        for x1 in (0, 12.5):
            boxes += [Box([x1, 0, 12.5], [x1 + 3.5, 15, 15.5], "fabric"), Box([x1 + 0.75, 4, 12], [x1 + 2.75, 5, 16], "fabric")]
    else:
        for i in range(4):
            z = 13 if i % 2 == 0 else 14
            boxes.append(Box([i * 4, 0, z], [i * 4 + 4, 15, z + 1], "fabric"))
    return boxes


def plant():
    return [
        Box([4, 0, 4], [12, 6, 12], "pot"),
        Box([5, 5.5, 5], [11, 5.75, 11], "soil", skip=("down", "north", "south", "east", "west")),
        Box([0.8, 5, 8], [15.2, 21, 8], "plant", skip=("up", "down", "east", "west"), fit=("north", "south"), rot=("y", 45, [8, 8, 8])),
        Box([8, 5, 0.8], [8, 21, 15.2], "plant", skip=("up", "down", "north", "south"), fit=("east", "west"), rot=("y", 45, [8, 8, 8])),
    ]


def painting():
    return [
        Box([1, 1, 15], [15, 15, 16], "frame"),
        Box([2, 2, 14.75], [14, 14, 15], "art", fit=("north",), skip=("down", "up", "east", "west", "south")),
    ]


def wall_clock():
    return [Box([3.5, 3.5, 15], [12.5, 12.5, 16], "dark"), Box([4, 4, 14.75], [12, 12, 15], "clock", fit=("north",))]


def office_desk():
    boxes = [
        Box([0, 14.5, 0], [16, 16, 16], "finish"),
        Box([0, 14, 0], [16, 14.5, 16], "black"),
        Box([.5, 0, 1], [1.75, .5, 15], "rubber"),
        Box([.5, .5, 1], [1.75, 1.5, 15], "satin_steel"),
        Box([.5, 1.5, 1], [1.75, 14, 2.25], "satin_steel"),
        Box([.5, 1.5, 13.75], [1.75, 14, 15], "satin_steel"),
        Box([1.75, 7, 14], [10, 14, 15], "seat_mesh", fit=("north", "south")),
        Box([10.375, 0, 1.375], [15.125, 1, 15.125], "black"),
        Box([10, 1, 1], [15.5, 14, 15.5], "finish"),
        Box([10.25, 1.25, .875], [15.25, 13.75, 1], "black"),
    ]
    for y, h in ((1.5, 5.75), (7.5, 3), (10.75, 2.75)):
        boxes.append(Box([10.375, y, .375], [15.125, y+h, .875], "finish"))
        boxes.append(Box([11.25, y+h-.875, .125], [14.25, y+h-.375, .375], "satin_steel"))
        boxes.append(Box([11.25, y+h-.375, 0], [14.25, y+h-.25, .375], "black"))
    return boxes


def filing_cabinet():
    boxes = [
        Box([2.375, 0, 1.25], [13.625, .5, 15.75], "black"),
        Box([2, .5, 1.25], [14, 15.5, 16], "finish"),
        Box([2, 15.5, .5], [14, 16, 16], "finish"),
        Box([2.25, .75, 1], [13.75, 15.5, 1.25], "black"),
    ]
    for index, y in enumerate((10.75, 5.875, 1)):
        lo, hi = 4*index, 4*(index+1)
        boxes.extend([Box([2.5, y, .5], [13.5, y+4.5, 1], "finish"),
                      Box([5, y+2.25, .25], [11, y+3.875, .5], "black",
                          faces={"north": "index_cards"}, uv={"north": [0, lo, 16, hi]}),
                      Box([5.75, y+1, .25], [10.25, y+1.75, .5], "black"),
                      Box([5.75, y+1.5, 0], [10.25, y+2, .25], "satin_steel")])
    return boxes


def water_cooler():
    return [
        Box([4, 0, 4], [12, 10, 12], "porcelain"),
        Box([6, 6, 3.5], [7, 7.5, 4], "chrome"), Box([9, 6, 3.5], [10, 7.5, 4], "chrome"),
        Box([5, 4, 3], [11, 4.5, 4], "black"),
        Box([5, 10, 5], [11, 16, 11], "jug"),
    ]


def whiteboard():
    return [
        Box([0, 2, 15], [16, 15, 16], "chrome"),
        Box([0.75, 2.75, 14.75], [15.25, 14.25, 15], "board", fit=("north",)),
        Box([2, 2, 13.5], [14, 2.75, 15], "chrome"),
    ]


def printer():
    return [
        Box([1.5, 0, 4.5], [14.5, .5, 13.5], "rubber"),
        Box([1, .5, 4], [15, 2, 14], "bath_enamel"),
        Box([1.5, .75, 3.75], [14.5, 1.75, 4], "satin_steel"),
        Box([1.125, 2, 4.25], [14.875, 3.75, 14], "black"),
        Box([1, 2, 4], [3, 3.75, 4.25], "bath_enamel"),
        Box([13, 2, 4], [15, 3.75, 4.25], "bath_enamel"),
        Box([1, 3.75, 4], [15, 6.25, 14], "bath_enamel"),
        Box([1.75, 4.25, 3.75], [8.75, 5.875, 4], "black",
            faces={"north": "office_controls"}, uv={"north": [0, 0, 16, 8]}),
        Box([1.5, 6.25, 4.5], [14.5, 6.5, 11], "black"),
        Box([1.5, 6.5, 4.5], [14.5, 7, 11], "bath_enamel"),
        # Rear feed guide and paper. The printed chart faces the user on the output tray.
        Box([3, 6.25, 12], [13, 9.5, 13], "satin_steel"),
        Box([3.75, 6.25, 11.5], [12.25, 11, 12], "paper"),
        Box([3, 2, .5], [13, 2.375, 4.25], "black"),
        Box([3.75, 2.375, .75], [12.25, 2.5, 4.25], "paper",
            faces={"up": "office_report"}, fit=("up",)),
    ]


def cubicle_partition():
    return [Box([0, 0, 7], [16, 15, 9], "fabric"), Box([0, 15, 6.75], [16, 16, 9.25], "chrome")]


def market_pack(f, t, index, texture, *, lit=False):
    """Match the front, folded seals and side bands to one column of the grocery atlas."""
    u = 4*index
    return Box(f, t, texture, uv={
        "north": [u, 0, u+4, 12], "south": [u, 0, u+4, 12],
        "west": [u, 0, u+.5, 12], "east": [u+3.5, 0, u+4, 12],
        "up": [u, 12, u+4, 16], "down": [u, 12, u+4, 16],
    }, glow=("north",) if lit else (), skip=("down",))


def market_ticket(x, y, z, width, index, texture="prices"):
    u, v = 8*(index % 2), 8*(index//2)
    return Box([x, y, z], [x+width, y+1, z+.125], "black", faces={"north": texture},
               uv={"north": [u, v, u+8, v+8]}, skip=("south",))


def shop_pane(f, t, side):
    # One outward face per pane keeps glass edges from doubling the highlights.
    return Box(f, t, "store_glass", fit=(side,), skip=set(FACES)-{side})


def display_shelf():
    # The shelves can be stacked. A solid, flush top supports the next module.
    boxes = [
        Box([0, 0, 3], [16, .5, 16], "black"),
        Box([0, .5, 15], [16, 15.375, 16], "wood"),
        Box([0, 15.375, 3], [16, 16, 16], "wood"),
        Box([0, 15.375, 2.75], [16, 16, 3], "satin_steel"),
    ]
    for x in (0, 15.25):
        boxes.append(Box([x, .5, 3], [x+.75, 15.375, 15], "wood", grain="y"))
    for row, y in enumerate((.5, 7.75)):
        boxes.append(Box([.75, y, 2.5], [15.25, y+1.25, 15], "wood"))
        boxes.append(Box([.75, y, 2.125], [15.25, y+1.25, 2.5], "black"))
        for group in range(2):
            idx = row*2+group
            boxes.append(market_ticket(4.5+7*group-2, y+.125, 2, 4, idx))
            for col in range(2):
                x = 1.125 + 7*group + 3.375*col
                front = 3.5 + .375*((col + row) % 2)
                top = y + (6.25 if idx in (0, 3) else 5.625)
                boxes.append(market_pack([x, y+1.25, front], [x+3, top, front+3.75], idx, "stock"))
                # The back row is visible from above, even on an end cap.
                boxes.append(market_pack([x, y+1.25, 9.5], [x+3, top, 13.25], idx, "stock"))
    return boxes


def cash_register():
    # Front faces the cashier. The smaller total display faces the customer.
    return [
        Box([1.5, 0, 3], [14.5, .5, 13.5], "rubber"),
        Box([1, .5, 2.75], [15, 2.75, 14], "black"),
        Box([1.375, .875, 2.5], [14.625, 2.375, 2.75], "satin_steel"),
        Box([6.125, 1.5, 2], [9.875, 2, 2.5], "black"),
        Box([2.5, 1.375, 2.375], [3, 1.875, 2.5], "black"),
        Box([1, 2.75, 2.75], [15, 3, 14], "steel"),
        Box([5.75, 3, 3.25], [14.5, 3.875, 9.75], "black"),
        Box([6.125, 3.875, 3.625], [14.125, 4.25, 8.625], "rubber",
            faces={"up": "register_keys"}, fit=("up",)),
        Box([6, 3.875, 8.875], [14.25, 4.5, 9.5], "satin_steel"),
        # Receipt printer, tear bar and paper.
        Box([1.5, 3, 4], [5.375, 5, 9.5], "black"),
        Box([1.625, 4, 3.875], [5.25, 4.5, 4], "steel"),
        Box([1.875, 5, 6], [5, 5.25, 7], "rubber"),
        Box([2.125, 5.25, 6.5], [4.75, 8.375, 6.625], "paper", faces={"north": "receipt"}, fit=("north",)),
        Box([2, 5, 4.5], [2.75, 5.125, 5], "status_on"),
        # A bracket carries the two screens, leaving space below the customer display.
        Box([7, 3, 10.625], [10, 5.375, 12.5], "black"),
        Box([3.25, 5.375, 10.25], [13.75, 11, 11.625], "black"),
        Box([3.625, 5.75, 10], [13.375, 10.625, 10.25], "register_display",
            fit=("north",), glow=("north",), skip=("south", "up", "down", "east", "west")),
        Box([6.25, 6, 11.625], [10.75, 8.875, 12.25], "satin_steel"),
        Box([4.375, 7, 12.25], [12.625, 9.75, 13.25], "black"),
        Box([4.75, 7.375, 13.25], [12.25, 9.375, 13.5], "led_total",
            fit=("south",), glow=("south",), skip=("north", "up", "down", "east", "west")),
    ]


def clothes_rack():
    return [
        Box([0.75, 0, 7.25], [2.25, 15, 8.75], "chrome"),
        Box([13.75, 0, 7.25], [15.25, 15, 8.75], "chrome"),
        Box([0, 0, 5], [3, 0.75, 11], "chrome"), Box([13, 0, 5], [16, 0.75, 11], "chrome"),
        Box([0.75, 15, 7.25], [15.25, 16, 8.75], "chrome"),
        Box([2.5, 3, 5.5], [13.5, 15, 10.5], "clothes", faces={"up": None, "down": None}, fit=("north", "south")),
    ]


def display_case():
    boxes = [
        Box([.5, 0, .5], [15.5, .625, 15.5], "black"),
        Box([0, .625, 1], [16, 5.875, 16], "walnut"),
        Box([0, 5.875, 0], [16, 6.5, 16], "brass"),
        Box([0, 6.5, 0], [16, 7, 16], "porcelain"),
        Box([0, 7, 15.25], [16, 15.5, 16], "walnut"),
        Box([0, 15.5, 0], [16, 16, .75], "brass"),
        Box([0, 15.5, 15.25], [16, 16, 16], "brass"),
        shop_pane([.75, 15.75, .75], [15.25, 16, 15.25], "up"),
        shop_pane([.75, 7, 0], [15.25, 15.5, .25], "north"),
        Box([1, 7, 2], [15, 7.5, 13.75], "satin_steel"),
        Box([1.375, 7.5, 8.25], [14.625, 9.75, 13.5], "walnut"),
    ]
    for x in range(10):
        boxes.append(Box([x*1.625, .625, .375], [x*1.625+1.375, 5.875, 1], "tray_oak", grain="y"))
    for x, side in ((0, "west"), (15.25, "east")):
        boxes.extend([Box([x, 7, 0], [x+.75, 15.5, .75], "brass"),
                      Box([x, 15.5, .75], [x+.75, 16, 15.25], "brass"),
                      shop_pane([x, 7, .75], [x+.75, 15.5, 15.25], side)])
    # Two cake stands. The pastries are part of the display, not copies of stored items.
    for x in (1.75, 6.25, 10.75):
        boxes.extend([Box([x, 7.5, 3.25], [x+3.5, 10.25, 7.25], "pastry", fit=FACES),
                      Box([x, 10.25, 3.25], [x+3.5, 10.75, 7.25], "porcelain"),
                      Box([x+1, 10.75, 4.375], [x+2.5, 12, 5.875], "finish_red"),
                      Box([x+.125, 9.75, 8.75], [x+3.375, 12.75, 13], "toast_crust"),
                      Box([x+.375, 12.75, 9.125], [x+3.125, 13.5, 12.625], "walnut"),
                      Box([x+1, 13.5, 10], [x+2.25, 14, 11.25], "porcelain")])
    return boxes


def shop_freezer():
    boxes = [
        Box([.5, 0, 1], [15.5, .5, 15.5], "black"),
        Box([0, .5, 1], [16, 7, 16], "bath_enamel"),
        Box([0, 7, 1], [16, 10.5, 2], "bath_enamel"),
        Box([0, 7, 15], [16, 10.5, 16], "bath_enamel"),
        Box([0, 7, 2], [1, 10.5, 15], "bath_enamel"),
        Box([15, 7, 2], [16, 10.5, 15], "bath_enamel"),
        Box([7.75, 7, 2], [8.25, 10.5, 15], "steel"),
        Box([0, 6.5, .625], [16, 8, 1], "chill_blue"),
        market_ticket(2, 6.75, .5, 4, 0, "prices_pantry"),
        market_ticket(10, 6.75, .5, 4, 3, "prices_pantry"),
        Box([1, 1.125, .75], [6.25, 4, 1], "office_vents", fit=("north",)),
        Box([10.25, 2.25, .75], [14.875, 3.75, 1], "cold_led", fit=("north",), glow=("north",)),
        Box([0, 10.5, 1], [16, 11.25, 2], "satin_steel"),
        Box([0, 10.5, 15], [16, 11.25, 16], "satin_steel"),
        Box([7.625, 10.5, 2], [8.375, 11.25, 15], "satin_steel"),
    ]
    for x in (0, 15):
        boxes.append(Box([x, 10.5, 2], [x+1, 11.25, 15], "satin_steel"))
    for x, index, handle in ((1, 0, 6.5), (8.375, 3, 8.75)):
        u = 4*index
        boxes.extend([shop_pane([x, 10.5, 2], [x+6.625, 11, 15], "up"),
                      Box([handle, 11, 6], [handle+.75, 12, 11], "black")])
        for z in (2.625, 8.75):
            boxes.append(Box([x+.625, 7, z], [x+6, 9.875, z+5.25], "market_pantry",
                             uv={side: [u, 0, u+4, 12] for side in FACES}))
    return boxes


def catalog_stand():
    return [
        Box([3, 0, 3], [13, 1, 13], "dark"), Box([6.5, 1, 6.5], [9.5, 11, 9.5], "dark"),
        Box([2, 11, 4], [14, 13, 14], "dark", rot=("x", -22.5, [8, 12, 9])),
        Box([2.5, 13, 4.5], [13.5, 13.25, 13.5], "catalog", fit=("up",), glow=("up",),
            skip=("down", "north", "south", "east", "west"), rot=("x", -22.5, [8, 12, 9])),
    ]


# ------------------------------------------------------------------------------------------------ geometry (added after Stage 8)
# Original models for the second furniture set: kitchen gadgets, garden pieces and a few home extras.

def toaster(on):
    """Two physically recessed slots. The raised slices keep the original height."""
    parts = [
        Box([3.75, 0, 4.75], [12.25, .5, 11.25], "black"),
        Box([4, .5, 5], [12, .75, 11], "brass", skip=("down", "up")),
        Box([4, .75, 5], [12, 5, 11], "finish", skip=("up", "down")),
        Box([4, 5, 5], [12, 5.375, 11], "chrome", skip=("down",)),
        Box([4.25, 5.375, 5.25], [5, 6, 10.75], "finish", skip=("down",)),
        Box([11, 5.375, 5.25], [11.75, 6, 10.75], "finish", skip=("down",)),
        Box([12, 1.25, 7.25], [12.25, 5, 8.75], "black", skip=("west",)),
        Box([6.75, 1.625, 4.875], [9.25, 4.125, 5], "black",
            {"north": "appliance_dial"}, fit=("north",), skip=("south",)),
        Box([5, 2.5, 4.875], [5.875, 3.125, 5], "glow" if on else "black",
            skip=("south",), glow=("north",) if on else ()),
    ]
    for z, end in ((5.25, 6), (7.5, 8.5), (10, 10.75)):
        parts.append(Box([5, 5.375, z], [11, 6, end], "finish", skip=("down", "east", "west")))
    for z in (6, 8.5):
        parts.append(Box([5, 5.375, z], [11, 5.5, z + 1.5], "toaster_heat" if on else "black",
                         skip=("down", "north", "south", "east", "west"), fit=("up",),
                         glow=("up",) if on else ()))
        if not on:
            parts.extend([
                Box([5.625, 5.5, z + .25], [10.375, 8, z + 1.25], "toast_crust",
                    {"north": "toast", "south": "toast"}, fit=("north", "south"), skip=("down",)),
                Box([6, 8, z + .25], [10, 8.5, z + 1.25], "toast_crust", skip=("down",)),
            ])
    y = 1.5 if on else 4
    parts.append(Box([12.25, y, 7.625], [12.875, y + .5, 8.375], "chrome", skip=("west", "east")))
    parts.append(Box([12.875, y - .125, 7.125], [13.5, y + .625, 8.875], "black"))
    return parts



def kitchen_drawer():
    boxes = base_case()
    for y, h in ((1.75, 4.25), (6.25, 4), (10.5, 3.25)):
        boxes.append(Box([.25, y, .75], [15.75, y+h, 1.5], "wood", skip=("south",)))
        grip = y + (h-.5)/2
        for x in (5, 10.25):
            boxes.append(Box([x, grip-.125, .375], [x+.75, grip+.625, .75], "black", skip=("south",)))
        boxes.append(Box([5, grip, 0], [11, grip+.5, .375], "brass"))
    return boxes


def range_hood(on):
    """The two diffuser panels and the status lamp change with the existing lit state."""
    boxes = [
        Box([5, 8, 11.125], [11, 16, 16], "finish", skip=("down",)),
        Box([5.5, 13, 11], [10.5, 15, 11.125], "black",
            {"north": "appliance_vent"}, fit=("north",), skip=("south",)),
        Box([4, 7.25, 9], [12, 8, 16], "finish", skip=("down",)),
        Box([3, 6.5, 7], [13, 7.25, 16], "finish", skip=("down",)),
        Box([2, 6, 5.5], [14, 6.5, 16], "finish", skip=("down",)),
        Box([1, 4, 4.5], [15, 6, 16], "finish"),
        Box([1, 3.75, 4.5], [15, 4, 16], "brass", skip=("up",)),
        Box([1.25, 3.375, 4.75], [14.75, 3.75, 15.75], "black",
            {"down": "vent"}, fit=("down",), skip=("up",)),
        Box([5, 4.375, 4.25], [11, 5.625, 4.5], "black", skip=("south",)),
    ]
    for x in (2, 11):
        boxes.append(Box([x, 3, 5.25], [x+3, 3.375, 6.75], "glow" if on else "bulb_off",
                         skip=("up",), glow=FACES if on else ()))
    for x in (5.5, 7, 8.5):
        boxes.append(Box([x, 4.75, 4], [x+.875, 5.25, 4.25], "chrome", skip=("south",)))
    boxes.append(Box([10, 4.75, 4.125], [10.5, 5.25, 4.25], "glow" if on else "black",
                     glow=("north",) if on else (), skip=("south",)))
    return boxes


def cutting_board():
    return [
        Box([2, 0, 4], [14, 1, 12], "wood"),
        Box([14, 0, 7], [15.5, 0.75, 9], "wood"),
        Box([4, 1, 9], [9.5, 1.25, 10], "chrome"),
        Box([9.5, 1, 9], [12, 1.5, 10], "black"),
    ]


def storage_jar():
    return [
        Box([4.5, 0.01, 4.5], [11.5, 6, 11.5], "jar_food", skip=("down",)),
        Box([4, 0, 4], [12, 9, 12], "glass"),
        Box([4.5, 9, 4.5], [11.5, 10.5, 11.5], "wood"),
        Box([7, 10.5, 7], [9, 11.5, 9], "wood"),
    ]


def ceiling_fan(on):
    boxes = [
        Box([7, 14, 7], [9, 16, 9], "chrome"),
        Box([6, 11.5, 6], [10, 14, 10], "black"),
        Box([10, 12.25, 6.5], [20, 12.75, 9.5], "wood"), Box([-4, 12.25, 6.5], [6, 12.75, 9.5], "wood"),
        Box([6.5, 12.25, 10], [9.5, 12.75, 20], "wood"), Box([6.5, 12.25, -4], [9.5, 12.75, 6], "wood"),
        bulb([6.5, 10, 6.5], [9.5, 11.5, 9.5], on),
    ]
    return boxes


def storage_cabinet():
    return legs(1, 2, 15, 16, 1, "dark", 1.5) + [
        Box([1, 1, 2], [15, 15.5, 16], "wood"),
        Box([0.75, 15.5, 1.5], [15.25, 16, 16], "wood"),
        Box([1.5, 1.5, 1.5], [7.85, 15, 2], "wood"), Box([8.15, 1.5, 1.5], [14.5, 15, 2], "wood"),
        handle_v(6.6, 7, 10, zf=1.5), handle_v(8.65, 7, 10, zf=1.5),
    ]


def crate():
    boxes = [Box([1, 0, 1], [15, 13, 15], "wood"), Box([1.5, 12.5, 1.5], [14.5, 13.01, 14.5], "goods",
                                                         skip=("down", "north", "south", "east", "west"))]
    for x in (0.5, 13.5):
        for z in (0.5, 13.5):
            boxes.append(Box([x, 0, z], [x + 2, 14, z + 2], "dark"))
    for y in (4, 9):
        boxes.append(Box([2.5, y, 0.5], [13.5, y + 2, 1], "dark"))
        boxes.append(Box([2.5, y, 15], [13.5, y + 2, 15.5], "dark"))
    return boxes


def recycling_bin():
    return [
        Box([3, 0, 3], [13, 13, 13], "recycle", faces={"up": None, "down": "black"}),
        Box([2.5, 13, 2.5], [13.5, 14.5, 13.5], "black"),
        Box([6, 14.5, 7.5], [10, 15, 8.5], "black"),
    ]


def door_mat():
    return [Box([1, 0, 3], [15, 0.75, 13], "door_mat", fit=("up",))]


def grill(on):
    boxes = [
        Box([3, 0, 4], [4, 7, 5], "chrome"), Box([10, 0, 4], [11, 7, 5], "chrome"),
        Box([3, 0, 11], [4, 7, 12], "chrome"), Box([10, 0, 11], [11, 7, 12], "chrome"),
        Box([3.5, 2, 5], [10.5, 2.5, 11], "chrome"),
        Box([1.5, 7, 3], [12.5, 11, 13], "finish"),
        Box([2, 10.25, 3.5], [12, 10.5, 12.5], "coals_on" if on else "coals",
            skip=("down", "north", "south", "east", "west"), glow=("up",) if on else ()),
        Box([2, 11, 3.5], [12, 11.05, 12.5], "grate", skip=("down", "north", "south", "east", "west")),
        Box([1.5, 11, 12.5], [12.5, 17, 13.5], "finish"),
        Box([12.5, 9.5, 4], [16, 10.25, 12], "dark"),
        Box([12.5, 0, 11], [13.25, 9.5, 11.75], "chrome"), Box([12.5, 0, 4.25], [13.25, 9.5, 5], "chrome"),
        Box([5, 9, 2.25], [9, 9.75, 3], "black"),
    ]
    return boxes


def cooler():
    return [
        Box([2, 0, 4], [14, 8, 12], "finish"),
        Box([1.75, 8, 3.75], [14.25, 10, 12.25], "porcelain"),
        Box([4, 10, 7.5], [5, 11, 8.5], "chrome"), Box([11, 10, 7.5], [12, 11, 8.5], "chrome"),
        Box([4, 11, 7.5], [12, 11.5, 8.5], "chrome"),
    ]


def trampoline():
    boxes = legs(0.5, 0.5, 15.5, 15.5, 4, "chrome", 1.5) + [
        Box([0, 4, 0], [16, 5.5, 2], "fabric"), Box([0, 4, 14], [16, 5.5, 16], "fabric"),
        Box([0, 4, 2], [2, 5.5, 14], "fabric"), Box([14, 4, 2], [16, 5.5, 14], "fabric"),
        Box([2, 4.5, 2], [14, 4.75, 14], "tramp_mat", faces={"north": None, "south": None, "east": None, "west": None}),
    ]
    return boxes


def parasol():
    """Two blocks high: a pole on a heavy base with a wide canopy on top."""
    return [
        Box([4, 0, 4], [12, 1.5, 12], "dark"),
        Box([7.25, 1.5, 7.25], [8.75, 31, 8.75], "chrome"),
        Box([-6, 26, -6], [22, 27, 22], "fabric"),
        Box([-2, 27, -2], [18, 28, 18], "fabric"),
        Box([2, 28, 2], [14, 29, 14], "fabric"),
        Box([6, 29, 6], [10, 30, 10], "fabric"),
    ]


def deck_chair():
    return legs(2.5, 1.5, 13.5, 12, 5, "wood", 1.5) + [
        Box([2, 5, 1], [14, 6.5, 12], "wood"),
        Box([2.5, 6.5, 1.5], [13.5, 7, 11.5], "fabric"),
        Box([2, 6, 11.5], [14, 16, 13], "wood", rot=("x", 22.5, [8, 6, 12])),
        Box([2.5, 6.5, 11], [13.5, 15.5, 11.5], "fabric", rot=("x", 22.5, [8, 6, 12])),
    ]


def towel_rack():
    return [
        Box([2, 10, 13], [14, 11, 14], "chrome"),
        Box([2, 9.5, 14], [3, 11.5, 16], "chrome"), Box([13, 9.5, 14], [14, 11.5, 16], "chrome"),
        Box([3.5, 3, 12.25], [12.5, 11.25, 12.75], "fabric"),
        Box([3.5, 5, 14], [12.5, 11.25, 14.5], "fabric"),
        Box([3.5, 11, 12.75], [12.5, 11.5, 14], "fabric"),
    ]


def laptop(on):
    # The pivot is on the rear edge so the open lid clears the keyboard.
    lid = ("x", 22.5, [8, 1, 11])
    return [
        Box([2.375, 0, 2.375], [13.625, .25, 10.5], "rubber"),
        Box([2, .25, 2], [14, .875, 11], "finish"),
        Box([2.75, .875, 5.375], [13.25, 1.125, 9.875], "black",
            faces={"up": "office_keys"}, fit=("up",)),
        Box([6, .875, 2.5], [10, .938, 4.875], "satin_steel", faces={"up": "trackpad"}, fit=("up",)),
        Box([2.5, .875, 9.875], [4, 1, 11], "satin_steel"),
        Box([12, .875, 9.875], [13.5, 1, 11], "satin_steel"),
        Box([2, 1, 10.5], [14, 8.75, 11], "finish", rot=lid),
        Box([2.25, 1.25, 10.375], [13.75, 8.625, 10.5], "black", rot=lid),
        Box([2.5, 1.625, 10.25], [13.5, 8.25, 10.375], "black",
            faces={"north": "laptop_dashboard" if on else "office_standby"},
            glow=("north",) if on else (), uv={"north": [0, 0, 12, 14]}, rot=lid),
        Box([7.875, 8.25, 10.25], [8.125, 8.5, 10.375], "satin_steel", rot=lid),
        Box([2.875, .375, 1.938], [3.5, .625, 2], "status_on" if on else "black",
            glow=("north",) if on else ()),
    ]


# ------------------------------------------------------------------------------------------------ type table

SIMPLE = {
    "armchair": (lambda: sofa("single", True), "fabric", "cutout"),
    "chair": (chair, "wood", "cutout"), "stool": (stool, "wood", "cutout"),
    "office_chair": (office_chair, "fabric", "cutout"), "bar_stool": (bar_stool, "fabric", "cutout"),
    "dining_table": (dining_table, "wood", "cutout"), "coffee_table": (coffee_table, "wood", "cutout"),
    "desk": (desk, "wood", "cutout"), "nightstand": (nightstand, "wood", "cutout"),
    "dresser": (dresser, "wood", "cutout"), "bookshelf": (bookshelf, "wood", "cutout"),
    "kitchen_counter": (kitchen_counter, "wood", "cutout"), "kitchen_cabinet": (kitchen_cabinet, "wood", "cutout"),
    "kitchen_sink": (kitchen_sink, "white", "cutout"), "stove": (stove, "finish", "cutout"),
    "microwave": (microwave, "finish", "cutout"), "toilet": (toilet, "bath_enamel", "cutout"),
    "bathroom_sink": (bathroom_sink, "bath_enamel", "translucent"), "bathroom_mirror": (bathroom_mirror, "silver_mirror", "cutout"),
    "washing_machine": (washing_machine, "bath_enamel", "cutout"), "rug": (rug, "fabric", "cutout"),
    "plant": (plant, "plant", "cutout"), "painting": (painting, "art", "cutout"), "wall_clock": (wall_clock, "dark", "cutout"),
    "office_desk": (office_desk, "finish", "cutout"), "filing_cabinet": (filing_cabinet, "finish", "cutout"),
    "water_cooler": (water_cooler, "porcelain", "translucent"), "whiteboard": (whiteboard, "board", "cutout"),
    "printer": (printer, "bath_enamel", "cutout"), "cubicle_partition": (cubicle_partition, "fabric", "cutout"),
    "display_shelf": (display_shelf, "wood", "cutout"), "cash_register": (cash_register, "black", "cutout"),
    "clothes_rack": (clothes_rack, "chrome", "cutout"), "display_case": (display_case, "walnut", "translucent"),
    "shop_freezer": (shop_freezer, "bath_enamel", "translucent"), "furniture_catalog": (catalog_stand, "dark", "cutout"),
    # added after Stage 8
    "kitchen_drawer": (kitchen_drawer, "wood", "cutout"), "cutting_board": (cutting_board, "wood", "cutout"),
    "storage_jar": (storage_jar, "wood", "translucent"), "storage_cabinet": (storage_cabinet, "wood", "cutout"),
    "crate": (crate, "wood", "cutout"), "recycling_bin": (recycling_bin, "recycle", "cutout"),
    "door_mat": (door_mat, "door_mat", "cutout"), "cooler": (cooler, "finish", "cutout"),
    "trampoline": (trampoline, "fabric", "cutout"), "deck_chair": (deck_chair, "wood", "cutout"),
    "towel_rack": (towel_rack, "fabric", "cutout"),
}
WALL = {"kitchen_cabinet", "bathroom_mirror", "painting", "wall_clock", "whiteboard", "wall_lamp", "curtains",
        "range_hood", "towel_rack"}
TOGGLE = {"tv": (tv, "finish"), "computer": (computer, "finish"), "floor_lamp": (floor_lamp, "fabric"),
          "table_lamp": (table_lamp, "fabric"), "ceiling_lamp": (ceiling_lamp, "finish"), "wall_lamp": (wall_lamp, "finish"),
          "toaster": (toaster, "finish"), "range_hood": (range_hood, "finish"), "ceiling_fan": (ceiling_fan, "wood"),
          "grill": (grill, "finish"), "laptop": (laptop, "finish")}
TALL = {"wardrobe": (wardrobe, "wood", "cutout"), "fridge": (fridge, "finish", "cutout"), "shower": (shower, "bath_enamel", "translucent"),
        "parasol": (parasol, "fabric", "cutout")}


def write_stage13():
    """Third furniture set (Stage 13), geometry in stage13_models.py."""
    import stage13_models as s13
    count = 0
    for name, (fn, particle, render) in s13.SIMPLE.items():
        write_model(name, fn(), particle, render, DISPLAY_WALL if name in s13.WALL else None)
        count += 1
    for name, (fn, particle) in s13.TOGGLE.items():
        render = s13.TOGGLE_RENDER.get(name, "cutout")
        display = DISPLAY_WALL if name in s13.WALL else None
        write_model(name, fn(False), particle, render, display)
        write_model(name + "_on", fn(True), particle, render, display)
        count += 2
    for name, (fn, particle, render) in s13.TALL.items():
        boxes = fn()
        continuous = name == "vending_machine"
        lower = clip(boxes, 1, 0, 16, 0, continuous_y=continuous)
        upper = clip(boxes, 1, 16, 32, 16, continuous_y=continuous)
        write_model(name + "_lower", lower, particle, render)
        write_model(name + "_upper", upper, particle, render)
        write_model(name + "_item", lower + [b.shifted(dy=16) for b in upper], particle, render, DISPLAY_TALL)
        count += 3
    for name, (fn, particle, render) in s13.LONG.items():
        boxes = fn()
        foot, head = clip(boxes, 0, 0, 16, 0), clip(boxes, 0, 16, 32, 16)
        write_model(name + "_foot", foot, particle, render)
        write_model(name + "_head", head, particle, render)
        write_model(name + "_item", [b.shifted(dx=-8) for b in foot] + [b.shifted(dx=8) for b in head], particle, render,
                    DISPLAY_WIDE)
        count += 3
    return count


def main():
    write_textures()
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    for old in MODEL_DIR.glob("*.json"):
        old.unlink()
    count = 0
    for name, (fn, particle, render) in SIMPLE.items():
        write_model(name, fn(), particle, render, DISPLAY_WALL if name in WALL else None)
        count += 1
    for name, (fn, particle) in TOGGLE.items():
        display = DISPLAY_WALL if name in WALL else None
        write_model(name, fn(False), particle, "cutout", display)
        write_model(name + "_on", fn(True), particle, "cutout", display)
        count += 2
    write_model("curtains", curtains(False), "fabric", "cutout", DISPLAY_WALL)
    write_model("curtains_open", curtains(True), "fabric", "cutout", DISPLAY_WALL)
    count += 2
    for shape in ("single", "left", "right", "middle"):
        write_model("sofa_" + shape, sofa(shape), "fabric")
        count += 1
    for name, (fn, particle, render) in TALL.items():
        boxes = fn()
        lower = clip(boxes, 1, 0, 16, 0, continuous_y=name in ("fridge", "wardrobe", "shower"))
        upper = clip(boxes, 1, 16, 32, 16, continuous_y=name in ("fridge", "wardrobe", "shower"))
        write_model(name + "_lower", lower, particle, render)
        write_model(name + "_upper", upper, particle, render)
        write_model(name + "_item", lower + [b.shifted(dy=16) for b in upper], particle, render, DISPLAY_TALL)
        count += 3
        if name == "shower":
            opened = shower(opened=True)
            for part, start in (("lower", 0), ("upper", 16)):
                half = clip(opened, 1, start, start+16, start, continuous_y=True)
                write_model("shower_" + part + "_open", half, particle, render)
            count += 2
    # bathtub: two blocks side by side; foot = x 0..16, head = x 16..32
    tub = bathtub()
    foot, head = clip(tub, 0, 0, 16, 0, continuous_x=True), clip(tub, 0, 16, 32, 16, continuous_x=True)
    write_model("bathtub_foot", foot, "bath_enamel", "translucent")
    write_model("bathtub_head", head, "bath_enamel", "translucent")
    write_model("bathtub_item", [b.shifted(dx=-8) for b in foot] + [b.shifted(dx=8) for b in head], "bath_enamel", "translucent", DISPLAY_WIDE)
    # bed: head = z 0..16 (north), foot = z 16..32
    bed_boxes = bed()
    bhead, bfoot = clip(bed_boxes, 2, 0, 16, 0), clip(bed_boxes, 2, 16, 32, 16)
    write_model("bed_head", bhead, "fabric")
    write_model("bed_foot", bfoot, "fabric")
    write_model("bed_item", [b.shifted(dz=-8) for b in bhead] + [b.shifted(dz=8) for b in bfoot], "fabric", "cutout", DISPLAY_WIDE)
    count += 6
    count += write_stage13()
    import cafe
    import sys
    count += cafe.generate(sys.modules[__name__])
    import medical
    count += medical.generate(sys.modules[__name__])
    import school
    count += school.generate(sys.modules[__name__])
    import police
    count += police.generate(sys.modules[__name__])
    import fire_station
    count += fire_station.generate()
    import bank
    count += bank.generate()
    import forecourt
    count += forecourt.generate()
    import hotel
    count += hotel.generate()
    import depot
    count += depot.generate()
    import rotor
    count += rotor.generate()
    import civic
    count += civic.generate()
    import estate
    count += estate.generate()
    import garden
    count += garden.generate()
    import play
    count += play.generate()
    import entry
    count += entry.generate()
    import balcony
    count += balcony.generate()
    import retail
    count += retail.generate()
    # Apply the current ATM, dispenser and public-space set after their legacy generators.
    import subprocess
    subprocess.run(['node', str(ROOT / 'tools/streets/generate.js')], check=True)
    print("wrote", count, "models to", MODEL_DIR.relative_to(ROOT))


if __name__ == "__main__":
    main()
