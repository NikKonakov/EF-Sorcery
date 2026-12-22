package com.sorcery.epicfightsorcery.cemoves;

/**
 * The rules of a Sorcerer's dash, in plain Java with no game classes, so they can be tested
 * without a running game.
 * <p>
 * The dash is Epic Fight's own dodge skill "Step" (key: Left Alt by default, 3 stamina).
 * {@link SorcererDodgeSkill} gives it to a Sorcerer; {@code client/DashOutOfGuard} gives it a
 * direction when it is pressed out of a block.
 */
public final class DashRules {
    private DashRules() {}

    /**
     * How long the recoil of a blocked hit keeps a bare-handed Sorcerer in place, in seconds.
     * The recoil clip is 0.5 s long, and with Epic Fight's default the whole clip locks walking
     * and turning. A mob that stays in touch, such as a slime, lands a blocked hit every 0.5 s
     * (Epic Fight gives 10 ticks without a hit after a block), so one recoil ran into the next
     * and the player could neither walk away nor turn (the author's report of Dec 22). Epic
     * Fight uses 0.2 s for the recoils of its own Parrying skill; the same value here leaves
     * 0.3 s of every half second free.
     * <p>
     * It is a constant and not a config value: Epic Fight reads it once, when the clip is
     * registered, long before a config file is loaded.
     */
    public static final float GUARD_RECOIL_LOCK_SECONDS = 0.2F;

    /**
     * True when a player should be given Epic Fight's Step skill ({@link SorcererDodgeSkill}):
     * a Sorcerer whose dodge slot is empty. A slot that already holds a dodge skill, such as
     * Roll, is never touched, and a Human learns the skill the Epic Fight way.
     */
    public static boolean shouldGiveDodgeSkill(boolean sorcerer, boolean dodgeSlotEmpty) {
        return sorcerer && dodgeSlotEmpty;
    }

    /**
     * True when the direction of a dodge has to be worked out here and not by Epic Fight.
     * <p>
     * Epic Fight reads the dodge direction from the movement keys. While a recoil locks walking,
     * Epic Fight has already blanked those keys, so it reads "no key" and sends every dodge
     * straight ahead: into the mob that was just blocked.
     *
     * @param sorcerer       the player is on the Sorcerer path
     * @param inGuardRecoil  the recoil of a blocked hit is playing
     * @param movementLocked that recoil still locks walking
     */
    public static boolean needsOwnDirection(boolean sorcerer, boolean inGuardRecoil, boolean movementLocked) {
        return sorcerer && inGuardRecoil && movementLocked;
    }

    /**
     * Which way a dodge out of a block goes.
     *
     * @param backward true plays the dodge's backward clip, false its forward clip
     * @param yaw      where the body turns before the clip plays, in degrees, -180 to 180
     */
    public record Direction(boolean backward, float yaw) {}

    /**
     * The direction of a dodge from the movement keys as they are really held, with Epic Fight's
     * own arithmetic ({@code DodgeSkill.gatherArguments}): the forward clip, turned toward the
     * keys; the backward clip when "back" is held.
     * <p>
     * One case differs from Epic Fight on purpose: with no key held the dodge goes backward,
     * away from what was blocked, where Epic Fight would go forward.
     *
     * @param cameraYaw where the camera looks, in degrees
     */
    public static Direction outOfGuard(boolean up, boolean down, boolean left, boolean right, float cameraYaw) {
        int vertical = (up ? 1 : 0) - (down ? 1 : 0);
        int horizontal = (left ? 1 : 0) - (right ? 1 : 0);
        if (vertical == 0 && horizontal == 0) {
            return new Direction(true, wrapDegrees(cameraYaw));
        }
        float turn = 90.0F * horizontal * (1 - Math.abs(vertical)) + 45.0F * vertical * horizontal;
        return new Direction(vertical < 0, wrapDegrees(cameraYaw - turn));
    }

    /** Brings an angle into the range from -180 (included) to 180 (not included), as Minecraft does. */
    static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        }
        if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
    }
}
