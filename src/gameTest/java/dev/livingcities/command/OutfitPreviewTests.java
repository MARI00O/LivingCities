package dev.livingcities.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.livingcities.LivingCities;
import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.CitizenStyle;
import dev.livingcities.citizen.CitizenAppearance;
import dev.livingcities.citizen.CitizenFactory;
import dev.livingcities.citizen.OutfitSamples;
import dev.livingcities.registry.LCEntities;
import dev.livingcities.family.FamilyGenetics;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import dev.livingcities.citizen.entity.CitizenEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OutfitPreviewTests {
    private static ServerPlayer viewer(GameTestHelper test, int x, float yaw) {
        var player = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "Viewer"));
        BlockPos at = test.absolutePos(new BlockPos(x, 2, 2));
        player.moveTo(at.getX()+.5, at.getY(), at.getZ()+.5, yaw, 0);
        return player;
    }

    private static int run(ServerPlayer player, boolean clear) {
        return run(player, clear ? " clear" : "");
    }

    private static int run(ServerPlayer player, String suffix) {
        var source = player.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        try {
            return source.getServer().getCommands().getDispatcher()
                    .execute("lc citizen preview" + suffix, source);
        } catch (CommandSyntaxException e) {
            throw new AssertionError(e);
        }
    }

    private static List<CitizenEntity> samples(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(CitizenEntity.class,
                new AABB(player.blockPosition()).inflate(5), c -> c.previewOf(player.getUUID()));
    }

    @GameTest(template = "test_plaza")
    public static void previewsArePrivateToEachCommandOwner(GameTestHelper test) {
        var first = viewer(test, 4, -90);
        var second = viewer(test, 6, 90);
        var server = test.getLevel().getServer();
        int before = CitizenManager.all(server).size();
        test.assertTrue(run(first, false) == 2, "Pair was not created");
        test.assertTrue(run(first, false) == 2 && samples(first).size() == 2, "Duplicate preview");
        test.assertTrue(run(second, false) == 2 && samples(second).size() == 2, "Second owner");
        var pair = samples(first);
        for (Gender gender : List.of(Gender.MALE, Gender.FEMALE)) {
            test.assertTrue(pair.stream().anyMatch(c -> c.gender() == gender && c.isOutfitPreview()
                    && c.ageGroup() == AgeGroup.ADULT && c.isNoAi() && !c.shouldBeSaved()
                    && c.citizenId() == null && c.record() == null), "Wrong model or lifetime");
        }
        test.assertTrue(run(first, true) == 2 && samples(first).isEmpty()
                && samples(second).size() == 2, "One viewer cleared another pair");
        test.assertTrue(CitizenManager.all(server).size() == before, "Preview changed the population");
        for (var c : samples(second)) c.tickCount = CitizenEntity.PREVIEW_TICKS;
        test.runAtTickTime(5, () -> {
            test.assertTrue(samples(second).isEmpty(), "Preview did not expire");
            test.succeed();
        });
    }

    @GameTest(template = "test_plaza")
    public static void blockedPreviewDoesNotSpawnHalfAPair(GameTestHelper test) {
        var viewer = viewer(test, 4, -90);
        test.setBlock(new BlockPos(7, 2, 1), Blocks.STONE);
        test.assertTrue(run(viewer, false) == 0 && samples(viewer).isEmpty(), "Preview inside a wall");
        test.assertTrue(test.getBlockState(new BlockPos(7, 2, 1)).is(Blocks.STONE), "Block changed");
        test.succeed();
    }

    @GameTest(template = "test_plaza")
    public static void allOutfitPagesUseTheResidentPath(GameTestHelper test) {
        var viewer = viewer(test, 4, -90);
        for (int page = 1; page <= OutfitSamples.PAIRS; page++) {
            test.assertTrue(run(viewer, " " + page) == 2, "Could not show page " + page);
            var pair = samples(viewer);
            test.assertTrue(pair.size() == 2, "Stale page");
            for (int slot = 0; slot < 2; slot++) {
                var demo = OutfitSamples.get(2 * (page - 1) + slot);
                test.assertTrue(pair.stream().anyMatch(c -> c.appearancePacked() == demo.appearance().pack()
                        && c.gender() == demo.gender() && c.ageGroup() == demo.group()
                        && c.visualProfile() == CitizenStyle.profile(demo.gender(), demo.group())
                        && c.hasSlimModel() == demo.appearance().slimArms()
                        && Math.abs(c.getScale() - demo.group().scale()) < .001
                        && !c.isOriginalPair() && !c.shouldBeSaved()), "Bad sample " + page + "/" + slot);
            }
        }
        run(viewer, true);
        test.succeed();
    }

    @GameTest(template = "test_plaza")
    public static void residentsKeepTheirIdentityAtWork(GameTestHelper test) {
        var level = test.getLevel();
        var server = level.getServer();
        var pos = test.absolutePos(new BlockPos(4, 2, 2));
        var rng = RandomSource.create(817);
        for (var age : AgeGroup.values()) {
            var record = CitizenFactory.create(server, rng, age, GlobalPos.of(level.dimension(), pos));
            CitizenManager.register(server, record);
            try {
                var citizen = LCEntities.CITIZEN.get().create(level);
                citizen.assignRecord(record.id());
                citizen.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
                test.assertTrue(level.addFreshEntity(citizen) && !citizen.isOutfitPreview(), "Not a normal resident");
                var original = citizen.appearance();
                int profile = citizen.visualProfile();
                var before = CitizenStyle.select(original, profile);
                test.assertTrue(citizen.hasSlimModel() == original.slimArms() && original.pack() == record.appearancePacked()
                        && age == citizen.ageGroup(), "Appearance desynchronised");
                CompoundTag tag = new CompoundTag();
                record.writePortrait(tag);
                test.assertTrue(tag.getByte("profile") == profile && tag.getLong("look") == original.pack(), "Phone portrait");
                if (age == AgeGroup.ADULT) {
                    record.setUniform(CitizenAppearance.UNIFORM_POLICE);
                    citizen.refreshFromRecord();
                    var onDuty = CitizenStyle.select(citizen.appearance(), profile);
                    test.assertTrue(onDuty.pieces().subList(0,5).equals(before.pieces().subList(0,5))
                            && onDuty.pieces().stream().anyMatch(p -> p.key().startsWith("top16_")), "Police uniform");
                    record.setUniform(0);
                    citizen.refreshFromRecord();
                    test.assertTrue(original.equals(citizen.appearance()), "Appearance lost on uniform change");
                }
            } finally {
                CitizenManager.remove(server, record.id());
            }
        }
        test.succeed();
    }

    @GameTest(template = "test_plaza")
    public static void inheritedTraitsAndCompleteLooksRoundTrip(GameTestHelper test) {
        var random = RandomSource.create(316);
        var parent = OutfitSamples.get(1).appearance();
        for (int i = 1; i <= CitizenAppearance.YOUNG_WOMAN_LOOKS; i++) {
            var old = parent.withLook(i);
            var style = CitizenStyle.select(old, 3);
            test.assertTrue(style.slim() && style.equals(CitizenStyle.select(CitizenAppearance.unpack(old.pack()), 3)),
                    "Complete look lost " + i);
            var gender = i % 2 == 0 ? Gender.MALE : Gender.FEMALE;
            var child = FamilyGenetics.blend(random, gender, parent, 4, 5);
            var look = CitizenStyle.select(child, CitizenStyle.profile(gender, AgeGroup.CHILD));
            test.assertTrue(look.pieces().get(0).dye() == child.skin()
                    && look.pieces().contains(new CitizenStyle.Piece("brow" + child.brows(), child.hairColor()))
                    && look.pieces().contains(new CitizenStyle.Piece("mouth" + child.mouth(), child.skin()))
                    && look.pieces().stream().noneMatch(p -> p.key().startsWith("beard")), "Inherited traits");
        }
        test.succeed();
    }
}
