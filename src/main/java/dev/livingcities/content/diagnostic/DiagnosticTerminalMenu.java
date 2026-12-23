package dev.livingcities.content.diagnostic;

import dev.livingcities.lang.LCLang;
import dev.livingcities.network.c2s.DiagnosticTerminalActionPayload;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCMenus;
import dev.livingcities.registry.LCSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Menu of the Diagnostic Terminal. Has no item slots; it synchronizes the counter via {@link ContainerData}
 * and receives actions through {@link DiagnosticTerminalActionPayload}.
 */
public class DiagnosticTerminalMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 0;
    public static final int DATA_MAX = 1;
    public static final int DATA_SIZE = 2;

    private final ContainerLevelAccess access;
    private final ContainerData data;
    private final BlockPos pos;
    /** Present only on the server. */
    @Nullable
    private final DiagnosticTerminalBlockEntity terminal;

    /** Client constructor, invoked through {@code IMenuTypeExtension} with the position written by the server. */
    public DiagnosticTerminalMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, extraData.readBlockPos(), new SimpleContainerData(DATA_SIZE), ContainerLevelAccess.NULL, null);
    }

    /** Server constructor. */
    public DiagnosticTerminalMenu(int containerId, Inventory inventory, DiagnosticTerminalBlockEntity terminal) {
        this(containerId, terminal.getBlockPos(), terminal.dataAccess(),
                ContainerLevelAccess.create(inventory.player.level(), terminal.getBlockPos()), terminal);
    }

    private DiagnosticTerminalMenu(int containerId, BlockPos pos, ContainerData data, ContainerLevelAccess access,
                                   @Nullable DiagnosticTerminalBlockEntity terminal) {
        super(LCMenus.DIAGNOSTIC_TERMINAL.get(), containerId);
        checkContainerDataCount(data, DATA_SIZE);
        this.pos = pos;
        this.data = data;
        this.access = access;
        this.terminal = terminal;
        addDataSlots(data);
    }

    public BlockPos pos() {
        return pos;
    }

    public int count() {
        return data.get(DATA_COUNT);
    }

    public int maxCount() {
        return data.get(DATA_MAX);
    }

    /** Executes a validated client action. Server only. */
    public void performAction(ServerPlayer player, DiagnosticTerminalActionPayload.Action action) {
        if (terminal == null || terminal.isRemoved()) {
            return;
        }
        switch (action) {
            case INCREMENT -> {
                if (terminal.increment()) {
                    float pitch = 0.8F + 0.8F * terminal.count() / (float) Math.max(1, DiagnosticTerminalBlockEntity.maxCount());
                    player.level().playSound(null, pos, LCSounds.DIAGNOSTIC_BEEP.get(), SoundSource.BLOCKS, 0.7F, pitch);
                } else {
                    player.displayClientMessage(Component.translatable(LCLang.DIAGNOSTIC_TERMINAL_LIMIT,
                            DiagnosticTerminalBlockEntity.maxCount()), true);
                }
            }
            case RESET -> {
                terminal.reset();
                player.level().playSound(null, pos, LCSounds.DIAGNOSTIC_BEEP.get(), SoundSource.BLOCKS, 0.7F, 0.6F);
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, LCBlocks.DIAGNOSTIC_TERMINAL.get());
    }
}
