package com.sorcery.epicfightsorcery.client.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the round looks of the energy display into a {@link PixelGrid}: the fire in its ring, the
 * two rings with the fist, and the two arcs by the crosshair. Plain arithmetic on an
 * {@link EnergyStatus}, so {@code RoundPicturesTest} can look at every pixel.
 * <p>
 * All three speak one language:
 * <ul>
 *   <li>Violet is cursed energy, cut into full Focus charges ({@link EnergyParts}).</li>
 *   <li>Blue is the Focus, cut into the punches it pays for. A dark notch is where a punch fires.</li>
 *   <li>Bright is a whole part: a full charge of energy, or a punch of the Focus. Dim is a part that
 *       is still filling; dim energy can be spent too, it only does not pay for a full charge.
 *       Ice blue is a full Focus.</li>
 *   <li>A lit diamond, or the lit fist: a punch is ready.</li>
 *   <li>The golden line beside the Focus is what the strongest blow takes, as on the gates.</li>
 *   <li>A white piece is what the last blow took.</li>
 *   <li>The four red seals are the step of the style ladder ({@link StepSign}).</li>
 * </ul>
 */
final class RoundPictures {
    private RoundPictures() {}

    /** A ring's picture is 44 x 44. The ring in it is about 40 wide; round the fire ring lies the glow of a full Focus. */
    static final int RING_SIZE = 44;
    /** The arcs' picture. The crosshair is in its middle. */
    static final int ARCS_WIDTH = 92;
    static final int ARCS_HEIGHT = 44;

    private static final float FULL_TURN = (float) (2.0 * Math.PI);
    private static final float RING_CENTER = RING_SIZE / 2.0F;

    // Colors that only these looks have. The ones shared with the gates are in GateArt.

    private static final int IRON_OUTLINE = 0xFF120B22;
    private static final int IRON_DIM = 0xFF372759;
    private static final int IRON = 0xFF4A3970;
    private static final int IRON_LIGHT = 0xFF715E99;
    private static final int INSIDE = 0xFF12101C;
    private static final int ENERGY_EMPTY = 0xFF2B2145;
    private static final int ENERGY_EMPTY_RIM = 0xFF5B5088;
    private static final int ENERGY_LINE = 0xFF41356B;
    private static final int ENERGY_NIGHT = 0xFF1A0A42;
    private static final int ENERGY_DARK = 0xFF43209A;
    private static final int FOCUS_EMPTY = 0xFF263A63;
    private static final int FOCUS_EMPTY_RIM = 0xFF4A6CA6;
    private static final int FOCUS_NIGHT = 0xFF04122C;
    private static final int FOCUS_DARK = 0xFF123C86;
    private static final int FOCUS_TIP = 0xFFA9DAFF;
    private static final int FOCUS_PALE = 0xFFEAF8FF;
    private static final int FULL_NIGHT = 0xFF06323F;
    private static final int FULL_DARK = 0xFF1089B4;
    private static final int FULL_BASE = 0xFF2FD0F5;

    /** Which side of a band a pixel lies on: the light outer edge, the middle, the darker inner edge. */
    private enum Lane { OUTER, MIDDLE, INNER }

    /** How a pixel of a picture lies to a center: to the right, down, how far away, and the turn, 0 at the top and clockwise to 1. */
    private record Spot(float dx, float dy, float distance, float turn) {
        static Spot of(int x, int y, float centerX, float centerY) {
            float dx = x + 0.5F - centerX;
            float dy = y + 0.5F - centerY;
            float turn = (float) (Math.atan2(dx, -dy) / FULL_TURN);
            return new Spot(dx, dy, (float) Math.sqrt(dx * dx + dy * dy), turn < 0.0F ? turn + 1.0F : turn);
        }

        /** How far it lies beside the line from the center outwards at this turn; endless on the other side of the center. */
        float beside(float lineTurn) {
            float sine = (float) Math.sin(lineTurn * FULL_TURN);
            float cosine = (float) Math.cos(lineTurn * FULL_TURN);
            return this.dx * sine - this.dy * cosine > 0.0F ? Math.abs(this.dx * cosine + this.dy * sine) : Float.MAX_VALUE;
        }
    }

    // =====================================================================
    // The fire in its ring: energy is a fire in layers, the Focus goes round it
    // =====================================================================

    static PixelGrid fire(EnergyStatus status) {
        PixelGrid grid = new PixelGrid(RING_SIZE, RING_SIZE);
        float[] notches = notches(status.blows());
        for (int y = 0; y < RING_SIZE; y++) {
            for (int x = 0; x < RING_SIZE; x++) {
                Spot spot = Spot.of(x, y, RING_CENTER, RING_CENTER);
                float distance = spot.distance();
                if (distance > 18.8F) {
                    glow(grid, x, y, distance, status);
                } else if (distance > 16.7F) {
                    // The golden line lies on the frame, so the ring stays as small as it is.
                    grid.set(x, y, covers(status.blows().strongest(), spot.turn()) && distance <= 17.9F
                        ? GateArt.GOLD : frameColor(spot, 17.6F));
                } else if (distance > 12.3F && isNotch(notches, spot, status.blows())) {
                    grid.set(x, y, GateArt.DARK);
                } else if (distance > 12.7F) {
                    Lane lane = distance > 15.3F ? Lane.OUTER : distance < 13.6F ? Lane.INNER : Lane.MIDDLE;
                    grid.set(x, y, isTip(status, notches, spot, 14.7F) ? FOCUS_TIP : focusColor(status, spot.turn(), lane));
                } else {
                    grid.set(x, y, distance > 12.0F ? IRON_OUTLINE : INSIDE);
                }
            }
        }
        burn(grid, status);
        diamonds(grid, status, turn -> new float[] {
            RING_CENTER + (float) Math.sin(turn * FULL_TURN) * 17.5F, RING_CENTER - (float) Math.cos(turn * FULL_TURN) * 17.5F});
        if (status.motion().charging()) {
            streams(grid, status, 7.0F, 15.0F);
        }
        StepSign.byTheRing(grid::fill, status);
        return grid;
    }

    /** The rows of the fire, counted from the bottom of the ring's inside. */
    private static final int FIRE_ROWS = 24;
    /** Tunes the three tongues of the fire: where they stand beside the middle, and how tall they are. */
    private static final float[][] TONGUES = {{-6.5F, 3.6F}, {-0.5F, 5.4F}, {5.5F, 4.2F}};

    /**
     * The fire is as high as the pool is full. A dark line lies over each whole charge, the layer
     * that is still filling is dim, and a light line marks the level itself. The tongues above it
     * are darker than the fill, or they would make the energy look higher than it is.
     */
    private static void burn(PixelGrid grid, EnergyStatus status) {
        EnergyParts parts = EnergyParts.of(status);
        float rowsPerCharge = FIRE_ROWS / parts.charges();
        boolean burning = !parts.isEmpty() && !parts.isFull();
        boolean[] line = new boolean[FIRE_ROWS + 1];
        if (parts.hasLines()) {
            for (int after = 1; after < parts.count(); after++) {
                line[Math.round(after * rowsPerCharge)] = true;
            }
        }
        float whole = Math.min(FIRE_ROWS, parts.whole() * rowsPerCharge);
        int top = fireTop(parts, rowsPerCharge);
        float seconds = status.seconds();
        for (int y = 0; y < RING_SIZE; y++) {
            int row = (int) RING_CENTER + 11 - y;
            for (int x = 0; x < RING_SIZE; x++) {
                Spot spot = Spot.of(x, y, RING_CENTER, RING_CENTER);
                if (row < 0 || row >= FIRE_ROWS || spot.distance() > 11.6F) {
                    continue;
                }
                float glimmer = noise(x / 2.4F, (y + seconds * 15.0F) / 3.6F, 2);
                float tongue = burning ? tongue(spot.dx(), row - top, seconds, parts.level()) : 0.0F;
                int color = 0;
                if (row < top) {
                    if (line[row] && row < whole + 0.5F) {
                        color = PixelGrid.mix(ENERGY_NIGHT, GateArt.DARK, 0.35F);
                    } else if (burning && row == top - 1 && row >= whole) {
                        color = PixelGrid.mix(GateArt.ENERGY_LIGHT, GateArt.ENERGY_BRIGHT, 0.45F);
                    } else if (row < whole) {
                        color = glimmer > 0.68F ? GateArt.ENERGY_LIGHT : glimmer > 0.26F ? GateArt.ENERGY_BASE
                            : PixelGrid.mix(ENERGY_DARK, GateArt.ENERGY_BASE, 0.6F);
                    } else {
                        color = glimmer > 0.3F ? PixelGrid.mix(ENERGY_DARK, GateArt.ENERGY_BASE, 0.1F) : ENERGY_DARK;
                    }
                } else if (row < top + tongue) {
                    color = PixelGrid.mix(ENERGY_DARK, GateArt.ENERGY_BASE, row - top < tongue / 2.0F ? 0.45F : 0.1F);
                } else if (line[row]) {
                    color = ENERGY_LINE;
                }
                if (color != 0) {
                    grid.set(x, y, color);
                }
            }
        }
    }

    /** The first row above the fill. The layer that is filling has at least one row and never all of them. */
    static int fireTop(EnergyParts parts, float rowsPerCharge) {
        if (parts.isFull()) {
            return FIRE_ROWS;
        }
        if (!parts.hasLines() || !(parts.begun() > 0.0F)) {
            return parts.isEmpty() ? 0 : Math.max(1, Math.min(FIRE_ROWS - 1, Math.round(parts.level() * rowsPerCharge)));
        }
        int from = Math.round(parts.whole() * rowsPerCharge) + (parts.whole() > 0 ? 1 : 0);
        int to = Math.min(FIRE_ROWS, Math.round((parts.whole() + 1) * rowsPerCharge));
        int rows = Math.max(1, Math.min(to - from - 1, Math.round(parts.begun() * (to - from))));
        return Math.min(FIRE_ROWS - 1, from + rows);
    }

    /** How high the fire stands above its level at this distance from the middle, in rows. */
    private static float tongue(float beside, int above, float seconds, float level) {
        float highest = 0.0F;
        for (int number = 0; number < TONGUES.length; number++) {
            float tall = TONGUES[number][1] * (0.7F + 0.5F * noise(number * 5.3F, seconds * 3.2F, 7)) * Math.min(1.0F, 0.45F + level * 0.4F);
            // Its tip swings from side to side, its foot stands still.
            float swing = 0.8F * (float) Math.sin(seconds * 4.0F + number * 3.0F + above * 0.45F) * Math.min(1.0F, above / 3.0F);
            highest = Math.max(highest, tall - Math.abs(beside - TONGUES[number][0] - swing) * 1.75F);
        }
        return highest;
    }

    // =====================================================================
    // Two rings and the fist: energy outside, the Focus inside, the fist lights up when a blow is ready
    // =====================================================================

    /** A fist from the front: four fingers, the thumb across them, the wrist. '#' is the hand, 'w' the wrist, '-' a dark gap. */
    private static final String[] FIST = {
        ".##.##.##...",
        "###-##-##.##",
        "###-##-##-##",
        "###-##-##-##",
        "------------",
        "########-###",
        "#########-##",
        "-#########--",
        "...wwwwww...",
        "...wwwwww..."};

    static PixelGrid fist(EnergyStatus status) {
        PixelGrid grid = new PixelGrid(RING_SIZE, RING_SIZE);
        EnergyParts parts = EnergyParts.of(status);
        float energyUpTo = parts.upTo(FULL_TURN * 15.85F);
        float[] lines = lines(parts);
        float[] notches = notches(status.blows());
        boolean ready = status.isReady();
        for (int y = 0; y < RING_SIZE; y++) {
            for (int x = 0; x < RING_SIZE; x++) {
                Spot spot = Spot.of(x, y, RING_CENTER, RING_CENTER);
                float distance = spot.distance();
                if (distance > 19.8F) {
                    continue;
                }
                int color;
                if (distance > 17.7F) {
                    color = frameColor(spot, 18.6F);
                } else if (distance > 14.1F) {
                    Lane lane = distance > 16.5F ? Lane.OUTER : distance < 14.9F ? Lane.INNER : Lane.MIDDLE;
                    color = nearest(lines, spot) < 0.95F ? GateArt.DARK
                        : !parts.isEmpty() && !parts.isFull() && spot.beside(energyUpTo) < 0.6F && clear(energyUpTo, lines, 15.85F) ? GateArt.ENERGY_LIGHT
                        : energyColor(parts, spot.turn(), energyUpTo, lane);
                } else if (distance > 13.2F) {
                    color = covers(status.blows().strongest(), spot.turn()) ? GateArt.GOLD : IRON_OUTLINE;
                } else if (distance > 8.2F) {
                    Lane lane = distance > 12.1F ? Lane.OUTER : distance < 9.2F ? Lane.INNER : Lane.MIDDLE;
                    color = isNotch(notches, spot, status.blows()) ? GateArt.DARK
                        : isTip(status, notches, spot, 10.7F) ? FOCUS_TIP : focusColor(status, spot.turn(), lane);
                } else if (distance > 7.8F) {
                    color = IRON_OUTLINE;
                } else {
                    color = !ready ? INSIDE : status.isFull() ? FULL_NIGHT : FOCUS_NIGHT;
                }
                grid.set(x, y, color);
            }
        }
        int hand = !ready ? IRON : status.isFull() || status.motion().flash() && !status.calm() ? GateArt.WHITE : FOCUS_PALE;
        int wrist = !ready ? IRON_DIM : status.isFull() ? FULL_BASE : GateArt.FOCUS_LIGHT;
        for (int row = 0; row < FIST.length; row++) {
            for (int column = 0; column < FIST[row].length(); column++) {
                char sign = FIST[row].charAt(column);
                if (sign != '.') {
                    grid.set((int) RING_CENTER - 6 + column, (int) RING_CENTER - 5 + row,
                        sign == '#' ? hand : sign == 'w' ? wrist : IRON_OUTLINE);
                }
            }
        }
        if (status.motion().charging()) {
            streams(grid, status, 17.0F, 9.5F);
        }
        StepSign.byTheRing(grid::fill, status);
        return grid;
    }

    // =====================================================================
    // Two arcs by the crosshair: energy on the left, the Focus on the right, both filled from below
    // =====================================================================

    /** How much of a full turn one arc is, and between which distances from its center it lies. */
    private static final float ARC = 0.138F;
    private static final float ARC_INNER = 35.0F;
    private static final float ARC_OUTER = 38.6F;
    private static final float ARC_LENGTH = ARC * FULL_TURN * 36.8F;
    /** The player's own figure stands left of the crosshair, so the left arc is this much nearer to it. */
    private static final float LEFT_NEARER = 3.0F;

    static PixelGrid arcs(EnergyStatus status) {
        PixelGrid grid = new PixelGrid(ARCS_WIDTH, ARCS_HEIGHT);
        EnergyParts parts = EnergyParts.of(status);
        float energyUpTo = parts.upTo(ARC_LENGTH);
        float[] energyLines = lines(parts);
        arc(grid, true, null, energyLines, (share, lane) ->
            !parts.isEmpty() && isLevel(share, energyUpTo, parts.isFull(), energyLines) ? GateArt.ENERGY_LIGHT
                : lane == Lane.OUTER && share >= energyUpTo ? ENERGY_EMPTY_RIM : energyColor(parts, share, energyUpTo, lane));
        float[] notches = notches(status.blows());
        float focus = Math.min(1.0F, status.focus());
        arc(grid, false, status.blows().strongest(), notches, (share, lane) ->
            focus > 0.0F && isLevel(share, focus, status.isFull(), notches) ? FOCUS_TIP
                : lane == Lane.OUTER && share >= Math.max(focus, status.motion().spentUpTo()) ? FOCUS_EMPTY_RIM
                : focusColor(status, share, lane));
        diamonds(grid, status, share -> new float[] {
            ARCS_WIDTH / 2.0F + (float) Math.cos((share - 0.5F) * ARC * FULL_TURN) * 42.4F,
            ARCS_HEIGHT / 2.0F - (float) Math.sin((share - 0.5F) * ARC * FULL_TURN) * 42.4F});
        if (status.motion().charging()) {
            arcStreams(grid, status);
        }
        // Outside the left arc: nothing may stand between the arcs, where the enemy is.
        StepSign.column(grid::fill, 2, (ARCS_HEIGHT - StepSign.LENGTH) / 2, StepSign.SEAL, status);
        return grid;
    }

    /** The color of a pixel of an arc by how far up it lies, 0 to 1, and its lane. */
    @FunctionalInterface
    private interface ArcColor {
        int at(float share, Lane lane);
    }

    /** One arc: its band, the golden line outside it, a dark rim round both, and dark lines across. */
    private static void arc(PixelGrid grid, boolean left, FocusBlows.Share golden, float[] lines, ArcColor color) {
        float centerX = ARCS_WIDTH / 2.0F + (left ? LEFT_NEARER : 0.0F);
        boolean[] drawn = new boolean[ARCS_WIDTH * ARCS_HEIGHT];
        for (int y = 0; y < ARCS_HEIGHT; y++) {
            for (int x = 0; x < ARCS_WIDTH; x++) {
                Spot spot = Spot.of(x, y, centerX, ARCS_HEIGHT / 2.0F);
                float share = arcShare(spot, left);
                if (share < 0.0F || share > 1.0F || spot.distance() <= ARC_INNER || spot.distance() > ARC_OUTER + 1.1F) {
                    continue;
                }
                if (spot.distance() <= ARC_OUTER) {
                    Lane lane = spot.distance() > ARC_OUTER - 1.1F ? Lane.OUTER : spot.distance() < ARC_INNER + 1.0F ? Lane.INNER : Lane.MIDDLE;
                    grid.set(x, y, color.at(share, lane));
                    drawn[y * ARCS_WIDTH + x] = true;
                } else if (covers(golden, share)) {
                    grid.set(x, y, GateArt.GOLD);
                    drawn[y * ARCS_WIDTH + x] = true;
                }
            }
        }
        for (int y = 0; y < ARCS_HEIGHT; y++) {
            for (int x = 0; x < ARCS_WIDTH; x++) {
                boolean band = drawn[y * ARCS_WIDTH + x];
                if (!band && !touches(drawn, x, y)) {
                    continue;
                }
                float share = arcShare(Spot.of(x, y, centerX, ARCS_HEIGHT / 2.0F), left);
                if (!band || isLine(share, lines)) {
                    grid.set(x, y, GateArt.DARK);
                }
            }
        }
    }

    /** How far up its arc a pixel lies: 0 is the lower end, 1 the upper one, outside of that it is not on the arc. */
    private static float arcShare(Spot spot, boolean left) {
        float outwards = left ? -spot.dx() : spot.dx();
        return outwards <= 0.0F ? -1.0F : ((float) Math.atan2(-spot.dy(), outwards) / FULL_TURN + ARC / 2.0F) / ARC;
    }

    private static boolean isLine(float share, float[] lines) {
        for (float line : lines) {
            if (line > 0.0F && Math.abs(share - line) * ARC_LENGTH < 0.95F) {
                return true;
            }
        }
        return false;
    }

    /** The light tick at the end of a fill. Not on or beside a dark line, where it would be a speck. */
    private static boolean isLevel(float share, float level, boolean full, float[] lines) {
        if (full || Math.abs(share - level) * ARC_LENGTH >= 0.52F) {
            return false;
        }
        for (float line : lines) {
            if (Math.abs(level - line) * ARC_LENGTH <= 1.9F) {
                return false;
            }
        }
        return true;
    }

    private static boolean touches(boolean[] drawn, int x, int y) {
        for (int row = Math.max(0, y - 1); row <= Math.min(ARCS_HEIGHT - 1, y + 1); row++) {
            for (int column = Math.max(0, x - 1); column <= Math.min(ARCS_WIDTH - 1, x + 1); column++) {
                if (drawn[row * ARCS_WIDTH + column]) {
                    return true;
                }
            }
        }
        return false;
    }

    // =====================================================================
    // What the looks share
    // =====================================================================

    /** The Focus at one place of its band, 0 to 1 from the empty end. */
    private static int focusColor(EnergyStatus status, float at, Lane lane) {
        if (!status.isFull() && at >= status.focus()) {
            return at < status.motion().spentUpTo() ? spentColor(status) : FOCUS_EMPTY;
        }
        FocusBlows blows = status.blows();
        if (Math.min(blows.parts() - 1, (int) (at * blows.parts())) >= blows.ready()) {
            return lane == Lane.INNER ? FOCUS_DARK : PixelGrid.mix(FOCUS_DARK, GateArt.FOCUS_BLUE, lane == Lane.OUTER ? 0.55F : 0.12F);
        }
        if (status.isFull()) {
            return lane == Lane.OUTER ? GateArt.ICE : lane == Lane.MIDDLE ? FULL_BASE : PixelGrid.mix(FULL_DARK, FULL_BASE, 0.45F);
        }
        return lane == Lane.OUTER ? GateArt.FOCUS_LIGHT : lane == Lane.MIDDLE ? GateArt.FOCUS_BLUE
            : PixelGrid.mix(FOCUS_DARK, GateArt.FOCUS_BLUE, 0.45F);
    }

    /** White for a moment, then it melts into the empty band. Without flashes it only fades from blue. */
    private static int spentColor(EnergyStatus status) {
        float fading = status.motion().fading();
        if (status.calm()) {
            return PixelGrid.mix(GateArt.FOCUS_BLUE, FOCUS_EMPTY, 0.4F + 0.6F * fading);
        }
        return PixelGrid.mix(PixelGrid.mix(GateArt.WHITE, GateArt.FOCUS_BLUE, fading * 0.6F), FOCUS_EMPTY, fading * 0.5F);
    }

    /** The cursed energy at one place of its band. A part that is not whole is dim. */
    private static int energyColor(EnergyParts parts, float at, float upTo, Lane lane) {
        if (at >= upTo && !parts.isFull()) {
            return ENERGY_EMPTY;
        }
        if (at >= parts.line(parts.whole()) && !parts.isFull()) {
            return PixelGrid.mix(ENERGY_DARK, GateArt.ENERGY_BASE, lane == Lane.OUTER ? 0.5F : 0.12F);
        }
        return lane == Lane.OUTER ? GateArt.ENERGY_LIGHT : lane == Lane.MIDDLE ? GateArt.ENERGY_BASE
            : PixelGrid.mix(ENERGY_DARK, GateArt.ENERGY_BASE, 0.5F);
    }

    /** The iron frame, lit from above. */
    private static int frameColor(Spot spot, float radius) {
        if (spot.distance() > radius + 0.3F || spot.distance() <= radius - 0.9F) {
            return IRON_OUTLINE;
        }
        float slope = Math.abs(spot.dx()) * 0.4F;
        return spot.dy() < -slope ? IRON_LIGHT : spot.dy() > slope ? IRON_DIM : IRON;
    }

    /** The light round the ring of a full Focus. */
    private static void glow(PixelGrid grid, int x, int y, float distance, EnergyStatus status) {
        if (status.isFull() && !status.calm() && distance < 22.0F) {
            grid.set(x, y, (distance < 21.0F ? 0x55 : 0x1E) << 24 | FULL_BASE & 0xFFFFFF);
        }
    }

    /** Where a punch fires from: the start of the Focus, and each mark of the blows. */
    private static float[] notches(FocusBlows blows) {
        float[] marks = blows.marks();
        float[] notches = new float[marks.length + 1];
        System.arraycopy(marks, 0, notches, 1, marks.length);
        return notches;
    }

    /** The lines between the charges of a band, from 0. Only the start when there are too many. */
    private static float[] lines(EnergyParts parts) {
        float[] lines = new float[parts.hasLines() ? parts.count() : 1];
        for (int after = 1; after < lines.length; after++) {
            lines[after] = parts.line(after);
        }
        return lines;
    }

    private static float nearest(float[] turns, Spot spot) {
        float nearest = Float.MAX_VALUE;
        for (float turn : turns) {
            nearest = Math.min(nearest, spot.beside(turn));
        }
        return nearest;
    }

    private static boolean isNotch(float[] notches, Spot spot, FocusBlows blows) {
        // The start of an undivided Focus is a thin line: no punch fires there.
        return blows.parts() == 1 && spot.beside(0.0F) < 1.05F ? spot.beside(0.0F) < 0.6F : nearest(notches, spot) < 1.05F;
    }

    /** The light end of the Focus on a ring. */
    private static boolean isTip(EnergyStatus status, float[] notches, Spot spot, float radius) {
        return status.focus() > 0.0F && !status.isFull() && spot.beside(status.focus()) < 0.6F && clear(status.focus(), notches, radius);
    }

    /** True when a tick at this turn stands free of every line, so it is not cut to a speck. */
    private static boolean clear(float turn, float[] lines, float radius) {
        for (float line : lines) {
            float apart = Math.abs(turn - line);
            if (Math.min(apart, 1.0F - apart) * FULL_TURN * radius <= 1.9F) {
                return false;
            }
        }
        return true;
    }

    private static boolean covers(FocusBlows.Share share, float at) {
        return share != null && at >= share.from() && at < share.to();
    }

    @FunctionalInterface
    private interface OnBand {
        float[] at(float share);
    }

    /** Where the lit diamonds stand on the Focus, 0 to 1: one for each punch that is ready. A weapon has none. */
    static List<Float> diamondsAt(FocusBlows blows) {
        List<Float> places = new ArrayList<>();
        if (blows.parts() == 1) {
            if (blows.ready() > 0 && blows.firesFrom() > 0.0F) {
                places.add(blows.firesFrom());
            }
            return places;
        }
        for (int punch = 1; punch <= blows.ready(); punch++) {
            places.add((float) punch / blows.parts());
        }
        return places;
    }

    private static void diamonds(PixelGrid grid, EnergyStatus status, OnBand band) {
        for (float share : diamondsAt(status.blows())) {
            float[] place = band.at(share);
            int x = (int) Math.floor(place[0] + 0.001F);
            int y = (int) Math.floor(place[1] + 0.001F);
            for (int dy = -3; dy <= 3; dy++) {
                for (int dx = -3; dx <= 3; dx++) {
                    int away = Math.abs(dx) + Math.abs(dy);
                    if (away <= 3) {
                        grid.set(x + dx, y + dy, away == 3 ? GateArt.DARK : away == 2 ? GateArt.ICE : GateArt.WHITE);
                    }
                }
            }
        }
    }

    /** Sparks on a ring that run from the energy to the Focus while the Charge key is held. */
    private static void streams(PixelGrid grid, EnergyStatus status, float from, float to) {
        for (int spark = 0; spark < 8; spark++) {
            float way = part(status.seconds() * 1.7F + spark * 0.31F);
            float angle = spark * 2.4F + way;
            float distance = from + way * (to - from);
            grid.over((int) (RING_CENTER + Math.sin(angle) * distance), (int) (RING_CENTER - Math.cos(angle) * distance),
                way < 0.5F ? GateArt.ENERGY_BRIGHT : FOCUS_PALE, 1.0F - way * 0.4F);
        }
    }

    /** The same beside the arcs: down along the energy, up along the Focus. */
    private static void arcStreams(PixelGrid grid, EnergyStatus status) {
        for (int side = -1; side <= 1; side += 2) {
            float centerX = ARCS_WIDTH / 2.0F + (side < 0 ? LEFT_NEARER : 0.0F);
            for (int spark = 0; spark < 3; spark++) {
                float way = part(status.seconds() * 1.5F + spark * 0.37F);
                float angle = ((side > 0 ? way : 1.0F - way) - 0.5F) * ARC * FULL_TURN;
                int x = (int) (centerX - 0.5F + side * Math.cos(angle) * 32.6F);
                int y = (int) (ARCS_HEIGHT / 2.0F - 0.5F - Math.sin(angle) * 32.6F);
                grid.over(x, y, side < 0 ? GateArt.ENERGY_BRIGHT : FOCUS_PALE, 1.0F - way * 0.4F);
                grid.over(x, y + 1, side < 0 ? GateArt.ENERGY_BRIGHT : FOCUS_PALE, 1.0F - way * 0.4F);
            }
        }
    }

    private static float part(float value) {
        return value - (float) Math.floor(value);
    }

    /** Smooth chance between 0 and 1 over a plane, the same every time: what makes the fire uneven. */
    private static float noise(float x, float y, int kind) {
        int column = (int) Math.floor(x);
        int row = (int) Math.floor(y);
        float right = x - column;
        float down = y - row;
        right = right * right * (3.0F - 2.0F * right);
        down = down * down * (3.0F - 2.0F * down);
        float above = chance(column, row, kind) * (1.0F - right) + chance(column + 1, row, kind) * right;
        float below = chance(column, row + 1, kind) * (1.0F - right) + chance(column + 1, row + 1, kind) * right;
        return above * (1.0F - down) + below * down;
    }

    private static float chance(int column, int row, int kind) {
        int mixed = column * 374761393 + row * 668265263 + kind * 974634777;
        mixed = (mixed ^ mixed >>> 13) * 1274126177;
        return ((mixed ^ mixed >>> 16) & 0xFFFF) / 65535.0F;
    }
}
