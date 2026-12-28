package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefenseNumbers;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The dash forward and the ordinary hit out of a run go equally far (the author: "there is a choice, either to attack or just to come closer. So they
 * should have the same distance"). The way it was before, and both short, are one press away in the test menu on F7 and with
 * {@code /sorcery test length}. Each writes the same two settings of every style, so there is no rule of its own in the fight. The Powerhouse has the
 * same two in all of them, and the clips stay the same: the feet of a style whose way is not the drawn one slide a little.
 */
public enum RunLengths {
    USUAL("usual", RunLengths::usualDash, RunLengths::usualHit),
    /** The dash goes only as far as it is drawn, as before Dec 27. */
    OLD_DASH("old", RunLengths::drawnDash, RunLengths::usualHit),
    /** Both go only as far as the old dash. */
    BOTH_SHORT("short", RunLengths::drawnDash, RunLengths::drawnDash);

    private static final double SAME = 1.0E-4;

    private final String word;
    private final ToDoubleFunction<FightingStyle> dash;
    private final ToDoubleFunction<FightingStyle> hit;

    RunLengths(String word, ToDoubleFunction<FightingStyle> dash, ToDoubleFunction<FightingStyle> hit) {
        this.word = word;
        this.dash = dash;
        this.hit = hit;
    }

    /** What is typed after {@code /sorcery test length}. */
    public String word() {
        return this.word;
    }

    /** Blocks the dash of this style goes then. */
    public double dashBlocks(FightingStyle style) {
        return this.dash.applyAsDouble(style);
    }

    /** Blocks its hit out of a run goes then. */
    public double hitBlocks(FightingStyle style) {
        return this.hit.applyAsDouble(style);
    }

    /** Which of them the settings are now; none when somebody has put numbers of his own there. */
    public static Optional<RunLengths> now() {
        for (RunLengths each : values()) {
            if (each.isNow()) {
                return Optional.of(each);
            }
        }
        return Optional.empty();
    }

    private boolean isNow() {
        for (FightingStyle style : FightingStyle.values()) {
            if (Math.abs(dashOf(style).get() - this.dashBlocks(style)) > SAME || Math.abs(hitOf(style).get() - this.hitBlocks(style)) > SAME) {
                return false;
            }
        }
        return true;
    }

    /** Writes them into the settings and into the file. */
    public void use() {
        this.put();
        SorceryConfig.SPEC.save();
    }

    /** The same without the file. Public for the GameTests. */
    public void put() {
        for (FightingStyle style : FightingStyle.values()) {
            dashOf(style).set(this.dashBlocks(style));
            hitOf(style).set(this.hitBlocks(style));
        }
    }

    private static ModConfigSpec.DoubleValue dashOf(FightingStyle style) {
        return SorceryConfig.STYLE.defenseBlocks(style, DefenseMove.DASH);
    }

    private static ModConfigSpec.DoubleValue hitOf(FightingStyle style) {
        return SorceryConfig.STYLE.sprintOf(style).blocks();
    }

    private static double usualDash(FightingStyle style) {
        return dashOf(style).getDefault();
    }

    private static double drawnDash(FightingStyle style) {
        return DefenseNumbers.drawnDashBlocks(style);
    }

    private static double usualHit(FightingStyle style) {
        return hitOf(style).getDefault();
    }
}
