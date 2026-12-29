package com.sorcery.epicfightsorcery.client.fx;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Says when somebody leaves the floor and when he comes down again. It looks at how high he stands over the floor: whether a body that is
 * not the own player is on the ground reaches a client late or, for one that is thrown, not at all.
 */
final class Landing {

    /** Blocks over the floor from which he is in the air, and up to which he stands. The step of a stair is no jump. */
    private static final double IN_THE_AIR = 0.35;
    private static final double STANDS = 0.07;
    private static final double LOOKS_DOWN = 4.0;

    /** What has happened since the last picture. */
    enum Now { NOTHING, TOOK_OFF, CAME_DOWN }

    private boolean inTheAir;

    Now at(double overTheFloor) {
        if (!inTheAir && overTheFloor > IN_THE_AIR) {
            inTheAir = true;
            return Now.TOOK_OFF;
        }
        if (inTheAir && overTheFloor < STANDS) {
            inTheAir = false;
            return Now.CAME_DOWN;
        }
        return Now.NOTHING;
    }

    boolean isInTheAir() {
        return inTheAir;
    }

    /** Blocks between his feet and the floor; many when there is none below him. */
    static double overTheFloor(Entity somebody, Vec3 feet) {
        return overTheFloor(somebody.level(), feet);
    }

    static double overTheFloor(Level level, Vec3 feet) {
        BlockHitResult floor = level.clip(new ClipContext(feet.add(0.0, 0.3, 0.0), feet.add(0.0, -LOOKS_DOWN, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return floor.getType() == HitResult.Type.MISS ? LOOKS_DOWN : Math.max(0.0, feet.y - floor.getLocation().y);
    }
}
