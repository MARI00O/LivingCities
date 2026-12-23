package dev.livingcities.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** Root of the {@code /lc} debug command. Every subcommand needs cheats (permission level 2). */
public final class LCCommand {
    public static final int CHEATS_LEVEL = 2;

    private LCCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("lc")
                .requires(source -> source.hasPermission(CHEATS_LEVEL))
                .then(CitizenCommand.build())
                .then(SocialCommand.relationship())
                .then(SocialCommand.reputation())
                .then(SocialCommand.quest())
                .then(SocialCommand.crime())
                .then(SocialCommand.police())
                .then(CityCommand.build())
                .then(JobCommand.build())
                .then(PropertyCommand.build())
                .then(FurnitureCommand.build())
                .then(BusinessCommand.build())
                .then(FamilyCommand.build())
                .then(PhoneCommand.build()));
    }
}
