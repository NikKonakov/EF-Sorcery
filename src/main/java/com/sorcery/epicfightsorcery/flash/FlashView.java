package com.sorcery.epicfightsorcery.flash;

/**
 * What a player's own game is told about his gauge of Black Flash and about his Zone, so that it can draw them: the bolts in the
 * corners of the screen, and the rim that burns down. It travels in {@code SorceryView.Own}. The others are told no number, only what they see on his fists
 * ({@code data/FlashShown}).
 * <p>
 * The lock is sent as the moment it ends and not as the ticks that are left: that number would be another one every
 * tick, and the state would be sent twenty times a second for as long as the lock runs. The game on his side has the same
 * clock ({@code level.getGameTime()}) and counts down by itself. The Zone is sent in the same way.
 * <p>
 * No Minecraft import.
 *
 * @param gauge       the gauge, 0 to 1
 * @param lockedUntil the game time of the level at which the lock ends; 0 when the gauge is not locked
 * @param lockTicks   how long the whole lock is, in game ticks, so that the picture knows which share of it is left
 * @param asleep      the gauge takes nothing, as after the Zone
 * @param zoneUntil   the game time of the level at which the Zone ends; 0 when he is not in it
 * @param zoneTicks   what the time that is left of the Zone is measured against ({@link ZoneModel#whole})
 */
public record FlashView(float gauge, long lockedUntil, int lockTicks, boolean asleep, long zoneUntil, int zoneTicks) {

    /** Nothing to draw: the view of another player, and of a player nothing is known about yet. */
    public static final FlashView NONE = new FlashView(0.0F, 0L, 0, false, 0L, 0);

    /**
     * @param lockTicksLeft how long the lock still runs, 0 when the gauge is not locked
     * @param lockTicks     how long a whole lock is
     * @param now           the game time of the level
     */
    public static FlashView of(float gauge, int lockTicksLeft, int lockTicks, long now) {
        return new FlashView(gauge, lockTicksLeft > 0 ? now + lockTicksLeft : 0L, lockTicksLeft > 0 ? Math.max(lockTicksLeft, lockTicks) : 0, false, 0L, 0);
    }

    /** The same gauge of somebody in the Zone. */
    FlashView inZone(long until, int whole) {
        return new FlashView(gauge, lockedUntil, lockTicks, false, until, whole);
    }

    /** The same gauge after the Zone. */
    FlashView fallsAsleep() {
        return new FlashView(gauge, lockedUntil, lockTicks, true, 0L, 0);
    }

    public boolean isInZone(long now) {
        return zoneUntil > now;
    }

    /** The share of the Zone that is left, 1 when it has just begun and 0 outside it: how much of the rim still burns. */
    public float zoneLeft(long now) {
        return isInZone(now) ? ZoneModel.left((int) (zoneUntil - now), zoneTicks) : 0.0F;
    }

    /** Seconds until the Zone ends. */
    public float zoneSecondsLeft(long now) {
        return isInZone(now) ? (zoneUntil - now) / (float) FlashModel.TICKS : 0.0F;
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
