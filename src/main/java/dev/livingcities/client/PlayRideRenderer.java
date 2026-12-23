package dev.livingcities.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.livingcities.content.play.RideEntity;
import dev.livingcities.content.play.SwingBlock;
import dev.livingcities.furniture.FurnitureCatalog;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** Reuse the very same baked models as the idle block. Rotate the chains around the beam, not the saddle. */
public final class PlayRideRenderer extends EntityRenderer<RideEntity> {
    private final BlockRenderDispatcher blocks;

    public PlayRideRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public ResourceLocation getTextureLocation(RideEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(RideEntity ride, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float a = ride.renderAngle(partial);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - ride.front().toYRot()));
        if (ride.round()) {
            pose.mulPose(Axis.YP.rotation(-a));
            pose.translate(-.5, -RideEntity.HEIGHT, -.5);
            draw(FurnitureCatalog.of("play_spinner", "").getBlock().defaultBlockState(), pose, buffers, light);
        } else {
            pose.pushPose();
            pose.translate(0, RideEntity.LENGTH, 0);
            pose.mulPose(Axis.XP.rotation(a));
            pose.translate(-.5, 1 - RideEntity.LENGTH - RideEntity.HEIGHT, -.5);
            draw(SwingBlock.section(Direction.NORTH, 1), pose, buffers, light);
            pose.popPose();
            var offset = RideEntity.offset(Direction.NORTH, a);
            pose.translate(-.5, offset.y - RideEntity.HEIGHT, offset.z - .5);
            draw(SwingBlock.section(Direction.NORTH, 0), pose, buffers, light);
        }
        pose.popPose();
    }

    private void draw(BlockState state, PoseStack pose, MultiBufferSource buffers, int light) {
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }
}
