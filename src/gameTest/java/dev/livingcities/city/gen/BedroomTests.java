package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.furniture.FurnitureBedBlock;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurniturePartBlockEntity;
import dev.livingcities.furniture.FurnitureStorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BedroomTests {
    @GameTest(template = "bedroom")
    public static void bedroomDisplay(GameTestHelper test) {
        for (int x : new int[]{3, 4}) {
            checkBed(test, new BlockPos(x, 2, 2), "blue");
        }
        checkWardrobe(test, new BlockPos(1, 2, 1), "spruce", Direction.EAST);
        checkWardrobe(test, new BlockPos(1, 2, 2), "spruce", Direction.EAST);
        checkNightstand(test, new BlockPos(2, 2, 3), "spruce");
        checkNightstand(test, new BlockPos(5, 2, 3), "spruce");
        checkLight(test, new BlockPos(5, 3, 3), "table_lamp_beige", true, 14);
        checkLight(test, new BlockPos(6, 2, 1), "floor_lamp_green", true, 15);
        test.succeed();
    }

    @GameTest(template = "bedding")
    public static void bedroomFinishes(GameTestHelper test) {
        String[] quilts = {"beige", "gray", "charcoal", "red", "blue", "green", "yellow", "pink"};
        for (int i = 0; i < quilts.length; i++) {
            checkBed(test, new BlockPos(9 - i, 2, 1), quilts[i]);
        }
        String[] woods = {"oak", "spruce", "birch", "dark_oak", "cherry", "white"};
        for (int i = 0; i < woods.length; i++) {
            checkWardrobe(test, new BlockPos(11 - 2 * i, 2, 5), woods[i], Direction.NORTH);
            checkNightstand(test, new BlockPos(10 - 2 * i, 2, 5), woods[i]);
        }
        String[] shades = {"beige", "charcoal", "red", "green"};
        int[] columns = {11, 10, 1, 0};
        for (int i = 0; i < shades.length; i++) {
            checkLight(test, new BlockPos(8 - 2 * i, 3, 5), "table_lamp_" + shades[i], true, 14);
            checkLight(test, new BlockPos(columns[i], 2, 2), "floor_lamp_" + shades[i], false, 15);
        }
        test.succeed();
    }

    @GameTest(template = "bedroom")
    public static void bedsRotateAndSeparate(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos first = test.absolutePos(new BlockPos(3, 2, 2));
        var bed = level.getBlockState(first).getBlock();
        FurnitureBlock.removeFull(level, first.south());
        test.assertTrue(level.isEmptyBlock(first) && level.isEmptyBlock(first.south()), "Incomplete removal");
        checkBed(test, new BlockPos(4, 2, 2), "blue");
        FurnitureBlock.removeFull(level, first.east());
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var foot = FurnitureBlock.placementState(bed, facing);
            FurnitureBlock.placeFull(level, first, foot);
            var head = first.relative(facing.getOpposite());
            var state = level.getBlockState(head);
            test.assertTrue(state.is(bed) && state.getValue(BedBlock.PART) == BedPart.HEAD
                    && state.getValue(BedBlock.FACING) == facing.getOpposite(), "Head direction " + facing);
            FurnitureBlock.removeFull(level, first);
            test.assertTrue(level.isEmptyBlock(head), "Stranded bed half " + facing);
        }
        test.succeed();
    }

    private static void expect(GameTestHelper test, BlockPos pos, String id) {
        test.assertTrue(BuiltInRegistries.BLOCK.getKey(test.getBlockState(pos).getBlock()).equals(LivingCities.id(id)),
                "Missing " + id + " at " + pos);
    }

    private static void checkBed(GameTestHelper test, BlockPos foot, String color) {
        for (BlockPos pos : new BlockPos[]{foot, foot.south()}) {
            expect(test, pos, "bed_" + color);
            var state = test.getBlockState(pos);
            test.assertTrue(state.getBlock() instanceof FurnitureBedBlock
                    && state.getValue(BedBlock.PART) == (pos.equals(foot) ? BedPart.FOOT : BedPart.HEAD)
                    && state.getValue(BedBlock.FACING) == Direction.SOUTH && !state.getValue(BedBlock.OCCUPIED),
                    "Bed state " + pos);
            test.assertTrue(test.getLevel().getBlockEntity(test.absolutePos(pos)) instanceof FurniturePartBlockEntity,
                    "Missing bed entity " + pos);
            test.assertTrue(FurnitureBlock.mainPos(state, pos).equals(foot.south()), "Bed pairing " + pos);
        }
    }

    private static void checkWardrobe(GameTestHelper test, BlockPos pos, String wood, Direction facing) {
        expect(test, pos, "wardrobe_" + wood);
        expect(test, pos.above(), "wardrobe_" + wood);
        var lower = test.getBlockState(pos);
        var upper = test.getBlockState(pos.above());
        test.assertTrue(lower.getValue(FurnitureBlock.FACING) == facing && upper.getValue(FurnitureBlock.FACING) == facing
                && lower.getValue(FurnitureBlock.HALF) == DoubleBlockHalf.LOWER
                && upper.getValue(FurnitureBlock.HALF) == DoubleBlockHalf.UPPER, "Wardrobe halves " + wood);
        test.assertTrue(FurnitureBlock.mainPos(upper, pos.above()).equals(pos), "Wrong storage target");
        test.assertTrue(test.getLevel().getBlockEntity(test.absolutePos(pos)) instanceof FurnitureStorageBlockEntity inv
                && inv.getContainerSize() == 27, "Wardrobe inventory " + wood);
        test.assertTrue(test.getLevel().getBlockEntity(test.absolutePos(pos.above())) instanceof FurniturePartBlockEntity,
                "Invalid upper part " + wood);
    }

    private static void checkNightstand(GameTestHelper test, BlockPos pos, String wood) {
        expect(test, pos, "nightstand_" + wood);
        BlockPos world = test.absolutePos(pos);
        test.assertTrue(test.getLevel().getBlockEntity(world) instanceof FurnitureStorageBlockEntity inv
                && inv.getContainerSize() == 9, "Nightstand inventory " + wood);
        test.assertTrue(test.getBlockState(pos).getShape(test.getLevel(), world).max(Direction.Axis.Y) == 1,
                "Gap under lamp");
    }

    private static void checkLight(GameTestHelper test, BlockPos pos, String id, boolean initial, int brightness) {
        expect(test, pos, id);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < 3; i++) {
            boolean on = i == 1 ? !initial : initial;
            var state = test.getBlockState(pos);
            test.assertTrue(state.getValue(FurnitureBlock.LIT) == on, "Switch " + id);
            test.assertTrue(state.getLightEmission(test.getLevel(), test.absolutePos(pos)) == (on ? brightness : 0),
                    "Light emission " + id);
            if (i < 2) {
                test.useBlock(pos, player);
            }
        }
    }
}
