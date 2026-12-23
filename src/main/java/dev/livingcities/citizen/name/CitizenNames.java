package dev.livingcities.citizen.name;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.Gender;
import dev.livingcities.registry.LCDatapackRegistries;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

/** Resolves {@link CitizenName}s to text for a language, using the datapack name pools. */
public final class CitizenNames {
    public static final String DEFAULT_LANGUAGE = "en_us";
    /** Pool used when no pool lists the viewer's language. */
    public static final ResourceLocation DEFAULT_POOL = LivingCities.id("en");

    /** Language of the local client; installed by the client entry point, used only by client-side code. */
    private static volatile Supplier<String> clientLanguage = () -> DEFAULT_LANGUAGE;

    private CitizenNames() {
    }

    public static void setClientLanguage(Supplier<String> supplier) {
        clientLanguage = supplier;
    }

    /** The local client's language code. Only meaningful on the client side. */
    public static String clientLanguage() {
        return clientLanguage.get();
    }

    /** The language the given player's client uses. */
    public static String languageOf(ServerPlayer player) {
        return player.clientInformation().language().toLowerCase(Locale.ROOT);
    }

    /** The language of a command source: the player's language, or the default for the console. */
    public static String languageOf(CommandSourceStack source) {
        return source.getEntity() instanceof ServerPlayer player ? languageOf(player) : DEFAULT_LANGUAGE;
    }

    public static String resolve(RegistryAccess registries, CitizenName name, Gender gender, String language) {
        Optional<Registry<NamePool>> registry = registries.registry(LCDatapackRegistries.NAME_POOL);
        if (registry.isEmpty() || registry.get().size() == 0) {
            return "#" + Integer.toHexString(name.pack());
        }
        return pick(registry.get(), language.toLowerCase(Locale.ROOT)).format(name, gender);
    }

    private static NamePool pick(Registry<NamePool> registry, String language) {
        NamePool first = null;
        for (NamePool pool : registry) {
            if (pool.supports(language)) {
                return pool;
            }
            if (first == null) {
                first = pool;
            }
        }
        NamePool fallback = registry.get(DEFAULT_POOL);
        return fallback != null ? fallback : first;
    }
}
