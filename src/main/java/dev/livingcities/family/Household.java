package dev.livingcities.family;

import dev.livingcities.citizen.CitizenAppearance;
import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.Gender;
import dev.livingcities.citizen.name.CitizenName;
import dev.livingcities.property.PropertyId;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The family of one player: the spouse (or fiancé before the wedding), the children, the home they live in, the
 * pantry, the needs of every member and the friends of the player the family knows. Saved in
 * {@link FamilySavedData}; change it only on the server thread through {@link FamilyService}.
 */
public final class Household {
    /** One spouse or child. */
    public static final class Member {
        final CitizenId id;
        FamilyRole role;
        long joinedDay;
        boolean adopted;
        /** Virtual day of birth: the age is {@code (today - birthDay) / daysPerYear} (children only). */
        long birthDay;
        final EnumMap<FamilyNeed, Integer> needs = new EnumMap<>(FamilyNeed.class);
        long lastTalkDay = -1L;
        long lastPlayDay = -1L;
        long lastHomeworkDay = -1L;
        long lastMealDay = -1L;

        Member(CitizenId id, FamilyRole role, long joinedDay) {
            this.id = id;
            this.role = role;
            this.joinedDay = joinedDay;
            for (FamilyNeed need : FamilyNeed.values()) {
                needs.put(need, FamilyNeed.MAX);
            }
        }

        public CitizenId id() {
            return id;
        }

        public FamilyRole role() {
            return role;
        }

        public long joinedDay() {
            return joinedDay;
        }

        public boolean adopted() {
            return adopted;
        }

        public long birthDay() {
            return birthDay;
        }

        public int need(FamilyNeed need) {
            return needs.getOrDefault(need, FamilyNeed.MAX);
        }

        public void setNeed(FamilyNeed need, int value) {
            needs.put(need, Mth.clamp(value, 0, FamilyNeed.MAX));
        }

        public void addNeed(FamilyNeed need, int delta) {
            setNeed(need, need(need) + delta);
        }

        /** The lowest need (the one the member talks about). */
        public FamilyNeed lowest() {
            FamilyNeed lowest = FamilyNeed.FOOD;
            for (FamilyNeed need : FamilyNeed.values()) {
                if (need(need) < need(lowest)) {
                    lowest = need;
                }
            }
            return lowest;
        }

        public int average() {
            int sum = 0;
            for (FamilyNeed need : FamilyNeed.values()) {
                sum += need(need);
            }
            return sum / FamilyNeed.values().length;
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", id.uuid());
            tag.putString("role", role.name());
            tag.putLong("joined", joinedDay);
            tag.putBoolean("adopted", adopted);
            tag.putLong("birth", birthDay);
            for (FamilyNeed need : FamilyNeed.values()) {
                tag.putInt("need_" + need.name().toLowerCase(java.util.Locale.ROOT), need(need));
            }
            tag.putLong("talk", lastTalkDay);
            tag.putLong("play", lastPlayDay);
            tag.putLong("homework", lastHomeworkDay);
            tag.putLong("meal", lastMealDay);
            return tag;
        }

        static Member load(CompoundTag tag) {
            FamilyRole role;
            try {
                role = FamilyRole.valueOf(tag.getString("role"));
            } catch (IllegalArgumentException e) {
                role = FamilyRole.CHILD;
            }
            Member member = new Member(new CitizenId(tag.getUUID("id")), role, tag.getLong("joined"));
            member.adopted = tag.getBoolean("adopted");
            member.birthDay = tag.getLong("birth");
            for (FamilyNeed need : FamilyNeed.values()) {
                String key = "need_" + need.name().toLowerCase(java.util.Locale.ROOT);
                member.setNeed(need, tag.contains(key) ? tag.getInt(key) : FamilyNeed.MAX);
            }
            member.lastTalkDay = tag.contains("talk") ? tag.getLong("talk") : -1L;
            member.lastPlayDay = tag.contains("play") ? tag.getLong("play") : -1L;
            member.lastHomeworkDay = tag.contains("homework") ? tag.getLong("homework") : -1L;
            member.lastMealDay = tag.contains("meal") ? tag.getLong("meal") : -1L;
            return member;
        }
    }

    /** A child waiting at the adoption agency (not a citizen yet). */
    public record Candidate(CitizenName name, Gender gender, int age, long appearance) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("name", name.pack());
            tag.putString("gender", gender.getSerializedName());
            tag.putInt("age", age);
            tag.putLong("look", appearance);
            return tag;
        }

        static Candidate load(CompoundTag tag) {
            Gender gender = "female".equals(tag.getString("gender")) ? Gender.FEMALE : Gender.MALE;
            return new Candidate(CitizenName.unpack(tag.getInt("name")), gender, tag.getInt("age"), tag.getLong("look"));
        }

        public CitizenAppearance look() {
            return CitizenAppearance.unpack(appearance);
        }
    }

    final UUID owner;
    String ownerName;
    @Nullable
    CitizenId spouse;
    long weddingDay = -1L;
    @Nullable
    CitizenId fiance;
    long engagedDay = -1L;
    @Nullable
    PropertyId home;
    final Map<CitizenId, Member> members = new LinkedHashMap<>();
    int pantry;
    boolean autoGroceries = true;
    boolean chores = true;
    long babyDueDay = -1L;
    long lastProcessedDay = -1L;
    long lastGroceryDay = -1L;
    long cookedDay = -1L;
    /** Index into {@link CitizenAppearance#SKIN_TONES} sampled from the player's skin, or -1. */
    int playerSkin = -1;
    /** Index into {@link CitizenAppearance#HAIR_COLORS} sampled from the player's skin, or -1. */
    int playerHair = -1;
    /** Players the family knows (name kept for greetings while they are offline). */
    final Map<UUID, String> friends = new LinkedHashMap<>();
    /** Invited friends and the last day they may come in. */
    final Map<UUID, Long> visitors = new LinkedHashMap<>();
    final List<Candidate> candidates = new ArrayList<>();
    long candidatesDay = -1L;

    Household(UUID owner, String ownerName) {
        this.owner = owner;
        this.ownerName = ownerName;
    }

    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    @Nullable
    public CitizenId spouse() {
        return spouse;
    }

    @Nullable
    public CitizenId fiance() {
        return fiance;
    }

    public long weddingDay() {
        return weddingDay;
    }

    @Nullable
    public PropertyId home() {
        return home;
    }

    public int pantry() {
        return pantry;
    }

    public boolean autoGroceries() {
        return autoGroceries;
    }

    public boolean chores() {
        return chores;
    }

    public long babyDueDay() {
        return babyDueDay;
    }

    public Map<UUID, String> friends() {
        return java.util.Collections.unmodifiableMap(friends);
    }

    public List<Candidate> candidates() {
        return java.util.Collections.unmodifiableList(candidates);
    }

    @Nullable
    public Member member(CitizenId id) {
        return members.get(id);
    }

    public List<Member> members() {
        return List.copyOf(members.values());
    }

    public List<Member> children() {
        List<Member> children = new ArrayList<>();
        for (Member member : members.values()) {
            if (member.role == FamilyRole.CHILD) {
                children.add(member);
            }
        }
        return children;
    }

    /** Whether nothing is left worth saving. */
    boolean isEmpty() {
        return spouse == null && fiance == null && members.isEmpty() && friends.isEmpty() && home == null
                && babyDueDay < 0 && pantry == 0;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("owner", owner);
        tag.putString("owner_name", ownerName);
        if (spouse != null) {
            tag.putUUID("spouse", spouse.uuid());
        }
        tag.putLong("wedding_day", weddingDay);
        if (fiance != null) {
            tag.putUUID("fiance", fiance.uuid());
        }
        tag.putLong("engaged_day", engagedDay);
        if (home != null) {
            tag.putString("home", home.toString());
        }
        ListTag memberList = new ListTag();
        members.values().forEach(member -> memberList.add(member.save()));
        tag.put("members", memberList);
        tag.putInt("pantry", pantry);
        tag.putBoolean("auto_groceries", autoGroceries);
        tag.putBoolean("chores", chores);
        tag.putLong("baby_due", babyDueDay);
        tag.putLong("processed_day", lastProcessedDay);
        tag.putLong("grocery_day", lastGroceryDay);
        tag.putLong("cooked_day", cookedDay);
        tag.putInt("player_skin", playerSkin);
        tag.putInt("player_hair", playerHair);
        ListTag friendList = new ListTag();
        friends.forEach((uuid, name) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putString("name", name);
            Long until = visitors.get(uuid);
            if (until != null) {
                entry.putLong("visit_until", until);
            }
            friendList.add(entry);
        });
        tag.put("friends", friendList);
        ListTag candidateList = new ListTag();
        candidates.forEach(candidate -> candidateList.add(candidate.save()));
        tag.put("candidates", candidateList);
        tag.putLong("candidates_day", candidatesDay);
        return tag;
    }

    static Household load(CompoundTag tag) {
        Household household = new Household(tag.getUUID("owner"), tag.getString("owner_name"));
        household.spouse = tag.hasUUID("spouse") ? new CitizenId(tag.getUUID("spouse")) : null;
        household.weddingDay = tag.contains("wedding_day") ? tag.getLong("wedding_day") : -1L;
        household.fiance = tag.hasUUID("fiance") ? new CitizenId(tag.getUUID("fiance")) : null;
        household.engagedDay = tag.contains("engaged_day") ? tag.getLong("engaged_day") : -1L;
        household.home = tag.contains("home") ? PropertyId.parse(tag.getString("home")) : null;
        for (Tag entry : tag.getList("members", Tag.TAG_COMPOUND)) {
            Member member = Member.load((CompoundTag) entry);
            household.members.put(member.id, member);
        }
        household.pantry = Math.max(0, tag.getInt("pantry"));
        household.autoGroceries = !tag.contains("auto_groceries") || tag.getBoolean("auto_groceries");
        household.chores = !tag.contains("chores") || tag.getBoolean("chores");
        household.babyDueDay = tag.contains("baby_due") ? tag.getLong("baby_due") : -1L;
        household.lastProcessedDay = tag.contains("processed_day") ? tag.getLong("processed_day") : -1L;
        household.lastGroceryDay = tag.contains("grocery_day") ? tag.getLong("grocery_day") : -1L;
        household.cookedDay = tag.contains("cooked_day") ? tag.getLong("cooked_day") : -1L;
        household.playerSkin = tag.contains("player_skin") ? tag.getInt("player_skin") : -1;
        household.playerHair = tag.contains("player_hair") ? tag.getInt("player_hair") : -1;
        for (Tag entry : tag.getList("friends", Tag.TAG_COMPOUND)) {
            CompoundTag friend = (CompoundTag) entry;
            UUID uuid = friend.getUUID("uuid");
            household.friends.put(uuid, friend.getString("name"));
            if (friend.contains("visit_until")) {
                household.visitors.put(uuid, friend.getLong("visit_until"));
            }
        }
        for (Tag entry : tag.getList("candidates", Tag.TAG_COMPOUND)) {
            household.candidates.add(Candidate.load((CompoundTag) entry));
        }
        household.candidatesDay = tag.contains("candidates_day") ? tag.getLong("candidates_day") : -1L;
        return household;
    }
}
