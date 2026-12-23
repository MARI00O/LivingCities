package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything the family screen shows. Names are resolved in the viewer's language, money is in cents.
 *
 * @param open         whether the client should open the screen if it is not open yet
 * @param home         label of the family home, empty without one
 * @param fiance       name of the fiancé, empty when not engaged
 * @param weddingPhase {@code WeddingCeremony.Phase} ordinal of the player's running wedding, or -1
 * @param babyDays     days until the baby arrives, or -1
 * @param babyBlocker  why no baby is possible now (empty = possible)
 * @param childBlocker why no child can be adopted now (empty = possible)
 */
public record FamilyStatePayload(boolean open, String ownerName, Component home, String homeId, List<Home> homes,
                                 int pantry, int maxPantry, int dailyFood, long groceryPrice, boolean autoGroceries,
                                 boolean chores, List<Member> members, Component fiance, int weddingPhase, long weddingCost,
                                 List<String> players, List<String> invited, List<Invitation> invitations, int babyDays,
                                 Component babyBlocker, Component childBlocker, List<Candidate> candidates, long adoptionFee,
                                 int maxChildren, List<Friend> friends) implements CustomPacketPayload {
    public static final Type<FamilyStatePayload> TYPE = new Type<>(LivingCities.id("family_state"));

    public record Home(String id, Component label) {
    }

    /**
     * A spouse or child. {@code role} is a {@code FamilyRole} ordinal, {@code gender} a {@code Gender} ordinal,
     * {@code entityId} the loaded entity (for the portrait) or -1.
     */
    public record Member(int entityId, Component name, int role, int age, int gender, int food, int fun, int attention,
                         int mood, Component activity, boolean adopted, boolean school, long appearance) {
    }

    public record Candidate(Component name, int gender, int age, long appearance) {
    }

    /** A running wedding the viewer is invited to. */
    public record Invitation(String owner, String ownerName, int phase) {
    }

    /** A player the family knows; {@code visitDays} is how many more days they may come in, or -1. */
    public record Friend(String uuid, String name, boolean online, int visitDays) {
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, FamilyStatePayload> STREAM_CODEC =
            StreamCodec.of(FamilyStatePayload::write, FamilyStatePayload::read);

    private static final int MAX_LIST = 128;

    private static void component(RegistryFriendlyByteBuf buf, Component component) {
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, component);
    }

    private static Component component(RegistryFriendlyByteBuf buf) {
        return ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf);
    }

    private static void strings(RegistryFriendlyByteBuf buf, List<String> list) {
        buf.writeVarInt(list.size());
        list.forEach(buf::writeUtf);
    }

    private static List<String> strings(RegistryFriendlyByteBuf buf) {
        int size = count(buf);
        List<String> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(buf.readUtf());
        }
        return list;
    }

    private static int count(RegistryFriendlyByteBuf buf) {
        int size = buf.readVarInt();
        if (size < 0 || size > MAX_LIST) {
            throw new IllegalArgumentException("Family list too long: " + size);
        }
        return size;
    }

    private static void write(RegistryFriendlyByteBuf buf, FamilyStatePayload p) {
        buf.writeBoolean(p.open);
        buf.writeUtf(p.ownerName);
        component(buf, p.home);
        buf.writeUtf(p.homeId);
        buf.writeVarInt(p.homes.size());
        for (Home home : p.homes) {
            buf.writeUtf(home.id);
            component(buf, home.label);
        }
        buf.writeVarInt(p.pantry);
        buf.writeVarInt(p.maxPantry);
        buf.writeVarInt(p.dailyFood);
        buf.writeVarLong(p.groceryPrice);
        buf.writeBoolean(p.autoGroceries);
        buf.writeBoolean(p.chores);
        buf.writeVarInt(p.members.size());
        for (Member m : p.members) {
            buf.writeInt(m.entityId);
            component(buf, m.name);
            buf.writeVarInt(m.role);
            buf.writeVarInt(m.age);
            buf.writeVarInt(m.gender);
            buf.writeVarInt(m.food);
            buf.writeVarInt(m.fun);
            buf.writeVarInt(m.attention);
            buf.writeVarInt(m.mood);
            component(buf, m.activity);
            buf.writeBoolean(m.adopted);
            buf.writeBoolean(m.school);
            buf.writeLong(m.appearance);
        }
        component(buf, p.fiance);
        buf.writeInt(p.weddingPhase);
        buf.writeVarLong(p.weddingCost);
        strings(buf, p.players);
        strings(buf, p.invited);
        buf.writeVarInt(p.invitations.size());
        for (Invitation invite : p.invitations) {
            buf.writeUtf(invite.owner);
            buf.writeUtf(invite.ownerName);
            buf.writeVarInt(invite.phase);
        }
        buf.writeInt(p.babyDays);
        component(buf, p.babyBlocker);
        component(buf, p.childBlocker);
        buf.writeVarInt(p.candidates.size());
        for (Candidate c : p.candidates) {
            component(buf, c.name);
            buf.writeVarInt(c.gender);
            buf.writeVarInt(c.age);
            buf.writeLong(c.appearance);
        }
        buf.writeVarLong(p.adoptionFee);
        buf.writeVarInt(p.maxChildren);
        buf.writeVarInt(p.friends.size());
        for (Friend f : p.friends) {
            buf.writeUtf(f.uuid);
            buf.writeUtf(f.name);
            buf.writeBoolean(f.online);
            buf.writeInt(f.visitDays);
        }
    }

    private static FamilyStatePayload read(RegistryFriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        String ownerName = buf.readUtf();
        Component home = component(buf);
        String homeId = buf.readUtf();
        int homeCount = count(buf);
        List<Home> homes = new ArrayList<>(homeCount);
        for (int i = 0; i < homeCount; i++) {
            homes.add(new Home(buf.readUtf(), component(buf)));
        }
        int pantry = buf.readVarInt();
        int maxPantry = buf.readVarInt();
        int dailyFood = buf.readVarInt();
        long groceryPrice = buf.readVarLong();
        boolean autoGroceries = buf.readBoolean();
        boolean chores = buf.readBoolean();
        int memberCount = count(buf);
        List<Member> members = new ArrayList<>(memberCount);
        for (int i = 0; i < memberCount; i++) {
            members.add(new Member(buf.readInt(), component(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), component(buf), buf.readBoolean(),
                    buf.readBoolean(), buf.readLong()));
        }
        Component fiance = component(buf);
        int weddingPhase = buf.readInt();
        long weddingCost = buf.readVarLong();
        List<String> players = strings(buf);
        List<String> invited = strings(buf);
        int inviteCount = count(buf);
        List<Invitation> invitations = new ArrayList<>(inviteCount);
        for (int i = 0; i < inviteCount; i++) {
            invitations.add(new Invitation(buf.readUtf(), buf.readUtf(), buf.readVarInt()));
        }
        int babyDays = buf.readInt();
        Component babyBlocker = component(buf);
        Component childBlocker = component(buf);
        int candidateCount = count(buf);
        List<Candidate> candidates = new ArrayList<>(candidateCount);
        for (int i = 0; i < candidateCount; i++) {
            candidates.add(new Candidate(component(buf), buf.readVarInt(), buf.readVarInt(), buf.readLong()));
        }
        long adoptionFee = buf.readVarLong();
        int maxChildren = buf.readVarInt();
        int friendCount = count(buf);
        List<Friend> friends = new ArrayList<>(friendCount);
        for (int i = 0; i < friendCount; i++) {
            friends.add(new Friend(buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readInt()));
        }
        return new FamilyStatePayload(open, ownerName, home, homeId, homes, pantry, maxPantry, dailyFood, groceryPrice,
                autoGroceries, chores, members, fiance, weddingPhase, weddingCost, players, invited, invitations, babyDays,
                babyBlocker, childBlocker, candidates, adoptionFee, maxChildren, friends);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FamilyStatePayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleFamilyState(payload);
    }
}
