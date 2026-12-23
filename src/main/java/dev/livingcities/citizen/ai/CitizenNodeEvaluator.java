package dev.livingcities.citizen.ai;

import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.registry.LCTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.jetbrains.annotations.Nullable;

/**
 * Walk evaluator with an extra cost for nodes standing on natural ground ({@code #livingcities:citizen_off_road}:
 * grass, dirt, sand...). Paths, sidewalks and floors cost nothing extra, so the path finder prefers them whenever the
 * detour is short.
 */
public class CitizenNodeEvaluator extends WalkNodeEvaluator {
    private final BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
    private float offRoadPenalty;

    @Override
    public void prepare(PathNavigationRegion region, Mob mob) {
        super.prepare(region, mob);
        offRoadPenalty = LCGameplayConfig.CITIZENS.offPathPenalty.get().floatValue();
    }

    @Nullable
    @Override
    protected Node findAcceptedNode(int x, int y, int z, int verticalDeltaLimit, double nodeFloorLevel,
                                    Direction direction, PathType pathType) {
        Node node = super.findAcceptedNode(x, y, z, verticalDeltaLimit, nodeFloorLevel, direction, pathType);
        if (node != null && offRoadPenalty > 0.0F && node.costMalus >= 0.0F
                && currentContext.getBlockState(below.set(node.x, node.y - 1, node.z)).is(LCTags.Blocks.CITIZEN_OFF_ROAD)) {
            node.costMalus = Math.max(node.costMalus, offRoadPenalty);
        }
        return node;
    }
}
