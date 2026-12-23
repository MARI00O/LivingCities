package dev.livingcities.furniture;

import dev.livingcities.registry.LCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public final class HotelCardItem extends Item {
    public HotelCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var room = stack.get(LCDataComponents.HOTEL_ROOM.get());
        if (room == null) {
            lines.add(Component.translatable("tooltip.livingcities.hotel_card").withStyle(ChatFormatting.GRAY));
            return;
        }
        var p = room.pos();
        lines.add(Component.translatable("tooltip.livingcities.hotel_address", p.getX(), p.getY(), p.getZ())
                .withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.livingcities.hotel_return").withStyle(ChatFormatting.GRAY));
    }
}
