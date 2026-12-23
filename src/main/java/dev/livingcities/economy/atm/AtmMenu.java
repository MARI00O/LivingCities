package dev.livingcities.economy.atm;

import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;

/**
 * Menu of the ATM. It has no slots: account data arrives via {@code BankSyncPayload} and operations are sent
 * with {@code BankActionPayload}. The menu only ties the open screen to a reachable ATM block.
 */
public class AtmMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerLevelAccess access;

    /** Client constructor, invoked through {@code IMenuTypeExtension} with the position written by the server. */
    public AtmMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, extraData.readBlockPos(), ContainerLevelAccess.NULL);
    }

    /** Server constructor. */
    public AtmMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, pos, ContainerLevelAccess.create(inventory.player.level(), pos));
    }

    private AtmMenu(int containerId, BlockPos pos, ContainerLevelAccess access) {
        super(LCMenus.ATM.get(), containerId);
        this.pos = pos;
        this.access = access;
    }

    public BlockPos pos() {
        return pos;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, LCBlocks.ATM.get());
    }
}
