package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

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
 * The third part of the skill is the cursed sprint ({@link CursedRun}). All three are there at once (the author: no either-or for now), and which one
 * comes is decided by what he does with the skill key on: the dodge key, or running on with it held. Each has its price. Each can be switched off by itself.
 */
public final class QuickLegs {
    private QuickLegs() {}

    private static final TriedForm DODGES = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.quickLegsDodges.get());

    /**
     * Server. A dash begins now: is it the quick one? Takes the price if it is.
     */
    public static boolean takes(ServerPlayer player) {
        return EnergySkill.QUICK_LEGS.has(player) && begins(player);
    }

    private static boolean begins(ServerPlayer player) {
        boolean takes = StartedSkills.dodgeAsks(player) && EnergySkill.QUICK_LEGS.pay(player);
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
        return DODGES.isOn(player) && isAPartFor(player) && begins(player);
    }

    /** Both sides. May he have the dodges and the sprint of this skill? A tester who has taken the dash from himself keeps them; whoever runs the server switches all three off at once. */
    static boolean isAPartFor(Player player) {
        return SorceryPlayers.isSorcerer(player) && SorceryConfig.ENERGY_SKILLS.quickLegsOn.get();
    }

    /** For {@code dev/testui/TestSwitch}: are his dodges aside quick with the key? */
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
        return dashWords(player) + (CursedRun.isOn(player) ? "; sprint: " + CursedRun.panelWords(player) : "");
    }

    private static String dashWords(ServerPlayer player) {
        return !EnergySkill.QUICK_LEGS.canPay(player) ? "too little energy: the plain dash comes"
            : SkillKey.isOn(player) ? "the next dash is quick" + (DODGES.isOn(player) ? ", or the next dodge aside" : "") : "ready; needs the skill key";
    }
}
