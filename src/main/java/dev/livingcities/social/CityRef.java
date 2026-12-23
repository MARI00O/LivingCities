package dev.livingcities.social;

import dev.livingcities.LivingCities;
import net.minecraft.resources.ResourceLocation;

/**
 * Identifies the city a position belongs to; reputation is kept per player and city.
 * <p>
 * Generated cities arrive in Stage 5. Until then every position belongs to {@link #DEFAULT}, the hand-built test
 * town; Stage 5 replaces {@link CityLookup} with a lookup in the generated city map while keeping this id type.
 */
public record CityRef(ResourceLocation id) {
    public static final CityRef DEFAULT = new CityRef(LivingCities.id("default"));

    /** Translation key of the city's display name (generated cities will supply their own names). */
    public String nameKey() {
        return "city." + id.getNamespace() + "." + id.getPath();
    }
}
