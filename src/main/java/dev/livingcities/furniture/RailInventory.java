package dev.livingcities.furniture;

import dev.livingcities.registry.LCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Only the foot owns the two outfits. Keep empty slots when rotating a rack in home edit. */
public final class RailInventory extends BlockEntity {
    private final NonNullList<ItemStack> slots = NonNullList.withSize(2, ItemStack.EMPTY);
    private boolean initialized;

    public RailInventory(BlockPos pos, BlockState state) {
        super(LCBlockEntities.RAIL.get(), pos, state);
    }

    public ItemStack get(int slot) { return slots.get(slot); }

    void put(int slot, ItemStack stack) {
        slots.set(slot, stack);
        changed();
    }

    List<ItemStack> drain() {
        List<ItemStack> contents = List.copyOf(slots);
        slots.clear();
        changed();
        return contents;
    }

    void restore(List<ItemStack> contents) {
        for (int i = 0; i < 2; i++) slots.set(i, i < contents.size() ? contents.get(i) : ItemStack.EMPTY);
        changed();
    }

    private void changed() {
        initialized = true;
        setChanged();
        if (level instanceof ServerLevel server) {
            BlockState state = getBlockState();
            server.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) stockOnce(server);
    }

    // Only world-generated and legacy racks start dressed. A saved empty rack stays empty.
    void stockOnce(ServerLevel server) {
        if (initialized) return;
        long seed = server.getSeed() ^ (server.getSeed() >>> 32);
        int x = worldPosition.getX(), y = worldPosition.getY(), z = worldPosition.getZ();
        int n = Garment.STYLES.size();
        int a = Math.floorMod(seed + 5L*x + 7L*z + 3L*y, n);
        // An even offset and odd strides keep neighbouring bays disjoint.
        int b = (a + 2 + 2 * Math.floorMod(seed + 3L*x + z + y, 7)) % n;
        if (Garment.STYLES.get(a).trousers && Garment.STYLES.get(b).trousers) b -= 8;
        slots.set(0, new ItemStack(Garment.STYLES.get(a).item()));
        slots.set(1, new ItemStack(Garment.STYLES.get(b).item()));
        changed();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putBoolean("Dressed", initialized);
        ContainerHelper.saveAllItems(tag, slots, provider);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        slots.clear();
        ContainerHelper.loadAllItems(tag, slots, provider);
        initialized = tag.getBoolean("Dressed") || slots.stream().anyMatch(s -> !s.isEmpty());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        return saveWithoutMetadata(provider);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
