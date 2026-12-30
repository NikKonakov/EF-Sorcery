package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import net.minecraft.server.level.ServerPlayer;

/**
 * "Does this special carry energy?": the one place that answers it, for the special of every style. The key, the step
 * of the style ladder and the Focus decide ({@link SpecialRules#carriesEnergy}); the step is a setting of the config,
 * {@code special.energyFrom}, and is Mastery by the author's rule. A special asks when it begins, one with a
 * strengthened form again for each press that is still in time ({@link Strengthened}), and the answer goes with it
 * ({@link SpecialBlows#beganWithEnergy}). Whoever builds another shape for a special with
 * energy asks that answer and not the key.
 * <p>
 * For the server, except where it says that any side may ask.
 */
public final class SpecialCharge {
    private SpecialCharge() {}

    /** Would this special of the player carry energy, if it began now? If not, it is plain, and the Focus and a press of the key stay. */
    static boolean carriesEnergy(ServerPlayer player, SpecialMove move) {
        return carriesEnergy(player, FocusCharge.asksEnergy(player), needed(player, move));
    }

    /**
     * Would it with the energy key on? He has the step for it, and the Focus holds the price.
     *
     * @param gained what the Focus holds only because of this special's own blow: that does not count
     */
    static boolean couldCarryEnergy(ServerPlayer player, SpecialMove move, float gained) {
        return carriesEnergy(player, true, needed(player, move) + gained);
    }

    /**
     * What the Focus has to hold for this special to carry energy at all, 0 to 1: one cell, as for a strengthened punch. Its blow has the late second
     * impact then. The new part that Focus makes of it costs what stands on its card ({@link #ofTheNewPart}).
     */
    static float needed(ServerPlayer player, SpecialMove move) {
        return priceOf(SorceryPlayers.get(player).getStyleStep(), SpecialCard.ONE_CELL, move.isLeap() && isTheNextLeapLate(player));
    }

    /** So many cells, as a share of the Focus at this step. Any side may ask. @param isLate he has called for it after a blow had met somebody ({@link LatePress#isLate}) */
    static float priceOf(StyleStep step, int cells, boolean isLate) {
        return StyleLadderRules.price(step, isLate ? cells + LatePress.cellsMore() : cells, SorceryConfig.DIVERGENT.styleLadderTuning());
    }

    /** What the Focus has to hold for the move that Focus makes of this one. */
    static float ofTheNewPart(ServerPlayer player, SpecialMove move, boolean isLate) {
        return priceOf(SorceryPlayers.get(player).getStyleStep(), SpecialCard.of(move).focusCells(), isLate);
    }

    private static boolean isTheNextLeapLate(ServerPlayer player) {
        return WhenFocusCounts.isCalledAfterTheHit(player, SpecialMoves.castOf(player));
    }

    /** What the special that runs takes for its energy, 0 to 1: its new part or its blow ({@link #cells}), and more when he has called for it late. */
    static float needed(ServerPlayer player, SpecialCast cast) {
        return priceOf(SorceryPlayers.get(player).getStyleStep(), cells(cast), LatePress.isLate(cast));
    }

    /** The cells that the energy of this special is worth: without what a late press costs more. */
    static int cells(SpecialCast cast) {
        return cast.form != null && cast.form.carriesTheEnergy() ? cast.form.cells(cast) : SpecialCard.ONE_CELL;
    }

    /** What a special with energy takes that has not begun yet. Any side may ask. @param asANewMove with all that Focus makes of it */
    static float priceBefore(StyleStep step, SpecialMove move, boolean asANewMove) {
        return priceOf(step, asANewMove ? SpecialCard.of(move).focusCells() : SpecialCard.ONE_CELL, false);
    }

    /**
     * The energy key is on, he has the step for it, and only the Focus is too low for this: he is told so.
     *
     * @param gained what the Focus holds only because of this special's own blow
     * @return true when that was the reason
     */
    static boolean tellsOfTooLittle(ServerPlayer player, float needed, float gained) {
        SorceryData data = SorceryPlayers.get(player);
        float held = Math.max(0.0F, data.getFocus() - gained);
        boolean tooLittle = FocusCharge.asksEnergy(player) && data.getStyleStep().isAtLeast(SorceryConfig.SPECIAL.energyFrom())
            && !SpecialRules.holds(held, needed);
        if (tooLittle) {
            FocusSignals.tooLittle(player, needed, held);
        }
        return tooLittle;
    }

    /** The same for any leap of the Trickster's chase: each needs one cell. */
    static boolean aLeapCarriesEnergy(ServerPlayer player) {
        return carriesEnergy(player, FocusCharge.asksEnergy(player), aLeap(player, isTheNextLeapLate(player)));
    }

    /** Would a leap carry energy with the energy key on? He has the step for it, and the Focus holds the cell for it. */
    static boolean aLeapCouldCarryEnergy(ServerPlayer player) {
        boolean isOn = FocusCharge.asksEnergy(player);
        return carriesEnergy(player, true, aLeap(player, isOn ? isTheNextLeapLate(player) : WhenFocusCounts.wouldBeCalledAfterTheHit(player, SpecialMoves.castOf(player))));
    }

    private static float aLeap(ServerPlayer player, boolean isLate) {
        return priceOf(SorceryPlayers.get(player).getStyleStep(), SpecialCard.ONE_CELL, isLate);
    }

    static boolean carriesEnergy(ServerPlayer player, boolean keyOn, float needed) {
        SorceryData data = SorceryPlayers.get(player);
        return SpecialRules.carriesEnergy(keyOn, data.getStyleStep(), SorceryConfig.SPECIAL.energyFrom(), data.getFocus(), needed);
    }

    /** For the fight log: why a special that began with the energy key on is plain. */
    static String whyPlain(ServerPlayer player) {
        StyleStep from = SorceryConfig.SPECIAL.energyFrom();
        return SorceryPlayers.get(player).getStyleStep().isAtLeast(from) ? "The special is plain: the Focus holds too little for it."
            : "The special is plain: specials carry energy from " + from.id() + " on. The Focus stays for the next blow.";
    }
}
