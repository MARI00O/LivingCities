package dev.livingcities.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.citizen.CitizenId;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * One accepted quest. A quest belongs to a group: the owner who accepted it and the LAN friends who joined through
 * sharing. Progress is shared by the group; on completion every member is rewarded.
 */
public final class QuestInstance {
    public static final Codec<QuestInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(q -> q.id),
            ResourceLocation.CODEC.fieldOf("quest").forGetter(q -> q.quest),
            CitizenId.CODEC.fieldOf("giver").forGetter(q -> q.giver),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(q -> q.owner),
            UUIDUtil.CODEC.listOf().optionalFieldOf("members", List.of()).forGetter(q -> List.copyOf(q.members)),
            QuestStage.CODEC.optionalFieldOf("stage", QuestStage.ACTIVE).forGetter(q -> q.stage),
            GlobalPos.CODEC.optionalFieldOf("target").forGetter(q -> Optional.ofNullable(q.target)),
            GlobalPos.CODEC.optionalFieldOf("search_center").forGetter(q -> Optional.ofNullable(q.searchCenter)),
            CitizenId.CODEC.optionalFieldOf("recipient").forGetter(q -> Optional.ofNullable(q.recipient)),
            UUIDUtil.CODEC.optionalFieldOf("pet").forGetter(q -> Optional.ofNullable(q.pet)),
            Codec.LONG.optionalFieldOf("started_day", 0L).forGetter(q -> q.startedDay),
            Codec.LONG.optionalFieldOf("deadline_day", 0L).forGetter(q -> q.deadlineDay)
    ).apply(instance, QuestInstance::new));

    private final UUID id;
    private final ResourceLocation quest;
    private final CitizenId giver;
    private final UUID owner;
    private final Set<UUID> members;
    private QuestStage stage;
    /** Pet spawn spot, fix target or escort destination. */
    @Nullable
    private GlobalPos target;
    /** Lost pets: the centre of the search area shown to the players (near, but not exactly at, the pet). */
    @Nullable
    private GlobalPos searchCenter;
    @Nullable
    private CitizenId recipient;
    @Nullable
    private UUID pet;
    private final long startedDay;
    private final long deadlineDay;
    @Nullable
    private SavedData owner_;

    private QuestInstance(UUID id, ResourceLocation quest, CitizenId giver, UUID owner, List<UUID> members, QuestStage stage,
                          Optional<GlobalPos> target, Optional<GlobalPos> searchCenter, Optional<CitizenId> recipient,
                          Optional<UUID> pet, long startedDay, long deadlineDay) {
        this.id = id;
        this.quest = quest;
        this.giver = giver;
        this.owner = owner;
        this.members = new LinkedHashSet<>(members);
        this.members.add(owner);
        this.stage = stage;
        this.target = target.orElse(null);
        this.searchCenter = searchCenter.orElse(null);
        this.recipient = recipient.orElse(null);
        this.pet = pet.orElse(null);
        this.startedDay = startedDay;
        this.deadlineDay = deadlineDay;
    }

    public static QuestInstance create(ResourceLocation quest, CitizenId giver, UUID owner, long startedDay, long deadlineDay) {
        return new QuestInstance(UUID.randomUUID(), quest, giver, owner, List.of(owner), QuestStage.ACTIVE,
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), startedDay, deadlineDay);
    }

    void attach(SavedData data) {
        this.owner_ = data;
    }

    private void changed() {
        if (owner_ != null) {
            owner_.setDirty();
        }
    }

    public UUID id() {
        return id;
    }

    public ResourceLocation quest() {
        return quest;
    }

    public CitizenId giver() {
        return giver;
    }

    public UUID owner() {
        return owner;
    }

    public Set<UUID> members() {
        return Collections.unmodifiableSet(members);
    }

    public boolean isMember(UUID player) {
        return members.contains(player);
    }

    public void addMember(UUID player) {
        if (members.add(player)) {
            changed();
        }
    }

    public void removeMember(UUID player) {
        if (!player.equals(owner) && members.remove(player)) {
            changed();
        }
    }

    public QuestStage stage() {
        return stage;
    }

    public void setStage(QuestStage stage) {
        this.stage = stage;
        changed();
    }

    public Optional<GlobalPos> target() {
        return Optional.ofNullable(target);
    }

    public void setTarget(@Nullable GlobalPos target) {
        this.target = target;
        changed();
    }

    public Optional<GlobalPos> searchCenter() {
        return Optional.ofNullable(searchCenter);
    }

    public void setSearchCenter(@Nullable GlobalPos searchCenter) {
        this.searchCenter = searchCenter;
        changed();
    }

    public Optional<CitizenId> recipient() {
        return Optional.ofNullable(recipient);
    }

    public void setRecipient(@Nullable CitizenId recipient) {
        this.recipient = recipient;
        changed();
    }

    public Optional<UUID> pet() {
        return Optional.ofNullable(pet);
    }

    public void setPet(@Nullable UUID pet) {
        this.pet = pet;
        changed();
    }

    public long startedDay() {
        return startedDay;
    }

    public long deadlineDay() {
        return deadlineDay;
    }
}
