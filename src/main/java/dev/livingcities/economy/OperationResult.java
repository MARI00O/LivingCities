package dev.livingcities.economy;

import net.minecraft.network.chat.Component;

/** Outcome of a player-initiated economy operation, with a translated message for the player. */
public record OperationResult(boolean success, Component message) {
    public static OperationResult ok(String key, Object... args) {
        return new OperationResult(true, Component.translatable(key, args));
    }

    public static OperationResult fail(String key, Object... args) {
        return new OperationResult(false, Component.translatable(key, args));
    }
}
