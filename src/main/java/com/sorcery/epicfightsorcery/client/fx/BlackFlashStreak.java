package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * The way the fist or the foot of a Black Flash came, black in a glowing edge. It hangs in the air for as long as the two are held, and
 * then it breaks from its old end on. Of the blow itself the camera behind the fighter sees little; this comes from behind him too.
 */
final class BlackFlashStreak implements DrawnEffect {

    private static final double BREAKS_FOR = 0.45;
    /** Without a freeze it hangs this long, in seconds. */
    private static final float HANGS = 0.4F;
    private static final double WIDE = 0.14;
    /** It is that wide for a quarter of a second, and then only so much of it: a thick one that stands looks like a third leg. */
    private static final double STANDS_THIN = 0.4;
    /** Whoever is struck and looks out of his own eyes has it before his face. */
    private static final double CLOSE = 1.4;
    private static final int CLOTS = 10;

    /** From the place of the blow back to where the limb came from. */
    private final List<Vec3> way;
    private final double hold;
    private final double wide;
    private final double[] turned = new double[CLOTS];
    private final Vec3[] aside = new Vec3[CLOTS];

    /** @param way at least two places */
    BlackFlashStreak(List<Vec3> way, float hold) {
        this.way = List.copyOf(way);
        this.wide = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(way.getFirst()) < CLOSE ? WIDE * 0.5 : WIDE;
        this.hold = hold > 0.0F ? hold : HANGS;
        RandomSource random = RandomSource.create();
        for (int i = 0; i < CLOTS; i++) {
            turned[i] = random.nextDouble() * 6.0;
            aside[i] = Lightning.anywhere(random).scale(0.10 + 0.14 * random.nextDouble());
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double breaks = Math.max(0.0, seconds - hold) / BREAKS_FOR;
        if (breaks >= 1.0) {
            return false;
        }
        List<Vec3> left = new ArrayList<>(way.subList(0, Math.max(2, (int) Math.ceil(way.size() * (1.0 - breaks)))));
        Lightning.blazing(brush, left, wide * (STANDS_THIN + (1.0 - STANDS_THIN) * Math.max(0.0, 1.0 - seconds / 0.25)) * (1.0 - 0.6 * breaks));
        RandomSource random = Lightning.now(seconds, 5);
        for (int i = 0; i < Lightning.fewer(3) && breaks <= 0.0; i++) {
            Vec3 from = way.get(random.nextInt(way.size()));
            Lightning.draw(brush, Lightning.path(from, from.add(Lightning.anywhere(random).scale(0.45)), 0.10, random), 0.05, true);
        }
        for (int i = 0; i < CLOTS; i++) {
            double fallen = Math.max(0.0, seconds - hold);
            Vec3 place = way.get(i * way.size() / CLOTS).add(aside[i]).add(0.0, -3.0 * fallen * fallen, 0.0);
            Lightning.clot(brush, place, (0.045 + 0.025 * (i % 3)) * (1.0 - breaks), new Quaternionf().rotationXYZ((float) turned[i], (float) (turned[i] + fallen * 4.0), 0.0F));
        }
        return true;
    }
}
