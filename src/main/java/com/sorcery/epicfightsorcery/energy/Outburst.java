package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.defense.GuardZone;
import com.sorcery.epicfightsorcery.defense.StyleDefense;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Outburst: the Zone out of the block with cursed energy in it (the author: "a bigger radius and a stronger stagger; a tool
 * for retreat, so it throws the enemies and fells them, and he can run"). It is no move of its own: the style's own Zone comes, at the
 * same moment and with the same damage, but it reaches further, and whoever it meets lies on his back.
 * <p>
 * It comes when the skill key is on at the press of the special key and the bar holds its price; else the plain Zone comes and
 * nothing is taken. {@code defense/StyleDefense} asks {@link #takes} when a Zone begins and remembers the answer for that Zone;
 * {@code defense/GuardZone} and {@code fist/FightingStyleEffects} ask it there.
 */
public final class Outburst {
    private Outburst() {}

    /**
     * {@code Stuns.knockDown} asks for no length: he lies as long as his fall is drawn. A finisher counts as a stun only with a
     * length above 0, so this one stands for "he falls".
     */
    private static final float HE_FALLS = 1.0F;

    /**
     * Server. A Zone begins now: is it an Outburst? Takes the price if it is.
     */
    public static boolean takes(ServerPlayer player) {
        return EnergySkill.OUTBURST.takesWithTheKey(player);
    }

    /** Server. Does it meet this one, if he stands in its area? Enemies, and other players he may hurt: an Outburst never does less than the Zone it replaces. */
    public static boolean meets(ServerPlayer player, LivingEntity other) {
        return FloorWave.isEnemyOf(player, other) || other instanceof Player && Rubble.mayHurt(player, other);
    }

    /** How far it reaches, in blocks from him to the edge of an enemy's body. */
    public static double reach() {
        return SorceryConfig.ENERGY_SKILLS.outburstReach.get();
    }

    /** How wide it sweeps, in degrees: all round by default, whatever the plain Zone does. */
    public static double degrees() {
        return SorceryConfig.ENERGY_SKILLS.outburstDegrees.get();
    }

    /** Ticks until the next Zone or Outburst. */
    public static int restTicks() {
        return EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.outburstRestSeconds.get());
    }

    /** What it does to whoever it meets: he falls, and is thrown that far. */
    public static FightingStyleRules.Finisher finisher() {
        return new FightingStyleRules.Finisher(HE_FALLS, SorceryConfig.ENERGY_SKILLS.outburstPushBlocks.get().floatValue());
    }

    /**
     * On his back; a push given after it still moves him ({@link Stuns#knockDown}). Whoever has no body that falls, a slime, is
     * stunned where he stands for as long instead. Whoever can be neither felled nor stunned, a golem or a ravager, is still
     * thrown, as the plain Zone throws him: an Outburst never does less than the Zone it replaces.
     *
     * @return always true: the push follows in every case
     */
    public static boolean fells(LivingEntity target, float seconds) {
        if (!Stuns.knockDown(target)) {
            Stuns.apply(target, seconds);
        }
        return true;
    }

    /** Server: is a blow of this player that lands now the sweep of an Outburst? */
    public static boolean isSweeping(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        return patch != null && StyleDefense.isOutburst(player)
            && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof GuardZone;
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return !EnergySkill.OUTBURST.canPay(player) ? "too little energy: the plain Zone comes"
            : SkillKey.isOn(player) ? "the next Zone is one" : "ready; needs the skill key";
    }
}
