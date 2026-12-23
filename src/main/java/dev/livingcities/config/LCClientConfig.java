package dev.livingcities.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client-only preferences ({@code config/livingcities-client.toml}). */
public final class LCClientConfig {
    public static final Hud HUD;
    public static final Phone PHONE;
    public static final ModConfigSpec SPEC;

    static {
        LCConfigBuilder b = new LCConfigBuilder();
        HUD = new Hud(b);
        PHONE = new Phone(b);
        SPEC = b.build();
    }

    private LCClientConfig() {
    }

    public static final class Hud {
        public final ModConfigSpec.BooleanValue useToasts;
        public final ModConfigSpec.BooleanValue questMarker;
        public final ModConfigSpec.BooleanValue streetBubbles;

        Hud(LCConfigBuilder b) {
            b.push("hud", "On-screen notifications.");
            useToasts = b.bool("useToasts", "Show LivingCities notifications as toasts instead of chat messages.", true);
            streetBubbles = b.bool("streetBubbles", "Show speech bubbles for nearby conversations between citizens.", true);
            questMarker = b.bool("questMarker", "Show the marker of the tracked quest and asked directions at the top of the screen.", true);
            b.pop();
        }
    }

    /** Smartphone (Stage 11). */
    public static final class Phone {
        public final ModConfigSpec.BooleanValue navigationLine;

        Phone(LCConfigBuilder b) {
            b.push("smartphone", "Smartphone.");
            navigationLine = b.bool("navigationLine", "Draw arrows on the ground towards the place of a GPS route.", true);
            b.pop();
        }
    }
}
