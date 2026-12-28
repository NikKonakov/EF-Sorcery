package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.feat.FeatGrants;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The energy of one late impact that meets many: whoever the blow was meant for gets all of it, everybody else a part, and the others together no
 * more than he. So a crowd does not make one Focus worth ten. The second heel of Base and what the Powerhouse does to many ask here. Server only.
 */
final class SharedEnergy {

    private final StyleStep step;
    private final float energy;
    private final DamageKey othersShare;
    @Nullable
    private final LivingEntity main;
    private float shareOfEach;
    /** What the others together may still get, as a part of the energy. */
    private float leftForOthers = 1.0F;
    private boolean killed;

    /**
     * @param energy 0 to 1, before the armor weakens it
     * @param main   whom the blow was meant for; null = nobody
     * @param othersShare the setting for the part of everybody else
     */
    SharedEnergy(StyleStep step, float energy, @Nullable LivingEntity main, DamageKey othersShare) {
        this.step = step;
        this.energy = energy;
        this.main = main;
        this.othersShare = othersShare;
    }

    boolean isMeantFor(LivingEntity other) {
        return other == main;
    }

    /** Would {@link #strikes} still give him anything? */
    boolean hasSomethingFor(LivingEntity other) {
        return other == main || Math.min(shareOfEach, leftForOthers) > 0.0F;
    }

    /** The parts are fixed now: whoever comes later gets only what is left. @param others how many there are beside the one it is meant for */
    void isSharedBy(int others) {
        shareOfEach = SpecialRules.shareOfOthers(Math.max(1, others), SorceryConfig.BALANCE.damage(othersShare));
    }

    /** Deals him his part, as a second impact. Empty when nothing is left for him, and for a player: as with a punch he gets no second impact. */
    Optional<DivergentFist.Impact> strikes(ServerPlayer player, LivingEntity other) {
        if (other instanceof Player) {
            return Optional.empty();
        }
        float share = 1.0F;
        if (other != main) {
            share = Math.min(shareOfEach, leftForOthers);
            leftForOthers -= share;
        }
        if (!(share > 0.0F)) {
            return Optional.empty();
        }
        // However many it kills, one wave is one kill for the style ladder. One that counts for nothing does not use it up.
        boolean counts = FeatGrants.mayEarn(player) && FeatGrants.counts(player, other);
        DivergentFist.Impact impact = DivergentFist.strikeInAWave(player, other, step, energy * share, !killed);
        killed |= impact.killed() && counts;
        return Optional.of(impact);
    }
}
