package dev.livingcities.content.diagnostic;

import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.registry.LCSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Diagnostic item proving the item registry, data components, config, sounds, translations and the
 * server-to-client network path. Using it increments a persistent counter on the server and sends a toast.
 */
public class DiagnosticCardItem extends Item {
    public DiagnosticCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            int uses = stack.getOrDefault(LCDataComponents.USE_COUNT.get(), 0) + 1;
            stack.set(LCDataComponents.USE_COUNT.get(), uses);

            LCNetwork.sendToPlayer(serverPlayer, new ToastPayload(
                    Component.translatable(LCLang.DIAGNOSTIC_TOAST_TITLE),
                    Component.translatable(LCLang.DIAGNOSTIC_TOAST_BODY, uses)));

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    LCSounds.DIAGNOSTIC_BEEP.get(), SoundSource.PLAYERS, 0.6F, 1.3F);
            player.getCooldowns().addCooldown(this, LCGameplayConfig.DIAGNOSTICS.cardCooldownTicks.get());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(LCLang.DIAGNOSTIC_CARD_TOOLTIP).withStyle(ChatFormatting.GRAY));
        int uses = stack.getOrDefault(LCDataComponents.USE_COUNT.get(), 0);
        tooltip.add(Component.translatable(LCLang.DIAGNOSTIC_CARD_USES, uses).withStyle(ChatFormatting.DARK_AQUA));
    }
}
