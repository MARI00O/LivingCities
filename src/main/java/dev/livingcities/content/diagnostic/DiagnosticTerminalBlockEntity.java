package dev.livingcities.content.diagnostic;

import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Stores the terminal counter. The value survives chunk unloads and server restarts. */
public class DiagnosticTerminalBlockEntity extends BlockEntity implements MenuProvider {
    private static final String TAG_COUNT = "Count";

    private int count;

    /** Server-side view of the counter that the menu synchronizes to the client every tick. */
    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DiagnosticTerminalMenu.DATA_COUNT -> count;
                case DiagnosticTerminalMenu.DATA_MAX -> maxCount();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Values are authoritative on the server; client writes are ignored.
        }

        @Override
        public int getCount() {
            return DiagnosticTerminalMenu.DATA_SIZE;
        }
    };

    public DiagnosticTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(LCBlockEntities.DIAGNOSTIC_TERMINAL.get(), pos, state);
    }

    public int count() {
        return count;
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    /** Increments the counter. Returns {@code false} if the configured limit is reached. */
    public boolean increment() {
        if (count >= maxCount()) {
            return false;
        }
        count++;
        setChanged();
        return true;
    }

    public void reset() {
        if (count != 0) {
            count = 0;
            setChanged();
        }
    }

    public static int maxCount() {
        return LCGameplayConfig.DIAGNOSTICS.terminalMaxCount.get();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_COUNT, count);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        count = Math.max(0, tag.getInt(TAG_COUNT));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(LCLang.DIAGNOSTIC_TERMINAL_TITLE);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new DiagnosticTerminalMenu(containerId, inventory, this);
    }
}
