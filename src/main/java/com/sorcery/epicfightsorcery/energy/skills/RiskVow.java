package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The Risk Vow, a bargain that is always on once it is chosen. As it is, close to death the skills that come with the skill key cost less and his bare hands
 * are faster. Its variation, the No-guard vow, takes his guard away for good, and his blows and dodges give more of everything.
 * <p>
 * It has no moment of its own: those who work out a price, a gain or a speed ask here for his factor, which is 1 without the vow.
 */
public final class RiskVow {
    private RiskVow() {}

    /** Both sides, on a client for its own player. Is he so close to death that the vow pays? The No-guard vow stands in place of this one. */
    public static boolean isAtTheBrink(Player player) {
        return EnergySkill.RISK_VOW.has(player) && !hasNoGuard(player) && player.isAlive()
            && player.getHealth() < player.getMaxHealth() * SorceryConfig.ENERGY_SKILLS.riskVowHealth.get();
    }

    /** Both sides, on a client for its own player. Has he given up his guard? */
    public static boolean hasNoGuard(Player player) {
        return EnergySkill.NO_GUARD_VOW.has(player);
    }

    /** Both sides. What a skill with this price costs him now. */
    static float priceFor(Player player, EnergySkill skill, float price) {
        return skill.comesWithTheKey() && isAtTheBrink(player) ? CeModel.underAVow(price, SorceryConfig.ENERGY_SKILLS.riskVowPrice.get().floatValue()) : price;
    }

    /** Both sides. How many times as fast as usual his bare hands are. */
    public static float handsFaster(Player player) {
        return isAtTheBrink(player) ? SorceryConfig.ENERGY_SKILLS.riskVowAttackSpeed.get().floatValue() : 1.0F;
    }

    /** Server. How many times as much his blows and dodges give: gauge of Black Flash, Focus and cursed energy. */
    public static float gains(ServerPlayer player) {
        return hasNoGuard(player) ? SorceryConfig.ENERGY_SKILLS.noGuardVowGain.get().floatValue() : 1.0F;
    }

    /** For the test panel ({@link EnergyPanel}). */
    static String panelWords(ServerPlayer player) {
        return hasNoGuard(player) ? "no guard, gains x" + gains(player) : isAtTheBrink(player) ? "close to death: it pays now" : "waits for low health";
    }
}
