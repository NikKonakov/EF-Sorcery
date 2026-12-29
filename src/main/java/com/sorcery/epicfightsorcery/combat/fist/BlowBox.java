package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The hit box on a limb of an ordinary blow, as large as the setting {@code style.hitBoxTimes} says at that moment: the author wants
 * to judge the sizes while he plays.
 * <p>
 * Epic Fight builds its attacks once, when the game starts, but it takes the box out of this pair anew for every question "who is in
 * it?", and for the frame that F3+B draws. So the pair answers with the box of the size that counts now. At 1 that is the box as drawn, the
 * same object as without this class.
 */
public final class BlowBox extends JointColliderPair {
    private final Shape shape;
    /** The last size asked for. The server and the client ask on threads of their own, so it is replaced as a whole. */
    private volatile Sized last;

    private BlowBox(Joint joint, Shape shape) {
        super(joint, shape.drawn());
        this.shape = shape;
        this.last = new Sized(1.0, shape.drawn());
    }

    public static BlowBox on(Joint joint, Shape shape) {
        return new BlowBox(joint, shape);
    }

    @Override
    public Collider getSecond() {
        double times = SorceryConfig.STYLE.hitBoxTimes.get();
        Sized now = this.last;
        if (now.times() != times) {
            now = new Sized(times, this.shape.sized(times));
            this.last = now;
        }
        return now.box();
    }

    private record Sized(double times, Collider box) {}

    /**
     * A box in the frame of its joint, in Epic Fight's blocks.
     *
     * @param drawn      the box at its own size
     * @param boxes      how many of them stand along the way of one tick
     * @param half       half its width, height and depth
     * @param middle     where its middle is
     * @param staysAbove its lower side stays where it is, and only the upper one moves: for a box that stands upright on the floor
     */
    public record Shape(Collider drawn, int boxes, Vec3 half, Vec3 middle, boolean staysAbove) {

        public static Shape of(int boxes, Vec3 half, Vec3 middle) {
            return new Shape(box(boxes, half, middle), boxes, half, middle, false);
        }

        /** The same for a cube round its joint that Epic Fight has already. */
        public static Shape cube(Collider drawn, int boxes, double half) {
            return new Shape(drawn, boxes, new Vec3(half, half, half), Vec3.ZERO, false);
        }

        public Shape standing() {
            return new Shape(this.drawn, this.boxes, this.half, this.middle, true);
        }

        private Collider sized(double times) {
            if (times == 1.0) {
                return this.drawn;
            }
            Vec3 half = this.half.scale(times);
            Vec3 middle = this.staysAbove ? this.middle.add(0.0, half.y - this.half.y, 0.0) : this.middle;
            return times < 1.0 ? box(this.boxes, half, middle) : new Larger(this.drawn, this.boxes, half, middle);
        }

        private static Collider box(int boxes, Vec3 half, Vec3 middle) {
            return new MultiOBBCollider(boxes, half.x, half.y, half.z, middle.x, middle.y, middle.z);
        }
    }

    /** A larger box grows to every side, so also backwards. Behind the player it meets nobody whom the box as drawn does not meet. */
    private static final class Larger extends MultiOBBCollider {
        private final Collider drawn;

        private Larger(Collider drawn, int boxes, Vec3 half, Vec3 middle) {
            super(boxes, half.x, half.y, half.z, middle.x, middle.y, middle.z);
            this.drawn = drawn;
        }

        @Override
        public List<Entity> updateAndSelectCollideEntity(LivingEntityPatch<?> patch, AttackAnimation attack, float before, float now, Joint joint, float attackSpeed) {
            List<Entity> met = super.updateAndSelectCollideEntity(patch, attack, before, now, joint, attackSpeed);
            if (met.stream().allMatch(other -> isAhead(patch, other))) {
                return met;
            }
            List<Entity> asDrawn = this.drawn.updateAndSelectCollideEntity(patch, attack, before, now, joint, attackSpeed);
            return met.stream().filter(other -> isAhead(patch, other) || asDrawn.contains(other)).toList();
        }

        private static boolean isAhead(LivingEntityPatch<?> patch, Entity other) {
            float yaw = patch.getYRot() * Mth.DEG_TO_RAD;
            Vec3 there = other.position().subtract(patch.getOriginal().position());
            return there.z * Mth.cos(yaw) - there.x * Mth.sin(yaw) >= 0.0;
        }
    }
}
