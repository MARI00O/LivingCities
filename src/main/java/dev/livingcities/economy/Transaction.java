package dev.livingcities.economy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One entry of the bank history.
 *
 * @param day    in-game day of the transaction
 * @param type   kind of transaction
 * @param amount signed change in cents (positive = money in)
 * @param detail other party's name for transfers, otherwise empty
 */
public record Transaction(long day, TransactionType type, long amount, String detail) {
    public static final Codec<Transaction> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("day").forGetter(Transaction::day),
            TransactionType.CODEC.fieldOf("type").forGetter(Transaction::type),
            Codec.LONG.fieldOf("amount").forGetter(Transaction::amount),
            Codec.STRING.optionalFieldOf("detail", "").forGetter(Transaction::detail)
    ).apply(instance, Transaction::new));

    public static final StreamCodec<ByteBuf, Transaction> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, Transaction::day,
            TransactionType.STREAM_CODEC, Transaction::type,
            ByteBufCodecs.VAR_LONG, Transaction::amount,
            ByteBufCodecs.stringUtf8(64), Transaction::detail,
            Transaction::new);
}
