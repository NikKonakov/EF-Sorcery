package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.combat.flash.FlashMove.Situation;

/**
 * The Zone, the state after a Black Flash, as plain arithmetic: how long it is, what lengthens and shortens it, and how long
 * the gauge sleeps after it.
 * <p>
 * The Zone gives no protection. Every blow is a little harder, a strengthened attack costs no Focus, and the gauge fills by
 * itself ({@link FlashModel#rested}), so that a further Black Flash is near; it lengthens the Zone, up to a limit. A blow
 * that hurts him shortens it. Afterwards the gauge takes nothing for a while: he is spent.
 * <p>
 * Not the sweep out of a block, which the config calls "zone" too: that one is an attack, this one is a state.
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class ZoneModel {
    private ZoneModel() {}

    /** How long the Zone is that this situation opens, in ticks: the harder the move was to land, the longer. */
    public static int openTicks(Situation situation, ZoneTuning tuning) {
        float seconds = switch (situation) {
            case SERIES -> tuning.shortSeconds();
            case DEFENCE -> tuning.middleSeconds();
            case SIGNATURE -> tuning.longSeconds();
        };
        return ticks(seconds);
    }

    /**
     * True when one more Black Flash may land in this Zone.
     *
     * @param flashes Black Flashes in this Zone so far, the one that opened it counted
     */
    public static boolean mayFlashAgain(int flashes, ZoneTuning tuning) {
        return flashes < tuning.maxFlashes();
    }

    /**
     * The Zone's time after a further Black Flash. The harder move adds more here too, or the quick one would be the best choice
     * as soon as he is in the Zone. A move that is new in this Zone adds more than one that has landed one in it before, so whoever fights
     * with all he has stays in it longer than whoever repeats the easiest move.
     *
     * @param isNew its move has landed no Black Flash in this Zone yet
     */
    public static int afterNextFlash(int ticksLeft, Situation situation, boolean isNew, ZoneTuning tuning) {
        return Math.max(0, ticksLeft) + Math.round(openTicks(situation, tuning) * Math.max(0.0F, isNew ? tuning.newShare() : tuning.nextShare()));
    }

    /** The Zone's time after a blow that hurt him. A blocked or parried blow takes nothing, and neither do fire, poison or a fall. */
    public static int afterBlowTaken(int ticksLeft, ZoneTuning tuning) {
        return Math.max(0, ticksLeft - ticks(tuning.secondsLostPerBlow()));
    }

    /**
     * How long the gauge takes nothing after the Zone, in ticks.
     *
     * @param ticksLasted how long the Zone lasted in the end
     */
    public static int sleepTicks(int ticksLasted, ZoneTuning tuning) {
        return Math.round(Math.max(0, ticksLasted) * Math.max(0.0F, tuning.sleepShare()));
    }

    /** What a blow of his is multiplied by. */
    public static float damageFactor(boolean inZone, ZoneTuning tuning) {
        return inZone ? Math.max(0.0F, tuning.damageFactor()) : 1.0F;
    }

    /**
     * The share of the Zone that is left, 1 when it has just begun.
     *
     * @param whole the time it is measured against ({@link #whole})
     */
    public static float left(double ticksLeft, int whole) {
        return whole <= 0 ? 0.0F : (float) Math.max(0.0, Math.min(1.0, ticksLeft / whole));
    }

    /**
     * What the share is measured against after the Zone's time has changed. When a further Black Flash makes the time longer than the
     * whole, the whole grows with it: the share is 1 again and falls from there. Otherwise it would stand at 1 for
     * seconds and tell nothing.
     */
    public static int whole(int wholeBefore, int ticksLeft) {
        return Math.max(wholeBefore, ticksLeft);
    }

    private static int ticks(float seconds) {
        return Math.max(0, Math.round(seconds * FlashModel.TICKS));
    }
}
