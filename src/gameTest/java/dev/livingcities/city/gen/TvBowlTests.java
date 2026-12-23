package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.furniture.FurnitureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TvBowlTests {
    @GameTest(template = "tv_bowl")
    public static void centeredPedestalAndPower(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var level = test.getLevel();
        var center = Block.box(7.5, 0, 7.5, 8.5, 2.5, 8.5);
        for (int x : new int[]{0, 2}) {
            var pos = new BlockPos(x, 2, 0);
            var world = test.absolutePos(pos);
            var id = LivingCities.id(x == 0 ? "tv_steel" : "tv_black");
            for (int i = 0; i < 3; i++) {
                var state = test.getBlockState(pos);
                boolean on = (x == 2) != (i == 1);
                test.assertTrue(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id), "Missing " + id);
                test.assertTrue(state.getValue(FurnitureBlock.LIT) == on, "Power " + id);
                test.assertTrue(state.getLightEmission(level, world) == (on ? 6 : 0), "Light " + id);
                for (var dir : Direction.Plane.HORIZONTAL) {
                    var shape = state.setValue(FurnitureBlock.FACING, dir).getShape(level, world);
                    test.assertFalse(Shapes.joinIsNotEmpty(center, shape, BooleanOp.ONLY_FIRST), "Missing central post");
                    for (int sign : new int[]{-1, 1}) {
                        int dx = 5 * sign * dir.getStepZ();
                        int dz = 5 * sign * dir.getStepX();
                        var formerFoot = Block.box(7.5 + dx, 0, 7.5 + dz, 8.5 + dx, 2, 8.5 + dz);
                        test.assertFalse(Shapes.joinIsNotEmpty(formerFoot, shape, BooleanOp.AND), "Old foot " + dir);
                    }
                }
                if (i < 2) {
                    test.useBlock(pos, player);
                }
            }
        }
        test.succeed();
    }

    @GameTest(template = "tv_bowl")
    public static void fruitBowlHeight(GameTestHelper test) {
        var pos = new BlockPos(1, 2, 0);
        var state = test.getBlockState(pos);
        var world = test.absolutePos(pos);
        var level = test.getLevel();
        test.assertTrue(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(LivingCities.id("fruit_bowl")),
                "Missing fruit bowl");
        test.assertTrue(level.getBlockState(world.below()).getShape(level, world.below()).max(Direction.Axis.Y) == 1,
                "Bowl floats above the countertop");
        for (var dir : Direction.Plane.HORIZONTAL) {
            var shape = state.setValue(FurnitureBlock.FACING, dir).getShape(level, world);
            test.assertTrue(shape.min(Direction.Axis.Y) == 0 && shape.max(Direction.Axis.Y) == 6.125 / 16,
                    "Bowl height " + dir);
        }
        test.succeed();
    }
}
