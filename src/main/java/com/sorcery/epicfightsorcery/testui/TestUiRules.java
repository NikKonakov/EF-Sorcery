package com.sorcery.epicfightsorcery.testui;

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
     * Whether a player gets the panel: debug mode is on for them and, in a built jar, they may
     * use the debug commands.
     * <p>
     * The second half matters on a server with other people: the panel shows hidden meters,
     * which an ordinary player must not be able to read. The development run does not ask for
     * it: the author must see the panel there in any world, also one made with cheats off,
     * where no command could switch it on.
     *
     * @param debugModeOn         the player's debug switch
     * @param mayUseDebugCommands the player has the permission level of {@code /sorcery}
     * @param builtJar            true when the game runs from a built jar, false in the development run
     */
    public static boolean shows(boolean debugModeOn, boolean mayUseDebugCommands, boolean builtJar) {
        return debugModeOn && (mayUseDebugCommands || !builtJar);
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
