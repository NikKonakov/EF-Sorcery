package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.hitstop.HitKind;
import com.sorcery.epicfightsorcery.hitstop.HitStopPayload;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Finds out where a blow of the bare hands has landed and which way it went, and lets {@link HitPicture} draw it there.
 * {@code client/hitstop/HitStopClient} calls it in the very frame in which the blow has arrived and the fighters are held.
 */
public final class StyleHits {
    private StyleHits() {}

    /** Seconds before the struck picture from which the way of the limb is read. Much earlier it still swings out. */
    private static final float SWINGS_FOR = 0.10F;
    /** A limb that has moved less than this many blocks in that time tells no direction. */
    private static final double HARDLY_MOVES = 0.15;
    /** So far from the enemy's body a limb has not touched him: a wave, a splash or an aim did. */
    private static final double DOES_NOT_TOUCH = 0.6;
    /** How high on his body such a blow is drawn, as a share of his height. */
    private static final double MIDDLE_OF_HIM = 0.6;
    /** The second impact breaks out of his back, so many blocks behind his middle. */
    private static final double OUT_OF_HIS_BACK = 0.35;

    /**
     * The blow of this message has arrived.
     *
     * @param feet where the target is seen standing: while the picture waits for the blow he is held in his place
     */
    public static void landed(HitStopPayload blow, @Nullable Entity attacker, Entity target, Vec3 feet, float partialTick) {
        FightingStyle style = blow.look().style().orElse(null);
        if (style == null || attacker == null || !EffectSwitches.HITS.isOn()) {
            return;
        }
        Vec3 middle = feet.add(0.0, target.getBbHeight() * MIDDLE_OF_HIM, 0.0);
        Vec3 way = feet.subtract(attacker.position()).multiply(1.0, 0.0, 1.0).normalize();
        if (way == Vec3.ZERO) {
            way = attacker.getLookAngle();
        }
        Vec3 place = null;
        if (blow.look().kind() == HitKind.SECOND_IMPACT) {
            // His arm is long gone; this one comes from inside the enemy.
            place = middle.add(way.scale(OUT_OF_HIS_BACK));
        } else {
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(attacker, LivingEntityPatch.class);
            Limbs limbs = patch == null ? null : strikingLimbs(patch, blow.from(), partialTick);
            AABB seen = target.getBoundingBox().move(feet.subtract(target.position()));
            if (limbs != null && seen.inflate(DOES_NOT_TOUCH).contains(limbs.place())) {
                place = limbs.place();
                way = limbs.moved().length() < HARDLY_MOVES ? way : limbs.moved().normalize();
            }
        }
        if (place == null) {
            // The side of him that looks at the attacker.
            place = middle.subtract(way.scale(target.getBbWidth() / 2.0));
        }
        DrawnEffects.start(new HitPicture(style, blow.look(), place, way), partialTick);
    }

    /**
     * The limbs of one blow taken together, such as both hands of a push.
     *
     * @param place between their ends, in the picture that is being drawn
     * @param moved how that place moved while they came, as the clip is drawn
     */
    private record Limbs(Vec3 place, Vec3 moved) {}

    /** @return null when he is in another clip by now, or in one in which nothing strikes */
    @Nullable
    private static Limbs strikingLimbs(LivingEntityPatch<?> patch, HitStopPayload.From from, float partialTick) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (!(playing.getRealAnimation().get() instanceof AttackAnimation attack) || !from.isAtOnce() && attack.getId() != from.clip()) {
            return null;
        }
        float seconds = from.isAtOnce() ? playing.getElapsedTime() : from.seconds();
        List<String> limbs = thoseThatStrike(attack.getPhaseByTime(seconds).colliders);
        Vec3 place = Vec3.ZERO;
        Vec3 moved = Vec3.ZERO;
        for (String joint : limbs) {
            place = place.add(LimbPlace.end(patch, patch.getAnimator().getPose(partialTick), joint, partialTick));
            moved = moved.add(LimbPlace.end(patch, attack.getRawPose(seconds), joint, partialTick)
                .subtract(LimbPlace.end(patch, attack.getRawPose(Math.max(0.0F, seconds - SWINGS_FOR)), joint, partialTick)));
        }
        return limbs.isEmpty() ? null : new Limbs(place.scale(1.0 / limbs.size()), moved.scale(1.0 / limbs.size()));
    }

    /** A blow may have a second box on the elbow or the hips, to meet somebody who stands close. That is not what strikes, unless it is all there is. */
    private static List<String> thoseThatStrike(JointColliderPair[] boxes) {
        List<String> all = Arrays.stream(boxes).map(box -> box.getFirst().getName()).distinct().toList();
        List<String> ends = all.stream().filter(joint -> !joint.equals("Root") && !joint.startsWith("Elbow")).toList();
        return ends.isEmpty() ? all : ends;
    }
}
