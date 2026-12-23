package dev.livingcities.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Rewards every group member receives: money in cents (to the bank account), reputation in the giver's city,
 * friendship with the giver and items.
 */
public record QuestReward(long money, int reputation, int friendship, List<ItemStack> items) {
    public static final Codec<QuestReward> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.optionalFieldOf("money", 0L).forGetter(QuestReward::money),
            Codec.intRange(0, 1_000).optionalFieldOf("reputation", 0).forGetter(QuestReward::reputation),
            Codec.intRange(0, 100).optionalFieldOf("friendship", 0).forGetter(QuestReward::friendship),
            ItemStack.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(QuestReward::items)
    ).apply(instance, QuestReward::new));

    public QuestReward {
        money = Math.max(0L, money);
        items = List.copyOf(items);
    }
}
