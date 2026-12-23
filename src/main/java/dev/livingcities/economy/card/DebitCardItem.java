package dev.livingcities.economy.card;

import dev.livingcities.economy.BankAccount;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.registry.LCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Debit card. A new card is unlinked; using it (or an ATM) links it to the user's account.
 * Required to use ATMs and to pay by card in shops.
 */
public class DebitCardItem extends Item {
    public DebitCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            CardOwner owner = stack.get(LCDataComponents.CARD_OWNER.get());
            if (owner == null) {
                link(stack, serverPlayer);
                serverPlayer.displayClientMessage(Component.translatable(LCLang.CARD_LINKED).withStyle(ChatFormatting.GREEN), true);
            } else if (!owner.id().equals(serverPlayer.getUUID())) {
                serverPlayer.displayClientMessage(Component.translatable(LCLang.CARD_FOREIGN, owner.name()).withStyle(ChatFormatting.RED), true);
            } else {
                BankAccount account = BankService.account(serverPlayer);
                LCNetwork.sendToPlayer(serverPlayer, new ToastPayload(
                        Component.translatable(LCLang.CARD_BALANCE_TITLE),
                        Component.translatable(LCLang.CARD_BALANCE_BODY,
                                Money.text(account.checking(), serverPlayer), Money.text(account.savings(), serverPlayer))));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CardOwner owner = stack.get(LCDataComponents.CARD_OWNER.get());
        if (owner == null) {
            tooltip.add(Component.translatable(LCLang.CARD_UNLINKED).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable(LCLang.CARD_OWNER, owner.name()).withStyle(ChatFormatting.AQUA));
        }
    }

    public static void link(ItemStack stack, ServerPlayer player) {
        stack.set(LCDataComponents.CARD_OWNER.get(), new CardOwner(player.getUUID(), player.getGameProfile().getName()));
    }

    /** Whether the player carries a card linked to their own account. */
    public static boolean hasOwnCard(Player player) {
        return findCard(player, true) != null;
    }

    /**
     * Finds a card in the main inventory or offhand.
     *
     * @param own {@code true} for a card linked to this player, {@code false} for an unlinked card
     */
    @Nullable
    public static ItemStack findCard(Player player, boolean own) {
        for (List<ItemStack> list : List.of(player.getInventory().items, player.getInventory().offhand)) {
            for (ItemStack stack : list) {
                if (stack.getItem() instanceof DebitCardItem) {
                    CardOwner owner = stack.get(LCDataComponents.CARD_OWNER.get());
                    if (own ? owner != null && owner.id().equals(player.getUUID()) : owner == null) {
                        return stack;
                    }
                }
            }
        }
        return null;
    }
}
