package dev.livingcities.dialogue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * One group of interchangeable lines for a {@link DialogueContext}:
 * <pre>{@code
 * {
 *   "context": "talk", "priority": 1, "weight": 2.0,
 *   "conditions": [{"type": "traits", "any": ["grumpy"]}],
 *   "lines": ["dialogue.livingcities.talk.grumpy.0", "dialogue.livingcities.talk.grumpy.1"],
 *   "effects": [{"type": "set_flag", "flag": "heard_complaints"}]
 * }
 * }</pre>
 * Among the entries whose conditions hold, only those with the highest {@code priority} compete; one of them is
 * chosen by {@code weight}, then one of its lines at random. Lines are translation keys.
 */
public record DialogueEntry(DialogueContext context, int priority, float weight, List<DialogueCondition> conditions,
                            List<String> lines, List<DialogueEffect> effects) {
    public static final Codec<DialogueEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DialogueContext.CODEC.fieldOf("context").forGetter(DialogueEntry::context),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(DialogueEntry::priority),
            Codec.floatRange(0.0F, 1000.0F).optionalFieldOf("weight", 1.0F).forGetter(DialogueEntry::weight),
            DialogueCondition.CODEC.listOf().optionalFieldOf("conditions", List.of()).forGetter(DialogueEntry::conditions),
            ExtraCodecs.nonEmptyList(ExtraCodecs.NON_EMPTY_STRING.listOf()).fieldOf("lines").forGetter(DialogueEntry::lines),
            DialogueEffect.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(DialogueEntry::effects)
    ).apply(instance, DialogueEntry::new));

    public DialogueEntry {
        conditions = List.copyOf(conditions);
        lines = List.copyOf(lines);
        effects = List.copyOf(effects);
    }

    public boolean matches(DialogueEnv env) {
        for (DialogueCondition condition : conditions) {
            if (!condition.test(env)) {
                return false;
            }
        }
        return true;
    }
}
