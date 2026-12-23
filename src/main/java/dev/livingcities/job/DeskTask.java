package dev.livingcities.job;

import dev.livingcities.citizen.CitizenId;
import dev.livingcities.network.s2c.JobSyncPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * A desk task waiting for the player's answer. Either {@code answerAmount} (amount input) or {@code sequence}
 * (indices into {@code choices} to press in order; a single element for one-choice questions) holds the solution.
 */
final class DeskTask {
    final TaskType type;
    final Component prompt;
    final List<Component> lines;
    final List<Component> choices;
    final long answerAmount;
    final int[] sequence;
    int progress;
    /** The citizen this task is for (the customer at the counter, the patient…), or {@code null} for none. */
    @Nullable
    CitizenId visitor;
    /** What the visitor takes along when served (the bought goods, the dish…). */
    ItemStack goods = ItemStack.EMPTY;

    DeskTask(TaskType type, Component prompt, List<Component> lines, List<Component> choices, long answerAmount, int[] sequence) {
        this.type = type;
        this.prompt = prompt;
        this.lines = List.copyOf(lines);
        this.choices = List.copyOf(choices);
        this.answerAmount = answerAmount;
        this.sequence = sequence.clone();
    }

    /** The same task told by a visitor: {@code header} lines (who asks, what they say) come first. */
    DeskTask forVisitor(CitizenId id, List<Component> header) {
        List<Component> all = new java.util.ArrayList<>(header);
        all.addAll(lines);
        DeskTask task = new DeskTask(type, prompt, all, choices, answerAmount, sequence);
        task.visitor = id;
        task.goods = goods;
        return task;
    }

    JobSyncPayload.DeskView view(List<Component> extraLines) {
        List<Component> all = new java.util.ArrayList<>(lines);
        all.addAll(extraLines);
        return new JobSyncPayload.DeskView(type, prompt, all, choices, progress);
    }

    Optional<Component> correctChoice() {
        return sequence.length == 0 ? Optional.empty() : Optional.of(choices.get(sequence[Math.min(progress, sequence.length - 1)]));
    }
}
