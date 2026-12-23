package dev.livingcities.city.debug;

import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.MapColor;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Development tool (command {@code /lc city preview}): renders an isometric picture of a generated city, or of one
 * plot, from the blocks in the world into a PNG in the server directory. Colours come from the blocks' map colours,
 * glass is drawn translucent. Used to review the city architecture without a game client.
 */
public final class CityPreview {
    private CityPreview() {
    }

    /**
     * @param angle  view direction 0..3 (from the south-east, south-west, north-west, north-east)
     * @param plotId plot to render alone, or -1 for the whole city
     */
    public static Path render(ServerLevel level, CityRecord city, int angle, int plotId) throws IOException {
        BoundingBox area;
        int scale;
        if (plotId >= 0 && plotId < city.plots().size()) {
            PlotRecord plot = city.plot(plotId);
            BoundingBox b = plot.bounds();
            area = new BoundingBox(b.minX() - 4, city.baseY() - 3, b.minZ() - 4, b.maxX() + 4,
                    Math.min(level.getMaxBuildHeight() - 1, Math.max(b.maxY(), city.baseY() + plot.floors() * 4 + 24)), b.maxZ() + 4);
            scale = 6;
        } else {
            BoundingBox b = city.bounds();
            area = new BoundingBox(b.minX() - 36, city.baseY() - 10, b.minZ() - 36, b.maxX() + 36,
                    Math.min(level.getMaxBuildHeight() - 1, b.maxY() + 4), b.maxZ() + 36);
            scale = 2;
        }
        int sx = area.getXSpan();
        int sy = area.getYSpan();
        int sz = area.getZSpan();
        // palette-compressed copy of the area
        Map<BlockState, Integer> ids = new HashMap<>();
        List<BlockState> states = new ArrayList<>();
        states.add(Blocks.AIR.defaultBlockState());
        ids.put(states.get(0), 0);
        short[] grid = new short[sx * sy * sz];
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++) {
            for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
                ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, true);
                for (int x = Math.max(area.minX(), cx << 4); x <= Math.min(area.maxX(), (cx << 4) + 15); x++) {
                    for (int z = Math.max(area.minZ(), cz << 4); z <= Math.min(area.maxZ(), (cz << 4) + 15); z++) {
                        for (int y = area.minY(); y <= area.maxY(); y++) {
                            BlockState state = chunk.getBlockState(cursor.set(x, y, z));
                            if (state.isAir()) {
                                continue;
                            }
                            Integer id = ids.get(state);
                            if (id == null) {
                                id = states.size();
                                states.add(state);
                                ids.put(state, id);
                            }
                            grid[index(x - area.minX(), y - area.minY(), z - area.minZ(), sy, sz)] = (short) (int) id;
                        }
                    }
                }
            }
        }
        int[] rgb = new int[states.size()];
        int[] alpha = new int[states.size()];
        for (int i = 1; i < states.size(); i++) {
            BlockState state = states.get(i);
            int color;
            int a = 255;
            if (state.is(BlockTags.IMPERMEABLE) || state.is(Blocks.GLASS_PANE) || state.getBlock() instanceof net.minecraft.world.level.block.StainedGlassPaneBlock) {
                MapColor map = state.getMapColor(level, BlockPos.ZERO);
                color = map == MapColor.NONE ? 0xA8D8E8 : blend(map.col, 0xBFE6F2, 0.35);
                a = 150;
            } else {
                MapColor map = state.getMapColor(level, BlockPos.ZERO);
                if (map == MapColor.NONE) {
                    color = 0;
                    a = 0;
                } else {
                    color = map.col;
                }
            }
            rgb[i] = color;
            alpha[i] = a;
        }
        // rotated extents
        int wx = angle % 2 == 0 ? sx : sz;
        int wz = angle % 2 == 0 ? sz : sx;
        int tile = 2 * scale;
        int width = (wx + wz) * tile + 4;
        int height = (wx + wz) * scale + sy * tile + 4;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setColor(new Color(0xEAF2F8));
        g.fillRect(0, 0, width, height);
        int ox = wz * tile + 2;
        int oy = sy * tile + 2;
        // painter's order: far to near (ascending rx + rz), bottom to top
        for (int d = 0; d <= wx + wz - 2; d++) {
            for (int rx = Math.max(0, d - wz + 1); rx <= Math.min(wx - 1, d); rx++) {
                int rz = d - rx;
                for (int ry = 0; ry < sy; ry++) {
                    int id = cell(grid, rx, ry, rz, angle, sx, sy, sz);
                    if (id == 0 || alpha[id] == 0) {
                        continue;
                    }
                    boolean topOpen = ry + 1 >= sy || open(grid, alpha, rx, ry + 1, rz, angle, sx, sy, sz);
                    boolean xOpen = rx + 1 >= wx || open(grid, alpha, rx + 1, ry, rz, angle, sx, sy, sz);
                    boolean zOpen = rz + 1 >= wz || open(grid, alpha, rx, ry, rz + 1, angle, sx, sy, sz);
                    if (!topOpen && !xOpen && !zOpen) {
                        continue;
                    }
                    int px = ox + (rx - rz) * tile;
                    int py = oy + (rx + rz) * scale - ry * tile;
                    int c = rgb[id];
                    int a = alpha[id];
                    if (topOpen) {
                        fill(g, c, 1.0, a, new int[]{px, px + tile, px, px - tile}, new int[]{py - scale, py, py + scale, py});
                    }
                    if (xOpen) {
                        fill(g, c, 0.78, a, new int[]{px, px + tile, px + tile, px}, new int[]{py + scale, py, py + tile, py + scale + tile});
                    }
                    if (zOpen) {
                        fill(g, c, 0.6, a, new int[]{px - tile, px, px, px - tile}, new int[]{py, py + scale, py + scale + tile, py + tile});
                    }
                }
            }
        }
        g.dispose();
        Path dir = level.getServer().getServerDirectory().resolve("livingcities-debug");
        Files.createDirectories(dir);
        Path file = dir.resolve("preview-city-" + city.number() + (plotId >= 0 ? "-plot-" + plotId : "") + "-a" + angle + ".png");
        ImageIO.write(image, "png", file.toFile());
        return file;
    }

    private static int index(int x, int y, int z, int sy, int sz) {
        return (x * sz + z) * sy + y;
    }

    /** Block id at rotated coordinates. */
    private static int cell(short[] grid, int rx, int ry, int rz, int angle, int sx, int sy, int sz) {
        int x;
        int z;
        switch (angle & 3) {
            case 1 -> {
                x = rz;
                z = sz - 1 - rx;
            }
            case 2 -> {
                x = sx - 1 - rx;
                z = sz - 1 - rz;
            }
            case 3 -> {
                x = sx - 1 - rz;
                z = rx;
            }
            default -> {
                x = rx;
                z = rz;
            }
        }
        if (x < 0 || z < 0 || x >= sx || z >= sz || ry < 0 || ry >= sy) {
            return 0;
        }
        return grid[index(x, ry, z, sy, sz)];
    }

    private static boolean open(short[] grid, int[] alpha, int rx, int ry, int rz, int angle, int sx, int sy, int sz) {
        int id = cell(grid, rx, ry, rz, angle, sx, sy, sz);
        return id == 0 || alpha[id] < 255;
    }

    private static void fill(Graphics2D g, int color, double shade, int alpha, int[] xs, int[] ys) {
        int r = (int) (((color >> 16) & 255) * shade);
        int gg = (int) (((color >> 8) & 255) * shade);
        int b = (int) ((color & 255) * shade);
        g.setColor(new Color(r, gg, b, alpha));
        g.fillPolygon(new Polygon(xs, ys, 4));
    }

    private static int blend(int a, int b, double t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
