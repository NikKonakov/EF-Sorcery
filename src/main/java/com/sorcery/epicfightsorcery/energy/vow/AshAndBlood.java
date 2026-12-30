package com.sorcery.epicfightsorcery.energy.vow;

import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * The Ancient Vow of Ash and Blood. A skill of the skill key whose price his bar does not hold takes the rest of it from his health, and for a moment his skills
 * are stronger and fire does not harm him. In a fight food heals nothing, so every heart he pays is gone.
 * <p>
 * {@link EnergySkill} asks here in the three places where it asks for a price.
 */
public final class AshAndBlood {
    private AshAndBlood() {}

    /** The half heart nobody can pay with. */
    private static final float LAST_HEALTH = 1.0F;
    private static final float HEALTH_OF_A_HEART = 2.0F;
    private static final int DROPS_FOR_EACH_HEART = 3;

    /** Both sides, on a client for its own player. */
    private static boolean isKept(Player player) {
        return AncientVows.keeps(player, AncientVow.ASH_AND_BLOOD);
    }

    /** What is paid over and over while the key is held must not empty his hearts behind his back. */
    private static boolean isPaidInBlood(EnergySkill skill) {
        return skill.comesWithTheKey() && skill != EnergySkill.CURSED_SPRINT;
    }

    /**
     * Both sides, on a client for its own player. So much cursed energy he could pay for this skill now: what is in his bar, and with the vow what his blood is worth.
     *
     * @param inBar the cursed energy he has
     */
    public static float couldPay(Player player, EnergySkill skill, float inBar) {
        // While the bar runs down as a clock it pays for time alone, and blood would buy him more of it.
        boolean bleeds = isPaidInBlood(skill) && isKept(player) && player.isAlive() && !(player instanceof ServerPlayer serverPlayer && CursedEnergy.isRunningDown(serverPlayer));
        return bleeds ? CeModel.withBlood(inBar, player.getHealth() - LAST_HEALTH, energyPerHealth()) : inBar;
    }

    /**
     * Server. Takes a price his bar does not hold: all that is in the bar, and the rest from his health.
     *
     * @param what what it is for, for the fight log
     * @return false when even his blood is not enough, or he does not keep the vow; then nothing is taken
     */
    public static boolean pays(ServerPlayer player, EnergySkill skill, float price, String what) {
        float inBar = SorceryPlayers.get(player).getCursedEnergy();
        if (!CeModel.canPay(couldPay(player, skill, inBar), price)) {
            return false;
        }
        float blood = CeModel.bloodFor(price, inBar, energyPerHealth());
        CursedEnergy.take(player, inBar);
        // No damage: armor would take a part of it, and it would count as a hit he took.
        player.setHealth(Math.max(LAST_HEALTH, player.getHealth() - blood));
        int ticks = (int) Math.round(SorceryConfig.VOWS.ashSeconds.get() * CeTuning.TICKS_PER_SECOND);
        player.setData(SorceryAttachments.BURNS_UNTIL, player.level().getGameTime() + ticks);
        // Its picture beside the hotbar shows him how long the moment lasts.
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, ticks, 0, false, false, true));
        player.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY(0.6), player.getZ(),
            1 + Math.round(blood / HEALTH_OF_A_HEART * DROPS_FOR_EACH_HEART), 0.25, 0.3, 0.25, 0.1);
        FightLog.add(player, what + " in blood: " + NumberText.oneDecimal(blood / HEALTH_OF_A_HEART) + " hearts.",
            NumberText.oneDecimal(price) + " CE, of it " + NumberText.oneDecimal(inBar) + " from the bar.");
        return true;
    }

    /** Server. How many times as hard his skills hurt now. */
    static float skillPower(ServerPlayer player) {
        return isKept(player) && burns(player) ? SorceryConfig.VOWS.ashPower.get().floatValue() : 1.0F;
    }

    private static boolean burns(ServerPlayer player) {
        return player.level().getGameTime() < player.getData(SorceryAttachments.BURNS_UNTIL);
    }

    /** Both sides. Does a full stomach heal him now? The game heals on the server alone. */
    public static boolean isHealedByFood(Player player) {
        return !(player instanceof ServerPlayer serverPlayer) || !isKept(player) || !CombatTracker.isInCombat(serverPlayer);
    }

    private static float energyPerHealth() {
        return SorceryConfig.VOWS.ashEnergyPerHeart.get().floatValue() / HEALTH_OF_A_HEART;
    }
}
