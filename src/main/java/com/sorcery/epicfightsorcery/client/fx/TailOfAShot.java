package com.sorcery.epicfightsorcery.client.fx;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The violet tail of a shot that begins in the same moment: the spear of the Arrow Catch and the needles of Scatter. The message about it comes before
 * the shot itself, because the game sends new things at the end of its tick, so the tail waits for it.
 */
final class TailOfAShot implements DrawnEffect {

    static final double OF_A_SPEAR = 0.15;
    static final double OF_A_NEEDLE = 0.06;
    /** Seconds until it has to be here. It may hit somebody before that and never be seen. */
    private static final float WAITS_LONGEST = 0.5F;
    private static final float FLIES_LONGEST = 2.5F;
    private static final double HARDLY_MOVES = 0.1;

    private final ClientLevel level;
    private final int id;
    private final Vec3 from;
    private final Wake tail;
    @Nullable private Entity shot;
    private boolean arrived;

    static void at(ClientLevel level, List<Integer> shots, Vec3 from, double wide) {
        if (EffectSwitches.RICOCHET.isOn()) {
            shots.forEach(id -> DrawnEffects.start(new TailOfAShot(level, id, from, wide), 0.0F));
        }
    }

    private TailOfAShot(ClientLevel level, int id, Vec3 from, double wide) {
        this.level = level;
        this.id = id;
        this.from = from;
        this.tail = new Wake(wide);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (level != Minecraft.getInstance().level) {
            return false;
        }
        if (shot == null) {
            shot = level.getEntity(id);
            if (shot == null) {
                return seconds < WAITS_LONGEST;
            }
            tail.goesOn(from, seconds);
        }
        arrived |= shot.isRemoved() || seconds > FLIES_LONGEST || shot.getDeltaMovement().length() < HARDLY_MOVES;
        if (!arrived) {
            tail.goesOn(shot.getPosition(partialTick).add(0.0, shot.getBbHeight() / 2.0, 0.0), seconds);
        }
        return tail.draw(brush, seconds) | !arrived;
    }
}
