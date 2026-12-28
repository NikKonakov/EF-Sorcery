package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;

/**
 * How far somebody flies whom the closing blow of a special or the last hit of a series has killed (the author: "increase the throw, and
 * after a strong blow he falls; a little finishing off", and: "only when the enemy dies of it"). {@link KillingBlow} does it in the game.
 * <p>
 * Plain Java with no Minecraft import, so {@code KillingBlowRulesTest} proves the numbers.
 */
public final class KillingBlowRules {
    private KillingBlowRules() {}

    /** Nobody flies further, in blocks: further away he is out of the picture, and nobody sees him fall. */
    public static final float MOST = 8.0F;
    /** Looked at for so many ticks; the body is gone by then. */
    private static final int TICKS = 40;
    private static final double AIR_DRAG = 0.91;
    private static final double FALL_DRAG = 0.98;

    /** What the way of the blow makes of the flight. Many blows push a living enemy hardly at all, because the fight goes on with him. */
    public enum Throw {
        /** Straight at him: off his feet and back. */
        AHEAD(2.0F, 0.4F),
        /** Into the belly: he folds and is lifted off his feet, not far. */
        INTO_THE_BODY(1.5F, 0.3F),
        /** From below: more up than back. */
        FROM_BELOW(1.0F, 1.0F),
        /** From above, or out of the floor: he bounces off it. */
        FROM_ABOVE(1.0F, 0.35F);

        private final float leastBlocks;
        private final float liftBlocks;

        Throw(float leastBlocks, float liftBlocks) {
            this.leastBlocks = leastBlocks;
            this.liftBlocks = liftBlocks;
        }

        /** At least so high he flies. */
        public float liftBlocks() {
            return liftBlocks;
        }
    }

    /**
     * @param alive blocks the same blow throws a living zombie
     * @param times the setting: so many times as far; 0 = no flight at all
     * @return blocks a dead one flies
     */
    public static float blocks(double alive, float times, Throw way) {
        return times > 0.0F ? (float) Math.min(MOST, Math.max(way.leastBlocks, alive * times)) : 0.0F;
    }

    /**
     * Blocks somebody goes for each block per tick he starts with: the floor takes nearly half of his speed in every tick, the air hardly any.
     * All vanilla's numbers.
     *
     * @param up      his speed upward at the start
     * @param gravity what he loses of it in every tick
     * @param above   blocks between him and the floor under him; 0 = he stands on it
     */
    public static double blocksForTheSpeed(double up, double gravity, double above) {
        double blocks = 0.0;
        double speed = 1.0;
        double height = Math.max(0.0, above);
        boolean onTheFloor = height <= 0.0;
        double rises = up;
        for (int tick = 0; tick < TICKS; tick++) {
            double keeps = onTheFloor ? FightingStyleRules.GROUND_SLIDE_KEEP : AIR_DRAG;
            blocks += speed;
            height += rises;
            onTheFloor = height <= 0.0;
            if (onTheFloor) {
                height = 0.0;
                rises = 0.0;
            }
            speed *= keeps;
            rises = (rises - gravity) * FALL_DRAG;
        }
        return blocks;
    }

    /** What a push over the floor ({@link FightingStyleRules#pushStrength}) becomes when he is lifted as well. */
    public static double flies(double push, double up, double gravity) {
        return push * (1.0 - FightingStyleRules.GROUND_SLIDE_KEEP) * blocksForTheSpeed(up, gravity, 0.0);
    }

    /** The other way round: the push over the floor with which he flies so far. */
    public static float pushFor(float blocks, double up, double gravity, double above) {
        return (float) (blocks / (1.0 - FightingStyleRules.GROUND_SLIDE_KEEP) / blocksForTheSpeed(up, gravity, above));
    }
}
