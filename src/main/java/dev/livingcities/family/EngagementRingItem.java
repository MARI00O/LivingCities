package dev.livingcities.family;

import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Engagement ring: hold it in the main hand and choose "Propose" in the dialogue with a partner whose friendship and
 * romance are high enough. Used up when the answer is yes. Sold in clothing stores, or crafted from gold and a diamond.
 */
public class EngagementRingItem extends Item {
    public EngagementRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(LCLang.FAMILY_RING_HINT).withStyle(ChatFormatting.GRAY));
    }
}
