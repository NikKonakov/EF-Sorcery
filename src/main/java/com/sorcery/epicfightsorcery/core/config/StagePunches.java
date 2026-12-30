package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.core.data.StyleStep;

import java.util.function.ToDoubleFunction;

/**
 * What one plain punch takes at each step of the style ladder, before armor and the fighting style. A Sorcerer grows with the
 * ladder: the same fist deals more at Mastery than at Lag, and all that is counted in plain punches (a second impact, a Black
 * Flash) grows with it.
 * <p>
 * The game builds one from the config ({@code SorceryConfig.BALANCE.plainPunches()}), a unit test builds one by hand.
 */
public record StagePunches(float lag, float echo, float rhythm, float mastery, float blackFlash) {
    /** The same punch at every step. */
    public static StagePunches same(float punch) {
        return new StagePunches(punch, punch, punch, punch, punch);
    }

    static StagePunches of(ToDoubleFunction<StyleStep> punch) {
        return new StagePunches((float) punch.applyAsDouble(StyleStep.LAG), (float) punch.applyAsDouble(StyleStep.ECHO),
            (float) punch.applyAsDouble(StyleStep.RHYTHM), (float) punch.applyAsDouble(StyleStep.MASTERY),
            (float) punch.applyAsDouble(StyleStep.BLACK_FLASH));
    }

    public float at(StyleStep step) {
        return switch (step) {
            case LAG -> this.lag;
            case ECHO -> this.echo;
            case RHYTHM -> this.rhythm;
            case MASTERY -> this.mastery;
            case BLACK_FLASH -> this.blackFlash;
        };
    }
}
