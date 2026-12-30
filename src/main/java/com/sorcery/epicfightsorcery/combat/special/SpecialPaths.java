package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Keyframe;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordGetter;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.entity.DodgeLocationIndicator;

/**
 * How the player travels through a special move. The player's own client moves the player, so
 * most of this runs there; nothing here names a client class.
 */
public final class SpecialPaths {
    private SpecialPaths() {}

    /** Blocks to the side and ahead at which the drawing of the cartwheel ends. */
    private static final double WHEEL_ENDS_BESIDE = 1.84;
    private static final double WHEEL_ENDS_AHEAD = 0.12;

    /** Seconds of one game tick. */
    private static final float TICK = 0.05F;

    /** Someone this far to the side of the line is not in the way. */
    private static final double CORRIDOR = 0.8;
    private static final double HALF_A_BLOCK = 0.5;
    private static final double BRUSHES = 0.1;
    /** No drawing lifts him higher than this many blocks. */
    private static final double LEAP = 1.5;

    /** All the way round the enemy: where he is when the kick arrives, straight behind the enemy's middle. From the drawing. */
    public static final float BEHIND_THE_ENEMY = 1.00F;

    /**
     * A way round an enemy, as drawn.
     *
     * @param widest he can go round nobody wider, in blocks
     * @param lowest and round nobody lower
     * @param places where he has to have room, counted from the enemy's middle: x to the side he goes round on, z further ahead
     */
    private record WayRound(float widest, float lowest, List<Vec3> places) {}

    /** The Trickster's: beside him, half behind him, and behind him, where he stands a little further away after the kick. A spider is too wide, a baby zombie too small. */
    private static final WayRound ALL_ROUND = new WayRound(1.0F, 1.2F,
        List.of(new Vec3(1.07, 0.0, 0.0), new Vec3(0.8, 0.0, 0.8), new Vec3(0.0, 0.0, BEHIND_THE_ENEMY + 0.2)));
    /** The Brawler's ends straight beside him. An iron golem or a spider is just not too wide for it. */
    private static final WayRound TO_HIS_SIDE = new WayRound(1.4F, 0.0F, List.of(new Vec3(1.05, 0.0, -0.1)));

    /** Nobody of this height or more is small, and what a zombie takes up, seen from the front, in square blocks. */
    private static final float UP_TO_THE_BELT = 1.2F;
    private static final float ZOMBIE_FROM_THE_FRONT = 1.17F;

    /**
     * A dash that begins at full speed: he goes as fast as drawn until he is in front of the first one in the way, and
     * no further. {@link #endsInFront} slows the whole way down instead, so that a blow arrives when he does; without a blow
     * that only looks like creeping.
     *
     * @param whole  the way with nobody there
     * @param counts who is in the way; everybody else he goes through
     */
    public static MoveCoordSetter stopsInFront(MoveCoordSetter whole, float standOff, Predicate<LivingEntity> counts) {
        return (self, patch, sheet) -> {
            whole.set(self, patch, sheet);
            if (!self.isLinkAnimation()) {
                float way = -sheet.getInterpolatedTranslation(self.getTotalTime()).z;
                Vec3 start = patch.getAnimator().getVariables().getOrDefault(ActionAnimation.BEGINNING_LOCATION, self.getRealAnimation());
                double distance = distanceToFirst(patch.getOriginal(), start == null ? patch.getOriginal().position() : start,
                    patch.getYRot(), way + standOff, counts);
                float most = way * SpecialRules.shareOfTheWay((float) distance, way, standOff);
                for (Keyframe key : sheet.getKeyframes()) {
                    // In a loaded clip "forward" is minus z.
                    Vec3f at = key.transform().translation();
                    at.z = most < way ? Math.max(at.z, -most) : at.z;
                }
            }
        };
    }

    /**
     * A lunge whose way ends at {@code until} in front of the first one in the way. With somebody there he
     * does not move on after it either; with nobody there it is as drawn.
     */
    public static MoveCoordSetter endsInFront(float until, float standOff) {
        return way(until, standOff, () -> 0.0F, true, false, null);
    }

    /**
     * The same, and an enemy beside the line is in the way too: he does not walk past whom the next blows are meant for.
     *
     * @param beside blocks from the line to that one's middle; asked while the clip plays, because it is a config value. 0 = the way is as drawn
     */
    public static MoveCoordSetter endsBeside(float until, float standOff, DoubleSupplier beside) {
        return way(until, standOff, () -> 0.0F, true, false, null, beside);
    }

    /**
     * The same for a lunge that winds up with a step back. That step stays as drawn however near the enemy stands, so from
     * right in front of him there is still a way to burst forward.
     */
    public static MoveCoordSetter stepsBackAndEndsInFront(float until, float standOff) {
        return way(until, standOff, () -> 0.0F, true, true, null);
    }

    /**
     * The same for a series of blows at an enemy whom the hit before has pushed away. The first step goes as much further as the first
     * blow needs to reach him, or the first ones would strike the air and only the last one meet him.
     *
     * @param step      the part of the clip in which the front foot is in the air: it alone goes further than drawn
     * @param firstBlow seconds in the clip when the first blow arrives
     * @param firstGap  blocks between the player and the enemy's middle at that moment
     * @param until     seconds in the clip when he stands
     * @param standOff  blocks between them then
     * @param most      blocks he goes further than drawn at most; asked while the move plays, because it is a config value
     */
    public static MoveCoordSetter catchesUpAndEndsInFront(OffTheFloor step, float firstBlow, float firstGap, float until, float standOff,
                                                          Supplier<Float> most) {
        MoveCoordSetter near = endsInFront(until, standOff);
        return (self, patch, sheet) -> {
            TransformSheet path = self.getCoord().copyAll();
            float first = -path.getInterpolatedTranslation(firstBlow).z;
            float last = -path.getInterpolatedTranslation(until).z;
            Vec3 start = patch.getAnimator().getVariables().getOrDefault(ActionAnimation.BEGINNING_LOCATION, self.getRealAnimation());
            float distance = self.isLinkAnimation() ? Float.POSITIVE_INFINITY : (float) distanceToFirst(patch.getOriginal(),
                start == null ? patch.getOriginal().position() : start, patch.getYRot(), last + standOff + most.get(), other -> BlowTargets.isWorthAChase(patch, other));
            float further = SpecialRules.extraWay(distance, first, firstGap, most.get());
            if (!(further > 0.0F)) {
                near.set(self, patch, sheet);
                return;
            }
            for (Keyframe key : path.getKeyframes()) {
                Vec3f at = key.transform().translation();
                // In a loaded clip "forward" is minus z. Once he stands he does not move on.
                at.z = -SpecialRules.wayOfASeries(key.time() <= until ? -at.z : last, first, last, further, step.share(key.time()), distance, standOff);
            }
            sheet.readFrom(path);
        };
    }

    /**
     * Like {@link #endsInFront}, but after the hit he moves on as drawn, and an enemy who is further away than the clip travels is
     * reached too, up to {@code most} blocks more: the leaps of the Trickster's chase go after somebody who has just been
     * pushed away. For a villager or a pet nobody goes further than drawn.
     *
     * @param most asked while the move plays, because it is a config value
     */
    public static MoveCoordSetter fittedTo(float hitTime, float standOff, Supplier<Float> most) {
        return way(hitTime, standOff, most, false, false, null);
    }

    /** The part of a clip in which nothing of him has to keep its place on the floor, in seconds. */
    public record OffTheFloor(float from, float until) {
        /** How much of that part is over, 0 to 1. */
        private float share(float time) {
            return Mth.clamp((time - from) / (until - from), 0.0F, 1.0F);
        }
    }

    /**
     * The same for a clip that winds up standing: the blocks that come on top belong to the jump alone, or his feet would
     * slide over the floor while he gathers.
     */
    public static MoveCoordSetter jumpsAfter(OffTheFloor jump, float hitTime, float standOff, Supplier<Float> most) {
        return way(hitTime, standOff, most, false, false, jump);
    }

    /**
     * The same for a blow that begins with a slide back. The slide stays as drawn however near the enemy stands.
     *
     * @param step the part of the clip in which the front foot is in the air: it alone goes further than drawn
     */
    public static MoveCoordSetter slidesBackAndStepsIn(OffTheFloor step, float hitTime, float standOff, Supplier<Float> most) {
        return way(hitTime, standOff, most, false, true, step);
    }

    /**
     * The same way, but as high as the config says and no higher than there is room above the place where he begins. The
     * drawing's own times stay.
     *
     * @param drawn blocks the clip lifts him at most
     */
    public static MoveCoordSetter asHighAs(MoveCoordSetter way, float drawn, Supplier<Double> blocks) {
        return (self, patch, sheet) -> {
            way.set(self, patch, sheet);
            if (self.isLinkAnimation()) {
                return;
            }
            Vec3 start = patch.getAnimator().getVariables().getOrDefault(ActionAnimation.BEGINNING_LOCATION, self.getRealAnimation());
            float share = (float) roomAbove(patch.getOriginal(), start == null ? patch.getOriginal().position() : start, blocks.get()) / drawn;
            for (Keyframe key : sheet.getKeyframes()) {
                key.transform().translation().y *= share;
            }
        };
    }

    /** Blocks he can rise from this place before his head meets something, at most {@code most}. */
    static double roomAbove(LivingEntity mover, Vec3 place, double most) {
        AABB there = mover.getDimensions(Pose.STANDING).makeBoundingBox(place).deflate(0.05, 0.0, 0.05).move(0.0, 0.05, 0.0);
        double room = most;
        while (room > 0.0 && !mover.level().noCollision(mover, there.expandTowards(0.0, room, 0.0))) {
            room -= 0.25;
        }
        return Math.max(0.0, room);
    }

    /** Is there room above him for a part high in the air ({@code strengthened.roomAboveBlocks})? */
    static boolean hasRoomAbove(LivingEntity who) {
        double needed = SorceryConfig.STRENGTHENED.roomAboveBlocks.get();
        return roomAbove(who, who.position(), needed) >= needed;
    }

    /**
     * A leap from standing, as long as drawn, that stops at the first one in front of where he is now and looks now.
     * Whoever is near shortens all that is left evenly, and what he has gone already stays as it is.
     */
    public static MoveCoordSetter leapsUpTo(float hitTime, float standOff) {
        return (self, patch, sheet) -> {
            TransformSheet path = self.getCoord().copyAll();
            sheet.readFrom(self.isLinkAnimation() ? path : shorten(self, patch, path, hitTime, standOff));
        };
    }

    private static TransformSheet shorten(DynamicAnimation self, LivingEntityPatch<?> patch, TransformSheet path, float hitTime, float standOff) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        // Where he stands is where the last tick has brought him.
        float now = playing.getAnimation().get() == self ? playing.getPrevElapsedTime() : 0.0F;
        if (now >= hitTime) {
            return path;
        }
        float gone = -path.getInterpolatedTranslation(now).z;
        float whole = -path.getInterpolatedTranslation(hitTime).z - gone;
        float share = SpecialRules.shareOfTheWay((float) distanceToFirst(patch.getOriginal(), patch.getOriginal().position(),
            patch.getYRot(), whole + standOff, other -> true), whole, standOff);
        if (share >= 1.0F) {
            return path;
        }
        // The new way begins where he is now. Between two pictures of the clip that would be blurred, and he would creep on.
        List<Keyframe> keys = new ArrayList<>(List.of(path.getKeyframes()));
        if (keys.stream().noneMatch(key -> Math.abs(key.time() - now) < 0.001F)) {
            keys.add(new Keyframe(now, path.getInterpolatedTransform(now)));
            keys.sort(Comparator.comparingDouble(Keyframe::time));
        }
        for (Keyframe key : keys) {
            Vec3f at = key.transform().translation();
            float ahead = -at.z - gone;
            at.z = key.time() > hitTime ? at.z + whole * (1.0F - share) : ahead > 0.0F ? -gone - ahead * share : at.z;
        }
        return new TransformSheet(keys);
    }

    /** How many blocks ahead one tick takes him, from one moment of the clip to the next. */
    private interface OneTick {
        float blocks(ActionAnimation clip, LivingEntityPatch<?> patch, float from, float to);
    }

    /** A way that is worked out anew in every tick: to the side and up as drawn. While he blends into the clip he stays where he is. */
    private static MoveCoordSetter tickByTick(OneTick way) {
        return (self, patch, sheet) -> {
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            if (!(self.getRealAnimation().get() instanceof ActionAnimation clip)) {
                return;
            }
            float from = playing.getPrevElapsedTime();
            float to = playing.getElapsedTime();
            float blocks = !self.isLinkAnimation() && to > from ? way.blocks(clip, patch, from, to) : 0.0F;
            sheet.readFrom(RunUp.oneTick(clip, self.isLinkAnimation(), from, to, blocks));
        };
    }

    /** However near he is, he never goes back further than this so that the kick fits. */
    private static final float MAKES_ROOM = 0.5F;
    /** After the kick he may come so much nearer to somebody who was not thrown. */
    private static final float LEANS_IN = 0.2F;

    /**
     * The way of a kick at somebody who was touched just before. Up to the kick he goes after him when he has moved away,
     * and after it he flies on as drawn behind whoever is thrown. Whoever stands there still, a golem for example, stops
     * him: he never flies through somebody.
     *
     * @param arrives  seconds in the clip when the soles arrive
     * @param standOff blocks between the player and the enemy's middle at that moment, as drawn
     * @param most     blocks he goes further than drawn at most
     */
    public static MoveCoordSetter kicksWhomHeTouched(float arrives, float standOff, float most) {
        return tickByTick((clip, patch, from, to) -> {
            LivingEntity mover = patch.getOriginal();
            float blocks = drawn(clip, from, to);
            float left = from < arrives ? drawn(clip, from, arrives) : 0.0F;
            // Whoever the kick has killed is still in the way: he folds over the soles before he flies.
            Ahead somebody = first(mover, mover.position(), patch.getYRot(), Math.max(0.0F, left) + standOff + most + 1.0,
                other -> other.isAlive() || to > arrives);
            float room = somebody == null ? Float.MAX_VALUE : (float) somebody.blocks() - standOff;
            if (somebody != null && from < arrives) {
                blocks += Mth.clamp(room - left, -MAKES_ROOM, most) * (Math.min(to, arrives) - from) / (arrives - from);
            }
            return to > arrives ? Math.min(blocks, Math.max(0.0F, room + LEANS_IN)) : blocks;
        });
    }

    /** He runs so much faster than drawn at most, to be at somebody who is far away. */
    private static final float RUNS_FASTER = 1.3F;

    /**
     * The way of a run at somebody who may still be moving: every step is as much longer or shorter than drawn as it takes to
     * be in front of the first one ahead when the blow arrives. He runs through nobody. With nobody there it is as drawn.
     *
     * @param arrives  seconds in the clip when the blow arrives
     * @param standOff blocks between the player and the enemy's middle at that moment, as drawn
     */
    public static MoveCoordSetter runsUpTo(float arrives, float standOff) {
        return tickByTick((clip, patch, from, to) -> {
            LivingEntity mover = patch.getOriginal();
            float blocks = drawn(clip, from, to);
            float left = from < arrives ? drawn(clip, from, arrives) : 0.0F;
            double room = distanceToFirst(mover, mover.position(), patch.getYRot(), left * RUNS_FASTER + standOff + 1.0, other -> true) - standOff;
            if (left > 0.0F && !Double.isInfinite(room)) {
                blocks *= Mth.clamp((float) room / left, 0.0F, RUNS_FASTER);
            }
            return (float) Math.min(blocks, Math.max(0.0, room));
        });
    }

    /**
     * The way of a Zone special after its stance ({@link ZoneForm}), straight to where his body faces now: as far as set, and up to the first one ahead who
     * stops him, wherever that one has gone meanwhile. There he waits for the blow. Before he sets out everybody stops him, so that nobody is behind him then.
     *
     * @param blocks   the whole way
     * @param standOff blocks between him and that one's middle then
     * @param stops    who does once he has set out; he goes through nobody of these
     */
    public static MoveCoordSetter runsInTheZone(ZoneWay way, Supplier<Double> blocks, float standOff, Predicate<LivingEntity> stops) {
        MoveCoordSetter ticks = tickByTick((clip, patch, from, to) -> {
            LivingEntity mover = patch.getOriginal();
            float goes = way.stretched(drawn(clip, from, to), to, blocks.get());
            double room = distanceToFirst(mover, mover.position(), patch.getYRot(), Math.max(0.0F, goes) + standOff + 1.0,
                to <= way.setsOut() ? other -> true : stops) - standOff;
            return (float) Math.min(goes, Math.max(0.0, room));
        });
        return (self, patch, sheet) -> {
            if (self.isLinkAnimation()) {
                // Out of the run into the first picture he moves on as drawn.
                sheet.readFrom(self.getCoord().copyAll());
            } else {
                ticks.set(self, patch, sheet);
            }
        };
    }

    /** So wide is one look at the floor on the way to somebody. */
    private static final double LOOKS_EVERY = 0.5;

    /**
     * Can he run straight to this place? No wall in between, nothing higher than a step, and nowhere a floor more than
     * {@code depth} blocks lower than the one before.
     */
    public static boolean canRunTo(LivingEntity mover, Vec3 place, double depth) {
        Vec3 way = place.subtract(mover.position()).multiply(1.0, 0.0, 1.0);
        int looks = Math.max(1, (int) Math.ceil(way.length() / LOOKS_EVERY));
        double height = mover.getY();
        for (int look = 1; look <= looks; look++) {
            Vec3 there = mover.position().add(way.scale((double) look / looks));
            if (!fits(mover, there, height)) {
                height += mover.maxUpStep();
                if (!fits(mover, there, height)) {
                    return false;
                }
            }
            Vec3 above = new Vec3(there.x, height + 0.1, there.z);
            BlockHitResult floor = mover.level().clip(new ClipContext(above, above.subtract(0.0, depth + 0.1, 0.0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mover));
            if (floor.getType() == HitResult.Type.MISS) {
                return false;
            }
            height = floor.getLocation().y;
        }
        return true;
    }

    /** So deep a hole stops whoever goes on ({@link #stopsAtEdges}). */
    private static final double TOO_DEEP = 2.5;

    /** Has he room for so many blocks ahead, or up to the first one in the way? No wall, and no edge. */
    public static boolean canGoOn(LivingEntity mover, float yaw, double blocks, double standOff) {
        double way = Math.min(blocks, distanceToFirst(mover, mover.position(), yaw, blocks + standOff, other -> true) - standOff);
        return way <= 0.0 || canRunTo(mover, mover.position().add(ahead(yaw).scale(way)), TOO_DEEP);
    }

    private static boolean fits(LivingEntity mover, Vec3 place, double height) {
        AABB body = mover.getDimensions(Pose.STANDING).makeBoundingBox(place.x, height, place.z).deflate(0.05, 0.0, 0.05).move(0.0, 0.05, 0.0);
        return mover.level().noCollision(mover, body);
    }

    /**
     * Where he is drawn at a moment of a move in the air round one enemy.
     *
     * @param time  seconds in the clip
     * @param gap   blocks to the enemy's middle
     * @param above blocks above the floor the enemy stands on
     */
    public record Beside(float time, float gap, float above) {}

    /** Per tick he goes so much further or less far than drawn to stay with the enemy, and so much higher or lower. */
    private static final float KEEPS_UP = 0.25F;
    /** Up to the first kick he makes up for so much of a jump that was higher or lower than the drawn one. */
    private static final float FINDS_HIS_HEIGHT = 1.2F;

    /**
     * The way of many quick blows at one enemy, drawn for the storm of kicks: up to the first kick he finds the place and the height from which it is drawn, whatever the
     * jump before, and then he stays with the enemy, who gives way a little at every kick. With nobody there it is as drawn.
     *
     * @param places in the order of time; the first one is the first kick
     * @param leaves seconds until he is off the floor: what is added to the drawn way belongs after it, so that no foot slides
     * @param most   blocks he goes further than drawn at most up to the first kick
     * @param until  from then on he goes as drawn, because the enemy flies away
     */
    public static MoveCoordSetter goesAlongWith(List<Beside> places, float leaves, Supplier<Float> most, float until) {
        return (self, patch, sheet) -> {
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            if (!(self.getRealAnimation().get() instanceof ActionAnimation clip)) {
                return;
            }
            float from = playing.getPrevElapsedTime();
            float to = playing.getElapsedTime();
            float blocks = 0.0F;
            float up = 0.0F;
            float aside = 0.0F;
            if (!self.isLinkAnimation() && to > from) {
                LivingEntity mover = patch.getOriginal();
                Vec3f before = clip.getCoord().getInterpolatedTranslation(from);
                Vec3f after = clip.getCoord().getInterpolatedTranslation(to);
                blocks = before.z - after.z;
                up = after.y - before.y;
                aside = after.x - before.x;
                float first = places.getFirst().time();
                float left = from < first ? drawn(clip, from, first) : blocks;
                Ahead enemy = to > until ? null : first(mover, mover.position(), patch.getYRot(), Math.max(0.0F, left) + places.getFirst().gap() + most.get() + 1.0,
                    LivingEntity::isAlive);
                if (enemy != null) {
                    Beside wanted = at(places, Math.max(to, first));
                    float further = (float) enemy.blocks() - wanted.gap() - left;
                    float higher = (float) (enemy.who().getY() - mover.getY()) + wanted.above();
                    if (from < first) {
                        float begun = Math.max(from, leaves);
                        float share = Math.max(0.0F, (Math.min(to, first) - begun) / (first - begun));
                        float rises = clip.getCoord().getInterpolatedTranslation(first).y - before.y;
                        blocks += Mth.clamp(further, -MAKES_ROOM, most.get()) * share;
                        up += Mth.clamp(higher - rises, -FINDS_HIS_HEIGHT, FINDS_HIS_HEIGHT) * share;
                    } else {
                        blocks = Math.max(0.0F, blocks + Mth.clamp(further, -KEEPS_UP, KEEPS_UP));
                        up += Mth.clamp(higher - up, -KEEPS_UP, KEEPS_UP);
                    }
                }
            }
            // In a loaded clip "forward" is minus z.
            sheet.readFrom(new TransformSheet(List.of(new Keyframe(from, JointTransform.translation(new Vec3f())),
                new Keyframe(to, JointTransform.translation(new Vec3f(aside, up, -blocks))))));
        };
    }

    /** The drawn place at this moment, between two of the list, and the last one after it. */
    private static Beside at(List<Beside> places, float time) {
        for (int index = 1; index < places.size(); index++) {
            Beside before = places.get(index - 1);
            Beside after = places.get(index);
            if (time <= after.time()) {
                float share = Mth.clamp((time - before.time()) / (after.time() - before.time()), 0.0F, 1.0F);
                return new Beside(time, Mth.lerp(share, before.gap(), after.gap()), Mth.lerp(share, before.above(), after.above()));
            }
        }
        return places.getLast();
    }

    /** Blocks ahead between two moments of the clip, as drawn. In a loaded clip "forward" is minus z. */
    public static float drawn(ActionAnimation clip, float from, float to) {
        return clip.getCoord().getInterpolatedTranslation(from).z - clip.getCoord().getInterpolatedTranslation(to).z;
    }

    private static MoveCoordSetter way(float hitTime, float standOff, Supplier<Float> most, boolean staysThere,
                                       boolean keepsTheStepBack, @Nullable OffTheFloor jump) {
        return way(hitTime, standOff, most, staysThere, keepsTheStepBack, jump, null);
    }

    /** @param beside so far to a side of the line an enemy is still in the way; null = whoever is in the way of his body, also a pet or a villager */
    private static MoveCoordSetter way(float hitTime, float standOff, Supplier<Float> most, boolean staysThere,
                                   boolean keepsTheStepBack, @Nullable OffTheFloor jump, @Nullable DoubleSupplier beside) {
        return (self, patch, sheet) -> {
            TransformSheet path = self.getCoord().copyAll();
            if (!self.isLinkAnimation()) {
                // In a loaded clip "forward" is minus z.
                float way = -path.getInterpolatedTranslation(hitTime).z;
                Vec3 start = patch.getAnimator().getVariables()
                    .getOrDefault(ActionAnimation.BEGINNING_LOCATION, self.getRealAnimation());
                float further = most.get();
                Vec3 from = start == null ? patch.getOriginal().position() : start;
                // Whoever the blow has killed is still in the way: he folds over the fist, and the player must not slide into him.
                // A jump is not cut short by somebody who was dead before it: he counts only when it is over.
                AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
                boolean landed = jump != null && playing.getAnimation().get() == self && playing.getElapsedTime() >= jump.until();
                Ahead somebody = first(patch.getOriginal(), from, patch.getYRot(), way + standOff, beside == null ? CORRIDOR : beside.getAsDouble(),
                    other -> (other.isAlive() || keepsTheStepBack || landed) && (beside == null || BlowTargets.isWorthAChase(patch, other)));
                double distance = somebody == null ? Double.POSITIVE_INFINITY : somebody.blocks();
                float share = SpecialRules.shareOfTheWay((float) distance, way, standOff);
                float extra = share < 1.0F || !(further > 0.0F) ? 0.0F : SpecialRules.extraWay((float) distanceToFirst(patch.getOriginal(), from,
                    patch.getYRot(), way + standOff + further, other -> BlowTargets.isWorthAChase(patch, other)), way, standOff, further);
                boolean stays = staysThere && !Double.isInfinite(distance);
                if (share < 1.0F || extra > 0.0F || stays) {
                    for (Keyframe key : path.getKeyframes()) {
                        Vec3f at = key.transform().translation();
                        if (keepsTheStepBack && key.time() <= hitTime && at.z > 0.0F) {
                            at.z -= jump == null ? 0.0F : extra * jump.share(key.time());
                            continue;
                        }
                        // The extra way is spread evenly up to the hit, or over the jump; what comes after the hit keeps its shape.
                        at.z = key.time() <= hitTime ? at.z * share - extra * (jump == null ? key.time() / hitTime : jump.share(key.time()))
                            : stays ? -way * share : at.z + way * (1.0F - share) - extra;
                    }
                }
            }
            sheet.readFrom(path);
        };
    }

    /**
     * May the Trickster go all the way round the enemy in front of him? Somebody has to be there, about as big as the
     * drawing takes him for: a wide one would stand in the way, and the kick goes over a small one.
     * And beside him, behind him and between the two there has to be room, with a floor. Asked on the server at the press, and on the
     * client for the icon in the slot.
     *
     * @param yaw  the way he is about to go
     * @param left on the enemy's side that is the player's left
     */
    public static boolean mayGoRound(LivingEntity mover, float yaw, boolean left) {
        return mayGoRound(mover, yaw, left, other -> true);
    }

    /** The same for somebody who takes no notice of whoever does not count. */
    public static boolean mayGoRound(LivingEntity mover, float yaw, boolean left, Predicate<LivingEntity> counts) {
        return isFree(ALL_ROUND, first(mover, mover.position(), yaw, SorceryConfig.SPECIAL.roundReach.get(), counts.and(LivingEntity::isAlive)), mover, yaw, left);
    }

    /**
     * Is there room for the way of this special to the side, and the enemy it goes round? The two that end far from where he stood ask: with nobody there
     * the view would turn for nothing. Every other move may always begin.
     *
     * @param comesUp he steps up to the enemy first, out of a dodge: then that one may stand further away than the blow reaches
     */
    static boolean hasTheWay(SpecialMove move, LivingEntity mover, float yaw, boolean left, boolean comesUp) {
        if (move == SpecialMove.CHASE_ROUND) {
            return mayGoRound(mover, yaw, left);
        }
        if (move != SpecialMove.LIVER_BLOW) {
            return true;
        }
        double reach = comesUp ? SorceryConfig.SPECIAL.roundReach.get() : SorceryConfig.SPECIAL.closeReach.get() + TO_HIS_SIDE.widest() / 2.0;
        Ahead enemy = first(mover, mover.position(), yaw, reach, LivingEntity::isAlive);
        return isFree(TO_HIS_SIDE, enemy, mover, yaw, left)
            && (comesUp || enemy.blocks() - enemy.who().getBbWidth() / 2.0 <= SorceryConfig.SPECIAL.closeReach.get());
    }

    private static boolean isFree(WayRound way, @Nullable Ahead enemy, LivingEntity mover, float yaw, boolean left) {
        if (enemy == null || enemy.who().getBbWidth() > way.widest() || enemy.who().getBbHeight() < way.lowest()) {
            return false;
        }
        Vec3 ahead = ahead(yaw);
        Vec3 aside = new Vec3(-ahead.z, 0.0, ahead.x).scale(left ? -1.0 : 1.0);
        return way.places().stream().allMatch(place -> hasRoomAndFloor(mover, ahead.scale(enemy.blocks() + place.z).add(aside.scale(place.x))));
    }

    /** Whoever stands in front of him, near enough to be gone round. */
    public static Optional<LivingEntity> whomHeGoesRound(LivingEntity mover, float yaw) {
        return whomHeGoesRound(mover, mover.position(), yaw, other -> true);
    }

    /** Whoever stands in front of this place, near enough to be gone round. */
    static Optional<LivingEntity> whomHeGoesRound(LivingEntity mover, Vec3 start, float yaw, Predicate<LivingEntity> counts) {
        return Optional.ofNullable(first(mover, start, yaw, SorceryConfig.SPECIAL.roundReach.get(), counts.and(LivingEntity::isAlive))).map(Ahead::who);
    }

    /** The place on the line he looked along at the beginning of a clip that has taken him aside from it since, as drawn up to this moment. */
    static Vec3 onHisLine(LivingEntity mover, float yaw, ActionAnimation clip, float seconds) {
        Vec3 ahead = ahead(yaw);
        return mover.position().subtract(new Vec3(-ahead.z, 0.0, ahead.x).scale(clip.getCoord().getInterpolatedTranslation(seconds).x));
    }

    /**
     * Is this one so small that somebody who runs knocks him over: no higher than the belt and slighter than a zombie? Small and middle slimes,
     * silverfish, cave spiders and baby zombies are; a spider and a big slime are not. By size and not by Epic Fight's weight, which it counts
     * from the health for whomever it does not animate. The same on both sides.
     */
    public static boolean isSmall(LivingEntity other) {
        return other.getBbHeight() < UP_TO_THE_BELT && other.getBbHeight() * other.getBbWidth() < ZOMBIE_FROM_THE_FRONT && !other.canBeCollidedWith();
    }

    /** Could he stand there, so far away from where he is: nothing in the way, a floor under him at most a step lower, and no lava? */
    public static boolean isSafe(LivingEntity mover, Vec3 away) {
        BlockPos feet = BlockPos.containing(mover.position().add(away));
        return hasRoomAndFloor(mover, away) && !mover.level().getFluidState(feet).is(FluidTags.LAVA) && !mover.level().getFluidState(feet.below()).is(FluidTags.LAVA);
    }

    /** Can he go this straight way: is it safe at every half block, and is nobody's body in it? He may brush somebody. */
    public static boolean isWayFree(LivingEntity mover, Vec3 way) {
        int steps = (int) Math.ceil(way.horizontalDistance() / HALF_A_BLOCK);
        for (int step = 1; step <= steps; step++) {
            Vec3 away = way.scale((double) step / steps);
            AABB there = mover.getBoundingBox().move(away).inflate(-BRUSHES, 0.0, -BRUSHES);
            if (!isSafe(mover, away) || !mover.level().getEntitiesOfClass(LivingEntity.class, there,
                    other -> other != mover && other.isAlive() && other.isPickable()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasRoomAndFloor(LivingEntity mover, Vec3 away) {
        // A hair above the floor, so that the floor itself is not in the way.
        AABB there = mover.getBoundingBox().move(away.x, 0.05, away.z);
        return mover.level().noCollision(mover, there) && !mover.level().noCollision(mover, there.expandTowards(0.0, -1.5, 0.0));
    }

    /** The yaw at which one looks at the other. */
    public static float yawTo(Entity from, Entity to) {
        return (float) Math.toDegrees(Mth.atan2(to.getZ() - from.getZ(), to.getX() - from.getX())) - 90.0F;
    }

    /** Blocks from the middle of this one to the line on which the mover goes. */
    public static double aside(LivingEntity mover, float yaw, LivingEntity other) {
        Vec3 ahead = ahead(yaw);
        Vec3 to = other.position().subtract(mover.position());
        return Math.abs(to.x * ahead.z - to.z * ahead.x);
    }

    /** Blocks along the line to the nearest living thing on it that counts; infinite when nobody is there. */
    public static double distanceToFirst(LivingEntity mover, Vec3 start, float yaw, double reach, Predicate<LivingEntity> counts) {
        Ahead first = first(mover, start, yaw, reach, other -> other.isAlive() && counts.test(other));
        return first == null ? Double.POSITIVE_INFINITY : first.blocks();
    }

    /** The nearest one in front of him, up to so many blocks away. */
    public static Optional<Ahead> whoIsAhead(LivingEntity mover, float yaw, double reach) {
        return whoIsAhead(mover, mover.position(), yaw, reach);
    }

    /** The same, seen from a place where he was before. */
    static Optional<Ahead> whoIsAhead(LivingEntity mover, Vec3 start, float yaw, double reach) {
        return Optional.ofNullable(first(mover, start, yaw, reach, LivingEntity::isAlive));
    }

    /** The nearest one in front of him who counts. */
    static Optional<Ahead> whoIsAhead(LivingEntity mover, float yaw, double reach, Predicate<LivingEntity> counts) {
        return Optional.ofNullable(first(mover, mover.position(), yaw, reach, other -> other.isAlive() && counts.test(other)));
    }

    /** Server. The nearest one in front of this place whom his blow may hurt ({@link BlowTargets#mayHurt}): it goes past his own wolf. */
    static Optional<Ahead> whoTakesTheBlow(ServerPlayer player, Vec3 start, float yaw, double reach) {
        return Optional.ofNullable(first(player, start, yaw, reach, other -> other.isAlive() && BlowTargets.mayHurt(player, other)));
    }

    static Optional<Ahead> whoTakesTheBlow(ServerPlayer player, float yaw, double reach) {
        return whoTakesTheBlow(player, player.position(), yaw, reach);
    }

    /** Is this one in front of that place, no further beside the line than this? */
    static Optional<Ahead> isAhead(LivingEntity who, Vec3 start, float yaw, double beside) {
        Vec3 ahead = ahead(yaw);
        Vec3 to = who.position().subtract(start);
        double along = to.x * ahead.x + to.z * ahead.z;
        return along > 0.0 && Math.abs(to.x * ahead.z - to.z * ahead.x) < beside ? Optional.of(new Ahead(who, along)) : Optional.empty();
    }

    /** The same, for a blow that also meets somebody so many blocks beside the line. */
    public static Optional<Ahead> whoIsAheadOrBeside(LivingEntity mover, float yaw, double reach, double beside) {
        return Optional.ofNullable(first(mover, mover.position(), yaw, reach, beside, LivingEntity::isAlive));
    }

    /** Nobody walks faster than this, in blocks per tick: whoever has gone further was put somewhere else. */
    private static final double FASTEST_WALK = 0.7;

    /** Somebody in front, and how many blocks along the line. */
    public record Ahead(LivingEntity who, double blocks) {

        /** Blocks per second he comes nearer by himself, against this way; 0 when he stands or goes away. */
        public float comesNearer(float yaw) {
            // Not his speed: the player's own client is not told the speed of a mob that walks.
            Vec3 went = new Vec3(who.getX() - who.xo, 0.0, who.getZ() - who.zo);
            return went.length() > FASTEST_WALK ? 0.0F : (float) Math.max(0.0, -went.dot(ahead(yaw)) / TICK);
        }
    }

    @Nullable
    private static Ahead first(LivingEntity mover, Vec3 start, float yaw, double reach, Predicate<LivingEntity> counts) {
        return first(mover, start, yaw, reach, CORRIDOR, counts);
    }

    /** Blocks a player goes up without a jump, as Minecraft has it. */
    private static final double USUAL_STEP = 0.6;

    /** @param beside blocks to the side of the line up to which somebody is still in the way */
    @Nullable
    private static Ahead first(LivingEntity mover, Vec3 start, float yaw, double reach, double beside, Predicate<LivingEntity> counts) {
        Vec3 ahead = ahead(yaw);
        AABB corridor = new AABB(start, start.add(ahead.scale(reach))).inflate(beside, 0.0, beside)
            // Whoever climbs higher steps than usual also gets to those who stand up there.
            .expandTowards(0.0, 1.5 + Math.max(0.0, mover.maxUpStep() - USUAL_STEP), 0.0)
            // In a leap he is higher than a wolf, and it is in his way all the same.
            .expandTowards(0.0, mover.onGround() ? 0.0 : -LEAP, 0.0);
        // Whoever dodges leaves a living entity behind for a moment, by which Epic Fight sees a blow that would have met him. Nobody is there.
        List<LivingEntity> there = mover.level().getEntitiesOfClass(LivingEntity.class, corridor,
            other -> other != mover && other.isPickable() && !(other instanceof DodgeLocationIndicator) && counts.test(other));
        Ahead nearest = null;
        for (LivingEntity other : there) {
            Vec3 to = other.position().subtract(start);
            double along = to.x * ahead.x + to.z * ahead.z;
            double aside = Math.abs(to.x * ahead.z - to.z * ahead.x);
            if (along > 0.0 && aside < beside && (nearest == null || along < nearest.blocks())) {
                nearest = new Ahead(other, along);
            }
        }
        return nearest;
    }

    /**
     * The horizontal direction of a yaw. For a player ask {@code patch.getYRot()}, the way the body
     * faces: the camera can turn away from it while a move plays.
     */
    public static Vec3 ahead(float yaw) {
        float radians = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(radians), 0.0, Mth.cos(radians));
    }

    /**
     * Where the Brawler stands after a move that goes on with his series. The cartwheel ends as drawn, counted from where it began; with something in
     * that place he is held up, and stays about where he is. The others are over but for a few pixels when their blow lands.
     */
    static Vec3 whereItEnds(Player player, SpecialCast cast, float yaw) {
        if (cast.tookOff == null || cast.move != SpecialMove.CARTWHEEL_KICK) {
            return player.position();
        }
        Vec3 rest = cast.tookOff.add(wayOfTheWheel(yaw, cast.toTheLeft)).subtract(player.position()).multiply(1.0, 0.0, 1.0);
        return player.level().noCollision(player, player.getBoundingBox().move(rest)) ? player.position().add(rest) : player.position();
    }

    private static Vec3 wayOfTheWheel(float yaw, boolean toTheLeft) {
        Vec3 ahead = ahead(yaw);
        return new Vec3(ahead.z, 0.0, -ahead.x).scale(toTheLeft ? WHEEL_ENDS_BESIDE : -WHEEL_ENDS_BESIDE).add(ahead.scale(WHEEL_ENDS_AHEAD));
    }

    /**
     * This way, but only up to the touch when the blow is a Black Flash of a move that opens a fight: the enemy stays where he is then,
     * and whoever went on as drawn would go through him.
     */
    public static MoveCoordGetter staysAtABlackFlash(MoveCoordGetter way) {
        return (self, patch, sheet, prevElapsedTime, elapsedTime) -> {
            Vec3f move = way.get(self, patch, sheet, prevElapsedTime, elapsedTime);
            if (patch.getOriginal() instanceof Player player && player.getData(SorceryAttachments.SPECIAL_FLASH_IMPACT).isThere()) {
                move.x = 0.0F;
                move.z = 0.0F;
            }
            return move;
        };
    }

    /**
     * The way of the clip, but from {@code fromTime} on nobody slides over an edge: with no floor
     * within {@code depth} blocks under the next step, the player stays where he is. What the clip
     * has lifted him since it began does not count as depth, also when he flies down a hill.
     */
    public static MoveCoordGetter stopsAtEdges(float fromTime, double depth) {
        return (self, patch, sheet, prevElapsedTime, elapsedTime) -> {
            Vec3f move = MoveCoordFunctions.MODEL_COORD.get(self, patch, sheet, prevElapsedTime, elapsedTime);
            LivingEntity mover = patch.getOriginal();
            // While he only blends into the clip he may still be in the air of the move before.
            if (self.isLinkAnimation() ? mover.onGround() : elapsedTime >= fromTime) {
                Vec3 start = patch.getAnimator().getVariables()
                    .getOrDefault(ActionAnimation.BEGINNING_LOCATION, self.getRealAnimation());
                double lifted = Math.max(start == null ? 0.0 : Math.max(0.0, mover.getY() - start.y),
                    mover.onGround() ? 0.0 : sheet.getInterpolatedTranslation(elapsedTime).y);
                AABB below = mover.getBoundingBox().move(move.x, 0.0, move.z).expandTowards(0.0, -depth - lifted, 0.0);
                if (mover.level().noCollision(mover, below)) {
                    move.x = 0.0F;
                    move.z = 0.0F;
                }
            }
            return move;
        };
    }

    /** The same, and whoever blocks the move stops it: from then on he does not slide any further. */
    public static MoveCoordGetter stopsAtABlock(MoveCoordGetter way) {
        return (self, patch, sheet, prevElapsedTime, elapsedTime) -> {
            Vec3f move = way.get(self, patch, sheet, prevElapsedTime, elapsedTime);
            if (SpecialTiming.outcomeOf(patch) == BlowOutcome.BLOCKED) {
                move.x = 0.0F;
                move.z = 0.0F;
            }
            return move;
        };
    }

    /**
     * Holds the clip at one picture until the floor is near, then lets it go on, so that the elbow
     * meets the floor at the clip's own moment, after a hop and after a fall of twenty blocks: he drops with one speed
     * ({@link AirDropRules#DROPS}). The server and every client work it out for themselves from the same fall.
     *
     * For {@code combat/fist/PhasedClip}, which asks it only while the clip itself plays.
     *
     * @param holdAt  seconds in the clip where the pose waits
     * @param landing seconds in the clip where the floor is met
     */
    public static PlaybackSpeedModifier waitsForTheFloor(float holdAt, float landing) {
        return waitsAt(holdAt, faller -> heightAboveFloor(faller, 16.0) <= AirDropRules.DROPS * (landing - holdAt) / TICK);
    }

    /**
     * The same for a move that falls as the game lets him fall: the clip waits until the rest of the fall takes as long as the
     * rest of the way to the landing. Both sides know how far he has fallen.
     */
    public static PlaybackSpeedModifier waitsForTheFall(float holdAt, float landing) {
        float ticks = (landing - holdAt) / TICK;
        return waitsAt(holdAt, faller -> heightAboveFloor(faller, 16.0) <= SpecialRules.fallsIn(faller.fallDistance, ticks));
    }

    /** What the two have in common: the clip waits in one picture until the floor is so near, or something else has caught him. */
    static PlaybackSpeedModifier waitsAt(float holdAt, Predicate<LivingEntity> floorIsNear) {
        return (self, patch, speed, prevElapsedTime, elapsedTime) -> {
            // Up to the waiting picture and past it the clip just plays.
            if (prevElapsedTime + TICK * speed <= holdAt || prevElapsedTime > holdAt + 0.001F || isCaught(patch.getOriginal())
                    || floorIsNear.test(patch.getOriginal())) {
                return speed;
            }
            // The rest of the way to the waiting picture, and nothing once it is reached.
            return Math.max(0.0F, (holdAt - prevElapsedTime) / TICK);
        };
    }

    /** On the floor already, or in something that ends a fall. */
    static boolean isCaught(LivingEntity faller) {
        return faller.onGround() || faller.isInWater() || faller.isInLava() || faller.onClimbable() || faller.isFallFlying()
            || faller instanceof Player player && player.getAbilities().flying;
    }

    /** Blocks between the feet and the floor or water below, at most {@code most}. */
    public static double heightAboveFloor(LivingEntity entity, double most) {
        Vec3 feet = entity.position();
        BlockHitResult floor = entity.level().clip(new ClipContext(feet.add(0.0, 0.1, 0.0), feet.subtract(0.0, most, 0.0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
        return floor.getType() == HitResult.Type.MISS ? most : Math.max(0.0, feet.y - floor.getLocation().y);
    }
}
