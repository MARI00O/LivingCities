package dev.livingcities.client.furniture;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurnitureCatalog;
import dev.livingcities.furniture.FurnitureType;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.FurnitureActionPayload;
import dev.livingcities.network.c2s.FurnitureActionPayload.Action;
import dev.livingcities.network.s2c.FurnitureEditStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Client side of the home edit mode: the state received from the server, the selected piece or material, the ghost
 * preview where it would be placed and the mouse handling (left click picks up, right click places, middle click
 * selects the piece looked at). Client main thread only.
 */
public final class ClientHomeEdit {
    private static final int ACTION_COOLDOWN = 5;

    private static FurnitureEditStatePayload state = FurnitureEditStatePayload.inactive();
    private static final Map<String, Integer> stored = new LinkedHashMap<>();
    @Nullable
    private static FurnitureCatalog.Entry selected;
    @Nullable
    private static Block material;
    /** Quarter turns added to the default facing (towards the player). */
    private static int rotation;
    private static int cooldown;

    private ClientHomeEdit() {
    }

    // ------------------------------------------------------------------------------------------------ state

    public static void update(FurnitureEditStatePayload payload) {
        boolean wasActive = state.active();
        state = payload;
        stored.clear();
        payload.stored().forEach(entry -> stored.put(entry.id(), entry.count()));
        if (!payload.active()) {
            selected = null;
            material = null;
        }
        if (wasActive != payload.active()) {
            rotation = 0;
        }
        if (Minecraft.getInstance().screen instanceof HomeEditScreen screen) {
            if (payload.active()) {
                screen.refresh();
            } else {
                screen.onClose();
            }
        }
    }

    public static void clear() {
        state = FurnitureEditStatePayload.inactive();
        stored.clear();
        selected = null;
        material = null;
    }

    public static boolean active() {
        return state.active();
    }

    public static FurnitureEditStatePayload state() {
        return state;
    }

    public static Map<String, Integer> stored() {
        return Collections.unmodifiableMap(stored);
    }

    public static int storedCount(String id) {
        return stored.getOrDefault(id, 0);
    }

    @Nullable
    public static FurnitureCatalog.Entry selected() {
        return selected;
    }

    @Nullable
    public static Block material() {
        return material;
    }

    public static void select(@Nullable FurnitureCatalog.Entry entry) {
        selected = entry;
        material = null;
    }

    public static void selectMaterial(@Nullable Block block) {
        material = block;
        selected = null;
    }

    private static boolean creative() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.isCreative();
    }

    /** Whether the player can place the entry (has it in storage, or plays in creative mode). */
    public static boolean available(FurnitureCatalog.Entry entry) {
        return creative() || storedCount(entry.id()) > 0;
    }

    // ------------------------------------------------------------------------------------------------ input

    /** Rotate key: turns the selected piece, or the piece looked at. */
    public static void rotateKey() {
        if (selected != null) {
            rotation = (rotation + 1) & 3;
            return;
        }
        BlockHitResult hit = hover();
        if (hit != null && isFurniture(hit.getBlockPos())) {
            LCNetwork.sendToServer(FurnitureActionPayload.at(Action.ROTATE, hit.getBlockPos(), 0, ""));
        }
    }

    /** Variant key: next variant of the selection (one in storage), or re-covers the piece looked at. */
    public static void variantKey(boolean backwards) {
        int step = backwards ? -1 : 1;
        if (selected != null) {
            List<FurnitureCatalog.Entry> variants = FurnitureCatalog.entries(selected.type());
            int index = variants.indexOf(selected);
            for (int i = 1; i <= variants.size(); i++) {
                FurnitureCatalog.Entry next = variants.get(Math.floorMod(index + step * i, variants.size()));
                if (available(next)) {
                    selected = next;
                    return;
                }
            }
            return;
        }
        BlockHitResult hit = hover();
        if (hit != null && isFurniture(hit.getBlockPos())) {
            LCNetwork.sendToServer(FurnitureActionPayload.at(Action.VARIANT, hit.getBlockPos(), step, ""));
        }
    }

    public static void tick() {
        if (cooldown > 0) {
            cooldown--;
        }
    }

    /** Attack, use and pick-block clicks while editing. */
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active() || Minecraft.getInstance().screen != null) {
            return;
        }
        BlockHitResult hit = hover();
        if (event.isAttack()) {
            // Edit mode never breaks blocks; a click on furniture puts it into the home's storage.
            event.setCanceled(true);
            event.setSwingHand(false);
            if (hit != null && isFurniture(hit.getBlockPos()) && cooldown == 0) {
                cooldown = ACTION_COOLDOWN;
                LCNetwork.sendToServer(FurnitureActionPayload.at(Action.PICK_UP, hit.getBlockPos(), 0, ""));
                event.setSwingHand(true);
            }
        } else if (event.isUseItem()) {
            if (selected != null) {
                event.setCanceled(true);
                event.setSwingHand(false);
                Target target = target();
                if (target != null && cooldown == 0) {
                    cooldown = ACTION_COOLDOWN;
                    LCNetwork.sendToServer(FurnitureActionPayload.at(Action.PLACE, target.pos(),
                            dev.livingcities.furniture.FurnitureService.front(target.state()).get2DDataValue(), selected.id()));
                    event.setSwingHand(true);
                }
            } else if (material != null) {
                event.setCanceled(true);
                event.setSwingHand(false);
                if (hit != null && cooldown == 0) {
                    cooldown = ACTION_COOLDOWN * 2;
                    LCNetwork.sendToServer(FurnitureActionPayload.at(Action.MATERIAL, hit.getBlockPos(), hit.getDirection().get3DDataValue(),
                            dev.livingcities.furniture.FurnitureMaterials.id(material)));
                    event.setSwingHand(true);
                }
            }
        } else if (event.isPickBlock()) {
            event.setCanceled(true);
            if (hit != null) {
                Optional<FurnitureCatalog.Entry> entry = FurnitureCatalog.byState(Minecraft.getInstance().level.getBlockState(hit.getBlockPos()));
                if (entry.isPresent() && entry.get().type().form() == FurnitureType.Form.MATERIAL) {
                    selectMaterial(entry.get().getBlock());
                } else if (entry.isPresent()) {
                    select(entry.get());
                }
            }
        }
    }

    private static boolean isFurniture(BlockPos pos) {
        Level level = Minecraft.getInstance().level;
        return level != null && FurnitureCatalog.byState(level.getBlockState(pos))
                .filter(entry -> entry.type().form() != FurnitureType.Form.MATERIAL).isPresent();
    }

    /** The block looked at within the edit reach. */
    @Nullable
    public static BlockHitResult hover() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return null;
        }
        HitResult hit = minecraft.player.pick(8.0D, 1.0F, false);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block : null;
    }

    // ------------------------------------------------------------------------------------------------ preview

    /** Where and how the selected piece would be placed. */
    public record Target(BlockPos pos, BlockState state, boolean valid) {
    }

    @Nullable
    public static Target target() {
        Minecraft minecraft = Minecraft.getInstance();
        BlockHitResult hit = hover();
        if (selected == null || hit == null || minecraft.player == null || minecraft.level == null) {
            return null;
        }
        Level level = minecraft.level;
        BlockPos clicked = hit.getBlockPos();
        Direction face = hit.getDirection();
        BlockPos pos = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(face);
        Direction facing = minecraft.player.getDirection().getOpposite();
        for (int i = 0; i < rotation; i++) {
            facing = facing.getClockWise();
        }
        if (selected.type().mount() == FurnitureType.Mount.WALL && face.getAxis().isHorizontal() && rotation == 0) {
            facing = face;
        }
        BlockState state = dev.livingcities.furniture.ClothesRack.joined(level, pos,
                FurnitureBlock.placementState(selected.getBlock(), facing));
        if (state.hasProperty(FurnitureBlock.SHAPE)) {
            state = state.setValue(FurnitureBlock.SHAPE, FurnitureBlock.connect(level, pos, facing));
        }
        BlockPos partner = FurnitureBlock.partner(state, pos);
        boolean valid = FurnitureBlock.fits(level, pos, state) && inside(pos) && (partner == null || inside(partner))
                && level.isUnobstructed(state, pos, CollisionContext.empty()) && available(selected);
        return new Target(pos, state, valid);
    }

    private static boolean inside(BlockPos pos) {
        BlockPos min = state.areaMin();
        BlockPos max = state.areaMax();
        return pos.getX() >= min.getX() && pos.getY() >= min.getY() && pos.getZ() >= min.getZ()
                && pos.getX() <= max.getX() && pos.getY() <= max.getY() && pos.getZ() <= max.getZ();
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !active()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        if (material != null) {
            BlockHitResult hit = hover();
            if (hit != null) {
                renderBox(pose, buffers, new AABB(hit.getBlockPos()).inflate(0.004D), camera, 1.0F, 0.85F, 0.2F);
            }
            return;
        }
        Target target = target();
        if (target == null) {
            return;
        }
        float r = target.valid() ? 1.0F : 1.0F;
        float g = target.valid() ? 1.0F : 0.45F;
        float b = target.valid() ? 1.0F : 0.45F;
        RenderType type = Sheets.translucentCullBlockSheet();
        VertexConsumer ghost = new AlphaVertexConsumer(buffers.getBuffer(type), 0.55F);
        renderGhost(minecraft, pose, ghost, target.pos(), target.state(), camera, r, g, b, type);
        BlockPos partner = FurnitureBlock.partner(target.state(), target.pos());
        BlockState partnerState = FurnitureBlock.partnerState(target.state());
        AABB box = new AABB(target.pos());
        if (partner != null && partnerState != null) {
            renderGhost(minecraft, pose, ghost, partner, partnerState, camera, r, g, b, type);
            box = box.minmax(new AABB(partner));
        }
        buffers.endBatch(type);
        if (target.valid()) {
            renderBox(pose, buffers, box.inflate(0.004D), camera, 0.3F, 1.0F, 0.4F);
        } else {
            renderBox(pose, buffers, box.inflate(0.004D), camera, 1.0F, 0.3F, 0.3F);
        }
    }

    private static void renderGhost(Minecraft minecraft, PoseStack pose, VertexConsumer consumer, BlockPos pos, BlockState state,
                                    Vec3 camera, float r, float g, float b, RenderType type) {
        BakedModel model = minecraft.getBlockRenderer().getBlockModel(state);
        pose.pushPose();
        pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), consumer, state, model, r, g, b,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, type);
        pose.popPose();
    }

    private static void renderBox(PoseStack pose, MultiBufferSource.BufferSource buffers, AABB box, Vec3 camera,
                                  float r, float g, float b) {
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(pose, lines, box.move(-camera.x, -camera.y, -camera.z), r, g, b, 1.0F);
        buffers.endBatch(RenderType.lines());
    }

    /** One-line description of the current selection for the HUD. */
    public static Component selectionLine() {
        if (selected != null) {
            return creative()
                    ? Component.translatable(dev.livingcities.lang.LCLang.FURNITURE_HUD_SELECTED_CREATIVE, selected.getBlock().getName())
                    : Component.translatable(dev.livingcities.lang.LCLang.FURNITURE_HUD_SELECTED, selected.getBlock().getName(),
                    storedCount(selected.id()));
        }
        if (material != null) {
            return Component.translatable(dev.livingcities.lang.LCLang.FURNITURE_HUD_MATERIAL, material.getName(),
                    dev.livingcities.economy.Money.format(state.materialCost(), dev.livingcities.economy.Money.localStyle()));
        }
        return Component.translatable(dev.livingcities.lang.LCLang.FURNITURE_HUD_NOTHING);
    }
}
