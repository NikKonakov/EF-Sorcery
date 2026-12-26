package com.sorcery.epicfightsorcery.client.book;

/**
 * Shares out the height of a list of moves that stands in parts with titles. A style with few moves gets air between them, one
 * with many moves stands close together. No Minecraft classes.
 *
 * @param row  pixels from one move to the next
 * @param head from the title of a part to its first move
 */
record MovesRoom(int row, int head) {

    private static final int HEAD = 13;
    private static final int CLOSEST_HEAD = 12;
    /** What the last move of a part has below it, more than any other. */
    static final int PART_GAP = 2;
    /** A line of text. */
    private static final int LINE = 9;

    private static final int WIDEST = 14;
    static final int CLOSEST = LINE + 1;

    /**
     * @param parts how many titles the list has
     * @param moves how many moves stand under them
     * @param room  the height for all of it
     */
    static MovesRoom share(int parts, int moves, int room) {
        int row = rowWith(HEAD, parts, moves, room);
        return row >= CLOSEST ? new MovesRoom(Math.min(WIDEST, row), HEAD)
                : new MovesRoom(Math.max(CLOSEST, rowWith(CLOSEST_HEAD, parts, moves, room)), CLOSEST_HEAD);
    }

    private static int rowWith(int head, int parts, int moves, int room) {
        int left = room - parts * head - Math.max(0, parts - 1) * PART_GAP - LINE;
        return Math.floorDiv(left, Math.max(1, moves - 1));
    }

    /** From the first title to the lower edge of the last move. */
    int height(int parts, int moves) {
        return parts * this.head + (parts - 1) * PART_GAP + (moves - 1) * this.row + LINE;
    }
}
