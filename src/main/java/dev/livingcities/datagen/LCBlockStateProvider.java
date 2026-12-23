package dev.livingcities.datagen;

import dev.livingcities.content.play.SwingBlock;
import dev.livingcities.LivingCities;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.content.street.CurbBlock;
import dev.livingcities.content.street.RoadMarkingBlock;
import dev.livingcities.content.street.TrafficLightBlock;
import dev.livingcities.content.street.TrashBinBlock;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;
import dev.livingcities.economy.atm.AtmBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Block states, block models and block item models. */
public final class LCBlockStateProvider extends BlockStateProvider {
    public LCBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, LivingCities.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        ModelFile terminal = models().orientable("diagnostic_terminal",
                modLoc("block/diagnostic_terminal_side"),
                modLoc("block/diagnostic_terminal_front"),
                modLoc("block/diagnostic_terminal_top"));
        horizontalBlock(LCBlocks.DIAGNOSTIC_TERMINAL.get(), terminal);
        simpleBlockItem(LCBlocks.DIAGNOSTIC_TERMINAL.get(), terminal);

        atm();

        ModelFile counter = models().orientable("shop_counter",
                modLoc("block/shop_counter_side"),
                modLoc("block/shop_counter_front"),
                modLoc("block/shop_counter_top"));
        horizontalBlock(LCBlocks.SHOP_COUNTER.get(), counter);
        simpleBlockItem(LCBlocks.SHOP_COUNTER.get(), counter);

        SwingBlock swing = LCBlocks.PARK_SWING.get();
        getVariantBuilder(swing).forAllStates(state -> {
            int section = state.getValue(SwingBlock.SECTION) % 9;
            int y = ((int) state.getValue(SwingBlock.FACING).toYRot() + 180) % 360;
            var model = models().getExistingFile(modLoc("block/furniture/park_swing_" + section));
            return ConfiguredModel.builder().modelFile(model).rotationY(y).build();
        });
        simpleBlockItem(swing, models().getExistingFile(modLoc("block/furniture/park_swing_item")));

        furniture(LCBlocks.PARK_BENCH.get(), "park_bench");
        furniture(LCBlocks.CITY_BENCH.get(), "city_bench");

        streets();
        jobs();
        property();
        furniture();
    }

    /** Stage 7 real estate blocks. The source models face north. */
    private void property() {
        ModelFile board = models().getExistingFile(modLoc("block/property_board"));
        horizontalBlock(LCBlocks.PROPERTY_BOARD.get(), board);
        simpleBlockItem(LCBlocks.PROPERTY_BOARD.get(), board);

        // Stage 11: the phone charger shows the phone lying on it.
        ModelFile chargerEmpty = models().getExistingFile(modLoc("block/phone_charger"));
        ModelFile[] chargerPhones = {
                models().getExistingFile(modLoc("block/phone_charger_lite")),
                models().getExistingFile(modLoc("block/phone_charger_plus")),
                models().getExistingFile(modLoc("block/phone_charger_pro"))};
        horizontalBlock(LCBlocks.PHONE_CHARGER.get(), state -> {
            int phone = state.getValue(dev.livingcities.phone.PhoneChargerBlock.PHONE);
            return phone <= 0 ? chargerEmpty : chargerPhones[Math.min(chargerPhones.length, phone) - 1];
        });
        simpleBlockItem(LCBlocks.PHONE_CHARGER.get(), chargerEmpty);

        furniture(LCBlocks.MAILBOX.get(), "mailbox");
        furniture(LCBlocks.CITY_MAILBOX.get(), "city_mailbox");
    }

    /** Stage 6 job blocks. */
    private void jobs() {
        ModelFile board = models().orientable("job_board",
                modLoc("block/job_board_side"),
                modLoc("block/job_board_front"),
                modLoc("block/job_board_top"));
        horizontalBlock(LCBlocks.JOB_BOARD.get(), board);
        simpleBlockItem(LCBlocks.JOB_BOARD.get(), board);

        getVariantBuilder(LCBlocks.LITTER.get()).forAllStates(state -> {
            String name = "litter_" + state.getValue(dev.livingcities.job.LitterBlock.VARIANT);
            ModelFile model = models().withExistingParent(name, mcLoc("block/carpet"))
                    .texture("wool", modLoc("block/" + name))
                    .texture("particle", modLoc("block/" + name))
                    .renderType("cutout");
            return ConfiguredModel.builder().modelFile(model).build();
        });
        simpleBlockItem(LCBlocks.LITTER.get(), models().getExistingFile(modLoc("block/litter_0")));
    }

    /** Stage 5 street blocks. Furniture models are hand-made in src/main/resources (front faces north). */
    private void streets() {
        ModelFile asphalt = cubeAll(LCBlocks.ASPHALT.get());
        ModelFile grain = models().cubeAll("asphalt_grain", modLoc("block/asphalt_grain"));
        ModelFile repair = models().cubeAll("asphalt_repair", modLoc("block/asphalt_repair"));
        getVariantBuilder(LCBlocks.ASPHALT.get()).forAllStates(state -> new ConfiguredModel[] {
                new ConfiguredModel(asphalt, 0, 0, false, 8),
                new ConfiguredModel(grain, 0, 90, false, 6),
                new ConfiguredModel(repair, 0, 0, false, 1),
                new ConfiguredModel(repair, 0, 90, false, 1)
        });
        simpleBlockItem(LCBlocks.ASPHALT.get(), asphalt);
        ModelFile sidewalk = cubeAll(LCBlocks.SIDEWALK.get());
        // The paver courses abut across tile seams, so their geometry is never rotated.
        ModelFile alt = models().cubeAll("sidewalk_alt", modLoc("block/sidewalk_alt"));
        ModelFile light = models().cubeAll("sidewalk_light", modLoc("block/sidewalk_light"));
        getVariantBuilder(LCBlocks.SIDEWALK.get()).forAllStates(state -> new ConfiguredModel[] {
                new ConfiguredModel(sidewalk), new ConfiguredModel(alt), new ConfiguredModel(light)
        });
        simpleBlockItem(LCBlocks.SIDEWALK.get(), sidewalk);

        marking(LCBlocks.ROAD_LINE_WHITE.get(), "road_line_white");
        marking(LCBlocks.ROAD_LINE_YELLOW.get(), "road_line_yellow");
        marking(LCBlocks.CROSSWALK.get(), "crosswalk");

        ModelFile curb = models().orientable("curb",
                modLoc("block/curb_side"), modLoc("block/curb_side"), modLoc("block/curb_top"));
        ModelFile drain = models().orientable("curb_drain",
                modLoc("block/curb_side"), modLoc("block/curb_side"), modLoc("block/curb_drain"));
        getVariantBuilder(LCBlocks.CURB.get()).forAllStates(state -> {
            int angle = ((int) state.getValue(CurbBlock.FACING).toYRot() + 180) % 360;
            return new ConfiguredModel[] {
                    new ConfiguredModel(curb, 0, angle, false, 9), new ConfiguredModel(drain, 0, angle, false, 1)
            };
        });
        simpleBlockItem(LCBlocks.CURB.get(), curb);

        furniture(LCBlocks.LAMP_POST.get(), "lamp_post");
        furniture(LCBlocks.STREET_LAMP.get(), "street_lamp");
        furniture(LCBlocks.BUS_STOP_SIGN.get(), "bus_stop_sign");
        furniture(LCBlocks.SHELTER_WINDOW.get(), "shelter_window");
        furniture(LCBlocks.SHELTER_END.get(), "shelter_end");
        furniture(LCBlocks.SHELTER_TIMETABLE.get(), "shelter_timetable");
        furniture(LCBlocks.SHELTER_ROOF.get(), "shelter_roof");
        bins();
        furniture(LCBlocks.FIRE_HYDRANT.get(), "fire_hydrant");

        ModelFile base = models().getExistingFile(modLoc("block/traffic_light"));
        getVariantBuilder(LCBlocks.TRAFFIC_LIGHT.get()).forAllStates(state -> {
            TrafficLightBlock.Signal signal = state.getValue(TrafficLightBlock.SIGNAL);
            String name = "traffic_light_" + signal.getSerializedName();
            ModelFile model = models().withExistingParent(name, modLoc("block/traffic_light"))
                    .texture("front", modLoc("block/" + name));
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(((int) state.getValue(TrafficLightBlock.FACING).toYRot() + 180) % 360)
                    .build();
        });
        simpleBlockItem(LCBlocks.TRAFFIC_LIGHT.get(), base);
    }

    /** All fill levels use the same order and weights. The position seed keeps the finish stable on emptying. */
    private void bins() {
        // Preserve the original block and all of its saved facing/fill values.
        ModelFile[] metal = {
                models().getExistingFile(modLoc("block/metal_bin_empty")),
                models().getExistingFile(modLoc("block/metal_bin_half")),
                models().getExistingFile(modLoc("block/metal_bin"))
        };
        horizontalBlock(LCBlocks.TRASH_BIN.get(), state -> metal[state.getValue(TrashBinBlock.FILL)]);
        simpleBlockItem(LCBlocks.TRASH_BIN.get(), metal[TrashBinBlock.HALF]);

        // R5's three colour families retain their existing resource paths.
        ModelFile[][] modelsByFill = new ModelFile[3][3];
        String[] forms = {"trash_bin_empty", "trash_bin_half", "trash_bin"};
        String[] finishes = {"blue", "amber"};
        for (int i = 0; i < forms.length; i++) {
            String name = forms[i];
            modelsByFill[i][0] = models().getExistingFile(modLoc("block/" + name));
            for (int j = 0; j < finishes.length; j++) {
                String color = finishes[j];
                var side = modLoc("block/trash_bin_side_" + color);
                modelsByFill[i][j + 1] = models().withExistingParent(name + "_" + color, modLoc("block/" + name))
                        .texture("side", side).texture("particle", side);
            }
        }
        getVariantBuilder(LCBlocks.WHEELED_BIN.get()).forAllStates(state -> {
            int angle = ((int) state.getValue(TrashBinBlock.FACING).toYRot() + 180) % 360;
            ModelFile[] row = modelsByFill[state.getValue(TrashBinBlock.FILL)];
            return new ConfiguredModel[] {
                    new ConfiguredModel(row[0], 0, angle, false, 3),
                    new ConfiguredModel(row[1], 0, angle, false, 2),
                    new ConfiguredModel(row[2], 0, angle, false, 1)
            };
        });
        simpleBlockItem(LCBlocks.WHEELED_BIN.get(), modelsByFill[TrashBinBlock.HALF][0]);
    }

    /** A painted asphalt block; the texture's stripes run north-south and are turned for the X axis. */
    private void marking(Block block, String texture) {
        ModelFile model = models().cubeBottomTop(texture, modLoc("block/asphalt"), modLoc("block/asphalt"), modLoc("block/" + texture));
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(state.getValue(RoadMarkingBlock.AXIS) == Direction.Axis.X ? 90 : 0)
                .build());
        simpleBlockItem(block, model);
    }

    // ---------------------------------------------------------------- ATM kiosk

    /** Keep the existing model locations, with geometry shared by the item and both placed halves. */
    private void atm() {
        var lower = models().getBuilder("block/atm_lower").parent(models().getExistingFile(modLoc("block/furniture/atm_lower")));
        var upper = models().getBuilder("block/atm_upper").parent(models().getExistingFile(modLoc("block/furniture/atm_upper")));
        getVariantBuilder(LCBlocks.ATM.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(AtmBlock.HALF) == DoubleBlockHalf.LOWER ? lower : upper)
                .rotationY(((int) state.getValue(AtmBlock.FACING).toYRot() + 180) % 360)
                .build());

        itemModels().getBuilder("atm").parent(models().getExistingFile(modLoc("block/furniture/atm_item")));
    }

    private void furniture(Block block, String model) {
        ModelFile file = models().getExistingFile(modLoc("block/" + model));
        horizontalBlock(block, file);
        simpleBlockItem(block, file);
    }

    // ------------------------------------------------------------------------------------------------ Stage 8

    /**
     * Furniture block states and models. Base models are made by tools/furnigen and live in src/main/resources
     * ({@code block/furniture/<type><suffix>}, front facing north); every variant gets a child model that only swaps
     * the variant texture. Interior materials are plain cubes.
     */
    private void furniture() {
        ModelFile stand = models().getExistingFile(modLoc("block/furniture/furniture_catalog"));
        horizontalBlock(LCBlocks.FURNITURE_CATALOG.get(), stand);
        simpleBlockItem(LCBlocks.FURNITURE_CATALOG.get(), stand);

        for (dev.livingcities.furniture.FurnitureCatalog.Entry entry : dev.livingcities.furniture.FurnitureCatalog.entries()) {
            dev.livingcities.furniture.FurnitureType type = entry.type();
            Block block = entry.block().get();
            if (type.form() == dev.livingcities.furniture.FurnitureType.Form.MATERIAL) {
                ModelFile cube = models().cubeAll("block/furniture/" + entry.id(), modLoc("block/" + type.variants().texture(entry.variant())));
                simpleBlock(block, cube);
                simpleBlockItem(block, cube);
                continue;
            }
            java.util.Map<String, ModelFile> cache = new java.util.HashMap<>();
            java.util.function.Function<String, ModelFile> model = suffix -> cache.computeIfAbsent(suffix,
                    key -> furnitureModel(entry, key));
            getVariantBuilder(block).forAllStatesExcept(state -> {
                Direction facing = state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
                String suffix = dev.livingcities.furniture.FurnitureBlock.modelSuffix(state);
                int rotation = ((int) facing.toYRot() + 180) % 360;
                // Each shelf can vary independently. Posts meet in exactly the same place.
                if (type.id().equals("cargo_rack")) {
                    return new ConfiguredModel[] {
                            new ConfiguredModel(model.apply(suffix), 0, rotation, false, 3),
                            new ConfiguredModel(model.apply(suffix + "_mixed"), 0, rotation, false, 2)
                    };
                }
                // Vary just the enamel plate. The lower half and the inventory model remain deterministic.
                if (suffix.equals("_upper") && NUMBERED_LOCKERS.contains(type.id())) {
                    ConfiguredModel[] options = new ConfiguredModel[PLATES.size()];
                    for (int i = 0; i < options.length; i++) {
                        String plate = PLATES.get(i);
                        ModelFile upper = cache.computeIfAbsent("plate_" + plate, ignored ->
                                models().withExistingParent("block/furniture/" + entry.id() + "_unit_" + plate,
                                        modLoc("block/furniture/" + entry.id() + "_upper"))
                                        .texture("lcw_plate", modLoc("block/furniture/lcw_unit_" + plate)));
                        options[i] = ConfiguredModel.builder().modelFile(upper).rotationY(rotation).build()[0];
                    }
                    return options;
                }
                return ConfiguredModel.builder().modelFile(model.apply(suffix)).rotationY(rotation).build();
            }, net.minecraft.world.level.block.state.properties.BlockStateProperties.OCCUPIED);
            String itemSuffix = switch (type.form()) {
                case TALL, LONG, BED -> "_item";
                case CONNECT -> "_single";
                default -> "";
            };
            simpleBlockItem(block, model.apply(itemSuffix));
        }
    }

    private static final java.util.Set<String> NUMBERED_LOCKERS = java.util.Set.of("armory_locker", "patrol_locker", "fire_locker");
    private static final java.util.List<String> PLATES = java.util.List.of("07", "12", "03", "16", "24", "09");

    private ModelFile furnitureModel(dev.livingcities.furniture.FurnitureCatalog.Entry entry, String suffix) {
        dev.livingcities.furniture.FurnitureType type = entry.type();
        String base = "block/furniture/" + type.id() + suffix;
        if (type.variants().single()) {
            return models().getExistingFile(modLoc(base));
        }
        String key = type.variants().textureKey();
        // Keep the existing block IDs and variant names; fine cabinetry has its own wood grain.
        String texture = switch (type.id()) {
            case "kitchen_counter", "kitchen_drawer", "kitchen_cabinet", "kitchen_island",
                    "spice_rack", "wall_shelf", "tv_stand", "dresser", "nightstand",
                    "wardrobe", "desk", "display_shelf" -> "furniture/cabinet_" + entry.variant();
            case "mannequin" -> "furniture/at_fabric_" + entry.variant();
            case "dressing_mirror" -> "furniture/at_wood_" + entry.variant();
            case "bed" -> "furniture/quilt_" + entry.variant();
            case "floor_lamp", "table_lamp" -> "furniture/shade_" + entry.variant() + suffix;
            default -> type.variants().texture(entry.variant());
        };
        if (type.id().equals("display_shelf")) {
            String range = switch (entry.variant()) {
                case "birch", "white" -> "dairy";
                case "spruce", "dark_oak" -> "pantry";
                default -> "harvest";
            };
            return models().withExistingParent("block/furniture/" + entry.id() + suffix, modLoc(base))
                    .texture(key, modLoc("block/" + texture))
                    .texture("stock", modLoc("block/furniture/market_" + range))
                    .texture("prices", modLoc("block/furniture/prices_" + range));
        }
        if (type.id().equals("sofa") || type.id().equals("armchair")
                || type.id().equals("office_chair") || type.id().equals("gaming_chair")) {
            return models().withExistingParent("block/furniture/" + entry.id() + suffix, modLoc(base))
                    .texture(key, modLoc("block/furniture/upholstery_" + entry.variant()))
                    .texture("padded", modLoc("block/furniture/padded_" + entry.variant()));
        }
        return models().withExistingParent("block/furniture/" + entry.id() + suffix, modLoc(base))
                .texture(key, modLoc("block/" + texture));
    }
}
