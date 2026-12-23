package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurnitureBlock.SofaShape;
import dev.livingcities.furniture.FurnitureStorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LivingRoomTests {
    @GameTest(template = "living_room")
    public static void livingRoomDisplay(GameTestHelper test) {
        var stand = new BlockPos(1, 2, 1);
        var dresser = new BlockPos(5, 2, 3);
        checkStorage(test, stand, 9);
        checkStorage(test, dresser, 18);
        var tv = stand.above();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var screen = test.getBlockState(tv);
        test.assertTrue(screen.getValue(FurnitureBlock.FACING) == Direction.EAST, "TV direction");
        test.assertTrue(screen.getValue(FurnitureBlock.LIT), "Expected an active screen");
        test.useBlock(tv, player);
        test.assertTrue(!test.getBlockState(tv).getValue(FurnitureBlock.LIT), "TV did not switch off");
        test.useBlock(tv, player);
        test.assertTrue(test.getBlockState(tv).getValue(FurnitureBlock.LIT), "TV did not switch on");

        for (BlockPos pos : new BlockPos[]{new BlockPos(3, 2, 3), new BlockPos(5, 2, 1)}) {
            BlockPos world = test.absolutePos(pos);
            test.useBlock(pos, player);
            test.assertTrue(player.getVehicle() instanceof SeatEntity seat
                    && Math.abs(seat.getY() - world.getY() - .5) < .001, "Incorrect seating at " + pos);
            test.assertTrue(!CitizenPlaces.isFreeSeat(test.getLevel(), world), "Occupied seat reported free");
            player.stopRiding();
        }
        test.succeed();
    }

    private static void checkStorage(GameTestHelper test, BlockPos pos, int capacity) {
        BlockPos world = test.absolutePos(pos);
        var entity = test.getLevel().getBlockEntity(world);
        test.assertTrue(entity instanceof FurnitureStorageBlockEntity inv && inv.getContainerSize() == capacity,
                "Invalid storage at " + pos);
        var shape = test.getBlockState(pos).getShape(test.getLevel(), world);
        test.assertTrue(shape.max(Direction.Axis.Y) == 1, "Gap under TV or lamp");
    }

    @GameTest(template = "upholstery")
    public static void allUpholsteryColors(GameTestHelper test) {
        String[] colors = {"beige", "gray", "charcoal", "red", "blue", "green", "yellow", "pink"};
        for (int i = 0; i < colors.length; i++) {
            int x = 7 - i;
            for (int z : new int[]{0, 3}) {
                BlockPos pos = new BlockPos(x, 2, z);
                var state = test.getBlockState(pos);
                String name = (z == 0 ? "armchair_" : "sofa_") + colors[i];
                test.assertTrue(BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(LivingCities.id(name)), name);
                test.assertTrue(CitizenPlaces.isFreeSeat(test.getLevel(), test.absolutePos(pos)), "Unusable " + name);
                if (z == 3) {
                    var end = x == 0 ? SofaShape.LEFT : x == 7 ? SofaShape.RIGHT : SofaShape.MIDDLE;
                    test.assertTrue(state.getValue(FurnitureBlock.SHAPE) == end, "Mismatched join at " + pos);
                }
            }
        }
        test.succeed();
    }

    @GameTest(template = "living_room")
    public static void armrestsFollowNeighbors(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos mid = test.absolutePos(new BlockPos(3, 2, 3));
        BlockState sofa = level.getBlockState(mid);
        for (int x = -1; x <= 1; x++) {
            FurnitureBlock.removeFull(level, mid.offset(x, 0, 0));
        }
        FurnitureBlock.removeFull(level, test.absolutePos(new BlockPos(3, 2, 1)));
        BlockPos center = test.absolutePos(new BlockPos(3, 2, 2));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos left = center.relative(facing.getCounterClockWise());
            BlockPos right = center.relative(facing.getClockWise());
            var piece = sofa.setValue(FurnitureBlock.FACING, facing);
            FurnitureBlock.placeFull(level, center, piece);
            checkArms(test, center, SofaShape.SINGLE, true, true);
            FurnitureBlock.placeFull(level, left, piece);
            checkArms(test, center, SofaShape.RIGHT, false, true);
            FurnitureBlock.placeFull(level, right, piece);
            checkArms(test, left, SofaShape.LEFT, true, false);
            checkArms(test, center, SofaShape.MIDDLE, false, false);
            checkArms(test, right, SofaShape.RIGHT, false, true);
            FurnitureBlock.removeFull(level, center);
            checkArms(test, left, SofaShape.SINGLE, true, true);
            checkArms(test, right, SofaShape.SINGLE, true, true);
            FurnitureBlock.removeFull(level, left);
            FurnitureBlock.removeFull(level, right);
        }
        test.succeed();
    }

    private static void checkArms(GameTestHelper test, BlockPos pos, SofaShape expected, boolean left, boolean right) {
        var state = test.getLevel().getBlockState(pos);
        test.assertTrue(state.getValue(FurnitureBlock.SHAPE) == expected, "Expected " + expected);
        var facing = state.getValue(FurnitureBlock.FACING);
        var shape = state.getShape(test.getLevel(), pos);
        for (int side : new int[]{-1, 1}) {
            Direction d = side == -1 ? facing.getCounterClockWise() : facing.getClockWise();
            var probe = new AABB(.47, .55, .47, .53, .62, .53).move(.4 * d.getStepX(), 0, .4 * d.getStepZ());
            boolean present = shape.toAabbs().stream().anyMatch(probe::intersects);
            test.assertTrue(present == (side == -1 ? left : right), "Wrong armrest on " + expected + " " + facing);
        }
    }
}

