package dev.livingcities.phone;

import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.registry.LCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A smartphone (Stage 11). Right-click (or the phone key, default P) opens the phone screen. The item only carries the
 * battery charge and the case ({@link PhoneState}); the battery is shown as the item bar and charged on a
 * {@link PhoneChargerBlock}.
 */
public class SmartphoneItem extends Item {
    private final PhoneTier tier;

    public SmartphoneItem(PhoneTier tier, Properties properties) {
        super(properties.stacksTo(1).component(LCDataComponents.PHONE.get(), PhoneState.NEW));
        this.tier = tier;
    }

    public PhoneTier tier() {
        return tier;
    }

    public static PhoneState state(ItemStack stack) {
        return stack.getOrDefault(LCDataComponents.PHONE.get(), PhoneState.NEW);
    }

    public static void setState(ItemStack stack, PhoneState state) {
        stack.set(LCDataComponents.PHONE.get(), state);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            PhoneService.open(serverPlayer, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return state(stack).charge() < PhoneState.FULL;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * state(stack).charge() / PhoneState.FULL);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float f = state(stack).charge() / (float) PhoneState.FULL;
        return Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
    }

    /** Charging or draining the battery must not make the phone bob in the hand. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PhoneState state = state(stack);
        tooltip.add(Component.translatable(LCPhoneLang.ITEM_BATTERY, state.percent())
                .withStyle(state.charge() < 150 ? ChatFormatting.RED : ChatFormatting.GREEN));
        PhoneCase phoneCase = PhoneCase.byOrdinal(state.phoneCase());
        if (phoneCase != null) {
            tooltip.add(Component.translatable(LCPhoneLang.ITEM_CASE, phoneCase.component()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(LCPhoneLang.tierTooltip(tier)).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable(LCPhoneLang.ITEM_HINT, Component.keybind(LCPhoneLang.KEY_PHONE)).withStyle(ChatFormatting.GRAY));
    }
}
