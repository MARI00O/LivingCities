package dev.livingcities.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.dialogue.PlaceKind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * What a quest asks the player to do. JSON objects with a {@code type}:
 * <pre>{@code
 * {"type": "delivery", "item_name": {"translate": "quest.livingcities.item.parcel"}}
 * {"type": "fetch", "items": {"ingredient": {"item": "minecraft:bread"}, "count": 6}}
 * {"type": "lost_pet", "entity": "minecraft:cat", "pet_name": {"translate": "quest.livingcities.pet.cat"}}
 * {"type": "fix", "target": "workplace", "items": [{"ingredient": {"item": "minecraft:iron_ingot"}, "count": 2}]}
 * {"type": "escort", "destination": "shop"}
 * }</pre>
 */
public interface QuestObjective {
    Codec<QuestObjective> CODEC = Type.CODEC.dispatch("type", QuestObjective::type, Type::codec);

    Type type();

    enum Type implements StringRepresentable {
        DELIVERY(() -> Delivery.CODEC),
        FETCH(() -> Fetch.CODEC),
        LOST_PET(() -> LostPet.CODEC),
        FIX(() -> Fix.CODEC),
        ESCORT(() -> Escort.CODEC);

        public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final Supplier<MapCodec<? extends QuestObjective>> codec;

        Type(Supplier<MapCodec<? extends QuestObjective>> codec) {
            this.codec = codec;
        }

        public MapCodec<? extends QuestObjective> codec() {
            return codec.get();
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Carry a parcel from the giver to another citizen; finished when the recipient receives it. */
    record Delivery(Component itemName) implements QuestObjective {
        static final MapCodec<Delivery> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ComponentSerialization.CODEC.fieldOf("item_name").forGetter(Delivery::itemName)
        ).apply(i, Delivery::new));

        @Override
        public Type type() {
            return Type.DELIVERY;
        }
    }

    /** Bring items to the giver. */
    record Fetch(ItemRequirement items) implements QuestObjective {
        static final MapCodec<Fetch> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ItemRequirement.CODEC.fieldOf("items").forGetter(Fetch::items)
        ).apply(i, Fetch::new));

        @Override
        public Type type() {
            return Type.FETCH;
        }
    }

    /** Find the giver's pet in a search area, catch it (right-click) and bring it back. */
    record LostPet(EntityType<?> entity, Component petName) implements QuestObjective {
        static final MapCodec<LostPet> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(LostPet::entity),
                ComponentSerialization.CODEC.fieldOf("pet_name").forGetter(LostPet::petName)
        ).apply(i, LostPet::new));

        @Override
        public Type type() {
            return Type.LOST_PET;
        }
    }

    /** Repair something at a place: right-click it while carrying the items. */
    record Fix(PlaceKind target, List<ItemRequirement> items) implements QuestObjective {
        static final MapCodec<Fix> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                PlaceKind.CODEC.fieldOf("target").forGetter(Fix::target),
                ExtraCodecs.nonEmptyList(ItemRequirement.CODEC.listOf()).fieldOf("items").forGetter(Fix::items)
        ).apply(i, Fix::new));

        @Override
        public Type type() {
            return Type.FIX;
        }
    }

    /** Walk with the giver to a destination; the giver follows the nearest group member. */
    record Escort(PlaceKind destination) implements QuestObjective {
        static final MapCodec<Escort> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                PlaceKind.CODEC.fieldOf("destination").forGetter(Escort::destination)
        ).apply(i, Escort::new));

        @Override
        public Type type() {
            return Type.ESCORT;
        }
    }
}
