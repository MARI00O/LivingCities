package dev.livingcities.client.citizen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.livingcities.citizen.ai.StreetChat;
import dev.livingcities.citizen.entity.CitizenEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;

/** One localised line above the speaker. Both the text and the panel use normal world depth and light. */
final class StreetBubble {
    private static final float RANGE = 12.0F;
    private static final float SCALE = 0.020F;

    private StreetBubble() {
    }

    static void render(CitizenEntity entity, float partialTicks, PoseStack stack, MultiBufferSource buffer,
                       int light, EntityRenderDispatcher dispatcher, Font font) {
        double distanceSqr = dispatcher.distanceToSqr(entity);
        if (distanceSqr >= RANGE * RANGE) {
            return;
        }
        Component line = entity.streetLine();
        if (line == null) {
            return;
        }
        Vec3 anchor = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTicks));
        if (anchor == null) {
            return;
        }
        float age = entity.streetLineAge() + partialTicks;
        float fade = Math.min(1.0F, Math.min(age / 4.0F, (StreetChat.TURN - age) / 6.0F));
        fade *= Mth.clamp((RANGE - (float) Math.sqrt(distanceSqr)) / 2.0F, 0.0F, 1.0F);
        if (fade < 0.1F) {
            return;
        }

        List<FormattedCharSequence> rows = wrap(font, line);
        int width = 0;
        for (FormattedCharSequence row : rows) {
            width = Math.max(width, font.width(row));
        }
        if (width == 0) {
            return;
        }
        int spacing = font.lineHeight + 1;
        int top = -rows.size() * spacing - 13;
        int half = (width + 1) / 2 + 5;
        stack.pushPose();
        // The name starts at y = 0 in this camera-facing plane. Keep the tail above it even when looking down.
        stack.translate(anchor.x, anchor.y + 0.5D, anchor.z);
        stack.mulPose(dispatcher.cameraOrientation());
        stack.scale(SCALE, -SCALE, SCALE);
        Matrix4f pose = stack.last().pose();
        VertexConsumer backdrop = buffer.getBuffer(RenderType.textBackground());
        int fill = (Math.round(fade * 222) << 24) | 0x14232B;
        // Non-overlapping strips keep the translucent corners and stepped tail the same colour as the centre.
        rect(backdrop, pose, -half + 2, top, half - 2, top + 2, fill, light);
        rect(backdrop, pose, -half, top + 2, half, -9, fill, light);
        rect(backdrop, pose, -half + 2, -9, half - 2, -7, fill, light);
        rect(backdrop, pose, -4, -7, 4, -5, fill, light);
        rect(backdrop, pose, -2, -5, 2, -3, fill, light);

        int ink = (Math.round(fade * 255) << 24) | 0xFFF9E9;
        int y = top + 4;
        for (FormattedCharSequence row : rows) {
            font.drawInBatch(row, -font.width(row) * 0.5F, y, ink, false, pose, buffer, Font.DisplayMode.NORMAL, 0, light);
            y += spacing;
        }
        stack.popPose();
    }

    /** Aim for two balanced rows, allowing wider words in translations and custom fonts. */
    private static List<FormattedCharSequence> wrap(Font font, Component line) {
        int width = font.width(line);
        if (width <= 116) {
            return List.of(line.getVisualOrderText());
        }
        List<FormattedCharSequence> rows = font.split(line, width / 2 + 18);
        if (rows.size() > 2) {
            rows = font.split(line, width * 2 / 3 + 8);
        }
        return rows.size() <= 2 ? rows : List.of(line.getVisualOrderText());
    }

    private static void rect(VertexConsumer out, Matrix4f pose, int x0, int y0, int x1, int y1, int color, int light) {
        // A fraction of a pixel behind the lettering, in the same orientation as vanilla name tags.
        out.addVertex(pose, x0, y0, -0.1F).setColor(color).setLight(light);
        out.addVertex(pose, x0, y1, -0.1F).setColor(color).setLight(light);
        out.addVertex(pose, x1, y1, -0.1F).setColor(color).setLight(light);
        out.addVertex(pose, x1, y0, -0.1F).setColor(color).setLight(light);
    }
}
