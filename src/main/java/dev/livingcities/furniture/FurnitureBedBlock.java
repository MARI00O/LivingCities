package dev.livingcities.furniture;

import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A furniture bed. It is a real {@link BedBlock} (players sleep and set their spawn, citizens find it as a home bed)
 * drawn with a block model instead of the vanilla bed renderer. {@code FACING} points from the foot to the head.
 */
public class FurnitureBedBlock extends BedBlock {
    private final FurnitureType type;
    private final String variant;

    public FurnitureBedBlock(FurnitureType type, String variant, Properties properties) {
        super(DyeColor.WHITE, properties);
        this.type = type;
        this.variant = variant;
    }

    public FurnitureType type() {
        return type;
    }

    public String variant() {
        return variant;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FurniturePartBlockEntity(pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(type.category().translationKey()).withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable(LCLang.FURNITURE_TOOLTIP_BED).withStyle(ChatFormatting.GRAY));
    }
}
