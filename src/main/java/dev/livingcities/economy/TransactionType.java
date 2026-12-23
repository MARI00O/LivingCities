package dev.livingcities.economy;

import com.mojang.serialization.Codec;
import dev.livingcities.LivingCities;
import dev.livingcities.util.LCStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Kind of bank transaction. Each type has a translation key; transfer types take the other player's name. */
public enum TransactionType implements StringRepresentable {
    OPENING,
    DEPOSIT,
    WITHDRAWAL,
    TRANSFER_IN,
    TRANSFER_OUT,
    SAVINGS_IN,
    SAVINGS_OUT,
    SAVINGS_INTEREST,
    LOAN_TAKEN,
    LOAN_REPAID,
    LOAN_INTEREST,
    SHOP_PURCHASE,
    SHOP_SALE,
    QUEST_REWARD,
    FINE,
    ADMIN,
    /** Shift pay (Stage 6); the detail is the job id. */
    WAGE,
    /** Property bought from the city or another player (Stage 7); the detail is the property kind. */
    PROPERTY_PURCHASE,
    /** Property sold to the city or another player; the detail is the property kind. */
    PROPERTY_SALE,
    /** Daily rent (also the first day when renting); the detail is the property kind. */
    RENT,
    KEY_COPY,
    LOCK_CHANGE,
    /** Furniture store purchase (Stage 8); the detail is the furniture block id. */
    FURNITURE,
    /** Edit mode renovation: new wall, floor or ceiling material, or a piece re-covered in another variant. */
    RENOVATION,
    /** Money put into a business account (Stage 9); the detail is the property id. */
    BUSINESS_DEPOSIT,
    /** Money taken out of a business account, or its balance returned when the business closes. */
    BUSINESS_WITHDRAWAL,
    /** Profit share of a business owner or co-owner. */
    BUSINESS_PAYOUT,
    /** Daily wage of a player employed by another player's business. */
    BUSINESS_WAGE,
    /** Wedding ceremony (Stage 10); a refund when it is called off uses the same type. */
    WEDDING,
    /** Adoption agency fee. */
    ADOPTION,
    /** Groceries for the family pantry. */
    GROCERIES,
    /** Online shop order with delivery (Stage 11); the detail is the order number. */
    ONLINE_ORDER,
    /** Taxi ride called by phone; the detail is the destination. */
    TAXI,
    /** Ambulance called by phone. */
    AMBULANCE;

    public static final Codec<TransactionType> CODEC = StringRepresentable.fromEnum(TransactionType::values);
    public static final StreamCodec<ByteBuf, TransactionType> STREAM_CODEC = LCStreamCodecs.ofEnum(values());

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return LivingCities.MOD_ID + ".transaction." + getSerializedName();
    }
}
