package dev.livingcities.dialogue;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * The situation a dialogue line is picked for. Datapack entries name one context each; the dialogue service asks
 * for a line of a context and the entries whose conditions hold compete for it.
 * <p>
 * Line arguments: {@code %1$s} player name, {@code %2$s} citizen name, {@code %3$s}–{@code %5$s} context extras
 * (documented per constant).
 */
public enum DialogueContext implements StringRepresentable {
    /** When the dialogue opens. */
    GREETING,
    /** "Talk". */
    TALK,
    /** Directions found: %3$s place, %4$s distance in blocks, %5$s compass direction. */
    DIRECTIONS_FOUND,
    /** No such place nearby: %3$s place. */
    DIRECTIONS_UNKNOWN,
    /** A shopkeeper asked to trade outside working hours: %3$s opening hour, %4$s closing hour. */
    TRADE_CLOSED,
    /** "Offer help" with a task to offer: %3$s quest title. */
    HELP_OFFER,
    /** "Offer help" without a task. */
    HELP_NONE,
    /** Already asked today. */
    HELP_LIMIT,
    /** The player is already doing a task for this citizen: %3$s quest title. */
    HELP_ALREADY,
    /** Gift reactions: %3$s item name. */
    GIFT_LOVED,
    GIFT_LIKED,
    GIFT_NEUTRAL,
    GIFT_DISLIKED,
    /** Enough gifts for today. */
    GIFT_LIMIT,
    /** "Give a gift" with an empty hand (or an item that cannot be given). */
    GIFT_NONE,
    FLIRT_SUCCESS,
    FLIRT_FAIL,
    /** The citizen is the partner of someone else. */
    FLIRT_TAKEN,
    /** Asked to flirt too often today. */
    FLIRT_LIMIT,
    INVITE_ACCEPT,
    INVITE_DECLINE,
    /** The walk is over (sent as a chat line). */
    INVITE_END,
    PARTNER_YES,
    PARTNER_NO,
    /** %3$s quest title. */
    QUEST_ACCEPTED,
    QUEST_DECLINED,
    /** Task finished at the giver: %3$s quest title. */
    QUEST_COMPLETE,
    /** A delivery handed to its recipient: %3$s the giver's name. */
    DELIVERY_RECEIVED,
    /** Escort reached its destination (chat line). */
    ESCORT_ARRIVED,
    /** The citizen is angry with the player. */
    ANGRY,
    /** The citizen is afraid of the player. */
    AFRAID,
    /** An officer speaks to a player with an unpaid fine: %3$s fine. */
    POLICE_ARREST,
    /** The fine was paid: %3$s amount. */
    POLICE_PAID,
    /** Shown when the dialogue is closed with "Goodbye" (chat line). */
    FAREWELL,
    /** "Ask about a job" but the citizen does not hire. */
    JOB_NONE,
    /** The player already works for this citizen: %3$s job. */
    JOB_ALREADY,
    /** Several positions are open; the player picks one. */
    JOB_CHOOSE,
    /** The player cannot take the job now (job limit, overlapping shift, cooldown): %3$s job. */
    JOB_UNAVAILABLE,
    /** The player lacks reputation or has an unpaid fine: %3$s job. */
    JOB_REQUIREMENTS,
    /** The interview begins: %3$s job. */
    JOB_INTERVIEW_START,
    /** Interview passed, the player is hired: %3$s job. */
    JOB_INTERVIEW_PASS,
    /** Interview failed: %3$s job. */
    JOB_INTERVIEW_FAIL,
    /** A failed interview is retried too early. */
    JOB_INTERVIEW_LIMIT,
    /** A job counselor shows the vacancies (chat line, the Job Center opens). */
    JOB_LISTINGS,
    /** Hired without an interview (experience or friendship): %3$s job. */
    JOB_HIRED_DIRECT,
    /** A real estate agent shows the properties on the market (chat line, the agency screen opens). */
    PROPERTY_LISTINGS,
    /** Stage 10: the partner accepts the proposal. */
    PROPOSAL_YES,
    /** The partner is not in the mood for a proposal. */
    PROPOSAL_NO,
    /** "Propose" without an engagement ring in the main hand. */
    PROPOSAL_NO_RING,
    /** A spouse or child greets the player (instead of {@link #GREETING}). */
    FAMILY_GREETING,
    /** "Talk" with a spouse or child. */
    FAMILY_TALK,
    /** A family member who is hungry (the pantry is empty) greets the player. */
    FAMILY_HUNGRY,
    /** A family member who wants to have fun greets the player. */
    FAMILY_BORED,
    /** A family member who misses the player greets them. */
    FAMILY_LONELY,
    /** A home-cooked meal together. */
    FAMILY_MEAL,
    /** Already ate together today. */
    FAMILY_MEAL_DONE,
    /** No food in the pantry for a meal. */
    FAMILY_NO_FOOD,
    /** Playing with a child. */
    FAMILY_PLAY,
    /** Already played today. */
    FAMILY_PLAY_DONE,
    /** Helping with homework. */
    FAMILY_HOMEWORK,
    /** Homework is done for today. */
    FAMILY_HOMEWORK_DONE,
    /** The owner comes home (chat line). */
    FAMILY_WELCOME,
    /** A friend of the family is recognized (chat line): %3$s name of the host. */
    FAMILY_FRIEND,
    /** An unknown player in the family home (chat line). */
    FAMILY_STRANGER,
    /** A chore done near the owner (chat line). */
    FAMILY_CHORE,
    /** Dinner is cooked (chat line). */
    FAMILY_COOKED,
    /** The fiancé speaks the vows (chat line). */
    WEDDING_VOWS,
    /** The fiancé says yes after the player (chat line). */
    WEDDING_I_DO,
    /** The officiant asks the question: %3$s player, %4$s fiancé. */
    WEDDING_OFFICIANT,
    /** The officiant pronounces the couple married: %3$s player, %4$s spouse. */
    WEDDING_PRONOUNCE,
    /** A guest cheers (chat line). */
    WEDDING_GUEST;

    public static final Codec<DialogueContext> CODEC = StringRepresentable.fromEnum(DialogueContext::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
