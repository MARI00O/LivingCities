package dev.livingcities.job;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * The work a job consists of during a shift. Desk tasks are small puzzles in the work screen that appear while the
 * player stands at the workplace; world tasks happen in the world around it. Team tasks are shared by everyone on
 * shift at the same workplace, and every worker is paid for their own part.
 */
public enum TaskType implements StringRepresentable, Translatable {
    /** Cashier: ring up a customer's purchase and give the exact change. */
    REGISTER(true, false),
    /** Bank clerk: count a bundle of cash and enter the total. */
    CASH_COUNT(true, false),
    /** Teacher: answer students' arithmetic questions. */
    LESSON(true, false),
    /** Medic: pick the right treatment for a patient's symptoms (entries: symptom → treatment). */
    DIAGNOSIS(true, false),
    /** Cook: add the ingredients of an order in the right sequence (entries: dish → ingredients). */
    COOKING(true, false),
    /** Courier: deliver parcels along a route of addresses. */
    DELIVERY(false, true),
    /** Police officer: walk a patrol route of checkpoints. */
    PATROL(false, true),
    /** Construction worker: place material at the marked spots of a building site. */
    CONSTRUCTION(false, true),
    /** Janitor: pick up litter in the workplace building. */
    CLEANING(false, true),
    /** Farmer: harvest ripe crops around the workplace (they are replanted automatically). */
    HARVEST(false, false);

    public static final Codec<TaskType> CODEC = StringRepresentable.fromEnum(TaskType::values);

    private final boolean desk;
    private final boolean team;

    TaskType(boolean desk, boolean team) {
        this.desk = desk;
        this.team = team;
    }

    /** Solved in the work screen while standing at the workplace. */
    public boolean desk() {
        return desk;
    }

    /** Shared by every worker on shift at the same workplace. */
    public boolean team() {
        return team;
    }

    /** Answered by typing an amount of money (otherwise by picking one of the choices). */
    public boolean amountInput() {
        return this == REGISTER || this == CASH_COUNT;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String translationKey() {
        return "job." + LivingCities.MOD_ID + ".task." + getSerializedName();
    }
}
