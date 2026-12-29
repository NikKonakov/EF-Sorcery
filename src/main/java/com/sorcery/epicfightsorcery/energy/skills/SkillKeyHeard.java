package com.sorcery.epicfightsorcery.energy.skills;

/**
 * What a player hears of his own skill key (the author: a sound is needed "when you activate the cursed energy", and when
 * it is deactivated, "that matters too"). He hears his own switching and nothing else: the energy is lit when his key goes
 * on and the server then shows it on his forearms ({@link SkillKey#isShown}), and it goes out when his key goes off while it
 * is shown there. A key that lights nothing, because his bar holds the price of no skill, is silent. So is energy that
 * comes and goes under a key that stays on, as the bar empties and refills in a fight: nobody switched it.
 * <p>
 * The key is held, not switched, so a short press gives both moments within a breath, and a skill that begins right after
 * the first has its own voice on top. So "out" is heard only after the energy was lit for a while, and neither is heard
 * again before a pause is over.
 * <p>
 * Plain Java without a Minecraft import. One per client, for the player of that client ({@code client/SkillKeyClient}).
 */
public final class SkillKeyHeard {
    /** What is heard in one tick. */
    public enum Says { NOTHING, LIT, OUT }

    /** So many ticks the server's answer to a key that went on may take: the way of two packets and a tick of the server, with room for a slow line. */
    public static final long ANSWER_TICKS = 10;

    private static final long NEVER = Long.MIN_VALUE;

    private boolean known;
    private boolean keyOn;
    private boolean shown;
    /** His key went on and the server has not shown the energy yet. */
    private boolean waits;
    private long keyOnSince;
    private long shownSince;
    private long heardLitAt = NEVER;
    private long heardOutAt = NEVER;

    /**
     * Call every tick of his life.
     *
     * @param nowKeyOn      his own key is on, as his client knows it at once
     * @param nowShown      his next move may be a skill, as the server shows it to everybody
     * @param tick          a count of ticks that only grows while this object is kept
     * @param shortestTicks "out" is heard only after the energy was shown for so many ticks
     * @param pauseTicks    so many ticks pass at least between two "lit", and between two "out"
     */
    public Says tick(boolean nowKeyOn, boolean nowShown, long tick, long shortestTicks, long pauseTicks) {
        boolean wasKeyOn = keyOn;
        boolean wasShown = shown;
        keyOn = nowKeyOn;
        shown = nowShown;
        if (!known) {
            // What is on when he comes into a world was not switched by him just now.
            known = true;
            waits = false;
            shownSince = tick;
            return Says.NOTHING;
        }
        if (nowShown && !wasShown) {
            shownSince = tick;
        }
        if (nowKeyOn && !wasKeyOn) {
            keyOnSince = tick;
            waits = true;
        }
        if (!nowKeyOn && wasKeyOn) {
            waits = false;
            // The server still shows it in the tick in which the key goes off; one tick later it may be gone already.
            if ((nowShown || wasShown) && tick - shownSince >= shortestTicks && rested(heardOutAt, tick, pauseTicks)) {
                heardOutAt = tick;
                return Says.OUT;
            }
            return Says.NOTHING;
        }
        if (waits && nowShown) {
            waits = false;
            if (rested(heardLitAt, tick, pauseTicks)) {
                heardLitAt = tick;
                return Says.LIT;
            }
        } else if (waits && tick - keyOnSince > ANSWER_TICKS) {
            // Nothing was lit by this press. Energy that comes later, as the bar refills, comes without a sound.
            waits = false;
        }
        return Says.NOTHING;
    }

    /** Another player object, or none: the next tick only looks. */
    public void forget() {
        known = false;
        heardLitAt = NEVER;
        heardOutAt = NEVER;
    }

    private static boolean rested(long heardAt, long tick, long pauseTicks) {
        return heardAt == NEVER || tick - heardAt >= pauseTicks;
    }
}
