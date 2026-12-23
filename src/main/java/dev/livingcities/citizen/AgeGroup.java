package dev.livingcities.citizen;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Life stage of a citizen, derived from the age in years.
 *
 * @param scale value of the {@code minecraft:scale} attribute (model and hitbox size)
 * @param speed multiplier of the base walking speed
 */
public enum AgeGroup implements StringRepresentable, Translatable {
    CHILD(6, 15, 0.62D, 1.05D),
    ADULT(18, 64, 1.0D, 1.0D),
    ELDER(65, 90, 0.95D, 0.72D);

    public static final com.mojang.serialization.Codec<AgeGroup> CODEC = StringRepresentable.fromEnum(AgeGroup::values);

    private final int minAge;
    private final int maxAge;
    private final double scale;
    private final double speed;

    AgeGroup(int minAge, int maxAge, double scale, double speed) {
        this.minAge = minAge;
        this.maxAge = maxAge;
        this.scale = scale;
        this.speed = speed;
    }

    public static AgeGroup ofAge(int age) {
        if (age < ADULT.minAge) {
            return CHILD;
        }
        return age < ELDER.minAge ? ADULT : ELDER;
    }

    @Nullable
    public static AgeGroup byName(String name) {
        for (AgeGroup group : values()) {
            if (group.getSerializedName().equals(name)) {
                return group;
            }
        }
        return null;
    }

    public int randomAge(RandomSource random) {
        return minAge + random.nextInt(maxAge - minAge + 1);
    }

    public double scale() {
        return scale;
    }

    public double speed() {
        return speed;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "citizen." + LivingCities.MOD_ID + ".age." + getSerializedName();
    }
}
