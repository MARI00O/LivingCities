package dev.livingcities.mixin;

import dev.livingcities.city.gen.CityFeatureFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Skips natural features inside generated cities during world generation (see {@link CityFeatureFilter}). */
@Mixin(ConfiguredFeature.class)
public abstract class ConfiguredFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void livingcities$skipInCities(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin,
                                           CallbackInfoReturnable<Boolean> result) {
        if (CityFeatureFilter.skip(((ConfiguredFeature<?, ?>) (Object) this).feature(), level, generator, origin)) {
            result.setReturnValue(false);
        }
    }
}
