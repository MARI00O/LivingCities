package dev.livingcities.shop;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.List;

/**
 * A shop type loaded from {@code data/<namespace>/livingcities/shop/<name>.json}.
 *
 * @param name                 display name (usually a translatable component)
 * @param restockIntervalTicks game ticks between restock cycles (24000 = one in-game day)
 * @param offers               assortment, 1 to {@value #MAX_OFFERS} lines
 */
public record ShopDefinition(Component name, int restockIntervalTicks, List<ShopOffer> offers) {
    public static final int MAX_OFFERS = 64;
    public static final int MIN_RESTOCK_TICKS = 200;
    /** 24 in-game days; keeps the remaining-time value within the 16-bit menu data range. */
    public static final int MAX_RESTOCK_TICKS = 24_000 * 24;

    public static final Codec<ShopDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ComponentSerialization.CODEC.fieldOf("name").forGetter(ShopDefinition::name),
            Codec.intRange(MIN_RESTOCK_TICKS, MAX_RESTOCK_TICKS).optionalFieldOf("restock_interval_ticks", 24_000)
                    .forGetter(ShopDefinition::restockIntervalTicks),
            ShopOffer.CODEC.listOf().validate(list -> list.isEmpty() || list.size() > MAX_OFFERS
                    ? DataResult.error(() -> "A shop needs 1 to " + MAX_OFFERS + " offers, got " + list.size())
                    : DataResult.success(list)).fieldOf("offers").forGetter(ShopDefinition::offers)
    ).apply(instance, ShopDefinition::new));

    public ShopDefinition {
        offers = List.copyOf(offers);
    }
}
