package dev.livingcities.client.phone;

import com.mojang.blaze3d.platform.NativeImage;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.network.c2s.PhoneActionPayload;
import dev.livingcities.phone.PhoneApp;
import dev.livingcities.phone.PhoneTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The Camera app (Stage 11). The phone screen closes and the game view becomes the viewfinder: look around as usual,
 * the mouse wheel zooms, left click takes a photo (without the interface), right click or the phone key goes back to
 * the phone. The photo is resized to the model's resolution and saved on this computer.
 */
public final class PhoneCamera {
    private static final float MAX_ZOOM = 4.0F;
    private static boolean active;
    private static float zoom = 1.0F;
    private static float shownZoom = 1.0F;
    private static int capture;
    private static boolean hidGui;
    private static long flashAt = -100;
    private static int saved;

    private PhoneCamera() {
    }

    public static boolean active() {
        return active;
    }

    public static void start() {
        Minecraft minecraft = Minecraft.getInstance();
        active = true;
        zoom = 1.0F;
        shownZoom = 1.0F;
        capture = 0;
        minecraft.setScreen(null);
        ClientPhone.send(PhoneActionPayload.Action.APP, PhoneApp.CAMERA.ordinal());
    }

    /** Leaves the camera; {@code backToPhone} reopens the phone at the gallery. */
    public static void stop(boolean backToPhone) {
        if (!active) {
            return;
        }
        active = false;
        restoreGui();
        capture = 0;
        if (backToPhone) {
            Minecraft.getInstance().setScreen(new PhoneScreen(PhoneApp.GALLERY));
        } else {
            ClientPhone.send(PhoneActionPayload.Action.CLOSE);
        }
    }

    public static float zoom() {
        return shownZoom;
    }

    public static int savedCount() {
        return saved;
    }

    public static float flash() {
        long since = ClientPhone.ticks() - flashAt;
        return since < 0 || since > 6 ? 0.0F : 1.0F - since / 6.0F;
    }

    public static void tick() {
        if (!active) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.isDeadOrDying()) {
            stop(false);
            return;
        }
        if (minecraft.screen != null && !(minecraft.screen instanceof PhoneScreen)) {
            // Escape menu, inventory…: leave the camera quietly.
            stop(false);
        }
    }

    // ------------------------------------------------------------------------------------------------ events

    public static void onFov(ViewportEvent.ComputeFov event) {
        if (active) {
            shownZoom += (zoom - shownZoom) * 0.25F;
            event.setFOV(event.getFOV() / shownZoom);
        }
    }

    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (active && Minecraft.getInstance().screen == null) {
            zoom = Mth.clamp(zoom * (event.getScrollDeltaY() > 0 ? 1.15F : 1.0F / 1.15F), 1.0F, MAX_ZOOM);
            event.setCanceled(true);
        }
    }

    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active || Minecraft.getInstance().screen != null) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.isAttack()) {
            if (capture == 0) {
                capture = 1;
            }
        } else if (event.isUseItem()) {
            stop(true);
        }
    }

    public static void onHand(RenderHandEvent event) {
        if (active) {
            event.setCanceled(true);
        }
    }

    /** Before a capture frame: hide the interface. */
    public static void onFramePre(RenderFrameEvent.Pre event) {
        if (active && capture == 1) {
            Minecraft minecraft = Minecraft.getInstance();
            hidGui = !minecraft.options.hideGui;
            minecraft.options.hideGui = true;
            capture = 2;
        }
    }

    /** After the capture frame is drawn (before it is shown): read it. */
    public static void onFramePost(RenderFrameEvent.Post event) {
        if (!active || capture != 2) {
            return;
        }
        capture = 0;
        Minecraft minecraft = Minecraft.getInstance();
        NativeImage shot;
        try {
            shot = Screenshot.takeScreenshot(minecraft.getMainRenderTarget());
        } finally {
            restoreGui();
        }
        PhoneTier tier = ClientPhone.tier();
        NativeImage photo = shot;
        int max = tier.photoWidth();
        if (max > 0 && shot.getWidth() > max) {
            int height = Math.max(1, Math.round(shot.getHeight() * (max / (float) shot.getWidth())));
            photo = new NativeImage(max, height, false);
            shot.resizeSubRectTo(0, 0, shot.getWidth(), shot.getHeight(), photo);
            shot.close();
        }
        flashAt = ClientPhone.ticks();
        Ringtones.shutter();
        PhotoStore.save(photo, tier.galleryLimit(), () -> {
            saved++;
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.translatable(LCPhoneLang.UI_CAMERA_SAVED).withStyle(ChatFormatting.GREEN), true);
            }
        });
    }

    private static void restoreGui() {
        if (hidGui) {
            Minecraft.getInstance().options.hideGui = false;
            hidGui = false;
        }
    }
}
