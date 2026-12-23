package dev.livingcities.city.gen;

import dev.livingcities.LivingCities;
import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import dev.livingcities.furniture.FurnitureBlock;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GardenStreetTests {
    @GameTest(template = "test_plaza")
    public static void streetsMatchDistrict(GameTestHelper test) {
        for (var style : CityStyle.values()) {
            for (var district : List.of(District.RESIDENTIAL, District.COMMERCIAL, District.INDUSTRIAL)) {
                for (int version = 2; version <= 3; version++) street(test, style, district, version, false);
            }
        }
        test.succeed();
    }

    @GameTest(template = "test_plaza")
    public static void flowersLeaveShelterClear(GameTestHelper test) {
        street(test, CityStyle.TEMPERATE, District.RESIDENTIAL, 3, true);
        test.succeed();
    }

    private static void street(GameTestHelper test, CityStyle style, District district, int version, boolean stop) {
        for (Direction sidewalk : Direction.Plane.HORIZONTAL) {
            side(test, style, district, version, stop, sidewalk);
        }
    }

    private static void side(GameTestHelper test, CityStyle style, District district, int version,
                             boolean stop, Direction sidewalk) {
        var first = test.absolutePos(new BlockPos(3, 2, 1));
        boolean alongZ = sidewalk.getAxis() == Direction.Axis.X;
        boolean low = sidewalk == Direction.WEST || sidewalk == Direction.NORTH;
        int offset = low ? 1 : CityGeometry.STREET - 2;
        int along = CityGeometry.STREET + 17;
        int originX = first.getX() - (alongZ ? offset : along);
        int originZ = first.getZ() - (alongZ ? along : offset);
        var g = new CityGeometry(0, 0, originX, originZ, 4, 8, version);
        long seed = 0;
        while (((CityGeometry.mix(seed, 0, 0, alongZ ? 0x51A3L : 0x7C2EL) & 7L) == (low ? 0L : 4L)) != stop) seed++;
        var districts = new byte[16];
        Arrays.fill(districts, (byte) district.ordinal());
        var plan = new CityPlan(g, seed, first.getY() - 1, style, districts, List.of(), BlockPos.ZERO, first.getY()+20, 0);
        Direction forward = alongZ ? Direction.SOUTH : Direction.EAST;
        var writer = new StreetGen.Writer(test.getLevel(), BoundingBox.fromCorners(first.below(),
                first.relative(forward, 2).relative(sidewalk).above(2)));
        for (int i = 0; i < 3; i++) {
            var pos = first.relative(forward, i);
            var lane = pos.relative(sidewalk);
            ModernStreets.surface(writer, plan, pos.getX(), pos.getZ());
            ModernStreets.surface(writer, plan, lane.getX(), lane.getZ());
            var state = test.getLevel().getBlockState(pos);
            boolean green = version == 3 && district != District.INDUSTRIAL && !stop;
            test.assertTrue((state.getBlock() instanceof FurnitureBlock) == green, "Strip " + district + "/" + style);
            if (green) {
                String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                test.assertTrue(state.getValue(FurnitureBlock.FACING) == sidewalk, "Plant faces traffic");
                if (style == CityStyle.DESERT && i == 1) test.assertTrue(id.equals("agave_urn"), "Dry bed");
                if (style == CityStyle.TEMPERATE && district == District.RESIDENTIAL && i == 1)
                    test.assertTrue(id.equals("hydrangea"), "Residential bed");
            }
            if (stop) test.assertTrue(state.is(LCBlocks.CITY_BENCH.get()), "Missing shelter seat");
            test.assertTrue(test.getLevel().isEmptyBlock(lane) && test.getLevel().isEmptyBlock(lane.above()), "Sidewalk " + sidewalk + "/" + i + " " + test.getLevel().getBlockState(lane));
            for (int h = 2; h >= 0; h--) test.getLevel().removeBlock(pos.above(h), false);
        }
    }
}
