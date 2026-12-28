package com.sorcery.epicfightsorcery.client;

/**
 * Where the camera over the shoulder stands, in blocks, and the same in the whole steps Epic Fight keeps
 * ({@code ClientConfig.cameraHorizontalLocation}, {@code cameraVerticalLocation}, {@code cameraZoom}): a step to the side or up
 * is a fifth of a block, a step back half a block. Only numbers here; {@link ShoulderCamera} asks.
 */
public final class ShoulderView {
    private ShoulderView() {}

    /** Blocks in one step of Epic Fight's settings. */
    public static final double BESIDE_STEP = 0.2;
    public static final double ABOVE_STEP = 0.2;
    public static final double BEHIND_STEP = 0.5;

    /** What Epic Fight's own screen lets a player set. */
    public static final double BESIDE_MAX = 2.0;
    public static final double ABOVE_MIN = -0.4;
    public static final double ABOVE_MAX = 1.0;
    public static final double BEHIND_MIN = 1.5;
    public static final double BEHIND_MAX = 5.0;

    /** Epic Fight's settings file takes 6 to 10 steps back, so from it alone a nearer camera would stand at this distance again after a restart; {@link KeptPlace} brings the nearer one back. */
    public static final double KEPT_FROM = 3.0;

    /**
     * A place for the camera.
     *
     * @param beside blocks beside the head, on the side of the shoulder
     * @param above  blocks above the eyes
     * @param behind blocks behind the head
     */
    public record Place(double beside, double above, double behind) {

        /** Whether Epic Fight's three numbers say this place, over either shoulder. */
        public boolean isAt(int besideSteps, int aboveSteps, int behindSteps) {
            return Math.abs(besideSteps) == Math.abs(ShoulderView.besideSteps(this.beside, false))
                && aboveSteps == ShoulderView.aboveSteps(this.above) && behindSteps == ShoulderView.behindSteps(this.behind);
        }
    }

    /** Fist and enemy large. */
    public static final Place CLOSE = new Place(0.6, 0.2, 2.0);
    /** The mod's own choice: a body's width beside him, a little over his eyes, three blocks behind. */
    public static final Place SHOULDER = new Place(0.6, 0.2, 3.0);
    /** For a crowd: whoever stands behind him is in the picture. */
    public static final Place HIGH = new Place(0.8, 0.6, 4.5);

    /**
     * Whether the place is the one Epic Fight starts with, a block beside the head at the height of the eyes: then nobody has
     * chosen one yet, and the camera may begin at the mod's own.
     */
    public static boolean isEpicFightsOwn(int besideSteps, int aboveSteps) {
        return Math.abs(besideSteps) == 5 && aboveSteps == 0;
    }

    /**
     * Epic Fight counts the steps sideways to the left, so the right shoulder is below zero. Never zero steps: straight behind the
     * head the crosshair lies on the head, and the number no longer says which shoulder it is.
     */
    public static int besideSteps(double blocks, boolean leftShoulder) {
        int steps = (int) Math.round(inside(blocks, BESIDE_STEP, BESIDE_MAX) / BESIDE_STEP);
        return leftShoulder ? steps : -steps;
    }

    public static double beside(int steps) {
        return Math.abs(steps) * BESIDE_STEP;
    }

    /** A camera right behind the head counts as over the right shoulder, where the next step puts it. */
    public static boolean isLeft(int besideSteps) {
        return besideSteps > 0;
    }

    public static int aboveSteps(double blocks) {
        return (int) Math.round(inside(blocks, ABOVE_MIN, ABOVE_MAX) / ABOVE_STEP);
    }

    public static double above(int steps) {
        return steps * ABOVE_STEP;
    }

    public static int behindSteps(double blocks) {
        return (int) Math.round(inside(blocks, BEHIND_MIN, BEHIND_MAX) / BEHIND_STEP);
    }

    public static double behind(int steps) {
        return steps * BEHIND_STEP;
    }

    private static double inside(double number, double min, double max) {
        return Math.max(min, Math.min(max, number));
    }
}
