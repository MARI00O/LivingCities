package dev.livingcities.dialogue;

import dev.livingcities.social.CityLookup;
import dev.livingcities.social.SocialService;
import dev.livingcities.time.GameCalendar;
import dev.livingcities.citizen.CitizenActivity;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.social.RelationshipData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * Everything a dialogue or quest condition may look at. Built by the server for one player and one citizen.
 *
 * @param citizen    the loaded entity, or {@code null} when evaluated without one
 * @param reputation the player's reputation in the citizen's city
 * @param hour       in-game hour of day, 0–24
 */
public record DialogueEnv(ServerPlayer player, @Nullable CitizenEntity citizen, CitizenRecord record,
                          RelationshipData relationship, ServerLevel level, int reputation, long gameTime, long day,
                          double hour, boolean weekend, RandomSource random) {
    /** The environment for a player and a citizen right now. */
    public static DialogueEnv of(ServerPlayer player, @Nullable CitizenEntity citizen, CitizenRecord record) {
        ServerLevel level = player.serverLevel();
        long dayTime = level.getDayTime();
        long day = GameCalendar.dayOf(dayTime);
        RelationshipData relationship = SocialService.relationship(player, record);
        int reputation = SocialService.reputation(player, CityLookup.cityAt(level, record.lastPos().pos()));
        return new DialogueEnv(player, citizen, record, relationship, level, reputation, level.getGameTime(), day,
                GameCalendar.hourOf(dayTime), GameCalendar.isWeekend(day), player.getRandom());
    }

    public CitizenActivity activity() {
        return citizen != null ? citizen.activity() : record.activity();
    }
}
