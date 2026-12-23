package dev.livingcities.config;

import dev.livingcities.LivingCities;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Thin wrapper around {@link ModConfigSpec.Builder} that assigns a translation key to every section and value
 * and records those keys, so data generation can verify that each one is translated in every language.
 * <p>
 * Key format: {@code livingcities.configuration.<section>[.<value>]}. The in-game configuration screen also
 * looks up {@code <key>.tooltip} for the hover text.
 */
public final class LCConfigBuilder {
    public static final String KEY_PREFIX = LivingCities.MOD_ID + ".configuration.";

    private static final Set<String> TRANSLATION_KEYS = new LinkedHashSet<>();

    private final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
    private final Deque<String> path = new ArrayDeque<>();

    /** Every translation key registered by any LivingCities config (base keys, without {@code .tooltip}). */
    public static Set<String> translationKeys() {
        return Collections.unmodifiableSet(TRANSLATION_KEYS);
    }

    public void push(String section, String comment) {
        path.addLast(section);
        String key = currentKey();
        TRANSLATION_KEYS.add(key);
        builder.comment(comment).translation(key).push(section);
    }

    public void pop() {
        builder.pop();
        path.removeLast();
    }

    public ModConfigSpec.BooleanValue bool(String name, String comment, boolean defaultValue) {
        return prepare(name, comment).define(name, defaultValue);
    }

    public ModConfigSpec.IntValue intRange(String name, String comment, int defaultValue, int min, int max) {
        return prepare(name, comment).defineInRange(name, defaultValue, min, max);
    }

    public ModConfigSpec.LongValue longRange(String name, String comment, long defaultValue, long min, long max) {
        return prepare(name, comment).defineInRange(name, defaultValue, min, max);
    }

    public ModConfigSpec.DoubleValue doubleRange(String name, String comment, double defaultValue, double min, double max) {
        return prepare(name, comment).defineInRange(name, defaultValue, min, max);
    }

    public ModConfigSpec build() {
        if (!path.isEmpty()) {
            throw new IllegalStateException("Unclosed config sections: " + path);
        }
        return builder.build();
    }

    private ModConfigSpec.Builder prepare(String name, String comment) {
        String key = currentKey() + "." + name;
        TRANSLATION_KEYS.add(key);
        return builder.comment(comment).translation(key);
    }

    private String currentKey() {
        return KEY_PREFIX + String.join(".", path);
    }
}
