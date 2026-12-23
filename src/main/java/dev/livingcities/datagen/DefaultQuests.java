package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.dialogue.DialogueCondition;
import dev.livingcities.dialogue.PlaceKind;
import dev.livingcities.quest.ItemRequirement;
import dev.livingcities.quest.QuestDefinition;
import dev.livingcities.quest.QuestObjective;
import dev.livingcities.quest.QuestReward;
import dev.livingcities.registry.LCDatapackRegistries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The built-in quests ({@code data/livingcities/livingcities/quest/*.json}) and the English and Russian texts of
 * their titles, descriptions, parcel names and pet names. Money rewards are in cents.
 */
public final class DefaultQuests {
    private static final String PREFIX = "quest." + LivingCities.MOD_ID + ".";
    private static final List<DefaultDialogues.Text> TEXTS = new ArrayList<>();

    private static final Component PARCEL = text("item.parcel", "Parcel", "Посылка");
    private static final Component LETTER = text("item.letter", "Letter", "Письмо");
    private static final Component LUNCH_BOX = text("item.lunch_box", "Lunch box", "Ланч-бокс");
    private static final Component CAT = text("pet.cat", "Whiskers the cat", "Кот Барсик");
    private static final Component DOG = text("pet.dog", "Rex the dog", "Пёс Шарик");
    private static final Component RABBIT = text("pet.rabbit", "Fluffy the rabbit", "Кролик Пушок");

    private static final List<Quest> QUESTS = List.of(
            new Quest("deliver_parcel", "Special Delivery", "Особая доставка",
                    "I have a parcel for someone in town. Could you take it to them? Talk to them to hand it over.",
                    "У меня посылка для одного жителя. Отнесёте её? Поговорите с получателем, чтобы её отдать.",
                    new QuestObjective.Delivery(PARCEL), reward(2_500L, 5, 6), List.of(), 1.5F, 2, 2),
            new Quest("deliver_letter", "A Letter for a Friend", "Письмо для друга",
                    "Would you bring this letter to a friend of mine? It's important to me.",
                    "Не отнесёте это письмо моему другу? Для меня это важно.",
                    new QuestObjective.Delivery(LETTER), reward(1_500L, 3, 5), List.of(), 1.0F, 2, 2),
            new Quest("deliver_lunch", "Forgotten Lunch", "Забытый обед",
                    "Someone forgot their lunch box at my place. Please take it to them before they get hungry!",
                    "Кто-то забыл у меня свой ланч-бокс. Пожалуйста, отнесите его, пока хозяин не проголодался!",
                    new QuestObjective.Delivery(LUNCH_BOX), reward(2_000L, 4, 6),
                    List.of(age(AgeGroup.ADULT, AgeGroup.ELDER)), 1.0F, 1, 2),
            new Quest("fetch_bread", "Bread for Dinner", "Хлеб к ужину",
                    "I'm hosting a big dinner tonight and ran out of bread. Could you bring me 6 loaves?",
                    "Сегодня у меня большой ужин, а хлеб закончился. Принесёте 6 буханок?",
                    new QuestObjective.Fetch(items(Ingredient.of(Items.BREAD), 6)), reward(3_000L, 4, 6),
                    List.of(age(AgeGroup.ADULT, AgeGroup.ELDER)), 1.0F, 2, 3),
            new Quest("fetch_flowers", "A Bunch of Flowers", "Букет цветов",
                    "I'd like to brighten up my home. Could you pick 5 flowers for me?",
                    "Хочется украсить дом. Соберёте для меня 5 цветов?",
                    new QuestObjective.Fetch(items(Ingredient.of(ItemTags.SMALL_FLOWERS), 5)), reward(2_000L, 3, 8),
                    List.of(age(AgeGroup.ADULT, AgeGroup.ELDER)), 1.0F, 2, 3),
            new Quest("fetch_logs", "Firewood", "Дрова",
                    "Winter nights get cold. Could you bring me 16 logs of any wood?",
                    "Зимние ночи холодные. Принесёте мне 16 брёвен любого дерева?",
                    new QuestObjective.Fetch(items(Ingredient.of(ItemTags.LOGS), 16)), reward(4_000L, 5, 6),
                    List.of(age(AgeGroup.ADULT, AgeGroup.ELDER)), 1.0F, 3, 3),
            new Quest("fetch_coal", "Coal for the Stove", "Уголь для печки",
                    "My old stove needs fuel. Please bring me 8 pieces of coal or charcoal.",
                    "Моей старой печке нужно топливо. Принесите, пожалуйста, 8 штук угля или древесного угля.",
                    new QuestObjective.Fetch(items(Ingredient.of(ItemTags.COALS), 8)), reward(2_500L, 5, 8),
                    List.of(age(AgeGroup.ELDER)), 1.5F, 2, 3),
            new Quest("fetch_cookies", "Cookie Craving", "Хочу печенья",
                    "Psst! I really, really want cookies. Can you bring me 4? I'll give you my pocket money!",
                    "Псс! Мне очень-очень хочется печенья. Принесёшь 4 штуки? Отдам свои карманные деньги!",
                    new QuestObjective.Fetch(items(Ingredient.of(Items.COOKIE), 4)),
                    new QuestReward(500L, 3, 12, List.of(new ItemStack(Items.POPPY))),
                    List.of(age(AgeGroup.CHILD)), 2.0F, 1, 2),
            new Quest("lost_cat", "The Lost Cat", "Пропавший кот",
                    "My cat ran away! It's somewhere nearby. Please find it, catch it (right-click) and bring it back to me.",
                    "Мой кот убежал! Он где-то неподалёку. Найдите его, поймайте (правый клик) и приведите ко мне.",
                    new QuestObjective.LostPet(EntityType.CAT, CAT), reward(3_500L, 6, 10),
                    List.of(age(AgeGroup.ADULT, AgeGroup.ELDER)), 1.0F, 2, 4),
            new Quest("lost_dog", "Where Is Rex?", "Где Шарик?",
                    "My dog chased a squirrel and never came back. Can you find him and bring him home?",
                    "Мой пёс погнался за белкой и не вернулся. Найдёте его и приведёте домой?",
                    new QuestObjective.LostPet(EntityType.WOLF, DOG), reward(4_000L, 6, 10),
                    List.of(age(AgeGroup.ADULT)), 1.0F, 2, 4),
            new Quest("lost_rabbit", "Fluffy Is Missing", "Пушок потерялся",
                    "My bunny hopped out of his box! Please find him, I miss him so much!",
                    "Мой кролик выпрыгнул из коробки! Найди его, пожалуйста, я так скучаю!",
                    new QuestObjective.LostPet(EntityType.RABBIT, RABBIT),
                    new QuestReward(1_000L, 5, 15, List.of(new ItemStack(Items.CARROT, 3))),
                    List.of(age(AgeGroup.CHILD)), 2.0F, 2, 4),
            new Quest("fix_register", "Broken Register", "Сломанная касса",
                    "The cash register at my workplace is broken. Bring 2 iron ingots and 1 redstone dust and fix it (right-click the marked block).",
                    "На работе сломалась касса. Возьмите 2 железных слитка и 1 красную пыль и почините её (правый клик по отмеченному блоку).",
                    new QuestObjective.Fix(PlaceKind.WORKPLACE, List.of(items(Ingredient.of(Items.IRON_INGOT), 2),
                            items(Ingredient.of(Items.REDSTONE), 1))), reward(4_500L, 6, 8),
                    List.of(occupation(Occupation.SHOPKEEPER, Occupation.WORKER), new DialogueCondition.HasWorkplaceCondition(true)),
                    1.0F, 2, 4),
            new Quest("fix_pipe", "Leaky Pipe", "Протекающая труба",
                    "A pipe in my house is leaking. Bring 3 copper ingots and fix it for me (right-click the marked block).",
                    "У меня дома протекает труба. Возьмите 3 медных слитка и почините её (правый клик по отмеченному блоку).",
                    new QuestObjective.Fix(PlaceKind.HOME, List.of(items(Ingredient.of(Items.COPPER_INGOT), 3))), reward(4_000L, 5, 8),
                    List.of(age(AgeGroup.ADULT, AgeGroup.ELDER), new DialogueCondition.HasHomeCondition(true)), 1.0F, 2, 4),
            new Quest("fix_bench", "Wobbly Bench", "Шаткая скамейка",
                    "The park bench nearby wobbles terribly. Bring 4 planks and 2 iron nuggets and fix it (right-click the bench).",
                    "Скамейка в парке ужасно шатается. Возьмите 4 доски и 2 железных самородка и почините её (правый клик по скамейке).",
                    new QuestObjective.Fix(PlaceKind.BENCH, List.of(items(Ingredient.of(ItemTags.PLANKS), 4),
                            items(Ingredient.of(Items.IRON_NUGGET), 2))), reward(3_000L, 8, 6),
                    List.of(age(AgeGroup.ADULT, AgeGroup.ELDER)), 1.0F, 2, 3),
            new Quest("escort_shop", "A Walk to the Shop", "Прогулка до магазина",
                    "I need to buy a few things, but I don't like walking alone. Would you walk me to the shop?",
                    "Мне нужно кое-что купить, но одному ходить не хочется. Проводите меня до магазина?",
                    new QuestObjective.Escort(PlaceKind.SHOP), reward(3_000L, 8, 10),
                    List.of(age(AgeGroup.ELDER)), 1.5F, 1, 3),
            new Quest("escort_atm", "To the ATM", "До банкомата",
                    "My pension has arrived. Could you walk me to the ATM? It's safer with company.",
                    "Пришла пенсия. Проводите меня до банкомата? С компанией как-то спокойнее.",
                    new QuestObjective.Escort(PlaceKind.ATM), reward(2_500L, 6, 8),
                    List.of(age(AgeGroup.ELDER)), 1.0F, 1, 3),
            new Quest("escort_home", "Walk Me Home", "Проводи меня домой",
                    "It's getting late and I'm a little scared to go home alone. Will you walk me home?",
                    "Уже поздно, и мне немного страшно идти домой одному. Проводишь меня до дома?",
                    new QuestObjective.Escort(PlaceKind.HOME), reward(2_000L, 6, 10),
                    List.of(age(AgeGroup.CHILD), new DialogueCondition.HasHomeCondition(true)), 1.5F, 1, 3)
    );

    private DefaultQuests() {
    }

    public static void bootstrap(BootstrapContext<QuestDefinition> context) {
        for (Quest quest : QUESTS) {
            context.register(ResourceKey.create(LCDatapackRegistries.QUEST, LivingCities.id(quest.id())), quest.definition());
        }
    }

    /** Titles, descriptions, parcel names and pet names of all built-in quests. */
    public static List<DefaultDialogues.Text> texts() {
        List<DefaultDialogues.Text> texts = new ArrayList<>(TEXTS);
        for (Quest quest : QUESTS) {
            texts.add(new DefaultDialogues.Text(PREFIX + quest.id() + ".title", quest.titleEn(), quest.titleRu()));
            texts.add(new DefaultDialogues.Text(PREFIX + quest.id() + ".description", quest.descriptionEn(), quest.descriptionRu()));
        }
        return Collections.unmodifiableList(texts);
    }

    private record Quest(String id, String titleEn, String titleRu, String descriptionEn, String descriptionRu,
                         QuestObjective objective, QuestReward reward, List<DialogueCondition> conditions,
                         float weight, int timeLimitDays, int cooldownDays) {
        QuestDefinition definition() {
            return new QuestDefinition(Component.translatable(PREFIX + id + ".title"),
                    Component.translatable(PREFIX + id + ".description"), objective, reward, conditions, weight,
                    timeLimitDays, cooldownDays);
        }
    }

    private static Component text(String path, String en, String ru) {
        TEXTS.add(new DefaultDialogues.Text(PREFIX + path, en, ru));
        return Component.translatable(PREFIX + path);
    }

    private static QuestReward reward(long money, int reputation, int friendship) {
        return new QuestReward(money, reputation, friendship, List.of());
    }

    private static ItemRequirement items(Ingredient ingredient, int count) {
        return new ItemRequirement(ingredient, count);
    }

    private static DialogueCondition age(AgeGroup... groups) {
        return new DialogueCondition.AgeCondition(List.of(groups));
    }

    private static DialogueCondition occupation(Occupation... occupations) {
        return new DialogueCondition.OccupationCondition(List.of(occupations));
    }
}
