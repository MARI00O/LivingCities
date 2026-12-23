package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

import java.util.Map;
import java.util.function.Function;

/** Writes one language file from {@link LCTranslations}, after validating the whole table. */
public final class LCLanguageProvider extends LanguageProvider {
    /** Supported languages and how to pick their text from a table entry. */
    public enum Language {
        EN_US("en_us", LCTranslations.Entry::en),
        RU_RU("ru_ru", LCTranslations.Entry::ru);

        private final String code;
        private final Function<LCTranslations.Entry, String> selector;

        Language(String code, Function<LCTranslations.Entry, String> selector) {
            this.code = code;
            this.selector = selector;
        }
    }

    private final Language language;

    public LCLanguageProvider(PackOutput output, Language language) {
        super(output, LivingCities.MOD_ID, language.code);
        this.language = language;
    }

    @Override
    protected void addTranslations() {
        Map<String, LCTranslations.Entry> table = LCTranslations.build();
        TranslationValidator.validate(table);
        table.forEach((key, entry) -> add(key, language.selector.apply(entry)));
    }
}
