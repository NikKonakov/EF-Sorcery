package com.sorcery.epicfightsorcery.defense;

/**
 * How long every dash and dodge rests, against the numbers in the settings: so that the author can find the right length while he plays
 * (Dec 26: "take 4 to 5 seconds as the base and play with it from there"). Choosing one, with {@code /sorcery test dodgerest} or in the test menu on
 * F7, writes the setting {@code style.dodgeRestTimes}; nothing else knows of the five.
 * <p>
 * <b>Only until he is sure of his choice.</b> Then the numbers of {@link DefenseNumbers} become what he has chosen, and this class goes,
 * with its command and its buttons.
 */
public enum DodgeRestStretch {
    HALF("half", "Half", 0.5),
    SHORTER("shorter", "Shorter", 0.75),
    USUAL("usual", "Usual", 1.0),
    LONGER("longer", "Longer", 1.5),
    DOUBLE("double", "Double", 2.0);

    private final String word;
    private final String shownName;
    private final double times;

    DodgeRestStretch(String word, String shownName, double times) {
        this.word = word;
        this.shownName = shownName;
        this.times = times;
    }

    /** What is typed after {@code /sorcery test dodgerest}. */
    public String word() {
        return this.word;
    }

    public String shownName() {
        return this.shownName;
    }

    /** What the rest is multiplied with. */
    public double times() {
        return this.times;
    }
}
