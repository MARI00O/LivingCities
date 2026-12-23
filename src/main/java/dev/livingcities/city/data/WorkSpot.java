package dev.livingcities.city.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.livingcities.city.JobRole;
import net.minecraft.core.BlockPos;

import java.util.stream.IntStream;

/**
 * A job position in a building: where the worker stands (the floor block below the standing spot, or a Shop
 * Counter for shopkeepers) and the role. Saved as {@code [x, y, z, role]} ({@link JobRole} is append-only).
 */
public record WorkSpot(BlockPos pos, JobRole role) {
    public static final Codec<WorkSpot> CODEC = Codec.INT_STREAM.comapFlatMap(stream -> {
        int[] values = stream.toArray();
        JobRole[] roles = JobRole.values();
        if (values.length != 4 || values[3] < 0 || values[3] >= roles.length) {
            return DataResult.error(() -> "Invalid work spot");
        }
        return DataResult.success(new WorkSpot(new BlockPos(values[0], values[1], values[2]), roles[values[3]]));
    }, spot -> IntStream.of(spot.pos.getX(), spot.pos.getY(), spot.pos.getZ(), spot.role.ordinal()));
}
