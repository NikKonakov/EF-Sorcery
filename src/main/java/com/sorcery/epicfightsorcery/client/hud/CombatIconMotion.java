package com.sorcery.epicfightsorcery.client.hud;

/**
 * How the combat icon comes, rests and goes, as the author described it on 2026-12-25:
 * <ol>
 * <li>A fight begins: the middle skull fades in, the outer ones slide out from behind it, and the
 * eyes flare up as if they caught fire. Then they burn steadily for the whole fight.</li>
 * <li>The fight is over: the eyes blink, slower and slower, and go out.</li>
 * <li>The icon burns to ash, which the wind carries away ({@link CombatIconAsh}).</li>
 * </ol>
 * A new fight turns all of it back from where it is: blinking eyes flare up again, and the ash
 * gathers into the icon first.
 * <p>
 * After its first moment the icon turns a little see-through, so that it does not lie on the
 * enemy for the whole fight. The skulls move only while it is solid: on a see-through icon the
 * ones behind would show through the one in front.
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
     * @param flare   how strongly they flare up on top of that, 0 to 1
     * @param burnt   how far the icon has burnt to ash, 0 to 1
     */
    record Look(float opacity, float spread, float light, float flare, float burnt) {}

    /** The icon as it was drawn: solid, open and lit. The arranging screen shows it like this. */
    static final Look FULL = new Look(1.0F, 1.0F, 1.0F, 0.0F, 0.0F);

    /** Tunes the start of a fight, in milliseconds: how long the icon fades in, and how long the skulls then slide out. */
    static final int FADES_IN_MILLIS = 120;
    static final int OPENS_MILLIS = 230;
    /** Tunes how fast the eyes light up and go out, also with every blink. */
    static final int LIGHTS_MILLIS = 80;
    /** Tunes the flare of the eyes at the start of a fight: how fast it shoots up, until when it stays there, and how long all of it lasts. */
    static final int FLARES_UP_MILLIS = 50;
    private static final int FLARE_STAYS_MILLIS = 110;
    static final int FLARES_MILLIS = 480;
    /** Tunes the blinking after a fight: how long the eyes are lit, then dark, then lit again. The last one is dark. */
    private static final int[] BLINKS_MILLIS = {160, 120, 240, 190, 330, 270, 420, 180};
    static final int BLINKING_MILLIS = sum(BLINKS_MILLIS);
    /** Tunes how long the icon then burns to ash, and how fast the ash gathers when a new fight begins. */
    static final int BURNS_MILLIS = 1600;
    static final int GATHERS_MILLIS = 280;
    /** Tunes how long it stays fully solid once a fight started, and how long it then takes to calm down. */
    static final int SOLID_MILLIS = 2500;
    static final int CALMS_MILLIS = 1000;
    /** Tunes how solid it is for the rest of the fight. */
    static final float CALM_OPACITY = 0.8F;
    /** Nobody asked for this long: the icon was not on the screen (F1, another world, the start of the game). */
    private static final int PAUSE_MILLIS = 1000;
    /** The first frame of a fight counts for no more than this, so that a slow one does not skip the start. */
    private static final long FIRST_FRAME_MILLIS = 50L;

    // Each of these moves with time and never jumps, also when a new fight starts while the icon goes.
    /** 0 = not there, 1 = fully there. It is there until it has burnt down. */
    private float presence;
    /** 0 = the outer skulls are behind the middle one, 1 = they are out. */
    private float open;
    /** 0 = the eyes are dark, 1 = they burn. */
    private float light;
    /** Whether this fight has had its flare, and how long ago the last flare began. */
    private boolean flared;
    private long flareMillis = FLARES_MILLIS;
    /** 0 = solid, 1 = calmed down. */
    private float calm;
    /** 0 = whole, 1 = all of it is ash. */
    private float burnt;
    /** How long this fight has lasted, for the solid moment. */
    private long fightMillis;
    /** How long the last fight has been over, for the blinking. */
    private long overMillis;
    private long lastMillis;

    /**
     * Moves everything on to this moment. Called every frame while the icon may be on the screen;
     * a second call in the same frame changes nothing.
     *
     * @param gently the player asked Minecraft for less flashing or less moving about: the eyes go
     *               out without blinking
     * @param millis any clock that never goes back
     */
    void update(boolean fighting, boolean gently, long millis) {
        long passed = Math.max(0L, millis - this.lastMillis);
        this.lastMillis = millis;
        if (passed > PAUSE_MILLIS && !fighting) {
            // Nobody saw the end of that fight. An icon that comes back half burnt would only puzzle.
            this.vanish();
        }
        if (!this.isShown()) {
            // How much of a gap was a fight is not known. So a fight found now begins now, and its first frames are seen.
            passed = passed > PAUSE_MILLIS ? 0L : Math.min(passed, FIRST_FRAME_MILLIS);
        }
        this.flareMillis = Math.min(FLARES_MILLIS, this.flareMillis + passed);
        if (fighting) {
            this.fight(passed);
        } else if (this.isShown()) {
            this.end(gently, passed);
        }
    }

    private void fight(long passed) {
        this.burnt = towards(this.burnt, 0.0F, passed, GATHERS_MILLIS);
        this.come(passed);
        this.light = towards(this.light, this.isWhole() ? 1.0F : 0.0F, passed, LIGHTS_MILLIS);
        if (this.isWhole() && !this.flared) {
            this.flared = true;
            if (this.flareMillis >= FLARES_MILLIS) {
                this.flareMillis = 0L;
            }
        }
        this.overMillis = 0L;
        this.fightMillis += passed;
        boolean calms = this.fightMillis > SOLID_MILLIS;
        this.calm = towards(this.calm, calms ? 1.0F : 0.0F, passed, calms ? CALMS_MILLIS : OPENS_MILLIS);
    }

    /** First the middle skull, and once it is solid the outer ones. */
    private void come(long passed) {
        float untilThere = (1.0F - this.presence) * FADES_IN_MILLIS;
        this.presence = towards(this.presence, 1.0F, passed, FADES_IN_MILLIS);
        this.open = towards(this.open, 1.0F, passed - untilThere, OPENS_MILLIS);
    }

    private void end(boolean gently, long passed) {
        // The next fight begins with a solid icon again, also when it starts before this one is gone.
        this.fightMillis = 0L;
        this.flared = false;
        this.overMillis += passed;
        // A fight can end while the icon still comes. It does not turn round half way.
        this.come(passed);
        this.calm = towards(this.calm, 0.0F, passed, OPENS_MILLIS);
        if (gently) {
            // Usually they are out by the end of that time; not when the player changed the setting meanwhile.
            this.light = towards(this.light, 0.0F, passed, this.overMillis <= BLINKING_MILLIS ? BLINKING_MILLIS : LIGHTS_MILLIS);
        } else {
            this.light = towards(this.light, this.isWhole() && areLit(this.overMillis) ? 1.0F : 0.0F, passed, LIGHTS_MILLIS);
        }
        if (this.overMillis <= BLINKING_MILLIS) {
            // A fight so short that the ash of the one before had not gathered yet: it still does.
            this.burnt = towards(this.burnt, 0.0F, passed, GATHERS_MILLIS);
        } else {
            // After a long frame only the time after the blinking counts for the burning.
            this.burnt = towards(this.burnt, 1.0F, Math.min(passed, this.overMillis - BLINKING_MILLIS), BURNS_MILLIS);
        }
        if (this.burnt >= 1.0F) {
            this.vanish();
        }
    }

    private void vanish() {
        this.presence = 0.0F;
        this.open = 0.0F;
        this.light = 0.0F;
        this.burnt = 0.0F;
        this.calm = 0.0F;
        this.fightMillis = 0L;
        this.overMillis = 0L;
        this.flared = false;
        this.flareMillis = FLARES_MILLIS;
    }

    /** All three skulls stand in their places and nothing of them is ash. The eyes are lit only then. */
    private boolean isWhole() {
        return this.open >= 1.0F && this.burnt <= 0.0F;
    }

    /** Whether the blinking eyes are lit this long after the fight. */
    private static boolean areLit(long millis) {
        long left = millis;
        for (int part = 0; part < BLINKS_MILLIS.length; part++) {
            left -= BLINKS_MILLIS[part];
            if (left < 0L) {
                return part % 2 == 0;
            }
        }
        return false;
    }

    /** True while there is something to draw: during a fight and until the last ash is gone after it. */
    boolean isShown() {
        return this.presence > 0.0F;
    }

    /**
     * What to draw at this moment. With nothing going on that is the whole icon: the arranging
     * screen asks for a sample then. An icon that ends right now is not a sample: it draws its
     * last, empty moment.
     */
    Look lookAt(boolean fighting, boolean gently, long millis) {
        boolean wasShown = this.isShown();
        this.update(fighting, gently, millis);
        return wasShown || fighting ? this.look() : FULL;
    }

    Look look() {
        float solid = 1.0F - (1.0F - CALM_OPACITY) * this.calm;
        return new Look(smooth(this.presence) * solid, smooth(this.open), smooth(this.light), this.flare(), this.burnt);
    }

    /** Shoots up, stays for a blink of an eye, and sinks fast at first and then ever slower. */
    private float flare() {
        if (this.flareMillis < FLARES_UP_MILLIS) {
            return (float) this.flareMillis / FLARES_UP_MILLIS;
        }
        float left = (float) (FLARES_MILLIS - this.flareMillis) / (FLARES_MILLIS - FLARE_STAYS_MILLIS);
        return left >= 1.0F ? 1.0F : left * left;
    }

    /** Moves a value towards 0 or 1, all the way in this many milliseconds. A time below 0 moves nothing. */
    private static float towards(float value, float goal, float passed, int wholeWayMillis) {
        float step = Math.max(0.0F, passed) / wholeWayMillis;
        return goal > value ? Math.min(goal, value + step) : Math.max(goal, value - step);
    }

    /** Starts and ends gently instead of at full speed. */
    private static float smooth(float way) {
        return way * way * (3.0F - 2.0F * way);
    }

    private static int sum(int[] parts) {
        int sum = 0;
        for (int part : parts) {
            sum += part;
        }
        return sum;
    }
}
