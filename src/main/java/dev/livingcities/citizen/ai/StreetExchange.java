package dev.livingcities.citizen.ai;

import dev.livingcities.citizen.AgeGroup;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.PersonalityTrait;
import dev.livingcities.citizen.entity.CitizenEntity;
import dev.livingcities.city.CityRegistry;
import dev.livingcities.city.PlotType;
import dev.livingcities.time.GameCalendar;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Order is part of the synced line id. Each question and its reply stay together in every language. */
public enum StreetExchange {
    RAIN, PUDDLE, STORM, CAFE, WINDOW, PARK, BENCH, CHILD, GAME, CLOUD, ELDER,
    GRUMPY, MOOD, SPORT, BARGAIN, CURIOUS, SHY, DAWN, MORNING, LUNCH, EVENING,
    NIGHT, STARS, WEEKEND, BOOK, CAT, TUNE, LOST, BREAD, NEWS, SLOW, FLOWERS, MEET;

    private static final StreetExchange[] ALL = values();
    private static final List<StreetExchange> GENERAL = List.of(BOOK, CAT, TUNE, LOST, BREAD, NEWS, SLOW, FLOWERS, MEET);

    public String key(boolean answer) {
        return "street.livingcities." + name().toLowerCase(Locale.ROOT) + (answer ? ".answer" : ".question");
    }

    int questionId() {
        return 2 * ordinal() + 1;
    }

    int answerId() {
        return questionId() + 1;
    }

    @Nullable
    public static Component line(int id) {
        return id <= 0 || id > ALL.length * 2 ? null : Component.translatable(ALL[(id - 1) / 2].key(id % 2 == 0));
    }

    static StreetExchange pick(ServerLevel level, CitizenEntity a, CitizenEntity b,
                               @Nullable StreetExchange lastA, @Nullable StreetExchange lastB) {
        List<StreetExchange> options = new ArrayList<>();
        long time = level.getDayTime();
        double hour = GameCalendar.hourOf(time);
        boolean night = hour >= 22 || hour < 5;
        if (level.isRainingAt(a.blockPosition())) {
            options.add(RAIN);
            options.add(PUDDLE);
            if (level.isThundering()) {
                options.add(STORM);
            }
        } else if (night) {
            options.add(NIGHT);
            if (!level.isRaining() && level.canSeeSky(a.blockPosition())) {
                options.add(STARS);
            }
        } else if (hour < 10) {
            options.add(hour < 7 ? DAWN : MORNING);
        } else if (hour >= 11 && hour < 14) {
            options.add(LUNCH);
        } else if (hour >= 18) {
            options.add(EVENING);
        }
        if (GameCalendar.isWeekend(GameCalendar.dayOf(time))) {
            options.add(WEEKEND);
        }
        PlotType here = CityRegistry.cityAt(level, a.blockPosition())
                .flatMap(city -> city.plotAt(a.getBlockX(), a.getBlockZ())).map(plot -> plot.type()).orElse(null);
        if (here == PlotType.CAFE) {
            options.add(CAFE);
            options.add(WINDOW);
        } else if ((here == PlotType.PARK || here == PlotType.SQUARE) && !night && !level.isRaining()) {
            options.add(PARK);
            options.add(BENCH);
        }
        if (a.ageGroup() == AgeGroup.CHILD || b.ageGroup() == AgeGroup.CHILD) {
            options.add(CHILD);
            options.add(GAME);
            if (!night && !level.isRaining() && level.canSeeSky(a.blockPosition())) {
                options.add(CLOUD);
            }
        } else if (a.ageGroup() == AgeGroup.ELDER) {
            options.add(ELDER);
        }
        CitizenRecord speaker = a.record();
        CitizenRecord listener = b.record();
        if (listener != null && listener.mood() < 40) options.add(MOOD);
        if (speaker != null) {
            if (speaker.has(PersonalityTrait.GRUMPY)) options.add(GRUMPY);
            if (speaker.has(PersonalityTrait.SPORTY)) options.add(SPORT);
            if (speaker.has(PersonalityTrait.THRIFTY)) options.add(BARGAIN);
            if (speaker.has(PersonalityTrait.CURIOUS)) options.add(CURIOUS);
            if (speaker.has(PersonalityTrait.SHY)) options.add(SHY);
        }
        options.removeIf(topic -> topic == lastA || topic == lastB);
        if (options.isEmpty() || a.getRandom().nextInt(3) == 0) {
            options.clear();
            options.addAll(GENERAL);
            options.removeIf(topic -> topic == lastA || topic == lastB);
        }
        return options.get(a.getRandom().nextInt(options.size()));
    }
}
