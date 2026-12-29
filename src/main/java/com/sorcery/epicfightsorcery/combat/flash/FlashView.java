package com.sorcery.epicfightsorcery.combat.flash;

/**
 * What a player's own game is told about his gauge of Black Flash, so that it can draw it: the bolts in the corners of the
 * screen. It travels in {@code SorceryView.Own}. The others are told no number, only what they see on his fists
 * ({@code core/data/FlashShown}). His Zone is no secret and stands apart: {@link ZoneView}.
 * <p>
 * The lock is sent as the moment it ends and not as the ticks that are left: that number would be another one every
 * tick, and the state would be sent twenty times a second for as long as the lock runs. The game on his side has the same
 * clock ({@code level.getGameTime()}) and counts down by itself.
 * <p>
 * No Minecraft import.
 *
 * @param gauge       the gauge, 0 to 1
 * @param lockedUntil the game time of the level at which the lock ends; 0 when the gauge is not locked
 * @param lockTicks   how long the whole lock is, in game ticks, so that the picture knows which share of it is left
 * @param asleep      the gauge takes nothing, as after the Zone
 */
public record FlashView(float gauge, long lockedUntil, int lockTicks, boolean asleep) {

    /** Nothing to draw: the view of another player, and of a player nothing is known about yet. */
    public static final FlashView NONE = new FlashView(0.0F, 0L, 0, false);

    /**
     * @param lockTicksLeft how long the lock still runs, 0 when the gauge is not locked
     * @param lockTicks     how long a whole lock is
     * @param now           the game time of the level
     */
    public static FlashView of(float gauge, int lockTicksLeft, int lockTicks, long now) {
        return new FlashView(gauge, lockTicksLeft > 0 ? now + lockTicksLeft : 0L, lockTicksLeft > 0 ? Math.max(lockTicksLeft, lockTicks) : 0, false);
    }

    /** The same gauge after the Zone. */
    FlashView fallsAsleep() {
        return new FlashView(gauge, lockedUntil, lockTicks, true);
    }

    public boolean isLocked(long now) {
        return lockedUntil > now;
    }

    /** What the corners show at this moment. */
    public FlashModel.Stage stage(long now) {
        return FlashModel.stage(gauge, isLocked(now), asleep);
    }

    /** How far the gauge is through its stage, 0 to 1: how far the bolts of that stage have grown. */
    public float withinStage() {
        return FlashModel.withinStage(gauge);
    }

    /** The share of the lock that is left, 1 when it has just begun and 0 when it is over or the gauge is not locked. */
    public float lockLeft(long now) {
        if (!isLocked(now) || lockTicks <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, (lockedUntil - now) / (float) lockTicks);
    }
}
