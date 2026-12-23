package dev.livingcities.registry;

import dev.livingcities.shop.ShopBlockEntity;
import dev.livingcities.LivingCities;
import dev.livingcities.content.diagnostic.DiagnosticTerminalBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All LivingCities block entity types. */
public final class LCBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, LivingCities.MOD_ID);

    @SuppressWarnings("DataFlowIssue") // null data fixer type is the documented value for mods
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DiagnosticTerminalBlockEntity>> DIAGNOSTIC_TERMINAL =
            BLOCK_ENTITIES.register("diagnostic_terminal", () -> BlockEntityType.Builder
                    .of(DiagnosticTerminalBlockEntity::new, LCBlocks.DIAGNOSTIC_TERMINAL.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShopBlockEntity>> SHOP_COUNTER =
            BLOCK_ENTITIES.register("shop_counter", () -> BlockEntityType.Builder
                    .of(ShopBlockEntity::new, LCBlocks.SHOP_COUNTER.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.livingcities.furniture.FurnitureStorageBlockEntity>> FURNITURE_STORAGE =
            BLOCK_ENTITIES.register("furniture_storage", () -> BlockEntityType.Builder
                    .of(dev.livingcities.furniture.FurnitureStorageBlockEntity::new,
                            dev.livingcities.furniture.FurnitureCatalog.storageBlocks())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.livingcities.furniture.FurniturePartBlockEntity>> FURNITURE_PART =
            BLOCK_ENTITIES.register("furniture_part", () -> BlockEntityType.Builder
                    .of(dev.livingcities.furniture.FurniturePartBlockEntity::new,
                            dev.livingcities.furniture.FurnitureCatalog.partBlocks())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.livingcities.phone.PhoneChargerBlockEntity>> PHONE_CHARGER =
            BLOCK_ENTITIES.register("phone_charger", () -> BlockEntityType.Builder
                    .of(dev.livingcities.phone.PhoneChargerBlockEntity::new, LCBlocks.PHONE_CHARGER.get())
                    .build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.livingcities.furniture.RailInventory>> RAIL =
            BLOCK_ENTITIES.register("garment_rail", () -> BlockEntityType.Builder
                    .of(dev.livingcities.furniture.RailInventory::new,
                            dev.livingcities.furniture.FurnitureCatalog.of("clothes_rack", "").getBlock())
                    .build(null));

    private LCBlockEntities() {
    }
}
