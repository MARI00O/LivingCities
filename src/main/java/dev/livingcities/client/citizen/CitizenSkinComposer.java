package dev.livingcities.client.citizen;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.CitizenAppearance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Builds a 64x64 player-format skin from the layer textures in
 * {@code assets/livingcities/textures/entity/citizen/<layer>/<index>.png}.
 * <p>
 * A complete look ({@link CitizenAppearance#look()}, young women) is drawn as it is, with only a uniform over it.
 * <p>
 * Order (bottom to top): skin, eyes, brows, mouth, bottom, shoes, top, beard, hair, accessory, uniform (a uniform
 * replaces top and bottom). Layers drawn in
 * grey are tinted: every pixel with equal red, green and blue is multiplied by the tint colour (hair colour for
 * brows, beard and hair; clothing colours for top and bottom). Layers are alpha-blended. Resource packs can replace
 * any layer. Must be used on the render thread.
 */
final class CitizenSkinComposer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SIZE = 64;
    private static final int NO_TINT = -1;

    private final Map<String, Optional<NativeImage>> layers = new HashMap<>();
    private final Set<String> reported = new HashSet<>();

    /** Composes the skin; the caller owns the returned image. */
    NativeImage compose(ResourceManager resources, CitizenAppearance look) {
        NativeImage out = new NativeImage(SIZE, SIZE, true);
        if (look.look() != CitizenAppearance.LOOK_NONE) {
            NativeImage full = layer(resources, "young_woman/" + (look.look() - 1));
            if (full != null) {
                // A complete drawn look: only a work uniform goes over it.
                draw(out, full, NO_TINT);
                if (look.uniform() > 0) {
                    draw(out, layer(resources, "uniform/" + (look.uniform() - 1) + "_slim"), NO_TINT);
                }
                return out;
            }
            look = look.withLook(CitizenAppearance.LOOK_NONE);
        }
        String slim = look.slim() ? "_slim" : "";
        int hairTint = CitizenAppearance.HAIR_COLORS[look.hairColor()];
        draw(out, layer(resources, "skin/" + look.skin() + slim), NO_TINT);
        draw(out, layer(resources, "eyes/" + look.eyes()), NO_TINT);
        draw(out, layer(resources, "brows/" + look.brows()), hairTint);
        draw(out, layer(resources, "mouth/" + look.mouth()), NO_TINT);
        boolean uniform = look.uniform() > 0;
        if (!uniform) {
            draw(out, layer(resources, "bottom/" + look.bottom()), CitizenAppearance.CLOTH_COLORS[look.bottomColor()]);
        }
        draw(out, layer(resources, "shoes/" + look.shoes()), NO_TINT);
        if (!uniform) {
            draw(out, layer(resources, "top/" + look.top() + slim), CitizenAppearance.CLOTH_COLORS[look.topColor()]);
        }
        if (look.beard() > 0) {
            draw(out, layer(resources, "beard/" + (look.beard() - 1)), hairTint);
        }
        if (look.hair() > 0) {
            draw(out, layer(resources, "hair/" + (look.hair() - 1)), hairTint);
        }
        if (look.accessory() > 0) {
            draw(out, layer(resources, "accessory/" + (look.accessory() - 1)), NO_TINT);
        }
        if (look.uniform() > 0) {
            draw(out, layer(resources, "uniform/" + (look.uniform() - 1) + slim), NO_TINT);
        }
        return out;
    }

    @Nullable
    private NativeImage layer(ResourceManager resources, String path) {
        return layers.computeIfAbsent(path, key -> load(resources, key)).orElse(null);
    }

    private Optional<NativeImage> load(ResourceManager resources, String path) {
        ResourceLocation location = LivingCities.id("textures/entity/citizen/" + path + ".png");
        Optional<Resource> resource = resources.getResource(location);
        if (resource.isEmpty()) {
            report(path, "missing texture " + location);
            return Optional.empty();
        }
        try (InputStream stream = resource.get().open()) {
            NativeImage image = NativeImage.read(stream);
            if (image.getWidth() != SIZE || image.getHeight() != SIZE) {
                image.close();
                report(path, "texture " + location + " is not 64x64");
                return Optional.empty();
            }
            return Optional.of(image);
        } catch (IOException | RuntimeException e) {
            report(path, "cannot read " + location + ": " + e.getMessage());
            return Optional.empty();
        }
    }

    private void report(String path, String message) {
        if (reported.add(path)) {
            LOGGER.warn("Citizen skin layer skipped: {}", message);
        }
    }

    /** Alpha-blends {@code layer} over {@code target}. NativeImage pixels are ABGR. */
    private static void draw(NativeImage target, @Nullable NativeImage layer, int tint) {
        if (layer == null) {
            return;
        }
        int tr = (tint >> 16) & 0xFF;
        int tg = (tint >> 8) & 0xFF;
        int tb = tint & 0xFF;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int src = layer.getPixelRGBA(x, y);
                int sa = (src >>> 24) & 0xFF;
                if (sa == 0) {
                    continue;
                }
                int sb = (src >> 16) & 0xFF;
                int sg = (src >> 8) & 0xFF;
                int sr = src & 0xFF;
                if (tint != NO_TINT && sr == sg && sg == sb) {
                    sr = sr * tr / 255;
                    sg = sg * tg / 255;
                    sb = sb * tb / 255;
                }
                if (sa == 255) {
                    target.setPixelRGBA(x, y, 0xFF000000 | (sb << 16) | (sg << 8) | sr);
                    continue;
                }
                int dst = target.getPixelRGBA(x, y);
                int da = (dst >>> 24) & 0xFF;
                int db = (dst >> 16) & 0xFF;
                int dg = (dst >> 8) & 0xFF;
                int dr = dst & 0xFF;
                int keep = da * (255 - sa) / 255;
                int oa = sa + keep;
                if (oa == 0) {
                    continue;
                }
                int or = (sr * sa + dr * keep) / oa;
                int og = (sg * sa + dg * keep) / oa;
                int ob = (sb * sa + db * keep) / oa;
                target.setPixelRGBA(x, y, (oa << 24) | (ob << 16) | (og << 8) | or);
            }
        }
    }

    /** Frees the cached layer images. */
    void clear() {
        layers.values().forEach(image -> image.ifPresent(NativeImage::close));
        layers.clear();
        reported.clear();
    }
}
