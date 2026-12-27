package com.sorcery.epicfightsorcery.client.fx;

/**
 * The Zone on the player's own screen: a wire of lightning along the whole edge that never keeps still, with two bright places that run
 * through it. It is there for as long as the Zone lasts, also when the gauge of Black Flash sleeps after the last one of this Zone and
 * nothing else on the screen would say that he is still in it. In its last seconds it breaks into pieces.
 * <p>
 * It is made to look unlike the gauge ({@link ScreenEdge#bolts}, {@link ScreenEdge#sideBolts}), whose bolts are thick and strike
 * inwards: one pixel of light red in black, and it stays at the frame.
 * <p>
 * Pure numbers but for the painting, so that they can be tested.
 */
final class ZoneWire {

    /** Seconds in which it runs round the screen when the Zone begins. */
    private static final double RUNS_ROUND = 0.35;
    /** With so many seconds left it begins to break; the bolts on his back blink from then on too ({@link ZoneWings}). */
    static final double BREAKS_BELOW = 2.0;
    private static final double BROKEN_FIRST = 0.15;
    private static final double BROKEN_LAST = 0.65;
    /** Pixels of one piece that breaks away. */
    private static final int PIECE = 7;
    /** Pixels between two bends. */
    private static final double BEND = 5.0;
    /** How far in from the edge, in pixels: the middle, the least and the most. */
    private static final double MIDDLE = 3.4;
    static final double LEAST = 1.0;
    static final double MOST = 8.0;
    /** Bends in one wave: a short one that runs one way and a long one that runs the other. */
    private static final double SHORT_WAVE = 4.8;
    private static final double LONG_WAVE = 17.0;
    private static final double JUMPS = 3.4;
    private static final double JUMPS_A_SECOND = 10.0;
    /** Seconds in which a bright place runs once round the screen, and half of its length in pixels. */
    private static final double ONCE_ROUND = 3.2;
    private static final int BRIGHT = 16;
    /** The black edge gives way to the red, and both to the white heart of a bolt of the gauge. */
    private static final int EDGE_COVERS = 250;
    private static final int WIRE_COVERS = 251;

    /** When this Zone was first seen; NaN = he is in none. */
    private double began = Double.NaN;

    void draw(ScreenEdge edge, double secondsLeft, double seconds, boolean calm) {
        if (secondsLeft <= 0.0) {
            began = Double.NaN;
            return;
        }
        if (Double.isNaN(began)) {
            began = seconds;
        }
        int right = edge.columns() - 1;
        int bottom = ScreenEdge.ROWS - 1;
        int round = 2 * (right + bottom);
        int reaches = (int) (round * Math.min(1.0, (seconds - began) / RUNS_ROUND));
        Wire wire = new Wire(round, reaches, secondsLeft, seconds, calm);
        paint(edge, right, bottom, wire, true);
        paint(edge, right, bottom, wire, false);
    }

    /**
     * How it lies in this moment.
     *
     * @param round   pixels once round the screen
     * @param reaches so many of them it has come
     * @param calm    for somebody who has turned lightning flashes off in the game: it only sways, and what has broken away stays away
     */
    record Wire(int round, int reaches, double secondsLeft, double seconds, boolean calm) {

        /** How far in from the edge it is here. The end of the round meets its beginning. */
        double inwards(int along) {
            int bends = Math.max(1, (int) Math.round(round / BEND));
            double place = (double) along / round * bends;
            int bend = (int) place;
            double share = place - bend;
            return Math.clamp(bend(bend % bends, bends) * (1.0 - share) + bend((bend + 1) % bends, bends) * share, LEAST, MOST);
        }

        private double bend(int which, int bends) {
            double turned = 2.0 * Math.PI * which / bends;
            double jump = calm ? 0.0 : (chance(which, (int) (seconds * JUMPS_A_SECOND)) - 0.5) * JUMPS;
            return MIDDLE + 1.9 * Math.sin(turned * Math.round(bends / SHORT_WAVE) - seconds * 9.0) + 1.2 * Math.sin(turned * Math.round(bends / LONG_WAVE) + seconds * 5.0) + jump;
        }

        boolean isThere(int along) {
            if (along >= reaches) {
                return false;
            }
            if (secondsLeft >= BREAKS_BELOW) {
                return true;
            }
            double broken = BROKEN_LAST + (BROKEN_FIRST - BROKEN_LAST) * secondsLeft / BREAKS_BELOW;
            return chance(along / PIECE + 7919, calm ? 0 : (int) (seconds * JUMPS_A_SECOND)) >= broken;
        }

        boolean isBright(int along) {
            double light = seconds / ONCE_ROUND * round;
            double behind = Math.abs(along - light) % (round / 2.0);
            return Math.min(behind, round / 2.0 - behind) < BRIGHT;
        }

        /** Always the same for the same two numbers, 0 to 1. */
        private static double chance(int which, int turn) {
            int mixed = which * 73856093 ^ (turn + 1) * 19349663;
            mixed = (mixed ^ mixed >>> 15) * 0x2C1B3C6D;
            mixed = (mixed ^ mixed >>> 12) * 0x297A2D39;
            return ((mixed ^ mixed >>> 15) & 0xFFFF) / 65536.0;
        }
    }

    private static void paint(ScreenEdge edge, int right, int bottom, Wire wire, boolean black) {
        int beforeX = 0;
        int beforeY = 0;
        boolean goesOn = false;
        for (int step = 0; step <= wire.round(); step++) {
            int along = step % wire.round();
            if (!wire.isThere(along)) {
                goesOn = false;
                continue;
            }
            int inwards = (int) Math.round(wire.inwards(along));
            int x = Math.clamp(along <= right ? along : along <= right + bottom ? right : along <= 2 * right + bottom ? 2 * right + bottom - along : 0, inwards, Math.max(inwards, right - inwards));
            int y = Math.clamp(along <= right ? 0 : along <= right + bottom ? along - right : along <= 2 * right + bottom ? bottom : wire.round() - along, inwards, Math.max(inwards, bottom - inwards));
            int pixels = goesOn ? Math.max(1, Math.max(Math.abs(x - beforeX), Math.abs(y - beforeY))) : 1;
            for (int i = 1; i <= pixels; i++) {
                int a = goesOn ? beforeX + Math.round((float) (x - beforeX) * i / pixels) : x;
                int b = goesOn ? beforeY + Math.round((float) (y - beforeY) * i / pixels) : y;
                if (black) {
                    int color = EffectColors.BLACK_FLASH.at(0);
                    edge.paint(a + 1, b, color, EDGE_COVERS);
                    edge.paint(a - 1, b, color, EDGE_COVERS);
                    edge.paint(a, b + 1, color, EDGE_COVERS);
                    edge.paint(a, b - 1, color, EDGE_COVERS);
                } else {
                    edge.paint(a, b, EffectColors.BLACK_FLASH.at(wire.isBright(along) ? 4 : 3), WIRE_COVERS);
                }
            }
            beforeX = x;
            beforeY = y;
            goesOn = true;
        }
    }
}
