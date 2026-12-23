package dev.livingcities.property;

import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.job.JobService;
import dev.livingcities.job.LitterBlock;
import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

import java.util.Optional;

/**
 * Protects property: inside a held property only its owner or tenant, roommates and players carrying a valid key may
 * build, break, open doors and use containers (shop plots keep their doors open to customers). City buildings nobody
 * holds are protected from building and breaking by {@code property.protectCityBuildings}. Creative mode bypasses all
 * of it. Listeners run early, so cancelled events never reach the crime and job systems.
 */
public final class PropertyProtection {
    private PropertyProtection() {
    }

    /** What the player is trying to do. */
    public enum Use {
        BUILD,
        DOOR,
        CONTAINER
    }

    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, PropertyProtection::onBreak);
        bus.addListener(EventPriority.HIGH, PropertyProtection::onPlace);
        bus.addListener(EventPriority.HIGH, PropertyProtection::onRightClickBlock);
        bus.addListener(EventPriority.HIGH, PropertyProtection::onRightClickItem);
        bus.addListener(PropertyProtection::onExplosion);
    }

    /**
     * Returns the message to show if the player may not do this at the position, or empty if allowed.
     */
    public static Optional<Component> denial(ServerPlayer player, BlockPos pos, Use use) {
        if (player.isCreative() || player.isSpectator()) {
            return Optional.empty();
        }
        ServerLevel level = player.serverLevel();
        Optional<PropertyInfo> info = PropertyCatalog.at(level, pos);
        if (info.isPresent()) {
            PropertyRecord record = PropertyService.data(level.getServer()).get(info.get().id());
            if (record != null) {
                if (PropertyService.access(player, record).allowed()) {
                    return Optional.empty();
                }
                if (use == Use.DOOR && info.get().unit() == null && info.get().kind() == PropertyKind.BUSINESS) {
                    // Shops, cafes and gas stations stay open to customers.
                    return Optional.empty();
                }
                return Optional.of(Component.translatable(LCLang.PROPERTY_PROTECTED_PRIVATE, record.ownerName()));
            }
        }
        if (use == Use.BUILD && LCGameplayConfig.PROPERTY.protectCityBuildings.get()
                && PropertyCatalog.buildingAt(level, pos).isPresent() && !JobService.mayWorkAt(player, pos)) {
            return Optional.of(Component.translatable(LCLang.PROPERTY_PROTECTED_CITY));
        }
        return Optional.empty();
    }

    private static boolean deny(ServerPlayer player, BlockPos pos, Use use) {
        Optional<Component> message = denial(player, pos, use);
        message.ifPresent(text -> player.displayClientMessage(text.copy().withStyle(ChatFormatting.RED), true));
        return message.isPresent();
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && event.getLevel() instanceof ServerLevel
                && !(event.getState().getBlock() instanceof LitterBlock) && deny(player, event.getPos(), Use.BUILD)) {
            event.setCanceled(true);
        }
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getLevel() instanceof ServerLevel
                && deny(player, event.getPos(), Use.BUILD)) {
            event.setCanceled(true);
        }
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getLevel().isClientSide()) {
            return;
        }
        BlockPos pos = event.getPos();
        Block block = event.getLevel().getBlockState(pos).getBlock();
        Use use = null;
        BlockPos target = pos;
        if (block instanceof DoorBlock || block instanceof dev.livingcities.furniture.HotelDoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock) {
            use = Use.DOOR;
        } else if (event.getLevel().getBlockEntity(pos) instanceof Container) {
            use = Use.CONTAINER;
        } else if (event.getItemStack().getItem() instanceof BucketItem) {
            use = Use.BUILD;
            target = pos.relative(event.getFace() == null ? net.minecraft.core.Direction.UP : event.getFace());
        }
        if (use != null && deny(player, target, use)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    /** Buckets are used on the block in sight, which RightClickBlock does not always cover. */
    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getItemStack().getItem() instanceof BucketItem)) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(player.blockInteractionRange()));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        if (deny(player, hit.getBlockPos(), Use.BUILD) || deny(player, hit.getBlockPos().relative(hit.getDirection()), Use.BUILD)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    /** Explosions leave held property and protected city buildings intact. */
    private static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        boolean protectCity = LCGameplayConfig.PROPERTY.protectCityBuildings.get();
        PropertySavedData data = PropertyService.data(level.getServer());
        event.getAffectedBlocks().removeIf(pos -> {
            Optional<PropertyInfo> info = PropertyCatalog.at(level, pos);
            if (info.isPresent() && data.get(info.get().id()) != null) {
                return true;
            }
            return protectCity && PropertyCatalog.buildingAt(level, pos).isPresent();
        });
    }
}
