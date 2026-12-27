package com.sorcery.epicfightsorcery.client.ui;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleFunction;

/**
 * A number of something the player's own game draws, which a tester plays with until it looks right: {@link ClientSwitch} with a bar in
 * place of a button. The feature declares {@code ClientNumber.of(...)}, asks {@link #value()} where it draws, and puts {@link #dial()}
 * into a row of its tab ({@code client/testui/TestTools}). It is typed as {@code /sorcery test show <word> <number>}.
 * <p>
 * Everything the switches promise holds for it too: it is saved, it counts only while test mode is on, and without test mode and in a
 * built jar it is the usual one.
 */
public final class ClientNumber {

    private static final Map<String, ClientNumber> BY_WORD = new LinkedHashMap<>();
    /** Before the word, where {@link HudPositions} keeps the number, as so many whole steps. */
    private static final String KEPT = "number_";

    private final String word;
    private final String shownName;
    private final String effect;
    private final UiDial.Range range;
    private final DoubleFunction<String> words;

    private ClientNumber(String word, String shownName, String effect, UiDial.Range range, DoubleFunction<String> words) {
        this.word = word;
        this.shownName = shownName;
        this.effect = effect;
        this.range = range;
        this.words = words;
    }

    /**
     * @param word   what is typed after {@code /sorcery test show}; no switch has the same
     * @param effect what the number means, in one sentence without a full stop
     * @param range  what it can be, from 0 up
     * @param words  the number as a tester reads it, with its unit
     */
    public static ClientNumber of(String word, String shownName, String effect, UiDial.Range range, DoubleFunction<String> words) {
        ClientNumber number = new ClientNumber(word, shownName, effect, range, words);
        if (ClientSwitch.named(word) != null || BY_WORD.putIfAbsent(word, number) != null) {
            throw new IllegalArgumentException("Two things the client draws have the word " + word);
        }
        return number;
    }

    /** The words of all numbers declared so far. */
    public static Set<String> words() {
        return BY_WORD.keySet();
    }

    /** The number of this word, or null. */
    public static ClientNumber named(String word) {
        return BY_WORD.get(word);
    }

    /** The number that counts now. */
    public double value() {
        String steps = ClientSwitch.testModeCounts() ? HudPositions.look(KEPT + this.word) : null;
        if (steps == null) {
            return this.range.usual();
        }
        try {
            return this.range.nearest(Integer.parseInt(steps) * this.range.step());
        } catch (NumberFormatException e) {
            return this.range.usual(); // Somebody has written into the file by hand.
        }
    }

    /** Asks for another number; one that is not possible becomes the nearest that is. */
    public void set(double wanted) {
        double number = this.range.nearest(wanted);
        HudPositions.setLook(KEPT + this.word, number == this.range.usual() ? null : Long.toString(Math.round(number / this.range.step())));
        HudPositions.save();
        ClientSwitch.startTestMode();
    }

    /** What it is and the number, for the answer to a command. */
    public String told(double number) {
        return this.shownName + ": " + this.words.apply(this.range.nearest(number));
    }

    /** Its row in the test menu. */
    public UiDial dial() {
        return new UiDial(this.shownName, this.effect + ".\n/sorcery test show " + this.word + " <number>", ClientSwitch::testModeProblem, this.range,
            this::value, () -> value() == this.range.usual(), this.words, this::set, () -> set(this.range.usual()));
    }
}
