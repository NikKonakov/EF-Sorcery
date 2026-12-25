package com.sorcery.epicfightsorcery.command;

import static com.sorcery.epicfightsorcery.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.text.NumberText.oneDecimal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.cemoves.GuardDebug;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.BalanceProfile;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.fist.FightingStyleText;
import com.sorcery.epicfightsorcery.fist.StyleLadder;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.feat.Feat;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.feat.Feats;
import com.sorcery.epicfightsorcery.hint.LastWords;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialCharge;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import com.sorcery.epicfightsorcery.testui.TestUi;
import com.sorcery.epicfightsorcery.text.NumberText;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Husk;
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
 * The setters only change the stored values. They do not play effects or run the rules that
 * normally lead to a value, which is what makes them useful for testing one feature alone.
 * There is no command for the hidden meters (Flow, Spark, Zone) any more; a test sets them on
 * the player's data directly.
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

    /** How far around the player {@code /sorcery debug dummy remove} looks, in blocks. */
    private static final double DUMMY_REMOVE_RADIUS = 64.0D;

    /** Offers the balance profiles while typing: the ones that are built, so no unfinished one can be picked. */
    private static final SuggestionProvider<CommandSourceStack> PROFILE_SUGGESTIONS = (context, builder) -> {
        List<String> ids = new ArrayList<>();
        for (BalanceProfile profile : BalanceProfile.values()) {
            ids.add(profile.id());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    /** Offers the path names while typing. Heavenly Restriction is left out: it is locked in v0.1. */
    private static final SuggestionProvider<CommandSourceStack> PATH_SUGGESTIONS = (context, builder) -> {
        List<String> ids = new ArrayList<>();
        for (SorceryPath path : SorceryPath.values()) {
            if (path.playable()) {
                ids.add(path.id());
            }
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    /** The word is "stage" (the author's command scheme); what it sets is the step on the style ladder. */
    private static final SuggestionProvider<CommandSourceStack> STAGE_SUGGESTIONS = (context, builder) -> {
        List<String> ids = new ArrayList<>();
        for (StyleStep step : StyleStep.values()) {
            ids.add(step.id());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> STYLE_SUGGESTIONS = (context, builder) -> {
        List<String> ids = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ids.add(style.id());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    /**
     * Offers the feats of the feat registry while typing, by their short names: "ce_guard" for
     * {@code epicfight_sorcery:ce_guard}. A feat another mod added keeps its full id.
     */
    private static final SuggestionProvider<CommandSourceStack> FEAT_SUGGESTIONS = (context, builder) -> {
        List<String> names = new ArrayList<>();
        for (ResourceLocation id : Feats.everyId()) {
            names.add(shortName(id));
        }
        return SharedSuggestionProvider.suggest(names, builder);
    };

    /** What a subcommand does once its target player is known. */
    @FunctionalInterface
    private interface PlayerAction {
        int run(CommandContext<CommandSourceStack> context, ServerPlayer target) throws CommandSyntaxException;
    }

    /** Listener for the game event bus. NeoForge fires this event whenever commands are (re)built. */
    public static void register(RegisterCommandsEvent event) {
        build(event.getDispatcher());
    }

    private static void build(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("sorcery")
            .requires(OPERATOR)
            .executes(SorceryCommand::help)
            .then(Commands.literal("stage").requires(OPERATOR).then(targeted(
                Commands.argument("stage", StringArgumentType.word()).suggests(STAGE_SUGGESTIONS),
                SorceryCommand::setStage)))
            .then(Commands.literal("melee").requires(OPERATOR).then(targeted(
                Commands.argument("style", StringArgumentType.word()).suggests(STYLE_SUGGESTIONS),
                SorceryCommand::setStyle)))
            .then(Commands.literal("energy").requires(OPERATOR)
                .then(targeted(
                    Commands.argument("amount", FloatArgumentType.floatArg(0.0F)),
                    SorceryCommand::setCursedEnergy))
                // The word "focus" is tried before a number, so the two cannot be mixed up.
                .then(Commands.literal("focus").then(targeted(
                    Commands.argument("percent", FloatArgumentType.floatArg(0.0F, 100.0F)),
                    SorceryCommand::setFocus))))
            .then(Commands.literal("feats").requires(OPERATOR)
                .then(Commands.literal("grant").then(targeted(
                    Commands.argument("feat", ResourceLocationArgument.id()).suggests(FEAT_SUGGESTIONS),
                    SorceryCommand::grantFeat)))
                .then(Commands.literal("revoke").then(targeted(
                    Commands.argument("feat", ResourceLocationArgument.id()).suggests(FEAT_SUGGESTIONS),
                    SorceryCommand::revokeFeat))))
            .then(targeted(Commands.literal("stats").requires(OPERATOR), SorceryCommand::stats)
                .then(targeted(Commands.literal("reset"), SorceryCommand::reset)))
            .then(Commands.literal("path").requires(OPERATOR).then(targeted(
                Commands.argument("path", StringArgumentType.word()).suggests(PATH_SUGGESTIONS),
                SorceryCommand::setPath)))
            // On a game client "/sorcery config" alone never arrives here: the client's own
            // command of the same name opens the settings screen (client/SorceryConfigClient).
            .then(Commands.literal("config").requires(OPERATOR)
                .executes(SorceryCommand::configHelp)
                // No player argument: the profile belongs to the world, not to one player.
                .then(Commands.literal("profile").then(
                    Commands.argument("profile", StringArgumentType.word()).suggests(PROFILE_SUGGESTIONS)
                        .executes(SorceryCommand::setProfile))));
        if (debugIsRegistered()) {
            root.then(Commands.literal("debug").requires(OPERATOR)
                .then(targeted(Commands.literal("on"), SorceryCommand::debugOn))
                .then(targeted(Commands.literal("off"), SorceryCommand::debugOff))
                .then(targeted(Commands.literal("guard"), SorceryCommand::debugGuard))
                .then(targeted(Commands.literal("dummy"), SorceryCommand::debugDummy)
                    .then(targeted(Commands.literal("mortal"), SorceryCommand::debugDummyMortal))
                    .then(targeted(Commands.literal("cursed"), SorceryCommand::debugDummyCursed))
                    .then(targeted(Commands.literal("remove"), SorceryCommand::debugDummyRemove)))
                .then(targeted(Commands.literal("steps"), SorceryCommand::debugSteps))
                .then(targeted(Commands.literal("voice"), SorceryCommand::debugVoice))
                .then(targeted(Commands.literal("charged"), SorceryCommand::debugCharged)));
        }
        dispatcher.register(root);
    }

    /**
     * The debug word exists only in the development run (the author's scheme of 2026-12-22): a
     * built jar has no way to switch debug mode on, so the test panel and the fight log stay
     * off there. "Production" is NeoForge's word for a built jar in a normal game.
     */
    public static boolean debugIsRegistered() {
        return !FMLEnvironment.production;
    }

    /**
     * Makes a command node work both ways: ending right there (the target is whoever typed it)
     * and with a player name after it.
     * <p>
     * The odd-looking {@code <T extends ArgumentBuilder<CommandSourceStack, T>>} is how Brigadier
     * types its builders; it lets this method take a literal or an argument node and hand back
     * the same kind.
     */
    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T targeted(T node, PlayerAction action) {
        return node
            // getPlayerOrException fails with a clear message when the console types the command.
            .executes(context -> action.run(context, context.getSource().getPlayerOrException()))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(context -> action.run(context, EntityArgument.getPlayer(context, "player"))));
    }

    // =====================================================================
    // the list, stats and config
    // =====================================================================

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

    private static int stats(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        SorceryData data = SorceryPlayers.get(target);
        List<String> lines = new ArrayList<>();
        lines.add("Sorcery data of " + target.getGameProfile().getName());
        lines.add("-- Path and energy --");
        lines.add("Path: " + data.getPath().id() + (data.hasChosenPath() ? " (chosen in the book)" : " (no book choice yet)"));
        lines.add("Cursed energy: " + oneDecimal(data.getCursedEnergy()));
        lines.add("Relic eaten: " + (data.hasEatenRelic() ? "yes" : "no"));

        List<String> stepIds = new ArrayList<>();
        for (CeStep step : data.getCeSteps()) {
            stepIds.add(step.id());
        }
        lines.add("CE steps: " + (stepIds.isEmpty() ? "none" : String.join(", ", stepIds)));

        lines.add("-- Bare hands --");
        StyleLadderRules.Tuning ladder = SorceryConfig.styleLadderTuning();
        StyleStep step = data.getStyleStep();
        lines.add("Step on the style ladder: " + step.id() + " (" + StyleLadderRules.impacts(step, ladder)
            + (StyleLadderRules.impacts(step, ladder) == 1 ? " second impact" : " second impacts") + " per full Focus)");
        if (step.next().isPresent()) {
            int minutesGoal = StyleLadderRules.combatMinutesGoal(step, ladder);
            lines.add("Next step, " + step.next().get().id() + ": " + data.getStyleCount() + " of " + StyleLadderRules.goal(step, ladder)
                + " " + StyleLadder.goalWords(step)
                + (minutesGoal > 0 ? ", or " + oneDecimal(data.getStyleCombatMinutes(step)) + " of " + minutesGoal + " combat minutes at this step" : ""));
        } else {
            lines.add("Next step: none, this is the last one");
        }
        lines.add("Balance profile of the world: " + BalanceProfile.describe(SorceryConfig.profile(), SorceryConfig.profileNumbers(SorceryConfig.profile())));
        lines.add("Fighting style: " + FightingStyleText.describe(data.getFightingStyle(),
            SorceryConfig.styleModifiers(data.getFightingStyle()), SorceryConfig.styleFinisher(data.getFightingStyle()))
            + (data.usesDivergentFist() ? "" : " Not in use: a style shapes a Sorcerer's bare hands only."));
        lines.add("Old technique ladder (kept for later releases, not used by the bare hands): stage "
            + data.getTechniqueStage().id() + ", kills " + data.getTechniqueKills());

        lines.add("-- Feats --");
        List<String> featIds = new ArrayList<>();
        for (ResourceLocation feat : data.getFeats()) {
            featIds.add(feat.toString());
        }
        lines.add("Feats (" + featIds.size() + "): " + (featIds.isEmpty() ? "none" : String.join(", ", featIds)));
        lines.add("Unseen progress (the book's \"!\"): " + (data.hasUnseenProgress() ? "yes" : "no"));

        lines.add("-- Fight --");
        int opponents = CombatTracker.opponents(target);
        String inCombat = "no";
        if (opponents > 0) {
            inCombat = "yes, fighting " + opponents + (opponents == 1 ? " mob" : " mobs");
        } else if (CombatTracker.isInCombat(target)) {
            // No open fight: a mob they were fighting just died, or one that is after them is still near.
            inCombat = "yes, no open fight (after a kill, or a mob is still after you)";
        }
        lines.add("In combat: " + inCombat);

        List<String> minutes = new ArrayList<>();
        for (StyleStep each : StyleStep.values()) {
            minutes.add(each.id() + " " + oneDecimal(data.getStyleCombatMinutes(each)));
        }
        lines.add("Combat minutes by step: " + String.join(", ", minutes));

        lines.add("-- Focus and hidden meters --");
        // Two lines on purpose: Focus (the bar the player sees) and Flow (hidden) have similar names.
        float holdLeft = FocusCharge.holdSecondsLeft(target);
        lines.add("Focus (charge for the next hit): " + percent(data.getFocus())
            + (data.getFocus() > 0.0F
                ? (holdLeft > 0.0F ? ", keeps its level for " + oneDecimal(holdLeft) + " more s" : ", leaking")
                : "")
            + " (focus.holdSeconds = " + oneDecimal(SorceryConfig.FOCUS_HOLD_SECONDS.get().floatValue()) + ")");
        lines.add("Hidden meters: Flow " + percent(data.getFlow()) + ", Spark " + percent(data.getSpark()));
        lines.add(data.isInZone()
            ? "Zone: " + oneDecimal(inSeconds(data.getZoneTicksLeft())) + " s left, chains " + data.getZoneChains()
            : "Zone: not active");

        tell(context, String.join("\n", lines));
        return 1;
    }

    /**
     * {@code /sorcery config} when it reaches the server: typed in a server's console, or by a
     * player whose client did not open the settings screen. The numbers themselves are not
     * listed in chat any more; the screen and the file show them.
     */
    private static int configHelp(CommandContext<CommandSourceStack> context) {
        tell(context, "The mod's numbers are in the file config/" + SorceryConfig.FILE_NAME + " of the game or server folder; "
            + "the game reads it again when it is saved. In a singleplayer world the same values are on a screen: "
            + "type /sorcery config in the game, or open Mods > Epic Fight: Sorcery > Config.\n"
            + "Balance profile in use: " + BalanceProfile.describe(SorceryConfig.profile(), SorceryConfig.profileNumbers(SorceryConfig.profile()))
            + " Switch it with /sorcery config profile balanced|canon.");
        return 1;
    }

    // =====================================================================
    // setters
    // =====================================================================

    private static int setPath(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        String id = StringArgumentType.getString(context, "path");
        Optional<SorceryPath> path = SorceryPath.byId(id);
        if (path.isEmpty()) {
            return fail(context, "Unknown path \"" + id + "\". Use human or sorcerer.");
        }
        if (!path.get().playable()) {
            return fail(context, "The path " + id + " is locked in this version.");
        }
        SorceryData data = SorceryPlayers.get(target);
        if (path.get() == SorceryPath.SORCERER) {
            // The same call the real awakening uses, so a test Sorcerer also has Reinforcement.
            data.awaken();
            // And, like every new Sorcerer, with the reserve of cursed energy (step 2.4).
            CursedEnergy.fillToReserve(target);
        } else {
            data.setPath(path.get());
        }
        say(context, name(target) + " is now on the path " + path.get().id() + ".");
        return 1;
    }

    private static int setStage(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        String id = StringArgumentType.getString(context, "stage");
        Optional<StyleStep> step = StyleStep.byId(id);
        if (step.isEmpty()) {
            // Also the words of the old technique ladder (none, spark, control): the bare hands no longer read it.
            return fail(context, "Unknown step \"" + id + "\". Use lag, echo, rhythm or mastery.");
        }
        // Set without the announcement a step earned in a fight gets: this is a test tool.
        StyleLadder.set(target, step.get());
        say(context, "Step of " + name(target) + " on the style ladder set to " + step.get().id()
            + "; what counts toward the next step starts from zero. " + whatTheStepDoes(step.get()));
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

    private static int setStyle(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        String id = StringArgumentType.getString(context, "style");
        Optional<FightingStyle> style = FightingStyle.byId(id);
        if (style.isEmpty()) {
            return fail(context, "Unknown style \"" + id + "\". Use divergent, itadori, todo or mahito.");
        }
        SorceryData data = SorceryPlayers.get(target);
        data.setFightingStyle(style.get());
        // fist/SorcererFist sees the change in the next player tick and has Epic Fight send the new moves.
        say(context, "Fighting style of " + name(target) + " set to "
            + FightingStyleText.describe(style.get(), SorceryConfig.styleModifiers(style.get()), SorceryConfig.styleFinisher(style.get()))
            + (data.usesDivergentFist() ? "" : " It does nothing until " + name(target) + " is a Sorcerer."));
        return 1;
    }

    /** A few sentences for the tester: what a charged punch does at this step, with the numbers of the config. */
    private static String whatTheStepDoes(StyleStep step) {
        // The damage depends on the step and the balance profile: the energy of a full Focus at
        // this step, times the share of the Focus one punch takes when the Focus is full.
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        int impacts = StyleLadderRules.impacts(step, tuning.ladder());
        long neededPercent = Math.round(DivergentFistRules.focusNeeded(step, tuning) * 100.0);
        float spentFromFull = DivergentFistRules.planHit(step, 1.0F, true, true, false, tuning).focusSpent();
        long spentPercent = Math.round(spentFromFull * 100.0);
        return "A fist hit with the Focus at " + neededPercent + "% or more takes "
            + (spentPercent >= 100 ? "all of it" : spentPercent + "% of it")
            + ", so a full Focus holds " + impacts + (impacts == 1 ? " second impact" : " second impacts")
            + "; with less in the Focus the punch takes nothing. The second impact comes "
            + oneDecimal(SorceryConfig.DIVERGENT_DELAY_SECONDS.get().floatValue())
            + " s after the punch, deals " + oneDecimal(DivergentFistRules.impactDamage(step, spentFromFull, 1.0F, tuning))
            + " damage and stuns for " + oneDecimal(SorceryConfig.DIVERGENT_STUN_SECONDS.get().floatValue())
            + " s. A full Focus is worth " + oneDecimal(DivergentFistRules.energyDamage(step, tuning)) + " damage in all ("
            + SorceryConfig.profile().id() + " profile, before armor). The punch itself gets nothing from the Focus.";
    }

    private static int setCursedEnergy(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        float amount = FloatArgumentType.getFloat(context, "amount");
        SorceryPlayers.get(target).setCursedEnergy(amount);
        say(context, "Cursed energy of " + name(target) + " set to " + oneDecimal(amount) + ".");
        return 1;
    }

    private static int setFocus(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        // Typed in percent, like the bar shows it; kept as a share from 0 to 1.
        float value = FloatArgumentType.getFloat(context, "percent") / 100.0F;
        SorceryPlayers.get(target).setFocus(value);
        // A Focus set by command keeps its level for focus.holdSeconds, like a charged one.
        FocusCharge.heldFromNow(target);
        say(context, "Focus of " + name(target) + " set to " + percent(value) + ".");
        return 1;
    }

    private static int grantFeat(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        ResourceLocation id = featId(ResourceLocationArgument.getId(context, "feat"));
        Optional<Feat> feat = Feats.byId(id);
        if (feat.isEmpty()) {
            return fail(context, "Unknown feat " + shortName(id) + ". The feats are: " + joinIds(Feats.everyId()) + ".");
        }
        // The same grant a real feat uses, without its rules: recorded once, opens its step or
        // stage, sets the book's "!" and shows the toast.
        if (!FeatGrants.grant(target, feat.get())) {
            return fail(context, name(target) + " already has the feat " + shortName(id) + ".");
        }
        say(context, "Granted the feat " + shortName(id) + " to " + name(target) + ". It opens " + whatItOpens(feat.get()) + ".");
        return 1;
    }

    private static int revokeFeat(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        ResourceLocation feat = featId(ResourceLocationArgument.getId(context, "feat"));
        if (!SorceryPlayers.get(target).revokeFeat(feat)) {
            return fail(context, name(target) + " does not have the feat " + shortName(feat) + ".");
        }
        say(context, "Took the feat " + shortName(feat) + " back from " + name(target) + ". What it opened stays open; use /sorcery stats reset to start over.");
        return 1;
    }

    /**
     * The feat a typed name means. Minecraft reads a name without a namespace, such as
     * "ce_guard", as "minecraft:ce_guard"; no feat lives there, so it is taken as the mod's own.
     */
    private static ResourceLocation featId(ResourceLocation typed) {
        if (typed.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && Feats.byId(typed).isEmpty()) {
            return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, typed.getPath());
        }
        return typed;
    }

    /** "ce_guard" for the mod's own feats, the full id for another mod's. */
    private static String shortName(ResourceLocation id) {
        return id.getNamespace().equals(EpicFightSorcery.MOD_ID) ? id.getPath() : id.toString();
    }

    /** For the grant message: the CE step or technique stage a feat opens. */
    private static String whatItOpens(Feat feat) {
        if (feat.ceStep().isPresent()) {
            return "the CE step " + feat.ceStep().get().id();
        }
        if (feat.stage().isPresent()) {
            return "the technique stage " + feat.stage().get().id();
        }
        return "nothing";
    }

    private static String joinIds(List<ResourceLocation> ids) {
        List<String> texts = new ArrayList<>();
        for (ResourceLocation id : ids) {
            texts.add(shortName(id));
        }
        return String.join(", ", texts);
    }

    /**
     * The guard check: answers whether the player can block right now and whether CE Guard will
     * pay, line by line. Made for testing CE Guard, where little on screen shows that it ran;
     * the blocks themselves are lines of the fight log.
     */
    private static int debugGuard(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        List<String> lines = new ArrayList<>(GuardDebug.check(target));
        lines.add("Every block and who paid for it is in the fight log of " + name(target) + " while debug mode is on.");
        tell(context, String.join("\n", lines));
        return 1;
    }

    /**
     * Debug mode: the test panel with the mod's values on the HUD ({@code testui/TestUi}). It
     * starts on in the development run and off in a built jar; the switch is kept per player.
     */
    private static int debugOn(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        TestUi.setOn(target, true);
        say(context, "Debug mode is on for " + name(target) + ": the test panel shows the mod's values and the fight log shows every hit. "
            + "Progress counts in creative and on Peaceful too, with any mob, also one from a spawner or one that never attacked. "
            + "Each step still asks for its own goal, and the fight log says why a kill did not count. "
            + "The \"Arrange the interface\" key (F7 unless changed) frees the mouse for the buttons on both windows, "
            + "and arranges them, the bars and the combat icon. "
            + "/sorcery debug off hides the panel and the log and brings the limits of a real fight back.");
        return 1;
    }

    private static int debugOff(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        TestUi.setOn(target, false);
        say(context, "Debug mode is off for " + name(target) + ": no test panel and no fight log, and only a real fight counts for progress again (a mob that attacked you, not in creative). "
            + "Your arrangement of the screen is kept for when debug mode is on again.");
        return 1;
    }

    /**
     * Puts a training dummy in front of the player (see {@code dummy/TrainingDummy}): a husk
     * that stands still, never fights back and never dies. Hits on it are lines of the fight
     * log like any other hit, and it adds how long each stun lasted.
     */
    private static int debugDummy(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            // The dummy is a husk, and on Peaceful the game removes every monster at once.
            return fail(context, "A training dummy cannot stand on Peaceful difficulty: Minecraft removes it at once. "
                + "Use /difficulty easy first.");
        }
        if (TrainingDummy.spawnInFrontOf(target, TrainingDummy.Kind.ENDLESS) == null) {
            tell(context, "No training dummy could be placed in front of " + name(target) + ".");
            return 0;
        }
        say(context, "A training dummy stands in front of " + name(target) + ". It never moves, attacks or dies. "
            + "The fight log on your screen shows every hit on it, and how long each stun lasted (stuns that overlap are "
            + "counted as one, so punch once and wait to measure one). With debug mode on, hits on it count for the steps of the style ladder; "
            + "without it they do not, because it never attacks. For kills use /sorcery debug dummy mortal, or set a step "
            + "with /sorcery stage echo. Remove it with /sorcery debug dummy remove.");
        return 1;
    }

    private static int debugDummyMortal(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        return debugDummyThatDies(context, target, TrainingDummy.Kind.MORTAL);
    }

    private static int debugDummyCursed(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        return debugDummyThatDies(context, target, TrainingDummy.Kind.CURSED);
    }

    /** The dummy that can die (the author's request of 2026-12-22): the steps of the style ladder can be earned on it. */
    private static int debugDummyThatDies(CommandContext<CommandSourceStack> context, ServerPlayer target, TrainingDummy.Kind kind) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            return fail(context, "A training dummy cannot stand on Peaceful difficulty: Minecraft removes it at once. "
                + "Use /difficulty easy first.");
        }
        Husk dummy = TrainingDummy.spawnInFrontOf(target, kind);
        if (dummy == null) {
            tell(context, "No training dummy could be placed in front of " + name(target) + ".");
            return 0;
        }
        String what = kind == TrainingDummy.Kind.CURSED ? "A Cursed dummy that can die" : "A dummy that can die";
        say(context, what + " stands in front of " + name(target) + ", with " + oneDecimal(dummy.getMaxHealth())
            + " health. It never moves or attacks. Your hit on it starts a real fight with it, so hits and kills on it count "
            + "for the steps of the style ladder"
            + (kind == TrainingDummy.Kind.CURSED ? ", also the clean kill of a Cursed mob that Mastery asks for" : "")
            + "; in creative mode only while debug mode is on. " + oneDecimal(inSeconds(TrainingDummy.RESPAWN_TICKS)) + " seconds after it dies a new one stands at the same place. "
            + "Remove it with /sorcery debug dummy remove.");
        return 1;
    }

    /**
     * Lets the book show the goal of every step of the style ladder for this player, or hides
     * them again (plan decision 4.8). A normal client is told the next goal only.
     */
    private static int debugSteps(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        boolean showAll = !target.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS);
        target.setData(SorceryAttachments.SHOW_ALL_STYLE_GOALS, showAll);
        // The book reads the flag from the player data's packet, so send that packet again.
        SorceryPlayers.syncToAll(target);
        say(context, showAll
            ? "The book of " + name(target) + " now shows the goal of every step of the style ladder. Type it again to hide them."
            : "The book of " + name(target) + " shows only the goal of the next step again.");
        return 1;
    }

    private static int debugVoice(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        boolean always = LastWords.toggleAlways(target);
        say(context, (always
            ? "Every Cursed mob " + name(target) + " kills now says a line above the hotbar, a second or two after it dies. Type it again to make it rare again; a death or a relog does that too."
            : "Cursed mobs speak rarely to " + name(target) + " again.")
            + (SorceryConfig.HINTS_ENABLED.get() ? "" : " Hints are off in the config (hints.enabled), so nothing is said."));
        return 1;
    }

    private static int debugCharged(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        say(context, SpecialCharge.toggleForTest(target)
            ? "Todo's blow on the ground and his elbow drop now count as charged for " + name(target) + ", at no price: a wider splash, "
                + "and a wave when an enemy is in its reach. Type it again to stop; a death or a relog does that too."
            : "The specials of " + name(target) + " are plain again.");
        return 1;
    }

    private static int debugDummyRemove(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        int removed = TrainingDummy.removeNear(target.serverLevel(), target.position(), DUMMY_REMOVE_RADIUS);
        say(context, removed == 0
            ? "No training dummy within " + (int) DUMMY_REMOVE_RADIUS + " blocks of " + name(target) + "."
            : "Removed " + removed + (removed == 1 ? " training dummy" : " training dummies") + " near " + name(target) + ".");
        return removed;
    }

    private static int reset(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        SorceryPlayers.get(target).reset();
        say(context, "Sorcery data of " + name(target) + " reset: Human, nothing unlocked.");
        return 1;
    }

    // =====================================================================
    // small helpers
    // =====================================================================

    /**
     * Answers in chat after a change. The {@code true} also writes the line to the server log and
     * shows it to other operators, as vanilla does for commands that change something.
     */
    private static void say(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendSuccess(() -> Component.literal(text), true);
    }

    /** Answers only to whoever typed the command. For commands that just read, like stats. */
    private static void tell(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendSuccess(() -> Component.literal(text), false);
    }

    /** Answers with a red error line and returns 0, the "did nothing" result. */
    private static int fail(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendFailure(Component.literal(text));
        return 0;
    }

    private static String name(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    private static String percent(float fraction) {
        return NumberText.percent(fraction) + "%";
    }
}
