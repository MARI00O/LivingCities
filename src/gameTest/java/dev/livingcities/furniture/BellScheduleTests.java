package dev.livingcities.furniture;

import dev.livingcities.LivingCities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BellScheduleTests {
    @GameTest(template = "classroom")
    public static void schoolWeek(GameTestHelper test) {
        for (int day = 0; day < 14; day++) {
            for (double hour : new double[]{8, 15, 8.5, 23.75, 0}) {
                long time = 24000L * day + Math.floorMod(Math.round((hour - 6) * 1000), 24000L);
                for (int phase = 0; phase < SchoolEquipment.INTERVAL; phase++) {
                    test.assertTrue(SchoolEquipment.boundary(time + phase, hour) == (day % 7 < 5),
                            "Wrong bell day or time " + day + "/" + hour);
                    test.assertTrue(!SchoolEquipment.boundary(time + phase - SchoolEquipment.INTERVAL, hour)
                            && !SchoolEquipment.boundary(time + phase + SchoolEquipment.INTERVAL, hour), "Repeated bell");
                }
            }
        }
        test.succeed();
    }
}
