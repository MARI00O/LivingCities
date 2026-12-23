package dev.livingcities.citizen.ai;

import dev.livingcities.LivingCities;
import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyPlans;
import dev.livingcities.registry.LCBlocks;
import dev.livingcities.registry.LCItems;
import dev.livingcities.registry.LCPoiTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Place both finishes in all four orientations on the existing flat plaza. */
@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StreetVariantTests {
    @GameTest(template = "test_plaza")
    public static void bothBenchStylesAreCitizenSeats(GameTestHelper test) {
        List<BlockPos> seats = new ArrayList<>();
        placeRow(test, LCBlocks.PARK_BENCH.get(), LCItems.PARK_BENCH.get(), seats);
        placeRow(test, LCBlocks.CITY_BENCH.get(), LCItems.CITY_BENCH.get(), seats);
        for (BlockPos pos : seats) {
            test.assertTrue(CitizenPlaces.isFreeSeat(test.getLevel(), pos), "Unusable bench at " + pos);
            var state = test.getLevel().getBlockState(pos);
            test.assertTrue(CitizenPlaces.seatFacing(state) == state.getValue(HorizontalDirectionalBlock.FACING),
                    "Wrong sitting direction at " + pos);
        }
        // The level queues POI changes. Let the server index the placed benches before checking the citizen lookup.
        test.succeedWhen(() -> {
            var found = CitizenPlaces.nearby(test.getLevel(), LCPoiTypes.PARK_BENCH.getKey(), seats.get(3), 5, 8);
            for (BlockPos seat : seats) {
                test.assertTrue(found.contains(seat), "Missing bench POI at " + seat);
            }
        });
    }

    @GameTest(template = "test_plaza")
    public static void bothMailboxStylesAppearOnLiveFloorPlan(GameTestHelper test) {
        List<BlockPos> boxes = new ArrayList<>();
        placeRow(test, LCBlocks.MAILBOX.get(), LCItems.MAILBOX.get(), boxes);
        placeRow(test, LCBlocks.CITY_MAILBOX.get(), LCItems.CITY_MAILBOX.get(), boxes);
        BlockPos first = boxes.getFirst();
        BoundingBox bounds = BoundingBox.fromCorners(first, boxes.getLast().above(2));
        var house = new PlotRecord(0, PlotType.HOUSE_SMALL, District.RESIDENTIAL, bounds, Direction.NORTH, 1,
                List.of(first), List.of(), List.of(), List.of(), List.of(), Optional.empty());
        var city = new CityRecord(LivingCities.id("test_mailboxes"), 0, 0, 0, "Test", "Test",
                CityStyle.TEMPERATE, bounds, first.getY(), 0, 3, 1, 0, first, first.getX(), first.getZ(),
                1, 8, 1, new byte[1], List.of(house), List.of());
        var plan = PropertyPlans.plan(test.getLevel(), PropertyCatalog.of(city).all().getFirst(), 0);
        test.assertTrue(plan.live() && plan.cells().length == boxes.size(), "Expected an eight-cell live plan");
        for (int i = 0; i < boxes.size(); i++) {
            test.assertTrue(plan.cells()[i] == PropertyPlans.MAILBOX, "Missing mailbox at cell " + i);
        }
        test.succeed();
    }

    private static void placeRow(GameTestHelper test, HorizontalDirectionalBlock block, BlockItem item,
                                 List<BlockPos> positions) {
        test.assertTrue(item.getBlock() == block && block.asItem() == item, "Mismatched item for " + block);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos relative = new BlockPos(1 + positions.size(), 2, 2);
            var state = block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
            test.setBlock(relative, state);
            BlockPos pos = test.absolutePos(relative);
            test.assertTrue(test.getLevel().getBlockState(pos) == state, "Changed block or orientation at " + pos);
            positions.add(pos);
        }
    }
}
