package dev.livingcities.citizen.ai;

import dev.livingcities.LivingCities;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.entity.SeatEntity;
import dev.livingcities.city.District;
import dev.livingcities.city.FurnitureKind;
import dev.livingcities.city.PlotType;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.FurnitureSlot;
import dev.livingcities.registry.LCBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import java.util.List;
import java.util.Optional;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.CityPedestrians;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Real passers-by in an isolated, flat 11 x 5 plaza. No player or generated city is required. */
@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StreetChatTests {
    private static final String PLAZA = "test_plaza";

    @GameTest(template = PLAZA, timeoutTicks = 140)
    public static void streetChatTakesTurnsAndFinishes(GameTestHelper test) {
        CitizenEntity first = spawn(test, 1);
        CitizenEntity second = spawn(test, 3);
        test.assertTrue(StreetChat.startDemo(first, second), "Free passers-by should begin a conversation");
        speaking(test, first, second);
        test.runAtTickTime(58, () -> speaking(test, first, second));
        test.runAtTickTime(62, () -> speaking(test, second, first));
        test.runAtTickTime(118, () -> speaking(test, second, first));
        test.runAtTickTime(122, () -> {
            released(test, first, second);
            finish(test, first, second);
        });
    }

    @GameTest(template = PLAZA)
    public static void streetChatYieldsToPlayer(GameTestHelper test) {
        CitizenEntity first = spawn(test, 1);
        CitizenEntity second = spawn(test, 3);
        UUID player = UUID.randomUUID();
        test.assertTrue(StreetChat.startDemo(first, second), "Failed to start chat");
        test.runAtTickTime(5, () -> {
            speaking(test, first, second);
            second.setTalkingWith(player);
        });
        test.runAtTickTime(7, () -> {
            released(test, first, second);
            test.assertTrue(second.talkingWith().filter(player::equals).isPresent(), "Player dialogue was cleared");
            second.setTalkingWith(null);
            finish(test, first, second);
        });
    }

    @GameTest(template = PLAZA)
    public static void streetChatCannotStealPartner(GameTestHelper test) {
        CitizenEntity first = spawn(test, 1);
        CitizenEntity second = spawn(test, 3);
        CitizenEntity third = spawn(test, 5);
        test.assertTrue(StreetChat.startDemo(first, second), "Failed to start chat");
        test.assertTrue(!StreetChat.startDemo(third, second), "A busy listener accepted another chat");
        test.assertTrue(!StreetChat.startDemo(second, third), "A busy listener initiated another chat");
        test.assertTrue(!third.inStreetChat(), "Failed pairing left the third citizen busy");
        speaking(test, first, second);
        finish(test, first, second, third);
    }

    @GameTest(template = PLAZA)
    public static void streetChatChecksRangeAndSight(GameTestHelper test) {
        CitizenEntity first = spawn(test, 1);
        CitizenEntity second = spawn(test, 3);
        CitizenEntity far = spawn(test, 9);
        test.assertTrue(!StreetChat.startDemo(first, far), "Started a chat eight blocks away");
        test.setBlock(2, 2, 2, Blocks.STONE);
        test.setBlock(2, 3, 2, Blocks.STONE);
        test.assertTrue(!StreetChat.startDemo(first, second), "Started a chat through a wall");
        released(test, first, second);
        test.assertTrue(!far.inStreetChat(), "Range rejection left the distant citizen busy");
        finish(test, first, second, far);
    }

    @GameTest(template = PLAZA)
    public static void streetChatYieldsToVisitsAndRemoval(GameTestHelper test) {
        CitizenEntity first = spawn(test, 1);
        CitizenEntity second = spawn(test, 3);
        test.assertTrue(StreetChat.startDemo(first, second), "Failed to start chat");
        CitizenVisit visit = new CitizenVisit(second.blockPosition());
        second.setVisit(visit);
        released(test, first, second);
        test.assertTrue(second.visit() == visit, "Visit got lost");
        test.assertTrue(!StreetChat.startDemo(first, second), "Visitor cannot stop for a chat");
        second.endVisit(visit);
        test.assertTrue(StreetChat.startDemo(first, second), "Failed to restart demo after visit");
        CitizenManager.remove(test.getLevel().getServer(), first.citizenId());
        test.runAtTickTime(1, () -> {
            released(test, first, second);
            finish(test, second);
        });
    }

    @GameTest(template = PLAZA)
    public static void lunchPrefersCafeAndHandlesEdits(GameTestHelper test) {
        CitizenEntity walker = spawn(test, 1);
        BlockPos chair = test.absolutePos(new BlockPos(8, 2, 2));
        BlockPos bench = test.absolutePos(new BlockPos(3, 2, 2));
        test.setBlock(8, 2, 2, Blocks.SPRUCE_STAIRS);
        test.setBlock(3, 2, 2, LCBlocks.PARK_BENCH.get());
        List<PlotRecord> plots = List.of(plot(0, PlotType.PARK, bench), plot(1, PlotType.CAFE, chair));
        CitizenOutings.Spot spot = select(test, walker, plots, CitizenActivity.LUNCH);
        test.assertTrue(spot != null && spot.cafe() && spot.seat().equals(chair), "Did not prefer café for lunch");
        test.assertTrue(spot.approach().equals(chair.east()), "Did not choose the first aisle");
        test.setBlock(9, 2, 2, Blocks.STONE);
        spot = select(test, walker, plots, CitizenActivity.LUNCH);
        test.assertTrue(spot != null && spot.approach().equals(chair.west()), "Did not try the other aisle");
        test.setBlock(7, 2, 2, Blocks.STONE);
        spot = select(test, walker, plots, CitizenActivity.LUNCH);
        test.assertTrue(spot != null && spot.seat().equals(bench), "Blocked café must yield to the park");
        test.setBlock(3, 2, 2, Blocks.AIR);
        test.assertTrue(select(test, walker, plots, CitizenActivity.LUNCH) == null, "Removed bench remained usable");
        finish(test, walker);
    }

    @GameTest(template = PLAZA)
    public static void scenicWalkAvoidsOccupiedBench(GameTestHelper test) {
        CitizenEntity walker = spawn(test, 1);
        CitizenEntity sitter = spawn(test, 6);
        BlockPos bench = test.absolutePos(new BlockPos(7, 2, 2));
        test.setBlock(7, 2, 2, LCBlocks.PARK_BENCH.get());
        List<PlotRecord> plots = List.of(plot(0, PlotType.SQUARE, bench));
        CitizenOutings.Spot stop = select(test, walker, plots, CitizenActivity.WALKING);
        test.assertTrue(stop != null && stop.approach().equals(bench.north()), "Walk did not approach the front");
        test.assertTrue(!CitizenPlaces.canReachSeat(test.getLevel(), walker, bench), "Seating from six blocks away");
        test.assertTrue(CitizenPlaces.canReachSeat(test.getLevel(), sitter, bench), "Seat is within reach");
        test.assertTrue(SeatEntity.sit(test.getLevel(), bench, sitter), "Unable to occupy bench");
        test.assertTrue(select(test, walker, plots, CitizenActivity.RESTING) == null, "Double-booked a bench");
        finish(test, walker, sitter);
    }

    private static CitizenOutings.Spot select(GameTestHelper test, CitizenEntity walker, List<PlotRecord> plots,
                                              CitizenActivity activity) {
        return CitizenOutings.select(test.getLevel(), plots, walker.getBlockY(), walker.blockPosition(), 12,
                activity, walker.record(), RandomSource.create(14), null);
    }

    private static PlotRecord plot(int id, PlotType type, BlockPos seat) {
        FurnitureKind kind = type == PlotType.CAFE ? FurnitureKind.CHAIR : FurnitureKind.BENCH;
        return new PlotRecord(id, type, District.PUBLIC, BoundingBox.fromCorners(seat.offset(-1, -1, -1),
                seat.offset(1, 2, 1)), Direction.SOUTH, 1, List.of(), List.of(),
                List.of(new FurnitureSlot(seat, kind, Direction.NORTH)), List.of(), List.of(), Optional.empty());
    }

    /** Exercise the NPC search itself, including observer, companion, cooldown and active goal checks. */
    @GameTest(template = PLAZA, batch = "street_observer")
    public static void streetChatFindsWalkersAndRespectsCooldown(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        // This observer is part of the level, with no network client or login handshake.
        var observer = new net.neoforged.neoforge.common.util.FakePlayer(level,
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Stage14Observer"));
        var pos = test.absolutePos(new BlockPos(9, 2, 2));
        observer.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 90, 0);
        level.addNewPlayer(observer);
        CitizenEntity first = spawn(test, 1);
        CitizenEntity second = spawn(test, 3);
        // Keep both actors at talking distance while their movement goals start.
        first.setCompanion(second.getUUID());
        second.setCompanion(first.getUUID());
        test.runAtTickTime(10, () -> {
            // Advance just the initiator's personal clock to its next check and fix the probability roll.
            first.tickCount = 40 - Math.floorMod(first.getId(), 20);
            first.getRandom().setSeed(5120L);
            first.streetChat().tick(level);
            speaking(test, first, second);
            first.leaveStreetChat();
            first.getRandom().setSeed(5120L);
            first.streetChat().tick(level);
            released(test, first, second);
            level.removePlayerImmediately(observer, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            finish(test, first, second);
        });
    }

    @GameTest(template = PLAZA, batch = "street_preview")
    public static void streetPreviewCommand(GameTestHelper test) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerLevel level = test.getLevel();
        var viewer = new net.neoforged.neoforge.common.util.FakePlayer(level,
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Stage14Viewer"));
        var pos = test.absolutePos(new BlockPos(9, 2, 2));
        viewer.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 90, 0);
        level.addNewPlayer(viewer);
        var dispatcher = level.getServer().getCommands().getDispatcher();
        var source = viewer.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        try {
            test.setBlock(6, 2, 2, Blocks.STONE);
            test.assertTrue(dispatcher.execute("lc citizen chat", source) == 0, "Spawned on blocked ground");
            test.setBlock(6, 2, 2, Blocks.AIR);
            test.assertTrue(dispatcher.execute("lc citizen chat", source) == 1, "Preview command failed on flat ground");
            var actors = level.getEntitiesOfClass(CitizenEntity.class, viewer.getBoundingBox().inflate(5));
            test.assertTrue(actors.size() == 2 && actors.stream().allMatch(CitizenEntity::inStreetChat), "Invalid pair");
            test.assertTrue(actors.stream().filter(c -> c.streetLine() != null).count() == 1, "Invalid speaker count");
            finish(test, actors.get(0), actors.get(1));
        } finally {
            level.removePlayerImmediately(viewer, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
    }

    private static CitizenEntity spawn(GameTestHelper test, int x) {
        ServerLevel level = test.getLevel();
        BlockPos feet = test.absolutePos(new BlockPos(x, 2, 2));
        test.assertTrue(CitizenPlaces.isStandable(level, feet), "Bad plaza floor at " + feet);
        CitizenEntity citizen = CityPedestrians.spawn(level.getServer(), level, feet, AgeGroup.ADULT);
        test.assertTrue(citizen != null, "Could not spawn passer-by");
        return citizen;
    }

    private static void speaking(GameTestHelper test, CitizenEntity speaker, CitizenEntity listener) {
        test.assertTrue(speaker.isAlive() && listener.isAlive(), "Participant disappeared");
        test.assertTrue(speaker.inStreetChat() && listener.inStreetChat(), "Pair broke up too soon");
        test.assertTrue(speaker.streetLine() != null && listener.streetLine() == null, "Incorrect speaker");
        test.assertTrue(speaker.talkingWith().isEmpty() && listener.talkingWith().isEmpty(), "Reserved player dialogue");
    }

    private static void released(GameTestHelper test, CitizenEntity first, CitizenEntity second) {
        test.assertTrue(!first.inStreetChat() && !second.inStreetChat(), "Participant still busy");
        test.assertTrue(first.streetLine() == null && second.streetLine() == null, "Speech left visible");
    }

    private static void finish(GameTestHelper test, CitizenEntity... citizens) {
        for (CitizenEntity citizen : citizens) {
            CitizenManager.remove(test.getLevel().getServer(), citizen.citizenId());
        }
        test.succeed();
    }
}
