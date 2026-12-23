package dev.livingcities.dialogue;

import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** What the player chose in the dialogue screen (client to server). */
public enum DialogueRequest {
    TALK,
    /** {@code arg} = {@link PlaceKind} ordinal. */
    DIRECTIONS,
    TRADE,
    HELP,
    GIFT,
    FLIRT,
    INVITE,
    STOP_WALK,
    ASK_OUT,
    PAY_FINE,
    ACCEPT_QUEST,
    DECLINE_QUEST,
    /** {@code arg} = index of the quest button. */
    QUEST,
    CLOSE,
    /** Ask a business owner about a job (starts an interview). */
    ASK_JOB,
    /** Ask a job counselor for vacancies (opens the Job Center). */
    JOB_LISTINGS,
    /** {@code arg} = index of the interview answer (or of the position while choosing one). */
    INTERVIEW_ANSWER,
    /** Ask a real estate agent about properties (opens the Real Estate screen). */
    PROPERTY_LISTINGS,
    /** Propose to a partner (the engagement ring must be in the main hand). */
    PROPOSE,
    /** Open the family screen. */
    FAMILY,
    MEAL,
    PLAY,
    HOMEWORK;

    public static final StreamCodec<ByteBuf, DialogueRequest> STREAM_CODEC = LCStreamCodecs.ofEnum(values());
}
