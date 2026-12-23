package dev.livingcities.client.citizen;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.livingcities.LivingCities;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/** Baked once per renderer, including on resource reload. The six bones follow the normal player pose. */
final class OutfitModel {
    private record Box(String joint, float[] from, float[] size, int[] map, int[] uv, List<String> faces) {
        ModelPart.Cube bake(float[] pivot, int sheet) {
            // Map dimensions are texels. Independent expansion on each axis gives the actual model-space bounds.
            float dx = (size[0] - map[0]) * .5F;
            float dy = (size[1] - map[1]) * .5F;
            float dz = (size[2] - map[2]) * .5F;
            var visible = EnumSet.noneOf(Direction.class);
            for (String face : faces) {
                Direction direction = Direction.byName(face);
                if (direction == null) throw new IllegalArgumentException("Invalid outfit face " + face);
                visible.add(direction);
            }
            return new ModelPart.Cube(uv[0], uv[1], from[0] - pivot[0] + dx, from[1] - pivot[1] + dy,
                    from[2] - pivot[2] + dz, map[0], map[1], map[2], dx, dy, dz, false, sheet, sheet, visible);
        }
    }

    private record Pattern(int side, Map<String, float[]> joints, List<Box> boxes) {}
    private record Bone(ModelPart pose, ModelPart mesh, float lift) {}
    private final List<Bone> bones = new ArrayList<>(6);
    final ResourceLocation texture;

    OutfitModel(ResourceManager resources, boolean slim, PlayerModel<?> player) {
        String name = slim ? "mira" : "lev";
        texture = LivingCities.id("textures/entity/citizen/study/" + name + ".png");
        var path = LivingCities.id("citizen_models/" + name + ".json");
        try (var reader = resources.openAsReader(path)) {
            Pattern pattern = new Gson().fromJson(reader, Pattern.class);
            Map<String, ModelPart> poses = Map.of("head", player.head, "body", player.body,
                    "left_arm", player.leftArm, "right_arm", player.rightArm,
                    "left_leg", player.leftLeg, "right_leg", player.rightLeg);
            for (var entry : poses.entrySet()) {
                var cubes = new ArrayList<ModelPart.Cube>();
                for (Box box : pattern.boxes) {
                    if (entry.getKey().equals(box.joint)) {
                        cubes.add(box.bake(pattern.joints.get(box.joint), pattern.side));
                    }
                }
                // Keep the rest pose fixed when the skirt shifts the leg pivot towards the hem.
                float offset = entry.getKey().endsWith("_leg") ? pattern.joints.get(entry.getKey())[1] - 20 : 0;
                bones.add(new Bone(entry.getValue(), new ModelPart(cubes, Map.of()), offset));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load " + path, e);
        }
    }

    void render(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        for (Bone bone : bones) {
            bone.mesh.copyFrom(bone.pose);
            bone.mesh.y += bone.lift;
            bone.mesh.render(pose, buffer, light, overlay, color);
        }
    }
}
