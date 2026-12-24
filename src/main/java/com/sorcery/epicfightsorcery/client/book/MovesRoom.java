package com.sorcery.epicfightsorcery.client.book;

/**
 * Shares out the height of the list of specials. A style with few moves gets air between them, one
 * with many moves stands close together, and when even that is not enough the descriptions leave the
 * page and show only on the cursor. No Minecraft classes.
 *
 * @param descriptions true when the descriptions stand on the page
 * @param gap          empty pixels under each move
 */
record MovesRoom(boolean descriptions, int gap) {

    /** Pixels from one line of text to the next, and from a move's name to its description. */
    static final int LINE = 9;
    static final int NAME = 10;
    /** The thin line above the note and the space around it. */
    static final int NOTE_RULE = 4;

    private static final int WIDEST_GAP = 8;
    private static final int CLOSEST_GAP = 2;

    /**
     * @param lines     for each move the lines of its description
     * @param noteLines the lines of the note under the list
     * @param room      the height for all of it
     */
    static MovesRoom share(int[] lines, int noteLines, int room) {
        int names = lines.length * NAME;
        int texts = 0;
        for (int count : lines) {
            texts += count * LINE;
        }
        int note = NOTE_RULE + noteLines * LINE;
        int left = room - names - texts - note;
        boolean fits = left >= lines.length * CLOSEST_GAP;
        if (!fits) {
            left += texts;
        }
        int each = lines.length == 0 ? 0 : Math.floorDiv(left, lines.length);
        return new MovesRoom(fits, Math.max(0, Math.min(WIDEST_GAP, each)));
    }
}
