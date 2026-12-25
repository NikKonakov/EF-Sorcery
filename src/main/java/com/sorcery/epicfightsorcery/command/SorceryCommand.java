package com.sorcery.epicfightsorcery.command;

import static com.sorcery.epicfightsorcery.command.CommandAnswers.tell;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * The {@code /sorcery} command: the admin's and the developer's way to set what the game
 * otherwise only changes by play.
 * <p>
 * The scheme is the author's of 2026-12-22, who found the first one (set, inspect, config,
 * debug, feat, cestep, reset) too many words to work with: one word per subject.
 * <pre>
 * /sorcery                                          the list below
 * /sorcery stage &lt;lag|echo|rhythm|mastery&gt; [player] the step on the style ladder of the bare hands
 * /sorcery melee &lt;divergent|itadori|todo|mahito&gt; [player]   the fighting style of a Sorcerer's bare hands
 * /sorcery energy &lt;amount&gt; [player]                 cursed energy
 * /sorcery energy focus &lt;0 to 100&gt; [player]         the Focus, in percent
 * /sorcery feats grant &lt;feat&gt; [player]              grants a feat: toast, "!", and its step or stage opens
 * /sorcery feats revoke &lt;feat&gt; [player]             takes a feat back; what it opened stays open
 * /sorcery stats [player]                           every value of the player's Sorcery data, in groups
 * /sorcery stats reset [player]                     back to a brand new player
 * /sorcery path &lt;human|sorcerer&gt; [player]
 * /sorcery config                                   on a game client: the settings screen (client/SorceryConfigClient);
 *                                                   on a server: where the file is
 * /sorcery config profile &lt;balanced|canon&gt;          the balance profile of the whole world, in one step
 * </pre>
 * And in the development run only, not registered in a built jar:
 * <pre>
 * /sorcery debug on [player]                        debug mode: the test panel and the fight log on the HUD
 * /sorcery debug off [player]
 * /sorcery debug guard [player]                     can the player block now, and will CE Guard pay
 * /sorcery debug dummy [player]                     a training dummy in front of the player
 * /sorcery debug dummy remove [player]              removes the training dummies within 64 blocks of the player
 * /sorcery debug dummy mortal|cursed [player]       a dummy that can die and comes back; kills on it count for the steps
 * /sorcery debug steps [player]                     the book shows the goal of every step of the style ladder; again to hide them
 * /sorcery debug voice [player]                     every Cursed mob the player kills says a line; again to make it rare again
 * /sorcery debug charged [player]                   Todo's blows on the floor count as charged: wider, and with the wave; again to stop
 * /sorcery debug crack                              opens the book's Style page and lets one black lightning after the other strike.
 *                                                   A command of the game client, registered in client/book/CrackCommand
 * /sorcery debug blocks                             the left button breaks blocks in battle mode; again to switch it off.
 *                                                   A command of the game client, registered in client/dig/BattleDig
 * </pre>
 * Every subcommand needs permission level 2, the level of a singleplayer world with cheats on
 * or a server operator. The check sits on the root word and again on every first word after it,
 * see {@link #OPERATOR}. A subcommand that works on a player takes the player's name as an
 * optional last argument; without it, it works on whoever typed the command.
 * <p>
 * This class holds the root word, who may use it and the list of the words. What a word does is in the class
 * of its subject: {@link PlayerCommands}, {@link StatsCommand}, {@link ConfigCommand}, {@link DebugCommand}
 * and {@link DummyCommand}.
 * <p>
 * Commands are built with Brigadier, Minecraft's command library: {@code literal} is a fixed
 * word, {@code argument} is a typed value, {@code then} adds the next word and {@code executes}
 * says what runs when the command ends there. The number a command returns is its result for
 * command blocks: 1 for success, 0 for "did nothing".
 */
public final class SorceryCommand {
    private SorceryCommand() {}

    /**
     * Who may use the command: permission level 2.
     * <p>
     * It is checked on {@code /sorcery} and on every first-level subcommand. If another class
     * ever registers a {@code /sorcery} of its own, Brigadier merges the two trees and keeps the
     * check of whichever root was registered first. With the check on each subcommand as well,
     * the order of registration cannot open these commands to every player.
     */
    private static final Predicate<CommandSourceStack> OPERATOR =
        source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS);

    /** Listener for the game event bus. NeoForge fires this event whenever commands are (re)built. */
    public static void register(RegisterCommandsEvent event) {
        List<LiteralArgumentBuilder<CommandSourceStack>> words = new ArrayList<>(PlayerCommands.build());
        words.add(StatsCommand.build());
        words.add(ConfigCommand.build());
        if (debugIsRegistered()) {
            words.add(DebugCommand.build());
        }
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("sorcery").requires(OPERATOR).executes(SorceryCommand::help);
        for (LiteralArgumentBuilder<CommandSourceStack> word : words) {
            root.then(word.requires(OPERATOR));
        }
        event.getDispatcher().register(root);
    }

    /**
     * The debug word exists only in the development run (the author's scheme of 2026-12-22): a
     * built jar has no way to switch debug mode on, so the test panel and the fight log stay
     * off there. "Production" is NeoForge's word for a built jar in a normal game.
     */
    public static boolean debugIsRegistered() {
        return !FMLEnvironment.production;
    }

    /** {@code /sorcery} alone: the seven words, one line each. */
    private static int help(CommandContext<CommandSourceStack> context) {
        List<String> lines = new ArrayList<>();
        lines.add("/sorcery stage <lag|echo|rhythm|mastery> [player]: the step on the style ladder of the bare hands");
        lines.add("/sorcery melee <divergent|itadori|todo|mahito> [player]: the fighting style of the bare hands");
        lines.add("/sorcery energy <amount> [player], or energy focus <0 to 100> [player]: cursed energy, or the Focus in percent");
        lines.add("/sorcery feats grant|revoke <feat> [player]: give a feat or take it back");
        lines.add("/sorcery stats [player], or stats reset [player]: every value of a player, or back to a new player");
        lines.add("/sorcery path <human|sorcerer> [player]: the path");
        lines.add("/sorcery config: every number of the mod; config profile <balanced|canon> switches the balance profile");
        if (debugIsRegistered()) {
            lines.add("Development run only: /sorcery debug on|off|guard|dummy|dummy mortal|dummy cursed|dummy remove|steps|voice|charged|crack|blocks");
        }
        tell(context, String.join("\n", lines));
        return 1;
    }
}
