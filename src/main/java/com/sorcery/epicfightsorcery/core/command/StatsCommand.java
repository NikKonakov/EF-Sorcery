package com.sorcery.epicfightsorcery.core.command;

import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.name;
import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.percent;
import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.say;
import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.targeted;
import static com.sorcery.epicfightsorcery.core.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.core.text.NumberText.oneDecimal;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleText;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadder;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.progress.feat.Feats;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** {@code /sorcery stats}: every value of a player in chat, and {@code stats reset}: back to a brand new player. */
final class StatsCommand {
    private StatsCommand() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return targeted(Commands.literal("stats"), StatsCommand::stats)
            .then(targeted(Commands.literal("reset"), StatsCommand::reset));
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
        StyleLadderRules.Tuning ladder = SorceryConfig.DIVERGENT.styleLadderTuning();
        StyleStep step = data.getStyleStep();
        lines.add("Step on the style ladder: " + step.id() + " (" + StyleLadderRules.impacts(step, ladder)
            + (StyleLadderRules.impacts(step, ladder) == 1 ? " second impact" : " second impacts") + " per full Focus)");
        if (step.countedNext().isPresent()) {
            int minutesGoal = StyleLadderRules.combatMinutesGoal(step, ladder);
            lines.add("Next step, " + step.countedNext().get().id() + ": " + data.getStyleCount() + " of "
                + StyleLadderRules.goal(step, ladder, SpecialRules.all(data.getFightingStyle()).size())
                + " " + StyleLadder.goalWords(step)
                + (minutesGoal > 0 ? ", or " + oneDecimal(data.getStyleCombatMinutes(step)) + " of " + minutesGoal + " combat minutes at this step" : ""));
        } else {
            lines.add("Next step: " + (step == StyleStep.MASTERY ? "nothing is counted toward it" : "none, this is the last one"));
        }
        lines.add("Balance profile of the world: " + BalanceProfile.describe(SorceryConfig.BALANCE.profile(), SorceryConfig.BALANCE.profileNumbers(SorceryConfig.BALANCE.profile())));
        lines.add("Fighting style: " + FightingStyleText.describe(data.getFightingStyle(),
            SorceryConfig.styleModifiers(data.getFightingStyle()), SorceryConfig.STYLE.finisher(data.getFightingStyle()))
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
        float holdLeft = FocusCharge.holdSecondsLeft(target);
        lines.add("Focus (charge for the next hit): " + percent(data.getFocus())
            + (data.getFocus() > 0.0F
                ? (holdLeft > 0.0F ? ", keeps its level for " + oneDecimal(holdLeft) + " more s" : ", leaking")
                : "")
            + " (focus.holdSeconds = " + oneDecimal(SorceryConfig.ENERGY.focusHoldSeconds.get().floatValue()) + ")");
        lines.add("Black Flash gauge: " + percent(data.getFlow()));
        lines.add("Hidden meter: Spark " + percent(data.getSpark()));
        lines.add(data.isInZone()
            ? "Zone: " + oneDecimal(inSeconds(data.getZoneTicksLeft())) + " s left, Black Flashes in it: " + data.getZoneChains()
            : "Zone: not active");

        say(context, String.join("\n", lines));
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        SorceryPlayers.get(target).reset();
        say(context, "Sorcery data of " + name(target) + " reset: Human, nothing unlocked.");
        return 1;
    }
}
