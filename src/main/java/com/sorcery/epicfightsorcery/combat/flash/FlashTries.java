package com.sorcery.epicfightsorcery.combat.flash;

/**
 * How near a Sorcerer at Mastery is to his first Black Flash: the tries that have counted so far ({@link FirstFlash}). Saved with his
 * progress. Plain Java without a Minecraft import.
 *
 * @param counted  how many tries have counted
 * @param weighed  the same tries, each with its weight: this is what the chance rises by
 * @param lastBlow what kind of blow the last one was
 * @param lastAt   how long he had fought at this step when it was made, in ticks of real fighting
 */
public record FlashTries(int counted, float weighed, String lastBlow, int lastAt) {
    public static final FlashTries NONE = new FlashTries(0, 0.0F, "", 0);

    public FlashTries {
        // A save edited by hand must not lock him out or give it away.
        counted = Math.max(0, counted);
        weighed = weighed > 0.0F ? Math.min(weighed, counted) : 0.0F;
        lastAt = Math.max(0, lastAt);
    }

    /** Ticks of real fighting since the last try; a very large number before the first one, and when the clock was set back. */
    public int since(int foughtTicks) {
        return counted == 0 || foughtTicks < lastAt ? Integer.MAX_VALUE : foughtTicks - lastAt;
    }

    /** One more that counts. */
    public FlashTries with(String blow, int foughtTicks, FirstFlashTuning tuning) {
        boolean same = counted > 0 && blow.equals(lastBlow);
        return new FlashTries(counted + 1, weighed + FirstFlash.weight(same, tuning), blow, foughtTicks);
    }

    /** The chance of the newest of them. */
    public float chance(FirstFlashTuning tuning) {
        return FirstFlash.chance(weighed, counted, tuning);
    }
}
