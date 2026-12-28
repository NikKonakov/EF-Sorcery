package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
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

    /** What the Focus has to hold for this special with energy, 0 to 1. */
    static float needed(ServerPlayer player, SpecialMove move) {
        return move.isLeap() ? priceOfALeap(false, isTheNextLeapLate(player)) : neededForABlow(SorceryPlayers.get(player).getStyleStep());
    }

    /** Every special but the Trickster's leaps: what the Focus has to hold. It takes all of it then. */
    private static float neededForABlow(StyleStep step) {
        return DivergentFistRules.focusNeeded(step, SorceryConfig.divergentTuning());
    }

    /**
     * What a leap of the Trickster takes from the Focus, 0 to 1 ({@link ChaseRules#price}). Any side may ask.
     *
     * @param withTheRush the push off the enemy together with the long rush out of it
     * @param isLate      he has called for it only after the blow before it had met somebody ({@link LatePress#isLate})
     */
    public static float priceOfALeap(boolean withTheRush, boolean isLate) {
        return ChaseRules.price(withTheRush, isLate ? LatePress.howMuchMore() : 1.0F, SorceryConfig.SPECIAL.chaseLimits());
    }

    private static boolean isTheNextLeapLate(ServerPlayer player) {
        return WhenFocusCounts.isCalledAfterTheHit(player, SpecialMoves.castOf(player));
    }

    /** The same for a special that has begun: a leap that he has called late costs more. A leap takes just that. */
    static float needed(ServerPlayer player, SpecialCast cast) {
        return cast.move.isLeap() ? priceOfALeap(false, LatePress.isLate(cast)) : neededForABlow(SorceryPlayers.get(player).getStyleStep());
    }

    /** On both sides, for what the screen says: does the Focus hold what the last hit of a series needs to be a Black Flash? Its energy is timed; in the Zone that is free. */
    public static boolean holdsForTheLastHit(SorceryView view) {
        return view.inZone() && SorceryConfig.FLASH.strengthenedFree.get() || SpecialRules.holds(view.focus(), neededForABlow(view.styleStep()));
    }

    /** What a special with energy takes that has not begun yet. Any side may ask. @param withTheRush of the Push Off, with all that Focus makes of it */
    static float priceBefore(StyleStep step, SpecialMove move, boolean withTheRush) {
        return move.isLeap() ? priceOfALeap(withTheRush && move == SpecialMove.CHASE_OFF, false) : neededForABlow(step);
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

    /** The same for any leap of the Trickster's chase: they all have one price. */
    static boolean aLeapCarriesEnergy(ServerPlayer player) {
        return carriesEnergy(player, FocusCharge.asksEnergy(player), priceOfALeap(false, isTheNextLeapLate(player)));
    }

    /** Would a leap carry energy with the energy key on? He has the step for it, and the Focus holds a leap's share. */
    static boolean aLeapCouldCarryEnergy(ServerPlayer player) {
        boolean isOn = FocusCharge.asksEnergy(player);
        return carriesEnergy(player, true, priceOfALeap(false, isOn ? isTheNextLeapLate(player) : WhenFocusCounts.wouldBeCalledAfterTheHit(player, SpecialMoves.castOf(player))));
    }

    private static boolean carriesEnergy(ServerPlayer player, boolean keyOn, float needed) {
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
