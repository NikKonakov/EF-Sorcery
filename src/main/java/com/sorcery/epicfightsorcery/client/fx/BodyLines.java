package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/**
 * Speed lines round a body that flies or rushes: splinters of air that stay behind it along its way, as long as it is fast. They lie
 * round the body and not on it, so that whoever rushes and whoever he rushes at stay in sight. Plain geometry; {@link RushLines} and
 * {@link ThrownWay} say whose body it is.
 */
final class BodyLines {

    /** Slower than this, in blocks a second, a body leaves none. A sprint is 5.6. */
    static final double FAST = 7.0;
    /** The speed is measured over this many seconds: the game moves a body in ticks. */
    private static final double OVER = 0.10;
    /** Farther than this between two pictures nobody runs: he was moved. */
    private static final double MOVED = 2.5;
    private static final double STAYS = 0.15;
    /** Seconds of his way a line is long, and how long it is at most in blocks. */
    private static final double SECONDS_LONG = 0.18;
    private static final double LONGEST = 3.4;
    private static final double WIDE = 0.065;
    /** A line at this speed is always long and thin: a broad style has only so much of its breadth in it. */
    private static final double BREADTH = 0.45;
    /** The part of the lines that is seen in one picture: they come and go. */
    private static final double SEEN = 0.72;

    private record Was(Vec3 middle, double at) {}

    private final AirLook look;
    private final double halfWide;
    private final double halfHigh;
    private final Deque<Was> way = new ArrayDeque<>();
    @Nullable private Vec3 head;
    private Vec3 goes = Vec3.ZERO;
    private double speed;
    private double lastFast = Double.NEGATIVE_INFINITY;

    /** @param wide of the body in blocks */
    BodyLines(AirLook look, double wide, double high) {
        this.look = look;
        this.halfWide = wide / 2.0;
        this.halfHigh = high / 2.0;
    }

    /** The middle of the body is here now. */
    void goesOn(Vec3 middle, double seconds) {
        if (!way.isEmpty() && way.getFirst().middle().distanceTo(middle) > MOVED) {
            way.clear();
        }
        way.addFirst(new Was(middle, seconds));
        while (way.size() > 2 && way.getLast().at() < seconds - OVER) {
            way.removeLast();
        }
        double passed = seconds - way.getLast().at();
        if (passed < OVER / 2.0) {
            return;
        }
        Vec3 now = middle.subtract(way.getLast().middle()).scale(1.0 / passed);
        if (now.length() >= FAST) {
            head = middle;
            goes = now.normalize();
            speed = now.length();
            lastFast = seconds;
        }
    }

    /** Was he fast at all until now? */
    boolean hasBeenFast() {
        return head != null;
    }

    boolean isSeen(double seconds) {
        return head != null && seconds - lastFast < STAYS;
    }

    /** The lines of this picture, from outside. */
    List<Splinter> lines(double seconds) {
        List<Splinter> lines = new ArrayList<>();
        if (!isSeen(seconds)) {
            return lines;
        }
        double left = left(seconds);
        int picture = Splinter.picture(seconds);
        for (int line = 0; line < look.lines; line++) {
            if (Splinter.chance(picture, line) > SEEN) {
                continue;
            }
            double angle = 2.0 * Math.PI * (line + 0.7 * Splinter.chance(picture, line + 20)) / look.lines;
            double out = 1.05 + 0.45 * Splinter.chance(picture, line + 40);
            Vec3 aside = across().scale(Math.cos(angle) * halfWide * out * 1.25).add(above().scale(Math.sin(angle) * halfHigh * out * 0.92));
            double length = Math.min(LONGEST, speed * SECONDS_LONG) * (0.55 + 0.45 * Splinter.chance(picture, line + 60));
            // It lets go of him at the front first.
            Vec3 from = head.add(aside).subtract(goes.scale(0.05 + 0.5 * Splinter.chance(picture, line + 80) + length * (1.0 - left)));
            lines.add(new Splinter(from, from.subtract(goes.scale(length * left)), wide() * (0.5 + 0.5 * left), false));
        }
        return lines;
    }

    /** The same out of his own eyes: they come towards him at the edge of the view, and its middle stays free. */
    List<Splinter> lines(double seconds, Vec3 eyes) {
        List<Splinter> lines = new ArrayList<>();
        if (!isSeen(seconds)) {
            return lines;
        }
        double left = left(seconds);
        int picture = Splinter.picture(seconds);
        for (int line = 0; line < look.lines; line++) {
            if (Splinter.chance(picture, line) > SEEN) {
                continue;
            }
            double angle = 2.0 * Math.PI * (line + 0.7 * Splinter.chance(picture, line + 20)) / look.lines;
            double out = 1.15 + 0.35 * Splinter.chance(picture, line + 40);
            Vec3 aside = across().scale(Math.cos(angle) * out * 1.3).add(above().scale(Math.sin(angle) * out));
            double ahead = 2.6 + 1.2 * Splinter.chance(picture, line + 80);
            Vec3 from = eyes.add(aside).add(goes.scale(ahead));
            lines.add(new Splinter(from.subtract(goes.scale(1.7 * left)), from, wide() * 0.55 * (0.4 + 0.6 * left), false));
        }
        return lines;
    }

    private double wide() {
        return WIDE * Math.pow(look.wide, BREADTH);
    }

    private double left(double seconds) {
        return 1.0 - Math.clamp(Splinter.stepped(seconds - lastFast) / STAYS, 0.0, 0.9);
    }

    private Vec3 across() {
        Vec3 across = goes.cross(new Vec3(0.0, 1.0, 0.0));
        return across.length() < 0.2 ? new Vec3(1.0, 0.0, 0.0) : across.normalize();
    }

    private Vec3 above() {
        return across().cross(goes);
    }
}
