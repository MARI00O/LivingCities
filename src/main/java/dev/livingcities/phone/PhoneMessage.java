package dev.livingcities.phone;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * One text in a phone conversation.
 *
 * @param time     game time it was sent
 * @param outgoing written by the profile owner
 * @param text     what it says (built in the reader's language when it was sent)
 * @param kind     plain text or an actionable message
 * @param data     payload of an actionable message: quest id, {@code x,y,z} of a place, an order id…
 * @param state    0 = open, 1 = accepted, 2 = declined, 3 = expired (only actionable kinds use it)
 */
public record PhoneMessage(long time, boolean outgoing, Component text, Kind kind, String data, int state) {
    public static final int OPEN = 0;
    public static final int ACCEPTED = 1;
    public static final int DECLINED = 2;
    public static final int EXPIRED = 3;

    public enum Kind {
        TEXT,
        /** A citizen asks for help: accepting starts the quest in {@code data}. */
        QUEST,
        /** An invitation to meet at {@code data} ({@code x,y,z,start,end}). */
        INVITE,
        /** A shared location {@code x,y,z}: "Show the way" starts a route. */
        LOCATION,
        /** Money arrived (informational). */
        MONEY;

        public static Kind byOrdinal(int ordinal) {
            Kind[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : TEXT;
        }
    }

    public static PhoneMessage text(long time, boolean outgoing, Component text) {
        return new PhoneMessage(time, outgoing, text, Kind.TEXT, "", OPEN);
    }

    public PhoneMessage withState(int value) {
        return new PhoneMessage(time, outgoing, text, kind, data, value);
    }

    public boolean actionable() {
        return (kind == Kind.QUEST || kind == Kind.INVITE) && state == OPEN && !outgoing;
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("time", time);
        tag.putBoolean("out", outgoing);
        tag.putString("text", Component.Serializer.toJson(text, registries));
        tag.putInt("kind", kind.ordinal());
        if (!data.isEmpty()) {
            tag.putString("data", data);
        }
        tag.putInt("state", state);
        return tag;
    }

    static PhoneMessage load(CompoundTag tag, HolderLookup.Provider registries) {
        Component text = Component.Serializer.fromJson(tag.getString("text"), registries);
        return new PhoneMessage(tag.getLong("time"), tag.getBoolean("out"), text == null ? Component.empty() : text,
                Kind.byOrdinal(tag.getInt("kind")), tag.getString("data"), tag.getInt("state"));
    }
}
