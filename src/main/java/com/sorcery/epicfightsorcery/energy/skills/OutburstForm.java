package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;

/**
 * What the Zone out of the block becomes with cursed energy in it: the {@link Outburst} as it is, or the variation of it the player has chosen in his
 * skill tree. The style's own sweep is the same in all three; here stands what differs before it lands. What it does to whoever it meets is in
 * {@link Outburst} and {@link Implosion}.
 */
public enum OutburstForm {
    /** Everybody round him falls and is thrown away. */
    OUTBURST,
    /** Everybody round him is pulled together in front of his fists. */
    IMPLOSION,
    /** Shorter, and with a longer rest, but it waits for no blow at the guard. */
    INSTANT_PULSE;

    /** Both sides. Which one is his? Empty when he has no Outburst: a variation is nothing without its skill. */
    public static Optional<OutburstForm> of(Player player) {
        if (!EnergySkill.OUTBURST.has(player)) {
            return Optional.empty();
        }
        return Optional.of(INSTANT_PULSE.skill().has(player) ? INSTANT_PULSE : IMPLOSION.skill().has(player) ? IMPLOSION : OUTBURST);
    }

    /** What he pays for. */
    public EnergySkill skill() {
        return switch (this) {
            case OUTBURST -> EnergySkill.OUTBURST;
            case IMPLOSION -> EnergySkill.IMPLOSION;
            case INSTANT_PULSE -> EnergySkill.INSTANT_PULSE;
        };
    }

    /** How far it reaches, in blocks from him to the edge of an enemy's body. */
    public double reach() {
        return this == INSTANT_PULSE ? SorceryConfig.ENERGY_SKILLS.instantPulseReach.get() : SorceryConfig.ENERGY_SKILLS.outburstReach.get();
    }

    /** Ticks until the next Zone, with energy or without. */
    public int restTicks() {
        return EnergyRules.ticks(SorceryConfig.BALANCE.rest(this == INSTANT_PULSE ? SorceryConfig.ENERGY_SKILLS.instantPulseRestSeconds.get() : SorceryConfig.ENERGY_SKILLS.outburstRestSeconds.get()));
    }

    /** May it come out of a guard that has stopped no blow? */
    public boolean needsNoBlow() {
        return this == INSTANT_PULSE;
    }
}
