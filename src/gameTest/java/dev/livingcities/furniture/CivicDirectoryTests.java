package dev.livingcities.furniture;

import dev.livingcities.LivingCities;
import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.PlotRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CivicDirectoryTests {
    @GameTest(template = "civic")
    public static void cityDirectory(GameTestHelper test) {
        BlockPos at = test.absolutePos(new BlockPos(6, 3, 3));
        var order = List.of(PlotType.CITY_HALL, PlotType.JOB_CENTER, PlotType.BANK, PlotType.HOSPITAL);
        for (var dir : Direction.Plane.HORIZONTAL) {
            var left = dir.getClockWise();
            for (int i = 0; i < 4; i++) {
                double offset = i % 2 == 0 ? .2 : -.2;
                var point = Vec3.atCenterOf(at).add(left.getStepX()*offset, i < 2 ? .21 : -.12, left.getStepZ()*offset);
                var hit = new BlockHitResult(point, dir, at, false);
                test.assertTrue(CivicEquipment.button(dir, at, hit).orElseThrow() == order.get(i), "Reversed LCD");
                test.assertTrue(CivicEquipment.button(dir.getOpposite(), at, hit).isEmpty(), "Rear click");
            }
        }
        var entrances = List.of(at.east(15), at.south(7));
        var city = List.of(new PlotRecord(0, PlotType.BANK, District.PUBLIC, BoundingBox.fromCorners(at, at.east(15).south(7)),
                Direction.SOUTH, 2, entrances, List.of(), List.of(), List.of(), List.of(), Optional.empty()));
        test.assertTrue(CivicEquipment.nearest(city, PlotType.BANK, at).orElseThrow().equals(at.south(7)), "Wrong entrance");
        test.assertTrue(CivicEquipment.nearest(city, PlotType.HOSPITAL, at).isEmpty(), "Phantom service");
        test.succeed();
    }
}
