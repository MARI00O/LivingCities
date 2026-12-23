package dev.livingcities.client.phone;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.livingcities.client.quest.ClientQuestCache;
import dev.livingcities.config.LCClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The GPS navigation line (Stage 11): glowing arrows on the ground from the player towards the place of a route
 * started in the phone (Map, Real Estate, Jobs, messages). It fades out on arrival or when the route expires.
 */
public final class NavigationLine {
    private static final int ARROWS = 14;
    private static final double SPACING = 2.0D;

    private NavigationLine() {
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !LCClientConfig.PHONE.navigationLine.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.options.hideGui) {
            return;
        }
        ClientQuestCache.Waypoint marker = ClientQuestCache.marker(minecraft.level.getGameTime());
        if (marker == null || !ClientQuestCache.isRoute(marker)) {
            return;
        }
        Vec3 player = minecraft.player.position();
        BlockPos target = marker.pos();
        double dx = target.getX() + 0.5D - player.x;
        double dz = target.getZ() + 0.5D - player.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < ClientQuestCache.ARRIVAL_DISTANCE) {
            return;
        }
        double nx = dx / distance;
        double nz = dz / distance;
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.debugQuads());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        Matrix4f matrix = pose.last().pose();
        double phase = (System.currentTimeMillis() % 1000L) / 1000.0D * SPACING;
        for (int i = 0; i < ARROWS; i++) {
            double along = 1.5D + i * SPACING + phase;
            if (along > distance - 1.0D) {
                break;
            }
            double x = player.x + nx * along;
            double z = player.z + nz * along;
            double y = ground(minecraft, x, z, player.y) + 0.06D;
            float alpha = (float) (0.75D * (1.0D - i / (double) ARROWS));
            if (i == 0) {
                alpha *= (float) (phase / SPACING);
            }
            chevron(consumer, matrix, x, y, z, nx, nz, alpha);
        }
        pose.popPose();
        buffers.endBatch(RenderType.debugQuads());
    }

    private static double ground(Minecraft minecraft, double x, double z, double fallback) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (!minecraft.level.hasChunk(bx >> 4, bz >> 4)) {
            return fallback;
        }
        int top = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        // Indoors or under a roof: keep to the player's level.
        if (top > fallback + 3.0D || top < fallback - 6.0D) {
            return fallback;
        }
        return top;
    }

    /** A flat ">" made of two strips, pointing along (nx, nz). */
    private static void chevron(VertexConsumer consumer, Matrix4f matrix, double x, double y, double z, double nx, double nz, float alpha) {
        double sx = -nz;
        double sz = nx;
        double size = 0.45D;
        double width = 0.16D;
        // Tip in front, arms back to both sides.
        double tipX = x + nx * size;
        double tipZ = z + nz * size;
        for (int side = -1; side <= 1; side += 2) {
            double armX = x - nx * size + sx * size * side;
            double armZ = z - nz * size + sz * size * side;
            quad(consumer, matrix, tipX, tipZ, armX, armZ, nx, nz, y, width, alpha);
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, double x0, double z0, double x1, double z1,
                             double nx, double nz, double y, double width, float alpha) {
        // Thicken the segment along the travel direction.
        double ox = -nx * width;
        double oz = -nz * width;
        float r = 0.25F;
        float g = 0.62F;
        float b = 1.0F;
        consumer.addVertex(matrix, (float) x0, (float) y, (float) z0).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) (x0 + ox), (float) y, (float) (z0 + oz)).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) (x1 + ox), (float) y, (float) (z1 + oz)).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) x1, (float) y, (float) z1).setColor(r, g, b, alpha);
        // Back face, so the arrow shows from below too (stairs, slopes).
        consumer.addVertex(matrix, (float) x1, (float) y, (float) z1).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) (x1 + ox), (float) y, (float) (z1 + oz)).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) (x0 + ox), (float) y, (float) (z0 + oz)).setColor(r, g, b, alpha);
        consumer.addVertex(matrix, (float) x0, (float) y, (float) z0).setColor(r, g, b, alpha);
    }
}
