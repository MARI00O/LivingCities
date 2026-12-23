package dev.livingcities.phone;

import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds the phone lying on a charger and charges it once per second. */
public class PhoneChargerBlockEntity extends BlockEntity {
    private ItemStack phone = ItemStack.EMPTY;
    /** Fractional charge carried over between seconds (tenths of a percent). */
    private double pending;

    public PhoneChargerBlockEntity(BlockPos pos, BlockState state) {
        super(LCBlockEntities.PHONE_CHARGER.get(), pos, state);
    }

    public ItemStack phone() {
        return phone;
    }

    void insert(ItemStack stack) {
        phone = stack;
        pending = 0.0D;
        setChanged();
        updateState();
    }

    ItemStack take() {
        ItemStack taken = phone;
        phone = ItemStack.EMPTY;
        setChanged();
        updateState();
        return taken;
    }

    private void updateState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        int value = phone.getItem() instanceof SmartphoneItem item ? item.tier().chargerState() : 0;
        BlockState state = getBlockState();
        if (state.hasProperty(PhoneChargerBlock.PHONE) && state.getValue(PhoneChargerBlock.PHONE) != value) {
            level.setBlock(worldPosition, state.setValue(PhoneChargerBlock.PHONE, value), Block.UPDATE_ALL);
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, PhoneChargerBlockEntity charger) {
        if (charger.phone.isEmpty() || level.getGameTime() % 20L != 0L || !(charger.phone.getItem() instanceof SmartphoneItem item)) {
            return;
        }
        PhoneState phoneState = SmartphoneItem.state(charger.phone);
        if (phoneState.charge() >= PhoneState.FULL) {
            return;
        }
        // chargePerMinute is in percent; a second adds 1/60 of it, in tenths of a percent.
        charger.pending += LCGameplayConfig.PHONE.chargePerMinute.get() * 10.0D / 60.0D * item.tier().charge();
        int whole = (int) charger.pending;
        if (whole > 0) {
            charger.pending -= whole;
            SmartphoneItem.setState(charger.phone, phoneState.withCharge(phoneState.charge() + whole));
            charger.setChanged();
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        phone = tag.contains("phone") ? ItemStack.parseOptional(registries, tag.getCompound("phone")) : ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!phone.isEmpty()) {
            tag.put("phone", phone.save(registries));
        }
    }
}
