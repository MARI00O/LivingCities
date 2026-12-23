package dev.livingcities.furniture;

import dev.livingcities.registry.LCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Inventory of a storage furniture piece: 1–3 rows of 9 slots, opened as a chest screen. */
public class FurnitureStorageBlockEntity extends RandomizableContainerBlockEntity {
    private final int rows;
    private NonNullList<ItemStack> items;
    // ChestMenu calls startOpen/stopOpen for each viewer. A shared door only moves on the first/last one.
    private java.util.Set<java.util.UUID> viewers;

    public FurnitureStorageBlockEntity(BlockPos pos, BlockState state) {
        super(LCBlockEntities.FURNITURE_STORAGE.get(), pos, state);
        this.rows = state.getBlock() instanceof FurnitureBlock furniture ? Math.max(1, Math.min(6, furniture.type().storageRows())) : 1;
        this.items = NonNullList.withSize(rows * 9, ItemStack.EMPTY);
    }

    @Override
    public void startOpen(Player player) {
        if (level == null || level.isClientSide() || isRemoved() || player.isSpectator()) {
            return;
        }
        if (viewers == null) {
            viewers = new java.util.HashSet<>();
        }
        if (viewers.add(player.getUUID()) && viewers.size() == 1) {
            doorSound(true);
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (viewers != null && viewers.remove(player.getUUID()) && viewers.isEmpty()) {
            viewers = null;
            if (!isRemoved()) {
                doorSound(false);
            }
        }
    }

    private void doorSound(boolean open) {
        if (level != null && getBlockState().getBlock() instanceof FurnitureBlock piece) {
            FurnitureSounds.storage(piece.type().id(), open).play(level, worldPosition, open ? 0.46F : 0.37F);
        }
    }

    @Override
    public int getContainerSize() {
        return rows * 9;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        MenuType<ChestMenu> menu = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
        return new ChestMenu(menu, containerId, inventory, this, rows);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items, registries);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items, registries);
        }
    }
}
