package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import dev.livingcities.quest.QuestStage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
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
import java.util.UUID;

/**
 * The player's quest log: active quests, open invitations, the tracked quest, the player's reputation in the city
 * they are in and their unpaid fine. Sent when something changes and regularly while quests with moving targets
 * are active.
 */
public record QuestSyncPayload(List<QuestView> quests, List<InviteView> invites, Optional<UUID> tracked,
                               int reputation, Component reputationText, long fine) implements CustomPacketPayload {
    public static final Type<QuestSyncPayload> TYPE = new Type<>(LivingCities.id("quest_sync"));
    private static final int MAX_ENTRIES = 64;

    /**
     * One active quest.
     *
     * @param target marker position in the player's dimension, if any
     * @param radius search-area radius around the target (0 = exact spot)
     */
    public record QuestView(UUID id, Component title, Component description, Component objective, Component giver,
                            QuestStage stage, int daysLeft, Optional<BlockPos> target, int radius,
                            List<String> members, boolean owner, Component reward) {
        static final StreamCodec<RegistryFriendlyByteBuf, QuestView> STREAM_CODEC = StreamCodec.of(
                (buf, v) -> {
                    UUIDUtil.STREAM_CODEC.encode(buf, v.id);
                    ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, v.title);
                    ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, v.description);
                    ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, v.objective);
                    ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, v.giver);
                    QuestStage.STREAM_CODEC.encode(buf, v.stage);
                    buf.writeVarInt(v.daysLeft);
                    ByteBufCodecs.optional(BlockPos.STREAM_CODEC).encode(buf, v.target);
                    buf.writeVarInt(v.radius);
                    buf.writeVarInt(v.members.size());
                    v.members.forEach(buf::writeUtf);
                    buf.writeBoolean(v.owner);
                    ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, v.reward);
                },
                buf -> {
                    UUID id = UUIDUtil.STREAM_CODEC.decode(buf);
                    Component title = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                    Component description = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                    Component objective = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                    Component giver = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                    QuestStage stage = QuestStage.STREAM_CODEC.decode(buf);
                    int daysLeft = buf.readVarInt();
                    Optional<BlockPos> target = ByteBufCodecs.optional(BlockPos.STREAM_CODEC).decode(buf);
                    int radius = buf.readVarInt();
                    int count = Math.min(buf.readVarInt(), 16);
                    List<String> members = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        members.add(buf.readUtf(64));
                    }
                    boolean owner = buf.readBoolean();
                    Component reward = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                    return new QuestView(id, title, description, objective, giver, stage, daysLeft, target, radius,
                            members, owner, reward);
                });
    }

    /** An invitation to join a friend's quest. */
    public record InviteView(UUID id, Component title, String from) {
        static final StreamCodec<RegistryFriendlyByteBuf, InviteView> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, InviteView::id,
                ComponentSerialization.TRUSTED_STREAM_CODEC, InviteView::title,
                ByteBufCodecs.stringUtf8(64), InviteView::from,
                InviteView::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, QuestSyncPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.quests.size());
                p.quests.forEach(q -> QuestView.STREAM_CODEC.encode(buf, q));
                buf.writeVarInt(p.invites.size());
                p.invites.forEach(i -> InviteView.STREAM_CODEC.encode(buf, i));
                ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC).encode(buf, p.tracked);
                buf.writeVarInt(p.reputation);
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, p.reputationText);
                buf.writeVarLong(p.fine);
            },
            buf -> {
                int questCount = Math.min(buf.readVarInt(), MAX_ENTRIES);
                List<QuestView> quests = new ArrayList<>(questCount);
                for (int i = 0; i < questCount; i++) {
                    quests.add(QuestView.STREAM_CODEC.decode(buf));
                }
                int inviteCount = Math.min(buf.readVarInt(), MAX_ENTRIES);
                List<InviteView> invites = new ArrayList<>(inviteCount);
                for (int i = 0; i < inviteCount; i++) {
                    invites.add(InviteView.STREAM_CODEC.decode(buf));
                }
                Optional<UUID> tracked = ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC).decode(buf);
                int reputation = buf.readVarInt();
                Component reputationText = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
                long fine = buf.readVarLong();
                return new QuestSyncPayload(quests, invites, tracked, reputation, reputationText, fine);
            });

    public QuestSyncPayload {
        quests = List.copyOf(quests.subList(0, Math.min(quests.size(), MAX_ENTRIES)));
        invites = List.copyOf(invites.subList(0, Math.min(invites.size(), MAX_ENTRIES)));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(QuestSyncPayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleQuestSync(payload);
    }
}
