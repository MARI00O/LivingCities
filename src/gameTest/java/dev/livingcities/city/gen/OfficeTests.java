package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurnitureStorageBlockEntity;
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
public final class OfficeTests {
    @GameTest(template = "office")
    public static void officeDisplay(GameTestHelper test) {
        checkSeat(test, new BlockPos(5, 2, 2), "office_chair_blue", Direction.SOUTH);
        checkSeat(test, new BlockPos(2, 2, 2), "gaming_chair_red", Direction.WEST);
        checkStorage(test, new BlockPos(1, 2, 2), "desk_spruce", 9);
        checkStorage(test, new BlockPos(5, 2, 3), "office_desk_white", 9);
        checkStorage(test, new BlockPos(6, 2, 3), "filing_cabinet_steel", 18);
        expect(test, new BlockPos(6, 3, 3), "printer");
        checkDisplay(test, new BlockPos(5, 3, 3), "computer_black", true, 4);
        checkDisplay(test, new BlockPos(1, 3, 2), "laptop_steel", true, 3);
        test.succeed();
    }

    @GameTest(template = "workstations")
    public static void officeFinishes(GameTestHelper test) {
        String[] woods = {"oak", "spruce", "birch", "dark_oak", "cherry", "white"};
        String[] metal = {"white", "steel", "black"};
        String[] laptop = {"black", "steel", "white"};
        for (int x = 0; x < woods.length; x++) {
            checkStorage(test, new BlockPos(x, 2, 4), "desk_" + woods[x], 9);
            checkDisplay(test, new BlockPos(x, 3, 4), "laptop_" + laptop[x % 3], x < 3, 3);
        }
        for (int x = 6; x <= 8; x++) {
            checkStorage(test, new BlockPos(x, 2, 4), "office_desk_" + metal[x - 6], 9);
        }
        checkStorage(test, new BlockPos(9, 2, 4), "filing_cabinet_steel", 18);
        checkStorage(test, new BlockPos(10, 2, 4), "filing_cabinet_white", 18);
        expect(test, new BlockPos(10, 3, 4), "printer");
        String[] gaming = {"red", "blue", "green", "pink"};
        String[] office = {"charcoal", "gray", "blue", "red"};
        for (int i = 0; i < 4; i++) {
            checkDisplay(test, new BlockPos(6 + i, 3, 4), i % 2 == 0 ? "computer_black" : "computer_white", i < 2, 4);
            checkSeat(test, new BlockPos(i + 1, 2, 1), "gaming_chair_" + gaming[i], Direction.NORTH);
            checkSeat(test, new BlockPos(i + 6, 2, 1), "office_chair_" + office[i], Direction.NORTH);
        }
        test.succeed();
    }

    @GameTest(template = "office")
    public static void deskSupportsRotate(GameTestHelper test) {
        var pos = test.absolutePos(new BlockPos(3, 2, 1));
        var level = test.getLevel();
        for (boolean metal : new boolean[]{false, true}) {
            Block desk = test.getBlockState(metal ? new BlockPos(5, 2, 3) : new BlockPos(1, 2, 2)).getBlock();
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                var state = FurnitureBlock.placementState(desk, facing);
                var shape = state.getShape(level, pos);
                var pedestalSide = metal ? facing.getClockWise() : facing.getCounterClockWise();
                int x = 8 + 5 * pedestalSide.getStepX();
                int z = 8 + 5 * pedestalSide.getStepZ();
                var pedestal = Block.box(x - .5, 3, z - .5, x + .5, 9, z + .5);
                var legroom = Block.box(7, 2, 7, 9, 11, 9);
                test.assertFalse(Shapes.joinIsNotEmpty(pedestal, shape, BooleanOp.ONLY_FIRST), "Missing pedestal " + facing);
                test.assertFalse(Shapes.joinIsNotEmpty(legroom, shape, BooleanOp.AND), "Blocked legroom " + facing);
                test.assertTrue(Block.isFaceFull(shape, Direction.UP), "Equipment would float " + facing);
            }
        }
        test.succeed();
    }

    private static void expect(GameTestHelper test, BlockPos pos, String id) {
        test.assertTrue(BuiltInRegistries.BLOCK.getKey(test.getBlockState(pos).getBlock()).equals(LivingCities.id(id)),
                "Expected " + id + " at " + pos);
    }

    private static void checkSeat(GameTestHelper test, BlockPos pos, String id, Direction facing) {
        expect(test, pos, id);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        test.useBlock(pos, player);
        test.assertTrue(player.getVehicle() instanceof SeatEntity seat && seat.getDirection() == facing
                && Math.abs(seat.getY() - test.absolutePos(pos).getY() - .5) < .001, "Seat alignment " + id);
        player.stopRiding();
    }

    private static void checkStorage(GameTestHelper test, BlockPos pos, String id, int slots) {
        expect(test, pos, id);
        var level = test.getLevel();
        var world = test.absolutePos(pos);
        test.assertTrue(level.getBlockEntity(world) instanceof FurnitureStorageBlockEntity inv
                && inv.getContainerSize() == slots, "Storage size " + id);
        test.assertTrue(test.getBlockState(pos).getShape(level, world).max(Direction.Axis.Y) == 1, "Top height " + id);
    }

    private static void checkDisplay(GameTestHelper test, BlockPos pos, String id, boolean initial, int brightness) {
        expect(test, pos, id);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        for (int i = 0; i < 3; i++) {
            boolean on = i == 1 ? !initial : initial;
            var state = test.getBlockState(pos);
            if (id.startsWith("laptop_")) {
                // Top front corner of the lid after tilting it back around the hinge.
                double angle = Math.toRadians(22.5);
                double height = (1 + 7.75 * Math.cos(angle) + .5 * Math.sin(angle)) / 16;
                test.assertTrue(state.getShape(test.getLevel(), test.absolutePos(pos)).max(Direction.Axis.Y) >= height,
                        "Laptop screen protrudes above its selection box");
            }
            test.assertTrue(state.getValue(FurnitureBlock.LIT) == on, "Power " + id);
            test.assertTrue(state.getLightEmission(test.getLevel(), test.absolutePos(pos)) == (on ? brightness : 0),
                    "Light emission " + id);
            if (i < 2) {
                test.useBlock(pos, player);
            }
        }
    }
}
