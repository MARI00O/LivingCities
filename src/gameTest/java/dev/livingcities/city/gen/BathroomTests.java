package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurnitureStorageBlockEntity;
import dev.livingcities.furniture.FurnitureUses;
import dev.livingcities.furniture.ShowerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BathroomTests {
    @GameTest(template = "bathroom")
    public static void bathroomDisplay(GameTestHelper test) {
        var sink = new BlockPos(4, 2, 3);
        var washer = new BlockPos(5, 2, 3);
        var toilet = new BlockPos(3, 2, 3);
        var tub = new BlockPos(1, 2, 1);
        expect(test, toilet, "toilet");
        expect(test, sink, "bathroom_sink");
        expect(test, sink.above(), "bathroom_mirror");
        expect(test, washer, "washing_machine");
        expect(test, tub, "bathtub");
        expect(test, tub.south(), "bathtub");
        test.assertTrue(FurnitureBlock.mainPos(test.getBlockState(tub.south()), tub.south()).equals(tub),
                "Bathtub parts point to different blocks");
        var level = test.getLevel();
        var storage = level.getBlockEntity(test.absolutePos(washer));
        test.assertTrue(storage instanceof FurnitureStorageBlockEntity inv && inv.getContainerSize() == 9,
                "Washer must retain its nine slots");
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var state = test.getBlockState(sink);
        var fixture = (FurnitureBlock) state.getBlock();
        for (var item : new Item[]{Items.BUCKET, Items.GLASS_BOTTLE}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            FurnitureUses.useItem(fixture.type(), player.getMainHandItem(), state, level,
                    test.absolutePos(sink), player, InteractionHand.MAIN_HAND);
            test.assertTrue(player.getMainHandItem().is(item == Items.BUCKET ? Items.WATER_BUCKET : Items.POTION),
                    "Could not fill " + item);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        test.useBlock(toilet, player);
        test.assertTrue(player.getVehicle() instanceof SeatEntity seat &&
                Math.abs(seat.getY() - test.absolutePos(toilet).getY() - .5) < .001, "Seat height changed");
        player.stopRiding();
        test.succeed();
    }

    @GameTest(template = "bathroom")
    public static void tubRotations(GameTestHelper test) {
        var level = test.getLevel();
        var tub = test.getBlockState(new BlockPos(1, 2, 1)).getBlock();
        var origin = test.absolutePos(new BlockPos(3, 2, 1));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var other = origin.relative(facing.getClockWise());
            FurnitureBlock.placeFull(level, origin, FurnitureBlock.placementState(tub, facing));
            test.assertTrue(level.getBlockState(other).is(tub)
                    && FurnitureBlock.mainPos(level.getBlockState(other), other).equals(origin), "Pair " + facing);
            FurnitureBlock.removeFull(level, other);
            test.assertTrue(level.isEmptyBlock(origin) && level.isEmptyBlock(other), "Stranded half " + facing);
        }
        test.succeed();
    }

    @GameTest(template = "bathroom")
    public static void foldingShower(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var display = new BlockPos(6, 2, 3);
        var block = test.getBlockState(display).getBlock();
        test.assertTrue(block instanceof ShowerBlock && !block.defaultBlockState().getValue(FurnitureBlock.OPEN),
                "Default door should be closed");
        var level = test.getLevel();
        var local = new BlockPos(3, 2, 1);
        var lower = test.absolutePos(local);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            FurnitureBlock.placeFull(level, lower, FurnitureBlock.placementState(block, facing));
            checkDoor(test, player, lower, facing, false);
            test.useBlock(local.above(), player);
            checkDoor(test, player, lower, facing, true);
            var obstacle = new ArmorStand(level, lower.getX() + .5 + facing.getStepX() * .45,
                    lower.getY() + .075, lower.getZ() + .5 + facing.getStepZ() * .45);
            test.assertTrue(level.addFreshEntity(obstacle), "No doorway test entity");
            test.useBlock(local, player);
            checkDoor(test, player, lower, facing, true);
            obstacle.discard();
            test.useBlock(local, player);
            checkDoor(test, player, lower, facing, false);
            test.useBlock(local, player);
            checkDoor(test, player, lower, facing, true);
            FurnitureBlock.removeFull(level, lower.above());
            test.assertTrue(level.isEmptyBlock(lower) && level.isEmptyBlock(lower.above()), "Stranded shower half");
        }
        test.succeed();
    }

    private static void checkDoor(GameTestHelper test, Player player, BlockPos lower, Direction facing, boolean open) {
        var level = test.getLevel();
        for (BlockPos pos : new BlockPos[]{lower, lower.above()}) {
            boolean bottom = pos.equals(lower);
            var state = level.getBlockState(pos);
            test.assertTrue(state.getBlock() instanceof ShowerBlock && state.getValue(FurnitureBlock.OPEN) == open
                    && state.getValue(FurnitureBlock.HALF) == (bottom ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER)
                    && state.getValue(FurnitureBlock.FACING) == facing, "Shower state mismatch " + facing + " " + pos);
            var shape = state.getCollisionShape(level, pos, CollisionContext.of(player));
            // Sweep a 0.6 x 1.8 player through the centre of the entrance at tray height.
            var body = new AABB(.2, bottom ? .063 : 0, .2, .8, bottom ? 1 : .863, .8);
            var path = body.expandTowards(facing.getStepX() * .4, 0, facing.getStepZ() * .4);
            var outside = body.expandTowards(-facing.getStepX() * .4, 0, -facing.getStepZ() * .4);
            test.assertTrue(shape.toAabbs().stream().noneMatch(body::intersects), "Interior blocked " + facing);
            test.assertTrue(shape.toAabbs().stream().noneMatch(path::intersects) == open, "Door collision " + facing);
            test.assertTrue(shape.toAabbs().stream().anyMatch(outside::intersects), "Missing back wall " + facing);
        }
    }

    private static void expect(GameTestHelper test, BlockPos pos, String id) {
        test.assertTrue(BuiltInRegistries.BLOCK.getKey(test.getBlockState(pos).getBlock()).equals(LivingCities.id(id)),
                "Missing " + id + " at " + pos);
    }
}
