package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.sound.EnergyVoice;
import net.minecraft.server.level.ServerPlayer;

/**
 * The cursed dash (the author: "it is simply a faster dash"): with the skill key on, the dash of a bare-hand style takes
 * cursed energy, goes farther and is over sooner. Too little energy, or the key up: the plain dash comes and nothing is paid.
 * <p>
 * It is the style's own dash, the same drawing, registered once more ({@code registry/SorceryDefense.quickDash}): everything a
 * dash of the style does on its way it still does. Since it plays faster, its protection is over sooner too. Its stamina and
 * its rest are those of the plain dash. Folding's second dash of a pair and Epic Fight's step with a weapon in hand stay as they are.
 * <p>
 * <b>The dodge straight aside is quick too</b> (the author: "in place of simply doing them you begin to do small teleports"). It is no teleport: the
 * same way over the same floor, only over sooner, so that he can strike back sooner. Its protection lasts as many seconds as that of the
 * plain dodge, unless he does something else before. The dodges back and on the slant stay plain.
 */
public final class QuickLegs {
    private QuickLegs() {}

    private static final TriedForm DODGES = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.quickLegsDodges.get());

    /**
     * Server. A dash begins now: is it the quick one? Takes the price if it is.
     */
    public static boolean takes(ServerPlayer player) {
        // Whoever has the other form of the skill, the run, keeps his plain dash and his plain dodges.
        boolean takes = !CursedRun.isChosen(player) && EnergySkill.QUICK_LEGS.takesWithTheKey(player);
        if (takes) {
            SpecialFx.quickLegs(player);
            EnergyVoice.flaresUp(player);
        }
        return takes;
    }

    /** Server. A dodge straight aside begins now: is it the quick one? Takes the price if it is. */
    public static boolean takesDodge(ServerPlayer player) {
        return DODGES.isOn(player) && takes(player);
    }

    /** For {@code testui/TestSwitch}: are his dodges aside quick with the key? */
    public static boolean hasQuickDodges(ServerPlayer player) {
        return DODGES.isOn(player);
    }

    public static void turnDodgesForTest(ServerPlayer player) {
        DODGES.turn(player);
    }

    public static boolean areDodgesTurnedForTest(ServerPlayer player) {
        return DODGES.isTurned(player);
    }

    /** Both sides: how many times as far as the plain dash it goes. */
    public static float farther() {
        return SorceryConfig.ENERGY_SKILLS.quickLegsBlocks.get().floatValue();
    }

    /** Both sides: how many times as fast as the plain dash it plays. */
    public static float faster() {
        return SorceryConfig.ENERGY_SKILLS.quickLegsSpeed.get().floatValue();
    }

    /** Both sides: how many times as fast as the plain dodge aside the quick one plays. */
    public static float dodgesFaster() {
        return SorceryConfig.ENERGY_SKILLS.quickLegsDodgeSpeed.get().floatValue();
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        if (CursedRun.isChosen(player)) {
            return "cursed sprint: " + CursedRun.panelWords(player);
        }
        return !EnergySkill.QUICK_LEGS.canPay(player) ? "too little energy: the plain dash comes"
            : SkillKey.isOn(player) ? "the next dash is quick" + (DODGES.isOn(player) ? ", or the next dodge aside" : "") : "ready; needs the skill key";
    }
}
