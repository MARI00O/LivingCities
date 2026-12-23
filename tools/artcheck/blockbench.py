"""Export Living Cities models as standalone Blockbench Java projects."""
import base64
import json
import struct
import sys
import uuid
from pathlib import Path

SRC = Path(__file__).resolve().parents[2] / "src"
ASSETS = SRC / "main/resources/assets/livingcities"
GENERATED = SRC / "generated/resources/assets/livingcities"
SIGNALS = ("traffic_light_red", "traffic_light_yellow", "traffic_light_green")
BINS = tuple(shape + color for shape in ("trash_bin", "trash_bin_half", "trash_bin_empty")
             for color in ("", "_blue", "_amber"))
COFFEE = tuple("furniture/coffee_machine_" + finish for finish in ("white", "steel", "black"))
KETTLES = tuple("furniture/kettle_" + finish for finish in ("white", "steel", "red"))
BLENDERS = tuple("furniture/blender_" + finish for finish in ("white", "black", "red"))
APPLIANCES = {
    "furniture/" + kind + "_" + finish + part: "furniture/" + kind + part
    for kind, finishes, parts in (
        ("stove", ("white", "steel", "black"), ("",)),
        ("built_in_oven", ("white", "steel", "black"), ("",)),
        ("dishwasher", ("white", "steel", "black"), ("",)),
        ("range_hood", ("white", "steel", "black"), ("", "_on")),
        ("microwave", ("white", "black"), ("",)),
        ("toaster", ("white", "steel", "black", "red"), ("", "_on")),
        ("fridge", ("white", "black", "steel"), ("_item", "_upper", "_lower")),
    )
    for finish in finishes for part in parts
}
CABINETRY = {
    "furniture/" + kind + "_" + wood: "furniture/" + kind
    for kind in ("kitchen_counter", "kitchen_drawer", "kitchen_cabinet", "kitchen_island",
                 "spice_rack", "wall_shelf")
    for wood in ("oak", "spruce", "birch", "dark_oak", "cherry", "white")
}
LOUNGE = {
    "furniture/" + kind + "_" + finish + part: "furniture/" + kind + part
    for kind, finishes, parts in (
        ("sofa", ("beige", "gray", "charcoal", "red", "blue", "green", "yellow", "pink"),
         ("_single", "_left", "_middle", "_right")),
        ("armchair", ("beige", "gray", "charcoal", "red", "blue", "green", "yellow", "pink"), ("",)),
        ("tv", ("black", "steel"), ("", "_on")),
        ("dresser", ("oak", "spruce", "birch", "dark_oak", "cherry", "white"), ("",)),
        ("tv_stand", ("oak", "spruce", "birch", "dark_oak", "cherry", "white"), ("",)),
    )
    for finish in finishes for part in parts
}
BEDROOM = {
    "furniture/" + kind + "_" + finish + part: "furniture/" + kind + part
    for kind, finishes, parts in (
        ("bed", ("beige", "gray", "charcoal", "red", "blue", "green", "yellow", "pink"),
         ("_head", "_foot", "_item")),
        ("wardrobe", ("oak", "spruce", "birch", "dark_oak", "cherry", "white"),
         ("_lower", "_upper", "_item")),
        ("nightstand", ("oak", "spruce", "birch", "dark_oak", "cherry", "white"), ("",)),
        ("table_lamp", ("beige", "charcoal", "red", "green"), ("", "_on")),
        ("floor_lamp", ("beige", "charcoal", "red", "green"), ("", "_on")),
    )
    for finish in finishes for part in parts
}
BATHROOM = (
    "furniture/bathtub_foot", "furniture/bathtub_head", "furniture/bathtub_item",
    "furniture/shower_lower", "furniture/shower_upper", "furniture/shower_item",
    "furniture/shower_lower_open", "furniture/shower_upper_open",
    "furniture/bathroom_sink", "furniture/bathroom_mirror", "furniture/toilet", "furniture/washing_machine",
)
OFFICE = {
    "furniture/" + kind + "_" + finish + part: "furniture/" + kind + part
    for kind, finishes, parts in (
        ("desk", ("oak", "spruce", "birch", "dark_oak", "cherry", "white"), ("",)),
        ("office_desk", ("white", "steel", "black"), ("",)),
        ("filing_cabinet", ("steel", "white"), ("",)),
        ("office_chair", ("charcoal", "gray", "blue", "red"), ("",)),
        ("gaming_chair", ("red", "blue", "green", "pink"), ("",)),
        ("computer", ("black", "white"), ("", "_on")),
        ("laptop", ("black", "steel", "white"), ("", "_on")),
    )
    for finish in finishes for part in parts
}
MARKET = {
    "furniture/" + kind + "_" + finish + part: "furniture/" + kind + part
    for kind, finishes, parts in (
        ("display_shelf", ("oak", "spruce", "birch", "dark_oak", "cherry", "white"), ("",)),
        ("vending_machine", ("red", "blue", "black"), ("_lower", "_upper", "_item")),
        ("gumball_machine", ("red", "blue", "green"), ("",)),
    )
    for finish in finishes for part in parts
}
MARKET_SINGLE = ("furniture/cash_register", "furniture/display_case", "furniture/shop_freezer", "furniture/shopping_cart")
POLICE = (
    "furniture/armory_locker_lower",
    "furniture/armory_locker_upper",
    "furniture/armory_locker_item",
    "furniture/patrol_locker_lower",
    "furniture/patrol_locker_upper",
    "furniture/patrol_locker_item",
    "furniture/fire_locker_lower",
    "furniture/fire_locker_upper",
    "furniture/fire_locker_item",
    "furniture/police_counter",
    "furniture/police_terminal",
    "furniture/police_terminal_on",
    "furniture/police_camera",
    "furniture/police_camera_on",
    "furniture/case_board_foot",
    "furniture/case_board_head",
    "furniture/case_board_item",
    "furniture/patrol_radio",
    "furniture/patrol_radio_on",
    "furniture/handcuffs",
    "furniture/evidence_box",
    "furniture/case_files",
)

SCHOOL = (
    "furniture/school_desk",
    "furniture/school_chair",
    "furniture/teacher_desk",
    "furniture/school_bell",
    "furniture/school_bell_on",
    "furniture/school_bag",
    "furniture/open_textbook",
    "furniture/school_locker_lower",
    "furniture/school_locker_upper",
    "furniture/school_locker_item",
    "furniture/chalkboard_foot",
    "furniture/chalkboard_head",
    "furniture/chalkboard_foot_blank",
    "furniture/chalkboard_head_blank",
    "furniture/chalkboard_item",
    "furniture/microscope",
    "furniture/microscope_on",
    "furniture/lab_glassware",
    "furniture/globe",
    "furniture/book_stack",
)
MEDICAL = (
    "furniture/hospital_bed_head",
    "furniture/hospital_bed_foot",
    "furniture/hospital_bed_item",
    "furniture/iv_stand_lower",
    "furniture/iv_stand_upper",
    "furniture/iv_stand_item",
    "furniture/pharmacy_shelf_lower",
    "furniture/pharmacy_shelf_upper",
    "furniture/pharmacy_shelf_item",
    "furniture/bedside_cabinet",
    "furniture/medical_cart",
    "furniture/pharmacy_counter",
    "furniture/medicine_case",
    "furniture/vital_monitor",
    "furniture/vital_monitor_on",
    "furniture/xray_viewer",
    "furniture/xray_viewer_on",
    "furniture/pharmacy_sign",
    "furniture/pharmacy_sign_on",
)
CAFE = ('furniture/cafe_counter', 'furniture/cafe_table', 'furniture/cafe_chair', 'furniture/cafe_booth', 'furniture/cafe_tray', 'furniture/cup_station', 'furniture/pastry_case', 'furniture/bread_case', 'furniture/cafe_menu', 'furniture/bakery_menu', 'furniture/cafe_pendant', 'furniture/cafe_pendant_on')
FIRE = tuple("furniture/fire_sign_" + part for part in ("foot","head","item")) + tuple("furniture/" + key + suffix for key in ("fire_hose", "air_pack", "fire_extinguisher", "fire_alarm", "fire_dispatch")
             for suffix in ("", "_on")) + ("furniture/fire_desk",) + tuple(
    "furniture/engine_" + part + suffix for part in ("front", "cab", "frame", "shutter", "rear", "pump")
    for suffix in ("_foot", "_head", "_item"))
BANK = tuple('furniture/' + key for key in (
    'atm_lower', 'atm_upper', 'atm_item', 'safe', 'deposit_boxes', 'bank_counter',
    'bank_sign_foot', 'bank_sign_head', 'bank_sign_item', 'bank_lamp', 'bank_lamp_on',
    'teller_window', 'teller_window_on', 'cash_counter', 'cash_counter_on'))
FORECOURT = tuple('furniture/' + key for key in (
    'fuel_pump_lower', 'fuel_pump_upper', 'fuel_pump_lower_on', 'fuel_pump_upper_on', 'fuel_pump_item',
    'service_pylon_lower', 'service_pylon_upper', 'service_pylon_item',
    'air_compressor', 'air_compressor_on', 'garage_wheel', 'garage_wheel_on', 'work_light', 'work_light_on',
    'safety_bollard', 'tool_cart', 'tool_board'))
HOTEL = tuple('furniture/' + key for key in (
    'hotel_door_lower', 'hotel_door_upper', 'hotel_door_lower_open', 'hotel_door_upper_open', 'hotel_door_item',
    'luggage_cart_lower', 'luggage_cart_upper', 'luggage_cart_item', 'hotel_sign_foot', 'hotel_sign_head',
    'hotel_sign_item', 'hotel_safe', 'hotel_desk', 'suitcase', 'hotel_bell', 'hotel_bell_on', 'quiet_sign', 'quiet_sign_on'))
DEPOT = tuple('furniture/' + key for key in (
    'pallet_jack_lower', 'pallet_jack_upper', 'pallet_jack_lower_on', 'pallet_jack_upper_on', 'pallet_jack_item',
    'cargo_rack_lower', 'cargo_rack_upper', 'cargo_rack_item', 'cargo_rack_lower_mixed', 'cargo_rack_upper_mixed',
    'depot_sign_foot', 'depot_sign_head', 'depot_sign_item', 'inbound_bin', 'dispatch_bin', 'freight_pallet',
    'roller_line', 'roller_line_on', 'dock_beacon', 'dock_beacon_on'))
ROTOR = tuple('furniture/' + key for key in (
    'hydraulic_press_lower', 'hydraulic_press_upper', 'hydraulic_press_lower_on', 'hydraulic_press_upper_on',
    'hydraulic_press_item', 'milling_machine_lower', 'milling_machine_upper', 'milling_machine_lower_on',
    'milling_machine_upper_on', 'milling_machine_item', 'tool_cabinet_lower', 'tool_cabinet_upper',
    'tool_cabinet_item', 'rotor_sign_foot', 'rotor_sign_head', 'rotor_sign_item', 'arc_welder', 'arc_welder_on',
    'factory_belt', 'factory_belt_on', 'valve_pipe', 'valve_pipe_on', 'breaker_panel', 'breaker_panel_on', 'vise_bench'))
CIVIC = tuple('furniture/' + key for key in (
    'vacancy_kiosk_lower', 'vacancy_kiosk_upper', 'vacancy_kiosk_lower_on', 'vacancy_kiosk_upper_on',
    'vacancy_kiosk_item', 'archive_cabinet_lower', 'archive_cabinet_upper', 'archive_cabinet_item',
    'civic_sign_foot', 'civic_sign_head', 'civic_sign_item', 'civic_directory', 'civic_directory_on',
    'office_stamp', 'office_stamp_on', 'service_desk', 'document_tray', 'civic_seat'))
ESTATE = tuple('furniture/' + key for key in (
    'plan_easel_lower', 'plan_easel_upper', 'plan_easel_lower_on', 'plan_easel_upper_on', 'plan_easel_item',
    'estate_sign_foot', 'estate_sign_head', 'estate_sign_item', 'house_model', 'house_model_on',
    'apartment_model', 'apartment_model_on', 'shop_model', 'shop_model_on', 'key_display', 'key_display_on',
    'agency_desk', 'lounge_chair', 'citrus_planter'))
GARDEN = tuple('furniture/' + key for key in (
    'pearl_fountain_lower', 'pearl_fountain_upper', 'pearl_fountain_lower_on', 'pearl_fountain_upper_on',
    'pearl_fountain_item', 'blossom_tree_lower', 'blossom_tree_upper', 'blossom_tree_item',
    'garden_cypress_lower', 'garden_cypress_upper', 'garden_cypress_item', 'pool_border', 'sun_border',
    'sage_trough', 'agave_urn', 'box_hedge', 'hydrangea'))
PLAY = tuple('furniture/' + key for key in (
    *(f'park_swing_{i}' for i in range(9)), 'park_swing_item', 'play_slide_foot', 'play_slide_head',
    'play_slide_item', 'pull_up_bar_lower', 'pull_up_bar_upper', 'pull_up_bar_item', 'park_stepper_lower',
    'park_stepper_upper', 'park_stepper_item', 'play_spinner', 'play_spinner_on', 'sandpit', 'spring_pony',
    'play_rubber', 'track_rubber'))
ENTRY = tuple('furniture/' + key for key in (
    'entry_panel', 'entry_panel_on', 'entry_phone', 'entry_phone_on', 'porch_light', 'porch_light_on',
    'air_unit', 'air_unit_on', 'notice_case', 'parcel_locker', 'court_brick', 'entry_tile', 'boot_grate'))
BALCONY = tuple('furniture/' + key for key in (
    'balcony_window', 'balcony_window_on', 'laundry_line', 'laundry_line_on', 'striped_awning',
    'striped_awning_on', 'balcony_rail', 'balcony_glass', 'flower_rail', 'balcony_edge',
    'rain_pipe', 'rain_hopper', 'rain_shoe'))
RETAIL_VARIANTS = {
    'furniture/' + key + '_' + variant + suffix: 'furniture/' + key + suffix
    for key,options in [('mannequin',('beige','gray','charcoal','red','blue','green','yellow','pink')),
                        ('dressing_mirror',('oak','spruce','birch','dark_oak','cherry','white'))]
    for variant in options for suffix in ('_lower','_upper','_item')
}
RETAIL = tuple('furniture/' + key for key in (
    'clothes_rack_item','sewing_machine','shop_fascia','shop_wrap','boot_display','case_tray',
    'cutting_table','packing_bags','builder_bin','harvest_crate','fitting_booth_lower_open','fitting_booth_upper_open'))
RETAIL += tuple('furniture/'+key+'_'+part for key in (
    'mannequin','dressing_mirror','tool_wall','bolt_rack','fitting_booth','pantry_rack','travel_rack')
    for part in ('lower','upper','item'))
RETAIL += tuple('furniture/'+key+'_lightbox'+ext for key in (
    'grocery','general','hardware','clothing','pharmacy','bakery','cafe','fuel','furniture','tailor')
    for ext in ('','_on'))
MODELS = (
    *RETAIL, *RETAIL_VARIANTS, *BALCONY, *ENTRY, *PLAY, *GARDEN, *ESTATE, *CIVIC, *ROTOR, *DEPOT, *HOTEL, *FORECOURT, *BANK, *FIRE, *POLICE, *SCHOOL, *MEDICAL, *CAFE, *MARKET, *MARKET_SINGLE,
    "furniture/fruit_bowl",
    "furniture/printer", *OFFICE,
    *BATHROOM,
    *BEDROOM,
    *LOUNGE,
    *CABINETRY,
    "furniture/kitchen_sink", *APPLIANCES,
    *BLENDERS,
    *KETTLES,
    *COFFEE,
    "property_board", "park_bench", "city_bench", "mailbox", "city_mailbox", "bus_stop_sign",
    "lamp_post", *SIGNALS, "street_lamp", "fire_hydrant",
    "shelter_window", "shelter_end", "shelter_timetable", "shelter_roof",
    "metal_bin", "metal_bin_half", "metal_bin_empty", *BINS,
    "furniture/chair", "furniture/dining_table", "furniture/coffee_table",
)


def load_model(name):
    if name in RETAIL_VARIANTS or name in MARKET or name in OFFICE or name in BEDROOM or name in LOUNGE or name in CABINETRY or name in APPLIANCES or name in COFFEE + KETTLES + BLENDERS:
        parent = RETAIL_VARIANTS.get(name) or MARKET.get(name) or OFFICE.get(name) or BEDROOM.get(name) or LOUNGE.get(name) or CABINETRY.get(name) or APPLIANCES.get(name, name.rsplit("_", 1)[0])
        child = json.loads((GENERATED / "models/block" / (name + ".json")).read_bytes())
        if child["parent"] != "livingcities:block/" + parent:
            raise ValueError(f"Unexpected parent for {name}: {child['parent']}")
        model = load_model(parent)
        model["textures"].update(child["textures"])
        return model
    if name in BINS and name.endswith(("_blue", "_amber")):
        child = json.loads((GENERATED / "models/block" / (name + ".json")).read_bytes())
        base = name.rsplit("_", 1)[0]
        if child["parent"] != "livingcities:block/" + base:
            raise ValueError(f"Unexpected parent for {name}: {child['parent']}")
        model = load_model(base)
        model["textures"].update(child["textures"])
        return model
    if name not in SIGNALS:
        return json.loads((ASSETS / "models/block" / (name + ".json")).read_bytes())

    # Each generated signal inherits the housing and replaces its front texture.
    child = json.loads((GENERATED / "models/block" / (name + ".json")).read_bytes())
    if child["parent"] != "livingcities:block/traffic_light":
        raise ValueError(f"Unexpected parent for {name}: {child['parent']}")
    model = load_model("traffic_light")
    model["textures"].update(child["textures"])
    return model


def project(name):
    model = load_model(name)
    stem = Path(name).stem

    def uid(s):
        return str(uuid.uuid5(uuid.NAMESPACE_URL, "livingcities/" + name + "/" + str(s)))

    textures = []
    indices = {}
    particle = model["textures"].get("particle")
    for slot, link in model["textures"].items():
        if slot == "particle":
            continue
        namespace, path = link.split(":", 1)
        png = ASSETS.parent / namespace / "textures" / (path + ".png")
        raw = png.read_bytes()
        # PNG's IHDR stores the real bitmap dimensions. Java UVs stay on a 16-unit grid.
        width, height = struct.unpack(">II", raw[16:24])
        src = base64.b64encode(raw).decode("ascii")
        indices["#" + slot] = len(textures)
        textures.append(dict(name=png.name, id=slot, folder=Path(path).parent.as_posix(),
                             namespace=namespace, visible=True, width=width, height=height,
                             uv_width=16, uv_height=16, render_mode="default",
                             particle=particle in (link, "#" + slot), mode="bitmap",
                             source="data:image/png;base64," + src, uuid=uid(slot)))

    elements = []
    for i, box in enumerate(model["elements"]):
        cube = {"name": stem + " " + str(i + 1), "uuid": uid(i), "type": "cube", "origin": [8, 8, 8],
                "box_uv": False, "from": box["from"], "to": box["to"], "faces": {}, "autouv": 0}
        if "rotation" in box:
            rotation = box["rotation"]
            cube["origin"] = rotation["origin"]
            cube["rotation"] = [rotation["angle"] if axis == rotation["axis"] else 0 for axis in "xyz"]
            cube["rescale"] = rotation.get("rescale", False)
        for face in ("north", "south", "east", "west", "up", "down"):
            data = box["faces"].get(face)
            cube["faces"][face] = (dict(data, texture=indices[data["texture"]]) if data
                                   else {"texture": None, "uv": [0, 0, 0, 0]})
        elements.append(cube)

    return dict(meta=dict(format_version="4.10", model_format="java_block", box_uv=False),
                name=stem, model_identifier=stem, parent="block/block", resolution={"width": 16, "height": 16},
                elements=elements, outliner=[b["uuid"] for b in elements], textures=textures,
                display=model.get("display", {}))


if __name__ == "__main__":
    directory = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("out/blockbench")
    directory.mkdir(parents=True, exist_ok=True)
    for name in MODELS:
        data = project(name)
        (directory / (Path(name).stem + ".bbmodel")).write_text(json.dumps(data, indent=2), encoding="utf-8")
