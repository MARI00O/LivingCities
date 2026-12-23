package dev.livingcities.network.s2c;

import dev.livingcities.LivingCities;
import dev.livingcities.network.ClientPacketBridge;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Opens (or refreshes) the Real Estate screen: properties on the market of the city (filtered by the server),
 * everything the player owns, rents or shares, sale offers to the player, other online players (for roommates and
 * sales) and the ownership map of the city. Money values are cents; ordinals refer to {@code PropertyKind},
 * {@code District}, {@code Tenure} and {@code PlotType}.
 *
 * @param atAgency  whether the screen was opened at a Real Estate Agency (buying, renting and selling to the city
 *                  are only possible there)
 * @param kind      listing filter: kind ordinal or -1 for all
 * @param district  listing filter: district ordinal or -1 for all
 * @param sort      listing order: 0 cheapest first, 1 most expensive first, 2 nearest first, 3 largest first
 * @param maxPrice  listing filter: highest price in cents, 0 for any
 * @param matches   number of matching properties (the list may be shorter)
 * @param focus     tab to show when the screen opens: 0 listings, 1 my property, 2 map
 */
public record RealEstatePayload(Component title, boolean atAgency, int kind, int district, int sort, long maxPrice,
                                List<Listing> listings, int matches, List<Holding> holdings, List<IncomingOffer> offers,
                                List<PlayerRef> players, Optional<CityMap> map, int focus) implements CustomPacketPayload {
    public static final Type<RealEstatePayload> TYPE = new Type<>(LivingCities.id("real_estate"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Component> TEXT = ComponentSerialization.TRUSTED_STREAM_CODEC;
    private static final StreamCodec<io.netty.buffer.ByteBuf, String> ID = ByteBufCodecs.stringUtf8(256);
    private static final StreamCodec<io.netty.buffer.ByteBuf, String> NAME = ByteBufCodecs.stringUtf8(256);

    public record PlayerRef(UUID id, String name) {
        static final StreamCodec<RegistryFriendlyByteBuf, PlayerRef> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, PlayerRef::id,
                NAME, PlayerRef::name,
                PlayerRef::new);
    }

    /** A property on the market. {@code size} in m², {@code distance} in blocks from the agency (or the player). */
    public record Listing(String id, Component label, int kind, int district, int size, int floors, int floor, int beds,
                          long price, long rent, int distance) {
        static final StreamCodec<RegistryFriendlyByteBuf, Listing> STREAM_CODEC = StreamCodec.of((buf, l) -> {
            ID.encode(buf, l.id);
            TEXT.encode(buf, l.label);
            buf.writeVarInt(l.kind);
            buf.writeVarInt(l.district);
            buf.writeVarInt(l.size);
            buf.writeVarInt(l.floors);
            buf.writeVarInt(l.floor);
            buf.writeVarInt(l.beds);
            buf.writeVarLong(l.price);
            buf.writeVarLong(l.rent);
            buf.writeVarInt(l.distance);
        }, buf -> new Listing(ID.decode(buf), TEXT.decode(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readVarInt()));
    }

    /**
     * A property the player holds or shares.
     *
     * @param owner     the receiver is the owner or tenant (otherwise a roommate)
     * @param share     the receiver's part of the daily rent
     * @param evictIn   in-game days until eviction for unpaid rent, -1 if nothing is overdue
     * @param sellBack  what the city pays for it (owned)
     * @param mail      items waiting in the mailbox
     * @param offerTo   name of the player it is offered to, empty if no offer is pending
     */
    public record Holding(String id, Component label, int kind, int district, int size, int beds, boolean owner,
                          int tenure, long dailyRent, long share, long debt, int evictIn, long sellBack, String ownerName,
                          List<PlayerRef> roommates, int lock, int mail, String offerTo, long offerPrice, int distance) {
        static final StreamCodec<RegistryFriendlyByteBuf, Holding> STREAM_CODEC = StreamCodec.of((buf, h) -> {
            ID.encode(buf, h.id);
            TEXT.encode(buf, h.label);
            buf.writeVarInt(h.kind);
            buf.writeVarInt(h.district);
            buf.writeVarInt(h.size);
            buf.writeVarInt(h.beds);
            buf.writeBoolean(h.owner);
            buf.writeVarInt(h.tenure);
            buf.writeVarLong(h.dailyRent);
            buf.writeVarLong(h.share);
            buf.writeVarLong(h.debt);
            buf.writeVarInt(h.evictIn);
            buf.writeVarLong(h.sellBack);
            NAME.encode(buf, h.ownerName);
            writeList(buf, h.roommates, PlayerRef.STREAM_CODEC);
            buf.writeVarInt(h.lock);
            buf.writeVarInt(h.mail);
            NAME.encode(buf, h.offerTo);
            buf.writeVarLong(h.offerPrice);
            buf.writeVarInt(h.distance);
        }, buf -> new Holding(ID.decode(buf), TEXT.decode(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(),
                buf.readVarInt(), buf.readVarLong(), NAME.decode(buf), readList(buf, PlayerRef.STREAM_CODEC, 16),
                buf.readVarInt(), buf.readVarInt(), NAME.decode(buf), buf.readVarLong(), buf.readVarInt()));
    }

    /** Another player offers the receiver a property for {@code price}. */
    public record IncomingOffer(String id, Component label, String seller, long price) {
        static final StreamCodec<RegistryFriendlyByteBuf, IncomingOffer> STREAM_CODEC = StreamCodec.composite(
                ID, IncomingOffer::id,
                TEXT, IncomingOffer::label,
                NAME, IncomingOffer::seller,
                ByteBufCodecs.VAR_LONG, IncomingOffer::price,
                IncomingOffer::new);
    }

    /**
     * One plot on the ownership map.
     *
     * @param type    {@code PlotType} ordinal
     * @param status  {@code PropertyMapStatus} ordinal
     * @param forSale properties of the plot on the market
     * @param owners  names of the players holding property there, comma separated
     */
    public record MapPlot(int minX, int minZ, int maxX, int maxZ, int type, int status, int forSale, String owners) {
        static final StreamCodec<RegistryFriendlyByteBuf, MapPlot> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.minX);
            buf.writeVarInt(p.minZ);
            buf.writeVarInt(p.maxX);
            buf.writeVarInt(p.maxZ);
            buf.writeVarInt(p.type);
            buf.writeVarInt(p.status);
            buf.writeVarInt(p.forSale);
            NAME.encode(buf, p.owners);
        }, buf -> new MapPlot(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), NAME.decode(buf)));
    }

    /** The city's ownership map: its street grid bounds, the viewer's position and every plot. */
    public record CityMap(Component name, int minX, int minZ, int maxX, int maxZ, int playerX, int playerZ, List<MapPlot> plots) {
        static final StreamCodec<RegistryFriendlyByteBuf, CityMap> STREAM_CODEC = StreamCodec.of((buf, m) -> {
            TEXT.encode(buf, m.name);
            buf.writeVarInt(m.minX);
            buf.writeVarInt(m.minZ);
            buf.writeVarInt(m.maxX);
            buf.writeVarInt(m.maxZ);
            buf.writeVarInt(m.playerX);
            buf.writeVarInt(m.playerZ);
            writeList(buf, m.plots, MapPlot.STREAM_CODEC);
        }, buf -> new CityMap(TEXT.decode(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), readList(buf, MapPlot.STREAM_CODEC, 4096)));
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RealEstatePayload> STREAM_CODEC = StreamCodec.of((buf, p) -> {
        TEXT.encode(buf, p.title);
        buf.writeBoolean(p.atAgency);
        buf.writeVarInt(p.kind + 1);
        buf.writeVarInt(p.district + 1);
        buf.writeVarInt(p.sort);
        buf.writeVarLong(p.maxPrice);
        writeList(buf, p.listings, Listing.STREAM_CODEC);
        buf.writeVarInt(p.matches);
        writeList(buf, p.holdings, Holding.STREAM_CODEC);
        writeList(buf, p.offers, IncomingOffer.STREAM_CODEC);
        writeList(buf, p.players, PlayerRef.STREAM_CODEC);
        buf.writeBoolean(p.map.isPresent());
        p.map.ifPresent(map -> CityMap.STREAM_CODEC.encode(buf, map));
        buf.writeVarInt(p.focus);
    }, buf -> new RealEstatePayload(TEXT.decode(buf), buf.readBoolean(), buf.readVarInt() - 1, buf.readVarInt() - 1,
            buf.readVarInt(), buf.readVarLong(), readList(buf, Listing.STREAM_CODEC, 512), buf.readVarInt(),
            readList(buf, Holding.STREAM_CODEC, 256), readList(buf, IncomingOffer.STREAM_CODEC, 64),
            readList(buf, PlayerRef.STREAM_CODEC, 64),
            buf.readBoolean() ? Optional.of(CityMap.STREAM_CODEC.decode(buf)) : Optional.empty(), buf.readVarInt()));

    private static <T> void writeList(RegistryFriendlyByteBuf buf, List<T> list, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
        buf.writeVarInt(list.size());
        for (T item : list) {
            codec.encode(buf, item);
        }
    }

    private static <T> List<T> readList(RegistryFriendlyByteBuf buf, StreamCodec<RegistryFriendlyByteBuf, T> codec, int max) {
        int size = buf.readVarInt();
        if (size < 0 || size > max) {
            throw new IllegalArgumentException("List too long: " + size);
        }
        List<T> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(codec.decode(buf));
        }
        return list;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RealEstatePayload payload, IPayloadContext context) {
        ClientPacketBridge.get().handleRealEstate(payload);
    }
}
