package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * An Implosion: rings of cursed energy close from the edge of its reach round one place on the floor, a streak runs there from everybody it meets, and
 * small blocks burst up where they meet. It is the picture of an Outburst ({@link SlabRing}) the other way round, and stays below the knee like that one.
 */
final class PulledTogether implements DrawnEffect {

    private static final double RING_LASTS = 0.30;
    /** The second ring follows the first after so many seconds. */
    private static final double RING_FOLLOWS = 0.09;
    private static final double STREAK_LASTS = 0.24;
    /** The part of its way a streak is long. */
    private static final double STREAK = 0.45;
    private static final double STREAK_HIGH = 0.35;
    private static final double CRACKS_LAST = 0.9;
    private static final double CRACKS_WIDE = 0.8;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    private final Vec3 heap;
    private final double reach;
    private final List<Vec3> from = new ArrayList<>();
    private final Scatter bursts;

    /** @param heap where they are pulled to, at the height of the floor @param met whom it meets */
    static void at(ClientLevel level, Vec3 heap, double reach, List<Integer> met, int seed) {
        if (EffectSwitches.OUTBURST.isOn()) {
            DrawnEffects.start(new PulledTogether(level, heap, reach, met, RandomSource.create(seed)), 0.0F);
        }
    }

    private PulledTogether(ClientLevel level, Vec3 heap, double reach, List<Integer> met, RandomSource random) {
        this.heap = heap;
        this.reach = reach;
        for (int id : met) {
            Entity other = level.getEntity(id);
            if (other != null) {
                from.add(other.position().add(0.0, STREAK_HIGH, 0.0));
            }
        }
        bursts = Scatter.of(heap.add(0.0, 0.1, 0.0), heap.y, UP, 22, 4.5, 0.10, 0.6, EffectColors.CURSED_ENERGY, random);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        Vec3 low = heap.add(0.0, 0.10, 0.0);
        brush.energyRing(low, UP, seconds / RING_LASTS, reach, 0.3, 0.30);
        brush.energyRing(low, UP, (seconds - RING_FOLLOWS) / RING_LASTS, reach * 0.7, 0.2, 0.20);
        double way = seconds / STREAK_LASTS;
        if (way < 1.0) {
            Vec3 to = heap.add(0.0, STREAK_HIGH, 0.0);
            // Thin at the end that hangs behind: so it is seen which way it runs.
            from.forEach(start -> brush.bar(start.lerp(to, Math.max(0.0, way - STREAK)), start.lerp(to, way), 0.02, 0.10, EffectColors.CURSED_ENERGY, 1));
        }
        double since = seconds - STREAK_LASTS;
        if (since >= 0.0 && since < CRACKS_LAST) {
            brush.onTheFloor(EffectSheet.cracks(since < 0.3), heap.add(0.0, 0.02, 0.0),
                EffectSheet.CRACKS_BLOCKS * CRACKS_WIDE * Math.min(1.0, (CRACKS_LAST - since) / 0.25));
        }
        return bursts.draw(brush, since) || since < CRACKS_LAST;
    }
}
