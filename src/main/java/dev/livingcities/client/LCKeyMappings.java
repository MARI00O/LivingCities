package dev.livingcities.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.livingcities.client.screen.QuestLogScreen;
import dev.livingcities.client.screen.WorkScreen;
import dev.livingcities.lang.LCLang;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Key bindings of LivingCities (Options → Controls → Key Binds → LivingCities). */
public final class LCKeyMappings {
    public static final KeyMapping QUEST_LOG = new KeyMapping(LCLang.KEY_QUEST_LOG, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, LCLang.KEY_CATEGORY);
    public static final KeyMapping WORK = new KeyMapping(LCLang.KEY_WORK, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, LCLang.KEY_CATEGORY);

    /** Business management screen (Stage 9). */
    public static final KeyMapping BUSINESS = new KeyMapping(LCLang.KEY_BUSINESS, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, LCLang.KEY_CATEGORY);

    /** Family screen (Stage 10). */
    public static final KeyMapping FAMILY = new KeyMapping(LCLang.KEY_FAMILY, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, LCLang.KEY_CATEGORY);

    /** Smartphone (Stage 11): opens the phone, answers a ringing call. */
    public static final KeyMapping PHONE = new KeyMapping(dev.livingcities.lang.LCPhoneLang.KEY_PHONE, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, LCLang.KEY_CATEGORY);

    /** Home edit mode on/off (Stage 8). */
    public static final KeyMapping FURNITURE_EDIT = new KeyMapping(LCLang.KEY_FURNITURE_EDIT, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, LCLang.KEY_CATEGORY);
    /** Furniture catalog of the edit mode. */
    public static final KeyMapping FURNITURE_CATALOG = new KeyMapping(LCLang.KEY_FURNITURE_CATALOG, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, LCLang.KEY_CATEGORY);
    public static final KeyMapping FURNITURE_ROTATE = new KeyMapping(LCLang.KEY_FURNITURE_ROTATE, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, LCLang.KEY_CATEGORY);
    public static final KeyMapping FURNITURE_VARIANT = new KeyMapping(LCLang.KEY_FURNITURE_VARIANT, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, LCLang.KEY_CATEGORY);

    private LCKeyMappings() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(QUEST_LOG);
        event.register(WORK);
        event.register(FURNITURE_EDIT);
        event.register(FURNITURE_CATALOG);
        event.register(FURNITURE_ROTATE);
        event.register(FURNITURE_VARIANT);
        event.register(BUSINESS);
        event.register(FAMILY);
        event.register(PHONE);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (QUEST_LOG.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new QuestLogScreen());
            }
        }
        dev.livingcities.client.furniture.ClientHomeEdit.tick();
        while (FURNITURE_EDIT.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                dev.livingcities.network.LCNetwork.sendToServer(dev.livingcities.network.c2s.FurnitureActionPayload.of(
                        dev.livingcities.network.c2s.FurnitureActionPayload.Action.TOGGLE_EDIT));
            }
        }
        boolean editing = dev.livingcities.client.furniture.ClientHomeEdit.active() && minecraft.screen == null;
        while (FURNITURE_CATALOG.consumeClick()) {
            if (editing) {
                minecraft.setScreen(new dev.livingcities.client.furniture.HomeEditScreen());
            }
        }
        while (FURNITURE_ROTATE.consumeClick()) {
            if (editing) {
                dev.livingcities.client.furniture.ClientHomeEdit.rotateKey();
            }
        }
        while (FURNITURE_VARIANT.consumeClick()) {
            if (editing) {
                dev.livingcities.client.furniture.ClientHomeEdit.variantKey(net.minecraft.client.gui.screens.Screen.hasShiftDown());
            }
        }
        while (BUSINESS.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                dev.livingcities.network.LCNetwork.sendToServer(dev.livingcities.network.c2s.BusinessActionPayload.of(
                        dev.livingcities.network.c2s.BusinessActionPayload.Action.OPEN, ""));
            }
        }
        while (FAMILY.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                dev.livingcities.client.family.PlayerLookSampler.openFamilyScreen();
            }
        }
        dev.livingcities.client.phone.ClientPhone.tick();
        while (PHONE.consumeClick()) {
            dev.livingcities.client.phone.ClientPhone.phoneKey();
        }
        while (WORK.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new WorkScreen());
            }
        }
    }
}
