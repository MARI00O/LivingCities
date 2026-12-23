package dev.livingcities.client.citizen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.livingcities.citizen.entity.CitizenEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Renders a citizen with the player model (wide or slim arms) and shared wardrobe components. */
final class CitizenModelRenderer extends HumanoidMobRenderer<CitizenEntity, PlayerModel<CitizenEntity>> {
    CitizenModelRenderer(EntityRendererProvider.Context context, boolean slim, CityWardrobe wardrobe) {
        super(context, new CitizenModel(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim, context, wardrobe), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
    }

    /** Add small conversational movements to the vanilla pose, including its matching outer skin layer. */
    private static final class CitizenModel extends PlayerModel<CitizenEntity> {
        private final OutfitModel outfit;
        private final CityWardrobe wardrobe;
        private CityWardrobe.Suit suit;
        private boolean distant;

        CitizenModel(ModelPart root, boolean slim, EntityRendererProvider.Context context, CityWardrobe wardrobe) {
            super(root, slim);
            this.wardrobe = wardrobe;
            outfit = new OutfitModel(context.getResourceManager(), slim, this);
        }

        @Override
        public void renderToBuffer(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color) {
            if (suit == null) {
                outfit.render(stack, buffer, light, overlay, color);
            } else {
                suit.render(this, distant, stack, buffer, light, overlay, color);
            }
        }

        @Override
        public void setupAnim(CitizenEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                              float netHeadYaw, float headPitch) {
            suit = entity.isOriginalPair() ? null : wardrobe.get(entity.appearancePacked(), entity.visualProfile());
            distant = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(entity.position()) > 256;
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            if (!entity.inStreetChat() || entity.isSleeping() || entity.swinging || entity.isUsingItem()) {
                return;
            }
            float time = entity.streetLineAge() + (ageInTicks - entity.tickCount);
            if (entity.streetLine() == null) {
                // A short nod near the end of the other citizen's sentence.
                head.xRot += 0.16F * pulse(time, 32, 48);
                hat.copyFrom(head);
                return;
            }
            boolean right = entity.getMainArm() == HumanoidArm.RIGHT;
            if (!entity.getMainHandItem().isEmpty()) {
                if (!entity.getOffhandItem().isEmpty()) {
                    return;
                }
                right = !right;
            }
            ModelPart arm = right ? rightArm : leftArm;
            float gesture = pulse(time, 3, 32) + 0.48F * pulse(time, 29, 51);
            arm.xRot -= 0.52F * gesture;
            arm.zRot += (right ? 0.31F : -0.31F) * gesture;
            (right ? rightSleeve : leftSleeve).copyFrom(arm);
        }

        private static float pulse(float time, int start, int end) {
            if (time <= start || time >= end) {
                return 0.0F;
            }
            float wave = Mth.sin((time - start) * Mth.PI / (end - start));
            return wave * wave;
        }
    }

    @Override
    public void render(CitizenEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        // Hold carried things (e.g. a purchase) in front instead of letting them dangle.
        HumanoidModel.ArmPose main = entity.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        HumanoidModel.ArmPose off = entity.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        boolean rightHanded = entity.getMainArm() == HumanoidArm.RIGHT;
        model.rightArmPose = rightHanded ? main : off;
        model.leftArmPose = rightHanded ? off : main;
        model.crouching = entity.isCrouching();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    protected net.minecraft.client.renderer.RenderType getRenderType(CitizenEntity citizen, boolean bodyVisible,
                                                                      boolean translucent, boolean glowing) {
        if (!bodyVisible || translucent) return super.getRenderType(citizen, bodyVisible, translucent, glowing);
        return net.minecraft.client.renderer.RenderType.entityCutoutNoCull(getTextureLocation(citizen));
    }

    @Override
    public ResourceLocation getTextureLocation(CitizenEntity entity) {
        if (entity.isOriginalPair()) return ((CitizenModel) model).outfit.texture;
        return CityWardrobe.TEXTURE;
    }

    /** Names show like a player's when looked at, or always with a visible name tag. */
    @Override
    protected boolean shouldShowName(CitizenEntity entity) {
        if (entity.isOutfitPreview()) return false;
        if (super.shouldShowName(entity)) {
            return true;
        }
        Minecraft minecraft = Minecraft.getInstance();
        return Minecraft.renderNames() && entity == entityRenderDispatcher.crosshairPickEntity
                && minecraft.player != null && !entity.isInvisibleTo(minecraft.player) && !entity.isVehicle();
    }
}
