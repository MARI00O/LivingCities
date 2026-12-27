package dev.livingcities.job;

import dev.livingcities.registry.LCSounds;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.JobRole;
import dev.livingcities.city.data.CityRecord;
import dev.livingcities.city.data.PlotRecord;
import dev.livingcities.city.data.Resident;
import dev.livingcities.city.data.WorkSpot;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.crime.CrimeService;
import dev.livingcities.economy.BankService;
import dev.livingcities.economy.Money;
import dev.livingcities.economy.TransactionType;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.c2s.JobActionPayload;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.network.s2c.JobCenterPayload;
import dev.livingcities.network.s2c.JobSyncPayload;
import dev.livingcities.network.s2c.ToastPayload;
import dev.livingcities.network.s2c.WaypointPayload;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.social.CityLookup;
import dev.livingcities.social.CityRef;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Jobs: hiring (Job Center, business owners), shifts on the in-game clock, wages paid to the bank account, career
 * levels, strikes for missed shifts and dismissal.
 * <p>
 * Attendance is only judged while the player is online and the in-game time passes naturally: a shift counts as
 * missed only if the player was online when the clock-in deadline passed and still did not work that day when the
 * shift ended. Time spent offline, sleeping through the night or time set by commands never produces a strike.
 */
public final class JobService {
    private static final int CHECK_INTERVAL = 20;
    private static final int TEAM_INTERVAL = 10;
    /** Largest day-time step between two checks that still counts as time passing naturally. */
    private static final long NATURAL_STEP = 600L;
    private static final long REMINDER_TICKS = 500L;
    private static final double CENTER_REACH = 10.0D;
    private static final int MAX_CENTER_SPOTS = 6;
    private static final int WAYPOINT_TICKS = 20 * 120;

    private static final Map<UUID, ActiveShift> SHIFTS = new HashMap<>();
    private static final Map<UUID, Long> LAST_DAY_TIME = new HashMap<>();
    private static final Map<UUID, CenterSession> CENTERS = new HashMap<>();
    private static final Set<UUID> DIRTY = new HashSet<>();
    private static final List<Replant> REPLANTS = new ArrayList<>();

    private record CenterSession(GlobalPos origin, Map<ResourceLocation, List<Workplace>> spots, boolean remote) {
    }

    private record Replant(ServerLevel level, BlockPos pos, BlockState crop) {
    }

    /** Who a citizen works as, and where. */
    public record Employer(JobRole role, Workplace workplace) {
    }

    private JobService() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(JobService::onServerTick);
        bus.addListener(JobService::onLogin);
        bus.addListener(JobService::onLogout);
        bus.addListener(JobService::onServerStopping);
        bus.addListener(JobService::onServerStopped);
        bus.addListener(JobService::onBlockBreak);
        bus.addListener(JobService::onBlockPlace);
    }

    // ------------------------------------------------------------------------------------------------ data

    public static JobSavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(JobSavedData.FACTORY, JobSavedData.NAME);
    }

    public static Optional<Registry<JobDefinition>> definitions(MinecraftServer server) {
        return server.registryAccess().registry(LCDatapackRegistries.JOB);
    }

    @Nullable
    public static JobDefinition definition(MinecraftServer server, ResourceLocation id) {
        return definitions(server).map(registry -> registry.get(id)).orElse(null);
    }

    /** All job ids, sorted. */
    public static List<ResourceLocation> jobIds(MinecraftServer server) {
        return definitions(server).map(registry -> registry.keySet().stream().sorted().toList()).orElse(List.of());
    }

    @Nullable
    static ActiveShift shift(UUID player) {
        return SHIFTS.get(player);
    }

    /**
     * Whether the player is on a shift whose workplace covers {@code pos} (fields get the field radius, other
     * workplaces the work area margin). Used by the city building protection (Stage 7) so shifts keep working.
     */
    public static boolean mayWorkAt(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos) {
        ActiveShift shift = SHIFTS.get(player.getUUID());
        if (shift == null) {
            return false;
        }
        int extra = shift.definition.task().type() == TaskType.HARVEST
                ? LCGameplayConfig.JOBS.fieldRadius.get()
                : LCGameplayConfig.JOBS.workAreaMargin.get();
        return shift.workplace.containsWithin(player.level().dimension(), pos, extra);
    }

    public static boolean isOnShift(UUID player) {
        return SHIFTS.containsKey(player);
    }

    /** "On shift: job — progress" for {@code /lc job status}, or null when the player is not on a shift. */
    @Nullable
    public static Component shiftSummary(UUID player) {
        ActiveShift shift = SHIFTS.get(player);
        return shift == null ? null : Component.translatable(LCLang.CMD_JOB_STATUS_SHIFT, shift.definition.name(), shift.status);
    }

    private static long dayTime(MinecraftServer server) {
        return server.overworld().getDayTime();
    }

    private static Component jobName(MinecraftServer server, ResourceLocation id) {
        JobDefinition definition = definition(server, id);
        return definition == null ? Component.literal(id.toString()) : definition.name();
    }

    static void markDirty(UUID player) {
        DIRTY.add(player);
    }

    // ------------------------------------------------------------------------------------------------ money

    /** Applies the level bonus (+10% per level) and the wage multiplier to a task amount. */
    static long scaled(ServerPlayer player, ActiveShift shift, long cents) {
        PlayerJobs jobs = data(player.server).of(player.getUUID());
        Employment employment = jobs.job(shift.job);
        int level = employment == null ? 0 : employment.level;
        BigDecimal amount = BigDecimal.valueOf(cents)
                .multiply(BigDecimal.valueOf(1.0D + 0.1D * level))
                .multiply(BigDecimal.valueOf(LCGameplayConfig.JOBS.payMultiplier.get()));
        return amount.setScale(0, RoundingMode.HALF_UP).longValue();
    }

    /** Pays finished task units into the shift's earnings. */
    static void payUnits(ServerPlayer player, ActiveShift shift, int units) {
        if (units <= 0) {
            return;
        }
        long amount = scaled(player, shift, shift.definition.task().pay() * units);
        shift.earned += amount;
        shift.units += units;
        shift.xp += shift.definition.task().xp() * units;
        player.displayClientMessage(Component.translatable(LCLang.JOB_TASK_PAID, Money.text(amount, player))
                .withStyle(ChatFormatting.GREEN), true);
        DIRTY.add(player.getUUID());
    }

    // ------------------------------------------------------------------------------------------------ requirements

    /** A hiring condition with its state for a player. */
    public record Check(Component text, boolean met, boolean experience) {
    }

    public static List<Check> requirements(ServerPlayer player, JobDefinition definition, CityRef city) {
        JobDefinition.Requirements req = definition.requirements();
        PlayerJobs jobs = data(player.server).of(player.getUUID());
        List<Check> checks = new ArrayList<>();
        if (req.minReputation() > SocialService.MIN_REPUTATION) {
            int reputation = SocialService.reputation(player, city);
            checks.add(new Check(Component.translatable(LCLang.JOB_REQ_REPUTATION, req.minReputation(), reputation),
                    reputation >= req.minReputation(), false));
        }
        if (req.noFine()) {
            checks.add(new Check(Component.translatable(LCLang.JOB_REQ_NO_FINE),
                    CrimeService.fine(player.server, player.getUUID()) <= 0, false));
        }
        if (req.minShifts() > 0) {
            checks.add(new Check(Component.translatable(LCLang.JOB_REQ_SHIFTS, req.minShifts(), jobs.totalShifts),
                    jobs.totalShifts >= req.minShifts(), true));
        }
        if (req.job().isPresent()) {
            JobDefinition other = definition(player.server, req.job().get());
            Component otherName = other == null ? Component.literal(req.job().get().toString()) : other.name();
            Component title = other == null ? Component.literal(Integer.toString(req.jobLevel() + 1)) : other.level(req.jobLevel()).title();
            checks.add(new Check(Component.translatable(LCLang.JOB_REQ_JOB_LEVEL, title, otherName),
                    jobs.bestLevel(req.job().get()) >= req.jobLevel(), true));
        }
        return checks;
    }

    /** Why the player cannot take the job right now, or {@code null}. Requirements are checked separately. */
    @Nullable
    public static Component blocker(ServerPlayer player, ResourceLocation id, JobDefinition definition) {
        MinecraftServer server = player.server;
        PlayerJobs jobs = data(server).of(player.getUUID());
        if (jobs.job(id) != null) {
            return Component.translatable(LCLang.JOB_BLOCK_HIRED);
        }
        int max = LCGameplayConfig.JOBS.maxActiveJobs.get();
        if (jobs.jobs.size() >= max) {
            return Component.translatable(LCLang.JOB_BLOCK_LIMIT, max);
        }
        for (Employment held : jobs.jobs) {
            JobDefinition other = definition(server, held.job);
            if (other != null && other.shift().overlaps(definition.shift())) {
                return Component.translatable(LCLang.JOB_BLOCK_OVERLAP, other.name());
            }
        }
        long now = server.overworld().getGameTime();
        if (jobs.quitCooldownUntil > now) {
            long hours = Math.max(1L, (jobs.quitCooldownUntil - now + 999L) / 1_000L);
            return Component.translatable(LCLang.JOB_BLOCK_COOLDOWN, hours);
        }
        PlayerJobs.History history = jobs.history.get(id);
        long today = GameCalendar.day(server);
        if (history != null && history.firedUntilDay > today) {
            return Component.translatable(LCLang.JOB_BLOCK_FIRED, history.firedUntilDay - today);
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ hiring

    /** Hires the player. Restores the experience of earlier employment in the same job. */
    public static void hire(ServerPlayer player, ResourceLocation id, JobDefinition definition, Workplace workplace,
                            @Nullable CitizenId employer) {
        MinecraftServer server = player.server;
        JobSavedData data = data(server);
        PlayerJobs jobs = data.of(player.getUUID());
        jobs.name = player.getGameProfile().getName();
        Employment employment = new Employment(id, workplace, dayTime(server), employer);
        PlayerJobs.History history = jobs.history.get(id);
        if (history != null) {
            employment.level = Math.min(history.level, definition.maxLevel());
            employment.xp = history.xp;
            employment.shifts = history.shifts;
        }
        jobs.jobs.add(employment);
        data.setDirty();
        String language = CitizenNames.languageOf(player);
        JobDefinition.Shift shift = definition.shift();
        Component hours = Component.literal(GameCalendar.formatHour(shift.start()) + "–" + GameCalendar.formatHour(shift.end()));
        player.sendSystemMessage(Component.translatable(LCLang.JOB_HIRED, definition.name(), workplace.label(server, language), hours)
                .withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.translatable(LCLang.JOB_HIRED_HINT, Component.keybind(LCLang.KEY_WORK))
                .withStyle(ChatFormatting.GRAY));
        LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.JOB_TOAST_HIRED), definition.name()));
        LCNetwork.sendToPlayer(player, new WaypointPayload(workplace.anchor(), workplace.label(server, language), WAYPOINT_TICKS));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.0F);
        sync(player);
    }

    /** Leaves a job voluntarily (the experience is kept for a later return). */
    public static boolean quit(ServerPlayer player, ResourceLocation id) {
        MinecraftServer server = player.server;
        JobSavedData data = data(server);
        PlayerJobs jobs = data.of(player.getUUID());
        Employment employment = jobs.job(id);
        if (employment == null) {
            return false;
        }
        ActiveShift shift = SHIFTS.get(player.getUUID());
        if (shift != null && shift.job.equals(id)) {
            finish(player, shift, false);
        }
        remember(jobs, employment);
        jobs.jobs.remove(employment);
        jobs.quitCooldownUntil = server.overworld().getGameTime() + LCGameplayConfig.JOBS.quitCooldownTicks.get();
        data.setDirty();
        player.sendSystemMessage(Component.translatable(LCLang.JOB_QUIT, jobName(server, id)).withStyle(ChatFormatting.YELLOW));
        sync(player);
        return true;
    }

    /** Dismisses the player (too many strikes): the job cannot be taken again for a few days. */
    public static void fire(ServerPlayer player, ResourceLocation id) {
        MinecraftServer server = player.server;
        JobSavedData data = data(server);
        PlayerJobs jobs = data.of(player.getUUID());
        Employment employment = jobs.job(id);
        if (employment == null) {
            return;
        }
        ActiveShift shift = SHIFTS.get(player.getUUID());
        if (shift != null && shift.job.equals(id)) {
            finish(player, shift, false);
        }
        PlayerJobs.History history = remember(jobs, employment);
        int cooldown = LCGameplayConfig.JOBS.rehireCooldownDays.get();
        history.firedUntilDay = GameCalendar.day(server) + cooldown;
        jobs.jobs.remove(employment);
        data.setDirty();
        Component name = jobName(server, id);
        player.sendSystemMessage(Component.translatable(LCLang.JOB_FIRED, name, cooldown).withStyle(ChatFormatting.RED));
        LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.JOB_TOAST_FIRED), name));
        sync(player);
    }

    private static PlayerJobs.History remember(PlayerJobs jobs, Employment employment) {
        PlayerJobs.History history = jobs.history(employment.job);
        history.level = employment.level;
        history.xp = employment.xp;
        history.shifts = employment.shifts;
        return history;
    }

    // ------------------------------------------------------------------------------------------------ employers

    /** The job role and workplace of a citizen, or {@code null} if the citizen has no job that can hire players. */
    @Nullable
    public static Employer employerOf(MinecraftServer server, CitizenRecord record) {
        if (record.temporary()) {
            return null;
        }
        int margin = LCGameplayConfig.JOBS.workAreaMargin.get();
        if (record.isCityResident() && record.city().isPresent()) {
            CityRecord city = CityRegistry.get(server, record.city().get());
            Resident resident = city == null ? null : city.resident(record.cityResident());
            if (resident != null && resident.hasJob()) {
                PlotRecord plot = city.plot(resident.jobPlot());
                if (plot != null && resident.jobSpot() >= 0 && resident.jobSpot() < plot.workSpots().size()) {
                    WorkSpot spot = plot.workSpots().get(resident.jobSpot());
                    return new Employer(spot.role(), Workplace.ofPlot(city, plot, margin));
                }
            }
            return null;
        }
        Optional<GlobalPos> workplace = record.workplace();
        if (workplace.isEmpty()) {
            return null;
        }
        JobRole role = switch (record.occupation()) {
            case SHOPKEEPER -> JobRole.SHOPKEEPER;
            case POLICE -> JobRole.POLICE_OFFICER;
            case WORKER -> JobRole.FACTORY_WORKER;
            default -> null;
        };
        if (role == null) {
            return null;
        }
        int radius = LCGameplayConfig.JOBS.openWorkplaceRadius.get();
        return new Employer(role, Workplace.open(workplace.get().dimension(), workplace.get().pos(), radius));
    }

    /** Jobs a citizen's employer hires for at its workplace. */
    public static List<ResourceLocation> jobsOffered(MinecraftServer server, Employer employer) {
        List<ResourceLocation> offered = new ArrayList<>();
        definitions(server).ifPresent(registry -> {
            for (ResourceLocation id : registry.keySet().stream().sorted().toList()) {
                JobDefinition definition = registry.get(id);
                if (definition != null && definition.employers().contains(employer.role())
                        && (employer.workplace().type().isEmpty() || definition.workplaces().isEmpty()
                        || definition.workplaces().contains(employer.workplace().type().get()))) {
                    offered.add(id);
                }
            }
        });
        return offered;
    }

    public static boolean isCounselor(MinecraftServer server, CitizenRecord record) {
        Employer employer = employerOf(server, record);
        return employer != null && employer.role() == JobRole.JOB_COUNSELOR;
    }

    // ------------------------------------------------------------------------------------------------ Job Center

    /** Opens the Job Center screen with vacancies around {@code origin} (a job board or a counselor). */
    public static void openCenter(ServerPlayer player, BlockPos origin) {
        openCenter(player, origin, false);
    }

    /**
     * Opens the Job Center from the phone's Jobs app (Stage 11): vacancies around the player (or the nearest city);
     * applying works from anywhere when the config allows it.
     */
    public static void openCenterFromPhone(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        if (CityRegistry.cityAt(level, origin).isEmpty()) {
            BlockPos here = origin;
            origin = CityRegistry.data(player.server).cities().stream()
                    .map(city -> city.bounds().getCenter())
                    .min(Comparator.comparingDouble(center -> center.distSqr(here)))
                    .map(center -> new BlockPos(center.getX(), here.getY(), center.getZ()))
                    .orElse(origin);
        }
        openCenter(player, origin, LCGameplayConfig.PHONE.remoteJobApplications.get());
    }

    private static void openCenter(ServerPlayer player, BlockPos origin, boolean remote) {
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        Optional<CityRecord> city = CityRegistry.cityAt(level, origin);
        int radius = LCGameplayConfig.JOBS.openWorkplaceRadius.get();
        int margin = LCGameplayConfig.JOBS.workAreaMargin.get();
        String language = CitizenNames.languageOf(player);
        CityRef cityRef = city.map(CityRecord::ref).orElseGet(() -> CityLookup.cityAt(level, origin));
        Map<ResourceLocation, List<Workplace>> spotsByJob = new HashMap<>();
        List<JobCenterPayload.Listing> listings = new ArrayList<>();
        PlayerJobs jobs = data(server).of(player.getUUID());
        jobs.name = player.getGameProfile().getName();
        for (ResourceLocation id : jobIds(server)) {
            JobDefinition definition = definition(server, id);
            if (definition == null || !definition.listed()) {
                continue;
            }
            List<Workplace> spots = new ArrayList<>();
            if (city.isPresent()) {
                city.get().plots().stream()
                        .filter(plot -> definition.workplaces().contains(plot.type()))
                        .sorted(Comparator.comparingDouble(plot -> plot.bounds().getCenter().distSqr(origin)))
                        .limit(MAX_CENTER_SPOTS)
                        .forEach(plot -> spots.add(Workplace.ofPlot(city.get(), plot, margin)));
            }
            if (spots.isEmpty()) {
                spots.add(Workplace.open(level.dimension(), origin, radius));
            }
            spotsByJob.put(id, spots);
            List<JobCenterPayload.Spot> spotViews = new ArrayList<>();
            for (Workplace spot : spots) {
                spotViews.add(new JobCenterPayload.Spot(spot.label(server, language),
                        (int) Math.round(Math.sqrt(spot.anchor().distSqr(origin))), coworkers(server, player.getUUID(), id, spot)));
            }
            List<JobCenterPayload.Requirement> requirements = requirements(player, definition, cityRef).stream()
                    .map(check -> new JobCenterPayload.Requirement(check.text(), check.met())).toList();
            Component blocker = blocker(player, id, definition);
            listings.add(new JobCenterPayload.Listing(id, spotViews, requirements,
                    blocker == null ? Component.empty() : blocker, jobs.job(id) != null));
        }
        CENTERS.put(player.getUUID(), new CenterSession(GlobalPos.of(level.dimension(), origin), spotsByJob, remote));
        Component title = city.isPresent()
                ? Component.translatable(LCLang.JOB_CENTER_TITLE_CITY, city.get().name(language))
                : Component.translatable(LCLang.JOB_CENTER_TITLE);
        LCNetwork.sendToPlayer(player, new JobCenterPayload(title, listings));
    }

    /** The closest workplace of the job to the player: a matching plot of the city they stand in, else the open area. */
    public static Workplace nearestWorkplace(ServerPlayer player, JobDefinition definition) {
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        Optional<CityRecord> city = CityRegistry.cityAt(level, origin);
        if (city.isPresent()) {
            Optional<PlotRecord> plot = city.get().plots().stream()
                    .filter(candidate -> definition.workplaces().contains(candidate.type()))
                    .min(Comparator.comparingDouble(candidate -> candidate.bounds().getCenter().distSqr(origin)));
            if (plot.isPresent()) {
                return Workplace.ofPlot(city.get(), plot.get(), LCGameplayConfig.JOBS.workAreaMargin.get());
            }
        }
        return Workplace.open(level.dimension(), origin, LCGameplayConfig.JOBS.openWorkplaceRadius.get());
    }

    /** Names of players employed in the job at the workplace (online or not). */
    private static List<String> coworkers(MinecraftServer server, UUID self, ResourceLocation job, Workplace workplace) {
        List<String> names = new ArrayList<>();
        for (PlayerJobs other : data(server).all()) {
            if (other.player.equals(self)) {
                continue;
            }
            Employment employment = other.job(job);
            if (employment != null && employment.workplace.sameAs(workplace)) {
                ServerPlayer online = server.getPlayerList().getPlayer(other.player);
                names.add(online != null ? online.getGameProfile().getName() : other.name.isEmpty() ? "?" : other.name);
            }
        }
        return names;
    }

    private static void apply(ServerPlayer player, ResourceLocation id, int spotIndex) {
        CenterSession session = CENTERS.get(player.getUUID());
        if (session == null || !session.remote && (session.origin.dimension() != player.level().dimension()
                || player.distanceToSqr(session.origin.pos().getCenter()) > CENTER_REACH * CENTER_REACH)) {
            feedback(player, Component.translatable(LCLang.JOB_CENTER_TOO_FAR), false);
            return;
        }
        JobDefinition definition = definition(player.server, id);
        List<Workplace> spots = session.spots.get(id);
        if (definition == null || spots == null || spotIndex < 0 || spotIndex >= spots.size()) {
            return;
        }
        Workplace workplace = spots.get(spotIndex);
        Component rejection = tryApply(player, id, definition, workplace);
        if (rejection != null) {
            feedback(player, rejection, false);
            return;
        }
        openCenter(player, session.origin.pos());
        feedback(player, Component.translatable(LCLang.JOB_CENTER_HIRED, definition.name()), true);
    }

    /** A direct application at a server-selected address. Returns the refusal reason, or null on hire. */
    @Nullable
    public static Component tryApply(ServerPlayer player, ResourceLocation id, JobDefinition definition, Workplace workplace) {
        Component blocker = blocker(player, id, definition);
        if (blocker != null) {
            return blocker;
        }
        CityRef city = workplace.city().map(CityRef::new).orElseGet(() -> CityLookup.cityAt(player.serverLevel(), workplace.anchor()));
        for (Check check : requirements(player, definition, city)) {
            if (!check.met()) {
                return Component.translatable(LCLang.JOB_CENTER_REQUIREMENT_MISSING, check.text());
            }
        }
        hire(player, id, definition, workplace, null);
        return null;
    }

    // ------------------------------------------------------------------------------------------------ shifts

    /**
     * The day whose shift may be clocked into at {@code time} (from {@code clockInEarlyHours} before the start to the
     * end), or -1.
     */
    public static long shiftDayAt(JobDefinition.Shift shift, long time) {
        long early = Math.round(LCGameplayConfig.JOBS.clockInEarlyHours.get() * 1_000.0D);
        long today = GameCalendar.dayOf(time);
        for (long day = today - 1; day <= today + 1; day++) {
            if (day >= 0 && shift.worksOn(day) && time >= shift.startTime(day) - early && time < shift.endTime(day)) {
                return day;
            }
        }
        return -1L;
    }

    /** Clocks in; {@code force} skips the time and place checks (command). */
    public static boolean clockIn(ServerPlayer player, ResourceLocation id, boolean force) {
        MinecraftServer server = player.server;
        PlayerJobs jobs = data(server).of(player.getUUID());
        Employment employment = jobs.job(id);
        JobDefinition definition = definition(server, id);
        if (employment == null || definition == null) {
            feedback(player, Component.translatable(LCLang.JOB_NOT_EMPLOYED), false);
            return false;
        }
        if (SHIFTS.containsKey(player.getUUID())) {
            feedback(player, Component.translatable(LCLang.JOB_ALREADY_ON_SHIFT), false);
            return false;
        }
        long now = dayTime(server);
        long day = shiftDayAt(definition.shift(), now);
        if (day < 0) {
            if (!force) {
                feedback(player, Component.translatable(LCLang.JOB_NOT_SHIFT_TIME,
                        GameCalendar.formatHour(definition.shift().start()), GameCalendar.formatHour(definition.shift().end())), false);
                return false;
            }
            day = GameCalendar.dayOf(now);
        }
        if (!force && !employment.workplace.contains(player)) {
            String language = CitizenNames.languageOf(player);
            feedback(player, Component.translatable(LCLang.JOB_NOT_AT_WORK), false);
            LCNetwork.sendToPlayer(player, new WaypointPayload(employment.workplace.anchor(),
                    employment.workplace.label(server, language), WAYPOINT_TICKS));
            return false;
        }
        ActiveShift shift = new ActiveShift(id, definition, employment.workplace, day);
        shift.nextDeskAt = server.overworld().getGameTime() + 40L;
        if (force && shiftDayAt(definition.shift(), now) < 0) {
            // A forced shift outside working hours lasts one shift length from now.
            shift.forcedEnd = now + definition.shift().lengthTicks();
        }
        SHIFTS.put(player.getUUID(), shift);
        employment.workedDay = day;
        data(server).setDirty();
        boolean late = now > definition.shift().startTime(day) + graceTicks();
        feedback(player, Component.translatable(late ? LCLang.JOB_CLOCKED_IN_LATE : LCLang.JOB_CLOCKED_IN, definition.name(),
                GameCalendar.formatHour(definition.shift().end())), !late);
        if (definition.task().type().team()) {
            JobTeams.join(player, shift);
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
        sync(player);
        return true;
    }

    public static boolean clockOut(ServerPlayer player) {
        ActiveShift shift = SHIFTS.get(player.getUUID());
        if (shift == null) {
            feedback(player, Component.translatable(LCLang.JOB_NOT_ON_SHIFT), false);
            return false;
        }
        finish(player, shift, true);
        return true;
    }

    private static long graceTicks() {
        return Math.round(LCGameplayConfig.JOBS.lateGraceHours.get() * 1_000.0D);
    }

    /** Ends a shift and pays it: hourly wage for the time worked plus task earnings. */
    private static void finish(ServerPlayer player, ActiveShift shift, boolean notify) {
        MinecraftServer server = player.server;
        SHIFTS.remove(player.getUUID());
        JobVisitors.onShiftEnd(server, player.getUUID(), shift);
        if (shift.definition.task().type().team()) {
            JobTeams.leave(player, shift);
        }
        JobSavedData data = data(server);
        PlayerJobs jobs = data.of(player.getUUID());
        Employment employment = jobs.job(shift.job);
        int level = employment == null ? 0 : employment.level;
        JobDefinition.Level career = shift.definition.level(level);
        BigDecimal wage = BigDecimal.valueOf(career.wage())
                .multiply(BigDecimal.valueOf(shift.workedTicks))
                .divide(BigDecimal.valueOf(1_000L), 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(LCGameplayConfig.JOBS.payMultiplier.get()));
        long total = wage.setScale(0, RoundingMode.HALF_UP).longValue() + shift.earned;
        if (total > 0) {
            BankService.credit(player, total, TransactionType.WAGE, shift.job.toString());
        }
        double hours = shift.workedTicks / 1_000.0D;
        Component hoursText = Component.literal(String.format(java.util.Locale.ROOT, "%.1f", hours));
        if (employment != null) {
            employment.earned += total;
            employment.xp += shift.xp;
            boolean completed = shift.workedTicks >= Math.round(shift.definition.shift().lengthTicks()
                    * LCGameplayConfig.JOBS.minShiftFraction.get()) && employment.completedDay != shift.day;
            if (completed) {
                employment.completedDay = shift.day;
                employment.shifts++;
                jobs.totalShifts++;
                employment.xp += LCGameplayConfig.JOBS.xpPerShift.get();
                employment.cleanShifts++;
                int forgiveness = LCGameplayConfig.JOBS.strikeForgivenessShifts.get();
                if (forgiveness > 0 && employment.strikes > 0 && employment.cleanShifts >= forgiveness) {
                    employment.strikes--;
                    employment.cleanShifts = 0;
                    player.sendSystemMessage(Component.translatable(LCLang.JOB_STRIKE_FORGIVEN, shift.definition.name(),
                            employment.strikes).withStyle(ChatFormatting.GREEN));
                }
            }
            if (notify || total > 0) {
                player.sendSystemMessage(Component.translatable(completed ? LCLang.JOB_SHIFT_DONE : LCLang.JOB_SHIFT_SHORT,
                        shift.definition.name(), hoursText, Money.text(total, player)).withStyle(completed ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
            }
            checkPromotion(player, shift.definition, employment);
        }
        data.setDirty();
        sync(player);
    }

    private static void checkPromotion(ServerPlayer player, JobDefinition definition, Employment employment) {
        boolean promoted = false;
        while (employment.level < definition.maxLevel()) {
            JobDefinition.Level next = definition.level(employment.level + 1);
            if (employment.xp < next.xp() || employment.shifts < next.shifts()) {
                break;
            }
            employment.level++;
            promoted = true;
        }
        if (promoted) {
            JobDefinition.Level level = definition.level(employment.level);
            player.sendSystemMessage(Component.translatable(LCLang.JOB_PROMOTED, level.title(), definition.name(),
                    Money.text(level.wage(), player)).withStyle(ChatFormatting.GOLD));
            LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.JOB_TOAST_PROMOTED), level.title()));
            dev.livingcities.phone.PhoneNews.achievement(player.server, player.getUUID(),
                    Component.translatable(dev.livingcities.lang.LCPhoneLang.NEWS_ACH_PROMOTED, level.title(), definition.name()));
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1.0F);
        }
    }

    // ------------------------------------------------------------------------------------------------ admin helpers

    public static boolean setLevel(ServerPlayer player, ResourceLocation id, int level) {
        Employment employment = data(player.server).of(player.getUUID()).job(id);
        JobDefinition definition = definition(player.server, id);
        if (employment == null || definition == null) {
            return false;
        }
        employment.level = Math.clamp(level, 0, definition.maxLevel());
        employment.xp = Math.max(employment.xp, definition.level(employment.level).xp());
        data(player.server).setDirty();
        sync(player);
        return true;
    }

    public static boolean addXp(ServerPlayer player, ResourceLocation id, int xp) {
        Employment employment = data(player.server).of(player.getUUID()).job(id);
        JobDefinition definition = definition(player.server, id);
        if (employment == null || definition == null) {
            return false;
        }
        employment.xp = Math.max(0, employment.xp + xp);
        employment.shifts = Math.max(employment.shifts, 0);
        checkPromotion(player, definition, employment);
        data(player.server).setDirty();
        sync(player);
        return true;
    }

    public static boolean addStrike(ServerPlayer player, ResourceLocation id) {
        PlayerJobs jobs = data(player.server).of(player.getUUID());
        Employment employment = jobs.job(id);
        JobDefinition definition = definition(player.server, id);
        if (employment == null || definition == null) {
            return false;
        }
        strike(player, employment, definition, GameCalendar.day(player.server));
        return true;
    }

    /** Debug: finishes the current task (desk task answered correctly or team batch completed). */
    public static boolean completeTask(ServerPlayer player) {
        ActiveShift shift = SHIFTS.get(player.getUUID());
        if (shift == null) {
            return false;
        }
        if (shift.definition.task().type().desk()) {
            if (shift.desk == null) {
                shift.desk = createDesk(player, shift);
            }
            if (shift.desk == null) {
                return false;
            }
            succeedDesk(player, shift);
            sync(player);
            return true;
        }
        if (shift.definition.task().type() == TaskType.HARVEST) {
            payUnits(player, shift, 1);
            sync(player);
            return true;
        }
        boolean done = JobTeams.completeBatch(player, shift);
        sync(player);
        return done;
    }

    // ------------------------------------------------------------------------------------------------ attendance

    private static void strike(ServerPlayer player, Employment employment, JobDefinition definition, long day) {
        employment.strikes++;
        employment.strikeDay = day;
        employment.cleanShifts = 0;
        data(player.server).setDirty();
        int max = LCGameplayConfig.JOBS.strikesToFire.get();
        if (employment.strikes >= max) {
            fire(player, employment.job);
            return;
        }
        player.sendSystemMessage(Component.translatable(LCLang.JOB_STRIKE, definition.name(), employment.strikes, max)
                .withStyle(ChatFormatting.RED));
        LCNetwork.sendToPlayer(player, new ToastPayload(Component.translatable(LCLang.JOB_TOAST_STRIKE), definition.name()));
        sync(player);
    }

    private static void checkAttendance(ServerPlayer player, Employment employment, long previous, long now) {
        MinecraftServer server = player.server;
        JobDefinition definition = definition(server, employment.job);
        if (definition == null) {
            return;
        }
        JobDefinition.Shift shift = definition.shift();
        ActiveShift active = SHIFTS.get(player.getUUID());
        boolean working = active != null && active.job.equals(employment.job);
        for (long day = GameCalendar.dayOf(previous) - 1; day <= GameCalendar.dayOf(now); day++) {
            if (day < 0 || !shift.worksOn(day)) {
                continue;
            }
            long start = shift.startTime(day);
            if (employment.hiredTime > start - REMINDER_TICKS) {
                continue;
            }
            long reminder = start - REMINDER_TICKS;
            if (previous < reminder && reminder <= now && !working) {
                String language = CitizenNames.languageOf(player);
                player.sendSystemMessage(Component.translatable(LCLang.JOB_REMINDER, definition.name(),
                        GameCalendar.formatHour(shift.start()), employment.workplace.label(server, language)).withStyle(ChatFormatting.AQUA));
            }
            long deadline = start + graceTicks();
            if (previous < deadline && deadline <= now && employment.workedDay != day && !working) {
                employment.absentDay = day;
                data(server).setDirty();
                player.sendSystemMessage(Component.translatable(LCLang.JOB_LATE, definition.name(),
                        GameCalendar.formatHour(shift.end())).withStyle(ChatFormatting.RED));
                markDirty(player.getUUID());
            }
            long end = shift.endTime(day);
            if (previous < end && end <= now && employment.absentDay == day && employment.workedDay != day
                    && employment.strikeDay != day) {
                strike(player, employment, definition, day);
                return;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ desk tasks

    @Nullable
    private static DeskTask createDesk(ServerPlayer player, ActiveShift shift) {
        Employment employment = data(player.server).of(player.getUUID()).job(shift.job);
        return JobDesk.create(player, shift, employment == null ? 0 : employment.level, player.getRandom());
    }

    private static void succeedDesk(ServerPlayer player, ActiveShift shift) {
        DeskTask task = shift.desk;
        shift.desk = null;
        shift.nextDeskAt = player.serverLevel().getGameTime() + LCGameplayConfig.JOBS.deskTaskIntervalTicks.get();
        payUnits(player, shift, 1);
        feedback(player, Component.translatable(LCLang.JOB_DESK_CORRECT, Money.text(scaled(player, shift,
                shift.definition.task().pay()), player)), true);
        if (task != null && task.type == TaskType.PATROL) {
            LCSounds.REPORT_STAMP.play(player.serverLevel(), player.blockPosition(), 0.48F);
        } else if (task != null && task.type == TaskType.LESSON) {
            LCSounds.PENCIL_CHECK.play(player.serverLevel(), player.blockPosition(), 0.48F);
        } else if (task != null && task.type == TaskType.DIAGNOSIS) {
            LCSounds.CHART_ACCEPT.play(player.serverLevel(), player.blockPosition(), 0.44F);
        } else {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.1F);
        }
        if (task != null) {
            JobVisitors.onDeskDone(player, shift, task, true);
        }
    }

    private static void failDesk(ServerPlayer player, ActiveShift shift, Component correct) {
        DeskTask task = shift.desk;
        shift.desk = null;
        shift.nextDeskAt = player.serverLevel().getGameTime() + LCGameplayConfig.JOBS.deskTaskIntervalTicks.get();
        feedback(player, Component.translatable(LCLang.JOB_DESK_WRONG, correct), false);
        if (task != null && task.type == TaskType.PATROL) {
            LCSounds.REPORT_RETURN.play(player.serverLevel(), player.blockPosition(), 0.48F);
        } else if (task != null && task.type == TaskType.LESSON) {
            LCSounds.PENCIL_RUB.play(player.serverLevel(), player.blockPosition(), 0.48F);
        } else if (task != null && task.type == TaskType.DIAGNOSIS) {
            LCSounds.CHART_REVIEW.play(player.serverLevel(), player.blockPosition(), 0.44F);
        } else {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 1.0F);
        }
        if (task != null) {
            JobVisitors.onDeskDone(player, shift, task, false);
        }
    }

    private static void answer(ServerPlayer player, int choice) {
        ActiveShift shift = SHIFTS.get(player.getUUID());
        if (shift == null || shift.desk == null || shift.desk.type.amountInput() || !JobVisitors.canAnswer(player, shift)) {
            return;
        }
        DeskTask task = shift.desk;
        if (choice < 0 || choice >= task.choices.size()) {
            return;
        }
        if (choice != task.sequence[task.progress]) {
            failDesk(player, shift, task.correctChoice().orElse(Component.empty()));
        } else if (++task.progress >= task.sequence.length) {
            succeedDesk(player, shift);
        }
        sync(player);
    }

    private static void submitAmount(ServerPlayer player, long amount) {
        ActiveShift shift = SHIFTS.get(player.getUUID());
        if (shift == null || shift.desk == null || !shift.desk.type.amountInput() || !JobVisitors.canAnswer(player, shift)) {
            return;
        }
        if (amount == shift.desk.answerAmount) {
            succeedDesk(player, shift);
        } else {
            failDesk(player, shift, Money.text(shift.desk.answerAmount, player));
        }
        sync(player);
    }

    // ------------------------------------------------------------------------------------------------ actions

    public static void handleAction(ServerPlayer player, JobActionPayload payload) {
        switch (payload.action()) {
            case APPLY -> apply(player, payload.job(), payload.arg());
            case CLOCK_IN -> clockIn(player, payload.job(), false);
            case CLOCK_OUT -> clockOut(player);
            case QUIT -> quit(player, payload.job());
            case ANSWER -> answer(player, payload.arg());
            case SUBMIT_AMOUNT -> submitAmount(player, payload.amount());
            case WAYPOINT -> {
                Employment employment = data(player.server).of(player.getUUID()).job(payload.job());
                if (employment != null) {
                    LCNetwork.sendToPlayer(player, new WaypointPayload(employment.workplace.anchor(),
                            employment.workplace.label(player.server, CitizenNames.languageOf(player)), WAYPOINT_TICKS));
                }
            }
        }
    }

    static void feedback(ServerPlayer player, Component message, boolean success) {
        LCNetwork.sendToPlayer(player, new FeedbackPayload(message, success));
    }

    // ------------------------------------------------------------------------------------------------ ticking

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (!REPLANTS.isEmpty()) {
            for (Replant replant : REPLANTS) {
                if (replant.level.isLoaded(replant.pos) && replant.level.getBlockState(replant.pos).isAir()
                        && replant.level.getBlockState(replant.pos.below()).getBlock() instanceof FarmBlock) {
                    replant.level.setBlock(replant.pos, replant.crop, Block.UPDATE_ALL);
                }
            }
            REPLANTS.clear();
        }
        if (tick % TEAM_INTERVAL == 0) {
            JobTeams.tick(server, tick % CHECK_INTERVAL == 0);
        }
        if (tick % CHECK_INTERVAL != 0) {
            return;
        }
        JobSavedData data = data(server);
        long now = dayTime(server);
        long gameTime = server.overworld().getGameTime();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            PlayerJobs jobs = data.find(id);
            Long previous = LAST_DAY_TIME.put(id, now);
            if (jobs == null || jobs.jobs.isEmpty() && !SHIFTS.containsKey(id)) {
                continue;
            }
            ActiveShift shift = SHIFTS.get(id);
            if (shift != null) {
                tickShift(player, shift, now, gameTime);
            }
            if (previous != null && now >= previous && now - previous <= NATURAL_STEP && now != previous) {
                for (Employment employment : List.copyOf(jobs.jobs)) {
                    if (jobs.jobs.contains(employment)) {
                        checkAttendance(player, employment, previous, now);
                    }
                }
            }
            if (SHIFTS.containsKey(id) || DIRTY.remove(id)) {
                sync(player);
            }
        }
    }

    private static void tickShift(ServerPlayer player, ActiveShift shift, long now, long gameTime) {
        TaskType type = shift.definition.task().type();
        shift.atWork = type == TaskType.HARVEST
                ? shift.workplace.containsWithin(player.level().dimension(), player.blockPosition(), LCGameplayConfig.JOBS.fieldRadius.get())
                : shift.workplace.contains(player) || type.team() && player.level().dimension() == shift.workplace.dimension()
                && (type == TaskType.DELIVERY || type == TaskType.PATROL);
        if (shift.atWork) {
            shift.workedTicks = Math.min(shift.workedTicks + CHECK_INTERVAL, shift.definition.shift().lengthTicks());
        }
        long end = shift.forcedEnd > 0 ? shift.forcedEnd : shift.definition.shift().endTime(shift.day);
        if (now >= end) {
            player.sendSystemMessage(Component.translatable(LCLang.JOB_SHIFT_OVER, shift.definition.name()).withStyle(ChatFormatting.AQUA));
            finish(player, shift, true);
            return;
        }
        if (type.desk()) {
            boolean inside = shift.workplace.contains(player);
            // Visitors come to the desk; without any (none around for a long time) tasks just appear.
            boolean visitors = JobVisitors.tickDesk(player, shift, gameTime, inside);
            if (!visitors && shift.desk == null && gameTime >= shift.nextDeskAt && inside) {
                shift.desk = createDesk(player, shift);
                if (shift.desk != null) {
                    player.displayClientMessage(Component.translatable(LCLang.JOB_DESK_NEW, Component.keybind(LCLang.KEY_WORK))
                            .withStyle(ChatFormatting.AQUA), true);
                }
            }
            Component visitorStatus = JobVisitors.deskStatus(player, shift);
            shift.status = !inside ? Component.translatable(LCLang.JOB_STATUS_AWAY)
                    : visitorStatus != null ? visitorStatus
                    : shift.desk != null ? Component.translatable(LCLang.JOB_STATUS_DESK_READY, Component.keybind(LCLang.KEY_WORK))
                    : Component.translatable(LCLang.JOB_STATUS_DESK_WAITING, shift.units);
            shift.target = shift.workplace.contains(player) ? null : shift.workplace.anchor();
        } else if (type == TaskType.HARVEST) {
            shift.status = shift.atWork ? Component.translatable(LCLang.JOB_STATUS_HARVEST, shift.units)
                    : Component.translatable(LCLang.JOB_STATUS_AWAY);
            if (gameTime % 100L < CHECK_INTERVAL || shift.target != null && !(player.level().getBlockState(shift.target).getBlock() instanceof CropBlock)) {
                shift.target = shift.atWork ? nearestRipeCrop(player, shift) : shift.workplace.anchor();
            }
            JobVisitors.tickWorld(player, shift, gameTime);
        } else {
            JobTeams.describe(player, shift);
            if (!shift.atWork && shift.target == null) {
                shift.status = Component.translatable(LCLang.JOB_STATUS_AWAY);
                shift.target = shift.workplace.anchor();
            }
            JobVisitors.tickWorld(player, shift, gameTime);
        }
    }

    @Nullable
    private static BlockPos nearestRipeCrop(ServerPlayer player, ActiveShift shift) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        int field = LCGameplayConfig.JOBS.fieldRadius.get();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-12, -3, -12), center.offset(12, 3, 12))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)
                    && shift.workplace.containsWithin(level.dimension(), pos, field)) {
                double distance = pos.distSqr(center);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------------ events

    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ActiveShift shift = SHIFTS.get(player.getUUID());
        if (shift == null) {
            return;
        }
        BlockState state = event.getState();
        if (shift.definition.task().type() == TaskType.HARVEST) {
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)
                    && shift.workplace.containsWithin(level.dimension(), event.getPos(), LCGameplayConfig.JOBS.fieldRadius.get())) {
                payUnits(player, shift, 1);
                Item produce = cropItem(state);
                if (produce != null) {
                    shift.harvested.add(produce);
                }
                REPLANTS.add(new Replant(level, event.getPos().immutable(), crop.getStateForAge(0)));
                if (event.getPos().equals(shift.target)) {
                    shift.target = null;
                }
            }
            return;
        }
        JobTeams.onBroken(player, event.getPos(), state);
    }

    /** What a harvested crop block gives (the produce buyers ask for), or {@code null}. */
    @Nullable
    private static Item cropItem(BlockState state) {
        if (state.is(Blocks.WHEAT)) {
            return Items.WHEAT;
        }
        if (state.is(Blocks.CARROTS)) {
            return Items.CARROT;
        }
        if (state.is(Blocks.POTATOES)) {
            return Items.POTATO;
        }
        if (state.is(Blocks.BEETROOTS)) {
            return Items.BEETROOT;
        }
        return null;
    }

    private static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SHIFTS.containsKey(player.getUUID())) {
            JobTeams.onPlaced(player, event.getPos(), event.getPlacedBlock());
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerJobs jobs = data(player.server).find(player.getUUID());
            if (jobs != null) {
                jobs.name = player.getGameProfile().getName();
            }
            LAST_DAY_TIME.remove(player.getUUID());
            sync(player);
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ActiveShift shift = SHIFTS.get(player.getUUID());
            if (shift != null) {
                finish(player, shift, false);
            }
            LAST_DAY_TIME.remove(player.getUUID());
            CENTERS.remove(player.getUUID());
            DIRTY.remove(player.getUUID());
            JobInterviews.clear(player.getUUID());
        }
    }

    private static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (Map.Entry<UUID, ActiveShift> entry : List.copyOf(SHIFTS.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null) {
                finish(player, entry.getValue(), false);
            }
        }
        JobTeams.onServerStopping(server);
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SHIFTS.clear();
        LAST_DAY_TIME.clear();
        CENTERS.clear();
        DIRTY.clear();
        REPLANTS.clear();
        JobTeams.clear();
        JobVisitors.clear();
        JobInterviews.clearAll();
    }

    // ------------------------------------------------------------------------------------------------ sync

    public static void sync(ServerPlayer player) {
        MinecraftServer server = player.server;
        PlayerJobs jobs = data(server).find(player.getUUID());
        String language = CitizenNames.languageOf(player);
        long today = GameCalendar.dayOf(dayTime(server));
        List<JobSyncPayload.JobView> views = new ArrayList<>();
        if (jobs != null) {
            for (Employment e : jobs.jobs) {
                views.add(new JobSyncPayload.JobView(e.job, e.workplace.label(server, language), e.workplace.anchor(), e.level,
                        e.xp, e.shifts, e.strikes, e.workedDay == today, e.absentDay == today && e.workedDay != today, e.earned));
            }
        }
        ActiveShift shift = SHIFTS.get(player.getUUID());
        Optional<JobSyncPayload.ShiftView> shiftView = Optional.empty();
        if (shift != null) {
            Optional<JobSyncPayload.DeskView> desk = shift.desk == null ? Optional.empty()
                    : Optional.of(shift.desk.view(deskLines(server, shift.desk)));
            shiftView = Optional.of(new JobSyncPayload.ShiftView(shift.job, shift.workedTicks, shift.earned, shift.status,
                    Optional.ofNullable(shift.target), shift.atWork, desk, JobTeams.coworkers(server, player, shift)));
        }
        LCNetwork.sendToPlayer(player, new JobSyncPayload(views, shiftView, LCGameplayConfig.JOBS.strikesToFire.get()));
    }

    private static List<Component> deskLines(MinecraftServer server, DeskTask task) {
        List<Component> lines = new ArrayList<>(JobDesk.progressLines(task));
        lines.addAll(JobVisitors.deskLines(server, task));
        return lines;
    }

    /** The level a player has reached in a job; -1 if not employed there. */
    public static int levelOf(MinecraftServer server, UUID player, ResourceLocation job) {
        PlayerJobs jobs = data(server).find(player);
        Employment employment = jobs == null ? null : jobs.job(job);
        return employment == null ? -1 : employment.level;
    }
}
