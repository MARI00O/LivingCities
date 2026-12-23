package dev.livingcities.datagen;

import dev.livingcities.city.UnitType;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.JobRole;
import dev.livingcities.city.FurnitureKind;
import dev.livingcities.city.District;
import dev.livingcities.city.CityStyle;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.DialogueTopic;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.MoodLevel;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.citizen.marker.MarkerMode;
import dev.livingcities.lang.Translatable;
import dev.livingcities.crime.CrimeType;
import dev.livingcities.dialogue.DialogueLibrary;
import dev.livingcities.dialogue.DialogueOption;
import dev.livingcities.dialogue.PlaceKind;
import dev.livingcities.social.CityRef;
import dev.livingcities.social.Relationship;
import dev.livingcities.social.ReputationLevel;
import dev.livingcities.registry.LCEntities;

import dev.livingcities.config.LCClientConfig;
import dev.livingcities.config.LCConfigBuilder;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCItems;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fails data generation if any required translation is missing, blank, or has a different number of format
 * arguments between languages.
 * <p>
 * Required keys: every constant in {@link LCLang}, every LivingCities block, item and entity name, every
 * bank transaction type, every constant of the {@link Translatable} enums, every citizen dialogue line and every
 * config section/value (plus its {@code .tooltip}).
 */
public final class TranslationValidator {
    private static final Pattern FORMAT_ARG = Pattern.compile("%(\\d+\\$)?[sd]");

    private TranslationValidator() {
    }

    public static void validate(Map<String, LCTranslations.Entry> table) {
        List<String> problems = new ArrayList<>();
        for (String key : requiredKeys()) {
            if (!table.containsKey(key)) {
                problems.add("missing: " + key);
            }
        }
        table.forEach((key, entry) -> {
            if (entry.en().isBlank() || entry.ru().isBlank()) {
                problems.add("blank text: " + key);
            }
            if (countArgs(entry.en()) != countArgs(entry.ru())) {
                problems.add("format argument mismatch between en_us and ru_ru: " + key);
            }
        });
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Translation validation failed:\n  " + String.join("\n  ", problems));
        }
    }

    private static Set<String> requiredKeys() {
        Set<String> keys = new LinkedHashSet<>();
        for (Class<?> holder : List.of(LCLang.class, dev.livingcities.lang.LCPhoneLang.class)) {
            for (Field field : holder.getFields()) {
                int mods = field.getModifiers();
                if (!Modifier.isStatic(mods) || !Modifier.isFinal(mods)) {
                    continue;
                }
                try {
                    if (field.getType() == String.class) {
                        keys.add((String) field.get(null));
                    } else if (field.getType() == String[].class) {
                        keys.addAll(List.of((String[]) field.get(null)));
                    }
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException("Cannot read " + field, e);
                }
            }
        }
        LCBlocks.BLOCKS.getEntries().forEach(block -> keys.add(block.get().getDescriptionId()));
        LCItems.ITEMS.getEntries().forEach(item -> keys.add(item.get().getDescriptionId()));
        for (TransactionType type : TransactionType.values()) {
            keys.add(type.translationKey());
        }
        LCEntities.ENTITIES.getEntries().forEach(type -> keys.add(type.get().getDescriptionId()));
        List<Translatable[]> translatableEnums = List.of(Gender.values(), AgeGroup.values(), PersonalityTrait.values(),
                Occupation.values(), CitizenActivity.values(), MoodLevel.values(), MarkerMode.values(),
                Relationship.values(), ReputationLevel.values(), PlaceKind.values(), DialogueOption.values(),
                CrimeType.values(), District.values(), CityStyle.values(), UnitType.values(), PlotType.values(),
                JobRole.values(), FurnitureKind.values(),
                dev.livingcities.job.TaskType.values(), dev.livingcities.property.PropertyKind.values(),
                dev.livingcities.property.Tenure.values(), dev.livingcities.property.PropertyMapStatus.values(),
                dev.livingcities.furniture.FurnitureCategory.values(), dev.livingcities.business.BusinessType.values(),
                dev.livingcities.business.BusinessRole.values(), dev.livingcities.business.BusinessEvent.values(),
                dev.livingcities.family.FamilyRole.values(), dev.livingcities.family.FamilyNeed.values(),
                dev.livingcities.phone.PhoneTier.values(), dev.livingcities.phone.PhoneCase.values(), dev.livingcities.phone.PhoneApp.values());
        keys.add(CityRef.DEFAULT.nameKey());
        keys.add(DialogueLibrary.FALLBACK_LINE);
        for (Translatable[] constants : translatableEnums) {
            for (Translatable constant : constants) {
                keys.add(constant.translationKey());
            }
        }
        for (var topic : dev.livingcities.citizen.ai.StreetExchange.values()) {
            keys.add(topic.key(false));
            keys.add(topic.key(true));
        }
        keys.addAll(DialogueTopic.allKeys());
        keys.addAll(DefaultDialogues.allKeys());
        DefaultQuests.texts().forEach(text -> keys.add(text.key()));
        DefaultJobs.texts().forEach(text -> keys.add(text.key()));
        keys.addAll(dev.livingcities.job.JobVisitors.textKeys());

        // Touch the specs so their static initializers register all config keys.
        LCGameplayConfig.SPEC.isLoaded();
        LCClientConfig.SPEC.isLoaded();
        for (String key : LCConfigBuilder.translationKeys()) {
            keys.add(key);
            keys.add(key + ".tooltip");
        }
        return keys;
    }

    private static int countArgs(String text) {
        Matcher matcher = FORMAT_ARG.matcher(text);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }
}
