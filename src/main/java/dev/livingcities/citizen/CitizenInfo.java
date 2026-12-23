package dev.livingcities.citizen;

import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.lang.LCLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Builds the player-facing description of a citizen (commands and the Citizen Marker). Server side. */
public final class CitizenInfo {
    private CitizenInfo() {
    }

    /** A position as "x, y, z", with the dimension added when it is not the overworld. */
    public static MutableComponent pos(GlobalPos pos) {
        BlockPos block = pos.pos();
        if (pos.dimension() == Level.OVERWORLD) {
            return Component.translatable(LCLang.POS, block.getX(), block.getY(), block.getZ());
        }
        return Component.translatable(LCLang.POS_DIMENSION, block.getX(), block.getY(), block.getZ(),
                pos.dimension().location().toString());
    }

    public static MutableComponent pos(Optional<GlobalPos> pos) {
        return pos.map(CitizenInfo::pos).orElseGet(() -> Component.translatable(LCLang.NONE));
    }

    /** The current activity: live from the loaded entity, otherwise the last simulated one. */
    public static CitizenActivity activity(MinecraftServer server, CitizenRecord record) {
        return CitizenManager.entity(server, record.id()).map(CitizenEntity::activity).orElse(record.activity());
    }

    /** "Name · id" line. */
    public static MutableComponent header(MinecraftServer server, CitizenRecord record, String language) {
        return Component.translatable(LCLang.CITIZEN_INFO_HEADER,
                Component.literal(record.displayName(server.registryAccess(), language)).withStyle(ChatFormatting.GOLD),
                Component.literal(record.id().shortId()).withStyle(ChatFormatting.GRAY));
    }

    /** Full description, one component per line. */
    public static List<Component> describe(MinecraftServer server, CitizenRecord record, String language) {
        List<Component> lines = new ArrayList<>();
        lines.add(header(server, record, language));
        lines.add(Component.translatable(LCLang.CITIZEN_INFO_PROFILE,
                record.gender().component(), record.age(), record.ageGroup().component()));
        List<Component> traits = record.traits().stream()
                .sorted(Comparator.comparingInt(Enum::ordinal))
                .map(trait -> (Component) trait.component())
                .toList();
        lines.add(Component.translatable(LCLang.CITIZEN_INFO_TRAITS, traits.isEmpty()
                ? Component.translatable(LCLang.NONE)
                : ComponentUtils.formatList(traits, Component.literal(", "))));
        lines.add(Component.translatable(LCLang.CITIZEN_INFO_OCCUPATION, record.occupation().component()));
        lines.add(Component.translatable(LCLang.CITIZEN_INFO_HOME, pos(record.home())));
        lines.add(Component.translatable(LCLang.CITIZEN_INFO_WORK, pos(record.workplace())));
        lines.add(Component.translatable(LCLang.CITIZEN_INFO_MOOD, record.moodLevel().component(), record.mood()));
        lines.add(Component.translatable(LCLang.CITIZEN_INFO_ACTIVITY, activity(server, record).component()));
        Optional<CitizenEntity> entity = CitizenManager.entity(server, record.id());
        if (entity.isPresent()) {
            CitizenEntity citizen = entity.get();
            lines.add(Component.translatable(LCLang.CITIZEN_INFO_LOADED,
                    pos(GlobalPos.of(citizen.level().dimension(), citizen.blockPosition()))).withStyle(ChatFormatting.GREEN));
        } else {
            lines.add(Component.translatable(LCLang.CITIZEN_INFO_UNLOADED, pos(record.lastPos())).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }
}
