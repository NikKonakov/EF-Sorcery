package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.Comparator;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The special to the side out of a dodge to that side (the author: "you dodge, and then you use the special, and in the end it comes to the
 * same"). The dodge has been the way aside, so the clip begins later, where the blow winds up, and it goes at the enemy: without the roll or the
 * slip of its own, and without their protection. The key may be pressed in the dodge and for a moment after it, and no direction has to be held.
 * It is the same special with the same cooldown; while that runs, or without its stamina, the key gives what it always gives.
 */
public final class SideAfterDodge {
    private SideAfterDodge() {}

    /** Further away no step brings him to the enemy, and he strikes where he looks. */
    private static final double FINDS = 4.0;
    /** Whoever stands further behind him than straight beside him is not the one he has dodged. */
    private static final double BESIDE = -0.2;

    /**
     * How a clip begins out of a dodge. All seconds are on its own timeline.
     *
     * @param skips    seconds left out at the beginning
     * @param planted  his feet or hands are down for the blow: until here he may go to the enemy
     * @param arrives  the blow is there
     * @param aside    blocks the drawing has gone to its side when it begins there. A dedicated server cannot read them in every clip
     * @param standOff blocks between him and the enemy's middle at that moment, along the way he faces; 0 is beside the enemy, less than 0 behind him
     */
    public record Later(float skips, float planted, float arrives, float aside, float standOff) {}

    /** What the key gives. @param yaw the way he turns to, so that the enemy stands where the drawing has him */
    record Aim(SpecialMove move, boolean toTheLeft, float yaw, @Nullable LivingEntity enemy) {}

    /** Both sides. "Back" gives the special without a direction, and "sneak" keeps its own meaning. Empty as soon as the moment is over or the move may not begin. */
    static Optional<Aim> of(PlayerPatch<?> patch, ChaseRules.Held held) {
        Player player = patch.getOriginal();
        ChaseRules.Held side = StyleDefense.sideJustDodgedTo(player);
        // He may be a hair above the floor when the dodge lets him go, so that is asked as for every other special.
        SpecialRules.Situation situation = side == ChaseRules.Held.NONE ? SpecialRules.Situation.NONE : SpecialPress.situation(patch);
        boolean onTheFloor = situation == SpecialRules.Situation.STANDING || situation == SpecialRules.Situation.RUNNING;
        if (held == ChaseRules.Held.BACK || !onTheFloor || Chasing.isInASeries(patch)) {
            return Optional.empty();
        }
        return SpecialPress.styleInHand(patch).filter(style -> !SpecialRules.asksForTheStance(style, held)).flatMap(SpecialRules::toTheSide)
            .filter(move -> SpecialPress.isOpen(patch, move))
            .map(move -> aimed(patch, move, side == ChaseRules.Held.LEFT)).filter(aim -> SpecialPress.canBeginNow(patch, aim.move()))
            .filter(aim -> SpecialPaths.hasTheWay(aim.move(), player, aim.yaw(), aim.toTheLeft(), true));
    }

    private static Aim aimed(PlayerPatch<?> patch, SpecialMove move, boolean toTheLeft) {
        Player player = patch.getOriginal();
        Vec3 looks = SpecialPaths.ahead(player.getYRot());
        LivingEntity enemy = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FINDS), other -> other != player && other.isAlive()
                && other.isPickable() && BlowTargets.isWorthAChase(patch, other) && other.distanceTo(player) <= FINDS
                && other.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize().dot(looks) > BESIDE)
            .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        StaticAnimation begins = SpecialClips.afterADodge(move, toTheLeft).<StaticAnimation>map(AnimationAccessor::get)
            .orElseGet(() -> (toTheLeft ? SpecialClips.leftOf(move).orElseThrow() : SpecialClips.firstOf(move)).get());
        if (enemy == null || !(begins instanceof SpecialAnimation clip) || clip.later() == null) {
            return new Aim(move, toTheLeft, player.getYRot(), enemy);
        }
        double away = Math.max(0.01, enemy.position().subtract(player.position()).horizontalDistance());
        // At its own beginning the enemy stood in front of him, and the way aside has put him beside that line.
        float beside = toTheLeft ? -clip.later().aside() : clip.later().aside();
        return new Aim(move, toTheLeft, SpecialPaths.yawTo(player, enemy) + (float) Math.toDegrees(Math.asin(Mth.clamp(beside / away, -1.0, 1.0))), enemy);
    }

    /**
     * The way of such a clip: until he is planted he goes to the enemy, evenly from the press on, and from there on as drawn. Begun at its beginning it goes
     * {@code asDrawn}.
     */
    static MoveCoordSetter way(Later later, @Nullable MoveCoordSetter asDrawn) {
        return (self, patch, sheet) -> {
            if (!(self.getRealAnimation().get() instanceof SpecialAnimation clip) || !clip.beganAfterADodge(patch)) {
                (asDrawn == null ? MoveCoordFunctions.RAW_COORD : asDrawn).set(self, patch, sheet);
                return;
            }
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            float from = playing.getPrevElapsedTime();
            float to = playing.getElapsedTime();
            boolean blends = self.isLinkAnimation();
            float at = blends ? later.skips() : from;
            float left = blends ? self.getTotalTime() - from + later.planted() - later.skips() : later.planted() - from;
            float blocks = blends ? 0.0F : SpecialPaths.drawn(clip, from, to);
            if (left > 0.0F) {
                LivingEntity mover = patch.getOriginal();
                float after = SpecialPaths.drawn(clip, later.planted(), later.arrives());
                Vec3 line = SpecialPaths.onHisLine(mover, patch.getYRot(), clip, at);
                // Whoever goes round him has to come out beside or behind him, from wherever that way is open to him.
                float most = later.standOff() <= 0.0F ? SorceryConfig.SPECIAL.roundReach.get().floatValue() - later.standOff()
                    : SorceryConfig.SPECIAL.afterDodgeStep.get().floatValue();
                // Whoever is being gone round is beside him soon, or behind him, where nobody is looked for any more.
                double toHim = (later.standOff() <= 0.0F && !blends ? TurnRound.whereHeIs(mover, 1.0F) : Optional.<Vec3>empty())
                    .map(place -> place.subtract(line).dot(SpecialPaths.ahead(patch.getYRot())))
                    .orElseGet(() -> SpecialPaths.distanceToFirst(mover, line, patch.getYRot(), Math.max(0.5, most + after + later.standOff()),
                        other -> BlowTargets.isWorthAChase(patch, other)));
                double room = toHim - later.standOff() - after;
                if (!Double.isInfinite(room)) {
                    blocks = (float) Mth.clamp(room, 0.0, most) * Math.min(1.0F, (to - from) / left);
                }
            }
            sheet.readFrom(RunUp.oneTick(clip, blends, from, to, blocks));
        };
    }

    /** For the server's fight log. */
    static String words(Aim aim) {
        return "It comes out of the dodge, at once with the blow" + (aim.enemy() == null ? "." : ", at " + aim.enemy().getName().getString() + ".");
    }
}
