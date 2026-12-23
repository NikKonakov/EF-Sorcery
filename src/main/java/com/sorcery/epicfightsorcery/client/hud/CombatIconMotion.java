package com.sorcery.epicfightsorcery.client.hud;

/**
 * How the combat icon comes, rests and goes. It fades in with the outer skulls behind the middle
 * one, they slide out, and their eyes light up. After a moment the icon turns a little
 * see-through, so that it does not lie on the enemy for the whole fight. At the end the eyes go
 * out and it fades.
 * <p>
 * The skulls move only while the icon is solid: on a see-through icon the ones behind would show
 * through the one in front.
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

    /** Tunes the start of a fight, in milliseconds: how long the icon fades in, and how long the skulls then slide out. */
    static final int FADES_IN_MILLIS = 120;
    static final int OPENS_MILLIS = 230;
    /** Tunes how long it fades out after a fight. */
    static final int FADES_OUT_MILLIS = 700;
    /** Tunes how long it stays fully solid once a fight started, and how long it then takes to calm down. */
    static final int SOLID_MILLIS = 2500;
    static final int CALMS_MILLIS = 1000;
    /** Tunes how solid it is for the rest of the fight. */
    static final float CALM_OPACITY = 0.8F;
    /** Tunes the slow breathing of the light: the time of one breath, and its weakest point. */
    static final int BREATH_MILLIS = 2400;
    static final float WEAKEST_LIGHT = 0.6F;
    /** Nobody asked for this long: the icon was not on the screen (F1, another world, the start of the game). */
    private static final int PAUSE_MILLIS = 1000;

    // Each of these moves with time and never jumps, also when a new fight starts while the icon fades.
    /** 0 = gone, 1 = fully there. */
    private float presence;
    /** 0 = the outer skulls are behind the middle one, 1 = they are out. */
    private float open;
    /** 0 = solid, 1 = calmed down. */
    private float calm;
    /** How long this fight has lasted, for the solid moment. */
    private long fightMillis;
    /** How long the icon has been there. Not the same: a fight can end and a new one start before the icon is gone. */
    private long breathMillis;
    private long lastMillis;

    /**
     * Moves everything on to this moment. Called every frame while the icon may be on the screen;
     * a second call in the same frame changes nothing.
     *
     * @param millis any clock that keeps running
     */
    void update(boolean fighting, long millis) {
        long passed = Math.max(0L, millis - this.lastMillis);
        this.lastMillis = millis;
        if (passed > PAUSE_MILLIS && !this.isShown()) {
            // How much of the pause was a fight is not known, so a fight found now begins now.
            passed = 0L;
        }
        if (fighting) {
            float untilThere = (1.0F - this.presence) * FADES_IN_MILLIS;
            this.presence = towards(this.presence, 1.0F, passed, FADES_IN_MILLIS);
            this.open = towards(this.open, 1.0F, passed - untilThere, OPENS_MILLIS);
            this.fightMillis += passed;
        } else {
            this.presence = towards(this.presence, 0.0F, passed, FADES_OUT_MILLIS);
            // The next fight begins with a solid icon again, also when it starts before this one is gone.
            this.fightMillis = 0L;
        }
        if (!this.isShown()) {
            this.open = 0.0F;
            this.calm = 0.0F;
            this.breathMillis = 0L;
            return;
        }
        this.breathMillis += passed;
        if (this.fightMillis > SOLID_MILLIS) {
            this.calm = towards(this.calm, 1.0F, passed, CALMS_MILLIS);
        } else if (fighting) {
            this.calm = towards(this.calm, 0.0F, passed, OPENS_MILLIS);
        }
    }

    /** True while there is something to draw: during a fight and until the icon has faded after it. */
    boolean isShown() {
        return this.presence > 0.0F;
    }

    /**
     * What to draw at this moment. With nothing going on that is the whole icon: the arranging
     * screen asks for a sample then. An icon that ends right now is not a sample: it draws its
     * last, empty moment.
     */
    Look lookAt(boolean fighting, long millis) {
        boolean wasShown = this.isShown();
        this.update(fighting, millis);
        return wasShown || fighting ? this.look() : FULL;
    }

    Look look() {
        float solid = 1.0F - (1.0F - CALM_OPACITY) * this.calm;
        // One wave per breath, from the brightest point at the start down to the weakest and back.
        double wave = Math.cos(this.breathMillis % BREATH_MILLIS / (double) BREATH_MILLIS * 2.0 * Math.PI) * 0.5 + 0.5;
        float breath = WEAKEST_LIGHT + (1.0F - WEAKEST_LIGHT) * (float) wave;
        // The light comes with the last part of the opening and goes in the first half of the fading.
        float light = smooth(this.open * 2.0F - 1.0F) * smooth(this.presence * 2.0F - 1.0F) * breath;
        return new Look(smooth(this.presence) * solid, smooth(this.open), light);
    }

    /** Moves a value towards 0 or 1, all the way in this many milliseconds. A time below 0 moves nothing. */
    private static float towards(float value, float goal, float passed, int wholeWayMillis) {
        float step = Math.max(0.0F, passed) / wholeWayMillis;
        return goal > value ? Math.min(goal, value + step) : Math.max(goal, value - step);
    }

    /** Starts and ends gently instead of at full speed. Below 0 it is 0, above 1 it is 1. */
    private static float smooth(float way) {
        float part = Math.max(0.0F, Math.min(1.0F, way));
        return part * part * (3.0F - 2.0F * part);
    }
}
