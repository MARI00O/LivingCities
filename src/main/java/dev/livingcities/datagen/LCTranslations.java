package dev.livingcities.datagen;

import dev.livingcities.city.UnitType;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.JobRole;
import dev.livingcities.city.FurnitureKind;
import dev.livingcities.city.District;
import dev.livingcities.city.CityStyle;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.ai.StreetExchange;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.DialogueTopic;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.MoodLevel;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.crime.CrimeType;
import dev.livingcities.dialogue.DialogueLibrary;
import dev.livingcities.dialogue.DialogueOption;
import dev.livingcities.job.TaskType;
import dev.livingcities.dialogue.PlaceKind;
import dev.livingcities.social.CityRef;
import dev.livingcities.social.Relationship;
import dev.livingcities.social.ReputationLevel;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.citizen.marker.MarkerMode;
import dev.livingcities.config.LCConfigBuilder;
import dev.livingcities.economy.Denomination;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.registry.LCItems;
import dev.livingcities.registry.LCSounds;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single source of truth for all LivingCities translations. Each key is declared once with its English and
 * Russian text, so both language files always contain the same keys.
 */
public final class LCTranslations {
    /** One translated string. */
    public record Entry(String en, String ru) {
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();

    private LCTranslations() {
    }

    public static Map<String, Entry> build() {
        LCTranslations t = new LCTranslations();
        t.general();
        t.diagnostics();
        t.money();
        t.bank();
        t.shops();
        t.citizens();
        t.streetChat();
        t.citizenTraits();
        t.marker();
        t.dialogue();
        t.stage4Ui();
        t.stage4Enums();
        t.stage5();
        DefaultDialogues.texts().forEach(text -> t.add(text.key(), text.en(), text.ru()));
        DefaultQuests.texts().forEach(text -> t.add(text.key(), text.en(), text.ru()));
        DefaultJobs.texts().forEach(text -> t.add(text.key(), text.en(), text.ru()));
        t.stage6();
        t.stage7();
        t.visitors();
        t.stage8();
        t.stage9();
        t.stage10();
        PhoneTranslations.build(t::add);
        t.commands();
        t.config();
        return Collections.unmodifiableMap(t.entries);
    }

    private void streetChat() {
        add(LCLang.CMD_STREET_PREVIEW, "Two passers-by have stopped to chat.", "Двое прохожих остановились поболтать.");
        add(LCLang.CMD_OUTFIT_PAIR, "Pair %1$s of %2$s. Use /lc citizen preview clear to finish.",
                "Пара %1$s из %2$s. Завершить показ можно командой /lc citizen preview clear.");
        add(LCLang.CMD_OUTFIT_SHOW, "Lev and Mira will stay for five minutes. Remove with /lc citizen preview clear.",
                "Лев и Мира останутся на пять минут. Убрать их можно командой /lc citizen preview clear.");
        add(LCLang.CMD_OUTFIT_CLEAR, "Your outfit preview is closed.", "Показ ваших образов завершён.");
        add(LCLang.CMD_STREET_SPACE, "Face a clear, flat space three blocks ahead.", "Встаньте перед ровной свободной площадкой в трёх блоках от вас.");
        exchange(StreetExchange.RAIN, "Did you bring an umbrella?", "Зонт с собой?", "I was counting on you!", "Так я на тебя надеюсь!");
        exchange(StreetExchange.PUDDLE, "Watch out for that puddle!", "Осторожно, лужа!", "Too late. Both socks.", "Поздно. Оба носка мокрые.");
        exchange(StreetExchange.STORM, "Was that thunder?", "Это сейчас громыхнуло?", "Let's find a roof. Quickly.", "Давай под крышу. Живо.");
        exchange(StreetExchange.CAFE, "Which pie do you like?", "Какой пирог посоветуешь?", "Pumpkin. Especially the crust.", "Тыквенный. У него корочка вкусная.");
        exchange(StreetExchange.WINDOW, "Is the window seat free?", "А у окна свободно?", "Only if you beat me to it.", "Если успеешь раньше меня.");
        exchange(StreetExchange.PARK, "Do you hear that bird?", "Слышишь, как птица поёт?", "Same tune every morning.", "Каждое утро одна и та же песня.");
        exchange(StreetExchange.BENCH, "Let's sit for a bit.", "Может, присядем на минутку?", "In the shade, please!", "Только давай в тени!");
        exchange(StreetExchange.CHILD, "Can you whistle?", "А ты умеешь свистеть?", "Only with a blade of grass.", "Только через травинку.");
        exchange(StreetExchange.GAME, "How far can you jump?", "А ты далеко прыгаешь?", "Give me a running start!", "Дай только разогнаться!");
        exchange(StreetExchange.CLOUD, "That cloud looks like a sheep!", "Облако прямо как овечка!", "With six legs?", "С шестью ногами?");
        exchange(StreetExchange.ELDER, "My school used to be right here.", "Здесь когда-то была моя школа.", "What was it like?", "А какая она была?");
        exchange(StreetExchange.GRUMPY, "It's so loud here today.", "Что-то сегодня шумно.", "The side streets are quieter.", "Во дворах потише.");
        exchange(StreetExchange.MOOD, "Rough day?", "Тяжёлый день?", "A bit. Thanks for asking.", "Немного. Спасибо за заботу.");
        exchange(StreetExchange.SPORT, "One more lap?", "Ещё один круг?", "You go. I'll keep time!", "Ты беги, а я засеку время!");
        exchange(StreetExchange.BARGAIN, "Half off the bread today!", "Хлеб сегодня за полцены!", "Now you tell me!", "И ты только сейчас говоришь!");
        exchange(StreetExchange.CURIOUS, "Why do cats stare at walls?", "Почему коты смотрят в стену?", "Maybe the walls stare back.", "Может, стена смотрит в ответ.");
        exchange(StreetExchange.SHY, "Hi… got a minute?", "Привет… Есть минутка?", "Of course. What's up?", "Конечно. Что случилось?");
        exchange(StreetExchange.DAWN, "Up this early too?", "Тебе тоже не спится?", "Smells like fresh bread already.", "Уже пахнет свежим хлебом.");
        exchange(StreetExchange.MORNING, "Breakfast yet?", "Как насчёт завтрака?", "Only if there's coffee.", "Только если с кофе.");
        exchange(StreetExchange.LUNCH, "What's for lunch?", "Что у тебя на обед?", "Soup. Same as yesterday.", "Суп. Как и вчера.");
        exchange(StreetExchange.EVENING, "Heading home?", "Домой идёшь?", "Taking the long way tonight.", "Сегодня пойду в обход.");
        exchange(StreetExchange.NIGHT, "Still awake?", "Всё ещё не спишь?", "I like the city at night.", "Люблю ночной город.");
        exchange(StreetExchange.STARS, "See any stars?", "Видно звёзды?", "Hard to tell with all the lights.", "За фонарями не разглядеть.");
        exchange(StreetExchange.WEEKEND, "Any plans for the weekend?", "Какие планы на выходные?", "Sleeping in. That's the whole list.", "Выспаться. Это весь список.");
        exchange(StreetExchange.BOOK, "How does that book end?", "Чем там книжка закончилась?", "Read it. I'm not telling!", "Читай. Не скажу!");
        exchange(StreetExchange.CAT, "Seen a little ginger cat?", "Рыжего котёнка не видать?", "Check the warmest doorstep.", "Поищи на солнечном крыльце.");
        exchange(StreetExchange.TUNE, "What's that tune?", "Что за мелодия?", "No idea. It's stuck in my head.", "Понятия не имею. Весь день в голове.");
        exchange(StreetExchange.LOST, "Which way is north?", "Где тут север?", "Let's hope you have a compass.", "Надеюсь, у тебя есть компас.");
        exchange(StreetExchange.BREAD, "Something smells good.", "Чем это так вкусно пахнет?", "I bet it's cinnamon rolls.", "Спорим, это булочки с корицей?");
        exchange(StreetExchange.NEWS, "Any news?", "Что новенького?", "My cactus finally grew!", "Мой кактус наконец-то вырос!");
        exchange(StreetExchange.SLOW, "In a hurry?", "Ты спешишь?", "No. I just walk fast.", "Нет. Я всегда так быстро хожу.");
        exchange(StreetExchange.FLOWERS, "Daisies or poppies?", "Ромашки или маки?", "Both. In one big bunch.", "И те и другие. В один букет.");
        exchange(StreetExchange.MEET, "Same time tomorrow?", "Завтра в это же время?", "Sure. Right here.", "Договорились. На этом же месте.");
    }

    private void exchange(StreetExchange topic, String questionEn, String questionRu, String answerEn, String answerRu) {
        add(topic.key(false), questionEn, questionRu);
        add(topic.key(true), answerEn, answerRu);
    }

    private void phoneConfig() {
        PhoneTranslations.config(this::add);
    }

    private void stage10() {
        add(LCLang.KEY_FAMILY, "Family", "Семья");
        add(LCLang.FAMILY_TITLE, "Family", "Семья");
        add(LCLang.FAMILY_TAB_HOME, "Household", "Дом");
        add(LCLang.FAMILY_TAB_CHILDREN, "Children", "Дети");
        add(LCLang.FAMILY_TAB_WEDDING, "Wedding", "Свадьба");
        add(LCLang.FAMILY_TAB_FRIENDS, "Friends", "Друзья");
        add(LCLang.FAMILY_PHASE_GATHER, "guests are gathering", "гости собираются");
        add(LCLang.FAMILY_PHASE_VOWS, "vows", "клятвы");
        add(LCLang.FAMILY_PHASE_CELEBRATE, "celebration", "празднование");
        add(LCLang.FAMILY_HOME_LABEL, "Home: %s", "Дом: %s");
        add(LCLang.FAMILY_HOME_NONE, "No family home: buy or rent a house or apartment.", "Нет семейного дома: купите или арендуйте дом или квартиру.");
        add(LCLang.FAMILY_HOME_CHANGE, "Change home", "Сменить дом");
        add(LCLang.FAMILY_PANTRY, "Pantry: %s / %s food · the family eats %s a day", "Кладовая: %s / %s еды · семья съедает %s в день");
        add(LCLang.FAMILY_BUY_GROCERIES, "Buy groceries", "Купить продукты");
        add(LCLang.FAMILY_BUY_GROCERIES_TIP, "%s per food point, paid from the checking account. Buys food for a few days.", "%s за единицу еды, оплата с текущего счёта. Покупает еду на несколько дней.");
        add(LCLang.FAMILY_STOCK, "Put held food", "Положить еду");
        add(LCLang.FAMILY_STOCK_TIP, "Puts the food from your main hand into the pantry.", "Кладёт еду из основной руки в кладовую.");
        add(LCLang.FAMILY_AUTO_GROCERIES, "Auto-buy: %s", "Автозакупка: %s");
        add(LCLang.FAMILY_AUTO_GROCERIES_TIP, "When the pantry runs low, an adult of the family buys groceries with your money.", "Когда в кладовой мало еды, взрослый член семьи покупает продукты на ваши деньги.");
        add(LCLang.FAMILY_CHORES, "Chores: %s", "Дела по дому: %s");
        add(LCLang.FAMILY_CHORES_TIP, "Family members tidy dropped items into chests, empty trash bins and cook dinner in the evening.", "Члены семьи убирают выброшенные вещи в сундуки, выносят мусор и вечером готовят ужин.");
        add(LCLang.FAMILY_FIND, "Find", "Найти");
        add(LCLang.FAMILY_FIND_TIP, "Shows a waypoint to this family member.", "Показывает метку к этому члену семьи.");
        add(LCLang.FAMILY_MEMBERS_EMPTY, "Nobody lives with you yet. Raise a relationship to the highest level (partners), buy an Engagement Ring at the clothing store and choose «Propose» in a conversation. You can also adopt a child (Children tab).", "Пока с вами никто не живёт. Доведите отношения с жителем до высшего уровня (пара), купите обручальное кольцо в магазине одежды и выберите в разговоре «Сделать предложение». Можно и усыновить ребёнка (вкладка «Дети»).");
        add(LCLang.FAMILY_MEMBERS_ENGAGED, "Engaged to %s. Hold the wedding on the Wedding tab: afterwards your spouse moves into your home.", "Помолвка: %s. Проведите свадьбу на вкладке «Свадьба»: после неё супруг(а) переедет к вам домой.");
        add(LCLang.FAMILY_MEMBER_INFO, "%s · age %s", "%s · возраст %s");
        add(LCLang.FAMILY_ADOPTED_TAG, "(adopted)", "(усыновление)");
        add(LCLang.FAMILY_AT_SCHOOL, "At school", "В школе");
        add(LCLang.FAMILY_MOOD, "Mood %s", "Настроение %s");
        add(LCLang.FAMILY_CHILDREN_COUNT, "Children: %s / %s", "Дети: %s / %s");
        add(LCLang.FAMILY_HAVE_BABY, "Have a baby", "Завести ребёнка");
        add(LCLang.FAMILY_BABY_HINT, "Needs a spouse in a good mood and a family home. The baby arrives after a few in-game days and looks like both of you.", "Нужны супруг(а) в хорошем настроении и семейный дом. Малыш появится через несколько игровых дней и будет похож на вас обоих.");
        add(LCLang.FAMILY_BABY_DAYS, "The baby arrives in %s day(s).", "Малыш появится через дн.: %s.");
        add(LCLang.FAMILY_ADOPTION_HEADER, "Adoption · fee %s", "Усыновление · сбор %s");
        add(LCLang.FAMILY_ADOPT, "Adopt", "Усыновить");
        add(LCLang.FAMILY_CANDIDATES_EMPTY, "No children are waiting for a family right now. New ones come every day.", "Сейчас нет детей, ожидающих семью. Новые появляются каждый день.");
        add(LCLang.FAMILY_MARRIED_TO, "Married to %s", "В браке: %s");
        add(LCLang.FAMILY_ENGAGED_TO, "Engaged to %s", "Помолвка: %s");
        add(LCLang.FAMILY_WEDDING_NONE, "You are not engaged. Propose to a partner with an Engagement Ring to plan a wedding.", "Помолвки нет. Сделайте предложение партнёру с обручальным кольцом, чтобы спланировать свадьбу.");
        add(LCLang.FAMILY_WEDDING_COST, "Wedding cost: %s (checking account)", "Стоимость свадьбы: %s (текущий счёт)");
        add(LCLang.FAMILY_GUESTS, "Guests (players online):", "Гости (игроки в сети):");
        add(LCLang.FAMILY_GUEST_TIP, "Click to invite or uninvite. Invited players get an invitation when the wedding starts.", "Нажмите, чтобы пригласить или отменить приглашение. Приглашённые получат его в начале свадьбы.");
        add(LCLang.FAMILY_NO_PLAYERS, "No other players online.", "Других игроков в сети нет.");
        add(LCLang.FAMILY_START_WEDDING, "Start the wedding here", "Начать свадьбу здесь");
        add(LCLang.FAMILY_START_WEDDING_TIP, "The ceremony takes place where you stand: an officiant, your fiancé(e) and guests gather around you.", "Церемония пройдёт там, где вы стоите: вокруг соберутся регистратор, ваша пара и гости.");
        add(LCLang.FAMILY_CANCEL_WEDDING, "Cancel the wedding", "Отменить свадьбу");
        add(LCLang.FAMILY_WEDDING_RUNNING, "Wedding in progress: %s", "Свадьба идёт: %s");
        add(LCLang.FAMILY_INVITATIONS, "Wedding invitations:", "Приглашения на свадьбу:");
        add(LCLang.FAMILY_INVITATIONS_EMPTY, "No invitations.", "Приглашений нет.");
        add(LCLang.FAMILY_INVITATION_ENTRY, "Wedding of %s · %s", "Свадьба игрока %s · %s");
        add(LCLang.FAMILY_JOIN, "Join", "Присоединиться");
        add(LCLang.FAMILY_FRIENDS_HEADER, "Friends of the family", "Друзья семьи");
        add(LCLang.FAMILY_FRIENDS_EMPTY, "No friends yet. Players who come to your wedding or whom you invite to visit become friends of the family, and your family greets them.", "Друзей пока нет. Игроки, пришедшие на свадьбу или приглашённые в гости, становятся друзьями семьи, и семья их приветствует.");
        add(LCLang.FAMILY_FRIEND_ONLINE, "online", "в сети");
        add(LCLang.FAMILY_FRIEND_OFFLINE, "offline", "не в сети");
        add(LCLang.FAMILY_FRIEND_VISIT, "may visit: %s more day(s)", "может заходить ещё дн.: %s");
        add(LCLang.FAMILY_FORGET, "Forget", "Забыть");
        add(LCLang.FAMILY_INVITE_HEADER, "Invite to visit:", "Пригласить в гости:");
        add(LCLang.FAMILY_INVITE_VISIT, "Invite %s", "Пригласить: %s");
        add(LCLang.FAMILY_INVITE_VISIT_TIP, "The player may enter your family home for a few days and gets a waypoint to it.", "Игрок сможет заходить в ваш семейный дом несколько дней и получит метку к нему.");
        add(LCLang.FAMILY_RING_HINT, "Hold it while talking to your partner and choose «Propose».", "Держите его в руке во время разговора с партнёром и выберите «Сделать предложение».");
        add(LCLang.FAMILY_RING_NEEDED, "Hold an Engagement Ring in your main hand to propose (clothing store).", "Чтобы сделать предложение, держите обручальное кольцо в основной руке (магазин одежды).");
        add(LCLang.FAMILY_ENGAGED_STATUS, "Engaged! Plan the wedding in the family screen (%s).", "Помолвка! Спланируйте свадьбу в окне семьи (%s).");
        add(LCLang.FAMILY_ENGAGED, "%s says yes! You are engaged. Plan the wedding in the family screen (%s).", "%s отвечает «да»! Теперь у вас помолвка. Спланируйте свадьбу в окне семьи (%s).");
        add(LCLang.FAMILY_NEEDS_HOME, "%s wants to move in with you, but you have no home. Buy or rent a house or apartment.", "%s хочет переехать к вам, но у вас нет жилья. Купите или арендуйте дом или квартиру.");
        add(LCLang.FAMILY_NO_BEDS, "There are not enough beds in the family home: place more so everyone can sleep.", "В семейном доме не хватает кроватей: поставьте ещё, чтобы всем было где спать.");
        add(LCLang.FAMILY_ERROR_NO_HOME, "You need a family home: a house or apartment you own or rent.", "Нужен семейный дом: дом или квартира в собственности или аренде.");
        add(LCLang.FAMILY_ERROR_MAX_CHILDREN, "A family can have at most %s children.", "В семье может быть не больше %s детей.");
        add(LCLang.FAMILY_ERROR_GONE, "This child has already found a family.", "Этот ребёнок уже нашёл семью.");
        add(LCLang.FAMILY_ERROR_MONEY, "Not enough money in the checking account (%s needed).", "Недостаточно денег на текущем счёте (нужно %s).");
        add(LCLang.FAMILY_ADOPTED, "%s (age %s) is now part of your family!", "%s (возраст %s) теперь в вашей семье!");
        add(LCLang.FAMILY_ADOPTED_SHORT, "Welcome to the family!", "Добро пожаловать в семью!");
        add(LCLang.FAMILY_ERROR_NOT_MARRIED, "Only possible with a spouse.", "Возможно только в браке.");
        add(LCLang.FAMILY_ERROR_BABY_COMING, "A baby is already on the way.", "Малыш уже в пути.");
        add(LCLang.FAMILY_ERROR_SPOUSE_MOOD, "Your spouse is not in the mood: spend some time together first.", "У супруга(и) нет настроения: сначала проведите время вместе.");
        add(LCLang.FAMILY_BABY_PLANNED, "A baby is on the way! It arrives in %s day(s).", "Малыш уже в пути! Появится через дн.: %s.");
        add(LCLang.FAMILY_BABY_PLANNED_SHORT, "A baby is on the way!", "Малыш уже в пути!");
        add(LCLang.FAMILY_BABY_BORN, "A baby is born: %s! %s is overjoyed.", "В семье пополнение: %s! %s вне себя от счастья.");
        add(LCLang.FAMILY_GROWN_UP, "%s is now an adult and finishes school.", "%s теперь взрослый человек и заканчивает школу.");
        add(LCLang.FAMILY_STARTS_SCHOOL, "%s starts going to the city school.", "%s начинает ходить в городскую школу.");
        add(LCLang.FAMILY_GROCERIES_FAILED, "The groceries could not be paid (%s): the pantry stays empty.", "Не удаётся оплатить продукты (%s): кладовая остаётся пустой.");
        add(LCLang.FAMILY_GROCERIES_AUTO, "Automatic groceries for the family: %s food for %s.", "Автозакупка продуктов для семьи: %s ед. еды за %s.");
        add(LCLang.FAMILY_GROCERIES_BOUGHT, "Groceries bought: %s food for %s.", "Продукты куплены: %s ед. еды за %s.");
        add(LCLang.FAMILY_NEED_ALERT, "%s needs your care (low: %s).", "%s нуждается в заботе (мало: %s).");
        add(LCLang.FAMILY_ERROR_PLAYER, "Player %s is not online.", "Игрок %s не в сети.");
        add(LCLang.FAMILY_VISIT_INVITED, "%s invites you to visit: %s. The door is open for you for a few days.", "%s приглашает вас в гости: %s. Дверь открыта для вас несколько дней.");
        add(LCLang.FAMILY_VISIT_WAYPOINT, "Home of %s", "Дом игрока %s");
        add(LCLang.FAMILY_VISIT_SENT, "Invitation sent to %s.", "Приглашение отправлено: %s.");
        add(LCLang.FAMILY_HOME_LOST, "Your family has lost its home. Buy or rent a new one so they can move in.", "Ваша семья осталась без дома. Купите или арендуйте новый, чтобы она могла переехать.");
        add(LCLang.FAMILY_HOME_SET, "Family home changed.", "Семейный дом изменён.");
        add(LCLang.FAMILY_PANTRY_FULL, "The pantry is full.", "Кладовая заполнена.");
        add(LCLang.FAMILY_ERROR_NO_FOOD_ITEM, "Hold some food in your main hand.", "Возьмите еду в основную руку.");
        add(LCLang.FAMILY_PANTRY_STOCKED, "Added %s food to the pantry.", "В кладовую добавлено еды: %s.");
        add(LCLang.FAMILY_ERROR_NOT_ENGAGED, "You are not engaged.", "У вас нет помолвки.");
        add(LCLang.FAMILY_ERROR_WEDDING_RUNNING, "A wedding is already in progress.", "Свадьба уже идёт.");
        add(LCLang.FAMILY_ERROR_VENUE, "This place does not suit a ceremony: stand on open, level ground with free space around.", "Это место не подходит для церемонии: встаньте на открытую ровную площадку со свободным местом вокруг.");
        add(LCLang.FAMILY_WEDDING_STARTED, "The wedding begins! The guests gather for %2$s seconds, then right-click %1$s to say your vows.", "Свадьба начинается! Гости собираются %2$s с, затем нажмите ПКМ по жителю %1$s, чтобы произнести клятву.");
        add(LCLang.FAMILY_WEDDING_INVITATION, "%s invites you to the wedding! Join from the family screen (%s).", "%s приглашает вас на свадьбу! Присоединиться можно в окне семьи (%s).");
        add(LCLang.FAMILY_TOAST_INVITATION, "Wedding invitation", "Приглашение на свадьбу");
        add(LCLang.FAMILY_WEDDING_INVITATION_SHORT, "From %s", "От: %s");
        add(LCLang.FAMILY_ERROR_NO_WEDDING, "That wedding is not taking place right now.", "Эта свадьба сейчас не проходит.");
        add(LCLang.FAMILY_WEDDING_GUEST_JOINED, "A guest arrives: %s.", "Прибывает гость: %s.");
        add(LCLang.FAMILY_WEDDING_WAIT, "The guests are still gathering: %s s more.", "Гости ещё собираются: осталось %s с.");
        add(LCLang.FAMILY_WEDDING_CANCELLED, "The wedding is cancelled; the cost is refunded.", "Свадьба отменена, деньги возвращены.");
        add(LCLang.FAMILY_WEDDING_PLAYER_I_DO, "%s: \"I do!\"", "%s: «Да!»");
        add(LCLang.FAMILY_WEDDING_MARRIED, "%s and %s are now married!", "%s и %s теперь в браке!");
        add(LCLang.FAMILY_TOAST_MARRIED, "Just married!", "Молодожёны!");
        add(LCLang.FAMILY_WEDDING_TIMEOUT, "The wedding is called off: the vows were never said.", "Свадьба отменена: клятвы так и не прозвучали.");
        add(LCLang.FAMILY_WEDDING_HINT, "Right-click %s to say your vows.", "Нажмите ПКМ по жителю %s, чтобы произнести клятву.");
        add(LCLang.CMD_FAMILY_STATUS, "Family of %s: spouse %s, fiancé(e) %s, children %s, home %s, pantry %s", "Семья %s: супруг(а) %s, помолвка %s, дети: %s, дом: %s, кладовая: %s");
        add(LCLang.CMD_FAMILY_NO_CITIZEN, "No adult citizen within 8 blocks.", "В радиусе 8 блоков нет взрослого жителя.");
        add(LCLang.CMD_FAMILY_ALREADY_MARRIED, "You are already married.", "Вы уже в браке.");
        add(LCLang.CMD_FAMILY_ENGAGED, "Engagement: %s.", "Помолвка: %s.");
        add(LCLang.CMD_FAMILY_MARRIED, "Married: %s.", "Брак заключён: %s.");
        add(LCLang.CMD_FAMILY_CHILD_ADDED, "New child in the family: %s.", "Новый ребёнок в семье: %s.");
        add(LCLang.CMD_FAMILY_GROWN, "The children are %s year(s) older.", "Дети стали старше (лет: %s).");
        add(LCLang.CMD_FAMILY_DAYS, "Lived %s family day(s).", "Прожито семейных дней: %s.");
        add(LCLang.CMD_FAMILY_NEEDS, "All needs set to %s.", "Все потребности установлены на %s.");
        add(LCLang.CMD_FAMILY_HOME, "Family moved in: %s bed(s) for %s member(s).", "Семья заселена: кроватей %s, членов семьи %s.");
        add("item.livingcities.engagement_ring", "Engagement Ring", "Обручальное кольцо");
        add(DialogueOption.PROPOSE.translationKey(), "Propose", "Сделать предложение");
        add(DialogueOption.FAMILY.translationKey(), "Family matters", "Семейные дела");
        add(DialogueOption.MEAL.translationKey(), "Eat together", "Поесть вместе");
        add(DialogueOption.PLAY.translationKey(), "Play together", "Поиграть");
        add(DialogueOption.HOMEWORK.translationKey(), "Help with homework", "Помочь с уроками");
        add(dev.livingcities.family.FamilyRole.SPOUSE.translationKey(), "Spouse", "Супруг(а)");
        add(dev.livingcities.family.FamilyRole.CHILD.translationKey(), "Child", "Ребёнок");
        add(dev.livingcities.family.FamilyNeed.FOOD.translationKey(), "Food", "Еда");
        add(dev.livingcities.family.FamilyNeed.FUN.translationKey(), "Fun", "Досуг");
        add(dev.livingcities.family.FamilyNeed.ATTENTION.translationKey(), "Attention", "Внимание");
    }

    private void stage9() {
        add(LCLang.KEY_BUSINESS, "Business Management", "Управление бизнесом");
        add(LCLang.SHOP_RESTOCK_BUSINESS, "Stock is ordered by the owner", "Товар заказывает владелец");
        add(LCLang.BUSINESS_TITLE, "Business", "Бизнес");
        add(LCLang.BUSINESS_TAB_OVERVIEW, "Overview", "Обзор");
        add(LCLang.BUSINESS_TAB_STAFF, "Staff", "Персонал");
        add(LCLang.BUSINESS_TAB_GOODS, "Goods", "Товары");
        add(LCLang.BUSINESS_TAB_FINANCES, "Finances", "Финансы");
        add(LCLang.BUSINESS_TAB_PARTNERS, "Partners", "Партнёры");
        add(LCLang.BUSINESS_EMPTY, "You do not run a business yet. Buy or rent a shop, cafe, gas station or office at a real estate agency (Business filter), then open this screen with N.", "У вас пока нет бизнеса. Купите или арендуйте магазин, кафе, заправку или офис в агентстве недвижимости (фильтр «Бизнес») и откройте этот экран клавишей N.");
        add(LCLang.BUSINESS_LIST_EMPTY, "No businesses or invitations.", "Нет бизнесов и приглашений.");
        add(LCLang.BUSINESS_TYPE_ROLE, "%s · %s · owner: %s", "%s · %s · владелец: %s");
        add(LCLang.BUSINESS_BALANCE, "Business account: %s", "Счёт бизнеса: %s");
        add(LCLang.BUSINESS_STATUS_OPEN, "Open for customers", "Открыто для покупателей");
        add(LCLang.BUSINESS_STATUS_CLOSED, "Closed: nobody works here (hire staff)", "Закрыто: здесь никто не работает (наймите персонал)");
        add(LCLang.BUSINESS_TODAY, "Today at the counter: %s (%s sales)", "Сегодня на кассе: %s (продаж: %s)");
        add(LCLang.BUSINESS_STAFF_COST, "Staff: %s, wages %s per day", "Персонал: %s, зарплаты %s в день");
        add(LCLang.BUSINESS_PRESENCE, "You were here today: %s of %s min", "Вы были здесь сегодня: %s из %s мин");
        add(LCLang.BUSINESS_LAST_DAY, "Last day: %s, %s customers, %s", "Прошлый день: %s, покупателей: %s, %s");
        add(LCLang.BUSINESS_NEGATIVE_WARNING, "The account is negative for %s day(s)! After %s days the staff quits. Deposit money.", "Счёт в минусе уже %s дн.! Через %s дн. персонал уволится. Пополните счёт.");
        add(LCLang.BUSINESS_PAYOUT, "Paid out to owners: %s%% of the daily profit", "Выплата владельцам: %s%% дневной прибыли");
        add(LCLang.BUSINESS_MY_WAGE, "Your wage: %s per day worked (%s days)", "Ваша зарплата: %s за рабочий день (дней: %s)");
        add(LCLang.BUSINESS_HINT_COUNTER, "Sneak + right-click the counter to open this screen. Customers come every day; the day is settled at midnight.", "Shift + ПКМ по прилавку открывает этот экран. Покупатели приходят каждый день; итоги подводятся в полночь.");
        add(LCLang.BUSINESS_AMOUNT_HINT, "Amount", "Сумма");
        add(LCLang.BUSINESS_AMOUNT_INVALID, "Enter a valid amount.", "Введите правильную сумму.");
        add(LCLang.BUSINESS_DEPOSIT, "Deposit", "Внести");
        add(LCLang.BUSINESS_WITHDRAW, "Withdraw", "Снять");
        add(LCLang.BUSINESS_LEAVE, "Leave", "Уйти");
        add(LCLang.BUSINESS_STAFF_HEADER, "Hired citizens: %s / %s", "Нанятые жители: %s / %s");
        add(LCLang.BUSINESS_NO_STAFF, "Nobody is hired: the business is closed.", "Никто не нанят: бизнес закрыт.");
        add(LCLang.BUSINESS_CANDIDATES, "Applicants today", "Соискатели сегодня");
        add(LCLang.BUSINESS_NO_CANDIDATES, "No more applicants today.", "Сегодня соискателей больше нет.");
        add(LCLang.BUSINESS_STAFF_HINT, "More skill (★) serves more customers and passes inspections. Firing pays one day's wage.", "Чем выше навык (★), тем больше покупателей и выше шанс пройти проверку. При увольнении платится зарплата за день.");
        add(LCLang.BUSINESS_HIRE, "Hire", "Нанять");
        add(LCLang.BUSINESS_FIRE, "Fire", "Уволить");
        add(LCLang.BUSINESS_PER_DAY, "%s/day", "%s/день");
        add(LCLang.BUSINESS_DAYS, "%s d.", "%s дн.");
        add(LCLang.BUSINESS_AUTO_ON_BUTTON, "Auto-restock: on", "Автозакупка: вкл");
        add(LCLang.BUSINESS_AUTO_OFF_BUTTON, "Auto-restock: off", "Автозакупка: выкл");
        add(LCLang.BUSINESS_ORDER_ALL, "Order all", "Заказать всё");
        add(LCLang.BUSINESS_ORDER, "Order", "Заказ");
        add(LCLang.BUSINESS_ORDER_TOOLTIP, "Fill up to the maximum for %s", "Пополнить до максимума за %s");
        add(LCLang.BUSINESS_ALL_PRICES_DOWN, "-%", "-%");
        add(LCLang.BUSINESS_ALL_PRICES_UP, "+%", "+%");
        add(LCLang.BUSINESS_PRICE_TOOLTIP, "Change the price by 10%% (Shift: 50%%). Higher prices earn more per sale but scare customers away.", "Изменить цену на 10%% (Shift: 50%%). Дороже — больше с продажи, но меньше покупателей.");
        add(LCLang.BUSINESS_GOODS_HEADER, "Restocking costs %s%% of the standard price", "Закупка стоит %s%% стандартной цены");
        add(LCLang.BUSINESS_BOUGHT_ONLY, "bought from players", "скупка у игроков");
        add(LCLang.BUSINESS_NO_GOODS, "This business sells no goods.", "Этот бизнес не продаёт товары.");
        add(LCLang.BUSINESS_OFFICE_FEE, "Service fee per client", "Плата за услугу с клиента");
        add(LCLang.BUSINESS_OFFICE_FEE_VALUE, "%s (%s%%)", "%s (%s%%)");
        add(LCLang.BUSINESS_PRICE_HINT, "Clients pay this fee. Each hired citizen serves a few clients a day; a higher fee means fewer clients.", "Клиенты платят эту сумму. Каждый нанятый житель обслуживает несколько клиентов в день; чем дороже, тем меньше клиентов.");
        add(LCLang.BUSINESS_FINANCE_INFO, "Tax %s%% of the profit, licence %s per day", "Налог %s%% с прибыли, лицензия %s в день");
        add(LCLang.BUSINESS_COL_DAY, "Day", "День");
        add(LCLang.BUSINESS_COL_INCOME, "Income", "Доход");
        add(LCLang.BUSINESS_COL_EXPENSES, "Expenses", "Расход");
        add(LCLang.BUSINESS_COL_PROFIT, "Profit", "Прибыль");
        add(LCLang.BUSINESS_COL_EVENT, "Event", "Событие");
        add(LCLang.BUSINESS_NO_HISTORY, "No finished business days yet. The first report comes after midnight.", "Завершённых рабочих дней пока нет. Первый отчёт появится после полуночи.");
        add(LCLang.BUSINESS_REPORT_DAY, "Day %s", "День %s");
        add(LCLang.BUSINESS_REPORT_REVENUE, "Sales: %s", "Продажи: %s");
        add(LCLang.BUSINESS_REPORT_OTHER, "Resold to wholesalers: %s", "Перепродано оптовикам: %s");
        add(LCLang.BUSINESS_REPORT_WAGES, "Wages: %s", "Зарплаты: %s");
        add(LCLang.BUSINESS_REPORT_STOCK, "Goods bought: %s", "Закупка товара: %s");
        add(LCLang.BUSINESS_REPORT_TAXES, "Taxes and licence: %s", "Налоги и лицензия: %s");
        add(LCLang.BUSINESS_REPORT_LOSSES, "Fines and robbery: %s", "Штрафы и ограбления: %s");
        add(LCLang.BUSINESS_REPORT_PAYOUTS, "Paid out to owners: %s", "Выплачено владельцам: %s");
        add(LCLang.BUSINESS_REPORT_CUSTOMERS, "Customers: %s, sales: %s, turned away: %s", "Покупателей: %s, продаж: %s, ушли ни с чем: %s");
        add(LCLang.BUSINESS_PARTNERS_HEADER, "Owner: %s · partners: %s / %s", "Владелец: %s · партнёров: %s / %s");
        add(LCLang.BUSINESS_NO_PARTNERS, "No co-owners or employees yet.", "Совладельцев и сотрудников пока нет.");
        add(LCLang.BUSINESS_PERSON_INVITED, "invited as %s", "приглашён: %s");
        add(LCLang.BUSINESS_PERSON_EMPLOYEE, "employee, %s/day, today %s min", "сотрудник, %s/день, сегодня %s мин");
        add(LCLang.BUSINESS_PERSON_CO_OWNER, "co-owner, today %s min", "совладелец, сегодня %s мин");
        add(LCLang.BUSINESS_REMOVE, "Remove from the business", "Убрать из бизнеса");
        add(LCLang.BUSINESS_WAGE_TOOLTIP, "Change the daily wage by $5", "Изменить зарплату на 5 $");
        add(LCLang.BUSINESS_INVITE_PLAYER_TOOLTIP, "Click to choose another online player", "Нажмите, чтобы выбрать другого игрока в сети");
        add(LCLang.BUSINESS_ROLE_EMPLOYEE_BUTTON, "As employee", "Сотрудником");
        add(LCLang.BUSINESS_ROLE_CO_OWNER_BUTTON, "As co-owner", "Совладельцем");
        add(LCLang.BUSINESS_WAGE_HINT, "Daily wage", "Зарплата в день");
        add(LCLang.BUSINESS_INVITE, "Invite", "Пригласить");
        add(LCLang.BUSINESS_INVITE_HINT, "Co-owners share the profit payouts equally with you and can manage staff, goods and prices. Employees get their wage for each day they spend at least %s min inside.", "Совладельцы делят выплаты прибыли поровну с вами и могут управлять персоналом, товаром и ценами. Сотрудник получает зарплату за каждый день, проведённый внутри не меньше %s мин.");
        add(LCLang.BUSINESS_NOBODY_TO_INVITE, "No other players online to invite.", "Нет других игроков в сети для приглашения.");
        add(LCLang.BUSINESS_INVITATION, "Invitation", "Приглашение");
        add(LCLang.BUSINESS_INVITATION_EMPLOYEE, "%s offers you a job for %s per day. You are paid for every game day you spend at least %s min inside the business.", "%s предлагает вам работу за %s в день. Оплачивается каждый игровой день, когда вы пробыли в бизнесе не меньше %s мин.");
        add(LCLang.BUSINESS_INVITATION_CO_OWNER, "%s offers to make you a co-owner. You share the profit payouts equally and help manage the business.", "%s предлагает вам стать совладельцем. Вы поровну делите выплаты прибыли и помогаете управлять бизнесом.");
        add(LCLang.BUSINESS_ACCEPT, "Accept", "Принять");
        add(LCLang.BUSINESS_DECLINE, "Decline", "Отклонить");
        add(LCLang.BUSINESS_NOT_FOUND, "This business or person is not available any more.", "Этот бизнес или человек больше недоступен.");
        add(LCLang.BUSINESS_MANAGERS_ONLY, "Only the owner and co-owners can do that.", "Это могут только владелец и совладельцы.");
        add(LCLang.BUSINESS_OWNER_ONLY, "Only the owner can do that.", "Это может только владелец.");
        add(LCLang.BUSINESS_AUTO_ON, "Auto-restock switched on: goods are bought every night.", "Автозакупка включена: товар закупается каждую ночь.");
        add(LCLang.BUSINESS_AUTO_OFF, "Auto-restock switched off: order goods yourself.", "Автозакупка выключена: заказывайте товар сами.");
        add(LCLang.BUSINESS_PAYOUT_SET, "Owners now get %s%% of the daily profit.", "Владельцы теперь получают %s%% дневной прибыли.");
        add(LCLang.BUSINESS_STAFF_FULL, "This business cannot hire more than %s citizens.", "Этот бизнес не может нанять больше %s жителей.");
        add(LCLang.BUSINESS_CANDIDATE_GONE, "This applicant has already taken another job.", "Этот соискатель уже нашёл другую работу.");
        add(LCLang.BUSINESS_HIRED, "%s was hired for %s a day.", "%s нанят(а) за %s в день.");
        add(LCLang.BUSINESS_FIRED, "%s was let go (severance pay %s).", "%s уволен(а) (выходное пособие %s).");
        add(LCLang.BUSINESS_PRICE_SET, "Price set to %s%% of the standard price.", "Цена установлена: %s%% от стандартной.");
        add(LCLang.BUSINESS_ACCOUNT_EMPTY, "Not enough money in the business account.", "На счёте бизнеса недостаточно денег.");
        add(LCLang.BUSINESS_STOCK_FULL, "The stock is already full.", "Склад уже полон.");
        add(LCLang.BUSINESS_ORDERED, "Ordered %s lots for %s.", "Заказано партий: %s за %s.");
        add(LCLang.BUSINESS_ORDERED_PART, "The account only covered %s lots (%s).", "Денег на счёте хватило только на %s партий (%s).");
        add(LCLang.BUSINESS_DEPOSITED, "Put %s into the business account.", "На счёт бизнеса внесено %s.");
        add(LCLang.BUSINESS_WITHDRAWN, "Took %s from the business account.", "Со счёта бизнеса снято %s.");
        add(LCLang.BUSINESS_PLAYER_OFFLINE, "%s is not online.", "%s не в сети.");
        add(LCLang.BUSINESS_ALREADY_MEMBER, "%s already belongs to this business.", "%s уже состоит в этом бизнесе.");
        add(LCLang.BUSINESS_PARTNERS_FULL, "A business can have at most %s co-owners and employees.", "У бизнеса может быть не больше %s совладельцев и сотрудников.");
        add(LCLang.BUSINESS_INVITED_EMPLOYEE, "%s offers you a job at %s for %s a day. Press N to answer.", "%s предлагает вам работу в «%s» за %s в день. Нажмите N, чтобы ответить.");
        add(LCLang.BUSINESS_INVITED_CO_OWNER, "%s offers to make you a co-owner of %s. Press N to answer.", "%s предлагает вам стать совладельцем «%s». Нажмите N, чтобы ответить.");
        add(LCLang.BUSINESS_TOAST_INVITE, "Business invitation", "Приглашение в бизнес");
        add(LCLang.BUSINESS_INVITE_SENT, "Invitation sent to %s.", "Приглашение отправлено: %s.");
        add(LCLang.BUSINESS_INVITE_WAITING, "You have a business invitation. Press N to answer it.", "У вас есть приглашение в бизнес. Нажмите N, чтобы ответить.");
        add(LCLang.BUSINESS_INVITE_DECLINED, "%s declined your invitation to %s.", "%s отклонил(а) приглашение в «%s».");
        add(LCLang.BUSINESS_INVITE_ACCEPTED, "%s joined %s as %s.", "%s присоединился(-ась) к «%s»: %s.");
        add(LCLang.BUSINESS_DECLINED, "Invitation declined.", "Приглашение отклонено.");
        add(LCLang.BUSINESS_JOINED, "You joined %s as %s.", "Вы присоединились к «%s»: %s.");
        add(LCLang.BUSINESS_WAGE_CHANGED, "Your wage was changed to %s a day.", "Ваша зарплата изменена: %s в день.");
        add(LCLang.BUSINESS_WAGE_SET, "%s now earns %s a day.", "%s теперь получает %s в день.");
        add(LCLang.BUSINESS_REMOVED, "You were removed from the business %s.", "Вас убрали из бизнеса «%s».");
        add(LCLang.BUSINESS_PERSON_REMOVED, "%s was removed from the business.", "%s убран(а) из бизнеса.");
        add(LCLang.BUSINESS_OWNER_CANNOT_LEAVE, "The owner cannot leave. Sell or give up the property at a real estate agency instead.", "Владелец не может уйти. Продайте или освободите недвижимость в агентстве.");
        add(LCLang.BUSINESS_PERSON_LEFT, "%s left the business %s.", "%s ушёл (ушла) из бизнеса «%s».");
        add(LCLang.BUSINESS_LEFT, "You left %s.", "Вы ушли из «%s».");
        add(LCLang.BUSINESS_BALANCE_RETURNED, "The business account of %s was paid out to you: %s.", "Вам выплачен остаток счёта бизнеса «%s»: %s.");
        add(LCLang.BUSINESS_SOLD, "%s has a new owner; you are no longer part of it.", "У «%s» новый владелец; вы больше не участвуете в этом бизнесе.");
        add(LCLang.BUSINESS_CLOSED, "The business %s has closed.", "Бизнес «%s» закрыт.");
        add(LCLang.BUSINESS_COUNTER_CLOSED, "Closed: nobody works here at the moment.", "Закрыто: сейчас здесь никто не работает.");
        add(LCLang.BUSINESS_CANNOT_AFFORD, "The business cannot afford to buy this right now.", "Бизнесу сейчас не по карману это купить.");
        add(LCLang.BUSINESS_PENDING_PAID, "While you were away your businesses paid you %s (%s payments).", "Пока вас не было, бизнес перечислил вам %s (выплат: %s).");
        add(LCLang.BUSINESS_PAYOUT_RECEIVED, "%s: your profit share %s (%s day(s)).", "«%s»: ваша доля прибыли %s (дней: %s).");
        add(LCLang.BUSINESS_WAGE_RECEIVED, "%s paid your wage: %s.", "«%s» выплатил вам зарплату: %s.");
        add(LCLang.BUSINESS_WAGE_UNPAID, "%s could not pay your wage of %s: its account is empty.", "«%s» не смог выплатить зарплату %s: на счёте нет денег.");
        add(LCLang.BUSINESS_WAGE_UNPAID_OWNER, "%s could not pay %s's wage: the account is empty.", "«%s» не смог выплатить зарплату игроку %s: на счёте нет денег.");
        add(LCLang.BUSINESS_NOTICE_ROBBERY, "%s was robbed! Robbers took %s and some goods. Being there scares them off.", "«%s» ограбили! Унесли %s и часть товара. Ваше присутствие отпугивает грабителей.");
        add(LCLang.BUSINESS_NOTICE_FINED, "%s failed an inspection: fine %s. Skilled staff and your presence help.", "«%s» не прошёл проверку: штраф %s. Помогают опытный персонал и ваше присутствие.");
        add(LCLang.BUSINESS_NOTICE_STAFF_QUIT, "The staff of %s quit after %s days of unpaid debts. Deposit money and hire again.", "Персонал «%s» уволился после %s дн. долгов. Пополните счёт и наймите снова.");
        add(LCLang.BUSINESS_NOTICE_NEGATIVE, "The account of %s is negative: %s. Deposit money before the staff quits.", "Счёт «%s» в минусе: %s. Пополните его, пока персонал не уволился.");
        add(LCLang.BUSINESS_TOAST_DAY, "Business day closed: %s", "Итоги дня: %s");
        add(LCLang.BUSINESS_TOAST_PROFIT, "Profit %s (sales %s)", "Прибыль %s (продажи %s)");
        add(LCLang.BUSINESS_TOAST_LOSS, "Loss %s (sales %s)", "Убыток %s (продажи %s)");
        add(LCLang.CMD_BUSINESS_NONE, "No business here and you run none.", "Здесь нет бизнеса, и у вас его нет.");
        add(LCLang.CMD_BUSINESS_LIST_EMPTY, "%s has no business.", "У %s нет бизнеса.");
        add(LCLang.CMD_BUSINESS_LIST_ENTRY, "%s · %s · %s · account %s", "%s · %s · %s · счёт %s");
        add(LCLang.CMD_BUSINESS_INFO, "%s (%s), owner %s: account %s, staff %s, co-owners %s, employees %s, payout %s%%", "%s (%s), владелец %s: счёт %s, персонал %s, совладельцев %s, сотрудников %s, выплата %s%%");
        add(LCLang.CMD_BUSINESS_LAST_DAY, "Day %s: income %s, expenses %s, profit %s, customers %s, sales %s, %s", "День %s: доход %s, расход %s, прибыль %s, покупателей %s, продаж %s, %s");
        add(LCLang.CMD_BUSINESS_DAYS, "%s: worked off %s day(s), account now %s.", "%s: обработано дней: %s, на счёте %s.");
        add(LCLang.CMD_BUSINESS_CASH, "%s: account now %s.", "%s: на счёте %s.");
        add(LCLang.CMD_BUSINESS_UNKNOWN_EVENT, "Unknown event: %s", "Неизвестное событие: %s");
        add(LCLang.CMD_BUSINESS_EVENT, "Next business day of %2$s: %1$s.", "Следующий рабочий день «%2$s»: %1$s.");
        add(LCLang.CMD_BUSINESS_PRESENCE, "You count as %s min inside %s today.", "Считается, что сегодня вы провели %s мин в «%s».");
        add(dev.livingcities.business.BusinessType.SHOP.translationKey(), "Shop", "Магазин");
        add(dev.livingcities.business.BusinessType.CAFE.translationKey(), "Cafe", "Кафе");
        add(dev.livingcities.business.BusinessType.GAS_STATION.translationKey(), "Gas station", "Заправка");
        add(dev.livingcities.business.BusinessType.OFFICE.translationKey(), "Office", "Офис");
        add(dev.livingcities.business.BusinessRole.OWNER.translationKey(), "Owner", "Владелец");
        add(dev.livingcities.business.BusinessRole.CO_OWNER.translationKey(), "Co-owner", "Совладелец");
        add(dev.livingcities.business.BusinessRole.EMPLOYEE.translationKey(), "Employee", "Сотрудник");
        add(dev.livingcities.business.BusinessEvent.NONE.translationKey(), "Ordinary day", "Обычный день");
        add(dev.livingcities.business.BusinessEvent.SALES_BOOM.translationKey(), "Sales boom", "Наплыв покупателей");
        add(dev.livingcities.business.BusinessEvent.SLOW_DAY.translationKey(), "Slow day", "Затишье");
        add(dev.livingcities.business.BusinessEvent.INSPECTION_PASSED.translationKey(), "Inspection passed", "Проверка пройдена");
        add(dev.livingcities.business.BusinessEvent.INSPECTION_FINED.translationKey(), "Inspection: fine", "Проверка: штраф");
        add(dev.livingcities.business.BusinessEvent.ROBBERY.translationKey(), "Robbery", "Ограбление");
        add(dev.livingcities.business.BusinessEvent.ROBBERY_PREVENTED.translationKey(), "Robbery prevented", "Ограбление предотвращено");
        add(dev.livingcities.business.BusinessEvent.STAFF_SICK.translationKey(), "Staff member ill", "Сотрудник заболел");
    }

    private void stage8() {
        add(LCLang.CREATIVE_TAB_FURNITURE, "LivingCities Furniture", "LivingCities: мебель");
        add(LCLang.KEY_FURNITURE_EDIT, "Home Edit Mode", "Режим редактирования дома");
        add(LCLang.KEY_FURNITURE_CATALOG, "Edit Mode: Catalog", "Редактирование: каталог");
        add(LCLang.KEY_FURNITURE_ROTATE, "Edit Mode: Rotate", "Редактирование: повернуть");
        add(LCLang.KEY_FURNITURE_VARIANT, "Edit Mode: Change Variant", "Редактирование: сменить вариант");
        add(LCLang.FURNITURE_TOOLTIP_SEAT, "Right-click with an empty hand to sit down.", "ПКМ пустой рукой — сесть.");
        add(LCLang.FURNITURE_TOOLTIP_TOGGLE, "Right-click to switch on or off.", "ПКМ — включить или выключить.");
        add(LCLang.FURNITURE_TOOLTIP_CURTAIN, "Right-click to open or close.", "ПКМ — открыть или закрыть.");
        add(LCLang.FURNITURE_TOOLTIP_STORAGE, "Storage: %s slots", "Хранилище: %s ячеек");
        add(LCLang.FURNITURE_TOOLTIP_LIGHT, "Light level: %s", "Уровень света: %s");
        add(LCLang.FURNITURE_TOOLTIP_BOUNCY, "Jump on it! Sneak to land softly", "Прыгайте! Присядьте, чтобы мягко приземлиться");
        add(LCLang.FURNITURE_TOOLTIP_BED, "Sleep here and set your spawn point. Citizens can live here.", "Здесь можно спать и задать точку возрождения. Подходит жителям как кровать.");
        // Stage 13: working furniture
        add(LCLang.FURNITURE_TOOLTIP_USE_CRAFT, "Right-click to craft (a 3×3 crafting grid).", "ПКМ — крафт (сетка 3×3, как у верстака).");
        add(LCLang.FURNITURE_TOOLTIP_USE_LOOM, "Right-click to use it as a loom (banners).", "ПКМ — работает как ткацкий станок (флаги).");
        add(LCLang.FURNITURE_TOOLTIP_USE_CARTOGRAPHY, "Right-click to use it as a cartography table.", "ПКМ — работает как стол картографа.");
        add(LCLang.FURNITURE_TOOLTIP_USE_COOK, "Right-click with raw food to cook it.", "ПКМ сырой едой — приготовить её.");
        add(LCLang.FURNITURE_TOOLTIP_USE_COOK_LIT, "Light it, then right-click with raw food to cook it.", "Разожгите, затем ПКМ сырой едой — приготовить её.");
        add(LCLang.FURNITURE_TOOLTIP_USE_WATER, "Right-click with a bucket or a glass bottle to fill it with water.", "ПКМ ведром или пустой бутылкой — набрать воды.");
        add(LCLang.FURNITURE_TOOLTIP_USE_COFFEE, "Right-click for a coffee: Speed and Haste for %s s.", "ПКМ — чашка кофе: скорость и спешка на %s с.");
        add(LCLang.FURNITURE_TOOLTIP_USE_TEA, "Right-click for a cup of tea: Regeneration for %s s.", "ПКМ — чашка чая: регенерация на %s с.");
        add(LCLang.FURNITURE_TOOLTIP_USE_SNACK, "Right-click to buy a snack for %s.", "ПКМ — купить перекус за %s.");
        add(LCLang.FURNITURE_TOOLTIP_USE_REGISTER, "Place on a shop counter and right-click to shop.", "Установите на прилавок и нажмите ПКМ для покупок.");
        add(LCLang.FURNITURE_TOOLTIP_USE_GUMBALL, "Right-click to buy a gumball for %s.", "ПКМ — купить жвачку за %s.");
        add(LCLang.FURNITURE_TOOLTIP_USE_MUSIC, "Switch it on to hear music (one record after another).", "Включите — играет музыка (пластинки одна за другой).");
        add(LCLang.FURNITURE_TOOLTIP_USE_INSTRUMENT, "Right-click to play a note; the pitch depends on where you hit it.", "ПКМ — сыграть ноту; высота зависит от места удара.");
        add(LCLang.FURNITURE_TOOLTIP_USE_CLOCK, "Right-click to see the time.", "ПКМ — узнать время.");
        add(LCLang.FURNITURE_TOOLTIP_USE_CALENDAR, "Right-click to see the date.", "ПКМ — узнать дату.");
        add(LCLang.FURNITURE_TOOLTIP_USE_ARCADE, "Right-click to play for %s. High scores win experience!", "ПКМ — сыграть за %s. За рекорд — опыт!");
        add(LCLang.FURNITURE_TOOLTIP_USE_DARTS, "Right-click to throw three darts.", "ПКМ — бросить три дротика.");
        add(LCLang.FURNITURE_TOOLTIP_USE_CARDIO, "Right-click to train: you get hungry, but gain Speed for %s s.", "ПКМ — тренировка: тратит сытость, даёт скорость на %s с.");
        add(LCLang.FURNITURE_TOOLTIP_USE_STRENGTH, "Right-click to train: you get hungry, but gain Strength for %s s.", "ПКМ — тренировка: тратит сытость, даёт силу на %s с.");
        add(LCLang.FURNITURE_TOOLTIP_USE_TRASH, "Right-click to open: everything put inside is destroyed.", "ПКМ — открыть: всё, что положено внутрь, уничтожается.");
        add(LCLang.FURNITURE_TOOLTIP_USE_NOTICE, "Right-click for city digest & job of the day (Shift + right-click: GPS waypoint).", "ПКМ — сводка района и вакансия дня (Shift + ПКМ: GPS-метка).");
        add(LCLang.FURNITURE_TOOLTIP_USE_COOLER, "Right-click with an empty hand for a glass of cool water, or with a bottle to fill it.", "ПКМ пустой рукой — выпить стакан прохладной воды; с бутылкой — наполнить её.");
        add(LCLang.FURNITURE_TOOLTIP_ENCHANT, "Powers a nearby enchanting table like a bookshelf.", "Усиливает стол зачарований, как книжная полка.");
        add(LCLang.FURNITURE_TOOLTIP_WARMTH, "While lit, warms people nearby and slowly heals them.", "Пока горит, согревает и понемногу лечит тех, кто рядом.");
        add(LCLang.FURNITURE_USE_SWITCH_ON, "Light it first (right-click with an empty hand).", "Сначала разожгите (ПКМ пустой рукой).");
        add(LCLang.FURNITURE_USE_COOKED, "Cooked: %s", "Приготовлено: %s");
        add(LCLang.FURNITURE_USE_COFFEE, "A cup of hot coffee. You feel wide awake!", "Чашка горячего кофе. Бодрость!");
        add(LCLang.FURNITURE_USE_TEA, "A cup of tea. How relaxing.", "Чашка чая. Как спокойно.");
        add(LCLang.FURNITURE_USE_BOUGHT, "Bought %s for %s.", "Куплено: %s за %s.");
        add(LCLang.FURNITURE_USE_NO_MONEY, "Not enough money: %s needed (cash or your debit card).", "Недостаточно денег: нужно %s (наличные или своя банковская карта).");
        add(LCLang.FURNITURE_USE_CLOCK, "It is %s, %s.", "Сейчас %s, %s.");
        add(LCLang.FURNITURE_USE_CALENDAR, "Day %s, %s. Days until the weekend: %s.", "День %s, %s. До выходных: %s дн.");
        add(LCLang.FURNITURE_USE_CALENDAR_WEEKEND, "Day %s, %s. It is the weekend!", "День %s, %s. Выходные!");
        add(LCLang.FURNITURE_USE_ARCADE, "Game over! Score: %s", "Игра окончена! Очки: %s");
        add(LCLang.FURNITURE_USE_ARCADE_PRIZE, "High score: %s! Prize: %s experience.", "Рекорд: %s! Приз: %s опыта.");
        add(LCLang.FURNITURE_USE_DARTS, "Darts: %s + %s + %s = %s", "Дартс: %s + %s + %s = %s");
        add(LCLang.FURNITURE_USE_CARDIO, "Good cardio workout: Speed for %s s.", "Хорошая кардиотренировка: скорость на %s с.");
        add(LCLang.FURNITURE_USE_STRENGTH, "Good strength workout: Strength for %s s.", "Хорошая силовая тренировка: сила на %s с.");
        add(LCLang.FURNITURE_USE_TOO_HUNGRY, "You are too hungry to train.", "Вы слишком голодны для тренировки.");
        add(LCLang.FURNITURE_USE_TRASH_TITLE, "Trash (items are destroyed)", "Мусор (предметы уничтожаются)");
        add(LCLang.FURNITURE_USE_TRASHED, "Threw away %s items.", "Выброшено предметов: %s.");
        add(LCLang.FURNITURE_USE_WORKOUT_COOLDOWN, "Catch your breath! %s s.", "Передохни немного! %s сек.");
        add(LCLang.FURNITURE_USE_WORKOUT_SET, " (#%s)", " (#%s)");
        add(LCLang.FURNITURE_USE_WORKOUT_COMBO, " (#%s COMBO!)", " (#%s COMBO!)");
        add(LCLang.FURNITURE_USE_COOLER_DRINK, "A glass of cool spring water. Refreshing!", "Стакан прохладной воды. Освежает!");
        add(LCLang.FURNITURE_USE_COOLER_COOLDOWN, "Already refreshed! Wait %s s.", "Вы уже попили! Подождите %s сек.");
        add(LCLang.FURNITURE_NOTICE_HEADER, "═══ Bulletin Board ═══", "═══ Доска объявлений ═══");
        add(LCLang.FURNITURE_NOTICE_DISTRICT, "District: %s", "Район: %s");
        add(LCLang.FURNITURE_NOTICE_BUILDING, " (building: %s fl., %s apt.)", " (дом: %s эт., %s кв.)");
        add(LCLang.FURNITURE_NOTICE_TIME, "Time: %s | %s, day %s", "Время: %s | %s, день %s");
        add(LCLang.FURNITURE_NOTICE_WEATHER, "Weather: %s", "Погода: %s");
        add(LCLang.FURNITURE_NOTICE_WEATHER_CLEAR, "Clear (+22°C)", "Ясно (+22°C)");
        add(LCLang.FURNITURE_NOTICE_WEATHER_RAIN, "Rain (+14°C) — bring an umbrella", "Дождь (+14°C) — не забудьте зонт");
        add(LCLang.FURNITURE_NOTICE_WEATHER_STORM, "Thunderstorm (+11°C) — stay safe!", "Гроза (+11°C) — будьте осторожны!");
        add(LCLang.FURNITURE_NOTICE_JOB, "Job of the day: %s | Tel: %s", "Вакансия дня: %s | Тел: %s");
        add(LCLang.FURNITURE_NOTICE_JOB_PAY, "  Pay: %s/h, shift %s", "  Оплата: %s/ч, смена %s");
        add(LCLang.FURNITURE_NOTICE_JOB_PLACE, "  Location: %s (~%s m)", "  Место: %s (~%s м)");
        add(LCLang.FURNITURE_NOTICE_HINT, "Shift + right-click: set GPS waypoint / open Job Center", "Shift + ПКМ: поставить GPS-метку на вакансию / открыть биржу труда");
        add(LCLang.FURNITURE_NOTICE_WAYPOINT, "GPS waypoint set for %s!", "GPS-метка на вакансию «%s» установлена!");
        add(LCLang.FURNITURE_CATALOG_TOOLTIP, "Right-click to browse the furniture store: buy and order delivery home.", "ПКМ — каталог мебельного магазина: покупка и доставка домой.");
        add(LCLang.FURNITURE_EDIT_ON, "Edit mode: %s. B — catalog, H — exit.", "Режим редактирования: %s. B — каталог, H — выход.");
        add(LCLang.FURNITURE_EDIT_OFF, "Edit mode off.", "Режим редактирования выключен.");
        add(LCLang.FURNITURE_EDIT_LEFT, "You left the home: edit mode off.", "Вы вышли из дома: режим редактирования выключен.");
        add(LCLang.FURNITURE_EDIT_LOST, "You can no longer edit this home: edit mode off.", "Вы больше не можете редактировать этот дом: режим выключен.");
        add(LCLang.FURNITURE_EDIT_NO_HOME, "Stand inside your home (or one you have a key to) to edit it.", "Чтобы редактировать дом, встаньте внутри своего дома (или дома, от которого у вас есть ключ).");
        add(LCLang.FURNITURE_EDIT_NOT_ALLOWED, "This is not your home and you have no key to it.", "Это не ваш дом, и ключа от него у вас нет.");
        add(LCLang.FURNITURE_OUTSIDE, "That is outside the home you are editing.", "Это за пределами редактируемого дома.");
        add(LCLang.FURNITURE_TOO_FAR, "Too far away.", "Слишком далеко.");
        add(LCLang.FURNITURE_NO_ROOM, "There is no room for %s here.", "Здесь нет места для: %s.");
        add(LCLang.FURNITURE_NOT_STORED, "No %s in this home's storage. Buy one at a furniture store.", "В хранилище дома нет: %s. Купите в мебельном магазине.");
        add(LCLang.FURNITURE_PLACED, "Placed: %s", "Поставлено: %s");
        add(LCLang.FURNITURE_PICKED, "Moved to storage: %s", "Убрано в хранилище: %s");
        add(LCLang.FURNITURE_PICKED_CONTENTS, "Moved to storage: %s. Its contents (%s items) went to your inventory.", "Убрано в хранилище: %s. Содержимое (%s шт.) — в ваш инвентарь.");
        add(LCLang.FURNITURE_NOT_FURNITURE, "That is not a piece of furniture.", "Это не мебель.");
        add(LCLang.FURNITURE_ROTATE_BLOCKED, "No room to turn it.", "Нет места, чтобы повернуть.");
        add(LCLang.FURNITURE_VARIANT, "Changed to %s.", "Заменено на: %s.");
        add(LCLang.FURNITURE_VARIANT_PAID, "Changed to %s for %s.", "Заменено на: %s за %s.");
        add(LCLang.FURNITURE_NO_VARIANTS, "%s has no other variants.", "У предмета «%s» нет других вариантов.");
        add(LCLang.FURNITURE_INSUFFICIENT, "Not enough money: %s needed.", "Недостаточно денег: нужно %s.");
        add(LCLang.FURNITURE_TAKEN, "Took %s × %s from storage.", "Взято из хранилища: %s × %s.");
        add(LCLang.FURNITURE_STORED_ALL, "Put %s pieces of furniture into storage.", "В хранилище убрано предметов мебели: %s.");
        add(LCLang.FURNITURE_NOTHING_TO_STORE, "You carry no furniture.", "У вас нет мебели в инвентаре.");
        add(LCLang.FURNITURE_MATERIAL_DONE, "Renovated %s blocks with %s for %s.", "Отремонтировано блоков: %s (%s) за %s.");
        add(LCLang.FURNITURE_MATERIAL_INVALID, "This surface cannot be renovated (aim at a plain wall, floor or ceiling).", "Эту поверхность нельзя отремонтировать (наведитесь на обычную стену, пол или потолок).");
        add(LCLang.FURNITURE_MATERIAL_SAME, "The surface already has this material.", "У поверхности уже этот материал.");
        add(LCLang.FURNITURE_BOUGHT_CARRY, "Bought %s × %s for %s.", "Куплено: %s × %s за %s.");
        add(LCLang.FURNITURE_BOUGHT_DELIVERY, "Bought %s × %s for %s. Delivery to %s in about %s min.", "Куплено: %s × %s за %s. Доставка в «%s» примерно через %s мин.");
        add(LCLang.FURNITURE_DELIVERED, "Furniture delivery: %s × %s arrived at %s (see the furniture storage in edit mode).", "Доставка мебели: %s × %s прибыло в «%s» (ищите в хранилище в режиме редактирования).");
        add(LCLang.FURNITURE_DELIVERY_RETURNED, "Your home is gone, so the delivery (%s × %s) was handed to you.", "Дома больше нет, поэтому доставку (%s × %s) передали вам.");
        add(LCLang.FURNITURE_STORAGE_RETURNED, "The furniture storage of %s was returned to you: %s pieces.", "Мебель из хранилища «%s» возвращена вам: %s шт.");
        add(LCLang.FURNITURE_STORE_TOO_FAR, "Come closer to the catalog stand.", "Подойдите ближе к стойке каталога.");
        add(LCLang.FURNITURE_NOT_MEMBER, "You cannot have furniture delivered there.", "Туда нельзя оформить доставку.");
        add(LCLang.FURNITURE_EDIT_TITLE, "Furniture Catalog", "Каталог мебели");
        add(LCLang.FURNITURE_EDIT_HEADER, "Editing: %s", "Редактирование: %s");
        add(LCLang.FURNITURE_EDIT_HELP, "Left click: place it · right click: take into inventory (Shift: 64)", "ЛКМ — выбрать для расстановки · ПКМ — взять в инвентарь (Shift — 64)");
        add(LCLang.FURNITURE_GRID_HELP, "Left click to place, right click to take into inventory.", "ЛКМ — расставить, ПКМ — взять в инвентарь.");
        add(LCLang.FURNITURE_FILTER_ALL, "Show: all", "Показ: всё");
        add(LCLang.FURNITURE_FILTER_STORED, "Show: in storage", "Показ: в хранилище");
        add(LCLang.FURNITURE_STORE_ALL, "Store carried furniture", "Убрать мебель из инвентаря");
        add(LCLang.FURNITURE_CLEAR_SELECTION, "Clear selection", "Снять выбор");
        add(LCLang.FURNITURE_STORAGE_EMPTY, "Nothing here yet. Buy furniture at a furniture store (delivery goes into this storage) or pick up pieces in the home with a left click.", "Здесь пока пусто. Купите мебель в мебельном магазине (доставка придёт в это хранилище) или уберите предметы в доме левым кликом.");
        add(LCLang.FURNITURE_IN_STORAGE, "In storage: %s", "В хранилище: %s");
        add(LCLang.FURNITURE_VARIANT_PRICE, "Changing a placed piece's variant (V) costs %s%% of its price.", "Смена варианта поставленного предмета (V) стоит %s%% его цены.");
        add(LCLang.FURNITURE_MATERIAL_PRICE, "%s per block", "%s за блок");
        add(LCLang.FURNITURE_MATERIAL_HELP, "Right-click a wall, floor or ceiling: the whole connected surface changes.", "ПКМ по стене, полу или потолку — меняется вся связанная поверхность.");
        add(LCLang.FURNITURE_DELIVERIES_PENDING, "Deliveries on the way: %s", "Доставок в пути: %s");
        add(LCLang.FURNITURE_HUD_SELECTED, "Selected: %s (in storage: %s)", "Выбрано: %s (в хранилище: %s)");
        add(LCLang.FURNITURE_HUD_SELECTED_CREATIVE, "Selected: %s (creative: unlimited)", "Выбрано: %s (творческий режим: без ограничений)");
        add(LCLang.FURNITURE_HUD_MATERIAL, "Material: %s (%s per block)", "Материал: %s (%s за блок)");
        add(LCLang.FURNITURE_HUD_NOTHING, "Nothing selected: press B for the catalog", "Ничего не выбрано: B — каталог");
        add(LCLang.FURNITURE_HUD_KEYS, "RMB place · LMB pick up · MMB select the piece looked at", "ПКМ — поставить · ЛКМ — убрать · СКМ — выбрать предмет под прицелом");
        add(LCLang.FURNITURE_HUD_KEYS_2, "R rotate · V variant (Shift: back) · B catalog · H exit", "R — повернуть · V — вариант (Shift — назад) · B — каталог · H — выход");
        add(LCLang.FURNITURE_STORE_TITLE, "Furniture Store", "Мебельный магазин");
        add(LCLang.FURNITURE_STORE_BALANCE, "Card: %s · Cash: %s", "Карта: %s · Наличные: %s");
        add(LCLang.FURNITURE_STORE_PRICE, "Price: %s", "Цена: %s");
        add(LCLang.FURNITURE_STORE_QUANTITY, "Quantity: %s", "Количество: %s");
        add(LCLang.FURNITURE_STORE_TOTAL, "Total: %s", "Итого: %s");
        add(LCLang.FURNITURE_STORE_CARRY, "Take it with me", "Забрать с собой");
        add(LCLang.FURNITURE_STORE_PAY_CARD, "Pay: debit card", "Оплата: картой");
        add(LCLang.FURNITURE_STORE_PAY_CASH, "Pay: cash", "Оплата: наличными");
        add(LCLang.FURNITURE_STORE_BUY, "Buy", "Купить");
        add(LCLang.FURNITURE_STORE_HINT_CARRY, "The pieces go to your inventory. Click the destination button to deliver home.", "Предметы попадут в инвентарь. Нажмите кнопку назначения, чтобы оформить доставку домой.");
        add(LCLang.FURNITURE_STORE_HINT_DELIVERY, "Delivered in about %s min into the home's furniture storage (edit mode, key H).", "Доставка примерно через %s мин в хранилище мебели дома (режим редактирования, клавиша H).");
        add(LCLang.CMD_FURNITURE_LIST, "%s furniture types, %s blocks (furniture, colours and materials).", "Типов мебели: %s, блоков: %s (мебель, цвета и материалы).");
        add(LCLang.CMD_FURNITURE_STORAGE_EMPTY, "The furniture storage of %s is empty.", "Хранилище мебели «%s» пусто.");
        add(LCLang.CMD_FURNITURE_STORAGE_HEADER, "Furniture storage of %s:", "Хранилище мебели «%s»:");
        add(LCLang.CMD_FURNITURE_STORAGE_ENTRY, " %s × %s (%s)", " %s × %s (%s)");
        add(LCLang.CMD_FURNITURE_UNKNOWN, "Unknown furniture: %s", "Неизвестная мебель: %s");
        add(LCLang.CMD_FURNITURE_ADDED, "Added %s × %s to the storage of %s.", "Добавлено %s × %s в хранилище «%s».");
        add(LCLang.CMD_FURNITURE_CLEARED, "Removed %s pieces from the storage of %s.", "Удалено предметов: %s из хранилища «%s».");
        add(LCLang.CMD_FURNITURE_DELIVER, "%s deliveries arrive now.", "Доставок прибывает сейчас: %s.");
        FurnitureNames.texts().forEach(text -> add(text.key(), text.en(), text.ru()));
    }

    private void general() {
        for (var style : dev.livingcities.furniture.Garment.STYLES) add("item.livingcities." + style.id(), style.en, style.ru);
        add("message.livingcities.rack_full", "Both hangers are occupied. Use an empty hand to take a piece.", "Оба места заняты. Снимите вещь пустой рукой.");
        add("message.livingcities.rack_empty", "Use a top or trousers on this hanger.", "Возьмите верхнюю одежду или брюки и нажмите ПКМ по плечикам.");
        add("tooltip.livingcities.garment_rail", "Two hangers. Use clothing to hang, an empty hand to take.", "Два места. ПКМ с одеждой — повесить, пустой рукой — снять.");
        add(LCLang.CREATIVE_TAB_MAIN, "LivingCities", "LivingCities");
        add(LCLang.MOD_DESCRIPTION,
                "Life in a modern city: living citizens with daily routines, money, banks, shops and, in later versions, generated cities, jobs and property.",
                "Жизнь в современном городе: живые жители с распорядком дня, деньги, банки, магазины, а в следующих версиях — генерация городов, работа и недвижимость.");
        add(LCLang.POS, "%s, %s, %s", "%s, %s, %s");
        add(LCLang.POS_DIMENSION, "%s, %s, %s (%s)", "%s, %s, %s (%s)");
        add(LCLang.NONE, "none", "нет");
    }

    private void diagnostics() {
        add(LCItems.DIAGNOSTIC_CARD.get().getDescriptionId(), "Diagnostic Card", "Диагностическая карта");
        add(LCLang.DIAGNOSTIC_CARD_TOOLTIP,
                "Right-click to check the connection to the server.",
                "ПКМ — проверить связь с сервером.");
        add(LCLang.DIAGNOSTIC_CARD_USES, "Checks performed: %s", "Проверок выполнено: %s");
        add(LCLang.DIAGNOSTIC_TOAST_TITLE, "LivingCities is working", "LivingCities работает");
        add(LCLang.DIAGNOSTIC_TOAST_BODY, "Server confirmed check #%s", "Сервер подтвердил проверку №%s");

        add(LCBlocks.DIAGNOSTIC_TERMINAL.get().getDescriptionId(), "Diagnostic Terminal", "Диагностический терминал");
        add(LCLang.DIAGNOSTIC_TERMINAL_TOOLTIP,
                "Its counter is stored in the world and validated by the server.",
                "Счётчик хранится в мире и проверяется сервером.");
        add(LCLang.DIAGNOSTIC_TERMINAL_TITLE, "Diagnostic Terminal", "Диагностический терминал");
        add(LCLang.DIAGNOSTIC_TERMINAL_COUNTER, "Counter: %s / %s", "Счётчик: %s / %s");
        add(LCLang.DIAGNOSTIC_TERMINAL_HINT,
                "Every press is sent to the server, checked and saved with the world.",
                "Каждое нажатие отправляется на сервер, проверяется и сохраняется вместе с миром.");
        add(LCLang.DIAGNOSTIC_TERMINAL_PRESS, "Press", "Нажать");
        add(LCLang.DIAGNOSTIC_TERMINAL_RESET, "Reset", "Сбросить");
        add(LCLang.DIAGNOSTIC_TERMINAL_LIMIT,
                "The counter has reached its limit (%s).",
                "Счётчик достиг предела (%s).");
        add(LCLang.SUBTITLE_DIAGNOSTIC_BEEP, "Terminal beeps", "Терминал пищит");
    }

    private void money() {
        add(LCLang.MONEY_STYLE, "en", "ru");
        add(LCLang.CURRENCY_VALUE, "Value: %s", "Номинал: %s");
        add(LCLang.CURRENCY_STACK_VALUE, "Stack: %s", "Вся стопка: %s");
        add(LCItems.currency(Denomination.COIN_1).get().getDescriptionId(), "1 Cent Coin", "Монета в 1 цент");
        add(LCItems.currency(Denomination.COIN_5).get().getDescriptionId(), "5 Cent Coin", "Монета в 5 центов");
        add(LCItems.currency(Denomination.COIN_10).get().getDescriptionId(), "10 Cent Coin", "Монета в 10 центов");
        add(LCItems.currency(Denomination.COIN_25).get().getDescriptionId(), "25 Cent Coin", "Монета в 25 центов");
        add(LCItems.currency(Denomination.BANKNOTE_1).get().getDescriptionId(), "1 Dollar Bill", "Банкнота в 1 доллар");
        add(LCItems.currency(Denomination.BANKNOTE_5).get().getDescriptionId(), "5 Dollar Bill", "Банкнота в 5 долларов");
        add(LCItems.currency(Denomination.BANKNOTE_10).get().getDescriptionId(), "10 Dollar Bill", "Банкнота в 10 долларов");
        add(LCItems.currency(Denomination.BANKNOTE_20).get().getDescriptionId(), "20 Dollar Bill", "Банкнота в 20 долларов");
        add(LCItems.currency(Denomination.BANKNOTE_50).get().getDescriptionId(), "50 Dollar Bill", "Банкнота в 50 долларов");
        add(LCItems.currency(Denomination.BANKNOTE_100).get().getDescriptionId(), "100 Dollar Bill", "Банкнота в 100 долларов");

        add(LCItems.DEBIT_CARD.get().getDescriptionId(), "Debit Card", "Банковская карта");
        add(LCLang.CARD_OWNER, "Owner: %s", "Владелец: %s");
        add(LCLang.CARD_UNLINKED, "Not linked. Right-click or use an ATM to link it to your account.",
                "Не привязана. ПКМ или банкомат привяжут её к вашему счёту.");
        add(LCLang.CARD_LINKED, "The card is now linked to your account.", "Карта привязана к вашему счёту.");
        add(LCLang.CARD_FOREIGN, "This card belongs to %s.", "Эта карта принадлежит игроку %s.");
        add(LCLang.CARD_BALANCE_TITLE, "LC Bank", "LC Bank");
        add(LCLang.CARD_BALANCE_BODY, "Checking: %s · Savings: %s", "Текущий: %s · Вклад: %s");
    }

    private void bank() {
        add(LCBlocks.ATM.get().getDescriptionId(), "ATM", "Банкомат");
        add(LCLang.ATM_TOOLTIP, "Needs a Debit Card in your inventory.", "Нужна банковская карта в инвентаре.");
        add(LCLang.ATM_TITLE, "ATM", "Банкомат");
        add(LCLang.ATM_NEED_CARD, "You need your own Debit Card.", "Нужна ваша собственная банковская карта.");
        add(LCLang.ATM_CHECKING, "Checking", "Текущий счёт");
        add(LCLang.ATM_SAVINGS, "Savings", "Вклад");
        add(LCLang.ATM_LOAN, "Loan debt", "Долг по кредиту");
        add(LCLang.ATM_CASH, "Cash on hand", "Наличные");
        add(LCLang.ATM_TAB_CASH, "Cash", "Наличные");
        add(LCLang.ATM_TAB_TRANSFER, "Transfer", "Перевод");
        add(LCLang.ATM_TAB_SAVINGS, "Savings", "Вклад");
        add(LCLang.ATM_TAB_LOAN, "Loan", "Кредит");
        add(LCLang.ATM_TAB_HISTORY, "History", "История");
        add(LCLang.ATM_AMOUNT, "Amount, e.g. 25.50", "Сумма, напр. 25,50");
        add(LCLang.ATM_RECIPIENT, "Player name", "Ник игрока");
        add(LCLang.ATM_DEPOSIT, "Deposit", "Внести");
        add(LCLang.ATM_WITHDRAW, "Withdraw", "Снять");
        add(LCLang.ATM_DEPOSIT_ALL, "Deposit all cash", "Внести все наличные");
        add(LCLang.ATM_SEND, "Send", "Отправить");
        add(LCLang.ATM_TO_SAVINGS, "To savings", "На вклад");
        add(LCLang.ATM_TO_CHECKING, "To checking", "На текущий");
        add(LCLang.ATM_TAKE_LOAN, "Take loan", "Взять кредит");
        add(LCLang.ATM_REPAY, "Repay", "Погасить");
        add(LCLang.ATM_WITHDRAW_INFO, "Withdrawal limit: %s at a time", "Лимит снятия: %s за раз");
        add(LCLang.ATM_TRANSFER_INFO, "Transfers go only to players who are online.",
                "Переводить можно только игрокам, которые сейчас в сети.");
        add(LCLang.ATM_SAVINGS_INFO, "Interest: %s%% per in-game day", "Доход: %s%% за игровой день");
        add(LCLang.ATM_LOAN_INFO, "Limit: %s · Interest: %s%% per day", "Лимит: %s · Ставка: %s%% в день");
        add(LCLang.ATM_HISTORY_EMPTY, "No transactions yet.", "Операций пока нет.");
        add(LCLang.ATM_HISTORY_DAY, "Day %s", "День %s");
        add(LCLang.ATM_LOADING, "Connecting to the bank…", "Связь с банком…");

        add(LCLang.BANK_INVALID_AMOUNT, "Enter a valid amount.", "Введите правильную сумму.");
        add(LCLang.BANK_INSUFFICIENT, "Not enough money in your checking account.", "Недостаточно денег на текущем счёте.");
        add(LCLang.BANK_INSUFFICIENT_CASH, "Not enough cash.", "Недостаточно наличных.");
        add(LCLang.BANK_INSUFFICIENT_SAVINGS, "Not enough money in savings.", "Недостаточно денег на вкладе.");
        add(LCLang.BANK_WITHDRAW_LIMIT, "You can withdraw at most %s at a time.", "За один раз можно снять не больше %s.");
        add(LCLang.BANK_DEPOSITED, "Deposited %s.", "Внесено %s.");
        add(LCLang.BANK_WITHDREW, "Withdrew %s.", "Снято %s.");
        add(LCLang.BANK_TRANSFER_SENT, "Sent %s to %s.", "Отправлено %s игроку %s.");
        add(LCLang.BANK_TRANSFER_RECEIVED_TITLE, "Money received", "Поступление денег");
        add(LCLang.BANK_TRANSFER_RECEIVED, "%s sent you %s.", "%s перевёл вам %s.");
        add(LCLang.BANK_TRANSFER_OFFLINE, "Player \"%s\" is not online.", "Игрок «%s» сейчас не в сети.");
        add(LCLang.BANK_TRANSFER_SELF, "You cannot send money to yourself.", "Нельзя переводить деньги самому себе.");
        add(LCLang.BANK_TO_SAVINGS, "Moved %s to savings.", "На вклад переведено %s.");
        add(LCLang.BANK_FROM_SAVINGS, "Moved %s to checking.", "На текущий счёт переведено %s.");
        add(LCLang.BANK_LOAN_TAKEN, "Loan of %s received.", "Получен кредит на %s.");
        add(LCLang.BANK_LOAN_LIMIT, "You can borrow at most %s more.", "Можно занять ещё не больше %s.");
        add(LCLang.BANK_LOAN_REPAID, "Repaid %s. Remaining debt: %s.", "Погашено %s. Остаток долга: %s.");
        add(LCLang.BANK_NO_LOAN, "You have no loan.", "У вас нет кредита.");
        add(LCLang.BANK_BALANCE_FULL, "The balance would exceed the bank's limit.", "Баланс превысил бы лимит банка.");

        for (TransactionType type : TransactionType.values()) {
            Entry entry = switch (type) {
                case OPENING -> new Entry("Account opened", "Открытие счёта");
                case DEPOSIT -> new Entry("Cash deposit", "Внесение наличных");
                case WITHDRAWAL -> new Entry("Cash withdrawal", "Снятие наличных");
                case TRANSFER_IN -> new Entry("Transfer from %s", "Перевод от %s");
                case TRANSFER_OUT -> new Entry("Transfer to %s", "Перевод игроку %s");
                case SAVINGS_IN -> new Entry("To savings", "На вклад");
                case SAVINGS_OUT -> new Entry("From savings", "С вклада");
                case SAVINGS_INTEREST -> new Entry("Savings interest", "Проценты по вкладу");
                case LOAN_TAKEN -> new Entry("Loan received", "Получение кредита");
                case LOAN_REPAID -> new Entry("Loan repayment", "Погашение кредита");
                case LOAN_INTEREST -> new Entry("Loan interest", "Проценты по кредиту");
                case SHOP_PURCHASE -> new Entry("Purchase: %s", "Покупка: %s");
                case SHOP_SALE -> new Entry("Sale: %s", "Продажа: %s");
                case QUEST_REWARD -> new Entry("Quest reward", "Награда за задание");
                case FINE -> new Entry("Police fine", "Штраф полиции");
                case ADMIN -> new Entry("Bank correction", "Корректировка банком");
                case WAGE -> new Entry("Salary: %s", "Зарплата: %s");
                case PROPERTY_PURCHASE -> new Entry("Property purchase: %s", "Покупка недвижимости: %s");
                case PROPERTY_SALE -> new Entry("Property sale: %s", "Продажа недвижимости: %s");
                case RENT -> new Entry("Rent: %s", "Аренда: %s");
                case KEY_COPY -> new Entry("Key copy", "Дубликат ключа");
                case LOCK_CHANGE -> new Entry("Lock change", "Замена замков");
                case FURNITURE -> new Entry("Furniture: %s", "Мебель: %s");
                case RENOVATION -> new Entry("Renovation", "Ремонт");
                case BUSINESS_DEPOSIT -> new Entry("Deposit to business account", "Пополнение счёта бизнеса");
                case BUSINESS_WITHDRAWAL -> new Entry("From business account", "Со счёта бизнеса");
                case BUSINESS_PAYOUT -> new Entry("Business profit share", "Доля прибыли бизнеса");
                case BUSINESS_WAGE -> new Entry("Wage from a player business", "Зарплата в бизнесе игрока");
                case WEDDING -> new Entry("Wedding", "Свадьба");
                case ADOPTION -> new Entry("Adoption fee", "Сбор за усыновление");
                case GROCERIES -> new Entry("Groceries for the family", "Продукты для семьи");
                case ONLINE_ORDER -> new Entry("Online order #%s", "Онлайн-заказ №%s");
                case TAXI -> new Entry("Taxi: %s", "Такси: %s");
                case AMBULANCE -> new Entry("Ambulance call", "Вызов скорой помощи");
            };
            add(type.translationKey(), entry.en(), entry.ru());
        }
    }

    private void shops() {
        add("tooltip.livingcities.fire_dispatch", "Right-click to locate nearby fires and check calls. Sneak and right-click to reset", "ПКМ — сводка об огне и тревогах. Shift + ПКМ — сброс тревог");
        add("tooltip.livingcities.fire_alarm", "Right-click to alert dispatch consoles within 10 blocks or cancel the alarm", "ПКМ — подать сигнал на пульты в радиусе 10 блоков или снять тревогу");
        add("tooltip.livingcities.air_pack", "Right-click for 30 seconds of Water Breathing. Recharges in one minute", "ПКМ — подводное дыхание на 30 секунд. Перезарядка за минуту");
        add("tooltip.livingcities.fire_extinguisher", "Right-click to extinguish one visible fire within 4 blocks", "ПКМ — потушить один видимый огонь в радиусе 4 блоков");
        add(LCItems.HOTEL_CARD.get().getDescriptionId(), "Hotel Keycard", "Карта номера");
        add(LCBlocks.PARK_SWING.get().getDescriptionId(), "Park Swing", "Парковые качели");
        add(LCEntities.PARK_RIDE.get().getDescriptionId(), "Playground Seat", "Сиденье аттракциона");
        add("tooltip.livingcities.park_swing", "Place on a clear 3×3 pad. Right-click the seat or frame", "Нужна свободная площадка 3×3. ПКМ по сиденью или раме");
        add("tooltip.livingcities.balcony_window", "Right-click to slide the window open or shut", "ПКМ — сдвинуть или закрыть створку");
        add("tooltip.livingcities.laundry_line", "Right-click to show or hide the decorative laundry", "ПКМ — развесить или убрать декоративное бельё");
        add("tooltip.livingcities.striped_awning", "Right-click to extend or roll up the awning", "ПКМ — развернуть или свернуть маркизу");
        add("tooltip.livingcities.rain_shoe", "Drips outdoors in rain with a downpipe above", "В дождь капает под водосточной трубой на улице");
        add("tooltip.livingcities.entry_panel", "Right-click to ring the handset on the other side of the wall", "ПКМ — позвонить на трубку за стеной");
        add("tooltip.livingcities.entry_phone", "Mount opposite the panel. Right-click to answer", "Установите напротив панели. ПКМ — ответить");
        add("message.livingcities.entry_pair", "Place the handset and panel on opposite faces of the same wall block", "Повесьте трубку и панель на разные стороны одного блока стены");
        add("message.livingcities.entry_calling", "Calling the lobby…", "Вызов в подъезд…");
        add("message.livingcities.entry_quiet", "No incoming call", "Входящих вызовов нет");
        add("message.livingcities.entry_answered", "Someone in the lobby answered", "В подъезде ответили на звонок");
        add("message.livingcities.entry_reply", "Visitor notified", "Гость получил сигнал ответа");
        add("message.livingcities.entry_building", "Floors %1$s · Apartments %2$s", "Этажей %1$s · Квартир %2$s");
        add("message.livingcities.entry_notice", "Please keep the entrance clear. Leave parcels in the locker", "Не загораживайте проход. Посылки оставляйте в шкафу");
        add("tooltip.livingcities.notice_case", "Right-click to read the building notice", "ПКМ — прочитать объявление о доме");
        add("tooltip.livingcities.play_spinner", "Right-click to ride the roundabout", "ПКМ — сесть на карусель");
        add("tooltip.livingcities.play_slide", "Step onto the high end to slide. Sneak to stop", "Встаньте наверху для спуска. Присядьте, чтобы остановиться");
        add("message.livingcities.ride_taken", "This seat is occupied", "Здесь уже сидят");
        add("message.livingcities.ride_blocked", "Clear the space above and around the ride", "Освободите место над сиденьем и вокруг него");
        add("message.livingcities.ride_keys", "Forward to speed up · Back to brake · Sneak to get off", "Вперёд — разгон · Назад — тормоз · Присесть — слезть");
        add("tooltip.livingcities.pearl_fountain", "Use either bowl to switch the jets and lights", "Нажмите на любую чашу, чтобы переключить струи и свет");
        add("tooltip.livingcities.house_model", "View houses. Use plain paper for a viewing sheet", "Дома в продаже. С бумагой — лист просмотра");
        add("tooltip.livingcities.apartment_model", "View apartments. Use plain paper for a viewing sheet", "Квартиры в продаже. С бумагой — лист просмотра");
        add("tooltip.livingcities.shop_model", "View commercial listings. Use plain paper for a viewing sheet", "Коммерческие помещения. С бумагой — лист просмотра");
        add("tooltip.livingcities.plan_easel", "Open the city property map", "Открыть карту недвижимости");
        add("tooltip.livingcities.key_display", "Manage your property", "Управление своей недвижимостью");
        add("message.livingcities.estate_sheet", "Viewing sheet · %s", "Лист просмотра · %s");
        add("message.livingcities.estate_area", "%s m² · %s", "%s м² · %s");
        add("message.livingcities.estate_cost", "Price %s · Rent %s/day", "Цена %s · Аренда %s/день");
        add("message.livingcities.estate_plain", "Use a sheet of plain paper", "Возьмите обычную бумагу");
        add("message.livingcities.estate_empty", "No vacant property of this type in town", "Свободных объектов этой категории в городе нет");
        add("message.livingcities.estate_outside", "Use a model in a registered city", "Для листа просмотра нужен макет в городе");
        add("tooltip.livingcities.vacancy_kiosk", "View local job openings", "Открыть список вакансий поблизости");
        add("tooltip.livingcities.civic_directory", "Select a symbol for City Hall, jobs, a bank or a hospital", "Нажмите на значок мэрии, работы, банка или больницы");
        add("tooltip.livingcities.office_stamp", "Use plain paper to print this address", "Приложите обычную бумагу для печати адреса");
        add("message.livingcities.civic_paper", "Use a sheet of plain paper", "Возьмите в руку лист обычной бумаги");
        add("message.livingcities.civic_address", "Address card", "Адресная карточка");
        add("message.livingcities.civic_outside", "No city registered here", "В этом месте нет зарегистрированного города");
        add("message.livingcities.civic_missing", "No such service in this city", "В этом городе такой службы нет");
        add("message.livingcities.civic_target", "%s · X %s  Z %s", "%s · X %s  Z %s");
        add("message.livingcities.civic_map", "Select a symbol on the screen", "Нажмите на один из четырёх значков на экране");
        add("tooltip.livingcities.hydraulic_press", "Compress nine metal nuggets or ingots", "Спрессовать девять кусочков металла или слитков");
        add("tooltip.livingcities.milling_machine", "Mill a metal block or an iron or gold ingot into nine parts", "Разделить блок металла или слиток железа или золота на девять частей");
        add("tooltip.livingcities.arc_welder", "Weld six iron ingots into sixteen iron bars", "Сварить 16 решёток из шести железных слитков");
        add("tooltip.livingcities.breaker_panel", "Mount above a conveyor to control power", "Над конвейером управляет питанием линии");
        add("tooltip.livingcities.valve_pipe", "Mount above a conveyor to control coolant flow", "Над конвейером управляет подачей охлаждения");
        add("tooltip.livingcities.factory_belt", "Receiving bin → belt → machine → belt → dispatch bin", "Приёмка → конвейер → станок → конвейер → отгрузка");
        add("message.livingcities.factory_enabled", "Line power on", "Питание линии включено");
        add("message.livingcities.factory_disabled", "Power off. Turn on the breaker", "Питание отключено. Включите рубильник на щите");
        add("message.livingcities.factory_open", "Coolant flowing", "Охлаждение включено");
        add("message.livingcities.factory_closed", "Coolant off. Open the valve", "Охлаждение отключено. Откройте вентиль");
        add("message.livingcities.factory_done", "%s × %s → %s × %s", "%s × %s → %s × %s");
        add("message.livingcities.factory_layout", "Check access and order. Receiving → belt → machine → belt → dispatch", "Проверьте доступ и порядок блоков. Приёмка → конвейер → станок → конвейер → отгрузка");
        add("message.livingcities.factory_full", "Make room in the dispatch bin for the entire batch", "Освободите место для всей партии в контейнере отгрузки");
        add("message.livingcities.factory_test", "Test cycle. Add a conveyor on each side for production", "Пробный пуск. Для производства поставьте по конвейеру с обеих сторон");
        add("message.livingcities.factory_hydraulic_press", "Load 9 iron or gold nuggets, or 9 iron, gold or copper ingots", "Загрузите 9 кусочков железа или золота либо 9 слитков железа, золота или меди");
        add("message.livingcities.factory_milling_machine", "Load an iron, gold or copper block, or an iron or gold ingot", "Загрузите блок железа, золота или меди либо слиток железа или золота");
        add("message.livingcities.factory_arc_welder", "Load 6 iron ingots for 16 iron bars", "Загрузите 6 железных слитков для 16 решёток");
        add("tooltip.livingcities.pallet_jack", "Right-click to lift or lower the load", "ПКМ — поднять или опустить груз");
        add("tooltip.livingcities.dock_beacon", "Test the light or set it on the dispatch bin", "ПКМ — проверить свет. Установите на контейнер отгрузки");
        add("tooltip.livingcities.roller_line", "Receiving on the left, dispatch on the right. Hold an item to filter", "Слева приёмка, справа отгрузка. Товар в руке задаёт фильтр");
        add("message.livingcities.depot_sent", "Dispatched %s × %s", "Отправлено %s × %s");
        add("message.livingcities.depot_layout", "Check access to the receiving bin on the left and dispatch bin on the right", "Проверьте доступ к контейнерам приёмки слева и отгрузки справа");
        add("message.livingcities.depot_full", "Make room in the dispatch bin for the whole stack", "Освободите место для всей стопки в контейнере отгрузки");
        add("message.livingcities.depot_empty", "The receiving bin is empty", "Контейнер приёмки пуст");
        add("message.livingcities.depot_missing", "No items of that type. Use an empty hand to send the first stack", "Такого товара нет. Пустая рука отправит первую стопку");
        add("tooltip.livingcities.hotel_card", "Use on a vacant hotel door to check in", "ПКМ по свободной двери отеля для заселения");
        add("tooltip.livingcities.hotel_address", "Room door · %s, %s, %s", "Дверь номера · %s, %s, %s");
        add("tooltip.livingcities.hotel_return", "Use at reception to check out", "ПКМ картой по стойке для выезда");
        add("tooltip.livingcities.hotel_desk", "Empty hand for a card · Keycard to check out", "Пустая рука — получить карту · Карта — выехать");
        add("tooltip.livingcities.hotel_bell", "Right-click to ring", "ПКМ — позвонить");
        add("tooltip.livingcities.hotel_safe", "Access your personal Ender Chest", "Открывает ваш личный эндер-сундук");
        add("tooltip.livingcities.hotel_door", "Reader faces the hall · Free exit from inside", "Считыватель со стороны коридора · Выход без карты");
        add("tooltip.livingcities.quiet_sign", "Mount above a hotel door to silence calls", "Установите над дверью со стороны коридора, чтобы отключать звонок");
        add("message.livingcities.hotel_card", "Take your card to a vacant room and use it on the door", "Возьмите карту в руку и нажмите ПКМ по свободной двери номера");
        add("message.livingcities.hotel_full", "Free an inventory slot for your card", "Освободите место в инвентаре для карты");
        add("message.livingcities.hotel_back", "Replacement card issued", "Карта номера восстановлена");
        add("message.livingcities.hotel_held", "You already have a keycard. Use it at the desk to check out", "Карта у вас. Для выезда нажмите ею на стойку");
        add("message.livingcities.hotel_in", "Checked in · Return your card at reception to check out", "Вы заселились · Для выезда верните карту на стойке");
        add("message.livingcities.hotel_out", "Checked out · Room released", "Вы выехали · Номер свободен");
        add("message.livingcities.hotel_vacant", "Vacant · Get a free keycard at reception", "Свободно · Получите бесплатную карту на стойке");
        add("message.livingcities.hotel_other", "This keycard does not match the room", "Карта не подходит к этому номеру");
        add("message.livingcities.hotel_busy", "Room occupied", "Номер занят");
        add("message.livingcities.hotel_use", "Hold your keycard or get a replacement at reception", "Возьмите карту в руку или восстановите её на стойке");
        add("message.livingcities.hotel_busy_elsewhere", "Check out of your current room first", "Сначала освободите свой номер на стойке");
        add("message.livingcities.hotel_quiet", "Do not disturb · Doorbell muted", "Не беспокоить · Звонок отключён");
        add("message.livingcities.hotel_ring", "Doorbell enabled", "Звонок номера включён");
        add("message.livingcities.hotel_guest", "Only the registered guest can set this sign", "Табличку может переключить только гость номера");
        add("message.livingcities.hotel_reset", "Inactive keycard · Ready for a new stay", "Старая карта сброшена · Можно выбрать новый номер");
        add("tooltip.livingcities.fuel_pump", "Right-click to test the meter. No fuel or payment", "ПКМ — проверить счётчик без выдачи топлива и оплаты");
        add("tooltip.livingcities.garage_wheel", "Use an adjacent compressor to inflate. Right-click to vent", "Накачайте соседним компрессором. ПКМ — спустить колесо");
        add("tooltip.livingcities.air_compressor", "Right-click to inflate a wheel beside this block", "ПКМ — накачать соседнее колесо на том же уровне");
        add("message.livingcities.pump_test", "Meter test · No charge", "Проверка счётчика · Без списания средств");
        add("message.livingcities.wheel_flat", "Flat tire · Use a compressor next to it", "Колесо спущено · Включите компрессор рядом");
        add("message.livingcities.wheel_full", "Tire inflated", "Колесо накачано");
        add("message.livingcities.wheel_needed", "Place a spare wheel beside the compressor", "Поставьте запасное колесо вплотную к компрессору");
        add("message.livingcities.wheel_ready", "All nearby tires are full", "Все соседние колёса уже накачаны");
        add("tooltip.livingcities.cash_counter", "Right-click to count your coins and notes without moving them", "ПКМ — посчитать свои монеты и купюры без списания");
        add("tooltip.livingcities.teller_window", "Right-click to ring the desk bell and light its indicator", "ПКМ — позвонить кассиру и включить индикатор на 2 секунды");
        add("message.livingcities.cash_total", "Cash on hand · %s", "Наличные при себе · %s");
        add("message.livingcities.teller_bell", "Desk bell rung", "Прозвенел звонок у кассы");
        add("tooltip.livingcities.fire_hose", "Right-click to spray up to 5 visible fires within 8 blocks. Requires a hydrant within 6 blocks", "ПКМ — тушить до 5 очагов в радиусе 8 блоков. Нужен гидрант не дальше 6 блоков");
        add("tooltip.livingcities.fire_hydrant", "Supplies hose reels within 6 blocks. Right-click to test", "Питает катушки в радиусе 6 блоков. ПКМ — проверка");
        add("tooltip.livingcities.engine_module", "Stationary fire engine section · Build two rows facing the same direction", "Секция стоящей машины · Соберите два яруса в одном направлении");
        add("message.livingcities.fire.locked", "Access restricted", "Нет доступа к оборудованию");
        add("message.livingcities.fire.signal", "Fire alarm activated", "Подана пожарная тревога");
        add("message.livingcities.fire.silenced", "Local alarm cancelled", "Местная тревога снята");
        add("message.livingcities.fire.reset", "Calls reset %s · Still active %s", "Снято тревог — %s · Осталось — %s");
        add("message.livingcities.fire.clear", "Calls %s · No nearby fire", "Тревог — %s · Открытого огня рядом нет");
        add("message.livingcities.fire.report", "Calls %s · Fires %s · Nearest XYZ %s %s %s", "Тревог — %s · Очагов — %s · Ближайший XYZ %s %s %s");
        add("message.livingcities.fire.hydrant", "Pressure OK · Hose reels in range %s", "Давление в норме · Катушек в зоне подачи — %s");
        add("message.livingcities.fire.recharge", "Equipment recharging", "Идёт перезарядка");
        add("message.livingcities.fire.air", "Water Breathing · 30 seconds", "Подводное дыхание · 30 секунд");
        add("message.livingcities.fire.dry", "No pressure · Place a hydrant within 6 blocks", "Нет давления · Нужен гидрант в радиусе 6 блоков");
        add("message.livingcities.fire.none", "No reachable fire", "Нет доступных очагов");
        add("message.livingcities.fire.safe", "You are no longer burning", "Вы больше не горите");
        add("message.livingcities.fire.out", "Fires extinguished %s", "Потушено очагов — %s");

        add("tooltip.livingcities.police_terminal", "Right-click for camera status. Sneak and right-click with an empty hand to shut down",
                "ПКМ — сводка с камер. Shift + ПКМ пустой рукой — выключить");
        add("tooltip.livingcities.police_camera", "Counts visible citizens for nearby police terminals",
                "Считает видимых жителей по запросу компьютера");
        add("tooltip.livingcities.patrol_radio", "Switch on to check your outstanding fine",
                "При включении сообщает о ваших штрафах");
        add("message.livingcities.police_terminal", "Connected cameras %s · Visible citizens %s",
                "Камер на связи — %s · Жителей в поле зрения — %s");
        add("message.livingcities.radio_clear", "Dispatch · No outstanding fines", "Дежурный · Неоплаченных штрафов нет");
        add("message.livingcities.radio_fine", "Dispatch · Outstanding fine %s", "Дежурный · Ваш штраф — %s");
        add("tooltip.livingcities.school_bell", "Ring manually or at school hours on weekdays",
                "ПКМ — позвонить. В будни звонит к началу и концу занятий");
        add("tooltip.livingcities.chalkboard", "Right-click to erase or restore the lesson",
                "ПКМ — стереть или вернуть записи");
        add(LCItems.BANDAGE.get().getDescriptionId(), "Bandage", "Бинт");
        add(LCItems.FIRST_AID_KIT.get().getDescriptionId(), "First Aid Kit", "Аптечка");
        add("tooltip.livingcities.aid", "Hold to restore %s hearts. Shared cooldown of %s s.",
                "Удерживайте ПКМ для лечения (+%s ❤). Общая перезарядка — %s с.");
        add("message.livingcities.treating", "Applying %s · %s%%", "%s · %s%%");
        add("message.livingcities.treated", "Health restored", "Лечение завершено");
        add("message.livingcities.healthy", "Health is full", "Здоровье уже полное");
        add(LCItems.CROISSANT.get().getDescriptionId(), "Croissant", "Круассан");
        add(LCItems.GLAZED_DONUT.get().getDescriptionId(), "Glazed Donut", "Пончик в глазури");
        add(LCItems.TAKEAWAY_COFFEE.get().getDescriptionId(), "Takeaway Coffee", "Кофе навынос");
        add(LCBlocks.SHOP_COUNTER.get().getDescriptionId(), "Shop Counter", "Прилавок");
        add(LCLang.SHOP_GENERAL_STORE, "General Store", "Универсальный магазин");
        add(LCLang.SHOP_HARDWARE_STORE, "Hardware Store", "Хозяйственный магазин");
        add(LCLang.SHOP_TOOLTIP_SHOP, "Shop: %s", "Магазин: %s");
        add(LCLang.SHOP_TOOLTIP_ASSORTMENT, "Products: %s", "Товаров: %s");
        add(LCLang.SHOP_TOOLTIP_NONE, "No shop assigned. Take a configured counter from the creative tab.",
                "Магазин не задан. Возьмите настроенный прилавок из творческой вкладки.");
        add(LCLang.SHOP_NOT_CONFIGURED, "This counter has no shop assigned.", "Этому прилавку не назначен магазин.");
        add(LCLang.SHOP_UNKNOWN, "Unknown shop: %s", "Неизвестный магазин: %s");
        add(LCLang.SHOP_COL_ITEM, "Product", "Товар");
        add(LCLang.SHOP_COL_STOCK, "Stock", "Склад");
        add(LCLang.SHOP_COL_BUY, "Buy", "Купить");
        add(LCLang.SHOP_COL_SELL, "Sell", "Продать");
        add(LCLang.SHOP_PAY_CASH, "Paying: cash", "Оплата: наличные");
        add(LCLang.SHOP_PAY_CARD, "Paying: card", "Оплата: карта");
        add(LCLang.SHOP_RESTOCK_IN, "Restock in %s", "Завоз через %s");
        add(LCLang.SHOP_RESTOCK_NOW, "Restocking…", "Идёт завоз…");
        add(LCLang.SHOP_HINT, "Shift-click to trade up to a full stack.", "Shift+клик — сделка на целую стопку.");
        add(LCLang.SHOP_WALLET, "Cash: %s · Card: %s", "Наличные: %s · Карта: %s");
        add(LCLang.SHOP_UNAVAILABLE_PRICE, "—", "—");
        add(LCLang.SHOP_BUY_TOOLTIP, "Buy %s × %s for %s", "Купить %s × %s за %s");
        add(LCLang.SHOP_SELL_TOOLTIP, "Sell %s × %s for %s", "Продать %s × %s за %s");
        add(LCLang.SHOP_DEFINITION_MISSING, "This shop is not available.", "Этот магазин недоступен.");
        add(LCLang.SHOP_OUT_OF_STOCK, "Not enough in stock (left: %s).", "Недостаточно на складе (осталось: %s).");
        add(LCLang.SHOP_NOT_SOLD, "This shop does not sell that.", "Этот магазин такое не продаёт.");
        add(LCLang.SHOP_NOT_BOUGHT, "This shop does not buy that.", "Этот магазин такое не покупает.");
        add(LCLang.SHOP_FULL, "The shop's storage is full.", "Склад магазина заполнен.");
        add(LCLang.SHOP_NO_ITEMS, "You don't have enough of that item.", "У вас недостаточно этого товара.");
        add(LCLang.SHOP_NEED_CARD, "You need your own Debit Card to pay by card.",
                "Для оплаты картой нужна ваша собственная банковская карта.");
        add(LCLang.SHOP_BOUGHT, "Bought %s × %s for %s.", "Куплено %s × %s за %s.");
        add(LCLang.SHOP_SOLD, "Sold %s × %s for %s.", "Продано %s × %s за %s.");
        add(LCLang.TIME_MINUTES, "%s min %s s", "%s мин %s с");
        add(LCLang.TIME_SECONDS, "%s s", "%s с");
        for (var effect : LCSounds.effects()) {
            add(effect.subtitle(), effect.en(), effect.ru());
        }
        add(LCLang.SUBTITLE_CASH_REGISTER, "Cash register rings", "Звенит касса");
        add(LCLang.SHOP_CLOSED, "Closed. %s works here from %s to %s on weekdays.",
                "Закрыто. %s работает здесь по будням с %s до %s.");
        add(LCLang.SHOP_TITLE_KEEPER, "%s · %s", "%s · %s");
    }

    private void citizens() {
        add(LCEntities.CITIZEN.get().getDescriptionId(), "Citizen", "Житель");
        add(LCEntities.SEAT.get().getDescriptionId(), "Seat", "Сиденье");
        add(LCItems.CITIZEN_SPAWN_EGG.get().getDescriptionId(), "Citizen Spawn Egg", "Яйцо призыва жителя");
        add(LCBlocks.PARK_BENCH.get().getDescriptionId(), "Park Bench", "Парковая скамейка");
        add(LCBlocks.CITY_BENCH.get().getDescriptionId(), "City Bench", "Городская скамейка");
        add(LCLang.PARK_BENCH_TOOLTIP, "Right-click with an empty hand to sit down. Citizens rest here too.",
                "ПКМ пустой рукой — сесть. Жители тоже здесь отдыхают.");

        add(LCLang.CITIZEN_LIMIT, "The citizen limit (%s) has been reached.", "Достигнут предел числа жителей (%s).");
        add(LCLang.CITIZEN_SAYS, "%s: “%s”", "%s: «%s»");
        add(LCLang.CITIZEN_ASLEEP, "%s is asleep.", "%s спит.");
        add(LCLang.CITIZEN_INFO_HEADER, "%s · %s", "%s · %s");
        add(LCLang.CITIZEN_INFO_PROFILE, "%s, %s years old (%s)", "%s, возраст %s (%s)");
        add(LCLang.CITIZEN_INFO_TRAITS, "Traits: %s", "Черты: %s");
        add(LCLang.CITIZEN_INFO_OCCUPATION, "Occupation: %s", "Занятость: %s");
        add(LCLang.CITIZEN_INFO_HOME, "Home: %s", "Дом: %s");
        add(LCLang.CITIZEN_INFO_WORK, "Work: %s", "Работа: %s");
        add(LCLang.CITIZEN_INFO_MOOD, "Mood: %s (%s/100)", "Настроение: %s (%s/100)");
        add(LCLang.CITIZEN_INFO_ACTIVITY, "Activity: %s", "Занятие: %s");
        add(LCLang.CITIZEN_INFO_LOADED, "Nearby at %s", "Находится рядом: %s");
        add(LCLang.CITIZEN_INFO_UNLOADED, "Not loaded; last seen at %s", "Не загружен; последний раз был: %s");

        add(Gender.MALE.translationKey(), "male", "мужчина");
        add(Gender.FEMALE.translationKey(), "female", "женщина");
        add(AgeGroup.CHILD.translationKey(), "child", "ребёнок");
        add(AgeGroup.ADULT.translationKey(), "adult", "взрослый");
        add(AgeGroup.ELDER.translationKey(), "elderly", "пожилой");

        add(Occupation.UNEMPLOYED.translationKey(), "Unemployed", "Безработный");
        add(Occupation.STUDENT.translationKey(), "Pupil", "Школьник");
        add(Occupation.RETIRED.translationKey(), "Retired", "Пенсионер");
        add(Occupation.SHOPKEEPER.translationKey(), "Shopkeeper", "Продавец");
        add(Occupation.WORKER.translationKey(), "Worker", "Работник");

        add(CitizenActivity.IDLE.translationKey(), "Idle", "Ничем не занят");
        add(CitizenActivity.SLEEPING.translationKey(), "Sleeping", "Спит");
        add(CitizenActivity.AT_HOME.translationKey(), "At home", "Дома");
        add(CitizenActivity.GOING_HOME.translationKey(), "Going home", "Идёт домой");
        add(CitizenActivity.COMMUTING.translationKey(), "Going to work", "Идёт на работу");
        add(CitizenActivity.WORKING.translationKey(), "Working", "Работает");
        add(CitizenActivity.LUNCH.translationKey(), "Lunch break", "Обедает");
        add(CitizenActivity.SHOPPING.translationKey(), "Shopping", "За покупками");
        add(CitizenActivity.BANKING.translationKey(), "At the ATM", "У банкомата");
        add(CitizenActivity.WALKING.translationKey(), "Taking a walk", "Гуляет");
        add(CitizenActivity.RESTING.translationKey(), "Resting", "Отдыхает");

        add(MoodLevel.AWFUL.translationKey(), "awful", "ужасное");
        add(MoodLevel.BAD.translationKey(), "bad", "плохое");
        add(MoodLevel.OKAY.translationKey(), "okay", "нормальное");
        add(MoodLevel.GOOD.translationKey(), "good", "хорошее");
        add(MoodLevel.GREAT.translationKey(), "great", "отличное");
    }

    private void citizenTraits() {
        add(PersonalityTrait.FRIENDLY.translationKey(), "friendly", "дружелюбный");
        add(PersonalityTrait.SHY.translationKey(), "shy", "застенчивый");
        add(PersonalityTrait.CHEERFUL.translationKey(), "cheerful", "жизнерадостный");
        add(PersonalityTrait.GRUMPY.translationKey(), "grumpy", "ворчливый");
        add(PersonalityTrait.HARDWORKING.translationKey(), "hard-working", "трудолюбивый");
        add(PersonalityTrait.LAZY.translationKey(), "lazy", "ленивый");
        add(PersonalityTrait.EARLY_BIRD.translationKey(), "early bird", "жаворонок");
        add(PersonalityTrait.NIGHT_OWL.translationKey(), "night owl", "сова");
        add(PersonalityTrait.THRIFTY.translationKey(), "thrifty", "бережливый");
        add(PersonalityTrait.SPENDTHRIFT.translationKey(), "spendthrift", "транжира");
        add(PersonalityTrait.SPORTY.translationKey(), "sporty", "спортивный");
        add(PersonalityTrait.CURIOUS.translationKey(), "curious", "любопытный");
    }

    private void marker() {
        add(LCItems.CITIZEN_MARKER.get().getDescriptionId(), "Citizen Marker", "Маркер жителя");
        add(LCLang.MARKER_MODE, "Mode: %s", "Режим: %s");
        add(MarkerMode.HOME.translationKey(), "home", "дом");
        add(MarkerMode.WORK.translationKey(), "work", "работа");
        add(LCLang.MARKER_TOOLTIP_CITIZEN, "Selected: %s", "Выбран: %s");
        add(LCLang.MARKER_TOOLTIP_NO_CITIZEN, "No citizen selected", "Житель не выбран");
        add(LCLang.MARKER_TOOLTIP_SELECT, "Right-click a citizen: select", "ПКМ по жителю — выбрать");
        add(LCLang.MARKER_TOOLTIP_ASSIGN, "Right-click a block: set home (bed) or workplace (Shop Counter = shopkeeper)",
                "ПКМ по блоку — назначить дом (кровать) или работу (прилавок = продавец)");
        add(LCLang.MARKER_TOOLTIP_CLEAR, "Sneak + right-click a citizen: clear home or workplace",
                "Shift + ПКМ по жителю — убрать дом или работу");
        add(LCLang.MARKER_TOOLTIP_MODE, "Sneak + right-click the air: switch mode",
                "Shift + ПКМ в воздух — сменить режим");
        add(LCLang.MARKER_NO_PERMISSION, "The Citizen Marker works only in creative mode or with cheats.",
                "Маркер жителя работает только в творческом режиме или с читами.");
        add(LCLang.MARKER_PICK_FIRST, "Right-click a citizen first.", "Сначала нажмите ПКМ по жителю.");
        add(LCLang.MARKER_CITIZEN_GONE, "The selected citizen no longer exists.", "Выбранного жителя больше нет.");
        add(LCLang.MARKER_SELECTED, "Selected %s (mode: %s)", "Выбран житель %s (режим: %s)");
        add(LCLang.MARKER_HOME_SET, "%s now lives at %s.", "%s теперь живёт здесь: %s.");
        add(LCLang.MARKER_HOME_SET_BED, "%s now lives here and sleeps in this bed (%s).",
                "%s теперь живёт здесь и спит в этой кровати (%s).");
        add(LCLang.MARKER_HOME_CLEARED, "%s no longer has a home.", "У жителя %s больше нет дома.");
        add(LCLang.MARKER_WORK_SET, "%s now works as: %s (%s).", "%s теперь работает: %s (%s).");
        add(LCLang.MARKER_WORK_CLEARED, "%s no longer has a job.", "У жителя %s больше нет работы.");
        add(LCLang.MARKER_CHILD_NO_WORK, "%s is a child and cannot work.", "%s — ребёнок и не может работать.");
    }

    private void dialogue() {
        line(DialogueTopic.HELLO, 0, "Hello there!", "Здравствуйте!");
        line(DialogueTopic.HELLO, 1, "Nice day, isn't it?", "Хороший сегодня день, правда?");
        line(DialogueTopic.HELLO, 2, "Oh, hi! Didn't see you there.", "Ой, привет! Я вас не заметил.");
        line(DialogueTopic.HELLO, 3, "Have we met before?", "Мы с вами раньше не встречались?");
        line(DialogueTopic.WORKING, 0, "Sorry, I'm a bit busy right now.", "Извините, я сейчас немного занят.");
        line(DialogueTopic.WORKING, 1, "Work, work, work…", "Работа, работа, работа…");
        line(DialogueTopic.WORKING, 2, "Only a few more hours until the end of my shift.", "До конца смены осталось всего пару часов.");
        line(DialogueTopic.SHOPKEEPER, 0, "Welcome! Take a look around.", "Добро пожаловать! Смотрите, выбирайте.");
        line(DialogueTopic.SHOPKEEPER, 1, "Fresh stock arrives every day.", "Новый товар привозят каждый день.");
        line(DialogueTopic.SHOPKEEPER, 2, "Cash or card — both are fine.", "Наличные или карта — как вам удобнее.");
        line(DialogueTopic.COMMUTING, 0, "Can't stop, I'm late for work!", "Не могу остановиться, опаздываю на работу!");
        line(DialogueTopic.COMMUTING, 1, "Another day, another dollar.", "Новый день — новый доллар.");
        line(DialogueTopic.LUNCH, 0, "Finally, lunch time!", "Наконец-то обед!");
        line(DialogueTopic.LUNCH, 1, "I could eat a horse.", "Я голоден как волк.");
        line(DialogueTopic.LUNCH, 2, "Do you know a good place to eat around here?", "Не знаете, где тут можно вкусно поесть?");
        line(DialogueTopic.SHOPPING, 0, "I need to pick up a few things.", "Мне нужно кое-что купить.");
        line(DialogueTopic.SHOPPING, 1, "Prices keep going up, don't they?", "Цены всё растут, правда?");
        line(DialogueTopic.SHOPPING, 2, "I hope they still have what I need.", "Надеюсь, нужное ещё не раскупили.");
        line(DialogueTopic.BANKING, 0, "Just need to check my balance.", "Хочу только проверить баланс.");
        line(DialogueTopic.BANKING, 1, "Payday can't come soon enough.", "Скорее бы зарплата.");
        line(DialogueTopic.WALKING, 0, "I love a walk around town.", "Люблю прогуляться по городу.");
        line(DialogueTopic.WALKING, 1, "Fresh air does wonders.", "Свежий воздух творит чудеса.");
        line(DialogueTopic.WALKING, 2, "Have you seen the new buildings?", "Видели новые дома?");
        line(DialogueTopic.RESTING, 0, "Just resting my feet for a moment.", "Присел дать ногам отдых.");
        line(DialogueTopic.RESTING, 1, "Sit with me, if you like.", "Присаживайтесь рядом, если хотите.");
        line(DialogueTopic.RESTING, 2, "Lovely view from here.", "Отсюда красивый вид.");
        line(DialogueTopic.GOING_HOME, 0, "Heading home, it's been a long day.", "Иду домой, день был долгий.");
        line(DialogueTopic.GOING_HOME, 1, "See you tomorrow!", "Увидимся завтра!");
        line(DialogueTopic.AT_HOME, 0, "Home sweet home.", "Дома и стены помогают.");
        line(DialogueTopic.AT_HOME, 1, "Nothing beats a quiet evening at home.", "Нет ничего лучше тихого вечера дома.");
        line(DialogueTopic.NIGHT, 0, "It's getting late…", "Уже поздно…");
        line(DialogueTopic.NIGHT, 1, "Shouldn't you be asleep too?", "Вам тоже пора бы спать, разве нет?");
        line(DialogueTopic.CHILD, 0, "Wanna play tag?", "Давай в догонялки?");
        line(DialogueTopic.CHILD, 1, "I'm not allowed to talk to strangers!", "Мне нельзя разговаривать с незнакомцами!");
        line(DialogueTopic.CHILD, 2, "When I grow up I'll have my own shop!", "Когда вырасту, у меня будет свой магазин!");
        line(DialogueTopic.CHILD, 3, "Do you have any candy?", "А у вас есть конфеты?");
        line(DialogueTopic.ELDER, 0, "In my day, this was all fields.", "В моё время здесь были одни поля.");
        line(DialogueTopic.ELDER, 1, "Young people are always in such a hurry.", "Молодёжь вечно куда-то спешит.");
        line(DialogueTopic.ELDER, 2, "My knees tell me it's going to rain.", "Колени ноют — к дождю.");
        line(DialogueTopic.MOOD_BAD, 0, "Not today, please.", "Только не сегодня, пожалуйста.");
        line(DialogueTopic.MOOD_BAD, 1, "Everything is going wrong lately.", "В последнее время всё идёт наперекосяк.");
        line(DialogueTopic.MOOD_BAD, 2, "Leave me alone.", "Оставьте меня в покое.");
        line(DialogueTopic.MOOD_GREAT, 0, "What a wonderful day!", "Какой чудесный день!");
        line(DialogueTopic.MOOD_GREAT, 1, "I feel like I could do anything today!", "Сегодня мне всё по плечу!");
        line(DialogueTopic.MOOD_GREAT, 2, "Life in this city is great!", "Жить в этом городе — здорово!");
        line(DialogueTopic.SHY, 0, "Oh… um… hello.", "Ой… э-э… здравствуйте.");
        line(DialogueTopic.SHY, 1, "S-sorry, I have to go.", "И-извините, мне пора.");
        line(DialogueTopic.GRUMPY, 0, "What do you want?", "Чего вам?");
        line(DialogueTopic.GRUMPY, 1, "Hmph. Too much noise in this town.", "Хм. Слишком шумно в этом городе.");
        line(DialogueTopic.CHEERFUL, 0, "Smile! It's free!", "Улыбнитесь! Это бесплатно!");
        line(DialogueTopic.CHEERFUL, 1, "Every day is a good day!", "Каждый день — хороший день!");
        line(DialogueTopic.CURIOUS, 0, "Are you new here? Tell me everything!", "Вы здесь новенький? Расскажите всё!");
        line(DialogueTopic.CURIOUS, 1, "I wonder what's behind those hills.", "Интересно, что там за холмами?");
        line(DialogueTopic.WEEKEND, 0, "Finally, the weekend!", "Наконец-то выходные!");
        line(DialogueTopic.WEEKEND, 1, "No work today, just relaxing.", "Сегодня никакой работы, только отдых.");
    }

    private void line(DialogueTopic topic, int index, String en, String ru) {
        if (index < 0 || index >= topic.lines()) {
            throw new IllegalStateException("Dialogue line out of range: " + topic + " #" + index);
        }
        add(topic.key(index), en, ru);
    }

    private void commands() {
        add(LCLang.CMD_INVALID_AMOUNT, "Invalid amount. Examples: 100, 12.50, 0,99",
                "Неверная сумма. Примеры: 100, 12.50, 0,99");
        add(LCLang.CMD_BALANCE, "%s — checking: %s, savings: %s, loan debt: %s",
                "%s — текущий счёт: %s, вклад: %s, долг по кредиту: %s");
        add(LCLang.CMD_GIVE, "Gave %s to %s.", "Выдано %s игроку %s.");
        add(LCLang.CMD_TAKE, "Took %s from %s.", "Списано %s у игрока %s.");
        add(LCLang.CMD_SET, "Balance of %s set to %s.", "Баланс игрока %s установлен: %s.");
        add(LCLang.CMD_CITIZEN_SPAWNED, "Spawned citizens: %s", "Создано жителей: %s");
        add(LCLang.CMD_CITIZEN_BAD_AGE, "Unknown age group: %s (child, adult, elder)",
                "Неизвестная возрастная группа: %s (child, adult, elder)");
        add(LCLang.CMD_CITIZEN_NOT_FOUND, "No citizen with id %s.", "Нет жителя с id %s.");
        add(LCLang.CMD_CITIZEN_AMBIGUOUS, "Several citizens match %s; type more characters.",
                "Под %s подходят несколько жителей; введите больше символов.");
        add(LCLang.CMD_CITIZEN_NONE_NEARBY, "No citizen within 8 blocks. Look at one or give its id.",
                "В радиусе 8 блоков нет жителей. Посмотрите на жителя или укажите id.");
        add(LCLang.CMD_CITIZEN_LIST_EMPTY, "There are no citizens yet.", "Жителей пока нет.");
        add(LCLang.CMD_CITIZEN_LIST_HEADER, "Citizens: %s of %s (page %s/%s)", "Жители: %s из %s (страница %s/%s)");
        add(LCLang.CMD_CITIZEN_LIST_ENTRY, "%s %s — %s, %s", "%s %s — %s, %s");
        add(LCLang.CMD_CITIZEN_LIST_HOVER, "Click to show details", "Нажмите, чтобы показать подробности");
        add(LCLang.CMD_CITIZEN_REMOVED, "Removed %s (%s).", "Житель %s (%s) удалён.");
        add(LCLang.CMD_CITIZEN_REMOVED_ALL, "Removed citizens: %s", "Удалено жителей: %s");
    }

    private void config() {
        phoneConfig();
        // City
        section("city", "City Generation", "Генерация городов",
                "Procedural city generation.", "Процедурная генерация городов.");
        value("city.enabled", "Generate Cities", "Генерировать города",
                "Generate cities in newly created chunks.", "Создавать города в новых чанках.");
        value("city.regionSizeChunks", "Region Size (chunks)", "Размер региона (чанки)",
                "Side length of a world region that can contain at most one city. Enlarged automatically so that a "
                        + "city of the configured size fits. Fixed for a world when it is first loaded.",
                "Длина стороны области мира, в которой может быть не больше одного города. Автоматически увеличивается, "
                        + "чтобы город заданного размера поместился. Фиксируется для мира при первой загрузке.");
        value("city.generationChance", "City Chance", "Шанс города",
                "Chance that a region contains a city.", "Вероятность того, что в регионе появится город.");
        value("city.sizeBlocks", "City Size (blocks)", "Размер города (блоки)",
                "Side length of new cities in blocks (rounded down to whole city blocks). Larger cities take longer to generate.",
                "Длина стороны новых городов в блоках (округляется вниз до целых кварталов). Большие города дольше генерируются.");
        value("city.minDistanceFromSpawn", "Distance from Spawn", "Расстояние от точки появления",
                "Minimum distance in blocks between the world origin (0, 0), where the world spawn is, and a city centre.",
                "Минимальное расстояние в блоках от начала координат (0, 0), где находится точка появления, до центра города.");
        value("city.maxBuildingFloors", "Maximum Floors", "Максимум этажей",
                "Maximum floors of skyscrapers. Apartment buildings have 5 to 20 floors, never more than this.",
                "Наибольшее число этажей небоскрёбов. В жилых домах от 5 до 20 этажей, но не больше этого значения.");
        value("city.maxTerrainVariation", "Maximum Terrain Variation", "Наибольший перепад высот",
                "Cities are only built where the ground height varies by at most this many blocks.",
                "Города строятся только там, где высота земли меняется не больше чем на столько блоков.");
        value("city.maxResidentsPerCity", "Residents per City", "Жителей в городе",
                "Maximum planned residents of one city. Homes beyond this stay empty (for sale later).",
                "Наибольшее число запланированных жителей одного города. Остальные жилища пустуют (позже их можно будет купить).");
        value("city.residentReplacementDays", "Resident Replacement (days)", "Заселение освободившихся жилищ (дни)",
                "Game days until someone new moves into the home of a city resident who died or was removed (0 = never).",
                "Через сколько игровых дней в жилище погибшего или удалённого горожанина въедет новый жилец (0 — никогда).");
        value("city.preventMonsterSpawns", "No Monsters in Cities", "Без монстров в городах",
                "Monsters do not spawn naturally inside cities.", "Монстры не появляются сами по себе внутри городов.");
        value("city.entryTitle", "City Entry Title", "Заголовок при входе в город",
                "Show the city name on screen when a player enters a city.",
                "Показывать название города на экране, когда игрок входит в город.");

        // Citizens
        section("citizens", "Citizens", "Жители",
                "Citizens: limits, performance, daily routines and shops.",
                "Жители: ограничения, производительность, распорядок дня и магазины.");
        value("citizens.maxLoadedPerCity", "Loaded Citizens per City", "Жителей на город одновременно",
                "Maximum city residents present as entities at the same time in one city.",
                "Сколько горожан одного города может одновременно находиться в мире.");
        value("citizens.spawnRadius", "Spawn Radius", "Радиус появления",
                "City residents appear when their home or workplace is within this distance (blocks) of a player.",
                "Горожане появляются, когда их дом или работа находится на этом расстоянии (в блоках) от игрока.");
        value("citizens.despawnDistance", "Despawn Distance", "Дистанция исчезновения",
                "City residents farther than this from every player disappear until a player comes back.",
                "Горожане дальше этого расстояния от всех игроков исчезают, пока игрок не вернётся.");
        value("citizens.pedestrians", "Passers-by", "Прохожие",
                "Passers-by walking the sidewalks around each player in a city during the day (0 = none). They are temporary, come and go out of sight and are not saved.",
                "Сколько прохожих гуляет по тротуарам вокруг каждого игрока в городе днём (0 — нет). Они временные, появляются и уходят вне поля зрения и не сохраняются.");
        value("citizens.pedestrianRadius", "Passer-by Radius", "Радиус прохожих",
                "Passers-by are kept within this distance (blocks) of the player.",
                "Прохожие держатся в пределах этого расстояния (в блоках) от игрока.");
        value("citizens.pedestrianNightFactor", "Passers-by at Night", "Прохожие ночью",
                "Share of the passers-by still out at night (23:00–05:00); rain also halves the crowd.",
                "Доля прохожих, которые гуляют и ночью (23:00–05:00); в дождь людей тоже вдвое меньше.");
        value("citizens.pedestrianGroupChance", "Passers-by in Pairs", "Прохожие парами",
                "Chance that a new passer-by comes with a companion (a parent with a child, two friends).",
                "Шанс, что новый прохожий идёт не один (родитель с ребёнком, двое друзей).");
        value("citizens.youngWomenLooks", "Drawn Looks for Young Women", "Рисованная внешность девушек",
                "Young women wear complete drawn looks (shaded hair, faces and outfits) instead of the layered look.",
                "Молодые девушки получают цельную нарисованную внешность (причёски с тенями, лица, наряды) вместо собранной из слоёв.");
        value("citizens.youngWomenMaxAge", "Young Women: Max Age", "Девушки: наибольший возраст",
                "Women from 18 up to this age get the drawn looks.",
                "Рисованную внешность получают женщины от 18 лет до этого возраста.");
        value("citizens.youngWomenLookChance", "Young Women: Drawn Look Share", "Девушки: доля рисованной внешности",
                "Share of the young women who get a drawn look (the others keep the layered look).",
                "Доля девушек с рисованной внешностью (у остальных — внешность из слоёв).");
        value("citizens.simulationIntervalTicks", "Simulation Interval (ticks)", "Интервал симуляции (тики)",
                "How often citizens in unloaded chunks are simulated (mood, planned activity).",
                "Как часто симулируются жители в незагруженных чанках (настроение, запланированное занятие).");
        value("citizens.streetChatChance", "Street conversations", "Уличные беседы",
                "Base chance per second to look for someone to chat with. Set to zero to disable.",
                "Базовая вероятность поиска собеседника раз в секунду. Ноль отключает случайные беседы.");
        value("citizens.streetChatCooldown", "Break between conversations", "Перерыв между беседами",
                "Minimum time in seconds between conversations for each citizen.",
                "Минимальное время в секундах между беседами одного жителя.");
        value("hud.streetBubbles", "Speech bubbles", "Реплики над жителями",
                "Show what nearby citizens say to each other.", "Показывать, о чём говорят жители рядом с вами.");
        value("citizens.dailyRoutines", "Daily Routines", "Распорядок дня",
                "Citizens follow daily schedules (sleep, work, lunch, errands). When off they just stroll around.",
                "Жители живут по расписанию (сон, работа, обед, дела). Если выключено — просто гуляют.");
        value("citizens.maxCitizens", "Citizen Limit", "Предел числа жителей",
                "Citizens outside generated cities (loaded or not). Spawn eggs and commands stop at this limit; city residents do not count.",
                "Жители вне сгенерированных городов (загруженные и нет). Яйца призыва и команды не создают жителей сверх предела; горожане не учитываются.");
        value("citizens.aiUpdateIntervalTicks", "AI Update Interval (ticks)", "Интервал обновления ИИ (тики)",
                "How often a citizen re-plans its routine. Higher values are cheaper.",
                "Как часто житель пересматривает свои планы. Чем больше, тем меньше нагрузка.");
        value("citizens.reducedAiDistance", "Reduced AI Distance", "Дистанция упрощённого ИИ",
                "Citizens farther than this from every player (blocks) plan three times less often.",
                "Жители дальше этого расстояния (в блоках) от всех игроков планируют в три раза реже.");
        value("citizens.childChance", "Child Chance", "Шанс ребёнка",
                "Chance that a new random citizen is a child.", "Вероятность того, что новый случайный житель — ребёнок.");
        value("citizens.elderChance", "Elderly Chance", "Шанс пожилого",
                "Chance that a new random citizen is elderly.", "Вероятность того, что новый случайный житель — пожилой.");
        value("citizens.protectFromEnvironment", "Protect from Environment", "Защита от окружения",
                "Citizens take no damage from mobs, falls, fire and other non-player sources.",
                "Жители не получают урона от мобов, падений, огня и других источников, кроме игроков.");
        value("citizens.catchUpOnLoad", "Catch Up on Load", "Догонять расписание при загрузке",
                "When a chunk loads after a long time, its citizens move to where their routine says (out of sight).",
                "Когда чанк загружается спустя долгое время, жители перемещаются туда, где должны быть по расписанию (вне поля зрения).");
        value("citizens.walkRadius", "Walk Radius", "Радиус прогулок",
                "How far (blocks) citizens stroll from their home.", "Как далеко (в блоках) жители гуляют от дома.");
        value("citizens.placeSearchRadius", "Place Search Radius", "Радиус поиска мест",
                "How far (blocks) citizens look for shops, ATMs and benches.",
                "Как далеко (в блоках) жители ищут магазины, банкоматы и скамейки.");
        value("citizens.seatSearchRadius", "Seat Search Radius", "Радиус поиска сидений",
                "How far (blocks) citizens look for stairs to sit on.",
                "Как далеко (в блоках) жители ищут ступеньки, чтобы присесть.");
        value("citizens.offPathPenalty", "Off-path Penalty", "Штраф вне дорожек",
                "Extra path cost for walking on grass, dirt, sand and similar ground. Higher = citizens keep to paths and sidewalks.",
                "Дополнительная цена пути по траве, земле, песку и т. п. Чем больше, тем охотнее жители держатся дорожек и тротуаров.");
        value("citizens.wakeUpHour", "Wake-up Hour", "Час подъёма",
                "Usual wake-up time (hours, 6.5 = 06:30).", "Обычное время подъёма (часы, 6.5 = 06:30).");
        value("citizens.workStartHour", "Work Start Hour", "Начало работы",
                "Start of the working day (hours).", "Начало рабочего дня (часы).");
        value("citizens.lunchHour", "Lunch Hour", "Час обеда",
                "Start of the one-hour lunch break (hours).", "Начало часового обеденного перерыва (часы).");
        value("citizens.workEndHour", "Work End Hour", "Конец работы",
                "End of the working day (hours).", "Конец рабочего дня (часы).");
        value("citizens.bedtimeHour", "Bedtime Hour", "Час отхода ко сну",
                "Usual bedtime (hours).", "Обычное время отхода ко сну (часы).");
        value("citizens.weekends", "Weekends", "Выходные",
                "Days 6 and 7 of every in-game week are days off.", "6-й и 7-й дни каждой игровой недели — выходные.");
        value("citizens.servicesOpenOnWeekends", "Services Open on Weekends", "Сфера услуг работает в выходные",
                "With weekends on, shops, cafés, banks, agencies, hospitals and police still work on days 6 and 7; only offices, schools, factories, warehouses and the town hall close.",
                "Если выходные включены, магазины, кафе, банки, агентства, больницы и полиция всё равно работают в 6-й и 7-й дни; закрываются только офисы, школы, заводы, склады и мэрия.");
        value("citizens.lunchAtPost", "Lunch at the Counter", "Обед на рабочем месте",
                "Shopkeepers, cashiers, clerks, agents and receptionists eat at their counter instead of leaving it for the lunch break, so shops are never left without a seller during working hours.",
                "Продавцы, кассиры, служащие, агенты и администраторы обедают прямо на рабочем месте, а не уходят на перерыв, поэтому в рабочие часы магазины не остаются без продавца.");
        value("citizens.shopkeeperRequired", "Shopkeeper Required", "Нужен продавец",
                "A Shop Counter with an assigned shopkeeper is open only while the shopkeeper is at work. Counters without one are self-service.",
                "Прилавок с назначенным продавцом открыт, только пока продавец на работе. Прилавки без продавца работают как самообслуживание.");
        value("citizens.shopPurchaseChance", "Citizen Purchase Chance", "Шанс покупки жителем",
                "Chance that a shopping citizen buys one lot (taken from the shop's stock).",
                "Вероятность того, что житель в магазине купит один лот (он списывается со склада магазина).");

        // Economy
        section("economy", "Economy", "Экономика",
                "Money, bank accounts and ATMs. Amounts are in cents (100 = 1.00).",
                "Деньги, банковские счета и банкоматы. Суммы указываются в центах (100 = 1,00).");
        value("economy.startingBalance", "Starting Balance (cents)", "Стартовый баланс (центы)",
                "Checking balance of a newly opened account.", "Баланс текущего счёта при открытии.");
        value("economy.maxCatchUpDays", "Catch-up Limit (days)", "Предел перерасчёта (дни)",
                "Maximum in-game days of interest (and later rent and wages) settled when a player returns after being away.",
                "Сколько игровых дней процентов (а позже аренды и зарплат) максимум пересчитывается, когда игрок возвращается в игру.");
        value("economy.transactionHistorySize", "Transaction History Size", "Размер истории операций",
                "Transactions kept per bank account.", "Сколько операций хранится для каждого счёта.");
        value("economy.savingsDailyInterestPercent", "Savings Interest (% per day)", "Процент по вкладу (% в день)",
                "Interest added to the savings balance every in-game day.",
                "Проценты, начисляемые на сберегательный счёт каждый игровой день.");
        value("economy.loanDailyInterestPercent", "Loan Interest (% per day)", "Процент по кредиту (% в день)",
                "Interest added to the loan debt every in-game day.",
                "Проценты, добавляемые к долгу по кредиту каждый игровой день.");
        value("economy.maxLoanAmount", "Loan Limit (cents)", "Лимит кредита (центы)",
                "Maximum total loan debt a player can take on. 0 disables loans.",
                "Наибольший общий долг по кредиту. 0 — кредиты отключены.");
        value("economy.maxCashWithdrawal", "ATM Withdrawal Limit (cents)", "Лимит снятия в банкомате (центы)",
                "Largest amount of cash that can be withdrawn from an ATM at once.",
                "Наибольшая сумма наличных, которую можно снять в банкомате за один раз.");

        // Jobs
        section("jobs", "Jobs", "Работа",
                "Jobs, shifts, wages and work tasks.", "Работа, смены, зарплаты и рабочие задания.");
        value("jobs.payMultiplier", "Wage Multiplier", "Множитель зарплаты",
                "Multiplier applied to every wage and task payment.",
                "Множитель, применяемый ко всем зарплатам и оплате заданий.");
        value("jobs.quitCooldownTicks", "Cooldown After Quitting (ticks)", "Пауза после увольнения (тики)",
                "Time a player must wait after quitting before taking a new job.",
                "Сколько игрок должен ждать после увольнения, прежде чем устроиться на новую работу.");
        value("jobs.maxActiveJobs", "Jobs at Once", "Работ одновременно",
                "Number of jobs a player can hold at the same time. Their shifts must not overlap.",
                "Сколько работ игрок может совмещать одновременно. Их смены не должны пересекаться.");
        value("jobs.clockInEarlyHours", "Early Clock-in (hours)", "Ранний приход (часы)",
                "How many in-game hours before the shift start a player may clock in.",
                "За сколько игровых часов до начала смены можно отметиться на работе.");
        value("jobs.lateGraceHours", "Lateness Grace (hours)", "Допустимое опоздание (часы)",
                "In-game hours after the shift start before an online player who has not clocked in is marked absent.",
                "Сколько игровых часов после начала смены можно опоздать, прежде чем игрока в сети отметят отсутствующим.");
        value("jobs.strikesToFire", "Strikes Before Dismissal", "Прогулов до увольнения",
                "Missed shifts after which a player is fired. Time spent offline never counts.",
                "Число пропущенных смен, после которого игрока увольняют. Время вне игры никогда не учитывается.");
        value("jobs.strikeForgivenessShifts", "Shifts to Clear a Strike", "Смен для снятия прогула",
                "Completed shifts in a row that remove one strike. 0 means strikes never expire.",
                "Сколько смен подряд нужно отработать, чтобы сняли один прогул. 0 — прогулы не снимаются.");
        value("jobs.rehireCooldownDays", "Rehire Cooldown (days)", "Пауза до повторного найма (дни)",
                "In-game days before a fired player may be hired for the same job again.",
                "Через сколько игровых дней уволенного игрока снова возьмут на ту же работу.");
        value("jobs.minShiftFraction", "Minimum Shift Share", "Минимальная доля смены",
                "Part of the shift a player must work for it to count as a completed shift.",
                "Какую часть смены нужно отработать, чтобы она засчитывалась как полная.");
        value("jobs.workAreaMargin", "Work Area Margin (blocks)", "Запас рабочей зоны (блоки)",
                "Blocks around a workplace building that still count as being at work.",
                "Сколько блоков вокруг рабочего здания ещё считаются рабочим местом.");
        value("jobs.openWorkplaceRadius", "Open Workplace Radius", "Радиус рабочего места вне города",
                "Radius of a workplace outside generated cities, around the job board or the employer.",
                "Радиус рабочего места вне сгенерированных городов вокруг доски вакансий или работодателя.");
        value("jobs.deskTaskIntervalTicks", "Pause Between Desk Tasks (ticks)", "Пауза между заданиями (тики)",
                "Ticks between new desk tasks such as customers, patients or lessons.",
                "Сколько тиков проходит между новыми заданиями: покупателями, пациентами, уроками.");
        value("jobs.teamBonusPercent", "Team Bonus (%)", "Командная премия (%)",
                "Bonus paid to every participant when a team task such as a route or a building site is finished.",
                "Премия каждому участнику, когда командное задание (маршрут, стройка) завершено.");
        value("jobs.interviewQuestions", "Interview Questions", "Вопросов на собеседовании",
                "Questions asked in a job interview with a business owner.",
                "Сколько вопросов задаёт владелец бизнеса на собеседовании.");
        value("jobs.interviewCooldownDays", "Interview Cooldown (days)", "Пауза после собеседования (дни)",
                "In-game days before a failed interview with the same employer can be retried.",
                "Через сколько игровых дней можно снова пройти проваленное собеседование у того же работодателя.");
        value("jobs.fieldRadius", "Field Radius (blocks)", "Радиус полей (блоки)",
                "Search radius for crops around a farm workplace.",
                "Радиус поиска грядок вокруг фермерского рабочего места.");
        value("jobs.xpPerShift", "Experience per Shift", "Опыт за смену",
                "Job experience for every completed shift.", "Опыт работы за каждую отработанную смену.");
        value("jobs.customerIntervalTicks", "Time Between Customers (ticks)", "Время между клиентами (тики)",
                "Average ticks between customers (shoppers, diners, bank clients, students, patients) walking up to a player at a desk job.",
                "Сколько в среднем тиков проходит между клиентами (покупатели, посетители кафе, клиенты банка, ученики, пациенты), которые подходят к игроку на работе за прилавком или столом.");
        value("jobs.customerQueue", "Customer Queue", "Очередь клиентов",
                "Customers who can wait in line at the same time, including the one being served.",
                "Сколько клиентов может одновременно стоять в очереди, включая того, кого обслуживают.");
        value("jobs.customerPatienceTicks", "Customer Patience (ticks)", "Терпение клиента (тики)",
                "How long (ticks) a customer waits at the counter to be served before leaving unhappy.",
                "Сколько тиков клиент ждёт обслуживания у прилавка, прежде чем уйти недовольным.");
        value("jobs.customerTipChance", "Tip Chance", "Шанс чаевых",
                "Chance that a customer served correctly leaves a tip.",
                "Шанс, что правильно обслуженный клиент оставит чаевые.");
        value("jobs.visitorIntervalTicks", "Time Between Visitors (ticks)", "Время между обращениями (тики)",
                "Average ticks between citizens approaching a player at a field job: reports to police officers, requests to janitors, material deliveries to builders, buyers at farms.",
                "Сколько в среднем тиков проходит между жителями, которые подходят к игроку на выездной работе: обращения к полицейским, просьбы к уборщикам, доставка материалов строителям, покупатели на ферме.");

        // Property
        section("property", "Property", "Недвижимость",
                "Buying, renting and protecting property.", "Покупка, аренда и защита недвижимости.");
        value("property.priceMultiplier", "Price Multiplier", "Множитель цен",
                "Multiplier applied to every property price.", "Множитель, применяемый ко всем ценам на недвижимость.");
        value("property.housePricePerBlock", "House Price per m² (cents)", "Цена дома за м² (центы)",
                "Price of a private house per block (m²) of its lot, in cents.",
                "Цена частного дома за блок (м²) участка, в центах.");
        value("property.apartmentPricePerBlock", "Apartment Price per m² (cents)", "Цена квартиры за м² (центы)",
                "Price of an apartment per block (m²) of floor space, in cents.",
                "Цена квартиры за блок (м²) площади, в центах.");
        value("property.businessPricePerBlock", "Business Price per m² (cents)", "Цена бизнеса за м² (центы)",
                "Price of a business (shop, cafe, gas station, office) per block (m²), in cents.",
                "Цена бизнеса (магазин, кафе, заправка, офис) за блок (м²), в центах.");
        value("property.extraFloorPercent", "Extra Storey Price (%)", "Надбавка за этаж (%)",
                "Price added for every storey above the first, in percent.",
                "Надбавка к цене за каждый этаж выше первого, в процентах.");
        value("property.downtownMultiplier", "Downtown Multiplier", "Множитель: центр",
                "Price multiplier in the downtown district.", "Множитель цены в центральном районе.");
        value("property.commercialMultiplier", "Commercial Multiplier", "Множитель: торговый район",
                "Price multiplier in the commercial district.", "Множитель цены в торговом районе.");
        value("property.residentialMultiplier", "Residential Multiplier", "Множитель: жилой район",
                "Price multiplier in the residential district.", "Множитель цены в жилом районе.");
        value("property.industrialMultiplier", "Industrial Multiplier", "Множитель: промзона",
                "Price multiplier in the industrial district.", "Множитель цены в промышленном районе.");
        value("property.publicMultiplier", "Public Services Multiplier", "Множитель: госучреждения",
                "Price multiplier in the public services district.", "Множитель цены в районе госучреждений.");
        value("property.dailyRentPercent", "Daily Rent (%)", "Аренда в день (%)",
                "Rent per in-game day as a percent of the purchase price.",
                "Арендная плата за игровой день в процентах от цены покупки.");
        value("property.evictionDays", "Days Until Eviction", "Дней до выселения",
                "In-game days of unpaid rent after which the tenant is evicted (belongings are returned).",
                "Через сколько игровых дней неоплаченной аренды жильца выселяют (вещи возвращаются).");
        value("property.sellBackPercent", "Sell-back Price (%)", "Цена обратного выкупа (%)",
                "Percent of the purchase price returned when selling property back to the city.",
                "Сколько процентов цены покупки город вернёт при продаже ему недвижимости.");
        value("property.keyCopyPrice", "Key Copy Price (cents)", "Цена копии ключа (центы)",
                "Price of one key copy, in cents.", "Цена одной копии ключа, в центах.");
        value("property.lockChangePrice", "Lock Change Price (cents)", "Цена замены замков (центы)",
                "Price of changing the locks (all old keys stop working), in cents.",
                "Цена замены замков (все старые ключи перестают работать), в центах.");
        value("property.maxRoommates", "Max Roommates", "Макс. соседей",
                "Roommates who can live in one property besides its owner or tenant.",
                "Сколько соседей может жить в одной недвижимости кроме владельца или арендатора.");
        value("property.protectCityBuildings", "Protect City Buildings", "Защищать городские здания",
                "Players cannot build or break blocks in city buildings nobody owns or rents (creative mode ignores this).",
                "Игроки не могут строить и ломать блоки в городских зданиях, которые никто не купил и не снял (в творческом режиме защита не действует).");

        // Social (Stage 4)
        section("furniture", "Furniture", "Мебель",
                "Furniture store, deliveries and the home edit mode.", "Мебельный магазин, доставка и режим редактирования дома.");
        value("furniture.priceMultiplier", "Price Multiplier", "Множитель цен",
                "Multiplier applied to every furniture store price.", "Множитель, применяемый ко всем ценам мебельного магазина.");
        value("furniture.deliveryDelayTicks", "Delivery Time (ticks)", "Время доставки (тики)",
                "How long a store delivery takes to reach the home, in ticks (20 ticks = 1 second, 0 = instantly).",
                "Сколько идёт доставка из магазина до дома, в тиках (20 тиков = 1 секунда, 0 = сразу).");
        value("furniture.materialCostPerBlock", "Renovation Price per Block (cents)", "Цена ремонта за блок (центы)",
                "Price of renovating one block of wall, floor or ceiling in edit mode, in cents.",
                "Цена смены материала одного блока стены, пола или потолка в режиме редактирования, в центах.");
        value("furniture.maxSurfaceBlocks", "Max Blocks per Renovation", "Максимум блоков за один ремонт",
                "Most blocks one renovation click may change (the connected surface is cut off there).",
                "Сколько блоков максимум меняет один клик ремонта (связанная поверхность обрезается).");
        value("furniture.variantChangePercent", "Variant Change Price (%)", "Цена смены варианта (%)",
                "Price of changing a placed piece to another colour or wood, in percent of its store price.",
                "Цена смены цвета или породы дерева у поставленного предмета, в процентах от его цены в магазине.");
        value("furniture.editReach", "Edit Reach (blocks)", "Дальность редактирования (блоки)",
                "How far players reach in the home edit mode, in blocks.", "Как далеко дотягивается игрок в режиме редактирования, в блоках.");
        value("furniture.snackPrice", "Snack Price (cents)", "Цена перекуса (центы)",
                "Price of one snack from a vending machine, in cents.", "Цена одного перекуса из торгового автомата, в центах.");
        value("furniture.gumballPrice", "Gumball Price (cents)", "Цена жвачки (центы)",
                "Price of one gumball, in cents.", "Цена одной жвачки, в центах.");
        value("furniture.arcadePrice", "Arcade Game Price (cents)", "Цена игры на автомате (центы)",
                "Price of one arcade game, in cents.", "Цена одной игры на игровом автомате, в центах.");
        value("furniture.arcadePrizeChance", "Arcade Prize Chance", "Шанс приза в автомате",
                "Chance that an arcade game ends with a high score and an experience prize.",
                "Шанс, что игра на автомате закончится рекордом и призом в виде опыта.");
        value("furniture.arcadePrizeXp", "Arcade Prize (experience)", "Приз автомата (опыт)",
                "Experience points won with an arcade high score.", "Сколько очков опыта даёт рекорд на игровом автомате.");
        value("furniture.cookCooldownTicks", "Cooking Wait (ticks)", "Пауза готовки (тики)",
                "Wait after cooking one food item on a stove, oven, microwave, grill or fire pit, in ticks.",
                "Пауза после приготовления одной порции на плите, в духовке, микроволновке, гриле или костровой чаше, в тиках.");
        value("furniture.coffeeSeconds", "Coffee Effect (seconds)", "Действие кофе (секунды)",
                "How long the Speed and Haste of a coffee last, in seconds.", "Сколько длятся скорость и спешка от кофе, в секундах.");
        value("furniture.teaSeconds", "Tea Effect (seconds)", "Действие чая (секунды)",
                "How long the Regeneration of a cup of tea lasts, in seconds.", "Сколько длится регенерация от чашки чая, в секундах.");
        value("furniture.workoutSeconds", "Workout Effect (seconds)", "Действие тренировки (секунды)",
                "How long the Speed or Strength of a workout lasts, in seconds.", "Сколько длятся скорость или сила после тренировки, в секундах.");
        value("furniture.workoutExhaustion", "Workout Exhaustion", "Истощение от тренировки",
                "Food exhaustion of one workout (4 = one hunger point).", "Истощение сытости за одну тренировку (4 = одна единица голода).");
        value("furniture.warmthRadius", "Fireplace Warmth Radius (blocks)", "Радиус тепла камина (блоки)",
                "Reach of a lit fireplace or fire pit, in blocks.", "На сколько блоков греет горящий камин или костровая чаша.");
        value("furniture.warmthHealing", "Fireplace Healing", "Лечение у камина",
                "A lit fireplace or fire pit slowly heals players nearby.", "Горящий камин или костровая чаша понемногу лечат игроков рядом.");
        section("business", "Businesses", "Бизнес",
                "Businesses bought or rented by players: staff, stock, prices, daily income, taxes and events.",
                "Бизнесы, купленные или арендованные игроками: персонал, товар, цены, дневной доход, налоги и события.");
        value("business.maxCatchUpDays", "Max Catch-up Days", "Максимум дней наверстать",
                "Most missed business days worked off at once (after a long time skip).",
                "Сколько пропущенных рабочих дней максимум обрабатывается разом (после большого пропуска времени).");
        value("business.incomeMultiplier", "Customer Multiplier", "Множитель покупателей",
                "Multiplier applied to the number of customers of every business.",
                "Множитель числа покупателей всех бизнесов.");
        value("business.shopCustomers", "Shop Customers per Day", "Покупателей магазина в день",
                "Customers a shop gets on an ordinary day (before district and events).",
                "Сколько покупателей приходит в магазин в обычный день (до учёта района и событий).");
        value("business.cafeCustomers", "Cafe Customers per Day", "Посетителей кафе в день",
                "Customers a cafe gets on an ordinary day.",
                "Сколько посетителей приходит в кафе в обычный день.");
        value("business.gasStationCustomers", "Gas Station Customers per Day", "Клиентов заправки в день",
                "Customers a gas station gets on an ordinary day.",
                "Сколько клиентов приезжает на заправку в обычный день.");
        value("business.officeClients", "Office Clients per Day", "Клиентов офиса в день",
                "Clients an office gets on an ordinary day.",
                "Сколько клиентов приходит в офис в обычный день.");
        value("business.officeFee", "Office Fee (cents)", "Плата в офисе (центы)",
                "What one office client pays at the standard price, in cents.",
                "Сколько платит один клиент офиса по стандартной цене, в центах.");
        value("business.customerSpend", "Customer Budget (cents)", "Бюджет покупателя (центы)",
                "How much a customer of a shop, cafe or gas station wants to spend, in cents (cheap goods are bought several at a time).",
                "Сколько хочет потратить покупатель магазина, кафе или заправки, в центах (дешёвый товар берут по несколько штук).");
        value("business.wholesalePercent", "Wholesale Price (%)", "Оптовая цена (%)",
                "Price of restocking goods, in percent of the standard shop price.",
                "Цена закупки товара в процентах от стандартной цены магазина.");
        value("business.resalePercent", "Resale to Wholesalers (%)", "Перепродажа оптовикам (%)",
                "Goods bought from players are resold to wholesalers every day for this percent of what the business paid.",
                "Товар, скупленный у игроков, каждый день перепродаётся оптовикам за этот процент от уплаченного.");
        value("business.taxPercent", "Profit Tax (%)", "Налог на прибыль (%)",
                "Tax on a day's profit, in percent.",
                "Налог на дневную прибыль, в процентах.");
        value("business.licenseFee", "Licence Fee per Day (cents)", "Лицензия в день (центы)",
                "Business licence fee per day, in cents.",
                "Плата за лицензию бизнеса в день, в центах.");
        value("business.staffWageBase", "Staff Base Wage (cents)", "Базовая зарплата персонала (центы)",
                "Daily wage of a hired citizen with skill 0, in cents.",
                "Дневная зарплата нанятого жителя с навыком 0, в центах.");
        value("business.staffWagePerSkill", "Wage per Skill Point (cents)", "Надбавка за навык (центы)",
                "Extra daily wage per skill point (1-5), in cents.",
                "Надбавка к дневной зарплате за каждое очко навыка (1-5), в центах.");
        value("business.maxStaff", "Max Hired Citizens", "Максимум нанятых жителей",
                "Most citizens one business can hire.",
                "Сколько жителей максимум может нанять один бизнес.");
        value("business.candidatesPerDay", "Applicants per Day", "Соискателей в день",
                "Job applicants a business sees each day.",
                "Сколько соискателей приходит в бизнес каждый день.");
        value("business.minPricePercent", "Min Price (%)", "Минимальная цена (%)",
                "Lowest price a business may set, in percent of the standard price.",
                "Самая низкая цена, которую может поставить бизнес, в процентах от стандартной.");
        value("business.maxPricePercent", "Max Price (%)", "Максимальная цена (%)",
                "Highest price a business may set, in percent of the standard price.",
                "Самая высокая цена, которую может поставить бизнес, в процентах от стандартной.");
        value("business.defaultPayoutPercent", "Default Payout (%)", "Выплата по умолчанию (%)",
                "Share of a day's profit paid out to the owners by default (the rest stays in the business account).",
                "Доля дневной прибыли, которая по умолчанию выплачивается владельцам (остальное остаётся на счёте бизнеса).");
        value("business.workMinutes", "Work Time per Day (minutes)", "Рабочее время в день (минуты)",
                "Real minutes a player must spend inside the business in one game day to count as working there.",
                "Сколько реальных минут игрок должен провести в бизнесе за игровой день, чтобы это считалось работой.");
        value("business.eventChancePercent", "Event Chance (%)", "Шанс события (%)",
                "Chance of a random event on a business day, in percent.",
                "Шанс случайного события в рабочий день, в процентах.");
        value("business.inspectionFine", "Inspection Fine (cents)", "Штраф проверки (центы)",
                "Fine of a failed inspection, in cents.",
                "Штраф за проваленную проверку, в центах.");
        value("business.robberyMaxPercent", "Max Robbery Loss (%)", "Максимум потерь при ограблении (%)",
                "Most of a day's takings robbers can take, in percent.",
                "Какую часть дневной выручки максимум могут унести грабители, в процентах.");
        value("business.bankruptcyDays", "Days in Debt before Staff Quits", "Дней в минусе до ухода персонала",
                "Days in a row with a negative business account after which the hired citizens quit.",
                "Сколько дней подряд счёт бизнеса может быть в минусе, прежде чем нанятые жители уволятся.");
        value("business.maxPartners", "Max Partners", "Максимум партнёров",
                "Most co-owners plus employees (players) one business may have.",
                "Сколько совладельцев и сотрудников (игроков) максимум может быть у одного бизнеса.");
        value("business.walkInCustomers", "Walk-in Customers", "Покупатели заходят в магазины",
                "Passers-by walk into shops near players (one at a time) and buy from the seller at the counter. Every shop, bought or not.",
                "Прохожие заходят в магазины рядом с игроком (по одному) и покупают у продавца за прилавком. Во все магазины, купленные и нет.");
        value("business.walkInIntervalTicks", "Time Between Walk-in Customers (ticks)", "Время между покупателями (тики)",
                "Average time between two walk-in customers of one shop, in ticks.",
                "Среднее время между двумя покупателями одного магазина, в тиках.");
        section("social", "Social", "Общение",
                "Dialogues, relationships, gifts, flirting, invitations and reputation.",
                "Диалоги, отношения, подарки, флирт, приглашения и репутация.");
        value("social.acquaintanceThreshold", "Acquaintance Threshold", "Порог знакомства",
                "Friendship points (-100..100) from which a citizen counts as an acquaintance.",
                "Очки дружбы (-100..100), начиная с которых житель считается знакомым.");
        value("social.friendThreshold", "Friend Threshold", "Порог дружбы",
                "Friendship points needed to become friends.", "Сколько очков дружбы нужно, чтобы стать друзьями.");
        value("social.closeFriendThreshold", "Close Friend Threshold", "Порог близкой дружбы",
                "Friendship points needed to become close friends.", "Сколько очков дружбы нужно, чтобы стать близкими друзьями.");
        value("social.talkFriendship", "Friendship per Conversation", "Дружба за разговор",
                "Friendship gained per conversation.", "Сколько очков дружбы даёт один разговор.");
        value("social.dailyTalkLimit", "Daily Conversation Limit", "Дневной лимит разговоров",
                "Conversations per citizen and in-game day that still give friendship.",
                "Сколько разговоров с одним жителем за игровой день ещё дают дружбу.");
        value("social.giftsPerDay", "Gifts per Day", "Подарков в день",
                "Gifts a citizen accepts from one player per in-game day.",
                "Сколько подарков житель принимает от одного игрока за игровой день.");
        value("social.giftLovedFriendship", "Loved Gift Friendship", "Дружба за любимый подарок",
                "Friendship for a loved gift.", "Очки дружбы за любимый подарок.");
        value("social.giftLikedFriendship", "Liked Gift Friendship", "Дружба за приятный подарок",
                "Friendship for a liked gift.", "Очки дружбы за приятный подарок.");
        value("social.giftNeutralFriendship", "Ordinary Gift Friendship", "Дружба за обычный подарок",
                "Friendship for an ordinary gift.", "Очки дружбы за обычный подарок.");
        value("social.giftDislikedFriendship", "Disliked Gift Friendship", "Дружба за неприятный подарок",
                "Friendship change for a disliked gift (usually negative).",
                "Изменение дружбы за неприятный подарок (обычно отрицательное).");
        value("social.flirtsPerDay", "Flirts per Day", "Флирта в день",
                "Flirt attempts per citizen and in-game day.", "Сколько попыток флирта с одним жителем за игровой день.");
        value("social.flirtRomance", "Romance per Flirt", "Романтика за флирт",
                "Romance points gained by a successful flirt.", "Очки романтики за удачный флирт.");
        value("social.flirtBaseChance", "Base Flirt Chance", "Базовый шанс флирта",
                "Base chance that a flirt is welcome; friendship, romance, mood and personality adjust it.",
                "Базовая вероятность, что флирт понравится; дружба, романтика, настроение и характер её меняют.");
        value("social.partnerRomanceThreshold", "Partner Romance Threshold", "Порог романтики для пары",
                "Romance points a close friend needs before they can be asked to be your partner.",
                "Сколько очков романтики нужно близкому другу, чтобы ему можно было предложить встречаться.");
        value("social.inviteDurationTicks", "Walk Duration (ticks)", "Длительность прогулки (тики)",
                "How long (ticks) an invited citizen walks with you.",
                "Сколько тиков приглашённый житель гуляет с вами.");
        value("social.inviteFriendshipPerMinute", "Walk Friendship per Minute", "Дружба за минуту прогулки",
                "Friendship gained per real minute of a walk together (at most 6 per walk).",
                "Очки дружбы за каждую реальную минуту совместной прогулки (не больше 6 за прогулку).");
        value("social.directionsRadius", "Directions Radius (blocks)", "Радиус подсказок дороги (блоки)",
                "How far (blocks) citizens know the way to places.",
                "На каком расстоянии (в блоках) жители знают дорогу к местам.");
        value("social.waypointTicks", "Waypoint Duration (ticks)", "Длительность метки пути (тики)",
                "How long (ticks) asked directions stay on the HUD.",
                "Сколько тиков подсказанная дорога остаётся на экране.");
        value("social.dialogueDistance", "Conversation Distance (blocks)", "Дистанция разговора (блоки)",
                "A conversation ends when the player walks farther away than this (blocks).",
                "Разговор заканчивается, если игрок отходит дальше этого расстояния (в блоках).");
        value("social.dialogueTimeoutTicks", "Conversation Timeout (ticks)", "Тайм-аут разговора (тики)",
                "A conversation without any action ends after this many ticks.",
                "Разговор без действий заканчивается через столько тиков.");
        value("social.fearfulReputation", "Fear Reputation", "Репутация страха",
                "Reputation below which children and shy citizens are afraid of the player.",
                "Репутация, ниже которой дети и застенчивые жители боятся игрока.");

        // Quests (Stage 4)
        section("quests", "Quests", "Задания",
                "Quests, co-op sharing and rewards.", "Задания, совместное выполнение и награды.");
        value("quests.maxActiveQuests", "Active Quests Limit", "Лимит активных заданий",
                "Active quests a player can have at once (shared ones included).",
                "Сколько заданий игрок может выполнять одновременно (включая общие).");
        value("quests.offerChance", "Quest Offer Chance", "Шанс предложить задание",
                "Chance that a citizen who has a suitable task offers it when you offer help.",
                "Вероятность того, что житель с подходящим поручением предложит его, когда вы предлагаете помощь.");
        value("quests.rewardMultiplier", "Reward Multiplier", "Множитель награды",
                "Multiplier for quest money rewards.", "Множитель денежных наград за задания.");
        value("quests.shareRadius", "Share Radius (blocks)", "Радиус совместного задания (блоки)",
                "How close (blocks) a friend must be to receive a shared quest.",
                "Насколько близко (в блоках) должен быть друг, чтобы получить общее задание.");
        value("quests.inviteExpiryTicks", "Invitation Lifetime (ticks)", "Срок приглашения (тики)",
                "How long (ticks) a quest invitation stays open.", "Сколько тиков действует приглашение в задание.");
        value("quests.deliveryRadius", "Delivery Radius (blocks)", "Радиус доставки (блоки)",
                "Maximum distance (blocks) between the giver and the recipient of a delivery.",
                "Наибольшее расстояние (в блоках) между заказчиком и получателем доставки.");
        value("quests.petMinDistance", "Lost Pet Min Distance", "Мин. расстояние питомца",
                "Minimum distance (blocks) a lost pet wanders from its owner.",
                "Минимальное расстояние (в блоках), на которое потерявшийся питомец уходит от хозяина.");
        value("quests.petMaxDistance", "Lost Pet Max Distance", "Макс. расстояние питомца",
                "Maximum distance (blocks) a lost pet wanders from its owner.",
                "Максимальное расстояние (в блоках), на которое потерявшийся питомец уходит от хозяина.");
        value("quests.escortArriveRadius", "Escort Arrival Radius", "Радиус прибытия сопровождения",
                "How close (blocks) an escorted citizen must get to the destination.",
                "Насколько близко (в блоках) сопровождаемый житель должен подойти к цели.");
        value("quests.failFriendship", "Failure Friendship", "Дружба при провале",
                "Friendship change with the giver when a quest fails or is abandoned.",
                "Изменение дружбы с заказчиком, если задание провалено или брошено.");

        // Crime (Stage 4)
        section("crime", "Crime", "Преступления",
                "Crimes, witnesses, police and fines. Fines are in cents.",
                "Преступления, свидетели, полиция и штрафы. Штрафы указываются в центах.");
        value("crime.enabled", "Crime Enabled", "Преступления включены",
                "Citizens notice crimes, react to them and call the police.",
                "Жители замечают преступления, реагируют на них и вызывают полицию.");
        value("crime.ignoreCreative", "Ignore Creative Players", "Игнорировать творческий режим",
                "Players in creative or spectator mode commit no crimes.",
                "Игроки в творческом режиме и режиме наблюдателя не совершают преступлений.");
        value("crime.witnessRadius", "Witness Radius (blocks)", "Радиус свидетелей (блоки)",
                "How far (blocks) citizens notice a crime they can see.",
                "На каком расстоянии (в блоках) жители замечают преступление, которое видят.");
        value("crime.assaultFine", "Assault Fine (cents)", "Штраф за нападение (центы)",
                "Fine for hitting a citizen, in cents.", "Штраф за удар жителя, в центах.");
        value("crime.murderFine", "Murder Fine (cents)", "Штраф за убийство (центы)",
                "Fine for killing a citizen, in cents.", "Штраф за убийство жителя, в центах.");
        value("crime.theftFine", "Theft Fine (cents)", "Штраф за кражу (центы)",
                "Fine for stealing from a shop counter, in cents.", "Штраф за кражу с прилавка магазина, в центах.");
        value("crime.vandalismFine", "Vandalism Fine (cents)", "Штраф за вандализм (центы)",
                "Fine for breaking city blocks, in cents.", "Штраф за разрушение городских блоков, в центах.");
        value("crime.maxFine", "Maximum Fine (cents)", "Максимальный штраф (центы)",
                "Unpaid fines never grow beyond this amount, in cents.",
                "Неоплаченные штрафы никогда не превышают эту сумму, в центах.");
        value("crime.assaultReputation", "Assault Reputation Loss", "Потеря репутации за нападение",
                "Reputation lost for hitting a citizen.", "Сколько репутации теряется за удар жителя.");
        value("crime.murderReputation", "Murder Reputation Loss", "Потеря репутации за убийство",
                "Reputation lost for killing a citizen.", "Сколько репутации теряется за убийство жителя.");
        value("crime.theftReputation", "Theft Reputation Loss", "Потеря репутации за кражу",
                "Reputation lost for a theft.", "Сколько репутации теряется за кражу.");
        value("crime.vandalismReputation", "Vandalism Reputation Loss", "Потеря репутации за вандализм",
                "Reputation lost for vandalism.", "Сколько репутации теряется за вандализм.");
        value("crime.victimFriendship", "Victim Friendship Change", "Изменение дружбы жертвы",
                "Friendship change of the victim towards the player.", "Изменение дружбы пострадавшего к игроку.");
        value("crime.witnessFriendship", "Witness Friendship Change", "Изменение дружбы свидетеля",
                "Friendship change of each witness towards the player.", "Изменение дружбы каждого свидетеля к игроку.");
        value("crime.angerTicks", "Anger Duration (ticks)", "Длительность злости (тики)",
                "How long (ticks) an angry citizen refuses to chat normally.",
                "Сколько тиков рассерженный житель отказывается нормально разговаривать.");
        value("crime.fearTicks", "Fear Duration (ticks)", "Длительность страха (тики)",
                "How long (ticks) a frightened citizen avoids the player.",
                "Сколько тиков напуганный житель избегает игрока.");
        value("crime.policeSearchRadius", "Police Call Radius (blocks)", "Радиус вызова полиции (блоки)",
                "How far (blocks) from a crime police citizens are called from.",
                "С какого расстояния (в блоках) от места преступления вызываются полицейские.");
        value("crime.maxOnCallOfficers", "On-call Officers", "Дежурные полицейские",
                "Temporary officers that may appear when no police citizen is near (0 = never).",
                "Сколько временных полицейских может появиться, если рядом нет полиции (0 — никогда).");
        value("crime.chaseTimeoutTicks", "Chase Timeout (ticks)", "Тайм-аут погони (тики)",
                "An officer gives up a chase after this many ticks.", "Полицейский прекращает погоню через столько тиков.");
        value("crime.escapeDistance", "Escape Distance (blocks)", "Дистанция побега (блоки)",
                "An officer loses a player who gets this far away (blocks).",
                "Полицейский теряет игрока, если тот уйдёт на это расстояние (в блоках).");
        value("crime.policeSightRadius", "Police Sight Radius (blocks)", "Радиус зрения полиции (блоки)",
                "Patrolling officers recognize a player with an unpaid fine within this distance (blocks).",
                "Патрульные узнают игрока с неоплаченным штрафом на этом расстоянии (в блоках).");
        value("crime.policeSpeed", "Police Chase Speed", "Скорость погони полиции",
                "Running speed multiplier of officers during a chase.", "Множитель скорости бега полицейских во время погони.");

        section("family", "Family", "Семья",
                "Player families: proposals with a ring, weddings, spouses moving in, children growing up and going to school, family needs and chores.",
                "Семьи игроков: предложение с кольцом, свадьба, переезд супруга(и), взросление детей и школа, потребности семьи и домашние дела.");
        value("family.proposeFriendship", "Friendship to Propose", "Дружба для предложения",
                "Friendship points a partner needs before the player can propose with an engagement ring.",
                "Сколько очков дружбы нужно партнёру, чтобы игрок мог сделать предложение с помолвочным кольцом.");
        value("family.proposeRomance", "Romance to Propose", "Романтика для предложения",
                "Romance points a partner needs before the player can propose.",
                "Сколько очков романтики нужно партнёру, чтобы игрок мог сделать предложение.");
        value("family.weddingCost", "Wedding Cost (cents)", "Стоимость свадьбы (центы)",
                "What holding a wedding costs (officiant, flowers, fireworks), in cents. Paid from the checking account.",
                "Сколько стоит свадьба (ведущий, цветы, фейерверк), в центах. Списывается с текущего счёта.");
        value("family.weddingGuests", "Citizen Wedding Guests", "Гостей-жителей на свадьбе",
                "How many citizens come to a wedding as guests (besides invited players).",
                "Сколько жителей приходят на свадьбу гостями (кроме приглашённых игроков).");
        value("family.weddingGatherSeconds", "Wedding Gathering (seconds)", "Сбор гостей (секунды)",
                "Seconds the guests have to gather before the ceremony starts. Invited players can join during this time.",
                "Сколько секунд гости собираются до начала церемонии. Приглашённые игроки могут присоединиться в это время.");
        value("family.weddingVowSeconds", "Time to Say \"I Do\" (seconds)", "Время ответить «Да» (секунды)",
                "How long the player has to answer the officiant (right-click the fiancé or the officiant) before the wedding is called off and refunded.",
                "Сколько секунд у игрока есть, чтобы ответить ведущему (ПКМ по жениху/невесте или ведущему), прежде чем свадьба отменится с возвратом денег.");
        value("family.spouseKeepsJob", "Spouse Keeps Their Job", "Супруг(а) сохраняет работу",
                "A spouse who had a job keeps working there after moving in; otherwise they stay at home and keep house.",
                "Если у супруга(и) была работа, он(а) продолжает работать и после переезда; иначе остаётся дома и ведёт хозяйство.");
        value("family.maxChildren", "Max Children", "Максимум детей",
                "Most children (born and adopted) one family can have.",
                "Сколько детей (родных и приёмных) может быть в одной семье.");
        value("family.adoptionFee", "Adoption Fee (cents)", "Плата за усыновление (центы)",
                "Fee of the adoption agency, in cents.",
                "Плата агентству по усыновлению, в центах.");
        value("family.adoptionCandidates", "Adoption Candidates", "Кандидатов на усыновление",
                "How many children wait for a family each day.",
                "Сколько детей каждый день ждут семью.");
        value("family.adoptionMinAge", "Adoption Min Age", "Мин. возраст при усыновлении",
                "Youngest age of a child offered for adoption.",
                "Наименьший возраст ребёнка, которого можно усыновить.");
        value("family.adoptionMaxAge", "Adoption Max Age", "Макс. возраст при усыновлении",
                "Oldest age of a child offered for adoption.",
                "Наибольший возраст ребёнка, которого можно усыновить.");
        value("family.babyDays", "Days Until the Baby Arrives", "Дней до появления малыша",
                "In-game days between deciding to have a baby and its arrival.",
                "Сколько игровых дней проходит от решения завести малыша до его появления.");
        value("family.babyMinMood", "Spouse Mood for a Baby", "Настроение супруга(и) для малыша",
                "Lowest spouse mood at which they agree to have a baby.",
                "Наименьшее настроение супруга(и), при котором он(а) согласится завести малыша.");
        value("family.daysPerYear", "Days per Year of Growth", "Дней на год взросления",
                "In-game days a family child needs to grow one year older.",
                "Сколько игровых дней нужно ребёнку семьи, чтобы стать на год старше.");
        value("family.schoolAge", "School Age", "Школьный возраст",
                "Age from which family children go to the city school on weekdays.",
                "С какого возраста дети семьи ходят в городскую школу по будням.");
        value("family.schoolStartHour", "School Starts (hour)", "Начало уроков (час)",
                "Hour of the day the school day starts.",
                "Час, когда начинаются уроки.");
        value("family.schoolEndHour", "School Ends (hour)", "Конец уроков (час)",
                "Hour of the day the school day ends.",
                "Час, когда заканчиваются уроки.");
        value("family.foodAdult", "Food per Adult per Day", "Еды на взрослого в день",
                "Pantry food points an adult family member eats per day (an item adds its hunger points).",
                "Сколько очков еды из кладовой взрослый член семьи съедает за день (предмет добавляет свои очки сытости).");
        value("family.foodChild", "Food per Child per Day", "Еды на ребёнка в день",
                "Pantry food points a child eats per day (babies eat half).",
                "Сколько очков еды из кладовой съедает ребёнок за день (малыши — половину).");
        value("family.maxPantry", "Pantry Size", "Объём кладовой",
                "Most food points the family pantry holds.",
                "Сколько очков еды максимум помещается в кладовую семьи.");
        value("family.groceryPrice", "Groceries Price per Point (cents)", "Цена продуктов за очко (центы)",
                "What the spouse pays for one food point when shopping for groceries, in cents.",
                "Сколько супруг(а) платит за одно очко еды, покупая продукты, в центах.");
        value("family.groceryDays", "Groceries Bought for (days)", "Продукты закупаются на (дни)",
                "How many days of food the spouse buys at once.",
                "На сколько дней вперёд супруг(а) покупает еду за раз.");
        value("family.mealCost", "Meal Cost (food points)", "Цена обеда (очки еды)",
                "Pantry food points a home-cooked meal for the player uses.",
                "Сколько очков еды из кладовой уходит на домашний обед для игрока.");
        value("family.funDecay", "Fun Loss per Day", "Потеря веселья в день",
                "How much the Fun need drops every day.",
                "Насколько потребность «Веселье» падает каждый день.");
        value("family.attentionDecay", "Attention Loss per Day", "Потеря внимания в день",
                "How much the Attention need drops every day.",
                "Насколько потребность «Внимание» падает каждый день.");
        value("family.hungerLoss", "Hunger Loss Without Food", "Потеря сытости без еды",
                "How much the Food need drops on a day without enough food in the pantry.",
                "Насколько падает потребность «Еда» в день, когда в кладовой не хватает еды.");
        value("family.talkAttention", "Attention from Talking", "Внимание от разговора",
                "Attention gained from the first family chat of the day.",
                "Сколько внимания даёт первый семейный разговор за день.");
        value("family.playFun", "Fun from Playing", "Веселье от игры",
                "Fun a child gains when the player plays with them (once a day).",
                "Сколько веселья получает ребёнок, когда игрок с ним играет (раз в день).");
        value("family.homeworkAttention", "Attention from Homework", "Внимание от уроков",
                "Attention a schoolchild gains when the player helps with homework (once a day).",
                "Сколько внимания получает школьник, когда игрок помогает с уроками (раз в день).");
        value("family.maxCatchUpDays", "Max Catch-up Days", "Максимум дней наверстать",
                "Most missed family days worked off at once after the player was offline.",
                "Сколько пропущенных дней семьи максимум обрабатывается разом после отсутствия игрока.");
        value("family.visitDays", "Visit Pass (days)", "Гостевой пропуск (дни)",
                "Extra in-game days an invited friend may come in after the day of the invitation.",
                "Сколько дополнительных игровых дней после приглашения друг может заходить в гости.");
        value("family.choreIntervalTicks", "Chore Interval (ticks)", "Интервал домашних дел (тики)",
                "How often a family member at home looks for a chore (tidy up, take out trash, cook).",
                "Как часто член семьи дома ищет, чем помочь (прибраться, вынести мусор, приготовить еду).");
        value("family.greetCooldownTicks", "Greeting Cooldown (ticks)", "Пауза между приветствиями (тики)",
                "How long a family member waits before greeting the same player again.",
                "Сколько ждёт член семьи, прежде чем снова поприветствовать того же игрока.");

        // Diagnostics
        section("diagnostics", "Diagnostics", "Диагностика",
                "Diagnostic Terminal and Diagnostic Card.", "Диагностический терминал и диагностическая карта.");
        value("diagnostics.terminalMaxCount", "Terminal Counter Limit", "Предел счётчика терминала",
                "Highest value the Diagnostic Terminal counter can reach.",
                "Наибольшее значение счётчика диагностического терминала.");
        value("diagnostics.cardCooldownTicks", "Card Cooldown (ticks)", "Перезарядка карты (тики)",
                "Cooldown of the Diagnostic Card.", "Время перезарядки диагностической карты.");

        // Client: HUD
        section("hud", "Interface", "Интерфейс",
                "On-screen notifications.", "Уведомления на экране.");
        value("hud.useToasts", "Pop-up Notifications", "Всплывающие уведомления",
                "Show LivingCities notifications as pop-ups instead of chat messages.",
                "Показывать уведомления LivingCities во всплывающих окнах, а не в чате.");
        value("hud.questMarker", "Quest Marker", "Маркер задания",
                "Show the marker of the tracked quest and asked directions at the top of the screen.",
                "Показывать вверху экрана указатель на отслеживаемое задание и на место, о котором вы спросили дорогу.");
    }

    // BEGIN STAGE4
    private void stage4Ui() {
        add(LCLang.PARCEL_RECIPIENT, "For: %s", "Для: %s");
        add(LCLang.PARCEL_HINT, "Quest item. Talk to the recipient to hand it over.", "Предмет задания. Поговорите с получателем, чтобы передать его.");
        add(LCLang.QUEST_ITEM_COUNT, "%s× %s", "%s× %s");
        add(LCLang.DIALOGUE_BUSY, "%s is busy talking with %s.", "%s сейчас разговаривает с игроком %s.");
        add(LCLang.DIALOGUE_QUEST_ADDED, "Added to your quest log (%s).", "Добавлено в журнал заданий (%s).");
        add(LCLang.DIALOGUE_FRIENDSHIP_UP, "Friendship +%s", "Дружба +%s");
        add(LCLang.DIALOGUE_FRIENDSHIP_DOWN, "Friendship −%s", "Дружба −%s");
        add(LCLang.DIALOGUE_ROMANCE_UP, "Romance +%s", "Симпатия +%s");
        add(LCLang.DIALOGUE_WAYPOINT_SET, "The place is marked on your screen.", "Место отмечено на экране.");
        add(LCLang.DIALOGUE_GIFT_HINT, "Hold the gift in your main hand.", "Возьмите подарок в основную руку.");
        add(LCLang.DIALOGUE_REPUTATION, "Reputation: %s (%s)", "Репутация: %s (%s)");
        add(LCLang.KEY_QUEST_LOG, "Quest Log", "Журнал заданий");
        add(LCLang.DIRECTION_N, "north", "на север");
        add(LCLang.DIRECTION_NE, "north-east", "на северо-восток");
        add(LCLang.DIRECTION_E, "east", "на восток");
        add(LCLang.DIRECTION_SE, "south-east", "на юго-восток");
        add(LCLang.DIRECTION_S, "south", "на юг");
        add(LCLang.DIRECTION_SW, "south-west", "на юго-запад");
        add(LCLang.DIRECTION_W, "west", "на запад");
        add(LCLang.DIRECTION_NW, "north-west", "на северо-запад");
        add(LCLang.QUEST_TOO_MANY, "You already have %s active quests.", "У вас уже %s активных заданий.");
        add(LCLang.QUEST_UNAVAILABLE, "This task is no longer available.", "Это задание больше недоступно.");
        add(LCLang.QUEST_OBJ_DELIVERY_PREVIEW, "Deliver %s to someone in town.", "Доставить «%s» одному из горожан.");
        add(LCLang.QUEST_OBJ_DELIVERY, "Deliver %s to %s.", "Доставить «%s» адресату: %s.");
        add(LCLang.QUEST_OBJ_FETCH, "Bring %s to %s.", "Принести %s для: %s.");
        add(LCLang.QUEST_OBJ_FETCH_PROGRESS, "Bring %s to %s (%s/%s).", "Принести %s для: %s (%s/%s).");
        add(LCLang.QUEST_OBJ_PET_PREVIEW, "Find %s somewhere in town.", "Найти питомца по кличке %s где-то в городе.");
        add(LCLang.QUEST_OBJ_PET_SEARCH, "Find %s in the marked area and right-click it.", "Найдите питомца по кличке %s в отмеченной области и нажмите на него ПКМ.");
        add(LCLang.QUEST_OBJ_PET_RETURN, "Tell %s that %s is safe.", "Сообщите хозяину (%s), что %s в безопасности.");
        add(LCLang.QUEST_OBJ_FIX, "Fix the %s: right-click it with %s.", "Почините объект (%s): нажмите на него ПКМ, имея при себе %s.");
        add(LCLang.QUEST_OBJ_REPORT, "Report back to %s.", "Вернитесь и доложите: %s.");
        add(LCLang.QUEST_OBJ_ESCORT, "Walk %s to the %s.", "Проводите горожанина (%s) до места: %s.");
        add(LCLang.QUEST_REWARD_REPUTATION, "+%s reputation", "+%s к репутации");
        add(LCLang.QUEST_REWARD_FRIENDSHIP, "+%s friendship", "+%s к дружбе");
        add(LCLang.QUEST_BTN_DELIVER, "Hand over: %s", "Отдать: %s");
        add(LCLang.QUEST_BTN_FETCH, "Give: %s", "Отдать: %s");
        add(LCLang.QUEST_BTN_REPORT, "Report: %s", "Доложить: %s");
        add(LCLang.QUEST_COMPLETED, "Quest complete: %s", "Задание выполнено: %s");
        add(LCLang.QUEST_NEED_ITEMS, "You still need: %s", "Ещё нужно: %s");
        add(LCLang.QUEST_TOAST_COMPLETE, "Quest complete", "Задание выполнено");
        add(LCLang.QUEST_TOAST_COMPLETE_BODY, "%s — reward: %s", "%s — награда: %s");
        add(LCLang.QUEST_TOAST_FAILED, "Quest failed", "Задание провалено");
        add(LCLang.QUEST_TOAST_FAILED_BODY, "%s: %s", "%s: %s");
        add(LCLang.QUEST_FAIL_ABANDONED, "abandoned", "вы отказались от задания");
        add(LCLang.QUEST_FAIL_EXPIRED, "time ran out", "время вышло");
        add(LCLang.QUEST_FAIL_GONE, "the citizen is gone", "горожанина больше нет");
        add(LCLang.QUEST_FAIL_REMOVED, "the task no longer exists", "задание больше не существует");
        add(LCLang.QUEST_FAIL_CLEARED, "removed by an operator", "удалено оператором");
        add(LCLang.QUEST_MEMBER_LEFT, "%s left the quest \"%s\".", "%s покинул(а) задание «%s».");
        add(LCLang.QUEST_MEMBER_JOINED, "%s joined the quest \"%s\".", "%s присоединился(-ась) к заданию «%s».");
        add(LCLang.QUEST_TOAST_INVITE, "Quest invitation", "Приглашение в задание");
        add(LCLang.QUEST_TOAST_INVITE_BODY, "%s invites you to \"%s\". Open the quest log (%s).", "%s приглашает вас в задание «%s». Откройте журнал заданий (%s).");
        add(LCLang.QUEST_SHARE_NOBODY, "Nobody within %s blocks to share with.", "В радиусе %s блоков нет игроков, с кем можно поделиться.");
        add(LCLang.QUEST_SHARED, "Invitation sent to %s player(s).", "Приглашение отправлено игрокам: %s.");
        add(LCLang.QUEST_INVITE_EXPIRED, "This invitation has expired.", "Срок приглашения истёк.");
        add(LCLang.QUEST_TOAST_PENDING, "Rewards for %s quest(s) finished while you were away.", "Награды за задания, выполненные без вас: %s.");
        add(LCLang.QUEST_PET_NOT_YOURS, "%s is waiting for someone else.", "%s ждёт кого-то другого.");
        add(LCLang.QUEST_PET_FOUND, "You found %s! Tell %s the good news.", "Вы нашли питомца по кличке %s! Обрадуйте хозяина: %s.");
        add(LCLang.QUEST_FIXED, "\"%s\": repaired! Report back to %s.", "«%s»: готово! Вернитесь и доложите: %s.");
        add(LCLang.QUEST_LOG_REPUTATION, "Reputation in %s: %s (%s)", "Репутация в городе %s: %s (%s)");
        add(LCLang.CRIME_FINE_PAID, "Fine paid", "Штраф оплачен");
        add(LCLang.CRIME_FINE_PAID_BODY, "%s was taken from your bank account.", "С вашего банковского счёта списано %s.");
        add(LCLang.CRIME_TOAST, "Crime witnessed", "Преступление заметили");
        add(LCLang.CRIME_TOAST_BODY, "%s: fine %s, reputation −%s", "%s: штраф %s, репутация −%s");
        add(LCLang.CRIME_POLICE_CALLED, "Someone called the police!", "Кто-то вызвал полицию!");
        add(LCLang.CRIME_ESCAPED, "You lost the police. The fine is still unpaid.", "Вы оторвались от полиции. Штраф всё ещё не оплачен.");
        add(LCLang.CRIME_SPOTTED, "An officer recognized you! Pay your fine or run.", "Полицейский узнал вас! Оплатите штраф или бегите.");
        add(LCLang.SHOP_NOTHING_TO_STEAL, "There is nothing left on the counter.", "На прилавке ничего не осталось.");
        add(LCLang.SHOP_STOLEN_UNSEEN, "Nobody saw that…", "Кажется, никто не заметил…");
        add(LCLang.DIALOGUE_OFFER_OBJECTIVE, "Task: %s", "Задача: %s");
        add(LCLang.DIALOGUE_OFFER_REWARD, "Reward: %s", "Награда: %s");
        add(LCLang.DIALOGUE_ACCEPT, "Accept", "Согласиться");
        add(LCLang.DIALOGUE_DECLINE, "Decline", "Отказаться");
        add(LCLang.DIALOGUE_BACK, "Back", "Назад");
        add(LCLang.DIALOGUE_GOODBYE, "Goodbye", "До свидания");
        add(LCLang.DIALOGUE_FRIENDSHIP, "Friendship %s", "Дружба %s");
        add(LCLang.DIALOGUE_ROMANCE, "♥ %s", "♥ %s");
        add(LCLang.QUEST_LOG_TITLE, "Quest Log", "Журнал заданий");
        add(LCLang.QUEST_LOG_ACTIVE, "Quests (%s)", "Задания (%s)");
        add(LCLang.QUEST_LOG_INVITES, "Invitations", "Приглашения");
        add(LCLang.QUEST_LOG_TRACK, "Track", "Следить");
        add(LCLang.QUEST_LOG_UNTRACK, "Untrack", "Не следить");
        add(LCLang.QUEST_LOG_SHARE, "Share", "Поделиться");
        add(LCLang.QUEST_LOG_ABANDON, "Abandon", "Отказаться");
        add(LCLang.QUEST_LOG_LEAVE, "Leave", "Выйти");
        add(LCLang.QUEST_LOG_CONFIRM, "Sure?", "Точно?");
        add(LCLang.QUEST_LOG_GIVER, "From: %s", "Заказчик: %s");
        add(LCLang.QUEST_LOG_DAYS, "Days left: %s", "Осталось дней: %s");
        add(LCLang.QUEST_LOG_LAST_DAY, "Last day!", "Последний день!");
        add(LCLang.QUEST_LOG_MEMBERS, "Group: %s", "Группа: %s");
        add(LCLang.QUEST_LOG_INVITE_FROM, "%s invites you to join this quest. Everyone in the group gets the full reward.", "%s приглашает вас в это задание. Каждый участник группы получит полную награду.");
        add(LCLang.QUEST_LOG_EMPTY, "No quests yet. Talk to citizens and choose \"Offer help\".", "Заданий пока нет. Поговорите с горожанами и выберите «Предложить помощь».");
        add(LCLang.QUEST_LOG_FINE, "Unpaid fine: %s", "Неоплаченный штраф: %s");
        add(LCLang.HUD_MARKER, "%s · %s m", "%s · %s м");
        add(LCLang.HUD_SEARCH_AREA, "%s: search here", "%s: ищите здесь");
        add(LCLang.HUD_WANTED, "WANTED — the police are after you!", "РОЗЫСК — за вами гонится полиция!");
        add(LCLang.KEY_CATEGORY, "LivingCities", "LivingCities");
        add(LCLang.CITIZEN_BUSY_LABEL, "Busy talking", "Занят разговором");
        add(LCLang.CMD_REL_INFO, "%s and %s: %s, friendship %s, romance %s", "%s и %s: %s, дружба %s, симпатия %s");
        add(LCLang.CMD_REL_SET, "Friendship of %s with %s set to %s.", "Дружба игрока %s с жителем %s установлена: %s.");
        add(LCLang.CMD_REL_ROMANCE, "Romance of %s with %s set to %s.", "Симпатия игрока %s к жителю %s установлена: %s.");
        add(LCLang.CMD_REL_PARTNER, "%s is now the partner of %s.", "%s теперь в отношениях с игроком %s.");
        add(LCLang.CMD_REL_PARTNER_TAKEN, "The player or the citizen already has a partner.", "У игрока или жителя уже есть партнёр.");
        add(LCLang.CMD_REL_RESET, "%s has forgotten %s.", "%s забыл(а) игрока %s.");
        add(LCLang.CMD_REP_INFO, "Reputation of %s in %s: %s (%s)", "Репутация игрока %s в городе %s: %s (%s)");
        add(LCLang.CMD_REP_SET, "Reputation of %s in %s is now %s.", "Репутация игрока %s в городе %s теперь %s.");
        add(LCLang.CMD_QUEST_LIST_EMPTY, "%s has no active quests.", "У игрока %s нет активных заданий.");
        add(LCLang.CMD_QUEST_LIST_ENTRY, "%s — %s (%s, days left: %s)", "%s — %s (%s, осталось дней: %s)");
        add(LCLang.CMD_QUEST_IDS, "Quests: %s", "Задания: %s");
        add(LCLang.CMD_QUEST_UNKNOWN, "Unknown quest: %s", "Неизвестное задание: %s");
        add(LCLang.CMD_QUEST_STARTED, "Started \"%s\" for %s.", "Задание «%s» выдано игроку %s.");
        add(LCLang.CMD_QUEST_START_FAILED, "Cannot start %s: %s", "Не удалось выдать %s: %s");
        add(LCLang.CMD_QUEST_COMPLETED, "Completed quests: %s", "Выполнено заданий: %s");
        add(LCLang.CMD_QUEST_CLEARED, "Removed quests: %s", "Удалено заданий: %s");
        add(LCLang.CMD_NEEDS_LOADED, "That citizen must be loaded nearby.", "Этот житель должен находиться рядом (в загруженной области).");
        add(LCLang.CMD_CRIME_CLEARED, "Fine and chase of %s cleared.", "Штраф и погоня для игрока %s сняты.");
        add(LCLang.CMD_CRIME_FINE, "Fine of %s set to %s.", "Штраф игрока %s установлен: %s.");
        add(LCLang.CMD_POLICE_SPAWNED, "Officer %s is posted at %s.", "Полицейский %s заступил на пост: %s.");
    }
    // END STAGE4

    private void stage4Enums() {
        add(Occupation.POLICE.translationKey(), "Police Officer", "Полицейский");
        add(CityRef.DEFAULT.nameKey(), "Outside the cities", "За пределами городов");
        add(DialogueLibrary.FALLBACK_LINE, "Hm? Oh, hello, %1$s.", "Хм? А, привет, %1$s.");
        add("item.livingcities.quest_parcel", "Parcel", "Посылка");

        add(Relationship.STRANGER.translationKey(), "Stranger", "Незнакомец");
        add(Relationship.ACQUAINTANCE.translationKey(), "Acquaintance", "Знакомый");
        add(Relationship.FRIEND.translationKey(), "Friend", "Друг");
        add(Relationship.CLOSE_FRIEND.translationKey(), "Close friend", "Близкий друг");
        add(Relationship.PARTNER.translationKey(), "Partner", "Вторая половинка");
        add(Relationship.SPOUSE.translationKey(), "Spouse", "Супруг(а)");

        add(ReputationLevel.VILLAIN.translationKey(), "Villain", "Злодей");
        add(ReputationLevel.OUTLAW.translationKey(), "Outlaw", "Преступник");
        add(ReputationLevel.SUSPICIOUS.translationKey(), "Suspicious", "Подозрительный");
        add(ReputationLevel.NEUTRAL.translationKey(), "Neutral", "Нейтральный");
        add(ReputationLevel.RESPECTED.translationKey(), "Respected", "Уважаемый");
        add(ReputationLevel.HONORED.translationKey(), "Honored", "Почётный");
        add(ReputationLevel.HERO.translationKey(), "Hero", "Герой");

        add(PlaceKind.SHOP.translationKey(), "Shop", "Магазин");
        add(PlaceKind.ATM.translationKey(), "ATM", "Банкомат");
        add(PlaceKind.BENCH.translationKey(), "Park bench", "Скамейка в парке");
        add(PlaceKind.POLICE.translationKey(), "Police", "Полиция");
        add(PlaceKind.HOME.translationKey(), "Home", "Дом");
        add(PlaceKind.WORKPLACE.translationKey(), "Workplace", "Место работы");

        add(DialogueOption.TALK.translationKey(), "Talk", "Поговорить");
        add(DialogueOption.DIRECTIONS.translationKey(), "Ask for directions", "Спросить дорогу");
        add(DialogueOption.TRADE.translationKey(), "Trade", "Торговать");
        add(DialogueOption.HELP.translationKey(), "Offer help", "Предложить помощь");
        add(DialogueOption.GIFT.translationKey(), "Give a gift", "Подарить");
        add(DialogueOption.FLIRT.translationKey(), "Flirt", "Флиртовать");
        add(DialogueOption.INVITE.translationKey(), "Invite for a walk", "Пригласить погулять");
        add(DialogueOption.STOP_WALK.translationKey(), "End the walk", "Закончить прогулку");
        add(DialogueOption.ASK_OUT.translationKey(), "Ask to be partners", "Предложить встречаться");
        add(DialogueOption.PAY_FINE.translationKey(), "Pay the fine", "Оплатить штраф");

        add(CrimeType.ASSAULT.translationKey(), "Assault", "Нападение");
        add(CrimeType.MURDER.translationKey(), "Murder", "Убийство");
        add(CrimeType.THEFT.translationKey(), "Theft", "Кража");
        add(CrimeType.VANDALISM.translationKey(), "Vandalism", "Вандализм");
    }


    // STAGE5
    private void stage5() {
        add(LCBlocks.ASPHALT.get().getDescriptionId(), "Asphalt", "Асфальт");
        add(LCBlocks.ROAD_LINE_WHITE.get().getDescriptionId(), "White Road Line", "Белая дорожная разметка");
        add(LCBlocks.ROAD_LINE_YELLOW.get().getDescriptionId(), "Yellow Road Line", "Жёлтая дорожная разметка");
        add(LCBlocks.CROSSWALK.get().getDescriptionId(), "Crosswalk", "Пешеходный переход");
        add(LCBlocks.SIDEWALK.get().getDescriptionId(), "Sidewalk", "Тротуарная плитка");
        add(LCBlocks.CURB.get().getDescriptionId(), "Curb", "Бордюр");
        add(LCBlocks.LAMP_POST.get().getDescriptionId(), "Lamp Post", "Фонарный столб");
        add(LCBlocks.STREET_LAMP.get().getDescriptionId(), "Street Lamp", "Уличный фонарь");
        add(LCBlocks.TRAFFIC_LIGHT.get().getDescriptionId(), "Traffic Light", "Светофор");
        add(LCBlocks.BUS_STOP_SIGN.get().getDescriptionId(), "Bus Stop Sign", "Знак автобусной остановки");
        add(LCBlocks.SHELTER_WINDOW.get().getDescriptionId(), "Shelter Window", "Стеклянная панель остановки");
        add(LCBlocks.SHELTER_END.get().getDescriptionId(), "Shelter End Panel", "Боковая секция остановки");
        add(LCBlocks.SHELTER_TIMETABLE.get().getDescriptionId(), "Shelter Timetable", "Секция с расписанием");
        add(LCBlocks.SHELTER_ROOF.get().getDescriptionId(), "Shelter Canopy", "Навес остановки");
        add(LCBlocks.TRASH_BIN.get().getDescriptionId(), "Metal Litter Bin", "Металлическая урна");
        add(LCBlocks.WHEELED_BIN.get().getDescriptionId(), "Wheeled Bin", "Мусорный бак на колёсах");
        add(LCBlocks.FIRE_HYDRANT.get().getDescriptionId(), "Fire Hydrant", "Пожарный гидрант");

        add(LCLang.SHOP_GROCERY, "Grocery", "Продуктовый магазин");
        add(LCLang.SHOP_CLOTHING_STORE, "Clothing Store", "Магазин одежды");
        add(LCLang.SHOP_PHARMACY, "Pharmacy", "Аптека");
        add(LCLang.SHOP_BAKERY, "Bakery", "Пекарня");
        add(LCLang.SHOP_CAFE, "Cafe", "Кафе");
        add(LCLang.SHOP_GAS_STATION, "Gas Station Store", "Магазин при заправке");
        add(LCLang.SHOP_FURNITURE_STORE, "Furniture Store", "Мебельный магазин");

        add(LCLang.CITY_TITLE_SUBTITLE, "%s style · %s residents", "Стиль: %s · жителей: %s");
        add(LCLang.CITY_LEAVE, "You are leaving %s", "Вы покидаете город %s");
        add(LCLang.CMD_CITY_LIST_EMPTY, "No city has been generated yet. Find one with /locate structure livingcities:city and fly there.",
                "Ещё ни один город не сгенерирован. Найдите город командой /locate structure livingcities:city и долетите до него.");
        add(LCLang.CMD_CITY_LIST_HEADER, "Generated cities: %s", "Сгенерированных городов: %s");
        add(LCLang.CMD_CITY_LIST_ENTRY, "#%s %s (%s) – centre %s %s %s, plots: %s, residents: %s",
                "№%s %s (%s) – центр %s %s %s, участков: %s, жителей: %s");
        add(LCLang.CMD_CITY_NOT_HERE, "You are not in a city. See /lc city list or /locate structure livingcities:city.",
                "Вы не в городе. Смотрите /lc city list или /locate structure livingcities:city.");
        add(LCLang.CMD_CITY_UNKNOWN, "Unknown city: %s", "Неизвестный город: %s");
        add(LCLang.CMD_CITY_INFO_NAME, "%s / %s (%s), city #%s", "%s / %s (%s), город №%s");
        add(LCLang.CMD_CITY_INFO_AREA, "Area %s×%s blocks from %s %s, ground at y=%s, style: %s, centre: %s %s %s",
                "Площадь %s×%s блоков от %s %s, уровень земли y=%s, стиль: %s, центр: %s %s %s");
        add(LCLang.CMD_CITY_INFO_DISTRICTS, "City blocks by district: %s", "Кварталы по районам: %s");
        add(LCLang.CMD_CITY_INFO_PLOTS, "Plots: %s, apartments/rooms/offices: %s, furniture slots: %s, jobs: %s, shops: %s",
                "Участков: %s, квартир/номеров/офисов: %s, мест под мебель: %s, рабочих мест: %s, магазинов: %s");
        add(LCLang.CMD_CITY_INFO_RESIDENTS, "Residents: %s planned, %s already living here, %s walking around now",
                "Жители: запланировано %s, уже живут %s, сейчас на улицах %s");
        add(LCLang.CMD_CITY_INFO_STAFF, "Workplaces: %s of %s job positions have a worker, %s of %s buildings with jobs are staffed, %s at their posts right now",
                "Рабочие места: занято %s из %s, работники есть в %s из %s зданий с работой, сейчас на местах %s");
        add(LCLang.CMD_CITY_INFO_HERE_STREET, "You are standing on: %s", "Вы стоите: %s");
        add(LCLang.CMD_CITY_STREET, "a street", "на улице");
        add(LCLang.CMD_CITY_INFO_HERE_PLOT, "Plot #%s: %s, district: %s, floors: %s, units: %s, entrances: %s",
                "Участок №%s: %s, район: %s, этажей: %s, помещений: %s, входов: %s");
        add(LCLang.CMD_CITY_INFO_HERE_UNIT, "Inside unit #%s: %s on floor %s, beds: %s, furniture slots: %s",
                "Внутри помещения №%s: %s, этаж %s, кроватей: %s, мест под мебель: %s");
        add(LCLang.CMD_CITY_TP, "Teleported to %s", "Вы телепортированы в город %s");
        add(LCLang.CMD_CITY_AUDIT_START, "Checking city %s (generating missing chunks, this may take a while)...",
                "Проверка города %s (недостающие чанки будут сгенерированы, это может занять время)...");
        add(LCLang.CMD_CITY_AUDIT_RESULT, "City %s: %s plots checked, %s problems, %s of %s blocks differ from the world. Report: %s",
                "Город %s: проверено участков: %s, проблем: %s, расхождений с миром: %s из %s блоков. Отчёт: %s");
        add(LCLang.CMD_CITY_AUDIT_FAILED, "Could not rebuild the plan of city %s",
                "Не удалось восстановить план города %s");
        add(LCLang.CMD_CITY_PREVIEW_DONE, "Preview of city %s saved: %s", "Превью города %s сохранено: %s");
        add(LCLang.CMD_CITY_SCAN_DONE, "Planned %s regions, %s cities. Report: %s",
                "Просчитано регионов: %s, городов: %s. Отчёт: %s");
        add(LCLang.CMD_CITY_DEBUG_FILE_ERROR, "Could not write the file: %s", "Не удалось записать файл: %s");

        add(District.DOWNTOWN.translationKey(), "Downtown", "Центр");
        add(District.COMMERCIAL.translationKey(), "Commercial", "Торговый район");
        add(District.RESIDENTIAL.translationKey(), "Residential", "Жилой район");
        add(District.INDUSTRIAL.translationKey(), "Industrial", "Промзона");
        add(District.PUBLIC.translationKey(), "Public services", "Общественный район");

        add(CityStyle.TEMPERATE.translationKey(), "Temperate", "Умеренный");
        add(CityStyle.DESERT.translationKey(), "Desert", "Пустынный");
        add(CityStyle.SNOWY.translationKey(), "Snowy", "Снежный");
        add(CityStyle.TROPICAL.translationKey(), "Tropical", "Тропический");
        add(CityStyle.SAVANNA.translationKey(), "Savanna", "Саванный");

        add(UnitType.APARTMENT.translationKey(), "Apartment", "Квартира");
        add(UnitType.HOTEL_ROOM.translationKey(), "Hotel room", "Гостиничный номер");
        add(UnitType.OFFICE.translationKey(), "Office", "Офис");

        add(PlotType.HOUSE_SMALL.translationKey(), "Small house", "Маленький дом");
        add(PlotType.HOUSE_MEDIUM.translationKey(), "House", "Дом");
        add(PlotType.HOUSE_LARGE.translationKey(), "Large house", "Большой дом");
        add(PlotType.APARTMENT_BUILDING.translationKey(), "Apartment building", "Многоквартирный дом");
        add(PlotType.SKYSCRAPER.translationKey(), "Skyscraper", "Небоскрёб");
        add(PlotType.SHOP.translationKey(), "Shop", "Магазин");
        add(PlotType.CAFE.translationKey(), "Cafe", "Кафе");
        add(PlotType.BANK.translationKey(), "Bank", "Банк");
        add(PlotType.SCHOOL.translationKey(), "School", "Школа");
        add(PlotType.HOSPITAL.translationKey(), "Hospital", "Больница");
        add(PlotType.POLICE_STATION.translationKey(), "Police station", "Полицейский участок");
        add(PlotType.FIRE_STATION.translationKey(), "Fire station", "Пожарная часть");
        add(PlotType.CITY_HALL.translationKey(), "City hall", "Мэрия");
        add(PlotType.HOTEL.translationKey(), "Hotel", "Отель");
        add(PlotType.GAS_STATION.translationKey(), "Gas station", "Заправка");
        add(PlotType.JOB_CENTER.translationKey(), "Job center", "Центр занятости");
        add(PlotType.REAL_ESTATE_AGENCY.translationKey(), "Real estate agency", "Агентство недвижимости");
        add(PlotType.WAREHOUSE.translationKey(), "Warehouse", "Склад");
        add(PlotType.FACTORY.translationKey(), "Factory", "Завод");
        add(PlotType.PARK.translationKey(), "Park", "Парк");
        add(PlotType.SQUARE.translationKey(), "Square", "Площадь");
        add(PlotType.PARKING_LOT.translationKey(), "Parking lot", "Парковка");

        add(JobRole.SHOPKEEPER.translationKey(), "Shopkeeper", "Продавец");
        add(JobRole.CLERK.translationKey(), "Clerk", "Служащий");
        add(JobRole.BANKER.translationKey(), "Bank teller", "Банковский кассир");
        add(JobRole.TEACHER.translationKey(), "Teacher", "Учитель");
        add(JobRole.DOCTOR.translationKey(), "Doctor", "Врач");
        add(JobRole.NURSE.translationKey(), "Nurse", "Медсестра");
        add(JobRole.POLICE_OFFICER.translationKey(), "Police officer", "Полицейский");
        add(JobRole.FIREFIGHTER.translationKey(), "Firefighter", "Пожарный");
        add(JobRole.WAITER.translationKey(), "Waiter", "Официант");
        add(JobRole.RECEPTIONIST.translationKey(), "Receptionist", "Администратор");
        add(JobRole.OFFICE_WORKER.translationKey(), "Office worker", "Офисный работник");
        add(JobRole.FACTORY_WORKER.translationKey(), "Factory worker", "Рабочий завода");
        add(JobRole.WAREHOUSE_WORKER.translationKey(), "Warehouse worker", "Кладовщик");
        add(JobRole.MAYOR.translationKey(), "Mayor", "Мэр");
        add(JobRole.REAL_ESTATE_AGENT.translationKey(), "Real estate agent", "Риелтор");
        add(JobRole.JOB_COUNSELOR.translationKey(), "Job counselor", "Консультант по трудоустройству");

        add(FurnitureKind.BED.translationKey(), "Bed", "Кровать");
        add(FurnitureKind.SOFA.translationKey(), "Sofa", "Диван");
        add(FurnitureKind.ARMCHAIR.translationKey(), "Armchair", "Кресло");
        add(FurnitureKind.COFFEE_TABLE.translationKey(), "Coffee table", "Журнальный столик");
        add(FurnitureKind.DINING_TABLE.translationKey(), "Dining table", "Обеденный стол");
        add(FurnitureKind.CHAIR.translationKey(), "Chair", "Стул");
        add(FurnitureKind.DESK.translationKey(), "Desk", "Письменный стол");
        add(FurnitureKind.WARDROBE.translationKey(), "Wardrobe", "Шкаф");
        add(FurnitureKind.DRESSER.translationKey(), "Dresser", "Комод");
        add(FurnitureKind.BOOKSHELF.translationKey(), "Bookshelf", "Книжная полка");
        add(FurnitureKind.TV.translationKey(), "TV", "Телевизор");
        add(FurnitureKind.FRIDGE.translationKey(), "Fridge", "Холодильник");
        add(FurnitureKind.STOVE.translationKey(), "Stove", "Плита");
        add(FurnitureKind.SINK.translationKey(), "Sink", "Раковина");
        add(FurnitureKind.KITCHEN_COUNTER.translationKey(), "Kitchen counter", "Кухонная тумба");
        add(FurnitureKind.TOILET.translationKey(), "Toilet", "Унитаз");
        add(FurnitureKind.BATHTUB.translationKey(), "Bathtub", "Ванна");
        add(FurnitureKind.SHOWER.translationKey(), "Shower", "Душ");
        add(FurnitureKind.LAMP.translationKey(), "Lamp", "Лампа");
        add(FurnitureKind.PLANT.translationKey(), "Plant", "Растение");
        add(FurnitureKind.RUG.translationKey(), "Rug", "Ковёр");
        add(FurnitureKind.SHELF.translationKey(), "Shelf", "Стеллаж");
        add(FurnitureKind.COUNTER.translationKey(), "Counter", "Прилавок");
        add(FurnitureKind.BENCH.translationKey(), "Bench", "Скамейка");
        add(FurnitureKind.LOCKER.translationKey(), "Locker", "Шкафчик");
        add(FurnitureKind.MACHINE.translationKey(), "Machine", "Станок");
    }
    // END STAGE5

    private void stage6() {
        add(LCBlocks.JOB_BOARD.get().getDescriptionId(), "Job Board", "Доска вакансий");
        add(LCBlocks.LITTER.get().getDescriptionId(), "Litter", "Мусор");
        add(LCLang.JOB_BOARD_TOOLTIP, "Right-click to see vacancies and apply for a job",
                "ПКМ — посмотреть вакансии и устроиться на работу");
        add(LCLang.KEY_WORK, "Work", "Работа");
        add(DialogueOption.ASK_JOB.translationKey(), "Ask for a job", "Спросить о работе");
        add(DialogueOption.JOB_LISTINGS.translationKey(), "Ask about vacancies", "Узнать о вакансиях");

        add(TaskType.REGISTER.translationKey(), "Cash register: give correct change", "Касса: выдать правильную сдачу");
        add(TaskType.CASH_COUNT.translationKey(), "Counting cash bundles", "Пересчёт денежных пачек");
        add(TaskType.LESSON.translationKey(), "Teaching lessons", "Проведение уроков");
        add(TaskType.DIAGNOSIS.translationKey(), "Examining patients", "Приём пациентов");
        add(TaskType.COOKING.translationKey(), "Cooking orders", "Приготовление заказов");
        add(TaskType.DELIVERY.translationKey(), "Parcel delivery route", "Маршрут доставки посылок");
        add(TaskType.PATROL.translationKey(), "Patrol route", "Маршрут патрулирования");
        add(TaskType.CONSTRUCTION.translationKey(), "Building on a construction site", "Работа на стройке");
        add(TaskType.CLEANING.translationKey(), "Cleaning the streets", "Уборка улиц");
        add(TaskType.HARVEST.translationKey(), "Harvesting ripe crops", "Сбор урожая");
        String[][] weekdays = {{"Mon", "Пн"}, {"Tue", "Вт"}, {"Wed", "Ср"}, {"Thu", "Чт"}, {"Fri", "Пт"}, {"Sat", "Сб"}, {"Sun", "Вс"}};
        for (int i = 0; i < weekdays.length; i++) {
            add(LCLang.WEEKDAYS[i], weekdays[i][0], weekdays[i][1]);
        }

        add(LCLang.JOB_WORKPLACE_CITY, "%s, %s", "%s, %s");
        add(LCLang.JOB_WORKPLACE_OPEN, "Area around %s, %s, %s", "Район около %s, %s, %s");
        add(LCLang.JOB_TASK_PAID, "Task paid: +%s", "Оплата за задание: +%s");
        add(LCLang.JOB_REQ_REPUTATION, "Reputation in the city at least %s (yours: %s)", "Репутация в городе не ниже %s (у вас: %s)");
        add(LCLang.JOB_REQ_NO_FINE, "No unpaid fines", "Нет неоплаченных штрафов");
        add(LCLang.JOB_REQ_SHIFTS, "Work experience: %s shifts in any job (yours: %s)", "Опыт работы: %s смен на любой работе (у вас: %s)");
        add(LCLang.JOB_REQ_JOB_LEVEL, "Rank \"%s\" reached in the job %s", "Достигнута должность «%s» на работе «%s»");
        add(LCLang.JOB_BLOCK_HIRED, "You already work here.", "Вы уже здесь работаете.");
        add(LCLang.JOB_BLOCK_LIMIT, "You already hold %s jobs, the maximum. Quit one first.",
                "У вас уже %s работы — это максимум. Сначала увольтесь с одной из них.");
        add(LCLang.JOB_BLOCK_OVERLAP, "The shift overlaps your shift as %s.", "Смена пересекается с вашей сменой на работе «%s».");
        add(LCLang.JOB_BLOCK_COOLDOWN, "You quit a job recently. You can apply again in %s h.",
                "Вы недавно уволились. Снова устроиться можно через %s ч.");
        add(LCLang.JOB_BLOCK_FIRED, "You were fired from this job. They will take you back in %s days.",
                "Вас уволили с этой работы. Обратно возьмут через %s дн.");
        add(LCLang.JOB_HIRED, "You are hired: %s! Workplace: %s. Shift: %s.", "Вы приняты на работу: %s! Место работы: %s. Смена: %s.");
        add(LCLang.JOB_HIRED_HINT, "Press %s to open the work screen and clock in when your shift starts.",
                "Нажмите %s, чтобы открыть экран работы и отметиться в начале смены.");
        add(LCLang.JOB_TOAST_HIRED, "New job", "Новая работа");
        add(LCLang.JOB_QUIT, "You quit the job: %s.", "Вы уволились с работы: %s.");
        add(LCLang.JOB_FIRED, "You are fired from the job %s for missed shifts. You can apply there again in %s days.",
                "Вас уволили с работы «%s» за пропущенные смены. Снова устроиться туда можно через %s дн.");
        add(LCLang.JOB_TOAST_FIRED, "Fired", "Увольнение");
        add(LCLang.JOB_CENTER_TITLE_CITY, "Job Center · %s", "Центр занятости · %s");
        add(LCLang.JOB_CENTER_TITLE, "Job Center", "Центр занятости");
        add(LCLang.JOB_CENTER_TOO_FAR, "You walked away from the job board.", "Вы отошли от доски вакансий.");
        add(LCLang.JOB_CENTER_REQUIREMENT_MISSING, "Requirement not met: %s", "Не выполнено требование: %s");
        add(LCLang.JOB_CENTER_HIRED, "Hired: %s", "Вы приняты: %s");
        add(LCLang.JOB_NOT_EMPLOYED, "You do not work there.", "Вы там не работаете.");
        add(LCLang.JOB_ALREADY_ON_SHIFT, "You are already on a shift.", "Вы уже на смене.");
        add(LCLang.JOB_NOT_SHIFT_TIME, "Not your shift now. Shift hours: %s–%s.", "Сейчас не ваша смена. Часы смены: %s–%s.");
        add(LCLang.JOB_NOT_AT_WORK, "Come to your workplace to clock in. The way is marked on the screen.",
                "Чтобы отметиться, придите на место работы. Путь отмечен на экране.");
        add(LCLang.JOB_CLOCKED_IN, "Shift started: %s. It ends at %s.", "Смена началась: %s. Конец смены в %s.");
        add(LCLang.JOB_CLOCKED_IN_LATE, "You are late! Shift started: %s. It ends at %s.", "Вы опоздали! Смена началась: %s. Конец смены в %s.");
        add(LCLang.JOB_NOT_ON_SHIFT, "You are not on a shift.", "Вы не на смене.");
        add(LCLang.JOB_STRIKE_FORGIVEN, "Good work as %s! One warning removed, %s left.",
                "Хорошая работа («%s»)! Одно предупреждение снято, осталось: %s.");
        add(LCLang.JOB_SHIFT_DONE, "Shift complete: %s. Worked %s h, paid %s.", "Смена завершена: %s. Отработано %s ч, выплачено %s.");
        add(LCLang.JOB_SHIFT_SHORT, "Shift ended early: %s. Worked %s h, paid %s. Too short to count as a shift.",
                "Смена прервана: %s. Отработано %s ч, выплачено %s. Слишком мало, чтобы смена засчиталась.");
        add(LCLang.JOB_PROMOTED, "Promotion! You are now %s (%s). New wage: %s per hour.",
                "Повышение! Ваша новая должность — %s (%s). Новая ставка: %s в час.");
        add(LCLang.JOB_TOAST_PROMOTED, "Promotion", "Повышение");
        add(LCLang.JOB_STRIKE, "Missed shift as %s! Warnings: %s/%s. At the limit you are fired.",
                "Пропущена смена («%s»)! Предупреждения: %s/%s. При достижении предела — увольнение.");
        add(LCLang.JOB_TOAST_STRIKE, "Missed shift", "Пропущенная смена");
        add(LCLang.JOB_REMINDER, "Your shift as %s starts at %s. Workplace: %s.", "Ваша смена («%s») начинается в %s. Место работы: %s.");
        add(LCLang.JOB_LATE, "Your shift as %s has started and you are not there! Clock in before %s or it counts as missed.",
                "Ваша смена («%s») уже началась, а вас нет! Отметьтесь до %s, иначе смена будет считаться пропущенной.");
        add(LCLang.JOB_DESK_CORRECT, "Correct! +%s", "Верно! +%s");
        add(LCLang.JOB_DESK_WRONG, "Wrong. The right answer: %s", "Неверно. Правильный ответ: %s");
        add(LCLang.JOB_SHIFT_OVER, "The shift is over: %s.", "Смена окончена: %s.");
        add(LCLang.JOB_DESK_NEW, "New task! Press %s.", "Новое задание! Нажмите %s.");
        add(LCLang.JOB_STATUS_AWAY, "Return to your workplace", "Вернитесь на место работы");
        add(LCLang.JOB_STATUS_DESK_READY, "A task is waiting: press %s", "Ждёт задание: нажмите %s");
        add(LCLang.JOB_STATUS_DESK_WAITING, "Waiting for the next task · done: %s", "Ожидание следующего задания · выполнено: %s");
        add(LCLang.JOB_STATUS_HARVEST, "Harvest ripe crops on the farm · harvested: %s", "Собирайте спелый урожай на ферме · собрано: %s");
        add(LCLang.JOB_STATUS_NEXT_BATCH, "Next assignment in %s s", "Следующее задание через %s с");
        add(LCLang.JOB_STATUS_DELIVERY, "Parcels delivered: %s/%s (yours: %s)", "Доставлено посылок: %s/%s (ваших: %s)");
        add(LCLang.JOB_STATUS_PATROL, "Checkpoints: %s/%s (yours: %s)", "Контрольные точки: %s/%s (ваших: %s)");
        add(LCLang.JOB_STATUS_CONSTRUCTION, "Blocks placed: %s/%s (yours: %s)", "Блоков установлено: %s/%s (ваших: %s)");
        add(LCLang.JOB_STATUS_CLEANING, "Litter collected: %s/%s (yours: %s)", "Мусора собрано: %s/%s (вашего: %s)");
        add(LCLang.JOB_TEAM_JOINED, "%s joined your shift.", "К смене присоединяется: %s.");
        add(LCLang.JOB_TEAM_LEFT, "%s left the shift.", "Смену покидает: %s.");
        add(LCLang.JOB_MATERIAL_GIVEN, "Materials received: %s × %s", "Получены материалы: %s × %s");
        add(LCLang.JOB_BATCH_DELIVERY, "New route: %s parcels to deliver. Follow the marker; at each address the recipient comes to the door — right-click them to hand over the parcel.",
                "Новый маршрут: доставить посылок — %s. Идите по маркеру: у каждого адреса к двери выходит получатель — вручите посылку (ПКМ по нему).");
        add(LCLang.JOB_BATCH_PATROL, "New patrol route: %s checkpoints. Walk through each of them.",
                "Новый маршрут патруля: контрольных точек — %s. Пройдите через каждую.");
        add(LCLang.JOB_BATCH_CONSTRUCTION, "New construction stage: %s blocks to place at the marked spots.",
                "Новый этап стройки: установить блоков — %s в отмеченных местах.");
        add(LCLang.JOB_BATCH_CLEANING, "New cleaning round: %s piles of litter on the streets. Break them to collect.",
                "Новый обход: на улицах куч мусора — %s. Ломайте их, чтобы убрать.");
        add(LCLang.JOB_BATCH_DONE_BONUS, "Assignment complete! Your part: %s of %s. Team bonus: +%s.",
                "Задание выполнено! Ваша часть: %s из %s. Командный бонус: +%s.");
        add(LCLang.JOB_BATCH_DONE, "Assignment complete! Your part: %s of %s.", "Задание выполнено! Ваша часть: %s из %s.");

        add(LCLang.JOB_DESK_RECEIPT_LINE, "%s × %s — %s", "%s × %s — %s");
        add(LCLang.JOB_DESK_RECEIPT_TOTAL, "Total: %s", "Итого: %s");
        add(LCLang.JOB_DESK_CUSTOMER_PAYS, "The customer pays: %s", "Покупатель даёт: %s");
        add(LCLang.JOB_DESK_REGISTER_PROMPT, "How much change do you give back?", "Сколько сдачи нужно дать?");
        add(LCLang.JOB_DESK_CASH_COINS, "%s coins of %s", "Монет по %2$s: %1$s");
        add(LCLang.JOB_DESK_CASH_NOTES, "%s banknotes of %s", "Купюр по %2$s: %1$s");
        add(LCLang.JOB_DESK_CASH_PROMPT, "Count the bundle: what is the total amount?", "Пересчитайте пачку: какова общая сумма?");
        add(LCLang.JOB_DESK_LESSON_PROMPT, "A student asks: %s", "Ученик спрашивает: %s");
        add(LCLang.JOB_DESK_DIAGNOSIS_PROMPT, "Patient: %s. What do you prescribe?", "Пациент: %s. Что вы назначите?");
        add(LCLang.JOB_DESK_COOKING_PROMPT, "Order: %s. Add the ingredients in the right order.",
                "Заказ: %s. Добавляйте ингредиенты в правильном порядке.");
        add(LCLang.JOB_DESK_COOKING_RECIPE, "Recipe: %s", "Рецепт: %s");
        add(LCLang.JOB_DESK_COOKING_PROGRESS, "Added: %s/%s", "Добавлено: %s/%s");

        add(LCLang.JOB_INTERVIEW_FAILED, "Interview failed. You can try with this employer again in %s days.",
                "Собеседование не пройдено. Снова попробовать у этого работодателя можно через %s дн.");
        add(LCLang.JOB_INTERVIEW_MISSING, "Not met: %s", "Не выполнено: %s");
        add(LCLang.JOB_INTERVIEW_HINT, "Answer the employer's questions. Polite and honest answers score best.",
                "Ответьте на вопросы работодателя. Лучше всего — вежливые и честные ответы.");
        add(LCLang.JOB_INTERVIEW_HIRED, "Hired after the talk: %s", "Вы приняты после собеседования: %s");
        add(LCLang.JOB_INTERVIEW_TITLE_CHOOSE, "Vacancies", "Вакансии");
        add(LCLang.JOB_INTERVIEW_CHOOSE, "Which job are you interested in?", "Какая работа вас интересует?");
        add(LCLang.JOB_INTERVIEW_TITLE, "Interview: %s", "Собеседование: %s");
        add(LCLang.JOB_INTERVIEW_STEP, "Question %s of %s", "Вопрос %s из %s");

        add(LCLang.WORK_TITLE, "Work", "Работа");
        add(LCLang.WORK_EMPTY, "You have no job yet. Use a Job Board in a Job Center or ask a business owner (shopkeeper, doctor, police officer…) for work.",
                "У вас пока нет работы. Воспользуйтесь доской вакансий в центре занятости или спросите о работе у владельца дела (продавца, врача, полицейского…).");
        add(LCLang.WORK_LEVEL, "Rank %s: %s", "Должность %s: %s");
        add(LCLang.WORK_XP, "Experience: %s / %s", "Опыт: %s / %s");
        add(LCLang.WORK_XP_MAX, "Experience: %s (top rank)", "Опыт: %s (высшая должность)");
        add(LCLang.WORK_NEXT_LEVEL, "Next rank also needs %s shifts (done: %s)", "Для следующей должности нужно ещё смен: %s (отработано: %s)");
        add(LCLang.WORK_SHIFTS, "Shifts worked: %s", "Отработано смен: %s");
        add(LCLang.WORK_STRIKES, "Warnings: %s / %s", "Предупреждения: %s / %s");
        add(LCLang.WORK_SCHEDULE, "Shift: %s–%s · %s", "Смена: %s–%s · %s");
        add(LCLang.WORK_EVERY_DAY, "every day", "каждый день");
        add(LCLang.WORK_WAGE, "Wage: %s per hour", "Ставка: %s в час");
        add(LCLang.WORK_EARNED, "Earned in total: %s", "Всего заработано: %s");
        add(LCLang.WORK_WORKPLACE, "Workplace: %s", "Место работы: %s");
        add(LCLang.WORK_TODAY_DONE, "Today's shift: worked", "Сегодняшняя смена: отработана");
        add(LCLang.WORK_TODAY_MISSED, "Today's shift: missed", "Сегодняшняя смена: пропущена");
        add(LCLang.WORK_CLOCK_IN, "Clock in", "Начать смену");
        add(LCLang.WORK_CLOCK_OUT, "Clock out", "Закончить смену");
        add(LCLang.WORK_QUIT, "Quit", "Уволиться");
        add(LCLang.WORK_CONFIRM, "Sure?", "Точно?");
        add(LCLang.WORK_WAYPOINT, "Show way", "Показать путь");
        add(LCLang.WORK_ON_SHIFT, "On shift: %s", "На смене: %s");
        add(LCLang.WORK_WORKED, "Worked: %s", "Отработано: %s");
        add(LCLang.WORK_SHIFT_EARNED, "Task pay this shift: %s (the hourly wage is paid at the end)",
                "Оплата заданий за смену: %s (почасовая ставка — в конце смены)");
        add(LCLang.WORK_COWORKERS, "Coworkers on shift: %s", "Коллеги на смене: %s");
        add(LCLang.WORK_TASK, "Task: %s", "Задание: %s");
        add(LCLang.WORK_SUBMIT, "Submit", "Ответить");
        add(LCLang.WORK_AMOUNT_HINT, "Amount, e.g. 12.50", "Сумма, например 12,50");
        add(LCLang.WORK_AMOUNT_INVALID, "Enter an amount like 12.50", "Введите сумму, например 12,50");
        add(LCLang.WORK_NO_DESK, "No task right now. The next one arrives soon.", "Сейчас заданий нет. Следующее скоро появится.");

        add(LCLang.CENTER_WAGES, "Ranks and hourly wages:", "Должности и почасовые ставки:");
        add(LCLang.CENTER_LEVEL_LINE, "%s. %s — %s", "%s. %s — %s");
        add(LCLang.CENTER_REQUIREMENTS, "Requirements:", "Требования:");
        add(LCLang.CENTER_NO_REQUIREMENTS, "No requirements", "Без требований");
        add(LCLang.CENTER_WORKPLACE, "Workplace %s/%s: %s (%s m)", "Место %s/%s: %s (%s м)");
        add(LCLang.CENTER_COWORKERS, "Already working there: %s", "Там уже работают: %s");
        add(LCLang.CENTER_APPLY, "Apply", "Устроиться");
        add(LCLang.CENTER_HIRED_LABEL, "You work here", "Вы здесь работаете");
        add(LCLang.CENTER_EMPTY, "No vacancies.", "Вакансий нет.");
        add(LCLang.CENTER_INTERVIEW_HINT, "No experience? A business owner may hire you after a short interview.",
                "Нет опыта? Владелец дела может взять вас после короткого собеседования.");
        add(LCLang.CENTER_PREV, "◀", "◀");
        add(LCLang.CENTER_NEXT, "▶", "▶");
        add(LCLang.HUD_JOB, "%s · %s", "%s · %s");
        add(LCLang.HUD_JOB_TARGET, "Task point · %s m", "Точка задания · %s м");

        add(LCLang.CMD_JOB_LIST_ENTRY, "%s — %s (task: %s, shift %s)", "%s — %s (задание: %s, смена %s)");
        add(LCLang.CMD_JOB_LIST_EMPTY, "No jobs are loaded.", "Работы не загружены.");
        add(LCLang.CMD_JOB_UNKNOWN, "Unknown job: %s", "Неизвестная работа: %s");
        add(LCLang.CMD_JOB_STATUS_NONE, "%s has no job.", "У игрока %s нет работы.");
        add(LCLang.CMD_JOB_STATUS_ENTRY, "%s: rank %s, xp %s, shifts %s, warnings %s, earned %s, at %s",
                "%s: должность %s, опыт %s, смен %s, предупреждений %s, заработано %s, место: %s");
        add(LCLang.CMD_JOB_STATUS_SHIFT, "On shift: %s — %s", "На смене: %s — %s");
        add(LCLang.CMD_JOB_HIRED, "%s hired as %s.", "%s принят на работу: %s.");
        add(LCLang.CMD_JOB_NOT_HELD, "%s does not hold the job %s.", "У игрока %s нет работы %s.");
        add(LCLang.CMD_JOB_DONE, "Done.", "Готово.");
        add(LCLang.CMD_JOB_FAILED, "Not possible right now (see the message above).", "Сейчас невозможно (см. сообщение выше).");
    }
    // END STAGE6

    /** Job visitors: customers at the desk and people who come to players working in the world. */
    private void stage7() {
        add(LCBlocks.MAILBOX.get().getDescriptionId(), "Wooden Mailbox", "Деревянный почтовый ящик");
        add(LCBlocks.CITY_MAILBOX.get().getDescriptionId(), "City Mailbox", "Городской почтовый ящик");
        add(LCBlocks.PROPERTY_BOARD.get().getDescriptionId(), "Property Board", "Доска недвижимости");
        add(LCItems.HOUSE_KEY.get().getDescriptionId(), "House Key", "Ключ от дома");
        add(DialogueOption.PROPERTY_LISTINGS.translationKey(), "Ask about properties", "Спросить о недвижимости");
        for (dev.livingcities.property.PropertyKind kind : dev.livingcities.property.PropertyKind.values()) {
            add(kind.translationKey(), switch (kind) {
                case HOUSE -> "House";
                case APARTMENT -> "Apartment";
                case BUSINESS -> "Business";
            }, switch (kind) {
                case HOUSE -> "Дом";
                case APARTMENT -> "Квартира";
                case BUSINESS -> "Бизнес";
            });
        }
        add(dev.livingcities.property.Tenure.OWNED.translationKey(), "Owned", "В собственности");
        add(dev.livingcities.property.Tenure.RENTED.translationKey(), "Rented", "Аренда");
        add(dev.livingcities.property.PropertyMapStatus.CITY.translationKey(), "City building", "Городское здание");
        add(dev.livingcities.property.PropertyMapStatus.OCCUPIED.translationKey(), "Citizens live here", "Живут жители");
        add(dev.livingcities.property.PropertyMapStatus.FOR_SALE.translationKey(), "On the market", "В продаже");
        add(dev.livingcities.property.PropertyMapStatus.MINE.translationKey(), "Yours", "Ваше");
        add(dev.livingcities.property.PropertyMapStatus.SHARED.translationKey(), "You live here", "Вы здесь живёте");
        add(dev.livingcities.property.PropertyMapStatus.OTHER_PLAYER.translationKey(), "Another player", "Другой игрок");
        add(dev.livingcities.property.PropertyMapStatus.OPEN_SPACE.translationKey(), "Park, square, parking", "Парк, площадь, парковка");
        add("gui.livingcities.real_estate.cell.floor", "Floor", "Пол");
        add("gui.livingcities.real_estate.cell.wall", "Wall", "Стена");
        add("gui.livingcities.real_estate.cell.door", "Door", "Дверь");
        add("gui.livingcities.real_estate.cell.bed", "Bed", "Кровать");
        add("gui.livingcities.real_estate.cell.furniture", "Furniture", "Мебель");
        add("gui.livingcities.real_estate.cell.window", "Window", "Окно");
        add("gui.livingcities.real_estate.cell.yard", "Yard", "Двор");
        add("gui.livingcities.real_estate.cell.mailbox", "Mailbox", "Почтовый ящик");
        add(LCLang.PROPERTY_LABEL_PLOT, "%s · lot %s", "%s · участок %s");
        add(LCLang.PROPERTY_LABEL_UNIT, "%s %s · lot %s", "%s %s · участок %s");
        add(LCLang.PROPERTY_LABEL_CITY, "%s, %s", "%s, %s");
        add(LCLang.PROPERTY_AGENCY_TITLE, "Real Estate Agency", "Агентство недвижимости");
        add(LCLang.PROPERTY_AGENCY_TITLE_CITY, "Real Estate Agency · %s", "Агентство недвижимости · %s");
        add(LCLang.PROPERTY_TOO_FAR, "Come back to the Real Estate Agency to do that.", "Для этого вернитесь в агентство недвижимости.");
        add(LCLang.PROPERTY_NOT_AVAILABLE, "This property is no longer on the market.", "Эта недвижимость уже не продаётся.");
        add(LCLang.PROPERTY_NO_MONEY, "Not enough money in your bank account (%s needed).", "На банковском счёте недостаточно денег (нужно %s).");
        add(LCLang.PROPERTY_BOUGHT, "You bought %s for %s. The key is in your inventory.", "Вы купили: %s за %s. Ключ — в инвентаре.");
        add(LCLang.PROPERTY_RENTED, "You rented %s. The first day (%s) is paid; rent is charged daily from your bank account.", "Вы сняли: %s. Первый день (%s) оплачен; аренда списывается со счёта каждый день.");
        add(LCLang.PROPERTY_TOAST_BOUGHT, "New home!", "Новое жильё!");
        add(LCLang.PROPERTY_TOAST_RENTED, "Lease signed", "Договор аренды подписан");
        add(LCLang.PROPERTY_TOAST_EVICTED, "Evicted", "Выселение");
        add(LCLang.PROPERTY_NOT_YOURS, "This property is not yours.", "Эта недвижимость вам не принадлежит.");
        add(LCLang.PROPERTY_OFFER_ONLY_OWNED, "Only bought property can be sold.", "Продать можно только купленную недвижимость.");
        add(LCLang.PROPERTY_SOLD_CITY, "%s sold to the city for %s.", "%s: продано городу за %s.");
        add(LCLang.PROPERTY_LEASE_ENDED, "The lease of %s is over. Your belongings are returned to you.", "Аренда закончена: %s. Ваши вещи возвращены.");
        add(LCLang.PROPERTY_MOVED_OUT, "You moved out of %s.", "Вы съехали: %s.");
        add(LCLang.PROPERTY_ROOMMATE_REMOVED, "%s no longer lives in %s.", "%s больше не живёт здесь: %s.");
        add(LCLang.PROPERTY_ROOMMATE_YOU_REMOVED, "You no longer live in %s.", "Вы больше не живёте здесь: %s.");
        add(LCLang.PROPERTY_ROOMMATE_ADDED, "%s now lives with you in %s.", "%s теперь живёт с вами: %s.");
        add(LCLang.PROPERTY_ROOMMATE_YOU_ADDED, "%s invited you to live in %s. You can open its doors and share the rent.", "%s приглашает вас жить вместе: %s. Двери открыты для вас, аренда делится поровну.");
        add(LCLang.PROPERTY_ROOMMATE_ALREADY, "%s already lives here.", "%s уже живёт здесь.");
        add(LCLang.PROPERTY_ROOMMATE_LIMIT, "At most %s roommates.", "Не больше %s соседей.");
        add(LCLang.PROPERTY_PLAYER_OFFLINE, "That player is not online.", "Этого игрока нет в сети.");
        add(LCLang.PROPERTY_KEY_MADE, "Key copy made (%s).", "Дубликат ключа готов (%s).");
        add(LCLang.PROPERTY_LOCKS_CHANGED, "Locks of %s changed. Old keys no longer work; here is your new key.", "Замки заменены: %s. Старые ключи больше не подходят; вот ваш новый ключ.");
        add(LCLang.PROPERTY_NO_DEBT, "There is no unpaid rent.", "Неоплаченной аренды нет.");
        add(LCLang.PROPERTY_DEBT_PAID, "Unpaid rent paid: %s.", "Долг по аренде погашен: %s.");
        add(LCLang.PROPERTY_INVALID_PRICE, "Enter a valid price.", "Введите правильную цену.");
        add(LCLang.PROPERTY_OFFER_SENT, "Offer sent to %s: %s for %s.", "Предложение отправлено игроку %s: %s за %s.");
        add(LCLang.PROPERTY_OFFER_RECEIVED, "%s offers to sell you %s for %s. Answer in the window or at the agency (My property).", "%s предлагает вам купить: %s за %s. Ответьте в окне или в агентстве («Моя недвижимость»).");
        add(LCLang.PROPERTY_OFFER_CANCELLED, "Offer cancelled.", "Предложение отменено.");
        add(LCLang.PROPERTY_OFFER_WITHDRAWN, "%s withdrew the offer for %s.", "%s отзывает предложение: %s.");
        add(LCLang.PROPERTY_OFFER_GONE, "This offer is no longer valid.", "Это предложение уже недействительно.");
        add(LCLang.PROPERTY_SELLER_OFFLINE, "The seller must be online to complete the sale.", "Для сделки продавец должен быть в сети.");
        add(LCLang.PROPERTY_SALE_DONE_BUYER, "You bought %s from %s for %s. The key is in your inventory.", "Вы купили: %s у игрока %s за %s. Ключ — в инвентаре.");
        add(LCLang.PROPERTY_SALE_DONE_SELLER, "%s bought %s from you. %s is credited to your bank account.", "%s покупает у вас: %s. На счёт зачислено %s.");
        add(LCLang.PROPERTY_OFFER_DECLINED_SELF, "Offer declined.", "Предложение отклонено.");
        add(LCLang.PROPERTY_OFFER_DECLINED, "%s declined your offer for %s.", "%s отклоняет ваше предложение: %s.");
        add(LCLang.PROPERTY_RENT_PAID, "Rent for %s: %s paid for %s day(s).", "Аренда (%s): оплачено %s за дней: %s.");
        add(LCLang.PROPERTY_RENT_OVERDUE, "Unpaid rent for %s: %s. Pay it at the agency or deposit money, otherwise eviction in %s day(s).", "Неоплаченная аренда (%s): %s. Оплатите в агентстве или пополните счёт, иначе выселение через дней: %s.");
        add(LCLang.PROPERTY_EVICTED, "Evicted from %s for unpaid rent.", "Выселение за неуплату аренды: %s.");
        add(LCLang.PROPERTY_BELONGINGS, "Belongings from %s returned: %s item(s).", "Вещи возвращены (%s): предметов — %s.");
        add(LCLang.PROPERTY_BELONGINGS_LOGIN, "While you were away, %s item(s) from your former home were returned to you.", "Пока вас не было, вам вернули вещи из прежнего жилья: предметов — %s.");
        add(LCLang.PROPERTY_MAILBOX_NO_HOME, "This mailbox does not belong to any home.", "Этот почтовый ящик не относится ни к одному жилью.");
        add(LCLang.PROPERTY_MAILBOX_LOCKED, "The mailbox of %s is locked.", "Почтовый ящик заперт (владелец: %s).");
        add(LCLang.PROPERTY_MAILBOX_TITLE, "Mailbox · %s", "Почтовый ящик · %s");
        add(LCLang.PROPERTY_MAILBOX_TOOLTIP, "Every home has one. Only its residents can open it; parcels arrive here.", "Есть у каждого дома. Открыть могут только жильцы; сюда приходят посылки.");
        add(LCLang.PROPERTY_BOARD_TOOLTIP, "Right-click to buy, rent or sell property", "ПКМ — купить, снять или продать недвижимость");
        add(LCLang.PROPERTY_KEY_BLANK, "A blank key. Keys are made at the Real Estate Agency.", "Заготовка ключа. Ключи делают в агентстве недвижимости.");
        add(LCLang.PROPERTY_KEY_FOR, "Opens: %s", "Открывает: %s");
        add(LCLang.PROPERTY_KEY_LOCK, "Lock version %s", "Версия замка %s");
        add(LCLang.PROPERTY_KEY_HINT, "Right-click to see your property. Give copies to friends.", "ПКМ — ваша недвижимость. Дубликаты можно дать друзьям.");
        add(LCLang.PROPERTY_PROTECTED_PRIVATE, "This is private property of %s.", "Это частная собственность (владелец: %s).");
        add(LCLang.PROPERTY_PROTECTED_CITY, "City buildings are protected.", "Городские здания защищены.");
        add(LCLang.PROPERTY_TAB_LISTINGS, "On the market", "В продаже");
        add(LCLang.PROPERTY_TAB_MINE, "My property", "Моя недвижимость");
        add(LCLang.PROPERTY_TAB_MINE_OFFERS, "My property (%s)", "Моя недвижимость (%s)");
        add(LCLang.PROPERTY_TAB_MAP, "City map", "Карта города");
        add(LCLang.PROPERTY_BALANCE, "Bank: %s", "Счёт: %s");
        add(LCLang.PROPERTY_FILTER_KIND, "Type: %s", "Тип: %s");
        add(LCLang.PROPERTY_FILTER_DISTRICT, "Area: %s", "Район: %s");
        add(LCLang.PROPERTY_FILTER_SORT, "Sort: %s", "Сорт.: %s");
        add(LCLang.PROPERTY_FILTER_PRICE, "Up to: %s", "До: %s");
        add(LCLang.PROPERTY_FILTER_ALL, "all", "все");
        add(LCLang.PROPERTY_FILTER_ANY, "any", "любая");
        add(LCLang.PROPERTY_SORT_CHEAP, "cheapest", "дешевле");
        add(LCLang.PROPERTY_SORT_EXPENSIVE, "priciest", "дороже");
        add(LCLang.PROPERTY_SORT_NEAR, "nearest", "ближе");
        add(LCLang.PROPERTY_SORT_LARGE, "largest", "больше");
        add(LCLang.PROPERTY_SHOWING, "Shown: %s of %s", "Показано: %s из %s");
        add(LCLang.PROPERTY_LIST_EMPTY, "Nothing matches the filters.", "Ничего не подходит под фильтры.");
        add(LCLang.PROPERTY_NO_CITY, "No city here. Open the agency inside a city.", "Здесь нет города. Откройте агентство в городе.");
        add(LCLang.PROPERTY_ROW_PRICE, "%s · %s/day", "%s · %s/день");
        add(LCLang.PROPERTY_KIND_DISTRICT, "%s · %s", "%s · %s");
        add(LCLang.PROPERTY_SIZE, "Area: %s m²", "Площадь: %s м²");
        add(LCLang.PROPERTY_SIZE_BEDS, "Area: %s m², beds: %s", "Площадь: %s м², кроватей: %s");
        add(LCLang.PROPERTY_FLOORS, "Floors: %s", "Этажей: %s");
        add(LCLang.PROPERTY_ON_FLOOR, "Floor: %s", "Этаж: %s");
        add(LCLang.PROPERTY_BEDS, "Beds: %s", "Кроватей: %s");
        add(LCLang.PROPERTY_DISTANCE, "Distance: %s m", "Расстояние: %s м");
        add(LCLang.PROPERTY_PRICE, "Price: %s", "Цена: %s");
        add(LCLang.PROPERTY_DAILY_RENT, "Rent: %s per day", "Аренда: %s в день");
        add(LCLang.PROPERTY_AGENCY_HINT, "Buying, renting and selling to the city happen at a Real Estate Agency.", "Покупка, аренда и продажа городу — только в агентстве недвижимости.");
        add(LCLang.PROPERTY_BUY, "Buy", "Купить");
        add(LCLang.PROPERTY_RENT, "Rent", "Снять");
        add(LCLang.PROPERTY_WAY, "Route", "Маршрут");
        add(LCLang.PROPERTY_PLAN_FLOOR, "Floor %s/%s", "Этаж %s/%s");
        add(LCLang.PROPERTY_PLAN_LOADING, "Loading plan…", "Загрузка плана…");
        add(LCLang.PROPERTY_PLAN_RECORDS, "from records", "по документам");
        add(LCLang.PROPERTY_MINE_EMPTY, "You don't own or rent anything yet.", "У вас пока нет ни своей, ни съёмной недвижимости.");
        add(LCLang.PROPERTY_ROW_OFFER, "Offer from %s", "Предложение от %s");
        add(LCLang.PROPERTY_ROOMMATE_OF, "Roommate of %s", "Сосед игрока %s");
        add(LCLang.PROPERTY_SELL_BACK, "The city buys it back for %s", "Город выкупит за %s");
        add(LCLang.PROPERTY_RENT_SHARE, "Rent: %s per day, your share: %s", "Аренда: %s в день, ваша доля: %s");
        add(LCLang.PROPERTY_DEBT, "Unpaid rent: %s", "Долг по аренде: %s");
        add(LCLang.PROPERTY_DEBT_EVICT, "Unpaid rent: %s — eviction in %s day(s)", "Долг по аренде: %s — выселение через дней: %s");
        add(LCLang.PROPERTY_ROOMMATES, "Roommates: %s", "Соседи: %s");
        add(LCLang.PROPERTY_ROOMMATES_NONE, "Roommates: none", "Соседей нет");
        add(LCLang.PROPERTY_LOCK, "Lock version: %s", "Версия замка: %s");
        add(LCLang.PROPERTY_MAIL, "Items in the mailbox: %s", "Предметов в почтовом ящике: %s");
        add(LCLang.PROPERTY_OFFER_PENDING, "Offered to %s for %s", "Предложено игроку %s за %s");
        add(LCLang.PROPERTY_OFFER_DETAILS, "%s offers you this property for %s.", "%s предлагает вам эту недвижимость за %s.");
        add(LCLang.PROPERTY_OFFER_HINT, "The money is paid from your bank account. The seller must be online.", "Деньги списываются с банковского счёта. Продавец должен быть в сети.");
        add(LCLang.PROPERTY_ACCEPT, "Buy", "Купить");
        add(LCLang.PROPERTY_DECLINE, "Decline", "Отказаться");
        add(LCLang.PROPERTY_MOVE_OUT, "Move out", "Съехать");
        add(LCLang.PROPERTY_PAY_DEBT, "Pay debt", "Оплатить долг");
        add(LCLang.PROPERTY_MAKE_KEY, "Key copy", "Дубликат");
        add(LCLang.PROPERTY_CHANGE_LOCKS, "New locks", "Сменить замки");
        add(LCLang.PROPERTY_PLAYER, "Player: %s", "Игрок: %s");
        add(LCLang.PROPERTY_NO_PLAYERS, "No players", "Нет игроков");
        add(LCLang.PROPERTY_ADD_ROOMMATE, "Add roommate", "Подселить");
        add(LCLang.PROPERTY_REMOVE_ROOMMATE, "Remove", "Выселить");
        add(LCLang.PROPERTY_PRICE_HINT, "Price", "Цена");
        add(LCLang.PROPERTY_OFFER, "Offer to the player", "Предложить игроку");
        add(LCLang.PROPERTY_CANCEL_OFFER, "Cancel the offer", "Отменить предложение");
        add(LCLang.PROPERTY_SELL_CITY, "Sell to the city", "Продать городу");
        add(LCLang.PROPERTY_END_LEASE, "End the lease", "Расторгнуть аренду");
        add(LCLang.PROPERTY_MAP_FOR_SALE, "On the market: %s", "В продаже: %s");
        add(LCLang.PROPERTY_MAP_OWNERS, "Players: %s", "Игроки: %s");
        add(LCLang.PROPERTY_MAP_YOU, "You", "Вы");
        add(LCLang.PROPERTY_OFFER_TITLE, "Property offer", "Предложение о продаже");
        add(LCLang.PROPERTY_OFFER_QUESTION, "%s offers to sell you %s for %s. The money is paid from your bank account. Buy it?", "%s предлагает купить: %s за %s. Деньги спишутся с банковского счёта. Купить?");
        add(LCLang.CMD_PROPERTY_LIST_EMPTY, "%s has no property.", "У игрока %s нет недвижимости.");
        add(LCLang.CMD_PROPERTY_LIST_ENTRY, "%s — %s (%s), debt %s", "%s — %s (%s), долг %s");
        add(LCLang.CMD_PROPERTY_NONE_HERE, "No property here. Stand inside a house, an apartment or a business.", "Здесь нет недвижимости. Встаньте внутри дома, квартиры или бизнеса.");
        add(LCLang.CMD_PROPERTY_INFO, "%s: %s (%s, %s), %s m², price %s, rent %s/day", "%s: %s (%s, %s), %s м², цена %s, аренда %s/день");
        add(LCLang.CMD_PROPERTY_FREE, "Nobody holds it: it is on the market.", "Ни у кого нет: продаётся.");
        add(LCLang.CMD_PROPERTY_CITIZENS, "Citizens live here; it is not on the market.", "Здесь живут жители, не продаётся.");
        add(LCLang.CMD_PROPERTY_OWNER, "Holder: %s (%s), roommates: %s, debt %s, lock %s", "Владелец: %s (%s), соседи: %s, долг %s, замок %s");
        add(LCLang.CMD_PROPERTY_NOT_RENTED, "This property is not rented by a player.", "Эту недвижимость не арендует игрок.");
        add(LCLang.CMD_PROPERTY_RELEASED, "%s is back on the market.", "%s: снова в продаже.");
        add(LCLang.CMD_PROPERTY_DAYS, "Rent processed as if %s day(s) passed.", "Аренда начислена так, будто прошло дней: %s.");
        add(LCLang.CMD_PROPERTY_MAIL_SENT, "A letter is in your mailbox.", "В вашем почтовом ящике письмо.");
        add(LCLang.CMD_PROPERTY_MAIL_FULL, "The mailbox is full.", "Почтовый ящик полон.");
    }

    private void visitors() {
        add(LCLang.JOB_DESK_REPORT_PROMPT, "A citizen reports: %s. What do you do?", "Житель сообщает: %s. Как вы поступите?");
        add(LCLang.JOB_VISITOR_HEADER, "%s: %s", "%s: %s");
        add(LCLang.JOB_VISITOR_QUOTE, "“%s”", "«%s»");
        add(LCLang.JOB_VISITOR_PATIENCE, "Patience: %s s", "Терпение: %s с");
        add(LCLang.JOB_VISITOR_ARRIVED, "%s is waiting to be served: press %s or right-click them",
                "Обслуживания ждёт: %s — нажмите %s или ПКМ по жителю");
        add(LCLang.JOB_VISITOR_WANTS_TALK, "%s wants to talk to you: right-click them", "С вами хочет поговорить: %s — ПКМ по жителю");
        add(LCLang.JOB_VISITOR_TIP, "Tip: +%s (%s)", "Чаевые: +%s (%s)");
        add(LCLang.JOB_VISITOR_LEFT, "%s leaves without being served.", "Не дождавшись обслуживания, уходит: %s.");
        add(LCLang.JOB_VISITOR_SOLD, "Sold: %s × %s, +%s", "Продано: %s × %s, +%s");
        add(LCLang.JOB_VISITOR_NOT_ENOUGH, "Not enough produce: %s × %s needed. Harvest more and come back.",
                "Не хватает урожая: нужно %s × %s. Соберите ещё и вернитесь.");
        add(LCLang.JOB_VISITOR_MESS, "Litter to clean up nearby: %s", "Мусора рядом прибавилось: %s");
        add(LCLang.JOB_VISITOR_SUPPLY_LEFT, "The supplier left the material for you: %s × %s", "Поставщик оставляет вам материал: %s × %s");
        add(LCLang.JOB_VISITOR_BUSY, "Finish the current request first.", "Сначала закончите текущее обращение.");
        add(LCLang.JOB_VISITOR_DELIVERED, "Parcel handed over: %s", "Посылка вручена: %s");
        add(LCLang.JOB_STATUS_VISITOR_COMING, "On the way to you: %s · served: %s", "К вам идёт: %s · обслужено: %s");
        add(LCLang.JOB_STATUS_VISITOR_READY, "%s is waiting: press %s · in the queue: %s", "Ждёт: %s — нажмите %s · в очереди: %s");
        add(LCLang.JOB_STATUS_NO_VISITORS, "Waiting for visitors · served: %s", "Ожидание посетителей · обслужено: %s");
        add(LCLang.JOB_STATUS_VISITOR_TALK, "%s · %s wants to talk (right-click)", "%s · Хочет поговорить: %s (ПКМ)");
        add(LCLang.CMD_JOB_VISITOR, "A visitor is on the way.", "Посетитель уже в пути.");
        add(LCLang.CMD_CITY_PEDESTRIANS, "Passers-by in the world: %s", "Прохожих в мире: %s");

        role("customer", "Customer", "Покупатель");
        role("guest", "Guest", "Посетитель");
        role("client", "Client", "Клиент");
        role("student", "Student", "Ученик");
        role("patient", "Patient", "Пациент");
        role("reporter", "Citizen", "Заявитель");
        role("requester", "Citizen", "Житель");
        role("supplier", "Supplier", "Поставщик");
        role("buyer", "Buyer", "Покупатель");
        role("recipient", "Recipient", "Получатель");

        visitorLines("customer", "greet",
                "Hello! I'd like to pay for these, please.", "Здравствуйте! Можно рассчитаться?",
                "Good day! Here are my purchases.", "Добрый день! Вот мои покупки.",
                "Hi! Just these, please.", "Привет! Пробейте, пожалуйста, вот это.");
        visitorLines("customer", "thanks",
                "Thank you, have a nice day!", "Спасибо, хорошего дня!",
                "Perfect, thanks!", "Отлично, спасибо!");
        visitorLines("customer", "wrong",
                "Hm, the change doesn't look right…", "Хм, сдача какая-то не та…",
                "Are you sure? Well, never mind.", "Вы уверены? Ну ладно, пусть так.");

        visitorLines("guest", "greet",
                "Hello! It smells wonderful here. Can I order?", "Здравствуйте! Как вкусно пахнет! Можно заказать?",
                "Good day! One portion, please.", "Добрый день! Одну порцию, пожалуйста.",
                "I'm so hungry. Can you cook something?", "Ужасно хочется есть. Приготовите что-нибудь?");
        visitorLines("guest", "thanks",
                "Delicious! Time to sit down and eat.", "Вкуснятина! Пойду присяду и поем.",
                "Smells wonderful, thank you!", "Пахнет чудесно, спасибо!");
        visitorLines("guest", "wrong",
                "That's not quite my order…", "Это не совсем мой заказ…",
                "Hmm, it tastes strange. Oh well.", "Хм, вкус странный. Ну ладно.");

        visitorLines("client", "greet",
                "Hello! Please count this and put it into my account.", "Здравствуйте! Пересчитайте, пожалуйста, и зачислите на счёт.",
                "Good day, a deposit, please.", "Добрый день, хочу внести деньги.",
                "Here are my savings, count them carefully!", "Вот мои сбережения, посчитайте внимательно!");
        visitorLines("client", "thanks",
                "Everything is right, thank you!", "Всё верно, спасибо!",
                "Great, see you next time!", "Отлично, до встречи!");
        visitorLines("client", "wrong",
                "The sum doesn't add up! Please be more careful.", "Сумма не сходится! Будьте внимательнее.",
                "Strange, my count is different…", "Странно, по моим подсчётам выходит иначе…");

        visitorLines("student", "greet",
                "Teacher, may I ask a question?", "Учитель, можно вопрос?",
                "This problem is too hard for me…", "Не получается решить задачку…",
                "Can you check my answer?", "Проверите мой ответ?");
        visitorLines("student", "thanks",
                "Now it's clear! Thank you!", "Теперь понятно! Спасибо!",
                "Cool, now I get it!", "Здорово, теперь ясно!");
        visitorLines("student", "wrong",
                "Hmm, the textbook says otherwise…", "Хм, а в учебнике по-другому…",
                "Really? I'll ask at home.", "Точно? Спрошу дома.");

        visitorLines("patient", "greet",
                "Doctor, I feel unwell…", "Доктор, мне нехорошо…",
                "Hello, could you examine me, please?", "Здравствуйте, осмотрите меня, пожалуйста.",
                "Ouch… something is wrong with me.", "Ой… что-то со мной не так.");
        visitorLines("patient", "thanks",
                "Thank you, doctor! It's better already.", "Спасибо, доктор! Уже легче.",
                "You are a lifesaver!", "Вы меня спасли!");
        visitorLines("patient", "wrong",
                "That doesn't help at all…", "Совсем не помогает…",
                "Maybe another doctor can help…", "Может, другой врач поможет…");

        visitorLines("reporter", "greet",
                "Officer! Something is going on here, listen!", "Офицер! Тут такое творится, послушайте!",
                "Excuse me, the police are needed!", "Простите, нужна полиция!",
                "Officer, a moment, please!", "Офицер, можно вас на минутку?");
        visitorLines("reporter", "thanks",
                "Thank you, officer! Now it's calmer.", "Спасибо, офицер! Теперь спокойнее.",
                "That's the right thing to do.", "Вот это правильно.");
        visitorLines("reporter", "wrong",
                "Is that all you can do?", "И это всё, что вы можете?",
                "Hm… that's not very serious.", "Хм… как-то несерьёзно.");

        visitorLines("requester", "greet",
                "Excuse me, somebody made a mess here!", "Простите, тут намусорили!",
                "Could you clean up here? There's litter all around.", "Уберёте здесь? Кругом мусор.",
                "Look at this mess right next to me!", "Посмотрите, какой беспорядок прямо здесь!");
        visitorLines("requester", "thanks",
                "Thank you! A clean street is so much nicer.", "Спасибо! Чистая улица — совсем другое дело.",
                "Thanks for your work!", "Спасибо за вашу работу!");

        visitorLines("supplier", "greet",
                "Delivery for the site! Take the material.", "Доставка на стройку! Принимайте материал.",
                "Here's the material for your order.", "Вот материал по заявке.",
                "The material is here, where to unload?", "Материал приехал, куда выгружать?");
        visitorLines("supplier", "thanks",
                "All done. Good luck with the building!", "Готово. Удачи на стройке!",
                "Have a good shift!", "Хорошей смены!");

        visitorLines("buyer", "greet",
                "Hello! Do you have %s × %s? I'd like to buy some.", "Здравствуйте! Найдётся %s × %s? Хочу купить.",
                "Fresh harvest? I need %s × %s.", "Свежий урожай? Мне нужно %s × %s.");
        visitorLines("buyer", "thanks",
                "Lovely produce, thank you!", "Прекрасный урожай, спасибо!",
                "Straight from the field, the best!", "Прямо с грядки — лучше не бывает!");
        visitorLines("buyer", "need",
                "No rush, I'll wait: I need %s × %s.", "Не спешите, подожду: мне нужно %s × %s.");

        visitorLines("recipient", "greet",
                "Oh, is that for me?", "О, это мне?",
                "Finally, my parcel!", "Наконец-то моя посылка!",
                "Here comes the courier!", "А вот и курьер!");
        visitorLines("recipient", "thanks",
                "Thank you, have a good route!", "Спасибо, лёгкой дороги!",
                "Thanks! Right on time.", "Спасибо! Как раз вовремя.");

        visitorLines("any", "impatient",
                "I can't wait any longer. Goodbye.", "Больше ждать не могу. До свидания.",
                "This is taking too long… I'm off.", "Слишком долго… Пойду-ка отсюда.");
        visitorLines("any", "queue",
                "I'm in the queue, I'll wait.", "Я в очереди, подожду.",
                "No rush, I'm after them.", "Не спешите, я за ними.");
    }

    private void role(String kind, String en, String ru) {
        add(LCLang.jobVisitorRole(kind), en, ru);
    }

    /** Lines of one visitor moment, given as English/Russian pairs. */
    private void visitorLines(String kind, String moment, String... pairs) {
        for (int i = 0; i * 2 + 1 < pairs.length; i++) {
            add(LCLang.jobVisitorLine(kind, moment, i), pairs[i * 2], pairs[i * 2 + 1]);
        }
    }

    private void section(String path, String en, String ru, String enTooltip, String ruTooltip) {
        value(path, en, ru, enTooltip, ruTooltip);
    }

    private void value(String path, String en, String ru, String enTooltip, String ruTooltip) {
        String key = LCConfigBuilder.KEY_PREFIX + path;
        add(key, en, ru);
        add(key + ".tooltip", enTooltip, ruTooltip);
    }

    private void add(String key, String en, String ru) {
        if (entries.putIfAbsent(key, new Entry(en, ru)) != null) {
            throw new IllegalStateException("Duplicate translation key: " + key);
        }
    }
}
