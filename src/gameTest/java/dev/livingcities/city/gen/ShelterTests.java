package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.ai.CitizenPlaces;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Place the actual shelter columns on the flat test plaza. */
@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShelterTests {
    @GameTest(template = "bus_shelter")
    public static void previewTemplateIncludesUsableBenches(GameTestHelper test) {
        // GameTest reserves relative y=0 for its controller. Template coordinates start one block above.
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 2; z++) {
                test.assertBlockPresent(LCBlocks.SHELTER_ROOF.get(), new BlockPos(x, 3, z));
            }
            if (x != 0 && x != 4) {
                var seat = new BlockPos(x, 1, 1);
                test.assertBlockPresent(LCBlocks.CITY_BENCH.get(), seat);
                test.assertTrue(CitizenPlaces.isFreeSeat(test.getLevel(), test.absolutePos(seat)), "Unusable seat " + x);
            }
        }
        test.assertBlockPresent(LCBlocks.SHELTER_TIMETABLE.get(), new BlockPos(4, 2, 1));
        test.assertBlockPresent(LCBlocks.BUS_STOP_SIGN.get(), new BlockPos(5, 1, 1));
        test.succeed();
    }

    @GameTest(template = "test_plaza")
    public static void shelterKeepsSeatsAndSidewalkUsable(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos first = test.absolutePos(new BlockPos(3, 1, 2));
        Direction road = Direction.NORTH;
        var writer = new StreetGen.Writer(level, BoundingBox.fromCorners(first.north(), first.east(4).south().above(3)));
        for (int i = 0; i < 5; i++) {
            BlockPos p = first.east(i);
            ModernStreets.shelter(writer, p.getX(), p.getY(), p.getZ(), 16 + i, road);
        }
        for (int i = 0; i < 5; i++) {
            BlockPos p = first.east(i);
            var lower = level.getBlockState(p.above());
            var upper = level.getBlockState(p.above(2));
            if (i == 0 || i == 4) {
                test.assertTrue(lower.is(LCBlocks.SHELTER_END.get()), "Missing support at " + p);
                test.assertTrue(upper.is(i == 0 ? LCBlocks.SHELTER_TIMETABLE.get() : LCBlocks.SHELTER_END.get()),
                        "Incorrect end panel at " + p);
            } else {
                test.assertTrue(lower.is(LCBlocks.CITY_BENCH.get()) && CitizenPlaces.seatFacing(lower) == road,
                        "Bench must face the road at " + p);
                test.assertTrue(upper.is(LCBlocks.SHELTER_WINDOW.get()), "Missing glass behind seat at " + p);
                test.assertTrue(CitizenPlaces.isFreeSeat(level, p.above()), "Panel blocks seat at " + p);
            }
            test.assertTrue(upper.getValue(HorizontalDirectionalBlock.FACING) == road, "Reversed panel at " + p);
            test.assertTrue(level.getBlockState(p.above(3)).is(LCBlocks.SHELTER_ROOF.get()), "Missing roof at " + p);
            for (int h = 1; h <= 3; h++) {
                test.assertTrue(level.isEmptyBlock(p.south().above(h)), "Obstructed sidewalk at " + p.south());
                test.assertTrue(level.isEmptyBlock(p.north().above(h)), "Shelter wrote into curb column at " + p.north());
            }
        }
        // A solid obstruction must still prevent seating, even though a rear window is allowed.
        BlockPos seat = first.east(2).above();
        level.setBlockAndUpdate(seat.above(), Blocks.STONE.defaultBlockState());
        test.assertTrue(!CitizenPlaces.isFreeSeat(level, seat), "Allowed seating inside a solid block");
        test.succeed();
    }

    @GameTest(template = "test_plaza")
    public static void canopySurvivesSeparateCurbAndStripClips(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos first = test.absolutePos(new BlockPos(5, 1, 0));
        Direction road = Direction.EAST;
        // Simulate a chunk edge parallel to the street, with the curb generated first.
        var curb = new StreetGen.Writer(level, BoundingBox.fromCorners(first.east(), first.east().south(4).above(3)));
        var strip = new StreetGen.Writer(level, BoundingBox.fromCorners(first, first.south(4).above(3)));
        for (int i = 0; i < 5; i++) {
            BlockPos p = first.south(i).east();
            ModernStreets.shelterCanopy(curb, p.getX(), p.getY(), p.getZ(), road);
        }
        for (int i = 0; i < 5; i++) {
            BlockPos p = first.south(i);
            ModernStreets.shelter(strip, p.getX(), p.getY(), p.getZ(), 16 + i, road);
            var rear = level.getBlockState(p.above(3));
            var front = level.getBlockState(p.east().above(3));
            test.assertTrue(rear.is(LCBlocks.SHELTER_ROOF.get()) && front.is(LCBlocks.SHELTER_ROOF.get()),
                    "Incomplete canopy across clip boundary at " + p);
            test.assertTrue(rear.getValue(HorizontalDirectionalBlock.FACING) == road.getOpposite()
                    && front.getValue(HorizontalDirectionalBlock.FACING) == road, "Inverted roof trim at " + p);
            test.assertTrue(level.isEmptyBlock(p.east().above()) && level.isEmptyBlock(p.east().above(2)),
                    "Obstructed curb at " + p.east());
        }
        test.succeed();
    }
}
