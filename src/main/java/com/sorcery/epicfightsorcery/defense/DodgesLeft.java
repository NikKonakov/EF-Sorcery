package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.Optional;
import java.util.OptionalDouble;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * How many dodges a Sorcerer has left with bare hands, and when the next one comes back. The marks beside his stamina are
 * drawn from this. For Step-in it counts the dodges aside, the only ones he uses up; for Folding the two moves of a pair, the dash too.
 *
 * @param left     dodges he can do now
 * @param most     how many there are when none is missing
 * @param next     how far the one is that comes back next, 0 to 1; 1 = none is missing
 * @param together the missing ones come back at the same time, and not one after the other
 */
public record DodgesLeft(int left, int most, float next, boolean together) {

    public boolean allBack() {
        return this.left == this.most;
    }

    /** Both sides; his own client knows of his dodge a moment later than the server. Empty with a weapon in hand and for a Human. */
    public static Optional<DodgesLeft> of(PlayerPatch<?> patch, float partialTick) {
        return StyleDodgeSkill.styleOf(patch).map(style -> of(style, StyleDefense.stateOf(patch.getOriginal()),
            patch.getOriginal().level().getGameTime(), partialTick));
    }

    /**
     * Both sides: how far the dash is back, 0 to 1; 1 = he can dash. Empty when it never has to come back, as in every
     * style but Step-in with the start values and in Folding, where {@link #of} counts it, with a weapon in hand and for a Human: then there is nothing to draw.
     */
    public static OptionalDouble dashOf(PlayerPatch<?> patch, float partialTick) {
        Optional<FightingStyle> style = StyleDodgeSkill.styleOf(patch).filter(StyleDefense::dashRestsAlone);
        float rest = style.map(of -> SorceryConfig.defense(of).dashRestSeconds()).orElse(0.0F);
        return rest <= 0.0F ? OptionalDouble.empty() : OptionalDouble.of(
            StyleDefense.stateOf(patch.getOriginal()).dashNext(patch.getOriginal().level().getGameTime(), partialTick, rest));
    }

    private static DodgesLeft of(FightingStyle style, DefenseState state, long now, float partialTick) {
        float rest = SorceryConfig.defense(style).dodgeRestSeconds();
        if (style == FightingStyle.FOLDING && SorceryConfig.STYLE_MAHITO_SECOND_WINDOW.get() > 0.0) {
            int left = state.maySecond(now) ? 1 : state.missing(now, rest) > 0 ? 0 : 2;
            return new DodgesLeft(left, 2, left == 2 ? 1.0F : state.pairNext(now, partialTick), true);
        }
        int most = StyleDefense.dodgesInStock(style);
        int left = Math.max(0, most - state.missing(now, rest));
        return new DodgesLeft(left, most, state.next(now, partialTick, rest), false);
    }
}
