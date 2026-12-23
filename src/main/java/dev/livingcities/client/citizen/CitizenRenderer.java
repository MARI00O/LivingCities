package dev.livingcities.client.citizen;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.config.LCClientConfig;
import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Picks the wide or slim player model per citizen and delegates rendering to it. */
public final class CitizenRenderer extends EntityRenderer<CitizenEntity> {
    private static final double BUSY_LABEL_DISTANCE = 16.0D;

    private final CitizenModelRenderer wide;
    private final CitizenModelRenderer slim;

    public CitizenRenderer(EntityRendererProvider.Context context) {
        super(context);
        var wardrobe = new CityWardrobe(context.getResourceManager());
        this.wide = new CitizenModelRenderer(context, false, wardrobe);
        this.slim = new CitizenModelRenderer(context, true, wardrobe);
        this.shadowRadius = 0.5F;
    }

    private CitizenModelRenderer pick(CitizenEntity entity) {
        if (entity.isOriginalPair()) {
            return entity.gender() == Gender.FEMALE ? slim : wide;
        }
        return entity.hasSlimModel() ? slim : wide;
    }

    @Override
    public void render(CitizenEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        pick(entity).render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        Player viewer = Minecraft.getInstance().player;
        if (viewer == null || !Minecraft.renderNames() || entity.isInvisibleTo(viewer)) {
            return;
        }
        if (entity.talkingWith().filter(id -> !id.equals(viewer.getUUID())).isPresent()
                && entityRenderDispatcher.distanceToSqr(entity) < BUSY_LABEL_DISTANCE * BUSY_LABEL_DISTANCE) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.3F, 0.0F);
            renderNameTag(entity, Component.translatable(LCLang.CITIZEN_BUSY_LABEL).withStyle(ChatFormatting.YELLOW),
                    poseStack, buffer, packedLight, partialTicks);
            poseStack.popPose();
        } else if (entity.inStreetChat() && entity.talkingWith().isEmpty() && LCClientConfig.HUD.streetBubbles.get()) {
            StreetBubble.render(entity, partialTicks, poseStack, buffer, packedLight, entityRenderDispatcher, getFont());
        }
    }

    @Override
    public ResourceLocation getTextureLocation(CitizenEntity entity) {
        return pick(entity).getTextureLocation(entity);
    }
}
