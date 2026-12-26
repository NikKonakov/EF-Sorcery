package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * Draws the round looks of the energy display into a {@link PixelGrid}: the fire in its ring, the
 * two rings with the fist, and the two arcs by the crosshair. Plain arithmetic on an
 * {@link EnergyStatus}, so {@code RoundPicturesTest} can look at every pixel.
 * <p>
 * All three speak the language of the gates:
 * <ul>
 *   <li>Violet is cursed energy. It burns outwards, away from the middle, the higher the faster it is spent.
 *       A paper charm stands at the reserve.</li>
 *   <li>Blue is the Focus, cut by cords into the blows it pays for. A hatched part is still filling, a blue one
 *       pays for a blow, and the ice-colored one is what the next blow takes.</li>
 *   <li>The golden line beside an activated Focus is what the next blow takes.</li>
 *   <li>A white piece is what the last blow took, a gray one in paper is what a refused press is short of.</li>
 *   <li>While the Focus is activated the bowl burns high and blue, the fist stands in blue flames, and by the
 *       crosshair three points show inwards. Each differs by its shape too from the same look with a full Focus.</li>
 *   <li>The damage is cut into a plate under a ring ({@link MetalNumber}); by the crosshair there is none.</li>
 *   <li>The metal of the frame, the ends of the plate and the ends of the arcs show the player's steps.</li>
 * </ul>
 */
final class RoundPictures {
    private RoundPictures() {}

    /** The ring in a box of this size, with its middle in the box's middle. */
    static final int RING_SIZE = 44;
    /** The plate under a ring: its first row, and the first one below it. */
    static final int PLATE_TOP = 40;
    static final int PLATE_BOTTOM = PLATE_TOP + 13;
    /** The arcs' picture. The crosshair is in its middle. */
    static final int ARCS_WIDTH = 92;
    static final int ARCS_HEIGHT = 44;
    /** How far the fire and the glow may reach over the edge of a picture. */
    private static final int MARGIN = 12;

    private static final float FULL_TURN = (float) (2.0 * Math.PI);
    private static final float RING_CENTER = RING_SIZE / 2.0F;

    // Colors that only these looks have. The ones shared with the gates are in GateArt.

    private static final int OUTLINE = GateArt.IRON_DARK;
    /** The upper edge of an empty band, so that it reads as a hollow. */
    private static final int TRACK_RIM = 0xFF3D3560;
    private static final int FOCUS_DARK = 0xFF123C86;
    private static final int FOCUS_PALE = 0xFFEAF8FF;
    private static final int HATCH_DARK = 0xFF0C295E;
    private static final int HATCH_LIGHT = 0xFF1E55AE;
    private static final int READY_DARK = 0xFF205CB8;
    private static final int NEXT_LIGHT = 0xFF51DBF8;
    private static final int NEXT_BASE = 0xFF2FD0F5;
    private static final int NEXT_DARK = 0xFF1089B4;
    /** The mist in the bowl where there is no energy, dark to light: never black. */
    private static final int[] MIST = {0xFF221A3E, 0xFF2A204A, 0xFF33275A};
    private static final int BOWL_DARK = 0xFF6632CE;
    private static final int TONGUE_TIP = 0xFF5A2FC0;
    /** The window behind the fist: asleep below and above, and with a full Focus. */
    private static final int FIST_NIGHT = 0xFF0C1230;
    private static final int FIST_LOW = 0xFF111838;
    private static final int FIST_HIGH = 0xFF17204A;
    private static final int FIST_FULL = 0xFF06323F;
    private static final int HAND_ASLEEP = 0xFF6B5A92;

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
    // The fire in its ring: energy is a fire in a bowl, the Focus goes round it
    // =====================================================================

    /** Where the ring of the bowl ends; its glow begins there. */
    private static final float BOWL_EDGE = 18.8F;
    /** The inside of the bowl. */
    private static final float BOWL_WALL = 11.6F;

    static PixelGrid fire(EnergyStatus status) {
        PixelGrid grid = new PixelGrid(RING_SIZE, RING_SIZE, MARGIN);
        glow(grid, BOWL_EDGE, status);
        // It breaks out behind the ring, so the ring hides its feet.
        burnOutwards(grid, status, 17.5F, RoundPictures::overTheBowl);
        for (int y = 0; y < RING_SIZE; y++) {
            for (int x = 0; x < RING_SIZE; x++) {
                Spot spot = Spot.of(x, y, RING_CENTER, RING_CENTER);
                float distance = spot.distance();
                if (distance > BOWL_EDGE) {
                    continue;
                }
                int color;
                if (distance > 16.7F) {
                    // The golden line lies on the frame, so the ring stays as small as it is.
                    color = distance <= 17.9F && covers(status.golden(), spot.turn()) ? GateArt.GOLD
                        : distance > 17.9F || distance <= 16.9F ? OUTLINE : metal(spot, status);
                } else if (distance > 12.4F) {
                    color = distance < 12.8F ? OUTLINE : focusColor(status, spot.turn(), (16.7F - distance) / 3.9F, x, y);
                    int cord = cord(status.blows(), spot);
                    color = cord == 0 ? color : cord;
                } else {
                    color = distance > BOWL_WALL ? OUTLINE : bowl(x, y, spot, status);
                }
                grid.set(x, y, color);
            }
        }
        if (status.isArmed()) {
            burnBlue(grid, status);
        }
        float reserve = reserveShare(status);
        if (reserve > 0.0F) {
            // The paper hangs on the wall of the bowl.
            int row = BOWL_BOTTOM + 1 - Math.round(reserve * FIRE_ROWS);
            float beside = row - RING_CENTER;
            int column = (int) RING_CENTER - (int) Math.sqrt(Math.max(0.0F, BOWL_WALL * BOWL_WALL - beside * beside));
            Stamp.draw(grid::fill, column - 2, row - 2, false, 0.0F, "oooooo", "obbbbbo", "obrbbo.", "obbbo..", "oooo...");
        }
        if (status.motion().charging()) {
            streams(grid, status, 7.0F, 15.0F);
        }
        return grid;
    }

    /** The lowest row of the bowl, and how many rows of fire it holds. */
    private static final int BOWL_BOTTOM = 33;
    private static final int FIRE_ROWS = 24;
    /** Tunes the three tongues of the fire: where they stand beside the middle, and how tall they are. */
    private static final float[][] TONGUES = {{-6.5F, 3.6F}, {-0.5F, 5.4F}, {5.5F, 4.2F}};
    /** Tunes how much taller they get while energy is spent as fast as it can be. */
    private static final float TONGUES_LEAP = 2.4F;

    /** The fire is as high as the pool is full; where there is none, mist rises. */
    private static int bowl(int x, int y, Spot spot, EnergyStatus status) {
        float share = status.flow().level();
        int top = fireTop(share);
        boolean burning = top > 0 && top < FIRE_ROWS;
        float seconds = status.seconds();
        float mist = noise(x / 3.4F, (y + seconds * 4.0F) / 2.6F, 4);
        int empty = MIST[mist > 0.62F ? 2 : mist > 0.3F ? 1 : 0];
        int row = BOWL_BOTTOM - y;
        if (row < 0 || row >= FIRE_ROWS) {
            return empty;
        }
        int color = empty;
        if (row < top) {
            float glimmer = noise(x / 2.4F, (y + seconds * 15.0F) / 3.6F, 2);
            color = glimmer > 0.68F ? GateArt.ENERGY_LIGHT : glimmer > 0.26F ? GateArt.ENERGY_BASE : BOWL_DARK;
        } else if (burning) {
            // The tongues are darker than the fill, or they would make the energy look higher than it is.
            float tongue = tongue(spot.dx(), row - top, seconds, share, status.effort());
            color = row - top < tongue ? PixelGrid.mix(TONGUE_TIP, GateArt.ENERGY_LIGHT, 0.7F * (1.0F - (row - top) / tongue)) : empty;
        }
        return EnergyFire.at(row + 0.5F - (burning ? share * FIRE_ROWS : top), x, color, color, FIRE_ROWS, status.flow(), status.calm());
    }

    /** The first row above the fill. A pool that holds anything shows a row, and one that is not full leaves one free. */
    static int fireTop(float share) {
        return share <= 0.0F ? 0 : share >= 1.0F ? FIRE_ROWS : Math.max(1, Math.min(FIRE_ROWS - 1, Math.round(share * FIRE_ROWS)));
    }

    /** How high the fire stands above its level at this distance from the middle, in rows. With little energy it is low. */
    private static float tongue(float beside, int above, float seconds, float share, float heat) {
        float highest = 0.0F;
        for (int number = 0; number < TONGUES.length; number++) {
            float tall = TONGUES[number][1] * (1.0F + TONGUES_LEAP * heat) * (0.7F + 0.5F * noise(number * 5.3F, seconds * 3.2F, 7)) * Math.min(1.0F, 0.45F + share * 1.1F);
            // Its tip swings from side to side, its foot stands still.
            float swing = 0.8F * (float) Math.sin(seconds * 4.0F + number * 3.0F + above * 0.45F) * Math.min(1.0F, above / 3.0F);
            highest = Math.max(highest, tall - Math.abs(beside - TONGUES[number][0] - swing) * 1.75F);
        }
        return highest;
    }

    /** Tunes how high the blue fire of an activated Focus stands in the middle, and the lowest row it is seen from, in rows. */
    private static final float BLUE_FIRE = 15.0F;
    private static final int BLUE_FIRE_FROM = 8;

    /**
     * The fire of an activated Focus: high, pointed and blue, over the violet one. It stands on the level of
     * the energy, so that this can still be read, and covers the upper part of a pool that is nearly full.
     */
    private static void burnBlue(PixelGrid grid, EnergyStatus status) {
        int foot = Math.min(fireTop(status.energyShare()), BLUE_FIRE_FROM + 1);
        float grown = Math.min(1.0F, 0.4F + status.press().armed() * 5.0F);
        for (int x = 0; x < RING_SIZE; x++) {
            float beside = x + 0.5F - RING_CENTER;
            // Points side by side, the middle one the highest. They move only where flashes are allowed.
            float point = 1.0F - 0.3F * Math.abs((float) Math.sin(beside * 0.8F));
            float moves = status.calm() ? 1.0F : 0.85F + 0.15F * (float) Math.sin(status.seconds() * 7.0F + x * 1.9F);
            float tall = BLUE_FIRE * grown * point * moves * (1.0F - beside * beside / 150.0F);
            for (int above = 0; above < tall; above++) {
                int y = BOWL_BOTTOM - foot - above;
                if (Spot.of(x, y, RING_CENTER, RING_CENTER).distance() <= BOWL_WALL) {
                    grid.set(x, y, blueFire(above / tall));
                }
            }
        }
    }

    /** White at the foot, then ice, then darker blue up to the tips. */
    private static int blueFire(float up) {
        return up < 0.2F ? GateArt.WHITE : up < 0.42F ? GateArt.ICE : up < 0.65F ? NEXT_BASE : up < 0.88F ? GateArt.FOCUS_BLUE : FOCUS_DARK;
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

    private static final float FIST_EDGE = 19.8F;
    private static final float ENERGY_RADIUS = 16.0F;

    static PixelGrid fist(EnergyStatus status) {
        PixelGrid grid = new PixelGrid(RING_SIZE, RING_SIZE, MARGIN);
        float reserve = reserveShare(status);
        glow(grid, FIST_EDGE, status);
        for (int y = 0; y < RING_SIZE; y++) {
            for (int x = 0; x < RING_SIZE; x++) {
                Spot spot = Spot.of(x, y, RING_CENTER, RING_CENTER);
                float distance = spot.distance();
                if (distance > FIST_EDGE) {
                    continue;
                }
                int color;
                if (distance > 17.9F) {
                    color = distance > 18.9F ? OUTLINE : metal(spot, status);
                } else if (distance > 14.1F) {
                    color = spot.beside(0.0F) < 0.95F ? OUTLINE
                        : reserve > 0.0F && spot.beside(reserve) < 0.71F ? GateArt.PAPER
                        : energyColor(status, spot.turn(), (17.9F - distance) / 3.8F, ENERGY_RADIUS * FULL_TURN);
                } else if (distance > 13.1F) {
                    color = covers(status.golden(), spot.turn()) ? GateArt.GOLD : OUTLINE;
                } else if (distance > 8.6F) {
                    int cord = cord(status.blows(), spot);
                    color = cord == 0 ? focusColor(status, spot.turn(), (13.1F - distance) / 4.5F, x, y) : cord;
                } else {
                    color = distance > 7.9F ? OUTLINE : behindTheFist(spot, status);
                }
                grid.set(x, y, color);
            }
        }
        burnOutwards(grid, status, 17.6F, RoundPictures::alongTheRing);
        hand(grid, status);
        if (reserve > 0.0F) {
            int column = Math.round(RING_CENTER + 20.5F * (float) Math.sin(reserve * FULL_TURN));
            int row = Math.round(RING_CENTER - 20.5F * (float) Math.cos(reserve * FULL_TURN));
            Stamp.draw(grid::fill, column - 2, row - 2, false, 0.0F, "oooo.", "obbbo", "obrbo", "obbbo", ".ooo.");
        }
        if (status.motion().charging()) {
            streams(grid, status, 17.0F, 9.5F);
        }
        return grid;
    }

    private static void hand(PixelGrid grid, EnergyStatus status) {
        boolean ready = status.isReady();
        int hand = !ready ? HAND_ASLEEP : status.isArmed() || status.isFull() || status.motion().flash() && !status.calm() ? GateArt.WHITE : FOCUS_PALE;
        int wrist = !ready ? GateFrame.METAL[0][1] : status.isFull() ? NEXT_BASE : GateArt.FOCUS_LIGHT;
        for (int row = 0; row < FIST.length; row++) {
            for (int column = 0; column < FIST[row].length(); column++) {
                char sign = FIST[row].charAt(column);
                if (sign != '.') {
                    grid.set((int) RING_CENTER - 6 + column, (int) RING_CENTER - 5 + row, sign == '#' ? hand : sign == 'w' ? wrist : OUTLINE);
                }
            }
        }
    }

    /** The window behind the fist: night, cold light with a full Focus, and tongues from its edge inwards while the Focus is activated. */
    private static int behindTheFist(Spot spot, EnergyStatus status) {
        if (!status.isArmed()) {
            return status.isFull() ? FIST_FULL : spot.dy() < -2.0F ? FIST_HIGH : FIST_LOW;
        }
        float moves = status.calm() ? 0.0F : status.seconds() * 0.6F;
        float tongue = 0.5F + 0.5F * (float) Math.sin((spot.turn() * 7.0F + moves) * FULL_TURN);
        return PixelGrid.mix(NEXT_BASE, FIST_NIGHT, Math.min(1.0F, (7.9F - spot.distance()) / (2.0F + 3.0F * tongue)));
    }

    // =====================================================================
    // The plate under a ring
    // =====================================================================

    /** What grows at the left end of the plate at each step of the energy; the right end has the same, mirrored. */
    private static final String[][] PLATE_ENDS = {
        {},
        {"oo....", "olo...", "okloo.", ".okklo", "..ojjo", "...ooo"},
        {".o.....", "oxo.o..", "oxwoxo.", "owwowvo", ".owvvyo", "..ovyyo", "...oooo"},
        {".o......", "oxo..o..", "oxwooxo.", "owwvowvo", ".owvvyyo", ".ofggggo", "..ohhhho", "...oooo."}};

    /** The damage, cut into the ring's own metal under it, and the step of the energy at both ends. */
    static void plate(Canvas canvas, EnergyStatus status) {
        int middle = (int) RING_CENTER;
        int half = MetalNumber.plateHalf(status.blows().damageText());
        Growth.Rung energy = status.growth().energy();
        String[] end = PLATE_ENDS[energy.shown(status.calm())];
        if (end.length > 0) {
            int top = PLATE_BOTTOM - end.length - 1;
            float light = energy.light(status.calm());
            Stamp.draw(canvas, middle - half - end[0].length() + 1, top, false, light, end);
            Stamp.draw(canvas, middle + half - 1, top, true, light, end);
        }
        MetalNumber.plate(canvas, middle - half, PLATE_TOP, middle + half, PLATE_BOTTOM, middle, status);
    }

    // =====================================================================
    // Two arcs by the crosshair: energy on the left, the Focus on the right, both filled from below
    // =====================================================================

    /** How much of a full turn one arc is, and between which distances from its center it lies. */
    private static final float ARC = 0.138F;
    private static final float ARC_INNER = 35.0F;
    private static final float ARC_OUTER = 38.8F;
    private static final float ARC_RADIUS = 36.9F;
    private static final float ARC_LENGTH = ARC * FULL_TURN * ARC_RADIUS;
    /** The dark edge round an arc. */
    private static final float ARC_EDGE = 1.1F;
    /** The player's own figure stands left of the crosshair, so the left arc is this much nearer to it. */
    private static final float LEFT_NEARER = 3.0F;

    static PixelGrid arcs(EnergyStatus status) {
        PixelGrid grid = new PixelGrid(ARCS_WIDTH, ARCS_HEIGHT, MARGIN);
        arc(grid, true, status);
        arc(grid, false, status);
        burnBesideTheArc(grid, status);
        float reserve = reserveShare(status);
        if (reserve > 0.0F) {
            // The paper stands outside, away from the crosshair.
            int[] place = onArc(reserve, true, 41.0F);
            Stamp.draw(grid::fill, place[0] - 2, place[1] - 2, false, 0.0F, "ooooo", "obbbo", "obrbo", "ooooo");
        }
        if (status.isArmed()) {
            points(grid, status);
        }
        if (status.motion().charging()) {
            arcStreams(grid, status);
        }
        ends(grid, true, LEFT_ENDS, status.growth().energy(), status.calm());
        ends(grid, false, RIGHT_ENDS, status.growth().style(), status.calm());
        return grid;
    }

    /** One arc: its band, the golden line on its outer edge, and the light of a full Focus outside it. */
    private static void arc(PixelGrid grid, boolean left, EnergyStatus status) {
        float centerX = arcCenter(left);
        float reserve = reserveShare(status);
        for (int y = -MARGIN; y < ARCS_HEIGHT + MARGIN; y++) {
            for (int x = -MARGIN; x < ARCS_WIDTH + MARGIN; x++) {
                Spot spot = Spot.of(x, y, centerX, ARCS_HEIGHT / 2.0F);
                float distance = spot.distance();
                if ((left ? -spot.dx() : spot.dx()) <= 0.0F || distance <= ARC_INNER - ARC_EDGE || distance > ARC_OUTER + 3.0F) {
                    continue;
                }
                float share = arcShare(spot, left);
                float beyond = Math.max(-share, share - 1.0F) * ARC_LENGTH;
                boolean onBand = beyond <= 0.0F && distance > ARC_INNER && distance <= ARC_OUTER;
                if (onBand) {
                    float in = (ARC_OUTER - distance) / (ARC_OUTER - ARC_INNER);
                    grid.set(x, y, !left ? focusOnArc(status, share, in, x, y)
                        : reserve > 0.0F && Math.abs(share - reserve) * ARC_LENGTH < 0.55F ? GateArt.PAPER
                        : energyColor(status, share, in, ARC_LENGTH));
                } else if (beyond < ARC_EDGE && distance <= ARC_OUTER + ARC_EDGE) {
                    boolean gold = !left && beyond <= 0.0F && distance > ARC_OUTER && covers(status.golden(), share);
                    grid.set(x, y, gold ? GateArt.GOLD : OUTLINE);
                } else if (!left && status.isFull() && !status.calm() && beyond < 1.0F && distance > ARC_OUTER) {
                    grid.set(x, y, (distance < ARC_OUTER + 2.0F ? 0x77 : 0x33) << 24 | NEXT_BASE & 0xFFFFFF);
                }
            }
        }
    }

    private static int focusOnArc(EnergyStatus status, float share, float in, int x, int y) {
        int color = focusColor(status, share, in, x, y);
        for (float mark : status.blows().marks()) {
            float apart = Math.abs(share - mark) * ARC_LENGTH;
            if (apart < 0.55F) {
                return GateArt.CORD_LIGHT;
            }
            if (apart < 1.5F && status.blows().parts() > 1) {
                color = GateArt.CORD_DARK;
            }
        }
        return color;
    }

    private static float arcCenter(boolean left) {
        return ARCS_WIDTH / 2.0F + (left ? LEFT_NEARER : 0.0F);
    }

    /** How far up its arc a pixel lies: 0 is the lower end, 1 the upper one, outside of that it is not on the arc. */
    private static float arcShare(Spot spot, boolean left) {
        float outwards = left ? -spot.dx() : spot.dx();
        return outwards <= 0.0F ? -1.0F : ((float) Math.atan2(-spot.dy(), outwards) / FULL_TURN + ARC / 2.0F) / ARC;
    }

    /** The pixel at a place of an arc, at this distance from its center. */
    private static int[] onArc(float share, boolean left, float distance) {
        double angle = (share - 0.5) * ARC * FULL_TURN;
        return new int[] {
            (int) Math.floor(arcCenter(left) + (left ? -1 : 1) * Math.cos(angle) * distance),
            (int) Math.floor(ARCS_HEIGHT / 2.0F - Math.sin(angle) * distance)};
    }

    /** Tunes where the three points of an activated Focus stand beside the right arc, and how long they are. */
    private static final int[] POINT_ROWS = {-11, 0, 11};
    private static final int POINT_LENGTH = 6;

    /** Three arrow heads inside the right arc that show at the enemy. They come out of the arc at the press and then stand still. */
    private static void points(PixelGrid grid, EnergyStatus status) {
        int length = Math.max(2, Math.min(POINT_LENGTH, 2 + (int) (status.press().armed() * 40.0F)));
        for (int row : POINT_ROWS) {
            int y = ARCS_HEIGHT / 2 + row;
            // The arc bends away from the middle row.
            int foot = ARCS_WIDTH / 2 + (int) Math.sqrt(ARC_INNER * ARC_INNER - row * row) - 2;
            for (int out = 0; out < length; out++) {
                int half = (length - 1 - out) / 2;
                for (int dy = -half - 1; dy <= half + 1; dy++) {
                    grid.set(foot - out, y + dy, Math.abs(dy) > half ? OUTLINE : out < length / 2 ? GateArt.ICE : GateArt.WHITE);
                }
            }
            grid.set(foot - length, y, OUTLINE);
        }
    }

    /** What stands at the upper end of an arc at each step; the lower end has the same upside down. Energy: a horn, a crystal, one in gold. */
    private static final String[][] LEFT_ENDS = {
        {},
        {"......o", ".....ol", "...ookl", "..okklo", ".okjjo.", ".oooo.."},
        {"......oo", "....ooxo", "...oxwwo", "..oxwvo.", ".oowvyo.", ".oyvyo..", "..ooo..."},
        {"......oo", ".....oxo", "...ooxwo", "..oxwvo.", ".owwvyo.", "oofgggo.", "oghhho..", ".oooo..."}};
    /** Style, drawn for the left side: a bone, a bone in the red thread, gold with a red stone. */
    private static final String[][] RIGHT_ENDS = {
        {},
        {"......o", ".....ob", "...oobb", "..obbbo", ".obcco.", ".oooo.."},
        {"......o", ".....ob", "...oobb", "..obbbo", ".otrro.", ".osso..", "..oo..."},
        {"......oo", ".....ofo", "...ooggo", "..ofggo.", ".ogtrho.", "oogrsho.", ".ohhho..", "..ooo..."}};

    private static void ends(PixelGrid grid, boolean left, String[][] drawings, Growth.Rung rung, boolean calm) {
        String[] end = drawings[rung.shown(calm)];
        if (end.length == 0) {
            return;
        }
        int[] upper = onArc(1.0F, left, ARC_RADIUS);
        int[] lower = onArc(0.0F, left, ARC_RADIUS);
        int width = end[0].length();
        int beside = left ? -3 : 4 - width;
        Stamp.draw(grid::fill, upper[0] + beside, upper[1] - end.length + 3, !left, rung.light(calm), end);
        Stamp.hanging(grid::fill, lower[0] + beside, lower[1] - 2, !left, rung.light(calm), end);
    }

    // =====================================================================
    // The energy burns outwards
    // =====================================================================

    /** How much of a tongue is left at a place round a ring, by how it lies there and how far along the band: 0 to 1. */
    @FunctionalInterface
    private interface Burns {
        float at(Spot spot, float along, float length, EnergyStatus status);
    }

    /** Tongues that stand on a ring and point away from its middle. */
    private static void burnOutwards(PixelGrid grid, EnergyStatus status, float from, Burns burns) {
        float heat = status.effort();
        float length = from * FULL_TURN;
        for (int y = -MARGIN; y < RING_SIZE + MARGIN; y++) {
            // On the right it ends before the hotbar's side: there are the hearts.
            for (int x = -MARGIN; x < RING_SIZE + CeHudLayout.GAP; x++) {
                Spot spot = Spot.of(x, y, RING_CENTER, RING_CENTER);
                float out = spot.distance() - from;
                if (out >= 0.0F) {
                    float along = spot.turn() * length;
                    lick(grid, x, y, out, EnergyFire.tongue(along, moves(status), heat) * burns.at(spot, along, length, status), status);
                }
            }
        }
    }

    /** The bowl's fire breaks out over the upper half of its ring only, and most in the middle. */
    private static float overTheBowl(Spot spot, float along, float length, EnergyStatus status) {
        return spot.dy() > 0.0F ? 0.0F : 1.2F * Math.min(1.0F, -spot.dy() / 12.0F) * Math.max(0.3F, 1.0F - Math.abs(spot.dx()) / 26.0F);
    }

    /** A band burns along its fill; the last pixels stay calm, because the end is the amount. */
    private static float alongTheRing(Spot spot, float along, float length, EnergyStatus status) {
        float level = status.flow().level();
        return along < 1.0F ? 0.0F : 0.85F * (level >= 1.0F ? 1.0F : upToTheEnd(level * length - along));
    }

    private static void burnBesideTheArc(PixelGrid grid, EnergyStatus status) {
        for (int y = -MARGIN; y < ARCS_HEIGHT + MARGIN; y++) {
            for (int x = -MARGIN; x < ARCS_WIDTH / 2; x++) {
                Spot spot = Spot.of(x, y, arcCenter(true), ARCS_HEIGHT / 2.0F);
                float share = arcShare(spot, true);
                float out = spot.distance() - ARC_OUTER + 0.6F;
                if (share >= 0.0F && out >= 0.0F) {
                    float along = share * ARC_LENGTH;
                    lick(grid, x, y, out, 0.95F * EnergyFire.tongue(along, moves(status), status.effort())
                        * upToTheEnd(status.flow().level() * ARC_LENGTH - along), status);
                }
            }
        }
    }

    private static float upToTheEnd(float left) {
        return Math.max(0.0F, Math.min(1.0F, (left - 2.0F) / 5.0F));
    }

    private static float moves(EnergyStatus status) {
        return status.calm() ? 0.0F : status.seconds();
    }

    private static void lick(PixelGrid grid, int x, int y, float out, float tall, EnergyStatus status) {
        float height = status.calm() ? tall * 0.5F : tall;
        if (out < height) {
            grid.set(x, y, EnergyFire.tongueColor(out / height, status.effort()));
        }
    }

    // =====================================================================
    // What the looks share
    // =====================================================================

    /** Where the paper charm stands, 0 to 1, or -1 for no charm; by the same rule as on a bar. */
    private static float reserveShare(EnergyStatus status) {
        return CeHudLayout.reserveMarkColumn(status.reserve(), status.capacity(), 2) > 0 ? status.reserve() / status.capacity() : -1.0F;
    }

    /**
     * The Focus at one place of its band in the colors of the gates' bars.
     *
     * @param at 0 to 1 from the empty end
     * @param in 0 at the outer edge of the band to 1 at the inner one
     */
    private static int focusColor(EnergyStatus status, float at, float in, int x, int y) {
        if (!status.isFull() && at >= status.focus()) {
            return at < status.motion().spentUpTo() ? spentColor(status)
                : covers(status.missing(), at) ? in < 0.25F || in > 0.75F ? GateArt.PAPER : GateArt.GREY
                : in < 0.24F ? TRACK_RIM : GateArt.TRACK;
        }
        FocusBlows blows = status.blows();
        int part = Math.min(blows.parts() - 1, (int) (at * blows.parts()));
        if (part >= blows.ready()) {
            return in < 0.24F ? GateArt.FOCUS_BLUE : Math.floorMod(x + y, 4) < 2 ? HATCH_DARK : HATCH_LIGHT;
        }
        if (part == blows.ready() - 1) {
            return in < 0.24F ? GateArt.ICE : in < 0.55F ? NEXT_LIGHT : in < 0.8F ? NEXT_BASE : NEXT_DARK;
        }
        return in < 0.24F ? GateArt.FOCUS_LIGHT : in < 0.8F ? GateArt.FOCUS_BLUE : READY_DARK;
    }

    /** White for a moment, then it melts into the empty band. Without flashes it only fades from blue. */
    private static int spentColor(EnergyStatus status) {
        float fading = status.motion().fading();
        if (status.calm()) {
            return PixelGrid.mix(GateArt.FOCUS_BLUE, GateArt.TRACK, 0.4F + 0.6F * fading);
        }
        return status.motion().flash() ? GateArt.WHITE : PixelGrid.mix(GateArt.ICE, GateArt.TRACK, fading);
    }

    /** The cursed energy at one place of its band, with its streaks of heat. */
    private static int energyColor(EnergyStatus status, float at, float in, float length) {
        int full = in < 0.28F ? GateArt.ENERGY_LIGHT : in < 0.75F ? GateArt.ENERGY_BASE : GateArt.ENERGY_DEEP;
        if (EnergyFire.isStreak(at * length, in * 4.0F, moves(status), status.effort())) {
            full = PixelGrid.mix(full, GateArt.ENERGY_BRIGHT, 0.2F + 0.4F * status.effort());
        }
        return EnergyFire.at((at - status.flow().level()) * length, (int) (in * 4.0F) * 2, full, in < 0.28F ? TRACK_RIM : GateArt.TRACK,
            length, status.flow(), status.calm());
    }

    /** The cords across a ring where a blow fires, as on a gate; 0 where there is none. */
    private static int cord(FocusBlows blows, Spot spot) {
        boolean parted = blows.parts() > 1;
        float start = spot.beside(0.0F);
        if (parted && start < 0.71F) {
            return GateArt.CORD_LIGHT;
        }
        // The start of an undivided Focus is only a dark gap: no blow fires there.
        int color = start < 1.4F ? GateArt.CORD_DARK : 0;
        for (float mark : blows.marks()) {
            float beside = spot.beside(mark);
            if (beside < 0.71F) {
                return GateArt.CORD_LIGHT;
            }
            if (parted && beside < 1.4F) {
                color = GateArt.CORD_DARK;
            }
        }
        return color;
    }

    /** The metal of a ring, lit from above. */
    private static int metal(Spot spot, EnergyStatus status) {
        float slope = Math.abs(spot.dx()) * 0.4F;
        return GateFrame.ringMetal(status.growth(), spot.dy() < -slope ? 2 : spot.dy() > slope ? 0 : 1, spot.turn(), status.calm());
    }

    /** The light round the ring of a full Focus. */
    private static void glow(PixelGrid grid, float edge, EnergyStatus status) {
        if (!status.isFull() || status.calm()) {
            return;
        }
        for (int y = -MARGIN; y < RING_SIZE + MARGIN; y++) {
            for (int x = -MARGIN; x < RING_SIZE + MARGIN; x++) {
                float beyond = Spot.of(x, y, RING_CENTER, RING_CENTER).distance() - edge;
                if (beyond > 0.0F && beyond < 3.2F) {
                    grid.set(x, y, (beyond < 1.6F ? 0x66 : 0x26) << 24 | NEXT_BASE & 0xFFFFFF);
                }
            }
        }
    }

    private static boolean covers(FocusBlows.Share share, float at) {
        return share != null && at >= share.from() && at < share.to();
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
            float centerX = arcCenter(side < 0);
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
    static float noise(float x, float y, int kind) {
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
