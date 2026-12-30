package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.FlyingBody;
import com.sorcery.epicfightsorcery.combat.rules.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.registry.BracedSpecials;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Powerhouse's specials with Focus. He rules the ground around him, and most of these make that ground bigger; one is for a single strong enemy, and
 * one answers a shooter. The Shoulder Shove has no form and keeps its late second impact. Server only.
 */
final class PowerhouseForms {
    private PowerhouseForms() {}

    /** The energy of one of his forms that meets several: the same rule for all of them. */
    private static SharedEnergy shared(ServerPlayer player, float paid, @Nullable LivingEntity main) {
        return new SharedEnergy(SorceryPlayers.get(player).getStyleStep(), paid, main, DamageKey.WAVE_OTHERS_SHARE);
    }

    /** Deals him his part of the energy. @return may he be thrown now: it has hurt him, he lives, stands, and no picture of a Black Flash holds him */
    private static boolean givesHisShare(ServerPlayer player, SharedEnergy energy, LivingEntity other) {
        boolean lies = Stuns.isKnockedDown(other);
        boolean landed = energy.strikes(player, other).filter(DivergentFist.Impact::landed).isPresent();
        return landed && other.isAlive() && !lies && !FlashHold.isHeld(other);
    }

    /** Can the mod throw him over at all, and may it now? */
    private static boolean canBeThrown(LivingEntity target) {
        return Stuns.canBeStunned(target) && HoldStun.mayBeThrown(target);
    }

    // =====================================================================
    // Ground Blow
    // =====================================================================

    /** He tears a wave out of the floor that runs outward, further than the splash ({@link GroundWave}). With no enemy for it the blow stays ordinary. */
    static final class TearsOutAWave extends StrengthenedForm {
        private Vec3 middle = Vec3.ZERO;
        /** Blocks the wave runs; 0 until the fists are down. */
        private double reach;
        private boolean asked;
        private boolean left;

        @Override
        double widens(ServerPlayer player, SpecialCast cast, Vec3 middle, double radius) {
            float strength = CeModel.armorStrength(player.getArmorValue(), SorceryConfig.ceTuning());
            double wide = radius + SorceryConfig.SPECIAL.chargedWaveBlocks.get() * strength;
            if (!GroundWave.wouldMeet(player, middle, wide)) {
                stepsBack = true;
                return 0.0;
            }
            this.middle = middle;
            this.reach = wide;
            return SorceryConfig.SPECIAL.chargedSplashBlocks.get() * strength;
        }

        /** Whoever the blow has met waits for the wave. */
        @Override
        float untilTheNewPart(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (!(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation blow)) {
                return 0.0F;
            }
            SpecialAnimation wave = SorcerySpecials.GROUND_WAVE.get();
            return blow.clock(patch).secondsBetween(time, BracedSpecials.GROUND_BLOW_ENDS) + wave.clock(patch).secondsUntil(wave.phases[0].contact)
                + SorceryConfig.SPECIAL.chargedWaveSeconds.get().floatValue();
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (!carriesTheEnergy() || asked || !(reach > 0.0) || cast.part != SpecialCast.Part.MOVE || time < BracedSpecials.GROUND_BLOW_ENDS - 0.001F) {
                return;
            }
            asked = true;
            if (GroundWave.wouldMeet(patch.getOriginal(), middle, reach)) {
                plays(patch, cast, SorcerySpecials.GROUND_WAVE, null);
            } else {
                FightLog.note(patch.getOriginal(), "Nobody is left for a wave: he tears nothing out, and nothing is taken.");
            }
        }

        /** Whoever stands too far away for the blow is within the reach of the wave. */
        @Override
        boolean goesOnAfterAMiss(ServerPlayer player) {
            return carriesTheEnergy() && !asked && reach > 0.0 && GroundWave.wouldMeet(player, middle, reach);
        }

        /** He makes this movement only when the wave will meet somebody. */
        @Override
        boolean hasHit() {
            return true;
        }

        @Override
        void strikes(ServerPlayerPatch patch, SpecialCast cast) {
            ServerPlayer player = patch.getOriginal();
            if (left || !(reach > 0.0)) {
                return;
            }
            left = true;
            float paid = pays(player, cast, price(player, cast));
            if (paid > 0.0F) {
                cast.waves.add(new GroundWave(player, middle, reach, SorceryPlayers.get(player).getStyleStep(), paid, cast.target));
                FightLog.note(player, "The wave leaves the ground.");
            }
        }
    }

    // =====================================================================
    // Dropkick and Shoulder Shove
    // =====================================================================

    /**
     * Whom the blow sends off is the cannonball: his body knocks over everybody it flies into, and at the first of them the energy goes off. With nobody in
     * his way it goes off where he stops, at a wall or on the floor, so the form is worth its price against one enemy too. It needs somebody who flies.
     */
    static final class FliesIntoOthers extends StrengthenedForm {
        @Nullable
        private LivingEntity main;
        private boolean sent;

        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            if (main == null) {
                main = target;
            }
            return target == main && !sent && (!fliesOff(cast, target) || SpecialBlows.isGuardingAgainst(target, patch.getOriginal()));
        }

        /** The shoulder leaves him on his feet, so whoever has only just got up from a throw flies off from it all the same. */
        private static boolean fliesOff(SpecialCast cast, LivingEntity target) {
            return cast.move == SpecialMove.SHOULDER_SHOVE ? Stuns.canBeStunned(target) : canBeThrown(target);
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (carriesTheEnergy() && !sent && main != null && cast.hits > 0 && !Strengthened.leavesItToTheBlackFlash(patch.getOriginal(), cast)) {
                sent = true;
                cast.waves.add(new Cannonball(cast, main));
            }
        }
    }

    /** Whoever the dropkick or the shoulder has met, alive or dead, from the blow until he comes to rest. */
    private static final class Cannonball implements LeftBehind {
        /** Blocks round the place where he comes to rest in which the floor cracks. */
        private static final double CRACK = 1.0;

        private final SpecialCast cast;
        private final LivingEntity main;
        private final FlyingBody flight;
        @Nullable
        private SharedEnergy energy;

        private Cannonball(SpecialCast cast, LivingEntity main) {
            this.cast = cast;
            this.main = main;
            this.flight = new FlyingBody(main, main.position());
        }

        @Override
        public boolean runsOn(ServerPlayer player) {
            if (!player.isAlive()) {
                return false;
            }
            List<LivingEntity> met = flight.flies(player);
            boolean stopsAlone = flight.isOver() && main.isAlive() && main.level() == player.level();
            if (energy == null && (!met.isEmpty() || stopsAlone) && !goesOff(player, met)) {
                return false;
            }
            for (LivingEntity other : met) {
                if (givesHisShare(player, energy, other) || !energy.hasSomethingFor(other) && other.isAlive() && !FlashHold.isHeld(other)) {
                    flight.knocksOver(player, other);
                }
                HoldStun.seriesOver(other);
            }
            return !flight.isOver();
        }

        /** @param met the first ones he flies into; empty where he has come to rest without. @return false when there is no Focus for it any more */
        private boolean goesOff(ServerPlayer player, List<LivingEntity> met) {
            float paid = StrengthenedForm.pays(player, cast, StrengthenedForm.price(player, cast));
            if (!(paid > 0.0F)) {
                return false;
            }
            energy = shared(player, paid, main.isAlive() ? main : met.getFirst());
            energy.isSharedBy((int) met.stream().filter(other -> !energy.isMeantFor(other)).count());
            if (main.isAlive()) {
                energy.strikes(player, main);
            }
            if (met.isEmpty()) {
                FloorWave.crack(player, main.position(), CRACK);
            }
            FightLog.note(player, main.getName().getString() + (met.isEmpty() ? " flew into nobody: the energy goes off where he stops."
                : " is the cannonball: the energy goes off at the first one he flies into."));
            return true;
        }
    }

    // =====================================================================
    // Onto the Head, in place of the Lariat
    // =====================================================================

    /** Is somebody there whose head he can jump on out of a jump, with room above? Then with Focus the lariat becomes that ({@link AirDrop}). */
    static boolean jumpsOntoAHead(ServerPlayer player) {
        return AirDrop.canJumpOnSomebody(player, SorceryConfig.STRENGTHENED.roomAboveBlocks.get());
    }

    /**
     * One great blow against one enemy: his feet on the head, high up, and the elbow. He pays when the elbow lands, and the energy goes off under it. Like the
     * Focus of a punch it stays when the blow alone has killed him.
     */
    static final class FallsOnHisHead extends StrengthenedForm {
        private boolean wentOff;

        /** It is another move from the first picture on. */
        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return false;
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (!carriesTheEnergy() || wentOff || hit != SpecialHit.ELBOW_DROP) {
                return false;
            }
            wentOff = true;
            ServerPlayer player = patch.getOriginal();
            float paid = pays(player, cast, price(player, cast));
            // As with a punch: no second impact on a player. The jump itself is what he has paid for then.
            if (paid > 0.0F && !(target instanceof Player)) {
                DivergentFist.follows(player, target, paid, 1);
            }
            return false;
        }
    }

    // =====================================================================
    // Elbow Drop
    // =====================================================================

    /** The floor throws everybody around him up into the air. Whoever lies under the elbow gets the whole energy and stays down. */
    static final class ThrowsThemUp extends StrengthenedForm {
        /** Who has felt the splash in this tick and will fly. */
        private final Set<LivingEntity> fly = new LinkedHashSet<>();
        /** The elbow has landed, and it is not settled yet where its energy goes. */
        private boolean isDown;

        @Override
        void meets(ServerPlayer player, SpecialCast cast, List<LivingEntity> there, Vec3 middle, double radius) {
            isDown = true;
            stepsBack = there.stream().noneMatch(other -> FloorWave.distance(middle, other) > SpecialRules.FULL_BLOW_BLOCKS && BlowTargets.isEnemy(player, other)
                && flies(other));
        }

        private static boolean flies(LivingEntity other) {
            return canBeThrown(other) && !Stuns.isKnockedDown(other);
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            return carriesTheEnergy() && hit == SpecialHit.ELBOW_SPLASH && flies(target) && fly.add(target);
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (!isDown || !carriesTheEnergy()) {
                return;
            }
            isDown = false;
            ServerPlayer player = patch.getOriginal();
            if (fly.isEmpty()) {
                // The splash has killed them, or their guards have held: what he has for them goes to the one under the elbow, as late as without a form.
                if (cast.hits > 0 && cast.target != null && cast.target.isAlive() && !(cast.target instanceof Player)) {
                    float paid = pays(player, cast, price(player, cast));
                    if (paid > 0.0F) {
                        DivergentFist.follows(player, cast.target, paid, delay());
                    }
                }
                return;
            }
            LivingEntity under = cast.target != null && cast.target.isAlive() ? cast.target : fly.iterator().next();
            SharedEnergy energy = shared(player, pays(player, cast, price(player, cast)), under);
            energy.isSharedBy((int) fly.stream().filter(other -> other != under).count());
            if (!fly.contains(under)) {
                energy.strikes(player, under);
            }
            for (LivingEntity other : fly) {
                givesHisShare(player, energy, other);
                if (other.isAlive() && !FlashHold.isHeld(other) && Stuns.knockDown(other)) {
                    SpecialEffects.liftUp(other, SorceryConfig.STRENGTHENED.throwUpBlocks.get().floatValue());
                }
                HoldStun.seriesOver(other);
            }
            FightLog.note(player, "The floor throws " + fly.size() + " of them up.");
            fly.clear();
        }
    }

    // =====================================================================
    // Side Sweep
    // =====================================================================

    /**
     * The arm throws nobody off. It holds all it passes, then the hand bites, and he rakes them round in front of him into one heap, where the energy goes
     * off among them. The series goes on with the whole heap.
     */
    static final class RakesThemTogether extends StrengthenedForm {
        /**
         * Whom it takes along, in the order in which the arm has met them. In the middle of a series the one it is about comes first: the first place is
         * straight in front of him, and there the next hit cannot go past.
         */
        private final List<LivingEntity> heap = new ArrayList<>();
        private static final float TICK = 0.05F;

        private boolean asked;
        private boolean closed;
        private float before;

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return beforeTheLastBlow && !asked;
        }

        @Override
        boolean keepsThemNear() {
            return carriesTheEnergy();
        }

        /** Whoever he rakes together is in front of him then, also when nobody was as he began. */
        @Override
        void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {
            cast.extendsTheSeries = cast.mayExtend;
        }

        @Override
        void meets(ServerPlayer player, SpecialCast cast, List<LivingEntity> there, Vec3 middle, double radius) {
            if (asked || there.isEmpty()) {
                return;
            }
            asked = true;
            stepsBack = there.stream().noneMatch(other -> BlowTargets.isEnemy(player, other) && HoldStun.canBeHeld(other));
            if (carriesTheEnergy()) {
                cast.staysInReach = null;
            } else {
                // Not this way: with energy it ends the series, and without it goes on only with whoever stands in front of him.
                cast.extendsTheSeries = cast.extendsTheSeries && !on && cast.staysInReach != null;
            }
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (!carriesTheEnergy() || !HoldStun.canBeHeld(target) || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation sweep)) {
                return false;
            }
            if (blockBroken) {
                // His guard is down before he is held.
                SpecialEffects.staysOnTheSpot(target, hit);
            }
            float time = Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)));
            float seconds = sweep.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, BracedSpecials.RAKE_BITES) + BracedSpecials.RAKE_CLOSES;
            HoldStun.halfABlow(patch.getOriginal(), target, seconds);
            Stuns.whip(target, seconds, SorceryStyleHits.SHAKEN);
            heap.add(cast.extendsTheSeries && Chasing.hasStruckLast(patch.getOriginal(), target) ? 0 : heap.size(), target);
            return true;
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (heap.isEmpty() || closed) {
                return;
            }
            ServerPlayer player = patch.getOriginal();
            if (cast.part == SpecialCast.Part.MOVE) {
                if (bitesNow(patch, cast, time)) {
                    // Its first picture is the one of the sweep he is in.
                    plays(patch, cast, SpecialClips.rakeAfterTheSweep(cast.toTheLeft), null);
                    if (cast.extendsTheSeries) {
                        Chasing.seriesGoesOn(patch, cast.nextOfTheSeries);
                    }
                }
                return;
            }
            if (cast.part != SpecialCast.Part.NEW) {
                return;
            }
            heap.removeIf(other -> !other.isAlive() || other.level() != player.level());
            float ahead = TurnRound.facesThen(patch);
            for (int one = 0; one < heap.size(); one++) {
                pullsAlong(player, heap.get(one), one, ahead, PowerhouseRules.partOfTheRake(before, time, BracedSpecials.RAKE_PULLS, BracedSpecials.RAKE_CLOSES));
            }
            before = time;
            if (time >= BracedSpecials.RAKE_CLOSES - 0.001F) {
                closed = true;
                closes(patch, cast, time);
            }
        }

        /** In the last tick before his body turns: the turn belongs to the rake then, and it must not come twice. By that tick the arm has met everybody. */
        private static boolean bitesNow(ServerPlayerPatch patch, SpecialCast cast, float time) {
            return time >= BracedSpecials.RAKE_BITES - 0.001F || SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation sweep
                && sweep.clock(patch).secondsBetween(time, BracedSpecials.SWEEP_TURNS_BODY) <= TICK + 0.001F;
        }

        /** One tick round him to his place in the heap. He is moved, not teleported, so a wall stops him. */
        private static void pullsAlong(ServerPlayer player, LivingEntity other, int one, float ahead, double part) {
            if (!(part > 0.0)) {
                return;
            }
            Vec3 way = SpecialPaths.ahead(ahead);
            Vec3 to = other.position().subtract(player.position());
            PowerhouseRules.Place place = PowerhouseRules.raked(new PowerhouseRules.Place(to.dot(way), to.z * way.x - to.x * way.z), one,
                SorceryConfig.STRENGTHENED.heapBlocks.get(), part);
            Vec3 goal = player.position().add(way.scale(place.ahead())).add(new Vec3(-way.z, 0.0, way.x).scale(place.aside()));
            other.move(MoverType.SELF, new Vec3(goal.x - other.getX(), 0.0, goal.z - other.getZ()));
            // Tells the players around in this tick; the game would wait up to three.
            other.hasImpulse = true;
        }

        private void closes(ServerPlayerPatch patch, SpecialCast cast, float time) {
            ServerPlayer player = patch.getOriginal();
            if (heap.isEmpty()) {
                return;
            }
            float paid = pays(player, cast, price(player, cast));
            SharedEnergy energy = shared(player, paid, heap.getFirst());
            energy.isSharedBy(heap.size() - 1);
            float seconds = cast.extendsTheSeries && clip.get() instanceof PhasedClip rake
                ? rake.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, clip.get().getTotalTime()) : 0.0F;
            for (LivingEntity other : heap) {
                if (paid > 0.0F) {
                    energy.strikes(player, other);
                }
                if (!other.isAlive() || FlashHold.isHeld(other)) {
                    continue;
                }
                other.lookAt(EntityAnchorArgument.Anchor.FEET, player.position());
                if (seconds > 0.0F) {
                    HoldStun.goesOn(player, other, seconds);
                    Stuns.apply(other, seconds);
                } else {
                    Stuns.staggerNear(other, SpecialHit.STAGGER_SECONDS);
                    HoldStun.seriesOver(other);
                }
            }
            FightLog.note(player, "He has raked " + heap.size() + " of them into a heap.");
        }

        @Override
        Protection protection(ServerPlayerPatch patch, float time) {
            return restOfTheMove(patch, time);
        }
    }

    // =====================================================================
    // Brace and Answer
    // =====================================================================

    /**
     * Braced, he answers a shot too: it hits him as always, he does not move, and his answer cracks the floor in a line to whoever has shot and knocks him
     * over. He waits longer for it. A blow from close by he answers as without a form, and that answer carries the energy.
     */
    static final class AnswersAShot extends StrengthenedForm {
        /** A tick of the stand, which plays slower than drawn. */
        private static final float A_TICK = 0.045F;

        @Nullable
        private LivingEntity shooter;
        private boolean left;
        /** Seconds he is still to wait after the drawn stand; below 0 until it is known. */
        private float stillWaits = -1.0F;
        /** He has let go without Focus. */
        private boolean letGo;

        @Override
        boolean comesBesideABlackFlash() {
            return true;
        }

        /** As long as he waits. */
        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return cast.part == SpecialCast.Part.MOVE && cast.target == null && !letGo;
        }

        /** The blend back into the stand is a part of the wait. */
        @Override
        boolean waitsOn(float time) {
            return stillWaits >= 0.0F && time >= 0.0F && time < BracedSpecials.BRACE_LETS_GO;
        }

        /** His fist is about to meet somebody close by. */
        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return cast.part == SpecialCast.Part.ANSWER;
        }

        /** It does not go past him. */
        @Override
        boolean lets(ServerPlayerPatch patch, SpecialCast cast, DamageSource shot) {
            if (on && shooter == null && shot.is(DamageTypeTags.IS_PROJECTILE) && shot.getEntity() instanceof LivingEntity who && who.isAlive()
                    && ForearmBlock.isInFront(patch, who) && !floorTo(patch.getOriginal(), who).isEmpty()) {
                shooter = who;
            }
            return false;
        }

        @Override
        boolean standsFirm() {
            return shooter != null;
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (!on) {
                letGo |= time >= BracedSpecials.BRACE_LETS_GO - A_TICK;
                return;
            }
            ServerPlayer player = patch.getOriginal();
            if (cast.part == SpecialCast.Part.MOVE) {
                if (shooter == null) {
                    waitsLonger(patch, time);
                } else if (player.isAlive()) {
                    plays(patch, cast, SorcerySpecials.BRACE_ANSWER_STRIKE, 0.0F);
                    SpecialMoves.tellOutcome(player, cast.outcome());
                    patch.setModelYRot(SpecialPaths.yawTo(player, shooter), true);
                    FightLog.add(player, cast.move.words() + " took a shot", "It came from " + shooter.getName().getString() + ", and the answer follows.");
                }
            } else if (cast.part == SpecialCast.Part.NEW && !left && time >= BracedSpecials.ANSWER_LANDS - 0.001F) {
                left = true;
                List<Vec3> floor = shooter.isAlive() && shooter.level() == player.level() ? floorTo(player, shooter) : List.of();
                float paid = floor.isEmpty() ? 0.0F : pays(player, cast, price(player, cast));
                if (paid > 0.0F) {
                    cast.waves.add(new CrackLine(player, shooter, floor, paid));
                } else {
                    FightLog.note(player, "The floor does not crack: whoever shot is not to be reached any more. Nothing is taken.");
                }
            }
        }

        /** Shortly before he lets go he goes back into the stand. */
        private void waitsLonger(ServerPlayerPatch patch, float time) {
            if (time < BracedSpecials.BRACE_LETS_GO - A_TICK) {
                return;
            }
            stillWaits = stillWaits < 0.0F ? SorceryConfig.STRENGTHENED.stanceWaitsSeconds.get().floatValue() : stillWaits;
            // Only the stand itself comes again, not how he stamped himself into it.
            float again = BracedSpecials.BRACE_STANDS;
            float lasts = SorceryConfig.SPECIAL.braceWaitSeconds.get().floatValue()
                * (BracedSpecials.BRACE_LETS_GO - again) / (BracedSpecials.BRACE_LETS_GO - BracedSpecials.BRACE_IS_SET);
            if (stillWaits > 0.0F && lasts > 0.0F) {
                patch.playAnimationSynchronized(SorcerySpecials.BRACE,
                    -VanishRules.waitsOnFrom(stillWaits, again, BracedSpecials.BRACE_LETS_GO, lasts));
                // The blend back into the stand takes about a tick more than was left of the round before, and it is a part of the wait too.
                stillWaits = Math.max(0.0F, stillWaits - lasts - A_TICK);
            }
        }

        @Override
        boolean hasHit() {
            return true;
        }

        /**
         * The floor from him to the shooter, one place for each block, the last one under the shooter. Empty when a wall, a step of more than a block or a
         * hole is between them, when he flies, or when he is too far away.
         */
        private static List<Vec3> floorTo(ServerPlayer player, LivingEntity shooter) {
            Vec3 way = shooter.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            double blocks = way.length();
            if (!player.onGround() || blocks > SorceryConfig.STRENGTHENED.shotCrackBlocks.get() || !player.hasLineOfSight(shooter)) {
                return List.of();
            }
            List<Vec3> floor = new ArrayList<>();
            double height = player.getY();
            int steps = Math.max(1, (int) Math.ceil(blocks));
            for (int step = 1; step <= steps; step++) {
                Vec3 place = player.position().add(way.scale((double) step / steps));
                Vec3 under = FloorWave.floorUnder(player, new Vec3(place.x, height + 1.0, place.z), 2.1).orElse(null);
                if (under == null || Math.abs(under.y - height) > 1.01) {
                    return List.of();
                }
                height = under.y;
                floor.add(under);
            }
            return Math.abs(shooter.getY() - height) <= 1.01 ? floor : List.of();
        }
    }

    /** The crack on its way to the place where the shooter stood. One line and one shooter: whoever stands beside it feels nothing. */
    private static final class CrackLine implements LeftBehind {
        private static final int TICKS = 8;
        /** Blocks from the end of the line within which it still finds him. */
        private static final double FINDS = 1.0;
        /** Blocks that crack at each place, and at the end. */
        private static final int WIDE = 2;
        private static final double BURSTS = 1.5;

        private final ServerLevel level;
        private final LivingEntity shooter;
        private final List<Vec3> floor;
        private final float paid;
        private int age;

        private CrackLine(ServerPlayer owner, LivingEntity shooter, List<Vec3> floor, float paid) {
            this.level = owner.serverLevel();
            this.shooter = shooter;
            this.floor = floor;
            this.paid = paid;
        }

        @Override
        public boolean runsOn(ServerPlayer player) {
            if (!player.isAlive()) {
                return false;
            }
            if (player.level() != level) {
                StrengthenedForm.givesBack(player, paid, "He has left the place of the crack.");
                return false;
            }
            age++;
            for (int place = floor.size() * (age - 1) / TICKS; place < floor.size() * age / TICKS; place++) {
                SpecialFx.floorCracked(player, floor.get(place).subtract(0.0, 0.5, 0.0), WIDE);
            }
            if (age < TICKS) {
                return true;
            }
            Vec3 end = floor.getLast();
            FloorWave.crack(player, end, BURSTS);
            if (!shooter.isAlive() || shooter.level() != level || !FloorWave.isWithin(end, shooter, FINDS)) {
                StrengthenedForm.givesBack(player, paid, "Whoever shot is not there any more.");
                return false;
            }
            float health = shooter.getHealth();
            boolean isShaken = givesHisShare(player, shared(player, paid, shooter), shooter);
            if (shooter.getHealth() < health) {
                FlashGauge.shotAnswered(player, shooter, SpecialMove.BRACE_ANSWER);
            }
            if (isShaken || shooter instanceof Player) {
                if (canBeThrown(shooter)) {
                    Stuns.knockDown(shooter);
                } else {
                    Stuns.stagger(shooter, SpecialHit.STAGGER_SECONDS);
                }
            }
            HoldStun.seriesOver(shooter);
            return false;
        }
    }

    // =====================================================================
    // Hammer
    // =====================================================================

    /** A moment after the fists the stone shoots up out of the crater, with everybody who is still in it ({@link Geyser}). */
    static final class LeavesACrater extends StrengthenedForm {
        private Vec3 middle = Vec3.ZERO;
        private boolean asked;

        @Override
        boolean waitsAfterTheBlow() {
            return true;
        }

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return landedAt == StrengthenedRules.NEVER ? beforeTheLastBlow
                : cast.hits > 0 && !Geyser.enemiesIn(player, middle).isEmpty();
        }

        /** No enemy, as a golem in peace, and none beside him either. */
        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return landedAt != StrengthenedRules.NEVER && Geyser.enemiesIn(patch.getOriginal(), middle).isEmpty();
        }

        @Override
        void meets(ServerPlayer player, SpecialCast cast, List<LivingEntity> there, Vec3 middle, double radius) {
            this.middle = middle;
            this.landedAt = now(player);
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            ServerPlayer player = patch.getOriginal();
            if (!carriesTheEnergy() || asked || landedAt == StrengthenedRules.NEVER || cast.hits == 0 || Strengthened.leavesItToTheBlackFlash(player, cast)) {
                return;
            }
            asked = true;
            float paid = Geyser.enemiesIn(player, middle).isEmpty() ? 0.0F : pays(player, cast, price(player, cast));
            if (paid > 0.0F) {
                cast.waves.add(new Geyser(player, middle, cast.target, paid, landedAt));
            } else {
                FightLog.note(player, "Nobody is left in the crater: no stone comes. Nothing is taken.");
            }
        }
    }

    /**
     * The stone that shoots up out of the crater of the Hammer. Its edge is seen from the first tick on, so whoever is not held there can walk out. It
     * belongs to the place, whatever the player does meanwhile.
     */
    private static final class Geyser implements LeftBehind {
        private final ServerLevel level;
        private final Vec3 middle;
        @Nullable
        private final LivingEntity main;
        private final float paid;
        private final long eruptsAt;

        /** @param landedAt the game time of the blow: a Focus that was pressed late makes the stone come no later */
        private Geyser(ServerPlayer owner, Vec3 middle, @Nullable LivingEntity main, float paid, long landedAt) {
            this.level = owner.serverLevel();
            this.middle = middle;
            this.main = main;
            this.paid = paid;
            this.eruptsAt = landedAt + Math.round(SorceryConfig.STRENGTHENED.geyserSeconds.get() * 20.0);
            int ticks = (int) (eruptsAt - StrengthenedForm.now(owner));
            if (ticks > 0) {
                SpecialFx.energyStands(owner, middle, SorceryConfig.STRENGTHENED.craterBlocks.get(), ticks);
            }
        }

        private static List<LivingEntity> enemiesIn(ServerPlayer player, Vec3 middle) {
            return FloorWave.touchedFromTheMiddle(player, middle, SorceryConfig.STRENGTHENED.craterBlocks.get()).stream()
                .filter(other -> BlowTargets.isEnemy(player, other)).toList();
        }

        @Override
        public boolean runsOn(ServerPlayer player) {
            if (!player.isAlive() || player.level() != level) {
                return false;
            }
            if (StrengthenedForm.now(player) < eruptsAt) {
                return true;
            }
            List<LivingEntity> there = enemiesIn(player, middle);
            if (there.isEmpty()) {
                StrengthenedForm.givesBack(player, paid, "Nobody is left in the crater.");
                return false;
            }
            LivingEntity under = there.contains(main) ? main : there.getFirst();
            SharedEnergy energy = shared(player, paid, under);
            energy.isSharedBy(there.size() - 1);
            FloorWave.crack(player, middle, SorceryConfig.STRENGTHENED.craterBlocks.get());
            for (LivingEntity other : there) {
                energy.strikes(player, other);
                // Whom the fists have thrown down still lies there: the stone takes him along, and that is no second throw.
                if (other.isAlive() && !FlashHold.isHeld(other) && (Stuns.isKnockedDown(other) || canBeThrown(other) && Stuns.knockDown(other))) {
                    SpecialEffects.liftUp(other, SorceryConfig.STRENGTHENED.throwUpBlocks.get().floatValue());
                }
                HoldStun.seriesOver(other);
            }
            FightLog.note(player, "Stone shoots up out of the crater under " + there.size() + " of them.");
            return false;
        }
    }

    /** The form of this special with Focus; empty for a move of another style. */
    static Optional<StrengthenedForm> of(SpecialCast cast) {
        return switch (cast.move) {
            case GROUND_BLOW -> Optional.of(new TearsOutAWave());
            case DROPKICK, SHOULDER_SHOVE -> Optional.of(new FliesIntoOthers());
            case ELBOW_DROP -> Optional.of(cast.air == AirDropRules.Way.STOMP ? new FallsOnHisHead() : new ThrowsThemUp());
            case SIDE_SWEEP -> Optional.of(new RakesThemTogether());
            case BRACE_ANSWER -> Optional.of(new AnswersAShot());
            case HAMMER -> Optional.of(new LeavesACrater());
            case null, default -> Optional.empty();
        };
    }
}
