package dev.livingcities.dialogue;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.Translatable;

import java.util.Locale;

/** Main buttons of the dialogue screen. The server sends a bit mask of the visible ones. */
public enum DialogueOption implements Translatable {
    TALK(DialogueRequest.TALK),
    DIRECTIONS(DialogueRequest.DIRECTIONS),
    TRADE(DialogueRequest.TRADE),
    HELP(DialogueRequest.HELP),
    GIFT(DialogueRequest.GIFT),
    FLIRT(DialogueRequest.FLIRT),
    INVITE(DialogueRequest.INVITE),
    STOP_WALK(DialogueRequest.STOP_WALK),
    ASK_OUT(DialogueRequest.ASK_OUT),
    PAY_FINE(DialogueRequest.PAY_FINE),
    ASK_JOB(DialogueRequest.ASK_JOB),
    JOB_LISTINGS(DialogueRequest.JOB_LISTINGS),
    PROPERTY_LISTINGS(DialogueRequest.PROPERTY_LISTINGS),
    /** Stage 10: propose to a partner with an engagement ring. */
    PROPOSE(DialogueRequest.PROPOSE),
    /** Opens the family screen (family members only). */
    FAMILY(DialogueRequest.FAMILY),
    /** A home-cooked meal with an adult family member. */
    MEAL(DialogueRequest.MEAL),
    /** Play with a family child. */
    PLAY(DialogueRequest.PLAY),
    /** Help a schoolchild of the family with homework. */
    HOMEWORK(DialogueRequest.HOMEWORK);

    private final DialogueRequest request;

    DialogueOption(DialogueRequest request) {
        this.request = request;
    }

    public DialogueRequest request() {
        return request;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public boolean in(int mask) {
        return (mask & bit()) != 0;
    }

    @Override
    public String translationKey() {
        return "gui." + LivingCities.MOD_ID + ".dialogue.option." + name().toLowerCase(Locale.ROOT);
    }
}
