package dev.livingcities.job;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.dialogue.DialogueContext;
import dev.livingcities.dialogue.DialogueEnv;
import dev.livingcities.dialogue.DialogueLibrary;
import dev.livingcities.lang.LCLang;
import dev.livingcities.network.s2c.DialogueStatePayload;
import dev.livingcities.social.CityLookup;
import dev.livingcities.social.CityRef;
import dev.livingcities.time.GameCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Job interviews in the dialogue screen. A business owner asks a few questions from the job definition; the
 * answers' scores plus a bonus for friendship decide. Players who already meet the experience requirements, or who
 * are good friends of the owner, are hired at once. A failed interview can be retried after a cooldown.
 */
public final class JobInterviews {
    /** Friendship from which a business owner hires without an interview. */
    public static final int TRUSTED_FRIENDSHIP = 50;
    private static final int FRIENDSHIP_PER_POINT = 25;

    private static final Map<UUID, Interview> ACTIVE = new HashMap<>();

    private JobInterviews() {
    }

    private static final class Interview {
        final CitizenId citizen;
        final JobService.Employer employer;
        final List<ResourceLocation> candidates;
        @Nullable
        ResourceLocation job;
        List<Integer> questions = List.of();
        int step;
        int score;

        Interview(CitizenId citizen, JobService.Employer employer, List<ResourceLocation> candidates) {
            this.citizen = citizen;
            this.employer = employer;
            this.candidates = candidates;
        }
    }

    /** What the citizen says and the system message shown below it. */
    public record Result(Component line, @Nullable Component status, boolean error) {
    }

    /** Whether the dialogue should offer "Ask about a job" for this citizen. */
    public static boolean canAsk(MinecraftServer server, CitizenRecord record) {
        if (record.temporary() || record.ageGroup() == AgeGroup.CHILD) {
            return false;
        }
        JobService.Employer employer = JobService.employerOf(server, record);
        return employer != null && !JobService.jobsOffered(server, employer).isEmpty();
    }

    public static void clear(UUID player) {
        ACTIVE.remove(player);
    }

    static void clearAll() {
        ACTIVE.clear();
    }

    /** "Ask about a job". */
    public static Result ask(ServerPlayer player, CitizenRecord record, DialogueEnv env, Component name) {
        MinecraftServer server = player.server;
        ACTIVE.remove(player.getUUID());
        JobService.Employer employer = JobService.employerOf(server, record);
        if (employer == null) {
            return new Result(DialogueLibrary.say(DialogueContext.JOB_NONE, env, name), null, false);
        }
        PlayerJobs jobs = JobService.data(server).of(player.getUUID());
        List<ResourceLocation> offered = JobService.jobsOffered(server, employer);
        List<ResourceLocation> open = new ArrayList<>();
        for (ResourceLocation id : offered) {
            Employment held = jobs.job(id);
            if (held == null || !held.workplace.sameAs(employer.workplace())) {
                open.add(id);
            }
        }
        if (open.isEmpty()) {
            Component job = offered.isEmpty() ? Component.empty() : JobService.definition(server, offered.getFirst()).name();
            return new Result(DialogueLibrary.say(DialogueContext.JOB_ALREADY, env, name, job), null, false);
        }
        long today = GameCalendar.day(server);
        if (jobs.interviewCooldown(record.id()) > today) {
            return new Result(DialogueLibrary.say(DialogueContext.JOB_INTERVIEW_LIMIT, env, name), null, false);
        }
        Interview interview = new Interview(record.id(), employer, List.copyOf(open));
        ACTIVE.put(player.getUUID(), interview);
        if (open.size() == 1) {
            return begin(player, interview, env, name, open.getFirst());
        }
        return new Result(DialogueLibrary.say(DialogueContext.JOB_CHOOSE, env, name), null, false);
    }

    /** An answer button (a position while choosing, otherwise an answer to the current question). */
    public static Result answer(ServerPlayer player, CitizenRecord record, DialogueEnv env, Component name, int choice) {
        Interview interview = ACTIVE.get(player.getUUID());
        if (interview == null || !interview.citizen.equals(record.id())) {
            return new Result(DialogueLibrary.say(DialogueContext.TALK, env, name), null, false);
        }
        if (interview.job == null) {
            if (choice < 0 || choice >= interview.candidates.size()) {
                return new Result(DialogueLibrary.say(DialogueContext.JOB_CHOOSE, env, name), null, false);
            }
            return begin(player, interview, env, name, interview.candidates.get(choice));
        }
        JobDefinition definition = JobService.definition(player.server, interview.job);
        if (definition == null || interview.step < 1 || interview.step > interview.questions.size()) {
            ACTIVE.remove(player.getUUID());
            return new Result(DialogueLibrary.say(DialogueContext.JOB_NONE, env, name), null, false);
        }
        JobDefinition.Question question = definition.interview().get(interview.questions.get(interview.step - 1));
        if (choice < 0 || choice >= question.answers().size()) {
            return new Result(question.question(), null, false);
        }
        interview.score += question.answers().get(choice).score();
        interview.step++;
        if (interview.step <= interview.questions.size()) {
            JobDefinition.Question next = definition.interview().get(interview.questions.get(interview.step - 1));
            return new Result(next.question(), null, false);
        }
        ACTIVE.remove(player.getUUID());
        int total = interview.score + env.relationship().friendship() / FRIENDSHIP_PER_POINT;
        if (total >= definition.passScore()) {
            env.relationship().addFriendship(2);
            return hire(player, interview, definition, env, name, DialogueContext.JOB_INTERVIEW_PASS);
        }
        PlayerJobs jobs = JobService.data(player.server).of(player.getUUID());
        long retry = GameCalendar.day(player.server) + LCGameplayConfig.JOBS.interviewCooldownDays.get();
        jobs.interviewCooldowns.put(record.id().uuid().toString(), retry);
        JobService.data(player.server).setDirty();
        return new Result(DialogueLibrary.say(DialogueContext.JOB_INTERVIEW_FAIL, env, name, definition.name()),
                Component.translatable(LCLang.JOB_INTERVIEW_FAILED, LCGameplayConfig.JOBS.interviewCooldownDays.get()), true);
    }

    private static Result begin(ServerPlayer player, Interview interview, DialogueEnv env, Component name, ResourceLocation id) {
        MinecraftServer server = player.server;
        JobDefinition definition = JobService.definition(server, id);
        if (definition == null) {
            ACTIVE.remove(player.getUUID());
            return new Result(DialogueLibrary.say(DialogueContext.JOB_NONE, env, name), null, false);
        }
        Component blocker = JobService.blocker(player, id, definition);
        if (blocker != null) {
            ACTIVE.remove(player.getUUID());
            return new Result(DialogueLibrary.say(DialogueContext.JOB_UNAVAILABLE, env, name, definition.name()), blocker, true);
        }
        Workplace workplace = interview.employer.workplace();
        CityRef city = workplace.city().map(CityRef::new).orElseGet(() -> CityLookup.cityAt(player.serverLevel(), workplace.anchor()));
        List<JobService.Check> checks = JobService.requirements(player, definition, city);
        List<Component> missing = new ArrayList<>();
        boolean experienceMet = true;
        for (JobService.Check check : checks) {
            if (!check.met()) {
                if (check.experience()) {
                    experienceMet = false;
                } else {
                    missing.add(check.text());
                }
            }
        }
        if (!missing.isEmpty()) {
            ACTIVE.remove(player.getUUID());
            return new Result(DialogueLibrary.say(DialogueContext.JOB_REQUIREMENTS, env, name, definition.name()),
                    Component.translatable(LCLang.JOB_INTERVIEW_MISSING, ComponentUtils.formatList(missing, Component.literal("; "))), true);
        }
        interview.job = id;
        boolean trusted = env.relationship().friendship() >= TRUSTED_FRIENDSHIP;
        boolean qualified = definition.requirements().needsExperience() && experienceMet;
        if (trusted || qualified || definition.interview().isEmpty()) {
            ACTIVE.remove(player.getUUID());
            return hire(player, interview, definition, env, name, DialogueContext.JOB_HIRED_DIRECT);
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < definition.interview().size(); i++) {
            order.add(i);
        }
        Collections.shuffle(order, new java.util.Random(player.getRandom().nextLong()));
        interview.questions = List.copyOf(order.subList(0, Math.min(order.size(), LCGameplayConfig.JOBS.interviewQuestions.get())));
        interview.step = 1;
        interview.score = 0;
        Component intro = DialogueLibrary.say(DialogueContext.JOB_INTERVIEW_START, env, name, definition.name());
        return new Result(intro, Component.translatable(LCLang.JOB_INTERVIEW_HINT), false);
    }

    private static Result hire(ServerPlayer player, Interview interview, JobDefinition definition, DialogueEnv env,
                               Component name, DialogueContext context) {
        ResourceLocation id = interview.job;
        JobService.hire(player, id, definition, interview.employer.workplace(), interview.citizen);
        return new Result(DialogueLibrary.say(context, env, name, definition.name()),
                Component.translatable(LCLang.JOB_INTERVIEW_HIRED, definition.name()).withStyle(ChatFormatting.GREEN), false);
    }

    /** The interview panel for the dialogue screen, if an interview with this citizen is in progress. */
    public static Optional<DialogueStatePayload.InterviewView> view(ServerPlayer player, CitizenRecord record) {
        Interview interview = ACTIVE.get(player.getUUID());
        if (interview == null || !interview.citizen.equals(record.id())) {
            return Optional.empty();
        }
        MinecraftServer server = player.server;
        if (interview.job == null) {
            List<Component> names = new ArrayList<>();
            for (ResourceLocation id : interview.candidates) {
                JobDefinition definition = JobService.definition(server, id);
                names.add(definition == null ? Component.literal(id.toString()) : definition.name());
            }
            return Optional.of(new DialogueStatePayload.InterviewView(Component.translatable(LCLang.JOB_INTERVIEW_TITLE_CHOOSE),
                    Component.translatable(LCLang.JOB_INTERVIEW_CHOOSE), names.subList(0, Math.min(8, names.size())), 0, 0));
        }
        JobDefinition definition = JobService.definition(server, interview.job);
        if (definition == null || interview.step < 1 || interview.step > interview.questions.size()) {
            return Optional.empty();
        }
        JobDefinition.Question question = definition.interview().get(interview.questions.get(interview.step - 1));
        List<Component> answers = question.answers().stream().map(JobDefinition.Answer::text).toList();
        return Optional.of(new DialogueStatePayload.InterviewView(
                Component.translatable(LCLang.JOB_INTERVIEW_TITLE, definition.name()), question.question(), answers,
                interview.step, interview.questions.size()));
    }
}
