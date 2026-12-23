package dev.livingcities.shop;

import dev.livingcities.registry.LCItems;
import dev.livingcities.registry.LCSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A player must finish the hold. Switching hands or recovering naturally costs no supplies. */
public final class AidItem extends Item {
    private static final int COOLDOWN = 15 * 20;
    private final int healing;
    private final int duration;

    public AidItem(Properties properties, int healing, int duration) {
        super(properties);
        this.healing = healing;
        this.duration = duration;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return duration;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.getHealth() >= player.getMaxHealth() || player.getCooldowns().isOnCooldown(this)) {
            if (!level.isClientSide() && player.getHealth() >= player.getMaxHealth()) {
                player.displayClientMessage(Component.translatable("message.livingcities.healthy"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!level.isClientSide() && user instanceof Player player && (duration - remaining) % 4 == 0) {
            int percent = 100 * (duration - remaining) / duration;
            player.displayClientMessage(Component.translatable("message.livingcities.treating",
                    stack.getHoverName(), percent).withStyle(ChatFormatting.AQUA), true);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!level.isClientSide() && user instanceof Player player) {
            player.displayClientMessage(Component.empty(), true);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (level.isClientSide() || !(user instanceof Player player) || !player.isAlive()
                || player.getCooldowns().isOnCooldown(this) || !stack.is(this)) {
            return stack;
        }
        float before = player.getHealth();
        if (before >= player.getMaxHealth()) {
            player.displayClientMessage(Component.translatable("message.livingcities.healthy"), true);
            return stack;
        }
        player.heal(healing);
        if (player.getHealth() > before) {
            (this == LCItems.BANDAGE.get() ? LCSounds.BANDAGE_WRAP : LCSounds.KIT_CLASP)
                    .play(level, player.blockPosition(), 0.48F);
            player.displayClientMessage(Component.translatable("message.livingcities.treated")
                    .withStyle(ChatFormatting.GREEN), true);
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(LCItems.BANDAGE.get(), COOLDOWN);
            player.getCooldowns().addCooldown(LCItems.FIRST_AID_KIT.get(), COOLDOWN);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.livingcities.aid", healing / 2, COOLDOWN / 20)
                .withStyle(ChatFormatting.AQUA));
    }
}
