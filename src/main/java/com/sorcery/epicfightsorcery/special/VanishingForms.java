package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.StepInSpecials;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The two specials of the Brawler that vanish with Focus: he is weak against whoever shoots and against whoever is far away, and here the energy takes him
 * to one of them. How he vanishes and where he comes out is in {@link Vanishing}; his other forms are in {@link BrawlerForms}. Server only.
 */
final class VanishingForms {
    private VanishingForms() {}

    // =====================================================================
    // Slide
    // =====================================================================

    /**
     * In place of the slide he drops into a sprinter's start, runs, is gone, and comes out behind the first enemy ahead. The uppercut follows by itself, and
     * the kick in the air after it. It looks different from the first picture on, so Focus counts only before, and it takes over only when somebody is
     * there whom he can hold and strike up into the air: for everybody else the slide comes, with the late second impact.
     */
    static final class SprintsThrough extends StrengthenedForm {
        /** Blocks he runs before he is gone. */
        private static final double RUNS = 4.6;
        /** Seconds in the clips: he is gone; the uppercut takes over, at {@link #UPPERCUT_FROM} of its own clip. */
        private static final float GOES = 0.860F;
        private static final float STRIKES = 0.150F;
        private static final float UPPERCUT_FROM = 0.170F;
        /** The blend out of the run into the stop. */
        private static final float STOPS = 0.10F;

        private enum Stage { RUNS, IS_GONE, IS_BEHIND, STOPS }

        private Stage stage = Stage.RUNS;

        @Override
        void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
            if (!on) {
                return;
            }
            ServerPlayer player = patch.getOriginal();
            stepsBack = !player.onGround() || !isSomebodyAhead(patch);
            if (!stepsBack) {
                clip = SorcerySpecials.SPRINT_START;
                cast.part = SpecialCast.Part.NEW;
            }
        }

        /** Somebody he could come out behind and strike up. */
        static boolean isSomebodyAhead(ServerPlayerPatch patch) {
            ServerPlayer player = patch.getOriginal();
            double blocks = RUNS + SorceryConfig.STRENGTHENED.vanishBlocks.get();
            return comesOutAt(player, Vanishing.lookAhead(player, patch.getYRot(), blocks).enemy(), patch.getYRot()).isPresent();
        }

        /** Behind this one, when he can be held there and has room over him for what follows. */
        private static Optional<Vec3> comesOutAt(ServerPlayer player, @Nullable LivingEntity enemy, float yaw) {
            double room = SorceryConfig.STRENGTHENED.roomAboveBlocks.get();
            return enemy == null || !HoldStun.canBeHeld(enemy) || SpecialPaths.roomAbove(enemy, enemy.position(), room) < room ? Optional.empty()
                : Vanishing.placeAt(player, enemy, yaw).filter(place -> SpecialPaths.roomAbove(player, place, room) >= room);
        }

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return false;
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (cast.part != SpecialCast.Part.NEW) {
                return;
            }
            switch (stage) {
                case RUNS -> {
                    if (time >= GOES - 0.001F) {
                        goes(patch, cast);
                    }
                }
                case IS_GONE -> {
                    if (time >= Vanishing.IS_GONE_FOR - 0.001F) {
                        comesOut(patch, cast);
                    }
                }
                case IS_BEHIND -> {
                    if (time >= STRIKES - 0.001F) {
                        if (Vanishing.isThere(patch.getOriginal(), cast.target)) {
                            SpecialMoves.goesOnAs(patch, SpecialMove.RISING_UPPERCUT, cast.target, UPPERCUT_FROM, new BrawlerForms.KicksAtTheTop(true));
                        } else {
                            stops(patch, cast, null);
                        }
                    }
                }
                default -> {}
            }
        }

        /** He could still aim in the start, so he looks anew. With nobody there any more he brakes, and nothing is taken. */
        private void goes(ServerPlayerPatch patch, SpecialCast cast) {
            ServerPlayer player = patch.getOriginal();
            LivingEntity enemy = Vanishing.lookAhead(player, patch.getYRot(), SorceryConfig.STRENGTHENED.vanishBlocks.get()).enemy();
            Vec3 place = comesOutAt(player, enemy, patch.getYRot()).orElse(null);
            if (place == null || !(pays(player, cast, price(player, cast)) > 0.0F)) {
                FightLog.note(player, "Nobody he could come out behind is on the way. Nothing is taken.");
                stops(patch, cast, STOPS);
                return;
            }
            cast.target = enemy;
            stage = Stage.IS_GONE;
            plays(patch, cast, SorcerySpecials.SPRINT_GONE, null);
            Vanishing.takesHimTo(player, enemy, place);
            FightLog.note(player, "Gone. He comes out behind " + enemy.getName().getString() + ".");
        }

        private void comesOut(ServerPlayerPatch patch, SpecialCast cast) {
            if (!Vanishing.isThere(patch.getOriginal(), cast.target)) {
                stops(patch, cast, null);
                return;
            }
            stage = Stage.IS_BEHIND;
            // Before the clip: the player's view turns by as much as the body has when it begins.
            patch.setModelYRot(SpecialPaths.yawTo(patch.getOriginal(), cast.target), true);
            plays(patch, cast, SorcerySpecials.SPRINT_BEHIND, null);
        }

        private void stops(ServerPlayerPatch patch, SpecialCast cast, @Nullable Float blend) {
            stage = Stage.STOPS;
            plays(patch, cast, SorcerySpecials.SPRINT_STOP, blend);
        }

        /** In the crouch it is his risk. From the push-off on nothing stops him. */
        @Override
        Protection protection(ServerPlayerPatch patch, float time) {
            return switch (stage) {
                case RUNS -> time >= StepInSpecials.SPRINT_PUSHES_OFF ? Protection.CANNOT_BE_BROKEN_OFF : Protection.NONE;
                case IS_GONE -> Protection.UNTOUCHABLE;
                case IS_BEHIND -> Protection.CANNOT_BE_BROKEN_OFF;
                case STOPS -> Protection.NONE;
            };
        }
    }

    // =====================================================================
    // Counter Barrage
    // =====================================================================

    /**
     * The stance answers a shot as well: he lets it go past his shoulder, is gone, and comes out behind whoever shot, with a far lunge. For that he waits
     * longer. With a full gauge the blow is a Black Flash and takes no Focus: he comes out near him, and it is a left hook into his face. A blow from close by is answered as always, and the last of its punches sends the late second impact. With nobody to go to he only slips and
     * stands up free, and nothing is taken.
     */
    static final class AnswersAShot extends StrengthenedForm {
        /** Seconds in the clip of the slip: he is gone from here on. A tick before the clip is over, or nobody would ask any more. */
        private static final float GOES = 0.150F;
        /** So long he takes to stand up when no lunge follows. */
        private static final float STANDS_UP_SECONDS = 0.13F;
        /** He sees a shot coming so many ticks before it would hit him, and looks for it this far away: the fastest arrow goes 3 blocks a tick. */
        private static final double TICKS_BEFORE = 2.0;
        private static final double LOOKS = 7.0;
        /** A shot this near to his body counts as one that would hit. */
        private static final double NEAR_MISS = 0.2;
        /** In the clip of the lunge: whoever shot turns round to him between these two, by at most so many degrees in a tick. */
        private static final float TURNS_FROM = 0.160F;
        private static final float TURNS_UNTIL = 0.420F;
        private static final float TURNS_A_TICK = 40.0F;
        /** In the clip of the hook he begins to turn earlier: he is to be round before the fist is there. */
        private static final float TURNS_BEFORE_THE_HOOK = 0.050F;
        /** A tick of the stance, which plays slower than drawn. */
        private static final float A_TICK = 0.045F;

        private enum Stage { WAITS, SLIPS, IS_GONE, LUNGES }

        private Stage stage = Stage.WAITS;
        /** Seconds he is still to wait after the drawn stance; below 0 until it is known. */
        private float stillWaits = -1.0F;

        @Override
        boolean comesBesideABlackFlash() {
            return true;
        }

        /** As long as he waits. */
        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return cast.part == SpecialCast.Part.MOVE;
        }

        /** The blend back into the stance is a part of the wait. */
        @Override
        boolean waitsOn(float time) {
            return stillWaits >= 0.0F && time >= 0.0F && time < StepInSpecials.STANCE_CLOSES;
        }

        @Override
        boolean lets(ServerPlayerPatch patch, SpecialCast cast, DamageSource shot) {
            if (!on || !Counter.isListening(patch, cast) || !comesFromTheFront(patch, shot.getDirectEntity(), shot.getSourcePosition())) {
                return false;
            }
            slips(patch, cast, shot.getEntity());
            return true;
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (!on) {
                return;
            }
            if (cast.part == SpecialCast.Part.ANSWER) {
                stepsBack = true;
                return;
            }
            switch (stage) {
                case WAITS -> {
                    if (cast.part == SpecialCast.Part.MOVE && Counter.isListening(patch, cast)) {
                        aboutToHit(patch).ifPresentOrElse(shot -> slips(patch, cast, shot.getOwner()), () -> waitsLonger(patch, cast, time));
                    }
                }
                case SLIPS -> {
                    if (time >= GOES - 0.001F) {
                        goes(patch, cast);
                    }
                }
                case IS_GONE -> {
                    if (time >= Vanishing.IS_GONE_FOR - 0.001F) {
                        comesOut(patch, cast);
                    }
                }
                case LUNGES -> {
                    if (time >= (cast.hooksTheShooter ? TURNS_BEFORE_THE_HOOK : TURNS_FROM) && time < TURNS_UNTIL && !(cast.target instanceof Player)) {
                        turnsRound(cast.target, patch.getOriginal());
                    }
                }
            }
        }

        /** Shortly before the stance sinks he goes back into it. */
        private void waitsLonger(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (time < StepInSpecials.STANCE_CLOSES - A_TICK) {
                return;
            }
            stillWaits = stillWaits < 0.0F ? SorceryConfig.STRENGTHENED.stanceWaitsSeconds.get().floatValue() : stillWaits;
            if (!(stillWaits > 0.0F)) {
                return;
            }
            float again = StepInSpecials.STANCE_AGAIN;
            float lasts = SorcerySpecials.COUNTER_STANCES.get(cast.stance).get().clock(patch).secondsBetween(again, StepInSpecials.STANCE_CLOSES);
            patch.playAnimationSynchronized(SorcerySpecials.COUNTER_STANCES.get(cast.stance),
                -VanishRules.waitsOnFrom(stillWaits, again, StepInSpecials.STANCE_CLOSES, lasts));
            stillWaits = Math.max(0.0F, stillWaits - lasts);
        }

        /** The shot is here, or will be in a moment. @param shooter null when nobody knows who it was, after a dispenser for example */
        private void slips(ServerPlayerPatch patch, SpecialCast cast, @Nullable Entity shooter) {
            cast.target = shooter instanceof LivingEntity living ? living : null;
            stage = Stage.SLIPS;
            // The stances differ, and he may be in any picture of one: the clip has a blend of its own.
            plays(patch, cast, SorcerySpecials.COUNTER_SLIPS_A_SHOT, 0.0F);
            FightLog.add(patch.getOriginal(), cast.move.words() + " let a shot go past",
                shooter == null ? "Nobody knows who shot." : "It came from " + shooter.getName().getString() + ".");
        }

        /** Does he see where it comes from? Only what comes from the front half, as with every other blow at the stance. */
        private static boolean comesFromTheFront(ServerPlayerPatch patch, @Nullable Entity shot, @Nullable Vec3 from) {
            Vec3 way = shot == null ? Vec3.ZERO : shot.getDeltaMovement();
            return way.horizontalDistanceSqr() > 0.0 ? ForearmBlock.isInFront(patch, patch.getOriginal().position().subtract(way))
                : from != null && ForearmBlock.isInFront(patch, from);
        }

        /** Something flies at him that will be in him two ticks from now, with no wall before it. */
        private static Optional<Projectile> aboutToHit(ServerPlayerPatch patch) {
            ServerPlayer player = patch.getOriginal();
            AABB body = player.getBoundingBox().inflate(NEAR_MISS);
            return player.level().getEntitiesOfClass(Projectile.class, body.inflate(LOOKS), shot -> shot.getOwner() != player
                && body.clip(shot.position(), shot.position().add(shot.getDeltaMovement().scale(TICKS_BEFORE))).isPresent()
                && comesFromTheFront(patch, shot, null) && Vanishing.nothingBetween(player, shot.position())).stream().findFirst();
        }

        private void goes(ServerPlayerPatch patch, SpecialCast cast) {
            ServerPlayer player = patch.getOriginal();
            LivingEntity shooter = cast.target;
            boolean mayGo = Vanishing.isThere(player, shooter) && Vanishing.isMeant(player, shooter)
                && player.distanceTo(shooter) <= SorceryConfig.STRENGTHENED.shotBlocks.get() && player.hasLineOfSight(shooter);
            cast.hooksTheShooter = mayGo && BlackFlash.comesFromBehind(player, cast);
            Vec3 place = cast.hooksTheShooter ? Vanishing.placeToStrikeFrom(VanishRules.PLACES_FOR_A_HOOK, player, shooter).orElse(null) : null;
            if (mayGo && place == null) {
                // No room so near him: then it is the lunge, and the gauge stays full.
                cast.hooksTheShooter = false;
                place = Vanishing.placeToStrikeFrom(VanishRules.PLACES_FOR_A_LUNGE, player, shooter).orElse(null);
            }
            // A Black Flash asks for the Focus and takes none of it, here too.
            float focus = cast.hooksTheShooter ? price(player, cast) : place == null ? 0.0F : pays(player, cast, price(player, cast));
            if (!(focus > 0.0F)) {
                FightLog.note(player, "No lunge follows: whoever shot is not to be reached. Nothing is taken.");
                standsUp(patch, cast);
                return;
            }
            stage = Stage.IS_GONE;
            plays(patch, cast, SorcerySpecials.SPRINT_GONE, null);
            Vanishing.takesHimTo(player, shooter, place);
            FightLog.note(player, "Gone. He comes out behind " + shooter.getName().getString() + ".");
        }

        private void comesOut(ServerPlayerPatch patch, SpecialCast cast) {
            ServerPlayer player = patch.getOriginal();
            if (!Vanishing.isThere(player, cast.target)) {
                standsUp(patch, cast);
                return;
            }
            stage = Stage.LUNGES;
            cast.tookOff = player.position();
            // Before the clip: the player's view turns by as much as the body has when it begins.
            patch.setModelYRot(SpecialPaths.yawTo(player, cast.target), true);
            plays(patch, cast, cast.hooksTheShooter ? SorcerySpecials.COUNTER_BEHIND_HOOK : SorcerySpecials.COUNTER_LUNGE, null);
        }

        private static void standsUp(ServerPlayerPatch patch, SpecialCast cast) {
            cast.part = SpecialCast.Part.OVER;
            patch.playAnimationSynchronized(Animations.BIPED_IDLE, STANDS_UP_SECONDS);
        }

        /** He has heard something behind him. He is held already, so he gets no further than that. */
        private static void turnsRound(LivingEntity shooter, ServerPlayer player) {
            float yaw = Mth.approachDegrees(shooter.getYRot(), SpecialPaths.yawTo(shooter, player), TURNS_A_TICK);
            shooter.setYRot(yaw);
            shooter.setYBodyRot(yaw);
            shooter.setYHeadRot(yaw);
        }

        @Override
        Protection protection(ServerPlayerPatch patch, float time) {
            return Protection.UNTOUCHABLE;
        }
    }
}
