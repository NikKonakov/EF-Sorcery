package com.sorcery.epicfightsorcery.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.ce.HitReport;
import com.sorcery.epicfightsorcery.cemoves.GuardDebug;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.fist.FightingStyleText;
import com.sorcery.epicfightsorcery.feat.Feat;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.feat.Feats;
import com.sorcery.epicfightsorcery.testui.TestUi;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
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
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * The {@code /sorcery} command (roadmap step 1.4): the admin's and the developer's window into
 * values the game never shows.
 * <p>
 * Every subcommand needs permission level 2, the level of a singleplayer world with cheats on
 * or a server operator. The check sits on the root word and again on every first word after it,
 * see {@link #OPERATOR}. A subcommand that works on a player takes the player's name as an
 * optional last argument; without it, it works on whoever typed the command.
 * <pre>
 * /sorcery inspect [player]                       every value of the player's Sorcery data
 * /sorcery config                                 every config value as the game sees it now
 * /sorcery set path &lt;human|sorcerer&gt; [player]
 * /sorcery set stage &lt;none|spark|control|mastery|maximum&gt; [player]
 * /sorcery set style &lt;divergent|itadori|todo|mahito&gt; [player]   the fighting style of a Sorcerer's bare hands
 * /sorcery set ce &lt;amount&gt; [player]
 * /sorcery set focus|flow|spark &lt;0..1&gt; [player]
 * /sorcery set zone &lt;seconds&gt; [player]
 * /sorcery feat grant &lt;id&gt; [player]                grants a feat of the registry: toast, "!", and its step or stage opens
 * /sorcery feat revoke &lt;id&gt; [player]               takes a feat back; what it opened stays open
 * /sorcery cestep unlock &lt;step&gt; [player]          opens one CE step without its feat, for testing
 * /sorcery debug on [player]                      debug mode: the test panel with the mod's values on the HUD
 * /sorcery debug off [player]                     no test panel
 * /sorcery debug fill [player]                    recognisable test values in every field
 * /sorcery debug hits [player]                    a chat line for every melee hit, on or off
 * /sorcery debug guard [player]                   can the player block now, and will CE Guard pay; chat lines on
 * /sorcery debug guard off [player]               chat lines off
 * /sorcery debug dummy [player]                   a training dummy in front of the player: stands still, never dies, reports hits and stuns
 * /sorcery debug dummy remove [player]            removes the training dummies within 64 blocks of the player
 * /sorcery reset [player]                         back to a brand new player
 * </pre>
 * The setters only change the stored values. They do not play effects or run the rules that
 * normally lead to a value, which is what makes them useful for testing one feature alone.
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

    private static final SuggestionProvider<CommandSourceStack> STAGE_SUGGESTIONS = (context, builder) -> {
        List<String> ids = new ArrayList<>();
        for (TechniqueStage stage : TechniqueStage.values()) {
            ids.add(stage.id());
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
     * Offers the feats of the feat registry (step 2.3) while typing. Type the id in full:
     * "ce_guard" alone would be read as "minecraft:ce_guard", which is not a feat.
     */
    private static final SuggestionProvider<CommandSourceStack> FEAT_SUGGESTIONS =
        (context, builder) -> SharedSuggestionProvider.suggestResource(Feats.ids(), builder);

    /** Offers the four CE step names while typing. */
    private static final SuggestionProvider<CommandSourceStack> CE_STEP_SUGGESTIONS = (context, builder) -> {
        List<String> ids = new ArrayList<>();
        for (CeStep step : CeStep.values()) {
            ids.add(step.id());
        }
        return SharedSuggestionProvider.suggest(ids, builder);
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
        dispatcher.register(Commands.literal("sorcery")
            .requires(OPERATOR)
            .then(targeted(Commands.literal("inspect").requires(OPERATOR), SorceryCommand::inspect))
            .then(Commands.literal("config").requires(OPERATOR).executes(SorceryCommand::showConfig))
            .then(Commands.literal("set").requires(OPERATOR)
                .then(Commands.literal("path").then(targeted(
                    Commands.argument("path", StringArgumentType.word()).suggests(PATH_SUGGESTIONS),
                    SorceryCommand::setPath)))
                .then(Commands.literal("stage").then(targeted(
                    Commands.argument("stage", StringArgumentType.word()).suggests(STAGE_SUGGESTIONS),
                    SorceryCommand::setStage)))
                .then(Commands.literal("style").then(targeted(
                    Commands.argument("style", StringArgumentType.word()).suggests(STYLE_SUGGESTIONS),
                    SorceryCommand::setStyle)))
                .then(Commands.literal("ce").then(targeted(
                    Commands.argument("amount", FloatArgumentType.floatArg(0.0F)),
                    SorceryCommand::setCursedEnergy)))
                .then(Commands.literal("focus").then(targeted(
                    Commands.argument("value", FloatArgumentType.floatArg(0.0F, 1.0F)),
                    SorceryCommand::setFocus)))
                .then(Commands.literal("flow").then(targeted(
                    Commands.argument("value", FloatArgumentType.floatArg(0.0F, 1.0F)),
                    SorceryCommand::setFlow)))
                .then(Commands.literal("spark").then(targeted(
                    Commands.argument("value", FloatArgumentType.floatArg(0.0F, 1.0F)),
                    SorceryCommand::setSpark)))
                .then(Commands.literal("zone").then(targeted(
                    Commands.argument("seconds", FloatArgumentType.floatArg(0.0F, 3600.0F)),
                    SorceryCommand::setZone))))
            .then(Commands.literal("feat").requires(OPERATOR)
                .then(Commands.literal("grant").then(targeted(
                    Commands.argument("feat", ResourceLocationArgument.id()).suggests(FEAT_SUGGESTIONS),
                    SorceryCommand::grantFeat)))
                .then(Commands.literal("revoke").then(targeted(
                    Commands.argument("feat", ResourceLocationArgument.id()).suggests(FEAT_SUGGESTIONS),
                    SorceryCommand::revokeFeat))))
            .then(Commands.literal("cestep").requires(OPERATOR)
                .then(Commands.literal("unlock").then(targeted(
                    Commands.argument("step", StringArgumentType.word()).suggests(CE_STEP_SUGGESTIONS),
                    SorceryCommand::unlockCeStep))))
            .then(Commands.literal("debug").requires(OPERATOR)
                .then(targeted(Commands.literal("on"), SorceryCommand::debugOn))
                .then(targeted(Commands.literal("off"), SorceryCommand::debugOff))
                .then(targeted(Commands.literal("fill"), SorceryCommand::debugFill))
                .then(targeted(Commands.literal("hits"), SorceryCommand::debugHits))
                .then(targeted(Commands.literal("guard"), SorceryCommand::debugGuard)
                    .then(targeted(Commands.literal("off"), SorceryCommand::debugGuardOff)))
                .then(targeted(Commands.literal("dummy"), SorceryCommand::debugDummy)
                    .then(targeted(Commands.literal("remove"), SorceryCommand::debugDummyRemove))))
            .then(targeted(Commands.literal("reset").requires(OPERATOR), SorceryCommand::reset)));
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
    // inspect and config
    // =====================================================================

    private static int inspect(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        SorceryData data = SorceryPlayers.get(target);
        List<String> lines = new ArrayList<>();
        lines.add("Sorcery data of " + target.getGameProfile().getName());
        lines.add("Path: " + data.getPath().id() + (data.hasChosenPath() ? " (chosen in the book)" : " (no book choice yet)"));
        lines.add("Cursed energy: " + oneDecimal(data.getCursedEnergy()));
        lines.add("Relic eaten: " + (data.hasEatenRelic() ? "yes" : "no"));

        List<String> stepIds = new ArrayList<>();
        for (CeStep step : data.getCeSteps()) {
            stepIds.add(step.id());
        }
        lines.add("CE steps: " + (stepIds.isEmpty() ? "none" : String.join(", ", stepIds)));

        lines.add("Technique stage: " + data.getTechniqueStage().id());
        lines.add("Fighting style: " + FightingStyleText.describe(data.getFightingStyle(),
            SorceryConfig.styleModifiers(data.getFightingStyle()), SorceryConfig.styleFinisher(data.getFightingStyle()))
            + (data.usesDivergentFist() ? "" : " Not in use: a style shapes a Sorcerer's bare hands only."));
        lines.add("Kills by the technique's second impact at Spark: " + data.getTechniqueKills()
            + " (Control opens at " + SorceryConfig.LADDER_CONTROL_SPARK_KILLS.get() + ", or after "
            + SorceryConfig.LADDER_CONTROL_COMBAT_MINUTES.get() + " combat minutes at Spark)");

        List<String> featIds = new ArrayList<>();
        for (ResourceLocation feat : data.getFeats()) {
            featIds.add(feat.toString());
        }
        lines.add("Feats (" + featIds.size() + "): " + (featIds.isEmpty() ? "none" : String.join(", ", featIds)));
        lines.add("Unseen progress (the book's \"!\"): " + (data.hasUnseenProgress() ? "yes" : "no"));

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
        for (TechniqueStage stage : TechniqueStage.values()) {
            minutes.add(stage.id() + " " + oneDecimal(data.getCombatMinutes(stage)));
        }
        lines.add("Combat minutes: " + String.join(", ", minutes));

        // Two lines on purpose: Focus (the bar the player sees) and Flow (hidden) have similar names.
        float holdLeft = FocusCharge.holdSecondsLeft(target);
        lines.add("Focus (charge for the next hit): " + percent(data.getFocus())
            + (data.getFocus() > 0.0F
                ? (holdLeft > 0.0F ? ", keeps its level for " + oneDecimal(holdLeft) + " more s" : ", leaking")
                : "")
            + " (focus.holdSeconds = " + oneDecimal(SorceryConfig.FOCUS_HOLD_SECONDS.get().floatValue()) + ")");
        lines.add("Hidden meters: Flow " + percent(data.getFlow()) + ", Spark " + percent(data.getSpark()));
        lines.add(data.isInZone()
            ? "Zone: " + oneDecimal(data.getZoneTicksLeft() / 20.0F) + " s left, chains " + data.getZoneChains()
            : "Zone: not active");

        tell(context, String.join("\n", lines));
        return 1;
    }

    private static int showConfig(CommandContext<CommandSourceStack> context) {
        List<String> lines = new ArrayList<>();
        lines.add("Sorcery config (" + SorceryConfig.all().size() + " values)");
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            Object current = value.get();
            Object byDefault = value.getDefault();
            String line = SorceryConfig.keyOf(value) + " = " + current;
            if (!Objects.equals(current, byDefault)) {
                // Makes an edited value easy to spot in a long list.
                line += "  (changed, default " + byDefault + ")";
            }
            lines.add(line);
        }
        tell(context, String.join("\n", lines));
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
        Optional<TechniqueStage> stage = TechniqueStage.byId(id);
        if (stage.isEmpty()) {
            return fail(context, "Unknown stage \"" + id + "\". Use none, spark, control, mastery or maximum.");
        }
        SorceryPlayers.get(target).setTechniqueStage(stage.get());
        say(context, "Technique stage of " + name(target) + " set to " + stage.get().id() + ". " + whatTheStageDoes(stage.get()));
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

    /** One sentence for the tester: what Divergent Fist does at this stage, with the numbers of the config. */
    private static String whatTheStageDoes(TechniqueStage stage) {
        long sparkPercent = Math.round(SorceryConfig.DIVERGENT_SPARK_MIN_FOCUS.get() * 100.0);
        long controlPercent = Math.round(SorceryConfig.DIVERGENT_CONTROL_FOCUS_COST.get() * 100.0);
        long sparkCostPercent = Math.round(SorceryConfig.DIVERGENT_SPARK_FOCUS_COST.get() * 100.0);
        // What the technique is: the same at every stage that fires it.
        String secondImpact = " The second impact comes " + oneDecimal(SorceryConfig.DIVERGENT_DELAY_SECONDS.get().floatValue())
            + " s after the punch, deals " + oneDecimal(SorceryConfig.DIVERGENT_IMPACT_DAMAGE.get().floatValue())
            + " damage and stuns for " + oneDecimal(SorceryConfig.DIVERGENT_STUN_SECONDS.get().floatValue()) + " s.";
        return switch (stage) {
            case NONE -> "Divergent Fist does not fire; a hit spends the whole Focus for damage only.";
            case SPARK -> "Divergent Fist fires on a fist hit with the Focus at " + sparkPercent + "% or more, and takes "
                + (sparkCostPercent >= 100 ? "all of it." : sparkCostPercent + "% of it.") + secondImpact;
            case CONTROL -> "Divergent Fist fires on a fist hit with the Focus at " + controlPercent + "% or more, and takes only " + controlPercent + "%." + secondImpact;
            case MASTERY, MAXIMUM -> "This stage is not built yet: Divergent Fist works as at Control." + secondImpact;
        };
    }

    private static int setCursedEnergy(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        float amount = FloatArgumentType.getFloat(context, "amount");
        SorceryPlayers.get(target).setCursedEnergy(amount);
        say(context, "Cursed energy of " + name(target) + " set to " + oneDecimal(amount) + ".");
        return 1;
    }

    private static int setFocus(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        float value = FloatArgumentType.getFloat(context, "value");
        SorceryPlayers.get(target).setFocus(value);
        // A Focus set by command keeps its level for focus.holdSeconds, like a charged one.
        FocusCharge.heldFromNow(target);
        say(context, "Focus of " + name(target) + " set to " + percent(value) + ".");
        return 1;
    }

    private static int setFlow(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        float value = FloatArgumentType.getFloat(context, "value");
        SorceryPlayers.get(target).setFlow(value);
        say(context, "Flow of " + name(target) + " set to " + percent(value) + ".");
        return 1;
    }

    private static int setSpark(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        float value = FloatArgumentType.getFloat(context, "value");
        SorceryPlayers.get(target).setSpark(value);
        say(context, "Spark of " + name(target) + " set to " + percent(value) + ".");
        return 1;
    }

    private static int setZone(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        float seconds = FloatArgumentType.getFloat(context, "seconds");
        SorceryData data = SorceryPlayers.get(target);
        // 20 game ticks are one second. The chain count is kept as it was.
        data.setZone(Math.round(seconds * 20.0F), data.getZoneChains());
        say(context, "Zone of " + name(target) + " set to " + oneDecimal(seconds) + " s. This sets the timer only; no effects play.");
        return 1;
    }

    private static int grantFeat(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        ResourceLocation id = ResourceLocationArgument.getId(context, "feat");
        Optional<Feat> feat = Feats.byId(id);
        if (feat.isEmpty()) {
            return fail(context, "Unknown feat " + id + ". The feats are: " + joinIds(Feats.ids()) + ".");
        }
        // The same grant a real feat uses, without its rules: recorded once, opens its step or
        // stage, sets the book's "!" and shows the toast.
        if (!FeatGrants.grant(target, feat.get())) {
            return fail(context, name(target) + " already has the feat " + id + ".");
        }
        say(context, "Granted the feat " + id + " to " + name(target) + ". It opens " + whatItOpens(feat.get()) + ".");
        return 1;
    }

    private static int revokeFeat(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        ResourceLocation feat = ResourceLocationArgument.getId(context, "feat");
        if (!SorceryPlayers.get(target).revokeFeat(feat)) {
            return fail(context, name(target) + " does not have the feat " + feat + ".");
        }
        say(context, "Took the feat " + feat + " back from " + name(target) + ". What it opened stays open; use /sorcery reset to start over.");
        return 1;
    }

    /**
     * Opens one CE step and nothing else: no feat is recorded and the path is not changed. It
     * exists so that a step such as CE Guard can be tested without earning its feat first.
     * There is no "lock": {@code /sorcery reset} takes every step back.
     */
    private static int unlockCeStep(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        String id = StringArgumentType.getString(context, "step");
        Optional<CeStep> step = CeStep.byId(id);
        if (step.isEmpty()) {
            return fail(context, "Unknown CE step \"" + id + "\". Use reinforcement, ce_guard, ce_rush or black_flash.");
        }
        if (!SorceryPlayers.get(target).unlockCeStep(step.get())) {
            return fail(context, name(target) + " already has the CE step " + step.get().id() + ".");
        }
        say(context, "Opened the CE step " + step.get().id() + " for " + name(target) + ".");
        return 1;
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
            texts.add(id.toString());
        }
        return String.join(", ", texts);
    }

    private static int debugFill(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        SorceryPlayers.get(target).debugFill();
        FocusCharge.heldFromNow(target);
        say(context, "Filled every Sorcery value of " + name(target) + " with test data. Check it with /sorcery inspect.");
        return 1;
    }

    /**
     * The guard check: answers whether the player can block right now and whether CE Guard will
     * pay, line by line, and switches on chat lines for that player's guards, blocks and Focus
     * payments. Made for testing CE Guard, where nothing else on screen shows that it ran.
     */
    private static int debugGuard(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        GuardDebug.setWatching(target, true);
        List<String> lines = new ArrayList<>(GuardDebug.check(target));
        lines.add("Guard messages in the chat of " + name(target) + ": ON. Turn them off with /sorcery debug guard off");
        tell(context, String.join("\n", lines));
        return 1;
    }

    private static int debugGuardOff(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        GuardDebug.setWatching(target, false);
        tell(context, "Guard messages in the chat of " + name(target) + ": off.");
        return 1;
    }

    /**
     * Debug mode: the test panel with the mod's values on the HUD ({@code testui/TestUi}). It
     * starts on in the development run and off in a built jar; the switch is kept per player.
     */
    private static int debugOn(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        TestUi.setOn(target, true);
        say(context, "Debug mode is on for " + name(target) + ": the test panel shows the mod's values. "
            + "Press the \"Move the test UI\" key (F7 unless changed) to drag the panel, the bars and the combat label. "
            + "/sorcery debug off hides the panel."
            + (TestUi.shows(target) ? ""
                : " " + name(target) + " will not see it: in a built jar the panel is only sent to a player who may use /sorcery."));
        return 1;
    }

    private static int debugOff(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        TestUi.setOn(target, false);
        say(context, "Debug mode is off for " + name(target) + ": no test panel, and nothing of it is sent. "
            + "Parts you moved stay where you put them.");
        return 1;
    }

    /** Switches the chat line about every melee hit on or off (see {@code ce/HitReport}). */
    private static int debugHits(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        boolean on = HitReport.toggleDebug(target);
        say(context, on
            ? name(target) + " now gets a chat line for every melee hit: damage, what the Focus added, cursed energy before and after. Run the command again to switch it off."
            : "The chat line for every melee hit is off for " + name(target) + ".");
        return 1;
    }

    /**
     * Puts a training dummy in front of the player (see {@code dummy/TrainingDummy}): a husk
     * that stands still, never fights back and never dies, and tells whoever hits it the damage
     * of every hit, when the second impact came and how long a stun lasted.
     */
    private static int debugDummy(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            // The dummy is a husk, and on Peaceful the game removes every monster at once.
            return fail(context, "A training dummy cannot stand on Peaceful difficulty: Minecraft removes it at once. "
                + "Use /difficulty easy first.");
        }
        if (TrainingDummy.spawnInFrontOf(target) == null) {
            tell(context, "No training dummy could be placed in front of " + name(target) + ".");
            return 0;
        }
        say(context, "A training dummy stands in front of " + name(target) + ". It never moves, attacks or dies. "
            + "Whoever hits it reads in chat: the damage and the move of every hit, how long after its punch a second "
            + "impact came, and how long each stun lasted (stuns that overlap are counted as one, so punch once and wait "
            + "to measure one). It never attacks, so no \"real fight\" starts on it and no feat is earned: "
            + "set the stage first with /sorcery set stage spark. Remove it with /sorcery debug dummy remove.");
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

    /** Answers only to whoever typed the command. For commands that just read, like inspect. */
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

    /** Locale.ROOT keeps the decimal point a point on every computer. */
    private static String oneDecimal(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String percent(float fraction) {
        return Math.round(fraction * 100.0F) + "%";
    }
}
