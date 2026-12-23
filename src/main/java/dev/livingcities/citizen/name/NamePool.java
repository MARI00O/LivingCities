package dev.livingcities.citizen.name;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.citizen.Gender;
import net.minecraft.util.ExtraCodecs;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A datapack name pool: {@code data/<namespace>/livingcities/name_pool/<name>.json}.
 * <pre>{@code
 * {
 *   "languages": ["ru_ru"],
 *   "male": ["Иван", ...], "female": ["Анна", ...],
 *   "surnames": ["Иванов", ...], "surnames_female": ["Иванова", ...]
 * }
 * }</pre>
 * {@code surnames_female} is optional (defaults to {@code surnames}); when present it should have the same order
 * as {@code surnames}, so a family shares the surname index.
 *
 * @param languages Minecraft language codes that use this pool, e.g. {@code en_us}
 */
public record NamePool(List<String> languages, List<String> male, List<String> female, List<String> surnames,
                       Optional<List<String>> surnamesFemale) {
    private static final Codec<List<String>> NAMES = ExtraCodecs.nonEmptyList(ExtraCodecs.NON_EMPTY_STRING.listOf());

    public static final Codec<NamePool> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().optionalFieldOf("languages", List.of()).forGetter(NamePool::languages),
            NAMES.fieldOf("male").forGetter(NamePool::male),
            NAMES.fieldOf("female").forGetter(NamePool::female),
            NAMES.fieldOf("surnames").forGetter(NamePool::surnames),
            NAMES.optionalFieldOf("surnames_female").forGetter(NamePool::surnamesFemale)
    ).apply(instance, NamePool::new));

    public NamePool {
        languages = languages.stream().map(code -> code.toLowerCase(Locale.ROOT)).toList();
        male = List.copyOf(male);
        female = List.copyOf(female);
        surnames = List.copyOf(surnames);
        surnamesFemale = surnamesFemale.map(List::copyOf);
    }

    public boolean supports(String language) {
        return languages.contains(language);
    }

    /** "First Last" for the given indices. */
    public String format(CitizenName name, Gender gender) {
        List<String> firstNames = gender == Gender.FEMALE ? female : male;
        List<String> lastNames = gender == Gender.FEMALE ? surnamesFemale.orElse(surnames) : surnames;
        return firstNames.get(name.first() % firstNames.size()) + " " + lastNames.get(name.last() % lastNames.size());
    }
}
