package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.name.NamePool;
import dev.livingcities.registry.LCDatapackRegistries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;

import java.util.List;
import java.util.Optional;

/**
 * Built-in citizen name pools, generated to {@code data/livingcities/livingcities/name_pool/}. A citizen stores
 * only name indices, so the same citizen is shown with an English name to English players and with a Russian
 * name to Russian players. Datapacks can replace these files or add pools for more languages.
 */
public final class DefaultNamePools {
    public static final ResourceKey<NamePool> EN = ResourceKey.create(LCDatapackRegistries.NAME_POOL, LivingCities.id("en"));
    public static final ResourceKey<NamePool> RU = ResourceKey.create(LCDatapackRegistries.NAME_POOL, LivingCities.id("ru"));

    private DefaultNamePools() {
    }

    public static void bootstrap(BootstrapContext<NamePool> context) {
        context.register(EN, new NamePool(
                List.of("en_us", "en_gb", "en_ca", "en_au", "en_nz"),
                List.of("James", "John", "Robert", "Michael", "William", "David", "Richard", "Joseph", "Thomas", "Charles",
                        "Daniel", "Matthew", "Anthony", "Mark", "Steven", "Paul", "Andrew", "Joshua", "Kevin", "Brian",
                        "George", "Edward", "Ryan", "Jacob", "Gary", "Nicholas", "Eric", "Jonathan", "Peter", "Henry",
                        "Samuel", "Benjamin", "Jack", "Oliver", "Harry", "Leo", "Oscar", "Lucas", "Ethan", "Noah"),
                List.of("Mary", "Patricia", "Jennifer", "Linda", "Elizabeth", "Barbara", "Susan", "Jessica", "Sarah", "Karen",
                        "Lisa", "Nancy", "Betty", "Sandra", "Margaret", "Ashley", "Emily", "Donna", "Michelle", "Amanda",
                        "Melissa", "Rebecca", "Laura", "Emma", "Olivia", "Sophia", "Grace", "Chloe", "Lucy", "Hannah",
                        "Alice", "Rose", "Ella", "Amelia", "Mia", "Charlotte", "Isabella", "Abigail", "Megan", "Julia"),
                List.of("Smith", "Johnson", "Williams", "Brown", "Jones", "Miller", "Davis", "Wilson", "Anderson", "Taylor",
                        "Thomas", "Moore", "Martin", "Jackson", "Thompson", "White", "Harris", "Clark", "Lewis", "Robinson",
                        "Walker", "Young", "Allen", "King", "Wright", "Scott", "Hill", "Green", "Adams", "Baker",
                        "Nelson", "Carter", "Mitchell", "Roberts", "Turner", "Phillips", "Campbell", "Parker", "Evans", "Edwards",
                        "Collins", "Stewart", "Morris", "Murphy", "Cook", "Rogers", "Morgan", "Cooper", "Peterson", "Reed"),
                Optional.empty()));

        context.register(RU, new NamePool(
                List.of("ru_ru"),
                List.of("Александр", "Дмитрий", "Максим", "Сергей", "Андрей", "Алексей", "Артём", "Илья", "Кирилл", "Михаил",
                        "Никита", "Матвей", "Роман", "Егор", "Арсений", "Иван", "Денис", "Евгений", "Даниил", "Тимофей",
                        "Владислав", "Игорь", "Владимир", "Павел", "Руслан", "Марк", "Константин", "Тимур", "Олег", "Ярослав",
                        "Антон", "Николай", "Глеб", "Данила", "Савелий", "Вадим", "Степан", "Юрий", "Богдан", "Фёдор"),
                List.of("Анастасия", "Мария", "Анна", "Виктория", "Екатерина", "Наталья", "Марина", "Полина", "София", "Дарья",
                        "Алиса", "Ксения", "Александра", "Елена", "Ольга", "Татьяна", "Ирина", "Юлия", "Светлана", "Вероника",
                        "Арина", "Варвара", "Валерия", "Елизавета", "Кристина", "Алина", "Ангелина", "Маргарита", "Ульяна", "Людмила",
                        "Надежда", "Галина", "Василиса", "Милана", "Ева", "Яна", "Любовь", "Валентина", "Диана", "Софья"),
                List.of("Иванов", "Смирнов", "Кузнецов", "Попов", "Васильев", "Петров", "Соколов", "Михайлов", "Новиков", "Фёдоров",
                        "Морозов", "Волков", "Алексеев", "Лебедев", "Семёнов", "Егоров", "Павлов", "Козлов", "Степанов", "Николаев",
                        "Орлов", "Андреев", "Макаров", "Никитин", "Захаров", "Зайцев", "Соловьёв", "Борисов", "Яковлев", "Григорьев",
                        "Романов", "Воробьёв", "Сергеев", "Кузьмин", "Фролов", "Александров", "Дмитриев", "Королёв", "Гусев", "Киселёв",
                        "Ильин", "Максимов", "Поляков", "Сорокин", "Виноградов", "Ковалёв", "Белов", "Медведев", "Антонов", "Тарасов"),
                Optional.of(List.of("Иванова", "Смирнова", "Кузнецова", "Попова", "Васильева", "Петрова", "Соколова", "Михайлова", "Новикова", "Фёдорова",
                        "Морозова", "Волкова", "Алексеева", "Лебедева", "Семёнова", "Егорова", "Павлова", "Козлова", "Степанова", "Николаева",
                        "Орлова", "Андреева", "Макарова", "Никитина", "Захарова", "Зайцева", "Соловьёва", "Борисова", "Яковлева", "Григорьева",
                        "Романова", "Воробьёва", "Сергеева", "Кузьмина", "Фролова", "Александрова", "Дмитриева", "Королёва", "Гусева", "Киселёва",
                        "Ильина", "Максимова", "Полякова", "Сорокина", "Виноградова", "Ковалёва", "Белова", "Медведева", "Антонова", "Тарасова"))));
    }
}
