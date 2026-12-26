package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import net.minecraft.server.level.ServerPlayer;

/**
 * "Does this special carry energy?": the one place that answers it, for the special of every style. The key, the step
 * of the style ladder and the Focus decide ({@link SpecialRules#carriesEnergy}); the step is a setting of the config,
 * {@code special.energyFrom}, and is Mastery by the author's rule. A special asks when it begins, one with a
 * strengthened form again for each press that is still in time ({@link Strengthened}), and the answer goes with it
 * ({@link SpecialBlows#beganWithEnergy}). Whoever builds another shape for a special with
 * energy asks that answer and not the key.
 * <p>
 * The first such shape, the Powerhouse's blow on the ground that is wider and tears a wave out of the floor ({@link GroundWave}),
 * is prepared but not switched on (roadmap question 148). Until it is, only the test command
 * {@code /sorcery test charged} gives it, and it costs nothing: {@link #isCharged}, {@link #pay}.
 * <p>
 * Server only.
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

    private static float needed(ServerPlayer player, SpecialMove move) {
        return move.isLeap() ? SorceryConfig.SPECIAL.chaseLimits().focusShare()
            : DivergentFistRules.focusNeeded(SorceryPlayers.get(player).getStyleStep(), SorceryConfig.divergentTuning());
    }

    /** The same for any leap of the Trickster's chase: they all have one price. */
    static boolean aLeapCarriesEnergy(ServerPlayer player) {
        return carriesEnergy(player, FocusCharge.asksEnergy(player), SorceryConfig.SPECIAL.chaseLimits().focusShare());
    }

    /** Would a leap carry energy with the energy key on? He has the step for it, and the Focus holds a leap's share. */
    static boolean aLeapCouldCarryEnergy(ServerPlayer player) {
        return carriesEnergy(player, true, SorceryConfig.SPECIAL.chaseLimits().focusShare());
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

    /** Does the Powerhouse's blow on the ground that lands now have its shape with energy? */
    public static boolean isCharged(ServerPlayer player) {
        return player.getData(SorceryAttachments.CHARGED_FOR_TEST);
    }

    /**
     * Takes the price, once for the whole special.
     *
     * @return the energy in it, 0 to 1; the armor has not weakened it yet
     */
    static float pay(ServerPlayer player) {
        return 1.0F;
    }

    /** {@code /sorcery test charged}: every special of this player counts as charged. @return whether it is on now */
    public static boolean toggleForTest(ServerPlayer player) {
        boolean on = !isCharged(player);
        player.setData(SorceryAttachments.CHARGED_FOR_TEST, on);
        return on;
    }
}
