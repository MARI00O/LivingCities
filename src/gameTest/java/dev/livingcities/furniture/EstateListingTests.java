package dev.livingcities.furniture;

import dev.livingcities.LivingCities;
import dev.livingcities.city.CityStyle;
import dev.livingcities.city.District;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.UnitType;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.UnitRecord;
import dev.livingcities.property.PropertyCatalog;
import dev.livingcities.property.PropertyInfo;
import dev.livingcities.property.PropertyKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EstateListingTests {
    private static PlotRecord lot(int n, PlotType type) {
        var door = new BlockPos(10+n*20, 64, 10);
        var box = BoundingBox.fromCorners(door, door.offset(9, 8, 9));
        var units = type == PlotType.APARTMENT_BUILDING
                ? List.of(new UnitRecord(0, UnitType.APARTMENT, 1, box, door.above(4), List.of(), List.of()))
                : List.<UnitRecord>of();
        return new PlotRecord(n, type, District.COMMERCIAL, box, Direction.NORTH, 2, List.of(door),
                units, List.of(), List.of(), List.of(), Optional.empty());
    }

    private static List<PropertyInfo> fixtures() {
        var city = new CityRecord(LivingCities.id("test_kvartal"), 1, 0, 0, "Test", "Test", CityStyle.TEMPERATE,
                new BoundingBox(0, 60, 0, 191, 101, 191), 64, 4L, 3, 8, 0, new BlockPos(96, 64, 96),
                0, 0, 4, 48, 11, new byte[16], List.of(lot(0, PlotType.HOUSE_SMALL), lot(1, PlotType.HOUSE_MEDIUM),
                lot(2, PlotType.SHOP), lot(3, PlotType.APARTMENT_BUILDING)), List.of());
        return PropertyCatalog.of(city).all();
    }

    @GameTest(template = "estate")
    public static void viewingSheet(GameTestHelper test) {
        var listings = fixtures();
        var viewer = FakePlayerFactory.getMinecraft(test.getLevel());
        var apt = EstateEquipment.nearest(listings, PropertyKind.APARTMENT, BlockPos.ZERO, p -> true).orElseThrow();
        var sheet = EstateEquipment.brochure(apt, viewer);
        var lore = sheet.get(DataComponents.LORE);
        test.assertTrue(sheet.is(Items.PAPER) && sheet.getCount() == 1 && sheet.has(DataComponents.CUSTOM_NAME)
                && lore != null && lore.lines().size() == 4 && lore.lines().get(3).getString().equals("X 70   Y 68   Z 10"),
                "Sheet points to wrong entrance");
        test.succeed();
    }

    @GameTest(template = "estate")
    public static void listingSelection(GameTestHelper test) {
        var listings = fixtures();
        var from = new BlockPos(31, 64, 10);
        var kind = EstateEquipment.category("house_model");
        test.assertTrue(kind == PropertyKind.HOUSE && EstateEquipment.category("apartment_model") == PropertyKind.APARTMENT
                && EstateEquipment.category("shop_model") == PropertyKind.BUSINESS, "Wrong category");
        var first = EstateEquipment.nearest(listings, kind, from, p -> true).orElseThrow();
        var next = EstateEquipment.nearest(listings, kind, from, p -> !p.id().equals(first.id())).orElseThrow();
        test.assertTrue(first.plot().id() == 1 && next.plot().id() == 0, "Distance or availability ignored");
        test.assertTrue(EstateEquipment.nearest(listings, kind, from, p -> false).isEmpty(), "Phantom listing");
        var occupied = new PropertyInfo(first.id(), first.kind(), first.city(), first.plot(), first.unit(),
                first.area(), first.entrance(), first.floors(), first.floor(), first.size(), first.beds(), true);
        test.assertTrue(EstateEquipment.nearest(List.of(occupied), kind, from, p -> true).isEmpty(), "Occupied home");
        test.succeed();
    }
}
