package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.Set;

/**
 * How far the player has come, for the frame of the energy display (the author: "the more control you have
 * over the style, the more beautiful the window with the eye; the more control over the energy, the left part").
 *
 * @param style  the step of the style ladder, also with a weapon in hand, which does not use it
 * @param energy the highest open step of the cursed energy track
 */
record Growth(Rung style, Rung energy) {

    /** As many frames as there are. The style has one step more, and at that one the frame of Mastery stays. */
    static final int STEPS = 4;

    /** Tunes how much of the news the old frame takes to light up; the rest is the new one coming out of the light. */
    private static final float LIGHTS_UP = 0.3F;

    /** Nothing has changed for long. */
    static Growth settled(int style, int energy) {
        return new Growth(Rung.settled(style), Rung.settled(energy));
    }

    /** The frame of a step of the style. */
    static int stylePlace(StyleStep step) {
        return Math.min(step.place(), STEPS - 1);
    }

    /** The place of the highest open step. Every Sorcerer has the first one, so without any it is the first too. */
    static int energyPlace(Set<CeStep> open) {
        return open.stream().mapToInt(CeStep::ordinal).max().orElse(0);
    }

    /**
     * Where the player stands on one ladder.
     *
     * @param step   0 to 3
     * @param before the step before the last change
     * @param news   1 when it changed just now, falling to 0 within a moment
     */
    record Rung(int step, int before, float news) {

        static Rung settled(int step) {
            return new Rung(step, step, 0.0F);
        }

        /** The step whose frame is drawn: while the old frame lights up it is still the old one. */
        int shown(boolean calm) {
            return !calm && this.news > 1.0F - LIGHTS_UP ? this.before : this.step;
        }

        /** How strong the light over the frame is: up to 1 when the new step takes over, then down to 0. None for a player who wants no flashes. */
        float light(boolean calm) {
            if (calm || this.news <= 0.0F) {
                return 0.0F;
            }
            float gone = 1.0F - this.news;
            return gone < LIGHTS_UP ? gone / LIGHTS_UP : this.news / (1.0F - LIGHTS_UP);
        }
    }

    /** Remembers one step and tells how new it is. */
    static final class News {
        /** Tunes how long the frame takes to rebuild itself. */
        static final long MILLIS = 900L;
        /** The server has not told the step yet. */
        static final int UNKNOWN = -1;

        private int step = UNKNOWN;
        private int before = UNKNOWN;
        private long changedAt = Long.MIN_VALUE;

        /** Another player object, as after a respawn: the next step is no news. */
        void forget() {
            this.step = UNKNOWN;
            this.changedAt = Long.MIN_VALUE;
        }

        /** Tells it the step of this frame. The first one it hears of is nothing new. */
        Rung update(int newStep, long millis) {
            if (newStep == UNKNOWN) {
                return Rung.settled(Math.max(0, this.step));
            }
            if (this.step != UNKNOWN && this.step != newStep) {
                this.before = this.step;
                this.changedAt = millis;
            }
            this.step = newStep;
            if (this.changedAt == Long.MIN_VALUE || millis < this.changedAt || millis - this.changedAt >= MILLIS) {
                return Rung.settled(newStep);
            }
            return new Rung(newStep, this.before, 1.0F - (millis - this.changedAt) / (float) MILLIS);
        }
    }
}
