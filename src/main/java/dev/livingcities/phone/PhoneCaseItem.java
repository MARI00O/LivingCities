package dev.livingcities.phone;

import dev.livingcities.lang.LCPhoneLang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A phone case of one colour (Stage 11). Put it on in the phone's Settings app. */
public class PhoneCaseItem extends Item {
    private final PhoneCase phoneCase;

    public PhoneCaseItem(PhoneCase phoneCase, Properties properties) {
        super(properties.stacksTo(16));
        this.phoneCase = phoneCase;
    }

    public PhoneCase phoneCase() {
        return phoneCase;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(LCPhoneLang.CASE_TOOLTIP).withStyle(ChatFormatting.GRAY));
    }
}
