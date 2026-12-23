package dev.livingcities.lang;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Something with a fixed translation key, typically an enum constant shown to the player.
 * Data generation checks that every key of every registered {@code Translatable} enum is translated.
 */
public interface Translatable {
    String translationKey();

    default MutableComponent component() {
        return Component.translatable(translationKey());
    }
}
