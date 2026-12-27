package dev.livingcities.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.city.JobRole;
import dev.livingcities.city.PlotType;
import dev.livingcities.economy.Money;
import dev.livingcities.lang.LCLang;
import dev.livingcities.time.GameCalendar;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Optional;

/**
 * A job loaded from {@code data/<namespace>/livingcities/job/<name>.json}. The registry is synchronized to clients
 * so the Job Center and work screens can show names, wages and shifts directly.
 *
 * @param name         display name (usually a translation key)
 * @param description  one or two sentences shown in the Job Center
 * @param icon         item shown next to the job
 * @param workplaces   city buildings where the job can be done; outside cities a workplace is opened around the
 *                     job board or the employer instead
 * @param employers    city job roles (and shopkeepers outside cities) that can hire for this job after an interview
 * @param shift        working hours and days
 * @param task         the work done during a shift
 * @param levels       career levels; the first is the starting level
 * @param requirements conditions for being hired
 * @param interview    questions business owners may ask; the answers' scores are summed
 * @param passScore    score needed to pass an interview
 * @param listed       whether the job appears on Job Center boards
 */
public record JobDefinition(Component name, Component description, Item icon, List<PlotType> workplaces,
                            List<JobRole> employers, Shift shift, Task task, List<Level> levels,
                            Requirements requirements, List<Question> interview, int passScore, boolean listed) {
    public static final int MAX_LEVELS = 10;

    private static final Codec<Long> CENTS = Codec.LONG.validate(value -> value >= 0 && value <= Money.MAX_AMOUNT
            ? DataResult.success(value) : DataResult.error(() -> "Amount out of range: " + value));

    /**
     * Working hours as clock hours. The shift must lie within one in-game day, which starts at 06:00 (for example
     * 08–16, 20–04 or 22–06, but not 05–07). {@code days} are weekdays 0 (Monday) to 6 (Sunday) of the day the shift
     * begins in; empty means every day.
     */
    public record Shift(int start, int end, List<Integer> days) {
        public static final Codec<Shift> CODEC = RecordCodecBuilder.<Shift>create(instance -> instance.group(
                Codec.intRange(0, 23).fieldOf("start").forGetter(Shift::start),
                Codec.intRange(0, 24).fieldOf("end").forGetter(Shift::end),
                Codec.intRange(0, 6).listOf().optionalFieldOf("days", List.of()).forGetter(Shift::days)
        ).apply(instance, Shift::new)).validate(shift -> shift.endOffset() <= GameCalendar.TICKS_PER_DAY
                && shift.endOffset() > shift.startOffset()
                ? DataResult.success(shift)
                : DataResult.error(() -> "Shift " + shift.start + "-" + shift.end + " crosses 06:00, when the in-game day changes"));

        public Shift {
            days = List.copyOf(days);
        }

        /** Ticks from the start of the in-game day (06:00) to the shift start. */
        public long startOffset() {
            return Math.floorMod(start - 6, 24) * 1_000L;
        }

        /** Ticks from the start of the in-game day (06:00) to the shift end. */
        public long endOffset() {
            long offset = Math.floorMod(end - 6, 24) * 1_000L;
            return offset <= startOffset() ? offset + GameCalendar.TICKS_PER_DAY : offset;
        }

        public long lengthTicks() {
            return endOffset() - startOffset();
        }

        public long startTime(long day) {
            return day * GameCalendar.TICKS_PER_DAY + startOffset();
        }

        public long endTime(long day) {
            return day * GameCalendar.TICKS_PER_DAY + endOffset();
        }

        public boolean worksOn(long day) {
            return days.isEmpty() || days.contains(GameCalendar.dayOfWeek(day));
        }

        /** "Mon–Fri", "Mon, Wed, Fri" or "every day". */
        public Component daysText() {
            List<Integer> days = days().stream().distinct().sorted().toList();
            if (days.isEmpty() || days.size() == GameCalendar.DAYS_PER_WEEK) {
                return Component.translatable(LCLang.WORK_EVERY_DAY);
            }
            boolean contiguous = days.get(days.size() - 1) - days.get(0) == days.size() - 1;
            if (contiguous && days.size() > 2) {
                return Component.translatable(LCLang.WEEKDAYS[days.get(0)]).append("–")
                        .append(Component.translatable(LCLang.WEEKDAYS[days.get(days.size() - 1)]));
            }
            MutableComponent text = Component.empty();
            for (int i = 0; i < days.size(); i++) {
                if (i > 0) {
                    text.append(", ");
                }
                text.append(Component.translatable(LCLang.WEEKDAYS[days.get(i)]));
            }
            return text;
        }

        /** "Shift: 08:00–16:00 · Mon–Sat". */
        public Component schedule() {
            return Component.translatable(LCLang.WORK_SCHEDULE, GameCalendar.formatHour(start()), GameCalendar.formatHour(end()),
                    daysText());
        }

        /** Whether two shifts share any working hour on any weekday. */
        public boolean overlaps(Shift other) {
            for (int weekday = 0; weekday < GameCalendar.DAYS_PER_WEEK; weekday++) {
                if (worksOn(weekday) && other.worksOn(weekday)
                        && startOffset() < other.endOffset() && other.startOffset() < endOffset()) {
                    return true;
                }
            }
            return false;
        }
    }

    /** A line of task content, e.g. a symptom and its treatment, or a dish and its ingredients in order. */
    public record Entry(Component label, List<Component> parts) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("label").forGetter(Entry::label),
                ComponentSerialization.CODEC.listOf().fieldOf("parts").forGetter(Entry::parts)
        ).apply(instance, Entry::new));

        public Entry {
            parts = List.copyOf(parts);
        }
    }

    /**
     * The work of a shift.
     *
     * @param size     units per batch: stops of a route, blocks of a building site, pieces of litter, items a customer
     *                 buys at most, bundles of cash; unused for lessons, diagnoses and cooking
     * @param pay      cents paid for every finished unit (a served customer, a delivered parcel, a placed block…)
     * @param xp       job experience for every finished unit
     * @param range    radius in blocks for route stops (deliveries and patrols)
     * @param material block item placed on building sites
     * @param entries  task content for diagnoses (symptom → treatment), cooking (dish → ingredients in order) and
     *                 the reports citizens bring to patrolling officers (situation → the right reaction; optional)
     */
    public record Task(TaskType type, int size, long pay, int xp, int range, Optional<Item> material, List<Entry> entries) {
        public static final Codec<Task> CODEC = RecordCodecBuilder.<Task>create(instance -> instance.group(
                TaskType.CODEC.fieldOf("type").forGetter(Task::type),
                Codec.intRange(1, 64).optionalFieldOf("size", 4).forGetter(Task::size),
                CENTS.optionalFieldOf("pay", 0L).forGetter(Task::pay),
                Codec.intRange(0, 1_000).optionalFieldOf("xp", 1).forGetter(Task::xp),
                Codec.intRange(8, 256).optionalFieldOf("range", 64).forGetter(Task::range),
                BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("material").forGetter(Task::material),
                Entry.CODEC.listOf().optionalFieldOf("entries", List.of()).forGetter(Task::entries)
        ).apply(instance, Task::new)).validate(Task::check);

        public Task {
            entries = List.copyOf(entries);
        }

        private static DataResult<Task> check(Task task) {
            return switch (task.type) {
                case DIAGNOSIS -> task.entries.size() >= 2 && task.entries.stream().allMatch(e -> e.parts().size() == 1)
                        ? DataResult.success(task)
                        : DataResult.error(() -> "Diagnosis tasks need at least 2 entries with exactly one treatment each");
                case COOKING -> !task.entries.isEmpty() && task.entries.stream().allMatch(e -> !e.parts().isEmpty() && e.parts().size() <= 6)
                        ? DataResult.success(task)
                        : DataResult.error(() -> "Cooking tasks need entries with 1 to 6 ingredients");
                case PATROL -> task.entries.isEmpty() || task.entries.size() >= 2 && task.entries.stream().allMatch(e -> e.parts().size() == 1)
                        ? DataResult.success(task)
                        : DataResult.error(() -> "Patrol reports need at least 2 entries with exactly one reaction each");
                case CONSTRUCTION -> task.material.isPresent()
                        ? DataResult.success(task) : DataResult.error(() -> "Construction tasks need a material block");
                default -> DataResult.success(task);
            };
        }
    }

    /**
     * A career level.
     *
     * @param wage   cents per in-game hour worked
     * @param xp     job experience needed to be promoted to this level
     * @param shifts completed shifts needed to be promoted to this level
     */
    public record Level(Component title, long wage, int xp, int shifts) {
        public static final Codec<Level> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("title").forGetter(Level::title),
                CENTS.fieldOf("wage").forGetter(Level::wage),
                Codec.intRange(0, 1_000_000).optionalFieldOf("xp", 0).forGetter(Level::xp),
                Codec.intRange(0, 10_000).optionalFieldOf("shifts", 0).forGetter(Level::shifts)
        ).apply(instance, Level::new));
    }

    /**
     * Hiring conditions.
     *
     * @param minReputation reputation in the workplace's city
     * @param noFine        no unpaid police fine
     * @param minShifts     completed shifts in any job (work experience)
     * @param job           another job the player must have reached {@code jobLevel} in (0 = first level)
     */
    public record Requirements(int minReputation, boolean noFine, int minShifts, Optional<ResourceLocation> job, int jobLevel) {
        public static final Requirements NONE = new Requirements(-1_000, false, 0, Optional.empty(), 0);

        public static final Codec<Requirements> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(-1_000, 1_000).optionalFieldOf("min_reputation", -1_000).forGetter(Requirements::minReputation),
                Codec.BOOL.optionalFieldOf("no_fine", false).forGetter(Requirements::noFine),
                Codec.intRange(0, 10_000).optionalFieldOf("min_shifts", 0).forGetter(Requirements::minShifts),
                ResourceLocation.CODEC.optionalFieldOf("job").forGetter(Requirements::job),
                Codec.intRange(0, MAX_LEVELS - 1).optionalFieldOf("job_level", 0).forGetter(Requirements::jobLevel)
        ).apply(instance, Requirements::new));

        /** Experience requirements, which a successful interview with a business owner can replace. */
        public boolean needsExperience() {
            return minShifts > 0 || job.isPresent();
        }
    }

    public record Answer(Component text, int score) {
        public static final Codec<Answer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("text").forGetter(Answer::text),
                Codec.intRange(-10, 10).fieldOf("score").forGetter(Answer::score)
        ).apply(instance, Answer::new));
    }

    public record Question(Component question, List<Answer> answers) {
        public static final Codec<Question> CODEC = RecordCodecBuilder.<Question>create(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("question").forGetter(Question::question),
                Answer.CODEC.listOf().fieldOf("answers").forGetter(Question::answers)
        ).apply(instance, Question::new)).validate(q -> q.answers.size() >= 2 && q.answers.size() <= 4
                ? DataResult.success(q) : DataResult.error(() -> "Interview questions need 2 to 4 answers"));

        public Question {
            answers = List.copyOf(answers);
        }
    }

    public static final Codec<JobDefinition> CODEC = RecordCodecBuilder.<JobDefinition>create(instance -> instance.group(
            ComponentSerialization.CODEC.fieldOf("name").forGetter(JobDefinition::name),
            ComponentSerialization.CODEC.fieldOf("description").forGetter(JobDefinition::description),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("icon").forGetter(JobDefinition::icon),
            PlotType.CODEC.listOf().optionalFieldOf("workplaces", List.of()).forGetter(JobDefinition::workplaces),
            JobRole.CODEC.listOf().optionalFieldOf("employers", List.of()).forGetter(JobDefinition::employers),
            Shift.CODEC.fieldOf("shift").forGetter(JobDefinition::shift),
            Task.CODEC.fieldOf("task").forGetter(JobDefinition::task),
            Level.CODEC.listOf().fieldOf("levels").forGetter(JobDefinition::levels),
            Requirements.CODEC.optionalFieldOf("requirements", Requirements.NONE).forGetter(JobDefinition::requirements),
            Question.CODEC.listOf().optionalFieldOf("interview", List.of()).forGetter(JobDefinition::interview),
            Codec.INT.optionalFieldOf("pass_score", 0).forGetter(JobDefinition::passScore),
            Codec.BOOL.optionalFieldOf("listed", true).forGetter(JobDefinition::listed)
    ).apply(instance, JobDefinition::new)).validate(job -> job.levels.isEmpty() || job.levels.size() > MAX_LEVELS
            ? DataResult.error(() -> "A job needs 1 to " + MAX_LEVELS + " levels")
            : DataResult.success(job));

    public JobDefinition {
        workplaces = List.copyOf(workplaces);
        employers = List.copyOf(employers);
        levels = List.copyOf(levels);
        interview = List.copyOf(interview);
    }

    public Level level(int index) {
        return levels.get(Math.clamp(index, 0, levels.size() - 1));
    }

    public int maxLevel() {
        return levels.size() - 1;
    }
}
