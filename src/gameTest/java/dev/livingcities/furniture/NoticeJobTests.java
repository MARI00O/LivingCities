package dev.livingcities.furniture;

import dev.livingcities.LivingCities;
import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.job.Employment;
import dev.livingcities.job.JobService;
import dev.livingcities.job.PlayerJobs;
import dev.livingcities.job.Workplace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NoticeJobTests {
    private static PlotRecord plot(int id, PlotType type, District district, BlockPos door) {
        return new PlotRecord(id, type, district, BoundingBox.fromCorners(door, door.offset(3, 3, 3)),
                Direction.NORTH, 1, List.of(door), List.of(), List.of(), List.of(), List.of(), Optional.empty());
    }

    @GameTest(template = "civic")
    public static void districtVacancies(GameTestHelper test) {
        var jobs = JobService.definitions(test.getLevel().getServer()).orElseThrow();
        BlockPos board = new BlockPos(28, 64, 10);
        var shop = plot(0, PlotType.SHOP, District.COMMERCIAL, board.west(8));
        var cafe = plot(1, PlotType.CAFE, District.COMMERCIAL, board.west(20));
        var warehouse = plot(2, PlotType.WAREHOUSE, District.INDUSTRIAL, board.east(6));
        byte[] districts = {(byte) District.COMMERCIAL.ordinal(), (byte) District.INDUSTRIAL.ordinal(),
                (byte) District.RESIDENTIAL.ordinal(), (byte) District.PUBLIC.ordinal()};
        var city = new CityRecord(LivingCities.id("test_board"), 1, 0, 0, "Test", "Test", CityStyle.TEMPERATE,
                new BoundingBox(0, 63, 0, 63, 80, 63), 63, 42L, 1, 3, 0, board, 0, 0, 2, 32, 2,
                districts, List.of(shop, cafe, warehouse), List.of());
        var today = NoticeJob.select(city, board, 0, jobs::get, List.of());
        var tomorrow = NoticeJob.select(city, board, 1, jobs::get, List.of());
        test.assertTrue(today.equals(NoticeJob.select(city, board, 0, jobs::get, List.of())), "Unstable flyer");
        test.assertTrue(today.flyer() != tomorrow.flyer(), "No daily rotation");
        for (var offer : List.of(today, tomorrow)) {
            test.assertTrue(offer.flyer() == 2 && offer.plot() == cafe || offer.flyer() == 4 && offer.plot() == shop,
                    "Wrong commercial job or address");
        }
        test.assertTrue(NoticeJob.select(city, board.east(10), 0, jobs::get, List.of()).plot() == warehouse,
                "Industrial board ignored its district");
        test.assertTrue(NoticeJob.select(city, board.south(32), 0, jobs::get, List.of()).plot() != null,
                "Missing city-wide fallback");

        var employee = new PlayerJobs(new UUID(0, 1));
        var cook = LivingCities.id("cook");
        var kitchen = Workplace.ofPlot(city, cafe, 0);
        var otherCity = new Workplace(kitchen.dimension(), kitchen.anchor(), kitchen.area(),
                Optional.of(LivingCities.id("other_city")), kitchen.plot(), kitchen.type());
        employee.jobs.add(new Employment(cook, otherCity, 0L, null));
        long cookDay = today.flyer() == 2 ? 0 : 1;
        test.assertTrue(NoticeJob.select(city, board, cookDay, jobs::get, List.of(employee)).plot() == cafe,
                "Employment in another city changed the local vacancy");
        employee.jobs.set(0, new Employment(cook, kitchen, 0L, null));
        for (int day = 0; day < 2; day++) {
            var vacancy = NoticeJob.select(city, board, day, jobs::get, List.of(employee));
            test.assertTrue(vacancy.flyer() == 4 && vacancy.plot() == shop, "Ignored existing employment");
        }
        employee.jobs.add(new Employment(LivingCities.id("cashier"), Workplace.ofPlot(city, shop, 0), 0L, null));
        var next = NoticeJob.select(city, board, 1, jobs::get, List.of(employee));
        test.assertTrue(next.flyer() == 4 && next.plot() == cafe, "No switch to the unstaffed address");
        test.assertTrue(NoticeJob.select(null, board, 0, jobs::get, List.of()).plot() == null, "Fake GPS target");
        test.assertTrue(NoticeJob.select(city, board, 0, id -> null, List.of()) == null, "Missing job advertised");
        test.succeed();
    }
}
