package dev.livingcities.quest;

import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A parcel handed out by a delivery quest. It carries a {@link QuestParcel} component, is named after its content
 * and removes itself from inventories once its quest has ended (completed, failed or abandoned).
 */
public class QuestParcelItem extends Item {
    private static final int CHECK_INTERVAL = 40;

    public QuestParcelItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        QuestParcel parcel = stack.get(LCDataComponents.QUEST_PARCEL.get());
        return parcel != null ? parcel.label().copy() : super.getName(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level instanceof ServerLevel serverLevel && entity.tickCount % CHECK_INTERVAL == slot % CHECK_INTERVAL) {
            QuestParcel parcel = stack.get(LCDataComponents.QUEST_PARCEL.get());
            if (parcel == null || !QuestService.isActive(serverLevel.getServer(), parcel.quest())) {
                stack.setCount(0);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        QuestParcel parcel = stack.get(LCDataComponents.QUEST_PARCEL.get());
        if (parcel != null) {
            tooltip.add(Component.translatable(LCLang.PARCEL_RECIPIENT, parcel.recipient()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(LCLang.PARCEL_HINT).withStyle(ChatFormatting.DARK_GRAY));
    }
}
