package com.sorcery.epicfightsorcery.client.hud;

/**
 * How the combat icon comes, rests and goes. The outer skulls slide out from behind the middle
 * one, then their eyes light up. After a moment the icon turns a little see-through, so that it
 * does not lie on the enemy for the whole fight. At the end the eyes go out first.
 * <p>
 * No Minecraft classes, so {@code CombatIconMotionTest} checks it without a game window.
 */
final class CombatIconMotion {

    /**
     * How the icon is drawn at one moment.
     *
     * @param opacity how solid the whole icon is, 0 to 1
     * @param spread  how far the outer skulls have come out from behind the middle, 0 to 1
     * @param light   how strongly the eyes glow, 0 to 1
     */
    record Look(float opacity, float spread, float light) {}

    /** The icon as it was drawn: solid, open and lit. The arranging screen shows it like this. */
    static final Look FULL = new Look(1.0F, 1.0F, 1.0F);

    /** Tunes how long the icon needs to appear and to disappear, in milliseconds. */
    static final int COMES_MILLIS = 350;
    static final int GOES_MILLIS = 700;
    /** Tunes how long it stays fully solid once a fight started, and how long it then takes to calm down. */
    static final int SOLID_MILLIS = 2500;
    static final int CALMS_MILLIS = 1000;
    /** Tunes how solid it is for the rest of the fight. */
    static final float CALM_OPACITY = 0.8F;
    /** Tunes the slow breathing of the light: the time of one breath, and its weakest point. */
    static final int BREATH_MILLIS = 2400;
    static final float WEAKEST_LIGHT = 0.6F;

    /** 0 = gone, 1 = fully there. It moves with time and never jumps, also when a new fight starts while the icon fades. */
    private float presence;
    /** 0 = solid, 1 = calmed down. */
    private float calm;
    /** How long this fight has lasted, for the solid moment. */
    private long fightMillis;
    /** How long the icon has been there. Not the same: a fight can end and a new one start before the icon is gone. */
    private long breathMillis;
    private long lastMillis;

    /**
     * Moves everything on to this moment. Called at least once per frame; a second call in the
     * same frame changes nothing. After a pause in the calls (F1, another world) the icon is
     * simply where it would be by now.
     *
     * @param millis any clock that keeps running
     */
    void update(boolean fighting, long millis) {
        long passed = Math.max(0L, millis - this.lastMillis);
        this.lastMillis = millis;
        if (fighting) {
            this.presence = Math.min(1.0F, this.presence + passed / (float) COMES_MILLIS);
            this.fightMillis += passed;
        } else {
            this.presence = Math.max(0.0F, this.presence - passed / (float) GOES_MILLIS);
            // The next fight begins with a solid icon again, also when it starts before this one is gone.
            this.fightMillis = 0L;
        }
        if (this.isShown()) {
            this.breathMillis += passed;
        } else {
            this.calm = 0.0F;
            this.breathMillis = 0L;
        }
        if (this.fightMillis > SOLID_MILLIS) {
            this.calm = Math.min(1.0F, this.calm + passed / (float) CALMS_MILLIS);
        } else if (fighting) {
            this.calm = Math.max(0.0F, this.calm - passed / (float) COMES_MILLIS);
        }
    }

    /** True while there is something to draw: during a fight and until the icon has faded after it. */
    boolean isShown() {
        return this.presence > 0.0F;
    }

    Look look() {
        float solid = 1.0F - (1.0F - CALM_OPACITY) * this.calm;
        // One wave per breath, from the brightest point at the start down to the weakest and back.
        double wave = Math.cos(this.breathMillis % BREATH_MILLIS / (double) BREATH_MILLIS * 2.0 * Math.PI) * 0.5 + 0.5;
        float breath = WEAKEST_LIGHT + (1.0F - WEAKEST_LIGHT) * (float) wave;
        // The first part of the way is the fading in, the last part the light. Backwards the light goes first.
        return new Look(smooth(this.presence / 0.6F) * solid, smooth(this.presence), smooth(this.presence * 2.0F - 1.0F) * breath);
    }

    /** Starts and ends gently instead of at full speed. Below 0 it is 0, above 1 it is 1. */
    private static float smooth(float way) {
        float part = Math.max(0.0F, Math.min(1.0F, way));
        return part * part * (3.0F - 2.0F * part);
    }
}
