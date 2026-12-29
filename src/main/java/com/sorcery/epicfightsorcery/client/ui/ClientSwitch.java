package com.sorcery.epicfightsorcery.client.ui;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

/**
 * A switch for something the player's own game draws, an effect or a sign, that a tester takes away and brings back (the author:
 * "in the test UI all of this has to be possible to switch on and off"). The switches the server keeps are
 * {@code dev/testui/TestSwitch}.
 * <p>
 * <b>A new one is one value and one button.</b> The feature declares {@code ClientSwitch.of("word", "Name", "what is seen")},
 * asks {@link #isOn()} where it draws, and puts {@link #button()} into a row of its tab ({@code client/testui/TestTools}). The
 * word after {@code /sorcery test show}, the hint and the saved state come from the value. A press of the button writes nothing
 * into the chat. Something that is drawn only when a tester asks for it is {@link #offUntilAsked}. A number to play with, and not only on or off, is a {@link ClientNumber}.
 * <p>
 * What a tester switched is saved with the places of the interface ({@link HudPositions}) and is still so after a restart. It
 * <b>counts only while test mode is on</b>: with test mode off, and in a built jar, everything is as a player has it, so a
 * forgotten switch hides nothing from a normal game. This class knows nothing of the test UI: {@code client/testui/ShownSwitches}
 * tells it when test mode is on, and without that every switch is as usual.
 * <p>
 * The buttons of the test menu are made while the mod is constructed, and the value with them. So declare it in a class that can
 * be loaded that early, one without statics of the renderer, or in a small class of its own beside the feature.
 * <p>
 * <b>It hides only what this mod's client code draws.</b> A particle the server sends with {@code sendParticles} arrives as the
 * plain game's packet and asks nobody: to switch it, it has to go through a packet of the mod first, or be a {@code TestSwitch}.
 */
public final class ClientSwitch {

    /** What test mode is to a switch. */
    public interface TestMode {

        /** Whether what a tester switched counts now. */
        boolean counts();

        /** Why the buttons do nothing in this world, or null when they work. */
        String problem();

        /** Asked when a switch is pressed: no switch works without test mode, so a press starts it. */
        void start();
    }

    private static final Map<String, ClientSwitch> BY_WORD = new LinkedHashMap<>();
    /** A word is typed after a command and is part of a line of the saved file. */
    private static final Pattern WORD = Pattern.compile("[a-z0-9_]+");
    /** Before the word, where {@link HudPositions} keeps that a switch is not as usual. */
    private static final String KEPT = "switch_";
    /** None in a built jar, and none before the test UI is set up. */
    private static TestMode testMode;

    private final String word;
    private final String shownName;
    private final String effect;
    private final BooleanSupplier state;
    private final Runnable toggle;

    private ClientSwitch(String word, String shownName, String effect, BooleanSupplier state, Runnable toggle) {
        if (!WORD.matcher(word).matches()) {
            throw new IllegalArgumentException("The word of a switch has small letters, digits and _ only: " + word);
        }
        if (BY_WORD.putIfAbsent(word, this) != null) {
            throw new IllegalArgumentException("Two switches of the client have the word " + word);
        }
        this.word = word;
        this.shownName = shownName;
        this.effect = effect;
        this.state = state;
        this.toggle = toggle;
    }

    /**
     * A switch for something a player always sees: on unless a tester takes it off.
     *
     * @param word      what is typed after {@code /sorcery test show}
     * @param shownName what it is, in the words of its button
     * @param effect    what is seen while it is on, in one sentence without a full stop
     */
    public static ClientSwitch of(String word, String shownName, String effect) {
        return kept(word, shownName, effect, true);
    }

    /** A switch for something only a tester wants to see, such as a drawn reach: off unless he asks for it, and off for every player. */
    public static ClientSwitch offUntilAsked(String word, String shownName, String effect) {
        return kept(word, shownName, effect, false);
    }

    /** A switch for something the game itself keeps, such as the boxes of F3 + B: it is asked and switched there, not saved here, and does not wait for test mode. */
    public static ClientSwitch ofTheGame(String word, String shownName, String effect, BooleanSupplier state, Runnable toggle) {
        return new ClientSwitch(word, shownName, effect, state, toggle);
    }

    private static ClientSwitch kept(String word, String shownName, String effect, boolean usual) {
        String kept = KEPT + word;
        BooleanSupplier state = () -> (testModeCounts() && HudPositions.isHidden(kept)) != usual;
        return new ClientSwitch(word, shownName, effect, state, () -> {
            // The other way from what is seen now, not from what is saved: with test mode off it is as usual, whatever is saved.
            HudPositions.setHidden(kept, state.getAsBoolean() == usual);
            HudPositions.save();
            startTestMode();
        });
    }

    /** Called once by the test UI, in the development run. */
    public static void testModeIs(TestMode mode) {
        testMode = mode;
    }

    /** For {@link ClientNumber}, which counts and is pressed under the same rules. */
    static boolean testModeCounts() {
        return testMode != null && testMode.counts();
    }

    static String testModeProblem() {
        return testMode == null ? null : testMode.problem();
    }

    static void startTestMode() {
        if (testMode != null) {
            testMode.start();
        }
    }

    /** The words of all switches declared so far, in the order they were declared. */
    public static Set<String> words() {
        return BY_WORD.keySet();
    }

    /** The switch of this word, or null. */
    public static ClientSwitch named(String word) {
        return BY_WORD.get(word);
    }

    /** Whether the feature draws it now. */
    public boolean isOn() {
        return this.state.getAsBoolean();
    }

    public void flip() {
        this.toggle.run();
    }

    public String shownName() {
        return this.shownName;
    }

    /** Its button for a row of the test menu: lit while it is on, what it shows and its command in the hint. */
    public ButtonGrid.Button button() {
        return new ButtonGrid.Button(this.shownName, this.effect + ".\n/sorcery test show " + this.word,
            ClientSwitch::testModeProblem, this::isOn, this::flip);
    }
}
