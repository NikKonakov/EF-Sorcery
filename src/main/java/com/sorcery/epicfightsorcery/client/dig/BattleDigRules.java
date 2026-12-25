package com.sorcery.epicfightsorcery.client.dig;

/**
 * When a click in battle mode digs instead of hitting, in plain Java with no game classes, so a
 * unit test proves it. {@link BattleDig} asks the game and passes the answers in.
 */
public final class BattleDigRules {
    private BattleDigRules() {}

    /**
     * Tunes how long after the last action a click still belongs to the combo, in ticks (20 a
     * second). 16 is Epic Fight's own number: it starts the combo anew after a longer break
     * ({@code ComboAttacks.updateContainer}). It counts on the server and from the moment the next
     * hit is allowed; this counts from the end of the clip, so it is a little longer, never shorter.
     */
    static final int COMBO_TICKS = 16;

    /** Whether the next click can still be the next hit of a combo. */
    public static boolean comboCanGoOn(int ticksSinceLastAction) {
        return ticksSinceLastAction <= COMBO_TICKS;
    }

    /**
     * Whether the left mouse button digs right now, although Epic Fight chose a hit.
     * <p>
     * The rule is the one of the plain game: the crosshair is on a block, so the block is meant.
     * With the crosshair on a mob or on nothing there is no block, and the click stays a hit.
     * Two situations belong to the fight and stay Epic Fight's:
     * <ul>
     *   <li><b>Locked on.</b> The player chose a target and the camera follows it, so a block
     *       under the crosshair is only in the way of it.</li>
     *   <li><b>Busy.</b> A punch, a dodge or a stagger is playing or ended a moment ago
     *       ({@link #comboCanGoOn}), or a guard or another held skill is up. During a combo the
     *       crosshair often slides off the mob onto the ground; with a weapon the next click must
     *       be the next hit, not a dig.</li>
     * </ul>
     * "No" means "leave it to Epic Fight", which by itself digs with bare hands and tools
     * ({@link #fistsStrike} is the exception).
     *
     * @param battleMode            the player is in Epic Fight's battle mode
     * @param lockedOn              the camera is locked on a target
     * @param busy                  an action clip plays or just ended, or a skill is held
     * @param blockUnderTheCrosshair the crosshair is on a block this player can reach and break
     */
    public static boolean digs(boolean battleMode, boolean lockedOn, boolean busy, boolean blockUnderTheCrosshair) {
        return battleMode && blockUnderTheCrosshair && !lockedOn && !busy;
    }

    /**
     * Whether the left mouse button strikes, although Epic Fight chose to dig: in a fight a special
     * matters more to a Sorcerer than the block behind the enemy (the author, Dec 25, 2026).
     * <p>
     * Epic Fight digs with every empty hand whose crosshair is on a block. A held button then never
     * became a special: not in a run at an enemy with ground behind him, not in the air while looking
     * down. Everybody else digs as before: a Human, a tool or a weapon in the hand, and everybody
     * outside battle mode. The test switch is there to dig, so it wins.
     *
     * @param sorcererFists         the empty hands belong to one of the mod's fighting styles
     * @param blockUnderTheCrosshair the crosshair is on a block; on an item frame Epic Fight's "no hit" stands
     */
    public static boolean fistsStrike(boolean battleMode, boolean sorcererFists, boolean blockUnderTheCrosshair, boolean testSwitch) {
        return battleMode && sorcererFists && blockUnderTheCrosshair && !testSwitch;
    }
}
