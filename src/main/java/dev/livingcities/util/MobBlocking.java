package dev.livingcities.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Collision for low decorations (benches, furniture, street furniture, mailboxes) as seen by mobs and the path
 * finder: the real shape raised to fence height over its footprint.
 * <p>
 * A bench seat or a coffee table is lower than a mob's step height, so citizens used to climb onto them, and the path
 * finder planned walks across their tops: citizens ended up stuck on benches, chairs and tables. With the raised shape
 * the path finder walks around them like around a fence, and mobs cannot step up. Players (and items, arrows…) keep
 * the real shape, so they can still jump onto a bench. Support and visual shapes stay the real ones.
 */
public final class MobBlocking {
    /** Fence height: too high to step or jump onto. */
    public static final double HEIGHT = 1.5D;
    /** Raised shapes per original shape (shapes are shared per block state, compared by identity). */
    private static final Map<VoxelShape, VoxelShape> RAISED = new ConcurrentHashMap<>();

    private MobBlocking() {
    }

    /** The collision shape for the context: raised for mobs and the path finder, real for everything else. */
    public static VoxelShape collision(VoxelShape shape, CollisionContext context) {
        if (shape.isEmpty() || keepsRealShape(context)) {
            return shape;
        }
        return RAISED.computeIfAbsent(shape, MobBlocking::raise);
    }

    /** Players, items and projectiles collide with the real shape; mobs and context-free queries see it raised. */
    private static boolean keepsRealShape(CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext) {
            Entity entity = entityContext.getEntity();
            return entity != null && !(entity instanceof Mob);
        }
        return false;
    }

    /** Shapes standing on the floor and lower than a fence get a box up to fence height over their footprint. */
    private static VoxelShape raise(VoxelShape shape) {
        if (Block.isShapeFullBlock(shape)) {
            return shape;
        }
        AABB bounds = shape.bounds();
        if (bounds.minY > 0.1D || bounds.maxY >= HEIGHT) {
            return shape;
        }
        return Shapes.or(shape, Shapes.box(bounds.minX, 0.0D, bounds.minZ, bounds.maxX, HEIGHT, bounds.maxZ));
    }
}
