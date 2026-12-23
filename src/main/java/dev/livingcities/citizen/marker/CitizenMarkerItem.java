package dev.livingcities.citizen.marker;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenInfo;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.Occupation;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.shop.ShopCounterBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.List;
import java.util.Optional;

/**
 * Creative tool that assigns homes and workplaces.
 * <ul>
 *     <li>Right-click a citizen: select it (shows its info).</li>
 *     <li>Sneak + right-click a citizen: clear its home or workplace (current mode).</li>
 *     <li>Right-click a block: set the selected citizen's home (a bed lets it sleep there) or workplace
 *     (a Shop Counter makes it the shopkeeper).</li>
 *     <li>Sneak + right-click the air: switch between home and work mode; right-click the air: show the selection.</li>
 * </ul>
 * Usable in creative mode or with cheats (permission level 2).
 */
public class CitizenMarkerItem extends Item {
    public CitizenMarkerItem(Properties properties) {
        super(properties);
    }

    public static MarkerData data(ItemStack stack) {
        return stack.getOrDefault(LCDataComponents.CITIZEN_MARKER.get(), MarkerData.EMPTY);
    }

    private static void setData(ItemStack stack, MarkerData data) {
        stack.set(LCDataComponents.CITIZEN_MARKER.get(), data);
    }

    private static boolean mayUse(Player player) {
        return player.getAbilities().instabuild || player.hasPermissions(2);
    }

    private static void tell(Player player, Component message, boolean actionBar) {
        player.displayClientMessage(message, actionBar);
    }

    // ------------------------------------------------------------------------------------------------ citizens

    @Override
    public InteractionResult interactLivingEntity(ItemStack ignored, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof CitizenEntity citizen)) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !mayUse(player)) {
            tell(player, Component.translatable(LCLang.MARKER_NO_PERMISSION).withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        CitizenRecord record = citizen.record();
        if (record == null) {
            return InteractionResult.FAIL;
        }
        // In creative mode the passed stack is a copy; always edit the stack actually held.
        ItemStack stack = player.getItemInHand(hand);
        MinecraftServer server = serverPlayer.server;
        String language = CitizenNames.languageOf(serverPlayer);
        MarkerData data = data(stack);
        if (player.isShiftKeyDown()) {
            if (data.mode() == MarkerMode.HOME) {
                CitizenManager.setHome(server, record, null);
                tell(player, Component.translatable(LCLang.MARKER_HOME_CLEARED, name(server, record, language)), true);
            } else {
                CitizenManager.setWork(server, record, null, Occupation.withoutWork(record.ageGroup()));
                tell(player, Component.translatable(LCLang.MARKER_WORK_CLEARED, name(server, record, language)), true);
            }
            select(stack, data, server, record, language);
            return InteractionResult.CONSUME;
        }
        select(stack, data, server, record, language);
        tell(player, Component.translatable(LCLang.MARKER_SELECTED, name(server, record, language), data.mode().component())
                .withStyle(ChatFormatting.GREEN), false);
        CitizenInfo.describe(server, record, language).stream().skip(1).forEach(line -> tell(player, line, false));
        return InteractionResult.CONSUME;
    }

    private static void select(ItemStack stack, MarkerData data, MinecraftServer server, CitizenRecord record, String language) {
        setData(stack, data.withCitizen(record.id().uuid(), record.displayName(server.registryAccess(), language),
                record.home(), record.workplace()));
    }

    private static Component name(MinecraftServer server, CitizenRecord record, String language) {
        return Component.literal(record.displayName(server.registryAccess(), language)).withStyle(ChatFormatting.GOLD);
    }

    // ------------------------------------------------------------------------------------------------ blocks

    /** Runs before the block's own interaction, so clicking a bed or a counter assigns instead of using it. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.FAIL;
        }
        if (!mayUse(player)) {
            tell(player, Component.translatable(LCLang.MARKER_NO_PERMISSION).withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        ItemStack held = player.getItemInHand(context.getHand());
        MarkerData data = data(held);
        MinecraftServer server = serverPlayer.server;
        Optional<CitizenRecord> selected = selected(server, held, data, player);
        if (selected.isEmpty()) {
            return InteractionResult.FAIL;
        }
        CitizenRecord record = selected.get();
        String language = CitizenNames.languageOf(serverPlayer);
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (data.mode() == MarkerMode.HOME) {
            if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.FOOT) {
                pos = pos.relative(BedBlock.getConnectedDirection(state));
            }
            GlobalPos home = GlobalPos.of(level.dimension(), pos.immutable());
            CitizenManager.setHome(server, record, home);
            tell(player, Component.translatable(state.getBlock() instanceof BedBlock ? LCLang.MARKER_HOME_SET_BED : LCLang.MARKER_HOME_SET,
                    name(server, record, language), CitizenInfo.pos(home)).withStyle(ChatFormatting.GREEN), true);
            feedback(level, pos, ParticleTypes.HAPPY_VILLAGER);
        } else {
            if (record.ageGroup() == AgeGroup.CHILD) {
                tell(player, Component.translatable(LCLang.MARKER_CHILD_NO_WORK, name(server, record, language))
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            // A shop counter makes a shopkeeper; officers keep their job and get a new post; everyone else works there.
            Occupation occupation = state.getBlock() instanceof ShopCounterBlock ? Occupation.SHOPKEEPER
                    : record.isPolice() ? Occupation.POLICE : Occupation.WORKER;
            GlobalPos work = GlobalPos.of(level.dimension(), pos.immutable());
            CitizenManager.setWork(server, record, work, occupation);
            tell(player, Component.translatable(LCLang.MARKER_WORK_SET, name(server, record, language),
                    occupation.component(), CitizenInfo.pos(work)).withStyle(ChatFormatting.GREEN), true);
            feedback(level, pos, ParticleTypes.ELECTRIC_SPARK);
        }
        select(held, data, server, record, language);
        return InteractionResult.CONSUME;
    }

    private static void feedback(ServerLevel level, BlockPos pos, ParticleOptions particle) {
        level.sendParticles(particle, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 12, 0.3D, 0.2D, 0.3D, 0.02D);
        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4F, 1.4F);
    }

    /** The selected citizen, or a message why there is none. Clears a selection whose citizen no longer exists. */
    private static Optional<CitizenRecord> selected(MinecraftServer server, ItemStack stack, MarkerData data, Player player) {
        if (data.citizen().isEmpty()) {
            tell(player, Component.translatable(LCLang.MARKER_PICK_FIRST).withStyle(ChatFormatting.YELLOW), true);
            return Optional.empty();
        }
        Optional<CitizenRecord> record = CitizenManager.get(server, new CitizenId(data.citizen().get()));
        if (record.isEmpty()) {
            setData(stack, data.withoutCitizen());
            tell(player, Component.translatable(LCLang.MARKER_CITIZEN_GONE).withStyle(ChatFormatting.RED), true);
        }
        return record;
    }

    // ------------------------------------------------------------------------------------------------ air

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !mayUse(player)) {
            tell(player, Component.translatable(LCLang.MARKER_NO_PERMISSION).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        MarkerData data = data(stack);
        if (player.isShiftKeyDown()) {
            MarkerData switched = data.withMode(data.mode().next());
            setData(stack, switched);
            tell(player, Component.translatable(LCLang.MARKER_MODE, switched.mode().component()).withStyle(ChatFormatting.AQUA), true);
            return InteractionResultHolder.consume(stack);
        }
        MinecraftServer server = serverPlayer.server;
        Optional<CitizenRecord> record = selected(server, stack, data, player);
        if (record.isPresent()) {
            String language = CitizenNames.languageOf(serverPlayer);
            select(stack, data, server, record.get(), language);
            CitizenInfo.describe(server, record.get(), language).forEach(line -> tell(player, line, false));
        }
        return InteractionResultHolder.consume(stack);
    }

    // ------------------------------------------------------------------------------------------------ display

    @Override
    public boolean isFoil(ItemStack stack) {
        return data(stack).citizen().isPresent();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        MarkerData data = data(stack);
        tooltip.add(Component.translatable(LCLang.MARKER_MODE, data.mode().component()).withStyle(ChatFormatting.AQUA));
        if (data.citizen().isPresent()) {
            tooltip.add(Component.translatable(LCLang.MARKER_TOOLTIP_CITIZEN, data.citizenName()).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable(LCLang.CITIZEN_INFO_HOME, CitizenInfo.pos(data.home())).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable(LCLang.CITIZEN_INFO_WORK, CitizenInfo.pos(data.work())).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable(LCLang.MARKER_TOOLTIP_NO_CITIZEN).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable(LCLang.MARKER_TOOLTIP_SELECT).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable(LCLang.MARKER_TOOLTIP_ASSIGN).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable(LCLang.MARKER_TOOLTIP_CLEAR).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable(LCLang.MARKER_TOOLTIP_MODE).withStyle(ChatFormatting.DARK_GRAY));
    }
}
