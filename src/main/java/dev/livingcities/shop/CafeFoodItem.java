package dev.livingcities.shop;

import dev.livingcities.registry.LCSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/** Uses the regular food component for consumption, nutrition and effects. */
public final class CafeFoodItem extends Item {
    private final boolean beverage;

    public CafeFoodItem(Properties properties, boolean beverage) {
        super(properties);
        this.beverage = beverage;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return beverage ? UseAnim.DRINK : UseAnim.EAT;
    }

    @Override
    public SoundEvent getEatingSound() {
        return (beverage ? LCSounds.COFFEE_SIP : LCSounds.PASTRY_BITE).get();
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return getEatingSound();
    }
}
