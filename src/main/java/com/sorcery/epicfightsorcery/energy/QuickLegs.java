package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.defense.DefenseStep;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.sound.EnergyVoice;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;

/**
 * Quick legs (the author: "it is simply a faster dash"): with the skill key on, the dash of a bare-hand style takes
 * cursed energy, goes farther and is over sooner. Too little energy, or the key up: the plain dash comes and nothing is paid.
 * <p>
 * It is the style's own dash, the same drawing, registered once more ({@code registry/SorceryDefense.quickDash}): everything a
 * dash of the style does on its way it still does. Since it plays faster, its protection is over sooner too. Its stamina and
 * its rest are those of the plain dash. Folding's second dash of a pair, a dodge, and Epic Fight's step with a weapon in hand
 * stay as they are.
 */
public final class QuickLegs {
    private QuickLegs() {}

    /**
     * Server. A dash begins now: is it the quick one? Takes the price if it is.
     */
    public static boolean takes(ServerPlayer player) {
        // Whoever has the other form of the skill, the run, keeps his plain dash.
        boolean takes = !CursedRun.isChosen(player) && EnergySkill.QUICK_LEGS.takesWithTheKey(player);
        if (takes) {
            SpecialFx.quickLegs(player);
            EnergyVoice.flaresUp(player);
        }
        return takes;
    }

    /** Both sides: how many times as far as the plain dash it goes. */
    public static float farther() {
        return SorceryConfig.ENERGY_SKILLS.quickLegsBlocks.get().floatValue();
    }

    /** Both sides: how many times as fast as the plain dash it plays. */
    public static float faster() {
        return SorceryConfig.ENERGY_SKILLS.quickLegsSpeed.get().floatValue();
    }

    /** Makes this clip, a second registration of a style's dash, the quick one. Its length is set where it is registered. */
    public static DefenseStep quick(DefenseStep dash) {
        dash.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) -> speed * faster());
        return dash;
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        if (CursedRun.isChosen(player)) {
            return "cursed run: " + CursedRun.panelWords(player);
        }
        return !EnergySkill.QUICK_LEGS.canPay(player) ? "too little energy: the plain dash comes"
            : SkillKey.isOn(player) ? "the next dash is quick" : "ready; needs the skill key";
    }
}
