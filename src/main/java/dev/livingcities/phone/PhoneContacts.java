package dev.livingcities.phone;

import dev.livingcities.citizen.CitizenId;
import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.dialogue.DialogueService;
import dev.livingcities.family.FamilyService;
import dev.livingcities.family.Household;
import dev.livingcities.lang.LCPhoneLang;
import dev.livingcities.social.Relationship;
import dev.livingcities.social.RelationshipData;
import dev.livingcities.social.SocialService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The Contacts list (Stage 11): emergency services and the taxi, the player's family, citizens they know (from
 * acquaintance up, so the number was exchanged while talking) and every LAN player who ever used a phone in this world.
 * Contact keys: {@code svc:police|ambulance|taxi}, {@code c:<citizen uuid>}, {@code p:<player uuid>}.
 */
public final class PhoneContacts {
    public static final String POLICE = "svc:police";
    public static final String AMBULANCE = "svc:ambulance";
    public static final String TAXI = "svc:taxi";
    public static final int TYPE_SERVICE = 0;
    public static final int TYPE_FAMILY = 1;
    public static final int TYPE_CITIZEN = 2;
    public static final int TYPE_PLAYER = 3;
    private static final int MAX_CITIZENS = 80;

    private PhoneContacts() {
    }

    public static String citizenKey(CitizenId id) {
        return "c:" + id;
    }

    public static String playerKey(UUID id) {
        return "p:" + id;
    }

    @Nullable
    public static CitizenId citizenOf(String key) {
        if (!key.startsWith("c:")) {
            return null;
        }
        try {
            return new CitizenId(UUID.fromString(key.substring(2)));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    public static UUID playerOf(String key) {
        if (!key.startsWith("p:")) {
            return null;
        }
        try {
            return UUID.fromString(key.substring(2));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** A citizen's phone number, derived from their id so it never changes. */
    public static String citizenNumber(CitizenId id) {
        return String.format("555-%04d", Math.floorMod(id.uuid().hashCode(), 10_000));
    }

    /** Whether the player may call or text this citizen: family, or known at least as an acquaintance. */
    public static boolean knows(ServerPlayer player, CitizenRecord record) {
        if (FamilyService.isFamilyOf(player, record) || FamilyService.isFiance(player, record)) {
            return true;
        }
        RelationshipData data = SocialService.data(player.server).existing(player.getUUID(), record.id());
        return data != null && data.level().atLeast(Relationship.ACQUAINTANCE);
    }

    /** The citizen behind a contact key, if the player knows them. */
    @Nullable
    public static CitizenRecord knownCitizen(ServerPlayer player, String key) {
        CitizenId id = citizenOf(key);
        if (id == null) {
            return null;
        }
        CitizenRecord record = CitizenManager.get(player.server, id).orElse(null);
        return record != null && !record.temporary() && !record.passerby() && knows(player, record) ? record : null;
    }

    /** Display name of any contact key for this player. */
    public static Component name(ServerPlayer player, String key) {
        MinecraftServer server = player.server;
        switch (key) {
            case POLICE:
                return Component.translatable(LCPhoneLang.CONTACT_POLICE);
            case AMBULANCE:
                return Component.translatable(LCPhoneLang.CONTACT_AMBULANCE);
            case TAXI:
                return Component.translatable(LCPhoneLang.CONTACT_TAXI);
            default:
                break;
        }
        CitizenId citizen = citizenOf(key);
        if (citizen != null) {
            return CitizenManager.get(server, citizen).map(record -> DialogueService.nameOf(server, record, player))
                    .orElse(Component.translatable(LCPhoneLang.CONTACT_UNKNOWN));
        }
        UUID other = playerOf(key);
        if (other != null) {
            ServerPlayer online = server.getPlayerList().getPlayer(other);
            if (online != null) {
                return Component.literal(online.getGameProfile().getName());
            }
            PhoneProfile profile = PhoneService.existing(server, other);
            return profile != null ? Component.literal(profile.name) : Component.translatable(LCPhoneLang.CONTACT_UNKNOWN);
        }
        return Component.translatable(LCPhoneLang.CONTACT_UNKNOWN);
    }

    /** The contacts list for the phone screen. */
    public static CompoundTag state(ServerPlayer player) {
        MinecraftServer server = player.server;
        PhoneProfile profile = PhoneService.profile(player);
        ListTag list = new ListTag();
        list.add(service(server, POLICE, LCPhoneLang.CONTACT_POLICE, LCPhoneLang.CONTACT_POLICE_SUB, "112"));
        list.add(service(server, AMBULANCE, LCPhoneLang.CONTACT_AMBULANCE, LCPhoneLang.CONTACT_AMBULANCE_SUB, "103"));
        list.add(service(server, TAXI, LCPhoneLang.CONTACT_TAXI, LCPhoneLang.CONTACT_TAXI_SUB, "555-8294"));

        Set<CitizenId> listed = new HashSet<>();
        Household household = FamilyService.existing(server, player.getUUID());
        if (household != null) {
            long day = FamilyService.today(server);
            List<CitizenId> family = new ArrayList<>();
            if (household.fiance() != null) {
                family.add(household.fiance());
            }
            for (Household.Member member : household.members()) {
                family.add(member.id());
            }
            for (CitizenId id : family) {
                CitizenRecord record = CitizenManager.get(server, id).orElse(null);
                if (record == null || listed.contains(id)) {
                    continue;
                }
                Household.Member member = household.member(id);
                if (member != null && member.role() == dev.livingcities.family.FamilyRole.CHILD
                        && FamilyService.ageOf(member, day) < 7) {
                    continue; // too young for a phone
                }
                Component sub = member == null ? Component.translatable(LCPhoneLang.CONTACT_FIANCE)
                        : member.role().component();
                list.add(citizen(player, record, sub, TYPE_FAMILY, true));
                listed.add(id);
            }
        }

        List<Map.Entry<CitizenId, RelationshipData>> known = new ArrayList<>(
                SocialService.data(server).relationshipsOf(player.getUUID()).entrySet());
        known.sort(Comparator.comparingInt((Map.Entry<CitizenId, RelationshipData> e) -> e.getValue().friendship()).reversed());
        int citizens = 0;
        for (Map.Entry<CitizenId, RelationshipData> entry : known) {
            if (citizens >= MAX_CITIZENS) {
                break;
            }
            CitizenId id = entry.getKey();
            RelationshipData data = entry.getValue();
            if (listed.contains(id) || !data.level().atLeast(Relationship.ACQUAINTANCE)
                    || profile.hidden.contains(citizenKey(id))) {
                continue;
            }
            Optional<CitizenRecord> record = CitizenManager.get(server, id);
            if (record.isEmpty() || record.get().temporary() || record.get().passerby()) {
                continue;
            }
            CompoundTag tag = citizen(player, record.get(), data.level().component(), TYPE_CITIZEN, data.level().isRomantic());
            tag.putInt("friendship", data.friendship());
            list.add(tag);
            listed.add(id);
            citizens++;
        }

        Set<UUID> players = new HashSet<>();
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (!other.getUUID().equals(player.getUUID())) {
                players.add(other.getUUID());
            }
        }
        for (PhoneProfile other : PhoneService.data(server).profiles()) {
            if (!other.owner.equals(player.getUUID())) {
                players.add(other.owner);
            }
        }
        for (UUID other : players) {
            if (profile.hidden.contains(playerKey(other))) {
                continue;
            }
            ServerPlayer online = server.getPlayerList().getPlayer(other);
            PhoneProfile otherProfile = PhoneService.existing(server, other);
            CompoundTag tag = new CompoundTag();
            tag.putString("key", playerKey(other));
            PhoneNbt.put(tag, "name", name(player, playerKey(other)), server);
            PhoneNbt.put(tag, "sub", Component.translatable(online != null ? LCPhoneLang.CONTACT_ONLINE : LCPhoneLang.CONTACT_OFFLINE), server);
            tag.putInt("type", TYPE_PLAYER);
            tag.putString("number", otherProfile != null ? otherProfile.number : "");
            tag.putUUID("player", other);
            tag.putBoolean("online", online != null);
            list.add(tag);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("contacts", list);
        tag.putInt("hidden", profile.hidden.size());
        tag.putString("number", profile.number);
        return tag;
    }

    private static CompoundTag service(MinecraftServer server, String key, String name, String sub, String number) {
        CompoundTag tag = new CompoundTag();
        tag.putString("key", key);
        PhoneNbt.put(tag, "name", Component.translatable(name), server);
        PhoneNbt.put(tag, "sub", Component.translatable(sub), server);
        tag.putInt("type", TYPE_SERVICE);
        tag.putString("number", number);
        return tag;
    }

    private static CompoundTag citizen(ServerPlayer player, CitizenRecord record, Component sub, int type, boolean heart) {
        CompoundTag tag = new CompoundTag();
        tag.putString("key", citizenKey(record.id()));
        PhoneNbt.put(tag, "name", DialogueService.nameOf(player.server, record, player), player.server);
        PhoneNbt.put(tag, "sub", sub, player.server);
        tag.putInt("type", type);
        tag.putString("number", citizenNumber(record.id()));
        record.writePortrait(tag);
        tag.putBoolean("heart", heart);
        return tag;
    }
}
