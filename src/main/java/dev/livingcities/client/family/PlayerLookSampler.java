package dev.livingcities.client.family;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.livingcities.LivingCities;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.FamilyActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import java.io.InputStream;
import java.util.Optional;

/**
 * Opens the family screen and, on the way, samples the local player's skin: the average colour of the cheeks (skin
 * tone) and of the top of the head (hair). The server uses these colours so that children born into the family look
 * like a blend of the player and the spouse. Sampling is best effort: any failure just sends -1 (unknown).
 */
public final class PlayerLookSampler {
    private PlayerLookSampler() {
    }

    public static void openFamilyScreen() {
        int[] look = sample();
        LCNetwork.sendToServer(new FamilyActionPayload(FamilyActionPayload.Action.OPEN, 0, "", look[0], look[1]));
    }

    /** Returns {skinRgb, hairRgb}, -1 for an unknown value. */
    private static int[] sample() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return new int[]{-1, -1};
        }
        try (NativeImage image = read(minecraft, minecraft.player.getSkin())) {
            if (image == null || image.getWidth() < 64 || image.getHeight() < 32) {
                return new int[]{-1, -1};
            }
            int scale = image.getWidth() / 64;
            // Face front is x 8..15, y 8..15: cheeks are the lower rows beside the mouth; the top face is x 8..15, y 0..7.
            int skin = average(image, 9 * scale, 13 * scale, 14 * scale, 15 * scale, scale);
            int hair = average(image, 8 * scale, 0, 16 * scale, 8 * scale, scale);
            return new int[]{skin, hair};
        } catch (Exception | LinkageError e) {
            LivingCities.LOGGER.debug("Could not sample the player skin for the family look", e);
            return new int[]{-1, -1};
        }
    }

    @Nullable
    private static NativeImage read(Minecraft minecraft, PlayerSkin skin) throws Exception {
        ResourceLocation location = skin.texture();
        Optional<Resource> resource = minecraft.getResourceManager().getResource(location);
        if (resource.isPresent()) {
            try (InputStream stream = resource.get().open()) {
                return NativeImage.read(stream);
            }
        }
        // A downloaded skin only lives on the GPU: read it back from the texture.
        AbstractTexture texture = minecraft.getTextureManager().getTexture(location);
        RenderSystem.assertOnRenderThread();
        RenderSystem.bindTexture(texture.getId());
        int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (width <= 0 || height <= 0 || width > 1024 || height > 1024) {
            return null;
        }
        NativeImage image = new NativeImage(width, height, false);
        image.downloadTexture(0, false);
        return image;
    }

    /** Average RGB of the opaque pixels of a rectangle (end exclusive), or -1 if none. */
    private static int average(NativeImage image, int x0, int y0, int x1, int y1, int step) {
        long r = 0;
        long g = 0;
        long b = 0;
        int count = 0;
        for (int y = y0; y < Math.min(y1, image.getHeight()); y += Math.max(1, step)) {
            for (int x = x0; x < Math.min(x1, image.getWidth()); x += Math.max(1, step)) {
                int abgr = image.getPixelRGBA(x, y);
                if ((abgr >>> 24) < 128) {
                    continue;
                }
                r += abgr & 0xFF;
                g += (abgr >> 8) & 0xFF;
                b += (abgr >> 16) & 0xFF;
                count++;
            }
        }
        if (count == 0) {
            return -1;
        }
        return (int) (r / count) << 16 | (int) (g / count) << 8 | (int) (b / count);
    }
}
