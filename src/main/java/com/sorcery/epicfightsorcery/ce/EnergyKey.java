package com.sorcery.epicfightsorcery.ce;

/**
 * One player's energy key on the server (the second step of the new rules of the Focus, the author's idea).
 * The key has one meaning: "put energy into it". It is today's Charge key, mouse button 4.
 * <ul>
 *   <li>A short press: the next blow gets energy, from Mastery on a special too ({@code special/SpecialCharge}). The press waits for a few seconds
 *       ({@code energyKey.pressLastsSeconds}) and then goes out.</li>
 *   <li>A second press while the first one waits takes it back, but only while no blow or special is under way.
 *       If that press stays down longer than a tap, it is a hold like every other.</li>
 *   <li>Held: everything gets energy for as long as he holds it.</li>
 *   <li>Left alone: everything is plain, and the Focus stays.</li>
 * </ul>
 * A press is used up by the first thing that takes energy with it; a miss, and a blow for which the Focus was
 * not enough, leave it waiting.
 * <p>
 * With {@code energyKey.toggle} a press turns the energy on and the next press turns it off, with no time
 * limit: for whoever cannot hold a key and click at the same time.
 * <p>
 * Plain Java without a Minecraft import. Time is the level's game time in ticks. Kept in
 * {@code SorceryAttachments.ENERGY_KEY}: unsaved, so after a death or a relog the key counts as up and nothing
 * waits, until the client says otherwise. {@link FocusCharge} tells it what the client and the game say.
 */
public final class EnergyKey {

    /** What a press came to. */
    public enum Press {
        /** The energy is on: the press waits for a blow or special, or the switch is on now. */
        ON,
        /** This press took the waiting one back, or turned the switch off. */
        TAKEN_BACK
    }

    private boolean held;
    /** A short press waits for a blow or special. */
    private boolean waits;
    private long pressedAt;
    /** Only with the switch: on until the next press. */
    private boolean latched;
    /** What the player's own game was last told about the key ({@link FocusSigns#showsKeyOn}); null for nothing yet. */
    private Boolean told;
    /**
     * The key is down for a press that took the energy back. A tap gives nothing until it comes up; a
     * finger that stays on the key is holding it, and that gives energy again ({@link #TAP_TICKS}).
     */
    private boolean takingBack;
    /** When the key last went down. */
    private long downAt;

    /**
     * Tunes how long a press may last and still be a tap: a third of a second. The press that takes the
     * energy back gives none for this long; whoever keeps the key down after it is holding it.
     */
    static final int TAP_TICKS = 6;

    /**
     * The key went down.
     *
     * @param busy   a blow or special of the player is under way: nothing is taken back then, so whoever has
     *               armed a blow and presses again at the right moment loses nothing
     * @param toggle {@code energyKey.toggle}
     */
    public Press down(long now, int lastsTicks, boolean busy, boolean toggle) {
        boolean waited = isWaiting(now, lastsTicks);
        held = true;
        takingBack = false;
        downAt = now;
        if (toggle) {
            waits = false;
            if (latched && !busy) {
                latched = false;
                return Press.TAKEN_BACK;
            }
            latched = true;
            return Press.ON;
        }
        latched = false;
        if (waited && !busy) {
            waits = false;
            // The finger is still on the key for a few ticks: a blow that lands in them stays plain. If it stays
            // there, he is holding the key, and isOn says so.
            takingBack = true;
            return Press.TAKEN_BACK;
        }
        waits = true;
        pressedAt = now;
        return Press.ON;
    }

    /** The key came up. A press that has not been used goes on waiting until its time is over. */
    public void up() {
        held = false;
        takingBack = false;
    }

    /** Does a blow that lands now, or a special that begins now, get energy? */
    public boolean isOn(long now, int lastsTicks, boolean toggle) {
        if (toggle) {
            return latched;
        }
        return held && (!takingBack || isHoldingAfterTakingBack(now)) || isWaiting(now, lastsTicks);
    }

    /** The press that took the energy back has lasted longer than a tap: it is a hold. Never for a clock that was set back. */
    private boolean isHoldingAfterTakingBack(long now) {
        return now >= downAt && now - downAt >= TAP_TICKS;
    }

    /** Is a press waiting for a blow or special? False once it was used, taken back or has gone out. */
    public boolean isWaiting(long now, int lastsTicks) {
        // "now >= pressedAt" keeps a clock that was set back from holding a press for ever.
        return waits && now >= pressedAt && now - pressedAt < lastsTicks;
    }

    /** A blow or special took energy: the press that waited is used up. A held key, and the switch, stay on. */
    public void used() {
        waits = false;
    }

    public boolean isHeld() {
        return held;
    }

    /**
     * For whoever tells the player's own game whether the key is shown as on ({@link FocusSigns#showsKeyOn}): true when it has
     * not been told this yet. A new object, as after a respawn, has told nothing, so the first answer is always true.
     */
    public boolean tell(boolean on) {
        if (told != null && told == on) {
            return false;
        }
        told = on;
        return true;
    }

    /** His own game was last told that the key is on. */
    public boolean wasToldOn() {
        return told != null && told;
    }

    /** The switch is on. Always false without {@code energyKey.toggle}. */
    public boolean isLatched() {
        return latched;
    }
}
