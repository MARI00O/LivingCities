package dev.livingcities.city;

import dev.livingcities.city.data.CityRecord;
import net.minecraft.util.RandomSource;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Generates city names in English and Russian together: an English place name built from a root and an ending, and
 * its Russian transliteration built from the matching parts (e.g. "Riverdale" / "Ривердейл").
 */
public final class CityNames {
    /** Roots as {English, Russian}. */
    private static final String[][] ROOTS = {
            {"Ash", "Эш"}, {"Oak", "Оук"}, {"Elm", "Элм"}, {"Maple", "Мейпл"}, {"Cedar", "Сидар"}, {"Pine", "Пайн"},
            {"Willow", "Уиллоу"}, {"Birch", "Бёрч"}, {"Stone", "Стоун"}, {"River", "Ривер"}, {"Lake", "Лейк"},
            {"Hill", "Хилл"}, {"Brook", "Брук"}, {"Fair", "Фэр"}, {"Green", "Грин"}, {"Silver", "Сильвер"},
            {"Gold", "Голд"}, {"Red", "Ред"}, {"North", "Норт"}, {"South", "Саут"}, {"East", "Ист"}, {"West", "Уэст"},
            {"Spring", "Спринг"}, {"Clear", "Клир"}, {"Bright", "Брайт"}, {"Mill", "Милл"}, {"Rose", "Роуз"},
            {"Kings", "Кингс"}, {"Queens", "Квинс"}, {"Glen", "Глен"}, {"Har", "Хар"}, {"Wex", "Уэкс"},
            {"Bel", "Бел"}, {"Marl", "Марл"}, {"Crow", "Кроу"}, {"Hawk", "Хоук"}, {"Wolf", "Вулф"}, {"Bay", "Бэй"},
            {"Sand", "Сэнд"}, {"Frost", "Фрост"}, {"Sun", "Сан"}, {"Cliff", "Клифф"}, {"Ever", "Эвер"}, {"Wind", "Винд"}
    };
    /** Endings as {English, Russian}. */
    private static final String[][] ENDINGS = {
            {"ton", "тон"}, {"ville", "вилль"}, {"field", "филд"}, {"ford", "форд"}, {"burg", "бург"},
            {"dale", "дейл"}, {"wood", "вуд"}, {"port", "порт"}, {"view", "вью"}, {"haven", "хейвен"},
            {"bridge", "бридж"}, {"side", "сайд"}, {"ridge", "ридж"}, {"crest", "крест"}, {"wick", "уик"},
            {"borough", "боро"}, {"stead", "стед"}, {"more", "мор"}, {"land", "ленд"}, {"grove", "гроув"},
            {"bury", "бери"}, {"ham", "хэм"}, {"mouth", "мут"}, {"chester", "честер"}
    };
    private static final String[][] PREFIXES = {{"New ", "Нью-"}, {"Port ", "Порт-"}, {"Fort ", "Форт-"}};
    private static final String[] NUMERALS = {"II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private CityNames() {
    }

    /** A name pair {English, Russian} not used by any of the given cities. */
    public static String[] unique(RandomSource random, Collection<CityRecord> existing) {
        Set<String> used = new HashSet<>();
        for (CityRecord city : existing) {
            used.add(city.nameEn().toLowerCase(Locale.ROOT));
        }
        String[] name = random(random);
        for (int attempt = 0; attempt < 64 && used.contains(name[0].toLowerCase(Locale.ROOT)); attempt++) {
            name = random(random);
        }
        String[] base = name;
        for (int i = 0; i < NUMERALS.length && used.contains(name[0].toLowerCase(Locale.ROOT)); i++) {
            name = new String[]{base[0] + " " + NUMERALS[i], base[1] + " " + NUMERALS[i]};
        }
        return name;
    }

    private static String[] random(RandomSource random) {
        String[] root = ROOTS[random.nextInt(ROOTS.length)];
        String[] ending = ENDINGS[random.nextInt(ENDINGS.length)];
        while (root[0].toLowerCase(Locale.ROOT).endsWith(ending[0]) || ending[0].startsWith(root[0].toLowerCase(Locale.ROOT))) {
            ending = ENDINGS[random.nextInt(ENDINGS.length)];
        }
        String en = root[0] + ending[0];
        String ru = root[1] + ending[1];
        if (random.nextInt(10) == 0) {
            String[] prefix = PREFIXES[random.nextInt(PREFIXES.length)];
            en = prefix[0] + en;
            ru = prefix[1] + ru;
        }
        return new String[]{en, ru};
    }
}
