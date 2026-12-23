package dev.livingcities.client.citizen;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.CitizenAppearance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Composed citizen skins, keyed by the packed appearance (citizens with the same look share one texture).
 * Least recently used textures are released when more than {@link #MAX_TEXTURES} are in use. Render thread only.
 */
public final class CitizenSkinCache {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_TEXTURES = 256;

    private static final CitizenSkinComposer COMPOSER = new CitizenSkinComposer();
    private static final LinkedHashMap<Long, ResourceLocation> TEXTURES = new LinkedHashMap<>(64, 0.75F, true);

    private CitizenSkinCache() {
    }

    public static ResourceLocation get(long packedAppearance) {
        ResourceLocation cached = TEXTURES.get(packedAppearance);
        if (cached != null) {
            return cached;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ResourceLocation location = LivingCities.id("dynamic/citizen/" + Long.toHexString(packedAppearance).toLowerCase(Locale.ROOT));
        try {
            NativeImage image = COMPOSER.compose(minecraft.getResourceManager(), CitizenAppearance.unpack(packedAppearance));
            minecraft.getTextureManager().register(location, new DynamicTexture(image));
        } catch (RuntimeException e) {
            LOGGER.error("Could not compose citizen skin {}", Long.toHexString(packedAppearance), e);
            location = DefaultPlayerSkin.getDefaultTexture();
        }
        TEXTURES.put(packedAppearance, location);
        evict(minecraft);
        return location;
    }

    private static void evict(Minecraft minecraft) {
        Iterator<Map.Entry<Long, ResourceLocation>> iterator = TEXTURES.entrySet().iterator();
        while (TEXTURES.size() > MAX_TEXTURES && iterator.hasNext()) {
            ResourceLocation oldest = iterator.next().getValue();
            iterator.remove();
            release(minecraft, oldest);
        }
    }

    private static void release(Minecraft minecraft, ResourceLocation location) {
        if (location.getNamespace().equals(LivingCities.MOD_ID)) {
            minecraft.getTextureManager().release(location);
        }
    }

    /** Releases all composed skins and cached layers (resource reload, leaving a world). */
    public static void clear() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isSameThread()) {
            minecraft.execute(CitizenSkinCache::clear);
            return;
        }
        TEXTURES.values().forEach(location -> release(minecraft, location));
        TEXTURES.clear();
        COMPOSER.clear();
    }
}
