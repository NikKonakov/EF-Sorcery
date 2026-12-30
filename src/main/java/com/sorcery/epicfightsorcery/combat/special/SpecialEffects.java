package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules;
import com.sorcery.epicfightsorcery.combat.rules.Pushes;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPSkillFeedback;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Server. What a blow of a special does to the enemy it meets, as its {@link SpecialHit} says: stagger, fall, push, throw.
 */
public final class SpecialEffects {
    private SpecialEffects() {}

    /** The part of a throw to the side that does not go to the side. */
    private static final double RUSH_GOES_BACK = 0.3;

    /** The Air Kick throws somebody who is up already as far as one who stands. Calculated for two or three blocks of height. */
    private static final float PUSH_IN_THE_AIR = 0.55F;
    /** Blocks: the floor is looked for so far under somebody in the air. */
    private static final double DEPTH = 8.0;

    /** For so long whoever bounces off the floor can do nothing: the Trickster stands up in it, and his next punch still finds him. */
    static final float BOUNCES_SECONDS = 1.2F;

    /**
     * His block broke under a blow that throws everybody else: the guard goes down, and he falls over or staggers where he
     * stands ({@link SpecialHit#fellsWhoeverBlocks}, {@link SpecialHit#staggersWhoeverBlocks}). Nothing here pushes him. Public
     * for the GameTests, whose stand-in players cannot be hit.
     */
    public static void staysOnTheSpot(LivingEntity target, SpecialHit hit) {
        staysOnTheSpot(target, hit, 1.0F, null);
    }

    /**
     * @param share of the time he staggers, see {@link SpecialBlows#shareOf}
     * @param from  where the blow comes from; null when nobody asks
     */
    static void staysOnTheSpot(LivingEntity target, SpecialHit hit, float share, @Nullable Vec3 from) {
        guardGoesDown(target);
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch != null && !Stuns.isKnockedDown(target) && patch.getStunShield() <= 0.0F) {
            if (hit.fellsWhoeverBlocks()) {
                fallsOver(target, hit);
            } else if (hit.meetsTheBack() && hasHisBackTo(target, from)) {
                Stuns.archTheBack(target, SorceryConfig.SPECIAL.brokenBlockSeconds(hit) * share);
            } else {
                staggersFor(target, SorceryConfig.SPECIAL.brokenBlockSeconds(hit) * share);
            }
        }
    }

    /** The shield or the guard he holds up is down. Whatever the blow does to him comes after it. */
    public static void guardGoesDown(LivingEntity target) {
        target.stopUsingItem();
        if (target instanceof ServerPlayer player && EpicFightCapabilities.getServerPlayerPatch(player) instanceof ServerPlayerPatch patch
                && patch.getHoldingSkill() instanceof GuardSkill guard) {
            // As Epic Fight itself ends a skill that is held; the player's own client is told, or it would go on holding.
            patch.getSkillContainerFor(guard).ifPresent(slot -> {
                guard.cancelOnServer(slot, null);
                EpicFightNetworkManager.sendToPlayer(SPSkillFeedback.expired(slot.getSlot()), player);
            });
            patch.resetHolding();
        }
    }

    /** Does his chest look away from this place? */
    static boolean hasHisBackTo(LivingEntity target, @Nullable Vec3 place) {
        return place != null && target.position().subtract(place).dot(SpecialPaths.ahead(target.yBodyRot)) > 0.0;
    }

    /** Thrown down again as soon as he is up, he would never get to strike: then he only staggers. */
    private static void fallsOver(LivingEntity target, SpecialHit hit) {
        if (HoldStun.mayBeThrown(target)) {
            Stuns.knockDown(target, HeavyImpact.fallAfter(hit));
        } else {
            Stuns.stagger(target, SpecialHit.STAGGER_SECONDS);
        }
    }

    /**
     * What a blow does to its target. The stun comes first, because it stops the target where it
     * stands. Someone who cannot be stunned is only pushed, and someone who lies already stays down.
     *
     * @param moreFollows the attack may hit him again: he must not fly out of its reach
     */
    static void effect(ServerPlayerPatch player, SpecialCast cast, LivingEntity target, SpecialHit hit, Vec3 from, boolean moreFollows) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch == null) {
            return; // Epic Fight does not animate this kind of entity.
        }
        if (hit.throwsOutOfTheAir() && Stuns.isKnockedDown(target) && !target.onGround()) {
            Stuns.knockDown(target, HeavyImpact.fallAfter(hit)); // He has not been up since the throw before: it only goes on, further away.
        } else if (!Stuns.isKnockedDown(target) && patch.getStunShield() <= 0.0F) {
            if (hit == SpecialHit.ELBOW_STOMP) {
                AirDrop.pressesDown(cast, target);
            } else if (hit.leavesHimStanding()) {
                Stuns.whip(target, SorceryConfig.HIT_STOP.impactSeconds(hit) + hit.stunSeconds(), HeavyImpact.standsAfter(hit));
            } else if (hit.stunsLonger()) {
                // To the player's left it is his own right, because he looks at the player.
                Stuns.whip(target, SorceryConfig.SPECIAL.powerhouseStunSeconds.get().floatValue(),
                    !cast.extendsTheSeries || target != cast.staysInReach ? SorceryStyleHits.SHAKEN
                        : cast.toTheLeft ? SorceryStyleHits.WHIRLED_TO_HIS_RIGHT : SorceryStyleHits.WHIRLED_TO_HIS_LEFT);
            } else if (cast.extendsTheSeries) {
                Stuns.staggerNear(target, SpecialHit.STAGGER_SECONDS);
            } else if (hit.throwsToHisSide() && HoldStun.mayBeThrown(target)) {
                // To the player's right it is his own left, because he looks at the player.
                Stuns.kickOver(target, cast.toTheLeft);
            } else if (hit.knocksDown() || cast.laysDown && !hit.leadsOn()) {
                fallsOver(target, hit);
            } else if (hit.bendsOver()) {
                Stuns.bendOver(target, hit.stunSeconds());
            } else if (hit.meetsTheBack() && hasHisBackTo(target, from)) {
                Stuns.archTheBack(target, hit.stunSeconds());
            } else if (hit.bounces()) {
                Stuns.bounce(target, BOUNCES_SECONDS);
            } else if (hit.stopsWhereThePushEnds() || (cast.flipsFar || hit.leadsOn()) && hit.staggers()) {
                // What follows is drawn for somebody who is still about there.
                Stuns.staggerNear(target, hit.stunSeconds());
            } else if (hit.staggers()) {
                Stuns.stagger(target, hit.stunSeconds());
            } else if (Stuns.apply(target, hit.stunSeconds())) {
                if (hit == SpecialHit.CRASH_RAM) {
                    if (cast.carried.isEmpty()) {
                        SpecialTraces.drivesAhead(player, cast, target);
                    }
                    cast.carried.add(target);
                    return; // He goes along on the forearms first; the push comes when they open.
                }
            } else if (hit == SpecialHit.SLIDE_TOUCH) {
                return; // Pushed away and not held, he would stand too far off for the kick.
            }
        } else if (hit == SpecialHit.SLIDE_TOUCH) {
            return;
        }
        if (cast.extendsTheSeries && target == cast.staysInReach) {
            float faces = TurnRound.facesThen(player);
            pushNear(target, SpecialAims.asideToTheNextHit(cast, target, faces), from);
            if (!(target instanceof Player)) {
                // The next hit is to meet his front.
                target.lookAt(EntityAnchorArgument.Anchor.FEET, target.position().subtract(SpecialPaths.ahead(faces)));
            }
            return;
        }
        if (!hit.isHeavy()) {
            throwAway(target, patch, hit, pushOf(cast, target, hit), from, moreFollows);
        }
        if (hit.sweepsAside() && !(target instanceof Player) && Stuns.hasAHumansBody(target)) {
            // The arm whirls him round. The stagger is drawn backwards, so he looks against the way he goes, or he would glide sideways.
            target.lookAt(EntityAnchorArgument.Anchor.FEET, from);
        }
        if (hit.stunsAtAWall()) {
            cast.sentAway.add(new AgainstTheWall(target, from, Math.round(SorceryConfig.SPECIAL.shoveWallWithinSeconds.get().floatValue() * 20.0F)));
        }
    }

    /** One more in the crowd ({@link SpecialBlows#shareOf}): he keeps his feet, and stagger and push are as much smaller as the damage. */
    static void weakEffect(LivingEntity target, SpecialHit hit, float share, Vec3 from) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch != null && !Stuns.isKnockedDown(target) && patch.getStunShield() <= 0.0F) {
            staggersFor(target, share * (hit.knocksDown() ? SpecialHit.STAGGER_SECONDS : hit.stunSeconds()));
        }
        push(target, share * SorceryConfig.SPECIAL.push(hit), from);
    }

    /** The clip of the stagger cannot be shorter than it is drawn; a shorter one is Epic Fight's flinch. */
    private static void staggersFor(LivingEntity target, float seconds) {
        if (seconds < SpecialHit.STAGGER_SECONDS) {
            Stuns.apply(target, seconds);
        } else {
            Stuns.stagger(target, seconds);
        }
    }

    /** Blocks this blow sends him away. The sweep that leaves one near him sends all the others further, so that one sees at a glance who is still his. */
    static float pushOf(SpecialCast cast, LivingEntity target, SpecialHit hit) {
        return hit.sweepsAside() && cast.staysInReach != null && target != cast.staysInReach
            ? SorceryConfig.SPECIAL.sweepOthersPush.get().floatValue() : SorceryConfig.SPECIAL.push(hit);
    }

    /**
     * The push of a blow, and its way up for the few that have one.
     *
     * @param blocks    as in {@link #push}
     * @param staysNear as in {@link #pushNear}
     */
    static void throwAway(LivingEntity target, HurtableEntityPatch<?> patch, SpecialHit hit, float blocks, Vec3 from, boolean staysNear) {
        // A push is measured over the floor, which takes most of it at once. In the air nothing does.
        push(target, blocks * (hit.throwsOutOfTheAir() && HeavyImpact.isInTheAir(target) ? PUSH_IN_THE_AIR : 1.0F), from, staysNear);
        double lift = liftSpeed(target, patch, hit);
        if (lift > 0.0) {
            target.setDeltaMovement(target.getDeltaMovement().with(Direction.Axis.Y, Math.max(lift, target.getDeltaMovement().y)));
            target.hurtMarked = true;
        }
    }

    /**
     * The same, but he comes down so many blocks away, whether he is light, stands or is in the air already. A heavy one goes less far.
     */
    static void throwSoFar(ServerPlayer player, LivingEntity target, HurtableEntityPatch<?> patch, SpecialHit hit, float blocks, Vec3 from) {
        double above = target.onGround() ? 0.0 : FloorWave.floorUnder(player, target.position(), DEPTH).map(floor -> target.getY() - floor.y).orElse(DEPTH);
        double up = liftSpeed(target, patch, hit);
        target.setDeltaMovement(Vec3.ZERO);
        push(target, KillingBlowRules.pushFor(blocks, up, target.getGravity(), above), from, true);
        target.setDeltaMovement(target.getDeltaMovement().with(Direction.Axis.Y, up));
        target.hurtMarked = true;
    }

    /** He flies already: slows him so that he comes down no further than so many blocks from the player. */
    static void comesDownWithin(ServerPlayer player, LivingEntity target, float blocks) {
        Vec3 flies = target.getDeltaMovement();
        double above = target.onGround() ? 0.0 : FloorWave.floorUnder(player, target.position(), DEPTH).map(floor -> target.getY() - floor.y).orElse(DEPTH);
        double way = flies.horizontalDistance() * KillingBlowRules.blocksForTheSpeed(flies.y, target.getGravity(), above);
        double left = Math.max(0.0, blocks - target.position().subtract(player.position()).horizontalDistance());
        if (way > left) {
            target.setDeltaMovement(flies.multiply(left / way, 1.0, left / way));
            target.hurtMarked = true;
        }
    }

    /** Weight and resistance count for the way up as Epic Fight counts them for the way back. */
    private static double liftSpeed(LivingEntity target, HurtableEntityPatch<?> patch, SpecialHit hit) {
        return FightingStyleRules.liftSpeed(SorceryConfig.SPECIAL.lift(hit), target.getGravity()) * Math.min(1.0, FightingStyleRules.REFERENCE_WEIGHT / patch.getWeight())
            * (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
    }

    /** Does this blow take him off the floor, and at least half as high as it would take a zombie? */
    static boolean takesOff(LivingEntity target, SpecialHit hit) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        double wanted = FightingStyleRules.liftSpeed(SorceryConfig.SPECIAL.lift(hit), target.getGravity());
        return patch != null && wanted > 0.0 && liftSpeed(target, patch, hit) >= wanted / 2.0;
    }

    /** Throws him straight up, so many blocks high whatever he weighs. */
    static void liftUp(LivingEntity target, float blocks) {
        target.setDeltaMovement(0.0, FightingStyleRules.liftSpeed(blocks, target.getGravity()), 0.0);
        target.hurtMarked = true;
    }

    /** Where a push of this blow comes from. One to the side goes by the way the player will face ({@link TurnRound}), wherever the target stands or looks. */
    static Vec3 pushesFrom(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit) {
        if (hit.sweepsAside()) {
            return target.position().subtract(SpecialPaths.ahead(TurnRound.facesThen(patch) + (cast.toTheLeft ? -90.0F : 90.0F)));
        }
        if (!hit.throwsToTheRight()) {
            return patch.getOriginal().position();
        }
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        // It is the rush, and that one goes back too: he is about to stand behind the enemy.
        Vec3 goes = right.subtract(ahead.scale(RUSH_GOES_BACK));
        return target.position().subtract(goes);
    }

    /** Slides somebody away from a place, as many blocks as a target of a zombie's weight goes; a lighter one a little further ({@link Pushes}). */
    public static void push(LivingEntity target, float blocks, Vec3 from) {
        push(target, blocks, from, false);
    }

    /**
     * The same for a blow after which the attack goes on: whoever is lighter than a zombie goes no further than one, or the next blow
     * would meet nobody.
     */
    static void pushNear(LivingEntity target, float blocks, Vec3 from) {
        push(target, blocks, from, true);
    }

    static void push(LivingEntity target, float blocks, Vec3 from, boolean staysNear) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch == null || SpecialProtection.cannotBeBrokenOff(target)) {
            return;
        }
        float strength = staysNear ? Pushes.strengthNear(patch, blocks) : Pushes.strength(patch, blocks);
        if (strength > 0.0F) {
            patch.knockBackEntity(from, strength);
        }
    }
}
