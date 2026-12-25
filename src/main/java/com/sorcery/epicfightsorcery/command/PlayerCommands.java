package com.sorcery.epicfightsorcery.command;

import static com.sorcery.epicfightsorcery.command.CommandAnswers.choice;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.fail;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.name;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.percent;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.say;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.targeted;
import static com.sorcery.epicfightsorcery.text.NumberText.oneDecimal;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.feat.Feat;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.feat.Feats;
import com.sorcery.epicfightsorcery.fist.FightingStyleText;
import com.sorcery.epicfightsorcery.fist.StyleLadder;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The commands that set one value of a player: path, stage, style, energy, Focus and feats.
 * <p>
 * They only change the stored value. They do not play effects or run the rules that normally lead to
 * it, which is what makes them useful for testing one feature alone. There is no command for the
 * hidden meters (Flow, Spark, Zone); a test sets them on the player's data directly.
 */
final class PlayerCommands {
    private PlayerCommands() {}

    static List<LiteralArgumentBuilder<CommandSourceStack>> build() {
        return List.of(
            // A path that is only shown as locked in this version is not among the names.
            choice("path", named(SorceryPath::id, Arrays.stream(SorceryPath.values()).filter(SorceryPath::playable).toList()),
                PlayerCommands::setPath),
            // The word is "stage" (the author's command scheme); what it sets is the step on the style ladder.
            choice("stage", named(StyleStep::id, List.of(StyleStep.values())), PlayerCommands::setStage),
            choice("melee", named(FightingStyle::id, List.of(FightingStyle.values())), PlayerCommands::setStyle),
            Commands.literal("energy")
                .then(targeted(Commands.argument("amount", FloatArgumentType.floatArg(0.0F)), PlayerCommands::setCursedEnergy))
                // The word "focus" is tried before a number, so the two cannot be mixed up.
                .then(Commands.literal("focus").then(targeted(
                    Commands.argument("percent", FloatArgumentType.floatArg(0.0F, 100.0F)), PlayerCommands::setFocus))),
            Commands.literal("feats")
                .then(Commands.literal("grant").then(targeted(
                    Commands.argument("feat", ResourceLocationArgument.id()).suggests(FEAT_SUGGESTIONS), PlayerCommands::grantFeat)))
                .then(Commands.literal("revoke").then(targeted(
                    Commands.argument("feat", ResourceLocationArgument.id()).suggests(FEAT_SUGGESTIONS), PlayerCommands::revokeFeat))));
    }

    private static <T> Map<String, T> named(Function<T, String> name, List<T> values) {
        Map<String, T> named = new LinkedHashMap<>();
        values.forEach(value -> named.put(name.apply(value), value));
        return named;
    }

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

    private static int setPath(CommandContext<CommandSourceStack> context, ServerPlayer target, SorceryPath path) {
        SorceryData data = SorceryPlayers.get(target);
        if (path == SorceryPath.SORCERER) {
            // The same call the real awakening uses, so a test Sorcerer also has Reinforcement.
            data.awaken();
            // And, like every new Sorcerer, with the reserve of cursed energy (step 2.4).
            CursedEnergy.fillToReserve(target);
        } else {
            data.setPath(path);
        }
        say(context, name(target) + " is now on the path " + path.id() + ".");
        return 1;
    }

    private static int setStage(CommandContext<CommandSourceStack> context, ServerPlayer target, StyleStep step) {
        // Set without the announcement a step earned in a fight gets: this is a test tool.
        StyleLadder.set(target, step);
        say(context, "Step of " + name(target) + " on the style ladder set to " + step.id()
            + "; what counts toward the next step starts from zero. " + whatTheStepDoes(step));
        return 1;
    }

    private static int setStyle(CommandContext<CommandSourceStack> context, ServerPlayer target, FightingStyle style) {
        SorceryData data = SorceryPlayers.get(target);
        data.setFightingStyle(style);
        // fist/SorcererFist sees the change in the next player tick and has Epic Fight send the new moves.
        say(context, "Fighting style of " + name(target) + " set to "
            + FightingStyleText.describe(style, SorceryConfig.styleModifiers(style), SorceryConfig.styleFinisher(style))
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
}
