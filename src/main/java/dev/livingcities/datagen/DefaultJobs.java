package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.city.JobRole;
import dev.livingcities.city.PlotType;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.job.TaskType;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.registry.LCItems;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The built-in jobs ({@code data/livingcities/livingcities/job/*.json}) and the English and Russian texts of their
 * names, descriptions, career titles, interview questions and task content. Wages are in cents per in-game hour.
 */
public final class DefaultJobs {
    private static final String PREFIX = "job." + LivingCities.MOD_ID + ".";
    private static final List<Integer> WEEKDAYS = List.of(0, 1, 2, 3, 4);
    private static final List<Integer> MON_SAT = List.of(0, 1, 2, 3, 4, 5);
    private static final List<Integer> EVERY_DAY = List.of();

    private record Job(String id, JobDefinition definition) {
    }

    private static List<DefaultDialogues.Text> texts;
    private static List<Job> jobs;

    private DefaultJobs() {
    }

    public static void bootstrap(BootstrapContext<JobDefinition> context) {
        for (Job job : jobs()) {
            context.register(ResourceKey.create(LCDatapackRegistries.JOB, LivingCities.id(job.id())), job.definition());
        }
    }

    /** Every text used by the built-in jobs. */
    public static List<DefaultDialogues.Text> texts() {
        jobs();
        return Collections.unmodifiableList(texts);
    }

    private static synchronized List<Job> jobs() {
        if (jobs == null) {
            texts = new ArrayList<>();
            jobs = build();
        }
        return jobs;
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Component text(String path, String en, String ru) {
        texts.add(new DefaultDialogues.Text(PREFIX + path, en, ru));
        return Component.translatable(PREFIX + path);
    }

    private static JobDefinition.Level level(String job, int index, String en, String ru, long wage, int xp, int shifts) {
        return new JobDefinition.Level(text(job + ".level." + index, en, ru), wage, xp, shifts);
    }

    private static JobDefinition.Answer answer(Component text, int score) {
        return new JobDefinition.Answer(text, score);
    }

    private static JobDefinition.Question question(String path, String en, String ru, String[][] answers, int[] scores) {
        Component q = text(path, en, ru);
        List<JobDefinition.Answer> list = new ArrayList<>();
        for (int i = 0; i < answers.length; i++) {
            list.add(answer(text(path + ".a" + i, answers[i][0], answers[i][1]), scores[i]));
        }
        return new JobDefinition.Question(q, list);
    }

    private static JobDefinition.Task task(TaskType type, int size, long pay, int xp, int range) {
        return new JobDefinition.Task(type, size, pay, xp, range, Optional.empty(), List.of());
    }

    private static JobDefinition.Entry entry(Component label, Component... parts) {
        return new JobDefinition.Entry(label, List.of(parts));
    }

    private static JobDefinition job(String id, String nameEn, String nameRu, String descEn, String descRu, Item icon,
                                     List<PlotType> workplaces, List<JobRole> employers, JobDefinition.Shift shift,
                                     JobDefinition.Task task, List<JobDefinition.Level> levels,
                                     JobDefinition.Requirements requirements, List<JobDefinition.Question> interview,
                                     int passScore) {
        return new JobDefinition(text(id + ".name", nameEn, nameRu), text(id + ".description", descEn, descRu), icon,
                workplaces, employers, shift, task, levels, requirements, interview, passScore, true);
    }

    private static JobDefinition.Requirements requires(int reputation, boolean noFine, int shifts) {
        return new JobDefinition.Requirements(reputation, noFine, shifts, Optional.empty(), 0);
    }

    // ------------------------------------------------------------------------------------------------ jobs

    private static List<Job> build() {
        // Questions every business owner may ask.
        JobDefinition.Question motivation = question("interview.motivation",
                "Why do you want this job?", "Почему вы хотите эту работу?",
                new String[][]{{"I want to learn it and do it well.", "Хочу научиться и делать всё хорошо."},
                        {"Honestly? I need the money.", "Честно? Нужны деньги."},
                        {"No idea, someone sent me here.", "Понятия не имею, меня сюда отправили."}},
                new int[]{2, 1, -1});
        JobDefinition.Question late = question("interview.late",
                "You are running late for a shift. What do you do?", "Вы опаздываете на смену. Что будете делать?",
                new String[][]{{"Hurry up and warn the team in advance.", "Потороплюсь и заранее предупрежу коллег."},
                        {"Come whenever I come.", "Приду, когда приду."},
                        {"Skip the day and say nothing.", "Пропущу день и ничего не скажу."}},
                new int[]{2, -1, -2});
        JobDefinition.Question teamwork = question("interview.teamwork",
                "A coworker can't keep up. What do you do?", "Коллега не справляется. Ваши действия?",
                new String[][]{{"Offer a hand.", "Предложу помощь."},
                        {"Tell the boss about it.", "Сообщу начальству."},
                        {"Not my problem.", "Это не моя забота."}},
                new int[]{2, 1, -1});

        List<Job> list = new ArrayList<>();

        // Cashier
        list.add(new Job("cashier", job("cashier", "Cashier", "Кассир",
                "Serve the customers who come in from the street: ring up their purchases at the register and give the exact change.",
                "Обслуживайте покупателей, которые заходят с улицы: пробивайте покупки на кассе и выдавайте точную сдачу.",
                Items.GOLD_NUGGET, List.of(PlotType.SHOP, PlotType.CAFE, PlotType.GAS_STATION), List.of(JobRole.SHOPKEEPER),
                new JobDefinition.Shift(8, 16, MON_SAT), task(TaskType.REGISTER, 3, 150L, 2, 64),
                List.of(level("cashier", 0, "Trainee cashier", "Кассир-стажёр", 1_200L, 0, 0),
                        level("cashier", 1, "Cashier", "Кассир", 1_500L, 60, 3),
                        level("cashier", 2, "Senior cashier", "Старший кассир", 1_900L, 180, 8),
                        level("cashier", 3, "Shift supervisor", "Начальник смены", 2_400L, 400, 16)),
                JobDefinition.Requirements.NONE,
                List.of(motivation, late, teamwork,
                        question("cashier.q0", "A customer is 20 cents short. What do you do?",
                                "Покупателю не хватает 20 центов. Что сделаете?",
                                new String[][]{{"Kindly ask them to pay in full or put something back.", "Вежливо попрошу доплатить или вернуть что-то из покупок."},
                                        {"Let it slide and pay it myself.", "Махну рукой и доплачу сам."},
                                        {"Shout at them.", "Накричу на него."}}, new int[]{2, 1, -2}),
                        question("cashier.q1", "How do you hand out change?", "Как вы выдаёте сдачу?",
                                new String[][]{{"Count it back to the customer step by step.", "Отсчитываю покупателю по порядку."},
                                        {"Just hand over a fistful of coins.", "Просто отдаю горсть монет."},
                                        {"Round it in my favour.", "Округляю в свою пользу."}}, new int[]{2, -1, -2})),
                3)));

        // Cook
        Component flour = text("cook.ingredient.flour", "Flour", "Мука");
        Component eggs = text("cook.ingredient.eggs", "Eggs", "Яйца");
        Component milk = text("cook.ingredient.milk", "Milk", "Молоко");
        Component salt = text("cook.ingredient.salt", "Salt", "Соль");
        Component fry = text("cook.ingredient.fry", "Fry", "Обжарить");
        Component boil = text("cook.ingredient.boil", "Boil", "Сварить");
        Component water = text("cook.ingredient.water", "Water", "Вода");
        Component tomatoes = text("cook.ingredient.tomatoes", "Tomatoes", "Помидоры");
        Component cucumbers = text("cook.ingredient.cucumbers", "Cucumbers", "Огурцы");
        Component oil = text("cook.ingredient.oil", "Olive oil", "Оливковое масло");
        Component potatoes = text("cook.ingredient.potatoes", "Potatoes", "Картофель");
        Component carrots = text("cook.ingredient.carrots", "Carrots", "Морковь");
        Component bun = text("cook.ingredient.bun", "Bun", "Булочка");
        Component patty = text("cook.ingredient.patty", "Patty", "Котлета");
        Component cheese = text("cook.ingredient.cheese", "Cheese", "Сыр");
        Component pasta = text("cook.ingredient.pasta", "Pasta", "Макароны");
        Component sauce = text("cook.ingredient.sauce", "Tomato sauce", "Томатный соус");
        List<JobDefinition.Entry> recipes = List.of(
                entry(text("cook.dish.pancakes", "Pancakes", "Блины"), flour, eggs, milk, fry),
                entry(text("cook.dish.omelette", "Omelette", "Омлет"), eggs, milk, salt, fry),
                entry(text("cook.dish.salad", "Garden salad", "Овощной салат"), tomatoes, cucumbers, salt, oil),
                entry(text("cook.dish.soup", "Vegetable soup", "Овощной суп"), water, potatoes, carrots, salt, boil),
                entry(text("cook.dish.burger", "Cheeseburger", "Чизбургер"), bun, patty, cheese, tomatoes, bun),
                entry(text("cook.dish.pasta", "Pasta with sauce", "Макароны с соусом"), water, boil, pasta, sauce));
        list.add(new Job("cook", job("cook", "Cook", "Повар",
                "Cook for the guests of the café: take their orders and add the ingredients in the right order.",
                "Готовьте для гостей кафе: принимайте заказы и добавляйте ингредиенты в правильном порядке.",
                Items.BREAD, List.of(PlotType.CAFE), List.of(JobRole.SHOPKEEPER, JobRole.WAITER),
                new JobDefinition.Shift(10, 18, List.of(1, 2, 3, 4, 5, 6)),
                new JobDefinition.Task(TaskType.COOKING, 1, 200L, 3, 64, Optional.empty(), recipes),
                List.of(level("cook", 0, "Kitchen helper", "Помощник повара", 1_300L, 0, 0),
                        level("cook", 1, "Line cook", "Повар", 1_700L, 70, 3),
                        level("cook", 2, "Sous-chef", "Су-шеф", 2_200L, 200, 8),
                        level("cook", 3, "Head chef", "Шеф-повар", 2_900L, 450, 16)),
                JobDefinition.Requirements.NONE,
                List.of(motivation, late, teamwork,
                        question("cook.q0", "A guest sends a dish back because it is cold.", "Гость вернул блюдо: оно остыло.",
                                new String[][]{{"Apologise and cook it fresh at once.", "Извинюсь и сразу приготовлю заново."},
                                        {"Warm it up in the microwave.", "Разогрею в микроволновке."},
                                        {"Blame the waiter.", "Свалю вину на официанта."}}, new int[]{2, 0, -2}),
                        question("cook.q1", "What matters most in a kitchen?", "Что главное на кухне?",
                                new String[][]{{"Cleanliness and the right order of steps.", "Чистота и правильный порядок действий."},
                                        {"Speed above everything.", "Скорость превыше всего."},
                                        {"Tasting everything myself.", "Самому всё пробовать."}}, new int[]{2, 1, -1})),
                3)));

        // Bank clerk
        list.add(new Job("bank_clerk", job("bank_clerk", "Bank Clerk", "Банковский служащий",
                "Serve bank clients at the counter: count the cash they bring quickly and without mistakes.",
                "Обслуживайте клиентов банка за стойкой: быстро и без ошибок пересчитывайте наличные, которые они приносят.",
                Items.GOLD_INGOT, List.of(PlotType.BANK), List.of(JobRole.BANKER),
                new JobDefinition.Shift(9, 17, WEEKDAYS), task(TaskType.CASH_COUNT, 4, 250L, 3, 64),
                List.of(level("bank_clerk", 0, "Junior clerk", "Младший служащий", 1_600L, 0, 0),
                        level("bank_clerk", 1, "Bank clerk", "Операционист", 2_000L, 80, 3),
                        level("bank_clerk", 2, "Senior teller", "Старший кассир", 2_600L, 220, 8),
                        level("bank_clerk", 3, "Branch manager", "Управляющий отделением", 3_400L, 500, 18)),
                requires(25, true, 0),
                List.of(motivation, late, teamwork,
                        question("bank_clerk.q0", "The till is 10 dollars short at closing time.", "При закрытии в кассе не хватает 10 долларов.",
                                new String[][]{{"Recount and report it right away.", "Пересчитаю и сразу доложу."},
                                        {"Quietly cover it from my wallet.", "Тихо доложу из своего кошелька."},
                                        {"Ignore it.", "Не обращу внимания."}}, new int[]{2, 0, -2}),
                        question("bank_clerk.q1", "A client wants a large withdrawal without ID.", "Клиент хочет снять крупную сумму без документов.",
                                new String[][]{{"Politely ask for ID first.", "Вежливо попрошу документ."},
                                        {"Pay out, they look honest.", "Выдам, он выглядит честным."},
                                        {"Call security at once.", "Сразу вызову охрану."}}, new int[]{2, -2, 0})),
                3)));

        // Teacher
        list.add(new Job("teacher", job("teacher", "Teacher", "Учитель",
                "Teach at the school: students come up to you with arithmetic questions.",
                "Преподавайте в школе: ученики подходят к вам с вопросами по арифметике.",
                Items.BOOK, List.of(PlotType.SCHOOL), List.of(JobRole.TEACHER),
                new JobDefinition.Shift(8, 15, WEEKDAYS), task(TaskType.LESSON, 1, 220L, 3, 64),
                List.of(level("teacher", 0, "Teaching assistant", "Помощник учителя", 1_500L, 0, 0),
                        level("teacher", 1, "Teacher", "Учитель", 1_900L, 80, 3),
                        level("teacher", 2, "Senior teacher", "Старший учитель", 2_500L, 220, 8),
                        level("teacher", 3, "Head teacher", "Завуч", 3_200L, 500, 18)),
                requires(-1_000, false, 2),
                List.of(motivation, late, teamwork,
                        question("teacher.q0", "A student cannot solve a problem.", "Ученик не может решить задачу.",
                                new String[][]{{"Explain it another way, step by step.", "Объясню иначе, по шагам."},
                                        {"Just tell them the answer.", "Просто скажу ответ."},
                                        {"Move on without them.", "Пойду дальше без него."}}, new int[]{2, 0, -1}),
                        question("teacher.q1", "The class is noisy.", "В классе шумно.",
                                new String[][]{{"Calmly win them back with something interesting.", "Спокойно увлеку их чем-нибудь интересным."},
                                        {"Raise my voice.", "Повышу голос."},
                                        {"Let them be.", "Оставлю как есть."}}, new int[]{2, 0, -1})),
                3)));

        // Medic
        List<JobDefinition.Entry> cases = List.of(
                entry(text("medic.symptom.fever", "High fever and chills", "Высокая температура и озноб"),
                        text("medic.treatment.antipyretic", "Antipyretic and fluids", "Жаропонижающее и обильное питьё")),
                entry(text("medic.symptom.cut", "A deep cut on the hand", "Глубокий порез на руке"),
                        text("medic.treatment.bandage", "Disinfect and bandage", "Обработать и перевязать")),
                entry(text("medic.symptom.sprain", "Swollen ankle after a fall", "Опухшая лодыжка после падения"),
                        text("medic.treatment.splint", "Cold compress and a splint", "Холодный компресс и шина")),
                entry(text("medic.symptom.cough", "Dry cough for three days", "Сухой кашель третий день"),
                        text("medic.treatment.syrup", "Cough syrup and warm tea", "Сироп от кашля и тёплый чай")),
                entry(text("medic.symptom.burn", "A burn from a hot pan", "Ожог горячей сковородой"),
                        text("medic.treatment.burn_gel", "Cool water and burn gel", "Прохладная вода и гель от ожогов")),
                entry(text("medic.symptom.allergy", "Itchy rash after eating nuts", "Зудящая сыпь после орехов"),
                        text("medic.treatment.antihistamine", "Antihistamine", "Антигистаминное средство")),
                entry(text("medic.symptom.poisoning", "Stomach ache and nausea after old fish", "Боль в животе и тошнота после несвежей рыбы"),
                        text("medic.treatment.rehydration", "Rehydration salts and rest", "Регидратационный раствор и покой")),
                entry(text("medic.symptom.headache", "Headache after a long day", "Головная боль после долгого дня"),
                        text("medic.treatment.rest", "Rest and a mild painkiller", "Отдых и лёгкое обезболивающее")));
        list.add(new Job("medic", job("medic", "Medic", "Медик",
                "Receive the patients who come to the hospital and choose the right treatment for their symptoms.",
                "Принимайте пациентов, которые приходят в больницу, и подбирайте правильное лечение по симптомам.",
                LCItems.FIRST_AID_KIT.get(), List.of(PlotType.HOSPITAL), List.of(JobRole.DOCTOR, JobRole.NURSE),
                new JobDefinition.Shift(7, 15, EVERY_DAY),
                new JobDefinition.Task(TaskType.DIAGNOSIS, 1, 300L, 4, 64, Optional.empty(), cases),
                List.of(level("medic", 0, "Orderly", "Санитар", 1_700L, 0, 0),
                        level("medic", 1, "Paramedic", "Фельдшер", 2_200L, 90, 3),
                        level("medic", 2, "Nurse", "Старший фельдшер", 2_800L, 250, 9),
                        level("medic", 3, "Doctor", "Врач", 3_800L, 550, 20)),
                requires(-1_000, true, 4),
                List.of(motivation, late, teamwork,
                        question("medic.q0", "Two patients arrive at the same time.", "Одновременно поступили два пациента.",
                                new String[][]{{"First check who is worse off.", "Сначала проверю, кому хуже."},
                                        {"First come, first served.", "Кто первый пришёл, того и лечу."},
                                        {"Wait for a doctor.", "Подожду врача."}}, new int[]{2, 0, -1}),
                        question("medic.q1", "You are not sure about a treatment.", "Вы не уверены в лечении.",
                                new String[][]{{"Ask a senior colleague.", "Спрошу старшего коллегу."},
                                        {"Make a guess.", "Попробую наугад."},
                                        {"Check the reference book twice.", "Дважды сверюсь со справочником."}}, new int[]{2, -2, 1})),
                3)));

        // Police officer
        List<JobDefinition.Entry> reports = List.of(
                entry(text("police_officer.report.wallet", "A wallet was stolen at the bus stop", "На остановке украли кошелёк"),
                        text("police_officer.reaction.statement", "Take a statement and the description of the thief", "Принять заявление и приметы вора")),
                entry(text("police_officer.report.lost_child", "A child has lost their parents in the park", "Ребёнок потерялся в парке"),
                        text("police_officer.reaction.stay_with_child", "Stay with the child and call the parents", "Остаться с ребёнком и вызвать родителей")),
                entry(text("police_officer.report.noise", "The neighbours play loud music at night", "Соседи ночью громко включают музыку"),
                        text("police_officer.reaction.warn", "Visit them and give a warning", "Зайти к ним и сделать предупреждение")),
                entry(text("police_officer.report.accident", "Two cars crashed at the crossing", "На перекрёстке столкнулись две машины"),
                        text("police_officer.reaction.secure", "Secure the scene and call an ambulance", "Оградить место и вызвать скорую")),
                entry(text("police_officer.report.directions", "A tourist cannot find the town hall", "Турист не может найти мэрию"),
                        text("police_officer.reaction.directions", "Explain the way to the town hall", "Объяснить дорогу до мэрии")),
                entry(text("police_officer.report.suspicious", "Someone keeps trying car doors on the street", "Кто-то дёргает двери машин на улице"),
                        text("police_officer.reaction.check", "Go there and check the person's papers", "Пройти туда и проверить документы")),
                entry(text("police_officer.report.cat", "A cat is stuck on a high branch", "Кошка застряла на высокой ветке"),
                        text("police_officer.reaction.firefighters", "Call the fire brigade to get it down", "Вызвать пожарных, чтобы её сняли")),
                entry(text("police_officer.report.found_bag", "Someone left a bag on a bench", "Кто-то оставил сумку на скамейке"),
                        text("police_officer.reaction.lost_property", "Take it to lost property", "Отнести её в бюро находок")));
        list.add(new Job("police_officer", job("police_officer", "Police Officer", "Полицейский",
                "Patrol the city: walk the patrol route, check every point on it and help citizens who come to you.",
                "Патрулируйте город: пройдите маршрут патруля, проверьте каждую точку и помогайте жителям, которые к вам обращаются.",
                Items.IRON_SWORD, List.of(PlotType.POLICE_STATION), List.of(JobRole.POLICE_OFFICER),
                new JobDefinition.Shift(14, 22, EVERY_DAY),
                new JobDefinition.Task(TaskType.PATROL, 5, 300L, 4, 72, Optional.empty(), reports),
                List.of(level("police_officer", 0, "Cadet", "Курсант", 1_700L, 0, 0),
                        level("police_officer", 1, "Patrol officer", "Патрульный", 2_200L, 90, 3),
                        level("police_officer", 2, "Sergeant", "Сержант", 2_900L, 250, 9),
                        level("police_officer", 3, "Detective", "Детектив", 3_700L, 550, 20)),
                requires(100, true, 0),
                List.of(motivation, late, teamwork,
                        question("police_officer.q0", "You see a petty theft.", "Вы видите мелкую кражу.",
                                new String[][]{{"Stop it calmly and follow procedure.", "Спокойно пресеку и всё оформлю по правилам."},
                                        {"Chase them with sirens wailing.", "Погонюсь с включённой сиреной."},
                                        {"Look the other way.", "Отвернусь."}}, new int[]{2, 0, -2}),
                        question("police_officer.q1", "A citizen asks for directions during your patrol.", "Во время патруля житель спрашивает дорогу.",
                                new String[][]{{"Help politely.", "Вежливо помогу."},
                                        {"Say I'm busy.", "Скажу, что нет времени."},
                                        {"Wave somewhere over there.", "Махну рукой куда-то туда."}}, new int[]{2, -1, 0})),
                3)));

        // Courier
        list.add(new Job("courier", job("courier", "Courier", "Курьер",
                "Deliver parcels from the warehouse to the addresses on the route and hand each one to the recipient who comes to the door. Friends on the same shift share the route.",
                "Развозите посылки со склада по адресам маршрута и вручайте каждую получателю, который выходит к двери. Друзья на той же смене делят маршрут.",
                Items.CHEST, List.of(PlotType.WAREHOUSE, PlotType.FACTORY), List.of(JobRole.WAREHOUSE_WORKER),
                new JobDefinition.Shift(8, 16, MON_SAT), task(TaskType.DELIVERY, 5, 250L, 3, 96),
                List.of(level("courier", 0, "Junior courier", "Младший курьер", 1_100L, 0, 0),
                        level("courier", 1, "Courier", "Курьер", 1_400L, 60, 3),
                        level("courier", 2, "Senior courier", "Старший курьер", 1_800L, 180, 8),
                        level("courier", 3, "Logistics coordinator", "Координатор логистики", 2_300L, 400, 16)),
                JobDefinition.Requirements.NONE,
                List.of(motivation, late, teamwork,
                        question("courier.q0", "The address on a parcel is wrong.", "На посылке неверный адрес.",
                                new String[][]{{"Contact the sender and check.", "Свяжусь с отправителем и уточню."},
                                        {"Leave it at any door.", "Оставлю у любой двери."},
                                        {"Bring it back tomorrow.", "Привезу обратно завтра."}}, new int[]{2, -2, 0}),
                        question("courier.q1", "It starts to rain on your route.", "На маршруте начался дождь.",
                                new String[][]{{"Keep the parcels dry and carry on.", "Укрою посылки и продолжу."},
                                        {"Wait under a roof.", "Пережду под крышей."},
                                        {"Go home.", "Пойду домой."}}, new int[]{2, 0, -2})),
                3)));

        // Construction worker
        list.add(new Job("construction_worker", job("construction_worker", "Construction Worker", "Строитель",
                "Build wall sections at the marked spots of the building site. A supplier brings more bricks when you run low. Work together with friends.",
                "Стройте участки стен в отмеченных местах стройплощадки. Когда кирпич заканчивается, поставщик привозит ещё. Работайте вместе с друзьями.",
                Items.BRICKS, List.of(PlotType.FACTORY, PlotType.WAREHOUSE, PlotType.PARKING_LOT), List.of(JobRole.FACTORY_WORKER),
                new JobDefinition.Shift(7, 15, WEEKDAYS),
                new JobDefinition.Task(TaskType.CONSTRUCTION, 12, 60L, 1, 64, Optional.of(Items.BRICKS), List.of()),
                List.of(level("construction_worker", 0, "Laborer", "Разнорабочий", 1_300L, 0, 0),
                        level("construction_worker", 1, "Mason", "Каменщик", 1_700L, 70, 3),
                        level("construction_worker", 2, "Foreman", "Прораб", 2_300L, 200, 8),
                        level("construction_worker", 3, "Site manager", "Начальник участка", 3_000L, 450, 18)),
                JobDefinition.Requirements.NONE,
                List.of(motivation, late, teamwork,
                        question("construction_worker.q0", "You notice a crack in fresh brickwork.", "Вы заметили трещину в свежей кладке.",
                                new String[][]{{"Stop and tell the foreman.", "Остановлюсь и скажу прорабу."},
                                        {"Cover it with plaster.", "Замажу штукатуркой."},
                                        {"Keep laying bricks.", "Продолжу класть кирпич."}}, new int[]{2, -1, -2}),
                        question("construction_worker.q1", "When do you wear a hard hat?", "Когда вы носите каску?",
                                new String[][]{{"Always, from the first minute.", "Всегда, с первой минуты."},
                                        {"Only when the boss is around.", "Только когда рядом начальник."},
                                        {"When it isn't too hot.", "Когда не слишком жарко."}}, new int[]{2, -1, 0})),
                3)));

        // Janitor
        list.add(new Job("janitor", job("janitor", "Janitor", "Уборщик",
                "Keep public buildings clean in the evening: pick up the litter in the building and help visitors who report a mess. Friends share the round.",
                "Поддерживайте чистоту в общественных зданиях по вечерам: собирайте мусор в здании и помогайте посетителям, которые сообщают о беспорядке. Друзья делят обход.",
                Items.BRUSH, List.of(PlotType.SCHOOL, PlotType.HOSPITAL, PlotType.CITY_HALL, PlotType.HOTEL, PlotType.JOB_CENTER,
                        PlotType.BANK, PlotType.POLICE_STATION),
                List.of(JobRole.RECEPTIONIST, JobRole.CLERK, JobRole.MAYOR),
                new JobDefinition.Shift(16, 24, MON_SAT), task(TaskType.CLEANING, 8, 80L, 1, 64),
                List.of(level("janitor", 0, "Cleaner", "Уборщик-стажёр", 1_000L, 0, 0),
                        level("janitor", 1, "Janitor", "Уборщик", 1_300L, 50, 3),
                        level("janitor", 2, "Senior janitor", "Старший уборщик", 1_650L, 150, 8),
                        level("janitor", 3, "Facilities manager", "Завхоз", 2_200L, 350, 16)),
                JobDefinition.Requirements.NONE,
                List.of(motivation, late, teamwork,
                        question("janitor.q0", "You find a lost wallet while cleaning.", "Во время уборки вы нашли чей-то кошелёк.",
                                new String[][]{{"Hand it in at reception.", "Отдам на ресепшен."},
                                        {"Leave it where it is.", "Оставлю там, где лежит."},
                                        {"Keep it.", "Оставлю себе."}}, new int[]{2, 0, -3}),
                        question("janitor.q1", "The floor you just mopped is wet.", "Только что вымытый пол ещё мокрый.",
                                new String[][]{{"Put up a warning sign.", "Поставлю предупреждающую табличку."},
                                        {"Hope nobody slips.", "Понадеюсь, что никто не поскользнётся."},
                                        {"Dry it a little later.", "Протру чуть позже."}}, new int[]{2, -2, 0})),
                3)));

        // Farmer (hired only at the Job Center)
        list.add(new Job("farmer", job("farmer", "Farmer", "Фермер",
                "Harvest ripe crops on the gardens around the park in the morning and sell some of the harvest to buyers who come by; the beds are replanted automatically.",
                "По утрам собирайте спелый урожай на грядках вокруг парка и продавайте часть урожая покупателям, которые приходят на ферму; грядки засеиваются заново автоматически.",
                Items.WHEAT, List.of(PlotType.PARK), List.of(),
                new JobDefinition.Shift(6, 14, EVERY_DAY), task(TaskType.HARVEST, 1, 40L, 1, 64),
                List.of(level("farmer", 0, "Farmhand", "Батрак", 1_000L, 0, 0),
                        level("farmer", 1, "Gardener", "Садовник", 1_300L, 50, 3),
                        level("farmer", 2, "Farmer", "Фермер", 1_700L, 150, 8),
                        level("farmer", 3, "Farm manager", "Управляющий фермой", 2_200L, 350, 16)),
                JobDefinition.Requirements.NONE, List.of(), 0)));
        return list;
    }
}
