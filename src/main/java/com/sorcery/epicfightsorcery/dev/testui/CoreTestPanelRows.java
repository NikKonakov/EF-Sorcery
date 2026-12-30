package com.sorcery.epicfightsorcery.dev.testui;

import static com.sorcery.epicfightsorcery.dev.testui.TestPanel.percent;
import static com.sorcery.epicfightsorcery.core.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.core.text.NumberText.oneDecimal;
import static com.sorcery.epicfightsorcery.core.text.NumberText.twoDecimals;

import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlot;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.FightVerdict;
import com.sorcery.epicfightsorcery.combat.rules.Stamina;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.HitReport;
import com.sorcery.epicfightsorcery.progress.awakening.Reinforcement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The rows of the test panel for what the mod tracked when the panel was made: the player's
 * path, cursed energy, the Focus, the last hit given and taken, Epic Fight's own numbers and
 * the hidden meters. A later feature adds its own group from its own package
 * with {@link TestPanelSources#register}, as {@code combat/guard/GuardDebug} does for the guard; it
 * does not edit this class.
 * <p>
 * Every row is read from the class that owns the value, with the same calls
 * {@code /sorcery stats} makes. Names and values are short and plain on purpose: the panel is
 * read in the middle of a fight, and every letter makes it wider.
 * <p>
 * Left out on purpose: the config values (they do not change while playing;
 * {@code /sorcery config} opens the screen that shows them), the names of the feats (the panel shows how many;
 * {@code /sorcery stats} names them), and anything about other players or mobs.
 */
final class CoreTestPanelRows {
    private CoreTestPanelRows() {}

    static void register() {
        TestPanelSources.register(CoreTestPanelRows::player);
        TestPanelSources.register(CoreTestPanelRows::cursedEnergy);
        TestPanelSources.register(CoreTestPanelRows::focus);
        TestPanelSources.register(CoreTestPanelRows::lastHit);
        TestPanelSources.register(CoreTestPanelRows::epicFight);
        TestPanelSources.register(CoreTestPanelRows::hiddenMeters);
    }

    private static void player(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        List<String> steps = new ArrayList<>();
        for (CeStep step : data.getCeSteps()) {
            steps.add(step.id());
        }
        panel.section("Player")
            .row("Path", data.getPath().id())
            .row("Path chosen in book", yesNo(data.hasChosenPath()))
            .row("Relic eaten", yesNo(data.hasEatenRelic()))
            .row("Style step", data.getStyleStep().id())
            .row("CE steps", steps.isEmpty() ? "none" : String.join(", ", steps))
            .row("Feats", String.valueOf(data.getFeats().size()))
            .row("Book has news (!)", yesNo(data.hasUnseenProgress()))
            // Why "In combat" stays "no" and nothing is earned, or that only debug mode lifts the limits.
            .row("Fights count here", fightsCount(player));
    }

    /** Whether a fight counts for this player, and what stops it, or would without debug mode. */
    private static String fightsCount(ServerPlayer player) {
        FightVerdict verdict = CombatTracker.verdict(player);
        if (!verdict.counts()) {
            return "no: " + verdict.limit().words();
        }
        return verdict.onlyByDebugMode()
            ? "yes, only by debug mode (" + verdict.limit().words() + ")"
            : "yes, with any mob (debug mode)"; // The panel is sent only in debug mode.
    }

    private static void cursedEnergy(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            // A Human has no cursed energy; an empty group would only take room.
            return;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        int opponents = CombatTracker.opponents(player);
        String inCombat = "no";
        if (opponents > 0) {
            inCombat = "yes, " + opponents + (opponents == 1 ? " mob" : " mobs");
        } else if (CombatTracker.isInCombat(player)) {
            // No open fight: a mob they were fighting just died, or one that is after them is still near.
            inCombat = "yes, " + oneDecimal(inSeconds(CombatTracker.lingerTicksLeft(player))) + " s left";
        }
        panel.section("Cursed energy")
            .fightRow("CE", oneDecimal(data.getCursedEnergy()) + " / " + oneDecimal(SorceryConfig.BALANCE.number(ProfileNumber.CE_CAPACITY)))
            .row("Reserve", oneDecimal(CursedEnergy.reserveOf(player)))
            .row("Armor", player.getArmorValue() + ", CE works x"
                + twoDecimals(CeModel.armorStrength(player.getArmorValue(), tuning)))
            .fightRow("In combat", inCombat)
            // One profile for the whole world; these numbers come from it.
            .row("Balance profile", SorceryConfig.BALANCE.profile().id() + ": CE x" + twoDecimals(tuning.gainPerDamageDealt())
                + " of damage dealt, x" + twoDecimals(tuning.gainPerDamageTaken()) + " of damage taken")
            .row("Fist at this step", "x" + twoDecimals(SorceryConfig.BALANCE.punchFactor(data.getStyleStep())) + ": a plain punch takes "
                + twoDecimals(SorceryConfig.BALANCE.plainPunch(data.getFightingStyle(), data.getStyleStep())));
    }

    private static void focus(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        String hand = switch (FocusCharge.carrierOf(player.getMainHandItem())) {
            case FIST -> EmptySlot.isChosen(player) ? "a fist, in the empty slot" : "a fist";
            case WEAPON -> "a weapon";
            case UNBREAKABLE_WEAPON -> "a weapon that cannot break";
        };
        panel.section("Focus")
            .fightRow("Focus", percent(data.getFocus()))
            .fightRow("Focus cells", oneDecimal(StyleLadderRules.cellsOf(data.getStyleStep(), data.getFocus(), SorceryConfig.DIVERGENT.styleLadderTuning()))
                + " of " + StyleLadderRules.cells(data.getStyleStep(), SorceryConfig.DIVERGENT.styleLadderTuning()))
            .fightRow("Focus holds for", focusHold(player, data))
            // Decides what a blow with energy does: a fist sends a second impact, a weapon hits harder itself.
            .row("The hand counts as", hand)
            .row("Fist bonus applies", yesNo(Reinforcement.appliesTo(player)))
            .row("Energy key", FocusCharge.keyWords(player))
            .row("Stance wind-up", FocusCharge.isInStanceWindup(player) ? percent(FocusCharge.stanceProgress(player)) : "no");
    }

    /** After charging the Focus keeps its level for a while and only then leaks ({@code focus.holdSeconds}). */
    private static String focusHold(ServerPlayer player, SorceryData data) {
        if (!(data.getFocus() > 0.0F)) {
            return "empty";
        }
        float seconds = FocusCharge.holdSecondsLeft(player);
        return seconds > 0.0F ? oneDecimal(seconds) + " s" : "0 s, leaking";
    }

    private static void lastHit(ServerPlayer player, TestPanel.Builder panel) {
        long now = player.level().getGameTime();
        // A Human has no cursed energy, so the rows about it would only show a leftover number.
        boolean sorcerer = SorceryPlayers.get(player).isSorcerer();
        panel.section("Last hit");
        HitReport.LastHit hit = HitReport.lastHit(player);
        if (hit == null) {
            panel.fightRow("Hit", "none yet");
        } else {
            panel.fightRow("Hit", oneDecimal(hit.damage()) + " damage to " + hit.targetName() + ", " + secondsAgo(now, hit.gameTime()))
                // A fist's charge adds nothing to the punch: it shows up under "Last impact".
                .row("Charge", hit.charged()
                    ? "Focus " + percent(hit.focusSpent()) + " spent, +" + oneDecimal(hit.extraDamage()) + " on the hit"
                    : "none spent");
            if (sorcerer) {
                panel.row("CE from the hit", oneDecimal(hit.ceBefore()) + " -> " + oneDecimal(hit.ceAfter()));
            }
        }
        HitReport.LastHitTaken taken = HitReport.lastHitTaken(player);
        if (taken == null) {
            panel.row("Hit taken", "none yet");
        } else {
            panel.row("Hit taken", oneDecimal(taken.damage()) + " damage from " + taken.attackerName() + ", " + secondsAgo(now, taken.gameTime()));
            if (sorcerer) {
                panel.row("CE from the hit taken", oneDecimal(taken.ceBefore()) + " -> " + oneDecimal(taken.ceAfter()));
            }
        }
    }

    private static void epicFight(ServerPlayer player, TestPanel.Builder panel) {
        panel.section("Epic Fight")
            .row("Health", oneDecimal(player.getHealth()) + " / " + oneDecimal(player.getMaxHealth()));
        // Null for a player Epic Fight has not set up yet, for example in the first tick after joining.
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            panel.row("Epic Fight", "not ready for this player yet");
            return;
        }
        // getAttackSpeed asks Epic Fight's listeners for their modifiers, as every swing does. It changes nothing.
        panel.row("Battle mode", patch.isEpicFightMode() ? "on" : "off")
            .row("Stamina", oneDecimal(patch.getStamina()) + " / " + oneDecimal(patch.getMaxStamina()))
            .row("Max stamina", oneDecimal(patch.getMaxStamina()) + ", " + oneDecimal((float) Stamina.fromTheStep(player)) + " of it from the step and the profile")
            .row("Attack speed", twoDecimals(patch.getAttackSpeed(InteractionHand.MAIN_HAND)) + " per second");
    }

    private static void hiddenMeters(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        List<String> minutes = new ArrayList<>();
        for (StyleStep step : StyleStep.values()) {
            if (data.getStyleCombatTicks(step) > 0) {
                minutes.add(oneDecimal(data.getStyleCombatMinutes(step)) + " at " + step.id());
            }
        }
        panel.section("Hidden meters")
            .row("Combat minutes", minutes.isEmpty() ? "none yet" : String.join(", ", minutes));
    }

    private static String secondsAgo(long now, long then) {
        return oneDecimal(inSeconds(Math.max(0L, now - then))) + " s ago";
    }

    private static String yesNo(boolean value) {
        return value ? "yes" : "no";
    }
}
