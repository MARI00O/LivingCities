package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.Resident;
import dev.livingcities.city.data.UnitRecord;
import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** {@code /lc city list|info|tp}: inspect and visit generated cities. */
public final class CityCommand {
    private static final SuggestionProvider<CommandSourceStack> CITIES = (context, builder) -> SharedSuggestionProvider.suggest(
            CityRegistry.data(context.getSource().getServer()).cities().stream().map(city -> city.id().toString()), builder);

    private CityCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("city")
                .then(Commands.literal("list").executes(context -> list(context.getSource())))
                .then(Commands.literal("pedestrians").executes(context -> {
                    int count = dev.livingcities.city.CityPedestrians.count();
                    context.getSource().sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_PEDESTRIANS, count), false);
                    return count;
                }))
                .then(Commands.literal("info")
                        .executes(context -> info(context.getSource(), null))
                        .then(Commands.argument("city", StringArgumentType.greedyString()).suggests(CITIES)
                                .executes(context -> info(context.getSource(), StringArgumentType.getString(context, "city")))))
                .then(Commands.literal("audit")
                        .then(Commands.argument("city", StringArgumentType.word()).suggests(CITY_NUMBERS)
                                .executes(context -> audit(context.getSource(), StringArgumentType.getString(context, "city")))
                                .then(Commands.argument("plot", IntegerArgumentType.integer(0))
                                        .executes(context -> dump(context.getSource(), StringArgumentType.getString(context, "city"),
                                                IntegerArgumentType.getInteger(context, "plot"))))))
                .then(Commands.literal("scan")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(0, 8))
                                .executes(context -> scan(context.getSource(), IntegerArgumentType.getInteger(context, "radius")))))
                .then(Commands.literal("preview")
                        .then(Commands.argument("city", StringArgumentType.word()).suggests(CITY_NUMBERS)
                                .executes(context -> preview(context.getSource(), StringArgumentType.getString(context, "city"), 0, -1))
                                .then(Commands.argument("angle", IntegerArgumentType.integer(0, 3))
                                        .executes(context -> preview(context.getSource(), StringArgumentType.getString(context, "city"),
                                                IntegerArgumentType.getInteger(context, "angle"), -1))
                                        .then(Commands.argument("plot", IntegerArgumentType.integer(0))
                                                .executes(context -> preview(context.getSource(), StringArgumentType.getString(context, "city"),
                                                        IntegerArgumentType.getInteger(context, "angle"),
                                                        IntegerArgumentType.getInteger(context, "plot")))))))
                .then(Commands.literal("tp")
                        .then(Commands.argument("city", StringArgumentType.greedyString()).suggests(CITIES)
                                .executes(context -> teleport(context.getSource(), StringArgumentType.getString(context, "city")))));
    }

    /** Finds a city by id, number or name (either language, case-insensitive). */
    private static Optional<CityRecord> find(CommandSourceStack source, String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<CityRecord> cities = CityRegistry.data(source.getServer()).cities();
        ResourceLocation id = ResourceLocation.tryParse(q);
        for (CityRecord city : cities) {
            if (city.id().equals(id) || String.valueOf(city.number()).equals(q.replace("#", ""))
                    || city.nameEn().toLowerCase(Locale.ROOT).equals(q) || city.nameRu().toLowerCase(Locale.ROOT).equals(q)) {
                return Optional.of(city);
            }
        }
        return Optional.empty();
    }

    private static final SuggestionProvider<CommandSourceStack> CITY_NUMBERS = (context, builder) ->
            SharedSuggestionProvider.suggest(CityRegistry.data(context.getSource().getServer()).cities().stream()
                    .map(city -> String.valueOf(city.number())), builder);

    /** Development check of a city's generated buildings (see {@link dev.livingcities.city.debug.CityAudit}). */
    private static int audit(CommandSourceStack source, String query) {
        Optional<CityRecord> found = find(source, query);
        if (found.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_CITY_UNKNOWN, query));
            return 0;
        }
        CityRecord city = found.get();
        String name = city.name(CitizenNames.languageOf(source));
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_AUDIT_START, name), false);
        try {
            dev.livingcities.city.debug.CityAudit.Result result =
                    dev.livingcities.city.debug.CityAudit.run(source.getLevel(), city);
            if (result == null) {
                source.sendFailure(Component.translatable(LCLang.CMD_CITY_AUDIT_FAILED, name));
                return 0;
            }
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_AUDIT_RESULT, name, result.plots(),
                    result.problems(), result.mismatches(), result.compared(), result.report().toString()), false);
            return result.problems() == 0 ? 1 : 0;
        } catch (java.io.IOException e) {
            source.sendFailure(Component.translatable(LCLang.CMD_CITY_DEBUG_FILE_ERROR, e.getMessage()));
            return 0;
        }
    }

    /** Slices of one plot with reachable places (see {@link dev.livingcities.city.debug.CityAudit#dump}). */
    private static int dump(CommandSourceStack source, String query, int plot) {
        Optional<CityRecord> found = find(source, query);
        if (found.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_CITY_UNKNOWN, query));
            return 0;
        }
        CityRecord city = found.get();
        String name = city.name(CitizenNames.languageOf(source));
        try {
            java.nio.file.Path file = dev.livingcities.city.debug.CityAudit.dump(source.getLevel(), city, plot);
            if (file == null) {
                source.sendFailure(Component.translatable(LCLang.CMD_CITY_AUDIT_FAILED, name));
                return 0;
            }
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_PREVIEW_DONE, name, file.toString()), false);
            return 1;
        } catch (java.io.IOException e) {
            source.sendFailure(Component.translatable(LCLang.CMD_CITY_DEBUG_FILE_ERROR, e.getMessage()));
            return 0;
        }
    }

    /** Plans the cities around the origin (see {@link dev.livingcities.city.debug.CityScan}). */
    private static int scan(CommandSourceStack source, int radius) {
        try {
            dev.livingcities.city.debug.CityScan.Result result = dev.livingcities.city.debug.CityScan.run(source.getLevel(), radius);
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_SCAN_DONE, result.regions(), result.cities(),
                    result.report().toString()), false);
            return result.cities();
        } catch (java.io.IOException e) {
            source.sendFailure(Component.translatable(LCLang.CMD_CITY_DEBUG_FILE_ERROR, e.getMessage()));
            return 0;
        }
    }

    /** Isometric picture of a city or plot (see {@link dev.livingcities.city.debug.CityPreview}). */
    private static int preview(CommandSourceStack source, String query, int angle, int plot) {
        Optional<CityRecord> found = find(source, query);
        if (found.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_CITY_UNKNOWN, query));
            return 0;
        }
        CityRecord city = found.get();
        try {
            java.nio.file.Path file = dev.livingcities.city.debug.CityPreview.render(source.getLevel(), city, angle, plot);
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_PREVIEW_DONE,
                    city.name(CitizenNames.languageOf(source)), file.toString()), false);
            return 1;
        } catch (java.io.IOException e) {
            source.sendFailure(Component.translatable(LCLang.CMD_CITY_DEBUG_FILE_ERROR, e.getMessage()));
            return 0;
        }
    }

    private static int list(CommandSourceStack source) {
        List<CityRecord> cities = CityRegistry.data(source.getServer()).cities();
        if (cities.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_LIST_EMPTY), false);
            return 0;
        }
        String language = CitizenNames.languageOf(source);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_LIST_HEADER, cities.size()), false);
        cities.stream().sorted((a, b) -> Integer.compare(a.number(), b.number())).forEach(city -> {
            BlockPos center = city.center();
            MutableComponent line = Component.translatable(LCLang.CMD_CITY_LIST_ENTRY, city.number(),
                    Component.literal(city.name(language)).withStyle(ChatFormatting.GOLD), city.id().toString(),
                    center.getX(), center.getY(), center.getZ(), city.plots().size(), city.residents().size());
            String command = "/lc city tp " + city.id();
            line.withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
            source.sendSuccess(() -> line, false);
        });
        return cities.size();
    }

    private static int info(CommandSourceStack source, String query) throws CommandSyntaxException {
        Optional<CityRecord> found;
        if (query == null) {
            ServerPlayer player = source.getPlayerOrException();
            found = CityRegistry.cityAt(player.serverLevel(), player.blockPosition());
            if (found.isEmpty()) {
                source.sendFailure(Component.translatable(LCLang.CMD_CITY_NOT_HERE));
                return 0;
            }
        } else {
            found = find(source, query);
            if (found.isEmpty()) {
                source.sendFailure(Component.translatable(LCLang.CMD_CITY_UNKNOWN, query));
                return 0;
            }
        }
        CityRecord city = found.get();
        BlockPos center = city.center();
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_NAME,
                Component.literal(city.nameEn()).withStyle(ChatFormatting.GOLD), Component.literal(city.nameRu()).withStyle(ChatFormatting.GOLD),
                city.id().toString(), city.number()), false);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_AREA, city.size(), city.size(),
                city.bounds().minX(), city.bounds().minZ(), city.baseY(), Component.translatable(city.style().translationKey()),
                center.getX(), center.getY(), center.getZ()), false);

        int[] districts = city.districtCounts();
        MutableComponent districtList = Component.empty();
        for (District district : District.values()) {
            if (districts[district.ordinal()] > 0) {
                if (!districtList.getSiblings().isEmpty()) {
                    districtList.append(", ");
                }
                districtList.append(Component.translatable(district.translationKey())).append(": " + districts[district.ordinal()]);
            }
        }
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_DISTRICTS, districtList), false);

        Map<PlotType, Integer> types = new EnumMap<>(PlotType.class);
        int units = 0;
        int furniture = 0;
        int jobs = 0;
        int shops = 0;
        for (PlotRecord plot : city.plots()) {
            types.merge(plot.type(), 1, Integer::sum);
            units += plot.units().size();
            furniture += plot.furnitureCount();
            jobs += plot.workSpots().size();
            shops += plot.shop().isPresent() ? 1 : 0;
        }
        MutableComponent typeList = Component.empty();
        types.forEach((type, count) -> {
            if (!typeList.getSiblings().isEmpty()) {
                typeList.append(", ");
            }
            typeList.append(Component.translatable(type.translationKey())).append(": " + count);
        });
        int unitCount = units;
        int furnitureCount = furniture;
        int jobCount = jobs;
        int shopCount = shops;
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_PLOTS, city.plots().size(), unitCount,
                furnitureCount, jobCount, shopCount), false);
        source.sendSuccess(() -> typeList.withStyle(ChatFormatting.GRAY), false);

        int withCitizen = 0;
        int loaded = 0;
        for (Resident resident : city.residents()) {
            if (resident.citizen() != null) {
                withCitizen++;
                if (CitizenManager.entity(source.getServer(), resident.citizen()).isPresent()) {
                    loaded++;
                }
            }
        }
        int created = withCitizen;
        int nearby = loaded;
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_RESIDENTS, city.residents().size(), created, nearby), false);
        int atWork = 0;
        for (Resident resident : city.residents()) {
            if (resident.citizen() != null && resident.hasJob()
                    && CitizenManager.entity(source.getServer(), resident.citizen()).filter(CitizenEntity::holdsPosition).isPresent()) {
                atWork++;
            }
        }
        int working = atWork;
        int[] buildings = dev.livingcities.city.CityStaffing.buildings(city);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_STAFF, dev.livingcities.city.CityStaffing.staffed(city),
                dev.livingcities.city.CityStaffing.positions(city), buildings[0] - buildings[1], buildings[0], working), false);

        if (source.getEntity() instanceof ServerPlayer player && city.contains(player.getBlockX(), player.getBlockZ())) {
            BlockPos pos = player.blockPosition();
            Optional<PlotRecord> plot = city.plotAt(pos.getX(), pos.getZ());
            if (plot.isEmpty()) {
                Component district = city.districtAt(pos.getX(), pos.getZ()).map(d -> (Component) Component.translatable(d.translationKey()))
                        .orElse(Component.translatable(LCLang.CMD_CITY_STREET));
                source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_HERE_STREET, district), false);
            } else {
                PlotRecord here = plot.get();
                source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_HERE_PLOT, here.id(),
                        Component.translatable(here.type().translationKey()), Component.translatable(here.district().translationKey()),
                        here.floors(), here.units().size(), here.entrances().size()), false);
                for (UnitRecord unit : here.units()) {
                    if (unit.bounds().isInside(pos)) {
                        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_INFO_HERE_UNIT, unit.id(),
                                Component.translatable(unit.type().translationKey()), unit.floor() + 1, unit.beds().size(),
                                unit.furniture().size()), false);
                    }
                }
            }
        }
        return city.number();
    }

    private static int teleport(CommandSourceStack source, String query) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Optional<CityRecord> found = find(source, query);
        if (found.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_CITY_UNKNOWN, query));
            return 0;
        }
        CityRecord city = found.get();
        BlockPos center = city.center();
        player.teleportTo(source.getServer().overworld(), center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D,
                player.getYRot(), player.getXRot());
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_CITY_TP, city.name(CitizenNames.languageOf(source))), true);
        return city.number();
    }
}
