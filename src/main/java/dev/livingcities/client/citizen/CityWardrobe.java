package dev.livingcities.client.citizen;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.CitizenAppearance;
import dev.livingcities.citizen.CitizenStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One atlas for the entire town. Identical clothing pieces share their baked cubes across residents. */
public final class CityWardrobe {
    static final ResourceLocation TEXTURE = LivingCities.id("textures/entity/citizen/wardrobe.png");
    private static final String[] JOINTS = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};
    private static final int CAPACITY = 384;
    private static CityWardrobe current;
    private final Sheet sheet;
    private final Map<TileKey, List<Tile>> tiles = new HashMap<>();
    private final Map<Look, Suit> outfits = new LinkedHashMap<>(64, .75F, true);

    private record Sheet(int width, int height, Map<String, float[]> joints, Map<String, List<Box>> parts) {}
    private record TileKey(CitizenStyle.Piece piece, boolean raisedHinge) {}
    private record Look(long packed, int profile) {}
    private record Tile(int joint, ModelPart.Cube cube, boolean trim) {}
    private record Box(String name, String joint, float[] from, float[] size, int[] map,
                       int[][] swatches, String[] faces, boolean lod) {
        Tile bake(Sheet sheet, int dye, boolean raisedHinge) {
            float[] pivot = sheet.joints.get(joint);
            int index = List.of(JOINTS).indexOf(joint);
            if (index < 0 || dye < 0 || dye >= swatches.length) throw new IllegalArgumentException(name);
            float dx = (size[0] - map[0]) * .5F;
            float dy = (size[1] - map[1]) * .5F;
            float dz = (size[2] - map[2]) * .5F;
            var visible = EnumSet.noneOf(Direction.class);
            for (String face : faces) {
                Direction direction = Direction.byName(face);
                if (direction == null) throw new IllegalArgumentException(name + " " + face);
                visible.add(direction);
            }
            int[] uv = swatches[dye];
            boolean hem = raisedHinge && index == 1 && (name.equals("Hem") || name.equals("Pleat"));
            float hinge = hem ? 12F : raisedHinge && index >= 4 ? 2.1F : 0F;
            var cube = new ModelPart.Cube(uv[0], uv[1], from[0] - pivot[0] + dx, from[1] - pivot[1] + dy - hinge,
                    from[2] - pivot[2] + dz, map[0], map[1], map[2], dx, dy, dz, false, sheet.width, sheet.height, visible);
            return new Tile(hem ? 6 : index, cube, lod);
        }
    }

    CityWardrobe(ResourceManager resources) {
        try (var reader = resources.openAsReader(LivingCities.id("citizen_models/wardrobe.json"))) {
            sheet = new Gson().fromJson(reader, Sheet.class);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load citizen wardrobe", e);
        }
        // Replaced when the dispatcher's renderers are recreated during a resource reload.
        current = this;
    }

    private List<Tile> bake(TileKey key) {
        var result = new ArrayList<Tile>();
        for (var b : sheet.parts.get(key.piece.key())) {
            result.add(b.bake(sheet, key.piece.dye(), key.raisedHinge));
        }
        return result;
    }

    Suit get(long packed, int profile) {
        var key = new Look(packed, profile);
        var hit = outfits.get(key);
        if (hit != null) return hit;
        var style = CitizenStyle.select(CitizenAppearance.unpack(packed), profile);
        var near = new ArrayList<List<ModelPart.Cube>>(7);
        var far = new ArrayList<List<ModelPart.Cube>>(7);
        for (int i = 0; i <= JOINTS.length; i++) {
            near.add(new ArrayList<>());
            far.add(new ArrayList<>());
        }
        float extent = 4;
        float high = 0;
        float low = 8;
        for (var piece : style.pieces()) {
            boolean legs = piece.key().startsWith("lower") || piece.key().startsWith("shoe");
            var tileKey = new TileKey(piece, style.skirt() && legs);
            for (var tile : tiles.computeIfAbsent(tileKey, this::bake)) {
                near.get(tile.joint).add(tile.cube);
                if (!tile.trim) far.get(tile.joint).add(tile.cube);
            }
            for (var box : sheet.parts.get(piece.key())) {
                if (!"head".equals(box.joint)) continue;
                extent = Math.max(extent, Math.max(-box.from[0], box.from[0] + box.size[0]));
                high = Math.min(high, box.from[1]);
                low = Math.max(low, box.from[1] + box.size[1]);
            }
        }
        var suit = new Suit(bones(near), bones(far), style.skirt(),
                new ModelPart(near.get(0), Map.of()), Math.max(extent * 2, low - high), 8 - (high + low) / 2);
        if (outfits.size() >= CAPACITY) outfits.remove(outfits.keySet().iterator().next());
        outfits.put(key, suit);
        return suit;
    }

    private static ModelPart[] bones(List<List<ModelPart.Cube>> cubes) {
        return cubes.stream().map(group -> new ModelPart(group, Map.of())).toArray(ModelPart[]::new);
    }

    record Suit(ModelPart[] near, ModelPart[] far, boolean skirt, ModelPart portrait, float extent, float rise) {
        void render(PlayerModel<?> player, boolean distant, PoseStack stack, VertexConsumer buffer,
                    int light, int overlay, int color) {
            ModelPart[] mesh = distant ? far : near;
            mesh[0].copyFrom(player.head);
            mesh[1].copyFrom(player.body);
            mesh[2].copyFrom(player.rightArm);
            mesh[3].copyFrom(player.leftArm);
            mesh[4].copyFrom(player.rightLeg);
            mesh[5].copyFrom(player.leftLeg);
            if (skirt) {
                // The pleats turn onto the lap in a chair, and stay together during a stride.
                ModelPart hem = mesh[6];
                hem.y = player.rightLeg.y;
                hem.z = player.rightLeg.z;
                hem.xRot = player.riding ? (mesh[4].xRot + mesh[5].xRot) * .5F : 0;
                hem.zScale = player.riding ? 1.16F : 1 + Math.max(0,
                        Math.max(Math.abs(mesh[4].xRot), Math.abs(mesh[5].xRot)) - .55F) * .28F;
                float down = player.riding ? 2.1F * (float) Math.cos(hem.xRot) : 2.1F;
                float forward = player.riding ? 2.1F * (float) Math.sin(hem.xRot) : 0;
                for (int i = 4; i <= 5; i++) {
                    mesh[i].y += down;
                    mesh[i].z += forward;
                }
            }
            for (var part : mesh) part.render(stack, buffer, light, overlay, color);
        }
    }

    /** Orthographic portrait of the same head, including hair, glasses and facial hair. */
    public static void portrait(GuiGraphics graphics, long packed, int profile, int x, int y, int size) {
        if (current == null) return;
        var suit = current.get(packed, Math.clamp(profile, 0, 5));
        float unit = size / suit.extent;
        var stack = graphics.pose();
        graphics.flush();
        stack.pushPose();
        try {
            stack.translate(x + size * .5F, y + size * .5F + suit.rise * unit, 12);
            stack.scale(unit * 16, unit * 16, -16);
            Lighting.setupForEntityInInventory();
            var pass = RenderType.entityCutoutNoCull(TEXTURE);
            var vertices = graphics.bufferSource().getBuffer(pass);
            suit.portrait.render(stack, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            graphics.bufferSource().endBatch(pass);
        } finally {
            Lighting.setupFor3DItems();
            stack.popPose();
        }
    }
}
