package dev.livingcities.dialogue;

import dev.livingcities.registry.LCDatapackRegistries;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Picks lines from the loaded dialogue sets. Server side. */
public final class DialogueLibrary {
    /** Shown when no datapack entry matches (e.g. all dialogue files were removed). */
    public static final String FALLBACK_LINE = "dialogue.livingcities.fallback";

    private DialogueLibrary() {
    }

    /** A chosen line key and the entry it came from. */
    public record Choice(String key, DialogueEntry entry) {
    }

    public static Optional<Choice> pick(DialogueContext context, DialogueEnv env) {
        Optional<Registry<DialogueSet>> registry = env.level().registryAccess().registry(LCDatapackRegistries.DIALOGUE);
        if (registry.isEmpty()) {
            return Optional.empty();
        }
        List<DialogueEntry> best = new ArrayList<>();
        int bestPriority = Integer.MIN_VALUE;
        for (DialogueSet set : registry.get()) {
            for (DialogueEntry entry : set.entries()) {
                if (entry.context() != context || entry.weight() <= 0.0F || entry.priority() < bestPriority || !entry.matches(env)) {
                    continue;
                }
                if (entry.priority() > bestPriority) {
                    best.clear();
                    bestPriority = entry.priority();
                }
                best.add(entry);
            }
        }
        if (best.isEmpty()) {
            return Optional.empty();
        }
        float total = 0.0F;
        for (DialogueEntry entry : best) {
            total += entry.weight();
        }
        float roll = env.random().nextFloat() * total;
        DialogueEntry chosen = best.get(best.size() - 1);
        for (DialogueEntry entry : best) {
            roll -= entry.weight();
            if (roll < 0.0F) {
                chosen = entry;
                break;
            }
        }
        String key = chosen.lines().get(env.random().nextInt(chosen.lines().size()));
        return Optional.of(new Choice(key, chosen));
    }

    /**
     * Picks a line, applies its effects and returns it as a translatable component with the standard arguments
     * (player name, citizen name, extras).
     */
    public static Component say(DialogueContext context, DialogueEnv env, Component citizenName, Object... extras) {
        Optional<Choice> choice = pick(context, env);
        choice.ifPresent(c -> c.entry().effects().forEach(effect -> effect.apply(env)));
        String key = choice.map(Choice::key).orElse(FALLBACK_LINE);
        Object[] args = new Object[2 + Math.max(3, extras.length)];
        args[0] = env.player().getDisplayName();
        args[1] = citizenName;
        for (int i = 0; i < args.length - 2; i++) {
            args[2 + i] = i < extras.length ? extras[i] : "";
        }
        return Component.translatable(key, args);
    }
}
