package dev.livingcities.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.dialogue.DialogueCondition;
import dev.livingcities.dialogue.DialogueEnv;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.List;

/**
 * A datapack quest: {@code data/<namespace>/livingcities/quest/<name>.json}.
 * <pre>{@code
 * {
 *   "title": {"translate": "quest.livingcities.lost_cat.title"},
 *   "description": {"translate": "quest.livingcities.lost_cat.description"},
 *   "objective": {"type": "lost_pet", "entity": "minecraft:cat", "pet_name": {...}},
 *   "reward": {"money": 3500, "reputation": 6, "friendship": 10},
 *   "conditions": [{"type": "age", "groups": ["adult", "elder"]}],
 *   "weight": 1.0, "time_limit_days": 2, "cooldown_days": 3
 * }
 * }</pre>
 * Conditions use the dialogue condition types and are checked against the giver and the asking player. A quest
 * is offered only if its objective is possible right now (e.g. another citizen for a delivery, a shop for an
 * escort to the shop).
 */
public record QuestDefinition(Component title, Component description, QuestObjective objective, QuestReward reward,
                              List<DialogueCondition> conditions, float weight, int timeLimitDays, int cooldownDays) {
    public static final Codec<QuestDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ComponentSerialization.CODEC.fieldOf("title").forGetter(QuestDefinition::title),
            ComponentSerialization.CODEC.fieldOf("description").forGetter(QuestDefinition::description),
            QuestObjective.CODEC.fieldOf("objective").forGetter(QuestDefinition::objective),
            QuestReward.CODEC.optionalFieldOf("reward", new QuestReward(0L, 0, 0, List.of())).forGetter(QuestDefinition::reward),
            DialogueCondition.CODEC.listOf().optionalFieldOf("conditions", List.of()).forGetter(QuestDefinition::conditions),
            Codec.floatRange(0.0F, 1000.0F).optionalFieldOf("weight", 1.0F).forGetter(QuestDefinition::weight),
            Codec.intRange(1, 365).optionalFieldOf("time_limit_days", 2).forGetter(QuestDefinition::timeLimitDays),
            Codec.intRange(0, 365).optionalFieldOf("cooldown_days", 2).forGetter(QuestDefinition::cooldownDays)
    ).apply(instance, QuestDefinition::new));

    public QuestDefinition {
        conditions = List.copyOf(conditions);
    }

    public boolean conditionsHold(DialogueEnv env) {
        for (DialogueCondition condition : conditions) {
            if (!condition.test(env)) {
                return false;
            }
        }
        return true;
    }
}
