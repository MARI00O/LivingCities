package dev.livingcities.property;

import dev.livingcities.lang.LCLang;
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

import java.util.List;

/**
 * House key: opens doors and containers of one property while its lock number matches. Keys are cut at the Real
 * Estate screen and can be handed to friends; changing the locks makes all older keys useless. Right-click to manage
 * your property from anywhere.
 */
public class PropertyKeyItem extends Item {
    public PropertyKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            PropertyService.openAgency(serverPlayer, null, 1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PropertyKey key = stack.get(LCDataComponents.PROPERTY_KEY.get());
        if (key == null) {
            tooltip.add(Component.translatable(LCLang.PROPERTY_KEY_BLANK).withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable(LCLang.PROPERTY_KEY_FOR, key.label()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(LCLang.PROPERTY_KEY_LOCK, key.lock()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(LCLang.PROPERTY_KEY_HINT).withStyle(ChatFormatting.DARK_GRAY));
    }
}
