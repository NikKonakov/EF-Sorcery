package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.BracedSpecials;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The blows of the specials that do not simply hit whomever a limb touches: the kick that only goes to the enemy
 * the slide has touched, the storm of kicks, the spinning top, the long rush, the Powerhouse's sweep through a crowd, the push with both hands, and the Powerhouse's two blows against the floor, and
 * the Trickster's one. Each {@code strike...} method is a {@link SpecialAnimation.Aim}, asked on the server in every tick of the hit window.
 */
public final class SpecialAims {
    private SpecialAims() {}

    /** The slide has just touched him; further away than this he is gone. */
    private static final double KICK_REACH = 3.5;
    /** Ticks after which the stone under the stomp is heard. */
    private static final int STONE_FOLLOWS = 2;
    /** Blocks from the middle of the slide to the middle of whom its sole touches, and how much further he may be. */
    public static final float SOLE_REACHES = 0.95F;
    private static final double NEARLY_THERE = 0.35;
    /** Many quick blows: how far ahead their enemy is looked for, and how far off he may be once they run. */
    private static final double STORM_FINDS = 1.9;
    private static final double STORM_REACH = 3.0;
    /** The same for a blow that has come after him by itself: he may be flying off already. */
    private static final double COMES_AFTER_HIM = 4.0;
    /** The long rush: how far from the take-off its enemy is looked for, and how near the fist has to be. */
    static final double RUSH_FINDS = 15.5;
    private static final double RUSH_REACH = 1.7;
    private static final double RUSH_REACH_UP = 2.5;
    private static final double RUSH_REACH_WITH_LAG = 5.0;
    /** At the end of a leap: the server sees him a little behind his own screen. */
    private static final double LEAP_REACH = 2.4;
    /** The cartwheel is put aside, so nobody can set its reach. */
    private static final double WHEEL_REACH = 1.5;
    /** The blows at one enemy and the push find whom they meet up to 60 degrees to each side of where he looks: this is the cosine. */
    private static final double IN_FRONT = 0.5;
    /** Blocks the one step of the push brings him forward, as drawn, until the palms arrive. */
    private static final double ONE_STEP = 0.6;
    /**
     * Blocks to the side at which the drawing of the sweep ends, seen the way he has turned then, and how much further to that side the next hit of the series still
     * finds somebody without a turn: the box on the fist of this style is wide. Whoever stands there already is still moved a little.
     */
    private static final double SWEEP_ENDS_ASIDE = 1.20;
    /** Where the sweep strikes from: one big step round the enemy, seen the way he has turned then. Blocks to that side, and blocks back. */
    private static final double SWEEP_STRIKES_ASIDE = 0.98;
    private static final double SWEEP_STRIKES_BACK = 0.27;
    private static final double NEXT_HIT_FINDS_ASIDE = 0.40;
    private static final double SEEN_TO_MOVE = 0.20;
    /** Blocks since the last tick; less and something has stopped him. */
    private static final double STILL_RUSHING = 0.3;
    private static final float ONE_TICK = 0.05F;
    /** Blocks ahead of the player where the joined fists, and the elbow, meet the floor, as drawn. */
    private static final double FISTS_AHEAD = 0.7;
    private static final double ELBOW_AHEAD = 0.66;
    /** Out of a hop, with nobody to jump on, the floor breaks only so far round the elbow, as a share. */
    private static final double OUT_OF_A_HOP = 0.7;
    private static final double STOMP_AHEAD = 0.4;
    /** Blocks to the edge of a body in front of the two fists, and to the middle of the last one in the heap. */
    private static final double HEAP_REACH = 1.8;
    private static final double HEAP_REACH_TO_THE_LAST = 3.5;
    private static final double HAMMER_AHEAD = 0.85;
    private static final double HEEL_AHEAD = 0.6;
    /** The server may still see a falling player this far above the floor when he is down on his own screen. */
    static final double MOST_ABOVE_FLOOR = 4.0;

    /**
     * The sole of the slide: the first one in front of it, one enemy at a time. It asks along the same line as the rule that stops
     * the slide ({@link SpecialPaths#distanceToFirst}). With the box on the leg he stopped in front of somebody a little to
     * the side and never touched him, so no kick came.
     */
    public static void touchWhoeverStopsHim(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        // Whoever takes the touch and lives is kicked in the same tick, so after a touch he slides on only when it has killed.
        if (castOf(patch).blockers.isEmpty()) {
            SpecialPaths.whoTakesTheBlow(patch.getOriginal(), patch.getYRot(), SOLE_REACHES + NEARLY_THERE).map(SpecialPaths.Ahead::who).filter(patch.getOriginal()::hasLineOfSight)
                .ifPresent(target -> SpecialBlows.during(patch, clip.hitOf(phase), () -> hit(patch, clip, phase, target)));
        }
    }

    /**
     * Many quick blows, the storm of kicks and the Brawler's answer: all of them meet the same enemy, whoever struck at him before, or else
     * whoever stands first in front of him at the first one. The limb is not
     * asked: what the player's screen shows and where the server sees the two differ by more than a shoe with some lag, and
     * then every second blow would go past. When he falls, the next one in front gets the rest, except of a move that has come after him by itself.
     */
    public static void strikeTheSameAgain(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        LivingEntity target = staysWithHim(patch);
        if (target != null) {
            SpecialHit hit = clip.hitOf(phase);
            SpecialBlows.during(patch, hit, SorceryConfig.BALANCE.damage(hit), null, !hit.leadsOn(), () -> hit(patch, clip, phase, target));
        }
    }

    /**
     * The uppercut: one enemy, the first in front. With Focus no tiny mob takes it from somebody bigger who is in reach behind: the fist tears the tiny ones
     * on its way and lifts that one ({@link TornApart}).
     */
    public static void strikeUpwards(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        LivingEntity first = staysWithHim(patch);
        SpecialCast cast = castOf(patch);
        List<LivingEntity> tiny = List.of();
        if (first != null && !cast.isForHimAlone && TornApart.mayTear(patch.getOriginal(), cast, first)) {
            ServerPlayer player = patch.getOriginal();
            SpecialPaths.Ahead bigger = SpecialPaths.whoIsAhead(player, patch.getYRot(), STORM_FINDS,
                other -> !TornApart.isTiny(other) && BlowTargets.isEnemy(player, other) && player.hasLineOfSight(other)
                    && !cast.form.isUselessOn(patch, cast, other)).orElse(null);
            if (bigger != null) {
                cast.target = bigger.who();
                tiny = TornApart.onTheWayTo(player, patch.getYRot(), bigger);
            }
        }
        strikeTheSameAgain(patch, clip, phase);
        SpecialHit hit = clip.hitOf(phase);
        for (LivingEntity one : tiny) {
            cast.torn.add(one);
            SpecialBlows.during(patch, hit, SorceryConfig.BALANCE.damage(hit), null, false, () -> hit(patch, clip, phase, one));
            if (one.isAlive()) {
                cast.torn.remove(one); // He may not be hurt by this player.
            }
        }
    }

    /** Whom these blows are for now. */
    @Nullable
    private static LivingEntity staysWithHim(ServerPlayerPatch patch) {
        SpecialCast cast = castOf(patch);
        ServerPlayer player = patch.getOriginal();
        if (cast.target == null || !cast.target.isAlive() || cast.target.level() != player.level() || cast.target.distanceTo(player) > (cast.isForHimAlone ? COMES_AFTER_HIM : STORM_REACH)) {
            cast.target = cast.isForHimAlone ? null : SpecialPaths.whoTakesTheBlow(player, patch.getYRot(), STORM_FINDS).map(SpecialPaths.Ahead::who).filter(player::hasLineOfSight).orElse(null);
        }
        return cast.target;
    }

    /**
     * The storm of kicks: all of it for one enemy, as above. With Focus every kick and the heel meet everybody else in front of him too, for a part
     * ({@link StrengthenedForm#shareOfTheOthers}).
     */
    public static void kickInAStorm(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        LivingEntity target = staysWithHim(patch);
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = castOf(patch);
        List<LivingEntity> others = List.of();
        if (target != null) {
            // He hangs in the air, and they stand on the floor of the one he kicks.
            Vec3 place = new Vec3(player.getX(), target.getY(), player.getZ());
            others = inFrontOf(player, place, patch.getYRot(), SorceryConfig.SPECIAL.closeReach.get()).stream()
                .filter(other -> other != target && BlowTargets.isEnemy(player, other)).toList();
            Strengthened.meets(player, cast, others, place, SorceryConfig.SPECIAL.closeReach.get());
        }
        strikeTheSameAgain(patch, clip, phase);
        float share = Strengthened.shareOfTheOthers(player, cast);
        SpecialHit hit = clip.hitOf(phase);
        for (LivingEntity other : share > 0.0F ? others : List.<LivingEntity>of()) {
            SpecialBlows.during(patch, hit, share * SorceryConfig.BALANCE.damage(hit), null, false, () -> hit(patch, clip, phase, other));
        }
    }

    /** The leap at one enemy who was chosen before it ({@link LongLeap}, {@link ChaseState#nextEnemy}): it meets him and flies past everybody else. */
    public static void kickOnlyHim(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        ServerPlayer player = patch.getOriginal();
        LivingEntity target = castOf(patch).target;
        if (target != null && target.isAlive() && target.level() == player.level() && target.position().subtract(player.position()).horizontalDistance() <= VanishRules.fromTheMiddle(LEAP_REACH, target.getBbWidth())
                && player.hasLineOfSight(target)) {
            SpecialBlows.during(patch, clip.hitOf(phase), () -> hit(patch, clip, phase, target));
        }
    }

    /**
     * The answer of Counter Barrage. The hook meets whoever struck at him; the quick punches and the last blow meet him in full and everybody else in
     * front of him within reach of the fists too, for a share ({@code special.crowdShare}): he is the one for a duel. The last blow throws them all.
     */
    public static void answerEverybodyInFront(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        strikeTheSameAgain(patch, clip, phase);
        SpecialHit hit = clip.hitOf(phase);
        if (hit == SpecialHit.COUNTER_HOOK) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = castOf(patch);
        for (LivingEntity other : inFrontOf(player, player.position(), patch.getYRot(), SorceryConfig.SPECIAL.closeReach.get())) {
            if (other != cast.target && BlowTargets.isEnemy(player, other)) {
                if (!hit.leadsOn()) {
                    // Whoever stands beside the first one flies away from the player, and not across him.
                    cast.takenAlong.add(other);
                }
                SpecialBlows.during(patch, hit, SorceryConfig.SPECIAL.crowdShare() * SorceryConfig.BALANCE.damage(hit), null, false, () -> hit(patch, clip, phase, other));
            }
        }
    }

    /**
     * The spinning top: every kick meets everybody round him at once whom it is meant for ({@link #notBystanders}). The legs are not asked, for the reason given at
     * {@link #kickTheSameAgain}, and a turn of theirs is hardly longer than two ticks. He turns on his own middle, so the circle is round his place.
     */
    public static void kickEverybodyRound(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = castOf(patch);
        SpecialHit hit = clip.hitOf(phase);
        // The nearest first, and enemies before everybody else: the energy goes into the first one the last kick meets.
        List<LivingEntity> round = new ArrayList<>(notBystanders(player, cast, FloorWave.touched(player, player.position(), SorceryConfig.SPECIAL.topRadius.get())));
        round.sort(Comparator.comparing(other -> !BlowTargets.isEnemy(player, other)));
        for (LivingEntity other : round) {
            // As under a blow on the floor only one of them gives cursed energy.
            boolean first = !hit.leadsOn() && cast.target == null;
            if (first) {
                cast.target = other;
            }
            SpecialBlows.during(patch, hit, SorceryConfig.BALANCE.damage(hit), null, first, () -> hit(patch, clip, phase, other));
        }
        if (hit.takesThemFromAnywhere() && !cast.spared.isEmpty()) {
            // It need not have met anybody.
            cast.lastBlow = hit;
        }
    }

    /**
     * A blow out of a way to the side: one enemy, the one he has turned to at the press, or whoever has come in front of that place
     * since. It asks from where the move began, and not where the limb is: the server sees him go aside a little late.
     */
    public static void strikeTheOneInFront(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        SpecialCast cast = castOf(patch);
        ServerPlayer player = patch.getOriginal();
        if (cast.hits > 0 || !cast.blockers.isEmpty()) {
            return;
        }
        // Out of a dodge it asks from beside him, and there he strikes to where the clip has turned.
        List<LivingEntity> there = cast.tookOff == null ? reachedFrom(player, player.position(), TurnRound.facesThen(patch), cast.move)
            : reachedFrom(player, cast.tookOff, patch.getYRot(), cast.move);
        if (!there.contains(cast.target)) {
            cast.target = there.isEmpty() ? null : there.getFirst();
        }
        LivingEntity target = cast.target;
        if (target != null) {
            SpecialBlows.during(patch, clip.hitOf(phase), () -> hit(patch, clip, phase, target));
        }
    }

    /** Is it one of the moves that look for their enemy at the press ({@link #strikeTheOneInFront})? */
    static boolean looksForOne(SpecialMove move) {
        return move == SpecialMove.CARTWHEEL_KICK || move == SpecialMove.LIVER_BLOW || move == SpecialMove.KNEE_UP;
    }

    /** Everybody such a move can reach from this place. */
    static List<LivingEntity> reachedFrom(ServerPlayer player, Vec3 place, float yaw, SpecialMove move) {
        return inFrontOf(player, place, yaw, move == SpecialMove.CARTWHEEL_KICK ? WHEEL_REACH : SorceryConfig.SPECIAL.closeReach.get());
    }

    /**
     * Both palms and the whole body behind them: everybody in front of him at once, and whoever he comes to stand beside
     * ({@link SpecialRules#isPushed}). The hands are not asked, because somebody beside the one he runs at would be left standing. Whoever is
     * no enemy is pushed only when nobody else is there.
     */
    public static void pushEverybodyAhead(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        SpecialCast cast = castOf(patch);
        ServerPlayer player = patch.getOriginal();
        List<LivingEntity> there = pushedFrom(player, patch.getYRot(), 0.0);
        Strengthened.meets(player, cast, there, player.position(), SorceryConfig.SPECIAL.pushReach.get());
        for (LivingEntity other : there) {
            // Only the first one gives cursed energy, or a crowd would pay for the next blow.
            boolean first = cast.target == null || cast.target == other;
            cast.target = first ? other : cast.target;
            if (first || BlowTargets.isEnemy(player, other)) {
                SpecialBlows.during(patch, clip.hitOf(phase), SorceryConfig.BALANCE.damage(clip.hitOf(phase)), null, first,
                    () -> hit(patch, clip, phase, other));
            }
        }
    }

    /**
     * Both fists at the end of the Powerhouse's run in the Zone: everybody he has pushed ahead of him, wherever in the heap, every other enemy right there, and whoever
     * has stopped him. All of them in full. Nobody else is touched.
     */
    public static void strikeTheHeap(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        SpecialCast cast = castOf(patch);
        ServerPlayer player = patch.getOriginal();
        List<LivingEntity> there = inFrontOf(player, player.position(), patch.getYRot(), HEAP_REACH);
        there.removeIf(other -> !ZoneRoller.isMeantFor(player, cast, other));
        cast.carried.stream().filter(other -> other.isAlive() && other.level() == player.level() && other.distanceTo(player) <= HEAP_REACH_TO_THE_LAST
            && !there.contains(other) && player.hasLineOfSight(other)).forEach(there::add);
        // A golem or a guard gets the Black Flash only when nobody else is there for it.
        there.sort(Comparator.comparing(other -> ZoneRoller.hasStopped(cast, other)));
        for (LivingEntity other : there) {
            // Only the first one gives cursed energy, or a crowd would pay for the next blow.
            boolean first = cast.target == null || cast.target == other;
            cast.target = first ? other : cast.target;
            SpecialBlows.during(patch, clip.hitOf(phase), SorceryConfig.BALANCE.damage(clip.hitOf(phase)), null, first,
                () -> hit(patch, clip, phase, other));
        }
    }

    /** At the press: does the push reach an enemy after the one step? With the long bound he would run past somebody beside his line. */
    static boolean isOneStepEnough(ServerPlayer player, float yaw) {
        return pushedFrom(player, yaw, ONE_STEP).stream().anyMatch(other -> BlowTargets.isEnemy(player, other));
    }

    /** Whom the push moves when he has come so many blocks further. */
    private static List<LivingEntity> pushedFrom(ServerPlayer player, float yaw, double further) {
        double reach = SorceryConfig.SPECIAL.pushReach.get();
        Vec3 ahead = SpecialPaths.ahead(yaw);
        Vec3 place = player.position().add(ahead.scale(further));
        List<LivingEntity> there = FloorWave.inFrontOf(player, place, yaw, reach, SpecialRules.PUSHED_BESIDE);
        there.removeIf(other -> {
            Vec3 to = other.position().subtract(place);
            return !SpecialRules.isPushed(to.dot(ahead), to.dot(asideOf(ahead, false)), other.getBbWidth() / 2.0, reach);
        });
        return there;
    }

    /** Everybody in front of this place, enemies before everybody else and the nearest first. @param reach blocks to the edge of a body */
    private static List<LivingEntity> inFrontOf(ServerPlayer player, Vec3 place, float yaw, double reach) {
        return FloorWave.inFrontOf(player, place, yaw, reach, IN_FRONT);
    }

    /**
     * The fist of the long rush: the first one on the line from where he took off, as soon as he has come to him. At this speed he
     * covers more than a block between two ticks, and with some lag the server sees him two or three behind his own screen.
     * So in the last tick of the window a hit counts from further off too, while he is still on his way. A leap that a strengthened special
     * has added goes after one enemy and is for nobody else.
     */
    public static void strikeInTheRush(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        SpecialCast cast = castOf(patch);
        ServerPlayer player = patch.getOriginal();
        Vec3 from = cast.tookOff == null ? player.position() : cast.tookOff;
        // Somebody else who gets between them at the last moment does not take the blow from the one it is for.
        Optional<SpecialPaths.Ahead> ahead = cast.part != SpecialCast.Part.NEW || cast.move != SpecialMove.AIR_KICK
            ? SpecialPaths.whoTakesTheBlow(player, from, patch.getYRot(), RUSH_FINDS)
            : Optional.ofNullable(cast.target).filter(him -> him.isAlive() && Math.abs(him.getY() - player.getY()) < RUSH_REACH_UP).flatMap(him -> SpecialPaths.isAhead(him, from, patch.getYRot(), RUSH_REACH));
        ahead.filter(there -> player.hasLineOfSight(there.who())).ifPresent(there -> {
            double left = there.blocks() - player.position().subtract(from).dot(SpecialPaths.ahead(patch.getYRot()));
            boolean lastTick = patch.getAnimator().getPlayerFor(null).getElapsedTime() >= phase.contact - ONE_TICK;
            boolean onHisWay = cast.lastPlace != null && player.position().distanceTo(cast.lastPlace) > STILL_RUSHING;
            if (left <= RUSH_REACH || lastTick && onHisWay && left <= RUSH_REACH_WITH_LAG) {
                SpecialBlows.during(patch, clip.hitOf(phase), () -> hit(patch, clip, phase, there.who()));
            }
        });
    }

    /** The kick of the slide: only the enemy who was touched. */
    public static void strikeTouched(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        LivingEntity target = castOf(patch).target;
        if (target != null && target.level() == patch.getOriginal().level() && target.distanceTo(patch.getOriginal()) <= KICK_REACH) {
            SpecialBlows.during(patch, clip.hitOf(phase), () -> hit(patch, clip, phase, target));
        }
    }

    /**
     * The Powerhouse's arm: everybody on its way whom it is meant for ({@link #notBystanders}), one after the other, however many they are. His own hit box is not asked, because it takes
     * whoever it meets between two ticks: in a crowd some would be left standing. A wall still protects whoever is behind it.
     */
    public static void sweepTheSide(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = castOf(patch);
        // The step has turned him to them, and only the drawing knows it yet.
        Vec3 ahead = SpecialPaths.ahead(TurnRound.facesThen(patch));
        Vec3 aside = asideOf(ahead, cast.toTheLeft);
        float now = patch.getAnimator().getPlayerFor(null).getElapsedTime();
        // In its last tick the window is asked for the whole way, or the ones behind him would depend on how the ticks fall.
        double share = now >= phase.contact - ONE_TICK ? 1.0 : (now - phase.preDelay) / (phase.contact - phase.preDelay);
        List<LivingEntity> near = notBystanders(player, cast, FloorWave.touched(player, player.position(), SorceryConfig.SPECIAL.sweepReach.get()).stream().filter(other -> {
            Vec3 to = other.position().subtract(player.position());
            return SpecialRules.hasSweptOver(to.dot(ahead), to.dot(aside), 1.0);
        }).toList());
        Strengthened.meets(player, cast, near, player.position(), SorceryConfig.SPECIAL.sweepReach.get());
        for (LivingEntity other : near) {
            Vec3 to = other.position().subtract(player.position());
            if (SpecialRules.hasSweptOver(to.dot(ahead), to.dot(aside), share)) {
                // Only the first one gives cursed energy, or a crowd would pay for the next blow.
                boolean first = cast.target == null || cast.target == other;
                cast.target = first ? other : cast.target;
                SpecialBlows.during(patch, clip.hitOf(phase), SorceryConfig.BALANCE.damage(clip.hitOf(phase)), null, first,
                    () -> hit(patch, clip, phase, other));
            }
        }
    }

    /**
     * Whom a blow in a circle or along his arm takes along: enemies and players he may fight. It is aimed at nobody, so a villager or a cow among them is
     * left alone. Only when nobody else is there as it begins it meets the nearest of those, for the whole move, and so it does whom his series was about.
     */
    private static List<LivingEntity> notBystanders(ServerPlayer player, SpecialCast cast, List<LivingEntity> there) {
        if (!cast.hasLookedRound) {
            cast.hasLookedRound = true;
            cast.bystander = cast.staysInReach != null ? cast.staysInReach
                : there.stream().noneMatch(other -> BlowTargets.isMeant(player, other)) ? there.stream().findFirst().orElse(null) : null;
        }
        return there.stream().filter(other -> other == cast.bystander || BlowTargets.isMeant(player, other)).toList();
    }

    /**
     * Whom the sweep in the middle of a series does not send away, asked at the press: whoever his last hit was about.
     * When that one is dead, or the arm does not meet him or the next hit would not find him, the nearest one in front of him.
     *
     * @param yaw the way he faces before the step that turns him
     */
    static Optional<LivingEntity> whoStaysInReach(ServerPlayer player, float yaw, boolean toTheLeft) {
        Vec3 ahead = SpecialPaths.ahead(yaw + (toTheLeft ? BracedSpecials.SWEEP_TURNS : -BracedSpecials.SWEEP_TURNS));
        Vec3 aside = asideOf(ahead, toTheLeft);
        List<LivingEntity> there = inFrontOf(player, player.position(), yaw, SorceryConfig.SPECIAL.sweepReach.get());
        there.removeIf(other -> {
            Vec3 to = other.position().subtract(player.position());
            double beside = to.dot(aside);
            return beside > SWEEP_ENDS_ASIDE + NEXT_HIT_FINDS_ASIDE || !SpecialRules.hasSweptOver(to.dot(ahead) + SWEEP_STRIKES_BACK, beside - SWEEP_STRIKES_ASIDE, 1.0);
        });
        return there.stream().filter(other -> Chasing.hasStruckLast(player, other)).findFirst().or(() -> there.stream().findFirst());
    }

    /** How many blocks the sweep shoves that one aside, counted from where it began: as far as the next hit still finds him. @param yaw the way he has turned then */
    static float asideToTheNextHit(SpecialCast cast, LivingEntity target, float yaw) {
        double beside = target.position().subtract(cast.tookOff).dot(asideOf(SpecialPaths.ahead(yaw), cast.toTheLeft));
        return (float) Math.max(SEEN_TO_MOVE, SWEEP_ENDS_ASIDE + NEXT_HIT_FINDS_ASIDE - beside);
    }

    /** One block to the side the arm goes to. */
    private static Vec3 asideOf(Vec3 ahead, boolean toTheLeft) {
        return new Vec3(-ahead.z, 0.0, ahead.x).scale(toTheLeft ? -1.0 : 1.0);
    }

    /** The joined fists on the floor. With Focus his second movement sends a wave ({@link #tearOutTheWave}). */
    public static void strikeFloor(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        strikeFloor(patch, clip, phase, FISTS_AHEAD, SorceryConfig.BALANCE.damage(clip.hitOf(phase)), SpecialHit.GROUND_SPLASH,
            SorceryConfig.SPECIAL.waveRadius.get());
    }

    /** The Trickster's feet and fists. The energy of this one goes into the enemy under them, as with every leap of his: no wave. */
    public static void stomp(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        strikeFloor(patch, clip, phase, STOMP_AHEAD, SorceryConfig.BALANCE.damage(clip.hitOf(phase)), SpecialHit.CHASE_STOMP_SPLASH,
            SorceryConfig.SPECIAL.stompRadius.get());
    }

    /** The Powerhouse's two hands from above, into the floor. No wave: what is around him feels a small splash. */
    public static void hammer(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        strikeFloor(patch, clip, phase, HAMMER_AHEAD, SorceryConfig.BALANCE.damage(clip.hitOf(phase)), SpecialHit.HAMMER_SPLASH,
            SorceryConfig.SPECIAL.hammerRadius.get());
    }

    /** The heel of Base's axe kick: whoever stands under it, and a small splash around him. */
    public static void axeKick(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        strikeFloor(patch, clip, phase, HEEL_AHEAD, SorceryConfig.BALANCE.damage(clip.hitOf(phase)), SpecialHit.AXE_SPLASH,
            SorceryConfig.SPECIAL.axeRadius.get());
    }

    /** The elbow: harder the further he has fallen. */
    public static void strikeWithElbow(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        SpecialCast cast = castOf(patch);
        if (cast.air == null) {
            return; // Played by command.
        }
        float fallen = AirDropRules.countsAsFallen(cast.air, AirDrop.fallen(patch.getOriginal(), cast));
        float damage = SpecialRules.elbowDamage(SorceryConfig.BALANCE.damage(clip.hitOf(phase)), fallen,
            SorceryConfig.BALANCE.damage(DamageKey.ELBOW_PER_BLOCK), SorceryConfig.BALANCE.damage(DamageKey.ELBOW_MOST));
        double wide = cast.air == AirDropRules.Way.SHORT_FALL ? OUT_OF_A_HOP : 1.0;
        strikeFloor(patch, clip, phase, ELBOW_AHEAD, damage, SpecialHit.ELBOW_SPLASH, wide * SorceryConfig.SPECIAL.waveRadius.get());
    }

    /** The second movement after the blow on the ground: the wave leaves. When something ends the clip before this, it never does. */
    public static void tearOutTheWave(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        Strengthened.strikes(patch, castOf(patch));
    }

    /**
     * One blow against the floor: the full hit for whoever is right there, a weaker one with a push for enemies
     * around, and cracks in the ground. The cracks are Epic Fight's; they are only drawn, no block changes.
     *
     * @param ahead  blocks ahead of the player where it comes down
     * @param damage of the full hit, as a multiplier of a punch
     * @param splash what the enemies around get
     * @param plainRadius how far that reaches, in blocks; with Focus it may be more ({@link Strengthened#widens})
     */
    private static void strikeFloor(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase, double ahead, float damage, SpecialHit splash,
                                    double plainRadius) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = castOf(patch);
        if (cast.struckFloor) {
            return; // The hit window is open for more than one tick; the floor is hit once.
        }
        cast.struckFloor = true;

        // The floor he comes down on, or one block lower. With a hole in front of him he strikes at his own feet.
        double depth = SpecialPaths.heightAboveFloor(player, MOST_ABOVE_FLOOR) + 1.0;
        Vec3 place = player.position().add(SpecialPaths.ahead(patch.getYRot()).scale(ahead));
        Vec3 middle = FloorWave.floorUnder(player, place, depth)
            .or(() -> FloorWave.floorUnder(player, player.position(), depth)).orElse(place);

        double radius = plainRadius + Strengthened.widens(player, cast, middle, plainRadius);

        // Enemies before everybody else and the nearest first: he is the one the move was meant for.
        List<LivingEntity> near = FloorWave.touched(player, middle, Math.max(radius, SpecialRules.FULL_BLOW_BLOCKS));
        near.sort(Comparator.comparing(other -> !BlowTargets.isEnemy(player, other)));
        Strengthened.meets(player, cast, near, middle, radius);
        for (LivingEntity other : near) {
            double distance = FloorWave.distance(middle, other);
            if (distance <= SpecialRules.FULL_BLOW_BLOCKS) {
                // Only the first one gives cursed energy, or a crowd under the fists would pay for the next blow.
                boolean first = cast.target == null || cast.target == other;
                if (first) {
                    cast.target = other;
                }
                SpecialBlows.during(patch, clip.hitOf(phase), damage, middle, first, () -> hit(patch, clip, phase, other));
            } else if (BlowTargets.isEnemy(player, other)) {
                SpecialBlows.during(patch, splash, SorceryConfig.BALANCE.damage(splash), middle, false, () -> hit(patch, clip, phase, other));
            }
        }
        // The Powerhouse's fists on the floor are one sound with the stone; the feet of the stomp land on somebody, and would cover it.
        FloorWave.crack(player, middle, radius, clip.hitOf(phase) == SpecialHit.CHASE_STOMP ? STONE_FOLLOWS : 0);
    }

    private static SpecialCast castOf(ServerPlayerPatch patch) {
        return patch.getOriginal().getData(SorceryAttachments.SPECIAL_CAST);
    }

    static void hit(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase, LivingEntity target) {
        SpecialHit hit = clip.hitOf(phase);
        float place = clip.placeInItsRow(phase);
        FloorWave.hit(patch, clip.getEpicFightDamageSource(patch, target, phase), target, clip.getHitSound(patch, phase),
            LandingSound.volume(hit, place), LandingSound.pitch(hit, place));
    }
}
