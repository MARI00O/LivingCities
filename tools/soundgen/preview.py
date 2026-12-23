"""Verify the bundled effects and build an offline, searchable audition page."""
from pathlib import Path
from array import array
import json
import sys
import base64
import subprocess
from concurrent.futures import ThreadPoolExecutor

PROJECT = Path(__file__).resolve().parents[2]
SRC = PROJECT / "src"
GEN = SRC / "generated/resources/assets/livingcities"
AUDIO = SRC / "main/resources/assets/livingcities/sounds"
GROUPS = {
    "Торговые ряды": "bag_unfold bag_crease stitch",
    "Балконы": "sash_slide sash_latch line_hang line_fold shade_out shade_in drain_drip",
    "У подъезда": "entry_key entry_chime entry_reply parcel_open parcel_shut grate_step",
    "Двор": "swing_lock swing_creak round_roll slide_glide mat_step step_pump grip_bar",
    "Зелёный город": "fountain_start fountain_stop fountain_ripple leaf_brush root_ball stone_shift stone_set stone_tap",
    "Агентство «Квартал»": "planter_set model_light key_hook plan_flip brochure portfolio_slide portfolio_stop",
    "Бюро «Адрес»": "vacancy_start map_select stamp_press archive_slide archive_catch file_lift file_return",
    "Завод «Ротор»": "press_stroke mill_cut weld_arc belt_drive breaker_on breaker_off valve_open valve_close",
    "Склад «Стрела»": "jack_raise jack_lower roller_run roller_stop dock_call bin_unlatch bin_latch",
    "Отель «Лира»": "desk_chime encode_card lock_accept lock_deny guest_call door_glide door_seal case_unzip case_zip",
    "АЗС «Вираж»": "pump_test compressor_run tire_vent tire_set tool_slide tool_lock",
    "Банк LC": "atm_read atm_prompt bill_feed teller_bell safe_open safe_shut",
    "Пожарная часть": "station_call station_reset station_poll hydrant_test hose_stream hose_dry powder_burst air_valve bay_drawer bay_stop",
    "Полиция": "dispatch_in dispatch_out camera_pan camera_stop terminal_boot terminal_sleep armory_unlock armory_latch evidence_open evidence_seal cuff_chain report_stamp report_return",
    "Школа": "school_ring chalk_write chalk_erase locker_open locker_close zip_open zip_close bag_set book_set book_tap pencil_check pencil_rub",
    "Больница и аптека": "monitor_on monitor_off chart_open chart_accept chart_review cart_open cart_close pack_rustle bandage_wrap kit_clasp",
    "Кафе и пекарня": "cup_clink tray_set order_ready coffee_sip pastry_bite",
    "Магазин": "register_ready register_key cash_drawer card_accept payment_declined vending_drop gumball_roll glass_slide glass_stop freezer_slide freezer_stop cart_wheels",
    "Кухня": "espresso kettle_pour microwave_done oven_ready sizzle toaster_down toaster_pop water_flow water_bottle fridge_open fridge_shut jar_lid",
    "Интерьер": "wood_drawer metal_drawer drawer_stop cupboard cupboard_stop appliance appliance_stop shower_slide shower_stop curtain fabric_rustle furniture_move clock_tick clock_chime paper_turn bin_empty shredder",
    "Техника и свет": "tv_on tv_off computer_on computer_off switch_on switch_off fan_start fan_stop device_plug device_unplug ignite fire_out fire_crackle",
    "Музыка и отдых": "piano guitar kick snare hat arcade_score arcade_prize dart punch weights treadmill pedals",
    "Материалы": "wood_set wood_tap wood_lift glass_set glass_tap glass_lift metal_set metal_tap metal_lift",
}


def inspect(path):
    data = path.read_bytes()
    i = data.index(b"\x01vorbis")
    assert data.startswith(b"OggS") and data[i+11] == 1 and int.from_bytes(data[i+12:i+16], "little") == 44100, path
    pcm = array("f", subprocess.check_output(["ffmpeg", "-nostdin", "-v", "error", "-i", str(path),
                                             "-f", "f32le", "pipe:1"]))
    if sys.byteorder != "little":
        pcm.byteswap()
    peak = max(map(abs, pcm))
    assert 0.045 < peak < 0.95 and .05 < len(pcm)/44100 < 3, path
    bins = 48
    levels = [round(100*max(map(abs, pcm[j*len(pcm)//bins:(j+1)*len(pcm)//bins]))/peak) for j in range(bins)]
    return dict(audio=base64.b64encode(data).decode(), duration=round(len(pcm)/44100, 2), bars=levels)


def main():
    definitions = json.loads((GEN / "sounds.json").read_bytes())
    languages = [json.loads((GEN / ("lang/" + key + ".json")).read_bytes()) for key in ("ru_ru", "en_us")]
    sounds = []
    for group, ids in GROUPS.items():
        for key in ids.split():
            data = definitions[key]
            label, english = [lang[data["subtitle"]] for lang in languages]
            assert label and english
            names = data["sounds"]
            assert names == ["livingcities:" + key + "_" + str(n+1) for n in range(len(names))]
            for take, name in enumerate(names, 1):
                sounds.append(dict(group=group, label=label, key=key, en=english, take=take, count=len(names),
                                   file=name.split(":")[1]))
    assert {s["key"] for s in sounds} == definitions.keys() - {"diagnostic_beep", "cash_register"}
    files = [AUDIO / (s["file"] + ".ogg") for s in sounds]
    assert len(set(files)) == len(files)
    with ThreadPoolExecutor(4) as pool:
        for sound, data in zip(sounds, pool.map(inspect, files)):
            sound.update(data)
    html = Path(__file__).with_name("preview.html").read_text(encoding="utf-8-sig")
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else PROJECT / "sounds.html"
    out.write_text(html.replace("/*DATA*/", json.dumps(sounds, ensure_ascii=False)), encoding="utf-8")
    print(len(sounds), "OGGs verified,", len(definitions)-2, "new events")


if __name__ == "__main__":
    main()
