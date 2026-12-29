package com.sorcery.epicfightsorcery.client.fx;

import java.util.List;
import java.util.stream.IntStream;

/**
 * One of the sparks that strike over the player's whole picture before a Black Flash: lightning in all directions from a place on the
 * screen. The last one is the largest and above the middle, those before it are smaller and lie in turn to the right and to the left.
 *
 * @param before     seconds before the blow in which it begins
 * @param stands     seconds that it stands: real time, so it is as long on a fast screen as on a slow one
 * @param fromTheEnd 0 for the last one
 */
record ScreenSpark(double before, double stands, int fromTheEnd) {

    static final int MOST = 5;
    /** Earlier than so many seconds before the blow the server has seen nobody in its reach ({@code combat/flash/FlashForesight}). */
    static final double EARLIEST = 0.40;
    /** Above 1 they come faster and faster. */
    private static final double HURRIES = 1.32;
    /** Each one is heard so many times higher than the one before: about a semitone. */
    private static final double RISES = 1.06;

    /** Where each of them strikes, as shares of the picture from its left and its upper edge; how many bolts; how far, in heights of the picture. The last one first. */
    private static final double[][] LOOKS = {{0.46, 0.27, 6, 1.25}, {0.76, 0.56, 5, 0.75}, {0.24, 0.36, 4, 0.42}, {0.79, 0.24, 4, 0.36}, {0.20, 0.68, 3, 0.32}};

    /**
     * The last one always strikes right before the blow and gives way to it. The longer each stands, the fewer fit before it: those that do not are
     * left out, the smallest first.
     *
     * @param wanted how many, 1 to {@link #MOST}
     * @param lead   how many seconds before the blow the first one strikes; when they do not fit into that time, it strikes earlier, up to {@link #EARLIEST}
     * @param stands seconds that each stands
     */
    static List<ScreenSpark> plan(int wanted, double lead, double stands) {
        double apart = apart(stands);
        double earliest = Math.max(lead, EARLIEST);
        int count = Math.min(wanted, 1 + (int) ((earliest - stands) / apart + 1.0E-6));
        if (count <= 1) {
            return List.of(new ScreenSpark(stands, stands, 0));
        }
        double shortest = 1.0 / (count - 1);
        double first = Math.min(earliest, Math.max(lead, stands + apart / Math.pow(shortest, HURRIES)));
        // With little room they come evenly, or no dark would be left between the last two.
        double hurries = count == 2 ? 1.0 : Math.min(HURRIES, Math.log(apart / (first - stands)) / Math.log(shortest));
        return IntStream.range(0, count).map(i -> count - 1 - i)
            .mapToObj(fromTheEnd -> new ScreenSpark(stands + (first - stands) * Math.pow(fromTheEnd * shortest, hurries), stands, fromTheEnd)).toList();
    }

    /** Seconds from one to the next, at the least. The dark between them is what makes them strike, and after a longer one it has to be longer too. */
    private static double apart(double stands) {
        return stands + 0.02 + 0.2 * stands;
    }

    /** @param left seconds until the blow */
    boolean standsAt(double left) {
        return left <= before && left > before - stands;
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
