package dev.livingcities.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.livingcities.LivingCities;
import dev.livingcities.furniture.ClothesRack;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.Garment;
import dev.livingcities.furniture.RailInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.EnumMap;

public final class GarmentRailRenderer implements BlockEntityRenderer<RailInventory> {
    private static final EnumMap<Garment, ModelResourceLocation> MODELS = new EnumMap<>(Garment.class);
    private static final ModelResourceLocation TOP = model("armor_top");
    private static final ModelResourceLocation LEGS = model("armor_legs");
    private final BlockRenderDispatcher blocks;

    public GarmentRailRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    private static ModelResourceLocation model(String id) {
        return ModelResourceLocation.standalone(LivingCities.id("block/furniture/hung_" + id));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(TOP);
        event.register(LEGS);
        for (Garment style : Garment.STYLES) {
            var key = model(style.id());
            MODELS.put(style, key);
            event.register(key);
        }
    }

    @Override
    public AABB getRenderBoundingBox(RailInventory rack) {
        return new AABB(rack.getBlockPos()).expandTowards(0, 1, 0);
    }

    @Override
    public int getViewDistance() { return 36; }

    @Override
    public void render(RailInventory rack, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (rack.get(0).isEmpty() && rack.get(1).isEmpty()) return;
        var state = rack.getBlockState();
        if (!state.hasProperty(ClothesRack.SECTION)) return;
        var manager = Minecraft.getInstance().getModelManager();
        var layer = Sheets.cutoutBlockSheet();
        var buffer = buffers.getBuffer(layer);
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(FurnitureBlock.FACING).toYRot()));
        if (state.getValue(ClothesRack.SECTION) == ClothesRack.Section.COMPACT) pose.scale(1, 16F / 29F, 1);
        for (int i = 0; i < 2; i++) {
            ItemStack stack = rack.get(i);
            if (!(stack.getItem() instanceof ArmorItem armor)) continue;
            var key = armor instanceof Garment.Clothing clothing ? MODELS.get(clothing.style)
                    : armor.getType() == ArmorItem.Type.LEGGINGS ? LEGS : TOP;
            int color = armor instanceof Garment.Clothing ? 0xffffff : tint(armor, stack);
            int side = i == 0 ? 1 : -1;
            pose.pushPose();
            pose.translate(-.5 + side * 3.03 / 16, 0, -.5 - side * 1.62 / 16);
            blocks.getModelRenderer().renderModel(pose.last(), buffer, null, manager.getModel(key),
                    ((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F,
                    light, overlay, ModelData.EMPTY, null);
            pose.popPose();
        }
        pose.popPose();
    }

    private static int tint(ArmorItem armor, ItemStack stack) {
        var material = armor.getMaterial();
        if (material.is(ArmorMaterials.LEATHER)) return DyedItemColor.getOrDefault(stack, 0xa16946);
        if (material.is(ArmorMaterials.GOLD)) return 0xf1c04d;
        if (material.is(ArmorMaterials.DIAMOND)) return 0x54dfd1;
        if (material.is(ArmorMaterials.NETHERITE)) return 0x564f5a;
        if (material.is(ArmorMaterials.CHAIN)) return 0x82929a;
        return 0xc3cdd0;
    }
}
