"""Check tabletop scale against the actual game models, without inventory or preview transforms."""
from itertools import combinations
from math import isclose
from blockbench import load_model, POLICE, FIRE, BANK, FORECOURT, HOTEL, DEPOT, ROTOR, CIVIC, ESTATE, GARDEN, PLAY, ENTRY, BALCONY, RETAIL, RETAIL_VARIANTS

# Width, height and depth in sixteenths of a block. Multi-block items have a combined display model.
SIZES = {
    "bolt_rack": (16, 30, 13.125),
    "tool_wall": (16, 30, 13.125),
    "pantry_rack": (16, 30, 13.125),
    "travel_rack": (16, 30, 13.125),
    "mannequin": (10.0, 30, 6),
    "dressing_mirror": (12, 30, 7),
    "fitting_booth": (16, 32, 16),
    "clothes_rack": (16.0, 29, 10),
    "sewing_machine": (14, 11, 10),
    "shop_wrap": (16, 16, 16),
    "cutting_table": (16, 16, 16),
    "shop_fascia": (16, 14, 3),
    "packing_bags": (14.0, 13, 11),
    "case_tray": (14, 9, 12),
    "boot_display": (16, 15.25, 14.125),
    "builder_bin": (16, 15.0, 14.125),
    "harvest_crate": (16, 14.5, 14.125),
    "fitting_booth_open": (16, 32, 16),
    "lightbox": (16, 16, 4),

    "balcony_window": (16,16,2.5),
    "laundry_line": (16,15,2.5),
    "striped_awning": (16,5,4.375),
    "striped_awning_on": (16,9.25,15.125),
    "balcony_rail": (16,16,2.5),
    "balcony_glass": (16,16,2.5),
    "flower_rail": (16,16,9.875),
    "balcony_edge": (16,8,6),
    "rain_pipe": (4.5,16,6),
    "rain_hopper": (9,16,8.5),
    "rain_shoe": (4.5,12.375,14),
    "entry_panel": (7,10.75,3.125),
    "entry_phone": (5.5,11.5,4),
    "porch_light": (13.5,7,6),
    "air_unit": (15.75,12.25,8.375),
    "air_unit_on": (15.75,12.25,8.75),
    "notice_case": (15,13,2.5),
    "parcel_locker": (14.5,15.375,11.25),
    "entry_tile": (16,16,16),
    "boot_grate": (16,16,16),
    "court_brick": (16,16,16),
    "park_swing_item": (41.5,48,11),
    "play_spinner": (15,15,15),
    "play_spinner_on": (4,3.25,4),
    "sandpit": (16,10,16),
    "spring_pony": (10.25,15.875,15.25),
    "pull_up_bar_item": (15,31,8),
    "park_stepper_item": (14.25,25.75,14),
    "play_slide_item": (31.795,15.25,14),
    "play_rubber": (16,16,16),
    "track_rubber": (16,16,16),
    "pearl_fountain_item": (16, 24.5, 16),
    "blossom_tree_item": (16, 30, 14.375),
    "garden_cypress_item": (12.5, 31.75, 12.5),
    "pool_border": (16, 16, 16),
    "sun_border": (16, 12.875, 12),
    "sage_trough": (16, 15.75, 12),
    "agave_urn": (14.25, 15.5, 14.25),
    "hydrangea": (15, 15.375, 15),
    "box_hedge": (16, 11.75, 12.5),
    "plan_easel_item": (15, 30.125, 11.75),
    "estate_sign_item": (32, 10.5, 1.625),
    "agency_desk": (16, 16, 16),
    "lounge_chair": (14, 15.625, 13.5),
    "house_model": (15, 10.625, 14.5),
    "apartment_model": (15, 15.875, 14.5),
    "shop_model": (15, 9.875, 14.5),
    "key_display": (14.5, 15.25, 9),
    "citrus_planter": (12.25, 15.875, 12.875),
    "vacancy_kiosk_item": (15, 30.75, 13),
    "archive_cabinet_item": (15.25, 30, 15),
    "civic_seat": (15, 15.75, 13.5),
    "service_desk": (16, 16, 16),
    "document_tray": (13.25, 7.25, 13.125),
    "office_stamp": (14, 11.75, 12),
    "office_stamp_on": (14, 10.5, 12),
    "civic_directory": (15, 15.25, 11),
    "civic_sign_item": (32, 10.75, 1.75),
    "hydraulic_press_item": (16, 31, 15.25),
    "milling_machine_item": (16, 28.875, 15.5),
    "arc_welder": (15.5, 15.75, 14.25),
    "factory_belt": (16, 12, 14),
    "factory_belt_on": (16, 13, 14),
    "breaker_panel": (12, 16, 7.125),
    "valve_pipe": (10, 16, 13),
    "tool_cabinet_item": (15.25, 30.125, 14.75),
    "vise_bench": (16, 16, 16),
    "rotor_sign_item": (32, 10.75, 1.875),
    "pallet_jack_item": (13, 21.25, 15.25),
    "cargo_rack_item": (16, 32, 15),
    "depot_sign_item": (32, 10, 1.875),
    "inbound_bin": (15, 15.75, 14.875),
    "dispatch_bin": (15, 16, 15),
    "freight_pallet": (15.5, 11.375, 15.5),
    "dock_beacon": (7, 6.5, 7),
    "roller_line": (16, 12, 14.625),
    "roller_line_on": (16, 15.875, 14.625),
    "hotel_door_item": (16, 32, 4.875),
    "luggage_cart_item": (15, 26, 11),
    "suitcase": (7.75, 11, 5.125),
    "hotel_safe": (13, 10, 11.75),
    "hotel_desk": (16, 16, 16),
    "hotel_bell": (6, 3.75, 6.125),
    "hotel_bell_on": (6, 3.25, 6.125),
    "quiet_sign": (12, 7.5, 1.625),
    "hotel_sign_item": (32, 11, 1.75),
    "fuel_pump_item": (16, 29, 12.625),
    "service_pylon_item": (14, 31, 8),
    "garage_wheel": (12, 10, 6),
    "garage_wheel_on": (12, 12, 6),
    "air_compressor": (14.625, 13.875, 10),
    "tool_cart": (15.25, 16, 11),
    "tool_board": (16, 14, 3),
    "safety_bollard": (6, 13, 6),
    "work_light": (12, 10.625, 8),
    "atm_item": (16, 32, 16),
    "bank_counter": (16, 16, 16),
    "safe": (14, 15, 16),
    "deposit_boxes": (16, 16, 15.375),
    "bank_lamp": (11, 9, 6.875),
    "cash_counter": (11, 8.75, 10),
    "teller_window": (16, 16, 9),
    "bank_sign_item": (32, 10, 1.875),
    "fire_extinguisher": (7, 12.5, 5.125),
    "fire_dispatch": (14.5, 11, 12),
    "air_pack": (10, 14, 9),
    "fire_hose": (14, 14, 6.125),
    "fire_alarm": (8, 14, 5),
    "fire_desk": (16, 16, 14.5),
    "fire_hydrant": (10, 14, 9),
    "school_desk": (16, 16, 14),
    "school_bag": (6.25, 7.5625, 4.125),
    "armory_locker_item": (15, 30, 12.75),
    "patrol_locker_item": (15, 30, 11.75),
    "fire_locker_item": (15, 30, 11.75),
    "police_counter": (16, 16, 16),
    "police_terminal": (12, 10, 9.25),
    "police_camera": (4, 5.75, 7.06),
    "case_board_item": (32, 14.25, 2.5),
    "patrol_radio": (3, 5.5, 3.08),
    "handcuffs": (6, .5, 2.25),
    "evidence_box": (8, 5, 6.06),
    "case_files": (6, .875, 4.875),
}

def extent(parts):
    low = tuple(min(p["from"][axis] for p in parts) for axis in range(3))
    high = tuple(max(p["to"][axis] for p in parts) for axis in range(3))
    return low, high, tuple(b-a for a,b in zip(low,high))

def check():
    for key in (*RETAIL, *RETAIL_VARIANTS, *BALCONY, *ENTRY, *PLAY, *GARDEN, *ESTATE, *CIVIC, *ROTOR, *DEPOT, *HOTEL, *FORECOURT, *BANK, *FIRE, "fire_hydrant", *POLICE, "furniture/school_bag", "furniture/school_desk"):
        name = key.rsplit("/", 1)[-1]
        parts = load_model(key)["elements"]
        low, high, size = extent(parts)
        if name.startswith("play_slide_"):
            from math import radians, cos, sin
            from itertools import product
            corners = []
            for part in parts:
                for x,y,z in product(*zip(part["from"],part["to"])):
                    if "rotation" in part:
                        r = part["rotation"]
                        assert r["axis"] == "z" and r["angle"] == 22.5
                        a = radians(r["angle"])
                        X,Y,_ = r["origin"]
                        x,y = X+(x-X)*cos(a)-(y-Y)*sin(a), Y+(x-X)*sin(a)+(y-Y)*cos(a)
                    corners.append({"from":(x,y,z),"to":(x,y,z)})
            low,high,size = extent(corners)
            if not name.endswith("_item"):
                assert low[0] >= -.68 and high[0] <= 16.58 and min(low[1:])>=0 and max(high[1:])<=16
        elif name == "park_swing_1":
            assert low[1] == -6 and high[1] == 26 and size[1] == 32
        elif not name.endswith("_item"):
            assert min(low) >= 0 and max(high) <= 16, (key, low, high)
        for a,b in combinations(parts,2):
            if "rotation" in a or "rotation" in b:
                continue
            assert not all(max(i,k)<min(j,l) for i,j,k,l in zip(a["from"],a["to"],b["from"],b["to"])), key
        if key in RETAIL or key in RETAIL_VARIANTS:
            name = RETAIL_VARIANTS.get(key,key).split("/")[-1].removesuffix("_item")
            if "_lightbox" in name:
                name="lightbox"
            if "_lower" in name:
                other=key.replace("_lower","_upper")
                upper=load_model(other)["elements"]
                combined=parts+[{side:[v[side][0],v[side][1]+16,v[side][2]] for side in ("from","to")} for v in upper]
                low,high,size=extent(combined)
                name=name.replace("_lower","")
            if "_upper" not in name:
                assert name in SIZES,name
        expected = SIZES.get(name) or SIZES.get(name.removesuffix("_on"))
        if expected:
            assert all(isclose(v,w,abs_tol=.002) for v,w in zip(size,expected)), (key,size,expected)
            if name in ("lightbox","shop_fascia"):
                assert high[2]==16
            elif key in BALCONY:
                assert high[2]==16
                if name=="striped_awning_on":
                    from math import radians,cos,sin
                    from itertools import product
                    for part in parts:
                        if "rotation" not in part: continue
                        r=part["rotation"]
                        assert r["axis"]=="x" and r["angle"]==-22.5
                        _,Y,Z=r["origin"]
                        a=radians(r["angle"])
                        for x,y,z in product(*zip(part["from"],part["to"])):
                            assert 6 <= Y+(y-Y)*cos(a)-(z-Z)*sin(a) <= 16
                            assert 1 <= Z+(y-Y)*sin(a)+(z-Z)*cos(a) <= 16
            elif name.removesuffix("_on") in ("entry_panel","entry_phone","porch_light","air_unit","notice_case"):
                assert high[2]==16, (key, "not attached to wall")
            elif name not in ("park_swing_item", "play_spinner_on", "estate_sign_item", "civic_sign_item", "rotor_sign_item", "depot_sign_item", "quiet_sign", "quiet_sign_on", "hotel_sign_item", "tool_board", "bank_sign_item", "case_board_item", "police_camera", "police_camera_on", "fire_alarm", "fire_alarm_on", "fire_hose", "fire_hose_on"):
                assert low[1] == 0, (key, "floating")
            print(name, " x ".join(f"{n:.3f}" for n in size))

if __name__ == "__main__":
    check()
