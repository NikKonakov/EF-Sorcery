package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.FoldingSpecials;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Trickster's specials with Focus. For him the energy makes the ways longer: the top travels, the leap out of a run goes over those in front, the stomp
 * comes down where he looks, and after a kill he is at the next enemy. These are ways through and away, and hurt no more than without. Two forms are for the
 * one who is stronger than he: the kick from behind leaves him with his back turned, and the headbutt drives him into the floor in front of the Trickster.
 * <p>
 * They belong to the chase, so each has the price of a leap. The three plain leaps and the long rush have their own rules ({@link ChaseRules}), and a late
 * second impact as before.
 */
final class TricksterForms {
    private TricksterForms() {}

    /** Empty for the leaps that keep the late second impact. */
    static Optional<StrengthenedForm> of(ServerPlayer player, SpecialMove move) {
        if (move != SpecialMove.CHASE_FORWARD) {
            return of(move);
        }
        // With Focus the leaps go on by themselves ({@link LeapsGoOn}). Its form is for the leap after a kill.
        return Chasing.of(player).nextEnemy().isPresent() ? Optional.of(new GoesOnToTheNext()) : Optional.empty();
    }

    /** Those that ask nothing of the fight before them. */
    static Optional<StrengthenedForm> of(SpecialMove move) {
        return Optional.ofNullable(switch (move) {
            case CHASE_TOP -> new Travels();
            case CHASE_START -> new GoesOverThem();
            case CHASE_STOMP -> new ComesDownThere();
            case CHASE_ROUND -> new KeepsHisBack();
            case CHASE_HEADBUTT -> new DrivesHimDown();
            case CHASE_STORM -> new KicksThemAll();
            case CHASE_OFF -> new RushesBack();
            default -> null;
        });
    }

    /**
     * One that is chosen at the press and looks different from its first picture on. The way itself is what the energy gives, so it is paid when he sets
     * out, and he gets nothing back when the one he leaps at is gone by then.
     */
    private abstract static class ALeapOfItsOwn extends StrengthenedForm {
        private final float takesOff;

        private ALeapOfItsOwn(float takesOff) {
            this.takesOff = takesOff;
        }

        @Override
        final boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return false;
        }

        @Override
        final void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (carriesTheEnergy() && !cast.focusSpent && cast.part == SpecialCast.Part.MOVE && time >= takesOff) {
                pays(patch.getOriginal(), cast, price(patch.getOriginal(), cast));
            }
        }
    }

    // =====================================================================
    // Spinning Top
    // =====================================================================

    /** Out of its first turn the top sets out and travels through whoever stands in front of him. Whom a turn meets staggers and is dragged along beside it, so that the last kick finds him too. */
    static final class Travels extends StrengthenedForm {
        /** The cosine of the angle to each side in which somebody is in front of him: he can still steer. */
        private static final double AHEAD = 0.75;
        /** Blocks ahead of the player and beside his way: so near a leg drags somebody, and the way itself stays free. */
        private static final double DRAGS_AHEAD = 1.0;
        private static final double DRAGS_BESIDE = 0.9;
        /** Seconds he staggers. */
        private static final float STAGGERS = 0.4F;
        /**
         * He sets out in the tick that is nearest to the picture in which the two clips meet, and never later: the first quick kick of the ordinary one comes
         * a hundredth of a second after it, and he would kick twice.
         */
        private static final float SETS_OUT_FROM = FoldingSpecials.TOP_SETS_OUT - 0.040F;

        private boolean asked;

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return beforeTheLastBlow && !asked && timeWhenItComes(player, cast) < SETS_OUT_FROM;
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            ServerPlayer player = patch.getOriginal();
            if (cast.part == SpecialCast.Part.MOVE && !asked && time >= SETS_OUT_FROM) {
                asked = true;
                stepsBack = FloorWave.inFrontOf(player, player.position(), patch.getYRot(), SorceryConfig.STRENGTHENED.topFindsBlocks.get(), AHEAD).stream()
                    .noneMatch(other -> BlowTargets.isEnemy(player, other));
                if (carriesTheEnergy() && !Strengthened.leavesItToTheBlackFlash(player, cast) && pays(player, cast, price(player, cast)) > 0.0F) {
                    plays(patch, cast, SorcerySpecials.CHASE_TOP_TRAVELS, null);
                }
            } else if (cast.part == SpecialCast.Part.NEW && !cast.touched && time >= FoldingSpecials.TRAVEL_IS_OVER - 0.001F) {
                cast.part = SpecialCast.Part.MISSED;
                patch.playAnimationInstantly(SorcerySpecials.CHASE_TOP_MISS);
                Chasing.leapMissed(player);
            }
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (cast.part != SpecialCast.Part.NEW || !hit.leadsOn()) {
                return false;
            }
            ServerPlayer player = patch.getOriginal();
            if (Stuns.isKnockedDown(target)) {
                return true;
            }
            Stuns.apply(target, STAGGERS);
            HoldStun.seriesOver(target);
            Vec3 way = SpecialPaths.ahead(patch.getYRot());
            Vec3 to = target.position().subtract(player.position());
            Vec3 aside = new Vec3(-way.z, 0.0, way.x);
            Vec3 drag = way.scale(DRAGS_AHEAD).add(aside.scale(to.dot(aside) < 0.0 ? -DRAGS_BESIDE : DRAGS_BESIDE)).subtract(to).multiply(1.0, 0.0, 1.0);
            double blocks = Math.min(drag.length(), SorceryConfig.STRENGTHENED.topPullsBlocks.get());
            // A push goes away from the place it is given.
            SpecialEffects.pushNear(target, (float) blocks, target.position().subtract(drag));
            return true;
        }
    }

    // =====================================================================
    // Out of a run
    // =====================================================================

    /** Over whoever stands in front, onto the one he looks at ({@link LongLeap}). With nobody there beyond them it is the ordinary leap. */
    static final class GoesOverThem extends ALeapOfItsOwn {
        /** The clip lifts him so many blocks. */
        private static final double LIFTS = 2.1;

        private GoesOverThem() {
            super(LongLeap.TAKES_OFF);
        }

        @Override
        void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
            LivingEntity enemy = on && cast.outOfARun ? LongLeap.whom(patch).orElse(null) : null;
            stepsBack = enemy == null;
            if (enemy != null) {
                cast.near = SorcerySpecials.CHASE_RUN_OVER;
                cast.target = enemy;
                cast.turnsTo = enemy;
                LongLeap.tellsWhom(patch, SorcerySpecials.CHASE_RUN_OVER, enemy);
            }
        }

        @Override
        double safeFall() {
            return stepsBack ? 0.0 : LIFTS;
        }
    }

    // =====================================================================
    // Ground Stomp
    // =====================================================================

    /** Down with feet and fists where he looks ({@link StompPath#placeHeLooksAt}). The blow itself is the ordinary one. */
    static final class ComesDownThere extends ALeapOfItsOwn {
        private ComesDownThere() {
            super(0.0F);
        }

        @Override
        void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
            Vec3 place = on ? StompPath.placeHeLooksAt(patch).orElse(null) : null;
            stepsBack = place == null;
            if (place != null) {
                cast.near = SorcerySpecials.CHASE_STOMP_FAR;
                StompPath.tellsWhere(patch, SorcerySpecials.CHASE_STOMP_FAR, place);
            }
        }

        @Override
        double safeFall() {
            return stepsBack ? 0.0 : SorceryConfig.STRENGTHENED.farStompHopBlocks.get();
        }
    }

    // =====================================================================
    // Leap Forward, after a kill
    // =====================================================================

    /**
     * The enemy is dead, and the leap goes to the next one and to nobody else. It carries its energy as every leap does, as a late second impact, and like
     * every leap it costs nothing when it misses or kills by itself.
     */
    static final class GoesOnToTheNext extends StrengthenedForm {
        /** It was chosen at the press. */
        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return false;
        }

        @Override
        void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
            ServerPlayer player = patch.getOriginal();
            OptionalInt chosen = Chasing.of(player).nextEnemy();
            LivingEntity enemy = !on || chosen.isEmpty() || !(player.level().getEntity(chosen.getAsInt()) instanceof LivingEntity there) || !Chasing.canLeapTo(player, there)
                ? null : there;
            stepsBack = enemy == null;
            if (enemy != null) {
                cast.near = SorcerySpecials.CHASE_NEXT;
                cast.target = enemy;
                cast.turnsTo = enemy;
                FightLog.note(player, "The leap goes on to " + enemy.getName().getString() + ".");
            }
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            float paid = carriesTheEnergy() && !cast.focusSpent ? pays(patch.getOriginal(), cast, price(patch.getOriginal(), cast)) : 0.0F;
            if (paid > 0.0F) {
                DivergentFist.follows(patch.getOriginal(), target, paid, delay());
            }
            return false;
        }
    }

    // =====================================================================
    // Push Off
    // =====================================================================

    /**
     * Only for the press: the long rush that follows has its own rules ({@link ChaseRules#rushFollows}), and the kick itself carries its energy as a late second
     * impact. Until that kick lands the flip and the farther one with the rush look the same. Pressed later, Focus still brings the rush, out of the short flip:
     * the kick was a plain one, and only the rush is paid, as late ({@link LatePress#times}).
     */
    static final class RushesBack extends StrengthenedForm {
        /** Seconds before the end of the flip up to which a press counts. The rush begins a tick later. */
        private static final float LAST_PRESS = 0.10F;
        private static final float TICK = 0.05F;
        /** The enemy of a plain kick has been stopped for the rush. */
        private boolean hasStoppedHim;

        @Override
        void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
            stepsBack = true;
        }

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            // Whoever lies on the floor cannot be struck, and after a kill the next leap is for the next enemy.
            if (cast.part != SpecialCast.Part.MOVE || cast.laysDown || Chasing.of(player).nextEnemy().isPresent()) {
                return false;
            }
            return beforeTheLastBlow || cast.touched && SpecialMoves.hasMetSomebodyAlive(player, cast) && timeWhenItComes(player, cast) - comesIn * TICK < SorcerySpecials.CHASE_OFF.get().getTotalTime() - LAST_PRESS;
        }

        /** Until the end of the flip. */
        @Override
        boolean endsByItself() {
            return true;
        }

        /** He draws the fist back for more than half a second before he springs off, so the rush need not wait for the Focus that is on its way. */
        @Override
        boolean waitsAfterTheBlow() {
            return true;
        }

        /** The kick and the rush pay for themselves, each when it lands. */
        @Override
        int cells(SpecialCast cast) {
            return SpecialCard.ONE_CELL;
        }

        @Override
        float needs(ServerPlayer player, SpecialCast cast, boolean afterTheBlow) {
            // After the kick only the rush is left to pay for.
            return cast.touched ? SpecialCharge.priceOf(SorceryPlayers.get(player).getStyleStep(), cells(cast), true)
                : SpecialCharge.ofTheNewPart(player, cast.move, LatePress.isLate(cast));
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            comesIn = 0;
            boolean isCalled = cast.focusComesIn > 0 || cast.rushesOutOfTheShortFlip;
            if (isCalled && !hasStoppedHim && cast.touched && isInTime(patch.getOriginal(), cast, false)) {
                hasStoppedHim = true;
                Chasing.theRushFollows(patch.getOriginal());
                stopsHim(patch, time);
            }
            if (!on && cast.focusComesIn > 0 && time >= FoldingSpecials.LANDS_FROM_THE_FLIP - TICK && isInTime(patch.getOriginal(), cast, false)) {
                on = true;
                pressedLate = true;
                cast.withEnergy = true;
                SpecialMoves.focusPaysAfterAll(patch.getOriginal(), cast);
                isPressedLate(patch, cast);
            }
        }

        /** Whoever staggers from the plain kick glides five or six blocks and is free before the rush arrives. From here on the floor brakes him, and he is held. */
        private static void stopsHim(ServerPlayerPatch patch, float time) {
            float seconds = SpecialBlows.untilTheRush(patch, SorcerySpecials.CHASE_OFF.get(), time, FoldingSpecials.LANDS_FROM_THE_FLIP);
            for (LivingEntity him : List.copyOf(patch.getCurrentlyActuallyHitEntities())) {
                if (him.isAlive() && !Stuns.isKnockedDown(him)) {
                    HoldStun.goesOn(patch.getOriginal(), him, seconds);
                    Stuns.staggerNear(him, SpecialHit.CHASE_OFF.stunSeconds());
                }
            }
        }

        @Override
        void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {
            float time = SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast));
            cast.flipsFar = true;
            // From here on his foot meets somebody, or has. A clip that changes now would strike anew.
            cast.rushesOutOfTheShortFlip = cast.touched || time >= SorcerySpecials.CHASE_OFF.get().phases[0].preDelay;
            cast.rushIsLate = cast.touched && !cast.askedInTime;
            if (cast.rushesOutOfTheShortFlip) {
                return;
            }
            cast.leavesOut = time;
            // The same drawing up to here: it goes on where he is.
            patch.playAnimationSynchronized(SpecialMoves.clipOf(cast), -time);
        }
    }

    // =====================================================================
    // Kick from Behind
    // =====================================================================

    /**
     * He does not slide away: he stumbles half a step on the spot and shows the Trickster his back. In the middle of a series that one goes on there; a guard
     * looks the other way then. After the last hit, or out of a dodge, he only stays.
     */
    static final class KeepsHisBack extends StrengthenedForm {
        private boolean inTheSeries;
        private boolean landed;

        @Override
        void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
            // The leap uses up what the hit has opened, so it is asked now.
            inTheSeries = Chasing.of(patch.getOriginal()).isInTheSeries() && Chasing.nextOfTheSeries(patch) > 0;
        }

        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return !landed && !HoldStun.canBeHeld(target);
        }

        @Override
        boolean keepsThemNear() {
            return carriesTheEnergy();
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (landed || !carriesTheEnergy()) {
                return false;
            }
            landed = true;
            ServerPlayer player = patch.getOriginal();
            pays(player, cast, price(player, cast));
            if (blockBroken) {
                SpecialEffects.guardGoesDown(target);
            }
            cast.extendsTheSeries = inTheSeries;
            if (inTheSeries) {
                Chasing.seriesGoesOn(patch, cast.nextOfTheSeries);
            }
            float seconds = Math.max(SpecialBlows.untilNextBlow(patch, cast, hit), hit.stunSeconds());
            HoldStun.goesOn(player, target, seconds);
            Stuns.archTheBack(target, seconds);
            turnsHisBack(player, target);
            cast.waves.add(new WithHisBackTurned(target));
            FightLog.note(player, target.getName().getString() + " stays with his back turned" + (inTheSeries ? ", and the series goes on." : "."));
            return true;
        }

        private static void turnsHisBack(ServerPlayer player, LivingEntity target) {
            if (!(target instanceof Player)) {
                target.lookAt(EntityAnchorArgument.Anchor.FEET, target.position().scale(2.0).subtract(player.position()));
            }
        }
    }

    /** Epic Fight turns whoever a blow stuns towards the attacker. As long as this one is held by the same series he does not turn round. */
    private static final class WithHisBackTurned implements LeftBehind {
        private final LivingEntity target;

        private WithHisBackTurned(LivingEntity target) {
            this.target = target;
        }

        @Override
        public boolean runsOn(ServerPlayer player) {
            ServerPlayerPatch patch = player.isAlive() && target.isAlive() && target.level() == player.level() ? EpicFightCapabilities.getServerPlayerPatch(player) : null;
            boolean isHeld = HoldStun.stunLeft(target) > 0 && !Stuns.isKnockedDown(target);
            if (patch == null || !isHeld || SpecialMoves.moveRunning(player).filter(move -> move == SpecialMove.CHASE_ROUND).isEmpty() && !Chasing.isSeriesRunning(patch)) {
                return false;
            }
            KeepsHisBack.turnsHisBack(player, target);
            return true;
        }
    }

    // =====================================================================
    // Headbutt
    // =====================================================================

    /**
     * He goes down with him: the enemy does not fly off, his back hits the floor, and he comes up again in front of the Trickster, where the next leap or
     * hit finds him. It is what the headbutt does to whom it kills ({@link DrivenDown}), without the splash.
     */
    static final class DrivesHimDown extends StrengthenedForm {
        @Nullable
        private LivingEntity met;

        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return met == null && (!Stuns.hasAHumansBody(target) || !Stuns.canBeStunned(target) || Stuns.isKnockedDown(target) || HeavyImpact.isInTheAir(target));
        }

        @Override
        boolean keepsThemNear() {
            return carriesTheEnergy();
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (met != null || !carriesTheEnergy()) {
                return false;
            }
            met = target;
            if (blockBroken) {
                SpecialEffects.guardGoesDown(target);
            }
            // He stays at the brow and does not fly when the impact is over.
            cast.struck.removeIf(struck -> struck.target() == target);
            float seconds = SorceryConfig.HIT_STOP.impactSeconds(hit) + SpecialEffects.BOUNCES_SECONDS;
            HoldStun.halfABlow(patch.getOriginal(), target, seconds);
            Stuns.driveDown(target, seconds);
            if (!(target instanceof Player)) {
                // He falls over backwards, away from the player.
                target.lookAt(EntityAnchorArgument.Anchor.FEET, patch.getOriginal().position());
            }
            return true;
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (met != null && cast.part == SpecialCast.Part.MOVE && SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip
                    && time >= clip.clock(patch).goesOnAt() - 0.001F) {
                // It begins in the picture he is in.
                plays(patch, cast, SorcerySpecials.CHASE_HEADBUTT_KILL, null);
            }
        }

        /** His back is on the floor. */
        @Override
        void strikes(ServerPlayerPatch patch, SpecialCast cast) {
            ServerPlayer player = patch.getOriginal();
            if (met == null || !met.isAlive() || met.level() != player.level()) {
                return; // Something else has taken him, and nothing is taken for it.
            }
            float paid = pays(player, cast, price(player, cast));
            DivergentFist.strikeInAWave(player, met, SorceryPlayers.get(player).getStyleStep(), paid, true);
            FloorWave.crack(player, met.position(), SorceryConfig.SPECIAL.headbuttBrokenCrack.get());
            if (met.isAlive()) {
                HoldStun.halfABlow(player, met, SpecialEffects.BOUNCES_SECONDS);
                Stuns.bouncesUp(met, SpecialEffects.BOUNCES_SECONDS);
                Chasing.leapLanded(player, SorcerySpecials.CHASE_HEADBUTT_KILL.registryName(), true);
            }
        }

        @Override
        Protection protection(ServerPlayerPatch patch, float time) {
            return restOfTheMove(patch, time);
        }
    }

    // =====================================================================
    // Kick Storm
    // =====================================================================

    /**
     * It is still meant for one enemy, but every kick reaches those beside him too, for a small part, and the heel throws all of them onto the floor: for a
     * moment nobody in front of him stands. With one enemy alone it is the ordinary one.
     */
    static final class KicksThemAll extends StrengthenedForm {
        private final List<LivingEntity> underTheHeel = new ArrayList<>();
        private boolean asked;
        private float paid;

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return beforeTheLastBlow && !asked && SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation storm
                && timeWhenItComes(player, cast) < storm.phases[0].contact;
        }

        @Override
        void meets(ServerPlayer player, SpecialCast cast, List<LivingEntity> there, Vec3 middle, double radius) {
            if (asked) {
                return;
            }
            asked = true;
            stepsBack = there.isEmpty();
            if (carriesTheEnergy()) {
                paid = pays(player, cast, price(player, cast));
            }
        }

        @Override
        float shareOfTheOthers() {
            return (float) SorceryConfig.BALANCE.damage(DamageKey.STORM_OTHERS_SHARE);
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (!carriesTheEnergy() || hit != SpecialHit.CHASE_STORM_HEEL && target == cast.target) {
                return false;
            }
            if (hit == SpecialHit.CHASE_STORM_HEEL) {
                underTheHeel.add(target);
            } else {
                // The kicks push him nowhere: he would be out of reach before the heel comes.
                HoldStun.goesOn(patch.getOriginal(), target, SpecialBlows.untilNextBlow(patch, cast, hit));
                Stuns.apply(target, hit.stunSeconds());
            }
            return true;
        }

        /** Not while the blow is landing: the energy hurts them once more. */
        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (underTheHeel.isEmpty()) {
                return;
            }
            ServerPlayer player = patch.getOriginal();
            LivingEntity main = underTheHeel.contains(cast.target) ? cast.target : underTheHeel.getFirst();
            SharedEnergy energy = new SharedEnergy(SorceryPlayers.get(player).getStyleStep(), paid, main, DamageKey.STORM_OTHERS_SHARE);
            energy.isSharedBy(underTheHeel.size() - 1);
            paid = 0.0F;
            for (LivingEntity other : underTheHeel) {
                boolean lies = Stuns.isKnockedDown(other);
                energy.strikes(player, other);
                if (other.isAlive() && !lies) {
                    HoldStun.goesOn(player, other, SpecialEffects.BOUNCES_SECONDS);
                    Stuns.bounce(other, SpecialEffects.BOUNCES_SECONDS);
                }
            }
            underTheHeel.clear();
        }
    }
}
