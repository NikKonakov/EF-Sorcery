package com.sorcery.epicfightsorcery.dummy;

import java.util.OptionalInt;

/**
 * Measures how long a training dummy's stun lasted, in game ticks (1/20 of a second), so the
 * fight log can say it when the stun ends. {@link TrainingDummy} keeps one per dummy.
 * <p>
 * Until 2026-12-22 this class also wrote the dummy's chat lines about every hit. Those are
 * lines of the fight log now ({@code fightlog/FightLog}), written where the hit is handled, for
 * a dummy like for any other target.
 * <p>
 * Plain Java with no Minecraft import, so {@code StunTimerTest} can prove the counting without
 * a game.
 */
public final class StunTimer {

    /** How many ticks in a row the dummy has been stunned. */
    private int stunnedTicks;

    /**
     * Call once every game tick.
     * <p>
     * Stuns that follow each other without a gap are counted as one: the flinch of a combo
     * punch and the stun of a second impact that lands during it come out as one number. To
     * measure one stun alone, punch once and wait.
     *
     * @param stunned true while Epic Fight holds the dummy in a hit animation
     * @return the length of a stun that has just ended, in ticks; empty at every other tick
     */
    public OptionalInt tick(boolean stunned) {
        if (stunned) {
            stunnedTicks++;
            return OptionalInt.empty();
        }
        if (stunnedTicks == 0) {
            return OptionalInt.empty();
        }
        int lasted = stunnedTicks;
        stunnedTicks = 0;
        return OptionalInt.of(lasted);
    }
}
