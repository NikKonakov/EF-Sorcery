package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.fist.PhaseClock;
import com.sorcery.epicfightsorcery.fist.PhasedClip;
import com.sorcery.epicfightsorcery.fist.SprintWay;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationPlayer;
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

/**
 * How the player travels through a special move. The player's own client moves the player, so
 * most of this runs there; nothing here names a client class.
 */
public final class SpecialPaths {
    private SpecialPaths() {}

    /** Seconds of one game tick. */
    private static final float TICK = 0.05F;

    /** Someone this far to the side of the line is not in the way. */
    private static final double CORRIDOR = 0.8;
    /** No drawing lifts him higher than this many blocks. */
    private static final double LEAP = 1.5;

    /** Round the enemy: where he is when the heel arrives, counted from the enemy's middle. From the drawing. */
    public static final float BEHIND_THE_ENEMY = 1.01F;
    private static final double BESIDE_THE_ENEMY = 0.75;
    /** Whom he can go round: how far away, how wide and how tall, in blocks. A spider is too wide, a baby zombie too small. */
    private static final double ROUND_REACH = 3.0;
    private static final float ROUND_WIDEST = 1.0F;
    private static final float ROUND_LOWEST = 1.2F;

    /**
     * A lunge whose way ends at {@code until} in front of the first one in the way. With somebody there he
     * does not move on after it either; with nobody there it is as drawn.
     */
    public static MoveCoordSetter endsInFront(float until, float standOff) {
        return way(null, until, standOff, () -> 0.0F, true, false);
    }

    /**
     * The same for a lunge that winds up with a step back. That step stays as drawn however near the enemy stands, so from
     * right in front of him there is still a way to burst forward.
     */
    public static MoveCoordSetter stepsBackAndEndsInFront(float until, float standOff) {
        return way(null, until, standOff, () -> 0.0F, true, true);
    }

    /**
     * Like {@link #dashesUpTo} with the way as drawn, but an enemy who is further away than the clip travels is
     * reached too, up to {@code most} blocks more: the leaps of Mahito's chase go after somebody who has just been
     * pushed away. For a villager or a pet nobody goes further than drawn.
     *
     * @param most asked while the move plays, because it is a config value
     */
    public static MoveCoordSetter fittedTo(float hitTime, float standOff, Supplier<Float> most) {
        return way(null, hitTime, standOff, most, false, false);
    }

    /**
     * How far the hit out of a sprint carries him: the way up to {@code until} is made longer or shorter so that
     * it is {@code blocks} long. What comes after it stays as drawn.
     *
     * @param until  seconds in the clip at which the attack is over
     * @param blocks asked while the move plays, because it is a config value
     */
    public record Dash(float until, Supplier<Float> blocks) {

        /** The clip's own way with the new length. */
        private void stretch(TransformSheet path) {
            float drawn = -path.getInterpolatedTranslation(until).z;
            if (!(drawn > 0.0F)) {
                return;
            }
            float longer = blocks.get() - drawn;
            for (Keyframe key : path.getKeyframes()) {
                Vec3f at = key.transform().translation();
                at.z = key.time() <= until ? at.z * (blocks.get() / drawn) : at.z - longer;
            }
        }
    }

    /**
     * A dash that stops at the first one in the way, so that the foot arrives at him and not behind him.
     * <p>
     * Epic Fight's own rule ({@code TRACE_TARGET_DISTANCE}) shortens the whole clip, the way after
     * the hit included, and only for the enemy in the crosshair. For a slide that is wrong twice: it
     * would stop short of an enemy it was going to reach, and slide through one nobody aimed at.
     *
     * @param hitTime    seconds in the clip when the limb arrives
     * @param standOff   blocks between the player and the enemy's middle at that moment; negative when the
     *                   player has gone past the enemy by then
     * @param staysThere true = with somebody in the way he does not move on after the hit either
     */
    public static MoveCoordSetter dashesUpTo(Dash dash, float hitTime, float standOff, boolean staysThere) {
        return way(dash, hitTime, standOff, () -> 0.0F, staysThere, false);
    }

    /**
     * The way of a move out of a sprint. He goes on running through the wind-up, from the press on, and the attack has a
     * length of its own (the author, Dec 25): see {@link #runsOn}. He can turn before the attack, so the move stops at
     * the first one in front of where he is now and looks now.
     *
     * @param phases   whose distance counts
     * @param hitTime  seconds in the clip when the limb arrives at the earliest
     * @param stopsTo  up to here somebody in the way stops him, and what comes after it keeps its shape. {@code hitTime}
     *                 for a kick that carries him on; the end of the attack for the slide, whose sole stays at the shin
     * @param standOff blocks between the player and the enemy's middle when the limb arrives
     * @param later    where the clip begins when somebody is near: a picture in the middle of the wind-up in which a foot
     *                 carries him, as in the first one
     */
    public record Run(SpecialPhases phases, float hitTime, float stopsTo, float standOff, float later) implements SprintWay {

        @Override
        public MoveCoordSetter way() {
            return (self, patch, sheet) -> {
                TransformSheet path = self.getCoord().copyAll();
                if (self.isLinkAnimation()) {
                    // Epic Fight takes away the speed he had, so without this he would stop while his body blends in.
                    for (Keyframe key : path.getKeyframes()) {
                        key.transform().translation().z = -SorceryConfig.specialRunUpSpeed() * key.time();
                    }
                    path = shorten(self, patch, path, self.getTotalTime(), self.getTotalTime(), self.getTotalTime(), standOff);
                } else if (self instanceof PhasedClip clip) {
                    PhaseClock clock = clip.clock(patch);
                    runsOn(path, clock, SorceryConfig.specialAttackBlocks(phases));
                    path = shorten(self, patch, path, clock.drawn().loads(), hitTime, stopsTo, standOff);
                }
                sheet.readFrom(path);
            };
        }

        @Override
        public float blocks(PhaseClock clock) {
            return SorceryConfig.specialRunUpSpeed() * clock.secondsUntil(clock.drawn().loads()) + SorceryConfig.specialAttackBlocks(phases);
        }

        /** With the whole wind-up in front of a near enemy he would run on the spot; with half of it his steps stay quick. */
        @Override
        public float leavesOut(LivingEntityPatch<?> patch, PhasedClip clip) {
            PhaseClock clock = clip.clock(patch);
            float speed = SorceryConfig.specialRunUpSpeed();
            float takesOff = clock.drawn().loads();
            // The server does not know the drawn way of a clip that lifts him. Nearly even is near enough here.
            float untilTheHit = SorceryConfig.specialAttackBlocks(phases) * (hitTime - takesOff) / (clock.drawn().closes() - takesOff);
            float shorter = speed * (clock.secondsUntil(takesOff) - clock.secondsBetween(0.0F, later)) + untilTheHit + standOff;
            LivingEntity mover = patch.getOriginal();
            return distanceToFirst(mover, mover.position(), patch.getYRot(), shorter, other -> true) > shorter ? 0.0F : later;
        }
    }

    /**
     * A leap from standing, as long as drawn, that stops at the first one in front of where he is now and looks now.
     * Whoever is near shortens all that is left evenly, and what he has gone already stays as it is.
     */
    public static MoveCoordSetter leapsUpTo(float hitTime, float standOff) {
        return (self, patch, sheet) -> {
            TransformSheet path = self.getCoord().copyAll();
            if (!self.isLinkAnimation()) {
                path = shorten(self, patch, path, 0.0F, hitTime, hitTime, standOff);
            }
            sheet.readFrom(path);
        };
    }

    /**
     * Gives the way of a move out of a sprint its length. Up to the take-off ({@code Moments.loads}) he goes on at the
     * speed of the run-up, whatever the length of the wind-up. From there to the end of the attack he goes as drawn, but
     * {@code blocks} far. What comes after it stays as drawn.
     */
    private static void runsOn(TransformSheet path, PhaseClock clock, float blocks) {
        float takesOff = clock.drawn().loads();
        float closes = clock.drawn().closes();
        float drawnRunUp = -path.getInterpolatedTranslation(takesOff).z;
        float drawnLunge = -path.getInterpolatedTranslation(closes).z - drawnRunUp;
        float runUp = SorceryConfig.specialRunUpSpeed() * clock.secondsBetween(0.0F, takesOff);
        float longer = drawnLunge > 0.0F ? blocks / drawnLunge : 1.0F;
        for (Keyframe key : path.getKeyframes()) {
            Vec3f at = key.transform().translation();
            float drawn = -at.z - drawnRunUp;
            at.z = -(key.time() <= takesOff ? SorceryConfig.specialRunUpSpeed() * clock.secondsBetween(0.0F, key.time())
                : runUp + (key.time() <= closes ? drawn * longer : drawnLunge * longer + drawn - drawnLunge));
        }
    }

    /**
     * @param takesOff the run-up is over. Somebody near takes away from the attack first, and from the steps of the
     *                 run-up only what is still too much then: nobody runs on the spot
     * @param stopsTo  see {@link Run}
     */
    private static TransformSheet shorten(DynamicAnimation self, LivingEntityPatch<?> patch, TransformSheet path, float takesOff, float hitTime,
                                float stopsTo, float standOff) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        // Where he stands is where the last tick has brought him.
        float now = playing.getAnimation().get() == self ? playing.getPrevElapsedTime() : 0.0F;
        if (now >= stopsTo) {
            return path;
        }
        float gone = -path.getInterpolatedTranslation(now).z;
        float steps = now >= takesOff ? 0.0F : -path.getInterpolatedTranslation(takesOff).z - gone;
        float untilTheHit = Math.max(0.0F, -path.getInterpolatedTranslation(hitTime).z - gone);
        float whole = -path.getInterpolatedTranslation(stopsTo).z - gone;
        float room = whole * SpecialRules.shareOfTheWay((float) distanceToFirst(patch.getOriginal(), patch.getOriginal().position(),
            patch.getYRot(), whole + standOff, other -> true), whole, standOff);
        if (room >= whole) {
            return path;
        }
        float ofTheSteps = steps > room ? room / steps : 1.0F;
        float ofTheAttack = untilTheHit > steps ? Mth.clamp((room - steps) / (untilTheHit - steps), 0.0F, 1.0F) : 1.0F;
        // The new way begins where he is now. Between two pictures of the clip that would be blurred, and he would creep on.
        List<Keyframe> keys = new ArrayList<>(List.of(path.getKeyframes()));
        if (keys.stream().noneMatch(key -> Math.abs(key.time() - now) < 0.001F)) {
            keys.add(new Keyframe(now, path.getInterpolatedTransform(now)));
            keys.sort(Comparator.comparingDouble(Keyframe::time));
        }
        for (Keyframe key : keys) {
            Vec3f at = key.transform().translation();
            float ahead = -at.z - gone;
            at.z = key.time() > stopsTo ? at.z + whole - room
                : key.time() > hitTime ? -gone - Math.min(ahead, room)
                : -gone - (ahead <= steps ? ahead * ofTheSteps : steps * ofTheSteps + (ahead - steps) * ofTheAttack);
        }
        return new TransformSheet(keys);
    }

    private static MoveCoordSetter way(@Nullable Dash dash, float hitTime, float standOff, Supplier<Float> most, boolean staysThere,
                                       boolean keepsTheStepBack) {
        return (self, patch, sheet) -> {
            TransformSheet path = self.getCoord().copyAll();
            if (!self.isLinkAnimation()) {
                if (dash != null) {
                    dash.stretch(path);
                }
                // In a loaded clip "forward" is minus z.
                float way = -path.getInterpolatedTranslation(hitTime).z;
                Vec3 start = patch.getAnimator().getVariables()
                    .getOrDefault(ActionAnimation.BEGINNING_LOCATION, self.getRealAnimation());
                float further = most.get();
                Vec3 from = start == null ? patch.getOriginal().position() : start;
                // Whoever the blow has killed is still in the way: he folds over the fist, and the player must not slide into him.
                Ahead somebody = first(patch.getOriginal(), from, patch.getYRot(), way + standOff,
                    other -> other.isAlive() || keepsTheStepBack);
                double distance = somebody == null ? Double.POSITIVE_INFINITY : somebody.blocks();
                float share = SpecialRules.shareOfTheWay((float) distance, way, standOff);
                float extra = share < 1.0F || !(further > 0.0F) ? 0.0F : SpecialRules.extraWay((float) distanceToFirst(patch.getOriginal(), from,
                    patch.getYRot(), way + standOff + further, other -> isWorthAChase(patch, other)), way, standOff, further);
                boolean stays = staysThere && !Double.isInfinite(distance);
                if (share < 1.0F || extra > 0.0F || stays) {
                    for (Keyframe key : path.getKeyframes()) {
                        Vec3f at = key.transform().translation();
                        if (keepsTheStepBack && key.time() <= hitTime && at.z > 0.0F) {
                            continue;
                        }
                        // The extra way is spread evenly up to the hit; what comes after the hit keeps its shape.
                        at.z = key.time() <= hitTime ? at.z * share - extra * key.time() / hitTime
                            : stays ? -way * share : at.z + way * (1.0F - share) - extra;
                    }
                }
            }
            sheet.readFrom(path);
        };
    }

    /**
     * Is this somebody to leap after? A monster, a player, or whoever the player aims at. It runs on
     * the player's own client, which does not know whom a mob is angry at.
     */
    private static boolean isWorthAChase(LivingEntityPatch<?> patch, LivingEntity other) {
        return other instanceof Enemy || other instanceof Player || other == patch.getTarget();
    }

    /**
     * May Mahito go round the enemy in front of him? Somebody has to be there, about as big as the
     * drawing takes him for: a wide one would stand in the way, and the heel goes over a small one.
     * And beside and behind him there has to be room, with a floor. Asked on the server at the press, and on the
     * client for the icon in the slot.
     *
     * @param yaw  the way he is about to go
     * @param left on the enemy's side that is the player's left
     */
    public static boolean mayGoRound(LivingEntity mover, float yaw, boolean left) {
        Ahead enemy = first(mover, mover.position(), yaw, ROUND_REACH, LivingEntity::isAlive);
        if (enemy == null || enemy.who().getBbWidth() > ROUND_WIDEST || enemy.who().getBbHeight() < ROUND_LOWEST) {
            return false;
        }
        Vec3 ahead = ahead(yaw);
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        Vec3 beside = ahead.scale(enemy.blocks()).add(right.scale(left ? -BESIDE_THE_ENEMY : BESIDE_THE_ENEMY));
        // He swings out a little further than he ends.
        Vec3 behind = ahead.scale(enemy.blocks() + BEHIND_THE_ENEMY + 0.3);
        return hasRoomAndFloor(mover, beside) && hasRoomAndFloor(mover, behind);
    }

    private static boolean hasRoomAndFloor(LivingEntity mover, Vec3 away) {
        // A hair above the floor, so that the floor itself is not in the way.
        AABB there = mover.getBoundingBox().move(away.x, 0.05, away.z);
        return mover.level().noCollision(mover, there) && !mover.level().noCollision(mover, there.expandTowards(0.0, -1.5, 0.0));
    }

    /** The yaw at which one looks at the other. */
    static float yawTo(Entity from, Entity to) {
        return (float) Math.toDegrees(Mth.atan2(to.getZ() - from.getZ(), to.getX() - from.getX())) - 90.0F;
    }

    /** Blocks along the line to the nearest living thing on it that counts; infinite when nobody is there. */
    public static double distanceToFirst(LivingEntity mover, Vec3 start, float yaw, double reach, Predicate<LivingEntity> counts) {
        Ahead first = first(mover, start, yaw, reach, other -> other.isAlive() && counts.test(other));
        return first == null ? Double.POSITIVE_INFINITY : first.blocks();
    }

    /** Somebody in front, and how many blocks along the line. */
    private record Ahead(LivingEntity who, double blocks) {}

    @Nullable
    private static Ahead first(LivingEntity mover, Vec3 start, float yaw, double reach, Predicate<LivingEntity> counts) {
        Vec3 ahead = ahead(yaw);
        AABB corridor = new AABB(start, start.add(ahead.scale(reach))).inflate(CORRIDOR, 0.0, CORRIDOR).expandTowards(0.0, 1.5, 0.0)
            // In a leap he is higher than a wolf, and it is in his way all the same.
            .expandTowards(0.0, mover.onGround() ? 0.0 : -LEAP, 0.0);
        List<LivingEntity> there = mover.level().getEntitiesOfClass(LivingEntity.class, corridor,
            other -> other != mover && other.isPickable() && counts.test(other));
        Ahead nearest = null;
        for (LivingEntity other : there) {
            Vec3 to = other.position().subtract(start);
            double along = to.x * ahead.x + to.z * ahead.z;
            double aside = Math.abs(to.x * ahead.z - to.z * ahead.x);
            if (along > 0.0 && aside < CORRIDOR && (nearest == null || along < nearest.blocks())) {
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
     * meets the floor at the clip's own moment, after a hop and after a fall of twenty blocks.
     * The server and every client work it out for themselves from the same fall.
     *
     * For {@code fist/PhasedClip}, which asks it only while the clip itself plays.
     *
     * @param holdAt  seconds in the clip where the pose waits
     * @param landing seconds in the clip where the floor is met
     */
    public static PlaybackSpeedModifier waitsForTheFloor(float holdAt, float landing) {
        return (self, patch, speed, prevElapsedTime, elapsedTime) -> {
            // Up to the waiting picture and past it the clip just plays.
            if (prevElapsedTime + TICK * speed <= holdAt || prevElapsedTime > holdAt + 0.001F) {
                return speed;
            }
            if (floorIsNear(patch.getOriginal(), landing - holdAt)) {
                return speed;
            }
            // The rest of the way to the waiting picture, and nothing once it is reached.
            return Math.max(0.0F, (holdAt - prevElapsedTime) / TICK);
        };
    }

    private static boolean floorIsNear(LivingEntity faller, float seconds) {
        if (faller.onGround() || faller.isInWater() || faller.isInLava() || faller.onClimbable() || faller.isFallFlying()
                || faller instanceof Player player && player.getAbilities().flying) {
            return true;
        }
        // The game counts the fall on the server and on the player's own client. A client that
        // watches somebody else only sees that he moves.
        float speed = Math.max(SpecialRules.fallSpeed(faller.fallDistance), (float) (faller.yo - faller.getY()));
        return SpecialRules.ticksToFloor((float) heightAboveFloor(faller, 16.0), speed) <= seconds / TICK;
    }

    /** Blocks between the feet and the floor or water below, at most {@code most}. */
    public static double heightAboveFloor(LivingEntity entity, double most) {
        Vec3 feet = entity.position();
        BlockHitResult floor = entity.level().clip(new ClipContext(feet.add(0.0, 0.1, 0.0), feet.subtract(0.0, most, 0.0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
        return floor.getType() == HitResult.Type.MISS ? most : Math.max(0.0, feet.y - floor.getLocation().y);
    }
}
