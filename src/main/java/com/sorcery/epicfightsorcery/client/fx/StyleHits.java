package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.FlashPhases;
import com.sorcery.epicfightsorcery.combat.flash.FlashStrike;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.combat.special.BlackFlash;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Finds out where a blow of the bare hands has landed and which way it went, and lets {@link HitPicture} draw it there, or
 * {@link TimedHitFire} or {@link TimedHitPicture} when the timing was right, or {@link BlackFlashPicture} and {@link FlashThrough}, and
 * {@link ImpactFrame} for one strong blow of a style.
 * {@code client/hitstop/HitStopClient} calls it in the very frame in which the blow has arrived and the fighters are held.
 */
public final class StyleHits {
    private StyleHits() {}

    /** Seconds before the struck picture from which the way of the limb is read. Much earlier it still swings out. */
    private static final float SWINGS_FOR = 0.10F;
    /** Of a Black Flash the way of the limb is seen: so many seconds of it, at so many places. */
    private static final float WAY_SHOWN = 0.30F;
    private static final int WAY_PLACES = 18;
    private static final double TICKS_PER_SECOND = 20.0;
    /** A limb that has moved less than this many blocks in that time tells no direction. */
    private static final double HARDLY_MOVES = 0.15;
    /** So far from the enemy's body a limb has not touched him: a wave, a splash or an aim did. */
    private static final double DOES_NOT_TOUCH = 0.6;
    /** How high on his body such a blow is drawn, as a share of his height. */
    private static final double MIDDLE_OF_HIM = 0.6;
    /** The second impact breaks out of his back, so many blocks behind his middle. */
    private static final double OUT_OF_HIS_BACK = 0.35;
    /** The bolts of a Black Flash leave his back so many blocks behind his skin. */
    private static final double BEHIND_HIS_SKIN = 0.1;
    private static final FlashSeries SERIES = new FlashSeries();

    /**
     * The blow of this message has arrived.
     *
     * @param held for how many seconds the two stand
     * @param feet where the target is seen standing: while the picture waits for the blow he is held in his place
     */
    public static void landed(HitStopPayload blow, float held, @Nullable Entity attacker, Entity target, Vec3 feet, float partialTick) {
        if (blow.heavy() && attacker != null && attacker == Minecraft.getInstance().player) {
            ScreenSigns.heavyBlow();
        }
        AuraInMoves.hits(attacker);
        FightingStyle style = blow.look().style().orElse(null);
        boolean timed = blow.look().kind() == HitKind.TIMED && EffectSwitches.TIMED_HIT.isOn();
        boolean flash = blow.look().kind() == HitKind.BLACK_FLASH;
        boolean rings = flash && EffectSwitches.FLASH.isOn();
        boolean aBlow = timed || rings || EffectSwitches.HITS.isOn();
        if (!aBlow && !flash || style == null || attacker == null) {
            return;
        }
        Vec3 middle = feet.add(0.0, target.getBbHeight() * MIDDLE_OF_HIM, 0.0);
        Vec3 way = feet.subtract(attacker.position()).multiply(1.0, 0.0, 1.0).normalize();
        if (way == Vec3.ZERO) {
            way = attacker.getLookAngle();
        }
        Vec3 place = null;
        List<Vec3> came = List.of();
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
                came = rings ? wayOf(patch, blow.from(), partialTick) : came;
            }
        }
        if (place == null) {
            // The side of him that looks at the attacker.
            place = middle.subtract(way.scale(target.getBbWidth() / 2.0));
        }
        if (flash) {
            BlackFlashView.begins(attacker, target, place, held, partialTick);
        }
        if (rings) {
            blackFlash(blow, held, attacker, target, place, way, partialTick);
            if (came.size() > 1 && !(attacker instanceof LivingEntity himself && LimbPlace.isHisOwnView(himself))) {
                DrawnEffects.start(new BlackFlashStreak(came, held), partialTick);
            }
            BlackFlashMark.begins(target instanceof LivingEntity living ? living : null);
        } else if (aBlow) {
            Vec3 there = place;
            blowOf(blow.from()).ifPresent(hit -> ImpactFrame.begins(hit, attacker, target, there, partialTick));
            DrawnEffect picture = !timed ? new HitPicture(style, blow.look(), place, way, seenFromBehind(attacker, partialTick))
                : EffectSwitches.TIMED_FIRE.isOn() ? TimedHitFire.at(target, middle, place, way, held) : new TimedHitPicture(place, way, held);
            DrawnEffects.start(picture, partialTick);
        }
    }

    /** The bolts and rings of a Black Flash. Which of them there are depends on whether it throws him. */
    private static void blackFlash(HitStopPayload blow, float held, Entity attacker, Entity target, Vec3 place, Vec3 way, float partialTick) {
        boolean throwsHim = blowOf(blow.from()).flatMap(FlashMove::of).filter(move -> FlashStrike.throwsFar(move.type())).isPresent() && flies(target);
        boolean through = EffectSwitches.FLASH_THROUGH.isOn();
        boolean intoTheGround = !throwsHim && EffectSwitches.FLASH_GROUND.isOn();
        double ringsAt = intoTheGround ? -1.0 : EffectSwitches.FLASH_RINGS.isOn() ? FlashPhases.ringsAt(held) : 0.0;
        DrawnEffects.start(new BlackFlashPicture(place, way, held, seenFromBehind(attacker, partialTick), new BlackFlashPicture.Parts(!through, ringsAt)), partialTick);
        double share = FlashLook.share(SERIES.another(attacker.getId(), BlackFlashView.now(partialTick)));
        if (through) {
            // A blow from above or below goes through his height and not through his width.
            double deep = Math.min(target.getBbWidth() + BEHIND_HIS_SKIN, target.getBbHeight() * 0.5 / Math.max(0.01, Math.abs(way.y)));
            DrawnEffects.start(new FlashThrough(place, way, deep, held, seenFromBehind(attacker, partialTick), intoTheGround ? target.level() : null, share), partialTick);
        }
    }

    /**
     * Does a Black Flash that throws far throw this one? The server decides it and tells it only when he flies, more than a second later. A player whom
     * his own move protects is not known here: then the rings come and he stays. A body that nothing moves counts as thrown, for the energy goes on behind it.
     */
    private static boolean flies(Entity target) {
        return target instanceof Mob mob && mob.isNoAi() || target instanceof LivingEntity living && !BlackFlash.isTooHeavy(living);
    }

    /** Which blow of a special it is; empty for an ordinary hit. The clip is asked and not the fighter: he may be in another one by now. */
    private static Optional<SpecialHit> blowOf(HitStopPayload.From from) {
        AnimationAccessor<?> clip = from.isAtOnce() ? null : AnimationManager.byId(from.clip());
        return clip != null && clip.get() instanceof SpecialAnimation special ? Optional.of(special.hitOf(special.getPhaseByTime(from.seconds()))) : Optional.empty();
    }

    /** The middle of the player at this computer when he is the one who strikes and sees himself; else null. */
    @Nullable
    private static Vec3 seenFromBehind(Entity attacker, float partialTick) {
        return attacker != Minecraft.getInstance().getCameraEntity() || Minecraft.getInstance().options.getCameraType().isFirstPerson() ? null
            : attacker.getPosition(partialTick).add(0.0, attacker.getBbHeight() * MIDDLE_OF_HIM, 0.0);
    }

    /**
     * The limbs of one blow taken together, such as both hands of a push.
     *
     * @param place between their ends, in the picture that is being drawn
     * @param moved how that place moved while they came, as the clip is drawn
     */
    private record Limbs(Vec3 place, Vec3 moved) {}

    /**
     * The way the first of the striking limbs came through the air, from the place of the blow backwards.
     * <p>
     * Most clips have his own way drawn into them, and he has gone it already: so it is taken off once, and what is left is right for
     * every moment before. For the others the game moves him; nobody keeps where he was, so his way is taken as straight and as fast as
     * in this tick.
     */
    private static List<Vec3> wayOf(LivingEntityPatch<?> patch, HitStopPayload.From from, float partialTick) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (!(playing.getRealAnimation().get() instanceof AttackAnimation attack)) {
            return List.of();
        }
        float seconds = from.isAtOnce() ? playing.getElapsedTime() : from.seconds();
        String joint = LimbPlace.thatStrike(attack.getPhaseByTime(seconds).colliders).getFirst();
        LivingEntity body = patch.getOriginal();
        Vec3 speed = body.position().subtract(body.xo, body.yo, body.zo).scale(TICKS_PER_SECOND);
        boolean wayIsDrawn = attack.getProperty(ActionAnimationProperty.COORD).isEmpty();
        Pose struck = attack.getRawPose(seconds);
        Vec3 drawn = LimbPlace.end(patch, struck, joint, partialTick);
        if (wayIsDrawn) {
            attack.correctRootJoint(attack, struck, patch, seconds, partialTick);
        }
        Vec3 gone = drawn.subtract(LimbPlace.end(patch, struck, joint, partialTick));
        List<Vec3> way = new ArrayList<>();
        for (int i = 0; i <= WAY_PLACES; i++) {
            float ago = WAY_SHOWN * i / WAY_PLACES;
            if (ago <= seconds) {
                Vec3 end = LimbPlace.end(patch, attack.getRawPose(seconds - ago), joint, partialTick).subtract(gone);
                way.add(wayIsDrawn ? end : end.subtract(speed.scale(ago)));
            }
        }
        return way;
    }

    /** @return null when he is in another clip by now, or in one in which nothing strikes */
    @Nullable
    private static Limbs strikingLimbs(LivingEntityPatch<?> patch, HitStopPayload.From from, float partialTick) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (!(playing.getRealAnimation().get() instanceof AttackAnimation attack) || !from.isAtOnce() && attack.getId() != from.clip()) {
            return null;
        }
        float seconds = from.isAtOnce() ? playing.getElapsedTime() : from.seconds();
        List<String> limbs = LimbPlace.thatStrike(attack.getPhaseByTime(seconds).colliders);
        Vec3 place = Vec3.ZERO;
        Vec3 moved = Vec3.ZERO;
        for (String joint : limbs) {
            place = place.add(LimbPlace.end(patch, patch.getAnimator().getPose(partialTick), joint, partialTick));
            moved = moved.add(LimbPlace.end(patch, attack.getRawPose(seconds), joint, partialTick)
                .subtract(LimbPlace.end(patch, attack.getRawPose(Math.max(0.0F, seconds - SWINGS_FOR)), joint, partialTick)));
        }
        return limbs.isEmpty() ? null : new Limbs(place.scale(1.0 / limbs.size()), moved.scale(1.0 / limbs.size()));
    }
}
