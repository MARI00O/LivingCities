package dev.livingcities.registry;

import com.google.common.collect.ImmutableSet;
import dev.livingcities.LivingCities;
import dev.livingcities.economy.atm.AtmBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Points of interest. The vanilla POI manager indexes these blocks per chunk section, so citizens can find nearby
 * ATMs, shop counters and benches without scanning the world.
 */
public final class LCPoiTypes {
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, LivingCities.MOD_ID);

    /** Only the lower half of the two-block ATM is a point of interest. */
    public static final DeferredHolder<PoiType, PoiType> ATM = POI_TYPES.register("atm", () -> new PoiType(ImmutableSet.copyOf(
            LCBlocks.ATM.get().getStateDefinition().getPossibleStates().stream()
                    .filter(state -> state.getValue(AtmBlock.HALF) == DoubleBlockHalf.LOWER).toList()), 0, 1));
    public static final DeferredHolder<PoiType, PoiType> SHOP_COUNTER = register("shop_counter", LCBlocks.SHOP_COUNTER);
    // Keep the existing POI key so citizens discover both styles with one query.
    public static final DeferredHolder<PoiType, PoiType> PARK_BENCH = POI_TYPES.register("park_bench",
            () -> new PoiType(ImmutableSet.<BlockState>builder()
                    .addAll(LCBlocks.PARK_BENCH.get().getStateDefinition().getPossibleStates())
                    .addAll(LCBlocks.CITY_BENCH.get().getStateDefinition().getPossibleStates())
                    .build(), 0, 1));

    private LCPoiTypes() {
    }

    private static DeferredHolder<PoiType, PoiType> register(String name, Supplier<? extends Block> block) {
        return POI_TYPES.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1));
    }
}
