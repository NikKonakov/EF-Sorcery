package com.sorcery.epicfightsorcery.command;

import static com.sorcery.epicfightsorcery.command.CommandAnswers.fail;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.say;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.tell;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.sorcery.epicfightsorcery.config.BalanceProfile;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;

/** {@code /sorcery config} as the server answers it, and the switch for the balance profile of the world. */
final class ConfigCommand {
    private ConfigCommand() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        // On a game client "/sorcery config" alone never arrives here: the client's own
        // command of the same name opens the settings screen (client/SorceryConfigClient).
        return Commands.literal("config")
            .executes(ConfigCommand::help)
            // No player argument: the profile belongs to the world, not to one player.
            .then(Commands.literal("profile").then(
                Commands.argument("profile", StringArgumentType.word()).suggests(PROFILE_SUGGESTIONS)
                    .executes(ConfigCommand::setProfile)));
    }

    /** Offers the balance profiles while typing: the ones that are built, so no unfinished one can be picked. */
    private static final SuggestionProvider<CommandSourceStack> PROFILE_SUGGESTIONS = (context, builder) -> {
        List<String> ids = new ArrayList<>();
        for (BalanceProfile profile : BalanceProfile.values()) {
            ids.add(profile.id());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    /**
     * {@code /sorcery config} when it reaches the server: typed in a server's console, or by a
     * player whose client did not open the settings screen. The numbers themselves are not
     * listed in chat any more; the screen and the file show them.
     */
    private static int help(CommandContext<CommandSourceStack> context) {
        tell(context, "The mod's numbers are in the file config/" + SorceryConfig.FILE_NAME + " of the game or server folder; "
            + "the game reads it again when it is saved. In a singleplayer world the same values are on a screen: "
            + "type /sorcery config in the game, or open Mods > Epic Fight: Sorcery > Config.\n"
            + "Balance profile in use: " + BalanceProfile.describe(SorceryConfig.profile(), SorceryConfig.profileNumbers(SorceryConfig.profile()))
            + " Switch it with /sorcery config profile balanced|canon.");
        return 1;
    }

    /**
     * Switches the balance profile of the whole world. The rules read the profile anew for every
     * hit, so the very next hit uses the new numbers; the choice is also written to the config
     * file, so it is still in use after a restart.
     */
    private static int setProfile(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "profile");
        Optional<BalanceProfile> profile = BalanceProfile.byId(id);
        if (profile.isEmpty()) {
            return fail(context, "Unknown profile \"" + id + "\". Use balanced or canon.");
        }
        SorceryConfig.useProfile(profile.get());
        SorceryConfig.saveProfile();
        say(context, "Balance profile of this world set to "
            + BalanceProfile.describe(profile.get(), SorceryConfig.profileNumbers(profile.get())));
        return 1;
    }
}
