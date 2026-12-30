package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * What {@link BreakFree} does besides setting him free: nothing, or what the variation does that he has chosen in his skill tree. Both are for whoever is
 * crowded: the one makes room, with the other he needs none.
 */
public enum BreakFreeForm {
    BREAK_FREE,
    /** A wave throws everybody round him back. It hurts nobody. */
    BLAST_ESCAPE,
    /** For a moment nobody stands in his way: he goes through bodies ({@link PhantomSlip}). */
    PHANTOM_SLIP;

    /** Ticks in which the wave runs to its edge, for the picture. */
    private static final int WAVE_TICKS = 5;

    /** Both sides. Which one is his? */
    public static BreakFreeForm of(Player player) {
        return EnergySkill.BLAST_ESCAPE.has(player) ? BLAST_ESCAPE : EnergySkill.PHANTOM_SLIP.has(player) ? PHANTOM_SLIP : BREAK_FREE;
    }

    /** What he pays for. */
    public EnergySkill skill() {
        return switch (this) {
            case BREAK_FREE -> EnergySkill.BREAK_FREE;
            case BLAST_ESCAPE -> EnergySkill.BLAST_ESCAPE;
            case PHANTOM_SLIP -> EnergySkill.PHANTOM_SLIP;
        };
    }

    /** Ticks until he can break free again. */
    public int restTicks() {
        return EnergyRules.ticks(SorceryConfig.BALANCE.rest(this == BLAST_ESCAPE ? SorceryConfig.ENERGY_SKILLS.blastEscapeRestSeconds.get() : SorceryConfig.ENERGY_SKILLS.breakFreeRestSeconds.get()));
    }

    /** Server. He has paid and is free now. */
    void comesWithIt(ServerPlayer player) {
        switch (this) {
            case BREAK_FREE -> {}
            case BLAST_ESCAPE -> throwsThemBack(player);
            case PHANTOM_SLIP -> {
                int ticks = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.phantomSlipSeconds.get());
                if (ticks > 0) {
                    // Without particles and without an icon: what is seen of it is the image he leaves.
                    player.addEffect(new MobEffectInstance(SorceryEffects.PHANTOM_SLIP, ticks, 0, false, false, false));
                    SpecialFx.slipsAway(player);
                }
            }
        }
    }

    private static void throwsThemBack(ServerPlayer player) {
        double reach = SorceryConfig.ENERGY_SKILLS.blastEscapeReach.get();
        float blocks = SorceryConfig.ENERGY_SKILLS.blastEscapePushBlocks.get().floatValue();
        List<LivingEntity> met = FloorWave.touched(player, player.position(), reach).stream().filter(other -> BlowTargets.isMeant(player, other)).toList();
        met.forEach(other -> SpecialEffects.push(other, blocks, player.position()));
        SpecialFx.energyRunsOut(player, player.position(), reach, WAVE_TICKS);
        FightLog.note(player, "Blast escape: throws back " + met.size() + ".");
    }
}
