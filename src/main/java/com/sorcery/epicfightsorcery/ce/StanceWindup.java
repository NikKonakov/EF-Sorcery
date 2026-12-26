package com.sorcery.epicfightsorcery.ce;

/**
 * The wind-up of the stance a Sorcerer takes on entering battle mode (asked for by the author
 * after the play-test of milestone M2): for a moment the Sorcerer is slowed almost to a
 * standstill, and only then the Focus gets its charge. That moment of being an easy target is
 * the price.
 * <p>
 * One of these belongs to each player, on the server. It is pure Java and knows nothing of
 * Minecraft: {@link FocusCharge} tells it how much health the player has, once a tick, does
 * what the answer says, and slows the player while {@link #isActive} is true.
 * <p>
 * The rules:
 * <ul>
 *   <li>the stance is taken with {@link #begin} and takes a set number of ticks;</li>
 *   <li>losing health cancels it;</li>
 *   <li>a cancelled or completed stance does nothing more until it is taken again, and outside a
 *       fight it may be taken again as often as the player likes;</li>
 *   <li>in a fight the charge comes once (the new rules of the Focus, Dec 25): leaving battle mode and
 *       entering it again in the same fight gives nothing more. See {@link #mayBegin};</li>
 *   <li>outside a fight the stance is taken every time, also with nothing to give (the author, Dec 26: he saw it once and
 *       then never again). Then it is only shown: half as long, half as slow, and his own next move ends it;</li>
 *   <li>it lasts at least as long as the clip that shows how he gets ready (the author, Dec 26: every style has its
 *       own length). See {@link #lasts}.</li>
 * </ul>
 */
public final class StanceWindup {

    /** What one tick came to. */
    public enum Step {
        /** No stance is being taken. */
        IDLE,
        /** The stance is held and the time is running. */
        WINDING,
        /** This tick completed the stance. It is answered once per stance. */
        DONE,
        /** This tick cancelled the stance: the player was hit. */
        CANCELLED
    }

    private boolean active;
    private int ticks;
    private float lastHealth;
    /** False for a stance that is only shown. */
    private boolean gives;
    /** Which of his style's ways into the stance he takes, counted from 1, and how many ticks its clip runs. */
    private int entry = 1;
    private int entryTicks;
    private boolean entryIsBroken;
    /** A stance has given its charge, and the fight it was given in, or that began right after it, is not over. */
    private boolean givenInThisFight;

    /**
     * May the stance be taken now? Always outside a fight. In a fight only until one has given its charge:
     * the quarter is a way into the fight, not something to fetch again and again in the middle of it.
     *
     * @param inCombat the player is in a fight ({@code CombatTracker.isInCombat})
     */
    public boolean mayBegin(boolean inCombat) {
        fightIs(inCombat);
        return !givenInThisFight;
    }

    /** A stance was completed and gave its charge. */
    public void given() {
        givenInThisFight = true;
    }

    /**
     * Tells the stance whether a fight is on. {@link FocusCharge} says so once a second and whenever the
     * stance is asked for: the first "no" after a charge was given lets the next fight have one again.
     */
    public void fightIs(boolean on) {
        if (!on) {
            givenInThisFight = false;
        }
    }

    /** For the test panel: a charge was given and the fight is still on. */
    public boolean wasGivenInThisFight() {
        return givenInThisFight;
    }

    /** The player takes the stance, with this much health, and it is to charge the Focus. Starts the time from zero. */
    public void begin(float health) {
        begin(health, true);
    }

    /** The same. {@code gives}: whether it is to charge the Focus, or only to be seen. */
    public void begin(float health, boolean gives) {
        begin(health, gives, 1, 0);
    }

    /** The same with the way into the stance that was drawn for him ({@code registry/SorceryEntries}) and the ticks its clip runs, 0 for none. */
    public void begin(float health, boolean gives, int entry, int entryTicks) {
        this.gives = gives;
        this.entry = entry;
        this.entryTicks = entryTicks;
        this.entryIsBroken = false;
        active = true;
        ticks = 0;
        lastHealth = health;
    }

    /** Which way into the stance he is taking, counted from 1; 0 while he takes none. */
    public int entry() {
        return active ? entry : 0;
    }

    /** He strikes, dodges or blocks while the stance charges the Focus: the charge goes on, but he no longer moves through his way into the stance. */
    public void breakEntry() {
        entryIsBroken = true;
    }

    /** Has the stance come to this tick of its clip, and is the clip still to be seen? True for one tick. */
    public boolean entryIsAt(int tick) {
        return active && !entryIsBroken && ticks == tick;
    }

    /**
     * How many ticks this stance takes: its share of the config's time, and never less than its clip runs. A config of 0
     * keeps meaning "at once".
     *
     * @param configTicks the time of the config, in ticks
     */
    public int lasts(int configTicks) {
        return configTicks <= 0 ? 0 : Math.max(Math.round(configTicks * share()), entryTicks);
    }

    /** What of the wind-up's time and of its slow-down this stance has: all, or half when it is only shown. */
    public float share() {
        return gives ? 1.0F : 0.5F;
    }

    /** Does this stance charge the Focus when it is complete? */
    public boolean gives() {
        return gives;
    }

    /** The player gave the stance up, for example by leaving battle mode. */
    public void cancel() {
        active = false;
    }

    /** True from {@link #begin} until the stance is completed or cancelled. */
    public boolean isActive() {
        return active;
    }

    /**
     * How far the wind-up has come, from 0 (just taken, or no stance) to 1 (about to complete).
     * For whoever draws the stance.
     */
    public float progress(int windupTicks) {
        if (!active || windupTicks <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, ticks / (float) windupTicks);
    }

    /**
     * One game tick.
     *
     * @param health      the player's health now; less than a tick ago means they were hit
     * @param windupTicks how long the stance takes, in ticks
     */
    public Step tick(float health, int windupTicks) {
        if (!active) {
            return Step.IDLE;
        }
        boolean hit = health < lastHealth;
        lastHealth = health;
        if (hit) {
            active = false;
            return Step.CANCELLED;
        }
        ticks++;
        if (ticks >= windupTicks) {
            active = false;
            return Step.DONE;
        }
        return Step.WINDING;
    }
}
