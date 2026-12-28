package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.BlowTargets;
import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.DamageKey;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.StepInSpecials;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Brawler's specials with Focus. He fights one enemy at a time and without a pause: most of these keep him on that enemy or carry the series on.
 * Server only.
 */
final class BrawlerForms {
    private BrawlerForms() {}

    /** A form about the first enemy its blow has met; for all others the special stays what it is. After that blow Focus may still be pressed for a while where something follows it. */
    private abstract static class AboutOne extends StrengthenedForm {
        @Nullable LivingEntity met;
        long landedAt = StrengthenedRules.NEVER;
        /** He lay on the floor already, or was off his feet, when the blow met him. */
        boolean lay;

        @Override
        boolean waitsAfterTheBlow() {
            return true;
        }

        @Override
        final boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return landedAt == StrengthenedRules.NEVER ? beforeTheLastBlow
                : cast.part == SpecialCast.Part.MOVE && met.isAlive() && StrengthenedRules.isInTime(whenItComes(player), landedAt, lateSeconds(player, cast))
                    && mayStillCome(player, cast) && isOfUseAfterTheBlow(player, cast);
        }

        private boolean isOfUseAfterTheBlow(ServerPlayer player, SpecialCast cast) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            return !WhenFocusCounts.isForTheFollowUpAlone(player) || patch != null && !isUselessOn(patch, cast, met);
        }

        /** The blow has landed, and a late press is in time: has the moment for the new part not gone by? */
        boolean mayStillCome(ServerPlayer player, SpecialCast cast) {
            return true;
        }

        @Override
        final boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (met != null) {
                return cast.part == SpecialCast.Part.NEW && target == met && landsAgain(patch, cast, hit);
            }
            met = target;
            landedAt = now(patch.getOriginal());
            lay = Stuns.isKnockedDown(target);
            return carriesTheEnergy() && begins(patch, cast, blockBroken);
        }

        /** A blow of the new part has landed on him. @return true when the form has done to him what the blow does */
        boolean landsAgain(ServerPlayerPatch patch, SpecialCast cast, SpecialHit hit) {
            return false;
        }

        /** The blow has landed with Focus. @return true when the form has done to him what the blow does */
        boolean begins(ServerPlayerPatch patch, SpecialCast cast, boolean blockBroken) {
            return false;
        }

        @Override
        final void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {
            if (landedAt == StrengthenedRules.NEVER) {
                return; // The blow is still on its way: the same as pressed before.
            }
            if (isUselessOn(patch, cast, met)) {
                stepsBack = true;
                ServerPlayer player = patch.getOriginal();
                DivergentFist.follows(player, met, pays(player, cast, price(player, cast)), StrengthenedRules.ticksLeft(delay(), now(player), landedAt));
            } else {
                beginsLate(patch, cast);
            }
        }

        /** The blow has done its ordinary work already. */
        void beginsLate(ServerPlayerPatch patch, SpecialCast cast) {}

        final boolean isThere(ServerPlayer player) {
            return met != null && met.isAlive() && met.level() == player.level();
        }
    }

    /** What a form has started as a move of its own ({@link SpecialMoves#goesOnAs}): it is paid, and no press changes it. */
    private static class AlreadyPaid extends StrengthenedForm {
        /** So many blocks of a fall do not hurt him, because the move before has lifted him. */
        private final double safeFall;

        private AlreadyPaid(double safeFall) {
            this.on = true;
            this.safeFall = safeFall;
        }

        @Override
        double safeFall() {
            return safeFall;
        }

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return false;
        }
    }

    // =====================================================================
    // Final Blow
    // =====================================================================

    /**
     * The enemy does not fly. He folds over the fist, and as late as a second impact the energy bursts out of his back and meets whoever stands behind
     * him. It looks different from the ordinary one at the touch, so Focus counts only before.
     */
    static final class BurstsThrough extends StrengthenedForm {
        private boolean landed;

        @Override
        boolean wantsToTear(SpecialCast cast, LivingEntity target) {
            return !landed;
        }

        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return !landed && !HoldStun.canBeHeld(target);
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (landed || !carriesTheEnergy()) {
                return false;
            }
            landed = true;
            ServerPlayer player = patch.getOriginal();
            if (blockBroken) {
                // His guard is down before he is held.
                SpecialEffects.staysOnTheSpot(target, hit);
            }
            cast.struck.removeIf(struck -> struck.target() == target);
            Vec3 way = SpecialPaths.ahead(TurnRound.facesThen(patch));
            float seconds = delay() / 20.0F;
            HoldStun.halfABlow(player, target, seconds);
            Stuns.whip(target, seconds, SorcerySpecials.FOLDED_OVER_THE_HOOK);
            if (!(target instanceof Player)) {
                // The clip gives half a block backwards, and that is to be along the line of the fist.
                target.lookAt(EntityAnchorArgument.Anchor.FEET, target.position().subtract(way));
            }
            // From here on the burst has him, whatever becomes of the clip.
            boolean isTorn = cast.torn.remove(target);
            cast.waves.add(new Burst(player, target, isTorn, way, pays(player, cast, price(player, cast)), delay()));
            FightLog.note(player, target.getName().getString() + " folds over the fist. The energy goes on through him.");
            return true;
        }
    }

    /** The energy on its way through him. It keeps the direction of the fist and starts wherever he is by then. */
    private static final class Burst implements LeftBehind {
        /** Blocks the others are pushed on, and he with them. */
        private static final float PUSHES = 1.0F;
        /** How high on him it comes out, as a share of his height. */
        private static final double MIDDLE = 0.6;

        private final ServerLevel level;
        private final LivingEntity main;
        /** He is tiny, and the burst tears him apart ({@link TornApart}). */
        private final boolean isTorn;
        private final Vec3 way;
        private final float paid;
        /** Where he was seen last. */
        private Vec3 place;
        private int ticksLeft;

        private Burst(ServerPlayer owner, LivingEntity main, boolean isTorn, Vec3 way, float paid, int ticksLeft) {
            this.level = owner.serverLevel();
            this.main = main;
            this.isTorn = isTorn;
            this.way = way;
            this.paid = paid;
            this.place = main.position();
            this.ticksLeft = ticksLeft;
        }

        @Override
        public boolean runsOn(ServerPlayer player) {
            if (isTorn && (!player.isAlive() || player.level() != level)) {
                TornApart.diesAlone(main);
            }
            if (!player.isAlive()) {
                return false;
            }
            if (player.level() != level) {
                StrengthenedForm.givesBack(player, paid, "He has left the place of the burst.");
                return false;
            }
            boolean isThere = main.isAlive() && main.level() == level;
            if (isThere) {
                place = main.position();
            }
            if (--ticksLeft > 0) {
                return true;
            }
            bursts(player, isThere);
            return false;
        }

        private void bursts(ServerPlayer player, boolean heIsThere) {
            List<LivingEntity> behind = behindHim(player);
            if (!heIsThere && behind.isEmpty()) {
                StrengthenedForm.givesBack(player, paid, "Nobody is left for the burst.");
                return;
            }
            LivingEntity meant = heIsThere ? main : behind.getFirst();
            SharedEnergy energy = new SharedEnergy(SorceryPlayers.get(player).getStyleStep(), paid, meant, DamageKey.BURST_OTHERS_SHARE);
            energy.isSharedBy((int) behind.stream().filter(other -> other != meant).count());
            if (heIsThere) {
                strikes(player, energy, main, false);
                if (isTorn) {
                    TornApart.tears(player, main, way, false);
                }
            }
            behind.forEach(other -> strikes(player, energy, other, true));
            SpecialFx.burstsThrough(player, place.add(0.0, main.getBbHeight() * MIDDLE, 0.0), way, SorceryConfig.STRENGTHENED.burstBlocks.get(), SorceryConfig.STRENGTHENED.burstWideBlocks.get());
        }

        private List<LivingEntity> behindHim(ServerPlayer player) {
            double length = SorceryConfig.STRENGTHENED.burstBlocks.get();
            double widest = SorceryConfig.STRENGTHENED.burstWideBlocks.get();
            return FloorWave.touchedFromTheMiddle(player, place, length).stream().filter(other -> other != main && BlowTargets.isEnemy(player, other))
                .filter(other -> {
                    Vec3 to = other.position().subtract(place);
                    return StrengthenedRules.isInTheBurst(to.dot(way), Math.abs(to.x * way.z - to.z * way.x), other.getBbWidth() / 2.0, length, widest);
                }).toList();
        }

        /** @param falls the others are thrown over; he whom the fist has met keeps his feet and is still there for the next hit */
        private void strikes(ServerPlayer player, SharedEnergy energy, LivingEntity other, boolean falls) {
            // Whoever lies already takes the damage and stays down.
            boolean lies = Stuns.isKnockedDown(other);
            boolean landed = energy.strikes(player, other).filter(DivergentFist.Impact::landed).isPresent();
            if (landed && other.isAlive() && !lies) {
                if (falls && HoldStun.mayBeThrown(other)) {
                    Stuns.knockDown(other);
                } else {
                    Stuns.staggerNear(other, SpecialHit.STAGGER_SECONDS);
                }
                SpecialEffects.pushNear(other, PUSHES, other.position().subtract(way));
            }
            HoldStun.seriesOver(other);
        }
    }

    // =====================================================================
    // Rising Knee
    // =====================================================================

    /**
     * Three quick blows follow at the same enemy: the hook under the ribs, the fist from above, the one under the chin. None of them throws him, and the next
     * hit of the series finds him there. It needs somebody who can be held.
     */
    static final class ThreeBlows extends AboutOne {
        /** Blocks to the enemy's middle up to which the blows follow; somebody has taken him away when he is further off. */
        private static final double IS_NEAR = 2.5;
        /** Blocks he gives way after the knee, so that there is room for the hook. */
        private static final float MAKES_ROOM = 0.15F;
        /** Seconds from any picture in which the knee is up into the first one of the blows. */
        private static final float LATE_BLEND = 0.05F;

        private boolean asked;

        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return !HoldStun.canBeHeld(target) || Stuns.isKnockedDown(target);
        }

        @Override
        boolean mayStillCome(ServerPlayer player, SpecialCast cast) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (asked || patch == null || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation knee)) {
                return false;
            }
            // The clip creeps through the impact and stands in the struck pose, so its own seconds say nothing of how long the knee stays up.
            float time = Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)));
            return time < StepInSpecials.KNEE_COMES_DOWN && knee.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, StepInSpecials.KNEE_COMES_DOWN) > comesIn / 20.0F;
        }

        @Override
        float untilTheNewPart(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (cast.part != SpecialCast.Part.MOVE || !carriesTheEnergy() || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation knee)) {
                return 0.0F;
            }
            SpecialAnimation blows = SorcerySpecials.KNEE_BLOWS.get();
            return knee.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, Math.max(time, StepInSpecials.BLOWS_FOLLOW))
                + blows.clock(patch).after(BlowOutcome.MISSED).secondsUntil(blows.phases[0].contact);
        }

        @Override
        void beginsLate(ServerPlayerPatch patch, SpecialCast cast) {
            HoldStun.halfABlow(patch.getOriginal(), met, untilTheNewPart(patch, cast, Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)))));
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            ServerPlayer player = patch.getOriginal();
            // The impact of the knee is over once nobody hangs on it any more.
            if (!carriesTheEnergy() || asked || met == null || cast.part != SpecialCast.Part.MOVE || !cast.struck.isEmpty() || time < StepInSpecials.BLOWS_FOLLOW - 0.001F) {
                return;
            }
            asked = true;
            // Held up to the limit by the knee itself he must get his turn: the blows would only push him about.
            if (!isThere(player) || player.distanceTo(met) > IS_NEAR || isUselessOn(patch, cast, met) || !(pays(player, cast, price(player, cast)) > 0.0F)) {
                return;
            }
            cast.target = met;
            cast.isForHimAlone = true;
            // Out of the picture in which the two clips meet nothing has to be blended.
            plays(patch, cast, SorcerySpecials.KNEE_BLOWS, time < StepInSpecials.BLOWS_FOLLOW + 0.05F ? null : LATE_BLEND);
            patch.setModelYRot(SpecialPaths.yawTo(player, met), true);
            SpecialEffects.pushNear(met, MAKES_ROOM, player.position());
            FightLog.note(player, "Three blows at " + met.getName().getString() + " follow.");
        }

        /** His body goes the way of each fist, and he is driven to where the next one meets him; the last leaves him in front for the next hit of the series. */
        @Override
        boolean landsAgain(ServerPlayerPatch patch, SpecialCast cast, SpecialHit hit) {
            if (Stuns.isKnockedDown(met)) {
                return true; // Somebody else has felled him.
            }
            ServerPlayer player = patch.getOriginal();
            float next = SpecialBlows.untilNextBlow(patch, cast, hit);
            if (next > 0.0F) {
                HoldStun.goesOn(player, met, next);
            }
            boolean isHeld = Stuns.whip(met, hit.stunSeconds(), switch (hit) {
                case KNEE_HOOK -> SorceryStyleHits.WHIRLED_TO_HIS_LEFT;
                case KNEE_FIST_DOWN -> SorceryStyleHits.DRIVEN_TO_HIS_KNEES;
                default -> SorceryStyleHits.HEAD_THROWN_BACK;
            });
            Vec3 way = SpecialPaths.ahead(patch.getYRot());
            if (!(met instanceof Player)) {
                // The pictures are drawn for somebody who looks at the fists.
                met.lookAt(EntityAnchorArgument.Anchor.FEET, met.position().subtract(way));
            }
            if (isHeld) {
                SpecialEffects.pushNear(met, SorceryConfig.SPECIAL.push(hit), met.position().subtract(way));
            }
            if (!(next > 0.0F)) {
                HoldStun.seriesOver(met);
            }
            return true;
        }
    }

    /** From the knee to the end of the series light blows do not break him off ({@link SpecialProtection#isSteady}). It is about him, so a golem changes nothing. The test menu alone has it ({@link KneeBlows}). */
    static final class StaysSteady extends AboutOne {
        /** After the last hit no series goes on, and there is nothing to be steady for. Steady already, he gets no more of it. */
        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return !cast.extendsTheSeries || SpecialProtection.isSteady(patch.getOriginal());
        }

        @Override
        boolean begins(ServerPlayerPatch patch, SpecialCast cast, boolean blockBroken) {
            getsSteady(patch.getOriginal(), cast);
            return false;
        }

        @Override
        void beginsLate(ServerPlayerPatch patch, SpecialCast cast) {
            getsSteady(patch.getOriginal(), cast);
        }

        private void getsSteady(ServerPlayer player, SpecialCast cast) {
            if (!SpecialProtection.isSteady(player) && pays(player, cast, price(player, cast)) > 0.0F) {
                cast.waves.add(new Steady());
                FightLog.note(player, "Light blows do not break him off until the series is over.");
            }
        }
    }

    /** It goes with him from clip to clip and ends with the series. */
    static final class Steady implements LeftBehind {
        /** Between two clips of a series there may be a tick in which neither plays. */
        private static final int WAITS_TICKS = 3;
        /** The clients are told again after so many ticks, and see it for a few more, so that a late message makes no gap. */
        private static final int GLOWS_EVERY = 4;
        private static final int GLOWS_ON = 4;

        private int over;
        private int age;

        @Override
        public boolean runsOn(ServerPlayer player) {
            ServerPlayerPatch patch = player.isAlive() ? EpicFightCapabilities.getServerPlayerPatch(player) : null;
            if (patch == null) {
                return false;
            }
            over = Chasing.isSeriesRunning(patch) ? 0 : over + 1;
            if (over > WAITS_TICKS) {
                FightLog.note(player, "The series is over: any blow breaks him off again.");
                SpecialFx.isSteady(player, 0);
                return false;
            }
            if (age++ % GLOWS_EVERY == 0) {
                SpecialFx.isSteady(player, GLOWS_EVERY + GLOWS_ON);
            }
            return true;
        }
    }

    // =====================================================================
    // Rising Uppercut
    // =====================================================================

    /** At the top the Air Kick follows by itself. It needs an enemy who flies up with him, and room over both. */
    static final class KicksAtTheTop extends AboutOne {
        /** How far off he may be up there: the kick finds him by itself from about two blocks and has a little more to go. */
        private static final double IS_NEAR = 4.0;
        /** Blocks away at which a slime comes down: nothing holds one in the air, and as light as it is the blow alone would send it out of reach. */
        private static final float SLIMES_STAY = 0.5F;

        /** The uppercut is itself the new part of another special, which has asked for the room and paid for both. */
        private final boolean isPaid;

        KicksAtTheTop(boolean isPaid) {
            this.isPaid = isPaid;
            this.on = isPaid;
        }

        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            if (met != null && target != met) {
                return false; // A tiny one on the way to him ({@link TornApart}).
            }
            ServerPlayer player = patch.getOriginal();
            return !Stuns.canBeStunned(target) && !fliesWithoutAFlinch(target) || met == null && (SpecialBlows.isGuardingAgainst(target, player) || !SpecialPaths.hasRoomAbove(player) || !SpecialPaths.hasRoomAbove(target));
        }

        @Override
        boolean mayStillCome(ServerPlayer player, SpecialCast cast) {
            // Until the impact is over he has not taken off yet.
            return !cast.struck.isEmpty() || HeavyImpact.isInTheAir(met);
        }

        @Override
        boolean wantsToTear(SpecialCast cast, LivingEntity target) {
            return met == null && target == cast.target;
        }

        /** A slime or a chicken has no flinch, but it flies as everybody else, and the kick meets it. */
        private static boolean fliesWithoutAFlinch(LivingEntity target) {
            return Stuns.onlyStandsStill(target) && SpecialEffects.takesOff(target, SpecialHit.RISING_UPPERCUT);
        }

        @Override
        float throwsSoFar(LivingEntity target) {
            return target == met && Stuns.onlyStandsStill(target) ? SLIMES_STAY : 0.0F;
        }

        /** Whoever has a fall to play is busy with it until the kick. A slime would be free at once, and hurt him by its touch. */
        @Override
        float untilTheNewPart(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (met == null || !Stuns.onlyStandsStill(met) || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation leap)) {
                return 0.0F;
            }
            SpecialAnimation kick = SorcerySpecials.AIR_KICK.get();
            return leap.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, Math.max(time, StepInSpecials.UPPERCUT_AT_THE_TOP))
                + kick.clock(patch).after(BlowOutcome.MISSED).secondsUntil(kick.phases[0].contact);
        }

        @Override
        void beginsLate(ServerPlayerPatch patch, SpecialCast cast) {
            // Once he flies a hold would take the flight away.
            if (Stuns.onlyStandsStill(met) && cast.struck.stream().anyMatch(struck -> struck.target() == met)) {
                HoldStun.halfABlow(patch.getOriginal(), met, untilTheNewPart(patch, cast, Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)))));
            }
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            ServerPlayer player = patch.getOriginal();
            if (!carriesTheEnergy() || cast.part != SpecialCast.Part.MOVE || time < StepInSpecials.UPPERCUT_AT_THE_TOP - 0.001F || !isThere(player)
                    || !HeavyImpact.isInTheAir(met) || player.distanceTo(met) > IS_NEAR) {
                return;
            }
            if (isPaid || pays(player, cast, price(player, cast)) > 0.0F) {
                SpecialMoves.goesOnAs(patch, SpecialMove.AIR_KICK, met, 0.0F, new AlreadyPaid(SorceryConfig.SPECIAL.uppercutHeight.get()));
                player.resetFallDistance();
            }
        }
    }

    // =====================================================================
    // Liver Blow
    // =====================================================================

    /**
     * He goes on round him: the same slip and hook again, from where the first one has taken him, and the second meets the back. Then the series goes on.
     * It needs the way round to be free, and somebody whom a hook holds there.
     */
    static final class HooksTwice extends AboutOne {
        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return !HoldStun.canBeHeld(target) && met == null || !hasTheWay(patch, cast);
        }

        private static boolean hasTheWay(ServerPlayerPatch patch, SpecialCast cast) {
            return SpecialPaths.hasTheWay(SpecialMove.LIVER_BLOW, patch.getOriginal(), TurnRound.facesThen(patch), cast.toTheLeft, false);
        }

        @Override
        boolean mayStillCome(ServerPlayer player, SpecialCast cast) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            // The second hook begins when he has turned. A tick to spare: a Focus that comes in the very tick of it is too late.
            return patch != null && !TurnRound.hasTurned(patch) && (comesIn == 0 || untilHeHasTurned(patch, cast) > (comesIn + 1) / 20.0F);
        }

        /** He folds over the hook as always, but is not turned to the player: his back is to be there for the second one. */
        @Override
        boolean begins(ServerPlayerPatch patch, SpecialCast cast, boolean blockBroken) {
            float seconds = untilTheSecondHook(patch, cast);
            HoldStun.halfABlow(patch.getOriginal(), met, seconds);
            Stuns.whip(met, seconds, SorcerySpecials.FOLDED_OVER_THE_HOOK);
            return true;
        }

        @Override
        void beginsLate(ServerPlayerPatch patch, SpecialCast cast) {
            HoldStun.halfABlow(patch.getOriginal(), met, untilTheSecondHook(patch, cast));
        }

        private static float untilTheSecondHook(ServerPlayerPatch patch, SpecialCast cast) {
            if (!(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
                return SpecialHit.STAGGER_SECONDS;
            }
            return untilHeHasTurned(patch, cast) + clip.clock(patch).after(BlowOutcome.MISSED).secondsUntil(clip.phases[0].contact);
        }

        private static float untilHeHasTurned(ServerPlayerPatch patch, SpecialCast cast) {
            if (!(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
                return 0.0F;
            }
            float time = Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)));
            float turned = TurnRound.of(clip).map(TurnRound.Turn::bodyAt).orElse(clip.getTotalTime());
            return clip.clock(patch).after(BlowOutcome.HIT).secondsBetween(time, Math.max(time, turned));
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            ServerPlayer player = patch.getOriginal();
            // Only now does his body look at the enemy from the side the drawing has taken him to.
            if (!carriesTheEnergy() || cast.part != SpecialCast.Part.MOVE || !TurnRound.hasTurned(patch) || !isThere(player) || !hasTheWay(patch, cast)) {
                return;
            }
            // Has the first hook filled the gauge, then the second one is a Black Flash, and the Focus stays.
            if (Strengthened.leavesItToTheBlackFlash(player, cast) || pays(player, cast, price(player, cast)) > 0.0F) {
                // For the second hook a press after the first one is a press before its blow.
                cast.energyCameAfterTheBlow &= !Strengthened.makesTheSecondHookABlackFlash(player, cast);
                SpecialMoves.goesOnAs(patch, SpecialMove.LIVER_BLOW, met, 0.0F, new FromBehind());
            }
        }
    }

    /** The second hook. Whoever has his back to it arches away from the fist, and the next hit of the series finds him there. */
    private static final class FromBehind extends AlreadyPaid {
        private FromBehind() {
            super(0.0);
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            ServerPlayer player = patch.getOriginal();
            float next = SpecialBlows.untilNextBlow(patch, cast, hit);
            if (next > 0.0F) {
                HoldStun.goesOn(player, target, next);
            }
            float seconds = SorceryConfig.HIT_STOP.impactSeconds(hit) + hit.stunSeconds();
            if (SpecialEffects.hasHisBackTo(target, player.position())) {
                Stuns.archTheBack(target, seconds);
            } else {
                Stuns.whip(target, seconds, SorcerySpecials.FOLDED_OVER_THE_HOOK);
            }
            if (!(next > 0.0F)) {
                HoldStun.seriesOver(target);
            }
            return true;
        }
    }

    // =====================================================================
    // Air Kick
    // =====================================================================

    /**
     * He kicks the enemy off and is after him: once he has landed he lunges, and both fists meet him when he comes down on his feet. Whoever does not fly,
     * a golem for example, gets the fists where he stands. With nobody he can get to, the kick stays alone and nothing is taken.
     */
    static final class LungesAfterHim extends AboutOne {
        /** How much higher or lower the enemy may be, and how deep the floor may lie where the lunge ends. */
        private static final double LEVEL = 2.0;
        private static final double FLOOR = 2.5;
        /** Blocks the kick sends him off. An ordinary one takes somebody light, or off the floor already, further than any lunge goes. */
        private static final float SENT_OFF = 4.5F;

        private boolean asked;

        @Override
        float throwsSoFar(LivingEntity target) {
            return target == met ? SENT_OFF : 0.0F;
        }

        @Override
        boolean mayStillCome(ServerPlayer player, SpecialCast cast) {
            return !asked;
        }

        @Override
        boolean begins(ServerPlayerPatch patch, SpecialCast cast, boolean blockBroken) {
            return !lay && HoldStun.canBeHeld(met) && isKickedOff(patch, 0.0F);
        }

        @Override
        void beginsLate(ServerPlayerPatch patch, SpecialCast cast) {
            // Whom the kick has only staggered must get his turn, so he keeps that.
            if (!lay && Stuns.isKnockedDown(met) && Stuns.hasAHumansBody(met)) {
                HoldStun.throwTakenBack(met);
                isKickedOff(patch, StepInSpecials.kickedOffSince((now(patch.getOriginal()) - landedAt) / 20.0F));
            }
            if (cast.struck.stream().noneMatch(struck -> struck.target() == met)) {
                // He flies already, as far as an ordinary kick sends him.
                SpecialEffects.comesDownWithin(patch.getOriginal(), met, SENT_OFF + 1.0F);
            }
        }

        /** In place of the fall onto his back. @return false for whoever has no body for it: then he flies as from the ordinary kick */
        private boolean isKickedOff(ServerPlayerPatch patch, float from) {
            ServerPlayer player = patch.getOriginal();
            if (!Stuns.hasAHumansBody(met)) {
                return false;
            }
            HoldStun.halfABlow(player, met, StepInSpecials.UNTIL_THE_FISTS);
            if (!Stuns.kickOff(met, StepInSpecials.UNTIL_THE_FISTS, from)) {
                return false;
            }
            if (!(met instanceof Player)) {
                met.lookAt(EntityAnchorArgument.Anchor.FEET, player.position());
            }
            return true;
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            ServerPlayer player = patch.getOriginal();
            if (cast.part == SpecialCast.Part.NEW) {
                if (time <= StepInSpecials.LUNGE_TAKES_OFF) {
                    // He still flies: as long as the feet are on the floor the Brawler keeps him in front.
                    cast.tookOff = player.position();
                    if (isThere(player)) {
                        patch.setModelYRot(SpecialPaths.yawTo(player, met), true);
                    }
                }
                return;
            }
            if (!carriesTheEnergy() || asked || met == null || cast.part != SpecialCast.Part.MOVE || time < StepInSpecials.AIR_KICK_LANDS - 0.001F
                    || !player.onGround()) {
                return;
            }
            asked = true;
            if (!isThere(player) || !mayLungeAt(player, met) || !(pays(player, cast, price(player, cast)) > 0.0F)) {
                FightLog.note(player, "No lunge follows: the enemy is too far away or not to be reached. Nothing is taken.");
                HoldStun.seriesOver(met);
                return;
            }
            cast.target = met;
            cast.tookOff = player.position();
            plays(patch, cast, SorcerySpecials.AIR_KICK_LUNGE, 0.0F);
            patch.setModelYRot(SpecialPaths.yawTo(player, met), true);
            FightLog.note(player, "The lunge at " + met.getName().getString() + " follows.");
        }

        /** Straight at him, with nobody and nothing between them and a floor to land on. */
        private static boolean mayLungeAt(ServerPlayer player, LivingEntity enemy) {
            double blocks = enemy.position().subtract(player.position()).horizontalDistance();
            if (Math.abs(enemy.getY() - player.getY()) > LEVEL || blocks > SorceryConfig.STRENGTHENED.lungeBlocks.get() || !player.hasLineOfSight(enemy)) {
                return false;
            }
            float yaw = SpecialPaths.yawTo(player, enemy);
            Vec3 lands = player.position().add(SpecialPaths.ahead(yaw).scale(Math.max(0.0, blocks - StepInSpecials.LUNGE_STANDS_OFF)));
            return FloorWave.floorUnder(player, lands, FLOOR).isPresent()
                && SpecialPaths.whoIsAhead(player, yaw, blocks + 1.0).filter(first -> first.who() == enemy).isPresent();
        }
    }

    /** The same for this player: the test menu may have the older form of the knee. */
    static Optional<StrengthenedForm> of(ServerPlayer player, SpecialMove move) {
        return move == SpecialMove.KNEE_UP && KneeBlows.isOffForTest(player) ? Optional.of(new StaysSteady()) : of(move);
    }

    /** The form of this move with Focus; empty for a move of another style. */
    static Optional<StrengthenedForm> of(SpecialMove move) {
        return switch (move) {
            case FINAL_BLOW -> Optional.of(new BurstsThrough());
            case KNEE_UP -> Optional.of(new ThreeBlows());
            case RISING_UPPERCUT -> Optional.of(new KicksAtTheTop(false));
            case LIVER_BLOW -> Optional.of(new HooksTwice());
            case AIR_KICK -> Optional.of(new LungesAfterHim());
            case SLIDE -> Optional.of(new VanishingForms.SprintsThrough());
            case COUNTER_BARRAGE -> Optional.of(new VanishingForms.AnswersAShot());
            default -> Optional.empty();
        };
    }
}
