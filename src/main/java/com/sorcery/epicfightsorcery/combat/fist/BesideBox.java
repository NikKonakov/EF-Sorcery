package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A second box for a fist that is drawn along one side of the body: it stands in front of the fighter, turns with him, and goes from his line of sight to the
 * left, so far that somebody whose middle is that many blocks beside the line is met. How far is a setting, asked anew each time like the size of a {@link BlowBox}.
 */
public final class BesideBox extends JointColliderPair {
    /** Epic Fight draws a body a little smaller than its own blocks. */
    private static final double BLOCKS_OF_THE_BODY = 0.9375;
    /** Half as wide as a zombie or a player: the box has to touch him, not to reach his middle. */
    private static final double HALF_A_BODY = 0.3;
    /** Switched off it is as good as gone, in the ground under his feet. */
    private static final Collider NOBODY = new MultiOBBCollider(3, 0.01, 0.01, 0.01, 0.0, -2.0, 0.0);

    private final Vec3 half;
    private final Vec3 middle;
    private final DoubleSupplier beside;
    /** The last sizes asked for, as wide as the setting says and as wide as the size of all boxes makes it. The server and the client ask on threads of their own, so each is replaced as a whole. */
    private volatile Sized drawn = new Sized(0.0, NOBODY);
    private volatile Sized last = this.drawn;

    /**
     * @param root   the joint at the root: there a box stands upright and turns with him
     * @param half   half its height and depth; the width comes from the setting
     * @param middle how high and, below zero, how far ahead it is
     * @param beside blocks from his line of sight to somebody's middle; 0 = no such box
     */
    public BesideBox(Joint root, Vec3 half, Vec3 middle, DoubleSupplier beside) {
        super(root, NOBODY);
        this.half = half;
        this.middle = middle;
        this.beside = beside;
    }

    @Override
    public Collider getSecond() {
        double times = SorceryConfig.STYLE.hitBoxTimes.get();
        double wide = widthFor(this.beside.getAsDouble());
        if (times == 1.0) {
            Sized now = this.sized(this.drawn, wide);
            this.drawn = now;
            return now.box();
        }
        Sized now = this.sized(this.last, wide * times);
        this.last = now;
        return now.box();
    }

    private Sized sized(Sized before, double wide) {
        // To the right is above zero.
        return before.wide() == wide ? before
            : new Sized(wide, wide > 0.0 ? new EnemiesOnly(wide / 2.0, this.half.y, this.half.z, -wide / 2.0, this.middle.y, this.middle.z) : NOBODY);
    }

    /** How wide the box is, in the blocks of the body, so that it touches somebody whose middle is so far beside the line. Public for its test. */
    public static double widthFor(double beside) {
        return Math.max(0.0, beside - HALF_A_BODY) / BLOCKS_OF_THE_BODY;
    }

    private record Sized(double wide, Collider box) {}

    /** The fist itself passes beside this box, so it leaves a pet or a villager who stands there alone. */
    private static final class EnemiesOnly extends MultiOBBCollider {
        private EnemiesOnly(double halfWidth, double halfHeight, double halfDepth, double x, double y, double z) {
            super(3, halfWidth, halfHeight, halfDepth, x, y, z);
        }

        @Override
        public List<Entity> updateAndSelectCollideEntity(LivingEntityPatch<?> patch, AttackAnimation attack, float before, float now, Joint joint, float attackSpeed) {
            return super.updateAndSelectCollideEntity(patch, attack, before, now, joint, attackSpeed).stream()
                .filter(other -> other instanceof LivingEntity living && BlowTargets.isWorthAChase(patch, living)).toList();
        }
    }
}
