package com.sorcery.epicfightsorcery.dev.testui;

import java.util.Collection;
import java.util.List;

/**
 * The few yes-or-no rules of the test UI, as plain Java, so a unit test proves them without a
 * running game.
 */
public final class TestUiRules {
    private TestUiRules() {}

    /** Tunes how often the panel's values are sent to a player with debug mode on: every this many ticks, 20 ticks a second. */
    public static final int SEND_EVERY_TICKS = 4;

    /**
     * Whether debug mode starts switched on for a player who never switched it.
     * <p>
     * In the development run (the game started from the project with {@code runClient}) it is
     * on, so the author sees the panel without typing anything. In a built jar, the one players
     * get, it is off.
     *
     * @param builtJar true when the game runs from a built jar, false in the development run
     */
    public static boolean startsOn(boolean builtJar) {
        return !builtJar;
    }

    /**
     * Whether a player gets the panel and the fight log: debug mode is on for them, and the
     * game is not a built jar.
     * <p>
     * The debug word is registered only in the
     * development run. A built jar has no command that switches debug mode, so a switch that
     * was saved "on" in a world from the development run must not count there: nobody could
     * switch it off again, and the panel shows hidden meters an ordinary player must not read.
     * In the development run no permission is asked: the author must see the panel in any
     * world, also one made with cheats off.
     *
     * @param debugModeOn the player's debug switch
     * @param builtJar    true when the game runs from a built jar, false in the development run
     */
    public static boolean shows(boolean debugModeOn, boolean builtJar) {
        return debugModeOn && !builtJar;
    }

    /**
     * Which switches to press again for a player who is back in the world: the ones written down as not usual that are
     * usual now, each once and in the order they were written. One that is still as he left it is not touched, or it would
     * go back.
     *
     * @param kept       the words written down with the player
     * @param changedNow the words of the switches that are not as usual right now
     */
    public static List<String> toSwitchAgain(List<String> kept, Collection<String> changedNow) {
        return kept.stream().distinct().filter(word -> !changedNow.contains(word)).toList();
    }

    /**
     * Whether the panel's values go out this tick. They always go out when the client has none
     * yet; after that every {@link #SEND_EVERY_TICKS} ticks.
     *
     * @param tick        the player's tick count
     * @param clientHasIt the panel was sent to this player entity's client before
     */
    public static boolean sendsNow(long tick, boolean clientHasIt) {
        return !clientHasIt || tick % SEND_EVERY_TICKS == 0;
    }
}
