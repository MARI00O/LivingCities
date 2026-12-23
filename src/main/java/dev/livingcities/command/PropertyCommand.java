package dev.livingcities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyRecord;
import dev.livingcities.property.PropertyService;
import dev.livingcities.property.Tenure;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Optional;

/**
 * {@code /lc property ...}: test and administer real estate.
 * <ul>
 *     <li>{@code list [player]} – everything a player owns, rents or shares</li>
 *     <li>{@code info} – the property where you stand: price, rent, owner, roommates, debt</li>
 *     <li>{@code buy} / {@code rent} – buy or rent the property where you stand (charged as at the agency)</li>
 *     <li>{@code release} – return the property where you stand to the market (belongings go back to the owner)</li>
 *     <li>{@code evict} – evict the tenants of the rented property where you stand</li>
 *     <li>{@code days <n>} – pretend n days passed for your rentals (rent and eviction run at once)</li>
 *     <li>{@code agency} – open the Real Estate screen here, as if at an agency</li>
 *     <li>{@code mail} – put a test letter (paper) into the mailbox of your first home</li>
 * </ul>
 */
public final class PropertyCommand {
    private PropertyCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("property")
                .then(Commands.literal("list")
                        .executes(ctx -> list(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> list(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
                .then(Commands.literal("buy").executes(ctx -> acquire(ctx.getSource(), Tenure.OWNED)))
                .then(Commands.literal("rent").executes(ctx -> acquire(ctx.getSource(), Tenure.RENTED)))
                .then(Commands.literal("release").executes(ctx -> release(ctx.getSource(), false)))
                .then(Commands.literal("evict").executes(ctx -> release(ctx.getSource(), true)))
                .then(Commands.literal("days")
                        .then(Commands.argument("days", IntegerArgumentType.integer(1, 365))
                                .executes(ctx -> days(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "days")))))
                .then(Commands.literal("agency").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PropertyService.openAgency(player, player.blockPosition(), 0);
                    return 1;
                }))
                .then(Commands.literal("mail").executes(ctx -> mail(ctx.getSource())));
    }

    private static int list(CommandSourceStack source, ServerPlayer player) {
        List<PropertyRecord> records = PropertyService.data(source.getServer()).of(player.getUUID());
        if (records.isEmpty()) {
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_PROPERTY_LIST_EMPTY, player.getDisplayName()), false);
            return 0;
        }
        for (PropertyRecord record : records) {
            PropertyInfo info = PropertyCatalog.get(source.getServer(), record.id());
            Component label = info == null ? Component.literal(record.id().toString()) : info.label();
            Component role = record.owner().equals(player.getUUID()) ? record.tenure().component()
                    : Component.translatable(LCLang.PROPERTY_ROOMMATE_OF, record.ownerName());
            source.sendSuccess(() -> Component.translatable(LCLang.CMD_PROPERTY_LIST_ENTRY, record.id().toString(), label, role,
                    Money.format(record.debt(), Money.styleOf(source))), false);
        }
        return records.size();
    }

    private static Optional<PropertyInfo> here(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Optional<PropertyInfo> info = PropertyCatalog.at(player.serverLevel(), player.blockPosition());
        if (info.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_PROPERTY_NONE_HERE));
        }
        return info;
    }

    private static int info(CommandSourceStack source) throws CommandSyntaxException {
        Optional<PropertyInfo> found = here(source);
        if (found.isEmpty()) {
            return 0;
        }
        PropertyInfo info = found.get();
        PropertyRecord record = PropertyService.data(source.getServer()).get(info.id());
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_PROPERTY_INFO, info.id().toString(), info.label(), info.kind().component(),
                info.district().component(), info.size(), Money.format(PropertyCatalog.price(info), Money.styleOf(source)),
                Money.format(PropertyCatalog.dailyRent(info), Money.styleOf(source))), false);
        if (record == null) {
            source.sendSuccess(() -> Component.translatable(info.occupied() ? LCLang.CMD_PROPERTY_CITIZENS : LCLang.CMD_PROPERTY_FREE)
                    .withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_PROPERTY_OWNER, record.ownerName(), record.tenure().component(),
                record.roommates().isEmpty() ? Component.translatable(LCLang.NONE) : Component.literal(String.join(", ", record.roommates().values())),
                Money.format(record.debt(), Money.styleOf(source)), record.lockVersion()), false);
        return 1;
    }

    private static int acquire(CommandSourceStack source, Tenure tenure) throws CommandSyntaxException {
        Optional<PropertyInfo> found = here(source);
        if (found.isEmpty()) {
            return 0;
        }
        PropertyService.acquireByCommand(source.getPlayerOrException(), found.get(), tenure);
        return 1;
    }

    private static int release(CommandSourceStack source, boolean evict) throws CommandSyntaxException {
        Optional<PropertyInfo> found = here(source);
        if (found.isEmpty()) {
            return 0;
        }
        PropertyInfo info = found.get();
        PropertyRecord record = PropertyService.data(source.getServer()).get(info.id());
        if (record == null || evict && record.tenure() != Tenure.RENTED) {
            source.sendFailure(Component.translatable(evict ? LCLang.CMD_PROPERTY_NOT_RENTED : LCLang.CMD_PROPERTY_FREE));
            return 0;
        }
        if (evict) {
            PropertyService.evict(source.getServer(), record, info);
        } else {
            PropertyService.vacate(source.getServer(), record, info, true);
        }
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_PROPERTY_RELEASED, info.label()), true);
        return 1;
    }

    private static int days(CommandSourceStack source, int days) throws CommandSyntaxException {
        PropertyService.simulateDays(source.getPlayerOrException(), days);
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_PROPERTY_DAYS, days), true);
        return days;
    }

    private static int mail(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<PropertyRecord> records = PropertyService.data(source.getServer()).of(player.getUUID());
        if (records.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.PROPERTY_MAILBOX_NO_HOME));
            return 0;
        }
        ItemStack letter = new ItemStack(Items.PAPER);
        ItemStack rest = PropertyService.deliverToMailbox(source.getServer(), records.get(0).id(), letter);
        if (!rest.isEmpty()) {
            source.sendFailure(Component.translatable(LCLang.CMD_PROPERTY_MAIL_FULL));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable(LCLang.CMD_PROPERTY_MAIL_SENT), false);
        return 1;
    }
}
