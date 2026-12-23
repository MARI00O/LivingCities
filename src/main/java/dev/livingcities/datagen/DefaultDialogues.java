package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.DialogueTopic;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.dialogue.DialogueCondition;
import dev.livingcities.dialogue.DialogueContext;
import dev.livingcities.dialogue.DialogueEffect;
import dev.livingcities.dialogue.DialogueEntry;
import dev.livingcities.dialogue.DialogueSet;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.social.Relationship;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The built-in dialogue files ({@code data/livingcities/livingcities/dialogue/*.json}) together with the English
 * and Russian text of every line. Lines are keyed {@code dialogue.livingcities.<context>.<variant>.<index>}; the
 * "Talk" context also reuses the older {@link DialogueTopic} lines.
 * <p>
 * Line arguments: {@code %1$s} player, {@code %2$s} citizen, {@code %3$s}… context extras (see
 * {@link DialogueContext}). Russian lines use the polite "вы" with strangers and "ты" with friends.
 */
public final class DefaultDialogues {
    /** One translated line. */
    public record Text(String key, String en, String ru) {
    }

    private record Group(String file, DialogueEntry entry, List<Text> texts) {
    }

    private static final List<Group> GROUPS = build();

    private DefaultDialogues() {
    }

    public static void bootstrap(BootstrapContext<DialogueSet> context) {
        Map<String, List<DialogueEntry>> files = new LinkedHashMap<>();
        for (Group group : GROUPS) {
            files.computeIfAbsent(group.file(), f -> new ArrayList<>()).add(group.entry());
        }
        files.forEach((file, entries) -> context.register(
                ResourceKey.create(LCDatapackRegistries.DIALOGUE, LivingCities.id(file)), new DialogueSet(entries)));
    }

    /** Every new line with its translations (the reused {@link DialogueTopic} lines are not included). */
    public static List<Text> texts() {
        List<Text> texts = new ArrayList<>();
        GROUPS.forEach(group -> texts.addAll(group.texts()));
        return Collections.unmodifiableList(texts);
    }

    /** Every line key used by the built-in files. */
    public static List<String> allKeys() {
        List<String> keys = new ArrayList<>();
        GROUPS.forEach(group -> keys.addAll(group.entry().lines()));
        return keys;
    }

    // ------------------------------------------------------------------------------------------------- content

    private static List<Group> build() {
        Builder b = new Builder();
        greetings(b);
        smallTalk(b);
        directions(b);
        help(b);
        gifts(b);
        romance(b);
        walks(b);
        quests(b);
        crime(b);
        jobs(b);
        farewells(b);
        family(b);
        return b.finish();
    }

    private static void greetings(Builder b) {
        b.file("greetings");
        b.entry(DialogueContext.GREETING, "stranger").when(relMax(Relationship.STRANGER))
                .line("Hello. Can I help you?", "Здравствуйте. Чем могу помочь?")
                .line("Oh — hello there, stranger.", "О, здравствуйте. Мы, кажется, не знакомы.")
                .line("Good day to you.", "Добрый день.")
                .line("Hm? Were you looking for me?", "Хм? Вы меня искали?");
        b.entry(DialogueContext.GREETING, "acquaintance").when(rel(Relationship.ACQUAINTANCE, Relationship.ACQUAINTANCE))
                .line("Ah, %1$s, right? Hello again.", "А, %1$s, верно? Снова здравствуйте.")
                .line("Hi, %1$s. How are things?", "Привет, %1$s. Как дела?")
                .line("Good to see a familiar face.", "Приятно увидеть знакомое лицо.");
        b.entry(DialogueContext.GREETING, "friend").weight(2.0F).when(rel(Relationship.FRIEND, Relationship.FRIEND))
                .line("%1$s! There you are.", "%1$s! Вот и ты.")
                .line("Hey, friend! What's new?", "Привет, друг! Что нового?")
                .line("I was hoping I'd run into you, %1$s.", "Как хорошо, что мы встретились, %1$s.");
        b.entry(DialogueContext.GREETING, "close_friend").weight(2.0F).when(rel(Relationship.CLOSE_FRIEND, Relationship.CLOSE_FRIEND))
                .line("%1$s! You just made my day better.", "%1$s! С тобой день сразу стал лучше.")
                .line("My favourite person in town! Hi!", "Мой любимый человек в городе! Привет!")
                .line("Come here, you! How have you been?", "Иди сюда! Как ты поживаешь?");
        b.entry(DialogueContext.GREETING, "partner").weight(3.0F).when(relMin(Relationship.PARTNER))
                .line("Hi, love. I missed you.", "Привет, любовь моя. Я скучаю.")
                .line("There you are, %1$s! I was thinking about you.", "Вот и ты, %1$s! А я как раз о тебе думаю.")
                .line("My day just got so much brighter.", "Мой день стал намного светлее.");
        b.entry(DialogueContext.GREETING, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Hi! Do you want to play?", "Привет! Хочешь поиграть?")
                .line("Whoa, are you an adventurer?", "Ого, ты что, искатель приключений?")
                .line("Hello! I'm %2$s. Who are you?", "Привет! Я %2$s. А ты кто?");
        b.entry(DialogueContext.GREETING, "elder").weight(2.0F).when(age(AgeGroup.ELDER))
                .line("Ah, young one. Good day to you.", "А, молодёжь! Доброго вам дня.")
                .line("Speak up, my hearing isn't what it used to be.", "Говорите погромче, слух у меня уже не тот.")
                .line("Hello, hello. Sit with me a moment.", "Здравствуйте, здравствуйте. Посидите со мной минутку.");
        b.entry(DialogueContext.GREETING, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY), relMax(Relationship.ACQUAINTANCE))
                .line("What now?", "Ну что ещё?")
                .line("Make it quick.", "Только побыстрее.")
                .line("If you're selling something, I'm not buying.", "Если вы что-то продаёте — мне не нужно.");
        b.entry(DialogueContext.GREETING, "shy").weight(2.0F).when(traits(PersonalityTrait.SHY), relMax(Relationship.ACQUAINTANCE))
                .line("Oh! Um… hello.", "Ой! Эм… здравствуйте.")
                .line("H-hi. Did you need something?", "З-здравствуйте. Вам что-то нужно?");
        b.entry(DialogueContext.GREETING, "cheerful").weight(2.0F).when(traits(PersonalityTrait.CHEERFUL, PersonalityTrait.FRIENDLY))
                .line("Hello, hello! Isn't it a wonderful day?", "Привет-привет! Чудесный денёк, правда?")
                .line("Hi there! You look like you need a smile.", "Привет! Кажется, вам не помешает улыбка.");
        b.entry(DialogueContext.GREETING, "bad_mood").weight(3.0F).when(mood(null, 25))
                .line("Sorry, I'm not having a good day.", "Простите, у меня сегодня неудачный день.")
                .line("Oh. Hi. Everything's just… fine.", "А. Привет. Всё просто… нормально.")
                .line("I could really use some good news.", "Мне бы сейчас хоть одну хорошую новость.");
        b.entry(DialogueContext.GREETING, "great_mood").weight(2.0F).when(mood(80, null))
                .line("What a day! Hi!", "Какой день! Привет!")
                .line("I'm in such a good mood, ask me anything!", "У меня такое хорошее настроение — спрашивайте что угодно!");
        b.entry(DialogueContext.GREETING, "morning").when(hour(5.0D, 10.0D))
                .line("Good morning!", "Доброе утро!")
                .line("Morning. I haven't even had my coffee yet.", "Утро. А кофе ещё даже не выпит.");
        b.entry(DialogueContext.GREETING, "evening").when(hour(18.0D, 23.0D))
                .line("Good evening, %1$s.", "Добрый вечер, %1$s.")
                .line("Evening already? Where did the day go?", "Уже вечер? Куда делся день?");
        b.entry(DialogueContext.GREETING, "rain").weight(1.5F).when(raining(true))
                .line("Terrible weather, isn't it?", "Ужасная погода, правда?")
                .line("I should have brought an umbrella.", "Надо было взять зонтик.");
        b.entry(DialogueContext.GREETING, "police").weight(4.0F).when(occupation(Occupation.POLICE))
                .line("Officer %2$s. Everything in order here?", "Офицер %2$s. Здесь всё в порядке?")
                .line("Stay safe out there, citizen.", "Берегите себя, гражданин.");
        b.entry(DialogueContext.GREETING, "shopkeeper").weight(3.0F).when(occupation(Occupation.SHOPKEEPER), activity(CitizenActivity.WORKING))
                .line("Welcome to my shop! Looking for anything special?", "Добро пожаловать в мой магазин! Ищете что-то особенное?")
                .line("Hello! Everything on the counter is for sale.", "Здравствуйте! Всё на прилавке — на продажу.");
        b.entry(DialogueContext.GREETING, "bad_reputation").weight(4.0F).when(reputation(null, -50))
                .line("I know who you are. Keep your hands where I can see them.", "Я знаю, кто вы. Держите руки на виду.")
                .line("People in town talk about you, you know.", "Знаете, о вас в городе всякое говорят.");
        b.entry(DialogueContext.GREETING, "good_reputation").weight(3.0F).when(reputation(200, null))
                .line("Is that %1$s? Everyone says you're a great help!", "Неужели это %1$s? Все говорят, что вы очень помогаете людям!")
                .line("It's an honour! The whole town knows your name.", "Какая честь! Весь город знает ваше имя.");
    }

    private static void smallTalk(Builder b) {
        b.file("small_talk");
        b.entry(DialogueContext.TALK, "hello").topic(DialogueTopic.HELLO);
        b.entry(DialogueContext.TALK, "working").weight(3.0F).when(activity(CitizenActivity.WORKING)).topic(DialogueTopic.WORKING);
        b.entry(DialogueContext.TALK, "shopkeeper").weight(4.0F)
                .when(activity(CitizenActivity.WORKING), occupation(Occupation.SHOPKEEPER)).topic(DialogueTopic.SHOPKEEPER);
        b.entry(DialogueContext.TALK, "commuting").weight(3.0F).when(activity(CitizenActivity.COMMUTING)).topic(DialogueTopic.COMMUTING);
        b.entry(DialogueContext.TALK, "lunch").weight(3.0F).when(activity(CitizenActivity.LUNCH)).topic(DialogueTopic.LUNCH);
        b.entry(DialogueContext.TALK, "shopping").weight(3.0F).when(activity(CitizenActivity.SHOPPING)).topic(DialogueTopic.SHOPPING);
        b.entry(DialogueContext.TALK, "banking").weight(3.0F).when(activity(CitizenActivity.BANKING)).topic(DialogueTopic.BANKING);
        b.entry(DialogueContext.TALK, "walking").weight(3.0F).when(activity(CitizenActivity.WALKING)).topic(DialogueTopic.WALKING);
        b.entry(DialogueContext.TALK, "resting").weight(3.0F).when(activity(CitizenActivity.RESTING)).topic(DialogueTopic.RESTING);
        b.entry(DialogueContext.TALK, "going_home").weight(3.0F).when(activity(CitizenActivity.GOING_HOME)).topic(DialogueTopic.GOING_HOME);
        b.entry(DialogueContext.TALK, "at_home").weight(3.0F).when(activity(CitizenActivity.AT_HOME)).topic(DialogueTopic.AT_HOME);
        b.entry(DialogueContext.TALK, "night").weight(2.0F).when(hour(22.0D, 5.0D)).topic(DialogueTopic.NIGHT);
        b.entry(DialogueContext.TALK, "child_topic").weight(3.0F).when(age(AgeGroup.CHILD)).topic(DialogueTopic.CHILD);
        b.entry(DialogueContext.TALK, "elder_topic").weight(2.0F).when(age(AgeGroup.ELDER)).topic(DialogueTopic.ELDER);
        b.entry(DialogueContext.TALK, "mood_bad").weight(3.0F).when(mood(null, 25)).topic(DialogueTopic.MOOD_BAD);
        b.entry(DialogueContext.TALK, "mood_great").weight(2.0F).when(mood(80, null)).topic(DialogueTopic.MOOD_GREAT);
        b.entry(DialogueContext.TALK, "shy_topic").weight(2.0F).when(traits(PersonalityTrait.SHY)).topic(DialogueTopic.SHY);
        b.entry(DialogueContext.TALK, "grumpy_topic").weight(2.0F).when(traits(PersonalityTrait.GRUMPY)).topic(DialogueTopic.GRUMPY);
        b.entry(DialogueContext.TALK, "cheerful_topic").weight(2.0F).when(traits(PersonalityTrait.CHEERFUL)).topic(DialogueTopic.CHEERFUL);
        b.entry(DialogueContext.TALK, "curious_topic").weight(2.0F).when(traits(PersonalityTrait.CURIOUS)).topic(DialogueTopic.CURIOUS);
        b.entry(DialogueContext.TALK, "weekend").weight(2.0F).when(weekend(true)).topic(DialogueTopic.WEEKEND);

        b.entry(DialogueContext.TALK, "friend").weight(3.0F).when(rel(Relationship.FRIEND, Relationship.FRIEND))
                .line("You know, I'm glad we became friends, %1$s.", "Знаешь, как здорово, что мы подружились, %1$s.")
                .line("Got any good stories? I love hearing about your adventures.", "Расскажешь что-нибудь? Обожаю слушать о твоих приключениях.")
                .line("If you ever need anything, just ask.", "Если что-то понадобится — просто скажи.")
                .line("We should grab lunch sometime.", "Надо бы как-нибудь вместе пообедать.");
        b.entry(DialogueContext.TALK, "close_friend").weight(3.0F).when(rel(Relationship.CLOSE_FRIEND, Relationship.CLOSE_FRIEND))
                .line("Honestly, %1$s, you're one of the best people I know.", "Честно, %1$s, ты один из лучших людей, кого я знаю.")
                .line("Can I tell you a secret? I've always wanted to leave town and travel.", "Открою секрет: моя мечта — уехать из города и путешествовать.")
                .line("Whatever happens, you can count on me.", "Что бы ни случилось, на меня можно положиться.");
        b.entry(DialogueContext.TALK, "partner").weight(4.0F).when(relMin(Relationship.PARTNER))
                .line("Every day with you is a good day.", "Каждый день с тобой — хороший день.")
                .line("Let's watch the sunset together tonight.", "Давай сегодня вечером вместе посмотрим на закат.")
                .line("My neighbours know all about you. They're jealous!", "Соседи всё про тебя знают — и завидуют!");
        b.entry(DialogueContext.TALK, "shy_stranger").weight(2.0F).when(traits(PersonalityTrait.SHY), relMax(Relationship.STRANGER))
                .line("I… don't really talk to strangers much.", "Я… не очень-то разговариваю с незнакомыми.")
                .line("Sorry, I'm not good at small talk.", "Извините, я не мастер светских бесед.");
        b.entry(DialogueContext.TALK, "hardworking").weight(2.0F).when(traits(PersonalityTrait.HARDWORKING))
                .line("A day without work is a day wasted.", "День без работы — потерянный день.")
                .line("I stayed late again yesterday. Somebody has to.", "Вчера снова пришлось задержаться на работе. Кто-то же должен.");
        b.entry(DialogueContext.TALK, "lazy").weight(2.0F).when(traits(PersonalityTrait.LAZY))
                .line("Is it the weekend yet? No? Ugh.", "Уже выходные? Нет? Эх.")
                .line("I'd love a nap right about now.", "Сейчас бы вздремнуть.");
        b.entry(DialogueContext.TALK, "early_bird").weight(2.0F).when(traits(PersonalityTrait.EARLY_BIRD), hour(5.0D, 12.0D))
                .line("Mornings are the best part of the day!", "Утро — лучшее время дня!")
                .line("I've been up since sunrise. Feels great.", "Я на ногах с самого рассвета. Чудесно!");
        b.entry(DialogueContext.TALK, "night_owl").weight(2.0F).when(traits(PersonalityTrait.NIGHT_OWL))
                .line("I only really wake up after dark.", "По-настоящему я просыпаюсь только после заката.")
                .line("The town is so peaceful at night.", "Ночью город такой спокойный.");
        b.entry(DialogueContext.TALK, "thrifty").weight(2.0F).when(traits(PersonalityTrait.THRIFTY))
                .line("A penny saved is a penny earned.", "Копейка рубль бережёт.")
                .line("I keep my savings in the bank. The interest adds up!", "Я храню сбережения в банке. Проценты капают!");
        b.entry(DialogueContext.TALK, "spendthrift").weight(2.0F).when(traits(PersonalityTrait.SPENDTHRIFT))
                .line("I love buying silly little things. No regrets!", "Обожаю покупать всякие мелочи. И ни капли не жаль!")
                .line("Money is meant to be spent, right?", "Деньги ведь для того и нужны, чтобы их тратить?");
        b.entry(DialogueContext.TALK, "sporty").weight(2.0F).when(traits(PersonalityTrait.SPORTY))
                .line("A morning run around the whole town — best start of the day!", "Утренняя пробежка вокруг всего города — лучшее начало дня!")
                .line("Want to race to the park? Just kidding. Unless…?", "Наперегонки до парка? Шучу. Хотя…")
                .line("Fresh air and exercise — best medicine there is.", "Свежий воздух и спорт — лучшее лекарство.");
        b.entry(DialogueContext.TALK, "friendly").weight(2.0F).when(traits(PersonalityTrait.FRIENDLY))
                .line("Everyone in this town is so nice, don't you think?", "В этом городе все такие милые, правда?")
                .line("Have you met my neighbours yet? Lovely people.", "Вы уже познакомились с моими соседями? Чудесные люди.");
        b.entry(DialogueContext.TALK, "rain").weight(2.0F).when(raining(true))
                .line("This rain just won't stop.", "Этот дождь никак не кончится.")
                .line("Good weather for the gardens, at least.", "Зато огородам хорошо.");
        b.entry(DialogueContext.TALK, "police").weight(4.0F).when(occupation(Occupation.POLICE))
                .line("Quiet day so far. Let's keep it that way.", "Пока всё спокойно. Пусть так и остаётся.")
                .line("If you see anything suspicious, let me know.", "Если заметите что-то подозрительное — сообщите мне.")
                .line("Paying your fines on time keeps everyone happy.", "Вовремя оплаченные штрафы — залог хорошего настроения.");
        b.entry(DialogueContext.TALK, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Look at this really cool rock I have!", "Смотри, какой у меня классный камень!")
                .line("When I grow up, I want to have a shop of my own.", "Когда вырасту, открою свой магазин.")
                .line("Do you know any good hiding spots?", "Знаешь хорошие места, чтобы прятаться?");
        b.entry(DialogueContext.TALK, "regular").weight(2.0F).when(timesTalked(10, null))
                .line("We keep running into each other, %1$s!", "Мы с тобой всё время встречаемся, %1$s!")
                .line("Talking to you has become part of my routine.", "Разговоры с тобой стали частью моего дня.");
        b.entry(DialogueContext.TALK, "elder_story").weight(3.0F).when(age(AgeGroup.ELDER), flag("heard_story", false))
                .effects(new DialogueEffect.SetFlagEffect("heard_story"))
                .line("When I was young, this whole town was just a few houses and a well.",
                        "В годы моей молодости весь этот город был парой домиков и колодцем.");
        b.entry(DialogueContext.TALK, "elder_story_again").weight(1.0F).when(age(AgeGroup.ELDER), flag("heard_story", true))
                .line("Did I ever tell you about the old well? Oh, I did? Well, it was a very good well.",
                        "Я рассказывал вам про старый колодец? Ах, рассказывал? Что ж, колодец был очень хороший.");
    }

    private static void directions(Builder b) {
        b.file("directions");
        b.entry(DialogueContext.DIRECTIONS_FOUND, "default")
                .line("%3$s? It's about %4$s blocks to the %5$s.", "%3$s? Примерно в %4$s блоках отсюда, %5$s.")
                .line("Head %5$s for roughly %4$s blocks — you'll find %3$s there.", "Идите %5$s, примерно %4$s блоков — там %3$s.")
                .line("Sure! %3$s is %4$s blocks %5$s of here.", "Конечно! %3$s — в %4$s блоках отсюда, %5$s.");
        b.entry(DialogueContext.DIRECTIONS_FOUND, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("%5$s. %4$s blocks. %3$s. Happy?", "На %5$s. %4$s блоков. %3$s. Довольны?")
                .line("Ugh, fine. %3$s, %4$s blocks %5$s. Don't get lost.", "Ох, ладно. %3$s, %4$s блоков %5$s. Не заблудитесь.");
        b.entry(DialogueContext.DIRECTIONS_FOUND, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("I know, I know! %3$s is that way — %5$s! Like %4$s blocks!", "Я знаю, знаю! %3$s вон там — %5$s! Блоков %4$s!")
                .line("Follow me! Just kidding. Go %5$s for %4$s blocks to reach %3$s.", "Иди за мной! Шучу. Иди %5$s, %4$s блоков до места: %3$s.");
        b.entry(DialogueContext.DIRECTIONS_FOUND, "elder").weight(2.0F).when(age(AgeGroup.ELDER))
                .line("%3$s… let me think. Yes, %5$s, about %4$s blocks. It used to be closer, I swear.",
                        "%3$s… дайте подумать. Да, %5$s, блоков %4$s. Раньше было ближе, честное слово.");
        b.entry(DialogueContext.DIRECTIONS_UNKNOWN, "default")
                .line("%3$s? Sorry, I don't think there's one nearby.", "%3$s? Простите, кажется, поблизости такого нет.")
                .line("Hm, %3$s… No, I can't think of one around here.", "Хм, %3$s… Нет, что-то не припомню здесь такого.");
        b.entry(DialogueContext.DIRECTIONS_UNKNOWN, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("%3$s? Do I look like a map?", "%3$s? Я вам что, карта?");
        b.entry(DialogueContext.DIRECTIONS_UNKNOWN, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("%3$s? Um… I'm not allowed to go that far.", "%3$s? Эм… Мне нельзя уходить так далеко.");
        b.entry(DialogueContext.TRADE_CLOSED, "default")
                .line("The shop is closed right now. Come back between %3$s and %4$s.", "Магазин сейчас закрыт. Приходите с %3$s до %4$s.")
                .line("I'm off duty. Opening hours are %3$s to %4$s.", "Я не на смене. Мы работаем с %3$s до %4$s.")
                .line("Sorry, not now — I open at %3$s and close at %4$s.", "Простите, не сейчас: открываюсь в %3$s, закрываюсь в %4$s.");
        b.entry(DialogueContext.TRADE_CLOSED, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("Can't a shopkeeper have a break? %3$s to %4$s!", "Может продавец хоть отдохнуть? С %3$s до %4$s!");
    }

    private static void help(Builder b) {
        b.file("help");
        b.entry(DialogueContext.HELP_OFFER, "default")
                .line("Actually, yes! Could you help me with something? \"%3$s\"", "Вообще-то да! Поможете мне? «%3$s»")
                .line("Funny you should ask. I do have a little problem…", "Забавно, что вы спросили. У меня как раз есть небольшая проблема…")
                .line("You'd do that? That would be wonderful.", "Вы правда поможете? Это было бы чудесно.");
        b.entry(DialogueContext.HELP_OFFER, "friend").weight(2.0F).when(relMin(Relationship.FRIEND))
                .line("I knew I could count on you. Here's the thing…", "На тебя всегда можно положиться. Дело вот в чём…");
        b.entry(DialogueContext.HELP_OFFER, "shy").weight(2.0F).when(traits(PersonalityTrait.SHY))
                .line("I-if it's not too much trouble… there is something.", "Е-если вас не затруднит… есть одно дело.");
        b.entry(DialogueContext.HELP_OFFER, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("Finally, someone useful. Listen carefully.", "Наконец-то кто-то полезный. Слушайте внимательно.");
        b.entry(DialogueContext.HELP_OFFER, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Really? You'd help me? Okay, okay, listen!", "Правда? Ты мне поможешь? Ладно-ладно, слушай!")
                .line("Promise you won't tell my parents?", "Обещаешь, что не расскажешь родителям?");
        b.entry(DialogueContext.HELP_OFFER, "elder").weight(2.0F).when(age(AgeGroup.ELDER))
                .line("My old bones would thank you. Here is what I need.", "Мои старые косточки скажут вам спасибо. Вот что мне нужно.");
        b.entry(DialogueContext.HELP_NONE, "default")
                .line("That's kind of you, but I'm fine for now.", "Очень мило, но пока мне ничего не нужно.")
                .line("Not today, thanks. Ask me again some other time.", "Сегодня нет, спасибо. Спросите как-нибудь в другой раз.")
                .line("Hm, I can't think of anything right now.", "Хм, сейчас ничего не приходит в голову.");
        b.entry(DialogueContext.HELP_NONE, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Nope! But you could play tag with me!", "Не-а! Но можешь поиграть со мной в догонялки!");
        b.entry(DialogueContext.HELP_NONE, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("I can manage on my own, thank you very much.", "Справлюсь без посторонней помощи, большое спасибо.");
        b.entry(DialogueContext.HELP_LIMIT, "default")
                .line("You already asked me today. I'll let you know if something comes up.", "Вы сегодня уже спрашивали. Если что-то появится — скажу.")
                .line("Still nothing, sorry. Maybe tomorrow?", "Пока по-прежнему ничего, простите. Может, завтра?");
        b.entry(DialogueContext.HELP_ALREADY, "default")
                .line("You're already helping me with \"%3$s\", remember?", "Вы ведь уже помогаете мне: «%3$s», помните?")
                .line("Let's finish \"%3$s\" first.", "Давайте сначала закончим: «%3$s».");
    }

    private static void gifts(Builder b) {
        b.file("gifts");
        b.entry(DialogueContext.GIFT_LOVED, "default")
                .line("%3$s? For me? I love it!", "%3$s? Мне? Обожаю!")
                .line("Oh my, %3$s! How did you know?", "Ох, %3$s! Как вы догадались?")
                .line("This is perfect. Thank you so much, %1$s!", "Это просто идеально. Огромное спасибо, %1$s!");
        b.entry(DialogueContext.GIFT_LOVED, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("WOW! %3$s! You're the best!", "ОГО! %3$s! Ты лучше всех!")
                .line("I'm going to show everyone my %3$s!", "Я всем покажу: %3$s!");
        b.entry(DialogueContext.GIFT_LOVED, "partner").weight(3.0F).when(relMin(Relationship.PARTNER))
                .line("You always know exactly what I like. I love you.", "Ты всегда знаешь, что мне нравится. Я тебя люблю.");
        b.entry(DialogueContext.GIFT_LIKED, "default")
                .line("%3$s! That's very nice of you.", "%3$s! Очень мило с вашей стороны.")
                .line("Thank you, I like it.", "Спасибо, мне нравится.")
                .line("Oh, how thoughtful. Thanks!", "Как заботливо. Спасибо!");
        b.entry(DialogueContext.GIFT_NEUTRAL, "default")
                .line("%3$s? Um, thank you.", "%3$s? Эм, спасибо.")
                .line("That's… nice. Thanks.", "Это… мило. Спасибо.")
                .line("I'll find a use for it, I'm sure.", "Этому наверняка найдётся применение.");
        b.entry(DialogueContext.GIFT_NEUTRAL, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("Another thing to dust. Fine.", "Ещё одна вещь, с которой стирать пыль. Ладно.");
        b.entry(DialogueContext.GIFT_DISLIKED, "default")
                .line("%3$s? Why would you give me this?", "%3$s? Зачем вы мне это даёте?")
                .line("Eww. No, thank you.", "Фу. Нет, спасибо.")
                .line("I'll… pretend I didn't see that.", "Я… сделаю вид, что ничего не было.");
        b.entry(DialogueContext.GIFT_DISLIKED, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Yuck! That's gross!", "Фу! Какая гадость!");
        b.entry(DialogueContext.GIFT_LIMIT, "default")
                .line("You've given me enough for one day!", "На сегодня подарков достаточно!")
                .line("Save something for tomorrow, %1$s.", "Оставьте что-нибудь на завтра, %1$s.");
        b.entry(DialogueContext.GIFT_NONE, "default")
                .line("A gift? Your hands look empty to me.", "Подарок? По-моему, у вас пустые руки.")
                .line("I can't accept that, sorry.", "Простите, это я принять не могу.");
    }

    private static void romance(Builder b) {
        b.file("romance");
        b.entry(DialogueContext.FLIRT_SUCCESS, "default")
                .line("Oh, stop it, you… No, actually, keep going.", "Ой, перестаньте… Хотя нет, продолжайте.")
                .line("You're quite charming yourself, %1$s.", "Вы и сами весьма очаровательны, %1$s.")
                .line("Is it warm in here, or is it just you?", "Здесь жарко, или это всё из-за вас?")
                .line("I'll be thinking about that all day.", "Я буду думать об этом весь день.");
        b.entry(DialogueContext.FLIRT_SUCCESS, "shy").weight(2.0F).when(traits(PersonalityTrait.SHY))
                .line("I… I don't know what to say. *blushes*", "Я… я не знаю, что сказать. *краснеет*")
                .line("Y-you really think so?", "В-вы правда так думаете?");
        b.entry(DialogueContext.FLIRT_SUCCESS, "partner").weight(3.0F).when(relMin(Relationship.PARTNER))
                .line("You still make my heart race, you know.", "Знаешь, от тебя у меня до сих пор сердце замирает.")
                .line("Come here, sweet talker.", "Иди сюда, мастер комплиментов.");
        b.entry(DialogueContext.FLIRT_FAIL, "default")
                .line("Um… that was a bit much.", "Эм… это было слишком.")
                .line("Let's just stay friends, okay?", "Давайте останемся друзьями, хорошо?")
                .line("Nice try, %1$s.", "Хорошая попытка, %1$s.")
                .line("I'm not really in the mood for that.", "Я сейчас не в настроении для такого.");
        b.entry(DialogueContext.FLIRT_FAIL, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("Does that line ever work on anyone?", "Эта фраза хоть на ком-нибудь срабатывала?")
                .line("Not interested.", "Не интересует.");
        b.entry(DialogueContext.FLIRT_FAIL, "stranger").weight(2.0F).when(relMax(Relationship.STRANGER))
                .line("We've only just met!", "Мы же только познакомились!");
        b.entry(DialogueContext.FLIRT_TAKEN, "default")
                .line("I'm flattered, but I'm already seeing someone.", "Мне приятно, но у меня уже есть пара.")
                .line("Sorry, my heart belongs to someone else.", "Простите, моё сердце уже занято.");
        b.entry(DialogueContext.FLIRT_LIMIT, "default")
                .line("Easy there, Casanova. That's enough for today.", "Полегче, Казанова. На сегодня хватит.")
                .line("You'll wear out your charm! Try again tomorrow.", "Так и всё обаяние растратите! Попробуйте завтра.");
        b.entry(DialogueContext.PARTNER_YES, "default")
                .line("Yes! I've been hoping you would ask, %1$s!", "Да! Мне так хотелось услышать этот вопрос, %1$s!")
                .line("I'd love that. Us — it sounds right.", "С радостью. «Мы» — звучит правильно.")
                .line("Of course! This is the best day of my life.", "Конечно! Это лучший день в моей жизни.");
        b.entry(DialogueContext.PARTNER_NO, "default")
                .line("I like you, but I'm not ready for that yet.", "Ты мне нравишься, но для этого ещё слишком рано.")
                .line("Let's give it a little more time, okay?", "Давай дадим этому ещё немного времени, хорошо?")
                .line("I'm sorry, %1$s. I don't feel that way.", "Прости, %1$s. У меня нет таких чувств.");
    }

    private static void walks(Builder b) {
        b.file("walks");
        b.entry(DialogueContext.INVITE_ACCEPT, "default")
                .line("A walk? Sure, lead the way!", "Прогулка? Конечно, ведите!")
                .line("I could use some fresh air. Let's go.", "Мне не помешает свежий воздух. Пойдёмте.")
                .line("Why not? I've got some time.", "Почему бы и нет? Время у меня есть.");
        b.entry(DialogueContext.INVITE_ACCEPT, "sporty").weight(2.0F).when(traits(PersonalityTrait.SPORTY))
                .line("Great, I need my steps today! Try to keep up.", "Отлично, мне как раз нужно размяться! Не отставайте.");
        b.entry(DialogueContext.INVITE_ACCEPT, "friend").weight(2.0F).when(relMin(Relationship.FRIEND))
                .line("With you? Always.", "С тобой? Всегда.");
        b.entry(DialogueContext.INVITE_DECLINE, "default")
                .line("Sorry, not right now.", "Простите, сейчас не могу.")
                .line("Maybe another time.", "Может быть, в другой раз.")
                .line("I'd rather not, thanks.", "Лучше не надо, спасибо.");
        b.entry(DialogueContext.INVITE_DECLINE, "working").weight(3.0F).when(activity(CitizenActivity.WORKING))
                .line("I'm working! I can't just walk off.", "Я же на работе! Не могу просто уйти.");
        b.entry(DialogueContext.INVITE_DECLINE, "lazy").weight(2.0F).when(traits(PersonalityTrait.LAZY))
                .line("Walking? That sounds exhausting.", "Гулять? Звучит утомительно.");
        b.entry(DialogueContext.INVITE_END, "default")
                .line("That was a lovely walk. Thanks, %1$s!", "Чудесная была прогулка. Спасибо, %1$s!")
                .line("I should get going. See you around!", "Мне пора. Ещё увидимся!")
                .line("My feet are tired, but it was worth it.", "Ноги устали, но оно того стоило.");
    }

    private static void quests(Builder b) {
        b.file("quests");
        b.entry(DialogueContext.QUEST_ACCEPTED, "default")
                .line("Thank you! I really appreciate it.", "Спасибо! Я очень ценю это.")
                .line("Wonderful. Good luck with \"%3$s\"!", "Замечательно. Удачи с заданием «%3$s»!")
                .line("I knew I could count on you.", "На вас всегда можно положиться.");
        b.entry(DialogueContext.QUEST_ACCEPTED, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Yay! You're my hero!", "Ура! Ты мой герой!");
        b.entry(DialogueContext.QUEST_DECLINED, "default")
                .line("Oh. That's all right, I understand.", "А. Ничего страшного, я понимаю.")
                .line("No worries, maybe someone else can help.", "Не беда, может, кто-нибудь другой поможет.")
                .line("Fine, fine. Forget I asked.", "Ладно, ладно. Забудьте.");
        b.entry(DialogueContext.QUEST_COMPLETE, "default")
                .line("You did it! Thank you so much, %1$s.", "У вас получилось! Огромное спасибо, %1$s.")
                .line("\"%3$s\" — done! Here's your reward.", "«%3$s» — готово! Вот ваша награда.")
                .line("I owe you one. Really.", "За мной должок. Правда.");
        b.entry(DialogueContext.QUEST_COMPLETE, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Thank you thank you thank you!", "Спасибо, спасибо, спасибо!");
        b.entry(DialogueContext.QUEST_COMPLETE, "elder").weight(2.0F).when(age(AgeGroup.ELDER))
                .line("Bless you, dear. Young people these days aren't all bad.", "Храни вас бог. Не вся нынешняя молодёжь плохая.");
        b.entry(DialogueContext.QUEST_COMPLETE, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("Took you long enough. …Thanks, I suppose.", "Долго же вы. …Ну, спасибо, наверное.");
        b.entry(DialogueContext.DELIVERY_RECEIVED, "default")
                .line("A parcel from %3$s? How nice of them!", "Посылка от: %3$s? Как мило!")
                .line("Oh, I've been waiting for this. Thank you!", "О, я как раз этого жду. Спасибо!")
                .line("Please tell %3$s I said thanks.", "Передайте мою благодарность, пожалуйста. Отправитель: %3$s.");
        b.entry(DialogueContext.ESCORT_ARRIVED, "default")
                .line("We made it! Thanks for walking with me, %1$s.", "Мы на месте! Спасибо, что проводили, %1$s.")
                .line("Here we are. I couldn't have done it without you.", "Вот и пришли. Без вас мне было бы не дойти.")
                .line("Thanks for the company!", "Спасибо за компанию!");
        b.entry(DialogueContext.ESCORT_ARRIVED, "elder").weight(2.0F).when(age(AgeGroup.ELDER))
                .line("Ah, finally. These legs aren't what they used to be. Thank you, dear.",
                        "Ну наконец-то. Ноги уже не те. Спасибо вам, золотце.");
        b.entry(DialogueContext.ESCORT_ARRIVED, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("We're here! That was an adventure!", "Пришли! Вот это было приключение!");
    }

    private static void crime(Builder b) {
        b.file("crime");
        b.entry(DialogueContext.ANGRY, "default")
                .line("Stay away from me!", "Не подходите ко мне!")
                .line("After what you did? I don't want to talk to you.", "После того, что вы сделали? Не хочу с вами разговаривать.")
                .line("You've got some nerve showing your face here.", "Хватает же наглости здесь показываться.")
                .line("Leave me alone, %1$s.", "Оставьте меня в покое, %1$s.");
        b.entry(DialogueContext.ANGRY, "friend").weight(2.0F).when(relMin(Relationship.FRIEND))
                .line("I thought we were friends, %1$s. How could you?", "Мы же были друзьями, %1$s. Как так можно?");
        b.entry(DialogueContext.AFRAID, "default")
                .line("P-please don't hurt me!", "П-пожалуйста, не трогайте меня!")
                .line("I'm calling the police!", "Я вызываю полицию!")
                .line("Help! Somebody help!", "Помогите! Кто-нибудь!");
        b.entry(DialogueContext.AFRAID, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Mom! MOM! A scary person!", "Мама! МАМА! Тут страшный человек!")
                .line("I'm not supposed to talk to you!", "Мне нельзя с тобой разговаривать!");
        b.entry(DialogueContext.POLICE_ARREST, "default")
                .line("Hold it right there, %1$s. You owe the city %3$s.", "Стоять, %1$s. Вы должны городу %3$s.")
                .line("You're under arrest. Pay the fine of %3$s and we can forget this.", "Вы задержаны. Оплатите штраф %3$s, и забудем об этом.")
                .line("Your unpaid fine is %3$s. Settle it now.", "Ваш неоплаченный штраф — %3$s. Оплатите его сейчас.");
        b.entry(DialogueContext.POLICE_PAID, "default")
                .line("%3$s received. You're free to go — behave yourself.", "%3$s получено. Можете идти — и ведите себя прилично.")
                .line("Fine paid. Don't let me catch you again.", "Штраф оплачен. И чтобы больше без нарушений.");
    }

    private static void jobs(Builder b) {
        b.file("jobs");
        b.entry(DialogueContext.JOB_NONE, "default")
                .line("Sorry, I'm not hiring. Try the Job Center.", "Извините, я никого не нанимаю. Загляните в центр занятости.")
                .line("Work? Not here, I'm afraid. The Job Board has vacancies.", "Работа? Боюсь, не у меня. На доске вакансий есть предложения.")
                .line("I don't run a business, %1$s. Ask a shopkeeper.", "У меня нет своего дела, %1$s. Спросите у продавцов.");
        b.entry(DialogueContext.JOB_NONE, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("I'm just a kid! I don't have jobs!", "Я же ребёнок! У меня нет работы для вас!");
        b.entry(DialogueContext.JOB_ALREADY, "default")
                .line("You already work here as %3$s. Don't forget your shift!", "Вы и так здесь работаете («%3$s»). Не забывайте про смену!")
                .line("Back for more? Your job as %3$s is waiting.", "Мало вам? Работа («%3$s») ждёт вас.");
        b.entry(DialogueContext.JOB_CHOOSE, "default")
                .line("I have a few openings. What interests you?", "У меня есть несколько вакансий. Что вас интересует?")
                .line("Looking for work? Pick a position.", "Ищете работу? Выбирайте должность.");
        b.entry(DialogueContext.JOB_UNAVAILABLE, "default")
                .line("I'd take you as %3$s, but you can't start right now.", "Место («%3$s») есть, но приступить к нему сейчас у вас не выйдет.")
                .line("The %3$s position is yours later, when you're free.", "Должность «%3$s» будет вашей позже, когда освободитесь.");
        b.entry(DialogueContext.JOB_REQUIREMENTS, "default")
                .line("For %3$s I need someone with a clean record here.", "На должность «%3$s» нужен человек с хорошей репутацией в городе.")
                .line("Sorry, %1$s. You don't meet the requirements for %3$s yet.", "Извините, %1$s. Вы пока не подходите на должность «%3$s».");
        b.entry(DialogueContext.JOB_REQUIREMENTS, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY))
                .line("You? As %3$s? Come back when people here trust you.", "Вы? На должность «%3$s»? Приходите, когда вам здесь будут доверять.");
        b.entry(DialogueContext.JOB_INTERVIEW_START, "default")
                .line("So you want to work as %3$s? Let me ask you a few questions.", "Значит, хотите работать («%3$s»)? Позвольте задать пару вопросов.")
                .line("A short interview for %3$s, then. Ready?", "Тогда короткое собеседование на должность «%3$s». Готовы?");
        b.entry(DialogueContext.JOB_INTERVIEW_START, "friendly").weight(2.0F).when(traits(PersonalityTrait.FRIENDLY))
                .line("Wonderful! Just a couple of easy questions about %3$s.", "Чудесно! Всего пара простых вопросов о работе «%3$s».");
        b.entry(DialogueContext.JOB_INTERVIEW_PASS, "default")
                .line("Excellent answers! Welcome aboard as %3$s.", "Отличные ответы! Добро пожаловать в команду («%3$s»).")
                .line("You're hired, %1$s. See you on your first shift!", "Вы приняты, %1$s. Жду на первой смене!");
        b.entry(DialogueContext.JOB_INTERVIEW_FAIL, "default")
                .line("Hmm. I don't think %3$s is right for you just yet.", "Хм. Думаю, должность «%3$s» вам пока не подходит.")
                .line("Thanks for your time. Maybe try again in a few days.", "Спасибо за уделённое время. Попробуйте снова через несколько дней.");
        b.entry(DialogueContext.JOB_INTERVIEW_LIMIT, "default")
                .line("We already talked. Give it a few days.", "Мы уже беседовали. Дайте пройти нескольким дням.")
                .line("Come back later, %1$s. My answer hasn't changed yet.", "Приходите позже, %1$s. Мой ответ пока прежний.");
        b.entry(DialogueContext.JOB_LISTINGS, "default")
                .line("Here's everything that's open in town right now.", "Вот все вакансии, которые сейчас есть в городе.")
                .line("Have a look at the board. Something will suit you.", "Посмотрите на доску. Что-нибудь вам да подойдёт.");
        b.entry(DialogueContext.PROPERTY_LISTINGS, "default")
                .line("Here's what's on the market right now. Take your time.", "Вот что сейчас есть на рынке. Выбирайте не спеша.")
                .line("A home of your own, %1$s? Let me show you the listings.", "Своё жильё, %1$s? Сейчас покажу предложения.")
                .line("Buy or rent, house or apartment: it's all in the catalogue.", "Купить или снять, дом или квартира — всё есть в каталоге.");
        b.entry(DialogueContext.JOB_HIRED_DIRECT, "default")
                .line("With your experience? No interview needed. You're our new %3$s!", "С вашим-то опытом? Собеседование ни к чему. Добро пожаловать: «%3$s»!")
                .line("I know you well, %1$s. The %3$s job is yours.", "Я вас хорошо знаю, %1$s. Работа («%3$s») ваша.");
        b.entry(DialogueContext.JOB_HIRED_DIRECT, "friend").weight(2.0F).when(relMin(Relationship.FRIEND))
                .line("For a friend? Of course! Start as %3$s whenever you like.", "Для друга? Конечно! Приступайте («%3$s»), когда захотите.");
    }

    private static void family(Builder b) {
        b.file("family");
        b.entry(DialogueContext.GREETING, "engaged").priority(1).when(flag("engaged", true))
                .line("%1$s! I keep looking at the ring. When is the wedding?", "%1$s! Всё смотрю на кольцо. Когда же свадьба?")
                .line("My future spouse! Shall we plan the wedding?", "Моя будущая половинка! Давай планировать свадьбу?")
                .line("I tell everyone about our engagement.", "Всем рассказываю о нашей помолвке.");
        b.entry(DialogueContext.PROPOSAL_YES, "default")
                .line("Yes! Yes, a thousand times yes!", "Да! Да, тысячу раз да!")
                .line("%1$s... of course! It's like a dream come true.", "%1$s... конечно да! Мечта сбывается.")
                .line("Oh! Yes! Let's get married!", "Ой! Да! Давай поженимся!");
        b.entry(DialogueContext.PROPOSAL_NO, "default")
                .line("Oh... it's too early for that. Not today.", "Ох... Для этого ещё рано. Не сегодня.")
                .line("Please, ask me another time. Today is not the day.", "Пожалуйста, спроси в другой раз. Сегодня не тот день.");
        b.entry(DialogueContext.PROPOSAL_NO_RING, "default")
                .line("A proposal without a ring? At least bring one!", "Предложение без кольца? Хотя бы кольцо принеси!")
                .line("Is that a joke? Where's the ring?", "Это шутка? А где кольцо?");
        b.entry(DialogueContext.FAMILY_GREETING, "default")
                .line("Hi, %1$s! Good to see you.", "Привет, %1$s! Как хорошо тебя видеть.")
                .line("There you are, my love.", "Вот и ты, любовь моя.")
                .line("How is your day going?", "Как проходит твой день?");
        b.entry(DialogueContext.FAMILY_GREETING, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("Hi! Hi! Will you play with me?", "Привет-привет! Поиграешь со мной?")
                .line("Guess what happened today!", "Угадай, что сегодня случилось!")
                .line("Can I have a hug?", "Можно тебя обнять?");
        b.entry(DialogueContext.FAMILY_TALK, "default")
                .line("I love our home. It really feels like ours now.", "Мне нравится наш дом. Теперь он по-настоящему наш.")
                .line("The neighbours say we make a lovely family.", "Соседи говорят, что у нас чудесная семья.")
                .line("Let's have dinner together tonight.", "Давай сегодня поужинаем вместе.");
        b.entry(DialogueContext.FAMILY_TALK, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("When I grow up, I want to be just like you!", "Когда вырасту, хочу быть как ты!")
                .line("Did you know that cats sleep most of the day?", "А ты знаешь, что кошки спят почти весь день?")
                .line("A friend from school has a dog. Can we get one too?", "У друга из школы есть собака. Можно нам тоже?");
        b.entry(DialogueContext.FAMILY_HUNGRY, "default")
                .line("The pantry is almost empty... Could you buy some groceries?", "Кладовая почти пустая... Купишь продуктов?")
                .line("My stomach is growling. Let's eat something.", "В животе урчит. Давай чего-нибудь поедим.");
        b.entry(DialogueContext.FAMILY_HUNGRY, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("Is there anything to eat? My tummy is rumbling!", "А есть что-нибудь поесть? В животике урчит!")
                .line("Can we have something tasty?", "Можно чего-нибудь вкусненького?");
        b.entry(DialogueContext.FAMILY_BORED, "default")
                .line("We never do anything fun anymore.", "Мы совсем перестаём веселиться.")
                .line("Let's go somewhere together, just the two of us.", "Давай сходим куда-нибудь вместе, только вдвоём.");
        b.entry(DialogueContext.FAMILY_BORED, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("It's so boring! Play with me, please!", "Скучно! Поиграй со мной, пожалуйста!")
                .line("Let's play hide-and-seek!", "Давай поиграем в прятки!");
        b.entry(DialogueContext.FAMILY_LONELY, "default")
                .line("I miss you. You're away so often.", "Скучаю по тебе. Тебя так часто нет дома.")
                .line("Can we just talk for a while?", "Может, просто поговорим немного?");
        b.entry(DialogueContext.FAMILY_LONELY, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("Will you stay with me a little?", "Побудешь со мной немножко?")
                .line("Tell me a story, please?", "Расскажешь мне сказку?");
        b.entry(DialogueContext.FAMILY_MEAL, "default")
                .line("Mmm, delicious! Eating together is the best.", "Ммм, вкусно! Есть вместе — лучше всего.")
                .line("Thank you. That's just what I needed.", "Спасибо. Как раз то, что нужно.");
        b.entry(DialogueContext.FAMILY_MEAL, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("Yummy! Can I have more?", "Вкуснотища! А можно добавки?")
                .line("This is my favourite!", "Это моё любимое!");
        b.entry(DialogueContext.FAMILY_MEAL_DONE, "default")
                .line("No more for me, thank you. Maybe tomorrow.", "Спасибо, больше не лезет. Может, завтра.")
                .line("Enough food for today, thanks.", "На сегодня еды хватит, спасибо.");
        b.entry(DialogueContext.FAMILY_NO_FOOD, "default")
                .line("There's nothing to eat... The pantry is empty.", "Есть нечего... Кладовая пуста.")
                .line("We need groceries first.", "Сначала нужно купить продукты.");
        b.entry(DialogueContext.FAMILY_PLAY, "default")
                .line("How fun! Let's do this again soon.", "Как весело! Давай ещё как-нибудь.")
                .line("Ha-ha! You always cheer me up.", "Ха-ха! С тобой всегда весело.");
        b.entry(DialogueContext.FAMILY_PLAY, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("Again! Again!", "Ещё! Ещё!")
                .line("You're the best at hide-and-seek!", "Ты лучше всех играешь в прятки!");
        b.entry(DialogueContext.FAMILY_PLAY_DONE, "default")
                .line("Let's play again later, I need a rest.", "Давай поиграем потом, надо отдохнуть.")
                .line("That's enough games for today.", "На сегодня игр достаточно.");
        b.entry(DialogueContext.FAMILY_HOMEWORK, "default")
                .line("Oh, now I get it! Thank you!", "А, теперь понятно! Спасибо!")
                .line("Maths isn't so scary with you.", "С тобой математика совсем не страшная.");
        b.entry(DialogueContext.FAMILY_HOMEWORK_DONE, "default")
                .line("My homework is already done!", "Уроки уже сделаны!")
                .line("No more homework today. Can we play instead?", "На сегодня уроков больше нет. Может, поиграем?");
        b.entry(DialogueContext.FAMILY_WELCOME, "default")
                .line("Welcome home, %1$s!", "С возвращением домой, %1$s!")
                .line("You're home! Let me put the kettle on.", "Ты дома! Сейчас поставлю чайник.");
        b.entry(DialogueContext.FAMILY_WELCOME, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("Yay, you're home!", "Ура, ты дома!")
                .line("You're back! Come and see what I made!", "Ты снова дома! Иди посмотри, что у меня получилось!");
        b.entry(DialogueContext.FAMILY_FRIEND, "default")
                .line("%1$s! %3$s talks about you all the time. Welcome!", "%1$s! %3$s так часто о тебе рассказывает. Добро пожаловать!")
                .line("Hi, %1$s! Friends of %3$s are always welcome here.", "Привет, %1$s! Здесь всегда рады друзьям игрока %3$s.")
                .line("Hi, %1$s! Come in, make yourself at home.", "Привет, %1$s! Заходи, будь как дома.");
        b.entry(DialogueContext.FAMILY_FRIEND, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("Hi, %1$s! Do you want to see my room?", "Привет, %1$s! Хочешь посмотреть мою комнату?")
                .line("%1$s is here! Will you play with me?", "%1$s в гостях! Поиграешь со мной?");
        b.entry(DialogueContext.FAMILY_STRANGER, "default")
                .line("Excuse me, who are you? This is a private home.", "Простите, а вы кто? Это частный дом.")
                .line("I don't think we know each other. Are you looking for someone?", "Кажется, мы не знакомы. Вы кого-то ищете?");
        b.entry(DialogueContext.FAMILY_STRANGER, "child").priority(1).when(age(AgeGroup.CHILD))
                .line("I'm not allowed to talk to strangers!", "Мне нельзя разговаривать с незнакомцами!");
        b.entry(DialogueContext.FAMILY_CHORE, "default")
                .line("There, all tidy now.", "Вот, теперь всё прибрано.")
                .line("Who leaves things lying around like that?", "Кто же так разбрасывает вещи?")
                .line("The trash is out. One less job.", "Мусор вынесен. Одним делом меньше.");
        b.entry(DialogueContext.FAMILY_COOKED, "default")
                .line("Dinner is ready! Come and eat!", "Ужин готов! Иди есть!")
                .line("Something tasty is waiting on the table.", "На столе ждёт кое-что вкусное.");
        b.entry(DialogueContext.WEDDING_VOWS, "default")
                .line("I promise to love you every day, in every city we live in.", "Обещаю любить тебя каждый день, в каком бы городе мы ни жили.")
                .line("From today on, my home is wherever you are.", "С сегодняшнего дня мой дом там, где ты.");
        b.entry(DialogueContext.WEDDING_I_DO, "default")
                .line("I do!", "Да! От всего сердца — да!")
                .line("Yes, forever!", "Да, навсегда!");
        b.entry(DialogueContext.WEDDING_OFFICIANT, "default")
                .line("Dear guests! Today two hearts are joined: %3$s and %4$s. Please speak your vows!", "Дорогие гости! Сегодня соединяются два сердца: %3$s и %4$s. Прошу произнести клятвы!")
                .line("%3$s and %4$s, the whole city is your witness. Speak your vows.", "%3$s и %4$s, весь город — ваш свидетель. Произнесите клятвы.");
        b.entry(DialogueContext.WEDDING_PRONOUNCE, "default")
                .line("By the power of this city, I pronounce %3$s and %4$s married! Cheers!", "Властью, данной мне этим городом, объявляю: %3$s и %4$s — супруги! Поздравляем!")
                .line("You may now kiss! Congratulations, %3$s and %4$s!", "Можете поцеловаться! Поздравляем: %3$s и %4$s!");
        b.entry(DialogueContext.WEDDING_GUEST, "default")
                .line("Congratulations to the newlyweds!", "Поздравляем молодожёнов!")
                .line("What a beautiful wedding!", "Какая красивая свадьба!")
                .line("Kiss! Kiss!", "Горько! Горько!");
    }

    private static void farewells(Builder b) {
        b.file("farewells");
        b.entry(DialogueContext.FAREWELL, "default")
                .line("Goodbye!", "До свидания!")
                .line("See you around, %1$s.", "Ещё увидимся, %1$s.")
                .line("Take care!", "Берегите себя!");
        b.entry(DialogueContext.FAREWELL, "friend").weight(2.0F).when(relMin(Relationship.FRIEND))
                .line("Bye, %1$s! Come by again soon.", "Пока, %1$s! Заходи ещё.")
                .line("Later, friend!", "До встречи, друг!");
        b.entry(DialogueContext.FAREWELL, "partner").weight(3.0F).when(relMin(Relationship.PARTNER))
                .line("Don't be gone too long. I'll miss you.", "Не пропадай надолго. Я буду скучать.");
        b.entry(DialogueContext.FAREWELL, "child").weight(3.0F).when(age(AgeGroup.CHILD))
                .line("Bye-bye! Come play again!", "Пока-пока! Приходи ещё играть!");
        b.entry(DialogueContext.FAREWELL, "night").weight(2.0F).when(hour(21.0D, 5.0D))
                .line("Good night, %1$s. Sleep well.", "Спокойной ночи, %1$s. Сладких снов.");
        b.entry(DialogueContext.FAREWELL, "grumpy").weight(2.0F).when(traits(PersonalityTrait.GRUMPY), relMax(Relationship.ACQUAINTANCE))
                .line("Finally.", "Наконец-то.");
    }

    // ------------------------------------------------------------------------------------------------- helpers

    private static DialogueCondition rel(Relationship min, Relationship max) {
        return new DialogueCondition.RelationshipCondition(Optional.of(min), Optional.of(max));
    }

    private static DialogueCondition relMin(Relationship min) {
        return new DialogueCondition.RelationshipCondition(Optional.of(min), Optional.empty());
    }

    private static DialogueCondition relMax(Relationship max) {
        return new DialogueCondition.RelationshipCondition(Optional.empty(), Optional.of(max));
    }

    private static DialogueCondition mood(Integer min, Integer max) {
        return new DialogueCondition.MoodCondition(Optional.ofNullable(min), Optional.ofNullable(max));
    }

    private static DialogueCondition reputation(Integer min, Integer max) {
        return new DialogueCondition.ReputationCondition(Optional.ofNullable(min), Optional.ofNullable(max));
    }

    private static DialogueCondition timesTalked(Integer min, Integer max) {
        return new DialogueCondition.TimesTalkedCondition(Optional.ofNullable(min), Optional.ofNullable(max));
    }

    private static DialogueCondition traits(PersonalityTrait... traits) {
        return new DialogueCondition.TraitsCondition(List.of(traits));
    }

    private static DialogueCondition age(AgeGroup... groups) {
        return new DialogueCondition.AgeCondition(List.of(groups));
    }

    private static DialogueCondition occupation(Occupation... occupations) {
        return new DialogueCondition.OccupationCondition(List.of(occupations));
    }

    private static DialogueCondition activity(CitizenActivity... activities) {
        return new DialogueCondition.ActivityCondition(List.of(activities));
    }

    private static DialogueCondition hour(double from, double to) {
        return new DialogueCondition.HourCondition(from, to);
    }

    private static DialogueCondition weekend(boolean value) {
        return new DialogueCondition.WeekendCondition(value);
    }

    private static DialogueCondition raining(boolean value) {
        return new DialogueCondition.RainingCondition(value);
    }

    private static DialogueCondition flag(String flag, boolean present) {
        return new DialogueCondition.FlagCondition(flag, present);
    }

    /** Collects entries in file order. */
    private static final class Builder {
        private final List<EntryBuilder> entries = new ArrayList<>();
        private String file = "misc";

        void file(String file) {
            this.file = file;
        }

        EntryBuilder entry(DialogueContext context, String variant) {
            EntryBuilder entry = new EntryBuilder(file, context, variant);
            entries.add(entry);
            return entry;
        }

        List<Group> finish() {
            List<Group> groups = new ArrayList<>();
            for (EntryBuilder entry : entries) {
                if (entry.lines.isEmpty()) {
                    throw new IllegalStateException("Dialogue entry without lines: " + entry.context + "." + entry.variant);
                }
                groups.add(new Group(entry.file, new DialogueEntry(entry.context, entry.priority, entry.weight,
                        entry.conditions, entry.lines, entry.effects), List.copyOf(entry.texts)));
            }
            return List.copyOf(groups);
        }
    }

    private static final class EntryBuilder {
        private final String file;
        private final DialogueContext context;
        private final String variant;
        private int priority;
        private float weight = 1.0F;
        private final List<DialogueCondition> conditions = new ArrayList<>();
        private final List<DialogueEffect> effects = new ArrayList<>();
        private final List<String> lines = new ArrayList<>();
        private final List<Text> texts = new ArrayList<>();

        EntryBuilder(String file, DialogueContext context, String variant) {
            this.file = file;
            this.context = context;
            this.variant = variant;
        }

        EntryBuilder priority(int priority) {
            this.priority = priority;
            return this;
        }

        EntryBuilder weight(float weight) {
            this.weight = weight;
            return this;
        }

        EntryBuilder when(DialogueCondition... conditions) {
            this.conditions.addAll(Arrays.asList(conditions));
            return this;
        }

        EntryBuilder effects(DialogueEffect... effects) {
            this.effects.addAll(Arrays.asList(effects));
            return this;
        }

        EntryBuilder line(String en, String ru) {
            String key = "dialogue." + LivingCities.MOD_ID + "." + context.getSerializedName() + "." + variant + "." + lines.size();
            lines.add(key);
            texts.add(new Text(key, en, ru));
            return this;
        }

        EntryBuilder topic(DialogueTopic topic) {
            for (int i = 0; i < topic.lines(); i++) {
                lines.add(topic.key(i));
            }
            return this;
        }
    }
}
