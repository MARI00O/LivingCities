package dev.livingcities.registry;

import net.neoforged.bus.api.IEventBus;

/** Attaches every LivingCities {@code DeferredRegister} to the mod event bus. */
public final class LCRegistries {
    private LCRegistries() {
    }

    public static void register(IEventBus modBus) {
        // Furniture blocks and items are added to the block and item registers before those are attached.
        dev.livingcities.furniture.FurnitureCatalog.bootstrap();
        dev.livingcities.furniture.Garment.register(modBus);
        LCDataComponents.DATA_COMPONENTS.register(modBus);
        LCBlocks.BLOCKS.register(modBus);
        LCItems.ITEMS.register(modBus);
        LCBlockEntities.BLOCK_ENTITIES.register(modBus);
        LCEntities.ENTITIES.register(modBus);
        LCMenus.MENUS.register(modBus);
        LCAttachments.ATTACHMENTS.register(modBus);
        LCSounds.SOUNDS.register(modBus);
        LCPoiTypes.POI_TYPES.register(modBus);
        LCCreativeTabs.TABS.register(modBus);
        LCWorldgen.STRUCTURE_TYPES.register(modBus);
        LCWorldgen.STRUCTURE_PIECES.register(modBus);
        LCWorldgen.STRUCTURE_PLACEMENTS.register(modBus);
    }
}
