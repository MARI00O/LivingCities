package dev.livingcities.client.phone;

import com.mojang.blaze3d.platform.NativeImage;
import dev.livingcities.LivingCities;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Photos of the phone camera (Stage 11). They are saved only on this computer, as PNG files in
 * {@code <game folder>/livingcities/photos/<world>/}, and shown in the Gallery and as a wallpaper.
 */
public final class PhotoStore {
    /** A photo loaded as a texture. */
    public record Photo(ResourceLocation texture, int width, int height) {
    }

    private static final Map<String, Photo> TEXTURES = new HashMap<>();
    private static int counter;
    @Nullable
    private static List<String> cache;

    private PhotoStore() {
    }

    public static Path folder() {
        Minecraft minecraft = Minecraft.getInstance();
        String world = "world";
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server != null) {
            world = server.getWorldData().getLevelName();
        } else {
            ServerData data = minecraft.getCurrentServer();
            if (data != null) {
                world = data.ip;
            }
        }
        String clean = world.replaceAll("[^A-Za-z0-9_\\-.]", "_");
        if (clean.isBlank() || clean.startsWith(".")) {
            clean = "world" + clean;
        }
        return minecraft.gameDirectory.toPath().resolve("livingcities").resolve("photos").resolve(clean);
    }

    /** Photo file names, newest first (cached until a photo is saved or deleted). */
    public static List<String> list() {
        if (cache == null) {
            cache = listFiles();
        }
        return cache;
    }

    public static void invalidate() {
        cache = null;
    }

    private static List<String> listFiles() {
        Path folder = folder();
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(folder)) {
            return names;
        }
        try (Stream<Path> files = Files.list(folder)) {
            files.filter(path -> path.getFileName().toString().endsWith(".png"))
                    .sorted(Comparator.comparing((Path path) -> path.getFileName().toString()).reversed())
                    .forEach(path -> names.add(path.getFileName().toString()));
        } catch (IOException e) {
            LivingCities.LOGGER.warn("Cannot list phone photos in {}", folder, e);
        }
        return names;
    }

    /** Saves a photo (on a background thread) and drops the oldest beyond the model's gallery limit. */
    public static void save(NativeImage image, int limit, Runnable done) {
        Path folder = folder();
        String name = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss", Locale.ROOT).format(new Date()) + ".png";
        Util.ioPool().execute(() -> {
            try (image) {
                Files.createDirectories(folder);
                Path file = folder.resolve(name);
                int n = 1;
                while (Files.exists(file)) {
                    file = folder.resolve(name.replace(".png", "_" + n++ + ".png"));
                }
                image.writeToFile(file);
                List<String> all = listFiles();
                for (int i = Math.max(1, limit); i < all.size(); i++) {
                    Files.deleteIfExists(folder.resolve(all.get(i)));
                }
            } catch (IOException e) {
                LivingCities.LOGGER.warn("Cannot save phone photo", e);
            }
            Minecraft.getInstance().execute(() -> {
                invalidate();
                done.run();
            });
        });
    }

    public static void delete(String name) {
        if (!valid(name)) {
            return;
        }
        Photo photo = TEXTURES.remove(name);
        if (photo != null) {
            Minecraft.getInstance().getTextureManager().release(photo.texture());
        }
        invalidate();
        try {
            Files.deleteIfExists(folder().resolve(name));
        } catch (IOException e) {
            LivingCities.LOGGER.warn("Cannot delete phone photo {}", name, e);
        }
    }

    /** The photo as a texture (loaded on first use, {@code null} if the file is gone or broken). */
    @Nullable
    public static Photo texture(String name) {
        if (!valid(name)) {
            return null;
        }
        Photo cached = TEXTURES.get(name);
        if (cached != null) {
            return cached;
        }
        if (TEXTURES.containsKey(name)) {
            return null;
        }
        Path file = folder().resolve(name);
        Photo photo = null;
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                NativeImage image = NativeImage.read(in);
                int width = image.getWidth();
                int height = image.getHeight();
                ResourceLocation id = LivingCities.id("phone_photo/" + counter++);
                Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
                photo = new Photo(id, width, height);
            } catch (IOException | RuntimeException e) {
                LivingCities.LOGGER.warn("Cannot read phone photo {}", file, e);
            }
        }
        TEXTURES.put(name, photo);
        return photo;
    }

    public static boolean valid(String name) {
        return !name.isEmpty() && name.length() <= 96 && name.matches("[A-Za-z0-9_.\\-]+") && name.endsWith(".png");
    }

    /** Frees the photo textures (leaving the world, closing the gallery). */
    public static void release() {
        for (Photo photo : TEXTURES.values()) {
            if (photo != null) {
                Minecraft.getInstance().getTextureManager().release(photo.texture());
            }
        }
        TEXTURES.clear();
        cache = null;
    }

    /** Keeps the wallpaper photo, frees the others. */
    public static void releaseExcept(String keep) {
        TEXTURES.entrySet().removeIf(entry -> {
            if (entry.getKey().equals(keep)) {
                return false;
            }
            if (entry.getValue() != null) {
                Minecraft.getInstance().getTextureManager().release(entry.getValue().texture());
            }
            return true;
        });
    }
}
