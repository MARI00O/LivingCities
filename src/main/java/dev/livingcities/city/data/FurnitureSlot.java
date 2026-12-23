package dev.livingcities.city.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.livingcities.city.FurnitureKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.stream.IntStream;

/**
 * A place for one piece of furniture: the block position, what belongs there and which way it faces.
 * Saved compactly as {@code [x, y, z, kind, facing]} (enum ordinals; {@link FurnitureKind} is append-only).
 */
public record FurnitureSlot(BlockPos pos, FurnitureKind kind, Direction facing) {
    public static final Codec<FurnitureSlot> CODEC = Codec.INT_STREAM.comapFlatMap(stream -> {
        int[] values = stream.toArray();
        if (values.length != 5) {
            return DataResult.error(() -> "Furniture slot needs 5 values, got " + values.length);
        }
        FurnitureKind[] kinds = FurnitureKind.values();
        if (values[3] < 0 || values[3] >= kinds.length) {
            return DataResult.error(() -> "Unknown furniture kind " + values[3]);
        }
        return DataResult.success(new FurnitureSlot(new BlockPos(values[0], values[1], values[2]), kinds[values[3]],
                Direction.from3DDataValue(values[4])));
    }, slot -> IntStream.of(slot.pos.getX(), slot.pos.getY(), slot.pos.getZ(), slot.kind.ordinal(), slot.facing.get3DDataValue()));
}
