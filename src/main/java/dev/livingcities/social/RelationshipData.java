package dev.livingcities.social;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.config.LCGameplayConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What one citizen remembers about one player: friendship and romance points, an explicit bond (partner/spouse),
 * counters for daily limits, temporary feelings (anger, fear) and free-form memory flags used by dialogue
 * conditions. Stored in {@link SocialSavedData}; mutate only on the server thread.
 */
public final class RelationshipData {
    public static final int MIN_FRIENDSHIP = -100;
    public static final int MAX_FRIENDSHIP = 100;
    public static final int MAX_ROMANCE = 100;
    private static final int MAX_FLAGS = 64;

    public static final Codec<RelationshipData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("friendship", 0).forGetter(d -> d.friendship),
            Codec.INT.optionalFieldOf("romance", 0).forGetter(d -> d.romance),
            Relationship.CODEC.optionalFieldOf("bond").forGetter(d -> Optional.ofNullable(d.bond)),
            Codec.LONG.optionalFieldOf("first_met_day", -1L).forGetter(d -> d.firstMetDay),
            Codec.LONG.optionalFieldOf("last_talk_day", -1L).forGetter(d -> d.lastTalkDay),
            Codec.INT.optionalFieldOf("talks_today", 0).forGetter(d -> d.talksToday),
            Codec.LONG.optionalFieldOf("last_gift_day", -1L).forGetter(d -> d.lastGiftDay),
            Codec.INT.optionalFieldOf("gifts_today", 0).forGetter(d -> d.giftsToday),
            Codec.LONG.optionalFieldOf("last_flirt_day", -1L).forGetter(d -> d.lastFlirtDay),
            Codec.INT.optionalFieldOf("flirts_today", 0).forGetter(d -> d.flirtsToday),
            Codec.LONG.optionalFieldOf("last_help_day", -1L).forGetter(d -> d.lastHelpDay),
            Codec.LONG.optionalFieldOf("angry_until", 0L).forGetter(d -> d.angryUntil),
            Codec.LONG.optionalFieldOf("afraid_until", 0L).forGetter(d -> d.afraidUntil),
            Codec.INT.optionalFieldOf("times_talked", 0).forGetter(d -> d.timesTalked),
            Codec.INT.optionalFieldOf("quests_done", 0).forGetter(d -> d.questsDone),
            Codec.STRING.listOf().optionalFieldOf("flags", List.of()).forGetter(d -> List.copyOf(d.flags))
    ).apply(instance, RelationshipData::new));

    private int friendship;
    private int romance;
    @Nullable
    private Relationship bond;
    private long firstMetDay;
    private long lastTalkDay;
    private int talksToday;
    private long lastGiftDay;
    private int giftsToday;
    private long lastFlirtDay;
    private int flirtsToday;
    private long lastHelpDay;
    private long angryUntil;
    private long afraidUntil;
    private int timesTalked;
    private int questsDone;
    private final Set<String> flags;
    @Nullable
    private SavedData owner;

    public RelationshipData() {
        this(0, 0, Optional.empty(), -1L, -1L, 0, -1L, 0, -1L, 0, -1L, 0L, 0L, 0, 0, List.of());
    }

    private RelationshipData(int friendship, int romance, Optional<Relationship> bond, long firstMetDay, long lastTalkDay,
                             int talksToday, long lastGiftDay, int giftsToday, long lastFlirtDay, int flirtsToday,
                             long lastHelpDay, long angryUntil, long afraidUntil, int timesTalked, int questsDone,
                             List<String> flags) {
        this.friendship = Mth.clamp(friendship, MIN_FRIENDSHIP, MAX_FRIENDSHIP);
        this.romance = Mth.clamp(romance, 0, MAX_ROMANCE);
        this.bond = bond.filter(Relationship::isRomantic).orElse(null);
        this.firstMetDay = firstMetDay;
        this.lastTalkDay = lastTalkDay;
        this.talksToday = talksToday;
        this.lastGiftDay = lastGiftDay;
        this.giftsToday = giftsToday;
        this.lastFlirtDay = lastFlirtDay;
        this.flirtsToday = flirtsToday;
        this.lastHelpDay = lastHelpDay;
        this.angryUntil = angryUntil;
        this.afraidUntil = afraidUntil;
        this.timesTalked = timesTalked;
        this.questsDone = questsDone;
        this.flags = new LinkedHashSet<>(flags);
    }

    void attach(SavedData owner) {
        this.owner = owner;
    }

    private void changed() {
        if (owner != null) {
            owner.setDirty();
        }
    }

    // ------------------------------------------------------------------------------------------------ level

    /** The relationship level: the bond if any, otherwise derived from friendship points and the config thresholds. */
    public Relationship level() {
        if (bond != null) {
            return bond;
        }
        if (friendship >= LCGameplayConfig.SOCIAL.closeFriendThreshold.get()) {
            return Relationship.CLOSE_FRIEND;
        }
        if (friendship >= LCGameplayConfig.SOCIAL.friendThreshold.get()) {
            return Relationship.FRIEND;
        }
        if (friendship >= LCGameplayConfig.SOCIAL.acquaintanceThreshold.get() || timesTalked > 0) {
            return Relationship.ACQUAINTANCE;
        }
        return Relationship.STRANGER;
    }

    @Nullable
    public Relationship bond() {
        return bond;
    }

    /** Sets or clears ({@code null}) the romantic bond; non-romantic values clear it. */
    public void setBond(@Nullable Relationship bond) {
        this.bond = bond != null && bond.isRomantic() ? bond : null;
        changed();
    }

    public int friendship() {
        return friendship;
    }

    public void setFriendship(int value) {
        friendship = Mth.clamp(value, MIN_FRIENDSHIP, MAX_FRIENDSHIP);
        changed();
    }

    public void addFriendship(int delta) {
        setFriendship(friendship + delta);
    }

    public int romance() {
        return romance;
    }

    public void addRomance(int delta) {
        romance = Mth.clamp(romance + delta, 0, MAX_ROMANCE);
        changed();
    }

    // ------------------------------------------------------------------------------------------------ memory

    public long firstMetDay() {
        return firstMetDay;
    }

    public int timesTalked() {
        return timesTalked;
    }

    public int questsDone() {
        return questsDone;
    }

    public void addQuestDone() {
        questsDone++;
        changed();
    }

    /** Records a conversation; returns how many conversations there were today including this one. */
    public int recordTalk(long day) {
        if (firstMetDay < 0) {
            firstMetDay = day;
        }
        if (lastTalkDay != day) {
            lastTalkDay = day;
            talksToday = 0;
        }
        talksToday++;
        timesTalked++;
        changed();
        return talksToday;
    }

    public int giftsToday(long day) {
        return lastGiftDay == day ? giftsToday : 0;
    }

    public void recordGift(long day) {
        if (lastGiftDay != day) {
            lastGiftDay = day;
            giftsToday = 0;
        }
        giftsToday++;
        changed();
    }

    public int flirtsToday(long day) {
        return lastFlirtDay == day ? flirtsToday : 0;
    }

    public void recordFlirt(long day) {
        if (lastFlirtDay != day) {
            lastFlirtDay = day;
            flirtsToday = 0;
        }
        flirtsToday++;
        changed();
    }

    /** Whether the player already asked this citizen for work today. */
    public boolean askedForHelpOn(long day) {
        return lastHelpDay == day;
    }

    public void recordHelpAsked(long day) {
        lastHelpDay = day;
        changed();
    }

    public boolean isAngry(long gameTime) {
        return gameTime < angryUntil;
    }

    public void makeAngry(long untilGameTime) {
        angryUntil = Math.max(angryUntil, untilGameTime);
        changed();
    }

    public void calmDown() {
        angryUntil = 0L;
        changed();
    }

    public boolean isAfraid(long gameTime) {
        return gameTime < afraidUntil;
    }

    public void makeAfraid(long untilGameTime) {
        afraidUntil = Math.max(afraidUntil, untilGameTime);
        changed();
    }

    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }

    public void setFlag(String flag, boolean present) {
        boolean modified = present ? flags.size() < MAX_FLAGS && flags.add(flag) : flags.remove(flag);
        if (modified) {
            changed();
        }
    }
}
