package com.sorcery.epicfightsorcery.client.fx;

import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A special that leaps: dust where he pushes off, and more of it where he comes down, with stones of the floor. */
final class LeapDust implements DrawnEffect {

    private static final float WAITS_LONGEST = 3.0F;
    /** Some moves leave the floor just before their blow begins. */
    private static final float PUSHED_OFF_JUST_NOW = 0.15F;
    private static final double PUSHES_OFF = 0.65;
    private static final double STONES = 0.7;

    private final ClientLevel level;
    private final Entity player;
    private final double reach;
    private final int seed;
    private final Landing landing = new Landing();
    private Vec3 stood;

    /** @param reach how far the dust goes where he comes down; 0 for a move that does not leap */
    static void at(ClientLevel level, @Nullable Entity player, double reach, int seed) {
        if (reach > 0.0 && player != null && EffectSwitches.LEAP_DUST.isOn()) {
            DrawnEffects.start(new LeapDust(level, player, reach, seed), 0.0F);
        }
    }

    private LeapDust(ClientLevel level, Entity player, double reach, int seed) {
        this.level = level;
        this.player = player;
        this.reach = reach;
        this.seed = seed;
        this.stood = player.position();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player) || seconds > WAITS_LONGEST) {
            return false;
        }
        Vec3 feet = player.getPosition(partialTick);
        double over = Landing.overTheFloor(player, feet);
        switch (landing.at(over)) {
            case TOOK_OFF -> {
                if (seconds > PUSHED_OFF_JUST_NOW || over < 1.0) {
                    PressedRing.at(level, new Vec3(stood.x, feet.y - over, stood.z), reach * PUSHES_OFF, seed);
                }
            }
            case CAME_DOWN -> {
                PressedRing.at(level, feet, reach, seed + 1);
                FlyingStones.fly(level, feet.add(0.0, -0.2, 0.0), reach * STONES, seed);
                return false;
            }
            case NOTHING -> {
                if (!landing.isInTheAir()) {
                    stood = feet;
                }
            }
        }
        return true;
    }
}
