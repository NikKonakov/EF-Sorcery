package com.sorcery.epicfightsorcery.flash;

import java.util.ArrayList;
import java.util.List;

/**
 * The gauge of Black Flash as plain arithmetic: what fills it, what lowers it, and what a full one does.
 * <p>
 * The gauge is a share from 0 (empty) to 1 (full). It is the reward for knowing the moveset: blows that land fill it, and a
 * blow he has just used fills it less, so that one quick poke repeated gets nowhere. A blow he takes lowers it. A full
 * gauge is <b>locked</b> for a while: nothing lowers it, and in that time one of his style's delivering moves
 * ({@link FlashMove}) is a Black Flash when it lands ({@link FlashStrike#delivers}). When the lock ends unused, part of the gauge is gone.
 * <p>
 * The order for one blow that lands: first ask whether it is a Black Flash, then feed the gauge with it only if it is not. So a
 * blow never fills the gauge and spends it in one.
 * <p>
 * The class has no Minecraft import and keeps no state. Each method takes numbers and returns numbers, so
 * {@code FlashModelTest} proves every rule without the game. Methods that end in {@code Tick} describe one game tick.
 */
public final class FlashModel {
    /** Game ticks in a second. */
    public static final int TICKS = 20;
    /** How much a gauge may lack and still be full. */
    private static final float ALMOST = 0.0005F;

    private FlashModel() {}

    /** How the gauge fills right now. */
    public enum Refill {
        /** With good fighting: outside the Zone. */
        BY_BLOWS,
        /** By itself, in the Zone ({@link #rested}). */
        BY_TIME,
        /** Not at all: in the Zone, while the picture of a Black Flash stands. */
        STANDS
    }

    /** What can fill the gauge. */
    public enum Feed {
        /** An ordinary attack that lands. */
        HIT,
        /** A special move that lands. */
        SPECIAL,
        /** A parry, or a dodge that let a real blow pass. It depends on the enemy, so it is never "the same again". */
        DEFENCE,
        /** An ordinary attack with the energy put in at the touch. */
        TIMED_HIT,
        /** The answer to a shot that lands. Like a parry it depends on the enemy. */
        SHOT_ANSWER
    }

    /** What the corners of the screen show: black and red bolts that grow with the gauge. */
    public enum Stage {
        /** Under a third: nothing, so that a short fight stays clean. */
        NOTHING,
        /** A third to two thirds: one thin bolt in each lower corner. */
        LOWER_CORNERS,
        /** Two thirds to full: thicker bolts in all four corners. */
        ALL_CORNERS,
        /** Full and locked: the bolts run toward each other along the edges, and draw back as the lock runs out. */
        LOCKED,
        /** After the Zone: the gauge takes nothing. */
        ASLEEP
    }

    // =====================================================================
    // Filling
    // =====================================================================

    /**
     * The share of the gauge one action adds.
     *
     * @param repeated the blow was among his last ones ({@link #isRepeated}); never true for {@link Feed#DEFENCE}
     * @param chained  a special that came out of his own series without a pause
     * @param inZone   he is in the Zone, where the next Black Flash is nearer
     */
    public static float gain(Feed feed, boolean repeated, boolean chained, boolean inZone, FlashTuning tuning) {
        if (!(tuning.piecesToFull() > 0.0F)) {
            return 0.0F;
        }
        float pieces = switch (feed) {
            case HIT -> atLeastNothing(tuning.pieceHit());
            case SPECIAL -> atLeastNothing(tuning.pieceSpecial()) + (chained ? atLeastNothing(tuning.pieceChain()) : 0.0F);
            case DEFENCE -> atLeastNothing(tuning.pieceDefence());
            case TIMED_HIT -> atLeastNothing(tuning.pieceTimedHit());
            case SHOT_ANSWER -> atLeastNothing(tuning.pieceShotAnswer());
        };
        if (repeated && feed != Feed.DEFENCE && feed != Feed.SHOT_ANSWER) {
            pieces *= clamp01(tuning.repeatShare());
        }
        if (inZone) {
            pieces *= Math.max(0.0F, tuning.zoneFactor());
        }
        return atLeastNothing(pieces) / tuning.piecesToFull();
    }

    /** True when this blow is among the ones he remembers as used. */
    public static boolean isRepeated(List<String> lastBlows, String blow) {
        return lastBlows.contains(blow);
    }

    /** His last blows with this one added, the oldest dropped: at most {@code memory} of them, the newest last. */
    public static List<String> remember(List<String> lastBlows, String blow, FlashTuning tuning) {
        List<String> blows = new ArrayList<>(lastBlows);
        blows.remove(blow);
        blows.add(blow);
        while (blows.size() > Math.max(0, tuning.memory())) {
            blows.remove(0);
        }
        return List.copyOf(blows);
    }

    /**
     * The gauge after a gain. A locked or sleeping gauge takes nothing: the game asks {@link #takes} first. A gauge that lacks less
     * than a hundredth of a piece is full: twelve times a twelfth is a hair under 1 in floating point, and the twelfth blow has to
     * start the lock.
     */
    public static float afterGain(float gauge, float gain) {
        float after = clamp01(gauge + atLeastNothing(gain));
        return after >= 1.0F - ALMOST ? 1.0F : after;
    }

    /**
     * False while the gauge is locked (it is full), while it sleeps after the Zone, and in a Zone that can hold no further Black
     * Flash: a gauge filled there would promise one that cannot come.
     *
     * @param zoneIsFull he is in the Zone and it has had all its Black Flashes ({@link ZoneModel#mayFlashAgain})
     */
    public static boolean takes(boolean locked, boolean asleep, boolean zoneIsFull) {
        return !locked && !asleep && !zoneIsFull;
    }

    /** True when a gain has just filled the gauge: the lock begins. */
    public static boolean fills(float before, float after) {
        return before < 1.0F && after >= 1.0F;
    }

    /** So many ticks lie between two steps of a gauge that fills by itself: each step is sent to his game. */
    private static final int REST_STEP_TICKS = 5;

    /**
     * The gauge in the Zone, where it fills by itself: after a Black Flash it rests, and then the next one is ready.
     *
     * @param ticks how long it has rested
     */
    public static float rested(int ticks, FlashTuning tuning) {
        int whole = Math.round(Math.max(0.0F, tuning.zoneRestSeconds()) * TICKS);
        return ticks >= whole ? 1.0F : Math.max(0, ticks) / REST_STEP_TICKS * REST_STEP_TICKS / (float) whole;
    }

    // =====================================================================
    // Lowering
    // =====================================================================

    /**
     * The gauge after a blow that hurt him. A blow is damage somebody dealt him: fire, poison and a fall are none. A blocked or
     * parried blow takes no health and so nothing here.
     *
     * @param healthShareLost the damage as a share of his full health, 0.33 for a third of his hearts
     */
    public static float afterDamage(float gauge, float healthShareLost, boolean locked, FlashTuning tuning) {
        if (locked && tuning.lockedAgainstDamage()) {
            return gauge;
        }
        return clamp01(gauge - Math.max(0.0F, healthShareLost) * Math.max(0.0F, tuning.lossPerHealthShare()));
    }

    /**
     * The gauge one tick later, with nothing done. It drains in steps of one second and not a little every tick: each change
     * is sent to his game, and once a second is enough for a picture (the Focus leaks the same way).
     *
     * @param idleTicks ticks since the last action that fed the gauge
     */
    public static float drainTick(float gauge, int idleTicks, boolean locked, FlashTuning tuning) {
        int draining = idleTicks - Math.round(Math.max(0.0F, tuning.graceSeconds()) * TICKS);
        if (locked || draining <= 0 || draining % TICKS != 0 || tuning.drainSeconds() <= 0.0F) {
            return gauge;
        }
        float after = clamp01(gauge - 1.0F / tuning.drainSeconds());
        // Twenty twentieths leave a hair in floating point, which would be one more step of nothing.
        return after <= ALMOST ? 0.0F : after;
    }

    // =====================================================================
    // Full
    // =====================================================================

    /** How long a gauge that has just filled is locked, in ticks. */
    public static int lockTicks(FlashTuning tuning) {
        return Math.max(0, Math.round(tuning.lockSeconds() * TICKS));
    }

    /** The gauge after a Black Flash: it is spent, and the lock is over. */
    public static float afterFlash() {
        return 0.0F;
    }

    /**
     * The gauge when the Zone ends. A lock that began in the Zone ends with it, unused: the gauge sleeps from here on
     * ({@link ZoneModel#sleepTicks}), and a guarantee carried out of the Zone would get round the limit of Black Flashes in one Zone.
     */
    public static float whenTheZoneEnds() {
        return 0.0F;
    }

    /** The gauge when the lock ends and no Black Flash has landed. */
    public static float afterLock(FlashTuning tuning) {
        return clamp01(tuning.afterLock());
    }

    /** The share of the lock that is left, 1 when it has just begun: how far along the edges the bolts still reach. */
    public static float lockLeft(int lockTicksLeft, FlashTuning tuning) {
        int whole = lockTicks(tuning);
        return whole <= 0 ? 0.0F : clamp01(lockTicksLeft / (float) whole);
    }

    // =====================================================================
    // What he sees
    // =====================================================================

    /** What the corners of his screen show for this gauge. */
    public static Stage stage(float gauge, boolean locked, boolean asleep) {
        if (asleep) {
            return Stage.ASLEEP;
        }
        if (locked) {
            return Stage.LOCKED;
        }
        if (gauge < 1.0F / 3.0F) {
            return Stage.NOTHING;
        }
        return gauge < 2.0F / 3.0F ? Stage.LOWER_CORNERS : Stage.ALL_CORNERS;
    }

    /** How far the gauge is through its stage, from 0 to 1: how far the bolts of that stage have grown. */
    public static float withinStage(float gauge) {
        float third = 1.0F / 3.0F;
        float value = clamp01(gauge);
        return value >= 1.0F ? 1.0F : (value % third) / third;
    }

    private static float clamp01(float value) {
        return Float.isNaN(value) ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
    }

    /** A setting below nothing, or one that is no number, gives nothing: it must not take away what another piece gave. */
    private static float atLeastNothing(float value) {
        return Float.isNaN(value) ? 0.0F : Math.max(0.0F, value);
    }

    /**
     * Where the clip of an ordinary attack is in the picture of a Black Flash: it goes on to the struck picture and not past it. Where it is
     * further already, with a late tap or a late message, it stands at once.
     *
     * @param before   seconds on its timeline a tick ago
     * @param after    where it would be now
     * @param standsAt the struck picture
     */
    public static float clipStands(float before, float after, float standsAt) {
        return Math.max(before, Math.min(after, standsAt));
    }
}
