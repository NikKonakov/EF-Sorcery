package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Lines in the floor as a Black Flash tears them: black, with red light in them for the first second. Then they close. */
final class FloorSplit {

    /** Over the pieces of a floor that is broken too. */
    static final double OVER_THE_FLOOR = 0.05;
    private static final double STAYS = 2.2;
    private static final double GLOWS_FOR = 1.0;
    private static final Vec3 ABOVE = new Vec3(0.0, 0.012, 0.0);

    /** @param end how wide it is where it ends, as a share of its beginning */
    private record Line(Vec3 from, Vec3 to, double born, double wide, double end) {}

    private final List<Line> lines = new ArrayList<>();

    void splits(Vec3 from, Vec3 to, double born, double wide, double end) {
        lines.add(new Line(from, to, born, wide, end));
    }

    void draw(Brush brush, double seconds) {
        for (Line line : lines) {
            double age = seconds - line.born();
            double there = Math.min(1.0, (STAYS - age) / 0.5);
            if (age < 0.0 || there <= 0.0) {
                continue;
            }
            double wide = line.wide() * there * Math.min(1.0, 0.4 + age * 12.0);
            if (age < GLOWS_FOR) {
                double glows = 1.0 + 1.6 * (1.0 - age / GLOWS_FOR);
                brush.lineOnTheFloor(line.from(), line.to(), wide * glows, wide * glows * line.end(), EffectColors.BLACK_FLASH.at(age < 0.25 ? 3 : 2));
            }
            brush.lineOnTheFloor(line.from().add(ABOVE), line.to().add(ABOVE), wide, wide * line.end(), EffectColors.BLACK_FLASH.at(0));
        }
    }
}
