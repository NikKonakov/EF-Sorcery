package com.sorcery.epicfightsorcery.flash;

import java.util.ArrayList;
import java.util.List;

/**
 * The gauge of Black Flash as plain arithmetic: what fills it, what lowers it, and what a full one does.
 * <p>
 * The gauge is a share from 0 (empty) to 1 (full). It is the reward for knowing the moveset: blows that land fill it, and a
 * blow he has just used fills it less, so that one quick poke repeated gets nowhere. A blow he takes lowers it. A full
 * gauge is <b>locked</b> for a while: nothing lowers it, and in that time one of his style's delivering moves
 * ({@link FlashMove}) is a Black Flash when it lands. When the lock ends unused, part of the gauge is gone.
 * <p>
 * The class has no Minecraft import and keeps no state. Each method takes numbers and returns numbers, so
 * {@code FlashModelTest} proves every rule without the game. Methods that end in {@code Tick} describe one game tick.
 */
public final class FlashModel {
    /** Game ticks in a second. */
    public static final int TICKS = 20;

    private FlashModel() {}

    /** What can fill the gauge. */
    public enum Feed {
        /** An ordinary attack that lands. */
        HIT,
        /** A special move that lands. */
        SPECIAL,
        /** A parry, or a dodge that let a real blow pass. It depends on the enemy, so it is never "the same again". */
        DEFENCE,
        /** An ordinary attack with the energy put in at the touch. */
        TIMED_HIT
    }

    /** What the edge of the screen shows. */
    public enum Stage {
        /** Under a third: nothing, so that a short fight stays clean. */
        NOTHING,
        /** A third to two thirds: violet embers low in the corners. */
        EMBERS,
        /** Two thirds to full: violet fire with red tips climbs the edges. */
        FIRE,
        /** Full and locked: red fire all round. */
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
        if (tuning.piecesToFull() <= 0.0F) {
            return 0.0F;
        }
        float pieces = switch (feed) {
            case HIT -> tuning.pieceHit();
            case SPECIAL -> tuning.pieceSpecial() + (chained ? tuning.pieceChain() : 0.0F);
            case DEFENCE -> tuning.pieceDefence();
            case TIMED_HIT -> tuning.pieceTimedHit();
        };
        if (repeated && feed != Feed.DEFENCE) {
            pieces *= clamp01(tuning.repeatShare());
        }
        if (inZone) {
            pieces *= Math.max(0.0F, tuning.zoneFactor());
        }
        return Math.max(0.0F, pieces) / tuning.piecesToFull();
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

    /** The gauge after a gain. A locked or sleeping gauge takes nothing: the game asks {@link #takes} first. */
    public static float afterGain(float gauge, float gain) {
        return clamp01(gauge + Math.max(0.0F, gain));
    }

    /** False while the gauge is locked (it is full) and while it sleeps after the Zone. */
    public static boolean takes(boolean locked, boolean asleep) {
        return !locked && !asleep;
    }

    /** True when a gain has just filled the gauge: the lock begins. */
    public static boolean fills(float before, float after) {
        return before < 1.0F && after >= 1.0F;
    }

    // =====================================================================
    // Lowering
    // =====================================================================

    /**
     * The gauge after a blow that hurt him. A blocked or parried blow takes no health and so nothing here.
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
     * The gauge one tick later, with nothing done.
     *
     * @param idleTicks ticks since the last action that fed the gauge
     */
    public static float drainTick(float gauge, int idleTicks, boolean locked, FlashTuning tuning) {
        if (locked || idleTicks < Math.round(tuning.graceSeconds() * TICKS) || tuning.drainSeconds() <= 0.0F) {
            return gauge;
        }
        return clamp01(gauge - 1.0F / (tuning.drainSeconds() * TICKS));
    }

    // =====================================================================
    // Full
    // =====================================================================

    /** How long a gauge that has just filled is locked, in ticks. */
    public static int lockTicks(FlashTuning tuning) {
        return Math.max(0, Math.round(tuning.lockSeconds() * TICKS));
    }

    /** The gauge when the lock ends and no Black Flash has landed. */
    public static float afterLock(FlashTuning tuning) {
        return clamp01(tuning.afterLock());
    }

    /** The share of the lock that is left, 1 when it has just begun: how high the red fire still burns. */
    public static float lockLeft(int lockTicksLeft, FlashTuning tuning) {
        int whole = lockTicks(tuning);
        return whole <= 0 ? 0.0F : clamp01(lockTicksLeft / (float) whole);
    }

    // =====================================================================
    // What he sees
    // =====================================================================

    /** What the edge of his screen shows for this gauge. */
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
        return gauge < 2.0F / 3.0F ? Stage.EMBERS : Stage.FIRE;
    }

    /** How far the gauge is through its stage, from 0 to 1: how much of the edge the embers or the fire have taken. */
    public static float withinStage(float gauge) {
        float third = 1.0F / 3.0F;
        float value = clamp01(gauge);
        return value >= 1.0F ? 1.0F : (value % third) / third;
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
