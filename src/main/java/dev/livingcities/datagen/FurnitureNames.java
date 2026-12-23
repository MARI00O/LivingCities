package dev.livingcities.datagen;

import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.furniture.FurnitureCategory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * English and Russian names of every furniture block (Stage 8). Russian adjectives agree with the gender of the
 * type's noun: {@code m}, {@code f}, {@code n} or {@code p} (plural).
 */
final class FurnitureNames {
    /** Type name: English, Russian noun phrase (lower case) and its gender. */
    private record TypeName(String en, String ru, char gender) {
    }

    /** Adjective forms of one variant: English, Russian masculine / feminine / neuter / plural. */
    private record Variant(String en, String m, String f, String n, String p) {
        String ru(char gender) {
            return switch (gender) {
                case 'f' -> f;
                case 'n' -> n;
                case 'p' -> p;
                default -> m;
            };
        }
    }

    private static final Map<String, TypeName> TYPES = Map.ofEntries(
            Map.entry("sofa", new TypeName("Sofa", "диван", 'm')),
            Map.entry("armchair", new TypeName("Armchair", "кресло", 'n')),
            Map.entry("chair", new TypeName("Chair", "стул", 'm')),
            Map.entry("stool", new TypeName("Stool", "табурет", 'm')),
            Map.entry("office_chair", new TypeName("Office Chair", "офисное кресло", 'n')),
            Map.entry("bar_stool", new TypeName("Bar Stool", "барный стул", 'm')),
            Map.entry("dining_table", new TypeName("Dining Table", "обеденный стол", 'm')),
            Map.entry("coffee_table", new TypeName("Coffee Table", "журнальный столик", 'm')),
            Map.entry("desk", new TypeName("Desk", "письменный стол", 'm')),
            Map.entry("bed", new TypeName("Bed", "кровать", 'f')),
            Map.entry("nightstand", new TypeName("Nightstand", "тумбочка", 'f')),
            Map.entry("wardrobe", new TypeName("Wardrobe", "шкаф", 'm')),
            Map.entry("dresser", new TypeName("Dresser", "комод", 'm')),
            Map.entry("bookshelf", new TypeName("Bookshelf", "книжный шкаф", 'm')),
            Map.entry("kitchen_counter", new TypeName("Kitchen Counter", "кухонная тумба", 'f')),
            Map.entry("kitchen_cabinet", new TypeName("Kitchen Wall Cabinet", "навесной шкафчик", 'm')),
            Map.entry("kitchen_sink", new TypeName("Kitchen Sink", "кухонная мойка", 'f')),
            Map.entry("stove", new TypeName("Stove", "плита", 'f')),
            Map.entry("fridge", new TypeName("Fridge", "холодильник", 'm')),
            Map.entry("microwave", new TypeName("Microwave", "микроволновка", 'f')),
            Map.entry("toilet", new TypeName("Toilet", "унитаз", 'm')),
            Map.entry("bathroom_sink", new TypeName("Bathroom Sink", "раковина", 'f')),
            Map.entry("bathtub", new TypeName("Bathtub", "ванна", 'f')),
            Map.entry("shower", new TypeName("Shower Cabin", "душевая кабина", 'f')),
            Map.entry("bathroom_mirror", new TypeName("Bathroom Mirror", "зеркало для ванной", 'n')),
            Map.entry("washing_machine", new TypeName("Washing Machine", "стиральная машина", 'f')),
            Map.entry("tv", new TypeName("TV", "телевизор", 'm')),
            Map.entry("computer", new TypeName("Computer", "компьютер", 'm')),
            Map.entry("floor_lamp", new TypeName("Floor Lamp", "торшер", 'm')),
            Map.entry("table_lamp", new TypeName("Table Lamp", "настольная лампа", 'f')),
            Map.entry("ceiling_lamp", new TypeName("Ceiling Lamp", "потолочный светильник", 'm')),
            Map.entry("wall_lamp", new TypeName("Wall Lamp", "настенный светильник", 'm')),
            Map.entry("rug", new TypeName("Rug", "ковёр", 'm')),
            Map.entry("curtains", new TypeName("Curtains", "шторы", 'p')),
            Map.entry("wall_clock", new TypeName("Wall Clock", "настенные часы", 'p')),
            Map.entry("office_desk", new TypeName("Office Desk", "офисный стол", 'm')),
            Map.entry("filing_cabinet", new TypeName("Filing Cabinet", "картотечный шкаф", 'm')),
            Map.entry("water_cooler", new TypeName("Water Cooler", "кулер для воды", 'm')),
            Map.entry("whiteboard", new TypeName("Whiteboard", "маркерная доска", 'f')),
            Map.entry("printer", new TypeName("Printer", "принтер", 'm')),
            Map.entry("cubicle_partition", new TypeName("Cubicle Partition", "офисная перегородка", 'f')),
            Map.entry("display_shelf", new TypeName("Display Shelf", "витринный стеллаж", 'm')),
            Map.entry("cash_register", new TypeName("Cash Register", "кассовый аппарат", 'm')),
            Map.entry("clothes_rack", new TypeName("Clothes Rack", "вешалка для одежды", 'f')),
            Map.entry("patrol_locker", new TypeName("Patrol Locker", "шкаф патрульного", 'm')),
            Map.entry("court_brick", new TypeName("Courtyard Brick", "дворовый кирпич", 'm')),
            Map.entry("balcony_rail", new TypeName("Metal Balcony Railing", "металлические перила", 'p')),
            Map.entry("balcony_glass", new TypeName("Glass Balcony Railing", "стеклянные перила", 'p')),
            Map.entry("flower_rail", new TypeName("Flower Box Railing", "перила с цветочным ящиком", 'p')),
            Map.entry("bolt_rack", new TypeName("Fabric Bolt Rack", "стойка с рулонами ткани", 'f')),
            Map.entry("tool_wall", new TypeName("Hardware Display", "стенд с инструментами", 'm')),
            Map.entry("pantry_rack", new TypeName("Pantry Display", "стеллаж с бакалеей", 'm')),
            Map.entry("travel_rack", new TypeName("Roadside Display", "стойка дорожных товаров", 'f')),
            Map.entry("fitting_booth", new TypeName("Fitting Booth", "примерочная", 'f')),
            Map.entry("boot_display", new TypeName("Boot Display", "витрина с ботинками", 'f')),
            Map.entry("harvest_crate", new TypeName("Produce Stand", "лоток с овощами и фруктами", 'm')),
            Map.entry("builder_bin", new TypeName("Building Materials Display", "стенд стройматериалов", 'm')),
            Map.entry("case_tray", new TypeName("Phone Case Display", "стенд с чехлами", 'm')),
            Map.entry("cutting_table", new TypeName("Cutting Table", "раскройный стол", 'm')),
            Map.entry("shop_fascia", new TypeName("Storefront Trim", "планка витринной вывески", 'f')),
            Map.entry("shop_wrap", new TypeName("Wrapping Counter", "упаковочный прилавок", 'm')),
            Map.entry("packing_bags", new TypeName("Shopping Bags", "пакеты для покупок", 'p')),
            Map.entry("grocery_lightbox", new TypeName("Grocery Lightbox", "световая вывеска продуктового магазина", 'f')),
            Map.entry("general_lightbox", new TypeName("General Store Lightbox", "световая вывеска универсама", 'f')),
            Map.entry("hardware_lightbox", new TypeName("Hardware Lightbox", "световая вывеска хозмага", 'f')),
            Map.entry("clothing_lightbox", new TypeName("Clothing Lightbox", "световая вывеска магазина одежды", 'f')),
            Map.entry("pharmacy_lightbox", new TypeName("Pharmacy Lightbox", "световая вывеска аптеки", 'f')),
            Map.entry("bakery_lightbox", new TypeName("Bakery Lightbox", "световая вывеска пекарни", 'f')),
            Map.entry("cafe_lightbox", new TypeName("Cafe Lightbox", "световая вывеска кафе", 'f')),
            Map.entry("fuel_lightbox", new TypeName("Fuel Lightbox", "световая вывеска АЗС", 'f')),
            Map.entry("furniture_lightbox", new TypeName("Furniture Lightbox", "световая вывеска мебельного салона", 'f')),
            Map.entry("tailor_lightbox", new TypeName("Tailor Lightbox", "световая вывеска ателье", 'f')),
            Map.entry("balcony_edge", new TypeName("Balcony Fascia", "торец балконной плиты", 'm')),
            Map.entry("balcony_window", new TypeName("Sliding Balcony Window", "раздвижное балконное окно", 'n')),
            Map.entry("laundry_line", new TypeName("Balcony Clothesline", "балконная сушилка", 'f')),
            Map.entry("striped_awning", new TypeName("Striped Awning", "полосатая маркиза", 'f')),
            Map.entry("rain_pipe", new TypeName("Downpipe", "водосточная труба", 'f')),
            Map.entry("rain_hopper", new TypeName("Rainwater Hopper", "водосборная воронка", 'f')),
            Map.entry("rain_shoe", new TypeName("Downpipe Outlet", "отвод водостока", 'm')),
            Map.entry("entry_panel", new TypeName("Intercom Panel", "вызывная панель домофона", 'f')),
            Map.entry("entry_phone", new TypeName("Lobby Handset", "трубка домофона", 'f')),
            Map.entry("porch_light", new TypeName("Porch Light", "подъездный светильник", 'm')),
            Map.entry("parcel_locker", new TypeName("Parcel Locker", "шкаф для посылок", 'm')),
            Map.entry("notice_case", new TypeName("Lobby Bulletin Board", "доска объявлений подъезда", 'f')),
            Map.entry("air_unit", new TypeName("Outdoor AC Unit", "наружный блок кондиционера", 'm')),
            Map.entry("entry_tile", new TypeName("Terrazzo Paver", "плита терраццо", 'f')),
            Map.entry("boot_grate", new TypeName("Boot Scraper Grate", "придверная решётка", 'f')),
            Map.entry("play_spinner", new TypeName("Orbit Roundabout", "карусель «Орбита»", 'f')),
            Map.entry("play_slide", new TypeName("Playground Slide", "детская горка", 'f')),
            Map.entry("sandpit", new TypeName("Sandpit with Toys", "песочница с игрушками", 'f')),
            Map.entry("spring_pony", new TypeName("Spring Pony", "лошадка на пружине", 'f')),
            Map.entry("pull_up_bar", new TypeName("Outdoor Pull-up Bar", "уличный турник", 'm')),
            Map.entry("park_stepper", new TypeName("Outdoor Stepper", "уличный степпер", 'm')),
            Map.entry("play_rubber", new TypeName("Teal Rubber Tile", "бирюзовая резиновая плитка", 'f')),
            Map.entry("track_rubber", new TypeName("Ochre Rubber Tile", "охристая резиновая плитка", 'f')),
            Map.entry("pearl_fountain", new TypeName("Pearl Fountain", "фонтан «Жемчужина»", 'm')),
            Map.entry("pool_border", new TypeName("Mosaic Coping", "мозаичный бортик", 'm')),
            Map.entry("blossom_tree", new TypeName("Flowering Apple Tree", "цветущая яблоня в кадке", 'f')),
            Map.entry("garden_cypress", new TypeName("Potted Cypress", "кипарис в кадке", 'm')),
            Map.entry("box_hedge", new TypeName("Boxwood Hedge", "изгородь из самшита", 'f')),
            Map.entry("hydrangea", new TypeName("Blue Hydrangea", "голубая гортензия", 'f')),
            Map.entry("sun_border", new TypeName("Marigold Flower Bed", "клумба с бархатцами", 'f')),
            Map.entry("sage_trough", new TypeName("Sage Planter", "кашпо с шалфеем", 'n')),
            Map.entry("agave_urn", new TypeName("Glazed Agave Pot", "агава в расписном кашпо", 'f')),
            Map.entry("house_model", new TypeName("House Model", "макет загородного дома", 'm')),
            Map.entry("apartment_model", new TypeName("Apartment Building Model", "макет жилого комплекса", 'm')),
            Map.entry("shop_model", new TypeName("Shop Model", "макет магазина", 'm')),
            Map.entry("plan_easel", new TypeName("Planning Easel", "мольберт с планировкой", 'm')),
            Map.entry("key_display", new TypeName("Property Key Display", "ключница агентства", 'f')),
            Map.entry("agency_desk", new TypeName("Estate Agent Desk", "стол риелтора", 'm')),
            Map.entry("lounge_chair", new TypeName("Terracotta Lounge Chair", "терракотовое кресло", 'n')),
            Map.entry("citrus_planter", new TypeName("Potted Citrus Tree", "цитрусовое дерево в кашпо", 'n')),
            Map.entry("estate_sign", new TypeName("Kvartal Agency Sign", "вывеска агентства «Квартал»", 'f')),
            Map.entry("vacancy_kiosk", new TypeName("Job Kiosk", "терминал вакансий", 'm')),
            Map.entry("civic_directory", new TypeName("City Directory", "городской указатель", 'm')),
            Map.entry("office_stamp", new TypeName("Address Stamp", "адресная печать", 'f')),
            Map.entry("service_desk", new TypeName("Service Counter", "стойка приёма", 'f')),
            Map.entry("document_tray", new TypeName("Document Tray", "лоток для документов", 'm')),
            Map.entry("archive_cabinet", new TypeName("Filing Cabinet", "архивный шкаф", 'm')),
            Map.entry("civic_seat", new TypeName("Waiting Room Chair", "кресло для посетителей", 'n')),
            Map.entry("civic_sign", new TypeName("Address Bureau Sign", "вывеска бюро «Адрес»", 'f')),
            Map.entry("hydraulic_press", new TypeName("Hydraulic Press", "гидравлический пресс", 'm')),
            Map.entry("milling_machine", new TypeName("Milling Machine", "фрезерный станок", 'm')),
            Map.entry("arc_welder", new TypeName("Arc Welding Station", "сварочный пост", 'm')),
            Map.entry("breaker_panel", new TypeName("Breaker Panel", "электрощит", 'm')),
            Map.entry("valve_pipe", new TypeName("Pipe with Valve", "труба с вентилем", 'f')),
            Map.entry("factory_belt", new TypeName("Factory Conveyor", "производственный конвейер", 'm')),
            Map.entry("tool_cabinet", new TypeName("Tool Cabinet", "инструментальный шкаф", 'm')),
            Map.entry("vise_bench", new TypeName("Workbench with Vise", "верстак с тисками", 'm')),
            Map.entry("rotor_sign", new TypeName("Rotor Factory Sign", "вывеска завода «Ротор»", 'f')),
            Map.entry("cargo_rack", new TypeName("Warehouse Rack", "складской стеллаж", 'm')),
            Map.entry("freight_pallet", new TypeName("Freight Pallet", "поддон с грузом", 'm')),
            Map.entry("pallet_jack", new TypeName("Hand Pallet Truck", "гидравлическая тележка", 'f')),
            Map.entry("inbound_bin", new TypeName("Receiving Bin", "контейнер приёмки", 'm')),
            Map.entry("dispatch_bin", new TypeName("Dispatch Bin", "контейнер отгрузки", 'm')),
            Map.entry("roller_line", new TypeName("Sorting Conveyor", "сортировочный рольганг", 'm')),
            Map.entry("dock_beacon", new TypeName("Loading Beacon", "сигнальный маячок", 'm')),
            Map.entry("depot_sign", new TypeName("Strela Depot Sign", "вывеска склада «Стрела»", 'f')),
            Map.entry("hotel_desk", new TypeName("Lyra Hotel Reception", "стойка отеля «Лира»", 'f')),
            Map.entry("hotel_bell", new TypeName("Reception Bell", "звонок администратора", 'm')),
            Map.entry("hotel_sign", new TypeName("Lyra Hotel Sign", "вывеска отеля «Лира»", 'f')),
            Map.entry("luggage_cart", new TypeName("Luggage Cart", "багажная тележка", 'f')),
            Map.entry("suitcase", new TypeName("Travel Suitcase", "дорожный чемодан", 'm')),
            Map.entry("hotel_safe", new TypeName("Hotel Safe", "гостиничный сейф", 'm')),
            Map.entry("quiet_sign", new TypeName("Do Not Disturb Sign", "табличка «Не беспокоить»", 'f')),
            Map.entry("hotel_door", new TypeName("Hotel Keycard Door", "дверь с электронным замком", 'f')),
            Map.entry("fuel_pump", new TypeName("Virage Fuel Pump", "бензоколонка «Вираж»", 'f')),
            Map.entry("service_pylon", new TypeName("Virage Station Sign", "стела АЗС «Вираж»", 'f')),
            Map.entry("air_compressor", new TypeName("Air Compressor", "воздушный компрессор", 'm')),
            Map.entry("garage_wheel", new TypeName("Spare Wheel", "запасное колесо", 'n')),
            Map.entry("tool_cart", new TypeName("Rolling Tool Chest", "инструментальная тележка", 'f')),
            Map.entry("tool_board", new TypeName("Tool Board", "панель с инструментами", 'f')),
            Map.entry("work_light", new TypeName("Portable Work Light", "переносной прожектор", 'm')),
            Map.entry("safety_bollard", new TypeName("Safety Bollard", "защитный столбик", 'm')),
            Map.entry("bank_sign", new TypeName("LC Bank Sign", "вывеска банка LC", 'f')),
            Map.entry("bank_counter", new TypeName("Bank Counter", "банковская стойка", 'f')),
            Map.entry("bank_lamp", new TypeName("Banker's Lamp", "лампа банкира", 'f')),
            Map.entry("cash_counter", new TypeName("Cash Counter", "счётчик наличных", 'm')),
            Map.entry("teller_window", new TypeName("Teller Window", "кассовое окно", 'n')),
            Map.entry("deposit_boxes", new TypeName("Deposit Cabinet", "шкаф с ячейками", 'm')),
            Map.entry("fire_sign", new TypeName("Fire Station Sign", "вывеска пожарной части", 'f')),
            Map.entry("fire_dispatch", new TypeName("Fire Dispatch Console", "пульт пожарной части", 'm')),
            Map.entry("fire_alarm", new TypeName("Fire Alarm", "пожарная сигнализация", 'm')),
            Map.entry("fire_extinguisher", new TypeName("Fire Extinguisher", "огнетушитель", 'm')),
            Map.entry("fire_hose", new TypeName("Fire Hose Reel", "катушка с пожарным рукавом", 'm')),
            Map.entry("air_pack", new TypeName("Breathing Apparatus", "дыхательный аппарат", 'm')),
            Map.entry("fire_desk", new TypeName("Dispatch Workbench", "тумба диспетчера", 'm')),
            Map.entry("engine_front", new TypeName("Fire Engine · Front Chassis", "пожарная машина · переднее шасси", 'm')),
            Map.entry("engine_rear", new TypeName("Fire Engine · Rear Chassis", "пожарная машина · заднее шасси", 'm')),
            Map.entry("engine_frame", new TypeName("Fire Engine · Frame", "пожарная машина · рама", 'm')),
            Map.entry("engine_cab", new TypeName("Fire Engine · Cab", "пожарная машина · кабина", 'm')),
            Map.entry("engine_shutter", new TypeName("Fire Engine · Equipment Bay", "пожарная машина · отсек с лестницей", 'm')),
            Map.entry("engine_pump", new TypeName("Fire Engine · Pump Panel", "пожарная машина · насосный отсек", 'm')),
            Map.entry("fire_locker", new TypeName("Firefighter Locker", "шкаф пожарного", 'm')),
            Map.entry("armory_locker", new TypeName("Armory Locker", "оружейный шкаф", 'm')),
            Map.entry("police_counter", new TypeName("Police Reception Counter", "стойка дежурного", 'f')),
            Map.entry("police_terminal", new TypeName("Police Terminal", "полицейский компьютер", 'm')),
            Map.entry("police_camera", new TypeName("Security Camera", "камера наблюдения", 'f')),
            Map.entry("case_board", new TypeName("Investigation Board", "доска расследований", 'f')),
            Map.entry("patrol_radio", new TypeName("Patrol Radio", "патрульная рация", 'f')),
            Map.entry("handcuffs", new TypeName("Handcuffs", "наручники", 'p')),
            Map.entry("evidence_box", new TypeName("Evidence Box", "коробка для улик", 'f')),
            Map.entry("case_files", new TypeName("Case Files", "папка с делом", 'f')),
            Map.entry("school_desk", new TypeName("School Desk", "школьная парта", 'f')),
            Map.entry("school_chair", new TypeName("School Chair", "школьный стул", 'm')),
            Map.entry("teacher_desk", new TypeName("Teacher’s Desk", "учительский стол", 'm')),
            Map.entry("chalkboard", new TypeName("Chalkboard", "меловая доска", 'f')),
            Map.entry("school_bell", new TypeName("School Bell", "школьный звонок", 'm')),
            Map.entry("school_locker", new TypeName("School Locker", "школьный шкафчик", 'm')),
            Map.entry("school_bag", new TypeName("School Backpack", "школьный рюкзак", 'm')),
            Map.entry("open_textbook", new TypeName("Open Textbook", "открытый учебник", 'm')),
            Map.entry("microscope", new TypeName("Microscope", "микроскоп", 'm')),
            Map.entry("lab_glassware", new TypeName("Classroom Glassware", "набор колб и пробирок", 'm')),
            Map.entry("hospital_bed", new TypeName("Hospital Bed", "больничная кровать", 'f')),
            Map.entry("iv_stand", new TypeName("IV Stand", "стойка для капельницы", 'f')),
            Map.entry("vital_monitor", new TypeName("Patient Monitor", "монитор пациента", 'm')),
            Map.entry("xray_viewer", new TypeName("X-Ray Viewer", "негатоскоп", 'm')),
            Map.entry("bedside_cabinet", new TypeName("Hospital Bedside Cabinet", "прикроватная тумба", 'f')),
            Map.entry("medical_cart", new TypeName("Medical Cart", "медицинская тележка", 'f')),
            Map.entry("pharmacy_counter", new TypeName("Pharmacy Counter", "аптечная стойка", 'f')),
            Map.entry("medicine_case", new TypeName("Medicine Display Case", "витрина с лекарствами", 'f')),
            Map.entry("pharmacy_shelf", new TypeName("Pharmacy Shelving", "аптечный стеллаж", 'm')),
            Map.entry("pharmacy_sign", new TypeName("Illuminated Pharmacy Cross", "световая вывеска аптеки", 'f')),
            Map.entry("cafe_counter", new TypeName("Barista Counter", "барная стойка", 'f')),
            Map.entry("cafe_table", new TypeName("Bistro Table", "столик бистро", 'm')),
            Map.entry("cafe_chair", new TypeName("Padded Café Chair", "мягкий стул для кафе", 'm')),
            Map.entry("cafe_booth", new TypeName("Café Booth Seat", "диванчик для кафе", 'm')),
            Map.entry("cafe_tray", new TypeName("Serving Tray", "поднос с завтраком", 'm')),
            Map.entry("cup_station", new TypeName("Cup and Napkin Holder", "органайзер для стаканчиков и салфеток", 'm')),
            Map.entry("pastry_case", new TypeName("Pastry Display", "витрина с круассанами и пончиками", 'f')),
            Map.entry("bread_case", new TypeName("Bakery Display", "витрина с хлебом и тортом", 'f')),
            Map.entry("cafe_menu", new TypeName("Café Menu", "меню кафе", 'n')),
            Map.entry("bakery_menu", new TypeName("Bakery Menu", "меню пекарни", 'n')),
            Map.entry("cafe_pendant", new TypeName("Bistro Pendant Light", "подвесной светильник бистро", 'm')),
            Map.entry("display_case", new TypeName("Display Case", "стеклянная витрина", 'f')),
            Map.entry("shop_freezer", new TypeName("Shop Freezer", "морозильный ларь", 'm')),
            Map.entry("floor_tile", new TypeName("Floor Tiles", "напольная плитка", 'f')),
            Map.entry("parquet", new TypeName("Parquet", "паркет", 'm')),
            // added after Stage 8
            Map.entry("kitchen_drawer", new TypeName("Kitchen Drawers", "кухонная тумба с ящиками", 'f')),
            Map.entry("toaster", new TypeName("Toaster", "тостер", 'm')),
            Map.entry("range_hood", new TypeName("Range Hood", "кухонная вытяжка", 'f')),
            Map.entry("cutting_board", new TypeName("Cutting Board", "разделочная доска", 'f')),
            Map.entry("storage_jar", new TypeName("Storage Jar", "банка для продуктов", 'f')),
            Map.entry("storage_cabinet", new TypeName("Storage Cabinet", "шкафчик", 'm')),
            Map.entry("towel_rack", new TypeName("Towel Rack", "полотенце на держателе", 'n')),
            Map.entry("laptop", new TypeName("Laptop", "ноутбук", 'm')),
            Map.entry("ceiling_fan", new TypeName("Ceiling Fan", "потолочный вентилятор", 'm')),
            Map.entry("door_mat", new TypeName("Door Mat", "коврик у двери", 'm')),
            Map.entry("recycling_bin", new TypeName("Recycling Bin", "контейнер для вторсырья", 'm')),
            Map.entry("grill", new TypeName("Barbecue Grill", "гриль-барбекю", 'm')),
            Map.entry("cooler", new TypeName("Cooler Box", "сумка-холодильник", 'f')),
            Map.entry("deck_chair", new TypeName("Deck Chair", "шезлонг", 'm')),
            Map.entry("parasol", new TypeName("Patio Umbrella", "садовый зонт", 'm')),
            Map.entry("trampoline", new TypeName("Trampoline", "батут", 'm')),
            Map.entry("crate", new TypeName("Crate", "ящик", 'm')),
            // Stage 13
            Map.entry("rocking_chair", new TypeName("Rocking Chair", "кресло-качалка", 'n')),
            Map.entry("bean_bag", new TypeName("Bean Bag", "кресло-мешок", 'n')),
            Map.entry("ottoman", new TypeName("Ottoman", "пуф", 'm')),
            Map.entry("gaming_chair", new TypeName("Gaming Chair", "игровое кресло", 'n')),
            Map.entry("side_table", new TypeName("Side Table", "приставной столик", 'm')),
            Map.entry("round_table", new TypeName("Round Table", "круглый стол", 'm')),
            Map.entry("crib", new TypeName("Crib", "детская кроватка", 'f')),
            Map.entry("toy_box", new TypeName("Toy Box", "ящик для игрушек", 'm')),
            Map.entry("vanity_table", new TypeName("Vanity Table", "туалетный столик", 'm')),
            Map.entry("dressing_mirror", new TypeName("Dressing Mirror", "напольное зеркало", 'n')),
            Map.entry("coat_rack", new TypeName("Coat Rack", "вешалка-стойка", 'f')),
            Map.entry("shoe_rack", new TypeName("Shoe Rack", "обувница", 'f')),
            Map.entry("tall_bookcase", new TypeName("Tall Bookcase", "высокий книжный стеллаж", 'm')),
            Map.entry("kitchen_island", new TypeName("Kitchen Island", "кухонный остров", 'm')),
            Map.entry("coffee_machine", new TypeName("Coffee Machine", "кофемашина", 'f')),
            Map.entry("kettle", new TypeName("Kettle", "чайник", 'm')),
            Map.entry("blender", new TypeName("Blender", "блендер", 'm')),
            Map.entry("fruit_bowl", new TypeName("Fruit Bowl", "ваза с фруктами", 'f')),
            Map.entry("spice_rack", new TypeName("Spice Rack", "полка для специй", 'f')),
            Map.entry("built_in_oven", new TypeName("Built-in Oven", "встроенная духовка", 'f')),
            Map.entry("dishwasher", new TypeName("Dishwasher", "посудомоечная машина", 'f')),
            Map.entry("kitchen_trash", new TypeName("Kitchen Bin", "мусорное ведро", 'n')),
            Map.entry("bath_mat", new TypeName("Bath Mat", "коврик для ванной", 'm')),
            Map.entry("toilet_paper", new TypeName("Toilet Paper Holder", "держатель туалетной бумаги", 'm')),
            Map.entry("bathroom_cabinet", new TypeName("Bathroom Cabinet", "шкафчик для ванной", 'm')),
            Map.entry("dryer", new TypeName("Clothes Dryer", "сушильная машина", 'f')),
            Map.entry("laundry_basket", new TypeName("Laundry Basket", "корзина для белья", 'f')),
            Map.entry("radio", new TypeName("Radio", "радиоприёмник", 'm')),
            Map.entry("game_console", new TypeName("Game Console", "игровая приставка", 'f')),
            Map.entry("tv_stand", new TypeName("TV Stand", "тумба под телевизор", 'f')),
            Map.entry("chandelier", new TypeName("Chandelier", "люстра", 'f')),
            Map.entry("candle_holder", new TypeName("Candle Holder", "подсвечник", 'm')),
            Map.entry("vase", new TypeName("Vase", "ваза", 'f')),
            Map.entry("globe", new TypeName("Globe", "глобус", 'm')),
            Map.entry("photo_frames", new TypeName("Photo Frames", "фоторамки", 'p')),
            Map.entry("book_stack", new TypeName("Stack of Books", "стопка книг", 'f')),
            Map.entry("aquarium", new TypeName("Aquarium", "аквариум", 'm')),
            Map.entry("fireplace", new TypeName("Fireplace", "камин", 'm')),
            Map.entry("grandfather_clock", new TypeName("Grandfather Clock", "напольные часы", 'p')),
            Map.entry("wall_calendar", new TypeName("Wall Calendar", "настенный календарь", 'm')),
            Map.entry("wall_shelf", new TypeName("Wall Shelf", "настенная полка", 'f')),
            Map.entry("statue", new TypeName("Statue", "статуя", 'f')),
            Map.entry("safe", new TypeName("Safe", "сейф", 'm')),
            Map.entry("shredder", new TypeName("Paper Shredder", "шредер", 'm')),
            Map.entry("drafting_table", new TypeName("Drafting Table", "чертёжный стол", 'm')),
            Map.entry("corkboard", new TypeName("Corkboard", "пробковая доска", 'f')),
            Map.entry("server_rack", new TypeName("Server Rack", "серверная стойка", 'f')),
            Map.entry("vending_machine", new TypeName("Vending Machine", "торговый автомат", 'm')),
            Map.entry("gumball_machine", new TypeName("Gumball Machine", "автомат с жвачкой", 'm')),
            Map.entry("shopping_cart", new TypeName("Shopping Cart", "магазинная тележка", 'f')),
            Map.entry("magazine_rack", new TypeName("Magazine Rack", "стойка с журналами", 'f')),
            Map.entry("mannequin", new TypeName("Mannequin", "манекен", 'm')),
            Map.entry("piano", new TypeName("Piano", "пианино", 'n')),
            Map.entry("guitar_stand", new TypeName("Guitar on a Stand", "гитара на стойке", 'f')),
            Map.entry("drum_kit", new TypeName("Drum Kit", "барабанная установка", 'f')),
            Map.entry("arcade_machine", new TypeName("Arcade Machine", "игровой автомат", 'm')),
            Map.entry("pool_table", new TypeName("Pool Table", "бильярдный стол", 'm')),
            Map.entry("dartboard", new TypeName("Dartboard", "мишень для дартса", 'f')),
            Map.entry("treadmill", new TypeName("Treadmill", "беговая дорожка", 'f')),
            Map.entry("exercise_bike", new TypeName("Exercise Bike", "велотренажёр", 'm')),
            Map.entry("punching_bag", new TypeName("Punching Bag", "боксёрская груша", 'f')),
            Map.entry("dumbbell_rack", new TypeName("Dumbbell Rack", "стойка с гантелями", 'f')),
            Map.entry("sewing_machine", new TypeName("Sewing Machine", "швейная машинка", 'f')),
            Map.entry("workbench", new TypeName("Workbench", "верстак", 'm')),
            Map.entry("easel", new TypeName("Easel", "мольберт", 'm')),
            Map.entry("picnic_table", new TypeName("Picnic Table", "стол для пикника", 'm')),
            Map.entry("fire_pit", new TypeName("Fire Pit", "костровая чаша", 'f')),
            Map.entry("planter", new TypeName("Planter Box", "цветочный ящик", 'm')),
            Map.entry("garden_gnome", new TypeName("Garden Gnome", "садовый гном", 'm')),
            Map.entry("bird_bath", new TypeName("Bird Bath", "поилка для птиц", 'f')),
            Map.entry("bicycle", new TypeName("Bicycle", "велосипед", 'm')),
            Map.entry("doghouse", new TypeName("Doghouse", "собачья будка", 'f')),
            Map.entry("garden_lamp", new TypeName("Garden Lamp", "садовый фонарь", 'm')));

    private static final Map<String, Variant> WOOD = Map.of(
            "oak", new Variant("Oak", "дубовый", "дубовая", "дубовое", "дубовые"),
            "spruce", new Variant("Spruce", "еловый", "еловая", "еловое", "еловые"),
            "birch", new Variant("Birch", "берёзовый", "берёзовая", "берёзовое", "берёзовые"),
            "dark_oak", new Variant("Dark Oak", "тёмный дубовый", "тёмная дубовая", "тёмное дубовое", "тёмные дубовые"),
            "cherry", new Variant("Cherry", "вишнёвый", "вишнёвая", "вишнёвое", "вишнёвые"),
            "white", new Variant("White", "белый", "белая", "белое", "белые"));
    private static final Map<String, Variant> COLORS = Map.ofEntries(
            Map.entry("beige", new Variant("Beige", "бежевый", "бежевая", "бежевое", "бежевые")),
            Map.entry("gray", new Variant("Gray", "серый", "серая", "серое", "серые")),
            Map.entry("charcoal", new Variant("Charcoal", "графитовый", "графитовая", "графитовое", "графитовые")),
            Map.entry("red", new Variant("Red", "красный", "красная", "красное", "красные")),
            Map.entry("blue", new Variant("Blue", "синий", "синяя", "синее", "синие")),
            Map.entry("green", new Variant("Green", "зелёный", "зелёная", "зелёное", "зелёные")),
            Map.entry("yellow", new Variant("Yellow", "жёлтый", "жёлтая", "жёлтое", "жёлтые")),
            Map.entry("pink", new Variant("Pink", "розовый", "розовая", "розовое", "розовые")),
            Map.entry("white", new Variant("White", "белый", "белая", "белое", "белые")),
            Map.entry("steel", new Variant("Steel", "стальной", "стальная", "стальное", "стальные")),
            Map.entry("black", new Variant("Black", "чёрный", "чёрная", "чёрное", "чёрные")),
            Map.entry("concrete", new Variant("Concrete", "бетонный", "бетонная", "бетонное", "бетонные")),
            Map.entry("hazard", new Variant("Hazard Stripe", "сигнальный", "сигнальная", "сигнальное", "сигнальные")),
            Map.entry("checker", new Variant("Checkered", "шахматный", "шахматная", "шахматное", "шахматные")),
            Map.entry("terracotta", new Variant("Terracotta", "терракотовый", "терракотовая", "терракотовое", "терракотовые")));
    private static final Map<String, String[]> PLANTS = Map.of(
            "ficus", new String[]{"Ficus", "Фикус"}, "monstera", new String[]{"Monstera", "Монстера"},
            "cactus", new String[]{"Cactus", "Кактус"}, "palm", new String[]{"Palm", "Пальма"},
            "fern", new String[]{"Fern", "Папоротник"}, "flowers", new String[]{"Flowers", "Цветы"});
    private static final Map<String, String[]> PAINTINGS = Map.of(
            "landscape", new String[]{"Landscape", "Пейзаж"}, "sunset", new String[]{"Sunset", "Закат"},
            "portrait", new String[]{"Portrait", "Портрет"}, "abstract", new String[]{"Abstract", "Абстракция"},
            "sea", new String[]{"Sea", "Море"}, "city", new String[]{"City", "Город"},
            "flowers", new String[]{"Flowers", "Цветы"}, "mountains", new String[]{"Mountains", "Горы"});
    private static final Map<String, String[]> WALLPAPERS = Map.of(
            "cream_stripes", new String[]{"Cream Stripes", "кремовые полоски"},
            "blue_damask", new String[]{"Blue Damask", "синий дамаск"},
            "green_floral", new String[]{"Green Floral", "зелёные цветы"},
            "pink_dots", new String[]{"Pink Dots", "розовый горошек"},
            "gray_geometric", new String[]{"Gray Geometric", "серая геометрия"},
            "red_classic", new String[]{"Red Classic", "красная классика"},
            "beige_plaid", new String[]{"Beige Plaid", "бежевая клетка"},
            "teal_waves", new String[]{"Teal Waves", "бирюзовые волны"});

    private FurnitureNames() {
    }

    static List<DefaultDialogues.Text> texts() {
        List<DefaultDialogues.Text> texts = new ArrayList<>();
        for (FurnitureCatalog.Entry entry : FurnitureCatalog.entries()) {
            String[] name = name(entry);
            texts.add(new DefaultDialogues.Text(entry.getBlock().getDescriptionId(), name[0], name[1]));
        }
        for (FurnitureCategory category : FurnitureCategory.values()) {
            String[] name = switch (category) {
                case SEATING -> new String[]{"Seating", "Сиденья"};
                case TABLES -> new String[]{"Tables", "Столы"};
                case BEDROOM -> new String[]{"Bedroom", "Спальня"};
                case KITCHEN -> new String[]{"Kitchen", "Кухня"};
                case BATHROOM -> new String[]{"Bathroom", "Ванная"};
                case ELECTRONICS -> new String[]{"Electronics", "Техника"};
                case LIGHTING -> new String[]{"Lighting", "Освещение"};
                case DECOR -> new String[]{"Decor", "Декор"};
                case OUTDOOR -> new String[]{"Garden & Patio", "Сад и двор"};
                case LEISURE -> new String[]{"Leisure & Hobby", "Досуг и хобби"};
                case OFFICE -> new String[]{"Office", "Офис"};
                case SHOP -> new String[]{"Shop", "Магазин"};
                case MATERIALS -> new String[]{"Walls & Floors", "Стены и полы"};
            };
            texts.add(new DefaultDialogues.Text(category.translationKey(), name[0], name[1]));
        }
        texts.add(new DefaultDialogues.Text("block.livingcities.furniture_catalog", "Furniture Catalog Stand", "Стойка мебельного каталога"));
        return texts;
    }

    private static String[] name(FurnitureCatalog.Entry entry) {
        String type = entry.type().id();
        String variant = entry.variant();
        switch (type) {
            case "plant" -> {
                String[] plant = PLANTS.get(variant);
                return new String[]{"Potted " + plant[0], plant[1] + " в горшке"};
            }
            case "painting" -> {
                String[] art = PAINTINGS.get(variant);
                return new String[]{art[0] + " Painting", "Картина «" + art[1] + "»"};
            }
            case "wallpaper" -> {
                String[] paper = WALLPAPERS.get(variant);
                return new String[]{paper[0] + " Wallpaper", "Обои: " + paper[1]};
            }
            case "storage_jar" -> {
                // The variant is only the wood of the lid: "Storage Jar (Oak Lid)".
                Variant lid = WOOD.get(variant);
                return new String[]{"Storage Jar (" + lid.en() + " Lid)", "Банка для продуктов (" + lid.ru('f') + " крышка)"};
            }
            default -> {
            }
        }
        TypeName name = TYPES.get(type);
        if (name == null) {
            throw new IllegalStateException("No name for furniture type " + type);
        }
        if (entry.type().variants().single()) {
            return new String[]{name.en(), capitalize(name.ru())};
        }
        Variant adjective = entry.type().variants().textureKey().equals("wood") || type.equals("parquet")
                ? WOOD.get(variant) : COLORS.get(variant);
        if (adjective == null) {
            throw new IllegalStateException("No name for variant " + variant + " of " + type);
        }
        return new String[]{adjective.en() + " " + name.en(), capitalize(adjective.ru(name.gender()) + " " + name.ru())};
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
