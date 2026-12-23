package dev.livingcities.registry;

import dev.livingcities.quest.QuestParcel;
import dev.livingcities.citizen.marker.MarkerData;
import dev.livingcities.economy.card.CardOwner;
import net.minecraft.resources.ResourceLocation;
import dev.livingcities.LivingCities;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item data components. Persistent components are saved with the stack; network-synced ones reach the client. */
public final class LCDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, LivingCities.MOD_ID);

    /** How many times a Diagnostic Card was used (server-confirmed). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> USE_COUNT =
            DATA_COMPONENTS.registerComponentType("use_count", builder -> builder
                    .persistent(ExtraCodecs.NON_NEGATIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Owner of a Debit Card; absent on unlinked cards. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CardOwner>> CARD_OWNER =
            DATA_COMPONENTS.registerComponentType("card_owner", builder -> builder
                    .persistent(CardOwner.CODEC)
                    .networkSynchronized(CardOwner.STREAM_CODEC));

    /** Shop definition id of a Shop Counter item (datapack registry {@code livingcities:shop}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> SHOP_ID =
            DATA_COMPONENTS.registerComponentType("shop_id", builder -> builder
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC));

    /** Selection and mode of a Citizen Marker. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MarkerData>> CITIZEN_MARKER =
            DATA_COMPONENTS.registerComponentType("citizen_marker", builder -> builder
                    .persistent(MarkerData.CODEC)
                    .networkSynchronized(MarkerData.STREAM_CODEC));

    /** Quest parcel: the delivery quest it belongs to, its label and the recipient's name. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<QuestParcel>> QUEST_PARCEL =
            DATA_COMPONENTS.registerComponentType("quest_parcel", builder -> builder
                    .persistent(QuestParcel.CODEC)
                    .networkSynchronized(QuestParcel.STREAM_CODEC));

    /** House key: the property it opens, the lock version and a readable label. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<dev.livingcities.property.PropertyKey>> PROPERTY_KEY =
            DATA_COMPONENTS.registerComponentType("property_key", builder -> builder
                    .persistent(dev.livingcities.property.PropertyKey.CODEC)
                    .networkSynchronized(dev.livingcities.property.PropertyKey.STREAM_CODEC));

    /** Battery charge and case of a smartphone (Stage 11). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<dev.livingcities.phone.PhoneState>> PHONE =
            DATA_COMPONENTS.registerComponentType("phone", builder -> builder
                    .persistent(dev.livingcities.phone.PhoneState.CODEC)
                    .networkSynchronized(dev.livingcities.phone.PhoneState.STREAM_CODEC));

    /** Position of the lower sliding door encoded on a hotel card. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> HOTEL_ROOM =
            DATA_COMPONENTS.registerComponentType("hotel_room", builder -> builder
                    .persistent(net.minecraft.core.GlobalPos.CODEC)
                    .networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC));

    private LCDataComponents() {
    }
}
