package dev.livingcities.phone;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Item data of a smartphone (component {@code livingcities:phone}): the battery charge in tenths of a percent and the
 * case it wears. Everything else (contacts, messages, settings) belongs to the player and is kept by the server.
 *
 * @param charge battery 0–{@value #FULL}
 * @param phoneCase {@link PhoneCase} ordinal, or -1 without a case
 */
public record PhoneState(int charge, int phoneCase) {
    public static final int FULL = 1000;
    public static final PhoneState NEW = new PhoneState(FULL, -1);

    public static final Codec<PhoneState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, FULL).optionalFieldOf("charge", FULL).forGetter(PhoneState::charge),
            Codec.intRange(-1, PhoneCase.values().length - 1).optionalFieldOf("case", -1).forGetter(PhoneState::phoneCase)
    ).apply(instance, PhoneState::new));

    public static final StreamCodec<ByteBuf, PhoneState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PhoneState::charge,
            ByteBufCodecs.VAR_INT, PhoneState::phoneCase,
            PhoneState::new);

    public PhoneState {
        charge = Math.max(0, Math.min(FULL, charge));
        phoneCase = PhoneCase.byOrdinal(phoneCase) == null ? -1 : phoneCase;
    }

    public PhoneState withCharge(int value) {
        return new PhoneState(value, phoneCase);
    }

    public PhoneState withCase(int value) {
        return new PhoneState(charge, value);
    }

    /** Battery in whole percent. */
    public int percent() {
        return (charge + 5) / 10;
    }

    public boolean dead() {
        return charge <= 0;
    }
}
