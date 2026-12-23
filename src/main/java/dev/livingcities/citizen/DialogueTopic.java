package dev.livingcities.citizen;

import dev.livingcities.LivingCities;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Groups of citizen chat lines. Each topic has {@link #lines()} translations with the keys
 * {@code dialogue.livingcities.<topic>.<index>}; data generation checks that all of them exist.
 */
public enum DialogueTopic {
    HELLO(4),
    WORKING(3),
    SHOPKEEPER(3),
    COMMUTING(2),
    LUNCH(3),
    SHOPPING(3),
    BANKING(2),
    WALKING(3),
    RESTING(3),
    GOING_HOME(2),
    AT_HOME(2),
    NIGHT(2),
    CHILD(4),
    ELDER(3),
    MOOD_BAD(3),
    MOOD_GREAT(3),
    SHY(2),
    GRUMPY(2),
    CHEERFUL(2),
    CURIOUS(2),
    WEEKEND(2);

    private final int lines;

    DialogueTopic(int lines) {
        this.lines = lines;
    }

    public int lines() {
        return lines;
    }

    public String key(int index) {
        return "dialogue." + LivingCities.MOD_ID + "." + name().toLowerCase(Locale.ROOT) + "." + index;
    }

    /** All translation keys of all topics. */
    public static List<String> allKeys() {
        List<String> keys = new ArrayList<>();
        for (DialogueTopic topic : values()) {
            for (int i = 0; i < topic.lines; i++) {
                keys.add(topic.key(i));
            }
        }
        return keys;
    }
}
