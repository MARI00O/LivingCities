package dev.livingcities.client.phone;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The phone's own interface language (Settings → Language). While the phone screen draws, the chosen language is
 * swapped in, so every text of the phone — including the texts the server sent as translatable components — shows in
 * it. "System" keeps the game language.
 */
public final class PhoneLanguage {
    private static final Map<String, Language> LOADED = new HashMap<>();
    @Nullable
    private static Language previous;

    private PhoneLanguage() {
    }

    /** Swaps the phone language in; always pair with {@link #pop()}. */
    public static void push() {
        String code = ClientPhone.settings().getString("language");
        previous = null;
        if (code.isEmpty() || code.equals(Minecraft.getInstance().getLanguageManager().getSelected())) {
            return;
        }
        Language language = LOADED.computeIfAbsent(code, PhoneLanguage::load);
        if (language != null) {
            previous = Language.getInstance();
            Language.inject(language);
        }
    }

    public static void pop() {
        if (previous != null) {
            Language.inject(previous);
            previous = null;
        }
    }

    @Nullable
    private static Language load(String code) {
        try {
            List<String> chain = code.equals(Language.DEFAULT) ? List.of(Language.DEFAULT) : List.of(Language.DEFAULT, code);
            return ClientLanguage.loadFrom(Minecraft.getInstance().getResourceManager(), chain, false);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static void clear() {
        LOADED.clear();
    }
}
