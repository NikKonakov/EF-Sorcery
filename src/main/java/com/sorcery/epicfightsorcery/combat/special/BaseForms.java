package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Base's specials with Focus. Base is even: for one move the energy makes it nearly as good as a specialist. The Flying Kick has no form and keeps its
 * late second impact. Server only.
 */
final class BaseForms {
    private BaseForms() {}

    // =====================================================================
    // Two-Hand Push
    // =====================================================================

    /** Everybody flies away but one: the enemy nearest to the crosshair stays, bent over, and Base has him alone. */
    static final class OneStays extends StrengthenedForm {
        @Nullable
        private LivingEntity stays;

        /** The forms part when the palms arrive. */
        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return beforeTheLastBlow && cast.target == null;
        }

        @Override
        void meets(ServerPlayer player, SpecialCast cast, List<LivingEntity> there, Vec3 middle, double radius) {
            if (!on || stepsBack || stays != null || there.isEmpty()) {
                return;
            }
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getViewVector(1.0F);
            // Whoever is no enemy is pushed only when he is the first one, with nobody else there.
            stays = there.stream().filter(other -> (other == there.getFirst() || BlowTargets.isEnemy(player, other)) && HoldStun.canBeHeld(other))
                .max(Comparator.comparingDouble(other -> other.getBoundingBox().getCenter().subtract(eye).normalize().dot(look))).orElse(null);
            stepsBack = stays == null;
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (!carriesTheEnergy() || target != stays || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
                return false;
            }
            ServerPlayer player = patch.getOriginal();
            pays(player, cast, price(player, cast));
            PhaseClock clock = clip.clock(patch).after(BlowOutcome.HIT);
            float time = Math.max(0.0F, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)));
            float seconds = clock.secondsBetween(time, Math.max(time, clock.drawn().closes())) + clock.endlag()
                + SorceryConfig.STRENGTHENED.pushStaysSeconds.get().floatValue();
            // Held as in a series: the next hit takes the hold over.
            HoldStun.goesOn(player, target, seconds);
            Stuns.whip(target, seconds, SorcerySpecials.FOLDED_OVER_THE_HOOK);
            if (!(target instanceof Player)) {
                // The clip gives half a block backwards, and that is to be away from Base.
                target.lookAt(EntityAnchorArgument.Anchor.FEET, player.position());
            }
            FightLog.note(player, target.getName().getString() + " stays, bent over; everybody else flies.");
            return true;
        }
    }

    // =====================================================================
    // Axe Kick
    // =====================================================================

    /**
     * The first heel holds everybody in the circle where he stands, and as late as a second impact the heel falls there once more, in energy alone, and
     * fells them all. Pressed late, the first heel has done its ordinary work already, and the circle is held from then on.
     */
    static final class SecondHeel extends StrengthenedForm {
        private Vec3 place = Vec3.ZERO;
        private double radius;
        /** Who stood right under the first heel. */
        @Nullable
        private LivingEntity main;
        private boolean comes;

        @Override
        boolean waitsAfterTheBlow() {
            return true;
        }

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return landedAt == StrengthenedRules.NEVER ? beforeTheLastBlow
                : inTheCircle(player).stream().anyMatch(SecondHeel::feelsTheSecondHeel);
        }

        @Override
        void meets(ServerPlayer player, SpecialCast cast, List<LivingEntity> there, Vec3 middle, double radius) {
            this.place = middle;
            this.radius = radius;
            this.landedAt = now(player);
            this.main = there.stream().filter(other -> FloorWave.distance(middle, other) <= SpecialRules.FULL_BLOW_BLOCKS).findFirst().orElse(null);
            this.stepsBack = there.stream().noneMatch(other -> isMeant(player, other) && HoldStun.canBeHeld(other));
        }

        private boolean isMeant(ServerPlayer player, LivingEntity other) {
            return other == main || BlowTargets.isEnemy(player, other);
        }

        private static boolean feelsTheSecondHeel(LivingEntity other) {
            return HoldStun.canBeHeld(other) || Stuns.isKnockedDown(other);
        }

        private List<LivingEntity> inTheCircle(ServerPlayer player) {
            return FloorWave.touchedFromTheMiddle(player, place, radius).stream().filter(other -> isMeant(player, other)).toList();
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (!carriesTheEnergy()) {
                return false;
            }
            begins(patch.getOriginal(), cast);
            if (blockBroken) {
                // His guard is down before he is held.
                SpecialEffects.staysOnTheSpot(target, hit);
            }
            holds(patch.getOriginal(), target);
            return true;
        }

        @Override
        void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {
            if (landedAt == StrengthenedRules.NEVER) {
                return; // The heel is still on its way: the same as pressed before.
            }
            ServerPlayer player = patch.getOriginal();
            List<LivingEntity> there = inTheCircle(player);
            stepsBack = there.stream().noneMatch(SecondHeel::feelsTheSecondHeel);
            if (stepsBack) {
                LivingEntity first = main != null && main.isAlive() ? main : there.getFirst();
                DivergentFist.follows(player, first, pays(player, cast, price(player, cast)), ticksLeft(player));
                return;
            }
            begins(player, cast);
            there.stream().filter(other -> !Stuns.isKnockedDown(other)).forEach(other -> holds(player, other));
        }

        /** Pays, and from now on the second heel is on its way. */
        private void begins(ServerPlayer player, SpecialCast cast) {
            if (comes) {
                return;
            }
            comes = true;
            cast.waves.add(new Heel(this, player, pays(player, cast, price(player, cast)), ticksLeft(player)));
            FightLog.note(player, "The heel will fall there once more.");
        }

        private int ticksLeft(ServerPlayer player) {
            return StrengthenedRules.ticksLeft(delay(), now(player), landedAt);
        }

        /** No push and no fall: he is to stand there when the second heel comes. */
        private void holds(ServerPlayer player, LivingEntity target) {
            if (HoldStun.canBeHeld(target)) {
                float seconds = ticksLeft(player) / 20.0F;
                HoldStun.halfABlow(player, target, seconds);
                Stuns.apply(target, seconds);
            }
        }
    }

    /** The second heel: it belongs to the place and comes by itself, whatever Base does meanwhile. */
    private static final class Heel implements LeftBehind {
        private final SecondHeel first;
        private final ServerLevel level;
        private final float paid;
        private int ticksLeft;

        private Heel(SecondHeel first, ServerPlayer owner, float paid, int ticksLeft) {
            this.first = first;
            this.level = owner.serverLevel();
            this.paid = paid;
            this.ticksLeft = ticksLeft;
            // Everybody sees where it will come down.
            SpecialFx.energyStands(owner, first.place, first.radius, ticksLeft);
        }

        @Override
        public boolean runsOn(ServerPlayer player) {
            if (!player.isAlive()) {
                return false;
            }
            if (player.level() != level) {
                StrengthenedForm.givesBack(player, paid, "He has left the place of the second heel.");
                return false;
            }
            if (--ticksLeft > 0) {
                return true;
            }
            falls(player);
            return false;
        }

        private void falls(ServerPlayer player) {
            List<LivingEntity> there = first.inTheCircle(player);
            if (there.isEmpty()) {
                StrengthenedForm.givesBack(player, paid, "Nobody is left for the second heel.");
                return;
            }
            // Whoever stood under the first one gets the whole energy, and when he is gone, the one nearest to the place.
            LivingEntity main = first.main != null && there.contains(first.main) ? first.main : there.getFirst();
            SharedEnergy energy = new SharedEnergy(SorceryPlayers.get(player).getStyleStep(), paid, main, DamageKey.HEEL_OTHERS_SHARE);
            energy.isSharedBy((int) there.stream().filter(other -> !energy.isMeantFor(other)).count());
            FloorWave.crack(player, first.place, first.radius);
            for (LivingEntity other : there) {
                // Whoever lies already takes the damage and stays down.
                boolean lies = Stuns.isKnockedDown(other);
                boolean landed = energy.strikes(player, other).filter(DivergentFist.Impact::landed).isPresent();
                if (FlashHold.isHeld(other)) {
                    continue; // The picture of a Black Flash stands: what becomes of him is its own.
                }
                if (landed && other.isAlive() && !lies) {
                    if (HoldStun.mayBeThrown(other)) {
                        Stuns.knockDown(other);
                    } else {
                        Stuns.stagger(other, SpecialHit.STAGGER_SECONDS);
                    }
                }
                HoldStun.seriesOver(other);
            }
        }
    }

    // =====================================================================
    // Return Blow
    // =====================================================================

    /**
     * Each of the three blows lands again by itself, as late as a second impact, on whom it hit and on nobody else. Each pays its part when it lands, so a
     * blow that is blocked or goes past takes nothing. Pressed between two of them, those still to come land again.
     */
    static final class Echoes extends StrengthenedForm {
        private record Landed(LivingEntity target, int blow, long at, boolean brokeAGuard) {}

        @Nullable
        private Landed last;
        /** Of the whole move; below 0 until the first part is paid. */
        private float price = -1.0F;

        @Override
        boolean waitsAfterTheBlow() {
            return true;
        }

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return beforeTheLastBlow || last != null;
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            int blow = List.of(SpecialHit.RETURN_RIGHT_JAB, SpecialHit.RETURN_LEFT_JAB, SpecialHit.RETURN_STRAIGHT).indexOf(hit);
            // A second enemy whom the same fist touches gets no echo.
            if (blow >= 0 && (last == null || last.blow() != blow)) {
                last = new Landed(target, blow, now(patch.getOriginal()), blockBroken);
                landedAt = last.at();
                if (on) {
                    echoes(patch.getOriginal(), cast, last);
                }
            }
            return false;
        }

        @Override
        void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {
            if (last != null && last.target().isAlive() && StrengthenedRules.isInTime(now(patch.getOriginal()), last.at(), lateSeconds(cast))) {
                echoes(patch.getOriginal(), cast, last);
            }
        }

        /** The last of the three steps through the guard that has stopped the first two. */
        @Override
        boolean goesThroughAGuard(SpecialHit hit) {
            return hit == SpecialHit.RETURN_STRAIGHT;
        }

        private void echoes(ServerPlayer player, SpecialCast cast, Landed landed) {
            // As with a punch: no second impact on a player. His broken guard has its price all the same.
            boolean isAPlayer = landed.target() instanceof Player;
            if (isAPlayer && !landed.brokeAGuard()) {
                return;
            }
            price = price < 0.0F ? price(player, cast) : price;
            float paid = pays(player, cast, price * StrengthenedRules.echoPart(landed.blow(), SorceryConfig.STRENGTHENED.returnJabShare.get().floatValue()));
            if (isAPlayer) {
                return;
            }
            if (paid > 0.0F) {
                DivergentFist.follows(player, landed.target(), paid, StrengthenedRules.ticksLeft(delay(), now(player), landed.at()));
            }
        }
    }

    // =====================================================================
    // Flying Kick
    // =====================================================================

    /**
     * Both feet go through a raised guard. Nothing else is new, so the form always steps back and the kick carries its energy itself: the late second
     * impact comes as from a special without a form, and with it the price.
     */
    static final class KicksThroughAGuard extends StrengthenedForm {

        @Override
        boolean goesThroughAGuard(SpecialHit hit) {
            return hit == SpecialHit.FLYING_KICK;
        }

        @Override
        boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
            return true;
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            // No second impact comes on a player, and so nothing would be taken for his broken guard.
            if (on && blockBroken && target instanceof Player && !cast.focusSpent) {
                pays(patch.getOriginal(), cast, price(patch.getOriginal(), cast));
            }
            return false;
        }
    }

    // =====================================================================
    // Back Kick
    // =====================================================================

    /**
     * Base pushes himself off the enemy, turns in the air and lands three blocks away, facing him. The kick throws nobody then: the enemy only staggers
     * on the spot. Whom it has killed flies as always, and Base goes only when somebody else is close enough to get away from. The two clips are the same
     * until the sole has done its work, so Focus may be pressed until the impact is over.
     */
    static final class PushesOff extends StrengthenedForm {
        /** How far away the clip lands him. Whoever stands further off than that is nobody to get away from. */
        private static final double LANDS_AWAY = 3.0;

        /** The Focus is taken, and he goes as soon as the impact is over. */
        private boolean goes;
        private boolean gone;
        /** Who lay on the floor already when the kick met him: he stays there, whenever Focus is pressed. */
        private final Set<LivingEntity> lay = new HashSet<>();

        @Override
        boolean waitsAfterTheBlow() {
            return true;
        }

        @Override
        boolean endsByItself() {
            return true;
        }

        @Override
        boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
            return !gone && cast.part == SpecialCast.Part.MOVE && (cast.hits == 0 ? beforeTheLastBlow : !cast.struck.isEmpty() && somebodyIsThere(player));
        }

        private static boolean somebodyIsThere(ServerPlayer player) {
            return FloorWave.touched(player, player.position(), LANDS_AWAY).stream().anyMatch(other -> BlowTargets.isEnemy(player, other));
        }

        @Override
        boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
            if (Stuns.isKnockedDown(target)) {
                lay.add(target);
            }
            if (!on) {
                return false;
            }
            setsOut(patch.getOriginal(), cast);
            staggers(cast, target);
            return true;
        }

        /** The kick has landed as an ordinary one already: he bends over it and is about to fly. */
        @Override
        void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {
            if (cast.hits == 0) {
                return; // The leg is still on its way: the same as pressed before.
            }
            setsOut(patch.getOriginal(), cast);
            for (LivingEntity target : cast.struck.stream().map(HeavyImpact.Struck::target).filter(LivingEntity::isAlive).toList()) {
                // Nothing holds whoever must get his turn now, so for him the throw stays.
                if (lay.contains(target) || !HoldStun.mustGetHisTurn(target)) {
                    if (!lay.contains(target)) {
                        HoldStun.throwTakenBack(target);
                    }
                    staggers(cast, target);
                }
            }
        }

        private void setsOut(ServerPlayer player, SpecialCast cast) {
            goes = goes || pays(player, cast, price(player, cast)) > 0.0F;
        }

        private void staggers(SpecialCast cast, LivingEntity target) {
            cast.struck.removeIf(struck -> struck.target() == target);
            if (lay.contains(target)) {
                return;
            }
            Stuns.stagger(target, SorceryConfig.HIT_STOP.impactSeconds(SpecialHit.BACK_KICK) + SpecialHit.STAGGER_SECONDS);
            HoldStun.seriesOver(target);
        }

        @Override
        void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
            if (!on || gone || cast.part != SpecialCast.Part.MOVE || cast.hits == 0
                    || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip) || time < clip.clock(patch).goesOnAt() - 0.001F) {
                return;
            }
            ServerPlayer player = patch.getOriginal();
            gone = true;
            if (!goes && somebodyIsThere(player)) {
                setsOut(player, cast);
            }
            if (!goes) {
                return; // The kick has killed the only one: the ordinary end, and nothing is taken.
            }
            // The dead are left to be thrown, and whoever nothing can hold.
            HeavyImpact.throwThem(patch, cast);
            // Its first picture is the one of the kick he is in.
            plays(patch, cast, SpecialClips.awayAfterTheBackKick(cast.toTheLeft), null);
            FightLog.note(player, "He pushes himself off and away.");
        }

        @Override
        Protection protection(ServerPlayerPatch patch, float time) {
            return restOfTheMove(patch, time);
        }
    }

    /** The form of this move with Focus; empty for a move of another style. */
    static Optional<StrengthenedForm> of(SpecialMove move) {
        return switch (move) {
            case TWO_HAND_PUSH -> Optional.of(new OneStays());
            case AXE_KICK -> Optional.of(new SecondHeel());
            case FLYING_KICK -> Optional.of(new KicksThroughAGuard());
            case RETURN_BLOW -> Optional.of(new Echoes());
            case BACK_KICK -> Optional.of(new PushesOff());
            default -> Optional.empty();
        };
    }
}
