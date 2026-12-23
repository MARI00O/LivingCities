package dev.livingcities.registry;

import dev.livingcities.LivingCities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** All LivingCities sound events. Datagen uses the same list as the offline audio generator. */
public final class LCSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, LivingCities.MOD_ID);
    private static final List<Effect> EFFECTS = new ArrayList<>();

    public static final DeferredHolder<SoundEvent, SoundEvent> DIAGNOSTIC_BEEP = register("diagnostic_beep");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASH_REGISTER = register("cash_register");
    public static final Effect REGISTER_KEY = effect("register_key", 2, "Register key clicks", "Щёлкает клавиша кассы");
    public static final Effect REGISTER_READY = effect("register_ready", 1, "Register activates", "Касса включается");
    public static final Effect CASH_DRAWER = effect("cash_drawer", 2, "Cash drawer slides out", "Выдвигается денежный ящик");
    public static final Effect CARD_ACCEPT = effect("card_accept", 1, "Payment terminal prints receipt", "Терминал печатает чек");
    public static final Effect PAYMENT_DECLINED = effect("payment_declined", 1, "Transaction declined", "Операция отклонена");
    public static final Effect VENDING_DROP = effect("vending_drop", 2, "Vending machine dispenses snack", "Автомат выдаёт перекус");
    public static final Effect GUMBALL_ROLL = effect("gumball_roll", 2, "Gumball rolls down chute", "Шарик катится по жёлобу");
    public static final Effect GLASS_SLIDE = effect("glass_slide", 2, "Display case slides open", "Открывается витрина");
    public static final Effect GLASS_STOP = effect("glass_stop", 2, "Display case slides shut", "Закрывается витрина");
    public static final Effect FREEZER_SLIDE = effect("freezer_slide", 2, "Freezer lid slides open", "Открывается морозильный ларь");
    public static final Effect FREEZER_STOP = effect("freezer_stop", 2, "Freezer lid slides shut", "Закрывается морозильный ларь");
    public static final Effect CART_WHEELS = effect("cart_wheels", 2, "Shopping cart rattles", "Гремит тележка");
    public static final Effect WOOD_SET = effect("wood_set", 2, "Wooden fixture set down", "Установлена деревянная мебель");
    public static final Effect WOOD_TAP = effect("wood_tap", 2, "Wood knocks", "Стук по дереву");
    public static final Effect WOOD_LIFT = effect("wood_lift", 2, "Wooden fixture removed", "Убрана деревянная мебель");
    public static final Effect GLASS_SET = effect("glass_set", 2, "Glass fixture set down", "Установлена стеклянная мебель");
    public static final Effect GLASS_TAP = effect("glass_tap", 2, "Glass clinks", "Звенит стекло");
    public static final Effect GLASS_LIFT = effect("glass_lift", 2, "Glass fixture removed", "Убрана стеклянная мебель");
    public static final Effect METAL_SET = effect("metal_set", 2, "Metal fixture set down", "Установлено оборудование");
    public static final Effect METAL_TAP = effect("metal_tap", 2, "Metal clatters", "Лязгает металл");
    public static final Effect METAL_LIFT = effect("metal_lift", 2, "Metal fixture removed", "Убрано оборудование");
    public static final Effect SHOWER_SLIDE = effect("shower_slide", 2, "Shower door slides open", "Открывается дверь душевой");
    public static final Effect SHOWER_STOP = effect("shower_stop", 2, "Shower door slides shut", "Закрывается дверь душевой");
    public static final Effect WOOD_DRAWER = effect("wood_drawer", 2, "Wooden drawer slides out", "Выдвигается деревянный ящик");
    public static final Effect METAL_DRAWER = effect("metal_drawer", 2, "Metal drawer slides out", "Выдвигается металлический ящик");
    public static final Effect DRAWER_STOP = effect("drawer_stop", 2, "Drawer slides shut", "Задвигается ящик");
    public static final Effect CUPBOARD = effect("cupboard", 2, "Cabinet opens", "Открывается шкафчик");
    public static final Effect CUPBOARD_STOP = effect("cupboard_stop", 2, "Cabinet closes", "Закрывается шкафчик");
    public static final Effect APPLIANCE = effect("appliance", 2, "Latch releases", "Открывается защёлка");
    public static final Effect APPLIANCE_STOP = effect("appliance_stop", 2, "Latch clicks shut", "Захлопывается защёлка");
    public static final Effect JAR_LID = effect("jar_lid", 2, "Jar lid clinks", "Звякает крышка банки");
    public static final Effect FRIDGE_OPEN = effect("fridge_open", 2, "Fridge seal releases", "Открывается холодильник");
    public static final Effect FRIDGE_SHUT = effect("fridge_shut", 2, "Fridge door closes", "Закрывается холодильник");
    public static final Effect CURTAIN = effect("curtain", 2, "Curtain rings slide", "Шуршат шторы");
    public static final Effect SWITCH_ON = effect("switch_on", 2, "Switch clicks on", "Щёлкает выключатель");
    public static final Effect SWITCH_OFF = effect("switch_off", 2, "Switch clicks off", "Щёлкает выключатель");
    public static final Effect DEVICE_PLUG = effect("device_plug", 1, "Charger connected", "Зарядка подключена");
    public static final Effect DEVICE_UNPLUG = effect("device_unplug", 1, "Charger disconnected", "Зарядка отключена");
    public static final Effect TV_ON = effect("tv_on", 1, "TV turns on", "Телевизор включается");
    public static final Effect TV_OFF = effect("tv_off", 1, "TV turns off", "Телевизор выключается");
    public static final Effect COMPUTER_ON = effect("computer_on", 1, "Computer starts up", "Компьютер включается");
    public static final Effect COMPUTER_OFF = effect("computer_off", 1, "Computer shuts down", "Компьютер выключается");
    public static final Effect FAN_START = effect("fan_start", 1, "Fan spins up", "Вентилятор разгоняется");
    public static final Effect FAN_STOP = effect("fan_stop", 1, "Fan spins down", "Вентилятор останавливается");
    public static final Effect TOASTER_DOWN = effect("toaster_down", 1, "Toaster lever clicks", "Опускается рычаг тостера");
    public static final Effect TOASTER_POP = effect("toaster_pop", 1, "Toaster pops", "Срабатывает пружина тостера");
    public static final Effect IGNITE = effect("ignite", 2, "Fire catches", "Разгорается огонь");
    public static final Effect FIRE_OUT = effect("fire_out", 2, "Fire goes out", "Гаснет огонь");
    public static final Effect FIRE_CRACKLE = effect("fire_crackle", 3, "Fire crackles", "Потрескивает огонь");
    public static final Effect ESPRESSO = effect("espresso", 2, "Coffee machine brews", "Кофемашина варит кофе");
    public static final Effect KETTLE_POUR = effect("kettle_pour", 2, "Kettle pours", "Льётся вода из чайника");
    public static final Effect WATER_FLOW = effect("water_flow", 2, "Water runs", "Льётся вода");
    public static final Effect WATER_BOTTLE = effect("water_bottle", 2, "Bottle fills", "Наполняется бутылка");
    public static final Effect SIZZLE = effect("sizzle", 2, "Food sizzles", "Шипит еда на огне");
    public static final Effect OVEN_READY = effect("oven_ready", 1, "Oven timer rings", "Звенит таймер духовки");
    public static final Effect MICROWAVE_DONE = effect("microwave_done", 1, "Microwave beeps", "Пищит микроволновка");
    public static final Effect CLOCK_TICK = effect("clock_tick", 2, "Clock ticks", "Тикают часы");
    public static final Effect CLOCK_CHIME = effect("clock_chime", 1, "Clock chimes", "Бьют часы");
    public static final Effect PAPER_TURN = effect("paper_turn", 2, "Paper rustles", "Шуршит бумага");
    public static final Effect BIN_EMPTY = effect("bin_empty", 2, "Trash rustles", "Шуршит мусор");
    public static final Effect SHREDDER = effect("shredder", 2, "Shredder grinds", "Работает шредер");
    public static final Effect ARCADE_SCORE = effect("arcade_score", 1, "Arcade game shows score", "Автомат показывает счёт");
    public static final Effect ARCADE_PRIZE = effect("arcade_prize", 1, "Arcade game awards prize", "Автомат выдаёт приз");
    public static final Effect DART = effect("dart", 2, "Dart hits board", "Дротик попадает в мишень");
    public static final Effect PUNCH = effect("punch", 2, "Punching bag thumps", "Удар по боксёрской груше");
    public static final Effect WEIGHTS = effect("weights", 2, "Weights clank", "Звякают гантели");
    public static final Effect TREADMILL = effect("treadmill", 2, "Treadmill whirs", "Шумит беговая дорожка");
    public static final Effect PEDALS = effect("pedals", 2, "Pedals spin", "Крутятся педали");
    public static final Effect PIANO = effect("piano", 1, "Piano plays", "Звучит пианино");
    public static final Effect GUITAR = effect("guitar", 1, "Guitar plays", "Звучит гитара");
    public static final Effect KICK = effect("kick", 1, "Kick drum thumps", "Гудит бас-барабан");
    public static final Effect SNARE = effect("snare", 2, "Snare rattles", "Дробь малого барабана");
    public static final Effect HAT = effect("hat", 2, "Hi-hat rings", "Звенит хай-хэт");

    public static final Effect FABRIC_RUSTLE = effect("fabric_rustle", 2, "Fabric rustles", "Шуршит ткань");
    public static final Effect FURNITURE_MOVE = effect("furniture_move", 2, "Furniture slides", "Сдвигается мебель");

    public static final Effect DISPATCH_IN = effect("dispatch_in", 3, "Radio connects", "Шипит рация");
    public static final Effect DISPATCH_OUT = effect("dispatch_out", 2, "Radio disconnects", "Рация отключается");
    public static final Effect CAMERA_PAN = effect("camera_pan", 2, "Camera motor turns", "Поворачивается камера");
    public static final Effect CAMERA_STOP = effect("camera_stop", 2, "Camera powers down", "Камера выключается");
    public static final Effect TERMINAL_BOOT = effect("terminal_boot", 2, "Terminal connects", "Компьютер подключается");
    public static final Effect TERMINAL_SLEEP = effect("terminal_sleep", 2, "Terminal shuts down", "Компьютер выключается");
    public static final Effect ARMORY_UNLOCK = effect("armory_unlock", 2, "Cabinet bolts slide", "Отпирается оружейный шкаф");
    public static final Effect ARMORY_LATCH = effect("armory_latch", 2, "Cabinet latches", "Щёлкает замок шкафа");
    public static final Effect EVIDENCE_OPEN = effect("evidence_open", 2, "Box lid lifts", "Снимают крышку коробки");
    public static final Effect EVIDENCE_SEAL = effect("evidence_seal", 2, "Box closes", "Закрывают коробку");
    public static final Effect CUFF_CHAIN = effect("cuff_chain", 3, "Handcuffs clink", "Звенят наручники");
    public static final Effect REPORT_STAMP = effect("report_stamp", 2, "Report stamped", "На заявлении ставят печать");
    public static final Effect REPORT_RETURN = effect("report_return", 2, "Report returned", "Заявление возвращают на доработку");
    public static final Effect SCHOOL_RING = effect("school_ring", 2, "School bell rings", "Звенит школьный звонок");
    public static final Effect CHALK_WRITE = effect("chalk_write", 3, "Chalk taps and writes", "Скрипит мел");
    public static final Effect CHALK_ERASE = effect("chalk_erase", 2, "Board wiped", "Стирают с доски");
    public static final Effect LOCKER_OPEN = effect("locker_open", 2, "Locker opens", "Открывается шкафчик");
    public static final Effect LOCKER_CLOSE = effect("locker_close", 2, "Locker closes", "Хлопает дверца шкафчика");
    public static final Effect ZIP_OPEN = effect("zip_open", 2, "Backpack unzips", "Расстёгивается рюкзак");
    public static final Effect ZIP_CLOSE = effect("zip_close", 2, "Backpack zips up", "Застёгивается рюкзак");
    public static final Effect BAG_SET = effect("bag_set", 2, "Backpack set down", "Ставят рюкзак");
    public static final Effect BOOK_SET = effect("book_set", 2, "Book set down", "Кладут учебник");
    public static final Effect BOOK_TAP = effect("book_tap", 2, "Book cover tapped", "Стучат по обложке");
    public static final Effect PENCIL_CHECK = effect("pencil_check", 2, "Answer marked correct", "Учитель ставит галочку");
    public static final Effect PENCIL_RUB = effect("pencil_rub", 2, "Pencil marks erased", "Ластик стирает ответ");
    public static final Effect CHART_OPEN = effect("chart_open", 2, "Patient file opens", "Открывается карта пациента");
    public static final Effect CHART_ACCEPT = effect("chart_accept", 2, "Entry confirmed", "Запись в карте подтверждена");
    public static final Effect CHART_REVIEW = effect("chart_review", 2, "Entry needs review", "Сигнал ошибки в карте");
    public static final Effect MONITOR_ON = effect("monitor_on", 2, "Monitor starts beeping", "Пищит монитор пациента");
    public static final Effect MONITOR_OFF = effect("monitor_off", 2, "Monitor powers down", "Монитор выключается");
    public static final Effect CART_OPEN = effect("cart_open", 2, "Medical drawer slides out", "Выдвигается медицинский ящик");
    public static final Effect CART_CLOSE = effect("cart_close", 2, "Medical drawer clicks shut", "Защёлкивается медицинский ящик");
    public static final Effect PACK_RUSTLE = effect("pack_rustle", 3, "Medicine boxes rustle", "Шуршат упаковки");
    public static final Effect BANDAGE_WRAP = effect("bandage_wrap", 3, "Bandage unrolls", "Разматывается бинт");
    public static final Effect KIT_CLASP = effect("kit_clasp", 2, "First aid kit opens", "Открывается аптечка");
    public static final Effect CUP_CLINK = effect("cup_clink", 2, "Cup clinks on saucer", "Звякает чашка");
    public static final Effect TRAY_SET = effect("tray_set", 2, "Tray set down", "Ставят поднос");
    public static final Effect ORDER_READY = effect("order_ready", 2, "Order bell rings", "Звенит звонок выдачи");
    public static final Effect COFFEE_SIP = effect("coffee_sip", 3, "Coffee sipped", "Глоток кофе");
    public static final Effect PASTRY_BITE = effect("pastry_bite", 3, "Pastry crunches", "Хрустит выпечка");

    public static final Effect STATION_CALL = effect("station_call", 2, "Station alarm rings", "Звенит пожарная тревога");
    public static final Effect STATION_RESET = effect("station_reset", 1, "Alarm reset clicks", "Щёлкает сброс тревоги");
    public static final Effect STATION_POLL = effect("station_poll", 2, "Dispatch console chirps", "Пульт принимает сводку");
    public static final Effect HYDRANT_TEST = effect("hydrant_test", 2, "Hydrant valve rattles", "Стучит клапан гидранта");
    public static final Effect HOSE_STREAM = effect("hose_stream", 3, "Hose sprays water", "Бьёт струя воды");
    public static final Effect HOSE_DRY = effect("hose_dry", 2, "Dry coupling clicks", "Щёлкает сухая муфта");
    public static final Effect POWDER_BURST = effect("powder_burst", 3, "Extinguisher hisses", "Шипит огнетушитель");
    public static final Effect AIR_VALVE = effect("air_valve", 2, "Regulator releases air", "Шипит редуктор баллона");
    public static final Effect BAY_DRAWER = effect("bay_drawer", 2, "Tool drawer slides", "Выдвигается ящик с инструментами");
    public static final Effect BAY_STOP = effect("bay_stop", 2, "Tool drawer latches", "Защёлкивается ящик с инструментами");

    public static final Effect ATM_READ = effect("atm_read", 2, "ATM reads card", "Банкомат считывает карту");
    public static final Effect ATM_PROMPT = effect("atm_prompt", 1, "ATM requests card", "Банкомат просит карту");
    public static final Effect BILL_FEED = effect("bill_feed", 3, "Cash counter runs", "Шуршат купюры в счётчике");
    public static final Effect TELLER_BELL = effect("teller_bell", 2, "Desk bell rings", "Звенит звонок у кассы");
    public static final Effect SAFE_OPEN = effect("safe_open", 2, "Safe bolts retract", "Отпирается сейф");
    public static final Effect SAFE_SHUT = effect("safe_shut", 2, "Safe locks", "Запирается сейф");

    public static final Effect PUMP_TEST = effect("pump_test", 2, "Fuel meter clicks", "Щёлкает счётчик колонки");
    public static final Effect COMPRESSOR_RUN = effect("compressor_run", 2, "Compressor runs", "Гудит компрессор");
    public static final Effect TIRE_VENT = effect("tire_vent", 3, "Tire hisses", "Из шины выходит воздух");
    public static final Effect TIRE_SET = effect("tire_set", 3, "Tire thuds", "Глухо стучит шина");
    public static final Effect TOOL_SLIDE = effect("tool_slide", 2, "Tools jingle", "Звякают инструменты");
    public static final Effect TOOL_LOCK = effect("tool_lock", 2, "Tool drawer shuts", "Захлопывается ящик тележки");

    public static final Effect DESK_CHIME = effect("desk_chime", 3, "Hotel bell rings", "Звенит звонок на стойке");
    public static final Effect ENCODE_CARD = effect("encode_card", 2, "Hotel desk issues keycard", "Стойка выдаёт карту");
    public static final Effect LOCK_ACCEPT = effect("lock_accept", 2, "Keycard accepted", "Замок принимает карту");
    public static final Effect LOCK_DENY = effect("lock_deny", 1, "Room locked", "Замок отклоняет карту");
    public static final Effect GUEST_CALL = effect("guest_call", 2, "Room chime sounds", "Звонят в номер");
    public static final Effect DOOR_GLIDE = effect("door_glide", 2, "Hotel door opens", "Раздвигается дверь номера");
    public static final Effect DOOR_SEAL = effect("door_seal", 2, "Hotel door closes", "Закрывается дверь номера");
    public static final Effect CASE_UNZIP = effect("case_unzip", 2, "Suitcase unzips", "Расстёгивается чемодан");
    public static final Effect CASE_ZIP = effect("case_zip", 2, "Suitcase zips shut", "Застёгивается чемодан");

    public static final Effect JACK_RAISE = effect("jack_raise", 2, "Pallet jack pumps", "Тележка поднимает груз");
    public static final Effect JACK_LOWER = effect("jack_lower", 2, "Pallet jack lowers", "Тележка опускает груз");
    public static final Effect ROLLER_RUN = effect("roller_run", 3, "Conveyor moves a shipment", "Шуршат ролики конвейера");
    public static final Effect ROLLER_STOP = effect("roller_stop", 2, "Conveyor stops", "Конвейер отклоняет отправку");
    public static final Effect DOCK_CALL = effect("dock_call", 2, "Beacon test sounds", "Сигнал погрузки");
    public static final Effect BIN_UNLATCH = effect("bin_unlatch", 2, "Bin opens", "Отщёлкивается замок контейнера");
    public static final Effect BIN_LATCH = effect("bin_latch", 2, "Bin closes", "Защёлкивается замок контейнера");

    public static final Effect PRESS_STROKE = effect("press_stroke", 3, "Hydraulic press stamps", "Срабатывает гидравлический пресс");
    public static final Effect MILL_CUT = effect("mill_cut", 3, "Milling spindle spins", "Гудит фрезерный станок");
    public static final Effect WELD_ARC = effect("weld_arc", 3, "Welding arc crackles", "Трещит сварочная дуга");
    public static final Effect BELT_DRIVE = effect("belt_drive", 2, "Factory belt runs", "Движется лента конвейера");
    public static final Effect BREAKER_ON = effect("breaker_on", 2, "Breaker closes", "Включается рубильник");
    public static final Effect BREAKER_OFF = effect("breaker_off", 2, "Breaker opens", "Выключается рубильник");
    public static final Effect VALVE_OPEN = effect("valve_open", 2, "Coolant valve opens", "Открывается вентиль");
    public static final Effect VALVE_CLOSE = effect("valve_close", 2, "Coolant valve closes", "Закрывается вентиль");

    public static final Effect VACANCY_START = effect("vacancy_start", 2, "Job kiosk opens", "Открывается список вакансий");
    public static final Effect MAP_SELECT = effect("map_select", 2, "City directory responds", "Звучит городской указатель");
    public static final Effect STAMP_PRESS = effect("stamp_press", 3, "Stamp strikes paper", "Ставит печать");
    public static final Effect ARCHIVE_SLIDE = effect("archive_slide", 2, "File drawer slides out", "Выдвигается архивный ящик");
    public static final Effect ARCHIVE_CATCH = effect("archive_catch", 2, "File drawer latches", "Закрывается архивный ящик");
    public static final Effect FILE_LIFT = effect("file_lift", 2, "Folders rustle", "Шуршат папки");
    public static final Effect FILE_RETURN = effect("file_return", 2, "Folders settle", "Папки ложатся в лоток");

    public static final Effect PLANTER_SET = effect("planter_set", 3, "Ceramic planter rattles", "Стук керамического кашпо");
    public static final Effect MODEL_LIGHT = effect("model_light", 3, "Display lights click on", "Включается подсветка макета");
    public static final Effect KEY_HOOK = effect("key_hook", 3, "Keys jingle on a hook", "Звенят ключи");
    public static final Effect PLAN_FLIP = effect("plan_flip", 2, "Plans turn on the easel", "Переворачивается план");
    public static final Effect BROCHURE = effect("brochure", 3, "Viewing sheet prints", "Печатается лист просмотра");
    public static final Effect PORTFOLIO_SLIDE = effect("portfolio_slide", 2, "Desk drawer slides out", "Выдвигается ящик стола");
    public static final Effect PORTFOLIO_STOP = effect("portfolio_stop", 2, "Desk drawer closes", "Задвигается ящик стола");

    public static final Effect FOUNTAIN_START = effect("fountain_start", 2, "Fountain starts", "Включается фонтан");
    public static final Effect FOUNTAIN_STOP = effect("fountain_stop", 2, "Fountain shuts off", "Выключается фонтан");
    public static final Effect FOUNTAIN_RIPPLE = effect("fountain_ripple", 3, "Water trickles into the bowl", "Вода журчит в чаше");
    public static final Effect LEAF_BRUSH = effect("leaf_brush", 3, "Leaves rustle", "Шуршит листва");
    public static final Effect ROOT_BALL = effect("root_ball", 2, "Shrub settles in the soil", "Куст высаживают в землю");
    public static final Effect STONE_SHIFT = effect("stone_shift", 2, "Stone slides", "Сдвигается камень");
    public static final Effect STONE_SET = effect("stone_set", 2, "Stone seats into place", "Укладывают камень");
    public static final Effect STONE_TAP = effect("stone_tap", 3, "Stone taps", "Стук по камню");

    public static final Effect SWING_LOCK = effect("swing_lock", 3, "Swing chains tighten", "Натягиваются цепи качелей");
    public static final Effect SWING_CREAK = effect("swing_creak", 4, "Swing pivots creak", "Посвистывают подвесы качелей");
    public static final Effect ROUND_ROLL = effect("round_roll", 3, "Roundabout turns", "Вращается карусель");
    public static final Effect SLIDE_GLIDE = effect("slide_glide", 2, "Clothes slide on plastic", "Шуршание на горке");
    public static final Effect MAT_STEP = effect("mat_step", 3, "Rubber cushions a step", "Шаг по резиновой плитке");
    public static final Effect STEP_PUMP = effect("step_pump", 2, "Stepper pedals pump", "Двигаются педали степпера");
    public static final Effect GRIP_BAR = effect("grip_bar", 2, "Hands grip the bar", "Скрип рукояток турника");

    public static final Effect ENTRY_KEY = effect("entry_key", 3, "Intercom key beeps", "Пищит клавиша домофона");
    public static final Effect ENTRY_CHIME = effect("entry_chime", 2, "Lobby handset rings", "Звонит трубка домофона");
    public static final Effect ENTRY_REPLY = effect("entry_reply", 2, "Intercom answers", "Слышен ответ домофона");
    public static final Effect PARCEL_OPEN = effect("parcel_open", 3, "Parcel locker opens", "Открывается шкаф для посылок");
    public static final Effect PARCEL_SHUT = effect("parcel_shut", 3, "Parcel locker shuts", "Закрывается шкаф для посылок");
    public static final Effect GRATE_STEP = effect("grate_step", 4, "Footsteps on grate", "Шаги по придверной решётке");

    public static final Effect SASH_SLIDE = effect("sash_slide", 3, "Window slides open", "Сдвигается створка окна");
    public static final Effect SASH_LATCH = effect("sash_latch", 3, "Window latch clicks", "Щёлкает оконная защёлка");
    public static final Effect LINE_HANG = effect("line_hang", 2, "Clothespins snap closed", "Щёлкают прищепки");
    public static final Effect LINE_FOLD = effect("line_fold", 2, "Laundry rustles", "Шуршит бельё");
    public static final Effect SHADE_OUT = effect("shade_out", 2, "Awning unrolls", "Разворачивается маркиза");
    public static final Effect SHADE_IN = effect("shade_in", 2, "Awning rolls up", "Сворачивается маркиза");
    public static final Effect DRAIN_DRIP = effect("drain_drip", 3, "Rain trickles from a pipe", "Капает из водостока");

    public static final Effect BAG_UNFOLD = effect("bag_unfold", 3, "Paper bag opens", "Раскрывают бумажный пакет");
    public static final Effect BAG_CREASE = effect("bag_crease", 3, "Paper bag folds", "Сминают край пакета");

    public static final Effect STITCH = effect("stitch", 3, "Sewing machine runs", "Строчит швейная машинка");

    public static final Effect BENCH_FLEX = effect("bench_flex", 3, "Bench boards flex", "Скрипят доски скамейки");
    public static final Effect POST_FIX = effect("post_fix", 2, "Steel post seats in place", "Встаёт в паз стальная опора");
    public static final Effect POST_FREE = effect("post_free", 2, "Steel fitting releases", "Размыкается крепление опоры");
    public static final Effect POST_TAP = effect("post_tap", 3, "Hollow pole rings", "Отзывается полая стойка");
    public static final Effect CAST_SET = effect("cast_set", 2, "Iron base settles", "Чугунная опора встаёт на место");
    public static final Effect CAST_LIFT = effect("cast_lift", 2, "Iron base lifts", "Приподнимается чугунная опора");
    public static final Effect CAST_TAP = effect("cast_tap", 3, "Cast iron knocks", "Глухо стучит чугун");
    public static final Effect ATM_KEY = effect("atm_key", 2, "ATM key clicks", "Щёлкает клавиша банкомата");
    public static final Effect ATM_CASH = effect("atm_cash", 2, "ATM dispenses notes", "Банкомат выдаёт купюры");
    public static final Effect ATM_DEPOSIT = effect("atm_deposit", 2, "ATM counts notes", "Банкомат пересчитывает купюры");
    public static final Effect ATM_DONE = effect("atm_done", 1, "Terminal confirms operation", "Терминал подтверждает операцию");
    public static final Effect ATM_ERROR = effect("atm_error", 1, "Terminal declines operation", "Терминал отклоняет операцию");

    public static final Effect RAIL_HANG = effect("rail_hang", 3, "Hanger settles on rail", "Вешают одежду на стойку");
    public static final Effect RAIL_TAKE = effect("rail_take", 3, "Clothing slides off hanger", "Снимают одежду с плечиков");

    private LCSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(LivingCities.id(name)));
    }

    private static Effect effect(String name, int takes, String en, String ru) {
        Effect effect = new Effect(register(name), takes, en, ru);
        EFFECTS.add(effect);
        return effect;
    }

    public static List<Effect> effects() {
        return List.copyOf(EFFECTS);
    }

    public record Effect(DeferredHolder<SoundEvent, SoundEvent> event, int takes, String en, String ru)
            implements Supplier<SoundEvent> {
        @Override
        public SoundEvent get() {
            return event.get();
        }

        public String subtitle() {
            return "subtitles.livingcities." + event.getId().getPath();
        }

        public void play(Level level, BlockPos pos, float volume) {
            if (!level.isClientSide()) {
                level.playSound(null, pos, get(), SoundSource.BLOCKS, volume, 1.0F);
            }
        }
    }
}
