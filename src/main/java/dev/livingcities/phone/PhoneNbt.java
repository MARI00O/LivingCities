package dev.livingcities.phone;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/** Small helpers for the NBT data sent to the phone screen. Components travel as JSON strings. */
public final class PhoneNbt {
    private PhoneNbt() {
    }

    public static void put(CompoundTag tag, String key, Component component, HolderLookup.Provider registries) {
        tag.putString(key, Component.Serializer.toJson(component, registries));
    }

    public static void put(CompoundTag tag, String key, Component component, MinecraftServer server) {
        put(tag, key, component, server.registryAccess());
    }

    public static Component get(CompoundTag tag, String key, HolderLookup.Provider registries) {
        if (!tag.contains(key)) {
            return Component.empty();
        }
        try {
            Component component = Component.Serializer.fromJson(tag.getString(key), registries);
            return component == null ? Component.empty() : component;
        } catch (RuntimeException e) {
            return Component.literal(tag.getString(key));
        }
    }
}
