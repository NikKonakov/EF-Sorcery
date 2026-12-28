package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * How many dodges a Sorcerer has left with bare hands, and when the next one comes back. The marks beside his stamina are
 * drawn from this. For Folding it counts the two moves of a pair, the dash too.
 *
 * @param left     dodges he can do now
 * @param most     how many there are when none is missing
 * @param next     the one that comes back next; {@link Coming#BACK} = none is missing
 * @param together the missing ones come back at the same time, and not one after the other
 */
public record DodgesLeft(int left, int most, Coming next, boolean together) {

    /**
     * A dash or a dodge on its way back.
     *
     * @param done    how much of its rest is over, 0 to 1; 0 as long as the move itself lasts, 1 = it is there
     * @param seconds until it is there
     */
    public record Coming(float done, float seconds) {
        public static final Coming BACK = new Coming(1.0F, 0.0F);

        private static Coming of(DefenseState.Rest rest, long now, float partialTick) {
            return new Coming(rest.done(now, partialTick), rest.secondsLeft(now, partialTick));
        }
    }

    public boolean allBack() {
        return this.left == this.most;
    }

    /** Both sides; his own client knows of his dodge a moment later than the server. Empty with a weapon in hand and for a Human. */
    public static Optional<DodgesLeft> of(PlayerPatch<?> patch, float partialTick) {
        return StyleDodgeSkill.styleOf(patch).map(style -> of(style, StyleDefense.stateOf(patch.getOriginal()), now(patch.getOriginal()), partialTick));
    }

    /**
     * Both sides: when the dash is back. Empty for Folding, whose dash {@link #of} counts with his dodges, with a weapon in hand and for a
     * Human: then there is nothing to draw.
     */
    public static Optional<Coming> dashOf(PlayerPatch<?> patch, float partialTick) {
        return StyleDodgeSkill.styleOf(patch).filter(StyleDefense::dashRestsAlone)
            .map(style -> Coming.of(StyleDefense.stateOf(patch.getOriginal()).dashRest(), now(patch.getOriginal()), partialTick));
    }

    private static long now(Player player) {
        return player.level().getGameTime();
    }

    private static DodgesLeft of(FightingStyle style, DefenseState state, long now, float partialTick) {
        Coming next = Coming.of(state.nextDodge(now), now, partialTick);
        if (style == FightingStyle.FOLDING && SorceryConfig.STYLE.foldingSecondWindow.get() > 0.0) {
            return new DodgesLeft(state.missing(now) == 0 ? 2 : state.maySecond(now) ? 1 : 0, 2, next, true);
        }
        int most = StyleDefense.dodgesInStock(style);
        return new DodgesLeft(Math.max(0, most - state.missing(now)), most, next, false);
    }
}
