"""Create a self-contained HTML catalogue with optional baseline PNGs and a comparison board."""
import argparse
import base64
import collections
import json
from pathlib import Path
from PIL import Image
from audit_models import audit

ROOT = Path(__file__).resolve().parents[2]
TEX = Path("src/main/resources/assets/livingcities/textures")
groups = {"block":"Город", "block/furniture":"Мебель", "item":"Предметы", "gui/phone":"Телефон"}
layers = dict(accessory="Аксессуары", beard="Бороды", bottom="Брюки и юбки", brows="Брови",
              eyes="Глаза", hair="Волосы", mouth="Рот", shoes="Обувь", skin="Кожа", top="Одежда",
              uniform="Форма", young_woman="Готовые образы")
keywords = {"rtx_":"магазины торговля ателье одежда шитьё касса сапоги еда инструмент прилавок световая вывеска retail shop tailor", "shop_counter":"магазин касса прилавок checkout", "bal_":"балкон фасад маркиза окно перила цветы бельё водосток balcony rail flowers laundry awning", "enx_":"подъезд домофон звонок трубка решётка посылки терраццо кирпич кондиционер intercom parcel entrance", "dv_":"двор площадка качели карусель горка песочница лошадка спорт турник степпер резина playground swing", "gs_":"зелёный город парк сквер цветы фонтан дерево листва сад garden park greenery fountain", "kv_":"квартал агентство недвижимость ключ макет дом квартира магазин estate model property", "cv_":"адрес мэрия архив работа указатель терминал занятость civic office jobs map", "rt_":"ротор завод металл пресс фрезер конвейер сварка rotor factory mill welding", "st_":"стрела склад груз поддон конвейер ролики strela warehouse depot", "ly_":"лира отель гостиница lyra hotel", "hotel_":"лира отель гостиница ключ карта", "quiet_sign":"не беспокоить", "suitcase":"чемодан", "luggage_":"тележка багаж", "vg_":"АЗС заправка вираж шиномонтаж virage station", "garage_wheel":"колесо шина", "fuel_pump":"колонка бензин", "air_compressor":"компрессор", "tool_":"инструменты", "bn_":"банк кассир LC bank набережная", "teller_":"кассовое окно звонок", "safe":"сейф", "cash_counter":"счётчик наличных", "deposit_boxes":"банковские ячейки", "bank_":"банк", "lc_mat_":"набережная образец материал", "lc_mat_ash":"ясень дерево столешница",
            "lc_mat_steel":"металл сталь", "lc_mat_resin":"пластик", "lc_mat_canvas":"ткань брезент",
            "lc_mat_glass":"стекло маска", "lc_mat_rubber":"резина", "floor_tile_concrete":"бетон материал набережная",
            "fd_":"пожарная часть спасатели машина рукав пульт", "floor_tile_":"плитка пол", "lcw_":"служебный шкаф патруль пожарный набережная", "pd_":"полиция участок", "case_board":"доска расследований", "armory_locker":"оружейный шкаф",
            "patrol_radio":"рация", "police_camera":"камера", "police_terminal":"компьютер дежурного",
            "handcuffs":"наручники", "case_files":"папка дело", "evidence_box":"коробка улики",
            "school_":"школа класс парта", "chalkboard":"школьная доска", "school_bag":"рюкзак", "globe":"глобус география",
            "open_textbook":"учебник карандаш", "microscope":"микроскоп", "school_bell":"звонок", "teacher_desk":"стол учителя",
            "school_locker":"шкафчик", "lab_glassware":"лаборатория пробирки", "book_stack":"книги",
            "clinic_":"больница медицина", "hospital_bed":"койка кровать", "iv_stand":"капельница", "medical_cart":"тележка",
            "xray_viewer":"снимок рентген негатоскоп", "vital_monitor":"монитор кардиограмма", "pharmacy":"аптека",
            "clinic_boxes":"коробки упаковка", "medicine_case":"лекарства витрина", "first_aid_kit":"аптечка", "bandage":"бинт",
            "bistro_":"кафе пекарня бистро", "cafe_":"кафе", "chalk_":"меловая доска цены меню", "latte_art":"капучино кофе",
            "cup_sleeve":"стакан кофе", "sprinkles":"пончик посыпка", "croissant":"круассан", "glazed_donut":"пончик",
            "takeaway_coffee":"кофе навынос", "pastry_case":"витрина выпечка", "bread_case":"хлеб торт пекарня",
            "market_":"магазин упаковка товары стеллаж", "prices_":"магазин цены ценники", "store_glass":"витрина стекло",
            "register_":"касса", "receipt":"касса чек", "led_total":"касса сумма", "basket_mesh":"сетка тележка",
            "pastry":"витрина пирожные", "machine_marquee":"вывеска автомат", "vend_":"торговый автомат",
            "candy_mix":"автомат жвачка", "cold_led":"морозильный ларь", "slot_codes":"автомат выбор",
            "orchard":"ваза яблоко фрукты апельсин банан", "bowl_glaze":"фрукты ваза чаша керамика",
            "city_desktop":"компьютер монитор закат город", "laptop":"ноутбук", "trackpad":"тачпад ноутбук",
            "office_keys":"клавиатура", "office_standby":"экран монитор", "case_":"корпус компьютер",
            "office_vents":"вентиляция корпус", "office_controls":"панель принтер", "office_report":"принтер отчёт",
            "index_cards":"картотека", "seat_mesh":"сетка кресло", "desk_mat":"коврик мышь",
            "bath_":"ванная ванна вода эмаль", "shower":"душ кабина стекло плитка", "silver_mirror":"зеркало", "laundry":"стирка стиральная машина люк", "spa_mosaic":"мозаика ванна", "porcelain_drain":"слив раковина", "rain_plate":"душ лейка", "satin_steel":"металл сталь кран", "amber_flask":"флакон мыло",
            "quilt_":"кровать стёжка одеяло покрывало спальня", "pillow_linen":"подушка бельё спальня",
            "woven_cane":"плетение шкаф кровать", "shade_":"лампа торшер абажур свет",
            "nightstand":"тумбочка", "wardrobe":"шкаф", "ceramic_glaze":"керамика лампа",
            "upholstery":"диван кресло ткань обивка гостиная", "padded":"диван кресло подушка стёжка",
            "throw_pillow":"узор подушка диван", "tv_":"телевизор экран тумба", "stereo":"тумба музыка",
            "dresser":"комод", "status_":"индикатор телевизор",
            "cabinet":"кухня шкаф тумба фасад дерево", "counter":"кухня столешница камень кромка",
            "spice":"кухня специи банки полка","reeded_glass":"стекло шкаф", "plate_edge":"тарелки остров",
            "recipe_books":"книги полка","woven_bin":"корзина остров","shelf_leaves":"растение полка",
            "traffic_light":"светофор", "lamp_post":"столб",
            "park_bench":"скамейка дерево парк металл", "city_bench":"скамейка город металл", "mailbox":"почтовый ящик", "city_mailbox":"городской синий", "house_key":"ключ",
            "bus_stop_sign":"остановка автобус", "debit_card":"банковская карта", "atm":"банкомат",
            "lamp":"фонарь лампа", "chair":"стул кресло", "table":"стол", "sofa":"диван", "trash_bin":"бак мусор мусорный контейнер колёса wheeled_bin",
            "metal_bin":"металлическая урна бак мусор старый", "curb":"бордюр ливнёвка решётка",
            "sidewalk":"тротуар брусчатка плитка", "asphalt":"асфальт дорога",
            "road_line":"линия дорожная разметка", "crosswalk":"зебра пешеходный переход",
            "shelter":"остановка автобус стекло навес расписание павильон", "fire_hydrant":"гидрант пожарный",
            "wood":"дерево", "fabric":"ткань", "bed":"кровать", "light":"свет", "phone":"телефон", "shower":"душ"}

def embed(path):
    return "data:image/png;base64," + base64.b64encode(path.read_bytes()).decode()

def entry(path, before, models):
    key = path.relative_to(ROOT / TEX).with_suffix("").as_posix()
    folder = str(Path(key).parent).replace(chr(92), "/")
    section = groups.get(folder, "Жители")
    title = layers.get(folder.split("/")[-1], section)
    png = Image.open(path).convert("RGBA")
    if not png.getbbox():
        raise ValueError(f"Empty PNG: {key}")
    colors = len({c for c in (png.get_flattened_data() if hasattr(png, "get_flattened_data") else png.getdata()) if c[3]})
    item = dict(key=key, category=section, label=title, w=png.width, h=png.height, colors=colors,
                src=embed(path), refs=models.get(key, []))
    if key.endswith(("/clinic_trace","/enx_fan_run")):
        item["frames"] = png.height // png.width
    all_names = [path.stem] + [ref.rsplit("/", 1)[-1] for ref in item["refs"]]
    item["tags"] = " ".join(v for k,v in keywords.items() if any(k in name for name in all_names))
    if before:
        prev = before / TEX / (key + ".png")
        if prev.exists():
            old = Image.open(prev).convert("RGBA")
            if old.size != png.size or old.tobytes() != png.tobytes():
                item["old"] = embed(prev)
        else:
            item["added"] = True
    return item

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--before", type=Path)
    parser.add_argument("--comparison", type=Path, action="append", help="Repeat to add comparison boards")
    parser.add_argument("--output", type=Path, default=Path("catalog.html"))
    args = parser.parse_args()
    report = audit(ROOT)
    data = [entry(p, args.before, report["texture_models"]) for p in sorted((ROOT/TEX).rglob("*.png"))]
    for row in data:
        row["aliases"] = sorted({p for r in row["refs"] for p in report["lineage"][r]})
    data.sort(key=lambda t: ("old" not in t and "added" not in t, t["category"], t["key"]))
    warnings = collections.Counter(row["model"] for row in report["coplanar"]).most_common()
    payload = dict(data=data, report=dict(report["counts"]), warnings=warnings,
                   boards=[embed(image) for image in args.comparison or []])
    template = Path(__file__).with_name("catalog_template.html").read_text(encoding="utf-8")
    page = template.replace("/*DATA*/",json.dumps(payload,ensure_ascii=False).replace("</","<\\/"))
    args.output.write_text(page, encoding="utf-8")
    print(len(data), "textures;",sum("old" in row for row in data), "revised;", sum("added" in row for row in data), "added")

if __name__=="__main__":
    main()
