package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;

/**
 * The cursed dash (the author: "it is simply a faster dash"): with the skill key on, the dash of a bare-hand style takes
 * cursed energy, goes farther and is over sooner. Too little energy, or the key up: the plain dash comes and nothing is paid.
 * <p>
 * It is the style's own dash, the same drawing, registered once more ({@code registry/SorceryDefense.quickDash}): everything a
 * dash of the style does on its way it still does. Since it plays faster, its protection is over sooner too. Its stamina and
 * its rest are those of the plain dash. Folding's second dash of a pair and Epic Fight's step with a weapon in hand stay as they are.
 * <p>
 * <b>The dodge aside is quick too, straight or past the enemy ("forward and aside")</b> (the author: "in place of simply doing them you begin to do small teleports"). It is no teleport: the
 * same way over the same floor, only over sooner, so that he can strike back sooner. Its protection lasts as many seconds as that of the
 * plain dodge, unless he does something else before. The dodge back stays plain, also with a key to the side.
 * <p>
 * The dash and the dodges are two skills of the tree, bought one by one ({@code EnergySkill.CURSED_DASH_FORWARD}, {@code CURSED_SIDE_DODGES}); the third of
 * them is the cursed sprint ({@link CursedRun}). Which one comes is decided by what he does with the skill key on: the dodge key, or running on with it held.
 */
public final class QuickLegs {
    private QuickLegs() {}

    /**
     * Server. A dash begins now: is it the quick one? Takes the price if it is.
     */
    public static boolean takes(ServerPlayer player) {
        return begins(player, EnergySkill.CURSED_DASH_FORWARD);
    }

    private static boolean begins(ServerPlayer player, EnergySkill skill) {
        boolean takes = skill.has(player) && StartedSkills.dodgeAsks(player) && skill.pay(player);
        if (takes) {
            // Or whoever still holds the key after the dash and runs on would pay for a sprint he has not asked for.
            player.getData(SorceryAttachments.CURSED_RUN).pressIsSpent();
            SpecialFx.quickLegs(player);
            EnergyVoice.flaresUp(player);
        }
        return takes;
    }

    /** Server. A dodge aside or on the slant begins now: is it the quick one? Takes the price if it is. */
    public static boolean takesDodge(ServerPlayer player) {
        return begins(player, EnergySkill.CURSED_SIDE_DODGES);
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

    /** For the test panel ({@link EnergyPanel}): how it stands with the dash. */
    static String dashWords(ServerPlayer player) {
        return words(player, EnergySkill.CURSED_DASH_FORWARD, "dash");
    }

    /** The same for the dodges aside. */
    static String dodgeWords(ServerPlayer player) {
        return words(player, EnergySkill.CURSED_SIDE_DODGES, "dodge aside");
    }

    private static String words(ServerPlayer player, EnergySkill skill, String move) {
        return !skill.canPay(player) ? "too little energy: the plain " + move + " comes"
            : SkillKey.isOn(player) ? "the next " + move + " is quick" : "ready; needs the skill key";
    }
}
