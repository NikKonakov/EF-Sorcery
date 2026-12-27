package com.sorcery.epicfightsorcery.client.fx;

import java.util.List;
import java.util.stream.IntStream;

/**
 * One of the sparks that strike over the player's whole picture before a Black Flash: lightning in all directions from a place on the
 * screen. The last one is the largest and above the middle, those before it are smaller and lie in turn to the right and to the left.
 *
 * @param before     seconds before the blow in which it begins
 * @param fromTheEnd 0 for the last one
 */
record ScreenSpark(double before, int fromTheEnd) {

    /** Seconds that one stands: three pictures at sixty in a second. */
    static final double STANDS = 0.05;
    static final int MOST = 5;
    /** The last one begins so many seconds before the blow and gives way to it. */
    private static final double LAST = STANDS;
    /** Between the last two there are never fewer seconds than this: the dark between them is what makes them strike. */
    private static final double APART = 0.08;
    /** Above 1 they come faster and faster. */
    private static final double HURRIES = 1.32;
    /** Each one is heard so many times higher than the one before: about a semitone. */
    private static final double RISES = 1.06;

    /** Where each of them strikes, as shares of the picture from its left and its upper edge; how many bolts; how far, in heights of the picture. The last one first. */
    private static final double[][] LOOKS = {{0.46, 0.27, 6, 1.25}, {0.76, 0.56, 5, 0.75}, {0.24, 0.36, 4, 0.42}, {0.79, 0.24, 4, 0.36}, {0.20, 0.68, 3, 0.32}};

    /**
     * @param count how many, 1 to {@link #MOST}
     * @param lead  how many seconds before the blow the first one strikes; when so many do not fit into that time, it strikes earlier, and one alone always strikes right before the blow
     */
    static List<ScreenSpark> plan(int count, double lead) {
        if (count == 1) {
            return List.of(new ScreenSpark(LAST, 0));
        }
        double shortest = Math.pow(1.0 / (count - 1), HURRIES);
        double first = Math.max(lead, LAST + APART / shortest);
        return IntStream.range(0, count).map(i -> count - 1 - i)
            .mapToObj(fromTheEnd -> new ScreenSpark(LAST + (first - LAST) * Math.pow((double) fromTheEnd / (count - 1), HURRIES), fromTheEnd)).toList();
    }

    /** @param left seconds until the blow */
    boolean standsAt(double left) {
        return left <= before && left > before - STANDS;
    }

    /**
     * How high its tick is played, as the game counts pitch: 1 is the file as it is. They rise towards the blow, and the last one is always
     * the same, so that one spark alone sounds like the last of five.
     */
    float pitch() {
        return (float) Math.pow(RISES, MOST - 1 - fromTheEnd);
    }

    /** The last two stand in a hard picture of outlines: the last on black, the one before it on paper. */
    boolean isHard() {
        return fromTheEnd < 2;
    }

    /** One bright picture and no more, however many sparks there are, and none for one alone: several within a second are hard on the eyes. */
    boolean isOnPaper() {
        return fromTheEnd == 1;
    }

    double x() {
        return LOOKS[fromTheEnd][0];
    }

    double y() {
        return LOOKS[fromTheEnd][1];
    }

    int bolts() {
        return (int) LOOKS[fromTheEnd][2];
    }

    double reach() {
        return LOOKS[fromTheEnd][3];
    }
}
