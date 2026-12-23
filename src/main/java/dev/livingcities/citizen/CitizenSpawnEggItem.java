package dev.livingcities.citizen;

import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Citizen spawn egg that refuses to work once the citizen cap ({@code citizens.maxCitizens}) is reached. */
public class CitizenSpawnEggItem extends DeferredSpawnEggItem {
    public CitizenSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> type, int backgroundColor, int highlightColor,
                               Properties properties) {
        super(type, backgroundColor, highlightColor, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel level && !checkLimit(level, context.getPlayer())) {
            return InteractionResult.FAIL;
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel && !checkLimit(serverLevel, player)) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    private static boolean checkLimit(ServerLevel level, @Nullable Player player) {
        if (CitizenManager.canCreate(level.getServer())) {
            return true;
        }
        if (player != null) {
            player.displayClientMessage(Component.translatable(LCLang.CITIZEN_LIMIT, CitizenManager.cap())
                    .withStyle(ChatFormatting.RED), true);
        }
        return false;
    }
}
