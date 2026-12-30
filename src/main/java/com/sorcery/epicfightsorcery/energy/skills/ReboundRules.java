package com.sorcery.epicfightsorcery.energy.skills;

import java.util.Optional;

/** Which way a wall sends somebody back, and when it may do so again ({@link Rebound}). Plain Java, no Minecraft. */
public final class ReboundRules {
    private ReboundRules() {}

    /** The part of his way that has to go into the wall, 1 = straight into it: whoever only grazes it slides on. */
    static final double GRAZES = 0.25;

    /** A way over the floor, one block long. */
    public record Way(double x, double z) {
        /** He stays where he is. */
        static final Way NONE = new Way(0.0, 0.0);

        boolean leadsAway() {
            return this.x != 0.0 || this.z != 0.0;
        }
    }

    /**
     * Straight away from the wall, at a right angle to it, however he came; out of a corner in the middle between its two walls.
     *
     * @param goesX  the way he flew, one block long
     * @param stopsX a wall stands across the first axis of his way
     * @return nothing when he only grazed what stopped him
     */
    static Optional<Way> off(double goesX, double goesZ, boolean stopsX, boolean stopsZ) {
        double x = stopsX && Math.abs(goesX) >= GRAZES ? -Math.signum(goesX) : 0.0;
        double z = stopsZ && Math.abs(goesZ) >= GRAZES ? -Math.signum(goesZ) : 0.0;
        double length = Math.hypot(x, z);
        return length > 0.0 ? Optional.of(new Way(x / length, z / length)) : Optional.empty();
    }

    /**
     * Somebody a wall has met: he hangs at it for a moment, flies off, and no wall sends him back again before he has stood free of stuns for a while.
     *
     * @param way   where he flies off to; {@link Way#NONE} = nowhere, he is pressed to the wall and drops from it
     * @param hangs ticks he still hangs there
     * @param stood ticks in a row he has been free of stuns since
     */
    public record AtTheWall(Way way, int hangs, int stood) {

        /** No wall has met him. */
        public static final AtTheWall OVER = new AtTheWall(Way.NONE, 0, 0);

        /** One tick later. @param standsAfter so many ticks free of stuns and a wall may send him back again; nothing is left then */
        Optional<AtTheWall> next(boolean isStunned, int standsAfter) {
            if (hangsStill()) {
                return Optional.of(new AtTheWall(this.way, this.hangs - 1, 0));
            }
            int now = isStunned ? 0 : this.stood + 1;
            return now >= standsAfter ? Optional.empty() : Optional.of(new AtTheWall(this.way, 0, now));
        }

        boolean hangsStill() {
            return this.hangs > 0;
        }
    }
}
