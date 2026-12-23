package dev.livingcities.economy;

import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A coin or banknote. Its value is fixed by its {@link Denomination}. */
public class CurrencyItem extends Item {
    private final Denomination denomination;

    public CurrencyItem(Properties properties, Denomination denomination) {
        super(properties);
        this.denomination = denomination;
    }

    public Denomination denomination() {
        return denomination;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Money.Style style = Money.localStyle();
        tooltip.add(Component.translatable(LCLang.CURRENCY_VALUE, Money.text(denomination.value(), style))
                .withStyle(ChatFormatting.GOLD));
        if (stack.getCount() > 1) {
            tooltip.add(Component.translatable(LCLang.CURRENCY_STACK_VALUE,
                    Money.text(denomination.value() * stack.getCount(), style)).withStyle(ChatFormatting.GRAY));
        }
    }
}
