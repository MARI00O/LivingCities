package dev.livingcities.registry;

import dev.livingcities.content.play.SwingBlock;
import dev.livingcities.content.bench.ParkBenchBlock;
import dev.livingcities.content.street.CurbBlock;
import dev.livingcities.content.street.RoadMarkingBlock;
import dev.livingcities.content.street.StreetFurnitureBlock;
import dev.livingcities.content.street.TrafficLightBlock;
import dev.livingcities.economy.atm.AtmBlock;
import dev.livingcities.job.JobBoardBlock;
import dev.livingcities.job.LitterBlock;
import dev.livingcities.shop.ShopCounterBlock;
import dev.livingcities.furniture.FurnitureSounds;
import dev.livingcities.LivingCities;
import dev.livingcities.content.diagnostic.DiagnosticTerminalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** All LivingCities blocks. Each block gets its {@code BlockItem} in {@link LCItems}. */
public final class LCBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LivingCities.MOD_ID);

    public static final DeferredBlock<DiagnosticTerminalBlock> DIAGNOSTIC_TERMINAL = BLOCKS.registerBlock(
            "diagnostic_terminal",
            DiagnosticTerminalBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 4));

    public static final DeferredBlock<AtmBlock> ATM = BLOCKS.registerBlock(
            "atm",
            AtmBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(5.0F, 1200.0F)
                    .requiresCorrectToolForDrops()
                    .sound(FurnitureSounds.MACHINE)
                    .noOcclusion()
                    .lightLevel(state -> 6));

    public static final DeferredBlock<ShopCounterBlock> SHOP_COUNTER = BLOCKS.registerBlock(
            "shop_counter",
            ShopCounterBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F, 6.0F)
                    .sound(FurnitureSounds.SHELF)
                    .ignitedByLava());

    /** Park Bench (Stage 3): players and citizens can sit on it. */
    /** Catalog stand of furniture stores (Stage 8). */
    public static final DeferredBlock<dev.livingcities.furniture.FurnitureCatalogBlock> FURNITURE_CATALOG = BLOCKS.registerBlock(
            "furniture_catalog",
            dev.livingcities.furniture.FurnitureCatalogBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion());

    public static final DeferredBlock<SwingBlock> PARK_SWING = BLOCKS.registerBlock("park_swing", SwingBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6F)
                    .sound(dev.livingcities.furniture.FurnitureSounds.MACHINE).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));

    public static final DeferredBlock<ParkBenchBlock> PARK_BENCH = BLOCKS.registerBlock(
            "park_bench",
            ParkBenchBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F, 3.0F)
                    .sound(FurnitureSounds.SHELF)
                    .noOcclusion()
                    .ignitedByLava());

    public static final DeferredBlock<ParkBenchBlock> CITY_BENCH = BLOCKS.registerBlock(
            "city_bench",
            ParkBenchBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 6.0F)
                    .sound(FurnitureSounds.CITY_SEAT)
                    .noOcclusion());

    // ------------------------------------------------------------------------------------------------ Stage 5: streets

    public static final DeferredBlock<Block> ASPHALT = BLOCKS.registerSimpleBlock("asphalt", road());
    public static final DeferredBlock<RoadMarkingBlock> ROAD_LINE_WHITE = BLOCKS.registerBlock(
            "road_line_white", RoadMarkingBlock::new, road());
    public static final DeferredBlock<RoadMarkingBlock> ROAD_LINE_YELLOW = BLOCKS.registerBlock(
            "road_line_yellow", RoadMarkingBlock::new, road());
    public static final DeferredBlock<RoadMarkingBlock> CROSSWALK = BLOCKS.registerBlock(
            "crosswalk", RoadMarkingBlock::new, road());
    public static final DeferredBlock<Block> SIDEWALK = BLOCKS.registerSimpleBlock("sidewalk", pavement());
    public static final DeferredBlock<CurbBlock> CURB = BLOCKS.registerBlock("curb", CurbBlock::new, pavement());
    public static final DeferredBlock<StreetFurnitureBlock> LAMP_POST = BLOCKS.registerBlock(
            "lamp_post", p -> new StreetFurnitureBlock(StreetFurnitureBlock.Kind.LAMP_POST, p), metal().sound(FurnitureSounds.POLE).lightLevel(state -> 0));
    public static final DeferredBlock<StreetFurnitureBlock> STREET_LAMP = BLOCKS.registerBlock(
            "street_lamp", p -> new StreetFurnitureBlock(StreetFurnitureBlock.Kind.STREET_LAMP, p), metal().sound(FurnitureSounds.POLE).lightLevel(state -> 15));
    public static final DeferredBlock<TrafficLightBlock> TRAFFIC_LIGHT = BLOCKS.registerBlock(
            "traffic_light", TrafficLightBlock::new, metal().sound(FurnitureSounds.POLE).lightLevel(state -> 6));
    public static final DeferredBlock<StreetFurnitureBlock> BUS_STOP_SIGN = BLOCKS.registerBlock(
            "bus_stop_sign", p -> new StreetFurnitureBlock(StreetFurnitureBlock.Kind.BUS_STOP_SIGN, p), metal());
    public static final DeferredBlock<StreetFurnitureBlock> SHELTER_WINDOW = BLOCKS.registerBlock(
            "shelter_window", p -> new StreetFurnitureBlock(StreetFurnitureBlock.Kind.SHELTER_WINDOW, p), metal());
    public static final DeferredBlock<StreetFurnitureBlock> SHELTER_END = BLOCKS.registerBlock(
            "shelter_end", p -> new StreetFurnitureBlock(StreetFurnitureBlock.Kind.SHELTER_END, p), metal());
    public static final DeferredBlock<StreetFurnitureBlock> SHELTER_TIMETABLE = BLOCKS.registerBlock(
            "shelter_timetable", p -> new StreetFurnitureBlock(StreetFurnitureBlock.Kind.SHELTER_TIMETABLE, p), metal());
    public static final DeferredBlock<StreetFurnitureBlock> SHELTER_ROOF = BLOCKS.registerBlock(
            "shelter_roof", p -> new StreetFurnitureBlock(StreetFurnitureBlock.Kind.SHELTER_ROOF, p), metal().lightLevel(state -> 9));
    public static final DeferredBlock<dev.livingcities.content.street.TrashBinBlock> TRASH_BIN = BLOCKS.registerBlock(
            "trash_bin", dev.livingcities.content.street.TrashBinBlock::new, metal());
    public static final DeferredBlock<dev.livingcities.content.street.TrashBinBlock> WHEELED_BIN = BLOCKS.registerBlock(
            "wheeled_bin", dev.livingcities.content.street.TrashBinBlock::new, metal());
    public static final DeferredBlock<StreetFurnitureBlock> FIRE_HYDRANT = BLOCKS.registerBlock(
            "fire_hydrant", p -> new StreetFurnitureBlock(StreetFurnitureBlock.Kind.FIRE_HYDRANT, p), metal().sound(FurnitureSounds.CAST_IRON));

    /** All Stage 5 street blocks (plain item blocks, mined with a pickaxe, part of the city). */
    public static List<Block> streetBlocks() {
        return List.of(ASPHALT.get(), ROAD_LINE_WHITE.get(), ROAD_LINE_YELLOW.get(), CROSSWALK.get(), SIDEWALK.get(),
                CURB.get(), LAMP_POST.get(), STREET_LAMP.get(), TRAFFIC_LIGHT.get(), BUS_STOP_SIGN.get(), TRASH_BIN.get(), WHEELED_BIN.get(),
                FIRE_HYDRANT.get(), SHELTER_WINDOW.get(), SHELTER_END.get(), SHELTER_TIMETABLE.get(), SHELTER_ROOF.get());
    }

    /** Job Board (Stage 6): opens the Job Center screen. */
    public static final DeferredBlock<JobBoardBlock> JOB_BOARD = BLOCKS.registerBlock(
            "job_board",
            JobBoardBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava());

    /** Litter (Stage 6): placed by the janitor task, breaks instantly and drops nothing. */
    public static final DeferredBlock<LitterBlock> LITTER = BLOCKS.registerBlock(
            "litter",
            LitterBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .instabreak()
                    .noCollission()
                    .noOcclusion()
                    .sound(SoundType.WOOL)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));

    /** Mailbox (Stage 7): one at every home; only the residents open it. Parcels from Stage 11 arrive here. */
    public static final DeferredBlock<dev.livingcities.property.MailboxBlock> MAILBOX = BLOCKS.registerBlock(
            "mailbox",
            dev.livingcities.property.MailboxBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion());

    public static final DeferredBlock<dev.livingcities.property.MailboxBlock> CITY_MAILBOX = BLOCKS.registerBlock(
            "city_mailbox",
            dev.livingcities.property.MailboxBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion());

    /** Property Board (Stage 7): opens the Real Estate Agency screen. */
    public static final DeferredBlock<dev.livingcities.property.PropertyBoardBlock> PROPERTY_BOARD = BLOCKS.registerBlock(
            "property_board",
            dev.livingcities.property.PropertyBoardBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava());

    /** Phone Charger (Stage 11): a desk dock that charges a smartphone lying on it. */
    public static final DeferredBlock<dev.livingcities.phone.PhoneChargerBlock> PHONE_CHARGER = BLOCKS.registerBlock(
            "phone_charger",
            dev.livingcities.phone.PhoneChargerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(1.0F, 3.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(dev.livingcities.phone.PhoneChargerBlock.PHONE) > 0 ? 3 : 0)
                    .noOcclusion());

    private static BlockBehaviour.Properties road() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK)
                .strength(1.8F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties pavement() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .strength(1.8F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.5F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.LANTERN)
                .noOcclusion();
    }

    private LCBlocks() {
    }
}
