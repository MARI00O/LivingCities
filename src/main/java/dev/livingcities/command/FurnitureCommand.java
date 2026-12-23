package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.furniture.FurnitureSavedData;
import dev.livingcities.furniture.FurnitureService;
import dev.livingcities.lang.LCLang;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@code /lc furniture}: edit mode, the store screen anywhere, the furniture storage of the home you stand in and
 * pending deliveries (Stage 8 testing helpers).
 */
public final class FurnitureCommand {
    private FurnitureCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("furniture")
                .then(Commands.literal("edit").executes(ctx -> {
                    FurnitureService.toggleEdit(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("store").executes(ctx -> {
                    FurnitureService.openStore(ctx.getSource().getPlayerOrException(), null);
                    return 1;
                }))
                .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("deliver").executes(ctx -> deliverNow(ctx.getSource())))
                .then(Commands.literal("storage")
                        .then(Commands.literal("list").executes(ctx -> storageList(ctx.getSource())))
                        .then(Commands.literal("clear").executes(ctx -> storageClear(ctx.getSource())))
                        .then(Commands.literal("add")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                FurnitureCatalog.entries().stream().map(FurnitureCatalog.Entry::id), builder))
                                        .executes(ctx -> storageAdd(ctx.getSource(), StringArgumentType.getString(ctx, "id"), 1))
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 1000))
                                                .executes(ctx -> storageAdd(ctx.getSource(), StringArgumentType.getString(ctx, "id"),
                                                        IntegerArgumentType.getInteger(ctx, "count")))))));
    }

    private static int list(CommandSourceStack source) {
        int types = FurnitureCatalog.types().size();
        int blocks = FurnitureCatalog.entries().size();
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FURNITURE_LIST, types, blocks), false);
        return blocks;
    }

    private static Optional<PropertyInfo> here(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Optional<PropertyInfo> info = PropertyCatalog.at(player.serverLevel(), player.blockPosition());
        if (info.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_PROPERTY_NONE_HERE));
        }
        return info;
    }

    private static int storageList(CommandSourceStack source) throws CommandSyntaxException {
        Optional<PropertyInfo> info = here(source);
        if (info.isEmpty()) {
            return 0;
        }
        Map<String, Integer> stored = FurnitureService.data(source.getServer()).storage(info.get().id());
        if (stored.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_FURNITURE_STORAGE_EMPTY, info.get().label()), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FURNITURE_STORAGE_HEADER, info.get().label()), false);
        stored.forEach((id, count) -> {
            Component name = FurnitureCatalog.byId(id).<Component>map(entry -> entry.getBlock().getName()).orElse(Component.literal(id));
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_FURNITURE_STORAGE_ENTRY, count, name, id), false);
        });
        return stored.size();
    }

    private static int storageAdd(CommandSourceStack source, String id, int count) throws CommandSyntaxException {
        Optional<PropertyInfo> info = here(source);
        Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byName(id);
        if (info.isEmpty()) {
            return 0;
        }
        if (entry.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_FURNITURE_UNKNOWN, id));
            return 0;
        }
        FurnitureService.data(source.getServer()).add(info.get().id(), entry.get().id(), count);
        FurnitureService.syncHome(source.getServer(), info.get().id());
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FURNITURE_ADDED, count, entry.get().getBlock().getName(),
                info.get().label()), true);
        return count;
    }

    private static int storageClear(CommandSourceStack source) throws CommandSyntaxException {
        Optional<PropertyInfo> info = here(source);
        if (info.isEmpty()) {
            return 0;
        }
        int removed = FurnitureService.data(source.getServer()).clear(info.get().id()).values().stream().mapToInt(Integer::intValue).sum();
        FurnitureService.syncHome(source.getServer(), info.get().id());
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FURNITURE_CLEARED, removed, info.get().label()), true);
        return removed;
    }

    private static int deliverNow(CommandSourceStack source) {
        FurnitureSavedData data = FurnitureService.data(source.getServer());
        List<FurnitureSavedData.Delivery> pending = data.takeDue(Long.MAX_VALUE);
        long now = source.getServer().overworld().getGameTime();
        for (FurnitureSavedData.Delivery delivery : pending) {
            data.addDelivery(new FurnitureSavedData.Delivery(delivery.home(), delivery.item(), delivery.count(), now, delivery.buyer()));
        }
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_FURNITURE_DELIVER, pending.size()), true);
        return pending.size();
    }
}
