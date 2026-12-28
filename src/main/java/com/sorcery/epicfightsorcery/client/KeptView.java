package com.sorcery.epicfightsorcery.client;

import javax.annotation.Nullable;

/**
 * The view a player looked through last, as it is kept between sessions: the game itself starts every session in the first
 * person, so whoever plays in the third person would have to press for it again each time (the author: "when I leave the world
 * the settings are not kept, I look in the first person").
 * <p>
 * The names are those of the game's own {@code CameraType}, so one is found by the name of the other. This class knows only the
 * words of the file and the rule; {@link ShoulderCamera} reads the game's view and sets it.
 */
public enum KeptView {
    FIRST_PERSON("first"),
    THIRD_PERSON_BACK("back"),
    THIRD_PERSON_FRONT("front");

    /** What the view is kept under in the file of the screen's places, as the look of a part that is never drawn. */
    public static final String VIEW_ID = "camera_view";
    /** What "Body turns" is kept under in the same file. There is a line only while it is off. */
    public static final String BODY_ID = "camera_body";
    /** The word of {@link #BODY_ID} while the body does not turn with the crosshair. */
    public static final String BODY_FREE = "free";

    private final String word;

    KeptView(String word) {
        this.word = word;
    }

    /** The word in the file. */
    public String word() {
        return this.word;
    }

    /** The view a word of the file stands for; null for no word and for one this version does not know, and then nothing is given back. */
    @Nullable
    public static KeptView ofWord(@Nullable String word) {
        for (KeptView view : values()) {
            if (view.word.equals(word)) {
                return view;
            }
        }
        return null;
    }

    /** The view with the name of one of the game's; null for a view a later version of the game may add. */
    @Nullable
    public static KeptView ofName(String name) {
        for (KeptView view : values()) {
            if (view.name().equals(name)) {
                return view;
            }
        }
        return null;
    }

    /**
     * The view to set as he comes into a world, or null to leave the game's.
     *
     * @param kept          what the file holds, or null
     * @param now           the view the game has
     * @param switchesAlone Epic Fight's own option "camera auto switch": then Epic Fight sets the view with battle mode, and a
     *                      view given back here would be taken away at the next switch
     */
    @Nullable
    public static KeptView toGiveBack(@Nullable KeptView kept, @Nullable KeptView now, boolean switchesAlone) {
        return switchesAlone || kept == null || kept == now ? null : kept;
    }

    /** What the line of "Body turns" says: he follows the crosshair unless the file says he does not. */
    public static boolean bodyFollows(@Nullable String word) {
        return !BODY_FREE.equals(word);
    }

    /** The word to keep for "Body turns"; null takes the line out of the file. */
    @Nullable
    public static String bodyWord(boolean follows) {
        return follows ? null : BODY_FREE;
    }
}
