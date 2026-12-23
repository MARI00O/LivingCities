package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import java.util.List;
import dev.livingcities.content.street.TrashBinBlock;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BinTests {
    @GameTest(template = "test_plaza")
    public static void streetSidesUseTheirOwnDistrict(GameTestHelper test) {
        BlockPos pad = test.absolutePos(new BlockPos(4, 1, 2));
        int originX = pad.getX() - CityGeometry.PITCH - 1;
        int originZ = pad.getZ() - CityGeometry.STREET - 4;
        CityGeometry geometry = new CityGeometry(0, 0, originX, originZ, 5, 6, 3);
        byte[] districts = new byte[25];
        districts[0] = (byte) District.RESIDENTIAL.ordinal();
        districts[1] = (byte) District.COMMERCIAL.ordinal();
        var plan = new CityPlan(geometry, 8274L, pad.getY(), CityStyle.TEMPERATE, districts,
                List.of(), pad, pad.getY() + 20, 0);
        int x = pad.getX(), y = pad.getY(), z = pad.getZ();
        test.assertTrue(StreetGen.binDistrict(plan, x, z, Direction.WEST) == District.RESIDENTIAL,
                "Low curb is beside housing");
        test.assertTrue(StreetGen.binDistrict(plan, x + 8, z, Direction.EAST) == District.COMMERCIAL,
                "High curb is beside shops");
        var bounds = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(pad, pad.above(3));
        var level = test.getLevel();
        ModernStreets.surface(new StreetGen.Writer(level, bounds), plan, x, z);
        test.assertTrue(level.getBlockState(pad).is(LCBlocks.SIDEWALK.get()), "Residential pad is missing");
        var expected = StreetGen.binState(District.RESIDENTIAL, plan.citySeed(), x, y + 1, z, Direction.WEST);
        test.assertTrue(level.getBlockState(pad.above()) == expected, "Residential bin was skipped");
        test.succeed();
    }

    @GameTest(template = "test_plaza")
    public static void binMixRespectsDistrictAndPosition(GameTestHelper test) {
        // Sample actual furniture strips on both sides of the street, including negative coordinates.
        long seed = 0x4C435236L;
        int y = 65;
        for (District district : District.values()) {
            int wheeled = 0;
            int total = 0;
            for (int i = -16; i < 16; i++) {
                for (int k = -16; k < 16; k++) {
                    for (Direction facing : Direction.Plane.HORIZONTAL) {
                        boolean low = facing == Direction.WEST || facing == Direction.NORTH;
                        int across = low ? 1 : CityGeometry.STREET - 2;
                        int along = low ? CityGeometry.STREET + 4 : CityGeometry.PITCH - 1 - 4;
                        boolean alongZ = facing.getAxis() == Direction.Axis.X;
                        int x = i * CityGeometry.PITCH + (alongZ ? across : along);
                        int z = k * CityGeometry.PITCH + (alongZ ? along : across);
                        var state = StreetGen.binState(district, seed, x, y, z, facing);
                        test.assertTrue(state == StreetGen.binState(district, seed, x, y, z, facing),
                                "Inconsistent choice when regenerating the same position");
                        test.assertTrue(state.getValue(TrashBinBlock.FACING) == facing, "Wrong bin orientation");
                        test.assertTrue(state.getValue(TrashBinBlock.FILL) == TrashBinBlock.generatedFill(x, y, z),
                                "Bin style changed the generated fill");
                        if (state.is(LCBlocks.WHEELED_BIN.get())) {
                            wheeled++;
                        } else {
                            test.assertTrue(state.is(LCBlocks.TRASH_BIN.get()), "Expected the metal bin");
                        }
                        total++;
                    }
                }
            }
            double share = (double) wheeled / total;
            boolean expected = switch (district) {
                case RESIDENTIAL -> Math.abs(share - 0.75) <= 0.04;
                case DOWNTOWN, COMMERCIAL, INDUSTRIAL -> Math.abs(share - 0.05) <= 0.02;
                case PUBLIC -> wheeled == 0;
            };
            test.assertTrue(expected, "Unexpected wheeled bin count in " + district + " (" + wheeled + "/" + total + ")");
        }
        test.succeed();
    }

    @GameTest(template = "test_plaza")
    public static void emptyingPreservesBinTypeAndFacing(GameTestHelper test) {
        emptyBin(test, LCBlocks.TRASH_BIN.get(), LCItems.TRASH_BIN.get(), new BlockPos(2, 2, 2));
        emptyBin(test, LCBlocks.WHEELED_BIN.get(), LCItems.WHEELED_BIN.get(), new BlockPos(5, 2, 2));
        test.succeed();
    }

    private static void emptyBin(GameTestHelper test, TrashBinBlock bin, BlockItem item, BlockPos pos) {
        test.assertTrue(item.getBlock() == bin && bin.asItem() == item, "Mismatched item for " + bin);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var empty = bin.defaultBlockState().setValue(TrashBinBlock.FACING, Direction.WEST)
                .setValue(TrashBinBlock.FILL, TrashBinBlock.EMPTY);
        for (int fill : new int[]{TrashBinBlock.HALF, TrashBinBlock.FULL, TrashBinBlock.EMPTY}) {
            test.setBlock(pos, empty.setValue(TrashBinBlock.FILL, fill));
            test.useBlock(pos, player);
            test.assertTrue(test.getBlockState(pos) == empty, "Empty-hand interaction failed for " + bin + " at fill " + fill);
        }
    }
}
