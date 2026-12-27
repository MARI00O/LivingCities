package dev.livingcities.phone;

import com.mojang.authlib.GameProfile;
import dev.livingcities.LivingCities;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.furniture.NoticeJob;
import dev.livingcities.job.JobService;
import dev.livingcities.job.Workplace;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(LivingCities.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EmployerCallTests {
    @GameTest(template = "civic")
    public static void directApplication(GameTestHelper test) {
        var level = test.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "JobCaller"));
        var profile = PhoneService.profile(player);
        var jobs = JobService.data(player.server).of(player.getUUID());
        var id = LivingCities.id("courier");
        var address = Workplace.open(level.dimension(), test.absolutePos(new BlockPos(2, 1, 2)), 8);
        try {
            test.assertTrue(id.equals(NoticeJob.dialedJob("#555027")), "Wrong employer");
            test.assertTrue(NoticeJob.dialedJob("#5550270") == null, "Matched a seven-digit contact");
            PhoneCalls.rememberVacancy(player, id, address);
            PhoneCalls.dial(player, "#555027");
            PhoneCalls.connectNowForTest(player);
            boolean remote = LCGameplayConfig.PHONE.remoteJobApplications.get();
            test.assertTrue(PhoneCalls.optionsForTest(player).size() == (remote ? 4 : 3), "Unexpected menu");
            PhoneCalls.option(player, remote ? 2 : 1);
            PhoneCalls.option(player, remote ? 1 : 0);
            test.assertTrue(jobs.jobs.isEmpty(), "Details or route hired the caller");
            if (remote) {
                jobs.quitCooldownUntil = level.getGameTime() + 100;
                PhoneCalls.option(player, 0);
                test.assertTrue(jobs.jobs.isEmpty(), "Ignored the hiring cooldown");
                jobs.quitCooldownUntil = 0;
                PhoneCalls.option(player, 0);
                PhoneCalls.option(player, 0);
                test.assertTrue(jobs.jobs.size() == 1 && jobs.job(id).workplace.sameAs(address), "Duplicate or wrong job");
            }
            PhoneCalls.hangUp(player);
            PhoneCalls.dial(player, profile.calls.getFirst().key());
            PhoneCalls.connectNowForTest(player);
            test.assertTrue(PhoneCalls.session(player.getUUID()).state() == PhoneCalls.STATE_ACTIVE, "Redial failed");
            PhoneCalls.option(player, 0);
            test.assertTrue(jobs.jobs.size() == (remote ? 1 : 0), "Redial bypassed hiring rules");
        } finally {
            PhoneCalls.clearForTest(player.getUUID());
            jobs.jobs.clear();
            jobs.quitCooldownUntil = 0;
            PhoneService.data(player.server).removeProfile(player.getUUID());
        }
        test.succeed();
    }
}
