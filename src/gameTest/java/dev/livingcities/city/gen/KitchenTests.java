package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.furniture.FurnitureStorageBlockEntity;
import dev.livingcities.furniture.FurnitureType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KitchenTests {
    @GameTest(template = "kitchen")
    public static void kitchenShowcase(GameTestHelper test) {
        // The GameTest controller adds one to the template's local Y.
        var lower = new String[]{"kitchen_counter_oak", "kitchen_sink", "dishwasher_steel",
                "stove_white", "kitchen_drawer_oak", "built_in_oven_black", "fridge_steel"};
        for (int x = 0; x < lower.length; x++) {
            var state = test.getBlockState(new BlockPos(x, 2, 1));
            test.assertTrue(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()
                    .equals("livingcities:" + lower[x]), "Missing " + lower[x]);
            test.assertTrue(state.getValue(FurnitureBlock.FACING) == Direction.NORTH, "Incorrect facing");
            if (x == 1 || x == 3 || x == 5) {
                var use = ((FurnitureBlock) state.getBlock()).type().use();
                test.assertTrue(use == (x == 1 ? FurnitureType.Use.WATER : FurnitureType.Use.COOK),
                        "Incorrect interaction for " + lower[x]);
            }
        }
        var storage = test.getLevel().getBlockEntity(test.absolutePos(new BlockPos(2, 2, 1)));
        test.assertTrue(storage instanceof FurnitureStorageBlockEntity inventory
                && inventory.getContainerSize() == 9, "Missing dishwasher inventory");
        var hood = new BlockPos(3, 4, 1);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        test.assertTrue(test.getBlockState(hood).getValue(FurnitureBlock.LIT), "Expected lit hood");
        test.useBlock(hood, player);
        test.assertTrue(!test.getBlockState(hood).getValue(FurnitureBlock.LIT), "Hood did not switch off");
        test.useBlock(hood, player);
        test.assertTrue(test.getBlockState(hood).getValue(FurnitureBlock.LIT), "Hood did not switch on");
        test.succeed();
    }

    @GameTest(template = "cabinetry")
    public static void cabinetryDisplay(GameTestHelper test) {
        String[] finishes = {"oak", "spruce", "birch", "dark_oak", "cherry", "white"};
        for (int i = 0; i < finishes.length; i++) {
            int x = 10 - 2 * i;
            String wood = finishes[i];
            checkPiece(test, new BlockPos(x + 1, 2, 3), "kitchen_counter_" + wood, Direction.NORTH, true);
            checkPiece(test, new BlockPos(x, 2, 3), "kitchen_drawer_" + wood, Direction.NORTH, true);
            checkPiece(test, new BlockPos(x + 1, 4, 3), "kitchen_cabinet_" + wood, Direction.NORTH, true);
            checkPiece(test, new BlockPos(x, 4, 3), "spice_rack_" + wood, Direction.NORTH, false);
            checkPiece(test, new BlockPos(x, 3, 3), "wall_shelf_" + wood, Direction.NORTH, false);
            checkPiece(test, new BlockPos(x + 1, 2, 1), "kitchen_island_" + wood, Direction.SOUTH, true);
        }
        test.succeed();
    }

    private static void checkPiece(GameTestHelper test, BlockPos pos, String name, Direction facing, boolean storage) {
        var state = test.getBlockState(pos);
        test.assertTrue(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()
                .equals("livingcities:" + name), "Missing " + name);
        test.assertTrue(state.getValue(FurnitureBlock.FACING) == facing, "Wrong facing for " + name);
        var entity = test.getLevel().getBlockEntity(test.absolutePos(pos));
        if (storage) {
            test.assertTrue(entity instanceof FurnitureStorageBlockEntity inv && inv.getContainerSize() == 9,
                    "Expected nine slots for " + name);
        } else {
            test.assertTrue(!(entity instanceof FurnitureStorageBlockEntity), "Unexpected storage on " + name);
        }
    }
}
