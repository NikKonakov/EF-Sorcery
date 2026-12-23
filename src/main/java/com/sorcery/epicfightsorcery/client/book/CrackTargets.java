package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.End;
import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.Strike;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;

/**
 * Chooses what the black lightning strikes: a tab, the eye in the arch, a beam of the frame, a
 * corner, the book in the title, another step.
 * <p>
 * The places are asked from the parts themselves and not written down here, and they are measured
 * from the window's corner, so they are right wherever the window stands and at every GUI scale. A
 * part that was struck then has rest until half of the others had their turn.
 */
final class CrackTargets {

    /** Tunes how often a lightning strikes two parts: it forks, or it jumps on from a step to another part. The rest strikes one. */
    private static final double FORKS = 0.30;
    private static final double JUMPS_ON = 0.25;
    /** Tunes how far away a step must be to be struck: a lightning to the step beside it is too short to be seen well. It may still jump on from there. */
    private static final int NEAR = 70;

    /** All parts, by their place in the list of parts: the one struck last stands at the end. */
    private final List<Integer> rested = new ArrayList<>();

    /**
     * @param x        the steps' places in the window
     * @param y        the same
     * @param nameless which of them is the "???" step, where the lightning breaks out
     */
    Strike next(int[] x, int[] y, int nameless, Random random) {
        List<End> steps = new ArrayList<>();
        for (int i = 0; i < x.length; i++) {
            if (i != nameless) {
                steps.add(new End(x[i], y[i], true));
            }
        }
        List<End> parts = parts(random);
        steps.stream().filter(step -> Math.hypot(step.x() - x[nameless], step.y() - y[nameless]) > NEAR).forEach(parts::add);

        End target = parts.get(this.draw(parts.size(), random));
        double kind = random.nextDouble();
        End first = target;
        End second = null;
        boolean onwards = false;
        if (kind < FORKS) {
            second = parts.get(this.draw(parts.size(), random));
        } else if (kind < FORKS + JUMPS_ON && !target.step() && !steps.isEmpty()) {
            first = steps.get(random.nextInt(steps.size()));
            second = target;
            onwards = true;
        }
        return new Strike(random.nextLong(), x[nameless], y[nameless], first, second, onwards);
    }

    /** One of the parts that were left alone the longest. It then goes to the end of the row. */
    private int draw(int parts, Random random) {
        if (this.rested.size() != parts) { // the first lightning, or the diagram has other steps than before
            this.rested.clear();
            for (int part = 0; part < parts; part++) {
                this.rested.add(part);
            }
            Collections.shuffle(this.rested, random);
        }
        Integer part = this.rested.remove(random.nextInt(parts / 2));
        this.rested.add(part);
        return part;
    }

    /** The parts of the window, always in the same order. On a beam the place is another one each time. */
    static List<End> parts(Random random) {
        List<End> parts = new ArrayList<>();
        // The tabs, near their foot, under the picture. The torn fifth one floats, so there it is the beam below.
        int tabFoot = WindowArea.PAGE_Y + BookTabButton.TOP + BookTabButton.HEIGHT - 5;
        for (int place = 0; place <= BookTab.COUNT; place++) {
            parts.add(new End(WindowArea.PAGE_X + BookTabButton.leftOf(place) + BookTabButton.WIDTH / 2, tabFoot, false));
        }
        parts.add(new End(BookWindow.EYE_X + BookWindow.EYE_WIDTH / 2, BookWindow.EYE_Y + BookWindow.EYE_HEIGHT / 2, false));
        parts.add(new End(WindowArea.PAGE_X + SorceryBookScreen.BOOK_ICON_X + BookIcon.SIZE / 2,
                WindowArea.PAGE_Y + SorceryBookScreen.BOOK_ICON_Y + BookIcon.SIZE / 2, false));
        // The two sides, each in an upper and a lower half, and the foot to the left and to the right.
        int quarter = Backdrop.HEIGHT / 4;
        for (int side : new int[] {WindowArea.LEFT, WindowArea.RIGHT}) {
            parts.add(new End(side, WindowArea.PAGE_Y + 20 + random.nextInt(quarter), false));
            parts.add(new End(side, WindowArea.PAGE_Y + 2 * quarter + random.nextInt(quarter), false));
            parts.add(new End(side, WindowArea.BOTTOM, false)); // the corner
        }
        parts.add(new End(WindowArea.WIDTH / 2, WindowArea.BOTTOM, false)); // the paper charm
        parts.add(new End(WindowArea.WIDTH / 2 + 30 + random.nextInt(100), WindowArea.BOTTOM, false));
        return parts;
    }
}
