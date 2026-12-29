package com.sorcery.epicfightsorcery.core.command;

import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.say;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.sorcery.epicfightsorcery.dev.testui.TestDial;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * The {@code /sorcery} command: the admin's and the developer's way to set what the game
 * otherwise only changes by play.
 * <p>
 * One word per subject, and what is only for testing apart from the rest,
 * and everything on the test menu can be typed.
 * <pre>
 * /sorcery                                          the list below
 * /sorcery path &lt;human|sorcerer&gt; [player]
 * /sorcery style &lt;base|brawler|powerhouse|trickster&gt; [player]   the fighting style of a Sorcerer's bare hands
 * /sorcery stage &lt;lag|echo|rhythm|mastery&gt; [player] the step on the style ladder of the bare hands
 * /sorcery energy &lt;amount&gt; [player]                 cursed energy
 * /sorcery focus &lt;0 to 100&gt; [player]                the Focus, in percent
 * /sorcery trial &lt;name&gt; [player]                    passes a trial: toast, "!", and its step opens
 * /sorcery stats [player]                           every value of the player's Sorcery data, in groups
 * /sorcery stats reset [player]                     back to a brand new player
 * /sorcery config                                   on a game client: the settings screen (client/SorceryConfigClient);
 *                                                   on a server: where the file is
 * /sorcery config profile &lt;balanced|canon&gt;          the balance profile of the whole world, in one step
 * </pre>
 * And in the development run only, not registered in a built jar:
 * <pre>
 * /sorcery dummy [player]                           a training dummy in front of the player
 * /sorcery dummy mortal|cursed [player]             a dummy that can die and comes back; kills on it count for the steps
 * /sorcery dummy [mortal|cursed] flying [player]    the same dummy, but it can be thrown; left alone for a while it is back at its place
 * /sorcery dummy shooter [player]                   a dummy that never dies and shoots arrows straight ahead at an even pace
 * /sorcery dummy remove [player]                    removes the training dummies within 64 blocks of the player
 * /sorcery test                                     test mode on or off: the test windows on the HUD, and no limits on a real fight
 * /sorcery test off                                 test mode and every switch below off
 * /sorcery test reset [player]                      every switch below as usual again; they are kept when the player leaves the world
 * /sorcery test focus|energy|stamina|health|food [player]   that meter never runs out; again to stop, as for every switch
 * /sorcery test cooldowns [player]                  no special, dash or dodge has to wait before it can be used again
 * /sorcery test goals [player]                      the book shows the goal of every step of the style ladder
 * /sorcery test voices [player]                     every Cursed mob the player kills says a line
 * /sorcery test perfect [player]                    a dodge at the last moment gives back what it cost; on in the game, off to compare
 * /sorcery test stance [player]                     Base waits for a blow and answers it; on in the game, off to compare
 * /sorcery test aim [player]                        the ordinary hit out of a run turns to the enemy in front; on in the game, off to compare
 * /sorcery test ram [player]                        the Powerhouse rams only from afar; on in the game, off to compare
 * /sorcery test enemy [player]                      a window says what the enemy does, and whether he is stunned
 * /sorcery test set <word> <number>|usual           a number to tune while playing, the same as on the tab "Config" of the test menu (dev/testui/TestDial);
 *                                                   set usual: all of them as the mod has them
 * /sorcery test length usual|old|short              the dash forward as far as the hit out of a run, as short as before, or both short (dev/testui/RunLengths)
 * /sorcery test guard [player]                      can the player block now, and will CE Guard pay
 * /sorcery test lightning                           opens the book's Style page and lets one black lightning after the other strike.
 *                                                   A command of the game client, registered in client/book/CrackCommand
 * /sorcery test blocks                              the left button breaks blocks in battle mode.
 *                                                   A command of the game client, registered in client/dig/BattleDig
 * /sorcery test camera                              Epic Fight's camera over the shoulder on or off; camera left|right: the shoulder;
 *                                                   camera body: the body follows the crosshair or is free; camera close|shoulder|high:
 *                                                   a place; camera behind|beside|above &lt;blocks&gt;: one number of the place.
 *                                                   A command of the game client, registered in client/ShoulderCamera
 * /sorcery test show &lt;word&gt;                        something the client draws on or off, for a tester: hitboxes, zonesign and
 *                                                   whatever else declares a client/testui/ClientSwitch. A command of the game client
 * </pre>
 * An old name answers with the new one, see {@link OldNames}.
 * <p>
 * Every subcommand needs permission level 2, the level of a singleplayer world with cheats on
 * or a server operator. The check sits on the root word and again on every first word after it,
 * see {@link #OPERATOR}. A subcommand that works on a player takes the player's name as an
 * optional last argument; without it, it works on whoever typed the command.
 * <p>
 * This class holds the root word, who may use it and the list of the words. What a word does is in the class
 * of its subject: {@link PlayerCommands}, {@link StatsCommand}, {@link ConfigCommand}, {@link TestCommand}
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
            words.add(DummyCommand.build());
            words.add(TestCommand.build());
        }
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("sorcery").requires(OPERATOR).executes(SorceryCommand::help);
        for (LiteralArgumentBuilder<CommandSourceStack> word : words) {
            root.then(word.requires(OPERATOR));
        }
        event.getDispatcher().register(root);
    }

    /**
     * The words for testing, test and dummy, exist only in the development run: a
     * built jar has no way to switch debug mode on, so the test panel and the fight log stay
     * off there. "Production" is NeoForge's word for a built jar in a normal game.
     */
    public static boolean debugIsRegistered() {
        return !FMLEnvironment.production;
    }

    /** {@code /sorcery} alone: the words, one line each. */
    private static int help(CommandContext<CommandSourceStack> context) {
        List<String> lines = new ArrayList<>();
        lines.add("/sorcery path <human|sorcerer> [player]: the path");
        lines.add("/sorcery style <base|brawler|powerhouse|trickster> [player]: the fighting style of the bare hands");
        lines.add("/sorcery stage <lag|echo|rhythm|mastery> [player]: the step on the style ladder of the bare hands");
        lines.add("/sorcery energy <amount> [player]: cursed energy");
        lines.add("/sorcery focus <0 to 100> [player]: the Focus, in percent");
        lines.add("/sorcery trial <name> [player]: pass a trial");
        lines.add("/sorcery stats [player], or stats reset [player]: every value of a player, or back to a new player");
        lines.add("/sorcery config: every number of the mod; config profile <balanced|canon> switches the balance profile");
        if (debugIsRegistered()) {
            lines.add("Development run only: /sorcery dummy, dummy mortal|cursed|shooter|remove: a training dummy; flying after dummy, mortal or cursed: it can be thrown");
            lines.add("/sorcery test: test mode on or off; test focus|energy|stamina|health|food: that meter never runs out; test cooldowns: no special has to wait");
            lines.add("/sorcery test set <" + Arrays.stream(TestDial.values()).map(TestDial::word).collect(Collectors.joining("|")) + "> <number|usual>: a number to tune while playing; set usual: all of them");
            lines.add("/sorcery test length usual|old|short: the dash forward as far as the hit out of a run, as short as before, or both short");
            lines.add("/sorcery test goals|voices|charged|perfect|stance|aim|ram|enemy|guard|lightning|blocks; test off: everything for testing off; test reset: every switch as usual");
            lines.add("/sorcery test camera, camera left|right|body|close|shoulder|high, camera behind|beside|above <blocks>: the camera over the shoulder; test show <word>: something the client draws on or off");
        }
        say(context, String.join("\n", lines));
        return 1;
    }
}
