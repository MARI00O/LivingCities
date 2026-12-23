package dev.livingcities.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Money and items of a finished quest for a group member who was offline; granted at the next login. */
public record PendingReward(ResourceLocation quest, long money, List<ItemStack> items) {
    public static final Codec<PendingReward> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("quest").forGetter(PendingReward::quest),
            Codec.LONG.optionalFieldOf("money", 0L).forGetter(PendingReward::money),
            ItemStack.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(PendingReward::items)
    ).apply(instance, PendingReward::new));
}
