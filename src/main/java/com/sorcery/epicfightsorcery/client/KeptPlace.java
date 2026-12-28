package com.sorcery.epicfightsorcery.client;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

/**
 * The place of the camera over the shoulder, as the mod keeps it between sessions beside the view ({@link KeptView}): steps
 * beside the head, above the eyes and behind the head, in Epic Fight's own steps.
 * <p>
 * Epic Fight's file keeps the place too, but its line for the distance takes no fewer steps than its nearest, so a camera a
 * player set nearer on the screen stands at that nearest step after a restart. Only this gap is filled here: Epic Fight's file
 * stays the one that counts for everything it can hold. {@link ShoulderCamera} reads Epic Fight's numbers and sets them.
 * <p>
 * No Minecraft classes.
 */
public record KeptPlace(int beside, int above, int behind) {

    /** What the place is kept under in the file of the screen's places, as the look of a part that is never drawn. */
    public static final String ID = "camera_place";

    /** A look's word may hold small letters, digits and "_", so a minus is written "m": "bm3_a1_z4". */
    private static final Pattern WORD = Pattern.compile("b(m?)(\\d{1,3})_a(m?)(\\d{1,3})_z(m?)(\\d{1,3})");

    /** The word in the file. */
    public String word() {
        return "b" + number(this.beside) + "_a" + number(this.above) + "_z" + number(this.behind);
    }

    private static String number(int steps) {
        return (steps < 0 ? "m" : "") + Math.abs(steps);
    }

    /** The place a word of the file stands for; null for no word and for one that cannot be read, and then nothing is given back. */
    @Nullable
    public static KeptPlace ofWord(@Nullable String word) {
        Matcher parts = word == null ? null : WORD.matcher(word);
        if (parts == null || !parts.matches()) {
            return null;
        }
        return new KeptPlace(steps(parts, 1), steps(parts, 3), steps(parts, 5));
    }

    private static int steps(Matcher parts, int group) {
        int steps = Integer.parseInt(parts.group(group + 1));
        return parts.group(group).isEmpty() ? steps : -steps;
    }

    /**
     * The place to set as he comes into a world, or null to leave Epic Fight's.
     * <p>
     * It is given back only where Epic Fight's file could not hold it: the kept camera stood nearer than the file takes, and the
     * camera now stands at exactly the file's nearest step with the same steps beside and above, which is what a restart leaves.
     * Any other difference is a change the player made on Epic Fight's own screen while no world was open, and it stays.
     *
     * @param kept        what the mod's file holds, or null
     * @param now         what Epic Fight has
     * @param fileNearest the fewest steps behind that Epic Fight's file takes
     */
    @Nullable
    public static KeptPlace toGiveBack(@Nullable KeptPlace kept, KeptPlace now, int fileNearest) {
        boolean cutByTheFile = kept != null && kept.behind < fileNearest && now.behind == fileNearest
            && kept.beside == now.beside && kept.above == now.above;
        return cutByTheFile ? kept : null;
    }
}
