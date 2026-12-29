package com.sorcery.epicfightsorcery.client.fx;

import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Whoever a special throws: speed lines in the attacker's colour as long as he flies fast, and dust where he strikes the floor. One who
 * died of the blow flies too, so this does not ask whether he is alive.
 */
final class ThrownWay implements DrawnEffect {

    private static final float LASTS_LONGEST = 2.5F;
    /** One who does not get fast in this time was too heavy to throw. */
    private static final float GETS_FAST = 0.5F;
    /** The dust where he comes down, in blocks, beside half of his own width. */
    private static final double DUST = 0.55;

    private final ClientLevel level;
    private final LivingEntity target;
    private final AirLook look;
    private final BodyLines lines;
    private final Landing landing = new Landing();
    private final float later;
    private final int seed;
    private boolean lies;

    /** @param later seconds until he tears off */
    static void of(ClientLevel level, @Nullable Entity attacker, @Nullable LivingEntity target, float later, int seed) {
        if (target != null && attacker != null && EffectSwitches.THROWN_WAY.isOn()) {
            DrawnEffects.start(new ThrownWay(level, target, AirLook.of(attacker), later, seed), 0.0F);
        }
    }

    private ThrownWay(ClientLevel level, LivingEntity target, AirLook look, float later, int seed) {
        this.level = level;
        this.target = target;
        this.look = look;
        this.lines = new BodyLines(look, target.getBbWidth(), target.getBbHeight());
        this.later = later;
        this.seed = seed;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (target.isRemoved() || target.level() != level || seconds > later + LASTS_LONGEST) {
            return false;
        }
        if (seconds < later) {
            return true;
        }
        Vec3 feet = target.getPosition(partialTick);
        if (!lies) {
            lines.goesOn(feet.add(0.0, target.getBbHeight() / 2.0, 0.0), seconds);
            lies = landing.at(Landing.overTheFloor(target, feet)) == Landing.Now.CAME_DOWN;
            if (lies) {
                double reach = DUST + target.getBbWidth() / 2.0;
                PressedRing.at(level, feet, reach, seed);
                FlyingStones.fly(level, feet.add(0.0, -0.2, 0.0), reach, seed);
            }
        }
        // Out of his own eyes he would sit in the middle of them.
        if (!LimbPlace.isHisOwnView(target)) {
            lines.lines(seconds).forEach(line -> line.draw(brush, look.colors()));
        }
        boolean stillFlies = !lies && (lines.hasBeenFast() || seconds < later + GETS_FAST);
        return stillFlies || lines.isSeen(seconds);
    }
}
