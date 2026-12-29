package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.flash.FlashModel;

/**
 * One black lightning at the edge of the player's own picture that says two things. In the Zone it runs round the whole screen, and breaks into
 * pieces before the end. Its thickness in the corners is the gauge of Black Flash: the thicker, the fuller, and a white vein in the black says
 * that the next blow may be one. Outside the Zone only the corners are there, so that a closed frame always means the Zone.
 * <p>
 * It takes the place of three signs that lay over each other: {@link ZoneWire}, {@link ScreenEdge#bolts} and the bits round the slot
 * ({@code client/SlotLightning} draws the same lightning there). By night its black is not seen, so a red line on the side of the
 * picture and a darker one on the other tell how thick it is.
 * <p>
 * Its shape is plain numbers ({@link Course}), so that it can be tested.
 */
final class EdgeLightning {

    /** Seconds in which it runs round the screen when the Zone begins. */
    private static final double RUNS_ROUND = 0.35;
    /** It is drawn anew so many times a second, and does not glide between. */
    static final double PICTURES_A_SECOND = 9.0;
    /** For so many pictures its course stays and only trembles: a new course each time would be noise and no lightning. */
    private static final int COURSE_STAYS = 5;
    /** Pixels between two bends. */
    private static final double BEND = 8.0;
    /** Half of its width in pixels, of the 135 from the top of the screen to its bottom: away from the corners, and in them at an empty and a full gauge. */
    static final double THIN = 1.6;
    private static final double CORNER_LEAST = 2.1;
    static final double CORNER_MOST = 5.6;
    /** How far from a corner it is thicker, in shares of the height: at an empty and a full gauge. */
    private static final double REACH_LEAST = 0.20;
    private static final double REACH_MOST = 0.46;
    /** The share of its pieces that have a white line within the red one. */
    private static final double WHITE_IN_THE_CORNERS = 0.35;
    private static final double WHITE_ALONG_THE_EDGE = 0.14;
    /** The black lets a little of the world through; each layer covers a little more than the one outside of it, so that where two pieces meet the inner stays. */
    private static final int GLOW_COVERS = 236;
    private static final int RED_COVERS = 237;
    private static final int WHITE_COVERS = 238;
    private static final int BLACK_COVERS = 239;
    private static final int VEIN_COVERS = 240;

    /** When this Zone was first seen; NaN = he is in none. */
    private double began = Double.NaN;
    /** The picture of now. It is worked out as often as it changes and not in every frame: that would cost a millisecond each time. */
    private Sheet sheet = new Sheet(0);
    private Shown shown;

    /** What makes another picture necessary before the next one is due. */
    private record Shown(int picture, int columns, boolean isZone, boolean hasGauge, boolean isReady, boolean calm) {}

    /**
     * What the corners show.
     *
     * @param full  0 to 1, how full the gauge is from the third on at which it begins to show; below 0 = nothing
     * @param ready how much of the time is left in which the next blow may be a Black Flash, 0 to 1
     */
    record Gauge(double full, double ready) {

        static final Gauge NONE = new Gauge(-1.0, 0.0);

        /** @param within how far the gauge is through its stage, 0 to 1 */
        static Gauge of(FlashModel.Stage stage, double within, double lockLeft) {
            return switch (stage) {
                case NOTHING, ASLEEP -> NONE;
                case LOWER_CORNERS -> new Gauge(0.5 * within, 0.0);
                case ALL_CORNERS -> new Gauge(0.5 + 0.5 * within, 0.0);
                case LOCKED -> new Gauge(1.0, lockLeft);
            };
        }
    }

    /**
     * @param secondsLeft of the Zone; 0 = he is in none
     * @param calm        for somebody who has turned lightning flashes off in the game: its course stands still
     */
    void draw(ScreenEdge edge, double secondsLeft, Gauge gauge, double seconds, boolean calm) {
        if (secondsLeft <= 0.0) {
            began = Double.NaN;
        } else if (Double.isNaN(began)) {
            began = seconds;
        }
        if (secondsLeft <= 0.0 && gauge.full() < 0.0) {
            return;
        }
        double comes = secondsLeft <= 0.0 ? 0.0 : Math.min(1.0, (seconds - began) / RUNS_ROUND);
        Shown now = new Shown((int) (seconds * PICTURES_A_SECOND), edge.columns(), secondsLeft > 0.0, gauge.full() >= 0.0, gauge.ready() > 0.0, calm);
        boolean runs = comes > 0.0 && seconds - began < RUNS_ROUND + 0.1;
        if (runs || !now.equals(shown)) {
            shown = now;
            sheet = new Sheet(edge.columns());
            new Course(edge.columns() - 1, ScreenEdge.ROWS - 1, comes, secondsLeft, gauge.full(), gauge.ready(), seconds, calm).paint(sheet);
        }
        sheet.onto(edge);
    }

    /** The pixels of one picture: the colour and how much it covers. The one that covers more stays, as on the edge itself. */
    private static final class Sheet {

        private final int columns;
        private final int[] colours;
        private final int[] covers;

        private Sheet(int columns) {
            this.columns = columns;
            colours = new int[columns * ScreenEdge.ROWS];
            covers = new int[columns * ScreenEdge.ROWS];
        }

        private void paint(int x, int y, int colour, int cover) {
            if (x >= 0 && y >= 0 && x < columns && y < ScreenEdge.ROWS && cover > covers[y * columns + x]) {
                colours[y * columns + x] = colour;
                covers[y * columns + x] = cover;
            }
        }

        private void onto(ScreenEdge edge) {
            for (int i = 0; i < covers.length; i++) {
                if (covers[i] != 0) {
                    edge.paint(i % columns, i / columns, colours[i], covers[i]);
                }
            }
        }
    }

    /**
     * How it lies in this moment. A place on it is told by the pixels along the edge, from the upper left corner to the right and once round.
     *
     * @param right  the last column of the picture; bottom its last row
     * @param comes  the share of the round that it has run since the Zone began
     */
    record Course(int right, int bottom, double comes, double secondsLeft, double full, double ready, double seconds, boolean calm) {

        int round() {
            return 2 * (right + bottom);
        }

        int bends() {
            return (int) Math.round(round() / BEND);
        }

        private int picture() {
            return calm ? 0 : (int) (seconds * PICTURES_A_SECOND);
        }

        /** Pixels along the edge to the nearest corner. */
        double fromTheCorner(double along) {
            double place = along % (right + bottom);
            return Math.min(place, Math.min(Math.abs(place - right), right + bottom - place));
        }

        /** Half of its width here, 0 where it is not. */
        double half(double along) {
            double wire = isZoneAt(along) ? THIN : 0.0;
            if (full < 0.0) {
                return wire;
            }
            double reach = ScreenEdge.ROWS * (REACH_LEAST + (REACH_MOST - REACH_LEAST) * full);
            double near = 1.0 - fromTheCorner(along) / reach;
            return near <= 0.0 ? wire : Math.max(wire, (CORNER_LEAST + (CORNER_MOST - CORNER_LEAST) * full) * Math.pow(near, 0.9));
        }

        /** The part that says he is in the Zone; the corners stay when it breaks. */
        private boolean isZoneAt(double along) {
            return secondsLeft > 0.0 && new ZoneWire.Wire(round(), (int) (round() * comes), secondsLeft, seconds, calm).isThere((int) along);
        }

        /** Whether the vein is seen here: it draws back into the corners as its time runs out. */
        boolean hasVein(double along) {
            return ready > 0.0 && fromTheCorner(along) < ScreenEdge.ROWS * REACH_MOST * (0.18 + 0.62 * ready);
        }

        /** Where bend number so and so is: along the edge, and in from it. */
        double[] bend(int number) {
            int which = Math.floorMod(number, bends());
            int course = picture() / COURSE_STAYS;
            double along = (which + 0.62 * (SteadyChance.of(which, course) - 0.5)) * round() / bends();
            double half = half(along);
            double aside = 2.3 + 0.45 * half;
            double trembles = calm ? 0.0 : 0.8 * (SteadyChance.of(which + 5003, picture()) - 0.5);
            // To and fro, but now and then twice to the same side: an even zigzag looks like a saw.
            double side = SteadyChance.of(which + 1709, course) < 0.2 ? 0.0 : (which & 1) == 0 ? 1.0 : -1.0;
            return new double[] {along, 2.2 + 1.05 * half + aside * side * (0.25 + 0.75 * SteadyChance.of(which + 911, course)) + trembles};
        }

        void paint(Sheet sheet) {
            for (int i = 0; i < bends(); i++) {
                double[] from = bend(i);
                double[] to = bend(i + 1);
                double end = to[0] < from[0] ? to[0] + round() : to[0];
                double half = half(from[0]);
                // Thicker and thinner from bend to bend, as if drawn by hand.
                double swells = 0.80 + 0.35 * SteadyChance.of(i + 2203, picture() / COURSE_STAYS);
                boolean white = SteadyChance.of(i + 307, picture()) < (half > CORNER_LEAST ? WHITE_IN_THE_CORNERS : WHITE_ALONG_THE_EDGE);
                double x = x(from);
                double y = y(from);
                double toX = x(to);
                double toY = y(to);
                int pixels = (int) Math.ceil(Math.max(1.0, Math.max(Math.abs(toX - x), Math.abs(toY - y))));
                for (int step = 0; step <= pixels; step++) {
                    double share = (double) step / pixels;
                    double along = from[0] + (end - from[0]) * share;
                    double wide = half(along % round()) * swells;
                    if (wide > 0.0) {
                        stamp(sheet, x + (toX - x) * share, y + (toY - y) * share, wide, white, wide > 2.6 && hasVein(along % round()));
                    }
                }
                if (half > 0.0 && SteadyChance.of(i + 4001, picture() / 2) < (half > CORNER_LEAST ? 0.55 : 0.12)) {
                    twig(sheet, from, half, i);
                }
            }
        }

        /** A thin piece that breaks out of it into the picture, away from the corner. */
        private void twig(Sheet sheet, double[] from, double half, int number) {
            double length = half * (1.6 + 1.6 * SteadyChance.of(number + 601, picture() / 2));
            double before = fromTheCorner(from[0] - 1.0);
            double away = fromTheCorner(from[0] + 1.0) >= before ? 1.0 : -1.0;
            double[] knee = {from[0] + away * length * 0.75, from[1] + length * 0.35};
            double[] tip = {knee[0] + away * length * 0.25, from[1] + length};
            line(sheet, from, knee, half * 0.55, half * 0.32);
            line(sheet, knee, tip, half * 0.32, 0.2);
        }

        private void line(Sheet sheet, double[] from, double[] to, double wideFrom, double wideTo) {
            double x = x(from);
            double y = y(from);
            double toX = x(to);
            double toY = y(to);
            int pixels = (int) Math.ceil(Math.max(1.0, Math.max(Math.abs(toX - x), Math.abs(toY - y))));
            for (int step = 0; step <= pixels; step++) {
                double share = (double) step / pixels;
                stamp(sheet, x + (toX - x) * share, y + (toY - y) * share, wideFrom + (wideTo - wideFrom) * share, false, false);
            }
        }

        private double x(double[] place) {
            double along = (place[0] % round() + round()) % round();
            double x = along <= right ? along : along <= right + bottom ? right - place[1] : along <= 2 * right + bottom ? 2 * right + bottom - along : place[1];
            return Math.clamp(x, Math.min(2.0, place[1]), right - Math.min(2.0, place[1]));
        }

        private double y(double[] place) {
            double along = (place[0] % round() + round()) % round();
            double y = along <= right ? place[1] : along <= right + bottom ? along - right : along <= 2 * right + bottom ? bottom - place[1] : round() - along;
            return Math.clamp(y, Math.min(2.0, place[1]), bottom - Math.min(2.0, place[1]));
        }

        /** One round dab of it: black, in places a white line, red, dark red. */
        private void stamp(Sheet sheet, double x, double y, double half, boolean white, boolean vein) {
            int reach = (int) Math.ceil(half + 1.0);
            int middleX = (int) Math.round(x);
            int middleY = (int) Math.round(y);
            double inX = middleX < right / 2 ? Math.min(middleX, right - middleX) < Math.min(middleY, bottom - middleY) ? 1.0 : 0.0 : right - middleX < Math.min(middleY, bottom - middleY) ? -1.0 : 0.0;
            double inY = inX != 0.0 ? 0.0 : middleY < bottom / 2 ? 1.0 : -1.0;
            for (int b = -reach; b <= reach; b++) {
                for (int a = -reach; a <= reach; a++) {
                    double away = Math.hypot(a, b);
                    boolean towardThePicture = a * inX + b * inY > -0.3 * half;
                    if (vein && away < 0.8) {
                        sheet.paint(middleX + a, middleY + b, EffectColors.BLACK_FLASH.at(4), VEIN_COVERS);
                    } else if (away <= half - 0.8) {
                        sheet.paint(middleX + a, middleY + b, EffectColors.BLACK_FLASH.at(0), BLACK_COVERS);
                    } else if (white && towardThePicture && away <= half) {
                        sheet.paint(middleX + a, middleY + b, EffectColors.BLACK_FLASH.at(4), WHITE_COVERS);
                    } else if (away <= half + 0.2) {
                        sheet.paint(middleX + a, middleY + b, EffectColors.BLACK_FLASH.at(towardThePicture ? 3 : 1), towardThePicture ? RED_COVERS : GLOW_COVERS);
                    } else if (away <= half + 1.0) {
                        sheet.paint(middleX + a, middleY + b, EffectColors.BLACK_FLASH.at(1), GLOW_COVERS);
                    }
                }
            }
        }
    }
}
