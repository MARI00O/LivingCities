package dev.livingcities.datagen;

import dev.livingcities.config.LCConfigBuilder;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.phone.PhoneApp;
import dev.livingcities.phone.PhoneCase;
import dev.livingcities.phone.PhoneTier;

/**
 * English and Russian texts of the smartphone (Stage 11). Russian lines spoken by citizens avoid first-person past
 * tense verbs, so they read right whatever the citizen's gender.
 */
final class PhoneTranslations {
    /** Adds one translation. */
    @FunctionalInterface
    interface Adder {
        void add(String key, String en, String ru);
    }

    private final Adder out;

    private PhoneTranslations(Adder out) {
        this.out = out;
    }

    static void build(Adder out) {
        PhoneTranslations t = new PhoneTranslations(out);
        t.items();
        t.server();
        t.calls();
        t.messages();
        t.news();
        t.ui();
    }

    private void add(String key, String en, String ru) {
        out.add(key, en, ru);
    }

    /** Variant lists: English/Russian pairs, one pair per element. */
    private void variants(String[] keys, String... pairs) {
        if (pairs.length != keys.length * 2) {
            throw new IllegalStateException("Wrong number of variants for " + keys[0]);
        }
        for (int i = 0; i < keys.length; i++) {
            add(keys[i], pairs[i * 2], pairs[i * 2 + 1]);
        }
    }

    private void items() {
        add("item.livingcities.smartphone_lite", "Smartphone Lite", "Смартфон Lite");
        add("item.livingcities.smartphone_plus", "Smartphone Plus", "Смартфон Plus");
        add("item.livingcities.smartphone_pro", "Smartphone Pro", "Смартфон Pro");
        add("block.livingcities.phone_charger", "Phone Charger", "Зарядка для телефона");
        for (PhoneCase phoneCase : PhoneCase.values()) {
            String[] names = switch (phoneCase) {
                case BLACK -> new String[]{"Black", "Чёрный", "чёрный"};
                case WHITE -> new String[]{"White", "Белый", "белый"};
                case RED -> new String[]{"Red", "Красный", "красный"};
                case ORANGE -> new String[]{"Orange", "Оранжевый", "оранжевый"};
                case YELLOW -> new String[]{"Yellow", "Жёлтый", "жёлтый"};
                case GREEN -> new String[]{"Green", "Зелёный", "зелёный"};
                case BLUE -> new String[]{"Blue", "Синий", "синий"};
                case PINK -> new String[]{"Pink", "Розовый", "розовый"};
            };
            add("item.livingcities.phone_case_" + phoneCase.id(), names[0] + " Phone Case", names[1] + " чехол для телефона");
            add(phoneCase.translationKey(), names[0], names[2]);
        }
        add(PhoneTier.LITE.translationKey(), "Smartphone Lite", "Смартфон Lite");
        add(PhoneTier.PLUS.translationKey(), "Smartphone Plus", "Смартфон Plus");
        add(PhoneTier.PRO.translationKey(), "Smartphone Pro", "Смартфон Pro");
        add(LCPhoneLang.TIER_LITE_TOOLTIP, "Basic model: camera 640 px, 40 photos, the battery runs down fast.",
                "Базовая модель: камера 640 пикс., 40 фото, батарея садится быстро.");
        add(LCPhoneLang.TIER_PLUS_TOOLTIP, "Better battery and charging, camera 1280 px, 120 photos.",
                "Батарея и зарядка лучше, камера 1280 пикс., 120 фото.");
        add(LCPhoneLang.TIER_PRO_TOOLTIP, "Top model: long battery life, fast charging, full-size photos, 400 photos, express delivery.",
                "Флагман: долгая работа, быстрая зарядка, фото в полном размере, 400 фото, экспресс-доставка.");
        for (PhoneApp app : PhoneApp.values()) {
            String[] names = switch (app) {
                case HOME -> new String[]{"Home", "Главный экран"};
                case PHONE -> new String[]{"Phone", "Телефон"};
                case MESSAGES -> new String[]{"Messages", "Сообщения"};
                case BANK -> new String[]{"Bank", "Банк"};
                case SHOP -> new String[]{"Shop", "Магазин"};
                case HOMES -> new String[]{"Real Estate", "Недвижимость"};
                case JOBS -> new String[]{"Jobs", "Работа"};
                case MAP -> new String[]{"Map", "Карта"};
                case BUSINESS -> new String[]{"Business", "Бизнес"};
                case NEWS -> new String[]{"News", "Новости"};
                case CAMERA -> new String[]{"Camera", "Камера"};
                case GALLERY -> new String[]{"Gallery", "Галерея"};
                case SETTINGS -> new String[]{"Settings", "Настройки"};
            };
            add(app.translationKey(), names[0], names[1]);
        }
        add(LCPhoneLang.KEY_PHONE, "Smartphone", "Смартфон");
        add(LCPhoneLang.ITEM_BATTERY, "Battery: %s%%", "Батарея: %s%%");
        add(LCPhoneLang.ITEM_CASE, "Case: %s", "Чехол: %s");
        add(LCPhoneLang.ITEM_HINT, "Right-click or press %s to use", "ПКМ или клавиша %s — открыть");
        add(LCPhoneLang.CASE_TOOLTIP, "Put it on in the phone: Settings → Case", "Надевается в телефоне: Настройки → Чехол");
        add(LCPhoneLang.CHARGER_TOOLTIP, "Right-click with a phone to charge it, empty hand to take it back",
                "ПКМ с телефоном — поставить на зарядку, пустой рукой — забрать");
        add(LCPhoneLang.CHARGER_EMPTY, "Put a phone on the charger (right-click with it).", "Положите телефон на зарядку (ПКМ с ним в руке).");
        add(LCPhoneLang.CHARGER_PLACED, "The phone is charging: %s%%", "Телефон заряжается: %s%%");
        add(LCPhoneLang.CHARGER_STATUS, "Charging: %s%%. Sneak + right-click with an empty hand to take it.",
                "Заряд: %s%%. Shift + ПКМ пустой рукой — забрать.");
        add(LCPhoneLang.CHARGER_TAKEN, "Phone taken: %s%%", "Телефон забран: %s%%");
    }

    private void server() {
        add(LCPhoneLang.NO_PHONE, "You have no smartphone. Buy one at a gas station or in the online shop.",
                "У вас нет смартфона. Его можно купить на заправке или в интернет-магазине.");
        add(LCPhoneLang.BATTERY_DEAD, "The battery is dead. Put the phone on a charger.", "Батарея разряжена. Поставьте телефон на зарядку.");
        add(LCPhoneLang.BATTERY_DIED, "Your phone switched off: the battery is empty.", "Телефон выключился: батарея села.");
        add(LCPhoneLang.BATTERY_LOW, "Phone battery low: %s%%", "Батарея телефона садится: %s%%");
        add(LCPhoneLang.STARTER_PHONE, "You got a Smartphone Lite! Press %s to open it.", "Вам выдан Смартфон Lite! Нажмите %s, чтобы открыть его.");
        add(LCPhoneLang.CASE_NONE, "You have no case of that colour.", "У вас нет чехла такого цвета.");
        add(LCPhoneLang.CASE_PUT_ON, "Case on: %s", "Чехол надет: %s");
        add(LCPhoneLang.BANK_RECEIVED, "%s sent you %s.", "%s перевёл(а) вам %s.");
        add(LCPhoneLang.BANK_OFFLINE_RECEIVED, "While you were away, %s sent you %s.", "Пока вас не было, %s перевёл(а) вам %s.");
        add(LCPhoneLang.BANK_SENT_OFFLINE, "Sent %s to %s. They get it when they come back.", "%s отправлено игроку %s. Деньги придут, когда он(а) зайдёт.");
        add(LCPhoneLang.CONTACT_POLICE, "Police", "Полиция");
        add(LCPhoneLang.CONTACT_POLICE_SUB, "Emergency · 112", "Экстренный вызов · 112");
        add(LCPhoneLang.CONTACT_AMBULANCE, "Ambulance", "Скорая помощь");
        add(LCPhoneLang.CONTACT_AMBULANCE_SUB, "Emergency · 103", "Экстренный вызов · 103");
        add(LCPhoneLang.CONTACT_TAXI, "City Taxi", "Городское такси");
        add(LCPhoneLang.CONTACT_TAXI_SUB, "Any address in town", "Любой адрес в городе");
        add(LCPhoneLang.CONTACT_FIANCE, "Fiancé(e)", "Жених / невеста");
        add(LCPhoneLang.CONTACT_ONLINE, "Online", "В сети");
        add(LCPhoneLang.CONTACT_OFFLINE, "Offline", "Не в сети");
        add(LCPhoneLang.CONTACT_UNKNOWN, "Unknown", "Неизвестный");
        add(LCPhoneLang.THREAD_BANK, "Bank", "Банк");
        add(LCPhoneLang.THREAD_SHOP, "Online Shop", "Интернет-магазин");
        add(LCPhoneLang.THREAD_CITY, "City Hall", "Мэрия");
        add(LCPhoneLang.MAP_MEETUP, "Meeting: %s", "Встреча: %s");
        add(LCPhoneLang.MAP_PIN_ADDED, "Pin saved: %s", "Метка сохранена: %s");
        add(LCPhoneLang.MAP_PIN_DEFAULT, "Pin %s", "Метка %s");
        add(LCPhoneLang.MAP_PIN_LIMIT, "No more than %s pins.", "Не больше %s меток.");
        add(LCPhoneLang.MAP_ROUTE_LABEL, "Destination", "Пункт назначения");
        add(LCPhoneLang.MAP_ROUTE_STARTED, "Route to %s: %s m", "Маршрут: %s, %s м");
        add(LCPhoneLang.MAP_SHARED, "Your location is visible to %s for %s min.", "%s видит ваше местоположение %s мин.");
        add(LCPhoneLang.NOTIFY_MISSED_CALL, "Missed call", "Пропущенный вызов");
        add(LCPhoneLang.NOTIFY_SHARING, "%s shares their location", "%s делится местоположением");
        add(LCPhoneLang.NOTIFY_SHARING_TEXT, "Visible on your map for %s min.", "Видно на вашей карте %s мин.");
        add(LCPhoneLang.NOTIFY_ACHIEVEMENT, "%s has news", "Новости от %s");
        add(LCPhoneLang.SHOP_ELECTRONICS, "Electronics", "Электроника");
        add(LCPhoneLang.SHOP_CART_EMPTY, "The cart is empty.", "Корзина пуста.");
        add(LCPhoneLang.SHOP_NO_MONEY, "Not enough money on the account", "Недостаточно денег на счёте");
        add(LCPhoneLang.SHOP_NO_HOME, "Choose a home for mailbox delivery, or use the courier.",
                "Выберите дом для доставки в почтовый ящик или закажите курьера.");
        add(LCPhoneLang.SHOP_TOO_MANY, "No more than %s open orders.", "Не больше %s активных заказов.");
        add(LCPhoneLang.SHOP_ORDERED, "Order #%s placed, arrives in about %s min.", "Заказ №%s оформлен, доставка примерно через %s мин.");
        add(LCPhoneLang.SHOP_PLACED_MAILBOX, "Order #%s for %s goes to your mailbox in about %s min.",
                "Заказ №%s на %s придёт в почтовый ящик примерно через %s мин.");
        add(LCPhoneLang.SHOP_PLACED_COURIER, "Order #%s for %s: a courier brings it in about %s min.",
                "Заказ №%s на %s: курьер привезёт его примерно через %s мин.");
        add(LCPhoneLang.SHOP_DELIVERED_MAILBOX, "Order #%s is in the mailbox: %s", "Заказ №%s лежит в почтовом ящике: %s");
        add(LCPhoneLang.SHOP_DELIVERED_COURIER, "The courier handed over order #%s.", "Курьер передал заказ №%s.");
        add(LCPhoneLang.SHOP_COURIER_HERE, "Courier: order #%s delivered!", "Курьер: заказ №%s доставлен!");
        add(LCPhoneLang.SHOP_MAILBOX_FULL, "The mailbox was full: the rest of order #%s waits at the agency.",
                "Почтовый ящик переполнен: остаток заказа №%s ждёт в агентстве.");
    }

    private void calls() {
        add(LCPhoneLang.CALL_ALREADY, "You are already on a call.", "Вы уже разговариваете.");
        add(LCPhoneLang.CALL_UNKNOWN, "This number is not in service.", "Набранный номер не обслуживается.");
        add(LCPhoneLang.CALL_JOB_HELLO, "Hello! We're hiring for the position of %s. We pay %s per hour. The shift runs from %s to %s.",
                "Здравствуйте! У нас открыта вакансия «%s». Платим %s в час. Смена с %s до %s.");
        add(LCPhoneLang.CALL_JOB_NO_ADDRESS, "We have no address nearby. Call again after reading a local job notice.",
                "Рядом нет подходящего места работы. Найдите наше объявление на доске и перезвоните.");
        add(LCPhoneLang.OPT_JOB_ROUTE, "Show on GPS", "Показать на GPS");
        add(LCPhoneLang.OPT_JOB_DETAILS, "Job details", "Условия работы");
        add(LCPhoneLang.CALL_UNAVAILABLE, "The subscriber is unavailable.", "Абонент недоступен.");
        add(LCPhoneLang.CALL_BUSY, "The line is busy.", "Линия занята.");
        add(LCPhoneLang.CALL_DECLINED, "The call was declined.", "Вызов отклонён.");
        add(LCPhoneLang.CALL_NO_ANSWER, "No answer.", "Никто не ответил.");
        add(LCPhoneLang.CALL_MISSED, "Missed call.", "Пропущенный вызов.");
        add(LCPhoneLang.CALL_OTHER_HUNG_UP, "The other side hung up.", "Собеседник положил трубку.");
        add(LCPhoneLang.CALL_ENDED, "Call ended", "Звонок завершён");
        add(LCPhoneLang.CALL_ANGRY, "Don't call me. Not now.", "Не звони мне. Не сейчас.");
        add(LCPhoneLang.CALL_AT_WORK, "Sorry, I'm at work, can't talk. Text me!", "Извини, я на работе, не могу говорить. Напиши!");
        add(LCPhoneLang.CALL_FAMILY_FINE, "Everything's fine at home, don't worry!", "Дома всё хорошо, не волнуйся!");
        add(LCPhoneLang.CALL_FAMILY_NEED, "Could you come home? We need: %s.", "Можешь заехать домой? Нужно: %s.");
        add(LCPhoneLang.CALL_HELP_ASKED, "You already asked today. Maybe tomorrow!", "Сегодня ты уже спрашивал(а). Может, завтра!");
        add(LCPhoneLang.CALL_HELP_NONE, "Thanks, I don't need anything right now.", "Спасибо, мне сейчас ничего не нужно.");
        add(LCPhoneLang.CALL_HELP_TEXTED, "Actually, yes! I'll text you the details.", "Вообще-то да! Сейчас напишу подробности.");
        add(LCPhoneLang.CALL_MEET_ALREADY, "We already have plans, see you there!", "У нас уже есть планы, увидимся там!");
        add(LCPhoneLang.CALL_MEET_NO, "Not today, sorry. Another time?", "Сегодня никак, извини. В другой раз?");
        add(LCPhoneLang.CALL_MEET_YES, "Sure! Let's meet: %s. I'll send you the place.", "Давай! Встретимся: %s. Сейчас пришлю место.");
        add(LCPhoneLang.MEET_PLACE_HOME, "near my home", "у моего дома");
        add(LCPhoneLang.OPT_CHAT, "Just chat", "Просто поболтать");
        add(LCPhoneLang.OPT_MEET, "Let's meet up", "Давай встретимся");
        add(LCPhoneLang.OPT_HELP, "Need any help?", "Нужна помощь?");
        add(LCPhoneLang.OPT_ROMANCE, "Say something sweet", "Сказать что-то нежное");
        add(LCPhoneLang.OPT_FAMILY, "How are things at home?", "Как дела дома?");
        add(LCPhoneLang.OPT_BYE, "Goodbye", "Попрощаться");
        add(LCPhoneLang.OPT_POLICE_FINE, "Pay the fine (%s)", "Оплатить штраф (%s)");
        add(LCPhoneLang.OPT_POLICE_SURRENDER, "Turn myself in", "Сдаться полиции");
        add(LCPhoneLang.OPT_POLICE_PATROL, "Send a patrol to me", "Прислать патруль");
        add(LCPhoneLang.OPT_AMBULANCE, "Send an ambulance (%s)", "Вызвать скорую (%s)");
        add(LCPhoneLang.OPT_TAXI, "%s — %s", "%s — %s");
        add(LCPhoneLang.POLICE_HELLO, "Police, what's your emergency?", "Полиция, что у вас случилось?");
        add(LCPhoneLang.POLICE_NO_FINE, "You have no unpaid fines.", "Неоплаченных штрафов у вас нет.");
        add(LCPhoneLang.POLICE_FINE_PAID, "The fine of %s is paid. Have a good day.", "Штраф %s оплачен. Хорошего дня.");
        add(LCPhoneLang.POLICE_SURRENDER, "Stay where you are, an officer is on the way.", "Оставайтесь на месте, к вам выехал сотрудник.");
        add(LCPhoneLang.POLICE_PATROL, "A patrol is on its way to you.", "Патруль уже едет к вам.");
        add(LCPhoneLang.POLICE_ARRIVED, "The officer is here.", "Сотрудник полиции на месте.");
        add(LCPhoneLang.AMBULANCE_HELLO, "Ambulance, what happened?", "Скорая помощь, что случилось?");
        add(LCPhoneLang.AMBULANCE_SENT, "A paramedic is on the way. Stay where you are.", "Фельдшер уже едет. Оставайтесь на месте.");
        add(LCPhoneLang.AMBULANCE_BUSY, "All crews are busy. Call back in %s s.", "Все бригады заняты. Перезвоните через %s с.");
        add(LCPhoneLang.AMBULANCE_NO_MONEY, "The call costs %s, your account is short.", "Вызов стоит %s, на счёте не хватает денег.");
        add(LCPhoneLang.AMBULANCE_ARRIVED, "The paramedic is here.", "Фельдшер на месте.");
        add(LCPhoneLang.AMBULANCE_HEALED, "The paramedic patched you up.", "Фельдшер оказал вам помощь.");
        add(LCPhoneLang.TAXI_HELLO, "City Taxi! Where to?", "Городское такси! Куда едем?");
        add(LCPhoneLang.TAXI_HELLO_NOWHERE, "City Taxi! Sorry, no addresses near you yet.", "Городское такси! Извините, рядом с вами пока нет адресов.");
        add(LCPhoneLang.TAXI_ALREADY, "Your taxi is already on the way.", "Такси уже едет к вам.");
        add(LCPhoneLang.TAXI_COMING, "The car arrives in %s s. Friends next to you can ride along.",
                "Машина будет через %s с. Друзья рядом с вами могут поехать вместе.");
        add(LCPhoneLang.TAXI_NO_MONEY, "The ride costs %s, your account is short.", "Поездка стоит %s, на счёте не хватает денег.");
        add(LCPhoneLang.TAXI_ARRIVED, "The taxi is here. Going to: %s", "Такси приехало. Едем: %s");
        add(LCPhoneLang.TAXI_DONE, "Arrived: %s", "Приехали: %s");
        add(LCPhoneLang.TAXI_HOME, "Home: %s", "Домой: %s");
        add(LCPhoneLang.TAXI_JOB, "Work: %s", "На работу: %s");
        add(LCPhoneLang.TAXI_PIN, "Pin: %s", "Метка: %s");
        add(LCPhoneLang.TAXI_FRIEND, "To %s", "К игроку %s");
        add(LCPhoneLang.TAXI_CITY, "Centre of %s", "Центр: %s");
        variants(LCPhoneLang.CALL_HELLO,
                "Hello? Oh, it's you, %s.", "Алло? А, это ты, %s.",
                "Yes, hello!", "Да, слушаю!",
                "Hi, %s. What's up?", "Привет, %s. Что такое?");
        variants(LCPhoneLang.CALL_HELLO_FRIEND,
                "%s! Great to hear you!", "%s! Рад(а) тебя слышать!",
                "Hey, %s! How are you?", "Эй, %s! Как ты?",
                "Oh, hi! I was just thinking about you.", "О, привет! Как раз думаю о тебе.",
                "%s, hi! What's new?", "%s, привет! Что нового?");
        variants(LCPhoneLang.CALL_HELLO_LOVE,
                "Hi, sweetheart! %s, I miss you.", "Привет, солнце! %s, скучаю по тебе.",
                "There you are! My favourite voice.", "Вот и ты! Мой любимый голос.",
                "%s! I hoped you'd call.", "%s! Так и знал(а), что позвонишь.");
        variants(LCPhoneLang.CALL_CHAT,
                "The weather's nice today, isn't it?", "Погода сегодня хорошая, правда?",
                "Work is busy, but I'm fine. And you?", "На работе завал, но я в порядке. А ты?",
                "There's a new café in town, have you seen it?", "В городе новое кафе, видел(а)?",
                "My neighbour's dog is barking again, ha-ha.", "Соседская собака опять лает, ха-ха.",
                "Prices at the store keep climbing!", "Цены в магазине всё растут!",
                "It's always nice to hear from you.", "С тобой всегда приятно поговорить.");
        variants(LCPhoneLang.CALL_ROMANCE,
                "You make my day better. ♥", "С тобой мой день лучше. ♥",
                "Stop it, I'm blushing!", "Перестань, я краснею!",
                "I can't wait to see you.", "Жду не дождусь нашей встречи.",
                "You're sweet. Really.", "Ты милый человек. Правда.");
        variants(LCPhoneLang.CALL_BYE,
                "Bye! Call again.", "Пока! Звони ещё.",
                "Talk to you later!", "Созвонимся!",
                "Take care!", "Береги себя!");
    }

    private void messages() {
        add(LCPhoneLang.MSG_ACCEPT_REPLY, "Deal!", "Договорились!");
        add(LCPhoneLang.MSG_DECLINE_REPLY, "Sorry, I can't.", "Извини, не смогу.");
        add(LCPhoneLang.MSG_DECLINED_ANSWER, "No problem, another time.", "Ничего страшного, в другой раз.");
        add(LCPhoneLang.MSG_QUEST, "Could you help me? %s — I'll give %s.", "Можешь помочь? %s — отблагодарю: %s.");
        add(LCPhoneLang.MSG_QUEST_GONE, "That request is no longer open.", "Эта просьба уже неактуальна.");
        add(LCPhoneLang.MSG_QUEST_STARTED, "New task: %s", "Новое задание: %s");
        add(LCPhoneLang.MSG_QUEST_THANKS, "Thank you so much! I'm counting on you.", "Огромное спасибо! Рассчитываю на тебя.");
        add(LCPhoneLang.MSG_INVITE, "Want to meet up? %s. Come over!", "Встретимся? %s. Приходи!");
        add(LCPhoneLang.MSG_MEET_AGREED, "See you: %s. Here's the place.", "До встречи: %s. Вот место.");
        add(LCPhoneLang.MSG_MEET_SEE_YOU, "Great, see you soon!", "Отлично, до скорого!");
        add(LCPhoneLang.MSG_MEET_REMINDER, "I'm already here, where are you?", "Я уже на месте, ты где?");
        add(LCPhoneLang.MSG_MEET_MISSED, "Too bad you couldn't come...", "Жаль, что не получилось встретиться...");
        add(LCPhoneLang.MSG_MISSED_CALL, "Sorry, couldn't answer. What's up?", "Прости, не могу ответить. Что случилось?");
        add(LCPhoneLang.MSG_FAMILY_FOOD, "We're out of food at home. Could you bring some?", "Дома закончилась еда. Привезёшь что-нибудь?");
        add(LCPhoneLang.MSG_FAMILY_FUN, "It's so boring at home... Let's do something fun!", "Дома так скучно... Давай займёмся чем-нибудь интересным!");
        add(LCPhoneLang.MSG_FAMILY_ATTENTION, "We miss you. Come home soon!", "Мы скучаем. Возвращайся скорее!");
        add(LCPhoneLang.MSG_LOCATION, "%s shared a location: %s, %s, %s", "%s делится местоположением: %s, %s, %s");
        add(LCPhoneLang.MSG_INVITED_HOME, "%s invites you home!", "%s приглашает вас в гости!");
        add(LCPhoneLang.MSG_INVITE_SENT, "Invitation sent to %s.", "Приглашение отправлено: %s.");
        add(LCPhoneLang.MSG_PLAYER_OFFLINE, "The player is offline.", "Игрок не в сети.");
        add(LCPhoneLang.MEET_HELLO, "There you are, %s! So glad you came.", "Вот и ты, %s! Так рад(а) тебя видеть.");
        add(LCPhoneLang.MEET_DONE, "You met %s (+%s friendship)", "Встреча с %s (+%s к дружбе)");
        variants(LCPhoneLang.MSG_REPLY,
                "Haha, true!", "Ха-ха, точно!",
                "Got it, %s.", "Понятно, %s.",
                "Okay!", "Хорошо!",
                "Thanks for writing!", "Спасибо, что пишешь!",
                "Interesting... tell me more later.", "Интересно... потом расскажешь подробнее.",
                "Sure thing, %s.", "Конечно, %s.");
        variants(LCPhoneLang.MSG_REPLY_LOVE,
                "♥ Thinking of you, %s.", "♥ Думаю о тебе, %s.",
                "You always know how to make me smile.", "Ты всегда умеешь меня рассмешить.",
                "Miss you already!", "Уже скучаю!",
                "See you soon, dear. ♥", "До скорого, дорогой человек. ♥");
        variants(LCPhoneLang.MSG_REPLY_QUESTION,
                "Hmm, good question! I'm not sure.", "Хм, хороший вопрос! Не уверен(а).",
                "Yes, I think so.", "Да, думаю, да.",
                "No, probably not.", "Нет, наверное, нет.",
                "Let me think about it, %s.", "Дай подумать, %s.");
        variants(LCPhoneLang.MSG_SMALLTALK,
                "Hi, %s! How's your day going?", "Привет, %s! Как проходит день?",
                "Did you see the news today?", "Видел(а) сегодня новости?",
                "Hey! I just remembered you. How are you?", "Привет! Вспомнилось о тебе. Как дела?",
                "The sunset is beautiful today.", "Сегодня такой красивый закат.",
                "%s, let's grab a coffee sometime!", "%s, давай как-нибудь выпьем кофе!",
                "Work, work, work... Tell me something good!", "Работа, работа... Расскажи что-нибудь хорошее!",
                "How's your new place?", "Как тебе на новом месте?",
                "Just wanted to say hi!", "Просто захотелось написать!");
    }

    private void news() {
        add(LCPhoneLang.NEWS_OUR_TOWN, "our town", "наш город");
        add(LCPhoneLang.NEWS_SALE, "Sale at %s: −%s%% today only in %s!", "Распродажа: %s — скидки −%s%% только сегодня, %s!");
        add(LCPhoneLang.NEWS_TOO_FAST, "Not so fast: one post per minute.", "Не так быстро: одна запись в минуту.");
        add(LCPhoneLang.NEWS_WEATHER_RAIN, "Weather: rain all day, %s°C. Take an umbrella!", "Погода: весь день дождь, %s°C. Возьмите зонт!");
        add(LCPhoneLang.NEWS_WEATHER_STORM, "Storm warning! Thunder and heavy rain, %s°C. Stay indoors.",
                "Штормовое предупреждение! Гроза и ливень, %s°C. Оставайтесь дома.");
        variants(LCPhoneLang.NEWS_WEATHER_SUN,
                "Weather: sunny, %s°C. A perfect day for a walk!", "Погода: солнечно, %s°C. Отличный день для прогулки!",
                "Weather: clear sky, up to %s°C.", "Погода: ясно, до %s°C.",
                "Weather: light clouds, %s°C, no rain expected.", "Погода: малооблачно, %s°C, без осадков.");
        variants(LCPhoneLang.NEWS_CITY,
                "The mayor of %s promises new street lamps this month.", "Мэр города %s обещает новые фонари в этом месяце.",
                "A new bench appeared in the park of %s. Residents are happy.", "В парке города %s появилась новая скамейка. Жители довольны.",
                "Traffic jam in %s: drivers ask for a second road.", "Пробка в городе %s: водители просят вторую дорогу.",
                "%s hosts a street festival this weekend!", "В городе %s на выходных уличный фестиваль!",
                "Police of %s report a quiet night.", "Полиция города %s сообщает о спокойной ночи.",
                "The school of %s collects books for the library.", "Школа города %s собирает книги для библиотеки.",
                "Cats of %s: who feeds them all?", "Коты города %s: кто их всех кормит?",
                "Hospital of %s: get a flu shot in time!", "Больница города %s: сделайте прививку от гриппа вовремя!");
        variants(LCPhoneLang.NEWS_MARKET,
                "Market: housing prices in %s rose by %s%%.", "Рынок: цены на жильё в городе %s выросли на %s%%.",
                "Market: rents in %s fell by %s%% this week.", "Рынок: аренда в городе %s подешевела на %s%% за неделю.",
                "Business: shops of %s report %s%% more sales.", "Бизнес: магазины города %s продают на %s%% больше.",
                "Jobs: %s needs workers, wages up %s%%.", "Работа: городу %s нужны работники, зарплаты выросли на %s%%.");
        add(LCPhoneLang.NEWS_ACH_PROPERTY, "Got a new place: %s", "Новое жильё: %s");
        add(LCPhoneLang.NEWS_ACH_WEDDING, "Just married %s! ♥", "Свадьба с %s! ♥");
        add(LCPhoneLang.NEWS_ACH_BABY, "Welcome to the world, %s!", "Добро пожаловать в мир, %s!");
        add(LCPhoneLang.NEWS_ACH_ADOPTED, "Our family has grown: welcome, %s!", "Наша семья стала больше: добро пожаловать, %s!");
        add(LCPhoneLang.NEWS_ACH_PROMOTED, "Promoted to %s at %s!", "Повышение: %s, %s!");
        add(LCPhoneLang.NEWS_ACH_QUEST, "Helped out: %s ✔", "Помощь горожанам: %s ✔");
    }

    private void ui() {
        add(LCPhoneLang.UI_TITLE, "Smartphone", "Смартфон");
        add(LCPhoneLang.UI_LOADING, "Loading", "Загрузка");
        add(LCPhoneLang.UI_DAY, "Day %s", "День %s");
        add(LCPhoneLang.UI_AGO_NOW, "now", "сейчас");
        add(LCPhoneLang.UI_AGO_MIN, "%s min", "%s мин");
        add(LCPhoneLang.UI_AGO_HOUR, "%s h", "%s ч");
        add(LCPhoneLang.UI_AGO_DAY, "%s d", "%s д");
        add(LCPhoneLang.UI_OPEN, "Open", "Открыть");
        add(LCPhoneLang.UI_CLOSE, "Close", "Закрыть");
        add(LCPhoneLang.UI_ROUTE, "Route", "Маршрут");
        add(LCPhoneLang.UI_DELETE, "Delete", "Удалить");
        add(LCPhoneLang.UI_DELETE_CONFIRM, "Delete for good?", "Точно удалить?");
        add(LCPhoneLang.UI_ACCEPT, "Accept", "Принять");
        add(LCPhoneLang.UI_DECLINE, "Decline", "Отказаться");
        add(LCPhoneLang.UI_PAY, "Pay", "Оплатить");
        add(LCPhoneLang.UI_YOU, "You: %s", "Вы: %s");
        add(LCPhoneLang.UI_SEARCH, "Search", "Поиск");
        add(LCPhoneLang.UI_NOTICE_OPEN, "%s — open the phone", "%s — открыть телефон");
        // Phone app
        add(LCPhoneLang.UI_CONTACTS, "Contacts", "Контакты");
        add(LCPhoneLang.UI_RECENTS, "Recents", "Недавние");
        add(LCPhoneLang.UI_KEYPAD, "Keypad", "Клавиатура");
        variants(LCPhoneLang.UI_CONTACT_GROUPS,
                "SERVICES", "СЛУЖБЫ",
                "FAMILY", "СЕМЬЯ",
                "PEOPLE YOU KNOW", "ЗНАКОМЫЕ",
                "PLAYERS", "ИГРОКИ");
        add(LCPhoneLang.UI_HIDE, "Hide", "Скрыть");
        add(LCPhoneLang.UI_UNHIDE, "Show hidden contacts (%s)", "Показать скрытые контакты (%s)");
        add(LCPhoneLang.UI_NO_CALLS, "No calls yet.", "Звонков пока нет.");
        add(LCPhoneLang.UI_CALL_OUTGOING, "Outgoing", "Исходящий");
        add(LCPhoneLang.UI_CALL_INCOMING_SHORT, "Incoming", "Входящий");
        add(LCPhoneLang.UI_CALL_MISSED, "Missed", "Пропущенный");
        add(LCPhoneLang.UI_CALL_DIALING, "Calling…", "Вызов…");
        add(LCPhoneLang.UI_CALL_RINGING, "Ringing…", "Идут гудки…");
        add(LCPhoneLang.UI_CALL_INCOMING, "Incoming call", "Входящий звонок");
        add(LCPhoneLang.UI_CALL_PRESS_KEY, "%s — answer", "%s — ответить");
        add(LCPhoneLang.UI_CALL_SAY, "Say something…", "Скажите что-нибудь…");
        // Messages
        add(LCPhoneLang.UI_NEW_MESSAGE, "New message", "Новое сообщение");
        add(LCPhoneLang.UI_NO_MESSAGES, "No messages yet. Write to a friend from Contacts!", "Сообщений пока нет. Напишите другу из контактов!");
        add(LCPhoneLang.UI_TYPE_MESSAGE, "Message", "Сообщение");
        add(LCPhoneLang.UI_SHARE_LOCATION, "Share location", "Где я");
        add(LCPhoneLang.UI_INVITE_HOME, "Invite home", "Позвать в гости");
        add(LCPhoneLang.UI_SHOW_WAY, "Show the way", "Проложить путь");
        variants(LCPhoneLang.UI_MSG_STATES,
                "Open", "Ожидает",
                "✔ Accepted", "✔ Принято",
                "✖ Declined", "✖ Отклонено",
                "Expired", "Неактуально");
        // Bank
        add(LCPhoneLang.UI_BANK_FINE, "Fine: %s", "Штраф: %s");
        add(LCPhoneLang.UI_BANK_OFFLINE_HINT, "You can send money to players who are offline: they get it when they come back.",
                "Можно отправить деньги игроку не в сети: он получит их, когда зайдёт.");
        // Shop
        add(LCPhoneLang.UI_SHOP_CATALOG, "Catalog", "Каталог");
        add(LCPhoneLang.UI_SHOP_CART, "Cart (%s)", "Корзина (%s)");
        add(LCPhoneLang.UI_SHOP_ORDERS, "Orders (%s)", "Заказы (%s)");
        add(LCPhoneLang.UI_SHOP_EMPTY, "The shop has nothing for sale right now.", "В магазине сейчас ничего нет.");
        add(LCPhoneLang.UI_SHOP_FURNITURE, "Furniture catalog", "Каталог мебели");
        add(LCPhoneLang.UI_SHOP_MAILBOX, "Mailbox", "В почтовый ящик");
        add(LCPhoneLang.UI_SHOP_COURIER, "Courier", "Курьером");
        add(LCPhoneLang.UI_SHOP_COURIER_HINT, "A courier finds you wherever you are", "Курьер найдёт вас, где бы вы ни были");
        add(LCPhoneLang.UI_SHOP_TOTAL, "Total: %s", "Итого: %s");
        add(LCPhoneLang.UI_SHOP_FEE, " (delivery %s)", " (доставка %s)");
        add(LCPhoneLang.UI_SHOP_ETA, "Delivery in ~%s min", "Доставка через ~%s мин");
        add(LCPhoneLang.UI_SHOP_PLACE, "Place order", "Оформить заказ");
        add(LCPhoneLang.UI_SHOP_NO_ORDERS, "No open orders.", "Активных заказов нет.");
        add(LCPhoneLang.UI_SHOP_ORDER_LINE, "Order #%s · %s pcs", "Заказ №%s · %s шт.");
        add(LCPhoneLang.UI_SHOP_ARRIVES, "Arrives in %s", "Прибудет через %s");
        add(LCPhoneLang.UI_SHOP_ON_WAY, "Arriving now…", "Уже подъезжает…");
        // Real estate
        add(LCPhoneLang.UI_HOMES_LISTINGS, "Listings", "Объявления");
        add(LCPhoneLang.UI_HOMES_MAP, "City map", "Карта города");
        add(LCPhoneLang.UI_HOMES_MANAGE, "Manage", "Управление");
        add(LCPhoneLang.UI_HOMES_NONE, "You have no property yet. Look at the listings!", "У вас пока нет недвижимости. Загляните в объявления!");
        add(LCPhoneLang.UI_HOMES_REMOTE_OFF, "Buying and renting is done at a real estate agency on this server.",
                "На этом сервере покупка и аренда — только в агентстве недвижимости.");
        add(LCPhoneLang.UI_HOMES_BEDS, "Beds: %s", "Спальных мест: %s");
        add(LCPhoneLang.UI_HOMES_RENT, "Rent %s/day", "Аренда %s/день");
        add(LCPhoneLang.UI_HOMES_DEBT, "Debt: %s", "Долг: %s");
        add(LCPhoneLang.UI_HOMES_MAIL, "Mailbox: %s items", "В почтовом ящике: %s шт.");
        // Jobs
        add(LCPhoneLang.UI_JOBS_CENTER, "Job center: vacancies", "Центр занятости: вакансии");
        add(LCPhoneLang.UI_JOBS_REMOTE_OFF, "Applying for jobs is done at a job board on this server.",
                "На этом сервере устроиться можно только у доски вакансий.");
        add(LCPhoneLang.UI_JOBS_NONE, "You have no job yet.", "У вас пока нет работы.");
        add(LCPhoneLang.UI_JOBS_LEVEL, "level %s", "уровень %s");
        add(LCPhoneLang.UI_JOBS_SHIFT, "Shift %s · %s", "Смена %s · %s");
        add(LCPhoneLang.UI_JOBS_EARNED, "Earned %s in %s shifts", "Заработано %s за смен: %s");
        // Map
        add(LCPhoneLang.UI_MAP_HINT, "Drag, zoom with the wheel, tap a place", "Тяните карту, колесо — масштаб, нажмите на место");
        add(LCPhoneLang.UI_MAP_PIN, "Save pin", "Сохранить метку");
        add(LCPhoneLang.UI_MAP_PIN_HERE, "Pin here", "Метка здесь");
        add(LCPhoneLang.UI_MAP_PIN_NAME, "Pin name", "Название метки");
        add(LCPhoneLang.UI_MAP_SHARE, "Share", "Поделиться");
        add(LCPhoneLang.UI_MAP_SHARE_BUTTON, "Share", "Показать");
        add(LCPhoneLang.UI_MAP_STOP, "Stop", "Скрыть");
        add(LCPhoneLang.UI_MAP_SHARE_HINT, "Your live location shows on the friend's map for %s min.",
                "Ваше местоположение будет видно на карте друга %s мин.");
        add(LCPhoneLang.UI_MAP_SHARING_LEFT, "Sharing · %s left", "Видно · осталось %s");
        add(LCPhoneLang.UI_MAP_NO_PLAYERS, "No other players online.", "Других игроков в сети нет.");
        add(LCPhoneLang.UI_MAP_OVERWORLD, "No signal: the map works in the Overworld only.", "Нет сигнала: карта работает только в Верхнем мире.");
        // Business
        add(LCPhoneLang.UI_BUSINESS_NONE, "You have no business and no job offers.", "У вас нет бизнеса и предложений о работе.");
        add(LCPhoneLang.UI_BUSINESS_TODAY, "Today: %s · %s sales", "Сегодня: %s · продаж: %s");
        add(LCPhoneLang.UI_BUSINESS_STAFF, "Staff: %s", "Сотрудников: %s");
        add(LCPhoneLang.UI_BUSINESS_INVITES, "JOB OFFERS", "ПРЕДЛОЖЕНИЯ О РАБОТЕ");
        add(LCPhoneLang.UI_BUSINESS_FROM, "From %s", "От: %s");
        add(LCPhoneLang.UI_BUSINESS_ANSWER, "View and answer", "Посмотреть и ответить");
        // News
        add(LCPhoneLang.UI_NEWS_WRITE, "What's new?", "Что нового?");
        add(LCPhoneLang.UI_NEWS_NONE, "No news yet.", "Новостей пока нет.");
        variants(LCPhoneLang.UI_NEWS_KINDS,
                "City News", "Городские новости",
                "Weather", "Погода",
                "Sales", "Скидки",
                "Market", "Рынок",
                "Achievement", "Достижение",
                "Post", "Запись");
        // Camera & gallery
        add(LCPhoneLang.UI_CAMERA_HINT, "Click — photo · Wheel — zoom · Right click or %s — back",
                "ЛКМ — снимок · Колесо — зум · ПКМ или %s — назад");
        add(LCPhoneLang.UI_CAMERA_SAVED, "Photo saved to the gallery", "Фото сохранено в галерею");
        add(LCPhoneLang.UI_CAMERA_COUNT, "%s / %s photos", "%s / %s фото");
        add(LCPhoneLang.UI_GALLERY_EMPTY, "No photos yet. Open the camera!", "Фото пока нет. Откройте камеру!");
        add(LCPhoneLang.UI_SET_WALLPAPER, "Set as wallpaper", "Сделать обоями");
        add(LCPhoneLang.UI_WALLPAPER_CURRENT, "This is your wallpaper", "Это ваши обои");
        add(LCPhoneLang.UI_TAXI_RIDE, "On the way: %s…", "В пути: %s…");
        // Settings
        add(LCPhoneLang.UI_SET_WALLPAPERS, "WALLPAPER", "ОБОИ");
        add(LCPhoneLang.UI_WALLPAPER_PHOTO, "Now: a photo from the gallery", "Сейчас: фото из галереи");
        add(LCPhoneLang.UI_WALLPAPER_HINT, "Any photo can be a wallpaper: Gallery → photo", "Обоями может стать любое фото: Галерея → фото");
        add(LCPhoneLang.UI_SET_RINGTONE, "RINGTONE", "МЕЛОДИЯ ЗВОНКА");
        variants(LCPhoneLang.UI_RINGTONES,
                "Classic", "Классика",
                "Marimba", "Маримба",
                "Chimes", "Колокольчики",
                "Retro", "Ретро",
                "Guitar", "Гитара");
        add(LCPhoneLang.UI_SET_LANGUAGE, "PHONE LANGUAGE", "ЯЗЫК ТЕЛЕФОНА");
        add(LCPhoneLang.UI_LANGUAGE_SYSTEM, "Game", "Как в игре");
        add(LCPhoneLang.UI_SET_GENERAL, "GENERAL", "ОБЩИЕ");
        add(LCPhoneLang.UI_SET_NOTIFICATIONS, "Notifications", "Уведомления");
        add(LCPhoneLang.UI_SET_SOUNDS, "Sounds", "Звуки");
        add(LCPhoneLang.UI_SET_NAVIGATION, "Navigation arrows", "Стрелки навигации");
        add(LCPhoneLang.UI_SET_CASE, "CASE", "ЧЕХОЛ");
        add(LCPhoneLang.UI_CASE_ON, "Put on", "Надеть");
        add(LCPhoneLang.UI_CASE_OFF, "Take off", "Снять");
        add(LCPhoneLang.UI_CASE_NONE, "No cases in your inventory. They are sold at the clothing store.",
                "В инвентаре нет чехлов. Их продают в магазине одежды.");
        add(LCPhoneLang.UI_SET_ABOUT, "ABOUT PHONE", "О ТЕЛЕФОНЕ");
        add(LCPhoneLang.UI_ABOUT_MODEL, "Model", "Модель");
        add(LCPhoneLang.UI_ABOUT_NUMBER, "Number", "Номер");
        add(LCPhoneLang.UI_ABOUT_BATTERY, "Battery", "Батарея");
        add(LCPhoneLang.UI_ABOUT_CAMERA, "Camera", "Камера");
        add(LCPhoneLang.UI_ABOUT_CAMERA_FULL, "full size", "полный размер");
        add(LCPhoneLang.UI_ABOUT_GALLERY, "Gallery", "Галерея");
    }

    /** Config screen texts of the phone sections (server and client). */
    static void config(Adder out) {
        Section s = new Section(out);
        s.section("phone", "Smartphone", "Смартфон",
                "Battery and charger, calls and texts, taxi, police and ambulance, the online shop, map and news.",
                "Батарея и зарядка, звонки и сообщения, такси, полиция и скорая, интернет-магазин, карта и новости.");
        s.value("phone.starterPhone", "Starter Phone", "Стартовый телефон",
                "Every player gets a Smartphone Lite the first time they join a world.",
                "Каждый игрок получает Смартфон Lite при первом входе в мир.");
        s.value("phone.drainPerMinute", "Battery Use (%/min)", "Расход батареи (%/мин)",
                "Battery percent used per real minute while the phone screen is open (Lite uses 1.5x, Pro 0.6x).",
                "Сколько процентов батареи тратится за реальную минуту с открытым экраном (Lite — 1,5x, Pro — 0,6x).");
        s.value("phone.callDrainFactor", "Call Battery Factor", "Расход при звонке",
                "Battery use multiplier during a call.", "Во сколько раз больше расход батареи во время звонка.");
        s.value("phone.standbyPerDay", "Standby Use (%/day)", "Расход в ожидании (%/день)",
                "Battery percent a phone in the inventory loses per in-game day while not in use.",
                "Сколько процентов теряет телефон в инвентаре за игровой день без использования.");
        s.value("phone.chargePerMinute", "Charging Speed (%/min)", "Скорость зарядки (%/мин)",
                "Battery percent a charger adds per real minute (better models charge faster).",
                "Сколько процентов добавляет зарядка за реальную минуту (дорогие модели заряжаются быстрее).");
        s.value("phone.textChance", "Citizen Text Chance", "Шанс сообщений от жителей",
                "Chance per day that a citizen friend texts the player on their own.",
                "Шанс за день, что знакомый житель сам напишет игроку.");
        s.value("phone.maxTextsPerDay", "Texts per Day", "Сообщений в день",
                "Most texts citizens send one player on their own per day.",
                "Сколько сообщений жители максимум сами отправляют одному игроку за день.");
        s.value("phone.callFriendship", "Call Friendship", "Дружба за звонок",
                "Friendship gained from the first friendly call (or text) with a citizen per day.",
                "Сколько дружбы даёт первый дружеский звонок (или сообщение) жителю за день.");
        s.value("phone.meetupFriendship", "Meeting Friendship", "Дружба за встречу",
                "Friendship gained when the player comes to an agreed meeting.",
                "Сколько дружбы даёт приход на назначенную встречу.");
        s.value("phone.meetupWindowTicks", "Meeting Wait (ticks)", "Ожидание на встрече (тики)",
                "How long a citizen waits at the meeting place.", "Сколько житель ждёт на месте встречи.");
        s.value("phone.taxiBaseFare", "Taxi Base Fare (cents)", "Посадка в такси (центы)",
                "Taxi base fare in cents.", "Стоимость посадки в такси в центах.");
        s.value("phone.taxiPerBlock", "Taxi per Block (cents)", "Такси за блок (центы)",
                "Taxi fare per block of distance, in cents.", "Стоимость такси за блок пути в центах.");
        s.value("phone.taxiWaitTicks", "Taxi Wait (ticks)", "Ожидание такси (тики)",
                "Ticks until the taxi arrives after it was called.", "Через сколько тиков приезжает вызванное такси.");
        s.value("phone.ambulanceFee", "Ambulance Fee (cents)", "Вызов скорой (центы)",
                "What an ambulance call costs, in cents.", "Сколько стоит вызов скорой помощи в центах.");
        s.value("phone.ambulanceCooldownTicks", "Ambulance Cooldown (ticks)", "Перерыв между вызовами скорой (тики)",
                "Ticks before the ambulance can be called again.", "Через сколько тиков скорую можно вызвать снова.");
        s.value("phone.onlineMarkupPercent", "Online Markup (%)", "Наценка онлайн (%)",
                "Online shop prices compared to the store counter, in percent extra.",
                "На сколько процентов цены интернет-магазина выше, чем у прилавка.");
        s.value("phone.deliveryFee", "Delivery Fee (cents)", "Стоимость доставки (центы)",
                "Delivery fee of an online order, in cents.", "Стоимость доставки онлайн-заказа в центах.");
        s.value("phone.deliveryTicks", "Delivery Time (ticks)", "Время доставки (тики)",
                "Ticks until an online order arrives (half for Smartphone Pro).",
                "Через сколько тиков приходит онлайн-заказ (у Смартфона Pro вдвое быстрее).");
        s.value("phone.remoteRealEstate", "Remote Real Estate", "Недвижимость удалённо",
                "The Real Estate app may buy, rent and sell property from anywhere (otherwise only at an agency).",
                "Приложение «Недвижимость» может покупать, арендовать и продавать откуда угодно (иначе только в агентстве).");
        s.value("phone.remoteJobApplications", "Remote Job Applications", "Работа удалённо",
                "The Jobs app may apply for jobs from anywhere (otherwise only at a job board).",
                "Приложение «Работа» может устраивать на работу откуда угодно (иначе только у доски вакансий).");
        s.value("phone.locationShareMinutes", "Location Sharing (min)", "Показ местоположения (мин)",
                "Real minutes a shared live location stays visible to the friend.",
                "Сколько реальных минут друг видит ваше местоположение.");
        s.value("phone.routeMinutes", "Route Duration (min)", "Длительность маршрута (мин)",
                "Real minutes a GPS route stays active if the player does not arrive.",
                "Сколько реальных минут действует GPS-маршрут, если игрок не дошёл.");
        s.value("phone.newsPerDay", "News per Day", "Новостей в день",
                "City news posts generated per in-game day.", "Сколько городских новостей появляется за игровой день.");
        s.value("phone.priceLite", "Smartphone Lite Price (cents)", "Цена Смартфона Lite (центы)",
                "Price of the Smartphone Lite in the online shop, in cents.", "Цена Смартфона Lite в интернет-магазине в центах.");
        s.value("phone.pricePlus", "Smartphone Plus Price (cents)", "Цена Смартфона Plus (центы)",
                "Price of the Smartphone Plus, in cents.", "Цена Смартфона Plus в центах.");
        s.value("phone.pricePro", "Smartphone Pro Price (cents)", "Цена Смартфона Pro (центы)",
                "Price of the Smartphone Pro, in cents.", "Цена Смартфона Pro в центах.");
        s.value("phone.priceCase", "Case Price (cents)", "Цена чехла (центы)",
                "Price of a phone case, in cents.", "Цена чехла для телефона в центах.");
        s.value("phone.priceCharger", "Charger Price (cents)", "Цена зарядки (центы)",
                "Price of a phone charger, in cents.", "Цена зарядки для телефона в центах.");
        // Client
        s.section("smartphone", "Smartphone", "Смартфон", "Smartphone.", "Смартфон.");
        s.value("smartphone.navigationLine", "Navigation Arrows", "Стрелки навигации",
                "Draw arrows on the ground towards the place of a GPS route.",
                "Рисовать на земле стрелки к месту GPS-маршрута.");
    }

    private record Section(Adder out) {
        void section(String path, String en, String ru, String enTooltip, String ruTooltip) {
            value(path, en, ru, enTooltip, ruTooltip);
        }

        void value(String path, String en, String ru, String enTooltip, String ruTooltip) {
            String key = LCConfigBuilder.KEY_PREFIX + path;
            out.add(key, en, ru);
            out.add(key + ".tooltip", enTooltip, ruTooltip);
        }
    }
}
