package dev.livingcities.job;

import dev.livingcities.citizen.CitizenId;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A shift a player is clocked in for (not saved: it is paid out when the player leaves or the server stops). */
final class ActiveShift {
    final ResourceLocation job;
    final JobDefinition definition;
    final Workplace workplace;
    /** The in-game day the shift belongs to. */
    final long day;
    /** Time spent inside the workplace. */
    long workedTicks;
    /** Task payments so far (cents, multiplier applied). */
    long earned;
    /** Task experience so far. */
    int xp;
    /** Finished task units (customers served, parcels delivered…). */
    int units;
    boolean atWork;
    @Nullable
    DeskTask desk;
    long nextDeskAt;
    Component status = Component.empty();
    @Nullable
    BlockPos target;
    /** Building material handed out for this shift and not placed yet. */
    int materialOut;
    /** End time of a shift forced outside working hours by a command; 0 for normal shifts. */
    long forcedEnd;
    /** Visitors walking up to (or waiting at) the player's desk, first = the one to serve next. */
    final List<CitizenId> queue = new ArrayList<>();
    /** When the next visitor is sent (customers for desk jobs, people who need something for world jobs). */
    long nextVisitorAt;
    /** Visitors that could not be found or created in a row; at the limit the desk works without visitors. */
    int dispatchFailures;
    /** Where the visitor being served stands, the way the queue grows and the player position it was found from. */
    @Nullable
    BlockPos servicePos;
    @Nullable
    net.minecraft.core.Direction serviceAway;
    @Nullable
    BlockPos serviceFrom;
    /** Crops harvested on this shift (what buyers ask for). */
    final Set<Item> harvested = new LinkedHashSet<>();

    ActiveShift(ResourceLocation job, JobDefinition definition, Workplace workplace, long day) {
        this.job = job;
        this.definition = definition;
        this.workplace = workplace;
        this.day = day;
    }
}
