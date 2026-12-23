package dev.livingcities.dialogue;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.economy.CurrencyItem;
import dev.livingcities.registry.LCTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * How a citizen feels about a gift. Tastes come from the item tags {@code livingcities:gifts/*} (datapacks can
 * extend them) and are adjusted by age and personality: children love sweets, thrifty citizens love money,
 * sporty citizens like food, grumpy citizens are hard to please.
 */
public enum GiftTaste {
    LOVED(DialogueContext.GIFT_LOVED),
    LIKED(DialogueContext.GIFT_LIKED),
    NEUTRAL(DialogueContext.GIFT_NEUTRAL),
    DISLIKED(DialogueContext.GIFT_DISLIKED);

    private final DialogueContext context;

    GiftTaste(DialogueContext context) {
        this.context = context;
    }

    public DialogueContext context() {
        return context;
    }

    /** Friendship change from the config. */
    public int friendship() {
        return switch (this) {
            case LOVED -> LCGameplayConfig.SOCIAL.giftLovedFriendship.get();
            case LIKED -> LCGameplayConfig.SOCIAL.giftLikedFriendship.get();
            case NEUTRAL -> LCGameplayConfig.SOCIAL.giftNeutralFriendship.get();
            case DISLIKED -> LCGameplayConfig.SOCIAL.giftDislikedFriendship.get();
        };
    }

    public static GiftTaste of(CitizenRecord record, ItemStack stack) {
        boolean child = record.ageGroup() == AgeGroup.CHILD;
        GiftTaste taste;
        if (child && stack.is(LCTags.Items.GIFTS_CHILD_LOVED)) {
            taste = LOVED;
        } else if (stack.is(LCTags.Items.GIFTS_DISLIKED)) {
            taste = DISLIKED;
        } else if (stack.is(LCTags.Items.GIFTS_LOVED)) {
            taste = LOVED;
        } else if (stack.is(LCTags.Items.GIFTS_LIKED) || stack.getItem() instanceof CurrencyItem) {
            taste = LIKED;
        } else {
            taste = NEUTRAL;
        }
        if (stack.getItem() instanceof CurrencyItem && (record.has(PersonalityTrait.THRIFTY) || record.has(PersonalityTrait.SPENDTHRIFT))) {
            taste = LOVED;
        }
        if (record.has(PersonalityTrait.SPORTY) && taste == NEUTRAL && stack.get(net.minecraft.core.component.DataComponents.FOOD) instanceof FoodProperties) {
            taste = LIKED;
        }
        if (record.has(PersonalityTrait.CURIOUS) && taste == NEUTRAL && (stack.is(Items.BOOK) || stack.is(Items.WRITTEN_BOOK)
                || stack.is(Items.COMPASS) || stack.is(Items.SPYGLASS) || stack.is(Items.CLOCK))) {
            taste = LOVED;
        }
        if (record.has(PersonalityTrait.GRUMPY) && taste == LIKED) {
            taste = NEUTRAL;
        }
        return taste;
    }
}
