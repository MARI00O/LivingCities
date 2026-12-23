package dev.livingcities.dialogue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.livingcities.social.CityLookup;
import dev.livingcities.social.SocialService;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * A data-driven effect applied when a dialogue entry is chosen, written in JSON as an object with a {@code type}:
 * <pre>{@code
 * {"type": "friendship", "amount": 1}    {"type": "set_flag", "flag": "talked_about_weather"}
 * }</pre>
 * Effects are small nudges; the big changes (talk, gifts, quests, crimes) are applied by code with config values.
 */
public interface DialogueEffect {
    Codec<DialogueEffect> CODEC = Type.CODEC.dispatch("type", DialogueEffect::type, Type::codec);

    void apply(DialogueEnv env);

    Type type();

    enum Type implements StringRepresentable {
        FRIENDSHIP(() -> FriendshipEffect.CODEC),
        ROMANCE(() -> RomanceEffect.CODEC),
        MOOD(() -> MoodEffect.CODEC),
        SET_FLAG(() -> SetFlagEffect.CODEC),
        CLEAR_FLAG(() -> ClearFlagEffect.CODEC),
        REPUTATION(() -> ReputationEffect.CODEC);

        public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final Supplier<MapCodec<? extends DialogueEffect>> codec;

        Type(Supplier<MapCodec<? extends DialogueEffect>> codec) {
            this.codec = codec;
        }

        public MapCodec<? extends DialogueEffect> codec() {
            return codec.get();
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    record FriendshipEffect(int amount) implements DialogueEffect {
        static final MapCodec<FriendshipEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(-100, 100).fieldOf("amount").forGetter(FriendshipEffect::amount)
        ).apply(i, FriendshipEffect::new));

        @Override
        public void apply(DialogueEnv env) {
            env.relationship().addFriendship(amount);
        }

        @Override
        public Type type() {
            return Type.FRIENDSHIP;
        }
    }

    record RomanceEffect(int amount) implements DialogueEffect {
        static final MapCodec<RomanceEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(-100, 100).fieldOf("amount").forGetter(RomanceEffect::amount)
        ).apply(i, RomanceEffect::new));

        @Override
        public void apply(DialogueEnv env) {
            env.relationship().addRomance(amount);
        }

        @Override
        public Type type() {
            return Type.ROMANCE;
        }
    }

    record MoodEffect(int amount) implements DialogueEffect {
        static final MapCodec<MoodEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(-100, 100).fieldOf("amount").forGetter(MoodEffect::amount)
        ).apply(i, MoodEffect::new));

        @Override
        public void apply(DialogueEnv env) {
            env.record().adjustMood(amount);
        }

        @Override
        public Type type() {
            return Type.MOOD;
        }
    }

    record SetFlagEffect(String flag) implements DialogueEffect {
        static final MapCodec<SetFlagEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("flag").forGetter(SetFlagEffect::flag)
        ).apply(i, SetFlagEffect::new));

        @Override
        public void apply(DialogueEnv env) {
            env.relationship().setFlag(flag, true);
        }

        @Override
        public Type type() {
            return Type.SET_FLAG;
        }
    }

    record ClearFlagEffect(String flag) implements DialogueEffect {
        static final MapCodec<ClearFlagEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("flag").forGetter(ClearFlagEffect::flag)
        ).apply(i, ClearFlagEffect::new));

        @Override
        public void apply(DialogueEnv env) {
            env.relationship().setFlag(flag, false);
        }

        @Override
        public Type type() {
            return Type.CLEAR_FLAG;
        }
    }

    /** Reputation in the citizen's city. */
    record ReputationEffect(int amount) implements DialogueEffect {
        static final MapCodec<ReputationEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(-1_000, 1_000).fieldOf("amount").forGetter(ReputationEffect::amount)
        ).apply(i, ReputationEffect::new));

        @Override
        public void apply(DialogueEnv env) {
            SocialService.addReputation(env.player().server, env.player().getUUID(),
                    CityLookup.cityAt(env.level(), env.record().lastPos().pos()), amount);
        }

        @Override
        public Type type() {
            return Type.REPUTATION;
        }
    }
}
