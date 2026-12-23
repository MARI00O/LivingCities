package dev.livingcities.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Items a quest asks for: {@code {"ingredient": {"item": "minecraft:bread"}, "count": 6}} (tags work as well:
 * {@code {"tag": "minecraft:logs"}}).
 */
public record ItemRequirement(Ingredient ingredient, int count) {
    public static final Codec<ItemRequirement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ItemRequirement::ingredient),
            Codec.intRange(1, 1_000).optionalFieldOf("count", 1).forGetter(ItemRequirement::count)
    ).apply(instance, ItemRequirement::new));

    /** A stack that represents the requirement in texts. */
    public ItemStack display() {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? new ItemStack(Items.BARRIER) : items[0];
    }

    /** "6 × Bread". */
    public Component text() {
        return Component.translatable(dev.livingcities.lang.LCLang.QUEST_ITEM_COUNT, count, display().getHoverName());
    }

    /** Matching items in the inventory (main, armor and offhand). */
    public int countIn(Inventory inventory) {
        int found = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                found += stack.getCount();
            }
        }
        return found;
    }

    /** Removes {@link #count()} matching items; call only after {@link #countIn} confirmed enough. */
    public void takeFrom(Inventory inventory) {
        int left = count;
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
        inventory.setChanged();
    }
}
