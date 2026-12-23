package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import dev.livingcities.social.Relationship;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Opens or updates the dialogue screen. Every text is a component built for the receiving player (citizen names
 * in the player's language, lines as translation keys).
 *
 * @param entityId     the citizen entity
 * @param options      bit mask of visible {@link dev.livingcities.dialogue.DialogueOption}s
 * @param questButtons labels of quest actions with this citizen (deliver, hand over…), by index
 * @param offer        a quest the citizen is offering, shown with Accept/Decline
 * @param status       a system message (not spoken by the citizen); empty for none
 * @param interview    a job interview in progress (question and answers), shown instead of the main choices
 */
public record DialogueStatePayload(int entityId, Component name, Component line, Relationship relationship,
                                   int friendship, int romance, int options, List<Component> questButtons,
                                   Optional<QuestOfferView> offer, Component status, boolean statusError,
                                   Component reputation, Optional<InterviewView> interview) implements CustomPacketPayload {
    public static final Type<DialogueStatePayload> TYPE = new Type<>(LivingCities.id("dialogue_state"));

    /** A quest offer as shown in the dialogue screen. */
    public record QuestOfferView(Component title, Component description, Component objective, Component reward) {
        static final StreamCodec<RegistryFriendlyByteBuf, QuestOfferView> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.TRUSTED_STREAM_CODEC, QuestOfferView::title,
                ComponentSerialization.TRUSTED_STREAM_CODEC, QuestOfferView::description,
                ComponentSerialization.TRUSTED_STREAM_CODEC, QuestOfferView::objective,
                ComponentSerialization.TRUSTED_STREAM_CODEC, QuestOfferView::reward,
                QuestOfferView::new);
    }

    /**
     * A job interview step: {@code title} names the position, {@code step} is 1-based of {@code total}. When the
     * position is still to be chosen, the answers are job names and {@code step} is 0.
     */
    public record InterviewView(Component title, Component question, List<Component> answers, int step, int total) {
        static final StreamCodec<RegistryFriendlyByteBuf, InterviewView> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.TRUSTED_STREAM_CODEC, InterviewView::title,
                ComponentSerialization.TRUSTED_STREAM_CODEC, InterviewView::question,
                ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(8)), InterviewView::answers,
                ByteBufCodecs.VAR_INT, InterviewView::step,
                ByteBufCodecs.VAR_INT, InterviewView::total,
                InterviewView::new);
    }

    private static final int MAX_BUTTONS = 16;

    public static final StreamCodec<RegistryFriendlyByteBuf, DialogueStatePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.entityId);
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.name);
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.line);
                Relationship.STREAM_CODEC.encode(buf, p.relationship);
                buf.writeVarInt(p.friendship);
                buf.writeVarInt(p.romance);
                buf.writeVarInt(p.options);
                buf.writeVarInt(p.questButtons.size());
                for (Component label : p.questButtons) {
                    ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, label);
                }
                ByteBufCodecs.optional(QuestOfferView.STREAM_CODEC).encode(buf, p.offer);
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.status);
                buf.writeBoolean(p.statusError);
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.reputation);
                ByteBufCodecs.optional(InterviewView.STREAM_CODEC).encode(buf, p.interview);
            },
            buf -> {
                int entityId = buf.readVarInt();
                Component name = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                Component line = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                Relationship relationship = Relationship.STREAM_CODEC.decode(buf);
                int friendship = buf.readVarInt();
                int romance = buf.readVarInt();
                int options = buf.readVarInt();
                int count = Math.min(buf.readVarInt(), MAX_BUTTONS);
                List<Component> buttons = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    buttons.add(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
                }
                Optional<QuestOfferView> offer = ByteBufCodecs.optional(QuestOfferView.STREAM_CODEC).decode(buf);
                Component status = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                boolean statusError = buf.readBoolean();
                Component reputation = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                Optional<InterviewView> interview = ByteBufCodecs.optional(InterviewView.STREAM_CODEC).decode(buf);
                return new DialogueStatePayload(entityId, name, line, relationship, friendship, romance, options,
                        buttons, offer, status, statusError, reputation, interview);
            });

    public DialogueStatePayload {
        questButtons = List.copyOf(questButtons.subList(0, Math.min(questButtons.size(), MAX_BUTTONS)));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DialogueStatePayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleDialogueState(payload);
    }
}
