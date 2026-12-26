package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The end of the combat icon: it burns away from right to left, and every pixel of it breaks off
 * as a glowing flake that the wind carries to the right while it cools down to grey ash and thins
 * out (the author's request of 2026-12-25).
 * <p>
 * Where a flake is depends only on how far the burning has come, and not on the frames before. So
 * it looks the same at every frame rate, and running it backwards gathers the ash into the icon
 * again. A flake always stands on a whole pixel of the interface, as the icon does.
 * <p>
 * No Minecraft classes, so {@code CombatIconAshTest} checks it without a game window.
 */
final class CombatIconAsh {

    /** Tunes how much of the time passes until the last flake breaks off, and how much of that is chance. */
    private static final float LAST_START = 0.5F;
    private static final float UNEVEN = 0.38F;
    /** Tunes how long a flake flies, as a part of the whole time. The last flake is gone a little before the end. */
    private static final float SHORTEST_FLIGHT = 0.24F;
    private static final float LONGEST_FLIGHT = 1.0F - LAST_START;
    /** Tunes how long a pixel glows before it breaks off. */
    private static final float GLOWS_BEFORE = 0.07F;
    /** Tunes the wind, in GUI pixels: how far to the right and how far up the flakes get. */
    private static final int NEAREST = 20;
    private static final int FARTHEST = 72;
    private static final int HIGHEST = 17;
    /** Tunes how far a flake sways up and down on its way. */
    private static final float SWAY = 1.6F;

    /** Tunes the colors of a flake, from the moment it breaks off until it has cooled down. */
    private static final int HOT = 0xFFFFD98A;
    private static final int GLOWING = 0xFFFF7E2A;
    private static final int DYING = 0xFFA8301C;
    private static final int ASH = 0xFF77706C;
    /** The parts of the flight at which it has the second, the third and the last of them. */
    private static final float IS_GLOWING = 0.14F;
    private static final float IS_DYING = 0.34F;
    private static final float IS_ASH = 0.52F;
    /** Tunes the dark lines of the drawing: they burn less brightly, as if this part of the flight were over already. */
    private static final float DARK_COOLED = 0.26F;
    /** From here on a flake turns see-through. */
    private static final float THINS_FROM = 0.55F;

    /**
     * One pixel of the icon and its way.
     *
     * @param starts when it breaks off, as a part of the whole time
     * @param flies  how long it then flies, as a part of the whole time
     * @param right  how far the wind carries it
     * @param up     how far it rises meanwhile
     * @param sway   where in its swaying it begins
     */
    private record Flake(int x, int y, int color, float starts, float flies, float right, float up, float sway) {}

    private final List<Flake> flakes = new ArrayList<>();

    /** @param icon the whole icon as it looks when the burning begins */
    CombatIconAsh(PixelGrid icon) {
        // Always the same numbers: the icon burns the same way every time.
        Random chance = new Random(41L);
        for (int y = 0; y < icon.height(); y++) {
            for (int x = 0; x < icon.width(); x++) {
                int color = icon.at(x, y);
                if (color != 0) {
                    this.flakes.add(flake(icon, x, y, color, chance));
                }
            }
        }
    }

    private static Flake flake(PixelGrid icon, int x, int y, int color, Random chance) {
        // The side the wind blows to goes first, the top a little before the bottom: so few flakes fly over what still stands.
        float fromRight = (icon.width() - 1 - x) / (float) icon.width();
        float fromTop = y / (float) icon.height();
        float order = 0.8F * fromRight + 0.2F * fromTop;
        float starts = GLOWS_BEFORE + (LAST_START - GLOWS_BEFORE) * ((1.0F - UNEVEN) * order + UNEVEN * chance.nextFloat());
        float flies = between(SHORTEST_FLIGHT, LONGEST_FLIGHT, chance.nextFloat());
        return new Flake(x, y, color, starts, flies,
            between(NEAREST, FARTHEST, chance.nextFloat()), HIGHEST * chance.nextFloat(), chance.nextFloat());
    }

    /**
     * Draws the icon at one moment of its burning.
     *
     * @param way 0 = the whole icon, 1 = nothing is left
     */
    void draw(Canvas canvas, float way) {
        for (Flake flake : this.flakes) {
            float flown = (way - flake.starts) / flake.flies;
            if (flown < 0.0F) {
                float glow = Math.max(0.0F, 1.0F - (flake.starts - way) / GLOWS_BEFORE);
                dot(canvas, flake.x, flake.y, PixelGrid.mix(flake.color, flakeColor(0.0F, isDark(flake.color)), glow));
            } else if (flown < 1.0F) {
                // It gets going slowly and then flies with the wind.
                float speeding = flown * (0.35F + 0.65F * flown);
                double swaying = Math.sin((flake.sway + flown) * 2.0 * Math.PI) - Math.sin(flake.sway * 2.0 * Math.PI);
                dot(canvas, flake.x + Math.round(flake.right * speeding),
                    flake.y - Math.round(flake.up * speeding + SWAY * flown * (float) swaying), flakeColor(flown, isDark(flake.color)));
            }
        }
    }

    private static int flakeColor(float flown, boolean dark) {
        float cooled = dark ? DARK_COOLED + (1.0F - DARK_COOLED) * flown : flown;
        int color;
        if (cooled < IS_GLOWING) {
            color = PixelGrid.mix(HOT, GLOWING, cooled / IS_GLOWING);
        } else if (cooled < IS_DYING) {
            color = PixelGrid.mix(GLOWING, DYING, (cooled - IS_GLOWING) / (IS_DYING - IS_GLOWING));
        } else {
            color = PixelGrid.mix(DYING, ASH, Math.min(1.0F, (cooled - IS_DYING) / (IS_ASH - IS_DYING)));
        }
        float solid = Math.min(1.0F, (1.0F - flown) / (1.0F - THINS_FROM));
        return Math.round(solid * 255.0F) << 24 | color & 0xFFFFFF;
    }

    /** The outline and the marks are nearly black, the bone is light. */
    private static boolean isDark(int color) {
        return (color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF) < 0x100;
    }

    private static void dot(Canvas canvas, int x, int y, int color) {
        canvas.fill(x, y, x + 1, y + 1, color);
    }

    private static float between(float from, float to, float share) {
        return from + (to - from) * share;
    }
}
